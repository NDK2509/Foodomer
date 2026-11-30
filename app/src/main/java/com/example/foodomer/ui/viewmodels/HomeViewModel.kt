package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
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

data class HomeUiState(
    val foods: List<Food> = emptyList(),
    val totalFoodsCount: Int = 0,
    val categories: List<Category> = emptyList(),
    val categoryNamesById: Map<Int, String> = emptyMap(),
    val pickCountsByFoodId: Map<Int, Int> = emptyMap(),
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val selectedCategoryId: Int? = null,
    val isDeleteDialogOpen: Boolean = false,
    val willDeleteFood: Food? = null,
    val isDeleteCategoryDialogOpen: Boolean = false,
    val willDeleteCategory: Category? = null,
    val isLoading: Boolean = true
)

sealed interface HomeEvent {
    data class Message(val text: String) : HomeEvent
}

private data class HomeFilterState(
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val selectedCategoryId: Int? = null,
    val isDeleteDialogOpen: Boolean = false,
    val willDeleteFood: Food? = null,
    val isDeleteCategoryDialogOpen: Boolean = false,
    val willDeleteCategory: Category? = null
)

class HomeViewModel(
    private val foodRepository: FoodRepository,
    private val categoryRepository: CategoryRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val localState = MutableStateFlow(HomeFilterState())
    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        foodRepository.getAll(),
        categoryRepository.getAll(),
        historyRepository.getFoodPickCounts(),
        localState
    ) { foods, categories, pickCounts, filter ->
        val validCategoryId = filter.selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }
        val query = filter.searchQuery.trim()
        val filteredFoods = foods.filter { food ->
            val matchesCategory = validCategoryId == null || food.categoryId == validCategoryId
            val matchesQuery = query.isEmpty() ||
                food.name.contains(query, ignoreCase = true) ||
                food.description.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        HomeUiState(
            foods = filteredFoods,
            totalFoodsCount = foods.size,
            categories = categories,
            categoryNamesById = categories.associate { it.id to it.name },
            pickCountsByFoodId = pickCounts,
            searchQuery = filter.searchQuery,
            isSearchVisible = filter.isSearchVisible,
            selectedCategoryId = validCategoryId,
            isDeleteDialogOpen = filter.isDeleteDialogOpen,
            willDeleteFood = filter.willDeleteFood,
            isDeleteCategoryDialogOpen = filter.isDeleteCategoryDialogOpen,
            willDeleteCategory = filter.willDeleteCategory,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun toggleSearch() {
        localState.update { state ->
            val nextVisible = !state.isSearchVisible
            state.copy(
                isSearchVisible = nextVisible,
                searchQuery = if (nextVisible) state.searchQuery else ""
            )
        }
    }

    fun setSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun toggleCategoryFilter(categoryId: Int) {
        localState.update { state ->
            val next = if (state.selectedCategoryId == categoryId) null else categoryId
            state.copy(selectedCategoryId = next)
        }
    }

    fun clearFilters() {
        localState.update { it.copy(searchQuery = "", selectedCategoryId = null) }
    }

    fun closeDeleteDialog() {
        localState.update { it.copy(isDeleteDialogOpen = false, willDeleteFood = null) }
    }

    fun requestDeleteFood(food: Food) {
        localState.update { it.copy(willDeleteFood = food, isDeleteDialogOpen = true) }
    }

    fun deleteFood() {
        val target = localState.value.willDeleteFood ?: return
        viewModelScope.launch {
            closeDeleteDialog()
            try {
                // Soft-delete keeps past RandomHistoryScreen entries and their images intact.
                foodRepository.deleteById(target.id)
                _events.send(HomeEvent.Message("Removed '${target.name}'."))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(HomeEvent.Message("Could not remove food. Please try again."))
            }
        }
    }

    fun requestDeleteCategory(category: Category) {
        localState.update { it.copy(willDeleteCategory = category, isDeleteCategoryDialogOpen = true) }
    }

    fun closeDeleteCategoryDialog() {
        localState.update { it.copy(isDeleteCategoryDialogOpen = false, willDeleteCategory = null) }
    }

    fun confirmDeleteCategory() {
        val target = localState.value.willDeleteCategory ?: return
        viewModelScope.launch {
            closeDeleteCategoryDialog()
            try {
                if (categoryRepository.existsFoodsInCategory(target.id)) {
                    _events.send(
                        HomeEvent.Message("Cannot delete '${target.name}' while it still has foods.")
                    )
                } else {
                    categoryRepository.deleteById(target.id)
                    _events.send(HomeEvent.Message("Removed '${target.name}' category."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(HomeEvent.Message("Could not delete category. Please try again."))
            }
        }
    }
}
