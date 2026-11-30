package com.example.foodomer.share

import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.MealType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Base64

object FoodSharePayloadCodec {
    const val SCHEME = "foodomer"
    const val HOST = "share"
    const val PROTOCOL_VERSION = 1

    const val MAX_RAW_URI_LENGTH = 2048
    const val MAX_ENCODED_URI_LENGTH = 2039
    const val MAX_DECODED_BYTES = 1536
    const val MAX_NAME_LENGTH = 80
    const val MAX_CATEGORY_LENGTH = 40
    const val MAX_PRICE = 1_999_999_999
    const val MAX_DESCRIPTION_LENGTH = 500
    const val MAX_RESTAURANT_LENGTH = 80
    const val MAX_ADDRESS_LENGTH = 160

    private const val KEY_NAME = "name"
    private const val KEY_CATEGORY = "category"
    private const val KEY_PRICE = "price"
    private const val KEY_DESCRIPTION = "description"
    private const val KEY_RESTAURANT = "restaurant"
    private const val KEY_ADDRESS = "address"
    private const val KEY_LAT = "lat"
    private const val KEY_LNG = "lng"
    private const val KEY_MEAL_TYPES = "mealTypes"

    fun fromFood(food: Food, categoryName: String): FoodSharePayload {
        val validCoords = food.hasCoordinates
        return FoodSharePayload(
            version = PROTOCOL_VERSION,
            name = sanitizeText(food.name).take(MAX_NAME_LENGTH),
            categoryName = sanitizeText(categoryName).take(MAX_CATEGORY_LENGTH),
            price = food.price.coerceIn(0, MAX_PRICE),
            description = sanitizeText(food.description).take(MAX_DESCRIPTION_LENGTH),
            restaurantName = sanitizeText(food.restaurantName).take(MAX_RESTAURANT_LENGTH),
            address = sanitizeText(food.address).take(MAX_ADDRESS_LENGTH),
            latitude = if (validCoords) food.latitude else null,
            longitude = if (validCoords) food.longitude else null,
            mealTypes = food.mealTypes
        )
    }

    fun encode(food: Food, categoryName: String): String =
        encode(fromFood(food, categoryName))

    fun encode(payload: FoodSharePayload): String {
        val cleanName = sanitizeText(payload.name).take(MAX_NAME_LENGTH)
        val cleanCategory = sanitizeText(payload.categoryName).take(MAX_CATEGORY_LENGTH)
        require(cleanName.isNotEmpty()) { "Dish name is required for sharing." }
        require(cleanCategory.isNotEmpty()) { "Category name is required for sharing." }
        require(payload.price in 0..MAX_PRICE) { "Price is out of supported range." }

        val lat = payload.latitude
        val lng = payload.longitude
        require((lat == null) == (lng == null)) { "Latitude and longitude must be paired." }
        if (lat != null && lng != null) {
            require(lat.isFinite() && lat in -90.0..90.0) { "Latitude is out of range." }
            require(lng.isFinite() && lng in -180.0..180.0) { "Longitude is out of range." }
        }

        val cleanRestaurant = sanitizeText(payload.restaurantName).take(MAX_RESTAURANT_LENGTH)
        val cleanAddress = sanitizeText(payload.address).take(MAX_ADDRESS_LENGTH)
        var cleanDescription = sanitizeText(payload.description).take(MAX_DESCRIPTION_LENGTH)

        while (true) {
            val jsonBytes = buildJson(
                name = cleanName,
                categoryName = cleanCategory,
                price = payload.price,
                description = cleanDescription,
                restaurantName = cleanRestaurant,
                address = cleanAddress,
                latitude = lat,
                longitude = lng,
                mealTypes = payload.mealTypes
            ).toString().toByteArray(StandardCharsets.UTF_8)

            val encodedData = Base64.getUrlEncoder().withoutPadding().encodeToString(jsonBytes)
            val uri = "$SCHEME://$HOST?v=$PROTOCOL_VERSION&data=$encodedData"

            if (jsonBytes.size <= MAX_DECODED_BYTES && uri.length <= MAX_ENCODED_URI_LENGTH) {
                return uri
            }
            if (cleanDescription.isEmpty()) {
                throw IllegalArgumentException("Share payload exceeds maximum size limits.")
            }
            val nextLen = (cleanDescription.length - 40).coerceAtLeast(0)
            cleanDescription = cleanDescription.take(nextLen)
        }
    }

