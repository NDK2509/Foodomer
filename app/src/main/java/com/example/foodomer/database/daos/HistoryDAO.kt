package com.example.foodomer.database.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.example.foodomer.database.entities.FoodPickCount
import com.example.foodomer.database.entities.History
import com.example.foodomer.database.entities.HistoryWithFood
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDAO : BaseDAO<History, Int> {
    @Query("SELECT * FROM history ORDER BY created_at DESC")
    override fun getAll(): Flow<List<History>>

    @Query("SELECT * FROM history WHERE id = :id")
    override fun getById(id: Int): Flow<History?>

    @Transaction
    @Query("SELECT * FROM history ORDER BY created_at DESC")
    fun getAllWithFood(): Flow<List<HistoryWithFood>>

    @Transaction
    @Query("SELECT * FROM history WHERE id = :id")
    fun getWithFoodById(id: Int): Flow<HistoryWithFood?>

    @Query("SELECT food_id, COUNT(*) AS pick_count FROM history GROUP BY food_id")
    fun getFoodPickCounts(): Flow<List<FoodPickCount>>

    @Query("DELETE FROM history")
    suspend fun deleteAll()
}
