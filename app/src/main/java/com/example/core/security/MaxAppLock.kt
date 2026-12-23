package com.example.core.security

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.core.design.MaxPrimaryButton
import com.example.ui.theme.MaxMonoLabel

object MaxAppLock {
    fun resolveAuthenticators(context: Context): Int? {
        val manager = BiometricManager.from(context)
        val candidates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                BIOMETRIC_STRONG or DEVICE_CREDENTIAL,
                BIOMETRIC_WEAK or DEVICE_CREDENTIAL,
                DEVICE_CREDENTIAL,
                BIOMETRIC_STRONG,
                BIOMETRIC_WEAK,
            )
        } else {
            listOf(
                BIOMETRIC_WEAK or DEVICE_CREDENTIAL,
                DEVICE_CREDENTIAL,
                BIOMETRIC_WEAK,
            )
        }
        return candidates.firstOrNull { flags ->
            runCatching { manager.canAuthenticate(flags) == BiometricManager.BIOMETRIC_SUCCESS }
                .getOrDefault(false)
        }
    }

    fun canAuthenticate(context: Context): Boolean = resolveAuthenticators(context) != null

    fun showPrompt(
        activity: FragmentActivity,
        title: String = "Unlock MAX",
        subtitle: String = "Verify your identity to access your Vault and private memories.",
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {},
    ) {
        val allowed = resolveAuthenticators(activity)
        if (allowed == null) {
            onError("No biometric or device screen lock is configured.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val friendly = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED ->
                            "Verification cancelled. Tap below to unlock MAX."
                        else -> errString.toString().ifBlank { "Verification failed. Tap below to try again." }
                    }
                    onError(friendly)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Not recognized. Try again or use your device PIN.")
                }
            },
        )
        runCatching {
            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(allowed)
            // Negative button is required when DEVICE_CREDENTIAL is not allowed
            if ((allowed and DEVICE_CREDENTIAL) == 0) {
                builder.setNegativeButtonText("Cancel")
            }
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Unable to launch authentication prompt.")
        }
    }
}

@Composable
fun AppLockOverlay(
    errorMessage: String?,
    canAuthenticate: Boolean = true,
    onUnlockClick: () -> Unit,
    onOpenSecuritySettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "MAX locked",
                        tint = cs.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Text(
                text = "MAX is locked",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
            )
            Text(
                text = if (canAuthenticate) {
                    "Verify with fingerprint, face, or PIN to continue."
                } else {
                    "Set up a screen lock or biometric in Android Settings to unlock MAX."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaxMonoLabel,
                    color = cs.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
            MaxPrimaryButton(
                text = if (canAuthenticate) "Unlock with biometrics or PIN" else "Retry verification",
                icon = Icons.Rounded.Fingerprint,
                onClick = onUnlockClick,
                modifier = Modifier.testTag("app_lock_unlock_button"),
            )
            if (!canAuthenticate && onOpenSecuritySettings != null) {
                TextButton(
                    onClick = onOpenSecuritySettings,
                    modifier = Modifier.testTag("app_lock_open_settings_button"),
                ) {
                    Text("Open Security Settings")
                }
            }
        }
    }
}
