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
import com.ronansat.mobile.util.formatAsTimer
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
            timer = TestTimer(
                PracticeFilter.timeLimitSeconds(questions),
                onTick = { remaining ->
                    binding?.timerText?.text = remaining.toLong().formatAsTimer()
                    binding?.timerText?.setTextColor(
                        resources.getColor(if (remaining < 60) R.color.danger else R.color.ink, null)
                    )
                },
                onFinish = { finishTest() },
            )
            viewLifecycleOwner.lifecycle.addObserver(timer!!)
            binding?.timerText?.text = timer?.remainingSeconds?.toLong()?.formatAsTimer()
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
                val card = layoutInflater.inflate(R.layout.item_choice, b.choicesGroup, false) as com.google.android.material.card.MaterialCardView
                val badge = card.findViewById<android.widget.TextView>(R.id.choiceBadge)
                val choiceText = card.findViewById<android.widget.TextView>(R.id.choiceText)
                val radio = card.findViewById<android.widget.RadioButton>(R.id.choiceRadio)
                badge.text = choice.label
                choiceText.text = choice.text
                radio.tag = choice.label
                val selected = answers[q.id] == choice.label
                radio.isChecked = selected
                card.isChecked = selected
                radio.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        answers[q.id] = choice.label
                        for (i in 0 until b.choicesGroup.childCount) {
                            val otherCard = b.choicesGroup.getChildAt(i) as? com.google.android.material.card.MaterialCardView
                            val otherRadio = otherCard?.findViewById<android.widget.RadioButton>(R.id.choiceRadio)
                            if (otherRadio !== radio) {
                                otherRadio?.isChecked = false
                                otherCard?.isChecked = false
                            } else {
                                otherCard?.isChecked = true
                            }
                        }
                    }
                }
                card.setOnClickListener { radio.isChecked = true }
                b.choicesGroup.addView(card)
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
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(pagePadding(), pagePadding(), pagePadding(), pagePadding())
        }
        val title = android.widget.TextView(requireContext()).apply {
            text = getString(R.string.test_navigator_title)
            setTextAppearance(R.style.TextAppearance_RonanSat_Title)
        }
        container.addView(title)

        val legend = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, pagePadding() / 2, 0, pagePadding() / 2)
        }
        fun legendItem(colorRes: Int, label: String, dot: Boolean = false) {
            val row = android.widget.LinearLayout(requireContext()).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, 0, pagePadding(), 0)
            }
            val swatch = android.view.View(requireContext()).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(pagePadding(), pagePadding())
                if (dot) {
                    setBackgroundResource(R.drawable.bg_dot_flag)
                } else {
                    setBackgroundColor(requireContext().getColor(colorRes))
                }
            }
            val lbl = android.widget.TextView(requireContext()).apply {
                text = label
                setPadding(pagePadding() / 2, 0, 0, 0)
                setTextAppearance(R.style.TextAppearance_RonanSat_Caption)
            }
            row.addView(swatch)
            row.addView(lbl)
            legend.addView(row)
        }
        legendItem(R.color.brand, getString(R.string.test_navigator_current))
        legendItem(R.color.brand_tint, getString(R.string.test_navigator_answered))
        legendItem(R.color.surface, getString(R.string.test_navigator_unanswered))
        legendItem(R.color.brand_strong, getString(R.string.test_navigator_flagged), dot = true)
        container.addView(legend)

        val recycler = androidx.recyclerview.widget.RecyclerView(requireContext())
        recycler.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 5)
        recycler.adapter = NavigatorAdapter(questions, currentIndex, answers, flags) { index ->
            currentIndex = index
            render()
            sheet.dismiss()
        }
        container.addView(recycler)
        sheet.setContentView(container)
        sheet.show()
    }

    private fun pagePadding(): Int = resources.getDimensionPixelSize(R.dimen.space_3)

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
        class Holder(val view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_navigator_cell, parent, false)
            return Holder(v)
        }

        override fun getItemCount(): Int = questions.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val q = questions[position]
            val number = holder.view.findViewById<android.widget.TextView>(R.id.cellNumber)
            val card = holder.view.findViewById<com.google.android.material.card.MaterialCardView>(R.id.cellCard)
            val dot = holder.view.findViewById<View>(R.id.flagDot)
            number.text = (position + 1).toString()
            if (position == current) {
                card.setCardBackgroundColor(holder.view.context.getColor(R.color.brand))
                number.setTextColor(holder.view.context.getColor(R.color.ink))
            } else if (answers[q.id]?.isNotBlank() == true) {
                card.setCardBackgroundColor(holder.view.context.getColor(R.color.brand_tint))
                number.setTextColor(holder.view.context.getColor(R.color.ink))
            } else {
                card.setCardBackgroundColor(holder.view.context.getColor(R.color.surface))
                number.setTextColor(holder.view.context.getColor(R.color.ink))
            }
            dot.visibility = if (flags.contains(q.id)) View.VISIBLE else View.GONE
            holder.view.setOnClickListener { onSelect(position) }
        }
    }

    companion object {
        private const val KEY_INDEX = "index"
        private const val KEY_ANSWER_KEYS = "answer_keys"
        private const val KEY_ANSWER_VALUES = "answer_values"
        private const val KEY_FLAGS = "flags"
    }
}
