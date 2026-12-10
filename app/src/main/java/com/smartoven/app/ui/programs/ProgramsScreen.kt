package com.smartoven.app.ui.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartoven.app.data.network.ProgramDto
import com.smartoven.app.ui.components.*
import com.smartoven.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProgramsScreen(
    viewModel: ProgramsViewModel = viewModel(),
    onEditClick: (Int?) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadPrograms()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Graphite950)
    ) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "Программы",
                subtitle = if (!uiState.isLoading && uiState.error == null && uiState.programs.isNotEmpty())
                    "Сохранено: ${uiState.programs.size}" else "Рецепты"
            )

            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingState("Загружаем программы…")
                }

                uiState.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Filled.CloudOff,
                        title = "Не удалось загрузить",
                        message = uiState.error ?: "",
                        tint = Danger,
                        container = DangerContainer,
                        action = {
                            SoftButton(
                                text = "Повторить",
                                icon = Icons.Filled.Refresh,
                                onClick = { viewModel.loadPrograms() }
                            )
                        }
                    )
                }

                uiState.programs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Filled.Layers,
                        title = "Пока пусто",
                        message = "Создайте первую программу: задайте шаги с температурой, временем и режимом нагрева.",
                        action = {
                            EmberButton(
                                text = "Создать программу",
                                icon = Icons.Filled.Add,
                                onClick = { onEditClick(null) }
                            )
                        }
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.programs) { program ->
                        ProgramCard(
                            program = program,
                            onEdit = { onEditClick(program.id) },
                            onStart = {
                                viewModel.startProgram(program.id)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Запускаем «${program.name}»")
                                }
                            }
                        )
                    }
                }
            }
        }

        // FAB «Создать»
        if (!uiState.isLoading && uiState.error == null && uiState.programs.isNotEmpty()) {
            EmberButton(
                text = "Создать",
                icon = Icons.Filled.Add,
                onClick = { onEditClick(null) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            )
        }
    }
}

@Composable
private fun ProgramCard(
    program: ProgramDto,
    onEdit: () -> Unit,
    onStart: () -> Unit
) {
    val blocks = program.blocks
    val maxTemp = blocks.maxOfOrNull { it.temp } ?: 0f
    val totalSec = blocks.sumOf { it.duration }
    val (tint, container) = heatColors(maxTemp, hasBlocks = blocks.isNotEmpty())

    OvenCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = Icons.Filled.LocalFireDepartment,
                tint = tint,
                container = container,
                size = 52.dp,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    program.name.ifBlank { "Без названия" },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                if (blocks.isNotEmpty()) {
                    Text(
                        buildString {
                            append(pluralSteps(blocks.size))
                            if (totalSec > 0) append(" · ${formatDuration(totalSec)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Text("Нажмите, чтобы открыть", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }
            Spacer(Modifier.width(12.dp))
            PlayButton(onClick = onStart)
        }

        if (blocks.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            StepStrip(program)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (maxTemp > 0f) {
                    MetaChip("до ${formatTemp(maxTemp)}°C", icon = Icons.Filled.Thermostat, tint = tint, container = container)
                }
                if (blocks.any { it.fan }) {
                    MetaChip("Конвекция", icon = Icons.Filled.Air, tint = Frost, container = FrostContainer)
                }
                if (blocks.any { it.pause_at_end }) {
                    MetaChip("Паузы", icon = Icons.Filled.Pause, tint = Amber, container = AmberContainer)
                }
            }
        }
    }
}

/** Мини-визуализация шагов: сегменты пропорциональны длительности, цвет — температуре. */
@Composable
private fun StepStrip(program: ProgramDto) {
    val blocks = program.blocks
    val total = blocks.sumOf { it.duration.coerceAtLeast(1) }.toFloat()
    Row(
        Modifier
            .fillMaxWidth()
            .height(6.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        blocks.forEach { b ->
            val (c, _) = heatColors(b.temp, hasBlocks = true)
            Box(
                Modifier
                    .weight(b.duration.coerceAtLeast(1) / total)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(c.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
private fun PlayButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(EmberButtonBrush)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = "Запустить",
            tint = Color(0xFF1C0D05),
            modifier = Modifier.size(26.dp)
        )
    }
}

internal fun heatColors(temp: Float, hasBlocks: Boolean): Pair<Color, Color> = when {
    !hasBlocks -> TextSecondary to Graphite800
    temp >= 200f -> EmberDeep to EmberContainer
    temp >= 120f -> Ember to EmberContainer
    temp > 0f -> Amber to AmberContainer
    else -> Frost to FrostContainer
}
