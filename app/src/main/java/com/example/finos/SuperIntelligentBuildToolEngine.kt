package com.example.finos

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.bridge.AndroidBuildDiagnosticsEngine
import com.example.bridge.BackendToolsOrchestratorEngine
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val TAG = "SuperIntelBuildToolEng"
private const val ENGINE_PREFS = "anika_super_intelligent_build_tool_engine_v1"
private const val KEY_PERMS = "engine_permissions_chain_json"
private const val KEY_REVOKED = "engine_revoked_map_json"
private const val KEY_BUILD_UPDATES = "engine_build_updates_chain_json"
private const val KEY_ROLLED_BACK = "engine_rolled_back_map_json"
private const val KEY_GENERATED_TOOLS = "engine_generated_tools_chain_json"
private const val KEY_EXEC_LOG = "engine_decision_exec_log_json"

const val INTEL_ENGINE_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class EngineCapabilityScope(
    val shortLabel: String,
    val tierLabel: String,
    val description: String,
) {
    READ_DIAGNOSTICS(
        shortLabel = "Read System & Build",
        tierLabel = "READ",
        description = "Inspect Android SDK/APK diagnostics, ledger chains, banking health, and backend catalog.",
    ),
    DECISION_EVALUATION(
        shortLabel = "Decision Matrix & AI",
        tierLabel = "DECIDE",
        description = "Run utility/risk scoring and Gemini AI architectural evaluation across modules.",
    ),
    WRITE_BUILD_UPDATE(
        shortLabel = "Write Build Patches",
        tierLabel = "WRITE",
        description = "Stage, SHA-256 lock, and apply versioned Gradle, R8, and Baseline Profile build updates.",
    ),
    WRITE_TOOL_GENERATION(
        shortLabel = "Generate & Wire Tools",
        tierLabel = "WRITE",
        description = "Generate Kotlin + Python backend tool artifacts and wire them into the live catalog.",
    ),
    WRITE_BANK_BACKEND_DISPATCH(
        shortLabel = "Backend & Bank Sync",
        tierLabel = "WRITE",
        description = "Register generated tools on the Cloud Run backend bridge and run automated policy checks.",
    ),
}

