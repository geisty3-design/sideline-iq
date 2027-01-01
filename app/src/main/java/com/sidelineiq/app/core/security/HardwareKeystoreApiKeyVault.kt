package com.sidelineiq.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * [W009.2] Hardware-Backed Android Keystore AES-256-GCM Vault for the optional `gemini-helium` API key.
 *
 * - Generates a non-exportable 256-bit AES-GCM master key inside `"AndroidKeyStore"` (Titan M2 / StrongBox / TEE on Pixel 10 Pro XL).
 * - Persists ONLY Base64-encoded 12-byte GCM IV + authenticated ciphertext in private SharedPreferences.
 * - Never writes plaintext API keys to disk, logs, or JSON backups.
 */
object HardwareKeystoreApiKeyVault {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "sideline_iq_gemini_helium_aes256_v1"
    private const val PREFS_NAME = "sideline_iq_keystore_vault"
    private const val PREF_CIPHERTEXT = "helium_key_ct_b64"
    private const val PREF_IV = "helium_key_iv_b64"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    data class EncryptedPayload(
        val ivBase64: String,
        val ciphertextBase64: String
    )

    /**
     * Pure JVM-testable AES-256-GCM authenticated encryption helper.
     */
    fun encryptWithSecretKey(plaintext: String, secretKey: SecretKey): EncryptedPayload {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val ivBytes = cipher.iv
        val ctBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ivBase64 = Base64.getEncoder().encodeToString(ivBytes),
            ciphertextBase64 = Base64.getEncoder().encodeToString(ctBytes)
        )
    }

    /**
     * Pure JVM-testable AES-256-GCM authenticated decryption helper.
     */
    fun decryptWithSecretKey(payload: EncryptedPayload, secretKey: SecretKey): String {
        val ivBytes = Base64.getDecoder().decode(payload.ivBase64)
        val ctBytes = Base64.getDecoder().decode(payload.ciphertextBase64)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, ivBytes))
        return String(cipher.doFinal(ctBytes), Charsets.UTF_8)
    }

    private fun getOrCreateHardwareSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveApiKey(context: Context, rawApiKey: String) {
        val trimmed = rawApiKey.trim()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (trimmed.isBlank()) {
            prefs.edit().remove(PREF_CIPHERTEXT).remove(PREF_IV).apply()
            return
        }
        runCatching {
            val secretKey = getOrCreateHardwareSecretKey()
            val encrypted = encryptWithSecretKey(trimmed, secretKey)
            prefs.edit()
                .putString(PREF_IV, encrypted.ivBase64)
                .putString(PREF_CIPHERTEXT, encrypted.ciphertextBase64)
                .apply()
        }
    }

    fun readApiKey(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ivB64 = prefs.getString(PREF_IV, null)
        val ctB64 = prefs.getString(PREF_CIPHERTEXT, null)
        if (ivB64.isNullOrBlank() || ctB64.isNullOrBlank()) return ""
        return runCatching {
            val secretKey = getOrCreateHardwareSecretKey()
            decryptWithSecretKey(EncryptedPayload(ivB64, ctB64), secretKey)
        }.getOrDefault("")
    }

    fun hasConfiguredKey(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getString(PREF_CIPHERTEXT, null).isNullOrBlank()
    }
}
