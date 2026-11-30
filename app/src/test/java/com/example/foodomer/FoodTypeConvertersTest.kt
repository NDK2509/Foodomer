package com.example.foodomer

import com.example.foodomer.database.converters.FoodTypeConverters
import com.example.foodomer.database.entities.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodTypeConvertersTest {

    private val converters = FoodTypeConverters()

    @Test
    fun fromMealTypes_serializesInCanonicalOrderAndHandlesEmptyOrNull() {
        assertEquals("", converters.fromMealTypes(null))
        assertEquals("", converters.fromMealTypes(emptySet()))
        assertEquals(
            "BREAKFAST,DINNER",
            converters.fromMealTypes(setOf(MealType.DINNER, MealType.BREAKFAST))
        )
        assertEquals(
            "BREAKFAST,LUNCH,DINNER,SNACK",
            converters.fromMealTypes(MealType.entries.toSet())
        )
    }

    @Test
    fun toMealTypes_parsesValidTokensAndIgnoresUnknownOrBlank() {
        assertTrue(converters.toMealTypes(null).isEmpty())
        assertTrue(converters.toMealTypes("   ").isEmpty())
        assertEquals(
            setOf(MealType.LUNCH, MealType.SNACK),
            converters.toMealTypes("lunch, UNKNOWN_TOKEN , , SNACK ")
        )
    }
}
