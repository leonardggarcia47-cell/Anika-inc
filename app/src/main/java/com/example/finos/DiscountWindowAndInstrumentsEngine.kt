package com.example.finos

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val DW_PREFS = "anika_discount_window_instruments"
private const val KEY_DW_CONTROLS = "dw_oc10_controls_json"
private const val KEY_DW_PACKETS = "dw_pledge_packets_json"
private const val KEY_EXCHANGE_CHAIN = "instrument_exchange_chain_json"

const val INSTRUMENT_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

/**
 * Reference collateral benchmarks aligned with the July 1, 2026 simplified Federal Reserve
 * Discount Window margin structure (min / weighted average / max historical haircuts).
 * Always verify final haircut tables against https://www.frbdiscountwindow.org before pledging.
 */
enum class DiscountCollateralClass(
    val label: String,
    val categoryGroup: String,
    val minHaircutPct: Double,
    val weightedAvgHaircutPct: Double,
    val maxHaircutPct: Double,
    val exemptFromSecondaryAddOn: Boolean,
    val pledgeChannel: String,
) {
    US_TREASURY_SHORT("US Treasury (0-1Y)", "Securities", 1.0, 1.5, 2.0, true, "Fedwire Securities"),
    US_TREASURY_LONG("US Treasury (>5Y)", "Securities", 3.0, 5.0, 8.0, true, "Fedwire Securities"),
    AGENCY_MBS("Agency MBS (Guaranteed)", "Securities", 2.0, 4.0, 7.0, true, "Fedwire Securities"),
    MUNI_IG_BOND("Municipal Bond (IG)", "Securities", 4.0, 7.0, 12.0, false, "DTC Book-Entry"),
    CORP_IG_BOND("Corporate Bond (IG)", "Securities", 5.0, 9.0, 15.0, false, "DTC Book-Entry"),
    BIC_CI_LOAN("BIC C&I Loans", "Loans (BIC)", 15.0, 24.0, 35.0, false, "OC-10 BIC / ALD or GD"),
    BIC_CRE_LOAN("BIC Commercial RE Loans", "Loans (BIC)", 20.0, 30.0, 42.0, false, "OC-10 BIC / ALD or GD"),
    BIC_RES_MORTGAGE("BIC Residential Mortgages", "Loans (BIC)", 12.0, 20.0, 30.0, false, "OC-10 BIC / ALD or GD"),
    BIC_CONSUMER_AUTO("BIC Consumer / Auto Loans", "Loans (BIC)", 18.0, 28.0, 40.0, false, "OC-10 BIC / ALD or GD"),
}

enum class DiscountCreditProgram(
    val label: String,
    val defaultAnnualRatePct: Double,
    val maxTermDays: Int,
    val secondarySupervisoryAddOnPct: Double,
    val description: String,
) {
    PRIMARY_CREDIT(
        label = "Primary Credit",
        defaultAnnualRatePct = 4.25,
        maxTermDays = 90,
        secondarySupervisoryAddOnPct = 0.0,
        description = "Generally sound depository institutions; up to 90 days prepayable term.",
    ),
    SECONDARY_CREDIT(
        label = "Secondary Credit",
        defaultAnnualRatePct = 4.75,
        maxTermDays = 30,
        secondarySupervisoryAddOnPct = 5.0,
        description = "Backup facility (+50 bps typical spread; +5% supervisory haircut on non-Treasury/non-guaranteed-agency collateral).",
    ),
    SEASONAL_CREDIT(
        label = "Seasonal Credit",
        defaultAnnualRatePct = 4.40,
        maxTermDays = 270,
        secondarySupervisoryAddOnPct = 0.0,
        description = "Recurring seasonal liquidity needs for eligible smaller institutions.",
    ),
}

enum class BicSubmissionMode(
    val label: String,
    val description: String,
) {
    AUTOMATED_LOAN_DETAIL(
        label = "ALD (Weighted Avg)",
        description = "Uses loan-level Automated Loan Detail tape (weighted average benchmark haircut).",
    ),
    GROUP_DEPOSIT(
        label = "Group Deposit (Max)",
        description = "Pool-level Group Deposit applies the most restrictive/maximum benchmark haircut.",
    ),
}

