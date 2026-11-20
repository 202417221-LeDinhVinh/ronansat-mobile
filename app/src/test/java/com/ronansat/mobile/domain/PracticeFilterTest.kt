package com.ronansat.mobile.domain

import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeFilterTest {

    private fun q(id: String, section: Section, domain: Domain, difficulty: Difficulty): Question =
        Question(
            id = id,
            section = section,
            domain = domain,
            skill = "s",
            difficulty = difficulty,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "p",
            correctAnswer = "A",
            explanation = "e",
        )

    private val questions = listOf(
        q("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS, Difficulty.EASY),
        q("r2", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE, Difficulty.HARD),
        q("m1", Section.MATH, Domain.ALGEBRA, Difficulty.MEDIUM),
    )

    @Test
    fun countMatchesAll() {
        assertEquals(3, PracticeFilter.countMatches(questions, null, emptySet(), null))
    }

    @Test
    fun filterBySection() {
        val filtered = PracticeFilter.filter(questions, Section.MATH, emptySet(), null, 10)
        assertEquals(1, filtered.size)
        assertEquals("m1", filtered.first().id)
    }

    @Test
    fun filterByDomains() {
        val filtered = PracticeFilter.filter(
            questions,
            null,
            setOf(Domain.INFORMATION_AND_IDEAS),
            null,
            10,
        )
        assertEquals(1, filtered.size)
    }

    @Test
    fun filterByDifficulty() {
        val filtered = PracticeFilter.filter(questions, null, emptySet(), Difficulty.HARD, 10)
        assertEquals(1, filtered.size)
        assertEquals("r2", filtered.first().id)
    }

    @Test
    fun limitApplied() {
        val filtered = PracticeFilter.filter(questions, null, emptySet(), null, 2)
        assertEquals(2, filtered.size)
    }

    @Test
    fun timeLimitUsesSectionPace() {
        val selected = listOf(questions[0], questions[2])
        assertEquals(
            PracticeFilter.SECONDS_PER_READING_QUESTION + PracticeFilter.SECONDS_PER_MATH_QUESTION,
            PracticeFilter.timeLimitSeconds(selected),
        )
    }

    @Test
    fun constants() {
        assertTrue(PracticeFilter.MIN_QUESTION_COUNT < PracticeFilter.MAX_QUESTION_COUNT)
    }
}
