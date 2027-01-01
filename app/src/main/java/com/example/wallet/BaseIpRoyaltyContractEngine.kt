package com.example.wallet

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.crypto.Keys
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

private const val BASE_IP_PREFS = "anika_base_ip_royalty_v1"
private const val KEY_DEPLOY_RECORDS = "base_ip_deploy_chain_json"
private const val KEY_ROYALTY_SPLITS = "base_ip_royalty_splits_json"

const val BASE_MAINNET_CHAIN_ID = 8453L
const val BASE_MAINNET_CHAIN_HEX = "0x2105"
const val BASE_IP_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class BaseIpContractKind(
    val shortCode: String,
    val label: String,
    val standardLabel: String,
    val fileName: String,
    val defaultSymbol: String,
) {
    ERC721_IP_ROYALTY(
        shortCode = "IP721",
        label = "IP Token (ERC-721 + ERC-2981)",
        standardLabel = "ERC-721 / ERC-2981",
        fileName = "AnikaBaseIpToken.sol",
        defaultSymbol = "ANIKAIP",
    ),
    ERC20_IP_UTILITY(
        shortCode = "IP20",
        label = "IP Fractional Token (ERC-20)",
        standardLabel = "ERC-20 / Base 8453",
        fileName = "AnikaIpEcosystemToken.sol",
        defaultSymbol = "ANIKA",
    ),
    ROYALTY_SPLITTER(
        shortCode = "SPLIT",
        label = "Multi-Party Royalty Splitter",
        standardLabel = "Pull Payment Splitter",
        fileName = "AnikaRoyaltySplitter8453.sol",
        defaultSymbol = "SPLIT",
    ),
}

data class RoyaltyRecipient(
    val label: String,
    val walletAddress: String,
    val shareBps: Int, // 10000 = 100.00%
)

data class RoyaltyDistributionPreview(
    val salePriceEth: BigDecimal,
    val royaltyBps: Int,
    val royaltyPoolEth: BigDecimal,
    val royaltyPoolUsd: Double,
    val totalSplitBps: Int,
    val isBalanced: Boolean,
    val lines: List<RoyaltyLinePayout>,
)

data class RoyaltyLinePayout(
    val label: String,
    val walletAddress: String,
    val shareBps: Int,
    val payoutEth: BigDecimal,
    val payoutUsd: Double,
)

