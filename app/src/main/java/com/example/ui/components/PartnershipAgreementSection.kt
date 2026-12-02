package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.PartnershipAgreement
import com.example.ui.CloudCollectionState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale
import java.util.UUID

@Composable
fun PartnershipAgreementCard(
    agreementsState: CloudCollectionState<PartnershipAgreement>,
    isBusy: Boolean,
    linkedWalletAddress: String?,
    onSeedPartnerDrafts: () -> Unit,
    onSaveAgreement: (PartnershipAgreement) -> Unit,
    onSelfAttestAgreement: (PartnershipAgreement) -> Unit,
    onDeleteAgreement: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var editingDraft by remember { mutableStateOf<PartnershipAgreement?>(null) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partnership_agreements_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.violetContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Handshake,
                        contentDescription = "Partnership & Royalty Draft Studio",
                        tint = brand.violet,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GOOGLE • META • CLAUDE • GEMINI",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                    )
                    Text(
                        text = "Partnership & Royalty Registry",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.6f),
            ) {
                Text(
                    text = "Author & sync royalty proposal drafts granted to Leonard Garcia & Anika Incorporated. Records represent user-authored drafts until mutually countersigned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onSeedPartnerDrafts,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("seed_partnerships_button"),
                ) {
                    Text("Load 4 Partner Drafts", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        editingDraft = PartnershipAgreement(
                            id = "draft-${UUID.randomUUID().toString().take(10)}",
                            partnerKey = "GOOGLE",
                            partnerName = "",
                            beneficiary = "Leonard Garcia • Anika Incorporated",
                            servicesGranted = "",
                            royaltyPercent = 10.0,
                            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
                            status = "DRAFT_PROPOSAL",
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("new_partnership_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Draft")
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            when (agreementsState) {
                is CloudCollectionState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Syncing agreements with Firestore...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is CloudCollectionState.Error -> {
                    Text(
                        text = agreementsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                is CloudCollectionState.Ready -> {
                    if (agreementsState.items.isEmpty()) {
                        Text(
                            text = "No partnership drafts saved in cloud yet. Tap 'Load 4 Partner Drafts' to initialize Google, Meta, Claude & Gemini proposals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            agreementsState.items.forEach { item ->
                                AgreementItemCard(
                                    agreement = item,
                                    canWalletAttest = !linkedWalletAddress.isNullOrBlank(),
                                    onEdit = { editingDraft = item },
                                    onSelfAttest = { onSelfAttestAgreement(item) },
                                    onDelete = { onDeleteAgreement(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingDraft?.let { draft ->
        PartnershipEditorDialog(
            initial = draft,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                onSaveAgreement(updated)
                editingDraft = null
            },
        )
    }
}

@Composable
private fun AgreementItemCard(
    agreement: PartnershipAgreement,
    canWalletAttest: Boolean,
    onEdit: () -> Unit,
    onSelfAttest: () -> Unit,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isAttested = agreement.status == "SELF_ATTESTED_EIP191"
    val accent = if (isAttested) brand.emerald else brand.violet

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agreement_card_${agreement.id}"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${agreement.partnerKey} • ${String.format(Locale.US, "%.1f%%", agreement.royaltyPercent)} ROYALTY • ${agreement.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Text(
                        text = agreement.partnerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit partnership agreement",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_agreement_${agreement.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete partnership agreement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = "Beneficiary: ${agreement.beneficiary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = agreement.servicesGranted,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Rail: ${agreement.settlementRail}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (agreement.selfSignatureHex.isNotBlank()) {
                Text(
                    text = "EIP-191 Self-Attestation: ${agreement.selfSignatureHex.take(28)}...",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.emerald,
                )
            } else {
                OutlinedButton(
                    onClick = onSelfAttest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("attest_agreement_${agreement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (canWalletAttest) "Self-Attest via Coinbase Wallet (EIP-191)"
                        else "Record Anika Operator Timestamp Attestation",
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnershipEditorDialog(
    initial: PartnershipAgreement,
    onDismiss: () -> Unit,
    onSave: (PartnershipAgreement) -> Unit,
) {
    var partnerKey by remember { mutableStateOf(initial.partnerKey) }
    var partnerName by remember { mutableStateOf(initial.partnerName) }
    var beneficiary by remember { mutableStateOf(initial.beneficiary) }
    var servicesGranted by remember { mutableStateOf(initial.servicesGranted) }
    var royaltyText by remember { mutableStateOf(initial.royaltyPercent.toString()) }
    var settlementRail by remember { mutableStateOf(initial.settlementRail) }
    var notes by remember { mutableStateOf(initial.notes) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Partnership Royalty Draft",
                    style = MaterialTheme.typography.titleMedium,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("GOOGLE", "META", "CLAUDE", "GEMINI", "COINBASE", "CUSTOM").forEach { key ->
                        FilterChip(
                            selected = partnerKey == key,
                            onClick = { partnerKey = key },
                            label = { Text(key) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { partnerName = it },
                    label = { Text("Partner Organization") },
                    modifier = Modifier.fillMaxWidth().testTag("partner_name_input"),
                )
                OutlinedTextField(
                    value = beneficiary,
                    onValueChange = { beneficiary = it },
                    label = { Text("Grant Beneficiary") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = royaltyText,
                    onValueChange = { royaltyText = it },
                    label = { Text("Royalty Percent (0 - 100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("partner_royalty_input"),
                )
                OutlinedTextField(
                    value = servicesGranted,
                    onValueChange = { servicesGranted = it },
                    label = { Text("Services Granted & Scope") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("partner_services_input"),
                )
                OutlinedTextField(
                    value = settlementRail,
                    onValueChange = { settlementRail = it },
                    label = { Text("Settlement Rail") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val pct = (royaltyText.toDoubleOrNull() ?: initial.royaltyPercent).coerceIn(0.0, 100.0)
                            onSave(
                                initial.copy(
                                    partnerKey = partnerKey,
                                    partnerName = partnerName.trim().ifEmpty { "$partnerKey Partner" },
                                    beneficiary = beneficiary.trim().ifEmpty { "Leonard Garcia • Anika Incorporated" },
                                    servicesGranted = servicesGranted.trim().ifEmpty { "Cloud & creator services framework" },
                                    royaltyPercent = pct,
                                    settlementRail = settlementRail.trim().ifEmpty { "Base L2 (8453) • leonardg.base.eth" },
                                    notes = notes.trim(),
                                )
                            )
                        },
                        enabled = partnerName.isNotBlank() && servicesGranted.isNotBlank(),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("save_partnership_button"),
                    ) {
                        Text("Save Draft")
                    }
                }
            }
        }
    }
}
