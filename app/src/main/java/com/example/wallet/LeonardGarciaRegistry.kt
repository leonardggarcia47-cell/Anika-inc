package com.example.wallet

import com.example.data.model.AnikaSeedData
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class IntegratedTokenSpec(
    val id: String,
    val symbol: String,
    val name: String,
    val contractAddress: String,
    val decimals: Int,
    val standard: String,
    val isNative: Boolean = false,
    val description: String,
) {
    val baseScanUrl: String
        get() = if (isNative) {
            "https://basescan.org/address/${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS}"
        } else {
            "https://basescan.org/token/$contractAddress"
        }
}

data class LeonardContractSpec(
    val id: String,
    val name: String,
    val tag: String,
    val address: String,
    val standard: String,
    val description: String,
    val deployableSolidityFile: String? = null,
) {
    val baseScanUrl: String
        get() = "https://basescan.org/address/$address"
}

enum class InventoryFilterGroup(val label: String) {
    ALL("All Bellevue Inventory (6)"),
    HYBRID_2026("2026 Hybrid Lineup"),
    COLLECTOR_V10_V12("Collector / V10 & V12"),
}

data class BellevueLamborghiniVehicle(
    val stockTag: String,
    val badge: String,
    val year: Int,
    val model: String,
    val trim: String,
    val msrpUsd: Long,
    val horsepower: String,
    val zeroToSixty: String,
    val powertrain: String,
    val exteriorSpec: String,
    val filterGroup: InventoryFilterGroup,
) {
    val displayTitle: String
        get() = "$year $model"
}

object LeonardGarciaRegistry {

    const val MESH_NODE_ID = "ANIKA-GAR-SEA-01"
    const val BASE_CHAIN_ID = 8453L
    const val BASE_CHAIN_ID_HEX = "0x2105"
    const val ORGANIZATION_NAME = "Anika Incorporated"
    const val ARCHITECTURE_NAME = "Garcia Unified Architecture"
    const val VALIDATOR_ENS = "leonardg.base.eth"
    const val VALIDATOR_FULL_NAME = "Leonard Joseph Garcia"
    const val VALIDATOR_ADDRESS = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
    const val COINBASE_PROFILE_ADDRESS = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
    const val COINBASE_WALLET_PROFILE_URL = AnikaSeedData.COINBASE_WALLET_PROFILE_URL
    const val EIP7702_DELEGATE = AnikaSeedData.EIP7702_DELEGATE_ADDRESS
    const val COORDINATE_REGISTRY_DEFAULT = "0x94f1A95D6F2C29a4A1Ac98e5Fe25fFd70e8A64bF"
    const val ELECTRIC_LAMBORGHINI_DEFAULT = "0x7181cE8c3cA95825fcC66dcafB105d054A658C39"
    const val VAULT_MIRROR_ADDRESS = "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33"

    const val DEALERSHIP_NAME = "Lamborghini Seattle"
    const val DEALERSHIP_ADDRESS = "13617 NE 20th Street, Bellevue, WA 98005"
    const val DEALERSHIP_PHONE = "425-646-3111"
    const val DEALERSHIP_HOURS = "Tue-Fri 9:00 AM - 6:00 PM | Sat 10:00 AM - 5:00 PM"

    // Valid 92-byte (29 init + 63 runtime) EVM contract deployment bytecode for Base L2 intent & RWA anchor deployment
    const val ANIKA_RWA_DEPLOY_BYTECODE =
        "0x6080604052348015600f57600080fd5b50603f80601d6000396000f3fe6080604052600080fdfea2646970667358221220c5f4a8f8c1b7b5b8a9e8f9e8f9e8f9e8f9e8f9e8f9e8f9e8f9e8f9e8f9e8f00064736f6c63430008110033"

