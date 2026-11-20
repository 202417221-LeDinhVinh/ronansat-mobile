package com.ronansat.mobile.ui.nativelab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.databinding.FragmentNativeLabBinding
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import kotlin.math.sqrt

/**
 * Kotlin-only statistics lab.
 *
 * Syllabus: Ch5 Basic GUI
 */
class NativeLabFragment : LifecycleLoggingFragment() {

    private var binding: FragmentNativeLabBinding? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentNativeLabBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        val questionsById = app.container.questions.associateBy { it.id }
        val scores = AttemptStore.all().mapNotNull { attempt ->
            val qs = attempt.questionIds.mapNotNull { questionsById[it] }
            if (qs.isEmpty()) null else ScoreCalculator.score(qs, attempt.answers).total
        }
        if (scores.isEmpty()) {
            b.emptyState.visibility = View.VISIBLE
            b.statsContainer.visibility = View.GONE
        } else {
            b.emptyState.visibility = View.GONE
            b.statsContainer.visibility = View.VISIBLE
            val mean = scores.average()
            val variance = scores.map { (it - mean) * (it - mean) }.average()
            val std = sqrt(variance)
            b.meanLabel.text = getString(R.string.native_lab_mean) + ": " + mean.toInt()
            b.stdDevLabel.text = getString(R.string.native_lab_std_dev) + ": " + "%.1f".format(std)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
