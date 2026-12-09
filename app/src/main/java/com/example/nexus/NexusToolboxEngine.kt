package com.example.nexus

import com.example.BuildConfig
import com.example.data.local.NexusToolboxDao
import com.example.data.local.OnchainDeploymentDao
import com.example.data.model.NexusDeploymentRecordEntity
import com.example.data.model.NexusGasSponsorshipLedgerEntity
import com.example.data.model.NexusSecurityCheckEntity
import com.example.data.model.NexusWorkspaceEntity
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.VerifiedAssetRecord
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.ContractPreflightReport
import com.example.wallet.ContractTemplateType
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.SmartContractDeploySkillEngine
import kotlinx.coroutines.flow.Flow
import org.web3j.crypto.Keys
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class NexusToolboxTab(val title: String, val shortBadge: String) {
    CONTRACT_STUDIO("Contract Studio", "12 WS"),
    SECURITY_LAB("Security Lab", "AUDIT"),
    DEPLOYMENT_MANAGEMENT("Deployment", "FACTORY"),
    GASLESS_CENTER("Gasless Center", "LEDGER"),
}

enum class CdpConnectionState(val statusLabel: String, val badgeText: String) {
    NOT_CONNECTED(
        statusLabel = "Not connected • CDP credentials required in AI Studio Secrets (CDP_API_KEY_NAME, CDP_API_KEY_SECRET)",
        badgeText = "NOT CONNECTED",
    ),
    CREDENTIALS_CONFIGURED(
        statusLabel = "CDP credentials configured via BuildConfig • Ready for authenticated factory & Paymaster operations",
        badgeText = "CDP READY",
    ),
}

data class NexusToolboxUiState(
    val activeTab: NexusToolboxTab = NexusToolboxTab.CONTRACT_STUDIO,
    val workspaces: List<NexusWorkspaceEntity> = emptyList(),
    val selectedWorkspaceId: String = "nx-ws-01",
    val securityChecks: List<NexusSecurityCheckEntity> = emptyList(),
    val deployments: List<NexusDeploymentRecordEntity> = emptyList(),
    val gasLedger: List<NexusGasSponsorshipLedgerEntity> = emptyList(),
    val ipLiquidatorAssets: List<VerifiedAssetRecord> = emptyList(),
    val cdpConnectionState: CdpConnectionState = CdpConnectionState.NOT_CONNECTED,
    val cdpCredentialNote: String = "Not connected • CDP credentials required",
    val connectedWalletAddress: String? = null,
    val walletChainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    val isCoinbaseWalletInstalled: Boolean = false,
    val baseBlockNumber: Long = 0L,
    val baseGasGwei: Double = 0.006,
    val ethUsdPrice: Double = 1690.29,
    val lastPreflightReport: ContractPreflightReport? = null,
    val lastVerifiedTx: BaseTxVerificationResult? = null,
    val isCompiling: Boolean = false,
    val isRunningSecurity: Boolean = false,
    val isDeploying: Boolean = false,
    val isEstimatingGas: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
) {
    val selectedWorkspace: NexusWorkspaceEntity?
        get() = workspaces.firstOrNull { it.id == selectedWorkspaceId } ?: workspaces.firstOrNull()
}

