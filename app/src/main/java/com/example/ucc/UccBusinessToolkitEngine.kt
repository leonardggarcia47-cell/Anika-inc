package com.example.ucc

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

enum class UccBusinessToolTab(val label: String, val tag: String) {
    ARTICLE_2_SALES("Art. 2 Sales", "ucc_biz_tab_art2"),
    ARTICLE_9_PERFECTION("Art. 9 Filing", "ucc_biz_tab_art9"),
    TRADE_CREDIT("Trade Credit", "ucc_biz_tab_credit"),
    BUSINESS_DOCS("Business Docs", "ucc_biz_tab_docs"),
}

enum class UccDeliveryTerm(
    val code: String,
    val label: String,
    val uccCitation: String,
    val riskTransferSummary: String,
) {
    FOB_ORIGIN(
        code = "FOB Origin",
        label = "FOB Shipping Point",
        uccCitation = "UCC § 2-319(1)(a)",
        riskTransferSummary = "Risk of loss passes to Buyer when Seller delivers goods to the carrier at origin.",
    ),
    FOB_DESTINATION(
        code = "FOB Dest.",
        label = "FOB Destination",
        uccCitation = "UCC § 2-319(1)(b)",
        riskTransferSummary = "Risk of loss remains with Seller until goods are duly tendered at Buyer's destination.",
    ),
    CIF(
        code = "CIF",
        label = "CIF (Cost, Ins., Freight)",
        uccCitation = "UCC § 2-320",
        riskTransferSummary = "Price includes cost, insurance, and freight; risk passes at shipment port once loaded.",
    ),
    EX_WORKS(
        code = "EXW",
        label = "Ex Works (Pickup)",
        uccCitation = "UCC § 2-509(3)",
        riskTransferSummary = "Merchant Seller keeps risk until Buyer receives goods (or tender for non-merchant).",
    ),
}

enum class BattleOfFormsOutcome(val label: String) {
    CLEAN_AGREEMENT("Clean Agreement"),
    ADDITIONAL_TERMS_ENTER("Additional Terms Enter (§ 2-207(2))"),
    ADDITIONAL_TERMS_EXCLUDED("Additional Terms Excluded (§ 2-207(2))"),
    NO_CONTRACT_WITHOUT_ASSENT("Express Assent Required (§ 2-207(1))"),
    KNOCKOUT_RULE_APPLIES("Conduct Contract / Knockout (§ 2-207(3))"),
}

data class ToolkitChecklistItem(
    val code: String,
    val title: String,
    val satisfied: Boolean,
    val note: String,
)

data class Article2SalesInput(
    val sellerName: String = "ANIKA INCORPORATED",
    val buyerName: String = "Pacific Media Partners LLC",
    val goodsDescription: String = "Licensed physical studio hardware kit & master drives (10 units)",
    val orderTotalUsd: String = "2500.00",
    val signedWritingConfirmed: Boolean = true,
    val bothMerchants: Boolean = true,
    val acceptanceHasAdditionalTerms: Boolean = false,
    val acceptanceExpresslyConditional: Boolean = false,
    val offerLimitsToExactTerms: Boolean = false,
    val materiallyAltersRisk: Boolean = false,
    val includeWarrantyDisclaimer: Boolean = true,
    val includeAsIsClause: Boolean = false,
    val deliveryTerm: UccDeliveryTerm = UccDeliveryTerm.FOB_DESTINATION,
    val paymentTermsLabel: String = "2/10 Net 30",
    val governingState: String = "WA",
)

data class Article2SalesEvaluation(
    val orderTotalUsd: Double,
    val statuteOfFraudsTriggered: Boolean,
    val statuteOfFraudsSatisfied: Boolean,
    val battleOfFormsOutcome: BattleOfFormsOutcome,
    val battleOfFormsSummary: String,
    val warrantyDisclaimerText: String,
    val checklist: List<ToolkitChecklistItem>,
    val draftText: String,
    val digestSha256: String,
)

data class Article9ChecklistInput(
    val debtorLegalName: String = "ANIKA INCORPORATED",
    val securedPartyName: String = "Horizon Commercial Credit LLC",
    val collateralDescription: String = "All studio audio hardware, master recording drives, and proceeds thereof, serial prefix ANK-2026.",
    val isPmsiNonInventory: Boolean = true,
    val valueGiven: Boolean = true,
    val debtorHasRights: Boolean = true,
    val authenticatedAgreement: Boolean = true,
    val filingDateIso: String = "2026-01-15",
    val possessionDateIso: String = "2026-01-10",
)

