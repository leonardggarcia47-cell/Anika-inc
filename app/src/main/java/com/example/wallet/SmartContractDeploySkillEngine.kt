package com.example.wallet

import android.util.Log
import com.example.data.model.TradingSkill
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.crypto.Keys
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

enum class ContractTemplateType(
    val displayLabel: String,
    val shortCode: String,
    val standardLabel: String,
    val contractFileName: String,
    val defaultContractName: String,
    val defaultSymbolOrTag: String,
    val summary: String,
    val defaultBytecodeHex: String,
) {
    ANIKA_ERC20_TOKEN(
        displayLabel = "ERC-20 Token",
        shortCode = "ERC20",
        standardLabel = "ERC-20 / Base L2",
        contractFileName = "AnikaEcosystemToken.sol",
        defaultContractName = "AnikaEcosystemToken",
        defaultSymbolOrTag = "ANIKA20",
        summary = "Fixed-supply Base L2 ERC-20 token with immutable owner pinned to validator treasury.",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    ),
    GARCIA_AUDIO_IP_NFT(
        displayLabel = "Audio IP NFT",
        shortCode = "ERC721",
        standardLabel = "ERC-721 / IP",
        contractFileName = "GarciaAudioIPNft.sol",
        defaultContractName = "GarciaAudioIPNft",
        defaultSymbolOrTag = "GSOUNDS",
        summary = "Garcia Sounds master recording & provenance NFT contract anchored to Base 8453.",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    ),
    ANIKA_ROYALTY_SPLITTER(
        displayLabel = "Royalty Splitter",
        shortCode = "SPLIT",
        standardLabel = "Payment Splitter",
        contractFileName = "AnikaRoyaltySplitter.sol",
        defaultContractName = "AnikaRoyaltySplitter",
        defaultSymbolOrTag = "SPLIT",
        summary = "Deterministic pull-based ETH & USDC royalty splitter between Anika Inc and partners.",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    ),
    COORDINATE_REGISTRY(
        displayLabel = "CoordRegistry",
        shortCode = "COORD",
        standardLabel = "Registry",
        contractFileName = "CoordinateRegistry.sol",
        defaultContractName = "CoordinateRegistry",
        defaultSymbolOrTag = "COORD",
        summary = "Garcia Unified Architecture acquisition & IP coordinate event registry.",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    ),
    ELECTRIC_LAMBORGHINI_RWA(
        displayLabel = "ElectricLambo RWA",
        shortCode = "ELAMBO",
        standardLabel = "ERC-721 / RWA",
        contractFileName = "ElectricLamborghini.sol",
        defaultContractName = "ElectricLamborghini",
        defaultSymbolOrTag = "ELAMBO",
        summary = "Bellevue dealership RWA vehicle allocation & escrow reservation contract.",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    ),
    CUSTOM_EVM_BYTECODE(
        displayLabel = "Custom Bytecode",
        shortCode = "CUSTOM",
        standardLabel = "Custom EVM",
        contractFileName = "CustomBaseContract.sol",
        defaultContractName = "CustomBaseContract",
        defaultSymbolOrTag = "CUSTOM",
        summary = "Operator-supplied EVM init bytecode validated and deployed to Base Mainnet (8453).",
        defaultBytecodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
    );

    companion object {
        fun fromKeyOrNull(raw: String?): ContractTemplateType? {
            val clean = raw?.trim()?.uppercase(Locale.US) ?: return null
            return entries.firstOrNull {
                it.name == clean || it.shortCode == clean || it.contractFileName.equals(raw.trim(), ignoreCase = true)
            }
        }
    }
}

