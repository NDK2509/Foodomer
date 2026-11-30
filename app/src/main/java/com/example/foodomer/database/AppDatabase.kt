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
    version = 3,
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

        @Volatile
        private var Instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            val appContext = context.applicationContext
            return Instance ?: synchronized(this) {
                Room.databaseBuilder(appContext, AppDatabase::class.java, "FoodomerDB")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(SampleDataSeeder.callback(appContext))
                    .build()
                    .also { Instance = it }
            }
        }
    }
}
