package com.ronansat.mobile.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.domain.model.Domain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttemptDaoTest {

    private lateinit var db: RonanSatDatabase
    private lateinit var attempts: AttemptDao
    private lateinit var answers: AnswerRecordDao
    private lateinit var questions: QuestionDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        attempts = db.attemptDao()
        answers = db.answerRecordDao()
        questions = db.questionDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun seedQuestion(id: String, domain: Domain) {
        questions.insertAll(
            listOf(
                QuestionEntity.fromDomain(
                    com.ronansat.mobile.domain.model.Question(
                        id = id,
                        section = domain.section,
                        domain = domain,
                        skill = "skill",
                        difficulty = com.ronansat.mobile.domain.model.Difficulty.EASY,
                        type = com.ronansat.mobile.domain.model.QuestionType.MULTIPLE_CHOICE,
                        prompt = "Prompt $id",
                        correctAnswer = "A",
                        explanation = "Explanation",
                    )
                )
            )
        )
    }

    private suspend fun insertAttempt(total: Int): Long = attempts.insert(
        AttemptEntity(startedAt = 100, finishedAt = 200, total = total, correctCount = 1, totalCount = 2)
    )

    @Test
    fun insertAttemptWithAnswersLoadsTheRelation() = runTest {
        seedQuestion("q1", Domain.ALGEBRA)
        val id = insertAttempt(1100)
        answers.insertAll(
            listOf(
                AnswerRecordEntity(attemptId = id, questionId = "q1", answer = "A", correct = true, flagged = false),
                AnswerRecordEntity(attemptId = id, questionId = "q1", answer = "B", correct = false, flagged = true),
            )
        )
        val loaded = attempts.getWithAnswers(id)!!
        assertEquals(2, loaded.answers.size)
        assertEquals(1, attempts.count())
        assertEquals(id, attempts.observeAll().first().single().id)
    }

    @Test
    fun observeWithAnswersEmitsUpdatedRelation() = runTest {
        seedQuestion("q2", Domain.ADVANCED_MATH)
        val id = insertAttempt(1200)
        val empty = attempts.observeWithAnswers(id).first { it != null }
        assertTrue(empty!!.answers.isEmpty())

        answers.insertAll(listOf(AnswerRecordEntity(attemptId = id, questionId = "q2", answer = "B", correct = false, flagged = true)))
        val withAnswer = attempts.observeWithAnswers(id).first { it!!.answers.isNotEmpty() }
        assertEquals("q2", withAnswer!!.answers.single().questionId)
    }

    @Test
    fun deletingAttemptCascadesToItsAnswerRecords() = runTest {
        seedQuestion("q1", Domain.ALGEBRA)
        val id = insertAttempt(1300)
        answers.insertAll(listOf(AnswerRecordEntity(attemptId = id, questionId = "q1", answer = "B", correct = false, flagged = false)))
        assertEquals(1, answers.observeWrongAnswers().first().size)

        attempts.delete(attempts.getWithAnswers(id)!!.attempt)
        assertEquals(0, attempts.count())
        assertTrue(answers.observeWrongAnswers().first().isEmpty())
    }

    @Test
    fun bestTotalReturnsTheHighestScore() = runTest {
        insertAttempt(900)
        val bestId = insertAttempt(1500)
        insertAttempt(1200)
        assertEquals(1500, attempts.bestTotal())
        assertEquals(bestId, attempts.observeAll().first().first { it.total == 1500 }.id)
    }

    @Test
    fun observeWrongAnswersJoinsQuestionDetails() = runTest {
        seedQuestion("q7", Domain.GEOMETRY_AND_TRIGONOMETRY)
        val id = insertAttempt(800)
        answers.insertAll(
            listOf(
                AnswerRecordEntity(attemptId = id, questionId = "q7", answer = "B", correct = false, flagged = true),
                AnswerRecordEntity(attemptId = id, questionId = "q7", answer = "A", correct = true, flagged = false),
            )
        )
        val wrong = answers.observeWrongAnswers().first()
        assertEquals(1, wrong.size)
        assertEquals("q7", wrong.single().questionId)
        assertTrue(wrong.single().prompt.contains("q7"))
        assertEquals("GEOMETRY_AND_TRIGONOMETRY", wrong.single().domain)

        attempts.deleteAll()
        assertEquals(0, attempts.count())
    }
}