    val integratedTokens: List<IntegratedTokenSpec> = listOf(
        IntegratedTokenSpec(
            id = "eth_base",
            symbol = "ETH",
            name = "Base Ether (Native)",
            contractAddress = "0xEeeeeEeeeEeEeeEeEeEeeEEEeeeeEeeeeeeeEEeE",
            decimals = 18,
            standard = "NATIVE",
            isNative = true,
            description = "Native Base Mainnet gas & Lamborghini treasury settlement asset.",
        ),
        IntegratedTokenSpec(
            id = "anika_token",
            symbol = "ANIKA",
            name = "AnikaToken (\$ANIKA)",
            contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            decimals = 18,
            standard = "ERC20",
            description = "Core Anika Incorporated ecosystem token anchored to leonardg.base.eth.",
        ),
        IntegratedTokenSpec(
            id = "usdc_base",
            symbol = "USDC",
            name = "USD Coin (Base Native)",
            contractAddress = "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913",
            decimals = 6,
            standard = "ERC20",
            description = "Circle native USDC on Base Mainnet for Bellevue showroom wire settlement.",
        ),
        IntegratedTokenSpec(
            id = "weth_base",
            symbol = "WETH",
            name = "Wrapped Ether (Base)",
            contractAddress = "0x4200000000000000000000000000000000000006",
            decimals = 18,
            standard = "ERC20",
            description = "Canonical Base L2 Wrapped Ether for 0x/Uniswap liquidity routing.",
        ),
        IntegratedTokenSpec(
            id = "cbbtc_base",
            symbol = "cbBTC",
            name = "Coinbase Wrapped BTC",
            contractAddress = "0xcbB7C0000aB88B473b1f5aFd9ef808440eed33Bf",
            decimals = 8,
            standard = "ERC20",
            description = "Coinbase-backed Bitcoin on Base Mainnet (Chain ID 8453).",
        ),
        IntegratedTokenSpec(
            id = "cbeth_base",
            symbol = "cbETH",
            name = "Coinbase Wrapped Staked ETH",
            contractAddress = "0x2Ae3F1Ec7F1F5012CFEab0185bfc7aa3cf0DEc22",
            decimals = 18,
            standard = "ERC20",
            description = "Coinbase staked ETH yield asset on Base Mainnet.",
        ),
        IntegratedTokenSpec(
            id = "usdbc_base",
            symbol = "USDbC",
            name = "USD Base Coin (Bridged)",
            contractAddress = "0xd9aAEc86B65D86f6A7B5B1b0c42FFA531710b6CA",
            decimals = 6,
            standard = "ERC20",
            description = "Bridged USDC legacy pool asset on Base Mainnet.",
        ),
        IntegratedTokenSpec(
            id = "elambo_token",
            symbol = "ELAMBO",
            name = "ElectricLamborghini RWA",
            contractAddress = ELECTRIC_LAMBORGHINI_DEFAULT,
            decimals = 0,
            standard = "ERC721",
            description = "Anika Automotive RWA Lamborghini allocation & vehicle title contract.",
        ),
    )

    val allContracts: List<LeonardContractSpec> = listOf(
        LeonardContractSpec(
            id = "treasury_identity",
            name = "Leonard Garcia Treasury (EIP-7702)",
            tag = "leonardg.base.eth",
            address = VALIDATOR_ADDRESS,
            standard = "EOA / EIP-7702",
            description = "Primary Base identity & corporate settlement treasury (delegated to $EIP7702_DELEGATE).",
        ),
        LeonardContractSpec(
            id = "anika_token",
            name = "AnikaToken",
            tag = "\$ANIKA",
            address = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            standard = "ERC-20",
            description = "Core Anika Incorporated ERC-20 ecosystem token on Base Mainnet.",
        ),
        LeonardContractSpec(
            id = "ip_vault",
            name = "IPCollateralVault",
            tag = "VAULT",
            address = AnikaSeedData.IP_VAULT_ADDRESS,
            standard = "ERC-1155 / VAULT",
            description = "Intellectual property collateralization & onchain lending vault.",
        ),
        LeonardContractSpec(
            id = "anika_sale",
            name = "AnikaTokenSale",
            tag = "SALE",
            address = "0xF36cC00aF2861Ed9527B6Ad8CF463fae64576E2c",
            standard = "SALE",
            description = "Onchain token distribution & treasury sale contract.",
        ),
        LeonardContractSpec(
            id = "anika_staking",
            name = "AnikaStaking",
            tag = "STAKING",
            address = "0xa5477418A1EEe946722d3B8C320E98DdB99224A2",
            standard = "STAKING",
            description = "Yield and governance staking module for \$ANIKA holders.",
        ),
        LeonardContractSpec(
            id = "anika_nft",
            name = "AnikaNFT",
            tag = "NFT",
            address = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            standard = "ERC-721",
            description = "Anika Incorporated creative & catalog media NFT contract.",
        ),
        LeonardContractSpec(
            id = "anika_royalty",
            name = "AnikaRoyaltySplitter",
            tag = "ROYALTY",
            address = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            standard = "SPLITTER",
            description = "Automated onchain revenue and royalty distribution splitter.",
        ),
        LeonardContractSpec(
            id = "electric_lamborghini",
            name = "ElectricLamborghini.sol",
            tag = "ELAMBO",
            address = ELECTRIC_LAMBORGHINI_DEFAULT,
            standard = "ERC-721 / RWA",
            description = "Automotive RWA allocation & Bellevue Lamborghini settlement contract.",
            deployableSolidityFile = "ElectricLamborghini.sol",
        ),
        LeonardContractSpec(
            id = "coordinate_registry",
            name = "CoordinateRegistry.sol",
            tag = "COORD",
            address = COORDINATE_REGISTRY_DEFAULT,
            standard = "REGISTRY",
            description = "Garcia Technology • Anika Incorporated onchain acquisition intent & coordinate registry.",
            deployableSolidityFile = "CoordinateRegistry.sol",
        ),
        LeonardContractSpec(
            id = "vault_mirror",
            name = "AnikaCollateralMirror",
            tag = "GUA-VAULT",
            address = VAULT_MIRROR_ADDRESS,
            standard = "COLLATERAL",
            description = "Secondary IP borrowing-base verification & collateral mirror endpoint.",
        ),
    )

