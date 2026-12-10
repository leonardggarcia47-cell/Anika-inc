package com.example.nexus

import com.example.data.model.AnikaSeedData
import com.example.wallet.LeonardGarciaRegistry
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

enum class UccArticle3InstrumentType(
    val shortTitle: String,
    val statutoryTitle: String,
    val primaryCitations: String,
    val contractTypeLabel: String,
    val legalSummary: String,
) {
    PROMISSORY_NOTE(
        shortTitle = "Promissory Note",
        statutoryTitle = "Negotiable Promissory Note (Promise to Pay)",
        primaryCitations = "UCC §§ 3-103(a)(12), 3-104(a), 3-104(e), 3-412",
        contractTypeLabel = "UCC Art. 3 — Promissory Note",
        legalSummary = "An unconditional written promise signed by the Maker to pay a fixed amount of money, with or without interest, to bearer or to order, on demand or at a definite time. Under UCC § 3-412, the Maker incurs primary obligation to pay according to its terms at issuance.",
    ),
    BILL_OF_EXCHANGE(
        shortTitle = "Bill of Exchange",
        statutoryTitle = "Bill of Exchange / Draft (Order to Pay)",
        primaryCitations = "UCC §§ 3-103(a)(3), 3-104(e)-(f), 3-408, 3-409, 3-413, 3-414",
        contractTypeLabel = "UCC Art. 3 — Bill of Exchange",
        legalSummary = "An unconditional written order signed by the Drawer instructing a Drawee to pay a fixed amount of money to a Payee or bearer on demand (sight draft) or at a definite future time (time draft / trade acceptance). Under UCC §§ 3-408 and 3-409, the Drawee is not liable on the instrument unless and until signed Acceptance occurs.",
    ),
    FEDERAL_RESERVE_NOTE(
        shortTitle = "Federal Reserve Note",
        statutoryTitle = "Federal Reserve Note (Legal Tender & UCC Scope)",
        primaryCitations = "12 U.S.C. § 411; 31 U.S.C. § 5103; UCC §§ 1-201(b)(24), 3-102(a), 3-107, 3-310",
        contractTypeLabel = "UCC Art. 3 / 31 U.S.C. § 5103 — FRN Settlement",
        legalSummary = "Obligations of the United States issued under 12 U.S.C. § 411 and legal tender for all debts under 31 U.S.C. § 5103. Under UCC § 1-201(b)(24), FRNs qualify as 'Money'; under UCC § 3-102(a), Article 3 does NOT apply to money itself, which instead serves as the statutory payment medium discharging obligations immediately under UCC § 3-310.",
    ),
}

enum class UccPromissoryNoteTemplate(
    val label: String,
    val defaultTiming: UccPaymentTiming,
    val defaultTermMonths: Int,
    val defaultInterestPct: String,
    val defaultMaturityLabel: String,
    val statutoryClauseSummary: String,
    val preservesStrictNegotiability: Boolean,
) {
    UNSECURED_DEMAND(
        label = "Unsecured Demand Note",
        defaultTiming = UccPaymentTiming.ON_DEMAND,
        defaultTermMonths = 0,
        defaultInterestPct = "0.00",
        defaultMaturityLabel = "On Demand upon written Presentment (UCC § 3-108(a))",
        statutoryClauseSummary = "Payable immediately upon Holder presentment; Maker waives protest and notice of dishonor (UCC § 3-504). No prepayment penalty.",
        preservesStrictNegotiability = true,
    ),
    FIXED_TERM_INSTALLMENT(
        label = "Fixed-Term Installment",
        defaultTiming = UccPaymentTiming.DEFINITE_TIME,
        defaultTermMonths = 12,
        defaultInterestPct = "6.50",
        defaultMaturityLabel = "12 Monthly Amortized Installments",
        statutoryClauseSummary = "Amortized equal monthly principal & interest installments, 5-day grace period, and acceleration clause upon 15-day default notice (UCC §§ 3-108(b), 3-112).",
        preservesStrictNegotiability = true,
    ),
    SECURED_IP_COLLATERAL(
        label = "Secured IP Collateral",
        defaultTiming = UccPaymentTiming.DEFINITE_TIME,
        defaultTermMonths = 12,
        defaultInterestPct = "5.50",
        defaultMaturityLabel = "12 Months — Explicit Signed Security Addendum Only",
        statutoryClauseSummary = "References collateral security agreement (UCC § 3-104(a)(3)(i)) ONLY if Owner executes a separate signed Security Agreement; IP remains unlocked by default.",
        preservesStrictNegotiability = true,
    ),
    BALLOON_MATURITY(
        label = "Balloon Maturity",
        defaultTiming = UccPaymentTiming.DEFINITE_TIME,
        defaultTermMonths = 6,
        defaultInterestPct = "7.00",
        defaultMaturityLabel = "6 Months Interest-Only + Full Principal Balloon",
        statutoryClauseSummary = "Monthly interest-only installments for term followed by single lump-sum balloon principal payment on definite maturity date (UCC § 3-108(b)).",
        preservesStrictNegotiability = true,
    ),
    CONVERTIBLE_REVENUE(
        label = "Convertible / Revenue Note",
        defaultTiming = UccPaymentTiming.DEFINITE_TIME,
        defaultTermMonths = 24,
        defaultInterestPct = "4.00",
        defaultMaturityLabel = "24 Months (Conditional Conversion Option)",
        statutoryClauseSummary = "Includes conditional conversion/equity undertaking. Flagged under UCC §§ 3-104(a)(3) & 3-106: non-monetary conversion conditions may remove strict Article 3 negotiability.",
        preservesStrictNegotiability = false,
    ),
}