data class DiscountWindowCalculation(
    val collateralClass: DiscountCollateralClass,
    val program: DiscountCreditProgram,
    val bicMode: BicSubmissionMode,
    val fairMarketValueUsd: Double,
    val requestedDrawUsd: Double,
    val annualRatePct: Double,
    val termDays: Int,
    val baseHaircutPct: Double,
    val secondaryAddOnPct: Double,
    val effectiveHaircutPct: Double,
    val advanceRatePct: Double,
    val lendableCollateralUsd: Double,
    val surplusOrDeficitUsd: Double,
    val isCollateralSufficient: Boolean,
    val interestAct360Usd: Double,
    val totalRepaymentUsd: Double,
    val statusNotice: String,
    val packetJson: String,
    val packetSha256: String,
)

enum class Oc10ControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

data class Oc10ReadinessControl(
    val id: String,
    val title: String,
    val reference: String,
    val requirement: String,
    val status: Oc10ControlStatus,
    val updatedAtUtc: String,
)

data class SavedDiscountPledgePacket(
    val id: String,
    val title: String,
    val collateralLabel: String,
    val programLabel: String,
    val lendableUsd: Double,
    val requestedDrawUsd: Double,
    val interestUsd: Double,
    val createdAtUtc: String,
    val packetJson: String,
    val sha256: String,
)

data class OfficialFedReferenceLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

data class FedRateProbeResult(
    val ok: Boolean,
    val summary: String,
    val latestDate: String,
    val rawExcerpt: String,
    val checkedAtUtc: String,
)

enum class InstrumentDiscountConvention(val label: String, val dayCount: Double) {
    BANK_DISCOUNT_ACT_360("Bank Discount (ACT/360)", 360.0),
    TRUE_PRESENT_VALUE_ACT_360("True PV Yield (ACT/360)", 360.0),
    TRUE_PRESENT_VALUE_ACT_365("True PV Yield (ACT/365)", 365.0),
}

data class InstrumentDiscountResult(
    val faceValueUsd: Double,
    val annualRatePct: Double,
    val daysToMaturity: Int,
    val convention: InstrumentDiscountConvention,
    val discountAmountUsd: Double,
    val netProceedsUsd: Double,
    val effectiveAnnualYieldPct: Double,
    val bankPayorNoticeDeadline: String,
    val nonBankPayorNoticeDeadline: String,
    val receiptSha256: String,
)

data class InstrumentExchangeEvalInput(
    val instrumentTitle: String,
    val isPhysicalSignedWriting: Boolean,
    val hasUnconditionalPromiseOrOrder: Boolean,
    val fixedAmountOfMoney: Boolean,
    val payableOrderOrBearer: Boolean,
    val includesChoiceOfLawOrForum: Boolean,
    val hasElectronicControl: Boolean,
    val paidForValue: Boolean,
    val inGoodFaith: Boolean,
    val withoutNoticeOfDefects: Boolean,
    val accountDebtorWaivedDefenses: Boolean,
)

enum class GoverningInstrumentRegime(val label: String) {
    UCC_ARTICLE_3_PAPER("UCC Article 3 (Paper Negotiable)"),
    UCC_ARTICLE_12_CER_ELECTRONIC("UCC Article 12 (Electronic CER)"),
    NON_NEGOTIABLE_CONTRACT("Non-Negotiable Contract / Assignment"),
}

data class InstrumentCriterionCheck(
    val label: String,
    val citation: String,
    val passed: Boolean,
    val detail: String,
)

data class InstrumentExchangeEvalResult(
    val regime: GoverningInstrumentRegime,
    val qualifiesForHdcOrTakeFree: Boolean,
    val summary: String,
    val checks: List<InstrumentCriterionCheck>,
    val reportSha256: String,
)

enum class IndorsementOrTransferType(
    val label: String,
    val citation: String,
) {
    BLANK("Blank Indorsement", "UCC § 3-205(b)"),
    SPECIAL("Special Indorsement", "UCC § 3-205(a)"),
    RESTRICTIVE("Restrictive (For Deposit Only)", "UCC § 3-206"),
    QUALIFIED_WITHOUT_RECOURSE("Qualified (Without Recourse)", "UCC § 3-415(b)"),
    ART_12_CONTROL_TRANSFER("Art. 12 Control Transfer", "UCC § 12-105"),
}