    fun isFoodomerShareUri(rawUri: String?): Boolean {
        if (rawUri.isNullOrBlank()) return false
        return decode(rawUri).isSuccess
    }

    fun decode(rawUri: String): Result<FoodSharePayload> = runCatching {
        val trimmedUri = rawUri.trim()
        require(trimmedUri.isNotEmpty()) { "Share URI is empty." }
        require(trimmedUri.length <= MAX_RAW_URI_LENGTH) { "Share URI exceeds maximum length." }

        val parsedUri = try {
            URI(trimmedUri)
        } catch (e: Exception) {
            throw IllegalArgumentException("Malformed share URI.", e)
        }

        require(parsedUri.scheme?.equals(SCHEME, ignoreCase = true) == true) {
            "Unsupported URI scheme."
        }
        require(parsedUri.host?.equals(HOST, ignoreCase = true) == true) {
            "Unsupported URI host."
        }

        val queryParams = parseQueryParameters(parsedUri.rawQuery)
        val versionStr = queryParams["v"]
        require(versionStr == PROTOCOL_VERSION.toString()) {
            "Unsupported share payload version."
        }

        val dataParam = queryParams["data"]
        require(!dataParam.isNullOrBlank()) { "Missing share payload data." }

        val decodedBytes = try {
            Base64.getUrlDecoder().decode(dataParam)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid base64url share payload.", e)
        }

        require(decodedBytes.isNotEmpty() && decodedBytes.size <= MAX_DECODED_BYTES) {
            "Decoded payload exceeds size limit."
        }

        val jsonText = String(decodedBytes, StandardCharsets.UTF_8)
        val json = try {
            JSONObject(jsonText)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Invalid JSON share payload.", e)
        }

        val name = parseRequiredText(json, KEY_NAME, MAX_NAME_LENGTH)
        val categoryName = parseRequiredText(json, KEY_CATEGORY, MAX_CATEGORY_LENGTH)
        val price = parsePrice(json)

        val description = parseOptionalText(json, KEY_DESCRIPTION, MAX_DESCRIPTION_LENGTH)
        val restaurantName = parseOptionalText(json, KEY_RESTAURANT, MAX_RESTAURANT_LENGTH)
        val address = parseOptionalText(json, KEY_ADDRESS, MAX_ADDRESS_LENGTH)

        val (latitude, longitude) = parseCoordinates(json)
        val mealTypes = parseMealTypes(json)

        FoodSharePayload(
            version = PROTOCOL_VERSION,
            name = name,
            categoryName = categoryName,
            price = price,
            description = description,
            restaurantName = restaurantName,
            address = address,
            latitude = latitude,
            longitude = longitude,
            mealTypes = mealTypes
        )
    }

    private fun buildJson(
        name: String,
        categoryName: String,
        price: Int,
        description: String,
        restaurantName: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        mealTypes: Set<MealType>
    ): JSONObject {
        return JSONObject().apply {
            put(KEY_NAME, name)
            put(KEY_CATEGORY, categoryName)
            put(KEY_PRICE, price)
            if (description.isNotEmpty()) put(KEY_DESCRIPTION, description)
            if (restaurantName.isNotEmpty()) put(KEY_RESTAURANT, restaurantName)
            if (address.isNotEmpty()) put(KEY_ADDRESS, address)
            if (latitude != null && longitude != null) {
                put(KEY_LAT, latitude)
                put(KEY_LNG, longitude)
            }
            if (mealTypes.isNotEmpty()) {
                val arr = JSONArray()
                mealTypes.sortedBy { it.ordinal }.forEach { arr.put(it.name) }
                put(KEY_MEAL_TYPES, arr)
            }
        }
    }

