package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.varzden.gymtracker.ui.theme.Spacing

/** Title of a group of rows; announced as a heading so screen-reader users can jump between groups. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(top = Spacing.xl, bottom = Spacing.sm)
            .semantics { heading() },
    )
}

/** Where a row sits inside a group of rows that share one rounded surface. */
enum class GroupPosition {
    ONLY, FIRST, MIDDLE, LAST;

    companion object {
        fun of(index: Int, count: Int): GroupPosition = when {
            count <= 1 -> ONLY
            index == 0 -> FIRST
            index == count - 1 -> LAST
            else -> MIDDLE
        }
    }
}

/**
 * One row of a grouped list. Similar rows share a single surface with dividers between them
 * instead of each being its own tile; each row draws only its part of the outline, so a lazy
 * list can still compose, animate and recycle rows one by one.
 */
@Composable
fun GroupedRow(position: GroupPosition, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val rounded = MaterialTheme.shapes.medium
    val shape = when (position) {
        GroupPosition.ONLY -> rounded
        GroupPosition.FIRST -> rounded.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
        GroupPosition.MIDDLE -> RectangleShape
        GroupPosition.LAST -> rounded.copy(topStart = ZeroCornerSize, topEnd = ZeroCornerSize)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            content()
            if (position == GroupPosition.FIRST || position == GroupPosition.MIDDLE) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}
