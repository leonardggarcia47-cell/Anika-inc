package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.webtools.BuiltWebsiteArtifact
import com.example.webtools.WebsiteBuilderEngine
import com.example.webtools.WebsiteCustomSection
import com.example.webtools.WebsiteProjectInput
import com.example.webtools.WebsiteTemplateKind

data class WebsiteBuilderUiState(
    val template: WebsiteTemplateKind = WebsiteTemplateKind.BASE_IP_SHOWCASE,
    val siteTitle: String = "Anika Inc. Base IP & Royalty Portal",
    val tagline: String = WebsiteTemplateKind.BASE_IP_SHOWCASE.defaultTagline,
    val accentHex: String = WebsiteTemplateKind.BASE_IP_SHOWCASE.defaultAccentHex,
    val darkTheme: Boolean = true,
    val ctaLabel: String = WebsiteTemplateKind.BASE_IP_SHOWCASE.defaultCtaLabel,
    val ctaUrl: String = "https://basescan.org/",
    val contactEmail: String = "rights@anikainc.example",
    val linkedBaseContract: String = "",
    val linkedPermissionId: String = "",
    val royaltySummary: String = "10.00% ERC-2981",
    val sections: List<WebsiteCustomSection> = WebsiteBuilderEngine.defaultSections(WebsiteTemplateKind.BASE_IP_SHOWCASE),
    val newSectionHeading: String = "",
    val newSectionBody: String = "",
    val latestArtifact: BuiltWebsiteArtifact? = null,
    val savedSites: List<BuiltWebsiteArtifact> = emptyList(),
)

fun createInitialWebsiteBuilderState(context: Context): WebsiteBuilderUiState {
    val saved = WebsiteBuilderEngine.loadSavedWebsites(context)
    return WebsiteBuilderUiState(
        latestArtifact = saved.firstOrNull(),
        savedSites = saved,
    )
}

