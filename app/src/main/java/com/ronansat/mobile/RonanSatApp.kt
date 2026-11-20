package com.ronansat.mobile

import android.app.Application
import android.content.Context
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.data.local.QuestionParser
import com.ronansat.mobile.data.local.SessionStore
import com.ronansat.mobile.data.local.SharedPrefsSessionStore
import com.ronansat.mobile.domain.model.Question

/**
 * Application entry point for RonanSAT Mobile.
 * Syllabus: Ch4 App structure
 */
class RonanSatApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/**
 * Manual dependency injection container shared by activities and fragments.
 * Syllabus: Ch4 App structure
 */
class AppContainer(private val appContext: Context) {

    /** Bundled question bank, parsed once from the assets. */
    val questions: List<Question> by lazy { QuestionParser.loadFromAssets(appContext) }

    /** Local profile and screen preferences. */
    val session: SessionStore by lazy { SharedPrefsSessionStore(appContext) }

    /** Phase 2 in-memory attempt history. */
    val attemptStore: AttemptStore by lazy { AttemptStore }
}
