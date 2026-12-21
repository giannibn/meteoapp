package com.meteo.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.meteo.app.ui.theme.MeteoColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private data class RvFrame(val time: Long, val path: String)
private data class RvRadar(val past: List<RvFrame>?)
private data class RvMaps(val host: String?, val radar: RvRadar?)

private val tileHttp: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
}

private suspend fun httpBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
    try {
        val req = Request.Builder().url(url).header("User-Agent", "MeteoApp/3.4 (uso personale)").build()
        tileHttp.newCall(req).execute().use { r ->
            if (!r.isSuccessful) null else r.body?.bytes()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

private suspend fun fetchTile(url: String): ImageBitmap? {
    val bytes = httpBytes(url) ?: return null
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}

private fun worldX(lon: Double): Double = (lon + 180.0) / 360.0

private fun worldY(lat: Double): Double {
    val r = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(r) + 1.0 / Math.cos(r)) / PI) / 2.0
}

private val BASE_HOSTS = listOf("a", "b", "c", "d")

/**
 * Radar pioggia con mappa disegnata dall'app (nessun WebView): mappa scura CARTO/OpenStreetMap
 * e radar RainViewer delle ultime ore, con animazione, trascinamento e zoom.
 */
@Composable
fun RadarMap(lat: Double, lon: Double, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val tile = 256f * density
    var z by rememberSaveable { mutableStateOf(6) }
    var nx by remember(lat, lon) { mutableStateOf(worldX(lon)) }
    var ny by remember(lat, lon) { mutableStateOf(worldY(lat)) }
    var mapSize by remember { mutableStateOf(IntSize(1, 1)) }
    var frames by remember { mutableStateOf<List<RvFrame>>(emptyList()) }
    var host by remember { mutableStateOf("https://tilecache.rainviewer.com") }
    var status by remember { mutableStateOf("Carico il radar…") }
    var frameIdx by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(true) }
    val cache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val failed = remember { HashSet<String>() }
    val requested = remember { HashSet<String>() }
    val gate = remember { Semaphore(5) }

    // elenco dei fotogrammi radar (RainViewer)
    LaunchedEffect(Unit) {
        val bytes = httpBytes("https://api.rainviewer.com/public/weather-maps.json")
        if (bytes == null) {
            status = "Radar non raggiungibile: controlla la connessione."
        } else {
            try {
                val m = Gson().fromJson(String(bytes), RvMaps::class.java)
                val past = m.radar?.past ?: emptyList()
                if (m.host != null) host = m.host
                // un fotogramma ogni 20 minuti, finendo con l'ultimo
                frames = past.filterIndexed { i, _ -> (past.size - 1 - i) % 2 == 0 }
                frameIdx = (frames.size - 1).coerceAtLeast(0)
                status = if (frames.isEmpty()) "Nessun dato radar disponibile." else ""
            } catch (e: Exception) {
                status = "Dati radar non leggibili."
            }
        }
    }

    // animazione
    LaunchedEffect(playing, frames.size) {
        while (playing && frames.size > 1) {
            delay(if (frameIdx == frames.size - 1) 1800L else 700L)
            frameIdx = (frameIdx + 1) % frames.size
        }
    }

    val n = 2.0.pow(z)
    val cxT = nx * n
    val cyT = ny * n
    val halfW = mapSize.width / 2f / tile
    val halfH = mapSize.height / 2f / tile
    val x0 = floor(cxT - halfW).toInt()
    val x1 = floor(cxT + halfW).toInt()
    val y0 = floor(cyT - halfH).toInt()
    val y1 = floor(cyT + halfH).toInt()
    val nn = n.toInt()

    fun baseUrl(tx: Int, ty: Int): String =
        "https://${BASE_HOSTS[(tx + ty) and 3]}.basemaps.cartocdn.com/dark_all/$z/$tx/$ty.png"

    fun radarUrl(f: RvFrame, tx: Int, ty: Int): String =
        host + f.path + "/256/$z/$tx/$ty/2/1_1.png"

    // scarica i riquadri che servono (prima mappa e fotogramma attuale, poi gli altri fotogrammi)
    LaunchedEffect(z, x0, x1, y0, y1, frames) {
        val wanted = ArrayList<String>()
        for (ty in y0..y1) {
            if (ty < 0 || ty >= nn) continue
            for (tx in x0..x1) {
                wanted.add(baseUrl(((tx % nn) + nn) % nn, ty))
            }
        }
        val order = frames.indices.sortedBy { Math.abs(it - frameIdx) }
        for (fi in order) {
            for (ty in y0..y1) {
                if (ty < 0 || ty >= nn) continue
                for (tx in x0..x1) wanted.add(radarUrl(frames[fi], ((tx % nn) + nn) % nn, ty))
            }
        }
        for (u in wanted) {
            if (cache.containsKey(u) || failed.contains(u) || !requested.add(u)) continue
            launch {
                gate.withPermit {
                    val bmp = fetchTile(u)
                    if (bmp != null) cache[u] = bmp else failed.add(u)
                    requested.remove(u)
                }
            }
        }
    }

    val clock = remember { SimpleDateFormat("HH:mm", Locale.ITALY) }

    Box(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(Color(0xFF1B2838))) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { mapSize = it }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val nz = 2.0.pow(z)
                        nx -= drag.x / (tile * nz)
                        ny = (ny - drag.y / (tile * nz)).coerceIn(0.0, 1.0)
                    }
                }
        ) {
            val t = tile.roundToInt() + 1
            for (ty in y0..y1) {
                if (ty < 0 || ty >= nn) continue
                for (tx in x0..x1) {
                    val wx = ((tx % nn) + nn) % nn
                    val left = (size.width / 2f + (tx - cxT) * tile).roundToInt()
                    val top = (size.height / 2f + (ty - cyT) * tile).roundToInt()
                    cache[baseUrl(wx, ty)]?.let {
                        drawImage(it, dstOffset = IntOffset(left, top), dstSize = IntSize(t, t))
                    }
                    if (frames.isNotEmpty()) {
                        cache[radarUrl(frames[frameIdx.coerceIn(0, frames.size - 1)], wx, ty)]?.let {
                            drawImage(it, dstOffset = IntOffset(left, top), dstSize = IntSize(t, t), alpha = 0.8f)
                        }
                    }
                }
            }
            // posizione della località
            val mx = size.width / 2f + (worldX(lon) * n - cxT).toFloat() * tile
            val my = size.height / 2f + (worldY(lat) * n - cyT).toFloat() * tile
            drawCircle(Color.White, 9f * density, Offset(mx, my))
            drawCircle(Color(0xFFF5A300), 6f * density, Offset(mx, my))
        }

        // zoom e ricentra
        Column(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
            for ((label, action) in listOf<Pair<String, () -> Unit>>(
                "+" to { if (z < 7) z += 1 },
                "−" to { if (z > 3) z -= 1 },
                "◎" to { nx = worldX(lon); ny = worldY(lat) }
            )) {
                Box(
                    Modifier
                        .padding(bottom = 8.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0C2A55))
                        .clickable { action() },
                    contentAlignment = Alignment.Center
                ) { Text(label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            }
        }

        if (status.isNotEmpty()) {
            Text(
                status,
                Modifier.align(Alignment.TopStart).padding(10.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .background(Color(0xCC000000)).padding(horizontal = 10.dp, vertical = 6.dp),
                color = Color.White,
                fontSize = 12.sp
            )
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xE60C2A55)).padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MeteoColors.Bright).clickable { playing = !playing },
                    contentAlignment = Alignment.Center
                ) { Text(if (playing) "⏸" else "▶", color = Color.White, fontSize = 18.sp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    if (frames.isNotEmpty()) {
                        val f = frames[frameIdx.coerceIn(0, frames.size - 1)]
                        val ago = ((System.currentTimeMillis() / 1000 - f.time) / 60).toInt()
                        Text(
                            clock.format(Date(f.time * 1000)) + if (ago > 1) " - $ago min fa" else " - adesso",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (frames.size > 1) {
                            Slider(
                                value = frameIdx.toFloat(),
                                onValueChange = { playing = false; frameIdx = it.roundToInt() },
                                valueRange = 0f..(frames.size - 1).toFloat(),
                                steps = (frames.size - 2).coerceAtLeast(0)
                            )
                        }
                    } else {
                        Text("Radar", color = Color.White, fontSize = 14.sp)
                    }
                }
            }
            Text(
                "© OpenStreetMap © CARTO · Radar RainViewer",
                color = MeteoColors.Muted,
                fontSize = 9.sp
            )
        }
    }
}
