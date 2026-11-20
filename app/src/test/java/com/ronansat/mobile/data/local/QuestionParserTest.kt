package com.ronansat.mobile.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.QuestionType
import com.ronansat.mobile.domain.model.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuestionParserTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val questions by lazy { QuestionParser.loadFromAssets(context) }

    private val numericAnswer = Regex(
        "^[+-]?(\\d+(\\.\\d+)?|\\.\\d+)(/[+-]?(\\d+(\\.\\d+)?|\\.\\d+))?$",
    )

    @Test
    fun loadsAtLeastFortyEightQuestions() {
        assertTrue(
            "Expected at least 48 questions, found ${questions.size}",
            questions.size >= 48,
        )
    }

    @Test
    fun coversAllEightDomains() {
        val domains = questions.map { it.domain }.toSet()
        assertEquals(8, domains.size)
        assertEquals(Domain.entries.toSet(), domains)
    }

    @Test
    fun hasUniqueIds() {
        val ids = questions.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun everyMultipleChoiceHasFourChoicesAndAValidAnswer() {
        val multipleChoice = questions.filter { it.type == QuestionType.MULTIPLE_CHOICE }
        assertTrue(multipleChoice.isNotEmpty())

        multipleChoice.forEach { question ->
            val choices = question.choices
            assertTrue("Question ${question.id} has no choices", choices != null)
            assertEquals("Question ${question.id} choice count", 4, choices!!.size)
            assertEquals(
                "Question ${question.id} labels",
                listOf("A", "B", "C", "D"),
                choices.map { it.label },
            )
            assertTrue(
                "Question ${question.id} correct answer not in choices",
                question.correctAnswer in choices.map { it.label },
            )
        }
    }

    @Test
    fun everyStudentResponseAnswerIsNumericOrFraction() {
        val studentResponse = questions.filter { it.type == QuestionType.STUDENT_RESPONSE }
        assertTrue(studentResponse.isNotEmpty())

        studentResponse.forEach { question ->
            assertTrue(
                "Question ${question.id} answer '${question.correctAnswer}' is not numeric",
                numericAnswer.matches(question.correctAnswer.trim()),
            )
        }
    }

    @Test
    fun eachSectionCoversEveryDifficulty() {
        Section.entries.forEach { section ->
            val difficulties = questions
                .filter { it.section == section }
                .map { it.difficulty }
                .toSet()
            assertEquals(
                "Section $section difficulties",
                Difficulty.entries.toSet(),
                difficulties,
            )
        }
    }

    @Test
    fun everyQuestionHasRequiredText() {
        questions.forEach { question ->
            assertTrue("Question ${question.id} prompt", question.prompt.isNotBlank())
            assertTrue("Question ${question.id} skill", question.skill.isNotBlank())
            assertTrue("Question ${question.id} explanation", question.explanation.isNotBlank())
            assertTrue("Question ${question.id} answer", question.correctAnswer.isNotBlank())
        }
    }

    @Test
    fun parseReportsTheQuestionIdOnBadData() {
        val malformed = """[{"id":"BAD-1","section":"NOT_A_SECTION"}]"""

        val error = runCatching { QuestionParser.parse(malformed) }.exceptionOrNull()

        assertTrue("Expected IllegalArgumentException", error is IllegalArgumentException)
        assertTrue(
            "Error should mention the question id, was: ${error?.message}",
            error?.message.orEmpty().contains("BAD-1"),
        )
    }
}
