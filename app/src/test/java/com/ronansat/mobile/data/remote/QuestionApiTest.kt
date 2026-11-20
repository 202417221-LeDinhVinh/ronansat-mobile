package com.ronansat.mobile.data.remote

import com.ronansat.mobile.domain.model.Result
import com.ronansat.mobile.domain.model.resultOf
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
import retrofit2.HttpException

/**
 * Exercises the real Retrofit/Moshi/OkHttp stack against MockWebServer.
 * Syllabus: Ch11 Internet
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuestionApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: QuestionApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = NetworkModule.questionApi(server.url("/").toString())
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun parsesSamplePayloadAndRequestsTheReadingPath() = runTest {
        server.enqueue(MockResponse().setBody(SAMPLE))

        val questions = api.questionsRw()

        assertEquals(1, questions.size)
        val first = questions.first()
        assertEquals("RW-001", first.id)
        assertEquals("READING_WRITING", first.section)
        assertEquals("INFORMATION_AND_IDEAS", first.domain)
        assertEquals("What is the main idea?", first.prompt)
        assertEquals("A", first.correctAnswer)
        assertEquals(2, first.choices!!.size)
        assertEquals("One idea", first.choices!!.first().text)
        assertEquals("EASY", first.difficulty)
        assertEquals("MULTIPLE_CHOICE", first.type)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/questions_rw.json", request.path)
    }

    @Test
    fun mathEndpointRequestsItsOwnPath() = runTest {
        server.enqueue(MockResponse().setBody("[]"))
        assertTrue(api.questionsMath().isEmpty())
        assertEquals("/questions_math.json", server.takeRequest().path)
    }

    @Test
    fun http500MapsToFailure() {
        server.enqueue(MockResponse().setResponseCode(500))

        val outcome = resultOf { kotlinx.coroutines.runBlocking { api.questionsRw() } }

        assertTrue(outcome is Result.Failure)
        val error = (outcome as Result.Failure).error
        assertTrue(error is HttpException)
        assertEquals(500, (error as HttpException).code())
    }

    private companion object {
        const val SAMPLE = """
            [
              {
                "id": "RW-001",
                "section": "READING_WRITING",
                "domain": "INFORMATION_AND_IDEAS",
                "skill": "Main idea",
                "difficulty": "EASY",
                "type": "MULTIPLE_CHOICE",
                "prompt": "What is the main idea?",
                "choices": [
                  {"label": "A", "text": "One idea"},
                  {"label": "B", "text": "Another"}
                ],
                "correctAnswer": "A",
                "explanation": "The passage states this directly."
              }
            ]
        """
    }
}
