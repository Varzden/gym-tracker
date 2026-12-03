package com.varzden.gymtracker.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/**
 * True when text is large relative to the window: a big system font size, a narrow phone, or both.
 * Controls that normally sit side by side (the three log fields, the stat tiles) stack instead,
 * so labels never break mid-word and numbers are never clipped.
 */
@Composable
fun isTextCramped(): Boolean {
    val density = LocalDensity.current
    val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    return windowWidth / density.fontScale < CRAMPED_BELOW
}

/** Window width, measured at the default font size, under which side-by-side controls stop fitting. */
private val CRAMPED_BELOW = 340.dp
