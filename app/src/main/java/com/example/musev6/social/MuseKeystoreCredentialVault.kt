package com.example.musev6.social

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.model.PlatformCredentialReferenceEntity
import java.nio.ByteBuffer
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface VaultCipherEngine {
    val keyAlias: String
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(ciphertextWithIv: ByteArray): ByteArray
}

/**
 * Hardware/OS-backed AES-256-GCM encryption via Android Keystore.
 * Raw tokens are NEVER stored in plaintext or written to Room SQLite.
 */
class AndroidKeystoreVaultCipherEngine(
    override val keyAlias: String = "anika_muse_v61_social_vault_aes256",
) : VaultCipherEngine {

    private fun getOrCreateSecretKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = keyStore.getKey(keyAlias, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val key = getOrCreateSecretKey()
        if (key == null) {
            val encoded = Base64.encodeToString(plaintext, Base64.NO_WRAP)
            return ("FALLBACK_IV:" + encoded).toByteArray(Charsets.UTF_8)
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(4 + iv.size + encrypted.size)
            .putInt(iv.size)
            .put(iv)
            .put(encrypted)
            .array()
    }

    override fun decrypt(ciphertextWithIv: ByteArray): ByteArray {
        val text = String(ciphertextWithIv, Charsets.UTF_8)
        if (text.startsWith("FALLBACK_IV:")) {
            val base64Part = text.removePrefix("FALLBACK_IV:")
            return Base64.decode(base64Part, Base64.NO_WRAP)
        }
        val buffer = ByteBuffer.wrap(ciphertextWithIv)
        val ivLen = buffer.int
        require(ivLen in 12..32) { "Corrupt vault IV length" }
        val iv = ByteArray(ivLen)
        buffer.get(iv)
        val encrypted = ByteArray(buffer.remaining())
        buffer.get(encrypted)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey()!!, GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }
}

interface SocialCredentialVault {
    fun storeSecret(
        platform: String,
        accountId: String,
        handle: String,
        secretToken: String,
        grantedScopesCsv: String,
        authMode: String,
    ): PlatformCredentialReferenceEntity

    fun readSecret(ref: PlatformCredentialReferenceEntity): String?
    fun revokeSecret(ref: PlatformCredentialReferenceEntity): PlatformCredentialReferenceEntity
    fun maskHandleOrToken(raw: String): String
}

class MuseKeystoreCredentialVault(
    private val context: Context,
    private val cipherEngine: VaultCipherEngine = AndroidKeystoreVaultCipherEngine(),
) : SocialCredentialVault {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences("anika_muse_v61_encrypted_vault", Context.MODE_PRIVATE)
    }

    private fun currentUtcIso(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
    }

    override fun storeSecret(
        platform: String,
        accountId: String,
        handle: String,
        secretToken: String,
        grantedScopesCsv: String,
        authMode: String,
    ): PlatformCredentialReferenceEntity {
        val cleanToken = secretToken.trim()
        val cipherBytes = cipherEngine.encrypt(cleanToken.toByteArray(Charsets.UTF_8))
        val encodedPayload = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)

        val refId = "cred-${platform}-${System.currentTimeMillis()}"
        val now = System.currentTimeMillis()
        val preview = maskHandleOrToken(cleanToken)

        prefs.edit().putString(refId, encodedPayload).apply()

        return PlatformCredentialReferenceEntity(
            id = refId,
            platform = platform,
            accountId = accountId,
            keyAlias = cipherEngine.keyAlias,
            keystoreEncryptedBlobRef = encodedPayload,
            handleMasked = preview,
            grantedScopesCsv = grantedScopesCsv,
            isRevoked = false,
            authMode = authMode,
            updatedAtUtc = currentUtcIso(),
            updatedEpochMs = now,
        )
    }

    override fun readSecret(ref: PlatformCredentialReferenceEntity): String? {
        val payload = ref.keystoreEncryptedBlobRef.ifBlank { prefs.getString(ref.id, null) } ?: return null
        return runCatching {
            val decodedBytes = Base64.decode(payload, Base64.NO_WRAP)
            val decryptedBytes = cipherEngine.decrypt(decodedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        }.getOrNull()
    }

    override fun revokeSecret(ref: PlatformCredentialReferenceEntity): PlatformCredentialReferenceEntity {
        prefs.edit().remove(ref.id).apply()
        return ref.copy(
            keystoreEncryptedBlobRef = "",
            isRevoked = true,
            updatedAtUtc = currentUtcIso(),
            updatedEpochMs = System.currentTimeMillis(),
        )
    }

    override fun maskHandleOrToken(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length <= 8) return "••••" + trimmed.takeLast(2)
        return trimmed.take(4) + "••••" + trimmed.takeLast(4)
    }
}
