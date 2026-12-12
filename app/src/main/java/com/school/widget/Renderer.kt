package com.school.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min

/** Состояние кнопки отметки: kind 0 — не в школе, 1 — в школе, 2 — ушёл */
data class BtnState(val kind: Int, val inMin: Int, val outMin: Int, val durMin: Int)

object Renderer {

    private fun face(st: Style, bold: Boolean): Typeface {
        val s = if (bold) Typeface.BOLD else Typeface.NORMAL
        return when (st.font) {
            1 -> Typeface.create(Typeface.SERIF, s)
            2 -> Typeface.create(Typeface.MONOSPACE, s)
            3 -> Typeface.create("sans-serif-condensed", s)
            4 -> Typeface.create("sans-serif-light", s)
            else -> Typeface.create(Typeface.DEFAULT, s)
        }
    }

    private fun pt(st: Style, color: Int, size: Float, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = face(st, bold)
        }

    private fun fit(t: String, p: Paint, maxW: Float): String {
        if (maxW <= 0f || p.measureText(t) <= maxW) return t
        val n = p.breakText(t, true, (maxW - p.measureText("…")).coerceAtLeast(0f), null)
        return t.take(n) + "…"
    }

    private fun shrink(p: Paint, t: String, maxW: Float, minSize: Float) {
        while (p.measureText(t) > maxW && p.textSize > minSize) p.textSize = p.textSize * 0.94f
    }

