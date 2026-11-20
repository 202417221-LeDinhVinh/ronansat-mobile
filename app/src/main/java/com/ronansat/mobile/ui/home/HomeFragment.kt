package com.ronansat.mobile.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentHomeBinding
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import androidx.lifecycle.lifecycleScope
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home screen with greeting, stats and quick start.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 */
class HomeFragment : LifecycleLoggingFragment() {

    private var binding: FragmentHomeBinding? = null

    private val viewModel: HomeViewModel by viewModels {
        com.ronansat.mobile.ui.common.RonanSatViewModelFactory((requireActivity().application as RonanSatApp).container)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentHomeBinding.inflate(inflater, container, false)
        binding = b
        b.lifecycleOwner = viewLifecycleOwner
        b.viewModel = viewModel
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        val container = app.container
        val questions = container.questions
        lifecycleScope.launch {
            val displayName = container.session.displayName.first() ?: "Student"
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 5..11 -> getString(R.string.home_greeting_morning, displayName)
                in 12..16 -> getString(R.string.home_greeting_afternoon, displayName)
                else -> getString(R.string.home_greeting_evening, displayName)
            }
            b.homeGreeting.text = greeting
        }

        // stat tiles
        addStatTile(b.homeStatsGrid, questions.size.toString(), getString(R.string.home_stat_questions))
        addStatTile(b.homeStatsGrid, questions.count { it.section == Section.READING_WRITING }.toString(), getString(R.string.home_stat_reading_writing))
        addStatTile(b.homeStatsGrid, questions.count { it.section == Section.MATH }.toString(), getString(R.string.home_stat_math))
        addStatTile(b.homeStatsGrid, Domain.entries.size.toString(), getString(R.string.home_stat_domains))

        // domains list
        Domain.entries.forEach { domain ->
            val count = questions.count { it.domain == domain }
            val row = layoutInflater.inflate(R.layout.item_domain_row, b.homeDomainsList, false)
            row.findViewById<android.widget.TextView>(R.id.domainName).text = getString(domain.labelRes)
            row.findViewById<android.widget.TextView>(R.id.domainCount).text = getString(R.string.home_domain_count, count)
            val chip = row.findViewById<android.widget.TextView>(R.id.domainTag)
            chip.text = if (domain.section == Section.READING_WRITING) getString(R.string.section_reading_writing) else getString(R.string.section_math)
            chip.setBackgroundResource(if (domain.section == Section.READING_WRITING) R.drawable.bg_tag_peach else R.drawable.bg_tag_sky)
            b.homeDomainsList.addView(row)
        }

        b.buttonQuickStart.setOnClickListener {
            findNavController().navigate(
                R.id.testFragment,
                android.os.Bundle().apply {
                    putString("sectionName", "BOTH")
                    putStringArray("domainNames", null)
                    putString("difficultyName", null)
                    putInt("questionCount", 10)
                    putBoolean("timed", true)
                }
            )
        }
        b.buttonCustomPractice.setOnClickListener {
            findNavController().navigate(R.id.practiceSetupFragment)
        }
    }

    private fun addStatTile(grid: android.widget.GridLayout, value: String, caption: String) {
        val tile = layoutInflater.inflate(R.layout.item_stat_tile, grid, false)
        tile.findViewById<android.widget.TextView>(R.id.statValue).text = value
        tile.findViewById<android.widget.TextView>(R.id.statCaption).text = caption
        grid.addView(tile)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
