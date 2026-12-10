package com.smartoven.app.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartoven.app.SmartOvenApp
import com.smartoven.app.data.network.OvenStatus
import com.smartoven.app.data.repository.ConnectionMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MainUiState(
    val isDiscovering: Boolean = true,
    val isConnected: Boolean = false,
    val isLedOn: Boolean = false,
    val status: OvenStatus? = null,
    val mode: ConnectionMode = ConnectionMode.NONE,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as SmartOvenApp).repository
    private val app = application as SmartOvenApp

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    init {
        discover()
    }

    fun discover() {
        viewModelScope.launch {
            _uiState.value = MainUiState(isDiscovering = true)
            try {
                val mode = repository.discoverAndConnect()
                val isLedOn = repository.getLedState()
                _uiState.value = MainUiState(
                    isDiscovering = false,
                    isConnected = true,
                    isLedOn = isLedOn,
                    mode = mode
                )
                startPolling()
            } catch (e: Exception) {
                _uiState.value = MainUiState(isDiscovering = false, isConnected = false, error = e.message)
            }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val status = repository.getStatus()
                    _uiState.value = _uiState.value.copy(status = status, error = null)

                    if (status.state == "idle") {
                        if (app.shouldServiceRun) {
                            app.shouldServiceRun = false
                            app.reconcileService()
                        }
                    } else {
                        if (app.shouldServiceRun) {
                            app.reconcileService()
                        }
                    }
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(error = "Потеряна связь с духовкой")
                }
                delay(1000)
            }
        }
    }

    fun toggleLed() {
        viewModelScope.launch {
            val current = _uiState.value.isLedOn
            try {
                if (repository.setLedState(!current)) {
                    _uiState.value = _uiState.value.copy(isLedOn = !current)
                }
            } catch (_: Exception) {}
        }
    }

    fun skipProgram() { viewModelScope.launch { repository.skipProgram() } }
    fun resumeProgram() { viewModelScope.launch { repository.resumeProgram() } }

    fun stopProgram() {
        viewModelScope.launch {
            if (repository.stopProgram()) {
                app.shouldServiceRun = false
                app.reconcileService()
            }
        }
    }
}