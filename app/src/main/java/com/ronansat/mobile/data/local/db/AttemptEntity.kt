package com.ronansat.mobile.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ronansat.mobile.domain.model.Section

/**
 * Room entity for a completed attempt.
 * Syllabus: Ch9 Persistence
 */
@Entity(tableName = "attempts")
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val sectionName: String? = null,
    val rwScaled: Int = 0,
    val mathScaled: Int = 0,
    val total: Int = 0,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val durationMs: Long = 0,
) {
    val section: Section? get() = sectionName?.let { Section.valueOf(it) }
}
