package com.ronansat.mobile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KotlinBasicsTest {

    private val concepts = KotlinBasics.describe()

    @Test
    fun showcasesAtLeastTwentyConcepts() {
        assertTrue("Expected at least 20 concepts, found ${concepts.size}", concepts.size >= 20)
    }

    @Test
    fun coversChaptersOneTwoAndThree() {
        val chapters = concepts.map { it.chapter }.toSet()
        assertTrue("Missing chapter 1", 1 in chapters)
        assertTrue("Missing chapter 2", 2 in chapters)
        assertTrue("Missing chapter 3", 3 in chapters)
        assertTrue(chapters.all { it in 1..3 })
    }

    @Test
    fun everyConceptHasComputedNonBlankContent() {
        concepts.forEach { concept ->
            assertTrue("Blank title in ${concept.title}", concept.title.isNotBlank())
            assertTrue("Blank code in ${concept.title}", concept.code.isNotBlank())
            assertTrue("Blank output in ${concept.title}", concept.output.isNotBlank())
        }
    }

    @Test
    fun titlesAreUnique() {
        assertEquals(concepts.size, concepts.map { it.title }.toSet().size)
    }

    @Test
    fun expectedTopicsArePresent() {
        val titles = concepts.map { it.title }
        listOf(
            "val and var",
            "Null safety",
            "when with ranges",
            "for loop",
            "while loop",
            "filter and map",
            "groupBy",
            "fold",
            "sortedByDescending",
            "String templates",
            "Default and named arguments",
            "Extension function",
            "Higher-order function and lambda",
            "Inline function",
            "Data class copy and destructuring",
            "Enum with properties",
            "Sealed class and exhaustive when",
            "Object singleton",
            "Companion object factory",
            "Interface, abstract class and override",
            "Generics with an upper bound",
            "lateinit",
            "by lazy",
            "Scope functions",
        ).forEach { expected ->
            assertTrue("Missing concept: $expected", expected in titles)
        }
    }
}
