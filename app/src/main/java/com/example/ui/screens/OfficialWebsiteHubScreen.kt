package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ucc.ChannelAuthBadge
import com.example.ucc.ChannelProbeResult
import com.example.ucc.MasterChannelCategory
import com.example.ucc.OfficialConnectionProbeRunner
import com.example.ucc.OfficialSiteAndConnectionHubEngine
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.ProbeStatus
import com.example.ucc.UccHttpTransport
import com.example.ucc.UnifiedConnectionChannel
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

enum class OfficialHubTab(val label: String, val tag: String) {
    WEBSITE("Website", "owh_tab_website"),
    CONNECTIONS("Connections", "owh_tab_connections"),
    LIVE_PROBE("Live Probe", "owh_tab_probe"),
    PUBLISH("Publish", "owh_tab_publish"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialWebsiteHubScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRoute: (String) -> Unit = {},
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
    showWebViewPreview: Boolean = true,
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val probeRunner = remember(transport) { OfficialConnectionProbeRunner(transport) }

    val probeResults by probeRunner.results.collectAsState()
    val isProbing by probeRunner.isProbing.collectAsState()

    var activeTab by remember { mutableStateOf(OfficialHubTab.WEBSITE) }
    var selectedCategory by remember { mutableStateOf(MasterChannelCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var fullscreenOpen by remember { mutableStateOf(false) }

    val bundle = remember(probeResults) {
        OfficialSiteAndConnectionHubEngine.buildUnifiedOfficialWebsiteHtml(
            probeResults = probeResults,
        )
    }

    val filteredChannels = remember(selectedCategory, searchQuery) {
        OfficialSiteAndConnectionHubEngine.filterChannels(selectedCategory, searchQuery)
    }

    val probeableChannels = remember { OfficialSiteAndConnectionHubEngine.probeableChannels() }
    val livePassCount = remember(probeResults) { probeResults.values.count { it.status == ProbeStatus.PASS } }
    val liveErrorCount = remember(probeResults) { probeResults.values.count { it.status == ProbeStatus.ERROR } }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bundle.indexHtml.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved index.html (${bundle.indexHtml.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bundle.channelsJson.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved channels.json (${bundle.channelsJson.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("official_website_hub_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Official Website & Channels",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${OfficialSiteAndConnectionHubEngine.masterChannels.size} Verified Links · ${probeableChannels.size} Zero-Key APIs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("owh_back_btn"),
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
                    .testTag("owh_content_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "owh_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.amberContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = OfficialSiteAndConnectionHubEngine.INDEPENDENCE_DISCLAIMER,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                item(key = "owh_tab_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OfficialHubTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                OfficialHubTab.WEBSITE -> Icons.Filled.Language
                                OfficialHubTab.CONNECTIONS -> Icons.Filled.Hub
                                OfficialHubTab.LIVE_PROBE -> Icons.Filled.NetworkCheck
                                OfficialHubTab.PUBLISH -> Icons.Filled.CloudUpload
                            }
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                    selectedLeadingIconColor = brand.cyan,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "owh_status_banner") {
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
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                when (activeTab) {
                    OfficialHubTab.WEBSITE -> {
                        item(key = "owh_website_hero") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "STATIC HTML5 · ZERO JS · SHA-256 DIGEST",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = brand.emerald,
                                            )
                                        }
                                        IconButton(
                                            onClick = { fullscreenOpen = true },
                                            modifier = Modifier.testTag("owh_fullscreen_btn"),
                                        ) {
                                            Icon(Icons.Filled.Fullscreen, contentDescription = "Open fullscreen website preview", tint = brand.cyan)
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile(label = "CHANNELS", value = "${OfficialSiteAndConnectionHubEngine.masterChannels.size}", accent = brand.cyan, modifier = Modifier.weight(1f))
                                        ToolkitMetricTile(label = "LIVE APIS", value = "${probeableChannels.size}", accent = brand.emerald, modifier = Modifier.weight(1f))
                                        ToolkitMetricTile(label = "PROBED OK", value = "$livePassCount", accent = brand.amber, modifier = Modifier.weight(1f))
                                    }

                                    Text(
                                        text = "Digest: ${bundle.htmlSha256.take(32)}… (${bundle.indexHtml.length} bytes)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(310.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.background),
                                    ) {
                                        if (LocalInspectionMode.current || !showWebViewPreview) {
                                            Text(
                                                text = "Official Website Preview Ready (${bundle.indexHtml.length} bytes)",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .padding(16.dp),
                                            )
                                        } else {
                                            OfficialSiteWebView(
                                                html = bundle.indexHtml,
                                                onOpenExternalUrl = { url -> openOwhHttps(context, url) },
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .testTag("owh_webview"),
                                            )
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { saveHtmlLauncher.launch("index.html") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("owh_save_html_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save index.html")
                                        }
                                        OutlinedButton(
                                            onClick = { saveJsonLauncher.launch("channels.json") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("owh_save_json_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("channels.json")
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                shareOwhText(context, "Anika Inc Official Website HTML", bundle.indexHtml)
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("owh_share_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share HTML")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyOwhText(context, "Website SHA-256 Digest", bundle.htmlSha256)
                                                statusBanner = "Copied website SHA-256 digest."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("owh_copy_digest_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Hash")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OfficialHubTab.CONNECTIONS -> {
                        item(key = "owh_conn_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Search all official channels & APIs") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("owh_search_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MasterChannelCategory.entries.forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag(cat.tag),
                                        )
                                    }
                                }
                            }
                        }

                        items(items = filteredChannels, key = { it.id }) { channel ->
                            ConnectionChannelCard(
                                channel = channel,
                                probe = probeResults[channel.id],
                                onOpenPortal = { openOwhHttps(context, channel.portalUrl) },
                                onCopyUrl = {
                                    copyOwhText(context, channel.name, channel.apiEndpointUrl ?: channel.portalUrl)
                                    statusBanner = "Copied ${channel.name} endpoint."
                                },
                                onOpenInApp = channel.inAppRoute?.let { route -> { onOpenRoute(route) } },
                            )
                        }
                    }

                    OfficialHubTab.LIVE_PROBE -> {
                        item(key = "owh_probe_controls") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Live Zero-Key Public Channel Diagnostics",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Probes official U.S. Treasury, Federal Reserve, FRED, Federal Register, eCFR Title 12, FDIC BankFind, USAspending.gov, CFPB Complaints, GLEIF LEI, SEC EDGAR, and Colorado SOS directly from this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile(label = "ENDPOINTS", value = "${probeableChannels.size}", accent = brand.cyan, modifier = Modifier.weight(1f))
                                        ToolkitMetricTile(label = "LIVE OK", value = "$livePassCount", accent = brand.emerald, modifier = Modifier.weight(1f))
                                        ToolkitMetricTile(label = "ERRORS", value = "$liveErrorCount", accent = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                                    }
                                    Button(
                                        onClick = {
                                            if (!isProbing) {
                                                scope.launch { probeRunner.probeAll() }
                                            }
                                        },
                                        enabled = !isProbing,
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("owh_probe_all_btn"),
                                    ) {
                                        if (isProbing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Probing Official Endpoints…")
                                        } else {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Test All ${probeableChannels.size} Zero-Key Channels")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenRoute("constitutional_audit_log") },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("owh_open_audit_log_btn"),
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Constitutional Audit Log Viewer")
                                    }
                                }
                            }
                        }

                        items(items = probeableChannels, key = { "probe_${it.id}" }) { ch ->
                            val result = probeResults[ch.id]
                            ProbeStatusRowCard(
                                channel = ch,
                                result = result,
                                isBusy = isProbing,
                                onProbeOne = {
                                    scope.launch { probeRunner.probeSingle(ch) }
                                },
                                onOpenPortal = { openOwhHttps(context, ch.portalUrl) },
                            )
                        }
                    }

                    OfficialHubTab.PUBLISH -> {
                        item(key = "owh_publish_manifest") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Publish Outside the App (Free Static Hosts)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "The complete static website package is also committed under `public/website/` (`index.html`, `channels.json`, `sitemap.xml`, `robots.txt`).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                copyOwhText(context, "channels.json", bundle.channelsJson)
                                                statusBanner = "Copied channels.json manifest."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("owh_copy_json_btn"),
                                        ) {
                                            Text("Copy JSON")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyOwhText(context, "sitemap.xml", bundle.sitemapXml)
                                                statusBanner = "Copied sitemap.xml."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Text("Copy Sitemap")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            copyOwhText(context, "robots.txt", bundle.robotsTxt)
                                            statusBanner = "Copied robots.txt."
                                        },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                    ) {
                                        Text("Copy robots.txt")
                                    }
                                }
                            }
                        }

                        items(items = OfficialSiteAndConnectionHubEngine.hostingOptions, key = { it.id }) { opt ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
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
                                        Text(opt.provider, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(opt.costLabel, style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                                    }
                                    opt.steps.forEachIndexed { idx, step ->
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { openOwhHttps(context, opt.portalUrl) },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open ${opt.provider}")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "owh_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (fullscreenOpen) {
        Dialog(
            onDismissRequest = { fullscreenOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Anika Inc — Official Website", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { fullscreenOpen = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close fullscreen preview")
                        }
                    }
                    OfficialSiteWebView(
                        html = bundle.indexHtml,
                        onOpenExternalUrl = { url -> openOwhHttps(context, url) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionChannelCard(
    channel: UnifiedConnectionChannel,
    probe: ChannelProbeResult?,
    onOpenPortal: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenInApp: (() -> Unit)?,
) {
    val brand = LocalAnikaBrandColors.current
    val badgeColor = when (channel.authBadge) {
        ChannelAuthBadge.ZERO_KEY_LIVE -> brand.emerald
        ChannelAuthBadge.USER_AGENT_REQ -> brand.cyan
        ChannelAuthBadge.API_KEY_REQ -> brand.amber
        ChannelAuthBadge.OFFICIAL_PORTAL -> brand.violet
        ChannelAuthBadge.PUBLIC_SOCIAL -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("owh_channel_${channel.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.16f)) {
                    Text(
                        text = channel.authBadge.label,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                    )
                }
            }
            Text(channel.authorityOrOwner, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(channel.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!channel.apiEndpointUrl.isNullOrBlank()) {
                Text(
                    text = "API: ${channel.apiEndpointUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }
            if (!channel.requiredHeaderNote.isNullOrBlank()) {
                Text(
                    text = channel.requiredHeaderNote,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.amber,
                )
            }
            if (probe != null) {
                Text(
                    text = "[${probe.status.label} HTTP ${probe.httpStatusCode} · ${probe.latencyMs}ms] ${probe.preview}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (probe.status == ProbeStatus.PASS) brand.emerald else MaterialTheme.colorScheme.error,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenPortal,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
                OutlinedButton(
                    onClick = onCopyUrl,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
                if (onOpenInApp != null) {
                    OutlinedButton(
                        onClick = onOpenInApp,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("In-App")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProbeStatusRowCard(
    channel: UnifiedConnectionChannel,
    result: ChannelProbeResult?,
    isBusy: Boolean,
    onProbeOne: () -> Unit,
    onOpenPortal: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (accent, icon) = when (result?.status) {
        ProbeStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        ProbeStatus.WARN -> brand.amber to Icons.Filled.WarningAmber
        ProbeStatus.ERROR -> MaterialTheme.colorScheme.error to Icons.Filled.ErrorOutline
        else -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Filled.NetworkCheck
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("owh_probe_row_${channel.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(channel.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = result?.let { "${it.status.label} · ${it.latencyMs}ms" } ?: "IDLE",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Text(
                text = result?.preview ?: channel.apiEndpointUrl.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onProbeOne,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Ping")
                }
                OutlinedButton(
                    onClick = onOpenPortal,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Portal")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfficialSiteWebView(
    html: String,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val url = request?.url?.toString() ?: return false
                        if (url.startsWith("https://") || url.startsWith("mailto:")) {
                            onOpenExternalUrl(url)
                            return true
                        }
                        return false
                    }
                }
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(
                    "https://anika-inc.local/",
                    html,
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
        modifier = modifier,
    )
}

private fun copyOwhText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareOwhText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}

private fun openOwhHttps(context: Context, url: String) {
    if (!url.startsWith("https://") && !url.startsWith("mailto:")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
