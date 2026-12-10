package com.smartoven.app.ui.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartoven.app.SmartOvenApp
import com.smartoven.app.data.network.BlockDto
import com.smartoven.app.data.network.ProgramDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditorUiState(
    val isLoading: Boolean = true,
    val program: ProgramDto = ProgramDto(0, "", emptyList()),
    val message: String? = null,
    val isDeleted: Boolean = false
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as SmartOvenApp).repository

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun loadProgram(programId: Int?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                repository.discoverAndConnect()
                if (programId == null) {
                    // Новая программа
                    _uiState.value = EditorUiState(
                        isLoading = false,
                        program = ProgramDto(id = System.currentTimeMillis().toInt(), name = "Новая программа", blocks = emptyList())
                    )
                } else {
                    // Загрузка существующей
                    val prog = repository.getProgram(programId)
                    _uiState.value = EditorUiState(isLoading = false, program = prog)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, message = "Ошибка загрузки: ${e.message}")
            }
        }
    }

    fun onNameChange(newName: String) {
        _uiState.value = _uiState.value.copy(program = _uiState.value.program.copy(name = newName))
    }

    fun addBlock(block: BlockDto) {
        val newBlocks = _uiState.value.program.blocks + block
        _uiState.value = _uiState.value.copy(program = _uiState.value.program.copy(blocks = newBlocks))
    }

    fun updateBlock(index: Int, block: BlockDto) {
        val newBlocks = _uiState.value.program.blocks.toMutableList()
        newBlocks[index] = block
        _uiState.value = _uiState.value.copy(program = _uiState.value.program.copy(blocks = newBlocks))
    }

    fun deleteBlock(index: Int) {
        val newBlocks = _uiState.value.program.blocks.toMutableList()
        newBlocks.removeAt(index)
        _uiState.value = _uiState.value.copy(program = _uiState.value.program.copy(blocks = newBlocks))
    }

    fun saveProgram(isSaveAs: Boolean = false) {
        viewModelScope.launch {
            val currentProgram = _uiState.value.program
            val programToSave = if (isSaveAs) {
                currentProgram.copy(id = System.currentTimeMillis().toInt(), name = "${currentProgram.name} (копия)")
            } else {
                currentProgram
            }

            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val success = repository.saveProgram(programToSave)
                if (success) {
                    _uiState.value = _uiState.value.copy(isLoading = false, message = "Сохранено", program = programToSave)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, message = "Ошибка сохранения")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, message = "Ошибка: ${e.message}")
            }
        }
    }

    fun deleteProgram() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val success = repository.deleteProgram(_uiState.value.program.id)
                if (success) {
                    _uiState.value = _uiState.value.copy(isDeleted = true)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, message = "Ошибка удаления")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, message = "Ошибка: ${e.message}")
            }
        }
    }

    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }
}