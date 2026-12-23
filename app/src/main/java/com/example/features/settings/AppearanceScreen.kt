package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.datastore.ThemeMode
import com.example.core.design.MaxIconButton
import com.example.core.design.MaxPaletteCard
import com.example.core.design.MaxPrimaryButton
import com.example.core.design.MaxSecondaryButton
import com.example.core.design.MaxSectionHeader
import com.example.core.design.MaxThemePreview
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@Composable
fun AppearanceScreen(
    currentThemeMode: ThemeMode,
    currentPaletteId: String,
    autoPersonalityAccent: Boolean = true,
    onToggleAutoPersonalityAccent: (Boolean) -> Unit = {},
    onApply: (ThemeMode, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftMode by remember(currentThemeMode) { mutableStateOf(currentThemeMode) }
    var draftPalette by remember(currentPaletteId) { mutableStateOf(MaxColorPalette.fromId(currentPaletteId)) }

    val systemIsDark = isSystemInDarkTheme()
    val previewDark = when (draftMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemIsDark
    }
    val modeLabel = draftMode.name.lowercase().replaceFirstChar { it.uppercase() }
    val paletteRows = remember { MaxColorPalette.entries.chunked(2) }
    val hasChanges = draftMode != currentThemeMode || draftPalette.id != MaxColorPalette.fromId(currentPaletteId).id
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Editorial header
                item(key = "header", contentType = "header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(41f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = cs.onSurface,
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = cs.background,
                                border = androidx.compose.foundation.BorderStroke(1.dp, cs.onSurface),
                                onClick = onBack,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("appearance_back_button"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                ) {
                                    Text(
                                        text = "Back",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = cs.onSurface)
                    }
                }

                // Auto personality accent switch
                item(key = "auto_accent", contentType = "auto_accent") {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = cs.surfaceContainerLow,
                        border = androidx.compose.foundation.BorderStroke(1.dp, sem.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Auto-shift by personality",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = "Switching Student, Founder, Personal, or Developer shifts accent automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = autoPersonalityAccent,
                                    onCheckedChange = onToggleAutoPersonalityAccent,
                                    modifier = Modifier.testTag("appearance_auto_accent_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                listOf(
                                    "Personal" to MaxColorPalette.forProfile("PERSONAL").dark.primary,
                                    "Student" to MaxColorPalette.forProfile("STUDENT").dark.primary,
                                    "Founder" to MaxColorPalette.forProfile("FOUNDER").dark.primary,
                                    "Dev" to MaxColorPalette.forProfile("DEVELOPER").dark.primary,
                                ).forEach { (label, dot) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(dot, androidx.compose.foundation.shape.CircleShape),
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode selector (System / Light / Dark) — crisp rectangular editorial buttons
                item(key = "mode_selector", contentType = "mode_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "THEME MODE",
                            style = MaxMonoLabel,
                            color = cs.onSurfaceVariant,
                        )
                        val modes = ThemeMode.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            modes.forEach { mode ->
                                val selected = draftMode == mode
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) cs.onSurface else cs.background,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (selected) cs.onSurface else sem.border,
                                    ),
                                    onClick = { draftMode = mode },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("appearance_mode_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) cs.background else cs.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live interactive preview
                item(key = "live_preview", contentType = "live_preview") {
                    MaxThemePreview(
                        palette = draftPalette,
                        darkTheme = previewDark,
                        modeLabel = modeLabel,
                    )
                }

                // Palette grid section header
                item(key = "palettes_header", contentType = "section_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (autoPersonalityAccent) "FALLBACK / CUSTOM ACCENT PALETTE" else "ACCENT PALETTE",
                            style = MaxMonoLabel,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = "10 curated palettes · semantic status stays consistent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }

                // 2-column grid of all 10 palettes
                items(
                    items = paletteRows,
                    key = { row -> "row_${row.joinToString("_") { it.id }}" },
                    contentType = { "palette_row" },
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { palette ->
                            MaxPaletteCard(
                                palette = palette,
                                darkPreview = previewDark,
                                isSelected = draftPalette == palette,
                                onClick = { draftPalette = palette },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Sticky bottom action bar
        Surface(
            color = cs.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = sem.border,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaxSecondaryButton(
                            text = "Cancel",
                            onClick = onBack,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("appearance_cancel_button"),
                        )
                        MaxPrimaryButton(
                            text = if (hasChanges) "Apply theme" else "Applied",
                            onClick = { onApply(draftMode, draftPalette.id) },
                            enabled = hasChanges,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("appearance_apply_button"),
                        )
                    }
                    TextButton(
                        onClick = {
                            draftMode = ThemeMode.DARK
                            draftPalette = MaxColorPalette.DEFAULT
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("appearance_reset_button"),
                    ) {
                        Text(
                            text = "Reset to default (Carbon Vermilion · Dark)",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
