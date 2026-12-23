package com.example.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.VoiceProvider
import com.example.core.design.MaxCard
import com.example.core.notifications.CloudVoiceApiClient
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun VoiceApiSection(
    prefs: MaxUserPreferences,
    onSelectVoiceProvider: (VoiceProvider) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSaveElevenLabsKey: suspend (String) -> Unit,
    onClearElevenLabsKey: suspend () -> Unit,
    onSaveElevenLabsVoiceId: (String) -> Unit,
    onSaveOpenAiKey: suspend (String) -> Unit,
    onClearOpenAiKey: suspend () -> Unit,
    onSelectOpenAiVoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val scope = rememberCoroutineScope()

    var elevenKeyDraft by remember { mutableStateOf("") }
    var showElevenKey by remember { mutableStateOf(false) }
    var elevenVoiceDraft by remember(prefs.elevenLabsVoiceId) { mutableStateOf(prefs.elevenLabsVoiceId) }

    var openAiKeyDraft by remember { mutableStateOf("") }
    var showOpenAiKey by remember { mutableStateOf(false) }

    var previewPhrase by remember { mutableStateOf("Time for your MAX reminder. Send the Acme proposal.") }
    var isPlayingPreview by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    DisposableEffect(Unit) {
        onDispose { MaxAlertTtsPlayer.stopTts() }
    }

    MaxCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = cs.primary)
                Column {
                    Text("AI Voice engine", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Used for alarms, Hear the idea, briefings & chat read-aloud. Falls back to Android TTS offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoiceProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = prefs.voiceProvider == provider,
                        onClick = {
                            onSelectVoiceProvider(provider)
                            voiceStatus = null
                        },
                        label = { Text(provider.label, maxLines = 1) },
                        modifier = Modifier.testTag("settings_voice_provider_${provider.name.lowercase()}"),
                    )
                }
            }

            when (prefs.voiceProvider) {
                VoiceProvider.SYSTEM_TTS -> {
                    Text(
                        text = "Uses your device's built-in Text-to-Speech engine (offline, free).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                VoiceProvider.GEMINI_TTS -> {
                    val hasGeminiKey = prefs.hasCustomGeminiApiKey
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (hasGeminiKey) sem.successContainer else cs.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (hasGeminiKey) sem.success.copy(alpha = 0.45f) else cs.error.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (hasGeminiKey) {
                                "Using your saved Gemini API key (${prefs.maskedCustomGeminiApiKey()}) with model gemini-2.5-flash-preview-tts."
                            } else {
                                "Save a Gemini API key in the section above to enable Gemini Voice. Until then, MAX uses on-device TTS."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasGeminiKey) cs.onSurface else cs.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                    Text("GEMINI VOICE", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CloudVoiceApiClient.GEMINI_VOICES.forEach { voice ->
                            FilterChip(
                                selected = prefs.geminiTtsVoice.equals(voice, ignoreCase = true),
                                onClick = { onSelectGeminiVoice(voice) },
                                label = { Text(voice) },
                                modifier = Modifier.testTag("settings_gemini_voice_${voice.lowercase()}"),
                            )
                        }
                    }
                }

                VoiceProvider.ELEVENLABS -> {
                    if (prefs.hasElevenLabsApiKey) {
                        SavedKeyBanner(
                            maskedKey = prefs.maskedElevenLabsApiKey(),
                            testTag = "settings_remove_elevenlabs_key",
                            onRemove = {
                                scope.launch {
                                    onClearElevenLabsKey()
                                    elevenKeyDraft = ""
                                    voiceStatus = "ElevenLabs API key removed." to false
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = elevenKeyDraft,
                            onValueChange = { elevenKeyDraft = it },
                            label = { Text(if (prefs.hasElevenLabsApiKey) "Replace ElevenLabs key" else "ElevenLabs API key") },
                            singleLine = true,
                            visualTransformation = if (showElevenKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showElevenKey = !showElevenKey }) {
                                    Icon(
                                        imageVector = if (showElevenKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showElevenKey) "Hide key" else "Show key",
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = sem.border,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_elevenlabs_key_input"),
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = elevenKeyDraft.trim()
                                if (clean.isNotEmpty()) {
                                    scope.launch {
                                        onSaveElevenLabsKey(clean)
                                        elevenKeyDraft = ""
                                        showElevenKey = false
                                        voiceStatus = "ElevenLabs key encrypted & saved." to false
                                    }
                                }
                            },
                            enabled = elevenKeyDraft.trim().isNotEmpty(),
                            modifier = Modifier.testTag("settings_save_elevenlabs_key"),
                        ) {
                            Text("Save")
                        }
                    }

                    Text("VOICE PRESET", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CloudVoiceApiClient.ELEVENLABS_PRESETS.forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.elevenLabsVoiceId == id,
                                onClick = {
                                    elevenVoiceDraft = id
                                    onSaveElevenLabsVoiceId(id)
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = elevenVoiceDraft,
                            onValueChange = { elevenVoiceDraft = it },
                            label = { Text("Custom ElevenLabs Voice ID") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = sem.border,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { onSaveElevenLabsVoiceId(elevenVoiceDraft.trim()) },
                            enabled = elevenVoiceDraft.trim().length >= 4,
                        ) {
                            Text("Apply")
                        }
                    }
                }

                VoiceProvider.OPENAI_TTS -> {
                    if (prefs.hasOpenAiApiKey) {
                        SavedKeyBanner(
                            maskedKey = prefs.maskedOpenAiApiKey(),
                            testTag = "settings_remove_openai_key",
                            onRemove = {
                                scope.launch {
                                    onClearOpenAiKey()
                                    openAiKeyDraft = ""
                                    voiceStatus = "OpenAI API key removed." to false
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = openAiKeyDraft,
                            onValueChange = { openAiKeyDraft = it },
                            label = { Text(if (prefs.hasOpenAiApiKey) "Replace OpenAI key" else "OpenAI API key") },
                            singleLine = true,
                            visualTransformation = if (showOpenAiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOpenAiKey = !showOpenAiKey }) {
                                    Icon(
                                        imageVector = if (showOpenAiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showOpenAiKey) "Hide key" else "Show key",
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = sem.border,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_openai_key_input"),
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = openAiKeyDraft.trim()
                                if (clean.isNotEmpty()) {
                                    scope.launch {
                                        onSaveOpenAiKey(clean)
                                        openAiKeyDraft = ""
                                        showOpenAiKey = false
                                        voiceStatus = "OpenAI key encrypted & saved." to false
                                    }
                                }
                            },
                            enabled = openAiKeyDraft.trim().isNotEmpty(),
                            modifier = Modifier.testTag("settings_save_openai_key"),
                        ) {
                            Text("Save")
                        }
                    }
                    Text("OPENAI VOICE", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CloudVoiceApiClient.OPENAI_VOICES.forEach { voice ->
                            FilterChip(
                                selected = prefs.openAiTtsVoice.equals(voice, ignoreCase = true),
                                onClick = { onSelectOpenAiVoice(voice) },
                                label = { Text(voice.replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = previewPhrase,
                onValueChange = { previewPhrase = it },
                label = { Text("Voice sample text") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = sem.border,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (isPlayingPreview) {
                        MaxAlertTtsPlayer.stopTts()
                        isPlayingPreview = false
                        voiceStatus = null
                    } else {
                        isPlayingPreview = true
                        voiceStatus = null
                        MaxAlertTtsPlayer.previewVoiceWithStatus(
                            context = context,
                            text = previewPhrase,
                            prefs = prefs,
                            onStatus = { msg, isErr -> voiceStatus = msg to isErr },
                            onComplete = { isPlayingPreview = false },
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_test_cloud_voice_button"),
            ) {
                Icon(
                    imageVector = if (isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isPlayingPreview) "Stop voice" else "Test ${prefs.voiceProvider.label}")
            }

            voiceStatus?.let { (msg, isError) ->
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isError) cs.errorContainer else sem.successContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isError) cs.error.copy(alpha = 0.45f) else sem.success.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isError) cs.error else sem.success,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) cs.onErrorContainer else cs.onSurface,
                        )
                    }
                }
            }

            Text(
                text = "Voice API keys are encrypted locally via Android Keystore, sent only in HTTPS headers, and never included in backups or logs.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SavedKeyBanner(
    maskedKey: String,
    testTag: String,
    onRemove: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, sem.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SAVED KEY (ENCRYPTED)", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                Text(maskedKey, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            }
            TextButton(onClick = onRemove, modifier = Modifier.testTag(testTag)) {
                Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remove", color = cs.error)
            }
        }
    }
}
