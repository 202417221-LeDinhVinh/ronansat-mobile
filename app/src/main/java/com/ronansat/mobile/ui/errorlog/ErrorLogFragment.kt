package com.ronansat.mobile.ui.errorlog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.data.local.AttemptStore
import com.ronansat.mobile.databinding.FragmentErrorLogBinding
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Questions answered incorrectly across attempts.
 *
 * Syllabus: Ch5 Basic GUI
 */
class ErrorLogFragment : LifecycleLoggingFragment() {

    private var binding: FragmentErrorLogBinding? = null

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
        val app = requireActivity().application as RonanSatApp
        val questionsById = app.container.questions.associateBy { it.id }
        val wrong = linkedSetOf<String>()
        AttemptStore.all().forEach { attempt ->
            attempt.questionIds.forEach { qid ->
                val q = questionsById[qid]
                if (q != null && !q.isCorrect(attempt.answers[qid])) {
                    wrong += qid
                }
            }
        }
        val wrongQuestions = wrong.mapNotNull { questionsById[it] }
        b.emptyState.visibility = if (wrongQuestions.isEmpty()) View.VISIBLE else View.GONE
        b.errorList.layoutManager = LinearLayoutManager(requireContext())
        b.errorList.adapter = ErrorAdapter(wrongQuestions)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}

class ErrorAdapter(private val items: List<Question>) :
    RecyclerView.Adapter<ErrorAdapter.Holder>() {
    class Holder(val view: View) : RecyclerView.ViewHolder(view)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_error_row, parent, false))
    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val q = items[position]
        holder.view.findViewById<TextView>(R.id.errorPrompt).text = q.prompt
        holder.view.findViewById<TextView>(R.id.errorDomain).text = holder.view.context.getString(q.domain.labelRes)
    }
}
