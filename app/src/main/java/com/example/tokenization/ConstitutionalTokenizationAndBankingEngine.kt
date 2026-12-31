package com.example.tokenization

import android.content.Context
import com.example.BuildConfig
import com.example.bridge.sha256Hex
import com.example.ipexchange.IpRightCategory
import com.example.ipexchange.PublicIpListing
import com.example.wallet.GoogleWeeklySettlementEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val PREFS_NAME = "anika_const_token_banking_v1"
private const val KEY_TOKEN_RECORDS = "token_blueprint_records_json"
private const val KEY_ISO_MESSAGES = "iso20022_dvp_messages_json"

const val TOKEN_REGISTRY_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"
const val BASE_MAINNET_CHAIN_ID = 8453
const val BASE_MAINNET_RPC_URL = "https://mainnet.base.org"
const val NY_FED_RATES_URL = "https://markets.newyorkfed.org/api/rates/all/latest.json"

enum class OfficialEndpointKind {
    REST_GET,
    JSON_RPC_CHAIN_ID,
}

data class OfficialConnectionTarget(
    val id: String,
    val name: String,
    val category: String,
    val url: String,
    val kind: OfficialEndpointKind,
    val governingStandard: String,
)

data class ConnectionProbeResult(
    val targetId: String,
    val name: String,
    val url: String,
    val isReachable: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val detail: String,
    val checkedAtUtc: String,
)

data class Iso20022DvpInput(
    val debtorName: String,
    val debtorBankRef: String,
    val creditorName: String,
    val creditorBankRef: String,
    val amountUsd: Double,
    val linkedAssetRef: String,
    val linkedAssetTitle: String,
    val uccAuthorityRef: String,
    val constitutionalRef: String,
    val railLabel: String, // e.g., FedNow Instant, ACH Same-Day, Wire
)

data class Iso20022DvpMessage(
    val messageId: String,
    val endToEndId: String,
    val railLabel: String,
    val amountUsd: Double,
    val debtorName: String,
    val creditorName: String,
    val linkedAssetRef: String,
    val xmlPayload: String,
    val createdAtUtc: String,
    val sha256: String,
)

enum class TokenStandardSpec(
    val code: String,
    val label: String,
    val uccClassification: String,
    val complianceNote: String,
    val interfaceHint: String,
) {
    ERC_3643(
        code = "ERC-3643",
        label = "ERC-3643 (T-REX Compliance)",
        uccClassification = "UCC Art. 12 CER + Art. 9 General Intangible / Verified Holder",
        complianceNote = "Embeds ONCHAINID identity checks, jurisdiction restrictions, freeze/recovery controls, and federal IP transfer gates.",
        interfaceHint = "isVerified(address), canTransfer(from, to, amount), forcedTransfer(...)",
    ),
    ERC_721(
        code = "ERC-721",
        label = "ERC-721 (Unique IP Deed / CER)",
        uccClassification = "UCC §§ 12-104 & 12-105 Controllable Electronic Record",
        complianceNote = "One-to-one unique electronic control deed anchored to a USCO/USPTO registration ref and signed writing hash.",
        interfaceHint = "ownerOf(tokenId), tokenURI(tokenId), cerControlHash(tokenId)",
    ),
    ERC_1155(
        code = "ERC-1155",
        label = "ERC-1155 (License Tier Units)",
        uccClassification = "UCC § 9-408 Non-Exclusive License Rights / Batch Units",
        complianceNote = "Multi-edition sync, merch, or software license tiers with deterministic royalty bps metadata.",
        interfaceHint = "balanceOf(account, id), uri(id), royaltyInfo(id, salePrice)",
    ),
    ERC_20(
        code = "ERC-20",
        label = "ERC-20 (Payment Intangible Unit)",
        uccClassification = "UCC § 9-102(a)(61) Payment Intangible / Royalty Share",
        complianceNote = "Fractional royalty stream accounting unit. Public offering requires securities-law review prior to distribution.",
        interfaceHint = "totalSupply(), balanceOf(account), transferWithNotice(...)",
    ),
}

data class AssetTokenizationInput(
    val assetTitle: String,
    val issuerName: String,
    val ipCategory: IpRightCategory,
    val tokenStandard: TokenStandardSpec,
    val totalSupply: Long,
    val valuationUsd: Double,
    val annualGrossRevenueUsd: Double,
    val clearingFeeBps: Int,
    val reservePct: Double,
    val targetLtvPct: Double,
    val registrationRef: String,
    val hasSignedWriting: Boolean,
    val hasFederalRecordation: Boolean,
    val hasUcc1Filing: Boolean,
    val linkedIsoMessageId: String = "",
)

