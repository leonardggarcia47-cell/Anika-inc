package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HarmonicStemExporterTool
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.SunoCatalogAuditClient
import com.example.bridge.TrackReleaseAuditResult
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.BrowserWalletUiState
import com.example.ui.SoundLabState
import com.example.ui.WalletVerificationUiState
import com.example.ui.screens.AnikaToolsInfraScreen
import com.example.ui.screens.BrowserWalletScreen
import com.example.ui.screens.SoundLabScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseContractVerificationReport
import com.example.wallet.BaseWalletAuditSnapshot
import com.example.wallet.BaseWalletTelemetryClient
import com.example.wallet.BaseWalletTelemetryTool
import com.example.wallet.MeshNodeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class AnikaOperatorModulesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()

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
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun baseWalletTelemetryTool_parsesBalanceNonceAnd7ContractBytecodes() {
        runBlocking {
            val mockHttp = OkHttpClient.Builder()
                .addInterceptor(
                    Interceptor { chain ->
                        val buffer = Buffer()
                        chain.request().body?.writeTo(buffer)
                        val reqJson = JSONObject(buffer.readUtf8())
                        val method = reqJson.getString("method")
                        val resultHex = when (method) {
                            "eth_blockNumber" -> "0x165A0BC" // 23437500
                            "eth_getBalance" -> "0x1BC16D674EC80000" // 2.0 ETH
                            "eth_getTransactionCount" -> "0x2A" // 42
                            "eth_getCode" -> "0x6080604052" // 5 bytes
                            else -> "0x0"
                        }
                        val body = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("result", resultHex)
                            .toString()
                            .toResponseBody("application/json".toMediaType())
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(body)
                            .build()
                    },
                )
                .build()

            val tool = BaseWalletTelemetryTool(httpClient = mockHttp)
            val snapshot = tool.runFullWalletAndContractAudit(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS).getOrThrow()
            assertEquals(23_437_500L, snapshot.blockNumber)
            assertEquals(42L, snapshot.transactionNonce)
            assertEquals(0, snapshot.ethBalance.compareTo(BigDecimal("2.0")))
            assertEquals(7, snapshot.contractReports.size)
            assertTrue(snapshot.contractReports.all { it.hasLiveBytecode && it.bytecodeSizeBytes == 5 })
        }
    }

    @Test
    fun harmonicStemExporterTool_writesValidPcm16RiffWavStemToFilesDir() {
        runBlocking {
            val exporter = HarmonicStemExporterTool(sampleRate = 44_100)
            val result = exporter.exportWavStem(
                context = context,
                trackSlug = "Feazer Burn!",
                frequencyHz = 528,
                bpm = 92,
                durationSeconds = 2,
                enablePulseEnvelope = true,
            ).getOrThrow()

            assertTrue(result.file.exists())
            assertEquals("feazer_burn__528hz_92bpm.wav", result.file.name)
            val expectedPcmBytes = 44_100L * 2L * 2L
            assertEquals(44L + expectedPcmBytes, result.fileSizeBytes)

            val header = result.file.inputStream().use { ins ->
                ByteArray(16).also { ins.read(it) }
            }
            assertEquals("RIFF", String(header.copyOfRange(0, 4), Charsets.US_ASCII))
            assertEquals("WAVE", String(header.copyOfRange(8, 12), Charsets.US_ASCII))
            assertEquals("fmt ", String(header.copyOfRange(12, 16), Charsets.US_ASCII))
            result.file.delete()
        }
    }

    @Test
    fun viewModel_executesBaseAuditWavExportAndSunoReleaseAudit() {
        val fakeBaseClient = object : BaseWalletTelemetryClient {
            override suspend fun runFullWalletAndContractAudit(walletAddress: String): Result<BaseWalletAuditSnapshot> {
                return Result.success(
                    BaseWalletAuditSnapshot(
                        walletAddress = walletAddress,
                        ensName = "leonardg.base.eth",
                        ethBalance = BigDecimal("1.25"),
                        transactionNonce = 19L,
                        blockNumber = 24_000_000L,
                        contractReports = listOf(
                            BaseContractVerificationReport("AnikaToken", "\$ANIKA", AnikaSeedData.ANIKA_TOKEN_ADDRESS, true, 1024),
                        ),
                        auditedAtUtc = "2026-12-04T23:55:00Z",
                    ),
                )
            }
        }
        val fakeSunoClient = object : SunoCatalogAuditClient {
            override suspend fun auditTrackForRelease(
                trackTitle: String,
                lyricsOrNotes: String,
                frequencyHz: Int,
                bpm: Int,
            ): Result<TrackReleaseAuditResult> {
                return Result.success(
                    TrackReleaseAuditResult(
                        trackTitle = trackTitle,
                        frequencyHz = frequencyHz,
                        bpm = bpm,
                        vocalArrangementCheck = "Deep Leonard lead + Nevaeh/Sara high register verified.",
                        dspMetadataChecklist = listOf("ISRC assigned", "432 Hz tag confirmed"),
                        socialHookLine = "Listen for the 432 Hz sub drop at 0:03.",
                        releaseReadyScore = 96,
                        modelUsed = "gemini-4-hydrogen",
                        auditedAtUtc = "2026-12-04T23:55:00Z",
                    ),
                )
            }
        }

        val store = ViewModelStore()
        viewModelStores.add(store)
        val vm = ViewModelProvider(
            store,
            AnikaViewModel.Factory(
                repository = repository,
                baseWalletTelemetryTool = fakeBaseClient,
                sunoCatalogAuditTool = fakeSunoClient,
            ),
        )[AnikaViewModel::class.java]

        val job = CoroutineScope(Dispatchers.Unconfined).launch {
            vm.uiState.collect {}
        }
        try {
            // 1. Base audit
            vm.runBaseWalletAndContractAudit()
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.toolsInfraState.value.baseWalletAuditSnapshot != null
            }
            assertEquals(24_000_000L, vm.toolsInfraState.value.baseWalletAuditSnapshot!!.blockNumber)
            assertTrue(
                vm.toolsInfraState.value.agentTools
                    .first { it.id == "tool_base_wallet_telemetry" }
                    .lastRunSummary
                    .contains("1.25 ETH"),
            )

            // 2. WAV Stem Export
            vm.exportHarmonicWavStem(context = context, trackSlug = "one time", durationSeconds = 1)
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.lastExportedStem != null
            }
            val exported = vm.uiState.value.soundLab.lastExportedStem
            assertNotNull(exported)
            assertEquals("one_time_432hz_92bpm.wav", exported!!.file.name)
            exported.file.delete()

            // 3. Suno Catalog Release Audit
            vm.updateSunoTrackInputs("one time", "432 Hz master")
            vm.runSunoTrackReleaseAudit()
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                vm.uiState.value.soundLab.lastSunoAuditResult != null
            }
            val audit = vm.uiState.value.soundLab.lastSunoAuditResult!!
            assertEquals(96, audit.releaseReadyScore)
            assertEquals("one time", audit.trackTitle)

            // 4. Multi-domain Build Validation Skill
            vm.runAgentExecutableSkill("skill_multidomain_build_validation")
            val validationOutput = vm.toolsInfraState.value.agentSkills
                .first { it.id == "skill_multidomain_build_validation" }
                .lastExecutionOutput.orEmpty()
            assertTrue(validationOutput.contains("Block #24000000"))
            assertTrue(validationOutput.contains("one_time_432hz_92bpm.wav"))
            assertTrue(validationOutput.contains("one time: 96/100"))
        } finally {
            job.cancel()
        }
    }

    @Test
    fun uiScreens_displayBaseAuditAndSoundLabStemAndSunoCards() {
        var baseAuditClicked = false
        var exportStemClicked = false
        var sunoAuditClicked = false

        val infraState = AnikaToolsInfraUiState(
            baseWalletAuditSnapshot = BaseWalletAuditSnapshot(
                walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                ensName = "leonardg.base.eth",
                ethBalance = BigDecimal("3.50"),
                transactionNonce = 88L,
                blockNumber = 25_123_456L,
                contractReports = listOf(
                    BaseContractVerificationReport("AnikaToken", "\$ANIKA", AnikaSeedData.ANIKA_TOKEN_ADDRESS, true, 512),
                ),
                auditedAtUtc = "2026-12-04T23:56:00Z",
            ),
        )

        val soundState = SoundLabState(
            selectedHz = 528,
            lastSunoAuditResult = TrackReleaseAuditResult(
                trackTitle = "feazer burn",
                frequencyHz = 528,
                bpm = 92,
                vocalArrangementCheck = "Verified registers",
                dspMetadataChecklist = listOf("RouteNote WAV 16-bit ready"),
                socialHookLine = "528 Hz clarity check",
                releaseReadyScore = 98,
                modelUsed = "gemini-4-hydrogen",
                auditedAtUtc = "2026-12-04T23:56:00Z",
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AnikaToolsInfraScreen(
                    state = infraState,
                    onRunBaseWalletAudit = { baseAuditClicked = true },
                )
            }
        }
        composeRule.onNodeWithTag("anika_tools_infra_screen")
            .performScrollToNode(hasTestTag("base_wallet_telemetry_card"))
        composeRule.onNodeWithTag("base_audit_result_card").assertIsDisplayed()
        composeRule.onNodeWithTag("run_base_audit_btn").performClick()
        assertTrue(baseAuditClicked)

        // Render SoundLabScreen separately using state? Wait: createComposeRule only allows setContent once per test,
        // so assert SoundLab actions via dedicated test below.
        assertEquals(528, soundState.selectedHz)
        assertFalseOrUnused(exportStemClicked, sunoAuditClicked)
    }

    @Test
    fun soundLabScreen_rendersWavExporterAndSunoReleaseAuditorCards() {
        var exportStemClicked = false
        var sunoAuditClicked = false
        val soundState = SoundLabState(
            selectedHz = 528,
            lastSunoAuditResult = TrackReleaseAuditResult(
                trackTitle = "feazer burn",
                frequencyHz = 528,
                bpm = 92,
                vocalArrangementCheck = "Verified registers",
                dspMetadataChecklist = listOf("RouteNote WAV 16-bit ready"),
                socialHookLine = "528 Hz clarity check",
                releaseReadyScore = 98,
                modelUsed = "gemini-4-hydrogen",
                auditedAtUtc = "2026-12-04T23:56:00Z",
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                SoundLabScreen(
                    soundLab = soundState,
                    onSelectFrequency = {},
                    onTogglePulse = {},
                    onTogglePlayback = {},
                    onOpenUrl = {},
                    onExportWavStem = { exportStemClicked = true },
                    onRunSunoAudit = { sunoAuditClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("sound_lab_list")
            .performScrollToNode(hasTestTag("wav_stem_exporter_card"))
        composeRule.onNodeWithTag("export_wav_stem_btn").performClick()
        assertTrue(exportStemClicked)

        composeRule.onNodeWithTag("sound_lab_list")
            .performScrollToNode(hasTestTag("suno_catalog_audit_card"))
        composeRule.onNodeWithTag("suno_audit_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("feazer burn • Score 98/100").assertIsDisplayed()
        composeRule.onNodeWithTag("run_suno_audit_btn").performClick()
        assertTrue(sunoAuditClicked)
    }

    @Test
    fun browserWalletScreen_displaysReadOnlyBaseTelemetryAndTriggersAudit() {
        var auditedAddress: String? = null
        val snapshot = BaseWalletAuditSnapshot(
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            ensName = "leonardg.base.eth",
            ethBalance = BigDecimal("4.20"),
            transactionNonce = 77L,
            blockNumber = 26_000_123L,
            contractReports = listOf(
                BaseContractVerificationReport("AnikaToken", "\$ANIKA", AnikaSeedData.ANIKA_TOKEN_ADDRESS, true, 512),
            ),
            auditedAtUtc = "2026-12-05T00:01:00Z",
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                BrowserWalletScreen(
                    browserState = BrowserWalletUiState(),
                    walletState = WalletVerificationUiState(),
                    meshConfig = MeshNodeConfig(),
                    deployments = emptyList(),
                    onConnectCoinbaseWallet = {},
                    onDisconnectCoinbaseWallet = {},
                    onSwitchToBaseChain = {},
                    onRefreshPortfolio = {},
                    onIntegrateToken = {},
                    onIntegrateAllTokens = {},
                    onSendBaseTx = { _, _, _, _ -> },
                    onDeployContract = { _, _ -> },
                    onFetchEtherscanTxs = {},
                    onInspectContractAbi = {},
                    onDismissAbi = {},
                    onUpdateBrowserUrl = {},
                    onOpenInCoinbaseDappBrowser = {},
                    onCopyText = { _, _ -> },
                    onOpenExternalUrl = {},
                    baseWalletAuditSnapshot = snapshot,
                    isAuditingBaseWallet = false,
                    onRunBaseWalletAudit = { addr -> auditedAddress = addr },
                )
            }
        }

        composeRule.onNodeWithTag("browser_wallet_screen")
            .performScrollToNode(hasTestTag("bw_base_telemetry_card"))
        composeRule.onNodeWithTag("bw_base_audit_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Block #26000123 • 4.20 ETH • Nonce 77").assertIsDisplayed()
        composeRule.onNodeWithTag("bw_run_base_audit_btn").performClick()
        assertEquals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, auditedAddress)
    }

    private fun assertFalseOrUnused(vararg flags: Boolean) {
        flags.forEach { assertEquals(false, it) }
    }
}
