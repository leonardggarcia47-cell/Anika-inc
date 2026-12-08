package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.MusicArrangementEntity
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicContributorCreditEntity
import com.example.data.model.MusicRevisionHistoryEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.nexus.MusicAssetRegistryUiState
import com.example.nexus.MusicRegistryTab
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MusicAssetRegistryScreen(
    state: MusicAssetRegistryUiState,
    onSelectTab: (MusicRegistryTab) -> Unit,
    onSelectAsset: (String) -> Unit,
    onAttachAudioMaster: (assetId: String, uri: Uri, format: String) -> Unit,
    onUpdateMetadata: (
        assetId: String,
        releaseType: String,
        bpm: Int,
        musicalKey: String,
        isrcCode: String,
        upcCode: String,
        publishingIdentifier: String,
        coverArtUrl: String,
        musicVideoUrl: String,
        compositionOwnership: String,
        masterRecordingOwnership: String,
        blockchainRef: String?,
    ) -> Unit,
    onAddAlternateArrangement: (
        assetId: String,
        title: String,
        performers: String,
        lyricsText: String,
        productionNotes: String,
    ) -> Unit,
    onRecordRoyaltyEntry: (
        assetId: String,
        recipientName: String,
        revenueSource: String,
        amountUsd: Double,
        txReference: String,
    ) -> Unit,
    onExportJson: (assetId: String) -> Unit,
    onStageInIpValuation: (
        trackTitle: String,
        owner: String,
        regId: String,
        ownerValueUsd: Double,
        askingUsd: Double,
    ) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onOpenIpComparison: () -> Unit,
    onOpenSoundLab: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedAsset = remember(state.musicAssets, state.selectedAssetId) {
        state.musicAssets.find { it.id == state.selectedAssetId } ?: state.musicAssets.firstOrNull()
    }
    val assetArrangements = remember(state.arrangements, selectedAsset?.id) {
        val id = selectedAsset?.id ?: return@remember emptyList()
        state.arrangements.filter { it.assetId == id }
    }
    val assetCredits = remember(state.contributorCredits, selectedAsset?.id) {
        val id = selectedAsset?.id ?: return@remember emptyList()
        state.contributorCredits.filter { it.assetId == id }
    }
    val assetRevisions = remember(state.revisions, selectedAsset?.id) {
        val id = selectedAsset?.id ?: return@remember emptyList()
        state.revisions.filter { it.assetId == id }
    }
    val assetRoyalties = remember(state.royalties, selectedAsset?.id) {
        val id = selectedAsset?.id ?: return@remember emptyList()
        state.royalties.filter { it.assetId == id }
    }

    var showEditMetadataDialog by remember { mutableStateOf(false) }
    var showAddArrangementDialog by remember { mutableStateOf(false) }
    var showRecordRoyaltyDialog by remember { mutableStateOf(false) }
    var showStageIpDialog by remember { mutableStateOf(false) }
    var pendingUploadFormat by remember { mutableStateOf("WAV") }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val asset = selectedAsset ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            onAttachAudioMaster(asset.id, uri, pendingUploadFormat)
        }
    }

    LaunchedEffect(state.lastBannerMessage, state.lastErrorMessage) {
        state.lastBannerMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
        state.lastErrorMessage?.let {
            snackbarHostState.showSnackbar("Error: $it", duration = SnackbarDuration.Long)
            onDismissMessages()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_asset_registry_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Top Header + Asset Selector + Section Tabs
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LibraryMusic,
                                contentDescription = "Anika Inc Music Asset Registry",
                                tint = brand.cyan,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ANIKA INC — MUSIC ASSET REGISTRY",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "90s Southern Hip-Hop × West Coast Heavy",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenIpComparison,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("music_registry_open_ip_comp_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("IP Value")
                        }
                    }

                    // Asset Selector Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.musicAssets.forEach { asset ->
                            FilterChip(
                                selected = selectedAsset?.id == asset.id,
                                onClick = { onSelectAsset(asset.id) },
                                label = { Text(asset.trackTitle) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("music_asset_selector_${asset.id}"),
                            )
                        }
                    }

                    // 4 Section Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MusicRegistryTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.title) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("music_registry_tab_${tab.name}"),
                            )
                        }
                    }
                }
            }

            if (selectedAsset == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Loading Music Catalog Registry…",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                            .testTag("music_registry_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (state.activeTab) {
                            MusicRegistryTab.OVERVIEW -> {
                                item(key = "overview_hero") {
                                    MusicOverviewHeroCard(
                                        asset = selectedAsset,
                                        onEditMetadata = { showEditMetadataDialog = true },
                                        onStageInIpValuation = { showStageIpDialog = true },
                                        onExportJson = { onExportJson(selectedAsset.id) },
                                    )
                                }
                                item(key = "overview_ownership") {
                                    MusicOwnershipAndLinksCard(
                                        asset = selectedAsset,
                                        onOpenUrl = onOpenUrl,
                                    )
                                }
                                item(key = "overview_tech_positioning") {
                                    MusicTechPositioningCard(asset = selectedAsset)
                                }
                                state.exportedJsonPreview?.let { json ->
                                    item(key = "exported_json_preview") {
                                        ExportedJsonPreviewCard(
                                            json = json,
                                            onCopyJson = {
                                                onCopyText("${selectedAsset.trackTitle} JSON", json)
                                            },
                                        )
                                    }
                                }
                            }

                            MusicRegistryTab.ARRANGEMENTS -> {
                                item(key = "arrangements_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Arrangements & Preserved Lyrics (${assetArrangements.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "The original Anika Inc song is preserved separately and never overwritten by derivative cuts.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Button(
                                            onClick = { showAddArrangementDialog = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("music_add_arrangement_btn"),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Cut")
                                        }
                                    }
                                }
                                items(assetArrangements, key = { it.id }) { arrangement ->
                                    ArrangementCard(arrangement = arrangement)
                                }
                            }

                            MusicRegistryTab.AUDIO_MASTER -> {
                                item(key = "audio_master_panel") {
                                    AudioMasterUploadCard(
                                        asset = selectedAsset,
                                        onPickWav = {
                                            pendingUploadFormat = "WAV"
                                            audioPickerLauncher.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*"))
                                        },
                                        onPickMp3 = {
                                            pendingUploadFormat = "MP3"
                                            audioPickerLauncher.launch(arrayOf("audio/mpeg", "audio/*"))
                                        },
                                        onCopySha256 = {
                                            onCopyText("SHA-256 Provenance", selectedAsset.digitalProvenanceSha256)
                                        },
                                        onOpenSoundLab = onOpenSoundLab,
                                    )
                                }
                            }

                            MusicRegistryTab.PROVENANCE -> {
                                item(key = "credits_header") {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.People, contentDescription = null, tint = brand.cyan)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Artist & Production Credits (${assetCredits.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                if (assetCredits.isEmpty()) {
                                    item(key = "credits_empty") {
                                        Text(
                                            text = "Select the integrated asset 'Anika Inc — Southern West Coast Heavy' to view the full 6-party performance and production roster.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    items(assetCredits, key = { it.id }) { credit ->
                                        ContributorCreditCard(credit = credit)
                                    }
                                }

                                item(key = "royalty_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Payments, contentDescription = null, tint = brand.emerald)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Royalty & Revenue Ledger (${assetRoyalties.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showRecordRoyaltyDialog = true },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("music_log_royalty_btn"),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Log Entry")
                                        }
                                    }
                                }
                                items(assetRoyalties, key = { it.id }) { royalty ->
                                    RoyaltyLedgerCard(royalty = royalty)
                                }

                                item(key = "revisions_header") {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.History, contentDescription = null, tint = brand.violet)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Version & Revision History (${assetRevisions.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                items(assetRevisions, key = { it.id }) { rev ->
                                    RevisionHistoryCard(revision = rev)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditMetadataDialog && selectedAsset != null) {
        EditMusicMetadataDialog(
            asset = selectedAsset,
            onDismiss = { showEditMetadataDialog = false },
            onSave = { releaseType, bpm, key, isrc, upc, pubId, cover, video, compOwn, masterOwn, chainRef ->
                onUpdateMetadata(
                    selectedAsset.id,
                    releaseType,
                    bpm,
                    key,
                    isrc,
                    upc,
                    pubId,
                    cover,
                    video,
                    compOwn,
                    masterOwn,
                    chainRef,
                )
                showEditMetadataDialog = false
            },
        )
    }

    if (showAddArrangementDialog && selectedAsset != null) {
        AddArrangementDialog(
            assetTitle = selectedAsset.trackTitle,
            onDismiss = { showAddArrangementDialog = false },
            onSave = { title, performers, lyrics, notes ->
                onAddAlternateArrangement(selectedAsset.id, title, performers, lyrics, notes)
                showAddArrangementDialog = false
            },
        )
    }

    if (showRecordRoyaltyDialog && selectedAsset != null) {
        RecordRoyaltyDialog(
            onDismiss = { showRecordRoyaltyDialog = false },
            onSave = { recipient, source, amount, ref ->
                onRecordRoyaltyEntry(selectedAsset.id, recipient, source, amount, ref)
                showRecordRoyaltyDialog = false
            },
        )
    }

    if (showStageIpDialog && selectedAsset != null) {
        StageMusicInIpValuationDialog(
            asset = selectedAsset,
            onDismiss = { showStageIpDialog = false },
            onConfirm = { ownerVal, asking ->
                onStageInIpValuation(
                    selectedAsset.trackTitle,
                    "${selectedAsset.catalogOwner} / ${selectedAsset.organization}",
                    selectedAsset.publishingIdentifier,
                    ownerVal,
                    asking,
                )
                showStageIpDialog = false
            },
        )
    }
}

@Composable
private fun MusicOverviewHeroCard(
    asset: MusicAssetEntity,
    onEditMetadata: () -> Unit,
    onStageInIpValuation: () -> Unit,
    onExportJson: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_overview_hero_${asset.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.trackTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Artists: ${asset.artistCredits}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.cyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Badge(containerColor = brand.violetContainer) {
                    Text(
                        text = asset.releaseType.uppercase(),
                        color = brand.violet,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = "Status: ${asset.status}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SpecRow("Organization", asset.organization)
            SpecRow("Catalog Owner", asset.catalogOwner)
            SpecRow("Label", asset.label)
            SpecRow("Genre", asset.genre)
            SpecRow("Production Direction", asset.productionDirection)
            SpecRow("Tempo / Key", "${asset.bpm} BPM • ${asset.musicalKey}")
            SpecRow("Frequencies", asset.frequencyReferences)
            SpecRow("Elements", asset.productionElements)
            SpecRow("Source Reference", asset.sourceTrackReference)

            // Honest Verification Status Badges (never overstated)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HonestStatusBadge(
                    label = if (asset.isBlockchainRecorded) "Blockchain: Recorded" else "Blockchain: Not Recorded",
                    isVerified = asset.isBlockchainRecorded,
                )
                HonestStatusBadge(
                    label = if (asset.isCopyrightRegistered) "Copyright: Registered" else "Copyright: Tracked Separately",
                    isVerified = asset.isCopyrightRegistered,
                )
                HonestStatusBadge(
                    label = if (asset.isValuationCertified) "Valuation: Certified" else "Valuation: Pending Certification",
                    isVerified = asset.isValuationCertified,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEditMetadata,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("music_edit_metadata_btn"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Info", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("music_export_json_btn"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JSON Spec", maxLines = 1)
                }
            }

            Button(
                onClick = onStageInIpValuation,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("music_stage_ip_valuation_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Stage Track in IP Valuation Matrix")
            }
        }
    }
}

@Composable
private fun HonestStatusBadge(label: String, isVerified: Boolean) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isVerified) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isVerified) brand.emerald.copy(alpha = 0.5f) else brand.amber.copy(alpha = 0.4f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isVerified) brand.emerald else brand.amber,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun MusicOwnershipAndLinksCard(
    asset: MusicAssetEntity,
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Intellectual Property, Publishing & Media Links",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            SpecRow("IP Classification", asset.ipClassification)
            SpecRow("Composition Ownership", asset.compositionOwnership)
            SpecRow("Master Recording", asset.masterRecordingOwnership)
            SpecRow("ISRC", asset.isrcCode)
            SpecRow("UPC", asset.upcCode)
            SpecRow("Publishing ID", asset.publishingIdentifier)
            SpecRow("Base Provenance Ref", asset.blockchainProvenanceRef ?: "Optional — Not yet linked")
            Text(
                text = asset.ownershipChainNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { if (asset.coverArtUrl.isNotBlank()) onOpenUrl(asset.coverArtUrl) },
                    enabled = asset.coverArtUrl.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cover Art", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { if (asset.musicVideoUrl.isNotBlank()) onOpenUrl(asset.musicVideoUrl) },
                    enabled = asset.musicVideoUrl.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Music Video", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MusicTechPositioningCard(asset: MusicAssetEntity) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Technology & Engineering Positioning",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = brand.emerald,
            )
            Text(
                text = asset.technologyPositioningSummary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Pillars: Independent technology • Engineering capability • Building the platform • Expanding the network • Advancing innovation • Technical leadership",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExportedJsonPreviewCard(
    json: String,
    onCopyJson: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_exported_json_card"),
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
                Text(
                    text = "Exportable JSON Metadata",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                OutlinedButton(
                    onClick = onCopyJson,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
            }
            Text(
                text = json,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            )
        }
    }
}

@Composable
private fun ArrangementCard(arrangement: MusicArrangementEntity) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (arrangement.isSourceOriginal) brand.amber.copy(alpha = 0.55f) else brand.cyan.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_arrangement_${arrangement.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = arrangement.arrangementTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Performers: ${arrangement.performers} • ${arrangement.versionTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (arrangement.isSourceOriginal) brand.amber else brand.cyan,
                    )
                }
                Badge(
                    containerColor = if (arrangement.isSourceOriginal) brand.amberContainer else brand.cyanContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (arrangement.isSourceOriginal) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = brand.amber)
                        }
                        Text(
                            text = if (arrangement.isSourceOriginal) "ORIGINAL PRESERVED" else arrangement.arrangementType,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (arrangement.isSourceOriginal) brand.amber else brand.cyan,
                        )
                    }
                }
            }

            Text(
                text = "Production Notes: ${arrangement.productionNotes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = arrangement.lyricsText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun AudioMasterUploadCard(
    asset: MusicAssetEntity,
    onPickWav: () -> Unit,
    onPickMp3: () -> Unit,
    onCopySha256: () -> Unit,
    onOpenSoundLab: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_audio_master_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = brand.cyan)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Master Recording Upload (MP3 / WAV)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Uses Android zero-permission Storage Access Framework (OpenDocument).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SpecRow("Current Format", asset.audioFormat)
            SpecRow("Stored URI", asset.audioMasterUri.ifBlank { "No audio master file attached yet" })

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Digital Provenance SHA-256 Digest",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                        Text(
                            text = asset.digitalProvenanceSha256,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    OutlinedButton(
                        onClick = onCopySha256,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy SHA-256", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPickWav,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("music_upload_wav_btn"),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Upload WAV", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickMp3,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("music_upload_mp3_btn"),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Upload MP3", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onOpenSoundLab,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("music_open_sound_lab_btn"),
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Sound Lab (432/528 Hz & MP3-to-WAV Converter)")
            }
        }
    }
}

