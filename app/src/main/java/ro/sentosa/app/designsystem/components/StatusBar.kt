package ro.sentosa.app.designsystem.components

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** True while the screen on show has a dark top (marbled hero, photo, red page). */
val LocalDarkTop = staticCompositionLocalOf { mutableStateOf(false) }

/** Call from a screen whose top is dark, so the status bar icons turn white. */
@Composable
fun DarkTopScreen(dark: Boolean = true) {
    val state = LocalDarkTop.current
    DisposableEffect(dark) {
        state.value = dark
        onDispose { state.value = false }
    }
}

/**
 * Keeps the clock and battery readable: dark icons on white screens, white icons on
 * dark ones, with a soft backdrop for content scrolling underneath.
 */
@Composable
fun StatusBarScrim(darkTop: MutableState<Boolean>) {
    val view = LocalView.current
    val dark = darkTop.value
    DisposableEffect(dark) {
        (view.context as? Activity)?.window?.let {
            WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark
        }
        onDispose {}
    }
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(if (dark) Color(0x26000000) else Color(0xF2FFFFFF)),
    )
}
