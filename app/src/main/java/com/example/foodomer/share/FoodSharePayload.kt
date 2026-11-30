package com.example.foodomer.share

import com.example.foodomer.database.entities.MealType

data class FoodSharePayload(
    val version: Int = 1,
    val name: String,
    val categoryName: String,
    val price: Int,
    val description: String = "",
    val restaurantName: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mealTypes: Set<MealType> = emptySet()
)
