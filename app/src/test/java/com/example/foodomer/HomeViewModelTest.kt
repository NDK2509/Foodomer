package com.example.foodomer

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.daos.HistoryDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodPickCount
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.entities.HistoryWithFood
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.ui.viewmodels.HomeEvent
import com.example.foodomer.ui.viewmodels.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO(initial: List<Food> = emptyList()) : FoodDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id && !it.deleted } }
        override suspend fun insert(entity: Food) {}
        override suspend fun update(entity: Food) {}
        override suspend fun delete(entity: Food) {
            items.value = items.value.filterNot { it.id == entity.id }
        }
        override suspend fun softDelete(id: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(deleted = true) else it }
        }
        override fun getByCategoryId(categoryId: Int): Flow<List<Food>> = MutableStateFlow(emptyList())
        override fun getAllWithCategory(): Flow<List<FoodWithCategory>> = MutableStateFlow(emptyList())
        override fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> = MutableStateFlow(null)
        override suspend fun insertAndReturnId(food: Food): Long = food.id.toLong()
    }

    private class FakeCategoryDAO(
        initial: List<Category> = emptyList(),
        private val foodDao: FakeFoodDAO
    ) : CategoryDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Category>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Category?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: Category) {}
        override suspend fun update(entity: Category) {}
        override suspend fun delete(entity: Category) {}
        override suspend fun softDelete(id: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(deleted = true) else it }
        }
        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean =
            foodDao.items.value.any { it.categoryId == categoryId && !it.deleted }
        override suspend fun findByNameIgnoreCase(name: String): Category? = null
        override suspend fun insertAndReturnId(category: Category): Long = category.id.toLong()
    }

    private class FakeHistoryDAO(counts: List<FoodPickCount> = emptyList()) : HistoryDAO {
        val pickCounts = MutableStateFlow(counts)
        override fun getAll(): Flow<List<History>> = MutableStateFlow(emptyList())
        override fun getById(id: Int): Flow<History?> = MutableStateFlow(null)
        override suspend fun insert(entity: History) {}
        override suspend fun update(entity: History) {}
        override suspend fun delete(entity: History) {}
        override fun getAllWithFood(): Flow<List<HistoryWithFood>> = MutableStateFlow(emptyList())
        override fun getWithFoodById(id: Int): Flow<HistoryWithFood?> = MutableStateFlow(null)
        override fun getFoodPickCounts(): Flow<List<FoodPickCount>> = pickCounts
        override suspend fun deleteAll() {}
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
    fun filters_softDeleteFood_andCategoryEmptyGuard_workCorrectly() = runTest(testDispatcher) {
        val cat1 = Category(1, "Breakfast", "Morning")
        val cat2 = Category(2, "Lunch", "Afternoon")
        val pho = Food(1, 1, "Pho Bo", 55000, "file:///pho.jpg", "Beef noodle soup")
        val bun = Food(2, 2, "Bun Cha", 45000, "file:///bun.jpg", "Grilled pork")

        val foodDao = FakeFoodDAO(listOf(pho, bun))
        val categoryDao = FakeCategoryDAO(listOf(cat1, cat2), foodDao)
        val historyDao = FakeHistoryDAO(listOf(FoodPickCount(1, 3), FoodPickCount(2, 1)))

        val viewModel = HomeViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher),
            HistoryRepository(historyDao, testDispatcher)
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.foods.size)
        assertEquals(3, viewModel.uiState.value.pickCountsByFoodId[1])

        viewModel.toggleSearch()
        viewModel.setSearchQuery("bun")
        advanceUntilIdle()
        assertEquals(listOf(bun), viewModel.uiState.value.foods)

        viewModel.clearFilters()
        viewModel.toggleCategoryFilter(1)
        advanceUntilIdle()
        assertEquals(listOf(pho), viewModel.uiState.value.foods)

        // Category 1 still has active food 'pho', so deletion must be blocked with message.
        viewModel.clearFilters()
        viewModel.requestDeleteCategory(cat1)
        advanceUntilIdle()
        viewModel.confirmDeleteCategory()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.categories.size)
        assertEquals(
            HomeEvent.Message("Cannot delete 'Breakfast' while it still has foods."),
            viewModel.events.first()
        )

        // Now soft-delete 'pho' (cat1 becomes empty of active foods).
        viewModel.requestDeleteFood(pho)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isDeleteDialogOpen)
        viewModel.deleteFood()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeleteDialogOpen)
        assertNull(viewModel.uiState.value.willDeleteFood)
        assertEquals(listOf(bun), viewModel.uiState.value.foods)
        assertTrue(foodDao.items.value.first { it.id == 1 }.deleted)
        assertEquals(HomeEvent.Message("Removed 'Pho Bo'."), viewModel.events.first())

        // Now cat1 has no active foods, so deleting cat1 succeeds cleanly.
        viewModel.requestDeleteCategory(cat1)
        advanceUntilIdle()
        viewModel.confirmDeleteCategory()
        advanceUntilIdle()
        assertEquals(listOf(cat2), viewModel.uiState.value.categories)
        assertEquals(HomeEvent.Message("Removed 'Breakfast' category."), viewModel.events.first())

        collector.cancel()
    }
}
