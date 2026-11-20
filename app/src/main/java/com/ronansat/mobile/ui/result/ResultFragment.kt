package com.ronansat.mobile.ui.result

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableRow
import android.widget.TextView
import androidx.navigation.fragment.findNavController
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.AttemptStore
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentResultBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val args = ResultFragmentArgs.fromBundle(requireArguments())
        val app = requireActivity().application as RonanSatApp
        val attempt = AttemptStore.byId(args.attemptId)
        if (attempt == null) {
            b.scoreRing.caption = getString(R.string.result_missing)
            return
        }
        val questions = app.container.questions.filter { it.id in attempt.questionIds }
        val report = ScoreCalculator.score(questions, attempt.answers)

        b.scoreRing.score = report.total
        b.scoreRing.caption = getString(R.string.result_out_of)
        b.rwScore.text = report.rwScaled.toString()
        b.mathScore.text = report.mathScaled.toString()
        val accuracy = if (report.totalCount == 0) 0 else (report.correctCount * 100 / report.totalCount)
        b.accuracyText.text = getString(R.string.result_accuracy, "$accuracy%")

        // domain table header
        val header = TableRow(requireContext())
        listOf(R.string.result_table_domain, R.string.result_table_correct, R.string.result_table_total, R.string.result_table_accuracy).forEach { res ->
            val tv = TextView(requireContext())
            tv.text = getString(res)
            tv.setPadding(8, 8, 8, 8)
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
        }

        // review list
        questions.forEach { q ->
            val correct = q.isCorrect(attempt.answers[q.id])
            val row = LayoutInflater.from(requireContext()).inflate(R.layout.item_review_row, b.reviewList, false)
            row.findViewById<TextView>(R.id.reviewPrompt).text = q.prompt
            row.findViewById<TextView>(R.id.reviewStatus).text = if (correct) "\u2713" else "\u2717"
            b.reviewList.addView(row)
        }

        b.buttonPracticeAgain.setOnClickListener {
            findNavController().navigate(R.id.practiceSetupFragment)
        }
        b.buttonReviewMistakes.setOnClickListener {
            findNavController().navigate(R.id.errorLogFragment)
        }
        b.buttonShareScore.setOnClickListener {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_progress_text, report.total, 1))
            }
            startActivity(Intent.createChooser(intent, getString(R.string.common_share_chooser)))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
