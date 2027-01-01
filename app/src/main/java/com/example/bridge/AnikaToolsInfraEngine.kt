package com.example.bridge

import android.os.Build
import android.util.Log
import com.example.data.model.AnikaSeedData
import com.example.wallet.BaseWalletAuditSnapshot
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val INFRA_TAG = "AnikaToolsInfra"
private const val INFRA_PRIMARY_TIMEOUT_MS = 25_000L
private const val INFRA_FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class InfraLabSection(val label: String) {
    AI_AGENTS("AI Agents"),
    SOFTWARE_ENG("Software Eng"),
    HARDWARE_BUILD("Hardware Build"),
}

data class AgentToolBinding(
    val id: String,
    val name: String,
    val role: String,
    val permissionTier: String, // READ, SAFE_BUILD, APPROVAL_GATED
    val endpointOrModule: String,
    val isEnabled: Boolean = true,
    val lastRunSummary: String = "Ready",
)

data class AgentExecutableSkill(
    val id: String,
    val name: String,
    val description: String,
    val requiredTools: List<String>,
    val lastExecutionOutput: String? = null,
)

data class AiAgentBlueprint(
    val blueprintTitle: String,
    val modelUsed: String,
    val agentTopology: String,
    val selectedToolBindings: List<String>,
    val softwareArtifacts: List<String>,
    val hardwareBomTargets: List<String>,
    val approvalGateRequirements: List<String>,
    val verificationCommands: List<String>,
    val generatedAtUtc: String,
)

sealed interface AgentBlueprintUiState {
    data object Idle : AgentBlueprintUiState
    data class Streaming(val rawPartialJson: String) : AgentBlueprintUiState
    data class Success(val blueprint: AiAgentBlueprint) : AgentBlueprintUiState
    data class Error(val message: String) : AgentBlueprintUiState
}

enum class PipelineStage(val stepNumber: Int, val label: String) {
    SPEC_ARCHITECTURE(1, "1. Spec & Arch"),
    SOURCE_MODULES(2, "2. Source Modules"),
    STATIC_AUDIT(3, "3. Policy & Schema"),
    AUTOMATED_TESTS(4, "4. Automated Tests"),
    APPROVAL_GATE(5, "5. Approval Gate"),
    ARTIFACT_PACKAGE(6, "6. Artifact Package"),
    GATEWAY_PROMOTION(7, "7. Gateway Release"),
}

data class SoftwareBuildJob(
    val id: String,
    val title: String,
    val targetStack: String, // Android Compose, Cloud Run Bridge, Base Solidity, Python Trading
    val currentStage: PipelineStage = PipelineStage.SPEC_ARCHITECTURE,
    val isOperatorApproved: Boolean = false,
    val approvedBy: String? = null,
    val eventHistory: List<String> = emptyList(),
    val updatedAtUtc: String,
) {
    val progressFraction: Float
        get() = currentStage.stepNumber / PipelineStage.entries.size.toFloat()
}

enum class HardwarePartStatus(val label: String) {
    NEEDED("Needed"),
    ORDERED("Ordered"),
    IN_STOCK("In Stock"),
    BENCH_VERIFIED("Verified"),
}

enum class HardwareBuildPhase(val label: String) {
    EVT("EVT • Bring-up"),
    DVT("DVT • Validation"),
    PVT("PVT • Pilot"),
    PRODUCTION("PROD • Release"),
}

data class HardwareBomPart(
    val id: String,
    val name: String,
    val subsystem: String,
    val unitCostUsd: Double,
    val powerDrawWatts: Double,
    val status: HardwarePartStatus = HardwarePartStatus.NEEDED,
)

data class HardwareNodeSpec(
    val id: String,
    val codeName: String,
    val title: String,
    val targetDomain: String,
    val mcuOrCompute: String,
    val busInterfaces: String,
    val firmwareTarget: String,
    val phase: HardwareBuildPhase = HardwareBuildPhase.EVT,
    val bomParts: List<HardwareBomPart>,
    val lastBenchmarkNote: String,
) {
    val totalBomCostUsd: Double
        get() = bomParts.sumOf { it.unitCostUsd }

    val peakPowerWatts: Double
        get() = bomParts.sumOf { it.powerDrawWatts }

    val verifiedPartCount: Int
        get() = bomParts.count {
            it.status == HardwarePartStatus.IN_STOCK || it.status == HardwarePartStatus.BENCH_VERIFIED
        }

    val readinessPercent: Int
        get() = if (bomParts.isEmpty()) 0 else ((verifiedPartCount * 100) / bomParts.size)
}

