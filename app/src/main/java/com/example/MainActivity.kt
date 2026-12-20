package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.MaxConstants
import com.example.core.common.configureAppCheck
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.ThemeMode
import com.example.core.navigation.MaxAppRoot
import com.example.ui.theme.MaxTheme

class MainActivity : ComponentActivity() {
    private var deepLinkNoteId by mutableStateOf<String?>(null)
    private var deepLinkStartMs by mutableStateOf(0L)
    private var deepLinkEndMs by mutableStateOf<Long?>(null)
    private var navTarget by mutableStateOf<String?>(null)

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

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            MaxTheme(darkTheme = darkTheme) {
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
