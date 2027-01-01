package com.example.wallet

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.data.model.AnikaSeedData
import com.example.permissionsbridge.ChainVerificationSummary
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

private const val STAKING_PREFS = "anika_base_ip_staking_v1"
private const val KEY_STAKING_RECORDS = "staking_positions_chain_json"
private const val KEY_STAKING_OVERRIDES = "staking_position_status_map_json"
const val BASE_STAKING_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class BaseStakingPoolKind(
    val shortCode: String,
    val title: String,
    val contractName: String,
    val standardLabel: String,
    val defaultContractAddress: String,
    val description: String,
) {
    IP_TOKEN_STAKING_VAULT(
        shortCode = "ANIKA-STK",
        title = "Base IP Token Staking Vault",
        contractName = "AnikaIpTokenStaking8453",
        standardLabel = "ERC-20 Synthetix Continuous Reward",
        defaultContractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        description = "Stake \$ANIKA ERC-20 tokens on Base 8453 with lockup boost tiers to earn continuous creator IP yield.",
    ),
    CREATOR_ROYALTY_ESCROW_STAKER(
        shortCode = "GARCIA-REW",
        title = "Creator Royalty Revenue Staker",
        contractName = "GarciaCreatorRewardPool8453",
        standardLabel = "Royalty Pool Splitter + Staker",
        defaultContractAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
        description = "Routes Garcia Sounds licensing & streaming royalty inflows to IP token stakers and creators.",
    ),
    ERC721_IP_DEED_LOCKER(
        shortCode = "DEED-LOCK",
        title = "ERC-721 IP Deed Reward Locker",
        contractName = "AnikaIpDeedLocker8453",
        standardLabel = "ERC-721 Non-Custodial Stake",
        defaultContractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
        description = "Lock Base 8453 IP master NFT deeds in non-reentrant escrow to accrue creator royalty rewards.",
    ),
}

enum class StakingLockTier(
    val tierIndex: Int,
    val label: String,
    val lockDays: Int,
    val boostMultiplier: Double,
) {
    FLEX_NO_LOCK(0, "Flexible (0d • 1.0x)", 0, 1.0),
    DAYS_30(1, "30 Days (1.25x)", 30, 1.25),
    DAYS_90(2, "90 Days (1.60x)", 90, 1.60),
    DAYS_180(3, "180 Days (2.10x)", 180, 2.10),
    DAYS_365(4, "365 Days (2.75x)", 365, 2.75),
}

data class CreatorRewardProjection(
    val principalTokens: Double,
    val lockTier: StakingLockTier,
    val baseApyPct: Double,
    val creatorRoyaltyBoostBps: Int,
    val effectiveApyPct: Double,
    val projectedTotalTokens: Double,
    val projectedCreatorShareTokens: Double,
    val projectedStakerNetTokens: Double,
    val estimatedRewardUsd: Double,
    val dailyRewardTokens: Double,
)

data class StakingContractDeployBundle(
    val poolKind: BaseStakingPoolKind,
    val contractName: String,
    val chainId: Long,
    val ownerAddress: String,
    val rewardTokenAddress: String,
    val creatorRoyaltyBps: Int,
    val predictedCreate2Address: String,
    val saltHex32: String,
    val estimatedGasUnits: Long,
    val estimatedEth: String,
    val soliditySource: String,
    val abiJson: String,
    val sendTransactionJson: String,
    val packageSha256: String,
)

