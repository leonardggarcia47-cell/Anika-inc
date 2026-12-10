package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.VisualWorldFilter
import com.example.data.model.VisualWorldGridLayoutMode
import com.example.data.model.VisualWorldsUiState
import com.example.data.model.WorldMediaType
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.ui.util.CoilImageLoaderFactory

@Composable
fun AnimatedVisualWorldsGridSection(
    state: VisualWorldsUiState,
    onSelectFilter: (VisualWorldFilter) -> Unit,
    onSelectLayoutMode: (VisualWorldGridLayoutMode) -> Unit,
    onSelectWorld: (AnimatedVisualWorld?) -> Unit,
    onTogglePlay: () -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onTuneFrequency: (String?) -> Unit,
    onSyncCdn: () -> Unit,
    onAddCustomAsset: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showFrequencyTuner by remember { mutableStateOf(false) }
    var showCdnManager by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("animated_visual_worlds_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Immersive Lore & Kinetic Canvas Component
        AnikaImmersiveLoreCanvasCard()

        // Section Header
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANIMATED VISUAL WORLDS • COIL 2.7 PIPELINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Story Realms & Kinetic Silhouettes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = "FIREBASE STORAGE CDN",
                                color = brand.emerald,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = onSyncCdn,
                            enabled = !state.isSyncingCdn,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("visual_worlds_quick_refresh_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Visual Worlds from Firebase Storage",
                                tint = brand.cyan,
                            )
                        }
                    }
                }

                Text(
                    text = "Acoustic-visual universes directing sound frequencies into animated keyframes and looping GIFs. Pull down to refresh directly from Firebase Storage with Coil disk caching.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                AnimatedVisibility(visible = state.isSyncingCdn) {
                    LinearProgressIndicator(
                        color = brand.emerald,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .testTag("visual_worlds_refresh_progress"),
                    )
                }

                if (!showCdnManager && state.syncNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("visual_worlds_inline_sync_notice"),
                    ) {
                        Text(
                            text = state.syncNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                // Tool Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showFrequencyTuner = !showFrequencyTuner },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_frequency_tuner_tool_btn"),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showFrequencyTuner) "Hide Tuner" else "Harmonic Tuner")
                    }

                    OutlinedButton(
                        onClick = { showCdnManager = !showCdnManager },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_cdn_manager_tool_btn"),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showCdnManager) "Hide CDN" else "CDN Monitor")
                    }
                }

                // Expandable Tools
                AnimatedVisibility(visible = showFrequencyTuner) {
                    SolfeggioFrequencyTunerCard(
                        tunedFrequency = state.tunedFrequency,
                        onTuneFrequency = onTuneFrequency,
                    )
                }

                AnimatedVisibility(visible = showCdnManager) {
                    FirebaseStorageSyncToolCard(
                        cdnStatus = state.cdnStatus,
                        isSyncing = state.isSyncingCdn,
                        syncNotice = state.syncNotice,
                        onSyncCdn = onSyncCdn,
                        onAddCustomAsset = onAddCustomAsset,
                    )
                }
            }
        }

        // Layout & Filter Bar
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Layout Mode Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Grid Layout: ${state.layoutMode.label}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onSelectLayoutMode(VisualWorldGridLayoutMode.ADAPTIVE_GRID) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.layoutMode == VisualWorldGridLayoutMode.ADAPTIVE_GRID) brand.cyanContainer else Color.Transparent)
                                .testTag("layout_mode_adaptive_btn"),
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = "Adaptive Grid", tint = brand.cyan)
                        }
                        IconButton(
                            onClick = { onSelectLayoutMode(VisualWorldGridLayoutMode.TWO_COLUMN) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.layoutMode == VisualWorldGridLayoutMode.TWO_COLUMN) brand.cyanContainer else Color.Transparent)
                                .testTag("layout_mode_two_column_btn"),
                        ) {
                            Icon(Icons.Filled.ViewColumn, contentDescription = "2-Column Grid", tint = brand.cyan)
                        }
                        IconButton(
                            onClick = { onSelectLayoutMode(VisualWorldGridLayoutMode.CINEMATIC_HERO) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.layoutMode == VisualWorldGridLayoutMode.CINEMATIC_HERO) brand.cyanContainer else Color.Transparent)
                                .testTag("layout_mode_cinematic_btn"),
                        ) {
                            Icon(Icons.Filled.ViewAgenda, contentDescription = "Cinematic Hero Grid", tint = brand.cyan)
                        }
                    }
                }

                // Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VisualWorldFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.activeFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            leadingIcon = if (state.activeFilter == filter) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("visual_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Animated Visual Worlds Grid Content wrapped in Material3 PullToRefreshBox
        val itemsToDisplay = state.filteredWorlds
        @OptIn(ExperimentalMaterial3Api::class)
        val pullToRefreshState = rememberPullToRefreshState()

        @OptIn(ExperimentalMaterial3Api::class)
        PullToRefreshBox(
            isRefreshing = state.isSyncingCdn,
            onRefresh = onSyncCdn,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isSyncingCdn,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .testTag("visual_worlds_grid_pull_indicator"),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    color = brand.emerald,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("visual_worlds_grid_pull_to_refresh"),
        ) {
            if (itemsToDisplay.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                        .testTag("visual_worlds_empty_state"),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(36.dp))
                        Text("No visual worlds match this filter", style = MaterialTheme.typography.titleMedium)
                        Text("Try switching filters or resetting the harmonic frequency tuning.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = { onSelectFilter(VisualWorldFilter.ALL); onTuneFrequency(null) }) {
                            Text("Reset All Filters")
                        }
                    }
                }
            } else {
                when (state.layoutMode) {
                    VisualWorldGridLayoutMode.CINEMATIC_HERO -> {
                        CinematicHeroVisualWorldsLayout(
                            worlds = itemsToDisplay,
                            refreshNonce = state.refreshNonce,
                            onSelectWorld = onSelectWorld,
                            onCopyText = onCopyText,
                        )
                    }
                    VisualWorldGridLayoutMode.TWO_COLUMN -> {
                        TwoColumnVisualWorldsGrid(
                            worlds = itemsToDisplay,
                            refreshNonce = state.refreshNonce,
                            onSelectWorld = onSelectWorld,
                            onCopyText = onCopyText,
                        )
                    }
                    VisualWorldGridLayoutMode.ADAPTIVE_GRID -> {
                        AdaptiveVisualWorldsGrid(
                            worlds = itemsToDisplay,
                            refreshNonce = state.refreshNonce,
                            onSelectWorld = onSelectWorld,
                            onCopyText = onCopyText,
                        )
                    }
                }
            }
        }
    }

    // Modal Player / Realm Inspector
    state.selectedWorld?.let { world ->
        VisualWorldPlayerDialog(
            world = world,
            isPlaying = state.isPlaying,
            playbackSpeed = state.playbackSpeed,
            refreshNonce = state.refreshNonce,
            onTogglePlay = onTogglePlay,
            onChangeSpeed = onChangeSpeed,
            onCopyText = onCopyText,
            onDismiss = { onSelectWorld(null) },
        )
    }
}

