package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.repositories.FoodRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface FoodDetailsUiState {
    data object Loading : FoodDetailsUiState
    data class Success(val data: FoodWithCategory) : FoodDetailsUiState
    data object NotFound : FoodDetailsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class FoodDetailsViewModel(
    private val foodRepository: FoodRepository
) : ViewModel() {

    private val foodIdFlow = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<FoodDetailsUiState> = foodIdFlow
        .filterNotNull()
        .flatMapLatest { id ->
            foodRepository.getWithCategoryById(id).map { result ->
                if (result != null) FoodDetailsUiState.Success(result) else FoodDetailsUiState.NotFound
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FoodDetailsUiState.Loading
        )

    fun loadFood(id: Int) {
        if (foodIdFlow.value != id) {
            foodIdFlow.value = id
        }
    }
}
