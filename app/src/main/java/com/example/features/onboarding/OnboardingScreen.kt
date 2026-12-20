package com.example.features.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.example.core.common.DeviceManufacturerHelper
import com.example.core.design.MaxCard
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@Composable
fun OnboardingScreen(
    selectedPaletteId: String = MaxColorPalette.DEFAULT.id,
    onSelectPalette: (String) -> Unit = {},
    onComplete: (ageConfirmed: Boolean, aiEnabled: Boolean, oemDone: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var ageConfirmed by remember { mutableStateOf(false) }
    var aiOptIn by remember { mutableStateOf(true) }
    val oemGuidance = remember { DeviceManufacturerHelper.getGuidance() }
    var micGranted by remember { mutableStateOf(false) }
    var notifGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // Progress header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "MAX logo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "MAX",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "STEP ${step + 1} / 3",
                style = MaxMonoLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            label = "onboarding_step",
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (currentStep) {
                    0 -> AgeAndPrivacyStep(
                        ageConfirmed = ageConfirmed,
                        onAgeConfirmedChange = { ageConfirmed = it },
                        aiOptIn = aiOptIn,
                        onAiOptInChange = { aiOptIn = it },
                        selectedPaletteId = selectedPaletteId,
                        onSelectPalette = onSelectPalette,
                    )
                    1 -> PermissionsStep(
                        micGranted = micGranted,
                        notifGranted = notifGranted,
                        onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onRequestNotif = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onOpenExactAlarmSettings = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        },
                    )
                    else -> OemSetupWizardStep(
                        brandLabel = oemGuidance.brandLabel,
                        batterySteps = oemGuidance.batterySteps,
                        buttonSteps = oemGuidance.buttonRemapSteps,
                        onOpenAppSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier.height(52.dp),
                ) {
                    Text("Back")
                }
            }
            Button(
                onClick = {
                    if (step < 2) step += 1
                    else onComplete(ageConfirmed, aiOptIn, true)
                },
                enabled = step > 0 || ageConfirmed,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag(if (step < 2) "onboarding_next_button" else "onboarding_finish_button"),
            ) {
                Text(
                    text = when (step) {
                        0 -> "Continue"
                        1 -> "Next: Device setup"
                        else -> "Start using MAX"
                    }
                )
            }
        }
        if (step == 2) {
            TextButton(
                onClick = { onComplete(ageConfirmed, aiOptIn, false) },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("onboarding_skip_oem"),
            ) {
                Text("I'll finish device setup later")
            }
        }
    }
}

@Composable
private fun AgeAndPrivacyStep(
    ageConfirmed: Boolean,
    onAgeConfirmedChange: (Boolean) -> Unit,
    aiOptIn: Boolean,
    onAiOptInChange: (Boolean) -> Unit,
    selectedPaletteId: String,
    onSelectPalette: (String) -> Unit,
) {
    val activePalette = MaxColorPalette.fromId(selectedPaletteId)
    Text(
        text = "Say it once.\nHear it again.\nGet reminded until it's done.",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "MAX separates your permanent Idea Vault from your time-sensitive Action Engine—so finishing a reminder never loses your original thought.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // Optional quick accent palette selector (defaults to Obsidian Blue)
    MaxCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Accent theme",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = activePalette.displayName,
                    style = MaxMonoLabel,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    MaxColorPalette.OBSIDIAN_BLUE,
                    MaxColorPalette.GRAPHITE_VIOLET,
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
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaxThemeDefaults.semanticColors.border,
                            ),
                            modifier = Modifier.size(30.dp),
                        ) {}
                    }
                }
            }
        }
    }

    MaxCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Local-first & private by design",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Original recordings stay in app-private storage on this device, invisible to gallery apps. Recording only starts when you explicitly tap capture.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    MaxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Gemini AI summaries",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Transiently transcribes audio via Firebase AI Logic and proposes reviewable actions. Turn off anytime for Audio-only mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = aiOptIn,
                onCheckedChange = onAiOptInChange,
                modifier = Modifier.testTag("onboarding_ai_toggle"),
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (ageConfirmed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (ageConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        onClick = { onAgeConfirmedChange(!ageConfirmed) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_age_gate_card"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = ageConfirmed,
                onCheckedChange = onAgeConfirmedChange,
                modifier = Modifier.testTag("onboarding_age_checkbox"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "I confirm I am 18 years or older",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Required for MAX-App v1.0 voice storage and AI processing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    micGranted: Boolean,
    notifGranted: Boolean,
    onRequestMic: () -> Unit,
    onRequestNotif: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    Text(
        text = "Essential permissions",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "MAX only asks for permissions needed for instant voice capture and reliable alarm-grade reminders.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    PermissionCard(
        icon = Icons.Rounded.Mic,
        title = "Microphone",
        subtitle = "Captures your voice notes when you tap record or a shortcut.",
        actionLabel = if (micGranted) "Granted" else "Allow mic",
        granted = micGranted,
        onClick = onRequestMic,
        testTag = "perm_mic_button",
    )
    PermissionCard(
        icon = Icons.Rounded.NotificationsActive,
        title = "Notifications & exact alarms",
        subtitle = "Shows active recording controls and rings reminders precisely on time.",
        actionLabel = if (notifGranted) "Granted" else "Allow notifications",
        granted = notifGranted,
        onClick = onRequestNotif,
        testTag = "perm_notif_button",
    )
    MaxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Exact alarm access",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Required on Android 12+ for alarm-grade precision.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onOpenExactAlarmSettings,
                modifier = Modifier.testTag("perm_exact_alarm_button"),
            ) {
                Text("Open")
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    MaxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier.testTag(testTag),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun OemSetupWizardStep(
    brandLabel: String,
    batterySteps: List<String>,
    buttonSteps: List<String>,
    onOpenAppSettings: () -> Unit,
) {
    Text(
        text = "Device reliability wizard",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Smartphone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Detected: $brandLabel",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }

    MaxCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Keep alarms on time",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        batterySteps.forEachIndexed { idx, line ->
            Text(
                text = "${idx + 1}. $line",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 3.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(onClick = onOpenAppSettings) {
            Text("Open MAX App Settings")
        }
    }

    MaxCard {
        Text(
            text = "Fast capture launch routes",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "No accessibility-service hacks required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        buttonSteps.forEachIndexed { idx, line ->
            Text(
                text = "${idx + 1}. $line",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 3.dp),
            )
        }
    }
}
