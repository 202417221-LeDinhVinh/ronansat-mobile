package com.ronansat.mobile.ui.result

import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.DomainScore
import com.ronansat.mobile.domain.model.ScoreReport
import com.ronansat.mobile.domain.model.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultListItemTest {

    @Test
    fun buildingItemsProducesHeadersInOrder() {
        val questions = listOf(
            com.ronansat.mobile.domain.model.Question(
                id = "rw", section = Section.READING_WRITING, domain = Domain.INFORMATION_AND_IDEAS,
                skill = "s", difficulty = com.ronansat.mobile.domain.model.Difficulty.EASY,
                type = com.ronansat.mobile.domain.model.QuestionType.MULTIPLE_CHOICE,
                prompt = "RW", correctAnswer = "A", explanation = "e",
            ),
            com.ronansat.mobile.domain.model.Question(
                id = "m", section = Section.MATH, domain = Domain.ALGEBRA,
                skill = "s", difficulty = com.ronansat.mobile.domain.model.Difficulty.EASY,
                type = com.ronansat.mobile.domain.model.QuestionType.MULTIPLE_CHOICE,
                prompt = "M", correctAnswer = "A", explanation = "e",
            ),
        )
        val report = ScoreReport(
            rwScaled = 500,
            mathScaled = 600,
            total = 1100,
            correctCount = 1,
            totalCount = 2,
            domainScores = listOf(
                DomainScore(Domain.INFORMATION_AND_IDEAS, 1, 1),
                DomainScore(Domain.ALGEBRA, 0, 1),
            ),
        )

        val items = ResultViewModel.buildItems(report, questions, mapOf("rw" to "A"))

        assertTrue(items[0] is ResultListItem.ScoreHeader)
        assertTrue(items[1] is ResultListItem.DomainRow)
        assertTrue(items[2] is ResultListItem.DomainRow)
        assertTrue(items[3] is ResultListItem.SectionHeader)
        assertEquals("Reading and Writing", (items[3] as ResultListItem.SectionHeader).title)
        assertTrue(items[4] is ResultListItem.QuestionReview)
        assertTrue((items[4] as ResultListItem.QuestionReview).correct)
        assertTrue(items[5] is ResultListItem.SectionHeader)
        assertEquals("Math", (items[5] as ResultListItem.SectionHeader).title)
        assertTrue(items[6] is ResultListItem.QuestionReview)
        assertEquals(7, items.size)
    }
}
