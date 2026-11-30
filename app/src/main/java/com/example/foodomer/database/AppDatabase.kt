package com.example.foodomer.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.foodomer.database.converters.FoodTypeConverters
import com.example.foodomer.database.daos.CategoryDAO
import com.example.foodomer.database.daos.FoodDAO
import com.example.foodomer.database.daos.HistoryDAO
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.History

@Database(
    entities = [Category::class, Food::class, History::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(FoodTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDAO(): FoodDAO
    abstract fun categoryDAO(): CategoryDAO
    abstract fun historyDAO(): HistoryDAO

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_history_food_id ON history(food_id)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE foods ADD COLUMN restaurant_name TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE foods ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE foods ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE foods ADD COLUMN longitude REAL")
                db.execSQL("ALTER TABLE foods ADD COLUMN meal_types TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN icon TEXT NOT NULL DEFAULT 'utensils'")
                db.execSQL("ALTER TABLE categories ADD COLUMN is_default INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE categories SET is_default = 1, icon = 'noodles' WHERE LOWER(TRIM(name)) = 'noodles'")
                db.execSQL("UPDATE categories SET is_default = 1, icon = 'rice' WHERE LOWER(TRIM(name)) = 'rice'")
                db.execSQL("UPDATE categories SET is_default = 1, icon = 'street_food' WHERE LOWER(TRIM(name)) = 'street food'")
                db.execSQL("UPDATE categories SET is_default = 1, icon = 'dessert' WHERE LOWER(TRIM(name)) = 'drinks & desserts'")
            }
        }

        @Volatile
        private var Instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            val appContext = context.applicationContext
            return Instance ?: synchronized(this) {
                Room.databaseBuilder(appContext, AppDatabase::class.java, "FoodomerDB")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(SampleDataSeeder.callback(appContext))
                    .build()
                    .also { Instance = it }
            }
        }
    }
}
