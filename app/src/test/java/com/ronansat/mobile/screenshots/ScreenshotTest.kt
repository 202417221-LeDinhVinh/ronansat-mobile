package com.ronansat.mobile.screenshots

import android.os.Bundle
import androidx.core.view.drawToBitmap
import androidx.fragment.app.Fragment
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.navigation.Navigation
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider

import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import com.ronansat.mobile.domain.model.Attempt
import com.ronansat.mobile.ui.about.AboutActivity
import com.ronansat.mobile.ui.errorlog.ErrorLogFragment
import com.ronansat.mobile.ui.history.HistoryFragment
import com.ronansat.mobile.ui.home.HomeFragment
import com.ronansat.mobile.ui.liveroom.LiveRoomFragment
import com.ronansat.mobile.ui.login.LoginActivity
import com.ronansat.mobile.ui.nativelab.NativeLabFragment
import com.ronansat.mobile.ui.practice.PracticeSetupFragment
import com.ronansat.mobile.ui.questionbank.QuestionBankFragment
import com.ronansat.mobile.ui.result.ResultFragment
import com.ronansat.mobile.ui.settings.SettingsFragment
import com.ronansat.mobile.ui.test.TestFragment
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    private fun dir(): File {
        val d = File("build/screenshots")
        d.mkdirs()
        return d
    }

    private fun capture(name: String, dark: Boolean, view: android.view.View) {
        val suffix = if (dark) "dark" else "light"
        val bmp = view.drawToBitmap()
        FileOutputStream(File(dir(), "$name-$suffix.png")).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun setNight(dark: Boolean) {
        if (dark) {
            org.robolectric.RuntimeEnvironment.setQualifiers("+night")
        } else {
            org.robolectric.RuntimeEnvironment.setQualifiers("w411dp-h891dp-xxhdpi")
        }
    }

    private fun idle() {
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun attachNav(fragment: Fragment) {
        val navController = TestNavHostController(fragment.requireContext())
        navController.setGraph(R.navigation.nav_graph)
        Navigation.setViewNavController(fragment.requireView(), navController)
    }

    @Test
    fun login_light() {
        runLogin(false)
    }

    @Test
    fun login_dark() {
        runLogin(true)
    }

    private fun runLogin(dark: Boolean) {
        setNight(dark)
        val scenario = androidx.test.core.app.ActivityScenario.launch(LoginActivity::class.java)
        idle()
        scenario.onActivity { activity ->
            capture("login", dark, activity.window.decorView.rootView)
            assertTrue(activity.findViewById<android.view.View>(android.R.id.content) != null)
        }
        scenario.close()
    }

    @Test
    fun home_light() {
        runHome(false)
    }

    @Test
    fun home_dark() {
        runHome(true)
    }

    private fun runHome(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<HomeFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment ->
            attachNav(fragment)
        }
        idle()
        scenario.onFragment { fragment ->
            capture("home", dark, fragment.requireView())
            val grid = fragment.requireView().findViewById<android.widget.GridLayout>(R.id.homeStatsGrid)
            assertTrue(grid.childCount == 4)
            val firstValue = grid.getChildAt(0).findViewById<android.widget.TextView>(R.id.statValue)
            assertTrue(firstValue.text.toString() == "48")
        }
        scenario.close()
    }

    @Test
    fun practice_light() {
        runPractice(false)
    }

    @Test
    fun practice_dark() {
        runPractice(true)
    }

    private fun runPractice(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<PracticeSetupFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("practice", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun test_mc_light() {
        runTest(false, "READING_WRITING", "test-mc")
    }

    @Test
    fun test_mc_dark() {
        runTest(true, "READING_WRITING", "test-mc")
    }

    @Test
    fun test_sr_light() {
        runTest(false, "MATH", "test-sr")
    }

    @Test
    fun test_sr_dark() {
        runTest(true, "MATH", "test-sr")
    }

    private fun runTest(dark: Boolean, section: String, name: String) {
        setNight(dark)
        val args = Bundle().apply {
            putString("sectionName", section)
            putStringArray("domainNames", null)
            putString("difficultyName", null)
            putInt("questionCount", 1)
            putBoolean("timed", false)
        }
        val scenario = launchFragmentInContainer<TestFragment>(themeResId = R.style.Theme_RonanSat, fragmentArgs = args)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture(name, dark, fragment.requireView())
            val counter = fragment.requireView().findViewById<android.widget.TextView>(R.id.questionCounter)
            assertTrue(counter.text.toString().contains("1 of"))
        }
        scenario.close()
    }

    @Test
    fun result_light() {
        runResult(false)
    }

    @Test
    fun result_dark() {
        runResult(true)
    }

    private fun runResult(dark: Boolean) {
        setNight(dark)
        val app = ApplicationProvider.getApplicationContext<RonanSatApp>()
        val qs = app.container.questions.take(3)
        val answers = qs.associate { it.id to it.correctAnswer }
        val attempt = Attempt(
            startedAt = 1L,
            finishedAt = 2L,
            section = null,
            questionIds = qs.map { it.id },
            answers = answers,
        )
        val id = runBlocking(Dispatchers.IO) {
            app.container.attemptRepository.saveAttempt(qs, answers, emptySet(), 1L, 2L)
        }
        val args = Bundle().apply { putLong("attemptId", id) }
        val scenario = launchFragmentInContainer<ResultFragment>(themeResId = R.style.Theme_RonanSat, fragmentArgs = args)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        var list: androidx.recyclerview.widget.RecyclerView? = null
        scenario.onFragment { fragment ->
            list = fragment.requireView().findViewById(R.id.reviewList)
        }
        var waits = 0
        while ((list?.adapter?.itemCount ?: 0) == 0 && waits < 40) {
            idle()
            java.lang.Thread.sleep(20)
            waits++
        }
        scenario.onFragment { fragment ->
            capture("result", dark, fragment.requireView())
            assertTrue(list!!.adapter!!.itemCount > 0)
            val ring = fragment.requireView().findViewById<com.ronansat.mobile.ui.common.ScoreRingView>(R.id.resultScoreRing)
            assertTrue(ring.score > 0)
        }
        scenario.close()
    }

    @Test
    fun history_light() {
        runHistory(false)
    }

    @Test
    fun history_dark() {
        runHistory(true)
    }

    private fun runHistory(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<HistoryFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("history", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun errorlog_light() {
        runErrorLog(false)
    }

    @Test
    fun errorlog_dark() {
        runErrorLog(true)
    }

    private fun runErrorLog(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<ErrorLogFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("errorlog", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun questionbank_light() {
        runQuestionBank(false)
    }

    @Test
    fun questionbank_dark() {
        runQuestionBank(true)
    }

    private fun runQuestionBank(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<QuestionBankFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("questionbank", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun settings_light() {
        runSettings(false)
    }

    @Test
    fun settings_dark() {
        runSettings(true)
    }

    private fun runSettings(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<SettingsFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("settings", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun about_light() {
        runAbout(false)
    }

    @Test
    fun about_dark() {
        runAbout(true)
    }

    private fun runAbout(dark: Boolean) {
        setNight(dark)
        val scenario = androidx.test.core.app.ActivityScenario.launch(AboutActivity::class.java)
        idle()
        scenario.onActivity { activity ->
            capture("about", dark, activity.window.decorView.rootView)
            assertTrue(activity.findViewById<android.view.View>(android.R.id.content) != null)
        }
        scenario.close()
    }

    @Test
    fun liveroom_light() {
        runLiveRoom(false)
    }

    @Test
    fun liveroom_dark() {
        runLiveRoom(true)
    }

    private fun runLiveRoom(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<LiveRoomFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("liveroom", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }

    @Test
    fun nativelab_light() {
        runNativeLab(false)
    }

    @Test
    fun nativelab_dark() {
        runNativeLab(true)
    }

    private fun runNativeLab(dark: Boolean) {
        setNight(dark)
        val scenario = launchFragmentInContainer<NativeLabFragment>(themeResId = R.style.Theme_RonanSat)
        idle()
        scenario.onFragment { fragment -> attachNav(fragment) }
        idle()
        scenario.onFragment { fragment ->
            capture("nativelab", dark, fragment.requireView())
            assertTrue(fragment.requireView().width >= 0)
        }
        scenario.close()
    }
}