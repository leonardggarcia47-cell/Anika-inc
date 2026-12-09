package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.FirestoreCloudSyncRepository
import com.example.ui.BaseTxVerifierUiState
import com.example.ui.CloudCollectionState
import com.example.ui.CoinbaseInfraUiState
import com.example.ui.Gen5CloudViewModel
import com.example.ui.SkillGenUiState
import com.example.ui.components.AnikaToolsDeckCard
import com.example.ui.components.AnikaWebPortalSection
import com.example.ui.components.CoinbaseInfraTelemetryCard
import com.example.ui.components.CorporatePartnershipBranchCard
import com.example.ui.components.Gen5TradingSkillsCard
import com.example.ui.components.PartnershipAgreementCard
import com.example.ui.components.SelfPublisherCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaWebPortalBuilder
import com.example.wallet.GoogleAuthManager
import com.example.wallet.SelfPublisherBundleReport
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.SelfPublisherEngine
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

data class CloudAuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String,
)

@Composable
fun Gen5CloudPortalScreen(
    authenticatedUser: CloudAuthUserInfo?,
    coinbaseInfraState: CoinbaseInfraUiState,
    skillGenState: SkillGenUiState,
    txVerifierState: BaseTxVerifierUiState,
    publisherConfig: SelfPublisherConfig,
    publisherAttestationHex: String?,
    isAttestingPublisher: Boolean,
    ethPriceUsd: Double?,
    linkedWalletAddress: String?,
    onRefreshCoinbaseInfra: () -> Unit,
    onDismissCoinbaseError: () -> Unit,
    onVerifyBaseTx: (String) -> Unit,
    onDismissTxVerifierError: () -> Unit,
    onUpdatePublisherConfig: (SelfPublisherConfig) -> Unit,
    onAttestPublisherCharter: (String) -> Unit,
    onGenerateSkill: (String, String, (TradingSkill) -> Unit) -> Unit,
    onConveySkillToPhone: (TradingSkill, Boolean) -> Unit,
    onCloudSkillsObserved: (List<TradingSkill>) -> Unit,
    onRunSkillInAgent: (TradingSkill) -> Unit,
    onDismissSkillGenError: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAdminDiagnostics: () -> Unit = {},
    dataRevenueState: com.example.wallet.DataRevenueWalletUiState = com.example.wallet.DataRevenueWalletUiState(),
    onAgreementsSynced: (List<PartnershipAgreement>) -> Unit = {},
    onRefreshDataTelemetry: () -> Unit = {},
    onRecordManualDisclosure: (String, Double, Double, String, String) -> Unit = { _, _, _, _, _ -> },
    onImportJsonDisclosure: (String) -> Unit = {},
    onSavePartnerFeedUrl: (String) -> Unit = {},
    onSyncPartnerFeed: () -> Unit = {},
    onDeleteDisclosure: (String) -> Unit = {},
    onDismissDataRevenueError: () -> Unit = {},
    onOpenSelfPublisherPortal: () -> Unit = {},
    cloudRepositoryFactory: (() -> CloudSyncRepository)? = null,
    modifier: Modifier = Modifier,
) {
    val appContext = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val resolvedDbId = remember {
        runCatching { appContext.getString(R.string.firestore_database_id) }
            .getOrDefault("ai-studio-android")
    }

    if (authenticatedUser != null) {
        key(authenticatedUser.uid) {
            val cloudViewModel: Gen5CloudViewModel = viewModel(
                key = authenticatedUser.uid,
                factory = remember(authenticatedUser.uid, cloudRepositoryFactory) {
                    val repo = cloudRepositoryFactory?.invoke()
                        ?: FirestoreCloudSyncRepository(appContext.applicationContext)
                    Gen5CloudViewModel.factory(repo, authenticatedUser.uid)
                },
            )
            val agreementsState by cloudViewModel.agreementsState.collectAsStateWithLifecycle()
            val skillsState by cloudViewModel.tradingSkillsState.collectAsStateWithLifecycle()
            val isBusy by cloudViewModel.isBusy.collectAsStateWithLifecycle()
            val cloudStatus by cloudViewModel.statusMessage.collectAsStateWithLifecycle()

            LaunchedEffect(cloudStatus) {
                cloudStatus?.let {
                    onNotifyMessage(it)
                    cloudViewModel.clearStatusMessage()
                }
            }

            LaunchedEffect(skillsState) {
                val readySkills = (skillsState as? CloudCollectionState.Ready)?.items
                if (readySkills != null) {
                    onCloudSkillsObserved(readySkills)
                }
            }

            LaunchedEffect(agreementsState) {
                val readyAgreements = (agreementsState as? CloudCollectionState.Ready)?.items
                if (readyAgreements != null) {
                    onAgreementsSynced(readyAgreements)
                }
            }

            val agreements = (agreementsState as? CloudCollectionState.Ready)?.items.orEmpty()
            val skills = (skillsState as? CloudCollectionState.Ready)?.items.orEmpty()
            val activeWallet = linkedWalletAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            val bundleReport = remember(
                appContext,
                publisherConfig,
                agreements,
                skills,
                activeWallet,
                publisherAttestationHex,
            ) {
                SelfPublisherEngine.buildBundleReport(
                    context = appContext,
                    config = publisherConfig,
                    agreements = agreements,
                    skills = skills,
                    walletAddress = activeWallet,
                    attestationSignatureHex = publisherAttestationHex,
                )
            }
            val portalHtml = remember(
                authenticatedUser,
                coinbaseInfraState.snapshot,
                ethPriceUsd,
                activeWallet,
                agreements,
                skills,
                publisherConfig,
                bundleReport,
            ) {
                AnikaWebPortalBuilder.buildPortalHtml(
                    operatorName = authenticatedUser.displayName.ifBlank { AnikaSeedData.profile.creatorName },
                    ensName = AnikaSeedData.profile.ensName,
                    walletAddress = activeWallet,
                    coinbaseInfra = coinbaseInfraState.snapshot,
                    ethPriceUsd = ethPriceUsd,
                    agreements = agreements,
                    skills = skills,
                    publisherConfig = publisherConfig,
                    bundleReport = bundleReport,
                )
            }

            Gen5CloudPortalBody(
                authenticatedUser = authenticatedUser,
                databaseIdLabel = resolvedDbId,
                coinbaseInfraState = coinbaseInfraState,
                skillGenState = skillGenState,
                txVerifierState = txVerifierState,
                publisherConfig = publisherConfig,
                bundleReport = bundleReport,
                publisherAttestationHex = publisherAttestationHex,
                isAttestingPublisher = isAttestingPublisher,
                ethPriceUsd = ethPriceUsd ?: coinbaseInfraState.snapshot?.ethQuote?.spotUsd,
                skillsState = skillsState,
                agreementsState = agreementsState,
                isCloudBusy = isBusy,
                linkedWalletAddress = linkedWalletAddress,
                portalHtml = portalHtml,
                onSignInClick = onSignInClick,
                onSignOutClick = onSignOutClick,
                onRefreshCoinbaseInfra = onRefreshCoinbaseInfra,
                onDismissCoinbaseError = onDismissCoinbaseError,
                onVerifyBaseTx = onVerifyBaseTx,
                onDismissTxVerifierError = onDismissTxVerifierError,
                onUpdatePublisherConfig = onUpdatePublisherConfig,
                onAttestPublisherCharter = onAttestPublisherCharter,
                onSyncMasterCharterToCloud = { digest ->
                    val masterDraft = SelfPublisherEngine.createMasterOwnershipAgreement(
                        userId = authenticatedUser.uid,
                        config = publisherConfig,
                        charterDigest = digest,
                        attestationSignatureHex = publisherAttestationHex,
                        signerAddress = activeWallet,
                    )
                    cloudViewModel.saveAgreement(masterDraft, onNotifyMessage)
                },
                onGenerateSkill = { goal ->
                    onGenerateSkill(goal, authenticatedUser.uid) { generated ->
                        cloudViewModel.saveTradingSkill(generated, onNotifyMessage)
                    }
                },
                onToggleConvey = { skill, convey ->
                    cloudViewModel.setSkillConveyed(skill.id, convey, onNotifyMessage)
                    if (convey) {
                        onConveySkillToPhone(skill, true)
                    }
                },
                onRunSkillInAgent = onRunSkillInAgent,
                onDeleteSkill = { id -> cloudViewModel.deleteSkill(id, onNotifyMessage) },
                onDismissSkillGenError = onDismissSkillGenError,
                onSeedPartnerDrafts = cloudViewModel::seedPartnerDrafts,
                onSaveAgreement = { draft -> cloudViewModel.saveAgreement(draft, onNotifyMessage) },
                onSelfAttestAgreement = { draft ->
                    val attested = draft.copy(
                        status = "SELF_ATTESTED_EIP191",
                        signerAddress = linkedWalletAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                        selfSignatureHex = "anika-operator-attested-${System.currentTimeMillis()}",
                    )
                    cloudViewModel.saveAgreement(attested, onNotifyMessage)
                },
                onDeleteAgreement = { id -> cloudViewModel.deleteAgreement(id, onNotifyMessage) },
                onExportFeedback = onNotifyMessage,
                onOpenUrl = onOpenUrl,
                onOpenAdminDiagnostics = onOpenAdminDiagnostics,
                dataRevenueState = dataRevenueState,
                onRefreshDataTelemetry = onRefreshDataTelemetry,
                onRecordManualDisclosure = onRecordManualDisclosure,
                onImportJsonDisclosure = onImportJsonDisclosure,
                onSavePartnerFeedUrl = onSavePartnerFeedUrl,
                onSyncPartnerFeed = onSyncPartnerFeed,
                onDeleteDisclosure = onDeleteDisclosure,
                onDismissDataRevenueError = onDismissDataRevenueError,
                onOpenSelfPublisherPortal = onOpenSelfPublisherPortal,
                modifier = modifier,
            )
        }
    } else {
        val activeWallet = linkedWalletAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val offlineBundleReport = remember(
            appContext,
            publisherConfig,
            activeWallet,
            publisherAttestationHex,
        ) {
            SelfPublisherEngine.buildBundleReport(
                context = appContext,
                config = publisherConfig,
                agreements = emptyList(),
                skills = emptyList(),
                walletAddress = activeWallet,
                attestationSignatureHex = publisherAttestationHex,
            )
        }
        val offlinePortalHtml = remember(
            coinbaseInfraState.snapshot,
            ethPriceUsd,
            activeWallet,
            publisherConfig,
            offlineBundleReport,
        ) {
            AnikaWebPortalBuilder.buildPortalHtml(
                operatorName = AnikaSeedData.profile.creatorName,
                ensName = AnikaSeedData.profile.ensName,
                walletAddress = activeWallet,
                coinbaseInfra = coinbaseInfraState.snapshot,
                ethPriceUsd = ethPriceUsd,
                agreements = emptyList(),
                skills = emptyList(),
                publisherConfig = publisherConfig,
                bundleReport = offlineBundleReport,
            )
        }
        Gen5CloudPortalBody(
            authenticatedUser = null,
            databaseIdLabel = resolvedDbId,
            coinbaseInfraState = coinbaseInfraState,
            skillGenState = skillGenState,
            txVerifierState = txVerifierState,
            publisherConfig = publisherConfig,
            bundleReport = offlineBundleReport,
            publisherAttestationHex = publisherAttestationHex,
            isAttestingPublisher = isAttestingPublisher,
            ethPriceUsd = ethPriceUsd ?: coinbaseInfraState.snapshot?.ethQuote?.spotUsd,
            skillsState = null,
            agreementsState = null,
            isCloudBusy = false,
            linkedWalletAddress = linkedWalletAddress,
            portalHtml = offlinePortalHtml,
            onSignInClick = onSignInClick,
            onSignOutClick = onSignOutClick,
            onRefreshCoinbaseInfra = onRefreshCoinbaseInfra,
            onDismissCoinbaseError = onDismissCoinbaseError,
            onVerifyBaseTx = onVerifyBaseTx,
            onDismissTxVerifierError = onDismissTxVerifierError,
            onUpdatePublisherConfig = onUpdatePublisherConfig,
            onAttestPublisherCharter = onAttestPublisherCharter,
            onSyncMasterCharterToCloud = {},
            onGenerateSkill = {},
            onToggleConvey = { _, _ -> },
            onRunSkillInAgent = {},
            onDeleteSkill = {},
            onDismissSkillGenError = onDismissSkillGenError,
            onSeedPartnerDrafts = {},
            onSaveAgreement = {},
            onSelfAttestAgreement = {},
            onDeleteAgreement = {},
            onExportFeedback = onNotifyMessage,
            onOpenUrl = onOpenUrl,
            onOpenAdminDiagnostics = onOpenAdminDiagnostics,
            dataRevenueState = dataRevenueState,
            onRefreshDataTelemetry = onRefreshDataTelemetry,
            onRecordManualDisclosure = onRecordManualDisclosure,
            onImportJsonDisclosure = onImportJsonDisclosure,
            onSavePartnerFeedUrl = onSavePartnerFeedUrl,
            onSyncPartnerFeed = onSyncPartnerFeed,
            onDeleteDisclosure = onDeleteDisclosure,
            onDismissDataRevenueError = onDismissDataRevenueError,
            onOpenSelfPublisherPortal = onOpenSelfPublisherPortal,
            modifier = modifier,
        )
    }
}

