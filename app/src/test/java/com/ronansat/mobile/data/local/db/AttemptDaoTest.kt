package com.ronansat.mobile.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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

    private suspend fun seedQuestion(id: String, domain: com.ronansat.mobile.domain.model.Domain) {
        questions.insertAll(
            listOf(
                QuestionEntity.fromDomain(
                    com.ronansat.mobile.domain.model.Question(
                        id = id,
                        section = com.ronansat.mobile.domain.model.Section.MATH,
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

    @Test
    fun insertRelationCascadeAndAggregates() = runTest {
        seedQuestion("q1", com.ronansat.mobile.domain.model.Domain.ALGEBRA)
        seedQuestion("q2", com.ronansat.mobile.domain.model.Domain.ADVANCED_MATH)

        val id = attempts.insert(
            AttemptEntity(startedAt = 100, finishedAt = 200, total = 1300, correctCount = 2, totalCount = 2)
        )
        answers.insertAll(
            listOf(
                AnswerRecordEntity(attemptId = id, questionId = "q1", answer = "A", correct = true, flagged = false),
                AnswerRecordEntity(attemptId = id, questionId = "q2", answer = "B", correct = false, flagged = true),
            )
        )

        val loaded = attempts.getWithAnswers(id)!!
        assertEquals(2, loaded.answers.size)
        assertEquals(2, attempts.observeWithAnswers(id).first { it != null }!!.answers.size)
        assertEquals(1300, attempts.bestTotal())
        assertEquals(1, attempts.count())
        assertEquals(id, attempts.observeAll().first().single().id)

        val wrong = answers.observeWrongAnswers().first()
        assertEquals(1, wrong.size)
        assertEquals("q2", wrong.first().questionId)
        assertTrue(wrong.first().prompt.contains("q2"))

        attempts.delete(loaded.attempt)
        assertTrue(answers.observeWrongAnswers().first().isEmpty())
        assertEquals(0, attempts.count())
    }
}
