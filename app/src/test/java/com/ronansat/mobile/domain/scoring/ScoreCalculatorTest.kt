package com.ronansat.mobile.domain.scoring

import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreCalculatorTest {

    private fun question(
        id: String,
        section: Section,
        domain: Domain,
        difficulty: Difficulty = Difficulty.EASY,
        correctAnswer: String = "A",
    ): Question = Question(
        id = id,
        section = section,
        domain = domain,
        skill = "Test skill",
        difficulty = difficulty,
        type = QuestionType.MULTIPLE_CHOICE,
        prompt = "Test prompt",
        correctAnswer = correctAnswer,
        explanation = "Test explanation",
    )

    private fun correctAnswers(questions: List<Question>): Map<String, String> =
        questions.associate { it.id to it.correctAnswer }

    @Test
    fun allCorrectScores1600() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("r2", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE, Difficulty.HARD),
            question("m1", Section.MATH, Domain.ALGEBRA),
            question("m2", Section.MATH, Domain.GEOMETRY_AND_TRIGONOMETRY, Difficulty.MEDIUM),
        )

        val report = ScoreCalculator.score(questions = questions, answers = correctAnswers(questions))

        assertEquals(800, report.rwScaled)
        assertEquals(800, report.mathScaled)
        assertEquals(1600, report.total)
        assertEquals(4, report.correctCount)
        assertEquals(4, report.totalCount)
    }

    @Test
    fun allWrongScores400() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("m1", Section.MATH, Domain.ALGEBRA),
        )

        val report = ScoreCalculator.score(questions = questions, answers = emptyMap())

        assertEquals(200, report.rwScaled)
        assertEquals(200, report.mathScaled)
        assertEquals(400, report.total)
        assertEquals(0, report.correctCount)
    }

    @Test
    fun onlyMathAnsweredLeavesReadingAtMinimum() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.EXPRESSION_OF_IDEAS),
            question("m1", Section.MATH, Domain.ADVANCED_MATH),
            question("m2", Section.MATH, Domain.ALGEBRA),
        )
        val answers = mapOf("m1" to "A", "m2" to "A")

        val report = ScoreCalculator.score(questions = questions, answers = answers)

        assertEquals(200, report.rwScaled)
        assertEquals(800, report.mathScaled)
        assertEquals(1000, report.total)
        assertEquals(2, report.correctCount)
    }

    @Test
    fun difficultyWeightingChangesTheScaledScore() {
        val questions = listOf(
            question("easy", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS, Difficulty.EASY),
            question("hard", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE, Difficulty.HARD),
        )
        val answers = mapOf("easy" to "A")

        val weighted = ScoreCalculator.score(questions = questions, answers = answers)
        val uniform = ScoreCalculator.score(
            questions = questions,
            answers = answers,
            weightOf = { 1.0 },
        )

        assertEquals(430, weighted.rwScaled)
        assertEquals(500, uniform.rwScaled)
        assertNotEquals(weighted.rwScaled, uniform.rwScaled)
        assertTrue(uniform.total > weighted.total)
    }

    @Test
    fun reportsPerDomainAccuracy() {
        val questions = listOf(
            question("a1", Section.MATH, Domain.ALGEBRA),
            question("a2", Section.MATH, Domain.ALGEBRA),
            question("g1", Section.MATH, Domain.GEOMETRY_AND_TRIGONOMETRY),
        )
        val answers = mapOf("a1" to "A", "a2" to "B", "g1" to "A")

        val report = ScoreCalculator.score(questions = questions, answers = answers)

        val algebra = report.domainScores.single { it.domain == Domain.ALGEBRA }
        val geometry = report.domainScores.single { it.domain == Domain.GEOMETRY_AND_TRIGONOMETRY }
        assertEquals(1, algebra.correct)
        assertEquals(2, algebra.total)
        assertEquals(0.5, algebra.accuracy, 1e-9)
        assertEquals(1, geometry.correct)
        assertEquals(1, geometry.total)
        assertEquals(1.0, geometry.accuracy, 1e-9)
        assertEquals(2, report.domainScores.size)
    }

    @Test
    fun emptyQuestionListScores400() {
        val report = ScoreCalculator.score(questions = emptyList(), answers = emptyMap())

        assertEquals(200, report.rwScaled)
        assertEquals(200, report.mathScaled)
        assertEquals(400, report.total)
        assertEquals(0, report.totalCount)
        assertTrue(report.domainScores.isEmpty())
    }

    @Test
    fun scaledScoresAreMultiplesOfTen() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("r2", Section.READING_WRITING, Domain.STANDARD_ENGLISH_CONVENTIONS, Difficulty.MEDIUM),
            question("r3", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE, Difficulty.HARD),
            question("m1", Section.MATH, Domain.ALGEBRA, Difficulty.HARD),
            question("m2", Section.MATH, Domain.PROBLEM_SOLVING_AND_DATA_ANALYSIS),
        )

        for (mask in 0 until (1 shl questions.size)) {
            val answers = questions
                .filterIndexed { index, _ -> mask and (1 shl index) != 0 }
                .associate { it.id to it.correctAnswer }
            val report = ScoreCalculator.score(questions = questions, answers = answers)
            assertEquals(0, report.rwScaled % 10)
            assertEquals(0, report.mathScaled % 10)
        }
    }

    @Test
    fun unansweredQuestionsCountAsWrong() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
            question("r2", Section.READING_WRITING, Domain.CRAFT_AND_STRUCTURE),
        )
        val answers = mapOf("r1" to "   ")

        val report = ScoreCalculator.score(questions = questions, answers = answers)

        assertEquals(0, report.correctCount)
        assertEquals(2, report.totalCount)
        assertEquals(200, report.rwScaled)
    }

    @Test
    fun missingSectionReportsMinimumButIsIncludedInTotal() {
        val questions = listOf(
            question("r1", Section.READING_WRITING, Domain.INFORMATION_AND_IDEAS),
        )

        val report = ScoreCalculator.score(questions = questions, answers = correctAnswers(questions))

        assertEquals(800, report.rwScaled)
        assertEquals(200, report.mathScaled)
        assertEquals(1000, report.total)
    }

    @Test
    fun worksThroughTheScorerInterface() {
        val scorer: Scorer = ScoreCalculator
        val questions = listOf(
            question("m1", Section.MATH, Domain.ALGEBRA),
        )

        val report = scorer.score(questions, correctAnswers(questions))

        assertEquals(800, report.mathScaled)
        assertEquals(200, report.rwScaled)
        assertEquals(1000, report.total)
    }
}
