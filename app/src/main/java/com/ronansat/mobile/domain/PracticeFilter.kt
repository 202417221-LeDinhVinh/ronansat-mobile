package com.ronansat.mobile.domain

import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Section

/**
 * Pure filtering and time-limit rules used by practice setup and the test screen.
 * Syllabus: Ch2 Kotlin functions
 */
object PracticeFilter {

    /** Seconds allowed per Reading and Writing question on the real SAT. */
    const val SECONDS_PER_READING_QUESTION = 71

    /** Seconds allowed per Math question on the real SAT. */
    const val SECONDS_PER_MATH_QUESTION = 95

    const val DEFAULT_QUESTION_COUNT = 10
    const val MIN_QUESTION_COUNT = 5
    const val MAX_QUESTION_COUNT = 24

    /**
     * Returns up to [limit] questions matching the filters, keeping the bundled asset order.
     */
    fun filter(
        questions: List<Question>,
        section: Section?,
        domains: Set<Domain>,
        difficulty: Difficulty?,
        limit: Int,
    ): List<Question> = questions.filter { matches(it, section, domains, difficulty) }.take(limit)

    /**
     * Counts every question matching the filters, ignoring the requested [limit].
     */
    fun countMatches(
        questions: List<Question>,
        section: Section?,
        domains: Set<Domain>,
        difficulty: Difficulty?,
    ): Int = questions.count { matches(it, section, domains, difficulty) }

    /**
     * Total seconds allowed for a selection, using each question's own section pace.
     */
    fun timeLimitSeconds(questions: List<Question>): Int = questions.sumOf { question ->
        if (question.section == Section.READING_WRITING) {
            SECONDS_PER_READING_QUESTION
        } else {
            SECONDS_PER_MATH_QUESTION
        }
    }

    private fun matches(
        question: Question,
        section: Section?,
        domains: Set<Domain>,
        difficulty: Difficulty?,
    ): Boolean = (section == null || question.section == section) &&
        (domains.isEmpty() || question.domain in domains) &&
        (difficulty == null || question.difficulty == difficulty)
}
