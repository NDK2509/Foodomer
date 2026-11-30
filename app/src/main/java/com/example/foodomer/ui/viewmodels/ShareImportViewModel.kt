package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.share.FoodSharePayload
import com.example.foodomer.share.FoodSharePayloadCodec
import com.example.foodomer.share.ImportFoodResult
import com.example.foodomer.share.ImportFoodUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShareImportUiState(
    val pendingPayload: FoodSharePayload? = null,
    val isImporting: Boolean = false
)

sealed interface ShareImportEvent {
    data class Imported(val result: ImportFoodResult) : ShareImportEvent
    data class Error(val message: String) : ShareImportEvent
}

class ShareImportViewModel(
    private val importFoodUseCase: ImportFoodUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShareImportUiState())
    val uiState: StateFlow<ShareImportUiState> = _uiState.asStateFlow()

    private val _events = Channel<ShareImportEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onUriDetected(rawUri: String) {
        val result = FoodSharePayloadCodec.decode(rawUri)
        result.onSuccess { payload ->
            _uiState.update { it.copy(pendingPayload = payload, isImporting = false) }
        }.onFailure {
            viewModelScope.launch {
                _events.send(ShareImportEvent.Error("Not a valid Foodomer dish share payload."))
            }
        }
    }

    fun dismissImportDialog() {
        if (_uiState.value.isImporting) return
        _uiState.update { it.copy(pendingPayload = null) }
    }

    fun confirmImport() {
        val current = _uiState.value
        val payload = current.pendingPayload ?: return
        if (current.isImporting) return

        _uiState.update { it.copy(isImporting = true) }
        viewModelScope.launch {
            try {
                val imported = importFoodUseCase(payload)
                _uiState.update { it.copy(pendingPayload = null, isImporting = false) }
                _events.send(ShareImportEvent.Imported(imported))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isImporting = false) }
                _events.send(ShareImportEvent.Error("Could not import dish. Please try again."))
            }
        }
    }
}
