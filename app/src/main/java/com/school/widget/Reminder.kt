package com.school.widget

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val d = Store(context).load()
        if (d.remind.on) {
            Reminder.vibrate(context, d.remind.pattern)
            if (d.remind.notify) {
                Reminder.notifyNow(
                    context,
                    intent.getIntExtra("num", 0),
                    intent.getStringExtra("name").orEmpty(),
                    intent.getStringExtra("room").orEmpty(),
                    intent.getIntExtra("start", 0),
                    d.remind.minutes
                )
            }
        }
        Reminder.scheduleNext(context)
    }
}

object Reminder {
    private const val CH = "remind"

    private fun pi(ctx: Context, extras: Intent?): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).setAction("com.school.widget.REMIND")
        if (extras != null) i.putExtras(extras)
        return PendingIntent.getBroadcast(ctx, 2, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Ставит будильник на ближайшее напоминание (за N минут до урока) */
    fun scheduleNext(ctx: Context) {
        val d = Store(ctx).load()
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!d.remind.on) {
            am.cancel(pi(ctx, null))
            return
        }
        val now = LocalDateTime.now()
        for (off in 0..7) {
            val date: LocalDate = now.toLocalDate().plusDays(off.toLong())
            val slots = Logic.slotsOf(d, date.dayOfWeek.value - 1)
            val cands = if (d.remind.firstOnly) slots.take(1) else slots
            for (s in cands) {
                val t = date.atStartOfDay().plusMinutes((s.bell.start - d.remind.minutes).toLong())
                if (t.isAfter(now.plusSeconds(1))) {
                    val extras = Intent()
                        .putExtra("num", s.idx + 1)
                        .putExtra("name", s.lesson.name)
                        .putExtra("room", s.lesson.room(d.group))
                        .putExtra("start", s.bell.start)
                    val at = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    try {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(ctx, extras))
                    } catch (e: SecurityException) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(ctx, extras))
                    }
                    return
                }
            }
        }
        am.cancel(pi(ctx, null))
    }

    @Suppress("DEPRECATION")
    fun vibrate(ctx: Context, pattern: Int) {
        val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        val p = when (pattern) {
            0 -> longArrayOf(0, 300)
            2 -> longArrayOf(0, 900)
            3 -> longArrayOf(0, 150, 100, 150, 100, 150)
            else -> longArrayOf(0, 250, 150, 250)
        }
        v.vibrate(VibrationEffect.createWaveform(p, -1))
    }

    fun notifyNow(ctx: Context, num: Int, name: String, room: String, start: Int, lead: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        if (nm.getNotificationChannel(CH) == null) {
            val ch = NotificationChannel(CH, "Напоминание об уроке", NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null)
            ch.enableVibration(false)
            nm.createNotificationChannel(ch)
        }
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val roomTxt = if (room.isBlank()) "" else "каб. $room · "
        val n = Notification.Builder(ctx, CH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Урок $num: $name")
            .setContentText("Через $lead мин · $roomTxt" + "в ${fmt(start)}")
            .setAutoCancel(true)
            .setContentIntent(open)
            .setTimeoutAfter(10 * 60 * 1000L)
            .build()
        nm.notify(2001, n)
    }
}

/** Постоянное уведомление с обратным отсчётом — видно на экране блокировки без разблокировки */
object LockNotif {
    private const val CH = "lock"
    private const val ID = 1001

    fun update(ctx: Context, d: Data, info: Info) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val slot = info.slot
        if (!d.lockNotif || slot == null || (info.kind != Kind.LESSON && info.kind != Kind.BREAK) ||
            !nm.areNotificationsEnabled()
        ) {
            nm.cancel(ID)
            return
        }
        if (nm.getNotificationChannel(CH) == null) {
            val ch = NotificationChannel(CH, "Урок на экране блокировки", NotificationManager.IMPORTANCE_LOW)
            ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
        val room = slot.lesson.room(d.group)
        val roomTxt = if (room.isBlank()) "" else "каб. $room · "
        val n = slot.idx + 1
        val title: String
        val text: String
        val target: Int
        if (info.kind == Kind.LESSON) {
            title = roomTxt + slot.lesson.name
            text = "Урок $n · до перемены" + (info.next?.let { " · далее: ${it.slot.lesson.label()}" } ?: "")
            target = slot.bell.end
        } else {
            title = "Перемена · далее ${slot.lesson.name}"
            text = roomTxt + "урок $n в ${fmt(slot.bell.start)}"
            target = slot.bell.start
        }
        val endMs = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).plusMinutes(target.toLong())
            .toInstant().toEpochMilli()
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val nt = Notification.Builder(ctx, CH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS)
            .setShowWhen(true)
            .setWhen(endMs)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(open)
            .build()
        nm.notify(ID, nt)
    }
}
