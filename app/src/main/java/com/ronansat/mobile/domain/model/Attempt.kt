package com.ronansat.mobile.domain.model

/**
 * A completed or in-progress practice attempt.
 * Syllabus: Ch3 Classes and objects
 */
data class Attempt(
    val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long?,
    val section: Section?,
    val questionIds: List<String>,
    val answers: Map<String, String>,
)
