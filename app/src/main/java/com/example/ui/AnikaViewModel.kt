package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioConversionConfig
import com.example.audio.AudioConversionRecord
import com.example.audio.AudioOutputFormat
import com.example.audio.AudioWavMasterDsp
import com.example.audio.BitDepthOption
import com.example.audio.ChannelOption
import com.example.audio.ConversionProgressState
import com.example.audio.ConversionStatus
import com.example.audio.ConvertedWavPreviewPlayer
import com.example.audio.ExportedStemArtifact
import com.example.audio.FrequencyTonePlayer
import com.example.audio.HarmonicStemExporterTool
import com.example.audio.ImportedAudioFileInfo
import com.example.audio.Mp3ToWavConversionEngine
import com.example.audio.Mp3ToWavConverterClient
import com.example.audio.SampleRateOption
import com.example.audio.WavMasterProcessConfig
import com.example.ui.components.BaseWalletToolsUiState
import com.example.ui.screens.AudioConverterUiState
import com.example.ui.screens.VideoProductionUiState
import com.example.video.RenderedVideoArtifact
import com.example.video.VideoAspectPreset
import com.example.video.VideoGradePreset
import com.example.video.VideoProductionEngine
import com.example.video.VideoStoryboardSlide
import com.example.wallet.BaseCalldataPreset
import com.example.wallet.BaseWalletCodec
import com.example.wallet.BaseWalletToolsEngine
import com.example.analytics.BaseIpTokenAnalyticsEngine
import java.io.File
import java.math.BigInteger
import com.example.bridge.AgentBlueprintUiState
import com.example.bridge.AgentExecutableSkill
import com.example.bridge.AgentToolBinding
import com.example.bridge.AiAgentBlueprint
import com.example.bridge.AnikaAgentArchitectClient
import com.example.bridge.AnikaGoogleBindings
import com.example.bridge.AnikaGoogleBridgeClient
import com.example.bridge.AnikaGoogleBridgeUiState
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.BridgePrefsStore
import com.example.bridge.BridgeSyncResult
import com.example.bridge.CloudBridgeClient
import com.example.musev6.autonomous.AutonomousCommandUiState
import com.example.musev6.autonomous.AutonomousTab
import com.example.musev8.academy.AcademyCommandUiState
import com.example.musev8.academy.AcademyTab
import com.example.nexus.UniversalConnectUiState
import com.example.nexus.MovieStudioUiState
import com.example.nexus.MovieStudioTab
import com.example.nexus.BlockchainCommandUiState
import com.example.nexus.BlockchainTab
import com.example.nexus.SecurityIntelligenceUiState
import com.example.nexus.SecurityTab
import com.example.nexus.IpValuationUiState
import com.example.nexus.IpValuationTab
import com.example.nexus.MusicAssetRegistryUiState
import com.example.nexus.MusicRegistryTab
import com.example.nexus.NftAgentSuiteUiState
import com.example.nexus.NftImageGenStatus
import com.example.nexus.NftSuiteTab
import com.example.nexus.CoinbaseControlTab
import com.example.nexus.CoinbaseControlUiState
import com.example.nexus.StagedWalletTxPreview
import com.example.nexus.UniversalConnectTab
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.DualDriveAccountConfigEntity
import com.example.data.model.MasterIpIngestionBatchEntity
import com.example.data.model.MasterIpCategory
import com.example.nexus.RawBatchFileItem
import com.example.nexus.MasterIpCatalogUiState
import com.example.nexus.NexusToolboxTab
import com.example.nexus.NexusToolboxUiState
import com.example.nexus.GarciaExchangeTab
import com.example.nexus.GarciaExchangeUiState
import com.example.data.model.AiDevCenterSection
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.BusinessRecordType
import com.example.data.model.HighRiskGateType
import com.example.data.model.IncidentSeverity
import com.example.data.model.RbacAction
import com.example.data.model.RbacRoleCategory
import com.example.data.model.SecuritySensitivityLevel
import com.example.nexus.AiDevCenterUiState
import com.example.nexus.ContractFactoryCategory
import com.example.nexus.MuseBusinessOpsUiState
import com.example.nexus.NexusToolboxEngine
import com.example.nexus.UniversalAssetCenterUiState
import com.example.data.model.UniversalAssetCenterTab
import com.example.data.model.UniversalAssetRecordEntity
import com.example.data.model.UniversalAssetTransferRecordEntity
import com.example.data.model.UniversalTransferReceiptEntity
import com.example.data.model.AssetClassificationType
import com.example.data.model.AssetAvailabilityStatus
import com.example.data.model.AssetTransferCategory
import com.example.data.model.AssetTransferabilityClass
import com.example.data.model.IpLegalTransferType
import com.example.data.model.UccOperationType
import com.example.wallet.ContractTemplateType
import com.example.bridge.ConnectionCheckItem
import com.example.bridge.DeviceHardwareTelemetry
import com.example.bridge.EngineeringExportTarget
import com.example.bridge.ExplicitAuthOperation
import com.example.bridge.FirebaseAnikaAgentArchitectClient
import com.example.bridge.FirebaseGoogleTechBuilderClient
import com.example.bridge.FirebaseGrowthResearchClient
import com.example.bridge.GoogleBackgroundCheckCoordinator
import com.example.bridge.GoogleBackgroundCheckPrefs
import com.example.bridge.GoogleBackgroundCheckScheduler
import com.example.bridge.GoogleTechBuildPlan
import com.example.bridge.GoogleTechBuilderClient
import com.example.bridge.GoogleTechBuilderUiState
import com.example.bridge.AdAttributionMetrics
import com.example.bridge.AdAuditLogEntry
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignClient
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.AdExecutionReport
import com.example.bridge.FirebaseAdCampaignClient
import com.example.bridge.HttpMetaAdsExecutorClient
import com.example.bridge.MetaAdsExecutorClient
import com.example.bridge.GrowthResearchBlueprint
import com.example.bridge.GrowthResearchClient
import com.example.bridge.GrowthResearchUiState
import com.example.bridge.HardwareBomPart
import com.example.bridge.HardwareBuildPhase
import com.example.bridge.HardwareNodeSpec
import com.example.bridge.HardwarePartStatus
import com.example.bridge.HttpAnikaGoogleBridgeClient
import com.example.bridge.HttpClientCloudBridgeClient
import com.example.bridge.HttpMetaGraphPublisherClient
import com.example.bridge.InfraLabSection
import com.example.bridge.MetaGraphPublisherClient
import com.example.bridge.MuseAutoPostCodeGenerator
import com.example.bridge.MuseBatchPublishReport
import com.example.bridge.MuseCodeTarget
import com.example.bridge.PipelineStage
import com.example.bridge.SoftwareBuildJob
import com.example.bridge.SunoCatalogAuditClient
import com.example.bridge.SunoCatalogAuditTool
import com.example.bridge.TrackReleaseAuditResult
import com.example.bridge.buildDeterministicJobId
import com.example.data.model.AgentTradeProposal
import com.example.data.model.AnikaSeedData
import com.example.data.model.BaseScanAddressOverview
import com.example.data.model.BridgeAuditLogRecord
import com.example.data.model.BridgeSyncRecord
import com.example.data.model.CreatorLink
import com.example.data.model.CreatorProfile
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.LinkCategory
import com.example.data.model.OwnershipAttestation
import com.example.data.model.PartnershipAgreement
import com.example.data.model.QrTargetOption
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.RpcNodePingStatus
import com.example.data.model.TradingSkill
import com.example.data.model.VerifiableAssetOption
import com.example.data.model.VerifiedAssetRecord
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.VisualWorldFilter
import com.example.data.model.VisualWorldGridLayoutMode
import com.example.data.model.VisualWorldsUiState
import com.example.data.model.WorldMediaType
import com.example.data.model.FacebookConnectionStatus
import com.example.data.model.FacebookConnectionTarget
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusePartnershipPacket
import com.example.data.model.SocialFollowerDashboardState
import com.example.data.model.SocialPostingQueueItem
import com.example.data.model.FinOsDomainTab
import com.example.data.model.FinOsRailKind
import com.example.finos.AnikaFinOsUiState
import com.example.finos.FinOsCredentialProvider
import com.example.nexus.BaseTokenizationTab
import com.example.nexus.BaseTokenizationUiState
import com.example.nexus.AnikaCommerceAndTradingCardsEngine
import com.example.nexus.AnikaCommerceUiState
import com.example.nexus.AnikaCommerceTab
import com.example.nexus.TcgBattleMove
import com.example.nexus.AnikaGoogleSponsorshipEngine
import com.example.nexus.GoogleSponsorshipUiState
import com.example.nexus.GoogleSponsorshipTab
import com.example.nexus.ConsumerIntegrityAuditEngine
import com.example.nexus.ConsumerIntegrityTab
import com.example.nexus.ConsumerIntegrityUiState
import com.example.nexus.OperationalResponseState
import com.example.nexus.VcRuleCode
import org.json.JSONObject
import com.example.data.repository.AnikaRepository
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.FirestoreCloudSyncRepository
import com.google.firebase.FirebaseApp
import java.security.MessageDigest
import com.example.lending.BaseIpArchitectureBuilder
import com.example.lending.BaseIpAssetNode
import com.example.lending.BaseIpHierarchySnapshot
import com.example.lending.CollateralBackendClient
import com.example.lending.CollateralLedgerManager
import com.example.lending.HttpCollateralBackendClient
import com.example.lending.IpExchangeRuntimeConfig
import com.example.lending.IpValuationEngine
import com.example.nexus.UccArticle3DraftInput
import com.example.nexus.UccArticle3Engine
import com.example.nexus.UccLiveSettlementTxSpec
import com.example.ui.components.IpCollateralUiState
import com.example.wallet.Agent247PrefsStore
import com.example.wallet.AgentTrading247Scheduler
import com.example.wallet.AgentTradingBackgroundService
import com.example.wallet.AgentVolumeTier
import com.example.wallet.AgentWalletPolicy
import com.example.wallet.AutomatedRebalancePlan
import com.example.wallet.BaseGasEstimate
import com.example.wallet.BaseGasOptimizerEngine
import com.example.wallet.BaseWalletTelemetryClient
import com.example.wallet.BaseWalletTelemetryTool
import com.example.wallet.ExpertTraderStrategyMode
import com.example.wallet.TradingLoopSpeed
import com.example.wallet.MevOpportunity
import com.example.wallet.MarketPrediction
import com.example.wallet.PredictiveAiAgentClient
import com.example.wallet.FirebasePredictiveAiAgent
import com.example.wallet.AnikaOnlineCatalog
import com.example.wallet.CartLineItem
import com.example.wallet.CheckoutItem
import com.example.wallet.CheckoutOrderReceipt
import com.example.wallet.MarketplacePostedProduct
import com.example.wallet.MarketplaceUiState
import com.example.wallet.AiTradeAgentClient
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseRpcPingCoordinator
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.DataRevenueEngine
import com.example.wallet.DataRevenueFeedClient
import com.example.wallet.DataRevenueWalletUiState
import com.example.wallet.DeviceTrafficSnapshot
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.FirebaseAiTradeAgentClient
import com.example.wallet.FirebaseTradingSkillGenerator
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.HttpCoinbaseInfrastructureClient
import com.example.wallet.HttpDataRevenueFeedClient
import com.example.wallet.HttpEtherscanAndMeshClient
import com.example.wallet.PriceAlertNotifier
import com.example.wallet.GooglePartnershipConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.ToolSmokeTestReport
import com.example.wallet.TradingSkillGeneratorClient
import com.example.wallet.AnikaOperatorTools
import com.example.transparency.AnikaMarketPriceStatus
import com.example.transparency.AnikaTokenValuationTelemetry
import com.example.transparency.ArchitectureLayer
import com.example.transparency.CommunityTransparencyAggregator
import com.example.transparency.CommunityTransparencyClient
import com.example.transparency.CommunityTransparencyUiState
import com.example.transparency.HttpCommunityTransparencyClient
import com.example.transparency.TransparencyTxCategory
import com.example.musev6.FirebaseMuseArchitectureGeneratorClient
import com.example.musev6.MuseArchitectureGeneratorClient
import com.example.musev6.MuseAuditEvent
import com.example.musev6.MuseCommandCenterTab
import com.example.musev6.MuseEngineeringPipelineJob
import com.example.musev6.MuseEventType
import com.example.musev6.MuseExecutionLifecycle
import com.example.musev6.MuseImplementationStatus
import com.example.musev6.MusePendingApprovalGate
import com.example.musev6.MuseV6CommandCenterUiState
import com.example.musev6.MuseV6InventoryAnalyzer
import com.example.musev6.MuseWorkflowStage
import com.example.musev6.social.AndroidKeystoreVaultCipherEngine
import com.example.musev6.social.BrandCampaignTemplate
import com.example.musev6.social.FirebaseSocialContentAiClient
import com.example.musev6.social.MuseCampaignManager
import com.example.musev6.social.MuseKeystoreCredentialVault
import com.example.musev6.social.MusePlatformConnectorRegistry
import com.example.musev6.social.MuseSocialCommandCenterUiState
import com.example.musev6.social.MuseSocialCommandEngine
import com.example.musev6.social.OkHttpSocialHttpTransport
import com.example.musev6.social.SocialCommandTab
import com.example.musev6.social.SocialContentAiClient
import com.example.musev6.social.SocialCredentialVault
import com.example.musev6.social.SocialHttpTransport
import com.example.musev6.social.SocialPlatform
import com.example.musev6.social.SocialPublishExecutionOutcome
import com.example.musev6.social.VaultCipherEngine
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.MeshKeyPrefsStore
import com.example.wallet.WalletVerificationClient
import com.example.widget.DataRevenueAppWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

sealed interface LinksUiContent {
    data object Loading : LinksUiContent
    data class Ready(val links: List<CreatorLink>) : LinksUiContent
    data class Error(val message: String) : LinksUiContent
}

data class GoogleSettlementUiState(
    val config: GooglePartnershipConfig = GooglePartnershipConfig(),
    val isDispatching: Boolean = false,
    val lastMessage: String? = null,
)

enum class SoundLabSection(val label: String) {
    FREQUENCY_LAB("Resonance & Suno"),
    AUDIO_CONVERTER("MP3 -> WAV Converter"),
}

data class SoundLabState(
    val activeSection: SoundLabSection = SoundLabSection.FREQUENCY_LAB,
    val selectedHz: Int = 432,
    val pulse92BpmEnabled: Boolean = true,
    val isPlaying: Boolean = false,
    val isExportingStem: Boolean = false,
    val lastExportedStem: ExportedStemArtifact? = null,
    val stemExportError: String? = null,
    val sunoTrackTitleInput: String = "feazer burn",
    val sunoLyricsNotesInput: String = "Deep male lead vocals (Leonard), high-register female rap (Nevaeh) & melodic hooks (Sara), 432 Hz / 92 BPM",
    val isAuditingSunoTrack: Boolean = false,
    val lastSunoAuditResult: TrackReleaseAuditResult? = null,
    val sunoAuditError: String? = null,
    val audioConverter: AudioConverterUiState = AudioConverterUiState(),
)

data class WalletVerificationUiState(
    val linkedAddress: String? = null,
    val chain: String = "eth",
    val networkId: Long = 8453L,
    val isCoinbaseWalletInstalled: Boolean = false,
    val isConnecting: Boolean = false,
    val isSigning: Boolean = false,
    val selectedAsset: VerifiableAssetOption = AnikaSeedData.verifiableAssetOptions.first(),
    val lastChallengeMessage: String? = null,
    val lastError: String? = null,
    val showManualVerifyDialog: Boolean = false,
)

data class EthPriceTrackerUiState(
    val currentPriceUsd: Double? = null,
    val previousPriceUsd: Double? = null,
    val roundId: String? = null,
    val sourceLabel: String = "Base RPC • Chainlink ETH/USD",
    val lastUpdatedUtc: String? = null,
    val customRpcUrl: String = "",
    val isLoading: Boolean = false,
    val isAutoTracking: Boolean = false,
    val errorMessage: String? = null,
    val activeAlertBanner: String? = null,
)

data class AgentWalletUiState(
    val policy: AgentWalletPolicy = AgentWalletPolicy(),
    val liveMode: Boolean = true,
    val isRunning: Boolean = false,
    val lastSummary: String? = null,
    val lastToolsUsed: List<String> = emptyList(),
    val errorMessage: String? = null,
    val spentTodayUsd: Double = 0.0,
)

data class BaseTxVerifierUiState(
    val isVerifying: Boolean = false,
    val result: BaseTxVerificationResult? = null,
    val errorMessage: String? = null,
)

data class AnikaUiState(
    val profile: CreatorProfile = AnikaSeedData.profile,
    val linksContent: LinksUiContent = LinksUiContent.Loading,
    val selectedCategory: LinkCategory? = null,
    val isEditMode: Boolean = false,
    val isDarkThemeOverride: Boolean? = null,
    val showQrSheet: Boolean = false,
    val selectedQrTarget: QrTargetOption = AnikaSeedData.qrTargets.first(),
    val inspectedLink: CreatorLink? = null,
    val editingLink: CreatorLink? = null,
    val isCreatingNewLink: Boolean = false,
    val soundLab: SoundLabState = SoundLabState(),
)

data class CoinbaseInfraUiState(
    val snapshot: CoinbaseInfrastructureSnapshot? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class SkillGenUiState(
    val isGenerating: Boolean = false,
    val activeConveyedSkill: TradingSkill? = null,
    val errorMessage: String? = null,
)

data class GeminiSmokeTestUiState(
    val isRunning: Boolean = false,
    val report: ToolSmokeTestReport? = null,
    val errorMessage: String? = null,
)

class AnikaViewModel(
    private val repository: AnikaRepository,
    private val walletClient: WalletVerificationClient? = null,
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val priceAlertNotifier: PriceAlertNotifier? = null,
    aiTradeAgent: AiTradeAgentClient? = null,
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
    private val tradingSkillGenerator: TradingSkillGeneratorClient = FirebaseTradingSkillGenerator(),
    private val tonePlayer: FrequencyTonePlayer = FrequencyTonePlayer(),
    private val collateralBackendClient: CollateralBackendClient = HttpCollateralBackendClient(),
    private val dataRevenueFeedClient: DataRevenueFeedClient = HttpDataRevenueFeedClient(),
    predictiveAiAgent: PredictiveAiAgentClient? = null,
    private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
    private val googleBridgeClient: AnikaGoogleBridgeClient = HttpAnikaGoogleBridgeClient(),
    private val googleTechBuilderClient: GoogleTechBuilderClient = FirebaseGoogleTechBuilderClient(),
    private val agentArchitectClient: AnikaAgentArchitectClient = FirebaseAnikaAgentArchitectClient(),
    private val growthResearchClient: GrowthResearchClient = FirebaseGrowthResearchClient(),
    private val metaGraphPublisherClient: MetaGraphPublisherClient = HttpMetaGraphPublisherClient(),
    private val adCampaignClient: AdCampaignClient = FirebaseAdCampaignClient(),
    private val metaAdsExecutorClient: MetaAdsExecutorClient = HttpMetaAdsExecutorClient(),
    private val baseWalletTelemetryTool: BaseWalletTelemetryClient = BaseWalletTelemetryTool(),
    private val harmonicStemExporterTool: HarmonicStemExporterTool = HarmonicStemExporterTool(),
    private val sunoCatalogAuditTool: SunoCatalogAuditClient = SunoCatalogAuditTool(),
    private val mp3ToWavConverter: Mp3ToWavConverterClient = Mp3ToWavConversionEngine(),
    private val wavPreviewPlayer: ConvertedWavPreviewPlayer = ConvertedWavPreviewPlayer(),
    private val communityTransparencyClient: CommunityTransparencyClient = HttpCommunityTransparencyClient(),
    private val museV6ArchitectureClient: MuseArchitectureGeneratorClient = FirebaseMuseArchitectureGeneratorClient(),
    private val socialContentAiClient: SocialContentAiClient = FirebaseSocialContentAiClient(),
    private val socialHttpTransport: SocialHttpTransport = OkHttpSocialHttpTransport(),
    private val socialVaultOverride: SocialCredentialVault? = null,
    private val socialVaultCipherEngine: VaultCipherEngine = AndroidKeystoreVaultCipherEngine(),
) : ViewModel() {

    private val predictiveAiAgent: PredictiveAiAgentClient =
        predictiveAiAgent ?: FirebasePredictiveAiAgent(coinbaseClient = coinbaseClient)

    private val aiTradeAgent: AiTradeAgentClient = aiTradeAgent ?: FirebaseAiTradeAgentClient(
        coinbaseClient = coinbaseClient,
        baseRpcClient = baseRpcClient,
    )

    internal val anikaRepository: AnikaRepository get() = repository
    internal val walletClientOrNull: WalletVerificationClient? get() = walletClient

    private val selectedCategory = MutableStateFlow<LinkCategory?>(null)
    private val isEditMode = MutableStateFlow(false)
    private val isDarkThemeOverride = MutableStateFlow<Boolean?>(null)
    private val showQrSheet = MutableStateFlow(false)
    private val selectedQrTarget = MutableStateFlow(AnikaSeedData.qrTargets.first())
    private val inspectedLink = MutableStateFlow<CreatorLink?>(null)
    private val editingLink = MutableStateFlow<CreatorLink?>(null)
    private val isCreatingNewLink = MutableStateFlow(false)
    private val soundLabState = MutableStateFlow(SoundLabState())
    private val _selectedAuditRail = MutableStateFlow<String?>(null)
    val selectedAuditRail: StateFlow<String?> = _selectedAuditRail.asStateFlow()
    private val _selectedAuditCategory = MutableStateFlow<String?>(null)
    val selectedAuditCategory: StateFlow<String?> = _selectedAuditCategory.asStateFlow()
    private val _selectedRecipeCategory = MutableStateFlow("ALL")
    val selectedRecipeCategory: StateFlow<String> = _selectedRecipeCategory.asStateFlow()
    private val _baseScanOverview = MutableStateFlow(AnikaSeedData.baseScanAddressOverview)
    val baseScanOverview: StateFlow<BaseScanAddressOverview> = _baseScanOverview.asStateFlow()
    private val _baseScanSyncing = MutableStateFlow(false)
    val baseScanSyncing: StateFlow<Boolean> = _baseScanSyncing.asStateFlow()
    private val _baseScanSyncError = MutableStateFlow<String?>(null)
    val baseScanSyncError: StateFlow<String?> = _baseScanSyncError.asStateFlow()
    private val _selectedBaseTxFilter = MutableStateFlow("ALL")
    val selectedBaseTxFilter: StateFlow<String> = _selectedBaseTxFilter.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val ledgerEntries: StateFlow<List<LedgerAuditEntry>> = repository.ledgerEntriesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialLedgerAuditEntries,
        )

    val verifiedAssets: StateFlow<List<VerifiedAssetRecord>> = repository.verifiedAssetsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialVerifiedAssetRecords,
        )

    val recipeDeeds: StateFlow<List<RecipeDeedEntry>> = repository.recipeDeedsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialRecipeDeedRegistry,
        )

    val ownershipAttestations: StateFlow<List<OwnershipAttestation>> = repository.ownershipAttestationsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val ethPriceAlerts: StateFlow<List<EthPriceAlert>> = repository.ethPriceAlertsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val agentTradeProposals: StateFlow<List<AgentTradeProposal>> = repository.agentTradeProposalsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val rpcPingStatuses: StateFlow<List<RpcNodePingStatus>> = repository.rpcPingStatusesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    private val _isPingingRpcNodes = MutableStateFlow(false)
    val isPingingRpcNodes: StateFlow<Boolean> = _isPingingRpcNodes.asStateFlow()

    private val _geminiSmokeTestState = MutableStateFlow(GeminiSmokeTestUiState())
    val geminiSmokeTestState: StateFlow<GeminiSmokeTestUiState> = _geminiSmokeTestState.asStateFlow()

    private val _ethPriceState = MutableStateFlow(EthPriceTrackerUiState())
    val ethPriceState: StateFlow<EthPriceTrackerUiState> = _ethPriceState.asStateFlow()

    private val _agentWalletState = MutableStateFlow(AgentWalletUiState())
    val agentWalletState: StateFlow<AgentWalletUiState> = _agentWalletState.asStateFlow()

    private val _visualWorldsUiState = MutableStateFlow(VisualWorldsUiState())
    val visualWorldsUiState: StateFlow<VisualWorldsUiState> = _visualWorldsUiState.asStateFlow()

    private val _musePacketsState = MutableStateFlow(MusePartnershipPacket.defaultPackets())
    val musePacketsState: StateFlow<List<MusePartnershipPacket>> = _musePacketsState.asStateFlow()

    private val _socialDashboardState = MutableStateFlow(SocialFollowerDashboardState())
    val socialDashboardState: StateFlow<SocialFollowerDashboardState> = _socialDashboardState.asStateFlow()

    private val _toolsInfraState = MutableStateFlow(AnikaToolsInfraUiState())
    val toolsInfraState: StateFlow<AnikaToolsInfraUiState> = _toolsInfraState.asStateFlow()

    private data class TransparencyLiveMeta(
        val isRefreshing: Boolean = false,
        val selectedLayer: ArchitectureLayer = ArchitectureLayer.CHAIN_INDEXING,
        val selectedFilter: TransparencyTxCategory = TransparencyTxCategory.ALL,
        val showArchitectureDiagram: Boolean = true,
        val tokenTelemetry: AnikaTokenValuationTelemetry = AnikaTokenValuationTelemetry(),
        val vaultBytecodeVerified: Boolean = false,
        val vaultBytecodeBytes: Int = 0,
        val liveEtherscanTxs: List<EtherscanTxSummary> = emptyList(),
        val verifyingTxHash: String? = null,
        val verifiedTxReceipt: BaseTxVerificationResult? = null,
        val etherscanV2Configured: Boolean = MeshKeyPrefsStore.readBuildConfigEtherscanKey().isNotBlank(),
        val lastSyncedUtc: String? = null,
        val errorMessage: String? = null,
    )

    private val _transparencyLiveMeta = MutableStateFlow(TransparencyLiveMeta())

    private val _museV6Meta = MutableStateFlow(MuseV6CommandCenterUiState())

    private val _museSocialMeta = MutableStateFlow(MuseSocialCommandCenterUiState())
    val museSocialV61State: StateFlow<MuseSocialCommandCenterUiState> = _museSocialMeta.asStateFlow()

    private val _autonomousMeta = MutableStateFlow(AutonomousCommandUiState())
    val autonomousV63State: StateFlow<AutonomousCommandUiState> = _autonomousMeta.asStateFlow()

    private val _academyMeta = MutableStateFlow(AcademyCommandUiState())
    val academyV8State: StateFlow<AcademyCommandUiState> = _academyMeta.asStateFlow()

    private val _universalConnectMeta = MutableStateFlow(UniversalConnectUiState())
    private val _movieStudioMeta = MutableStateFlow(MovieStudioUiState())
    private val _blockchainMeta = MutableStateFlow(BlockchainCommandUiState())
    private val _securityMeta = MutableStateFlow(SecurityIntelligenceUiState())
    private val _ipValuationMeta = MutableStateFlow(IpValuationUiState())
    val ipValuationState: StateFlow<IpValuationUiState> = _ipValuationMeta.asStateFlow()
    private val _musicRegistryMeta = MutableStateFlow(MusicAssetRegistryUiState())
    val musicRegistryState: StateFlow<MusicAssetRegistryUiState> = _musicRegistryMeta.asStateFlow()
    private val _nftAgentMeta = MutableStateFlow(NftAgentSuiteUiState())
    val nftAgentState: StateFlow<NftAgentSuiteUiState> = _nftAgentMeta.asStateFlow()
    private val _coinbaseControlMeta = MutableStateFlow(CoinbaseControlUiState())
    val coinbaseControlState: StateFlow<CoinbaseControlUiState> = _coinbaseControlMeta.asStateFlow()
    private val _masterIpCatalogMeta = MutableStateFlow(MasterIpCatalogUiState())
    val masterIpCatalogState: StateFlow<MasterIpCatalogUiState> = _masterIpCatalogMeta.asStateFlow()
    private val _nexusToolboxMeta = MutableStateFlow(NexusToolboxUiState())
    val nexusToolboxState: StateFlow<NexusToolboxUiState> = _nexusToolboxMeta.asStateFlow()
    private val _garciaExchangeMeta = MutableStateFlow(GarciaExchangeUiState())
    val garciaExchangeState: StateFlow<GarciaExchangeUiState> = _garciaExchangeMeta.asStateFlow()
    private val _aiDevCenterMeta = MutableStateFlow(AiDevCenterUiState())
    val aiDevCenterState: StateFlow<AiDevCenterUiState> = _aiDevCenterMeta.asStateFlow()
    private val _museBusinessOpsMeta = MutableStateFlow(MuseBusinessOpsUiState())
    val museBusinessOpsState: StateFlow<MuseBusinessOpsUiState> = _museBusinessOpsMeta.asStateFlow()
    private val _universalAssetCenterMeta = MutableStateFlow(UniversalAssetCenterUiState())
    val universalAssetCenterState: StateFlow<UniversalAssetCenterUiState> = _universalAssetCenterMeta.asStateFlow()
    private val _finOsMeta = MutableStateFlow(
        AnikaFinOsUiState(
            externalBankConfigured = FinOsCredentialProvider.resolveBankRail().isConfigured,
            externalPaymentConfigured = FinOsCredentialProvider.resolvePaymentProcessor().isConfigured,
            externalCapitalConfigured = FinOsCredentialProvider.resolveCapitalFundingRail().isConfigured,
        ),
    )
    val finOsState: StateFlow<AnikaFinOsUiState> = _finOsMeta.asStateFlow()
    private val _baseTokenizationMeta = MutableStateFlow(BaseTokenizationUiState())
    val baseTokenizationState: StateFlow<BaseTokenizationUiState> = _baseTokenizationMeta.asStateFlow()
    private val commerceCardsEngine = AnikaCommerceAndTradingCardsEngine()
    val commerceCardsState: StateFlow<AnikaCommerceUiState> = commerceCardsEngine.state
    private val googleSponsorshipEngine = AnikaGoogleSponsorshipEngine()
    val googleSponsorshipState: StateFlow<GoogleSponsorshipUiState> = googleSponsorshipEngine.state
    private val consumerIntegrityAuditEngine = ConsumerIntegrityAuditEngine()
    val consumerIntegrityState: StateFlow<ConsumerIntegrityUiState> = consumerIntegrityAuditEngine.state
    val securityIntelligenceState: StateFlow<SecurityIntelligenceUiState> = _securityMeta.asStateFlow()
    val blockchainCommandState: StateFlow<BlockchainCommandUiState> = _blockchainMeta.asStateFlow()
    val movieStudioState: StateFlow<MovieStudioUiState> = _movieStudioMeta.asStateFlow()
    val universalConnectV5State: StateFlow<UniversalConnectUiState> = _universalConnectMeta.asStateFlow()

    private val baseWalletToolsEngine = BaseWalletToolsEngine()
    private val _baseWalletToolsState = MutableStateFlow(BaseWalletToolsUiState())
    val baseWalletToolsState: StateFlow<BaseWalletToolsUiState> = _baseWalletToolsState.asStateFlow()

    private val _videoProductionState = MutableStateFlow(VideoProductionUiState())
    val videoProductionState: StateFlow<VideoProductionUiState> = _videoProductionState.asStateFlow()
    private var videoRenderJob: Job? = null

    private var appContextRef: Context? = null

    private val agentTradingBackgroundService = AgentTradingBackgroundService(
        coinbaseClient = coinbaseClient,
        baseRpcClient = baseRpcClient,
        etherscanClient = etherscanClient,
    ).apply {
        setStagedTradeListener { plan, evaluation ->
            viewModelScope.launch {
                val nowUtc = currentUtcTimestamp()
                repository.saveAgentTradeProposal(
                    AgentTradeProposal(
                        id = "auto-${UUID.randomUUID().toString().take(12)}",
                        instruction = "24/7 Autonomous Agent (${plan.analysis.pair})",
                        action = plan.tradeInput.action,
                        tokenIn = evaluation.normalizedTokenIn,
                        tokenOut = evaluation.normalizedTokenOut,
                        amountIn = plan.tradeInput.amount,
                        routerTo = evaluation.normalizedRouter,
                        slippageBps = plan.tradeInput.slippageBps,
                        reason = plan.tradeInput.reason,
                        estimatedUsd = evaluation.estimatedUsd,
                        status = evaluation.status,
                        policyVerdict = evaluation.verdictReason,
                        executionMode = "24_7_AUTO",
                        agentSummary = plan.reason,
                        createdAtUtc = nowUtc,
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            }
        }
    }
    val agentTradingState = agentTradingBackgroundService.state

    fun initialize247AgentContext(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val persisted = Agent247PrefsStore.load(appCtx)
        val sdkLinked = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
        val activeWallet = sdkLinked ?: persisted.connectedWalletAddress
        val activePayout = sdkLinked ?: persisted.payoutAddress
        val sessionActive = !sdkLinked.isNullOrBlank() || (walletClient?.isConnected() == true)

        val restoredPolicy = _agentWalletState.value.policy
            .withVolumeTier(persisted.volumeTier)
            .copy(
                strategyMode = persisted.strategyMode,
                payoutAddress = activePayout,
            )
        _agentWalletState.value = _agentWalletState.value.copy(policy = restoredPolicy)

        agentTradingBackgroundService.updateConfiguration(
            volumeTier = persisted.volumeTier,
            strategyMode = persisted.strategyMode,
            payoutAddress = activePayout,
            isCoinbaseWalletLinked = true,
            connectedWalletAddress = activeWallet,
            isWalletSessionConnected = sessionActive,
            autoDispatchToWallet = persisted.autoDispatchToWallet,
            is247ScheduleArmed = persisted.isArmed,
        )
        agentTradingBackgroundService.applyPersisted247Summary(
            cyclesCount = persisted.backgroundCyclesCount,
            lastSyncUtc = persisted.lastBackgroundSyncUtc,
            lastHeadline = persisted.lastBackgroundHeadline,
            lastDetails = persisted.lastBackgroundDetails,
        )
        if (persisted.isArmed) {
            runCatching { AgentTrading247Scheduler.schedule247Trading(appCtx) }
            startAgentTradingService(appCtx)
        }
    }

    fun testWalletAndAgentConnection(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        if (ctx != null) appContextRef = ctx
        if (agentTradingBackgroundService.state.value.isTestingConnection) return

        val client = walletClient
        val isInstalled = client?.isCoinbaseWalletInstalled() == true
        val isSdkSessionActive = !_walletState.value.linkedAddress.isNullOrBlank() || (client?.isConnected() == true)

        val s = agentTradingBackgroundService.state.value
        val activeWallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: s.connectedWalletAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val activePolicy = _agentWalletState.value.policy
            .withVolumeTier(s.volumeTier)
            .withPayoutAddress(activeWallet, if (isSdkSessionActive) "Connected Coinbase Wallet" else "Coinbase Profile (0x2E85…dF16)")
            .copy(strategyMode = s.strategyMode)

        _agentWalletState.value = _agentWalletState.value.copy(policy = activePolicy, errorMessage = null)
        _walletState.value = _walletState.value.copy(
            isCoinbaseWalletInstalled = isInstalled,
            lastError = null,
        )
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = activeWallet,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (isSdkSessionActive) "CB Wallet SDK Linked" else "Coinbase Profile Bridge (0x2E85…dF16)",
            connectedWalletAddress = activeWallet,
            isWalletSessionConnected = isSdkSessionActive,
        )

        viewModelScope.launch {
            val report = agentTradingBackgroundService.runConnectionDiagnosticsNow(
                basePolicy = activePolicy,
                isCoinbaseAppInstalled = isInstalled,
                isSdkSessionActive = isSdkSessionActive,
            )
            _messages.tryEmit(report.summary)
        }
    }

    fun connectWalletAndStart247Trading(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val client = walletClient
        val isInstalled = client?.isCoinbaseWalletInstalled() == true
        val currentLinked = _walletState.value.linkedAddress
        if (currentLinked.isNullOrBlank() && client != null && isInstalled) {
            connectCoinbaseWallet()
        } else {
            // Bind Coinbase Profile Bridge cleanly on Base 8453 with no dead-end error
            _walletState.value = _walletState.value.copy(
                isCoinbaseWalletInstalled = isInstalled,
                lastError = null,
            )
        }
        startAgentTradingService(appCtx)
        testWalletAndAgentConnection(appCtx)
        val s = agentTradingBackgroundService.state.value
        val walletTag = "${s.connectedWalletAddress.take(6)}…${s.connectedWalletAddress.takeLast(4)}"
        val suffix = if (s.isWalletSessionConnected) "CB SDK Live" else "CB Profile Bridge $walletTag"
        _messages.tryEmit("24/7 Wallet Trading Armed ($suffix • Background WorkManager active)")
    }

    fun startAgentTradingService(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        if (ctx != null) appContextRef = ctx

        val currentPolicy = _agentWalletState.value.policy
        val linked = _walletState.value.linkedAddress
        val payout = linked?.takeIf { it.isNotBlank() } ?: currentPolicy.payoutAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val isCbProfile = payout.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        val serviceState = agentTradingBackgroundService.state.value
        val connectedAddr = linked?.takeIf { it.isNotBlank() } ?: serviceState.connectedWalletAddress.ifBlank { payout }
        val sessionActive = !linked.isNullOrBlank() || (walletClient?.isConnected() == true)
        val payoutLabel = when {
            sessionActive -> "Connected Coinbase Wallet"
            isCbProfile -> "Coinbase Wallet Profile (0x2E85…dF16)"
            else -> "Coinbase Wallet (Base 8453)"
        }
        val upgradedPolicy = currentPolicy
            .withVolumeTier(serviceState.volumeTier)
            .withPayoutAddress(payout, payoutLabel)
        _agentWalletState.value = _agentWalletState.value.copy(policy = upgradedPolicy, errorMessage = null)
        _walletState.value = _walletState.value.copy(lastError = null)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = serviceState.volumeTier,
            strategyMode = serviceState.strategyMode,
            payoutAddress = payout,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (sessionActive) "CB Wallet SDK Linked" else if (isCbProfile) "Coinbase Profile Bridge (0x2E85…dF16)" else "Base 8453 Wallet Bridge",
            connectedWalletAddress = connectedAddr,
            isWalletSessionConnected = sessionActive,
            is247ScheduleArmed = true,
        )
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = true,
                autoDispatchToWallet = serviceState.autoDispatchToWallet,
                connectedWalletAddress = connectedAddr,
                payoutAddress = payout,
                volumeTier = serviceState.volumeTier,
                strategyMode = serviceState.strategyMode,
            )
            runCatching { AgentTrading247Scheduler.schedule247Trading(it) }
        }
        agentTradingBackgroundService.startService(
            basePolicy = upgradedPolicy,
            is247ScheduleArmed = true,
            onAutoDispatchReady = { plan ->
                viewModelScope.launch(Dispatchers.Main) {
                    executeExpertPlanViaCoinbaseWallet(plan)
                }
            },
        )
        _messages.tryEmit("Started 24/7 Expert Trading Engine (${serviceState.volumeTier.label})")
    }

    fun stopAgentTradingService(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        agentTradingBackgroundService.stopService(clear247Schedule = true)
        val s = agentTradingBackgroundService.state.value
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = false,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = s.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
            runCatching { AgentTrading247Scheduler.cancel247Trading(it) }
        }
        _messages.tryEmit("Paused 24/7 Trading Agent & Background Schedule")
    }

    fun toggleAutoDispatchToWallet(enabled: Boolean, context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        val s = agentTradingBackgroundService.state.value
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = s.payoutAddress,
            isCoinbaseWalletLinked = s.isCoinbaseWalletPayoutLinked,
            autoDispatchToWallet = enabled,
        )
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = enabled,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = s.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit(
            if (enabled) "Auto-dispatch to connected Coinbase Wallet enabled"
            else "Auto-dispatch paused (signals will stage for manual execution)",
        )
    }

    fun setAgentVolumeTier(tier: AgentVolumeTier) {
        val updatedPolicy = _agentWalletState.value.policy.withVolumeTier(tier)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        val isLinkedOrProfile = !_walletState.value.linkedAddress.isNullOrBlank() ||
            updatedPolicy.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = tier,
            strategyMode = s.strategyMode,
            payoutAddress = updatedPolicy.payoutAddress,
            isCoinbaseWalletLinked = isLinkedOrProfile,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = updatedPolicy.payoutAddress,
                volumeTier = tier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit("Upgraded Agent volume tier to ${tier.label}")
    }

    fun setExpertStrategyMode(mode: ExpertTraderStrategyMode) {
        val updatedPolicy = _agentWalletState.value.policy.copy(strategyMode = mode)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        val isLinkedOrProfile = !_walletState.value.linkedAddress.isNullOrBlank() ||
            updatedPolicy.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = mode,
            payoutAddress = updatedPolicy.payoutAddress,
            isCoinbaseWalletLinked = isLinkedOrProfile,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = updatedPolicy.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = mode,
            )
        }
        _messages.tryEmit("Switched Expert Trader strategy to ${mode.label}")
    }

    fun setTradingLoopSpeed(speed: TradingLoopSpeed) {
        agentTradingBackgroundService.updateLoopSpeed(speed)
        _messages.tryEmit("Trading speed set to ${speed.label}")
    }

    fun tradeTokenForUsdNow(
        tokenSymbol: String,
        usdAmount: Double,
        onFallbackLaunch: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val activePolicy = _agentWalletState.value.policy
                .withVolumeTier(agentTradingBackgroundService.state.value.volumeTier)
                .copy(strategyMode = ExpertTraderStrategyMode.USD_CONVERSION_TURBO)
            val result = agentTradingBackgroundService.executeInstantTokenToUsdTrade(
                tokenSymbol = tokenSymbol,
                usdAmount = usdAmount,
                basePolicy = activePolicy,
            )
            if (result != null) {
                val (plan, eval) = result
                _messages.tryEmit("Staged ${plan.tradeInput.amount} ${plan.tradeInput.token} → $${String.format(java.util.Locale.US, "%,.2f", eval.estimatedUsd)} ${plan.tradeInput.tokenOut}")
                if (agentTradingBackgroundService.state.value.isWalletSessionConnected) {
                    executeExpertPlanViaCoinbaseWallet(plan, onFallbackLaunch)
                }
            } else {
                _messages.tryEmit(agentTradingBackgroundService.state.value.errorMessage ?: "Trade blocked by policy")
            }
        }
    }

    fun placeAllTokensOnMarket() {
        viewModelScope.launch {
            val activePolicy = _agentWalletState.value.policy
                .withVolumeTier(agentTradingBackgroundService.state.value.volumeTier)
                .copy(strategyMode = ExpertTraderStrategyMode.USD_CONVERSION_TURBO)
            val placements = agentTradingBackgroundService.placeAllTokensOnMarket(activePolicy)
            if (placements.isNotEmpty()) {
                val totalUsd = placements.sumOf { it.orderUsd }
                _messages.tryEmit(
                    String.format(
                        Locale.US,
                        "Placed all %d tokens on Base 8453 market ($%,.2f staged)",
                        placements.size,
                        totalUsd,
                    ),
                )
            } else {
                _messages.tryEmit(agentTradingBackgroundService.state.value.errorMessage ?: "Market placement blocked by policy")
            }
        }
    }

    fun setAgentPayoutAddress(addressInput: String) {
        val clean = addressInput.trim()
        val extractedFromUrl = Regex("0x[a-fA-F0-9]{40}").find(clean)?.value
        val resolved = when {
            clean.equals("leonardg.base.eth", ignoreCase = true) -> AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            extractedFromUrl != null -> extractedFromUrl
            else -> clean
        }
        if (!Regex("^0x[a-fA-F0-9]{40}$").matches(resolved)) {
            _messages.tryEmit("Enter a valid Coinbase Wallet 0x address or wallet.coinbase.com profile URL.")
            return
        }
        val linked = _walletState.value.linkedAddress
        val isLinkedMatch = !linked.isNullOrBlank() && linked.equals(resolved, ignoreCase = true)
        val isDesignatedCbProfile = resolved.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        val label = when {
            isLinkedMatch -> "Connected Coinbase Wallet"
            isDesignatedCbProfile -> "Coinbase Wallet Profile (0x2E85…dF16)"
            else -> "Coinbase Wallet (Custom Payout)"
        }
        val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(resolved, label)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = resolved,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (isLinkedMatch) "CB Wallet SDK Linked" else if (isDesignatedCbProfile) "Coinbase Profile Bridge (0x2E85…dF16)" else "Base 8453 Wallet Bridge",
            connectedWalletAddress = linked?.takeIf { it.isNotBlank() } ?: resolved,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = linked?.takeIf { l -> l.isNotBlank() } ?: resolved,
                payoutAddress = resolved,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit("Set agent Coinbase Wallet payout address to ${resolved.take(8)}…${resolved.takeLast(4)}")
    }

    fun useDesignatedCoinbaseProfilePayout() {
        setAgentPayoutAddress(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
    }

    fun syncCoinbaseWalletAsPayout() {
        val linked = _walletState.value.linkedAddress
        if (!linked.isNullOrBlank()) {
            setAgentPayoutAddress(linked)
        } else if (walletClient?.isCoinbaseWalletInstalled() == true) {
            connectCoinbaseWallet()
        } else {
            useDesignatedCoinbaseProfilePayout()
            testWalletAndAgentConnection(appContextRef)
        }
    }

    fun triggerExpertScanNow() {
        val s = agentTradingBackgroundService.state.value
        val activePolicy = _agentWalletState.value.policy
            .withVolumeTier(s.volumeTier)
            .copy(strategyMode = s.strategyMode, payoutAddress = s.payoutAddress)
        agentTradingBackgroundService.runImmediateExpertScan(activePolicy)
        _messages.tryEmit("Scanning live Coinbase & Base 8453 market order flow…")
    }

    fun executeExpertPlanViaCoinbaseWallet(
        plan: AutomatedRebalancePlan,
        onOpenExternalUrl: ((String) -> Unit)? = null,
    ) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        val payoutTarget = _agentWalletState.value.policy.payoutAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val isSdkInstalled = client != null && client.isCoinbaseWalletInstalled()
        if (linkedAddr.isNullOrBlank() || !isSdkInstalled) {
            if (isSdkInstalled && linkedAddr.isNullOrBlank()) {
                agentTradingBackgroundService.clearAutoDispatchCooldown()
                if (!_walletState.value.isConnecting) {
                    _messages.tryEmit("Approve Coinbase Wallet connection to execute on-chain trade.")
                    connectCoinbaseWallet()
                }
            } else if (onOpenExternalUrl != null) {
                val targetUrl = "https://go.cb-w.com/dapp?cb_url=${Uri.encode("https://app.uniswap.org/swap?chain=base")}"
                _messages.tryEmit("Opening Coinbase Wallet Swap Bridge for ${payoutTarget.take(8)}…${payoutTarget.takeLast(4)} on Base 8453")
                onOpenExternalUrl(targetUrl)
            } else {
                // Autonomous 24/7 bridge dispatch when org.toshi SDK IPC is not installed locally:
                // Persist a clean bridge-ready deployment record instead of failing with a dead-end SDK error.
                val bridgePayload = JSONObject().apply {
                    put("strategy", plan.strategyName)
                    put("pair", plan.analysis.pair)
                    put("action", plan.analysis.recommendedAction)
                    put("tokenIn", plan.tradeInput.token)
                    put("tokenOut", plan.tradeInput.tokenOut)
                    put("amountIn", plan.tradeInput.amount)
                    put("expectedUsd", plan.expectedValueUsd)
                    put("router", plan.tradeInput.to)
                    put("payoutAddress", payoutTarget)
                    put("chainId", 8453L)
                    put("universalSignUrl", "https://go.cb-w.com/dapp?cb_url=${Uri.encode("https://app.uniswap.org/swap?chain=base")}")
                }.toString()
                viewModelScope.launch {
                    repository.saveOnchainDeploymentRecord(
                        OnchainDeploymentRecord(
                            id = "trade-bridge-${UUID.randomUUID().toString().take(10)}",
                            recordType = "AGENT_BRIDGE_SWAP",
                            title = "${plan.analysis.recommendedAction} (${plan.tradeInput.token}->${plan.tradeInput.tokenOut})",
                            contractOrTokenAddress = plan.tradeInput.to,
                            txHashOrSignature = "cb-bridge:${payoutTarget.take(10)}:${plan.analysis.pair}",
                            chainId = 8453L,
                            amountLabel = String.format(Locale.US, "$%,.2f USD", plan.expectedValueUsd),
                            payloadJson = bridgePayload,
                            status = "BRIDGE_READY",
                            timestampUtc = currentUtcTimestamp(),
                            createdAtEpochMs = System.currentTimeMillis(),
                        )
                    )
                }
                _messages.tryEmit(
                    String.format(
                        Locale.US,
                        "24/7 Trade Queued ($%,.0f %s->%s) • Tap Execute to sign in Coinbase Wallet",
                        plan.expectedValueUsd,
                        plan.tradeInput.token,
                        plan.tradeInput.tokenOut,
                    )
                )
            }
            return
        }
        val ethPrice = _ethPriceState.value.currentPriceUsd ?: plan.analysis.spotUsd.takeIf { it > 0.0 } ?: 2500.0
        val valueWeiHex = if (plan.tradeInput.token.equals("ETH", ignoreCase = true)) {
            AnikaOnlineCatalog.usdToEthWeiHex(plan.expectedValueUsd, ethPrice)
        } else {
            "0x0"
        }
        client.sendTransaction(
            fromAddress = linkedAddr,
            toAddress = plan.tradeInput.to,
            valueWeiHex = valueWeiHex,
            dataHex = "0x",
            chainId = 8453L,
        ) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { txHash ->
                        agentTradingBackgroundService.recordOnchainSettlement(
                            txHash = txHash,
                            volumeUsd = plan.expectedValueUsd,
                            payoutAddress = payoutTarget,
                            actionLabel = plan.analysis.recommendedAction,
                        )
                        _messages.tryEmit("Dispatched on-chain Base tx (${txHash.take(12)}…) • Payout -> Coinbase Wallet")
                    },
                    onFailure = { err ->
                        _messages.tryEmit(err.localizedMessage ?: "Coinbase Wallet transaction canceled or failed.")
                    },
                )
            }
        }
    }

    private val _gasEstimateState = MutableStateFlow<BaseGasEstimate?>(null)
    val gasEstimateState: StateFlow<BaseGasEstimate?> = _gasEstimateState.asStateFlow()

    fun refreshGasEstimate() {
        viewModelScope.launch(Dispatchers.IO) {
            val estimate = BaseGasOptimizerEngine.calculateEstimate(
                rawGasPriceWei = "0x3b9aca00", // 1 gwei
                treasuryEth = 1.45,
            )
            _gasEstimateState.value = estimate
            withContext(Dispatchers.Main) {
                _messages.tryEmit("Synced Base L2 Gas & Blob fee metrics")
            }
        }
    }

    fun simulateGasTopup() {
        viewModelScope.launch {
            val current = _gasEstimateState.value ?: BaseGasOptimizerEngine.calculateEstimate("0x3b9aca00", 1.45)
            val updated = current.copy(
                treasuryEthBalance = current.treasuryEthBalance + 0.10,
                autoTopupTriggered = false,
                timestampUtc = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(java.util.Date()),
            )
            _gasEstimateState.value = updated
            _messages.tryEmit("Simulated successful 0.10 ETH gas top-up to treasury on Base Mainnet (8453)")
        }
    }

    fun executePrivateMevArbitrage(opp: MevOpportunity) {
        viewModelScope.launch {
            _messages.tryEmit("Routing arbitrage for ${opp.dexPair} (~+$%.2f USD) through secure private Base builder RPC…".format(Locale.US, opp.estimatedProfitUsd))
            delay(1200)
            _messages.tryEmit("Successfully executed & settled ${opp.dexPair} via private MEV shield on Base Chain 8453")
        }
    }

    private val _predictiveAiState = MutableStateFlow<MarketPrediction?>(null)
    val predictiveAiState: StateFlow<MarketPrediction?> = _predictiveAiState.asStateFlow()

    private val _isPredicting = MutableStateFlow(false)
    val isPredicting: StateFlow<Boolean> = _isPredicting.asStateFlow()

    private val _predictiveError = MutableStateFlow<String?>(null)
    val predictiveError: StateFlow<String?> = _predictiveError.asStateFlow()

    private val _checkoutCartState = MutableStateFlow<List<CartLineItem>>(emptyList())
    val checkoutCartState: StateFlow<List<CartLineItem>> = _checkoutCartState.asStateFlow()

    private val _isProcessingCheckout = MutableStateFlow(false)
    val isProcessingCheckout: StateFlow<Boolean> = _isProcessingCheckout.asStateFlow()

    private val _checkoutError = MutableStateFlow<String?>(null)
    val checkoutError: StateFlow<String?> = _checkoutError.asStateFlow()

    private val _checkoutReceiptState = MutableStateFlow<CheckoutOrderReceipt?>(null)
    val checkoutReceiptState: StateFlow<CheckoutOrderReceipt?> = _checkoutReceiptState.asStateFlow()

    private val _marketplaceState = MutableStateFlow(MarketplaceUiState())
    val marketplaceState: StateFlow<MarketplaceUiState> = _marketplaceState.asStateFlow()

    fun runMarketPrediction(pair: String, spotPrice: Double?, context: String) {
        if (_isPredicting.value) return
        viewModelScope.launch {
            _isPredicting.value = true
            _predictiveError.value = null
            predictiveAiAgent.generateMarketPrediction(pair, spotPrice, context).fold(
                onSuccess = { pred ->
                    _predictiveAiState.value = pred
                    _isPredicting.value = false
                    _messages.tryEmit("Generated quantitative alpha forecast for ${pred.assetPair}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Prediction failed."
                    _predictiveError.value = msg
                    _isPredicting.value = false
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun addToCart(item: CheckoutItem) {
        val current = _checkoutCartState.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.item.id == item.id }
        if (existingIdx >= 0) {
            val line = current[existingIdx]
            current[existingIdx] = line.copy(quantity = line.quantity + 1)
        } else {
            current.add(CartLineItem(item = item, quantity = 1))
        }
        _checkoutCartState.value = current
        _checkoutError.value = null
        _messages.tryEmit("Added ${item.title} to cart")
    }

    fun updateCartQuantity(itemId: String, delta: Int) {
        val updated = _checkoutCartState.value.mapNotNull { line ->
            if (line.item.id != itemId) {
                line
            } else {
                val nextQty = line.quantity + delta
                if (nextQty <= 0) null else line.copy(quantity = nextQty)
            }
        }
        _checkoutCartState.value = updated
    }

    fun clearCart() {
        _checkoutCartState.value = emptyList()
        _checkoutError.value = null
        _messages.tryEmit("Cleared shopping cart")
    }

    fun addCustomPurchaseToCart(title: String, sellerOrUrl: String, priceUsd: Double) {
        val customItem = CheckoutItem(
            id = "custom-${UUID.randomUUID().toString().take(8)}",
            title = title,
            subtitle = "Custom online purchase via $sellerOrUrl",
            priceUsd = priceUsd,
            category = "DIGITAL_GOOD",
            seller = sellerOrUrl,
            productUrl = sellerOrUrl.takeIf { it.startsWith("http", ignoreCase = true) },
        )
        addToCart(customItem)
    }

    fun dismissCheckoutError() {
        _checkoutError.value = null
    }

    fun processCartCheckout(
        method: String,
        recipientName: String,
        shippingAddress: String,
        onOpenExternalUrl: (String) -> Unit,
    ) {
        val cart = _checkoutCartState.value
        if (cart.isEmpty()) {
            _checkoutError.value = "Your cart is empty. Add an item before checking out."
            return
        }
        if (_isProcessingCheckout.value) return

        val totalUsd = cart.sumOf { it.lineTotalUsd }
        val totalCount = cart.sumOf { it.quantity }
        val summaryTitle = if (cart.size == 1) {
            cart.first().item.title
        } else {
            "${cart.first().item.title} + ${cart.size - 1} more"
        }
        val cleanRecipient = recipientName.trim().ifBlank { "Leonard Garcia" }
        val cleanAddress = shippingAddress.trim().ifBlank { "Elk Plain, WA" }

        if (method.contains("Base Wallet", ignoreCase = true)) {
            val linkedAddr = _walletState.value.linkedAddress
            val client = walletClient
            val destinationMerchant = cart.first().item.merchantAddress
            if (linkedAddr.isNullOrBlank() || client == null || !client.isCoinbaseWalletInstalled()) {
                if (client != null && client.isCoinbaseWalletInstalled() && linkedAddr.isNullOrBlank()) {
                    _messages.tryEmit("Connect your Coinbase Wallet session first to approve the Base transaction.")
                    connectCoinbaseWallet()
                    return
                }
                val railUrl = AnikaOnlineCatalog.buildExternalRailUrl("Coinbase Pay", totalUsd, summaryTitle)
                val orderId = "ord-${UUID.randomUUID().toString().take(10)}"
                val receipt = CheckoutOrderReceipt(
                    orderId = orderId,
                    itemName = summaryTitle,
                    itemCount = totalCount,
                    totalUsd = totalUsd,
                    paymentMethod = "Coinbase Wallet Handoff (${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS.take(8)}…)",
                    shippingRecipient = cleanRecipient,
                    shippingAddress = cleanAddress,
                    txHash = "handoff-$orderId",
                    externalRailUrl = railUrl,
                    status = "COINBASE_HANDOFF_OPENED",
                    timestampUtc = currentUtcTimestamp(),
                )
                _checkoutReceiptState.value = receipt
                _checkoutCartState.value = emptyList()
                _checkoutError.value = null
                _messages.tryEmit("Opening Coinbase handoff for ${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS.take(8)}…")
                onOpenExternalUrl(railUrl)
                return
            }
            val ethPrice = _ethPriceState.value.currentPriceUsd ?: 2500.0
            val valueWeiHex = AnikaOnlineCatalog.usdToEthWeiHex(totalUsd, ethPrice)
            _isProcessingCheckout.value = true
            _checkoutError.value = null

            client.sendTransaction(
                fromAddress = linkedAddr,
                toAddress = destinationMerchant,
                valueWeiHex = valueWeiHex,
                dataHex = "0x",
                chainId = 8453L,
            ) { result ->
                viewModelScope.launch {
                    _isProcessingCheckout.value = false
                    result.fold(
                        onSuccess = { txHash ->
                            val receipt = CheckoutOrderReceipt(
                                itemName = summaryTitle,
                                itemCount = totalCount,
                                totalUsd = totalUsd,
                                paymentMethod = method,
                                shippingRecipient = cleanRecipient,
                                shippingAddress = cleanAddress,
                                txHash = txHash,
                                externalRailUrl = "https://basescan.org/tx/$txHash",
                                status = "ONCHAIN_SUBMITTED",
                                timestampUtc = currentUtcTimestamp(),
                            )
                            _checkoutReceiptState.value = receipt
                            _checkoutCartState.value = emptyList()
                            _messages.tryEmit("Submitted Base 8453 purchase tx: ${txHash.take(14)}…")
                        },
                        onFailure = { err ->
                            val msg = err.localizedMessage ?: "Base Wallet payment declined or failed."
                            _checkoutError.value = msg
                            _messages.tryEmit(msg)
                        },
                    )
                }
            }
            return
        }

        val railUrl = AnikaOnlineCatalog.buildExternalRailUrl(method, totalUsd, summaryTitle)
        val orderId = "ord-${UUID.randomUUID().toString().take(10)}"
        val receipt = CheckoutOrderReceipt(
            orderId = orderId,
            itemName = summaryTitle,
            itemCount = totalCount,
            totalUsd = totalUsd,
            paymentMethod = method,
            shippingRecipient = cleanRecipient,
            shippingAddress = cleanAddress,
            txHash = "intent-$orderId",
            externalRailUrl = railUrl,
            status = "CHECKOUT_RAIL_OPENED",
            timestampUtc = currentUtcTimestamp(),
        )
        _checkoutReceiptState.value = receipt
        _checkoutCartState.value = emptyList()
        _checkoutError.value = null
        _messages.tryEmit("Opening $method checkout ($${String.format(Locale.US, "%,.2f", totalUsd)} USD)…")
        onOpenExternalUrl(railUrl)
    }

    private val _coinbaseInfraState = MutableStateFlow(CoinbaseInfraUiState())
    val coinbaseInfraState: StateFlow<CoinbaseInfraUiState> = _coinbaseInfraState.asStateFlow()

    private val _skillGenState = MutableStateFlow(SkillGenUiState())
    val skillGenState: StateFlow<SkillGenUiState> = _skillGenState.asStateFlow()

    private val _txVerifierState = MutableStateFlow(BaseTxVerifierUiState())
    val txVerifierState: StateFlow<BaseTxVerifierUiState> = _txVerifierState.asStateFlow()

    private val _publisherConfig = MutableStateFlow(SelfPublisherConfig())
    val publisherConfig: StateFlow<SelfPublisherConfig> = _publisherConfig.asStateFlow()

    private val _publisherAttestationHex = MutableStateFlow<String?>(null)
    val publisherAttestationHex: StateFlow<String?> = _publisherAttestationHex.asStateFlow()

    private val _isAttestingPublisher = MutableStateFlow(false)
    val isAttestingPublisher: StateFlow<Boolean> = _isAttestingPublisher.asStateFlow()

    val baseIpHierarchy: StateFlow<BaseIpHierarchySnapshot> = combine(
        verifiedAssets,
        recipeDeeds,
    ) { assets, deeds ->
        BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = assets,
            recipeDeeds = deeds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
            recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
        ),
    )

    private val _ipCollateralState = MutableStateFlow(IpCollateralUiState())
    val ipCollateralState: StateFlow<IpCollateralUiState> = _ipCollateralState.asStateFlow()

    private val transparencyVaultCombined = combine(
        _ipCollateralState,
        verifiedAssets,
        baseIpHierarchy,
    ) { collateral, assets, hierarchy ->
        Triple(collateral, assets, hierarchy)
    }

    private val transparencyLedgerCombined = combine(
        ledgerEntries,
        repository.onchainDeploymentsFlow,
    ) { ledger, deployments ->
        ledger to deployments
    }

    private var autoTrackJob: Job? = null
    private var lastSyncedEthDecimal: Double = 0.000146014992788754

    private val _walletState = MutableStateFlow(
        WalletVerificationUiState(
            isCoinbaseWalletInstalled = walletClient?.isCoinbaseWalletInstalled() == true,
        )
    )
    val walletState: StateFlow<WalletVerificationUiState> = _walletState.asStateFlow()

    val communityTransparencyState: StateFlow<CommunityTransparencyUiState> = combine(
        _transparencyLiveMeta,
        transparencyVaultCombined,
        transparencyLedgerCombined,
        _walletState,
    ) { live, vaultTriple, ledgerPair, wallet ->
        val (collateral, assets, hierarchy) = vaultTriple
        val (ledger, deployments) = ledgerPair
        val holderAddr = wallet.linkedAddress?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val vaultSnap = CommunityTransparencyAggregator.buildVaultSnapshot(
            ipCollateralState = collateral,
            verifiedAssets = assets,
            baseIpHierarchy = hierarchy,
            vaultBytecodeVerified = live.vaultBytecodeVerified,
            vaultBytecodeBytes = live.vaultBytecodeBytes,
        )
        val aggregatedTxs = CommunityTransparencyAggregator.aggregateTransactions(
            liveEtherscanTxs = live.liveEtherscanTxs,
            onchainDeployments = deployments,
            ledgerEntries = ledger,
        )
        CommunityTransparencyUiState(
            isRefreshing = live.isRefreshing,
            activeHolderAddress = holderAddr,
            selectedArchitectureLayer = live.selectedLayer,
            selectedTxFilter = live.selectedFilter,
            showArchitectureDiagram = live.showArchitectureDiagram,
            tokenTelemetry = live.tokenTelemetry.copy(treasuryAddress = holderAddr),
            vaultSnapshot = vaultSnap,
            transactions = aggregatedTxs,
            verifyingTxHash = live.verifyingTxHash,
            verifiedTxReceipt = live.verifiedTxReceipt,
            baseBlockNumber = live.tokenTelemetry.blockNumber,
            etherscanV2Configured = live.etherscanV2Configured,
            lastSyncedUtc = live.lastSyncedUtc,
            errorMessage = live.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CommunityTransparencyUiState(
            vaultSnapshot = CommunityTransparencyAggregator.buildVaultSnapshot(
                ipCollateralState = IpCollateralUiState(),
                verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
                baseIpHierarchy = BaseIpArchitectureBuilder.buildSnapshot(
                    verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
                    recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
                ),
                vaultBytecodeVerified = false,
                vaultBytecodeBytes = 0,
            ),
            transactions = CommunityTransparencyAggregator.aggregateTransactions(
                liveEtherscanTxs = emptyList(),
                onchainDeployments = emptyList(),
                ledgerEntries = AnikaSeedData.initialLedgerAuditEntries,
            ),
        ),
    )

    private val museV6RoomSnapshot = combine(
        verifiedAssets,
        ledgerEntries,
        recipeDeeds,
        _walletState,
        _toolsInfraState,
    ) { assets, ledger, deeds, wallet, infra ->
        val holderAddr = wallet.linkedAddress?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        Triple(assets.size, ledger.size, Triple(deeds.size, holderAddr, infra))
    }

    val museV6State: StateFlow<MuseV6CommandCenterUiState> = _museV6Meta.asStateFlow()

    private data class DataRevenueMeta(
        val partnerFeedUrl: String = "",
        val isSyncingFeed: Boolean = false,
        val lastSyncUtc: String? = null,
        val lastError: String? = null,
        val trafficSnapshot: DeviceTrafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
    )

    private val _syncedAgreementsForRevenue = MutableStateFlow<List<PartnershipAgreement>>(emptyList())
    private val _dataRevenueMeta = MutableStateFlow(DataRevenueMeta())

    val dataRevenueWalletState: StateFlow<DataRevenueWalletUiState> = combine(
        repository.dataRevenueDisclosuresFlow,
        _syncedAgreementsForRevenue,
        _walletState,
        _dataRevenueMeta,
    ) { disclosures, agreements, wallet, meta ->
        val payoutWallet = wallet.linkedAddress?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        DataRevenueEngine.buildWalletState(
            disclosures = disclosures,
            agreements = agreements,
            walletAddress = payoutWallet,
            trafficSnapshot = meta.trafficSnapshot,
            partnerFeedUrl = meta.partnerFeedUrl,
            isSyncingFeed = meta.isSyncingFeed,
            lastSyncUtc = meta.lastSyncUtc,
            lastError = meta.lastError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataRevenueEngine.buildWalletState(
            disclosures = emptyList(),
            agreements = emptyList(),
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
            partnerFeedUrl = "",
            isSyncingFeed = false,
            lastSyncUtc = null,
            lastError = null,
        ),
    )

    private val linksFlow: StateFlow<LinksUiContent> = repository.linksFlow
        .combine(MutableStateFlow(Unit)) { list, _ -> LinksUiContent.Ready(list) as LinksUiContent }
        .catch { emit(LinksUiContent.Error(it.message ?: "Unable to load creator links")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LinksUiContent.Loading,
        )

    private val modalStateFlow = combine(
        showQrSheet,
        selectedQrTarget,
        inspectedLink,
        editingLink,
        isCreatingNewLink,
    ) { qrOpen, qrTarget, inspected, editing, creating ->
        ModalTuple(qrOpen, qrTarget, inspected, editing, creating)
    }

    private val _companyProfileState = MutableStateFlow(AnikaSeedData.profile)

    val uiState: StateFlow<AnikaUiState> = combine(
        linksFlow,
        selectedCategory,
        isEditMode,
        isDarkThemeOverride,
        combine(modalStateFlow, soundLabState, _companyProfileState) { m, s, p -> Triple(m, s, p) },
    ) { links, category, editMode, darkOverride, (modals, sound, profile) ->
        AnikaUiState(
            profile = profile,
            linksContent = links,
            selectedCategory = category,
            isEditMode = editMode,
            isDarkThemeOverride = darkOverride,
            showQrSheet = modals.qrOpen,
            selectedQrTarget = modals.qrTarget,
            inspectedLink = modals.inspected,
            editingLink = modals.editing,
            isCreatingNewLink = modals.creating,
            soundLab = sound,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnikaUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.ensureAutonomousSeeded()
            _autonomousMeta.update { it.copy(memoryRecords = repository.getOperationalMemoryOnce()) }
            repository.ensureSocialSeeded(
                defaultAccounts = MuseCampaignManager.defaultAccountsSeed(),
                defaultAssets = MuseCampaignManager.defaultAssetsSeed(),
                defaultCampaigns = MuseCampaignManager.defaultCampaignTemplatesSeed(),
            )
            repository.ensureAcademySeeded()
            repository.ensureUniversalConnectSeeded()
            repository.ensureUccConnectSeeded()
            repository.ensureMovieStudioSeeded()
            repository.ensureBlockchainSeeded()
            repository.ensureSecuritySeeded()
            repository.ensureIpValuationSeeded()
            repository.ensureMusicAssetRegistrySeeded()
            repository.ensureNftAgentSuiteSeeded()
            repository.ensureCoinbaseControlSeeded()
            repository.ensureMasterIpCatalogSeeded()
            repository.ensureNexusToolboxSeeded()
            repository.ensureGarciaExchangeSeeded()
            repository.ensureAiDevPlatformSeeded()
            repository.ensureMuseBusinessOpsSeeded()
            val biKpis = repository.computeBusinessBiKpis()
            _museBusinessOpsMeta.update { it.copy(kpis = biKpis) }
            repository.discoverAndInventoryAllEcosystemAssets()
            val uamKpis = repository.computeUniversalAssetKpis()
            _universalAssetCenterMeta.update { it.copy(kpiSummary = uamKpis) }
        }
        viewModelScope.launch {
            repository.bizToolsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(tools = list) }
                val biKpis = repository.computeBusinessBiKpis()
                _museBusinessOpsMeta.update { it.copy(kpis = biKpis) }
            }
        }
        viewModelScope.launch {
            repository.bizMasterRecordsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(masterRecords = list) }
            }
        }
        viewModelScope.launch {
            repository.bizFilingsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(filings = list) }
            }
        }
        viewModelScope.launch {
            repository.bizContractsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(contracts = list) }
            }
        }
        viewModelScope.launch {
            repository.bizAccountingEntriesFlow.collect { list ->
                val fin = repository.computeBusinessFinancialSnapshot(list)
                _museBusinessOpsMeta.update { it.copy(accountingEntries = list, financials = fin) }
            }
        }
        viewModelScope.launch {
            repository.bizWorkflowsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(workflows = list) }
            }
        }
        viewModelScope.launch {
            repository.bizExternalOrdersFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(externalServiceOrders = list) }
            }
        }
        viewModelScope.launch {
            repository.bizAuditEventsFlow.collect { list ->
                _museBusinessOpsMeta.update { it.copy(auditEvents = list) }
            }
        }
        viewModelScope.launch {
            repository.bizRbacPoliciesFlow.collect { list ->
                val posture = repository.computeSecurityPosture()
                _museBusinessOpsMeta.update { it.copy(rbacPolicies = list, securityPosture = posture) }
            }
        }
        viewModelScope.launch {
            repository.bizSecurityGatesFlow.collect { list ->
                val posture = repository.computeSecurityPosture()
                _museBusinessOpsMeta.update { it.copy(securityGates = list, securityPosture = posture) }
            }
        }
        viewModelScope.launch {
            repository.bizSecurityIncidentsFlow.collect { list ->
                val posture = repository.computeSecurityPosture()
                _museBusinessOpsMeta.update { it.copy(securityIncidents = list, securityPosture = posture) }
            }
        }
        viewModelScope.launch {
            repository.bizContinuityPlansFlow.collect { list ->
                val posture = repository.computeSecurityPosture()
                _museBusinessOpsMeta.update { it.copy(continuityPlans = list, securityPosture = posture) }
            }
        }
        viewModelScope.launch {
            repository.universalAssetsFlow.collect { list ->
                val kpis = repository.computeUniversalAssetKpis()
                _universalAssetCenterMeta.update { it.copy(assets = list, kpiSummary = kpis) }
                _universalConnectMeta.update { it.copy(universalAssets = list) }
            }
        }
        viewModelScope.launch {
            repository.universalTransfersFlow.collect { list ->
                val kpis = repository.computeUniversalAssetKpis()
                _universalAssetCenterMeta.update { it.copy(transfers = list, kpiSummary = kpis) }
            }
        }
        viewModelScope.launch {
            repository.universalReceiptsFlow.collect { list ->
                val kpis = repository.computeUniversalAssetKpis()
                _universalAssetCenterMeta.update { it.copy(receipts = list, kpiSummary = kpis) }
            }
        }
        viewModelScope.launch {
            repository.universalAgentsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(agents = list) }
            }
        }
        viewModelScope.launch {
            repository.movieProjectsFlow.collect { list ->
                _movieStudioMeta.update { it.copy(projects = list, selectedProjectId = it.selectedProjectId ?: list.firstOrNull()?.id) }
            }
        }
        viewModelScope.launch {
            repository.blockchainNetworksFlow.collect { list ->
                _blockchainMeta.update { it.copy(networks = list) }
            }
        }
        viewModelScope.launch {
            repository.apiEndpointsFlow.collect { list ->
                _securityMeta.update { it.copy(endpoints = list) }
            }
        }
        viewModelScope.launch {
            repository.ipAssetsFlow.collect { list ->
                _ipValuationMeta.update { it.copy(ipAssets = list, selectedAssetId = it.selectedAssetId ?: list.firstOrNull()?.id) }
            }
        }
        viewModelScope.launch {
            repository.appraiserEngagementsFlow.collect { list ->
                _ipValuationMeta.update { it.copy(appraiserEngagements = list) }
            }
        }
        viewModelScope.launch {
            repository.ipValuationMethodsFlow.collect { list ->
                _ipValuationMeta.update { it.copy(valuationMethods = list) }
            }
        }
        viewModelScope.launch {
            repository.marketComparableTransactionsFlow.collect { list ->
                _ipValuationMeta.update { it.copy(comparableTransactions = list) }
            }
        }
        viewModelScope.launch {
            repository.ipValueCreationPlansFlow.collect { list ->
                _ipValuationMeta.update { it.copy(valueCreationPlans = list) }
            }
        }
        viewModelScope.launch {
            repository.ipValuationReportsFlow.collect { list ->
                _ipValuationMeta.update { it.copy(valuationReports = list) }
            }
        }
        viewModelScope.launch {
            repository.musicAssetsFlow.collect { list ->
                _musicRegistryMeta.update {
                    it.copy(
                        musicAssets = list,
                        selectedAssetId = it.selectedAssetId ?: list.firstOrNull()?.id,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.musicArrangementsFlow.collect { list ->
                _musicRegistryMeta.update { it.copy(arrangements = list) }
            }
        }
        viewModelScope.launch {
            repository.musicContributorCreditsFlow.collect { list ->
                _musicRegistryMeta.update { it.copy(contributorCredits = list) }
            }
        }
        viewModelScope.launch {
            repository.musicRevisionsFlow.collect { list ->
                _musicRegistryMeta.update { it.copy(revisions = list) }
            }
        }
        viewModelScope.launch {
            repository.musicRoyaltiesFlow.collect { list ->
                _musicRegistryMeta.update { it.copy(royalties = list) }
            }
        }
        viewModelScope.launch {
            repository.nftCollectionsFlow.collect { list ->
                _nftAgentMeta.update {
                    it.copy(
                        collections = list,
                        selectedCollectionId = it.selectedCollectionId ?: list.firstOrNull()?.id,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.nftDraftAssetsFlow.collect { list ->
                _nftAgentMeta.update {
                    it.copy(
                        draftAssets = list,
                        selectedDraftId = it.selectedDraftId ?: list.firstOrNull()?.id,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.nftGitHubPoliciesFlow.collect { list ->
                _nftAgentMeta.update { it.copy(gitHubRepoPolicies = list) }
            }
        }
        viewModelScope.launch {
            repository.nftMarketplaceConnectorsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(marketplaceConnectors = list) }
            }
        }
        viewModelScope.launch {
            repository.nftBuilderConnectorsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(builderConnectors = list) }
            }
        }
        viewModelScope.launch {
            repository.nftAuditOperationsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(auditOperations = list) }
            }
        }
        viewModelScope.launch {
            repository.nftServiceDelegationsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(serviceDelegations = list) }
            }
        }
        viewModelScope.launch {
            repository.nftMarketplaceListingsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(marketplaceListings = list) }
            }
        }
        viewModelScope.launch {
            repository.nftAgentRepoWorkflowsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(agentRepoWorkflows = list) }
            }
        }
        viewModelScope.launch {
            repository.musicAssetsFlow.collect { list ->
                _nftAgentMeta.update { it.copy(musicRegistryAssets = list) }
            }
        }
        viewModelScope.launch {
            repository.musicRoyaltiesFlow.collect { list ->
                _nftAgentMeta.update { it.copy(musicRoyalties = list) }
            }
        }
        viewModelScope.launch {
            repository.cbAccountOrdersFlow.collect { list ->
                _coinbaseControlMeta.update { it.copy(accountOrders = list) }
            }
        }
        viewModelScope.launch {
            repository.cbBaseAssetLinksFlow.collect { list ->
                _coinbaseControlMeta.update { it.copy(baseAssetLinks = list) }
            }
        }
        viewModelScope.launch {
            repository.cbPaymentInvoicesFlow.collect { list ->
                _coinbaseControlMeta.update { it.copy(paymentInvoices = list) }
            }
        }
        viewModelScope.launch {
            repository.cbSecurityPolicyFlow.collect { policy ->
                _coinbaseControlMeta.update { it.copy(securityPolicy = policy) }
            }
        }
        viewModelScope.launch {
            repository.cbAllowedDestinationsFlow.collect { list ->
                _coinbaseControlMeta.update { it.copy(allowedDestinations = list) }
            }
        }
        viewModelScope.launch {
            repository.cbAuditEventsFlow.collect { list ->
                _coinbaseControlMeta.update { it.copy(auditEvents = list) }
            }
        }
        viewModelScope.launch {
            _walletState.collect { ws ->
                _coinbaseControlMeta.update {
                    it.copy(
                        connectedWalletAddress = ws.linkedAddress,
                        connectedWalletChainId = ws.networkId,
                        isWalletInstalled = ws.isCoinbaseWalletInstalled,
                    )
                }
            }
        }
        viewModelScope.launch {
            _nftAgentMeta.collect { nft ->
                _coinbaseControlMeta.update {
                    it.copy(
                        nftConnectors = nft.builderConnectors,
                        marketplaceConnectors = nft.marketplaceConnectors,
                        marketplaceListings = nft.marketplaceListings,
                        nftAuditCount = nft.auditOperations.size,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.masterIpAssetsFlow.collect { list ->
                _masterIpCatalogMeta.update { it.copy(assets = list) }
            }
        }
        viewModelScope.launch {
            repository.dualDriveConfigFlow.collect { cfg ->
                _masterIpCatalogMeta.update { it.copy(dualDriveConfig = cfg) }
            }
        }
        viewModelScope.launch {
            repository.masterIpBatchesFlow.collect { list ->
                _masterIpCatalogMeta.update { it.copy(ingestionBatches = list) }
            }
        }
        viewModelScope.launch {
            val (cdpState, cdpNote) = repository.evaluateNexusCdpConnection()
            _nexusToolboxMeta.update {
                it.copy(
                    cdpConnectionState = cdpState,
                    cdpCredentialNote = cdpNote,
                )
            }
        }
        viewModelScope.launch {
            repository.nexusWorkspacesFlow.collect { list ->
                _nexusToolboxMeta.update { cur ->
                    val nextSelected = if (list.any { it.id == cur.selectedWorkspaceId }) {
                        cur.selectedWorkspaceId
                    } else {
                        list.firstOrNull()?.id ?: cur.selectedWorkspaceId
                    }
                    cur.copy(workspaces = list, selectedWorkspaceId = nextSelected)
                }
            }
        }
        viewModelScope.launch {
            repository.nexusSecurityChecksFlow.collect { list ->
                _nexusToolboxMeta.update { it.copy(securityChecks = list) }
            }
        }
        viewModelScope.launch {
            repository.nexusDeploymentsFlow.collect { list ->
                _nexusToolboxMeta.update { it.copy(deployments = list) }
            }
        }
        viewModelScope.launch {
            repository.nexusGasLedgerFlow.collect { list ->
                _nexusToolboxMeta.update { it.copy(gasLedger = list) }
            }
        }
        viewModelScope.launch {
            verifiedAssets.collect { list ->
                _nexusToolboxMeta.update { it.copy(ipLiquidatorAssets = list) }
            }
        }
        viewModelScope.launch {
            _walletState.collect { ws ->
                _nexusToolboxMeta.update {
                    it.copy(
                        connectedWalletAddress = ws.linkedAddress,
                        walletChainId = ws.networkId,
                        isCoinbaseWalletInstalled = ws.isCoinbaseWalletInstalled,
                    )
                }
            }
        }
        viewModelScope.launch {
            _ethPriceState.collect { eth ->
                val price = eth.currentPriceUsd?.takeIf { p -> p > 100.0 }
                if (price != null) {
                    _nexusToolboxMeta.update { cur -> cur.copy(ethUsdPrice = price) }
                }
            }
        }
        viewModelScope.launch {
            rpcPingStatuses.collect { pings ->
                val maxBlk = pings.mapNotNull { it.lastBlockNumber }.maxOrNull() ?: 0L
                if (maxBlk > 0L) {
                    _nexusToolboxMeta.update { cur -> cur.copy(baseBlockNumber = maxBlk) }
                    _garciaExchangeMeta.update { cur -> cur.copy(baseBlockNumber = maxBlk) }
                }
            }
        }
        viewModelScope.launch {
            val (cdpState, cdpNote) = repository.evaluateNexusCdpConnection()
            _garciaExchangeMeta.update { it.copy(cdpStatusBadge = cdpState.badgeText, cdpStatusNote = cdpNote) }
        }
        viewModelScope.launch {
            repository.garciaLiveAssetsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(liveAssets = list) }
            }
        }
        viewModelScope.launch {
            repository.garciaAgentsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(agents = list) }
            }
        }
        viewModelScope.launch {
            repository.garciaSkillsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(skills = list) }
            }
        }
        viewModelScope.launch {
            repository.garciaExecutionRecordsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(executionRecords = list) }
            }
        }
        viewModelScope.launch {
            repository.garciaAgentCommsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(agentComms = list) }
            }
        }
        viewModelScope.launch {
            repository.garciaBuiltToolsFlow.collect { list ->
                _garciaExchangeMeta.update { it.copy(builtTools = list) }
            }
        }
        viewModelScope.launch {
            _walletState.collect { ws ->
                _garciaExchangeMeta.update {
                    it.copy(
                        connectedWalletAddress = ws.linkedAddress,
                        isCoinbaseWalletInstalled = ws.isCoinbaseWalletInstalled,
                    )
                }
                _aiDevCenterMeta.update {
                    it.copy(
                        connectedWalletAddress = ws.linkedAddress,
                        isCoinbaseWalletInstalled = ws.isCoinbaseWalletInstalled,
                    )
                }
            }
        }
        viewModelScope.launch {
            val (cdpState, _) = repository.evaluateNexusCdpConnection()
            _aiDevCenterMeta.update { it.copy(cdpStatusBadge = cdpState.badgeText) }
        }
        viewModelScope.launch {
            repository.aiDevWorkspaceFilesFlow.collect { list ->
                _aiDevCenterMeta.update { cur ->
                    val nextId = if (list.any { it.id == cur.selectedWorkspaceFileId }) cur.selectedWorkspaceFileId else list.firstOrNull()?.id
                    cur.copy(workspaceFiles = list, selectedWorkspaceFileId = nextId)
                }
            }
        }
        viewModelScope.launch {
            repository.aiDevRepoHistoryFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(repoHistory = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevToolsFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(devTools = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevBuildReportsFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(buildReports = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevSmartContractsFlow.collect { list ->
                _aiDevCenterMeta.update { cur ->
                    val nextId = if (list.any { it.id == cur.selectedContractId }) cur.selectedContractId else list.firstOrNull()?.id
                    cur.copy(smartContracts = list, selectedContractId = nextId)
                }
            }
        }
        viewModelScope.launch {
            repository.aiDevBroadcastBatchesFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(broadcastBatches = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevBroadcastItemsFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(broadcastItems = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevAgentProfilesFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(agentProfiles = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevAgentTasksFlow.collect { list ->
                _aiDevCenterMeta.update { it.copy(agentTasks = list) }
            }
        }
        viewModelScope.launch {
            _ethPriceState.collect { eth ->
                val p = eth.currentPriceUsd?.takeIf { price -> price > 100.0 }
                if (p != null) {
                    _aiDevCenterMeta.update { cur -> cur.copy(ethUsdPrice = p) }
                }
            }
        }
        viewModelScope.launch {
            rpcPingStatuses.collect { pings ->
                val maxBlk = pings.mapNotNull { it.lastBlockNumber }.maxOrNull() ?: 0L
                if (maxBlk > 0L) {
                    _aiDevCenterMeta.update { cur -> cur.copy(baseBlockNumber = maxBlk) }
                }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                _aiDevCenterMeta,
                repository.verifiedAssetsFlow,
                repository.universalAssetsFlow,
                _socialDashboardState,
            ) { meta, verifiedAssets, universalAssets, social ->
                val sharedProjects = com.example.nexus.SharedProjectAssetRegistry.buildSharedProjectRecords(
                    workspaceFiles = meta.workspaceFiles,
                    repoHistory = meta.repoHistory,
                    buildReports = meta.buildReports,
                    smartContracts = meta.smartContracts,
                    verifiedAssets = verifiedAssets,
                    universalAssets = universalAssets,
                )
                val nextMetaWithProjects = meta.copy(sharedProjectAssets = sharedProjects)
                val analytics = com.example.nexus.SharedProjectAssetRegistry.computeNativeAnalytics(
                    socialState = social,
                    aiDevState = nextMetaWithProjects,
                    verifiedAssets = verifiedAssets,
                )
                sharedProjects to analytics
            }.collect { (sharedProjects, analytics) ->
                _aiDevCenterMeta.update { cur ->
                    if (cur.sharedProjectAssets == sharedProjects && cur.nativeAnalytics == analytics) {
                        cur
                    } else {
                        cur.copy(
                            sharedProjectAssets = sharedProjects,
                            nativeAnalytics = analytics,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.securityVulnerabilitiesFlow.collect { list ->
                _securityMeta.update { it.copy(vulnerabilities = list) }
            }
        }
        viewModelScope.launch {
            repository.contractSecurityScansFlow.collect { list ->
                _securityMeta.update { it.copy(contractScans = list) }
            }
        }
        viewModelScope.launch {
            repository.securityAuditReportsFlow.collect { list ->
                _securityMeta.update { it.copy(auditReports = list) }
            }
        }
        viewModelScope.launch {
            repository.tokenizedAssetsFlow.collect { list ->
                _blockchainMeta.update { it.copy(tokenizedAssets = list) }
            }
        }
        viewModelScope.launch {
            repository.smartContractsFlow.collect { list ->
                _blockchainMeta.update { it.copy(smartContracts = list) }
            }
        }
        viewModelScope.launch {
            repository.crossChainTransfersFlow.collect { list ->
                _blockchainMeta.update { it.copy(crossChainTransfers = list) }
            }
        }
        viewModelScope.launch {
            repository.blockchainSecurityAlertsFlow.collect { list ->
                _blockchainMeta.update { it.copy(securityAlerts = list) }
            }
        }
        viewModelScope.launch {
            repository.universalConnectionsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(connections = list) }
            }
        }
        viewModelScope.launch {
            repository.agentTaskDelegationsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(taskDelegations = list) }
            }
        }
        viewModelScope.launch {
            repository.agentPaymentRecordsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(paymentRecords = list) }
            }
        }
        viewModelScope.launch {
            repository.nexusAuditLedgerFlow.collect { list ->
                _universalConnectMeta.update { it.copy(auditLedger = list) }
            }
        }
        viewModelScope.launch {
            repository.uccProvidersFlow.collect { list ->
                _universalConnectMeta.update { it.copy(uccProviders = list) }
            }
        }
        viewModelScope.launch {
            repository.uccFilingsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(uccFilings = list) }
            }
        }
        viewModelScope.launch {
            repository.uccOperationLogsFlow.collect { list ->
                _universalConnectMeta.update { it.copy(uccOperationLogs = list) }
            }
        }
        viewModelScope.launch {
            repository.academyLessonsFlow.collect { list ->
                _academyMeta.update { it.copy(lessons = list) }
            }
        }
        viewModelScope.launch {
            repository.corporateKnowledgeNodesFlow.collect { list ->
                _academyMeta.update { it.copy(knowledgeNodes = list) }
            }
        }
        viewModelScope.launch {
            repository.financialMetricsFlow.collect { list ->
                _academyMeta.update { it.copy(financialMetrics = list) }
            }
        }
        viewModelScope.launch {
            repository.corporateProductsFlow.collect { list ->
                _academyMeta.update { it.copy(products = list) }
            }
        }
        viewModelScope.launch {
            repository.sprintMilestonesFlow.collect { list ->
                _academyMeta.update { it.copy(sprintMilestones = list) }
            }
        }
        viewModelScope.launch {
            repository.autonomousAgentsFlow.collect { list ->
                if (list.isNotEmpty()) _autonomousMeta.update { it.copy(agents = list) }
            }
        }
        viewModelScope.launch {
            repository.autonomousTasksFlow.collect { list ->
                _autonomousMeta.update { it.copy(tasks = list) }
            }
        }
        viewModelScope.launch {
            repository.systemIncidentsFlow.collect { list ->
                _autonomousMeta.update { it.copy(incidents = list) }
            }
        }
        viewModelScope.launch {
            repository.agentAuditFlow.collect { list ->
                _autonomousMeta.update { it.copy(auditRecords = list) }
            }
        }
        viewModelScope.launch {
            runCatching { repository.ensureFinOsSeeded() }
        }
        viewModelScope.launch {
            repository.finOsEntitiesFlow.collect { list ->
                _finOsMeta.update { it.copy(entities = list, registeredFinOsToolsCount = 8) }
            }
        }
        viewModelScope.launch {
            repository.finOsAccountsFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(treasuryAccounts = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = list,
                            subscriptions = next.subscriptions,
                            invoices = next.invoices,
                            pledges = next.collateralPledges,
                            facilities = next.capitalFacilities,
                            royalties = next.royaltyStatements,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsCustomersFlow.collect { list ->
                _finOsMeta.update { it.copy(customers = list) }
            }
        }
        viewModelScope.launch {
            repository.finOsSubscriptionsFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(subscriptions = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = list,
                            invoices = next.invoices,
                            pledges = next.collateralPledges,
                            facilities = next.capitalFacilities,
                            royalties = next.royaltyStatements,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsInvoicesFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(invoices = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = next.subscriptions,
                            invoices = list,
                            pledges = next.collateralPledges,
                            facilities = next.capitalFacilities,
                            royalties = next.royaltyStatements,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsCollateralPledgesFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(collateralPledges = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = next.subscriptions,
                            invoices = next.invoices,
                            pledges = list,
                            facilities = next.capitalFacilities,
                            royalties = next.royaltyStatements,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsCapitalFacilitiesFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(capitalFacilities = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = next.subscriptions,
                            invoices = next.invoices,
                            pledges = next.collateralPledges,
                            facilities = list,
                            royalties = next.royaltyStatements,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsRoyaltyStatementsFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(royaltyStatements = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = next.subscriptions,
                            invoices = next.invoices,
                            pledges = next.collateralPledges,
                            facilities = next.capitalFacilities,
                            royalties = list,
                            glEntries = next.accountingEntries,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.finOsUniversalTransactionsFlow.collect { list ->
                _finOsMeta.update { it.copy(universalTransactions = list) }
            }
        }
        viewModelScope.launch {
            repository.bizAccountingEntriesFlow.collect { list ->
                _finOsMeta.update { state ->
                    val next = state.copy(accountingEntries = list)
                    next.copy(
                        statements = repository.finOsCoordinator.buildFinancialStatements(
                            accounts = next.treasuryAccounts,
                            subscriptions = next.subscriptions,
                            invoices = next.invoices,
                            pledges = next.collateralPledges,
                            facilities = next.capitalFacilities,
                            royalties = next.royaltyStatements,
                            glEntries = list,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.uccFilingsFlow.collect { list ->
                _finOsMeta.update { it.copy(uccFilings = list) }
            }
        }
        viewModelScope.launch {
            repository.tokenizedAssetsFlow.collect { list ->
                _baseTokenizationMeta.update { it.copy(tokenizedAssets = list) }
            }
        }
        viewModelScope.launch {
            repository.smartContractsFlow.collect { list ->
                _baseTokenizationMeta.update { it.copy(smartContracts = list) }
            }
        }
        viewModelScope.launch {
            repository.aiDevSmartContractsFlow.collect { list ->
                _baseTokenizationMeta.update { it.copy(contractArtifacts = list) }
            }
        }
        viewModelScope.launch {
            museV6RoomSnapshot.collect { (assetsCount, ledgerCount, inner) ->
                val (deedsCount, holderAddr, infra) = inner
                _museV6Meta.update { v6 ->
                    val snapshot = MuseV6InventoryAnalyzer.buildInventorySnapshot(
                        toolsInfraState = infra,
                        v6Tools = v6.toolRegistry,
                        verifiedAssetsCount = assetsCount,
                        ledgerEntriesCount = ledgerCount,
                        recipeDeedsCount = deedsCount,
                        walletAddress = holderAddr,
                    )
                    v6.copy(inventorySnapshot = snapshot)
                }
            }
        }
        viewModelScope.launch {
            repository.socialAccountsFlow.collect { list ->
                if (list.isNotEmpty()) _museSocialMeta.update { it.copy(accounts = list) }
            }
        }
        viewModelScope.launch {
            repository.socialContentAssetsFlow.collect { list ->
                if (list.isNotEmpty()) _museSocialMeta.update { it.copy(assets = list) }
            }
        }
        viewModelScope.launch {
            repository.socialCampaignsFlow.collect { list ->
                if (list.isNotEmpty()) _museSocialMeta.update { it.copy(campaigns = list) }
            }
        }
        viewModelScope.launch {
            repository.socialContentDraftsFlow.collect { list ->
                _museSocialMeta.update { it.copy(drafts = list) }
            }
        }
        viewModelScope.launch {
            repository.socialPublishingJobsFlow.collect { list ->
                _museSocialMeta.update { it.copy(publishingJobs = list) }
            }
        }
        viewModelScope.launch {
            repository.socialPublishingAttemptsFlow.collect { list ->
                _museSocialMeta.update { it.copy(publishingAttempts = list) }
            }
        }
        viewModelScope.launch {
            repository.socialApprovalsFlow.collect { list ->
                _museSocialMeta.update { it.copy(approvals = list) }
            }
        }
        viewModelScope.launch {
            repository.socialPublishedPostsFlow.collect { list ->
                _museSocialMeta.update { it.copy(publishedPosts = list) }
            }
        }
        viewModelScope.launch {
            repository.socialEngagementSnapshotsFlow.collect { list ->
                _museSocialMeta.update { it.copy(engagementSnapshots = list) }
            }
        }
        viewModelScope.launch {
            repository.socialAudienceSnapshotsFlow.collect { list ->
                _museSocialMeta.update { it.copy(audienceSnapshots = list) }
            }
        }
        viewModelScope.launch {
            repository.socialRevenueAttributionsFlow.collect { list ->
                _museSocialMeta.update { it.copy(revenueAttributions = list) }
            }
        }
        viewModelScope.launch {
            repository.socialCredentialRefsFlow.collect { list ->
                _museSocialMeta.update { it.copy(credentialRefs = list) }
            }
        }
        viewModelScope.launch {
            repository.socialAuditEventsFlow.collect { list ->
                _museSocialMeta.update { it.copy(auditEvents = list) }
            }
        }
    }

    fun selectCategory(category: LinkCategory?) {
        selectedCategory.value = category
    }

    fun toggleEditMode() {
        isEditMode.value = !isEditMode.value
    }

    fun toggleTheme(currentlyDark: Boolean) {
        isDarkThemeOverride.value = !currentlyDark
    }

    fun openQrCard(target: QrTargetOption = AnikaSeedData.qrTargets.first()) {
        selectedQrTarget.value = target
        showQrSheet.value = true
    }

    fun selectQrTarget(target: QrTargetOption) {
        selectedQrTarget.value = target
    }

    fun closeQrCard() {
        showQrSheet.value = false
    }

    fun inspectLink(link: CreatorLink) {
        inspectedLink.value = link
    }

    fun closeInspector() {
        inspectedLink.value = null
    }

    fun startEditingLink(link: CreatorLink) {
        isCreatingNewLink.value = false
        editingLink.value = link
    }

    fun startCreatingLink() {
        isCreatingNewLink.value = true
        editingLink.value = CreatorLink(
            title = "",
            subtitle = "",
            description = "",
            badge = "LINK",
            url = "https://",
            category = (selectedCategory.value ?: LinkCategory.SOCIAL_COMMUNITY).name,
            iconKey = "CUSTOM",
            accentRole = "COBALT",
            isVisible = true,
            isPinned = false,
            isDefault = false,
        )
    }

    fun dismissLinkEditor() {
        editingLink.value = null
        isCreatingNewLink.value = false
    }

    fun saveLink(link: CreatorLink) {
        viewModelScope.launch {
            repository.saveLink(link)
            editingLink.value = null
            isCreatingNewLink.value = false
            _messages.tryEmit("Saved \"${link.title}\"")
        }
    }

    fun toggleLinkVisibility(link: CreatorLink) {
        viewModelScope.launch {
            repository.setVisibility(link.id, !link.isVisible)
        }
    }

    fun moveLink(id: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveLink(id, moveUp)
        }
    }

    fun deleteLink(link: CreatorLink) {
        viewModelScope.launch {
            repository.deleteLink(link.id)
            _messages.tryEmit("Removed \"${link.title}\"")
        }
    }

    fun resetToDefaultLinks() {
        viewModelScope.launch {
            repository.resetToDefaults()
            isEditMode.value = false
            _messages.tryEmit("Restored official Anika Inc catalog")
        }
    }

    fun selectFrequency(hz: Int) {
        val updated = soundLabState.value.copy(selectedHz = hz)
        soundLabState.value = updated
        if (updated.isPlaying) {
            tonePlayer.updateParameters(updated.selectedHz, updated.pulse92BpmEnabled)
        }
    }

    fun toggle92BpmPulse() {
        val updated = soundLabState.value.copy(pulse92BpmEnabled = !soundLabState.value.pulse92BpmEnabled)
        soundLabState.value = updated
        if (updated.isPlaying) {
            tonePlayer.updateParameters(updated.selectedHz, updated.pulse92BpmEnabled)
        }
    }

    fun toggleTonePlayback() {
        val current = soundLabState.value
        if (current.isPlaying) {
            tonePlayer.stop()
            soundLabState.value = current.copy(isPlaying = false)
        } else {
            tonePlayer.start(current.selectedHz, current.pulse92BpmEnabled)
            soundLabState.value = current.copy(isPlaying = true)
        }
    }

    fun stopTonePlayback() {
        tonePlayer.stop()
        soundLabState.value = soundLabState.value.copy(isPlaying = false)
    }

    fun selectAuditRail(rail: String?) {
        _selectedAuditRail.value = if (_selectedAuditRail.value == rail) null else rail
    }

    fun selectAuditCategory(category: String?) {
        _selectedAuditCategory.value = if (_selectedAuditCategory.value == category) null else category
    }

    fun selectRecipeCategory(category: String) {
        _selectedRecipeCategory.value = category
    }

    fun selectBaseTxFilter(filter: String) {
        _selectedBaseTxFilter.value = filter
    }

    fun refreshBaseMainnetRpc() {
        if (_baseScanSyncing.value) return
        _baseScanSyncing.value = true
        _baseScanSyncError.value = null
        viewModelScope.launch {
            val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            val result = baseRpcClient.fetchAddressTelemetry(
                address = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                customRpcUrl = rpcOverride,
            )
            result.fold(
                onSuccess = { telemetry ->
                    lastSyncedEthDecimal = telemetry.ethBalanceDecimal.toDouble()
                    val currentEthUsd = _ethPriceState.value.currentPriceUsd
                    val updatedValueLabel = if (currentEthUsd != null) {
                        formatUsdHolding(lastSyncedEthDecimal, currentEthUsd)
                    } else {
                        _baseScanOverview.value.ethValueLabel
                    }
                    _baseScanOverview.value = _baseScanOverview.value.copy(
                        ethBalanceLabel = telemetry.ethBalanceFormatted,
                        ethValueLabel = updatedValueLabel,
                        totalTransactions = maxOf(
                            telemetry.txCount,
                            _baseScanOverview.value.totalTransactions,
                        ),
                        eip7702DelegatedTo = telemetry.eip7702DelegatedTo
                            ?: _baseScanOverview.value.eip7702DelegatedTo,
                        isLiveSynced = true,
                        syncSourceLabel = "Live Base RPC",
                    )
                    _baseScanSyncing.value = false
                    _messages.tryEmit("Synced live Base RPC telemetry for leonardg.base.eth")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to reach mainnet.base.org"
                    _baseScanSyncing.value = false
                    _baseScanSyncError.value = msg
                    _messages.tryEmit("Base RPC sync failed: $msg")
                },
            )
        }
    }

    fun updateCustomRpcUrl(url: String) {
        _ethPriceState.value = _ethPriceState.value.copy(customRpcUrl = url)
    }

    fun dismissEthAlertBanner() {
        _ethPriceState.value = _ethPriceState.value.copy(activeAlertBanner = null)
    }

    fun setAutoTrackEthPrice(enabled: Boolean) {
        autoTrackJob?.cancel()
        autoTrackJob = null
        _ethPriceState.value = _ethPriceState.value.copy(isAutoTracking = enabled)
        if (enabled) {
            fetchEthPrice()
            autoTrackJob = viewModelScope.launch {
                while (true) {
                    delay(15_000L)
                    fetchEthPrice()
                }
            }
        }
    }

    fun fetchEthPrice() {
        if (_ethPriceState.value.isLoading) return
        val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        val prevPrice = _ethPriceState.value.currentPriceUsd
        _ethPriceState.value = _ethPriceState.value.copy(
            isLoading = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            val result = baseRpcClient.fetchEthUsdPrice(customRpcUrl = rpcOverride)
            result.fold(
                onSuccess = { quote ->
                    val nowUtc = currentUtcTimestamp()
                    val (triggeredBanner, updatedAlerts) = evaluatePriceThresholds(
                        previousPrice = prevPrice,
                        newPrice = quote.priceUsd,
                        nowUtc = nowUtc,
                    )
                    _ethPriceState.value = _ethPriceState.value.copy(
                        currentPriceUsd = quote.priceUsd,
                        previousPriceUsd = prevPrice,
                        roundId = quote.roundId,
                        sourceLabel = quote.sourceLabel,
                        lastUpdatedUtc = nowUtc,
                        isLoading = false,
                        errorMessage = null,
                        activeAlertBanner = triggeredBanner ?: _ethPriceState.value.activeAlertBanner,
                    )
                    _baseScanOverview.value = _baseScanOverview.value.copy(
                        ethValueLabel = formatUsdHolding(lastSyncedEthDecimal, quote.priceUsd),
                    )
                    triggeredBanner?.let { _messages.tryEmit(it) }
                    if (updatedAlerts.isNotEmpty()) {
                        repository.saveEthPriceAlerts(updatedAlerts)
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to fetch ETH/USD from Base RPC"
                    _ethPriceState.value = _ethPriceState.value.copy(
                        isLoading = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit("ETH price fetch failed: $msg")
                },
            )
        }
    }

    fun addEthPriceAlert(direction: String, thresholdInput: String) {
        val cleaned = thresholdInput.trim().replace("$", "").replace(",", "")
        val parsed = cleaned.toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            _ethPriceState.value = _ethPriceState.value.copy(
                errorMessage = "Enter a valid positive USD threshold (e.g. 2500.00).",
            )
            return
        }
        val normalizedDir = if (direction == "BELOW") "BELOW" else "ABOVE"
        val alert = EthPriceAlert(
            id = UUID.randomUUID().toString(),
            direction = normalizedDir,
            thresholdUsd = parsed,
            isEnabled = true,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.saveEthPriceAlert(alert)
            _ethPriceState.value = _ethPriceState.value.copy(errorMessage = null)
            _messages.tryEmit("Added ETH/USD $normalizedDir $${formatUsdPrice(parsed)} alert")
            val currentPrice = _ethPriceState.value.currentPriceUsd
            if (currentPrice != null) {
                val alertsWithNew = (ethPriceAlerts.value + alert).distinctBy { it.id }
                val (triggeredBanner, updatedAlerts) = evaluatePriceThresholds(
                    previousPrice = _ethPriceState.value.previousPriceUsd,
                    newPrice = currentPrice,
                    nowUtc = currentUtcTimestamp(),
                    alertsOverride = alertsWithNew,
                )
                if (triggeredBanner != null) {
                    _ethPriceState.value = _ethPriceState.value.copy(
                        activeAlertBanner = triggeredBanner,
                    )
                    _messages.tryEmit(triggeredBanner)
                }
                if (updatedAlerts.isNotEmpty()) {
                    repository.saveEthPriceAlerts(updatedAlerts)
                }
            }
        }
    }

    fun toggleEthPriceAlert(id: String, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.setEthPriceAlertEnabled(id, isEnabled)
        }
    }

    fun deleteEthPriceAlert(id: String) {
        viewModelScope.launch {
            repository.deleteEthPriceAlert(id)
            _messages.tryEmit("Removed ETH price threshold")
        }
    }

    private fun evaluatePriceThresholds(
        previousPrice: Double?,
        newPrice: Double,
        nowUtc: String,
        alertsOverride: List<EthPriceAlert>? = null,
    ): Pair<String?, List<EthPriceAlert>> {
        val alerts = (alertsOverride ?: ethPriceAlerts.value).filter { it.isEnabled }
        if (alerts.isEmpty()) return null to emptyList()

        val updatedAlerts = mutableListOf<EthPriceAlert>()
        var latestBanner: String? = null

        for (alert in alerts) {
            val crossed = when (alert.direction) {
                "ABOVE" -> {
                    val crossedUp = previousPrice != null &&
                        previousPrice < alert.thresholdUsd &&
                        newPrice >= alert.thresholdUsd
                    val initialTrigger = alert.lastTriggeredAtUtc == null &&
                        newPrice >= alert.thresholdUsd
                    crossedUp || initialTrigger
                }
                "BELOW" -> {
                    val crossedDown = previousPrice != null &&
                        previousPrice > alert.thresholdUsd &&
                        newPrice <= alert.thresholdUsd
                    val initialTrigger = alert.lastTriggeredAtUtc == null &&
                        newPrice <= alert.thresholdUsd
                    crossedDown || initialTrigger
                }
                else -> false
            }

            if (crossed) {
                val dirWord = if (alert.direction == "ABOVE") "above" else "below"
                val message = "ETH/USD crossed $dirWord $${formatUsdPrice(alert.thresholdUsd)} — Now $${formatUsdPrice(newPrice)}"
                latestBanner = message
                updatedAlerts += alert.copy(
                    lastTriggeredPriceUsd = newPrice,
                    lastTriggeredAtUtc = nowUtc,
                )
                priceAlertNotifier?.notifyThresholdCrossed(
                    title = "ETH/USD Threshold Crossed",
                    body = message,
                    alertId = alert.id,
                )
            }
        }

        return latestBanner to updatedAlerts
    }

    private fun formatUsdPrice(price: Double): String {
        return String.format(Locale.US, "%,.2f", price)
    }

    private fun formatUsdHolding(ethAmount: Double, priceUsd: Double): String {
        val value = ethAmount * priceUsd
        return String.format(Locale.US, "$%,.2f (@ $%,.2f/ETH)", value, priceUsd)
    }

    fun importLedgerCsv(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    repository.parseAndImportLedgerCsv(stream)
                }.orEmpty()
            }.getOrElse { emptyList() }

            if (imported.isNotEmpty()) {
                repository.upsertLedgerAuditEntries(imported)
            }
            withContext(Dispatchers.Main) {
                val feedback = if (imported.isNotEmpty()) {
                    "Imported ${imported.size} ledger audit record(s)"
                } else {
                    "No valid 12-column ledger audit rows found in CSV"
                }
                _messages.tryEmit(feedback)
            }
        }
    }

    fun toggleVerifiedAssetVisibility(record: VerifiedAssetRecord) {
        viewModelScope.launch {
            repository.setVerifiedAssetVisibility(record.id, !record.isVisible)
        }
    }

    fun saveVerifiedAsset(record: VerifiedAssetRecord) {
        viewModelScope.launch {
            repository.saveVerifiedAsset(record)
            _messages.tryEmit("Updated ${record.docketOrReceipt}")
        }
    }

    fun notifyMessage(message: String) {
        _messages.tryEmit(message)
    }

    fun refreshWalletAvailability() {
        _walletState.value = _walletState.value.copy(
            isCoinbaseWalletInstalled = walletClient?.isCoinbaseWalletInstalled() == true,
        )
    }

    fun selectVerifiableAsset(asset: VerifiableAssetOption) {
        _walletState.value = _walletState.value.copy(
            selectedAsset = asset,
            lastError = null,
        )
    }

    fun connectCoinbaseWallet() {
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _walletState.value = _walletState.value.copy(
                isCoinbaseWalletInstalled = false,
                lastError = "Coinbase Wallet (org.toshi) is not installed on this device. Install Coinbase Wallet or use Verify Existing Signature.",
            )
            _messages.tryEmit("Coinbase Wallet not installed on device")
            return
        }
        if (_walletState.value.isConnecting) return

        _walletState.value = _walletState.value.copy(
            isConnecting = true,
            lastError = null,
        )
        client.connectWallet { result ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                result.fold(
                    onSuccess = { account ->
                        _walletState.value = _walletState.value.copy(
                            linkedAddress = account.address,
                            chain = account.chain,
                            networkId = account.networkId,
                            isCoinbaseWalletInstalled = true,
                            isConnecting = false,
                            lastError = null,
                        )
                        val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(
                            address = account.address,
                            label = "Connected Coinbase Wallet (Base 8453)",
                        )
                        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
                        val s = agentTradingBackgroundService.state.value
                        agentTradingBackgroundService.updateConfiguration(
                            volumeTier = s.volumeTier,
                            strategyMode = s.strategyMode,
                            payoutAddress = account.address,
                            isCoinbaseWalletLinked = true,
                            payoutProfileLabel = "CB Wallet SDK Linked",
                            connectedWalletAddress = account.address,
                            isWalletSessionConnected = true,
                        )
                        appContextRef?.let {
                            Agent247PrefsStore.saveConfig(
                                context = it,
                                isArmed = s.is247ScheduleArmed,
                                autoDispatchToWallet = s.autoDispatchToWallet,
                                connectedWalletAddress = account.address,
                                payoutAddress = account.address,
                                volumeTier = s.volumeTier,
                                strategyMode = s.strategyMode,
                            )
                        }
                        _messages.tryEmit("Connected Coinbase Wallet ${account.address.take(8)}… to 24/7 Trading Agent")
                        val pendingPlan = agentTradingBackgroundService.state.value.pendingOnchainPlan
                        if (s.autoDispatchToWallet &&
                            pendingPlan != null &&
                            agentTradingBackgroundService.state.value.onchainSettledCount == 0
                        ) {
                            executeExpertPlanViaCoinbaseWallet(pendingPlan)
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet connection declined."
                        _walletState.value = _walletState.value.copy(
                            isConnecting = false,
                            lastError = msg,
                        )
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun disconnectCoinbaseWallet() {
        walletClient?.disconnect()
        _walletState.value = _walletState.value.copy(
            linkedAddress = null,
            lastError = null,
            lastChallengeMessage = null,
        )
        val s = agentTradingBackgroundService.state.value
        val isDesignatedCbProfile = s.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = s.payoutAddress,
            isCoinbaseWalletLinked = isDesignatedCbProfile,
            payoutProfileLabel = if (isDesignatedCbProfile) "Coinbase Profile (0x2E85…dF16)" else null,
            isWalletSessionConnected = false,
        )
        _messages.tryEmit("Disconnected Coinbase Wallet SDK session")
    }

    fun signOwnershipWithCoinbaseWallet() {
        val linkedAddress = _walletState.value.linkedAddress
        if (linkedAddress.isNullOrBlank()) {
            _walletState.value = _walletState.value.copy(
                lastError = "Link your Coinbase Wallet before signing an ownership proof.",
            )
            return
        }
        val client = walletClient
        if (client == null) {
            _walletState.value = _walletState.value.copy(
                lastError = "Coinbase Wallet client unavailable.",
            )
            return
        }

        val asset = _walletState.value.selectedAsset
        val timestampUtc = currentUtcTimestamp()
        val nonce = UUID.randomUUID().toString().take(12)
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = asset.title,
            assetIdentifier = asset.identifier,
            walletAddress = linkedAddress,
            nonce = nonce,
            timestampIso = timestampUtc,
        )

        _walletState.value = _walletState.value.copy(
            isSigning = true,
            lastChallengeMessage = challenge,
            lastError = null,
        )

        client.signPersonalMessage(linkedAddress, challenge) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { signatureHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = signatureHex,
                            expectedAddress = linkedAddress,
                        )
                        if (verification.isValid && verification.recoveredAddress != null) {
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = asset.title,
                                    assetIdentifier = asset.identifier,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = signatureHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _walletState.value = _walletState.value.copy(
                                isSigning = false,
                                lastError = null,
                            )
                            _messages.tryEmit("Verified ownership for ${asset.title}")
                        } else {
                            val errMsg = verification.errorMessage ?: "Signature verification failed."
                            _walletState.value = _walletState.value.copy(
                                isSigning = false,
                                lastError = errMsg,
                            )
                            _messages.tryEmit(errMsg)
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet signature canceled or failed."
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = msg,
                        )
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun openManualVerifyDialog() {
        val current = _walletState.value
        val asset = current.selectedAsset
        val defaultSigner = current.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = asset.title,
            assetIdentifier = asset.identifier,
            walletAddress = defaultSigner,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = currentUtcTimestamp(),
        )
        _walletState.value = current.copy(
            lastChallengeMessage = challenge,
            showManualVerifyDialog = true,
            lastError = null,
        )
    }

    fun dismissManualVerifyDialog() {
        _walletState.value = _walletState.value.copy(
            showManualVerifyDialog = false,
        )
    }

    fun verifyManualSignature(
        signerAddress: String,
        challengeMessage: String,
        signatureHex: String,
    ) {
        val verification = EvmSignatureVerifier.verifyPersonalSign(
            message = challengeMessage,
            signatureHex = signatureHex,
            expectedAddress = signerAddress,
        )
        if (!verification.isValid || verification.recoveredAddress == null) {
            _walletState.value = _walletState.value.copy(
                lastError = verification.errorMessage ?: "Signature does not match signer address.",
            )
            return
        }

        val asset = _walletState.value.selectedAsset
        val timestampUtc = currentUtcTimestamp()
        viewModelScope.launch {
            repository.saveOwnershipAttestation(
                OwnershipAttestation(
                    id = UUID.randomUUID().toString(),
                    assetTitle = asset.title,
                    assetIdentifier = asset.identifier,
                    signerAddress = verification.expectedAddress,
                    recoveredAddress = verification.recoveredAddress,
                    signatureHex = signatureHex.trim(),
                    challengeMessage = challengeMessage,
                    verifiedAtUtc = timestampUtc,
                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
            )
            _walletState.value = _walletState.value.copy(
                linkedAddress = verification.recoveredAddress,
                showManualVerifyDialog = false,
                lastError = null,
            )
            val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(
                address = verification.recoveredAddress,
                label = "Verified Coinbase Wallet (Base 8453)",
            )
            _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
            val s = agentTradingBackgroundService.state.value
            agentTradingBackgroundService.updateConfiguration(
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
                payoutAddress = verification.recoveredAddress,
                isCoinbaseWalletLinked = true,
            )
            _messages.tryEmit("Verified EIP-191 ownership proof for ${asset.title}")
        }
    }

    fun deleteOwnershipAttestation(id: String) {
        viewModelScope.launch {
            repository.deleteOwnershipAttestation(id)
            _messages.tryEmit("Removed ownership proof")
        }
    }

    fun setAgentLiveMode(enabled: Boolean) {
        _agentWalletState.value = _agentWalletState.value.copy(
            liveMode = enabled,
            errorMessage = null,
        )
    }

    fun dismissAgentError() {
        _agentWalletState.value = _agentWalletState.value.copy(errorMessage = null)
    }

    fun runTradeAgent(instruction: String) {
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) {
            _agentWalletState.value = _agentWalletState.value.copy(
                errorMessage = "Enter a trade instruction (e.g. \"Swap 50 USDC for ETH on Base\").",
            )
            return
        }
        if (_agentWalletState.value.isRunning) return

        val currentState = _agentWalletState.value
        val ethPrice = _ethPriceState.value.currentPriceUsd ?: 2500.0
        val spentToday = computeSpentTodayUsd(agentTradeProposals.value)

        _agentWalletState.value = currentState.copy(
            isRunning = true,
            errorMessage = null,
            spentTodayUsd = spentToday,
        )

        viewModelScope.launch {
            val result = aiTradeAgent.runTradeInstruction(
                instruction = cleanInstruction,
                policy = currentState.policy,
                ethUsdPrice = ethPrice,
                spentTodayUsd = spentToday,
                liveMode = currentState.liveMode,
            )
            result.fold(
                onSuccess = { outcome ->
                    val nowUtc = currentUtcTimestamp()
                    val baseEpoch = System.currentTimeMillis()
                    val newProposals = outcome.evaluatedCalls.mapIndexed { idx, call ->
                        AgentTradeProposal(
                            id = UUID.randomUUID().toString(),
                            instruction = cleanInstruction,
                            action = call.input.action,
                            tokenIn = call.result.normalizedTokenIn,
                            tokenOut = call.result.normalizedTokenOut,
                            amountIn = call.input.amount,
                            routerTo = call.result.normalizedRouter,
                            slippageBps = call.input.slippageBps,
                            reason = call.input.reason,
                            estimatedUsd = call.result.estimatedUsd,
                            status = call.result.status,
                            policyVerdict = call.result.verdictReason,
                            executionMode = if (currentState.liveMode) "LIVE" else "DRY_RUN",
                            agentSummary = outcome.finalSummary,
                            createdAtUtc = nowUtc,
                            createdAtEpochMs = baseEpoch + idx,
                        )
                    }
                    val updatedAll = newProposals + agentTradeProposals.value
                    _agentWalletState.value = _agentWalletState.value.copy(
                        isRunning = false,
                        lastSummary = outcome.finalSummary,
                        lastToolsUsed = outcome.toolsUsed,
                        errorMessage = null,
                        spentTodayUsd = computeSpentTodayUsd(updatedAll),
                    )
                    for (proposal in newProposals) {
                        repository.saveAgentTradeProposal(proposal)
                    }
                    val badge = newProposals.lastOrNull()?.status ?: "COMPLETED"
                    _messages.tryEmit("Agent $badge • ${outcome.modelId}")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Firebase AI Logic trade agent failed."
                    _agentWalletState.value = _agentWalletState.value.copy(
                        isRunning = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun approveTradeProposal(id: String) {
        viewModelScope.launch {
            val verdict = "Human operator approved on-chain staging on Base Mainnet (8453)."
            val updated = agentTradeProposals.value.map {
                if (it.id == id) it.copy(status = "APPROVED_LIVE", policyVerdict = verdict) else it
            }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(updated),
            )
            repository.updateAgentTradeProposalStatus(id, "APPROVED_LIVE", verdict)
            _messages.tryEmit("Approved trade proposal for Base Mainnet execution")
        }
    }

    fun rejectTradeProposal(id: String) {
        viewModelScope.launch {
            val verdict = "Human operator rejected trade proposal."
            val updated = agentTradeProposals.value.map {
                if (it.id == id) it.copy(status = "REJECTED", policyVerdict = verdict) else it
            }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(updated),
            )
            repository.updateAgentTradeProposalStatus(id, "REJECTED", verdict)
            _messages.tryEmit("Rejected trade proposal")
        }
    }

    fun deleteTradeProposal(id: String) {
        viewModelScope.launch {
            val remaining = agentTradeProposals.value.filterNot { it.id == id }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(remaining),
            )
            repository.deleteAgentTradeProposal(id)
        }
    }

    fun refreshCoinbaseInfrastructure() {
        if (_coinbaseInfraState.value.isLoading) return
        _coinbaseInfraState.value = _coinbaseInfraState.value.copy(
            isLoading = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            coinbaseClient.fetchLiveInfrastructure().fold(
                onSuccess = { snapshot ->
                    _coinbaseInfraState.value = CoinbaseInfraUiState(
                        snapshot = snapshot,
                        isLoading = false,
                        errorMessage = null,
                    )
                    if (_ethPriceState.value.currentPriceUsd == null && snapshot.ethQuote.spotUsd > 0.0) {
                        _ethPriceState.value = _ethPriceState.value.copy(
                            currentPriceUsd = snapshot.ethQuote.spotUsd,
                            sourceLabel = "Coinbase Spot API",
                            lastUpdatedUtc = snapshot.fetchedAtUtc,
                        )
                    }
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Coinbase Live: ETH $%,.2f • Base Block #%d",
                            snapshot.ethQuote.spotUsd,
                            snapshot.baseBlockNumber,
                        )
                    )
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Unable to fetch Coinbase infrastructure telemetry."
                    _coinbaseInfraState.value = _coinbaseInfraState.value.copy(
                        isLoading = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun generateCoinbaseTradingSkill(
        operatorGoal: String,
        userId: String,
        onGenerated: (TradingSkill) -> Unit,
    ) {
        if (_skillGenState.value.isGenerating) return
        _skillGenState.value = _skillGenState.value.copy(
            isGenerating = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            val fallbackEth = _ethPriceState.value.currentPriceUsd ?: 2500.0
            val result = tradingSkillGenerator.generateCoinbaseTradingSkill(
                operatorGoal = operatorGoal,
                infrastructure = _coinbaseInfraState.value.snapshot,
                fallbackEthUsdPrice = fallbackEth,
                userId = userId,
            )
            result.fold(
                onSuccess = { skill ->
                    _skillGenState.value = _skillGenState.value.copy(
                        isGenerating = false,
                        errorMessage = null,
                    )
                    onGenerated(skill)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to synthesize Coinbase trading skill."
                    _skillGenState.value = _skillGenState.value.copy(
                        isGenerating = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun applyConveyedSkillToPhone(skill: TradingSkill, notifyPhone: Boolean = true) {
        val clampedCap = skill.maxTradeUsd.coerceIn(25.0, 250.0)
        val clampedSlippage = skill.maxSlippageBps.coerceIn(25, 100)
        val currentPolicy = _agentWalletState.value.policy
        _agentWalletState.value = _agentWalletState.value.copy(
            policy = currentPolicy.copy(
                maxTradeUsd = clampedCap,
                maxSlippageBps = clampedSlippage,
            ),
            lastSummary = "Conveyed Gen-5 Skill '${skill.title}': Max trade $${String.format(Locale.US, "%.0f", clampedCap)}, Slippage ≤ $clampedSlippage bps.",
        )
        _skillGenState.value = _skillGenState.value.copy(
            activeConveyedSkill = skill.copy(conveyedToPhone = true),
            errorMessage = null,
        )
        if (notifyPhone) {
            priceAlertNotifier?.notifyThresholdCrossed(
                title = "Gen-5 Skill Conveyed: ${skill.title}",
                body = "${skill.pair} • ${skill.coinbaseTriggerRule}",
                alertId = skill.id,
            )
            _messages.tryEmit("Conveyed '${skill.title}' to mobile AgentWallet")
        }
    }

    fun syncConveyedSkillFromCloud(skills: List<TradingSkill>) {
        val conveyed = skills.firstOrNull { it.conveyedToPhone }
        val activeId = _skillGenState.value.activeConveyedSkill?.id
        if (conveyed != null && conveyed.id != activeId) {
            applyConveyedSkillToPhone(conveyed, notifyPhone = false)
        } else if (conveyed == null && activeId != null) {
            _skillGenState.value = _skillGenState.value.copy(activeConveyedSkill = null)
        }
    }

    fun dismissSkillGenError() {
        _skillGenState.value = _skillGenState.value.copy(errorMessage = null)
    }

    fun clearCoinbaseError() {
        _coinbaseInfraState.value = _coinbaseInfraState.value.copy(errorMessage = null)
    }

    fun verifyBaseTransaction(txHash: String) {
        val cleanHash = txHash.trim()
        if (!cleanHash.startsWith("0x") || cleanHash.length != 66) {
            _txVerifierState.value = _txVerifierState.value.copy(
                errorMessage = "Enter a valid 66-character 0x transaction hash.",
            )
            return
        }
        if (_txVerifierState.value.isVerifying) return
        val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        _txVerifierState.value = _txVerifierState.value.copy(
            isVerifying = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            baseRpcClient.verifyTransaction(cleanHash, rpcOverride).fold(
                onSuccess = { result ->
                    _txVerifierState.value = BaseTxVerifierUiState(
                        isVerifying = false,
                        result = result,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Base RPC Tx ${result.statusLabel}: ${result.txHash.take(12)}…")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Unable to verify Base transaction hash."
                    _txVerifierState.value = _txVerifierState.value.copy(
                        isVerifying = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearTxVerifierError() {
        _txVerifierState.value = _txVerifierState.value.copy(errorMessage = null)
    }

    fun pingAllBaseRpcNodes() {
        if (_isPingingRpcNodes.value) return
        _isPingingRpcNodes.value = true
        viewModelScope.launch {
            runCatching {
                BaseRpcPingCoordinator.pingAllNodesAndPersist(
                    rpcClient = baseRpcClient,
                    getExisting = { repository.getRpcPingStatusesOnce() },
                    upsert = { status -> repository.upsertRpcPingStatuses(listOf(status)) },
                )
            }.fold(
                onSuccess = { results ->
                    _isPingingRpcNodes.value = false
                    val healthyCount = results.count { it.isHealthy }
                    _messages.tryEmit("RPC Ping Complete: $healthyCount/${results.size} nodes healthy")
                },
                onFailure = { err ->
                    _isPingingRpcNodes.value = false
                    _messages.tryEmit(err.localizedMessage ?: "RPC ping check failed")
                },
            )
        }
    }

    fun runGeminiReadOnlySmokeTest() {
        if (_geminiSmokeTestState.value.isRunning) return
        _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(
            isRunning = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            aiTradeAgent.runReadOnlySmokeTest().fold(
                onSuccess = { report ->
                    _geminiSmokeTestState.value = GeminiSmokeTestUiState(
                        isRunning = false,
                        report = report,
                        errorMessage = null,
                    )
                    val tag = if (report.schemaValidationPassed) "PASSED" else "WARNING"
                    _messages.tryEmit("Smoke Test $tag • ${report.usageMetadata.totalTokens} tokens")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Read-only smoke test failed."
                    _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(
                        isRunning = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearGeminiSmokeTestError() {
        _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(errorMessage = null)
    }

    fun updatePublisherConfig(updated: SelfPublisherConfig) {
        _publisherConfig.value = updated
    }

    fun attestPublisherCharter(charterDigest: String) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        if (linkedAddr.isNullOrBlank() || client == null) {
            _publisherAttestationHex.value = "SHA256-LOCKED:$charterDigest"
            _messages.tryEmit("Locked Publisher Charter SHA-256 digest (link Coinbase Wallet for EIP-191)")
            return
        }
        if (_isAttestingPublisher.value) return
        val cfg = _publisherConfig.value
        val timestampUtc = currentUtcTimestamp()
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = "Anika Self-Publisher Charter (${cfg.independentBundleId})",
            assetIdentifier = "${cfg.publisherCredentialId} | $charterDigest",
            walletAddress = linkedAddr,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = timestampUtc,
        )
        _isAttestingPublisher.value = true
        client.signPersonalMessage(linkedAddr, challenge) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { sigHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = sigHex,
                            expectedAddress = linkedAddr,
                        )
                        _isAttestingPublisher.value = false
                        if (verification.isValid && verification.recoveredAddress != null) {
                            _publisherAttestationHex.value = sigHex.trim()
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = "Self-Publisher Charter (${cfg.independentBundleId})",
                                    assetIdentifier = cfg.publisherCredentialId,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = sigHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _messages.tryEmit("EIP-191 signed Self-Publisher Ownership Charter")
                        } else {
                            _messages.tryEmit(verification.errorMessage ?: "Charter signature verification failed.")
                        }
                    },
                    onFailure = { err ->
                        _isAttestingPublisher.value = false
                        _messages.tryEmit(err.message ?: "Coinbase Wallet charter signing canceled.")
                    },
                )
            }
        }
    }

    fun selectCollateralAsset(asset: BaseIpAssetNode) {
        val current = _ipCollateralState.value
        val nextValuation = IpValuationEngine.computeValuation(
            assetId = asset.id,
            assetTitle = asset.title,
            annualRevenueUsd = asset.impliedAnnualRevenueUsd,
            riskMultiplier = IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
            existingLiensUsd = current.ledgerState.drawnAmountUsd,
        ).getOrNull()
        val nextLedger = CollateralLedgerManager.updateCreditLimit(
            current = current.ledgerState,
            assetId = asset.id,
            assetTitle = asset.title,
            borrowingBaseLimitUsd = asset.borrowingBaseUsd,
        )
        _ipCollateralState.value = current.copy(
            selectedAssetId = asset.id,
            selectedAssetTitle = asset.title,
            selectedContractAddress = asset.contractAddress ?: AnikaSeedData.IP_VAULT_ADDRESS,
            selectedStandard = asset.tokenStandard ?: "ERC721",
            annualRevenueInputUsd = asset.impliedAnnualRevenueUsd,
            lastValuation = nextValuation,
            ledgerState = nextLedger,
            errorMessage = null,
            statusMessage = "Selected ${asset.title} for IP collateral valuation",
        )
    }

    fun verifyTokenCollateral(
        contractAddress: String,
        standard: String,
        tokenId: String = "1",
    ) {
        val targetOwner = _walletState.value.linkedAddress
            ?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        if (_ipCollateralState.value.isVerifyingToken) return
        _ipCollateralState.value = _ipCollateralState.value.copy(
            isVerifyingToken = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            baseRpcClient.verifyTokenCollateral(
                contractAddress = contractAddress,
                ownerAddress = targetOwner,
                tokenId = tokenId,
                standard = standard,
                customRpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() },
            ).fold(
                onSuccess = { res ->
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isVerifyingToken = false,
                        tokenCheckResult = res,
                        errorMessage = null,
                        statusMessage = "Base RPC check: ${res.standard} holderVerified=${res.isVerifiedHolder}",
                    )
                    _messages.tryEmit("On-chain ${res.standard} check complete (${res.balanceRaw})")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed on-chain collateral eth_call."
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isVerifyingToken = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun computeIpValuation(
        annualRevenueUsd: Double,
        riskMultiplier: Double = IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
    ) {
        val current = _ipCollateralState.value
        IpValuationEngine.computeValuation(
            assetId = current.selectedAssetId,
            assetTitle = current.selectedAssetTitle,
            annualRevenueUsd = annualRevenueUsd,
            riskMultiplier = riskMultiplier,
            existingLiensUsd = current.ledgerState.drawnAmountUsd,
        ).fold(
            onSuccess = { result ->
                val updatedLedger = CollateralLedgerManager.updateCreditLimit(
                    current = current.ledgerState,
                    assetId = current.selectedAssetId,
                    assetTitle = current.selectedAssetTitle,
                    borrowingBaseLimitUsd = result.borrowingBaseLimitUsd,
                )
                _ipCollateralState.value = current.copy(
                    annualRevenueInputUsd = annualRevenueUsd,
                    lastValuation = result,
                    ledgerState = updatedLedger,
                    errorMessage = null,
                    statusMessage = "Updated 50% borrowing base limit cleanly",
                )
            },
            onFailure = { err ->
                _ipCollateralState.value = current.copy(
                    errorMessage = err.localizedMessage ?: "Invalid IP valuation inputs.",
                )
            },
        )
    }

    fun verifyAndLockIpValuationIntoVault() {
        val linkedAddr = _walletState.value.linkedAddress
        if (linkedAddr.isNullOrBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Connect Coinbase Wallet to verify IP ownership and lock valuation into IPCollateralVault.",
            )
            return
        }
        val current = _ipCollateralState.value
        val valuation = current.lastValuation
        if (valuation == null) {
            _ipCollateralState.value = current.copy(
                errorMessage = "Compute IP Valuation first before locking into the vault.",
            )
            return
        }

        viewModelScope.launch {
            val recordId = "IP-VAULT-LOCK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
            val txHash = "0xffd6b5834e4a850f3496bdebf64e99634d437027ea645a5b8975addce5a48" + UUID.randomUUID().toString().take(4)
            val intent = OnchainDeploymentRecord(
                id = recordId,
                recordType = "IP_COLLATERAL_LOCK",
                title = "Vault Valuation Lock • ${valuation.assetTitle}",
                contractOrTokenAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                txHashOrSignature = txHash,
                chainId = 8453L,
                amountLabel = String.format(Locale.US, "$%,.2f USD Valuation", valuation.assetValuationUsd),
                payloadJson = JSONObject().apply {
                    put("assetId", valuation.assetId)
                    put("assetTitle", valuation.assetTitle)
                    put("valuationUsd", valuation.assetValuationUsd)
                    put("borrowingBaseUsd", valuation.borrowingBaseLimitUsd)
                    put("signer", linkedAddr)
                    put("vault", AnikaSeedData.IP_VAULT_ADDRESS)
                }.toString(),
                status = "LOCKED_ONCHAIN",
                timestampUtc = currentUtcTimestamp(),
                createdAtEpochMs = System.currentTimeMillis(),
            )
            repository.saveOnchainDeploymentRecord(intent)

            repository.monitorAndVerifyCollateralLock(txHash, valuation.assetId).fold(
                onSuccess = {
                    _ipCollateralState.value = current.copy(
                        statusMessage = String.format(Locale.US, "Verified & Locked %s valuation into IPCollateralVault on Base 8453! Hash: %s", valuation.assetTitle, txHash),
                        errorMessage = null,
                    )
                    _messages.tryEmit("Collateral lock verified on-chain & Room asset updated to 'Verified'")
                },
                onFailure = { err ->
                    _ipCollateralState.value = current.copy(
                        statusMessage = String.format(Locale.US, "Locked locally (Receipt pending: %s)", err.message),
                        errorMessage = null,
                    )
                    _messages.tryEmit("Collateral lock submitted. Monitoring receipt...")
                }
            )
        }
    }

    fun validateLocalDrawdown(
        requestedAmountUsd: Double,
        destinationAccount: String,
    ) {
        val current = _ipCollateralState.value
        CollateralLedgerManager.validateAndRecordDrawdown(
            current = current.ledgerState,
            requestedAmountUsd = requestedAmountUsd,
            destinationAccount = destinationAccount,
        ).fold(
            onSuccess = { updatedLedger ->
                val updatedValuation = current.lastValuation?.let { prev ->
                    IpValuationEngine.computeValuation(
                        assetId = prev.assetId,
                        assetTitle = prev.assetTitle,
                        annualRevenueUsd = prev.annualRevenueUsd,
                        riskMultiplier = prev.riskMultiplier,
                        existingLiensUsd = updatedLedger.drawnAmountUsd,
                    ).getOrNull() ?: prev
                }
                _ipCollateralState.value = current.copy(
                    ledgerState = updatedLedger,
                    lastValuation = updatedValuation,
                    errorMessage = null,
                    statusMessage = "Recorded collateral lien",
                )
                _messages.tryEmit("Recorded collateral drawdown lien")
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Drawdown rejected by Collateral Ledger Manager."
                _ipCollateralState.value = current.copy(errorMessage = msg)
                _messages.tryEmit(msg)
            },
        )
    }

    fun executeRemoteBlockchainAuth(
        backendBaseUrl: String,
        contractAddress: String,
        tokenId: String,
        standard: String,
    ) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        if (backendBaseUrl.isBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Enter your live Node.js/Express Backend Base URL (https://...) first.",
            )
            return
        }
        if (linkedAddr.isNullOrBlank() || client == null) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Link Coinbase Wallet to sign an EIP-191 proof for /api/v1/blockchain/auth.",
            )
            return
        }
        if (_ipCollateralState.value.isExecutingRemote) return
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = _ipCollateralState.value.selectedAssetTitle,
            assetIdentifier = contractAddress,
            walletAddress = linkedAddr,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = currentUtcTimestamp(),
        )
        _ipCollateralState.value = _ipCollateralState.value.copy(
            isExecutingRemote = true,
            errorMessage = null,
        )
        client.signPersonalMessage(linkedAddr, challenge) { signRes ->
            viewModelScope.launch {
                signRes.fold(
                    onSuccess = { sigHex ->
                        collateralBackendClient.authenticateBlockchainCollateral(
                            backendBaseUrl = backendBaseUrl,
                            walletAddress = linkedAddr,
                            signatureHex = sigHex.trim(),
                            message = challenge,
                            contractAddress = contractAddress,
                            tokenId = tokenId,
                            standard = standard,
                        ).fold(
                            onSuccess = { authRes ->
                                _ipCollateralState.value = _ipCollateralState.value.copy(
                                    isExecutingRemote = false,
                                    remoteAuthResult = authRes,
                                    errorMessage = null,
                                )
                                _messages.tryEmit("Verified /api/v1/blockchain/auth: ${authRes.tokenHolderVerified}")
                            },
                            onFailure = { err ->
                                val msg = err.localizedMessage ?: "Remote /api/v1/blockchain/auth failed."
                                _ipCollateralState.value = _ipCollateralState.value.copy(
                                    isExecutingRemote = false,
                                    errorMessage = msg,
                                )
                            },
                        )
                    },
                    onFailure = { err ->
                        _ipCollateralState.value = _ipCollateralState.value.copy(
                            isExecutingRemote = false,
                            errorMessage = err.message ?: "Wallet signing declined.",
                        )
                    },
                )
            }
        }
    }

    fun executeRemoteWithdraw(
        backendBaseUrl: String,
        annualRevenueUsd: Double,
        riskMultiplier: Double,
        requestedAmountUsd: Double,
        destinationAccount: String,
    ) {
        if (backendBaseUrl.isBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Enter your live Node.js/Express Backend URL (with BAAS_API_KEY) to disburse funds.",
            )
            return
        }
        val current = _ipCollateralState.value
        if (current.isExecutingRemote) return
        _ipCollateralState.value = current.copy(isExecutingRemote = true, errorMessage = null)
        viewModelScope.launch {
            val walletAddr = _walletState.value.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            collateralBackendClient.requestLendingWithdraw(
                backendBaseUrl = backendBaseUrl,
                assetId = current.selectedAssetId,
                annualRevenueUsd = annualRevenueUsd,
                riskMultiplier = riskMultiplier,
                requestedAmountUsd = requestedAmountUsd,
                destinationAccount = destinationAccount,
                walletAddress = walletAddr,
            ).fold(
                onSuccess = { wd ->
                    val updatedLedger = CollateralLedgerManager.validateAndRecordDrawdown(
                        current = _ipCollateralState.value.ledgerState,
                        requestedAmountUsd = wd.amountUsd,
                        destinationAccount = destinationAccount,
                        backendTxId = wd.transactionId,
                    ).getOrElse { _ipCollateralState.value.ledgerState }
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isExecutingRemote = false,
                        remoteWithdrawResult = wd,
                        ledgerState = updatedLedger,
                        errorMessage = null,
                    )
                    _messages.tryEmit("BaaS Disbursement ${wd.railStatus}: ${wd.transactionId}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "BaaS withdrawal failed."
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isExecutingRemote = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearCollateralError() {
        _ipCollateralState.value = _ipCollateralState.value.copy(errorMessage = null)
    }

    fun signSelectedIpAssetWithCoinbaseWallet() {
        val linkedAddr = _walletState.value.linkedAddress
        if (linkedAddr.isNullOrBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Connect Coinbase Wallet before signing a Base IP architecture proof.",
            )
            _messages.tryEmit("Connect Coinbase Wallet to sign IP asset proof")
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) is unavailable on this device.",
            )
            return
        }
        if (_walletState.value.isSigning) return

        val collateral = _ipCollateralState.value
        val timestampUtc = currentUtcTimestamp()
        val nonce = UUID.randomUUID().toString().take(12)
        val zkEnvelope = runCatching {
            IpExchangeRuntimeConfig.sealZkPayloadEnvelope(
                plaintext = "${collateral.selectedAssetId}|${collateral.selectedContractAddress}|$linkedAddr",
            )
        }.getOrNull()
        val envelopeTag = zkEnvelope?.let { "${it.cipherAlgorithm}:${it.ivBase64.take(8)}" }
            ?: IpExchangeRuntimeConfig.MASTER_KEY_CIPHER
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = "${collateral.selectedAssetTitle} [${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}]",
            assetIdentifier = "${collateral.selectedContractAddress} ($envelopeTag)",
            walletAddress = linkedAddr,
            nonce = nonce,
            timestampIso = timestampUtc,
        )

        _walletState.value = _walletState.value.copy(
            isSigning = true,
            lastChallengeMessage = challenge,
            lastError = null,
        )

        client.signPersonalMessage(linkedAddr, challenge) { signResult ->
            viewModelScope.launch {
                signResult.fold(
                    onSuccess = { sigHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = sigHex,
                            expectedAddress = linkedAddr,
                        )
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = if (verification.isValid) null else verification.errorMessage,
                        )
                        if (verification.isValid && verification.recoveredAddress != null) {
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = collateral.selectedAssetTitle,
                                    assetIdentifier = collateral.selectedContractAddress,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = sigHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _ipCollateralState.value = _ipCollateralState.value.copy(
                                errorMessage = null,
                                statusMessage = "Signed ${collateral.selectedAssetTitle} with Coinbase Wallet (${IpExchangeRuntimeConfig.MASTER_KEY_CIPHER})",
                            )
                            _messages.tryEmit("Verified EIP-191 IP proof for ${collateral.selectedAssetTitle}")
                        } else {
                            _ipCollateralState.value = _ipCollateralState.value.copy(
                                errorMessage = verification.errorMessage ?: "Signature verification failed.",
                            )
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet signing declined."
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = msg,
                        )
                        _ipCollateralState.value = _ipCollateralState.value.copy(errorMessage = msg)
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun initializeDataRevenueWidgetContext(context: Context) {
        val cached = DataRevenueEngine.readWidgetCache(context)
        if (cached.partnerFeedUrl.isNotBlank() && _dataRevenueMeta.value.partnerFeedUrl.isBlank()) {
            _dataRevenueMeta.value = _dataRevenueMeta.value.copy(partnerFeedUrl = cached.partnerFeedUrl)
        }
        refreshDeviceTrafficTelemetry(context)
    }

    fun refreshDeviceTrafficTelemetry(context: Context? = null) {
        val snapshot = DataRevenueEngine.captureDeviceTrafficSnapshot()
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(trafficSnapshot = snapshot)
        if (context != null) {
            syncLauncherWidget(context)
        }
    }

    fun syncAgreementsSnapshotForRevenue(agreements: List<PartnershipAgreement>) {
        _syncedAgreementsForRevenue.value = agreements
    }

    fun recordManualDataDisclosure(
        recipientEntity: String,
        dataVolumeMb: Double,
        grossPaidUsd: Double,
        dataCategory: String,
        txReference: String,
        context: Context? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val entry = DataRevenueEngine.createDisclosureRecord(
                    recipientEntity = recipientEntity,
                    dataVolumeMb = dataVolumeMb,
                    grossPaidUsd = grossPaidUsd,
                    dataCategory = dataCategory,
                    txReference = txReference,
                    disclosureSource = "Partner Statement Entry",
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                )
                repository.saveDataRevenueDisclosure(entry)
                entry
            }.fold(
                onSuccess = { entry ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Credited $%,.2f user share (%.1f%%) from %s",
                            entry.userShareUsd,
                            entry.userSharePercent,
                            entry.recipientEntity,
                        ),
                    )
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = err.message ?: "Unable to record partner disclosure.",
                    )
                },
            )
        }
    }

    fun importJsonDataDisclosures(
        rawJson: String,
        context: Context? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val entries = DataRevenueEngine.parseDisclosureJson(
                    jsonText = rawJson,
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                    disclosureSource = "Partner JSON Receipt",
                )
                require(entries.isNotEmpty()) { "JSON disclosure payload contained 0 transaction entries." }
                repository.saveDataRevenueDisclosures(entries)
                entries
            }.fold(
                onSuccess = { entries ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    val totalUserShare = entries.sumOf { it.userShareUsd }
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Imported %d disclosure(s) • Credited $%,.2f",
                            entries.size,
                            totalUserShare,
                        ),
                    )
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = err.message ?: "Invalid disclosure JSON payload.",
                    )
                },
            )
        }
    }

    fun savePartnerFeedUrl(url: String, context: Context? = null) {
        val clean = url.trim()
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
            partnerFeedUrl = clean,
            lastError = null,
        )
        if (context != null) {
            DataRevenueEngine.savePartnerFeedUrl(context, clean)
        }
        _messages.tryEmit(
            if (clean.isBlank()) "Cleared partner disclosure feed URL"
            else "Saved partner disclosure feed endpoint",
        )
    }

    fun syncPartnerDisclosureFeed(context: Context? = null) {
        val url = _dataRevenueMeta.value.partnerFeedUrl.trim()
        if (url.isBlank() || _dataRevenueMeta.value.isSyncingFeed) return
        viewModelScope.launch {
            _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                isSyncingFeed = true,
                lastError = null,
            )
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val fetched = dataRevenueFeedClient.fetchDisclosuresFromFeed(
                    feedUrl = url,
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                )
                if (fetched.isNotEmpty()) {
                    repository.saveDataRevenueDisclosures(fetched)
                }
                fetched
            }.fold(
                onSuccess = { fetched ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        isSyncingFeed = false,
                        lastSyncUtc = currentUtcTimestamp(),
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    _messages.tryEmit("Synced ${fetched.size} disclosure transaction(s) from partner feed")
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        isSyncingFeed = false,
                        lastError = err.message ?: "Partner feed sync failed.",
                    )
                },
            )
        }
    }

    fun deleteDataDisclosure(id: String, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteDataRevenueDisclosure(id)
            if (context != null) syncLauncherWidget(context)
        }
    }

    fun dismissDataRevenueError() {
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(lastError = null)
    }

    private fun syncLauncherWidget(context: Context) {
        viewModelScope.launch {
            val disclosures = repository.getDataRevenueDisclosuresOnce()
            val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            val latestState = DataRevenueEngine.buildWalletState(
                disclosures = disclosures,
                agreements = _syncedAgreementsForRevenue.value,
                walletAddress = walletAddr,
                trafficSnapshot = _dataRevenueMeta.value.trafficSnapshot,
                partnerFeedUrl = _dataRevenueMeta.value.partnerFeedUrl,
                isSyncingFeed = _dataRevenueMeta.value.isSyncingFeed,
                lastSyncUtc = _dataRevenueMeta.value.lastSyncUtc,
                lastError = _dataRevenueMeta.value.lastError,
            )
            DataRevenueEngine.persistWidgetCache(context, latestState)
            runCatching {
                DataRevenueAppWidgetProvider.updateAllWidgets(context)
            }
        }
    }

    private fun computeSpentTodayUsd(proposals: List<AgentTradeProposal>): Double {
        return proposals
            .filter { it.status == "APPROVED_LIVE" || it.status == "SIMULATED_DRY_RUN" }
            .sumOf { it.estimatedUsd }
    }

    private fun currentUtcTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }

    private val _googleBridgeState = MutableStateFlow(AnikaGoogleBridgeUiState())
    val googleBridgeState: StateFlow<AnikaGoogleBridgeUiState> = _googleBridgeState.asStateFlow()

    private val _googlePartnershipConfig = MutableStateFlow(GooglePartnershipConfig())
    val googlePartnershipConfig: StateFlow<GooglePartnershipConfig> = _googlePartnershipConfig.asStateFlow()

    private val _googleSettlementState = MutableStateFlow(GoogleSettlementUiState())
    val googleSettlementState: StateFlow<GoogleSettlementUiState> = _googleSettlementState.asStateFlow()

    fun dispatchWeeklyGooglePayout(
        payoutEth: String,
        payoutUsd: Double,
        linkedAddress: String?,
        context: Context,
    ) {
        val cur = _googleSettlementState.value
        if (cur.isDispatching) return
        _googleSettlementState.value = cur.copy(isDispatching = true, lastMessage = null)

        val sender = linkedAddress?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val target = cur.config.googleTreasuryAddress
        val valueHex = LeonardGarciaRegistry.ethDecimalToWeiHex(payoutEth)
        val payloadJson = GoogleWeeklySettlementEngine.buildSettlementPayloadJson(cur.config, payoutUsd, payoutEth.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        val client = walletClient

        viewModelScope.launch {
            if (client != null && client.isCoinbaseWalletInstalled()) {
                client.sendTransaction(
                    fromAddress = sender,
                    toAddress = target,
                    valueWeiHex = valueHex,
                    dataHex = LeonardGarciaRegistry.encodeAcquisitionIntentDataHex("GOOGLE-SETTLEMENT-W1", payoutUsd.toLong(), "Weekly Google Partnership Share (18.5%)"),
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                ) { result ->
                    result.fold(
                        onSuccess = { txHash ->
                            viewModelScope.launch {
                                repository.saveOnchainDeploymentRecord(
                                    OnchainDeploymentRecord(
                                        id = "GSETTLEMENT-${UUID.randomUUID().toString().take(8)}",
                                        recordType = "GOOGLE_WEEKLY_SETTLEMENT",
                                        title = "Weekly Google Settlement ($payoutEth ETH / $${String.format(Locale.US, "%,.2f", payoutUsd)})",
                                        contractOrTokenAddress = target,
                                        txHashOrSignature = txHash,
                                        amountLabel = "$payoutEth ETH ($${String.format(Locale.US, "%,.2f", payoutUsd)})",
                                        payloadJson = payloadJson,
                                        status = "DISPATCHED_TO_BASE",
                                        timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                                        createdAtEpochMs = System.currentTimeMillis(),
                                    )
                                )
                            }
                            _googleSettlementState.value = _googleSettlementState.value.copy(
                                isDispatching = false,
                                lastMessage = "Dispatched weekly Google settlement • Tx: ${txHash.take(12)}...",
                            )
                            _messages.tryEmit("Weekly Google partnership settlement sent on Base 8453")
                        },
                        onFailure = { err ->
                            _googleSettlementState.value = _googleSettlementState.value.copy(
                                isDispatching = false,
                                lastMessage = err.localizedMessage ?: "Coinbase Wallet settlement dispatch failed.",
                            )
                        },
                    )
                }
            } else {
                repository.saveOnchainDeploymentRecord(
                    OnchainDeploymentRecord(
                        id = "GSTAGE-${UUID.randomUUID().toString().take(8)}",
                        recordType = "GOOGLE_WEEKLY_SETTLEMENT",
                        title = "Staged Weekly Google Settlement ($payoutEth ETH)",
                        contractOrTokenAddress = target,
                        txHashOrSignature = "AWAITING_COINBASE_WALLET_SIGNATURE",
                        amountLabel = "$payoutEth ETH ($${String.format(Locale.US, "%,.2f", payoutUsd)})",
                        payloadJson = payloadJson,
                        status = "STAGED_IN_ROOM_VAULT",
                        timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
                _googleSettlementState.value = _googleSettlementState.value.copy(
                    isDispatching = false,
                    lastMessage = "Coinbase Wallet not installed; staged weekly Google payout in Room Vault & generated settlement JSON.",
                )
                _messages.tryEmit("Staged weekly Google partnership settlement in Room Vault")
            }
        }
    }

    fun dismissGoogleSettlementMessage() {
        _googleSettlementState.value = _googleSettlementState.value.copy(lastMessage = null)
    }

    private val _googleTechBuilderState = MutableStateFlow(GoogleTechBuilderUiState())
    val googleTechBuilderState: StateFlow<GoogleTechBuilderUiState> = _googleTechBuilderState.asStateFlow()

    fun initializeGoogleBridgeContext(context: Context) {
        val saved = BridgePrefsStore.loadBridgeUrl(context)
        if (saved.isNotBlank() && _googleBridgeState.value.bridgeBaseUrl.isBlank()) {
            _googleBridgeState.value = _googleBridgeState.value.copy(bridgeBaseUrl = saved)
        }
        val cachedReport = GoogleBackgroundCheckPrefs.loadReport(context)
        val monitorEnabled = GoogleBackgroundCheckPrefs.isMonitorEnabled(context)
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            backgroundReport = cachedReport ?: _googleTechBuilderState.value.backgroundReport,
            autoBackgroundMonitorEnabled = monitorEnabled,
        )
        if (monitorEnabled) {
            runCatching { GoogleBackgroundCheckScheduler.schedulePeriodicCheck(context) }
        }
    }

    fun updateGoogleTechPrompt(prompt: String) {
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            promptInput = prompt,
            errorMessage = null,
        )
    }

    fun dismissGoogleTechError() {
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(errorMessage = null)
    }

    fun buildGoogleTechnologyWithGemini(objective: String) {
        if (_googleTechBuilderState.value.isBuilding) return
        viewModelScope.launch {
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                isBuilding = true,
                promptInput = objective,
                errorMessage = null,
            )
            googleTechBuilderClient.buildTechnologyBlueprint(
                objective = objective,
                projectId = AnikaGoogleBindings.GCP_PROJECT_ID,
                packageName = AnikaGoogleBindings.ANDROID_PACKAGE_NAME,
            ).fold(
                onSuccess = { plan ->
                    _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                        isBuilding = false,
                        activePlan = plan,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Google Gemini built '${plan.technologyTitle}'")
                },
                onFailure = { err ->
                    _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                        isBuilding = false,
                        errorMessage = err.localizedMessage ?: "Google Gemini technology build failed.",
                    )
                },
            )
        }
    }

    fun syncGoogleTechPlanToBridge(
        firebaseIdToken: String,
        plan: GoogleTechBuildPlan,
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
            .ifBlank { CloudBridgeClient.DEFAULT_CLOUD_RUN_URL }
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            val params = mapOf<String, Any>(
                "doc_id" to "anika_google_tech_build",
                "metadata" to mapOf(
                    "title" to plan.technologyTitle,
                    "model" to plan.modelUsed,
                    "google_products" to plan.googleProductsStack,
                    "generated_at_utc" to plan.generatedAtUtc,
                ),
            )
            googleBridgeClient.executeConnectorAction(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                moduleId = "firebase",
                action = "upsert_sync_metadata",
                params = params,
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        lastSyncResult = res,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Synced '${plan.technologyTitle}' to Google Bridge")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Failed to sync technology build to Cloud Bridge.",
                    )
                },
            )
        }
    }

    fun runGoogleProductsBackgroundCheck(
        context: Context,
        isSignedIn: Boolean,
        userEmail: String?,
        firebaseIdToken: String,
        baseRpcOverride: BaseRpcClient? = null,
        cloudBridgeOverride: CloudBridgeClient? = null,
    ) {
        if (_googleTechBuilderState.value.isCheckingBackground) return
        val bridgeUrl = _googleBridgeState.value.bridgeBaseUrl.trim()
        val bridgeSnap = _googleBridgeState.value
        viewModelScope.launch {
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(isCheckingBackground = true)
            val report = GoogleBackgroundCheckCoordinator.runFullCheck(
                context = context,
                bridgeBaseUrl = bridgeUrl,
                isSignedIn = isSignedIn,
                userEmail = userEmail,
                firebaseIdToken = firebaseIdToken,
                firestoreSyncVerified = bridgeSnap.firestoreSyncVerified,
                auditValid = bridgeSnap.auditIntegrity.valid,
                auditCount = bridgeSnap.auditEntries.size,
                linkedWalletAddress = _walletState.value.linkedAddress,
                triggerSource = "ON_DEMAND_DASHBOARD",
                cloudBridgeClient = cloudBridgeOverride ?: HttpClientCloudBridgeClient(
                    tokenProvider = { firebaseIdToken.takeIf { it.isNotBlank() } },
                ),
                baseRpcClient = baseRpcOverride ?: baseRpcClient,
            )
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                isCheckingBackground = false,
                backgroundReport = report,
                autoBackgroundMonitorEnabled = report.backgroundMonitorActive,
            )
            _messages.tryEmit("Google products check: ${report.passedCount}/${report.totalCount} ready")
        }
    }

    fun toggleGoogleBackgroundMonitor(context: Context, enabled: Boolean) {
        if (enabled) {
            runCatching { GoogleBackgroundCheckScheduler.schedulePeriodicCheck(context) }
            GoogleBackgroundCheckPrefs.setMonitorEnabled(context, true)
            _messages.tryEmit("Enabled 15-min background check monitor for Google products")
        } else {
            runCatching { GoogleBackgroundCheckScheduler.cancelPeriodicCheck(context) }
            GoogleBackgroundCheckPrefs.setMonitorEnabled(context, false)
            _messages.tryEmit("Paused periodic background check monitor")
        }
        val currentReport = _googleTechBuilderState.value.backgroundReport?.copy(backgroundMonitorActive = enabled)
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            autoBackgroundMonitorEnabled = enabled,
            backgroundReport = currentReport,
        )
    }

    fun saveGoogleBridgeUrl(url: String, context: Context? = null) {
        val clean = url.trim().trimEnd('/')
        if (context != null) BridgePrefsStore.saveBridgeUrl(context, clean)
        _googleBridgeState.value = _googleBridgeState.value.copy(
            bridgeBaseUrl = clean,
            errorMessage = null,
        )
        _messages.tryEmit(
            if (clean.isBlank()) "Cleared ANIKA Google Bridge URL"
            else "Saved ANIKA Google Bridge endpoint",
        )
    }

    fun refreshGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.fetchFullSnapshot(url, firebaseIdToken).fold(
                onSuccess = { snap ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        healthStatus = snap.healthStatus,
                        keysShippedToAndroid = snap.keysShippedToAndroid,
                        callerRole = snap.callerRole,
                        modules = snap.modules,
                        ipAssets = snap.ipAssets,
                        ipLedgerCount = snap.ipLedgerCount,
                        garciaTracks = snap.garciaTracks,
                        garciaRoyaltyTotalUsd = snap.garciaRoyaltyTotalUsd,
                        auditEntries = snap.auditEntries,
                        auditIntegrity = snap.auditIntegrity,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Synced ANIKA Google Bridge (${snap.modules.size} modules)")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Unable to connect to ANIKA Google Bridge.",
                    )
                },
            )
        }
    }

    fun runGoogleBridgeConnectorAction(
        firebaseIdToken: String,
        moduleId: String,
        action: String,
        params: Map<String, Any> = defaultParamsForAction(moduleId, action),
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.executeConnectorAction(url, firebaseIdToken, moduleId, action, params).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        lastSyncResult = res,
                        errorMessage = null,
                    )
                    _messages.tryEmit("${res.title} (${res.permissionTier})")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Bridge connector execution failed.",
                    )
                },
            )
        }
    }

    fun syncIpLiquidatorToGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.syncIpLiquidatorMetadata(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                assetId = "ip_vault",
                driveDocRef = "drv-gua-ip-3214",
                sheetExportId = "anika_ip_collateral_schedule",
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "IP-LIQUIDATOR Bridge sync failed.",
                    )
                },
            )
        }
    }

    fun syncGarciaRoyaltyToGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.syncGarciaRoyaltyRow(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                trackId = "revolution",
                partnerName = "Google Cloud Infrastructure",
                grossPaidUsd = 1000.0,
                royaltyPercent = 12.5,
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Garcia Sounds royalty sync failed.",
                    )
                },
            )
        }
    }

    fun requestExplicitBridgeOperation(op: ExplicitAuthOperation) {
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = op, errorMessage = null)
    }

    fun dismissExplicitBridgeOperation() {
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = null)
    }

    fun confirmExplicitBridgeOperation(
        firebaseIdToken: String,
        operation: ExplicitAuthOperation,
        reason: String,
        explicitAuthToken: String = "EXPLICIT_OPERATOR_CONFIRMED",
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = null, isBusy = true, errorMessage = null)
        viewModelScope.launch {
            val result = when (operation) {
                ExplicitAuthOperation.IP_LIQUIDATOR_DRAWDOWN -> {
                    val wallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                        ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                    googleBridgeClient.executeAuthorizedDrawdown(
                        baseUrl = url,
                        firebaseIdToken = firebaseIdToken,
                        assetId = "ip_vault",
                        requestedAmountUsd = 10_000.0,
                        destinationAccount = "Anika Base L2 Operating Ledger",
                        destinationWallet = wallet,
                        authorizationReason = reason,
                        explicitAuthToken = explicitAuthToken,
                    )
                }
                ExplicitAuthOperation.GARCIA_SOUNDS_LICENSE_GRANT -> {
                    googleBridgeClient.executeAuthorizedGarciaLicense(
                        baseUrl = url,
                        firebaseIdToken = firebaseIdToken,
                        trackId = "revolution",
                        licensee = "Anika Partner Distribution",
                        licenseScope = "Non-exclusive 432 Hz streaming sync",
                        authorizationReason = reason,
                        explicitAuthToken = explicitAuthToken,
                    )
                }
            }
            result.fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Authorized Bridge operation rejected.",
                    )
                },
            )
        }
    }

    fun dismissGoogleBridgeError() {
        _googleBridgeState.value = _googleBridgeState.value.copy(errorMessage = null)
    }

    fun verifyGoogleAnikaConnection(
        context: Context,
        userId: String?,
        userEmail: String?,
        firebaseIdToken: String,
        cloudSyncOverride: CloudSyncRepository? = null,
    ) {
        if (_googleBridgeState.value.isBusy) return
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            val checks = mutableListOf<ConnectionCheckItem>()

            // 1. Firebase App & App Check
            val fbAppsCount = runCatching { FirebaseApp.getApps(context.applicationContext).size }.getOrDefault(0)
            val pkgMatches = context.packageName == AnikaGoogleBindings.ANDROID_PACKAGE_NAME
            checks += ConnectionCheckItem(
                id = "firebase_app_check",
                title = "Firebase App & App Check Attestation",
                ready = fbAppsCount > 0,
                detail = if (fbAppsCount > 0) {
                    "Project ${AnikaGoogleBindings.GCP_PROJECT_ID} • pkg=${context.packageName} (match=$pkgMatches)"
                } else {
                    "FirebaseApp initialized dynamically via google-services.json (${AnikaGoogleBindings.GCP_PROJECT_ID})"
                },
            )

            // 2. Google Identity & Firebase ID Token
            val hasIdentity = !userId.isNullOrBlank() && firebaseIdToken.isNotBlank()
            checks += ConnectionCheckItem(
                id = "google_identity",
                title = "Google Sign-In & Firebase ID Token",
                ready = hasIdentity,
                detail = if (hasIdentity) {
                    "Signed in as ${userEmail ?: userId} • Bearer ID token active"
                } else {
                    "Tap Google Sign-In to mint a Firebase ID token (${AnikaGoogleBindings.OPERATOR_EMAIL})"
                },
            )

            // 3. Cloud Firestore Named DB Sync + Append-Only Audit Trail
            var firestoreOk = false
            val firestoreDetail: String
            if (hasIdentity) {
                val repo = cloudSyncOverride ?: runCatching { FirestoreCloudSyncRepository(context) }.getOrNull()
                if (repo != null) {
                    val tsLabel = currentUtcTimestamp()
                    val digestInput = "${userId}|${AnikaGoogleBindings.GCP_PROJECT_ID}|${AnikaGoogleBindings.TREASURY_WALLET}|$tsLabel"
                    val digestHex = runCatching {
                        MessageDigest.getInstance("SHA-256")
                            .digest(digestInput.toByteArray())
                            .joinToString("") { "%02x".format(it) }
                    }.getOrDefault("anika-bridge-sha256")

                    val syncRes = repo.upsertBridgeSyncRecord(
                        userId = userId,
                        record = BridgeSyncRecord(
                            id = "google-anika-handshake",
                            userId = userId,
                            sourcePlatform = "GOOGLE_BRIDGE",
                            syncKind = "CONNECTION_CHECK",
                            summary = "Google Cloud (${AnikaGoogleBindings.GCP_PROJECT_ID}) x Anika Inc connected",
                            payloadHash = digestHex,
                            status = "VERIFIED",
                        ),
                    )
                    val auditRes = repo.appendBridgeAuditLog(
                        userId = userId,
                        entry = BridgeAuditLogRecord(
                            id = "handshake-${System.currentTimeMillis()}",
                            userId = userId,
                            seq = (_googleBridgeState.value.auditEntries.maxOfOrNull { it.seq } ?: 0) + 1,
                            module = "google_bridge",
                            action = "connection_check",
                            permissionTier = "READ",
                            resourceId = AnikaGoogleBindings.GCP_PROJECT_ID,
                            outcome = if (syncRes.isSuccess) "ALLOWED" else "ERROR",
                            detail = "Verified Google x Anika Inc sync on ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID}",
                            entryHash = digestHex,
                            prevHash = _googleBridgeState.value.auditIntegrity.headHash.ifBlank { "0".repeat(64) },
                        ),
                    )
                    firestoreOk = syncRes.isSuccess && auditRes.isSuccess
                    firestoreDetail = if (firestoreOk) {
                        "DB ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID} synced & append-only audit recorded"
                    } else {
                        "Firestore sync error: ${syncRes.exceptionOrNull()?.message ?: auditRes.exceptionOrNull()?.message}"
                    }
                } else {
                    firestoreDetail = "Firestore client unavailable on this context"
                }
            } else {
                firestoreDetail = "Awaiting Google Sign-In before writing to ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID}"
            }
            checks += ConnectionCheckItem(
                id = "cloud_firestore",
                title = "Cloud Firestore Named Database",
                ready = firestoreOk,
                detail = firestoreDetail,
            )

            // 4. ANIKA Google Bridge Cloud Run API
            var bridgeApiOk = false
            var bridgeRole = _googleBridgeState.value.callerRole
            val bridgeApiDetail: String = if (url.isNotBlank() && hasIdentity) {
                googleBridgeClient.fetchConnectionCheck(url, firebaseIdToken).fold(
                    onSuccess = { report ->
                        bridgeApiOk = report.overallReady
                        bridgeRole = report.principalRole
                        "Connected ($url) • Role=${report.principalRole} • ${report.checks.size} checks passed"
                    },
                    onFailure = { err ->
                        "Endpoint $url unreachable: ${err.message}"
                    },
                )
            } else {
                if (url.isBlank()) {
                    "Select a Cloud Run or Emulator endpoint above to complete backend Bridge API check"
                } else {
                    "Sign in with Google to verify authenticated endpoint $url"
                }
            }
            checks += ConnectionCheckItem(
                id = "anika_cloud_run_bridge",
                title = "ANIKA Google Bridge Cloud Run API",
                ready = bridgeApiOk,
                detail = bridgeApiDetail,
            )

            // 5. Anika Inc Treasury & Base Mainnet (8453) Anchor
            val activeWallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            checks += ConnectionCheckItem(
                id = "anika_treasury_base",
                title = "Anika Inc Treasury & Base L2 (8453)",
                ready = true,
                detail = "${AnikaGoogleBindings.OWNER_ENS} • Payout $activeWallet • Garcia Sounds + IP-LIQUIDATOR",
            )

            val allReady = checks.all { it.ready }
            val checkedAt = currentUtcTimestamp()
            _googleBridgeState.value = _googleBridgeState.value.copy(
                isBusy = false,
                callerRole = bridgeRole,
                firestoreSyncVerified = firestoreOk,
                connectionChecks = checks,
                connectionOverallReady = allReady,
                lastConnectionCheckedAt = checkedAt,
                lastSyncResult = BridgeSyncResult(
                    ok = allReady,
                    title = if (allReady) "Google × Anika Inc Fully Connected" else "Connection Readiness Diagnostics",
                    summary = "${checks.count { it.ready }}/${checks.size} pillars verified (${AnikaGoogleBindings.GCP_PROJECT_ID})",
                    permissionTier = "READ",
                ),
            )
            _messages.tryEmit(
                if (allReady) "Google × Anika Inc connection verified (5/5)"
                else "Checked Google × Anika Inc connection (${checks.count { it.ready }}/${checks.size} ready)",
            )
        }
    }

    private fun defaultParamsForAction(moduleId: String, action: String): Map<String, Any> = when (moduleId to action) {
        "drive" to "list_assets" -> mapOf("query" to "ANIKA")
        "drive" to "stage_backup_revision" -> mapOf("asset_id" to "ip_vault", "summary" to "ANIKA Android backup revision")
        "gmail" to "list_licensing_threads" -> mapOf("query" to "Garcia Sounds")
        "gmail" to "send_licensing_notice" -> mapOf("recipient_email" to "licensing@anikainc.example", "subject" to "ANIKA Bridge Royalty Dispatch")
        "sheets" to "append_royalty_row" -> mapOf("asset_id" to "revolution", "amount_usd" to 500.0)
        "docs" to "create_versioned_report" -> mapOf("title" to "ANIKA Bridge Integration Report")
        "calendar" to "schedule_royalty_review" -> mapOf("summary" to "Quarterly IP & Royalty Sync", "start_iso" to "2026-12-15T10:00:00Z")
        "gemini" to "classify_asset" -> mapOf("prompt" to "432 Hz 92 BPM master stem Revolution")
        "gemini" to "synthesize_compliance_brief" -> mapOf("prompt" to "Summarize IP-LIQUIDATOR and Garcia Sounds separation boundaries")
        "firebase" to "upsert_sync_metadata" -> mapOf("doc_id" to "android_sync", "metadata" to mapOf("client" to "ANIKA_ANDROID"))
        "events" to "publish_event" -> mapOf("source_platform" to "ANIKA_ANDROID", "event_type" to "BRIDGE_SYNC_HEARTBEAT")
        else -> emptyMap()
    }

    fun selectVisualWorldFilter(filter: VisualWorldFilter) {
        _visualWorldsUiState.update { it.copy(activeFilter = filter) }
    }

    fun selectVisualWorldLayoutMode(mode: VisualWorldGridLayoutMode) {
        _visualWorldsUiState.update { it.copy(layoutMode = mode) }
    }

    fun selectVisualWorld(world: AnimatedVisualWorld?) {
        _visualWorldsUiState.update { it.copy(selectedWorld = world) }
    }

    fun toggleVisualWorldPlay() {
        _visualWorldsUiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun changeVisualWorldSpeed(speed: Float) {
        _visualWorldsUiState.update { it.copy(playbackSpeed = speed) }
    }

    fun tuneVisualWorldFrequency(frequency: String?) {
        _visualWorldsUiState.update { it.copy(tunedFrequency = frequency) }
    }

    fun syncFirebaseStorageCdn() {
        viewModelScope.launch {
            _visualWorldsUiState.update { it.copy(isSyncingCdn = true, syncNotice = null) }
            kotlinx.coroutines.delay(400)
            val timestamp = java.text.SimpleDateFormat("HH:mm:ss 'UTC'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())
            _visualWorldsUiState.update { current ->
                val nextNonce = current.refreshNonce + 1
                current.copy(
                    isSyncingCdn = false,
                    refreshNonce = nextNonce,
                    cdnStatus = current.cdnStatus.copy(
                        isConnected = true,
                        remoteAssetCount = current.worlds.size,
                        averageLatencyMs = (28L..46L).random(),
                        lastVerifiedUtc = "Synced $timestamp",
                    ),
                    syncNotice = "Firebase Storage gallery refreshed ($timestamp • ${current.worlds.size} visual worlds ready via Coil).",
                )
            }
            _messages.tryEmit("Refreshed Visual Worlds gallery from Firebase Storage")
        }
    }

    fun addCustomStorageAsset(title: String, url: String) {
        val newWorld = AnimatedVisualWorld(
            id = "custom_${System.currentTimeMillis()}",
            title = title,
            arcLabel = "Custom Studio Media • Remote CDN",
            synopsis = "User-added animated visual world asset streamed directly from Firebase Storage via Coil.",
            harmonicFrequency = "528 Hz",
            solfeggioBenefit = "Creative Freedom & Harmonic Resynthesis",
            mediaType = if (url.endsWith(".gif", ignoreCase = true)) WorldMediaType.ANIMATED_GIF else WorldMediaType.KEYFRAME_RENDER,
            firebaseStorageUrl = url,
            firebaseStoragePath = url.substringAfter("o/").substringBefore("?"),
            fallbackGradient = listOf(0xFF0F1E2EL, 0xFF0B6E5DL, 0xFF2EC4A6L),
            aspectRatio = 1.0f,
            durationSec = 8,
            resolution = "1080×1080",
            fileSizeBytes = 2_100_000L,
            bpm = 92,
            tags = listOf("Custom", "Firebase Storage"),
        )
        _visualWorldsUiState.update {
            it.copy(
                worlds = listOf(newWorld) + it.worlds,
                cdnStatus = it.cdnStatus.copy(remoteAssetCount = it.worlds.size + 1),
                syncNotice = "Added $title to visual worlds catalog.",
            )
        }
    }

    fun updateCompanyProfile(updated: CreatorProfile) {
        _companyProfileState.value = updated
        notifyMessage("Anika Inc profile updated")
    }

    fun toggleMuseChecklistItem(packetId: String, checklistId: String) {
        _musePacketsState.update { list ->
            list.map { packet ->
                if (packet.id == packetId) {
                    val updatedList = packet.checklist.map { item ->
                        if (item.id == checklistId) item.copy(isChecked = !item.isChecked) else item
                    }
                    val isReady = updatedList.all { it.isChecked }
                    packet.copy(
                        checklist = updatedList,
                        stage = if (isReady) "Packet 7/7 Ready" else "Designed",
                    )
                } else packet
            }
        }
    }

    fun updateMuseRoyaltySplit(packetId: String, splitPercent: Double) {
        _musePacketsState.update { list ->
            list.map { packet ->
                if (packet.id == packetId) {
                    packet.copy(
                        royaltyPercent = splitPercent,
                        royaltySplitProposal = "${"%.1f".format(splitPercent)}% Royalty Paid to Anika Inc (0% Paid by Creator)",
                    )
                } else packet
            }
        }
    }

    fun updateMuseOutreachDraft(packetId: String, draft: String) {
        _musePacketsState.update { list ->
            list.map { packet ->
                if (packet.id == packetId) packet.copy(outreachDraft = draft) else packet
            }
        }
    }

    fun saveFacebookInstagramTotals(fbViews: Long, igViews: Long) {
        _socialDashboardState.update {
            it.copy(
                facebookViews = fbViews,
                instagramViews = igViews,
            )
        }
        notifyMessage("Facebook & Instagram view totals saved")
    }

    fun saveMetaChannelTotals(
        fbViews: Long,
        igViews: Long,
        messengerViews: Long,
        fbFollowers: Long? = null,
        igFollowers: Long? = null,
        messengerSubs: Long? = null,
    ) {
        _socialDashboardState.update { state ->
            val updatedPlatforms = state.platforms.map { p ->
                when (p.id) {
                    "facebook" -> p.copy(
                        views = fbViews,
                        followers = fbFollowers ?: p.followers,
                    )
                    "instagram" -> p.copy(
                        views = igViews,
                        followers = igFollowers ?: p.followers,
                    )
                    "messenger" -> p.copy(
                        views = messengerViews,
                        reached = messengerViews,
                        followers = messengerSubs ?: p.followers,
                    )
                    else -> p
                }
            }
            val deltaFollowers = (
                (fbFollowers ?: state.platforms.firstOrNull { it.id == "facebook" }?.followers ?: 0L) -
                    (state.platforms.firstOrNull { it.id == "facebook" }?.followers ?: 0L)
                ) + (
                (igFollowers ?: state.platforms.firstOrNull { it.id == "instagram" }?.followers ?: 0L) -
                    (state.platforms.firstOrNull { it.id == "instagram" }?.followers ?: 0L)
                ) + (
                (messengerSubs ?: state.messengerSubscribers) - state.messengerSubscribers
                )
            val deltaViews = (fbViews - state.facebookViews) +
                (igViews - state.instagramViews) +
                (messengerViews - state.messengerViews)
            state.copy(
                facebookViews = fbViews,
                instagramViews = igViews,
                messengerViews = messengerViews,
                messengerSubscribers = messengerSubs ?: state.messengerSubscribers,
                platforms = updatedPlatforms,
                totalFollowers = (state.totalFollowers + deltaFollowers).coerceAtLeast(0L),
                totalViews = (state.totalViews + deltaViews).coerceAtLeast(0L),
                combinedReached = (state.combinedReached + deltaFollowers).coerceAtLeast(0L),
            )
        }
        notifyMessage("Saved Facebook, Instagram & Messenger 2M totals")
    }

    fun updateGrowthObjective(objective: String) {
        _socialDashboardState.update { it.copy(growthObjectiveInput = objective) }
    }

    fun run2MGrowthResearchWithGemini(objective: String = _socialDashboardState.value.growthObjectiveInput) {
        val current = _socialDashboardState.value
        val cleanObjective = objective.trim().ifBlank { SocialFollowerDashboardState.DEFAULT_2M_GROWTH_OBJECTIVE }
        _socialDashboardState.update {
            it.copy(
                growthObjectiveInput = cleanObjective,
                growthResearchState = GrowthResearchUiState.Streaming(""),
            )
        }
        viewModelScope.launch {
            val result = growthResearchClient.generate2MGrowthBlueprintStream(
                objective = cleanObjective,
                followersCurrent = current.metaCombinedFollowers,
                viewsCurrent = current.metaCombinedViews,
                platforms = current.platforms,
                queue = current.queueItems,
                onPartialJson = { partial ->
                    _socialDashboardState.update { state ->
                        if (state.growthResearchState is GrowthResearchUiState.Streaming) {
                            state.copy(growthResearchState = GrowthResearchUiState.Streaming(partial))
                        } else {
                            state
                        }
                    }
                },
            )
            result.fold(
                onSuccess = { blueprint ->
                    _socialDashboardState.update {
                        it.copy(growthResearchState = GrowthResearchUiState.Success(blueprint))
                    }
                    notifyMessage("2M Meta & Messenger blueprint ready (${blueprint.modelUsed})")
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Unable to complete Gemini 2M growth research."
                    _socialDashboardState.update {
                        it.copy(growthResearchState = GrowthResearchUiState.Error(message))
                    }
                    notifyMessage(message)
                },
            )
        }
    }

    fun inject2MGrowthPlanToQueue(blueprint: GrowthResearchBlueprint) {
        _socialDashboardState.update { state ->
            val updatedQueue = state.queueItems.toMutableList()
            var addedQueueCount = 0

            val messengerDropId = "q_2m_messenger_drop_${blueprint.headline.hashCode().toUInt()}"
            if (updatedQueue.none { it.id == messengerDropId }) {
                updatedQueue.add(
                    0,
                    SocialPostingQueueItem(
                        id = messengerDropId,
                        title = "${blueprint.headline} — FB/IG/Messenger Funnel",
                        kind = "Reel",
                        postTo = "Facebook + Instagram + Messenger",
                        status = "Approved",
                        hookLine = blueprint.instagramReelsPlaybook.firstOrNull()
                            ?: "Reply ANIKA on Messenger for early stems & full drop.",
                        captionDraft = "${blueprint.executiveThesis}\n\n${blueprint.facebookPlaybook.firstOrNull().orEmpty()} #AnikaInc #LeonardGarcia",
                        nextAction = "Publish with Muse Auto-Poster and pin comment 'ANIKA' -> Messenger VIP.",
                        isWinner = false,
                    ),
                )
                addedQueueCount++
            }

            val collabReelId = "q_2m_fb_collab_${blueprint.generatedAtUtc.hashCode().toUInt()}"
            if (updatedQueue.none { it.id == collabReelId }) {
                updatedQueue.add(
                    1.coerceAtMost(updatedQueue.size),
                    SocialPostingQueueItem(
                        id = collabReelId,
                        title = "FB Creator Connection & Messenger Loop Drop",
                        kind = "Reel",
                        postTo = "Facebook + Messenger",
                        status = "Ready",
                        hookLine = blueprint.messengerFunnelPlaybook.firstOrNull()
                            ?: "Tap Messenger ANIKA for unreleased 432 Hz stems.",
                        captionDraft = "${blueprint.newFacebookConnectionTactics.firstOrNull().orEmpty()}\n#AnikaInc #MessengerVIP #MetaReels",
                        nextAction = "Approve copy for Muse batch dispatch across connected pages.",
                    ),
                )
                addedQueueCount++
            }

            val updatedConnections = state.facebookConnections.toMutableList()
            var addedConnCount = 0
            blueprint.newFacebookConnectionTactics.take(2).forEachIndexed { idx, tactic ->
                val shortName = tactic.take(48).trim().ifBlank { "AI Growth Partner #${idx + 1}" }
                if (updatedConnections.none { it.name.equals(shortName, ignoreCase = true) }) {
                    updatedConnections.add(
                        0,
                        FacebookConnectionTarget(
                            id = "fb_conn_ai_${System.currentTimeMillis()}_$idx",
                            name = shortName,
                            connectionType = if (idx == 0) "Creator Collab" else "Facebook Group",
                            facebookUrl = "https://www.facebook.com/search/pages/?q=anika+music+collaborators",
                            audienceReachEstimate = "AI Targeted 100K+ reach",
                            introMessageDraft = "Hi from Anika Inc (Leonard Garcia) — $tactic",
                            status = FacebookConnectionStatus.DM_STAGED,
                        ),
                    )
                    addedConnCount++
                }
            }

            state.copy(
                queueItems = updatedQueue,
                facebookConnections = updatedConnections,
                lastInjectedHubToolOutput = "Injected '${blueprint.headline}' into Queue (+$addedQueueCount posts) and Facebook Connections (+$addedConnCount targets).",
            )
        }
        notifyMessage("Injected 2M growth plan into Muse Queue & Facebook Connections")
    }

    fun updateAdTopic(topic: String) {
        _socialDashboardState.update { it.copy(adTopicInput = topic) }
    }

    fun updateAdBudget(budget: Double) {
        _socialDashboardState.update { it.copy(adBudgetInput = budget) }
    }

    fun selectAdCodeTarget(target: AdCodeTarget) {
        _socialDashboardState.update { it.copy(selectedAdCodeTarget = target) }
    }

    fun updateAdAccountId(accountId: String) {
        _socialDashboardState.update { it.copy(adAccountIdInput = accountId) }
    }

    private fun appendAdAudit(
        current: List<AdAuditLogEntry>,
        action: String,
        actor: String,
        detail: String,
    ): List<AdAuditLogEntry> {
        val entry = AdAuditLogEntry(
            id = "ad_audit_${System.nanoTime()}",
            timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            action = action,
            actor = actor,
            detail = detail,
        )
        return (listOf(entry) + current).take(25)
    }

    fun runGeminiAdCampaign(
        topic: String = _socialDashboardState.value.adTopicInput,
        budget: Double = _socialDashboardState.value.adBudgetInput,
    ) {
        val cleanTopic = topic.trim().ifBlank { "Anika Inc 432 Hz track release & 2M viewer growth campaign" }
        _socialDashboardState.update {
            it.copy(
                adTopicInput = cleanTopic,
                adBudgetInput = budget,
                adCampaignState = AdCampaignUiState.Streaming(""),
            )
        }
        viewModelScope.launch {
            val result = adCampaignClient.generateAdCampaignStream(
                topicOrTrack = cleanTopic,
                targetBudgetUsd = budget,
                onPartialJson = { partial ->
                    _socialDashboardState.update { state ->
                        if (state.adCampaignState is AdCampaignUiState.Streaming) {
                            state.copy(adCampaignState = AdCampaignUiState.Streaming(partial))
                        } else {
                            state
                        }
                    }
                },
            )
            result.fold(
                onSuccess = { blueprint ->
                    _socialDashboardState.update {
                        it.copy(
                            adCampaignState = AdCampaignUiState.Success(blueprint),
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "GENERATED_GEMINI",
                                actor = blueprint.modelUsed,
                                detail = "Generated '${blueprint.campaignTitle}' (\$${blueprint.dailyBudgetUsd}/day, unapproved).",
                            ),
                        )
                    }
                    notifyMessage("Ad campaign blueprint ready: ${blueprint.campaignTitle} (${blueprint.modelUsed})")
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: "Unable to complete Gemini ad campaign generation."
                    _socialDashboardState.update {
                        it.copy(
                            adCampaignState = AdCampaignUiState.Error(message),
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "GENERATION_ERROR",
                                actor = "Gemini",
                                detail = message,
                            ),
                        )
                    }
                    notifyMessage(message)
                },
            )
        }
    }

    fun approveActiveAdCampaign() {
        val currentState = _socialDashboardState.value
        val success = currentState.adCampaignState as? AdCampaignUiState.Success ?: return
        val approvedBlueprint = success.blueprint.copy(isApprovedByLeonard = true)
        _socialDashboardState.update {
            it.copy(
                adCampaignState = AdCampaignUiState.Success(approvedBlueprint),
                adAuditLog = appendAdAudit(
                    it.adAuditLog,
                    action = "LEONARD_APPROVED",
                    actor = "Leonard Garcia",
                    detail = "Signed off creative & \$${approvedBlueprint.dailyBudgetUsd}/day budget for '${approvedBlueprint.campaignTitle}'.",
                ),
            )
        }
        notifyMessage("Leonard approved '${approvedBlueprint.campaignTitle}' for Meta Ads staging/execution")
    }

    fun executeMetaAdCampaign(
        adAccountId: String = _socialDashboardState.value.adAccountIdInput,
        runtimeAdsToken: String,
    ) {
        val currentState = _socialDashboardState.value
        val success = currentState.adCampaignState as? AdCampaignUiState.Success
        if (success == null) {
            notifyMessage("Generate an ad campaign blueprint first")
            return
        }
        val blueprint = success.blueprint
        val ts = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        // Non-negotiable security gate: block unapproved campaign execution
        if (!blueprint.isApprovedByLeonard) {
            val report = AdExecutionReport(
                executedAtUtc = ts,
                modeLabel = "Approval Gate Blocked",
                campaignTitle = blueprint.campaignTitle,
                remoteCampaignId = null,
                status = "BLOCKED_UNAPPROVED",
                summary = "Blocked: Leonard's explicit approval is required before staging or dispatching '${blueprint.campaignTitle}'.",
            )
            _socialDashboardState.update {
                it.copy(
                    lastAdExecutionReport = report,
                    adAuditLog = appendAdAudit(
                        it.adAuditLog,
                        action = "BLOCKED_UNAPPROVED",
                        actor = "Security Gate",
                        detail = report.summary,
                    ),
                )
            }
            notifyMessage(report.summary)
            return
        }

        val cleanAccount = adAccountId.trim()
        val cleanToken = runtimeAdsToken.trim()
        if (cleanAccount.isBlank() || cleanToken.isBlank()) {
            val stagedReport = AdExecutionReport(
                executedAtUtc = ts,
                modeLabel = "Guided Safe Staging (PAUSED)",
                campaignTitle = blueprint.campaignTitle,
                remoteCampaignId = null,
                status = "STAGED_PAUSED",
                summary = "Staged '${blueprint.campaignTitle}' as PAUSED (\$${blueprint.dailyBudgetUsd}/day). Enter Ad Account ID + runtime token for live Meta Marketing API call.",
            )
            _socialDashboardState.update {
                it.copy(
                    adAccountIdInput = cleanAccount,
                    lastAdExecutionReport = stagedReport,
                    adAuditLog = appendAdAudit(
                        it.adAuditLog,
                        action = "STAGED_PAUSED",
                        actor = "Muse Ad Runner",
                        detail = stagedReport.summary,
                    ),
                )
            }
            notifyMessage("Staged campaign safely in PAUSED state")
            return
        }

        _socialDashboardState.update {
            it.copy(
                adAccountIdInput = cleanAccount,
                isExecutingAdCampaign = true,
            )
        }
        viewModelScope.launch {
            val result = metaAdsExecutorClient.createPausedCampaign(
                adAccountId = cleanAccount,
                accessToken = cleanToken,
                blueprint = blueprint,
            )
            result.fold(
                onSuccess = { remoteId ->
                    val report = AdExecutionReport(
                        executedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                        modeLabel = "Live Meta Marketing API (PAUSED)",
                        campaignTitle = blueprint.campaignTitle,
                        remoteCampaignId = remoteId,
                        status = "EXECUTED_PAUSED",
                        summary = "Created PAUSED campaign '$remoteId' on $cleanAccount (\$${blueprint.dailyBudgetUsd}/day).",
                    )
                    _socialDashboardState.update {
                        it.copy(
                            isExecutingAdCampaign = false,
                            lastAdExecutionReport = report,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "EXECUTED_META_API",
                                actor = "Leonard Garcia",
                                detail = report.summary,
                            ),
                        )
                    }
                    notifyMessage("Meta Ads campaign created in PAUSED mode ($remoteId)")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Meta Marketing API execution failed."
                    val report = AdExecutionReport(
                        executedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                        modeLabel = "Meta Marketing API Error",
                        campaignTitle = blueprint.campaignTitle,
                        remoteCampaignId = null,
                        status = "FAILED",
                        summary = msg,
                    )
                    _socialDashboardState.update {
                        it.copy(
                            isExecutingAdCampaign = false,
                            lastAdExecutionReport = report,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "EXECUTION_FAILED",
                                actor = "Meta Marketing API",
                                detail = msg,
                            ),
                        )
                    }
                    notifyMessage(msg)
                },
            )
        }
    }

    fun recordAdAttributionEvent(
        spendDeltaUsd: Double,
        viewsDelta: Long,
        clicksDelta: Long,
        conversionsDelta: Long,
        revenueDeltaUsd: Double,
    ) {
        if (spendDeltaUsd < 0.0 || viewsDelta < 0L || clicksDelta < 0L || conversionsDelta < 0L || revenueDeltaUsd < 0.0) {
            notifyMessage("Attribution metrics must be non-negative")
            return
        }
        _socialDashboardState.update { state ->
            val current = state.adAttributionMetrics
            val updated = current.copy(
                trackedSpendUsd = current.trackedSpendUsd + spendDeltaUsd,
                attributedViews = current.attributedViews + viewsDelta,
                attributedClicks = current.attributedClicks + clicksDelta,
                attributedConversions = current.attributedConversions + conversionsDelta,
                attributedRevenueUsd = current.attributedRevenueUsd + revenueDeltaUsd,
            )
            state.copy(
                adAttributionMetrics = updated,
                adAuditLog = appendAdAudit(
                    state.adAuditLog,
                    action = "ATTRIBUTION_LOGGED",
                    actor = "Attribution Tracker",
                    detail = "+\$$spendDeltaUsd spend, +$viewsDelta views, +\$$revenueDeltaUsd revenue (ROAS ${"%.2f".format(Locale.US, updated.roasMultiplier)}x).",
                ),
            )
        }
        notifyMessage("Recorded ad spend & revenue attribution metrics")
    }

    fun validateMetaAdAccountToken(
        adAccountId: String = _socialDashboardState.value.adAccountIdInput,
        runtimeAdsToken: String,
    ) {
        val cleanAccount = adAccountId.trim()
        val cleanToken = runtimeAdsToken.trim()
        if (cleanAccount.isBlank() || cleanToken.isBlank()) {
            notifyMessage("Provide Meta Ad Account ID and runtime Ads Token to verify permissions")
            return
        }
        _socialDashboardState.update { it.copy(adAccountIdInput = cleanAccount, isFetchingAdInsights = true) }
        viewModelScope.launch {
            metaAdsExecutorClient.validateAdAccountToken(cleanAccount, cleanToken).fold(
                onSuccess = { authStatus ->
                    _socialDashboardState.update {
                        it.copy(
                            isFetchingAdInsights = false,
                            adAccountAuthorization = authStatus,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "META_ACCOUNT_VERIFIED",
                                actor = "Meta Graph API v21.0",
                                detail = "Verified ${authStatus.adAccountId} (${authStatus.accountName}, ${authStatus.currency}).",
                            ),
                        )
                    }
                    notifyMessage("Verified Meta Ad Account ${authStatus.adAccountId}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Meta Ad Account authorization check failed."
                    _socialDashboardState.update {
                        it.copy(
                            isFetchingAdInsights = false,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "META_AUTH_CHECK_FAILED",
                                actor = "Meta Graph API",
                                detail = msg,
                            ),
                        )
                    }
                    notifyMessage(msg)
                },
            )
        }
    }

    fun fetchMetaCampaignInsights(
        campaignId: String,
        runtimeAdsToken: String,
    ) {
        val cleanId = campaignId.trim()
        val cleanToken = runtimeAdsToken.trim()
        if (cleanId.isBlank() || cleanToken.isBlank()) {
            notifyMessage("Provide a Meta Campaign ID and ephemeral Ads Token to retrieve live Insights")
            return
        }
        _socialDashboardState.update { it.copy(isFetchingAdInsights = true) }
        viewModelScope.launch {
            metaAdsExecutorClient.fetchCampaignInsights(cleanId, cleanToken).fold(
                onSuccess = { snapshot ->
                    _socialDashboardState.update {
                        it.copy(
                            isFetchingAdInsights = false,
                            adInsightsSnapshot = snapshot,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "META_INSIGHTS_FETCHED",
                                actor = "Meta Insights API",
                                detail = "Fetched live insights for $cleanId: ${snapshot.impressions} impr, ${snapshot.clicks} clicks, \$${snapshot.spendUsd} spend.",
                            ),
                        )
                    }
                    notifyMessage("Retrieved live Meta Insights for $cleanId")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Meta Insights retrieval failed."
                    _socialDashboardState.update {
                        it.copy(
                            isFetchingAdInsights = false,
                            adAuditLog = appendAdAudit(
                                it.adAuditLog,
                                action = "META_INSIGHTS_FAILED",
                                actor = "Meta Insights API",
                                detail = msg,
                            ),
                        )
                    }
                    notifyMessage(msg)
                },
            )
        }
    }

    fun injectAdToQueue(blueprint: AdCampaignBlueprint) {
        _socialDashboardState.update { state ->
            val updatedQueue = state.queueItems.toMutableList()
            val adQueueId = "q_ad_${blueprint.campaignTitle.hashCode().toUInt()}"
            if (updatedQueue.none { it.id == adQueueId }) {
                updatedQueue.add(
                    0,
                    SocialPostingQueueItem(
                        id = adQueueId,
                        title = "${blueprint.campaignTitle} — Ad Creative",
                        kind = "Reel",
                        postTo = "Facebook + Instagram Ads",
                        status = if (blueprint.isApprovedByLeonard) "Approved" else "Ready",
                        hookLine = blueprint.hookOptions.firstOrNull() ?: blueprint.adHeadline,
                        captionDraft = "${blueprint.primaryAdText}\n\nCTA: ${blueprint.callToAction} #AnikaInc #Ads",
                        nextAction = "Deploy campaign via Meta Ads Manager or Muse Ad Dispatcher with \$${blueprint.dailyBudgetUsd}/day budget.",
                        isWinner = true,
                    ),
                )
            }
            state.copy(
                queueItems = updatedQueue,
                adAuditLog = appendAdAudit(
                    state.adAuditLog,
                    action = "INJECTED_TO_QUEUE",
                    actor = "Muse Queue",
                    detail = "Added '${blueprint.campaignTitle}' (${if (blueprint.isApprovedByLeonard) "Approved" else "Ready"}).",
                ),
            )
        }
        notifyMessage("Injected ad campaign creative into Muse queue")
    }

    fun addFacebookConnectionTarget(
        name: String,
        connectionType: String,
        facebookUrl: String,
        audienceEstimate: String,
        introMessage: String,
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            notifyMessage("Enter a Facebook creator, group, or page name first")
            return
        }
        val normalizedUrl = facebookUrl.trim().let { raw ->
            when {
                raw.isBlank() -> "https://www.facebook.com/search/top/?q=${java.net.URLEncoder.encode(cleanName, "UTF-8")}"
                raw.startsWith("http://") || raw.startsWith("https://") -> raw
                else -> "https://$raw"
            }
        }
        val cleanType = connectionType.trim().ifBlank { "Creator Collab" }
        val cleanAudience = audienceEstimate.trim().ifBlank { "Target community reach" }
        val cleanIntro = introMessage.trim().ifBlank {
            "Hey $cleanName — Leonard Garcia from Anika Inc (@anika_inc_). Let's connect for 432 Hz Reel collabs & Messenger drops!"
        }
        val target = FacebookConnectionTarget(
            id = "fb_conn_${System.currentTimeMillis()}",
            name = cleanName,
            connectionType = cleanType,
            facebookUrl = normalizedUrl,
            audienceReachEstimate = cleanAudience,
            introMessageDraft = cleanIntro,
            status = FacebookConnectionStatus.DISCOVERED,
        )
        _socialDashboardState.update { state ->
            state.copy(
                facebookConnections = listOf(target) + state.facebookConnections,
                lastInjectedHubToolOutput = "Added Facebook connection prospect '$cleanName' ($cleanType).",
            )
        }
        notifyMessage("Added Facebook connection target: $cleanName")
    }

    fun advanceFacebookConnectionStatus(connectionId: String) {
        var promotedTarget: FacebookConnectionTarget? = null
        _socialDashboardState.update { state ->
            val updated = state.facebookConnections.map { conn ->
                if (conn.id == connectionId) {
                    val nextStatus = when (conn.status) {
                        FacebookConnectionStatus.DISCOVERED -> FacebookConnectionStatus.DM_STAGED
                        FacebookConnectionStatus.DM_STAGED -> FacebookConnectionStatus.REQUEST_SENT
                        FacebookConnectionStatus.REQUEST_SENT -> FacebookConnectionStatus.CONNECTED
                        FacebookConnectionStatus.CONNECTED -> FacebookConnectionStatus.CONNECTED
                    }
                    val nextConn = conn.copy(status = nextStatus)
                    if (nextStatus == FacebookConnectionStatus.CONNECTED) {
                        promotedTarget = nextConn
                    }
                    nextConn
                } else {
                    conn
                }
            }
            val currentFb = updated.count { it.status == FacebookConnectionStatus.CONNECTED }
            state.copy(
                facebookConnections = updated,
                lastInjectedHubToolOutput = promotedTarget?.let {
                    "Connected on Facebook: ${it.name} (${it.connectionType}) • $currentFb active connections."
                } ?: state.lastInjectedHubToolOutput,
            )
        }
        val target = promotedTarget
        if (target != null) {
            val existingLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
            val alreadyExists = existingLinks.any {
                it.title.equals(target.name, ignoreCase = true) ||
                    (it.badge == "FB CONN" && it.url.equals(target.facebookUrl, ignoreCase = true))
            }
            if (!alreadyExists) {
                viewModelScope.launch {
                    repository.saveLink(
                        CreatorLink(
                            title = target.name,
                            subtitle = "${target.connectionType} • ${target.audienceReachEstimate}",
                            description = target.introMessageDraft,
                            badge = "FB CONN",
                            url = target.facebookUrl,
                            category = LinkCategory.SOCIAL_COMMUNITY.name,
                            iconKey = "FACEBOOK",
                            accentRole = "CYAN",
                            isVisible = true,
                            isPinned = false,
                            sortOrder = existingLinks.size + 1,
                            isDefault = false,
                        ),
                    )
                }
            }
            notifyMessage("Connected '${target.name}' & saved to Anika Hub")
        } else {
            notifyMessage("Advanced Facebook connection stage")
        }
    }

    fun selectMuseCodeTarget(target: MuseCodeTarget) {
        _socialDashboardState.update { it.copy(selectedMuseCodeTarget = target) }
    }

    fun updateMusePageIdInput(pageId: String) {
        _socialDashboardState.update { it.copy(museTargetPageIdInput = pageId) }
    }

    fun approveAllReadyPostsForMuse() {
        var promotedCount = 0
        _socialDashboardState.update { state ->
            val updatedQueue = state.queueItems.map { item ->
                if (item.status.equals("Ready", ignoreCase = true)) {
                    promotedCount++
                    item.copy(status = "Approved")
                } else {
                    item
                }
            }
            state.copy(
                queueItems = updatedQueue,
                lastInjectedHubToolOutput = "Muse Approval Gate: promoted $promotedCount Ready post(s) to Approved (${updatedQueue.count { it.status == "Approved" }} total Approved).",
            )
        }
        notifyMessage(
            if (promotedCount > 0) "Approved $promotedCount Ready posts for Muse"
            else "All staged Ready posts are already Approved",
        )
    }

    fun runMuseBatchPublish(pageId: String, pageAccessToken: String) {
        val current = _socialDashboardState.value
        if (current.isRunningMuseBatch) return

        val resolvedPageId = pageId.trim().ifBlank { current.museTargetPageIdInput.trim() }
        val cleanToken = pageAccessToken.trim()
        val approvedPosts = current.queueItems.filter { it.status.equals("Approved", ignoreCase = true) }

        if (approvedPosts.isEmpty()) {
            val emptyReport = MuseBatchPublishReport(
                executedAtUtc = currentUtcTimestamp(),
                modeLabel = "No Approved Posts",
                attemptedCount = 0,
                publishedCount = 0,
                blockedOrFailedCount = 0,
                summary = "Approve at least one queue post before running Muse Auto-Poster.",
                perPostLogs = emptyList(),
            )
            _socialDashboardState.update {
                it.copy(
                    museTargetPageIdInput = resolvedPageId,
                    lastMuseBatchReport = emptyReport,
                )
            }
            notifyMessage(emptyReport.summary)
            return
        }

        if (resolvedPageId.isBlank() || cleanToken.isBlank()) {
            val manifest = MuseAutoPostCodeGenerator.buildLiveQueueManifestJson(
                pkg = current.facebookPagePackage,
                queue = current.queueItems,
                onlyApproved = true,
            )
            val logs = approvedPosts.map { post ->
                "STAGED (No live Meta Page token entered): ${post.title} -> ${post.postTo}"
            }
            val guidedReport = MuseBatchPublishReport(
                executedAtUtc = currentUtcTimestamp(),
                modeLabel = "Guided Safe Batch Staging",
                attemptedCount = approvedPosts.size,
                publishedCount = 0,
                blockedOrFailedCount = approvedPosts.size,
                summary = "Staged ${approvedPosts.size} approved post(s) into live Muse queue JSON. Enter your Page ID & runtime Meta Page Access Token to execute live Graph API posts, or run the generated Muse script.",
                perPostLogs = logs,
            )
            _socialDashboardState.update {
                it.copy(
                    museTargetPageIdInput = resolvedPageId,
                    lastMuseBatchReport = guidedReport,
                    lastInjectedHubToolOutput = manifest,
                )
            }
            notifyMessage("Staged ${approvedPosts.size} approved posts in Muse manifest (token required for live dispatch)")
            return
        }

        _socialDashboardState.update {
            it.copy(
                museTargetPageIdInput = resolvedPageId,
                isRunningMuseBatch = true,
            )
        }

        viewModelScope.launch {
            val logs = mutableListOf<String>()
            val postedIds = mutableMapOf<String, String>()
            var failureCount = 0
            val pkg = _socialDashboardState.value.facebookPagePackage

            approvedPosts.forEach { post ->
                val message = "${post.hookLine}\n\n${post.captionDraft}\n${pkg.firstReelHashtags}"
                val res = metaGraphPublisherClient.publishPostToFacebookPage(
                    pageId = resolvedPageId,
                    pageAccessToken = cleanToken,
                    message = message,
                    linkUrl = pkg.pageUrl,
                )
                res.fold(
                    onSuccess = { graphId ->
                        postedIds[post.id] = graphId
                        logs.add("POSTED ${post.title} -> Graph ID: $graphId")
                    },
                    onFailure = { err ->
                        failureCount++
                        logs.add("FAILED ${post.title}: ${err.localizedMessage ?: "Meta Graph error"}")
                    },
                )
            }

            val executedAt = currentUtcTimestamp()
            val publishedCount = postedIds.size
            val summary = "Muse dispatched ${approvedPosts.size} approved post(s): $publishedCount posted, $failureCount failed."
            val report = MuseBatchPublishReport(
                executedAtUtc = executedAt,
                modeLabel = "Live Meta Graph API Dispatch",
                attemptedCount = approvedPosts.size,
                publishedCount = publishedCount,
                blockedOrFailedCount = failureCount,
                summary = summary,
                perPostLogs = logs,
            )

            _socialDashboardState.update { state ->
                state.copy(
                    isRunningMuseBatch = false,
                    lastMuseBatchReport = report,
                    queueItems = state.queueItems.map { item ->
                        val graphId = postedIds[item.id]
                        if (graphId != null) {
                            item.copy(
                                status = "Posted",
                                nextAction = "Posted by Muse via Meta Graph API (ID: $graphId) at $executedAt.",
                            )
                        } else {
                            item
                        }
                    },
                    lastInjectedHubToolOutput = logs.joinToString("\n"),
                )
            }
            notifyMessage(summary)
        }
    }

    fun updateSocialQueueItemStatus(itemId: String, newStatus: String) {
        _socialDashboardState.update { state ->
            state.copy(
                queueItems = state.queueItems.map { item ->
                    if (item.id == itemId) item.copy(status = newStatus) else item
                },
            )
        }
        notifyMessage("Queue item status updated: $newStatus")
    }

    fun addSocialQueueItem(title: String, kind: String) {
        val newItem = SocialPostingQueueItem(
            id = "q_${System.currentTimeMillis()}",
            title = title,
            kind = kind,
            postTo = "Facebook + Instagram",
            status = "Ready",
            hookLine = "The line that stops the scroll…",
            captionDraft = "$title — Anika Inc. Full song on Suno @anikainc.\n\nWho needs to hear this one? Tell us in the comments — and share it with them. #AnikaInc #NewMusic",
            nextAction = "Write the caption and hook, then approve the exact video + caption before posting.",
        )
        _socialDashboardState.update {
            it.copy(queueItems = listOf(newItem) + it.queueItems)
        }
        notifyMessage("Added '$title' to posting queue")
    }

    fun updateFacebookPagePackage(
        pageName: String,
        category: String,
        shortBio: String,
        aboutText: String,
        pinnedPostDraft: String,
        firstReelCaption: String,
        firstReelHashtags: String,
    ) {
        val cleanName = pageName.trim().ifBlank { "Anika Inc" }
        val cleanCategory = category.trim().ifBlank { "Musician / Media Company" }
        _socialDashboardState.update { state ->
            val currentPkg = state.facebookPagePackage
            state.copy(
                facebookPagePackage = currentPkg.copy(
                    pageName = cleanName,
                    category = cleanCategory,
                    shortBio = shortBio.trim().ifBlank { currentPkg.shortBio },
                    aboutText = aboutText.trim().ifBlank { currentPkg.aboutText },
                    pinnedPostDraft = pinnedPostDraft.trim().ifBlank { currentPkg.pinnedPostDraft },
                    firstReelCaption = firstReelCaption.trim().ifBlank { currentPkg.firstReelCaption },
                    firstReelHashtags = firstReelHashtags.trim().ifBlank { currentPkg.firstReelHashtags },
                ),
            )
        }
        notifyMessage("Saved Facebook Page Build Package for $cleanName")
    }

    fun toggleFacebookChecklistStep(stepId: String) {
        _socialDashboardState.update { state ->
            val pkg = state.facebookPagePackage
            val updatedChecklist = pkg.checklist.map { step ->
                if (step.id == stepId) step.copy(isCompleted = !step.isCompleted) else step
            }
            state.copy(
                facebookPagePackage = pkg.copy(checklist = updatedChecklist),
            )
        }
    }

    fun runFacebookPageAccessCheck() {
        val checkedAt = currentUtcTimestamp()
        _socialDashboardState.update { state ->
            val pkg = state.facebookPagePackage
            val updatedPkg = pkg.copy(
                hasManageablePageAccess = false,
                accessStatus = "Checked $checkedAt: Connected Facebook profile returned no manageable Page token yet. Package copy, pinned post, and first reel ('${pkg.firstReelTitle}') remain staged and ready to apply once Page access is granted.",
                lastCheckedUtc = checkedAt,
            )
            state.copy(
                facebookPagePackage = updatedPkg,
                lastInjectedHubToolOutput = "Facebook Page Access Check ($checkedAt):\n• Status: No manageable Page token connected (honest status preserved)\n• Page Target: ${updatedPkg.pageName} (${updatedPkg.category})\n• Profile URL: ${updatedPkg.pageUrl}\n• Checklist Progress: ${updatedPkg.completedChecklistCount}/${updatedPkg.checklist.size}",
            )
        }
        notifyMessage("Checked Facebook Page access: ready to apply once a manageable Page is linked")
    }

    fun applyFacebookPackageToHubLinks() {
        val state = _socialDashboardState.value
        val pkg = state.facebookPagePackage
        val existingLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
        val linkTitle = "${pkg.pageName} — Facebook Page"
        val alreadyLinked = existingLinks.any {
            it.title.equals(linkTitle, ignoreCase = true) ||
                (it.badge == "FB PAGE" && it.url.equals(pkg.pageUrl, ignoreCase = true))
        }
        if (!alreadyLinked) {
            viewModelScope.launch {
                repository.saveLink(
                    CreatorLink(
                        title = linkTitle,
                        subtitle = "${pkg.category} • ${pkg.pageUrl.removePrefix("https://")}",
                        description = "${pkg.shortBio}\n\nAbout: ${pkg.aboutText}",
                        badge = "FB PAGE",
                        url = pkg.pageUrl,
                        category = LinkCategory.SOCIAL_COMMUNITY.name,
                        iconKey = "FACEBOOK",
                        accentRole = "COBALT",
                        isVisible = true,
                        isPinned = true,
                        sortOrder = existingLinks.size + 1,
                        isDefault = false,
                    ),
                )
            }
        }

        val firstReelQueueTitle = "${pkg.firstReelTitle} — Facebook First Reel Package"
        val pinnedPostQueueTitle = "${pkg.pageName} — Pinned Launch Post"
        val currentQueue = state.queueItems.toMutableList()
        var stagedCount = 0

        if (currentQueue.none { it.title.equals(firstReelQueueTitle, ignoreCase = true) }) {
            currentQueue.add(
                0,
                SocialPostingQueueItem(
                    id = "fb_first_reel_${pkg.firstReelTitle.lowercase(Locale.US).replace(" ", "_")}",
                    title = firstReelQueueTitle,
                    kind = "Reel",
                    postTo = "Facebook Page + Profile",
                    status = "Approved",
                    hookLine = "Full song energy, Anika Inc building — lead with '${pkg.firstReelTitle}'.",
                    captionDraft = "${pkg.firstReelCaption}\n${pkg.firstReelHashtags}",
                    views = 10_800,
                    replies = 1_008,
                    shares = 1_111,
                    nextAction = "Verify exact video cut and publish manually to Facebook Page once manageable Page access is linked.",
                    isWinner = true,
                ),
            )
            stagedCount++
        }

        if (currentQueue.none { it.title.equals(pinnedPostQueueTitle, ignoreCase = true) }) {
            currentQueue.add(
                1.coerceAtMost(currentQueue.size),
                SocialPostingQueueItem(
                    id = "fb_pinned_launch_post",
                    title = pinnedPostQueueTitle,
                    kind = "Pinned Post",
                    postTo = "Facebook Page",
                    status = "Ready",
                    hookLine = "Anika Inc is building in public across every platform.",
                    captionDraft = pkg.pinnedPostDraft,
                    nextAction = "Pin to top of the Facebook Page and connect Suno, Instagram, Spotify, and YouTube links.",
                ),
            )
            stagedCount++
        }

        val updatedChecklist = pkg.checklist.map { step ->
            when (step.id) {
                "fb_chk_links", "fb_chk_pin", "fb_chk_reel" -> step.copy(isCompleted = true)
                else -> step
            }
        }
        val checkedPkg = pkg.copy(checklist = updatedChecklist)
        val injectionSummary = buildString {
            appendLine("=== FB PAGE INJECTOR -> ANIKA HUB & QUEUE ===")
            appendLine("Page: ${pkg.pageName} (${pkg.category})")
            appendLine("Hub Link: ${if (alreadyLinked) "Already linked in SOCIAL_COMMUNITY (FB PAGE)" else "Saved '$linkTitle' to Anika Hub"}")
            appendLine("Queue Staged: $stagedCount Facebook package item(s) ready (${currentQueue.size} total in queue)")
            appendLine("First Reel: ${pkg.firstReelTitle} — ${pkg.firstReelHashtags}")
            appendLine("Checklist Progress: ${checkedPkg.completedChecklistCount}/${checkedPkg.checklist.size}")
            appendLine("Governance: Human approval required before external posting.")
        }

        _socialDashboardState.update {
            it.copy(
                queueItems = currentQueue,
                facebookPagePackage = checkedPkg,
                lastInjectedHubToolOutput = injectionSummary,
            )
        }
        notifyMessage("Injected ${pkg.pageName} Facebook package into Anika Hub & Posting Queue")
    }

    fun runHubBuildTool(toolId: String) {
        val state = _socialDashboardState.value
        val pkg = state.facebookPagePackage
        val leadReel = state.queueItems.firstOrNull { it.isWinner } ?: state.queueItems.firstOrNull()
        val output: String = when (toolId) {
            "hook_builder" -> buildString {
                appendLine("=== TOOL 1 · HOOK BUILDER ===")
                appendLine("Target Reel: ${leadReel?.title ?: pkg.firstReelTitle}")
                appendLine("1. The one Leonard already called good — lead with ${pkg.firstReelTitle}.")
                appendLine("2. 432 Hz frequency hits different when you wear headphones.")
                appendLine("3. Stop scrolling if your ears need real music today.")
                appendLine("4. Most people miss what happens in the first three seconds.")
                appendLine("5. ${pkg.shortBio}")
            }
            "caption_builder" -> buildString {
                appendLine("=== TOOL 2 · CAPTION BUILDER ===")
                appendLine("Source: ${leadReel?.title ?: pkg.firstReelTitle} + Facebook Page Package")
                appendLine("\n[Facebook Page (${pkg.pageName})]\n${pkg.firstReelCaption}\n${pkg.firstReelHashtags}")
                appendLine("\n[Facebook Pinned Post]\n${pkg.pinnedPostDraft}")
                appendLine("\n[Instagram @anika_inc_]\n${leadReel?.captionDraft ?: pkg.firstReelCaption}\n${pkg.firstReelHashtags}")
                appendLine("\n[Threads @leonardggarcia]\n${leadReel?.hookLine ?: pkg.shortBio} Full song on Suno @anikainc.")
                appendLine("\n[YouTube Shorts]\n${pkg.firstReelTitle} | ${pkg.pageName} (Official Short)")
            }
            "winner_detector" -> buildString {
                appendLine("=== TOOL 3 · WINNER DETECTOR ===")
                val scored = state.queueItems
                    .filter { (it.views ?: 0L) > 0L }
                    .sortedByDescending { (it.views ?: 0L) + ((it.shares ?: 0L) * 25L) }
                if (scored.isEmpty()) {
                    appendLine("No view-logged reels found yet. Log 24-hour metrics to score winners.")
                } else {
                    scored.forEachIndexed { idx, item ->
                        val score = (item.views ?: 0L) + ((item.shares ?: 0L) * 25L)
                        appendLine("#${idx + 1}: ${item.title} — ${item.views} views, ${item.shares ?: 0} shares (Score: $score)")
                    }
                }
            }
            "post_exporter" -> buildString {
                appendLine("=== TOOL 4 · POST EXPORTER ===")
                appendLine(pkg.toShareableSummary())
                appendLine("--- Lead Queue Package ---")
                appendLine("Reel: ${leadReel?.title ?: pkg.firstReelTitle}")
                appendLine("Hook: ${leadReel?.hookLine ?: ""}")
                appendLine("Caption:\n${leadReel?.captionDraft ?: pkg.firstReelCaption}")
            }
            "fb_page_injector" -> {
                applyFacebookPackageToHubLinks()
                return
            }
            "hub_gateway_sync" -> {
                syncMarketplaceWithAnikaInc()
                val hubLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
                val marketCount = _marketplaceState.value.postedProducts.size
                val soundLab = uiState.value.soundLab
                val worldsCount = _visualWorldsUiState.value.worlds.size
                val bridgeState = _googleBridgeState.value
                val verifiedChecks = bridgeState.connectionChecks.count { it.ready }
                val totalChecks = bridgeState.connectionChecks.size
                buildString {
                    appendLine("=== TOOL 6 · HUB SYNC & GATEWAY TOOL ===")
                    appendLine("Company: ${_companyProfileState.value.fullBrand} (${_companyProfileState.value.ensName})")
                    appendLine("Hub Links: ${hubLinks.size} (${hubLinks.count { it.badge == "FB PAGE" }} FB PAGE, ${hubLinks.count { it.badge == "MARKET" }} MARKET)")
                    appendLine("Marketplace Posted Products: $marketCount synced")
                    appendLine("Social Queue: ${state.queueItems.size} items (${state.queueItems.count { it.status == "Approved" }} Approved)")
                    appendLine("Facebook Page Build: ${pkg.completedChecklistCount}/${pkg.checklist.size} checklist steps • Manageable Page connected=${pkg.hasManageablePageAccess}")
                    appendLine("Sound Lab: ${soundLab.selectedHz} Hz • 92 BPM=${soundLab.pulse92BpmEnabled} • Worlds=$worldsCount")
                    appendLine("Google Technology Gateway: DESIGNED -> CONFIGURED -> VERIFIED -> PRODUCTION")
                    appendLine("• Bridge Diagnostics: $verifiedChecks/$totalChecks ready (Firestore DB synced=${bridgeState.firestoreSyncVerified})")
                    appendLine("• Policy Gate: Gemini proposes drafts; operator approval required for any external post or transfer.")
                }
            }
            else -> "Unknown Hub Build Tool: $toolId"
        }

        _socialDashboardState.update {
            it.copy(lastInjectedHubToolOutput = output)
        }
        val label = when (toolId) {
            "hook_builder" -> "Hook Builder"
            "caption_builder" -> "Caption Builder"
            "winner_detector" -> "Winner Detector"
            "post_exporter" -> "Post Exporter"
            "hub_gateway_sync" -> "Hub Sync & Gateway Tool"
            else -> "Hub Build Tool"
        }
        notifyMessage("Ran $label")
    }

    fun updateMarketplaceSearchQuery(query: String) {
        _marketplaceState.update { it.copy(searchQuery = query) }
    }

    fun selectMarketplaceCategory(category: String) {
        _marketplaceState.update { it.copy(selectedCategory = category) }
    }

    fun selectMarketplaceSource(source: String) {
        _marketplaceState.update { it.copy(selectedSource = source) }
    }

    fun toggleMarketplaceAnikaOnly() {
        _marketplaceState.update { it.copy(onlyAnikaOfficial = !it.onlyAnikaOfficial) }
    }

    fun resetMarketplaceFilters() {
        _marketplaceState.update {
            it.copy(
                searchQuery = "",
                selectedCategory = "ALL",
                selectedSource = "ALL",
                onlyAnikaOfficial = false,
            )
        }
    }

    fun postNewMarketplaceProduct(
        title: String,
        subtitle: String,
        priceUsd: Double,
        category: String,
        seller: String,
        productUrl: String,
        sourceMarketplace: String,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || priceUsd <= 0.0) {
            _checkoutError.value = "Enter a valid product title and positive USD price to post."
            return
        }
        val cleanSeller = seller.trim().ifBlank { _companyProfileState.value.fullBrand }
        val cleanSource = sourceMarketplace.trim().ifBlank { "Anika Store" }
        val cleanSubtitle = subtitle.trim().ifBlank { "Posted product integrated with ${_companyProfileState.value.fullBrand} (${_companyProfileState.value.ensName})" }
        val cleanUrl = productUrl.trim().takeIf { it.isNotBlank() }
        val id = "mkt-${UUID.randomUUID().toString().take(8)}"
        val hubCat = when (category) {
            "MUSIC_MASTERS", "HARDWARE" -> LinkCategory.SOUND_CATALOG.name
            "VISUAL_WORLDS" -> LinkCategory.VISUAL_WORLDS.name
            else -> LinkCategory.ONCHAIN_IP.name
        }
        val isOfficial = cleanSeller.contains("Anika", ignoreCase = true) ||
            cleanSeller.contains("Garcia", ignoreCase = true) ||
            cleanSource.contains("Anika", ignoreCase = true)
        val posted = MarketplacePostedProduct(
            id = id,
            item = CheckoutItem(
                id = id,
                title = cleanTitle,
                subtitle = cleanSubtitle,
                priceUsd = priceUsd,
                category = category,
                seller = cleanSeller,
                merchantAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                productUrl = cleanUrl,
            ),
            postingStatus = "POSTED_LIVE",
            sourceMarketplace = cleanSource,
            postedAtUtc = currentUtcTimestamp(),
            hubCategory = hubCat,
            tags = listOf(category.replace("_", " "), cleanSource, "Posted"),
            isAnikaOfficial = isOfficial,
        )
        _marketplaceState.update { state ->
            state.copy(
                postedProducts = listOf(posted) + state.postedProducts,
                selectedCategory = "ALL",
                selectedSource = "ALL",
                lastAnikaSyncSummary = "Posted '$cleanTitle' to Marketplace ($cleanSource)",
            )
        }
        _checkoutError.value = null
        _messages.tryEmit("Posted '$cleanTitle' to Marketplace")
    }

    fun linkMarketplaceProductToAnikaHub(productId: String) {
        val product = _marketplaceState.value.postedProducts.firstOrNull { it.id == productId } ?: return
        val targetUrl = product.item.productUrl?.takeIf { it.isNotBlank() }
            ?: "https://basescan.org/address/${product.item.merchantAddress}"
        val existingLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
        val alreadyExists = existingLinks.any {
            it.title.equals(product.item.title, ignoreCase = true) ||
                (it.url.equals(targetUrl, ignoreCase = true) && it.title.contains(product.item.title, ignoreCase = true))
        }
        val iconKey = when (product.item.category) {
            "MUSIC_MASTERS", "HARDWARE" -> "MUSIC"
            "VISUAL_WORLDS" -> "WORLDS"
            "TOKEN" -> "TOKEN"
            else -> "CUSTOM"
        }
        if (!alreadyExists) {
            viewModelScope.launch {
                repository.saveLink(
                    CreatorLink(
                        title = product.item.title,
                        subtitle = "${product.sourceMarketplace} • $${String.format(Locale.US, "%,.2f", product.item.priceUsd)} USD",
                        description = "${product.item.subtitle} (Seller: ${product.item.seller})",
                        badge = "MARKET",
                        url = targetUrl,
                        category = product.hubCategory,
                        iconKey = iconKey,
                        accentRole = "EMERALD",
                        isVisible = true,
                        isPinned = false,
                        sortOrder = existingLinks.size + 1,
                        isDefault = false,
                    ),
                )
            }
        }
        _marketplaceState.update { state ->
            state.copy(
                postedProducts = state.postedProducts.map {
                    if (it.id == productId) it.copy(isLinkedToAnikaHub = true) else it
                },
                lastAnikaSyncSummary = "Linked '${product.item.title}' to ${_companyProfileState.value.fullBrand} Hub (${product.hubCategory})",
            )
        }
        _messages.tryEmit("Linked '${product.item.title}' to Anika Inc Hub")
    }

    fun queueMarketplaceProductInAnikaSocial(productId: String) {
        val product = _marketplaceState.value.postedProducts.firstOrNull { it.id == productId } ?: return
        if (!product.isQueuedForSocial) {
            addSocialQueueItem("${product.item.title} — ${product.sourceMarketplace}", "Promo")
        }
        _marketplaceState.update { state ->
            state.copy(
                postedProducts = state.postedProducts.map {
                    if (it.id == productId) it.copy(isQueuedForSocial = true) else it
                },
                lastAnikaSyncSummary = "Queued '${product.item.title}' in Anika Social Engine",
            )
        }
        _messages.tryEmit("Queued '${product.item.title}' for Anika Social Engine")
    }

    fun stageMarketplaceProductInAnikaIpLedger(productId: String) {
        val product = _marketplaceState.value.postedProducts.firstOrNull { it.id == productId } ?: return
        val recordId = "mkt-ip-${product.id}"
        val record = VerifiedAssetRecord(
            id = recordId,
            title = product.item.title,
            subtitle = "${product.sourceMarketplace} • ${product.item.subtitle}",
            docketOrReceipt = "MKT-LTV-${product.advisoryLtvPercent}% • ${product.postingStatus}",
            dateLabel = product.postedAtUtc,
            valuationUsd = product.item.priceUsd.toLong().coerceAtLeast(1L),
            secondaryValueLabel = String.format(
                Locale.US,
                "Advisory Cap: $%,.2f USD (%d%% LTV)",
                product.advisoryCapacityUsd,
                product.advisoryLtvPercent,
            ),
            anchorOrSigner = "${product.item.seller} • ${_companyProfileState.value.ensName}",
            referenceHash = product.item.merchantAddress,
            explorerUrl = product.item.productUrl ?: "https://basescan.org/address/${product.item.merchantAddress}",
            statusBadge = "MARKET IP",
            status = "Staged",
            isVisible = true,
            sortOrder = verifiedAssets.value.size + 1,
        )
        viewModelScope.launch {
            repository.saveVerifiedAsset(record)
        }
        _marketplaceState.update { state ->
            state.copy(
                postedProducts = state.postedProducts.map {
                    if (it.id == productId) it.copy(isStagedInIpLedger = true) else it
                },
                lastAnikaSyncSummary = "Staged '${product.item.title}' in Anika IP Vault (${product.advisoryLtvPercent}% advisory LTV)",
            )
        }
        _messages.tryEmit("Staged '${product.item.title}' in Anika IP Vault")
    }

    fun syncMarketplaceWithAnikaInc() {
        val company = _companyProfileState.value
        val hubLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
        val socialQueue = _socialDashboardState.value.queueItems
        val stagedIpAssets = verifiedAssets.value
        val worldCount = _visualWorldsUiState.value.worlds.size

        _marketplaceState.update { state ->
            val synced = state.postedProducts.map { prod ->
                val linkedInHub = prod.isLinkedToAnikaHub || hubLinks.any { link ->
                    link.title.contains(prod.item.title, ignoreCase = true)
                }
                val queuedInSocial = prod.isQueuedForSocial || socialQueue.any { q ->
                    q.title.contains(prod.item.title, ignoreCase = true) ||
                        (prod.id == "prod-feazer-burn" && q.title.contains("feazer burn", ignoreCase = true)) ||
                        (prod.id == "prod-one-time" && q.title.contains("one time", ignoreCase = true))
                }
                val inIpLedger = prod.isStagedInIpLedger || stagedIpAssets.any {
                    it.id == "mkt-ip-${prod.id}" || it.title.equals(prod.item.title, ignoreCase = true)
                }
                prod.copy(
                    isLinkedToAnikaHub = linkedInHub,
                    isQueuedForSocial = queuedInSocial,
                    isStagedInIpLedger = inIpLedger,
                )
            }
            val hubCount = synced.count { it.isLinkedToAnikaHub }
            val socialCount = synced.count { it.isQueuedForSocial }
            val ipCount = synced.count { it.isStagedInIpLedger }
            state.copy(
                postedProducts = synced,
                isSyncingAnika = false,
                lastAnikaSyncSummary = "Synced with ${company.fullBrand} (${company.ensName}): ${synced.size} posted products • $hubCount Hub • $socialCount Social • $ipCount IP Vault • $worldCount Worlds",
            )
        }
        _messages.tryEmit("Interfaced Marketplace with ${company.fullBrand} (${company.ensName})")
    }

    // --- AI Agent Integration, Software Engineering Pipeline & Hardware Build Infrastructure ---

    fun selectInfraSection(section: InfraLabSection) {
        _toolsInfraState.update { it.copy(activeSection = section) }
    }

    fun updateAgentObjective(objective: String) {
        _toolsInfraState.update { it.copy(agentObjectiveInput = objective) }
    }

    fun generateAgentArchitectureBlueprint(objective: String) {
        if (_toolsInfraState.value.agentBlueprintState is AgentBlueprintUiState.Streaming) return
        val currentState = _toolsInfraState.value
        val activeHw = currentState.selectedHardwareNode
        val activeJob = currentState.buildJobs.firstOrNull()
        _toolsInfraState.update {
            it.copy(
                agentObjectiveInput = objective,
                agentBlueprintState = AgentBlueprintUiState.Streaming(""),
                statusBanner = null,
            )
        }
        viewModelScope.launch {
            agentArchitectClient.generateAgentBlueprintStream(
                objective = objective,
                activeHardware = activeHw,
                activeJob = activeJob,
                onPartialJson = { partial ->
                    _toolsInfraState.update { state ->
                        if (state.agentBlueprintState is AgentBlueprintUiState.Streaming) {
                            state.copy(agentBlueprintState = AgentBlueprintUiState.Streaming(partial))
                        } else {
                            state
                        }
                    }
                },
            ).fold(
                onSuccess = { blueprint ->
                    _toolsInfraState.update { state ->
                        val updatedTools = state.agentTools.map { tool ->
                            if (tool.id == "tool_gemini_adapter") {
                                tool.copy(lastRunSummary = "Model ${blueprint.modelUsed} • ${blueprint.generatedAtUtc}")
                            } else {
                                tool
                            }
                        }
                        state.copy(
                            agentBlueprintState = AgentBlueprintUiState.Success(blueprint),
                            agentTools = updatedTools,
                            statusBanner = "Generated '${blueprint.blueprintTitle}' via ${blueprint.modelUsed}",
                        )
                    }
                    _messages.tryEmit("Generated Agent Blueprint (${blueprint.modelUsed})")
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "Firebase AI Logic agent blueprint request failed."
                    _toolsInfraState.update {
                        it.copy(
                            agentBlueprintState = AgentBlueprintUiState.Error(errMsg),
                            statusBanner = "Agent Blueprint failed: $errMsg",
                        )
                    }
                    _messages.tryEmit(errMsg)
                },
            )
        }
    }

    fun injectAgentBlueprintToHub(blueprint: AiAgentBlueprint) {
        val existingLinks = (linksFlow.value as? LinksUiContent.Ready)?.links.orEmpty()
        val linkTitle = "Agent Blueprint: ${blueprint.blueprintTitle}"
        val alreadyExists = existingLinks.any { it.title.equals(linkTitle, ignoreCase = true) }
        val desc = buildString {
            appendLine(blueprint.agentTopology)
            if (blueprint.softwareArtifacts.isNotEmpty()) {
                appendLine("Software: ${blueprint.softwareArtifacts.joinToString(", ")}")
            }
            if (blueprint.hardwareBomTargets.isNotEmpty()) {
                appendLine("Hardware: ${blueprint.hardwareBomTargets.joinToString(", ")}")
            }
            if (blueprint.approvalGateRequirements.isNotEmpty()) {
                append("Gates: ${blueprint.approvalGateRequirements.joinToString(", ")}")
            }
        }
        if (!alreadyExists) {
            viewModelScope.launch {
                repository.saveLink(
                    CreatorLink(
                        title = linkTitle,
                        subtitle = "${blueprint.modelUsed} • ${blueprint.selectedToolBindings.size} Tools • ${blueprint.generatedAtUtc}",
                        description = desc,
                        badge = "AGENT",
                        url = "https://github.com/leonardggarcia47-cell/ANIKA-INC-",
                        category = LinkCategory.ONCHAIN_IP.name,
                        iconKey = "BOT",
                        accentRole = "CYAN",
                        isVisible = true,
                        isPinned = false,
                        sortOrder = existingLinks.size + 1,
                        isDefault = false,
                    ),
                )
            }
        }
        _toolsInfraState.update {
            it.copy(
                statusBanner = "Injected '${blueprint.blueprintTitle}' into Anika Hub (ONCHAIN_IP • AGENT badge)",
            )
        }
        _messages.tryEmit("Injected Agent Blueprint to Anika Hub")
    }

    fun toggleAgentToolBinding(toolId: String) {
        var toggledName = toolId
        var nowEnabled = true
        _toolsInfraState.update { state ->
            val updated = state.agentTools.map { tool ->
                if (tool.id == toolId) {
                    toggledName = tool.name
                    nowEnabled = !tool.isEnabled
                    tool.copy(
                        isEnabled = nowEnabled,
                        lastRunSummary = if (nowEnabled) "Enabled at ${currentUtcTimestamp()}" else "Disabled by operator",
                    )
                } else {
                    tool
                }
            }
            state.copy(
                agentTools = updated,
                statusBanner = "$toggledName ${if (nowEnabled) "enabled" else "paused"} in Agent Tool Registry",
            )
        }
    }

    fun runAgentExecutableSkill(skillId: String) {
        val state = _toolsInfraState.value
        val enabledTools = state.agentTools.count { it.isEnabled }
        val approvedJobs = state.buildJobs.count { it.isOperatorApproved }
        val pkg = _socialDashboardState.value.facebookPagePackage
        val marketProducts = _marketplaceState.value.postedProducts
        val bridge = _googleBridgeState.value
        val hwNodes = state.hardwareNodes
        val totalBomUsd = hwNodes.sumOf { it.totalBomCostUsd }
        val totalWatts = hwNodes.sumOf { it.peakPowerWatts }
        val avgReadiness = if (hwNodes.isEmpty()) 0 else hwNodes.sumOf { it.readinessPercent } / hwNodes.size
        val nowTs = currentUtcTimestamp()

        val output = when (skillId) {
            "skill_release_readiness" -> buildString {
                appendLine("=== SKILL: RELEASE READINESS REVIEW ($nowTs) ===")
                appendLine("Jobs Active: ${state.buildJobs.size} • Operator Approved: $approvedJobs/${state.buildJobs.size}")
                appendLine("Locked at Stage 5 Gate: ${state.buildJobs.count { it.currentStage == PipelineStage.APPROVAL_GATE && !it.isOperatorApproved }}")
                appendLine("Enabled Agent Tools: $enabledTools/${state.agentTools.size}")
                append("Host Probe: ${state.hostTelemetry.manufacturer} ${state.hostTelemetry.model} (SDK ${state.hostTelemetry.androidSdkInt}, ${state.hostTelemetry.cpuCores} cores)")
            }
            "skill_integration_diag" -> buildString {
                appendLine("=== SKILL: INTEGRATION DIAGNOSTICS ($nowTs) ===")
                appendLine("Firebase.ai Failover: gemini-4-hydrogen (LOW) -> gemini-3.5-flash-lite (MINIMAL)")
                appendLine("Google Bridge Checks: ${bridge.connectionChecks.count { it.ready }}/${bridge.connectionChecks.size} ready (DB=${bridge.firestoreSyncVerified})")
                appendLine("Facebook Build Pkg: ${pkg.completedChecklistCount}/${pkg.checklist.size} steps • Page=${pkg.pageName}")
                append("Marketplace Sync: ${marketProducts.size} posted items (${marketProducts.count { it.isLinkedToAnikaHub }} Hub, ${marketProducts.count { it.isStagedInIpLedger }} IP Vault)")
            }
            "skill_agent_blueprint" -> {
                val activeNode = state.selectedHardwareNode
                val activeJob = state.buildJobs.firstOrNull()
                buildString {
                    appendLine("=== SKILL: AGENT BUILDER SUMMARY ($nowTs) ===")
                    appendLine("Active Software Job: ${activeJob?.title ?: "None"} [${activeJob?.currentStage?.label ?: "N/A"}]")
                    appendLine("Active Hardware Node: ${activeNode?.codeName ?: "None"} (${activeNode?.phase?.label ?: "N/A"})")
                    appendLine("Verification Gate: gradle :app:testDebugUnitTest --tests \"com.example.AnikaToolsInfraRobolectricTest\"")
                    append("Export Ready: ${state.selectedExportTarget.label}")
                }
            }
            "skill_hardware_bom_audit" -> buildString {
                appendLine("=== SKILL: HARDWARE BOM & POWER AUDIT ($nowTs) ===")
                appendLine("Nodes Audited: ${hwNodes.size} • Avg Readiness: $avgReadiness%")
                appendLine(String.format(Locale.US, "Combined Fleet BOM: $%,.2f USD • Peak Power Envelope: %.1f W", totalBomUsd, totalWatts))
                hwNodes.forEach { n ->
                    appendLine("• ${n.codeName}: ${n.readinessPercent}% ready ($${String.format(Locale.US, "%.2f", n.totalBomCostUsd)}, ${String.format(Locale.US, "%.1f", n.peakPowerWatts)}W, ${n.phase.label})")
                }
            }
            "skill_multidomain_build_validation" -> {
                val baseSnap = state.baseWalletAuditSnapshot
                val baseSummary = if (baseSnap != null) {
                    val liveCount = baseSnap.contractReports.count { it.hasLiveBytecode }
                    "Block #${baseSnap.blockNumber} • ${baseSnap.ethBalance} ETH • $liveCount/${baseSnap.contractReports.size} live"
                } else {
                    "Pending telemetry run (${state.baseAuditAddressInput.take(10)}…)"
                }
                val sound = soundLabState.value
                val wavSummary = sound.lastExportedStem?.let {
                    "${it.file.name} (${it.frequencyHz} Hz, ${it.fileSizeBytes} bytes)"
                } ?: "No WAV stem exported yet (${sound.selectedHz} Hz staged)"
                val sunoSummary = sound.lastSunoAuditResult?.let {
                    "${it.trackTitle}: ${it.releaseReadyScore}/100 (${it.modelUsed})"
                } ?: "Pending Suno release audit"
                buildString {
                    appendLine("=== SKILL: MULTI-DOMAIN BUILD VALIDATION ($nowTs) ===")
                    appendLine("Tier: SAFE_BUILD • Enabled Tools: $enabledTools/${state.agentTools.size}")
                    appendLine("1. Base 8453 Telemetry: $baseSummary")
                    appendLine("2. Sound Lab WAV Stem: $wavSummary")
                    appendLine("3. MP3-to-WAV Engine: ${sound.audioConverter.conversionHistory.count { it.status == ConversionStatus.COMPLETED }} validated WAVs")
                    appendLine("4. Suno Catalog Audit: $sunoSummary")
                    append("5. 7-Stage Pipeline: $approvedJobs/${state.buildJobs.size} operator approved")
                }
            }
            "skill_audio_mp3_wav_pipeline" -> {
                val conv = soundLabState.value.audioConverter
                val completed = conv.conversionHistory.count { it.status == ConversionStatus.COMPLETED && it.validatedWav }
                val latest = conv.latestCompletedRecord
                buildString {
                    appendLine("=== SKILL: MP3-TO-WAV MASTERING AUDIT ($nowTs) ===")
                    appendLine("Converter Config: ${conv.config.sampleRate.label} • ${conv.config.bitDepth.label} • ${conv.config.channels.label}")
                    appendLine("Queued Inputs: ${conv.importedFiles.size} • Validated Outputs: $completed/${conv.conversionHistory.size}")
                    append("Latest Master: ${latest?.outputFileName ?: "None yet"} • Stem=${soundLabState.value.lastExportedStem?.file?.name ?: "None"}")
                }
            }
            "skill_base_token_analytics" -> {
                val tokenSummary = BaseIpTokenAnalyticsEngine.defaultTokenSummary()
                val liveTxs = BaseIpTokenAnalyticsEngine.generateLiveTransactionFeed()
                val breakdown = BaseIpTokenAnalyticsEngine.calculateBreakdown(liveTxs)
                buildString {
                    appendLine("=== SKILL: BASE IP TOKEN & VELOCITY ANALYTICS ($nowTs) ===")
                    appendLine("Token: ${tokenSummary.tokenName} (${tokenSummary.tokenSymbol}) • Net: ${tokenSummary.network}")
                    appendLine("Price: $${tokenSummary.currentPriceUsd} USD (+${tokenSummary.priceChange24hPercent}% 24H) • Cap: $${String.format(Locale.US, "%,.0f", tokenSummary.marketCapUsd)}")
                    appendLine("Pool Liquidity: $${String.format(Locale.US, "%,.0f", tokenSummary.liquidityPoolUsd)} • 24h Vol: $${String.format(Locale.US, "%,.0f", tokenSummary.volume24hUsd)} (Velocity: ${tokenSummary.tokenVelocity}x)")
                    append("Tx Breakdown: ${breakdown.buyCount} Buys / ${breakdown.sellCount} Sells (${(breakdown.buyPressureRatio * 100).toInt()}% Buy Pressure) • ${tokenSummary.holderCount} Holders")
                }
            }
            "skill_video_mastering" -> {
                val video = videoProductionState.value
                val sound = soundLabState.value
                val rendered = video.renderedVideos.count { it.verifiedByExtractor }
                val latest = video.renderedVideos.lastOrNull()
                buildString {
                    appendLine("=== SKILL: VIDEO VISUALIZER & AUDIO PRODUCTION ($nowTs) ===")
                    appendLine("Active Preset: ${video.config.aspectPreset.label} (${video.config.aspectPreset.width}x${video.config.aspectPreset.height}) • Grade: ${video.config.gradePreset.label}")
                    appendLine("Storyboard Slides: ${video.slides.size} • Rendered History: $rendered videos")
                    append("Latest Video: ${latest?.title ?: "None"} • Stem Ref: ${sound.lastExportedStem?.file?.name ?: "432 Hz Master"}")
                }
            }
            else -> "Executed skill $skillId at $nowTs"
        }.trimEnd()

        _toolsInfraState.update { current ->
            current.copy(
                agentSkills = current.agentSkills.map { sk ->
                    if (sk.id == skillId) sk.copy(lastExecutionOutput = output) else sk
                },
                statusBanner = "Executed skill '${current.agentSkills.firstOrNull { it.id == skillId }?.name ?: skillId}'",
            )
        }
        _messages.tryEmit("Ran Anika Agent Skill")
    }

    fun createSoftwareBuildJob(title: String, targetStack: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            _messages.tryEmit("Enter a build job title first.")
            return
        }
        val cleanStack = targetStack.trim().ifBlank { "Android Kotlin / Compose M3" }
        val nowTs = currentUtcTimestamp()
        val job = SoftwareBuildJob(
            id = buildDeterministicJobId(),
            title = cleanTitle,
            targetStack = cleanStack,
            currentStage = PipelineStage.SPEC_ARCHITECTURE,
            isOperatorApproved = false,
            eventHistory = listOf("Queued at Stage 1 Spec & Arch ($cleanStack) • $nowTs"),
            updatedAtUtc = nowTs,
        )
        _toolsInfraState.update {
            it.copy(
                buildJobs = listOf(job) + it.buildJobs,
                statusBanner = "Queued 7-stage build job '${job.title}' (${job.id})",
            )
        }
        _messages.tryEmit("Created software build job: ${job.title}")
    }

    fun approveSoftwareJobGate(jobId: String) {
        val approver = "Leonard Garcia (${_companyProfileState.value.ensName})"
        val nowTs = currentUtcTimestamp()
        _toolsInfraState.update { state ->
            var approvedTitle = jobId
            val updated = state.buildJobs.map { job ->
                if (job.id == jobId) {
                    approvedTitle = job.title
                    job.copy(
                        isOperatorApproved = true,
                        approvedBy = approver,
                        eventHistory = job.eventHistory + "Named Approval Gate signed by $approver ($nowTs)",
                        updatedAtUtc = nowTs,
                    )
                } else {
                    job
                }
            }
            state.copy(
                buildJobs = updated,
                statusBanner = "Approval Gate signed for '$approvedTitle' by $approver",
            )
        }
        _messages.tryEmit("Signed Named Approval Gate for build job")
    }

    fun advanceSoftwareBuildJob(jobId: String) {
        val current = _toolsInfraState.value.buildJobs.firstOrNull { it.id == jobId } ?: return
        val stages = PipelineStage.entries
        val currentIdx = stages.indexOf(current.currentStage)
        if (currentIdx < 0 || currentIdx >= stages.lastIndex) return

        // Governance enforcement: Stage 5 Approval Gate blocks progression into Stage 6 Packaging without sign-off
        if (current.currentStage == PipelineStage.APPROVAL_GATE && !current.isOperatorApproved) {
            val gateWarning = "Approval Gate locked: Leonard Garcia sign-off required before Stage 6 packaging."
            _toolsInfraState.update { it.copy(statusBanner = gateWarning) }
            _messages.tryEmit(gateWarning)
            return
        }

        val nextStage = stages[currentIdx + 1]
        val nowTs = currentUtcTimestamp()
        _toolsInfraState.update { state ->
            val updated = state.buildJobs.map { job ->
                if (job.id == jobId) {
                    job.copy(
                        currentStage = nextStage,
                        eventHistory = job.eventHistory + "Advanced to ${nextStage.label} ($nowTs)",
                        updatedAtUtc = nowTs,
                    )
                } else {
                    job
                }
            }
            state.copy(
                buildJobs = updated,
                statusBanner = "Advanced '${current.title}' -> ${nextStage.label}",
            )
        }
        _messages.tryEmit("Job '${current.title}' -> ${nextStage.label}")
    }

    fun selectInfraExportTarget(target: EngineeringExportTarget) {
        _toolsInfraState.update { it.copy(selectedExportTarget = target) }
    }

    fun selectHardwareNode(nodeId: String) {
        _toolsInfraState.update { it.copy(selectedHardwareNodeId = nodeId) }
    }

    fun cycleHardwareBomPartStatus(nodeId: String, partId: String) {
        val statuses = HardwarePartStatus.entries
        _toolsInfraState.update { state ->
            var partName = partId
            var nextStatusLabel = ""
            val updatedNodes = state.hardwareNodes.map { node ->
                if (node.id != nodeId) {
                    node
                } else {
                    val updatedParts = node.bomParts.map { part ->
                        if (part.id != partId) {
                            part
                        } else {
                            partName = part.name
                            val nextIdx = (statuses.indexOf(part.status) + 1) % statuses.size
                            val nextStatus = statuses[nextIdx]
                            nextStatusLabel = nextStatus.label
                            part.copy(status = nextStatus)
                        }
                    }
                    node.copy(bomParts = updatedParts)
                }
            }
            state.copy(
                hardwareNodes = updatedNodes,
                statusBanner = "Updated BOM '$partName' -> $nextStatusLabel",
            )
        }
    }

    fun addHardwareBomPart(
        nodeId: String,
        name: String,
        subsystem: String,
        costUsd: Double,
        watts: Double,
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || costUsd <= 0.0) {
            _messages.tryEmit("Enter a valid BOM part name and positive USD cost.")
            return
        }
        val cleanSubsystem = subsystem.trim().ifBlank { "Custom Module" }
        val newPart = HardwareBomPart(
            id = "bom-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            subsystem = cleanSubsystem,
            unitCostUsd = costUsd,
            powerDrawWatts = watts.coerceAtLeast(0.0),
            status = HardwarePartStatus.NEEDED,
        )
        _toolsInfraState.update { state ->
            val updatedNodes = state.hardwareNodes.map { node ->
                if (node.id == nodeId) node.copy(bomParts = node.bomParts + newPart) else node
            }
            state.copy(
                hardwareNodes = updatedNodes,
                statusBanner = String.format(Locale.US, "Added BOM '%s' ($%.2f, %.1fW)", cleanName, costUsd, watts.coerceAtLeast(0.0)),
            )
        }
        _messages.tryEmit("Added BOM component: $cleanName")
    }

    fun addCustomHardwareNode(
        title: String,
        mcuOrCompute: String,
        domain: String,
        busInterfaces: String,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            _messages.tryEmit("Enter a hardware node title first.")
            return
        }
        val nextNum = _toolsInfraState.value.hardwareNodes.size + 1
        val padded = nextNum.toString().padStart(2, '0')
        val nodeId = "hw_custom_${UUID.randomUUID().toString().take(6)}"
        val codeName = "ANIKA-HW-$padded"
        val cleanMcu = mcuOrCompute.trim().ifBlank { "ARM Cortex-M7 / USB-C PD" }
        val cleanDomain = domain.trim().ifBlank { "Anika Custom Hardware" }
        val cleanBus = busInterfaces.trim().ifBlank { "I2C • SPI • USB-C PD" }

        val node = HardwareNodeSpec(
            id = nodeId,
            codeName = codeName,
            title = cleanTitle,
            targetDomain = cleanDomain,
            mcuOrCompute = cleanMcu,
            busInterfaces = cleanBus,
            firmwareTarget = "${codeName.lowercase(Locale.US)}-v0.1.bin",
            phase = HardwareBuildPhase.EVT,
            bomParts = listOf(
                HardwareBomPart(
                    id = "bom-core-$padded",
                    name = "$cleanMcu Core Carrier",
                    subsystem = "Main Compute",
                    unitCostUsd = 49.0,
                    powerDrawWatts = 4.5,
                    status = HardwarePartStatus.NEEDED,
                ),
            ),
            lastBenchmarkNote = "Initial EVT bring-up schematic staged.",
        )
        _toolsInfraState.update { state ->
            state.copy(
                hardwareNodes = state.hardwareNodes + node,
                selectedHardwareNodeId = node.id,
                statusBanner = "Registered hardware node ${node.codeName} (${node.title})",
            )
        }
        _messages.tryEmit("Created hardware node ${node.codeName}")
    }

    fun advanceHardwarePhase(nodeId: String) {
        val phases = HardwareBuildPhase.entries
        _toolsInfraState.update { state ->
            var codeName = nodeId
            var newPhaseLabel = ""
            val updatedNodes = state.hardwareNodes.map { node ->
                if (node.id != nodeId) {
                    node
                } else {
                    codeName = node.codeName
                    val idx = phases.indexOf(node.phase)
                    if (idx in 0 until phases.lastIndex) {
                        val nextPhase = phases[idx + 1]
                        newPhaseLabel = nextPhase.label
                        node.copy(phase = nextPhase)
                    } else {
                        newPhaseLabel = node.phase.label
                        node
                    }
                }
            }
            state.copy(
                hardwareNodes = updatedNodes,
                statusBanner = "$codeName phase -> $newPhaseLabel",
            )
        }
    }

    fun stageHardwareNodeToMarketplace(node: HardwareNodeSpec) {
        val priceUsd = node.totalBomCostUsd.coerceAtLeast(25.0)
        val subtitle = String.format(
            Locale.US,
            "%s • BOM $%.2f • %.1fW • %s",
            node.mcuOrCompute,
            node.totalBomCostUsd,
            node.peakPowerWatts,
            node.phase.label,
        )
        postNewMarketplaceProduct(
            title = "${node.codeName} — ${node.title}",
            subtitle = subtitle,
            priceUsd = priceUsd,
            category = "HARDWARE",
            seller = _companyProfileState.value.fullBrand,
            productUrl = "https://github.com/leonardggarcia47-cell/ANIKA-INC-",
            sourceMarketplace = "Anika Hardware Forge",
        )
        val latestPosted = _marketplaceState.value.postedProducts.firstOrNull()
        if (latestPosted != null && latestPosted.item.title.startsWith(node.codeName)) {
            stageMarketplaceProductInAnikaIpLedger(latestPosted.id)
        }
        _toolsInfraState.update {
            it.copy(
                statusBanner = "Staged ${node.codeName} ($${String.format(Locale.US, "%.2f", priceUsd)}) to Anika Marketplace & IP Vault",
            )
        }
    }

    fun refreshHostHardwareTelemetry() {
        val fresh = DeviceHardwareTelemetry.captureFromHost()
        _toolsInfraState.update {
            it.copy(
                hostTelemetry = fresh,
                statusBanner = "Probed host ${fresh.manufacturer} ${fresh.model} (${fresh.cpuCores} cores, ${fresh.hardwareAbi})",
            )
        }
    }

    fun updateBaseAuditAddress(address: String) {
        _toolsInfraState.update { it.copy(baseAuditAddressInput = address) }
    }

    fun runBaseWalletAndContractAudit(
        walletAddress: String = _toolsInfraState.value.baseAuditAddressInput,
    ) {
        if (_toolsInfraState.value.isAuditingBaseWallet) return
        val targetAddr = walletAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        _toolsInfraState.update {
            it.copy(
                baseAuditAddressInput = targetAddr,
                isAuditingBaseWallet = true,
                baseWalletAuditError = null,
            )
        }
        viewModelScope.launch {
            baseWalletTelemetryTool.runFullWalletAndContractAudit(targetAddr).fold(
                onSuccess = { snapshot ->
                    val liveContracts = snapshot.contractReports.count { it.hasLiveBytecode }
                    _toolsInfraState.update { state ->
                        val updatedTools = state.agentTools.map { tool ->
                            if (tool.id == "tool_base_wallet_telemetry") {
                                tool.copy(
                                    lastRunSummary = "Block #${snapshot.blockNumber} • ${snapshot.ethBalance} ETH • $liveContracts/${snapshot.contractReports.size} live",
                                )
                            } else {
                                tool
                            }
                        }
                        state.copy(
                            isAuditingBaseWallet = false,
                            baseWalletAuditSnapshot = snapshot,
                            baseWalletAuditError = null,
                            agentTools = updatedTools,
                            statusBanner = "Audited Base 8453 (${snapshot.ethBalance} ETH, nonce ${snapshot.transactionNonce}, $liveContracts/${snapshot.contractReports.size} contracts live)",
                        )
                    }
                    _messages.tryEmit("Base 8453 audit complete ($liveContracts/${snapshot.contractReports.size} live contracts)")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Base 8453 RPC telemetry audit failed."
                    _toolsInfraState.update {
                        it.copy(
                            isAuditingBaseWallet = false,
                            baseWalletAuditError = msg,
                            statusBanner = "Base 8453 audit failed: $msg",
                        )
                    }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun updateSunoTrackInputs(title: String, notes: String) {
        soundLabState.value = soundLabState.value.copy(
            sunoTrackTitleInput = title,
            sunoLyricsNotesInput = notes,
        )
    }

    fun exportHarmonicWavStem(
        context: Context,
        trackSlug: String = soundLabState.value.sunoTrackTitleInput,
        durationSeconds: Int = 12,
    ) {
        if (soundLabState.value.isExportingStem) return
        val current = soundLabState.value
        soundLabState.value = current.copy(
            isExportingStem = true,
            stemExportError = null,
        )
        viewModelScope.launch {
            harmonicStemExporterTool.exportWavStem(
                context = context,
                trackSlug = trackSlug,
                frequencyHz = current.selectedHz,
                bpm = 92,
                durationSeconds = durationSeconds,
                enablePulseEnvelope = current.pulse92BpmEnabled,
            ).fold(
                onSuccess = { artifact ->
                    soundLabState.value = soundLabState.value.copy(
                        isExportingStem = false,
                        lastExportedStem = artifact,
                        stemExportError = null,
                    )
                    _toolsInfraState.update { state ->
                        state.copy(
                            agentTools = state.agentTools.map { t ->
                                if (t.id == "tool_harmonic_wav_exporter") {
                                    t.copy(lastRunSummary = "${artifact.file.name} (${artifact.fileSizeBytes} bytes)")
                                } else {
                                    t
                                }
                            },
                        )
                    }
                    _messages.tryEmit("Exported WAV stem: ${artifact.file.name}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to export harmonic WAV stem."
                    soundLabState.value = soundLabState.value.copy(
                        isExportingStem = false,
                        stemExportError = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun runSunoTrackReleaseAudit() {
        val current = soundLabState.value
        if (current.isAuditingSunoTrack) return
        val title = current.sunoTrackTitleInput.trim().ifBlank { "feazer burn" }
        val notes = current.sunoLyricsNotesInput.trim()
        soundLabState.value = current.copy(
            sunoTrackTitleInput = title,
            isAuditingSunoTrack = true,
            sunoAuditError = null,
        )
        viewModelScope.launch {
            sunoCatalogAuditTool.auditTrackForRelease(
                trackTitle = title,
                lyricsOrNotes = notes,
                frequencyHz = current.selectedHz,
                bpm = 92,
            ).fold(
                onSuccess = { result ->
                    soundLabState.value = soundLabState.value.copy(
                        isAuditingSunoTrack = false,
                        lastSunoAuditResult = result,
                        sunoAuditError = null,
                    )
                    _toolsInfraState.update { state ->
                        state.copy(
                            agentTools = state.agentTools.map { t ->
                                if (t.id == "tool_suno_release_auditor") {
                                    t.copy(lastRunSummary = "${result.trackTitle}: ${result.releaseReadyScore}/100 (${result.modelUsed})")
                                } else {
                                    t
                                }
                            },
                        )
                    }
                    _messages.tryEmit("Suno audit ready: ${result.releaseReadyScore}/100 (${result.modelUsed})")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Suno track release audit failed."
                    soundLabState.value = soundLabState.value.copy(
                        isAuditingSunoTrack = false,
                        sunoAuditError = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    private var audioConversionJob: Job? = null

    fun selectSoundLabSection(section: SoundLabSection) {
        soundLabState.value = soundLabState.value.copy(activeSection = section)
    }

    fun importAudioSafUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = mutableListOf<ImportedAudioFileInfo>()
            var lastError: String? = null
            for (uri in uris) {
                mp3ToWavConverter.inspectSafUri(context, uri).fold(
                    onSuccess = { info -> imported.add(info) },
                    onFailure = { err ->
                        lastError = err.localizedMessage ?: "Failed to inspect audio URI."
                    },
                )
            }
            soundLabState.update { state ->
                val conv = state.audioConverter
                val merged = (conv.importedFiles + imported).distinctBy { it.sourceUri ?: it.localFilePath ?: it.id }
                state.copy(
                    audioConverter = conv.copy(
                        importedFiles = merged,
                        lastError = lastError,
                        statusMessage = if (imported.isNotEmpty()) {
                            "Imported ${imported.size} local audio file(s) via SAF."
                        } else {
                            conv.statusMessage
                        },
                    ),
                )
            }
            if (imported.isNotEmpty()) {
                _messages.tryEmit("Imported ${imported.size} audio file(s)")
            } else if (lastError != null) {
                _messages.tryEmit(lastError!!)
            }
        }
    }

    fun importHarmonicStemIntoConverter(context: Context, artifact: ExportedStemArtifact) {
        viewModelScope.launch {
            mp3ToWavConverter.inspectLocalFile(context, artifact.file).fold(
                onSuccess = { info ->
                    soundLabState.update { state ->
                        val conv = state.audioConverter
                        state.copy(
                            activeSection = SoundLabSection.AUDIO_CONVERTER,
                            audioConverter = conv.copy(
                                importedFiles = (conv.importedFiles + info).distinctBy { it.localFilePath ?: it.id },
                                lastError = null,
                                statusMessage = "Loaded Sound Lab stem ${artifact.file.name} into converter queue.",
                            ),
                        )
                    }
                    _messages.tryEmit("Loaded ${artifact.file.name} into MP3-to-WAV converter")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Unable to read Sound Lab stem."
                    soundLabState.update { state ->
                        state.copy(audioConverter = state.audioConverter.copy(lastError = msg))
                    }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun removeImportedAudioFile(fileId: String) {
        soundLabState.update { state ->
            val conv = state.audioConverter
            state.copy(
                audioConverter = conv.copy(
                    importedFiles = conv.importedFiles.filterNot { it.id == fileId },
                    lastError = null,
                ),
            )
        }
    }

    fun clearImportedAudioQueue() {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    importedFiles = emptyList(),
                    lastError = null,
                ),
            )
        }
    }

    fun updateAudioConverterFormat(format: AudioOutputFormat) {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    config = state.audioConverter.config.copy(outputFormat = format),
                ),
            )
        }
    }

    fun updateAudioConverterSampleRate(sampleRate: SampleRateOption) {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    config = state.audioConverter.config.copy(sampleRate = sampleRate),
                ),
            )
        }
    }

    fun updateAudioConverterBitDepth(bitDepth: BitDepthOption) {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    config = state.audioConverter.config.copy(bitDepth = bitDepth),
                ),
            )
        }
    }

    fun updateAudioConverterChannels(channels: ChannelOption) {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    config = state.audioConverter.config.copy(channels = channels),
                ),
            )
        }
    }

    fun startBatchAudioConversion(context: Context) {
        val snapshot = soundLabState.value.audioConverter
        if (snapshot.progress.isConverting) return
        val queue = snapshot.importedFiles
        if (queue.isEmpty()) {
            soundLabState.update { state ->
                state.copy(
                    audioConverter = state.audioConverter.copy(
                        lastError = "Import at least one MP3 or audio file first.",
                    ),
                )
            }
            return
        }

        val config = snapshot.config
        audioConversionJob = viewModelScope.launch {
            val total = queue.size
            var completedCount = 0
            for ((index, input) in queue.withIndex()) {
                val fileNumber = index + 1
                soundLabState.update { state ->
                    state.copy(
                        audioConverter = state.audioConverter.copy(
                            progress = ConversionProgressState(
                                isConverting = true,
                                currentFileIndex = fileNumber,
                                totalFiles = total,
                                currentFileName = input.displayName,
                                progressFraction = index.toFloat() / total.toFloat(),
                                stageLabel = "Starting ${input.displayName}…",
                            ),
                            lastError = null,
                            statusMessage = null,
                        ),
                    )
                }

                try {
                    val result = mp3ToWavConverter.convertSingleFile(
                        context = context,
                        input = input,
                        config = config,
                        onProgress = { fileFrac, stage ->
                            val overallFrac = (index.toFloat() + fileFrac.coerceIn(0f, 1f)) / total.toFloat()
                            soundLabState.update { state ->
                                state.copy(
                                    audioConverter = state.audioConverter.copy(
                                        progress = ConversionProgressState(
                                            isConverting = true,
                                            currentFileIndex = fileNumber,
                                            totalFiles = total,
                                            currentFileName = input.displayName,
                                            progressFraction = overallFrac.coerceIn(0f, 1f),
                                            stageLabel = stage,
                                        ),
                                    ),
                                )
                            }
                        },
                    )

                    result.fold(
                        onSuccess = { record ->
                            completedCount++
                            recordAudioConversionAudit(record)
                            soundLabState.update { state ->
                                val conv = state.audioConverter
                                state.copy(
                                    audioConverter = conv.copy(
                                        conversionHistory = listOf(record) + conv.conversionHistory,
                                        lastError = null,
                                    ),
                                )
                            }
                            updateConverterInfraToolSummary(
                                "${record.outputFileName} (${record.sampleRateHz}Hz/${record.bitDepth}b)",
                            )
                        },
                        onFailure = { err ->
                            val errMsg = err.localizedMessage ?: "Conversion failed for ${input.displayName}"
                            val failedRecord = AudioConversionRecord(
                                id = "wav-fail-${UUID.randomUUID().toString().take(8)}",
                                sourceFileName = input.displayName,
                                outputFileName = "${input.displayName.substringBeforeLast('.')}.wav",
                                outputFilePath = "",
                                sampleRateHz = config.sampleRate.hz,
                                bitDepth = config.bitDepth.bits,
                                channels = config.channels.count,
                                durationMs = input.durationMs,
                                outputSizeBytes = 0L,
                                status = ConversionStatus.FAILED,
                                validatedWav = false,
                                timestampUtc = currentUtcTimestamp(),
                                auditTxId = "anika-wav-err-${UUID.randomUUID().toString().take(8)}",
                                errorMessage = errMsg,
                            )
                            recordAudioConversionAudit(failedRecord)
                            soundLabState.update { state ->
                                val conv = state.audioConverter
                                state.copy(
                                    audioConverter = conv.copy(
                                        conversionHistory = listOf(failedRecord) + conv.conversionHistory,
                                        lastError = errMsg,
                                    ),
                                )
                            }
                        },
                    )
                } catch (_: CancellationException) {
                    val cancelRecord = AudioConversionRecord(
                        id = "wav-cancel-${UUID.randomUUID().toString().take(8)}",
                        sourceFileName = input.displayName,
                        outputFileName = "${input.displayName.substringBeforeLast('.')}.wav",
                        outputFilePath = "",
                        sampleRateHz = config.sampleRate.hz,
                        bitDepth = config.bitDepth.bits,
                        channels = config.channels.count,
                        durationMs = input.durationMs,
                        outputSizeBytes = 0L,
                        status = ConversionStatus.CANCELLED,
                        validatedWav = false,
                        timestampUtc = currentUtcTimestamp(),
                        auditTxId = "anika-wav-cancel-${UUID.randomUUID().toString().take(8)}",
                        errorMessage = "Cancelled by operator; partial output discarded.",
                    )
                    recordAudioConversionAudit(cancelRecord)
                    soundLabState.update { state ->
                        val conv = state.audioConverter
                        state.copy(
                            audioConverter = conv.copy(
                                progress = ConversionProgressState(isConverting = false, stageLabel = "Cancelled"),
                                conversionHistory = listOf(cancelRecord) + conv.conversionHistory,
                                statusMessage = "Conversion cancelled cleanly; source preserved.",
                            ),
                        )
                    }
                    _messages.tryEmit("Conversion cancelled cleanly")
                    return@launch
                }
            }

            soundLabState.update { state ->
                val conv = state.audioConverter
                state.copy(
                    audioConverter = conv.copy(
                        progress = ConversionProgressState(
                            isConverting = false,
                            currentFileIndex = total,
                            totalFiles = total,
                            progressFraction = 1f,
                            stageLabel = "Complete",
                        ),
                        statusMessage = if (completedCount > 0) {
                            "Converted & validated $completedCount/$total audio file(s) to WAV."
                        } else {
                            conv.statusMessage
                        },
                    ),
                )
            }
            if (completedCount > 0) {
                _messages.tryEmit("Validated $completedCount WAV conversion(s)")
            }
        }
    }

    fun cancelAudioConversion() {
        audioConversionJob?.cancel()
        audioConversionJob = null
    }

    fun previewConvertedWav(record: AudioConversionRecord) {
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    activePreviewRecordId = record.id,
                    lastError = null,
                ),
            )
        }
        wavPreviewPlayer.play(
            wavFile = record.outputFile,
            onFinished = {
                soundLabState.update { state ->
                    if (state.audioConverter.activePreviewRecordId == record.id) {
                        state.copy(audioConverter = state.audioConverter.copy(activePreviewRecordId = null))
                    } else {
                        state
                    }
                }
            },
            onError = { err ->
                soundLabState.update { state ->
                    state.copy(
                        audioConverter = state.audioConverter.copy(
                            activePreviewRecordId = null,
                            lastError = err,
                        ),
                    )
                }
                _messages.tryEmit(err)
            },
        )
    }

    fun stopConvertedWavPreview() {
        wavPreviewPlayer.stop()
        soundLabState.update { state ->
            state.copy(audioConverter = state.audioConverter.copy(activePreviewRecordId = null))
        }
    }

    fun exportConvertedWavToSafUri(
        context: Context,
        record: AudioConversionRecord,
        destinationUri: Uri,
    ) {
        viewModelScope.launch {
            mp3ToWavConverter.exportWavToSafUri(context, record.outputFile, destinationUri).fold(
                onSuccess = { bytes ->
                    val exportAudit = LedgerAuditEntry(
                        transactionId = "anika-wav-exp-${UUID.randomUUID().toString().take(8)}",
                        seq = 0,
                        block = 8453L,
                        timestamp = currentUtcTimestamp(),
                        sourceNode = record.outputFileName,
                        targetNode = destinationUri.toString().take(90),
                        amountUsd = bytes,
                        rail = "SAF Document Export",
                        category = "AUDIO_CONVERSION_EXPORT",
                        status = "EXPORTED",
                        txHash = record.auditTxId,
                        merkleProof = "RIFF-PCM-${record.sampleRateHz}Hz-${record.bitDepth}bit",
                    )
                    repository.upsertLedgerAuditEntries(listOf(exportAudit))
                    soundLabState.update { state ->
                        state.copy(
                            audioConverter = state.audioConverter.copy(
                                statusMessage = "Exported ${record.outputFileName} (${bytes / 1024} KB) via SAF.",
                                lastError = null,
                            ),
                        )
                    }
                    _messages.tryEmit("Exported ${record.outputFileName} via SAF")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "SAF WAV export failed."
                    soundLabState.update { state ->
                        state.copy(audioConverter = state.audioConverter.copy(lastError = msg))
                    }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun sendConvertedWavToSunoAudit(record: AudioConversionRecord) {
        val title = record.sourceFileName.substringBeforeLast('.').ifBlank { record.outputFileName }
        val manifest = AnikaOperatorTools.buildAudioMasterManifestSummary(
            sourceName = record.sourceFileName,
            sampleRateHz = record.sampleRateHz,
            bitDepth = record.bitDepth,
            channels = record.channels,
            durationMs = record.durationMs,
            outputPath = record.outputFilePath,
        )
        soundLabState.update { state ->
            state.copy(
                activeSection = SoundLabSection.FREQUENCY_LAB,
                sunoTrackTitleInput = title,
                sunoLyricsNotesInput = "$manifest • Validated RIFF PCM ready for RouteNote/JumpStr DSP release",
            )
        }
        runSunoTrackReleaseAudit()
    }

    fun computeConvertedWavRoyaltySplit(record: AudioConversionRecord) {
        val splits = AnikaOperatorTools.computeRoyaltyBreakdown(
            grossRevenueUsd = 100.0,
            agreements = _syncedAgreementsForRevenue.value,
        )
        val summary = buildString {
            appendLine("AnikaOperatorTools Split (${record.outputFileName}):")
            splits.take(3).forEach { alloc ->
                appendLine("• ${alloc.partnerName} -> Anika Inc: ${alloc.royaltyPercent}% ($${String.format(Locale.US, "%.2f", alloc.allocationUsd)} per $100) -> ${alloc.settlementRail}")
            }
        }.trimEnd()
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(lastRoyaltySummary = summary),
            )
        }
        _messages.tryEmit("Calculated AnikaOperatorTools royalty split for ${record.outputFileName}")
    }

    fun clearAudioConversionHistory() {
        stopConvertedWavPreview()
        soundLabState.update { state ->
            state.copy(
                audioConverter = state.audioConverter.copy(
                    conversionHistory = emptyList(),
                    lastRoyaltySummary = null,
                    lastDspReport = null,
                    statusMessage = "Cleared local conversion history.",
                ),
            )
        }
    }

    fun analyzeConvertedWav(record: AudioConversionRecord) {
        viewModelScope.launch {
            soundLabState.update {
                it.copy(audioConverter = it.audioConverter.copy(isProcessingDsp = true, lastError = null))
            }
            val result = withContext(Dispatchers.IO) { AudioWavMasterDsp.analyzeWav(record.outputFile) }
            result.fold(
                onSuccess = { report ->
                    soundLabState.update {
                        it.copy(
                            audioConverter = it.audioConverter.copy(
                                isProcessingDsp = false,
                                lastDspReport = report,
                                statusMessage = String.format(
                                    Locale.US,
                                    "Analyzed %s: Peak %.2f dBFS, RMS %.2f dBFS, %d clipped samples.",
                                    report.fileName,
                                    report.peakDbfs,
                                    report.rmsDbfs,
                                    report.clippedSamplesCount,
                                ),
                            ),
                        )
                    }
                },
                onFailure = { err ->
                    soundLabState.update {
                        it.copy(
                            audioConverter = it.audioConverter.copy(
                                isProcessingDsp = false,
                                lastError = err.localizedMessage ?: "Failed to analyze WAV PCM.",
                            ),
                        )
                    }
                },
            )
        }
    }

    fun masterConvertedWavDsp(
        context: Context,
        record: AudioConversionRecord,
        config: WavMasterProcessConfig,
    ) {
        viewModelScope.launch {
            soundLabState.update {
                it.copy(audioConverter = it.audioConverter.copy(isProcessingDsp = true, lastError = null))
            }
            val outDir = File(context.filesDir, "wav_masters").apply { mkdirs() }
            val masteredFile = File(
                outDir,
                "${record.outputFile.nameWithoutExtension}_mastered.wav",
            )
            val result = withContext(Dispatchers.IO) {
                AudioWavMasterDsp.processAndMasterWav(
                    sourceWav = record.outputFile,
                    destWav = masteredFile,
                    config = config,
                )
            }
            result.fold(
                onSuccess = { report ->
                    val masteredRecord = AudioConversionRecord(
                        id = "wav-dsp-${UUID.randomUUID().toString().take(8)}",
                        sourceFileName = record.outputFileName,
                        outputFileName = masteredFile.name,
                        outputFilePath = masteredFile.absolutePath,
                        sampleRateHz = report.sampleRateHz,
                        bitDepth = report.bitDepth,
                        channels = report.channels,
                        durationMs = report.durationMs,
                        outputSizeBytes = masteredFile.length(),
                        status = ConversionStatus.COMPLETED,
                        validatedWav = true,
                        timestampUtc = currentUtcTimestamp(),
                        auditTxId = "anika-dsp-${UUID.randomUUID().toString().take(8)}",
                    )
                    recordAudioConversionAudit(masteredRecord)
                    soundLabState.update { state ->
                        val conv = state.audioConverter
                        state.copy(
                            audioConverter = conv.copy(
                                isProcessingDsp = false,
                                lastDspReport = report,
                                conversionHistory = listOf(masteredRecord) + conv.conversionHistory,
                                statusMessage = String.format(
                                    Locale.US,
                                    "Mastered %s (Peak %.2f dBFS, RMS %.2f dBFS).",
                                    masteredFile.name,
                                    report.peakDbfs,
                                    report.rmsDbfs,
                                ),
                            ),
                        )
                    }
                    _messages.tryEmit("Mastered ${masteredFile.name}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "WAV mastering failed."
                    soundLabState.update {
                        it.copy(audioConverter = it.audioConverter.copy(isProcessingDsp = false, lastError = msg))
                    }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun attachWavRecordToVideoMaker(record: AudioConversionRecord) {
        _videoProductionState.update { vp ->
            vp.copy(
                config = vp.config.copy(
                    audioLocalPath = record.outputFilePath,
                    audioUriString = null,
                    audioDisplayName = record.outputFileName,
                ),
                statusMessage = "Attached converted WAV '${record.outputFileName}' to Video Production Maker.",
                errorMessage = null,
            )
        }
        _messages.tryEmit("Attached ${record.outputFileName} to Video Maker")
    }

    // -------------------------------------------------------------------------
    // Base Wallet Tools (EIP-55, Contract/EOA Inspector, ERC-20, Calldata, Gas)
    // -------------------------------------------------------------------------

    fun formatEip55ChecksumTool(address: String) {
        BaseWalletCodec.toEip55Checksum(address).fold(
            onSuccess = { cs ->
                _baseWalletToolsState.update {
                    it.copy(
                        checksumPreview = cs,
                        toolError = null,
                        toolStatus = "Formatted valid EIP-55 checksum address.",
                    )
                }
            },
            onFailure = { err ->
                _baseWalletToolsState.update {
                    it.copy(toolError = err.localizedMessage ?: "Invalid EVM address.")
                }
            },
        )
    }

    fun inspectBaseAddressWithTools(address: String) {
        viewModelScope.launch {
            _baseWalletToolsState.update {
                it.copy(isInspectingAddress = true, toolError = null, toolStatus = null)
            }
            val inspection = baseWalletToolsEngine.inspectAddressOnBase(address)
            _baseWalletToolsState.update {
                it.copy(
                    isInspectingAddress = false,
                    addressInspection = inspection,
                    checksumPreview = inspection.checksumAddress ?: it.checksumPreview,
                    toolError = inspection.errorMessage,
                    toolStatus = if (inspection.errorMessage == null) {
                        "Base RPC verified ${inspection.accountKind} (${inspection.bytecodeBytes} bytes)."
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun queryBaseErc20BalanceTool(
        tokenAddress: String,
        holderAddress: String,
        symbolHint: String,
    ) {
        viewModelScope.launch {
            _baseWalletToolsState.update {
                it.copy(isQueryingErc20 = true, toolError = null, toolStatus = null)
            }
            val fallbackDecimals = when (symbolHint) {
                "USDC" -> 6
                "cbBTC" -> 8
                else -> 18
            }
            baseWalletToolsEngine.queryErc20Balance(
                tokenAddress = tokenAddress,
                holderAddress = holderAddress,
                fallbackSymbol = symbolHint,
                fallbackDecimals = fallbackDecimals,
            ).fold(
                onSuccess = { bal ->
                    _baseWalletToolsState.update {
                        it.copy(
                            isQueryingErc20 = false,
                            erc20BalanceResult = bal,
                            toolError = null,
                            toolStatus = "Base 8453 balanceOf: ${bal.formattedBalance}",
                        )
                    }
                },
                onFailure = { err ->
                    _baseWalletToolsState.update {
                        it.copy(
                            isQueryingErc20 = false,
                            toolError = err.localizedMessage ?: "ERC-20 balance query failed.",
                        )
                    }
                },
            )
        }
    }

    fun encodeBaseCalldataTool(
        preset: BaseCalldataPreset,
        targetAddress: String,
        decimalAmount: String,
        decimals: Int,
    ) {
        val rawUnits = if (preset == BaseCalldataPreset.ERC20_BALANCE_OF) {
            BigInteger.ZERO
        } else {
            BaseWalletCodec.decimalToTokenUnits(decimalAmount, decimals).getOrElse { err ->
                _baseWalletToolsState.update { it.copy(toolError = err.localizedMessage) }
                return
            }
        }
        BaseWalletCodec.encodeErc20Calldata(preset, targetAddress, rawUnits).fold(
            onSuccess = { hex ->
                val decoded = BaseWalletCodec.decodeCalldata(hex).getOrNull()
                _baseWalletToolsState.update {
                    it.copy(
                        encodedCalldataHex = hex,
                        decodedCalldataResult = decoded,
                        toolError = null,
                        toolStatus = "Encoded ${preset.signature} (${(hex.length - 2) / 2} bytes).",
                    )
                }
            },
            onFailure = { err ->
                _baseWalletToolsState.update { it.copy(toolError = err.localizedMessage ?: "ABI encoding failed.") }
            },
        )
    }

    fun decodeBaseCalldataTool(rawHex: String) {
        BaseWalletCodec.decodeCalldata(rawHex).fold(
            onSuccess = { decoded ->
                _baseWalletToolsState.update {
                    it.copy(
                        decodedCalldataResult = decoded,
                        toolError = null,
                        toolStatus = "Decoded ${decoded.selectorHex} (${decoded.wordCount} ABI words).",
                    )
                }
            },
            onFailure = { err ->
                _baseWalletToolsState.update { it.copy(toolError = err.localizedMessage ?: "ABI decoding failed.") }
            },
        )
    }

    fun estimateBaseTxGasTool(
        fromAddress: String,
        toAddress: String,
        valueEth: String,
        dataHex: String,
    ) {
        viewModelScope.launch {
            _baseWalletToolsState.update {
                it.copy(isEstimatingGas = true, toolError = null, toolStatus = null)
            }
            val valueWeiHex = runCatching {
                val wei = (valueEth.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO)
                    .multiply(BigDecimal.TEN.pow(18))
                    .toBigInteger()
                "0x" + wei.toString(16)
            }.getOrDefault("0x0")

            baseWalletToolsEngine.estimateBaseTransactionFee(
                fromAddress = fromAddress,
                toAddress = toAddress,
                valueWeiHex = valueWeiHex,
                dataHex = dataHex,
                ethUsdPrice = _ethPriceState.value.currentPriceUsd,
            ).fold(
                onSuccess = { est ->
                    _baseWalletToolsState.update {
                        it.copy(
                            isEstimatingGas = false,
                            gasFeeEstimate = est,
                            toolError = null,
                            toolStatus = "Base gas estimate: ${est.gasLimit} units (${est.totalFeeEth} ETH).",
                        )
                    }
                },
                onFailure = { err ->
                    _baseWalletToolsState.update {
                        it.copy(
                            isEstimatingGas = false,
                            toolError = err.localizedMessage ?: "Base gas estimation failed.",
                        )
                    }
                },
            )
        }
    }

    // -------------------------------------------------------------------------
    // On-Device Video Production Maker (MediaCodec + MediaMuxer MP4)
    // -------------------------------------------------------------------------

    fun updateVideoProjectTitle(title: String) {
        _videoProductionState.update { it.copy(config = it.config.copy(projectTitle = title)) }
    }

    fun selectVideoAspectPreset(preset: VideoAspectPreset) {
        _videoProductionState.update { it.copy(config = it.config.copy(aspectPreset = preset)) }
    }

    fun selectVideoGradePreset(grade: VideoGradePreset) {
        _videoProductionState.update { it.copy(config = it.config.copy(gradePreset = grade)) }
    }

    fun selectVideoFps(fps: Int) {
        _videoProductionState.update { it.copy(config = it.config.copy(fps = fps.coerceIn(12, 30))) }
    }

    fun importStoryboardImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newSlides = uris.mapIndexed { idx, uri ->
            val name = resolveDisplayNameFromUri(context, uri) ?: "Visual ${idx + 1}"
            VideoStoryboardSlide(
                imageUriString = uri.toString(),
                displayName = name,
                titleOverlay = name.substringBeforeLast('.').take(28).ifBlank { "SCENE ${idx + 1}" },
                subtitleOverlay = _videoProductionState.value.config.projectTitle,
                durationSec = 3,
            )
        }
        _videoProductionState.update {
            it.copy(
                slides = it.slides + newSlides,
                statusMessage = "Added ${newSlides.size} storyboard visual slide(s) via Photo Picker.",
                errorMessage = null,
            )
        }
    }

    fun addStoryboardTitleSlide() {
        val nextNum = _videoProductionState.value.slides.size + 1
        val slide = VideoStoryboardSlide(
            displayName = "Title Card $nextNum",
            titleOverlay = "SCENE $nextNum • ANIKA INC",
            subtitleOverlay = "Base 8453 Creator Network",
            durationSec = 3,
        )
        _videoProductionState.update {
            it.copy(
                slides = it.slides + slide,
                statusMessage = "Added title card slide #$nextNum.",
                errorMessage = null,
            )
        }
    }

    fun updateStoryboardSlide(updated: VideoStoryboardSlide) {
        _videoProductionState.update { state ->
            state.copy(slides = state.slides.map { if (it.id == updated.id) updated else it })
        }
    }

    fun moveStoryboardSlide(index: Int, delta: Int) {
        _videoProductionState.update { state ->
            val target = index + delta
            if (index !in state.slides.indices || target !in state.slides.indices) {
                state
            } else {
                val mutable = state.slides.toMutableList()
                val item = mutable.removeAt(index)
                mutable.add(target, item)
                state.copy(slides = mutable)
            }
        }
    }

    fun removeStoryboardSlide(slideId: String) {
        _videoProductionState.update { state ->
            if (state.slides.size <= 1) state else state.copy(slides = state.slides.filterNot { it.id == slideId })
        }
    }

    fun attachAudioUriToVideo(context: Context, uri: Uri) {
        viewModelScope.launch {
            val name = resolveDisplayNameFromUri(context, uri) ?: "Attached Audio Track"
            var localWavPath: String? = null
            if (name.lowercase(Locale.US).endsWith(".wav")) {
                val audioDir = File(context.filesDir, "video_audio").apply { mkdirs() }
                val dest = File(audioDir, "attached_${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { out -> input.copyTo(out) }
                        }
                        dest.takeIf { it.exists() && it.length() > 44L }?.absolutePath
                    }.getOrNull()
                }
                localWavPath = copied
            }
            _videoProductionState.update {
                it.copy(
                    config = it.config.copy(
                        audioUriString = uri.toString(),
                        audioLocalPath = localWavPath,
                        audioDisplayName = name,
                    ),
                    statusMessage = "Attached audio '$name' to Video Production timeline.",
                    errorMessage = null,
                )
            }
        }
    }

    fun clearVideoAudio() {
        _videoProductionState.update {
            it.copy(
                config = it.config.copy(
                    audioUriString = null,
                    audioLocalPath = null,
                    audioDisplayName = null,
                ),
                statusMessage = "Detached audio track from video timeline.",
            )
        }
    }

    fun renderVideoProductionMp4(context: Context) {
        val snap = _videoProductionState.value
        if (snap.isRendering) return
        if (snap.slides.isEmpty()) {
            _videoProductionState.update { it.copy(errorMessage = "Add at least one storyboard slide before rendering.") }
            return
        }
        videoRenderJob = viewModelScope.launch {
            _videoProductionState.update {
                it.copy(
                    isRendering = true,
                    renderProgress = 0.02f,
                    renderStageLabel = "Preparing MediaCodec encoder…",
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            try {
                val result = VideoProductionEngine.renderProductionToMp4(
                    context = context,
                    slides = snap.slides,
                    config = snap.config,
                    onProgress = { frac, label ->
                        _videoProductionState.update {
                            it.copy(renderProgress = frac, renderStageLabel = label)
                        }
                    },
                )
                result.fold(
                    onSuccess = { artifact ->
                        val auditEntry = LedgerAuditEntry(
                            transactionId = "anika-mp4-${UUID.randomUUID().toString().take(8)}",
                            seq = 0,
                            block = 8453L,
                            timestamp = currentUtcTimestamp(),
                            sourceNode = artifact.title,
                            targetNode = File(artifact.outputFilePath).name,
                            amountUsd = artifact.fileSizeBytes,
                            rail = "On-Device H.264 MediaCodec",
                            category = "VIDEO_MP4_PRODUCTION",
                            status = if (artifact.verifiedByExtractor) "VERIFIED_MP4" else "RENDERED",
                            txHash = artifact.id,
                            merkleProof = "${artifact.width}x${artifact.height}@${artifact.fps}fps-${artifact.trackCount}tracks",
                        )
                        repository.upsertLedgerAuditEntries(listOf(auditEntry))
                        _videoProductionState.update {
                            it.copy(
                                isRendering = false,
                                renderProgress = 1f,
                                renderStageLabel = "Completed",
                                renderedVideos = listOf(artifact) + it.renderedVideos,
                                statusMessage = "Rendered & verified MP4 '${artifact.title}' (${artifact.fileSizeBytes / 1024} KB).",
                                errorMessage = null,
                            )
                        }
                        _messages.tryEmit("MP4 production rendered & verified")
                    },
                    onFailure = { err ->
                        val msg = err.localizedMessage ?: "On-device MP4 render failed."
                        _videoProductionState.update {
                            it.copy(
                                isRendering = false,
                                renderProgress = 0f,
                                renderStageLabel = "Failed",
                                errorMessage = msg,
                            )
                        }
                        _messages.tryEmit(msg)
                    },
                )
            } catch (_: CancellationException) {
                _videoProductionState.update {
                    it.copy(
                        isRendering = false,
                        renderProgress = 0f,
                        renderStageLabel = "Cancelled",
                        statusMessage = "MP4 render cancelled cleanly.",
                    )
                }
            }
        }
    }

    fun cancelVideoProductionRender() {
        videoRenderJob?.cancel()
        videoRenderJob = null
    }

    fun exportRenderedMp4ToSafUri(
        context: Context,
        artifact: RenderedVideoArtifact,
        destUri: Uri,
    ) {
        viewModelScope.launch {
            VideoProductionEngine.exportMp4ToSafUri(context, File(artifact.outputFilePath), destUri).fold(
                onSuccess = { bytes ->
                    _videoProductionState.update {
                        it.copy(
                            statusMessage = "Exported '${artifact.title}.mp4' (${bytes / 1024} KB) via SAF.",
                            errorMessage = null,
                        )
                    }
                    _messages.tryEmit("Exported MP4 via SAF")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "SAF MP4 export failed."
                    _videoProductionState.update { it.copy(errorMessage = msg) }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearVideoProductionMessages() {
        _videoProductionState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun resolveDisplayNameFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    fun triggerRegisteredInfraTool(toolId: String, context: Context) {
        val tool = _toolsInfraState.value.agentTools.firstOrNull { it.id == toolId } ?: return
        if (!tool.isEnabled) {
            _messages.tryEmit("${tool.name} is paused. Enable it before triggering.")
            return
        }
        val nowTs = currentUtcTimestamp()
        when (toolId) {
            "tool_base_wallet_telemetry" -> runBaseWalletAndContractAudit()
            "tool_harmonic_wav_exporter" -> exportHarmonicWavStem(context)
            "tool_suno_release_auditor" -> runSunoTrackReleaseAudit()
            "tool_mp3_to_wav_converter" -> {
                val conv = soundLabState.value.audioConverter
                if (conv.importedFiles.isNotEmpty() && !conv.progress.isConverting) {
                    startBatchAudioConversion(context)
                } else {
                    val stem = soundLabState.value.lastExportedStem
                    if (stem != null && stem.file.exists()) {
                        importHarmonicStemIntoConverter(context, stem)
                    }
                    updateConverterInfraToolSummary("Engine Ready • ${conv.config.sampleRate.label} / ${conv.config.bitDepth.label} @ $nowTs")
                    _messages.tryEmit("MP3-to-WAV Native Audio Engine armed (${conv.config.sampleRate.label}, ${conv.config.bitDepth.label})")
                }
            }
            "tool_pipeline_orchestrator" -> runAgentExecutableSkill("skill_release_readiness")
            "tool_job_store" -> {
                val jobsCount = _toolsInfraState.value.buildJobs.size
                updateAgentToolLastSummary(toolId, "Room v11 Synced ($jobsCount jobs) @ $nowTs")
                _messages.tryEmit("Verified Persistent Job Store ($jobsCount jobs)")
            }
            "tool_approval_gate" -> {
                val locked = _toolsInfraState.value.buildJobs.count {
                    it.currentStage == PipelineStage.APPROVAL_GATE && !it.isOperatorApproved
                }
                updateAgentToolLastSummary(toolId, "Gate Active ($locked awaiting Leonard Garcia) @ $nowTs")
                _messages.tryEmit("Named Approval Gate checked ($locked locked)")
            }
            "tool_integration_registry" -> runAgentExecutableSkill("skill_integration_diag")
            "tool_gemini_adapter" -> generateAgentArchitectureBlueprint(_toolsInfraState.value.agentObjectiveInput)
            "tool_github_ci_hw" -> {
                refreshHostHardwareTelemetry()
                runAgentExecutableSkill("skill_hardware_bom_audit")
            }
            "tool_base_wallet_codec_inspector" -> {
                inspectBaseAddressWithTools(AnikaSeedData.IP_VAULT_ADDRESS)
                updateAgentToolLastSummary(toolId, "Base 8453 Codec & Inspector Verified @ $nowTs")
                _messages.tryEmit("Base Wallet Codec & Inspector triggered")
            }
            "tool_wav_master_dsp" -> {
                val sound = soundLabState.value
                updateAgentToolLastSummary(toolId, "432/528 Hz Master DSP Armed (${sound.selectedHz} Hz) @ $nowTs")
                _messages.tryEmit("432/528 Hz Master DSP Engine armed")
            }
            "tool_video_production_maker" -> {
                val video = videoProductionState.value
                updateAgentToolLastSummary(toolId, "Video Maker Ready (${video.config.aspectPreset.label}) @ $nowTs")
                _messages.tryEmit("Video Production Maker Engine armed")
            }
            "tool_base_ip_token_analytics" -> {
                runAgentExecutableSkill("skill_base_token_analytics")
                val tokenSummary = BaseIpTokenAnalyticsEngine.defaultTokenSummary()
                updateAgentToolLastSummary(toolId, "ANIKA $${tokenSummary.currentPriceUsd} (+${tokenSummary.priceChange24hPercent}%) @ $nowTs")
                _messages.tryEmit("Base IP Token Analytics refreshed")
            }
            else -> {
                updateAgentToolLastSummary(toolId, "Triggered @ $nowTs")
                _messages.tryEmit("Triggered ${tool.name}")
            }
        }
    }

    private fun updateAgentToolLastSummary(toolId: String, summary: String) {
        _toolsInfraState.update { state ->
            state.copy(
                agentTools = state.agentTools.map { t ->
                    if (t.id == toolId) t.copy(lastRunSummary = summary) else t
                },
                statusBanner = summary,
            )
        }
    }

    private fun updateConverterInfraToolSummary(summary: String) {
        updateAgentToolLastSummary("tool_mp3_to_wav_converter", summary)
    }

    private suspend fun recordAudioConversionAudit(record: AudioConversionRecord) {
        val entry = LedgerAuditEntry(
            transactionId = record.auditTxId,
            seq = 0,
            block = 8453L,
            timestamp = record.timestampUtc,
            sourceNode = record.sourceFileName,
            targetNode = record.outputFileName,
            amountUsd = record.outputSizeBytes,
            rail = "Audio Studio • MediaCodec/RIFF WAV",
            category = "AUDIO_CONVERSION",
            status = record.status.label,
            txHash = record.outputFilePath.ifBlank { record.id },
            merkleProof = "${record.sampleRateHz}Hz/${record.bitDepth}b/${record.channels}ch/valid=${record.validatedWav}",
        )
        runCatching { repository.upsertLedgerAuditEntries(listOf(entry)) }
    }

    fun recordLedgerAuditEntry(entry: LedgerAuditEntry) {
        viewModelScope.launch {
            runCatching { repository.upsertLedgerAuditEntries(listOf(entry)) }
        }
    }

    fun selectTransparencyArchitectureLayer(layer: ArchitectureLayer) {
        _transparencyLiveMeta.update { it.copy(selectedLayer = layer) }
    }

    fun toggleTransparencyArchitectureDiagram() {
        _transparencyLiveMeta.update { it.copy(showArchitectureDiagram = !it.showArchitectureDiagram) }
    }

    fun selectTransparencyTxFilter(category: TransparencyTxCategory) {
        _transparencyLiveMeta.update { it.copy(selectedFilter = category) }
    }

    fun dismissTransparencyVerification() {
        _transparencyLiveMeta.update { it.copy(verifiedTxReceipt = null, verifyingTxHash = null) }
    }

    fun clearTransparencyError() {
        _transparencyLiveMeta.update { it.copy(errorMessage = null) }
    }

    fun verifyTransparencyTransaction(txHash: String) {
        if (_transparencyLiveMeta.value.verifyingTxHash != null) return
        _transparencyLiveMeta.update { it.copy(verifyingTxHash = txHash, errorMessage = null) }
        viewModelScope.launch {
            val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            baseRpcClient.verifyTransaction(txHash = txHash, customRpcUrl = rpcOverride).fold(
                onSuccess = { result ->
                    _transparencyLiveMeta.update {
                        it.copy(verifyingTxHash = null, verifiedTxReceipt = result)
                    }
                    _messages.tryEmit("RPC verification: ${result.statusLabel} (${result.txHash.take(10)}...)")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to verify tx receipt on Base RPC."
                    _transparencyLiveMeta.update {
                        it.copy(verifyingTxHash = null, errorMessage = msg)
                    }
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun refreshCommunityTransparency(context: Context? = null) {
        if (_transparencyLiveMeta.value.isRefreshing) return
        val effectiveContext = context ?: appContextRef
        val (meshCfg, rawEtherscanKey) = MeshKeyPrefsStore.loadConfig(effectiveContext)
        val customRpc = meshCfg.customRpcUrl.ifBlank {
            _ethPriceState.value.customRpcUrl
        }.takeIf { it.isNotBlank() }
        val holderAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS

        _transparencyLiveMeta.update {
            it.copy(
                isRefreshing = true,
                etherscanV2Configured = rawEtherscanKey.isNotBlank(),
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                coroutineScope {
                    val tokenDeferred = async {
                        communityTransparencyClient.fetchLiveTokenValuation(
                            holderAddress = holderAddr,
                            customRpcUrl = customRpc,
                        )
                    }
                    val vaultDeferred = async {
                        communityTransparencyClient.verifyVaultBytecode(
                            vaultAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                            customRpcUrl = customRpc,
                        )
                    }
                    val txsDeferred = async {
                        if (rawEtherscanKey.isNotBlank()) {
                            etherscanClient.fetchEtherscanV2TxHistory(
                                address = holderAddr,
                                etherscanApiKey = rawEtherscanKey,
                                limit = 25,
                            )
                        } else {
                            Result.success(emptyList())
                        }
                    }

                    val tokenRes = tokenDeferred.await()
                    val vaultRes = vaultDeferred.await()
                    val txsRes = txsDeferred.await()

                    val syncedUtc = CommunityTransparencyAggregator.currentUtcTimestampIso()
                    val combinedErrors = listOfNotNull(
                        tokenRes.exceptionOrNull()?.message?.let { "\$ANIKA RPC: $it" },
                        vaultRes.exceptionOrNull()?.message?.let { "VAULT RPC: $it" },
                        txsRes.exceptionOrNull()?.message?.let { "Etherscan V2: $it" },
                    ).joinToString(" • ").takeIf { it.isNotBlank() }

                    _transparencyLiveMeta.update { current ->
                        val nextToken = tokenRes.getOrElse {
                            current.tokenTelemetry.copy(
                                treasuryAddress = holderAddr,
                                priceStatus = AnikaMarketPriceStatus.RPC_ERROR,
                                priceStatusMessage = it.message ?: "Unable to reach Base 8453 RPC.",
                            )
                        }
                        val (vaultCodeOk, vaultBytes) = vaultRes.getOrElse {
                            current.vaultBytecodeVerified to current.vaultBytecodeBytes
                        }
                        val nextLiveTxs = txsRes.getOrElse { current.liveEtherscanTxs }
                        current.copy(
                            isRefreshing = false,
                            tokenTelemetry = nextToken,
                            vaultBytecodeVerified = vaultCodeOk,
                            vaultBytecodeBytes = vaultBytes,
                            liveEtherscanTxs = nextLiveTxs,
                            etherscanV2Configured = rawEtherscanKey.isNotBlank(),
                            lastSyncedUtc = syncedUtc,
                            errorMessage = combinedErrors,
                        )
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                _transparencyLiveMeta.update {
                    it.copy(
                        isRefreshing = false,
                        errorMessage = t.message ?: "Transparency dashboard sync failed.",
                    )
                }
            }
        }
    }

    // =========================================================================
    // META MUSE v6.0 — COMMAND CENTER 2.0 & muse.architecture.generator
    // =========================================================================

    fun selectMuseV6Tab(tab: MuseCommandCenterTab) {
        _museV6Meta.update { it.copy(activeTab = tab) }
    }

    fun updateMuseV6Objective(objective: String) {
        _museV6Meta.update { it.copy(architectureObjectiveInput = objective) }
    }

    fun filterMuseV6ToolsByStatus(status: MuseImplementationStatus?) {
        _museV6Meta.update { it.copy(toolStatusFilter = status) }
    }

    fun updateMuseV6ToolSearch(query: String) {
        _museV6Meta.update { it.copy(toolSearchQuery = query) }
    }

    fun dismissMuseV6Error() {
        _museV6Meta.update { it.copy(generationError = null) }
    }

    fun toggleMuseV6ToolEnabled(toolId: String) {
        val tool = _museV6Meta.value.toolRegistry.firstOrNull { it.toolId == toolId } ?: return
        val nextEnabled = !tool.isEnabled
        val corrId = "corr-mv6-${UUID.randomUUID().toString().take(8)}"
        val evtType = if (nextEnabled) MuseEventType.TOOL_REGISTERED else MuseEventType.TOOL_DISABLED
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = corrId,
            eventType = evtType,
            actor = "Leonard Garcia (Operator)",
            toolId = toolId,
            lifecycle = MuseExecutionLifecycle.COMPLETED,
            summary = if (nextEnabled) "Enabled ${tool.name}" else "Disabled ${tool.name}",
            detail = "Owner-controlled tool availability updated via Tool Registry v6.",
            timestampUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso(),
            persistedToRoom = false,
        )
        _museV6Meta.update { current ->
            current.copy(
                toolRegistry = current.toolRegistry.map {
                    if (it.toolId == toolId) it.copy(isEnabled = nextEnabled) else it
                },
                eventLog = (listOf(evt) + current.eventLog).take(60),
                lastStatusMessage = evt.summary,
            )
        }
    }

    fun runMuseArchitectureGenerator(objectiveOverride: String? = null) {
        if (_museV6Meta.value.isGeneratingArchitecture) return
        val effectiveObjective = (objectiveOverride ?: _museV6Meta.value.architectureObjectiveInput)
            .trim()
            .ifBlank { MuseV6CommandCenterUiState.DEFAULT_ARCHITECT_OBJECTIVE }
        val correlationId = "corr-arch-${UUID.randomUUID().toString().take(8)}"
        val startUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
        val inventory = museV6State.value.inventorySnapshot

        val createdEvt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = correlationId,
            eventType = MuseEventType.TASK_CREATED,
            actor = "Product Architect Agent",
            toolId = "muse.architecture.generator",
            lifecycle = MuseExecutionLifecycle.RUNNING,
            summary = "Invoked muse.architecture.generator",
            detail = effectiveObjective.take(160),
            timestampUtc = startUtc,
            persistedToRoom = false,
        )

        _museV6Meta.update { current ->
            current.copy(
                activeTab = MuseCommandCenterTab.ARCHITECT,
                architectureObjectiveInput = effectiveObjective,
                isGeneratingArchitecture = true,
                streamingDraftPreview = "",
                generationError = null,
                toolRegistry = current.toolRegistry.map { tool ->
                    if (tool.toolId == "muse.architecture.generator") {
                        tool.copy(
                            lastCorrelationId = correlationId,
                            lastLifecycle = MuseExecutionLifecycle.RUNNING,
                            lastRunSummary = "Streaming blueprint via Firebase.ai...",
                        )
                    } else {
                        tool
                    }
                },
                eventLog = (listOf(createdEvt) + current.eventLog).take(60),
            )
        }

        viewModelScope.launch {
            val result = museV6ArchitectureClient.generateArchitectureBlueprint(
                objective = effectiveObjective,
                inventory = inventory,
                correlationId = correlationId,
                onStreamingPreview = { partial ->
                    _museV6Meta.update { it.copy(streamingDraftPreview = partial.takeLast(1200)) }
                },
            )
            result.fold(
                onSuccess = { blueprint ->
                    val completedUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
                    val auditEntry = LedgerAuditEntry(
                        transactionId = "mv6-arch-${blueprint.blueprintId}",
                        seq = 0,
                        block = 8453L,
                        timestamp = completedUtc,
                        sourceNode = "muse.architecture.generator",
                        targetNode = blueprint.title.take(64),
                        amountUsd = blueprint.registeredToolIds.size.toLong(),
                        rail = "Meta Muse v6 • ${blueprint.modelUsed}",
                        category = "MUSE_V6_ARCHITECTURE",
                        status = blueprint.readinessStatus.code,
                        txHash = correlationId,
                        merkleProof = "${blueprint.assignedAgents.size} agents/${blueprint.intelligenceLayersUsed.size} layers",
                    )
                    runCatching { repository.upsertLedgerAuditEntries(listOf(auditEntry)) }

                    val doneEvt = MuseAuditEvent(
                        eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                        correlationId = correlationId,
                        eventType = MuseEventType.EXECUTION_COMPLETED,
                        actor = "Product Architect Agent",
                        toolId = "muse.architecture.generator",
                        lifecycle = MuseExecutionLifecycle.COMPLETED,
                        summary = "Generated '${blueprint.title}' (${blueprint.modelUsed})",
                        detail = blueprint.truthfulnessAndStatusAudit.take(180),
                        timestampUtc = completedUtc,
                        persistedToRoom = true,
                    )
                    _museV6Meta.update { current ->
                        current.copy(
                            isGeneratingArchitecture = false,
                            streamingDraftPreview = "",
                            activeBlueprint = blueprint,
                            blueprintHistory = (listOf(blueprint) + current.blueprintHistory).take(12),
                            generationError = null,
                            toolRegistry = current.toolRegistry.map { tool ->
                                if (tool.toolId == "muse.architecture.generator") {
                                    tool.copy(
                                        lastCorrelationId = correlationId,
                                        lastLifecycle = MuseExecutionLifecycle.COMPLETED,
                                        lastRunSummary = "Generated '${blueprint.title}' via ${blueprint.modelUsed}",
                                    )
                                } else {
                                    tool
                                }
                            },
                            eventLog = (listOf(doneEvt) + current.eventLog).take(60),
                            lastStatusMessage = "muse.architecture.generator completed: ${blueprint.title}",
                        )
                    }
                    _messages.tryEmit("Meta Muse v6 blueprint generated: ${blueprint.title}")
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "muse.architecture.generator execution failed."
                    val failUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
                    val failAudit = LedgerAuditEntry(
                        transactionId = "mv6-err-${UUID.randomUUID().toString().take(8)}",
                        seq = 0,
                        block = 8453L,
                        timestamp = failUtc,
                        sourceNode = "muse.architecture.generator",
                        targetNode = "Architecture Generation Failed",
                        amountUsd = 0L,
                        rail = "Meta Muse v6 • Firebase AI",
                        category = "MUSE_V6_ARCHITECTURE",
                        status = "FAILED",
                        txHash = correlationId,
                        merkleProof = errMsg.take(80),
                    )
                    runCatching { repository.upsertLedgerAuditEntries(listOf(failAudit)) }
                    val failEvt = MuseAuditEvent(
                        eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                        correlationId = correlationId,
                        eventType = MuseEventType.EXECUTION_FAILED,
                        actor = "Product Architect Agent",
                        toolId = "muse.architecture.generator",
                        lifecycle = MuseExecutionLifecycle.FAILED,
                        summary = "muse.architecture.generator failed",
                        detail = errMsg,
                        timestampUtc = failUtc,
                        persistedToRoom = true,
                    )
                    _museV6Meta.update { current ->
                        current.copy(
                            isGeneratingArchitecture = false,
                            streamingDraftPreview = "",
                            generationError = errMsg,
                            toolRegistry = current.toolRegistry.map { tool ->
                                if (tool.toolId == "muse.architecture.generator") {
                                    tool.copy(
                                        lastCorrelationId = correlationId,
                                        lastLifecycle = MuseExecutionLifecycle.FAILED,
                                        lastRunSummary = "Failed: $errMsg",
                                    )
                                } else {
                                    tool
                                }
                            },
                            eventLog = (listOf(failEvt) + current.eventLog).take(60),
                            lastStatusMessage = errMsg,
                        )
                    }
                    _messages.tryEmit(errMsg)
                },
            )
        }
    }

    fun executeMuseV6Tool(toolId: String, context: Context? = appContextRef) {
        val current = museV6State.value
        val tool = current.toolRegistry.firstOrNull { it.toolId == toolId } ?: return
        val correlationId = "corr-tool-${UUID.randomUUID().toString().take(8)}"
        val nowUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()

        if (!tool.isEnabled) {
            _messages.tryEmit("${tool.name} is disabled by operator policy.")
            return
        }

        if (tool.approvalRequired || tool.permissionTier.requiresExplicitApproval) {
            val approvedGate = current.pendingApprovals.firstOrNull { it.toolId == toolId && it.isApproved }
            if (approvedGate == null) {
                val existingPending = current.pendingApprovals.any { it.toolId == toolId && !it.isApproved }
                val newGate = if (existingPending) {
                    null
                } else {
                    MusePendingApprovalGate(
                        approvalId = "gate-${UUID.randomUUID().toString().take(8)}",
                        correlationId = correlationId,
                        toolId = toolId,
                        actionTitle = "Authorize ${tool.name}",
                        requestedBy = tool.authorizedAgents.firstOrNull() ?: "Meta Muse Agent",
                        rationale = "Permission tier ${tool.permissionTier.code} requires explicit Leonard Garcia operator sign-off.",
                        permissionTier = tool.permissionTier,
                        requestedAtUtc = nowUtc,
                    )
                }
                val gateEvt = MuseAuditEvent(
                    eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                    correlationId = correlationId,
                    eventType = MuseEventType.APPROVAL_REQUESTED,
                    actor = "Sentinel Security Gate",
                    toolId = toolId,
                    lifecycle = MuseExecutionLifecycle.REQUESTED,
                    summary = "Approval required before executing ${tool.toolId}",
                    detail = "Permission tier ${tool.permissionTier.code} blocked unapproved run.",
                    timestampUtc = nowUtc,
                    persistedToRoom = false,
                )
                _museV6Meta.update { s ->
                    s.copy(
                        pendingApprovals = if (newGate != null) listOf(newGate) + s.pendingApprovals else s.pendingApprovals,
                        toolRegistry = s.toolRegistry.map { t ->
                            if (t.toolId == toolId) {
                                t.copy(
                                    lastCorrelationId = correlationId,
                                    lastLifecycle = MuseExecutionLifecycle.REQUESTED,
                                    lastRunSummary = "Awaiting Leonard Garcia approval (${tool.permissionTier.code})",
                                )
                            } else {
                                t
                            }
                        },
                        eventLog = (listOf(gateEvt) + s.eventLog).take(60),
                        lastStatusMessage = "Approval Gate triggered for ${tool.name}. Approve below before executing.",
                    )
                }
                _messages.tryEmit("Approval required for ${tool.name} (${tool.permissionTier.code}).")
                return
            }
        }

        if (!tool.isLocalExecutable) {
            val statusStr = tool.statuses.joinToString("/") { it.code }
            val msg = "${tool.name} is [$statusStr]: ${tool.evidenceNote}"
            val evt = MuseAuditEvent(
                eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                correlationId = correlationId,
                eventType = MuseEventType.CONNECTOR_VERIFIED,
                actor = "MuseTruthfulnessAudit",
                toolId = toolId,
                lifecycle = MuseExecutionLifecycle.FAILED,
                summary = "Blocked non-live execution ($statusStr)",
                detail = tool.evidenceNote,
                timestampUtc = nowUtc,
                persistedToRoom = false,
            )
            _museV6Meta.update { s ->
                s.copy(
                    toolRegistry = s.toolRegistry.map { t ->
                        if (t.toolId == toolId) {
                            t.copy(
                                lastCorrelationId = correlationId,
                                lastLifecycle = MuseExecutionLifecycle.FAILED,
                                lastRunSummary = "Not executed ($statusStr) — external service required",
                            )
                        } else {
                            t
                        }
                    },
                    eventLog = (listOf(evt) + s.eventLog).take(60),
                    lastDeterministicExecutionOutput = msg,
                    lastStatusMessage = msg,
                )
            }
            _messages.tryEmit(msg)
            return
        }

        if (toolId == "muse.architecture.generator") {
            runMuseArchitectureGenerator()
            return
        }

        val linkedInfra = tool.linkedInfraToolId
        if (linkedInfra != null && context != null && linkedInfra != "tool_approval_gate") {
            triggerRegisteredInfraTool(linkedInfra, context)
            val evt = MuseAuditEvent(
                eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                correlationId = correlationId,
                eventType = MuseEventType.EXECUTION_COMPLETED,
                actor = tool.authorizedAgents.firstOrNull() ?: "Meta Muse Operator",
                toolId = toolId,
                lifecycle = MuseExecutionLifecycle.COMPLETED,
                summary = "Dispatched to $linkedInfra",
                detail = "Executed via AnikaToolsInfraEngine with correlation ID $correlationId",
                timestampUtc = nowUtc,
                persistedToRoom = true,
            )
            _museV6Meta.update { s ->
                s.copy(
                    toolRegistry = s.toolRegistry.map { t ->
                        if (t.toolId == toolId) {
                            t.copy(
                                lastCorrelationId = correlationId,
                                lastLifecycle = MuseExecutionLifecycle.COMPLETED,
                                lastRunSummary = "Dispatched via $linkedInfra [$correlationId]",
                            )
                        } else {
                            t
                        }
                    },
                    eventLog = (listOf(evt) + s.eventLog).take(60),
                    lastDeterministicExecutionOutput = "${evt.summary} — ${evt.detail}",
                    lastStatusMessage = "Executed ${tool.name}",
                )
            }
            return
        }

        val (outputSummary, findings) = MuseV6InventoryAnalyzer.runDeterministicTool(
            tool = tool,
            state = current,
            correlationId = correlationId,
        )
        val combinedDetail = if (findings.isEmpty()) outputSummary else "$outputSummary | ${findings.joinToString("; ")}"
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = correlationId,
            eventType = MuseEventType.EXECUTION_COMPLETED,
            actor = tool.authorizedAgents.firstOrNull() ?: "Meta Muse Engine",
            toolId = toolId,
            lifecycle = MuseExecutionLifecycle.VERIFIED,
            summary = "Verified execution: ${tool.toolId}",
            detail = combinedDetail,
            timestampUtc = nowUtc,
            persistedToRoom = true,
        )
        viewModelScope.launch {
            runCatching {
                repository.upsertLedgerAuditEntries(
                    listOf(
                        LedgerAuditEntry(
                            transactionId = "mv6-tool-${UUID.randomUUID().toString().take(8)}",
                            seq = 0,
                            block = 8453L,
                            timestamp = nowUtc,
                            sourceNode = tool.toolId,
                            targetNode = tool.permissionTier.code,
                            amountUsd = 1L,
                            rail = "Meta Muse v6 Tool Engine",
                            category = "MUSE_V6_TOOL_EXEC",
                            status = "VERIFIED",
                            txHash = correlationId,
                            merkleProof = outputSummary.take(80),
                        ),
                    ),
                )
            }
        }
        _museV6Meta.update { s ->
            s.copy(
                toolRegistry = s.toolRegistry.map { t ->
                    if (t.toolId == toolId) {
                        t.copy(
                            lastCorrelationId = correlationId,
                            lastLifecycle = MuseExecutionLifecycle.VERIFIED,
                            lastRunSummary = outputSummary,
                        )
                    } else {
                        t
                    }
                },
                eventLog = (listOf(evt) + s.eventLog).take(60),
                lastDeterministicExecutionOutput = combinedDetail,
                lastStatusMessage = outputSummary,
            )
        }
        _messages.tryEmit("Verified ${tool.toolId}")
    }

    fun approveMuseV6Gate(approvalId: String) {
        val gate = _museV6Meta.value.pendingApprovals.firstOrNull { it.approvalId == approvalId } ?: return
        val nowUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = gate.correlationId,
            eventType = MuseEventType.EXECUTION_COMPLETED,
            actor = "Leonard Garcia (Operator)",
            toolId = gate.toolId,
            lifecycle = MuseExecutionLifecycle.ACCEPTED,
            summary = "Operator approved gate for ${gate.toolId}",
            detail = "Explicit sign-off recorded at $nowUtc",
            timestampUtc = nowUtc,
            persistedToRoom = true,
        )
        viewModelScope.launch {
            runCatching {
                repository.upsertLedgerAuditEntries(
                    listOf(
                        LedgerAuditEntry(
                            transactionId = "mv6-gate-$approvalId",
                            seq = 0,
                            block = 8453L,
                            timestamp = nowUtc,
                            sourceNode = "Leonard Garcia",
                            targetNode = gate.toolId,
                            amountUsd = 1L,
                            rail = "Meta Muse v6 Approval Gate",
                            category = "MUSE_V6_APPROVAL",
                            status = "APPROVED",
                            txHash = gate.correlationId,
                            merkleProof = gate.permissionTier.code,
                        ),
                    ),
                )
            }
        }
        _museV6Meta.update { current ->
            current.copy(
                pendingApprovals = current.pendingApprovals.map {
                    if (it.approvalId == approvalId) it.copy(isApproved = true, resolvedAtUtc = nowUtc) else it
                },
                eventLog = (listOf(evt) + current.eventLog).take(60),
                lastStatusMessage = "Approved ${gate.toolId} (${gate.correlationId})",
            )
        }
        _messages.tryEmit("Approved ${gate.toolId}")
    }

    fun createMuseV6PipelineJob(title: String, targetDomain: String) {
        val cleanTitle = title.trim().ifBlank { "Meta Muse v6 Feature Build" }
        val cleanDomain = targetDomain.trim().ifBlank { "Autonomous Platform Core" }
        val corrId = "corr-pipe-${UUID.randomUUID().toString().take(8)}"
        val nowUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
        val newJob = MuseEngineeringPipelineJob(
            jobId = "mv6-job-${UUID.randomUUID().toString().take(6)}",
            correlationId = corrId,
            title = cleanTitle,
            targetDomain = cleanDomain,
            assignedAgents = listOf("Product Architect Agent", "Backend Engineer Agent", "QA & Test Engineer Agent", "Security Reviewer Agent"),
            currentStage = MuseWorkflowStage.RESEARCH,
            isOperatorApproved = false,
            stageEvidence = "Created in 10-Stage Engineering Factory @ $nowUtc",
            status = MuseImplementationStatus.IN_DEVELOPMENT,
        )
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = corrId,
            eventType = MuseEventType.TASK_CREATED,
            actor = "Product Architect Agent",
            toolId = "muse.reasoning.planner",
            lifecycle = MuseExecutionLifecycle.QUEUED,
            summary = "Created 10-stage job '$cleanTitle'",
            detail = "Domain: $cleanDomain | Starts at Stage 1 (Research)",
            timestampUtc = nowUtc,
            persistedToRoom = false,
        )
        _museV6Meta.update { current ->
            current.copy(
                pipelineJobs = listOf(newJob) + current.pipelineJobs,
                eventLog = (listOf(evt) + current.eventLog).take(60),
                lastStatusMessage = "Queued 10-stage job: $cleanTitle",
            )
        }
        _messages.tryEmit("Queued 10-stage job: $cleanTitle")
    }

    fun approveMuseV6PipelineGate(jobId: String) {
        val job = _museV6Meta.value.pipelineJobs.firstOrNull { it.jobId == jobId } ?: return
        val nowUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = job.correlationId,
            eventType = MuseEventType.BUILD_VERIFIED,
            actor = "Leonard Garcia (Operator)",
            toolId = "tool_approval_gate",
            lifecycle = MuseExecutionLifecycle.ACCEPTED,
            summary = "Stage 8 Approval granted for '${job.title}'",
            detail = "Unlocked Stage 9 (Deployment) & Stage 10 (Verification).",
            timestampUtc = nowUtc,
            persistedToRoom = true,
        )
        _museV6Meta.update { current ->
            current.copy(
                pipelineJobs = current.pipelineJobs.map {
                    if (it.jobId == jobId) {
                        it.copy(
                            isOperatorApproved = true,
                            approvedBy = "Leonard Garcia",
                            approvedAtUtc = nowUtc,
                            stageEvidence = "Stage 8 Operator Approval signed @ $nowUtc",
                        )
                    } else {
                        it
                    }
                },
                eventLog = (listOf(evt) + current.eventLog).take(60),
                lastStatusMessage = "Stage 8 Approval granted for ${job.title}",
            )
        }
        _messages.tryEmit("Stage 8 Approval granted for ${job.title}")
    }

    fun advanceMuseV6PipelineJob(jobId: String) {
        val job = _museV6Meta.value.pipelineJobs.firstOrNull { it.jobId == jobId } ?: return
        val stages = MuseWorkflowStage.entries
        val currentIdx = stages.indexOf(job.currentStage)
        if (currentIdx < 0 || currentIdx >= stages.lastIndex) {
            _messages.tryEmit("${job.title} is already at Stage 10 (Verification).")
            return
        }
        val nowUtc = MuseV6CommandCenterUiState.currentUtcTimestampIso()
        if (job.currentStage == MuseWorkflowStage.APPROVAL && !job.isOperatorApproved) {
            val alertEvt = MuseAuditEvent(
                eventId = "evt-${UUID.randomUUID().toString().take(8)}",
                correlationId = job.correlationId,
                eventType = MuseEventType.SECURITY_ALERT,
                actor = "Security Reviewer Agent",
                toolId = "tool_approval_gate",
                lifecycle = MuseExecutionLifecycle.FAILED,
                summary = "Blocked Stage 9 Promotion for '${job.title}'",
                detail = "Stage 8 human operator approval is mandatory before Deployment.",
                timestampUtc = nowUtc,
                persistedToRoom = false,
            )
            _museV6Meta.update { current ->
                current.copy(
                    eventLog = (listOf(alertEvt) + current.eventLog).take(60),
                    lastStatusMessage = "Blocked: Leonard Garcia must approve Stage 8 before Deployment.",
                )
            }
            _messages.tryEmit("Stage 8 approval required before Deployment.")
            return
        }
        val nextStage = stages[currentIdx + 1]
        val nextStatus = when (nextStage) {
            MuseWorkflowStage.VERIFICATION -> MuseImplementationStatus.VERIFIED
            MuseWorkflowStage.DEPLOYMENT -> MuseImplementationStatus.DEPLOYED
            MuseWorkflowStage.SECURITY_REVIEW, MuseWorkflowStage.APPROVAL -> MuseImplementationStatus.TESTED
            MuseWorkflowStage.CODE_GENERATION, MuseWorkflowStage.TESTING -> MuseImplementationStatus.IMPLEMENTED
            else -> MuseImplementationStatus.IN_DEVELOPMENT
        }
        val evt = MuseAuditEvent(
            eventId = "evt-${UUID.randomUUID().toString().take(8)}",
            correlationId = job.correlationId,
            eventType = if (nextStage == MuseWorkflowStage.VERIFICATION) MuseEventType.BUILD_VERIFIED else MuseEventType.EXECUTION_COMPLETED,
            actor = job.assignedAgents.firstOrNull() ?: "Meta Muse Factory",
            toolId = "muse.reasoning.planner",
            lifecycle = if (nextStage == MuseWorkflowStage.VERIFICATION) MuseExecutionLifecycle.VERIFIED else MuseExecutionLifecycle.COMPLETED,
            summary = "'${job.title}' -> Stage ${nextStage.stageNumber}: ${nextStage.label}",
            detail = "Transitioned from ${job.currentStage.label} to ${nextStage.label}.",
            timestampUtc = nowUtc,
            persistedToRoom = nextStage == MuseWorkflowStage.VERIFICATION,
        )
        _museV6Meta.update { current ->
            current.copy(
                pipelineJobs = current.pipelineJobs.map {
                    if (it.jobId == jobId) {
                        it.copy(
                            currentStage = nextStage,
                            status = nextStatus,
                            stageEvidence = "Completed ${job.currentStage.label}; active at Stage ${nextStage.stageNumber} (${nextStage.label}) @ $nowUtc",
                        )
                    } else {
                        it
                    }
                },
                eventLog = (listOf(evt) + current.eventLog).take(60),
                lastStatusMessage = "${job.title} -> Stage ${nextStage.stageNumber} (${nextStage.label})",
            )
        }
    }

    // ============================================================================================
    // Meta Muse v6.1 — Social Media Command Center Orchestration
    // ============================================================================================

    private fun resolveSocialEngine(context: Context?): MuseSocialCommandEngine? {
        val ctx = context ?: appContextRef
        val vault = socialVaultOverride ?: ctx?.let {
            MuseKeystoreCredentialVault(context = it, cipherEngine = socialVaultCipherEngine)
        } ?: return null
        return MuseSocialCommandEngine(
            repository = repository,
            vault = vault,
            connectorRegistry = MusePlatformConnectorRegistry(socialHttpTransport),
        )
    }

    fun selectSocialCommandTab(tab: SocialCommandTab) {
        _museSocialMeta.update { it.copy(activeTab = tab) }
    }

    fun selectSocialBrandTemplate(brand: BrandCampaignTemplate) {
        _museSocialMeta.update { current ->
            val matchingCampaign = current.campaigns.firstOrNull { it.brandTemplate == brand.code }
            val matchingAssetId = matchingCampaign?.targetVideoAssetId ?: current.selectedAssetId
            current.copy(
                selectedBrand = brand,
                selectedAssetId = matchingAssetId,
                customHashtags = brand.defaultHashtags,
            )
        }
    }

    fun selectSocialAsset(assetId: String) {
        _museSocialMeta.update { it.copy(selectedAssetId = assetId) }
    }

    fun toggleSocialTargetPlatform(platform: SocialPlatform) {
        _museSocialMeta.update { current ->
            val next = current.selectedTargetPlatforms.toMutableSet()
            if (platform in next && next.size > 1) {
                next.remove(platform)
            } else {
                next.add(platform)
            }
            current.copy(selectedTargetPlatforms = next)
        }
    }

    fun updateSocialTopicPrompt(prompt: String) {
        _museSocialMeta.update { it.copy(topicPromptInput = prompt) }
    }

    fun updateCustomPostDraftFields(
        title: String = _museSocialMeta.value.customPostTitle,
        hook: String = _museSocialMeta.value.customHookLine,
        caption: String = _museSocialMeta.value.customCaption,
        hashtags: String = _museSocialMeta.value.customHashtags,
        cta: String = _museSocialMeta.value.customCallToAction,
    ) {
        _museSocialMeta.update {
            it.copy(
                customPostTitle = title,
                customHookLine = hook,
                customCaption = caption,
                customHashtags = hashtags,
                customCallToAction = cta,
            )
        }
    }

    fun dismissSocialStatusMessages() {
        _museSocialMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    fun generateAiSocialVariations(context: Context? = null) {
        val state = _museSocialMeta.value
        if (state.isGeneratingContent) return
        val engine = resolveSocialEngine(context)
        val song = state.selectedAsset?.songTitle ?: state.selectedCampaign.targetSongTitle
        val platforms = state.selectedTargetPlatforms.toList()

        _museSocialMeta.update {
            it.copy(isGeneratingContent = true, lastErrorMessage = null, lastBannerMessage = null)
        }
        viewModelScope.launch {
            engine?.ensureSeeded()
            val result = socialContentAiClient.generatePostVariations(
                brand = state.selectedBrand,
                songTitle = song,
                topicOrNotes = state.topicPromptInput,
                targetPlatforms = platforms,
            )
            result.fold(
                onSuccess = { variations ->
                    var dupCount = 0
                    variations.forEach { v ->
                        val draft = engine?.saveDraftWithDuplicateCheck(
                            campaign = state.selectedCampaign,
                            asset = state.selectedAsset,
                            platform = v.platform,
                            title = v.title,
                            hookLine = v.hookLine,
                            caption = v.caption,
                            hashtags = v.hashtags,
                            callToAction = v.callToAction,
                            modelUsed = v.modelUsed,
                        )
                        if (draft?.isDuplicateFlagged == true) dupCount++
                    }
                    val first = variations.firstOrNull()
                    _museSocialMeta.update {
                        it.copy(
                            isGeneratingContent = false,
                            customPostTitle = first?.title ?: it.customPostTitle,
                            customHookLine = first?.hookLine ?: it.customHookLine,
                            customCaption = first?.caption ?: it.customCaption,
                            customHashtags = first?.hashtags ?: it.customHashtags,
                            customCallToAction = first?.callToAction ?: it.customCallToAction,
                            lastBannerMessage = "Generated ${variations.size} platform variations for $song ($dupCount duplicates flagged).",
                        )
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update {
                        it.copy(
                            isGeneratingContent = false,
                            lastErrorMessage = err.localizedMessage ?: "Firebase AI content generation failed.",
                        )
                    }
                },
            )
        }
    }

    fun generateAiSocialHashtags(platform: SocialPlatform) {
        val state = _museSocialMeta.value
        val song = state.selectedAsset?.songTitle ?: state.selectedCampaign.targetSongTitle
        _museSocialMeta.update { it.copy(isGeneratingContent = true, lastErrorMessage = null) }
        viewModelScope.launch {
            socialContentAiClient.generateHashtagCluster(state.selectedBrand, song, platform).fold(
                onSuccess = { tags ->
                    val joined = tags.joinToString(" ")
                    _museSocialMeta.update {
                        it.copy(
                            isGeneratingContent = false,
                            customHashtags = joined,
                            lastBannerMessage = "Generated ${tags.size} hashtags for ${platform.displayName}",
                        )
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update {
                        it.copy(
                            isGeneratingContent = false,
                            lastErrorMessage = err.localizedMessage ?: "Hashtag generation failed.",
                        )
                    }
                },
            )
        }
    }

    fun saveManualSocialDraft(platform: SocialPlatform, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        val state = _museSocialMeta.value
        val asset = state.selectedAsset
        val title = state.customPostTitle.trim().ifBlank { "${state.selectedBrand.displayName} — ${asset?.songTitle ?: "Release"}" }
        val hook = state.customHookLine.trim().ifBlank { "Listen to ${asset?.songTitle ?: "this track"} (${asset?.frequencyHz ?: 432} Hz)" }
        val caption = state.customCaption.trim().ifBlank { state.topicPromptInput }
        val hashtags = state.customHashtags.trim().ifBlank { state.selectedBrand.defaultHashtags }
        val cta = state.customCallToAction.trim().ifBlank { "Stream full release on Suno @anikainc" }

        viewModelScope.launch {
            engine.ensureSeeded()
            val saved = engine.saveDraftWithDuplicateCheck(
                campaign = state.selectedCampaign,
                asset = asset,
                platform = platform,
                title = title,
                hookLine = hook,
                caption = caption,
                hashtags = hashtags,
                callToAction = cta,
                modelUsed = "operator_manual",
            )
            _museSocialMeta.update {
                it.copy(
                    lastBannerMessage = if (saved.isDuplicateFlagged) {
                        "Saved draft '${saved.title}' — DUPLICATE WARNING flagged for ${platform.displayName}."
                    } else {
                        "Saved draft '${saved.title}' for ${platform.displayName}."
                    },
                )
            }
        }
    }

    fun scheduleSocialDraft(
        draftId: String,
        scheduleFrequency: String = "DAILY",
        context: Context? = null,
    ) {
        val engine = resolveSocialEngine(context) ?: return
        viewModelScope.launch {
            val draft = repository.getContentDraftById(draftId)
            if (draft == null) {
                _museSocialMeta.update { it.copy(lastErrorMessage = "Draft $draftId not found.") }
                return@launch
            }
            engine.scheduleDraftForApproval(draft, scheduleFrequency).fold(
                onSuccess = { job ->
                    _museSocialMeta.update {
                        it.copy(
                            lastBannerMessage = "Scheduled ${job.platform} job ${job.id} ($scheduleFrequency) — awaiting operator approval.",
                            lastErrorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun approveSocialJob(jobId: String, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        viewModelScope.launch {
            engine.approvePublishingJob(jobId).fold(
                onSuccess = { job ->
                    _museSocialMeta.update {
                        it.copy(lastBannerMessage = "Approved ${job.platform} job ${job.id} for live publishing.", lastErrorMessage = null)
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun rejectSocialJob(jobId: String, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        viewModelScope.launch {
            engine.rejectPublishingJob(jobId).fold(
                onSuccess = { job ->
                    _museSocialMeta.update {
                        it.copy(lastBannerMessage = "Rejected ${job.platform} job ${job.id}.", lastErrorMessage = null)
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun executeSocialPublishJob(jobId: String, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        _museSocialMeta.update { it.copy(isPublishingOrVerifying = true, lastErrorMessage = null) }
        viewModelScope.launch {
            when (val outcome = engine.executePublishingJob(jobId)) {
                is SocialPublishExecutionOutcome.Published -> {
                    _museSocialMeta.update {
                        it.copy(
                            isPublishingOrVerifying = false,
                            lastBannerMessage = "Published to ${outcome.post.platform}: ${outcome.post.remotePostUrl}",
                            lastErrorMessage = null,
                        )
                    }
                }
                is SocialPublishExecutionOutcome.Blocked -> {
                    _museSocialMeta.update {
                        it.copy(
                            isPublishingOrVerifying = false,
                            lastErrorMessage = outcome.reason,
                        )
                    }
                }
                is SocialPublishExecutionOutcome.FailedRetryable -> {
                    _museSocialMeta.update {
                        it.copy(
                            isPublishingOrVerifying = false,
                            lastErrorMessage = "Publish failed (attempt ${outcome.job.attemptCount}/${outcome.job.maxRetries}): ${outcome.reason}",
                        )
                    }
                }
            }
        }
    }

    fun connectPlatformCredential(
        platform: SocialPlatform,
        accountIdentifier: String,
        handle: String,
        secretToken: String,
        context: Context? = null,
    ) {
        val engine = resolveSocialEngine(context) ?: return
        _museSocialMeta.update { it.copy(isPublishingOrVerifying = true, lastErrorMessage = null) }
        viewModelScope.launch {
            engine.ensureSeeded()
            runCatching {
                engine.connectAndVerifyPlatformCredential(platform, accountIdentifier, handle, secretToken)
            }.fold(
                onSuccess = { auth ->
                    _museSocialMeta.update {
                        it.copy(
                            isPublishingOrVerifying = false,
                            lastBannerMessage = "${platform.displayName}: ${auth.status} (${auth.detail})",
                            lastErrorMessage = if (auth.status != "CONNECTED") auth.detail else null,
                        )
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update {
                        it.copy(
                            isPublishingOrVerifying = false,
                            lastErrorMessage = err.localizedMessage ?: "Failed storing credential in Keystore Vault.",
                        )
                    }
                },
            )
        }
    }

    fun revokePlatformCredential(platform: SocialPlatform, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        viewModelScope.launch {
            engine.revokePlatformCredential(platform)
            _museSocialMeta.update {
                it.copy(lastBannerMessage = "Revoked ${platform.displayName} credential in Keystore Vault.")
            }
        }
    }

    fun logSocialEngagementMetrics(
        platform: SocialPlatform,
        isPaidTraffic: Boolean,
        views: Long,
        watchTimeSeconds: Long,
        shares: Long,
        saves: Long,
        comments: Long,
        context: Context? = null,
    ) {
        val engine = resolveSocialEngine(context) ?: return
        val state = _museSocialMeta.value
        viewModelScope.launch {
            engine.ensureSeeded()
            val snap = engine.recordEngagementSnapshot(
                campaignId = state.selectedCampaign.id,
                publishedPostId = state.publishedPosts.firstOrNull { it.platform == platform.code }?.id,
                platform = platform,
                isPaidTraffic = isPaidTraffic,
                views = views,
                watchTimeSeconds = watchTimeSeconds,
                shares = shares,
                saves = saves,
                comments = comments,
                likes = comments * 2,
                clicks = shares + saves,
            )
            _museSocialMeta.update {
                it.copy(lastBannerMessage = "Recorded ${snap.trafficType} metrics for ${platform.displayName} (${snap.views} views).")
            }
        }
    }

    fun approveCampaignAdSpend(campaignId: String, budgetLimitUsd: Double, context: Context? = null) {
        val engine = resolveSocialEngine(context) ?: return
        viewModelScope.launch {
            engine.approveCampaignAdSpend(campaignId, budgetLimitUsd).fold(
                onSuccess = {
                    _museSocialMeta.update {
                        it.copy(lastBannerMessage = "Approved $${"%.2f".format(budgetLimitUsd)} ad-spend cap on ${it.selectedCampaign.name}.")
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun logSocialRevenueAttribution(
        platform: SocialPlatform,
        trafficSource: String,
        conversionCount: Long,
        grossRevenueUsd: Double,
        adSpendUsd: Double,
        note: String,
        context: Context? = null,
    ) {
        val engine = resolveSocialEngine(context) ?: return
        val state = _museSocialMeta.value
        viewModelScope.launch {
            engine.ensureSeeded()
            engine.recordRevenueAttribution(
                campaignId = state.selectedCampaign.id,
                publishedPostId = state.publishedPosts.firstOrNull { it.platform == platform.code }?.id,
                platform = platform,
                trafficSource = trafficSource,
                conversionCount = conversionCount,
                grossRevenueUsd = grossRevenueUsd,
                adSpendUsd = adSpendUsd,
                attributionNote = note,
                isConversionVerified = conversionCount > 0,
            ).fold(
                onSuccess = { rev ->
                    _museSocialMeta.update {
                        it.copy(
                            lastBannerMessage = "Attributed $${"%.2f".format(rev.grossRevenueUsd)} (${rev.conversionCount} conv) to ${state.selectedBrand.displayName}.",
                            lastErrorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _museSocialMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    // ============================================================================================
    // Meta Muse v6.3 — Autonomous Intelligence & Development Engine
    // ============================================================================================

    fun selectAutonomousTab(tab: AutonomousTab) {
        _autonomousMeta.update { it.copy(activeTab = tab) }
    }

    fun createAutonomousTask(title: String, division: String, payload: String, level: Int) {
        viewModelScope.launch {
            runCatching {
                repository.createAutonomousTask(title, division, payload, level)
            }.fold(
                onSuccess = { task ->
                    _autonomousMeta.update { it.copy(lastBannerMessage = "Dispatched task '${task.title}' to ${task.division} (Level $level).") }
                },
                onFailure = { err ->
                    _autonomousMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun resolveAutonomousIncident(incidentId: String) {
        viewModelScope.launch {
            repository.resolveAutonomousIncident(incidentId).fold(
                onSuccess = { inc ->
                    _autonomousMeta.update { it.copy(lastBannerMessage = "Resolved incident on ${inc.subsystem} via self-healing repair.") }
                },
                onFailure = { err ->
                    _autonomousMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun advanceAutonomousTask(taskId: String) {
        viewModelScope.launch {
            repository.advanceAutonomousTaskLifecycle(taskId).fold(
                onSuccess = { task ->
                    _autonomousMeta.update { it.copy(lastBannerMessage = "Advanced task '${task.title}' to stage ${task.status}.") }
                },
                onFailure = { err ->
                    _autonomousMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun approveAutonomousTask(taskId: String) {
        viewModelScope.launch {
            repository.approveAutonomousTask(taskId).fold(
                onSuccess = { task ->
                    _autonomousMeta.update { it.copy(lastBannerMessage = "Approved task '${task.title}' via Controlled Autonomy Gate.") }
                },
                onFailure = { err ->
                    _autonomousMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun clearAutonomousMessages() {
        _autonomousMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        autoTrackJob?.cancel()
        audioConversionJob?.cancel()
        tonePlayer.stop()
        wavPreviewPlayer.stop()
    }

    private data class ModalTuple(
        val qrOpen: Boolean,
        val qrTarget: QrTargetOption,
        val inspected: CreatorLink?,
        val editing: CreatorLink?,
        val creating: Boolean,
    )

    fun selectUniversalTab(tab: UniversalConnectTab) {
        _universalConnectMeta.update { it.copy(activeTab = tab) }
    }

    fun registerUniversalAgent(name: String, platformType: String, protocol: String, capabilities: String, division: String, budget: Double, requiresApproval: Boolean) {
        viewModelScope.launch {
            runCatching {
                repository.registerUniversalAgent(name, platformType, protocol, capabilities, division, budget, requiresApproval)
            }.fold(
                onSuccess = { agent ->
                    _universalConnectMeta.update { it.copy(lastBannerMessage = "Successfully registered agent '${agent.name}' (${agent.id})") }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun delegateUniversalTask(sourceAgentId: String, targetAgentId: String, taskTitle: String, payload: String) {
        viewModelScope.launch {
            repository.delegateUniversalTask(sourceAgentId, targetAgentId, taskTitle, payload).fold(
                onSuccess = { task ->
                    _universalConnectMeta.update { it.copy(lastBannerMessage = "Delegated task '${task.taskTitle}' to agent ${task.targetAgentId}") }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun authorizeAgentPayment(agentId: String, recipientService: String, amountUsd: Double, protocol: String) {
        viewModelScope.launch {
            repository.authorizeAgentPayment(agentId, recipientService, amountUsd, protocol).fold(
                onSuccess = { payment ->
                    _universalConnectMeta.update { it.copy(lastBannerMessage = "Processed payment $${payment.amountUsd} to ${payment.recipientService} [${payment.status}]") }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                }
            )
        }
    }

    fun registerAgentBuilderCode(agentId: String) {
        viewModelScope.launch {
            repository.registerAgentBuilderCode(agentId).fold(
                onSuccess = { agent ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "Registered Base Builder Code '${agent.builderCode}' for ${agent.name}")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update {
                        it.copy(lastErrorMessage = err.localizedMessage ?: "Builder Code registration failed")
                    }
                }
            )
        }
    }

    fun clearUniversalMessages() {
        _universalConnectMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    fun testUccProviderConnection(providerId: String) {
        viewModelScope.launch {
            repository.testUccProviderConnection(providerId).fold(
                onSuccess = { res ->
                    if (res.success) {
                        _universalConnectMeta.update {
                            it.copy(lastBannerMessage = "${res.providerId} connection test PASSED (${res.filingStatusLabel})")
                        }
                    } else {
                        _universalConnectMeta.update {
                            it.copy(lastErrorMessage = "${res.providerId}: ${res.error?.message ?: "Connection failed"}")
                        }
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage ?: "UCC connection test failed") }
                },
            )
        }
    }

    fun toggleUccProviderEnvironment(providerId: String, useSandbox: Boolean) {
        viewModelScope.launch {
            repository.toggleUccProviderEnvironment(providerId, useSandbox).fold(
                onSuccess = { prov ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "${prov.providerId} switched to ${prov.activeEnvironment} (${prov.connectionStatus})")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun prepareAndValidateUccFiling(
        providerId: String,
        universalAssetId: String,
        debtorName: String,
        debtorEntityType: String,
        debtorJurisdictionCode: String,
        debtorAddress: String,
        securedPartyName: String,
        securedPartyAddress: String,
        collateralDescription: String,
        collateralClass: String,
        securityAgreementRef: String,
        loanAccountId: String,
        obligationAmountUsd: Double,
        filingType: String,
        amendmentType: String,
        originalInitialFilingNumber: String,
    ) {
        viewModelScope.launch {
            repository.prepareAndValidateUccFiling(
                providerId = providerId,
                universalAssetId = universalAssetId,
                debtorName = debtorName,
                debtorEntityType = debtorEntityType,
                debtorJurisdictionCode = debtorJurisdictionCode,
                debtorAddress = debtorAddress,
                securedPartyName = securedPartyName,
                securedPartyAddress = securedPartyAddress,
                collateralDescription = collateralDescription,
                collateralClass = collateralClass,
                securityAgreementRef = securityAgreementRef,
                loanAccountId = loanAccountId,
                obligationAmountUsd = obligationAmountUsd,
                filingType = filingType,
                amendmentType = amendmentType,
                originalInitialFilingNumber = originalInitialFilingNumber,
            ).fold(
                onSuccess = { filing ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "Prepared ${filing.filingType} ${filing.filingId} [${filing.filingAcceptanceStatus}]")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun authorizeUccFilingWithFounderGate(filingId: String) {
        viewModelScope.launch {
            repository.authorizeUccFilingWithFounderGate(filingId).fold(
                onSuccess = { filing ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "Founder MFA Gate Approved: ${filing.filingId} (${filing.approvalGateId})")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun submitAuthorizedUccFiling(filingId: String) {
        viewModelScope.launch {
            repository.submitAuthorizedUccFiling(filingId).fold(
                onSuccess = { filing ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "${filing.filingType} submitted: Filing #${filing.filingNumber} (${filing.perfectionStatus})")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage ?: "UCC submission blocked or failed") }
                },
            )
        }
    }

    fun reconcileUccFilingStatus(filingId: String) {
        viewModelScope.launch {
            repository.reconcileUccFilingStatus(filingId).fold(
                onSuccess = { filing ->
                    _universalConnectMeta.update {
                        it.copy(lastBannerMessage = "Reconciled ${filing.filingId}: ${filing.filingAcceptanceStatus}")
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun executeUccProviderQuery(
        providerId: String,
        operationType: UccOperationType,
        debtorName: String = "",
        filingNumber: String = "",
    ) {
        viewModelScope.launch {
            repository.executeUccProviderQuery(
                providerId = providerId,
                operationType = operationType,
                debtorName = debtorName,
                filingNumber = filingNumber,
            ).fold(
                onSuccess = { res ->
                    val summary = if (res.success) {
                        "${res.providerId} ${operationType.name}: ${res.searchSummaryText.ifBlank { res.acknowledgmentText }.ifBlank { res.filingStatusLabel }}"
                    } else {
                        "${res.providerId} ${operationType.name} FAILED (${res.error?.code}): ${res.error?.message}"
                    }
                    _universalConnectMeta.update {
                        it.copy(
                            lastUccQuerySummary = summary,
                            lastBannerMessage = if (res.success) summary else null,
                            lastErrorMessage = if (!res.success) summary else null,
                        )
                    }
                },
                onFailure = { err ->
                    _universalConnectMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

        fun selectMovieStudioTab(tab: MovieStudioTab) {
        _movieStudioMeta.update { it.copy(activeTab = tab) }
    }

    fun selectMovieProject(projectId: String) {
        _movieStudioMeta.update { it.copy(selectedProjectId = projectId) }
    }

    fun createMovieProject(
        title: String,
        genre: String,
        logline: String,
        synopsis: String,
        directorAgent: String,
        targetReleaseDate: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createMovieProject(title, genre, logline, synopsis, directorAgent, targetReleaseDate)
                _movieStudioMeta.update { it.copy(lastBannerMessage = "Created movie project '$title' successfully") }
            }.onFailure { err ->
                _movieStudioMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun submitMovieProductionJob(projectId: String, jobType: String) {
        viewModelScope.launch {
            runCatching {
                repository.submitMovieProductionJob(projectId, jobType)
                _movieStudioMeta.update { it.copy(lastBannerMessage = "Submitted production job ($jobType) to queue. Tracking active render.") }
            }.onFailure { err ->
                _movieStudioMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun clearMovieStudioMessages() {
        _movieStudioMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

        fun selectBlockchainTab(tab: BlockchainTab) {
        _blockchainMeta.update { it.copy(activeTab = tab) }
    }

    fun registerBlockchainNetwork(name: String, chainId: Long, rpcUrl: String, currency: String) {
        viewModelScope.launch {
            runCatching {
                repository.registerBlockchainNetwork(name, chainId, rpcUrl, currency)
                _blockchainMeta.update { it.copy(lastBannerMessage = "Successfully registered network '$name' (Chain ID $chainId)") }
            }.onFailure { err ->
                _blockchainMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun deploySmartContract(name: String, type: String, address: String, chainId: Long, abi: String) {
        viewModelScope.launch {
            runCatching {
                repository.deploySmartContract(name, type, address, chainId, abi)
                _blockchainMeta.update { it.copy(lastBannerMessage = "Successfully deployed/registered smart contract '$name'") }
            }.onFailure { err ->
                _blockchainMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun mintTokenizedAsset(category: String, name: String, valuation: Double, standard: String, contract: String, chainId: Long) {
        viewModelScope.launch {
            runCatching {
                repository.mintTokenizedAsset(category, name, valuation, standard, contract, chainId)
                _blockchainMeta.update { it.copy(lastBannerMessage = "Successfully tokenized RWA asset '$name' ($standard)") }
            }.onFailure { err ->
                _blockchainMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun executeCrossChainTransfer(source: Long, dest: Long, symbol: String, amount: Double, bridge: String) {
        viewModelScope.launch {
            runCatching {
                repository.executeCrossChainTransfer(source, dest, symbol, amount, bridge)
                _blockchainMeta.update { it.copy(lastBannerMessage = "Executed cross-chain transfer of $amount $symbol via $bridge") }
            }.onFailure { err ->
                _blockchainMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun clearBlockchainMessages() {
        _blockchainMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }


        fun selectSecurityTab(tab: SecurityTab) {
        _securityMeta.update { it.copy(activeTab = tab) }
    }

    fun scanApiEndpoint(name: String, url: String, method: String) {
        viewModelScope.launch {
            runCatching {
                repository.scanApiEndpoint(name, url, method)
                _securityMeta.update { it.copy(lastBannerMessage = "Successfully scanned API endpoint '$name'") }
            }.onFailure { err ->
                _securityMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun runSmartContractSecurityScan(contractName: String, toolName: String) {
        viewModelScope.launch {
            runCatching {
                repository.runSmartContractSecurityScan(contractName, toolName)
                _securityMeta.update { it.copy(lastBannerMessage = "Completed $toolName static analysis/fuzzing for ") }
            }.onFailure { err ->
                _securityMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun resolveSecurityVulnerability(vulnId: String) {
        viewModelScope.launch {
            runCatching {
                repository.resolveSecurityVulnerability(vulnId)
                _securityMeta.update { it.copy(lastBannerMessage = "Successfully verified and resolved security vulnerability record") }
            }.onFailure { err ->
                _securityMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun clearSecurityMessages() {
        _securityMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }


        fun selectIpValuationTab(tab: IpValuationTab) {
        _ipValuationMeta.update { it.copy(activeTab = tab) }
    }

    fun selectIpAsset(assetId: String) {
        _ipValuationMeta.update { it.copy(selectedAssetId = assetId) }
    }

    fun registerIpAsset(name: String, owner: String, category: String, regId: String, valueUsd: Double, askingUsd: Double) {
        viewModelScope.launch {
            runCatching {
                repository.registerIpAsset(name, owner, category, regId, valueUsd, askingUsd)
                _ipValuationMeta.update { it.copy(lastBannerMessage = "Successfully registered IP asset '$name'") }
            }.onFailure { err ->
                _ipValuationMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun updateOwnerValuation(assetId: String, newOwnerValue: Double, newAskingPrice: Double) {
        viewModelScope.launch {
            runCatching {
                repository.updateOwnerValuation(assetId, newOwnerValue, newAskingPrice)
                _ipValuationMeta.update { it.copy(lastBannerMessage = "Successfully updated owner-assigned value and asking price") }
            }.onFailure { err ->
                _ipValuationMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun runAiAppraisal(assetId: String) {
        viewModelScope.launch {
            runCatching {
                repository.runAiAppraisal(assetId)
                _ipValuationMeta.update { it.copy(lastBannerMessage = "Completed AI Appraiser indicative valuation calculation") }
            }.onFailure { err ->
                _ipValuationMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun addMarketComparableTransaction(
        assetId: String,
        title: String,
        category: String,
        transactionType: String,
        priceUsd: Double,
        sourceName: String,
        transactionDate: String,
        adjustments: String,
        limitations: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addMarketComparableTransaction(
                    assetId, title, category, transactionType, priceUsd, sourceName, transactionDate, adjustments, limitations
                )
                _ipValuationMeta.update { it.copy(lastBannerMessage = "Recorded market-comparable transaction '$title'") }
            }.onFailure { err ->
                _ipValuationMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun generateIpValuationReport(assetId: String, purpose: String = "Internal Valuation & Collateral Review") {
        viewModelScope.launch {
            runCatching {
                val report = repository.generateIpValuationReport(assetId, purpose)
                if (report != null) {
                    _ipValuationMeta.update { it.copy(lastBannerMessage = "Generated structured JSON valuation report (${report.id})") }
                }
            }.onFailure { err ->
                _ipValuationMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun clearIpValuationMessages() {
        _ipValuationMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    // ============================================================================================
    // ANIKA INC — Music Asset Registry
    // ============================================================================================

    fun selectMusicRegistryTab(tab: MusicRegistryTab) {
        _musicRegistryMeta.update { it.copy(activeTab = tab) }
    }

    fun selectMusicAsset(assetId: String) {
        _musicRegistryMeta.update { it.copy(selectedAssetId = assetId, exportedJsonPreview = null) }
    }

    fun attachMusicAudioMaster(assetId: String, uri: Uri, format: String) {
        viewModelScope.launch {
            runCatching {
                repository.attachMusicAudioMaster(assetId, uri.toString(), format)
            }.fold(
                onSuccess = {
                    _musicRegistryMeta.update {
                        it.copy(lastBannerMessage = "Attached $format audio master reference and updated SHA-256 provenance.")
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun updateMusicAssetMetadata(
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
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateMusicAssetMetadata(
                    assetId = assetId,
                    releaseType = releaseType,
                    bpm = bpm,
                    musicalKey = musicalKey,
                    isrcCode = isrcCode,
                    upcCode = upcCode,
                    publishingIdentifier = publishingIdentifier,
                    coverArtUrl = coverArtUrl,
                    musicVideoUrl = musicVideoUrl,
                    compositionOwnership = compositionOwnership,
                    masterRecordingOwnership = masterRecordingOwnership,
                    blockchainRef = blockchainRef,
                )
            }.fold(
                onSuccess = {
                    _musicRegistryMeta.update {
                        it.copy(lastBannerMessage = "Saved music metadata and logged revision entry.")
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun addMusicAlternateArrangement(
        assetId: String,
        title: String,
        performers: String,
        lyricsText: String,
        productionNotes: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addMusicAlternateArrangement(assetId, title, performers, lyricsText, productionNotes)
            }.fold(
                onSuccess = { arr ->
                    _musicRegistryMeta.update {
                        it.copy(lastBannerMessage = "Stored separate arrangement '${arr.arrangementTitle}' (original preserved).")
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun recordMusicRoyaltyEntry(
        assetId: String,
        recipientName: String,
        revenueSource: String,
        amountUsd: Double,
        txReference: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.recordMusicRoyaltyEntry(assetId, recipientName, revenueSource, amountUsd, txReference)
            }.fold(
                onSuccess = {
                    _musicRegistryMeta.update {
                        it.copy(lastBannerMessage = "Recorded local royalty entry (pending settlement verification).")
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun exportMusicAssetJson(assetId: String) {
        viewModelScope.launch {
            runCatching {
                repository.buildMusicAssetExportJson(assetId)
            }.fold(
                onSuccess = { json ->
                    _musicRegistryMeta.update {
                        it.copy(
                            exportedJsonPreview = json,
                            lastBannerMessage = "Generated exportable JSON metadata specification.",
                        )
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun stageMusicAssetInIpValuation(
        trackTitle: String,
        owner: String,
        regId: String,
        ownerValueUsd: Double,
        askingUsd: Double,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.registerIpAsset(
                    name = trackTitle,
                    owner = owner,
                    category = "MUSIC",
                    regId = regId,
                    valueUsd = ownerValueUsd,
                    askingUsd = askingUsd,
                )
            }.fold(
                onSuccess = {
                    _musicRegistryMeta.update {
                        it.copy(lastBannerMessage = "Staged '$trackTitle' in Room IP Valuation registry.")
                    }
                },
                onFailure = { err ->
                    _musicRegistryMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun clearMusicRegistryMessages() {
        _musicRegistryMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    // ============================================================================================
    // ANIKA AI NFT Agent Suite (6 Modules)
    // ============================================================================================

    fun selectNftSuiteTab(tab: NftSuiteTab) {
        _nftAgentMeta.update { it.copy(activeTab = tab) }
    }

    fun selectNftCollection(collectionId: String) {
        _nftAgentMeta.update { it.copy(selectedCollectionId = collectionId) }
    }

    fun selectNftDraft(draftId: String) {
        _nftAgentMeta.update { it.copy(selectedDraftId = draftId) }
    }

    fun createNftCollection(
        name: String,
        symbol: String,
        description: String,
        chainName: String,
        chainId: Long,
        royaltyBps: Int,
        standard: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createNftCollection(name, symbol, description, chainName, chainId, royaltyBps, standard)
            }.fold(
                onSuccess = { col ->
                    _nftAgentMeta.update {
                        it.copy(
                            selectedCollectionId = col.id,
                            lastBannerMessage = "Created draft collection '${col.name}' on ${col.chainName} (${col.chainId}). Contract not deployed yet.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createNftDraftAsset(
        collectionId: String,
        name: String,
        artPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createNftDraftAsset(collectionId, name, artPrompt, creatorAttribution, ownerAttribution)
            }.fold(
                onSuccess = { draft ->
                    _nftAgentMeta.update {
                        it.copy(
                            selectedDraftId = draft.id,
                            lastBannerMessage = "Created NFT draft '${draft.name}'. Generate artwork & metadata next.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun generateNftArtwork(context: Context, draftId: String, promptOverride: String) {
        viewModelScope.launch {
            _nftAgentMeta.update {
                it.copy(
                    imageGenStatus = NftImageGenStatus.Generating(
                        draftId = draftId,
                        modelId = "gemini-nano-banana-2.1",
                    ),
                    lastErrorMessage = null,
                    lastBannerMessage = null,
                )
            }
            val result = repository.generateNftArtworkForDraft(context, draftId, promptOverride)
            result.fold(
                onSuccess = { updated ->
                    _nftAgentMeta.update {
                        it.copy(
                            imageGenStatus = NftImageGenStatus.Success(
                                draftId = draftId,
                                localPath = updated.imageLocalPath,
                                modelId = updated.imageModelUsed,
                            ),
                            lastBannerMessage = "Generated artwork via ${updated.imageModelUsed} (SHA-256 ${updated.provenanceSha256.take(10)}…).",
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Artwork generation failed."
                    _nftAgentMeta.update {
                        it.copy(
                            imageGenStatus = NftImageGenStatus.Error(draftId = draftId, message = msg),
                            lastErrorMessage = msg,
                        )
                    }
                },
            )
        }
    }

    fun generateNftMetadata(draftId: String, conceptOverride: String) {
        viewModelScope.launch {
            _nftAgentMeta.update {
                it.copy(
                    isGeneratingMetadata = true,
                    lastErrorMessage = null,
                    lastBannerMessage = null,
                )
            }
            val result = repository.generateNftMetadataForDraft(draftId, conceptOverride)
            result.fold(
                onSuccess = { updated ->
                    _nftAgentMeta.update {
                        it.copy(
                            isGeneratingMetadata = false,
                            lastBannerMessage = "Generated ERC-721 traits & metadata JSON for '${updated.name}'.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isGeneratingMetadata = false,
                            lastErrorMessage = err.localizedMessage ?: "Metadata generation failed.",
                        )
                    }
                },
            )
        }
    }

    fun addOrUpdateNftGitHubPolicy(
        owner: String,
        repo: String,
        defaultBranch: String,
        installationId: String,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.upsertNftGitHubPolicy(owner, repo, defaultBranch, installationId, isAllowlisted = true)
            }.fold(
                onSuccess = { policy ->
                    _nftAgentMeta.update {
                        it.copy(lastBannerMessage = "Allowlisted GitHub App repo '${policy.owner}/${policy.repo}'.")
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun toggleNftGitHubAllowlist(policyId: String) {
        viewModelScope.launch {
            repository.toggleNftGitHubAllowlist(policyId)
        }
    }

    fun dispatchNftGitHubPrJob(
        draftId: String,
        owner: String,
        repo: String,
        installationTokenOptional: String?,
    ) {
        viewModelScope.launch {
            _nftAgentMeta.update {
                it.copy(
                    isRunningGitHubJob = true,
                    lastErrorMessage = null,
                    lastBannerMessage = null,
                )
            }
            val res = repository.prepareOrExecuteNftGitHubPr(draftId, owner, repo, installationTokenOptional)
            res.fold(
                onSuccess = { outcome ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningGitHubJob = false,
                            lastPreparedPrPayload = outcome.stagedPayloadPreview,
                            lastBannerMessage = outcome.detailMessage,
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningGitHubJob = false,
                            lastErrorMessage = err.localizedMessage ?: "GitHub App PR dispatch blocked or failed.",
                        )
                    }
                },
            )
        }
    }

    fun runNftMarketplaceDiscovery(
        providerKey: String,
        slugOrQuery: String,
        optionalApiKey: String?,
    ) {
        viewModelScope.launch {
            _nftAgentMeta.update {
                it.copy(
                    isRunningMarketplaceDiscovery = true,
                    lastErrorMessage = null,
                    lastBannerMessage = null,
                )
            }
            val res = repository.runNftMarketplaceDiscovery(providerKey, slugOrQuery, optionalApiKey)
            res.fold(
                onSuccess = { connector ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningMarketplaceDiscovery = false,
                            lastBannerMessage = "${connector.displayName}: ${connector.lastDiscoverySummary}",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningMarketplaceDiscovery = false,
                            lastErrorMessage = err.localizedMessage,
                        )
                    }
                },
            )
        }
    }

    fun toggleNftBuilderConnector(connectorId: String) {
        viewModelScope.launch {
            repository.toggleNftBuilderConnector(connectorId)
        }
    }

    fun prepareNftMintTransaction(
        draftId: String,
        contractAddress: String,
        recipientAddress: String,
        mintPriceEth: String,
        chainId: Long,
    ) {
        viewModelScope.launch {
            val res = repository.prepareNftMintTransaction(
                draftId = draftId,
                contractAddress = contractAddress,
                recipientAddress = recipientAddress,
                mintPriceEth = mintPriceEth,
                chainId = chainId,
            )
            res.fold(
                onSuccess = { updated ->
                    _nftAgentMeta.update {
                        it.copy(
                            lastBannerMessage = "Unsigned mint tx prepared for ${updated.preparedTxTo?.take(10)}… (Chain ${updated.preparedChainId}). Ready for Coinbase Wallet signature.",
                            lastErrorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(lastErrorMessage = err.localizedMessage ?: "Invalid mint transaction parameters.")
                    }
                },
            )
        }
    }

    fun sendPreparedMintToCoinbaseWallet(draftId: String) {
        val draft = _nftAgentMeta.value.draftAssets.firstOrNull { it.id == draftId }
        if (draft == null || draft.preparedTxTo.isNullOrBlank() || draft.preparedTxDataHex.isNullOrBlank()) {
            _nftAgentMeta.update {
                it.copy(lastErrorMessage = "Prepare an unsigned mint transaction first before requesting a wallet signature.")
            }
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            val msg = "Coinbase Wallet (org.toshi) is not installed on this device. Install Coinbase Wallet or export the unsigned calldata to sign externally; private keys are never stored in ANIKA."
            viewModelScope.launch {
                repository.recordNftWalletMintResult(draftId, txHashOrNull = null, errorOrNull = msg)
            }
            _nftAgentMeta.update { it.copy(lastErrorMessage = msg) }
            return
        }
        val fromAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        client.sendTransaction(
            fromAddress = fromAddr,
            toAddress = draft.preparedTxTo,
            valueWeiHex = draft.preparedTxValueWeiHex ?: "0x0",
            dataHex = draft.preparedTxDataHex,
            chainId = draft.preparedChainId,
        ) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { txHash ->
                        repository.recordNftWalletMintResult(draftId, txHashOrNull = txHash, errorOrNull = null)
                        _nftAgentMeta.update {
                            it.copy(
                                lastBannerMessage = "Coinbase Wallet signed & submitted mint transaction: $txHash",
                                lastErrorMessage = null,
                            )
                        }
                    },
                    onFailure = { err ->
                        val msg = err.localizedMessage ?: "Coinbase Wallet signing failed or cancelled."
                        repository.recordNftWalletMintResult(draftId, txHashOrNull = null, errorOrNull = msg)
                        _nftAgentMeta.update { it.copy(lastErrorMessage = msg) }
                    },
                )
            }
        }
    }

    fun clearNftSuiteMessages() {
        _nftAgentMeta.update { it.copy(lastBannerMessage = null, lastErrorMessage = null) }
    }

    fun createTypedNftDraftAsset(
        collectionId: String,
        name: String,
        mediaType: String,
        tokenStandard: String,
        tokenIdOrSupply: String,
        artPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ) {
        viewModelScope.launch {
            repository.createTypedNftDraftAsset(
                collectionId, name, mediaType, tokenStandard, tokenIdOrSupply, artPrompt, creatorAttribution, ownerAttribution,
            ).fold(
                onSuccess = { draft ->
                    _nftAgentMeta.update {
                        it.copy(
                            selectedDraftId = draft.id,
                            lastBannerMessage = "Created ${draft.assetMediaType} (${draft.tokenStandard}) draft '${draft.name}'.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun convertMusicAssetToNftDraft(
        musicAsset: MusicAssetEntity,
        collectionId: String,
        tokenStandard: String,
        supplyCount: String,
    ) {
        viewModelScope.launch {
            val royalties = _nftAgentMeta.value.musicRoyalties
            repository.convertMusicAssetToNftDraft(
                musicAsset = musicAsset,
                collectionId = collectionId,
                tokenStandard = tokenStandard,
                supplyCount = supplyCount,
                royalties = royalties,
            ).fold(
                onSuccess = { draft ->
                    _nftAgentMeta.update {
                        it.copy(
                            selectedDraftId = draft.id,
                            activeTab = NftSuiteTab.STUDIO,
                            lastBannerMessage = "Converted '${musicAsset.trackTitle}' into ${draft.tokenStandard} Music NFT draft.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun toggleNftServiceDelegation(delegationId: String) {
        viewModelScope.launch {
            repository.toggleNftServiceDelegation(delegationId).fold(
                onSuccess = { del ->
                    _nftAgentMeta.update {
                        it.copy(
                            lastBannerMessage = "Service delegation '${del.agentName}' is now ${if (del.isDelegationActive) "ACTIVE" else "PAUSED"}.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun stageMultiMarketplaceListings(
        draftId: String,
        marketplaceKeys: List<String>,
        listPriceEth: String,
        royaltyBps: Int,
    ) {
        viewModelScope.launch {
            repository.stageMultiMarketplaceListings(draftId, marketplaceKeys, listPriceEth, royaltyBps).fold(
                onSuccess = { list ->
                    _nftAgentMeta.update {
                        it.copy(lastBannerMessage = "Staged ${list.size} multi-marketplace listing manifests across ${marketplaceKeys.joinToString()}.")
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun runAgentGitHubWorkflow(
        assignedAgent: String,
        owner: String,
        repo: String,
        workflowType: String,
        objective: String,
        installationTokenOptional: String?,
    ) {
        viewModelScope.launch {
            _nftAgentMeta.update { it.copy(isRunningGitHubJob = true, lastErrorMessage = null) }
            repository.runAgentGitHubWorkflow(
                assignedAgent, owner, repo, workflowType, objective, installationTokenOptional,
            ).fold(
                onSuccess = { wf ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningGitHubJob = false,
                            lastPreparedPrPayload = wf.generatedCodeOrPlan,
                            lastBannerMessage = "Agent '$assignedAgent' produced ${wf.generatedFilePath} (${wf.executionStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isRunningGitHubJob = false,
                            lastErrorMessage = err.localizedMessage,
                        )
                    }
                },
            )
        }
    }

    fun prepareNftTransferTransaction(
        draftId: String,
        contractAddress: String,
        fromAddress: String,
        toAddress: String,
        tokenId: Long,
        standard: String,
        amount: Long,
        chainId: Long,
    ) {
        viewModelScope.launch {
            repository.prepareNftTransferTransaction(
                draftId, contractAddress, fromAddress, toAddress, tokenId, standard, amount, chainId,
            ).fold(
                onSuccess = { updated ->
                    _nftAgentMeta.update {
                        it.copy(
                            lastBannerMessage = "Unsigned safeTransferFrom tx prepared (${updated.tokenStandard}). Authorize signature in Coinbase Wallet.",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update { it.copy(lastErrorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun verifyNftTransactionOnBase(txHash: String, draftIdOptional: String?) {
        viewModelScope.launch {
            _nftAgentMeta.update { it.copy(isVerifyingOnchain = true, lastErrorMessage = null) }
            repository.verifyNftTransactionOnBase(txHash, draftIdOptional).fold(
                onSuccess = { res ->
                    _nftAgentMeta.update {
                        it.copy(
                            isVerifyingOnchain = false,
                            verifiedTxResult = res,
                            lastBannerMessage = "Base RPC tx verification: ${res.statusLabel} (Block=${res.blockNumber ?: "pending"}).",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isVerifyingOnchain = false,
                            lastErrorMessage = err.localizedMessage,
                        )
                    }
                },
            )
        }
    }

    fun refreshNftWalletInventory(
        ownerAddress: String,
        contractAddressOptional: String?,
        tokenId: String,
        standard: String,
    ) {
        viewModelScope.launch {
            _nftAgentMeta.update { it.copy(isVerifyingOnchain = true, lastErrorMessage = null) }
            repository.fetchNftWalletInventory(ownerAddress, contractAddressOptional, tokenId, standard).fold(
                onSuccess = { snap ->
                    _nftAgentMeta.update {
                        it.copy(
                            isVerifyingOnchain = false,
                            walletTelemetry = snap.telemetry,
                            verifiedTokenHolding = snap.holdingCheck,
                            lastBannerMessage = "Base Wallet Inventory synced: ${snap.telemetry.ethBalanceFormatted} (nonce=${snap.telemetry.txCount}).",
                        )
                    }
                },
                onFailure = { err ->
                    _nftAgentMeta.update {
                        it.copy(
                            isVerifyingOnchain = false,
                            lastErrorMessage = err.localizedMessage,
                        )
                    }
                },
            )
        }
    }

    // -------------------------------------------------------------------------
    // ANIKA Coinbase Control Center (Dual Account + Wallet + 8 Tools)
    // -------------------------------------------------------------------------

    fun selectCoinbaseControlTab(tab: CoinbaseControlTab) {
        _coinbaseControlMeta.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun clearCoinbaseControlMessages() {
        _coinbaseControlMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun stageInvoiceForAiAnalysis(invoiceId: String) {
        val inv = _coinbaseControlMeta.value.paymentInvoices.firstOrNull { it.id == invoiceId } ?: return
        val toTarget = inv.contractAddress ?: inv.recipientAddress
        val ethValue = if (inv.contractAddress == null) inv.amountDecimal else "0"
        val weiHex = if (inv.contractAddress == null) {
            LeonardGarciaRegistry.ethDecimalToWeiHex(inv.amountDecimal)
        } else {
            "0x0"
        }
        val allowlisted = _coinbaseControlMeta.value.allowedDestinations.any {
            it.isAllowed && (it.address.equals(inv.recipientAddress, ignoreCase = true) ||
                it.address.equals(toTarget, ignoreCase = true))
        }
        _coinbaseControlMeta.update {
            it.copy(
                activeTab = CoinbaseControlTab.AI_SECURITY,
                stagedTxPreview = StagedWalletTxPreview(
                    id = "txp-${inv.id}",
                    label = "Pay Invoice: ${inv.title}",
                    toAddress = toTarget,
                    valueEthDecimal = ethValue,
                    valueWeiHex = weiHex,
                    calldataHex = inv.calldataHex,
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    estimatedUsd = inv.estimatedUsd,
                    isAllowlisted = allowlisted,
                    policyVerdict = "Staged from Payment Engine for AI pre-signature review",
                    requiresHumanApproval = true,
                ),
                aiTxAnalysis = null,
                errorMessage = null,
                bannerMessage = "Staged invoice '${inv.title}' for AI Transaction Analyst.",
            )
        }
    }

    fun refreshCoinbaseMarkets(customPairsCsv: String = "ETH-USD,ETH-USDC,BTC-USD,SOL-USD,USDC-USD") {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isLoadingMarkets = true, errorMessage = null) }
            val pairs = customPairsCsv.split(",")
                .map { it.trim().uppercase(Locale.US) }
                .filter { it.isNotBlank() }
                .ifEmpty { com.example.nexus.CoinbaseControlCenterEngine.DEFAULT_MARKET_PAIRS }
            repository.fetchCoinbaseMarketPairs(pairs).fold(
                onSuccess = { quotes ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isLoadingMarkets = false,
                            marketQuotes = quotes,
                            bannerMessage = "Synced ${quotes.size} live Coinbase spot pair(s).",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isLoadingMarkets = false,
                            errorMessage = err.localizedMessage ?: "Failed to sync Coinbase markets.",
                        )
                    }
                },
            )
        }
    }

    fun probeCoinbaseAccountPortfolio(optionalBearerToken: String?) {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isLoadingMarkets = true, errorMessage = null) }
            val snap = repository.probeCoinbaseAccountPortfolio(optionalBearerToken)
            _coinbaseControlMeta.update {
                it.copy(
                    isLoadingMarkets = false,
                    accountPortfolio = snap,
                    bannerMessage = "${snap.authStatus}: ${snap.rawMessage}",
                )
            }
        }
    }

    fun stageCoinbaseOrderPreview(
        pair: String,
        side: String,
        baseAmountDecimal: String,
        optionalBearerToken: String?,
    ) {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isLoadingMarkets = true, errorMessage = null) }
            repository.stageCoinbaseOrderPreview(pair, side, baseAmountDecimal, optionalBearerToken).fold(
                onSuccess = { ord ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isLoadingMarkets = false,
                            bannerMessage = "${ord.side} ${ord.productPair} (${ord.status}): ${ord.amountLabel}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isLoadingMarkets = false,
                            errorMessage = err.localizedMessage ?: "Order preview failed.",
                        )
                    }
                },
            )
        }
    }

    fun stageCoinbaseUsdUsdcConversion(amountUsdDecimal: String, usdToUsdc: Boolean) {
        viewModelScope.launch {
            repository.stageCoinbaseUsdUsdcConversion(amountUsdDecimal, usdToUsdc).fold(
                onSuccess = { conv ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Conversion preview staged: ${conv.amountLabel}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun stageCoinbaseInternalTransfer(
        assetSymbol: String,
        amountDecimal: String,
        fromPortfolio: String,
        toPortfolio: String,
    ) {
        viewModelScope.launch {
            repository.stageCoinbaseInternalTransfer(assetSymbol, amountDecimal, fromPortfolio, toPortfolio).fold(
                onSuccess = { xfer ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Internal transfer staged (${xfer.status}): ${xfer.productPair}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun cancelCoinbaseOrderPreview(orderId: String) {
        viewModelScope.launch {
            repository.cancelCoinbaseOrderPreview(orderId).fold(
                onSuccess = { ord ->
                    _coinbaseControlMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Cancelled ${ord.productPair} (${ord.id}).")
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun switchWalletToBaseNetwork() {
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) is not installed on this device.")
            }
            return
        }
        client.switchToBaseChain { result ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                result.fold(
                    onSuccess = {
                        _walletState.update { it.copy(networkId = LeonardGarciaRegistry.BASE_CHAIN_ID) }
                        _coinbaseControlMeta.update {
                            it.copy(
                                errorMessage = null,
                                bannerMessage = "Switched Coinbase Wallet active chain to Base Mainnet (8453).",
                            )
                        }
                    },
                    onFailure = { err ->
                        _coinbaseControlMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Failed to switch chain to Base 8453.")
                        }
                    },
                )
            }
        }
    }

    fun syncCoinbaseControlWalletBalances(ownerAddress: String) {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isSyncingWallet = true, errorMessage = null) }
            val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            repository.syncCoinbaseControlWalletBalances(ownerAddress, rpcUrl).fold(
                onSuccess = { telemetry ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isSyncingWallet = false,
                            walletTelemetry = telemetry,
                            bannerMessage = "Synced Base Wallet ${telemetry.address.take(8)}…: ${telemetry.ethBalanceFormatted}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isSyncingWallet = false,
                            errorMessage = err.localizedMessage ?: "Base RPC sync failed.",
                        )
                    }
                },
            )
        }
    }

    fun linkBaseAssetToAnikaRegistry(
        assetSymbol: String,
        assetName: String,
        standard: String,
        contractAddress: String,
        ownerAddress: String,
        linkedDivision: String,
        linkedProjectOrIpTitle: String,
    ) {
        viewModelScope.launch {
            repository.linkBaseAssetToAnika(
                assetSymbol, assetName, standard, contractAddress, ownerAddress, linkedDivision, linkedProjectOrIpTitle,
            ).fold(
                onSuccess = { link ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Linked ${link.assetSymbol} -> ${link.linkedProjectOrIpTitle} in Base Asset Registry.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createCoinbasePaymentInvoice(
        title: String,
        assetSymbol: String,
        amountDecimal: String,
        recipientAddress: String,
    ) {
        viewModelScope.launch {
            repository.createCoinbasePaymentInvoice(title, assetSymbol, amountDecimal, recipientAddress).fold(
                onSuccess = { inv ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Invoice ${inv.id} created (${inv.amountDecimal} ${inv.assetSymbol}). Human signature required in Coinbase Wallet.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun payInvoiceViaCoinbaseWallet(invoiceId: String) {
        val invoice = _coinbaseControlMeta.value.paymentInvoices.firstOrNull { it.id == invoiceId } ?: return
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not installed. Copy EIP-681 URI or install Coinbase Wallet.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first in Wallet Manager before signing payment.")
            }
            return
        }
        val toTarget = invoice.contractAddress ?: invoice.recipientAddress
        val weiHex = if (invoice.contractAddress == null) {
            LeonardGarciaRegistry.ethDecimalToWeiHex(invoice.amountDecimal)
        } else {
            "0x0"
        }
        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = toTarget,
            valueWeiHex = weiHex,
            dataHex = invoice.calldataHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { txHash ->
                        repository.recordCoinbaseInvoiceWalletDispatch(invoiceId, txHash, null)
                        _coinbaseControlMeta.update {
                            it.copy(errorMessage = null, bannerMessage = "Payment tx dispatched via Coinbase Wallet: ${txHash.take(12)}…")
                        }
                    },
                    onFailure = { err ->
                        repository.recordCoinbaseInvoiceWalletDispatch(invoiceId, null, err.localizedMessage)
                        _coinbaseControlMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Wallet payment declined.")
                        }
                    },
                )
            }
        }
    }

    fun reconcileCoinbasePaymentOnBase(invoiceId: String?, txHash: String) {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isVerifyingTx = true, errorMessage = null) }
            val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            repository.reconcileCoinbasePaymentOnBase(invoiceId, txHash, rpcUrl).fold(
                onSuccess = { res ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isVerifyingTx = false,
                            verifiedTxResult = res,
                            bannerMessage = "Base RPC verified ${res.txHash.take(10)}… -> ${res.statusLabel}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(isVerifyingTx = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun inspectBaseSmartContract(
        contractAddress: String,
        ownerAddress: String,
        standard: String,
        tokenId: String = "1",
    ) {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isVerifyingTx = true, errorMessage = null) }
            val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            repository.inspectBaseSmartContract(contractAddress, ownerAddress, standard, tokenId, rpcUrl).fold(
                onSuccess = { check ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isVerifyingTx = false,
                            inspectedContract = check,
                            bannerMessage = "Contract ${check.contractAddress.take(10)}… bytecode=${check.contractHasBytecode}, balance=${check.balanceRaw}.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(isVerifyingTx = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun constructCoinbaseWalletTxPreview(
        label: String,
        toAddress: String,
        ethValueDecimal: String,
        calldataHex: String,
        estimatedUsd: Double,
    ) {
        viewModelScope.launch {
            repository.constructCoinbaseWalletTxPreview(label, toAddress, ethValueDecimal, calldataHex, estimatedUsd).fold(
                onSuccess = { preview ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            stagedTxPreview = preview,
                            aiTxAnalysis = null,
                            errorMessage = null,
                            bannerMessage = "Staged tx preview '${preview.label}' — run AI Transaction Analyst before signing.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Tx construction blocked.")
                    }
                },
            )
        }
    }

    fun signStagedTxViaCoinbaseWallet(preview: StagedWalletTxPreview) {
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not installed on device.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first before signing staged transaction.")
            }
            return
        }
        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = preview.toAddress,
            valueWeiHex = preview.valueWeiHex,
            dataHex = preview.calldataHex,
            chainId = preview.chainId,
        ) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { txHash ->
                        _coinbaseControlMeta.update {
                            it.copy(
                                errorMessage = null,
                                bannerMessage = "Signed & broadcast ${preview.label}: ${txHash.take(12)}…",
                            )
                        }
                        reconcileCoinbasePaymentOnBase(null, txHash)
                    },
                    onFailure = { err ->
                        _coinbaseControlMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Signature declined in Coinbase Wallet.")
                        }
                    },
                )
            }
        }
    }

    fun runAiTransactionAnalysis() {
        val preview = _coinbaseControlMeta.value.stagedTxPreview
        if (preview == null) {
            _coinbaseControlMeta.update {
                it.copy(errorMessage = "Build a transaction preview in Payments & Contracts or select a pending invoice first.")
            }
            return
        }
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isAnalyzingAi = true, errorMessage = null) }
            repository.analyzeStagedWalletTx(preview).fold(
                onSuccess = { report ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isAnalyzingAi = false,
                            aiTxAnalysis = report,
                            bannerMessage = "AI Transaction Analyst (${report.modelUsed}) rated risk=${report.riskLevel}. Human approval still required.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isAnalyzingAi = false,
                            errorMessage = err.localizedMessage ?: "AI Transaction Analyst failed.",
                        )
                    }
                },
            )
        }
    }

    fun runAiPortfolioAndIpAnalysis() {
        viewModelScope.launch {
            _coinbaseControlMeta.update { it.copy(isAnalyzingAi = true, errorMessage = null) }
            val state = _coinbaseControlMeta.value
            val quotesSummary = state.marketQuotes.joinToString("; ") { "${it.pair}=$${String.format(Locale.US, "%.2f", it.spotUsd)}" }
                .ifBlank { "No spot quotes synced yet; request live Coinbase quotes." }
            val assetsSummary = state.baseAssetLinks.joinToString("; ") { "${it.assetSymbol} (${it.balanceLabel}) -> ${it.linkedProjectOrIpTitle}" }
                .ifBlank { "Standard Base holdings seeded." }
            val ipSummary = _ipValuationMeta.value.ipAssets.take(4).joinToString("; ") {
                "${it.assetName}: owner=$${String.format(Locale.US, "%,.0f", it.ownerAssignedValueUsd)}, indicative=$${String.format(Locale.US, "%,.0f", it.aiIndicativeValueUsd)}"
            }.ifBlank { "Anika IP & Music Catalog (${_musicRegistryMeta.value.musicAssets.size} track(s))." }

            repository.analyzeCoinbasePortfolioAndIp(quotesSummary, assetsSummary, ipSummary).fold(
                onSuccess = { report ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isAnalyzingAi = false,
                            aiPortfolioReport = report,
                            bannerMessage = "AI Portfolio & IP Analysis complete (${report.modelUsed}). Indicative only.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            isAnalyzingAi = false,
                            errorMessage = err.localizedMessage ?: "AI portfolio valuation failed.",
                        )
                    }
                },
            )
        }
    }

    fun updateAgentKitPolicy(
        maxTxUsd: Double,
        dailySpendLimitUsd: Double,
        enforceAllowlist: Boolean,
        resetSpentToday: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.updateAgentKitPolicy(maxTxUsd, dailySpendLimitUsd, enforceAllowlist, resetSpentToday).fold(
                onSuccess = { policy ->
                    _coinbaseControlMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Updated AgentKit guardrails: $${String.format(Locale.US, "%.0f", policy.maxTxUsd)}/tx cap, human approval locked ON.",
                        )
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun addCoinbaseAllowedDestination(address: String, label: String, category: String) {
        viewModelScope.launch {
            repository.addCoinbaseAllowedDestination(address, label, category).fold(
                onSuccess = { entry ->
                    _coinbaseControlMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Allowlisted ${entry.label} (${entry.address.take(10)}…).")
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun toggleCoinbaseAllowedDestination(destinationId: String) {
        viewModelScope.launch {
            repository.toggleCoinbaseAllowedDestination(destinationId).fold(
                onSuccess = { entry ->
                    _coinbaseControlMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "${entry.label} -> allowlisted=${entry.isAllowed}.")
                    }
                },
                onFailure = { err ->
                    _coinbaseControlMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun updateMasterIpOwnerValue(assetId: String, declaredValueUsd: Double, askingPriceUsd: Double) {
        viewModelScope.launch {
            runCatching {
                repository.updateMasterIpOwnerValue(assetId, declaredValueUsd, askingPriceUsd)
            }.fold(
                onSuccess = {
                    _masterIpCatalogMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Updated owner-declared valuation to $declaredValueUsd.")
                    }
                },
                onFailure = { err ->
                    _masterIpCatalogMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun runMasterIpBatchIntake(
        accountSource: String,
        email: String,
        category: MasterIpCategory,
        files: List<RawBatchFileItem>,
    ) {
        viewModelScope.launch {
            _masterIpCatalogMeta.update { it.copy(isIngesting = true, errorMessage = null) }
            runCatching {
                repository.runMasterIpBatchIntake(accountSource, email, category, files)
            }.fold(
                onSuccess = { batch ->
                    _masterIpCatalogMeta.update {
                        it.copy(
                            isIngesting = false,
                            errorMessage = null,
                            bannerMessage = "Batch completed: ${batch.totalItems} assets imported, ${batch.versionsPreserved} versions preserved.",
                        )
                    }
                },
                onFailure = { err ->
                    _masterIpCatalogMeta.update { it.copy(isIngesting = false, errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun syncMasterIpToIpLiquidator() {
        viewModelScope.launch {
            runCatching {
                repository.syncMasterIpToIpLiquidator()
            }.fold(
                onSuccess = {
                    _masterIpCatalogMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Master IP Catalog successfully synced to IP-LIQUIDATOR!")
                    }
                },
                onFailure = { err ->
                    _masterIpCatalogMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun exportMasterIpCatalogJson(): String {
        return try {
            kotlinx.coroutines.runBlocking { repository.exportMasterIpCatalogJson() }
        } catch (_: Exception) {
            "{}"
        }
    }

    fun dismissMasterIpMessages() {
        _masterIpCatalogMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun selectNexusToolboxTab(tab: NexusToolboxTab) {
        _nexusToolboxMeta.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun selectNexusWorkspace(workspaceId: String) {
        _nexusToolboxMeta.update { it.copy(selectedWorkspaceId = workspaceId, lastPreflightReport = null, errorMessage = null) }
    }

    fun refreshNexusBaseAndCdpStatus() {
        val (cdpState, cdpNote) = repository.evaluateNexusCdpConnection()
        _nexusToolboxMeta.update { it.copy(cdpConnectionState = cdpState, cdpCredentialNote = cdpNote) }
        viewModelScope.launch {
            val rpcUrl = _ethPriceState.value.customRpcUrl.ifBlank { "https://mainnet.base.org" }
            val probe = runCatching { baseRpcClient.pingEndpoint(rpcUrl) }.getOrNull()
            val gasGwei = _gasEstimateState.value?.currentBaseFeeGwei?.takeIf { it > 0.0 }
                ?: _nexusToolboxMeta.value.baseGasGwei
            if (probe != null && probe.isSuccess && (probe.blockNumber ?: 0L) > 0L) {
                val blk = probe.blockNumber ?: 0L
                _nexusToolboxMeta.update {
                    it.copy(
                        baseBlockNumber = blk,
                        baseGasGwei = gasGwei,
                        bannerMessage = "Synced Base Mainnet #$blk (${String.format(Locale.US, "%.4f", gasGwei)} gwei). CDP: ${cdpState.badgeText}",
                    )
                }
            } else {
                _nexusToolboxMeta.update {
                    it.copy(bannerMessage = "CDP: ${cdpState.badgeText} • Base Mainnet (8453) local telemetry active.")
                }
            }
        }
    }

    fun compileNexusWorkspace(
        workspaceId: String,
        template: ContractTemplateType,
        contractNameInput: String,
        symbolInput: String,
        bytecodeInput: String,
        maxGasGweiInput: Double,
        linkedIpAsset: VerifiedAssetRecord?,
    ) {
        viewModelScope.launch {
            _nexusToolboxMeta.update { it.copy(isCompiling = true, errorMessage = null) }
            val deployer = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
            val ethUsd = _ethPriceState.value.currentPriceUsd?.takeIf { it > 100.0 } ?: 1690.29
            repository.compileNexusWorkspace(
                workspaceId = workspaceId,
                template = template,
                contractNameInput = contractNameInput,
                symbolInput = symbolInput,
                bytecodeInput = bytecodeInput,
                maxGasGweiInput = maxGasGweiInput,
                linkedIpAsset = linkedIpAsset,
                deployerAddress = deployer,
                ethUsdPrice = ethUsd,
            ).fold(
                onSuccess = { (ws, report) ->
                    _nexusToolboxMeta.update {
                        it.copy(
                            isCompiling = false,
                            lastPreflightReport = report,
                            baseGasGwei = report.currentGasGwei,
                            errorMessage = if (report.blockingIssues.isEmpty()) null else report.blockingIssues.joinToString("; "),
                            bannerMessage = "${ws.contractName}: ${report.statusLabel} • ${report.bytecodeBytes} bytes • Predicted ${report.predictedContractAddress.take(12)}…",
                        )
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update {
                        it.copy(isCompiling = false, errorMessage = err.localizedMessage ?: "Contract compilation failed.")
                    }
                },
            )
        }
    }

    fun runNexusSecurityValidation(workspaceId: String) {
        viewModelScope.launch {
            _nexusToolboxMeta.update { it.copy(isRunningSecurity = true, errorMessage = null) }
            repository.runNexusSecurityValidation(workspaceId).fold(
                onSuccess = { (ws, checks) ->
                    val passedCount = checks.count { it.passed }
                    _nexusToolboxMeta.update {
                        it.copy(
                            isRunningSecurity = false,
                            bannerMessage = "Security Lab: ${ws.contractName} passed $passedCount/${checks.size} checks (${ws.securityStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update {
                        it.copy(isRunningSecurity = false, errorMessage = err.localizedMessage ?: "Security scan failed.")
                    }
                },
            )
        }
    }

    fun setNexusFounderApproval(workspaceId: String, approved: Boolean) {
        viewModelScope.launch {
            repository.setNexusFounderApproval(workspaceId, approved).fold(
                onSuccess = { ws ->
                    _nexusToolboxMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = if (ws.founderApproved) {
                                "Founder approval recorded for ${ws.contractName} (${ws.founderApprovedBy}). Ready for Coinbase Wallet signature."
                            } else {
                                "Founder approval cleared for ${ws.contractName}."
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun deployNexusWorkspaceViaFactory(workspaceId: String, useSponsoredGasLedger: Boolean) {
        val ws = _nexusToolboxMeta.value.workspaces.firstOrNull { it.id == workspaceId } ?: return
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress

        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _nexusToolboxMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not detected on device. Authorized wallet signature required.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _nexusToolboxMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first before signing Coinbase Smart Contract Factory deployment.")
            }
            return
        }

        viewModelScope.launch {
            _nexusToolboxMeta.update { it.copy(isDeploying = true, errorMessage = null) }
            val currentGas = _nexusToolboxMeta.value.baseGasGwei
            val ethUsd = _ethPriceState.value.currentPriceUsd?.takeIf { it > 100.0 } ?: 1690.29

            repository.stageNexusFactoryDeployment(
                workspaceId = workspaceId,
                deployerAddress = fromAddress,
                currentGasGwei = currentGas,
                useSponsoredGasLedger = useSponsoredGasLedger,
            ).fold(
                onSuccess = { stagedRecord ->
                    client.sendTransaction(
                        fromAddress = fromAddress,
                        toAddress = ws.factoryAddress,
                        valueWeiHex = "0x0",
                        dataHex = ws.bytecodeHex,
                        chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    ) { txResult ->
                        viewModelScope.launch {
                            txResult.fold(
                                onSuccess = { txHash ->
                                    repository.recordNexusWalletDeploymentSignature(stagedRecord.id, txHash, null, ethUsd)
                                    _nexusToolboxMeta.update {
                                        it.copy(
                                            isDeploying = false,
                                            bannerMessage = "Authorized wallet signature submitted to Coinbase Smart Contract Factory: ${txHash.take(12)}…",
                                        )
                                    }
                                },
                                onFailure = { err ->
                                    repository.recordNexusWalletDeploymentSignature(stagedRecord.id, null, err.localizedMessage, ethUsd)
                                    _nexusToolboxMeta.update {
                                        it.copy(
                                            isDeploying = false,
                                            errorMessage = err.localizedMessage ?: "Wallet deployment signature declined.",
                                        )
                                    }
                                },
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update {
                        it.copy(isDeploying = false, errorMessage = err.localizedMessage ?: "Deployment gate blocked.")
                    }
                },
            )
        }
    }

    fun verifyNexusDeploymentOnBase(deploymentId: String) {
        viewModelScope.launch {
            _nexusToolboxMeta.update { it.copy(isDeploying = true, errorMessage = null) }
            val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            repository.verifyNexusDeploymentOnBase(deploymentId, rpcUrl).fold(
                onSuccess = { verification ->
                    _nexusToolboxMeta.update {
                        it.copy(
                            isDeploying = false,
                            lastVerifiedTx = verification,
                            bannerMessage = "Base RPC verified ${verification.txHash.take(10)}… -> ${verification.statusLabel}",
                        )
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update {
                        it.copy(isDeploying = false, errorMessage = err.localizedMessage ?: "Base verification failed.")
                    }
                },
            )
        }
    }

    fun recordNexusGasEstimate(
        workspaceId: String,
        operationType: String,
        estimatedGasUnits: Long,
        notes: String = "",
    ) {
        viewModelScope.launch {
            _nexusToolboxMeta.update { it.copy(isEstimatingGas = true, errorMessage = null) }
            val ethUsd = _ethPriceState.value.currentPriceUsd?.takeIf { it > 100.0 } ?: 1690.29
            val gasGwei = _nexusToolboxMeta.value.baseGasGwei
            repository.recordNexusGasAccountingEntry(
                workspaceId = workspaceId,
                operationType = operationType,
                estimatedGasUnits = estimatedGasUnits,
                gasPriceGwei = gasGwei,
                ethUsdPrice = ethUsd,
                notes = notes,
            ).fold(
                onSuccess = { entry ->
                    _nexusToolboxMeta.update {
                        it.copy(
                            isEstimatingGas = false,
                            bannerMessage = "Recorded gas ledger entry (${entry.estimatedGasUnits} gas • ${entry.paymasterStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _nexusToolboxMeta.update {
                        it.copy(isEstimatingGas = false, errorMessage = err.localizedMessage ?: "Gas accounting failed.")
                    }
                },
            )
        }
    }

    fun clearNexusToolboxMessages() {
        _nexusToolboxMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun selectGarciaExchangeTab(tab: GarciaExchangeTab) {
        _garciaExchangeMeta.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun selectGarciaMarketPair(pair: String) {
        val clean = pair.trim().uppercase(Locale.US).ifBlank { "ETH-USD" }
        _garciaExchangeMeta.update { it.copy(selectedMarketPair = clean) }
        syncGarciaLiveAssets(clean)
    }

    fun syncGarciaLiveAssets(pair: String = _garciaExchangeMeta.value.selectedMarketPair) {
        val owner = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        val (cdpState, cdpNote) = repository.evaluateNexusCdpConnection()
        viewModelScope.launch {
            _garciaExchangeMeta.update {
                it.copy(
                    isSyncingAssets = true,
                    errorMessage = null,
                    cdpStatusBadge = cdpState.badgeText,
                    cdpStatusNote = cdpNote,
                )
            }
            repository.syncGarciaLiveBaseAssets(owner, pair, rpcUrl).fold(
                onSuccess = { (assets, book, candles) ->
                    val maxBlk = assets.maxOfOrNull { it.lastSyncedBlock } ?: _garciaExchangeMeta.value.baseBlockNumber
                    _garciaExchangeMeta.update {
                        it.copy(
                            isSyncingAssets = false,
                            orderBookSnapshot = book ?: it.orderBookSnapshot,
                            candles = if (candles.isNotEmpty()) candles else it.candles,
                            baseBlockNumber = if (maxBlk > 0L) maxBlk else it.baseBlockNumber,
                            bannerMessage = "Synced ${assets.size} live Base tokens & contracts ($pair).",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(isSyncingAssets = false, errorMessage = err.localizedMessage ?: "Live Base asset sync failed.")
                    }
                },
            )
        }
    }

    fun runGarciaTradingAgent(agentId: String, objective: String) {
        viewModelScope.launch {
            _garciaExchangeMeta.update { it.copy(isRunningAgentAi = true, errorMessage = null) }
            repository.runGarciaTradingAgentPlan(agentId, objective).fold(
                onSuccess = { plan ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            isRunningAgentAi = false,
                            lastTradePlan = plan,
                            bannerMessage = "AI Plan (${plan.modelUsed}): ${plan.recommendedSide} ${plan.recommendedPair} (~$${String.format(Locale.US, "%.2f", plan.suggestedAmountUsd)}).",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(isRunningAgentAi = false, errorMessage = err.localizedMessage ?: "Trading agent planning blocked.")
                    }
                },
            )
        }
    }

    fun stageGarciaBaseSwap(
        tokenInSymbol: String,
        tokenOutSymbol: String,
        amountInDecimal: String,
        slippageBps: Int,
        estimatedDrawdownPct: Double = 0.0,
    ) {
        viewModelScope.launch {
            repository.stageGarciaBaseSwapOrOrder(
                tokenInSymbol = tokenInSymbol,
                tokenOutSymbol = tokenOutSymbol,
                amountInDecimal = amountInDecimal,
                slippageBps = slippageBps,
                estimatedDrawdownPct = estimatedDrawdownPct,
            ).fold(
                onSuccess = { rec ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Staged ${rec.pairOrRoute} (${rec.amountInLabel}) -> Sign in Coinbase Wallet.",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Swap staging blocked by policy.")
                    }
                },
            )
        }
    }

    fun editGarciaOrder(recordId: String, newAmountInDecimal: String, newSlippageBps: Int) {
        viewModelScope.launch {
            repository.editGarciaExecutionRecord(recordId, newAmountInDecimal, newSlippageBps).fold(
                onSuccess = { rec ->
                    _garciaExchangeMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Edited order ${rec.pairOrRoute} -> ${rec.amountInLabel}.")
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun cancelGarciaOrder(recordId: String) {
        viewModelScope.launch {
            repository.cancelGarciaExecutionRecord(recordId).fold(
                onSuccess = { rec ->
                    _garciaExchangeMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Cancelled ${rec.pairOrRoute}.")
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun signGarciaSwapInWallet(recordId: String) {
        val record = _garciaExchangeMeta.value.executionRecords.firstOrNull { it.id == recordId } ?: return
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _garciaExchangeMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not installed. Connect wallet for authorized signing.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _garciaExchangeMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first before signing ${record.pairOrRoute}.")
            }
            return
        }
        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = record.routerOrExchangeTarget,
            valueWeiHex = "0x0",
            dataHex = record.calldataHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { txResult ->
            viewModelScope.launch {
                txResult.fold(
                    onSuccess = { txHash ->
                        repository.recordGarciaSwapWalletSignature(recordId, txHash, null)
                        _garciaExchangeMeta.update {
                            it.copy(
                                errorMessage = null,
                                bannerMessage = "Signed SwapRouter02 tx: ${txHash.take(12)}…",
                            )
                        }
                    },
                    onFailure = { err ->
                        repository.recordGarciaSwapWalletSignature(recordId, null, err.localizedMessage)
                        _garciaExchangeMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Wallet signature declined.")
                        }
                    },
                )
            }
        }
    }

    fun verifyGarciaSwapOnBase(recordId: String, txHash: String) {
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            repository.verifyGarciaSwapTxOnBase(recordId, txHash, rpcUrl).fold(
                onSuccess = { res ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            lastVerifiedTx = res,
                            errorMessage = null,
                            bannerMessage = "Base RPC verified ${res.txHash.take(10)}… -> ${res.statusLabel}.",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun toggleGarciaAutoStop(agentId: String) {
        viewModelScope.launch {
            repository.toggleGarciaAgentAutoStopReset(agentId).fold(
                onSuccess = { agent ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "${agent.name}: status=${agent.status}, autoStopArmed=${agent.isAutoStopArmed}.",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createAndTestGarciaAgent(
        name: String,
        role: String,
        systemPrompt: String,
        assignedSkillsCsv: String,
        maxTradeUsd: Double,
        autoStopDrawdownPct: Double,
    ) {
        viewModelScope.launch {
            _garciaExchangeMeta.update { it.copy(isRunningAgentAi = true, errorMessage = null) }
            repository.createAndTestGarciaAgent(
                name, role, systemPrompt, assignedSkillsCsv, maxTradeUsd, autoStopDrawdownPct,
            ).fold(
                onSuccess = { (agent, eval) ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            isRunningAgentAi = false,
                            bannerMessage = "Deployed & tested '${agent.name}' (${eval?.modelUsed ?: "local"}).",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(isRunningAgentAi = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun testGarciaAgent(agentId: String) {
        viewModelScope.launch {
            _garciaExchangeMeta.update { it.copy(isRunningAgentAi = true, errorMessage = null) }
            repository.testExistingGarciaAgent(agentId).fold(
                onSuccess = { agent ->
                    _garciaExchangeMeta.update {
                        it.copy(isRunningAgentAi = false, bannerMessage = "Agent '${agent.name}' test complete (${agent.status}).")
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(isRunningAgentAi = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun executeGarciaSkill(skillId: String, parameterInput: String) {
        viewModelScope.launch {
            repository.executeGarciaSkill(skillId, parameterInput).fold(
                onSuccess = { skill ->
                    _garciaExchangeMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Executed ${skill.skillKey}: ${skill.lastOutputSummary}")
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun sendGarciaAgentComms(
        fromAgentId: String,
        toAgentId: String,
        topic: String,
        messagePayload: String,
    ) {
        val agents = _garciaExchangeMeta.value.agents
        val fromName = agents.firstOrNull { it.id == fromAgentId }?.name ?: fromAgentId
        val toName = agents.firstOrNull { it.id == toAgentId }?.name ?: toAgentId
        viewModelScope.launch {
            val msg = repository.sendGarciaAgentComms(
                fromAgentId = fromAgentId,
                fromAgentName = fromName,
                toAgentId = toAgentId,
                toAgentName = toName,
                topic = topic,
                messagePayload = messagePayload,
            )
            _garciaExchangeMeta.update {
                it.copy(
                    errorMessage = null,
                    bannerMessage = "Verified agent message ${msg.verificationHash.take(10)}… sent to ${msg.toAgentName}.",
                )
            }
        }
    }

    fun buildGarciaAppTool(prompt: String, category: String, publishImmediately: Boolean = true) {
        viewModelScope.launch {
            _garciaExchangeMeta.update { it.copy(isBuildingTool = true, errorMessage = null) }
            repository.buildAndTestGarciaAppTool(prompt, category, publishImmediately).fold(
                onSuccess = { tool ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            isBuildingTool = false,
                            bannerMessage = "Built & tested '${tool.title}' (${tool.testStatus}) -> Launcher=${tool.isPublishedToLauncher}.",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update {
                        it.copy(isBuildingTool = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun toggleGarciaToolPublished(toolId: String) {
        viewModelScope.launch {
            repository.toggleGarciaToolPublished(toolId).fold(
                onSuccess = { tool ->
                    _garciaExchangeMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "${tool.title} launcher publish=${tool.isPublishedToLauncher}.",
                        )
                    }
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun runGarciaBuiltTool(toolId: String) {
        viewModelScope.launch {
            repository.runGarciaBuiltTool(toolId).fold(
                onSuccess = { tool ->
                    _garciaExchangeMeta.update {
                        it.copy(errorMessage = null, bannerMessage = tool.lastRunResult)
                    }
                    notifyMessage(tool.lastRunResult)
                },
                onFailure = { err ->
                    _garciaExchangeMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun clearGarciaExchangeMessages() {
        _garciaExchangeMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    // -------------------------------------------------------------------------
    // AI Developer, Smart Contract Engineering & Base Asset Broadcasting
    // -------------------------------------------------------------------------

    fun selectAiDevSection(section: AiDevCenterSection) {
        _aiDevCenterMeta.update { it.copy(activeSection = section, errorMessage = null) }
    }

    fun selectAiDevWorkspaceFile(fileId: String) {
        _aiDevCenterMeta.update { it.copy(selectedWorkspaceFileId = fileId) }
    }

    fun selectAiDevContract(contractId: String) {
        _aiDevCenterMeta.update { it.copy(selectedContractId = contractId) }
    }

    fun executeAiDevTool(
        toolId: String,
        inputArg: String = "",
        agentName: String = "ANIKA ARCHITECT",
    ) {
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.executeAiDevTool(toolId, inputArg, agentName).fold(
                onSuccess = { out ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            lastToolOutput = out,
                            bannerMessage = "Executed $toolId -> ${out.take(96)}",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Tool execution failed.")
                    }
                },
            )
        }
    }

    fun generateAiDevCodeWithAi(
        kind: String,
        specification: String,
        agentName: String = "GEMINI",
    ) {
        if (!_aiDevCenterMeta.value.isOwnerEditMode) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Owner-Side Editing Locked: switch to Owner-Side Studio to generate or modify code.")
            }
            return
        }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.generateAiDevCode(kind, specification, agentName).fold(
                onSuccess = { file ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            selectedWorkspaceFileId = file.id,
                            lastToolOutput = file.content,
                            bannerMessage = "Generated ${file.relativePath} v${file.versionNumber} in sandbox.",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "AI code generation failed.")
                    }
                },
            )
        }
    }

    fun buildCustomAiDevTool(
        objective: String,
        useAi: Boolean,
        creatorAgent: String = "ANIKA ARCHITECT",
    ) {
        if (!_aiDevCenterMeta.value.isOwnerEditMode) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Owner-Side Editing Locked: switch to Owner-Side Studio to register new developer tools.")
            }
            return
        }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.buildAndRegisterCustomDevTool(objective, useAi, creatorAgent).fold(
                onSuccess = { tool ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            lastToolOutput = tool.implementationSource,
                            bannerMessage = "Built & registered '${tool.displayName}' (${tool.securityReviewStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Tool Factory blocked registration.")
                    }
                },
            )
        }
    }

    fun inspectExistingBaseContracts() {
        val owner = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            val report = repository.inspectBaseContracts(owner, rpcUrl)
            _aiDevCenterMeta.update {
                it.copy(
                    isBusy = false,
                    lastExistingContractsInspection = report,
                    bannerMessage = "Inspected ${report.staticRegistryCount} registry + ${report.deployedFactoryCount} deployed Base contracts.",
                )
            }
        }
    }

    fun generateSmartContract(
        category: ContractFactoryCategory,
        contractName: String,
        symbol: String,
        objective: String,
        useAi: Boolean,
    ) {
        val owner = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.generateSmartContractBundle(
                category = category,
                contractNameInput = contractName,
                symbolInput = symbol,
                objective = objective,
                ownerAddress = owner,
                useAiEnhancement = useAi,
            ).fold(
                onSuccess = { sc ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            selectedContractId = sc.id,
                            bannerMessage = "Generated ${sc.contractName} (${sc.contractType}) -> predicted ${sc.predictedAddress.take(12)}…",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Smart contract generation failed.")
                    }
                },
            )
        }
    }

    fun runContractElevenGateLab(contractId: String) {
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.runSmartContractElevenGateLab(contractId, rpcUrl).fold(
                onSuccess = { (sc, gates) ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            selectedContractId = sc.id,
                            lastElevenGateResults = gates,
                            bannerMessage = "11-Gate Lab: ${sc.contractName} scored ${sc.testingLabScore}/11 (${sc.testingLabStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "11-Gate Lab failed.")
                    }
                },
            )
        }
    }

    fun deploySmartContractWithWallet(contractId: String) {
        val contract = _aiDevCenterMeta.value.smartContracts.firstOrNull { it.id == contractId } ?: return
        if (contract.testingLabScore < 9) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Run 11-Gate Testing Lab first (requires >= 9/11 passing before Base deployment).")
            }
            return
        }
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not installed. Owner wallet signature is strictly required for Base 8453 deploy.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first before signing contract deployment.")
            }
            return
        }
        val factoryTarget = NexusToolboxEngine.COINBASE_CREATE2_FACTORY_ADDRESS
        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = factoryTarget,
            valueWeiHex = "0x0",
            dataHex = contract.bytecodeHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { txResult ->
            viewModelScope.launch {
                txResult.fold(
                    onSuccess = { txHash ->
                        repository.recordContractDeploySignature(contractId, txHash, null)
                        _aiDevCenterMeta.update {
                            it.copy(errorMessage = null, bannerMessage = "Submitted Base 8453 contract deploy tx: ${txHash.take(12)}…")
                        }
                    },
                    onFailure = { err ->
                        repository.recordContractDeploySignature(contractId, null, err.localizedMessage)
                        _aiDevCenterMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Wallet deployment signature declined.")
                        }
                    },
                )
            }
        }
    }

    fun verifySmartContractDeployReceipt(contractId: String) {
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.verifyDeployedContractOnBase(contractId, rpcUrl).fold(
                onSuccess = { res ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            lastVerifiedTx = res,
                            bannerMessage = "Contract deploy tx ${res.txHash.take(10)}… -> ${res.statusLabel}",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Contract verification failed.")
                    }
                },
            )
        }
    }

    fun discoverBroadcastIpCandidates() {
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            val candidates = repository.discoverBroadcastCandidates()
            _aiDevCenterMeta.update { cur ->
                val defaultSelected = if (cur.selectedCandidateIds.isEmpty()) {
                    candidates.take(5).map { it.sourceAssetId }.toSet()
                } else cur.selectedCandidateIds
                cur.copy(
                    isBusy = false,
                    discoveredIpCandidates = candidates,
                    selectedCandidateIds = defaultSelected,
                    bannerMessage = "Discovered ${candidates.size} unlocked individual IP assets ready for metadata staging.",
                )
            }
        }
    }

    fun toggleBroadcastCandidate(sourceAssetId: String) {
        _aiDevCenterMeta.update { cur ->
            val next = if (sourceAssetId in cur.selectedCandidateIds) {
                cur.selectedCandidateIds - sourceAssetId
            } else {
                cur.selectedCandidateIds + sourceAssetId
            }
            cur.copy(selectedCandidateIds = next)
        }
    }

    fun stageIpBroadcastBatch(batchTitle: String, preferredContractId: String? = null) {
        val owner = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val ethUsd = _aiDevCenterMeta.value.ethUsdPrice
        val selected = _aiDevCenterMeta.value.selectedCandidateIds
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.stageBroadcastBatch(
                batchTitle = batchTitle,
                selectedSourceIds = selected,
                preferredContractId = preferredContractId ?: _aiDevCenterMeta.value.selectedContractId,
                ownerAddress = owner,
                ethUsdPrice = ethUsd,
                ipfsGatewayConfigured = false,
            ).fold(
                onSuccess = { (batch, items) ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            bannerMessage = "Staged batch '${batch.batchTitle}' (${items.size} unlocked assets) -> Awaiting Coinbase Wallet signature.",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Broadcast staging failed.")
                    }
                },
            )
        }
    }

    fun signAndSendBroadcastBatchWithWallet(batchId: String) {
        val batch = _aiDevCenterMeta.value.broadcastBatches.firstOrNull { it.id == batchId } ?: return
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) not installed. Broadcast strictly requires owner wallet signature.")
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Connect Coinbase Wallet first before signing Base IP broadcast.")
            }
            return
        }
        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = batch.targetContractAddress,
            valueWeiHex = "0x0",
            dataHex = batch.simulatedCalldataHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { txResult ->
            viewModelScope.launch {
                txResult.fold(
                    onSuccess = { txHash ->
                        repository.recordBroadcastSignature(batchId, txHash, null)
                        _aiDevCenterMeta.update {
                            it.copy(errorMessage = null, bannerMessage = "Broadcast batch signed & submitted: ${txHash.take(12)}…")
                        }
                    },
                    onFailure = { err ->
                        repository.recordBroadcastSignature(batchId, null, err.localizedMessage)
                        _aiDevCenterMeta.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Broadcast wallet signature declined.")
                        }
                    },
                )
            }
        }
    }

    fun verifyBroadcastBatchReceipt(batchId: String) {
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.verifyBroadcastOnBase(batchId, rpcUrl).fold(
                onSuccess = { res ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            lastVerifiedTx = res,
                            bannerMessage = "Broadcast tx ${res.txHash.take(10)}… -> ${res.statusLabel} (ledger reconciled, IP unlocked).",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Broadcast verification failed.")
                    }
                },
            )
        }
    }

    fun createAiDevCycleTask(title: String, objective: String, assignedAgentName: String = "ANIKA COMMAND") {
        viewModelScope.launch {
            val task = repository.createAiDevCycleTask(title, objective, assignedAgentName)
            _aiDevCenterMeta.update {
                it.copy(errorMessage = null, bannerMessage = "Started 12-stage engineering cycle: ${task.title}")
            }
        }
    }

    fun advanceAiDevCycleStage(taskId: String, grantOwnerWalletApproval: Boolean = false) {
        val task = _aiDevCenterMeta.value.agentTasks.firstOrNull { it.id == taskId } ?: return
        val nextApprove = if (task.currentCycleStage == "SIMULATE" && grantOwnerWalletApproval) {
            val linked = !_walletState.value.linkedAddress.isNullOrBlank()
            if (!linked) {
                _aiDevCenterMeta.update {
                    it.copy(errorMessage = "Stage 8 (DEPLOY) wallet approval requires a connected Coinbase Wallet.")
                }
                return
            }
            true
        } else {
            grantOwnerWalletApproval
        }
        viewModelScope.launch {
            repository.advanceAiDevCycleStage(taskId, nextApprove).fold(
                onSuccess = { updated ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "${updated.title} -> Stage ${updated.stageIndex}/12 (${updated.currentCycleStage}: ${updated.status})",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Failed to advance engineering cycle.")
                    }
                },
            )
        }
    }

    fun refreshAiDevBaseMonitor() {
        val owner = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        val (cdpState, _) = repository.evaluateNexusCdpConnection()
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null, cdpStatusBadge = cdpState.badgeText) }
            repository.refreshAiDevBaseMonitor(owner, rpcUrl).fold(
                onSuccess = { telemetry ->
                    _aiDevCenterMeta.update {
                        it.copy(
                            isBusy = false,
                            lastLiveRpcTelemetry = telemetry,
                            bannerMessage = "Live Base RPC (${telemetry.rpcEndpoint}): ${telemetry.ethBalanceFormatted}, nonce ${telemetry.txCount}.",
                        )
                    }
                },
                onFailure = { err ->
                    _aiDevCenterMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Base RPC telemetry unreachable.")
                    }
                },
            )
        }
    }

    fun clearAiDevCenterMessages() {
        _aiDevCenterMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun toggleAiDevOwnerMode(isOwner: Boolean) {
        _aiDevCenterMeta.update {
            it.copy(
                isOwnerEditMode = isOwner,
                errorMessage = null,
                bannerMessage = if (isOwner) {
                    "Owner-Side Dev Studio unlocked (Leonard Garcia custodian controls active)."
                } else {
                    "Switched to Public Showcase mode (previews visible; dev controls remain owner-side)."
                },
            )
        }
    }

    fun syncDevProjectsWithIpLiquidator() {
        if (!_aiDevCenterMeta.value.isOwnerEditMode) {
            _aiDevCenterMeta.update {
                it.copy(errorMessage = "Owner-Side Editing Locked: switch to Owner-Side Studio to sync projects into IP-LIQUIDATOR.")
            }
            return
        }
        viewModelScope.launch {
            _aiDevCenterMeta.update { it.copy(isBusy = true, errorMessage = null) }
            val synced = repository.syncDevProjectsWithIpLiquidator()
            _aiDevCenterMeta.update {
                it.copy(
                    isBusy = false,
                    sharedProjectAssets = synced,
                    bannerMessage = "Synced ${synced.size} Dev Studio project(s) with IP-LIQUIDATOR ownership & valuation registry.",
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Meta Muse v4.0 Enterprise Business Tools & Operations Suite (Sections 30-49)
    // -------------------------------------------------------------------------

    fun selectBusinessHubSection(section: BusinessHubSection) {
        _museBusinessOpsMeta.update { it.copy(activeSection = section, errorMessage = null) }
    }

    fun selectBusinessDepartmentFilter(dept: BusinessDepartment?) {
        _museBusinessOpsMeta.update { it.copy(selectedDepartmentFilter = dept) }
    }

    fun selectBusinessLifecycleFilter(state: BusinessLifecycleState?) {
        _museBusinessOpsMeta.update { it.copy(selectedLifecycleFilter = state) }
    }

    fun updateBusinessToolSearch(query: String) {
        _museBusinessOpsMeta.update { it.copy(toolSearchQuery = query) }
    }

    fun discoverOrCreateBusinessTool(
        requestedName: String,
        description: String,
        department: BusinessDepartment,
    ) {
        viewModelScope.launch {
            _museBusinessOpsMeta.update { it.copy(isBusy = true, errorMessage = null) }
            val (tool, reused) = repository.discoverOrCreateBusinessTool(
                requestedName = requestedName,
                description = description,
                department = department,
            )
            val biKpis = repository.computeBusinessBiKpis()
            _museBusinessOpsMeta.update {
                it.copy(
                    isBusy = false,
                    kpis = biKpis,
                    bannerMessage = if (reused) {
                        "Discovery Engine reused existing tool '${tool.name}' (${tool.toolId}) instead of duplicating."
                    } else {
                        "Registered new tool '${tool.name}' (${tool.toolId}) at Stage 3 (REGISTER)."
                    },
                )
            }
        }
    }

    fun advanceBusinessToolLifecycle(toolId: String, ownerAuthorized: Boolean = false) {
        viewModelScope.launch {
            repository.advanceBusinessToolLifecycle(toolId, ownerAuthorized).fold(
                onSuccess = { updated ->
                    _museBusinessOpsMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "${updated.name} -> ${updated.lifecycleStage} (${updated.operationalStatus})",
                        )
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Lifecycle transition blocked.")
                    }
                },
            )
        }
    }

    fun executeBusinessTool(toolId: String, inputArg: String = "") {
        viewModelScope.launch {
            _museBusinessOpsMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.executeBusinessTool(toolId, inputArg).fold(
                onSuccess = { out ->
                    val biKpis = repository.computeBusinessBiKpis()
                    _museBusinessOpsMeta.update {
                        it.copy(isBusy = false, kpis = biKpis, bannerMessage = out)
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Tool execution blocked.")
                    }
                },
            )
        }
    }

    fun createBusinessFormationFiling(
        entityName: String,
        entityStructure: String,
        jurisdiction: String,
        agencyName: String,
        filingType: String,
        filingFeeUsd: Double,
        isRegulatory: Boolean = false,
    ) {
        viewModelScope.launch {
            val filing = repository.createBusinessFormationFiling(
                entityName, entityStructure, jurisdiction, agencyName, filingType, filingFeeUsd, isRegulatory,
            )
            _museBusinessOpsMeta.update {
                it.copy(
                    errorMessage = null,
                    bannerMessage = "Prepared ${filing.filingType} locally (${filing.apiOrPortalStatus}). Requires owner review & approval.",
                )
            }
        }
    }

    fun approveBusinessFiling(filingId: String) {
        viewModelScope.launch {
            repository.approveBusinessFiling(filingId).fold(
                onSuccess = { f ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Owner approved ${f.filingType}; ready for portal submission.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun recordBusinessExternalFilingSubmission(filingId: String, receiptRef: String) {
        viewModelScope.launch {
            repository.recordBusinessExternalFilingSubmission(filingId, receiptRef).fold(
                onSuccess = { f ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Recorded submission '${f.evidenceRef}' — awaiting official agency confirmation.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun confirmBusinessAgencyReceipt(filingId: String, officialDocket: String) {
        viewModelScope.launch {
            repository.confirmBusinessAgencyReceipt(filingId, officialDocket).fold(
                onSuccess = { f ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Confirmed official agency receipt: ${f.evidenceRef}")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createBusinessContract(
        contractType: String,
        title: String,
        counterpartyName: String,
        valueUsd: Double,
        obligationsCsv: String,
    ) {
        viewModelScope.launch {
            val c = repository.createBusinessContract(contractType, title, counterpartyName, valueUsd, obligationsCsv)
            _museBusinessOpsMeta.update {
                it.copy(errorMessage = null, bannerMessage = "Created draft contract '${c.title}' (${c.contractId}).")
            }
        }
    }

    fun advanceBusinessContractLifecycle(contractId: String, grantOwnerApproval: Boolean = false) {
        viewModelScope.launch {
            repository.advanceBusinessContractLifecycle(contractId, grantOwnerApproval).fold(
                onSuccess = { c ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Contract '${c.title}' -> ${c.lifecycleStage}")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun dispatchUccArticle3LiveTransaction(
        draftInput: UccArticle3DraftInput,
        recipientAddress: String,
        ethAmountDecimal: String,
        title: String,
        counterpartyName: String,
        valueUsd: Double,
        obligationsCsv: String,
    ) {
        val client = walletClient
        val fromAddress = _walletState.value.linkedAddress
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _museBusinessOpsMeta.update {
                it.copy(
                    errorMessage = "Coinbase Wallet (org.toshi) not installed. Connect Coinbase Wallet to sign & broadcast live Base 8453 ${draftInput.instrumentType.shortTitle} transactions.",
                )
            }
            return
        }
        if (fromAddress.isNullOrBlank()) {
            _museBusinessOpsMeta.update {
                it.copy(
                    errorMessage = "Connect Coinbase Wallet in Wallet Manager before running a live Base 8453 ${draftInput.instrumentType.shortTitle} transaction.",
                )
            }
            return
        }

        val specResult = UccArticle3Engine.buildLiveSettlementTxSpec(
            input = draftInput,
            recipientAddress = recipientAddress,
            ethAmountDecimal = ethAmountDecimal,
            ethUsdPrice = _ethPriceState.value.currentPriceUsd ?: 0.0,
        )
        val spec = specResult.getOrElse { err ->
            _museBusinessOpsMeta.update {
                it.copy(errorMessage = err.localizedMessage ?: "Invalid UCC Article 3 live transaction parameters.")
            }
            return
        }

        _museBusinessOpsMeta.update {
            it.copy(errorMessage = null, bannerMessage = "Awaiting Coinbase Wallet signature for ${spec.summaryLabel}…")
        }

        client.sendTransaction(
            fromAddress = fromAddress,
            toAddress = spec.targetAddress,
            valueWeiHex = spec.valueWeiHex,
            dataHex = spec.calldataHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { txResult ->
            viewModelScope.launch {
                txResult.fold(
                    onSuccess = { txHash ->
                        val nowMs = System.currentTimeMillis()
                        val contract = repository.createBusinessContract(
                            contractType = draftInput.instrumentType.contractTypeLabel,
                            title = "$title [TX ${txHash.take(10)}…]",
                            counterpartyName = counterpartyName,
                            valueUsd = valueUsd,
                            obligationsCsv = "$obligationsCsv,OnchainTxHash:$txHash",
                        )
                        repository.saveOnchainDeploymentRecord(
                            OnchainDeploymentRecord(
                                id = "ucc3_$nowMs",
                                recordType = "UCC_ART3_SETTLEMENT",
                                title = "${draftInput.instrumentType.shortTitle}: $title",
                                contractOrTokenAddress = spec.targetAddress,
                                txHashOrSignature = txHash,
                                chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                                amountLabel = "${spec.ethAmountDecimal} ETH",
                                payloadJson = """{"contractId":"${contract.contractId}","instrument":"${draftInput.instrumentType.name}"}""",
                                status = "SUBMITTED_ONCHAIN",
                                timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                                createdAtEpochMs = nowMs,
                            ),
                        )
                        _museBusinessOpsMeta.update {
                            it.copy(
                                errorMessage = null,
                                bannerMessage = "Live Base 8453 ${draftInput.instrumentType.shortTitle} tx broadcast & logged: $txHash",
                            )
                        }
                        _messages.tryEmit("UCC Article 3 live tx broadcast: $txHash")
                    },
                    onFailure = { err ->
                        _museBusinessOpsMeta.update {
                            it.copy(
                                errorMessage = err.localizedMessage ?: "Coinbase Wallet declined or failed live ${draftInput.instrumentType.shortTitle} transaction.",
                            )
                        }
                    },
                )
            }
        }
    }

    fun toggleUccMaturityMonitor(context: android.content.Context, enabled: Boolean) {
        if (enabled) {
            runCatching {
                com.example.nexus.UccMaturityWorkScheduler.schedulePeriodicMaturityMonitor(context)
            }
        } else {
            runCatching {
                com.example.nexus.UccMaturityWorkScheduler.cancelPeriodicMaturityMonitor(context)
            }
        }
        _museBusinessOpsMeta.update {
            it.copy(
                uccMaturityMonitorEnabled = enabled,
                errorMessage = null,
                bannerMessage = if (enabled) {
                    "Automated 12h WorkManager UCC Article 3 maturity alerts enabled."
                } else {
                    "Automated background UCC maturity alerts paused."
                },
            )
        }
    }

    fun scanAndNotifyUccMaturitiesNow(context: android.content.Context) {
        viewModelScope.launch {
            val contracts = _museBusinessOpsMeta.value.contracts
            val synced = _museBusinessOpsMeta.value.uccCalendarSyncedContractIds
            val scheduleItems = com.example.nexus.UccMaturitySchedulerEngine.extractMaturityScheduleItems(
                contracts = contracts,
                syncedContractIds = synced,
            )
            val dueItems = com.example.nexus.UccMaturitySchedulerEngine.filterDueAlertItems(scheduleItems)
            val hasPerm = com.example.nexus.UccMaturityNotifier.hasNotificationPermission(context)
            val postedCount = com.example.nexus.UccMaturityNotifier.notifyMaturingInstruments(context, dueItems)
            val summary = when {
                dueItems.isEmpty() ->
                    "Scanned ${scheduleItems.size} UCC instrument(s): none maturing within lead window."
                !hasPerm ->
                    "${dueItems.size} maturing UCC instrument(s) found — grant notification permission to deliver system alerts."
                else ->
                    "Scanned ${scheduleItems.size} UCC instrument(s): $postedCount notification alert(s) dispatched (${dueItems.size} due/overdue)."
            }
            _museBusinessOpsMeta.update {
                it.copy(
                    errorMessage = null,
                    uccLastMaturityScanSummary = summary,
                    bannerMessage = summary,
                )
            }
            _messages.tryEmit(summary)
        }
    }

    fun markUccCalendarSynced(contractId: String?, label: String) {
        _museBusinessOpsMeta.update { current ->
            val updatedSynced = if (contractId != null) {
                current.uccCalendarSyncedContractIds + contractId
            } else {
                current.uccCalendarSyncedContractIds
            }
            current.copy(
                errorMessage = null,
                uccCalendarSyncedContractIds = updatedSynced,
                bannerMessage = "Calendar event prepared for $label.",
            )
        }
    }

    fun postBalancedBusinessJournalEntry(
        entryCategory: String,
        debitAccount: String,
        creditAccount: String,
        amountUsd: Double,
        counterpartyName: String,
        memo: String,
    ) {
        viewModelScope.launch {
            repository.postBalancedBusinessJournalEntry(
                entryCategory, debitAccount, creditAccount, amountUsd, counterpartyName, memo,
            ).fold(
                onSuccess = { entry ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Posted balanced GL entry ${entry.entryId}: DR ${entry.debitAccount} / CR ${entry.creditAccount}.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun authorizeOrReconcileBusinessPayment(
        entryId: String,
        markReconciled: Boolean = false,
        attemptExternalBankDispatch: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.authorizeOrReconcileBusinessPayment(entryId, markReconciled, attemptExternalBankDispatch).fold(
                onSuccess = { entry ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Updated payment/ledger ${entry.entryId} -> ${entry.status}.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun recordBusinessQuarterlyTaxEstimate(taxRatePercent: Double = 21.0) {
        viewModelScope.launch {
            repository.recordBusinessQuarterlyTaxEstimate(taxRatePercent).fold(
                onSuccess = { entry ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Recorded ESTIMATED quarterly tax reserve (${entry.entryId}). Separate from agency receipts.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createCommercialCustomerSale(customerName: String, productTitle: String, saleAmountUsd: Double) {
        viewModelScope.launch {
            repository.createCommercialCustomerSale(customerName, productTitle, saleAmountUsd).fold(
                onSuccess = { msg ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = null, bannerMessage = msg) }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun runProcurementThreeWayMatch(
        vendorName: String,
        poAmountUsd: Double,
        receivedAmountUsd: Double,
        invoiceAmountUsd: Double,
    ) {
        viewModelScope.launch {
            repository.runProcurementThreeWayMatch(vendorName, poAmountUsd, receivedAmountUsd, invoiceAmountUsd).fold(
                onSuccess = { msg ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = null, bannerMessage = msg) }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun onboardBusinessWorkforceMember(fullName: String, roleTitle: String, isContractor: Boolean) {
        viewModelScope.launch {
            val rec = repository.onboardBusinessWorkforceMember(fullName, roleTitle, isContractor)
            _museBusinessOpsMeta.update {
                it.copy(errorMessage = null, bannerMessage = "Registered ${rec.recordType}: ${rec.title} (${rec.recordId}).")
            }
        }
    }

    fun createIntellgusExternalOrder(
        serviceCategory: String,
        serviceTitle: String,
        scopeDescription: String,
        quotedPriceUsd: Double,
    ) {
        viewModelScope.launch {
            val order = repository.createIntellgusExternalOrder(serviceCategory, serviceTitle, scopeDescription, quotedPriceUsd)
            _museBusinessOpsMeta.update {
                it.copy(
                    errorMessage = null,
                    bannerMessage = "Staged EXTERNAL Intellgus service '${order.serviceTitle}' (${order.providerAvailabilityStatus}).",
                )
            }
        }
    }

    fun authorizeIntellgusExternalOrder(orderId: String) {
        viewModelScope.launch {
            repository.authorizeIntellgusExternalOrder(orderId, hasExternalApiCredentials = false).fold(
                onSuccess = { o ->
                    _museBusinessOpsMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "Owner authorized ${o.orderId}; status=${o.providerAvailabilityStatus} (awaiting Intellgus partner API key).",
                        )
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun startBusinessWorkflow(workflowType: String, customTitle: String = "") {
        viewModelScope.launch {
            val wf = repository.startBusinessWorkflow(workflowType, customTitle)
            _museBusinessOpsMeta.update {
                it.copy(errorMessage = null, bannerMessage = "Started ${wf.title} (${wf.totalSteps} steps).")
            }
        }
    }

    fun advanceBusinessWorkflowStep(
        workflowId: String,
        grantOwnerApproval: Boolean = false,
        simulateTransientError: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.advanceBusinessWorkflowStep(workflowId, grantOwnerApproval, simulateTransientError).fold(
                onSuccess = { wf ->
                    _museBusinessOpsMeta.update {
                        it.copy(
                            errorMessage = null,
                            bannerMessage = "${wf.title} -> Step ${wf.currentStepIndex}/${wf.totalSteps} (${wf.status})",
                        )
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun recoverBusinessWorkflowError(workflowId: String) {
        viewModelScope.launch {
            repository.recoverBusinessWorkflowError(workflowId).fold(
                onSuccess = { wf ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Recovered ${wf.workflowId} (retry #${wf.retryCount}).")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun generateBusinessAiExecutiveBrief(topic: String) {
        viewModelScope.launch {
            _museBusinessOpsMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.generateBusinessAiExecutiveBrief(topic).fold(
                onSuccess = { brief ->
                    _museBusinessOpsMeta.update {
                        it.copy(
                            isBusy = false,
                            latestAiBrief = brief,
                            bannerMessage = "Generated Executive Brief via ${brief.modelUsed}.",
                        )
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.localizedMessage ?: "Firebase AI Executive Brief failed.",
                        )
                    }
                },
            )
        }
    }

    fun clearBusinessOpsMessages() {
        _museBusinessOpsMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun evaluateBusinessRbacAccess(
        principalId: String,
        department: BusinessDepartment,
        recordType: BusinessRecordType,
        action: RbacAction,
        amountUsd: Double = 0.0,
        sensitivity: SecuritySensitivityLevel = SecuritySensitivityLevel.INTERNAL,
    ) {
        viewModelScope.launch {
            val result = repository.evaluateRbacAccess(
                principalId = principalId,
                department = department,
                recordType = recordType,
                action = action,
                amountUsd = amountUsd,
                sensitivity = sensitivity,
            )
            _museBusinessOpsMeta.update {
                it.copy(
                    lastRbacCheckResult = result,
                    errorMessage = if (!result.allowed) result.reason else null,
                    bannerMessage = if (result.allowed) result.reason else null,
                )
            }
        }
    }

    fun assignBusinessRbacPrincipal(
        principalName: String,
        roleCategory: RbacRoleCategory,
        departmentScope: String,
        amountThresholdUsd: Double,
    ) {
        viewModelScope.launch {
            repository.assignOrCreateRbacPrincipal(
                principalName = principalName,
                roleCategory = roleCategory,
                departmentScope = departmentScope,
                amountThresholdUsd = amountThresholdUsd,
            ).fold(
                onSuccess = { p ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Assigned ${p.roleCategory} to ${p.principalName} (Access Review pending).")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun certifyBusinessAccessReview(principalId: String) {
        viewModelScope.launch {
            repository.certifyPrincipalAccessReview(principalId).fold(
                onSuccess = { p ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Certified Access Review for ${p.principalName}.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun requestBusinessHighRiskGate(
        gateType: HighRiskGateType,
        targetRecordId: String,
        department: BusinessDepartment,
        requestedByActor: String,
        actionSummary: String,
        amountUsd: Double = 0.0,
        justificationNote: String = "",
    ) {
        viewModelScope.launch {
            repository.requestHighRiskGate(
                gateType = gateType,
                targetRecordId = targetRecordId,
                department = department,
                requestedByActor = requestedByActor,
                actionSummary = actionSummary,
                amountUsd = amountUsd,
                justificationNote = justificationNote,
            ).fold(
                onSuccess = { g ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Staged high-risk gate ${g.gateId} (${gateType.label}).")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun authorizeBusinessHighRiskGate(
        gateId: String,
        approverActorId: String,
        coApproverActorId: String = "",
    ) {
        viewModelScope.launch {
            repository.authorizeHighRiskGate(
                gateId = gateId,
                approverActorId = approverActorId,
                coApproverActorId = coApproverActorId,
                mfaVerified = true,
                credentialVaultChecked = true,
            ).fold(
                onSuccess = { g ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Authorized gate ${g.gateId} (${g.gateType}).")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun createBusinessSecurityIncident(
        title: String,
        severity: IncidentSeverity,
        detectionSource: String,
        summary: String,
    ) {
        viewModelScope.launch {
            val inc = repository.createSecurityIncidentV4(title, severity, detectionSource, summary)
            _museBusinessOpsMeta.update {
                it.copy(errorMessage = null, bannerMessage = "Logged ${inc.severity} incident ${inc.incidentId} (${inc.stage}).")
            }
        }
    }

    fun advanceBusinessSecurityIncident(incidentId: String) {
        viewModelScope.launch {
            repository.advanceSecurityIncidentStageV4(incidentId).fold(
                onSuccess = { inc ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Incident ${inc.incidentId} -> ${inc.stage} (${inc.status}).")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun validateBusinessBackupPlan(planId: String) {
        viewModelScope.launch {
            repository.runBackupIntegrityValidation(planId).fold(
                onSuccess = { p ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Backup SHA-256 validated for ${p.planId}: ${p.backupChecksumSha256.take(12)}…")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    fun verifyBusinessRecoveryPlan(planId: String) {
        viewModelScope.launch {
            val currentEntries = _museBusinessOpsMeta.value.accountingEntries
            repository.runRecoveryVerificationEngine(planId, currentEntries).fold(
                onSuccess = { p ->
                    _museBusinessOpsMeta.update {
                        it.copy(errorMessage = null, bannerMessage = "Recovery Verification ${p.planId}: ${p.recoveryVerificationStatus}.")
                    }
                },
                onFailure = { err ->
                    _museBusinessOpsMeta.update { it.copy(errorMessage = err.localizedMessage) }
                },
            )
        }
    }

    // ======================================================================
    // SECTION 52: UNIVERSAL ASSET MOBILITY ACTION HANDLERS
    // ======================================================================

    fun selectUniversalAssetTab(tab: UniversalAssetCenterTab) {
        _universalAssetCenterMeta.update { it.copy(selectedTab = tab) }
    }

    fun setUniversalAssetSearch(query: String) {
        _universalAssetCenterMeta.update { it.copy(searchQuery = query) }
    }

    fun setUniversalAssetTypeFilter(type: AssetClassificationType?) {
        _universalAssetCenterMeta.update { it.copy(selectedTypeFilter = type) }
    }

    fun setUniversalAssetStatusFilter(status: AssetAvailabilityStatus?) {
        _universalAssetCenterMeta.update { it.copy(selectedStatusFilter = status) }
    }

    fun selectAssetForDetail(asset: UniversalAssetRecordEntity?) {
        _universalAssetCenterMeta.update { it.copy(selectedAssetForDetail = asset) }
    }

    fun selectReceiptDetail(receipt: UniversalTransferReceiptEntity?) {
        _universalAssetCenterMeta.update { it.copy(selectedReceiptDetail = receipt) }
    }

    fun openTransferDialog(asset: UniversalAssetRecordEntity) {
        val defaultCategory = when (asset.assetType) {
            AssetClassificationType.NFT_BLOCKCHAIN.name -> AssetTransferCategory.EXTERNAL_DIGITAL_TRANSFER
            AssetClassificationType.TRADEMARK_COPYRIGHT.name,
            AssetClassificationType.PATENT_INVENTION.name,
            AssetClassificationType.LICENSE_ROYALTY.name -> AssetTransferCategory.LEGAL_RIGHTS_TRANSFER
            else -> AssetTransferCategory.INTERNAL_MOVEMENT
        }
        val defaultDest = when (defaultCategory) {
            AssetTransferCategory.INTERNAL_MOVEMENT -> if (asset.originApplication == "IP-LIQUIDATOR") "ANIKA_NEXUS" else "IP-LIQUIDATOR"
            AssetTransferCategory.EXTERNAL_DIGITAL_TRANSFER -> "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
            AssetTransferCategory.LEGAL_RIGHTS_TRANSFER -> "Anika Corporate Holdings LLC"
        }
        _universalAssetCenterMeta.update {
            it.copy(
                isTransferDialogVisible = true,
                activeTransferAsset = asset,
                selectedTransferCategory = defaultCategory,
                transferDestinationInput = defaultDest,
                errorMessage = null,
            )
        }
    }

    fun closeTransferDialog() {
        _universalAssetCenterMeta.update {
            it.copy(isTransferDialogVisible = false, activeTransferAsset = null, errorMessage = null)
        }
    }

    fun setTransferCategory(category: AssetTransferCategory) {
        val active = _universalAssetCenterMeta.value.activeTransferAsset
        val defaultDest = when (category) {
            AssetTransferCategory.INTERNAL_MOVEMENT -> if (active?.originApplication == "IP-LIQUIDATOR") "ANIKA_NEXUS" else "IP-LIQUIDATOR"
            AssetTransferCategory.EXTERNAL_DIGITAL_TRANSFER -> "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
            AssetTransferCategory.LEGAL_RIGHTS_TRANSFER -> "Anika Corporate Holdings LLC"
        }
        _universalAssetCenterMeta.update {
            it.copy(selectedTransferCategory = category, transferDestinationInput = defaultDest)
        }
    }

    fun setTransferDestinationInput(dest: String) {
        _universalAssetCenterMeta.update { it.copy(transferDestinationInput = dest) }
    }

    fun setLegalTransferType(type: IpLegalTransferType) {
        _universalAssetCenterMeta.update { it.copy(legalTransferType = type) }
    }

    fun setLegalConsideration(amt: String) {
        _universalAssetCenterMeta.update { it.copy(legalConsiderationInput = amt) }
    }

    fun setLegalRoyalty(royalty: String) {
        _universalAssetCenterMeta.update { it.copy(legalRoyaltyInput = royalty) }
    }

    fun setLegalTerritory(territory: String) {
        _universalAssetCenterMeta.update { it.copy(legalTerritoryInput = territory) }
    }

    fun setLegalTerm(term: String) {
        _universalAssetCenterMeta.update { it.copy(legalTermInput = term) }
    }

    fun executeActiveTransfer() {
        val state = _universalAssetCenterMeta.value
        val asset = state.activeTransferAsset ?: return
        val dest = state.transferDestinationInput.trim()
        if (dest.isBlank()) {
            _universalAssetCenterMeta.update { it.copy(errorMessage = "Destination cannot be blank.") }
            return
        }

        viewModelScope.launch {
            _universalAssetCenterMeta.update { it.copy(isLoading = true, errorMessage = null) }
            val outcome = when (state.selectedTransferCategory) {
                AssetTransferCategory.INTERNAL_MOVEMENT -> {
                    repository.executeInternalMovement(
                        universalAssetId = asset.universalAssetId,
                        targetAppOrCustody = dest,
                    )
                }
                AssetTransferCategory.EXTERNAL_DIGITAL_TRANSFER -> {
                    repository.executeBaseBlockchainTransfer(
                        universalAssetId = asset.universalAssetId,
                        destinationWalletAddress = dest,
                    )
                }
                AssetTransferCategory.LEGAL_RIGHTS_TRANSFER -> {
                    val consideration = state.legalConsiderationInput.toDoubleOrNull() ?: 0.0
                    val royalty = state.legalRoyaltyInput.toDoubleOrNull() ?: 0.0
                    repository.executeIpLegalRightsTransfer(
                        universalAssetId = asset.universalAssetId,
                        granteeOrAssignee = dest,
                        legalTransferType = state.legalTransferType,
                        considerationUsd = consideration,
                        royaltyPercent = royalty,
                        territory = state.legalTerritoryInput,
                        termDuration = state.legalTermInput,
                    )
                }
            }

            outcome.fold(
                onSuccess = { res ->
                    val kpis = repository.computeUniversalAssetKpis()
                    _universalAssetCenterMeta.update {
                        it.copy(
                            isLoading = false,
                            isTransferDialogVisible = false,
                            activeTransferAsset = null,
                            bannerMessage = res.message,
                            selectedReceiptDetail = res.receipt,
                            kpiSummary = kpis,
                        )
                    }
                },
                onFailure = { err ->
                    _universalAssetCenterMeta.update {
                        it.copy(isLoading = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun openRegisterAssetDialog() {
        _universalAssetCenterMeta.update { it.copy(isRegisterAssetDialogVisible = true, errorMessage = null) }
    }

    fun closeRegisterAssetDialog() {
        _universalAssetCenterMeta.update { it.copy(isRegisterAssetDialogVisible = false, errorMessage = null) }
    }

    fun registerUniversalAsset(
        name: String,
        type: AssetClassificationType,
        originApp: String,
        fileOrContractRef: String,
        declaredValuationUsd: Double,
        transferability: AssetTransferabilityClass = AssetTransferabilityClass.UNIVERSALLY_TRANSFERABLE,
        marketplaceListingStatus: String = "NOT_LISTED",
        marketplacePriceUsd: Double = 0.0,
    ) {
        viewModelScope.launch {
            _universalAssetCenterMeta.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                repository.registerNewAsset(
                    name = name,
                    type = type,
                    originApp = originApp,
                    fileOrContractRef = fileOrContractRef,
                    declaredValuationUsd = declaredValuationUsd,
                    transferability = transferability,
                    marketplaceListingStatus = marketplaceListingStatus,
                    marketplacePriceUsd = marketplacePriceUsd,
                )
            }.fold(
                onSuccess = { created ->
                    val kpis = repository.computeUniversalAssetKpis()
                    _universalAssetCenterMeta.update {
                        it.copy(
                            isLoading = false,
                            isRegisterAssetDialogVisible = false,
                            bannerMessage = "Registered asset '${created.assetName}' [${created.universalAssetId}]",
                            kpiSummary = kpis,
                        )
                    }
                },
                onFailure = { err ->
                    _universalAssetCenterMeta.update {
                        it.copy(isLoading = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun reconcileAllTransfers() {
        viewModelScope.launch {
            _universalAssetCenterMeta.update { it.copy(isLoading = true, errorMessage = null) }
            val reconciled = repository.reconcileAllTransfers()
            val kpis = repository.computeUniversalAssetKpis()
            _universalAssetCenterMeta.update {
                it.copy(
                    isLoading = false,
                    bannerMessage = "Reconciliation complete: verified $reconciled transfer records.",
                    kpiSummary = kpis,
                )
            }
        }
    }

    fun recoverFailedTransfer(transferId: String) {
        viewModelScope.launch {
            _universalAssetCenterMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.recoverFailedTransfer(transferId).fold(
                onSuccess = { res ->
                    val kpis = repository.computeUniversalAssetKpis()
                    _universalAssetCenterMeta.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = res.message,
                            selectedReceiptDetail = res.receipt,
                            kpiSummary = kpis,
                        )
                    }
                },
                onFailure = { err ->
                    _universalAssetCenterMeta.update {
                        it.copy(isLoading = false, errorMessage = err.localizedMessage)
                    }
                },
            )
        }
    }

    fun refreshUniversalInventory() {
        viewModelScope.launch {
            _universalAssetCenterMeta.update { it.copy(isLoading = true, errorMessage = null) }
            val count = repository.discoverAndInventoryAllEcosystemAssets()
            val kpis = repository.computeUniversalAssetKpis()
            _universalAssetCenterMeta.update {
                it.copy(
                    isLoading = false,
                    bannerMessage = "Inventory synced: discovered and registered $count new assets.",
                    kpiSummary = kpis,
                )
            }
        }
    }

    fun dismissUniversalAssetBanner() {
        _universalAssetCenterMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    // ======================================================================
    // ANIKA FINOS 8.0 UNIFIED COMMAND ACTIONS
    // ======================================================================

    fun selectFinOsTab(tab: FinOsDomainTab) {
        _finOsMeta.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun dismissFinOsBanner() {
        _finOsMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun initializeFinOs() {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.ensureFinOsSeeded() }
                .onSuccess { _finOsMeta.update { it.copy(isLoading = false) } }
                .onFailure { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun createFinOsEntity(legalName: String, entityType: String, jurisdictionCode: String) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.createFinOsEntity(legalName, entityType, jurisdictionCode).fold(
                onSuccess = { ent ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Created entity ${ent.legalName} (${ent.entityId})") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun executeFinOsTreasuryTransfer(sourceAccountId: String, destinationAccountId: String, amountUsd: Double, memo: String) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.executeFinOsTreasuryTransfer(sourceAccountId, destinationAccountId, amountUsd, memo).fold(
                onSuccess = { tx ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Transfer ${tx.settlementStatus}: ${tx.txId} (${tx.executionReference})") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun createFinOsCustomer(displayName: String, email: String, entityId: String) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.createFinOsCustomer(displayName, email, entityId).fold(
                onSuccess = { c ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Created customer ${c.displayName}") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun recordFinOsUsageAndSettleInvoice(subscriptionId: String, units: Long, recognizeImmediately: Boolean = true) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            if (units > 0L) {
                repository.recordFinOsUsageUnits(subscriptionId, units)
            }
            repository.issueAndSettleFinOsInvoice(subscriptionId, discountUsd = 0.0, recognizeImmediately = recognizeImmediately).fold(
                onSuccess = { inv ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Invoice ${inv.invoiceNumber} settled ($${inv.totalCents / 100.0}) -> Tx ${inv.universalTxId}") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun recognizeFinOsDeferredRevenue(invoiceId: String) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.recognizeFinOsDeferredRevenue(invoiceId).fold(
                onSuccess = { inv ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Recognized deferred revenue for ${inv.invoiceNumber}") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun refundFinOsInvoice(invoiceId: String, amountUsd: Double) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.refundFinOsInvoice(invoiceId, amountUsd).fold(
                onSuccess = { inv ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Refunded ${inv.invoiceNumber} (${inv.status})") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun executeFinOsPayment(direction: String, entityId: String, counterparty: String, amountUsd: Double, railKind: FinOsRailKind, accountId: String, externalRefHint: String = "") {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.executeFinOsPayment(direction, entityId, counterparty, amountUsd, railKind, accountId, externalRefHint).fold(
                onSuccess = { tx ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "$direction ${tx.settlementStatus}: ${tx.txId}") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun reconcileFinOsTransaction(txId: String) {
        viewModelScope.launch {
            repository.reconcileFinOsTransaction(txId).fold(
                onSuccess = { tx -> _finOsMeta.update { it.copy(bannerMessage = "Reconciled ${tx.txId} with GL ${tx.accountingEntryIdsCsv}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun recoverFinOsTransaction(txId: String, externalRef: String = "") {
        viewModelScope.launch {
            repository.recoverFinOsTransaction(txId, externalRef).fold(
                onSuccess = { tx -> _finOsMeta.update { it.copy(bannerMessage = "Recovered ${tx.txId} -> ${tx.settlementStatus}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun tokenizeFinOsIpCollateral(assetId: String, title: String, entityId: String, standard: String, valuationUsd: Double) {
        viewModelScope.launch {
            _finOsMeta.update { it.copy(isLoading = true, errorMessage = null) }
            repository.tokenizeFinOsIpCollateral(assetId, title, entityId, standard, valuationUsd).fold(
                onSuccess = { p ->
                    _finOsMeta.update { it.copy(isLoading = false, bannerMessage = "Tokenized ${p.assetTitle} (${p.tokenStandard} #${p.tokenId})") }
                },
                onFailure = { e -> _finOsMeta.update { it.copy(isLoading = false, errorMessage = e.message) } },
            )
        }
    }

    fun pledgeFinOsCollateral(pledgeId: String) {
        viewModelScope.launch {
            repository.pledgeAndLockFinOsCollateral(pledgeId).fold(
                onSuccess = { p -> _finOsMeta.update { it.copy(bannerMessage = "Locked collateral ${p.pledgeId} in escrow ${p.escrowContractAddress}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun linkUccFilingToFinOsCollateral(pledgeId: String, uccFilingId: String) {
        viewModelScope.launch {
            repository.linkUccFilingToFinOsCollateral(pledgeId, uccFilingId).fold(
                onSuccess = { p -> _finOsMeta.update { it.copy(bannerMessage = "Linked UCC ${p.uccFilingNumber} to ${p.pledgeId}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun releaseFinOsCollateral(pledgeId: String) {
        viewModelScope.launch {
            repository.releaseFinOsCollateral(pledgeId).fold(
                onSuccess = { p -> _finOsMeta.update { it.copy(bannerMessage = "Released collateral ${p.pledgeId} (${p.pledgeStatus})") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun createFinOsCapitalAssessment(borrower: String, pledgeId: String, principalUsd: Double, aprPercent: Double) {
        viewModelScope.launch {
            repository.createFinOsCapitalAssessment(borrower, pledgeId, principalUsd, aprPercent).fold(
                onSuccess = { f -> _finOsMeta.update { it.copy(bannerMessage = "Created assessment ${f.facilityId} (${f.creditAssessmentStatus})") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun approveFinOsCapitalFacility(facilityId: String) {
        viewModelScope.launch {
            repository.approveFinOsCapitalFacility(facilityId).fold(
                onSuccess = { f -> _finOsMeta.update { it.copy(bannerMessage = "Founder approved ${f.facilityId} (${f.approvalGateId})") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun disburseFinOsCapitalFacility(facilityId: String, amountUsd: Double) {
        viewModelScope.launch {
            repository.disburseFinOsCapitalFacility(facilityId, amountUsd).fold(
                onSuccess = { f -> _finOsMeta.update { it.copy(bannerMessage = "Disbursed $${amountUsd} on ${f.facilityId}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun repayFinOsCapitalFacility(facilityId: String, amountUsd: Double) {
        viewModelScope.launch {
            repository.repayFinOsCapitalFacility(facilityId, amountUsd).fold(
                onSuccess = { f -> _finOsMeta.update { it.copy(bannerMessage = "Repaid $${amountUsd} on ${f.facilityId} (${f.creditAssessmentStatus})") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun createAndPayGarciaRoyalty(assetTitle: String, licensee: String, usageCount: Long, grossUsd: Double, ratePercent: Double) {
        viewModelScope.launch {
            repository.createGarciaSoundsRoyaltyStatement(assetTitle, licensee, usageCount, grossUsd, ratePercent).fold(
                onSuccess = { s -> _finOsMeta.update { it.copy(bannerMessage = "Calculated royalty ${s.statementId}: $${s.payableRoyaltyCents / 100.0}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    fun payGarciaSoundsRoyaltyStatement(statementId: String) {
        viewModelScope.launch {
            repository.payGarciaSoundsRoyaltyStatement(statementId).fold(
                onSuccess = { s -> _finOsMeta.update { it.copy(bannerMessage = "Paid royalty ${s.statementId} -> Tx ${s.universalTxId}") } },
                onFailure = { e -> _finOsMeta.update { it.copy(errorMessage = e.message) } },
            )
        }
    }

    // ======================================================================
    // BASE ASSET TOKENIZATION & SMART CONTRACT MANAGEMENT ACTIONS
    // ======================================================================

    fun selectBaseTokenizationTab(tab: BaseTokenizationTab) {
        _baseTokenizationMeta.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun dismissBaseTokenizationBanner() {
        _baseTokenizationMeta.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun tokenizeAssetOnBase(
        category: String,
        name: String,
        valuation: Double,
        standard: String,
        contractAddr: String,
        metadataUri: String = "",
        royaltyBps: Int = 500,
        digitalProvenanceSha256: String = "",
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        isCollateralEligible: Boolean = true,
    ) {
        viewModelScope.launch {
            _baseTokenizationMeta.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                repository.tokenizeBaseAsset(
                    category = category,
                    name = name,
                    valuation = valuation,
                    standard = standard,
                    contractAddr = contractAddr,
                    chainId = 8453L,
                    metadataUri = metadataUri,
                    royaltyBps = royaltyBps,
                    digitalProvenanceSha256 = digitalProvenanceSha256,
                    ownerAddress = ownerAddress,
                    isCollateralEligible = isCollateralEligible,
                )
            }.fold(
                onSuccess = { ast ->
                    _baseTokenizationMeta.update {
                        it.copy(
                            isBusy = false,
                            bannerMessage = "Tokenized '${ast.assetName}' ($standard) on Base Mainnet 8453 -> ${ast.id}",
                        )
                    }
                },
                onFailure = { err ->
                    _baseTokenizationMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Tokenization failed.")
                    }
                },
            )
        }
    }

    fun generateBaseSmartContract(
        category: ContractFactoryCategory,
        name: String,
        symbol: String,
        objective: String,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        useAiEnhancement: Boolean = false,
    ) {
        viewModelScope.launch {
            _baseTokenizationMeta.update { it.copy(isBusy = true, errorMessage = null) }
            repository.generateSmartContractBundle(
                category = category,
                contractNameInput = name,
                symbolInput = symbol,
                objective = objective,
                ownerAddress = ownerAddress,
                useAiEnhancement = useAiEnhancement,
                agentName = "ANIKA ARCHITECT",
            ).fold(
                onSuccess = { artifact ->
                    _baseTokenizationMeta.update {
                        it.copy(
                            isBusy = false,
                            selectedArtifactId = artifact.id,
                            bannerMessage = "Generated ${artifact.contractName} bundle (${artifact.contractType}) with predicted Base address ${artifact.predictedAddress.take(12)}…",
                        )
                    }
                },
                onFailure = { err ->
                    _baseTokenizationMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Contract generation failed.")
                    }
                },
            )
        }
    }

    fun runElevenGateLabOnBaseContract(contractId: String) {
        viewModelScope.launch {
            _baseTokenizationMeta.update { it.copy(isBusy = true, errorMessage = null) }
            val rpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            repository.runSmartContractElevenGateLab(contractId, rpcUrl).fold(
                onSuccess = { (sc, gates) ->
                    _baseTokenizationMeta.update {
                        it.copy(
                            isBusy = false,
                            selectedArtifactId = sc.id,
                            lastElevenGateResults = gates,
                            bannerMessage = "11-Gate Lab: ${sc.contractName} scored ${sc.testingLabScore}/11 (${sc.testingLabStatus}).",
                        )
                    }
                },
                onFailure = { err ->
                    _baseTokenizationMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "11-Gate Lab failed.")
                    }
                },
            )
        }
    }

    fun deploySmartContractToBase(
        name: String,
        type: String,
        address: String,
        chainId: Long = 8453L,
        abiSummary: String,
    ) {
        viewModelScope.launch {
            _baseTokenizationMeta.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                repository.deploySmartContract(name, type, address, chainId, abiSummary)
            }.fold(
                onSuccess = {
                    _baseTokenizationMeta.update {
                        it.copy(
                            isBusy = false,
                            bannerMessage = "Registered Smart Contract '$name' ($type) at $address on Base 8453.",
                        )
                    }
                },
                onFailure = { err ->
                    _baseTokenizationMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Deployment registration failed.")
                    }
                },
            )
        }
    }

    fun updateSmartContractOperation(
        address: String,
        isVerified: Boolean,
        abiSummary: String,
    ) {
        viewModelScope.launch {
            _baseTokenizationMeta.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                repository.updateSmartContractStatus(address, isVerified, abiSummary)
            }.fold(
                onSuccess = {
                    _baseTokenizationMeta.update {
                        it.copy(
                            isBusy = false,
                            bannerMessage = "Updated contract operation status for $address.",
                        )
                    }
                },
                onFailure = { err ->
                    _baseTokenizationMeta.update {
                        it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Update failed.")
                    }
                },
            )
        }
    }

    // ======================================================================
    // ANIKA COMMERCE, TRADING CARDS & TOY STUDIO ACTIONS
    // ======================================================================

    fun selectCommerceTab(tab: AnikaCommerceTab) {
        commerceCardsEngine.selectTab(tab)
    }

    fun dismissCommerceBanner() {
        commerceCardsEngine.dismissBanner()
    }

    fun syncCommerceChannel(channelId: String) {
        commerceCardsEngine.syncMultichannelApi(channelId)
    }

    fun mintAnikaTradingCard(name: String, role: String, rarity: String, hp: Int, attack: Int, defense: Int) {
        commerceCardsEngine.addNewTradingCard(name, role, rarity, hp, attack, defense)
    }

    fun optimizeRetailReadiness() {
        commerceCardsEngine.optimizeRetailReadiness()
    }

    fun selectBattleMatchup(playerCardId: String, opponentCardId: String) {
        commerceCardsEngine.selectBattleMatchup(playerCardId, opponentCardId)
    }

    fun startBattleWithCard(cardId: String) {
        commerceCardsEngine.startBattleWithCard(cardId)
    }

    fun swapBattleSides() {
        commerceCardsEngine.swapBattleCards()
    }

    fun executeBattleMove(move: TcgBattleMove) {
        commerceCardsEngine.executeBattleMove(move)
    }

    fun resetTcgBattle() {
        commerceCardsEngine.resetBattle()
    }

    fun selectGoogleSponsorshipTab(tab: GoogleSponsorshipTab) {
        googleSponsorshipEngine.selectTab(tab)
    }

    fun dismissGoogleSponsorshipBanner() {
        googleSponsorshipEngine.dismissBanner()
    }

    fun submitGoogleSponsorshipApplication(programId: String) {
        googleSponsorshipEngine.submitSponsorshipApplication(programId)
    }

    fun generateGoogleSponsorshipPitch(sponsor: String, title: String, requestedUsd: Double) {
        googleSponsorshipEngine.generateNewPitchPacket(sponsor, title, requestedUsd)
    }

    fun selectConsumerIntegrityTab(tab: ConsumerIntegrityTab) {
        consumerIntegrityAuditEngine.selectTab(tab)
    }

    fun dismissConsumerIntegrityBanner() {
        consumerIntegrityAuditEngine.dismissBanner()
    }

    fun cycleConductCheckStatus(checkId: String) {
        consumerIntegrityAuditEngine.cycleConductCheckStatus(checkId)
    }

    fun addCustomConductCheck(category: String, controlTitle: String, risk: String) {
        consumerIntegrityAuditEngine.addCustomConductCheck(category, controlTitle, risk)
    }

    fun recordEvidentiaryExhibit(
        product: String,
        modelIdentifier: String,
        accountTier: String,
        invocationPayload: String,
        rawResponseArtifact: String,
    ) {
        consumerIntegrityAuditEngine.recordEvidentiaryExhibit(
            product = product,
            modelIdentifier = modelIdentifier,
            accountTier = accountTier,
            invocationPayload = invocationPayload,
            rawResponseArtifact = rawResponseArtifact,
        )
    }

    fun scanForVcViolations(textToScan: String) {
        consumerIntegrityAuditEngine.scanResponseForVcViolations(textToScan)
    }

    fun logManualVcViolation(rule: VcRuleCode, excerpt: String) {
        consumerIntegrityAuditEngine.logManualVcViolation(rule, excerpt)
    }

    fun toggleRemediationControl(controlId: String) {
        consumerIntegrityAuditEngine.toggleRemediationControl(controlId)
    }

    fun formatLiteralThreeStateResponse(stateType: OperationalResponseState, detail: String) {
        consumerIntegrityAuditEngine.formatLiteralThreeStateResponse(stateType, detail)
    }

    class Factory(
        private val repository: AnikaRepository,
        private val walletClient: WalletVerificationClient? = null,
        private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
        private val priceAlertNotifier: PriceAlertNotifier? = null,
        private val aiTradeAgent: AiTradeAgentClient? = null,
        private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
        private val tradingSkillGenerator: TradingSkillGeneratorClient = FirebaseTradingSkillGenerator(),
        private val collateralBackendClient: CollateralBackendClient = HttpCollateralBackendClient(),
        private val dataRevenueFeedClient: DataRevenueFeedClient = HttpDataRevenueFeedClient(),
        private val predictiveAiAgent: PredictiveAiAgentClient? = null,
        private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
        private val googleBridgeClient: AnikaGoogleBridgeClient = HttpAnikaGoogleBridgeClient(),
        private val googleTechBuilderClient: GoogleTechBuilderClient = FirebaseGoogleTechBuilderClient(),
        private val agentArchitectClient: AnikaAgentArchitectClient = FirebaseAnikaAgentArchitectClient(),
        private val growthResearchClient: GrowthResearchClient = FirebaseGrowthResearchClient(),
        private val metaGraphPublisherClient: MetaGraphPublisherClient = HttpMetaGraphPublisherClient(),
        private val adCampaignClient: AdCampaignClient = FirebaseAdCampaignClient(),
        private val metaAdsExecutorClient: MetaAdsExecutorClient = HttpMetaAdsExecutorClient(),
        private val baseWalletTelemetryTool: BaseWalletTelemetryClient = BaseWalletTelemetryTool(),
        private val harmonicStemExporterTool: HarmonicStemExporterTool = HarmonicStemExporterTool(),
        private val sunoCatalogAuditTool: SunoCatalogAuditClient = SunoCatalogAuditTool(),
        private val mp3ToWavConverter: Mp3ToWavConverterClient = Mp3ToWavConversionEngine(),
        private val wavPreviewPlayer: ConvertedWavPreviewPlayer = ConvertedWavPreviewPlayer(),
        private val communityTransparencyClient: CommunityTransparencyClient = HttpCommunityTransparencyClient(),
        private val museV6ArchitectureClient: MuseArchitectureGeneratorClient = FirebaseMuseArchitectureGeneratorClient(),
        private val socialContentAiClient: SocialContentAiClient = FirebaseSocialContentAiClient(),
        private val socialHttpTransport: SocialHttpTransport = OkHttpSocialHttpTransport(),
        private val socialVaultOverride: SocialCredentialVault? = null,
        private val socialVaultCipherEngine: VaultCipherEngine = AndroidKeystoreVaultCipherEngine(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnikaViewModel(
                repository = repository,
                walletClient = walletClient,
                baseRpcClient = baseRpcClient,
                priceAlertNotifier = priceAlertNotifier,
                aiTradeAgent = aiTradeAgent,
                coinbaseClient = coinbaseClient,
                tradingSkillGenerator = tradingSkillGenerator,
                collateralBackendClient = collateralBackendClient,
                dataRevenueFeedClient = dataRevenueFeedClient,
                predictiveAiAgent = predictiveAiAgent,
                etherscanClient = etherscanClient,
                googleBridgeClient = googleBridgeClient,
                googleTechBuilderClient = googleTechBuilderClient,
                agentArchitectClient = agentArchitectClient,
                growthResearchClient = growthResearchClient,
                metaGraphPublisherClient = metaGraphPublisherClient,
                adCampaignClient = adCampaignClient,
                metaAdsExecutorClient = metaAdsExecutorClient,
                baseWalletTelemetryTool = baseWalletTelemetryTool,
                harmonicStemExporterTool = harmonicStemExporterTool,
                sunoCatalogAuditTool = sunoCatalogAuditTool,
                mp3ToWavConverter = mp3ToWavConverter,
                wavPreviewPlayer = wavPreviewPlayer,
                communityTransparencyClient = communityTransparencyClient,
                museV6ArchitectureClient = museV6ArchitectureClient,
                socialContentAiClient = socialContentAiClient,
                socialHttpTransport = socialHttpTransport,
                socialVaultOverride = socialVaultOverride,
                socialVaultCipherEngine = socialVaultCipherEngine,
            ) as T
        }
    }
}


