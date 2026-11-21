package com.ronansat.mobile.ui.test

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TestTimerTest {

    @Test
    fun finishesWhenTimeRunsOut() {
        val owner = TestLifecycleOwner()
        var finished = false
        val timer = TestTimer(1) { finished = true }
        owner.lifecycle.addObserver(timer)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        shadowOf(android.os.Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS)
        assertTrue(finished)
    }

    @Test
    fun pausesOnStopAndResumesOnStart() {
        val owner = TestLifecycleOwner()
        val ticks = mutableListOf<Int>()
        val timer = TestTimer(5, onTick = { ticks += it }, onFinish = {})
        owner.lifecycle.addObserver(timer)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        val remainingAfterStop = timer.remainingSeconds
        shadowOf(android.os.Looper.getMainLooper()).idleFor(3, TimeUnit.SECONDS)
        // should not have advanced while stopped
        assertTrue(timer.remainingSeconds >= remainingAfterStop - 1)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        assertTrue(ticks.isNotEmpty())
    }

    @Test
    fun startsFromInitialSeconds() {
        val owner = TestLifecycleOwner()
        val ticks = mutableListOf<Int>()
        val timer = TestTimer(
            totalSeconds = 100,
            onTick = { ticks += it },
            onFinish = {},
            initialSeconds = 30,
        )
        owner.lifecycle.addObserver(timer)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        assertEquals(30, timer.remainingSeconds)
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        assertEquals(29, ticks.first())
        assertEquals(29, timer.remainingSeconds)
    }

    @Test
    fun onStartAfterStopDoesNotResetTheCountdown() {
        val owner = TestLifecycleOwner()
        val timer = TestTimer(totalSeconds = 100, initialSeconds = 30)
        owner.lifecycle.addObserver(timer)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        val remainingAfterStop = timer.remainingSeconds
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        assertEquals(remainingAfterStop, timer.remainingSeconds)
    }
}