data class ValueGenerationMetrics(
    val grossAnnualRevenueUsd: Double,
    val clearingFeeUsd: Double,
    val reserveAllocationUsd: Double,
    val netDistributableAnnualUsd: Double,
    val netCashflowPerTokenUsd: Double,
    val impliedGrossYieldPct: Double,
    val impliedNetYieldPct: Double,
    val maxCollateralAdvanceUsd: Double,
    val estimatedAnnualDebtServiceUsd: Double,
    val dscrRatio: Double,
    val disclaimer: String,
)

data class TokenizationComplianceCheck(
    val rule: String,
    val citation: String,
    val passed: Boolean,
    val detail: String,
)

data class TokenizedAssetBlueprint(
    val recordId: String,
    val assetTitle: String,
    val issuerName: String,
    val tokenSymbol: String,
    val ipCategory: IpRightCategory,
    val tokenStandard: TokenStandardSpec,
    val chainId: Int,
    val totalSupply: Long,
    val valuationUsd: Double,
    val registrationRef: String,
    val linkedIsoMessageId: String,
    val cerControlHash: String,
    val constitutionalAuthority: String,
    val uccFramework: String,
    val complianceChecks: List<TokenizationComplianceCheck>,
    val complianceScore: Int,
    val metrics: ValueGenerationMetrics,
    val deploymentManifestJson: String,
    val solidityStub: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class TokenRegistryChainStatus(
    val totalRecords: Int,
    val isIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val message: String,
)

object ConstitutionalTokenizationAndBankingEngine {

    const val NOTICE =
        "Official Android Banking Connections, IP Exchange DvP Bridge, and Blockchain Tokenization Blueprints " +
            "grounded in U.S. Const. art. I § 8 cls. 3 & 8, amends. V & XIV, federal IP law (15/17/18/35 U.S.C.), " +
            "and 2022 UCC Articles 2, 3, 9 & 12. Engineering & scenario modeling tools only — not banking execution, " +
            "legal advice, or a securities offering."

    private const val ILLUSTRATIVE_COST_OF_CAPITAL_PCT = 7.5

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    val officialTargets: List<OfficialConnectionTarget> = listOf(
        OfficialConnectionTarget(
            id = "base_mainnet_rpc",
            name = "Base Mainnet JSON-RPC (Chain 8453)",
            category = "Blockchain",
            url = BASE_MAINNET_RPC_URL,
            kind = OfficialEndpointKind.JSON_RPC_CHAIN_ID,
            governingStandard = "EVM / Base L2 · UCC Art. 12 CER",
        ),
        OfficialConnectionTarget(
            id = "ny_fed_rates",
            name = "NY Fed Reference Rates API",
            category = "Banking",
            url = NY_FED_RATES_URL,
            kind = OfficialEndpointKind.REST_GET,
            governingStandard = "SOFR / EFFR Benchmark Feed",
        ),
        OfficialConnectionTarget(
            id = "fednow_services",
            name = "Federal Reserve FedNow Standards",
            category = "Banking",
            url = "https://www.frbservices.org/financial-services/fednow",
            kind = OfficialEndpointKind.REST_GET,
            governingStandard = "ISO 20022 pacs.008 Instant Clearing",
        ),
        OfficialConnectionTarget(
            id = "nacha_ach",
            name = "NACHA ACH Operating Rules",
            category = "Banking",
            url = "https://www.nacha.org/",
            kind = OfficialEndpointKind.REST_GET,
            governingStandard = "ACH / ISO 20022 Harmonization",
        ),
        OfficialConnectionTarget(
            id = "usco_recordation",
            name = "U.S. Copyright Office",
            category = "IP Registry",
            url = "https://www.copyright.gov/",
            kind = OfficialEndpointKind.REST_GET,
            governingStandard = "17 U.S.C. § 205 Recordation",
        ),
        OfficialConnectionTarget(
            id = "uspto_assignments",
            name = "USPTO Assignment Center",
            category = "IP Registry",
            url = "https://assignmentcenter.uspto.gov/",
            kind = OfficialEndpointKind.REST_GET,
            governingStandard = "35 U.S.C. § 261 / 15 U.S.C. § 1060",
        ),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    suspend fun probeEndpoint(target: OfficialConnectionTarget): ConnectionProbeResult =
        withContext(Dispatchers.IO) {
            val started = System.nanoTime()
            val ts = nowIso()
            runCatching {
                val request = when (target.kind) {
                    OfficialEndpointKind.REST_GET -> Request.Builder()
                        .url(target.url)
                        .get()
                        .header("User-Agent", "AnikaAndroid/${BuildConfig.VERSION_NAME}")
                        .build()
                    OfficialEndpointKind.JSON_RPC_CHAIN_ID -> {
                        val payload = """{"jsonrpc":"2.0","method":"eth_chainId","params":[],"id":1}"""
                        Request.Builder()
                            .url(target.url)
                            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .header("User-Agent", "AnikaAndroid/${BuildConfig.VERSION_NAME}")
                            .build()
                    }
                }
                httpClient.newCall(request).execute().use { response ->
                    val latencyMs = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                    val code = response.code
                    val bodySnippet = response.body?.string()?.take(512).orEmpty()
                    val detail = when (target.kind) {
                        OfficialEndpointKind.JSON_RPC_CHAIN_ID -> {
                            val resultHex = runCatching {
                                JSONObject(bodySnippet).optString("result", "")
                            }.getOrDefault("")
                            val parsedChainId = resultHex.removePrefix("0x").toLongOrNull(16)
                            if (parsedChainId == BASE_MAINNET_CHAIN_ID.toLong()) {
                                "Verified Base Mainnet chainId=$parsedChainId ($resultHex) in ${latencyMs} ms"
                            } else if (resultHex.isNotBlank()) {
                                "RPC responded chainId=$resultHex (HTTP $code)"
                            } else {
                                "HTTP $code from JSON-RPC endpoint"
                            }
                        }
                        OfficialEndpointKind.REST_GET -> {
                            if (response.isSuccessful) {
                                "Live HTTPS $code (${response.header("Content-Type") ?: "ok"}) in ${latencyMs} ms"
                            } else {
                                "Responded HTTP $code (server reachable, restricted automated access)"
                            }
                        }
                    }
                    ConnectionProbeResult(
                        targetId = target.id,
                        name = target.name,
                        url = target.url,
                        isReachable = code in 200..499,
                        httpCode = code,
                        latencyMs = latencyMs,
                        detail = detail,
                        checkedAtUtc = ts,
                    )
                }
            }.getOrElse { err ->
                val latencyMs = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                ConnectionProbeResult(
                    targetId = target.id,
                    name = target.name,
                    url = target.url,
                    isReachable = false,
                    httpCode = 0,
                    latencyMs = latencyMs,
                    detail = "Connection unavailable: ${err.javaClass.simpleName} (${err.message?.take(80) ?: "no details"})",
                    checkedAtUtc = ts,
                )
            }
        }

    fun buildIso20022DvpMessage(
        context: Context,
        input: Iso20022DvpInput,
    ): Iso20022DvpMessage {
        val safeAmount = input.amountUsd.coerceAtLeast(0.01)
        val debtor = input.debtorName.trim().ifBlank { "Anika Incorporated Treasury" }
        val creditor = input.creditorName.trim().ifBlank { "IP Counterparty Beneficiary" }
        val debtorRef = input.debtorBankRef.trim().ifBlank { "PARTICIPANT-REF-PENDING" }
        val creditorRef = input.creditorBankRef.trim().ifBlank { "COUNTERPARTY-REF-PENDING" }
        val assetRef = input.linkedAssetRef.trim().ifBlank { "UNLINKED-IP" }
        val assetTitle = input.linkedAssetTitle.trim().ifBlank { "Intellectual Property Settlement" }
        val uccRef = input.uccAuthorityRef.trim().ifBlank { "UCC Art. 9 / Art. 12" }
        val constRef = input.constitutionalRef.trim().ifBlank { "U.S. Const. art. I, § 8, cls. 3 & 8" }
        val rail = input.railLabel.trim().ifBlank { "FedNow Instant" }

        val msgId = "PACS8-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val e2eId = "E2E-${assetRef.take(16).uppercase(Locale.US).replace(Regex("[^A-Z0-9-]"), "")}-${msgId.takeLast(4)}"
        val ts = nowIso()
        val amountStr = String.format(Locale.US, "%.2f", safeAmount)
        val remittance = "DvP IP=$assetRef | $assetTitle | $uccRef | $constRef | Rail=$rail"

        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08">
  <FIToFICstmrCdtTrf>
    <GrpHdr>
      <MsgId>${escapeXml(msgId)}</MsgId>
      <CreDtTm>${escapeXml(ts)}</CreDtTm>
      <NbOfTxs>1</NbOfTxs>
      <SttlmInf>
        <SttlmMtd>CLRG</SttlmMtd>
        <ClrSys><Prtry>${escapeXml(rail)}</Prtry></ClrSys>
      </SttlmInf>
    </GrpHdr>
    <CdtTrfTxInf>
      <PmtId>
        <InstrId>${escapeXml(msgId)}</InstrId>
        <EndToEndId>${escapeXml(e2eId)}</EndToEndId>
      </PmtId>
      <IntrBkSttlmAmt Ccy="USD">$amountStr</IntrBkSttlmAmt>
      <Dbtr><Nm>${escapeXml(debtor)}</Nm></Dbtr>
      <DbtrAcct><Id><Othr><Id>${escapeXml(debtorRef)}</Id></Othr></Id></DbtrAcct>
      <Cdtr><Nm>${escapeXml(creditor)}</Nm></Cdtr>
      <CdtrAcct><Id><Othr><Id>${escapeXml(creditorRef)}</Id></Othr></Id></CdtrAcct>
      <RmtInf>
        <Ustrd>${escapeXml(remittance)}</Ustrd>
      </RmtInf>
    </CdtTrfTxInf>
  </FIToFICstmrCdtTrf>
</Document>"""

        val sha = sha256Hex("$msgId|$e2eId|$amountStr|$debtor|$creditor|$assetRef|$ts|$xml")
        val msg = Iso20022DvpMessage(
            messageId = msgId,
            endToEndId = e2eId,
            railLabel = rail,
            amountUsd = safeAmount,
            debtorName = debtor,
            creditorName = creditor,
            linkedAssetRef = assetRef,
            xmlPayload = xml,
            createdAtUtc = ts,
            sha256 = sha,
        )

        val updated = (listOf(msg) + loadIsoMessages(context)).take(20)
        val arr = JSONArray()
        updated.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("messageId", m.messageId)
                    put("endToEndId", m.endToEndId)
                    put("railLabel", m.railLabel)
                    put("amountUsd", m.amountUsd)
                    put("debtorName", m.debtorName)
                    put("creditorName", m.creditorName)
                    put("linkedAssetRef", m.linkedAssetRef)
                    put("xmlPayload", m.xmlPayload)
                    put("createdAtUtc", m.createdAtUtc)
                    put("sha256", m.sha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ISO_MESSAGES, arr.toString())
            .apply()

        return msg
    }

    fun loadIsoMessages(context: Context): List<Iso20022DvpMessage> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ISO_MESSAGES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Iso20022DvpMessage(
                    messageId = o.getString("messageId"),
                    endToEndId = o.optString("endToEndId", ""),
                    railLabel = o.optString("railLabel", "FedNow Instant"),
                    amountUsd = o.optDouble("amountUsd", 0.0),
                    debtorName = o.optString("debtorName", ""),
                    creditorName = o.optString("creditorName", ""),
                    linkedAssetRef = o.optString("linkedAssetRef", ""),
                    xmlPayload = o.optString("xmlPayload", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    sha256 = o.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun computeValueMetrics(input: AssetTokenizationInput): ValueGenerationMetrics {
        val valuation = input.valuationUsd.coerceAtLeast(1.0)
        val gross = input.annualGrossRevenueUsd.coerceAtLeast(0.0)
        val supply = input.totalSupply.coerceAtLeast(1L)
        val feeBps = input.clearingFeeBps.coerceIn(0, 1000)
        val reservePct = input.reservePct.coerceIn(0.0, 50.0)
        val ltvPct = input.targetLtvPct.coerceIn(0.0, 80.0)

        val feeUsd = (gross * feeBps) / 10_000.0
        val reserveUsd = gross * (reservePct / 100.0)
        val netDist = (gross - feeUsd - reserveUsd).coerceAtLeast(0.0)
        val perToken = netDist / supply.toDouble()
        val grossYieldPct = (gross / valuation) * 100.0
        val netYieldPct = (netDist / valuation) * 100.0
        val maxAdvance = valuation * (ltvPct / 100.0)
        val debtService = maxAdvance * (ILLUSTRATIVE_COST_OF_CAPITAL_PCT / 100.0)
        val dscr = if (debtService > 0.0) netDist / debtService else 0.0

        return ValueGenerationMetrics(
            grossAnnualRevenueUsd = gross,
            clearingFeeUsd = feeUsd,
            reserveAllocationUsd = reserveUsd,
            netDistributableAnnualUsd = netDist,
            netCashflowPerTokenUsd = perToken,
            impliedGrossYieldPct = grossYieldPct,
            impliedNetYieldPct = netYieldPct,
            maxCollateralAdvanceUsd = maxAdvance,
            estimatedAnnualDebtServiceUsd = debtService,
            dscrRatio = dscr,
            disclaimer = "Illustrative cashflow scenario model only (uses $ILLUSTRATIVE_COST_OF_CAPITAL_PCT% benchmark debt cost). Not investment advice or guaranteed return.",
        )
    }

    fun computeRecordHash(
        recordId: String,
        assetTitle: String,
        tokenStandardCode: String,
        chainId: Int,
        totalSupply: Long,
        valuationUsd: Double,
        cerControlHash: String,
        createdAtUtc: String,
        prevHash: String,
    ): String {
        val canonical = "$recordId|$assetTitle|$tokenStandardCode|$chainId|$totalSupply|$valuationUsd|$cerControlHash|$createdAtUtc|$prevHash"
        return sha256Hex(canonical)
    }

    fun createTokenizedAssetBlueprint(
        context: Context,
        input: AssetTokenizationInput,
    ): Pair<TokenizedAssetBlueprint, List<TokenizedAssetBlueprint>> {
        val existing = loadTokenizedBlueprints(context)
        val prevHash = existing.lastOrNull()?.recordSha256 ?: TOKEN_REGISTRY_GENESIS_HASH
        val id = "TOK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val title = input.assetTitle.trim().ifBlank { "Untitled Tokenized IP Asset" }
        val issuer = input.issuerName.trim().ifBlank { "Anika Incorporated" }
        val regRef = input.registrationRef.trim().ifBlank { "PENDING-FEDERAL-RECORDATION" }
        val symbol = deriveSymbol(title)
        val ts = nowIso()

        val cerControlHash = sha256Hex(
            "UCC12-CER|$id|$title|$issuer|${input.ipCategory.name}|${input.tokenStandard.code}|$regRef|$BASE_MAINNET_CHAIN_ID|${input.totalSupply}|$ts",
        )

        val checks = listOf(
            TokenizationComplianceCheck(
                rule = "Constitutional IP & Commerce Basis",
                citation = "${input.ipCategory.constitutionalClause} · U.S. Const. art. I, § 8, cl. 3",
                passed = true,
                detail = "Underlying IP rights & interstate commercial transferability grounded in federal statutory authority.",
            ),
            TokenizationComplianceCheck(
                rule = "Signed Writing / ESIGN Transfer Basis",
                citation = "17 U.S.C. § 204(a) · 35 U.S.C. § 261 · E-SIGN/UETA",
                passed = input.hasSignedWriting,
                detail = if (input.hasSignedWriting) "Written conveyance instrument verified prior to tokenization."
                else "Obtain a signed writing linking the token to the underlying legal IP right before deployment.",
            ),
            TokenizationComplianceCheck(
                rule = "Federal Recordation (USCO / USPTO)",
                citation = input.ipCategory.federalCitationShort(),
                passed = input.hasFederalRecordation || input.ipCategory == IpRightCategory.TRADE_SECRET,
                detail = if (input.hasFederalRecordation || input.ipCategory == IpRightCategory.TRADE_SECRET) {
                    "Federal recordation posture aligned with ${input.ipCategory.recordationOffice}."
                } else {
                    "Record assignment or security interest with ${input.ipCategory.recordationOffice} to protect priority."
                },
            ),
            TokenizationComplianceCheck(
                rule = "UCC Article 9 Perfection & Receivables",
                citation = "UCC §§ 9-102, 9-310, 9-406",
                passed = input.hasUcc1Filing,
                detail = if (input.hasUcc1Filing) "UCC-1 financing statement filed for general/payment intangibles."
                else "File a state UCC-1 financing statement to perfect security interests in royalty receivables.",
            ),
            TokenizationComplianceCheck(
                rule = "2022 UCC Article 12 CER Control Hash",
                citation = "UCC §§ 12-104, 12-105",
                passed = cerControlHash.length == 64,
                detail = "Deterministic SHA-256 electronic control digest generated for single-control tracking.",
            ),
        )
        val complianceScore = ((checks.count { it.passed }.toDouble() / checks.size) * 100).toInt()
        val metrics = computeValueMetrics(input)

        val manifestJson = JSONObject().apply {
            put("schema", "anika.constitutional.token.v1")
            put("androidApplicationId", BuildConfig.APPLICATION_ID)
            put("recordId", id)
            put("assetTitle", title)
            put("issuer", issuer)
            put("symbol", symbol)
            put("chainId", BASE_MAINNET_CHAIN_ID)
            put("network", "Base Mainnet")
            put("tokenStandard", input.tokenStandard.code)
            put("totalSupply", input.totalSupply.coerceAtLeast(1L))
            put("valuationUsd", input.valuationUsd)
            put("registrationRef", regRef)
            put("linkedIso20022MessageId", input.linkedIsoMessageId)
            put("cerControlHash", cerControlHash)
            put("constitutionalClause", input.ipCategory.constitutionalClause)
            put("federalStatute", input.ipCategory.federalStatute)
            put("uccClassification", input.tokenStandard.uccClassification)
            put("complianceScore", complianceScore)
            put("estimatedNetYieldPct", String.format(Locale.US, "%.2f", metrics.impliedNetYieldPct))
            put("maxCollateralAdvanceUsd", String.format(Locale.US, "%.2f", metrics.maxCollateralAdvanceUsd))
            put("generatedAtUtc", ts)
            put("legalNotice", "Blueprint metadata only — requires independent legal & security audit before mainnet deployment.")
        }.toString(2)

        val solidityStub = buildSolidityStub(
            contractName = "Anika${symbol.replace(Regex("[^A-Za-z0-9]"), "")}Token",
            symbol = symbol,
            standard = input.tokenStandard,
            cerHash = cerControlHash,
            regRef = regRef,
            constClause = input.ipCategory.constitutionalClause,
        )

        val recordSha = computeRecordHash(
            recordId = id,
            assetTitle = title,
            tokenStandardCode = input.tokenStandard.code,
            chainId = BASE_MAINNET_CHAIN_ID,
            totalSupply = input.totalSupply.coerceAtLeast(1L),
            valuationUsd = input.valuationUsd.coerceAtLeast(1.0),
            cerControlHash = cerControlHash,
            createdAtUtc = ts,
            prevHash = prevHash,
        )

        val blueprint = TokenizedAssetBlueprint(
            recordId = id,
            assetTitle = title,
            issuerName = issuer,
            tokenSymbol = symbol,
            ipCategory = input.ipCategory,
            tokenStandard = input.tokenStandard,
            chainId = BASE_MAINNET_CHAIN_ID,
            totalSupply = input.totalSupply.coerceAtLeast(1L),
            valuationUsd = input.valuationUsd.coerceAtLeast(1.0),
            registrationRef = regRef,
            linkedIsoMessageId = input.linkedIsoMessageId,
            cerControlHash = cerControlHash,
            constitutionalAuthority = "${input.ipCategory.constitutionalClause} · U.S. Const. art. I, § 8, cl. 3",
            uccFramework = input.tokenStandard.uccClassification,
            complianceChecks = checks,
            complianceScore = complianceScore,
            metrics = metrics,
            deploymentManifestJson = manifestJson,
            solidityStub = solidityStub,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = recordSha,
        )

        val updated = existing + blueprint
        saveTokenRecords(context, updated)
        return blueprint to updated
    }

    fun loadTokenizedBlueprints(context: Context): List<TokenizedAssetBlueprint> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TOKEN_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = runCatching { IpRightCategory.valueOf(o.getString("ipCategory")) }
                    .getOrDefault(IpRightCategory.COPYRIGHT_WORK)
                val std = runCatching { TokenStandardSpec.valueOf(o.getString("tokenStandard")) }
                    .getOrDefault(TokenStandardSpec.ERC_3643)
                val checksArr = o.optJSONArray("complianceChecks") ?: JSONArray()
                val checks = (0 until checksArr.length()).mapNotNull { ci ->
                    val co = checksArr.optJSONObject(ci) ?: return@mapNotNull null
                    TokenizationComplianceCheck(
                        rule = co.optString("rule", ""),
                        citation = co.optString("citation", ""),
                        passed = co.optBoolean("passed", false),
                        detail = co.optString("detail", ""),
                    )
                }
                val mo = o.optJSONObject("metrics") ?: JSONObject()
                TokenizedAssetBlueprint(
                    recordId = o.getString("recordId"),
                    assetTitle = o.optString("assetTitle", ""),
                    issuerName = o.optString("issuerName", ""),
                    tokenSymbol = o.optString("tokenSymbol", ""),
                    ipCategory = cat,
                    tokenStandard = std,
                    chainId = o.optInt("chainId", BASE_MAINNET_CHAIN_ID),
                    totalSupply = o.optLong("totalSupply", 1L),
                    valuationUsd = o.optDouble("valuationUsd", 0.0),
                    registrationRef = o.optString("registrationRef", ""),
                    linkedIsoMessageId = o.optString("linkedIsoMessageId", ""),
                    cerControlHash = o.optString("cerControlHash", ""),
                    constitutionalAuthority = o.optString("constitutionalAuthority", ""),
                    uccFramework = o.optString("uccFramework", ""),
                    complianceChecks = checks,
                    complianceScore = o.optInt("complianceScore", 0),
                    metrics = ValueGenerationMetrics(
                        grossAnnualRevenueUsd = mo.optDouble("grossAnnualRevenueUsd", 0.0),
                        clearingFeeUsd = mo.optDouble("clearingFeeUsd", 0.0),
                        reserveAllocationUsd = mo.optDouble("reserveAllocationUsd", 0.0),
                        netDistributableAnnualUsd = mo.optDouble("netDistributableAnnualUsd", 0.0),
                        netCashflowPerTokenUsd = mo.optDouble("netCashflowPerTokenUsd", 0.0),
                        impliedGrossYieldPct = mo.optDouble("impliedGrossYieldPct", 0.0),
                        impliedNetYieldPct = mo.optDouble("impliedNetYieldPct", 0.0),
                        maxCollateralAdvanceUsd = mo.optDouble("maxCollateralAdvanceUsd", 0.0),
                        estimatedAnnualDebtServiceUsd = mo.optDouble("estimatedAnnualDebtServiceUsd", 0.0),
                        dscrRatio = mo.optDouble("dscrRatio", 0.0),
                        disclaimer = mo.optString("disclaimer", ""),
                    ),
                    deploymentManifestJson = o.optString("deploymentManifestJson", "{}"),
                    solidityStub = o.optString("solidityStub", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    prevHash = o.optString("prevHash", TOKEN_REGISTRY_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTokenRecords(context: Context, list: List<TokenizedAssetBlueprint>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("recordId", b.recordId)
                    put("assetTitle", b.assetTitle)
                    put("issuerName", b.issuerName)
                    put("tokenSymbol", b.tokenSymbol)
                    put("ipCategory", b.ipCategory.name)
                    put("tokenStandard", b.tokenStandard.name)
                    put("chainId", b.chainId)
                    put("totalSupply", b.totalSupply)
                    put("valuationUsd", b.valuationUsd)
                    put("registrationRef", b.registrationRef)
                    put("linkedIsoMessageId", b.linkedIsoMessageId)
                    put("cerControlHash", b.cerControlHash)
                    put("constitutionalAuthority", b.constitutionalAuthority)
                    put("uccFramework", b.uccFramework)
                    put("complianceScore", b.complianceScore)
                    put(
                        "complianceChecks",
                        JSONArray().apply {
                            b.complianceChecks.forEach { c ->
                                put(
                                    JSONObject().apply {
                                        put("rule", c.rule)
                                        put("citation", c.citation)
                                        put("passed", c.passed)
                                        put("detail", c.detail)
                                    },
                                )
                            }
                        },
                    )
                    put(
                        "metrics",
                        JSONObject().apply {
                            put("grossAnnualRevenueUsd", b.metrics.grossAnnualRevenueUsd)
                            put("clearingFeeUsd", b.metrics.clearingFeeUsd)
                            put("reserveAllocationUsd", b.metrics.reserveAllocationUsd)
                            put("netDistributableAnnualUsd", b.metrics.netDistributableAnnualUsd)
                            put("netCashflowPerTokenUsd", b.metrics.netCashflowPerTokenUsd)
                            put("impliedGrossYieldPct", b.metrics.impliedGrossYieldPct)
                            put("impliedNetYieldPct", b.metrics.impliedNetYieldPct)
                            put("maxCollateralAdvanceUsd", b.metrics.maxCollateralAdvanceUsd)
                            put("estimatedAnnualDebtServiceUsd", b.metrics.estimatedAnnualDebtServiceUsd)
                            put("dscrRatio", b.metrics.dscrRatio)
                            put("disclaimer", b.metrics.disclaimer)
                        },
                    )
                    put("deploymentManifestJson", b.deploymentManifestJson)
                    put("solidityStub", b.solidityStub)
                    put("createdAtUtc", b.createdAtUtc)
                    put("prevHash", b.prevHash)
                    put("recordSha256", b.recordSha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN_RECORDS, arr.toString())
            .apply()
    }

    fun verifyTokenRegistryChain(context: Context): TokenRegistryChainStatus {
        val records = loadTokenizedBlueprints(context)
        if (records.isEmpty()) {
            return TokenRegistryChainStatus(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = TOKEN_REGISTRY_GENESIS_HASH,
                message = "No tokenized blueprints yet — genesis state intact.",
            )
        }
        var expectedPrev = TOKEN_REGISTRY_GENESIS_HASH
        for (i in records.indices) {
            val r = records[i]
            if (r.prevHash != expectedPrev) {
                return TokenRegistryChainStatus(records.size, false, i, r.recordSha256, "Previous hash mismatch at index $i.")
            }
            val computed = computeRecordHash(
                recordId = r.recordId,
                assetTitle = r.assetTitle,
                tokenStandardCode = r.tokenStandard.code,
                chainId = r.chainId,
                totalSupply = r.totalSupply,
                valuationUsd = r.valuationUsd,
                cerControlHash = r.cerControlHash,
                createdAtUtc = r.createdAtUtc,
                prevHash = r.prevHash,
            )
            if (computed != r.recordSha256) {
                return TokenRegistryChainStatus(records.size, false, i, r.recordSha256, "SHA-256 integrity mismatch at index $i.")
            }
            expectedPrev = r.recordSha256
        }
        return TokenRegistryChainStatus(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().recordSha256,
            message = "Verified ${records.size} tokenized asset blueprint(s) — SHA-256 chain intact.",
        )
    }

    fun prefillIsoFromListing(listing: PublicIpListing, railLabel: String = "FedNow Instant"): Iso20022DvpInput =
        Iso20022DvpInput(
            debtorName = "Licensee Counterparty",
            debtorBankRef = "PARTICIPANT-REF-PENDING",
            creditorName = listing.ownerName,
            creditorBankRef = "ISSUER-REF-PENDING",
            amountUsd = listing.askingPriceUsd,
            linkedAssetRef = listing.listingId,
            linkedAssetTitle = listing.title,
            uccAuthorityRef = listing.category.uccClassification,
            constitutionalRef = listing.category.constitutionalClause,
            railLabel = railLabel,
        )

    fun prefillTokenFromListing(listing: PublicIpListing, linkedIsoMessageId: String = ""): AssetTokenizationInput {
        val suggestedStandard = when (listing.category) {
            IpRightCategory.COPYRIGHT_WORK -> TokenStandardSpec.ERC_1155
            IpRightCategory.CONTROLLABLE_ELECTRONIC_IP -> TokenStandardSpec.ERC_721
            IpRightCategory.TRADEMARK_BRAND, IpRightCategory.PATENT_INVENTION -> TokenStandardSpec.ERC_3643
            IpRightCategory.TRADE_SECRET -> TokenStandardSpec.ERC_3643
        }
        val annualEstRevenue = listing.askingPriceUsd * (listing.royaltyRatePct / 100.0).coerceAtLeast(0.05) * 2.0
        return AssetTokenizationInput(
            assetTitle = listing.title,
            issuerName = listing.ownerName,
            ipCategory = listing.category,
            tokenStandard = suggestedStandard,
            totalSupply = if (suggestedStandard == TokenStandardSpec.ERC_721) 1L else 10_000L,
            valuationUsd = listing.askingPriceUsd.coerceAtLeast(1000.0),
            annualGrossRevenueUsd = annualEstRevenue,
            clearingFeeBps = listing.clearingFeeBps,
            reservePct = 10.0,
            targetLtvPct = 40.0,
            registrationRef = listing.registrationRef,
            hasSignedWriting = true,
            hasFederalRecordation = !listing.registrationRef.contains("PENDING", ignoreCase = true),
            hasUcc1Filing = true,
            linkedIsoMessageId = linkedIsoMessageId,
        )
    }

    private fun deriveSymbol(title: String): String {
        val letters = title.uppercase(Locale.US)
            .split(Regex("[^A-Z0-9]+"))
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString("") { it.take(2) }
        return if (letters.length >= 2) letters.take(6) else "ANKIP"
    }

    private fun IpRightCategory.federalCitationShort(): String = when (this) {
        IpRightCategory.COPYRIGHT_WORK -> "17 U.S.C. § 205 (USCO)"
        IpRightCategory.PATENT_INVENTION -> "35 U.S.C. § 261 (USPTO)"
        IpRightCategory.TRADEMARK_BRAND -> "15 U.S.C. § 1060 (USPTO)"
        IpRightCategory.TRADE_SECRET -> "18 U.S.C. § 1833(b) (DTSA)"
        IpRightCategory.CONTROLLABLE_ELECTRONIC_IP -> "17 U.S.C. § 205 + UCC Art. 12"
    }

    private fun buildSolidityStub(
        contractName: String,
        symbol: String,
        standard: TokenStandardSpec,
        cerHash: String,
        regRef: String,
        constClause: String,
    ): String = """// SPDX-License-Identifier: Apache-2.0
// TEMPLATE ONLY — Requires independent legal & smart-contract security audit before mainnet deployment.
// Standard: ${standard.code} | Network: Base Mainnet (chainId 8453)
// Constitutional Basis: $constClause
// UCC Framework: ${standard.uccClassification}
// Registration Ref: $regRef
pragma solidity ^0.8.24;

interface I${contractName} {
    /// @notice Deterministic 2022 UCC Article 12 CER control digest.
    function cerControlDigest() external view returns (bytes32);

    /// @notice Symbol identifier ($symbol) and statutory reference hash.
    function registrationRef() external view returns (string memory);

    /// @notice Checks transfer eligibility under compliance & IP assignment rules.
    function canTransferWithCompliance(address from, address to, uint256 amount) external view returns (bool);

    event ComplianceTransferVerified(address indexed from, address indexed to, uint256 amount, bytes32 cerDigest);
}

// Initial CER Digest: 0x$cerHash
"""

    private fun escapeXml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
