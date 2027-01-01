package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FinOsDomainTab
import com.example.data.model.FinOsRailKind
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.example.finos.AnikaFinOsUiState
import com.example.ui.components.AuthorityAndAuditionSection
import com.example.ui.components.BankingConnectionsToolsSection
import com.example.ui.components.AiBankingConnectionsSection
import com.example.ui.components.AnikaStudioAndMediaSection
import com.example.ui.components.BankNotesAndPayoutSection
import com.example.ui.components.DiscountWindowAndInstrumentsSection
import com.example.ui.components.FinancialCharterSection
import com.example.ui.components.NoteExchangeSection
import com.example.ui.components.FedReserveAuditSection
import com.example.ui.components.FedTaxConstitutionalAuditPanel
import com.example.ui.components.GeminiCapabilitiesUpgradeSection
import com.example.ui.components.IpBankingSystemSection
import com.example.ui.components.AnikaPermissionsOccPlayContractsSection
import com.example.ui.components.ConstitutionalTokenizationAndBankingSection
import com.example.ui.components.LawyerFilingAndCaseLawAiSection
import com.example.ui.components.OfficialAndroidSuiteSection
import com.example.ui.components.PublicConstitutionalIpExchangeSection
import com.example.ui.components.BaseDeployAndAutoBankSection
import com.example.ui.components.BaseStakingTokenizationFedSection
import com.example.ui.components.CartoonMovieStudioSection
import com.example.ui.components.RoyaltyProfitExportSection
import com.example.ui.components.SunoRoyaltySplitBuildSection
import com.example.ui.components.SuperIntelligentEngineSection
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

internal fun formatFinOsUsd(cents: Long): String =
    String.format(Locale.US, "$%,.2f", cents / 100.0)

internal fun formatFinOsUsdDouble(usd: Double): String =
    String.format(Locale.US, "$%,.2f", usd)

