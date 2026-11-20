package com.ronansat.mobile.data.local

import android.content.Context

/**
 * Persists the local-only profile and screen preferences.
 *
 * Phase 2 stores values in [android.content.SharedPreferences]; phase 3 swaps the implementation
 * for DataStore behind this same interface.
 * Syllabus: Ch9 Persistence
 */
interface SessionStore {

    /** Display name saved at login, or null when nobody signed in yet. */
    var displayName: String?

    /** Email saved at login, or null when nobody signed in yet. */
    var email: String?

    /** Whether the student asked to be remembered. */
    var rememberMe: Boolean

    /** Dark mode preference. */
    var darkMode: Boolean

    /** Whether the test screen shows its countdown timer. */
    var showTimer: Boolean

    /** Daily goal in minutes. */
    var dailyGoalMinutes: Int

    /** Saves a completed login form. */
    fun save(displayName: String, email: String, rememberMe: Boolean)

    /** Clears the profile and every preference. */
    fun clear()
}

/**
 * SharedPreferences-backed [SessionStore] used until phase 3.
 * Syllabus: Ch9 Persistence
 */
class SharedPrefsSessionStore(context: Context) : SessionStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var displayName: String?
        get() = prefs.getString(KEY_NAME, null)
        set(value) = prefs.edit().putString(KEY_NAME, value).apply()

    override var email: String?
        get() = prefs.getString(KEY_EMAIL, null)
        set(value) = prefs.edit().putString(KEY_EMAIL, value).apply()

    override var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER, false)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER, value).apply()

    override var darkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    override var showTimer: Boolean
        get() = prefs.getBoolean(KEY_SHOW_TIMER, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_TIMER, value).apply()

    override var dailyGoalMinutes: Int
        get() = prefs.getInt(KEY_DAILY_GOAL, DEFAULT_DAILY_GOAL_MINUTES)
        set(value) = prefs.edit().putInt(KEY_DAILY_GOAL, value).apply()

    override fun save(displayName: String, email: String, rememberMe: Boolean) {
        prefs.edit()
            .putString(KEY_NAME, displayName)
            .putString(KEY_EMAIL, email)
            .putBoolean(KEY_REMEMBER, rememberMe)
            .apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "ronansat_session"
        const val KEY_NAME = "display_name"
        const val KEY_EMAIL = "email"
        const val KEY_REMEMBER = "remember_me"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_SHOW_TIMER = "show_timer"
        const val KEY_DAILY_GOAL = "daily_goal_minutes"
        const val DEFAULT_DAILY_GOAL_MINUTES = 30
    }
}
