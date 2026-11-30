package com.example.foodomer.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.foodomer.database.entities.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDAO : BaseDAO<Category, Int>, SoftDelete<Int> {
    @Query("SELECT * FROM categories WHERE is_deleted = 0 ORDER BY is_default DESC, created_at ASC")
    override fun getAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    override fun getById(id: Int): Flow<Category?>

    @Query("UPDATE categories SET is_deleted = 1 WHERE id = :id AND is_default = 0")
    override suspend fun softDelete(id: Int)

    @Query("DELETE FROM categories WHERE is_default = 0")
    suspend fun deleteAllCustom()

    @Query("SELECT EXISTS (SELECT 1 FROM foods WHERE category_id = :categoryId AND is_deleted = 0)")
    suspend fun existsFoodsInCategory(categoryId: Int): Boolean

    @Query("SELECT * FROM categories WHERE is_deleted = 0 AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): Category?

    @Insert
    suspend fun insertAndReturnId(category: Category): Long
}
