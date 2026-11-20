package com.ronansat.mobile.ui.result

import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.ScoreReport

/**
 * Multi-view-type items for the result screen.
 * Syllabus: Ch10 Advanced RecyclerView
 */
sealed interface ResultListItem {
    val id: String

    data class ScoreHeader(val total: Int, val rwScaled: Int, val mathScaled: Int, val accuracy: Int) : ResultListItem {
        override val id: String = "score_header"
    }

    data class DomainRow(val domain: Domain, val correct: Int, val total: Int, val accuracy: Int) : ResultListItem {
        override val id: String = "domain_${domain.name}"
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
}
