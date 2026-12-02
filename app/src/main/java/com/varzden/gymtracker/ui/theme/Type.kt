package com.varzden.gymtracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Default = Typography()

/** Material 3 defaults with heavier titles, which suit a dense training log. */
val Typography = Typography(
    titleLarge = Default.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleMedium = Default.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    labelLarge = Default.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)
