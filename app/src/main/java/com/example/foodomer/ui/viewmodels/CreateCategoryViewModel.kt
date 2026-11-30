package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.ui.theme.CategoryIcon
import com.example.foodomer.utils.capitalize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryState(
    val name: String = "",
    val description: String = "",
    val selectedIconKey: String = CategoryIcon.UTENSILS.key,
    val nameError: String? = null,
    val descriptionError: String? = null,
    val isSaving: Boolean = false
)

sealed interface CreateCategoryEvent {
    data class Saved(val categoryName: String) : CreateCategoryEvent
    data class Error(val message: String) : CreateCategoryEvent
}

class CreateCategoryViewModel(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryState())
    val uiState = _uiState.asStateFlow()

    private val _events = Channel<CreateCategoryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun setName(name: String) {
        _uiState.update { it.copy(name = name, nameError = null) }
    }

    fun setDescription(description: String) {
        _uiState.update { it.copy(description = description, descriptionError = null) }
    }

    fun setIconKey(iconKey: String) {
        _uiState.update { it.copy(selectedIconKey = CategoryIcon.fromKey(iconKey).key) }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val trimmedDescription = current.description.trim()
        val nameError = if (trimmedName.isEmpty()) "Category name is required" else null

        if (nameError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    descriptionError = null
                )
            }
            viewModelScope.launch {
                _events.send(CreateCategoryEvent.Error("Please enter a category name."))
            }
            return
        }

        val formattedName = trimmedName.capitalize()
        _uiState.update {
            it.copy(
                name = formattedName,
                description = trimmedDescription,
                nameError = null,
                descriptionError = null,
                isSaving = true
            )
        }

        viewModelScope.launch {
            try {
                val existing = categoryRepository.findByNameIgnoreCase(formattedName)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            nameError = "Category '${existing.name}' already exists",
                            isSaving = false
                        )
                    }
                    _events.send(CreateCategoryEvent.Error("Category '${existing.name}' already exists."))
                    return@launch
                }

                categoryRepository.insert(
                    Category(
                        name = formattedName,
                        description = trimmedDescription,
                        icon = current.selectedIconKey,
                        isDefault = false
                    )
                )
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateCategoryEvent.Saved(formattedName))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateCategoryEvent.Error("Could not save category. Please try again."))
            }
        }
    }
}