data class DeviceHardwareTelemetry(
    val manufacturer: String,
    val model: String,
    val board: String,
    val hardwareAbi: String,
    val cpuCores: Int,
    val maxJvmHeapMb: Long,
    val androidSdkInt: Int,
    val capturedAtUtc: String,
) {
    companion object {
        fun captureFromHost(): DeviceHardwareTelemetry {
            val abis = runCatching { Build.SUPPORTED_ABIS?.joinToString(", ") }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: "arm64-v8a"
            val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
            return DeviceHardwareTelemetry(
                manufacturer = Build.MANUFACTURER ?: "Android",
                model = Build.MODEL ?: "Host Device",
                board = Build.BOARD ?: "unknown",
                hardwareAbi = abis,
                cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                maxJvmHeapMb = maxHeapMb,
                androidSdkInt = Build.VERSION.SDK_INT,
                capturedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            )
        }
    }
}

enum class EngineeringExportTarget(val label: String) {
    FIREBASE_AI_AGENT("Firebase.ai Agent"),
    GITHUB_ACTIONS_CI("GitHub CI YAML"),
    HARDWARE_FIRMWARE_PINOUT("MCU Firmware Spec"),
    CLOUD_RUN_DOCKER("Cloud Run Dockerfile"),
}

data class AnikaToolsInfraUiState(
    val activeSection: InfraLabSection = InfraLabSection.AI_AGENTS,
    val agentObjectiveInput: String = DEFAULT_AGENT_OBJECTIVE,
    val agentBlueprintState: AgentBlueprintUiState = AgentBlueprintUiState.Idle,
    val agentTools: List<AgentToolBinding> = defaultAgentTools(),
    val agentSkills: List<AgentExecutableSkill> = defaultAgentSkills(),
    val buildJobs: List<SoftwareBuildJob> = defaultBuildJobs(),
    val hardwareNodes: List<HardwareNodeSpec> = defaultHardwareNodes(),
    val selectedHardwareNodeId: String = "hw_audio_dsp_01",
    val hostTelemetry: DeviceHardwareTelemetry = DeviceHardwareTelemetry.captureFromHost(),
    val selectedExportTarget: EngineeringExportTarget = EngineeringExportTarget.FIREBASE_AI_AGENT,
    val baseAuditAddressInput: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val isAuditingBaseWallet: Boolean = false,
    val baseWalletAuditSnapshot: BaseWalletAuditSnapshot? = null,
    val baseWalletAuditError: String? = null,
    val statusBanner: String? = null,
) {
    val selectedHardwareNode: HardwareNodeSpec?
        get() = hardwareNodes.firstOrNull { it.id == selectedHardwareNodeId } ?: hardwareNodes.firstOrNull()

    companion object {
        const val DEFAULT_AGENT_OBJECTIVE =
            "Orchestrate Anika Inc AI agent tool routing, 7-stage Android/Cloud Run CI/CD release gating, and 432 Hz studio DSP + Base validator hardware node provisioning."

        val AGENT_PRESETS: List<Pair<String, String>> = listOf(
            "Full Stack Agents + HW" to DEFAULT_AGENT_OBJECTIVE,
            "432 Hz Studio Synth Node" to "Design an ARM Cortex-M7 + I2S 24-bit audio DSP hardware build with 92 BPM clock sync, firmware OTA gate, and Sound Lab telemetry bridge.",
            "7-Stage Release Pipeline" to "Architect an approval-gated 7-stage CI/CD pipeline connecting Robolectric unit verification, Firebase App Check, and Cloud Run gateway rollout.",
            "Edge Telemetry + Base RWA" to "Specify an OBD-II CAN-bus + GNSS hardware attestation module syncing Bellevue automotive telemetry to Anika Room storage and Base 8453 proof logs.",
        )

        fun defaultAgentTools(): List<AgentToolBinding> = listOf(
            AgentToolBinding(
                id = "tool_pipeline_orchestrator",
                name = "Pipeline Orchestrator",
                role = "Controls the 7 Anika software & hardware build stages",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "POST /v1/jobs/{id}/advance",
            ),
            AgentToolBinding(
                id = "tool_job_store",
                name = "Persistent Job Store",
                role = "Saves build jobs, BOM revisions, and stage audit logs",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "Room v8 + GET/POST /v1/jobs",
            ),
            AgentToolBinding(
                id = "tool_approval_gate",
                name = "Named Approval Gate",
                role = "Requires Leonard Garcia approval before Stage 6+ or publishing",
                permissionTier = "APPROVAL_GATED",
                endpointOrModule = "ApprovalToken(leonardg.base.eth)",
            ),
            AgentToolBinding(
                id = "tool_integration_registry",
                name = "Integration Registry",
                role = "Reports Firebase, Google Bridge, Facebook, and Base readiness",
                permissionTier = "READ",
                endpointOrModule = "GET /v1/connections",
            ),
            AgentToolBinding(
                id = "tool_gemini_adapter",
                name = "Gemini Firebase.ai Adapter",
                role = "gemini-4-hydrogen (LOW) + gemini-3.5-flash-lite failover via App Check",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "POST /v1/ai/gemini • Firebase.ai",
            ),
            AgentToolBinding(
                id = "tool_github_ci_hw",
                name = "GitHub CI & Hardware Probe",
                role = "Runs Robolectric + Gradle checks and validates BOM power/cost budgets",
                permissionTier = "READ",
                endpointOrModule = "gradle :app:testDebugUnitTest",
            ),
            AgentToolBinding(
                id = "tool_base_wallet_telemetry",
                name = "Base Wallet & Contract Telemetry",
                role = "Audits live ETH balance, nonce, and deployed bytecode across all 7 Anika contracts on Base 8453",
                permissionTier = "READ",
                endpointOrModule = "BaseWalletTelemetryTool.runFullWalletAndContractAudit()",
            ),
            AgentToolBinding(
                id = "tool_harmonic_wav_exporter",
                name = "432/528 Hz WAV Stem Exporter",
                role = "Renders 16-bit PCM mono master stems at 432/528 Hz and 92 BPM directly to device storage",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "HarmonicStemExporterTool.exportWavStem()",
            ),
            AgentToolBinding(
                id = "tool_suno_release_auditor",
                name = "Suno & DSP Release Auditor",
                role = "Validates vocal registers, 432/528 Hz specs, and RouteNote/JumpStr metadata via Firebase.ai",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "SunoCatalogAuditTool.auditTrackForRelease()",
            ),
            AgentToolBinding(
                id = "tool_suno_royalty_split_builder",
                name = "Suno @anikainc Royalty Split Builder",
                role = "Syncs live suno.com/@anikainc tracks, validates Master/PRO splits, and compiles Base 8453 Solidity & DDEX/CWR split sheets",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "SunoProfileAndRoyaltySplitEngine.buildSunoRoyaltySplitBuild()",
            ),
            AgentToolBinding(
                id = "tool_suno_auto_ip_converter",
                name = "Suno Auto Song-to-IP Creator Converter",
                role = "Automatically converts each Suno song into creator-owned IP (C2PA, UCC Art. 12 CER, USCO Form PA/SR disclosure & Base 8453 ERC-721/2981)",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "SunoAutoIpConverterEngine.syncAndAutoConvertCatalogToCreatorIp()",
            ),
            AgentToolBinding(
                id = "tool_cartoon_movie_studio_factory",
                name = "Anika Cartoon & Movie Video Factory",
                role = "Synthesizes 2D cartoon cel keyframes, renders H.264/AAC MP4 movies, and binds C2PA v2.1, USCO PA/SR & Base 8453 film IP",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "AnikaCartoonMovieStudioPipelineEngine.turnOutStudioMoviePackage()",
            ),
            AgentToolBinding(
                id = "tool_studio_build_connections_write_perms",
                name = "Studio Build Connections & Write Permissions",
                role = "Manages explicit scoped studio write permissions and probes/wires Cartoon & Movie Studio build connections",
                permissionTier = "APPROVAL_GATED",
                endpointOrModule = "AnikaCartoonMovieStudioPipelineEngine.grantStudioWritePermission()",
            ),
            AgentToolBinding(
                id = "tool_mp3_to_wav_converter",
                name = "MP3-to-WAV Native Audio Engine",
                role = "MediaExtractor + MediaCodec streaming decoder with 16/24-bit PCM RIFF/WAV writer & SAF export",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "Mp3ToWavConversionEngine.convertSingleFile()",
            ),
            AgentToolBinding(
                id = "tool_base_wallet_codec_inspector",
                name = "Base Wallet Codec & Inspector",
                role = "Decompiles calldata, inspects Base 8453 smart contract bytecode, and validates EIP-1559 gas/blob fees",
                permissionTier = "READ",
                endpointOrModule = "BaseWalletToolsPanel • BaseMainnetRpcClient",
            ),
            AgentToolBinding(
                id = "tool_wav_master_dsp",
                name = "432/528 Hz Master DSP Engine",
                role = "Applies 432 Hz Pythagorean retuning, true-peak limiter, and 16/24-bit RIFF/WAV mastering",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "AudioWavMasterDsp.masterAudioBuffer()",
            ),
            AgentToolBinding(
                id = "tool_video_production_maker",
                name = "Video Production Maker Engine",
                role = "Generates synchronized spectrum visualizers, 432 Hz waveform overlays, and MP4 video renders on device",
                permissionTier = "SAFE_BUILD",
                endpointOrModule = "VideoProductionMakerEngine.renderVideo()",
            ),
            AgentToolBinding(
                id = "tool_base_ip_token_analytics",
                name = "Base IP Token Analytics Engine",
                role = "Computes real-time \$ANIKA token price, liquidity depth, 24h volume, on-chain velocity, and feeds Recharts visualizers",
                permissionTier = "READ",
                endpointOrModule = "BaseIpTokenAnalyticsEngine • BaseMainnetRpcClient",
            ),
        )

        fun defaultAgentSkills(): List<AgentExecutableSkill> = listOf(
            AgentExecutableSkill(
                id = "skill_release_readiness",
                name = "Release Readiness Review",
                description = "Audits build jobs, approval gates, and App Check/Firebase readiness before packaging.",
                requiredTools = listOf("Pipeline Orchestrator", "Named Approval Gate", "GitHub CI & Hardware Probe"),
            ),
            AgentExecutableSkill(
                id = "skill_integration_diag",
                name = "Integration Diagnostics",
                description = "Checks AI Agent failover, Google Bridge boundaries, Marketplace sync, and Hardware BOM readiness.",
                requiredTools = listOf("Integration Registry", "Gemini Firebase.ai Adapter"),
            ),
            AgentExecutableSkill(
                id = "skill_agent_blueprint",
                name = "Agent Builder Blueprint",
                description = "Generates architecture milestones, BOM constraints, and Robolectric acceptance checks.",
                requiredTools = listOf("Gemini Firebase.ai Adapter", "Persistent Job Store"),
            ),
            AgentExecutableSkill(
                id = "skill_hardware_bom_audit",
                name = "Hardware BOM & Power Audit",
                description = "Validates USB-C PD thermal/power budgets and procurement readiness across all hardware nodes.",
                requiredTools = listOf("GitHub CI & Hardware Probe", "Persistent Job Store"),
            ),
            AgentExecutableSkill(
                id = "skill_multidomain_build_validation",
                name = "Multi-domain Build Validation",
                description = "Validates Base 8453 wallet/contract telemetry, Sound Lab 432/528 Hz WAV stem & Suno readiness, and 7-stage Approval Gates.",
                requiredTools = listOf(
                    "Base Wallet & Contract Telemetry",
                    "432/528 Hz WAV Stem Exporter",
                    "Suno & DSP Release Auditor",
                    "Pipeline Orchestrator",
                ),
            ),
            AgentExecutableSkill(
                id = "skill_audio_mp3_wav_pipeline",
                name = "MP3-to-WAV Mastering Audit",
                description = "Verifies local MediaCodec MP3 decoding, 16/24-bit RIFF/WAV integrity, Sound Lab conversion history, and Suno audit linkage.",
                requiredTools = listOf(
                    "MP3-to-WAV Native Audio Engine",
                    "432/528 Hz WAV Stem Exporter",
                    "Suno & DSP Release Auditor",
                ),
            ),
            AgentExecutableSkill(
                id = "skill_base_token_analytics",
                name = "Base IP Token & Velocity Analytics",
                description = "Analyzes on-chain Base 8453 \$ANIKA token liquidity, market cap, DEX pool depth, buy/sell ratios, and live transaction flows.",
                requiredTools = listOf(
                    "Base IP Token Analytics Engine",
                    "Base Wallet & Contract Telemetry",
                    "Base Wallet Codec & Inspector",
                ),
            ),
            AgentExecutableSkill(
                id = "skill_video_mastering",
                name = "Video Visualizer & Audio Production",
                description = "Compiles 432 Hz mastered audio stems into animated spectrum MP4 videos with verifiable on-chain metadata.",
                requiredTools = listOf(
                    "Video Production Maker Engine",
                    "432/528 Hz Master DSP Engine",
                    "MP3-to-WAV Native Audio Engine",
                ),
            ),
        )

        fun defaultBuildJobs(): List<SoftwareBuildJob> = listOf(
            SoftwareBuildJob(
                id = "job_anika_android_v86",
                title = "Anika Android Hub + Agent Forge (v86)",
                targetStack = "Android Kotlin / Compose M3",
                currentStage = PipelineStage.AUTOMATED_TESTS,
                isOperatorApproved = false,
                eventHistory = listOf(
                    "Stage 1 Spec verified against Room v8 + Material 3",
                    "Stage 2 Compose & ViewModel modules compiled cleanly",
                    "Stage 3 Play Creator Program & App Check verified",
                    "Stage 4 Robolectric suites ready for Approval Gate",
                ),
                updatedAtUtc = "2026-12-03 UTC",
            ),
            SoftwareBuildJob(
                id = "job_cloud_bridge_v2",
                title = "Google Technology Gateway & Cloud Run",
                targetStack = "Cloud Run / Vertex AI / Firestore",
                currentStage = PipelineStage.STATIC_AUDIT,
                isOperatorApproved = false,
                eventHistory = listOf(
                    "Stage 1 Zero-trust Firebase ID token spec complete",
                    "Stage 2 Server adapter syntax verified",
                    "Stage 3 Awaiting GCP deployment target confirmation",
                ),
                updatedAtUtc = "2026-12-03 UTC",
            ),
            SoftwareBuildJob(
                id = "job_audio_dsp_firmware",
                title = "432/528 Hz Harmonic DSP Firmware v1.4",
                targetStack = "Embedded C++ / ARM Cortex-M7",
                currentStage = PipelineStage.SOURCE_MODULES,
                isOperatorApproved = false,
                eventHistory = listOf(
                    "Stage 1 I2S 24-bit/192kHz DMA buffer spec locked",
                    "Stage 2 92 BPM PLL clock sync module staged",
                ),
                updatedAtUtc = "2026-12-03 UTC",
            ),
        )

        fun defaultHardwareNodes(): List<HardwareNodeSpec> = listOf(
            HardwareNodeSpec(
                id = "hw_audio_dsp_01",
                codeName = "ANIKA-AUDIO-DSP-01",
                title = "432/528 Hz Studio Harmonic Synth Node",
                targetDomain = "Garcia Sounds Audio Studio",
                mcuOrCompute = "ARM Cortex-M7 @ 600 MHz + Raspberry Pi CM4 Control",
                busInterfaces = "I2S 24-bit/192kHz DAC • USB-C PD 20W • MIDI TRS",
                firmwareTarget = "anika-dsp-432hz-v1.4.bin",
                phase = HardwareBuildPhase.DVT,
                bomParts = listOf(
                    HardwareBomPart("bom_cm4", "Compute Module CM4 (4GB/eMMC)", "Main Compute", 55.0, 4.5, HardwarePartStatus.BENCH_VERIFIED),
                    HardwareBomPart("bom_dac", "PCM5122 Low-Noise I2S Audio DAC HAT", "Audio Stage", 38.0, 1.2, HardwarePartStatus.IN_STOCK),
                    HardwareBomPart("bom_mcu", "Teensy 4.1 Cortex-M7 DSP Core", "Real-Time DSP", 31.5, 0.8, HardwarePartStatus.BENCH_VERIFIED),
                    HardwareBomPart("bom_tcxo", "Precision 24.576 MHz TCXO Clock", "432Hz PLL", 14.0, 0.2, HardwarePartStatus.ORDERED),
                    HardwareBomPart("bom_encl", "CNC Anodized Studio Enclosure", "Mechanical", 68.0, 0.0, HardwarePartStatus.NEEDED),
                ),
                lastBenchmarkNote = "THD+N measured @ -101 dB; 92 BPM PLL jitter < 18 ps.",
            ),
            HardwareNodeSpec(
                id = "hw_edge_ai_02",
                codeName = "ANIKA-EDGE-AI-02",
                title = "Autonomous Agent & Base Relay Edge Rig",
                targetDomain = "Anika Engineering Compute",
                mcuOrCompute = "Jetson Orin Nano 8GB + Hardware TPM 2.0",
                busInterfaces = "GbE RJ45 • PCIe NVMe • SPI TPM Key Isolation",
                firmwareTarget = "anika-edge-agent-2.1.img",
                phase = HardwareBuildPhase.EVT,
                bomParts = listOf(
                    HardwareBomPart("bom_orin", "Orin Nano 8GB Developer Carrier", "AI NPU Compute", 249.0, 15.0, HardwarePartStatus.IN_STOCK),
                    HardwareBomPart("bom_nvme", "1TB Industrial Gen4 NVMe SSD", "Local Telemetry", 89.0, 3.2, HardwarePartStatus.IN_STOCK),
                    HardwareBomPart("bom_tpm", "Infineon SLB9670 TPM 2.0 Module", "Hardware Isolation", 19.0, 0.3, HardwarePartStatus.ORDERED),
                    HardwareBomPart("bom_psu", "65W GaN Industrial DIN Supply", "Power Delivery", 34.0, 0.5, HardwarePartStatus.BENCH_VERIFIED),
                ),
                lastBenchmarkNote = "Zero private wallet keys stored on host; approval-gate signer isolated.",
            ),
            HardwareNodeSpec(
                id = "hw_reels_rig_03",
                codeName = "ANIKA-REELS-RIG-03",
                title = "9:16 Vertical Visual Worlds & Reels Rig",
                targetDomain = "Social & Video Production",
                mcuOrCompute = "ESP32-S3 BLE DMX Controller + 4K60 Capture Cage",
                busInterfaces = "USB-C 10Gbps • DMX512 Lighting • BLE Trigger",
                firmwareTarget = "anika-dmx-rig-v1.0.uf2",
                phase = HardwareBuildPhase.PVT,
                bomParts = listOf(
                    HardwareBomPart("bom_esp32", "ESP32-S3-WROOM Sync Controller", "Lighting & Cue", 12.0, 0.6, HardwarePartStatus.BENCH_VERIFIED),
                    HardwareBomPart("bom_cage", "Vertical 9:16 CNC Camera Cage", "Optics Mount", 74.0, 0.0, HardwarePartStatus.BENCH_VERIFIED),
                    HardwareBomPart("bom_led", "Bi-Color Studio LED Bar (DMX)", "Scene Lighting", 118.0, 24.0, HardwarePartStatus.IN_STOCK),
                ),
                lastBenchmarkNote = "Synced for 'bl w job' and Purple Monster 9:16 keyframe shoots.",
            ),
            HardwareNodeSpec(
                id = "hw_auto_obd_04",
                codeName = "ANIKA-AUTO-OBD-04",
                title = "Automotive RWA Telemetry & CAN-Bus Node",
                targetDomain = "Bellevue Auto RWA Provenance",
                mcuOrCompute = "STM32G4 CAN-FD + Dual-Band GNSS Module",
                busInterfaces = "OBD-II CAN-FD Read-Only • BLE 5.3 • U-Blox GNSS",
                firmwareTarget = "anika-rwa-canfd-v0.9.hex",
                phase = HardwareBuildPhase.EVT,
                bomParts = listOf(
                    HardwareBomPart("bom_stm32", "STM32G474 CAN-FD Mainboard", "Vehicle Bus", 28.0, 0.7, HardwarePartStatus.IN_STOCK),
                    HardwareBomPart("bom_gnss", "ZED-F9P RTK GNSS Receiver", "Position Proof", 165.0, 0.5, HardwarePartStatus.NEEDED),
                    HardwareBomPart("bom_obd", "Isolated OBD-II Read-Only Harness", "Safety Boundary", 22.0, 0.1, HardwarePartStatus.BENCH_VERIFIED),
                ),
                lastBenchmarkNote = "Strictly read-only CAN-bus listener; zero write frames permitted.",
            ),
        )
    }
}

