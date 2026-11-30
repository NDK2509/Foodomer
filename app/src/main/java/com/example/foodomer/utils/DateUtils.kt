package com.example.foodomer.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val commonDatePattern: DateTimeFormatter =
    DateTimeFormatter.ofPattern("hh:mm:ss a | EEE, dd MMMM, yyyy", Locale.US)

private val dateOnlyPattern: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, dd MMM, yyyy", Locale.US)

private val timeOnlyPattern: DateTimeFormatter =
    DateTimeFormatter.ofPattern("hh:mm a", Locale.US)

/**
 * Formats an epoch millisecond timestamp as `"hh:mm:ss a | EEE, dd MMMM, yyyy"` in a thread-safe manner.
 */
fun formatCommonDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    commonDatePattern.withZone(zoneId).format(Instant.ofEpochMilli(epochMillis))

/**
 * Formats an epoch millisecond timestamp as `"EEE, dd MMM, yyyy"` in a thread-safe manner.
 */
fun formatDateOnly(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    dateOnlyPattern.withZone(zoneId).format(Instant.ofEpochMilli(epochMillis))

/**
 * Formats an epoch millisecond timestamp as `"hh:mm a"` in a thread-safe manner.
 */
fun formatTimeOnly(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    timeOnlyPattern.withZone(zoneId).format(Instant.ofEpochMilli(epochMillis))

fun now(): Date = Date()
