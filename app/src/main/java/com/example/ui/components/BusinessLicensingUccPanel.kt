package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ucc.BizLicenseControl
import com.example.ucc.BizLicenseControlStatus
import com.example.ucc.BusinessLicensingAndUccEngine
import com.example.ucc.CommercialLicenseAgreement
import com.example.ucc.CommercialLicenseDraftInput
import com.example.ucc.CommercialLicenseGrantType
import com.example.ucc.ConstitutionalBizLicenseInput
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class BizLicSubTab(val label: String, val tag: String) {
    CHECKLIST("Checklist", "biz_lic_sub_check"),
    TERM_SHEET("License Draft", "biz_lic_sub_draft"),
    CONSTITUTION("Constitution", "biz_lic_sub_const"),
    LINKS("Official Links", "biz_lic_sub_links"),
}

@Composable
fun BusinessLicensingUccPanel(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(BizLicSubTab.CHECKLIST) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var controls by remember { mutableStateOf(BusinessLicensingAndUccEngine.loadControls(context)) }
    var savedLicenses by remember { mutableStateOf(BusinessLicensingAndUccEngine.loadSavedLicenses(context)) }

    // Draft license inputs
    var licensor by remember { mutableStateOf("Anika Inc.") }
    var licensee by remember { mutableStateOf("Partner Studio LLC") }
    var assetName by remember { mutableStateOf("Garcia Sounds Audio & Brand Platform") }
    var grantType by remember { mutableStateOf(CommercialLicenseGrantType.NON_EXCLUSIVE) }
    var territory by remember { mutableStateOf("United States") }
    var termMonths by remember { mutableStateOf("36") }
    var upfrontUsd by remember { mutableStateOf("5000") }
    var royaltyPct by remember { mutableStateOf("10.0") }
    var govState by remember { mutableStateOf("Washington") }
    var include9321 by remember { mutableStateOf(true) }
    var include9408 by remember { mutableStateOf(true) }
    var include2316 by remember { mutableStateOf(true) }
    var include365n by remember { mutableStateOf(true) }

    // Constitutional evaluation inputs
    var bizName by remember { mutableStateOf("Anika Inc.") }
    var locality by remember { mutableStateOf("Washington / Pierce County") }
    var equalTreatment by remember { mutableStateOf(true) }
    var noticeAndHearing by remember { mutableStateOf(true) }
    var speechMedia by remember { mutableStateOf(false) }
    var priorRestraint by remember { mutableStateOf(false) }
    var fedPreemption by remember { mutableStateOf(false) }
    var healthSafety by remember { mutableStateOf(true) }

    val draftPreview = remember(
        licensor, licensee, assetName, grantType, territory, termMonths, upfrontUsd, royaltyPct,
        govState, include9321, include9408, include2316, include365n,
    ) {
        BusinessLicensingAndUccEngine.buildLicenseAgreement(
            CommercialLicenseDraftInput(
                licensorName = licensor,
                licenseeName = licensee,
                ipOrBusinessAsset = assetName,
                grantType = grantType,
                territory = territory,
                termMonths = termMonths.toIntOrNull() ?: 36,
                upfrontFeeUsd = upfrontUsd.toDoubleOrNull() ?: 0.0,
                royaltyRatePct = royaltyPct.toDoubleOrNull() ?: 0.0,
                governingState = govState,
                includeUcc9321OrdinaryCourse = include9321,
                includeUcc9408CarveOut = include9408,
                includeUcc2316WarrantyNotice = include2316,
                includeBankruptcy365n = include365n,
            ),
        )
    }

    val constReview = remember(
        bizName, locality, equalTreatment, noticeAndHearing, speechMedia, priorRestraint, fedPreemption, healthSafety,
    ) {
        BusinessLicensingAndUccEngine.evaluateConstitutionalBizLicense(
            ConstitutionalBizLicenseInput(
                businessName = bizName,
                stateOrMunicipality = locality,
                treatsInStateAndOutOfStateEqually = equalTreatment,
                providesNoticeAndHearingOnRevocation = noticeAndHearing,
                involvesProtectedSpeechOrMedia = speechMedia,
                imposesPriorRestraintOrDiscretionaryVeto = priorRestraint,
                federalPreemptionApplies = fedPreemption,
                rationalHealthSafetyWelfarePurpose = healthSafety,
            ),
        )
    }

    val passCount = controls.count { it.status == BizLicenseControlStatus.PASS }
    val readiness = if (controls.isEmpty()) 0f else passCount.toFloat() / controls.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("biz_licensing_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Business, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                    Text("Business Licensing · Constitution & UCC", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    text = "State/municipal licensing checklist, UCC §§ 9-321/9-408/2-316 & § 365(n) commercial license drafter, and 1st/10th/14th Amendment & Commerce Clause review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BizLicSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                        )
                    }
                }
            }
        }

        bannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer,
                modifier = Modifier.fillMaxWidth().testTag("biz_lic_banner"),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = brand.emerald,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        when (subTab) {
            BizLicSubTab.CHECKLIST -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Licensing Compliance ($passCount/${controls.size} PASS)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        LinearProgressIndicator(progress = { readiness }, modifier = Modifier.fillMaxWidth())
                    }
                }
                controls.forEach { ctrl ->
                    BizControlCard(ctrl) {
                        controls = BusinessLicensingAndUccEngine.cycleControlStatus(context, ctrl.id)
                    }
                }
            }

            BizLicSubTab.TERM_SHEET -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Commercial & IP License Term Sheet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CommercialLicenseGrantType.entries.forEach { g ->
                                FilterChip(
                                    selected = grantType == g,
                                    onClick = { grantType = g },
                                    label = { Text(g.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(licensor, { licensor = it }, label = { Text("Licensor") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(licensee, { licensee = it }, label = { Text("Licensee") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(assetName, { assetName = it }, label = { Text("Licensed IP / Business Asset") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("biz_lic_asset_input"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(territory, { territory = it }, label = { Text("Territory") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(govState, { govState = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(termMonths, { termMonths = it }, label = { Text("Months") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(upfrontUsd, { upfrontUsd = it }, label = { Text("Upfront ($)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(royaltyPct, { royaltyPct = it }, label = { Text("Royalty %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                        CheckItem("UCC § 9-321 ordinary-course licensee protection", include9321) { include9321 = it }
                        CheckItem("UCC § 9-408 financing carve-out notice", include9408) { include9408 = it }
                        CheckItem("UCC § 2-316 warranty disclaimer notice", include2316) { include2316 = it }
                        CheckItem("11 U.S.C. § 365(n) bankruptcy IP protection", include365n) { include365n = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    savedLicenses = BusinessLicensingAndUccEngine.saveLicenseAgreement(context, draftPreview)
                                    bannerText = "Saved license draft ${draftPreview.id}."
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_lic_save_btn"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Draft")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCopyText(draftPreview.title, draftPreview.agreementText)
                                    bannerText = "Copied license term sheet (${draftPreview.sha256.take(12)}...)."
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_lic_copy_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                    }
                }
                savedLicenses.forEach { a ->
                    SavedLicenseRow(a) {
                        onCopyText(a.title, a.agreementText)
                        bannerText = "Copied ${a.id}."
                    }
                }
            }

            BizLicSubTab.CONSTITUTION -> {
                BusinessLicensingAndUccEngine.constitutionalPrinciples.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(p.amendmentOrStatute, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = brand.cyan)
                            Text(p.leadingAuthority, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            Text(p.dmvAndCommercialRule, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.amber)
                            Text("Constitutional Business-License Review", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(bizName, { bizName = it }, label = { Text("Business") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(locality, { locality = it }, label = { Text("Jurisdiction") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        CheckItem("Equal rules for in-state & out-of-state firms (Commerce Clause)", equalTreatment) { equalTreatment = it }
                        CheckItem("Notice & hearing provided on denial/revocation (14th Amend.)", noticeAndHearing) { noticeAndHearing = it }
                        CheckItem("Business involves protected speech/media (1st Amend.)", speechMedia) { speechMedia = it }
                        if (speechMedia) {
                            CheckItem("Rule imposes prior restraint or discretionary veto", priorRestraint) { priorRestraint = it }
                        }
                        CheckItem("Federal statutory preemption may apply (Art. VI)", fedPreemption) { fedPreemption = it }
                        CheckItem("Rational health/safety/welfare basis (10th Amend.)", healthSafety) { healthSafety = it }
                        HorizontalDivider()
                        val verdictColor = when (constReview.verdict) {
                            "COMPLIANT" -> brand.emerald
                            "REVIEW_RECOMMENDED" -> brand.amber
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text("Verdict: ${constReview.verdict}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = verdictColor, modifier = Modifier.testTag("biz_lic_const_verdict"))
                        constReview.findings.forEach { f -> Text("• $f", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            BizLicSubTab.LINKS -> {
                BusinessLicensingAndUccEngine.officialLinks.forEach { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.title}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckItem(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BizControlCard(ctrl: BizLicenseControl, onCycle: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (ctrl.status) {
        BizLicenseControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        BizLicenseControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        BizLicenseControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = ctrl.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(ctrl.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(ctrl.authority, style = MaterialTheme.typography.labelSmall, color = color)
                Text(ctrl.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onCycle, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(ctrl.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SavedLicenseRow(a: CommercialLicenseAgreement, onCopy: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${a.title} (${a.id})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text("${String.format(Locale.US, "$%,.2f", a.upfrontFeeUsd)} upfront · ${String.format(Locale.US, "%.1f%%", a.royaltyRatePct)} royalty · ${a.termMonths}m", style = MaterialTheme.typography.bodySmall)
                Text("SHA-256: ${a.sha256.take(20)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy license ${a.id}")
            }
        }
    }
}
