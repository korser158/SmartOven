package com.smartoven.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartoven.app.SmartOvenApp
import com.smartoven.app.data.network.ConfigRequest
import com.smartoven.app.data.repository.OvenRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val apSsid: String = "",
    val apPassword: String = "",
    val staSsid: String = "",
    val staPassword: String = "",
    val message: String? = null,
    val pwmPeriod: String = "",
    val tempBand: String = ""
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    // Берем общий репозиторий
    private val repository = (application as SmartOvenApp).repository

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadConfig()
    }

    private fun loadConfig() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            try {
                repository.discoverAndConnect() // Универсальный поиск (STA или AP)
                val config = repository.getConfig()
                _uiState.value = SettingsUiState(
                    isLoading = false,
                    apSsid = config.ap_ssid,
                    apPassword = config.ap_password,
                    staSsid = config.sta_ssid,
                    staPassword = config.sta_password,
                    pwmPeriod = config.pwm_period.toString(),
                    tempBand = config.temp_band.toString()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "Ошибка загрузки: ${e.message}"
                )
            }
        }
    }

    fun onApSsidChange(value: String) { _uiState.value = _uiState.value.copy(apSsid = value) }
    fun onApPasswordChange(value: String) { _uiState.value = _uiState.value.copy(apPassword = value) }
    fun onStaSsidChange(value: String) { _uiState.value = _uiState.value.copy(staSsid = value) }
    fun onStaPasswordChange(value: String) { _uiState.value = _uiState.value.copy(staPassword = value) }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun saveConfig() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, message = null)
            try {
                val request = ConfigRequest(
                    ap_ssid = _uiState.value.apSsid,
                    ap_password = _uiState.value.apPassword,
                    sta_ssid = _uiState.value.staSsid,
                    sta_password = _uiState.value.staPassword,
                    pwm_period = _uiState.value.pwmPeriod.toFloatOrNull() ?: 1.0f,
                    temp_band = _uiState.value.tempBand.toFloatOrNull() ?: 2.0f
                )
                val success = repository.saveConfig(request)
                if (success) {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        message = "Настройки сохранены! ESP32 перезагружает Wi-Fi..."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isSaving = false, message = "Ошибка сохранения")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    message = "Ошибка сети: ${e.message}"
                )
            }
        }
    }

    fun onPwmPeriodChange(value: String) { _uiState.value = _uiState.value.copy(pwmPeriod = value) }
    fun onTempBandChange(value: String) { _uiState.value = _uiState.value.copy(tempBand = value) }
}