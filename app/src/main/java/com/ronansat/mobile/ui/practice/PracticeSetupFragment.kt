package com.ronansat.mobile.ui.practice

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentPracticeSetupBinding
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import java.util.concurrent.TimeUnit

/**
 * Lets the student configure a practice test.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 */
class PracticeSetupFragment : LifecycleLoggingFragment() {

    private var binding: FragmentPracticeSetupBinding? = null

    private val viewModel: PracticeSetupViewModel by viewModels {
        com.ronansat.mobile.ui.common.RonanSatViewModelFactory((requireActivity().application as RonanSatApp).container)
    }

    private var selectedSection: Section? = null
    private val selectedDomains = mutableSetOf<Domain>()
    private var selectedDifficulty: Difficulty? = null
    private var questionCount = PracticeFilter.DEFAULT_QUESTION_COUNT
    private var timed = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentPracticeSetupBinding.inflate(inflater, container, false)
        binding = b
        b.lifecycleOwner = viewLifecycleOwner
        b.viewModel = viewModel
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        val questions = app.container.questions

        b.radioBoth.isChecked = true
        selectedSection = null

        b.sectionGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedSection = when (checkedId) {
                R.id.radioRw -> Section.READING_WRITING
                R.id.radioMath -> Section.MATH
                else -> null
            }
            selectedDomains.clear()
            rebuildDomains(b, questions)
            update(b, questions)
        }

        b.difficultyGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull()
            selectedDifficulty = when (id) {
                R.id.chipEasy -> Difficulty.EASY
                R.id.chipMedium -> Difficulty.MEDIUM
                R.id.chipHard -> Difficulty.HARD
                else -> null
            }
            update(b, questions)
        }

        b.countSeekBar.max = PracticeFilter.MAX_QUESTION_COUNT - PracticeFilter.MIN_QUESTION_COUNT
        b.countSeekBar.progress = questionCount - PracticeFilter.MIN_QUESTION_COUNT
        b.countSeekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                questionCount = (progress + PracticeFilter.MIN_QUESTION_COUNT).coerceIn(
                    PracticeFilter.MIN_QUESTION_COUNT,
                    PracticeFilter.MAX_QUESTION_COUNT,
                )
                update(b, questions)
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
        })

        b.timedToggle.isChecked = true
        b.timedToggle.setOnCheckedChangeListener { _, isChecked ->
            timed = isChecked
            update(b, questions)
        }

        rebuildDomains(b, questions)
        update(b, questions)

        b.buttonStart.setOnClickListener {
            val filtered = PracticeFilter.filter(
                questions, selectedSection, selectedDomains, selectedDifficulty, questionCount,
            )
            findNavController().navigate(
                R.id.testFragment,
                Bundle().apply {
                    putString("sectionName", selectedSection?.name ?: "BOTH")
                    putStringArray("domainNames", selectedDomains.map { it.name }.toTypedArray())
                    putString("difficultyName", selectedDifficulty?.name)
                    putInt("questionCount", questionCount)
                    putBoolean("timed", timed)
                }
            )
            // store filtered ids? TestFragment will re-filter; okay
        }
    }

    private fun rebuildDomains(b: FragmentPracticeSetupBinding, questions: List<com.ronansat.mobile.domain.model.Question>) {
        b.domainContainer.removeAllViews()
        val domains = Domain.entries.filter { d ->
            selectedSection == null || d.section == selectedSection
        }
        domains.forEach { domain ->
            val cb = CheckBox(requireContext())
            cb.text = getString(domain.labelRes)
            cb.isChecked = selectedDomains.contains(domain)
            cb.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) selectedDomains += domain else selectedDomains -= domain
                update(b, questions)
            }
            b.domainContainer.addView(cb)
        }
    }

    private fun update(b: FragmentPracticeSetupBinding, questions: List<com.ronansat.mobile.domain.model.Question>) {
        val matches = PracticeFilter.countMatches(questions, selectedSection, selectedDomains, selectedDifficulty)
        b.matchesLabel.text = if (matches == 0) {
            getString(R.string.practice_no_match)
        } else {
            getString(R.string.practice_matches, matches)
        }
        b.countLabel.text = getString(R.string.practice_count_value, questionCount)

        val filtered = PracticeFilter.filter(questions, selectedSection, selectedDomains, selectedDifficulty, questionCount)
        val seconds = if (timed) PracticeFilter.timeLimitSeconds(filtered) else 0
        b.timeLimitLabel.text = if (timed) {
            val m = TimeUnit.SECONDS.toMinutes(seconds.toLong())
            val s = seconds - m * 60
            getString(R.string.practice_time_limit, String.format("%d:%02d", m, s))
        } else {
            getString(R.string.practice_unlimited)
        }
        b.timedToggle.text = if (timed) getString(R.string.practice_timed) else getString(R.string.practice_unlimited)

        b.buttonStart.isEnabled = filtered.isNotEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
