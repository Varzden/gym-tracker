package com.varzden.gymtracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Default = Typography()

/** Material 3 defaults with heavier titles, which suit a dense training log. */
val Typography = Typography(
    titleLarge = Default.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleMedium = Default.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    labelLarge = Default.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/**
 * The same style with digits of equal width. For numbers that tick or sit in a column (the rest
 * countdown, weights, counts), so they neither jitter nor misalign on fonts with proportional digits.
 */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")
