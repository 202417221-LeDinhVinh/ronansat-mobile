package com.ronansat.mobile.ui.practice

import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section

/**
 * Immutable snapshot of the practice setup form, including the derived match count and time limit.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class PracticeSetupUiState(
    val section: Section? = null,
    val domains: Set<Domain> = emptySet(),
    val difficulty: Difficulty? = null,
    val questionCount: Int = PracticeFilter.DEFAULT_QUESTION_COUNT,
    val timed: Boolean = true,
    val matches: Int = 0,
    val timeLimitSeconds: Int = 0,
    val canStart: Boolean = false,
    val availableDomains: List<Domain> = Domain.entries.toList(),
)
