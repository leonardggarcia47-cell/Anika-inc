package com.example.platform

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun ModulePermissionsCard(
    snapshot: ModulePermissionSnapshot,
    onToggleAutoActivate: (Boolean) -> Unit,
    onToggleRead: (PlatformModuleId, Boolean) -> Unit,
    onToggleWrite: (PlatformModuleId, Boolean) -> Unit,
    onActivateAll: () -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    var sysPerms by remember { mutableStateOf(SystemPermissionSummary.inspect(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        sysPerms = SystemPermissionSummary.inspect(context)
        onStatusMessage(
            if (granted) {
                "Notifications permission granted."
            } else {
                "Notifications permission declined. Core module Read/Write access stays active."
            },
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = if (snapshot.allReadWriteActive) {
                brand.emerald.copy(alpha = 0.5f)
            } else {
                brand.amber.copy(alpha = 0.55f)
            },
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("module_permissions_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "Built-in module permissions",
                        tint = if (snapshot.allReadWriteActive) brand.emerald else brand.amber,
                    )
                    Column {
                        Text(
                            text = "Built-In Read & Write Permissions",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Zero-storage-permission app-private & SAF access",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Badge(
                    containerColor = if (snapshot.allReadWriteActive) brand.emeraldContainer else brand.amberContainer,
                ) {
                    Text(
                        text = "${snapshot.fullAccessCount}/${snapshot.totalCount} R/W",
                        color = if (snapshot.allReadWriteActive) brand.emerald else brand.amber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-activate Read & Write on launch",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Automatically enables every module on startup without popups.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = snapshot.autoActivateOnLaunch,
                    onCheckedChange = onToggleAutoActivate,
                    modifier = Modifier.testTag("perm_auto_activate_switch"),
                )
            }

            Button(
                onClick = onActivateAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.emerald,
                    contentColor = brand.onEmerald,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("perm_enable_all_btn"),
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Activate All Read & Write", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            snapshot.permissions.forEach { perm ->
                ModulePermissionRow(
                    perm = perm,
                    onToggleRead = { onToggleRead(perm.moduleId, it) },
                    onToggleWrite = { onToggleWrite(perm.moduleId, it) },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Android System Permissions",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = brand.cyan,
                    )
                    SystemPermRow(
                        label = "INTERNET (Base/BSC RPC)",
                        statusText = if (sysPerms.internetGranted) "Granted (Install-time)" else "Missing",
                        isGood = sysPerms.internetGranted,
                    )
                    SystemPermRow(
                        label = "File Exports (SAF CreateDocument)",
                        statusText = "Ready (Zero storage permission)",
                        isGood = sysPerms.zeroPermissionSafReady,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (sysPerms.notificationsGranted) brand.emerald else brand.amber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (sysPerms.notificationsGranted) {
                                    "Alerts: Enabled"
                                } else {
                                    "Alerts: Optional (off)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        if (!sysPerms.notificationsGranted && sysPerms.notificationsRuntimeRequired && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("perm_grant_notifications_btn"),
                            ) {
                                Text("Enable Alerts")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulePermissionRow(
    perm: ModulePermissionState,
    onToggleRead: (Boolean) -> Unit,
    onToggleWrite: (Boolean) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (perm.isFullAccess) brand.emerald.copy(alpha = 0.28f) else brand.amber.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perm_row_${perm.moduleId.name}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = perm.moduleId.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (perm.isFullAccess) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = if (perm.isFullAccess) "Full Read and Write enabled" else "Restricted access",
                    tint = if (perm.isFullAccess) brand.emerald else brand.amber,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = perm.moduleId.backingScope,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Read", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                    Switch(
                        checked = perm.canRead,
                        onCheckedChange = onToggleRead,
                        modifier = Modifier.testTag("perm_read_${perm.moduleId.name}"),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Write", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                    Switch(
                        checked = perm.canWrite,
                        onCheckedChange = onToggleWrite,
                        modifier = Modifier.testTag("perm_write_${perm.moduleId.name}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemPermRow(
    label: String,
    statusText: String,
    isGood: Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = if (isGood) brand.emerald else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
            )
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isGood) brand.emerald else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
fun ModulePermissionGuardBanner(
    permission: ModulePermissionState,
    onEnableReadWrite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (permission.isFullAccess) return
    val brand = LocalAnikaBrandColors.current
    val modeLabel = when {
        !permission.canRead -> "Read & Write are turned off"
        else -> "Write access is paused (Read-Only)"
    }
    Surface(
        color = brand.amberContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("perm_guard_banner_${permission.moduleId.name}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = brand.amber, modifier = Modifier.size(18.dp))
                Text(
                    text = "${permission.moduleId.title}: $modeLabel.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            OutlinedButton(
                onClick = onEnableReadWrite,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("perm_guard_enable_${permission.moduleId.name}"),
            ) {
                Text("Turn On R/W")
            }
        }
    }
}
