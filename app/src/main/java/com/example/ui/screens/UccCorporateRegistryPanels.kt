package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.CheckStatus
import com.example.ucc.ComplianceCheckSeverity
import com.example.ucc.ComplianceControlRule
import com.example.ucc.RegistrySearchRecord
import com.example.ucc.RegistrySource
import com.example.ucc.StateSosDirectoryEntry
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun RegistrySearchResultCard(
    record: RegistrySearchRecord,
    onVerifyCompliance: (RegistrySearchRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    val (srcColor, srcBadge) = when (record.source) {
        RegistrySource.STATE_UCC -> brand.cyan to "UCC-1 LIEN"
        RegistrySource.STATE_ENTITIES -> brand.emerald to "ENTITY CHARTER"
        RegistrySource.GLEIF_LEI -> brand.violet to "ISO 17442 LEI"
        RegistrySource.SEC_EDGAR -> brand.amber to "SEC EDGAR"
        RegistrySource.ALL -> brand.cyan to "RECORD"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, srcColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_record_${record.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = srcColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, srcColor.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = srcBadge,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = srcColor,
                    )
                }
                Text(
                    text = "${record.jurisdiction} · ${record.recordNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = record.entityOrDebtorName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = brand.emerald.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = record.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.emerald,
                    )
                }
                Text(
                    text = "Date: ${record.filingOrRegistrationDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (record.partiesOrOfficers.isNotBlank()) {
                Text(
                    text = record.partiesOrOfficers,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (record.collateralOrDetails.isNotBlank()) {
                Text(
                    text = record.collateralOrDetails,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onVerifyCompliance(record) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ucc_verify_btn_${record.id}"),
                ) {
                    Text("Verify Compliance")
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }

                if (record.verifiedUrl != null) {
                    OutlinedButton(
                        onClick = { openUccExternalUrl(context, record.verifiedUrl) },
                        modifier = Modifier
                            .weight(0.7f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Portal")
                    }
                }
            }
        }
    }
}

@Composable
fun ComplianceControlCard(
    control: ComplianceControlRule,
    currentStatus: CheckStatus,
    note: String,
    onStatusChange: (CheckStatus) -> Unit,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val sevColor = when (control.severity) {
        ComplianceCheckSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        ComplianceCheckSeverity.HIGH -> brand.amber
        ComplianceCheckSeverity.STANDARD -> brand.cyan
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = when (currentStatus) {
                CheckStatus.PASS -> brand.emerald.copy(alpha = 0.5f)
                CheckStatus.FLAG -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                CheckStatus.REVIEW -> brand.amber.copy(alpha = 0.5f)
                CheckStatus.UNREVIEWED -> brand.cyan.copy(alpha = 0.25f)
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_ctl_${control.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = control.code,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = sevColor.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = control.severity.label.uppercase(),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = sevColor,
                    )
                }
            }

            Text(
                text = control.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = "${control.citation} · ${control.governingAuthority}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = "Rule: ${control.requirement}",
                style = MaterialTheme.typography.bodySmall,
            )

            Text(
                text = "Verification: ${control.verificationCheck}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    CheckStatus.PASS,
                    CheckStatus.REVIEW,
                    CheckStatus.FLAG,
                ).forEach { st ->
                    val color = when (st) {
                        CheckStatus.PASS -> brand.emerald
                        CheckStatus.FLAG -> MaterialTheme.colorScheme.error
                        CheckStatus.REVIEW -> brand.amber
                        CheckStatus.UNREVIEWED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    FilterChip(
                        selected = currentStatus == st,
                        onClick = { onStatusChange(st) },
                        leadingIcon = {
                            val icon = when (st) {
                                CheckStatus.PASS -> Icons.Filled.CheckCircle
                                CheckStatus.FLAG -> Icons.Filled.ErrorOutline
                                CheckStatus.REVIEW -> Icons.Filled.Info
                                CheckStatus.UNREVIEWED -> Icons.Filled.Info
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.2f),
                            selectedLabelColor = color,
                            selectedLeadingIconColor = color,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ucc_chip_${control.id}_${st.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text("Finding / Evidence note for ${control.code}") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ucc_note_${control.id}"),
            )
        }
    }
}

@Composable
fun StateSosDirectoryCard(
    entry: StateSosDirectoryEntry,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_state_${entry.stateCode}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.stateName} (${entry.stateCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "UCC-1: ${entry.ucc1ElectronicFilingFee}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.emerald,
                )
            }
            Text(
                text = entry.uccPortalName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = entry.uccArticle9AdoptionNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Search Fee: ${entry.searchFee}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { openUccExternalUrl(context, entry.portalUrl) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("ucc_open_state_${entry.stateCode}"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Open State Portal")
            }
        }
    }
}

private fun openUccExternalUrl(context: Context, url: String) {
    if (!url.startsWith("https://") && !url.startsWith("http://")) return
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}
