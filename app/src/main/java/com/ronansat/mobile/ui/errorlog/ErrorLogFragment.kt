package com.ronansat.mobile.ui.errorlog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentErrorLogBinding
import com.ronansat.mobile.domain.model.Domain
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.BindingAdapters
import com.ronansat.mobile.ui.common.BorderItemDecoration
import com.ronansat.mobile.ui.common.FullscreenImageDialog
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import com.ronansat.mobile.data.local.db.WrongAnswerRow

/**
 * Wrong-answer review with multi-view-type headers and Coil diagram previews.
 * Syllabus: Ch11 Internet
 */
class ErrorLogFragment : LifecycleLoggingFragment() {

    private var binding: FragmentErrorLogBinding? = null

    private val viewModel: ErrorLogViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                @Suppress("UNCHECKED_CAST")
                return ErrorLogViewModel(app.container) as T
            }
        }
    }

    private var filter: Section? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentErrorLogBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        b.errorList.layoutManager = LinearLayoutManager(requireContext())
        b.errorList.addItemDecoration(BorderItemDecoration())
        val adapter = ErrorAdapter { row -> showDetail(row) }
        b.errorList.adapter = adapter

        b.errorFilterChips.setOnCheckedStateChangeListener { _, checkedIds ->
            filter = when (checkedIds.firstOrNull()) {
                R.id.chipRw -> Section.READING_WRITING
                R.id.chipMath -> Section.MATH
                else -> null
            }
            render(adapter)
        }

        viewModel.wrongAnswers.observe(viewLifecycleOwner) { render(adapter, it) }
    }

    private fun render(adapter: ErrorAdapter, rows: List<WrongAnswerRow> = viewModel.wrongAnswers.value.orEmpty()) {
        val distinct = rows.distinctBy { it.questionId }
            .filter { row -> filter == null || Domain.valueOf(row.domain).section == filter }
        val items = mutableListOf<ErrorListItem>()
        Domain.entries.forEach { domain ->
            val inDomain = distinct.filter { Domain.valueOf(it.domain) == domain }
            if (inDomain.isNotEmpty()) {
                items += ErrorListItem.Header(requireContext().getString(domain.labelRes))
                inDomain.forEach { items += ErrorListItem.Row(it) }
            }
        }
        adapter.submitList(items)
        binding?.emptyState?.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showDetail(row: WrongAnswerRow) {
        val dialog = BottomSheetDialog(requireContext())
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(
                resources.getDimensionPixelSize(R.dimen.page_gutter),
                resources.getDimensionPixelSize(R.dimen.page_gutter),
                resources.getDimensionPixelSize(R.dimen.page_gutter),
                resources.getDimensionPixelSize(R.dimen.page_gutter),
            )
        }
        container.addView(android.widget.TextView(requireContext()).apply {
            text = row.questionId
            setTextAppearance(R.style.TextAppearance_RonanSat_Caption)
        })
        container.addView(android.widget.TextView(requireContext()).apply {
            text = row.prompt
            setTextAppearance(R.style.TextAppearance_RonanSat_Body)
        })
        container.addView(android.widget.TextView(requireContext()).apply {
            text = row.explanation
            setTextAppearance(R.style.TextAppearance_RonanSat_BodyMuted)
        })
        if (!row.imageUrl.isNullOrBlank()) {
            container.addView(android.widget.ImageView(requireContext()).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.about_photo_height),
                ).apply { topMargin = resources.getDimensionPixelSize(R.dimen.space_2) }
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                contentDescription = getString(R.string.test_image_description)
                BindingAdapters.setImageUrl(this, row.imageUrl)
                setOnClickListener { FullscreenImageDialog.show(childFragmentManager, row.imageUrl) }
            })
        }
        container.addView(com.google.android.material.button.MaterialButton(requireContext()).apply {
            text = getString(R.string.error_practice_these)
            setOnClickListener {
                findNavController().navigate(
                    R.id.testFragment,
                    Bundle().apply { putStringArray("questionIds", arrayOf(row.questionId)) }
                )
                dialog.dismiss()
            }
        })
        dialog.setContentView(container)
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}

sealed class ErrorListItem {
    data class Header(val title: String) : ErrorListItem()
    data class Row(val row: WrongAnswerRow) : ErrorListItem()
}

class ErrorAdapter(
    private val onClick: (WrongAnswerRow) -> Unit,
) : androidx.recyclerview.widget.ListAdapter<ErrorListItem, ErrorAdapter.Holder>(Diff()) {
    class Holder(val view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view)
    override fun getItemViewType(position: Int): Int = if (getItem(position) is ErrorListItem.Header) 0 else 1
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = if (viewType == 0) R.layout.item_section_header else R.layout.item_error_row
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }
    override fun onBindViewHolder(holder: Holder, position: Int) {
        when (val item = getItem(position)) {
            is ErrorListItem.Header -> holder.view.findViewById<android.widget.TextView>(R.id.sectionHeaderText).text = item.title
            is ErrorListItem.Row -> {
                holder.view.findViewById<android.widget.TextView>(R.id.errorPrompt).text = item.row.prompt
                holder.view.findViewById<android.widget.TextView>(R.id.errorDomain).text =
                    holder.view.context.getString(Domain.valueOf(item.row.domain).labelRes)
                holder.view.setOnClickListener { onClick(item.row) }
            }
        }
    }
    class Diff : androidx.recyclerview.widget.DiffUtil.ItemCallback<ErrorListItem>() {
        override fun areItemsTheSame(old: ErrorListItem, new: ErrorListItem): Boolean =
            when {
                old is ErrorListItem.Header && new is ErrorListItem.Header -> old.title == new.title
                old is ErrorListItem.Row && new is ErrorListItem.Row -> old.row.questionId == new.row.questionId
                else -> false
            }
        override fun areContentsTheSame(old: ErrorListItem, new: ErrorListItem): Boolean = old == new
    }
}