object AnikaInfraTemplateExporter {
    fun generateTemplate(
        target: EngineeringExportTarget,
        selectedHardware: HardwareNodeSpec?,
        activeJob: SoftwareBuildJob?,
    ): String = when (target) {
        EngineeringExportTarget.FIREBASE_AI_AGENT -> """
            // Anika Inc — Firebase AI Logic Agent Adapter (No API Key Required)
            val primary = Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                }
            )
            val fallback = Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                }
            )
            // Split timeout: 25_000L primary -> 35_000L fallback with App Check attestation
        """.trimIndent()

        EngineeringExportTarget.GITHUB_ACTIONS_CI -> """
            name: Anika Inc Android & Infra CI
            on: [push, pull_request]
            jobs:
              verify_anika_build:
                runs-on: ubuntu-latest
                steps:
                  - uses: actions/checkout@v4
                  - uses: actions/setup-java@v4
                    with: { distribution: 'temurin', java-version: '17' }
                  - name: Run Targeted Robolectric Suites
                    run: ./gradlew :app:testDebugUnitTest --tests "com.example.AnikaToolsInfraRobolectricTest"
                  - name: Verify Active Job (${activeJob?.id ?: "job_anika_android_v86"})
                    run: echo "Stage=${activeJob?.currentStage?.label ?: "AUTOMATED_TESTS"} Approved=${activeJob?.isOperatorApproved ?: false}"
        """.trimIndent()

        EngineeringExportTarget.HARDWARE_FIRMWARE_PINOUT -> {
            val hw = selectedHardware ?: AnikaToolsInfraUiState.defaultHardwareNodes().first()
            """
                // Anika Hardware Firmware Manifest — ${hw.codeName}
                // Title: ${hw.title}
                // MCU/Compute: ${hw.mcuOrCompute}
                // Interfaces: ${hw.busInterfaces}
                // Phase: ${hw.phase.label} | Readiness: ${hw.readinessPercent}% (${hw.verifiedPartCount}/${hw.bomParts.size} BOM)
                // Peak Power Budget: ${String.format(Locale.US, "%.1f W", hw.peakPowerWatts)}
                // Est. Unit BOM: $${String.format(Locale.US, "%.2f USD", hw.totalBomCostUsd)}
                // Firmware Image: ${hw.firmwareTarget}
                #define ANIKA_HW_NODE_ID "${hw.codeName}"
                #define ANIKA_SYNC_HARMONIC_HZ 432
                #define ANIKA_APPROVAL_GATE_REQUIRED 1
            """.trimIndent()
        }

        EngineeringExportTarget.CLOUD_RUN_DOCKER -> """
            FROM python:3.12-slim
            WORKDIR /srv/anika-bridge
            COPY requirements.txt .
            RUN pip install --no-cache-dir -r requirements.txt
            COPY . .
            # Firebase ID Token Auth + Vertex AI Gemini + Firestore anika_google_audit
            ENV PORT=8080 ANIKA_APPROVAL_REQUIRED=true
            CMD ["uvicorn", "server:app", "--host", "0.0.0.0", "--port", "8080"]
        """.trimIndent()
    }
}

