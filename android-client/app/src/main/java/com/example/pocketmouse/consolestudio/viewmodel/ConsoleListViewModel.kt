package com.example.pocketmouse.consolestudio.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketmouse.consolestudio.data.repository.ConsoleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ConsoleListUiState(
    val consoles: List<com.example.pocketmouse.consolestudio.data.model.ConsoleConfig> = emptyList(),
    val isLoading: Boolean = true
)

class ConsoleListViewModel(application: Application) : AndroidViewModel(application) {

    val repository = ConsoleRepository(application)

    private val _uiState = MutableStateFlow(ConsoleListUiState())
    val uiState: StateFlow<ConsoleListUiState> = _uiState.asStateFlow()

    init {
        // Collect the repository's consoles flow for the ViewModel's lifetime
        repository.consoles
            .onEach { list ->
                _uiState.value = ConsoleListUiState(consoles = list, isLoading = false)
            }
            .launchIn(viewModelScope)

        // Initial load from database
        viewModelScope.launch { repository.loadAll() }
    }

    fun loadConsoles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            repository.loadAll()
        }
    }

    fun deleteConsole(id: String) {
        viewModelScope.launch { repository.deleteConsole(id) }
    }

    fun duplicateConsole(id: String) {
        viewModelScope.launch { repository.duplicateConsole(id) }
    }
}