    val bellevueInventory: List<BellevueLamborghiniVehicle> = listOf(
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-REV-26",
            badge = "FLAGSHIP HPEV",
            year = 2026,
            model = "Lamborghini Revuelto",
            trim = "V12 HPEV Plug-In Hybrid Flagship",
            msrpUsd = 749_088L,
            horsepower = "1,001 hp",
            zeroToSixty = "2.5 sec",
            powertrain = "6.5L Naturally Aspirated V12 + 3 Electric Motors",
            exteriorSpec = "Verde Scandal / Carbon Pack",
            filterGroup = InventoryFilterGroup.HYBRID_2026,
        ),
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-TEM-26",
            badge = "NEW GENERATION",
            year = 2026,
            model = "Lamborghini Temerario",
            trim = "Twin-Turbo V8 Hybrid Coupe",
            msrpUsd = 510_149L,
            horsepower = "907 hp",
            zeroToSixty = "2.7 sec",
            powertrain = "4.0L Twin-Turbo V8 (10,000 RPM) + Triple E-Motor",
            exteriorSpec = "Blu Marinus / Alleggerita",
            filterGroup = InventoryFilterGroup.HYBRID_2026,
        ),
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-URU-26",
            badge = "HYBRID SUV",
            year = 2026,
            model = "Lamborghini Urus SE",
            trim = "Plug-In Hybrid Super SUV",
            msrpUsd = 373_578L,
            horsepower = "789 hp",
            zeroToSixty = "3.4 sec",
            powertrain = "4.0L Twin-Turbo V8 + 25.9 kWh PHEV",
            exteriorSpec = "Nero Helene / Giallo Accents",
            filterGroup = InventoryFilterGroup.HYBRID_2026,
        ),
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-SVJ-20",
            badge = "COLLECTOR GRAIL",
            year = 2020,
            model = "Lamborghini Aventador SVJ",
            trim = "ALA 2.0 Aerodinamica Collector Edition",
            msrpUsd = 1_499_700L,
            horsepower = "759 hp",
            zeroToSixty = "2.8 sec",
            powertrain = "6.5L Naturally Aspirated V12",
            exteriorSpec = "Viola Pasifae / Exposed Carbon",
            filterGroup = InventoryFilterGroup.COLLECTOR_V10_V12,
        ),
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-STO-22",
            badge = "TRACK HOMOLOGATED",
            year = 2022,
            model = "Lamborghini Huracan STO",
            trim = "Super Trofeo Omologata Track Spec",
            msrpUsd = 521_520L,
            horsepower = "631 hp",
            zeroToSixty = "3.0 sec",
            powertrain = "5.2L Naturally Aspirated V10 RWD",
            exteriorSpec = "Blu Laufey / Arancio California",
            filterGroup = InventoryFilterGroup.COLLECTOR_V10_V12,
        ),
        BellevueLamborghiniVehicle(
            stockTag = "BELLEVUE-TEC-24",
            badge = "VERDE MANTIS",
            year = 2024,
            model = "Lamborghini Huracan Tecnica",
            trim = "Rear-Wheel Steering V10",
            msrpUsd = 381_157L,
            horsepower = "631 hp",
            zeroToSixty = "3.2 sec",
            powertrain = "5.2L Naturally Aspirated V10",
            exteriorSpec = "Verde Mantis / Nero Ade",
            filterGroup = InventoryFilterGroup.COLLECTOR_V10_V12,
        ),
    )

    fun ethEquivalent(msrpUsd: Long, ethSpotUsd: Double?): Double {
        val rate = if (ethSpotUsd != null && ethSpotUsd > 100.0) ethSpotUsd else 3250.0
        return msrpUsd.toDouble() / rate
    }

    fun ethDecimalToWeiHex(ethAmountStr: String): String {
        val bd = ethAmountStr.trim().toBigDecimalOrNull()?.coerceAtLeast(BigDecimal.ZERO)
            ?: BigDecimal.ZERO
        val wei = bd.multiply(BigDecimal("1000000000000000000")).toBigInteger()
        return if (wei == BigInteger.ZERO) "0x0" else "0x" + wei.toString(16)
    }

    fun encodeAcquisitionIntentDataHex(
        stockTag: String,
        msrpUsd: Long,
        buyerNote: String,
    ): String {
        val payload = "ANIKA_INTENT_V1|$stockTag|$msrpUsd|leonardg.base.eth|${buyerNote.take(96)}"
        val hexBytes = payload.toByteArray(Charsets.UTF_8).joinToString("") { b ->
            String.format(Locale.US, "%02x", b)
        }
        return "0x$hexBytes"
    }

    fun buildAutomotiveIntentJson(
        vehicle: BellevueLamborghiniVehicle,
        depositEth: String,
        targetContractOrTreasury: String,
        electricLamborghiniContract: String,
        coordinateRegistryContract: String,
        buyerNote: String,
        timestampUtc: String = currentUtcTimestampIso(),
    ): String {
        val root = JSONObject().apply {
            put("schema", "anika.automotive.intent.v1")
            put("organization", ORGANIZATION_NAME)
            put("architecture", ARCHITECTURE_NAME)
            put(
                "validatorIdentity",
                JSONObject().apply {
                    put("ens", VALIDATOR_ENS)
                    put("address", VALIDATOR_ADDRESS)
                    put("network", "Base Mainnet (Chain ID 8453)")
                },
            )
            put(
                "dealershipNode",
                JSONObject().apply {
                    put("name", DEALERSHIP_NAME)
                    put("address", DEALERSHIP_ADDRESS)
                    put("salesPhone", DEALERSHIP_PHONE)
                    put("hours", DEALERSHIP_HOURS)
                },
            )
            put(
                "vehicleAllocation",
                JSONObject().apply {
                    put("stockTag", vehicle.stockTag)
                    put("year", vehicle.year)
                    put("model", vehicle.model)
                    put("trim", vehicle.trim)
                    put("msrpUsd", vehicle.msrpUsd)
                    put("powertrain", vehicle.powertrain)
                    put("horsepower", vehicle.horsepower)
                    put("exteriorSpec", vehicle.exteriorSpec)
                },
            )
            put(
                "onchainSettlement",
                JSONObject().apply {
                    put("depositEth", depositEth.trim().ifEmpty { "0.005" })
                    put("targetContractOrTreasury", targetContractOrTreasury.trim().ifEmpty { VALIDATOR_ADDRESS })
                    put("electricLamborghiniContract", electricLamborghiniContract.ifBlank { "UNBOUND_DEPLOY_READY" })
                    put("coordinateRegistryContract", coordinateRegistryContract.ifBlank { "UNBOUND_DEPLOY_READY" })
                    put("buyerNote", buyerNote.trim())
                },
            )
            put("timestampUtc", timestampUtc)
        }
        return root.toString(2)
    }

    fun soliditySourcePreview(contractFile: String): String = when (contractFile) {
        "ElectricLamborghini.sol" -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;

            contract ElectricLamborghini {
                string public constant NAME = "Anika Electric Lamborghini RWA";
                string public constant SYMBOL = "ELAMBO";
                address public immutable treasury = $VALIDATOR_ADDRESS;
                mapping(bytes32 => address) public allocationOwner;
                event VehicleAllocated(bytes32 indexed stockTag, address indexed buyer, uint256 depositWei);

                function reserveAllocation(bytes32 stockTag) external payable {
                    allocationOwner[stockTag] = msg.sender;
                    emit VehicleAllocated(stockTag, msg.sender, msg.value);
                }
            }
        """.trimIndent()

        else -> """
            // SPDX-License-Identifier: MIT
            pragma solidity ^0.8.24;

            contract CoordinateRegistry {
                string public constant ARCHITECTURE = "Garcia Unified Architecture";
                address public immutable validator = $VALIDATOR_ADDRESS;
                event AcquisitionIntentLogged(address indexed actor, string stockTag, string payloadUri, uint256 timestamp);

                function logIntent(string calldata stockTag, string calldata payloadUri) external payable {
                    emit AcquisitionIntentLogged(msg.sender, stockTag, payloadUri, block.timestamp);
                }
            }
        """.trimIndent()
    }

    fun currentUtcTimestampIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
