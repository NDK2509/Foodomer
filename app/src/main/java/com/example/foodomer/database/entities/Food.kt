package com.example.foodomer.database.entities

import androidx.room.*
import com.example.foodomer.utils.now

@Entity(
    tableName = "foods",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("category_id")
    ]
)
data class Food(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "category_id")
    val categoryId: Int,
    val name: String,
    val price: Int,
    val img: String,
    val description: String,
    @ColumnInfo(name = "is_deleted", defaultValue = "false")
    val deleted: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = now().time,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long? = null,
    @ColumnInfo(name = "restaurant_name", defaultValue = "")
    val restaurantName: String = "",
    @ColumnInfo(name = "address", defaultValue = "")
    val address: String = "",
    @ColumnInfo(name = "latitude")
    val latitude: Double? = null,
    @ColumnInfo(name = "longitude")
    val longitude: Double? = null,
    @ColumnInfo(name = "meal_types", defaultValue = "")
    val mealTypes: Set<MealType> = emptySet()
) {
    val hasCoordinates: Boolean
        get() = latitude != null &&
            longitude != null &&
            latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0

    val hasDirectionsTarget: Boolean
        get() = hasCoordinates || address.isNotBlank() || restaurantName.isNotBlank()
}

data class FoodWithCategory(
    @Embedded
    val food: Food,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: Category
)