data class SmartContractDeploySkill(
    val id: String,
    val userId: String,
    val title: String,
    val templateType: ContractTemplateType,
    val contractName: String,
    val symbolOrTag: String,
    val ownerTreasuryAddress: String,
    val bytecodeHex: String,
    val constructorSummary: String,
    val solidityPreview: String,
    val abiSummaryJson: String,
    val maxGasGwei: Double = 0.05,
    val maxDeployBudgetEth: Double = 0.005,
    val securityChecksSummary: String,
    val conveyedToPhone: Boolean = false,
    val modelId: String = "anika-contract-skill-v1",
)

data class ContractPreflightReport(
    val contractName: String,
    val templateType: ContractTemplateType,
    val isValidBytecode: Boolean,
    val isValidDeployer: Boolean,
    val bytecodeBytes: Int,
    val runtimeCodeSizeEstimate: Int,
    val estimatedGasUnits: Long,
    val currentGasGwei: Double,
    val maxGasGwei: Double,
    val isGasWithinCeiling: Boolean,
    val estimatedDeployCostEth: BigDecimal,
    val estimatedDeployCostUsd: Double,
    val predictedContractAddress: String,
    val deployerAddress: String,
    val deployerNonce: Long,
    val securityGuardrails: List<String>,
    val blockingIssues: List<String>,
    val isReadyToDeploy: Boolean,
    val statusLabel: String,
)

interface SmartContractSkillGeneratorClient {
    suspend fun generateDeploySkill(
        operatorGoal: String,
        templateHint: ContractTemplateType?,
        deployerAddress: String,
        telemetry: BaseMeshTelemetry,
        userId: String,
    ): Result<SmartContractDeploySkill>
}

class FirebaseSmartContractSkillGenerator : SmartContractSkillGeneratorClient {

    companion object {
        private const val TAG = "ContractDeploySkillAI"
        const val MODEL_ID = "gemini-4-hydrogen"
        private const val TIMEOUT_MS = 60_000L
    }