    private fun parseQueryParameters(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in rawQuery.split("&")) {
            if (pair.isEmpty()) continue
            val idx = pair.indexOf('=')
            val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
            val rawValue = if (idx >= 0) pair.substring(idx + 1) else ""
            val key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name())
            val value = URLDecoder.decode(rawValue, StandardCharsets.UTF_8.name())
            result[key] = value
        }
        return result
    }

    private fun parseRequiredText(json: JSONObject, key: String, maxLength: Int): String {
        val raw = json.opt(key) as? String
            ?: throw IllegalArgumentException("Missing required text field '$key'.")
        val clean = sanitizeText(raw)
        require(clean.length in 1..maxLength) {
            "Field '$key' must be 1..$maxLength characters."
        }
        return clean
    }

    private fun parseOptionalText(json: JSONObject, key: String, maxLength: Int): String {
        if (!json.has(key) || json.isNull(key)) return ""
        val raw = json.opt(key) as? String
            ?: throw IllegalArgumentException("Field '$key' must be a string.")
        val clean = sanitizeText(raw)
        require(clean.length <= maxLength) {
            "Field '$key' exceeds $maxLength characters."
        }
        return clean
    }

    private fun parsePrice(json: JSONObject): Int {
        if (!json.has(KEY_PRICE) || json.isNull(KEY_PRICE)) {
            throw IllegalArgumentException("Missing required field 'price'.")
        }
        val raw = json.get(KEY_PRICE)
        val longVal = when (raw) {
            is Int -> raw.toLong()
            is Long -> raw
            else -> throw IllegalArgumentException("Price must be an integer.")
        }
        require(longVal in 0L..MAX_PRICE.toLong()) {
            "Price must be in 0..$MAX_PRICE."
        }
        return longVal.toInt()
    }

    private fun parseCoordinates(json: JSONObject): Pair<Double?, Double?> {
        val hasLat = json.has(KEY_LAT) && !json.isNull(KEY_LAT)
        val hasLng = json.has(KEY_LNG) && !json.isNull(KEY_LNG)
        if (!hasLat && !hasLng) return null to null
        require(hasLat && hasLng) { "Coordinates must include both lat and lng." }

        val latNum = json.get(KEY_LAT) as? Number
            ?: throw IllegalArgumentException("Invalid latitude value.")
        val lngNum = json.get(KEY_LNG) as? Number
            ?: throw IllegalArgumentException("Invalid longitude value.")

        val lat = latNum.toDouble()
        val lng = lngNum.toDouble()
        require(lat.isFinite() && lat in -90.0..90.0) { "Latitude out of bounds." }
        require(lng.isFinite() && lng in -180.0..180.0) { "Longitude out of bounds." }
        return lat to lng
    }

    private fun parseMealTypes(json: JSONObject): Set<MealType> {
        if (!json.has(KEY_MEAL_TYPES) || json.isNull(KEY_MEAL_TYPES)) return emptySet()
        val arr = json.optJSONArray(KEY_MEAL_TYPES)
            ?: throw IllegalArgumentException("Invalid mealTypes array.")
        val parsed = LinkedHashSet<MealType>()
        for (i in 0 until arr.length()) {
            val token = arr.opt(i) as? String
                ?: throw IllegalArgumentException("Invalid mealType token.")
            val normalized = sanitizeText(token)
            val match = MealType.entries.find { it.name == normalized }
                ?: throw IllegalArgumentException("Unknown mealType '$normalized'.")
            parsed.add(match)
        }
        return parsed
    }

    fun sanitizeText(input: String): String {
        return input.filterNot { it.isISOControl() }.trim()
    }
}
