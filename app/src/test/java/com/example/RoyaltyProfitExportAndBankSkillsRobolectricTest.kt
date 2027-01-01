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
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.data.model.FinOsInvoiceEntity
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.data.model.UniversalTransactionEntity
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankMoneySkill
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.finos.FinOsFinancialStatements
import com.example.finos.MoneyMoveOutcome
import com.example.finos.RoyaltyAndProfitExportEngine
import com.example.finos.RoyaltyProfitFilter
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.PermissionGrantType
import com.example.ui.components.BankingConnectionsToolsSection
import com.example.ui.components.RoyaltyProfitExportSection
import com.example.ui.theme.AnikaTheme
import org.json.JSONObject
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
class RoyaltyProfitExportAndBankSkillsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun clearPrefs() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "anika_bank_skills_write_perms_v1",
            "anika_royalty_profit_exports_v1",
            "anika_bank_connections_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private fun sampleFinOsState(): AnikaFinOsUiState = AnikaFinOsUiState(
        treasuryAccounts = listOf(
            FinOsTreasuryAccountEntity(
                accountId = "ACCT-ANIKA-OP-INT",
                entityId = "ENT-ANIKA-INC",
                accountName = "ANIKA Operating Ledger (Internal)",
                accountClass = "OPERATING_CASH",
                railKind = "INTERNAL_LEDGER",
                externalProviderName = "ANIKA Core Treasury",
                maskedAccountRef = "INT-ANK-0001",
                balanceCents = 250_000_00L,
                connectionStatus = "INTERNAL_OPERATIONAL",
                lastSyncedUtc = "2026-12-31T12:00:00Z",
                updatedAtEpochMs = 1L,
            ),
            FinOsTreasuryAccountEntity(
                accountId = "ACCT-GARCIA-ROY-INT",
                entityId = "ENT-GARCIA-SOUNDS",
                accountName = "Garcia Sounds Royalty Ledger (Internal)",
                accountClass = "OPERATING_CASH",
                railKind = "INTERNAL_LEDGER",
                externalProviderName = "ANIKA Core Treasury",
                maskedAccountRef = "INT-GS-0002",
                balanceCents = 85_000_00L,
                connectionStatus = "INTERNAL_OPERATIONAL",
                lastSyncedUtc = "2026-12-31T12:00:00Z",
                updatedAtEpochMs = 1L,
            ),
        ),
        invoices = listOf(
            FinOsInvoiceEntity(
                invoiceId = "INV-TEST-01",
                entityId = "ENT-ANIKA-INC",
                customerId = "CUST-ENTERPRISE-01",
                subscriptionId = "SUB-01",
                invoiceNumber = "INV-2026-0091",
                description = "Enterprise IP & Commerce License",
                subtotalCents = 100_000_00L,
                taxCents = 0L,
                totalCents = 100_000_00L,
                refundedCents = 5_000_00L,
                revenueRecognizedCents = 100_000_00L,
                status = "PARTIAL_REFUND",
                issuedAtUtc = "2026-12-30T10:00:00Z",
                dueAtUtc = "2027-01-15T00:00:00Z",
                updatedAtEpochMs = 2L,
            ),
        ),
        royaltyStatements = listOf(
            FinOsRoyaltyStatementEntity(
                statementId = "ROY-TEST-01",
                entityId = "ENT-GARCIA-SOUNDS",
                musicOrIpAssetId = "MUS-01",
                assetTitle = "Garcia Sounds Anthology Vol. 1",
                licenseeName = "Global Stream Network",
                agreementRef = "AGR-GS-2026",
                meteredUsageCount = 500_000L,
                grossRevenueCents = 40_000_00L,
                royaltyRateBps = 2500,
                payableRoyaltyCents = 10_000_00L,
                payoutStatus = "AUTHORIZED",
                periodLabel = "2026-Q4",
                updatedAtUtc = "2026-12-31T08:00:00Z",
                updatedAtEpochMs = 3L,
            ),
        ),
        universalTransactions = listOf(
            UniversalTransactionEntity(
                txId = "UTX-TEST-01",
                idempotencyKey = "KEY-01",
                originatingEntityId = "ENT-ANIKA-INC",
                counterparty = "ANIKA CAPITAL",
                txCategory = "INTERCOMPANY_TRANSFER",
                amountCents = 25_000_00L,
                executionProvider = "ANIKA_INTERNAL_TREASURY",
                settlementStatus = "SETTLED",
                createdAtUtc = "2026-12-31T09:00:00Z",
                updatedAtUtc = "2026-12-31T09:00:00Z",
                updatedAtEpochMs = 4L,
            ),
        ),
        statements = FinOsFinancialStatements(
            internalCashCents = 335_000_00L,
            recognizedRevenueCents = 100_000_00L,
            royaltyRevenueCollectedCents = 40_000_00L,
            royaltyExpenseCents = 10_000_00L,
            refundExpenseCents = 5_000_00L,
            isTrialBalanceBalanced = true,
        ),
    )

    @Test
    fun bankWritePermissions_enforceAuthorizationCapsScopeAndRevocation() {
        // 1. Block when no grant selected
        val blockedNoGrant = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = null,
            skill = BankMoneySkill.INTERNAL_TREASURY_SWEEP,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "ACCT-GARCIA-ROY-INT",
            counterpartyName = "Garcia Sounds",
            amountUsd = 2000.0,
            memo = "Unpermitted attempt",
        )
        assertFalse(blockedNoGrant.authorized)
        assertEquals(MoneyMoveOutcome.BLOCKED_NO_PERMISSION, blockedNoGrant.record.outcome)

        // 2. Grant limited scope permission
        val grant = BankSkillsAndWritePermissionsEngine.createWritePermission(
            context = context,
            input = BankWritePermissionInput(
                grantorName = "Leonard Garcia",
                granteeOrAgentName = "Treasury Agent",
                allowedScopes = setOf(BankWriteScope.FEDNOW_ISO_WRITE, BankWriteScope.TREASURY_TRANSFER_WRITE),
                maxSingleTransferUsd = 10_000.0,
                dailyLimitUsd = 15_000.0,
                esignIntentConfirmed = true,
                dualControlRequired = true,
                memoNote = "Q4 Settlement Mandate",
            ),
        ).getOrThrow()

        // 3. Block scope mismatch (BASE_USDC_WRITE not granted)
        val blockedScope = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.BASE_8453_USDC_SETTLE,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "0x1111111111111111111111111111111111111111",
            counterpartyName = "Base Payee",
            amountUsd = 500.0,
            memo = "USDC attempt",
        )
        assertFalse(blockedScope.authorized)
        assertEquals(MoneyMoveOutcome.BLOCKED_SCOPE_MISMATCH, blockedScope.record.outcome)

        // 4. Block over single tx cap
        val blockedSingle = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.FEDNOW_INSTANT_PACS008,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "987654321",
            destinationRoutingOrBic = "021000021",
            counterpartyName = "Vendor LLC",
            amountUsd = 12_000.0,
            memo = "Too large",
        )
        assertFalse(blockedSingle.authorized)
        assertEquals(MoneyMoveOutcome.BLOCKED_OVER_SINGLE_CAP, blockedSingle.record.outcome)

        // 5. Authorized FedNow ISO 20022 pacs.008 execution within single & daily cap
        val allowed = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.FEDNOW_INSTANT_PACS008,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "987654321",
            destinationRoutingOrBic = "021000021",
            counterpartyName = "Garcia Sounds",
            amountUsd = 9_000.0,
            memo = "Approved instant royalty",
        )
        assertTrue(allowed.authorized)
        assertEquals(MoneyMoveOutcome.AUTHORIZED_EXECUTED, allowed.record.outcome)
        assertNotNull(allowed.stagedPacket)
        assertTrue(allowed.stagedPacket!!.body.contains("<FIToFICstmrCdtTrf>"))
        assertEquals(6_000.0, allowed.updatedGrants.first { it.grantId == grant.grantId }.remainingDailyUsd, 0.01)

        // 6. Second move of $8,000 exceeds remaining daily limit ($6,000)
        val blockedDaily = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.INTERNAL_TREASURY_SWEEP,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "ACCT-GARCIA-ROY-INT",
            counterpartyName = "Garcia Sounds",
            amountUsd = 8_000.0,
            memo = "Daily limit exceed",
        )
        assertFalse(blockedDaily.authorized)
        assertEquals(MoneyMoveOutcome.BLOCKED_OVER_DAILY_CAP, blockedDaily.record.outcome)

        // 7. Revoke grant and verify block
        BankSkillsAndWritePermissionsEngine.revokeWritePermission(context, grant.grantId)
        val blockedRevoked = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.INTERNAL_TREASURY_SWEEP,
            sourceLabel = "ACCT-ANIKA-OP-INT",
            destinationLabel = "ACCT-GARCIA-ROY-INT",
            counterpartyName = "Garcia Sounds",
            amountUsd = 100.0,
            memo = "Post-revoke",
        )
        assertFalse(blockedRevoked.authorized)
        assertEquals(MoneyMoveOutcome.BLOCKED_REVOKED, blockedRevoked.record.outcome)

        // Both cryptographic chains stay strictly intact across all operations
        assertTrue(BankSkillsAndWritePermissionsEngine.verifyWritePermissionChain(context).isIntact)
        val moveChain = BankSkillsAndWritePermissionsEngine.verifyMoneyMoveChain(context)
        assertTrue(moveChain.isIntact)
        assertEquals(6, moveChain.totalRecords)
    }

    @Test
    fun royaltyProfitExportEngine_consolidatesReportsAndExportsAllFormats() {
        val state = sampleFinOsState()
        val report = RoyaltyAndProfitExportEngine.buildConsolidatedReport(
            context = context,
            finOsState = state,
            filter = RoyaltyProfitFilter.ALL,
        )

        // Gross = 100,000 commerce + 40,000 royalty = 140,000; Net Profit = 140,000 - 10,000 roy - 5,000 refund = 125,000
        assertEquals(140_000.0, report.totalGrossRevenueUsd, 0.01)
        assertEquals(40_000.0, report.totalRoyaltyRevenueUsd, 0.01)
        assertEquals(10_000.0, report.totalRoyaltyPayableUsd, 0.01)
        assertEquals(125_000.0, report.netProfitUsd, 0.01)
        assertTrue(report.rows.size >= 3)

        val csv = RoyaltyAndProfitExportEngine.toCsvReport(report)
        assertTrue(csv.contains("ANIKA_INC_ROYALTY_AND_PROFIT_EXPORT_V1"))
        assertTrue(csv.contains("Garcia Sounds Anthology Vol. 1"))

        val json = JSONObject(RoyaltyAndProfitExportEngine.toJsonReport(report))
        assertEquals(125_000.0, json.getJSONObject("summary").getDouble("netProfitUsd"), 0.01)
        assertEquals(report.reportSha256, json.getString("reportSha256"))

        val md = RoyaltyAndProfitExportEngine.toMarkdownReport(report)
        assertTrue(md.contains("# ANIKA INC — Royalty & Profit Export Report"))

        val pdfBytes = AndroidDocumentExportHelper.renderTextToPdfBytes(
            title = "ANIKA Royalty & Profit Report",
            bodyText = RoyaltyAndProfitExportEngine.toPdfBodyText(report),
            footerHash = report.reportSha256,
        )
        assertEquals("%PDF-", String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII))

        RoyaltyAndProfitExportEngine.recordExportAudit(context, "CSV", report)
        assertTrue(RoyaltyAndProfitExportEngine.verifyExportAuditChain(context).isIntact)

        // Filter check: ROYALTIES only
        val royOnly = RoyaltyAndProfitExportEngine.buildConsolidatedReport(
            context = context,
            finOsState = state,
            filter = RoyaltyProfitFilter.ROYALTIES,
        )
        assertTrue(royOnly.rows.all { it.filterBucket == RoyaltyProfitFilter.ROYALTIES })

        // Calculators check
        val wf = BankSkillsAndWritePermissionsEngine.computeNetProfitAndWithholding(
            grossRevenueUsd = 100_000.0,
            operatingExpenseUsd = 20_000.0,
            royaltyRateBps = 1500,
            platformFeeBps = 250,
            taxReserveBps = 2000,
        )
        assertEquals(15_000.0, wf.royaltyPoolUsd, 0.01)
        assertEquals(50_000.0, wf.netDistributableProfitUsd, 0.01)

        val audit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, audit.ledgers.size)
        assertTrue(audit.allChainsIntact)
        assertTrue(PermissionGrantType.entries.any { it == PermissionGrantType.BANK_TREASURY_WRITE_MANDATE })
    }

    @Test
    fun royaltyProfitExportDashboard_andBankSkillsUi_interactEndToEnd() {
        val state = sampleFinOsState()
        val copied = mutableListOf<Pair<String, String>>()

        composeRule.setContent {
            AnikaTheme {
                RoyaltyProfitExportSection(
                    finOsState = state,
                    onCopyText = { l, t -> copied += (l to t) },
                    onExecuteTreasuryTransfer = { _, _, _, _ -> },
                    onExecutePayment = { _, _, _, _, _, _, _ -> },
                    onPayGarciaRoyalty = { _ -> },
                )
            }
        }

        // Export Center CSV export
        composeRule.onNodeWithTag("royalty_profit_export_section")
            .performScrollToNode(hasTestTag("btn_rpe_export_csv"))
        composeRule.onNodeWithTag("btn_rpe_export_csv").performClick()
        assertTrue(copied.any { it.first.contains("CSV") })
        composeRule.onNodeWithTag("royalty_profit_export_section")
            .performScrollToNode(hasTestTag("rpe_export_preview_card"))
        composeRule.onNodeWithTag("rpe_export_preview_card").assertIsDisplayed()

        // Switch to Financial Calculators sub-tab
        composeRule.onNodeWithTag("rpe_sub_tools").performScrollTo().performClick()
        composeRule.onNodeWithTag("calc_net_profit_output").performScrollTo().assertIsDisplayed()

        // Switch to Write Permissions sub-tab and grant permission
        composeRule.onNodeWithTag("rpe_sub_write_perms").performScrollTo().performClick()
        composeRule.onNodeWithTag("royalty_profit_export_section")
            .performScrollToNode(hasTestTag("btn_bwp_grant_permission"))
        composeRule.onNodeWithTag("btn_bwp_grant_permission").performClick()
        val grants = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)
        assertEquals(1, grants.size)

        // Switch to Bank Skills & Move sub-tab and execute permission-gated transfer
        composeRule.onNodeWithTag("rpe_sub_bank_skills").performScrollTo().performClick()
        composeRule.onNodeWithTag("royalty_profit_export_section")
            .performScrollToNode(hasTestTag("btn_execute_guarded_move"))
        composeRule.onNodeWithTag("btn_execute_guarded_move").performClick()
        composeRule.onNodeWithTag("royalty_profit_export_section")
            .performScrollToNode(hasTestTag("move_outcome_card"))
        composeRule.onNodeWithTag("move_outcome_card").assertIsDisplayed()
        assertEquals(1, BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context).size)
        assertTrue(BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context).first().outcome.isAuthorized)
    }

    @Test
    fun bankingConnectionsTools_hostsBankSkillsAndWritePermissionsSubTabs() {
        composeRule.setContent {
            AnikaTheme {
                BankingConnectionsToolsSection(
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                    finOsState = sampleFinOsState(),
                )
            }
        }
        composeRule.onNodeWithTag("bank_sub_write_perms").performScrollTo().performClick()
        composeRule.onNodeWithTag("banking_connections_section")
            .performScrollToNode(hasTestTag("btn_bwp_grant_permission"))
        composeRule.onNodeWithTag("btn_bwp_grant_permission").performClick()

        composeRule.onNodeWithTag("bank_sub_skills").performScrollTo().performClick()
        composeRule.onNodeWithTag("banking_connections_section")
            .performScrollToNode(hasTestTag("btn_execute_guarded_move"))
        composeRule.onNodeWithTag("btn_execute_guarded_move").performClick()
        assertEquals(1, BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context).size)
    }
}
