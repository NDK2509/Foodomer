package com.example.foodomer

import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.nfc.NdefRecordBuilder
import com.example.foodomer.share.FoodSharePayload
import com.example.foodomer.share.FoodSharePayloadCodec
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Base64

class FoodSharePayloadCodecTest {

    @Test
    fun encodeAndDecode_roundTripsFullFoodMetadataCleanly() {
        val food = Food(
            id = 42,
            categoryId = 3,
            name = "Pho Bo Dac Biet",
            price = 75000,
            img = "file:///local/photo.jpg",
            description = "Rich beef broth with tendon and brisket.",
            restaurantName = "Pho Hoa Pasteur",
            address = "260C Pasteur, District 3",
            latitude = 10.7854,
            longitude = 106.6889,
            mealTypes = setOf(MealType.BREAKFAST, MealType.DINNER)
        )

        val uri = FoodSharePayloadCodec.encode(food, "Vietnamese Noodles")
        assertTrue(uri.startsWith("foodomer://share?v=1&data="))
        assertTrue(uri.length <= FoodSharePayloadCodec.MAX_RAW_URI_LENGTH)
        assertTrue(FoodSharePayloadCodec.isFoodomerShareUri(uri))

        val decoded = FoodSharePayloadCodec.decode(uri).getOrThrow()
        assertEquals("Pho Bo Dac Biet", decoded.name)
        assertEquals("Vietnamese Noodles", decoded.categoryName)
        assertEquals(75000, decoded.price)
        assertEquals("Rich beef broth with tendon and brisket.", decoded.description)
        assertEquals("Pho Hoa Pasteur", decoded.restaurantName)
        assertEquals("260C Pasteur, District 3", decoded.address)
        assertEquals(10.7854, decoded.latitude!!, 0.0001)
        assertEquals(106.6889, decoded.longitude!!, 0.0001)
        assertEquals(setOf(MealType.BREAKFAST, MealType.DINNER), decoded.mealTypes)
    }

    @Test
    fun decode_rejectsMalformedSchemesVersionsAndOversizedInputs() {
        assertTrue(FoodSharePayloadCodec.decode("https://example.com/share?v=1&data=abc").isFailure)
        assertTrue(FoodSharePayloadCodec.decode("foodomer://other?v=1&data=abc").isFailure)
        assertTrue(FoodSharePayloadCodec.decode("foodomer://share?v=2&data=abc").isFailure)
        assertTrue(FoodSharePayloadCodec.decode("foodomer://share?v=1&data=!!!").isFailure)

        val oversizedUri = "foodomer://share?v=1&data=" + "A".repeat(FoodSharePayloadCodec.MAX_RAW_URI_LENGTH)
        assertTrue(FoodSharePayloadCodec.decode(oversizedUri).isFailure)
    }

    @Test
    fun decode_enforcesPairedCoordinatesRangePriceAndStripsControlChars() {
        fun encodeJson(obj: JSONObject): String {
            val encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(obj.toString().toByteArray(StandardCharsets.UTF_8))
            return "foodomer://share?v=1&data=$encoded"
        }

        // Unpaired latitude without longitude
        val unpairedCoords = JSONObject().apply {
            put("name", "Bun")
            put("category", "Lunch")
            put("price", 40000)
            put("lat", 10.5)
        }
        assertTrue(FoodSharePayloadCodec.decode(encodeJson(unpairedCoords)).isFailure)

        // Out-of-range latitude
        val badLat = JSONObject().apply {
            put("name", "Bun")
            put("category", "Lunch")
            put("price", 40000)
            put("lat", 95.0)
            put("lng", 106.0)
        }
        assertTrue(FoodSharePayloadCodec.decode(encodeJson(badLat)).isFailure)

        // Negative price
        val badPrice = JSONObject().apply {
            put("name", "Bun")
            put("category", "Lunch")
            put("price", -100)
        }
        assertTrue(FoodSharePayloadCodec.decode(encodeJson(badPrice)).isFailure)

        // Unknown mealType token
        val badMealType = JSONObject().apply {
            put("name", "Bun")
            put("category", "Lunch")
            put("price", 40000)
            put("mealTypes", JSONArray(listOf("BRUNCH")))
        }
        assertTrue(FoodSharePayloadCodec.decode(encodeJson(badMealType)).isFailure)

        // Control chars stripped cleanly on valid payload
        val controlPayload = JSONObject().apply {
            put("name", "Pho\u0000\n Bo\u0007")
            put("category", "Soup\t\r")
            put("price", 50000)
        }
        val parsed = FoodSharePayloadCodec.decode(encodeJson(controlPayload)).getOrThrow()
        assertEquals("Pho Bo", parsed.name)
        assertEquals("Soup", parsed.categoryName)
        assertNull(parsed.latitude)
        assertFalse(FoodSharePayloadCodec.isFoodomerShareUri("not a uri"))
    }

    @Test
    fun encode_truncatesLongDescriptionToStayWithinType4NdefBounds() {
        val payload = FoodSharePayload(
            name = "A".repeat(80),
            categoryName = "B".repeat(40),
            price = 120000,
            description = "C".repeat(500),
            restaurantName = "D".repeat(80),
            address = "E".repeat(160),
            latitude = 10.77,
            longitude = 106.70,
            mealTypes = MealType.entries.toSet()
        )
        val uri = FoodSharePayloadCodec.encode(payload)
        assertTrue(uri.length <= FoodSharePayloadCodec.MAX_ENCODED_URI_LENGTH)
        val ndefFile = NdefRecordBuilder.buildType4NdefFile(uri)
        assertTrue(ndefFile.size <= NdefRecordBuilder.MAX_NDEF_FILE_BYTES)
        val decoded = FoodSharePayloadCodec.decode(uri).getOrThrow()
        assertEquals("A".repeat(80), decoded.name)
    }
}
