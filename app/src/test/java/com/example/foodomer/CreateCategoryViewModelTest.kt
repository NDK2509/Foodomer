package com.example.foodomer

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.ui.viewmodels.CreateCategoryEvent
import com.example.foodomer.ui.viewmodels.CreateCategoryViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateCategoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeCategoryDAO : CategoryDAO {
        val items = MutableStateFlow<List<Category>>(emptyList())
        private var nextId = 1

        override fun getAll(): Flow<List<Category>> = items.map { list -> list.filter { !it.deleted } }

        override fun getById(id: Int): Flow<Category?> = items.map { list -> list.find { it.id == id } }

        override suspend fun insert(entity: Category) {
            val withId = if (entity.id == 0) entity.copy(id = nextId++) else entity
            items.value = items.value + withId
        }

        override suspend fun update(entity: Category) {
            items.value = items.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun delete(entity: Category) {
            items.value = items.value.filterNot { it.id == entity.id }
        }

        override suspend fun softDelete(id: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(deleted = true) else it }
        }

        override suspend fun existsFoodsInCategory(categoryId: Int): Boolean = false

        override suspend fun findByNameIgnoreCase(name: String): Category? =
            items.value.firstOrNull { !it.deleted && it.name.trim().equals(name.trim(), ignoreCase = true) }

        override suspend fun insertAndReturnId(category: Category): Long {
            val id = if (category.id == 0) nextId++ else category.id
            items.value = items.value + category.copy(id = id)
            return id.toLong()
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
    fun save_withBlankFields_setsValidationErrorsAndEmitsError() = runTest(testDispatcher) {
        val dao = FakeCategoryDAO()
        val viewModel = CreateCategoryViewModel(CategoryRepository(dao, testDispatcher))

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.nameError)
        assertNotNull(state.descriptionError)
        assertTrue(dao.items.value.isEmpty())

        val event = viewModel.events.first()
        assertTrue(event is CreateCategoryEvent.Error)
    }

    @Test
    fun save_withValidInput_capitalizesNameInsertsCategoryAndEmitsSaved() = runTest(testDispatcher) {
        val dao = FakeCategoryDAO()
        val viewModel = CreateCategoryViewModel(CategoryRepository(dao, testDispatcher))

        viewModel.setName("  morning   breakfast ")
        viewModel.setDescription("  Quick meals before work  ")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(1, dao.items.value.size)
        val saved = dao.items.value.first()
        assertEquals("Morning Breakfast", saved.name)
        assertEquals("Quick meals before work", saved.description)

        val event = viewModel.events.first()
        assertEquals(CreateCategoryEvent.Saved("Morning Breakfast"), event)
        assertNull(viewModel.uiState.value.nameError)
        assertNull(viewModel.uiState.value.descriptionError)
    }
}
