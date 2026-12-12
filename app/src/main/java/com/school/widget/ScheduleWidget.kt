package com.school.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.Toast
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.max

abstract class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        WidgetUpdater.updateAll(context)
    }
}

class ScheduleWidget : BaseWidget()
class WideWidget : BaseWidget()
class MiniWidget : BaseWidget()

class AttendanceWidget : BaseWidget() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val msg = Attendance.toggle(context)
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            WidgetUpdater.updateAll(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.school.widget.TOGGLE"
    }
}

/** Раз в минуту (и после перезагрузки / смены времени) обновляет все виджеты, уведомления и напоминания */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetUpdater.refreshAll(context)
    }
}

object WidgetUpdater {
    const val ACTION_TICK = "com.school.widget.TICK"

    private val providers: List<Class<out BaseWidget>> = listOf(
        ScheduleWidget::class.java, WideWidget::class.java, MiniWidget::class.java, AttendanceWidget::class.java
    )

    fun refreshAll(ctx: Context) {
        updateAll(ctx)
        Reminder.scheduleNext(ctx)
    }

    private fun tickIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1, Intent(ctx, TickReceiver::class.java).setAction(ACTION_TICK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun updateAll(ctx: Context) {
        val data = Store(ctx).load()
        val now = LocalDateTime.now()
        val nowMin = now.hour * 60 + now.minute
        val info = Logic.compute(data, now.dayOfWeek.value - 1, nowMin)
        val mgr = AppWidgetManager.getInstance(ctx)
        val dens = ctx.resources.displayMetrics.density
        val img = if (data.style.useImage) BgImage.load(ctx) else null
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val toggle = PendingIntent.getBroadcast(
            ctx, 7, Intent(ctx, AttendanceWidget::class.java).setAction(AttendanceWidget.ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        var any = false
        for (cls in providers) {
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, cls))
            if (ids.isEmpty()) continue
            any = true
            val defW = if (cls == ScheduleWidget::class.java) 320 else if (cls == WideWidget::class.java) 160 else 72
            val defH = if (cls == ScheduleWidget::class.java) 130 else 72
            for (id in ids) {
                val o = mgr.getAppWidgetOptions(id)
                val wdp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).let { if (it <= 0) defW else it }
                val hdp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).let { if (it <= 0) defH else it }
                var w = (wdp * dens).toInt().coerceAtLeast(60)
                var h = (hdp * dens).toInt().coerceAtLeast(60)
                var scale = 1f
                if (max(w, h) > 1100) {
                    scale = 1100f / max(w, h)
                    w = (w * scale).toInt()
                    h = (h * scale).toInt()
                }
                val d2 = dens * scale
                val bmp: Bitmap = when (cls) {
                    WideWidget::class.java -> Renderer.wide(info, data.group, data.style, w, h, d2, img)
                    MiniWidget::class.java -> Renderer.mini(info, data.group, data.style, w, h, d2, img)
                    AttendanceWidget::class.java ->
                        Renderer.button(Attendance.btnState(ctx, nowMin), data.style, w, h, d2, img)
                    else -> Renderer.large(info, data.group, data.style, w, h, d2, img)
                }
                val rv = RemoteViews(ctx.packageName, R.layout.widget)
                rv.setImageViewBitmap(R.id.img, bmp)
                rv.setOnClickPendingIntent(R.id.root, if (cls == AttendanceWidget::class.java) toggle else open)
                mgr.updateAppWidget(id, rv)
            }
        }
        LockNotif.update(ctx, data, info)
        if (any || data.lockNotif) scheduleNext(ctx)
    }

    /** Обновление раз в минуту с 6:00 до 22:00, ночью — спим до 6:00 */
    fun scheduleNext(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        val next = if (now.hour in 6..21) {
            now.plusMinutes(1).withSecond(1).withNano(0)
        } else {
            val t = now.withHour(6).withMinute(0).withSecond(1).withNano(0)
            if (t.isAfter(now)) t else t.plusDays(1)
        }
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tickIntent(ctx))
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tickIntent(ctx))
        }
    }
}

/** Картинка для фона виджетов: копия из галереи хранится внутри приложения */
object BgImage {
    private var cache: Bitmap? = null
    private var stamp = 0L

    private fun file(ctx: Context) = File(ctx.filesDir, "bg.jpg")

    fun exists(ctx: Context) = file(ctx).exists()

    fun load(ctx: Context): Bitmap? {
        val f = file(ctx)
        if (!f.exists()) return null
        if (cache == null || f.lastModified() != stamp) {
            cache = BitmapFactory.decodeFile(f.path)
            stamp = f.lastModified()
        }
        return cache
    }

    fun save(ctx: Context, uri: Uri): Boolean {
        return try {
            val b1 = BitmapFactory.Options()
            b1.inJustDecodeBounds = true
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b1) }
            var sample = 1
            while (max(b1.outWidth, b1.outHeight) / sample > 1400) sample *= 2
            val b2 = BitmapFactory.Options()
            b2.inSampleSize = sample
            var bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b2) }
                ?: return false
            val rot = ctx.contentResolver.openInputStream(uri)?.use {
                when (android.media.ExifInterface(it).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL
                )) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
            if (rot != 0f) {
                val m = Matrix()
                m.postRotate(rot)
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            file(ctx).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            cache = null
            true
        } catch (e: Exception) {
            false
        }
    }

    fun clear(ctx: Context) {
        file(ctx).delete()
        cache = null
    }
}