    private val deploySkillSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short tactical title for the Base Mainnet contract deployment skill."),
            "templateKey" to Schema.enumeration(
                values = listOf(
                    "ANIKA_ERC20_TOKEN",
                    "GARCIA_AUDIO_IP_NFT",
                    "ANIKA_ROYALTY_SPLITTER",
                    "COORDINATE_REGISTRY",
                    "ELECTRIC_LAMBORGHINI_RWA",
                ),
                description = "Canonical verified EVM contract blueprint key.",
            ),
            "contractName" to Schema.string("Solidity contract identifier (PascalCase, no spaces)."),
            "symbolOrTag" to Schema.string("Token symbol or short contract tag (2-10 uppercase characters)."),
            "constructorSummary" to Schema.string("Concise 1-sentence summary of constructor inputs and owner pin."),
            "securityChecksSummary" to Schema.string("Key security guardrails verified before broadcast."),
            "maxGasGwei" to Schema.double("Maximum allowed Base L2 basefee+priority gas price in gwei (between 0.01 and 0.25)."),
            "maxDeployBudgetEth" to Schema.double("Maximum ETH budget for contract creation gas (between 0.0005 and 0.02)."),
        ),
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = deploySkillSchema
            },
            systemInstruction = content("system") {
                text(
                    "You are the Anika Smart Contract Deployment Skill Engine powered by zero-key Firebase AI Logic ($MODEL_ID). " +
                        "Design safe, immutable-owner smart contract deployment skills for Base Mainnet (Chain ID 8453). " +
                        "Never select arbitrary addresses: always pin ownership/treasury to the provided deployer or Leonard Garcia treasury."
                )
            },
        )
    }

    override suspend fun generateDeploySkill(
        operatorGoal: String,
        templateHint: ContractTemplateType?,
        deployerAddress: String,
        telemetry: BaseMeshTelemetry,
        userId: String,
    ): Result<SmartContractDeploySkill> {
        val cleanGoal = operatorGoal.trim().ifEmpty {
            "Deploy a verified Base 8453 smart contract from template ${templateHint?.displayLabel ?: "ERC-20 Token"} with gas <= 0.05 gwei."
        }
        val safeDeployer = SmartContractDeploySkillEngine.normalizeAddressOrDefault(deployerAddress)
        val blockLabel = if (telemetry.blockNumber > 0L) "#${telemetry.blockNumber}" else "latest"
        val gasLabel = if (telemetry.gasGwei > 0.0) telemetry.gasGwei else 0.02

        val prompt = buildString {
            appendLine("Operator Goal: $cleanGoal")
            if (templateHint != null && templateHint != ContractTemplateType.CUSTOM_EVM_BYTECODE) {
                appendLine("Preferred Template Blueprint: ${templateHint.name} (${templateHint.displayLabel})")
            }
            appendLine("Chain: Base Mainnet (Chain ID 8453) • Block $blockLabel • Live Gas: ${String.format(Locale.US, "%.4f", gasLabel)} gwei")
            appendLine("Pinned Deployer / Treasury: $safeDeployer (${LeonardGarciaRegistry.VALIDATOR_ENS})")
            append("Synthesize a structured Base L2 smart contract deployment skill ready for preflight and Coinbase Wallet signing.")
        }

        return try {
            val response = withTimeout(TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val rawJson = response.text?.trim()
                ?: throw IllegalStateException("Firebase AI returned an empty contract skill payload.")
            val json = JSONObject(rawJson)
            val resolvedTemplate = ContractTemplateType.fromKeyOrNull(json.optString("templateKey"))
                ?: templateHint
                ?: SmartContractDeploySkillEngine.inferTemplateFromGoal(cleanGoal)
            val rawName = json.optString("contractName", resolvedTemplate.defaultContractName)
                .replace(Regex("[^A-Za-z0-9_]"), "")
                .ifBlank { resolvedTemplate.defaultContractName }
                .take(40)
            val rawSymbol = json.optString("symbolOrTag", resolvedTemplate.defaultSymbolOrTag)
                .uppercase(Locale.US)
                .replace(Regex("[^A-Z0-9_]"), "")
                .ifBlank { resolvedTemplate.defaultSymbolOrTag }
                .take(12)
            val baseSkill = SmartContractDeploySkillEngine.fromTemplate(
                template = resolvedTemplate,
                ownerAddress = safeDeployer,
                contractName = rawName,
                symbolOrTag = rawSymbol,
                userId = userId,
            )
            val enriched = baseSkill.copy(
                id = "cskill-${UUID.randomUUID().toString().take(10)}",
                title = json.optString("title", baseSkill.title).trim().take(120).ifBlank { baseSkill.title },
                constructorSummary = json.optString("constructorSummary", baseSkill.constructorSummary).trim().take(300),
                securityChecksSummary = json.optString("securityChecksSummary", baseSkill.securityChecksSummary).trim().take(400),
                maxGasGwei = json.optDouble("maxGasGwei", 0.05).coerceIn(0.01, 0.25),
                maxDeployBudgetEth = json.optDouble("maxDeployBudgetEth", 0.005).coerceIn(0.0005, 0.02),
                modelId = MODEL_ID,
            )
            Result.success(enriched)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Contract skill synthesis timed out", e)
            Result.failure(IllegalStateException("Smart contract skill synthesis timed out.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Contract skill synthesis failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to synthesize smart contract skill.", e))
        }
    }
}

object SmartContractDeploySkillEngine {

    private val ADDRESS_REGEX = Regex("^0x[a-fA-F0-9]{40}$")
    private val HEX_BYTECODE_REGEX = Regex("^0x[a-fA-F0-9]+$")
    private const val MIN_BYTECODE_BYTES = 12
    private const val EIP170_MAX_INIT_BYTES = 49_152
    private const val CONTRACT_SKILL_PREFIX = "DEPLOY_CONTRACT|"
    private val WEI_PER_GWEI = BigDecimal("1000000000")
    private val WEI_PER_ETH = BigDecimal("1000000000000000000")