enum class UccPaymentTiming(val label: String, val citation: String) {
    ON_DEMAND("On Demand / At Sight", "UCC § 3-108(a)"),
    DEFINITE_TIME("At a Definite Time (Fixed Maturity)", "UCC § 3-108(b)"),
}

enum class UccNegotiationForm(val label: String, val citation: String) {
    TO_ORDER("Payable to Order", "UCC § 3-109(b)"),
    TO_BEARER("Payable to Bearer", "UCC § 3-109(a)"),
}

enum class UccBillSubtype(val label: String, val citation: String) {
    SIGHT_DRAFT("Sight Draft (Payable on Presentment)", "UCC §§ 3-104(e), 3-108(a)"),
    TIME_DRAFT_ACCEPTANCE("Time Draft / Trade Acceptance", "UCC §§ 3-108(b), 3-409, 3-413"),
    BANK_CHECK_DRAFT("Check / Bank Draft", "UCC § 3-104(f)"),
}

data class UccAmortizationSummary(
    val monthlyPaymentUsd: Double,
    val totalScheduledRepaymentUsd: Double,
    val totalInterestUsd: Double,
    val termMonths: Int,
    val scheduleSummary: String,
)

data class UccLiveSettlementTxSpec(
    val instrumentType: UccArticle3InstrumentType,
    val targetAddress: String,
    val ethAmountDecimal: String,
    val valueWeiHex: String,
    val calldataHex: String,
    val estimatedUsd: Double,
    val summaryLabel: String,
)

data class UccArticle3DraftInput(
    val instrumentType: UccArticle3InstrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
    val noteTemplate: UccPromissoryNoteTemplate = UccPromissoryNoteTemplate.FIXED_TERM_INSTALLMENT,
    val makerOrDrawer: String = "ANIKA INCORPORATED (Leonard Garcia, Authorized Officer)",
    val draweeName: String = "Operating Depository / Obligated Drawee",
    val payeeName: String = "Designated Holder / Counterparty",
    val principalAmountUsd: String = "10000.00",
    val interestRatePct: String = "6.50",
    val termMonths: String = "12",
    val paymentTiming: UccPaymentTiming = UccPaymentTiming.DEFINITE_TIME,
    val negotiationForm: UccNegotiationForm = UccNegotiationForm.TO_ORDER,
    val billSubtype: UccBillSubtype = UccBillSubtype.TIME_DRAFT_ACCEPTANCE,
    val maturityDateOrTerm: String = "12 Monthly Amortized Installments",
    val paymentMedium: String = "U.S. Dollars / Federal Reserve Notes (31 U.S.C. § 5103) or Base 8453 ETH/USDC",
    val governingJurisdiction: String = "State of Washington (Title 62A RCW, Article 3)",
    val reserveDistrictNote: String = "12th Federal Reserve District (San Francisco) — Legal Tender Medium",
    val maturityDateIso: String = "",
    val alertLeadDays: String = "7",
)

