package com.ronansat.mobile.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ronansat.mobile.R
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.data.remote.NetworkModule
import com.ronansat.mobile.domain.model.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies that the offline-first sync really writes both remote feeds into Room.
 * Syllabus: Ch11 Internet
 * Syllabus: Ch9 Persistence
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuestionRepositoryRefreshTest {

    private lateinit var db: RonanSatDatabase
    private lateinit var server: MockWebServer
    private lateinit var repository: QuestionRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, RonanSatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        repository = QuestionRepository(db.questionDao(), context, NetworkModule.questionApi(server.url("/").toString()), Dispatchers.Default)
    }

    @After
    fun tearDown() {
        db.close()
        server.shutdown()
    }

    @Test
    fun refreshFetchesBothFeedsInParallelAndInsertsRows() = runTest {
        server.enqueue(MockResponse().setBody(RW_JSON))
        server.enqueue(MockResponse().setBody(MATH_JSON))

        val outcome = repository.refreshFromNetwork()

        assertTrue(outcome is Result.Success)
        assertEquals(2, (outcome as Result.Success).value)
        assertEquals(2, db.questionDao().count())
        val ids = db.questionDao().observeAll().first().map { it.id }.toSet()
        assertEquals(setOf("RW-001", "M-001"), ids)
        assertEquals(2, server.requestCount)
        val paths = (0 until server.requestCount).map { server.takeRequest().path }.toSet()
        assertEquals(setOf("/questions_rw.json", "/questions_math.json"), paths)
    }

    @Test
    fun refreshMapsServerErrorToFriendlyFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setBody("[]"))

        val outcome = repository.refreshFromNetwork()

        assertTrue(outcome is Result.Failure)
        assertEquals(
            ApplicationProvider.getApplicationContext<android.content.Context>().getString(R.string.sync_error_server),
            (outcome as Result.Failure).error.message,
        )
        assertEquals(0, db.questionDao().count())
    }

    @Test
    fun refreshRejectsMalformedPayloadWithoutReplacingCachedRows() = runTest {
        repository.ensureSeeded()
        val before = db.questionDao().count()
        assertTrue(before > 0)
        server.enqueue(MockResponse().setBody(INVALID_JSON))
        server.enqueue(MockResponse().setBody("[]"))

        val outcome = repository.refreshFromNetwork()

        assertTrue(outcome is Result.Failure)
        assertEquals(
            ApplicationProvider.getApplicationContext<android.content.Context>().getString(R.string.sync_error_data),
            (outcome as Result.Failure).error.message,
        )
        assertEquals(before, db.questionDao().count())
    }

    private companion object {
        const val RW_JSON = """
            [{"id":"RW-001","section":"READING_WRITING","domain":"INFORMATION_AND_IDEAS",
              "skill":"Main idea","difficulty":"EASY","type":"MULTIPLE_CHOICE",
              "prompt":"What is the main idea?","correctAnswer":"A",
              "explanation":"Stated directly.","choices":[{"label":"A","text":"One idea"}]}]
        """
        const val MATH_JSON = """
            [{"id":"M-001","section":"MATH","domain":"ALGEBRA",
              "skill":"Equations","difficulty":"MEDIUM","type":"STUDENT_RESPONSE",
              "prompt":"Solve x + 1 = 3","correctAnswer":"2",
              "explanation":"Subtract one from both sides."}]
        """
        const val INVALID_JSON = """
            [{"id":"BAD-001","section":"NOT_A_SECTION","domain":"ALGEBRA",
              "skill":"Equations","difficulty":"EASY","type":"STUDENT_RESPONSE",
              "prompt":"Broken","correctAnswer":"2","explanation":"Broken"}]
        """
    }
}