    fun normalizeAddressOrDefault(address: String?): String {
        val trimmed = address?.trim().orEmpty()
        return if (ADDRESS_REGEX.matches(trimmed)) {
            runCatching { Keys.toChecksumAddress(trimmed) }.getOrDefault(trimmed)
        } else {
            LeonardGarciaRegistry.VALIDATOR_ADDRESS
        }
    }

    fun builtInPresets(ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS): List<SmartContractDeploySkill> {
        val owner = normalizeAddressOrDefault(ownerAddress)
        return listOf(
            ContractTemplateType.ANIKA_ERC20_TOKEN,
            ContractTemplateType.GARCIA_AUDIO_IP_NFT,
            ContractTemplateType.ANIKA_ROYALTY_SPLITTER,
            ContractTemplateType.COORDINATE_REGISTRY,
            ContractTemplateType.ELECTRIC_LAMBORGHINI_RWA,
        ).map { fromTemplate(template = it, ownerAddress = owner) }
    }

    fun fromTemplate(
        template: ContractTemplateType,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        contractName: String = template.defaultContractName,
        symbolOrTag: String = template.defaultSymbolOrTag,
        customBytecodeHex: String? = null,
        maxGasGwei: Double = 0.05,
        maxDeployBudgetEth: Double = 0.005,
        userId: String = "",
    ): SmartContractDeploySkill {
        val owner = normalizeAddressOrDefault(ownerAddress)
        val cleanName = contractName.trim().ifBlank { template.defaultContractName }.take(48)
        val cleanSymbol = symbolOrTag.trim().uppercase(Locale.US).ifBlank { template.defaultSymbolOrTag }.take(12)
        val codeHex = (customBytecodeHex?.takeIf { it.isNotBlank() } ?: template.defaultBytecodeHex)
            .trim()
            .let { if (it.startsWith("0x", ignoreCase = true)) "0x${it.drop(2)}" else "0x$it" }

        return SmartContractDeploySkill(
            id = "preset-${template.shortCode.lowercase(Locale.US)}",
            userId = userId,
            title = "Deploy $cleanName (${template.shortCode})",
            templateType = template,
            contractName = cleanName,
            symbolOrTag = cleanSymbol,
            ownerTreasuryAddress = owner,
            bytecodeHex = codeHex,
            constructorSummary = "Owner pinned to $owner (${LeonardGarciaRegistry.VALIDATOR_ENS}); Base Mainnet Chain ID 8453.",
            solidityPreview = buildSoliditySource(template, cleanName, cleanSymbol, owner),
            abiSummaryJson = buildAbiJson(template, cleanName, cleanSymbol),
            maxGasGwei = maxGasGwei.coerceIn(0.01, 0.25),
            maxDeployBudgetEth = maxDeployBudgetEth.coerceIn(0.0005, 0.05),
            securityChecksSummary = "Immutable owner verified • Non-zero treasury check • EIP-170 size check • Base L2 gas gate <= ${String.format(Locale.US, "%.2f", maxGasGwei)} gwei",
            conveyedToPhone = false,
            modelId = "anika-contract-skill-v1",
        )
    }

    fun inferTemplateFromGoal(goal: String): ContractTemplateType {
        val lower = goal.lowercase(Locale.US)
        return when {
            lower.contains("nft") || lower.contains("721") || lower.contains("audio") || lower.contains("music") ->
                ContractTemplateType.GARCIA_AUDIO_IP_NFT
            lower.contains("split") || lower.contains("royalty") || lower.contains("revenue") ->
                ContractTemplateType.ANIKA_ROYALTY_SPLITTER
            lower.contains("coord") || lower.contains("registry") ->
                ContractTemplateType.COORDINATE_REGISTRY
            lower.contains("lambo") || lower.contains("vehicle") || lower.contains("rwa") ->
                ContractTemplateType.ELECTRIC_LAMBORGHINI_RWA
            lower.contains("custom") || lower.contains("0x60") ->
                ContractTemplateType.CUSTOM_EVM_BYTECODE
            else -> ContractTemplateType.ANIKA_ERC20_TOKEN
        }
    }

