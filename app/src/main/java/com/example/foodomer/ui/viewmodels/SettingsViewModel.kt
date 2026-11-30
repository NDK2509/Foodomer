package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val categories: List<Category> = emptyList(),
    val foodsCount: Int = 0,
    val customCategoriesCount: Int = 0,
    val categoryToDelete: Category? = null,
    val isDeleteAllDialogOpen: Boolean = false,
    val isProcessing: Boolean = false
)

sealed interface SettingsEvent {
    data class Message(val text: String) : SettingsEvent
}

private data class SettingsModalState(
    val categoryToDelete: Category? = null,
    val isDeleteAllDialogOpen: Boolean = false,
    val isProcessing: Boolean = false
)

class SettingsViewModel(
    private val categoryRepository: CategoryRepository,
    private val foodRepository: FoodRepository,
    private val historyRepository: HistoryRepository,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit
) : ViewModel() {

    private val localState = MutableStateFlow(SettingsModalState())
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        categoryRepository.getAll(),
        foodRepository.getAll(),
        localState
    ) { categories, foods, modal ->
        SettingsUiState(
            categories = categories,
            foodsCount = foods.size,
            customCategoriesCount = categories.count { !it.isDefault },
            categoryToDelete = modal.categoryToDelete,
            isDeleteAllDialogOpen = modal.isDeleteAllDialogOpen,
            isProcessing = modal.isProcessing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun requestDeleteCategory(category: Category) {
        if (category.isDefault) {
            viewModelScope.launch {
                _events.send(SettingsEvent.Message("Default categories cannot be deleted."))
            }
            return
        }
        localState.update { it.copy(categoryToDelete = category) }
    }

    fun dismissDeleteCategory() {
        localState.update { it.copy(categoryToDelete = null) }
    }

    fun confirmDeleteCategory() {
        val target = localState.value.categoryToDelete ?: return
        dismissDeleteCategory()
        if (target.isDefault) {
            viewModelScope.launch {
                _events.send(SettingsEvent.Message("Default categories cannot be deleted."))
            }
            return
        }

        viewModelScope.launch {
            try {
                if (categoryRepository.existsFoodsInCategory(target.id)) {
                    _events.send(
                        SettingsEvent.Message("Cannot delete '${target.name}' while it still has foods.")
                    )
                } else {
                    categoryRepository.deleteById(target.id)
                    _events.send(SettingsEvent.Message("Removed '${target.name}' category."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.Message("Could not delete category. Please try again."))
            }
        }
    }

    fun requestDeleteAllData() {
        localState.update { it.copy(isDeleteAllDialogOpen = true) }
    }

    fun dismissDeleteAllData() {
        if (localState.value.isProcessing) return
        localState.update { it.copy(isDeleteAllDialogOpen = false) }
    }

    fun confirmDeleteAllData() {
        if (localState.value.isProcessing) return
        localState.update { it.copy(isProcessing = true, isDeleteAllDialogOpen = false) }

        viewModelScope.launch {
            try {
                runInTransaction {
                    historyRepository.deleteAll()
                    foodRepository.deleteAll()
                    categoryRepository.deleteAllCustom()
                }
                _events.send(
                    SettingsEvent.Message("Deleted all foods, history, and custom categories.")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(
                    SettingsEvent.Message("Could not delete all data. Please try again.")
                )
            } finally {
                localState.update { it.copy(isProcessing = false) }
            }
        }
    }
}
