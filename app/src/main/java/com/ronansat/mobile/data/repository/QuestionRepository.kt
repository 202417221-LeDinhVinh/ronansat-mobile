package com.ronansat.mobile.data.repository

import android.content.Context
import com.ronansat.mobile.R
import com.ronansat.mobile.data.local.QuestionParser
import com.ronansat.mobile.data.local.db.QuestionDao
import com.ronansat.mobile.data.local.db.QuestionEntity
import com.ronansat.mobile.data.remote.QuestionApi
import com.ronansat.mobile.data.remote.SyncException
import com.ronansat.mobile.data.remote.toEntity
import com.ronansat.mobile.data.remote.validate
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Result
import com.ronansat.mobile.domain.model.resultOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * Repository over the question bank. Room is the single source of truth for the UI; the network is
 * only ever used to refresh the cached rows.
 * Syllabus: Ch9 Persistence
 * Syllabus: Ch11 Internet
 */
class QuestionRepository(
    private val questionDao: QuestionDao,
    private val appContext: Context,
    private val api: QuestionApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    val questions: Flow<List<Question>> = questionDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    /** Localised success copy for the sync Snackbar. Syllabus: Ch11 Internet */
    fun syncSuccessMessage(count: Int): String = appContext.getString(R.string.sync_updated, count)

    /** Localised fallback copy for a failure without a message. Syllabus: Ch11 Internet */
    fun genericSyncMessage(): String = appContext.getString(R.string.sync_error_generic)

    suspend fun ensureSeeded() = withContext(ioDispatcher) {
        if (questionDao.count() == 0) {
            val parsed = QuestionParser.loadFromAssets(appContext)
            questionDao.insertAll(parsed.map { QuestionEntity.fromDomain(it) })
        }
    }

    /**
     * Fetches both question feeds in parallel, validates them and upserts the rows into Room.
     * Any network or data error becomes a friendly [Result.Failure] instead of reaching the UI.
     * Syllabus: Ch11 Internet
     */
    suspend fun refreshFromNetwork(): Result<Int> = withContext(ioDispatcher) {
        try {
            val rw = async { resultOf { api.questionsRw() } }
            val math = async { resultOf { api.questionsMath() } }
            val rwResult = rw.await()
            val mathResult = math.await()
            val apiFailure = listOf(rwResult, mathResult).firstOrNull { it is Result.Failure } as? Result.Failure
            if (apiFailure != null) return@withContext failureFor(apiFailure.error)

            val remote = (rwResult as Result.Success<List<com.ronansat.mobile.data.remote.QuestionDto>>).value +
                (mathResult as Result.Success<List<com.ronansat.mobile.data.remote.QuestionDto>>).value
            if (remote.isEmpty()) return@withContext failureFor(IllegalArgumentException("Empty payload"))
            remote.forEach { it.validate() }
            val entities = remote.map { it.toEntity() }
            questionDao.insertAll(entities)
            Result.Success(entities.size)
        } catch (error: Exception) {
            failureFor(error)
        }
    }

    /** Maps any sync error to a stable, localised [Result.Failure]. Syllabus: Ch11 Internet */
    private fun failureFor(error: Throwable): Result<Int> = when (error) {
        is HttpException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_server), error))
        is IOException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_network), error))
        is IllegalArgumentException -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_data), error))
        else -> Result.Failure(SyncException(appContext.getString(R.string.sync_error_network), error))
    }

    suspend fun pickForPractice(
        section: com.ronansat.mobile.domain.model.Section?,
        domains: Set<com.ronansat.mobile.domain.model.Domain>,
        difficulty: com.ronansat.mobile.domain.model.Difficulty?,
        count: Int,
    ): List<Question> = withContext(ioDispatcher) {
        ensureSeeded()
        val sectionName = section?.name
        val domainNames = if (domains.isEmpty()) emptyList() else domains.map { it.name }
        val entities = questionDao.filter(
            section = sectionName,
            domains = domainNames,
            domainsEmpty = if (domains.isEmpty()) 1 else 0,
            difficulty = difficulty?.name,
        )
        entities.map { it.toDomain() }.shuffled().take(count)
    }

    suspend fun all(): List<Question> = withContext(ioDispatcher) {
        ensureSeeded()
        questions.first()
    }
}
