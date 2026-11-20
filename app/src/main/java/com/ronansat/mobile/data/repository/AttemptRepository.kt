package com.ronansat.mobile.data.repository

import com.ronansat.mobile.data.local.db.AnswerRecordEntity
import com.ronansat.mobile.data.local.db.AttemptEntity
import com.ronansat.mobile.data.local.db.AttemptWithAnswers
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.domain.model.Attempt
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import androidx.room.withTransaction
import kotlinx.coroutines.withContext

/**
 * Repository for saving and loading attempts.
 * Syllabus: Ch9 Persistence
 */
open class AttemptRepository(
    private val database: RonanSatDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val attemptDao = database.attemptDao()
    private val answerDao = database.answerRecordDao()

    open suspend fun saveAttempt(
        questions: List<Question>,
        answers: Map<String, String>,
        flags: Set<String>,
        startedAt: Long,
        finishedAt: Long,
    ): Long = withContext(ioDispatcher) {
        val report = ScoreCalculator.score(questions, answers)
        val sectionName = if (questions.map { it.section }.distinct().size == 1) questions.first().section.name else null
        var attemptId = 0L
        database.withTransaction {
            attemptId = attemptDao.insert(
                AttemptEntity(
                    startedAt = startedAt,
                    finishedAt = finishedAt,
                    sectionName = sectionName,
                    rwScaled = report.rwScaled,
                    mathScaled = report.mathScaled,
                    total = report.total,
                    correctCount = report.correctCount,
                    totalCount = report.totalCount,
                    durationMs = finishedAt - startedAt,
                )
            )
            val records = questions.map { q ->
                AnswerRecordEntity(
                    attemptId = attemptId,
                    questionId = q.id,
                    answer = answers[q.id],
                    correct = q.isCorrect(answers[q.id]),
                    flagged = flags.contains(q.id),
                )
            }
            answerDao.insertAll(records)
        }
        attemptId
    }

    suspend fun getWithAnswers(id: Long): AttemptWithAnswers? = withContext(ioDispatcher) {
        attemptDao.getWithAnswers(id)
    }

    suspend fun getById(id: Long): Attempt? = withContext(ioDispatcher) {
        val withAnswers = attemptDao.getWithAnswers(id) ?: return@withContext null
        toDomain(withAnswers)
    }

    suspend fun delete(id: Long) = withContext(ioDispatcher) {
        val entity = attemptDao.getWithAnswers(id)?.attempt ?: return@withContext
        attemptDao.delete(entity)
    }

    suspend fun deleteAll() = withContext(ioDispatcher) {
        attemptDao.deleteAll()
    }

    suspend fun restore(attempt: AttemptEntity, records: List<AnswerRecordEntity>) = withContext(ioDispatcher) {
        database.withTransaction {
            val newId = attemptDao.insert(attempt.copy(id = 0))
            answerDao.insertAll(records.map { it.copy(id = 0, attemptId = newId) })
        }
    }

    fun observeAll() = attemptDao.observeAll()

    fun observeWithAnswers(id: Long) = attemptDao.observeWithAnswers(id)

    private fun toDomain(withAnswers: AttemptWithAnswers): Attempt = Attempt(
        id = withAnswers.attempt.id,
        startedAt = withAnswers.attempt.startedAt,
        finishedAt = withAnswers.attempt.finishedAt,
        section = withAnswers.attempt.section,
        questionIds = withAnswers.answers.map { it.questionId },
        answers = withAnswers.answers.associate { it.questionId to (it.answer ?: "") },
    )
}
