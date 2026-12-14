package com.ronansat.mobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ronansat.mobile.R

/**
 * Warm Studio score ring drawn on [Canvas]: a 270-degree track with the gold progress sweep,
 * the score in display type and an "out of 1600" caption.
 * Syllabus: Ch6 Compose Canvas drawing
 */
@Composable
fun ScoreRing(
    score: Int,
    maximum: Int = 1600,
    caption: String = stringResource(R.string.result_out_of),
    size: Dp = 180.dp,
    modifier: Modifier = Modifier,
) {
    val sweepTarget = if (maximum <= 0) 0f else (score.coerceIn(0, maximum).toFloat() / maximum) * 270f
    val sweep by animateFloatAsState(targetValue = sweepTarget, label = "score_sweep")
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.result_out_of)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$score $description" },
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
                size = Size(size.toPx(), size.toPx()),
            )
            drawArc(
                color = progressColor,
                startAngle = 135f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke,
                size = Size(size.toPx(), size.toPx()),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "$score", style = MaterialTheme.typography.displayMedium)
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
