package com.example.foodomer.database.repositories

import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class FoodRepository(
    private val foodDAO: FoodDAO,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun getAll(): Flow<List<Food>> = foodDAO.getAll()

    fun getAllWithCategory(): Flow<List<FoodWithCategory>> = foodDAO.getAllWithCategory()

    fun getById(id: Int): Flow<Food?> = foodDAO.getById(id)

    fun getWithCategoryById(id: Int): Flow<FoodWithCategory?> = foodDAO.getWithCategoryById(id)

    fun getByCategoryId(categoryId: Int): Flow<List<Food>> = foodDAO.getByCategoryId(categoryId)

    suspend fun insert(food: Food) = withContext(ioDispatcher) {
        foodDAO.insert(food)
    }

    suspend fun insertAndReturnId(food: Food): Long = withContext(ioDispatcher) {
        foodDAO.insertAndReturnId(food)
    }

    suspend fun update(food: Food) = withContext(ioDispatcher) {
        foodDAO.update(food)
    }

    suspend fun delete(food: Food) = withContext(ioDispatcher) {
        foodDAO.delete(food)
    }

    /**
     * Soft-deletes the food so past history entries referencing this food remain intact.
     */
    suspend fun deleteById(id: Int) = withContext(ioDispatcher) {
        val food = foodDAO.getById(id).firstOrNull() ?: return@withContext
        foodDAO.softDelete(food.id)
    }

    suspend fun deleteAll() = withContext(ioDispatcher) {
        foodDAO.deleteAll()
    }
}
