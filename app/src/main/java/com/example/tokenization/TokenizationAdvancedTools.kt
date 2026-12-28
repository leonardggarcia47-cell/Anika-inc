package com.example.tokenization

import com.example.wallet.EvmSignatureVerifier
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.crypto.Keys
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class Erc2981RoyaltyResult(
    val selectorHex: String,
    val tokenContract: String,
    val tokenId: String,
    val receiverAddress: String,
    val salePriceUsd: Double,
    val royaltyBps: Int,
    val incomingRoyaltyUsd: Double,
    val creatorPaidOutUsd: Double = 0.0,
    val calldataHex: String,
    val eip681Uri: String,
    val configJson: String,
)

data class Erc6551TbaSpecResult(
    val registryAddress: String,
    val implementationAddress: String,
    val chainId: Long,
    val tokenContract: String,
    val tokenId: String,
    val saltBytes32: String,
    val deterministicBindingHash: String,
    val createAccountCalldataHex: String,
    val eip681Uri: String,
    val summaryNote: String,
)

data class EasLegalAttestationResult(
    val easContractAddress: String,
    val schemaRegistryAddress: String,
    val chainId: Long,
    val legalEntity: String,
    val ipDocketRef: String,
    val tokenContract: String,
    val tokenId: String,
    val ownerWallet: String,
    val documentSha256: String,
    val attestationDigestSha256: String,
    val attestationJson: String,
)

data class Erc1155BatchMintResult(
    val selectorHex: String,
    val contractAddress: String,
    val recipientAddress: String,
    val tokenIds: List<BigInteger>,
    val amounts: List<BigInteger>,
    val totalUnits: BigInteger,
    val calldataHex: String,
    val eip681Uri: String,
)

/**
 * Real ABI encoders, canonical Base (8453) contract addresses, and schema generators for:
 * - ERC-2981 NFT Royalty Standard (incoming creator royalties only, 0% paid out by creator)
 * - ERC-6551 Token-Bound Accounts (TBA) v0.3.1 registry
 * - EAS (Ethereum Attestation Service) legal wrapper attestations on Base
 * - ERC-1155 gas-efficient batch mint calldata
 */
object TokenizationAdvancedToolsEngine {

    const val ERC6551_REGISTRY_V031 = "0x000000006551c19487814612e58FE06813775758"
    const val ERC6551_DEFAULT_IMPL = "0x55266d75D1a14E4572138116aF39863Ed6596E7F"
    const val EAS_BASE_CONTRACT = "0x4200000000000000000000000000000000000021"
    const val EAS_BASE_SCHEMA_REGISTRY = "0x4200000000000000000000000000000000000020"

    const val SIG_ERC2981_ROYALTY_INFO = "royaltyInfo(uint256,uint256)"
    const val SIG_ERC6551_CREATE_ACCOUNT = "createAccount(address,bytes32,uint256,address,uint256)"
    const val SIG_ERC1155_MINT_BATCH = "mintBatch(address,uint256[],uint256[],bytes)"

    fun buildErc2981RoyaltySpec(
        tokenContract: String,
        tokenIdRaw: String,
        receiverAddress: String,
        salePriceUsd: Double,
        incomingRoyaltyPercent: Double,
        chainId: Long = 8453L,
    ): Erc2981RoyaltyResult {
        val cleanToken = TokenizationGovernanceEngine.requireValidNonZeroAddress(tokenContract, "token contract")
        val cleanReceiver = TokenizationGovernanceEngine.requireValidNonZeroAddress(receiverAddress, "royalty receiver")
        require(salePriceUsd.isFinite() && salePriceUsd > 0.0) { "Sale price USD must be greater than 0." }
        val safePct = incomingRoyaltyPercent.coerceIn(0.0, 50.0)
        val bps = Math.round(safePct * 100.0).toInt()
        val tokenId = parseNonNegativeUint(tokenIdRaw.ifBlank { "1" }, "token ID")
        // Encode sale price in cents as a clean uint256 reference for royaltyInfo(tokenId, salePrice)
        val salePriceCents = BigInteger.valueOf(Math.round(salePriceUsd * 100.0))

        val selector = TokenizationGovernanceEngine.functionSelectorHex(SIG_ERC2981_ROYALTY_INFO)
        val calldata = selector + padUint256(tokenId) + padUint256(salePriceCents)
        val incomingUsd = salePriceUsd * (bps / 10_000.0)
        val uri = "ethereum:$cleanToken@$chainId?value=0&data=$calldata"

        val configJson = JSONObject().apply {
            put("standard", "ERC-2981")
            put("chainId", chainId)
            put("contract", cleanToken)
            put("tokenId", tokenId.toString())
            put("royaltyReceiver", cleanReceiver)
            put("royaltyBasisPoints", bps)
            put("incomingRoyaltyPercent", bps / 100.0)
            put("creatorPaidOutPercent", 0.0)
            put("sampleSalePriceUsd", round2(salePriceUsd))
            put("incomingRoyaltyUsd", round2(incomingUsd))
            put("selector", selector)
        }.toString(2)

        return Erc2981RoyaltyResult(
            selectorHex = selector,
            tokenContract = cleanToken,
            tokenId = tokenId.toString(),
            receiverAddress = cleanReceiver,
            salePriceUsd = salePriceUsd,
            royaltyBps = bps,
            incomingRoyaltyUsd = incomingUsd,
            creatorPaidOutUsd = 0.0,
            calldataHex = calldata,
            eip681Uri = uri,
            configJson = configJson,
        )
    }