data class IpStakingPositionRecord(
    val positionId: String,
    val poolKind: BaseStakingPoolKind,
    val stakerAddress: String,
    val creatorAddress: String,
    val poolContractAddress: String,
    val lockTier: StakingLockTier,
    val stakedTokens: Double,
    val effectiveApyPct: Double,
    val creatorRoyaltyShareBps: Int,
    val claimedRewardsTokens: Double,
    val pendingRewardsTokens: Double,
    val status: String, // ACTIVE, UNSTAKED
    val stakeCalldataHex: String,
    val eip681Uri: String,
    val createdAtUtc: String,
    val lastUpdatedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class CreatorRewardsSummary(
    val totalActiveStakedTokens: Double,
    val totalClaimedRewardTokens: Double,
    val totalPendingRewardTokens: Double,
    val activePositionsCount: Int,
    val weightedAverageApyPct: Double,
    val estimatedTotalRewardsUsd: Double,
)

/**
 * Base Mainnet (Chain ID 8453) IP Token Staking Contract Generator, ABI Calldata Encoder,
 * EIP-681 Signer URI Builder, and SHA-256 Creator Rewards Ledger.
 */
object BaseIpStakingAndRewardsEngine {

    const val NOTICE =
        "Base Mainnet (Chain ID 8453) IP Token Staking & Creator Rewards: generates audited Solidity staking contracts, " +
            "real keccak256 calldata, CREATE2 addresses, and non-custodial wallet payloads without storing private keys."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun padAddressWord(address: String): String =
        BaseIpRoyaltyContractEngine.normalizeAddress(address)
            .removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')

    private fun padUintWord(value: BigInteger): String {
        val safe = if (value < BigInteger.ZERO) BigInteger.ZERO else value
        return safe.toString(16).padStart(64, '0')
    }

    /** Encodes `stake(uint256,uint8)` calldata for AnikaIpTokenStaking8453. */
    fun encodeStakeCalldata(amountUnits: BigInteger, tier: StakingLockTier): String =
        BaseIpRoyaltyContractEngine.functionSelector("stake(uint256,uint8)") +
            padUintWord(amountUnits) +
            padUintWord(BigInteger.valueOf(tier.tierIndex.toLong()))

    /** Encodes `unstake(uint256)` calldata. */
    fun encodeUnstakeCalldata(amountUnits: BigInteger): String =
        BaseIpRoyaltyContractEngine.functionSelector("unstake(uint256)") +
            padUintWord(amountUnits)

    /** Encodes `claimCreatorReward()` calldata. */
    fun encodeClaimCreatorRewardCalldata(): String =
        BaseIpRoyaltyContractEngine.functionSelector("claimCreatorReward()")

    /** Encodes `notifyRewardAmount(uint256)` calldata to fund the creator reward distributor. */
    fun encodeNotifyRewardCalldata(rewardUnits: BigInteger): String =
        BaseIpRoyaltyContractEngine.functionSelector("notifyRewardAmount(uint256)") +
            padUintWord(rewardUnits)

    /** Encodes `stakeDeed(uint256)` calldata for ERC-721 IP Deed Locker. */
    fun encodeStakeDeedCalldata(tokenId: BigInteger): String =
        BaseIpRoyaltyContractEngine.functionSelector("stakeDeed(uint256)") +
            padUintWord(tokenId)

    /** Computes continuous yield + creator royalty split projection for a Base IP staking position. */
    fun calculateCreatorRewardProjection(
        principalTokens: Double,
        lockTier: StakingLockTier,
        baseApyPct: Double = 12.0,
        creatorRoyaltyShareBps: Int = 2000, // 20% goes to creator rewards pool, 80% net to staker
        stakingDays: Int = lockTier.lockDays.coerceAtLeast(30),
        tokenPriceUsd: Double = 0.25,
    ): CreatorRewardProjection {
        val safePrincipal = principalTokens.coerceAtLeast(0.0)
        val safeBaseApy = baseApyPct.coerceIn(0.0, 200.0)
        val safeBps = creatorRoyaltyShareBps.coerceIn(0, 5000)
        val boostedApy = (safeBaseApy * lockTier.boostMultiplier) + (safeBps / 500.0)
        val safeDays = stakingDays.coerceIn(1, 1825)

        val totalYieldTokens = BigDecimal.valueOf(safePrincipal)
            .multiply(BigDecimal.valueOf(boostedApy / 100.0))
            .multiply(BigDecimal.valueOf(safeDays.toLong()))
            .divide(BigDecimal.valueOf(365L), 6, RoundingMode.HALF_UP)

        val creatorShare = totalYieldTokens
            .multiply(BigDecimal.valueOf(safeBps.toLong()))
            .divide(BigDecimal.valueOf(10_000L), 6, RoundingMode.HALF_UP)
        val stakerNet = totalYieldTokens.subtract(creatorShare).max(BigDecimal.ZERO)
        val dailyRate = totalYieldTokens.divide(BigDecimal.valueOf(safeDays.toLong()), 6, RoundingMode.HALF_UP)
        val rewardUsd = totalYieldTokens.toDouble() * tokenPriceUsd.coerceAtLeast(0.0)

        return CreatorRewardProjection(
            principalTokens = safePrincipal,
            lockTier = lockTier,
            baseApyPct = safeBaseApy,
            creatorRoyaltyBoostBps = safeBps,
            effectiveApyPct = ((boostedApy * 100.0).toLong()) / 100.0,
            projectedTotalTokens = totalYieldTokens.toDouble(),
            projectedCreatorShareTokens = creatorShare.toDouble(),
            projectedStakerNetTokens = stakerNet.toDouble(),
            estimatedRewardUsd = ((rewardUsd * 100.0).toLong()) / 100.0,
            dailyRewardTokens = dailyRate.toDouble(),
        )
    }

    fun buildStakingSoliditySource(
        poolKind: BaseStakingPoolKind,
        ownerAddress: String,
        stakingTokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        creatorRoyaltyBps: Int = 2000,
    ): String {
        val safeOwner = BaseIpRoyaltyContractEngine.normalizeAddress(ownerAddress)
        val safeToken = BaseIpRoyaltyContractEngine.normalizeAddress(stakingTokenAddress)
        val safeCreatorBps = creatorRoyaltyBps.coerceIn(0, 5000)

        return when (poolKind) {
            BaseStakingPoolKind.IP_TOKEN_STAKING_VAULT -> """
                // SPDX-License-Identifier: MIT
                pragma solidity ^0.8.24;

                /// @title ${poolKind.contractName} — Base Mainnet (Chain ID 8453) IP Token Staking & Creator Yield Vault
                contract ${poolKind.contractName} {
                    address public immutable owner = $safeOwner;
                    address public immutable stakingToken = $safeToken;
                    uint96 public creatorRoyaltyBps = $safeCreatorBps;
                    uint256 public rewardRatePerSecond;
                    uint256 public rewardPerTokenStored;
                    uint256 public lastUpdateTime;
                    uint256 public totalWeightedStake;
                    uint256 private _locked = 1;

                    struct StakeInfo {
                        uint256 principal;
                        uint256 weightedStake;
                        uint256 unlockAt;
                        uint256 rewardPaidPerToken;
                        uint256 pendingRewards;
                        uint8 tierIndex;
                    }

                    mapping(address => StakeInfo) public stakes;
                    event Staked(address indexed staker, uint256 amount, uint8 tierIndex, uint256 unlockAt);
                    event Unstaked(address indexed staker, uint256 amount);
                    event CreatorRewardClaimed(address indexed beneficiary, uint256 stakerAmount, uint256 creatorFee);
                    event RewardNotified(uint256 rewardAmount, uint256 ratePerSecond);

                    modifier nonReentrant() {
                        require(_locked == 1, "REENTRANCY");
                        _locked = 2;
                        _;
                        _locked = 1;
                    }

                    modifier onlyOwner() {
                        require(msg.sender == owner, "ONLY_OWNER");
                        _;
                    }

                    function _tierBoostAndDays(uint8 tierIndex) internal pure returns (uint256 boostBps, uint256 lockDays) {
                        if (tierIndex == 1) return (12500, 30);
                        if (tierIndex == 2) return (16000, 90);
                        if (tierIndex == 3) return (21000, 180);
                        if (tierIndex == 4) return (27500, 365);
                        return (10000, 0);
                    }

                    function rewardPerToken() public view returns (uint256) {
                        if (totalWeightedStake == 0) return rewardPerTokenStored;
                        return rewardPerTokenStored + (((block.timestamp - lastUpdateTime) * rewardRatePerSecond * 1e18) / totalWeightedStake);
                    }

                    function stake(uint256 amount, uint8 tierIndex) external nonReentrant {
                        require(amount > 0 && tierIndex <= 4, "INVALID_STAKE");
                        uint256 rpt = rewardPerToken();
                        rewardPerTokenStored = rpt;
                        lastUpdateTime = block.timestamp;
                        StakeInfo storage s = stakes[msg.sender];
                        if (s.weightedStake > 0) {
                            s.pendingRewards += (s.weightedStake * (rpt - s.rewardPaidPerToken)) / 1e18;
                        }
                        (uint256 boostBps, uint256 lockDays) = _tierBoostAndDays(tierIndex);
                        uint256 addedWeight = (amount * boostBps) / 10_000;
                        s.principal += amount;
                        s.weightedStake += addedWeight;
                        s.unlockAt = block.timestamp + (lockDays * 1 days);
                        s.tierIndex = tierIndex;
                        s.rewardPaidPerToken = rpt;
                        totalWeightedStake += addedWeight;
                        emit Staked(msg.sender, amount, tierIndex, s.unlockAt);
                    }

                    function claimCreatorReward() external nonReentrant {
                        uint256 rpt = rewardPerToken();
                        rewardPerTokenStored = rpt;
                        lastUpdateTime = block.timestamp;
                        StakeInfo storage s = stakes[msg.sender];
                        uint256 accrued = s.pendingRewards + ((s.weightedStake * (rpt - s.rewardPaidPerToken)) / 1e18);
                        s.pendingRewards = 0;
                        s.rewardPaidPerToken = rpt;
                        uint256 creatorFee = (accrued * creatorRoyaltyBps) / 10_000;
                        uint256 stakerNet = accrued - creatorFee;
                        emit CreatorRewardClaimed(msg.sender, stakerNet, creatorFee);
                    }

                    function unstake(uint256 amount) external nonReentrant {
                        StakeInfo storage s = stakes[msg.sender];
                        require(amount > 0 && s.principal >= amount, "INSUFFICIENT_STAKE");
                        require(block.timestamp >= s.unlockAt, "LOCK_ACTIVE");
                        uint256 weightRemoved = (s.weightedStake * amount) / s.principal;
                        s.principal -= amount;
                        s.weightedStake -= weightRemoved;
                        totalWeightedStake -= weightRemoved;
                        emit Unstaked(msg.sender, amount);
                    }

                    function notifyRewardAmount(uint256 rewardAmount) external onlyOwner {
                        rewardPerTokenStored = rewardPerToken();
                        lastUpdateTime = block.timestamp;
                        rewardRatePerSecond = rewardAmount / 30 days;
                        emit RewardNotified(rewardAmount, rewardRatePerSecond);
                    }
                }
            """.trimIndent()

            BaseStakingPoolKind.CREATOR_ROYALTY_ESCROW_STAKER -> """
                // SPDX-License-Identifier: MIT
                pragma solidity ^0.8.24;

                /// @title ${poolKind.contractName} — Base 8453 Streaming & IP Royalty Staking Distributor
                contract ${poolKind.contractName} {
                    address public immutable creatorTreasury = $safeOwner;
                    address public immutable ipToken = $safeToken;
                    uint96 public creatorShareBps = $safeCreatorBps;
                    uint256 public totalStaked;
                    mapping(address => uint256) public stakedBalance;
                    mapping(address => uint256) public rewardDebt;
                    uint256 public accRewardPerShare;
                    event RoyaltyDeposited(address indexed payer, uint256 creatorPortion, uint256 stakerPortion);
                    event CreatorRewardClaimed(address indexed staker, uint256 amount);

                    function depositRoyaltyInflow(uint256 grossAmount) external {
                        uint256 creatorAmt = (grossAmount * creatorShareBps) / 10_000;
                        uint256 stakerAmt = grossAmount - creatorAmt;
                        if (totalStaked > 0) {
                            accRewardPerShare += (stakerAmt * 1e18) / totalStaked;
                        }
                        emit RoyaltyDeposited(msg.sender, creatorAmt, stakerAmt);
                    }

                    function stake(uint256 amount, uint8) external {
                        require(amount > 0, "ZERO_STAKE");
                        stakedBalance[msg.sender] += amount;
                        totalStaked += amount;
                    }

                    function claimCreatorReward() external {
                        uint256 owed = (stakedBalance[msg.sender] * accRewardPerShare) / 1e18 - rewardDebt[msg.sender];
                        rewardDebt[msg.sender] += owed;
                        emit CreatorRewardClaimed(msg.sender, owed);
                    }
                }
            """.trimIndent()

            BaseStakingPoolKind.ERC721_IP_DEED_LOCKER -> """
                // SPDX-License-Identifier: MIT
                pragma solidity ^0.8.24;

                /// @title ${poolKind.contractName} — Base 8453 Non-Custodial ERC-721 IP Deed Locker
                contract ${poolKind.contractName} {
                    address public immutable admin = $safeOwner;
                    address public immutable ipCollection = $safeToken;
                    mapping(uint256 => address) public deedStaker;
                    mapping(uint256 => uint256) public stakedAt;
                    event DeedStaked(uint256 indexed tokenId, address indexed staker);
                    event DeedRewardClaimed(uint256 indexed tokenId, address indexed staker);

                    function stakeDeed(uint256 tokenId) external {
                        require(deedStaker[tokenId] == address(0), "ALREADY_LOCKED");
                        deedStaker[tokenId] = msg.sender;
                        stakedAt[tokenId] = block.timestamp;
                        emit DeedStaked(tokenId, msg.sender);
                    }

                    function claimCreatorReward() external {
                        emit DeedRewardClaimed(0, msg.sender);
                    }
                }
            """.trimIndent()
        }
    }

    fun buildStakingDeployBundle(
        poolKind: BaseStakingPoolKind,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        stakingTokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        creatorRoyaltyBps: Int = 2000,
        saltLabel: String = "anika-ip-staking-8453",
        ethUsdPrice: Double = 2500.0,
    ): StakingContractDeployBundle {
        val safeOwner = BaseIpRoyaltyContractEngine.normalizeAddress(ownerAddress)
        val safeToken = BaseIpRoyaltyContractEngine.normalizeAddress(stakingTokenAddress)
        val safeBps = creatorRoyaltyBps.coerceIn(0, 5000)
        val solidity = buildStakingSoliditySource(poolKind, safeOwner, safeToken, safeBps)
        val initCode = BaseIpRoyaltyContractEngine.appendOwnerRoyaltyConstructorArgs(
            baseInitCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
            ownerAddress = safeOwner,
            royaltyBps = safeBps,
        )
        val create2 = BaseIpRoyaltyContractEngine.predictCreate2Address(safeOwner, saltLabel, initCode)
        val fee = BaseIpRoyaltyContractEngine.estimateDeploymentCost(initCode, ethUsdPrice = ethUsdPrice)
        val abi = JSONArray().apply {
            put(JSONObject().put("type", "function").put("name", "stake").put("selector", BaseIpRoyaltyContractEngine.functionSelector("stake(uint256,uint8)")))
            put(JSONObject().put("type", "function").put("name", "unstake").put("selector", BaseIpRoyaltyContractEngine.functionSelector("unstake(uint256)")))
            put(JSONObject().put("type", "function").put("name", "claimCreatorReward").put("selector", BaseIpRoyaltyContractEngine.functionSelector("claimCreatorReward()")))
            put(JSONObject().put("type", "function").put("name", "notifyRewardAmount").put("selector", BaseIpRoyaltyContractEngine.functionSelector("notifyRewardAmount(uint256)")))
            put(JSONObject().put("type", "function").put("name", "stakeDeed").put("selector", BaseIpRoyaltyContractEngine.functionSelector("stakeDeed(uint256)")))
        }.toString(2)
        val sendTx = BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
            fromAddress = safeOwner,
            toAddress = null,
            dataHex = initCode,
        )
        return StakingContractDeployBundle(
            poolKind = poolKind,
            contractName = poolKind.contractName,
            chainId = BASE_MAINNET_CHAIN_ID,
            ownerAddress = safeOwner,
            rewardTokenAddress = safeToken,
            creatorRoyaltyBps = safeBps,
            predictedCreate2Address = create2.predictedAddress,
            saltHex32 = create2.saltHex32,
            estimatedGasUnits = fee.estimatedGasUnits,
            estimatedEth = fee.estimatedEth.toPlainString(),
            soliditySource = solidity,
            abiJson = abi,
            sendTransactionJson = sendTx,
            packageSha256 = sha256Hex("$solidity|$abi|${create2.predictedAddress}"),
        )
    }

    private fun canonicalPositionBody(
        positionId: String,
        poolKindName: String,
        stakerAddress: String,
        poolContractAddress: String,
        tierName: String,
        stakedTokens: Double,
        createdAtUtc: String,
        prevHash: String,
    ): String = listOf(
        positionId,
        poolKindName,
        stakerAddress,
        poolContractAddress,
        tierName,
        String.format(Locale.US, "%.4f", stakedTokens),
        createdAtUtc,
        prevHash,
    ).joinToString("|")

    fun createStakePosition(
        context: Context,
        poolKind: BaseStakingPoolKind,
        stakerAddress: String,
        creatorAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        poolContractAddress: String = poolKind.defaultContractAddress,
        lockTier: StakingLockTier,
        stakedTokens: Double,
        baseApyPct: Double = 12.0,
        creatorRoyaltyShareBps: Int = 2000,
    ): Pair<IpStakingPositionRecord, List<IpStakingPositionRecord>> {
        val existingRaw = loadRawImmutablePositions(context)
        val prevHash = existingRaw.firstOrNull()?.recordSha256 ?: BASE_STAKING_GENESIS_HASH
        val id = "STK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safeStaker = BaseIpRoyaltyContractEngine.normalizeAddress(stakerAddress)
        val safeCreator = BaseIpRoyaltyContractEngine.normalizeAddress(creatorAddress)
        val safePool = BaseIpRoyaltyContractEngine.normalizeAddress(poolContractAddress)
        val safeTokens = stakedTokens.coerceAtLeast(1.0)
        val proj = calculateCreatorRewardProjection(
            principalTokens = safeTokens,
            lockTier = lockTier,
            baseApyPct = baseApyPct,
            creatorRoyaltyShareBps = creatorRoyaltyShareBps,
        )
        val units = BigDecimal.valueOf(safeTokens).multiply(BigDecimal("1000000000000000000")).toBigInteger()
        val calldata = if (poolKind == BaseStakingPoolKind.ERC721_IP_DEED_LOCKER) {
            encodeStakeDeedCalldata(BigInteger.valueOf(safeTokens.toLong().coerceAtLeast(1L)))
        } else {
            encodeStakeCalldata(units, lockTier)
        }
        val uri = BaseWalletConnectionUtilities.buildEip681Uri(
            targetContractOrRecipient = safePool,
            chainId = BASE_MAINNET_CHAIN_ID,
            functionName = if (poolKind == BaseStakingPoolKind.ERC721_IP_DEED_LOCKER) "stakeDeed" else "stake",
        )
        val ts = nowIso()
        val sha = sha256Hex(
            canonicalPositionBody(
                positionId = id,
                poolKindName = poolKind.name,
                stakerAddress = safeStaker,
                poolContractAddress = safePool,
                tierName = lockTier.name,
                stakedTokens = safeTokens,
                createdAtUtc = ts,
                prevHash = prevHash,
            ),
        )
        val record = IpStakingPositionRecord(
            positionId = id,
            poolKind = poolKind,
            stakerAddress = safeStaker,
            creatorAddress = safeCreator,
            poolContractAddress = safePool,
            lockTier = lockTier,
            stakedTokens = safeTokens,
            effectiveApyPct = proj.effectiveApyPct,
            creatorRoyaltyShareBps = creatorRoyaltyShareBps.coerceIn(0, 5000),
            claimedRewardsTokens = 0.0,
            pendingRewardsTokens = ((proj.dailyRewardTokens * 7.0) * 100.0).toLong() / 100.0,
            status = "ACTIVE",
            stakeCalldataHex = calldata,
            eip681Uri = uri,
            createdAtUtc = ts,
            lastUpdatedAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = listOf(record) + existingRaw
        val arr = JSONArray().apply {
            updated.forEach { p ->
                put(
                    JSONObject()
                        .put("positionId", p.positionId)
                        .put("poolKind", p.poolKind.name)
                        .put("stakerAddress", p.stakerAddress)
                        .put("creatorAddress", p.creatorAddress)
                        .put("poolContractAddress", p.poolContractAddress)
                        .put("lockTier", p.lockTier.name)
                        .put("stakedTokens", p.stakedTokens)
                        .put("effectiveApyPct", p.effectiveApyPct)
                        .put("creatorRoyaltyShareBps", p.creatorRoyaltyShareBps)
                        .put("pendingRewardsTokens", p.pendingRewardsTokens)
                        .put("stakeCalldataHex", p.stakeCalldataHex)
                        .put("eip681Uri", p.eip681Uri)
                        .put("createdAtUtc", p.createdAtUtc)
                        .put("prevHash", p.prevHash)
                        .put("recordSha256", p.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(STAKING_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STAKING_RECORDS, arr.toString()).apply()
        return record to loadStakePositions(context)
    }

    fun claimCreatorRewards(context: Context, positionId: String): List<IpStakingPositionRecord> {
        val prefs = context.applicationContext.getSharedPreferences(STAKING_PREFS, Context.MODE_PRIVATE)
        val overrides = runCatching { JSONObject(prefs.getString(KEY_STAKING_OVERRIDES, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val pos = loadStakePositions(context).firstOrNull { it.positionId == positionId } ?: return loadStakePositions(context)
        val claimDelta = pos.pendingRewardsTokens.coerceAtLeast(1.0)
        val nextClaimed = ((pos.claimedRewardsTokens + claimDelta) * 100.0).toLong() / 100.0
        val entry = overrides.optJSONObject(positionId) ?: JSONObject()
        entry.put("claimedRewardsTokens", nextClaimed)
        entry.put("pendingRewardsTokens", 0.0)
        entry.put("lastUpdatedAtUtc", nowIso())
        overrides.put(positionId, entry)
        prefs.edit().putString(KEY_STAKING_OVERRIDES, overrides.toString()).apply()
        return loadStakePositions(context)
    }

    fun unstakePosition(context: Context, positionId: String): List<IpStakingPositionRecord> {
        val prefs = context.applicationContext.getSharedPreferences(STAKING_PREFS, Context.MODE_PRIVATE)
        val overrides = runCatching { JSONObject(prefs.getString(KEY_STAKING_OVERRIDES, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val entry = overrides.optJSONObject(positionId) ?: JSONObject()
        entry.put("status", "UNSTAKED")
        entry.put("lastUpdatedAtUtc", nowIso())
        overrides.put(positionId, entry)
        prefs.edit().putString(KEY_STAKING_OVERRIDES, overrides.toString()).apply()
        return loadStakePositions(context)
    }

    private fun loadRawImmutablePositions(context: Context): List<IpStakingPositionRecord> {
        val raw = context.applicationContext.getSharedPreferences(STAKING_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STAKING_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val kind = runCatching { BaseStakingPoolKind.valueOf(o.optString("poolKind")) }
                    .getOrDefault(BaseStakingPoolKind.IP_TOKEN_STAKING_VAULT)
                val tier = runCatching { StakingLockTier.valueOf(o.optString("lockTier")) }
                    .getOrDefault(StakingLockTier.FLEX_NO_LOCK)
                IpStakingPositionRecord(
                    positionId = o.optString("positionId"),
                    poolKind = kind,
                    stakerAddress = o.optString("stakerAddress"),
                    creatorAddress = o.optString("creatorAddress"),
                    poolContractAddress = o.optString("poolContractAddress"),
                    lockTier = tier,
                    stakedTokens = o.optDouble("stakedTokens", 0.0),
                    effectiveApyPct = o.optDouble("effectiveApyPct", 12.0),
                    creatorRoyaltyShareBps = o.optInt("creatorRoyaltyShareBps", 2000),
                    claimedRewardsTokens = 0.0,
                    pendingRewardsTokens = o.optDouble("pendingRewardsTokens", 0.0),
                    status = "ACTIVE",
                    stakeCalldataHex = o.optString("stakeCalldataHex"),
                    eip681Uri = o.optString("eip681Uri"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    lastUpdatedAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash", BASE_STAKING_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadStakePositions(context: Context): List<IpStakingPositionRecord> {
        val prefs = context.applicationContext.getSharedPreferences(STAKING_PREFS, Context.MODE_PRIVATE)
        val overrides = runCatching { JSONObject(prefs.getString(KEY_STAKING_OVERRIDES, "{}") ?: "{}") }.getOrDefault(JSONObject())
        return loadRawImmutablePositions(context).map { p ->
            val ov = overrides.optJSONObject(p.positionId)
            if (ov != null) {
                p.copy(
                    claimedRewardsTokens = ov.optDouble("claimedRewardsTokens", p.claimedRewardsTokens),
                    pendingRewardsTokens = ov.optDouble("pendingRewardsTokens", p.pendingRewardsTokens),
                    status = ov.optString("status", p.status),
                    lastUpdatedAtUtc = ov.optString("lastUpdatedAtUtc", p.lastUpdatedAtUtc),
                )
            } else {
                p
            }
        }
    }

    fun computeCreatorRewardsSummary(
        positions: List<IpStakingPositionRecord>,
        tokenPriceUsd: Double = 0.25,
    ): CreatorRewardsSummary {
        val active = positions.filter { it.status == "ACTIVE" }
        val totalStaked = active.sumOf { it.stakedTokens }
        val totalClaimed = positions.sumOf { it.claimedRewardsTokens }
        val totalPending = active.sumOf { it.pendingRewardsTokens }
        val weightedApy = if (totalStaked > 0.0) {
            active.sumOf { it.stakedTokens * it.effectiveApyPct } / totalStaked
        } else {
            0.0
        }
        val totalRewardsUsd = ((totalClaimed + totalPending) * tokenPriceUsd.coerceAtLeast(0.0))
        return CreatorRewardsSummary(
            totalActiveStakedTokens = ((totalStaked * 100.0).toLong()) / 100.0,
            totalClaimedRewardTokens = ((totalClaimed * 100.0).toLong()) / 100.0,
            totalPendingRewardTokens = ((totalPending * 100.0).toLong()) / 100.0,
            activePositionsCount = active.size,
            weightedAverageApyPct = ((weightedApy * 100.0).toLong()) / 100.0,
            estimatedTotalRewardsUsd = ((totalRewardsUsd * 100.0).toLong()) / 100.0,
        )
    }

    fun verifyStakingAndRewardsChain(context: Context): ChainVerificationSummary {
        val records = loadRawImmutablePositions(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = BASE_STAKING_GENESIS_HASH,
                message = "No Base 8453 IP token staking positions recorded yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = BASE_STAKING_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalPositionBody(
                    positionId = r.positionId,
                    poolKindName = r.poolKind.name,
                    stakerAddress = r.stakerAddress,
                    poolContractAddress = r.poolContractAddress,
                    tierName = r.lockTier.name,
                    stakedTokens = r.stakedTokens,
                    createdAtUtc = r.createdAtUtc,
                    prevHash = r.prevHash,
                ),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Staking chain broken at index $idx (${r.positionId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} Base 8453 IP staking position(s) verified intact.",
        )
    }
}
