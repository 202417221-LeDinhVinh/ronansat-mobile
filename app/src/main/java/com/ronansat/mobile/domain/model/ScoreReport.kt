package com.ronansat.mobile.domain.model

/**
 * Correct and total counts for one content domain.
 * Syllabus: Ch3 Classes and objects
 */
data class DomainScore(
    val domain: Domain,
    val correct: Int,
    val total: Int,
) {
    val accuracy: Double
        get() = if (total == 0) 0.0 else correct.toDouble() / total
}

/**
 * The outcome of scoring an attempt, including both scaled section scores.
 * Syllabus: Ch3 Classes and objects
 */
data class ScoreReport(
    val rwScaled: Int,
    val mathScaled: Int,
    val total: Int,
    val correctCount: Int,
    val totalCount: Int,
    val domainScores: List<DomainScore>,
)
