package com.ronansat.mobile.data.remote

import com.ronansat.mobile.BuildConfig
import com.ronansat.mobile.util.AppLogger
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Builds the Retrofit/OkHttp stack: BASIC request logging in debug builds only and 15-second
 * timeouts on every phase of the call.
 * Syllabus: Ch11 Internet
 */
object NetworkModule {

    private const val TIMEOUT_SECONDS = 15L

    fun questionApi(baseUrl: String = BuildConfig.QUESTIONS_BASE_URL): QuestionApi {
        val logging = HttpLoggingInterceptor { message -> AppLogger.d(message) }.apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
            .build()
            .create(QuestionApi::class.java)
    }
}
