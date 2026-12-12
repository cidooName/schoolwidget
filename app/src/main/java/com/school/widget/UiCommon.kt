package com.school.widget

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SectionTitle(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface)
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun ChipsRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, s ->
            FilterChip(selected = selected == i, onClick = { onSelect(i) }, label = { Text(s) })
        }
    }
}

@Composable
fun TimeField(label: String, v: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    var t by remember(v) { mutableStateOf("%02d:%02d".format(v / 60, v % 60)) }
    OutlinedTextField(t, { s ->
        t = s
        val m = Regex("^(\\d{1,2}):(\\d{2})$").find(s.trim())
        if (m != null) {
            val h = m.groupValues[1].toInt()
            val mi = m.groupValues[2].toInt()
            if (h < 24 && mi < 60) onChange(h * 60 + mi)
        }
    }, label = { Text(label) }, singleLine = true, modifier = modifier)
}

/** Поле времени, которое можно оставить пустым (null) */
@Composable
fun OptTimeField(label: String, v: Int?, onChange: (Int?) -> Unit, modifier: Modifier = Modifier) {
    var t by remember(v) { mutableStateOf(v?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "") }
    OutlinedTextField(t, { s ->
        t = s
        if (s.isBlank()) onChange(null) else {
            val m = Regex("^(\\d{1,2}):(\\d{2})$").find(s.trim())
            if (m != null) {
                val h = m.groupValues[1].toInt()
                val mi = m.groupValues[2].toInt()
                if (h < 24 && mi < 60) onChange(h * 60 + mi)
            }
        }
    }, label = { Text(label) }, placeholder = { Text("ЧЧ:ММ") }, singleLine = true, modifier = modifier)
}

@Composable
fun ColorField(label: String, c: Int, onChange: (Int) -> Unit) {
    var t by remember(c) { mutableStateOf("%06X".format(c and 0xFFFFFF)) }
    val palette = listOf(0x000000, 0xFFFFFF, 0xFF3B4A, 0xFF9800, 0xFFD54F, 0x3DDC97, 0x4FC3F7, 0x2962FF,
        0xB388FF, 0xFF80AB, 0x9A9A9A, 0x1E1E1E)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(c.opaque()))
                .border(1.dp, Color.Gray, RoundedCornerShape(10.dp)))
            OutlinedTextField(t, { s ->
                val u = s.uppercase().removePrefix("#").filter { it.isDigit() || it in 'A'..'F' }.take(6)
                t = u
                if (u.length == 6) onChange(u.toInt(16))
            }, label = { Text(label) }, prefix = { Text("#") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            palette.forEach { p ->
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).background(Color(p.opaque()))
                    .border(1.dp, Color.Gray, RoundedCornerShape(14.dp)).clickable { onChange(p) })
            }
        }
    }
}

@Composable
fun SliderRow(label: String, v: Float, range: ClosedFloatingPointRange<Float>, show: (Float) -> String, onChange: (Float) -> Unit) {
    Column {
        Text("$label: ${show(v)}", color = MaterialTheme.colorScheme.onSurface)
        Slider(v, onChange, valueRange = range)
    }
}

@Composable
fun SwitchRow(label: String, v: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), color = MaterialTheme.colorScheme.onSurface)
        Switch(v, onChange)
    }
}

@Composable
fun RingView(frac: Float, text: String, unit: String, diameter: Dp, track: Color, color: Color, textColor: Color) {
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = size.minDimension * 0.11f
            val tl = Offset(sw / 2f, sw / 2f)
            val sz = Size(size.width - sw, size.height - sw)
            drawArc(color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = tl, size = sz, style = Stroke(sw))
            drawArc(color = color, startAngle = -90f, sweepAngle = 360f * frac, useCenter = false,
                topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = (diameter.value * 0.34f).sp)
            if (unit.isNotEmpty()) Text(unit, color = textColor.copy(alpha = 0.7f), fontSize = (diameter.value * 0.13f).sp)
        }
    }
}