@Composable
private fun AdaptiveVisualWorldsGrid(
    worlds: List<AnimatedVisualWorld>,
    refreshNonce: Int,
    onSelectWorld: (AnimatedVisualWorld) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("adaptive_visual_worlds_grid"),
    ) {
        // Pairs of worlds in flexible rows
        val chunked = worlds.chunked(2)
        chunked.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { world ->
                    Box(modifier = Modifier.weight(1f)) {
                        VisualWorldCard(
                            world = world,
                            refreshNonce = refreshNonce,
                            onClick = { onSelectWorld(world) },
                            onCopyUrl = { onCopyText("Firebase Storage URL", world.firebaseStorageUrl) },
                        )
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TwoColumnVisualWorldsGrid(
    worlds: List<AnimatedVisualWorld>,
    refreshNonce: Int,
    onSelectWorld: (AnimatedVisualWorld) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("two_column_visual_worlds_grid"),
    ) {
        val chunked = worlds.chunked(2)
        chunked.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { world ->
                    Box(modifier = Modifier.weight(1f)) {
                        VisualWorldCard(
                            world = world,
                            refreshNonce = refreshNonce,
                            onClick = { onSelectWorld(world) },
                            onCopyUrl = { onCopyText("Firebase Storage URL", world.firebaseStorageUrl) },
                        )
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CinematicHeroVisualWorldsLayout(
    worlds: List<AnimatedVisualWorld>,
    refreshNonce: Int,
    onSelectWorld: (AnimatedVisualWorld) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val hero = worlds.firstOrNull()
    val remaining = worlds.drop(1)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("cinematic_hero_visual_worlds_layout"),
    ) {
        hero?.let { heroWorld ->
            CinematicHeroCard(
                world = heroWorld,
                refreshNonce = refreshNonce,
                onClick = { onSelectWorld(heroWorld) },
                onCopyUrl = { onCopyText("Firebase Storage URL", heroWorld.firebaseStorageUrl) },
            )
        }

        if (remaining.isNotEmpty()) {
            val chunked = remaining.chunked(2)
            chunked.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { world ->
                        Box(modifier = Modifier.weight(1f)) {
                            VisualWorldCard(
                                world = world,
                                refreshNonce = refreshNonce,
                                onClick = { onSelectWorld(world) },
                                onCopyUrl = { onCopyText("Firebase Storage URL", world.firebaseStorageUrl) },
                            )
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun VisualWorldCard(
    world: AnimatedVisualWorld,
    onClick: () -> Unit,
    onCopyUrl: () -> Unit,
    refreshNonce: Int = 0,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val imageLoader = remember { CoilImageLoaderFactory.getLoader(context) }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("world_card_${world.id}"),
    ) {
        Column {
            // Media Image Thumbnail loaded via Coil
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(world.aspectRatio.coerceIn(0.85f, 1.4f))
                    .background(
                        Brush.verticalGradient(
                            colors = world.fallbackGradient.map { Color(it) },
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(world.firebaseStorageUrl)
                        .memoryCacheKey("${world.id}_$refreshNonce")
                        .setParameter("refresh", refreshNonce)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = world.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    loading = {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = brand.emerald,
                                strokeWidth = 2.dp,
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = brand.cyan.copy(alpha = 0.8f),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    },
                )

                // Top Floating Badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                    ) {
                        Text(
                            text = world.mediaType.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                    ) {
                        Text(
                            text = world.harmonicFrequency,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Play Icon Overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = "Inspect ${world.title}",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Info Details
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = world.arcLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.violet,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = world.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = world.synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (world.durationSec > 0) "${world.durationSec}s Loop" else "Static Frame",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                        onClick = onCopyUrl,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("copy_world_url_${world.id}"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = "Copy Firebase Storage URL", tint = brand.cyan, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CinematicHeroCard(
    world: AnimatedVisualWorld,
    onClick: () -> Unit,
    onCopyUrl: () -> Unit,
    refreshNonce: Int = 0,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val imageLoader = remember { CoilImageLoaderFactory.getLoader(context) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("cinematic_hero_card"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .background(
                        Brush.verticalGradient(
                            colors = world.fallbackGradient.map { Color(it) },
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(world.firebaseStorageUrl)
                        .memoryCacheKey("${world.id}_hero_$refreshNonce")
                        .setParameter("refresh", refreshNonce)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = world.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    loading = {
                        Box(
                            modifier = Modifier.matchParentSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = brand.emerald)
                        }
                    },
                    error = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(48.dp))
                            Text(world.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    },
                )

                // Hero Badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.8f),
                    ) {
                        Text(
                            text = "FEATURED HERO • ${world.mediaType.badge}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.8f),
                    ) {
                        Text(
                            text = world.harmonicFrequency,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(world.arcLabel, style = MaterialTheme.typography.labelSmall, color = brand.violet, fontWeight = FontWeight.Bold)
                Text(world.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(world.synopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brand.violetContainer.copy(alpha = 0.5f),
                    ) {
                        Text(
                            text = world.solfeggioBenefit,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.violet,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hero_inspect_btn"),
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Inspect & Play")
                    }
                }
            }
        }
    }
}
