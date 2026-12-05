package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCodeTarget
import com.example.bridge.GrowthResearchBlueprint
import com.example.bridge.MuseCodeTarget
import com.example.data.model.AnikaSeedData
import com.example.data.model.CreatorLink
import com.example.data.model.CreatorProfile
import com.example.data.model.LinkCategory
import com.example.data.model.MusePartnershipPacket
import com.example.data.model.SocialFollowerDashboardState
import com.example.ui.AnikaUiState
import com.example.ui.LinksUiContent
import com.example.ui.components.AnikaProfileEditorDialog
import com.example.ui.components.AnikaTopHeader
import com.example.ui.components.CreatorLinkCard
import com.example.ui.components.DataRevenueCounterWidget
import com.example.ui.components.IdentityHeroCard
import com.example.ui.components.MusePartnershipLanesSection
import com.example.ui.components.SocialFollowerDashboardSection
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.DataRevenueWalletUiState

@Composable
fun HubScreen(
    uiState: AnikaUiState,
    isDarkTheme: Boolean,
    dataRevenueState: DataRevenueWalletUiState = DataRevenueWalletUiState(),
    onRefreshDataTelemetry: () -> Unit = {},
    onRecordManualDisclosure: (String, Double, Double, String, String) -> Unit = { _, _, _, _, _ -> },
    onImportJsonDisclosure: (String) -> Unit = {},
    onSavePartnerFeedUrl: (String) -> Unit = {},
    onSyncPartnerFeed: () -> Unit = {},
    onDeleteDisclosure: (String) -> Unit = {},
    onDismissDataRevenueError: () -> Unit = {},
    onToggleEditMode: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenQrCard: () -> Unit,
    onOpenInstagramQr: () -> Unit,
    onCopyEns: () -> Unit,
    onShareProfile: () -> Unit,
    onSelectCategory: (LinkCategory?) -> Unit,
    onInspectLink: (CreatorLink) -> Unit,
    onEditLink: (CreatorLink) -> Unit,
    onAddLink: () -> Unit,
    onToggleVisibility: (CreatorLink) -> Unit,
    onMoveLink: (Long, Boolean) -> Unit,
    onDeleteLink: (CreatorLink) -> Unit,
    onResetDefaults: () -> Unit,
    onExploreWorlds: () -> Unit,
    musePackets: List<MusePartnershipPacket> = MusePartnershipPacket.defaultPackets(),
    socialDashboardState: SocialFollowerDashboardState = SocialFollowerDashboardState(),
    onUpdateCompanyProfile: (CreatorProfile) -> Unit = {},
    onToggleMuseChecklistItem: (String, String) -> Unit = { _, _ -> },
    onUpdateMuseRoyaltySplit: (String, Double) -> Unit = { _, _ -> },
    onUpdateMuseOutreachDraft: (String, String) -> Unit = { _, _ -> },
    onSaveFacebookInstagramTotals: (Long, Long) -> Unit = { _, _ -> },
    onUpdateSocialQueueItemStatus: (String, String) -> Unit = { _, _ -> },
    onAddSocialQueueItem: (String, String) -> Unit = { _, _ -> },
    onToggleFacebookChecklistStep: (String) -> Unit = {},
    onSaveFacebookPagePackage: (String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onInjectFacebookPackageToHub: () -> Unit = {},
    onCheckFacebookPageAccess: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onRunHubBuildTool: (String) -> Unit = {},
    onSaveMetaChannelTotals: ((Long, Long, Long) -> Unit)? = null,
    onUpdateGrowthObjective: (String) -> Unit = {},
    onRun2MGrowthResearch: (String) -> Unit = {},
    onInject2MGrowthPlanToQueue: (GrowthResearchBlueprint) -> Unit = {},
    onAddFacebookConnectionTarget: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onAdvanceFacebookConnectionStatus: (String) -> Unit = {},
    onSelectMuseCodeTarget: (MuseCodeTarget) -> Unit = {},
    onUpdateMusePageIdInput: (String) -> Unit = {},
    onApproveAllReadyPostsForMuse: () -> Unit = {},
    onRunMuseBatchPublish: (String, String) -> Unit = { _, _ -> },
    onUpdateAdTopic: (String) -> Unit = {},
    onUpdateAdBudget: (Double) -> Unit = {},
    onUpdateAdAccountId: (String) -> Unit = {},
    onRunAdCampaign: (String, Double) -> Unit = { _, _ -> },
    onApproveAdCampaign: () -> Unit = {},
    onExecuteAdCampaign: (String, String) -> Unit = { _, _ -> },
    onRecordAdAttribution: (Double, Long, Long, Long, Double) -> Unit = { _, _, _, _, _ -> },
    onSelectAdCodeTarget: (AdCodeTarget) -> Unit = {},
    onInjectAdToQueue: (AdCampaignBlueprint) -> Unit = {},
    onCopyText: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showProfileEditor by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWide = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("hub_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                AnikaTopHeader(
                    profile = uiState.profile,
                    isEditMode = uiState.isEditMode,
                    onToggleEditMode = onToggleEditMode,
                    onOpenQrCard = onOpenQrCard,
                )
            }

            item(key = "hero") {
                IdentityHeroCard(
                    profile = uiState.profile,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onCopyEns = onCopyEns,
                    onOpenQrCard = onOpenQrCard,
                    onShareProfile = onShareProfile,
                    onOpenEditProfile = { showProfileEditor = true },
                )
            }

            item(key = "edit_toolbar") {
                AnimatedVisibility(visible = uiState.isEditMode) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Edit Links Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Tap any card to edit details, toggle visibility, reorder, or add custom links.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onAddLink,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_link_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_add_link))
                                }

                                OutlinedButton(
                                    onClick = onResetDefaults,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reset_defaults_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_reset_defaults))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "category_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Hubs") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_all"),
                    )
                    LinkCategory.entries.forEach { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = {
                                onSelectCategory(
                                    if (uiState.selectedCategory == category) null else category
                                )
                            },
                            label = { Text(category.title.substringBefore(" &")) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("filter_${category.name}"),
                        )
                    }
                }
            }

            item(key = "data_revenue_counter_widget") {
                DataRevenueCounterWidget(
                    state = dataRevenueState,
                    onRefreshTelemetry = onRefreshDataTelemetry,
                    onRecordManualDisclosure = onRecordManualDisclosure,
                    onImportJsonDisclosure = onImportJsonDisclosure,
                    onSavePartnerFeedUrl = onSavePartnerFeedUrl,
                    onSyncPartnerFeed = onSyncPartnerFeed,
                    onDeleteDisclosure = onDeleteDisclosure,
                    onDismissError = onDismissDataRevenueError,
                )
            }

            when (val content = uiState.linksContent) {
                LinksUiContent.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is LinksUiContent.Error -> {
                    item(key = "error") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = content.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(onClick = onResetDefaults) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restore Catalog")
                                }
                            }
                        }
                    }
                }

                is LinksUiContent.Ready -> {
                    val allLinks = content.links
                    val filteredByVisibility = if (uiState.isEditMode) {
                        allLinks
                    } else {
                        allLinks.filter { it.isVisible }
                    }

                    val categoriesToShow = if (uiState.selectedCategory != null) {
                        listOf(uiState.selectedCategory)
                    } else {
                        LinkCategory.entries
                    }

                    val anyVisible = categoriesToShow.any { cat ->
                        filteredByVisibility.any { it.category == cat.name }
                    }

                    if (!anyVisible) {
                        item(key = "empty_links") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, brand.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LinkOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No active links in this view",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Tap Edit Links to add a link or reveal hidden items.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        categoriesToShow.forEach { category ->
                            val categoryLinks = filteredByVisibility.filter { it.category == category.name }
                            if (categoryLinks.isNotEmpty()) {
                                item(key = "section_header_${category.name}") {
                                    SectionHeader(
                                        category = category,
                                        showArchitectureTag = category == LinkCategory.ONCHAIN_IP,
                                    )
                                }

                                if (category == LinkCategory.VISUAL_WORLDS) {
                                    item(key = "worlds_banner") {
                                        VisualWorldsBannerCard(onExploreWorlds = onExploreWorlds)
                                    }
                                }

                                if (isWide && categoryLinks.size > 1) {
                                    val chunked = categoryLinks.chunked(2)
                                    items(
                                        count = chunked.size,
                                        key = { rowIdx -> "wide_${category.name}_$rowIdx" },
                                    ) { rowIdx ->
                                        val rowItems = chunked[rowIdx]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            rowItems.forEach { link ->
                                                val globalIdx = allLinks.indexOfFirst { it.id == link.id }
                                                CreatorLinkCard(
                                                    link = link,
                                                    isEditMode = uiState.isEditMode,
                                                    canMoveUp = globalIdx > 0,
                                                    canMoveDown = globalIdx in 0 until allLinks.lastIndex,
                                                    onClick = { onInspectLink(link) },
                                                    onQrClick = onOpenInstagramQr,
                                                    onToggleVisibility = { onToggleVisibility(link) },
                                                    onMoveUp = { onMoveLink(link.id, true) },
                                                    onMoveDown = { onMoveLink(link.id, false) },
                                                    onEdit = { onEditLink(link) },
                                                    onDelete = { onDeleteLink(link) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (rowItems.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else {
                                    items(
                                        count = categoryLinks.size,
                                        key = { idx -> "link_${categoryLinks[idx].id}" },
                                    ) { idx ->
                                        val link = categoryLinks[idx]
                                        val globalIdx = allLinks.indexOfFirst { it.id == link.id }
                                        CreatorLinkCard(
                                            link = link,
                                            isEditMode = uiState.isEditMode,
                                            canMoveUp = globalIdx > 0,
                                            canMoveDown = globalIdx in 0 until allLinks.lastIndex,
                                            onClick = { onInspectLink(link) },
                                            onQrClick = onOpenInstagramQr,
                                            onToggleVisibility = { onToggleVisibility(link) },
                                            onMoveUp = { onMoveLink(link.id, true) },
                                            onMoveDown = { onMoveLink(link.id, false) },
                                            onEdit = { onEditLink(link) },
                                            onDelete = { onDeleteLink(link) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "muse_partnership_lanes") {
                MusePartnershipLanesSection(
                    packets = musePackets,
                    onToggleChecklistItem = onToggleMuseChecklistItem,
                    onUpdateRoyaltySplit = onUpdateMuseRoyaltySplit,
                    onUpdateOutreachDraft = onUpdateMuseOutreachDraft,
                    onCopyText = onCopyText,
                )
            }

            item(key = "social_follower_dashboard") {
                SocialFollowerDashboardSection(
                    state = socialDashboardState,
                    onSaveFacebookInstagramTotals = onSaveFacebookInstagramTotals,
                    onUpdateQueueItemStatus = onUpdateSocialQueueItemStatus,
                    onAddQueueItem = onAddSocialQueueItem,
                    onCopyText = onCopyText,
                    onToggleFacebookChecklistStep = onToggleFacebookChecklistStep,
                    onSaveFacebookPagePackage = onSaveFacebookPagePackage,
                    onInjectFacebookPackageToHub = onInjectFacebookPackageToHub,
                    onCheckFacebookPageAccess = onCheckFacebookPageAccess,
                    onOpenExternalUrl = onOpenExternalUrl,
                    onRunHubBuildTool = onRunHubBuildTool,
                    onSaveMetaChannelTotals = onSaveMetaChannelTotals,
                    onUpdateGrowthObjective = onUpdateGrowthObjective,
                    onRun2MGrowthResearch = onRun2MGrowthResearch,
                    onInject2MGrowthPlanToQueue = onInject2MGrowthPlanToQueue,
                    onAddFacebookConnectionTarget = onAddFacebookConnectionTarget,
                    onAdvanceFacebookConnectionStatus = onAdvanceFacebookConnectionStatus,
                    onSelectMuseCodeTarget = onSelectMuseCodeTarget,
                    onUpdateMusePageIdInput = onUpdateMusePageIdInput,
                    onApproveAllReadyPostsForMuse = onApproveAllReadyPostsForMuse,
                    onRunMuseBatchPublish = onRunMuseBatchPublish,
                    onUpdateAdTopic = onUpdateAdTopic,
                    onUpdateAdBudget = onUpdateAdBudget,
                    onUpdateAdAccountId = onUpdateAdAccountId,
                    onRunAdCampaign = onRunAdCampaign,
                    onApproveAdCampaign = onApproveAdCampaign,
                    onExecuteAdCampaign = onExecuteAdCampaign,
                    onRecordAdAttribution = onRecordAdAttribution,
                    onSelectAdCodeTarget = onSelectAdCodeTarget,
                    onInjectAdToQueue = onInjectAdToQueue,
                )
            }

            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.footer_primary),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.footer_secondary),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (showProfileEditor) {
            AnikaProfileEditorDialog(
                profile = uiState.profile,
                onDismiss = { showProfileEditor = false },
                onSaveProfile = { updated ->
                    onUpdateCompanyProfile(updated)
                    showProfileEditor = false
                },
                onCopyText = onCopyText,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    category: LinkCategory,
    showArchitectureTag: Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (showArchitectureTag) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = stringResource(R.string.base_mainnet_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (category == LinkCategory.SOUND_CATALOG) brand.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VisualWorldsBannerCard(
    onExploreWorlds: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onExploreWorlds)
            .testTag("visual_worlds_banner"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_visual_worlds),
                contentDescription = stringResource(R.string.cd_visual_worlds),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                brand.heroScrimTop,
                                brand.heroScrimBottom,
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.violetContainer.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = "ANIKA INCORPORATED • VISUAL WORLDS",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Animated Series & Creative Projects",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tap to explore episodic animation arcs & character codex",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