@Composable
private fun ContributorCreditCard(credit: MusicContributorCreditEntity) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_credit_${credit.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = credit.contributorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Badge(containerColor = brand.cyanContainer) {
                    Text(
                        text = "${credit.royaltySplitPercent}% Split",
                        color = brand.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = credit.roleTitle,
                style = MaterialTheme.typography.bodySmall,
                color = brand.emerald,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = credit.vocalRegisterOrSpecialty,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Scope: ${credit.contributionScope} • ${credit.creditStatus}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RoyaltyLedgerCard(royalty: MusicRoyaltyRecordEntity) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = royalty.revenueSource,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$" + String.format(Locale.US, "%,.2f", royalty.amountUsd),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = brand.emerald,
                )
            }
            Text(
                text = "Recipient: ${royalty.recipientName} • Status: ${royalty.payoutStatus}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Ref: ${royalty.txReference}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun RevisionHistoryCard(revision: MusicRevisionHistoryEntity) {
    val brand = LocalAnikaBrandColors.current
    val dateLabel = remember(revision.timestampEpochMs) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(revision.timestampEpochMs))
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = revision.versionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = brand.violet,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = revision.changeSummary,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Author: ${revision.author} • SHA-256: ${revision.provenanceDigestSha256.take(16)}…",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.62f),
        )
    }
}

