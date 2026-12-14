package com.hd.notes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HdNotesDarkColorScheme = darkColorScheme(
    primary = MutedBlueAccent,
    onPrimary = BackgroundBlack,
    secondary = MutedBlueAccent,
    onSecondary = BackgroundBlack,
    background = BackgroundBlack,
    onBackground = PrimaryText,
    surface = SurfaceDark,
    onSurface = PrimaryText,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = SecondaryText,
    outline = DividerDark,
    outlineVariant = DividerDark,
    error = DangerRed,
    onError = BackgroundBlack
)

@Composable
fun HdNotesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HdNotesDarkColorScheme,
        typography = HdNotesTypography,
        content = content
    )
}

