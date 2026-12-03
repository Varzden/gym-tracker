package com.varzden.gymtracker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.varzden.gymtracker.R
import com.varzden.gymtracker.timer.RestTimerState
import com.varzden.gymtracker.ui.theme.Spacing
import java.util.Locale

/**
 * Bottom bar showing the rest countdown between sets. It animates in when a rest starts,
 * switches to a "rest over" banner at zero and disappears once that is acknowledged.
 */
@Composable
fun RestTimerBar(
    state: RestTimerState,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** True when nothing sits below the bar, so it must keep clear of the system navigation bar itself. */
    padNavigationBar: Boolean = true,
) {
    // Keep rendering the last non-idle state while the bar animates out.
    var lastShown by remember { mutableStateOf<RestTimerState>(RestTimerState.Finished) }
    if (state != RestTimerState.Idle) lastShown = state

    AnimatedVisibility(
        visible = state != RestTimerState.Idle,
        enter = expandVertically(expandFrom = Alignment.Bottom),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = modifier,
    ) {
        val insets = if (padNavigationBar) WindowInsets.navigationBars.only(WindowInsetsSides.Bottom) else WindowInsets(0)
        when (val shown = lastShown) {
            is RestTimerState.Running -> RunningBar(shown, insets, onExtend, onSkip)
            else -> FinishedBar(insets, onDismiss)
        }
    }
}

@Composable
private fun RunningBar(state: RestTimerState.Running, insets: WindowInsets, onExtend: () -> Unit, onSkip: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets),
        ) {
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rest_timer_running_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatRemaining(state.remainingSeconds),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(onClick = onExtend) { Text(stringResource(R.string.action_add_thirty_seconds)) }
                TextButton(onClick = onSkip) { Text(stringResource(R.string.action_skip)) }
            }
        }
    }
}

@Composable
private fun FinishedBar(insets: WindowInsets, onDismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets)
                .padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.md, bottom = Spacing.md),
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rest_timer_finished_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.rest_timer_finished_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_ok), color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

/** "1:30" for 90 seconds. */
fun formatRemaining(totalSeconds: Int): String =
    String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60, totalSeconds % 60)
