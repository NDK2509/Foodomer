package com.example.foodomer.ui.viewmodels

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO(initial: List<Food> = emptyList()) : FoodDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id && !it.deleted } }
        override suspend fun insert(entity: Food) {}
        override suspend fun insertAndReturnId(food: Food): Long = food.id.toLong()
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
        override suspend fun deleteAll() {
            items.value = emptyList()
        }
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
            items.value = items.value.map {
                if (it.id == id && !it.isDefault) it.copy(deleted = true) else it
            }
        }
        override suspend fun deleteAllCustom() {
            items.value = items.value.filter { it.isDefault }
        }
        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean =
            foodDao.items.value.any { it.categoryId == categoryId && !it.deleted }
        override suspend fun findByNameIgnoreCase(name: String): Category? = null
        override suspend fun insertAndReturnId(category: Category): Long = category.id.toLong()
    }

    private class FakeHistoryDAO(initial: List<History> = emptyList()) : HistoryDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<History>> = items
        override fun getById(id: Int): Flow<History?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: History) {}
        override suspend fun update(entity: History) {}
        override suspend fun delete(entity: History) {}
        override fun getAllWithFood(): Flow<List<HistoryWithFood>> = MutableStateFlow(emptyList())
        override fun getWithFoodById(id: Int): Flow<HistoryWithFood?> = MutableStateFlow(null)
        override fun getFoodPickCounts(): Flow<List<FoodPickCount>> = MutableStateFlow(emptyList())
        override suspend fun deleteAll() {
            items.value = emptyList()
        }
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
    fun requestDeleteCategory_blocksDefaultCategory() = runTest(testDispatcher) {
        val defaultCat = Category(1, "Noodles", "Broths", icon = "noodles", isDefault = true)
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(listOf(defaultCat), foodDao)
        val historyDao = FakeHistoryDAO()

        val viewModel = SettingsViewModel(
            CategoryRepository(categoryDao, testDispatcher),
            FoodRepository(foodDao, testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            runInTransaction = { it() }
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.requestDeleteCategory(defaultCat)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.categoryToDelete)
        assertEquals(
            SettingsEvent.Message("Default categories cannot be deleted."),
            viewModel.events.first()
        )
        assertEquals(1, viewModel.uiState.value.categories.size)

        collector.cancel()
    }

    @Test
    fun confirmDeleteCategory_respectsActiveFoodGuard_andDeletesEmptyCustomCategory() = runTest(testDispatcher) {
        val defaultCat = Category(1, "Noodles", "Broths", icon = "noodles", isDefault = true)
        val customCat = Category(2, "Seafood", "Fresh fish", icon = "seafood", isDefault = false)
        val emptyCustomCat = Category(3, "Coffee", "Cafe", icon = "coffee", isDefault = false)
        val crab = Food(1, 2, "Steamed Crab", 120000, "", "")

        val foodDao = FakeFoodDAO(listOf(crab))
        val categoryDao = FakeCategoryDAO(listOf(defaultCat, customCat, emptyCustomCat), foodDao)
        val historyDao = FakeHistoryDAO()

        val viewModel = SettingsViewModel(
            CategoryRepository(categoryDao, testDispatcher),
            FoodRepository(foodDao, testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            runInTransaction = { it() }
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Custom category with active food is blocked
        viewModel.requestDeleteCategory(customCat)
        advanceUntilIdle()
        viewModel.confirmDeleteCategory()
        advanceUntilIdle()
        assertEquals(
            SettingsEvent.Message("Cannot delete 'Seafood' while it still has foods."),
            viewModel.events.first()
        )
        assertEquals(3, viewModel.uiState.value.categories.size)

        // Empty custom category is soft-deleted cleanly
        viewModel.requestDeleteCategory(emptyCustomCat)
        advanceUntilIdle()
        viewModel.confirmDeleteCategory()
        advanceUntilIdle()
        assertEquals(
            SettingsEvent.Message("Removed 'Coffee' category."),
            viewModel.events.first()
        )
        assertEquals(listOf(defaultCat, customCat), viewModel.uiState.value.categories)

        collector.cancel()
    }

    @Test
    fun confirmDeleteAllData_deletesFoodsHistoryAndCustomCategories_preservingDefaults() = runTest(testDispatcher) {
        val defaultCat = Category(1, "Noodles", "Broths", icon = "noodles", isDefault = true)
        val customCat = Category(2, "Pizza", "Wood-fired", icon = "pizza", isDefault = false)
        val pho = Food(1, 1, "Pho Bo", 65000, "", "")
        val margherita = Food(2, 2, "Margherita", 150000, "", "")
        val pick = History(1, 1)

        val foodDao = FakeFoodDAO(listOf(pho, margherita))
        val categoryDao = FakeCategoryDAO(listOf(defaultCat, customCat), foodDao)
        val historyDao = FakeHistoryDAO(listOf(pick))

        val viewModel = SettingsViewModel(
            CategoryRepository(categoryDao, testDispatcher),
            FoodRepository(foodDao, testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            runInTransaction = { it() }
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.foodsCount)
        assertEquals(1, viewModel.uiState.value.customCategoriesCount)

        viewModel.requestDeleteAllData()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isDeleteAllDialogOpen)

        viewModel.confirmDeleteAllData()
        advanceUntilIdle()

        assertTrue(foodDao.items.value.isEmpty())
        assertTrue(historyDao.items.value.isEmpty())
        assertEquals(listOf(defaultCat), categoryDao.items.value)
        assertEquals(0, viewModel.uiState.value.foodsCount)
        assertEquals(0, viewModel.uiState.value.customCategoriesCount)
        assertEquals(
            SettingsEvent.Message("Deleted all foods, history, and custom categories."),
            viewModel.events.first()
        )

        collector.cancel()
    }
}
