package com.ronansat.mobile.ui.common

import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * 1dp hairline divider for lists.
 * Syllabus: Ch10 Advanced RecyclerView
 */
class BorderItemDecoration : RecyclerView.ItemDecoration() {
    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val paint = android.graphics.Paint().apply {
            color = parent.context.getColor(com.ronansat.mobile.R.color.border)
            strokeWidth = parent.context.resources.getDimensionPixelSize(com.ronansat.mobile.R.dimen.hairline).toFloat()
        }
        for (i in 0 until parent.childCount - 1) {
            val child = parent.getChildAt(i)
            val y = child.bottom.toFloat()
            canvas.drawLine(child.left.toFloat(), y, child.right.toFloat(), y, paint)
        }
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        outRect.bottom = parent.context.resources.getDimensionPixelSize(com.ronansat.mobile.R.dimen.hairline)
    }
}
