package com.ronansat.mobile.util

import android.util.Log
import com.ronansat.mobile.BuildConfig

/**
 * Thin Logcat wrapper with a stable tag; verbose levels are suppressed in release builds.
 * Syllabus: Ch4 Logcat
 */
object AppLogger {
    private const val TAG = "RonanSAT"

    fun d(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) log(Log.DEBUG, message, throwable)
    }

    fun i(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) log(Log.INFO, message, throwable)
    }

    fun w(message: String, throwable: Throwable? = null) {
        log(Log.WARN, message, throwable)
    }

    fun e(message: String, throwable: Throwable? = null) {
        log(Log.ERROR, message, throwable)
    }

    private fun log(priority: Int, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.println(priority, TAG, "$message\n${Log.getStackTraceString(throwable)}")
        } else {
            Log.println(priority, TAG, message)
        }
    }
}
