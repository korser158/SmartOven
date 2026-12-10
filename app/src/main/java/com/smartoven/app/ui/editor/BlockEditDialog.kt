package com.smartoven.app.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartoven.app.data.network.BlockDto
import com.smartoven.app.ui.components.*
import com.smartoven.app.ui.theme.*
import kotlin.math.roundToInt

private val TEMP_PRESETS = listOf(50, 100, 150, 180, 200, 220, 250)
private val MINUTE_PRESETS = listOf(5, 10, 15, 20, 30, 45, 60)

@Composable
fun BlockEditDialog(
    initialBlock: BlockDto,
    onDismiss: () -> Unit,
    onSave: (BlockDto) -> Unit,
    stepNumber: Int? = null
) {
    var block by remember { mutableStateOf(initialBlock) }

    var tempStr by remember { mutableStateOf(if (initialBlock.temp > 0) formatTemp(initialBlock.temp) else "") }
    var minStr by remember {
        mutableStateOf(if (initialBlock.duration > 0) (initialBlock.duration / 60).toString() else "")
    }
    var secStr by remember {
        mutableStateOf(if (initialBlock.duration % 60 > 0) (initialBlock.duration % 60).toString() else "")
    }
    var notifyStr by remember { mutableStateOf(initialBlock.notification_text) }

    fun applyDuration(m: String, s: String) {
        val total = (m.toIntOrNull() ?: 0) * 60 + (s.toIntOrNull() ?: 0)
        block = block.copy(duration = total)
    }

    fun applyTemp(t: String) {
        tempStr = t
        block = block.copy(temp = t.toFloatOrNull() ?: 0f)
    }

    val topPercent = (block.r1 * 100).roundToInt()
    val bottomPercent = 100 - topPercent
    val hasHeat = block.temp > 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .imePadding()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Graphite900)
                .border(1.dp, Graphite700, MaterialTheme.shapes.extraLarge)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (stepNumber != null) "ШАГ $stepNumber" else "ШАГ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                    Text("Настройка шага", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = TextSecondary)
                }
            }

            // ---------- Содержимое ----------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Температура
                DialogSection {
                    SectionTitle(
                        icon = Icons.Filled.Thermostat,
                        title = "Температура",
                        subtitle = if (hasHeat) "Нагрев включён" else "0 — шаг без нагрева"
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = tempStr,
                        onValueChange = { v ->
                            val clean = v.filter { it.isDigit() || it == '.' }.take(5)
                            applyTemp(clean)
                        },
                        placeholder = { Text("0") },
                        suffix = { Text("°C") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ovenTextFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    PresetRow {
                        PresetChip("Выкл", selected = !hasHeat) { applyTemp("") }
                        TEMP_PRESETS.forEach { t ->
                            PresetChip("$t°", selected = block.temp == t.toFloat()) { applyTemp(t.toString()) }
                        }
                    }
                }

                AnimatedVisibility(visible = hasHeat) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Время
                        DialogSection {
                            SectionTitle(
                                icon = Icons.Filled.Schedule,
                                title = "Длительность",
                                subtitle = if (block.duration > 0) formatDuration(block.duration) else "Не задана"
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = minStr,
                                    onValueChange = { v ->
                                        minStr = v.filter { it.isDigit() }.take(4)
                                        applyDuration(minStr, secStr)
                                    },
                                    label = { Text("Минуты") },
                                    suffix = { Text("мин") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ovenTextFieldColors(),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = secStr,
                                    onValueChange = { v ->
                                        secStr = v.filter { it.isDigit() }.take(4)
                                        applyDuration(minStr, secStr)
                                    },
                                    label = { Text("Секунды") },
                                    suffix = { Text("сек") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ovenTextFieldColors(),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            PresetRow {
                                MINUTE_PRESETS.forEach { m ->
                                    PresetChip("$m мин", selected = block.duration == m * 60) {
                                        minStr = m.toString()
                                        secStr = ""
                                        applyDuration(minStr, secStr)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            ToggleRow(
                                title = "Сначала прогреть",
                                subtitle = "Таймер стартует, когда камера наберёт температуру",
                                checked = block.wait_for_temp,
                                onCheckedChange = { block = block.copy(wait_for_temp = it) },
                                icon = Icons.Filled.HourglassTop
                            )
                        }

                        // Тэны
                        DialogSection {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionTitle(
                                    icon = Icons.Filled.LocalFireDepartment,
                                    title = "Мощность тэнов",
                                    subtitle = "Баланс верх / низ",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            HeaterPreview(topPercent = topPercent, bottomPercent = bottomPercent)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Низ", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Slider(
                                    value = block.r1,
                                    onValueChange = { block = block.copy(r1 = it) },
                                    steps = 99,
                                    colors = SliderDefaults.colors(
                                        thumbColor = TextPrimary,
                                        activeTrackColor = Ember,
                                        inactiveTrackColor = Amber.copy(alpha = 0.35f),
                                        activeTickColor = Color.Transparent,
                                        inactiveTickColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                )
                                Text("Верх", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                            PresetRow {
                                PresetChip("Только низ", selected = topPercent == 0) { block = block.copy(r1 = 0f) }
                                PresetChip("50 / 50", selected = topPercent == 50) { block = block.copy(r1 = 0.5f) }
                                PresetChip("Только верх", selected = topPercent == 100) { block = block.copy(r1 = 1f) }
                            }
                        }
                    }
                }

                // Вентилятор
                DialogSection(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    ToggleRow(
                        title = "Конвекция",
                        subtitle = "Вентилятор для равномерного жара",
                        checked = block.fan,
                        onCheckedChange = { block = block.copy(fan = it) },
                        icon = Icons.Filled.Air,
                        iconTint = Frost,
                        iconContainer = FrostContainer
                    )
                }

                // По завершении
                DialogSection {
                    SectionTitle(
                        icon = Icons.Filled.NotificationsActive,
                        title = "По завершении",
                        tint = Amber,
                        container = AmberContainer
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = notifyStr,
                        onValueChange = {
                            notifyStr = it
                            block = block.copy(notification_text = it)
                        },
                        label = { Text("Текст уведомления") },
                        placeholder = { Text("Например: «Переверните мясо»") },
                        leadingIcon = { Icon(Icons.Filled.Notifications, contentDescription = null) },
                        singleLine = true,
                        colors = ovenTextFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "Пауза после шага",
                        subtitle = "Программа дождётся вашего подтверждения",
                        checked = block.pause_at_end,
                        onCheckedChange = { block = block.copy(pause_at_end = it) },
                        icon = Icons.Filled.Pause,
                        iconTint = Amber,
                        iconContainer = AmberContainer
                    )
                    AnimatedVisibility(visible = block.pause_at_end) {
                        ToggleRow(
                            title = "Держать температуру",
                            subtitle = "Не остывать, пока программа на паузе",
                            checked = block.keep_temp_on_pause,
                            onCheckedChange = { block = block.copy(keep_temp_on_pause = it) },
                            icon = Icons.Filled.Thermostat,
                            iconTint = Amber,
                            iconContainer = AmberContainer
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // ---------- Кнопки (всегда видны) ----------
            ThinDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftButton(text = "Отмена", onClick = onDismiss, modifier = Modifier.weight(1f))
                EmberButton(
                    text = "Готово",
                    icon = Icons.Filled.Check,
                    onClick = { onSave(block) },
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun DialogSection(
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    OvenCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        shape = RoundedCornerShape(24.dp),
        content = content
    )
}

@Composable
private fun PresetRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun PresetChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) EmberContainer else Graphite800)
            .border(1.dp, if (selected) Ember.copy(alpha = 0.6f) else Graphite700, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnEmberContainer else TextSecondary
        )
    }
}

/** Схематичная камера духовки: яркость верхнего и нижнего тэна зависит от мощности. */
@Composable
private fun HeaterPreview(topPercent: Int, bottomPercent: Int) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Graphite950)
            .border(1.dp, Graphite700, shape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        HeaterBar(percent = topPercent, label = "Верхний", color = Ember)
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$topPercent% / $bottomPercent%",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }
        HeaterBar(percent = bottomPercent, label = "Нижний", color = Amber)
    }
}

@Composable
private fun HeaterBar(percent: Int, label: String, color: Color) {
    val alpha = 0.15f + 0.85f * (percent / 100f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextTertiary, modifier = Modifier.width(72.dp))
        Box(
            Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color.copy(alpha = alpha))
        )
        Text(
            "$percent%",
            style = MaterialTheme.typography.labelMedium,
            color = if (percent > 0) color else TextTertiary,
            modifier = Modifier.width(44.dp).padding(start = 8.dp)
        )
    }
}
