package com.example.foodomer.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.FoodWithCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDAO : BaseDAO<Food, Int>, SoftDelete<Int> {
    @Query("SELECT * FROM foods WHERE is_deleted = 0")
    override fun getAll(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE id = :id AND is_deleted = 0")
    override fun getById(id: Int): Flow<Food?>

    @Query("UPDATE foods SET is_deleted = 1 WHERE id = :id")
    override suspend fun softDelete(id: Int)

    @Query("SELECT * FROM foods WHERE is_deleted = 0 AND category_id = :categoryId")
    fun getByCategoryId(categoryId: Int): Flow<List<Food>>

    @Transaction
    @Query("SELECT * FROM foods WHERE is_deleted = 0")
    fun getAllWithCategory(): Flow<List<FoodWithCategory>>

    @Transaction
    @Query("SELECT * FROM foods WHERE is_deleted = 0 AND id = :id")
    fun getWithCategoryById(id: Int): Flow<FoodWithCategory?>

    @Insert
    suspend fun insertAndReturnId(food: Food): Long

    @Query("DELETE FROM foods")
    suspend fun deleteAll()
}
