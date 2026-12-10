package com.smartoven.app.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartoven.app.data.network.OvenStatus
import com.smartoven.app.data.repository.ConnectionMode
import com.smartoven.app.ui.components.*
import com.smartoven.app.ui.theme.*
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private enum class MainPhase { DISCOVERING, DISCONNECTED, IDLE, ACTIVE }

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var confirmStop by remember { mutableStateOf(false) }

    val status = uiState.status
    val phase = when {
        uiState.isDiscovering -> MainPhase.DISCOVERING
        !uiState.isConnected -> MainPhase.DISCONNECTED
        status == null || status.state == "idle" -> MainPhase.IDLE
        else -> MainPhase.ACTIVE
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Graphite950)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Духовка",
            subtitle = "Smart Oven",
            actions = {
                if (uiState.isConnected) {
                    LedButton(isOn = uiState.isLedOn, onClick = { viewModel.toggleLed() })
                }
            }
        )

        ConnectionPill(
            isDiscovering = uiState.isDiscovering,
            isConnected = uiState.isConnected,
            hasError = uiState.error != null,
            mode = uiState.mode,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(12.dp))

        Crossfade(targetState = phase, label = "mainPhase") { p ->
            when (p) {
                MainPhase.DISCOVERING -> DiscoveringContent()
                MainPhase.DISCONNECTED -> DisconnectedContent(
                    error = uiState.error,
                    onRetry = { viewModel.discover() }
                )
                MainPhase.IDLE -> IdleContent(status = status)
                MainPhase.ACTIVE -> if (status != null) {
                    ActiveContent(
                        status = status,
                        onResume = { viewModel.resumeProgram() },
                        onSkip = { viewModel.skipProgram() },
                        onStop = { confirmStop = true }
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            containerColor = Graphite850,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = { Icon(Icons.Filled.StopCircle, contentDescription = null, tint = Danger) },
            title = { Text("Прервать программу?") },
            text = { Text("Нагрев будет остановлен, текущий прогресс не сохранится.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    viewModel.stopProgram()
                }) { Text("Прервать", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) { Text("Отмена", color = TextSecondary) }
            }
        )
    }
}

// ============================================================
//  Шапка: подсветка и статус подключения
// ============================================================

@Composable
private fun LedButton(isOn: Boolean, onClick: () -> Unit) {
    val container by animateColorAsState(if (isOn) AmberContainer else Graphite800, label = "ledBg")
    val border by animateColorAsState(if (isOn) Amber.copy(alpha = 0.5f) else Graphite700, label = "ledBorder")
    RoundIconButton(
        icon = if (isOn) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
        contentDescription = "Подсветка",
        onClick = onClick,
        tint = if (isOn) Amber else TextSecondary,
        container = container,
        borderColor = border,
        size = 48.dp
    )
}

@Composable
private fun ConnectionPill(
    isDiscovering: Boolean,
    isConnected: Boolean,
    hasError: Boolean,
    mode: ConnectionMode,
    modifier: Modifier = Modifier
) {
    val modeText = when (mode) {
        ConnectionMode.STA -> "Домашняя сеть"
        ConnectionMode.AP -> "Точка доступа"
        ConnectionMode.NONE -> "Wi‑Fi"
    }
    when {
        isDiscovering -> StatusPill("Поиск устройства…", Amber, modifier, pulsing = true)
        isConnected && hasError -> StatusPill("Связь потеряна · переподключение", Danger, modifier, pulsing = true)
        isConnected -> StatusPill("Подключено · $modeText", Success, modifier)
        else -> StatusPill("Не подключено", Danger, modifier)
    }
}

// ============================================================
//  Состояния экрана
// ============================================================

@Composable
private fun DiscoveringContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RadarPulse()
        Spacer(Modifier.height(32.dp))
        Text("Ищем духовку", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "Проверяем домашнюю сеть и точку доступа",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun RadarPulse() {
    val transition = rememberInfiniteTransition(label = "radar")
    val waves = List(3) { i ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = LinearEasing),
                initialStartOffset = StartOffset(i * 800)
            ),
            label = "wave$i"
        )
    }
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        waves.forEach { w ->
            val v = w.value
            Box(
                Modifier
                    .size(200.dp)
                    .scale(0.3f + v * 0.7f)
                    .alpha((1f - v) * 0.6f)
                    .border(2.dp, Ember, CircleShape)
            )
        }
        IconTile(
            icon = Icons.Filled.Wifi,
            tint = Ember,
            container = EmberContainer,
            size = 72.dp,
            shape = CircleShape
        )
    }
}

