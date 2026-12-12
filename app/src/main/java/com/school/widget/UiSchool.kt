package com.school.widget

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private fun msOf(date: LocalDate, minute: Int): Long =
    date.atStartOfDay(ZoneId.systemDefault()).plusMinutes(minute.toLong()).toInstant().toEpochMilli()

@Composable
fun SchoolTab(d: Data, now: LocalDateTime) {
    val ctx = LocalContext.current
    val store = remember { AttendanceStore(ctx) }
    var ver by remember { mutableIntStateOf(0) }
    var weekOff by remember { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf<LocalDate?>(null) }

    val all = remember(ver) { store.all() }
    val today = now.toLocalDate()
    val nowMin = now.hour * 60 + now.minute
    val tv = all[today.toString()]
    val sum = Attendance.summarize(d, today, tv, nowMin, true)
    val cs = MaterialTheme.colorScheme
    val colors = ChartColors(
        cs.onSurface.toArgb(), cs.onSurfaceVariant.toArgb(), cs.primary.toArgb(),
        cs.secondary.copy(alpha = 0.35f).toArgb(), cs.outline.copy(alpha = 0.35f).toArgb(), cs.onPrimary.toArgb()
    )
    val state = when {
        tv == null -> 0
        tv.outMs == null -> 1
        else -> 2
    }

    val monday = today.with(DayOfWeek.MONDAY).plusWeeks(weekOff.toLong())
    val weekDates = (0..5).map { monday.plusDays(it.toLong()) }
    val summaries = weekDates.map { dt ->
        Attendance.summarize(d, dt, all[dt.toString()], nowMin, dt == today)
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Школа", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)

        // ---- кнопка ----
        Panel {
            Text(
                when (state) {
                    0 -> "Ты ещё не отметился сегодня"
                    1 -> "Ты в школе с ${fmt(sum.inMin ?: 0)} · уже ${fmtDur(sum.durMin)}"
                    else -> "Ушёл в ${fmt(sum.outMin ?: 0)} · в школе был ${fmtDur(sum.durMin)}"
                },
                color = cs.onSurface
            )
            Button(
                onClick = {
                    val msg = Attendance.toggle(ctx)
                    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                    ver++
                    WidgetUpdater.updateAll(ctx)
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    when (state) { 0 -> "Я пришёл в школу"; 1 -> "Я ухожу из школы"; else -> "Вернулся в школу" },
                    fontSize = 19.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Text("То же самое можно делать кнопкой-виджетом на рабочем столе.",
                fontSize = 12.sp, color = cs.onSurfaceVariant)
        }

        // ---- сегодня ----
        Panel {
            SectionTitle("Сегодня")
            Text("Пришёл: ${sum.arriveText}", color = cs.onSurface)
            if (sum.leaveText.isNotEmpty()) Text("Ушёл: ${sum.leaveText}", color = cs.onSurface)
            if (sum.inMin != null) Text("В школе: ${fmtDur(sum.durMin)}", color = cs.onSurface, fontWeight = FontWeight.SemiBold)
            if (sum.lessons.isNotEmpty()) Text(sum.lessons, color = cs.onSurfaceVariant)
            val slots = Logic.slotsOf(d, today.dayOfWeek.value - 1)
            val bmp = remember(ver, nowMin, d, colors.text) {
                Charts.day(slots, sum.inMin, sum.outMin ?: if (sum.inMin != null) nowMin else null, sum.outMin != null, colors)
            }
            Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height))
            Text("Серые блоки — уроки, цветная полоса — время в школе.", fontSize = 12.sp, color = cs.onSurfaceVariant)
        }

        // ---- неделя ----
        Panel {
            SectionTitle("График недели")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { weekOff-- }) { Text("←") }
                Text(
                    "${monday.dayOfMonth} ${MONTHS[monday.monthValue - 1]} – ${monday.plusDays(5).dayOfMonth} ${MONTHS[monday.plusDays(5).monthValue - 1]}",
                    Modifier.weight(1f), color = cs.onSurface, fontWeight = FontWeight.Medium
                )
                OutlinedButton(onClick = { weekOff++ }, enabled = weekOff < 0) { Text("→") }
            }
            val rows = weekDates.mapIndexed { i, dt ->
                val s = summaries[i]
                val slots = Logic.slotsOf(d, i)
                val sched = if (slots.isEmpty()) null else Pair(slots.first().bell.start, slots.last().bell.end)
                val end = s.outMin ?: if (s.inMin != null && dt == today) nowMin else null
                WeekRow("${DAY_NAMES[i]} ${dt.dayOfMonth}", sched, s.inMin, s.outMin, end, s.durMin)
            }
            val wb = remember(ver, nowMin, d, weekOff, colors.text) { Charts.week(rows, colors) }
            Image(wb.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(wb.width.toFloat() / wb.height))

            val withVisit = summaries.filter { it.inMin != null }
            if (withVisit.isEmpty()) {
                Text("За эту неделю отметок пока нет.", color = cs.onSurfaceVariant)
            } else {
                val total = withVisit.sumOf { it.durMin }
                val avgIn = withVisit.mapNotNull { it.inMin }.average().toInt()
                val outs = withVisit.mapNotNull { it.outMin }
                Text("Дней с отметкой: ${withVisit.size} · всего в школе: ${fmtDur(total)}", color = cs.onSurface)
                Text("В среднем: пришёл в ${fmt(avgIn)}" +
                    (if (outs.isNotEmpty()) ", ушёл в ${fmt(outs.average().toInt())}" else "") +
                    ", в школе ${fmtDur(total / withVisit.size)} в день", color = cs.onSurfaceVariant)
            }
        }

        // ---- по дням ----
        Panel {
            SectionTitle("По дням (нажми, чтобы поправить)")
            weekDates.forEachIndexed { i, dt ->
                val s = summaries[i]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant)
                        .clickable { edit = dt }.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("${DAY_NAMES[i]}, ${dt.dayOfMonth} ${MONTHS[dt.monthValue - 1]}", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                    if (s.inMin == null) {
                        Text("нет отметки", color = cs.onSurfaceVariant)
                    } else {
                        Text("Пришёл: ${s.arriveText}", color = cs.onSurface, fontSize = 14.sp)
                        if (s.leaveText.isNotEmpty()) Text("Ушёл: ${s.leaveText}", color = cs.onSurface, fontSize = 14.sp)
                        Text("В школе: ${fmtDur(s.durMin)}" + (if (s.lessons.isNotEmpty()) " · ${s.lessons}" else ""),
                            color = cs.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    val ed = edit
    if (ed != null) {
        val v = all[ed.toString()]
        var tin by remember(ed, ver) { mutableStateOf<Int?>(v?.let { minuteOf(it.inMs) }) }
        var tout by remember(ed, ver) { mutableStateOf<Int?>(v?.outMs?.let { minuteOf(it) }) }
        val valid = tin != null && (tout == null || tout!! > tin!!)
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text("${DAY_NAMES[ed.dayOfWeek.value - 1]}, ${ed.dayOfMonth} ${MONTHS[ed.monthValue - 1]}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OptTimeField("Пришёл", tin, { tin = it }, Modifier.fillMaxWidth())
                    OptTimeField("Ушёл (можно пусто)", tout, { tout = it }, Modifier.fillMaxWidth())
                    Text("Формат ЧЧ:ММ, например 07:55", fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    store.put(ed, Visit(msOf(ed, tin!!), tout?.let { msOf(ed, it) }))
                    ver++
                    WidgetUpdater.updateAll(ctx)
                    edit = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    if (v != null) TextButton(onClick = {
                        store.put(ed, null)
                        ver++
                        WidgetUpdater.updateAll(ctx)
                        edit = null
                    }) { Text("Удалить") }
                    TextButton(onClick = { edit = null }) { Text("Отмена") }
                }
            }
        )
    }
}