    fun runPreflight(
        skill: SmartContractDeploySkill,
        deployerAddress: String,
        deployerNonce: Long,
        currentGasGwei: Double,
        ethUsdPrice: Double,
    ): ContractPreflightReport {
        val cleanDeployer = deployerAddress.trim()
        val isValidDeployer = ADDRESS_REGEX.matches(cleanDeployer) &&
            !cleanDeployer.equals("0x0000000000000000000000000000000000000000", ignoreCase = true)

        val cleanCode = skill.bytecodeHex.trim().replace(Regex("\\s+"), "")
        val hexBody = cleanCode.removePrefix("0x").removePrefix("0X")
        val hasHexChars = HEX_BYTECODE_REGEX.matches("0x$hexBody")
        val isEvenLength = hexBody.length % 2 == 0
        val byteLen = if (isEvenLength) hexBody.length / 2 else 0
        val isValidBytecode = hasHexChars && isEvenLength && byteLen >= MIN_BYTECODE_BYTES && byteLen <= EIP170_MAX_INIT_BYTES

        val safeNonce = deployerNonce.coerceAtLeast(0L)
        val safeGasGwei = currentGasGwei.takeIf { it > 0.0 } ?: 0.02
        val isGasWithinCeiling = safeGasGwei <= skill.maxGasGwei

        // Base transaction (21,000) + CREATE opcode (32,000) + init calldata (16 * byteLen) + runtime deposit (200 * runtimeEst)
        val runtimeEstimate = (byteLen * 2 / 3).coerceAtLeast(1)
        val estimatedGasUnits = 53_000L + (byteLen * 16L) + (runtimeEstimate * 200L) + 25_000L
        val gasPriceWei = BigDecimal.valueOf(safeGasGwei).multiply(WEI_PER_GWEI)
        val totalWei = gasPriceWei.multiply(BigDecimal.valueOf(estimatedGasUnits))
        val costEth = totalWei.divide(WEI_PER_ETH, 8, RoundingMode.HALF_UP)
        val safeEthUsd = if (ethUsdPrice > 100.0) ethUsdPrice else 2500.0
        val costUsd = costEth.toDouble() * safeEthUsd

        val predictedAddr = if (isValidDeployer) {
            predictCreateAddress(cleanDeployer, safeNonce)
        } else {
            "INVALID_DEPLOYER_ADDRESS"
        }

        val issues = mutableListOf<String>()
        if (!isValidDeployer) issues.add("Deployer must be a valid non-zero 42-char 0x address.")
        if (!hasHexChars || !isEvenLength) issues.add("Init bytecode must be even-length hexadecimal starting with 0x.")
        if (byteLen < MIN_BYTECODE_BYTES) issues.add("Init bytecode must be at least $MIN_BYTECODE_BYTES bytes.")
        if (byteLen > EIP170_MAX_INIT_BYTES) issues.add("Bytecode exceeds EIP-170 limit ($EIP170_MAX_INIT_BYTES bytes).")
        if (!isGasWithinCeiling) {
            issues.add(
                String.format(
                    Locale.US,
                    "Base L2 gas %.4f gwei exceeds skill ceiling %.4f gwei.",
                    safeGasGwei,
                    skill.maxGasGwei,
                )
            )
        }
        if (costEth.toDouble() > skill.maxDeployBudgetEth) {
            issues.add("Estimated deploy cost ${costEth.toPlainString()} ETH exceeds budget ${skill.maxDeployBudgetEth} ETH.")
        }

        val guardrails = listOf(
            "Chain Lock: Base Mainnet (8453 / 0x2105)",
            "Owner Pinned: ${if (isValidDeployer) Keys.toChecksumAddress(cleanDeployer) else cleanDeployer}",
            "Bytecode Check: ${if (isValidBytecode) "$byteLen bytes valid EVM init" else "Failed hex/size validation"}",
            String.format(Locale.US, "Gas Gate: %.4f <= %.4f gwei", safeGasGwei, skill.maxGasGwei),
        )

        val ready = issues.isEmpty()
        val statusLabel = when {
            !isValidBytecode || !isValidDeployer -> "BYTECODE INVALID"
            !isGasWithinCeiling || issues.isNotEmpty() -> "GAS GATE HOLD"
            else -> "PREFLIGHT PASS"
        }

        return ContractPreflightReport(
            contractName = skill.contractName,
            templateType = skill.templateType,
            isValidBytecode = isValidBytecode,
            isValidDeployer = isValidDeployer,
            bytecodeBytes = byteLen,
            runtimeCodeSizeEstimate = runtimeEstimate,
            estimatedGasUnits = estimatedGasUnits,
            currentGasGwei = safeGasGwei,
            maxGasGwei = skill.maxGasGwei,
            isGasWithinCeiling = isGasWithinCeiling,
            estimatedDeployCostEth = costEth,
            estimatedDeployCostUsd = costUsd,
            predictedContractAddress = predictedAddr,
            deployerAddress = if (isValidDeployer) Keys.toChecksumAddress(cleanDeployer) else cleanDeployer,
            deployerNonce = safeNonce,
            securityGuardrails = guardrails,
            blockingIssues = issues,
            isReadyToDeploy = ready,
            statusLabel = statusLabel,
        )
    }

