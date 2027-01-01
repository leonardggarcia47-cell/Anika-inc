package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.export.ExportFormat
import com.example.export.RoyaltyProfitExportEngine
import com.example.finos.AnikaFinOsUiState
import com.example.media.AnikaCartoonMovieStudioPipelineEngine
import com.example.media.StudioFormatKind
import com.example.media.StudioMovieProductionRecord
import com.example.media.StudioProductionSpec
import com.example.media.StudioWritePermissionInput
import com.example.media.StudioWriteScope
import com.example.media.SunoProfileAndRoyaltySplitEngine
import com.example.ui.screens.FinOsKpiPill
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class StudioMovieSubTab(val label: String, val tag: String) {
    VIDEO_FACTORY("Video Factory", "studio_tab_factory"),
    WRITE_PERMISSIONS("Write Permissions", "studio_tab_permissions"),
    BUILD_CONNECTIONS("Build Connections", "studio_tab_connections"),
    STUDIO_VAULT("Studio Vault & IP", "studio_tab_vault"),
}

@Composable
fun CartoonMovieStudioSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    onOpenVideoProductionMaker: () -> Unit = {},
    onOpenExportCenter: () -> Unit = {},
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(StudioMovieSubTab.VIDEO_FACTORY) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }
    var isErrorBanner by remember { mutableStateOf(false) }

    // Persisted Studio State
    var grants by remember { mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.loadStudioWriteGrants(context)) }
    var grantsChain by remember { mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.verifyStudioWritePermissionsChain(context)) }
    var connections by remember { mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.loadBuildConnections(context)) }
    var productions by remember { mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.loadMoviePackages(context)) }
    var productionsChain by remember { mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.verifyMovieProductionLedgerChain(context)) }

    // Video Factory Inputs
    var selectedFormat by remember { mutableStateOf(StudioFormatKind.CARTOON_SERIES_EPISODE) }
    var movieTitleInput by remember { mutableStateOf("Anika & The Base Guardians") }
    var episodeCodeInput by remember { mutableStateOf("S01E01") }
    var loglineInput by remember { mutableStateOf("Anika animated heroes unite the 432 Hz SoundLab and Base 8453 vaults into cinema reels.") }
    var authorshipNotesInput by remember {
        mutableStateOf("Original screenplay, cartoon cel character timing, dialogue direction, and sound mix by Anika Inc. Studio.")
    }
    val sunoTracks = remember { SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context) }
    var selectedSunoTitle by remember { mutableStateOf(sunoTracks.firstOrNull()?.title ?: "master mind") }
    var valuationInput by remember { mutableStateOf("45000") }
    var scenes by remember(selectedFormat) {
        mutableStateOf(AnikaCartoonMovieStudioPipelineEngine.defaultCartoonScenes(movieTitleInput, selectedFormat))
    }
    var isGeneratingDirector by remember { mutableStateOf(false) }
    var isTurningOutVideo by remember { mutableStateOf(false) }
    var renderProgress by remember { mutableFloatStateOf(0f) }
    var renderStageText by remember { mutableStateOf("Ready") }

    // Write Permission Inputs
    var operatorInput by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_FULL_NAME) }
    var divisionInput by remember { mutableStateOf("Anika Cartoons & Feature Motion Pictures") }
    var selectedScopes by remember { mutableStateOf(StudioWriteScope.entries.toSet()) }
    var requireStoryboardApproval by remember { mutableStateOf(true) }
    var enforceC2pa by remember { mutableStateOf(true) }
    var allowMp4DiskWrite by remember { mutableStateOf(true) }

    // Custom Build Connection Inputs
    var customConnName by remember { mutableStateOf("") }
    var customConnEndpoint by remember { mutableStateOf("") }
    var customConnSummary by remember { mutableStateOf("") }
    var probingConnId by remember { mutableStateOf<String?>(null) }

    // Optional SAF MP4 Export
    var pendingSafRecord by remember { mutableStateOf<StudioMovieProductionRecord?>(null) }
    val exportMp4SafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
    ) { destUri: Uri? ->
        val rec = pendingSafRecord
        pendingSafRecord = null
        if (destUri != null && rec != null && rec.mp4FileRendered) {
            runCatching {
                val srcFile = File(rec.mp4OutputPath)
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    srcFile.inputStream().use { input -> input.copyTo(out) }
                }
            }.onSuccess {
                isErrorBanner = false
                bannerMsg = "Exported ${rec.title}.mp4 cleanly to Storage Access Framework."
            }.onFailure { err ->
                isErrorBanner = true
                bannerMsg = "SAF MP4 export failed: ${err.message}"
            }
        }
    }

    val activeGrantsCount = grants.count { it.status == "ACTIVE" }
    val enabledConnectionsCount = connections.count { it.isEnabled }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("cartoon_movie_studio_section"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioMovieSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(tab.tag),
                )
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            item(key = "studio_header_card") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "ANIKA Cartoons & Movie Studio",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    "Automated Cartoon/Movie MP4 Factory · Build Connections · Scoped Write Permissions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                )
                            }
                        }
                        Text(
                            text = AnikaCartoonMovieStudioPipelineEngine.NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinOsKpiPill("Write Grants", "$activeGrantsCount Active", Modifier.weight(1f))
                            FinOsKpiPill("Build Links", "$enabledConnectionsCount/${connections.size}", Modifier.weight(1f))
                            FinOsKpiPill("Videos Built", "${productions.size}", Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenVideoProductionMaker,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_open_video_maker_btn"),
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Manual MP4 Timeline")
                            }
                            OutlinedButton(
                                onClick = onOpenExportCenter,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_open_export_center_btn"),
                            ) {
                                Text("Profit Export Center")
                            }
                        }
                    }
                }
            }

            bannerMsg?.let { msg ->
                item(key = "studio_banner") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isErrorBanner) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                        modifier = Modifier.fillMaxWidth().testTag("studio_status_banner"),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isErrorBanner) MaterialTheme.colorScheme.onErrorContainer else brand.emerald,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }



            when (activeTab) {
                StudioMovieSubTab.VIDEO_FACTORY -> {
                    item(key = "studio_factory_form") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.cardBorder),
                            modifier = Modifier.fillMaxWidth().testTag("studio_conn_card_${node.connectionId}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Turn Out Cartoon or Movie Production Video",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    StudioFormatKind.entries.forEach { fmt ->
                                        FilterChip(
                                            selected = selectedFormat == fmt,
                                            onClick = { selectedFormat = fmt },
                                            label = { Text(fmt.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = movieTitleInput,
                                        onValueChange = { movieTitleInput = it },
                                        label = { Text("Cartoon / Movie Title") },
                                        modifier = Modifier.weight(2f).testTag("studio_title_input"),
                                    )
                                    OutlinedTextField(
                                        value = episodeCodeInput,
                                        onValueChange = { episodeCodeInput = it },
                                        label = { Text("Code") },
                                        modifier = Modifier.weight(1f).testTag("studio_episode_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = loglineInput,
                                    onValueChange = { loglineInput = it },
                                    label = { Text("Story Logline & Cartoon Action Prompt") },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_logline_input"),
                                )
                                OutlinedTextField(
                                    value = authorshipNotesInput,
                                    onValueChange = { authorshipNotesInput = it },
                                    label = { Text("Human Authorship Disclosure (USCO Form PA/SR)") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = valuationInput,
                                    onValueChange = { valuationInput = it },
                                    label = { Text("Estimated Studio Production Value ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    "Link Suno @anikainc Score Track (${sunoTracks.size} available):",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    sunoTracks.forEach { tr ->
                                        FilterChip(
                                            selected = selectedSunoTitle == tr.title,
                                            onClick = { selectedSunoTitle = tr.title },
                                            label = { Text("${tr.title} (${tr.bpm} BPM)") },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_suno_track_chip_${tr.trackId}"),
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isGeneratingDirector) return@OutlinedButton
                                            isGeneratingDirector = true
                                            scope.launch {
                                                val (generated, statusMsg) = AnikaCartoonMovieStudioPipelineEngine.generateAiDirectorScenes(
                                                    title = movieTitleInput,
                                                    logline = loglineInput,
                                                    formatKind = selectedFormat,
                                                )
                                                scenes = generated
                                                isGeneratingDirector = false
                                                isErrorBanner = false
                                                bannerMsg = statusMsg
                                            }
                                        },
                                        enabled = !isGeneratingDirector,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_ai_director_btn"),
                                    ) {
                                        if (isGeneratingDirector) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Scene Director")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (productions.isEmpty()) {
                                                isErrorBanner = true
                                                bannerMsg = "Turn out at least one cartoon or movie video before exporting CSV."
                                                return@OutlinedButton
                                            }
                                            val payload = AnikaCartoonMovieStudioPipelineEngine.buildStudioExportPayload(context, productions)
                                            val csv = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.CSV, "anika_studio_movies")
                                            onCopyText(csv.fileName, csv.content)
                                            isErrorBanner = false
                                            bannerMsg = "Built ${csv.fileName} (${productions.size} production(s)) & copied CSV."
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_export_csv_btn"),
                                    ) {
                                        Text("Export Studio CSV")
                                    }
                                }

                                if (isTurningOutVideo) {
                                    LinearProgressIndicator(progress = { renderProgress }, modifier = Modifier.fillMaxWidth())
                                    Text(renderStageText, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                }

                                Button(
                                    onClick = {
                                        if (isTurningOutVideo) return@Button
                                        isTurningOutVideo = true
                                        renderProgress = 0.05f
                                        renderStageText = "Checking studio write permissions…"
                                        scope.launch {
                                            val valUsd = valuationInput.toDoubleOrNull() ?: 45_000.0
                                            val spec = StudioProductionSpec(
                                                title = movieTitleInput,
                                                episodeOrReelCode = episodeCodeInput.ifBlank { "EP-01" },
                                                formatKind = selectedFormat,
                                                logline = loglineInput,
                                                humanAuthorshipNotes = authorshipNotesInput,
                                                linkedSunoTrackTitle = selectedSunoTitle,
                                                estimatedBudgetOrValueUsd = valUsd,
                                                scenes = scenes,
                                            )
                                            val outcome = AnikaCartoonMovieStudioPipelineEngine.turnOutStudioMoviePackage(
                                                context = context,
                                                spec = spec,
                                                onProgress = { p, label ->
                                                    renderProgress = p
                                                    renderStageText = label
                                                },
                                            )
                                            isTurningOutVideo = false
                                            if (outcome.success && outcome.record != null) {
                                                productions = AnikaCartoonMovieStudioPipelineEngine.loadMoviePackages(context)
                                                productionsChain = AnikaCartoonMovieStudioPipelineEngine.verifyMovieProductionLedgerChain(context)
                                                isErrorBanner = false
                                                bannerMsg = "Turned out ${outcome.record.productionId} (${outcome.record.title}): ${outcome.record.renderNote}"
                                            } else {
                                                isErrorBanner = true
                                                bannerMsg = outcome.errorReason ?: "Studio write permission required."
                                            }
                                        }
                                    },
                                    enabled = !isTurningOutVideo,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("studio_turn_out_video_btn"),
                                ) {
                                    Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isTurningOutVideo) "Producing Cartoon/Movie…" else "Turn Out Cartoon / Movie Video")
                                }
                            }
                        }
                    }

                    items(scenes, key = { "scene_${it.sceneNumber}_${it.headline}" }) { sc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Scene ${sc.sceneNumber}: ${sc.headline}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Text("${sc.durationSec}s • ${sc.cameraDirection}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                }
                                Text(sc.actionCaption, style = MaterialTheme.typography.bodySmall)
                                Text("Dialogue: ${sc.dialogueBubble}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                            }
                        }
                    }
                }

                StudioMovieSubTab.WRITE_PERMISSIONS -> {
                    item(key = "studio_perms_form") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.LockOpen, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(20.dp))
                                    Text("Grant Cartoon & Movie Studio Write Permissions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                OutlinedTextField(
                                    value = operatorInput,
                                    onValueChange = { operatorInput = it },
                                    label = { Text("Authorized Studio Operator") },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_perm_operator_input"),
                                )
                                OutlinedTextField(
                                    value = divisionInput,
                                    onValueChange = { divisionInput = it },
                                    label = { Text("Studio Division") },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_perm_division_input"),
                                )
                                Text("Select Scoped Write Permissions:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                StudioWriteScope.entries.forEach { ws ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(
                                            checked = ws in selectedScopes,
                                            onCheckedChange = { checked ->
                                                selectedScopes = if (checked) selectedScopes + ws else selectedScopes - ws
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${ws.shortLabel} (${ws.tierLabel})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                            Text(ws.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = requireStoryboardApproval,
                                        onCheckedChange = { requireStoryboardApproval = it },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                    Text("Require human storyboard review & USCO disclosure", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = enforceC2pa,
                                        onCheckedChange = { enforceC2pa = it },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                    Text("Enforce C2PA v2.1 Video Provenance (SB 942 / EU AI Act)", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = allowMp4DiskWrite,
                                        onCheckedChange = { allowMp4DiskWrite = it },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                    Text("Allow on-device H.264 MP4 & Cel PNG disk writes", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = {
                                        val grant = AnikaCartoonMovieStudioPipelineEngine.grantStudioWritePermission(
                                            context = context,
                                            input = StudioWritePermissionInput(
                                                operatorName = operatorInput,
                                                studioDivision = divisionInput,
                                                allowedScopes = selectedScopes,
                                                requireHumanStoryboardApproval = requireStoryboardApproval,
                                                enforceC2paProvenance = enforceC2pa,
                                                allowRealMp4DiskWrite = allowMp4DiskWrite,
                                            ),
                                        )
                                        grants = AnikaCartoonMovieStudioPipelineEngine.loadStudioWriteGrants(context)
                                        grantsChain = AnikaCartoonMovieStudioPipelineEngine.verifyStudioWritePermissionsChain(context)
                                        isErrorBanner = false
                                        bannerMsg = "Granted studio write permission ${grant.grantId} (${grant.allowedScopes.size} scopes)."
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("studio_grant_write_perm_btn"),
                                ) {
                                    Text("Grant Studio Write Permissions")
                                }
                            }
                        }
                    }

                    items(grants.reversed(), key = { it.grantId }) { g ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (g.status == "ACTIVE") brand.emerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${g.grantId} • ${g.operatorName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        g.status,
                                        color = if (g.status == "ACTIVE") brand.emerald else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                Text(g.studioDivision, style = MaterialTheme.typography.bodySmall)
                                Text("Scopes: ${g.allowedScopes.joinToString { it.shortLabel }}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                Text("SHA-256: ${g.recordSha256.take(28)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                if (g.status == "ACTIVE") {
                                    OutlinedButton(
                                        onClick = {
                                            grants = AnikaCartoonMovieStudioPipelineEngine.revokeStudioWritePermission(context, g.grantId)
                                            grantsChain = AnikaCartoonMovieStudioPipelineEngine.verifyStudioWritePermissionsChain(context)
                                            isErrorBanner = false
                                            bannerMsg = "Revoked studio write grant ${g.grantId}."
                                        },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("studio_revoke_grant_btn_${g.grantId}"),
                                    ) {
                                        Text("Revoke Grant ${g.grantId}")
                                    }
                                }
                            }
                        }
                    }
                }

                StudioMovieSubTab.BUILD_CONNECTIONS -> {
                    items(connections, key = { it.connectionId }) { node ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (node.isEnabled) brand.cyan.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(node.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${node.category} · ${node.lastStatus}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                                    }
                                    Switch(
                                        checked = node.isEnabled,
                                        onCheckedChange = { checked ->
                                            val res = AnikaCartoonMovieStudioPipelineEngine.toggleBuildConnection(context, node.connectionId, checked)
                                            res.onSuccess { updated ->
                                                connections = updated
                                                isErrorBanner = false
                                                bannerMsg = "${node.name} ${if (checked) "enabled" else "disabled"}."
                                            }.onFailure { err ->
                                                isErrorBanner = true
                                                bannerMsg = err.message ?: "Write permission required to toggle build connections."
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_conn_switch_${node.connectionId}"),
                                    )
                                }
                                Text(node.capabilitySummary, style = MaterialTheme.typography.bodySmall)
                                Text(node.endpointOrModule, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Requires: ${node.permissionRequired.shortLabel} (${node.lastLatencyMs}ms)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (probingConnId != null) return@OutlinedButton
                                            probingConnId = node.connectionId
                                            scope.launch {
                                                connections = AnikaCartoonMovieStudioPipelineEngine.probeBuildConnection(
                                                    context = context,
                                                    connectionId = node.connectionId,
                                                    transport = transport,
                                                )
                                                probingConnId = null
                                                val updatedNode = connections.firstOrNull { it.connectionId == node.connectionId }
                                                isErrorBanner = false
                                                bannerMsg = "Probed ${node.name}: ${updatedNode?.lastStatus} (${updatedNode?.lastLatencyMs ?: 0}ms)"
                                            }
                                        },
                                        enabled = probingConnId != node.connectionId,
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_probe_conn_${node.connectionId}"),
                                    ) {
                                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (probingConnId == node.connectionId) "Probing…" else "Probe")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "studio_add_custom_conn") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AddLink, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(18.dp))
                                    Text("Wire New Studio Build Connection", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                OutlinedTextField(
                                    value = customConnName,
                                    onValueChange = { customConnName = it },
                                    label = { Text("Connection Name") },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_custom_conn_name_input"),
                                )
                                OutlinedTextField(
                                    value = customConnEndpoint,
                                    onValueChange = { customConnEndpoint = it },
                                    label = { Text("HTTPS Endpoint or Module") },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_custom_conn_endpoint_input"),
                                )
                                OutlinedTextField(
                                    value = customConnSummary,
                                    onValueChange = { customConnSummary = it },
                                    label = { Text("Studio Capability Summary") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        val res = AnikaCartoonMovieStudioPipelineEngine.addCustomBuildConnection(
                                            context = context,
                                            name = customConnName,
                                            endpointOrModule = customConnEndpoint,
                                            capabilitySummary = customConnSummary,
                                        )
                                        res.onSuccess { updated ->
                                            connections = updated
                                            customConnName = ""
                                            customConnEndpoint = ""
                                            customConnSummary = ""
                                            isErrorBanner = false
                                            bannerMsg = "Wired new Studio Build Connection (${updated.size} total)."
                                        }.onFailure { err ->
                                            isErrorBanner = true
                                            bannerMsg = err.message ?: "Write permission required."
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("studio_add_conn_btn"),
                                ) {
                                    Text("Wire Studio Build Connection")
                                }
                            }
                        }
                    }
                }

                StudioMovieSubTab.STUDIO_VAULT -> {
                    if (productions.isEmpty()) {
                        item(key = "studio_empty_vault") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("No Cartoon or Movie Videos Turned Out Yet", fontWeight = FontWeight.Bold)
                                    Text("Grant studio write permissions, configure scenes in Video Factory, and tap Turn Out Cartoon / Movie Video.", style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { activeTab = StudioMovieSubTab.VIDEO_FACTORY },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("Open Video Factory")
                                    }
                                }
                            }
                        }
                    } else {
                        items(productions.reversed(), key = { it.productionId }) { rec ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("studio_vault_card_${rec.productionId}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${rec.title} (${rec.episodeOrReelCode})", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        "${rec.formatKind.label} · ${rec.width}×${rec.height} @ ${rec.fps}fps (${rec.totalDurationSec}s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = brand.cyan,
                                    )
                                    Text(rec.renderNote, style = MaterialTheme.typography.bodySmall)
                                    Text("Grant: ${rec.grantId} · Score: ${rec.linkedSunoTrackTitle}", style = MaterialTheme.typography.labelSmall)
                                    Text("Base 8453 Film Contract: ${rec.predictedBaseFilmContract}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Text("Ledger SHA-256: ${rec.recordSha256.take(28)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("C2PA Provenance (${rec.productionId})", rec.c2paProvenanceJson)
                                                isErrorBanner = false
                                                bannerMsg = "Copied C2PA v2.1 Video Provenance JSON for ${rec.title}."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_copy_c2pa_${rec.productionId}"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("  C2PA")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("USCO Disclosure (${rec.productionId})", rec.uscoMotionPictureDisclosure)
                                                isErrorBanner = false
                                                bannerMsg = "Copied USCO Motion Picture disclosure for ${rec.title}."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_copy_usco_${rec.productionId}"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("  USCO")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("Base 8453 Mint Calldata (${rec.productionId})", rec.mintFilmIpCalldataHex)
                                                isErrorBanner = false
                                                bannerMsg = "Copied Base 8453 mintIpAsset() calldata."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("studio_copy_mint_${rec.productionId}"),
                                        ) {
                                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("  Mint")
                                        }
                                    }

                                    if (rec.mp4FileRendered) {
                                        Button(
                                            onClick = {
                                                pendingSafRecord = rec
                                                exportMp4SafLauncher.launch("${rec.title}_${rec.episodeOrReelCode}.mp4")
                                            },
                                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Export Rendered MP4 via SAF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                Text(
                    text = "${grantsChain.message} | ${productionsChain.message}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag("studio_chain_footer"),
                )
            }
        }
    }
}
