package com.ronansat.mobile.nativelib

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * JVM unit tests cannot load the device-specific .so built by CMake, so these exercise the Kotlin
 * reference implementations that mirror every JNI function. The native path itself is compiled for
 * all three ABIs by assembleDebug and displayed by the native lab screen on a device.
 * Syllabus: Ch12 NDK/JNI
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NativeScoreKotlinTest {

    @Test
    fun nativeLibraryFailsClosedOnJvm() {
        assertFalse("JVM tests have no ABI-specific .so on the classpath", NativeScore.isAvailable)
    }

    @Test
    fun scaleSectionMatchesThe200To800Rounding() {
        assertEquals(200, NativeScore.scaleSectionKotlin(0, 10))
        assertEquals(200, NativeScore.scaleSectionKotlin(5, 0))
        assertEquals(500, NativeScore.scaleSectionKotlin(5, 10))
        assertEquals(560, NativeScore.scaleSectionKotlin(6, 10))
        assertEquals(620, NativeScore.scaleSectionKotlin(7, 10))
        assertEquals(400, NativeScore.scaleSectionKotlin(1, 3))
        assertEquals(600, NativeScore.scaleSectionKotlin(2, 3))
        assertEquals(800, NativeScore.scaleSectionKotlin(10, 10))
    }

    @Test
    fun meanAndStdDevUsePopulationStatistics() {
        val stats = NativeScore.meanAndStdDevKotlin(intArrayOf(2, 4, 4, 4, 5, 5, 7, 9))
        assertEquals(5.0, stats[0], 1e-9)
        assertEquals(2.0, stats[1], 1e-9)
    }

    @Test
    fun meanAndStdDevHandleEmptyAndSingleValues() {
        val empty = NativeScore.meanAndStdDevKotlin(intArrayOf())
        assertEquals(0.0, empty[0], 1e-9)
        assertEquals(0.0, empty[1], 1e-9)

        val single = NativeScore.meanAndStdDevKotlin(intArrayOf(1300))
        assertEquals(1300.0, single[0], 1e-9)
        assertEquals(0.0, single[1], 1e-9)
    }

    @Test
    fun kotlinGreetingNamesTheRuntimeAbi() {
        val greeting = NativeScore.helloFromKotlin()
        assertTrue(greeting.startsWith("Hello from Kotlin"))
        assertTrue(greeting.contains(android.os.Build.SUPPORTED_ABIS.first()))
    }
}
