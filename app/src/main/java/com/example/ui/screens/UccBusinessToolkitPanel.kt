package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.Article2SalesInput
import com.example.ucc.Article9ChecklistInput
import com.example.ucc.BusinessDocsInput
import com.example.ucc.ToolkitChecklistItem
import com.example.ucc.TradeCreditInput
import com.example.ucc.UccBusinessToolTab
import com.example.ucc.UccBusinessToolkitEngine
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun UccBusinessToolkitPanel(
    modifier: Modifier = Modifier,
    onStageContract: ((type: String, title: String, counterparty: String, valueUsd: Double, obligations: String) -> Unit)? = null,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(UccBusinessToolTab.ARTICLE_2_SALES) }
    var art2Input by remember { mutableStateOf(Article2SalesInput()) }
    var art9Input by remember { mutableStateOf(Article9ChecklistInput()) }
    var creditInput by remember { mutableStateOf(TradeCreditInput()) }
    var docsInput by remember { mutableStateOf(BusinessDocsInput()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_business_toolkit_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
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
                    color = brand.emeraldContainer,
                ) {
                    Icon(
                        imageVector = Icons.Filled.BusinessCenter,
                        contentDescription = null,
                        tint = brand.emerald,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UCC & DOING BUSINESS TOOLKIT",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Art. 2 Sales · Art. 9 Perfection · Trade Credit · Business Docs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = UccBusinessToolkitEngine.TRUTH_DISCLAIMER,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UccBusinessToolTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTab = tab
                            statusBanner = null
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.emeraldContainer,
                            selectedLabelColor = brand.emerald,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                UccBusinessToolTab.ARTICLE_2_SALES -> {
                    Article2SalesTabContent(
                        input = art2Input,
                        onInputChange = { art2Input = it },
                        onCopy = { text ->
                            copyToClipboard(context, "UCC Article 2 Draft", text)
                            statusBanner = "Copied Article 2 sales draft to clipboard."
                        },
                        onShare = { text ->
                            sharePlainText(context, "UCC Article 2 Sales Draft", text)
                        },
                        onStageContract = onStageContract?.let { stage ->
                            { title, counterparty, valueUsd, obligations ->
                                stage("UCC Article 2 Sales Agreement", title, counterparty, valueUsd, obligations)
                                statusBanner = "Staged Article 2 sales agreement in Contract Lifecycle Suite."
                            }
                        },
                    )
                }

                UccBusinessToolTab.ARTICLE_9_PERFECTION -> {
                    Article9PerfectionTabContent(
                        input = art9Input,
                        onInputChange = { art9Input = it },
                        onCopy = { text ->
                            copyToClipboard(context, "UCC Article 9 Readiness Packet", text)
                            statusBanner = "Copied Article 9 readiness packet to clipboard."
                        },
                        onShare = { text ->
                            sharePlainText(context, "UCC Article 9 Readiness Packet", text)
                        },
                    )
                }

                UccBusinessToolTab.TRADE_CREDIT -> {
                    TradeCreditTabContent(
                        input = creditInput,
                        onInputChange = { creditInput = it },
                        onCopy = { text ->
                            copyToClipboard(context, "Invoice Payment Terms Clause", text)
                            statusBanner = "Copied payment terms clause to clipboard."
                        },
                        onShare = { text ->
                            sharePlainText(context, "Invoice Payment Terms Clause", text)
                        },
                    )
                }

                UccBusinessToolTab.BUSINESS_DOCS -> {
                    BusinessDocsTabContent(
                        input = docsInput,
                        onInputChange = { docsInput = it },
                        onCopy = { text ->
                            copyToClipboard(context, "Corporate Authority Resolution Draft", text)
                            statusBanner = "Copied corporate resolution draft to clipboard."
                        },
                        onShare = { text ->
                            sharePlainText(context, "Corporate Authority Resolution Draft", text)
                        },
                    )
                }
            }

            AnimatedVisibility(visible = statusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.cyanContainer,
                    modifier = Modifier.fillMaxWidth().testTag("ucc_biz_status_banner"),
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToolkitChecklistRow(item: ToolkitChecklistItem) {
    val brand = LocalAnikaBrandColors.current
    val tint = if (item.satisfied) brand.emerald else brand.amber
    val icon = if (item.satisfied) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (item.satisfied) "Satisfied" else "Action needed",
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${item.code} · ${item.title}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = item.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun ToolkitToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag),
        )
    }
}

@Composable
internal fun ToolkitDraftBox(
    title: String,
    draftText: String,
    digestSha256: String? = null,
    accentColor: Color,
    copyTag: String,
    shareTag: String,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    stageActionLabel: String? = null,
    stageActionTag: String? = null,
    onStageAction: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                Text(
                    text = draftText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!digestSha256.isNullOrBlank()) {
                    Text(
                        text = "SHA-256 Digest: ${digestSha256.take(32)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onCopy(draftText) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag(copyTag),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Draft")
            }
            OutlinedButton(
                onClick = { onShare(draftText) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag(shareTag),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }

        if (onStageAction != null && stageActionLabel != null && stageActionTag != null) {
            Button(
                onClick = onStageAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(stageActionTag),
            ) {
                Text(stageActionLabel)
            }
        }
    }
}

@Composable
internal fun ToolkitMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(context: Context, subject: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}
