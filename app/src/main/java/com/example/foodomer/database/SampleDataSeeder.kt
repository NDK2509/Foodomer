package com.example.foodomer.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.foodomer.R
import com.example.foodomer.database.converters.FoodTypeConverters
import com.example.foodomer.database.entities.MealType

object SampleDataSeeder {

    private const val PREFS_NAME = "foodomer_seed_prefs"
    private const val KEY_SEEDED_V1 = "sample_data_seeded_v1"

    fun callback(context: Context): RoomDatabase.Callback {
        val appContext = context.applicationContext
        return object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                seedIfEmpty(appContext, db)
            }
        }
    }

    internal fun seedIfEmpty(context: Context, db: SupportSQLiteDatabase) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED_V1, false)) return

        val hasData = countRows(db, "categories") > 0 || countRows(db, "foods") > 0
        if (hasData) {
            prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
            return
        }

        val now = System.currentTimeMillis()
        val converters = FoodTypeConverters()
        val pkg = context.packageName

        db.beginTransaction()
        try {
            val noodlesId = insertCategory(
                db = db,
                name = "Noodles",
                description = "Hot broths, pho, ramen, and stir-fried noodles",
                createdAt = now - 5_000L
            )
            val riceId = insertCategory(
                db = db,
                name = "Rice",
                description = "Broken rice, rice bowls, and comfort plates",
                createdAt = now - 4_000L
            )
            val streetFoodId = insertCategory(
                db = db,
                name = "Street Food",
                description = "Quick local bites, dumplings, and snacks",
                createdAt = now - 3_000L
            )
            val dessertsId = insertCategory(
                db = db,
                name = "Drinks & Desserts",
                description = "Fresh fruit bowls, coffee, and sweet treats",
                createdAt = now - 2_000L
            )

            val phoId = insertFood(
                db = db,
                categoryId = noodlesId,
                name = "Pho Bo Dac Biet",
                price = 65_000,
                img = drawableUri(pkg, R.drawable.noodle_1),
                description = "Rich 12-hour beef broth with brisket and rare beef",
                restaurantName = "Pho Hoa Pasteur",
                address = "260C Pasteur, District 3",
                latitude = 10.7852,
                longitude = 106.6889,
                mealTypes = converters.fromMealTypes(setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)),
                createdAt = now - 4_000L
            )
            val comTamId = insertFood(
                db = db,
                categoryId = riceId,
                name = "Com Tam Suon Bi Cha",
                price = 55_000,
                img = drawableUri(pkg, R.drawable.ribs_dish),
                description = "Charcoal-grilled pork chop with steamed egg meatloaf",
                restaurantName = "Com Tam Ba Ghien",
                address = "84 Dang Van Ngu, Phu Nhuan",
                latitude = 10.7931,
                longitude = 106.6716,
                mealTypes = converters.fromMealTypes(setOf(MealType.LUNCH, MealType.DINNER)),
                createdAt = now - 3_500L
            )
            insertFood(
                db = db,
                categoryId = noodlesId,
                name = "Mi Tom Hai San",
                price = 48_000,
                img = drawableUri(pkg, R.drawable.instant_noodle_with_shrimp),
                description = "Spicy shrimp noodle soup with fresh lime and chili",
                restaurantName = "Quan Mi Cay Seoul",
                address = "142 Nguyen Gia Tri, Binh Thanh",
                latitude = 10.8027,
                longitude = 106.7145,
                mealTypes = converters.fromMealTypes(setOf(MealType.LUNCH, MealType.DINNER, MealType.SNACK)),
                createdAt = now - 3_000L
            )
            insertFood(
                db = db,
                categoryId = streetFoodId,
                name = "Ha Cao Hap",
                price = 35_000,
                img = drawableUri(pkg, R.drawable.dumpling),
                description = "Steamed shrimp dumplings with soy chili sauce",
                restaurantName = "Ben Thanh Food Alley",
                address = "Le Loi, District 1",
                latitude = 10.7725,
                longitude = 106.6980,
                mealTypes = converters.fromMealTypes(setOf(MealType.SNACK, MealType.DINNER)),
                createdAt = now - 2_500L
            )
            insertFood(
                db = db,
                categoryId = riceId,
                name = "Shrimp Avocado Salad",
                price = 78_000,
                img = drawableUri(pkg, R.drawable.shrimp_salad),
                description = "Light protein bowl with citrus dressing",
                restaurantName = "The Green Bowl",
                address = "38 Thao Dien, Thu Duc",
                latitude = 10.8039,
                longitude = 106.7336,
                mealTypes = converters.fromMealTypes(setOf(MealType.LUNCH, MealType.DINNER)),
                createdAt = now - 2_000L
            )
            val fruitId = insertFood(
                db = db,
                categoryId = dessertsId,
                name = "Fresh Tropical Fruit Bowl",
                price = 42_000,
                img = drawableUri(pkg, R.drawable.fruit_salad),
                description = "",
                restaurantName = "Smoothie Corner",
                address = "95 Nguyen Hue, District 1",
                latitude = 10.7743,
                longitude = 106.7037,
                mealTypes = converters.fromMealTypes(setOf(MealType.BREAKFAST, MealType.SNACK)),
                createdAt = now - 1_500L
            )
            insertFood(
                db = db,
                categoryId = riceId,
                name = "Com Ga Hoi An",
                price = 52_000,
                img = drawableUri(pkg, R.drawable.rice),
                description = "Turmeric rice with shredded chicken and Vietnamese herbs",
                restaurantName = "Com Ga Thuong Hai",
                address = "21 Vo Van Tan, District 3",
                latitude = 10.7775,
                longitude = 106.6922,
                mealTypes = converters.fromMealTypes(setOf(MealType.LUNCH, MealType.DINNER)),
                createdAt = now - 1_000L
            )
            insertFood(
                db = db,
                categoryId = streetFoodId,
                name = "Chef's Daily Plate",
                price = 45_000,
                img = drawableUri(pkg, R.drawable.plate),
                description = "Rotating lunch plate with house soup",
                restaurantName = "Bistro Saigon",
                address = "120 Ly Tu Trong, District 1",
                latitude = 10.7731,
                longitude = 106.6951,
                mealTypes = converters.fromMealTypes(setOf(MealType.BREAKFAST, MealType.LUNCH)),
                createdAt = now - 500L
            )

            val oneDayMs = 24L * 60 * 60 * 1000
            insertHistory(db, phoId, now - 2 * 60 * 60 * 1000L)
            insertHistory(db, comTamId, now - 5 * 60 * 60 * 1000L)
            insertHistory(db, phoId, now - oneDayMs)
            insertHistory(db, fruitId, now - 2 * oneDayMs)

            db.setTransactionSuccessful()
            prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
        } finally {
            db.endTransaction()
        }
    }

    private fun countRows(db: SupportSQLiteDatabase, table: String): Int {
        db.query("SELECT COUNT(*) FROM $table WHERE is_deleted = 0").use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun insertCategory(
        db: SupportSQLiteDatabase,
        name: String,
        description: String,
        createdAt: Long
    ): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("description", description)
            put("is_deleted", 0)
            put("created_at", createdAt)
        }
        return db.insert("categories", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun insertFood(
        db: SupportSQLiteDatabase,
        categoryId: Long,
        name: String,
        price: Int,
        img: String,
        description: String,
        restaurantName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        mealTypes: String,
        createdAt: Long
    ): Long {
        val values = ContentValues().apply {
            put("category_id", categoryId)
            put("name", name)
            put("price", price)
            put("img", img)
            put("description", description)
            put("is_deleted", 0)
            put("created_at", createdAt)
            put("restaurant_name", restaurantName)
            put("address", address)
            put("latitude", latitude)
            put("longitude", longitude)
            put("meal_types", mealTypes)
        }
        return db.insert("foods", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun insertHistory(db: SupportSQLiteDatabase, foodId: Long, createdAt: Long) {
        val values = ContentValues().apply {
            put("food_id", foodId)
            put("created_at", createdAt)
        }
        db.insert("history", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun drawableUri(packageName: String, resId: Int): String {
        return "android.resource://$packageName/$resId"
    }
}
