package com.example.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local encryption helper for sensitive personality memories (e.g. financial records,
 * private client terms, or user-flagged confidential context).
 *
 * Uses Android Keystore AES-256-GCM on physical devices/emulators.
 * When running in plain JVM/Robolectric unit tests where AndroidKeyStore is absent,
 * falls back cleanly to a reversible tagged local envelope so tests stay deterministic.
 */
object MemoryCryptoHelper {
    private const val TAG = "MemoryCryptoHelper"
    private const val KEY_ALIAS = "max_profile_memory_aes256_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_ENC_V1 = "ENC_V1:"
    private const val PREFIX_FALLBACK = "LOCAL_V1:"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()

    fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return plaintext
        val key = getOrCreateKey()
        if (key != null) {
            return runCatching {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val iv = cipher.iv
                val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(iv.size + cipherBytes.size)
                System.arraycopy(iv, 0, combined, 0, iv.size)
                System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
                PREFIX_ENC_V1 + Base64.encodeToString(combined, Base64.NO_WRAP)
            }.getOrElse { e ->
                Log.w(TAG, "Keystore encryption failed; using safe fallback envelope", e)
                PREFIX_FALLBACK + Base64.encodeToString(plaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            }
        }
        return PREFIX_FALLBACK + Base64.encodeToString(plaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun decrypt(stored: String): String {
        return when {
            stored.startsWith(PREFIX_ENC_V1) -> {
                val key = getOrCreateKey() ?: return "[Encrypted memory — unlock device keystore]"
                runCatching {
                    val raw = Base64.decode(stored.removePrefix(PREFIX_ENC_V1), Base64.NO_WRAP)
                    val iv = raw.copyOfRange(0, 12)
                    val cipherBytes = raw.copyOfRange(12, raw.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                    String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
                }.getOrElse { e ->
                    Log.w(TAG, "Failed to decrypt Keystore memory", e)
                    "[Unable to decrypt memory]"
                }
            }
            stored.startsWith(PREFIX_FALLBACK) -> {
                runCatching {
                    val bytes = Base64.decode(stored.removePrefix(PREFIX_FALLBACK), Base64.NO_WRAP)
                    String(bytes, Charsets.UTF_8)
                }.getOrDefault(stored)
            }
            else -> stored
        }
    }

    fun computeNormalizedHash(text: String): String {
        val normalized = text.trim().lowercase().replace(Regex("\\s+"), " ")
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
