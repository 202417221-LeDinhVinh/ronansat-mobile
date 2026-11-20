package com.ronansat.mobile.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.core.view.GravityCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupWithNavController
import com.ronansat.mobile.AppContainer
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.ActivityMainBinding
import com.ronansat.mobile.domain.model.Attempt
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.about.AboutActivity
import com.ronansat.mobile.ui.common.LifecycleLoggingActivity
import com.ronansat.mobile.ui.login.LoginActivity

/**
 * Main shell: drawer, app bar, bottom navigation and the NavHostFragment.
 *
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 */
class MainActivity : LifecycleLoggingActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHostFragment.navController

        appBarConfiguration = AppBarConfiguration.Builder(
            setOf(
                R.id.homeFragment,
                R.id.practiceSetupFragment,
                R.id.historyFragment,
                R.id.errorLogFragment,
            )
        ).setDrawerLayout(binding.drawerLayout).build()
        binding.toolbar.setupWithNavController(navController, appBarConfiguration)
        binding.bottomNav.setupWithNavController(navController)

        setupDrawerHeader()
        binding.navigationView.setNavigationItemSelectedListener { item ->
            onDrawerItemSelected(item)
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val onTestScreen = destination.id == R.id.testFragment
            binding.bottomNav.visibility = if (onTestScreen) View.GONE else View.VISIBLE
        }
    }

    private fun setupDrawerHeader() {
        val header = binding.navigationView.getHeaderView(0)
        val session = (application as RonanSatApp).container.session
        val displayName = intent.getStringExtra(EXTRA_DISPLAY_NAME) ?: session.displayName
        val email = intent.getStringExtra(EXTRA_EMAIL) ?: session.email

        header.findViewById<android.widget.TextView>(R.id.drawerName).text =
            displayName ?: getString(R.string.login_welcome)
        header.findViewById<android.widget.TextView>(R.id.drawerEmail).text =
            email ?: getString(R.string.login_subtitle)
    }

    private fun onDrawerItemSelected(item: MenuItem): Boolean {
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            R.id.action_about -> {
                startActivity(Intent(this, AboutActivity::class.java))
                true
            }
            else -> {
                val handled = NavigationUI.onNavDestinationSelected(item, navController)
                if (handled) binding.navigationView.setCheckedItem(item.itemId)
                handled
            }
        }
    }

    private fun logout() {
        val session = (application as RonanSatApp).container.session
        session.clear()
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_overflow, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_share_progress -> {
            shareProgress()
            true
        }
        R.id.action_about -> {
            startActivity(Intent(this, AboutActivity::class.java))
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun shareProgress() {
        val container = (application as RonanSatApp).container
        val attempts = container.attemptStore.all()
        val text = if (attempts.isEmpty()) {
            getString(R.string.share_progress_none)
        } else {
            val best = attempts.maxOf { attempt -> scoreOf(container, attempt) }
            getString(R.string.share_progress_text, best, attempts.size)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.common_share_chooser)))
    }

    private fun scoreOf(container: AppContainer, attempt: Attempt): Int {
        val questions = container.questions.filter { it.id in attempt.questionIds }
        return ScoreCalculator.score(questions, attempt.answers).total
    }

    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()

    companion object {
        const val EXTRA_DISPLAY_NAME = "extra_display_name"
        const val EXTRA_EMAIL = "extra_email"
    }
}