data class BaseContractDeployRecord(
    val recordId: String,
    val kind: BaseIpContractKind,
    val contractName: String,
    val symbol: String,
    val chainId: Long,
    val deployerAddress: String,
    val predictedAddress: String,
    val deployedAddress: String,
    val txHash: String,
    val royaltyBps: Int,
    val linkedPermissionId: String,
    val deployNonce: Long,
    val soliditySource: String,
    val abiJson: String,
    val callPayloadJson: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class BaseLiveRpcSnapshot(
    val chainId: Long,
    val gasGwei: Double,
    val deployerNonce: Long,
    val deployerBalanceEth: String,
    val predictedCreateAddress: String,
    val contractHasBytecode: Boolean,
    val rpcEndpoint: String,
    val checkedAtUtc: String,
)

object BaseIpRoyaltyContractEngine {

    const val NOTICE =
        "Smart contract deployment, ERC-2981 royalty encoding, and live Base Mainnet (Chain ID 8453) RPC inspection tools. " +
            "Transactions are never signed silently inside the app — always review calldata, gas, and owner address in Coinbase Wallet or your signer before broadcast."

    private val ADDRESS_REGEX = Regex("^0x[a-fA-F0-9]{40}$")
    private val WEI_PER_ETH = BigDecimal("1000000000000000000")
    private val WEI_PER_GWEI = BigDecimal("1000000000")

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun isValidAddress(raw: String): Boolean =
        ADDRESS_REGEX.matches(raw.trim()) &&
            !raw.trim().equals("0x0000000000000000000000000000000000000000", ignoreCase = true)

    fun normalizeAddress(raw: String): String {
        val trimmed = raw.trim()
        return if (ADDRESS_REGEX.matches(trimmed)) {
            runCatching { Keys.toChecksumAddress(trimmed) }.getOrDefault(trimmed)
        } else {
            LeonardGarciaRegistry.VALIDATOR_ADDRESS
        }
    }

    /** Real EVM 4-byte function selector: keccak256(signature)[0..4]. */
    fun functionSelector(signature: String): String {
        val digest = Hash.sha3(signature.toByteArray(Charsets.UTF_8))
        return "0x" + Numeric.toHexStringNoPrefix(digest.copyOfRange(0, 4))
    }

    private fun padAddressWord(address: String): String =
        address.trim().removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')

    private fun padUintWord(value: BigInteger): String {
        val safe = if (value < BigInteger.ZERO) BigInteger.ZERO else value
        return safe.toString(16).padStart(64, '0')
    }

    private fun encodeDynamicString(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val lenWord = padUintWord(BigInteger.valueOf(bytes.size.toLong()))
        val hex = Numeric.toHexStringNoPrefix(bytes)
        val padLen = if (hex.length % 64 == 0) 0 else 64 - (hex.length % 64)
        return lenWord + hex + "0".repeat(padLen)
    }

    /** Encodes ERC-2981 `royaltyInfo(uint256,uint256)` calldata. */
    fun encodeRoyaltyInfoCalldata(tokenId: BigInteger, salePriceWei: BigInteger): String =
        functionSelector("royaltyInfo(uint256,uint256)") + padUintWord(tokenId) + padUintWord(salePriceWei)

    /** Encodes `setDefaultRoyalty(address,uint96)` calldata (bps capped 0..2500). */
    fun encodeSetDefaultRoyaltyCalldata(receiver: String, feeNumeratorBps: Int): String {
        val safeBps = feeNumeratorBps.coerceIn(0, 2500)
        return functionSelector("setDefaultRoyalty(address,uint96)") +
            padAddressWord(normalizeAddress(receiver)) +
            padUintWord(BigInteger.valueOf(safeBps.toLong()))
    }

    /** Encodes `mintIpAsset(address,string,uint96)` calldata for AnikaBaseIpToken. */
    fun encodeMintIpAssetCalldata(recipient: String, metadataUri: String, royaltyBps: Int): String {
        val selector = functionSelector("mintIpAsset(address,string,uint96)")
        val addrWord = padAddressWord(normalizeAddress(recipient))
        val offsetWord = padUintWord(BigInteger.valueOf(96L)) // 3 head words * 32 bytes
        val bpsWord = padUintWord(BigInteger.valueOf(royaltyBps.coerceIn(0, 2500).toLong()))
        val uriDynamic = encodeDynamicString(metadataUri.trim())
        return selector + addrWord + offsetWord + bpsWord + uriDynamic
    }

    /** Encodes `transfer(address,uint256)` calldata for ERC-20 IP tokens. */
    fun encodeErc20TransferCalldata(to: String, amountUnits: BigInteger): String =
        functionSelector("transfer(address,uint256)") + padAddressWord(normalizeAddress(to)) + padUintWord(amountUnits)

    /** Encodes `configureSplits(address[],uint256[])` calldata for AnikaRoyaltySplitter8453. */
    fun encodeConfigureSplitsCalldata(recipients: List<RoyaltyRecipient>): String {
        val selector = functionSelector("configureSplits(address[],uint256[])")
        val n = recipients.size
        val addrArrayOffset = 64L
        val bpsArrayOffset = addrArrayOffset + 32L + (n * 32L)
        val addrBlock = buildString {
            append(padUintWord(BigInteger.valueOf(n.toLong())))
            recipients.forEach { append(padAddressWord(normalizeAddress(it.walletAddress))) }
        }
        val bpsBlock = buildString {
            append(padUintWord(BigInteger.valueOf(n.toLong())))
            recipients.forEach { append(padUintWord(BigInteger.valueOf(it.shareBps.coerceAtLeast(0).toLong()))) }
        }
        return selector +
            padUintWord(BigInteger.valueOf(addrArrayOffset)) +
            padUintWord(BigInteger.valueOf(bpsArrayOffset)) +
            addrBlock +
            bpsBlock
    }

    /** Builds standard Base Mainnet (8453) JSON-RPC eth_sendTransaction payload for wallet signing. */
    fun buildWalletSendTxPayload(
        fromAddress: String,
        toAddress: String?,
        dataHex: String,
        valueWeiHex: String = "0x0",
    ): String {
        val tx = JSONObject().apply {
            put("chainId", BASE_MAINNET_CHAIN_HEX)
            put("chainIdDecimal", BASE_MAINNET_CHAIN_ID)
            put("from", normalizeAddress(fromAddress))
            if (!toAddress.isNullOrBlank()) put("to", normalizeAddress(toAddress))
            put("value", valueWeiHex)
            put("data", dataHex.trim().let { if (it.startsWith("0x")) it else "0x$it" })
        }
        return JSONObject()
            .put("method", "eth_sendTransaction")
            .put("params", JSONArray().put(tx))
            .toString(2)
    }

    /** Encodes `approve(address,uint256)` calldata for ERC-20 IP tokens. */
    fun encodeErc20ApproveCalldata(spender: String, amountUnits: BigInteger): String =
        functionSelector("approve(address,uint256)") + padAddressWord(normalizeAddress(spender)) + padUintWord(amountUnits)

    /** Encodes `distribute()` calldata for AnikaRoyaltySplitter8453. */
    fun encodeDistributeRoyaltiesCalldata(): String =
        functionSelector("distribute()")

    /** Encodes `release(address)` calldata for pull-based royalty splitters. */
    fun encodeReleasePullRoyaltyCalldata(payee: String): String =
        functionSelector("release(address)") + padAddressWord(normalizeAddress(payee))

    data class BaseCreate2Prediction(
        val deployer: String,
        val saltHex32: String,
        val initCodeHashHex: String,
        val predictedAddress: String,
    )

    data class BaseDeployCostEstimate(
        val byteLength: Int,
        val estimatedGasUnits: Long,
        val baseFeeGwei: Double,
        val priorityFeeGwei: Double,
        val totalFeeGwei: Double,
        val estimatedEth: BigDecimal,
        val estimatedUsd: Double,
        val withinEip170Limit: Boolean,
        val summary: String,
    )

    /** Deterministic EVM CREATE2 predictor: keccak256(0xff ++ sender[20] ++ salt[32] ++ keccak256(initCode)[32])[12..32]. */
    fun predictCreate2Address(
        deployerAddress: String,
        saltLabelOrHex: String,
        initCodeHex: String,
    ): BaseCreate2Prediction {
        val safeDeployer = normalizeAddress(deployerAddress)
        val deployerBytes = Numeric.hexStringToByteArray(safeDeployer)
        val cleanSalt = saltLabelOrHex.trim()
        val saltBytes = if (Regex("^0x[a-fA-F0-9]{64}$").matches(cleanSalt)) {
            Numeric.hexStringToByteArray(cleanSalt)
        } else {
            Hash.sha3(cleanSalt.ifBlank { "anika-base-8453" }.toByteArray(Charsets.UTF_8))
        }
        val cleanInit = initCodeHex.trim().let { if (it.startsWith("0x")) it else "0x$it" }
        val initBytes = runCatching { Numeric.hexStringToByteArray(cleanInit) }
            .getOrElse { ByteArray(0) }
        val initCodeHash = Hash.sha3(initBytes)
        val preimage = ByteArray(1 + 20 + 32 + 32)
        preimage[0] = 0xFF.toByte()
        System.arraycopy(deployerBytes, 0, preimage, 1, 20)
        System.arraycopy(saltBytes, 0, preimage, 21, 32)
        System.arraycopy(initCodeHash, 0, preimage, 53, 32)
        val rawAddr = Hash.sha3(preimage).copyOfRange(12, 32)
        val checksum = Keys.toChecksumAddress("0x" + Numeric.toHexStringNoPrefix(rawAddr))
        return BaseCreate2Prediction(
            deployer = safeDeployer,
            saltHex32 = "0x" + Numeric.toHexStringNoPrefix(saltBytes),
            initCodeHashHex = "0x" + Numeric.toHexStringNoPrefix(initCodeHash),
            predictedAddress = checksum,
        )
    }

    /** Estimates Base Mainnet EIP-1559 deployment gas & USD cost and checks EIP-170 contract size cap. */
    fun estimateDeploymentCost(
        initCodeHex: String,
        baseFeeGwei: Double = 0.008,
        priorityFeeGwei: Double = 0.002,
        ethUsdPrice: Double = 2500.0,
    ): BaseDeployCostEstimate {
        val clean = initCodeHex.trim().removePrefix("0x").removePrefix("0X")
        val byteLen = clean.length / 2
        val safeBase = baseFeeGwei.coerceAtLeast(0.0001)
        val safePrio = priorityFeeGwei.coerceAtLeast(0.0001)
        val totalGwei = safeBase + safePrio
        val gasUnits = 53_000L + (byteLen.toLong() * 200L) + 21_000L
        val costWei = BigDecimal.valueOf(gasUnits)
            .multiply(BigDecimal.valueOf(totalGwei))
            .multiply(WEI_PER_GWEI)
        val costEth = costWei.divide(WEI_PER_ETH, 9, RoundingMode.HALF_UP)
        val safeUsd = if (ethUsdPrice > 0.0) ethUsdPrice else 2500.0
        val costUsd = ((costEth.toDouble() * safeUsd) * 10_000.0).toLong() / 10_000.0
        val withinCap = byteLen in 1..49_152
        val summary = "InitCode=${byteLen}B (${if (withinCap) "EIP-170 OK" else "CHECK SIZE"}) • Est.Gas=$gasUnits • ${costEth.toPlainString()} ETH (~$${String.format(Locale.US, "%.4f", costUsd)})"
        return BaseDeployCostEstimate(
            byteLength = byteLen,
            estimatedGasUnits = gasUnits,
            baseFeeGwei = safeBase,
            priorityFeeGwei = safePrio,
            totalFeeGwei = totalGwei,
            estimatedEth = costEth,
            estimatedUsd = costUsd,
            withinEip170Limit = withinCap,
            summary = summary,
        )
    }

    /** Appends ABI-encoded (address owner, uint96 royaltyBps) constructor args to init bytecode. */
    fun appendOwnerRoyaltyConstructorArgs(
        baseInitCodeHex: String,
        ownerAddress: String,
        royaltyBps: Int,
    ): String {
        val cleanBase = baseInitCodeHex.trim().let { if (it.startsWith("0x")) it else "0x$it" }
        val argsHex = padAddressWord(normalizeAddress(ownerAddress)) +
            padUintWord(BigInteger.valueOf(royaltyBps.coerceIn(0, 2500).toLong()))
        return cleanBase + argsHex
    }

    /** Exports an end-to-end Base Mainnet (8453) smart contract deployment artifact bundle JSON. */
    fun buildBaseDeploymentPackageJson(
        kind: BaseIpContractKind,
        contractName: String,
        symbol: String,
        deployerAddress: String,
        nonce: Long,
        saltLabel: String,
        royaltyBps: Int,
        recipients: List<RoyaltyRecipient>,
        ethUsdPrice: Double = 2500.0,
    ): String {
        val safeDeployer = normalizeAddress(deployerAddress)
        val safeBps = royaltyBps.coerceIn(0, 2500)
        val solidity = buildSoliditySource(kind, contractName, symbol, safeDeployer, safeBps, recipients)
        val abi = buildAbiJson(kind, contractName, symbol)
        val initCode = appendOwnerRoyaltyConstructorArgs(
            baseInitCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
            ownerAddress = safeDeployer,
            royaltyBps = safeBps,
        )
        val createAddr = SmartContractDeploySkillEngine.predictCreateAddress(safeDeployer, nonce.coerceAtLeast(0L))
        val create2 = predictCreate2Address(safeDeployer, saltLabel, initCode)
        val fee = estimateDeploymentCost(initCode, ethUsdPrice = ethUsdPrice)
        val txJson = buildWalletSendTxPayload(fromAddress = safeDeployer, toAddress = null, dataHex = initCode)
        return JSONObject().apply {
            put("schema", "anika.base8453.contract.deploy.package.v1")
            put("chainId", BASE_MAINNET_CHAIN_ID)
            put("chainHex", BASE_MAINNET_CHAIN_HEX)
            put("kind", kind.name)
            put("contractName", contractName)
            put("symbol", symbol)
            put("deployer", safeDeployer)
            put("nonce", nonce.coerceAtLeast(0L))
            put("predictedCreateAddress", createAddr)
            put("predictedCreate2Address", create2.predictedAddress)
            put("create2SaltHex32", create2.saltHex32)
            put("initCodeHash", create2.initCodeHashHex)
            put("royaltyBps", safeBps)
            put("estimatedGasUnits", fee.estimatedGasUnits)
            put("estimatedEth", fee.estimatedEth.toPlainString())
            put("estimatedUsd", fee.estimatedUsd)
            put("withinEip170Limit", fee.withinEip170Limit)
            put("soliditySha256", sha256Hex(solidity))
            put("abi", JSONObject(abi))
            put("sendTransactionPayload", JSONObject(txJson))
            put("baseScanDeployerUrl", baseScanAddressUrl(safeDeployer))
        }.toString(2)
    }

    fun defaultRoyaltyRecipients(ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS): List<RoyaltyRecipient> {
        val owner = normalizeAddress(ownerAddress)
        return listOf(
            RoyaltyRecipient("Lead Creator / Rights Holder", owner, 5000),
            RoyaltyRecipient("Anika Inc. Treasury", LeonardGarciaRegistry.VALIDATOR_ADDRESS, 3000),
            RoyaltyRecipient("Production & Engineering Pool", owner, 2000),
        )
    }

    fun calculateRoyaltyDistribution(
        salePriceEth: BigDecimal,
        royaltyBps: Int,
        ethUsdPrice: Double,
        recipients: List<RoyaltyRecipient>,
    ): RoyaltyDistributionPreview {
        val safePrice = salePriceEth.max(BigDecimal.ZERO)
        val safeRoyaltyBps = royaltyBps.coerceIn(0, 2500)
        val poolEth = safePrice
            .multiply(BigDecimal.valueOf(safeRoyaltyBps.toLong()))
            .divide(BigDecimal.valueOf(10_000L), 8, RoundingMode.HALF_UP)
        val safeEthUsd = if (ethUsdPrice > 0.0) ethUsdPrice else 2500.0
        val totalSplitBps = recipients.sumOf { it.shareBps.coerceAtLeast(0) }
        val balanced = totalSplitBps == 10_000
        val lines = recipients.map { r ->
            val bps = r.shareBps.coerceAtLeast(0)
            val payoutEth = poolEth
                .multiply(BigDecimal.valueOf(bps.toLong()))
                .divide(BigDecimal.valueOf(10_000L), 8, RoundingMode.HALF_UP)
            RoyaltyLinePayout(
                label = r.label,
                walletAddress = normalizeAddress(r.walletAddress),
                shareBps = bps,
                payoutEth = payoutEth,
                payoutUsd = payoutEth.toDouble() * safeEthUsd,
            )
        }
        return RoyaltyDistributionPreview(
            salePriceEth = safePrice,
            royaltyBps = safeRoyaltyBps,
            royaltyPoolEth = poolEth,
            royaltyPoolUsd = poolEth.toDouble() * safeEthUsd,
            totalSplitBps = totalSplitBps,
            isBalanced = balanced,
            lines = lines,
        )
    }

    fun buildSoliditySource(
        kind: BaseIpContractKind,
        contractName: String,
        symbol: String,
        ownerAddress: String,
        royaltyBps: Int,
        recipients: List<RoyaltyRecipient>,
    ): String {
        val safeOwner = normalizeAddress(ownerAddress)
        val safeName = contractName.trim().replace(Regex("[^A-Za-z0-9_]"), "").ifBlank { kind.fileName.removeSuffix(".sol") }
        val safeSym = symbol.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").ifBlank { kind.defaultSymbol }
        val safeBps = royaltyBps.coerceIn(0, 2500)

        return when (kind) {
            BaseIpContractKind.ERC721_IP_ROYALTY -> """
                // SPDX-License-Identifier: MIT
                pragma solidity ^0.8.24;

                /// @title $safeName — Base Mainnet (Chain ID 8453) IP Token + ERC-2981 Royalties
                contract $safeName {
                    string public constant name = "$safeName";
                    string public constant symbol = "$safeSym";
                    address public immutable owner = $safeOwner;
                    address public defaultRoyaltyReceiver = $safeOwner;
                    uint96 public defaultRoyaltyBps = $safeBps; // max 2500 (25%)
                    uint256 public nextTokenId = 1;

                    mapping(uint256 => address) public ownerOf;
                    mapping(uint256 => string) public tokenURI;
                    mapping(uint256 => address) private _tokenRoyaltyReceiver;
                    mapping(uint256 => uint96) private _tokenRoyaltyBps;

                    event IpAssetMinted(uint256 indexed tokenId, address indexed recipient, string metadataUri, uint96 royaltyBps);
                    event DefaultRoyaltyUpdated(address indexed receiver, uint96 feeNumeratorBps);

                    modifier onlyOwner() {
                        require(msg.sender == owner, "ONLY_OWNER");
                        _;
                    }

                    function mintIpAsset(address recipient, string calldata metadataUri, uint96 royaltyBps) external onlyOwner returns (uint256 tokenId) {
                        require(recipient != address(0), "ZERO_ADDR");
                        require(royaltyBps <= 2500, "ROYALTY_TOO_HIGH");
                        tokenId = nextTokenId++;
                        ownerOf[tokenId] = recipient;
                        tokenURI[tokenId] = metadataUri;
                        _tokenRoyaltyReceiver[tokenId] = recipient;
                        _tokenRoyaltyBps[tokenId] = royaltyBps;
                        emit IpAssetMinted(tokenId, recipient, metadataUri, royaltyBps);
                    }

                    function setDefaultRoyalty(address receiver, uint96 feeNumeratorBps) external onlyOwner {
                        require(receiver != address(0) && feeNumeratorBps <= 2500, "INVALID_ROYALTY");
                        defaultRoyaltyReceiver = receiver;
                        defaultRoyaltyBps = feeNumeratorBps;
                        emit DefaultRoyaltyUpdated(receiver, feeNumeratorBps);
                    }

                    /// @notice EIP-2981 royalty lookup
                    function royaltyInfo(uint256 tokenId, uint256 salePrice) external view returns (address receiver, uint256 royaltyAmount) {
                        receiver = _tokenRoyaltyReceiver[tokenId] != address(0) ? _tokenRoyaltyReceiver[tokenId] : defaultRoyaltyReceiver;
                        uint96 bps = _tokenRoyaltyBps[tokenId] > 0 ? _tokenRoyaltyBps[tokenId] : defaultRoyaltyBps;
                        royaltyAmount = (salePrice * bps) / 10_000;
                    }
                }
            """.trimIndent()

            BaseIpContractKind.ERC20_IP_UTILITY -> """
                // SPDX-License-Identifier: MIT
                pragma solidity ^0.8.24;

                /// @title $safeName — Base Mainnet (Chain ID 8453) Fixed-Supply IP Token
                contract $safeName {
                    string public constant name = "$safeName";
                    string public constant symbol = "$safeSym";
                    uint8 public constant decimals = 18;
                    uint256 public constant totalSupply = 1_000_000_000 ether;
                    address public immutable treasury = $safeOwner;
                    mapping(address => uint256) public balanceOf;
                    event Transfer(address indexed from, address indexed to, uint256 value);

                    constructor() {
                        balanceOf[$safeOwner] = totalSupply;
                        emit Transfer(address(0), $safeOwner, totalSupply);
                    }

                    function transfer(address to, uint256 value) external returns (bool) {
                        require(to != address(0) && balanceOf[msg.sender] >= value, "INVALID_TRANSFER");
                        balanceOf[msg.sender] -= value;
                        balanceOf[to] += value;
                        emit Transfer(msg.sender, to, value);
                        return true;
                    }
                }
            """.trimIndent()

            BaseIpContractKind.ROYALTY_SPLITTER -> {
                val commentSplits = recipients.joinToString("\n") {
                    "    // ${it.label}: ${normalizeAddress(it.walletAddress)} (${it.shareBps} bps)"
                }
                """
                    // SPDX-License-Identifier: MIT
                    pragma solidity ^0.8.24;

                    /// @title $safeName — Base Mainnet (Chain ID 8453) Multi-Party Royalty Splitter
                    contract $safeName {
                        string public constant tag = "$safeSym";
                        address public immutable admin = $safeOwner;
                        address[] public payees;
                        uint256[] public shareBps; // Must sum to 10_000
                        uint256 public constant BPS_DENOMINATOR = 10_000;

                    $commentSplits

                        event SplitsConfigured(uint256 payeeCount);
                        event RoyaltyReceived(address indexed payer, uint256 amountWei);
                        event RoyaltyReleased(address indexed payee, uint256 amountWei);

                        modifier onlyAdmin() {
                            require(msg.sender == admin, "ONLY_ADMIN");
                            _;
                        }

                        function configureSplits(address[] calldata _payees, uint256[] calldata _shareBps) external onlyAdmin {
                            require(_payees.length > 0 && _payees.length == _shareBps.length, "LENGTH_MISMATCH");
                            uint256 total;
                            for (uint256 i = 0; i < _shareBps.length; i++) {
                                require(_payees[i] != address(0), "ZERO_PAYEE");
                                total += _shareBps[i];
                            }
                            require(total == BPS_DENOMINATOR, "BPS_MUST_EQUAL_10000");
                            payees = _payees;
                            shareBps = _shareBps;
                            emit SplitsConfigured(_payees.length);
                        }

                        receive() external payable {
                            emit RoyaltyReceived(msg.sender, msg.value);
                        }

                        function distribute() external {
                            uint256 bal = address(this).balance;
                            require(bal > 0 && payees.length > 0, "NOTHING_TO_DISTRIBUTE");
                            for (uint256 i = 0; i < payees.length; i++) {
                                uint256 owed = (bal * shareBps[i]) / BPS_DENOMINATOR;
                                (bool ok, ) = payable(payees[i]).call{value: owed}("");
                                require(ok, "PAYOUT_FAILED");
                                emit RoyaltyReleased(payees[i], owed);
                            }
                        }
                    }
                """.trimIndent()
            }
        }
    }

    fun buildAbiJson(kind: BaseIpContractKind, contractName: String, symbol: String): String {
        val abi = JSONArray()
        when (kind) {
            BaseIpContractKind.ERC721_IP_ROYALTY -> {
                abi.put(JSONObject().put("type", "function").put("name", "mintIpAsset").put("selector", functionSelector("mintIpAsset(address,string,uint96)")))
                abi.put(JSONObject().put("type", "function").put("name", "setDefaultRoyalty").put("selector", functionSelector("setDefaultRoyalty(address,uint96)")))
                abi.put(JSONObject().put("type", "function").put("name", "royaltyInfo").put("selector", functionSelector("royaltyInfo(uint256,uint256)")).put("stateMutability", "view"))
                abi.put(JSONObject().put("type", "event").put("name", "IpAssetMinted"))
            }
            BaseIpContractKind.ERC20_IP_UTILITY -> {
                abi.put(JSONObject().put("type", "function").put("name", "transfer").put("selector", functionSelector("transfer(address,uint256)")))
                abi.put(JSONObject().put("type", "function").put("name", "balanceOf").put("selector", functionSelector("balanceOf(address)")).put("stateMutability", "view"))
                abi.put(JSONObject().put("type", "event").put("name", "Transfer"))
            }
            BaseIpContractKind.ROYALTY_SPLITTER -> {
                abi.put(JSONObject().put("type", "function").put("name", "configureSplits").put("selector", functionSelector("configureSplits(address[],uint256[])")))
                abi.put(JSONObject().put("type", "function").put("name", "distribute").put("selector", functionSelector("distribute()")))
                abi.put(JSONObject().put("type", "event").put("name", "RoyaltyReleased"))
            }
        }
        return JSONObject()
            .put("contractName", contractName)
            .put("symbol", symbol)
            .put("chainId", BASE_MAINNET_CHAIN_ID)
            .put("standard", kind.standardLabel)
            .put("abi", abi)
            .toString(2)
    }

    suspend fun inspectBaseMainnetLive(
        deployerAddress: String,
        targetContractAddress: String? = null,
        rpcClient: BaseRpcClient = HttpBaseRpcClient(),
    ): Result<BaseLiveRpcSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val safeDeployer = normalizeAddress(deployerAddress)
            val telemetry = rpcClient.fetchAddressTelemetry(safeDeployer).getOrThrow()
            val gasHex = rpcClient.fetchGasPriceWeiHex().getOrDefault("0x989680") // 0.01 gwei fallback
            val gasWei = HttpBaseRpcClient.parseHexBigInteger(gasHex)
            val gasGwei = BigDecimal(gasWei).divide(WEI_PER_GWEI, 6, RoundingMode.HALF_UP).toDouble()
            val predicted = SmartContractDeploySkillEngine.predictCreateAddress(safeDeployer, telemetry.txCount.toLong())
            val hasCode = if (!targetContractAddress.isNullOrBlank() && isValidAddress(targetContractAddress)) {
                rpcClient.verifyTokenCollateral(targetContractAddress, safeDeployer).getOrNull()?.contractHasBytecode ?: false
            } else {
                false
            }
            BaseLiveRpcSnapshot(
                chainId = BASE_MAINNET_CHAIN_ID,
                gasGwei = gasGwei,
                deployerNonce = telemetry.txCount.toLong(),
                deployerBalanceEth = telemetry.ethBalanceFormatted,
                predictedCreateAddress = predicted,
                contractHasBytecode = hasCode,
                rpcEndpoint = telemetry.rpcEndpoint,
                checkedAtUtc = nowIso(),
            )
        }
    }

    fun computeDeployRecordHash(
        recordId: String,
        kind: BaseIpContractKind,
        contractName: String,
        predictedAddress: String,
        royaltyBps: Int,
        createdAtUtc: String,
        prevHash: String,
    ): String = sha256Hex("$recordId|${kind.name}|$contractName|$BASE_MAINNET_CHAIN_ID|$predictedAddress|$royaltyBps|$createdAtUtc|$prevHash")

    fun saveDeploymentRecord(
        context: Context,
        kind: BaseIpContractKind,
        contractName: String,
        symbol: String,
        deployerAddress: String,
        nonce: Long,
        royaltyBps: Int,
        recipients: List<RoyaltyRecipient>,
        linkedPermissionId: String,
        deployedAddress: String = "",
        txHash: String = "",
    ): Pair<BaseContractDeployRecord, List<BaseContractDeployRecord>> {
        val existing = loadDeploymentRecords(context)
        val prevHash = existing.lastOrNull()?.recordSha256 ?: BASE_IP_GENESIS_HASH
        val id = "BIP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safeDeployer = normalizeAddress(deployerAddress)
        val safeNonce = nonce.coerceAtLeast(0L)
        val safeName = contractName.trim().ifBlank { kind.fileName.removeSuffix(".sol") }
        val safeSym = symbol.trim().uppercase(Locale.US).ifBlank { kind.defaultSymbol }
        val safeBps = royaltyBps.coerceIn(0, 2500)
        val predicted = SmartContractDeploySkillEngine.predictCreateAddress(safeDeployer, safeNonce)
        val solidity = buildSoliditySource(kind, safeName, safeSym, safeDeployer, safeBps, recipients)
        val abi = buildAbiJson(kind, safeName, safeSym)
        val initPayload = buildWalletSendTxPayload(
            fromAddress = safeDeployer,
            toAddress = null,
            dataHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
        )
        val ts = nowIso()
        val sha = computeDeployRecordHash(id, kind, safeName, predicted, safeBps, ts, prevHash)
        val record = BaseContractDeployRecord(
            recordId = id,
            kind = kind,
            contractName = safeName,
            symbol = safeSym,
            chainId = BASE_MAINNET_CHAIN_ID,
            deployerAddress = safeDeployer,
            predictedAddress = predicted,
            deployedAddress = deployedAddress.trim(),
            txHash = txHash.trim(),
            royaltyBps = safeBps,
            linkedPermissionId = linkedPermissionId.trim(),
            deployNonce = safeNonce,
            soliditySource = solidity,
            abiJson = abi,
            callPayloadJson = initPayload,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = existing + record
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("recordId", r.recordId)
                    put("kind", r.kind.name)
                    put("contractName", r.contractName)
                    put("symbol", r.symbol)
                    put("chainId", r.chainId)
                    put("deployerAddress", r.deployerAddress)
                    put("predictedAddress", r.predictedAddress)
                    put("deployedAddress", r.deployedAddress)
                    put("txHash", r.txHash)
                    put("royaltyBps", r.royaltyBps)
                    put("linkedPermissionId", r.linkedPermissionId)
                    put("deployNonce", r.deployNonce)
                    put("soliditySource", r.soliditySource)
                    put("abiJson", r.abiJson)
                    put("callPayloadJson", r.callPayloadJson)
                    put("createdAtUtc", r.createdAtUtc)
                    put("prevHash", r.prevHash)
                    put("recordSha256", r.recordSha256)
                },
            )
        }
        context.getSharedPreferences(BASE_IP_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_DEPLOY_RECORDS, arr.toString()).apply()
        return record to updated
    }

    fun loadDeploymentRecords(context: Context): List<BaseContractDeployRecord> {
        val raw = context.getSharedPreferences(BASE_IP_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DEPLOY_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val kind = runCatching { BaseIpContractKind.valueOf(o.getString("kind")) }
                    .getOrDefault(BaseIpContractKind.ERC721_IP_ROYALTY)
                BaseContractDeployRecord(
                    recordId = o.getString("recordId"),
                    kind = kind,
                    contractName = o.optString("contractName", ""),
                    symbol = o.optString("symbol", ""),
                    chainId = o.optLong("chainId", BASE_MAINNET_CHAIN_ID),
                    deployerAddress = o.optString("deployerAddress", ""),
                    predictedAddress = o.optString("predictedAddress", ""),
                    deployedAddress = o.optString("deployedAddress", ""),
                    txHash = o.optString("txHash", ""),
                    royaltyBps = o.optInt("royaltyBps", 1000),
                    linkedPermissionId = o.optString("linkedPermissionId", ""),
                    deployNonce = o.optLong("deployNonce", 0L),
                    soliditySource = o.optString("soliditySource", ""),
                    abiJson = o.optString("abiJson", ""),
                    callPayloadJson = o.optString("callPayloadJson", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    prevHash = o.optString("prevHash", BASE_IP_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveRoyaltyRecipients(context: Context, list: List<RoyaltyRecipient>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().put("label", r.label).put("walletAddress", r.walletAddress).put("shareBps", r.shareBps))
        }
        context.getSharedPreferences(BASE_IP_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ROYALTY_SPLITS, arr.toString()).apply()
    }

    fun loadRoyaltyRecipients(context: Context): List<RoyaltyRecipient> {
        val raw = context.getSharedPreferences(BASE_IP_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ROYALTY_SPLITS, null) ?: return defaultRoyaltyRecipients()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                RoyaltyRecipient(
                    label = o.optString("label", "Payee"),
                    walletAddress = o.optString("walletAddress", LeonardGarciaRegistry.VALIDATOR_ADDRESS),
                    shareBps = o.optInt("shareBps", 0),
                )
            }.ifEmpty { defaultRoyaltyRecipients() }
        }.getOrDefault(defaultRoyaltyRecipients())
    }

    fun verifyDeployChain(context: Context): ChainVerificationSummary {
        val records = loadDeploymentRecords(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, BASE_IP_GENESIS_HASH, "No Base 8453 IP contract deployments yet — genesis state intact.")
        }
        var expectedPrev = BASE_IP_GENESIS_HASH
        for (i in records.indices) {
            val r = records[i]
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "Base IP contract chain break at index $i.")
            }
            val computed = computeDeployRecordHash(
                r.recordId, r.kind, r.contractName, r.predictedAddress, r.royaltyBps, r.createdAtUtc, r.prevHash,
            )
            if (computed != r.recordSha256) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "Base IP contract SHA-256 mismatch at index $i.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().recordSha256,
            message = "Verified ${records.size} Base 8453 IP contract record(s) — chain intact.",
        )
    }

    fun baseScanAddressUrl(address: String): String = "https://basescan.org/address/${normalizeAddress(address)}"
    fun baseScanTxUrl(txHash: String): String = "https://basescan.org/tx/${txHash.trim()}"
}
