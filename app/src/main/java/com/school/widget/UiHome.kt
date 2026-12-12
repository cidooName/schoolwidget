package com.school.widget

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime

@Composable
fun HomeTab(d: Data, now: LocalDateTime) {
    val day = now.dayOfWeek.value - 1
    val min = now.hour * 60 + now.minute
    val info = Logic.compute(d, day, min)
    val t = Logic.texts(info, d.group)
    val cs = MaterialTheme.colorScheme

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text("${DAY_FULL[day]}, ${now.dayOfMonth} ${MONTHS[now.monthValue - 1]}",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
            val profile = d.profileName.ifBlank { "Моё расписание" }
            val subgroup = when (d.group) {
                1 -> "Группа 1"
                2 -> "Группа 2"
                else -> "без подгруппы"
            }
            Text("$profile · $subgroup · сейчас ${fmt(min)}", color = cs.onSurfaceVariant)
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF241B3A), Color(0xFF8E1F45))))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row {
                        Text(t.part1, color = Color(0xFFC9C3DB), fontSize = 14.sp)
                        Text(t.part2, color = Color(0xFFFF9AA3), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(t.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                    if (t.nLabel.isNotEmpty()) {
                        Text(t.nLabel, color = Color(0xFFC9C3DB), fontSize = 13.sp)
                        Text(t.nValue, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (t.ring) {
                    RingView(info.frac, info.minutes.toString(), "мин", 108.dp,
                        Color.White.copy(alpha = 0.18f), Color(0xFFFF6B78), Color.White)
                }
            }
        }

        SectionTitle("Уроки на сегодня")
        if (info.list.isEmpty()) {
            Text("Сегодня уроков нет", color = cs.onSurfaceVariant)
        } else {
            val cur = info.slot?.idx ?: -1
            info.list.forEach { s ->
                val active = s.idx == cur
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(if (active) cs.primaryContainer else cs.surface).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(17.dp))
                            .background(if (active) cs.primary else cs.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${s.idx + 1}", fontWeight = FontWeight.Bold,
                            color = if (active) cs.onPrimary else cs.onSurface)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(s.lesson.name, fontWeight = FontWeight.SemiBold,
                            color = if (active) cs.onPrimaryContainer else cs.onSurface)
                        Text("${fmt(s.bell.start)}–${fmt(s.bell.end)}",
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant, fontSize = 13.sp)
                    }
                    val room = s.lesson.room(d.group)
                    if (room.isNotBlank()) {
                        Text("каб. $room", fontWeight = FontWeight.Medium,
                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