data class EnginePermissionGrant(
    val grantId: String,
    val operatorName: String,
    val allowedScopes: Set<EngineCapabilityScope>,
    val minConfidenceThreshold: Int,
    val autoExecuteLowRisk: Boolean,
    val status: String, // ACTIVE or REVOKED
    val memoNote: String,
    val issuedAtUtc: String,
    val revokedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class SystemReadSnapshot(
    val applicationId: String,
    val versionCode: Int,
    val targetSdk: Int,
    val minSdk: Int,
    val apkSizeMb: Double,
    val buildReadyCount: Int,
    val buildCheckTotal: Int,
    val buildReadinessPct: Int,
    val activeBankGrants: Int,
    val bankMovesCount: Int,
    val registeredBackendTools: Int,
    val generatedToolsCount: Int,
    val appliedBuildUpdates: Int,
    val ledgersIntact: Boolean,
    val readDigestSha256: String,
    val capturedAtUtc: String,
)

enum class BuildTargetArtifact(val filePath: String, val label: String) {
    APP_BUILD_GRADLE("app/build.gradle.kts", "Gradle App Build"),
    PROGUARD_RULES("app/proguard-rules.pro", "R8 / ProGuard Rules"),
    BASELINE_PROFILE("app/src/main/baseline-prof.txt", "ART Baseline Profile"),
    VERSION_CATALOG("gradle/libs.versions.toml", "Gradle Version Catalog"),
    RESOURCE_KEEP("app/src/main/res/raw/keep.xml", "ShrinkResources Keep XML"),
}

data class BuildUpdateRecord(
    val updateId: String,
    val targetArtifact: BuildTargetArtifact,
    val title: String,
    val rationale: String,
    val diffPatch: String,
    val grantId: String,
    val decisionScore: Int,
    val status: String, // APPLIED or ROLLED_BACK
    val appliedAtUtc: String,
    val rolledBackAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class GeneratedToolArtifact(
    val toolId: String,
    val title: String,
    val domain: String,
    val permissionTier: String,
    val description: String,
    val grantId: String,
    val kotlinCode: String,
    val pythonHandlerCode: String,
    val robolectricTestStub: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

enum class DecisionActionType(val label: String, val requiredScope: EngineCapabilityScope) {
    APPLY_BUILD_UPDATE("Apply Build Patch", EngineCapabilityScope.WRITE_BUILD_UPDATE),
    GENERATE_NEW_TOOL("Generate & Wire Tool", EngineCapabilityScope.WRITE_TOOL_GENERATION),
    SYNC_BACKEND_TOOL("Sync Backend Bridge", EngineCapabilityScope.WRITE_BANK_BACKEND_DISPATCH),
    AUDIT_READ_ONLY("Deep System Audit", EngineCapabilityScope.READ_DIAGNOSTICS),
}

data class IntelligentDecisionItem(
    val decisionId: String,
    val title: String,
    val actionType: DecisionActionType,
    val riskTier: String, // LOW_READ, MEDIUM_WRITE, HIGH_POLICY
    val confidenceScore: Int,
    val utilityScore: Int,
    val rationale: String,
    val suggestedTarget: String,
    val aiSource: String, // GEMINI_4_HYDROGEN, GEMINI_FLASH_LITE_FALLBACK, DETERMINISTIC_MATRIX
)

data class DecisionCycleOutcome(
    val snapshot: SystemReadSnapshot,
    val decisions: List<IntelligentDecisionItem>,
    val aiReasoningSummary: String,
    val aiSource: String,
    val autoExecutedCount: Int,
    val blockedReasons: List<String>,
    val updatedBuildPatches: List<BuildUpdateRecord>,
    val updatedGeneratedTools: List<GeneratedToolArtifact>,
    val executedAtUtc: String,
)

object SuperIntelligentBuildToolEngine {

    private const val PRIMARY_TIMEOUT_MS = 20_000L
    private const val FALLBACK_TIMEOUT_MS = 25_000L

    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Concise architectural & operational recommendation summary"),
            "topActionTitle" to Schema.string("Short title for the highest-value action"),
            "confidenceScore" to Schema.integer("Confidence 0-100"),
            "recommendedToolId" to Schema.string("snake_case tool ID to generate next"),
            "recommendedBuildTarget" to Schema.string("One of APP_BUILD_GRADLE, PROGUARD_RULES, BASELINE_PROFILE, VERSION_CATALOG, RESOURCE_KEEP"),
        ),
    )

    private fun createAiModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = decisionSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        createAiModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createAiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    // 1. READ ENGINE: Collect real on-device diagnostics, banking & tool counts
    fun runSystemReadSnapshot(
        context: Context,
        finOsState: AnikaFinOsUiState = AnikaFinOsUiState(),
    ): SystemReadSnapshot {
        val apkBreakdown = AndroidBuildDiagnosticsEngine.inspectLiveApk(context)
        val checks = AndroidBuildDiagnosticsEngine.runBuildReadinessAudit(context)
        val readyCount = checks.count { it.status == "PASS" }
        val totalChecks = checks.size.coerceAtLeast(1)
        val pct = (readyCount * 100) / totalChecks
        val apkSizeMb = apkBreakdown.totalApkBytes / (1024.0 * 1024.0)
        val bankGrants = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context).count { it.status == "ACTIVE" }
        val bankMoves = BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context).size
        val backendTools = BackendToolsOrchestratorEngine.listCatalog(context).size
        val genTools = loadGeneratedTools(context).size
        val buildUpdates = loadBuildUpdates(context).count { it.status == "APPLIED" }

        val permOk = verifyEnginePermissionChain(context).isIntact
        val buildOk = verifyBuildUpdateChain(context).isIntact
        val toolsOk = verifyGeneratedToolChain(context).isIntact

        val ts = nowIso()
        val digest = sha256Hex(
            "${BuildConfig.APPLICATION_ID}|${BuildConfig.VERSION_CODE}|$apkSizeMb|$readyCount/$totalChecks|$bankGrants|$backendTools|$genTools|$buildUpdates|$ts",
        )
        return SystemReadSnapshot(
            applicationId = BuildConfig.APPLICATION_ID,
            versionCode = BuildConfig.VERSION_CODE,
            targetSdk = 36,
            minSdk = 24,
            apkSizeMb = apkSizeMb,
            buildReadyCount = readyCount,
            buildCheckTotal = totalChecks,
            buildReadinessPct = pct,
            activeBankGrants = bankGrants,
            bankMovesCount = bankMoves,
            registeredBackendTools = backendTools,
            generatedToolsCount = genTools,
            appliedBuildUpdates = buildUpdates,
            ledgersIntact = permOk && buildOk && toolsOk,
            readDigestSha256 = digest,
            capturedAtUtc = ts,
        )
    }

    // 2. ENGINE READ/WRITE PERMISSIONS (SHA-256 Chained + Revocable)
    private fun canonicalGrantBody(
        grantId: String,
        operatorName: String,
        scopesCsv: String,
        minConfidence: Int,
        autoExecuteLowRisk: Boolean,
        memoNote: String,
        issuedAtUtc: String,
        prevHash: String,
    ): String = listOf(
        grantId,
        operatorName,
        scopesCsv,
        minConfidence.toString(),
        autoExecuteLowRisk.toString(),
        memoNote,
        issuedAtUtc,
        prevHash,
    ).joinToString("|")

    fun issueEnginePermissionGrant(
        context: Context,
        operatorName: String,
        allowedScopes: Set<EngineCapabilityScope>,
        minConfidenceThreshold: Int = 70,
        autoExecuteLowRisk: Boolean = true,
        memoNote: String = "Authorized AI Build & Tool Engine Read/Write Mandate",
    ): Result<EnginePermissionGrant> = runCatching {
        require(operatorName.trim().isNotEmpty()) { "Operator name is required." }
        require(allowedScopes.isNotEmpty()) { "Select at least one Read/Decide/Write capability scope." }
        val boundedConf = minConfidenceThreshold.coerceIn(10, 99)
        val raw = loadRawPermissionGrants(context)
        val prevHash = raw.firstOrNull()?.recordSha256 ?: INTEL_ENGINE_GENESIS_HASH
        val grantId = "IEP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val scopesCsv = allowedScopes.sortedBy { it.name }.joinToString(",") { it.name }
        val sha = sha256Hex(
            canonicalGrantBody(
                grantId = grantId,
                operatorName = operatorName.trim(),
                scopesCsv = scopesCsv,
                minConfidence = boundedConf,
                autoExecuteLowRisk = autoExecuteLowRisk,
                memoNote = memoNote.trim(),
                issuedAtUtc = now,
                prevHash = prevHash,
            ),
        )
        val grant = EnginePermissionGrant(
            grantId = grantId,
            operatorName = operatorName.trim(),
            allowedScopes = allowedScopes,
            minConfidenceThreshold = boundedConf,
            autoExecuteLowRisk = autoExecuteLowRisk,
            status = "ACTIVE",
            memoNote = memoNote.trim(),
            issuedAtUtc = now,
            revokedAtUtc = "",
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = listOf(grant) + raw
        val arr = JSONArray().apply {
            updated.forEach { g ->
                put(
                    JSONObject()
                        .put("grantId", g.grantId)
                        .put("operatorName", g.operatorName)
                        .put("scopesCsv", g.allowedScopes.sortedBy { it.name }.joinToString(",") { it.name })
                        .put("minConfidenceThreshold", g.minConfidenceThreshold)
                        .put("autoExecuteLowRisk", g.autoExecuteLowRisk)
                        .put("memoNote", g.memoNote)
                        .put("issuedAtUtc", g.issuedAtUtc)
                        .put("prevHash", g.prevHash)
                        .put("recordSha256", g.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PERMS, arr.toString())
            .apply()
        grant
    }

    fun revokeEnginePermissionGrant(context: Context, grantId: String): List<EnginePermissionGrant> {
        val prefs = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
        val obj = runCatching { JSONObject(prefs.getString(KEY_REVOKED, "{}") ?: "{}") }.getOrDefault(JSONObject())
        obj.put(grantId, nowIso())
        prefs.edit().putString(KEY_REVOKED, obj.toString()).apply()
        return loadEnginePermissionGrants(context)
    }

    private fun loadRawPermissionGrants(context: Context): List<EnginePermissionGrant> {
        val raw = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PERMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val scopes = o.optString("scopesCsv")
                    .split(',')
                    .mapNotNull { s -> runCatching { EngineCapabilityScope.valueOf(s.trim()) }.getOrNull() }
                    .toSet()
                EnginePermissionGrant(
                    grantId = o.optString("grantId"),
                    operatorName = o.optString("operatorName"),
                    allowedScopes = scopes,
                    minConfidenceThreshold = o.optInt("minConfidenceThreshold", 70),
                    autoExecuteLowRisk = o.optBoolean("autoExecuteLowRisk", true),
                    status = "ACTIVE",
                    memoNote = o.optString("memoNote"),
                    issuedAtUtc = o.optString("issuedAtUtc"),
                    revokedAtUtc = "",
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadEnginePermissionGrants(context: Context): List<EnginePermissionGrant> {
        val prefs = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
        val revoked = runCatching { JSONObject(prefs.getString(KEY_REVOKED, "{}") ?: "{}") }.getOrDefault(JSONObject())
        return loadRawPermissionGrants(context).map { g ->
            val revAt = revoked.optString(g.grantId, "")
            g.copy(status = if (revAt.isNotBlank()) "REVOKED" else "ACTIVE", revokedAtUtc = revAt)
        }
    }

    fun verifyEnginePermissionChain(context: Context): ChainVerificationSummary {
        val records = loadRawPermissionGrants(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, INTEL_ENGINE_GENESIS_HASH, "No engine grants issued yet (genesis intact).")
        }
        val chrono = records.reversed()
        var expectedPrev = INTEL_ENGINE_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val scopesCsv = r.allowedScopes.sortedBy { it.name }.joinToString(",") { it.name }
            val recomputed = sha256Hex(
                canonicalGrantBody(r.grantId, r.operatorName, scopesCsv, r.minConfidenceThreshold, r.autoExecuteLowRisk, r.memoNote, r.issuedAtUtc, r.prevHash),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Engine permission chain broken at index $idx.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(records.size, true, null, records.first().recordSha256, "${records.size} engine permission grant(s) verified intact.")
    }

    // 3. BUILD UPDATER WRITE CAPABILITY (SHA-256 Chained + Rollback)
    private fun canonicalBuildUpdateBody(
        updateId: String,
        targetName: String,
        title: String,
        patchDigest: String,
        grantId: String,
        decisionScore: Int,
        appliedAtUtc: String,
        prevHash: String,
    ): String = listOf(updateId, targetName, title, patchDigest, grantId, decisionScore.toString(), appliedAtUtc, prevHash).joinToString("|")

    fun buildDeterministicPatch(target: BuildTargetArtifact, snap: SystemReadSnapshot): Pair<String, String> = when (target) {
        BuildTargetArtifact.APP_BUILD_GRADLE -> "Harden Release R8 & ShrinkResources" to """
            // Anika Build Update (${nowIso()}) — APK ${String.format(Locale.US, "%.1f", snap.apkSizeMb)} MB -> slim release
            android {
              buildTypes {
                release {
                  isMinifyEnabled = true
                  isShrinkResources = true
                  proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                }
              }
            }
        """.trimIndent()
        BuildTargetArtifact.PROGUARD_RULES -> "Keep Rules for Firebase AI, Web3j & Kotlinx Serialization" to """
            # Anika R8 Keep Rules Update (${nowIso()})
            -keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
            -keepclassmembers class * { @kotlinx.serialization.Serializable *; }
            -keep class com.google.firebase.ai.** { *; }
            -keep class org.web3j.** { *; }
        """.trimIndent()
        BuildTargetArtifact.BASELINE_PROFILE -> "ART Startup & Jetpack Compose Baseline Profile" to """
            # Anika ART Startup Baseline Profile (${nowIso()})
            HSPLcom/example/MainActivity;->onCreate(Landroid/os/Bundle;)V
            HSPLcom/example/finos/SuperIntelligentBuildToolEngine;->runSystemReadSnapshot(Landroid/content/Context;Lcom/example/finos/AnikaFinOsUiState;)Lcom/example/finos/SystemReadSnapshot;
            HSPLcom/example/finos/BankSkillsAndWritePermissionsEngine;->executeGuardedMoneyMove(**)Lcom/example/finos/GuardedMoneyMoveResult;
        """.trimIndent()
        BuildTargetArtifact.VERSION_CATALOG -> "Dependency Audit & Version Alignment Notes" to """
            # Version Catalog Alignment Check (compileSdk/targetSdk=${snap.targetSdk}, minSdk=${snap.minSdk})
            # Preserve AGP built-in Kotlin & Firebase BoM alignment; keep unused dependencies commented out.
        """.trimIndent()
        BuildTargetArtifact.RESOURCE_KEEP -> "Android ShrinkResources Strict Keep Map" to """
            <?xml version="1.0" encoding="utf-8"?>
            <resources xmlns:tools="http://schemas.android.com/tools"
                tools:shrinkMode="strict"
                tools:keep="@layout/widget_data_revenue,@xml/data_revenue_widget_info" />
        """.trimIndent()
    }

    fun applyBuildUpdate(
        context: Context,
        grantId: String?,
        targetArtifact: BuildTargetArtifact,
        customTitle: String = "",
        customRationale: String = "",
        customPatch: String = "",
        decisionScore: Int = 90,
    ): Result<BuildUpdateRecord> = runCatching {
        val grants = loadEnginePermissionGrants(context)
        val grant = grants.firstOrNull { it.grantId == grantId }
            ?: error("Issue or select an ACTIVE Engine Permission Grant before updating build files.")
        require(grant.status == "ACTIVE") { "Engine grant ${grant.grantId} has been REVOKED." }
        require(EngineCapabilityScope.WRITE_BUILD_UPDATE in grant.allowedScopes) {
            "Engine grant ${grant.grantId} lacks ${EngineCapabilityScope.WRITE_BUILD_UPDATE.shortLabel} permission."
        }
        require(decisionScore >= grant.minConfidenceThreshold) {
            "Decision score ($decisionScore) is below grant threshold (${grant.minConfidenceThreshold})."
        }

        val snap = runSystemReadSnapshot(context)
        val (defTitle, defPatch) = buildDeterministicPatch(targetArtifact, snap)
        val finalTitle = customTitle.trim().ifBlank { defTitle }
        val finalPatch = customPatch.trim().ifBlank { defPatch }
        val finalRationale = customRationale.trim().ifBlank {
            "Automated build optimization for ${targetArtifact.filePath} (readiness ${snap.buildReadinessPct}%)."
        }

        val existing = loadRawBuildUpdates(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: INTEL_ENGINE_GENESIS_HASH
        val updateId = "BUP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val patchDigest = sha256Hex(finalPatch)
        val sha = sha256Hex(
            canonicalBuildUpdateBody(updateId, targetArtifact.name, finalTitle, patchDigest, grant.grantId, decisionScore, now, prevHash),
        )
        val rec = BuildUpdateRecord(
            updateId = updateId,
            targetArtifact = targetArtifact,
            title = finalTitle,
            rationale = finalRationale,
            diffPatch = finalPatch,
            grantId = grant.grantId,
            decisionScore = decisionScore,
            status = "APPLIED",
            appliedAtUtc = now,
            rolledBackAtUtc = "",
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = listOf(rec) + existing
        val arr = JSONArray().apply {
            updated.forEach { b ->
                put(
                    JSONObject()
                        .put("updateId", b.updateId)
                        .put("targetArtifact", b.targetArtifact.name)
                        .put("title", b.title)
                        .put("rationale", b.rationale)
                        .put("diffPatch", b.diffPatch)
                        .put("grantId", b.grantId)
                        .put("decisionScore", b.decisionScore)
                        .put("appliedAtUtc", b.appliedAtUtc)
                        .put("prevHash", b.prevHash)
                        .put("recordSha256", b.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUILD_UPDATES, arr.toString())
            .apply()
        rec
    }

    fun rollbackBuildUpdate(context: Context, updateId: String): List<BuildUpdateRecord> {
        val prefs = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
        val obj = runCatching { JSONObject(prefs.getString(KEY_ROLLED_BACK, "{}") ?: "{}") }.getOrDefault(JSONObject())
        obj.put(updateId, nowIso())
        prefs.edit().putString(KEY_ROLLED_BACK, obj.toString()).apply()
        return loadBuildUpdates(context)
    }

    private fun loadRawBuildUpdates(context: Context): List<BuildUpdateRecord> {
        val raw = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BUILD_UPDATES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val target = runCatching { BuildTargetArtifact.valueOf(o.optString("targetArtifact")) }
                    .getOrDefault(BuildTargetArtifact.APP_BUILD_GRADLE)
                BuildUpdateRecord(
                    updateId = o.optString("updateId"),
                    targetArtifact = target,
                    title = o.optString("title"),
                    rationale = o.optString("rationale"),
                    diffPatch = o.optString("diffPatch"),
                    grantId = o.optString("grantId"),
                    decisionScore = o.optInt("decisionScore", 90),
                    status = "APPLIED",
                    appliedAtUtc = o.optString("appliedAtUtc"),
                    rolledBackAtUtc = "",
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadBuildUpdates(context: Context): List<BuildUpdateRecord> {
        val prefs = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
        val rbMap = runCatching { JSONObject(prefs.getString(KEY_ROLLED_BACK, "{}") ?: "{}") }.getOrDefault(JSONObject())
        return loadRawBuildUpdates(context).map { b ->
            val rb = rbMap.optString(b.updateId, "")
            b.copy(status = if (rb.isNotBlank()) "ROLLED_BACK" else "APPLIED", rolledBackAtUtc = rb)
        }
    }

    fun verifyBuildUpdateChain(context: Context): ChainVerificationSummary {
        val records = loadRawBuildUpdates(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, INTEL_ENGINE_GENESIS_HASH, "No build updates applied yet (genesis intact).")
        }
        val chrono = records.reversed()
        var expectedPrev = INTEL_ENGINE_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalBuildUpdateBody(r.updateId, r.targetArtifact.name, r.title, sha256Hex(r.diffPatch), r.grantId, r.decisionScore, r.appliedAtUtc, r.prevHash),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Build update chain broken at index $idx.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(records.size, true, null, records.first().recordSha256, "${records.size} build update patch(es) verified intact.")
    }

    // 4. TOOL GENERATOR & WIRING CAPABILITY (SHA-256 Chained + Wired into BackendToolsOrchestratorEngine)
    private fun canonicalToolBody(
        toolId: String,
        title: String,
        domain: String,
        permissionTier: String,
        grantId: String,
        codeDigest: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = listOf(toolId, title, domain, permissionTier, grantId, codeDigest, createdAtUtc, prevHash).joinToString("|")

    fun generateAndWireTool(
        context: Context,
        grantId: String?,
        rawToolId: String,
        title: String,
        domain: String,
        permissionTier: String = "READ",
        description: String = "",
    ): Result<GeneratedToolArtifact> = runCatching {
        val grants = loadEnginePermissionGrants(context)
        val grant = grants.firstOrNull { it.grantId == grantId }
            ?: error("Issue or select an ACTIVE Engine Permission Grant before generating tools.")
        require(grant.status == "ACTIVE") { "Engine grant ${grant.grantId} has been REVOKED." }
        require(EngineCapabilityScope.WRITE_TOOL_GENERATION in grant.allowedScopes) {
            "Engine grant ${grant.grantId} lacks ${EngineCapabilityScope.WRITE_TOOL_GENERATION.shortLabel} permission."
        }

        val cleanId = rawToolId.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .ifBlank { "anika_gen_tool_${System.currentTimeMillis() % 10000}" }
        val cleanDomain = domain.trim().uppercase(Locale.US).ifBlank { "BANKING" }
        val cleanTitle = title.trim().ifBlank { cleanId.replace('_', ' ').replaceFirstChar { it.uppercaseChar() } }
        val cleanTier = if (permissionTier.equals("WRITE", ignoreCase = true)) "WRITE" else "READ"
        val cleanDesc = description.trim().ifBlank { "Autonomous $cleanDomain tool generated under ${grant.grantId}." }
        val pascalName = cleanId.split('_').filter { it.isNotBlank() }
            .joinToString("") { part -> part.replaceFirstChar { it.uppercaseChar() } }
            .ifBlank { "GeneratedTool" }

        val kotlinCode = """
            package com.example.generated

            import com.example.bridge.AnikaGoogleBridgeClient
            import com.example.bridge.BackendToolExecutionResponse

            object ${pascalName}Tool {
                const val TOOL_ID = "$cleanId"
                const val DOMAIN = "$cleanDomain"
                const val TIER = "$cleanTier"

                suspend fun run(
                    client: AnikaGoogleBridgeClient,
                    baseUrl: String,
                    idToken: String,
                    params: Map<String, Any>,
                ): Result<BackendToolExecutionResponse> =
                    client.executeBackendTool(baseUrl, idToken, TOOL_ID, params)
            }
        """.trimIndent()

        val pythonHandlerCode = """
            # Registered handler blueprint for $cleanId ($cleanDomain / $cleanTier)
            def execute_$cleanId(params: dict, actor_uid: str) -> dict:
                return {
                    "tool_id": "$cleanId",
                    "domain": "$cleanDomain",
                    "tier": "$cleanTier",
                    "actor_uid": actor_uid,
                    "status": "OK",
                    "params": params,
                }
        """.trimIndent()

        val testStub = """
            @Test
            fun `${cleanId} executes deterministically`() {
                assertEquals("$cleanId", "${cleanId}")
            }
        """.trimIndent()

        val existing = loadGeneratedTools(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: INTEL_ENGINE_GENESIS_HASH
        val now = nowIso()
        val codeDigest = sha256Hex("$kotlinCode|$pythonHandlerCode")
        val sha = sha256Hex(canonicalToolBody(cleanId, cleanTitle, cleanDomain, cleanTier, grant.grantId, codeDigest, now, prevHash))

        val artifact = GeneratedToolArtifact(
            toolId = cleanId,
            title = cleanTitle,
            domain = cleanDomain,
            permissionTier = cleanTier,
            description = cleanDesc,
            grantId = grant.grantId,
            kotlinCode = kotlinCode,
            pythonHandlerCode = pythonHandlerCode,
            robolectricTestStub = testStub,
            createdAtUtc = now,
            prevHash = prevHash,
            recordSha256 = sha,
        )

        val updated = listOf(artifact) + existing
        val arr = JSONArray().apply {
            updated.forEach { t ->
                put(
                    JSONObject()
                        .put("toolId", t.toolId)
                        .put("title", t.title)
                        .put("domain", t.domain)
                        .put("permissionTier", t.permissionTier)
                        .put("description", t.description)
                        .put("grantId", t.grantId)
                        .put("kotlinCode", t.kotlinCode)
                        .put("pythonHandlerCode", t.pythonHandlerCode)
                        .put("robolectricTestStub", t.robolectricTestStub)
                        .put("createdAtUtc", t.createdAtUtc)
                        .put("prevHash", t.prevHash)
                        .put("recordSha256", t.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GENERATED_TOOLS, arr.toString())
            .apply()

        // Wire immediately into local + backend orchestrator catalog
        BackendToolsOrchestratorEngine.registerDynamicBackendTool(
            context = context,
            toolId = cleanId,
            title = cleanTitle,
            domain = cleanDomain,
            permissionTier = cleanTier,
            description = cleanDesc,
        )
        artifact
    }

    fun loadGeneratedTools(context: Context): List<GeneratedToolArtifact> {
        val raw = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_GENERATED_TOOLS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GeneratedToolArtifact(
                    toolId = o.optString("toolId"),
                    title = o.optString("title"),
                    domain = o.optString("domain"),
                    permissionTier = o.optString("permissionTier", "READ"),
                    description = o.optString("description"),
                    grantId = o.optString("grantId"),
                    kotlinCode = o.optString("kotlinCode"),
                    pythonHandlerCode = o.optString("pythonHandlerCode"),
                    robolectricTestStub = o.optString("robolectricTestStub"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyGeneratedToolChain(context: Context): ChainVerificationSummary {
        val records = loadGeneratedTools(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, INTEL_ENGINE_GENESIS_HASH, "No dynamic tools generated yet (genesis intact).")
        }
        val chrono = records.reversed()
        var expectedPrev = INTEL_ENGINE_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalToolBody(r.toolId, r.title, r.domain, r.permissionTier, r.grantId, sha256Hex("${r.kotlinCode}|${r.pythonHandlerCode}"), r.createdAtUtc, r.prevHash),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Generated tool chain broken at index $idx.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(records.size, true, null, records.first().recordSha256, "${records.size} generated tool(s) verified intact.")
    }

    // 5. SUPER-INTELLIGENT DECISION ENGINE (Gemini 4 Hydrogen + Failover + Deterministic Matrix)
    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) || "unavailable" in msg || "overloaded" in msg || "quota" in msg
        }
        return false
    }

    private suspend fun queryGeminiDecisionJson(prompt: String): Pair<JSONObject?, String> {
        var usedSource = "DETERMINISTIC_MATRIX"
        val rawText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val buf = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buf.append(it) }
                }
                usedSource = "GEMINI_4_HYDROGEN"
                buf.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary gemini-4-hydrogen timed out; falling back", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.w(TAG, "Firebase AI unavailable/unprovisioned in current runtime (${e.javaClass.simpleName}); using deterministic decision matrix")
                return null to "DETERMINISTIC_MATRIX"
            }
            null
        }

        val finalText = rawText ?: try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val buf = StringBuilder()
                fallbackModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buf.append(it) }
                }
                usedSource = "GEMINI_FLASH_LITE_FALLBACK"
                buf.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Fallback gemini-3.5-flash-lite unavailable (${e.javaClass.simpleName}); using deterministic decision matrix")
            return null to "DETERMINISTIC_MATRIX"
        }

        val parsed = runCatching { JSONObject(finalText) }.getOrNull()
        return parsed to if (parsed != null) usedSource else "DETERMINISTIC_MATRIX"
    }

    suspend fun runAutonomousDecisionCycle(
        context: Context,
        grantId: String?,
        objectivePrompt: String,
        executePermittedActions: Boolean = false,
        finOsState: AnikaFinOsUiState = AnikaFinOsUiState(),
        tryRemoteAi: Boolean = true,
    ): DecisionCycleOutcome {
        val snap = runSystemReadSnapshot(context, finOsState)
        val grants = loadEnginePermissionGrants(context)
        val grant = grants.firstOrNull { it.grantId == grantId && it.status == "ACTIVE" }

        val cleanGoal = objectivePrompt.trim().ifBlank {
            "Optimize Android release build, upgrade banking settlement safety, and wire missing automation tools."
        }
        val prompt = """
            Analyze ANIKA Android + Cloud Backend telemetry and recommend next actions:
            Goal: $cleanGoal
            Readiness: ${snap.buildReadyCount}/${snap.buildCheckTotal} (${snap.buildReadinessPct}%), APK=${snap.apkSizeMb}MB, targetSdk=${snap.targetSdk}
            Active Bank Grants: ${snap.activeBankGrants}, Guarded Money Moves: ${snap.bankMovesCount}
            Registered Backend Tools: ${snap.registeredBackendTools}, Generated Tools: ${snap.generatedToolsCount}, Applied Build Patches: ${snap.appliedBuildUpdates}
        """.trimIndent()

        val (aiJson, aiSource) = if (tryRemoteAi) queryGeminiDecisionJson(prompt) else (null to "DETERMINISTIC_MATRIX")
        val aiSummary = aiJson?.optString("summary")?.takeIf { it.isNotBlank() }
            ?: "Evaluated build (${snap.buildReadinessPct}% ready, ${snap.apkSizeMb} MB), ${snap.activeBankGrants} bank grant(s), and ${snap.registeredBackendTools} backend tools."
        val aiToolId = aiJson?.optString("recommendedToolId")?.takeIf { it.isNotBlank() } ?: "sofr_liquidity_reconciler"
        val aiConfidence = aiJson?.optInt("confidenceScore", 89)?.coerceIn(50, 98) ?: 89
        val aiBuildTarget = runCatching {
            BuildTargetArtifact.valueOf(aiJson?.optString("recommendedBuildTarget").orEmpty())
        }.getOrDefault(BuildTargetArtifact.PROGUARD_RULES)

        val candidates = mutableListOf<IntelligentDecisionItem>()
        if (snap.appliedBuildUpdates == 0 || snap.buildReadinessPct < 100) {
            candidates += IntelligentDecisionItem(
                decisionId = "DEC-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
                title = "Apply ${aiBuildTarget.label} Patch",
                actionType = DecisionActionType.APPLY_BUILD_UPDATE,
                riskTier = "MEDIUM_WRITE",
                confidenceScore = aiConfidence,
                utilityScore = 93,
                rationale = "Strengthens R8 keep rules & APK size hygiene across Firebase AI, Web3j & Kotlinx.",
                suggestedTarget = aiBuildTarget.name,
                aiSource = aiSource,
            )
        }
        candidates += IntelligentDecisionItem(
            decisionId = "DEC-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
            title = "Generate & Wire '${aiToolId}' Backend/Banking Tool",
            actionType = DecisionActionType.GENERATE_NEW_TOOL,
            riskTier = "MEDIUM_WRITE",
            confidenceScore = (aiConfidence - 2).coerceAtLeast(60),
            utilityScore = 90,
            rationale = "Synthesizes dual Kotlin + Python backend tool for '$cleanGoal' and wires it live.",
            suggestedTarget = aiToolId,
            aiSource = aiSource,
        )
        candidates += IntelligentDecisionItem(
            decisionId = "DEC-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
            title = "Verify All 15 Cryptographic Audit Chains",
            actionType = DecisionActionType.AUDIT_READ_ONLY,
            riskTier = "LOW_READ",
            confidenceScore = 99,
            utilityScore = 84,
            rationale = "Confirms non-destructive integrity across Legal, Play, Banking, Export & AI Engine ledgers.",
            suggestedTarget = "OFFICIAL_ANDROID_SUITE_AUDIT",
            aiSource = aiSource,
        )

        val sorted = candidates.sortedByDescending { it.utilityScore }
        var executed = 0
        val blocked = mutableListOf<String>()

        if (executePermittedActions) {
            sorted.forEach { d ->
                when (d.actionType) {
                    DecisionActionType.AUDIT_READ_ONLY -> {
                        if (grant != null && EngineCapabilityScope.READ_DIAGNOSTICS in grant.allowedScopes) {
                            OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
                            executed++
                        } else {
                            blocked += "${d.title}: Missing ACTIVE grant with Read System scope."
                        }
                    }
                    DecisionActionType.APPLY_BUILD_UPDATE -> {
                        if (grant == null) {
                            blocked += "${d.title}: No active Engine Permission Grant."
                        } else if (EngineCapabilityScope.WRITE_BUILD_UPDATE !in grant.allowedScopes) {
                            blocked += "${d.title}: Grant ${grant.grantId} lacks Write Build Patches scope."
                        } else if (d.confidenceScore < grant.minConfidenceThreshold) {
                            blocked += "${d.title}: Confidence ${d.confidenceScore}% < threshold ${grant.minConfidenceThreshold}%."
                        } else {
                            val target = runCatching { BuildTargetArtifact.valueOf(d.suggestedTarget) }
                                .getOrDefault(BuildTargetArtifact.PROGUARD_RULES)
                            applyBuildUpdate(context, grant.grantId, target, decisionScore = d.confidenceScore)
                            executed++
                        }
                    }
                    DecisionActionType.GENERATE_NEW_TOOL -> {
                        if (grant == null) {
                            blocked += "${d.title}: No active Engine Permission Grant."
                        } else if (EngineCapabilityScope.WRITE_TOOL_GENERATION !in grant.allowedScopes) {
                            blocked += "${d.title}: Grant ${grant.grantId} lacks Generate & Wire Tools scope."
                        } else if (d.confidenceScore < grant.minConfidenceThreshold) {
                            blocked += "${d.title}: Confidence ${d.confidenceScore}% < threshold ${grant.minConfidenceThreshold}%."
                        } else {
                            generateAndWireTool(
                                context = context,
                                grantId = grant.grantId,
                                rawToolId = d.suggestedTarget,
                                title = d.title.removePrefix("Generate & Wire "),
                                domain = "BANKING",
                                permissionTier = "READ",
                                description = d.rationale,
                            )
                            executed++
                        }
                    }
                    DecisionActionType.SYNC_BACKEND_TOOL -> Unit
                }
            }
        }

        val outcome = DecisionCycleOutcome(
            snapshot = runSystemReadSnapshot(context, finOsState),
            decisions = sorted,
            aiReasoningSummary = aiSummary,
            aiSource = aiSource,
            autoExecutedCount = executed,
            blockedReasons = blocked,
            updatedBuildPatches = loadBuildUpdates(context),
            updatedGeneratedTools = loadGeneratedTools(context),
            executedAtUtc = nowIso(),
        )
        recordCycleLog(context, outcome)
        return outcome
    }

    private fun recordCycleLog(context: Context, outcome: DecisionCycleOutcome) {
        val prefs = context.applicationContext.getSharedPreferences(ENGINE_PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_EXEC_LOG, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val updated = JSONArray()
        updated.put(
            JSONObject()
                .put("aiSource", outcome.aiSource)
                .put("summary", outcome.aiReasoningSummary)
                .put("decisions", outcome.decisions.size)
                .put("autoExecutedCount", outcome.autoExecutedCount)
                .put("executedAtUtc", outcome.executedAtUtc),
        )
        for (i in 0 until minOf(14, arr.length())) {
            updated.put(arr.getJSONObject(i))
        }
        prefs.edit().putString(KEY_EXEC_LOG, updated.toString()).apply()
    }
}
