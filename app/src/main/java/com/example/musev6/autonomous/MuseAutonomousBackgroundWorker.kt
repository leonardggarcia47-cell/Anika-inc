package com.example.musev6.autonomous

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AnikaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Meta Muse v6.3 Autonomous Background Health & Self-Healing Worker.
 * Executes background health checks, processes queued Level 1-3 tasks,
 * audits Keystore vault integrity, and triggers self-healing repairs.
 */
class MuseAutonomousBackgroundWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = AnikaDatabase.getInstance(applicationContext)
        val engine = MuseAutonomousEngine(db.autonomousDao())
        engine.ensureSeeded()

        // 1. Run Autonomous Health Audit
        engine.runAutonomousSystemHealthAudit()

        // 2. Advance any queued autonomous tasks
        val tasks = db.autonomousDao().getTasksOnce()
        for (task in tasks.filter { it.status == "EXECUTING" || it.status == "TESTING" }) {
            engine.advanceTaskLifecycle(task.id)
        }

        Result.success()
    }

    companion object {
        private const val WORK_NAME = "MuseAutonomousBackgroundPeriodicWork"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<MuseAutonomousBackgroundWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
