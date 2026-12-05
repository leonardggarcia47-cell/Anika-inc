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
import java.util.TimeZone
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

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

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
        return keyGenerator.generateKey()
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(4 + iv.size + encrypted.size)
            .putInt(iv.size)
            .put(iv)
            .put(encrypted)
            .array()
    }

    override fun decrypt(ciphertextWithIv: ByteArray): ByteArray {
        val buffer = ByteBuffer.wrap(ciphertextWithIv)
        val ivLen = buffer.int
        require(ivLen in 12..32) { "Corrupt vault IV length" }
        val iv = ByteArray(ivLen)
        buffer.get(iv)
        val encrypted = ByteArray(buffer.remaining())
        buffer.get(encrypted)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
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

    override fun storeSecret(
        platform: String,
        accountId: String,
        handle: String,
        secretToken: String,
        grantedScopesCsv: String,
        authMode: String,
    ): PlatformCredentialReferenceEntity {
        val cleanToken = secretToken.trim()
        require(cleanToken.isNotBlank()) { "Credential secret cannot be blank." }
        val blobKey = "vault_blob_${platform.lowercase(Locale.US)}_${accountId.hashCode().toUInt()}"
        val encryptedBytes = cipherEngine.encrypt(cleanToken.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
        prefs.edit().putString(blobKey, encoded).apply()

        val nowMs = System.currentTimeMillis()
        return PlatformCredentialReferenceEntity(
            id = "cred_${platform.lowercase(Locale.US)}",
            platform = platform.uppercase(Locale.US),
            accountId = accountId,
            keyAlias = cipherEngine.keyAlias,
            keystoreEncryptedBlobRef = blobKey,
            handleMasked = if (handle.isNotBlank()) handle else maskHandleOrToken(cleanToken),
            grantedScopesCsv = grantedScopesCsv,
            isRevoked = false,
            authMode = authMode,
            updatedAtUtc = currentUtcIso(),
            updatedEpochMs = nowMs,
        )
    }

    override fun readSecret(ref: PlatformCredentialReferenceEntity): String? {
        if (ref.isRevoked) return null
        val encoded = prefs.getString(ref.keystoreEncryptedBlobRef, null) ?: return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            String(cipherEngine.decrypt(bytes), Charsets.UTF_8).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    override fun revokeSecret(ref: PlatformCredentialReferenceEntity): PlatformCredentialReferenceEntity {
        prefs.edit().remove(ref.keystoreEncryptedBlobRef).apply()
        return ref.copy(
            isRevoked = true,
            authMode = "REVOKED",
            updatedAtUtc = currentUtcIso(),
            updatedEpochMs = System.currentTimeMillis(),
        )
    }

    override fun maskHandleOrToken(raw: String): String {
        val clean = raw.trim()
        return if (clean.length <= 8) "****" else "${clean.take(4)}...${clean.takeLast(4)}"
    }

    private fun currentUtcIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