data class UccStatutoryCheckItem(
    val citation: String,
    val requirement: String,
    val satisfied: Boolean,
    val detail: String,
)

data class UccArticle3Evaluation(
    val instrumentType: UccArticle3InstrumentType,
    val isNegotiableArt3Candidate: Boolean,
    val isExcludedMoneyRecord: Boolean,
    val principalUsd: Double,
    val amortization: UccAmortizationSummary?,
    val checklist: List<UccStatutoryCheckItem>,
    val formalSummaryTitle: String,
    val obligationsCsv: String,
    val fullDraftText: String,
    val legalStatusNotice: String,
)

object UccArticle3Engine {

    fun calculateAmortization(
        template: UccPromissoryNoteTemplate,
        principalUsd: Double,
        annualInterestPct: Double,
        termMonths: Int,
    ): UccAmortizationSummary {
        val cleanPrincipal = principalUsd.coerceAtLeast(0.0)
        val cleanMonths = termMonths.coerceAtLeast(0)
        val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US)

        if (cleanPrincipal <= 0.0 || cleanMonths <= 0 || template == UccPromissoryNoteTemplate.UNSECURED_DEMAND) {
            return UccAmortizationSummary(
                monthlyPaymentUsd = cleanPrincipal,
                totalScheduledRepaymentUsd = cleanPrincipal,
                totalInterestUsd = 0.0,
                termMonths = cleanMonths,
                scheduleSummary = "Payable in full on demand (${currencyFmt.format(cleanPrincipal)} principal).",
            )
        }

