package com.school.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Lesson(
    val name: String = "",
    val short: String = "",
    val room1: String = "",
    val room2: String = ""
) {
    val empty get() = name.isBlank()
    fun label() = short.ifBlank { name }
    fun room(group: Int) = if (group == 2 && room2.isNotBlank()) room2 else room1
}

data class Bell(val start: Int, val end: Int) // минуты от полуночи

data class Style(
    val bg: Int = 0x000000,
    val bg2: Int = 0x7A1F45,
    val gradient: Boolean = false,
    val gradAngle: Int = 2,          // 0 →, 1 ↓, 2 ↘
    val text: Int = 0xFFFFFF,
    val sec: Int = 0x9A9A9A,
    val accent: Int = 0xFF3B4A,
    val bgAlpha: Float = 1f,
    val useImage: Boolean = false,
    val imageDim: Float = 0.45f,
    val corner: Float = 28f,
    val border: Float = 0f,
    val font: Int = 0,               // 0 обычный, 1 с засечками, 2 моно, 3 узкий, 4 тонкий
    val fontScale: Float = 1f,
    val listScale: Float = 1f,
    val ringWidth: Float = 0.22f,
    val ringRound: Boolean = true,
    val ringElapsed: Boolean = false,
    val leftFrac: Float = 0.56f,
    val showRing: Boolean = true,
    val showList: Boolean = true,
    val showNext: Boolean = true,
    val showRoomInList: Boolean = true,
    val showUnit: Boolean = true,
    val bold: Boolean = true,
    val wideExtra: Int = 0           // 0 кабинет и время, 1 осталось уроков, 2 до конца занятий
)

data class Remind(
    val on: Boolean = false,
    val minutes: Int = 5,
    val firstOnly: Boolean = false,
    val pattern: Int = 1,            // 0 короткая, 1 двойная, 2 длинная, 3 тройная
    val notify: Boolean = true
)

data class Data(
    val group: Int,
    val dayBells: List<List<Bell>>,  // 6 дней (Пн..Сб)
    val days: List<List<Lesson>>,    // 6 дней, индекс = номер урока - 1
    val style: Style,
    val remind: Remind = Remind(),
    val lockNotif: Boolean = false,
    val profileName: String = ""
)

