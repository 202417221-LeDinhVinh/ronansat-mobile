package com.ronansat.mobile.ui.test

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.databinding.FragmentTestBinding
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Difficulty
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.domain.scoring.ScoreCalculator
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import java.util.concurrent.TimeUnit

/**
 * One question at a time with timer, navigation and review.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles
 */
class TestFragment : LifecycleLoggingFragment() {

    private var binding: FragmentTestBinding? = null

    private lateinit var questions: List<Question>
    private var currentIndex = 0
    private val answers = mutableMapOf<String, String>()
    private val flags = mutableSetOf<String>()
    private var timer: TestTimer? = null
    private var startedAt: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val args = TestFragmentArgs.fromBundle(requireArguments())
        val app = requireActivity().application as RonanSatApp
        val all = app.container.questions
        val section = if (args.sectionName == "BOTH" || args.sectionName == null) null else Section.valueOf(args.sectionName)
        val domains = args.domainNames?.mapNotNull { runCatching { Domain.valueOf(it) }.getOrNull() }?.toSet() ?: emptySet()
        val difficulty = args.difficultyName?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
        questions = PracticeFilter.filter(all, section, domains, difficulty, args.questionCount)
        if (questions.isEmpty()) questions = all.take(args.questionCount)

        savedInstanceState?.let { state ->
            currentIndex = state.getInt(KEY_INDEX, 0)
            state.getStringArrayList(KEY_ANSWER_KEYS)?.zip(state.getStringArrayList(KEY_ANSWER_VALUES) ?: arrayListOf())?.forEach { (k, v) -> answers[k] = v }
            state.getStringArrayList(KEY_FLAGS)?.let { flags += it }
        }
        startedAt = System.currentTimeMillis()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentTestBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val args = TestFragmentArgs.fromBundle(requireArguments())

        if (args.timed && timer == null) {
            timer = TestTimer(PracticeFilter.timeLimitSeconds(questions)) { finishTest() }
            viewLifecycleOwner.lifecycle.addObserver(timer!!)
        }

