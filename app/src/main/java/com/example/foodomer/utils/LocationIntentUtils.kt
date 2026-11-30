package com.example.foodomer.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.example.foodomer.database.entities.Food
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object LocationIntentUtils {

    fun buildGeoUri(food: Food): String? {
        if (food.hasCoordinates) {
            val lat = food.latitude!!
            val lng = food.longitude!!
            val label = food.restaurantName.ifBlank { food.name }.trim()
            val encodedLabel = encodeQuery(label)
            return "geo:$lat,$lng?q=$lat,$lng($encodedLabel)"
        }

        val queryParts = listOf(food.restaurantName.trim(), food.address.trim())
            .filter { it.isNotEmpty() }
        if (queryParts.isNotEmpty()) {
            val encodedQuery = encodeQuery(queryParts.joinToString(", "))
            return "geo:0,0?q=$encodedQuery"
        }

        return null
    }

    fun buildWebMapsUrl(food: Food): String? {
        if (food.hasCoordinates) {
            val lat = food.latitude!!
            val lng = food.longitude!!
            return "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
        }

        val queryParts = listOf(food.restaurantName.trim(), food.address.trim())
            .filter { it.isNotEmpty() }
        if (queryParts.isNotEmpty()) {
            val encodedQuery = encodeQuery(queryParts.joinToString(", "))
            return "https://www.google.com/maps/search/?api=1&query=$encodedQuery"
        }

        return null
    }

    fun openDirections(
        context: Context,
        food: Food,
        onError: (String) -> Unit
    ) {
        val geoUri = buildGeoUri(food)
        if (geoUri == null) {
            onError("No restaurant location or address saved for this dish.")
            return
        }

        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri.toUri())
        try {
            context.startActivity(geoIntent)
            return
        } catch (_: ActivityNotFoundException) {
            // Fall back to HTTPS Maps URL in a browser if no geo handler is installed.
        }

        val webUrl = buildWebMapsUrl(food)
        if (webUrl != null) {
            val webIntent = Intent(Intent.ACTION_VIEW, webUrl.toUri())
            try {
                context.startActivity(webIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Report graceful message below.
            }
        }

        onError("No map or browser app available to open directions.")
    }

    private fun encodeQuery(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
    }
}
