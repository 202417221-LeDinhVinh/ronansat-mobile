package com.ronansat.mobile.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentHistoryBinding
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment
import com.ronansat.mobile.data.local.db.AttemptEntity

class HistoryFragment : LifecycleLoggingFragment() {

    private var binding: FragmentHistoryBinding? = null

    private val viewModel: HistoryViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                @Suppress("UNCHECKED_CAST")
                return HistoryViewModel(app.container) as T
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentHistoryBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        b.historyList.layoutManager = LinearLayoutManager(requireContext())
        val adapter = HistoryAdapter { attempt ->
            findNavController().navigate(
                R.id.resultFragment,
                Bundle().apply { putLong("attemptId", attempt.id) }
            )
        }
        b.historyList.adapter = adapter

        viewModel.attempts.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            b.emptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean = false
            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val position = vh.bindingAdapterPosition
                val item = adapter.currentList.getOrNull(position) ?: return
                val repo = (requireActivity().application as RonanSatApp).container.attemptRepository
                lifecycleScope.launch {
                    val backup = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        repo.getWithAnswers(item.id)
                    }
                    repo.delete(item.id)
                    Snackbar.make(b.root, R.string.settings_history_cleared, Snackbar.LENGTH_LONG)
                        .setAction(R.string.common_cancel) {
                            lifecycleScope.launch {
                                if (backup != null) repo.restore(backup.attempt, backup.answers)
                            }
                        }.show()
                }
            }
        })
        touchHelper.attachToRecyclerView(b.historyList)

        b.swipeRefresh.setOnRefreshListener {
            viewModel.attempts.value?.let { adapter.submitList(it) }
            b.swipeRefresh.isRefreshing = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}

class HistoryAdapter(
    private val onClick: (AttemptEntity) -> Unit,
) : androidx.recyclerview.widget.ListAdapter<AttemptEntity, HistoryAdapter.Holder>(Diff()) {
    class Holder(val binding: com.ronansat.mobile.databinding.ItemHistoryRowBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = com.ronansat.mobile.databinding.ItemHistoryRowBinding.inflate(inflater, parent, false)
        return Holder(binding)
    }
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val attempt = getItem(position)
        holder.binding.item = attempt
        holder.binding.historyCount.text =
            holder.binding.root.context.getString(R.string.history_item_questions, attempt.totalCount)
        holder.binding.root.setOnClickListener { onClick(attempt) }
        holder.binding.executePendingBindings()
    }
    class Diff : androidx.recyclerview.widget.DiffUtil.ItemCallback<AttemptEntity>() {
        override fun areItemsTheSame(old: AttemptEntity, new: AttemptEntity): Boolean = old.id == new.id
        override fun areContentsTheSame(old: AttemptEntity, new: AttemptEntity): Boolean = old == new
    }
}

private fun AttemptEntity.questionIdsPlaceholder(): Int = totalCount
