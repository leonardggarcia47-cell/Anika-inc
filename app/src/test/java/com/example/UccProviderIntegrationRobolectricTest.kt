package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AssetClassificationType
import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderConnectionStatus
import com.example.nexus.MuseBusinessSecurityEngine
import com.example.nexus.UniversalAssetTransferEngine
import com.example.nexus.UniversalConnectTab
import com.example.nexus.UniversalConnectUiState
import com.example.ucc.CscGlobalUccAdapter
import com.example.ucc.CtCorpUccAdapter
import com.example.ucc.GaGscccaWebServiceAdapter
import com.example.ucc.NyDosXml2025Adapter
import com.example.ucc.UccConnectEngine
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ucc.UccJurisdictionRouter
import com.example.ucc.UccProviderCredentials
import com.example.ucc.UccProviderError
import com.example.ucc.WaDolXmlAdapter
import com.example.ui.screens.UniversalConnectScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UccProviderIntegrationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun providersSeedTruthfullyWithoutClaimingLiveConnection() = runBlocking {
        val engine = UccConnectEngine(
            uccDao = db.uccProviderDao(),
            universalConnectDao = db.universalConnectDao(),
            mobilityDao = db.universalAssetMobilityDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            ledgerDao = db.ledgerAuditDao(),
            bizOpsDao = db.museBusinessOpsDao(),
            aiDevPlatformDao = db.aiDevPlatformDao(),
            credentialResolver = { UccProviderCredentials("", "", "Unconfigured") },
        )
        engine.ensureSeeded()

        val providers = db.uccProviderDao().getAllProvidersSnapshot()
        assertEquals(5, providers.size)
        providers.forEach { p ->
            assertTrue(
                "Seeded unconfigured provider ${p.providerId} must never claim operational/connected",
                p.connectionStatus == UccProviderConnectionStatus.CONFIGURATION_REQUIRED.name ||
                    p.connectionStatus == UccProviderConnectionStatus.UNCONNECTED.name,
            )
            assertFalse(p.credentialsConfigured)
        }

        // Commercial providers reject unconfigured calls honestly
        val cscTest = engine.testProviderConnection(CscGlobalUccAdapter.PROVIDER_ID).getOrThrow()
        assertFalse(cscTest.success)
        assertTrue(cscTest.error is UccProviderError.MissingCredentials)

        val ctTest = engine.testProviderConnection(CtCorpUccAdapter.PROVIDER_ID).getOrThrow()
        assertFalse(ctTest.success)
        assertTrue(ctTest.error is UccProviderError.UnsupportedCapability)

        // Dev tool registry seeded cleanly without altering 343 Biz tools
        val devTools = db.aiDevPlatformDao().getDevToolsOnce()
        assertTrue(devTools.any { it.toolId == "ucc_wa_dol_xml_connector" })
        assertTrue(devTools.any { it.toolId == "ucc_art9_jurisdiction_router" })
    }

    @Test
    fun distinctProtocolsConnectionTransitionsAndUnsupportedOpsWorkAsSpecified() = runBlocking {
        var nextHttpStatus = 200
        val capturedPayloads = mutableListOf<String>()

        val fakeTransport = object : UccHttpTransport {
            override suspend fun post(
                url: String,
                body: String,
                contentType: String,
                headers: Map<String, String>,
            ): UccHttpResponse {
                capturedPayloads += "$url\n$body"
                return when {
                    nextHttpStatus == 401 -> UccHttpResponse(401, "<Error>Invalid subscriber token</Error>")
                    nextHttpStatus >= 500 -> UccHttpResponse(503, "<Error>Service temporarily unavailable</Error>")
                    url.contains("dol.wa.gov") -> UccHttpResponse(
                        200,
                        """
                        <WaDolUccAck>
                            <Status>ACCEPTED</Status>
                            <FilingNumber>2026-345-9910-8</FilingNumber>
                            <TransactionId>WA-TX-77881</TransactionId>
                            <AcknowledgmentId>WA-ACK-9912</AcknowledgmentId>
                            <SearchMatches>ANIKA INCORPORATED — Active UCC-1 #2026-345-9910-8</SearchMatches>
                        </WaDolUccAck>
                        """.trimIndent(),
                    )
                    url.contains("gsccca.org") -> UccHttpResponse(
                        200,
                        """
                        <soap:Envelope><soap:Body><gs:UccResponse>
                            <gs:Status>ACCEPTED</gs:Status>
                            <gs:FilingNumber>GA-067-2026-00412</gs:FilingNumber>
                            <gs:TransactionId>GA-WS-4421</gs:TransactionId>
                            <gs:PaymentReceiptId>GA-PAY-8812</gs:PaymentReceiptId>
                        </gs:UccResponse></soap:Body></soap:Envelope>
                        """.trimIndent(),
                    )
                    else -> UccHttpResponse(
                        200,
                        """
                        <NydosUcc2025Response>
                            <ValidationStatus>VALIDATED_ACCEPTED</ValidationStatus>
                            <FilingNumber>NY-20261211-00912</FilingNumber>
                            <TrackingId>NY-TRK-5501</TrackingId>
                            <AcknowledgmentCode>NY-ACK-2025-11</AcknowledgmentCode>
                        </NydosUcc2025Response>
                        """.trimIndent(),
                    )
                }
            }

            override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse =
                UccHttpResponse(200, "")
        }

        val engine = UccConnectEngine(
            uccDao = db.uccProviderDao(),
            universalConnectDao = db.universalConnectDao(),
            httpTransport = fakeTransport,
            credentialResolver = { id ->
                UccProviderCredentials("TEST_ID_$id", "TEST_SECRET_TOKEN_99", "Test Secrets")
            },
        )
        engine.ensureSeeded()

        // 1. Test WA DOL XML Ping -> TESTED
        val waPing = engine.testProviderConnection(WaDolXmlAdapter.PROVIDER_ID).getOrThrow()
        assertTrue(waPing.success)
        assertTrue(waPing.rawRequestPayload.contains("<WaDolUccEnvelope"))
        assertEquals(
            UccProviderConnectionStatus.TESTED.name,
            db.uccProviderDao().getProviderById(WaDolXmlAdapter.PROVIDER_ID)!!.connectionStatus,
        )

        // 2. Execute WA Debtor Search -> OPERATIONAL
        val waSearch = engine.executeProviderQuery(
            providerId = WaDolXmlAdapter.PROVIDER_ID,
            operationType = UccOperationType.SEARCH_DEBTOR,
            debtorName = "ANIKA INCORPORATED",
        ).getOrThrow()
        assertTrue(waSearch.success)
        assertEquals(
            UccProviderConnectionStatus.OPERATIONAL.name,
            db.uccProviderDao().getProviderById(WaDolXmlAdapter.PROVIDER_ID)!!.connectionStatus,
        )

        // 3. Test GA SOAP & NY DOS 2025 XML distinct envelopes
        val gaPing = engine.testProviderConnection(GaGscccaWebServiceAdapter.PROVIDER_ID).getOrThrow()
        assertTrue(gaPing.success)
        assertTrue(gaPing.rawRequestPayload.contains("<soapenv:Envelope"))

        val nyPing = engine.testProviderConnection(NyDosXml2025Adapter.PROVIDER_ID).getOrThrow()
        assertTrue(nyPing.success)
        assertTrue(nyPing.rawRequestPayload.contains("<NydosUcc2025Transmission"))

        // 4. NY DOS unsupported capability returns explicit failure (not fake success)
        val nyUnsupported = engine.executeProviderQuery(
            providerId = NyDosXml2025Adapter.PROVIDER_ID,
            operationType = UccOperationType.SEARCH_DEBTOR,
            debtorName = "ANIKA INCORPORATED",
        ).getOrThrow()
        assertFalse(nyUnsupported.success)
        assertTrue(nyUnsupported.error is UccProviderError.UnsupportedCapability)

        // 5. Environment switch resets status until re-tested
        val switched = engine.toggleProviderEnvironment(WaDolXmlAdapter.PROVIDER_ID, useSandbox = false).getOrThrow()
        assertEquals("PRODUCTION", switched.activeEnvironment)
        assertEquals(UccProviderConnectionStatus.DISCONNECTED.name, switched.connectionStatus)

        // 6. Auth rejection -> DISCONNECTED; 503 -> DEGRADED
        nextHttpStatus = 401
        val authFail = engine.testProviderConnection(GaGscccaWebServiceAdapter.PROVIDER_ID).getOrThrow()
        assertFalse(authFail.success)
        assertEquals(
            UccProviderConnectionStatus.DISCONNECTED.name,
            db.uccProviderDao().getProviderById(GaGscccaWebServiceAdapter.PROVIDER_ID)!!.connectionStatus,
        )

        nextHttpStatus = 503
        val serverFail = engine.testProviderConnection(NyDosXml2025Adapter.PROVIDER_ID).getOrThrow()
        assertFalse(serverFail.success)
        assertEquals(
            UccProviderConnectionStatus.DEGRADED.name,
            db.uccProviderDao().getProviderById(NyDosXml2025Adapter.PROVIDER_ID)!!.connectionStatus,
        )
    }

    @Test
    fun tenStepFilingLifecycleFounderGateSevenStatesAssetAndLedgerLinksWorkEndToEnd() = runBlocking {
        val assetEngine = UniversalAssetTransferEngine(
            mobilityDao = db.universalAssetMobilityDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
        )
        val asset = assetEngine.registerNewAsset(
            name = "ANIKA Master Acoustic Vault IP",
            type = AssetClassificationType.MUSIC_AUDIO,
            originApp = "GARCIA_SOUNDS",
            fileOrContractRef = "ISRC-US-ANK-26001",
            declaredValuationUsd = 500_000.0,
        )

        val secEngine = MuseBusinessSecurityEngine(db.museBusinessOpsDao())
        secEngine.ensureSecuritySeeded()

        val fakeTransport = object : UccHttpTransport {
            override suspend fun post(url: String, body: String, contentType: String, headers: Map<String, String>) =
                UccHttpResponse(
                    200,
                    """
                    <WaDolUccAck>
                        <Status>ACCEPTED</Status>
                        <FilingNumber>2026-888-1234-5</FilingNumber>
                        <TransactionId>WA-SUB-1001</TransactionId>
                        <AcknowledgmentId>WA-RCPT-2026-1001</AcknowledgmentId>
                    </WaDolUccAck>
                    """.trimIndent(),
                )

            override suspend fun get(url: String, headers: Map<String, String>) = UccHttpResponse(200, "")
        }

        val engine = UccConnectEngine(
            uccDao = db.uccProviderDao(),
            universalConnectDao = db.universalConnectDao(),
            mobilityDao = db.universalAssetMobilityDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            ledgerDao = db.ledgerAuditDao(),
            bizOpsDao = db.museBusinessOpsDao(),
            securityEngine = secEngine,
            httpTransport = fakeTransport,
            credentialResolver = { UccProviderCredentials("WA-SUB-01", "WA-SECRET-99999", "Secrets Panel") },
        )

        // Step 1-3: Prepare & Validate UCC-1
        val prepared = engine.prepareAndValidateFiling(
            providerId = WaDolXmlAdapter.PROVIDER_ID,
            universalAssetId = asset.universalAssetId,
            debtorName = "ANIKA INCORPORATED",
            debtorEntityType = "REGISTERED_ORG",
            debtorJurisdictionCode = "US-WA",
            debtorAddress = "Bellevue, WA 98004",
            securedPartyName = "ANIKA CAPITAL / Leonard Garcia",
            securedPartyAddress = "Bellevue, WA",
            collateralDescription = "All IP master recordings & licensing streams under Security Agreement",
            securityAgreementRef = "SEC-AGR-9001",
            loanAccountId = "LOAN-ANK-777",
            obligationAmountUsd = 150_000.0,
            filingType = "UCC-1",
        ).getOrThrow()

        assertEquals("VERIFIED_ASSET_TITLE", prepared.ownershipStatus)
        assertEquals("SECURITY_AGREEMENT_ATTACHED", prepared.attachmentStatus)
        assertEquals("UNPERFECTED", prepared.perfectionStatus)
        assertEquals("DRAFT_VALIDATED", prepared.filingAcceptanceStatus)
        assertFalse(prepared.founderAuthorized)
        assertTrue(prepared.rawRequestPayload.contains("<WaDolUccEnvelope"))

        // Step 4 security check: Unapproved submission MUST fail
        val unapprovedSubmit = engine.submitAuthorizedFiling(prepared.filingId)
        assertTrue(unapprovedSubmit.isFailure)

        // Non-MFA or non-Founder approval MUST fail
        assertTrue(engine.authorizeFilingWithFounderGate(prepared.filingId, mfaVerified = false).isFailure)
        assertTrue(engine.authorizeFilingWithFounderGate(prepared.filingId, approverActorId = "EXTERNAL_AGENT", mfaVerified = true).isFailure)

        // Step 4: Valid Founder MFA authorization
        val authorized = engine.authorizeFilingWithFounderGate(prepared.filingId, mfaVerified = true).getOrThrow()
        assertTrue(authorized.founderAuthorized)
        assertTrue(authorized.approvalGateId.isNotBlank())

        // Step 5-8 & 10: Submit -> Capture raw response -> Update 7 states & Universal Asset & Ledger
        val submitted = engine.submitAuthorizedFiling(prepared.filingId).getOrThrow()
        assertEquals("2026-888-1234-5", submitted.filingNumber)
        assertEquals("WA-RCPT-2026-1001", submitted.receiptReference)
        assertEquals("PERFECTED_BY_FILING", submitted.perfectionStatus)
        assertEquals("FILING_PRIORITY_ESTABLISHED", submitted.priorityStatus)
        assertEquals("FEE_DISBURSED", submitted.fundingStatus)
        assertEquals("NONE", submitted.releaseStatus)
        assertTrue(submitted.continuationDateIso.isNotBlank())

        // Verify Asset Registry & Universal Asset Ledger links
        val linkedAsset = db.universalAssetMobilityDao().getAssetById(asset.universalAssetId)!!
        assertTrue(linkedAsset.relatedAgreementsCsv.contains("UCC:2026-888-1234-5"))
        val ledgerEntries = db.ledgerAuditDao().observeLedgerAuditEntries().first()
        assertTrue(ledgerEntries.any { it.transactionId == "UCC-${prepared.filingId}" && it.txHash == "2026-888-1234-5" })

        // Step 9: Reconcile
        val reconciled = engine.reconcileFilingStatus(prepared.filingId).getOrThrow()
        assertTrue(reconciled.filingAcceptanceStatus.contains("RECONCILED"))
    }

    @Test
    fun jurisdictionRouterPreventsBlindWashingtonDefaulting() {
        val waAdapter = WaDolXmlAdapter()
        val gaAdapter = GaGscccaWebServiceAdapter()

        // Delaware corp should NOT route to Washington DOL
        val deDecision = UccJurisdictionRouter.evaluateRouting(
            debtorEntityType = "REGISTERED_ORG",
            debtorJurisdictionCode = "US-DE",
            collateralClass = "GENERAL_INTANGIBLES_IP",
            selectedProviderId = WaDolXmlAdapter.PROVIDER_ID,
            providerCapabilities = waAdapter.capabilities,
        )
        assertFalse(deDecision.isCompatibleWithProvider)
        assertNotNull(deDecision.mismatchWarning)

        // Georgia corp routes cleanly to GA GSCCCA
        val gaDecision = UccJurisdictionRouter.evaluateRouting(
            debtorEntityType = "REGISTERED_ORG",
            debtorJurisdictionCode = "US-GA",
            collateralClass = "GENERAL_INTANGIBLES_IP",
            selectedProviderId = GaGscccaWebServiceAdapter.PROVIDER_ID,
            providerCapabilities = gaAdapter.capabilities,
        )
        assertTrue(gaDecision.isCompatibleWithProvider)
        assertEquals(GaGscccaWebServiceAdapter.PROVIDER_ID, gaDecision.recommendedProviderId)
    }

    @Test
    fun uccConnectTabRendersProviderRegistryAndRoutingUiTruthfully() {
        val engine = UccConnectEngine(uccDao = db.uccProviderDao())
        val providers = runBlocking {
            engine.ensureSeeded()
            db.uccProviderDao().getAllProvidersSnapshot()
        }

        composeRule.setContent {
            AnikaTheme {
                UniversalConnectScreen(
                    state = UniversalConnectUiState(
                        activeTab = UniversalConnectTab.UCC_CONNECT,
                        uccProviders = providers,
                    ),
                    onSelectTab = {},
                    onRegisterAgent = { _, _, _, _, _, _, _ -> },
                    onDelegateTask = { _, _, _, _ -> },
                    onAuthorizePayment = { _, _, _, _ -> },
                    onDismissMessages = {},
                    onOpenNexusDashboard = {},
                )
            }
        }

        composeRule.onNodeWithTag("ucc_connect_truth_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("universal_connect_lazy_list")
            .performScrollToNode(hasTestTag("ucc_provider_card_WA_DOL_UCC_XML"))
        composeRule.onNodeWithTag("ucc_provider_card_WA_DOL_UCC_XML").assertIsDisplayed()
        composeRule.onNodeWithTag("ucc_status_badge_WA_DOL_UCC_XML").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("CONFIGURATION REQUIRED", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
