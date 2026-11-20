package com.ronansat.mobile.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.ronansat.mobile.databinding.FragmentSettingsBinding
import com.ronansat.mobile.ui.common.LifecycleEventLog
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * App settings, lifecycle demo log and the Ch11 runtime notification permission request.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 * Syllabus: Ch11 Internet (runtime permissions)
 */
class SettingsFragment : LifecycleLoggingFragment() {

    private var binding: FragmentSettingsBinding? = null
    private var suppressNotificationToggle = false

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val b = binding ?: return@registerForActivityResult
        val session = (requireActivity().application as RonanSatApp).container.session
        suppressNotificationToggle = true
        b.notificationsSwitch.isChecked = granted
        suppressNotificationToggle = false
        b.notificationHint.visibility = if (granted) View.GONE else View.VISIBLE
        lifecycleScope.launch { session.setLiveNotifications(granted) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentSettingsBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        val session = app.container.session

        lifecycleScope.launch {
            b.darkModeSwitch.isChecked = session.darkMode.first()
        }
        b.darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                session.setDarkMode(isChecked)
                AppCompatDelegate.setDefaultNightMode(
                    if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                )
            }
        }

        lifecycleScope.launch {
            b.showTimerToggle.isChecked = session.showTimer.first()
        }
        b.showTimerToggle.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch { session.setShowTimer(isChecked) }
        }

        setupNotificationSwitch(b, session)

        lifecycleScope.launch {
            val goal = session.dailyGoalMinutes.first()
            b.dailyGoalSeekBar.max = 120
            b.dailyGoalSeekBar.progress = goal
            b.dailyGoalLabel.text = getString(R.string.settings_minutes, goal)
        }
        b.dailyGoalSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress.coerceAtLeast(1)
                lifecycleScope.launch {
                    session.setDailyGoalMinutes(value)
                    b.dailyGoalLabel.text = getString(R.string.settings_minutes, value)
                }
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
        })

        b.lifecycleLogList.removeAllViews()
        LifecycleEventLog.latest(15).forEach { entry ->
            val tv = android.widget.TextView(requireContext())
            tv.text = entry
            tv.setTextAppearance(R.style.TextAppearance_RonanSat_Caption)
            b.lifecycleLogList.addView(tv)
        }

        b.clearDataButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_clear_confirm_title)
                .setMessage(R.string.settings_clear_confirm_message)
                .setPositiveButton(R.string.common_delete) { _, _ ->
                    lifecycleScope.launch {
                        app.container.attemptRepository.deleteAll()
                        android.widget.Toast.makeText(requireContext(), R.string.settings_history_cleared, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton(R.string.common_cancel, null)
                .show()
        }
    }

    /** Requests POST_NOTIFICATIONS on API 33+ and explains a denied state inline. */
    private fun setupNotificationSwitch(b: FragmentSettingsBinding, session: com.ronansat.mobile.data.local.SessionStore) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        lifecycleScope.launch {
            b.notificationsSwitch.isChecked = session.liveNotifications.first() && granted
            b.notificationHint.visibility = if (granted) View.GONE else View.VISIBLE
            b.notificationsSwitch.setOnCheckedChangeListener { _, isChecked ->
                if (suppressNotificationToggle) return@setOnCheckedChangeListener
                if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    b.notificationHint.visibility = View.GONE
                    lifecycleScope.launch { session.setLiveNotifications(isChecked) }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
