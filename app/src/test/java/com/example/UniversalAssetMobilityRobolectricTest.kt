package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.*
import com.example.data.repository.AnikaRepository
import com.example.nexus.UniversalAssetTransferEngine
import com.example.ui.AnikaViewModel
import com.example.ui.screens.UniversalAssetCenterScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UniversalAssetMobilityRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private lateinit var engine: UniversalAssetTransferEngine

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        // Seed some representative records across multiple source tables
        db.verifiedAssetDao().upsertVerifiedAsset(
            VerifiedAssetRecord(
                id = "VA-2026-001",
                title = "Garcia Sounds Sound-Bed Master",
                subtitle = "Master Audio Recording",
                docketOrReceipt = "DOC-VA-001",
                dateLabel = "2026-12-09",
                valuationUsd = 15000000L,
                secondaryValueLabel = "Base Mainnet 8453",
                anchorOrSigner = "Leonard Garcia",
                referenceHash = "0x12345678",
                statusBadge = "Verified",
                status = "Verified",
            )
        )

        db.recipeDeedDao().insertRecipeDeed(
            RecipeDeedEntry(
                id = "DEED-SALSA-01",
                title = "Leonard Garcia Artisan Heirloom Recipe",
                category = "Culinary IP",
                valuationUsd = 2500000L,
                considerationBorrowedUsd = 0L,
                settlementRail = "Base Mainnet 8453",
                deedIdentifier = "DEED-001",
                grantee = "Leonard Garcia",
                date = "2026-12-09",
            )
        )

        repository = AnikaRepository(
            dao = db.creatorLinkDao(),
            ledgerDao = db.ledgerAuditDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            recipeDeedDao = db.recipeDeedDao(),
            ownershipAttestationDao = db.ownershipAttestationDao(),
            ethPriceAlertDao = db.ethPriceAlertDao(),
            agentTradeProposalDao = db.agentTradeProposalDao(),
            universalAssetMobilityDao = db.universalAssetMobilityDao(),
            masterIpCatalogDao = db.masterIpCatalogDao(),
            musicAssetDao = db.musicAssetDao(),
            blockchainDao = db.blockchainDao(),
            nftAgentDao = db.nftAgentDao(),
            movieStudioDao = db.movieStudioDao(),
            museBusinessOpsDao = db.museBusinessOpsDao(),
        )

        engine = repository.universalAssetTransferEngine
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testDiscoveryAndInventoryAcrossEcosystem() = runBlocking {
        val discoveredCount = engine.discoverAndInventoryAllEcosystemAssets()
        assertTrue("Expected discovered assets > 0, got $discoveredCount", discoveredCount >= 3)

        val allAssets = db.universalAssetMobilityDao().getAllAssetsSnapshot()
        assertFalse("Asset list should not be empty", allAssets.isEmpty())

        // Verify universal asset ID prefix and un-locked invariant
        allAssets.forEach { asset ->
            assertTrue("ID should start with UAM-, got ${asset.universalAssetId}", asset.universalAssetId.startsWith("UAM-"))
            assertFalse("Asset ${asset.universalAssetId} must not be vault-locked", asset.isVaultLocked)
            assertTrue("Asset must be in transferable state", asset.ownerDeclaredValuationUsd >= 0.0)
        }

        val kpi = engine.computeUniversalAssetKpis()
        assertTrue("Total asset count should match", kpi.totalAssetsCount >= 3)
        assertTrue("Valuation should be positive", kpi.totalDeclaredValuationUsd > 0.0)
    }

    @Test
    fun testRegisterNewAssetAutomatically() = runBlocking {
        val newAsset = engine.registerNewAsset(
            name = "Anika Autonomous Transfer Protocol v1.0",
            type = AssetClassificationType.SOFTWARE_CODE,
            originApp = "ANIKA_NEXUS",
            fileOrContractRef = "https://github.com/anika-inc/transfer-engine",
            declaredValuationUsd = 12500000.0,
            storageLocation = "Base Mainnet / IPFS",
            initialCustody = "ANIKA_NEXUS",
        )

        assertNotNull(newAsset)
        assertTrue(newAsset.universalAssetId.startsWith("UAM-SOFT"))
        assertEquals("Available", AssetAvailabilityStatus.valueOf(newAsset.currentTransferStatus).label)
        assertTrue(newAsset.isAutoRegistered)
        assertFalse(newAsset.isVaultLocked)

        val retrieved = db.universalAssetMobilityDao().getAssetById(newAsset.universalAssetId)
        assertNotNull(retrieved)
        assertEquals("Anika Autonomous Transfer Protocol v1.0", retrieved?.assetName)
    }

    @Test
    fun testInternalMovementCrossApplicationHandoff() = runBlocking {
        engine.discoverAndInventoryAllEcosystemAssets()
        val allAssets = db.universalAssetMobilityDao().getAllAssetsSnapshot()
        val testAsset = allAssets.first()

        val result = engine.executeInternalMovement(
            universalAssetId = testAsset.universalAssetId,
            targetAppOrCustody = "META_MUSE_WORKSPACE",
            initiatorActor = "leonardg.base.eth",
        )

        assertTrue("Movement should succeed", result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(AssetTransferStatus.COMPLETED.name, outcome.transfer.transferStatus)
        assertEquals(AssetTransferCategory.INTERNAL_MOVEMENT.name, outcome.transfer.movementCategory)
        assertEquals("META_MUSE_WORKSPACE Custody Vault", outcome.transfer.targetCustody)

        assertNotNull("Receipt should be generated", outcome.receipt)
        val receipt = outcome.receipt!!
        assertEquals("leonardg.base.eth", receipt.verifiedSigner)
        assertFalse("Digest should not be blank", receipt.transferDigestSha256.isBlank())

        // Check updated asset custody in DB
        val updatedAsset = db.universalAssetMobilityDao().getAssetById(testAsset.universalAssetId)
        assertEquals("META_MUSE_WORKSPACE Custody Vault", updatedAsset?.currentCustodyLocation)
    }

    @Test
    fun testBaseMainnetExternalDigitalTransfer() = runBlocking {
        engine.discoverAndInventoryAllEcosystemAssets()
        val allAssets = db.universalAssetMobilityDao().getAllAssetsSnapshot()
        val testAsset = allAssets.first()

        val targetAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
        val result = engine.executeBaseBlockchainTransfer(
            universalAssetId = testAsset.universalAssetId,
            destinationWalletAddress = targetAddress,
        )

        assertTrue("Base transfer should succeed", result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(8453, outcome.transfer.networkChainId)
        assertTrue(outcome.transfer.txHashOrReceiptRef.startsWith("0x"))
        assertNotNull(outcome.receipt)
        assertEquals(targetAddress, outcome.receipt?.destinationNode)
    }

    @Test
    fun testLegalRightsTransferAssignment() = runBlocking {
        engine.discoverAndInventoryAllEcosystemAssets()
        val allAssets = db.universalAssetMobilityDao().getAllAssetsSnapshot()
        val testAsset = allAssets.first()

        val result = engine.executeIpLegalRightsTransfer(
            universalAssetId = testAsset.universalAssetId,
            granteeOrAssignee = "Anika Music Group LLC",
            legalTransferType = IpLegalTransferType.ROYALTY_RIGHTS_ASSIGNMENT,
            considerationUsd = 500000.0,
            royaltyPercent = 25.0,
        )

        assertTrue("Legal transfer should succeed", result.isSuccess)
        val outcome = result.getOrThrow()
        assertEquals(AssetTransferCategory.LEGAL_RIGHTS_TRANSFER.name, outcome.transfer.movementCategory)
        assertFalse("Signed legal digest should be non-empty", outcome.transfer.signedLegalDigestSha256.isBlank())
        assertTrue(outcome.transfer.legalAgreementRef.contains("Royalty Interest Assignment"))
    }

    @Test
    fun testReconciliationAndRecoveryEngine() = runBlocking {
        engine.discoverAndInventoryAllEcosystemAssets()
        val allAssets = db.universalAssetMobilityDao().getAllAssetsSnapshot()
        val testAsset = allAssets.first()

        engine.executeInternalMovement(testAsset.universalAssetId, "IP-LIQUIDATOR")
        val reconciledCount = engine.reconcileAllTransfers()
        assertTrue("Reconciled count should be at least 1", reconciledCount >= 1)

        val transfers = db.universalAssetMobilityDao().getAllTransfersSnapshot()
        transfers.forEach { tr ->
            assertEquals("RECONCILED_CONFIRMED", tr.reconciliationStatus)
        }
    }

    @Test
    fun testUniversalAssetCenterScreenCompose() {
        val viewModel = AnikaViewModel(repository = repository)

        composeRule.setContent {
            AnikaTheme {
                UniversalAssetCenterScreen(
                    viewModel = viewModel,
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("universal_asset_center_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uam_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("uam_refresh_inventory_button").assertIsDisplayed()
        composeRule.onNodeWithTag("uam_reconcile_transfers_button").assertIsDisplayed()
        composeRule.onNodeWithTag("uam_register_asset_button").assertIsDisplayed()

        // Click register asset button to check modal
        composeRule.onNodeWithTag("uam_register_asset_button").performClick()
        composeRule.onNodeWithTag("uam_register_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("uam_register_cancel_button").performClick()

        // Switch to Transfer History Tab
        composeRule.onNodeWithTag("uam_tab_transfer_history").performClick()
    }
}
