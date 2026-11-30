package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MapUiState(
    val pinnedFoods: List<Food> = emptyList(),
    val categoryNamesById: Map<Int, String> = emptyMap(),
    val selectedFood: Food? = null,
    val isLoading: Boolean = true
)

class MapViewModel(
    foodRepository: FoodRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val requestedFocusFoodId = MutableStateFlow<Int?>(null)
    private val manuallySelectedFoodId = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<MapUiState> = combine(
        foodRepository.getAll(),
        categoryRepository.getAll(),
        requestedFocusFoodId,
        manuallySelectedFoodId
    ) { foods, categories, focusId, manualId ->
        val pinned = foods.filter { it.hasCoordinates }
        val resolvedSelected = pinned.find { it.id == manualId }
            ?: pinned.find { it.id == focusId }
            ?: pinned.firstOrNull()

        MapUiState(
            pinnedFoods = pinned,
            categoryNamesById = categories.associate { it.id to it.name },
            selectedFood = resolvedSelected,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState(isLoading = true)
    )

    fun focusFood(foodId: Int?) {
        if (foodId != null && foodId > 0) {
            requestedFocusFoodId.value = foodId
            manuallySelectedFoodId.value = foodId
        }
    }

    fun selectFood(food: Food?) {
        manuallySelectedFoodId.value = food?.id
    }
}