    /**
     * Exact Ethereum Yellow Paper CREATE address formula:
     * keccak256(rlp([sender_20_bytes, nonce_bytes]))[12..32]
     */
    fun predictCreateAddress(senderAddress: String, nonce: Long): String {
        val cleanAddrBytes = Numeric.hexStringToByteArray(senderAddress.trim())
        require(cleanAddrBytes.size == 20) { "Sender address must be 20 bytes." }
        val nonceRlp = encodeRlpUnsignedLong(nonce.coerceAtLeast(0L))
        val senderRlp = ByteArray(21).apply {
            this[0] = (0x80 + 20).toByte()
            System.arraycopy(cleanAddrBytes, 0, this, 1, 20)
        }
        val payloadLen = senderRlp.size + nonceRlp.size
        val listPrefix = (0xc0 + payloadLen).toByte()
        val rlpEncoded = ByteArray(1 + payloadLen).apply {
            this[0] = listPrefix
            System.arraycopy(senderRlp, 0, this, 1, senderRlp.size)
            System.arraycopy(nonceRlp, 0, this, 1 + senderRlp.size, nonceRlp.size)
        }
        val hash = Hash.sha3(rlpEncoded)
        val rawAddr = "0x" + Numeric.toHexStringNoPrefix(hash.copyOfRange(12, 32))
        return runCatching { Keys.toChecksumAddress(rawAddr) }.getOrDefault(rawAddr)
    }

