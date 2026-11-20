package com.ronansat.mobile.ui.questionbank

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentQuestionBankBinding
import com.ronansat.mobile.databinding.ItemQuestionBankBinding
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.ui.common.FullscreenImageDialog
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Offline-first question browser with pull-to-refresh and a toolbar Sync action.
 * Syllabus: Ch10 Advanced RecyclerView
 * Syllabus: Ch11 Internet
 */
class QuestionBankFragment : LifecycleLoggingFragment() {

    private var binding: FragmentQuestionBankBinding? = null
    private var gridMode = false

    private val viewModel: QuestionBankViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                @Suppress("UNCHECKED_CAST")
                return QuestionBankViewModel(app.container) as T
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentQuestionBankBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        val adapter = QuestionBankAdapter(
            onOverflow = { q, anchor -> showOverflow(q, anchor) },
            onImage = { q -> FullscreenImageDialog.show(childFragmentManager, q.imageUrl) },
        )
        b.questionList.adapter = adapter
        applyLayoutManager(b.questionList)

        viewModel.items.observe(viewLifecycleOwner) { questions ->
            adapter.submitList(buildItems(questions))
        }

        b.swipeRefresh.setOnRefreshListener { viewModel.sync() }
        viewModel.syncing.observe(viewLifecycleOwner) { syncing ->
            b.syncProgress.visibility = if (syncing) View.VISIBLE else View.GONE
            b.swipeRefresh.isRefreshing = syncing
        }
        viewModel.syncMessage.observe(viewLifecycleOwner) { event ->
            event.getContentIfNotHandled()?.let { message ->
                Snackbar.make(b.root, message, Snackbar.LENGTH_LONG).show()
            }
        }

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_question_bank, menu)
                val searchItem = menu.findItem(R.id.action_search)
                val searchView = searchItem.actionView as? SearchView
                searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String?): Boolean = false
                    override fun onQueryTextChange(newText: String?): Boolean {
                        viewModel.search(newText.orEmpty())
                        return true
                    }
                })
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_toggle_grid -> {
                        gridMode = !gridMode
                        applyLayoutManager(b.questionList)
                        true
                    }
                    R.id.action_sync -> {
                        viewModel.sync()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun applyLayoutManager(recycler: RecyclerView) {
        if (gridMode) {
            val glm = GridLayoutManager(requireContext(), 2)
            glm.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    val item = (recycler.adapter as? QuestionBankAdapter)?.currentList?.getOrNull(position)
                    return if (item is QbItem.Header) 2 else 1
                }
            }
            recycler.layoutManager = glm
        } else {
            recycler.layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun buildItems(questions: List<Question>): List<QbItem> {
        val result = mutableListOf<QbItem>()
        Section.entries.forEach { section ->
            val qs = questions.filter { it.section == section }
            if (qs.isNotEmpty()) {
                result += QbItem.Header(section)
                qs.forEach { result += QbItem.Card(it) }
            }
        }
        return result
    }

    private fun showOverflow(q: Question, anchor: View) {
        val popup = android.widget.PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.question_item, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_copy_prompt -> {
                    val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("prompt", q.prompt))
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}

sealed class QbItem {
    data class Header(val section: Section) : QbItem()
    data class Card(val question: Question) : QbItem()
}

class QuestionBankAdapter(
    private val onOverflow: (Question, View) -> Unit,
    private val onImage: (Question) -> Unit,
) : androidx.recyclerview.widget.ListAdapter<QbItem, QuestionBankAdapter.Holder>(Diff()) {
    class Holder(val view: View) : RecyclerView.ViewHolder(view)
    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is QbItem.Header -> 0
        is QbItem.Card -> 1
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = if (viewType == 0) R.layout.item_section_header else R.layout.item_question_bank
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }
    override fun onBindViewHolder(holder: Holder, position: Int) {
        when (val item = getItem(position)) {
            is QbItem.Header -> {
                holder.view.findViewById<android.widget.TextView>(R.id.sectionHeaderText).text = holder.view.context.getString(item.section.labelRes)
            }
            is QbItem.Card -> {
                val q = item.question
                val binding = ItemQuestionBankBinding.bind(holder.view)
                binding.item = q
                binding.qbDomain.text = holder.view.context.getString(q.domain.labelRes)
                binding.qbPrompt.text = q.prompt
                binding.qbChip.text = holder.view.context.getString(q.domain.section.labelRes)
                binding.qbChip.setBackgroundResource(if (q.domain.section.name == "READING_WRITING") R.drawable.bg_tag_peach else R.drawable.bg_tag_sky)
                binding.qbOverflow.setOnClickListener { onOverflow(q, binding.qbOverflow) }
                binding.qbImage.setOnClickListener { onImage(q) }
            }
        }
    }
    class Diff : androidx.recyclerview.widget.DiffUtil.ItemCallback<QbItem>() {
        override fun areItemsTheSame(old: QbItem, new: QbItem): Boolean =
            when {
                old is QbItem.Header && new is QbItem.Header -> old.section == new.section
                old is QbItem.Card && new is QbItem.Card -> old.question.id == new.question.id
                else -> false
            }
        override fun areContentsTheSame(old: QbItem, new: QbItem): Boolean = old == new
    }
}
