package com.smartoven.app.ui.programs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartoven.app.SmartOvenApp
import com.smartoven.app.data.network.ProgramDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProgramsUiState(
    val isLoading: Boolean = true,
    val programs: List<ProgramDto> = emptyList(),
    val error: String? = null
)

class ProgramsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as SmartOvenApp).repository
    private val app = application as SmartOvenApp

    private val _uiState = MutableStateFlow(ProgramsUiState())
    val uiState: StateFlow<ProgramsUiState> = _uiState.asStateFlow()

    init {
        loadPrograms()
    }

    fun loadPrograms() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                repository.discoverAndConnect()
                val programs = repository.getPrograms()
                _uiState.value = ProgramsUiState(isLoading = false, programs = programs)
            } catch (e: Exception) {
                _uiState.value = ProgramsUiState(isLoading = false, error = e.message)
            }
        }
    }

    fun startProgram(id: Int) {
        viewModelScope.launch {
            try {
                // Если ESP32 подтвердила запуск:
                if (repository.startProgram(id)) {
                    app.shouldServiceRun = true // <--- ВКЛЮЧАЕМ ТРИГГЕР
                    app.reconcileService()      // <--- ЗАПУСКАЕМ СЕРВИС
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Ошибка запуска: ${e.message}")
            }
        }
    }
}