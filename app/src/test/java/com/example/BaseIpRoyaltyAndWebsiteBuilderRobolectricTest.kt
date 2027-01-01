package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.PermissionGrantType
import com.example.permissionsbridge.WritingPermissionInput
import com.example.ui.components.AnikaPermissionsOccPlayContractsSection
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BASE_MAINNET_CHAIN_HEX
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpContractKind
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.RoyaltyRecipient
import com.example.webtools.WebsiteBuilderEngine
import com.example.webtools.WebsiteCustomSection
import com.example.webtools.WebsiteProjectInput
import com.example.webtools.WebsiteTemplateKind
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseIpRoyaltyAndWebsiteBuilderRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "anika_base_ip_royalty_v1",
            "anika_website_builder_v1",
            "anika_permissions_occ_play_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun baseIpRoyaltyEngine_encodesValidSelectorsCalldataAndRoyaltyMath() {
        // Known standard EVM 4-byte selectors via keccak256
        assertEquals("0xa9059cbb", BaseIpRoyaltyContractEngine.functionSelector("transfer(address,uint256)"))
        assertEquals("0x2a55205a", BaseIpRoyaltyContractEngine.functionSelector("royaltyInfo(uint256,uint256)"))

        val royaltyCall = BaseIpRoyaltyContractEngine.encodeRoyaltyInfoCalldata(
            tokenId = BigInteger.ONE,
            salePriceWei = BigInteger("1000000000000000000"),
        )
        assertTrue(royaltyCall.startsWith("0x2a55205a"))
        assertEquals(10 + 64 + 64, royaltyCall.length)

        val setDefault = BaseIpRoyaltyContractEngine.encodeSetDefaultRoyaltyCalldata(
            receiver = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            feeNumeratorBps = 1000,
        )
        assertEquals(10 + 64 + 64, setDefault.length)

        val mintCall = BaseIpRoyaltyContractEngine.encodeMintIpAssetCalldata(
            recipient = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            metadataUri = "ipfs://bafytest/meta.json",
            royaltyBps = 750,
        )
        assertTrue(mintCall.startsWith(BaseIpRoyaltyContractEngine.functionSelector("mintIpAsset(address,string,uint96)")))

        val transferCall = BaseIpRoyaltyContractEngine.encodeErc20TransferCalldata(
            to = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            amountUnits = BigInteger("1000000000000000000"),
        )
        assertTrue(transferCall.startsWith("0xa9059cbb"))

        val recipients = BaseIpRoyaltyContractEngine.defaultRoyaltyRecipients()
        assertEquals(10_000, recipients.sumOf { it.shareBps })
        val splitsCall = BaseIpRoyaltyContractEngine.encodeConfigureSplitsCalldata(recipients)
        assertTrue(splitsCall.startsWith(BaseIpRoyaltyContractEngine.functionSelector("configureSplits(address[],uint256[])")))

        // Royalty split calculation
        val preview = BaseIpRoyaltyContractEngine.calculateRoyaltyDistribution(
            salePriceEth = BigDecimal("2.0"),
            royaltyBps = 1000,
            ethUsdPrice = 2500.0,
            recipients = recipients,
        )
        assertTrue(preview.isBalanced)
        assertEquals(0, preview.royaltyPoolEth.compareTo(BigDecimal("0.2")))
        assertEquals(500.0, preview.royaltyPoolUsd, 0.01)
        assertEquals(250.0, preview.lines.first().payoutUsd, 0.01)

        val unbalanced = BaseIpRoyaltyContractEngine.calculateRoyaltyDistribution(
            salePriceEth = BigDecimal.ONE,
            royaltyBps = 500,
            ethUsdPrice = 2000.0,
            recipients = listOf(RoyaltyRecipient("Single", LeonardGarciaRegistry.VALIDATOR_ADDRESS, 4000)),
        )
        assertFalse(unbalanced.isBalanced)
        assertEquals(4000, unbalanced.totalSplitBps)

        // Wallet payload locked to Base Mainnet (8453 / 0x2105)
        val payload = JSONObject(
            BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
                fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                toAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                dataHex = royaltyCall,
            ),
        )
        assertEquals("eth_sendTransaction", payload.getString("method"))
        val tx = payload.getJSONArray("params").getJSONObject(0)
        assertEquals(BASE_MAINNET_CHAIN_HEX, tx.getString("chainId"))
        assertEquals(BASE_MAINNET_CHAIN_ID, tx.getLong("chainIdDecimal"))
    }

    @Test
    fun baseIpRoyaltyEngine_generatesSolidityAbiAndPersistsChainedLedger() {
        val recipients = BaseIpRoyaltyContractEngine.defaultRoyaltyRecipients()
        BaseIpContractKind.entries.forEach { kind ->
            val sol = BaseIpRoyaltyContractEngine.buildSoliditySource(
                kind = kind,
                contractName = "Test${kind.shortCode}",
                symbol = kind.defaultSymbol,
                ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                royaltyBps = 1000,
                recipients = recipients,
            )
            assertTrue(sol.contains("pragma solidity ^0.8.24;"))
            val abi = JSONObject(BaseIpRoyaltyContractEngine.buildAbiJson(kind, "Test${kind.shortCode}", kind.defaultSymbol))
            assertEquals(BASE_MAINNET_CHAIN_ID, abi.getLong("chainId"))
            assertTrue(abi.getJSONArray("abi").length() >= 3)
        }

        val (rec1, _) = BaseIpRoyaltyContractEngine.saveDeploymentRecord(
            context = context,
            kind = BaseIpContractKind.ERC721_IP_ROYALTY,
            contractName = "AnikaIp721",
            symbol = "ANIKAIP",
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            nonce = 0L,
            royaltyBps = 1000,
            recipients = recipients,
            linkedPermissionId = "PRM-1234",
        )
        val (rec2, all) = BaseIpRoyaltyContractEngine.saveDeploymentRecord(
            context = context,
            kind = BaseIpContractKind.ROYALTY_SPLITTER,
            contractName = "AnikaSplitter",
            symbol = "SPLIT",
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            nonce = 1L,
            royaltyBps = 1000,
            recipients = recipients,
            linkedPermissionId = "PRM-1234",
        )
        assertEquals(2, all.size)
        assertEquals(rec1.recordSha256, rec2.prevHash)
        val chain = BaseIpRoyaltyContractEngine.verifyDeployChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)

        val audit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, audit.ledgers.size)
        assertEquals(2, audit.ledgers.first { it.ledgerId == "base_ip_contracts" }.totalRecords)
        assertTrue(audit.allChainsIntact)
    }

    @Test
    fun websiteBuilder_escapesXssGeneratesManifestPrivacyAndSitemap() {
        val artifact = WebsiteBuilderEngine.buildWebsite(
            context = context,
            input = WebsiteProjectInput(
                template = WebsiteTemplateKind.BASE_IP_SHOWCASE,
                siteTitle = "Anika <script>alert(1)</script> Portal",
                tagline = "Base 8453 showcase & royalties",
                accentHex = "#10B981",
                darkTheme = true,
                ctaLabel = "Open BaseScan",
                ctaUrl = "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
                contactEmail = "rights@anikainc.example",
                linkedBaseContract = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                linkedPermissionId = "PRM-WEB0001",
                royaltySummary = "10.00% ERC-2981",
                sections = listOf(
                    WebsiteCustomSection("Terms & <b>Proof</b>", "Verified record"),
                ),
            ),
        )
        assertFalse(artifact.htmlContent.contains("<script>"))
        assertTrue(artifact.htmlContent.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertTrue(artifact.htmlContent.contains("PRM-WEB0001"))
        assertTrue(artifact.htmlContent.contains("Base Mainnet (8453)"))
        assertEquals(100, artifact.qualityScore)
        assertEquals(64, artifact.contentSha256.length)
        assertTrue(artifact.privacyHtmlContent.contains("Privacy Policy"))
        assertTrue(artifact.sitemapXml.contains("<urlset"))
        val manifest = JSONObject(artifact.manifestJson)
        assertEquals("standalone", manifest.getString("display"))
        assertEquals(1, WebsiteBuilderEngine.loadSavedWebsites(context).size)
    }

    @Test
    fun writingPermissions_supportsNewWeb3AndWebsiteTypesAndMarkdownExport() {
        val newTypes = listOf(
            PermissionGrantType.WEB_PUBLISHING_DOMAIN_AUTH,
            PermissionGrantType.SMART_CONTRACT_IP_MINT_AUTH,
            PermissionGrantType.ONCHAIN_ROYALTY_SPLIT_AUTH,
            PermissionGrantType.OPEN_LICENSE_CREATIVE_COMMONS,
        )
        assertTrue(newTypes.all { !it.isLegalCapability })
        assertEquals(6, PermissionGrantType.entries.count { it.isLegalCapability })

        val (rec, _) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "Anika Base IP Collection",
                grantorName = "Creator",
                granteeName = "Anika Inc.",
                grantType = PermissionGrantType.SMART_CONTRACT_IP_MINT_AUTH,
                territory = "Worldwide",
                termYears = 10,
                feeOrRoyaltySummary = "10% ERC-2981 on Base 8453",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
                linkedBaseContract = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                linkedWebsiteDomain = "https://anika-ip.example",
            ),
        )
        assertTrue(rec.statutoryCompliant)
        assertTrue(rec.documentText.contains("Linked Base Mainnet (8453) Contract: ${LeonardGarciaRegistry.VALIDATOR_ADDRESS}"))
        assertTrue(rec.documentText.contains("Linked Authorized Website / Domain: https://anika-ip.example"))

        val reloaded = AnikaPermissionsOccPlayContractsEngine.loadWritingPermissions(context).single()
        assertEquals(LeonardGarciaRegistry.VALIDATOR_ADDRESS, reloaded.linkedBaseContract)
        assertEquals("https://anika-ip.example", reloaded.linkedWebsiteDomain)

        val md = AnikaPermissionsOccPlayContractsEngine.formatPermissionMarkdown(reloaded)
        assertTrue(md.startsWith("---"))
        assertTrue(md.contains("chain_id: 8453"))
        assertTrue(md.contains("base_mainnet_contract: \"${LeonardGarciaRegistry.VALIDATOR_ADDRESS}\""))
        assertTrue(md.contains("authorized_website_domain: \"https://anika-ip.example\""))
    }

    @Test
    fun composeTabs_baseIpAndWebsiteBuilderPersistAndRenderArtifacts() {
        composeRule.setContent {
            AnikaTheme {
                AnikaPermissionsOccPlayContractsSection(onCopyText = { _, _ -> })
            }
        }

        // Base IP & Royalties tab -> save deployment record
        composeRule.onNodeWithTag("tab_pop_base_ip").performScrollTo().performClick()
        composeRule.onNodeWithTag("pop_bridge_section")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("btn_bip_save_deploy"))
        composeRule.onNodeWithTag("btn_bip_save_deploy").performClick()
        composeRule.waitForIdle()
        assertEquals(1, BaseIpRoyaltyContractEngine.loadDeploymentRecords(context).size)
        assertTrue(BaseIpRoyaltyContractEngine.verifyDeployChain(context).isIntact)

        // Website Builder tab -> scroll back to tabs, switch tab, build website bundle
        composeRule.onNodeWithTag("pop_bridge_section")
            .performScrollToNode(hasTestTag("tab_pop_web_builder"))
        composeRule.onNodeWithTag("tab_pop_web_builder").performScrollTo().performClick()
        composeRule.onNodeWithTag("pop_bridge_section")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("btn_wb_build"))
        composeRule.onNodeWithTag("btn_wb_build").performClick()
        composeRule.onNodeWithTag("pop_bridge_section")
            .performScrollToNode(hasTestTag("card_wb_artifact"))
        composeRule.onNodeWithTag("card_wb_artifact").assertIsDisplayed()
        assertEquals(1, WebsiteBuilderEngine.loadSavedWebsites(context).size)
    }
}
