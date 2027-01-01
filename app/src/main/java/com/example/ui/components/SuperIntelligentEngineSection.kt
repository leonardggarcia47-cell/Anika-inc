package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AnikaGoogleBridgeClient
import com.example.bridge.BackendToolExecutionResponse
import com.example.bridge.BackendToolsOrchestratorEngine
import com.example.bridge.BridgePrefsStore
import com.example.bridge.HttpAnikaGoogleBridgeClient
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BuildTargetArtifact
import com.example.finos.BuildUpdateRecord
import com.example.finos.DecisionCycleOutcome
import com.example.finos.EngineCapabilityScope
import com.example.finos.EnginePermissionGrant
import com.example.finos.GeneratedToolArtifact
import com.example.finos.SuperIntelligentBuildToolEngine
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

private enum class IntelEngineSubTab(val label: String, val tag: String) {
    PERMISSIONS("Read/Write Perms", "intel_sub_perms"),
    DECISION("Decision Engine", "intel_sub_decision"),
    BUILD_UPDATER("Build Updater", "intel_sub_build"),
    TOOLS_BACKEND("Tools & Backend", "intel_sub_tools"),
}

@Composable
fun SuperIntelligentEngineSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    bridgeClient: AnikaGoogleBridgeClient = remember { HttpAnikaGoogleBridgeClient() },
    firebaseIdToken: String = "",
    tryRemoteAi: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(IntelEngineSubTab.PERMISSIONS) }
    var banner by remember { mutableStateOf<String?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    var readSnapshot by remember {
        mutableStateOf(SuperIntelligentBuildToolEngine.runSystemReadSnapshot(context, finOsState))
    }
    var grants by remember {
        mutableStateOf(SuperIntelligentBuildToolEngine.loadEnginePermissionGrants(context))
    }
    var selectedGrantId by remember(grants) {
        mutableStateOf(grants.firstOrNull { it.status == "ACTIVE" }?.grantId)
    }
    var buildUpdates by remember {
        mutableStateOf(SuperIntelligentBuildToolEngine.loadBuildUpdates(context))
    }
    var generatedTools by remember {
        mutableStateOf(SuperIntelligentBuildToolEngine.loadGeneratedTools(context))
    }
    var backendCatalog by remember {
        mutableStateOf(BackendToolsOrchestratorEngine.listCatalog(context))
    }
    var lastBackendExec by remember { mutableStateOf<BackendToolExecutionResponse?>(null) }
    var lastDecisionOutcome by remember { mutableStateOf<DecisionCycleOutcome?>(null) }

    // Permissions form
    var permOperator by remember { mutableStateOf("Leonard Garcia / ANIKA Autonomous Engine") }
    var permConfidence by remember { mutableStateOf("75") }
    var permMemo by remember { mutableStateOf("Read system health, decide optimizations, write build patches & new tools") }
    var permScopes by remember { mutableStateOf(EngineCapabilityScope.entries.toSet()) }

    // Decision form
    var decisionGoal by remember {
        mutableStateOf("Optimize release R8 keep rules and wire live NY Fed SOFR + CAMT.053 banking automation tool")
    }

    // Build updater form
    var selectedTarget by remember { mutableStateOf(BuildTargetArtifact.PROGUARD_RULES) }
    var buildNoteInput by remember { mutableStateOf("") }

    // Tool generator form
    var newToolId by remember { mutableStateOf("sofr_liquidity_sentinel") }
    var newToolTitle by remember { mutableStateOf("NY Fed SOFR Liquidity Sentinel") }
    var newToolDomain by remember { mutableStateOf("BANKING") }
    var newToolTier by remember { mutableStateOf("READ") }
    var newToolDesc by remember { mutableStateOf("Tracks SOFR benchmark delta and emits inter-entity sweep targets.") }

    val savedBridgeUrl = remember { BridgePrefsStore.loadBridgeUrl(context) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("intel_engine_section"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = "Intelligent Build Engine", tint = brand.cyan)
                        Column {
                            Text(
                                text = "INTELLIGENT BUILD, TOOL & BACKEND ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = "Read Diagnostics • AI Decision Matrix • Write Build & Tools",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            readSnapshot = SuperIntelligentBuildToolEngine.runSystemReadSnapshot(context, finOsState)
                            backendCatalog = BackendToolsOrchestratorEngine.listCatalog(context)
                            banner = "System Read refreshed: ${readSnapshot.buildReadyCount}/${readSnapshot.buildCheckTotal} checks, ${backendCatalog.size} backend tools."
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("intel_read_refresh_btn"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Read")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IntelMetricBadge("Build", "${readSnapshot.buildReadinessPct}%", Modifier.weight(1f))
                    IntelMetricBadge("Grants", grants.count { it.status == "ACTIVE" }.toString(), Modifier.weight(1f))
                    IntelMetricBadge("Patches", buildUpdates.count { it.status == "APPLIED" }.toString(), Modifier.weight(1f))
                    IntelMetricBadge("Tools", "${backendCatalog.size}", Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IntelEngineSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                        )
                    }
                }
            }
        }

        if (isRunning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("intel_engine_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            banner?.let { msg ->
                item(key = "intel_banner") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().testTag("intel_banner_text"),
                    ) {
                        Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            when (subTab) {
                IntelEngineSubTab.PERMISSIONS -> {
                    item(key = "intel_read_summary_card") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("intel_read_snapshot_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("SYSTEM READ SNAPSHOT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                                Text(
                                    "${readSnapshot.applicationId} v${readSnapshot.versionCode} • targetSdk ${readSnapshot.targetSdk} • ${String.format("%.1f", readSnapshot.apkSizeMb)} MB APK",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    "Ledgers: ${if (readSnapshot.ledgersIntact) "INTACT" else "ALERT"} • Active Bank Grants: ${readSnapshot.activeBankGrants} • Guarded Moves: ${readSnapshot.bankMovesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                                Text(
                                    "Read Digest: ${readSnapshot.readDigestSha256.take(24)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item(key = "intel_grant_form") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Security, contentDescription = null, tint = brand.cyan)
                                    Text("Engine Read / Decide / Write Mandate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = permOperator,
                                    onValueChange = { permOperator = it },
                                    label = { Text("Authorized Operator / Engine Principal") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("intel_perm_operator_input"),
                                )
                                OutlinedTextField(
                                    value = permConfidence,
                                    onValueChange = { permConfidence = it },
                                    label = { Text("Min Decision Confidence Threshold (10-99%)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("intel_perm_confidence_input"),
                                )
                                OutlinedTextField(
                                    value = permMemo,
                                    onValueChange = { permMemo = it },
                                    label = { Text("Mandate Scope Note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text("Select Allowed Capabilities:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    EngineCapabilityScope.entries.forEach { sc ->
                                        FilterChip(
                                            selected = sc in permScopes,
                                            onClick = { permScopes = if (sc in permScopes) permScopes - sc else permScopes + sc },
                                            label = { Text("${sc.tierLabel}: ${sc.shortLabel}") },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("intel_scope_${sc.name}"),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "intel_grant_btn_item") {
                        Button(
                            onClick = {
                                SuperIntelligentBuildToolEngine.issueEnginePermissionGrant(
                                    context = context,
                                    operatorName = permOperator,
                                    allowedScopes = permScopes,
                                    minConfidenceThreshold = permConfidence.toIntOrNull() ?: 75,
                                    memoNote = permMemo,
                                ).fold(
                                    onSuccess = { created ->
                                        grants = SuperIntelligentBuildToolEngine.loadEnginePermissionGrants(context)
                                        selectedGrantId = created.grantId
                                        banner = "Issued engine Read/Write grant ${created.grantId} (SHA-256 ${created.recordSha256.take(12)}…)."
                                    },
                                    onFailure = { err ->
                                        banner = err.message ?: "Unable to issue engine grant."
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("intel_issue_grant_btn"),
                        ) {
                            Text("Grant Engine Read & Write Authority")
                        }
                    }

                    items(grants, key = { "intel_grant_${it.grantId}" }) { g ->
                        EngineGrantCard(
                            grant = g,
                            selected = g.grantId == selectedGrantId,
                            onSelect = { selectedGrantId = g.grantId },
                            onRevoke = {
                                grants = SuperIntelligentBuildToolEngine.revokeEnginePermissionGrant(context, g.grantId)
                                if (selectedGrantId == g.grantId) {
                                    selectedGrantId = grants.firstOrNull { it.status == "ACTIVE" }?.grantId
                                }
                                banner = "Revoked engine grant ${g.grantId}."
                            },
                        )
                    }
                }

                IntelEngineSubTab.DECISION -> {
                    item(key = "intel_decision_controls") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Autonomous Read -> Decide -> Write Cycle", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Active Grant: ${selectedGrantId ?: "NONE (Read-only preview; write actions gated)"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                                OutlinedTextField(
                                    value = decisionGoal,
                                    onValueChange = { decisionGoal = it },
                                    label = { Text("Optimization / Tool Generation Objective") },
                                    modifier = Modifier.fillMaxWidth().testTag("intel_decision_goal_input"),
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isRunning) return@OutlinedButton
                                            isRunning = true
                                            scope.launch {
                                                val res = SuperIntelligentBuildToolEngine.runAutonomousDecisionCycle(
                                                    context = context,
                                                    grantId = selectedGrantId,
                                                    objectivePrompt = decisionGoal,
                                                    executePermittedActions = false,
                                                    finOsState = finOsState,
                                                    tryRemoteAi = tryRemoteAi,
                                                )
                                                lastDecisionOutcome = res
                                                readSnapshot = res.snapshot
                                                isRunning = false
                                                banner = "Evaluated ${res.decisions.size} ranked decisions via ${res.aiSource}."
                                            }
                                        },
                                        enabled = !isRunning,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("intel_decide_only_btn"),
                                    ) {
                                        Text("Analyze & Decide")
                                    }
                                    Button(
                                        onClick = {
                                            if (isRunning) return@Button
                                            isRunning = true
                                            scope.launch {
                                                val res = SuperIntelligentBuildToolEngine.runAutonomousDecisionCycle(
                                                    context = context,
                                                    grantId = selectedGrantId,
                                                    objectivePrompt = decisionGoal,
                                                    executePermittedActions = true,
                                                    finOsState = finOsState,
                                                    tryRemoteAi = tryRemoteAi,
                                                )
                                                lastDecisionOutcome = res
                                                readSnapshot = res.snapshot
                                                buildUpdates = res.updatedBuildPatches
                                                generatedTools = res.updatedGeneratedTools
                                                backendCatalog = BackendToolsOrchestratorEngine.listCatalog(context)
                                                isRunning = false
                                                banner = "Executed ${res.autoExecutedCount} permitted actions (${res.blockedReasons.size} gated) via ${res.aiSource}."
                                            }
                                        },
                                        enabled = !isRunning,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("intel_auto_execute_btn"),
                                    ) {
                                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Decide & Execute")
                                    }
                                }
                            }
                        }
                    }

                    lastDecisionOutcome?.let { out ->
                        item(key = "intel_decision_summary") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("intel_decision_summary_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("ENGINE EVALUATION • ${out.aiSource}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                    Text(out.aiReasoningSummary, style = MaterialTheme.typography.bodySmall)
                                    Text("Auto-Executed: ${out.autoExecutedCount} • Gated/Blocked: ${out.blockedReasons.size}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    out.blockedReasons.forEach { reason ->
                                        Text("• $reason", style = MaterialTheme.typography.labelSmall, color = brand.amber)
                                    }
                                }
                            }
                        }
                        items(out.decisions, key = { "intel_dec_${it.decisionId}" }) { d ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("intel_decision_item_${d.decisionId}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(d.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text("Utility ${d.utilityScore} • ${d.confidenceScore}%", style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontFamily = FontFamily.Monospace)
                                    }
                                    Text("${d.actionType.label} • ${d.riskTier} • Requires ${d.actionType.requiredScope.shortLabel}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                    Text(d.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                IntelEngineSubTab.BUILD_UPDATER -> {
                    item(key = "intel_build_form") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Build, contentDescription = null, tint = brand.emerald)
                                    Text("Build Configuration Updater (SHA-256 Ledger)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    BuildTargetArtifact.entries.forEach { target ->
                                        FilterChip(
                                            selected = selectedTarget == target,
                                            onClick = { selectedTarget = target },
                                            label = { Text(target.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("intel_target_${target.name}"),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = buildNoteInput,
                                    onValueChange = { buildNoteInput = it },
                                    label = { Text("Custom Build Update Rationale (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        SuperIntelligentBuildToolEngine.applyBuildUpdate(
                                            context = context,
                                            grantId = selectedGrantId,
                                            targetArtifact = selectedTarget,
                                            customRationale = buildNoteInput,
                                        ).fold(
                                            onSuccess = { rec ->
                                                buildUpdates = SuperIntelligentBuildToolEngine.loadBuildUpdates(context)
                                                readSnapshot = SuperIntelligentBuildToolEngine.runSystemReadSnapshot(context, finOsState)
                                                banner = "Applied build update ${rec.updateId} to ${rec.targetArtifact.filePath}."
                                            },
                                            onFailure = { err ->
                                                banner = err.message ?: "Blocked build update."
                                            },
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("intel_apply_build_btn"),
                                ) {
                                    Text("Apply & Sign ${selectedTarget.label} Update")
                                }
                            }
                        }
                    }

                    items(buildUpdates, key = { "intel_bup_${it.updateId}" }) { b ->
                        BuildUpdateCard(
                            record = b,
                            onCopy = { onCopyText(b.title, b.diffPatch) },
                            onRollback = {
                                buildUpdates = SuperIntelligentBuildToolEngine.rollbackBuildUpdate(context, b.updateId)
                                readSnapshot = SuperIntelligentBuildToolEngine.runSystemReadSnapshot(context, finOsState)
                                banner = "Rolled back ${b.updateId}."
                            },
                        )
                    }
                }

                IntelEngineSubTab.TOOLS_BACKEND -> {
                    item(key = "intel_tool_gen_form") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Memory, contentDescription = null, tint = brand.cyan)
                                    Text("Generate & Wire New Tool (Kotlin + Python Backend)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(newToolId, { newToolId = it }, label = { Text("Tool ID (snake_case)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("intel_tool_id_input"))
                                OutlinedTextField(newToolTitle, { newToolTitle = it }, label = { Text("Tool Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("intel_tool_title_input"))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("BANKING", "BUILD_ORCHESTRATION", "INTELLIGENT_AGENT").forEach { d ->
                                        FilterChip(
                                            selected = newToolDomain == d,
                                            onClick = { newToolDomain = d },
                                            label = { Text(d.take(10)) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("READ", "WRITE").forEach { t ->
                                        FilterChip(
                                            selected = newToolTier == t,
                                            onClick = { newToolTier = t },
                                            label = { Text(t) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                OutlinedTextField(newToolDesc, { newToolDesc = it }, label = { Text("Tool Description & Capabilities") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        SuperIntelligentBuildToolEngine.generateAndWireTool(
                                            context = context,
                                            grantId = selectedGrantId,
                                            rawToolId = newToolId,
                                            title = newToolTitle,
                                            domain = newToolDomain,
                                            permissionTier = newToolTier,
                                            description = newToolDesc,
                                        ).fold(
                                            onSuccess = { art ->
                                                generatedTools = SuperIntelligentBuildToolEngine.loadGeneratedTools(context)
                                                backendCatalog = BackendToolsOrchestratorEngine.listCatalog(context)
                                                readSnapshot = SuperIntelligentBuildToolEngine.runSystemReadSnapshot(context, finOsState)
                                                banner = "Generated & wired '${art.toolId}' into Kotlin & Backend catalogs."
                                            },
                                            onFailure = { err ->
                                                banner = err.message ?: "Blocked tool generation."
                                            },
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("intel_generate_tool_btn"),
                                ) {
                                    Text("Generate & Wire Tool")
                                }
                            }
                        }
                    }

                    lastBackendExec?.let { execRes ->
                        item(key = "intel_last_backend_exec") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.emerald),
                                modifier = Modifier.fillMaxWidth().testTag("intel_backend_exec_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${execRes.toolId} • ${execRes.executionChannel} (${execRes.permissionTier})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                                    Text(execRes.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(execRes.resultJson, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, maxLines = 10, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    item(key = "intel_backend_catalog_hdr") {
                        Text("Wired Backend & Generated Tools (${backendCatalog.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    items(backendCatalog, key = { "intel_cat_${it.toolId}" }) { spec ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().testTag("intel_backend_tool_${spec.toolId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${spec.title} (${spec.origin})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("${spec.domain} • ${spec.permissionTier} • ${spec.requiredScope}", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontFamily = FontFamily.Monospace)
                                    Text(spec.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            lastBackendExec = BackendToolsOrchestratorEngine.dispatchTool(
                                                context = context,
                                                bridgeClient = bridgeClient,
                                                bridgeBaseUrl = savedBridgeUrl,
                                                firebaseIdToken = firebaseIdToken,
                                                toolId = spec.toolId,
                                            )
                                            banner = "Executed ${spec.toolId} (${lastBackendExec?.executionChannel})."
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("intel_exec_tool_${spec.toolId}"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Run ${spec.toolId}", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Run")
                                }
                            }
                        }
                    }

                    if (generatedTools.isNotEmpty()) {
                        items(generatedTools.take(6), key = { "intel_art_${it.toolId}_${it.createdAtUtc}" }) { art ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("intel_generated_card_${art.toolId}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Generated Blueprint: ${art.title} (${art.toolId})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.cyan)
                                    Text(art.kotlinCode, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, maxLines = 8, overflow = TextOverflow.Ellipsis)
                                    OutlinedButton(
                                        onClick = { onCopyText(art.title, "${art.kotlinCode}\n\n${art.pythonHandlerCode}") },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy Kotlin + Python Code")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntelMetricBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun EngineGrantCard(
    grant: EnginePermissionGrant,
    selected: Boolean,
    onSelect: () -> Unit,
    onRevoke: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val active = grant.status == "ACTIVE"
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (active) brand.emerald.copy(alpha = 0.6f) else brand.amber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("intel_grant_card_${grant.grantId}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${grant.grantId} • ${grant.status}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (active) brand.emerald else brand.amber)
                Text("Min Conf ${grant.minConfidenceThreshold}%", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
            }
            Text(grant.operatorName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("Scopes: ${grant.allowedScopes.joinToString(" • ") { it.shortLabel }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (active) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSelect, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (selected) "Selected" else "Select")
                    }
                    OutlinedButton(onClick = onRevoke, modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("intel_revoke_${grant.grantId}")) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Revoke")
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildUpdateCard(
    record: BuildUpdateRecord,
    onCopy: () -> Unit,
    onRollback: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val applied = record.status == "APPLIED"
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (applied) brand.emerald.copy(alpha = 0.5f) else brand.amber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("intel_bup_card_${record.updateId}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${record.updateId} • ${record.targetArtifact.filePath} (${record.status})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (applied) brand.emerald else brand.amber)
            Text(record.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(record.diffPatch, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, maxLines = 8, overflow = TextOverflow.Ellipsis)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Diff")
                }
                if (applied) {
                    OutlinedButton(onClick = onRollback, modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("intel_rollback_${record.updateId}")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rollback")
                    }
                }
            }
        }
    }
}
