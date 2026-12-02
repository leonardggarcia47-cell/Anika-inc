package com.example.lending

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ZkSealedEnvelope(
    val cipherAlgorithm: String,
    val buildId: String,
    val ivBase64: String,
    val ciphertextBase64: String,
)

object IpExchangeRuntimeConfig {
    const val SYSTEM_BUILD_ID = "Gemini Anika Inc 7.9"
    const val BUILD_SERIES = "7.9"
    const val EXECUTION_ENV = "Production-Ready / Institutional Grade"

    const val MASTER_KEY_CIPHER = "AES-GCM-256"
    const val ZK_SECURITY_ENVELOPE_ACTIVE = true

    const val AI_PROVIDER = "Google GenAI (@google/genai) • Gemini Anika Inc 7.9"
    val AI_MODELS_ACTIVE = listOf(
        "Gemini Anika Inc 7.9 Engine (gemini-3.8-flash)",
        "Multimodal 9-Pocket Asset Scanner",
        "Automated Title/Receipt OCR",
    )
    const val AI_TELEMETRY_LOGGING = true

    const val DEFAULT_RISK_MULTIPLIER = IpValuationEngine.DEFAULT_RISK_MULTIPLIER
    const val DEFAULT_ADVANCE_RATE = IpValuationEngine.BORROWING_BASE_ADVANCE_RATE
    const val BAAS_GATEWAY_INTEGRATION = true

    private const val JCA_AES_GCM = "AES/GCM/NoPadding"
    private const val AES_KEY_BITS = 256
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun generateAes256MasterKey(): SecretKey {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(AES_KEY_BITS)
        return generator.generateKey()
    }

    fun sealZkPayloadEnvelope(
        plaintext: String,
        secretKey: SecretKey = generateAes256MasterKey(),
        aad: String = SYSTEM_BUILD_ID,
    ): ZkSealedEnvelope {
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(JCA_AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return ZkSealedEnvelope(
            cipherAlgorithm = MASTER_KEY_CIPHER,
            buildId = SYSTEM_BUILD_ID,
            ivBase64 = encoder.encodeToString(iv),
            ciphertextBase64 = encoder.encodeToString(encrypted),
        )
    }

    fun openZkPayloadEnvelope(
        envelope: ZkSealedEnvelope,
        secretKey: SecretKey,
        aad: String = SYSTEM_BUILD_ID,
    ): String {
        val decoder = Base64.getDecoder()
        val iv = decoder.decode(envelope.ivBase64)
        val ciphertext = decoder.decode(envelope.ciphertextBase64)
        val cipher = Cipher.getInstance(JCA_AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    fun toRuntimeEnvString(): String {
        val modelsFormatted = AI_MODELS_ACTIVE.joinToString(", ") { "\"$it\"" }
        return """
# ==========================================
# GEMINI ANIKA INC 7.9 - CORE RUNTIME CONFIG
# ==========================================

# SYSTEM IDENTIFIER
SYSTEM_BUILD_ID="$SYSTEM_BUILD_ID"
BUILD_SERIES="$BUILD_SERIES"
EXECUTION_ENV="$EXECUTION_ENV"

# CORE SECURITY & TRUST DOMAINS
MASTER_KEY_CIPHER="$MASTER_KEY_CIPHER"
ZK_SECURITY_ENVELOPE_ACTIVE=$ZK_SECURITY_ENVELOPE_ACTIVE

# AI & MULTIMODAL SERVICES CONFIG
AI_PROVIDER="$AI_PROVIDER"
AI_MODELS_ACTIVE=[$modelsFormatted]
AI_TELEMETRY_LOGGING=$AI_TELEMETRY_LOGGING

# LEDGER & LENDING PARAMETERS
DEFAULT_RISK_MULTIPLIER=$DEFAULT_RISK_MULTIPLIER
DEFAULT_ADVANCE_RATE=0.50
BAAS_GATEWAY_INTEGRATION=$BAAS_GATEWAY_INTEGRATION
        """.trimIndent()
    }
}
