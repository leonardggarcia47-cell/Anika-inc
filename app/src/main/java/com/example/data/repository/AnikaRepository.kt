package com.example.data.repository

import com.example.data.local.AgentTradeProposalDao
import com.example.data.local.CreatorLinkDao
import com.example.data.local.DataRevenueDisclosureDao
import com.example.data.local.EthPriceAlertDao
import com.example.data.local.LedgerAuditDao
import com.example.data.local.OnchainDeploymentDao
import com.example.data.local.OwnershipAttestationDao
import com.example.data.local.RecipeDeedDao
import com.example.data.local.RpcNodePingDao
import com.example.data.local.VerifiedAssetDao
import com.example.data.model.AgentTradeProposal
import com.example.data.model.AnikaSeedData
import com.example.data.model.CreatorLink
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.OwnershipAttestation
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.RpcNodePingStatus
import com.example.data.model.VerifiedAssetRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.io.InputStream

class AnikaRepository(
    private val dao: CreatorLinkDao,
    private val ledgerDao: LedgerAuditDao,
    private val verifiedAssetDao: VerifiedAssetDao,
    private val recipeDeedDao: RecipeDeedDao,
    private val ownershipAttestationDao: OwnershipAttestationDao,
    private val ethPriceAlertDao: EthPriceAlertDao,
    private val agentTradeProposalDao: AgentTradeProposalDao,
    private val rpcNodePingDao: RpcNodePingDao? = null,
    private val dataRevenueDisclosureDao: DataRevenueDisclosureDao? = null,
    private val onchainDeploymentDao: OnchainDeploymentDao? = null,
) {

    val linksFlow: Flow<List<CreatorLink>> = dao.observeAllLinks()
    val ledgerEntriesFlow: Flow<List<LedgerAuditEntry>> = ledgerDao.observeLedgerAuditEntries()
    val verifiedAssetsFlow: Flow<List<VerifiedAssetRecord>> = verifiedAssetDao.observeAllVerifiedAssets()
    val recipeDeedsFlow: Flow<List<RecipeDeedEntry>> = recipeDeedDao.observeAllRecipeDeeds()
    val ownershipAttestationsFlow: Flow<List<OwnershipAttestation>> = ownershipAttestationDao.observeAllAttestations()
    val ethPriceAlertsFlow: Flow<List<EthPriceAlert>> = ethPriceAlertDao.observeAllAlerts()
    val agentTradeProposalsFlow: Flow<List<AgentTradeProposal>> = agentTradeProposalDao.observeAllProposals()
    val rpcPingStatusesFlow: Flow<List<RpcNodePingStatus>> =
        rpcNodePingDao?.observeAllPingStatuses() ?: flowOf(emptyList())
    val dataRevenueDisclosuresFlow: Flow<List<DataRevenueDisclosure>> =
        dataRevenueDisclosureDao?.observeAllDisclosures() ?: flowOf(emptyList())
    val onchainDeploymentsFlow: Flow<List<OnchainDeploymentRecord>> =
        onchainDeploymentDao?.observeAllDeployments() ?: flowOf(emptyList())

    suspend fun ensureSeeded() {
        if (dao.countLinks() == 0) {
            dao.insertAll(AnikaSeedData.defaultLinks())
        } else {
            val existing = dao.getAllLinksOnce()
            val upgraded = existing.mapNotNull { link ->
                if (link.isDefault && link.url == "https://basescan.org/") {
                    when {
                        link.title.contains("\$ANIKA") ->
                            link.copy(url = "https://basescan.org/address/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}")
                        link.title.contains("IPCollateralVault") ->
                            link.copy(url = "https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}")
                        else -> null
                    }
                } else {
                    null
                }
            }
            if (upgraded.isNotEmpty()) {
                dao.updateLinks(upgraded)
            }

            // Ensure newly added GUA-IP and SR-0012347 Hub quick-access cards are appended on existing v1/v2 installs
            val missingDocketLinks = AnikaSeedData.defaultLinks().filter { seed ->
                (seed.title.contains("GUA-IP-PATE-2026-3214") || seed.title.contains("SR-0012347")) &&
                    existing.none { it.title == seed.title || it.url == seed.url }
            }
            if (missingDocketLinks.isNotEmpty()) {
                val baseOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
                dao.insertAll(
                    missingDocketLinks.mapIndexed { idx, item ->
                        item.copy(sortOrder = baseOrder + idx)
                    }
                )
            }
        }
        if (ledgerDao.countLedgerEntries() == 0) {
            ledgerDao.upsertLedgerAuditEntries(AnikaSeedData.initialLedgerAuditEntries)
        }
        if (verifiedAssetDao.countVerifiedAssets() == 0) {
            verifiedAssetDao.upsertVerifiedAssets(AnikaSeedData.initialVerifiedAssetRecords)
        }
        if (recipeDeedDao.countRecipeDeeds() == 0) {
            recipeDeedDao.upsertRecipeDeeds(AnikaSeedData.initialRecipeDeedRegistry)
        }
    }

    suspend fun saveLink(link: CreatorLink) {
        if (link.id == 0L) {
            val nextOrder = dao.getMaxSortOrder() + 1
            dao.insertLink(link.copy(sortOrder = nextOrder))
        } else {
            dao.updateLink(link)
        }
    }

    suspend fun setVisibility(id: Long, isVisible: Boolean) {
        dao.setVisibility(id, isVisible)
    }

    suspend fun moveLink(id: Long, moveUp: Boolean) {
        val current = dao.getAllLinksOnce().sortedBy { it.sortOrder }
        val index = current.indexOfFirst { it.id == id }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in current.indices) return

        val reordered = current.toMutableList()
        val item = reordered.removeAt(index)
        reordered.add(targetIndex, item)
        val normalized = reordered.mapIndexed { idx, link -> link.copy(sortOrder = idx) }
        dao.updateLinks(normalized)
    }

    suspend fun deleteLink(id: Long) {
        dao.deleteById(id)
    }

    suspend fun resetToDefaults() {
        dao.deleteAll()
        dao.insertAll(AnikaSeedData.defaultLinks())
        verifiedAssetDao.upsertVerifiedAssets(AnikaSeedData.initialVerifiedAssetRecords)
    }

    suspend fun upsertLedgerAuditEntries(entries: List<LedgerAuditEntry>) {
        if (entries.isNotEmpty()) {
            ledgerDao.upsertLedgerAuditEntries(entries)
        }
    }

    suspend fun setVerifiedAssetVisibility(id: String, isVisible: Boolean) {
        verifiedAssetDao.setVisibility(id, isVisible)
    }

    suspend fun saveVerifiedAsset(record: VerifiedAssetRecord) {
        verifiedAssetDao.upsertVerifiedAsset(record)
    }

    suspend fun saveOwnershipAttestation(attestation: OwnershipAttestation) {
        ownershipAttestationDao.upsertAttestation(attestation)
    }

    suspend fun deleteOwnershipAttestation(id: String) {
        ownershipAttestationDao.deleteById(id)
    }

    suspend fun getEthPriceAlertsOnce(): List<EthPriceAlert> =
        ethPriceAlertDao.getAllAlertsOnce()

    suspend fun saveEthPriceAlert(alert: EthPriceAlert) {
        ethPriceAlertDao.upsertAlert(alert)
    }

    suspend fun saveEthPriceAlerts(alerts: List<EthPriceAlert>) {
        if (alerts.isNotEmpty()) {
            ethPriceAlertDao.upsertAlerts(alerts)
        }
    }

    suspend fun setEthPriceAlertEnabled(id: String, isEnabled: Boolean) {
        ethPriceAlertDao.setEnabled(id, isEnabled)
    }

    suspend fun deleteEthPriceAlert(id: String) {
        ethPriceAlertDao.deleteById(id)
    }

    suspend fun getAgentTradeProposalsOnce(): List<AgentTradeProposal> =
        agentTradeProposalDao.getAllProposalsOnce()

    suspend fun saveAgentTradeProposal(proposal: AgentTradeProposal) {
        agentTradeProposalDao.upsertProposal(proposal)
    }

    suspend fun updateAgentTradeProposalStatus(id: String, status: String, policyVerdict: String) {
        agentTradeProposalDao.updateStatus(id, status, policyVerdict)
    }

    suspend fun deleteAgentTradeProposal(id: String) {
        agentTradeProposalDao.deleteById(id)
    }

    suspend fun getRpcPingStatusesOnce(): List<RpcNodePingStatus> =
        rpcNodePingDao?.getAllPingStatusesOnce().orEmpty()

    suspend fun upsertRpcPingStatuses(statuses: List<RpcNodePingStatus>) {
        if (statuses.isNotEmpty()) {
            rpcNodePingDao?.upsertPingStatuses(statuses)
        }
    }

    suspend fun getDataRevenueDisclosuresOnce(): List<DataRevenueDisclosure> =
        dataRevenueDisclosureDao?.getAllDisclosuresOnce().orEmpty()

    suspend fun saveDataRevenueDisclosure(disclosure: DataRevenueDisclosure) {
        dataRevenueDisclosureDao?.upsertDisclosure(disclosure)
    }

    suspend fun saveDataRevenueDisclosures(disclosures: List<DataRevenueDisclosure>) {
        if (disclosures.isNotEmpty()) {
            dataRevenueDisclosureDao?.upsertDisclosures(disclosures)
        }
    }

    suspend fun deleteDataRevenueDisclosure(id: String) {
        dataRevenueDisclosureDao?.deleteById(id)
    }

    suspend fun saveOnchainDeploymentRecord(record: OnchainDeploymentRecord) {
        onchainDeploymentDao?.upsertRecord(record)
    }

    suspend fun deleteOnchainDeploymentRecord(id: String) {
        onchainDeploymentDao?.deleteById(id)
    }

    suspend fun verifyAndBindCollateralOnChain(
        txHash: String,
        assetId: String,
        baseRpcClient: com.example.wallet.BaseRpcClient = com.example.wallet.HttpBaseRpcClient(),
    ): Result<com.example.wallet.BaseTxVerificationResult> {
        val verification = baseRpcClient.verifyTransaction(txHash)
        return verification.fold(
            onSuccess = { res ->
                if (res.isIndexed || res.statusLabel == "CONFIRMED") {
                    verifiedAssetDao.updateAssetStatusAndHash(assetId, "Verified", res.txHash)
                }
                Result.success(res)
            },
            onFailure = { err ->
                Result.failure(err)
            }
        )
    }

    private val web3jMonitorRepo by lazy {
        Web3jCollateralMonitorRepository(verifiedAssetDao)
    }

    suspend fun monitorAndVerifyCollateralLock(txHash: String, assetId: String): Result<Boolean> {
        return web3jMonitorRepo.monitorAndVerifyCollateralLock(txHash, assetId)
    }

    fun parseAndImportLedgerCsv(inputStream: InputStream): List<LedgerAuditEntry> {
        val lines = inputStream.bufferedReader().readLines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()

        return lines.drop(1).mapNotNull { line ->
            val cols = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)".toRegex())
                .map { it.trim().removeSurrounding("\"") }
            if (cols.size < 12) return@mapNotNull null

            val seq = cols[0].toIntOrNull() ?: return@mapNotNull null
            val txId = cols[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val cleanedAmount = cols[6]
                .replace("$", "")
                .replace(",", "")
                .substringBefore(".")
                .trim()
                .toLongOrNull() ?: 0L

            LedgerAuditEntry(
                transactionId = txId,
                seq = seq,
                block = cols[2].toLongOrNull() ?: 0L,
                timestamp = cols[3],
                sourceNode = cols[4],
                targetNode = cols[5],
                amountUsd = cleanedAmount,
                rail = cols[7],
                category = cols[8],
                status = cols[9],
                txHash = cols[10],
                merkleProof = cols[11],
            )
        }
    }
}
