package com.hypermusic.miuix.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.hypermusic.miuix.ui.theme.ThemeSettings
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class SongRowColors(val background: Color, val title: Color, val summary: Color, val accent: Color, val detail: Color)

@Composable
internal fun songRowBackground(isPlaying: Boolean): Color = songRowColors(isPlaying).background

@Composable
internal fun songRowColors(isPlaying: Boolean): SongRowColors =
    songRowColors(MiuixTheme.colorScheme, isPlaying, ThemeSettings.followMonet)

internal fun songRowColors(colors: Colors, isPlaying: Boolean, followMonet: Boolean): SongRowColors {
    if (isPlaying && !followMonet) {
        val foreground = lerp(colors.primary, colors.onSurface, 0.55f)
        return SongRowColors(colors.tertiaryContainer, foreground, foreground.copy(alpha = 0.87f), foreground, foreground)
    }
    return SongRowColors(
        background = if (isPlaying) colors.primaryContainer else colors.surfaceContainer,
        title = if (isPlaying) colors.primary else colors.onSurface,
        summary = if (isPlaying) colors.primary.copy(alpha = 0.7f) else colors.onSurface.copy(alpha = 0.6f),
        accent = colors.primary,
        detail = colors.onSurface.copy(alpha = 0.5f),
    )
}