fun Int.opaque() = this or (0xFF shl 24)

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("school", Context.MODE_PRIVATE)

    fun load(): Data {
        val s = p.getString("data", null) ?: return Defaults.data()
        return try { parse(JSONObject(s)) } catch (e: Exception) { Defaults.data() }
    }

    fun save(d: Data) {
        p.edit().putString("data", toJson(d).toString()).apply()
    }

    private fun styleJson(s: Style) = JSONObject()
        .put("bg", s.bg).put("bg2", s.bg2).put("gradient", s.gradient).put("gradAngle", s.gradAngle)
        .put("text", s.text).put("sec", s.sec).put("accent", s.accent)
        .put("bgAlpha", s.bgAlpha.toDouble()).put("useImage", s.useImage).put("imageDim", s.imageDim.toDouble())
        .put("corner", s.corner.toDouble()).put("border", s.border.toDouble()).put("font", s.font)
        .put("fontScale", s.fontScale.toDouble()).put("listScale", s.listScale.toDouble())
        .put("ringWidth", s.ringWidth.toDouble()).put("ringRound", s.ringRound).put("ringElapsed", s.ringElapsed)
        .put("leftFrac", s.leftFrac.toDouble()).put("showRing", s.showRing).put("showList", s.showList)
        .put("showNext", s.showNext).put("showRoomInList", s.showRoomInList).put("showUnit", s.showUnit)
        .put("bold", s.bold).put("wideExtra", s.wideExtra)

    private fun toJson(d: Data): JSONObject {
        val o = JSONObject()
        o.put("group", d.group)
        o.put("profileName", d.profileName)
        o.put("dayBells", JSONArray().also { all ->
            d.dayBells.forEach { day ->
                all.put(JSONArray().also { a -> day.forEach { a.put(JSONArray().put(it.start).put(it.end)) } })
            }
        })
        o.put("days", JSONArray().also { da ->
            d.days.forEach { day ->
                da.put(JSONArray().also { la ->
                    day.forEach { l ->
                        la.put(JSONObject().put("n", l.name).put("s", l.short).put("r1", l.room1).put("r2", l.room2))
                    }
                })
            }
        })
        o.put("style", styleJson(d.style))
        o.put("remind", JSONObject()
            .put("on", d.remind.on).put("minutes", d.remind.minutes).put("firstOnly", d.remind.firstOnly)
            .put("pattern", d.remind.pattern).put("notify", d.remind.notify))
        o.put("lockNotif", d.lockNotif)
        return o
    }

    private fun styleFrom(o: JSONObject?): Style {
        val d = Style()
        if (o == null) return d
        fun f(k: String, v: Float) = o.optDouble(k, v.toDouble()).toFloat()
        return Style(
            bg = o.optInt("bg", d.bg), bg2 = o.optInt("bg2", d.bg2),
            gradient = o.optBoolean("gradient", d.gradient), gradAngle = o.optInt("gradAngle", d.gradAngle),
            text = o.optInt("text", d.text), sec = o.optInt("sec", d.sec), accent = o.optInt("accent", d.accent),
            bgAlpha = f("bgAlpha", d.bgAlpha), useImage = o.optBoolean("useImage", d.useImage),
            imageDim = f("imageDim", d.imageDim), corner = f("corner", d.corner), border = f("border", d.border),
            font = o.optInt("font", d.font), fontScale = f("fontScale", d.fontScale), listScale = f("listScale", d.listScale),
            ringWidth = f("ringWidth", d.ringWidth), ringRound = o.optBoolean("ringRound", d.ringRound),
            ringElapsed = o.optBoolean("ringElapsed", d.ringElapsed), leftFrac = f("leftFrac", d.leftFrac),
            showRing = o.optBoolean("showRing", d.showRing), showList = o.optBoolean("showList", d.showList),
            showNext = o.optBoolean("showNext", d.showNext), showRoomInList = o.optBoolean("showRoomInList", d.showRoomInList),
            showUnit = o.optBoolean("showUnit", d.showUnit), bold = o.optBoolean("bold", d.bold),
            wideExtra = o.optInt("wideExtra", d.wideExtra)
        )
    }

    private fun parse(o: JSONObject): Data {
        val def = Defaults.data()
        val bells: List<List<Bell>> = o.optJSONArray("dayBells")?.let { arr ->
            (0 until arr.length()).map { i ->
                val ba = arr.getJSONArray(i)
                (0 until ba.length()).map { j -> Bell(ba.getJSONArray(j).getInt(0), ba.getJSONArray(j).getInt(1)) }
            }
        } ?: def.dayBells   // старый формат: используем нейтральный шаблон звонков.
        val days = o.getJSONArray("days").let { da ->
            (0 until da.length()).map { i ->
                val la = da.getJSONArray(i)
                (0 until la.length()).map { j ->
                    val l = la.getJSONObject(j)
                    Lesson(l.optString("n"), l.optString("s"), l.optString("r1"), l.optString("r2"))
                }
            }
        }
        val ro = o.optJSONObject("remind")
        val rd = Remind()
        val remind = if (ro == null) rd else Remind(
            on = ro.optBoolean("on", rd.on), minutes = ro.optInt("minutes", rd.minutes),
            firstOnly = ro.optBoolean("firstOnly", rd.firstOnly), pattern = ro.optInt("pattern", rd.pattern),
            notify = ro.optBoolean("notify", rd.notify)
        )
        return Data(
            group = o.optInt("group", 0).coerceIn(0, 2),
            dayBells = (0 until 6).map { bells.getOrElse(it) { def.dayBells[it] } },
            days = (0 until 6).map { days.getOrElse(it) { emptyList() } },
            style = styleFrom(o.optJSONObject("style")),
            remind = remind,
            lockNotif = o.optBoolean("lockNotif", false),
            profileName = o.optString("profileName", "")
        )
    }
}

object Defaults {
    // Neutral editable template: users should set times to match their own school.
    private const val FIRST_LESSON_START = 8 * 60
    private const val LESSON_LENGTH = 45
    private const val BREAK_LENGTH = 10
    private const val LESSONS_PER_DAY = 8

    private fun defaultBells(): List<Bell> = (0 until LESSONS_PER_DAY).map { index ->
        val start = FIRST_LESSON_START + index * (LESSON_LENGTH + BREAK_LENGTH)
        Bell(start, start + LESSON_LENGTH)
    }

    fun data(): Data {
        val dayBells = List(6) { defaultBells() }
        val days = List(6) { List(LESSONS_PER_DAY) { Lesson() } }
        return Data(
            group = 0,
            dayBells = dayBells,
            days = days,
            style = Style(),
            profileName = ""
        )
    }
}
