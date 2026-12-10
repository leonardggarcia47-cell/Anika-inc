package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.local.AnikaDatabase
import com.example.data.model.BusinessContractEntity
import com.example.nexus.UccArticle3InstrumentType
import com.example.nexus.UccMaturityAlertWorker
import com.example.nexus.UccMaturityNotifier
import com.example.nexus.UccMaturitySchedulerEngine
import com.example.nexus.UccMaturityUrgency
import com.example.nexus.UccMaturityWorkScheduler
import com.example.ui.screens.UccArticle3Panel
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UccMaturityAlertsAndCalendarRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @After
    fun teardown() {
        runBlocking(Dispatchers.IO) {
            AnikaDatabase.getInstance(context).clearAllTables()
        }
    }

    private fun sampleContract(
        id: String,
        contractType: String,
        title: String,
        maturityIso: String,
        leadDays: Int = 7,
        termMonths: Int = 0,
        stage: String = "ACTIVE",
    ) = BusinessContractEntity(
        contractId = id,
        contractType = contractType,
        title = title,
        counterpartyName = "Pacific Media Partners LLC",
        counterpartyVerified = true,
        effectiveDateUtc = "2026-12-01",
        expirationDateUtc = maturityIso,
        valueUsd = 15000.0,
        paymentTerms = "Net 30",
        clausesSummary = "UCC Art. 3",
        obligationsCsv = "Principal:$15000,MaturityDate:$maturityIso,LeadDays:$leadDays,TermMonths:$termMonths",
        riskScore = 15,
        riskNotes = "Standard terms",
        lifecycleStage = stage,
        ownerApproved = true,
        eSignatureProviderStatus = "LOCAL_SIGNED_DIGEST",
        signedDigestSha256 = "sha256",
        amendmentCount = 0,
        linkedRecordIdsCsv = "",
        updatedAtUtc = "2026-12-10T00:00:00Z",
        updatedAtEpochMs = 1L,
    )

    @Test
    fun schedulerClassifiesMaturingAndOverdueNotesAndBillsExcludesFrnAndArchive() {
        val anchorNowMs = UccMaturitySchedulerEngine.parseIsoDateToEpochMs("2026-12-10")!!
        val contracts = listOf(
            sampleContract("c_overdue", "UCC Art. 3 — Promissory Note", "Overdue Note", "2026-12-08", leadDays = 7),
            sampleContract("c_today", "UCC Art. 3 — Bill of Exchange", "Sight Draft Due Today", "2026-12-10", leadDays = 5),
            sampleContract("c_soon", "UCC Art. 3 — Promissory Note", "Installment Note Soon", "2026-12-15", leadDays = 7, termMonths = 12),
            sampleContract("c_future", "UCC Art. 3 — Bill of Exchange", "Future Time Draft", "2027-03-01", leadDays = 7),
            sampleContract("c_archived", "UCC Art. 3 — Promissory Note", "Archived Note", "2026-12-01", stage = "ARCHIVE"),
            sampleContract("c_frn", "UCC Art. 3 / 31 U.S.C. § 5103 — FRN Settlement", "FRN Tender", "2026-12-10"),
        )

        val items = UccMaturitySchedulerEngine.extractMaturityScheduleItems(
            contracts = contracts,
            syncedContractIds = setOf("c_soon"),
            nowEpochMs = anchorNowMs,
        )

        // FRN is excluded, archived note is included in schedule with ARCHIVED status
        assertEquals(5, items.size)
        val byId = items.associateBy { it.contractId }
        assertEquals(UccMaturityUrgency.OVERDUE, byId["c_overdue"]?.urgency)
        assertEquals(-2L, byId["c_overdue"]?.daysRemaining)
        assertEquals(UccMaturityUrgency.DUE_TODAY, byId["c_today"]?.urgency)
        assertEquals(UccMaturityUrgency.DUE_SOON, byId["c_soon"]?.urgency)
        assertTrue(byId["c_soon"]?.isRecurringMonthly == true)
        assertTrue(byId["c_soon"]?.isCalendarSynced == true)
        assertEquals(UccMaturityUrgency.UPCOMING, byId["c_future"]?.urgency)
        assertEquals(UccMaturityUrgency.ARCHIVED, byId["c_archived"]?.urgency)

        val dueAlerts = UccMaturitySchedulerEngine.filterDueAlertItems(items)
        assertEquals(listOf("c_overdue", "c_today", "c_soon"), dueAlerts.map { it.contractId })
    }

    @Test
    fun calendarSpecAndZeroPermissionIntentIncludeRruleAndRfc5545Ics() {
        val anchorNowMs = UccMaturitySchedulerEngine.parseIsoDateToEpochMs("2026-12-10")!!
        val contract = sampleContract(
            id = "c_cal_1",
            contractType = "UCC Art. 3 — Promissory Note",
            title = "12-Month Installment Note",
            maturityIso = "2027-12-10",
            leadDays = 10,
            termMonths = 12,
        )
        val item = UccMaturitySchedulerEngine.extractMaturityScheduleItems(
            contracts = listOf(contract),
            nowEpochMs = anchorNowMs,
        ).single()

        val spec = UccMaturitySchedulerEngine.buildCalendarEventSpec(item)
        assertEquals("FREQ=MONTHLY;COUNT=12", spec.rrule)
        assertTrue(spec.icsContent.contains("BEGIN:VCALENDAR"))
        assertTrue(spec.icsContent.contains("RRULE:FREQ=MONTHLY;COUNT=12"))
        assertTrue(spec.icsContent.contains("TRIGGER:-P10D"))

        val insertIntent = UccMaturitySchedulerEngine.buildCalendarInsertIntent(spec)
        assertEquals(Intent.ACTION_INSERT, insertIntent.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, insertIntent.data)
        assertEquals(spec.title, insertIntent.getStringExtra(CalendarContract.Events.TITLE))
        assertEquals("FREQ=MONTHLY;COUNT=12", insertIntent.getStringExtra(CalendarContract.Events.RRULE))
        assertEquals(spec.beginTimeMs, insertIntent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1L))

        val shareIntent = UccMaturitySchedulerEngine.buildIcsShareIntent(spec)
        assertEquals(Intent.ACTION_SEND, shareIntent.action)
        assertEquals("text/calendar", shareIntent.type)
    }

    @Test
    fun notifierPostsAndroidNotificationsAndWorkManagerScansMaturingRoomContracts() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val db = AnikaDatabase.getInstance(context)
        val tomorrowIso = UccMaturitySchedulerEngine.formatIsoDate(System.currentTimeMillis() + 2 * 86_400_000L)
        db.museBusinessOpsDao().upsertContract(
            sampleContract(
                id = "c_worker_due",
                contractType = "UCC Art. 3 — Bill of Exchange",
                title = "Trade Acceptance Maturity",
                maturityIso = tomorrowIso,
                leadDays = 7,
            ),
        )

        val worker = TestListenableWorkerBuilder<UccMaturityAlertWorker>(context).build()
        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)
        val out = (result as ListenableWorker.Result.Success).outputData
        assertEquals(1, out.getInt(UccMaturityAlertWorker.KEY_DUE_COUNT, 0))
        assertEquals(1, out.getInt(UccMaturityAlertWorker.KEY_NOTIFIED_COUNT, 0))

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        assertEquals(1, shadowNm.allNotifications.size)
        assertNotNull(nm.getNotificationChannel(UccMaturityNotifier.CHANNEL_ID))

        // Verify periodic WorkManager schedule & cancellation
        UccMaturityWorkScheduler.schedulePeriodicMaturityMonitor(context, intervalHours = 12L)
        val workManager = WorkManager.getInstance(context)
        val scheduled = workManager.getWorkInfosForUniqueWork(UccMaturityWorkScheduler.PERIODIC_WORK_NAME).get()
        assertTrue(scheduled.any { it.state == WorkInfo.State.ENQUEUED })

        UccMaturityWorkScheduler.cancelPeriodicMaturityMonitor(context)
        val afterCancel = workManager.getWorkInfosForUniqueWork(UccMaturityWorkScheduler.PERIODIC_WORK_NAME).get()
        assertFalse(afterCancel.any { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun uccArticle3PanelRendersMaturityAlertsCardStagesMaturityDateAndTriggersSyncAndScan() {
        var stagedObligations: String? = null
        var scanTriggered = 0
        var toggledState: Boolean? = null
        val syncedIds = mutableListOf<String?>()

        val dueDateIso = UccMaturitySchedulerEngine.formatIsoDate(System.currentTimeMillis() + 3 * 86_400_000L)
        val dueNote = sampleContract(
            id = "c_ui_due",
            contractType = "UCC Art. 3 — Promissory Note",
            title = "Horizon Capital Promissory Note",
            maturityIso = dueDateIso,
            leadDays = 7,
            termMonths = 12,
        )

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    UccArticle3Panel(
                        onStageUccContract = { _, _, _, _, obligations ->
                            stagedObligations = obligations
                        },
                        trackedContracts = listOf(dueNote),
                        autoMaturityMonitorEnabled = true,
                        lastMaturityScanSummary = "Last scan OK",
                        onToggleAutoMaturityMonitor = { toggledState = it },
                        onScanMaturitiesNow = { scanTriggered++ },
                        onCalendarSynced = { id, _ -> syncedIds.add(id) },
                    )
                }
            }
        }

        // Set explicit maturity date and lead days on active draft and stage
        composeRule.onNodeWithTag("ucc3_maturity_date_input").performScrollTo()
            .performTextReplacement("2026-12-28")
        composeRule.onNodeWithTag("ucc3_alert_lead_days_input").performScrollTo()
            .performTextReplacement("10")
        composeRule.onNodeWithTag("ucc3_stage_draft_btn").performScrollTo().performClick()
        assertTrue(stagedObligations?.contains("MaturityDate:2026-12-28") == true)
        assertTrue(stagedObligations?.contains("LeadDays:10") == true)

        // Verify Maturity Alerts & Calendar card renders item + triggers sync + triggers scan + toggles switch
        composeRule.onNodeWithTag("ucc3_maturity_alerts_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_maturity_item_c_ui_due").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("DUE SOON", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_maturity_scan_summary").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("ucc3_sync_calendar_c_ui_due").performScrollTo().performClick()
        assertEquals(listOf("c_ui_due"), syncedIds)

        composeRule.onNodeWithTag("ucc3_scan_maturity_alerts_btn").performScrollTo().performClick()
        assertEquals(1, scanTriggered)

        composeRule.onNodeWithTag("ucc3_auto_alerts_switch").performScrollTo().performClick()
        assertEquals(false, toggledState)
    }
}
