package com.example.foodomer

import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.ui.viewmodels.FoodDetailsUiState
import com.example.foodomer.ui.viewmodels.FoodDetailsViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodDetailsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO(initial: List<FoodWithCategory> = emptyList()) : FoodDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.map { it.food }.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = getAll().map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: Food) {}
        override suspend fun update(entity: Food) {}
        override suspend fun delete(entity: Food) {}
        override suspend fun softDelete(id: Int) {}
        override fun getByCategoryId(categoryId: Int): Flow<List<Food>> = MutableStateFlow(emptyList())
        override fun getAllWithCategory(): Flow<List<FoodWithCategory>> = items
        override fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> =
            items.map { list -> list.find { it.food.id == id && !it.food.deleted } }
        override suspend fun insertAndReturnId(food: Food): Long = food.id.toLong()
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
    fun loadFood_switchesIdsCleanlyAndHandlesNotFound() = runTest(testDispatcher) {
        val breakfast = Category(1, "Breakfast", "Morning")
        val lunch = Category(2, "Lunch", "Afternoon")
        val pho = FoodWithCategory(Food(1, 1, "Pho Bo", 55000, "", "Beef noodle"), breakfast)
        val bun = FoodWithCategory(Food(2, 2, "Bun Cha", 45000, "", "Grilled pork"), lunch)

        val dao = FakeFoodDAO(listOf(pho, bun))
        val viewModel = FoodDetailsViewModel(FoodRepository(dao, testDispatcher))
        val collector = launch { viewModel.uiState.collect {} }

        assertEquals(FoodDetailsUiState.Loading, viewModel.uiState.value)

        viewModel.loadFood(1)
        advanceUntilIdle()
        assertEquals(FoodDetailsUiState.Success(pho), viewModel.uiState.value)

        viewModel.loadFood(2)
        advanceUntilIdle()
        assertEquals(FoodDetailsUiState.Success(bun), viewModel.uiState.value)

        viewModel.loadFood(999)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is FoodDetailsUiState.NotFound)

        collector.cancel()
    }
}
