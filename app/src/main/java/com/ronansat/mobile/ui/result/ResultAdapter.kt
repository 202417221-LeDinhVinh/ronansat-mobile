package com.ronansat.mobile.ui.result

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.databinding.ItemDomainRowBinding
import com.ronansat.mobile.databinding.ItemResultScoreHeaderBinding
import com.ronansat.mobile.databinding.ItemReviewRowBinding
import com.ronansat.mobile.databinding.ItemSectionHeaderBinding

/**
 * Multi view-type adapter for the result screen.
 * Syllabus: Ch10 Advanced RecyclerView
 */
class ResultAdapter : ListAdapter<ResultListItem, ResultAdapter.Holder>(Diff()) {

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is ResultListItem.ScoreHeader -> 0
        is ResultListItem.DomainRow -> 1
        is ResultListItem.SectionHeader -> 2
        is ResultListItem.QuestionReview -> 3
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> Holder.ScoreHeader(ItemResultScoreHeaderBinding.inflate(inflater, parent, false))
            1 -> Holder.Domain(ItemDomainRowBinding.inflate(inflater, parent, false))
            2 -> Holder.Section(ItemSectionHeaderBinding.inflate(inflater, parent, false))
            else -> Holder.Question(ItemReviewRowBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is Holder.ScoreHeader -> {
                val header = item as ResultListItem.ScoreHeader
                holder.binding.resultScoreRing.score = header.total
                holder.binding.resultScoreRing.caption = holder.binding.root.context.getString(com.ronansat.mobile.R.string.result_out_of)
                holder.binding.resultRwScore.text = holder.binding.root.context.getString(com.ronansat.mobile.R.string.result_rw_tile) + " " + header.rwScaled
                holder.binding.resultMathScore.text = holder.binding.root.context.getString(com.ronansat.mobile.R.string.result_math_tile) + " " + header.mathScaled
            }
            is Holder.Domain -> {
                val row = item as ResultListItem.DomainRow
                holder.binding.domainName.text = holder.binding.root.context.getString(row.domain.labelRes)
                holder.binding.domainCount.text = "${row.correct}/${row.total} · ${row.accuracy}%"
            }
            is Holder.Section -> {
                val section = item as ResultListItem.SectionHeader
                holder.binding.sectionHeaderText.text = section.title
            }
            is Holder.Question -> {
                val review = item as ResultListItem.QuestionReview
                holder.binding.reviewStatus.text = if (review.correct) "✓" else "✗"
                holder.binding.reviewPrompt.text = review.question.prompt
                holder.binding.reviewAnswer.text = holder.binding.root.context.getString(
                    com.ronansat.mobile.R.string.result_review_answer,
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
        }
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
        class Domain(val binding: ItemDomainRowBinding) : Holder(binding.root)
        class Section(val binding: ItemSectionHeaderBinding) : Holder(binding.root)
        class Question(val binding: ItemReviewRowBinding) : Holder(binding.root)
    }

    class Diff : DiffUtil.ItemCallback<ResultListItem>() {
        override fun areItemsTheSame(oldItem: ResultListItem, newItem: ResultListItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ResultListItem, newItem: ResultListItem): Boolean =
            oldItem == newItem
    }
}
