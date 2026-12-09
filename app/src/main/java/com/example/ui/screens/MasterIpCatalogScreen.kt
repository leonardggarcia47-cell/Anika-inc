package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DualDriveAccountConfigEntity
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.MasterIpCategory
import com.example.data.model.MasterIpIngestionBatchEntity
import com.example.nexus.RawBatchFileItem
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun MasterIpCatalogScreen(
    assets: List<MasterIpAssetRecordEntity>,
    dualDriveConfig: DualDriveAccountConfigEntity?,
    ingestionBatches: List<MasterIpIngestionBatchEntity>,
    onUpdateOwnerValue: (String, Double, Double) -> Unit,
    onRunBatchIntake: (accountSource: String, email: String, category: MasterIpCategory, files: List<RawBatchFileItem>) -> Unit,
    onSyncIpLiquidator: () -> Unit,
    onExportJson: () -> String,
    onNavigateBack: () -> Unit,
    onOpenIpValuation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("7 Divisions", "Dual Drive Intake", "Duplicate & Versions", "IP-Liquidator Bridge")

    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var assetToEdit by remember { mutableStateOf<MasterIpAssetRecordEntity?>(null) }
    var exportDialogJson by remember { mutableStateOf<String?>(null) }

    val totalDeclaredUsd = assets.sumOf { it.ownerDeclaredValueUsd }
    val totalCollateralUsd = assets.sumOf { it.collateralLtvLimitUsd }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("master_ip_catalog_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("catalog_back_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "ANIKA INC — MASTER IP CATALOG",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "7 Intellectual-Property Divisions & Dual Google Drive Register",
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.cyan,
                            )
                        }
                    }
                    Button(
                        onClick = onOpenIpValuation,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.testTag("catalog_open_valuation_btn"),
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("IP Valuation 7.0", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Metrics Bar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, brand.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("TOTAL ASSETS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${assets.size} Records", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                        Column {
                            Text("OWNER-DECLARED VALUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "$%,.0f", totalDeclaredUsd),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = brand.emerald,
                            )
                        }
                        Column {
                            Text("BORROWING BASE (LTV)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "$%,.0f", totalCollateralUsd),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = brand.cyan,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TabRow(selectedTabIndex = selectedTab) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp) },
                            modifier = Modifier.testTag("catalog_tab_$index"),
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when (selectedTab) {
                0 -> MasterDivisionsTab(
                    assets = assets,
                    selectedCategory = selectedCategoryFilter,
                    searchQuery = searchQuery,
                    onSelectCategory = { selectedCategoryFilter = it },
                    onSearchChange = { searchQuery = it },
                    onEditAsset = { assetToEdit = it },
                )
                1 -> DualDriveIntakeTab(
                    dualDriveConfig = dualDriveConfig,
                    assets = assets,
                    ingestionBatches = ingestionBatches,
                    onRunBatchIntake = onRunBatchIntake,
                )
                2 -> DuplicateAndVersionTab(
                    assets = assets,
                )
                3 -> IpLiquidatorBridgeTab(
                    assets = assets,
                    dualDriveConfig = dualDriveConfig,
                    onSyncIpLiquidator = onSyncIpLiquidator,
                    onExportJson = { exportDialogJson = onExportJson() },
                )
            }
        }
    }

    // Owner Declared Value Editor Dialog
    assetToEdit?.let { asset ->
        var declaredValText by remember { mutableStateOf(String.format(Locale.US, "%.0f", asset.ownerDeclaredValueUsd)) }
        var askingPriceText by remember { mutableStateOf(String.format(Locale.US, "%.0f", asset.ownerAskingPriceUsd)) }

        AlertDialog(
            onDismissRequest = { assetToEdit = null },
            title = { Text("Owner-Declared Valuation Authority") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Asset: ${asset.title}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        "Creator attribution: ${asset.creatorAttribution}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Authority Rule: The asset owner sets and controls the declared valuation and asking price. AI estimates never overwrite owner declared values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.amber,
                    )
                    OutlinedTextField(
                        value = declaredValText,
                        onValueChange = { declaredValText = it },
                        label = { Text("Owner-Declared Value (USD)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_owner_value_input"),
                    )
                    OutlinedTextField(
                        value = askingPriceText,
                        onValueChange = { askingPriceText = it },
                        label = { Text("Owner Asking Price (USD)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_owner_asking_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dVal = declaredValText.toDoubleOrNull() ?: asset.ownerDeclaredValueUsd
                        val aVal = askingPriceText.toDoubleOrNull() ?: asset.ownerAskingPriceUsd
                        onUpdateOwnerValue(asset.id, dVal, aVal)
                        assetToEdit = null
                    },
                    modifier = Modifier.testTag("save_owner_value_btn"),
                ) {
                    Text("Save Valuation")
                }
            },
            dismissButton = {
                TextButton(onClick = { assetToEdit = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    // JSON Export Dialog
    exportDialogJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportDialogJson = null },
            title = { Text("IP-LIQUIDATOR Master Export (JSON)") },
            text = {
                Column(modifier = Modifier.height(350.dp)) {
                    Text(
                        "Structured for direct intake into IP-LIQUIDATOR, Collateral Escrow, and Garcia Sounds Registry:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = json,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("export_json_field"),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    )
                }
            },
            confirmButton = {
                Button(onClick = { exportDialogJson = null }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun MasterDivisionsTab(
    assets: List<MasterIpAssetRecordEntity>,
    selectedCategory: String?,
    searchQuery: String,
    onSelectCategory: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onEditAsset: (MasterIpAssetRecordEntity) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val filtered = assets.filter { asset ->
        val matchesCategory = selectedCategory == null || asset.category.equals(selectedCategory, ignoreCase = true)
        val matchesSearch = searchQuery.isBlank() ||
            asset.title.contains(searchQuery, ignoreCase = true) ||
            asset.descriptionAndFunction.contains(searchQuery, ignoreCase = true) ||
            asset.originalFilename.contains(searchQuery, ignoreCase = true) ||
            asset.category.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search songs, tools, cartoons, whitepapers, filenames...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_field"),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${assets.size})") },
                    modifier = Modifier.testTag("category_chip_ALL"),
                )
                MasterIpCategory.values().forEach { cat ->
                    val count = assets.count { it.category == cat.code }
                    FilterChip(
                        selected = selectedCategory == cat.code,
                        onClick = { onSelectCategory(if (selectedCategory == cat.code) null else cat.code) },
                        label = { Text("${cat.displayName} ($count)") },
                        modifier = Modifier.testTag("category_chip_${cat.code}"),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Showing ${filtered.size} of ${assets.size} IP Asset Records",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(filtered, key = { it.id }) { asset ->
            MasterIpAssetCard(
                asset = asset,
                onEdit = { onEditAsset(asset) },
            )
        }
    }
}

@Composable
private fun MasterIpAssetCard(
    asset: MasterIpAssetRecordEntity,
    onEdit: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isAudio = asset.accountSource == "ACCOUNT_1_AUDIO"
    val accountColor = if (isAudio) brand.emerald else brand.cyan
    val accountLabel = if (isAudio) "Account 1: Audio / Music" else "Account 2: Videos, Cartoons & Docs"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("asset_card_${asset.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, brand.cardBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Category Badge & Account Origin
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = MasterIpCategory.fromCode(asset.category).displayName,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(
                    color = accountColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = accountLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accountColor,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title & Subcategory
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${asset.subcategory} · ${asset.creatorAttribution}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_val_${asset.id}"),
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Owner Value", tint = brand.amber)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = asset.descriptionAndFunction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = brand.cardBorder)
            Spacer(modifier = Modifier.height(10.dp))

            // Valuation Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("OWNER-DECLARED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(12.dp))
                    }
                    Text(
                        String.format(Locale.US, "$%,.0f", asset.ownerDeclaredValueUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = brand.emerald,
                    )
                }
                Column {
                    Text("ASKING PRICE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        String.format(Locale.US, "$%,.0f", asset.ownerAskingPriceUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column {
                    Text("AI ADVISORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        String.format(Locale.US, "$%,.0f", asset.aiIndicativeEstimateUsd),
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.cyan,
                    )
                }
                Column {
                    Text("LTV LIMIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        String.format(Locale.US, "$%,.0f", asset.collateralLtvLimitUsd),
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.amber,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // File & Version Provenance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "File: ${asset.originalFilename} (${asset.fileFormat})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "Specs: ${asset.durationOrSize} · Created: ${asset.creationDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                Surface(
                    color = when (asset.duplicateResolution) {
                        "PRESERVED_AS_ALTERNATE_VERSION" -> brand.amber.copy(alpha = 0.15f)
                        "IDENTICAL_BIT_MATCH" -> Color.Red.copy(alpha = 0.15f)
                        else -> brand.emerald.copy(alpha = 0.15f)
                    },
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = when (asset.duplicateResolution) {
                            "PRESERVED_AS_ALTERNATE_VERSION" -> "Alternate Cut / Stem"
                            "IDENTICAL_BIT_MATCH" -> "Exact Match"
                            else -> asset.versionTag
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when (asset.duplicateResolution) {
                            "PRESERVED_AS_ALTERNATE_VERSION" -> brand.amber
                            "IDENTICAL_BIT_MATCH" -> Color.Red
                            else -> brand.emerald
                        },
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun DualDriveIntakeTab(
    dualDriveConfig: DualDriveAccountConfigEntity?,
    assets: List<MasterIpAssetRecordEntity>,
    ingestionBatches: List<MasterIpIngestionBatchEntity>,
    onRunBatchIntake: (accountSource: String, email: String, category: MasterIpCategory, files: List<RawBatchFileItem>) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var simulateAccountChoice by remember { mutableStateOf("ACCOUNT_1_AUDIO") }
    var intakeStatusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Dual Google Drive Account Ingestion Engine",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Combines both user accounts into one master catalog without losing original file ownership, provenance, or version history.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Account 1 Card (Audio)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = brand.emerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Email / Drive Account 1: Audio & Music",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = dualDriveConfig?.account1Email ?: "leonardggarcia47@gmail.com",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.emerald,
                                )
                            }
                        }
                        Surface(
                            color = brand.emerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "${assets.count { it.accountSource == "ACCOUNT_1_AUDIO" }} Assets",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.emerald,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tracks individual songs, recordings, beats, instrumentals, vocals, lyrics, alternate cuts, stems, and 432Hz master recordings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Account 2 Card (Videos, Cartoons, Docs)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = brand.cyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Email / Drive Account 2: Videos, Cartoons & Docs",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = dualDriveConfig?.account2Email ?: "anika.creative.drive@gmail.com",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.cyan,
                                )
                            }
                        }
                        Surface(
                            color = brand.cyan.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "${assets.count { it.accountSource == "ACCOUNT_2_VIDEO_DOCS" }} Assets",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.cyan,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tracks cartoons (The Purple Monster Chronicles), scripts, movie studio productions, social videos, software platforms, and whitepapers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Batch Ingestion Action Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Batch Intake & Duplicate Detection Simulator",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select account source and execute batch import. The system will detect canonical base titles, preserve alternate cuts without overwriting, and generate IP-Liquidator records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = simulateAccountChoice == "ACCOUNT_1_AUDIO",
                            onClick = { simulateAccountChoice = "ACCOUNT_1_AUDIO" },
                            label = { Text("Account 1 (Audio)") },
                        )
                        FilterChip(
                            selected = simulateAccountChoice == "ACCOUNT_2_VIDEO_DOCS",
                            onClick = { simulateAccountChoice = "ACCOUNT_2_VIDEO_DOCS" },
                            label = { Text("Account 2 (Video/Docs)") },
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (simulateAccountChoice == "ACCOUNT_1_AUDIO") {
                                val demoAudioFiles = listOf(
                                    RawBatchFileItem(
                                        filename = "100_Bars_Acapella_Stem.wav",
                                        fileFormat = "WAV 24-bit 48kHz",
                                        durationOrSize = "3m 42s / 41.2 MB",
                                        creationDate = "2026-12-07",
                                        declaredValueUsd = 350_000.0,
                                        subcategory = "Vocal Stem",
                                        description = "Isolated rap vocal cadence and gang backing vocals",
                                    ),
                                    RawBatchFileItem(
                                        filename = "Black_Ice_Instrumental_Beat.wav",
                                        fileFormat = "WAV 24-bit 48kHz",
                                        durationOrSize = "3m 15s / 36.8 MB",
                                        creationDate = "2026-12-07",
                                        declaredValueUsd = 400_000.0,
                                        subcategory = "Instrumental Beat",
                                        description = "Heavy 808 sub-bass trap beat and percussion stems",
                                    ),
                                )
                                onRunBatchIntake("ACCOUNT_1_AUDIO", dualDriveConfig?.account1Email ?: "leonardggarcia47@gmail.com", MasterIpCategory.MUSIC_AUDIO, demoAudioFiles)
                                intakeStatusMessage = "Ingested 2 audio assets. Duplicate detection preserved alternate cut under cluster."
                            } else {
                                val demoVideoFiles = listOf(
                                    RawBatchFileItem(
                                        filename = "The_Purple_Monster_Chronicles_Ep02.mp4",
                                        fileFormat = "ProRes 422 4K",
                                        durationOrSize = "22m 30s / 4.1 GB",
                                        creationDate = "2026-12-07",
                                        declaredValueUsd = 1_500_000.0,
                                        subcategory = "Cartoon Episode Master",
                                        description = "Episode 2 full master render and sound track mix",
                                    ),
                                )
                                onRunBatchIntake("ACCOUNT_2_VIDEO_DOCS", dualDriveConfig?.account2Email ?: "anika.creative.drive@gmail.com", MasterIpCategory.ANIMATION_FILM, demoVideoFiles)
                                intakeStatusMessage = "Ingested 1 cartoon episode master into Account 2 registry."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_batch_intake_btn"),
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ingest Folder Batch with Version Preservation")
                    }

                    intakeStatusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                    }
                }
            }
        }

        // Recent Ingestion Batches
        item {
            Text(
                text = "Recent Intake Batches (${ingestionBatches.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }

        items(ingestionBatches, key = { it.id }) { batch ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, brand.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(batch.batchTitle, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Account: ${batch.targetAccountSource} · Items: ${batch.totalItems} · Versions Preserved: ${batch.versionsPreserved}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        String.format(Locale.US, "$%,.0f", batch.totalOwnerValueUsd),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = brand.emerald,
                    )
                }
            }
        }
    }
}

@Composable
private fun DuplicateAndVersionTab(
    assets: List<MasterIpAssetRecordEntity>,
) {
    val brand = LocalAnikaBrandColors.current
    val clusters = assets.groupBy { it.canonicalClusterId }
    val multiVersionClusters = clusters.filter { it.value.size > 1 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Duplicate Detection & Version Preservation Matrix",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Ensures different cuts, stems, vocals, instrumentals, and versions are never merged or deleted, while exact duplicates are flagged.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL CLUSTERS", style = MaterialTheme.typography.labelSmall)
                        Text("${clusters.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MULTI-VERSION WORKS", style = MaterialTheme.typography.labelSmall)
                        Text("${multiVersionClusters.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = brand.amber)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PRESERVED VERSIONS", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${assets.count { it.duplicateResolution == "PRESERVED_AS_ALTERNATE_VERSION" }}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = brand.emerald,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Preserved Version Clusters",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }

        items(multiVersionClusters.entries.toList(), key = { it.key }) { (clusterId, clusterAssets) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Canonical Cluster: $clusterId",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = brand.amber,
                        )
                        Surface(
                            color = brand.amber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "${clusterAssets.size} Preserved Versions",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.amber,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    clusterAssets.forEachIndexed { index, asset ->
                        if (index > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = brand.cardBorder)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Version: ${asset.versionTag} · File: ${asset.originalFilename}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    String.format(Locale.US, "$%,.0f", asset.ownerDeclaredValueUsd),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = brand.emerald,
                                )
                                Text(
                                    asset.accountSource.replace("ACCOUNT_", "Acc "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IpLiquidatorBridgeTab(
    assets: List<MasterIpAssetRecordEntity>,
    dualDriveConfig: DualDriveAccountConfigEntity?,
    onSyncIpLiquidator: () -> Unit,
    onExportJson: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var syncDoneMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("master_ip_export_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "IP-LIQUIDATOR Bridge & Master Export",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Turn the 7-division master catalog into active IP-LIQUIDATOR collateral records with live synchronization to Room and Base mainnet contracts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Sync, contentDescription = null, tint = brand.emerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Live Sync to IP Valuation & Collateral Ledger",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Synchronizes all ${assets.size} master IP assets directly into the IP Valuation Engine (IpValuationAssetEntity) and Collateral Lending Panel without data loss.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSyncIpLiquidator()
                            syncDoneMessage = "Successfully synchronized ${assets.size} records to IP-LIQUIDATOR and IP Valuation 7.0!"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_ip_liquidator_btn"),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync All Assets to IP-LIQUIDATOR Engine")
                    }
                    syncDoneMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = brand.cyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Master Catalog Format (JSON / CSV)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Generates the complete import package structured for IP-LIQUIDATOR intake, preserving creator attribution, owner declared valuations, original filenames, and cluster linkages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onExportJson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_json_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View & Export IP-LIQUIDATOR JSON")
                    }
                }
            }
        }
    }
}
