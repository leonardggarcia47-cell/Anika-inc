package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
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
import com.example.ucc.ChannelEntityRecord
import com.example.ucc.LiveChannelLookupResult
import com.example.ucc.LiveChannelType
import com.example.ucc.OfficialChannelAccessMode
import com.example.ucc.OfficialChannelConnectorEngine
import com.example.ucc.OfficialChannelDescriptor
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OfficialChannelsPanel(
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedChannel by remember { mutableStateOf(LiveChannelType.GLEIF_LEI) }
    var queryText by remember { mutableStateOf(LiveChannelType.GLEIF_LEI.sampleQuery) }
    var isLoading by remember { mutableStateOf(false) }
    var lookupResult by remember { mutableStateOf<LiveChannelLookupResult?>(null) }
    var copyFeedback by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_channels_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.cyanContainer,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = brand.cyan,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OFFICIAL CHANNEL CONNECTORS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "4 live zero-key registries · 6 verified state/federal channels",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "Live Open-Data Entity & UCC Verification (No API Key Required)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = brand.cyan,
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiveChannelType.entries.forEach { channel ->
                    val selected = selectedChannel == channel
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedChannel = channel
                            queryText = channel.sampleQuery
                            lookupResult = null
                            copyFeedback = null
                        },
                        label = {
                            Text(
                                text = channel.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.cyanContainer,
                            selectedLabelColor = brand.cyan,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_channel_chip_${channel.id.lowercase(Locale.US)}"),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = selectedChannel.officialName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = selectedChannel.authSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                    )
                    Text(
                        text = selectedChannel.baseEndpoint,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                label = { Text(selectedChannel.queryHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("live_channel_query_input"),
            )

            Button(
                onClick = {
                    if (!isLoading) {
                        isLoading = true
                        lookupResult = null
                        copyFeedback = null
                        scope.launch {
                            val result = OfficialChannelConnectorEngine.executeLiveLookup(
                                channel = selectedChannel,
                                rawQuery = queryText,
                                transport = transport,
                            )
                            lookupResult = result
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("live_channel_run_btn"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Querying ${selectedChannel.label}…")
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Run Live ${selectedChannel.label} Lookup")
                }
            }

            AnimatedVisibility(visible = lookupResult != null) {
                lookupResult?.let { result ->
                    LiveLookupResultCard(result = result)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Verified State & Federal Channel Directory (${OfficialChannelConnectorEngine.officialChannelDirectory.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "These channels require agency developer accounts, authorized submitter status, or public bulk SFTP downloads. No synthetic submissions are ever performed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OfficialChannelConnectorEngine.officialChannelDirectory.forEach { descriptor ->
                OfficialChannelDirectoryCard(
                    descriptor = descriptor,
                    onCopySpec = {
                        copySpec(
                            context = context,
                            label = descriptor.name,
                            text = "${descriptor.name}\nJurisdiction: ${descriptor.jurisdiction}\nProtocol: ${descriptor.protocol}\nEndpoint: ${descriptor.endpointOrSpec}\nPortal: ${descriptor.portalUrl}\nAuth: ${descriptor.credentialRequirement}",
                        )
                        copyFeedback = "Copied connection spec for ${descriptor.name}."
                    },
                    onOpenPortal = {
                        openHttpsPortal(context, descriptor.portalUrl)
                    },
                )
            }

            AnimatedVisibility(visible = copyFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("official_channel_feedback"),
                ) {
                    Text(
                        text = copyFeedback.orEmpty(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveLookupResultCard(result: LiveChannelLookupResult) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (result.success) brand.emerald else brand.amber

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("live_channel_result_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (result.success) Icons.Filled.CloudDone else Icons.Filled.WarningAmber,
                    contentDescription = if (result.success) "Success" else "Error",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Text(
                text = "Endpoint: ${result.requestUrl}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Checked UTC: ${result.checkedAtUtc}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!result.errorMessage.isNullOrBlank()) {
                Text(
                    text = "Error: ${result.errorMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (result.success && result.records.isEmpty()) {
                Text(
                    text = "Query succeeded with 0 matching records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.records.forEach { rec ->
                ChannelRecordRow(rec)
            }
        }
    }
}

@Composable
private fun ChannelRecordRow(record: ChannelEntityRecord) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = brand.cyanContainer,
                ) {
                    Text(
                        text = record.status,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = "${record.identifier} · ${record.jurisdiction}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = record.detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OfficialChannelDirectoryCard(
    descriptor: OfficialChannelDescriptor,
    onCopySpec: () -> Unit,
    onOpenPortal: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (badgeBg, badgeFg) = when (descriptor.accessMode) {
        OfficialChannelAccessMode.API_KEY_REQUIRED -> brand.amberContainer to brand.amber
        OfficialChannelAccessMode.AUTHORIZED_ONLY -> brand.violetContainer to brand.violet
        OfficialChannelAccessMode.BULK_OPEN_SFTP -> brand.emeraldContainer to brand.emerald
        OfficialChannelAccessMode.DOMESTIC_EXEMPT -> brand.cyanContainer to brand.cyan
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("official_channel_card_${descriptor.id.lowercase(Locale.US)}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = descriptor.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${descriptor.jurisdiction} · ${descriptor.protocol}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                    Text(
                        text = descriptor.accessMode.badge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                    )
                }
            }
            Text(
                text = descriptor.endpointOrSpec,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = descriptor.credentialRequirement,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = descriptor.notes,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCopySpec,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("official_channel_copy_${descriptor.id.lowercase(Locale.US)}"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Spec")
                }
                Button(
                    onClick = onOpenPortal,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("official_channel_open_${descriptor.id.lowercase(Locale.US)}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Portal")
                }
            }
        }
    }
}

private fun copySpec(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openHttpsPortal(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
