package com.ronansat.mobile.domain.model

import kotlin.math.abs

/**
 * One answer option on a multiple-choice question.
 * Syllabus: Ch3 Classes and objects
 */
data class AnswerChoice(
    val label: String,
    val text: String,
)

/**
 * A single practice question mirroring the bundled JSON content.
 * Syllabus: Ch3 Classes and objects
 */
data class Question(
    val id: String,
    val section: Section,
    val domain: Domain,
    val skill: String,
    val difficulty: Difficulty,
    val type: QuestionType,
    val prompt: String,
    val correctAnswer: String,
    val explanation: String,
    val passage: String? = null,
    val choices: List<AnswerChoice>? = null,
    val imageUrl: String? = null,
) {
    /**
     * Checks a student answer. Multiple choice compares labels case-insensitively;
     * student response compares numeric values so fractions and decimals are equivalent.
     * Syllabus: Ch2 Kotlin functions
     */
    fun isCorrect(answer: String?): Boolean {
        val candidate = answer?.trim().orEmpty()
        if (candidate.isEmpty()) return false
        return when (type) {
            QuestionType.MULTIPLE_CHOICE ->
                candidate.equals(correctAnswer.trim(), ignoreCase = true)

            QuestionType.STUDENT_RESPONSE -> {
                val expected = correctAnswer.toNumericValue()
                val actual = candidate.toNumericValue()
                expected != null && actual != null && abs(expected - actual) <= NUMERIC_TOLERANCE
            }
        }
    }

    private companion object {
        const val NUMERIC_TOLERANCE = 1e-3
    }
}

/**
 * Parses a plain number or a simple a/b fraction, returning null for anything else.
 * Syllabus: Ch2 Kotlin functions
 */
internal fun String.toNumericValue(): Double? {
    val text = trim()
    if (text.isEmpty()) return null
    val slash = text.indexOf('/')
    if (slash < 0) return text.toDoubleOrNull()
    val numerator = text.substring(0, slash).trim().toDoubleOrNull() ?: return null
    val denominator = text.substring(slash + 1).trim().toDoubleOrNull() ?: return null
    if (denominator == 0.0) return null
    return numerator / denominator
}
