package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.MaxConstants
import com.example.core.common.configureAppCheck
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.ThemeMode
import com.example.core.navigation.MaxAppRoot
import com.example.core.security.AppLockOverlay
import com.example.core.security.MaxAppLock
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxTheme

class MainActivity : FragmentActivity() {
    private var deepLinkNoteId by mutableStateOf<String?>(null)
    private var deepLinkStartMs by mutableStateOf(0L)
    private var deepLinkEndMs by mutableStateOf<Long?>(null)
    private var navTarget by mutableStateOf<String?>(null)
    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var appLockActive by mutableStateOf(false)
    private var promptInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure App Check with launch Intent BEFORE any UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        parseIntent(intent)

        val container = (application as MaxApplication).container

        setContent {
            val prefs by container.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = MaxUserPreferences())

            appLockActive = prefs.biometricAppLockEnabled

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

            val mustShowLock = prefs.biometricAppLockEnabled && !isUnlocked && MaxAppLock.canAuthenticate(this)

            LaunchedEffect(mustShowLock) {
                if (mustShowLock && !promptInFlight) {
                    triggerBiometricUnlock()
                }
            }

            MaxTheme(darkTheme = darkTheme, palette = palette) {
                if (mustShowLock) {
                    AppLockOverlay(
                        errorMessage = lockError,
                        onUnlockClick = { triggerBiometricUnlock() },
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
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (appLockActive && !isChangingConfigurations) {
            isUnlocked = false
            lockError = null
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
                isUnlocked = true
                lockError = null
            },
            onError = { msg ->
                promptInFlight = false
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
