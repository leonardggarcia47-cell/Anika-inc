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
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.finos.SoCadence
import com.example.finos.SoSecurityOfferingRegime
import com.example.finos.SoTargetRail
import com.example.finos.TokenizationSoAndFedReserveEngine
import com.example.tokenization.TokenStandardSpec
import com.example.ui.components.BaseStakingTokenizationFedSection
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.BaseIpStakingAndRewardsEngine
import com.example.wallet.BaseStakingPoolKind
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.StakingLockTier
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseStakingTokenizationFedRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_base_ip_staking_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_tok_so_fed_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_bank_skills_write_perms_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_automated_banking_rw_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_banking_connections_suite", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun baseIpStakingEngine_contractsCalldataRewardsAndChain_workCorrectly() {
        val owner = LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val bundle = BaseIpStakingAndRewardsEngine.buildStakingDeployBundle(
            poolKind = BaseStakingPoolKind.IP_TOKEN_STAKING_VAULT,
            ownerAddress = owner,
            creatorRoyaltyBps = 2000,
        )
        assertEquals(BASE_MAINNET_CHAIN_ID, bundle.chainId)
        assertTrue(bundle.soliditySource.contains("AnikaIpTokenStaking8453"))
        assertTrue(bundle.soliditySource.contains("claimCreatorReward"))
        assertTrue(BaseIpRoyaltyContractEngine.isValidAddress(bundle.predictedCreate2Address))

        val stakeCd = BaseIpStakingAndRewardsEngine.encodeStakeCalldata(BigInteger("2500000000000000000000"), StakingLockTier.DAYS_90)
        assertTrue(stakeCd.startsWith(BaseIpRoyaltyContractEngine.functionSelector("stake(uint256,uint8)")))
        assertEquals(
            BaseIpRoyaltyContractEngine.functionSelector("claimCreatorReward()"),
            BaseIpStakingAndRewardsEngine.encodeClaimCreatorRewardCalldata(),
        )
        assertTrue(
            BaseIpStakingAndRewardsEngine.encodeStakeDeedCalldata(BigInteger.valueOf(7L))
                .startsWith(BaseIpRoyaltyContractEngine.functionSelector("stakeDeed(uint256)")),
        )

        val proj = BaseIpStakingAndRewardsEngine.calculateCreatorRewardProjection(
            principalTokens = 10_000.0,
            lockTier = StakingLockTier.DAYS_365,
            baseApyPct = 10.0,
            creatorRoyaltyShareBps = 2000,
            stakingDays = 365,
            tokenPriceUsd = 0.25,
        )
        assertEquals(31.5, proj.effectiveApyPct, 0.01)
        assertTrue(proj.projectedCreatorShareTokens > 0.0)
        assertTrue(proj.projectedStakerNetTokens > proj.projectedCreatorShareTokens)

        val (pos1, all1) = BaseIpStakingAndRewardsEngine.createStakePosition(
            context = context,
            poolKind = BaseStakingPoolKind.CREATOR_ROYALTY_ESCROW_STAKER,
            stakerAddress = owner,
            lockTier = StakingLockTier.DAYS_90,
            stakedTokens = 5_000.0,
        )
        assertEquals(1, all1.size)
        assertTrue(pos1.pendingRewardsTokens > 0.0)

        val afterClaim = BaseIpStakingAndRewardsEngine.claimCreatorRewards(context, pos1.positionId)
        assertTrue(afterClaim.first().claimedRewardsTokens > 0.0)
        assertEquals(0.0, afterClaim.first().pendingRewardsTokens, 0.001)

        val summary = BaseIpStakingAndRewardsEngine.computeCreatorRewardsSummary(afterClaim)
        assertEquals(5_000.0, summary.totalActiveStakedTokens, 0.01)
        assertTrue(summary.totalClaimedRewardTokens > 0.0)

        val afterUnstake = BaseIpStakingAndRewardsEngine.unstakePosition(context, pos1.positionId)
        assertEquals("UNSTAKED", afterUnstake.first().status)

        val chain = BaseIpStakingAndRewardsEngine.verifyStakingAndRewardsChain(context)
        assertTrue(chain.isIntact)
        assertEquals(1, chain.totalRecords)
    }

    @Test
    fun tokenizationSoAndFedReserveEngine_capTableStandingOrdersDistrictsAndLiveProbes_work() {
        // 1. Tokenization Cap Table & ERC-3643 transfer gate
        val cap = TokenizationSoAndFedReserveEngine.buildIpTokenizationCapTable(
            context = context,
            assetTitle = "Garcia Sounds Master Vault",
            tokenSymbol = "GARCIAIP",
            standard = TokenStandardSpec.ERC_3643,
            totalSupply = 1_000_000L,
            valuationUsd = 2_500_000.0,
        )
        assertTrue(cap.isBalanced100Pct)
        assertEquals(2.50, cap.unitPriceUsd, 0.01)
        assertEquals(64, cap.cerControlHash.length)

        val gateDenied = TokenizationSoAndFedReserveEngine.evaluateTokenTransferGate(
            standard = TokenStandardSpec.ERC_3643,
            kycIdentityVerified = false,
            accreditedOrExempt = true,
            holdingPeriodDays = 400,
            jurisdictionCode = "US",
        )
        assertFalse(gateDenied.allowed)

        // 2. SO Standing Order + Security Offering check
        val grant = BankSkillsAndWritePermissionsEngine.createWritePermission(
            context = context,
            input = BankWritePermissionInput(
                grantorName = "Leonard Garcia",
                granteeOrAgentName = "ANIKA Standing Order Engine",
                allowedScopes = setOf(BankWriteScope.FEDNOW_ISO_WRITE, BankWriteScope.TREASURY_TRANSFER_WRITE),
                maxSingleTransferUsd = 10_000.0,
                dailyLimitUsd = 50_000.0,
                esignIntentConfirmed = true,
                dualControlRequired = false,
                memoNote = "SO Weekly Settlement",
            ),
        ).getOrThrow()

        val (order, _) = TokenizationSoAndFedReserveEngine.createStandingOrder(
            context = context,
            title = "Weekly FedNow Creator Payout",
            cadence = SoCadence.WEEKLY,
            targetRail = SoTargetRail.FEDNOW_PACS008,
            amountUsd = 1_500.0,
            counterpartyName = "Garcia Audio Studio",
            destinationRoutingOrWallet = "121000358",
            linkedGrantId = grant.grantId,
        )
        val soRun = TokenizationSoAndFedReserveEngine.executeStandingOrderRun(context, order.orderId)
        assertTrue(soRun.authorized)
        assertTrue(soRun.artifactBody.contains("pacs.008"))

        val offOk = TokenizationSoAndFedReserveEngine.evaluateSecurityOfferingCompliance(
            context = context,
            regime = SoSecurityOfferingRegime.REG_CF,
            targetRaiseUsd = 2_000_000.0,
            hasAuditedFinancials = true,
            usesKycAccreditationGate = true,
        )
        assertTrue(offOk.withinStatutoryCap)

        // 3. Federal Reserve 12 Districts, IORB & Fedwire ISO packet, plus mocked Fed REST API probe
        assertEquals(12, TokenizationSoAndFedReserveEngine.federalReserveDistricts.size)
        val nyLookup = TokenizationSoAndFedReserveEngine.lookupFederalReserveDistrict("021000021")
        assertTrue(nyLookup.validChecksum)
        assertEquals(2, nyLookup.district?.districtNumber)

        val sfLookup = TokenizationSoAndFedReserveEngine.lookupFederalReserveDistrict("121000358")
        assertTrue(sfLookup.validChecksum)
        assertEquals(12, sfLookup.district?.districtNumber)

        val iorb = TokenizationSoAndFedReserveEngine.calculateFedReserveIorbMetrics(
            context = context,
            fedReserveBalanceUsd = 1_000_000.0,
            iorbRatePct = 4.40,
            sofrRatePct = 4.33,
        )
        assertEquals(44_000.0, iorb.annualIorbInterestUsd, 0.01)
        assertEquals(-7, iorb.sofrMinusIorbBps)

        val fwPacket = TokenizationSoAndFedReserveEngine.buildFedwireIso20022TransferPacket(
            context = context,
            originatorName = "Anika Incorporated",
            originatingAba = "021000021",
            beneficiaryName = "Garcia Treasury Reserve",
            beneficiaryAba = "121000358",
            beneficiaryAccount = "000987654321",
            amountUsd = 50_000.0,
            imadMemo = "Fedwire Reserve Sweep",
        )
        assertTrue(fwPacket.validationPassed)
        assertEquals("FEDWIRE_BANK_SPONSOR_READY", fwPacket.gateStatus)

        val mockTransport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
                val body = when {
                    url.contains("markets.newyorkfed.org") -> """{"refRates":[{"type":"SOFR","percentRate":4.33},{"type":"EFFR","percentRate":4.33}]}"""
                    url.contains("fiscaldata.treasury.gov") -> """{"data":[{"record_date":"2026-12-30","open_today_bal":"785120"}]}"""
                    else -> "<html>ok</html>"
                }
                return RawHttpResponse(200, body, 18L)
            }

            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(200, "{}", 10L)
        }
        val probe = runBlocking {
            TokenizationSoAndFedReserveEngine.probeFedEndpoint(
                TokenizationSoAndFedReserveEngine.officialFedEndpoints.first(),
                transport = mockTransport,
            )
        }
        assertTrue(probe.reachable)
        assertTrue(probe.liveMetricSummary.contains("SOFR=4.33%"))

        // 4. Verify 19-ledger audit suite intact
        val tokFedChain = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
        assertTrue(tokFedChain.isIntact)
        assertEquals(6, tokFedChain.totalRecords)

        val suite = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, suite.ledgers.size)
        assertTrue(suite.allChainsIntact)
        assertTrue(suite.ledgers.any { it.ledgerId == "base_ip_staking_rewards" })
        assertTrue(suite.ledgers.any { it.ledgerId == "tokenization_so_fed_ops" })
    }

    @Test
    fun baseStakingTokenizationFedSection_allFourTabsInteractiveEndToEnd() {
        composeRule.setContent {
            AnikaTheme {
                BaseStakingTokenizationFedSection(
                    finOsState = AnikaFinOsUiState(),
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                )
            }
        }

        // Tab 1: Stake IP Tokens
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_stake_create_btn"))
        composeRule.onNodeWithTag("bstf_stake_create_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tab 2: Creator Rewards Dashboard & Claim
        composeRule.onNodeWithTag("bstf_tab_rewards").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_rewards_kpi_card"))
        composeRule.onNodeWithTag("bstf_rewards_kpi_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_claim_first_btn"))
        composeRule.onNodeWithTag("bstf_claim_first_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tab 3: Tokenization & SO
        composeRule.onNodeWithTag("bstf_tab_tok_so").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_captable_btn"))
        composeRule.onNodeWithTag("bstf_captable_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_captable_result"))
        composeRule.onNodeWithTag("bstf_captable_result").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_so_create_btn"))
        composeRule.onNodeWithTag("bstf_so_create_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tab 4: Federal Reserve Bank Tools
        composeRule.onNodeWithTag("bstf_tab_fed").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_fed_lookup_btn"))
        composeRule.onNodeWithTag("bstf_fed_lookup_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_fed_lookup_result"))
        composeRule.onNodeWithTag("bstf_fed_lookup_result").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_fed_iorb_btn"))
        composeRule.onNodeWithTag("bstf_fed_iorb_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bstf_lazy_list").performScrollToNode(hasTestTag("bstf_fed_iorb_result"))
        composeRule.onNodeWithTag("bstf_fed_iorb_result").performScrollTo().assertIsDisplayed()
    }
}
