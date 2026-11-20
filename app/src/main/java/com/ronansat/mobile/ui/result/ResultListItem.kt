package com.ronansat.mobile.ui.result

import com.ronansat.mobile.domain.model.DomainScore
import com.ronansat.mobile.domain.model.Question

/**
 * Multi-view-type items for the result screen. Exactly one of each structural item is emitted so
 * the score, table and actions never appear twice.
 * Syllabus: Ch10 Advanced RecyclerView
 */
sealed interface ResultListItem {
    val id: String

    /** Ring plus the two section stat tiles. */
    data class ScoreHeader(val total: Int, val rwScaled: Int, val mathScaled: Int, val accuracy: Int) : ResultListItem {
        override val id: String = "score_header"
    }

    /** The per-domain TableLayout breakdown. */
    data class DomainTable(val domainScores: List<DomainScore>, val accuracy: Int) : ResultListItem {
        override val id: String = "domain_table"
    }

    data class SectionHeader(val title: String) : ResultListItem {
        override val id: String = "section_$title"
    }

    data class QuestionReview(
        val question: Question,
        val userAnswer: String?,
        val correct: Boolean,
        val expanded: Boolean = false,
    ) : ResultListItem {
        override val id: String = "question_${question.id}"
    }

    /** The action buttons, hosted in the list instead of a duplicated static block. */
    data object Footer : ResultListItem {
        override val id: String = "footer"
    }
}
