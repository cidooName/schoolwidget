package com.school.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

data class Visit(val inMs: Long, val outMs: Long?)

class AttendanceStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("attendance", Context.MODE_PRIVATE)

    fun all(): Map<String, Visit> {
        val s = p.getString("v", null) ?: return emptyMap()
        return try {
            val o = JSONObject(s)
            o.keys().asSequence().associateWith { k ->
                val a = o.getJSONArray(k)
                Visit(a.getLong(0), if (a.getLong(1) < 0) null else a.getLong(1))
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun get(d: LocalDate): Visit? = all()[d.toString()]

    fun put(d: LocalDate, v: Visit?) {
        val m = all().toMutableMap()
        if (v == null) m.remove(d.toString()) else m[d.toString()] = v
        val o = JSONObject()
        m.forEach { (k, vis) -> o.put(k, JSONArray().put(vis.inMs).put(vis.outMs ?: -1L)) }
        p.edit().putString("v", o.toString()).apply()
    }

    fun clear() {
        p.edit().remove("v").apply()
    }
}

data class DaySummary(
    val inMin: Int?, val outMin: Int?, val durMin: Int,
    val arriveText: String, val leaveText: String, val lessons: String
)

object Attendance {

    fun describeArrival(d: Data, day: Int, t: Int): String {
        val s = Logic.slotsOf(d, day)
        if (s.isEmpty()) return "в этот день уроков нет"
        val first = s.first()
        if (t < first.bell.start) return "к ${first.idx + 1} уроку, за ${first.bell.start - t} мин до начала"
        s.forEachIndexed { k, sl ->
            val n = sl.idx + 1
            if (t >= sl.bell.start && t < sl.bell.end) {
                return if (t == sl.bell.start) "к ${n} уроку, ровно к началу"
                else "на ${n} уроке, опоздание ${t - sl.bell.start} мин"
            }
            val nxt = s.getOrNull(k + 1)
            if (nxt != null && t >= sl.bell.end && t < nxt.bell.start) return "на перемене перед ${nxt.idx + 1} уроком"
        }
        return "после всех уроков"
    }

    fun describeLeave(d: Data, day: Int, t: Int): String {
        val s = Logic.slotsOf(d, day)
        if (s.isEmpty()) return ""
        if (t <= s.first().bell.start) return "до начала уроков"
        s.forEachIndexed { k, sl ->
            val n = sl.idx + 1
            if (t > sl.bell.start && t < sl.bell.end) return "ушёл с ${n} урока, до звонка ${sl.bell.end - t} мин"
            val nxt = s.getOrNull(k + 1)
            if (t >= sl.bell.end && (nxt == null || t <= nxt.bell.start)) {
                return if (nxt == null) "после ${n} урока (последнего)" else "после ${n} урока"
            }
        }
        return ""
    }

    fun summarize(d: Data, date: LocalDate, v: Visit?, nowMin: Int, isToday: Boolean): DaySummary {
        val day = date.dayOfWeek.value - 1
        val inMin = v?.let { minuteOf(it.inMs) }
        val outMin = v?.outMs?.let { minuteOf(it) }
        val effOut = outMin ?: if (isToday) nowMin else null
        val dur = if (inMin != null && effOut != null) max(0, effOut - inMin) else 0
        val arrive = if (inMin != null) "${fmt(inMin)} — ${describeArrival(d, day, inMin)}" else "нет отметки"
        val leave = when {
            outMin != null -> "${fmt(outMin)} — ${describeLeave(d, day, outMin)}"
            inMin != null && isToday -> "ещё в школе"
            inMin != null -> "уход не отмечен"
            else -> ""
        }
        val slots = Logic.slotsOf(d, day)
        val lessons = if (inMin != null && effOut != null && slots.isNotEmpty()) {
            val a = slots.count { min(it.bell.end, effOut) - max(it.bell.start, inMin) > 0 }
            "Застал уроков: $a из ${slots.size}"
        } else ""
        return DaySummary(inMin, outMin, dur, arrive, leave, lessons)
    }

    fun btnState(ctx: Context, nowMin: Int): BtnState {
        val v = AttendanceStore(ctx).get(LocalDate.now()) ?: return BtnState(0, 0, 0, 0)
        val i = minuteOf(v.inMs)
        val out = v.outMs
        return if (out == null) BtnState(1, i, 0, max(0, nowMin - i))
        else {
            val o = minuteOf(out)
            BtnState(2, i, o, max(0, o - i))
        }
    }

    /** Нажатие кнопки «пришёл / ушёл / вернулся». Возвращает текст для уведомления. */
    fun toggle(ctx: Context): String {
        val st = AttendanceStore(ctx)
        val today = LocalDate.now()
        val nowMs = System.currentTimeMillis()
        val nowMin = minuteOf(nowMs)
        val day = today.dayOfWeek.value - 1
        val data = Store(ctx).load()
        val v = st.get(today)
        return when {
            v == null -> {
                st.put(today, Visit(nowMs, null))
                "Пришёл в ${fmt(nowMin)} · ${describeArrival(data, day, nowMin)}"
            }
            v.outMs == null -> {
                st.put(today, Visit(v.inMs, nowMs))
                val dur = max(0, nowMin - minuteOf(v.inMs))
                "Ушёл в ${fmt(nowMin)} · ${describeLeave(data, day, nowMin)} · в школе ${fmtDur(dur)}"
            }
            else -> {
                st.put(today, Visit(v.inMs, null))
                "Вернулся в школу"
            }
        }
    }
}
