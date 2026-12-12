package com.school.widget

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MoreTab(d: Data, up: (Data) -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var askReset by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val r = d.remind
    val firstStart = d.dayBells.firstOrNull()?.firstOrNull()?.start ?: 480

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ещё", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)

        Panel {
            SectionTitle("Моё расписание")
            OutlinedTextField(
                value = d.profileName,
                onValueChange = { up(d.copy(profileName = it.take(32))) },
                label = { Text("Название или класс") },
                placeholder = { Text("Например, 10А или колледж") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Это название отображается в приложении. Расписание и настройки хранятся на этом устройстве.",
                fontSize = 12.sp, color = cs.onSurfaceVariant)
            SectionTitle("Разделение на подгруппы")
            ChipsRow(listOf("Не делить", "Группа 1", "Группа 2"), d.group.coerceIn(0, 2)) {
                up(d.copy(group = it))
            }
            Text("Выбери группу, если для одной и той же пары предусмотрены разные кабинеты. Если разделения нет — оставь «Не делить».",
                fontSize = 12.sp, color = cs.onSurfaceVariant)
        }

        Panel {
            SectionTitle("Напоминание перед уроком")
            SwitchRow("Вибрация перед уроком", r.on) {
                if (it) askNotif()
                up(d.copy(remind = r.copy(on = it)))
            }
            if (r.on) {
                SliderRow("За сколько минут до начала", r.minutes.toFloat(), 1f..30f, { "${it.toInt()} мин" }) {
                    up(d.copy(remind = r.copy(minutes = it.toInt())))
                }
                SwitchRow("Только перед первым уроком дня", r.firstOnly) { up(d.copy(remind = r.copy(firstOnly = it))) }
                SwitchRow("Показывать уведомление", r.notify) {
                    if (it) askNotif()
                    up(d.copy(remind = r.copy(notify = it)))
                }
                Text("Рисунок вибрации")
                ChipsRow(listOf("Короткая", "Двойная", "Длинная", "Тройная"), r.pattern) {
                    up(d.copy(remind = r.copy(pattern = it)))
                    Reminder.vibrate(ctx, it)
                }
                OutlinedButton(onClick = { Reminder.vibrate(ctx, r.pattern) }) { Text("Проверить вибрацию") }
                Text("Пример: первый урок в ${fmt(firstStart)} → сигнал в ${fmt(firstStart - r.minutes)}.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }

        Panel {
            SectionTitle("Экран блокировки")
            SwitchRow("Показывать урок и таймер на экране блокировки", d.lockNotif) {
                if (it) askNotif()
                up(d.copy(lockNotif = it))
            }
            Text("Включается постоянное уведомление: кабинет, предмет и живой обратный отсчёт до перемены. " +
                "Видно без разблокировки (если в настройках экрана блокировки разрешено показывать уведомления).",
                fontSize = 12.sp, color = cs.onSurfaceVariant)
            Text("Виджеты тоже помечены как доступные для экрана блокировки. Если твоя прошивка это поддерживает: " +
                "Настройки → Экран блокировки и обои → добавить виджет → «Расписание».",
                fontSize = 12.sp, color = cs.onSurfaceVariant)
        }

        Panel {
            SectionTitle("Как добавить виджеты")
            Text("Удерживай пустое место на рабочем столе → «Виджеты» → «Расписание». Доступны 4 варианта: " +
                "большой, 2×1, 1×1 (кольцо с минутами) и кнопка «Пришёл / Ушёл». Внешний вид настраивается на вкладке «Виджет».",
                color = cs.onSurface)
            SectionTitle("Чтобы виджет не «засыпал» (Origin OS)")
            Text("• Настройки → Батарея → Фоновое энергопотребление → «Расписание» → разрешить / без ограничений.\n" +
                "• Настройки → Приложения → Автозапуск → включить для «Расписание».\n" +
                "• В недавних приложениях зафиксируй карточку (замок).\n" +
                "Названия пунктов могут немного отличаться.", color = cs.onSurface)
        }

        Panel {
            SectionTitle("Данные")
            OutlinedButton(onClick = { askClear = true }) { Text("Очистить историю посещений") }
            OutlinedButton(onClick = { askReset = true }) { Text("Сбросить расписание, звонки и стиль") }
        }
    }

    if (askReset) AlertDialog(
        onDismissRequest = { askReset = false },
        title = { Text("Сбросить всё?") },
        text = { Text("Расписание, звонки, стиль и напоминания вернутся к исходным. История посещений останется.") },
        confirmButton = { TextButton(onClick = { up(Defaults.data()); BgImage.clear(ctx); askReset = false }) { Text("Сбросить") } },
        dismissButton = { TextButton(onClick = { askReset = false }) { Text("Отмена") } }
    )
    if (askClear) AlertDialog(
        onDismissRequest = { askClear = false },
        title = { Text("Очистить историю?") },
        text = { Text("Все отметки «пришёл / ушёл» будут удалены.") },
        confirmButton = { TextButton(onClick = { AttendanceStore(ctx).clear(); WidgetUpdater.updateAll(ctx); askClear = false }) { Text("Очистить") } },
        dismissButton = { TextButton(onClick = { askClear = false }) { Text("Отмена") } }
    )
}
