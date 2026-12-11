package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.nexus.BaseTokenizationTab
import com.example.nexus.BaseTokenizationUiState
import com.example.nexus.ContractFactoryCategory
import com.example.ui.screens.BaseTokenizationAndContractManagementScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseTokenizationAndContractManagementRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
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
            blockchainDao = database.blockchainDao(),
            aiDevPlatformDao = database.aiDevPlatformDao(),
            universalAssetMobilityDao = database.universalAssetMobilityDao(),
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun tokenizeBaseAsset_erc721_persistsInBlockchainDaoAndLedger(): Unit = runBlocking {
        val asset = repository.tokenizeBaseAsset(
            category = "MUSIC",
            name = "Garcia Master Sound Stem #01",
            valuation = 250000.0,
            standard = "ERC-721",
            contractAddr = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            chainId = 8453L,
            metadataUri = "ipfs://bafybeianikagarciamaster01/metadata.json",
            royaltyBps = 500,
            digitalProvenanceSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            isCollateralEligible = true,
        )

        assertNotNull(asset)
        assertEquals("Garcia Master Sound Stem #01", asset.assetName)
        assertEquals("ERC-721", asset.tokenStandard)
        assertEquals(8453L, asset.chainId)
        assertEquals(250000.0, asset.valuationUsd, 0.01)

        val allAssets = repository.tokenizedAssetsFlow.first()
        assertTrue(allAssets.any { it.assetName == "Garcia Master Sound Stem #01" })

        val uamAssets = database.universalAssetMobilityDao().observeAllAssets().first()
        assertTrue(uamAssets.any { it.universalAssetId == "UA-${asset.id}" })
    }

    @Test
    fun tokenizeBaseAsset_erc1155_persistsInBlockchainDao(): Unit = runBlocking {
        val asset = repository.tokenizeBaseAsset(
            category = "CATALOG",
            name = "Anika Sound Catalog Series A",
            valuation = 1200000.0,
            standard = "ERC-1155",
            contractAddr = "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33",
            chainId = 8453L,
            metadataUri = "ipfs://bafybeianikacatalog1155/metadata.json",
            royaltyBps = 750,
            digitalProvenanceSha256 = "ca978112ca1bbdcafac231b39a23dc4da786eff8147c4e72b9807785afee48bb",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            isCollateralEligible = true,
        )

        assertNotNull(asset)
        assertEquals("Anika Sound Catalog Series A", asset.assetName)
        assertEquals("ERC-1155", asset.tokenStandard)
        assertEquals(1200000.0, asset.valuationUsd, 0.01)

        val assets = repository.tokenizedAssetsFlow.first()
        val found = assets.find { it.assetName == "Anika Sound Catalog Series A" }
        assertNotNull(found)
        assertEquals("VAULTED", found?.status)
    }

    @Test
    fun generateSmartContractBundle_erc721_generatesValidArtifactAndBytecode(): Unit = runBlocking {
        val res = repository.generateSmartContractBundle(
            category = ContractFactoryCategory.ERC721,
            contractNameInput = "AnikaMasterIpNft",
            symbolInput = "AMIP",
            objective = "Mint and tokenize Garcia Master catalog on Base 8453",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            useAiEnhancement = false,
            agentName = "ANIKA ARCHITECT",
        )

        assertTrue(res.isSuccess)
        val artifact = res.getOrThrow()
        assertEquals("AnikaMasterIpNft", artifact.contractName)
        assertEquals("ERC-721", artifact.contractType)
        assertTrue(artifact.soliditySource.contains("contract AnikaMasterIpNft"))
        assertTrue(artifact.soliditySource.contains("tokenURI"))
        assertTrue(artifact.predictedAddress.startsWith("0x"))
        assertTrue(artifact.abiJson.contains("mintAsset"))
    }

    @Test
    fun generateSmartContractBundle_andRunElevenGateLab(): Unit = runBlocking {
        val genRes = repository.generateSmartContractBundle(
            category = ContractFactoryCategory.ERC1155,
            contractNameInput = "AnikaMultiEdition1155",
            symbolInput = "AME1155",
            objective = "Multi-edition catalog licensing with royalty split",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            useAiEnhancement = false,
            agentName = "ANIKA ARCHITECT",
        )

        assertTrue(genRes.isSuccess)
        val artifact = genRes.getOrThrow()

        val labRes = repository.runSmartContractElevenGateLab(artifact.id, null)
        assertTrue(labRes.isSuccess)
        val (testedArtifact, gates) = labRes.getOrThrow()

        assertEquals(11, gates.size)
        assertEquals(11, testedArtifact.testingLabScore)
        assertTrue(testedArtifact.testingLabStatus.contains("PASSED"))
        assertTrue(gates.all { it.status == "PASS" || it.status.contains("PASS") })
    }

    @Test
    fun updateSmartContractStatus_updatesVerificationState(): Unit = runBlocking {
        val testAddr = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA"
        repository.deploySmartContract(
            name = "AnikaNFT",
            type = "ERC721",
            address = testAddr,
            chainId = 8453L,
            abi = "ERC-721 IP NFT for Garcia Sound Deeds",
        )

        val contractsBefore = repository.smartContractsFlow.first()
        val beforeContract = contractsBefore.find { it.address == testAddr }
        assertNotNull(beforeContract)
        assertEquals(true, beforeContract?.isVerified)

        repository.updateSmartContractStatus(
            address = testAddr,
            isVerified = false,
            abiSummary = "Pending re-audit",
        )

        val contractsAfter = repository.smartContractsFlow.first()
        val afterContract = contractsAfter.find { it.address == testAddr }
        assertNotNull(afterContract)
        assertEquals(false, afterContract?.isVerified)
        assertEquals("Pending re-audit", afterContract?.abiSummary)
    }

    @Test
    fun composeScreen_rendersAndSwitchesTabs() {
        var selectedTab = BaseTokenizationTab.ASSET_TOKENIZATION
        val state = BaseTokenizationUiState(
            activeTab = selectedTab,
            tokenizedAssets = emptyList(),
            verifiedBaseContracts = LeonardGarciaRegistry.allContracts,
        )

        composeRule.setContent {
            AnikaTheme {
                BaseTokenizationAndContractManagementScreen(
                    state = state,
                    onSelectTab = { selectedTab = it },
                    onDismissBanner = {},
                    onNavigateBack = {},
                    onTokenizeAsset = { _, _, _, _, _, _, _, _, _, _ -> },
                    onGenerateContract = { _, _, _, _, _, _ -> },
                    onRunElevenGateLab = {},
                    onDeployContract = { _, _, _, _, _ -> },
                    onUpdateContractOperation = { _, _, _ -> },
                )
            }
        }

        Shadows.shadowOf(Looper.getMainLooper()).idle()

        composeRule.onNodeWithTag("base_tokenization_contracts_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("base_network_telemetry_header").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_asset_tokenization").assertIsDisplayed()
        composeRule.onNodeWithTag("asset_tokenization_section").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_contract_studio").performScrollTo().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(BaseTokenizationTab.CONTRACT_STUDIO, selectedTab)
    }
}
