package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.ui.theme.tabular

/** A headline number and what it counts. */
data class Stat(val label: String, val value: String)

/**
 * A few headline numbers. Normally tiles side by side with the number on top; when text is
 * cramped they become one tile with a line per number, so no value is ever cut off.
 */
@Composable
fun StatRow(stats: List<Stat>, modifier: Modifier = Modifier) {
    if (isTextCramped()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
            ) {
                stats.forEach { stat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                    ) {
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stat.value,
                            style = MaterialTheme.typography.titleLarge.tabular,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.padding(start = Spacing.md),
                        )
                    }
                }
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), modifier = modifier) {
            stats.forEach { stat -> StatTile(stat, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun StatTile(stat: Stat, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md)) {
            Text(
                text = stat.value,
                style = MaterialTheme.typography.titleLarge.tabular,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stat.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
