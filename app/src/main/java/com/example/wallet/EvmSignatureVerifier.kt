package com.example.wallet

import com.example.data.model.AnikaSeedData
import org.web3j.crypto.Keys
import org.web3j.crypto.Sign
import org.web3j.utils.Numeric
import java.math.BigInteger

data class SignatureVerificationResult(
    val isValid: Boolean,
    val recoveredAddress: String?,
    val expectedAddress: String,
    val matchesAnikaTreasury: Boolean,
    val errorMessage: String? = null,
)

object EvmSignatureVerifier {

    private val evmAddressRegex = Regex("^0x[0-9a-fA-F]{40}$")

    fun isValidEvmAddress(address: String): Boolean {
        return evmAddressRegex.matches(address.trim())
    }

    fun buildOwnershipChallenge(
        assetTitle: String,
        assetIdentifier: String,
        walletAddress: String,
        nonce: String,
        timestampIso: String,
    ): String {
        return buildString {
            appendLine("Anika Incorporated • On-Chain Asset Ownership Verification")
            appendLine("Domain: ${AnikaSeedData.profile.ensName}")
            appendLine("Network: Base Mainnet (Chain ID 8453)")
            appendLine("Asset: $assetTitle")
            appendLine("Identifier: $assetIdentifier")
            appendLine("Signer: $walletAddress")
            appendLine("Nonce: $nonce")
            append("Timestamp: $timestampIso")
        }
    }

    fun verifyPersonalSign(
        message: String,
        signatureHex: String,
        expectedAddress: String,
        treasuryAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    ): SignatureVerificationResult {
        val cleanExpected = expectedAddress.trim()
        if (!isValidEvmAddress(cleanExpected)) {
            return SignatureVerificationResult(
                isValid = false,
                recoveredAddress = null,
                expectedAddress = cleanExpected,
                matchesAnikaTreasury = false,
                errorMessage = "Enter a valid 0x EVM wallet address.",
            )
        }

        val cleanSig = signatureHex.trim()
        val sigBytes = runCatching { Numeric.hexStringToByteArray(cleanSig) }.getOrNull()
        if (sigBytes == null || sigBytes.size != 65) {
            return SignatureVerificationResult(
                isValid = false,
                recoveredAddress = null,
                expectedAddress = cleanExpected,
                matchesAnikaTreasury = false,
                errorMessage = "Signature must be a valid 65-byte (130 hex char) ECDSA signature.",
            )
        }

        val r = sigBytes.copyOfRange(0, 32)
        val s = sigBytes.copyOfRange(32, 64)
        val rawV = sigBytes[64].toInt() and 0xFF
        val normalizedV: Byte = when {
            rawV == 0 || rawV == 1 -> (rawV + 27).toByte()
            rawV == 27 || rawV == 28 -> rawV.toByte()
            rawV >= 35 -> (((rawV - 35) % 2) + 27).toByte()
            else -> rawV.toByte()
        }

        val signatureData = Sign.SignatureData(normalizedV, r, s)
        val messageBytes = message.toByteArray(Charsets.UTF_8)

        val recoveredPubKey: BigInteger = runCatching {
            Sign.signedPrefixedMessageToKey(messageBytes, signatureData)
        }.getOrElse { err ->
            return SignatureVerificationResult(
                isValid = false,
                recoveredAddress = null,
                expectedAddress = cleanExpected,
                matchesAnikaTreasury = false,
                errorMessage = err.message ?: "ECDSA public key recovery failed.",
            )
        }

        val recoveredAddress = Keys.toChecksumAddress("0x" + Keys.getAddress(recoveredPubKey))
        val matchesExpected = recoveredAddress.equals(cleanExpected, ignoreCase = true)
        val matchesTreasury = recoveredAddress.equals(treasuryAddress.trim(), ignoreCase = true)

        return SignatureVerificationResult(
            isValid = matchesExpected,
            recoveredAddress = recoveredAddress,
            expectedAddress = Keys.toChecksumAddress(cleanExpected),
            matchesAnikaTreasury = matchesTreasury,
            errorMessage = if (matchesExpected) {
                null
            } else {
                "Recovered signer $recoveredAddress does not match linked address ${Keys.toChecksumAddress(cleanExpected)}."
            },
        )
    }
}
