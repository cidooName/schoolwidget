package com.school.widget

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime

@Composable
fun WidgetTab(d: Data, up: (Data) -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var kind by remember { mutableIntStateOf(0) }
    var sim by remember { mutableStateOf(false) }
    var simMin by remember { mutableFloatStateOf(600f) }
    var simDay by remember { mutableIntStateOf(0) }
    var imgVer by remember { mutableIntStateOf(0) }

    val now = LocalDateTime.now()
    val day = if (sim) simDay else now.dayOfWeek.value - 1
    val min = if (sim) simMin.toInt() else now.hour * 60 + now.minute
    val st = d.style
    fun set(s: Style) = up(d.copy(style = s))

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && BgImage.save(ctx, uri)) {
            imgVer++
            set(st.copy(useImage = true, gradient = false))
        }
    }

    val bgImg = remember(imgVer, st.useImage) { if (st.useImage) BgImage.load(ctx) else null }
    val bmp = remember(d, day, min, kind, imgVer, bgImg) {
        val info = Logic.compute(d, day, min)
        when (kind) {
            0 -> Renderer.large(info, d.group, d.style, 1000, 450, 2.8f, bgImg)
            1 -> Renderer.wide(info, d.group, d.style, 560, 250, 2.8f, bgImg)
            2 -> Renderer.mini(info, d.group, d.style, 260, 260, 2.8f, bgImg)
            else -> Renderer.button(Attendance.btnState(ctx, min), d.style, 260, 260, 2.8f, bgImg)
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Виджет", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)

        Panel {
            ChipsRow(listOf("Большой", "2×1", "1×1 кольцо", "Кнопка"), kind) { kind = it }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF7A808C)).padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val frac = when (kind) { 0 -> 1f; 1 -> 0.8f; else -> 0.42f }
                Image(bmp.asImageBitmap(), null,
                    Modifier.fillMaxWidth(frac).aspectRatio(bmp.width.toFloat() / bmp.height))
            }
            Text("Настройки ниже действуют на все виджеты сразу.", fontSize = 12.sp, color = cs.onSurfaceVariant)
            SwitchRow("Проверить на другое время", sim) { sim = it }
            if (sim) {
                ChipsRow(DAY_NAMES, simDay) { simDay = it }
                SliderRow("Время", simMin, 420f..960f, { fmt(it.toInt()) }) { simMin = it }
            }
        }

        Panel {
            SectionTitle("Готовые стили")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { set(st.copy(gradient = false, useImage = false, bg = 0x000000, text = 0xFFFFFF, sec = 0x9A9A9A, accent = 0xFF3B4A, bgAlpha = 1f)) }, label = { Text("Как в видео") })
                AssistChip(onClick = { set(st.copy(gradient = false, useImage = false, bg = 0xFFFFFF, text = 0x111111, sec = 0x777777, accent = 0x2962FF, bgAlpha = 1f)) }, label = { Text("Светлый") })
                AssistChip(onClick = { set(st.copy(gradient = false, useImage = false, bg = 0x0D1B3D, text = 0xFFFFFF, sec = 0x8FA3CC, accent = 0x4FC3F7, bgAlpha = 1f)) }, label = { Text("Синий") })
                AssistChip(onClick = { set(st.copy(gradient = false, useImage = false, bg = 0x12261F, text = 0xE8FFF3, sec = 0x7FB59C, accent = 0x3DDC97, bgAlpha = 1f)) }, label = { Text("Мята") })
                AssistChip(onClick = { set(st.copy(gradient = false, useImage = false, bg = 0x000000, text = 0xFFFFFF, sec = 0xDDDDDD, accent = 0xFFD54F, bgAlpha = 0.35f)) }, label = { Text("Стекло") })
                AssistChip(onClick = { set(st.copy(gradient = true, gradAngle = 2, useImage = false, bg = 0x1B1035, bg2 = 0x9B2248, text = 0xFFFFFF, sec = 0xD1B8D8, accent = 0xFFB74D, bgAlpha = 1f)) }, label = { Text("Закат") })
                AssistChip(onClick = { set(st.copy(gradient = true, gradAngle = 2, useImage = false, bg = 0x0B1E3F, bg2 = 0x0E7C86, text = 0xFFFFFF, sec = 0xA8D8E0, accent = 0x7CF2D4, bgAlpha = 1f)) }, label = { Text("Океан") })
            }
        }

        Panel {
            SectionTitle("Фон")
            ChipsRow(listOf("Цвет", "Градиент", "Картинка"), if (st.useImage) 2 else if (st.gradient) 1 else 0) {
                set(st.copy(gradient = it == 1, useImage = it == 2))
            }
            ColorField(if (st.gradient) "Первый цвет" else "Цвет фона / затемнения", st.bg) { set(st.copy(bg = it)) }
            if (st.gradient) {
                ColorField("Второй цвет", st.bg2) { set(st.copy(bg2 = it)) }
                Text("Направление")
                ChipsRow(listOf("→", "↓", "↘"), st.gradAngle) { set(st.copy(gradAngle = it)) }
            }
            if (st.useImage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text("Выбрать из галереи")
                    }
                    OutlinedButton(onClick = {
                        BgImage.clear(ctx)
                        imgVer++
                        set(st.copy(useImage = false))
                    }) { Text("Убрать") }
                }
                SliderRow("Затемнение картинки", st.imageDim, 0f..0.9f, { "${(it * 100).toInt()}%" }) { set(st.copy(imageDim = it)) }
                if (!BgImage.exists(ctx)) Text("Картинка пока не выбрана.", fontSize = 12.sp, color = cs.onSurfaceVariant)
            } else {
                SliderRow("Прозрачность фона", st.bgAlpha, 0f..1f, { "${(it * 100).toInt()}%" }) { set(st.copy(bgAlpha = it)) }
            }
        }

        Panel {
            SectionTitle("Цвета текста")
            ColorField("Основной текст", st.text) { set(st.copy(text = it)) }
            ColorField("Второстепенный текст", st.sec) { set(st.copy(sec = it)) }
            ColorField("Акцент (кольцо, текущий урок)", st.accent) { set(st.copy(accent = it)) }
        }

        Panel {
            SectionTitle("Форма и рамка")
            SliderRow("Скругление углов", st.corner, 0f..60f, { "${it.toInt()} dp" }) { set(st.copy(corner = it)) }
            SliderRow("Рамка акцентным цветом", st.border, 0f..4f, { if (it < 0.1f) "нет" else "%.1f dp".format(it) }) { set(st.copy(border = it)) }
        }

        Panel {
            SectionTitle("Кольцо")
            ChipsRow(listOf("Скруглённое", "Ровное"), if (st.ringRound) 0 else 1) { set(st.copy(ringRound = it == 0)) }
            ChipsRow(listOf("Показывает остаток", "Показывает прошедшее"), if (st.ringElapsed) 1 else 0) { set(st.copy(ringElapsed = it == 1)) }
            SliderRow("Толщина", st.ringWidth, 0.08f..0.4f, { "%.2f".format(it) }) { set(st.copy(ringWidth = it)) }
            SwitchRow("Подпись «мин» под числом", st.showUnit) { set(st.copy(showUnit = it)) }
        }

        Panel {
            SectionTitle("Текст")
            ChipsRow(listOf("Обычный", "С засечками", "Моно", "Узкий", "Тонкий"), st.font) { set(st.copy(font = it)) }
            SliderRow("Размер текста", st.fontScale, 0.6f..1.4f, { "×%.2f".format(it) }) { set(st.copy(fontScale = it)) }
            SliderRow("Размер списка уроков", st.listScale, 0.6f..1.5f, { "×%.2f".format(it) }) { set(st.copy(listScale = it)) }
            SwitchRow("Жирный шрифт названия", st.bold) { set(st.copy(bold = it)) }
        }

        Panel {
            SectionTitle("Что показывать")
            SwitchRow("Кольцо с минутами", st.showRing) { set(st.copy(showRing = it)) }
            SwitchRow("Блок «Далее» (большой виджет)", st.showNext) { set(st.copy(showNext = it)) }
            SwitchRow("Список уроков справа (большой виджет)", st.showList) { set(st.copy(showList = it)) }
            SwitchRow("Кабинет в списке уроков", st.showRoomInList) { set(st.copy(showRoomInList = it)) }
            SliderRow("Ширина левой части", st.leftFrac, 0.4f..0.75f, { "${(it * 100).toInt()}%" }) { set(st.copy(leftFrac = it)) }
            Text("Третья строка виджета 2×1")
            ChipsRow(listOf("Кабинет и время", "Сколько уроков осталось", "До конца занятий"), st.wideExtra) { set(st.copy(wideExtra = it)) }
        }

        OutlinedButton(onClick = { BgImage.clear(ctx); imgVer++; set(Style()) }) { Text("Сбросить стиль") }
    }
}
