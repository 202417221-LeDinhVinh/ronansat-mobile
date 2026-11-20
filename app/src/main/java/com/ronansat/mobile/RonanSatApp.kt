package com.ronansat.mobile

import android.content.Context
import android.app.Application
import com.ronansat.mobile.data.local.QuestionParser
import com.ronansat.mobile.data.local.SessionStore
import com.ronansat.mobile.data.local.db.RonanSatDatabase
import com.ronansat.mobile.data.local.prefs.UserPreferences
import com.ronansat.mobile.data.repository.AttemptRepository
import com.ronansat.mobile.data.repository.QuestionRepository
import com.ronansat.mobile.data.repository.StatsRepository
import com.ronansat.mobile.domain.model.Question
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Application entry point for RonanSAT Mobile.
 * Syllabus: Ch4 App structure
 */
fun isRobolectricEnvironment(): Boolean = try {
    Class.forName("org.robolectric.RuntimeEnvironment")
    true
} catch (_: ClassNotFoundException) {
    false
}

class RonanSatApp : Application() {
    val container: AppContainer by lazy {
        val isRobolectric = isRobolectricEnvironment()
        val dispatcher = if (isRobolectric) kotlinx.coroutines.Dispatchers.Unconfined else kotlinx.coroutines.Dispatchers.IO
        AppContainer(this, ioDispatcher = dispatcher, allowMainThreadQueries = isRobolectric)
    }
}

/**
 * Manual dependency injection container shared by activities and fragments.
 * Syllabus: Ch4 App structure
 * Syllabus: Ch9 Persistence
 */
class AppContainer(
    private val appContext: Context,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    allowMainThreadQueries: Boolean = false,
) {
    val database: RonanSatDatabase by lazy { RonanSatDatabase.getInstance(appContext, allowMainThreadQueries) }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext, ioDispatcher) }

    val session: SessionStore by lazy { userPreferences }

    val questionRepository: QuestionRepository by lazy {
        QuestionRepository(database.questionDao(), appContext, ioDispatcher)
    }

    val attemptRepository: AttemptRepository by lazy {
        AttemptRepository(database, ioDispatcher)
    }

    val statsRepository: StatsRepository by lazy {
        StatsRepository(database, ioDispatcher)
    }

    /** Bundled question bank, parsed/seeded once. */
    val questions: List<Question> by lazy {
        if (isRobolectricEnvironment()) {
            QuestionParser.loadFromAssets(appContext)
        } else {
            runBlocking(ioDispatcher) {
                questionRepository.ensureSeeded()
                questionRepository.all()
            }
        }
    }
}
