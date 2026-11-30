package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.ui.components.randomizer.RandomizerStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class BudgetFilter(val label: String, val maxPrice: Int?) {
    ANY("Any", null),
    UNDER_35K("<= 35k", 35_000),
    UNDER_60K("<= 60k", 60_000),
    UNDER_100K("<= 100k", 100_000),
    UNDER_200K("<= 200k", 200_000)
}

data class RandomizerUiState(
    val foods: List<Food> = emptyList(),
    val categories: List<Category> = emptyList(),
    val mode: Int = RandomizerStatus.FREE_STYLE,
    val selectedCategoryId: Int? = null,
    val selectedMealTypes: Set<MealType> = emptySet(),
    val selectedBudget: BudgetFilter = BudgetFilter.ANY,
    val avoidRecent: Boolean = false,
    val shakeEnabled: Boolean = true,
    val recentFoodIds: Set<Int> = emptySet(),
    val matchingFoodsCount: Int = 0,
    val isRandomizing: Boolean = false,
    val randomizingFood: Food? = null,
    val chosenFood: Food? = null,
    val isLoading: Boolean = true
)

private data class RandomizerLocalState(
    val mode: Int = RandomizerStatus.FREE_STYLE,
    val selectedCategoryId: Int? = null,
    val selectedMealTypes: Set<MealType> = emptySet(),
    val selectedBudget: BudgetFilter = BudgetFilter.ANY,
    val avoidRecent: Boolean = false,
    val shakeEnabled: Boolean = true,
    val isRandomizing: Boolean = false,
    val randomizingFood: Food? = null,
    val chosenFood: Food? = null
)

sealed interface RandomizerEvent {
    data class Message(val text: String) : RandomizerEvent
}