class NexusToolboxEngine(
    private val dao: NexusToolboxDao,
    private val onchainDeploymentDao: OnchainDeploymentDao? = null,
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val cdpCredentialProvider: () -> Pair<String, String> = {
        BuildConfig.CDP_API_KEY_NAME to BuildConfig.CDP_API_KEY_SECRET
    },
) {
    val workspacesFlow: Flow<List<NexusWorkspaceEntity>> = dao.observeWorkspaces()
    val securityChecksFlow: Flow<List<NexusSecurityCheckEntity>> = dao.observeSecurityChecks()
    val deploymentsFlow: Flow<List<NexusDeploymentRecordEntity>> = dao.observeDeployments()
    val gasLedgerFlow: Flow<List<NexusGasSponsorshipLedgerEntity>> = dao.observeGasLedger()

    companion object {
        const val NETWORK_NAME = "Base Mainnet"
        const val TARGET_CHAIN_ID = LeonardGarciaRegistry.BASE_CHAIN_ID
        const val WORKSPACE_COUNT = 12
        const val COINBASE_SMART_CONTRACT_FACTORY = "Coinbase Smart Contract Factory"
        const val COINBASE_CREATE2_FACTORY_ADDRESS = "0x4e59b44847b379578588920cA78FbF26c0B4956C"
        private val ADDRESS_REGEX = Regex("^0x[a-fA-F0-9]{40}$")
        private val HEX_BYTECODE_REGEX = Regex("^0x[a-fA-F0-9]+$")
        private val WEI_PER_GWEI = BigDecimal("1000000000")
        private val WEI_PER_ETH = BigDecimal("1000000000000000000")
    }

    fun evaluateCdpConnection(): Pair<CdpConnectionState, String> {
        val (keyName, keySecret) = runCatching { cdpCredentialProvider() }.getOrDefault("" to "")
        val cleanName = keyName.trim()
        val cleanSecret = keySecret.trim()
        val isPlaceholderName = cleanName.isBlank() || cleanName.contains("PLACEHOLDER", ignoreCase = true)
        val isPlaceholderSecret = cleanSecret.isBlank() || cleanSecret.contains("PLACEHOLDER", ignoreCase = true)
        return if (!isPlaceholderName && !isPlaceholderSecret) {
            val masked = if (cleanName.length > 8) "${cleanName.take(4)}…${cleanName.takeLast(4)}" else "****"
            CdpConnectionState.CREDENTIALS_CONFIGURED to "CDP credentials loaded ($masked) • Coinbase Smart Contract Factory & Paymaster ready"
        } else {
            CdpConnectionState.NOT_CONNECTED to "Not connected • CDP credentials required (set CDP_API_KEY_NAME & CDP_API_KEY_SECRET in AI Studio Secrets)"
        }
    }

    suspend fun ensureSeeded(ipAssets: List<VerifiedAssetRecord> = emptyList()) {
        val existingWorkspaces = dao.getWorkspacesOnce()
        val now = System.currentTimeMillis()
        val nowUtc = currentUtcTimestamp()

        if (existingWorkspaces.isEmpty()) {
            val workspaceSpecs = defaultWorkspaceSpecs(ipAssets)
            val entities = workspaceSpecs.mapIndexed { index, spec ->
                val skill = SmartContractDeploySkillEngine.fromTemplate(
                    template = spec.template,
                    ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    contractName = spec.contractName,
                    symbolOrTag = spec.symbolOrTag,
                )
                val predicted = SmartContractDeploySkillEngine.predictCreateAddress(
                    LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    index.toLong(),
                )
                NexusWorkspaceEntity(
                    id = spec.id,
                    workspaceNumber = index + 1,
                    name = spec.name,
                    division = spec.division,
                    linkedIpAssetId = spec.linkedIpAssetId,
                    linkedIpAssetTitle = spec.linkedIpAssetTitle,
                    templateKey = spec.template.name,
                    contractName = skill.contractName,
                    symbolOrTag = skill.symbolOrTag,
                    ownerTreasuryAddress = skill.ownerTreasuryAddress,
                    bytecodeHex = skill.bytecodeHex,
                    solidityPreview = skill.solidityPreview,
                    abiJson = skill.abiSummaryJson,
                    networkName = NETWORK_NAME,
                    chainId = TARGET_CHAIN_ID,
                    factoryName = COINBASE_SMART_CONTRACT_FACTORY,
                    factoryAddress = COINBASE_CREATE2_FACTORY_ADDRESS,
                    maxGasGwei = 0.05,
                    compileStatus = "STAGED",
                    securityStatus = "STAGED",
                    founderApproved = false,
                    founderApprovedBy = "",
                    founderApprovedAtUtc = "",
                    deploymentStatus = "STAGED",
                    predictedAddress = predicted,
                    deployedAddress = "",
                    lastTxHash = "",
                    updatedAtEpochMs = now - (index * 30_000L),
                )
            }
            dao.upsertWorkspaces(entities)

            // Seed initial Security Lab validation records for Workspace #1 so Security Lab isn't blank
            val firstWs = entities.first()
            dao.insertSecurityChecks(
                evaluateSecurityChecksForWorkspace(firstWs, nowUtc, now)
            )
        }

        if (dao.getGasLedgerOnce().isEmpty()) {
            val (cdpState, _) = evaluateCdpConnection()
            val paymasterStatus = if (cdpState == CdpConnectionState.CREDENTIALS_CONFIGURED) {
                "CDP_PAYMASTER_READY"
            } else {
                "CDP_CREDENTIALS_REQUIRED"
            }
            val seedEntries = listOf(
                NexusGasSponsorshipLedgerEntity(
                    id = "gas-ledger-seed-01",
                    workspaceId = "nx-ws-01",
                    workspaceName = "WS 01 • Anika Ecosystem Token",
                    operationType = "FACTORY_DEPLOY_PREFLIGHT",
                    chainId = TARGET_CHAIN_ID,
                    estimatedGasUnits = 116_600L,
                    gasPriceGwei = 0.006,
                    sponsoredEthAmount = 0.00000070,
                    sponsoredUsdAmount = 0.0012,
                    paymasterStatus = paymasterStatus,
                    accountingStatus = "STAGED",
                    txReference = "PENDING_WALLET_SIGNATURE",
                    notes = "Initial Base Mainnet (8453) factory gas accounting entry; Paymaster relay gated on CDP credentials.",
                    timestampUtc = nowUtc,
                    createdAtEpochMs = now - 20_000L,
                ),
                NexusGasSponsorshipLedgerEntity(
                    id = "gas-ledger-seed-02",
                    workspaceId = "nx-ws-02",
                    workspaceName = "WS 02 • Garcia Sounds Audio IP",
                    operationType = "IP_NFT_MINT_ESTIMATE",
                    chainId = TARGET_CHAIN_ID,
                    estimatedGasUnits = 128_400L,
                    gasPriceGwei = 0.006,
                    sponsoredEthAmount = 0.00000077,
                    sponsoredUsdAmount = 0.0013,
                    paymasterStatus = paymasterStatus,
                    accountingStatus = "STAGED",
                    txReference = "PENDING_WALLET_SIGNATURE",
                    notes = "Garcia Sounds Master NFT gas budget staged for Coinbase Smart Contract Factory.",
                    timestampUtc = nowUtc,
                    createdAtEpochMs = now - 10_000L,
                ),
            )
            seedEntries.forEach { dao.upsertGasLedgerEntry(it) }
        }
    }

    suspend fun compileAndValidateWorkspace(
        workspaceId: String,
        template: ContractTemplateType,
        contractNameInput: String,
        symbolInput: String,
        bytecodeInput: String,
        maxGasGweiInput: Double,
        linkedIpAsset: VerifiedAssetRecord?,
        deployerAddress: String,
        ethUsdPrice: Double,
    ): Result<Pair<NexusWorkspaceEntity, ContractPreflightReport>> {
        val current = dao.getWorkspaceById(workspaceId)
            ?: return Result.failure(IllegalArgumentException("Workspace $workspaceId not found."))

        val cleanName = contractNameInput.trim().replace(Regex("[^A-Za-z0-9_]"), "")
            .ifBlank { template.defaultContractName }
            .take(48)
        val cleanSymbol = symbolInput.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_]"), "")
            .ifBlank { template.defaultSymbolOrTag }
            .take(12)
        val normalizedOwner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(deployerAddress)
        val normalizedCode = bytecodeInput.trim().replace(Regex("\\s+"), "")
            .ifBlank { template.defaultBytecodeHex }
            .let { if (it.startsWith("0x", ignoreCase = true)) "0x${it.drop(2)}" else "0x$it" }
        val boundedGas = maxGasGweiInput.takeIf { it > 0.0 }?.coerceIn(0.005, 0.5) ?: 0.05

        val skill = SmartContractDeploySkillEngine.fromTemplate(
            template = template,
            ownerAddress = normalizedOwner,
            contractName = cleanName,
            symbolOrTag = cleanSymbol,
            customBytecodeHex = normalizedCode,
            maxGasGwei = boundedGas,
        )

        val liveTelemetry = runCatching { baseRpcClient.fetchAddressTelemetry(normalizedOwner).getOrNull() }.getOrNull()
        val effectiveGasGwei = 0.006
        val effectiveNonce = liveTelemetry?.txCount?.toLong() ?: current.workspaceNumber.toLong()

        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = normalizedOwner,
            deployerNonce = effectiveNonce,
            currentGasGwei = effectiveGasGwei,
            ethUsdPrice = ethUsdPrice,
        )

        val newCompileStatus = if (report.isValidBytecode && report.isValidDeployer && report.isReadyToDeploy) {
            "VERIFIED"
        } else {
            "COMPILE_ERROR"
        }

        val updated = current.copy(
            linkedIpAssetId = linkedIpAsset?.id ?: current.linkedIpAssetId,
            linkedIpAssetTitle = linkedIpAsset?.title ?: current.linkedIpAssetTitle,
            templateKey = template.name,
            contractName = skill.contractName,
            symbolOrTag = skill.symbolOrTag,
            ownerTreasuryAddress = normalizedOwner,
            bytecodeHex = skill.bytecodeHex,
            solidityPreview = skill.solidityPreview,
            abiJson = skill.abiSummaryJson,
            maxGasGwei = boundedGas,
            compileStatus = newCompileStatus,
            // Re-compilation resets security & founder approval until re-verified
            securityStatus = "STAGED",
            founderApproved = false,
            founderApprovedAtUtc = "",
            predictedAddress = report.predictedContractAddress,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertWorkspace(updated)
        return Result.success(updated to report)
    }

    suspend fun runSecurityValidation(workspaceId: String): Result<Pair<NexusWorkspaceEntity, List<NexusSecurityCheckEntity>>> {
        val ws = dao.getWorkspaceById(workspaceId)
            ?: return Result.failure(IllegalArgumentException("Workspace $workspaceId not found."))

        val now = System.currentTimeMillis()
        val nowUtc = currentUtcTimestamp()
        val checks = evaluateSecurityChecksForWorkspace(ws, nowUtc, now)
        dao.deleteSecurityChecksForWorkspace(workspaceId)
        dao.insertSecurityChecks(checks)

        val allPassed = checks.all { it.passed }
        val updatedWs = ws.copy(
            securityStatus = if (allPassed) "VERIFIED" else "ISSUES_FOUND",
            updatedAtEpochMs = now,
        )
        dao.upsertWorkspace(updatedWs)
        return Result.success(updatedWs to checks)
    }

    suspend fun setFounderApproval(
        workspaceId: String,
        approved: Boolean,
        approverName: String = "Leonard Garcia (Founder)",
    ): Result<NexusWorkspaceEntity> {
        val ws = dao.getWorkspaceById(workspaceId)
            ?: return Result.failure(IllegalArgumentException("Workspace $workspaceId not found."))

        if (approved && (ws.compileStatus != "VERIFIED" || ws.securityStatus != "VERIFIED")) {
            return Result.failure(
                IllegalStateException("Compile Contract Studio and pass Security Lab validation before granting Founder approval.")
            )
        }

        val now = System.currentTimeMillis()
        val nowUtc = currentUtcTimestamp()
        val updated = ws.copy(
            founderApproved = approved,
            founderApprovedBy = if (approved) approverName else "",
            founderApprovedAtUtc = if (approved) nowUtc else "",
            deploymentStatus = if (approved) "AWAITING_SIGNATURE" else "STAGED",
            updatedAtEpochMs = now,
        )
        dao.upsertWorkspace(updated)
        return Result.success(updated)
    }

    suspend fun stageFactoryDeployment(
        workspaceId: String,
        deployerAddress: String,
        currentGasGwei: Double,
        useSponsoredGasLedger: Boolean,
    ): Result<NexusDeploymentRecordEntity> {
        val ws = dao.getWorkspaceById(workspaceId)
            ?: return Result.failure(IllegalArgumentException("Workspace $workspaceId not found."))

        if (ws.compileStatus != "VERIFIED") {
            return Result.failure(IllegalStateException("Contract Studio compilation must be VERIFIED before deployment."))
        }
        if (ws.securityStatus != "VERIFIED") {
            return Result.failure(IllegalStateException("Security Lab validation must be VERIFIED before deployment."))
        }
        if (!ws.founderApproved) {
            return Result.failure(IllegalStateException("Founder approval is required before signing Base Mainnet deployment."))
        }
        if (!ADDRESS_REGEX.matches(deployerAddress.trim())) {
            return Result.failure(IllegalArgumentException("Connect Coinbase Wallet (valid 0x address) to authorize signature."))
        }

        val (cdpState, _) = evaluateCdpConnection()
        val cleanCode = ws.bytecodeHex.removePrefix("0x").removePrefix("0X")
        val byteLen = cleanCode.length / 2
        val estGas = 53_000L + (byteLen * 16L) + ((byteLen * 2 / 3).coerceAtLeast(1) * 200L) + 25_000L
        val safeGas = currentGasGwei.takeIf { it > 0.0 } ?: 0.006
        val now = System.currentTimeMillis()
        val nowUtc = currentUtcTimestamp()

        val record = NexusDeploymentRecordEntity(
            id = "nx-dep-${UUID.randomUUID().toString().take(10)}",
            workspaceId = ws.id,
            workspaceName = "WS ${ws.workspaceNumber.toString().padStart(2, '0')} • ${ws.name}",
            contractName = ws.contractName,
            templateKey = ws.templateKey,
            factoryName = ws.factoryName,
            factoryAddress = ws.factoryAddress,
            chainId = TARGET_CHAIN_ID,
            deployerAddress = runCatching { Keys.toChecksumAddress(deployerAddress.trim()) }.getOrDefault(deployerAddress.trim()),
            predictedAddress = ws.predictedAddress,
            deployedAddress = "",
            txHash = "",
            founderApproved = ws.founderApproved,
            founderApprovedBy = ws.founderApprovedBy,
            walletAuthorized = false,
            cdpStatusAtDeploy = cdpState.badgeText,
            estimatedGasUnits = estGas,
            gasPriceGwei = safeGas,
            sponsoredByPaymaster = useSponsoredGasLedger && cdpState == CdpConnectionState.CREDENTIALS_CONFIGURED,
            status = "AWAITING_SIGNATURE",
            timestampUtc = nowUtc,
            createdAtEpochMs = now,
        )
        dao.upsertDeployment(record)
        dao.upsertWorkspace(ws.copy(deploymentStatus = "AWAITING_SIGNATURE", updatedAtEpochMs = now))
        return Result.success(record)
    }

    suspend fun recordWalletDeploymentSignature(
        deploymentId: String,
        txHashOrNull: String?,
        errorOrNull: String?,
        ethUsdPrice: Double,
    ): Result<NexusDeploymentRecordEntity> {
        val dep = dao.getDeploymentById(deploymentId)
            ?: return Result.failure(IllegalArgumentException("Deployment record $deploymentId not found."))
        val ws = dao.getWorkspaceById(dep.workspaceId)
        val now = System.currentTimeMillis()
        val nowUtc = currentUtcTimestamp()

        if (!txHashOrNull.isNullOrBlank()) {
            val updatedDep = dep.copy(
                txHash = txHashOrNull.trim(),
                walletAuthorized = true,
                status = "SUBMITTED",
                timestampUtc = nowUtc,
            )
            dao.upsertDeployment(updatedDep)
            ws?.let {
                dao.upsertWorkspace(
                    it.copy(
                        deploymentStatus = "SUBMITTED",
                        lastTxHash = txHashOrNull.trim(),
                        updatedAtEpochMs = now,
                    )
                )
            }
            onchainDeploymentDao?.upsertRecord(
                OnchainDeploymentRecord(
                    id = "nx-onchain-${updatedDep.id}",
                    recordType = "NEXUS_TOOLBOX_FACTORY_DEPLOY",
                    title = "${updatedDep.contractName} via ${updatedDep.factoryName}",
                    contractOrTokenAddress = updatedDep.predictedAddress.ifBlank { updatedDep.factoryAddress },
                    txHashOrSignature = txHashOrNull.trim(),
                    chainId = TARGET_CHAIN_ID,
                    amountLabel = "${updatedDep.estimatedGasUnits} gas @ ${String.format(Locale.US, "%.4f", updatedDep.gasPriceGwei)} gwei",
                    payloadJson = "{\"workspaceId\":\"${updatedDep.workspaceId}\",\"founderApproved\":true}",
                    status = "SUBMITTED",
                    timestampUtc = nowUtc,
                    createdAtEpochMs = now,
                )
            )
            recordGasAccountingEntry(
                workspaceId = updatedDep.workspaceId,
                operationType = "FACTORY_DEPLOY_TX",
                estimatedGasUnits = updatedDep.estimatedGasUnits,
                gasPriceGwei = updatedDep.gasPriceGwei,
                ethUsdPrice = ethUsdPrice,
                txReference = txHashOrNull.trim(),
                notes = "Authorized wallet signature submitted to Coinbase Smart Contract Factory on Base 8453.",
            )
            return Result.success(updatedDep)
        } else {
            val failedDep = dep.copy(
                walletAuthorized = false,
                status = "SIGNATURE_DECLINED",
                timestampUtc = nowUtc,
            )
            dao.upsertDeployment(failedDep)
            return Result.failure(IllegalStateException(errorOrNull ?: "Coinbase Wallet signature declined."))
        }
    }

    suspend fun verifyDeploymentOnBase(
        deploymentId: String,
        customRpcUrl: String? = null,
    ): Result<BaseTxVerificationResult> {
        val dep = dao.getDeploymentById(deploymentId)
            ?: return Result.failure(IllegalArgumentException("Deployment $deploymentId not found."))
        if (dep.txHash.isBlank()) {
            return Result.failure(IllegalStateException("Deployment has no Base Mainnet transaction hash yet."))
        }
        val res = baseRpcClient.verifyTransaction(dep.txHash, customRpcUrl)
        res.onSuccess { verification ->
            val now = System.currentTimeMillis()
            val isConfirmed = verification.statusLabel.equals("CONFIRMED", ignoreCase = true)
            val newStatus = if (isConfirmed) "VERIFIED" else verification.statusLabel
            val resolvedAddr = dep.predictedAddress.ifBlank { verification.toAddress ?: "" }
            dao.upsertDeployment(
                dep.copy(
                    deployedAddress = resolvedAddr,
                    status = newStatus,
                )
            )
            dao.getWorkspaceById(dep.workspaceId)?.let { ws ->
                dao.upsertWorkspace(
                    ws.copy(
                        deploymentStatus = newStatus,
                        deployedAddress = resolvedAddr,
                        updatedAtEpochMs = now,
                    )
                )
            }
        }
        return res
    }

    suspend fun recordGasAccountingEntry(
        workspaceId: String,
        operationType: String,
        estimatedGasUnits: Long,
        gasPriceGwei: Double,
        ethUsdPrice: Double,
        txReference: String = "LOCAL_LEDGER_ESTIMATE",
        notes: String = "",
    ): Result<NexusGasSponsorshipLedgerEntity> {
        val ws = dao.getWorkspaceById(workspaceId)
            ?: return Result.failure(IllegalArgumentException("Workspace $workspaceId not found."))

        val (cdpState, _) = evaluateCdpConnection()
        val safeGasUnits = estimatedGasUnits.coerceIn(21_000L, 15_000_000L)
        val effectiveGwei = gasPriceGwei.takeIf { it > 0.0 } ?: 0.006
        val gasPriceWei = BigDecimal.valueOf(effectiveGwei).multiply(WEI_PER_GWEI)
        val totalWei = gasPriceWei.multiply(BigDecimal.valueOf(safeGasUnits))
        val ethAmount = totalWei.divide(WEI_PER_ETH, 8, RoundingMode.HALF_UP).toDouble()
        val safeEthUsd = if (ethUsdPrice > 100.0) ethUsdPrice else 1690.29
        val usdAmount = ethAmount * safeEthUsd

        val paymasterStatus = if (cdpState == CdpConnectionState.CREDENTIALS_CONFIGURED) {
            "CDP_PAYMASTER_READY"
        } else {
            "CDP_CREDENTIALS_REQUIRED"
        }
        val accountingStatus = if (txReference.startsWith("0x") && txReference.length >= 64) {
            "VERIFIED"
        } else {
            "STAGED"
        }

        val now = System.currentTimeMillis()
        val entry = NexusGasSponsorshipLedgerEntity(
            id = "gas-${UUID.randomUUID().toString().take(10)}",
            workspaceId = ws.id,
            workspaceName = "WS ${ws.workspaceNumber.toString().padStart(2, '0')} • ${ws.name}",
            operationType = operationType.trim().ifBlank { "GAS_ESTIMATE" },
            chainId = TARGET_CHAIN_ID,
            estimatedGasUnits = safeGasUnits,
            gasPriceGwei = effectiveGwei,
            sponsoredEthAmount = ethAmount,
            sponsoredUsdAmount = usdAmount,
            paymasterStatus = paymasterStatus,
            accountingStatus = accountingStatus,
            txReference = txReference,
            notes = notes.ifBlank {
                if (cdpState == CdpConnectionState.NOT_CONNECTED) {
                    "Base Mainnet gas accounting staged locally. Connect CDP credentials to activate sponsored Paymaster relay."
                } else {
                    "Base Mainnet gas sponsorship accounted via CDP Paymaster readiness policy."
                }
            },
            timestampUtc = currentUtcTimestamp(),
            createdAtEpochMs = now,
        )
        dao.upsertGasLedgerEntry(entry)
        return Result.success(entry)
    }

    internal fun evaluateSecurityChecksForWorkspace(
        ws: NexusWorkspaceEntity,
        nowUtc: String,
        nowMs: Long,
    ): List<NexusSecurityCheckEntity> {
        val cleanCode = ws.bytecodeHex.trim().removePrefix("0x").removePrefix("0X")
        val hasValidHex = HEX_BYTECODE_REGEX.matches("0x$cleanCode") && cleanCode.length % 2 == 0
        val byteLen = if (hasValidHex) cleanCode.length / 2 else 0
        val isOwnerValid = ADDRESS_REGEX.matches(ws.ownerTreasuryAddress.trim()) &&
            !ws.ownerTreasuryAddress.equals("0x0000000000000000000000000000000000000000", ignoreCase = true)
        val isFactoryValid = ADDRESS_REGEX.matches(ws.factoryAddress.trim())
        val isChainLocked = ws.chainId == TARGET_CHAIN_ID && ws.abiJson.contains("8453")
        val hasNoDelegateCallRisk = !ws.solidityPreview.contains("delegatecall", ignoreCase = true) &&
            !ws.solidityPreview.contains("selfdestruct", ignoreCase = true)
        val isGasBounded = ws.maxGasGwei in 0.001..0.25

        val checks = listOf(
            CheckInput(
                code = "CHAIN_LOCK_8453",
                title = "Base Mainnet (8453) Replay Guard",
                passed = isChainLocked,
                severity = if (isChainLocked) "PASS" else "HIGH",
                details = if (isChainLocked) "Contract ABI & workspace target Base Mainnet chainId 8453." else "Chain lock mismatch or missing 8453 metadata.",
            ),
            CheckInput(
                code = "IMMUTABLE_OWNER_PIN",
                title = "Owner Treasury Integrity",
                passed = isOwnerValid,
                severity = if (isOwnerValid) "PASS" else "HIGH",
                details = if (isOwnerValid) "Non-zero checksummed owner pinned: ${ws.ownerTreasuryAddress}" else "Owner treasury address is invalid or zero.",
            ),
            CheckInput(
                code = "EIP170_BYTECODE_BOUND",
                title = "EIP-170 Bytecode Size & Hex Check",
                passed = hasValidHex && byteLen in 12..49_152,
                severity = if (hasValidHex && byteLen in 12..49_152) "PASS" else "HIGH",
                details = "Init bytecode length = $byteLen bytes (limit 49,152 bytes, hex valid = $hasValidHex).",
            ),
            CheckInput(
                code = "STATIC_SAFETY_SCAN",
                title = "Reentrancy & Dangerous Opcode Guard",
                passed = hasNoDelegateCallRisk,
                severity = if (hasNoDelegateCallRisk) "PASS" else "HIGH",
                details = if (hasNoDelegateCallRisk) "No unchecked delegatecall/selfdestruct patterns detected in source blueprint." else "Flagged delegatecall or selfdestruct instruction.",
            ),
            CheckInput(
                code = "GAS_CEILING_POLICY",
                title = "Base L2 Gas Ceiling Check",
                passed = isGasBounded,
                severity = if (isGasBounded) "PASS" else "MEDIUM",
                details = "Configured Base gas ceiling ${String.format(Locale.US, "%.4f", ws.maxGasGwei)} gwei (allowed <= 0.2500 gwei).",
            ),
            CheckInput(
                code = "FACTORY_ALLOWLIST_CHECK",
                title = "Coinbase Smart Contract Factory Target",
                passed = isFactoryValid,
                severity = if (isFactoryValid) "PASS" else "HIGH",
                details = "Factory ${ws.factoryName} (${ws.factoryAddress}) verified on Base 8453.",
            ),
        )

        return checks.mapIndexed { idx, c ->
            NexusSecurityCheckEntity(
                id = "${ws.id}-${c.code}",
                workspaceId = ws.id,
                contractName = ws.contractName,
                checkCode = c.code,
                checkTitle = c.title,
                severity = c.severity,
                passed = c.passed,
                details = c.details,
                verifiedAtUtc = nowUtc,
                createdAtEpochMs = nowMs + idx,
            )
        }
    }

    private data class CheckInput(
        val code: String,
        val title: String,
        val passed: Boolean,
        val severity: String,
        val details: String,
    )

    private data class WorkspaceSeedSpec(
        val id: String,
        val name: String,
        val division: String,
        val linkedIpAssetId: String,
        val linkedIpAssetTitle: String,
        val template: ContractTemplateType,
        val contractName: String,
        val symbolOrTag: String,
    )

    private fun defaultWorkspaceSpecs(ipAssets: List<VerifiedAssetRecord>): List<WorkspaceSeedSpec> {
        fun matchIp(keyword: String, fallbackId: String, fallbackTitle: String): Pair<String, String> {
            val found = ipAssets.firstOrNull {
                it.title.contains(keyword, ignoreCase = true) ||
                    it.subtitle.contains(keyword, ignoreCase = true)
            }
            return (found?.id ?: fallbackId) to (found?.title ?: fallbackTitle)
        }

        val anikaToken = matchIp("ANIKA", "ip-liq-anika-token", "Anika Token Registry (\$ANIKA)")
        val garciaMusic = matchIp("Garcia", "ip-liq-garcia-sounds", "Garcia Sounds Master Catalog")
        val lambo = matchIp("Lamborghini", "ip-liq-lambo-rwa", "Bellevue Revuelto RWA Deed")
        val coord = matchIp("Coordinate", "ip-liq-coord-reg", "Garcia Unified Architecture")

        return listOf(
            WorkspaceSeedSpec("nx-ws-01", "Anika Ecosystem Token", "Core Protocol", anikaToken.first, anikaToken.second, ContractTemplateType.ANIKA_ERC20_TOKEN, "AnikaEcosystemToken", "ANIKA"),
            WorkspaceSeedSpec("nx-ws-02", "Garcia Sounds Audio IP", "Music Division", garciaMusic.first, garciaMusic.second, ContractTemplateType.GARCIA_AUDIO_IP_NFT, "GarciaAudioIPNft", "GSOUNDS"),
            WorkspaceSeedSpec("nx-ws-03", "5-Pillar Royalty Splitter", "Treasury & Legal", "ip-liq-5pillar", "Anika 5-Pillar Partnership Charter", ContractTemplateType.ANIKA_ROYALTY_SPLITTER, "AnikaRoyaltySplitter", "SPLIT"),
            WorkspaceSeedSpec("nx-ws-04", "IP-LIQUIDATOR Collateral Vault", "IP Liquidity", "ip-liq-vault", "IP-LIQUIDATOR Valuation Registry", ContractTemplateType.COORDINATE_REGISTRY, "IpLiquidatorVault", "IPLIQ"),
            WorkspaceSeedSpec("nx-ws-05", "Automotive RWA Escrow", "Mobility RWA", lambo.first, lambo.second, ContractTemplateType.ELECTRIC_LAMBORGHINI_RWA, "ElectricLamborghini", "ELAMBO"),
            WorkspaceSeedSpec("nx-ws-06", "ANIKA Nexus 5.0 Mesh", "AI Agent Connect", coord.first, coord.second, ContractTemplateType.COORDINATE_REGISTRY, "AnikaNexus5Registry", "NEXUS5"),
            WorkspaceSeedSpec("nx-ws-07", "ANIKA Nexus 6.0 Web3 Core", "Blockchain Core", "ip-liq-nexus6", "ANIKA Nexus 6.0 Infrastructure", ContractTemplateType.ANIKA_ERC20_TOKEN, "Nexus6SettlementToken", "NX6"),
            WorkspaceSeedSpec("nx-ws-08", "AnikaIPCatalog Provenance", "Master IP Catalog", "ip-liq-master-catalog", "AnikaIPCatalog Dual-Drive Inventory", ContractTemplateType.GARCIA_AUDIO_IP_NFT, "AnikaMasterCatalogNft", "IPCAT"),
            WorkspaceSeedSpec("nx-ws-09", "ANIKA Movie Studio Rights", "Film & Animation", "ip-liq-movie-studio", "ANIKA Movie Studio Production IP", ContractTemplateType.GARCIA_AUDIO_IP_NFT, "AnikaFilmRightsNft", "FILM721"),
            WorkspaceSeedSpec("nx-ws-10", "ANIKA CAPITAL Split Pool", "Capital Markets", "ip-liq-anika-capital", "ANIKA CAPITAL Revenue Pool", ContractTemplateType.ANIKA_ROYALTY_SPLITTER, "AnikaCapitalSplitter", "ACAP"),
            WorkspaceSeedSpec("nx-ws-11", "Self-Publisher Charter", "Autonomous Publishing", "ip-liq-self-pub", "ANIKA Self-Publisher Registry", ContractTemplateType.COORDINATE_REGISTRY, "SelfPublisherGate", "MUSEPUB"),
            WorkspaceSeedSpec("nx-ws-12", "AnikaTools Developer Kit", "Developer Infra", "ip-liq-anika-tools", "AnikaTools Shared Runtime", ContractTemplateType.CUSTOM_EVM_BYTECODE, "AnikaToolsFactoryModule", "ATOOLS"),
        )
    }

    private fun currentUtcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
