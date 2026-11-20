package com.ronansat.mobile.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.ronanSatDataStore: DataStore<Preferences> by preferencesDataStore(name = "ronansat_session")

/**
 * Persists the local-only profile and screen preferences using DataStore.
 * Syllabus: Ch9 Persistence
 */
interface SessionStore {
    val displayName: Flow<String?>
    val email: Flow<String?>
    val rememberMe: Flow<Boolean>
    val darkMode: Flow<Boolean>
    val showTimer: Flow<Boolean>
    val dailyGoalMinutes: Flow<Int>
    val liveNotifications: Flow<Boolean>

    suspend fun save(displayName: String, email: String, rememberMe: Boolean)
    suspend fun setDarkMode(value: Boolean)
    suspend fun setShowTimer(value: Boolean)
    suspend fun setDailyGoalMinutes(value: Int)
    suspend fun setLiveNotifications(value: Boolean)
    suspend fun clear()
}

/**
 * DataStore-backed [SessionStore].
 * Syllabus: Ch9 Persistence
 */
class DataStoreSessionStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SessionStore {

    private val store = context.applicationContext.ronanSatDataStore

    override val displayName: Flow<String?> = store.data.map { it[KEY_NAME] }
    override val email: Flow<String?> = store.data.map { it[KEY_EMAIL] }
    override val rememberMe: Flow<Boolean> = store.data.map { it[KEY_REMEMBER] ?: false }
    override val darkMode: Flow<Boolean> = store.data.map { it[KEY_DARK_MODE] ?: false }
    override val showTimer: Flow<Boolean> = store.data.map { it[KEY_SHOW_TIMER] ?: true }
    override val dailyGoalMinutes: Flow<Int> = store.data.map { it[KEY_DAILY_GOAL] ?: DEFAULT_DAILY_GOAL_MINUTES }
    override val liveNotifications: Flow<Boolean> = store.data.map { it[KEY_LIVE_NOTIFICATIONS] ?: true }

    override suspend fun save(displayName: String, email: String, rememberMe: Boolean) {
        withContext(ioDispatcher) {
            store.edit { prefs ->
                prefs[KEY_NAME] = displayName
                prefs[KEY_EMAIL] = email
                prefs[KEY_REMEMBER] = rememberMe
            }
        }
    }

    override suspend fun setDarkMode(value: Boolean) {
        withContext(ioDispatcher) { store.edit { it[KEY_DARK_MODE] = value } }
    }

    override suspend fun setShowTimer(value: Boolean) {
        withContext(ioDispatcher) { store.edit { it[KEY_SHOW_TIMER] = value } }
    }

    override suspend fun setDailyGoalMinutes(value: Int) {
        withContext(ioDispatcher) { store.edit { it[KEY_DAILY_GOAL] = value } }
    }

    override suspend fun setLiveNotifications(value: Boolean) {
        withContext(ioDispatcher) { store.edit { it[KEY_LIVE_NOTIFICATIONS] = value } }
    }

    override suspend fun clear() {
        withContext(ioDispatcher) { store.edit { it.clear() } }
    }

    companion object {
        private val KEY_NAME = stringPreferencesKey("display_name")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_REMEMBER = booleanPreferencesKey("remember_me")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val KEY_SHOW_TIMER = booleanPreferencesKey("show_timer")
        private val KEY_DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        private val KEY_LIVE_NOTIFICATIONS = booleanPreferencesKey("live_notifications")
        private const val DEFAULT_DAILY_GOAL_MINUTES = 30
    }
}
