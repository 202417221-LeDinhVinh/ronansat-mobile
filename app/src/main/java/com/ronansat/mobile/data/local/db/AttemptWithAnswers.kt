package com.ronansat.mobile.data.local.db

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Attempt aggregate loaded with its answer records.
 * Syllabus: Ch9 Persistence
 */
data class AttemptWithAnswers(
    @Embedded val attempt: AttemptEntity,
    @Relation(parentColumn = "id", entityColumn = "attemptId")
    val answers: List<AnswerRecordEntity>,
)