@Composable
fun AnikaFinOsScreen(
    state: AnikaFinOsUiState,
    onSelectTab: (FinOsDomainTab) -> Unit,
    onRefreshSeed: () -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
    onOpenUccConnect: () -> Unit,
    onOpenUniversalAssets: () -> Unit,
    onOpenSettlementLog: () -> Unit,
    onOpenBusinessOps: () -> Unit,
    onCreateEntity: (String, String, String) -> Unit,
    onExecuteTreasuryTransfer: (String, String, Double, String) -> Unit,
    onCreateCustomer: (String, String, String) -> Unit,
    onRecordUsageAndSettle: (String, Long, Boolean) -> Unit,
    onRecognizeDeferred: (String) -> Unit,
    onRefundInvoice: (String, Double) -> Unit,
    onExecutePayment: (String, String, String, Double, FinOsRailKind, String, String) -> Unit,
    onReconcileTx: (String) -> Unit,
    onRecoverTx: (String, String) -> Unit,
    onTokenizeIp: (String, String, String, String, Double) -> Unit,
    onPledgeCollateral: (String) -> Unit,
    onLinkUccFiling: (String, String) -> Unit,
    onReleaseCollateral: (String) -> Unit,
    onCreateCapitalAssessment: (String, String, Double, Double) -> Unit,
    onApproveCapitalFacility: (String) -> Unit,
    onDisburseCapitalFacility: (String, Double) -> Unit,
    onRepayCapitalFacility: (String, Double) -> Unit,
    onCreateGarciaRoyalty: (String, String, Long, Double, Double) -> Unit,
    onPayGarciaRoyalty: (String) -> Unit,
    onOpenVideoProductionMaker: () -> Unit = {},
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("anika_fin_os_screen"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("finos_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to App Launcher",
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = brand.cyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "ANIKA FinOS 8.0",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Banking • Commerce • Payments • Base • Collateral • Capital • GL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshSeed,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("finos_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sync FinOS Engines",
                            tint = brand.cyan,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FinOsDomainTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.activeTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.title, maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("finos_tab_${tab.name}"),
                        )
                    }
                }
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.errorMessage?.let { err ->
            FinOsAlertBanner(
                text = err,
                isError = true,
                onDismiss = onDismissBanner,
            )
        }
        state.bannerMessage?.let { msg ->
            FinOsAlertBanner(
                text = msg,
                isError = false,
                onDismiss = onDismissBanner,
            )
        }

        when (state.activeTab) {
            FinOsDomainTab.EXECUTIVE -> FinOsExecutiveSection(
                state = state,
                onSelectTab = onSelectTab,
                onOpenUccConnect = onOpenUccConnect,
                onOpenUniversalAssets = onOpenUniversalAssets,
                onOpenSettlementLog = onOpenSettlementLog,
                onOpenBusinessOps = onOpenBusinessOps,
            )
            FinOsDomainTab.BANKING_ENTITIES -> FinOsBankingEntitiesSection(
                state = state,
                onCreateEntity = onCreateEntity,
                onExecuteTransfer = onExecuteTreasuryTransfer,
            )
            FinOsDomainTab.COMMERCE_BILLING -> FinOsCommerceBillingSection(
                state = state,
                onCreateCustomer = onCreateCustomer,
                onRecordUsageAndSettle = onRecordUsageAndSettle,
                onRecognizeDeferred = onRecognizeDeferred,
                onRefundInvoice = onRefundInvoice,
            )
            FinOsDomainTab.PAYMENTS_TX -> FinOsPaymentsTransactionsSection(
                state = state,
                onExecutePayment = onExecutePayment,
                onReconcileTx = onReconcileTx,
                onRecoverTx = onRecoverTx,
            )
            FinOsDomainTab.ACCOUNTING -> FinOsAccountingLedgerSection(state = state)
            FinOsDomainTab.TOKENIZATION_BASE -> FinOsTokenizationBaseSection(
                state = state,
                onTokenizeIp = onTokenizeIp,
                onOpenSettlementLog = onOpenSettlementLog,
            )
            FinOsDomainTab.COLLATERAL_UCC -> FinOsCollateralUccSection(
                state = state,
                onPledgeCollateral = onPledgeCollateral,
                onLinkUccFiling = onLinkUccFiling,
                onReleaseCollateral = onReleaseCollateral,
                onOpenUccConnect = onOpenUccConnect,
                onOpenUniversalAssets = onOpenUniversalAssets,
            )
            FinOsDomainTab.CAPITAL_IP_MUSE -> FinOsCapitalGarciaMuseSection(
                state = state,
                onCreateAssessment = onCreateCapitalAssessment,
                onApproveFacility = onApproveCapitalFacility,
                onDisburseFacility = onDisburseCapitalFacility,
                onRepayFacility = onRepayCapitalFacility,
                onCreateGarciaRoyalty = onCreateGarciaRoyalty,
                onPayGarciaRoyalty = onPayGarciaRoyalty,
            )
            FinOsDomainTab.BANK_RAILS -> BankingConnectionsToolsSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                finOsState = state,
                onExecuteTreasuryTransfer = onExecuteTreasuryTransfer,
                onExecutePayment = onExecutePayment,
                onPayGarciaRoyalty = onPayGarciaRoyalty,
            )
            FinOsDomainTab.AUTHORITY_AUDITION -> AuthorityAndAuditionSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.DISCOUNT_INSTRUMENTS -> DiscountWindowAndInstrumentsSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            )
            FinOsDomainTab.IP_BANKING -> IpBankingSystemSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            )
            FinOsDomainTab.FED_RESERVE_AUDIT -> FedReserveAuditSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            )
            FinOsDomainTab.FED_TAX_AUDIT -> FedTaxConstitutionalAuditPanel(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            )
            FinOsDomainTab.GEMINI_CAPABILITIES -> GeminiCapabilitiesUpgradeSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.BANK_NOTES_PAYOUT -> BankNotesAndPayoutSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.NOTE_EXCHANGE -> NoteExchangeSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.AI_BANKING_CONNECTIONS -> AiBankingConnectionsSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.FINANCIAL_CHARTER -> FinancialCharterSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.MEDIA_STUDIO_PAYOUTS -> AnikaStudioAndMediaSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.PUBLIC_IP_EXCHANGE -> PublicConstitutionalIpExchangeSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.TOKENIZATION_BANKING_BRIDGE -> ConstitutionalTokenizationAndBankingSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.PERMISSIONS_OCC_PLAY -> AnikaPermissionsOccPlayContractsSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.LEGAL_AI_FILING -> LawyerFilingAndCaseLawAiSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.OFFICIAL_ANDROID_TOOLS -> OfficialAndroidSuiteSection(
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onSelectDomainTab = onSelectTab,
            )
            FinOsDomainTab.ROYALTY_PROFIT_EXPORT -> RoyaltyProfitExportSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onExecuteTreasuryTransfer = onExecuteTreasuryTransfer,
                onExecutePayment = onExecutePayment,
                onPayGarciaRoyalty = onPayGarciaRoyalty,
            )
            FinOsDomainTab.INTELLIGENT_BUILD_TOOLS -> SuperIntelligentEngineSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
            )
            FinOsDomainTab.BASE_DEPLOY_AND_AUTO_BANK -> BaseDeployAndAutoBankSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                onExecuteTreasuryTransfer = onExecuteTreasuryTransfer,
                onExecutePayment = onExecutePayment,
                onPayGarciaRoyalty = onPayGarciaRoyalty,
            )
            FinOsDomainTab.STAKING_TOKENIZATION_FED -> BaseStakingTokenizationFedSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            )
            FinOsDomainTab.SUNO_ROYALTY_SPLITS -> SunoRoyaltySplitBuildSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                onOpenExportCenter = { onSelectTab(FinOsDomainTab.ROYALTY_PROFIT_EXPORT) },
            )
            FinOsDomainTab.CARTOON_MOVIE_STUDIO -> CartoonMovieStudioSection(
                finOsState = state,
                onCopyText = { label, text ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                },
                onOpenVideoProductionMaker = onOpenVideoProductionMaker,
                onOpenExportCenter = { onSelectTab(FinOsDomainTab.ROYALTY_PROFIT_EXPORT) },
            )
        }
    }
}

