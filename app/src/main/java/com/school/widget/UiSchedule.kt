package com.school.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun ScheduleTab(d: Data, up: (Data) -> Unit) {
    var mode by remember { mutableIntStateOf(0) }
    var day by remember { mutableIntStateOf((LocalDate.now().dayOfWeek.value - 1).coerceAtMost(5)) }

    Column {
        if (d.days.flatten().none { !it.empty }) {
            Panel(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("Сначала настрой своё расписание", fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("Выбери учебные дни, впиши предметы и кабинеты. Во вкладке «Звонки этого дня» можно изменить время и количество уроков. Дни без занятий оставь пустыми.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DAY_NAMES.take(6).forEachIndexed { i, n ->
                FilterChip(selected = day == i, onClick = { day = i }, label = { Text(n) }, modifier = Modifier.weight(1f))
            }
        }
        Row(Modifier.padding(horizontal = 12.dp)) { ChipsRow(listOf("Уроки", "Звонки этого дня"), mode) { mode = it } }
        if (mode == 0) LessonsEditor(d, day, up) else BellsEditor(d, day, up)
    }
}

@Composable
fun LessonsEditor(d: Data, day: Int, up: (Data) -> Unit) {
    val bells = d.dayBells[day]

    fun upd(i: Int, l: Lesson) {
        val days = d.days.toMutableList()
        val row = days[day].toMutableList()
        while (row.size <= i) row.add(Lesson())
        row[i] = l
        days[day] = row
        up(d.copy(days = days))
    }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(bells.size) { i ->
            val l = d.days[day].getOrElse(i) { Lesson() }
            val b = bells[i]
            Panel {
                Text("Урок ${i + 1} · ${fmt(b.start)}–${fmt(b.end)}", fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(l.name, { upd(i, l.copy(name = it)) }, label = { Text("Предмет") },
                        singleLine = true, modifier = Modifier.weight(2f))
                    OutlinedTextField(l.short, { upd(i, l.copy(short = it)) }, label = { Text("Коротко") },
                        singleLine = true, modifier = Modifier.weight(1.2f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(l.room1, { upd(i, l.copy(room1 = it)) }, label = { Text("Кабинет (группа 1)") },
                        singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(l.room2, { upd(i, l.copy(room2 = it)) }, label = { Text("Кабинет (группа 2)") },
                        singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Text("Пустое поле «Предмет» = урока нет. Если кабинет один на обе группы — второй оставь пустым.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BellsEditor(d: Data, day: Int, up: (Data) -> Unit) {
    val bells = d.dayBells[day]

    fun setBells(nb: List<Bell>) {
        val nd = d.dayBells.toMutableList()
        nd[day] = nb
        up(d.copy(dayBells = nd))
    }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Звонки для: ${DAY_FULL[day]} (формат ЧЧ:ММ). Настрой начало и конец каждого урока отдельно для этого дня. Количество уроков можно изменить кнопками ниже.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(bells.size) { i ->
            val b = bells[i]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${i + 1}", Modifier.width(24.dp), color = MaterialTheme.colorScheme.onBackground)
                TimeField("Начало", b.start, { m -> setBells(bells.toMutableList().also { l -> l[i] = b.copy(start = m) }) }, Modifier.weight(1f))
                TimeField("Конец", b.end, { m -> setBells(bells.toMutableList().also { l -> l[i] = b.copy(end = m) }) }, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val last = bells.lastOrNull()?.end ?: 470
                    setBells(bells + Bell(last + 5, last + 50))
                }) { Text("+ Урок") }
                OutlinedButton(onClick = { if (bells.size > 1) setBells(bells.dropLast(1)) }) { Text("− Последний") }
            }
        }
        item {
            OutlinedButton(onClick = { up(d.copy(dayBells = List(6) { bells })) }) {
                Text("Скопировать эти звонки на все дни")
            }
        }
    }
}
