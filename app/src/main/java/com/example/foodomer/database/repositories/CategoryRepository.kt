package com.example.foodomer.database.repositories

import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.entities.Category
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class CategoryRepository(
    private val categoryDAO: CategoryDAO,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun getAll(): Flow<List<Category>> = categoryDAO.getAll()

    fun getById(id: Int): Flow<Category?> = categoryDAO.getById(id)

    suspend fun insert(category: Category) = withContext(ioDispatcher) {
        categoryDAO.insert(category)
    }

    suspend fun updateItem(category: Category) = withContext(ioDispatcher) {
        categoryDAO.update(category)
    }

    suspend fun delete(category: Category) = withContext(ioDispatcher) {
        categoryDAO.delete(category)
    }

    suspend fun existsFoodsInCategory(categoryId: Int): Boolean = withContext(ioDispatcher) {
        categoryDAO.existsFoodsInCategory(categoryId)
    }

    suspend fun findByNameIgnoreCase(name: String): Category? = withContext(ioDispatcher) {
        categoryDAO.findByNameIgnoreCase(name)
    }

    suspend fun insertAndReturnId(category: Category): Long = withContext(ioDispatcher) {
        categoryDAO.insertAndReturnId(category)
    }

    /**
     * Soft-deletes the category so past history records for foods in this category remain intact.
     */
    suspend fun deleteById(id: Int) = withContext(ioDispatcher) {
        val category = categoryDAO.getById(id).firstOrNull() ?: return@withContext
        if (category.isDefault) return@withContext
        categoryDAO.softDelete(category.id)
    }

    suspend fun deleteAllCustom() = withContext(ioDispatcher) {
        categoryDAO.deleteAllCustom()
    }
}
