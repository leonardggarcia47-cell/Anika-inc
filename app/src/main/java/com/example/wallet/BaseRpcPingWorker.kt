package com.example.wallet

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AnikaDatabase
import com.example.data.local.RpcNodePingDao
import com.example.data.model.RpcNodePingStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object BaseRpcPingCoordinator {
    private const val TAG = "BaseRpcPingCoordinator"

    suspend fun pingAllNodesAndPersist(
        rpcClient: BaseRpcClient,
        pingDao: RpcNodePingDao,
        endpoints: List<String> = HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS,
    ): List<RpcNodePingStatus> = pingAllNodesAndPersist(
        rpcClient = rpcClient,
        getExisting = { pingDao.getAllPingStatusesOnce() },
        upsert = { pingDao.upsertPingStatus(it) },
        endpoints = endpoints,
    )

    suspend fun pingAllNodesAndPersist(
        rpcClient: BaseRpcClient,
        getExisting: suspend () -> List<RpcNodePingStatus>,
        upsert: suspend (RpcNodePingStatus) -> Unit,
        endpoints: List<String> = HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS,
    ): List<RpcNodePingStatus> {
        val existingByUrl = getExisting().associateBy { it.endpointUrl }
        val results = mutableListOf<RpcNodePingStatus>()

        for (endpoint in endpoints) {
            val probe = rpcClient.pingEndpoint(endpoint)
            val nowMs = System.currentTimeMillis()
            val nowUtc = formatUtcTimestamp(nowMs)
            val prev = existingByUrl[endpoint]
            val isGatewayTimeout = probe.httpStatus == 502 || probe.httpStatus == 504 ||
                (probe.errorMessage?.contains("timeout", ignoreCase = true) == true)

            val updated = RpcNodePingStatus(
                endpointUrl = endpoint,
                lastSuccessfulPingEpochMs = if (probe.isSuccess) nowMs else prev?.lastSuccessfulPingEpochMs,
                lastSuccessfulPingUtc = if (probe.isSuccess) nowUtc else prev?.lastSuccessfulPingUtc,
                lastAttemptEpochMs = nowMs,
                lastAttemptUtc = nowUtc,
                lastLatencyMs = probe.latencyMs,
                lastHttpStatus = probe.httpStatus,
                gatewayTimeoutCount = (prev?.gatewayTimeoutCount ?: 0) + if (!probe.isSuccess && isGatewayTimeout) 1 else 0,
                consecutiveFailures = if (probe.isSuccess) 0 else (prev?.consecutiveFailures ?: 0) + 1,
                lastBlockNumber = probe.blockNumber ?: prev?.lastBlockNumber,
                lastErrorMessage = if (probe.isSuccess) null else probe.errorMessage,
                isHealthy = probe.isSuccess,
            )
            upsert(updated)
            results += updated

            if (!probe.isSuccess && isGatewayTimeout) {
                Log.w(TAG, "Proactive 502/504 gateway timeout detected on $endpoint (${probe.errorMessage})")
            } else if (probe.isSuccess) {
                Log.i(TAG, "RPC ping OK on $endpoint block=${probe.blockNumber} (${probe.latencyMs}ms)")
            } else {
                Log.w(TAG, "RPC ping failed on $endpoint status=${probe.httpStatus}: ${probe.errorMessage}")
            }
        }
        return results
    }

    private fun formatUtcTimestamp(epochMs: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date(epochMs))
    }
}

class BaseRpcPingWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val pingDao = AnikaDatabase.getInstance(applicationContext).rpcNodePingDao()
            val client = HttpBaseRpcClient()
            val statuses = BaseRpcPingCoordinator.pingAllNodesAndPersist(client, pingDao)
            val anyHealthy = statuses.any { it.isHealthy }
            if (anyHealthy) Result.success() else Result.retry()
        } catch (e: Exception) {
            Log.w("BaseRpcPingWorker", "Periodic RPC ping deferred: ${e.message}")
            Result.retry()
        }
    }
}

object BaseRpcPingScheduler {
    const val PERIODIC_WORK_NAME = "anika_base_rpc_periodic_ping"
    const val IMMEDIATE_WORK_NAME = "anika_base_rpc_immediate_ping"

    fun schedulePeriodicPing(context: Context, intervalMinutes: Long = 15L) {
        val safeInterval = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<BaseRpcPingWorker>(safeInterval, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag(PERIODIC_WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun triggerImmediatePing(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<BaseRpcPingWorker>()
            .setConstraints(constraints)
            .addTag(IMMEDIATE_WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
