package com.ronansat.mobile.ui.result

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentResultBinding
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import kotlinx.coroutines.launch

/**
 * Shows the score, one TableLayout breakdown and the question review in a single multi-type list.
 * The static duplicate score block was removed; the buttons live in the list footer.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch10 Advanced RecyclerView
 */
class ResultFragment : LifecycleLoggingFragment() {

    private var binding: FragmentResultBinding? = null

    private val viewModel: ResultViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        val id = ResultFragmentArgs.fromBundle(requireArguments()).attemptId
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                val handle = androidx.lifecycle.SavedStateHandle(mapOf("attemptId" to id))
                @Suppress("UNCHECKED_CAST")
                return ResultViewModel(app.container, handle) as T
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentResultBinding.inflate(inflater, container, false)
        binding = b
        b.lifecycleOwner = viewLifecycleOwner
        b.viewModel = viewModel
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        val attemptId = ResultFragmentArgs.fromBundle(requireArguments()).attemptId

        val adapter = ResultAdapter(
            onPracticeAgain = { findNavController().navigate(R.id.practiceSetupFragment) },
            onReviewMistakes = { findNavController().navigate(R.id.errorLogFragment) },
            onShareScore = { viewLifecycleOwner.lifecycleScope.launch { shareScore(app, attemptId) } },
        )
        b.reviewList.layoutManager = LinearLayoutManager(requireContext())
        b.reviewList.adapter = adapter
        viewModel.items.observe(viewLifecycleOwner) { items -> adapter.submitList(items) }

        viewLifecycleOwner.lifecycleScope.launch {
            if (app.container.attemptRepository.getById(attemptId) == null) {
                Snackbar.make(b.reviewList, R.string.result_missing, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun shareScore(app: RonanSatApp, attemptId: Long) {
        val container = app.container
        val saved = container.attemptRepository.getById(attemptId)
        val report = if (saved == null) {
            null
        } else {
            ScoreCalculator.score(container.questions.filter { it.id in saved.questionIds }, saved.answers)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getString(R.string.share_progress_text, report?.total ?: 0, 1))
        }
        startActivity(Intent.createChooser(intent, getString(R.string.common_share_chooser)))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
