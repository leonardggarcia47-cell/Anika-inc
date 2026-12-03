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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaOnlineCatalog
import com.example.wallet.CartLineItem
import com.example.wallet.CheckoutItem
import com.example.wallet.CheckoutOrderReceipt
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MarketplaceUiState
import java.util.Locale

@Composable
fun OnlineCheckoutScreen(
    cartItems: List<CartLineItem>,
    lastReceipt: CheckoutOrderReceipt?,
    isProcessing: Boolean,
    errorMessage: String?,
    linkedWalletAddress: String?,
    ethPriceUsd: Double,
    onAddToCart: (CheckoutItem) -> Unit,
    onUpdateCartQuantity: (itemId: String, delta: Int) -> Unit,
    onClearCart: () -> Unit,
    onAddCustomPurchase: (title: String, sellerOrUrl: String, priceUsd: Double) -> Unit,
    onProcessCartCheckout: (method: String, recipientName: String, shippingAddress: String) -> Unit,
    onConnectWallet: () -> Unit,
    onOpenCoinbaseProfile: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onDismissError: () -> Unit,
    marketplaceState: MarketplaceUiState = MarketplaceUiState(),
    onSearchMarketplaceQuery: (String) -> Unit = {},
    onSelectMarketplaceCategory: (String) -> Unit = {},
    onSelectMarketplaceSource: (String) -> Unit = {},
    onToggleMarketplaceAnikaOnly: () -> Unit = {},
    onResetMarketplaceFilters: () -> Unit = {},
    onPostMarketplaceProduct: (
        title: String,
        subtitle: String,
        priceUsd: Double,
        category: String,
        seller: String,
        productUrl: String,
        sourceMarketplace: String,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onLinkProductToAnikaHub: (String) -> Unit = {},
    onQueueProductForSocial: (String) -> Unit = {},
    onStageProductInIpLedger: (String) -> Unit = {},
    onSyncMarketplaceWithAnika: () -> Unit = {},
    onOpenAnikaHub: () -> Unit = {},
    onOpenWorldsAndIp: () -> Unit = {},
) {
    val brand = LocalAnikaBrandColors.current
    var showCustomForm by rememberSaveable { mutableStateOf(false) }
    var showPostProductForm by rememberSaveable { mutableStateOf(false) }
    var customTitle by rememberSaveable { mutableStateOf("") }
    var customSeller by rememberSaveable { mutableStateOf("") }
    var customPrice by rememberSaveable { mutableStateOf("") }

    var postTitle by rememberSaveable { mutableStateOf("") }
    var postSubtitle by rememberSaveable { mutableStateOf("") }
    var postPrice by rememberSaveable { mutableStateOf("") }
    var postSeller by rememberSaveable { mutableStateOf("Anika Incorporated") }
    var postUrl by rememberSaveable { mutableStateOf("") }
    var postCategory by rememberSaveable { mutableStateOf("DIGITAL_GOOD") }
    var postSource by rememberSaveable { mutableStateOf("Anika Store") }

    var recipientName by rememberSaveable { mutableStateOf("Leonard Garcia") }
    var shippingAddress by rememberSaveable { mutableStateOf("Elk Plain, WA") }

    val filteredProducts = remember(marketplaceState) {
        marketplaceState.filteredProducts()
    }
    val cartTotalUsd = cartItems.sumOf { it.lineTotalUsd }
    val cartCount = cartItems.sumOf { it.quantity }
    val cartEth = AnikaOnlineCatalog.usdToEthFormatted(cartTotalUsd, ethPriceUsd)
    val linkedToHubCount = remember(marketplaceState.postedProducts) {
        marketplaceState.postedProducts.count { it.isLinkedToAnikaHub }
    }
    val queuedSocialCount = remember(marketplaceState.postedProducts) {
        marketplaceState.postedProducts.count { it.isQueuedForSocial }
    }
    val stagedIpCount = remember(marketplaceState.postedProducts) {
        marketplaceState.postedProducts.count { it.isStagedInIpLedger }
    }
    val totalAdvisoryCap = remember(marketplaceState.postedProducts) {
        marketplaceState.totalAdvisoryCapacityUsd
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("online_checkout_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.6f)),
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
                                text = "ANIKA MARKETPLACE & ONLINE BUYING",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Posted Products & Anika Inc Interface",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Badge(containerColor = brand.emeraldContainer) {
                                Text(
                                    text = "POSTED: ${filteredProducts.size}",
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = "CART: $cartCount",
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = "Discover posted products across Anika Store, Strade Base 8453, Suno Music Posters, and Visual Worlds Vault. Link listings directly to Anika Inc Hub, queue promotional Reels, or settle with Base Wallet & Coinbase Pay.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val effectiveWallet = linkedWalletAddress?.takeIf { it.isNotBlank() }
                        ?: LeonardGarciaRegistry.COINBASE_PROFILE_ADDRESS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (linkedWalletAddress.isNullOrBlank()) {
                                "CB Profile: ${effectiveWallet.take(8)}…${effectiveWallet.takeLast(4)}"
                            } else {
                                "CB SDK: ${effectiveWallet.take(8)}…${effectiveWallet.takeLast(4)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = brand.emerald,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = onOpenCoinbaseProfile,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Profile")
                        }
                        if (linkedWalletAddress.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = onConnectWallet,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Link SDK")
                            }
                        }
                    }
                }
            }
        }

        // Anika Inc Interface Bridge Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anika_marketplace_interface_card"),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Hub, contentDescription = null, tint = brand.cyan)
                            Column {
                                Text(
                                    text = "ANIKA INC INTERFACE BRIDGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${marketplaceState.postedProducts.size} posted • $linkedToHubCount Hub • $queuedSocialCount Social • $stagedIpCount IP Vault",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Advisory Ref Capacity: $%,.2f USD (self-reported formula only)",
                                        totalAdvisoryCap,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    marketplaceState.lastAnikaSyncSummary?.let { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            modifier = Modifier.testTag("marketplace_anika_sync_summary"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenAnikaHub,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("marketplace_open_anika_hub_btn"),
                        ) {
                            Icon(Icons.Filled.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Anika Hub")
                        }
                        OutlinedButton(
                            onClick = onOpenWorldsAndIp,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("marketplace_open_worlds_btn"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Worlds & IP")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onSyncMarketplaceWithAnika,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.cyan,
                                contentColor = brand.onCyan,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_marketplace_anika_btn"),
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Anika Inc", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showPostProductForm = !showPostProductForm },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_post_product_form_btn"),
                        ) {
                            Icon(Icons.Filled.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showPostProductForm) "Hide Form" else "Post Product")
                        }
                    }

                    if (showPostProductForm) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Post a Product to Marketplace",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = postTitle,
                            onValueChange = { postTitle = it },
                            label = { Text("Product Title") },
                            placeholder = { Text("e.g. 528 Hz Master Stem Pack") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_product_title_input"),
                        )
                        OutlinedTextField(
                            value = postSubtitle,
                            onValueChange = { postSubtitle = it },
                            label = { Text("Product Description") },
                            placeholder = { Text("Details, rights, or shipping info") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_product_subtitle_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = postPrice,
                                onValueChange = { postPrice = it },
                                label = { Text("Price (USD)") },
                                placeholder = { Text("49.00") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("post_product_price_input"),
                            )
                            OutlinedTextField(
                                value = postSeller,
                                onValueChange = { postSeller = it },
                                label = { Text("Seller") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("post_product_seller_input"),
                            )
                        }
                        OutlinedTextField(
                            value = postUrl,
                            onValueChange = { postUrl = it },
                            label = { Text("Listing / Store URL (Optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_product_url_input"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnikaOnlineCatalog.categories.filter { it != "ALL" }.forEach { cat ->
                                FilterChip(
                                    selected = postCategory == cat,
                                    onClick = { postCategory = cat },
                                    label = { Text(cat.replace("_", " ")) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnikaOnlineCatalog.sources.filter { it != "ALL" }.forEach { src ->
                                FilterChip(
                                    selected = postSource == src,
                                    onClick = { postSource = src },
                                    label = { Text(src) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val parsedPrice = postPrice.trim().replace("$", "").replace(",", "").toDoubleOrNull() ?: 0.0
                                onPostMarketplaceProduct(
                                    postTitle,
                                    postSubtitle,
                                    parsedPrice,
                                    postCategory,
                                    postSeller,
                                    postUrl,
                                    postSource,
                                )
                                if (postTitle.isNotBlank() && parsedPrice > 0.0) {
                                    postTitle = ""
                                    postSubtitle = ""
                                    postPrice = ""
                                    postUrl = ""
                                    showPostProductForm = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.emerald,
                                contentColor = brand.onEmerald,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("submit_post_product_btn"),
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Publish Posted Product", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }

        lastReceipt?.let { receipt ->
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = brand.emeraldContainer,
                    border = BorderStroke(1.dp, brand.emerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_receipt_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald)
                            Text(
                                text = "${receipt.status} • ${receipt.orderId}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }
                        Text(
                            text = "${receipt.itemName} (${receipt.itemCount} item${if (receipt.itemCount == 1) "" else "s"}) — $${String.format(Locale.US, "%,.2f", receipt.totalUsd)} USD",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Rail: ${receipt.paymentMethod} • Recipient: ${receipt.shippingRecipient} (${receipt.shippingAddress})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Ref / Tx: ${receipt.txHash}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        receipt.externalRailUrl?.let { url ->
                            OutlinedButton(
                                onClick = { onOpenExternalUrl(url) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Payment / Receipt Verification")
                            }
                        }
                    }
                }
            }
        }

        if (cartItems.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_cart_card"),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = brand.cyan)
                                Text(
                                    text = "SHOPPING CART ($cartCount)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            TextButton(
                                onClick = onClearCart,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }

                        cartItems.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = line.item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "$%,.2f each", line.item.priceUsd),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onUpdateCartQuantity(line.item.id, -1) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                                    }
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    IconButton(
                                        onClick = { onUpdateCartQuantity(line.item.id, 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Order Total",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = String.format(Locale.US, "$%,.2f USD", cartTotalUsd),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                )
                                Text(
                                    text = String.format(Locale.US, "≈ %.5f ETH on Base", cartEth),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.cyan,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = recipientName,
                            onValueChange = { recipientName = it },
                            label = { Text("Recipient / Buyer Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = shippingAddress,
                            onValueChange = { shippingAddress = it },
                            label = { Text("Delivery City / Shipping Destination") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(
                            onClick = {
                                onProcessCartCheckout("Base Wallet (Coinbase SDK)", recipientName, shippingAddress)
                            },
                            enabled = !isProcessing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.emerald,
                                contentColor = brand.onEmerald,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("checkout_base_wallet_btn"),
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = brand.onEmerald)
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("Pay On-Chain via Base Wallet", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    onProcessCartCheckout("Coinbase Pay", recipientName, shippingAddress)
                                },
                                enabled = !isProcessing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("checkout_coinbase_pay_btn"),
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Coinbase Pay", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onProcessCartCheckout("Google Pay", recipientName, shippingAddress)
                                },
                                enabled = !isProcessing,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("checkout_google_pay_btn"),
                            ) {
                                Text("Google Pay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CUSTOM ONLINE STORE PURCHASE",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Add any external item or merchant link",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { showCustomForm = !showCustomForm },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(if (showCustomForm) "Hide" else "Create Order")
                        }
                    }

                    if (showCustomForm) {
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Item / Product Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customSeller,
                            onValueChange = { customSeller = it },
                            label = { Text("Online Store / Product URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customPrice,
                            onValueChange = { customPrice = it },
                            label = { Text("Amount (USD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val parsedPrice = customPrice.trim().replace("$", "").replace(",", "").toDoubleOrNull() ?: 0.0
                                if (customTitle.isNotBlank() && parsedPrice > 0.0) {
                                    onAddCustomPurchase(customTitle.trim(), customSeller.trim().ifBlank { "Online Merchant" }, parsedPrice)
                                    customTitle = ""
                                    customSeller = ""
                                    customPrice = ""
                                    showCustomForm = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.cyan,
                                contentColor = brand.onCyan,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Custom Item to Cart", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Marketplace Search & Filter Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = marketplaceState.searchQuery,
                    onValueChange = onSearchMarketplaceQuery,
                    label = { Text("Find Posted Products") },
                    placeholder = { Text("Search feazer burn, Anika, Strade, DAC, RWA...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search posted products")
                    },
                    trailingIcon = {
                        if (marketplaceState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchMarketplaceQuery("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marketplace_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = marketplaceState.onlyAnikaOfficial,
                        onClick = onToggleMarketplaceAnikaOnly,
                        label = { Text("Anika Official") },
                        leadingIcon = {
                            Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.cyanContainer,
                            selectedLabelColor = brand.cyan,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("marketplace_anika_only_chip"),
                    )
                    AnikaOnlineCatalog.categories.forEach { cat ->
                        val isSelected = marketplaceState.selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectMarketplaceCategory(cat) },
                            label = { Text(cat.replace("_", " ")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brand.emeraldContainer,
                                selectedLabelColor = brand.emerald,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("marketplace_cat_$cat"),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnikaOnlineCatalog.sources.forEach { src ->
                        val isSelected = marketplaceState.selectedSource == src
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectMarketplaceSource(src) },
                            label = { Text(if (src == "ALL") "All Sources" else src) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("marketplace_src_${src.replace(" ", "_")}"),
                        )
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marketplace_empty_state"),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "No posted products match your current filter.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedButton(
                            onClick = onResetMarketplaceFilters,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reset_marketplace_filters_btn"),
                        ) {
                            Text("Reset Marketplace Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                val item = product.item
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (product.isLinkedToAnikaHub) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marketplace_product_${product.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = product.sourceMarketplace,
                                    color = brand.cyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Badge(containerColor = brand.emeraldContainer) {
                                Text(
                                    text = product.postingStatus.replace("_", " "),
                                    color = brand.emerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (product.isAnikaOfficial) {
                                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = "ANIKA INC",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.seller} • ${product.postedAtUtc}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "IP-Liquidator Ref Cap: %d%% LTV • $%,.2f USD (self-reported)",
                                        product.advisoryLtvPercent,
                                        product.advisoryCapacityUsd,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.emerald,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "$%,.2f", item.priceUsd),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }

                        // Anika Inc Interface Actions: Link to Hub, Queue Social & Stage IP Vault
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onLinkProductToAnikaHub(product.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("link_hub_${product.id}"),
                            ) {
                                Icon(
                                    imageVector = if (product.isLinkedToAnikaHub) Icons.Filled.CheckCircle else Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = if (product.isLinkedToAnikaHub) brand.emerald else brand.cyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (product.isLinkedToAnikaHub) "In Anika Hub" else "Link to Hub",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = { onQueueProductForSocial(product.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("queue_social_${product.id}"),
                            ) {
                                Icon(
                                    imageVector = if (product.isQueuedForSocial) Icons.Filled.CheckCircle else Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = if (product.isQueuedForSocial) brand.emerald else brand.cyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (product.isQueuedForSocial) "Queued Reel" else "Queue Social",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onStageProductInIpLedger(product.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("stage_ip_${product.id}"),
                        ) {
                            Icon(
                                imageVector = if (product.isStagedInIpLedger) Icons.Filled.CheckCircle else Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = if (product.isStagedInIpLedger) brand.emerald else brand.cyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (product.isStagedInIpLedger) {
                                    "Staged in Anika IP Vault"
                                } else {
                                    "Stage in Anika IP Vault (${product.advisoryLtvPercent}% LTV)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Commerce Actions: Add to Cart & Buy Now
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onAddToCart(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_cart_${item.id}"),
                            ) {
                                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add to Cart")
                            }
                            Button(
                                onClick = {
                                    onAddToCart(item)
                                    onProcessCartCheckout("Coinbase Pay", recipientName, shippingAddress)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("buy_now_${item.id}"),
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Buy Now", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