data class InstrumentTransferEntry(
    val index: Int,
    val transferId: String,
    val instrumentRef: String,
    val transferType: IndorsementOrTransferType,
    val fromParty: String,
    val toParty: String,
    val considerationUsd: Double,
    val memo: String,
    val timestampUtc: String,
    val prevHash: String,
    val entryHash: String,
)

data class InstrumentChainVerification(
    val totalEntries: Int,
    val isIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val message: String,
)

object DiscountWindowAndInstrumentsEngine {

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val officialFedLinks: List<OfficialFedReferenceLink> = listOf(
        OfficialFedReferenceLink(
            title = "Federal Reserve Discount Window Portal",
            subtitle = "Primary, Secondary & Seasonal Credit rules and live rate schedules",
            url = "https://www.frbdiscountwindow.org/",
        ),
        OfficialFedReferenceLink(
            title = "Collateral Valuation & Margins (July 1, 2026)",
            subtitle = "Simplified min / weighted avg / max loan margins and securities tables",
            url = "https://www.frbdiscountwindow.org/pages/collateral/collateral-valuation",
        ),
        OfficialFedReferenceLink(
            title = "Operating Circular No. 10 (OC-10) & BIC",
            subtitle = "Lending agreements & Sept 2026 streamlined BIC program enrollment",
            url = "https://www.frbdiscountwindow.org/pages/agreements/operating-circular-10",
        ),
        OfficialFedReferenceLink(
            title = "Federal Reserve H.4.1 Balance Sheet",
            subtitle = "Weekly Factors Affecting Reserve Balances & Discount Window usage",
            url = "https://www.federalreserve.gov/releases/h41/",
        ),
    )

    // -------------------------------------------------------------------------
    // 1. Discount Window Collateral Margin & ACT/360 Borrowing Calculator
    // -------------------------------------------------------------------------

    fun calculateDiscountWindowDraw(
        collateralClass: DiscountCollateralClass,
        program: DiscountCreditProgram,
        bicMode: BicSubmissionMode,
        fairMarketValueUsd: Double,
        requestedDrawUsd: Double,
        annualRatePct: Double,
        termDays: Int,
    ): DiscountWindowCalculation {
        val fmv = fairMarketValueUsd.coerceAtLeast(0.0)
        val draw = requestedDrawUsd.coerceAtLeast(0.0)
        val rate = annualRatePct.coerceIn(0.0, 25.0)
        val days = termDays.coerceIn(1, program.maxTermDays)

        val baseHaircut = when (bicMode) {
            BicSubmissionMode.AUTOMATED_LOAN_DETAIL -> collateralClass.weightedAvgHaircutPct
            BicSubmissionMode.GROUP_DEPOSIT -> collateralClass.maxHaircutPct
        }
        val secondaryAddOn = if (
            program == DiscountCreditProgram.SECONDARY_CREDIT &&
            !collateralClass.exemptFromSecondaryAddOn
        ) {
            program.secondarySupervisoryAddOnPct
        } else {
            0.0
        }
        val effectiveHaircut = (baseHaircut + secondaryAddOn).coerceIn(0.0, 95.0)
        val advanceRate = 100.0 - effectiveHaircut
        val lendableValue = fmv * (advanceRate / 100.0)
        val surplus = lendableValue - draw
        val sufficient = surplus >= 0.0
        val interest = draw * (rate / 100.0) * (days / 360.0)
        val totalRepayment = draw + interest

        val statusNotice = when {
            !sufficient -> "DEFICIT — Pledged collateral falls short by ${fmtUsd(-surplus)}. Add collateral or reduce draw."
            termDays > program.maxTermDays -> "Term capped to ${program.maxTermDays} days under ${program.label}."
            else -> "COLLATERALIZED — Draft simulation only; real draws require OC-10 standing & Reserve Bank approval."
        }

        val jsonObj = JSONObject().apply {
            put("schema", "anika.discountwindow.draft/v1")
            put("mode", "DRAFT_SIMULATION_HUMAN_AND_FED_APPROVAL_REQUIRED")
            put("benchmarkSchedule", "July 1, 2026 simplified reference (verify live frbdiscountwindow.org)")
            put("collateralClass", collateralClass.name)
            put("pledgeChannel", collateralClass.pledgeChannel)
            put("program", program.name)
            put("bicSubmissionMode", bicMode.name)
            put("fairMarketValueUsd", fmt2(fmv))
            put("baseHaircutPct", fmt2(baseHaircut))
            put("secondaryAddOnPct", fmt2(secondaryAddOn))
            put("effectiveHaircutPct", fmt2(effectiveHaircut))
            put("advanceRatePct", fmt2(advanceRate))
            put("lendableCollateralUsd", fmt2(lendableValue))
            put("requestedDrawUsd", fmt2(draw))
            put("surplusOrDeficitUsd", fmt2(surplus))
            put("annualRatePct", fmt2(rate))
            put("termDays", days)
            put("interestAct360Usd", fmt2(interest))
            put("totalRepaymentUsd", fmt2(totalRepayment))
            put("generatedAtUtc", nowIso())
        }
        val packetJson = jsonObj.toString(2).replace("\\/", "/")
        return DiscountWindowCalculation(
            collateralClass = collateralClass,
            program = program,
            bicMode = bicMode,
            fairMarketValueUsd = fmv,
            requestedDrawUsd = draw,
            annualRatePct = rate,
            termDays = days,
            baseHaircutPct = baseHaircut,
            secondaryAddOnPct = secondaryAddOn,
            effectiveHaircutPct = effectiveHaircut,
            advanceRatePct = advanceRate,
            lendableCollateralUsd = lendableValue,
            surplusOrDeficitUsd = surplus,
            isCollateralSufficient = sufficient,
            interestAct360Usd = interest,
            totalRepaymentUsd = totalRepayment,
            statusNotice = statusNotice,
            packetJson = packetJson,
            packetSha256 = sha256Hex(packetJson),
        )
    }

