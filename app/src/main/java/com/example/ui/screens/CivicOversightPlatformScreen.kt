package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.ucc.AnchorPulseResult
import com.example.ucc.CivicOversightPlatformEngine
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.PlatformSearchDomain
import com.example.ucc.PlatformTab
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicOversightPlatformScreen(
    onNavigateBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(PlatformTab.COMMAND) }
    var searchDomain by remember { mutableStateOf(PlatformSearchDomain.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var isPulsing by remember { mutableStateOf(false) }
    var pulseResults by remember { mutableStateOf<List<AnchorPulseResult>>(emptyList()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val searchHits = remember(searchDomain, searchQuery) {
        CivicOversightPlatformEngine.searchAll(searchDomain, searchQuery)
    }

    val snapshot = remember(pulseResults) {
        CivicOversightPlatformEngine.exportPlatformSnapshot(pulseResults)
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(snapshot.jsonManifest.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved anika-platform-index.json (${snapshot.jsonManifest.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(snapshot.htmlDossier.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved anika-platform.html (${snapshot.htmlDossier.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("civic_oversight_platform_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Anika Oversight Platform",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${CivicOversightPlatformEngine.platformModules.size} Modules · ${snapshot.totalIndexedRecords} Indexed Records",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("plat_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val contentMaxWidth = if (maxWidth >= 840.dp) 980.dp else maxWidth

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = contentMaxWidth)
                    .align(Alignment.TopCenter)
                    .testTag("plat_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "plat_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("plat_constitutional_basis"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "CONSTITUTIONAL AUTHORITY OF THE PEOPLE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = CivicOversightPlatformEngine.PLATFORM_DISCLAIMER,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                item(key = "plat_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlatformTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                PlatformTab.COMMAND -> Icons.Filled.Dashboard
                                PlatformTab.SEARCH -> Icons.Filled.Search
                                PlatformTab.LAW_LIBRARY -> Icons.AutoMirrored.Filled.MenuBook
                                PlatformTab.EXPORT -> Icons.Filled.Download
                            }
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                    selectedLeadingIconColor = brand.cyan,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "plat_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.cyanContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                when (activeTab) {
                    PlatformTab.COMMAND -> {
                        item(key = "plat_hero") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Unified Accountability & Transparency Hub", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile("MODULES", "${CivicOversightPlatformEngine.platformModules.size}", brand.cyan, Modifier.weight(1f))
                                        ToolkitMetricTile("RECORDS", "${snapshot.totalIndexedRecords}", brand.emerald, Modifier.weight(1f))
                                        ToolkitMetricTile("STATUTES", "${CivicOversightPlatformEngine.statutoryCorpus.size}", brand.violet, Modifier.weight(1f))
                                    }
                                    Button(
                                        onClick = {
                                            if (!isPulsing) {
                                                scope.launch {
                                                    isPulsing = true
                                                    pulseResults = CivicOversightPlatformEngine.runCrossPlatformPulse(transport)
                                                    isPulsing = false
                                                }
                                            }
                                        },
                                        enabled = !isPulsing,
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("plat_pulse_btn"),
                                    ) {
                                        if (isPulsing) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Checking 4 Anchor Federal APIs…")
                                        } else {
                                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Run 4-Pillar Live Anchor Pulse")
                                        }
                                    }
                                    if (pulseResults.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            pulseResults.forEach { p ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Icon(
                                                            imageVector = if (p.healthy) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                                            contentDescription = null,
                                                            tint = if (p.healthy) brand.emerald else MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(p.pillar, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    }
                                                    Text(
                                                        text = "${p.note} · ${p.latencyMs}ms",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = if (p.healthy) brand.emerald else MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(items = CivicOversightPlatformEngine.platformModules, key = { it.id }) { mod ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("plat_mod_${mod.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(shape = RoundedCornerShape(6.dp), color = brand.cyanContainer) {
                                            Text(mod.badge, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                        }
                                    }
                                    Text(mod.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(mod.statutesSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Feeds: ${mod.apiCountLabel}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
                                    OutlinedButton(
                                        onClick = { onOpenRoute(mod.route) },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("plat_open_${mod.id}"),
                                    ) {
                                        Text("Open Module")
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    PlatformTab.SEARCH -> {
                        item(key = "plat_search_box") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Search statutes, controls, APIs, banks, hotlines…") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("plat_search_input"),
                                )
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PlatformSearchDomain.entries.forEach { dom ->
                                        FilterChip(
                                            selected = searchDomain == dom,
                                            onClick = { searchDomain = dom },
                                            label = { Text(dom.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag(dom.tag),
                                        )
                                    }
                                }
                                Text(
                                    text = "${searchHits.size} matching record(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        items(items = searchHits.take(40), key = { it.id }) { hit ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth().testTag("plat_hit_${hit.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(hit.domain.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                    Text(hit.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(hit.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(hit.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        hit.targetRoute?.let { r ->
                                            OutlinedButton(
                                                onClick = { onOpenRoute(r) },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Text("Open In-App")
                                            }
                                        }
                                        hit.externalUrl?.let { url ->
                                            OutlinedButton(
                                                onClick = { openPlatHttps(context, url) },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Official Site")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlatformTab.LAW_LIBRARY -> {
                        items(items = CivicOversightPlatformEngine.statutoryCorpus, key = { it.id }) { law ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("plat_law_${law.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(law.domain.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.violet)
                                    Text(law.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${law.citation} · ${law.enforcementAgency}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(law.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedButton(
                                        onClick = { onOpenRoute(law.targetRoute) },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                    ) {
                                        Text("Launch Governing Tool")
                                    }
                                }
                            }
                        }
                    }

                    PlatformTab.EXPORT -> {
                        item(key = "plat_export_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Master Platform Snapshot & Public Hosting Archive", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Exports the entire unified platform index (modules, ${snapshot.totalIndexedRecords} records, ${CivicOversightPlatformEngine.statutoryCorpus.size} statutes, hotlines, and optional live pulse status) as machine-readable JSON or a zero-JS static HTML5 dossier.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "SHA-256: ${snapshot.sha256Digest.take(40)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = brand.emerald,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { saveJsonLauncher.launch("anika-platform-index.json") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("plat_save_json_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save JSON")
                                        }
                                        OutlinedButton(
                                            onClick = { saveHtmlLauncher.launch("anika-platform.html") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("plat_save_html_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save HTML")
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                copyPlatText(context, "Platform SHA-256 Digest", snapshot.sha256Digest)
                                                statusBanner = "Copied master platform SHA-256 digest."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("plat_copy_hash_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Hash")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                sharePlatText(context, CivicOversightPlatformEngine.PLATFORM_NAME, snapshot.jsonManifest)
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("plat_share_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share JSON")
                                        }
                                    }
                                    Text(
                                        text = "Companion static web files live under `public/website/` (`index.html`, `channels.json`, `platform-index.json`, `sitemap.xml`, `robots.txt`).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "plat_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun copyPlatText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlatText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}

private fun openPlatHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