    private fun background(c: Canvas, w: Int, h: Int, st: Style, density: Float, img: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val rad = min(st.corner * density, min(wf, hf) / 2f)
        val rect = RectF(0f, 0f, wf, hf)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (st.useImage && img != null) {
            val sc = max(wf / img.width, hf / img.height)
            val m = Matrix()
            m.setScale(sc, sc)
            m.postTranslate((wf - img.width * sc) / 2f, (hf - img.height * sc) / 2f)
            val sh = BitmapShader(img, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            sh.setLocalMatrix(m)
            p.shader = sh
            c.drawRoundRect(rect, rad, rad, p)
            val dim = Paint(Paint.ANTI_ALIAS_FLAG)
            dim.color = st.bg.opaque()
            dim.alpha = (st.imageDim * 255).toInt().coerceIn(0, 255)
            c.drawRoundRect(rect, rad, rad, dim)
        } else {
            if (st.gradient) {
                val x1 = if (st.gradAngle == 1) 0f else wf
                val y1 = if (st.gradAngle == 0) 0f else hf
                p.shader = LinearGradient(0f, 0f, x1, y1, st.bg.opaque(), st.bg2.opaque(), Shader.TileMode.CLAMP)
            } else {
                p.color = st.bg.opaque()
            }
            p.alpha = (st.bgAlpha * 255).toInt().coerceIn(0, 255)
            c.drawRoundRect(rect, rad, rad, p)
        }
        if (st.border > 0f) {
            val bw = st.border * density
            val bp = Paint(Paint.ANTI_ALIAS_FLAG)
            bp.style = Paint.Style.STROKE
            bp.strokeWidth = bw
            bp.color = st.accent.opaque()
            bp.alpha = 170
            val r2 = max(rad - bw / 2f, 0f)
            c.drawRoundRect(RectF(bw / 2f, bw / 2f, wf - bw / 2f, hf - bw / 2f), r2, r2, bp)
        }
    }

    private fun drawRing(c: Canvas, st: Style, cx: Float, cy: Float, r: Float, frac: Float) {
        val sw = r * st.ringWidth * 1.4f
        val rr = r - sw / 2f
        val oval = RectF(cx - rr, cy - rr, cx + rr, cy + rr)
        val track = Paint(Paint.ANTI_ALIAS_FLAG)
        track.style = Paint.Style.STROKE
        track.strokeWidth = sw
        track.color = st.sec.opaque()
        track.alpha = 70
        c.drawOval(oval, track)
        val arc = Paint(Paint.ANTI_ALIAS_FLAG)
        arc.style = Paint.Style.STROKE
        arc.strokeWidth = sw
        arc.color = st.accent.opaque()
        arc.strokeCap = if (st.ringRound) Paint.Cap.ROUND else Paint.Cap.BUTT
        val f = if (st.ringElapsed) 1f - frac else frac
        if (f > 0.004f) c.drawArc(oval, -90f, 360f * f, false, arc)
    }

    private fun drawRingNumber(c: Canvas, st: Style, cx: Float, cy: Float, r: Float, minutes: Int) {
        val num = minutes.toString()
        val ns = r * (if (num.length >= 3) 0.65f else 0.85f)
        val np = pt(st, st.text.opaque(), ns, true)
        np.textAlign = Paint.Align.CENTER
        if (st.showUnit) {
            val base = cy + ns * 0.18f
            c.drawText(num, cx, base, np)
            val up = pt(st, st.sec.opaque(), r * 0.28f)
            up.textAlign = Paint.Align.CENTER
            c.drawText("мин", cx, base + r * 0.38f, up)
        } else {
            c.drawText(num, cx, cy + ns * 0.35f, np)
        }
    }

    // ---------------- большой виджет ----------------

    fun large(info: Info, group: Int, st: Style, w: Int, h: Int, density: Float, img: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, w, h, st, density, img)
        val wf = w.toFloat()
        val hf = h.toFloat()
        val fs = st.fontScale
        val cText = st.text.opaque()
        val cSec = st.sec.opaque()
        val cAcc = st.accent.opaque()
        val t = Logic.texts(info, group)

        val pad = hf * 0.09f
        val hasList = st.showList && info.list.isNotEmpty()
        val leftEnd = if (hasList) wf * st.leftFrac else wf
        val maxW = leftEnd - pad * 1.5f

        var hs = hf * 0.085f * fs
        var hp1 = pt(st, cSec, hs)
        var hp2 = pt(st, cAcc, hs, true)
        while (hp1.measureText(t.part1) + hp2.measureText(t.part2) > maxW && hs > hf * 0.04f) {
            hs *= 0.94f
            hp1 = pt(st, cSec, hs)
            hp2 = pt(st, cAcc, hs, true)
        }
        val y1 = hf * 0.25f
        c.drawText(t.part1, pad, y1, hp1)
        c.drawText(t.part2, pad + hp1.measureText(t.part1), y1, hp2)

        val tp = pt(st, cText, hf * 0.18f * fs, st.bold)
        shrink(tp, t.title, maxW, hf * 0.06f)
        c.drawText(t.title, pad, y1 + tp.textSize * 1.25f, tp)

        val r = hf * 0.15f
        val cx = pad + r
        val cy = hf * 0.77f
        val showRing = t.ring && st.showRing
        if (showRing) {
            drawRing(c, st, cx, cy, r, info.frac)
            drawRingNumber(c, st, cx, cy, r, info.minutes)
        }

        if (st.showNext && t.nLabel.isNotEmpty()) {
            val nx = if (showRing) cx + r + pad * 0.7f else pad
            val avail = leftEnd - pad * 0.5f - nx
            val lp = pt(st, cSec, hf * 0.07f * fs)
            val vp = pt(st, cText, hf * 0.09f * fs, st.bold)
            c.drawText(fit(t.nLabel, lp, avail), nx, cy - lp.textSize * 0.1f, lp)
            c.drawText(fit(t.nValue, vp, avail), nx, cy + vp.textSize * 1.1f, vp)
        }

        if (hasList) {
            val lx = wf * st.leftFrac + pad * 0.2f
            val lw = wf - lx - pad
            val count = info.list.size
            val availH = hf - pad * 1.6f
            val ls = minOf(hf * 0.085f * fs * st.listScale, availH / count * 0.72f)
            val lh = minOf(availH / count, ls * 1.75f)
            var y = (hf - lh * count) / 2f + lh / 2f + ls * 0.35f
            val hi = info.slot?.idx ?: -1
            for (s in info.list) {
                val active = s.idx == hi
                val p = pt(st, if (active) cAcc else cSec, ls, active && st.bold)
                val room = s.lesson.room(group)
                val txt = "${s.idx + 1}. ${s.lesson.label()}" +
                    (if (st.showRoomInList && room.isNotBlank()) " ($room)" else "")
                c.drawText(fit(txt, p, lw), lx, y, p)
                y += lh
            }
        }
        return bmp
    }

    // ---------------- 2×1 ----------------

    fun wide(info: Info, group: Int, st: Style, w: Int, h: Int, density: Float, img: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, w, h, st, density, img)
        val wf = w.toFloat()
        val hf = h.toFloat()
        val fs = st.fontScale
        val cText = st.text.opaque()
        val cSec = st.sec.opaque()
        val cAcc = st.accent.opaque()
        val t = Logic.texts(info, group)

        val pad = hf * 0.14f
        val r = hf * 0.34f
        val cx = pad + r
        val cy = hf / 2f
        var tx = pad
        if (t.ring && st.showRing) {
            drawRing(c, st, cx, cy, r, info.frac)
            drawRingNumber(c, st, cx, cy, r, info.minutes)
            tx = cx + r + pad * 0.9f
        } else if (t.ring) {
            tx = pad
        }
        val maxW = wf - tx - pad

