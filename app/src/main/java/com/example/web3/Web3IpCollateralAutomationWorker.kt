package com.example.web3

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.export.IpCollateralExportEntry
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.wallet.BaseRpcClient
import com.example.wallet.HttpBaseRpcClient
import java.util.concurrent.TimeUnit

data class BackgroundSyncSummary(
    val rpcEndpointUsed: String,
    val recordsVerifiedCount: Int,
    val receiptsCheckedCount: Int,
    val newlyConfirmedCount: Int,
    val webhookPushed: Boolean,
    val syncedAtUtc: String,
)

object Web3CollateralAutoSyncCoordinator {

    suspend fun runHeadlessSync(
        store: IpCollateralWalletStore,
        rpcClient: BaseRpcClient,
    ): BackgroundSyncSummary {
        val config = store.loadAutomationConfig()
        val failover = MultiRpcFailoverEngine.selectFastestHealthyRpc(
            rpcClient = rpcClient,
            customRpcUrl = config.customRpcUrl,
        )
        val activeRpc = failover.bestEndpoint

        var verifiedCount = 0
        var receiptsChecked = 0
        var newlyConfirmed = 0

        val updatedRecords = store.loadRecords().map { record ->
            var current = record
            if (current.contractHasBytecode != true) {
                Web3IpCollateralProtocol.verifyRecordOnBase(current, rpcClient, customRpcUrl = activeRpc)
                    .getOrNull()?.let {
                        current = it
                        verifiedCount++
                    }
            }
            val txHash = current.walletTxHash?.trim().orEmpty()
            if (txHash.startsWith("0x") && txHash.length == 66 && current.txReceiptStatus != "CONFIRMED" && current.txReceiptStatus != "REVERTED") {
                rpcClient.verifyTransaction(txHash, customRpcUrl = activeRpc)
                    .getOrNull()?.let { receipt ->
                        receiptsChecked++
                        val nextStatus = when (receipt.statusLabel) {
                            "CONFIRMED" -> {
                                newlyConfirmed++
                                IpCollateralWalletStatus.TX_CONFIRMED
                            }
                            "REVERTED" -> IpCollateralWalletStatus.TX_REVERTED
                            else -> current.status
                        }
                        current = current.copy(
                            status = nextStatus,
                            txReceiptStatus = receipt.statusLabel,
                            txBlockNumber = receipt.blockNumber,
                            txGasUsed = receipt.gasUsed,
                            txCheckedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                            updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                        )
                    }
            }
            current
        }

        store.saveRecords(updatedRecords)

        var webhookOk = false
        if (config.webhookUrl.startsWith("https://") && updatedRecords.isNotEmpty()) {
            val payload = RoyaltyProfitExportPayload(
                reportTitle = "Automated Background IP Collateral & Gas Sync",
                profitUnitLabel = "USD",
                totalGrossRevenueUsd = updatedRecords.sumOf { it.valuationUsd },
                totalProfitAmount = updatedRecords.sumOf { it.borrowingBaseUsd },
                netProfitAmount = updatedRecords.sumOf { it.borrowingBaseUsd },
                ipCollateralLogs = updatedRecords.map { r ->
                    IpCollateralExportEntry(
                        id = r.id,
                        title = r.title,
                        category = r.category.label,
                        tokenStandard = r.tokenStandard.code,
                        tokenId = r.tokenId,
                        contractAddress = r.contractAddress,
                        walletAddress = r.walletAddress,
                        chainId = r.chainId,
                        valuationUsd = r.valuationUsd,
                        borrowingBaseUsd = r.borrowingBaseUsd,
                        status = r.status.label,
                        verifiedHolder = r.isVerifiedHolder,
                        signatureVerified = r.signatureVerified,
                        walletTxHash = r.walletTxHash,
                        txReceiptStatus = r.txReceiptStatus,
                        txBlockNumber = r.txBlockNumber,
                        txGasUsed = r.txGasUsed,
                        gasPaymentMode = r.gasPaymentMode.name,
                        gasTokenSymbol = r.gasTokenSymbol,
                        baseScanUrl = r.baseScanTxUrl ?: r.baseScanContractUrl,
                    )
                },
                gasPaymentNote = "Auto-sync via Base RPC $activeRpc",
            )
            val json = RoyaltyProfitExportEngine.formatJson(payload)
            webhookOk = AutomationWebhookClient.pushJsonBundle(config.webhookUrl, json).success
        }

        return BackgroundSyncSummary(
            rpcEndpointUsed = activeRpc,
            recordsVerifiedCount = verifiedCount,
            receiptsCheckedCount = receiptsChecked,
            newlyConfirmedCount = newlyConfirmed,
            webhookPushed = webhookOk,
            syncedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }
}

class Web3IpCollateralAutomationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val store = PrefsIpCollateralWalletStore(applicationContext)
            Web3CollateralAutoSyncCoordinator.runHeadlessSync(
                store = store,
                rpcClient = HttpBaseRpcClient(),
            )
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

object Web3AutomationScheduler {
    const val PERIODIC_WORK_NAME = "anika_web3_ip_collateral_auto_sync"
    const val ONE_TIME_WORK_NAME = "anika_web3_ip_collateral_sync_now"

    fun schedulePeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<Web3IpCollateralAutomationWorker>(
            15,
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun cancelPeriodicSync(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun enqueueOneTimeSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<Web3IpCollateralAutomationWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
