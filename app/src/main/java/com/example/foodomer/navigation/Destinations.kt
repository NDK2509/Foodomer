package com.example.foodomer.navigation

sealed class Destinations(val route: String, vararg params: String) {
    val routeWithParams: String = if (params.isNotEmpty()) {
        this.route + params.joinToString(separator = "") { "/{$it}" }
    } else {
        this.route
    }

    fun routeWithFilledParams(vararg params: Any): String {
        return if (params.isNotEmpty()) {
            this.route + params.joinToString(separator = "") { "/$it" }
        } else {
            this.route
        }
    }

    object Welcome : Destinations("Welcome")
    object Home : Destinations("Home")
    object Randomizer : Destinations("Randomizer")
    object CreateCategory : Destinations("Create-category")
    object CreateFood : Destinations("Create-food") {
        const val ARG_FOOD_ID = "foodId"
        val routeWithOptionalFoodId: String = "$route?$ARG_FOOD_ID={$ARG_FOOD_ID}"

        fun createRoute(foodId: Int? = null): String {
            return if (foodId != null) "$route?$ARG_FOOD_ID=$foodId" else route
        }
    }

    object FoodDetails : Destinations("Food-details", "id")
    object History : Destinations("History")
    object QrScanner : Destinations("Qr-scanner")
    object Map : Destinations("Map") {
        const val ARG_FOCUS_FOOD_ID = "focusFoodId"
        val routeWithOptionalFocusId: String = "$route?$ARG_FOCUS_FOOD_ID={$ARG_FOCUS_FOOD_ID}"

        fun createRoute(focusFoodId: Int? = null): String {
            return if (focusFoodId != null && focusFoodId > 0) {
                "$route?$ARG_FOCUS_FOOD_ID=$focusFoodId"
            } else {
                route
            }
        }
    }
    object Tournament : Destinations("Tournament")
    object Settings : Destinations("Settings")
    object Search : Destinations("Search")
}
