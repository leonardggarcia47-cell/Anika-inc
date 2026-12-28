package com.example.platform

import android.content.Context
import androidx.work.WorkManager
import com.example.R
import com.example.casino.CasinoChipStore
import com.example.casino.PersistedCasinoProfile
import com.example.data.model.AnikaSeedData
import com.example.export.ExportFormat
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.RoyaltySplitLogEntry
import com.example.tokenization.ClankerRightsAction
import com.example.tokenization.TokenStatusRpcClient
import com.example.tokenization.TokenizationChain
import com.example.tokenization.TokenizationGovernanceEngine
import com.example.tokenization.TokenizationStore
import com.example.wallet.BaseRpcClient
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.WalletVerificationClient
import com.example.web3.AutomationConfig
import com.example.web3.IpCollateralWalletStore
import com.example.web3.MultiRpcFailoverEngine
import com.example.web3.Web3AutomationScheduler
import com.example.web3.Web3IpCollateralProtocol
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PlatformDiagnosticsEngine {

    const val ANDROID_FIREBASE_PROJECT_ID = "gen-lang-client-0783264732"
    const val ROOT_APPLET_FIREBASE_PROJECT_ID = "project-f9da57cd-bc34-4d2a-99c"

    fun defaultChecks(): List<ConnectionCheckResult> = listOf(
        ConnectionCheckResult(
            id = "base_primary_rpc",
            title = "Base Mainnet RPC",
            category = "Blockchain",
            endpointOrTarget = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
            detail = "Not tested yet. Checks block height, gas price, and latency.",
        ),
        ConnectionCheckResult(
            id = "base_failover_rpc",
            title = "Base Failover RPC Pool",
            category = "Blockchain",
            endpointOrTarget = HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS.joinToString(", "),
            detail = "Not tested yet. Measures fastest reachable backup Base RPC node.",
        ),
        ConnectionCheckResult(
            id = "bsc_mainnet_rpc",
            title = "BSC Mainnet RPC",
            category = "Blockchain",
            endpointOrTarget = TokenizationChain.BSC_MAINNET.defaultRpcUrl,
            detail = "Not tested yet. Verifies multi-chain token inspection connectivity.",
        ),
        ConnectionCheckResult(
            id = "coinbase_wallet_sdk",
            title = "Coinbase Wallet SDK (org.toshi)",
            category = "Wallet",
            endpointOrTarget = "anikainc://wallet-callback",
            detail = "Not tested yet. Checks installation and session connection status.",
        ),
        ConnectionCheckResult(
            id = "firebase_config",
            title = "Firebase & Firestore Config",
            category = "Cloud",
            endpointOrTarget = "google-services.json",
            detail = "Not tested yet. Audits active Firebase project and database ID.",
        ),
        ConnectionCheckResult(
            id = "workmanager_automation",
            title = "WorkManager Background Sync",
            category = "Automation",
            endpointOrTarget = "Web3AutomationScheduler",
            detail = "Not tested yet. Checks periodic polling configuration and scheduler.",
        ),
        ConnectionCheckResult(
            id = "local_storage_probe",
            title = "Local Storage Round-Trip",
            category = "Storage",
            endpointOrTarget = "SharedPreferences",
            detail = "Not tested yet. Writes, reads, and deletes a diagnostic probe key.",
        ),
        ConnectionCheckResult(
            id = "export_engine_invariant",
            title = "Export Engine & 0% Creator Payout",
            category = "Integrity",
            endpointOrTarget = "CSV / TXT / JSON",
            detail = "Not tested yet. Verifies all 3 export formats and incoming-only royalties.",
        ),
        ConnectionCheckResult(
            id = "clanker_v5_calldata",
            title = "Clanker V5 Governance Encoder",
            category = "Integrity",
            endpointOrTarget = "proposeCreatorRightsTransfer",
            detail = "Not tested yet. Checks ABI calldata length and zero-address protection.",
        ),
        ConnectionCheckResult(
            id = "module_rw_permissions",
            title = "Module Read/Write Permissions",
            category = "Permissions",
            endpointOrTarget = "All 6 Modules + SAF",
            detail = "Not tested yet. Checks automatic Read/Write activation, INTERNET, and zero-permission SAF.",
        ),
    )

    suspend fun runAllChecks(
        context: Context,
        rpcClient: BaseRpcClient,
        tokenRpcClient: TokenStatusRpcClient,
        walletClient: WalletVerificationClient?,
        collateralStore: IpCollateralWalletStore,
        tokenizationStore: TokenizationStore,
        chipStore: CasinoChipStore?,
        modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
    ): List<ConnectionCheckResult> = listOf(
        checkBasePrimaryRpc(rpcClient),
        checkBaseFailoverPool(rpcClient),
        checkBscRpc(tokenRpcClient),
        checkCoinbaseWallet(walletClient),
        checkFirebaseConfig(context),
        checkWorkManager(context, collateralStore),
        checkLocalStorage(context, collateralStore, tokenizationStore, chipStore),
        checkExportInvariant(),
        checkClankerV5Encoder(),
        checkModulePermissions(context, modulePermissionStore),
    )

    private suspend fun checkBasePrimaryRpc(rpcClient: BaseRpcClient): ConnectionCheckResult {
        val url = HttpBaseRpcClient.BASE_MAINNET_RPC_URL
        val start = System.currentTimeMillis()
        val ping = rpcClient.pingEndpoint(url)
        val gasHex = if (ping.isSuccess) rpcClient.fetchGasPriceWeiHex(url).getOrNull() else null
        val elapsed = ping.latencyMs.takeIf { it > 0 } ?: (System.currentTimeMillis() - start)
        return if (ping.isSuccess) {
            ConnectionCheckResult(
                id = "base_primary_rpc",
                title = "Base Mainnet RPC",
                category = "Blockchain",
                status = ConnectionStatus.OK,
                latencyMs = elapsed,
                endpointOrTarget = url,
                detail = "Block #${ping.blockNumber ?: "—"} • HTTP ${ping.httpStatus} • Gas ${gasHex ?: "unavailable"}",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        } else {
            ConnectionCheckResult(
                id = "base_primary_rpc",
                title = "Base Mainnet RPC",
                category = "Blockchain",
                status = ConnectionStatus.FAIL,
                latencyMs = elapsed,
                endpointOrTarget = url,
                detail = "Unreachable: ${ping.errorMessage ?: "HTTP ${ping.httpStatus}"}",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    private suspend fun checkBaseFailoverPool(rpcClient: BaseRpcClient): ConnectionCheckResult {
        val selection = MultiRpcFailoverEngine.selectFastestHealthyRpc(rpcClient = rpcClient)
        return if (selection.healthyCount > 0) {
            ConnectionCheckResult(
                id = "base_failover_rpc",
                title = "Base Failover RPC Pool",
                category = "Blockchain",
                status = if (selection.healthyCount >= 2) ConnectionStatus.OK else ConnectionStatus.WARN,
                latencyMs = selection.bestLatencyMs,
                endpointOrTarget = selection.bestEndpoint,
                detail = "${selection.healthyCount}/${selection.totalProbed} endpoints reachable • Fastest: ${selection.bestEndpoint} (${selection.bestLatencyMs} ms)",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        } else {
            ConnectionCheckResult(
                id = "base_failover_rpc",
                title = "Base Failover RPC Pool",
                category = "Blockchain",
                status = ConnectionStatus.FAIL,
                endpointOrTarget = selection.bestEndpoint,
                detail = "0/${selection.totalProbed} Base RPC endpoints responded.",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    private suspend fun checkBscRpc(tokenRpcClient: TokenStatusRpcClient): ConnectionCheckResult {
        val chain = TokenizationChain.BSC_MAINNET
        val start = System.currentTimeMillis()
        val res = tokenRpcClient.inspectTokenStatus(
            chain = chain,
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        )
        val elapsed = System.currentTimeMillis() - start
        return res.fold(
            onSuccess = { report ->
                ConnectionCheckResult(
                    id = "bsc_mainnet_rpc",
                    title = "BSC Mainnet RPC",
                    category = "Blockchain",
                    status = ConnectionStatus.OK,
                    latencyMs = elapsed,
                    endpointOrTarget = chain.defaultRpcUrl,
                    detail = "RPC reachable • Deployed check returned deployed=${report.deployed} (${report.bytecodeBytes}B)",
                    checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                )
            },
            onFailure = { err ->
                ConnectionCheckResult(
                    id = "bsc_mainnet_rpc",
                    title = "BSC Mainnet RPC",
                    category = "Blockchain",
                    status = ConnectionStatus.FAIL,
                    latencyMs = elapsed,
                    endpointOrTarget = chain.defaultRpcUrl,
                    detail = "BSC RPC failed: ${err.message ?: "Network error"}",
                    checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                )
            },
        )
    }

    private fun checkCoinbaseWallet(walletClient: WalletVerificationClient?): ConnectionCheckResult {
        if (walletClient == null) {
            return ConnectionCheckResult(
                id = "coinbase_wallet_sdk",
                title = "Coinbase Wallet SDK (org.toshi)",
                category = "Wallet",
                status = ConnectionStatus.WARN,
                endpointOrTarget = "anikainc://wallet-callback",
                detail = "Wallet client is not attached in this runtime.",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
        val installed = walletClient.isCoinbaseWalletInstalled()
        val connected = walletClient.isConnected()
        val status = when {
            installed && connected -> ConnectionStatus.OK
            installed -> ConnectionStatus.WARN
            else -> ConnectionStatus.WARN
        }
        val detail = when {
            installed && connected -> "Installed and session connected on callback anikainc://wallet-callback."
            installed -> "Installed, not connected yet. Open Collateral tab and tap Connect Coinbase Wallet."
            else -> "org.toshi not detected on this device/emulator. Read-only RPC verification & EIP-681 URIs still work."
        }
        return ConnectionCheckResult(
            id = "coinbase_wallet_sdk",
            title = "Coinbase Wallet SDK (org.toshi)",
            category = "Wallet",
            status = status,
            endpointOrTarget = "anikainc://wallet-callback",
            detail = detail,
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }

    private fun checkFirebaseConfig(context: Context): ConnectionCheckResult {
        val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
        val firebaseApp = runCatching { FirebaseApp.getInstance() }.getOrNull()
        val runtimeProject = firebaseApp?.options?.projectId
        val detail = buildString {
            append("Android google-services.json: $ANDROID_FIREBASE_PROJECT_ID")
            if (!runtimeProject.isNullOrBlank()) {
                append(" (runtime: $runtimeProject)")
            } else {
                append(" (FirebaseApp not initialized in current process)")
            }
            if (dbId.isNotBlank()) {
                append(" • DB: $dbId")
            }
            append(" • Root firebase-applet-config.json points to $ROOT_APPLET_FIREBASE_PROJECT_ID (mismatch awaiting your choice).")
        }
        return ConnectionCheckResult(
            id = "firebase_config",
            title = "Firebase & Firestore Config",
            category = "Cloud",
            status = ConnectionStatus.WARN,
            endpointOrTarget = runtimeProject ?: ANDROID_FIREBASE_PROJECT_ID,
            detail = detail,
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }

    private fun checkWorkManager(
        context: Context,
        collateralStore: IpCollateralWalletStore,
    ): ConnectionCheckResult {
        val config = collateralStore.loadAutomationConfig()
        val wmAvailable = runCatching { WorkManager.getInstance(context) }.isSuccess
        return when {
            wmAvailable && config.autoReceiptPollingEnabled -> ConnectionCheckResult(
                id = "workmanager_automation",
                title = "WorkManager Background Sync",
                category = "Automation",
                status = ConnectionStatus.OK,
                endpointOrTarget = "Interval: 15 min",
                detail = "WorkManager ready • Periodic polling enabled (every 15 min).",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
            wmAvailable -> ConnectionCheckResult(
                id = "workmanager_automation",
                title = "WorkManager Background Sync",
                category = "Automation",
                status = ConnectionStatus.OK,
                endpointOrTarget = "Standby (opt-in)",
                detail = "WorkManager ready • Periodic polling is off until enabled in Collateral tab.",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
            else -> ConnectionCheckResult(
                id = "workmanager_automation",
                title = "WorkManager Background Sync",
                category = "Automation",
                status = ConnectionStatus.WARN,
                endpointOrTarget = "Web3AutomationScheduler",
                detail = "WorkManager unavailable in this test/runtime host.",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    private suspend fun checkLocalStorage(
        context: Context,
        collateralStore: IpCollateralWalletStore,
        tokenizationStore: TokenizationStore,
        chipStore: CasinoChipStore?,
    ): ConnectionCheckResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences("anika_platform_diag_probe", Context.MODE_PRIVATE)
            val marker = "probe_${System.currentTimeMillis()}"
            check(prefs.edit().putString("diag_key", marker).commit()) { "Write failed" }
            val readBack = prefs.getString("diag_key", null)
            prefs.edit().remove("diag_key").commit()
            check(readBack == marker) { "Read mismatch" }
            val elapsed = System.currentTimeMillis() - start
            val collateralCount = collateralStore.loadRecords().size
            val proposalCount = tokenizationStore.loadProposals().size
            val draftCount = tokenizationStore.loadTokenizedAssets().size
            val chipInfo = chipStore?.load()?.let { " • Chips=${it.chipBalance}" }.orEmpty()
            ConnectionCheckResult(
                id = "local_storage_probe",
                title = "Local Storage Round-Trip",
                category = "Storage",
                status = ConnectionStatus.OK,
                latencyMs = elapsed,
                endpointOrTarget = "SharedPreferences",
                detail = "Write/read/delete verified • Collateral=$collateralCount • Proposals=$proposalCount • Drafts=$draftCount$chipInfo",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }.getOrElse { err ->
            ConnectionCheckResult(
                id = "local_storage_probe",
                title = "Local Storage Round-Trip",
                category = "Storage",
                status = ConnectionStatus.FAIL,
                latencyMs = System.currentTimeMillis() - start,
                endpointOrTarget = "SharedPreferences",
                detail = "Storage probe failed: ${err.message}",
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    private fun checkExportInvariant(): ConnectionCheckResult = runCatching {
        val samplePayload = RoyaltyProfitExportPayload(
            reportTitle = "Diagnostic Self-Test",
            totalGrossRevenueUsd = 1000.0,
            totalIncomingRoyaltiesUsd = 100.0,
            totalCreatorPaidOutUsd = 0.0,
            totalProfitAmount = 100.0,
            netProfitAmount = 100.0,
            royaltyLogs = listOf(
                RoyaltySplitLogEntry(
                    id = "DIAG-1",
                    timestampUtc = RoyaltyProfitExportEngine.nowIsoUtc(),
                    partnerName = "Self-Test Partner",
                    agreementRef = "DIAG",
                    assetOrScope = "Invariant Probe",
                    grossBaseUsd = 1000.0,
                    royaltyRatePercent = 10.0,
                    incomingRoyaltyUsd = 100.0,
                    creatorPaidOutUsd = 0.0,
                    status = "SELF_TEST",
                ),
            ),
        )
        val csv = RoyaltyProfitExportEngine.buildDocument(samplePayload, ExportFormat.CSV, "diag")
        val txt = RoyaltyProfitExportEngine.buildDocument(samplePayload, ExportFormat.TXT, "diag")
        val json = RoyaltyProfitExportEngine.buildDocument(samplePayload, ExportFormat.JSON, "diag")
        check(csv.content.contains("ROYALTY_SPLIT") && txt.content.contains("0.0%") && json.content.contains("\"totalCreatorPaidOutUsd\": 0")) {
            "Export invariant check failed"
        }
        ConnectionCheckResult(
            id = "export_engine_invariant",
            title = "Export Engine & 0% Creator Payout",
            category = "Integrity",
            status = ConnectionStatus.OK,
            endpointOrTarget = "CSV / TXT / JSON",
            detail = "Verified CSV (${csv.content.length}B), TXT (${txt.content.length}B), JSON (${json.content.length}B) • Creator payout = \$0.00.",
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }.getOrElse { err ->
        ConnectionCheckResult(
            id = "export_engine_invariant",
            title = "Export Engine & 0% Creator Payout",
            category = "Integrity",
            status = ConnectionStatus.FAIL,
            endpointOrTarget = "CSV / TXT / JSON",
            detail = "Self-test failed: ${err.message}",
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }

    private fun checkClankerV5Encoder(): ConnectionCheckResult = runCatching {
        val calldata = TokenizationGovernanceEngine.buildCreatorRightsCalldata(
            action = ClankerRightsAction.PROPOSE_TRANSFER,
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            newAdminAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
        )
        val blockedZero = runCatching {
            TokenizationGovernanceEngine.buildCreatorRightsCalldata(
                action = ClankerRightsAction.SAFE_TRANSFER,
                tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                newAdminAddress = TokenizationGovernanceEngine.ZERO_ADDRESS,
            )
        }.isFailure
        check(calldata.startsWith("0x") && calldata.length == 138 && blockedZero) {
            "Calldata encoder or zero-address guard failed"
        }
        ConnectionCheckResult(
            id = "clanker_v5_calldata",
            title = "Clanker V5 Governance Encoder",
            category = "Integrity",
            status = ConnectionStatus.OK,
            endpointOrTarget = "proposeCreatorRightsTransfer",
            detail = "Encoded ${calldata.length} hex chars • Zero burn address blocked.",
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }.getOrElse { err ->
        ConnectionCheckResult(
            id = "clanker_v5_calldata",
            title = "Clanker V5 Governance Encoder",
            category = "Integrity",
            status = ConnectionStatus.FAIL,
            endpointOrTarget = "proposeCreatorRightsTransfer",
            detail = "Encoder check failed: ${err.message}",
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }

    private fun checkModulePermissions(
        context: Context,
        modulePermissionStore: ModulePermissionStore,
    ): ConnectionCheckResult {
        val snapshot = modulePermissionStore.load()
        val sys = SystemPermissionSummary.inspect(context)
        val allRwOk = snapshot.allReadWriteActive
        val status = when {
            !sys.internetGranted -> ConnectionStatus.FAIL
            allRwOk -> ConnectionStatus.OK
            else -> ConnectionStatus.WARN
        }
        val notifLabel = when {
            !sys.notificationsRuntimeRequired -> "Notifications: auto-granted"
            sys.notificationsGranted -> "Notifications: granted"
            else -> "Notifications: optional (not granted)"
        }
        return ConnectionCheckResult(
            id = "module_rw_permissions",
            title = "Module Read/Write Permissions",
            category = "Permissions",
            status = status,
            endpointOrTarget = "${snapshot.fullAccessCount}/${snapshot.totalCount} R/W Active",
            detail = "Built-in R/W: ${snapshot.fullAccessCount}/${snapshot.totalCount} active (auto=${snapshot.autoActivateOnLaunch}) • INTERNET=${sys.internetGranted} • $notifLabel • SAF zero-permission export ready.",
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }
}

object PlatformResetEngine {
    fun resetLocalData(
        context: Context,
        options: PlatformResetOptions,
        collateralStore: IpCollateralWalletStore,
        tokenizationStore: TokenizationStore,
        chipStore: CasinoChipStore? = null,
    ): String {
        val cleared = mutableListOf<String>()
        if (options.resetCollateralRecords) {
            collateralStore.saveRecords(emptyList())
            cleared += "IP collateral records"
        }
        if (options.resetTokenizationDrafts) {
            tokenizationStore.saveProposals(emptyList())
            tokenizationStore.saveTokenizedAssets(emptyList())
            cleared += "tokenization proposals & drafts"
        }
        if (options.resetAutomationConfig) {
            collateralStore.saveAutomationConfig(AutomationConfig())
            runCatching { Web3AutomationScheduler.cancelPeriodicSync(context) }
            cleared += "automation config & background schedule"
        }
        if (options.resetCasinoSession && chipStore != null) {
            chipStore.save(PersistedCasinoProfile())
            cleared += "virtual-chip session"
        }
        return if (cleared.isEmpty()) {
            "No reset options selected."
        } else {
            "Reset complete: cleared ${cleared.joinToString(", ")}."
        }
    }
}
