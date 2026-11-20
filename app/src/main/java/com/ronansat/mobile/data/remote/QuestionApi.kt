package com.ronansat.mobile.data.remote

import retrofit2.http.GET

/**
 * Retrofit declarations for the two bundled question feeds served over HTTPS.
 * Paths are relative to [BuildConfig.QUESTIONS_BASE_URL][com.ronansat.mobile.BuildConfig.QUESTIONS_BASE_URL].
 * Syllabus: Ch11 Internet
 */
interface QuestionApi {

    @GET("questions_rw.json")
    suspend fun questionsRw(): List<QuestionDto>

    @GET("questions_math.json")
    suspend fun questionsMath(): List<QuestionDto>
}