    fun buildErc6551TbaSpec(
        tokenContract: String,
        tokenIdRaw: String,
        saltLabel: String = "ANIKA-IP-TBA-V1",
        implementationAddress: String = ERC6551_DEFAULT_IMPL,
        chainId: Long = 8453L,
    ): Erc6551TbaSpecResult {
        val cleanToken = TokenizationGovernanceEngine.requireValidNonZeroAddress(tokenContract, "token contract")
        val cleanImpl = TokenizationGovernanceEngine.requireValidNonZeroAddress(implementationAddress, "TBA implementation")
        val tokenId = parseNonNegativeUint(tokenIdRaw.ifBlank { "1" }, "token ID")
        val cleanSaltLabel = saltLabel.trim().ifBlank { "ANIKA-IP-TBA-V1" }
        val saltBytes32 = "0x" + Hash.sha3String(cleanSaltLabel).removePrefix("0x").lowercase(Locale.US)

        val selector = TokenizationGovernanceEngine.functionSelectorHex(SIG_ERC6551_CREATE_ACCOUNT)
        val calldata = selector +
            padAddress(cleanImpl) +
            saltBytes32.removePrefix("0x") +
            padUint256(BigInteger.valueOf(chainId)) +
            padAddress(cleanToken) +
            padUint256(tokenId)

        val bindingPayload = "$ERC6551_REGISTRY_V031|$cleanImpl|$saltBytes32|$chainId|$cleanToken|$tokenId"
        val bindingHash = sha256Hex(bindingPayload)
        val uri = "ethereum:$ERC6551_REGISTRY_V031@$chainId?value=0&data=$calldata"

        return Erc6551TbaSpecResult(
            registryAddress = ERC6551_REGISTRY_V031,
            implementationAddress = cleanImpl,
            chainId = chainId,
            tokenContract = cleanToken,
            tokenId = tokenId.toString(),
            saltBytes32 = saltBytes32,
            deterministicBindingHash = bindingHash,
            createAccountCalldataHex = calldata,
            eip681Uri = uri,
            summaryNote = "Calls canonical ERC-6551 v0.3.1 registry on Base ($chainId) so this IP NFT owns its own smart account for sub-licenses & incoming royalties.",
        )
    }

    fun buildEasLegalAttestation(
        legalEntity: String,
        ipDocketRef: String,
        tokenContract: String,
        tokenIdRaw: String,
        ownerWallet: String,
        jurisdiction: String = "US-WA",
        documentReference: String = "",
        chainId: Long = 8453L,
    ): EasLegalAttestationResult {
        val cleanEntity = legalEntity.trim().ifBlank { "Anika Incorporated" }
        val cleanDocket = ipDocketRef.trim()
        require(cleanDocket.isNotEmpty()) { "Enter an IP docket or registration reference." }
        val cleanToken = TokenizationGovernanceEngine.requireValidNonZeroAddress(tokenContract, "token contract")
        val cleanOwner = TokenizationGovernanceEngine.requireValidNonZeroAddress(ownerWallet, "owner wallet")
        val tokenId = parseNonNegativeUint(tokenIdRaw.ifBlank { "1" }, "token ID")
        val cleanJurisdiction = jurisdiction.trim().ifBlank { "US-WA" }
        val docSha = sha256Hex(
            "$cleanEntity|$cleanDocket|$cleanJurisdiction|${documentReference.trim()}|$cleanToken|$tokenId",
        )

        val attestationObj = JSONObject().apply {
            put("schema", "string legalEntity, string docketRef, address tokenContract, uint256 tokenId, address creatorBeneficiary, bytes32 documentSha256, string jurisdiction, uint16 creatorPaidOutBps")
            put("easContract", EAS_BASE_CONTRACT)
            put("schemaRegistry", EAS_BASE_SCHEMA_REGISTRY)
            put("chainId", chainId)
            put("recipient", cleanOwner)
            put("revocable", true)
            put(
                "data",
                JSONObject().apply {
                    put("legalEntity", cleanEntity)
                    put("docketRef", cleanDocket)
                    put("tokenContract", cleanToken)
                    put("tokenId", tokenId.toString())
                    put("creatorBeneficiary", cleanOwner)
                    put("documentSha256", docSha)
                    put("jurisdiction", cleanJurisdiction)
                    put("creatorPaidOutBps", 0)
                    put("documentReference", documentReference.trim())
                },
            )
            put("disclosure", "Local EAS attestation blueprint only — not yet submitted on-chain.")
        }
        val json = attestationObj.toString(2)
        val digest = sha256Hex(json)

        return EasLegalAttestationResult(
            easContractAddress = EAS_BASE_CONTRACT,
            schemaRegistryAddress = EAS_BASE_SCHEMA_REGISTRY,
            chainId = chainId,
            legalEntity = cleanEntity,
            ipDocketRef = cleanDocket,
            tokenContract = cleanToken,
            tokenId = tokenId.toString(),
            ownerWallet = cleanOwner,
            documentSha256 = docSha,
            attestationDigestSha256 = digest,
            attestationJson = json,
        )
    }