data class Article9ChecklistEvaluation(
    val attachmentReady: Boolean,
    val debtorNameIssues: List<String>,
    val collateralIssues: List<String>,
    val securityAgreementSufficient: Boolean,
    val financingStatementSufficient: Boolean,
    val filingDateValid: Boolean,
    val lapseDateIso: String,
    val continuationOpensIso: String,
    val pmsiDeadlineIso: String,
    val checklist: List<ToolkitChecklistItem>,
    val draftText: String,
    val digestSha256: String,
)

data class TradeCreditInput(
    val invoiceAmountUsd: String = "10000.00",
    val discountPct: String = "2.0",
    val discountDays: String = "10",
    val netDays: String = "30",
    val invoiceDateIso: String = "2026-03-01",
    val lateFeeAprPct: String = "18.0",
    val daysPastDue: String = "0",
)

data class TradeCreditEvaluation(
    val invoiceAmountUsd: Double,
    val discountPct: Double,
    val discountAmountUsd: Double,
    val discountedPayoffUsd: Double,
    val effectiveDiscountAprPct: Double,
    val discountDeadlineIso: String,
    val netDueDateIso: String,
    val lateFeeAccruedUsd: Double,
    val totalBalanceDueUsd: Double,
    val termsNotation: String,
    val recommendation: String,
    val clauseDraft: String,
)

data class BusinessDocsInput(
    val entityLegalName: String = "ANIKA INCORPORATED",
    val entityType: String = "Corporation",
    val homeState: String = "WA",
    val targetQualificationState: String = "CA",
    val authorizedOfficerName: String = "Leonard Garcia",
    val authorizedOfficerTitle: String = "Chief Executive Officer",
    val authorityScope: String = "Execute commercial contracts, UCC-1/UCC-3 financing statements, and vendor agreements",
    val maxTransactionLimitUsd: String = "50000.00",
    val hasW9OnFile: Boolean = true,
    val hasCoiOnFile: Boolean = false,
    val hasGoodStanding: Boolean = true,
    val hasOperatingDocs: Boolean = true,
    val hasAchVerified: Boolean = false,
    val hasDbaRegistered: Boolean = true,
    val hasOutOfStateOffice: Boolean = false,
    val hasOutOfStateEmployees: Boolean = true,
    val hasRecurringInStateRevenue: Boolean = true,
    val hasInStateInventory: Boolean = false,
)

data class BusinessDocsEvaluation(
    val vendorReadyCount: Int,
    val vendorTotalCount: Int,
    val vendorChecklist: List<ToolkitChecklistItem>,
    val foreignQualScore: Int,
    val foreignQualLikelyRequired: Boolean,
    val foreignQualSignals: List<String>,
    val resolutionDraftText: String,
    val digestSha256: String,
)

object UccBusinessToolkitEngine {

    const val TRUTH_DISCLAIMER =
        "LOCAL DRAFT & COMPLIANCE CHECKLIST — Not legal advice, not an official government filing, and not submitted to any agency or bank."

    private const val ISO_PATTERN = "yyyy-MM-dd"
    private val SUPER_GENERIC_PATTERNS = listOf(
        "all assets",
        "all personal property",
        "everything debtor owns",
        "all of debtor's assets",
        "all debtor assets",
    )
    private val ORG_SUFFIXES = listOf(
        "INC", "INC.", "INCORPORATED", "LLC", "L.L.C.", "CORP", "CORP.", "CORPORATION",
        "LTD", "LTD.", "LP", "L.P.", "LLP", "L.L.P.", "CO", "CO.", "COMPANY", "PC", "P.C.",
    )
    private val DBA_MARKERS = listOf("DBA", "D/B/A", "AKA", "A/K/A", "FKA", "F/K/A", "T/A")

