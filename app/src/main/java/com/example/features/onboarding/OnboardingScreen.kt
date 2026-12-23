package com.example.features.onboarding

import android.Manifest
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.DeviceManufacturerHelper
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

/**
 * Streamlined direct-entry welcome screen with zero age gate so users can immediately
 * continue into MAX, while optionally configuring AI, palette, and permissions.
 */
@Composable
fun OnboardingScreen(
    selectedPaletteId: String = MaxColorPalette.DEFAULT.id,
    onSelectPalette: (String) -> Unit = {},
    onComplete: (aiEnabled: Boolean, oemDone: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var aiOptIn by remember { mutableStateOf(true) }
    var showOptionalSetup by remember { mutableStateOf(false) }
    val oemGuidance = remember { DeviceManufacturerHelper.getGuidance() }
    var micGranted by remember { mutableStateOf(false) }
    var notifGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val activePalette = MaxColorPalette.fromId(selectedPaletteId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 28.dp),
    ) {
        // Editorial header matching Home aesthetic
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "MAX",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                ),
                color = cs.onSurface,
            )
            Text(
                text = "READY NOW",
                style = MaxMonoLabel,
                color = cs.primary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 1.dp, color = cs.onSurface)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Say it once.\nHear it again.\nGet reminded.",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.3).sp,
                ),
                color = cs.onSurface,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Voice notes, isolated Student / Founder / Personal memory, exact alarms, and Gemini AI — ready immediately.",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(thickness = 1.dp, color = sem.border)

            // AI summary toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Gemini AI summaries",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Transcribes audio & suggests reviewable actions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = aiOptIn,
                    onCheckedChange = { aiOptIn = it },
                    modifier = Modifier.testTag("onboarding_ai_toggle"),
                )
            }

            HorizontalDivider(thickness = 1.dp, color = sem.border)

            // Privacy row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Private on-device audio",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Recordings stay in app-private storage, hidden from gallery apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = sem.border)

            // Compact accent palette strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Accent palette",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Text(
                        text = activePalette.displayName,
                        style = MaxMonoLabel,
                        color = cs.primary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        MaxColorPalette.CARBON_ORANGE,
                        MaxColorPalette.OBSIDIAN_BLUE,
                        MaxColorPalette.CARBON_EMERALD,
                        MaxColorPalette.ONYX_AMBER,
                        MaxColorPalette.PLATINUM_MONO,
                    ).forEach { palette ->
                        val isSelected = palette.id == activePalette.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectPalette(palette.id) }
                                .testTag("onboarding_palette_${palette.id}"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.dark.primary,
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) cs.onSurface else sem.border,
                                ),
                                modifier = Modifier.size(28.dp),
                            ) {}
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = sem.border)

            // Optional permissions & device setup accordion
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showOptionalSetup = !showOptionalSetup }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Optional: Permissions & device setup",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Grant mic, notifications, or exact alarms now or later in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (showOptionalSetup) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showOptionalSetup) "Collapse" else "Expand",
                    tint = cs.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = showOptionalSetup) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OptionalSetupRow(
                        icon = Icons.Rounded.Mic,
                        title = "Microphone",
                        subtitle = "For instant voice note capture.",
                        actionLabel = if (micGranted) "Granted" else "Allow",
                        granted = micGranted,
                        onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        testTag = "perm_mic_button",
                    )
                    OptionalSetupRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Notifications",
                        subtitle = "For reminders and live recording controls.",
                        actionLabel = if (notifGranted) "Granted" else "Allow",
                        granted = notifGranted,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        testTag = "perm_notif_button",
                    )
                    OptionalSetupRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Exact alarms (${oemGuidance.brandLabel})",
                        subtitle = "Keep scheduled alarms ringing on time.",
                        actionLabel = "Settings",
                        granted = false,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                    )
                                }
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                    )
                                }
                            }
                        },
                        testTag = "perm_exact_alarm_button",
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onComplete(aiOptIn, true) },
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = cs.primary,
                contentColor = cs.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_finish_button"),
        ) {
            Text(
                text = "Continue to MAX",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(
            onClick = { onComplete(false, false) },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("onboarding_audio_only"),
        ) {
            Text(
                text = "Continue in audio-only mode",
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OptionalSetupRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = sem.success,
                modifier = Modifier.size(22.dp),
            )
        } else {
            OutlinedButton(
                onClick = onClick,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, sem.border),
                modifier = Modifier.testTag(testTag),
            ) {
                Text(actionLabel, color = cs.onSurface)
            }
        }
    }
}
