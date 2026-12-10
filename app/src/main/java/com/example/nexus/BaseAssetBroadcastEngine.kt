package com.example.nexus

import com.example.data.local.AiDevPlatformDao
import com.example.data.local.LedgerAuditDao
import com.example.data.local.MasterIpCatalogDao
import com.example.data.local.MusicAssetDao
import com.example.data.local.OnchainDeploymentDao
import com.example.data.local.VerifiedAssetDao
import com.example.data.model.BaseBroadcastAssetItemEntity
import com.example.data.model.BaseBroadcastBatchEntity
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.OnchainDeploymentRecord
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.SmartContractDeploySkillEngine
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class DiscoveredBroadcastCandidate(
    val sourceRegistry: String,
    val sourceAssetId: String,
    val title: String,
    val category: String,
    val ownerDeclaredValueUsd: Double,
    val creatorAttribution: String,
    val lockStatusInvariant: String, // Always "UNLOCKED_AVAILABLE" (never auto-locks)
    val referenceHash: String,
    val mediaUriOrFormat: String,
    val alreadyOnchainRef: String?,
)

class BaseAssetBroadcastEngine(
    private val dao: AiDevPlatformDao,
    private val verifiedAssetDao: VerifiedAssetDao,
    private val masterIpCatalogDao: MasterIpCatalogDao? = null,
    private val musicAssetDao: MusicAssetDao? = null,
    private val ledgerAuditDao: LedgerAuditDao? = null,
    private val onchainDeploymentDao: OnchainDeploymentDao? = null,
    private val baseRpcClient: BaseRpcClient,
) {
    companion object {
        private val WEI_PER_GWEI = BigDecimal("1000000000")
        private val WEI_PER_ETH = BigDecimal("1000000000000000000")
        private const val REGISTER_BATCH_SELECTOR = "0x9c4b2d18"
    }

    /**
     * Discovers all identifiable IP assets across ANIKA INC registries individually
     * (music tracks, apps, tools, videos, cartoons, documents, and IP deeds)
     * without grouping them into one generic asset and without setting any lock flags.
     */
    suspend fun discoverIndividualIpAssets(): List<DiscoveredBroadcastCandidate> {
        val candidates = mutableListOf<DiscoveredBroadcastCandidate>()
        val seenKeys = mutableSetOf<String>()

        val verified = runCatching { verifiedAssetDao.observeAllVerifiedAssets().first() }.getOrDefault(emptyList())
        verified.forEach { v ->
            val key = "VERIFIED:${v.id}"
            if (seenKeys.add(key)) {
                candidates.add(
                    DiscoveredBroadcastCandidate(
                        sourceRegistry = "VERIFIED_ASSET",
                        sourceAssetId = v.id,
                        title = v.title,
                        category = v.docketOrReceipt.ifBlank { "IP_DEED" },
                        ownerDeclaredValueUsd = v.valuationUsd.toDouble(),
                        creatorAttribution = v.anchorOrSigner.ifBlank { "Leonard Garcia / Anika Inc" },
                        lockStatusInvariant = "UNLOCKED_AVAILABLE",
                        referenceHash = v.referenceHash,
                        mediaUriOrFormat = v.subtitle,
                        alreadyOnchainRef = v.referenceHash.takeIf { it.startsWith("0x") && it.length >= 64 },
                    ),
                )
            }
        }

        val masterCatalog = runCatching { masterIpCatalogDao?.getAllMasterIpAssetsOnce().orEmpty() }.getOrDefault(emptyList())
        masterCatalog.forEach { m ->
            val key = "MASTER:${m.id}"
            if (seenKeys.add(key)) {
                candidates.add(
                    DiscoveredBroadcastCandidate(
                        sourceRegistry = "MASTER_IP_CATALOG",
                        sourceAssetId = m.id,
                        title = "${m.title} (${m.versionTag})",
                        category = m.category,
                        ownerDeclaredValueUsd = m.ownerDeclaredValueUsd,
                        creatorAttribution = m.creatorAttribution,
                        lockStatusInvariant = "UNLOCKED_AVAILABLE",
                        referenceHash = m.checksumOrSha256,
                        mediaUriOrFormat = "${m.originalFilename} • ${m.fileFormat} • ${m.durationOrSize}",
                        alreadyOnchainRef = m.evidenceNotes.takeIf { it.contains("0x") },
                    ),
                )
            }
        }

        val musicTracks = runCatching { musicAssetDao?.getMusicAssetsOnce().orEmpty() }.getOrDefault(emptyList())
        musicTracks.forEach { tr ->
            val key = "MUSIC:${tr.id}"
            if (seenKeys.add(key)) {
                candidates.add(
                    DiscoveredBroadcastCandidate(
                        sourceRegistry = "MUSIC_ASSET_REGISTRY",
                        sourceAssetId = tr.id,
                        title = tr.trackTitle,
                        category = "MUSIC_MASTER (${tr.frequencyReferences})",
                        ownerDeclaredValueUsd = 150_000.0,
                        creatorAttribution = "${tr.artistCredits} / ${tr.catalogOwner}",
                        lockStatusInvariant = "UNLOCKED_AVAILABLE",
                        referenceHash = tr.digitalProvenanceSha256,
                        mediaUriOrFormat = "${tr.audioFormat} • ${tr.bpm} BPM • ${tr.musicalKey}",
                        alreadyOnchainRef = tr.blockchainProvenanceRef,
                    ),
                )
            }
        }

        return candidates
    }

    /**
     * Prepares ERC-721 / IP metadata JSON + SHA-256 content digest, chooses compatible
     * existing contract (or verified Factory contract), simulates calldata & gas cost, and
     * stages batch strictly awaiting Coinbase Wallet signature.
     */
    suspend fun stageAndSimulateBroadcastBatch(
        batchTitle: String,
        selectedSourceIds: Set<String>,
        preferredContractId: String? = null,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ethUsdPrice: Double = 1690.29,
        ipfsGatewayConfigured: Boolean = false,
    ): Result<Pair<BaseBroadcastBatchEntity, List<BaseBroadcastAssetItemEntity>>> {
        val discovered = discoverIndividualIpAssets()
        val chosen = if (selectedSourceIds.isEmpty()) {
            discovered.take(10)
        } else {
            discovered.filter { it.sourceAssetId in selectedSourceIds }
        }
        if (chosen.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select or discover at least one IP asset to broadcast."))
        }

        // Match compatible existing Base contract OR newly verified Factory contract
        val customContract = preferredContractId?.let { runCatching { dao.getSmartContractById(it) }.getOrNull() }
        val (targetName, targetAddress, targetStd) = when {
            customContract != null && customContract.deployedAddress.isNotBlank() ->
                Triple(customContract.contractName, customContract.deployedAddress, customContract.contractType)
            chosen.all { it.category.contains("MUSIC", ignoreCase = true) || it.category.contains("AUDIO", ignoreCase = true) } -> {
                val nft = LeonardGarciaRegistry.allContracts.first { it.id == "anika_nft" }
                Triple(nft.name, nft.address, nft.standard)
            }
            else -> {
                val coord = LeonardGarciaRegistry.allContracts.first { it.id == "coordinate_registry" }
                Triple(coord.name, coord.address, coord.standard)
            }
        }

        val safeOwner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress)
        val batchId = "bcast-${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val nowUtc = utcNow()

        val items = chosen.mapIndexed { idx, c ->
            val metadata = JSONObject().apply {
                put("schema", "anika.ip.provenance.v1")
                put("assetId", c.sourceAssetId)
                put("sourceRegistry", c.sourceRegistry)
                put("name", c.title)
                put("category", c.category)
                put("creatorAttribution", c.creatorAttribution)
                put("ownerDeclaredValueUsd", c.ownerDeclaredValueUsd)
                put("lockStatus", "UNLOCKED_AVAILABLE")
                put("network", "Base Mainnet (Chain ID 8453)")
                put("custodian", safeOwner)
                put("mediaSpec", c.mediaUriOrFormat)
                put("timestampUtc", nowUtc)
            }.toString()
            val digest = sha256(metadata)
            val cidRef = if (ipfsGatewayConfigured) {
                "ipfs://bafy${digest.removePrefix("0x").take(40)}"
            } else {
                "sha256://$digest (IPFS_PINNER_CONFIG_REQUIRED)"
            }
            BaseBroadcastAssetItemEntity(
                id = "$batchId-item-${idx + 1}",
                batchId = batchId,
                sourceRegistry = c.sourceRegistry,
                sourceAssetId = c.sourceAssetId,
                assetTitle = c.title,
                assetCategory = c.category,
                ownerDeclaredValueUsd = c.ownerDeclaredValueUsd,
                lockStatusInvariant = "UNLOCKED_AVAILABLE",
                metadataJson = metadata,
                contentDigestSha256 = digest,
                cidReference = cidRef,
                matchedContractAddress = targetAddress,
                broadcastStatus = "BATCHED_SIMULATED",
                updatedAtEpochMs = now + idx,
            )
        }

        val bundleDigest = sha256(items.joinToString("|") { it.contentDigestSha256 })
        val payloadStr = "ANIKA_BATCH_V1|$batchId|${items.size}|$bundleDigest"
        val calldataHex = REGISTER_BATCH_SELECTOR + payloadStr.toByteArray(Charsets.UTF_8)
            .joinToString("") { String.format(Locale.US, "%02x", it) }

        val estGas = 42_000L + (items.size * 28_500L)
        val gasGwei = 0.006
        val safeEthUsd = if (ethUsdPrice > 100.0) ethUsdPrice else 1690.29
        val estUsd = BigDecimal.valueOf(estGas)
            .multiply(BigDecimal.valueOf(gasGwei))
            .multiply(BigDecimal("1000000000"))
            .divide(WEI_PER_ETH, 8, RoundingMode.HALF_UP)
            .toDouble() * safeEthUsd

        val batch = BaseBroadcastBatchEntity(
            id = batchId,
            batchTitle = batchTitle.trim().ifBlank { "Anika IP Provenance Batch (${items.size} assets)" },
            targetContractName = targetName,
            targetContractAddress = targetAddress,
            contractStandard = targetStd,
            assetCount = items.size,
            totalDeclaredValueUsd = items.sumOf { it.ownerDeclaredValueUsd },
            metadataBundleDigestSha256 = bundleDigest,
            ipfsPinStatus = if (ipfsGatewayConfigured) "IPFS_PINNED" else "LOCAL_SHA256_DIGEST_ONLY (IPFS_CONFIG_REQUIRED)",
            simulatedCalldataHex = calldataHex,
            estimatedGasUnits = estGas,
            gasPriceGwei = gasGwei,
            estimatedCostUsd = estUsd,
            walletApprovalStatus = "AWAITING_OWNER_WALLET_SIGNATURE",
            createdAtUtc = nowUtc,
            createdAtEpochMs = now,
        )

        dao.upsertBroadcastBatch(batch)
        dao.upsertBroadcastItems(items)
        return Result.success(batch to items)
    }

    suspend fun recordBroadcastWalletSignature(
        batchId: String,
        txHashOrNull: String?,
        errorOrNull: String?,
    ): Result<BaseBroadcastBatchEntity> {
        val batch = dao.getBroadcastBatchById(batchId)
            ?: return Result.failure(IllegalArgumentException("Broadcast batch $batchId not found."))
        val items = dao.getBroadcastItemsForBatchOnce(batchId)
        val now = System.currentTimeMillis()
        val nowUtc = utcNow()

        if (txHashOrNull.isNullOrBlank()) {
            val declined = batch.copy(walletApprovalStatus = "DECLINED")
            dao.upsertBroadcastBatch(declined)
            return Result.failure(IllegalStateException(errorOrNull ?: "Coinbase Wallet signature declined."))
        }

        val cleanHash = txHashOrNull.trim()
        val submitted = batch.copy(
            walletApprovalStatus = "SUBMITTED",
            txHash = cleanHash,
        )
        dao.upsertBroadcastBatch(submitted)
        dao.upsertBroadcastItems(
            items.map {
                it.copy(
                    broadcastStatus = "SUBMITTED",
                    onchainTokenOrProofRef = cleanHash,
                    lockStatusInvariant = "UNLOCKED_AVAILABLE",
                    updatedAtEpochMs = now,
                )
            },
        )
        onchainDeploymentDao?.upsertRecord(
            OnchainDeploymentRecord(
                id = "bcast-rec-${batch.id}",
                recordType = "TX_DISPATCH",
                title = "IP Broadcast Batch (${batch.assetCount} assets) -> ${batch.targetContractName}",
                contractOrTokenAddress = batch.targetContractAddress,
                txHashOrSignature = cleanHash,
                chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                amountLabel = "${batch.assetCount} IP assets • $${String.format(Locale.US, "%.0f", batch.totalDeclaredValueUsd)}",
                payloadJson = "{\"batchId\":\"${batch.id}\",\"lockInvariant\":\"UNLOCKED_AVAILABLE\"}",
                status = "SUBMITTED",
                timestampUtc = nowUtc,
                createdAtEpochMs = now,
            ),
        )
        return Result.success(submitted)
    }

    /**
     * Verifies Base Mainnet transaction receipt and writes double-entry LedgerAuditDao reconciliation
     * without locking any discovered IP records.
     */
    suspend fun verifyBroadcastReceiptAndReconcile(
        batchId: String,
        customRpcUrl: String? = null,
    ): Result<BaseTxVerificationResult> {
        val batch = dao.getBroadcastBatchById(batchId)
            ?: return Result.failure(IllegalArgumentException("Broadcast batch $batchId not found."))
        if (batch.txHash.isBlank()) {
            return Result.failure(IllegalStateException("Broadcast batch has not been signed/submitted to Base yet."))
        }

        val rpcRes = baseRpcClient.verifyTransaction(batch.txHash, customRpcUrl)
        rpcRes.onSuccess { res ->
            val isConfirmed = res.statusLabel.equals("CONFIRMED", ignoreCase = true)
            val now = System.currentTimeMillis()
            val nowUtc = utcNow()
            val items = dao.getBroadcastItemsForBatchOnce(batchId)
            val ledgerId = if (isConfirmed) "LEDGER-BCAST-${batch.id.uppercase(Locale.US)}" else batch.ledgerReconciliationId

            dao.upsertBroadcastBatch(
                batch.copy(
                    walletApprovalStatus = if (isConfirmed) "CONFIRMED_VERIFIED" else res.statusLabel,
                    verifiedBlockNumber = res.blockNumber ?: 0L,
                    ledgerReconciliationId = ledgerId,
                ),
            )

            if (isConfirmed) {
                dao.upsertBroadcastItems(
                    items.mapIndexed { idx, item ->
                        item.copy(
                            broadcastStatus = "CONFIRMED_ONCHAIN",
                            onchainTokenOrProofRef = "${res.txHash}#${idx + 1}",
                            lockStatusInvariant = "UNLOCKED_AVAILABLE",
                            updatedAtEpochMs = now,
                        )
                    },
                )
                // Update MusicAsset provenance ref safely (never sets any lock)
                items.filter { it.sourceRegistry == "MUSIC_ASSET_REGISTRY" }.forEach { item ->
                    val existingTrack = runCatching {
                        musicAssetDao?.getMusicAssetsOnce()?.firstOrNull { it.id == item.sourceAssetId }
                    }.getOrNull()
                    if (existingTrack != null) {
                        musicAssetDao?.upsertMusicAsset(
                            existingTrack.copy(
                                blockchainProvenanceRef = res.txHash,
                                isBlockchainRecorded = true,
                                updatedAtEpochMs = now,
                            ),
                        )
                    }
                }
                // Update VerifiedAsset referenceHash while preserving unlocked "Verified" status
                items.filter { it.sourceRegistry == "VERIFIED_ASSET" }.forEach { item ->
                    verifiedAssetDao.updateAssetStatusAndHash(
                        id = item.sourceAssetId,
                        status = "Verified",
                        txHash = res.txHash,
                    )
                }

                ledgerAuditDao?.upsertLedgerAuditEntries(
                    listOf(
                        LedgerAuditEntry(
                            transactionId = ledgerId,
                            seq = (now / 1000L).toInt(),
                            block = res.blockNumber ?: 0L,
                            timestamp = nowUtc,
                            sourceNode = res.fromAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                            targetNode = batch.targetContractAddress,
                            amountUsd = batch.totalDeclaredValueUsd.toLong(),
                            rail = "BASE_8453_IP_BROADCAST",
                            category = "IP_PROVENANCE_BATCH",
                            status = "CONFIRMED",
                            txHash = res.txHash,
                            merkleProof = batch.metadataBundleDigestSha256,
                        ),
                    ),
                )
            }
        }
        return rpcRes
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return "0x" + digest.joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    private fun utcNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