    fun buildErc1155BatchMintCalldata(
        contractAddress: String,
        recipientAddress: String,
        tokenIdsCsv: String,
        amountsCsv: String,
        chainId: Long = 8453L,
    ): Erc1155BatchMintResult {
        val cleanContract = TokenizationGovernanceEngine.requireValidNonZeroAddress(contractAddress, "ERC-1155 contract")
        val cleanRecipient = TokenizationGovernanceEngine.requireValidNonZeroAddress(recipientAddress, "recipient wallet")

        val idTokens = tokenIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val amtTokens = amountsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        require(idTokens.isNotEmpty()) { "Enter at least one token ID (e.g. 1,2,3)." }
        require(idTokens.size == amtTokens.size) { "Token IDs count (${idTokens.size}) must match amounts count (${amtTokens.size})." }

        val ids = idTokens.map { parseNonNegativeUint(it, "token ID '$it'") }
        val amounts = amtTokens.map {
            val v = parseNonNegativeUint(it, "amount '$it'")
            require(v > BigInteger.ZERO) { "Mint amount '$it' must be greater than 0." }
            v
        }

        // Standard ABI encoding for mintBatch(address to, uint256[] ids, uint256[] amounts, bytes data)
        val selector = TokenizationGovernanceEngine.functionSelectorHex(SIG_ERC1155_MINT_BATCH)
        val n = ids.size
        val headBytes = 4 * 32 // to, idsOffset, amountsOffset, dataOffset
        val idsOffset = headBytes
        val amountsOffset = idsOffset + (1 + n) * 32
        val dataOffset = amountsOffset + (1 + n) * 32

        val payload = buildString {
            append(selector)
            append(padAddress(cleanRecipient))
            append(padUint256(BigInteger.valueOf(idsOffset.toLong())))
            append(padUint256(BigInteger.valueOf(amountsOffset.toLong())))
            append(padUint256(BigInteger.valueOf(dataOffset.toLong())))
            append(padUint256(BigInteger.valueOf(n.toLong())))
            ids.forEach { append(padUint256(it)) }
            append(padUint256(BigInteger.valueOf(n.toLong())))
            amounts.forEach { append(padUint256(it)) }
            append(padUint256(BigInteger.ZERO)) // empty bytes data length
        }

        val totalUnits = amounts.fold(BigInteger.ZERO) { acc, v -> acc + v }
        val uri = "ethereum:$cleanContract@$chainId?value=0&data=$payload"

        return Erc1155BatchMintResult(
            selectorHex = selector,
            contractAddress = cleanContract,
            recipientAddress = cleanRecipient,
            tokenIds = ids,
            amounts = amounts,
            totalUnits = totalUnits,
            calldataHex = payload,
            eip681Uri = uri,
        )
    }

    fun standardsBlueprintSummary(): List<Pair<String, String>> = listOf(
        "1. Legal Wrapper & EAS" to "Bind copyright/patent docket SHA-256 to wallet via EAS on Base ($EAS_BASE_CONTRACT).",
        "2. Asset Container (ERC-1155 / 721)" to "Batch-mint unique deeds & fractional slices in one gas-efficient Base tx.",
        "3. Token-Bound Account (ERC-6551)" to "Give each IP NFT its own smart account ($ERC6551_REGISTRY_V031) to hold sub-licenses & yield.",
        "4. Royalty Router (ERC-2981)" to "Route incoming secondary royalties directly to creator beneficiary (0% paid by creator).",
        "5. Compliance Gate (ERC-3643 optional)" to "Layer allowlist/KYC transfer rules if issuing regulated fractional RWA securities.",
    )

    private fun parseNonNegativeUint(raw: String, label: String): BigInteger {
        val clean = raw.trim()
        val parsed = runCatching { BigInteger(clean) }.getOrNull()
            ?: throw IllegalArgumentException("Enter a valid non-negative integer for $label.")
        require(parsed >= BigInteger.ZERO) { "$label cannot be negative." }
        return parsed
    }

    private fun padAddress(address: String): String {
        require(EvmSignatureVerifier.isValidEvmAddress(address)) { "Invalid EVM address." }
        val checksumOrRaw = runCatching { Keys.toChecksumAddress(address) }.getOrDefault(address)
        return checksumOrRaw.removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
    }

    private fun padUint256(value: BigInteger): String =
        value.toString(16).lowercase(Locale.US).padStart(64, '0')

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return "0x" + digest.joinToString("") { "%02x".format(it) }
    }

    private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}
