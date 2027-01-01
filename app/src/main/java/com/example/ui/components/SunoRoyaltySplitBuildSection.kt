package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.export.ExportFormat
import com.example.export.RoyaltyProfitExportEngine
import com.example.finos.AnikaFinOsUiState
import com.example.media.IpReturnClassification
import com.example.media.SplitPartyAllocation
import com.example.media.SplitPresetKind
import com.example.media.SunoAuthorshipMode
import com.example.media.SunoAutoIpBatchResult
import com.example.media.SunoAutoIpConversionInput
import com.example.media.SunoAutoIpConverterEngine
import com.example.media.SunoCreatorIpAssetRecord
import com.example.media.SunoLiveSyncResult
import com.example.media.SunoPlanTier
import com.example.media.SunoProfileAndRoyaltySplitEngine
import com.example.media.SunoRoyaltySplitBuildRecord
import com.example.ui.screens.FinOsKpiPill
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.launch
import java.util.Locale

private enum class SunoSplitSubTab(val label: String, val tag: String) {
    PROFILE_SYNC("Suno @anikainc Sync", "suno_tab_sync"),
    AUTO_SONG_TO_IP("Auto Song → IP", "suno_tab_auto_ip"),
    SPLIT_BUILDER("Royalty Split Builder", "suno_tab_builder"),
    ARTIFACTS_LEDGER("Base 8453 & Split Sheet", "suno_tab_artifacts"),
}