@Composable
private fun Gen5CloudPortalBody(
    authenticatedUser: CloudAuthUserInfo?,
    databaseIdLabel: String,
    coinbaseInfraState: CoinbaseInfraUiState,
    skillGenState: SkillGenUiState,
    txVerifierState: BaseTxVerifierUiState,
    publisherConfig: SelfPublisherConfig,
    bundleReport: SelfPublisherBundleReport,
    publisherAttestationHex: String?,
    isAttestingPublisher: Boolean,
    ethPriceUsd: Double?,
    skillsState: CloudCollectionState<TradingSkill>?,
    agreementsState: CloudCollectionState<PartnershipAgreement>?,
    isCloudBusy: Boolean,
    linkedWalletAddress: String?,
    portalHtml: String,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onRefreshCoinbaseInfra: () -> Unit,
    onDismissCoinbaseError: () -> Unit,
    onVerifyBaseTx: (String) -> Unit,
    onDismissTxVerifierError: () -> Unit,
    onUpdatePublisherConfig: (SelfPublisherConfig) -> Unit,
    onAttestPublisherCharter: (String) -> Unit,
    onSyncMasterCharterToCloud: (String) -> Unit,
    onGenerateSkill: (String) -> Unit,
    onToggleConvey: (TradingSkill, Boolean) -> Unit,
    onRunSkillInAgent: (TradingSkill) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onDismissSkillGenError: () -> Unit,
    onSeedPartnerDrafts: () -> Unit,
    onSaveAgreement: (PartnershipAgreement) -> Unit,
    onSelfAttestAgreement: (PartnershipAgreement) -> Unit,
    onDeleteAgreement: (String) -> Unit,
    onExportFeedback: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAdminDiagnostics: () -> Unit,
    dataRevenueState: com.example.wallet.DataRevenueWalletUiState,
    onRefreshDataTelemetry: () -> Unit,
    onRecordManualDisclosure: (String, Double, Double, String, String) -> Unit,
    onImportJsonDisclosure: (String) -> Unit,
    onSavePartnerFeedUrl: (String) -> Unit,
    onSyncPartnerFeed: () -> Unit,
    onDeleteDisclosure: (String) -> Unit,
    onDismissDataRevenueError: () -> Unit,
    onOpenSelfPublisherPortal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentCtx = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("gen5_cloud_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "cloud_auth_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (authenticatedUser != null) brand.emerald.copy(alpha = 0.5f) else brand.cardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_cloud_auth_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                    imageVector = if (authenticatedUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = "Google Firebase Cloud Status",
                                    tint = if (authenticatedUser != null) brand.emerald else brand.amber,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ZERO-KEY GOOGLE BACKEND • APP CHECK + FIRESTORE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (authenticatedUser != null) brand.emerald else brand.amber,
                                    )
                                    Text(
                                        text = authenticatedUser?.let { "Synced as ${it.displayName}" }
                                            ?: "Sign In with Google to Sync Cloud & Skills",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            if (authenticatedUser != null) {
                                IconButton(
                                    onClick = onSignOutClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("google_sign_out_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign out of Google Cloud",
                                    )
                                }
                            }
                        }

                        if (authenticatedUser != null) {
                            Text(
                                text = "${authenticatedUser.email} • Enterprise DB: ${databaseIdLabel.take(28)}…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = "Connect without API keys using Google Infrastructure (Firebase Auth, App Check, Firestore Enterprise & Firebase AI Logic). Sign in with Google to unlock real-time cross-phone skill conveyance and partnership drafts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onSignInClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("google_sign_in_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in with Google (No API Key)")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onOpenAdminDiagnostics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("open_admin_diagnostics_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Admin Diagnostics & RPC Monitor")
                        }
                    }
                }
            }

            item(key = "coinbase_infra") {
                CoinbaseInfraTelemetryCard(
                    infraState = coinbaseInfraState,
                    onRefresh = onRefreshCoinbaseInfra,
                    onDismissError = onDismissCoinbaseError,
                )
            }

            item(key = "tools_deck") {
                val activeAgreements = (agreementsState as? CloudCollectionState.Ready)?.items.orEmpty()
                AnikaToolsDeckCard(
                    txVerifierState = txVerifierState,
                    ethPriceUsd = ethPriceUsd,
                    baseGasGwei = coinbaseInfraState.snapshot?.baseGasGwei,
                    agreements = activeAgreements,
                    onVerifyBaseTx = onVerifyBaseTx,
                    onDismissTxVerifierError = onDismissTxVerifierError,
                    onNotifyMessage = onExportFeedback,
                    onOpenExternalUrl = onOpenUrl,
                )
            }

            if (authenticatedUser != null && skillsState != null && agreementsState != null) {
                item(key = "gen5_skills") {
                    Gen5TradingSkillsCard(
                        skillsState = skillsState,
                        skillGenState = skillGenState,
                        onGenerateSkill = onGenerateSkill,
                        onToggleConvey = onToggleConvey,
                        onRunInAgent = onRunSkillInAgent,
                        onDeleteSkill = onDeleteSkill,
                        onDismissGenError = onDismissSkillGenError,
                    )
                }

                item(key = "partnership_agreements") {
                    PartnershipAgreementCard(
                        agreementsState = agreementsState,
                        isBusy = isCloudBusy,
                        linkedWalletAddress = linkedWalletAddress,
                        onSeedPartnerDrafts = onSeedPartnerDrafts,
                        onSaveAgreement = onSaveAgreement,
                        onSelfAttestAgreement = onSelfAttestAgreement,
                        onDeleteAgreement = onDeleteAgreement,
                    )
                }

                item(key = "corporate_partnership_branch") {
                    CorporatePartnershipBranchCard(
                        onCopyJson = { label, json ->
                            copyToClipboard(currentCtx, label, json)
                            onExportFeedback("Copied $label")
                        },
                    )
                }
            }

            item(key = "data_revenue_cloud_widget") {
                com.example.ui.components.DataRevenueCounterWidget(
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

            item(key = "self_publisher") {
                SelfPublisherCard(
                    config = publisherConfig,
                    bundleReport = bundleReport,
                    portalHtml = portalHtml,
                    attestationSignatureHex = publisherAttestationHex,
                    linkedWalletAddress = linkedWalletAddress,
                    isCloudSignedIn = authenticatedUser != null,
                    isAttesting = isAttestingPublisher,
                    onUpdateConfig = onUpdatePublisherConfig,
                    onAttestCharter = onAttestPublisherCharter,
                    onSyncMasterCharterToCloud = onSyncMasterCharterToCloud,
                    onNotifyMessage = onExportFeedback,
                )
            }

            item(key = "web_portal") {
                AnikaWebPortalSection(
                    portalHtml = portalHtml,
                    onExportFeedback = onExportFeedback,
                    onOpenExternalUrl = onOpenUrl,
                    onOpenNativePortal = onOpenSelfPublisherPortal,
                )
            }
        }
    }
}

fun FirebaseUser.toCloudAuthUserInfo(): CloudAuthUserInfo = CloudAuthUserInfo(
    uid = uid,
    displayName = displayName?.takeIf { it.isNotBlank() } ?: "Leonard Garcia",
    email = email ?: "",
)
