package com.ronansat.mobile.domain.scoring

import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.DomainScore
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.ScoreReport
import com.ronansat.mobile.domain.model.Section
import kotlin.math.roundToInt

/**
 * Computes a [ScoreReport] from a list of questions and a map of answers.
 * Syllabus: Ch3 Classes and objects
 */
interface Scorer {
    fun score(questions: List<Question>, answers: Map<String, String>): ScoreReport
}

/**
 * Weighted, section-aware SAT score calculator.
 * Syllabus: Ch2 Kotlin functions
 */
object ScoreCalculator : Scorer {

    private const val MIN_SECTION_SCORE = 200
    private const val SCALED_RANGE = 600
    private const val SCORE_STEP = 10

    override fun score(questions: List<Question>, answers: Map<String, String>): ScoreReport =
        score(
            questions = questions,
            answers = answers,
            weightOf = { it.difficulty.weight },
        )

    /**
     * Scores an attempt using a configurable difficulty weight function.
     * Syllabus: Ch2 Kotlin functions
     */
    fun score(
        questions: List<Question>,
        answers: Map<String, String>,
        weightOf: (Question) -> Double = { it.difficulty.weight },
    ): ScoreReport {
        val rwScaled = scaledFor(
            section = Section.READING_WRITING,
            questions = questions,
            answers = answers,
            weightOf = weightOf,
        )
        val mathScaled = scaledFor(
            section = Section.MATH,
            questions = questions,
            answers = answers,
            weightOf = weightOf,
        )
        val domainScores = Domain.entries.mapNotNull { domain ->
            val inDomain = questions.filter { it.domain == domain }
            if (inDomain.isEmpty()) {
                null
            } else {
                DomainScore(
                    domain = domain,
                    correct = inDomain.count { it.isCorrect(answers[it.id]) },
                    total = inDomain.size,
                )
            }
        }
        return ScoreReport(
            rwScaled = rwScaled,
            mathScaled = mathScaled,
            total = rwScaled + mathScaled,
            correctCount = questions.count { it.isCorrect(answers[it.id]) },
            totalCount = questions.size,
            domainScores = domainScores,
        )
    }

    /**
     * Converts one section's weighted correctness into a 200-800 score on a 10-point grid.
     * Syllabus: Ch2 Kotlin functions
     */
    private inline fun scaledFor(
        section: Section,
        questions: List<Question>,
        answers: Map<String, String>,
        weightOf: (Question) -> Double,
    ): Int {
        val sectionQuestions = questions.filter { it.section == section }
        if (sectionQuestions.isEmpty()) return MIN_SECTION_SCORE

        var totalWeight = 0.0
        var correctWeight = 0.0
        for (question in sectionQuestions) {
            val weight = weightOf(question)
            totalWeight += weight
            if (question.isCorrect(answers[question.id])) {
                correctWeight += weight
            }
        }
        if (totalWeight <= 0.0) return MIN_SECTION_SCORE

        val fraction = correctWeight / totalWeight
        val steps = (SCALED_RANGE * fraction / SCORE_STEP).roundToInt()
        return MIN_SECTION_SCORE + steps * SCORE_STEP
    }
}
