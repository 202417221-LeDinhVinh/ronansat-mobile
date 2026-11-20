package com.ronansat.mobile.ui.result

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.R
import com.ronansat.mobile.databinding.ItemResultDomainTableBinding
import com.ronansat.mobile.databinding.ItemResultFooterBinding
import com.ronansat.mobile.databinding.ItemResultScoreHeaderBinding
import com.ronansat.mobile.databinding.ItemReviewRowBinding
import com.ronansat.mobile.databinding.ItemSectionHeaderBinding
import com.ronansat.mobile.domain.model.DomainScore

/**
 * Multi view-type adapter: one score header, one TableLayout breakdown, review sections and a
 * single action footer.
 * Syllabus: Ch10 Advanced RecyclerView
 * Syllabus: Ch5 Basic GUI (TableLayout breakdown)
 */
class ResultAdapter(
    private val onPracticeAgain: () -> Unit,
    private val onReviewMistakes: () -> Unit,
    private val onShareScore: () -> Unit,
) : ListAdapter<ResultListItem, ResultAdapter.Holder>(Diff()) {

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is ResultListItem.ScoreHeader -> 0
        is ResultListItem.DomainTable -> 1
        is ResultListItem.SectionHeader -> 2
        is ResultListItem.QuestionReview -> 3
        ResultListItem.Footer -> 4
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> Holder.ScoreHeader(ItemResultScoreHeaderBinding.inflate(inflater, parent, false))
            1 -> Holder.DomainTable(ItemResultDomainTableBinding.inflate(inflater, parent, false))
            2 -> Holder.Section(ItemSectionHeaderBinding.inflate(inflater, parent, false))
            3 -> Holder.Question(ItemReviewRowBinding.inflate(inflater, parent, false))
            else -> Holder.Footer(ItemResultFooterBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is Holder.ScoreHeader -> {
                val header = item as ResultListItem.ScoreHeader
                val context = holder.binding.root.context
                holder.binding.resultScoreRing.score = header.total
                holder.binding.resultScoreRing.caption = context.getString(R.string.result_out_of)
                holder.binding.resultRwScore.text = header.rwScaled.toString()
                holder.binding.resultMathScore.text = header.mathScaled.toString()
                holder.binding.resultAccuracy.text = context.getString(R.string.result_accuracy, "${header.accuracy}%")
            }
            is Holder.DomainTable -> {
                val table = item as ResultListItem.DomainTable
                buildTable(holder.binding.domainTable, table.domainScores)
            }
            is Holder.Section -> {
                holder.binding.sectionHeaderText.text = (item as ResultListItem.SectionHeader).title
            }
            is Holder.Question -> {
                val review = item as ResultListItem.QuestionReview
                val context = holder.binding.root.context
                holder.binding.reviewStatus.setImageResource(
                    if (review.correct) R.drawable.ic_review_correct else R.drawable.ic_review_wrong
                )
                holder.binding.reviewStatus.contentDescription = context.getString(
                    if (review.correct) R.string.result_label_correct else R.string.result_label_wrong
                )
                holder.binding.reviewPrompt.text = review.question.prompt
                holder.binding.reviewAnswer.text = context.getString(
                    R.string.result_review_answer,
                    review.userAnswer ?: "-",
                    review.question.correctAnswer,
                )
                holder.binding.reviewExplanation.text = review.question.explanation
                holder.binding.reviewExplanation.visibility =
                    if (review.expanded) android.view.View.VISIBLE else android.view.View.GONE
                holder.binding.root.setOnClickListener {
                    val pos = holder.bindingAdapterPosition
                    if (pos != RecyclerView.NO_POSITION) toggle(pos)
                }
            }
            is Holder.Footer -> {
                holder.binding.buttonPracticeAgain.setOnClickListener { onPracticeAgain() }
                holder.binding.buttonReviewMistakes.setOnClickListener { onReviewMistakes() }
                holder.binding.buttonShareScore.setOnClickListener { onShareScore() }
            }
        }
    }

    private fun buildTable(table: TableLayout, scores: List<DomainScore>) {
        table.removeAllViews()
        val context = table.context
        val padding = context.resources.getDimensionPixelSize(R.dimen.space_2)
        val header = TableRow(context)
        header.setBackgroundColor(context.getColor(R.color.surface_inset))
        listOf(R.string.result_table_domain, R.string.result_table_correct, R.string.result_table_total, R.string.result_table_accuracy)
            .forEach { res ->
                val tv = TextView(context)
                tv.text = context.getString(res)
                tv.setTextAppearance(R.style.TextAppearance_RonanSat_Caption)
                tv.setPadding(padding, padding, padding, padding)
                header.addView(tv)
            }
        table.addView(header)

        scores.forEach { score ->
            val row = TableRow(context)
            val name = TextView(context)
            name.text = context.getString(score.domain.labelRes)
            name.setTextAppearance(R.style.TextAppearance_RonanSat_Body)
            val correct = numberCell(context, score.correct.toString())
            val total = numberCell(context, score.total.toString())
            val accuracy = numberCell(context, "${(score.accuracy * 100).toInt()}%")
            row.addView(name)
            row.addView(correct)
            row.addView(total)
            row.addView(accuracy)
            table.addView(row)
            val divider = android.view.View(context)
            divider.layoutParams = TableLayout.LayoutParams(
                TableLayout.LayoutParams.MATCH_PARENT,
                context.resources.getDimensionPixelSize(R.dimen.hairline),
            )
            divider.setBackgroundColor(context.getColor(R.color.border))
            table.addView(divider)
        }
    }

    private fun numberCell(context: android.content.Context, text: String): TextView = TextView(context).apply {
        this.text = text
        setTextAppearance(R.style.TextAppearance_RonanSat_BodyMuted)
    }

    private fun toggle(position: Int) {
        val current = currentList.toMutableList()
        val item = current[position]
        if (item is ResultListItem.QuestionReview) {
            current[position] = item.copy(expanded = !item.expanded)
            submitList(current)
        }
    }

    sealed class Holder(view: android.view.View) : RecyclerView.ViewHolder(view) {
        class ScoreHeader(val binding: ItemResultScoreHeaderBinding) : Holder(binding.root)
        class DomainTable(val binding: ItemResultDomainTableBinding) : Holder(binding.root)
        class Section(val binding: ItemSectionHeaderBinding) : Holder(binding.root)
        class Question(val binding: ItemReviewRowBinding) : Holder(binding.root)
        class Footer(val binding: ItemResultFooterBinding) : Holder(binding.root)
    }

    class Diff : DiffUtil.ItemCallback<ResultListItem>() {
        override fun areItemsTheSame(oldItem: ResultListItem, newItem: ResultListItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ResultListItem, newItem: ResultListItem): Boolean =
            oldItem == newItem
    }
}
