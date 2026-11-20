package com.ronansat.mobile.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.ronansat.mobile.BuildConfig
import com.ronansat.mobile.R
import com.ronansat.mobile.databinding.ActivityAboutBinding
import com.ronansat.mobile.ui.common.LifecycleLoggingActivity
import com.ronansat.mobile.util.AppLogger
import com.ronansat.mobile.util.KotlinBasics

/**
 * Shows app, device and Kotlin language information plus implicit intent examples.
 *
 * Syllabus: Ch1 Kotlin basics, Android SDK versions
 * Syllabus: Ch6 Navigation
 */
class AboutActivity : LifecycleLoggingActivity() {

    private lateinit var binding: ActivityAboutBinding

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            binding.aboutPhoto.setImageURI(uri)
            binding.aboutPhoto.isVisible = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.aboutVersion.text = getString(R.string.about_version, BuildConfig.VERSION_NAME)
        binding.aboutDevice.text = getString(
            R.string.about_device,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT,
            Build.MODEL,
        )

        binding.conceptList.adapter = ConceptAdapter(KotlinBasics.describe())

        binding.buttonOpenWebsite.setOnClickListener {
            openWebsite()
        }
        binding.buttonSendEmail.setOnClickListener {
            sendEmail()
        }
        binding.buttonPickPhoto.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun openWebsite() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchGuarded(intent)
    }

    private fun sendEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL")).apply {
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.about_email_subject))
        }
        launchGuarded(intent)
    }

    private fun launchGuarded(intent: Intent) {
        try {
            startActivity(intent)
        } catch (exception: ActivityNotFoundException) {
            AppLogger.w("No handler for intent", exception)
            showNoHandlerMessage()
        }
    }

    private fun showNoHandlerMessage() {
        Snackbar.make(binding.root, R.string.about_no_handler, Snackbar.LENGTH_SHORT).show()
    }

    private companion object {
        const val WEBSITE_URL = "https://learn.ronansat.com"
        const val FEEDBACK_EMAIL = "feedback@ronansat.com"
    }
}
