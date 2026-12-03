package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MusePartnershipPacket
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun MusePartnershipLanesSection(
    packets: List<MusePartnershipPacket>,
    onToggleChecklistItem: (String, String) -> Unit,
    onUpdateRoyaltySplit: (String, Double) -> Unit,
    onUpdateOutreachDraft: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var expandedPacketId by remember { mutableStateOf<String?>("muse_meta") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("muse_partnership_lanes_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Section Header
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.violetContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Handshake,
                                contentDescription = null,
                                tint = brand.violet,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "THE MUSE LANE • PARTNERSHIP PACKETS",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.violet,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Anika Inc × Strategic Partners",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Badge(containerColor = brand.violetContainer) {
                        Text(
                            text = "5 LANES DESIGNED",
                            color = brand.violet,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = "Every partnership below is Anika Inc × a partner — set the split, draft the outreach, then move its stage only as far as the evidence backs. This lane prepares the packet: offer, proof, ask, royalty-split proposal, and the 7-step checklist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 5 Partnership Cards
        packets.forEach { packet ->
            val isExpanded = expandedPacketId == packet.id
            MusePacketCard(
                packet = packet,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedPacketId = if (isExpanded) null else packet.id
                },
                onToggleChecklistItem = { chkId -> onToggleChecklistItem(packet.id, chkId) },
                onUpdateRoyaltySplit = { split -> onUpdateRoyaltySplit(packet.id, split) },
                onUpdateOutreachDraft = { draft -> onUpdateOutreachDraft(packet.id, draft) },
                onCopyText = onCopyText,
            )
        }
    }
}

@Composable
private fun MusePacketCard(
    packet: MusePartnershipPacket,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onUpdateRoyaltySplit: (Double) -> Unit,
    onUpdateOutreachDraft: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var editingDraft by remember(packet.outreachDraft) { mutableStateOf(packet.outreachDraft) }
    var currentSplit by remember(packet.royaltyPercent) { mutableStateOf(packet.royaltyPercent) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isExpanded) brand.cyan else brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("muse_packet_card_${packet.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = packet.partnerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = brand.cyanContainer,
                        ) {
                            Text(
                                text = packet.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Packet ${packet.completedChecklistCount}/7 ready · ${packet.stage} · ${packet.evidenceCount} evidence note",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onToggleExpand,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_expand_packet_${packet.id}"),
                    ) {
                        Text(if (isExpanded) "Close lane" else "Open lane")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Expanded Packet Body
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HorizontalDivider(color = brand.cardBorder)

                    // Evidence Note Banner
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = packet.evidenceNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.emerald,
                            )
                        }
                    }

                    // 1. Offer
                    PacketBlock(
                        title = "1. Offer",
                        content = packet.offerSummary,
                        accentColor = brand.cyan,
                    )

                    // 2. Proof
                    PacketBlock(
                        title = "2. Proof",
                        content = packet.proofSummary,
                        accentColor = brand.emerald,
                    )

                    // 3. Ask
                    PacketBlock(
                        title = "3. Ask",
                        content = packet.askSummary,
                        accentColor = brand.violet,
                    )

                    // 4. Royalty-Split Proposal & Slider
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "4. Royalty-Split Proposal",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = "${"%.1f".format(currentSplit)}% Partner / ${"%.1f".format(100.0 - currentSplit)}% Anika Inc",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                        }
                        Slider(
                            value = currentSplit.toFloat(),
                            onValueChange = { currentSplit = it.toDouble() },
                            onValueChangeFinished = { onUpdateRoyaltySplit(currentSplit) },
                            valueRange = 0f..50f,
                            steps = 99,
                            modifier = Modifier.testTag("royalty_slider_${packet.id}"),
                        )
                        Text(
                            text = "Automated settlement routed to Base L2 (8453) USDC • leonardg.base.eth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(color = brand.cardBorder)

                    // 7-Step Checklist
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Packet Submission Checklist (${packet.completedChecklistCount}/7)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Checking a step records that you verified it — this lane prepares the packet; it never submits without your manual action.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        packet.checklist.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleChecklistItem(item.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { onToggleChecklistItem(item.id) },
                                    modifier = Modifier.testTag("checklist_${packet.id}_${item.id}"),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = brand.cardBorder)

                    // Outreach Copy Draft & Actions
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Outreach Submission Copy",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.violet,
                        )
                        OutlinedTextField(
                            value = editingDraft,
                            onValueChange = {
                                editingDraft = it
                                onUpdateOutreachDraft(it)
                            },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("outreach_draft_input_${packet.id}"),
                        )
                    }

                    // Bottom Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val fullPacket = buildString {
                                    appendLine("=== ANIKA INC × ${packet.partnerName.uppercase()} PARTNERSHIP PACKET ===")
                                    appendLine("Stage: ${packet.stage}")
                                    appendLine("Evidence: ${packet.evidenceNote}\n")
                                    appendLine("OFFER:\n${packet.offerSummary}\n")
                                    appendLine("PROOF:\n${packet.proofSummary}\n")
                                    appendLine("ASK:\n${packet.askSummary}\n")
                                    appendLine("ROYALTY SPLIT PROPOSAL:\n${"%.1f".format(currentSplit)}% Partner / ${"%.1f".format(100.0 - currentSplit)}% Anika Inc\nSettlement Rail: Base L2 (8453) USDC • leonardg.base.eth\n")
                                    appendLine("OUTREACH COPY:\n$editingDraft\n")
                                    appendLine("CHECKLIST STATUS: ${packet.completedChecklistCount}/7 Verified")
                                    packet.checklist.forEach { chk ->
                                        appendLine("[${if (chk.isChecked) "X" else " "}] ${chk.title} - ${chk.description}")
                                    }
                                }
                                onCopyText("${packet.partnerName} Packet", fullPacket)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("copy_full_packet_btn_${packet.id}"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Full Packet")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PacketBlock(
    title: String,
    content: String,
    accentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
