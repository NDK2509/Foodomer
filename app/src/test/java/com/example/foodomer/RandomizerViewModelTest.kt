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
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.ui.components.randomizer.RandomizerStatus
import com.example.foodomer.ui.viewmodels.BudgetFilter
import com.example.foodomer.ui.viewmodels.RandomizerEvent
import com.example.foodomer.ui.viewmodels.RandomizerViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class RandomizerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO(initial: List<Food> = emptyList()) : FoodDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id && !it.deleted } }
        override suspend fun insert(entity: Food) {}
        override suspend fun insertAndReturnId(food: Food): Long = food.id.toLong()
        override suspend fun update(entity: Food) {}
        override suspend fun delete(entity: Food) {}
        override suspend fun softDelete(id: Int) {}
        override fun getByCategoryId(categoryId: Int): Flow<List<Food>> = MutableStateFlow(emptyList())
        override fun getAllWithCategory(): Flow<List<FoodWithCategory>> = MutableStateFlow(emptyList())
        override fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> = MutableStateFlow(null)
        override suspend fun deleteAll() {}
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

    private class FakeHistoryDAO(
        initial: List<History> = emptyList(),
        private val throwOnInsert: Boolean = false
    ) : HistoryDAO {
        val items = MutableStateFlow(initial)
        private var nextId = initial.size + 1
        override fun getAll(): Flow<List<History>> = items
        override fun getById(id: Int): Flow<History?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: History) {
            if (throwOnInsert) throw IllegalStateException("DB write failed")
            items.value = items.value + entity.copy(id = nextId++)
        }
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
    fun randomFood_withEmptyFoodList_emitsMessageAndDoesNotCrash() = runTest(testDispatcher) {
        val historyDao = FakeHistoryDAO()
        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(), testDispatcher),
            CategoryRepository(FakeCategoryDAO(), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(42),
            stepDelayMs = 0L,
            totalSpinSteps = 3
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.randomFood()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRandomizing)
        assertNull(viewModel.uiState.value.chosenFood)
        assertTrue(historyDao.items.value.isEmpty())
        assertTrue(viewModel.events.first() is RandomizerEvent.Message)
        collector.cancel()
    }

    @Test
    fun setMode_isIdempotent_andRandomFoodRecordsChosenHistory() = runTest(testDispatcher) {
        val cat1 = Category(1, "Breakfast", "Morning")
        val cat2 = Category(2, "Dinner", "Evening")
        val food1 = Food(1, 1, "Pho", 50000, "", "Beef")
        val food2 = Food(2, 2, "Pizza", 120000, "", "Cheese")

        val historyDao = FakeHistoryDAO()
        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(food1, food2)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat1, cat2)), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(10),
            stepDelayMs = 0L,
            totalSpinSteps = 4
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setMode(RandomizerStatus.CATEGORY)
        viewModel.setMode(RandomizerStatus.CATEGORY)
        advanceUntilIdle()
        assertEquals(RandomizerStatus.CATEGORY, viewModel.uiState.value.mode)

        viewModel.chooseCategory(2)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.selectedCategoryId)

        viewModel.randomFood()
        advanceUntilIdle()

        val chosen = viewModel.uiState.value.chosenFood
        assertNotNull(chosen)
        assertEquals(2, chosen?.id)
        assertEquals(1, historyDao.items.value.size)
        assertEquals(2, historyDao.items.value.first().foodId)

        viewModel.setMode(RandomizerStatus.FREE_STYLE)
        advanceUntilIdle()
        assertEquals(RandomizerStatus.FREE_STYLE, viewModel.uiState.value.mode)
        assertNull(viewModel.uiState.value.selectedCategoryId)

        collector.cancel()
    }

    @Test
    fun randomFood_inCategoryWithNoFoods_emitsMessageSafely() = runTest(testDispatcher) {
        val cat1 = Category(1, "Breakfast", "Morning")
        val cat2 = Category(2, "Empty", "No dishes")
        val food1 = Food(1, 1, "Pho", 50000, "", "Beef")
        val historyDao = FakeHistoryDAO()

        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(food1)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat1, cat2)), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(1),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setMode(RandomizerStatus.CATEGORY)
        viewModel.chooseCategory(2)
        advanceUntilIdle()

        viewModel.randomFood()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.chosenFood)
        assertTrue(historyDao.items.value.isEmpty())
        assertTrue(viewModel.events.first() is RandomizerEvent.Message)
        collector.cancel()
    }

    @Test
    fun randomFood_inCategoryModeWithNullCategoryId_doesNotFallBackToAllFoods() = runTest(testDispatcher) {
        val food1 = Food(1, 1, "Pho", 50000, "", "Beef")
        val historyDao = FakeHistoryDAO()

        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(food1)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(emptyList()), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(1),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setMode(RandomizerStatus.CATEGORY)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedCategoryId)

        viewModel.randomFood()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.chosenFood)
        assertTrue(historyDao.items.value.isEmpty())
        assertEquals(
            RandomizerEvent.Message("No foods available for this selection!"),
            viewModel.events.first()
        )
        collector.cancel()
    }

    @Test
    fun randomFood_whenHistoryInsertFails_emitsErrorMessageAndStopsSpinning() = runTest(testDispatcher) {
        val cat1 = Category(1, "Breakfast", "Morning")
        val food1 = Food(1, 1, "Pho", 50000, "", "Beef")
        val historyDao = FakeHistoryDAO(throwOnInsert = true)

        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(food1)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat1)), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(1),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.randomFood()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRandomizing)
        assertNull(viewModel.uiState.value.chosenFood)
        assertEquals(
            RandomizerEvent.Message("Could not record pick in history. Please try again."),
            viewModel.events.first()
        )
        collector.cancel()
    }

    @Test
    fun randomFood_filtersByMealTypeAndBudget() = runTest(testDispatcher) {
        val cat = Category(1, "Local", "Viet")
        val pho = Food(1, 1, "Pho", 55000, "", "Morning", mealTypes = setOf(MealType.BREAKFAST))
        val banhMi = Food(2, 1, "Banh Mi", 25000, "", "Cheap", mealTypes = setOf(MealType.BREAKFAST, MealType.SNACK))
        val steak = Food(3, 1, "Steak", 250000, "", "Dinner", mealTypes = setOf(MealType.DINNER))

        val historyDao = FakeHistoryDAO()
        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(pho, banhMi, steak)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat)), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(7),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleMealType(MealType.BREAKFAST)
        viewModel.setBudgetFilter(BudgetFilter.UNDER_35K)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.matchingFoodsCount)

        viewModel.randomFood()
        advanceUntilIdle()

        assertEquals(banhMi.id, viewModel.uiState.value.chosenFood?.id)
        collector.cancel()
    }

    @Test
    fun randomFood_avoidRecentExcludesLastThreeDistinctAndFallsBackWithNotice() = runTest(testDispatcher) {
        val cat = Category(1, "Local", "Viet")
        val food1 = Food(1, 1, "Pho", 40000, "", "1")
        val food2 = Food(2, 1, "Bun", 40000, "", "2")
        val food3 = Food(3, 1, "Com", 40000, "", "3")
        val food4 = Food(4, 1, "Mi", 40000, "", "4")

        val historyDao = FakeHistoryDAO(
            initial = listOf(
                History(1, foodId = 1, createdAt = 100L),
                History(2, foodId = 2, createdAt = 200L),
                History(3, foodId = 3, createdAt = 300L),
                History(4, foodId = 3, createdAt = 400L) // duplicate food 3 still keeps 1,2,3 as 3 distinct recent
            )
        )

        val viewModel = RandomizerViewModel(
            FoodRepository(FakeFoodDAO(listOf(food1, food2, food3, food4)), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat)), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(1),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setAvoidRecent(true)
        advanceUntilIdle()

        // Only food4 is not in the 3 most recent distinct foods (3, 2, 1)
        viewModel.randomFood()
        advanceUntilIdle()
        assertEquals(4, viewModel.uiState.value.chosenFood?.id)

        // Now set budget to exclude food4 or keep only foods 1..3 via mealType -> fallback triggers notice!
        val foodDao2 = FakeFoodDAO(listOf(food1, food2))
        val historyDao2 = FakeHistoryDAO(
            initial = listOf(
                History(1, foodId = 1, createdAt = 100L),
                History(2, foodId = 2, createdAt = 200L)
            )
        )
        val fallbackVm = RandomizerViewModel(
            FoodRepository(foodDao2, testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(cat)), testDispatcher),
            HistoryRepository(historyDao2, testDispatcher),
            random = Random(1),
            stepDelayMs = 0L,
            totalSpinSteps = 2
        )
        val collector2 = launch { fallbackVm.uiState.collect {} }
        advanceUntilIdle()

        fallbackVm.setAvoidRecent(true)
        advanceUntilIdle()
        fallbackVm.randomFood()
        advanceUntilIdle()

        assertNotNull(fallbackVm.uiState.value.chosenFood)
        assertEquals(
            RandomizerEvent.Message("All matching dishes were picked recently — spinning from all matches."),
            fallbackVm.events.first()
        )
        collector.cancel()
        collector2.cancel()
    }
}
