package com.ronansat.mobile.ui.common

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ronansat.mobile.util.AppLogger

/**
 * Base activity that logs every lifecycle callback through [AppLogger] and the in-memory
 * [LifecycleEventLog].
 * Syllabus: Ch7 Lifecycles
 */
abstract class LifecycleLoggingActivity : AppCompatActivity() {

    protected open val logName: String
        get() = javaClass.simpleName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        log("onCreate")
    }

    override fun onStart() {
        super.onStart()
        log("onStart")
    }

    override fun onResume() {
        super.onResume()
        log("onResume")
    }

    override fun onPause() {
        super.onPause()
        log("onPause")
    }

    override fun onStop() {
        super.onStop()
        log("onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        log("onDestroy")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        log("onSaveInstanceState")
    }

    private fun log(callback: String) {
        val entry = "$logName.$callback"
        AppLogger.d(entry)
        LifecycleEventLog.record(entry)
    }
}
