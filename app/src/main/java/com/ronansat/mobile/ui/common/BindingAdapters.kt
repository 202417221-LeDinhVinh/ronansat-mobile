package com.ronansat.mobile.ui.common

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.databinding.BindingAdapter
import com.google.android.material.card.MaterialCardView
import com.ronansat.mobile.R
import com.ronansat.mobile.domain.model.Section
import com.ronansat.mobile.util.formatAsTimer

/**
 * Data-binding adapters for shared UI states.
 * Syllabus: Ch8 UI architecture
 */
object BindingAdapters {

    @JvmStatic
    @BindingAdapter("visibleIf")
    fun setVisibleIf(view: View, visible: Boolean) {
        view.visibility = if (visible) View.VISIBLE else View.GONE
    }

    @JvmStatic
    @BindingAdapter("sectionTag")
    fun setSectionTag(view: TextView, section: Section?) {
        if (section == null) {
            view.text = ""
            view.background = null
            return
        }
        view.text = view.context.getString(section.labelRes)
        view.setBackgroundResource(
            if (section == Section.READING_WRITING) R.drawable.bg_tag_peach else R.drawable.bg_tag_sky
        )
    }

    @JvmStatic
    @BindingAdapter("scoreText")
    fun setScoreText(view: TextView, score: Int) {
        view.text = score.toString()
    }

    @JvmStatic
    @BindingAdapter("answerState")
    fun setAnswerState(card: MaterialCardView, state: String?) {
        when (state) {
            "selected" -> {
                card.setCardBackgroundColor(card.context.getColor(R.color.brand_tint))
                card.strokeColor = card.context.getColor(R.color.brand)
                card.strokeWidth = card.context.resources.getDimensionPixelSize(R.dimen.hairline)
            }
            "correct" -> {
                card.strokeColor = card.context.getColor(R.color.success)
                card.strokeWidth = card.context.resources.getDimensionPixelSize(R.dimen.hairline)
            }
            "wrong" -> {
                card.strokeColor = card.context.getColor(R.color.danger)
                card.strokeWidth = card.context.resources.getDimensionPixelSize(R.dimen.hairline)
            }
            else -> {
                card.setCardBackgroundColor(card.context.getColor(R.color.surface))
                card.strokeColor = card.context.getColor(R.color.border)
                card.strokeWidth = card.context.resources.getDimensionPixelSize(R.dimen.hairline)
            }
        }
    }

    @JvmStatic
    @BindingAdapter("imageUrl")
    fun setImageUrl(view: ImageView, url: String?) {
        if (url.isNullOrBlank()) {
            view.setImageResource(R.drawable.ic_launcher_foreground)
            view.visibility = View.GONE
        } else {
            view.setImageResource(R.drawable.ic_launcher_foreground)
            view.visibility = View.VISIBLE
        }
    }

    @JvmStatic
    @BindingAdapter("formattedTimer")
    fun setFormattedTimer(view: TextView, seconds: Int) {
        view.text = seconds.toLong().formatAsTimer()
    }
}
