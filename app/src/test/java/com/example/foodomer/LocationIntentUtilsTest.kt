package com.example.foodomer

import com.example.foodomer.database.entities.Food
import com.example.foodomer.utils.LocationIntentUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationIntentUtilsTest {

    @Test
    fun buildGeoUri_andWebUrl_preferCoordinatesWhenValid() {
        val food = Food(
            id = 1,
            categoryId = 1,
            name = "Pho",
            price = 50000,
            img = "",
            description = "",
            restaurantName = "Pho Hoa",
            address = "District 3",
            latitude = 10.7854,
            longitude = 106.6889
        )

        val geoUri = LocationIntentUtils.buildGeoUri(food)
        val webUrl = LocationIntentUtils.buildWebMapsUrl(food)

        assertEquals("geo:10.7854,106.6889?q=10.7854,106.6889(Pho%20Hoa)", geoUri)
        assertEquals("https://www.google.com/maps/search/?api=1&query=10.7854,106.6889", webUrl)
    }

    @Test
    fun buildGeoUri_andWebUrl_fallBackToRestaurantAndAddress() {
        val food = Food(
            id = 2,
            categoryId = 1,
            name = "Com Tam",
            price = 45000,
            img = "",
            description = "",
            restaurantName = "Ba Ghien",
            address = "84 Dang Van Ngu"
        )

        val geoUri = LocationIntentUtils.buildGeoUri(food)!!
        val webUrl = LocationIntentUtils.buildWebMapsUrl(food)!!

        assertTrue(geoUri.startsWith("geo:0,0?q=Ba%20Ghien"))
        assertTrue(webUrl.startsWith("https://www.google.com/maps/search/?api=1&query=Ba%20Ghien"))
    }

    @Test
    fun buildGeoUri_returnsNullWhenNoLocationTargetExists() {
        val food = Food(
            id = 3,
            categoryId = 1,
            name = "Mi Quang",
            price = 40000,
            img = "",
            description = "Tasty"
        )

        assertNull(LocationIntentUtils.buildGeoUri(food))
        assertNull(LocationIntentUtils.buildWebMapsUrl(food))
    }
}