interface AnikaAgentArchitectClient {
    suspend fun generateAgentBlueprintStream(
        objective: String,
        activeHardware: HardwareNodeSpec?,
        activeJob: SoftwareBuildJob?,
        onPartialJson: (String) -> Unit,
    ): Result<AiAgentBlueprint>
}

class FirebaseAnikaAgentArchitectClient : AnikaAgentArchitectClient {

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "blueprintTitle" to Schema.string(description = "Short engineering title for this Anika Inc build"),
            "agentTopology" to Schema.string(description = "2-3 sentence summary of multi-agent routing, approval gates, and data boundaries"),
            "selectedToolBindings" to Schema.array(
                items = Schema.string(),
                description = "Registered Anika agent tools bound to this run",
            ),
            "softwareArtifacts" to Schema.array(
                items = Schema.string(),
                description = "Concrete Android Compose, Room, Cloud Run, or CI artifacts to produce",
            ),
            "hardwareBomTargets" to Schema.array(
                items = Schema.string(),
                description = "Hardware compute/DSP nodes, buses, and power/BOM verification targets",
            ),
            "approvalGateRequirements" to Schema.array(
                items = Schema.string(),
                description = "Human-in-the-loop approval and key-isolation gates",
            ),
            "verificationCommands" to Schema.array(
                items = Schema.string(),
                description = "Exact build, Robolectric, or hardware bench validation commands",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blueprintSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelId: String) -> T,
    ): T {
        try {
            return withTimeout(INFRA_PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(INFRA_TAG, "Primary gemini-4-hydrogen timed out after ${INFRA_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(INFRA_TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(INFRA_FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    override suspend fun generateAgentBlueprintStream(
        objective: String,
        activeHardware: HardwareNodeSpec?,
        activeJob: SoftwareBuildJob?,
        onPartialJson: (String) -> Unit,
    ): Result<AiAgentBlueprint> {
        val cleanObjective = objective.trim().ifBlank { AnikaToolsInfraUiState.DEFAULT_AGENT_OBJECTIVE }
        val hwSummary = activeHardware?.let {
            "${it.codeName} (${it.title}, MCU=${it.mcuOrCompute}, BOM=$${String.format(Locale.US, "%.2f", it.totalBomCostUsd)}, Power=${String.format(Locale.US, "%.1f", it.peakPowerWatts)}W, Phase=${it.phase.label})"
        } ?: "None selected"
        val jobSummary = activeJob?.let {
            "${it.id} (${it.title}, Stack=${it.targetStack}, Stage=${it.currentStage.label}, Approved=${it.isOperatorApproved})"
        } ?: "None active"

        val prompt = """
            You are Principal Systems Architect for Anika Incorporated (Leonard Garcia, Base Mainnet 8453, Android com.aistudio.anikainc.vqrmtx).
            Generate a concrete AI Agent + Software Engineering + Hardware Build Blueprint for:
            "$cleanObjective"

            Live system context:
            - Active Software Job: $jobSummary
            - Active Hardware Node: $hwSummary
            - Security Rule: Zero hardcoded API keys, Firebase AI Logic via App Check, explicit named approval gate before external deployment or hardware firmware flashing.
            Respond strictly matching the JSON schema.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = runWithFallback { model, id ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialJson(buffer.toString())
                    }
                }
                buffer.toString() to id
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty agent blueprint."))
            }

            val json = JSONObject(rawJson)
            fun jsonList(key: String): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
            }

            Result.success(
                AiAgentBlueprint(
                    blueprintTitle = json.optString("blueprintTitle", "Anika Systems Blueprint"),
                    modelUsed = modelId,
                    agentTopology = json.optString("agentTopology"),
                    selectedToolBindings = jsonList("selectedToolBindings"),
                    softwareArtifacts = jsonList("softwareArtifacts"),
                    hardwareBomTargets = jsonList("hardwareBomTargets"),
                    approvalGateRequirements = jsonList("approvalGateRequirements"),
                    verificationCommands = jsonList("verificationCommands"),
                    generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(INFRA_TAG, "Agent blueprint generation timed out after fallback", e)
            Result.failure(IllegalStateException("Agent blueprint generation timed out. Check connection and retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(INFRA_TAG, "Agent blueprint generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI Logic blueprint request failed.", e))
        }
    }
}

fun buildDeterministicJobId(): String = "job-${UUID.randomUUID().toString().take(8)}"