        val target: Slot? = when (info.kind) {
            Kind.BREAK -> info.slot
            else -> info.next?.slot
        }
        val lineA = if (!info.scheduleConfigured) "Настройте расписание" else when (info.kind) {
            Kind.LESSON -> "до звонка"
            Kind.BREAK -> "до урока ${info.slot!!.idx + 1}"
            else -> info.next?.dayLabel?.let { "$it:" } ?: (if (info.kind == Kind.DONE) "уроки закончились" else "выходной")
        }
        val lineB = if (!info.scheduleConfigured) "Добавьте предметы во вкладке «Уроки»" else
            (target?.lesson?.name ?: (if (info.kind == Kind.LESSON) "последний урок" else "—"))
        val lineC = if (!info.scheduleConfigured) "" else when (st.wideExtra) {
            1 -> "осталось уроков: ${Logic.lessonsLeft(info)}"
            2 -> Logic.minToEnd(info)?.let { "до конца: ${fmtDur(it)}" } ?: ""
            else -> target?.let { s ->
                val rm = s.lesson.room(group)
                (if (rm.isBlank()) "" else "каб. $rm · ") + "${fmt(s.bell.start)}–${fmt(s.bell.end)}"
            } ?: ""
        }

        val pa = pt(st, cAcc, hf * 0.15f * fs, true)
        val pb = pt(st, cText, hf * 0.23f * fs, st.bold)
        val pc = pt(st, cSec, hf * 0.14f * fs)
        shrink(pb, lineB, maxW, hf * 0.09f)
        val top = hf / 2f - (pa.textSize * 1.1f + pb.textSize * 1.25f + pc.textSize * 1.2f) / 2f
        val yA = top + pa.textSize
        val yB = yA + pb.textSize * 1.2f
        val yC = yB + pc.textSize * 1.25f
        c.drawText(fit(lineA, pa, maxW), tx, yA, pa)
        c.drawText(fit(lineB, pb, maxW), tx, yB, pb)
        if (lineC.isNotEmpty()) c.drawText(fit(lineC, pc, maxW), tx, yC, pc)
        return bmp
    }

    // ---------------- 1×1 ----------------

    fun mini(info: Info, group: Int, st: Style, w: Int, h: Int, density: Float, img: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, w, h, st, density, img)
        val r = min(w, h) * 0.36f
        val cx = w / 2f
        val cy = h / 2f
        if (info.kind == Kind.LESSON || info.kind == Kind.BREAK) {
            if (st.showRing) drawRing(c, st, cx, cy, r, info.frac)
            drawRingNumber(c, st, cx, cy, r, info.minutes)
        } else {
            val p = pt(st, st.accent.opaque(), r * 1.1f, true)
            p.textAlign = Paint.Align.CENTER
            c.drawText(if (info.kind == Kind.DONE) "✓" else "—", cx, cy + p.textSize * 0.35f, p)
        }
        return bmp
    }

    // ---------------- кнопка «Пришёл / Ушёл» ----------------

    fun button(b: BtnState, st: Style, w: Int, h: Int, density: Float, img: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        background(c, w, h, st, density, img)
        val m = min(w, h).toFloat()
        val pad = m * 0.12f
        val cSec = st.sec.opaque()
        val cAcc = st.accent.opaque()

        val top = pt(st, cSec, m * 0.11f, true)
        c.drawText("ШКОЛА", pad, pad + top.textSize, top)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        dot.color = if (b.kind == 1) 0xFF3DDC97.toInt() else cSec
        c.drawCircle(w - pad - m * 0.04f, pad + top.textSize * 0.5f, m * 0.045f, dot)

        val label = when (b.kind) { 0 -> "Пришёл"; 1 -> "Ушёл"; else -> "Вернулся" }
        val mid = pt(st, cAcc, m * 0.23f, true)
        mid.textAlign = Paint.Align.CENTER
        shrink(mid, label, w - pad * 2f, m * 0.1f)
        c.drawText(label, w / 2f, h / 2f + mid.textSize * 0.3f, mid)

        val sub = when (b.kind) {
            0 -> "отметиться"
            1 -> "с ${fmt(b.inMin)} · ${fmtDur(b.durMin)}"
            else -> "ушёл в ${fmt(b.outMin)}"
        }
        val bp = pt(st, cSec, m * 0.1f)
        bp.textAlign = Paint.Align.CENTER
        c.drawText(fit(sub, bp, w - pad * 2f), w / 2f, h - pad, bp)
        return bmp
    }
}
