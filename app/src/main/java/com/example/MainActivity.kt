package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.MaxConstants
import com.example.core.common.configureAppCheck
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.ThemeMode
import com.example.core.navigation.MaxAppRoot
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.core.security.AppLockOverlay
import com.example.core.security.MaxAppLock
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxTheme

class MainActivity : FragmentActivity() {
    private var deepLinkNoteId by mutableStateOf<String?>(null)
    private var deepLinkStartMs by mutableLongStateOf(0L)
    private var deepLinkEndMs by mutableStateOf<Long?>(null)
    private var navTarget by mutableStateOf<String?>(null)
    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var appLockActive by mutableStateOf(false)
    private var promptInFlight = false
    private var hasAutoPromptedThisLock = false
    private var justPausedByOwnPrompt = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure App Check with launch Intent BEFORE any UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        parseIntent(intent)

        val container = (application as MaxApplication).container

        setContent {
            val loadedPrefs by container.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = loadedPrefs

            if (prefs == null) {
                MaxTheme(darkTheme = true) {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.background),
                    )
                }
                return@setContent
            }

            appLockActive = prefs.biometricAppLockEnabled
            MaxAlertTtsPlayer.syncVoicePreferences(prefs)

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val palette = if (prefs.autoPersonalityAccent) {
                MaxColorPalette.forProfile(prefs.activeProfileId, prefs.themePaletteId)
            } else {
                MaxColorPalette.fromId(prefs.themePaletteId)
            }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            val canAuth = MaxAppLock.canAuthenticate(this)
            val mustShowLock = prefs.biometricAppLockEnabled && !isUnlocked

            LaunchedEffect(mustShowLock) {
                if (mustShowLock && canAuth && !promptInFlight && !hasAutoPromptedThisLock && hasWindowFocus()) {
                    hasAutoPromptedThisLock = true
                    triggerBiometricUnlock()
                }
            }

            MaxTheme(darkTheme = darkTheme, palette = palette) {
                if (mustShowLock) {
                    AppLockOverlay(
                        errorMessage = lockError,
                        canAuthenticate = canAuth,
                        onUnlockClick = {
                            if (MaxAppLock.canAuthenticate(this@MainActivity)) {
                                promptInFlight = false
                                triggerBiometricUnlock()
                            } else {
                                lockError = "No biometric or device screen lock is enrolled yet."
                            }
                        },
                        onOpenSecuritySettings = {
                            runCatching {
                                startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))
                            }
                        },
                    )
                } else {
                    MaxAppRoot(
                        container = container,
                        prefs = prefs,
                        deepLinkNoteId = deepLinkNoteId,
                        deepLinkStartMs = deepLinkStartMs,
                        deepLinkEndMs = deepLinkEndMs,
                        initialNavTarget = navTarget,
                        onConsumeDeepLink = {
                            deepLinkNoteId = null
                            deepLinkStartMs = 0L
                            deepLinkEndMs = null
                            navTarget = null
                        },
                        onLockAppNow = {
                            isUnlocked = false
                            lockError = null
                            hasAutoPromptedThisLock = false
                            if (MaxAppLock.canAuthenticate(this@MainActivity)) {
                                hasAutoPromptedThisLock = true
                                triggerBiometricUnlock()
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (appLockActive && !isChangingConfigurations) {
            if (promptInFlight) {
                justPausedByOwnPrompt = true
            } else {
                isUnlocked = false
                lockError = null
                hasAutoPromptedThisLock = false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (justPausedByOwnPrompt) {
            justPausedByOwnPrompt = false
        }
        if (appLockActive && !isUnlocked && !promptInFlight && !hasAutoPromptedThisLock) {
            window.decorView.post {
                if (hasWindowFocus() && appLockActive && !isUnlocked && !promptInFlight && !hasAutoPromptedThisLock) {
                    if (MaxAppLock.canAuthenticate(this)) {
                        hasAutoPromptedThisLock = true
                        triggerBiometricUnlock()
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && appLockActive && !isUnlocked && !promptInFlight && !hasAutoPromptedThisLock) {
            window.decorView.post {
                if (hasWindowFocus() && appLockActive && !isUnlocked && !promptInFlight && !hasAutoPromptedThisLock) {
                    if (MaxAppLock.canAuthenticate(this)) {
                        hasAutoPromptedThisLock = true
                        triggerBiometricUnlock()
                    }
                }
            }
        }
    }

    private fun triggerBiometricUnlock() {
        if (promptInFlight) return
        promptInFlight = true
        lockError = null
        MaxAppLock.showPrompt(
            activity = this,
            onSuccess = {
                promptInFlight = false
                justPausedByOwnPrompt = false
                isUnlocked = true
                lockError = null
                hasAutoPromptedThisLock = false
            },
            onError = { msg ->
                promptInFlight = false
                justPausedByOwnPrompt = false
                lockError = msg
            },
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val data = intent.data
        // Universal re-listen deep link: maxapp://note/{id}?start={ms}&end={ms}
        if (data != null && data.scheme == "maxapp" && data.host == "note") {
            val noteId = data.lastPathSegment
            if (!noteId.isNullOrBlank()) {
                deepLinkNoteId = noteId
                deepLinkStartMs = data.getQueryParameter("start")?.toLongOrNull() ?: 0L
                deepLinkEndMs = data.getQueryParameter("end")?.toLongOrNull()
                navTarget = "note_detail"
                return
            }
        }
        intent.getStringExtra(MaxConstants.EXTRA_NOTE_ID)?.let { noteId ->
            deepLinkNoteId = noteId
            deepLinkStartMs = intent.getLongExtra(MaxConstants.EXTRA_START_MS, 0L)
            deepLinkEndMs = intent.getLongExtra(MaxConstants.EXTRA_END_MS, -1L).takeIf { it > 0L }
        }
        intent.getStringExtra(MaxConstants.EXTRA_NAVIGATE_TO)?.let { target ->
            navTarget = target
        }
    }
}
