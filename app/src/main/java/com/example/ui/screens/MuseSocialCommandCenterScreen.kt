package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentAssetEntity
import com.example.musev6.social.BrandCampaignTemplate
import com.example.musev6.social.MuseSocialCommandCenterUiState
import com.example.musev6.social.SocialCommandTab
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun MuseSocialCommandCenterScreen(
    state: MuseSocialCommandCenterUiState,
    onSelectTab: (SocialCommandTab) -> Unit,
    onSelectBrand: (BrandCampaignTemplate) -> Unit,
    onSelectAsset: (String) -> Unit,
    onTogglePlatform: (com.example.musev6.social.SocialPlatform) -> Unit,
    onUpdateTopicPrompt: (String) -> Unit,
    onUpdateDraftFields: (String, String, String) -> Unit,
    onGenerateAiVariations: () -> Unit,
    onGenerateAiHashtags: (com.example.musev6.social.SocialPlatform) -> Unit,
    onSaveManualDraft: (com.example.musev6.social.SocialPlatform) -> Unit,
    onScheduleDraft: (String, String) -> Unit,
    onApproveJob: (String) -> Unit,
    onRejectJob: (String) -> Unit,
    onExecutePublishJob: (String) -> Unit,
    onConnectPlatform: (com.example.musev6.social.SocialPlatform, String, String, String) -> Unit,
    onRevokePlatform: (com.example.musev6.social.SocialPlatform) -> Unit,
    onLogEngagement: (com.example.musev6.social.SocialPlatform, Boolean, Long, Long, Long, Long, Long) -> Unit,
    onApproveCampaignAdSpend: (String, Double) -> Unit,
    onLogRevenueAttribution: (com.example.musev6.social.SocialPlatform, String, Int, Double, Double, String) -> Unit,
    onDismissMessages: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenV6CommandCenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brandColors = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastBannerMessage, state.lastErrorMessage) {
        state.lastBannerMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
        state.lastErrorMessage?.let {
            snackbarHostState.showSnackbar("Error: $it", duration = SnackbarDuration.Long)
            onDismissMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = brandColors.violet,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Meta Muse v6.1 Social Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "Autonomous Multi-Platform Publishing & Growth Intelligence",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onOpenV6CommandCenter, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("v6.0 Command")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SocialCommandTab.values().forEach { tab ->
                    val isSelected = tab == state.activeTab
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brandColors.violet,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Active Social Command Mode: ${state.activeTab.label}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = brandColors.violet,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Manage platform accounts, generate Firebase AI post variations, schedule autonomous campaigns, and track revenue attribution.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Button(
                                    onClick = onGenerateAiVariations,
                                    colors = ButtonDefaults.buttonColors(containerColor = brandColors.violet),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate AI Posts")
                                }
                                OutlinedButton(
                                    onClick = { onCopyText("Social Status", "Connected: ${state.accounts.count { it.connectionStatus.equals("CONNECTED", true) }} platforms") },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Summary")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Connected Platforms (${state.accounts.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                items(state.accounts) { account ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = account.platform,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                val isConn = account.connectionStatus.equals("CONNECTED", true)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isConn) Color(0xFFE8F5E9) else Color(0xFFF5F5F5),
                                ) {
                                    Text(
                                        text = if (isConn) "CONNECTED" else "DISCONNECTED",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isConn) Color(0xFF2E7D32) else Color.DarkGray,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Handle: ${account.handle.ifBlank { "Not Connected" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
