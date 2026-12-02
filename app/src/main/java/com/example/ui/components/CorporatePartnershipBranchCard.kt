package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CorporateFare
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaCorporatePartnershipBranch
import com.example.wallet.GoogleCorporateSplitAgreement
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CorporatePartnershipBranchCard(
    onCopyJson: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val googleSplit = remember { AnikaCorporatePartnershipBranch.getGoogleCorporateSplitAgreement() }
    val partners = remember { AnikaCorporatePartnershipBranch.initialAffiliatePartners }
    val campaigns = remember { AnikaCorporatePartnershipBranch.initialAdCampaigns }
    val splitJson = remember { AnikaCorporatePartnershipBranch.buildCorporateSplitAgreementJson(googleSplit) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("corporate_partnership_branch_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.amberContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CorporateFare,
                        contentDescription = "Corporate Branch & Ad Network",
                        tint = brand.amber,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ANIKA INCORPORATED • CORPORATE BRANCH",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.amber,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Affiliate Ad Network & Google Corporate Split",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "GOOGLE CORPORATE REVENUE SPLIT AGREEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = googleSplit.attestationStatus,
                                color = brand.emerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = googleSplit.summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Text(
                        text = "Validator ENS: ${googleSplit.validatorEns} • Address: ${googleSplit.validatorAddress.take(10)}...${googleSplit.validatorAddress.takeLast(6)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedButton(
                        onClick = { onCopyJson("Google Corporate Split Agreement JSON", splitJson) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("copy_google_split_agreement_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Corporate Split Agreement Payload (JSON)")
                    }
                }
            }

            Text(
                text = "AFFILIATED COMPANIES & AD NETWORK (${partners.size})",
                style = MaterialTheme.typography.labelMedium,
                color = brand.cyan,
                fontWeight = FontWeight.Bold,
            )

            partners.forEach { partner ->
                val camp = campaigns.firstOrNull { it.partnerId == partner.partnerId }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = partner.companyName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = "${partner.commissionRatePct}% Comm.",
                                    color = brand.cyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Category: ${partner.category} • Contact: ${partner.contactEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        camp?.let { c ->
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Ad Campaign: ${c.campaignName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.amber,
                                )
                                Text(
                                    text = "Revenue: ${currencyFormatter.format(c.generatedRevenueUsd)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
