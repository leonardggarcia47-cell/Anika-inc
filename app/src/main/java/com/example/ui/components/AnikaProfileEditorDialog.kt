package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CreatorProfile
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun AnikaProfileEditorDialog(
    profile: CreatorProfile,
    onSaveProfile: (CreatorProfile) -> Unit,
    onCopyText: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var shortBrand by remember { mutableStateOf(profile.shortBrand) }
    var fullBrand by remember { mutableStateOf(profile.fullBrand) }
    var creatorName by remember { mutableStateOf(profile.creatorName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var whatAnikaIs by remember { mutableStateOf(profile.whatAnikaIs) }
    var musicCatalogSummary by remember { mutableStateOf(profile.musicCatalogSummary) }
    var platformSummary by remember { mutableStateOf(profile.platformSummary) }
    var onchainRecordSummary by remember { mutableStateOf(profile.onchainRecordSummary) }
    var channels by remember { mutableStateOf(profile.channels) }
    var contactLine by remember { mutableStateOf(profile.contactLine) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .testTag("anika_profile_editor_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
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
                            color = brand.cyanContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Business,
                                contentDescription = null,
                                tint = brand.cyan,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "ANIKA INC • COMPANY PROFILE",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Edit Anika Inc Profile",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_profile_editor_btn"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Profile Editor")
                    }
                }

                Text(
                    text = "Official company definition, music catalog, platform architecture, on-chain record, and communication channels for Anika Inc & founder Leonard Garcia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Quick Copy Brief
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = "OFFICIAL RECORD",
                            color = brand.emerald,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val fullBrief = buildString {
                                appendLine("The company\n$fullBrand\n$creatorName\n")
                                appendLine("What Anika Inc is\n$whatAnikaIs\n")
                                appendLine("The music\n$musicCatalogSummary\n")
                                appendLine("The platform — Anika Nexus\n$platformSummary\n")
                                appendLine("On-chain record\n$onchainRecordSummary\n")
                                appendLine("Channels\n$channels\n")
                                appendLine("Contact line\n$contactLine")
                            }
                            onCopyText("Anika Inc Company Brief", fullBrief)
                        },
                        modifier = Modifier.testTag("copy_company_brief_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Company Brief")
                    }
                }

                HorizontalDivider(color = brand.cardBorder)

                // Primary Identifiers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = fullBrand,
                        onValueChange = { fullBrand = it },
                        label = { Text("Company Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_company_input"),
                    )
                    OutlinedTextField(
                        value = creatorName,
                        onValueChange = { creatorName = it },
                        label = { Text("Founder / Creator") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_founder_input"),
                    )
                }

                // What Anika Inc is
                OutlinedTextField(
                    value = whatAnikaIs,
                    onValueChange = { whatAnikaIs = it },
                    label = { Text("What Anika Inc is") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_what_is_input"),
                )

                // The music
                OutlinedTextField(
                    value = musicCatalogSummary,
                    onValueChange = { musicCatalogSummary = it },
                    label = { Text("The music") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_music_input"),
                )

                // The platform — Anika Nexus
                OutlinedTextField(
                    value = platformSummary,
                    onValueChange = { platformSummary = it },
                    label = { Text("The platform — Anika Nexus") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_platform_input"),
                )

                // On-chain record
                OutlinedTextField(
                    value = onchainRecordSummary,
                    onValueChange = { onchainRecordSummary = it },
                    label = { Text("On-chain record (Basescan)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_onchain_input"),
                )

                // Channels
                OutlinedTextField(
                    value = channels,
                    onValueChange = { channels = it },
                    label = { Text("Channels") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_channels_input"),
                )

                // Contact line
                OutlinedTextField(
                    value = contactLine,
                    onValueChange = { contactLine = it },
                    label = { Text("Contact line") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_contact_input"),
                )

                HorizontalDivider(color = brand.cardBorder)

                // Actions: Cancel & Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val updated = profile.copy(
                                shortBrand = shortBrand,
                                fullBrand = fullBrand,
                                creatorName = creatorName,
                                handle = handle,
                                whatAnikaIs = whatAnikaIs,
                                musicCatalogSummary = musicCatalogSummary,
                                platformSummary = platformSummary,
                                onchainRecordSummary = onchainRecordSummary,
                                channels = channels,
                                contactLine = contactLine,
                            )
                            onSaveProfile(updated)
                            onDismiss()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_company_profile_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Profile")
                    }
                }
            }
        }
    }
}
