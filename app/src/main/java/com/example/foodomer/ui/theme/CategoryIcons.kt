package com.example.foodomer.ui.theme

import androidx.annotation.DrawableRes
import com.example.foodomer.R

enum class CategoryIcon(
    val key: String,
    val label: String,
    @param:DrawableRes val resId: Int
) {
    UTENSILS("utensils", "General", R.drawable.ic_cat_utensils),
    NOODLES("noodles", "Noodles", R.drawable.ic_cat_noodles),
    RICE("rice", "Rice", R.drawable.ic_cat_rice),
    STREET_FOOD("street_food", "Street Food", R.drawable.ic_cat_street_food),
    DRINK("drink", "Drinks", R.drawable.ic_cat_drink),
    DESSERT("dessert", "Desserts", R.drawable.ic_cat_dessert),
    COFFEE("coffee", "Coffee", R.drawable.ic_cat_coffee),
    SALAD("salad", "Healthy", R.drawable.ic_cat_salad),
    GRILL("grill", "BBQ & Grill", R.drawable.ic_cat_grill),
    BURGER("burger", "Fast Food", R.drawable.ic_cat_burger),
    PIZZA("pizza", "Pizza", R.drawable.ic_cat_pizza),
    SEAFOOD("seafood", "Seafood", R.drawable.ic_cat_seafood);

    companion object {
        fun fromKey(key: String?): CategoryIcon {
            val normalized = key?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.key == normalized } ?: UTENSILS
        }
    }
}
