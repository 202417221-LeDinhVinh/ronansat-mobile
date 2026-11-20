package com.ronansat.mobile.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import com.ronansat.mobile.R
import kotlin.math.min

/**
 * Circular score gauge drawn with [Paint]: a 270 degree track, a gold progress arc, the scaled score
 * centred in Stat typography and a small caption under it.
 *
 * Syllabus: Ch5 Basic GUI
 */
class ScoreRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Score currently displayed. */
    var score: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            invalidate()
        }

    /** Maximum score the ring is scaled against. */
    var maximum: Int = DEFAULT_MAXIMUM
        set(value) {
            field = if (value > 0) value else DEFAULT_MAXIMUM
            invalidate()
        }

    /** Small caption drawn under the number, for example "out of 1600". */
    var caption: String = ""
        set(value) {
            field = value
            invalidate()
        }

    private var strokeWidthPx: Float = 0f
    private var trackColor: Int = 0
    private var progressColor: Int = 0
    private var textColor: Int = 0
    private var captionColor: Int = 0

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    private val arcRect = RectF()

    init {
        captionPaint.typeface = ResourcesCompat.getFont(context, com.ronansat.mobile.R.font.dm_sans)
        val metrics = resources.displayMetrics
        context.withStyledAttributes(attrs, R.styleable.ScoreRingView, defStyleAttr, 0) {
            strokeWidthPx = getDimension(
                R.styleable.ScoreRingView_ringStrokeWidth,
                DEFAULT_STROKE_DP * metrics.density,
            )
            trackColor = getColor(
                R.styleable.ScoreRingView_ringTrackColor,
                ContextCompat.getColor(context, R.color.border),
            )
            progressColor = getColor(
                R.styleable.ScoreRingView_ringProgressColor,
                ContextCompat.getColor(context, R.color.brand),
            )
            textColor = getColor(
                R.styleable.ScoreRingView_ringTextColor,
                ContextCompat.getColor(context, R.color.ink),
            )
        }
        captionColor = ContextCompat.getColor(context, R.color.ink_muted)
        arcPaint.strokeWidth = strokeWidthPx
        textPaint.color = textColor
        textPaint.textSize = SCORE_TEXT_SP * metrics.scaledDensity
        captionPaint.color = captionColor
        captionPaint.textSize = CAPTION_TEXT_SP * metrics.scaledDensity
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desired = (DEFAULT_SIZE_DP * resources.displayMetrics.density).toInt()
        setMeasuredDimension(
            resolveSize(desired, widthMeasureSpec),
            resolveSize(desired, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = strokeWidthPx / 2f + paddingLeft
        val availableWidth = width - inset * 2 - paddingRight
        val availableHeight = height - inset * 2 - paddingTop
        val diameter = min(availableWidth, availableHeight)
        if (diameter <= 0f) return
        val left = inset + (availableWidth - diameter) / 2f
        val top = inset + (availableHeight - diameter) / 2f
        arcRect.set(left, top, left + diameter, top + diameter)

        arcPaint.color = trackColor
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, arcPaint)

        val fraction = (score.toFloat() / maximum).coerceIn(0f, 1f)
        arcPaint.color = progressColor
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * fraction, false, arcPaint)

        val centerX = arcRect.centerX()
        val centerY = arcRect.centerY()
        val scoreBaseline = centerY - (textPaint.ascent() + textPaint.descent()) / 2f -
            (captionPaint.ascent() + captionPaint.descent()) / 4f
        canvas.drawText(score.toString(), centerX, scoreBaseline, textPaint)

        if (caption.isNotEmpty()) {
            val captionBaseline = scoreBaseline +
                (textPaint.descent() - textPaint.ascent()) / 2f +
                captionPaint.textSize
            canvas.drawText(caption, centerX, captionBaseline, captionPaint)
        }
    }

    private companion object {
        const val DEFAULT_MAXIMUM = 1600
        const val DEFAULT_SIZE_DP = 180f
        const val DEFAULT_STROKE_DP = 10f
        const val SCORE_TEXT_SP = 32f
        const val CAPTION_TEXT_SP = 12f
        const val START_ANGLE = 135f
        const val SWEEP_ANGLE = 270f
    }
}
