package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.musev6.MuseArchitectureGeneratorClient
import com.example.musev6.MuseCommandCenterTab
import com.example.musev6.MuseEventType
import com.example.musev6.MuseExecutionLifecycle
import com.example.musev6.MuseGeneratedArchitectureBlueprint
import com.example.musev6.MuseImplementationStatus
import com.example.musev6.MuseV6CommandCenterUiState
import com.example.musev6.MuseWorkspaceInventorySnapshot
import com.example.musev6.MuseWorkflowStage
import com.example.ui.AnikaViewModel
import com.example.ui.screens.MuseV6CommandCenterScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.flow.first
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
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class MuseV6ArchitectureRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()

    private class FakeMuseArchitectureGeneratorClient(
        private val shouldFail: Boolean = false,
    ) : MuseArchitectureGeneratorClient {
        override suspend fun generateArchitectureBlueprint(
            objective: String,
            inventory: MuseWorkspaceInventorySnapshot,
            correlationId: String,
            onStreamingPreview: (String) -> Unit,
        ): Result<MuseGeneratedArchitectureBlueprint> {
            onStreamingPreview("""{"title":"Synthesizing Meta Muse v6 Blueprint..."}""")
            if (shouldFail) {
                return Result.failure(IllegalStateException("Simulated Gemini offline error"))
            }
            return Result.success(
                MuseGeneratedArchitectureBlueprint(
                    blueprintId = "arch-test-01",
                    correlationId = correlationId,
                    title = "Anika v6 Royalty & Data Fabric Architecture",
                    modelUsed = "gemini-4-hydrogen",
                    executiveSummary = "Synthesized blueprint grounded in ${inventory.totalV6Tools} v6 tools and ${inventory.verifiedAssetsCount} Room assets.",
                    intelligenceLayersUsed = listOf("Multi-Model Intelligence", "Graph Intelligence", "Self-Evaluation & QC"),
                    assignedAgents = listOf("Product Architect Agent", "Data Reconciliation Agent", "Security Reviewer Agent"),
                    registeredToolIds = listOf("muse.architecture.generator", "anika.data.reconciler", "muse.result.evaluator"),
                    newToolSchemaDraftJson = """{"toolId":"anika.data.reconciler","requiredPermission":"READ","autoMerge":false}""",
                    dataFabricGovernanceRule = "NEVER_AUTO_MERGE_CONFLICTS across Room v11, Firestore, and Base 8453.",
                    tenStageWorkflowPlan = listOf(
                        "Stage 1 Research: Audit Room v11 + Base 8453 schemas",
                        "Stage 8 Approval: Require Leonard Garcia sign-off",
                    ),
                    approvalGateRequirements = listOf("Stage 8 operator approval mandatory before deployment"),
                    truthfulnessAndStatusAudit = "PostgreSQL/Temporal backend remains PLANNED; Room v11 SQLite & Base 8453 telemetry are IMPLEMENTED.",
                    readinessStatus = MuseImplementationStatus.IMPLEMENTED,
                    generatedAtUtc = "2026-12-05T11:00:00Z",
                ),
            )
        }
    }

    private fun createTrackedViewModel(
        archClient: MuseArchitectureGeneratorClient = FakeMuseArchitectureGeneratorClient(),
    ): AnikaViewModel {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val factory = AnikaViewModel.Factory(
            repository = repository,
            museV6ArchitectureClient = archClient,
        )
        return ViewModelProvider(store, factory)[AnikaViewModel::class.java]
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
        )
        runBlocking { repository.ensureSeeded() }
    }

    @After
    fun tearDown() {
        viewModelStores.forEach { it.clear() }
        viewModelStores.clear()
        repeat(3) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        database.close()
    }

    @Test
    fun truthfulDefaults_cover6Layers_11Agents_20Sections_andHonestStatuses() {
        val state = MuseV6CommandCenterUiState()
        assertEquals(6, state.intelligenceLayers.size)
        assertEquals(11, state.engineeringAgents.size)
        assertEquals(20, state.commandCenterSections.size)
        assertTrue(state.toolRegistry.any { it.toolId == "muse.architecture.generator" })

        val releaseMgr = state.toolRegistry.first { it.toolId == "muse.release.manager" }
        assertTrue(MuseImplementationStatus.PLANNED in releaseMgr.statuses)
        assertFalse(MuseImplementationStatus.VERIFIED in releaseMgr.statuses)
        assertTrue(releaseMgr.approvalRequired)

        val pgConnector = state.dataFabricConnectors.first { it.id == "conn_postgres_temporal" }
        assertTrue(MuseImplementationStatus.PLANNED in pgConnector.statuses)
        assertTrue(MuseImplementationStatus.UNCONNECTED in pgConnector.statuses)
        assertTrue(state.dataFabricConnectors.all { it.conflictPolicy == "NEVER_AUTO_MERGE_CONFLICTS" })
    }

    @Test
    fun runMuseArchitectureGenerator_generatesBlueprint_andPersistsRoomAudit() = runBlocking {
        val vm = createTrackedViewModel(FakeMuseArchitectureGeneratorClient())
        vm.runMuseArchitectureGenerator("Audit Anika Meta Muse v6 architecture")

        repeat(4) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(30)
        }

        val state = vm.museV6State.value
        assertFalse(state.isGeneratingArchitecture)
        assertNotNull(state.activeBlueprint)
        assertEquals("Anika v6 Royalty & Data Fabric Architecture", state.activeBlueprint?.title)
        assertTrue(state.eventLog.any { it.eventType == MuseEventType.EXECUTION_COMPLETED && it.toolId == "muse.architecture.generator" })

        val ledger = repository.ledgerEntriesFlow.first()
        assertTrue(ledger.any { it.category == "MUSE_V6_ARCHITECTURE" && it.sourceNode == "muse.architecture.generator" })
    }

    @Test
    fun runMuseArchitectureGenerator_failureSurfacesErrorAndLogsFailedEvent() {
        val vm = createTrackedViewModel(FakeMuseArchitectureGeneratorClient(shouldFail = true))
        vm.runMuseArchitectureGenerator("Trigger failure")

        repeat(4) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(30)
        }

        val state = vm.museV6State.value
        assertFalse(state.isGeneratingArchitecture)
        assertEquals("Simulated Gemini offline error", state.generationError)
        assertTrue(state.eventLog.any { it.eventType == MuseEventType.EXECUTION_FAILED && it.toolId == "muse.architecture.generator" })
    }

    @Test
    fun approvalGate_andNonExecutableToolHonesty_areEnforced() {
        val vm = createTrackedViewModel()

        // 1. Restricted tool without prior approval triggers Approval Gate
        vm.executeMuseV6Tool("muse.release.manager")
        val afterGate = vm.museV6State.value
        assertEquals(1, afterGate.pendingApprovals.size)
        assertFalse(afterGate.pendingApprovals.first().isApproved)
        assertTrue(afterGate.eventLog.any { it.eventType == MuseEventType.APPROVAL_REQUESTED && it.toolId == "muse.release.manager" })

        // 2. Approve gate, then execute -> must still honestly report PLANNED/UNCONNECTED rather than claiming deployment
        val approvalId = afterGate.pendingApprovals.first().approvalId
        vm.approveMuseV6Gate(approvalId)
        vm.executeMuseV6Tool("muse.release.manager")

        val afterApprovedRun = vm.museV6State.value
        val releaseTool = afterApprovedRun.toolRegistry.first { it.toolId == "muse.release.manager" }
        assertEquals(MuseExecutionLifecycle.FAILED, releaseTool.lastLifecycle)
        assertTrue(releaseTool.lastRunSummary.orEmpty().contains("PLANNED"))

        // 3. Deterministic local QC tool executes cleanly
        vm.executeMuseV6Tool("muse.result.evaluator")
        val evalTool = vm.museV6State.value.toolRegistry.first { it.toolId == "muse.result.evaluator" }
        assertEquals(MuseExecutionLifecycle.VERIFIED, evalTool.lastLifecycle)
        assertTrue(evalTool.lastRunSummary.orEmpty().contains("Self-Evaluation QC PASS"))
    }

    @Test
    fun tenStagePipeline_blocksStage9UntilStage8OperatorApproved() {
        val vm = createTrackedViewModel()
        val jobId = "mv6-job-audio-02"

        // Job starts at Stage 8 APPROVAL unapproved
        assertEquals(MuseWorkflowStage.APPROVAL, vm.museV6State.value.pipelineJobs.first { it.jobId == jobId }.currentStage)
        vm.advanceMuseV6PipelineJob(jobId)

        // Still blocked at Stage 8 and SECURITY_ALERT logged
        assertEquals(MuseWorkflowStage.APPROVAL, vm.museV6State.value.pipelineJobs.first { it.jobId == jobId }.currentStage)
        assertTrue(vm.museV6State.value.eventLog.any { it.eventType == MuseEventType.SECURITY_ALERT })

        // Grant Leonard Garcia Stage 8 approval -> advance to Deployment & Verification
        vm.approveMuseV6PipelineGate(jobId)
        vm.advanceMuseV6PipelineJob(jobId)
        assertEquals(MuseWorkflowStage.DEPLOYMENT, vm.museV6State.value.pipelineJobs.first { it.jobId == jobId }.currentStage)
        vm.advanceMuseV6PipelineJob(jobId)
        assertEquals(MuseWorkflowStage.VERIFICATION, vm.museV6State.value.pipelineJobs.first { it.jobId == jobId }.currentStage)
    }

    @Test
    fun museV6CommandCenterScreen_rendersTabsAndRunsArchitectureGenerator() {
        val vm = createTrackedViewModel(FakeMuseArchitectureGeneratorClient())
        var navigatedRoute: String? = null

        composeRule.setContent {
            val state by vm.museV6State.collectAsState()
            AnikaTheme {
                MuseV6CommandCenterScreen(
                    state = state,
                    onSelectTab = vm::selectMuseV6Tab,
                    onUpdateObjective = vm::updateMuseV6Objective,
                    onRunArchitectureGenerator = vm::runMuseArchitectureGenerator,
                    onDismissError = vm::dismissMuseV6Error,
                    onExecuteTool = { vm.executeMuseV6Tool(it) },
                    onToggleToolEnabled = vm::toggleMuseV6ToolEnabled,
                    onFilterToolStatus = vm::filterMuseV6ToolsByStatus,
                    onUpdateToolSearch = vm::updateMuseV6ToolSearch,
                    onApproveGate = vm::approveMuseV6Gate,
                    onCreatePipelineJob = vm::createMuseV6PipelineJob,
                    onApprovePipelineGate = vm::approveMuseV6PipelineGate,
                    onAdvancePipelineJob = vm::advanceMuseV6PipelineJob,
                    onNavigateRoute = { navigatedRoute = it },
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("muse_v6_header_card").assertIsDisplayed()
        composeRule.onNodeWithTag("muse_v6_run_architect_btn").performClick()
        repeat(4) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(30)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muse_v6_blueprint_card").assertIsDisplayed()
        composeRule.onNodeWithText("Anika v6 Royalty & Data Fabric Architecture").assertIsDisplayed()

        // Switch to Command 2.0 (20 sections) and open Section 12 (Community Transparency)
        composeRule.onNodeWithTag("muse_v6_tab_command_20").performClick()
        composeRule.onNodeWithTag("muse_v6_command_center_list")
            .performScrollToNode(hasTestTag("muse_v6_section_12"))
        composeRule.onNodeWithTag("muse_v6_open_section_12").performClick()
        assertEquals("community_transparency", navigatedRoute)

        // Switch to Tools & 11 Agents and execute deterministic Self-Eval QC tool
        composeRule.onNodeWithTag("muse_v6_tab_tools_factory").performClick()
        composeRule.onNodeWithTag("muse_v6_command_center_list")
            .performScrollToNode(hasTestTag("muse_v6_exec_tool_muse.result.evaluator"))
        composeRule.onNodeWithTag("muse_v6_exec_tool_muse.result.evaluator").performClick()
        composeRule.waitForIdle()
        assertEquals(
            MuseExecutionLifecycle.VERIFIED,
            vm.museV6State.value.toolRegistry.first { it.toolId == "muse.result.evaluator" }.lastLifecycle,
        )
    }
}