    fun evaluateArticle2Sales(input: Article2SalesInput): Article2SalesEvaluation {
        val total = parsePositiveDouble(input.orderTotalUsd)
        val sofTriggered = total >= 500.0
        val sofSatisfied = !sofTriggered || input.signedWritingConfirmed

        val (formsOutcome, formsSummary) = when {
            input.acceptanceExpresslyConditional ->
                BattleOfFormsOutcome.NO_CONTRACT_WITHOUT_ASSENT to
                    "Under UCC § 2-207(1), an acceptance expressly conditional on assent to different terms acts as a counteroffer unless the offeror affirmatively assents (or both perform under § 2-207(3))."
            !input.acceptanceHasAdditionalTerms ->
                BattleOfFormsOutcome.CLEAN_AGREEMENT to
                    "Mirror terms detected. Contract forms cleanly on the stated offer and acceptance terms."
            !input.bothMerchants ->
                BattleOfFormsOutcome.ADDITIONAL_TERMS_EXCLUDED to
                    "Non-merchant transaction: additional terms are proposals for addition and do NOT enter without express agreement (UCC § 2-207(2))."
            input.offerLimitsToExactTerms ->
                BattleOfFormsOutcome.ADDITIONAL_TERMS_EXCLUDED to
                    "Offer expressly limits acceptance to its exact terms, blocking additional terms under UCC § 2-207(2)(a)."
            input.materiallyAltersRisk ->
                BattleOfFormsOutcome.ADDITIONAL_TERMS_EXCLUDED to
                    "Between merchants, additional terms that materially alter the bargain (e.g., arbitration, broad indemnity, warranty waivers) do NOT become part without assent (UCC § 2-207(2)(b))."
            else ->
                BattleOfFormsOutcome.ADDITIONAL_TERMS_ENTER to
                    "Between merchants, non-material additional terms enter the contract unless timely objected to (UCC § 2-207(2))."
        }

        val disclaimer = buildString {
            if (input.includeWarrantyDisclaimer) {
                append(
                    "CONSPICUOUS DISCLAIMER (UCC § 2-316(2)): SELLER DISCLAIMS ALL IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE TO THE EXTENT PERMITTED BY APPLICABLE LAW.",
                )
            }
            if (input.includeAsIsClause) {
                if (isNotEmpty()) append(" ")
                append("GOODS ARE SOLD \"AS IS\" AND \"WITH ALL FAULTS\" (UCC § 2-316(3)(a)).")
            }
            if (isEmpty()) {
                append("Standard UCC implied warranties remain active (merchantability § 2-314 / fitness § 2-315).")
            }
        }

        val checklist = listOf(
            ToolkitChecklistItem(
                code = "UCC § 2-201",
                title = "Statute of Frauds ($500 threshold)",
                satisfied = sofSatisfied,
                note = if (!sofTriggered) {
                    "Order under $500.00 — writing not strictly required under § 2-201."
                } else if (input.signedWritingConfirmed) {
                    "Signed/authenticated writing confirmed for order of $${formatMoney(total)}."
                } else {
                    "Orders of $500.00 or more require an authenticated writing specifying quantity."
                },
            ),
            ToolkitChecklistItem(
                code = "UCC § 2-207",
                title = "Battle of the Forms Review",
                satisfied = formsOutcome == BattleOfFormsOutcome.CLEAN_AGREEMENT ||
                    formsOutcome == BattleOfFormsOutcome.ADDITIONAL_TERMS_ENTER,
                note = formsOutcome.label,
            ),
            ToolkitChecklistItem(
                code = "UCC § 2-319",
                title = "Delivery & Risk of Loss (${input.deliveryTerm.code})",
                satisfied = true,
                note = input.deliveryTerm.riskTransferSummary,
            ),
            ToolkitChecklistItem(
                code = "UCC § 2-508 / 2-601",
                title = "Perfect Tender & Cure Rights",
                satisfied = true,
                note = "Buyer may reject non-conforming tender; Seller may cure within contract time or reasonable time after notice.",
            ),
        )

        val draft = buildString {
            appendLine(TRUTH_DISCLAIMER)
            appendLine("========================================")
            appendLine("COMMERCIAL PURCHASE ORDER / SALES CONFIRMATION")
            appendLine("Governing Law: ${input.governingState.uppercase(Locale.US)} Uniform Commercial Code, Article 2")
            appendLine("Seller: ${input.sellerName.trim().ifBlank { "[SELLER LEGAL NAME]" }}")
            appendLine("Buyer: ${input.buyerName.trim().ifBlank { "[BUYER LEGAL NAME]" }}")
            appendLine("Goods: ${input.goodsDescription.trim().ifBlank { "[DESCRIBE GOODS & QUANTITY]" }}")
            appendLine("Order Total: $${formatMoney(total)} USD")
            appendLine("Payment Terms: ${input.paymentTermsLabel.trim().ifBlank { "Net 30" }}")
            appendLine("Delivery / Risk: ${input.deliveryTerm.label} (${input.deliveryTerm.uccCitation})")
            appendLine("Risk Rule: ${input.deliveryTerm.riskTransferSummary}")
            appendLine("Forms Check: ${formsOutcome.label} — $formsSummary")
            appendLine("Statute of Frauds: ${if (sofSatisfied) "READY" else "ACTION REQUIRED — OBTAIN SIGNED WRITING"}")
            appendLine("Warranty Terms: $disclaimer")
            appendLine("========================================")
        }.trim()

        return Article2SalesEvaluation(
            orderTotalUsd = total,
            statuteOfFraudsTriggered = sofTriggered,
            statuteOfFraudsSatisfied = sofSatisfied,
            battleOfFormsOutcome = formsOutcome,
            battleOfFormsSummary = formsSummary,
            warrantyDisclaimerText = disclaimer,
            checklist = checklist,
            draftText = draft,
            digestSha256 = sha256Hex(draft),
        )
    }