        b.buttonBack.setOnClickListener { navigate(-1) }
        b.buttonNext.setOnClickListener {
            if (currentIndex == questions.lastIndex) confirmFinish() else navigate(1)
        }
        b.flagButton.setOnClickListener { toggleFlag() }
        b.gridButton.setOnClickListener { showNavigator() }
        b.responseInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = currentQuestion() ?: return
                answers[q.id] = s?.toString().orEmpty()
            }
        })

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmLeave()
            }
        })

        render()
        updateTimerVisibility()
    }

    private fun currentQuestion(): Question? = questions.getOrNull(currentIndex)

    private fun render() {
        val b = binding ?: return
        val q = currentQuestion() ?: return
        b.questionCounter.text = getString(R.string.test_question_of, currentIndex + 1, questions.size)
        b.promptText.text = q.prompt
        if (q.passage.isNullOrBlank()) {
            b.passageCard.visibility = View.GONE
        } else {
            b.passageCard.visibility = View.VISIBLE
            b.passageText.text = q.passage
        }
        if (!q.imageUrl.isNullOrBlank()) {
            b.questionImage.visibility = View.VISIBLE
        } else {
            b.questionImage.visibility = View.GONE
        }

        // choices
        b.choicesGroup.removeAllViews()
        val isMc = q.type == com.ronansat.mobile.domain.model.QuestionType.MULTIPLE_CHOICE
        b.choicesGroup.visibility = if (isMc) View.VISIBLE else View.GONE
        b.responseLayout.visibility = if (isMc) View.GONE else View.VISIBLE

        if (isMc) {
            q.choices?.forEachIndexed { index, choice ->
                val rb = RadioButton(requireContext())
                rb.id = View.generateViewId()
                rb.text = "${choice.label}. ${choice.text}"
                rb.tag = choice.label
                rb.isChecked = answers[q.id] == choice.label
                rb.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) answers[q.id] = choice.label
                }
                b.choicesGroup.addView(rb)
            }
        } else {
            b.responseInput.setText(answers[q.id].orEmpty())
        }

        // flag tint
        val flagged = flags.contains(q.id)
        b.flagButton.setColorFilter(if (flagged) resources.getColor(R.color.brand_strong, null) else resources.getColor(R.color.ink, null))

        b.buttonBack.isEnabled = currentIndex > 0
        b.buttonNext.text = if (currentIndex == questions.lastIndex) getString(R.string.test_finish) else getString(R.string.test_next)
    }

    private fun navigate(delta: Int) {
        val newIndex = (currentIndex + delta).coerceIn(0, questions.lastIndex)
        if (newIndex == currentIndex) return
        // save current response input for student response
        currentQuestion()?.let { q ->
            if (q.type != com.ronansat.mobile.domain.model.QuestionType.MULTIPLE_CHOICE) {
                binding?.responseInput?.text?.toString()?.let { answers[q.id] = it }
            }
        }
        currentIndex = newIndex
        render()
    }

    private fun toggleFlag() {
        val q = currentQuestion() ?: return
        if (flags.contains(q.id)) flags.remove(q.id) else flags.add(q.id)
        render()
    }

    private fun showNavigator() {
        val sheet = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext())
        val recycler = androidx.recyclerview.widget.RecyclerView(requireContext())
        recycler.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 5)
        recycler.adapter = NavigatorAdapter(questions, currentIndex, answers, flags) { index ->
            currentIndex = index
            render()
            sheet.dismiss()
        }
        sheet.setContentView(recycler)
        sheet.show()
    }

    private fun confirmLeave() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.test_leave_title)
            .setMessage(R.string.test_leave_message)
            .setPositiveButton(R.string.common_ok) { _, _ -> findNavController().popBackStack() }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun confirmFinish() {
        val unanswered = questions.count { answers[it.id].isNullOrBlank() }
        val message = if (unanswered == 0) getString(R.string.test_submit_all_answered) else getString(R.string.test_submit_message, unanswered)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.test_submit_title)
            .setMessage(message)
            .setPositiveButton(R.string.test_finish) { _, _ -> finishTest() }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun finishTest() {
        timer?.cancel()
        val app = requireActivity().application as RonanSatApp
        val attempt = com.ronansat.mobile.domain.model.Attempt(
            startedAt = startedAt,
            finishedAt = System.currentTimeMillis(),
            section = null,
            questionIds = questions.map { it.id },
            answers = answers.toMap(),
        )
        val id = AttemptStore.add(attempt)
        findNavController().navigate(TestFragmentDirections.actionTestResult(id))
    }

    private fun updateTimerVisibility() {
        val b = binding ?: return
        val show = (requireActivity().application as RonanSatApp).container.session.showTimer
        b.timerText.visibility = if (show) View.VISIBLE else View.GONE
        b.root.findViewById<View>(R.id.timerText)?.parent?.let { }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_INDEX, currentIndex)
        outState.putStringArrayList(KEY_ANSWER_KEYS, ArrayList(answers.keys))
        outState.putStringArrayList(KEY_ANSWER_VALUES, ArrayList(answers.values))
        outState.putStringArrayList(KEY_FLAGS, ArrayList(flags))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    private class NavigatorAdapter(
        private val questions: List<Question>,
        private val current: Int,
        private val answers: Map<String, String>,
        private val flags: Set<String>,
        private val onSelect: (Int) -> Unit,
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<NavigatorAdapter.Holder>() {
        class Holder(val button: android.widget.Button) : androidx.recyclerview.widget.RecyclerView.ViewHolder(button)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val btn = android.widget.Button(parent.context)
            btn.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            return Holder(btn)
        }

        override fun getItemCount(): Int = questions.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val q = questions[position]
            holder.button.text = (position + 1).toString()
            holder.button.setOnClickListener { onSelect(position) }
            if (position == current) {
                holder.button.setBackgroundColor(android.graphics.Color.parseColor("#E0B354"))
            } else if (answers[q.id]?.isNotBlank() == true) {
                holder.button.setBackgroundColor(android.graphics.Color.parseColor("#FAF1DE"))
            }
        }
    }

    companion object {
        private const val KEY_INDEX = "index"
        private const val KEY_ANSWER_KEYS = "answer_keys"
        private const val KEY_ANSWER_VALUES = "answer_values"
        private const val KEY_FLAGS = "flags"
    }
}
