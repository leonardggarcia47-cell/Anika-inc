package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.musev6.autonomous.MuseAutonomousEngine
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
class MuseAutonomousV63RobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private lateinit var engine: MuseAutonomousEngine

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
        )
        engine = MuseAutonomousEngine(db.autonomousDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testV63AutonomousAgentSeedingAndDivisions() = runBlocking {
        engine.ensureSeeded()
        val agents = db.autonomousDao().getAgentsOnce()
        assertTrue(agents.size >= 7)

        val engineeringAgent = agents.firstOrNull { it.division == "ENGINEERING" }
        assertNotNull(engineeringAgent)
        assertEquals("Engineering Division", engineeringAgent?.name)
        assertTrue((engineeringAgent?.successRate ?: 0.0) >= 0.90)

        val qaAgent = agents.firstOrNull { it.division == "QA" }
        assertNotNull(qaAgent)
        assertEquals("Quality Assurance", qaAgent?.name)
    }

    @Test
    fun testV63AutonomousTaskDispatchAndExecutionLifecycle() = runBlocking {
        engine.ensureSeeded()
        val newTask = engine.createAndExecuteTask(
            title = "Autonomous Web3 Collateral Engine Benchmark",
            division = "ENGINEERING",
            payload = "Run automated stress benchmarks against Base 8453 IPCollateralVault bytecode.",
            autonomyLevel = 3,
        )

        assertNotNull(newTask)
        assertEquals("ENGINEERING", newTask.division)
        assertEquals("agent-eng", newTask.assignedAgentId)
        assertFalse(newTask.verificationEvidence.isBlank())

        val storedTask = db.autonomousDao().getTaskById(newTask.id)
        assertNotNull(storedTask)
        assertEquals(newTask.title, storedTask?.title)
    }

    @Test
    fun testV63SelfHealingIncidentResponseAndAuditLogging() = runBlocking {
        engine.ensureSeeded()
        val incidents = db.autonomousDao().getIncidentsOnce()
        assertFalse(incidents.isEmpty())

        val incident = incidents.first()
        val repairResult = engine.executeSelfHealingRepair(incident.id)
        assertTrue(repairResult.isSuccess)

        val resolvedIncident = repairResult.getOrThrow()
        assertEquals("RESOLVED", resolvedIncident.status)
        assertTrue(resolvedIncident.recoveryEvidence.contains("self-healing engine"))
    }

    @Test
    fun testV63LifecycleAdvancementAndOperatorApproval() = runBlocking {
        engine.ensureSeeded()

        // 1. Create a Level 4 task requiring operator approval
        val l4Task = engine.createAndExecuteTask(
            title = "Autonomous Base Smart Contract Upgrader",
            division = "ENGINEERING",
            payload = "Deploy audited IP registry contract to Base mainnet.",
            autonomyLevel = 4,
        )
        assertEquals("PENDING_APPROVAL", l4Task.status)
        assertTrue(l4Task.requiresApproval)

        // Advancing while unapproved must remain PENDING_APPROVAL
        val advanceUnapproved = engine.advanceTaskLifecycle(l4Task.id)
        assertTrue(advanceUnapproved.isSuccess)
        assertEquals("PENDING_APPROVAL", advanceUnapproved.getOrThrow().status)

        // 2. Operator approval via Controlled Autonomy Gate
        val approvalResult = engine.approveAutonomousTask(l4Task.id)
        assertTrue(approvalResult.isSuccess)
        val approvedTask = approvalResult.getOrThrow()
        assertEquals("EXECUTING", approvedTask.status)
        assertFalse(approvedTask.requiresApproval)
        assertTrue(approvedTask.verificationEvidence.contains("Approved by operator"))

        // 3. Advance to TESTING
        val testingResult = engine.advanceTaskLifecycle(l4Task.id)
        assertEquals("TESTING", testingResult.getOrThrow().status)

        // 4. Advance to VERIFIED
        val verifiedResult = engine.advanceTaskLifecycle(l4Task.id)
        assertEquals("VERIFIED", verifiedResult.getOrThrow().status)

        // 5. Advance to DEPLOYED
        val deployedResult = engine.advanceTaskLifecycle(l4Task.id)
        assertEquals("DEPLOYED", deployedResult.getOrThrow().status)

        // 6. Verify audit records generated
        val audits = db.autonomousDao().getAuditRecordsOnce().filter { it.taskId == l4Task.id }
        assertTrue(audits.size >= 4)
        assertTrue(audits.any { it.actionType == "TASK_CREATED" })
        assertTrue(audits.any { it.actionType == "OPERATOR_APPROVAL" })
        assertTrue(audits.any { it.actionType == "LIFECYCLE_ADVANCE" })
    }

    @Test
    fun testV63OperationalMemoryRetained() = runBlocking {
        val memory = engine.getOperationalMemoryOnce()
        assertTrue(memory.size >= 4)

        val categories = memory.map { it.category }.toSet()
        assertTrue(categories.contains("COMPLETED_PROJECT"))
        assertTrue(categories.contains("ARCHITECTURE_DECISION"))
        assertTrue(categories.contains("FAILURE_RECORD"))
        assertTrue(categories.contains("SYSTEM_DEPENDENCY"))

        val repoMemory = repository.getOperationalMemoryOnce()
        assertEquals(memory.size, repoMemory.size)
    }
}
