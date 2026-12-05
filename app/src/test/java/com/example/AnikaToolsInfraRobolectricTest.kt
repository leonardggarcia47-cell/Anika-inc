package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AgentBlueprintUiState
import com.example.bridge.AiAgentBlueprint
import com.example.bridge.AnikaAgentArchitectClient
import com.example.bridge.AnikaInfraTemplateExporter
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.EngineeringExportTarget
import com.example.bridge.HardwareBuildPhase
import com.example.bridge.HardwareNodeSpec
import com.example.bridge.HardwarePartStatus
import com.example.bridge.InfraLabSection
import com.example.bridge.PipelineStage
import com.example.bridge.SoftwareBuildJob
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.screens.AnikaToolsInfraScreen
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
class AnikaToolsInfraRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()

    private fun createTrackedViewModel(
        agentClient: AnikaAgentArchitectClient? = null,
    ): AnikaViewModel {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val factory = if (agentClient != null) {
            AnikaViewModel.Factory(repository = repository, agentArchitectClient = agentClient)
        } else {
            AnikaViewModel.Factory(repository = repository)
        }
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
            Thread.sleep(30)
        }
        database.close()
    }

    @Test
    fun infraStateDefaults_andTemplateExporter_areConsistent() {
        val state = AnikaToolsInfraUiState()
        assertEquals(10, state.agentTools.size)
        assertTrue(state.agentTools.any { it.id == "tool_base_wallet_telemetry" })
        assertTrue(state.agentTools.any { it.id == "tool_harmonic_wav_exporter" })
        assertTrue(state.agentTools.any { it.id == "tool_suno_release_auditor" })
        assertTrue(state.agentTools.any { it.id == "tool_mp3_to_wav_converter" })
        assertEquals(6, state.agentSkills.size)
        assertTrue(state.agentSkills.any { it.id == "skill_audio_mp3_wav_pipeline" })
        assertTrue(state.agentSkills.any { it.id == "skill_multidomain_build_validation" })
        assertEquals(3, state.buildJobs.size)
        assertEquals(4, state.hardwareNodes.size)
        assertNotNull(state.selectedHardwareNode)
        assertTrue(state.hostTelemetry.cpuCores >= 1)

        val audioNode = state.hardwareNodes.first { it.id == "hw_audio_dsp_01" }
        assertEquals(206.5, audioNode.totalBomCostUsd, 0.01)
        assertEquals(6.7, audioNode.peakPowerWatts, 0.01)
        assertEquals(3, audioNode.verifiedPartCount)
        assertEquals(60, audioNode.readinessPercent)

        EngineeringExportTarget.entries.forEach { target ->
            val generated = AnikaInfraTemplateExporter.generateTemplate(
                target = target,
                selectedHardware = audioNode,
                activeJob = state.buildJobs.first(),
            )
            assertTrue("Expected non-empty template for $target", generated.isNotBlank())
        }
        assertTrue(
            AnikaInfraTemplateExporter.generateTemplate(
                EngineeringExportTarget.FIREBASE_AI_AGENT,
                audioNode,
                state.buildJobs.first(),
            ).contains("gemini-4-hydrogen"),
        )
        assertTrue(
            AnikaInfraTemplateExporter.generateTemplate(
                EngineeringExportTarget.HARDWARE_FIRMWARE_PINOUT,
                audioNode,
                state.buildJobs.first(),
            ).contains("ANIKA-AUDIO-DSP-01"),
        )
    }

    @Test
    fun softwareEngineeringPipeline_enforcesApprovalGateBeforeStage6() {
        val vm = createTrackedViewModel()
        val initialCount = vm.toolsInfraState.value.buildJobs.size

        vm.createSoftwareBuildJob("Base Settlement SDK v3", "Android Kotlin / Compose M3")
        val jobsAfterCreate = vm.toolsInfraState.value.buildJobs
        assertEquals(initialCount + 1, jobsAfterCreate.size)
        val createdJob = jobsAfterCreate.first()
        assertEquals(PipelineStage.SPEC_ARCHITECTURE, createdJob.currentStage)
        assertFalse(createdJob.isOperatorApproved)

        // Advance stages 1 -> 2 -> 3 -> 4 -> 5
        repeat(4) { vm.advanceSoftwareBuildJob(createdJob.id) }
        val atGate = vm.toolsInfraState.value.buildJobs.first { it.id == createdJob.id }
        assertEquals(PipelineStage.APPROVAL_GATE, atGate.currentStage)

        // Attempting to advance past Stage 5 without approval must block cleanly
        vm.advanceSoftwareBuildJob(createdJob.id)
        val stillAtGate = vm.toolsInfraState.value.buildJobs.first { it.id == createdJob.id }
        assertEquals(PipelineStage.APPROVAL_GATE, stillAtGate.currentStage)
        assertTrue(vm.toolsInfraState.value.statusBanner.orEmpty().contains("Approval Gate locked"))

        // Sign Approval Gate and advance through Stage 6 & 7
        vm.approveSoftwareJobGate(createdJob.id)
        val approved = vm.toolsInfraState.value.buildJobs.first { it.id == createdJob.id }
        assertTrue(approved.isOperatorApproved)
        assertTrue(approved.approvedBy.orEmpty().contains("Leonard Garcia"))

        vm.advanceSoftwareBuildJob(createdJob.id)
        assertEquals(
            PipelineStage.ARTIFACT_PACKAGE,
            vm.toolsInfraState.value.buildJobs.first { it.id == createdJob.id }.currentStage,
        )
        vm.advanceSoftwareBuildJob(createdJob.id)
        assertEquals(
            PipelineStage.GATEWAY_PROMOTION,
            vm.toolsInfraState.value.buildJobs.first { it.id == createdJob.id }.currentStage,
        )
    }

    @Test
    fun hardwareBuildInfra_cyclesBomParts_addsNodeAndStagesToMarketplace() {
        val vm = createTrackedViewModel()
        val nodeId = "hw_audio_dsp_01"

        // Cycle a NEEDED part -> ORDERED -> IN_STOCK
        vm.cycleHardwareBomPartStatus(nodeId, "bom_encl")
        assertEquals(
            HardwarePartStatus.ORDERED,
            vm.toolsInfraState.value.selectedHardwareNode!!.bomParts.first { it.id == "bom_encl" }.status,
        )
        vm.cycleHardwareBomPartStatus(nodeId, "bom_encl")
        assertEquals(
            HardwarePartStatus.IN_STOCK,
            vm.toolsInfraState.value.selectedHardwareNode!!.bomParts.first { it.id == "bom_encl" }.status,
        )

        // Add BOM part and check totals update
        vm.addHardwareBomPart(nodeId, "OLED Studio Meter", "Display", 19.50, 0.3)
        val updatedNode = vm.toolsInfraState.value.selectedHardwareNode!!
        assertEquals(6, updatedNode.bomParts.size)
        assertEquals(226.0, updatedNode.totalBomCostUsd, 0.01)

        // Advance phase DVT -> PVT -> PRODUCTION
        vm.advanceHardwarePhase(nodeId)
        assertEquals(HardwareBuildPhase.PVT, vm.toolsInfraState.value.selectedHardwareNode!!.phase)

        // Stage hardware node to Marketplace & IP Vault
        vm.stageHardwareNodeToMarketplace(vm.toolsInfraState.value.selectedHardwareNode!!)
        val hwProduct = vm.marketplaceState.value.postedProducts.first()
        assertEquals("HARDWARE", hwProduct.item.category)
        assertTrue(hwProduct.item.title.contains("ANIKA-AUDIO-DSP-01"))
        assertTrue(hwProduct.isStagedInIpLedger)

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking {
                database.verifiedAssetDao().observeAllVerifiedAssets().first()
                    .any { it.title.contains("ANIKA-AUDIO-DSP-01") && it.statusBadge == "MARKET IP" }
            }
        }

        // Add custom hardware node & refresh host telemetry
        vm.addCustomHardwareNode("Studio DMX Hub", "RP2040", "Lighting Control", "DMX512 • USB-C")
        assertEquals(5, vm.toolsInfraState.value.hardwareNodes.size)
        assertTrue(vm.toolsInfraState.value.selectedHardwareNode!!.codeName.startsWith("ANIKA-HW-"))
        vm.refreshHostHardwareTelemetry()
        assertTrue(vm.toolsInfraState.value.statusBanner.orEmpty().contains("Probed host"))
    }

    @Test
    fun aiAgentArchitect_streamsBlueprint_injectsToHub_andPropagatesErrorsHonestly() {
        var shouldFail = false
        val partialSnapshots = mutableListOf<String>()
        val fakeClient = object : AnikaAgentArchitectClient {
            override suspend fun generateAgentBlueprintStream(
                objective: String,
                activeHardware: HardwareNodeSpec?,
                activeJob: SoftwareBuildJob?,
                onPartialJson: (String) -> Unit,
            ): Result<AiAgentBlueprint> {
                if (shouldFail) {
                    return Result.failure(IllegalStateException("App Check attestation unavailable offline"))
                }
                val chunk = """{"blueprintTitle":"Anika 432Hz Full-Stack Forge"}"""
                partialSnapshots.add(chunk)
                onPartialJson(chunk)
                return Result.success(
                    AiAgentBlueprint(
                        blueprintTitle = "Anika 432Hz Full-Stack Forge",
                        modelUsed = "gemini-4-hydrogen",
                        agentTopology = "Routes Firebase.ai blueprint specs through Pipeline Orchestrator and Named Approval Gate.",
                        selectedToolBindings = listOf("Pipeline Orchestrator", "Gemini Firebase.ai Adapter"),
                        softwareArtifacts = listOf("AnikaToolsInfraEngine.kt", "AnikaToolsInfraScreen.kt"),
                        hardwareBomTargets = listOf("ANIKA-AUDIO-DSP-01 (I2S 24-bit DAC)"),
                        approvalGateRequirements = listOf("Leonard Garcia sign-off prior to Stage 6 packaging"),
                        verificationCommands = listOf("gradle :app:testDebugUnitTest"),
                        generatedAtUtc = "2026-12-03T12:00:00Z",
                    ),
                )
            }
        }

        val vm = createTrackedViewModel(agentClient = fakeClient)

        // 1. Success path + Hub injection
        vm.generateAgentArchitectureBlueprint("Build Audio DSP + Agent CI")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.toolsInfraState.value.agentBlueprintState is AgentBlueprintUiState.Success
        }
        val successState = vm.toolsInfraState.value.agentBlueprintState as AgentBlueprintUiState.Success
        assertEquals("Anika 432Hz Full-Stack Forge", successState.blueprint.blueprintTitle)
        assertEquals(1, partialSnapshots.size)

        vm.injectAgentBlueprintToHub(successState.blueprint)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking {
                database.creatorLinkDao().getAllLinksOnce()
                    .any { it.badge == "AGENT" && it.title.contains("Anika 432Hz Full-Stack Forge") }
            }
        }

        // 2. Toggle tool + run all 5 executable skills
        vm.toggleAgentToolBinding("tool_pipeline_orchestrator")
        assertFalse(vm.toolsInfraState.value.agentTools.first { it.id == "tool_pipeline_orchestrator" }.isEnabled)
        vm.toolsInfraState.value.agentSkills.forEach { skill ->
            vm.runAgentExecutableSkill(skill.id)
        }
        assertTrue(vm.toolsInfraState.value.agentSkills.all { !it.lastExecutionOutput.isNullOrBlank() })
        val multiDomainOutput = vm.toolsInfraState.value.agentSkills
            .first { it.id == "skill_multidomain_build_validation" }
            .lastExecutionOutput.orEmpty()
        assertTrue(multiDomainOutput.contains("MULTI-DOMAIN BUILD VALIDATION"))
        assertTrue(multiDomainOutput.contains("Base 8453 Telemetry"))

        // 3. Honest error propagation
        shouldFail = true
        vm.generateAgentArchitectureBlueprint("Retry while offline")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.toolsInfraState.value.agentBlueprintState is AgentBlueprintUiState.Error
        }
        val errState = vm.toolsInfraState.value.agentBlueprintState as AgentBlueprintUiState.Error
        assertTrue(errState.message.contains("App Check attestation unavailable offline"))
    }

    @Test
    fun anikaToolsInfraScreen_rendersAllThreeSectionsAndInteractions() {
        val stateHolder = mutableStateOf(AnikaToolsInfraUiState())
        var generatedCalled = false
        var stagedMarketCalled = false
        var queuedJobTitle: String? = null

        composeRule.setContent {
            AnikaTheme {
                AnikaToolsInfraScreen(
                    state = stateHolder.value,
                    onSelectSection = { sec ->
                        stateHolder.value = stateHolder.value.copy(activeSection = sec)
                    },
                    onGenerateAgentBlueprint = { generatedCalled = true },
                    onRunAgentSkill = { skillId ->
                        stateHolder.value = stateHolder.value.copy(
                            agentSkills = stateHolder.value.agentSkills.map {
                                if (it.id == skillId) it.copy(lastExecutionOutput = "Verified $skillId") else it
                            },
                        )
                    },
                    onCreateBuildJob = { title, stack ->
                        queuedJobTitle = "$title [$stack]"
                    },
                    onSelectExportTarget = { target ->
                        stateHolder.value = stateHolder.value.copy(selectedExportTarget = target)
                    },
                    onStageHardwareToMarketplace = { stagedMarketCalled = true },
                )
            }
        }

        // 1. AI Agents tab
        composeRule.onNodeWithTag("anika_infra_header_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_agent_architect_card").assertIsDisplayed()
        composeRule.onNodeWithTag("run_agent_architect_btn").performClick()
        assertTrue(generatedCalled)

        composeRule.onNodeWithTag("anika_tools_infra_screen")
            .performScrollToNode(hasTestTag("run_skill_skill_release_readiness"))
        composeRule.onNodeWithTag("run_skill_skill_release_readiness").performClick()
        composeRule.onNodeWithTag("skill_output_skill_release_readiness").assertIsDisplayed()

        // 2. Software Eng tab
        composeRule.onNodeWithTag("anika_tools_infra_screen")
            .performScrollToNode(hasTestTag("anika_infra_header_card"))
        composeRule.onNodeWithTag("infra_tab_SOFTWARE_ENG").performClick()
        composeRule.onNodeWithTag("new_job_title_input").performTextInput("Gateway CI Sync")
        composeRule.onNodeWithTag("create_build_job_btn").performClick()
        assertTrue(queuedJobTitle.orEmpty().startsWith("Gateway CI Sync"))

        composeRule.onNodeWithTag("anika_tools_infra_screen")
            .performScrollToNode(hasTestTag("infra_template_exporter_card"))
        composeRule.onNodeWithTag("export_target_HARDWARE_FIRMWARE_PINOUT").performClick()
        composeRule.onNodeWithText("Copy MCU Firmware Spec").assertIsDisplayed()

        // 3. Hardware Build tab
        composeRule.onNodeWithTag("anika_tools_infra_screen")
            .performScrollToNode(hasTestTag("anika_infra_header_card"))
        composeRule.onNodeWithTag("infra_tab_HARDWARE_BUILD").performClick()
        composeRule.onNodeWithTag("host_hw_telemetry_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hw_workbench_hw_audio_dsp_01").assertIsDisplayed()
        composeRule.onNodeWithTag("stage_hw_marketplace_btn").performClick()
        assertTrue(stagedMarketCalled)
    }
}
