package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * A tiny unlabeled trend line. With fewer than two values it draws a flat dashed placeholder so
 * rows keep the same width.
 */
@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val placeholderColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val stroke = STROKE_WIDTH.toPx()
        val inset = stroke * 1.5f

        if (values.size < 2) {
            drawLine(
                color = placeholderColor,
                start = Offset(inset, size.height / 2f),
                end = Offset(size.width - inset, size.height / 2f),
                strokeWidth = stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_LENGTH.toPx(), DASH_LENGTH.toPx())),
            )
            return@Canvas
        }

        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0 } ?: 1.0
        val stepX = (size.width - 2 * inset) / (values.size - 1)
        fun yOf(value: Double) = (inset + (1 - (value - min) / span) * (size.height - 2 * inset)).toFloat()

        val path = Path()
        values.forEachIndexed { index, value ->
            val x = inset + index * stepX
            if (index == 0) path.moveTo(x, yOf(value)) else path.lineTo(x, yOf(value))
        }
        drawPath(path, lineColor, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(lineColor, radius = stroke * 1.4f, center = Offset(inset + (values.size - 1) * stepX, yOf(values.last())))
    }
}

private val STROKE_WIDTH = 2.dp
private val DASH_LENGTH = 4.dp
