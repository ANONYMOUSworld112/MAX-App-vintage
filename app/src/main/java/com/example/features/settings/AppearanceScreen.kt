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

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header
                item(key = "header", contentType = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MaxIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Settings",
                            onClick = onBack,
                            modifier = Modifier.testTag("appearance_back_button"),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APPEARANCE",
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Make MAX feel like yours.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Mode selector (System / Light / Dark)
                item(key = "mode_selector", contentType = "mode_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxSectionHeader(
                            title = "Theme mode",
                            subtitle = "Dark-first charcoal base with crisp light alternative.",
                        )
                        val modes = ThemeMode.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                    selected = draftMode == mode,
                                    onClick = { draftMode = mode },
                                    modifier = Modifier.testTag("appearance_mode_${mode.name.lowercase()}"),
                                ) {
                                    Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MaxSectionHeader(
                            title = "Accent palette",
                            subtitle = "10 curated palettes · semantic status stays consistent.",
                            modifier = Modifier.weight(1f),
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
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaxThemeDefaults.semanticColors.border,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            text = "Reset to default (Obsidian Blue · Dark)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
