package com.example.foodomer.database.converters

import androidx.room.TypeConverter
import com.example.foodomer.database.entities.MealType

class FoodTypeConverters {

    @TypeConverter
    fun fromMealTypes(mealTypes: Set<MealType>?): String {
        if (mealTypes.isNullOrEmpty()) return ""
        return mealTypes
            .sortedBy { it.ordinal }
            .joinToString(separator = ",") { it.name }
    }

    @TypeConverter
    fun toMealTypes(raw: String?): Set<MealType> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { token ->
                val normalized = token.trim()
                if (normalized.isEmpty()) {
                    null
                } else {
                    MealType.entries.find { it.name.equals(normalized, ignoreCase = true) }
                }
            }
            .toSet()
    }
}
