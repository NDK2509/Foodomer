package com.example.foodomer

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.HistoryDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodPickCount
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.entities.HistoryWithFood
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.ui.viewmodels.RandomHistoryViewModel
import com.example.foodomer.utils.formatDateOnly
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class RandomHistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeHistoryDAO(initial: List<HistoryWithFood> = emptyList()) : HistoryDAO {
        val entries = MutableStateFlow(initial)
        override fun getAll(): Flow<List<History>> = MutableStateFlow(emptyList())
        override fun getById(id: Int): Flow<History?> = MutableStateFlow(null)
        override suspend fun insert(entity: History) {}
        override suspend fun update(entity: History) {}
        override suspend fun delete(entity: History) {}
        override fun getAllWithFood(): Flow<List<HistoryWithFood>> = entries
        override fun getWithFoodById(id: Int): Flow<HistoryWithFood?> = MutableStateFlow(null)
        override fun getFoodPickCounts(): Flow<List<FoodPickCount>> = MutableStateFlow(emptyList())
        override suspend fun deleteAll() {
            entries.value = emptyList()
        }
    }

    private class FakeCategoryDAO(initial: List<Category> = emptyList()) : CategoryDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Category>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Category?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: Category) {}
        override suspend fun update(entity: Category) {}
        override suspend fun delete(entity: Category) {}
        override suspend fun softDelete(id: Int) {}
        override suspend fun deleteAllCustom() {}
        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean = false
        override suspend fun findByNameIgnoreCase(name: String): Category? = null
        override suspend fun insertAndReturnId(category: Category): Long = category.id.toLong()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_groupsChronologicallyNewestFirstAndClearsHistory() = runTest(testDispatcher) {
        val zone = ZoneId.systemDefault()
        val day1Ts = LocalDateTime.of(2026, 11, 28, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val day2Ts1 = LocalDateTime.of(2026, 11, 29, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val day2Ts2 = LocalDateTime.of(2026, 11, 29, 15, 0).atZone(zone).toInstant().toEpochMilli()

        val cat = Category(1, "Noodles", "Warm bowls")
        val pho = Food(1, 1, "Pho", 50000, "", "Morning")
        val bun = Food(2, 1, "Bun Cha", 45000, "", "Lunch")

        val dao = FakeHistoryDAO(
            listOf(
                HistoryWithFood(1, 1, day1Ts, pho),
                HistoryWithFood(2, 2, day2Ts1, bun),
                HistoryWithFood(3, 1, day2Ts2, pho)
            )
        )
        val viewModel = RandomHistoryViewModel(
            HistoryRepository(dao, testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat)), testDispatcher),
            nowProvider = { day2Ts2 },
            zoneId = zone
        )
        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isEmpty)
        assertEquals(3, state.totalCount)
        assertEquals(145000L, state.insights.weeklySpend)
        assertEquals("Pho", state.insights.mostPickedFoodName)
        assertEquals("Noodles", state.insights.favoriteCategoryName)
        assertEquals(2, state.insights.activeDayStreak)

        val keys = state.groupedHistory.keys.toList()
        assertEquals(listOf(formatDateOnly(day2Ts2), formatDateOnly(day1Ts)), keys)
        assertEquals(listOf(3, 2), state.groupedHistory[keys[0]]?.map { it.id })

        viewModel.clearHistory()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEmpty)
        assertEquals(0, viewModel.uiState.value.totalCount)
        collector.cancel()
    }

    @Test
    fun computeInsights_calculates7DayWindowAverageTopDishCategoryAndStreak() {
        val zone = ZoneId.of("UTC")
        val nowMillis = LocalDateTime.of(2026, 11, 30, 12, 0).atZone(zone).toInstant().toEpochMilli()
        val todayTs = LocalDateTime.of(2026, 11, 30, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val yesterdayTs = LocalDateTime.of(2026, 11, 29, 12, 0).atZone(zone).toInstant().toEpochMilli()
        val twoDaysAgoTs = LocalDateTime.of(2026, 11, 28, 18, 0).atZone(zone).toInstant().toEpochMilli()
        val oldTs = LocalDateTime.of(2026, 11, 10, 12, 0).atZone(zone).toInstant().toEpochMilli()

        val categories = listOf(
            Category(1, "Vietnamese", "Local"),
            Category(2, "Japanese", "Sushi")
        )
        val pho = Food(1, 1, "Pho Bo", 50000, "", "Beef")
        val ramen = Food(2, 2, "Ramen", 100000, "", "Tonkotsu")

        val history = listOf(
            HistoryWithFood(1, 1, todayTs, pho),
            HistoryWithFood(2, 1, yesterdayTs, pho),
            HistoryWithFood(3, 2, twoDaysAgoTs, ramen),
            HistoryWithFood(4, 2, oldTs, ramen) // outside 7-day window, still counts for overall top/category
        )

        val insights = RandomHistoryViewModel.computeInsights(history, categories, nowMillis, zone)

        assertEquals(200000L, insights.weeklySpend)
        assertEquals(3, insights.weeklyPickCount)
        assertEquals(66666L, insights.weeklyAverageSpend)
        assertEquals("Pho Bo", insights.mostPickedFoodName)
        assertEquals(2, insights.mostPickedCount)
        assertEquals("Vietnamese", insights.favoriteCategoryName)
        assertEquals(2, insights.favoriteCategoryCount)
        assertEquals(3, insights.activeDayStreak)
    }
}