@Composable
private fun DisconnectedContent(error: String?, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyState(
            icon = Icons.Filled.WifiOff,
            title = "Духовка не найдена",
            message = error ?: "Нет подключения",
            tint = Danger,
            container = DangerContainer,
            action = {
                EmberButton(
                    text = "Повторить поиск",
                    icon = Icons.Filled.Refresh,
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
        OvenCard(
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Убедитесь, что телефон подключён к той же Wi‑Fi сети, что и духовка, " +
                        "или к её собственной точке доступа.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun IdleContent(status: OvenStatus?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        TemperatureGauge(
            current = status?.current_temp,
            target = null,
            active = false,
            caption = "в камере"
        )
        Spacer(Modifier.height(24.dp))
        OvenCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle(
                icon = Icons.Filled.CheckCircle,
                title = "Готова к работе",
                subtitle = "Духовка свободна",
                tint = Success,
                container = SuccessContainer
            )
            Spacer(Modifier.height(16.dp))
            ThinDivider()
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Откройте «Программы» и нажмите ▶ у нужного рецепта, чтобы начать.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ActiveContent(
    status: OvenStatus,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit
) {
    val isPaused = status.state == "paused"
    val hasHeat = status.target_temp > 0f
    val isHeatingUp = hasHeat && status.current_temp < status.target_temp - 3f

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        TemperatureGauge(
            current = status.current_temp,
            target = if (hasHeat) status.target_temp else null,
            active = !isPaused,
            caption = if (hasHeat) "цель ${formatTemp(status.target_temp)}°" else "без нагрева"
        )

        Spacer(Modifier.height(24.dp))

        if (isPaused) {
            PausedBanner()
            Spacer(Modifier.height(12.dp))
        }

        // --- Карточка текущего шага ---
        OvenCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "ШАГ ${status.block_index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.weight(1f)
                )
                when {
                    isPaused -> MetaChip("Пауза", icon = Icons.Filled.Pause, tint = Amber, container = AmberContainer)
                    isHeatingUp -> MetaChip("Нагрев", icon = Icons.Filled.LocalFireDepartment, tint = Ember, container = EmberContainer)
                    hasHeat -> MetaChip("Поддержание", icon = Icons.Filled.Thermostat, tint = Success, container = SuccessContainer)
                    else -> MetaChip("Без нагрева", icon = Icons.Filled.AcUnit, tint = Frost, container = FrostContainer)
                }
            }

            Spacer(Modifier.height(12.dp))

            val total = status.block_duration
            val left = status.time_left.coerceAtLeast(0)
            val elapsed = (total - left).coerceAtLeast(0)

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatTime(left),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "осталось",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            val fraction = if (total > 0) elapsed.toFloat() / total else 0f
            HeatProgressBar(fraction = fraction, paused = isPaused)

            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth()) {
                Text(
                    "Прошло ${formatTime(elapsed)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Всего ${formatTime(total)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Управление ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isPaused) {
                EmberButton(
                    text = "Продолжить",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.weight(1.4f)
                )
            } else {
                SoftButton(
                    text = "Следующий шаг",
                    icon = Icons.Filled.SkipNext,
                    onClick = onSkip,
                    modifier = Modifier.weight(1.4f)
                )
            }
            SoftButton(
                text = "Стоп",
                icon = Icons.Filled.Stop,
                onClick = onStop,
                tint = Danger,
                container = DangerContainer,
                borderColor = Danger.copy(alpha = 0.3f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PausedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AmberContainer)
            .border(1.dp, Amber.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Amber)
        Spacer(Modifier.width(12.dp))
        Text(
            "Программа ждёт вас. Нажмите «Продолжить», когда будете готовы.",
            style = MaterialTheme.typography.bodyMedium,
            color = Amber
        )
    }
}

// ============================================================
//  Индикаторы
// ============================================================

@Composable
private fun HeatProgressBar(fraction: Float, paused: Boolean) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(800),
        label = "progress"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(Graphite700)
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    if (paused) Brush.horizontalGradient(listOf(Amber.copy(alpha = 0.6f), Amber))
                    else EmberButtonBrush
                )
        )
    }
}

