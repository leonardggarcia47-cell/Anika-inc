package com.example.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun RoyaltyProfitExportCard(
    payload: RoyaltyProfitExportPayload,
    filePrefix: String = "royalty_profit_summary",
    testTagPrefix: String = "export",
    onStatusMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var showPreview by remember { mutableStateOf(false) }
    var lastExportStatus by remember { mutableStateOf<String?>(null) }

    val activeDocument = remember(payload, selectedFormat, filePrefix) {
        RoyaltyProfitExportEngine.buildDocument(
            payload = payload,
            format = selectedFormat,
            slugPrefix = filePrefix,
        )
    }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType),
    ) { uri ->
        if (uri == null) {
            val msg = "Download canceled."
            lastExportStatus = msg
            onStatusMessage(msg)
        } else {
            RoyaltyProfitExportEngine.writeDocumentToUri(context, uri, activeDocument.content).fold(
                onSuccess = {
                    val msg = "Saved ${activeDocument.fileName} (${activeDocument.content.length} chars)."
                    lastExportStatus = msg
                    onStatusMessage(msg)
                },
                onFailure = { err ->
                    val msg = "Export failed: ${err.message ?: "Unable to write file"}"
                    lastExportStatus = msg
                    onStatusMessage(msg)
                },
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = "Export Royalty and Profit Summary",
                        tint = brand.emerald,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRANSPARENT EXPORT CENTER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.emerald,
                    )
                    Text(
                        text = "Download Royalty & Profit Logs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExportStatTile(
                    label = "Royalties In",
                    value = String.format(Locale.US, "$%,.2f", payload.totalIncomingRoyaltiesUsd),
                    accentColor = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                ExportStatTile(
                    label = "Creator Paid",
                    value = "$0.00",
                    accentColor = brand.cyan,
                    modifier = Modifier.weight(1f),
                )
                ExportStatTile(
                    label = "Net (${payload.profitUnitLabel})",
                    value = formatCompactNet(payload.netProfitAmount, payload.profitUnitLabel),
                    accentColor = if (payload.netProfitAmount >= 0.0) brand.amber else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Includes ${payload.royaltyLogs.size} royalty split log(s) and ${payload.profitLogs.size} profit record(s). Choose a format to save locally with no storage permission required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExportFormat.entries.forEach { format ->
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = { selectedFormat = format },
                        label = { Text(format.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.emeraldContainer,
                            selectedLabelColor = brand.emerald,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTagPrefix}_format_${format.name}"),
                    )
                }
            }

            Button(
                onClick = { saveLauncher.launch(activeDocument.fileName) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.emerald,
                    contentColor = brand.onEmerald,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_download_btn"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download ${selectedFormat.label} Summary",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        RoyaltyProfitExportEngine.shareDocument(context, activeDocument).fold(
                            onSuccess = {
                                val msg = "Opened share sheet for ${activeDocument.fileName}."
                                lastExportStatus = msg
                                onStatusMessage(msg)
                            },
                            onFailure = { err ->
                                val msg = "Share failed: ${err.message ?: "No share target available"}"
                                lastExportStatus = msg
                                onStatusMessage(msg)
                            },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_share_btn"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(activeDocument.content))
                        val msg = "Copied ${selectedFormat.label} summary to clipboard."
                        lastExportStatus = msg
                        onStatusMessage(msg)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_copy_btn"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }

            TextButton(
                onClick = { showPreview = !showPreview },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("${testTagPrefix}_preview_toggle_btn"),
            ) {
                Icon(
                    imageVector = if (showPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showPreview) "Hide File Preview" else "Preview ${activeDocument.fileName}")
            }

            AnimatedVisibility(visible = showPreview) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_preview_panel"),
                ) {
                    Text(
                        text = activeDocument.content,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
            }

            lastExportStatus?.let { status ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_status_text"),
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = payload.disclosureNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExportStatTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatCompactNet(amount: Double, unit: String): String {
    val sign = if (amount > 0.0) "+" else ""
    return if (unit.equals("USD", ignoreCase = true)) {
        String.format(Locale.US, "%s$%,.2f", sign, amount)
    } else {
        String.format(Locale.US, "%s%,.0f", sign, amount)
    }
}
