package com.varzden.gymtracker.ui.exercise

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.varzden.gymtracker.R
import com.varzden.gymtracker.ui.components.formatShortDate
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.formatWeight
import com.varzden.gymtracker.ui.theme.Spacing
import kotlin.math.max

/** The chart in its card, or [hint] while there are fewer than two points to connect. */
@Composable
fun WeightChartCard(points: List<ChartPoint>, hint: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(R.string.detail_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(Spacing.md))
            if (points.size >= 2) {
                WeightProgressChart(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT),
                )
            } else {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * A small line chart of weight over time, drawn directly on a Canvas so the app has no charting
 * dependency. Expects at least two points, oldest first.
 */
@Composable
fun WeightProgressChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    require(points.size >= 2) { "The chart needs at least two points" }

    val context = LocalContext.current
    val unit = LocalWeightUnit.current
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val pointHalo = MaterialTheme.colorScheme.surfaceContainerLow
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()

    val minWeight = points.minOf { it.weightKg }
    val maxWeight = points.maxOf { it.weightKg }
    val labels = remember(points, context, unit) {
        ChartLabels(
            max = formatWeight(context, maxWeight, unit),
            min = formatWeight(context, minWeight, unit),
            start = formatShortDate(context, points.first().timeMillis),
            end = formatShortDate(context, points.last().timeMillis),
        )
    }

    Canvas(modifier = modifier) {
        val maxLabel = textMeasurer.measure(labels.max, labelStyle)
        val minLabel = textMeasurer.measure(labels.min, labelStyle)
        val startLabel = textMeasurer.measure(labels.start, labelStyle)
        val endLabel = textMeasurer.measure(labels.end, labelStyle)

        val dotRadius = DOT_RADIUS.toPx()
        val chartLeft = max(maxLabel.size.width, minLabel.size.width) + LABEL_GAP.toPx()
        val chartRight = size.width - dotRadius - EDGE_INSET.toPx()
        val chartTop = maxLabel.size.height / 2f + dotRadius
        val chartBottom = size.height - startLabel.size.height - AXIS_GAP.toPx()
        val chartWidth = chartRight - chartLeft
        val chartHeight = chartBottom - chartTop

        // Leave headroom above and below so the extreme points do not sit on the chart edge.
        val span = (maxWeight - minWeight).takeIf { it > 0 } ?: max(maxWeight * 0.1, 1.0)
        val yMin = minWeight - span * 0.15
        val yMax = maxWeight + span * 0.15
        val tMin = points.first().timeMillis
        val tRange = (points.last().timeMillis - tMin).coerceAtLeast(1L)

        fun xOf(timeMillis: Long): Float = chartLeft + (timeMillis - tMin).toFloat() / tRange * chartWidth
        fun yOf(weight: Double): Float = (chartTop + (1 - (weight - yMin) / (yMax - yMin)) * chartHeight).toFloat()

        // Reference lines + labels at the best and lowest weight.
        val dash = PathEffect.dashPathEffect(floatArrayOf(GRID_DASH.toPx(), GRID_DASH.toPx()))
        listOf(maxWeight to maxLabel, minWeight to minLabel).distinctBy { it.first }.forEach { (weight, label) ->
            val y = yOf(weight)
            drawLine(gridColor, Offset(chartLeft, y), Offset(chartRight, y), strokeWidth = GRID_STROKE.toPx(), pathEffect = dash)
            drawText(label, topLeft = Offset(0f, y - label.size.height / 2f))
        }
        drawText(startLabel, topLeft = Offset(chartLeft, size.height - startLabel.size.height))
        drawText(endLabel, topLeft = Offset(chartRight - endLabel.size.width, size.height - endLabel.size.height))

        val linePath = Path().apply {
            points.forEachIndexed { index, point ->
                val x = xOf(point.timeMillis)
                val y = yOf(point.weightKg)
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(xOf(points.last().timeMillis), chartBottom)
            lineTo(xOf(tMin), chartBottom)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                startY = chartTop,
                endY = chartBottom,
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = LINE_STROKE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (points.size <= MAX_DOTS) {
            points.forEach { point ->
                val center = Offset(xOf(point.timeMillis), yOf(point.weightKg))
                drawCircle(pointHalo, radius = dotRadius + HALO_WIDTH.toPx(), center = center)
                drawCircle(lineColor, radius = dotRadius, center = center)
            }
        }
    }
}

private data class ChartLabels(val max: String, val min: String, val start: String, val end: String)

private const val MAX_DOTS = 40

private val CHART_HEIGHT = 180.dp

private val DOT_RADIUS = 4.dp
private val HALO_WIDTH = 1.5.dp
private val LINE_STROKE = 2.5.dp
private val GRID_STROKE = 1.dp
private val GRID_DASH = 6.dp
private val LABEL_GAP = 12.dp
private val AXIS_GAP = 8.dp
private val EDGE_INSET = 2.dp
