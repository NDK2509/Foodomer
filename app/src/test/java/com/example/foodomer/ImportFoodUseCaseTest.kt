package com.example.foodomer

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.share.FoodSharePayload
import com.example.foodomer.share.ImportFoodUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportFoodUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFoodDAO : FoodDAO {
        val items = MutableStateFlow<List<Food>>(emptyList())
        private var nextId = 10
        override fun getAll(): Flow<List<Food>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Food?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: Food) {
            insertAndReturnId(entity)
        }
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

    private class FakeCategoryDAO(initial: List<Category> = emptyList()) : CategoryDAO {
        val items = MutableStateFlow(initial)
        private var nextId = 100
        override fun getAll(): Flow<List<Category>> = items.map { list -> list.filter { !it.deleted } }
        override fun getById(id: Int): Flow<Category?> = items.map { list -> list.find { it.id == id } }
        override suspend fun insert(entity: Category) {
            insertAndReturnId(entity)
        }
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
        override suspend fun findByNameIgnoreCase(name: String): Category? {
            return items.value.firstOrNull {
                !it.deleted && it.name.trim().equals(name.trim(), ignoreCase = true)
            }
        }
    }

    @Test
    fun invoke_matchesExistingCategoryCaseInsensitivelyAndPreservesDishCasing() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(
            listOf(
                Category(id = 7, name = "Vietnamese", description = "Local"),
                Category(id = 8, name = "DeletedCat", description = "Old", deleted = true)
            )
        )
        var txCalls = 0
        val useCase = ImportFoodUseCase(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher),
            runInTransaction = { block ->
                txCalls++
                block()
            }
        )

        val result = useCase(
            FoodSharePayload(
                name = "  BBQ Ribs  ",
                categoryName = "  vietnamese ",
                price = 55000,
                description = "Spicy beef noodle",
                restaurantName = "O Xuan",
                address = "District 1",
                latitude = 10.77,
                longitude = 106.69,
                mealTypes = setOf(MealType.LUNCH)
            )
        )

        assertEquals(1, txCalls)
        assertFalse(result.createdNewCategory)
        assertEquals("Vietnamese", result.categoryName)
        assertEquals("BBQ Ribs", result.foodName)
        assertEquals(2, categoryDao.items.value.size)

        val inserted = foodDao.items.value.single()
        assertEquals(7, inserted.categoryId)
        assertEquals("BBQ Ribs", inserted.name)
        assertEquals(55000, inserted.price)
        assertEquals("O Xuan", inserted.restaurantName)
        assertEquals(setOf(MealType.LUNCH), inserted.mealTypes)
    }

    @Test
    fun invoke_createsNewCategoryWhenNoActiveMatchExistsAndPreservesCategoryCasing() = runTest(testDispatcher) {
        val foodDao = FakeFoodDAO()
        val categoryDao = FakeCategoryDAO(
            listOf(Category(id = 8, name = "KFC", description = "Deleted", deleted = true))
        )
        val useCase = ImportFoodUseCase(
            FoodRepository(foodDao, testDispatcher),
            CategoryRepository(categoryDao, testDispatcher)
        )

        val result = useCase(
            FoodSharePayload(
                name = "Zinger Box",
                categoryName = "  KFC  ",
                price = 90000
            )
        )

        assertTrue(result.createdNewCategory)
        assertEquals("KFC", result.categoryName)
        assertEquals(2, categoryDao.items.value.size)
        val newCategory = categoryDao.items.value.last()
        assertEquals("KFC", newCategory.name)
        assertEquals(newCategory.id, foodDao.items.value.single().categoryId)
    }
}
