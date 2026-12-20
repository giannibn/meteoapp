package com.meteo.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Switch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.ui.theme.MeteoColors

@Composable
fun SettingsScreen(vm: WeatherViewModel) {
    BackHandler { vm.closeSettings() }

    val place by vm.defaultPlace.collectAsState()
    val hs by vm.hourStep.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val alertsOn by vm.alerts.collectAsState()
    val bgMode by vm.background.collectAsState()
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> vm.setAlerts(ok) }
    val suggestions by vm.suggestions.collectAsState()
    val searching by vm.searching.collectAsState()
    var query by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val appCtx = LocalContext.current
    val version = remember {
        try {
            appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    Column(Modifier.fillMaxSize().background(MeteoColors.Bg)) {
        AppBar(
            title = "Impostazioni",
            leading = if (place != null) "‹" else null,
            onLeading = { vm.closeSettings() }
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 5.dp)) {

            Panel("Località predefinita") {
                Column(Modifier.padding(12.dp)) {
                    val p = place
                    Text(
                        if (p != null) "Attuale: ${p.name}" + (if (p.sub.isNotEmpty()) " (${p.sub})" else "")
                        else "Nessuna località scelta: cerca la tua città.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "È la città mostrata all'apertura dell'app e in tutti i widget.",
                        color = MeteoColors.Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            vm.onQueryChanged(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Cerca una città") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
                    )
                    if (searching) {
                        Text("Ricerca in corso…", color = MeteoColors.Muted, fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp))
                    }
                    suggestions.forEach { g ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focus.clearFocus()
                                    query = ""
                                    vm.setDefaultPlace(g.toPlace())
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(g.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                listOfNotNull(g.admin1, g.country).joinToString(", "),
                                color = MeteoColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.fillMaxWidth().height(1.dp).background(MeteoColors.Line))
                    }
                }
            }

            Panel("Località preferite") {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    if (favorites.isEmpty()) {
                        Text("Le città che scegli compaiono qui, per cambiare località con un tocco.",
                            color = MeteoColors.Muted, fontSize = 12.sp)
                    }
                    favorites.forEach { f ->
                        val isCurrent = place?.name == f.name
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.weight(1f).clickable { vm.setDefaultPlace(f) }.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    (if (isCurrent) "★ " else "") + f.name,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                                Text(f.sub, color = MeteoColors.Muted, fontSize = 12.sp)
                            }
                            Text(
                                "✕",
                                Modifier.clickable { vm.removeFavorite(f) }.padding(horizontal = 14.dp, vertical = 6.dp),
                                color = MeteoColors.Muted,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(Modifier.fillMaxWidth().height(1.dp).background(MeteoColors.Line))
                    }
                }
            }

            Panel("Sfondo") {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Chip("Animato", bgMode == 0) { vm.setBackground(0) }
                    Chip("Neutro", bgMode == 1) { vm.setBackground(1) }
                }
                Text(
                    "Animato: colori e nuvole che seguono le previsioni. Neutro: blu fisso.",
                    Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                    color = MeteoColors.Muted,
                    fontSize = 12.sp
                )
            }

            Panel("Avvisi") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notifiche di avviso meteo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Ogni ora circa controlla le prossime 6 ore e ti avvisa per temporali, pioggia intensa, neve, vento forte, gelo e caldo intenso.",
                            color = MeteoColors.Muted,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = alertsOn,
                        onCheckedChange = { on ->
                            if (!on) vm.setAlerts(false)
                            else if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else vm.setAlerts(true)
                        }
                    )
                }
                Text(
                    "Sono avvisi calcolati dalle previsioni, non allerte ufficiali.",
                    Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                    color = MeteoColors.Muted,
                    fontSize = 11.sp
                )
            }

            Panel("Previsioni orarie") {
                StepChips(hs) { vm.setHourStep(it) }
                Text(
                    "Vale per l'app e per i widget: un valore ogni ora oppure ogni 3 ore.",
                    Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    color = MeteoColors.Muted,
                    fontSize = 12.sp
                )
            }

            Panel("Widget") {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "Tieni premuto sulla schermata Home, scegli Widget e cerca «MeteoApp». " +
                            "Sono disponibili: Ora, Dettagli, Oggi, Grafico 24 ore, Pioggia, Settimana e Completo. " +
                            "Mostrano la località predefinita e si aggiornano ogni 30 minuti circa. " +
                            "Per cambiare dimensione tieni premuto sul widget e trascina i bordi: più spazio, più ore e giorni.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { vm.refreshWidgets() }) { Text("Aggiorna i widget ora") }
                }
            }

            Panel("Informazioni") {
                Text(
                    "MeteoApp $version · software libero (licenza MIT)\n" +
                        "Previsioni: Open-Meteo.com (CC BY 4.0)\n" +
                        "Qualità dell'aria: CAMS / Copernicus tramite Open-Meteo\n" +
                        "Pollini e mare: CAMS e Open-Meteo Marine\n" +
                        "Mappe radar e vento: Windy · RainViewer",
                    Modifier.padding(12.dp),
                    color = MeteoColors.Muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
