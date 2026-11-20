package com.ronansat.mobile.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.R
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.databinding.FragmentHistoryBinding
import com.ronansat.mobile.domain.model.Attempt
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Past attempts list.
 *
 * Syllabus: Ch5 Basic GUI
 * Syllabus: Ch6 Navigation
 */
class HistoryFragment : LifecycleLoggingFragment() {

    private var binding: FragmentHistoryBinding? = null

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
        val attempts = AttemptStore.all()
        b.emptyState.visibility = if (attempts.isEmpty()) View.VISIBLE else View.GONE
        b.historyList.layoutManager = LinearLayoutManager(requireContext())
        b.historyList.adapter = HistoryAdapter(attempts) { attempt ->
            findNavController().navigate(
                R.id.resultFragment,
                Bundle().apply { putLong("attemptId", attempt.id) }
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}

class HistoryAdapter(
    private val items: List<Attempt>,
    private val onClick: (Attempt) -> Unit,
) : RecyclerView.Adapter<HistoryAdapter.Holder>() {
    class Holder(val view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_history_row, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val attempt = items[position]
        holder.view.findViewById<TextView>(R.id.historyScore).text =
            holder.view.context.getString(R.string.history_item_score, 0)
        holder.view.findViewById<TextView>(R.id.historyCount).text =
            holder.view.context.getString(R.string.history_item_questions, attempt.questionIds.size)
        holder.view.setOnClickListener { onClick(attempt) }
    }
}
