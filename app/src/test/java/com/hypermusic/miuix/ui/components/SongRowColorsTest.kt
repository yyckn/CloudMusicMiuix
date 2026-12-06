package com.hypermusic.miuix.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class SongRowColorsTest {
    @Test
    fun fixedPalettesKeepCurrentSongReadableInLightAndDarkThemes() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { palette ->
            val active = songRowColors(palette, isPlaying = true, followMonet = false)
            assertNotEquals(palette.surfaceContainer, active.background)
            listOf(active.title, active.summary, active.accent, active.detail).forEach { foreground ->
                val ratio = contrast(foreground, active.background)
                assertTrue("Contrast ratio $ratio for $foreground on ${active.background}", ratio >= 4.5f)
            }
        }
    }

    @Test
    fun monetAndUnselectedRowsRetainTheirThemeRoles() {
        val palette = lightColorScheme()
        val monet = songRowColors(palette, isPlaying = true, followMonet = true)
        assertEquals(palette.primaryContainer, monet.background)
        assertEquals(palette.primary, monet.title)
        val inactive = songRowColors(palette, isPlaying = false, followMonet = false)
        assertEquals(palette.surfaceContainer, inactive.background)
        assertEquals(palette.onSurface, inactive.title)
    }

    private fun contrast(foreground: Color, background: Color): Float {
        val text = foreground.compositeOver(background).luminance()
        val base = background.luminance()
        return (maxOf(text, base) + 0.05f) / (minOf(text, base) + 0.05f)
    }
}