@Composable
private fun TemperatureGauge(
    current: Float?,
    target: Float?,
    active: Boolean,
    caption: String
) {
    val scaleMax = remember(target) {
        val t = target ?: 0f
        if (t > 250f) (((t + 50f) / 50f).toInt() * 50).toFloat() else 300f
    }
    val currentValue = current ?: 0f
    val animatedTemp by animateFloatAsState(
        targetValue = currentValue,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "temp"
    )
    val frac = (animatedTemp / scaleMax).coerceIn(0f, 1f)
    val targetFrac = target?.let { (it / scaleMax).coerceIn(0f, 1f) }

    // лёгкое «дыхание» свечения во время работы
    val transition = rememberInfiniteTransition(label = "glow")
    val glow by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "glowAlpha"
    )
    val glowAlpha = if (active) glow else 0.10f
    val arcAlpha = if (active) 1f else 0.65f

    Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val inset = stroke / 2 + 16.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2

            // Деления шкалы внутри кольца
            val ticks = 36
            val tickOuter = radius - stroke / 2 - 10.dp.toPx()
            for (i in 0..ticks) {
                val angle = Math.toRadians((135.0 + 270.0 * i / ticks))
                val major = i % 6 == 0
                val len = if (major) 10.dp.toPx() else 5.dp.toPx()
                val c = cos(angle).toFloat()
                val s = sin(angle).toFloat()
                val reached = i.toFloat() / ticks <= frac
                drawLine(
                    color = if (reached && currentValue > 0f) Ember.copy(alpha = 0.55f) else Graphite600,
                    start = Offset(center.x + c * tickOuter, center.y + s * tickOuter),
                    end = Offset(center.x + c * (tickOuter - len), center.y + s * (tickOuter - len)),
                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            rotate(135f) {
                // трек
                drawArc(
                    color = Graphite800,
                    startAngle = 0f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                if (frac > 0.002f) {
                    val brush = Brush.sweepGradient(
                        0f to Amber,
                        0.35f to Ember,
                        0.75f to EmberDeep,
                        1f to EmberDeep,
                        center = center
                    )
                    // свечение
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = 270f * frac,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        alpha = glowAlpha,
                        style = Stroke(stroke * 2.4f, cap = StrokeCap.Round)
                    )
                    // основная дуга
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = 270f * frac,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        alpha = arcAlpha,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
            }

            // Метка цели
            if (targetFrac != null) {
                val a = Math.toRadians(135.0 + 270.0 * targetFrac)
                val p = Offset(
                    center.x + cos(a).toFloat() * radius,
                    center.y + sin(a).toFloat() * radius
                )
                drawCircle(Graphite950, radius = stroke * 0.62f, center = p)
                drawCircle(TextPrimary, radius = stroke * 0.46f, center = p)
                drawCircle(Ember, radius = stroke * 0.2f, center = p)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Thermostat,
                contentDescription = null,
                tint = if (active) Ember else TextTertiary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = if (current == null) "--" else formatTemp(animatedTemp.let { kotlin.math.round(it) }),
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                Text(
                    "°C",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextSecondary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(top = 12.dp, start = 2.dp)
                )
            }
            Text(
                caption,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Подписи края шкалы
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 56.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0°", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
            Text("${max(0, scaleMax.toInt())}°", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
        }
    }
}

fun formatTime(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
