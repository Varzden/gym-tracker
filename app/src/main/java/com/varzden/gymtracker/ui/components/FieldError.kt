package com.varzden.gymtracker.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.varzden.gymtracker.R
import com.varzden.gymtracker.ui.theme.AppIcons
import com.varzden.gymtracker.ui.theme.Spacing
import com.varzden.gymtracker.util.SetEntryValidation

/**
 * What is wrong with a field and how to fix it, shown under the field. The icon carries the
 * meaning for people who cannot tell the error colour apart, and screen readers announce the
 * line as soon as it appears.
 */
@Composable
fun FieldError(text: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Icon(
            imageVector = AppIcons.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(with(LocalDensity.current) { ERROR_ICON_SIZE.toDp() }),
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** The one line to show under the weight / sets / reps fields, or null when they can be saved. */
@Composable
fun SetEntryValidation.errorText(): String? = when {
    isValid -> null
    weightInvalid -> stringResource(R.string.error_weight_invalid)
    setsInvalid -> stringResource(R.string.error_sets_invalid)
    else -> stringResource(R.string.error_entry_empty)
}

/** In sp, so the icon grows with the text beside it. */
private val ERROR_ICON_SIZE = 16.sp
