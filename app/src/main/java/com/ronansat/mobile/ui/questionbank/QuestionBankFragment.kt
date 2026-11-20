package com.ronansat.mobile.ui.questionbank

import android.os.Bundle
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentQuestionBankBinding
import com.ronansat.mobile.domain.model.Question
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Browse the question bank.
 *
 * Syllabus: Ch6 Navigation (menus)
 */
class QuestionBankFragment : LifecycleLoggingFragment() {

    private var binding: FragmentQuestionBankBinding? = null
    private var questions: List<Question> = emptyList()
    private var selectedQuestion: Question? = null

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
        val app = requireActivity().application as RonanSatApp
        questions = app.container.questions
        b.questionList.layoutManager = LinearLayoutManager(requireContext())
        b.questionList.adapter = QuestionBankAdapter(questions) { q, anchor ->
            showOverflow(q, anchor)
        }
        registerForContextMenu(b.questionList)
    }

    override fun onCreateContextMenu(menu: ContextMenu, v: View, menuInfo: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, menuInfo)
        val inflater: MenuInflater = requireActivity().menuInflater
        inflater.inflate(R.menu.question_item, menu)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val q = selectedQuestion ?: return super.onContextItemSelected(item)
        return when (item.itemId) {
            R.id.action_copy_prompt -> {
                val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("prompt", q.prompt))
                android.widget.Toast.makeText(requireContext(), R.string.question_copied, android.widget.Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_practice_question -> true
            else -> super.onContextItemSelected(item)
        }
    }

    private fun showOverflow(q: Question, anchor: View) {
        selectedQuestion = q
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.question_item, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_copy_prompt -> {
                    val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("prompt", q.prompt))
                    android.widget.Toast.makeText(requireContext(), R.string.question_copied, android.widget.Toast.LENGTH_SHORT).show()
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

class QuestionBankAdapter(
    private val items: List<Question>,
    private val onOverflow: (Question, View) -> Unit,
) : RecyclerView.Adapter<QuestionBankAdapter.Holder>() {
    class Holder(val view: View) : RecyclerView.ViewHolder(view)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_question_bank, parent, false))
    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val q = items[position]
        holder.view.findViewById<TextView>(R.id.qbDomain).text = holder.view.context.getString(q.domain.labelRes)
        holder.view.findViewById<TextView>(R.id.qbPrompt).text = q.prompt
        val chip = holder.view.findViewById<TextView>(R.id.qbChip)
        chip.text = holder.view.context.getString(q.domain.section.labelRes)
        chip.setBackgroundResource(if (q.domain.section.name == "READING_WRITING") R.drawable.bg_tag_peach else R.drawable.bg_tag_sky)
        val overflow = holder.view.findViewById<ImageButton>(R.id.qbOverflow)
        overflow.setOnClickListener { onOverflow(q, overflow) }
        holder.view.setOnLongClickListener {
            // store selected via fragment? handled by overflow; long press shows context menu
            true
        }
    }
}
