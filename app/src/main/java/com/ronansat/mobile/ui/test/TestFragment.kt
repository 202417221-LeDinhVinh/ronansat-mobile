package com.ronansat.mobile.ui.test

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentTestBinding
import com.ronansat.mobile.domain.PracticeFilter
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.QuestionType
import androidx.lifecycle.lifecycleScope
import com.ronansat.mobile.ui.common.BindingAdapters
import com.ronansat.mobile.ui.common.FullscreenImageDialog
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import com.ronansat.mobile.util.formatAsTimer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Timed question screen with Coil diagrams that open full screen.
 * Syllabus: Ch11 Internet
 */
class TestFragment : LifecycleLoggingFragment() {

    private var binding: FragmentTestBinding? = null

    private val viewModel: TestViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        val container = app.container
        object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val args = requireArguments()
                val map = args.keySet().associateWith { key -> args.get(key) }
                val savedStateHandle = androidx.lifecycle.SavedStateHandle(map)
                @Suppress("UNCHECKED_CAST")
                return TestViewModel(savedStateHandle, container.questions, container.attemptRepository) as T
            }
        }
    }

    private var timer: TestTimer? = null
    private var hasFinished = false

    private fun finishOnce() {
        if (hasFinished) return
        hasFinished = true
        viewModel.finish()
    }

    private fun renderTimer(remaining: Int) {
        val b = binding ?: return
        b.timerText.text = remaining.toLong().formatAsTimer()
        b.timerText.setTextColor(
            resources.getColor(if (remaining < 60) R.color.danger else R.color.ink, null)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentTestBinding.inflate(inflater, container, false)
        binding = b
        b.lifecycleOwner = viewLifecycleOwner
        b.viewModel = viewModel
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val args = TestFragmentArgs.fromBundle(requireArguments())
        val questions = viewModel.questions

        if (args.timed && timer == null) {
            val total = PracticeFilter.timeLimitSeconds(questions)
            val initial = viewModel.remainingSeconds.value ?: total
            timer = TestTimer(
                totalSeconds = total,
                onTick = { remaining -> viewModel.onTimerTick(remaining) },
                onFinish = { finishOnce() },
                initialSeconds = initial,
            )
            viewLifecycleOwner.lifecycle.addObserver(timer!!)
            renderTimer(initial)
        }

        if (args.timed) {
            viewModel.remainingSeconds.observe(viewLifecycleOwner) { remaining ->
                renderTimer(remaining)
                if (remaining <= 0) finishOnce()
            }
        }

        b.buttonBack.setOnClickListener { viewModel.previous(); render() }
        b.buttonNext.setOnClickListener {
            if ((viewModel.currentIndex.value ?: 0) == questions.lastIndex) confirmFinish() else {
                viewModel.next(); render()
            }
        }
        b.flagButton.setOnClickListener { viewModel.toggleFlag(); render() }
        b.gridButton.setOnClickListener { showNavigator() }
        b.responseInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                viewModel.setStudentResponse(s?.toString().orEmpty())
            }
        })

        viewModel.navigateToResult.observe(viewLifecycleOwner) { event ->
            event.getContentIfNotHandled()?.let { id ->
                timer?.cancel()
                findNavController().navigate(TestFragmentDirections.actionTestResult(id))
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmLeave()
            }
        })

        render()
        updateTimerVisibility()
    }

    private fun currentQuestion(): Question? = viewModel.currentQuestion

    private fun render() {
        val b = binding ?: return
        val q = currentQuestion() ?: return
        val idx = viewModel.currentIndex.value ?: 0
        b.questionCounter.text = getString(R.string.test_question_of, idx + 1, viewModel.questions.size)
        b.promptText.text = q.prompt
        if (q.passage.isNullOrBlank()) {
            b.passageCard.visibility = View.GONE
        } else {
            b.passageCard.visibility = View.VISIBLE
            b.passageText.text = q.passage
        }
        if (!q.imageUrl.isNullOrBlank()) {
            BindingAdapters.setImageUrl(b.questionImage, q.imageUrl)
            b.questionImage.visibility = View.VISIBLE
            b.questionImage.setOnClickListener { FullscreenImageDialog.show(childFragmentManager, q.imageUrl) }
        } else {
            b.questionImage.visibility = View.GONE
        }

        val isMc = q.type == QuestionType.MULTIPLE_CHOICE
        b.choicesGroup.visibility = if (isMc) View.VISIBLE else View.GONE
        b.responseLayout.visibility = if (isMc) View.GONE else View.VISIBLE

        if (isMc) {
            b.choicesGroup.removeAllViews()
            q.choices?.forEach { choice ->
                val card = layoutInflater.inflate(R.layout.item_choice, b.choicesGroup, false) as com.google.android.material.card.MaterialCardView
                val badge = card.findViewById<android.widget.TextView>(R.id.choiceBadge)
                val choiceText = card.findViewById<android.widget.TextView>(R.id.choiceText)
                val radio = card.findViewById<android.widget.RadioButton>(R.id.choiceRadio)
                badge.text = choice.label
                choiceText.text = choice.text
                radio.tag = choice.label
                val selected = viewModel.answers.value?.get(q.id) == choice.label
                radio.isChecked = selected
                card.isChecked = selected
                radio.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        viewModel.selectChoice(choice.label)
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
            b.responseInput.setText(viewModel.studentResponse.value.orEmpty())
        }

        val flagged = viewModel.flags.value?.contains(q.id) == true
        b.flagButton.setColorFilter(if (flagged) resources.getColor(R.color.brand_strong, null) else resources.getColor(R.color.ink, null))

        b.buttonBack.isEnabled = idx > 0
        b.buttonNext.text = if (idx == viewModel.questions.lastIndex) getString(R.string.test_finish) else getString(R.string.test_next)
    }

    private fun showNavigator() {
        val questions = viewModel.questions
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

        val recycler = androidx.recyclerview.widget.RecyclerView(requireContext())
        recycler.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 5)
        recycler.adapter = NavigatorAdapter(questions, viewModel.currentIndex.value ?: 0, viewModel.answers.value ?: emptyMap(), viewModel.flags.value ?: emptySet()) { index ->
            viewModel.setCurrentIndex(index); render(); sheet.dismiss()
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
        val unanswered = viewModel.questions.count { viewModel.answers.value?.get(it.id).isNullOrBlank() }
        val message = if (unanswered == 0) getString(R.string.test_submit_all_answered) else getString(R.string.test_submit_message, unanswered)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.test_submit_title)
            .setMessage(message)
            .setPositiveButton(R.string.test_finish) { _, _ -> finishOnce() }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun updateTimerVisibility() {
        val b = binding ?: return
        val app = requireActivity().application as RonanSatApp
        lifecycleScope.launch {
            val show = app.container.session.showTimer.first()
            b.timerText.visibility = if (show) View.VISIBLE else View.GONE
        }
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
        class Holder(val binding: com.ronansat.mobile.databinding.ItemNavigatorCellBinding) : androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = com.ronansat.mobile.databinding.ItemNavigatorCellBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return Holder(binding)
        }
        override fun getItemCount(): Int = questions.size
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val q = questions[position]
            val number = holder.binding.cellNumber
            val card = holder.binding.cellCard
            val dot = holder.binding.flagDot
            number.text = (position + 1).toString()
            if (position == current) {
                card.setCardBackgroundColor(holder.binding.root.context.getColor(R.color.brand))
                number.setTextColor(holder.binding.root.context.getColor(R.color.ink))
            } else if (answers[q.id]?.isNotBlank() == true) {
                card.setCardBackgroundColor(holder.binding.root.context.getColor(R.color.brand_tint))
                number.setTextColor(holder.binding.root.context.getColor(R.color.ink))
            } else {
                card.setCardBackgroundColor(holder.binding.root.context.getColor(R.color.surface))
                number.setTextColor(holder.binding.root.context.getColor(R.color.ink))
            }
            dot.visibility = if (flags.contains(q.id)) View.VISIBLE else View.GONE
            holder.binding.root.setOnClickListener { onSelect(position) }
        }
    }
}
