package com.example.foodomer.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.HistoryWithFood
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.utils.formatDateOnly
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class FoodieInsights(
    val weeklySpend: Long = 0L,
    val weeklyPickCount: Int = 0,
    val weeklyAverageSpend: Long = 0L,
    val mostPickedFoodName: String? = null,
    val mostPickedCount: Int = 0,
    val favoriteCategoryName: String? = null,
    val favoriteCategoryCount: Int = 0,
    val activeDayStreak: Int = 0
)

data class RandomHistoryUiState(
    val groupedHistory: Map<String, List<HistoryWithFood>> = emptyMap(),
    val insights: FoodieInsights = FoodieInsights(),
    val totalCount: Int = 0,
    val isLoading: Boolean = true
) {
    val isEmpty: Boolean get() = !isLoading && totalCount == 0
}

class RandomHistoryViewModel(
    private val historyRepository: HistoryRepository,
    categoryRepository: CategoryRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    val uiState: StateFlow<RandomHistoryUiState> = combine(
        historyRepository.getAllWithFood(),
        categoryRepository.getAll()
    ) { items, categories ->
        val sorted = items.sortedByDescending { it.createdAt }
        RandomHistoryUiState(
            groupedHistory = groupHistoryByDate(sorted),
            insights = computeInsights(
                history = sorted,
                categories = categories,
                nowMillis = nowProvider(),
                zoneId = zoneId
            ),
            totalCount = sorted.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RandomHistoryUiState(isLoading = true)
    )

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.deleteAll()
        }
    }

    companion object {
        /**
         * Groups history entries chronologically by formatted date using a [LinkedHashMap]
         * so section order stays deterministic.
         */
        fun groupHistoryByDate(historyList: List<HistoryWithFood>): Map<String, List<HistoryWithFood>> {
            val grouped = LinkedHashMap<String, MutableList<HistoryWithFood>>()
            for (item in historyList) {
                val dateKey = formatDateOnly(item.createdAt)
                grouped.getOrPut(dateKey) { mutableListOf() }.add(item)
            }
            return grouped
        }

        fun computeInsights(
            history: List<HistoryWithFood>,
            categories: List<Category>,
            nowMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): FoodieInsights {
            if (history.isEmpty()) return FoodieInsights()

            val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val windowStart = today.minusDays(6)

            val weeklyEntries = history.filter { item ->
                val itemDate = Instant.ofEpochMilli(item.createdAt).atZone(zoneId).toLocalDate()
                !itemDate.isBefore(windowStart) && !itemDate.isAfter(today)
            }
            val weeklyPickCount = weeklyEntries.size
            val weeklySpend = weeklyEntries.sumOf { it.food.price.toLong() }
            val weeklyAverageSpend = if (weeklyPickCount > 0) weeklySpend / weeklyPickCount else 0L

            val byFood = history.groupBy { it.foodId }
            val topFoodEntry = byFood.entries.maxWithOrNull(
                compareBy<Map.Entry<Int, List<HistoryWithFood>>> { it.value.size }
                    .thenBy { entry -> entry.value.maxOf { it.createdAt } }
                    .thenByDescending { it.key }
            )

            val categoryMap = categories.associateBy { it.id }
            val byCategory = history
                .filter { categoryMap.containsKey(it.food.categoryId) }
                .groupBy { it.food.categoryId }
            val topCategoryEntry = byCategory.entries.maxWithOrNull(
                compareBy<Map.Entry<Int, List<HistoryWithFood>>> { it.value.size }
                    .thenBy { entry -> entry.value.maxOf { it.createdAt } }
                    .thenByDescending { it.key }
            )

            val activeDates: Set<LocalDate> = history.mapTo(HashSet()) { item ->
                Instant.ofEpochMilli(item.createdAt).atZone(zoneId).toLocalDate()
            }
            var streakCursor: LocalDate? = when {
                today in activeDates -> today
                today.minusDays(1) in activeDates -> today.minusDays(1)
                else -> null
            }
            var streak = 0
            while (streakCursor != null && streakCursor in activeDates) {
                streak++
                streakCursor = streakCursor.minusDays(1)
            }

            return FoodieInsights(
                weeklySpend = weeklySpend,
                weeklyPickCount = weeklyPickCount,
                weeklyAverageSpend = weeklyAverageSpend,
                mostPickedFoodName = topFoodEntry?.value?.firstOrNull()?.food?.name,
                mostPickedCount = topFoodEntry?.value?.size ?: 0,
                favoriteCategoryName = topCategoryEntry?.key?.let { categoryMap[it]?.name },
                favoriteCategoryCount = topCategoryEntry?.value?.size ?: 0,
                activeDayStreak = streak
            )
        }
    }
}
