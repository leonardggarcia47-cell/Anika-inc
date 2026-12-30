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
import androidx.compose.material.icons.filled.HowToVote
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
import com.example.ucc.CivicActionEngine
import com.example.ucc.CivicActionTab
import com.example.ucc.FederalRegisterDocFilter
import com.example.ucc.FederalRegisterFetchResult
import com.example.ucc.FoiaAgencyTarget
import com.example.ucc.FoiaRequestInput
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.PetitionLetterInput
import com.example.ucc.PetitionTopic
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CivicActionPanel(
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(CivicActionTab.FOIA_BUILDER) }
    var foiaInput by remember { mutableStateOf(FoiaRequestInput()) }
    var petitionInput by remember { mutableStateOf(PetitionLetterInput()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("civic_action_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.65f)),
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
                Surface(shape = RoundedCornerShape(10.dp), color = brand.emeraldContainer) {
                    Icon(
                        imageVector = Icons.Filled.HowToVote,
                        contentDescription = null,
                        tint = brand.emerald,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONSTITUTIONAL CITIZEN ACTION TOOLS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "1st Amend. Petition · FOIA § 552 · APA Public Comment · OIG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = CivicActionEngine.LEGAL_BASIS_BANNER,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CivicActionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTab = tab
                            statusMessage = null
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
                CivicActionTab.FOIA_BUILDER -> CivicFoiaTab(
                    input = foiaInput,
                    onInputChange = { foiaInput = it },
                    onCopy = {
                        copyText(context, "FOIA Request Draft", it)
                        statusMessage = "Copied FOIA request letter to clipboard."
                    },
                    onShare = { shareText(context, "FOIA Request (5 U.S.C. § 552)", it) },
                    onOpenPortal = { openCivicHttps(context, foiaInput.agency.portalUrl) },
                )

                CivicActionTab.PETITION_BUILDER -> CivicPetitionTab(
                    input = petitionInput,
                    onInputChange = { petitionInput = it },
                    onCopy = {
                        copyText(context, "First Amendment Petition", it)
                        statusMessage = "Copied petition letter to clipboard."
                    },
                    onShare = { shareText(context, "Constituent Petition for Oversight", it) },
                    onOpenRepFinder = {
                        openCivicHttps(context, "https://www.house.gov/representatives/find-your-representative")
                    },
                    onOpenSenate = {
                        openCivicHttps(context, "https://www.senate.gov/senators/senators-contact.htm")
                    },
                )

                CivicActionTab.PUBLIC_COMMENT -> CivicPublicCommentTab(
                    transport = transport,
                    onOpenUrl = { openCivicHttps(context, it) },
                )

                CivicActionTab.DIRECT_PORTALS -> CivicDirectPortalsTab(
                    onOpenUrl = { openCivicHttps(context, it) },
                )
            }

            AnimatedVisibility(visible = statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.cyanContainer,
                    modifier = Modifier.fillMaxWidth().testTag("civic_status_banner"),
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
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
private fun CivicFoiaTab(
    input: FoiaRequestInput,
    onInputChange: (FoiaRequestInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onOpenPortal: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val packet = remember(input) { CivicActionEngine.buildFoiaPacket(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Enforceable FOIA Request Builder (5 U.S.C. § 552)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FoiaAgencyTarget.entries.forEach { agency ->
                FilterChip(
                    selected = input.agency == agency,
                    onClick = { onInputChange(input.copy(agency = agency)) },
                    label = { Text(agency.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("foia_agency_${agency.name.lowercase(Locale.US)}"),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.requesterName,
                onValueChange = { onInputChange(input.copy(requesterName = it)) },
                label = { Text("Your Full Name") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("foia_name_input"),
            )
            OutlinedTextField(
                value = input.filingDateIso,
                onValueChange = { onInputChange(input.copy(filingDateIso = it)) },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(0.9f).testTag("foia_date_input"),
            )
        }
        OutlinedTextField(
            value = input.requesterEmail,
            onValueChange = { onInputChange(input.copy(requesterEmail = it)) },
            label = { Text("Reply Email / Mailing Address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("foia_email_input"),
        )
        OutlinedTextField(
            value = input.recordsDescription,
            onValueChange = { onInputChange(input.copy(recordsDescription = it)) },
            label = { Text("Specific Agency Records Requested") },
            modifier = Modifier.fillMaxWidth().testTag("foia_records_input"),
        )
        ToolkitToggleRow(
            label = "Include public-interest fee waiver (§ 552(a)(4)(A)(iii))",
            checked = input.requestFeeWaiver,
            testTag = "foia_fee_waiver_switch",
            onCheckedChange = { onInputChange(input.copy(requestFeeWaiver = it)) },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "20-Bus.-Day Deadline",
                value = packet.statutoryDue20BusinessDaysIso,
                accent = brand.emerald,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "Max Extension (+10d)",
                value = packet.extendedDue30BusinessDaysIso,
                accent = brand.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        ToolkitDraftBox(
            title = "FOIA REQUEST LETTER (${input.agency.label.uppercase(Locale.US)})",
            draftText = packet.letterText,
            digestSha256 = packet.digestSha256,
            accentColor = brand.emerald,
            copyTag = "foia_copy_btn",
            shareTag = "foia_share_btn",
            onCopy = onCopy,
            onShare = onShare,
            stageActionLabel = "Open Official ${input.agency.label} FOIA Portal",
            stageActionTag = "foia_open_portal_btn",
            onStageAction = onOpenPortal,
        )
    }
}

@Composable
private fun CivicPetitionTab(
    input: PetitionLetterInput,
    onInputChange: (PetitionLetterInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onOpenRepFinder: () -> Unit,
    onOpenSenate: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val packet = remember(input) { CivicActionEngine.buildPetitionPacket(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "First Amendment Petition & Oversight Letter",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PetitionTopic.entries.forEach { topic ->
                FilterChip(
                    selected = input.topic == topic,
                    onClick = { onInputChange(input.copy(topic = topic)) },
                    label = { Text(topic.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("petition_topic_${topic.name.lowercase(Locale.US)}"),
                )
            }
        }

        OutlinedTextField(
            value = input.recipientOffice,
            onValueChange = { onInputChange(input.copy(recipientOffice = it)) },
            label = { Text("Recipient Representative / Committee") },
            modifier = Modifier.fillMaxWidth().testTag("petition_recipient_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.constituentName,
                onValueChange = { onInputChange(input.copy(constituentName = it)) },
                label = { Text("Your Name") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("petition_name_input"),
            )
            OutlinedTextField(
                value = input.constituentCityState,
                onValueChange = { onInputChange(input.copy(constituentCityState = it)) },
                label = { Text("City, State, ZIP") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("petition_city_input"),
            )
        }
        OutlinedTextField(
            value = input.personalStatement,
            onValueChange = { onInputChange(input.copy(personalStatement = it)) },
            label = { Text("Optional Personal Statement") },
            modifier = Modifier.fillMaxWidth().testTag("petition_statement_input"),
        )

        ToolkitDraftBox(
            title = "CONSTITUENT PETITION DRAFT (U.S. CONST. AMEND. I)",
            draftText = packet.letterText,
            digestSha256 = packet.digestSha256,
            accentColor = brand.violet,
            copyTag = "petition_copy_btn",
            shareTag = "petition_share_btn",
            onCopy = onCopy,
            onShare = onShare,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenRepFinder,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("petition_find_rep_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Find U.S. Rep")
            }
            OutlinedButton(
                onClick = onOpenSenate,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("petition_find_senate_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Contact Senators")
            }
        }
    }
}

@Composable
private fun CivicPublicCommentTab(
    transport: UccHttpTransport,
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var filter by remember { mutableStateOf(FederalRegisterDocFilter.PROPOSED_RULES) }
    var searchTerm by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<FederalRegisterFetchResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "APA Notice-and-Comment Rulemaking (5 U.S.C. § 553)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Live keyless Federal Register API feed showing real Federal Reserve System proposed rules, final rules, and public notices you can formally comment on.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FederalRegisterDocFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = {
                        filter = option
                        result = null
                    },
                    label = { Text(option.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fedreg_filter_${option.name.lowercase(Locale.US)}"),
                )
            }
        }

        OutlinedTextField(
            value = searchTerm,
            onValueChange = { searchTerm = it },
            label = { Text("Optional Keyword (e.g. capital, Reg J, FedNow)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("fedreg_search_input"),
        )

        Button(
            onClick = {
                if (!isLoading) {
                    isLoading = true
                    result = null
                    scope.launch {
                        result = CivicActionEngine.fetchFederalRegisterDocuments(filter, searchTerm, transport)
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("fedreg_fetch_btn"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Checking Federal Register…")
            } else {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Fetch Live Federal Reserve Dockets")
            }
        }

        AnimatedVisibility(visible = result != null) {
            result?.let { res ->
                val accent = if (res.success) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("fedreg_result_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        res.documents.forEach { doc ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(doc.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${doc.docType} · Published ${doc.publicationDate}" +
                                            if (doc.commentsCloseOn.isNotBlank()) " · Comments close ${doc.commentsCloseOn}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                    )
                                    if (doc.docketIds.isNotBlank()) {
                                        Text(
                                            text = "Docket: ${doc.docketIds}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (doc.abstractText.isNotBlank()) {
                                        Text(doc.abstractText.take(220), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (doc.htmlUrl.startsWith("https://")) {
                                            OutlinedButton(
                                                onClick = { onOpenUrl(doc.htmlUrl) },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Text("Read Rule")
                                            }
                                        }
                                        if (doc.commentUrl.startsWith("https://")) {
                                            Button(
                                                onClick = { onOpenUrl(doc.commentUrl) },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Text("Submit Comment")
                                            }
                                        }
                                    }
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
private fun CivicDirectPortalsTab(
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Official Federal Filing, Complaint & Oversight Portals",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        CivicActionEngine.directPortals.forEach { portal ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("civic_portal_${portal.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(portal.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(portal.legalBasis, style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                    Text(portal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = { onOpenUrl(portal.url) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("civic_portal_open_${portal.id}"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Official Portal")
                    }
                }
            }
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareText(context: Context, subject: String, text: String) {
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

private fun openCivicHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
