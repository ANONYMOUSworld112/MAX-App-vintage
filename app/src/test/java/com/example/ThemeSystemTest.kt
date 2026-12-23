package com.example

import androidx.compose.ui.graphics.Color
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.ThemeMode
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxDarkBackground
import com.example.ui.theme.MaxDarkOutline
import com.example.ui.theme.MaxDarkOutlineVariant
import com.example.ui.theme.MaxDarkSurface
import com.example.ui.theme.MaxDarkSurfaceContainer
import com.example.ui.theme.MaxDarkSurfaceContainerHigh
import com.example.ui.theme.MaxDarkSurfaceContainerHighest
import com.example.ui.theme.MaxDarkSurfaceContainerLow
import com.example.ui.theme.MaxDarkTextPrimary
import com.example.ui.theme.MaxDarkTextSecondary
import com.example.ui.theme.buildMaxColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeSystemTest {

    @Test
    fun paletteRegistry_containsTenDistinctPalettesWithCarbonOrangeDefault() {
        val palettes = MaxColorPalette.entries
        assertEquals(10, palettes.size)
        assertEquals(MaxColorPalette.CARBON_ORANGE, MaxColorPalette.DEFAULT)
        assertEquals(10, palettes.map { it.id }.toSet().size)
        assertEquals(10, palettes.map { it.displayName }.toSet().size)
    }

    @Test
    fun fromId_resolvesKnownIdsAndFallsBackToCarbonOrange() {
        MaxColorPalette.entries.forEach { palette ->
            assertEquals(palette, MaxColorPalette.fromId(palette.id))
            assertEquals(palette, MaxColorPalette.fromId(palette.id.uppercase()))
        }
        assertEquals(MaxColorPalette.CARBON_ORANGE, MaxColorPalette.fromId(null))
        assertEquals(MaxColorPalette.CARBON_ORANGE, MaxColorPalette.fromId(""))
        assertEquals(MaxColorPalette.CARBON_ORANGE, MaxColorPalette.fromId("unknown_theme"))
    }

    @Test
    fun defaultPreferences_areDarkFirstWithCarbonOrange() {
        val defaults = MaxUserPreferences()
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(MaxColorPalette.CARBON_ORANGE.id, defaults.themePaletteId)
        assertTrue(defaults.autoPersonalityAccent)
    }

    @Test
    fun forProfile_mapsEachBuiltInPersonalityToDistinctPaletteAndRespectsFallback() {
        assertEquals(MaxColorPalette.CARBON_ORANGE, MaxColorPalette.forProfile("PERSONAL"))
        assertEquals(MaxColorPalette.OBSIDIAN_BLUE, MaxColorPalette.forProfile("STUDENT"))
        assertEquals(MaxColorPalette.ONYX_AMBER, MaxColorPalette.forProfile("FOUNDER"))
        assertEquals(MaxColorPalette.CARBON_EMERALD, MaxColorPalette.forProfile("DEVELOPER"))
        assertEquals(
            MaxColorPalette.GRAPHITE_VIOLET,
            MaxColorPalette.forProfile("CUSTOM_RESEARCHER", MaxColorPalette.GRAPHITE_VIOLET.id),
        )
    }

    @Test
    fun darkColorSchemes_shareExactMatteCarbonBaseAndIndependentErrorColors() {
        val baseline = buildMaxColorScheme(MaxColorPalette.CARBON_ORANGE, darkTheme = true)
        assertEquals(Color(0xFF121211), MaxDarkBackground)
        assertEquals(Color(0xFF121211), MaxDarkSurface)
        assertEquals(Color(0xFF171715), MaxDarkSurfaceContainerLow)
        assertEquals(Color(0xFF1C1C19), MaxDarkSurfaceContainer)
        assertEquals(Color(0xFF232320), MaxDarkSurfaceContainerHigh)
        assertEquals(Color(0xFF2C2C28), MaxDarkSurfaceContainerHighest)
        assertEquals(Color(0xFFEDEBE5), MaxDarkOutline)
        assertEquals(Color(0xFF34342F), MaxDarkOutlineVariant)
        assertEquals(Color(0xFFEDEBE5), MaxDarkTextPrimary)
        assertEquals(Color(0xFFA5A39C), MaxDarkTextSecondary)

        MaxColorPalette.entries.forEach { palette ->
            val cs = buildMaxColorScheme(palette, darkTheme = true)
            assertEquals(MaxDarkBackground, cs.background)
            assertEquals(MaxDarkSurface, cs.surface)
            assertEquals(MaxDarkSurfaceContainerLow, cs.surfaceContainerLow)
            assertEquals(MaxDarkSurfaceContainer, cs.surfaceContainer)
            assertEquals(MaxDarkSurfaceContainerHigh, cs.surfaceContainerHigh)
            assertEquals(MaxDarkSurfaceContainerHighest, cs.surfaceContainerHighest)
            assertEquals(MaxDarkTextPrimary, cs.onSurface)
            assertEquals(MaxDarkTextSecondary, cs.onSurfaceVariant)
            assertEquals(baseline.error, cs.error)
            assertEquals(baseline.errorContainer, cs.errorContainer)
        }
    }

    @Test
    fun allPalettes_meetWcagAaContrastForCorePairsInDarkAndLight() {
        MaxColorPalette.entries.forEach { palette ->
            listOf(true, false).forEach { isDark ->
                val cs = buildMaxColorScheme(palette, darkTheme = isDark)
                val label = "${palette.id}/${if (isDark) "dark" else "light"}"

                assertTrue(
                    "$label onSurface vs background < 4.5:1",
                    contrastRatio(cs.onSurface, cs.background) >= 4.5,
                )
                assertTrue(
                    "$label onSurfaceVariant vs surface < 4.5:1",
                    contrastRatio(cs.onSurfaceVariant, cs.surface) >= 4.5,
                )
                assertTrue(
                    "$label onPrimary vs primary < 4.5:1",
                    contrastRatio(cs.onPrimary, cs.primary) >= 4.5,
                )
                assertTrue(
                    "$label onPrimaryContainer vs primaryContainer < 4.5:1",
                    contrastRatio(cs.onPrimaryContainer, cs.primaryContainer) >= 4.5,
                )
                assertTrue(
                    "$label primary vs background < 4.5:1",
                    contrastRatio(cs.primary, cs.background) >= 4.5,
                )
            }
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
