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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AutomotiveRwaUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BellevueLamborghiniVehicle
import com.example.wallet.InventoryFilterGroup
import com.example.wallet.LeonardGarciaRegistry
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AutomotiveRwaScreen(
    rwaState: AutomotiveRwaUiState,
    ethPriceUsd: Double?,
    onSelectFilter: (InventoryFilterGroup) -> Unit,
    onSelectVehicle: (BellevueLamborghiniVehicle) -> Unit,
    onUpdateForm: (
        depositEth: String?,
        targetAddress: String?,
        buyerNote: String?,
        electricLamboContract: String?,
        coordinateRegistryContract: String?,
    ) -> Unit,
    onBindContracts: () -> Unit,
    onLogOnchainIntent: () -> Unit,
    onAskAiConcierge: () -> Unit,
    onCopyPayloadJson: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val filteredVehicles = remember(rwaState.selectedFilter) {
        when (rwaState.selectedFilter) {
            InventoryFilterGroup.ALL -> LeonardGarciaRegistry.bellevueInventory
            else -> LeonardGarciaRegistry.bellevueInventory.filter { it.filterGroup == rwaState.selectedFilter }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("automotive_rwa_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "AUTOMOTIVE RWA MESH • BELLEVUE / SEATTLE NODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.amber,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Lamborghini of Seattle × Anika Incorporated",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Direct showroom allocation, treasury wire settlement, and onchain Vehicle Acquisition Intent logging anchored to ${LeonardGarciaRegistry.VALIDATOR_ENS} via ElectricLamborghini.sol & CoordinateRegistry.sol.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = brand.emerald)
                            Text(
                                text = LeonardGarciaRegistry.DEALERSHIP_NAME,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = "Showroom Active",
                                color = brand.emerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                        Text(
                            text = LeonardGarciaRegistry.DEALERSHIP_ADDRESS,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                        Text(
                            text = LeonardGarciaRegistry.DEALERSHIP_HOURS,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Settlement Rail: Base Mainnet (USDC / ETH / \$ANIKA)",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { onOpenExternalUrl("tel:${LeonardGarciaRegistry.DEALERSHIP_PHONE}") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(LeonardGarciaRegistry.DEALERSHIP_PHONE)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InventoryFilterGroup.entries.forEach { group ->
                    FilterChip(
                        selected = rwaState.selectedFilter == group,
                        onClick = { onSelectFilter(group) },
                        label = { Text(group.label) },
                        modifier = Modifier.testTag("rwa_filter_${group.name.lowercase()}"),
                    )
                }
            }
        }

        items(filteredVehicles, key = { it.stockTag }) { vehicle ->
            val isSelected = rwaState.selectedVehicle.stockTag == vehicle.stockTag
            val ethEq = LeonardGarciaRegistry.ethEquivalent(vehicle.msrpUsd, ethPriceUsd)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) brand.amber else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vehicle_card_${vehicle.stockTag}"),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Badge(containerColor = brand.amberContainer) {
                                Text(
                                    text = vehicle.badge,
                                    color = brand.amber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = vehicle.stockTag,
                                    color = brand.cyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${vehicle.year} MODEL YEAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vehicle.model,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = vehicle.trim,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = currencyFormatter.format(vehicle.msrpUsd),
                                style = MaterialTheme.typography.titleMedium,
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = String.format(Locale.US, "≈ %.2f ETH", ethEq),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.cyan,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VehicleStatBox(label = "OUTPUT", value = vehicle.horsepower, modifier = Modifier.weight(1f))
                        VehicleStatBox(label = "0-60 MPH", value = vehicle.zeroToSixty, modifier = Modifier.weight(1f))
                    }

                    Text(
                        text = "Powertrain: ${vehicle.powertrain}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "Spec: ${vehicle.exteriorSpec}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        onClick = { onSelectVehicle(vehicle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("reserve_vehicle_${vehicle.stockTag}"),
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSelected) "Selected for Coinbase Wallet Intent" else "Reserve / Wire via Coinbase Wallet")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "ONCHAIN VEHICLE ACQUISITION INTENT & GEMINI STUDIO DISPATCH",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "CoordinateRegistry + ElectricLamborghini • Selected: ${rwaState.selectedVehicle.displayTitle} (${rwaState.selectedVehicle.stockTag})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )

                    OutlinedButton(
                        onClick = onBindContracts,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("bind_rwa_contracts_btn"),
                    ) {
                        Text("Bind Garcia RWA Contracts")
                    }

                    OutlinedTextField(
                        value = rwaState.depositEthInput,
                        onValueChange = { onUpdateForm(it, null, null, null, null) },
                        label = { Text("Deposit ETH (Base Mainnet)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rwa_deposit_eth_input"),
                    )

                    OutlinedTextField(
                        value = rwaState.targetSettlementAddress,
                        onValueChange = { onUpdateForm(null, it, null, null, null) },
                        label = { Text("Target Settlement Contract / Treasury") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rwa_target_address_input"),
                    )

                    OutlinedTextField(
                        value = rwaState.electricLamborghiniContract,
                        onValueChange = { onUpdateForm(null, null, null, it, null) },
                        label = { Text("ElectricLamborghini.sol Contract") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = rwaState.coordinateRegistryContract,
                        onValueChange = { onUpdateForm(null, null, null, null, it) },
                        label = { Text("CoordinateRegistry.sol Contract") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = rwaState.buyerNoteInput,
                        onValueChange = { onUpdateForm(null, null, it, null, null) },
                        label = { Text("Buyer Note / Dealership Allocation Memo") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    rwaState.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = onLogOnchainIntent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("log_onchain_intent_btn"),
                    ) {
                        if (rwaState.isLoggingIntent) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Log Onchain Acquisition Intent (Base)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onAskAiConcierge,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("ask_rwa_gemini_btn"),
                        ) {
                            if (rwaState.isAskingAiConcierge) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ask Gemini AI Concierge")
                        }
                        OutlinedButton(
                            onClick = { onCopyPayloadJson(rwaState.livePayloadJson) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("copy_rwa_payload_btn"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Gemini Studio Payload")
                        }
                    }

                    rwaState.aiConciergeDispatchText?.let { reply ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = brand.cyanContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = rwaState.livePayloadJson,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("rwa_live_payload_json"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
