package com.ronansat.mobile.nativelib

import android.os.Build
import com.ronansat.mobile.util.AppLogger
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * JNI bridge to the C library. A failed [System.loadLibrary] disables the native path instead of
 * crashing the app; the Kotlin references below keep every feature available as a fallback.
 * Syllabus: Ch12 NDK/JNI
 */
object NativeScore {

    val isAvailable: Boolean = try {
        System.loadLibrary("ronansat-native")
        true
    } catch (error: Throwable) {
        AppLogger.w("Native library unavailable: ${error.message}")
        false
    }

    external fun helloFromC(): String
    external fun scaleSection(correct: Int, total: Int): Int
    external fun meanAndStdDev(values: IntArray): DoubleArray

    /** Kotlin reference for the ABI greeting. Syllabus: Ch12 NDK/JNI */
    fun helloFromKotlin(): String = "Hello from Kotlin on ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}"

    /** Kotlin reference for the 200-800 scaling. Syllabus: Ch12 NDK/JNI */
    fun scaleSectionKotlin(correct: Int, total: Int): Int {
        if (total <= 0) return 200
        return 200 + (60.0 * correct / total).roundToInt() * 10
    }

    /** Kotlin reference for mean and population standard deviation. Syllabus: Ch12 NDK/JNI */
    fun meanAndStdDevKotlin(values: IntArray): DoubleArray {
        if (values.isEmpty()) return doubleArrayOf(0.0, 0.0)
        val mean = values.average()
        val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
        return doubleArrayOf(mean, sqrt(variance))
    }
}
