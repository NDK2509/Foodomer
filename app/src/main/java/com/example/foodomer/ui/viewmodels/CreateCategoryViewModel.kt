package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.repositories.CategoryRepository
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

    fun save() {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val trimmedDescription = current.description.trim()
        val nameError = if (trimmedName.isEmpty()) "Category name is required" else null
        val descriptionError = if (trimmedDescription.isEmpty()) "Description is required" else null

        if (nameError != null || descriptionError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    descriptionError = descriptionError
                )
            }
            viewModelScope.launch {
                _events.send(CreateCategoryEvent.Error("Please fill all of the fields above!"))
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
                categoryRepository.insert(
                    Category(
                        name = formattedName,
                        description = trimmedDescription
                    )
                )
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateCategoryEvent.Saved(formattedName))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateCategoryEvent.Error("Could not save category. Please try again."))
            }
        }
    }
}
