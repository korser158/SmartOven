package com.smartoven.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartoven.app.data.network.BlockDto
import com.smartoven.app.ui.components.*
import com.smartoven.app.ui.programs.heatColors
import com.smartoven.app.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    programId: Int?,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: EditorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showBlockDialog by remember { mutableStateOf(false) }
    var editingBlockIndex by remember { mutableStateOf<Int?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(programId) {
        viewModel.loadProgram(programId)
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { snackbarHostState.showSnackbar(it); viewModel.clearMessage() }
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onBack()
    }

    if (uiState.isLoading) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Graphite950),
            contentAlignment = Alignment.Center
        ) { LoadingState("Минутку…") }
        return
    }

    val program = uiState.program
    val blocks = program.blocks

    Column(
        Modifier
            .fillMaxSize()
            .background(Graphite950)
    ) {
        // ---------- Верхняя панель ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(
                icon = Icons.Filled.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack
            )
            Spacer(Modifier.weight(1f))
            Box {
                RoundIconButton(
                    icon = Icons.Filled.MoreVert,
                    contentDescription = "Ещё",
                    onClick = { showMenu = true }
                )
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(Graphite800)
                ) {
                    DropdownMenuItem(
                        text = { Text("Сохранить как копию", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Filled.ContentCopy, null, tint = TextSecondary) },
                        onClick = {
                            showMenu = false
                            viewModel.saveProgram(isSaveAs = true)
                        }
                    )
                    if (programId != null) {
                        DropdownMenuItem(
                            text = { Text("Удалить программу", color = Danger) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Danger) },
                            onClick = {
                                showMenu = false
                                confirmDelete = true
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            EmberButton(
                text = "Сохранить",
                icon = Icons.Filled.Check,
                onClick = { viewModel.saveProgram(isSaveAs = false) },
                modifier = Modifier.height(44.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Название ----------
            item { Column {
                Text(
                    if (programId == null) "НОВАЯ ПРОГРАММА" else "РЕДАКТИРОВАНИЕ",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = program.name,
                        onValueChange = viewModel::onNameChange,
                        textStyle = MaterialTheme.typography.headlineLarge.copy(color = TextPrimary),
                        cursorBrush = SolidColor(Ember),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (program.name.isEmpty()) {
                                    Text(
                                        "Название программы",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = TextTertiary
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(8.dp))
                ThinDivider()
            } }

            // ---------- Сводка ----------
            item {
                val totalSec = blocks.sumOf { it.duration }
                val maxTemp = blocks.maxOfOrNull { it.temp } ?: 0f
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Шагов", blocks.size.toString(), Icons.Filled.Layers, Modifier.weight(1f))
                    StatTile("Время", if (totalSec > 0) formatDuration(totalSec) else "—", Icons.Filled.Schedule, Modifier.weight(1f))
                    StatTile("Макс.", if (maxTemp > 0) "${formatTemp(maxTemp)}°" else "—", Icons.Filled.Thermostat, Modifier.weight(1f))
                }
            }

            item {
                Text(
                    "ШАГИ",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (blocks.isEmpty()) {
                item {
                    Text(
                        "Добавьте первый шаг — например, разогрев до 180 °C на 15 минут.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            itemsIndexed(blocks) { index, block ->
                BlockTimelineItem(
                    index = index,
                    block = block,
                    isLast = index == blocks.lastIndex,
                    canMoveUp = index > 0,
                    canMoveDown = index < blocks.lastIndex,
                    onClick = {
                        editingBlockIndex = index
                        showBlockDialog = true
                    },
                    onMoveUp = {
                        val above = blocks[index - 1]
                        viewModel.updateBlock(index - 1, block)
                        viewModel.updateBlock(index, above)
                    },
                    onMoveDown = {
                        val below = blocks[index + 1]
                        viewModel.updateBlock(index + 1, block)
                        viewModel.updateBlock(index, below)
                    },
                    onDuplicate = { viewModel.addBlock(block) },
                    onDelete = { viewModel.deleteBlock(index) }
                )
            }

            item {
                AddStepButton(onClick = {
                    editingBlockIndex = null
                    showBlockDialog = true
                })
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Graphite850,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
            title = { Text("Удалить программу?") },
            text = { Text("«${program.name}» будет удалена с духовки без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteProgram()
                }) { Text("Удалить", color = Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена", color = TextSecondary) }
            }
        )
    }

    if (showBlockDialog) {
        val idx = editingBlockIndex
        val initial = if (idx != null && idx in blocks.indices) blocks[idx] else BlockDto()
        BlockEditDialog(
            initialBlock = initial,
            stepNumber = (idx ?: blocks.size) + 1,
            onDismiss = { showBlockDialog = false },
            onSave = { block ->
                if (idx != null) {
                    viewModel.updateBlock(idx, block)
                } else {
                    viewModel.addBlock(block)
                }
                showBlockDialog = false
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    OvenCard(modifier = modifier, contentPadding = PaddingValues(14.dp), shape = RoundedCornerShape(18.dp)) {
        Icon(icon, contentDescription = null, tint = Ember, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(10.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockTimelineItem(
    index: Int,
    block: BlockDto,
    isLast: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val hasHeat = block.temp > 0f
    val (tint, container) = heatColors(block.temp, hasBlocks = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Линия таймлайна к следующему шагу
                if (!isLast) {
                    val x = 18.dp.toPx()
                    drawLine(
                        color = Graphite700,
                        start = Offset(x, 44.dp.toPx()),
                        end = Offset(x, size.height + 12.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
    ) {
        // Номер шага
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(container)
                .border(1.dp, tint.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("${index + 1}", style = MaterialTheme.typography.titleSmall, color = tint)
        }
        Spacer(Modifier.width(12.dp))

        OvenCard(
            modifier = Modifier.weight(1f),
            onClick = onClick,
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            if (hasHeat) "${formatTemp(block.temp)}°C" else "Без нагрева",
                            style = if (hasHeat) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (block.duration > 0) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                formatDuration(block.duration),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Действия", tint = TextTertiary)
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        modifier = Modifier.background(Graphite800)
                    ) {
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text("Переместить выше", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Filled.ArrowUpward, null, tint = TextSecondary) },
                                onClick = { menu = false; onMoveUp() }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text("Переместить ниже", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Filled.ArrowDownward, null, tint = TextSecondary) },
                                onClick = { menu = false; onMoveDown() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Дублировать в конец", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, null, tint = TextSecondary) },
                            onClick = { menu = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить шаг", color = Danger) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Danger) },
                            onClick = { menu = false; onDelete() }
                        )
                    }
                }
            }

            if (hasHeat) {
                Spacer(Modifier.height(10.dp))
                HeaterBalanceMini(r1 = block.r1)
            }

            val hasChips = block.wait_for_temp || block.fan || block.pause_at_end || block.notification_text.isNotEmpty()
            if (hasChips) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    if (hasHeat && block.wait_for_temp) {
                        MetaChip("Сначала прогреть", icon = Icons.Filled.HourglassTop, tint = Ember, container = EmberContainer)
                    }
                    if (block.fan) {
                        MetaChip("Конвекция", icon = Icons.Filled.Air, tint = Frost, container = FrostContainer)
                    }
                    if (block.pause_at_end) {
                        MetaChip(
                            if (block.keep_temp_on_pause) "Пауза · держать t°" else "Пауза",
                            icon = Icons.Filled.Pause,
                            tint = Amber,
                            container = AmberContainer
                        )
                    }
                    if (block.notification_text.isNotEmpty()) {
                        MetaChip(block.notification_text, icon = Icons.Filled.Notifications)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaterBalanceMini(r1: Float) {
    val top = (r1 * 100).roundToInt()
    val bottom = 100 - top
    Column(Modifier.padding(end = 12.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Graphite700)
        ) {
            if (top > 0) Box(Modifier.weight(top.toFloat()).fillMaxHeight().background(Ember))
            if (bottom > 0) Box(Modifier.weight(bottom.toFloat()).fillMaxHeight().background(Amber.copy(alpha = 0.6f)))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("Верх $top%", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.weight(1f))
            Text("Низ $bottom%", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun AddStepButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind {
                drawRoundRect(
                    color = Graphite600,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )
            }
            .clickable(onClick = onClick)
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Ember)
        Spacer(Modifier.width(8.dp))
        Text("Добавить шаг", style = MaterialTheme.typography.labelLarge, color = Ember)
    }
}
