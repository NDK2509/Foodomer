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
import com.example.foodomer.ui.viewmodels.TournamentPhase
import com.example.foodomer.ui.viewmodels.TournamentViewModel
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
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class TournamentViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO(initial: List<Food> = emptyList()) : FoodDAO {
        val items = MutableStateFlow(initial)
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id } }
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
        override suspend fun insertAndReturnId(category: Category): Long = category.id.toLong()
        override suspend fun update(entity: Category) {}
        override suspend fun delete(entity: Category) {}
        override suspend fun softDelete(id: Int) {}
        override suspend fun deleteAllCustom() {}
        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean = false
        override suspend fun findByNameIgnoreCase(name: String): Category? = null
    }

    private class FakeHistoryDAO : HistoryDAO {
        val items = MutableStateFlow<List<History>>(emptyList())
        private var nextId = 1
        override fun getAll(): Flow<List<History>> = items
        override fun getById(id: Int): Flow<History?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: History) {
            items.value = items.value + entity.copy(id = nextId++)
        }
        override suspend fun update(entity: History) {}
        override suspend fun delete(entity: History) {}
        override fun getAllWithFood(): Flow<List<HistoryWithFood>> = MutableStateFlow(emptyList())
        override fun getWithFoodById(id: Int): Flow<HistoryWithFood?> = MutableStateFlow(null)
        override fun getFoodPickCounts(): Flow<List<FoodPickCount>> = MutableStateFlow(emptyList())
        override suspend fun deleteAll() { items.value = emptyList() }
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
    fun tournament_withFewerThanTwoFoods_showsInsufficientFoodsGuard() = runTest(testDispatcher) {
        val viewModel = TournamentViewModel(
            FoodRepository(FakeFoodDAO(listOf(Food(1, 1, "Pho", 50000, "", ""))), testDispatcher),
            CategoryRepository(FakeCategoryDAO(), testDispatcher),
            HistoryRepository(FakeHistoryDAO(), testDispatcher),
            random = Random(1),
            stepAdvanceDelayMs = 0L
        )
        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.phase is TournamentPhase.InsufficientFoods)
        collector.cancel()
    }

    @Test
    fun tournament_4DishBracket_advancesRoundsCrowningChampionAndSavesIdempotently() = runTest(testDispatcher) {
        val foods = listOf(
            Food(1, 1, "Pho", 50000, "", ""),
            Food(2, 1, "Bun Cha", 45000, "", ""),
            Food(3, 1, "Banh Mi", 25000, "", ""),
            Food(4, 1, "Com Tam", 55000, "", "")
        )
        val historyDao = FakeHistoryDAO()
        val viewModel = TournamentViewModel(
            FoodRepository(FakeFoodDAO(foods), testDispatcher),
            CategoryRepository(FakeCategoryDAO(listOf(Category(1, "Local", ""))), testDispatcher),
            HistoryRepository(historyDao, testDispatcher),
            random = Random(3),
            stepAdvanceDelayMs = 0L
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val setup = viewModel.uiState.value.phase as TournamentPhase.Setup
        assertEquals(4, setup.bracketSize)
        assertEquals(4, setup.contenders.size)

        viewModel.startTournament()
        advanceUntilIdle()

        // Semifinal 1
        val sf1 = viewModel.uiState.value.phase as TournamentPhase.InProgress
        assertEquals("Semifinals", sf1.roundLabel)
        assertEquals(0, sf1.matchIndex)
        val sf1Winner = sf1.leftFood
        viewModel.pickWinner(sf1Winner)
        advanceUntilIdle()

        // Semifinal 2
        val sf2 = viewModel.uiState.value.phase as TournamentPhase.InProgress
        assertEquals("Semifinals", sf2.roundLabel)
        assertEquals(1, sf2.matchIndex)
        val sf2Winner = sf2.rightFood
        viewModel.pickWinner(sf2Winner)
        advanceUntilIdle()

        // Final
        val finalMatch = viewModel.uiState.value.phase as TournamentPhase.InProgress
        assertEquals("Final", finalMatch.roundLabel)
        assertEquals(sf1Winner.id, finalMatch.leftFood.id)
        assertEquals(sf2Winner.id, finalMatch.rightFood.id)
        viewModel.pickWinner(finalMatch.leftFood)
        advanceUntilIdle()

        // Champion
        val champ = viewModel.uiState.value.phase as TournamentPhase.Champion
        assertEquals(sf1Winner.id, champ.champion.id)

        // Idempotent save to history
        viewModel.saveChampionToHistory()
        viewModel.saveChampionToHistory()
        advanceUntilIdle()

        assertEquals(1, historyDao.items.value.size)
        assertEquals(sf1Winner.id, historyDao.items.value.first().foodId)
        assertTrue((viewModel.uiState.value.phase as TournamentPhase.Champion).isSavedToHistory)

        // Play again returns to Setup
        viewModel.playAgain()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.phase is TournamentPhase.Setup)

        collector.cancel()
    }
}
