package com.example.ui.components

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AndroidBuildArtifactPacket
import com.example.bridge.AndroidBuildDiagnosticsEngine
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private fun fmtBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

@Composable
fun AndroidBuildDiagnosticsCard(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var apk by remember { mutableStateOf(AndroidBuildDiagnosticsEngine.inspectLiveApk(context)) }
    var cert by remember { mutableStateOf(AndroidBuildDiagnosticsEngine.inspectSigningCertificates(context)) }
    var auditItems by remember { mutableStateOf(AndroidBuildDiagnosticsEngine.runBuildReadinessAudit(context)) }
    var activePacket by remember { mutableStateOf<AndroidBuildArtifactPacket?>(null) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("android_build_diagnostics_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = "Android Build Diagnostics", tint = brand.amber)
                    Column {
                        Text(
                            text = "ANDROID BUILD, APK & AGP 9 STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.amber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "APK Size • Signing SHA • R8 • Baseline Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        apk = AndroidBuildDiagnosticsEngine.inspectLiveApk(context)
                        cert = AndroidBuildDiagnosticsEngine.inspectSigningCertificates(context)
                        auditItems = AndroidBuildDiagnosticsEngine.runBuildReadinessAudit(context)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("build_diag_refresh_btn"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh build diagnostics")
                }
            }

            // Live APK Size Breakdown
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().testTag("build_apk_breakdown_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (apk.available) {
                            "Installed APK: ${fmtBytes(apk.totalApkBytes)} (${apk.entryCount} entries)"
                        } else {
                            "APK Breakdown: ${apk.note}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (apk.available) {
                        Text(
                            text = "DEX: ${fmtBytes(apk.dexBytes)} • RES: ${fmtBytes(apk.resBytes)} • ASSETS: ${fmtBytes(apk.assetsBytes)} • LIB: ${fmtBytes(apk.nativeLibBytes)} • ARSC: ${fmtBytes(apk.resourcesArscBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        apk.largestEntries.take(3).forEach { entry ->
                            Text(
                                text = "• ${entry.path} (${fmtBytes(entry.compressedBytes)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Signing Certificate Fingerprints
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().testTag("build_signing_cert_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Signing Certificate (${if (cert.isDebuggableBuild) "DEBUG" else "RELEASE"}) • Found=${cert.found}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "SHA-1: ${cert.sha1ColonHex}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "SHA-256: ${cert.sha256ColonHex}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cert.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // AGP 9 / Gradle 9 Audit Checklist
            auditItems.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = when (item.status) {
                                "PASS" -> Icons.Filled.CheckCircle
                                "WARN" -> Icons.Filled.WarningAmber
                                else -> Icons.Filled.Info
                            },
                            contentDescription = item.status,
                            tint = when (item.status) {
                                "PASS" -> brand.emerald
                                "WARN" -> brand.amber
                                else -> brand.cyan
                            },
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.title} [${item.status}]", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(item.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { activePacket = AndroidBuildDiagnosticsEngine.generateR8AndKeepPacket() },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("build_gen_r8_btn"),
                ) {
                    Text("R8 / keep.xml")
                }
                OutlinedButton(
                    onClick = { activePacket = AndroidBuildDiagnosticsEngine.generateBaselineProfilePacket() },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("build_gen_baseline_btn"),
                ) {
                    Text("Baseline Profile")
                }
            }

            Button(
                onClick = {
                    val (json, hash) = AndroidBuildDiagnosticsEngine.buildDiagnosticsJson(context)
                    onCopyText("Android Build Report (${hash.take(8)})", json)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("build_copy_report_btn"),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Full Build Diagnostics JSON")
            }

            activePacket?.let { pkt ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.cyanContainer.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("build_artifact_preview"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${pkt.title} • SHA-256: ${pkt.sha256Digest.take(20)}…",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                        Text(
                            text = pkt.content,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 16,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                            onClick = { onCopyText(pkt.title, pkt.content) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("build_copy_packet_btn"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Artifact")
                        }
                    }
                }
            }
        }
    }
}
