package com.school.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min

class ChartColors(val text: Int, val sec: Int, val accent: Int, val block: Int, val grid: Int, val onAccent: Int)

data class WeekRow(
    val label: String,
    val sched: Pair<Int, Int>?,
    val inMin: Int?,
    val outMin: Int?,   // реально отмеченный уход
    val endMin: Int?,   // до куда рисовать полосу (уход или «сейчас»)
    val durMin: Int
)

object Charts {
    private fun p(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            isFakeBoldText = bold
            textAlign = align
        }

    /** График одного дня: уроки и время в школе на одной шкале */
    fun day(slots: List<Slot>, inMin: Int?, endMin: Int?, closed: Boolean, c: ChartColors): Bitmap {
        val w = 1000
        val h = 250
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        var lo = 420
        var hi = 960
        slots.firstOrNull()?.let { lo = min(lo, it.bell.start - 20) }
        slots.lastOrNull()?.let { hi = max(hi, it.bell.end + 20) }
        inMin?.let { lo = min(lo, it - 10); hi = max(hi, it + 10) }
        endMin?.let { hi = max(hi, it + 10) }
        lo = lo / 60 * 60
        hi = (hi + 59) / 60 * 60
        val left = 24f
        val right = 24f
        fun x(m: Int): Float = left + (m - lo) * (w - left - right) / (hi - lo)

        val grid = p(c.grid, 2f).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
        val lab = p(c.sec, 24f, false, Paint.Align.CENTER)
        for (hh in lo / 60..hi / 60) {
            val xx = x(hh * 60)
            cv.drawLine(xx, 40f, xx, 200f, grid)
            cv.drawText("$hh:00", xx, 26f, lab)
        }
        val blockP = p(c.block, 1f)
        val numP = p(c.text, 30f, true, Paint.Align.CENTER)
        for (s in slots) {
            val r = RectF(x(s.bell.start), 56f, max(x(s.bell.end) - 3f, x(s.bell.start) + 6f), 118f)
            cv.drawRoundRect(r, 10f, 10f, blockP)
            cv.drawText("${s.idx + 1}", (r.left + r.right) / 2f, 98f, numP)
        }
        if (inMin == null) {
            cv.drawText("нет отметки", w / 2f, 176f, p(c.sec, 30f, false, Paint.Align.CENTER))
        } else {
            val e = endMin ?: inMin
            val r = RectF(x(inMin), 140f, max(x(e), x(inMin) + 10f), 176f)
            cv.drawRoundRect(r, 18f, 18f, p(c.accent, 1f))
            cv.drawText(fmt(inMin), x(inMin), 222f, p(c.text, 26f, true, Paint.Align.CENTER))
            if (closed) cv.drawText(fmt(e), x(e), 222f, p(c.text, 26f, true, Paint.Align.CENTER))
        }
        return bmp
    }

    /** График недели: по строке на день, серая дорожка — уроки, цветная — время в школе */
    fun week(rows: List<WeekRow>, c: ChartColors): Bitmap {
        val w = 1000
        val rowH = 84
        val top = 46
        val h = top + rows.size * rowH + 8
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        var lo = 420
        var hi = 960
        for (r in rows) {
            r.sched?.let { lo = min(lo, it.first - 20); hi = max(hi, it.second + 20) }
            r.inMin?.let { lo = min(lo, it - 10) }
            r.endMin?.let { hi = max(hi, it + 10) }
        }
        lo = lo / 60 * 60
        hi = (hi + 59) / 60 * 60
        val left = 120f
        val right = 20f
        fun x(m: Int): Float = left + (m - lo) * (w - left - right) / (hi - lo)

        val grid = p(c.grid, 2f).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
        val lab = p(c.sec, 24f, false, Paint.Align.CENTER)
        for (hh in lo / 60..hi / 60) {
            val xx = x(hh * 60)
            cv.drawLine(xx, 36f, xx, h - 6f, grid)
            cv.drawText("$hh:00", xx, 26f, lab)
        }
        val blockP = p(c.block, 1f)
        val accP = p(c.accent, 1f)
        rows.forEachIndexed { i, r ->
            val y = (top + i * rowH).toFloat()
            cv.drawText(r.label, 0f, y + 54f, p(c.text, 28f, true))
            r.sched?.let { cv.drawRoundRect(RectF(x(it.first), y + 46f, x(it.second), y + 60f), 7f, 7f, blockP) }
            if (r.inMin != null) {
                val e = r.endMin ?: r.inMin
                cv.drawRoundRect(RectF(x(r.inMin), y + 36f, max(x(e), x(r.inMin) + 10f), y + 70f), 17f, 17f, accP)
                val txt = "${fmt(r.inMin)} – ${r.outMin?.let { fmt(it) } ?: "…"} · ${fmtDur(r.durMin)}"
                val tp = p(c.sec, 24f)
                val tw = tp.measureText(txt)
                cv.drawText(txt, max(left, min(x(r.inMin), w - right - tw)), y + 28f, tp)
            } else {
                cv.drawText("нет отметки", left + 8f, y + 58f, p(c.sec, 24f))
            }
        }
        return bmp
    }
}
