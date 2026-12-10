package com.smartoven.app.ui.settings

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartoven.app.ui.components.*
import com.smartoven.app.ui.theme.*

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    snackbarHostState: SnackbarHostState
) {
    val uiState by viewModel.uiState.collectAsState()
    var showApPassword by remember { mutableStateOf(false) }
    var showStaPassword by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Graphite950),
            contentAlignment = Alignment.Center
        ) {
            LoadingState("Читаем настройки духовки…")
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Graphite950)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            ScreenHeader(title = "Настройки", subtitle = "Духовка")

            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // --- Домашняя сеть (STA) ---
                SettingsSection(
                    icon = Icons.Filled.Wifi,
                    title = "Домашняя Wi‑Fi сеть",
                    subtitle = "Духовка подключится к вашему роутеру"
                ) {
                    OvenField(
                        value = uiState.staSsid,
                        onValueChange = viewModel::onStaSsidChange,
                        label = "Имя сети (SSID)",
                        leadingIcon = Icons.Filled.Router
                    )
                    PasswordField(
                        value = uiState.staPassword,
                        onValueChange = viewModel::onStaPasswordChange,
                        visible = showStaPassword,
                        onToggleVisible = { showStaPassword = !showStaPassword }
                    )
                }

                // --- Точка доступа (AP) ---
                SettingsSection(
                    icon = Icons.Filled.WifiTethering,
                    title = "Точка доступа духовки",
                    subtitle = "Собственная сеть, если роутер недоступен",
                    tint = Frost,
                    container = FrostContainer
                ) {
                    OvenField(
                        value = uiState.apSsid,
                        onValueChange = viewModel::onApSsidChange,
                        label = "Имя сети (SSID)",
                        leadingIcon = Icons.Filled.SettingsInputAntenna
                    )
                    PasswordField(
                        value = uiState.apPassword,
                        onValueChange = viewModel::onApPasswordChange,
                        visible = showApPassword,
                        onToggleVisible = { showApPassword = !showApPassword }
                    )
                }

                // --- Параметры нагрева ---
                SettingsSection(
                    icon = Icons.Filled.Tune,
                    title = "Регулятор нагрева",
                    subtitle = "Для опытных пользователей",
                    tint = Amber,
                    container = AmberContainer
                ) {
                    OvenField(
                        value = uiState.pwmPeriod,
                        onValueChange = viewModel::onPwmPeriodChange,
                        label = "Период ШИМ",
                        suffix = "сек",
                        supporting = "Как часто переключаются тэны",
                        leadingIcon = Icons.Filled.GraphicEq,
                        keyboardType = KeyboardType.Number
                    )
                    OvenField(
                        value = uiState.tempBand,
                        onValueChange = viewModel::onTempBandChange,
                        label = "Зона пропорциональности",
                        suffix = "°C",
                        supporting = "Насколько плавно мощность снижается у цели",
                        leadingIcon = Icons.Filled.Thermostat,
                        keyboardType = KeyboardType.Number
                    )
                }

                Row(
                    Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "После сохранения духовка перезапустит Wi‑Fi — связь пропадёт на несколько секунд.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // --- Закреплённая кнопка ---
        ThinDivider()
        Box(
            Modifier
                .fillMaxWidth()
                .background(Graphite900)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            EmberButton(
                text = "Сохранить и применить",
                icon = Icons.Filled.Check,
                onClick = { viewModel.saveConfig() },
                enabled = !uiState.isSaving,
                loading = uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = Ember,
    container: androidx.compose.ui.graphics.Color = EmberContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    OvenCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        SectionTitle(icon = icon, title = title, subtitle = subtitle, tint = tint, container = container)
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun OvenField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector? = null,
    suffix: String? = null,
    supporting: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = if (leadingIcon != null) {
            { Icon(leadingIcon, contentDescription = null) }
        } else null,
        suffix = if (suffix != null) {
            { Text(suffix) }
        } else null,
        supportingText = if (supporting != null) {
            { Text(supporting) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = ovenTextFieldColors(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Пароль") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (visible) "Скрыть пароль" else "Показать пароль"
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = ovenTextFieldColors(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
