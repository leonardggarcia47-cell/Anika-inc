package com.example.wallet

import android.util.Log
import com.example.data.model.AnikaSeedData
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale

data class TokenUsageSummary(
    val promptTokens: Int = 0,
    val candidateTokens: Int = 0,
    val totalTokens: Int = 0,
)

data class ToolSmokeTestReport(
    val modelId: String,
    val toolsInvoked: List<String>,
    val schemaValidationPassed: Boolean,
    val validationDetails: List<String>,
    val usageMetadata: TokenUsageSummary,
    val roundTripFinalAnswer: String,
    val readOnlyEnforced: Boolean = true,
)

data class AgentEvaluatedCall(
    val input: ProposeTradeInput,
    val result: ProposeTradeResult,
)

data class AgentExecutionOutcome(
    val finalSummary: String,
    val evaluatedCalls: List<AgentEvaluatedCall>,
    val modelId: String,
    val toolsUsed: List<String> = emptyList(),
    val usageMetadata: TokenUsageSummary? = null,
    val schemaValidationLogs: List<String> = emptyList(),
)

interface AiTradeAgentClient {
    suspend fun runTradeInstruction(
        instruction: String,
        policy: AgentWalletPolicy,
        ethUsdPrice: Double,
        spentTodayUsd: Double,
        liveMode: Boolean,
    ): Result<AgentExecutionOutcome>

    suspend fun runReadOnlySmokeTest(): Result<ToolSmokeTestReport> =
        Result.failure(UnsupportedOperationException("Read-only smoke test not implemented"))
}