@Composable
fun SunoRoyaltySplitBuildSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenExportCenter: () -> Unit = {},
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(SunoSplitSubTab.PROFILE_SYNC) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    // Catalog & Sync State
    var tracks by remember { mutableStateOf(SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context)) }
    var selectedTrackId by remember { mutableStateOf(tracks.firstOrNull()?.trackId ?: "suno_master_mind") }
    var customSunoUrlInput by remember { mutableStateOf(SunoProfileAndRoyaltySplitEngine.SUNO_PROFILE_URL) }
    var customTrackTitleInput by remember { mutableStateOf("") }
    var customIsrcInput by remember { mutableStateOf("US-ANK-26-00010") }
    var isSyncing by remember { mutableStateOf(false) }
    var liveSyncResult by remember { mutableStateOf<SunoLiveSyncResult?>(null) }

    val activeTrack = tracks.firstOrNull { it.trackId == selectedTrackId } ?: tracks.first()

    // Compliance & Split Builder State
    var selectedPlanTier by remember(activeTrack.trackId) { mutableStateOf(activeTrack.planTier) }
    var selectedAuthorship by remember(activeTrack.trackId) { mutableStateOf(activeTrack.authorshipMode) }
    var selectedPreset by remember { mutableStateOf(SplitPresetKind.ANIKA_ENSEMBLE_STANDARD) }
    var parties by remember { mutableStateOf(SunoProfileAndRoyaltySplitEngine.presetParties(SplitPresetKind.ANIKA_ENSEMBLE_STANDARD)) }
    var grossRevenueInput by remember { mutableStateOf("2500.00") }
    var distFeeBpsInput by remember { mutableStateOf("1500") }
    var masterSharePctInput by remember { mutableStateOf("50") }

    // Build Records & Chain State
    var splitBuilds by remember { mutableStateOf(SunoProfileAndRoyaltySplitEngine.loadSplitBuilds(context)) }
    var latestBuild by remember { mutableStateOf<SunoRoyaltySplitBuildRecord?>(splitBuilds.firstOrNull()) }
    var chainSummary by remember { mutableStateOf(SunoProfileAndRoyaltySplitEngine.verifySunoSplitBuildChain(context)) }

    // Auto Song-to-IP Pipeline State
    var creatorNameInput by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_FULL_NAME) }
    var creatorWalletInput by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var humanLyricsInput by remember {
        mutableStateOf("Original human-written verses, choruses, vocal cadence, and 432/528 Hz arrangement by Leonard Garcia / Anika Inc.")
    }
    var secondaryRoyaltyBpsInput by remember { mutableStateOf("1000") }
    var isBatchConverting by remember { mutableStateOf(false) }
    var creatorIpAssets by remember { mutableStateOf(SunoAutoIpConverterEngine.loadCreatorIpAssets(context)) }
    var ipChainSummary by remember { mutableStateOf(SunoAutoIpConverterEngine.verifySunoAutoIpChain(context)) }
    var latestBatchResult by remember { mutableStateOf<SunoAutoIpBatchResult?>(null) }

    val grossUsd = grossRevenueInput.toDoubleOrNull() ?: 2500.0
    val distFeeBps = distFeeBpsInput.toIntOrNull()?.coerceIn(0, 5000) ?: 1500
    val masterPoolBps = ((masterSharePctInput.toDoubleOrNull() ?: 50.0).coerceIn(0.0, 100.0) * 100).toInt()
    val liveWaterfall = remember(parties, grossUsd, distFeeBps, masterPoolBps, selectedPlanTier, selectedAuthorship) {
        SunoProfileAndRoyaltySplitEngine.computeRoyaltyWaterfall(
            parties = parties,
            grossRevenueUsd = grossUsd,
            distributorFeeBps = distFeeBps,
            masterPoolShareBps = masterPoolBps,
            planTier = selectedPlanTier,
            authorshipMode = selectedAuthorship,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-Tab Selector Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SunoSplitSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(tab.tag),
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("suno_split_lazy_list"),
        ) {
            item(key = "suno_hero_card") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                            Text(
                                text = "Suno (@anikainc) Royalty Split Build Center",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = SunoProfileAndRoyaltySplitEngine.NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FinOsKpiPill(label = "Suno Tracks", value = "${tracks.size}", modifier = Modifier.weight(1f))
                            FinOsKpiPill(label = "Returned IP", value = "${creatorIpAssets.size}", modifier = Modifier.weight(1f))
                            FinOsKpiPill(label = "Split Builds", value = "${splitBuilds.size}", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            bannerMsg?.let { msg ->
                item(key = "suno_banner") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier.fillMaxWidth().testTag("suno_banner_card"),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = brand.emerald,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            when (activeTab) {
                SunoSplitSubTab.PROFILE_SYNC -> {
                    item(key = "suno_live_connector") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "LIVE CONNECTOR: HTTPS://SUNO.COM/@ANIKAINC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = customSunoUrlInput,
                                    onValueChange = { customSunoUrlInput = it },
                                    label = { Text("Suno Profile or Song URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("suno_url_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            isSyncing = true
                                            scope.launch {
                                                val res = SunoProfileAndRoyaltySplitEngine.fetchLiveSunoProfileOrSong(
                                                    context = context,
                                                    targetUrl = customSunoUrlInput,
                                                    transport = transport,
                                                )
                                                liveSyncResult = res
                                                tracks = SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context)
                                                isSyncing = false
                                                bannerMsg = res.diagnosticSummary
                                            }
                                        },
                                        enabled = !isSyncing,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_sync_btn"),
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Text("  Sync @anikainc")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenUrl(SunoProfileAndRoyaltySplitEngine.normalizeSunoUrl(customSunoUrlInput)) },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_open_browser_btn"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("  Open Suno")
                                    }
                                }
                            }
                        }
                    }

                    liveSyncResult?.let { sync ->
                        item(key = "suno_sync_result_item") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sync.reachable) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("suno_sync_result_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(sync.diagnosticSummary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    if (sync.ogTitle.isNotBlank()) {
                                        Text("OpenGraph Title: ${sync.ogTitle}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (sync.ogDescription.isNotBlank()) {
                                        Text(sync.ogDescription, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Synced at ${sync.syncedAtUtc} • URL: ${sync.targetUrl}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    item(key = "suno_import_custom_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("BIND NEW SUNO TRACK FOR ROYALTY SPLIT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = customTrackTitleInput,
                                        onValueChange = { customTrackTitleInput = it },
                                        label = { Text("Track Title") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.6f).testTag("suno_new_title_input"),
                                    )
                                    OutlinedTextField(
                                        value = customIsrcInput,
                                        onValueChange = { customIsrcInput = it },
                                        label = { Text("ISRC") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.4f),
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val updated = SunoProfileAndRoyaltySplitEngine.upsertCatalogTrack(
                                            context = context,
                                            title = customTrackTitleInput.ifBlank { "Anika Suno Release" },
                                            sunoUrl = customSunoUrlInput,
                                            planTier = selectedPlanTier,
                                            authorshipMode = selectedAuthorship,
                                            isrcCode = customIsrcInput,
                                        )
                                        tracks = updated
                                        selectedTrackId = updated.first().trackId
                                        customTrackTitleInput = ""
                                        bannerMsg = "Wired track '${updated.first().title}' into Suno @anikainc royalty catalog."
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("suno_bind_track_btn"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Bind Suno Track to Split Workspace")
                                }
                            }
                        }
                    }

                    item(key = "suno_catalog_header") {
                        Text(
                            text = "Verified @anikainc Catalog (${tracks.size} tracks) — Tap to Select Active Track",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    items(tracks, key = { it.trackId }) { track ->
                        val isSelected = track.trackId == activeTrack.trackId
                        Surface(
                            onClick = {
                                selectedTrackId = track.trackId
                                customSunoUrlInput = track.sunoUrl
                                customIsrcInput = track.isrcCode
                                bannerMsg = "Selected '${track.title}' (${track.isrcCode})"
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isSelected) brand.emerald else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("suno_track_${track.trackId}"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(track.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text("${track.tuningHz} Hz • ${track.bpm} BPM", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                                Text("${track.genre} • ISRC: ${track.isrcCode} • ~${track.estimatedStreams} streams", style = MaterialTheme.typography.bodySmall)
                                Text("${track.planTier.label} • ${track.verifiedSourceLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                SunoSplitSubTab.SPLIT_BUILDER -> {
                    item(key = "suno_rights_gate_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ACTIVE TRACK: ${activeTrack.title} (${activeTrack.isrcCode})", style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                                Text("Suno Commercial Plan Clearance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SunoPlanTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = selectedPlanTier == tier,
                                            onClick = { selectedPlanTier = tier },
                                            label = { Text(tier.code) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("suno_plan_${tier.code}"),
                                        )
                                    }
                                }
                                Text(selectedPlanTier.summary, style = MaterialTheme.typography.bodySmall)

                                Text("USCO / ASCAP / BMI / MLC Authorship Gate", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SunoAuthorshipMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = selectedAuthorship == mode,
                                            onClick = { selectedAuthorship = mode },
                                            label = { Text(mode.label.substringBefore(":")) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("suno_auth_${mode.name}"),
                                        )
                                    }
                                }
                                Text(selectedAuthorship.summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    item(key = "suno_preset_and_waterfall_inputs") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("ROYALTY SPLIT PRESETS & WATERFALL INPUTS", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SplitPresetKind.entries.forEach { preset ->
                                        FilterChip(
                                            selected = selectedPreset == preset,
                                            onClick = {
                                                selectedPreset = preset
                                                parties = SunoProfileAndRoyaltySplitEngine.presetParties(preset)
                                            },
                                            label = { Text(preset.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("suno_preset_${preset.name}"),
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = grossRevenueInput,
                                        onValueChange = { grossRevenueInput = it },
                                        label = { Text("Gross $") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.4f).testTag("suno_gross_input"),
                                    )
                                    OutlinedTextField(
                                        value = distFeeBpsInput,
                                        onValueChange = { distFeeBpsInput = it },
                                        label = { Text("Dist bps") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.3f),
                                    )
                                    OutlinedTextField(
                                        value = masterSharePctInput,
                                        onValueChange = { masterSharePctInput = it },
                                        label = { Text("Master %") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.3f),
                                    )
                                }

                                parties.forEachIndexed { idx, p ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${p.displayName} • ${p.role.label} (${p.proSociety.label})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedTextField(
                                                    value = p.masterShareBps.toString(),
                                                    onValueChange = { v ->
                                                        val bps = v.toIntOrNull()?.coerceIn(0, 10_000) ?: 0
                                                        parties = parties.toMutableList().also { list -> list[idx] = p.copy(masterShareBps = bps) }
                                                    },
                                                    label = { Text("Master bps") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                OutlinedTextField(
                                                    value = p.publishingShareBps.toString(),
                                                    onValueChange = { v ->
                                                        val bps = v.toIntOrNull()?.coerceIn(0, 10_000) ?: 0
                                                        parties = parties.toMutableList().also { list -> list[idx] = p.copy(publishingShareBps = bps) }
                                                    },
                                                    label = { Text("Publishing bps") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val rec = SunoProfileAndRoyaltySplitEngine.buildSunoRoyaltySplitBuild(
                                            context = context,
                                            trackTitle = activeTrack.title,
                                            sunoUrl = activeTrack.sunoUrl,
                                            planTier = selectedPlanTier,
                                            authorshipMode = selectedAuthorship,
                                            isrcCode = activeTrack.isrcCode,
                                            parties = parties,
                                            grossRevenueUsd = grossUsd,
                                            distributorFeeBps = distFeeBps,
                                            masterPoolShareBps = masterPoolBps,
                                        )
                                        latestBuild = rec
                                        splitBuilds = SunoProfileAndRoyaltySplitEngine.loadSplitBuilds(context)
                                        chainSummary = SunoProfileAndRoyaltySplitEngine.verifySunoSplitBuildChain(context)
                                        bannerMsg = "Compiled ${rec.buildId} for '${rec.trackTitle}' • Base 8453: ${rec.predictedBaseSplitAddress.take(12)}..."
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("suno_build_split_btn"),
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Build Split Sheet, Base 8453 Contract & DDEX")
                                }
                            }
                        }
                    }

                    item(key = "suno_waterfall_preview_item") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (liveWaterfall.isFullyBalanced && liveWaterfall.commercialCleared) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().testTag("suno_waterfall_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (liveWaterfall.isFullyBalanced) brand.emerald else brand.amber, modifier = Modifier.size(18.dp))
                                    Text(liveWaterfall.clearanceSummary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Master Pool: $${String.format(Locale.US, "%,.2f", liveWaterfall.masterPoolUsd)} • Publishing Pool: $${String.format(Locale.US, "%,.2f", liveWaterfall.publishingPoolUsd)} • Dist Fee: $${String.format(Locale.US, "%,.2f", liveWaterfall.distributorFeeUsd)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                liveWaterfall.partyLines.forEach { line ->
                                    Text(
                                        "• ${line.displayName}: $${String.format(Locale.US, "%,.2f", line.totalPayoutUsd)} (${line.masterShareBps / 100.0}% M / ${line.publishingShareBps / 100.0}% P)",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }

                SunoSplitSubTab.AUTO_SONG_TO_IP -> {
                    item(key = "suno_auto_ip_controls_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "AUTO SONG → CREATOR IP PIPELINE (UCC ART. 12 • C2PA • USCO • BASE 8453)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(SunoAutoIpConverterEngine.NOTICE, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(
                                    value = creatorNameInput,
                                    onValueChange = { creatorNameInput = it },
                                    label = { Text("Creator / Claimant Legal Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("suno_ip_creator_name_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = creatorWalletInput,
                                        onValueChange = { creatorWalletInput = it },
                                        label = { Text("Return Base Wallet (0x...)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.68f).testTag("suno_ip_wallet_input"),
                                    )
                                    OutlinedTextField(
                                        value = secondaryRoyaltyBpsInput,
                                        onValueChange = { secondaryRoyaltyBpsInput = it },
                                        label = { Text("ERC-2981 bps") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.32f),
                                    )
                                }
                                OutlinedTextField(
                                    value = humanLyricsInput,
                                    onValueChange = { humanLyricsInput = it },
                                    label = { Text("Human Authorship / Lyrics & DAW Evidence (for USCO Form PA/SR)") },
                                    modifier = Modifier.fillMaxWidth().testTag("suno_ip_evidence_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val rec = SunoAutoIpConverterEngine.convertSongToCreatorIp(
                                                context = context,
                                                input = SunoAutoIpConversionInput(
                                                    track = activeTrack.copy(planTier = selectedPlanTier, authorshipMode = selectedAuthorship),
                                                    creatorFullName = creatorNameInput,
                                                    creatorWalletAddress = creatorWalletInput,
                                                    humanLyricsNotes = humanLyricsInput,
                                                    secondaryRoyaltyBps = secondaryRoyaltyBpsInput.toIntOrNull() ?: 1000,
                                                ),
                                            )
                                            creatorIpAssets = SunoAutoIpConverterEngine.loadCreatorIpAssets(context)
                                            ipChainSummary = SunoAutoIpConverterEngine.verifySunoAutoIpChain(context)
                                            bannerMsg = "Converted '${rec.songTitle}' -> ${rec.ipAssetId} (${rec.uccArticle12CerId}) returned to $creatorNameInput."
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_convert_one_ip_btn"),
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("  Convert '${activeTrack.title.take(12)}'")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            isBatchConverting = true
                                            scope.launch {
                                                val res = SunoAutoIpConverterEngine.syncAndAutoConvertCatalogToCreatorIp(
                                                    context = context,
                                                    targetUrl = customSunoUrlInput,
                                                    transport = transport,
                                                    creatorFullName = creatorNameInput,
                                                    creatorWalletAddress = creatorWalletInput,
                                                    secondaryRoyaltyBps = secondaryRoyaltyBpsInput.toIntOrNull() ?: 1000,
                                                )
                                                latestBatchResult = res
                                                tracks = SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context)
                                                creatorIpAssets = SunoAutoIpConverterEngine.loadCreatorIpAssets(context)
                                                ipChainSummary = SunoAutoIpConverterEngine.verifySunoAutoIpChain(context)
                                                isBatchConverting = false
                                                bannerMsg = res.batchSummary
                                            }
                                        },
                                        enabled = !isBatchConverting,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_batch_auto_ip_btn"),
                                    ) {
                                        if (isBatchConverting) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Text("  Auto-Convert All")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val payload = SunoAutoIpConverterEngine.buildPortfolioExportPayload(context)
                                        val csvDoc = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.CSV, "suno_creator_ip_portfolio")
                                        onCopyText(csvDoc.fileName, csvDoc.content)
                                        bannerMsg = "Exported ${creatorIpAssets.size} Creator IP Asset(s) to CSV & copied."
                                    },
                                    enabled = creatorIpAssets.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("suno_ip_export_csv_btn"),
                                ) {
                                    Text("Export Returned IP Portfolio (CSV)")
                                }
                            }
                        }
                    }

                    latestBatchResult?.let { batch ->
                        item(key = "suno_auto_ip_batch_summary") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = brand.emeraldContainer,
                                modifier = Modifier.fillMaxWidth().testTag("suno_auto_ip_batch_card"),
                            ) {
                                Text(
                                    text = batch.batchSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    if (creatorIpAssets.isEmpty()) {
                        item(key = "suno_ip_empty_state") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("suno_ip_empty_card"),
                            ) {
                                Text(
                                    text = "No songs converted to IP yet. Tap Convert or Auto-Convert All to lock SHA-256 fingerprints, C2PA provenance, UCC Art. 12 CER control, USCO Form PA/SR disclosures, and Base 8453 ERC-721 deeds.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    } else {
                        items(creatorIpAssets, key = { it.ipAssetId }) { asset ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (asset.commercialCleared) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("suno_ip_asset_${asset.ipAssetId}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${asset.songTitle} (${asset.ipAssetId})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text("USCO ${asset.uscoReadinessScore}/100", style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${asset.classification.label} • ${asset.copyrightFormTarget}", style = MaterialTheme.typography.bodySmall)
                                    Text("CER: ${asset.uccArticle12CerId} • Base 8453: ${asset.predictedBaseIpContractAddress.take(18)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Text("SHA-256: ${asset.contentFingerprintSha256.take(24)}... • Return Royalty: ${asset.secondaryRoyaltyBps / 100.0}%", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("IP Ownership Certificate (${asset.ipAssetId})", asset.creatorIpCertificateMarkdown)
                                                bannerMsg = "Copied Creator IP Certificate for '${asset.songTitle}'."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_ip_copy_cert_${asset.trackId}"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("  Certificate")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("Base 8453 Mint Calldata (${asset.ipAssetId})", asset.mintIpAssetCalldataHex)
                                                bannerMsg = "Copied mintIpAsset() calldata for '${asset.songTitle}'."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("  Mint Calldata")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SunoSplitSubTab.ARTIFACTS_LEDGER -> {
                    val built = latestBuild
                    if (built == null) {
                        item(key = "suno_no_build_yet") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth().testTag("suno_empty_build_card"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("No Split Package Built Yet", fontWeight = FontWeight.Bold)
                                    Text("Select a track from suno.com/@anikainc and click 'Build Split Sheet, Base 8453 Contract & DDEX' in Royalty Split Builder.", style = MaterialTheme.typography.bodySmall)
                                    Button(
                                        onClick = { activeTab = SunoSplitSubTab.SPLIT_BUILDER },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("Go to Royalty Split Builder")
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "suno_build_artifact_card_item") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("suno_build_artifact_card"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("BASE 8453 ONCHAIN SPLIT & LEGAL ARTIFACTS — ${built.buildId}", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                    Text("Track: ${built.trackTitle} (${built.isrcCode})", fontWeight = FontWeight.Bold)
                                    Text("Predicted Base 8453 Split: ${built.predictedBaseSplitAddress}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Text("Est. Deploy Gas: ~$${String.format(Locale.US, "%.4f", built.estimatedDeployUsd)} USD • ${SunoProfileAndRoyaltySplitEngine.BASE_ZEROX_SPLITS_V2_PULL_FACTORY_HINT}", style = MaterialTheme.typography.bodySmall)
                                    Text("0xSplits V2 Calldata: ${built.createSplitCalldataHex.take(54)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("Solidity Split Contract", built.solidityContractSource)
                                                bannerMsg = "Copied Solidity contract (${built.buildId})."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_copy_solidity_btn"),
                                        ) {
                                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("  Copy Solidity")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onCopyText("Music Split Sheet", built.splitSheetMarkdown)
                                                bannerMsg = "Copied legal Music Royalty Split Sheet."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_copy_splitsheet_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("  Copy Split Sheet")
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val payload = SunoProfileAndRoyaltySplitEngine.buildExportPayload(built)
                                                val doc = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.CSV, "suno_anikainc_split")
                                                onCopyText(doc.fileName, doc.content)
                                                bannerMsg = "Built ${doc.fileName} (${doc.content.length} chars) & copied to clipboard."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_export_csv_btn"),
                                        ) {
                                            Text("Copy CSV Report")
                                        }
                                        Button(
                                            onClick = onOpenExportCenter,
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("suno_open_export_center_btn"),
                                        ) {
                                            Text("Open Export Center")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(splitBuilds, key = { it.buildId }) { b ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${b.buildId} • ${b.trackTitle}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text("Gross $${String.format(Locale.US, "%,.2f", b.grossRevenueUsd)} • ${b.waterfall.clearanceSummary}", style = MaterialTheme.typography.bodySmall)
                                    Text("SHA: ${b.recordSha256.take(24)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                                IconButton(
                                    onClick = {
                                        onCopyText("DDEX/CWR JSON", b.ddexCwrJson)
                                        bannerMsg = "Copied DDEX/CWR JSON for ${b.buildId}."
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy DDEX JSON")
                                }
                            }
                        }
                    }
                }
            }

            item(key = "suno_chain_footer") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${chainSummary.message} | ${ipChainSummary.message}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.testTag("suno_chain_footer"),
                    )
                }
            }
        }
    }
}
