package com.varzden.gymtracker.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.varzden.gymtracker.R

/**
 * The app's icons: Material Symbols (Rounded, weight 400), shipped as vector drawables so that
 * only the glyphs in use end up in the APK. Outlined everywhere; the filled variant is reserved
 * for a selected or completed state.
 */
object AppIcons {
    val Add: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_add)
    val ArrowBack: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_back)
    val ArrowDown: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_keyboard_arrow_down)
    val ArrowUp: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_keyboard_arrow_up)
    val Check: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_check)
    val CheckCircle: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_check_circle_filled)
    val Delete: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_delete)
    val Download: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_download)
    val Error: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_error)
    val Edit: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_edit)
    val FitnessCenter: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_fitness_center)
    val History: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_history)
    val Info: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_info)
    val MonitorWeight: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_monitor_weight)
    val MoreVert: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_more_vert)
    val Palette: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_palette)
    val Policy: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_policy)
    val PlaylistAdd: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_playlist_add)
    val Rename: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_drive_file_rename_outline)
    val Settings: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_settings)
    val Timer: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_timer)
    val Translate: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_translate)
    val TrendingUp: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_trending_up)
    val Weight: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_weight)
    val Upload: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_upload)
}
