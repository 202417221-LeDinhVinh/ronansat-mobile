package com.ronansat.mobile.util

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Converts a part to a whole-number percentage, clamped at zero for invalid totals.
 * Syllabus: Ch2 Kotlin functions
 */
fun Int.toPercentOf(total: Int): Int {
    if (total <= 0) return 0
    return (this * 100.0 / total).roundToInt()
}

/**
 * Formats a 0.0-1.0 ratio as a percentage with one decimal place.
 * Syllabus: Ch2 Kotlin functions
 */
fun Double.toPercentString(): String =
    String.format(Locale.US, "%.1f%%", this * 100)

/**
 * Formats a duration in seconds as "mm:ss", or "h:mm:ss" once it reaches an hour.
 * Syllabus: Ch2 Kotlin functions
 */
fun Long.formatAsTimer(): String {
    val totalSeconds = coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private val EMAIL_PATTERN = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/**
 * Validates an email address without relying on android.util.Patterns.
 * Syllabus: Ch2 Kotlin functions
 */
fun String.isValidEmail(): Boolean = EMAIL_PATTERN.matches(this)

/**
 * Returns the second element of a list, failing clearly when it is too short.
 * Syllabus: Ch2 Kotlin functions
 */
fun <T> List<T>.second(): T {
    require(size >= 2) { "List must contain at least two elements" }
    return this[1]
}
