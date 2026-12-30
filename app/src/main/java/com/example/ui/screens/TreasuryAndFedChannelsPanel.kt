package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.OfficialFedChannelTab
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.TreasuryAndFedChannelsEngine
import com.example.ucc.TreasuryFiscalEndpoint
import com.example.ucc.TreasuryFiscalFetchResult
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun TreasuryAndFedChannelsPanel(
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(OfficialFedChannelTab.TREASURY_API) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("treasury_fed_channels_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = brand.amberContainer) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = brand.amber,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONSTITUTIONAL & FED ACT CHANNELS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Live U.S. Treasury API · Branch Router · 12 Reserve Districts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OfficialFedChannelTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.amberContainer,
                            selectedLabelColor = brand.amber,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                OfficialFedChannelTab.TREASURY_API -> TreasuryLiveApiTab(transport = transport)
                OfficialFedChannelTab.CHANNEL_ROUTER -> ProperChannelRouterTab(onOpenUrl = { openChannelHttps(context, it) })
                OfficialFedChannelTab.DISTRICTS_12 -> FedDistrictsTab(onOpenUrl = { openChannelHttps(context, it) })
            }
        }
    }
}

@Composable
private fun TreasuryLiveApiTab(transport: UccHttpTransport) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedEndpoint by remember { mutableStateOf(TreasuryFiscalEndpoint.TGA_OPERATING_CASH) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TreasuryFiscalFetchResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "U.S. Treasury Fiscal Data API (Keyless · Official)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TreasuryFiscalEndpoint.entries.forEach { ep ->
                FilterChip(
                    selected = selectedEndpoint == ep,
                    onClick = {
                        selectedEndpoint = ep
                        result = null
                    },
                    label = { Text(ep.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("treasury_ep_${ep.id.lowercase(Locale.US)}"),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(selectedEndpoint.statutoryBasis, style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                Text(
                    text = selectedEndpoint.endpointUrl.substringBefore("?"),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = {
                if (!isLoading) {
                    isLoading = true
                    result = null
                    scope.launch {
                        result = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(selectedEndpoint, transport)
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("treasury_fetch_btn"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Querying api.fiscaldata.treasury.gov…")
            } else {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Fetch Live ${selectedEndpoint.label}")
            }
        }

        AnimatedVisibility(visible = result != null) {
            result?.let { res ->
                val accent = if (res.success) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("treasury_result_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (res.success) Icons.Filled.CloudDone else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(res.summary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                        if (!res.errorMessage.isNullOrBlank()) {
                            Text("Error: ${res.errorMessage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        res.records.forEach { rec ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${rec.date} · ${rec.detail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(rec.valueText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.cyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProperChannelRouterTab(onOpenUrl: (String) -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Proper Official Channel by Constitutional Branch (${TreasuryAndFedChannelsEngine.properChannelRoutes.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        TreasuryAndFedChannelsEngine.properChannelRoutes.forEach { route ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("fedch_${route.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(route.branch, style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                    Text(route.issueCategory, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(route.officialOffice, style = MaterialTheme.typography.bodySmall, color = brand.cyan, fontWeight = FontWeight.Medium)
                    Text(route.authority, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    Text(route.authorizedScope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { onOpenUrl(route.officialUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fedch_open_${route.id}"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Official Channel")
                    }
                }
            }
        }
    }
}

@Composable
private fun FedDistrictsTab(onOpenUrl: (String) -> Unit) {
    val brand = LocalAnikaBrandColors.current
    var stateCode by remember { mutableStateOf("") }
    val matching = remember(stateCode) {
        TreasuryAndFedChannelsEngine.findDistrictsForState(stateCode)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "12 Regional Federal Reserve Banks (12 U.S.C. §§ 222, 341)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = stateCode,
            onValueChange = { stateCode = it.take(2).uppercase(Locale.US) },
            label = { Text("Filter by 2-letter State Code (e.g. WA, NY, TX)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("fedch_state_filter"),
        )
        matching.forEach { bank ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("fedch_district_${bank.districtNumber}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "District ${bank.districtNumber} · ${bank.legalName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = bank.statesCovered.joinToString(", "),
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(bank.statutoryNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { onOpenUrl(bank.officialUrl) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open ${bank.city} Fed")
                    }
                }
            }
        }
    }
}

private fun openChannelHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