    fun evaluateArticle9Checklist(input: Article9ChecklistInput): Article9ChecklistEvaluation {
        val attachmentReady = input.valueGiven && input.debtorHasRights && input.authenticatedAgreement
        val debtorName = input.debtorLegalName
        val debtorIssues = mutableListOf<String>()
        val trimmedName = debtorName.trim()
        if (trimmedName.isBlank()) {
            debtorIssues += "Debtor legal name is required under UCC § 9-503."
        } else {
            if (debtorName != trimmedName || debtorName.contains("  ")) {
                debtorIssues += "Extra leading, trailing, or double spaces detected — normalize to exact public organic record."
            }
            val upper = trimmedName.uppercase(Locale.US)
            val tokens = upper.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
            if (tokens.any { it in DBA_MARKERS }) {
                debtorIssues += "Trade name / DBA marker found — trade names alone are insufficient under UCC § 9-503(c)."
            }
            if (tokens.lastOrNull() !in ORG_SUFFIXES) {
                debtorIssues += "No standard entity suffix (INC, LLC, CORP, LP) detected — verify exact registered org name."
            }
            if (trimmedName.any { it in "&@#*" }) {
                debtorIssues += "Special punctuation (&, @, #, *) may cause search-logic mismatch under § 9-506(b)."
            }
        }

        val collateralTrimmed = input.collateralDescription.trim()
        val collateralLower = collateralTrimmed.lowercase(Locale.US)
        val collateralIssues = mutableListOf<String>()
        val isSuperGeneric = SUPER_GENERIC_PATTERNS.any { collateralLower.contains(it) }
        val saSufficient: Boolean
        val fsSufficient: Boolean

        if (collateralTrimmed.length < 15) {
            collateralIssues += "Collateral description is very short — identify goods by category, quantity, or serial prefix (§ 9-108)."
            saSufficient = false
            fsSufficient = false
        } else if (isSuperGeneric) {
            collateralIssues += "Super-generic phrasing (e.g., \"all assets\") is valid on a UCC-1 financing statement (§ 9-504(2)) but INSUFFICIENT in a security agreement (§ 9-108(c))."
            saSufficient = false
            fsSufficient = true
        } else {
            saSufficient = true
            fsSufficient = true
        }

        val filingCal = parseIsoDate(input.filingDateIso)
        val filingDateValid = filingCal != null
        val lapseDateIso: String
        val continuationOpensIso: String
        if (filingCal != null) {
            val lapse = (filingCal.clone() as Calendar).apply { add(Calendar.YEAR, 5) }
            val contOpen = (lapse.clone() as Calendar).apply { add(Calendar.MONTH, -6) }
            lapseDateIso = formatIsoDate(lapse)
            continuationOpensIso = formatIsoDate(contOpen)
        } else {
            lapseDateIso = "Invalid date (YYYY-MM-DD)"
            continuationOpensIso = "Invalid date (YYYY-MM-DD)"
        }

        val pmsiDeadlineIso = if (input.isPmsiNonInventory) {
            val possCal = parseIsoDate(input.possessionDateIso)
            if (possCal != null) {
                possCal.add(Calendar.DAY_OF_MONTH, 20)
                formatIsoDate(possCal)
            } else {
                "Invalid possession date"
            }
        } else {
            "N/A (non-PMSI)"
        }

        val checklist = listOf(
            ToolkitChecklistItem(
                code = "UCC § 9-203",
                title = "3-Prong Attachment",
                satisfied = attachmentReady,
                note = "Value=${yesNo(input.valueGiven)}, Rights=${yesNo(input.debtorHasRights)}, AuthenticatedSA=${yesNo(input.authenticatedAgreement)}",
            ),
            ToolkitChecklistItem(
                code = "UCC § 9-503",
                title = "Exact Debtor Legal Name",
                satisfied = debtorIssues.isEmpty(),
                note = if (debtorIssues.isEmpty()) "No formatting or DBA hazards flagged." else "${debtorIssues.size} review item(s) flagged.",
            ),
            ToolkitChecklistItem(
                code = "UCC § 9-108 / 9-504",
                title = "Collateral Description Linter",
                satisfied = saSufficient && fsSufficient,
                note = when {
                    saSufficient && fsSufficient -> "Sufficient for both Security Agreement and UCC-1."
                    fsSufficient -> "UCC-1 OK; expand description for Security Agreement."
                    else -> "Expand collateral identification before signing."
                },
            ),
            ToolkitChecklistItem(
                code = "UCC § 9-515",
                title = "5-Year Continuation Window",
                satisfied = filingDateValid,
                note = "Window opens $continuationOpensIso · Lapses $lapseDateIso",
            ),
            ToolkitChecklistItem(
                code = "UCC § 9-324",
                title = "PMSI 20-Day Perfection Clock",
                satisfied = !input.isPmsiNonInventory || parseIsoDate(input.possessionDateIso) != null,
                note = if (input.isPmsiNonInventory) "File financing statement by $pmsiDeadlineIso." else "Enable if financing purchase-money goods.",
            ),
        )

        val draft = buildString {
            appendLine(TRUTH_DISCLAIMER)
            appendLine("========================================")
            appendLine("UCC ARTICLE 9 SECURED TRANSACTION READINESS PACKET")
            appendLine("Debtor (Exact Legal Name): ${trimmedName.ifBlank { "[DEBTOR]" }}")
            appendLine("Secured Party: ${input.securedPartyName.trim().ifBlank { "[SECURED PARTY]" }}")
            appendLine("Attachment (§ 9-203): ${if (attachmentReady) "ALL 3 PRONGS CHECKED" else "INCOMPLETE"}")
            appendLine("Collateral (§ 9-108 / § 9-504): $collateralTrimmed")
            appendLine("Security Agreement Sufficiency: ${if (saSufficient) "PASS" else "NEEDS SPECIFICITY"}")
            appendLine("UCC-1 Statement Sufficiency: ${if (fsSufficient) "PASS" else "NEEDS SPECIFICITY"}")
            appendLine("Initial Filing Date: ${input.filingDateIso}")
            appendLine("Continuation Window Opens (§ 9-515): $continuationOpensIso")
            appendLine("5-Year Lapse Date (§ 9-515): $lapseDateIso")
            if (input.isPmsiNonInventory) {
                appendLine("PMSI 20-Day Deadline (§ 9-324): $pmsiDeadlineIso (possession: ${input.possessionDateIso})")
            }
            if (debtorIssues.isNotEmpty() || collateralIssues.isNotEmpty()) {
                appendLine("WARNINGS:")
                (debtorIssues + collateralIssues).forEach { appendLine("- $it") }
            }
            appendLine("========================================")
        }.trim()

        return Article9ChecklistEvaluation(
            attachmentReady = attachmentReady,
            debtorNameIssues = debtorIssues,
            collateralIssues = collateralIssues,
            securityAgreementSufficient = saSufficient,
            financingStatementSufficient = fsSufficient,
            filingDateValid = filingDateValid,
            lapseDateIso = lapseDateIso,
            continuationOpensIso = continuationOpensIso,
            pmsiDeadlineIso = pmsiDeadlineIso,
            checklist = checklist,
            draftText = draft,
            digestSha256 = sha256Hex(draft),
        )
    }

