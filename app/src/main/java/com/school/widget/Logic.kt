package com.school.widget

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

val DAY_NAMES = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
val DAY_FULL = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
val MONTHS = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа",
    "сентября", "октября", "ноября", "декабря")

fun fmt(min: Int) = "%d:%02d".format(min / 60, min % 60)
fun fmtDur(min: Int) = if (min >= 60) "${min / 60}ч ${min % 60}м" else "${min}м"

fun minuteOf(ms: Long): Int {
    val t = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())
    return t.hour * 60 + t.minute
}

enum class Kind { LESSON, BREAK, DONE, FREE }
data class Slot(val idx: Int, val lesson: Lesson, val bell: Bell)
data class NextItem(val dayLabel: String?, val slot: Slot)
data class Info(
    val kind: Kind,
    val slot: Slot?,
    val minutes: Int,
    val frac: Float,          // сколько осталось (1 = всё, 0 = ничего)
    val next: NextItem?,
    val list: List<Slot>,
    val afterLesson: Boolean = false,
    val nowMin: Int = 0,
    val scheduleConfigured: Boolean = true
)

data class Texts(
    val part1: String, val part2: String, val title: String,
    val nLabel: String, val nValue: String, val ring: Boolean
)

object Logic {
    fun slotsOf(d: Data, day: Int): List<Slot> {
        val lessons = d.days.getOrNull(day) ?: return emptyList()
        val bells = d.dayBells.getOrNull(day) ?: return emptyList()
        return lessons.mapIndexedNotNull { i, l ->
            val b = bells.getOrNull(i)
            if (b != null && !l.empty) Slot(i, l, b) else null
        }
    }

    fun lbl(s: Slot, group: Int): String {
        val r = s.lesson.room(group)
        return s.lesson.label() + if (r.isBlank()) "" else " ($r)"
    }

    /** day: 0 = Пн ... 6 = Вс; now — минуты от полуночи */
    fun compute(d: Data, day: Int, now: Int): Info {
        val list = slotsOf(d, day)
        val scheduleConfigured = d.days.any { lessons -> lessons.any { !it.empty } }

        val cur = list.firstOrNull { now >= it.bell.start && now < it.bell.end }
        if (cur != null) {
            val k = list.indexOf(cur)
            val len = (cur.bell.end - cur.bell.start).coerceAtLeast(1)
            val left = cur.bell.end - now
            return Info(Kind.LESSON, cur, left, (left.toFloat() / len).coerceIn(0f, 1f),
                list.getOrNull(k + 1)?.let { NextItem(null, it) }, list, false, now, scheduleConfigured)
        }

        val up = list.firstOrNull { it.bell.start > now }
        if (up != null) {
            val k = list.indexOf(up)
            val prev = list.getOrNull(k - 1)
            val from = prev?.bell?.end ?: (up.bell.start - 60)
            val len = (up.bell.start - from).coerceAtLeast(1)
            val left = up.bell.start - now
            return Info(Kind.BREAK, up, left, (left.toFloat() / len).coerceIn(0f, 1f), null, list, prev != null, now, scheduleConfigured)
        }

        var next: NextItem? = null
        for (i in 1..7) {
            val dd = (day + i) % 7
            val l = slotsOf(d, dd)
            if (l.isNotEmpty()) {
                next = NextItem(if (i == 1) "Завтра" else DAY_NAMES[dd], l.first())
                break
            }
        }
        return Info(if (list.isEmpty()) Kind.FREE else Kind.DONE, null, 0, 0f, next, list, false, now, scheduleConfigured)
    }

    fun texts(info: Info, group: Int): Texts {
        if (!info.scheduleConfigured) {
            return Texts("", "НАСТРОЙТЕ РАСПИСАНИЕ", "Добавьте свои предметы", "Начните с вкладки:", "«Уроки»", false)
        }
        val slot = info.slot
        val room = slot?.lesson?.room(group).orEmpty()
        val part1 = if (room.isBlank()) "" else "каб. $room  "
        return when (info.kind) {
            Kind.LESSON -> Texts(part1, "УРОК ${slot!!.idx + 1}", slot.lesson.name, "Далее:",
                info.next?.let { lbl(it.slot, group) } ?: "это последний", true)
            Kind.BREAK -> Texts(part1, (if (info.afterLesson) "ПЕРЕМЕНА → " else "") + "УРОК ${slot!!.idx + 1}",
                slot.lesson.name, "Урок начнётся:", "в ${fmt(slot.bell.start)}", true)
            Kind.DONE, Kind.FREE -> Texts(
                "", if (info.kind == Kind.DONE) "УРОКИ ЗАКОНЧИЛИСЬ" else "ВЫХОДНОЙ",
                if (info.kind == Kind.DONE) "Свободен" else "Отдыхаем",
                info.next?.let { "${it.dayLabel}:" }.orEmpty(),
                info.next?.let { lbl(it.slot, group) + " в ${fmt(it.slot.bell.start)}" }.orEmpty(),
                false
            )
        }
    }

    fun lessonsLeft(info: Info) = info.list.count { it.bell.end > info.nowMin }

    fun minToEnd(info: Info): Int? {
        val last = info.list.lastOrNull() ?: return null
        val m = last.bell.end - info.nowMin
        return if (m > 0) m else null
    }
}
