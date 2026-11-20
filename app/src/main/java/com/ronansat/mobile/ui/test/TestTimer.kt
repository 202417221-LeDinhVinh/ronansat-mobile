package com.ronansat.mobile.ui.test

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.ronansat.mobile.util.AppLogger

/**
 * Countdown timer that pauses while the host lifecycle is stopped and resumes when it restarts.
 *
 * Syllabus: Ch7 Lifecycles
 */
class TestTimer(
    private val totalSeconds: Int,
    private val onTick: (Int) -> Unit = {},
    private val onFinish: () -> Unit = {},
) : DefaultLifecycleObserver {

    constructor(totalSeconds: Int, onFinish: () -> Unit) : this(totalSeconds, {}, onFinish)

    /** Seconds remaining on the countdown. */
    var remainingSeconds: Int = totalSeconds
        private set

    /** True while the countdown is actively running. */
    var isRunning: Boolean = false
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var runnable: Runnable? = null
    private var started = false

    override fun onStart(owner: LifecycleOwner) {
        if (!started) {
            started = true
            remainingSeconds = totalSeconds
        }
        resume()
        AppLogger.d("TestTimer.onStart remaining=$remainingSeconds")
    }

    override fun onStop(owner: LifecycleOwner) {
        pause()
        AppLogger.d("TestTimer.onStop remaining=$remainingSeconds")
    }

    /** Starts or resumes the countdown. */
    fun start() {
        if (started) return
        started = true
        remainingSeconds = totalSeconds
        resume()
    }

    /** Pauses the countdown without resetting it. */
    fun pause() {
        isRunning = false
        runnable?.let { handler.removeCallbacks(it) }
    }

    /** Resumes a paused countdown. */
    fun resume() {
        if (isRunning) return
        if (remainingSeconds <= 0) return
        isRunning = true
        scheduleTick()
    }

    /** Cancels the countdown and resets the remaining time. */
    fun cancel() {
        pause()
        started = false
        remainingSeconds = totalSeconds
    }

    private fun scheduleTick() {
        val task = object : Runnable {
            override fun run() {
                if (!isRunning) return
                remainingSeconds -= 1
                onTick(remainingSeconds)
                if (remainingSeconds <= 0) {
                    isRunning = false
                    AppLogger.d("TestTimer finished")
                    onFinish()
                } else {
                    handler.postDelayed(this, TICK_DELAY_MS)
                }
            }
        }
        runnable = task
        handler.postDelayed(task, TICK_DELAY_MS)
    }

    private companion object {
        const val TICK_DELAY_MS = 1000L
    }
}
