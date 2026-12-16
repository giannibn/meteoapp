package com.meteo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meteo.app.data.IT
import com.meteo.app.ui.theme.MeteoColors

/** Barra superiore blu con titolo e, se serve, un pulsante a sinistra o a destra. */
@Composable
fun AppBar(
    title: String,
    subtitle: String = "",
    leading: String? = null,
    onLeading: () -> Unit = {},
    trailing: String? = null,
    onTrailing: () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MeteoColors.Blue)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Text(
                leading,
                Modifier.clickable { onLeading() }.padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 26.sp
            )
        } else {
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color(0xFFBBD3F2), fontSize = 12.sp, maxLines = 1)
            }
        }
        if (trailing != null) {
            Text(
                trailing,
                Modifier.clickable { onTrailing() }.padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = 22.sp
            )
        }
    }
}

/** Schede orizzontali con sottolineatura arancione sulla scheda attiva. */
@Composable
fun TabBar(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(MeteoColors.BlueDark)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Column(
                Modifier.weight(1f).clickable { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    label,
                    color = if (on) Color.White else Color(0xFFA9C4E8),
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(vertical = 11.dp)
                )
                Box(
                    Modifier.fillMaxWidth().height(3.dp)
                        .background(if (on) MeteoColors.Accent else Color.Transparent)
                )
            }
        }
    }
}

/** Sezione bianca con intestazione blu e filo arancione, come nelle pagine di ilMeteo.it. */
@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MeteoColors.Card)
    ) {
        Box(Modifier.fillMaxWidth().background(MeteoColors.Blue).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                title.uppercase(IT),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(MeteoColors.Accent))
        content()
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .padding(end = 6.dp)
            .clip(shape)
            .background(if (selected) MeteoColors.Blue else Color.White)
            .border(1.dp, if (selected) MeteoColors.Blue else MeteoColors.Line, shape)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (selected) Color.White else MeteoColors.Ink, fontSize = 13.sp)
    }
}

/** Cella di testo con larghezza proporzionale, per le tabelle. */
@Composable
fun RowScope.Cell(
    text: String,
    weight: Float,
    color: Color = MeteoColors.Ink,
    size: Int = 13,
    bold: Boolean = false,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text,
        modifier = Modifier.weight(weight),
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align
    )
}

/** Riga etichetta / valore. */
@Composable
fun StatRow(label: String, value: String, shaded: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (shaded) Color(0xFFF4F8FD) else Color.White)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = MeteoColors.Muted, fontSize = 14.sp)
        Text(value, color = MeteoColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CenterBox(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

@Composable
fun TextAlignCenter(text: String, color: Color = MeteoColors.Muted) {
    Text(text, color = color, fontSize = 14.sp, textAlign = TextAlign.Center)
}