fun LazyListScope.websiteBuilderItems(
    state: WebsiteBuilderUiState,
    onStateChange: (WebsiteBuilderUiState) -> Unit,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    item(key = "wb_header_card") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = "Standalone responsive website builder",
                        tint = brand.cyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Standalone Website Builder (Zero-JS Responsive HTML5)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = "Build XSS-escaped, mobile-ready HTML5 websites linked to your Base 8453 contracts, ERC-2981 royalties, and written permissions — plus privacy.html, PWA manifest.json, and sitemap.xml.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "wb_form_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Template", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WebsiteTemplateKind.entries.forEach { tpl ->
                        FilterChip(
                            selected = state.template == tpl,
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        template = tpl,
                                        tagline = tpl.defaultTagline,
                                        accentHex = tpl.defaultAccentHex,
                                        ctaLabel = tpl.defaultCtaLabel,
                                        sections = WebsiteBuilderEngine.defaultSections(tpl),
                                    ),
                                )
                            },
                            label = { Text(tpl.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chip_wb_tpl_${tpl.name.lowercase()}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (state.darkTheme) "Palette: Dark Mode" else "Palette: Light Mode",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Switch(
                        checked = state.darkTheme,
                        onCheckedChange = { onStateChange(state.copy(darkTheme = it)) },
                    )
                }
                OutlinedTextField(
                    value = state.siteTitle,
                    onValueChange = { onStateChange(state.copy(siteTitle = it)) },
                    label = { Text("Website Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_wb_title"),
                )
                OutlinedTextField(
                    value = state.tagline,
                    onValueChange = { onStateChange(state.copy(tagline = it)) },
                    label = { Text("Tagline / Meta Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.accentHex,
                        onValueChange = { onStateChange(state.copy(accentHex = it.take(7))) },
                        label = { Text("Accent #HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                    OutlinedTextField(
                        value = state.ctaLabel,
                        onValueChange = { onStateChange(state.copy(ctaLabel = it)) },
                        label = { Text("CTA Button Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                }
                OutlinedTextField(
                    value = state.ctaUrl,
                    onValueChange = { onStateChange(state.copy(ctaUrl = it)) },
                    label = { Text("Primary CTA URL (https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.contactEmail,
                    onValueChange = { onStateChange(state.copy(contactEmail = it)) },
                    label = { Text("Contact Email (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.linkedBaseContract,
                    onValueChange = { onStateChange(state.copy(linkedBaseContract = it)) },
                    label = { Text("Linked Base 8453 Contract Address (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_wb_base_contract"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.linkedPermissionId,
                        onValueChange = { onStateChange(state.copy(linkedPermissionId = it)) },
                        label = { Text("Permission ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.royaltySummary,
                        onValueChange = { onStateChange(state.copy(royaltySummary = it)) },
                        label = { Text("Royalty Summary") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = "Content Sections (${state.sections.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = brand.cyan,
                )
                state.sections.forEachIndexed { idx, sec ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sec.heading, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(sec.body, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                            if (state.sections.size > 1) {
                                IconButton(onClick = {
                                    onStateChange(state.copy(sections = state.sections.filterIndexed { i, _ -> i != idx }))
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove section ${sec.heading}", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = state.newSectionHeading,
                    onValueChange = { onStateChange(state.copy(newSectionHeading = it)) },
                    label = { Text("New Section Heading") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.newSectionBody,
                    onValueChange = { onStateChange(state.copy(newSectionBody = it)) },
                    label = { Text("New Section Body Copy") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        if (state.newSectionHeading.isNotBlank() || state.newSectionBody.isNotBlank()) {
                            val sec = WebsiteCustomSection(
                                heading = state.newSectionHeading.trim().ifBlank { "Details" },
                                body = state.newSectionBody.trim(),
                            )
                            onStateChange(
                                state.copy(
                                    sections = state.sections + sec,
                                    newSectionHeading = "",
                                    newSectionBody = "",
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Add Page Section", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }

    item(key = "wb_build_btn") {
        val context = LocalContext.current
        Button(
            onClick = {
                val artifact = WebsiteBuilderEngine.buildWebsite(
                    context = context,
                    input = WebsiteProjectInput(
                        template = state.template,
                        siteTitle = state.siteTitle,
                        tagline = state.tagline,
                        accentHex = state.accentHex,
                        darkTheme = state.darkTheme,
                        ctaLabel = state.ctaLabel,
                        ctaUrl = state.ctaUrl,
                        contactEmail = state.contactEmail,
                        linkedBaseContract = state.linkedBaseContract,
                        linkedPermissionId = state.linkedPermissionId,
                        royaltySummary = state.royaltySummary,
                        sections = state.sections,
                    ),
                )
                val refreshed = WebsiteBuilderEngine.loadSavedWebsites(context)
                onStateChange(state.copy(latestArtifact = artifact, savedSites = refreshed))
                onBanner("Built ${artifact.fileName} (Quality ${artifact.qualityScore}%) + privacy.html, manifest.json & sitemap.xml.")
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("btn_wb_build"),
        ) {
            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Build Responsive Website Bundle", modifier = Modifier.padding(start = 6.dp))
        }
    }

    state.latestArtifact?.let { artifact ->
        item(key = "wb_artifact_card") {
            val context = LocalContext.current
            val brand = LocalAnikaBrandColors.current
            val saveHtmlLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/html"),
            ) { uri ->
                if (uri != null) {
                    val ok = runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(artifact.htmlContent.toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                    onBanner(if (ok) "Saved ${artifact.fileName} via Storage Access Framework." else "Could not write HTML file.")
                }
            }
            val savePrivacyLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/html"),
            ) { uri ->
                if (uri != null) {
                    val ok = runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(artifact.privacyHtmlContent.toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                    onBanner(if (ok) "Saved privacy.html via Storage Access Framework." else "Could not write privacy.html.")
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_wb_artifact"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${artifact.siteTitle} · Quality ${artifact.qualityScore}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = brand.emerald,
                    )
                    Text(
                        text = "${artifact.fileName} · ID ${artifact.siteId}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    artifact.qualityChecks.forEach { check ->
                        Text(check, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { saveHtmlLauncher.launch(artifact.fileName) }
                                    .onFailure { onBanner("Document picker unavailable.") }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_wb_save_html"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Save HTML", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { savePrivacyLauncher.launch("privacy.html") }
                                    .onFailure { onBanner("Document picker unavailable.") }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Privacy HTML", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onCopyText("manifest.json", artifact.manifestJson)
                                onBanner("Copied PWA manifest.json.")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Manifest", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                onCopyText("sitemap.xml", artifact.sitemapXml)
                                onBanner("Copied sitemap.xml.")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Sitemap", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onCopyText(artifact.fileName, artifact.htmlContent)
                                onBanner("Copied full HTML5 source (${artifact.htmlContent.length} chars).")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Copy HTML", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${artifact.siteTitle} (${artifact.fileName})")
                                    putExtra(Intent.EXTRA_TEXT, artifact.htmlContent)
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, "Share ${artifact.fileName}")) }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Share", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Text(
                        text = "SHA-256: ${artifact.contentSha256}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = artifact.htmlContent.take(1000),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                            ),
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }
    }

    if (state.savedSites.isNotEmpty()) {
        item(key = "wb_saved_header") {
            Text(
                text = "Saved Websites (${state.savedSites.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
        items(state.savedSites, key = { "wb_saved_${it.siteId}" }) { site ->
            SavedWebsiteRow(
                artifact = site,
                onSelect = { onStateChange(state.copy(latestArtifact = site)) },
                onCopy = {
                    onCopyText(site.fileName, site.htmlContent)
                    onBanner("Copied ${site.fileName}.")
                },
            )
        }
    }
}

@Composable
private fun SavedWebsiteRow(
    artifact: BuiltWebsiteArtifact,
    onSelect: () -> Unit,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${artifact.siteTitle} (${artifact.qualityScore}%)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = "${artifact.fileName} · ${artifact.template.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                )
            }
            Row {
                OutlinedButton(onClick = onSelect, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text("View")
                }
                IconButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${artifact.fileName}", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
