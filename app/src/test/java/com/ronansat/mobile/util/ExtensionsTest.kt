package com.ronansat.mobile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionsTest {

    @Test
    fun toPercentOfRoundsToNearestWholePercent() {
        assertEquals(75, 3.toPercentOf(4))
        assertEquals(67, 2.toPercentOf(3))
        assertEquals(33, 1.toPercentOf(3))
        assertEquals(100, 5.toPercentOf(5))
        assertEquals(0, 0.toPercentOf(5))
    }

    @Test
    fun toPercentOfHandlesInvalidTotals() {
        assertEquals(0, 4.toPercentOf(0))
        assertEquals(0, 4.toPercentOf(-2))
    }

    @Test
    fun toPercentStringUsesOneDecimalPlace() {
        assertEquals("50.0%", 0.5.toPercentString())
        assertEquals("75.6%", 0.756.toPercentString())
        assertEquals("100.0%", 1.0.toPercentString())
        assertEquals("0.0%", 0.0.toPercentString())
    }

    @Test
    fun formatAsTimerUsesMinutesAndSecondsBelowAnHour() {
        assertEquals("00:00", 0L.formatAsTimer())
        assertEquals("00:05", 5L.formatAsTimer())
        assertEquals("01:05", 65L.formatAsTimer())
        assertEquals("59:59", 3599L.formatAsTimer())
    }

    @Test
    fun formatAsTimerAddsHoursWhenNeeded() {
        assertEquals("1:00:00", 3600L.formatAsTimer())
        assertEquals("1:01:01", 3661L.formatAsTimer())
        assertEquals("23:59:59", 86399L.formatAsTimer())
    }

    @Test
    fun formatAsTimerClampsNegativeDurations() {
        assertEquals("00:00", (-10L).formatAsTimer())
    }

    @Test
    fun validEmailsAreAccepted() {
        assertTrue("student@ronansat.com".isValidEmail())
        assertTrue("first.last+tag@example.co.uk".isValidEmail())
        assertTrue("a_b%c@sub.example.io".isValidEmail())
    }

    @Test
    fun invalidEmailsAreRejected() {
        assertFalse("".isValidEmail())
        assertFalse("student".isValidEmail())
        assertFalse("student@".isValidEmail())
        assertFalse("@ronansat.com".isValidEmail())
        assertFalse("student@ronansat".isValidEmail())
        assertFalse("student@ronansat.c".isValidEmail())
        assertFalse("stu dent@ronansat.com".isValidEmail())
    }

    @Test
    fun secondReturnsTheSecondElement() {
        assertEquals(2, listOf(1, 2, 3).second())
        assertEquals("b", listOf("a", "b").second())
    }

    @Test(expected = IllegalArgumentException::class)
    fun secondFailsOnEmptyList() {
        emptyList<Int>().second()
    }

    @Test(expected = IllegalArgumentException::class)
    fun secondFailsOnSingleElementList() {
        listOf(1).second()
    }
}
