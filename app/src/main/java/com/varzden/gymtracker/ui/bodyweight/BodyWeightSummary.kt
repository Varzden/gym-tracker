package com.varzden.gymtracker.ui.bodyweight

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.varzden.gymtracker.R
import com.varzden.gymtracker.ui.components.GroupPosition
import com.varzden.gymtracker.ui.components.GroupedRow
import com.varzden.gymtracker.ui.components.LocalWeightUnit
import com.varzden.gymtracker.ui.components.Sparkline
import com.varzden.gymtracker.ui.components.WeightInputDialog
import com.varzden.gymtracker.ui.components.displayLocale
import com.varzden.gymtracker.ui.components.formatDate
import com.varzden.gymtracker.ui.components.formatWeight
import com.varzden.gymtracker.ui.components.isTextCramped
import com.varzden.gymtracker.ui.components.relativeDay
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.ui.theme.tabular
import com.varzden.gymtracker.util.SetEntryParser

/**
 * Body weight on the progress tab, in one row: the latest reading, a trend line once there are
 * two, and a button that logs today's weight. Tapping the row opens the history.
 */
@Composable
fun BodyWeightSummary(
    uiState: BodyWeightUiState,
    onOpen: () -> Unit,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val latest = uiState.latest
    GroupedRow(position = GroupPosition.ONLY, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.cd_open_history), onClick = onOpen)
                .padding(start = Spacing.lg, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (latest == null) {
                    Text(
                        text = stringResource(R.string.nothing_logged_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = formatWeight(context, latest.weightKg, LocalWeightUnit.current),
                        style = MaterialTheme.typography.titleMedium.tabular,
                    )
                    Text(
                        text = relativeDay(context, latest.loggedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
            // The trend gives way first when the text needs the room.
            if (uiState.entries.size >= 2 && !isTextCramped()) {
                Spacer(Modifier.width(Spacing.md))
                Sparkline(values = uiState.recentWeights, modifier = Modifier.size(SPARKLINE_WIDTH, SPARKLINE_HEIGHT))
            }
            Spacer(Modifier.width(Spacing.sm))
            FilledTonalIconButton(onClick = onLog) {
                Icon(AppIcons.Add, contentDescription = stringResource(R.string.action_log_body_weight))
            }
        }
    }
}

/** The dialog that logs today's weight or corrects a past reading, whichever is open. */
@Composable
fun BodyWeightDialogs(
    uiState: BodyWeightUiState,
    onConfirm: (weight: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val unit = LocalWeightUnit.current
    fun typed(weightKg: Double) = SetEntryParser.formatWeight(weightKg, context.displayLocale, unit)

    when (val dialog = uiState.dialog) {
        null -> Unit

        BodyWeightDialog.Log -> WeightInputDialog(
            title = stringResource(R.string.body_weight_title),
            subtitle = formatDate(context, uiState.todaysEntry?.loggedAt ?: System.currentTimeMillis()),
            // Already weighed in today: the field shows that reading, ready to be corrected.
            initialWeight = uiState.todaysEntry?.let { typed(it.weightKg) }.orEmpty(),
            placeholder = uiState.latest?.let { typed(it.weightKg) },
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )

        is BodyWeightDialog.Edit -> WeightInputDialog(
            title = stringResource(R.string.dialog_edit_entry_title),
            subtitle = formatDate(context, dialog.entry.loggedAt),
            initialWeight = typed(dialog.entry.weightKg),
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

private val SPARKLINE_WIDTH = 64.dp
private val SPARKLINE_HEIGHT = 28.dp