        val monthlyRate = (annualInterestPct.coerceAtLeast(0.0) / 100.0) / 12.0
        return when (template) {
            UccPromissoryNoteTemplate.BALLOON_MATURITY -> {
                val monthlyInterestOnly = cleanPrincipal * monthlyRate
                val totalInterest = monthlyInterestOnly * cleanMonths
                val totalRepayment = cleanPrincipal + totalInterest
                UccAmortizationSummary(
                    monthlyPaymentUsd = monthlyInterestOnly,
                    totalScheduledRepaymentUsd = totalRepayment,
                    totalInterestUsd = totalInterest,
                    termMonths = cleanMonths,
                    scheduleSummary = "${currencyFmt.format(monthlyInterestOnly)}/mo interest-only x $cleanMonths mos + ${currencyFmt.format(cleanPrincipal)} balloon at maturity.",
                )
            }
            else -> {
                val monthlyPayment = if (monthlyRate <= 0.0) {
                    cleanPrincipal / cleanMonths
                } else {
                    val factor = (1.0 + monthlyRate).pow(cleanMonths.toDouble())
                    cleanPrincipal * (monthlyRate * factor) / (factor - 1.0)
                }
                val totalRepayment = monthlyPayment * cleanMonths
                val totalInterest = (totalRepayment - cleanPrincipal).coerceAtLeast(0.0)
                UccAmortizationSummary(
                    monthlyPaymentUsd = monthlyPayment,
                    totalScheduledRepaymentUsd = totalRepayment,
                    totalInterestUsd = totalInterest,
                    termMonths = cleanMonths,
                    scheduleSummary = "${currencyFmt.format(monthlyPayment)}/mo x $cleanMonths mos (Total Interest ${currencyFmt.format(totalInterest)}).",
                )
            }
        }
    }

    fun buildLiveSettlementTxSpec(
        input: UccArticle3DraftInput,
        recipientAddress: String,
        ethAmountDecimal: String,
        ethUsdPrice: Double,
    ): Result<UccLiveSettlementTxSpec> {
        val cleanTarget = recipientAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        if (!cleanTarget.matches(Regex("^0x[0-9a-fA-F]{40}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 0x Base Mainnet recipient address (42 chars)."))
        }
        val cleanEth = ethAmountDecimal.trim().toDoubleOrNull()
        if (cleanEth == null || !cleanEth.isFinite() || cleanEth < 0.0) {
            return Result.failure(IllegalArgumentException("ETH settlement amount must be >= 0.0."))
        }
        if (input.instrumentType == UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE) {
            return Result.failure(IllegalArgumentException("Select Promissory Note or Bill of Exchange to dispatch an Article 3 on-chain settlement transaction."))
        }

        val weiHex = if (cleanEth == 0.0) "0x0" else LeonardGarciaRegistry.ethDecimalToWeiHex(ethAmountDecimal.trim())
        val effectiveEthUsd = if (ethUsdPrice > 0.0) ethUsdPrice else 2500.0
        val estimatedUsd = cleanEth * effectiveEthUsd

        val descriptor = buildString {
            append("ANIKA_UCC_ART3_SETTLEMENT|")
            append("type=${input.instrumentType.name}|")
            if (input.instrumentType == UccArticle3InstrumentType.PROMISSORY_NOTE) {
                append("template=${input.noteTemplate.name}|")
            } else {
                append("billSubtype=${input.billSubtype.name}|drawee=${input.draweeName.take(40)}|")
            }
            append("maker=${input.makerOrDrawer.take(40)}|")
            append("payee=${input.payeeName.take(40)}|")
            append("principalUsd=${input.principalAmountUsd.trim()}|")
            append("eth=${ethAmountDecimal.trim()}")
        }
        val calldataHex = "0x" + descriptor.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

        return Result.success(
            UccLiveSettlementTxSpec(
                instrumentType = input.instrumentType,
                targetAddress = cleanTarget,
                ethAmountDecimal = ethAmountDecimal.trim(),
                valueWeiHex = weiHex,
                calldataHex = calldataHex,
                estimatedUsd = estimatedUsd,
                summaryLabel = "${input.instrumentType.shortTitle} Base 8453 Settlement (${ethAmountDecimal.trim()} ETH -> ${cleanTarget.take(8)}…${cleanTarget.takeLast(4)})",
            ),
        )
    }

    fun evaluateInstrument(input: UccArticle3DraftInput): UccArticle3Evaluation {
        val parsedPrincipal = input.principalAmountUsd.trim().replace(",", "").toDoubleOrNull() ?: 0.0
        val parsedInterest = input.interestRatePct.trim().replace("%", "").toDoubleOrNull() ?: 0.0
        val parsedMonths = input.termMonths.trim().toIntOrNull() ?: input.noteTemplate.defaultTermMonths
        val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US)
        val formattedPrincipal = currencyFmt.format(parsedPrincipal.coerceAtLeast(0.0))

        val hasMakerOrDrawer = input.makerOrDrawer.isNotBlank()
        val hasDrawee = input.draweeName.isNotBlank()
        val hasPayee = input.payeeName.isNotBlank() || input.negotiationForm == UccNegotiationForm.TO_BEARER
        val hasFixedMoney = parsedPrincipal > 0.0
        val hasTiming = input.paymentTiming == UccPaymentTiming.ON_DEMAND || input.maturityDateOrTerm.isNotBlank()

        return when (input.instrumentType) {
            UccArticle3InstrumentType.PROMISSORY_NOTE -> {
                val amort = calculateAmortization(
                    template = input.noteTemplate,
                    principalUsd = parsedPrincipal,
                    annualInterestPct = parsedInterest,
                    termMonths = parsedMonths,
                )
                val checks = listOf(
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-104(a), § 3-103(a)(12)",
                        requirement = "Maker & Signed Unconditional Promise",
                        satisfied = hasMakerOrDrawer,
                        detail = if (hasMakerOrDrawer) {
                            "Maker identified (${input.makerOrDrawer}); ${input.noteTemplate.label} promise drafted for signature."
                        } else {
                            "Missing Maker identity required under UCC § 3-103(a)(7)/(12)."
                        },
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-104(a)(3), § 3-106",
                        requirement = "No Non-Monetary / Conditional Undertaking",
                        satisfied = input.noteTemplate.preservesStrictNegotiability,
                        detail = input.noteTemplate.statutoryClauseSummary,
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-104(a), § 3-107, § 3-112",
                        requirement = "Fixed Amount of Money (+ Scheduled Interest)",
                        satisfied = hasFixedMoney,
                        detail = if (hasFixedMoney) {
                            "${amort.scheduleSummary} Medium: ${input.paymentMedium}."
                        } else {
                            "Principal amount must be > $0.00 to satisfy fixed amount of money."
                        },
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-109",
                        requirement = "Payable to Order or to Bearer",
                        satisfied = hasPayee,
                        detail = "${input.negotiationForm.label} (${input.negotiationForm.citation}) — Payee: ${input.payeeName.ifBlank { "Bearer" }}.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-108",
                        requirement = "Payable on Demand or at a Definite Time",
                        satisfied = hasTiming,
                        detail = "${input.paymentTiming.label}: ${input.maturityDateOrTerm.ifBlank { "Demand" }}.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-412",
                        requirement = "Maker Primary Liability Allocation",
                        satisfied = hasMakerOrDrawer && hasFixedMoney,
                        detail = "Upon issuance and signature, Maker is primarily obligated to pay Holder/Payee.",
                    ),
                )
                val allOk = checks.all { it.satisfied }
                val draftText = buildPromissoryNoteDraft(input, formattedPrincipal, parsedInterest, amort)
                val targetMaturityIso = input.maturityDateIso.trim().takeIf {
                    UccMaturitySchedulerEngine.parseIsoDateToEpochMs(it) != null
                } ?: UccMaturitySchedulerEngine.computeDefaultMaturityIso(
                    instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                    noteTemplate = input.noteTemplate,
                    billSubtype = input.billSubtype,
                    termMonthsText = input.termMonths,
                )
                val cleanLeadDays = input.alertLeadDays.trim().toIntOrNull()?.coerceIn(1, 90) ?: 7
                UccArticle3Evaluation(
                    instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                    isNegotiableArt3Candidate = allOk,
                    isExcludedMoneyRecord = false,
                    principalUsd = parsedPrincipal,
                    amortization = amort,
                    checklist = checks,
                    formalSummaryTitle = "UCC Art. 3 ${input.noteTemplate.label} ($formattedPrincipal) — ${input.payeeName.ifBlank { "Bearer" }}",
                    obligationsCsv = "Template:${input.noteTemplate.label},Principal:$formattedPrincipal,MaturityDate:$targetMaturityIso,LeadDays:$cleanLeadDays,TermMonths:${amort.termMonths},Maker Signature Required",
                    fullDraftText = draftText,
                    legalStatusNotice = "LOCAL DRAFT ONLY — Requires authorized Maker execution signature; does not assert court enforceability or external recording until executed.",
                )
            }

            UccArticle3InstrumentType.BILL_OF_EXCHANGE -> {
                val checks = listOf(
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-103(a)(3)-(4), § 3-104(e)",
                        requirement = "Three-Party Order (Drawer -> Drawee -> Payee)",
                        satisfied = hasMakerOrDrawer && hasDrawee && hasPayee,
                        detail = "Drawer: ${input.makerOrDrawer.ifBlank { "Missing" }} | Drawee: ${input.draweeName.ifBlank { "Missing" }} | Payee: ${input.payeeName.ifBlank { "Bearer" }}.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-104(f), § 3-108",
                        requirement = "Draft Subtype & Presentment Timing",
                        satisfied = hasTiming,
                        detail = "${input.billSubtype.label} (${input.billSubtype.citation}) — ${input.paymentTiming.label}.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-104(a), § 3-107",
                        requirement = "Fixed Amount of Money",
                        satisfied = hasFixedMoney,
                        detail = if (hasFixedMoney) {
                            "Unconditional order for $formattedPrincipal payable in ${input.paymentMedium}."
                        } else {
                            "Draft sum must exceed $0.00."
                        },
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC §§ 3-408, 3-409, 3-413, 3-414",
                        requirement = "Acceptance vs. Drawer Secondary Liability",
                        satisfied = hasMakerOrDrawer && hasDrawee,
                        detail = "Drawee has zero liability on draft prior to signed Acceptance (UCC § 3-408). Drawer remains secondarily liable upon dishonor (UCC § 3-414).",
                    ),
                )
                val allOk = checks.all { it.satisfied }
                val draftText = buildBillOfExchangeDraft(input, formattedPrincipal)
                val targetMaturityIso = input.maturityDateIso.trim().takeIf {
                    UccMaturitySchedulerEngine.parseIsoDateToEpochMs(it) != null
                } ?: UccMaturitySchedulerEngine.computeDefaultMaturityIso(
                    instrumentType = UccArticle3InstrumentType.BILL_OF_EXCHANGE,
                    noteTemplate = input.noteTemplate,
                    billSubtype = input.billSubtype,
                    termMonthsText = input.termMonths,
                )
                val cleanLeadDays = input.alertLeadDays.trim().toIntOrNull()?.coerceIn(1, 90) ?: 7
                UccArticle3Evaluation(
                    instrumentType = UccArticle3InstrumentType.BILL_OF_EXCHANGE,
                    isNegotiableArt3Candidate = allOk,
                    isExcludedMoneyRecord = false,
                    principalUsd = parsedPrincipal,
                    amortization = null,
                    checklist = checks,
                    formalSummaryTitle = "UCC Art. 3 Bill of Exchange (${input.billSubtype.label}, $formattedPrincipal)",
                    obligationsCsv = "Drawer Issuance Signature,Presentment to Drawee,Drawee Acceptance (UCC 3-409),MaturityDate:$targetMaturityIso,LeadDays:$cleanLeadDays,Settlement in Legal Tender or Base 8453",
                    fullDraftText = draftText,
                    legalStatusNotice = "LOCAL DRAFT ONLY — Drawee is NOT obligated until formal signed Acceptance under UCC § 3-409.",
                )
            }

            UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE -> {
                val checks = listOf(
                    UccStatutoryCheckItem(
                        citation = "12 U.S.C. § 411; 31 U.S.C. § 5103",
                        requirement = "Statutory Legal Tender & Federal Reserve Obligation",
                        satisfied = true,
                        detail = "Federal Reserve Notes are obligations of the United States issued via Federal Reserve Banks and legal tender for all debts, public charges, taxes, and dues.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 1-201(b)(24)",
                        requirement = "Statutory Classification as 'Money'",
                        satisfied = true,
                        detail = "FRNs are government-authorized medium of exchange ('Money'), distinct from private promissory notes or commercial drafts.",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-102(a)",
                        requirement = "UCC Article 3 Scope Exclusion for Money",
                        satisfied = true,
                        detail = "UCC § 3-102(a) expressly excludes 'money' from Article 3 negotiable-instrument governance; Article 3 references FRNs as the 'fixed amount of money' medium (§ 3-104, § 3-107).",
                    ),
                    UccStatutoryCheckItem(
                        citation = "UCC § 3-310(a)-(b)",
                        requirement = "Effect of Tender on Underlying Commercial Obligation",
                        satisfied = hasFixedMoney,
                        detail = "Payment in $formattedPrincipal FRN cash / certified bank obligation discharges the debt immediately; uncertified checks/notes merely suspend it until honored.",
                    ),
                )
                val draftText = buildFederalReserveNoteRecord(input, formattedPrincipal)
                UccArticle3Evaluation(
                    instrumentType = UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE,
                    isNegotiableArt3Candidate = false,
                    isExcludedMoneyRecord = true,
                    principalUsd = parsedPrincipal,
                    amortization = null,
                    checklist = checks,
                    formalSummaryTitle = "31 U.S.C. § 5103 FRN Legal Tender & UCC § 3-310 Discharge Record ($formattedPrincipal)",
                    obligationsCsv = "Verify USD/FRN Medium (31 U.S.C. 5103),Record UCC 3-310 Discharge,Archive Treasury Receipt",
                    fullDraftText = draftText,
                    legalStatusNotice = "CLASSIFICATION & SETTLEMENT RECORD — Distinguishes Federal Reserve Notes (Money, excluded from Art. 3 under § 3-102(a)) from private negotiable instruments.",
                )
            }
        }
    }

    private fun buildPromissoryNoteDraft(
        input: UccArticle3DraftInput,
        formattedPrincipal: String,
        interestPct: Double,
        amort: UccAmortizationSummary,
    ): String = buildString {
        appendLine("NEGOTIABLE PROMISSORY NOTE — ${input.noteTemplate.label.uppercase(Locale.US)} (UCC ARTICLE 3 — §§ 3-104(a), 3-104(e), 3-412)")
        appendLine("Principal Sum: $formattedPrincipal | Interest: ${String.format(Locale.US, "%.2f", interestPct)}% p.a. | Term: ${amort.termMonths} mos")
        appendLine("Repayment Schedule: ${amort.scheduleSummary}")
        appendLine("Form: ${input.negotiationForm.label} (${input.negotiationForm.citation}) | Timing: ${input.paymentTiming.label} (${input.paymentTiming.citation})")
        appendLine()
        appendLine("FOR VALUE RECEIVED, ${input.makerOrDrawer.ifBlank { "[MAKER]" }} ('Maker') unconditionally promises to pay to ${input.payeeName.ifBlank { "Bearer" }} ('Payee/Holder') the principal sum of $formattedPrincipal, payable in ${input.paymentMedium}, ${input.maturityDateOrTerm}.")
        appendLine("Template Terms: ${input.noteTemplate.statutoryClauseSummary}")
        appendLine("Maker Liability (UCC § 3-412): Maker is obliged to pay this Note according to its terms at the time of issuance.")
        appendLine("Governing Law: ${input.governingJurisdiction}.")
        appendLine("Status: DRAFT (Requires signed execution by Maker; not yet negotiated or settled).")
    }

    private fun buildBillOfExchangeDraft(
        input: UccArticle3DraftInput,
        formattedPrincipal: String,
    ): String = buildString {
        appendLine("BILL OF EXCHANGE / DRAFT (UCC ARTICLE 3 — §§ 3-104(e), 3-409, 3-413, 3-414)")
        appendLine("Subtype: ${input.billSubtype.label} (${input.billSubtype.citation})")
        appendLine("Sum Ordered: $formattedPrincipal | Form: ${input.negotiationForm.label} | Timing: ${input.paymentTiming.label}")
        appendLine()
        appendLine("TO DRAWEE: ${input.draweeName.ifBlank { "[DRAWEE]" }}")
        appendLine("PAY TO: ${input.payeeName.ifBlank { "Bearer" }} ('Payee')")
        appendLine("AT ${if (input.paymentTiming == UccPaymentTiming.ON_DEMAND) "SIGHT / ON DEMAND" else input.maturityDateOrTerm.uppercase(Locale.US)}, unconditionally pay the sum of $formattedPrincipal in ${input.paymentMedium}, and charge the account of Drawer ${input.makerOrDrawer.ifBlank { "[DRAWER]" }}.")
        appendLine("Acceptance Rule (UCC §§ 3-408, 3-409): Drawee is not liable on this instrument until Drawee signs an Acceptance hereon.")
        appendLine("Governing Law: ${input.governingJurisdiction}.")
        appendLine("Status: DRAFT (Unaccepted; pending Drawer & Drawee signatures).")
    }

    private fun buildFederalReserveNoteRecord(
        input: UccArticle3DraftInput,
        formattedPrincipal: String,
    ): String = buildString {
        appendLine("FEDERAL RESERVE NOTE — STATUTORY TENDER & UCC ARTICLE 3 CLASSIFICATION")
        appendLine("Statutory Authority: 12 U.S.C. § 411; 31 U.S.C. § 5103; UCC §§ 1-201(b)(24), 3-102(a), 3-107, 3-310")
        appendLine("Amount / Face Value: $formattedPrincipal | District Note: ${input.reserveDistrictNote}")
        appendLine()
        appendLine("1. Statutory Status: Federal Reserve Notes are obligations of the United States (12 U.S.C. § 411) and legal tender for all debts, public charges, taxes, and dues (31 U.S.C. § 5103).")
        appendLine("2. UCC Article 3 Scope Boundary: Under UCC § 3-102(a), Article 3 does not apply to 'money' (UCC § 1-201(b)(24)). FRNs operate as the lawful money medium satisfying commercial Promissory Notes and Bills of Exchange (§§ 3-104(a), 3-107).")
        appendLine("3. Discharge Effect (UCC § 3-310): Tender and delivery of FRN legal tender or certified bank funds immediately discharges the obligation, unlike an uncertified check or promissory note which merely suspends the obligation.")
        appendLine("4. Counterparty / Payee Record: ${input.makerOrDrawer} -> ${input.payeeName} (${input.governingJurisdiction}).")
    }
}
