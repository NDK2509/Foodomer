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
    private const val KEY_REPAIRED_URIS_V2 = "sample_data_repaired_uris_v2"

    private data class DefaultCategorySpec(
        val name: String,
        val description: String,
        val icon: String
    )

    private val defaultCategorySpecs = listOf(
        DefaultCategorySpec(
            name = "Noodles",
            description = "Hot broths, pho, ramen, and stir-fried noodles",
            icon = "noodles"
        ),
        DefaultCategorySpec(
            name = "Rice",
            description = "Broken rice, rice bowls, and comfort plates",
            icon = "rice"
        ),
        DefaultCategorySpec(
            name = "Street Food",
            description = "Quick local bites, dumplings, and snacks",
            icon = "street_food"
        ),
        DefaultCategorySpec(
            name = "Drinks & Desserts",
            description = "Fresh fruit bowls, coffee, and sweet treats",
            icon = "dessert"
        )
    )

    fun callback(context: Context): RoomDatabase.Callback {
        val appContext = context.applicationContext
        return object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                seedIfEmpty(appContext, db)
                ensureDefaultCategories(db)
                repairNumericSampleUrisIfNeeded(appContext, db)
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

        db.beginTransaction()
        try {
            val noodlesId = insertCategory(
                db = db,
                name = defaultCategorySpecs[0].name,
                description = defaultCategorySpecs[0].description,
                icon = defaultCategorySpecs[0].icon,
                isDefault = true,
                createdAt = now - 5_000L
            )
            val riceId = insertCategory(
                db = db,
                name = defaultCategorySpecs[1].name,
                description = defaultCategorySpecs[1].description,
                icon = defaultCategorySpecs[1].icon,
                isDefault = true,
                createdAt = now - 4_000L
            )
            val streetFoodId = insertCategory(
                db = db,
                name = defaultCategorySpecs[2].name,
                description = defaultCategorySpecs[2].description,
                icon = defaultCategorySpecs[2].icon,
                isDefault = true,
                createdAt = now - 3_000L
            )
            val dessertsId = insertCategory(
                db = db,
                name = defaultCategorySpecs[3].name,
                description = defaultCategorySpecs[3].description,
                icon = defaultCategorySpecs[3].icon,
                isDefault = true,
                createdAt = now - 2_000L
            )

            val phoId = insertFood(
                db = db,
                categoryId = noodlesId,
                name = "Pho Bo Dac Biet",
                price = 65_000,
                img = drawableUri(context, R.drawable.noodle_1),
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
                img = drawableUri(context, R.drawable.ribs_dish),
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
                img = drawableUri(context, R.drawable.instant_noodle_with_shrimp),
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
                img = drawableUri(context, R.drawable.dumpling),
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
                img = drawableUri(context, R.drawable.shrimp_salad),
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
                img = drawableUri(context, R.drawable.fruit_salad),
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
                img = drawableUri(context, R.drawable.rice),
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
                img = drawableUri(context, R.drawable.plate),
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
            prefs.edit()
                .putBoolean(KEY_SEEDED_V1, true)
                .putBoolean(KEY_REPAIRED_URIS_V2, true)
                .apply()
        } finally {
            db.endTransaction()
        }
    }

    private fun repairNumericSampleUrisIfNeeded(context: Context, db: SupportSQLiteDatabase) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REPAIRED_URIS_V2, false)) return

        val sampleDrawables = mapOf(
            "Pho Bo Dac Biet" to R.drawable.noodle_1,
            "Com Tam Suon Bi Cha" to R.drawable.ribs_dish,
            "Mi Tom Hai San" to R.drawable.instant_noodle_with_shrimp,
            "Ha Cao Hap" to R.drawable.dumpling,
            "Shrimp Avocado Salad" to R.drawable.shrimp_salad,
            "Fresh Tropical Fruit Bowl" to R.drawable.fruit_salad,
            "Com Ga Hoi An" to R.drawable.rice,
            "Chef's Daily Plate" to R.drawable.plate
        )
        val numericPrefix = "android.resource://${context.packageName}/"

        db.beginTransaction()
        try {
            sampleDrawables.forEach { (foodName, resId) ->
                val stableUri = drawableUri(context, resId)
                val values = ContentValues().apply {
                    put("img", stableUri)
                }
                db.update(
                    "foods",
                    SQLiteDatabase.CONFLICT_ABORT,
                    values,
                    "name = ? AND img LIKE ? AND img NOT LIKE ?",
                    arrayOf(foodName, "$numericPrefix%", "${numericPrefix}drawable/%")
                )
            }
            db.setTransactionSuccessful()
            prefs.edit().putBoolean(KEY_REPAIRED_URIS_V2, true).apply()
        } finally {
            db.endTransaction()
        }
    }

    internal fun ensureDefaultCategories(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            defaultCategorySpecs.forEachIndexed { index, spec ->
                db.query(
                    "SELECT id, is_deleted, is_default, icon FROM categories WHERE LOWER(TRIM(name)) = LOWER(?) LIMIT 1",
                    arrayOf(spec.name)
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getInt(0)
                        val isDeleted = cursor.getInt(1) != 0
                        val isDefault = cursor.getInt(2) != 0
                        val currentIcon = cursor.getString(3)
                        if (isDeleted || !isDefault || currentIcon == "utensils") {
                            val values = ContentValues().apply {
                                put("is_deleted", 0)
                                put("is_default", 1)
                                if (currentIcon.isNullOrBlank() || currentIcon == "utensils") {
                                    put("icon", spec.icon)
                                }
                            }
                            db.update(
                                "categories",
                                SQLiteDatabase.CONFLICT_ABORT,
                                values,
                                "id = ?",
                                arrayOf(id.toString())
                            )
                        }
                    } else {
                        insertCategory(
                            db = db,
                            name = spec.name,
                            description = spec.description,
                            icon = spec.icon,
                            isDefault = true,
                            createdAt = now - (defaultCategorySpecs.size - index) * 1_000L
                        )
                    }
                }
            }
            db.setTransactionSuccessful()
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
        icon: String = "utensils",
        isDefault: Boolean = false,
        createdAt: Long
    ): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("description", description)
            put("is_deleted", 0)
            put("created_at", createdAt)
            put("icon", icon)
            put("is_default", if (isDefault) 1 else 0)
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

    private fun drawableUri(context: Context, resId: Int): String {
        val entryName = context.resources.getResourceEntryName(resId)
        return "android.resource://${context.packageName}/drawable/$entryName"
    }
}
