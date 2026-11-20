package com.ronansat.mobile.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionTest {

    private fun multipleChoice(correctAnswer: String = "B"): Question = Question(
        id = "RW-001",
        section = Section.READING_WRITING,
        domain = Domain.INFORMATION_AND_IDEAS,
        skill = "Central Ideas and Details",
        difficulty = Difficulty.EASY,
        type = QuestionType.MULTIPLE_CHOICE,
        prompt = "Prompt",
        correctAnswer = correctAnswer,
        explanation = "Explanation",
        choices = listOf(
            AnswerChoice("A", "First"),
            AnswerChoice("B", "Second"),
            AnswerChoice("C", "Third"),
            AnswerChoice("D", "Fourth"),
        ),
    )

    private fun studentResponse(correctAnswer: String): Question = Question(
        id = "M-001",
        section = Section.MATH,
        domain = Domain.ALGEBRA,
        skill = "Linear equations",
        difficulty = Difficulty.EASY,
        type = QuestionType.STUDENT_RESPONSE,
        prompt = "Prompt",
        correctAnswer = correctAnswer,
        explanation = "Explanation",
    )

    @Test
    fun multipleChoiceComparesLabelsCaseInsensitively() {
        val question = multipleChoice(correctAnswer = "B")

        assertTrue(question.isCorrect("B"))
        assertTrue(question.isCorrect("b"))
        assertTrue(question.isCorrect("  b  "))
        assertFalse(question.isCorrect("A"))
        assertFalse(question.isCorrect("C"))
    }

    @Test
    fun studentResponseAcceptsFractionAndDecimalEquivalents() {
        val question = studentResponse(correctAnswer = "2/3")

        assertTrue(question.isCorrect("2/3"))
        assertTrue(question.isCorrect("0.6666"))
        assertTrue(question.isCorrect("0.6667"))
        assertTrue(question.isCorrect(".6667"))
        assertFalse(question.isCorrect("0.5"))
        assertFalse(question.isCorrect("3/2"))
    }

    @Test
    fun studentResponseMatchesWhenCorrectAnswerIsDecimal() {
        val question = studentResponse(correctAnswer = "0.6667")

        assertTrue(question.isCorrect("2/3"))
        assertTrue(question.isCorrect("0.6666"))
        assertTrue(question.isCorrect("0.667"))
    }

    @Test
    fun blankAnswersAreIncorrect() {
        val multipleChoiceQuestion = multipleChoice()
        val studentResponseQuestion = studentResponse(correctAnswer = "12")

        assertFalse(multipleChoiceQuestion.isCorrect(null))
        assertFalse(multipleChoiceQuestion.isCorrect(""))
        assertFalse(multipleChoiceQuestion.isCorrect("   "))
        assertFalse(studentResponseQuestion.isCorrect(null))
        assertFalse(studentResponseQuestion.isCorrect(""))
        assertFalse(studentResponseQuestion.isCorrect("   "))
    }

    @Test
    fun nonNumericStudentResponseIsIncorrect() {
        val question = studentResponse(correctAnswer = "12")

        assertFalse(question.isCorrect("twelve"))
        assertFalse(question.isCorrect("12x"))
        assertTrue(question.isCorrect("12.0"))
    }
}