    fun loadSavedPackets(context: Context): List<SavedDiscountPledgePacket> {
        val raw = context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DW_PACKETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SavedDiscountPledgePacket(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    collateralLabel = obj.optString("collateralLabel", ""),
                    programLabel = obj.optString("programLabel", ""),
                    lendableUsd = obj.optDouble("lendableUsd", 0.0),
                    requestedDrawUsd = obj.optDouble("requestedDrawUsd", 0.0),
                    interestUsd = obj.optDouble("interestUsd", 0.0),
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    packetJson = obj.optString("packetJson", ""),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePledgePacket(
        context: Context,
        title: String,
        calc: DiscountWindowCalculation,
    ): List<SavedDiscountPledgePacket> {
        val packet = SavedDiscountPledgePacket(
            id = "DW-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            title = title.trim().ifEmpty { "${calc.collateralClass.label} Pledge Draft" },
            collateralLabel = calc.collateralClass.label,
            programLabel = calc.program.label,
            lendableUsd = calc.lendableCollateralUsd,
            requestedDrawUsd = calc.requestedDrawUsd,
            interestUsd = calc.interestAct360Usd,
            createdAtUtc = nowIso(),
            packetJson = calc.packetJson,
            sha256 = calc.packetSha256,
        )
        val updated = listOf(packet) + loadSavedPackets(context).take(29)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("collateralLabel", p.collateralLabel)
                    put("programLabel", p.programLabel)
                    put("lendableUsd", p.lendableUsd)
                    put("requestedDrawUsd", p.requestedDrawUsd)
                    put("interestUsd", p.interestUsd)
                    put("createdAtUtc", p.createdAtUtc)
                    put("packetJson", p.packetJson)
                    put("sha256", p.sha256)
                },
            )
        }
        context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DW_PACKETS, arr.toString())
            .apply()
        return updated
    }

    // -------------------------------------------------------------------------
    // 2. OC-10 & Sept 2026 Streamlined BIC Readiness Checklist + Live Probe
    // -------------------------------------------------------------------------

    fun defaultOc10Controls(): List<Oc10ReadinessControl> {
        val now = nowIso()
        return listOf(
            Oc10ReadinessControl(
                id = "oc10_lending_agreement",
                title = "OC-10 Lending Agreement Executed",
                reference = "Operating Circular No. 10",
                requirement = "Signed Lending Agreement & Letter of Agreement filed with District Reserve Bank.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_authorizing_res",
                title = "Board Authorizing Resolution & Incumbency",
                reference = "OC-10 Appendix 2",
                requirement = "Certified corporate resolution naming officers authorized to borrow and pledge.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_cert_agreement",
                title = "Certificate of Agreement / Legal Opinion",
                reference = "OC-10 Appendix 3",
                requirement = "Counsel attestation confirming perfection & legal capacity under state/federal law.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_master_account",
                title = "Fedwire Master or Correspondent Account",
                reference = "OC-1 / OC-10",
                requirement = "Active settlement account designated to receive advance proceeds and auto-debit repayment.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_bic_2026_form",
                title = "Sept 2026 Streamlined BIC Enrollment Form",
                reference = "FRB BIC Update (Sep 2026)",
                requirement = "Standardized Reserve Bank BIC custody questionnaire & physical/electronic vault controls.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_ald_tape",
                title = "ALD vs Group Deposit Collateral Tape Test",
                reference = "FRB Collateral Schedules",
                requirement = "Validate Automated Loan Detail file formatting to avoid restrictive Group Deposit haircuts.",
                status = Oc10ControlStatus.PASS,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_ucc_perfection",
                title = "UCC-1 / First-Priority Lien Verification",
                reference = "UCC Article 9 & Art. 12",
                requirement = "Confirm no competing liens on pledged paper notes or electronic controllable records.",
                status = Oc10ControlStatus.PASS,
                updatedAtUtc = now,
            ),
            Oc10ReadinessControl(
                id = "oc10_test_draw",
                title = "Annual Discount Window Test Drawdown Log",
                reference = "Operational Readiness",
                requirement = "Documented small-dollar operational test draw and same-day/overnight repayment proof.",
                status = Oc10ControlStatus.PENDING,
                updatedAtUtc = now,
            ),
        )
    }

    fun loadOc10Controls(context: Context): List<Oc10ReadinessControl> {
        val raw = context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DW_CONTROLS, null) ?: return defaultOc10Controls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { Oc10ControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(Oc10ControlStatus.PENDING)
                Oc10ReadinessControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    reference = obj.optString("reference", "OC-10"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultOc10Controls() else parsed
        }.getOrDefault(defaultOc10Controls())
    }

    fun cycleOc10ControlStatus(context: Context, controlId: String): List<Oc10ReadinessControl> {
        val updated = loadOc10Controls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    Oc10ControlStatus.PENDING -> Oc10ControlStatus.PASS
                    Oc10ControlStatus.PASS -> Oc10ControlStatus.DEFICIENT
                    Oc10ControlStatus.DEFICIENT -> Oc10ControlStatus.PENDING
                }
                c.copy(status = next, updatedAtUtc = nowIso())
            } else {
                c
            }
        }
        val arr = JSONArray()
        updated.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("reference", c.reference)
                    put("requirement", c.requirement)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DW_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    suspend fun probeTreasuryAverageRates(transport: ConnectionHttpTransport): FedRateProbeResult {
        val url = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/avg_interest_rates?sort=-record_date&page[size]=3"
        val checkedAt = nowIso()
        val response = runCatching { transport.get(url) }.getOrElse {
            return FedRateProbeResult(
                ok = false,
                summary = "Unable to reach Treasury Fiscal Data API: ${it.message ?: "network error"}",
                latestDate = "",
                rawExcerpt = "",
                checkedAtUtc = checkedAt,
            )
        }
        if (response.code !in 200..299 || response.body.isBlank()) {
            return FedRateProbeResult(
                ok = false,
                summary = "Treasury API returned HTTP ${response.code}",
                latestDate = "",
                rawExcerpt = response.error ?: "",
                checkedAtUtc = checkedAt,
            )
        }
        return runCatching {
            val data = JSONObject(response.body).optJSONArray("data") ?: JSONArray()
            val first = data.optJSONObject(0)
            val date = first?.optString("record_date", "") ?: ""
            val desc = first?.optString("security_desc", "Treasury Securities") ?: "Treasury Securities"
            val rate = first?.optString("avg_interest_rate_amt", "") ?: ""
            FedRateProbeResult(
                ok = true,
                summary = "Live Treasury benchmark ($date): $desc @ ${rate}% avg rate (${response.latencyMs} ms)",
                latestDate = date,
                rawExcerpt = response.body.take(400),
                checkedAtUtc = checkedAt,
            )
        }.getOrElse {
            FedRateProbeResult(
                ok = false,
                summary = "Received HTTP ${response.code} but JSON parsing failed.",
                latestDate = "",
                rawExcerpt = response.body.take(240),
                checkedAtUtc = checkedAt,
            )
        }
    }

    // -------------------------------------------------------------------------
    // 3. Negotiable Instrument Discount, Presentment & Settlement Calculator
    // -------------------------------------------------------------------------

    fun calculateInstrumentDiscount(
        faceValueUsd: Double,
        annualRatePct: Double,
        daysToMaturity: Int,
        convention: InstrumentDiscountConvention,
    ): InstrumentDiscountResult {
        val face = faceValueUsd.coerceAtLeast(0.0)
        val r = annualRatePct.coerceIn(0.0, 99.0) / 100.0
        val days = daysToMaturity.coerceIn(1, 3650)
        val denom = convention.dayCount

        val (discountAmt, proceeds) = when (convention) {
            InstrumentDiscountConvention.BANK_DISCOUNT_ACT_360 -> {
                val disc = (face * r * (days / denom)).coerceAtMost(face)
                disc to (face - disc)
            }
            InstrumentDiscountConvention.TRUE_PRESENT_VALUE_ACT_360,
            InstrumentDiscountConvention.TRUE_PRESENT_VALUE_ACT_365,
            -> {
                val pv = face / (1.0 + r * (days / denom))
                (face - pv) to pv
            }
        }
        val effectiveYieldPct = if (proceeds > 0.0) {
            ((face - proceeds) / proceeds) * (365.0 / days) * 100.0
        } else {
            0.0
        }

        val canonical = "INST_DISC|${fmt2(face)}|${fmt2(annualRatePct)}|$days|${convention.name}|${fmt2(proceeds)}"
        return InstrumentDiscountResult(
            faceValueUsd = face,
            annualRatePct = annualRatePct.coerceIn(0.0, 99.0),
            daysToMaturity = days,
            convention = convention,
            discountAmountUsd = discountAmt,
            netProceedsUsd = proceeds,
            effectiveAnnualYieldPct = effectiveYieldPct,
            bankPayorNoticeDeadline = "Midnight deadline on next banking day after dishonor (UCC §§ 3-503(c), 4-104)",
            nonBankPayorNoticeDeadline = "Within 30 days following dishonor (UCC § 3-503(c))",
            receiptSha256 = sha256Hex(canonical),
        )
    }

    // -------------------------------------------------------------------------
    // 4. Paper (Art. 3) vs Electronic (Art. 12 CER) Exchange & HDC Evaluator
    // -------------------------------------------------------------------------

    fun evaluateExchangeAndHdc(input: InstrumentExchangeEvalInput): InstrumentExchangeEvalResult {
        val paperCore = input.isPhysicalSignedWriting &&
            input.hasUnconditionalPromiseOrOrder &&
            input.fixedAmountOfMoney &&
            input.payableOrderOrBearer

        val electronicCore = !input.isPhysicalSignedWriting &&
            input.hasElectronicControl &&
            input.hasUnconditionalPromiseOrOrder &&
            input.fixedAmountOfMoney

        val regime = when {
            paperCore -> GoverningInstrumentRegime.UCC_ARTICLE_3_PAPER
            electronicCore -> GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC
            else -> GoverningInstrumentRegime.NON_NEGOTIABLE_CONTRACT
        }

        val checks = mutableListOf(
            InstrumentCriterionCheck(
                label = "Signed Physical Writing vs. Electronic Control",
                citation = "UCC § 3-104(a) / § 12-105",
                passed = input.isPhysicalSignedWriting || input.hasElectronicControl,
                detail = when {
                    input.isPhysicalSignedWriting -> "Physical signed writing satisfies Article 3 form requirement."
                    input.hasElectronicControl -> "Exclusive electronic 'control' routes under 2022 UCC Article 12 CER rules."
                    else -> "Missing both physical writing and Article 12 electronic control."
                },
            ),
            InstrumentCriterionCheck(
                label = "Unconditional Promise or Order",
                citation = "UCC §§ 3-104(a), 3-106",
                passed = input.hasUnconditionalPromiseOrOrder,
                detail = if (input.hasUnconditionalPromiseOrOrder) "Free of disqualifying conditions." else "Conditional obligations defeat negotiability.",
            ),
            InstrumentCriterionCheck(
                label = "Fixed Amount of Money",
                citation = "UCC §§ 3-104(a), 3-107",
                passed = input.fixedAmountOfMoney,
                detail = if (input.fixedAmountOfMoney) "States fixed sum of money (interest formula permitted)." else "Non-monetary / variable obligation defeats strict negotiability.",
            ),
            InstrumentCriterionCheck(
                label = "Payable to Order or Bearer",
                citation = "UCC §§ 3-104(a)(1), 3-109",
                passed = input.payableOrderOrBearer || regime == GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC,
                detail = if (input.includesChoiceOfLawOrForum) {
                    "2022 UCC § 3-104 confirms choice-of-law/forum clauses do NOT break negotiability."
                } else {
                    "Must state payable to order or bearer for Article 3 paper instruments."
                },
            ),
            InstrumentCriterionCheck(
                label = "Value, Good Faith & No Notice of Defects",
                citation = "UCC §§ 3-302, 12-102(a)(2)",
                passed = input.paidForValue && input.inGoodFaith && input.withoutNoticeOfDefects,
                detail = "Required for Holder in Due Course (Art. 3) or Qualifying Purchaser (Art. 12).",
            ),
        )

        if (regime == GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC) {
            checks.add(
                InstrumentCriterionCheck(
                    label = "Account Debtor Defense Waiver",
                    citation = "UCC §§ 9-403, 12-104",
                    passed = input.accountDebtorWaivedDefenses,
                    detail = if (input.accountDebtorWaivedDefenses) {
                        "Enables 'take-free' payment enforcement analogous to HDC."
                    } else {
                        "Without waiver, transferee may remain subject to underlying personal defenses."
                    },
                ),
            )
        }

        val qualifies = when (regime) {
            GoverningInstrumentRegime.UCC_ARTICLE_3_PAPER ->
                input.paidForValue && input.inGoodFaith && input.withoutNoticeOfDefects
            GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC ->
                input.paidForValue && input.inGoodFaith && input.withoutNoticeOfDefects && input.accountDebtorWaivedDefenses
            GoverningInstrumentRegime.NON_NEGOTIABLE_CONTRACT -> false
        }

        val summary = when {
            regime == GoverningInstrumentRegime.UCC_ARTICLE_3_PAPER && qualifies ->
                "Qualifies as UCC Article 3 Holder in Due Course (free of personal defenses under § 3-305)."
            regime == GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC && qualifies ->
                "Qualifies as 2022 UCC Article 12 Qualifying Purchaser ('take-free' control protection)."
            regime == GoverningInstrumentRegime.NON_NEGOTIABLE_CONTRACT ->
                "Fails Article 3 & Article 12 form tests; transfers only as ordinary contract assignment (subject to defenses)."
            else ->
                "Meets ${regime.label} form, but transferee does not yet satisfy HDC / Qualifying Purchaser requirements."
        }

        val canonical = "${input.instrumentTitle}|${regime.name}|$qualifies|${checks.joinToString(",") { it.passed.toString() }}"
        return InstrumentExchangeEvalResult(
            regime = regime,
            qualifiesForHdcOrTakeFree = qualifies,
            summary = summary,
            checks = checks,
            reportSha256 = sha256Hex(canonical),
        )
    }

    // -------------------------------------------------------------------------
    // 5. Indorsement & Control Hash-Chained Transfer Ledger
    // -------------------------------------------------------------------------

    fun computeTransferHash(
        index: Int,
        transferId: String,
        instrumentRef: String,
        transferType: IndorsementOrTransferType,
        fromParty: String,
        toParty: String,
        considerationUsd: Double,
        memo: String,
        timestampUtc: String,
        prevHash: String,
    ): String {
        val canonical = listOf(
            "idx=$index",
            "id=$transferId",
            "ref=$instrumentRef",
            "type=${transferType.name}",
            "from=$fromParty",
            "to=$toParty",
            "usd=${fmt2(considerationUsd)}",
            "memo=$memo",
            "ts=$timestampUtc",
            "prev=$prevHash",
        ).joinToString("|")
        return sha256Hex(canonical)
    }

    fun loadTransferChain(context: Context): List<InstrumentTransferEntry> {
        val raw = context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EXCHANGE_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { IndorsementOrTransferType.valueOf(obj.getString("transferType")) }
                    .getOrDefault(IndorsementOrTransferType.SPECIAL)
                InstrumentTransferEntry(
                    index = obj.getInt("index"),
                    transferId = obj.getString("transferId"),
                    instrumentRef = obj.getString("instrumentRef"),
                    transferType = type,
                    fromParty = obj.getString("fromParty"),
                    toParty = obj.getString("toParty"),
                    considerationUsd = obj.optDouble("considerationUsd", 0.0),
                    memo = obj.optString("memo", ""),
                    timestampUtc = obj.getString("timestampUtc"),
                    prevHash = obj.getString("prevHash"),
                    entryHash = obj.getString("entryHash"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendTransferEvent(
        context: Context,
        instrumentRef: String,
        transferType: IndorsementOrTransferType,
        fromParty: String,
        toParty: String,
        considerationUsd: Double,
        memo: String,
    ): Result<InstrumentTransferEntry> {
        val ref = instrumentRef.trim()
        val from = fromParty.trim()
        val to = if (transferType == IndorsementOrTransferType.BLANK) "Bearer" else toParty.trim()
        if (ref.isEmpty() || from.isEmpty() || to.isEmpty()) {
            return Result.failure(IllegalArgumentException("Instrument reference, transferor, and recipient are required."))
        }
        val entries = loadTransferChain(context).toMutableList()
        val index = entries.size
        val prev = entries.lastOrNull()?.entryHash ?: INSTRUMENT_GENESIS_HASH
        val id = "IND-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val cleanMemo = memo.trim()
        val hash = computeTransferHash(
            index = index,
            transferId = id,
            instrumentRef = ref,
            transferType = transferType,
            fromParty = from,
            toParty = to,
            considerationUsd = considerationUsd.coerceAtLeast(0.0),
            memo = cleanMemo,
            timestampUtc = ts,
            prevHash = prev,
        )
        val entry = InstrumentTransferEntry(
            index = index,
            transferId = id,
            instrumentRef = ref,
            transferType = transferType,
            fromParty = from,
            toParty = to,
            considerationUsd = considerationUsd.coerceAtLeast(0.0),
            memo = cleanMemo,
            timestampUtc = ts,
            prevHash = prev,
            entryHash = hash,
        )
        entries.add(entry)
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("index", e.index)
                    put("transferId", e.transferId)
                    put("instrumentRef", e.instrumentRef)
                    put("transferType", e.transferType.name)
                    put("fromParty", e.fromParty)
                    put("toParty", e.toParty)
                    put("considerationUsd", e.considerationUsd)
                    put("memo", e.memo)
                    put("timestampUtc", e.timestampUtc)
                    put("prevHash", e.prevHash)
                    put("entryHash", e.entryHash)
                },
            )
        }
        context.getSharedPreferences(DW_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXCHANGE_CHAIN, arr.toString())
            .apply()
        return Result.success(entry)
    }

    fun verifyTransferChain(context: Context): InstrumentChainVerification {
        val entries = loadTransferChain(context)
        var expectedPrev = INSTRUMENT_GENESIS_HASH
        for ((i, e) in entries.withIndex()) {
            if (e.index != i || e.prevHash != expectedPrev) {
                return InstrumentChainVerification(
                    totalEntries = entries.size,
                    isIntact = false,
                    brokenAtIndex = i,
                    headHash = entries.lastOrNull()?.entryHash ?: INSTRUMENT_GENESIS_HASH,
                    message = "BROKEN LINK at index $i (${e.transferId}).",
                )
            }
            val recomputed = computeTransferHash(
                index = e.index,
                transferId = e.transferId,
                instrumentRef = e.instrumentRef,
                transferType = e.transferType,
                fromParty = e.fromParty,
                toParty = e.toParty,
                considerationUsd = e.considerationUsd,
                memo = e.memo,
                timestampUtc = e.timestampUtc,
                prevHash = e.prevHash,
            )
            if (recomputed != e.entryHash) {
                return InstrumentChainVerification(
                    totalEntries = entries.size,
                    isIntact = false,
                    brokenAtIndex = i,
                    headHash = entries.lastOrNull()?.entryHash ?: INSTRUMENT_GENESIS_HASH,
                    message = "TAMPER DETECTED at index $i (${e.transferId}).",
                )
            }
            expectedPrev = e.entryHash
        }
        return InstrumentChainVerification(
            totalEntries = entries.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = entries.lastOrNull()?.entryHash ?: INSTRUMENT_GENESIS_HASH,
            message = "VERIFIED INTACT — ${entries.size} indorsement/control entries validated.",
        )
    }

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmtUsd(v: Double): String = String.format(Locale.US, "$%,.2f", v)
}
