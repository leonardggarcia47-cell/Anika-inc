package com.example.musev6.social

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Meta Muse v6.2 — Autonomous Social Media Publishing & Retry Worker.
 * Handles background campaign queue execution, automatic retries for transient failures,
 * duplicate content detection, and human approval gating.
 */
class MuseSocialAutomationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = AnikaDatabase.getInstance(applicationContext)
        val dao = db.creatorLinkDao()
        val repository = AnikaRepository(
            dao = dao,
            ledgerDao = db.ledgerAuditDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            recipeDeedDao = db.recipeDeedDao(),
            ownershipAttestationDao = db.ownershipAttestationDao(),
            ethPriceAlertDao = db.ethPriceAlertDao(),
            agentTradeProposalDao = db.agentTradeProposalDao(),
            rpcNodePingDao = db.rpcNodePingDao(),
            dataRevenueDisclosureDao = db.dataRevenueDisclosureDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
        )
        val vault = MuseKeystoreCredentialVault(applicationContext)
        val engine = MuseSocialCommandEngine(
            repository = repository,
            vault = vault,
            connectorRegistry = MusePlatformConnectorRegistry(),
        )

        val pendingJobs = repository.getPublishingJobsOnce().filter { it.status == "PENDING_APPROVAL" || it.status == "QUEUED" }
        var executedCount = 0

        for (job in pendingJobs) {
            if (job.status == "APPROVED" || job.status == "QUEUED") {
                val outcome = engine.executePublishingJob(job.id)
                if (outcome is SocialPublishExecutionOutcome.Published) {
                    executedCount++
                }
            }
        }

        Result.success()
    }

    companion object {
        private const val WORK_NAME = "MuseSocialAutomationPeriodicWork"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<MuseSocialAutomationWorker>(2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_NAME, androidx.work.ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