class RandomizerViewModel(
    foodRepository: FoodRepository,
    categoryRepository: CategoryRepository,
    private val historyRepository: HistoryRepository,
    private val random: Random = Random.Default,
    private val stepDelayMs: Long = 110L,
    private val totalSpinSteps: Int = 24
) : ViewModel() {

    private val localState = MutableStateFlow(RandomizerLocalState())
    private val _events = Channel<RandomizerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var spinJob: Job? = null

    val uiState: StateFlow<RandomizerUiState> = combine(
        foodRepository.getAll(),
        categoryRepository.getAll(),
        historyRepository.getAll(),
        localState
    ) { foods, categories, history, local ->
        val resolvedCategoryId = when {
            local.mode == RandomizerStatus.FREE_STYLE -> null
            local.selectedCategoryId != null && categories.any { it.id == local.selectedCategoryId } ->
                local.selectedCategoryId
            else -> categories.firstOrNull()?.id
        }
        val recentIds = history
            .sortedByDescending { it.createdAt }
            .map { it.foodId }
            .distinct()
            .take(RECENT_EXCLUSION_LIMIT)
            .toSet()

        val matching = filterPool(
            foods = foods,
            mode = local.mode,
            categoryId = resolvedCategoryId,
            mealTypes = local.selectedMealTypes,
            budget = local.selectedBudget
        )

        RandomizerUiState(
            foods = foods,
            categories = categories,
            mode = local.mode,
            selectedCategoryId = resolvedCategoryId,
            selectedMealTypes = local.selectedMealTypes,
            selectedBudget = local.selectedBudget,
            avoidRecent = local.avoidRecent,
            shakeEnabled = local.shakeEnabled,
            recentFoodIds = recentIds,
            matchingFoodsCount = matching.size,
            isRandomizing = local.isRandomizing,
            randomizingFood = local.randomizingFood,
            chosenFood = local.chosenFood,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RandomizerUiState(isLoading = true)
    )

    fun setMode(mode: Int) {
        val current = uiState.value
        if (current.isRandomizing) {
            emitMessage("Foodomer is randomizing!")
            return
        }
        if (current.mode == mode) return

        localState.update { state ->
            state.copy(
                mode = mode,
                selectedCategoryId = if (mode == RandomizerStatus.FREE_STYLE) {
                    null
                } else {
                    state.selectedCategoryId ?: current.categories.firstOrNull()?.id
                }
            )
        }
    }

    fun chooseCategory(id: Int) {
        if (uiState.value.isRandomizing) {
            emitMessage("Foodomer is randomizing!")
            return
        }
        localState.update { it.copy(selectedCategoryId = id) }
    }

    fun toggleMealType(mealType: MealType) {
        if (uiState.value.isRandomizing) {
            emitMessage("Foodomer is randomizing!")
            return
        }
        localState.update { state ->
            val updated = if (mealType in state.selectedMealTypes) {
                state.selectedMealTypes - mealType
            } else {
                state.selectedMealTypes + mealType
            }
            state.copy(selectedMealTypes = updated)
        }
    }

    fun setBudgetFilter(budget: BudgetFilter) {
        if (uiState.value.isRandomizing) {
            emitMessage("Foodomer is randomizing!")
            return
        }
        localState.update { it.copy(selectedBudget = budget) }
    }

    fun setAvoidRecent(enabled: Boolean) {
        if (uiState.value.isRandomizing) {
            emitMessage("Foodomer is randomizing!")
            return
        }
        localState.update { it.copy(avoidRecent = enabled) }
    }

    fun setShakeEnabled(enabled: Boolean) {
        localState.update { it.copy(shakeEnabled = enabled) }
    }

    fun randomFood() {
        val snapshot = uiState.value
        if (snapshot.isRandomizing || spinJob?.isActive == true) {
            emitMessage("Foodomer is randomizing!")
            return
        }

        val filteredPool = filterPool(
            foods = snapshot.foods,
            mode = snapshot.mode,
            categoryId = snapshot.selectedCategoryId,
            mealTypes = snapshot.selectedMealTypes,
            budget = snapshot.selectedBudget
        )

        if (filteredPool.isEmpty()) {
            emitMessage("No foods available for this selection!")
            return
        }

        val pool = if (snapshot.avoidRecent && snapshot.recentFoodIds.isNotEmpty()) {
            val freshPool = filteredPool.filter { it.id !in snapshot.recentFoodIds }
            if (freshPool.isNotEmpty()) {
                freshPool
            } else {
                emitMessage("All matching dishes were picked recently — spinning from all matches.")
                filteredPool
            }
        } else {
            filteredPool
        }

        spinJob = viewModelScope.launch {
            localState.update { it.copy(isRandomizing = true, chosenFood = null) }
            try {
                var lastIndex = -1
                var selectedIndex = 0
                val steps = totalSpinSteps.coerceAtLeast(1)

                for (step in 0 until steps) {
                    selectedIndex = if (pool.size > 1) {
                        var candidate = random.nextInt(pool.size)
                        if (candidate == lastIndex) {
                            candidate = (candidate + 1) % pool.size
                        }
                        candidate
                    } else {
                        0
                    }
                    lastIndex = selectedIndex
                    val candidateFood = pool[selectedIndex]
                    localState.update { it.copy(randomizingFood = candidateFood) }

                    if (stepDelayMs > 0L && step < steps - 1) {
                        val extraDelay = if (step >= steps - 6) (step - (steps - 6)) * 35L else 0L
                        delay(stepDelayMs + extraDelay)
                    }
                }

                val result = pool[selectedIndex]
                historyRepository.insert(History(foodId = result.id))
                localState.update {
                    it.copy(
                        randomizingFood = result,
                        chosenFood = result,
                        isRandomizing = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(RandomizerEvent.Message("Could not record pick in history. Please try again."))
            } finally {
                localState.update { it.copy(isRandomizing = false) }
            }
        }
    }

    private fun filterPool(
        foods: List<Food>,
        mode: Int,
        categoryId: Int?,
        mealTypes: Set<MealType>,
        budget: BudgetFilter
    ): List<Food> {
        val byCategory = when (mode) {
            RandomizerStatus.FREE_STYLE -> foods
            else -> if (categoryId == null) emptyList() else foods.filter { it.categoryId == categoryId }
        }
        return byCategory.filter { food ->
            val matchesMeal = mealTypes.isEmpty() || food.mealTypes.any { it in mealTypes }
            val maxPrice = budget.maxPrice
            val matchesBudget = maxPrice == null || food.price <= maxPrice
            matchesMeal && matchesBudget
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.send(RandomizerEvent.Message(message))
        }
    }

    override fun onCleared() {
        spinJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val RECENT_EXCLUSION_LIMIT = 3
    }
}