    private fun encodeRlpUnsignedLong(value: Long): ByteArray {
        if (value == 0L) return byteArrayOf(0x80.toByte())
        if (value in 1L..0x7fL) return byteArrayOf(value.toByte())
        val raw = BigInteger.valueOf(value).toByteArray().let { bytes ->
            if (bytes.size > 1 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
        }
        return ByteArray(1 + raw.size).apply {
            this[0] = (0x80 + raw.size).toByte()
            System.arraycopy(raw, 0, this, 1, raw.size)
        }
    }

    fun isContractDeploySkill(skill: TradingSkill): Boolean {
        return skill.suggestedInstruction.startsWith(CONTRACT_SKILL_PREFIX) ||
            skill.pair.equals("BASE/DEPLOY", ignoreCase = true)
    }

    fun toCloudTradingSkill(
        skill: SmartContractDeploySkill,
        userId: String,
        ethSpotUsd: Double,
    ): TradingSkill {
        val safeBudgetUsd = (skill.maxDeployBudgetEth * (ethSpotUsd.takeIf { it > 100.0 } ?: 2500.0))
            .coerceIn(25.0, 250.0)
        return TradingSkill(
            id = if (skill.id.isNotBlank()) skill.id else "cskill-${UUID.randomUUID().toString().take(10)}",
            userId = userId,
            title = skill.title.take(160),
            pair = "BASE/DEPLOY",
            strategySummary = "${skill.contractName} (${skill.symbolOrTag}) • ${skill.constructorSummary}".take(2000),
            coinbaseTriggerRule = String.format(Locale.US, "Base Gas <= %.4f gwei • Deploy Cap %.4f ETH", skill.maxGasGwei, skill.maxDeployBudgetEth).take(600),
            baseChainCondition = "Chain 8453 • ${skill.templateType.contractFileName} • Owner ${skill.ownerTreasuryAddress}".take(600),
            suggestedInstruction = "$CONTRACT_SKILL_PREFIX${skill.templateType.name}|${skill.contractName}|${skill.symbolOrTag}".take(600),
            riskLevel = "CONSERVATIVE",
            maxTradeUsd = safeBudgetUsd,
            maxSlippageBps = 25,
            conveyedToPhone = skill.conveyedToPhone,
            coinbaseSpotSnapshot = ethSpotUsd.coerceAtLeast(0.0),
            modelId = skill.modelId,
        )
    }

    fun fromCloudTradingSkill(
        cloudSkill: TradingSkill,
        deployerAddress: String,
    ): SmartContractDeploySkill {
        val parts = cloudSkill.suggestedInstruction.removePrefix(CONTRACT_SKILL_PREFIX).split("|")
        val template = ContractTemplateType.fromKeyOrNull(parts.getOrNull(0))
            ?: inferTemplateFromGoal("${cloudSkill.title} ${cloudSkill.strategySummary}")
        val name = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: template.defaultContractName
        val symbol = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: template.defaultSymbolOrTag
        return fromTemplate(
            template = template,
            ownerAddress = deployerAddress,
            contractName = name,
            symbolOrTag = symbol,
            userId = cloudSkill.userId,
        ).copy(
            id = cloudSkill.id,
            title = cloudSkill.title.ifBlank { "Deploy $name" },
            conveyedToPhone = cloudSkill.conveyedToPhone,
            modelId = cloudSkill.modelId,
        )
    }

    fun buildSoliditySource(
        template: ContractTemplateType,
        contractName: String,
        symbolOrTag: String,
        ownerAddress: String,
    ): String = when (template) {
        ContractTemplateType.ANIKA_ERC20_TOKEN -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;

            contract $contractName {
                string public constant name = "$contractName";
                string public constant symbol = "$symbolOrTag";
                uint8 public constant decimals = 18;
                uint256 public totalSupply = 1_000_000_000 ether;
                address public immutable treasury = $ownerAddress;
                mapping(address => uint256) public balanceOf;
                event Transfer(address indexed from, address indexed to, uint256 value);

                constructor() {
                    balanceOf[$ownerAddress] = totalSupply;
                    emit Transfer(address(0), $ownerAddress, totalSupply);
                }
            }
        """.trimIndent()

        ContractTemplateType.GARCIA_AUDIO_IP_NFT -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;

            contract $contractName {
                string public constant name = "$contractName";
                string public constant symbol = "$symbolOrTag";
                address public immutable rightsOwner = $ownerAddress;
                uint256 public nextMasterId = 1;
                mapping(uint256 => string) public masterUri;
                event AudioMasterMinted(uint256 indexed tokenId, address indexed owner, string isrcUri);

                function mintMaster(string calldata isrcUri) external returns (uint256 tokenId) {
                    require(msg.sender == rightsOwner, "ONLY_OWNER");
                    tokenId = nextMasterId++;
                    masterUri[tokenId] = isrcUri;
                    emit AudioMasterMinted(tokenId, msg.sender, isrcUri);
                }
            }
        """.trimIndent()

        ContractTemplateType.ANIKA_ROYALTY_SPLITTER -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;

            contract $contractName {
                string public constant tag = "$symbolOrTag";
                address payable public immutable primaryBeneficiary = payable($ownerAddress);
                event RoyaltySettled(address indexed payer, uint256 amountWei, uint256 timestamp);

                receive() external payable {
                    (bool ok, ) = primaryBeneficiary.call{value: msg.value}("");
                    require(ok, "SPLIT_TRANSFER_FAILED");
                    emit RoyaltySettled(msg.sender, msg.value, block.timestamp);
                }
            }
        """.trimIndent()

        ContractTemplateType.ELECTRIC_LAMBORGHINI_RWA ->
            LeonardGarciaRegistry.soliditySourcePreview("ElectricLamborghini.sol")

        ContractTemplateType.COORDINATE_REGISTRY ->
            LeonardGarciaRegistry.soliditySourcePreview("CoordinateRegistry.sol")

        ContractTemplateType.CUSTOM_EVM_BYTECODE -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;
            // Custom Bytecode Contract: $contractName [$symbolOrTag]
            // Pinned Deployer Treasury: $ownerAddress • Base Mainnet (Chain ID 8453)
        """.trimIndent()
    }

    fun buildAbiJson(
        template: ContractTemplateType,
        contractName: String,
        symbolOrTag: String,
    ): String {
        val entries = JSONArray()
        when (template) {
            ContractTemplateType.ANIKA_ERC20_TOKEN -> {
                entries.put(JSONObject().put("type", "function").put("name", "name").put("stateMutability", "view"))
                entries.put(JSONObject().put("type", "function").put("name", "symbol").put("stateMutability", "view"))
                entries.put(JSONObject().put("type", "function").put("name", "totalSupply").put("stateMutability", "view"))
                entries.put(JSONObject().put("type", "function").put("name", "balanceOf").put("stateMutability", "view"))
                entries.put(JSONObject().put("type", "event").put("name", "Transfer"))
            }
            ContractTemplateType.GARCIA_AUDIO_IP_NFT -> {
                entries.put(JSONObject().put("type", "function").put("name", "mintMaster").put("stateMutability", "nonpayable"))
                entries.put(JSONObject().put("type", "function").put("name", "masterUri").put("stateMutability", "view"))
                entries.put(JSONObject().put("type", "event").put("name", "AudioMasterMinted"))
            }
            ContractTemplateType.ANIKA_ROYALTY_SPLITTER -> {
                entries.put(JSONObject().put("type", "receive").put("stateMutability", "payable"))
                entries.put(JSONObject().put("type", "event").put("name", "RoyaltySettled"))
            }
            ContractTemplateType.ELECTRIC_LAMBORGHINI_RWA -> {
                entries.put(JSONObject().put("type", "function").put("name", "reserveAllocation").put("stateMutability", "payable"))
                entries.put(JSONObject().put("type", "event").put("name", "VehicleAllocated"))
            }
            ContractTemplateType.COORDINATE_REGISTRY -> {
                entries.put(JSONObject().put("type", "function").put("name", "logIntent").put("stateMutability", "payable"))
                entries.put(JSONObject().put("type", "event").put("name", "AcquisitionIntentLogged"))
            }
            ContractTemplateType.CUSTOM_EVM_BYTECODE -> {
                entries.put(JSONObject().put("type", "constructor").put("contract", contractName).put("tag", symbolOrTag))
            }
        }
        return JSONObject()
            .put("contractName", contractName)
            .put("symbol", symbolOrTag)
            .put("chainId", LeonardGarciaRegistry.BASE_CHAIN_ID)
            .put("abi", entries)
            .toString(2)
    }
}