@Composable
private fun EditMusicMetadataDialog(
    asset: MusicAssetEntity,
    onDismiss: () -> Unit,
    onSave: (
        releaseType: String,
        bpm: Int,
        musicalKey: String,
        isrcCode: String,
        upcCode: String,
        publishingIdentifier: String,
        coverArtUrl: String,
        musicVideoUrl: String,
        compositionOwnership: String,
        masterRecordingOwnership: String,
        blockchainRef: String?,
    ) -> Unit,
) {
    var releaseType by remember { mutableStateOf(asset.releaseType) }
    var bpmText by remember { mutableStateOf(asset.bpm.toString()) }
    var musicalKey by remember { mutableStateOf(asset.musicalKey) }
    var isrc by remember { mutableStateOf(asset.isrcCode) }
    var upc by remember { mutableStateOf(asset.upcCode) }
    var pubId by remember { mutableStateOf(asset.publishingIdentifier) }
    var coverUrl by remember { mutableStateOf(asset.coverArtUrl) }
    var videoUrl by remember { mutableStateOf(asset.musicVideoUrl) }
    var compOwn by remember { mutableStateOf(asset.compositionOwnership) }
    var masterOwn by remember { mutableStateOf(asset.masterRecordingOwnership) }
    var chainRef by remember { mutableStateOf(asset.blockchainProvenanceRef ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Edit Music & Publishing Metadata", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(releaseType, { releaseType = it }, label = { Text("Release Type (Single / Album / EP)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bpmText, { bpmText = it }, label = { Text("Tempo (BPM)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(musicalKey, { musicalKey = it }, label = { Text("Musical Key") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(isrc, { isrc = it }, label = { Text("ISRC Code") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(upc, { upc = it }, label = { Text("UPC Code") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pubId, { pubId = it }, label = { Text("Publishing Identifier") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(coverUrl, { coverUrl = it }, label = { Text("Cover Art URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(videoUrl, { videoUrl = it }, label = { Text("Music Video URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(compOwn, { compOwn = it }, label = { Text("Composition Ownership") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(masterOwn, { masterOwn = it }, label = { Text("Master Recording Ownership") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chainRef, { chainRef = it }, label = { Text("Optional Base Provenance Reference") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                releaseType,
                                bpmText.toIntOrNull() ?: asset.bpm,
                                musicalKey,
                                isrc,
                                upc,
                                pubId,
                                coverUrl,
                                videoUrl,
                                compOwn,
                                masterOwn,
                                chainRef,
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Save Metadata")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddArrangementDialog(
    assetTitle: String,
    onDismiss: () -> Unit,
    onSave: (title: String, performers: String, lyrics: String, notes: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var performers by remember { mutableStateOf("Leonard Garcia, Anika, Sara, Nevaeh") }
    var lyrics by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("Alternate studio arrangement (original source preserved)") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Add Separate Arrangement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Original source arrangement for '$assetTitle' remains untouched.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(title, { title = it }, label = { Text("Arrangement Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(performers, { performers = it }, label = { Text("Performers") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(lyrics, { lyrics = it }, label = { Text("Lyrics / Sections") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Production Notes") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank() && lyrics.isNotBlank()) {
                                onSave(title, performers, lyrics, notes)
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Save Cut")
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordRoyaltyDialog(
    onDismiss: () -> Unit,
    onSave: (recipient: String, source: String, amountUsd: Double, ref: String) -> Unit,
) {
    var recipient by remember { mutableStateOf("Leonard Garcia / Anika Inc") }
    var source by remember { mutableStateOf("Streaming / Sync Royalty Statement") }
    var amountStr by remember { mutableStateOf("250.00") }
    var ref by remember { mutableStateOf("LOCAL-LEDGER-ENTRY") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Log Local Royalty Entry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Stored locally as RECORDED_LOCAL until verified payout settlement occurs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(recipient, { recipient = it }, label = { Text("Recipient") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(source, { source = it }, label = { Text("Revenue Source") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amountStr, { amountStr = it }, label = { Text("Amount (USD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ref, { ref = it }, label = { Text("Reference Note") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(recipient, source, amountStr.toDoubleOrNull() ?: 0.0, ref)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Record Entry")
                    }
                }
            }
        }
    }
}

@Composable
private fun StageMusicInIpValuationDialog(
    asset: MusicAssetEntity,
    onDismiss: () -> Unit,
    onConfirm: (ownerValueUsd: Double, askingUsd: Double) -> Unit,
) {
    var ownerValStr by remember { mutableStateOf("250000") }
    var askingStr by remember { mutableStateOf("350000") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Stage Track in IP Valuation Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Enter the owner-assigned value and asking price for '${asset.trackTitle}'. Estimates generated by the engine never replace owner-set pricing or certified appraisals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(ownerValStr, { ownerValStr = it }, label = { Text("Owner-Assigned Value (USD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(askingStr, { askingStr = it }, label = { Text("Asking Price (USD)") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(
                                ownerValStr.toDoubleOrNull() ?: 250000.0,
                                askingStr.toDoubleOrNull() ?: 350000.0,
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Stage IP Record")
                    }
                }
            }
        }
    }
}
