package com.ronansat.mobile.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.ui.MainActivity
import com.ronansat.mobile.ui.common.LifecycleLoggingActivity
import com.ronansat.mobile.ui.login.LoginActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Launcher screen: shows the brand on the paper background while the saved session is read, then
 * routes to [MainActivity] or [LoginActivity].
 *
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 */
class SplashActivity : LifecycleLoggingActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { false }
        setContentView(R.layout.activity_splash)

        val session = (application as RonanSatApp).container.session
        lifecycleScope.launch {
            val signedIn = !session.displayName.first().isNullOrBlank()
            val target = if (signedIn) MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this@SplashActivity, target))
            finish()
        }
    }
}
