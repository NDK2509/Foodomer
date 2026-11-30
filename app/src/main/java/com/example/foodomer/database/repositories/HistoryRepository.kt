package com.example.foodomer.database.repositories

import com.example.foodomer.database.daos.HistoryDAO
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.entities.HistoryWithFood
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HistoryRepository(
    private val historyDAO: HistoryDAO,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun getAll(): Flow<List<History>> = historyDAO.getAll()

    fun getAllWithFood(): Flow<List<HistoryWithFood>> = historyDAO.getAllWithFood()

    fun getFoodPickCounts(): Flow<Map<Int, Int>> =
        historyDAO.getFoodPickCounts().map { counts ->
            counts.associate { it.foodId to it.count }
        }

    fun getById(id: Int): Flow<History?> = historyDAO.getById(id)

    fun getWithFoodById(id: Int): Flow<HistoryWithFood?> = historyDAO.getWithFoodById(id)

    suspend fun insert(history: History) = withContext(ioDispatcher) {
        historyDAO.insert(history)
    }

    suspend fun update(history: History) = withContext(ioDispatcher) {
        historyDAO.update(history)
    }

    suspend fun delete(history: History) = withContext(ioDispatcher) {
        historyDAO.delete(history)
    }

    suspend fun deleteById(id: Int) = withContext(ioDispatcher) {
        val history = historyDAO.getById(id).firstOrNull() ?: return@withContext
        historyDAO.delete(history)
    }

    suspend fun deleteAll() = withContext(ioDispatcher) {
        historyDAO.deleteAll()
    }
}
