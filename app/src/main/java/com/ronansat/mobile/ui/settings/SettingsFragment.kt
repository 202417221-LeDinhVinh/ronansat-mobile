package com.ronansat.mobile.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.databinding.FragmentSettingsBinding
import com.ronansat.mobile.ui.common.LifecycleEventLog
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * App settings and lifecycle demo log.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 */
class SettingsFragment : LifecycleLoggingFragment() {

    private var binding: FragmentSettingsBinding? = null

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

        b.darkModeSwitch.isChecked = session.darkMode
        b.darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            session.darkMode = isChecked
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        b.showTimerToggle.isChecked = session.showTimer
        b.showTimerToggle.setOnCheckedChangeListener { _, isChecked ->
            session.showTimer = isChecked
        }

        b.dailyGoalSeekBar.max = 120
        b.dailyGoalSeekBar.progress = session.dailyGoalMinutes
        b.dailyGoalLabel.text = getString(R.string.settings_minutes, session.dailyGoalMinutes)
        b.dailyGoalSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                session.dailyGoalMinutes = progress.coerceAtLeast(1)
                b.dailyGoalLabel.text = getString(R.string.settings_minutes, session.dailyGoalMinutes)
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
        })

        // lifecycle log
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
                    AttemptStore.clear()
                    android.widget.Toast.makeText(requireContext(), R.string.settings_history_cleared, android.widget.Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton(R.string.common_cancel, null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
