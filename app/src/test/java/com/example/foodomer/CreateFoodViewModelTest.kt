package com.example.foodomer

import android.net.Uri
import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.ui.viewmodels.CreateFoodEvent
import com.example.foodomer.ui.viewmodels.CreateFoodViewModel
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
class CreateFoodViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO : FoodDAO {
        val items = MutableStateFlow<List<Food>>(emptyList())
        private var nextId = 1

        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }

        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id } }

        override suspend fun insert(entity: Food) {
            val withId = if (entity.id == 0) entity.copy(id = nextId++) else entity
            items.value = items.value + withId
        }

        override suspend fun insertAndReturnId(food: Food): Long {
            val id = if (food.id == 0) nextId++ else food.id
            items.value = items.value + food.copy(id = id)
            return id.toLong()
        }

        override suspend fun update(entity: Food) {
            items.value = items.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun delete(entity: Food) {
            items.value = items.value.filterNot { it.id == entity.id }
        }

        override suspend fun softDelete(id: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(deleted = true) else it }
        }

        override fun getByCategoryId(categoryId: Int): Flow<List<Food>> =
            getAll().map { list -> list.filter { it.categoryId == categoryId } }

        override fun getAllWithCategory(): Flow<List<FoodWithCategory>> = MutableStateFlow(emptyList())

        override fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> = MutableStateFlow(null)

        override suspend fun deleteAll() { items.value = emptyList() }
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
    fun saveFood_withoutCategoryId_setsCategoryErrorWithoutCrash() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO()
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.setName("Pho Bo")
        viewModel.setPrice("50000")
        viewModel.setDescription("Hot beef noodle soup")
        viewModel.saveFood { "file:///img.jpg" }
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.categoryError)
        assertNull(viewModel.uiState.value.imageError)
        assertTrue(foodDao.items.value.isEmpty())
        assertTrue(viewModel.events.first() is CreateFoodEvent.Error)
    }

    @Test
    fun saveFood_withOverflowPrice_setsPriceError() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Lunch", "Midday")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.setName("Pho Bo")
        viewModel.setPrice("999999999999")
        viewModel.setCategoryId(1)
        viewModel.setDescription("Hot beef noodle soup")
        viewModel.saveFood { "file:///img.jpg" }
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.priceError)
        assertTrue(foodDao.items.value.isEmpty())
    }

    @Test
    fun loadFood_andSaveFood_updatesExistingRecordInEditMode() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        foodDao.insert(
            Food(
                id = 5,
                categoryId = 1,
                name = "Pho Bo",
                price = 50000,
                img = "file:///existing.jpg",
                description = "Old note",
                restaurantName = "Pho 24",
                address = "District 1",
                latitude = 10.77,
                longitude = 106.70,
                mealTypes = setOf(MealType.BREAKFAST)
            )
        )
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Breakfast", "Morning")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.loadFood(5)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEditMode)
        assertEquals("Pho Bo", viewModel.uiState.value.name)
        assertEquals("Pho 24", viewModel.uiState.value.restaurantName)
        assertEquals("District 1", viewModel.uiState.value.address)
        assertEquals(setOf(MealType.BREAKFAST), viewModel.uiState.value.mealTypes)

        viewModel.setName("  pho dac biet ")
        viewModel.setPrice("65000")
        viewModel.setDescription("Updated restaurant note")
        viewModel.setRestaurantName("Pho Hoa")
        viewModel.setAddress("260C Pasteur")
        viewModel.toggleMealType(MealType.LUNCH)
        viewModel.clearCoordinates()
        viewModel.saveFood { _: Uri -> null }
        advanceUntilIdle()

        val updated = foodDao.items.value.first()
        assertEquals(5, updated.id)
        assertEquals("Pho Dac Biet", updated.name)
        assertEquals(65000, updated.price)
        assertEquals("file:///existing.jpg", updated.img)
        assertEquals("Updated restaurant note", updated.description)
        assertEquals("Pho Hoa", updated.restaurantName)
        assertEquals("260C Pasteur", updated.address)
        assertNull(updated.latitude)
        assertNull(updated.longitude)
        assertEquals(setOf(MealType.BREAKFAST, MealType.LUNCH), updated.mealTypes)
        assertEquals(CreateFoodEvent.Saved("Pho Dac Biet", isEdit = true), viewModel.events.first())
    }

    @Test
    fun saveFood_withLocationAndMealTypes_persistsMetadataOnCreate() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Dinner", "Evening")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.setName("Bun Cha")
        viewModel.setPrice("45000")
        viewModel.setCategoryId(1)
        viewModel.setDescription("Charcoal grilled pork")
        viewModel.setRestaurantName("  Huong Lien  ")
        viewModel.setAddress("  24 Le Van Huu  ")
        viewModel.setCoordinates(21.018, 105.853)
        viewModel.toggleMealType(MealType.LUNCH)
        viewModel.toggleMealType(MealType.DINNER)
        viewModel.toggleMealType(MealType.LUNCH) // toggle off
        viewModel.setExistingImgUri("file:///bun.jpg")
        viewModel.saveFood { _: Uri -> null }
        advanceUntilIdle()

        val saved = foodDao.items.value.first()
        assertEquals("Huong Lien", saved.restaurantName)
        assertEquals("24 Le Van Huu", saved.address)
        assertEquals(21.018, saved.latitude)
        assertEquals(105.853, saved.longitude)
        assertTrue(saved.hasCoordinates)
        assertEquals(setOf(MealType.DINNER), saved.mealTypes)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun saveFood_withEmptyDescription_succeedsBecauseNotesAreOptional() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Lunch", "Midday")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.setName("Banh Mi")
        viewModel.setPrice("25000")
        viewModel.setCategoryId(1)
        viewModel.setDescription("   ")
        viewModel.setExistingImgUri("file:///banhmi.jpg")
        viewModel.saveFood { _: Uri -> null }
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.descriptionError)
        assertEquals(1, foodDao.items.value.size)
        assertEquals("", foodDao.items.value.first().description)
        assertEquals(CreateFoodEvent.Saved("Banh Mi", isEdit = false), viewModel.events.first())
    }

    @Test
    fun saveFood_withoutImage_succeedsWithDefaultEmptyImage() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Lunch", "Midday")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.setName("Bun Bo Hue")
        viewModel.setPrice("60000")
        viewModel.setCategoryId(1)
        viewModel.saveFood { _: Uri -> null }
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.imageError)
        assertEquals(1, foodDao.items.value.size)
        assertEquals("", foodDao.items.value.first().img)
        assertEquals(CreateFoodEvent.Saved("Bun Bo Hue", isEdit = false), viewModel.events.first())
    }

    @Test
    fun clearImage_inEditMode_removesExistingPhotoAndSavesBlankImg() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        foodDao.insert(
            Food(
                id = 9,
                categoryId = 1,
                name = "Com Tam",
                price = 50000,
                img = "file:///old.jpg",
                description = ""
            )
        )
        val categoryDao = FakeCategoryDAO(listOf(Category(1, "Rice", "Rice bowls")))
        val viewModel = CreateFoodViewModel(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        viewModel.loadFood(9)
        advanceUntilIdle()
        assertEquals("file:///old.jpg", viewModel.uiState.value.existingImgUri)

        viewModel.clearImage()
        viewModel.saveFood { _: Uri -> null }
        advanceUntilIdle()

        val updated = foodDao.items.value.first()
        assertEquals("", updated.img)
        assertEquals(CreateFoodEvent.Saved("Com Tam", isEdit = true), viewModel.events.first())
    }
}