class FirebaseAiTradeAgentClient(
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
) : AiTradeAgentClient {

    companion object {
        private const val TAG = "FirebaseAiTradeAgent"
        const val MODEL_ID = "gemini-4-hydrogen"
        private const val MAX_TOOL_TURNS = 8
        private const val AGENT_TIMEOUT_MS = 60_000L
    }

    private val getCoinbaseMarketQuoteDeclaration by lazy {
        FunctionDeclaration(
            name = "get_coinbase_market_quote",
            description = "Fetch real-time Coinbase Spot USD price and 24-hour market statistics for a trading pair such as ETH-USD, BTC-USD, SOL-USD, or cbETH-USD.",
            parameters = mapOf(
                "pair" to Schema.string(
                    description = "Coinbase trading pair symbol (e.g. \"ETH-USD\", \"BTC-USD\", \"SOL-USD\").",
                ),
            ),
        )
    }

    private val checkBaseWalletStatusDeclaration by lazy {
        FunctionDeclaration(
            name = "check_base_wallet_status",
            description = "Query live Base Mainnet (Chain ID 8453) RPC telemetry for an EVM address including ETH balance, transaction nonce, and EIP-7702 delegation.",
            parameters = mapOf(
                "address" to Schema.string(
                    description = "0x EVM wallet address on Base Mainnet (defaults to leonardg.base.eth treasury ${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS}).",
                ),
            ),
        )
    }

    private val verifyBaseTransactionDeclaration by lazy {
        FunctionDeclaration(
            name = "verify_base_transaction",
            description = "Verify whether a 66-character 0x transaction hash is confirmed, reverted, pending, or not indexed on Base Mainnet (mainnet.base.org).",
            parameters = mapOf(
                "tx_hash" to Schema.string(
                    description = "66-character 0x transaction hash to verify on Base Mainnet.",
                ),
            ),
        )
    }

    private val proposeTradeDeclaration by lazy {
        FunctionDeclaration(
            name = "propose_trade",
            description = "Propose a swap trade against the spend-limited Base Mainnet AgentWallet. It may be denied by policy or held for human approval. You cannot override either.",
            parameters = mapOf(
                "action" to Schema.enumeration(
                    values = listOf("swap"),
                    description = "Trade action type. Must be swap.",
                ),
                "token" to Schema.string(
                    description = "Input token symbol or Base ERC-20 address (e.g. USDC, ETH, WETH, USDbC, cbETH, \$ANIKA).",
                ),
                "token_out" to Schema.string(
                    description = "Output token symbol or Base ERC-20 address.",
                ),
                "amount" to Schema.string(
                    description = "Human-readable decimal input token amount as a string (e.g. \"50\" or \"0.02\").",
                ),
                "to" to Schema.string(
                    description = "Target spender/router address on Base Mainnet.",
                ),
                "slippage_bps" to Schema.integer(
                    description = "Maximum allowed slippage in basis points (100 bps = 1%).",
                ),
                "reason" to Schema.string(
                    description = "Short explanation of why this trade fulfills the user instruction.",
                ),
            ),
        )
    }

    private val model by lazy {
        val defaultPolicy = AgentWalletPolicy()
        val allowedTokensList = defaultPolicy.allowedTokens.joinToString(", ")
        val routersList = defaultPolicy.allowedSpenders.joinToString("; ") { "${it.label}: ${it.address}" }
        Firebase.ai.generativeModel(
            modelName = MODEL_ID,
            tools = listOf(
                Tool.functionDeclarations(
                    listOf(
                        getCoinbaseMarketQuoteDeclaration,
                        checkBaseWalletStatusDeclaration,
                        verifyBaseTransactionDeclaration,
                        proposeTradeDeclaration,
                    )
                )
            ),
            systemInstruction = content("system") {
                text(
                    "You are the Anika Expert Quantitative Trader managing a policy-governed Base Mainnet (Chain ID 8453) AgentWallet for Anika Incorporated (leonardg.base.eth). " +
                        "Available tools: get_coinbase_market_quote, check_base_wallet_status, verify_base_transaction, propose_trade. " +
                        "Allowed swap tokens: [$allowedTokensList]. " +
                        "Allowed routers/spenders: [$routersList]. " +
                        "You always operate with quantitative discipline: inspect live Coinbase 24h OHLCV & momentum and check the payout Coinbase Wallet telemetry first, then size high-conviction trades within the operator's active volume tier limits provided in each prompt. " +
                        "You never access private keys. When the user asks for a trade or strategy execution, call propose_trade. If denied or held for human approval, report why concisely and do not bypass limits."
                )
            },
        )
    }

    override suspend fun runReadOnlySmokeTest(): Result<ToolSmokeTestReport> {
        return runToolExecutionLoop(
            instruction = "READ-ONLY SMOKE TEST: Call get_coinbase_market_quote for pair ETH-USD and check_base_wallet_status for address ${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS}. Do NOT call propose_trade. Summarize the ETH spot price and Base treasury balance in 2 concise sentences.",
            policy = AgentWalletPolicy(),
            ethUsdPrice = 2500.0,
            spentTodayUsd = 0.0,
            liveMode = false,
            readOnlyGuard = true,
        ).map { outcome ->
            val validationOk = outcome.schemaValidationLogs.isNotEmpty() &&
                outcome.schemaValidationLogs.none { it.startsWith("INVALID") }
            val invokedReadTool = outcome.toolsUsed.any {
                it == "get_coinbase_market_quote" || it == "check_base_wallet_status"
            }
            ToolSmokeTestReport(
                modelId = outcome.modelId,
                toolsInvoked = outcome.toolsUsed,
                schemaValidationPassed = validationOk && invokedReadTool,
                validationDetails = outcome.schemaValidationLogs.ifEmpty {
                    listOf("WARNING: Model answered without calling a read-only tool")
                },
                usageMetadata = outcome.usageMetadata ?: TokenUsageSummary(),
                roundTripFinalAnswer = outcome.finalSummary,
                readOnlyEnforced = !outcome.toolsUsed.contains("propose_trade"),
            )
        }
    }

    override suspend fun runTradeInstruction(
        instruction: String,
        policy: AgentWalletPolicy,
        ethUsdPrice: Double,
        spentTodayUsd: Double,
        liveMode: Boolean,
    ): Result<AgentExecutionOutcome> {
        return runToolExecutionLoop(
            instruction = instruction,
            policy = policy,
            ethUsdPrice = ethUsdPrice,
            spentTodayUsd = spentTodayUsd,
            liveMode = liveMode,
            readOnlyGuard = false,
        )
    }

    private suspend fun runToolExecutionLoop(
        instruction: String,
        policy: AgentWalletPolicy,
        ethUsdPrice: Double,
        spentTodayUsd: Double,
        liveMode: Boolean,
        readOnlyGuard: Boolean,
    ): Result<AgentExecutionOutcome> {
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a trade or tool instruction before running the agent."))
        }

        val evaluatedCalls = mutableListOf<AgentEvaluatedCall>()
        val toolsUsed = linkedSetOf<String>()
        val validationLogs = mutableListOf<String>()
        var totalPromptTokens = 0
        var totalCandidateTokens = 0
        var totalTokenCount = 0
        var liveEthUsd = ethUsdPrice

        fun recordUsage(turnLabel: String, response: com.google.firebase.ai.type.GenerateContentResponse) {
            val meta = response.usageMetadata
            if (meta != null) {
                val p = meta.promptTokenCount
                val c = meta.candidatesTokenCount ?: 0
                val t = meta.totalTokenCount
                totalPromptTokens += p
                totalCandidateTokens += c
                totalTokenCount += t
                Log.i(TAG, "usage_metadata [$turnLabel]: prompt_tokens=$p, candidate_tokens=$c, total_tokens=$t")
            }
        }

        return try {
            val summary = withTimeout(AGENT_TIMEOUT_MS) {
                val chat = model.startChat()
                val remainingDaily = (policy.dailySpendLimitUsd - spentTodayUsd).coerceAtLeast(0.0)
                val prompt = buildString {
                    appendLine("User instruction: $cleanInstruction")
                    appendLine("Execution mode: ${if (readOnlyGuard) "--read-only-smoke-test (propose_trade strictly disabled)" else if (liveMode) "--live (requires human approval before broadcast)" else "--dry-run (simulation)"}")
                    appendLine("Trader Desk Profile: ${policy.volumeTier.label} | Strategy: ${policy.strategyMode.label}")
                    appendLine(
                        String.format(
                            Locale.US,
                            "Active Limits -> Per-Trade Cap: $%,.2f | Autonomous Hold > $%,.2f | Daily Limit: $%,.2f (Remaining: $%,.2f) | Max Slippage: %d bps",
                            policy.maxTradeUsd,
                            policy.humanApprovalThresholdUsd,
                            policy.dailySpendLimitUsd,
                            remainingDaily,
                            policy.maxSlippageBps,
                        )
                    )
                    appendLine(String.format(Locale.US, "Reference ETH/USD price: $%,.2f", ethUsdPrice))
                    appendLine("Designated Coinbase Wallet Payout Address (Base 8453): ${policy.payoutAddress} (${policy.payoutLabel})")
                    appendLine("Default Base 0x Settler router if user does not specify one: ${policy.defaultRouterAddress}")
                    append("Use the appropriate tools (get_coinbase_market_quote, check_base_wallet_status, verify_base_transaction, propose_trade) to satisfy the instruction with expert quantitative discipline.")
                }

                var response = chat.sendMessage(prompt)
                recordUsage("turn_0", response)
                var turn = 0
                while (response.functionCalls.isNotEmpty() && turn < MAX_TOOL_TURNS) {
                    turn++
                    val responseParts = mutableListOf<FunctionResponsePart>()
                    for (call in response.functionCalls) {
                        toolsUsed += call.name
                        val (schemaOk, schemaMsg) = validateToolArguments(call.name, call.args)
                        val logEntry = "${if (schemaOk) "VALID" else "INVALID"} ${call.name}: $schemaMsg"
                        validationLogs += logEntry
                        Log.i(TAG, "schema_validation: $logEntry")

                        val payload: JsonObject = if (!schemaOk) {
                            buildJsonObject {
                                put("ok", false)
                                put("error", "Schema validation failed: $schemaMsg")
                            }
                        } else if (readOnlyGuard && call.name == "propose_trade") {
                            buildJsonObject {
                                put("ok", false)
                                put("error", "propose_trade is blocked during read-only smoke test.")
                            }
                        } else {
                            when (call.name) {
                                "get_coinbase_market_quote" -> handleCoinbaseQuoteTool(call.args).also { quoteJson ->
                                    val fetchedSpot = runCatching {
                                        quoteJson["spot_usd"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                                    }.getOrNull()
                                    val pairStr = runCatching {
                                        quoteJson["pair"]?.jsonPrimitive?.contentOrNull
                                    }.getOrNull()
                                    if (pairStr == "ETH-USD" && fetchedSpot != null && fetchedSpot > 0.0) {
                                        liveEthUsd = fetchedSpot
                                    }
                                }

                                "check_base_wallet_status" -> handleBaseWalletStatusTool(call.args)

                                "verify_base_transaction" -> handleVerifyBaseTxTool(call.args)

                                "propose_trade" -> {
                                    val input = parseTradeInput(call.args, policy.defaultRouterAddress, cleanInstruction)
                                    val result = AgentWalletEngine.evaluate(
                                        input = input,
                                        policy = policy,
                                        ethUsdPrice = liveEthUsd,
                                        spentTodayUsd = spentTodayUsd,
                                        liveMode = liveMode,
                                    )
                                    evaluatedCalls += AgentEvaluatedCall(input = input, result = result)
                                    result.toToolResponseJsonObject()
                                }

                                else -> buildJsonObject {
                                    put("error", JsonPrimitive("Unknown function '${call.name}'."))
                                }
                            }
                        }
                        responseParts += FunctionResponsePart(
                            name = call.name,
                            response = payload,
                            id = call.id,
                        )
                    }

                    response = chat.sendMessage(
                        content("user") {
                            responseParts.forEach { part(it) }
                        }
                    )
                    recordUsage("turn_$turn", response)
                }

                val modelText = response.text?.trim().orEmpty()
                if (modelText.isNotEmpty()) {
                    modelText
                } else {
                    evaluatedCalls.lastOrNull()?.result?.verdictReason
                        ?: "Agent completed tool inspection without proposing a trade."
                }
            }

            Result.success(
                AgentExecutionOutcome(
                    finalSummary = summary,
                    evaluatedCalls = evaluatedCalls,
                    modelId = MODEL_ID,
                    toolsUsed = toolsUsed.toList(),
                    usageMetadata = TokenUsageSummary(
                        promptTokens = totalPromptTokens,
                        candidateTokens = totalCandidateTokens,
                        totalTokens = totalTokenCount,
                    ),
                    schemaValidationLogs = validationLogs.toList(),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini trade agent timed out", e)
            Result.failure(
                IllegalStateException("Gemini trade agent timed out after 60 seconds. Please try again.", e)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini trade agent execution failed", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Firebase AI Logic trade agent failed.", e)
            )
        }
    }

    fun validateToolArguments(toolName: String, args: Map<String, JsonElement>): Pair<Boolean, String> {
        return when (toolName) {
            "get_coinbase_market_quote" -> {
                val pair = strArg(args, "pair")
                if (pair.isBlank() || !pair.contains("-")) {
                    false to "Required 'pair' must be a Coinbase symbol like ETH-USD (got '$pair')."
                } else {
                    true to "pair=$pair validated against string schema"
                }
            }
            "check_base_wallet_status" -> {
                val addr = strArg(args, "address")
                val valid = addr.isBlank() ||
                    addr.equals("leonardg.base.eth", ignoreCase = true) ||
                    Regex("^0x[a-fA-F0-9]{40}$").matches(addr)
                if (!valid) {
                    false to "Invalid EVM/ENS 'address': $addr"
                } else {
                    true to "address=${addr.ifBlank { "default_treasury" }} validated against EVM address schema"
                }
            }
            "verify_base_transaction" -> {
                val hash = strArg(args, "tx_hash")
                if (!Regex("^0x[a-fA-F0-9]{64}$").matches(hash)) {
                    false to "Required 'tx_hash' must be a 66-character 0x hex string."
                } else {
                    true to "tx_hash=${hash.take(12)}... validated"
                }
            }
            "propose_trade" -> {
                val action = strArg(args, "action")
                val token = strArg(args, "token")
                val tokenOut = strArg(args, "token_out")
                val amount = strArg(args, "amount").toDoubleOrNull()
                val to = strArg(args, "to")
                val slippage = args["slippage_bps"]?.let {
                    runCatching { it.jsonPrimitive.intOrNull ?: it.jsonPrimitive.contentOrNull?.toIntOrNull() }.getOrNull()
                }
                when {
                    action != "swap" -> false to "action must equal 'swap' (got '$action')"
                    token.isBlank() || tokenOut.isBlank() -> false to "token and token_out are required"
                    amount == null || amount <= 0.0 -> false to "amount must be a positive decimal string"
                    !Regex("^0x[a-fA-F0-9]{40}$").matches(to) -> false to "to must be a 42-char 0x address"
                    slippage == null || slippage !in 1..1000 -> false to "slippage_bps must be integer 1..1000"
                    else -> true to "swap($amount $token -> $tokenOut, slippage=${slippage}bps) validated"
                }
            }
            else -> false to "Unknown tool '$toolName'"
        }
    }

    private suspend fun handleCoinbaseQuoteTool(args: Map<String, JsonElement>): JsonObject {
        val pair = strArg(args, "pair", "ETH-USD").ifBlank { "ETH-USD" }
        return coinbaseClient.fetchPairQuote(pair).fold(
            onSuccess = { q ->
                buildJsonObject {
                    put("ok", true)
                    put("pair", q.pair)
                    put("base_symbol", q.baseSymbol)
                    put("spot_usd", q.spotUsd)
                    q.open24hUsd?.let { put("open_24h_usd", it) }
                    q.high24hUsd?.let { put("high_24h_usd", it) }
                    q.low24hUsd?.let { put("low_24h_usd", it) }
                    q.change24hPercent?.let { put("change_24h_percent", it) }
                    q.volume24hBase?.let { put("volume_24h_base", it) }
                    put("source", "api.coinbase.com")
                }
            },
            onFailure = { err ->
                buildJsonObject {
                    put("ok", false)
                    put("pair", pair)
                    put("error", err.message ?: "Unable to fetch Coinbase quote.")
                }
            },
        )
    }

    private suspend fun handleBaseWalletStatusTool(args: Map<String, JsonElement>): JsonObject {
        val rawAddr = strArg(args, "address", AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
            .ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val resolvedAddr = if (rawAddr.equals("leonardg.base.eth", ignoreCase = true)) {
            AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        } else {
            rawAddr
        }
        return baseRpcClient.fetchAddressTelemetry(resolvedAddr).fold(
            onSuccess = { telemetry ->
                buildJsonObject {
                    put("ok", true)
                    put("address", telemetry.address)
                    put("eth_balance", telemetry.ethBalanceFormatted)
                    put("tx_count", telemetry.txCount)
                    put("eip7702_delegated_to", telemetry.eip7702DelegatedTo ?: "none")
                    put("rpc_endpoint", telemetry.rpcEndpoint)
                }
            },
            onFailure = { err ->
                buildJsonObject {
                    put("ok", false)
                    put("address", resolvedAddr)
                    put("error", err.message ?: "Unable to query Base RPC address status.")
                }
            },
        )
    }

    private suspend fun handleVerifyBaseTxTool(args: Map<String, JsonElement>): JsonObject {
        val txHash = strArg(args, "tx_hash", AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH)
            .ifBlank { AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH }
        return baseRpcClient.verifyTransaction(txHash).fold(
            onSuccess = { res ->
                buildJsonObject {
                    put("ok", true)
                    put("tx_hash", res.txHash)
                    put("is_indexed", res.isIndexed)
                    put("status", res.statusLabel)
                    res.blockNumber?.let { put("block_number", it) }
                    res.fromAddress?.let { put("from", it) }
                    res.toAddress?.let { put("to", it) }
                    res.valueEthFormatted?.let { put("value_eth", it) }
                    res.gasUsed?.let { put("gas_used", it) }
                    put("basescan_url", res.baseScanUrl)
                    put("rpc_endpoint", res.rpcEndpoint)
                }
            },
            onFailure = { err ->
                buildJsonObject {
                    put("ok", false)
                    put("tx_hash", txHash)
                    put("error", err.message ?: "Unable to verify Base transaction hash.")
                }
            },
        )
    }

    private fun strArg(args: Map<String, JsonElement>, key: String, default: String = ""): String {
        val elem = args[key] ?: return default
        return runCatching { elem.jsonPrimitive.contentOrNull }.getOrNull()?.trim() ?: default
    }

    private fun parseTradeInput(
        args: Map<String, JsonElement>,
        defaultRouter: String,
        fallbackReason: String,
    ): ProposeTradeInput {
        fun intArg(key: String, default: Int): Int {
            val elem = args[key] ?: return default
            return runCatching {
                val prim = elem.jsonPrimitive
                prim.intOrNull ?: prim.contentOrNull?.toDoubleOrNull()?.toInt()
            }.getOrNull() ?: default
        }

        return ProposeTradeInput(
            action = strArg(args, "action", "swap"),
            token = strArg(args, "token", "USDC"),
            tokenOut = strArg(args, "token_out", "ETH"),
            amount = strArg(args, "amount", "0"),
            to = strArg(args, "to", defaultRouter).ifBlank { defaultRouter },
            slippageBps = intArg("slippage_bps", 50),
            reason = strArg(args, "reason", fallbackReason).ifBlank { fallbackReason },
        )
    }
}
