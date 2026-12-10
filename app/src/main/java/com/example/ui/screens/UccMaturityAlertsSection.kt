package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.nexus.UccCalendarEventSpec
import com.example.nexus.UccMaturityScheduleItem
import com.example.nexus.UccMaturitySchedulerEngine
import com.example.nexus.UccMaturityUrgency
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun UccMaturityAlertsAndCalendarSection(
    scheduleItems: List<UccMaturityScheduleItem>,
    autoMonitorEnabled: Boolean,
    lastScanSummary: String?,
    onToggleAutoMonitor: (Boolean) -> Unit,
    onScanMaturitiesNow: () -> Unit,
    onCalendarSynced: (contractId: String?, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val currencyFmt = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionDeniedNote = if (granted) {
            null
        } else {
            "Notification permission denied — maturity alerts remain visible in this tracker."
        }
        pendingPermissionAction?.invoke()
        pendingPermissionAction = null
    }

    val requestNotificationsAndRun: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                permissionDeniedNote = null
                action()
            } else {
                pendingPermissionAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val launchCalendarSync: (UccCalendarEventSpec, String?, String) -> Unit = { spec, contractId, label ->
        val insertIntent = UccMaturitySchedulerEngine.buildCalendarInsertIntent(spec).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(insertIntent)
        }.isSuccess
        if (!launched) {
            // Fallback to universal .ics calendar share sheet when no direct calendar handler is present
            runCatching {
                val shareIntent = Intent.createChooser(
                    UccMaturitySchedulerEngine.buildIcsShareIntent(spec),
                    "Sync UCC Article 3 Maturity to Calendar",
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(shareIntent)
            }
        }
        onCalendarSynced(contractId, label)
    }

    val dueCount = remember(scheduleItems) {
        UccMaturitySchedulerEngine.filterDueAlertItems(scheduleItems).size
    }

    HorizontalDivider()
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (dueCount > 0) brand.amber.copy(alpha = 0.65f) else brand.cyan.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc3_maturity_alerts_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Automated UCC Maturity Alerts",
                        tint = if (dueCount > 0) brand.amber else brand.cyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "AUTOMATED MATURITY ALERTS & CALENDAR SYNC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (dueCount > 0) brand.amber else brand.cyan,
                        )
                        Text(
                            text = "${scheduleItems.size} Tracked Instruments • $dueCount Due / Within Lead Window",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "12h Background Maturity Monitor",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "WorkManager notifies on maturing Promissory Notes & Bills of Exchange",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoMonitorEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            requestNotificationsAndRun { onToggleAutoMonitor(true) }
                        } else {
                            onToggleAutoMonitor(false)
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ucc3_auto_alerts_switch"),
                )
            }

            Button(
                onClick = { requestNotificationsAndRun { onScanMaturitiesNow() } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.cyan,
                    contentColor = brand.onCyan,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("ucc3_scan_maturity_alerts_btn"),
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan & Send Maturity Alerts Now")
            }

            lastScanSummary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                    modifier = Modifier.testTag("ucc3_maturity_scan_summary"),
                )
            }
            permissionDeniedNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.amber,
                )
            }

            if (scheduleItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ucc3_maturity_empty_state"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "No staged Promissory Notes or Bills of Exchange yet. Stage a draft or run a live transaction above to track maturity dates & calendar sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                scheduleItems.forEach { item ->
                    val badgeColor = when (item.urgency) {
                        UccMaturityUrgency.OVERDUE -> MaterialTheme.colorScheme.error
                        UccMaturityUrgency.DUE_TODAY, UccMaturityUrgency.DUE_SOON -> brand.amber
                        UccMaturityUrgency.UPCOMING -> brand.emerald
                        UccMaturityUrgency.ARCHIVED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val countdownText = when {
                        item.daysRemaining < 0L -> "${-item.daysRemaining}d overdue"
                        item.daysRemaining == 0L -> "Due today"
                        else -> "In ${item.daysRemaining}d"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ucc3_maturity_item_${item.contractId}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${item.instrumentKind.shortTitle} • ${currencyFmt.format(item.valueUsd)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${item.urgency.label} ($countdownText)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Maturity: ${item.maturityDateIso} • Lead: ${item.leadDaysBeforeNotice}d • Counterparty: ${item.counterpartyName}" +
                                    if (item.isRecurringMonthly) " • Monthly x${item.recurrenceMonthsCount}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val spec = UccMaturitySchedulerEngine.buildCalendarEventSpec(item)
                                        launchCalendarSync(spec, item.contractId, item.title)
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ucc3_sync_calendar_${item.contractId}"),
                                ) {
                                    Icon(
                                        imageVector = if (item.isCalendarSynced) Icons.Filled.EventAvailable else Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (item.isCalendarSynced) "Calendar Synced" else "Sync to Calendar")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val spec = UccMaturitySchedulerEngine.buildCalendarEventSpec(item)
                                        runCatching {
                                            val shareIntent = Intent.createChooser(
                                                UccMaturitySchedulerEngine.buildIcsShareIntent(spec),
                                                "Export .ICS Calendar Invite",
                                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                            context.startActivity(shareIntent)
                                        }
                                        onCalendarSynced(item.contractId, "${item.title} (.ics)")
                                    },
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ucc3_export_ics_${item.contractId}"),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(".ICS")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
