package com.ronansat.mobile.ui.result

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.db.AttemptEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.ronansat.mobile.databinding.FragmentResultBinding
import com.ronansat.mobile.domain.model.Attempt
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Shows the score and per-domain breakdown for a finished attempt.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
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
        val args = ResultFragmentArgs.fromBundle(requireArguments())
        val app = requireActivity().application as RonanSatApp
        val adapter = ResultAdapter()
        b.reviewList.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        b.reviewList.adapter = adapter
        viewModel.items.observe(viewLifecycleOwner) { items -> adapter.submitList(items) }
        viewLifecycleOwner.lifecycleScope.launch {
            val attempt = app.container.attemptRepository.getById(args.attemptId)
            if (attempt == null) {
                b.scoreRing.caption = getString(R.string.result_missing)
                return@launch
            }
            val questions = app.container.questions.filter { it.id in attempt.questionIds }
            val report = ScoreCalculator.score(questions, attempt.answers)

            b.scoreRing.score = report.total
            b.scoreRing.caption = getString(R.string.result_out_of)
            b.rwScore.text = report.rwScaled.toString()
            b.mathScore.text = report.mathScaled.toString()
            val accuracy = if (report.totalCount == 0) 0 else (report.correctCount * 100 / report.totalCount)
            b.accuracyText.text = getString(R.string.result_accuracy, "$accuracy%")

            val header = TableRow(requireContext())
            header.setBackgroundColor(requireContext().getColor(R.color.surface_inset))
            listOf(R.string.result_table_domain, R.string.result_table_correct, R.string.result_table_total, R.string.result_table_accuracy).forEach { res ->
                val tv = TextView(requireContext())
                tv.text = getString(res)
                tv.setTextAppearance(R.style.TextAppearance_RonanSat_Caption)
                tv.setPadding(
                    resources.getDimensionPixelSize(R.dimen.space_2),
                    resources.getDimensionPixelSize(R.dimen.space_2),
                    resources.getDimensionPixelSize(R.dimen.space_2),
                    resources.getDimensionPixelSize(R.dimen.space_2),
                )
                header.addView(tv)
            }
            b.domainTable.addView(header)

            report.domainScores.forEach { ds ->
                val row = TableRow(requireContext())
                val name = TextView(requireContext()); name.text = getString(ds.domain.labelRes)
                val correct = TextView(requireContext()); correct.text = ds.correct.toString()
                val total = TextView(requireContext()); total.text = ds.total.toString()
                val acc = TextView(requireContext()); acc.text = "${(ds.accuracy * 100).toInt()}%"
                row.addView(name); row.addView(correct); row.addView(total); row.addView(acc)
                b.domainTable.addView(row)
                val divider = android.view.View(requireContext())
                divider.layoutParams = TableLayout.LayoutParams(
                    TableLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.hairline),
                )
                divider.setBackgroundColor(requireContext().getColor(R.color.border))
                b.domainTable.addView(divider)
            }
        }

        b.buttonPracticeAgain.setOnClickListener {
            findNavController().navigate(R.id.practiceSetupFragment)
        }
        b.buttonReviewMistakes.setOnClickListener {
            findNavController().navigate(R.id.errorLogFragment)
        }
        b.buttonShareScore.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val attempt = app.container.attemptRepository.getById(args.attemptId)
                val report = if (attempt == null) null else ScoreCalculator.score(app.container.questions.filter { it.id in attempt.questionIds }, attempt.answers)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, getString(R.string.share_progress_text, report?.total ?: 0, 1))
                }
                startActivity(Intent.createChooser(intent, getString(R.string.common_share_chooser)))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
