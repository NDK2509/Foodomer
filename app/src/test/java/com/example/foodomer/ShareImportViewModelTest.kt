package com.example.foodomer

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.share.FoodSharePayloadCodec
import com.example.foodomer.share.ImportFoodUseCase
import com.example.foodomer.ui.viewmodels.ShareImportEvent
import com.example.foodomer.ui.viewmodels.ShareImportViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

@OptIn(ExperimentalCoroutinesApi::class)
class ShareImportViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO : FoodDAO {
        val items = MutableStateFlow<List<Food>>(emptyList())
        private var nextId = 1
        override fun getAll(): Flow<List<Food>> = items.map { it.filter { f -> !f.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { it.find { f -> f.id == id } }
        override suspend fun insert(entity: Food) { insertAndReturnId(entity) }
        override suspend fun insertAndReturnId(food: Food): Long {
            val id = if (food.id == 0) nextId++ else food.id
            items.value = items.value + food.copy(id = id)
            return id.toLong()
        }
        override suspend fun update(entity: Food) {}
        override suspend fun delete(entity: Food) {}
        override suspend fun softDelete(id: Int) {}
        override fun getByCategoryId(categoryId: Int): Flow<List<Food>> = MutableStateFlow(emptyList())
        override fun getAllWithCategory(): Flow<List<FoodWithCategory>> = MutableStateFlow(emptyList())
        override fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> = MutableStateFlow(null)
        override suspend fun deleteAll() { items.value = emptyList() }
    }

    private class FakeCategoryDAO : CategoryDAO {
        val items = MutableStateFlow<List<Category>>(emptyList())
        private var nextId = 1
        override fun getAll(): Flow<List<Category>> = items.map { it.filter { c -> !c.deleted } }
        override fun getById(id: Int): Flow<Category?> = items.map { it.find { c -> c.id == id } }
        override suspend fun insert(entity: Category) { insertAndReturnId(entity) }
        override suspend fun insertAndReturnId(category: Category): Long {
            val id = if (category.id == 0) nextId++ else category.id
            items.value = items.value + category.copy(id = id)
            return id.toLong()
        }
        override suspend fun update(entity: Category) {}
        override suspend fun delete(entity: Category) {}
        override suspend fun softDelete(id: Int) {}
        override suspend fun deleteAllCustom() {}
        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean = false
        override suspend fun findByNameIgnoreCase(name: String): Category? =
            items.value.firstOrNull { !it.deleted && it.name.trim().equals(name.trim(), ignoreCase = true) }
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
    fun onUriDetected_andConfirmImport_importsDishAndEmitsImportedEvent() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO()
        val viewModel = ShareImportViewModel(
            ImportFoodUseCase(
                FoodRepository(foodDao, testDispatcher),
                CategoryRepository(categoryDao, testDispatcher)
            )
        )

        val uri = FoodSharePayloadCodec.encode(
            Food(1, 1, "Banh Xeo", 60000, "", "Crispy crepe"),
            "Street Food"
        )

        viewModel.onUriDetected(uri)
        assertNotNull(viewModel.uiState.value.pendingPayload)

        viewModel.confirmImport()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingPayload)
        assertFalse(viewModel.uiState.value.isImporting)
        assertEquals(1, foodDao.items.value.size)

        val event = viewModel.events.first()
        assertTrue(event is ShareImportEvent.Imported)
        val imported = (event as ShareImportEvent.Imported).result
        assertEquals("Banh Xeo", imported.foodName)
        assertEquals("Street Food", imported.categoryName)
        assertTrue(imported.createdNewCategory)
    }

    @Test
    fun onUriDetected_withInvalidUri_emitsErrorAndKeepsDialogClosed() = runTest(testDispatcher) {
        val viewModel = ShareImportViewModel(
            ImportFoodUseCase(
                FoodRepository(FakeFoodDAO(), testDispatcher),
                CategoryRepository(FakeCategoryDAO(), testDispatcher)
            )
        )

        viewModel.onUriDetected("https://invalid.example.com")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingPayload)
        assertTrue(viewModel.events.first() is ShareImportEvent.Error)
    }
}
