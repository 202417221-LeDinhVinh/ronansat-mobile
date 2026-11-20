package com.ronansat.mobile.domain.model

/**
 * Question difficulty and the weight it contributes to a scaled score.
 * Syllabus: Ch3 Classes and objects
 */
enum class Difficulty(val weight: Double) {
    EASY(1.0),
    MEDIUM(1.3),
    HARD(1.6),
}