@Composable
private fun FinOsAlertBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else LocalAnikaBrandColors.current.emeraldContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else LocalAnikaBrandColors.current.emerald,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss notification",
                )
            }
        }
    }
}

@Composable
private fun FinOsExecutiveSection(
    state: AnikaFinOsUiState,
    onSelectTab: (FinOsDomainTab) -> Unit,
    onOpenUccConnect: () -> Unit,
    onOpenUniversalAssets: () -> Unit,
    onOpenSettlementLog: () -> Unit,
    onOpenBusinessOps: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val stmts = state.statements

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "CONSOLIDATED FINANCIAL POSITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Internal Operating Cash: ${formatFinOsUsd(stmts.internalCashCents)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "External Bank Cash: ${formatFinOsUsd(stmts.externalConnectedCashCents)} (${if (state.externalBankConfigured) "CONFIGURED" else "CONFIGURATION REQUIRED"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.amber,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FinOsKpiPill(
                            label = "IP Collateral",
                            value = formatFinOsUsd(stmts.totalCollateralValueCents),
                            modifier = Modifier.weight(1f),
                        )
                        FinOsKpiPill(
                            label = "Capital Loans",
                            value = formatFinOsUsd(stmts.loansReceivableCents),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FinOsKpiPill(
                            label = "Recognized Rev",
                            value = formatFinOsUsd(stmts.recognizedRevenueCents),
                            modifier = Modifier.weight(1f),
                        )
                        FinOsKpiPill(
                            label = "Deferred Rev",
                            value = formatFinOsUsd(stmts.deferredRevenueLiabilityCents),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "CORE RAIL & GOVERNANCE BOUNDARY",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                    )
                    Text(
                        text = "• Native Token Preserved: \$ANIKA (${state.anikaTokenAddress})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "• Double-Entry Trial Balance: ${if (stmts.isTrialBalanceBalanced) "BALANCED" else "IMBALANCED"} (${formatFinOsUsd(stmts.trialBalanceDebitsCents)} DR = ${formatFinOsUsd(stmts.trialBalanceCreditsCents)} CR)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "• External Bank / Payment / Capital Rails: ${if (state.externalBankConfigured && state.externalPaymentConfigured && state.externalCapitalConfigured) "Secrets Present" else "CONFIGURATION REQUIRED (AI Studio Secrets)"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "• META MUSE Registered FinOS Tools: ${state.registeredFinOsToolsCount} • Universal Tx Log: ${state.universalTransactions.size}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "CONNECTED ANIKA ECOSYSTEM PORTALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onSelectTab(FinOsDomainTab.CAPITAL_IP_MUSE) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("finos_exec_open_capital"),
                        ) {
                            Text("ANIKA CAPITAL")
                        }
                        OutlinedButton(
                            onClick = onOpenUccConnect,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("finos_exec_open_ucc"),
                        ) {
                            Text("UCC Connect")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenUniversalAssets,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text("IP-LIQUIDATOR")
                        }
                        OutlinedButton(
                            onClick = onOpenBusinessOps,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text("Enterprise GL")
                        }
                    }
                    AssistChip(
                        onClick = onOpenSettlementLog,
                        label = { Text("View Mainnet Settlement Hash & Gas Log") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FinOsKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