    fun evaluateTradeCredit(input: TradeCreditInput): TradeCreditEvaluation {
        val amount = parsePositiveDouble(input.invoiceAmountUsd)
        val discPct = parsePositiveDouble(input.discountPct).coerceIn(0.0, 50.0)
        val discDays = parseNonNegativeInt(input.discountDays)
        val netDays = max(discDays, parseNonNegativeInt(input.netDays))
        val lateApr = parsePositiveDouble(input.lateFeeAprPct).coerceIn(0.0, 60.0)
        val pastDueDays = parseNonNegativeInt(input.daysPastDue)

        val discountAmt = roundCurrency(amount * (discPct / 100.0))
        val discountedPayoff = roundCurrency(amount - discountAmt)
        val windowSpread = netDays - discDays
        val effectiveApr = if (discPct > 0.0 && windowSpread > 0 && discPct < 100.0) {
            (discPct / (100.0 - discPct)) * (365.0 / windowSpread.toDouble()) * 100.0
        } else {
            0.0
        }

        val invCal = parseIsoDate(input.invoiceDateIso)
        val discDeadline = if (invCal != null) {
            (invCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, discDays) }.let(::formatIsoDate)
        } else {
            "Invalid date"
        }
        val netDue = if (invCal != null) {
            (invCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, netDays) }.let(::formatIsoDate)
        } else {
            "Invalid date"
        }

        val lateFee = if (pastDueDays > 0 && lateApr > 0.0) {
            roundCurrency(amount * (lateApr / 100.0) * (pastDueDays.toDouble() / 365.0))
        } else {
            0.0
        }
        val totalBalance = roundCurrency(amount + lateFee)

        val termsNotation = if (discPct > 0.0 && discDays > 0) {
            "${formatPct(discPct)}/$discDays Net $netDays"
        } else {
            "Net $netDays"
        }

        val recommendation = when {
            effectiveApr >= 18.0 ->
                "High-value early-pay incentive: paying by $discDeadline saves $${formatMoney(discountAmt)} (~${formatPct(effectiveApr)}% annualized)."
            effectiveApr > 0.0 ->
                "Moderate early-pay discount (~${formatPct(effectiveApr)}% annualized). Compare against working-capital borrowing cost."
            else ->
                "No early-pay discount configured. Full balance due on $netDue."
        }

        val clause = buildString {
            appendLine(TRUTH_DISCLAIMER)
            appendLine("INVOICE PAYMENT TERMS: $termsNotation")
            if (discPct > 0.0 && discDays > 0) {
                appendLine(
                    "Buyer may deduct ${formatPct(discPct)}% ($${formatMoney(discountAmt)}) if paid on or before $discDeadline (net $${formatMoney(discountedPayoff)}).",
                )
            }
            appendLine("Full invoice amount of $${formatMoney(amount)} is due on or before $netDue.")
            if (lateApr > 0.0) {
                appendLine(
                    "Past-due balances accrue simple commercial late charges at ${formatPct(lateApr)}% APR (or maximum rate allowed by law, whichever is lower).",
                )
            }
        }.trim()

        return TradeCreditEvaluation(
            invoiceAmountUsd = amount,
            discountPct = discPct,
            discountAmountUsd = discountAmt,
            discountedPayoffUsd = discountedPayoff,
            effectiveDiscountAprPct = effectiveApr,
            discountDeadlineIso = discDeadline,
            netDueDateIso = netDue,
            lateFeeAccruedUsd = lateFee,
            totalBalanceDueUsd = totalBalance,
            termsNotation = termsNotation,
            recommendation = recommendation,
            clauseDraft = clause,
        )
    }

    fun evaluateBusinessDocs(input: BusinessDocsInput): BusinessDocsEvaluation {
        val vendorChecklist = listOf(
            ToolkitChecklistItem("TAX", "IRS Form W-9 / EIN Verification", input.hasW9OnFile, "Needed for 1099-NEC / tax reporting."),
            ToolkitChecklistItem("INS", "Certificate of Insurance (COI)", input.hasCoiOnFile, "Verify general liability & additional insured."),
            ToolkitChecklistItem("SOS", "Certificate of Good Standing", input.hasGoodStanding, "Confirm active status in ${input.homeState}."),
            ToolkitChecklistItem("GOV", "Operating Agreement / Bylaws", input.hasOperatingDocs, "Confirms signing authority rules."),
            ToolkitChecklistItem("PAY", "ACH / Remittance Verification", input.hasAchVerified, "Callback-verify routing & account before paying."),
            ToolkitChecklistItem("DBA", "DBA / Fictitious Name Check", input.hasDbaRegistered, "Verify trade name matches legal entity."),
        )
        val readyCount = vendorChecklist.count { it.satisfied }

        val signals = mutableListOf<String>()
        if (input.hasOutOfStateOffice) signals += "Physical office, studio, or leased space in ${input.targetQualificationState}."
        if (input.hasOutOfStateEmployees) signals += "Employees or regular W-2 personnel working inside ${input.targetQualificationState}."
        if (input.hasRecurringInStateRevenue) signals += "Recurring commercial revenue/contracts sourced in ${input.targetQualificationState}."
        if (input.hasInStateInventory) signals += "Warehoused goods or physical inventory held in ${input.targetQualificationState}."

        val score = signals.size
        val likelyRequired = score >= 1 && !input.homeState.equals(input.targetQualificationState, ignoreCase = true)
        val ceiling = parsePositiveDouble(input.maxTransactionLimitUsd)

        val resolution = buildString {
            appendLine(TRUTH_DISCLAIMER)
            appendLine("========================================")
            appendLine("DRAFT CORPORATE SIGNATORY AUTHORITY RESOLUTION")
            appendLine("Entity: ${input.entityLegalName.trim().ifBlank { "[ENTITY LEGAL NAME]" }} (${input.entityType})")
            appendLine("Domestic State: ${input.homeState.uppercase(Locale.US)}")
            appendLine("Target Doing-Business State: ${input.targetQualificationState.uppercase(Locale.US)}")
            appendLine("Authorized Officer: ${input.authorizedOfficerName.trim().ifBlank { "[OFFICER NAME]" }}, ${input.authorizedOfficerTitle.trim().ifBlank { "[TITLE]" }}")
            appendLine("Authorized Scope: ${input.authorityScope.trim().ifBlank { "[SCOPE OF AUTHORITY]" }}")
            appendLine("Single-Transaction Ceiling: $${formatMoney(ceiling)} USD")
            appendLine("----------------------------------------")
            appendLine(
                "RESOLVED, that the above-named Officer is authorized on behalf of the Entity to execute and deliver commercial agreements, purchase orders, and financing statement documentation within the stated scope and dollar ceiling, subject to final board/member approval where required by governing documents.",
            )
            appendLine("Vendor Onboarding Readiness: $readyCount / ${vendorChecklist.size} items verified.")
            appendLine(
                "Foreign Qualification Check (${input.targetQualificationState.uppercase(Locale.US)}): " +
                    if (likelyRequired) "REVIEW LIKELY NEEDED ($score nexus trigger(s))" else "NO IMMEDIATE TRIGGER",
            )
            appendLine("========================================")
        }.trim()

        return BusinessDocsEvaluation(
            vendorReadyCount = readyCount,
            vendorTotalCount = vendorChecklist.size,
            vendorChecklist = vendorChecklist,
            foreignQualScore = score,
            foreignQualLikelyRequired = likelyRequired,
            foreignQualSignals = signals,
            resolutionDraftText = resolution,
            digestSha256 = sha256Hex(resolution),
        )
    }

    private fun parsePositiveDouble(raw: String): Double {
        return raw.replace(",", "").replace("$", "").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }

    private fun parseNonNegativeInt(raw: String): Int {
        return raw.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    private fun formatMoney(value: Double): String = String.format(Locale.US, "%,.2f", value)

    private fun formatPct(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", rounded)
        } else {
            String.format(Locale.US, "%.2f", rounded)
        }
    }

    private fun yesNo(flag: Boolean): String = if (flag) "YES" else "NO"

    private fun parseIsoDate(iso: String): Calendar? {
        val trimmed = iso.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return null
        return runCatching {
            val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply { isLenient = false }
            val date = sdf.parse(trimmed) ?: return null
            Calendar.getInstance().apply { time = date }
        }.getOrNull()
    }

    private fun formatIsoDate(cal: Calendar): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
        return sdf.format(cal.time)
    }

    internal fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (b in bytes) {
                append(String.format(Locale.US, "%02x", b))
            }
        }
    }
}
