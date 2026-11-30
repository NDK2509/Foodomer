package com.example.foodomer.utils

import java.util.Locale

/**
 * Trims, collapses whitespace, and converts each word to Title Case.
 */
fun String.capitalize(): String {
    val trimmed = this.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed
        .split("\\s+".toRegex())
        .joinToString(" ") { word ->
            word.lowercase(Locale.getDefault())
                .replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
        }
}
