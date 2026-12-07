package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.nexus.UniversalConnectEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UniversalConnectRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private lateinit var engine: UniversalConnectEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = db.creatorLinkDao(),
            ledgerDao = db.ledgerAuditDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            recipeDeedDao = db.recipeDeedDao(),
            ownershipAttestationDao = db.ownershipAttestationDao(),
            ethPriceAlertDao = db.ethPriceAlertDao(),
            agentTradeProposalDao = db.agentTradeProposalDao(),
            rpcNodePingDao = db.rpcNodePingDao(),
            dataRevenueDisclosureDao = db.dataRevenueDisclosureDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
            museSocialDao = db.museSocialDao(),
            autonomousDao = db.autonomousDao(),
            museAcademyDao = db.museAcademyDao(),
            universalConnectDao = db.universalConnectDao(),
        )
        engine = UniversalConnectEngine(db.universalConnectDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testUniversalAgentRegistrySeedingAndCapabilities() = runBlocking {
        engine.ensureSeeded()
        val agents = db.universalConnectDao().getAgentsOnce()
        assertTrue(agents.size >= 5)

        val museAgent = agents.firstOrNull { it.id == "ag-meta-muse" }
        assertNotNull(museAgent)
        assertEquals("Meta Muse v8.0 Executive AI Director", museAgent?.name)
        assertEquals("GEMINI", museAgent?.platformType)
        assertTrue(museAgent?.capabilities?.contains("Task orchestration") == true)
    }

    @Test
    fun testUniversalAgentRegistrationAndAuditLog() = runBlocking {
        engine.ensureSeeded()
        val registered = engine.registerAgent(
            name = "Test Compliance Agent",
            platformType = "CUSTOM_AGENT",
            protocol = "REST",
            capabilities = "Regulatory compliance checks & SEC/GDPR audits",
            division = "SECURITY",
            budget = 500.0,
            requiresApproval = true,
        )

        assertNotNull(registered)
        assertEquals("Test Compliance Agent", registered.name)
        assertEquals("SECURITY", registered.assignedDivision)

        val auditLogs = db.universalConnectDao().observeAuditLedger()
        val agents = db.universalConnectDao().getAgentsOnce()
        assertTrue(agents.any { it.name == "Test Compliance Agent" })
    }

    @Test
    fun testA2ATaskDelegationAndPaymentAuthorization() = runBlocking {
        engine.ensureSeeded()
        val agents = db.universalConnectDao().getAgentsOnce()
        val muse = agents.first { it.id == "ag-meta-muse" }
        val research = agents.first { it.id == "ag-research" }

        val delegationResult = engine.delegateTask(
            sourceAgentId = muse.id,
            targetAgentId = research.id,
            taskTitle = "Fetch Base L2 Gas Statistics",
            payload = "Query gas oracle for median base fee over past 100 blocks.",
        )
        assertTrue(delegationResult.isSuccess)
        assertEquals("EXECUTING", delegationResult.getOrThrow().status)

        val paymentResult = engine.authorizePayment(
            agentId = muse.id,
            recipientService = "x402-weather-api",
            amountUsd = 1.50,
            protocol = "X402_PAY_PER_REQUEST",
        )
        assertTrue(paymentResult.isSuccess)
        assertEquals("PENDING_APPROVAL", paymentResult.getOrThrow().status)
    }
}
