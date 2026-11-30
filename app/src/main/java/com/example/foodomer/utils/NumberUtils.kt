package com.example.foodomer.utils

import java.util.Locale

/**
 * Formats an integer using dot thousand separators (e.g., `12500` -> `"12.500"`).
 */
fun Int.thousandGroupByDot(): String {
    return String.format(Locale.US, "%,d", this).replace(",", ".")
}
