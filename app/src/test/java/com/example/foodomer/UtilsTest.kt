package com.example.foodomer

import androidx.compose.ui.text.AnnotatedString
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.utils.ThousandDotVisualTransformation
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.deleteImageByUri
import com.example.foodomer.utils.formatCommonDate
import com.example.foodomer.utils.formatDateOnly
import com.example.foodomer.utils.formatTimeOnly
import com.example.foodomer.utils.thousandGroupByDot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class UtilsTest {

    @Test
    fun thousandGroupByDot_formatsNumbersLocaleIndependently() {
        assertEquals("0", 0.thousandGroupByDot())
        assertEquals("500", 500.thousandGroupByDot())
        assertEquals("12.500", 12_500.thousandGroupByDot())
        assertEquals("1.500.000", 1_500_000.thousandGroupByDot())
    }

    @Test
    fun thousandDotVisualTransformation_formatsDigitsAndMapsOffsets() {
        assertEquals("", ThousandDotVisualTransformation.filter(AnnotatedString("")).text.text)
        assertEquals("500", ThousandDotVisualTransformation.filter(AnnotatedString("500")).text.text)

        val fourDigits = ThousandDotVisualTransformation.filter(AnnotatedString("5500"))
        assertEquals("5.500", fourDigits.text.text)
        assertEquals(0, fourDigits.offsetMapping.originalToTransformed(0))
        assertEquals(2, fourDigits.offsetMapping.originalToTransformed(1))
        assertEquals(5, fourDigits.offsetMapping.originalToTransformed(4))
        assertEquals(1, fourDigits.offsetMapping.transformedToOriginal(1))
        assertEquals(1, fourDigits.offsetMapping.transformedToOriginal(2))
        assertEquals(4, fourDigits.offsetMapping.transformedToOriginal(5))

        val sevenDigits = ThousandDotVisualTransformation.filter(AnnotatedString("1250000"))
        assertEquals("1.250.000", sevenDigits.text.text)
        assertEquals(9, sevenDigits.offsetMapping.originalToTransformed(7))
        assertEquals(7, sevenDigits.offsetMapping.transformedToOriginal(9))
    }

    @Test
    fun capitalize_handlesBlankWhitespaceAndMixedCase() {
        assertEquals("", "".capitalize())
        assertEquals("", "    ".capitalize())
        assertEquals("Pho Bo", "pho bo".capitalize())
        assertEquals("Bun Cha Ha Noi", "  BUN   cha   HA   noi  ".capitalize())
    }

    @Test
    fun dateUtils_formatsDeterministicallyAcrossZonesAndThreads() {
        val epochMillis = Instant.parse("2026-11-30T14:30:05Z").toEpochMilli()
        val utc = ZoneId.of("UTC")

        assertEquals("Mon, 30 Nov, 2026", formatDateOnly(epochMillis, utc))
        assertEquals("02:30 PM", formatTimeOnly(epochMillis, utc))
        assertEquals("02:30:05 PM | Mon, 30 November, 2026", formatCommonDate(epochMillis, utc))

        val pool = Executors.newFixedThreadPool(4)
        try {
            val tasks = (1..20).map {
                Callable { formatDateOnly(epochMillis, utc) }
            }
            val results = pool.invokeAll(tasks).map { it.get() }
            assertTrue(results.all { it == "Mon, 30 Nov, 2026" })
        } finally {
            pool.shutdown()
        }
    }

    @Test
    fun destinations_buildsRoutesWithoutCommaSeparator() {
        assertEquals("Food-details/{id}", Destinations.FoodDetails.routeWithParams)
        assertEquals("Food-details/42", Destinations.FoodDetails.routeWithFilledParams(42))
        assertEquals("Food-details/3/9", Destinations.FoodDetails.routeWithFilledParams(3, 9))

        assertEquals("Create-food", Destinations.CreateFood.createRoute())
        assertEquals("Create-food?foodId=7", Destinations.CreateFood.createRoute(7))
    }

    @Test
    fun deleteImageByUri_returnsFalseSafelyForInvalidOrRemoteUris() {
        assertFalse(deleteImageByUri(null))
        assertFalse(deleteImageByUri(""))
        assertFalse(deleteImageByUri("   "))
        assertFalse(deleteImageByUri("content://media/external/images/media/1"))
        assertFalse(deleteImageByUri("https://example.com/food.png"))
        assertFalse(deleteImageByUri("file:///non_existent_foodomer_path_12345.jpg"))
    }
}
