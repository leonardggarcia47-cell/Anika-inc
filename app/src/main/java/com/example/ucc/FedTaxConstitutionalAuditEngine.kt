package com.example.ucc

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val FED_TAX_PREFS = "anika_fed_tax_audit"
private const val KEY_FED_TAX_CONTROLS = "fed_tax_controls_json"
private const val KEY_FED_TAX_PACKETS = "fed_tax_packets_json"

enum class FedTaxControlStatus(val label: String) {
    PENDING("PENDING"),
    COMPLIANT("COMPLIANT"),
    STATUTORY_REVIEW("STATUTORY_REVIEW"),
}

data class FedTaxControl(
    val id: String,
    val title: String,
    val statutoryCitation: String,
    val constitutionalReference: String,
    val requirement: String,
    val status: FedTaxControlStatus,
    val updatedAtUtc: String,
)

enum class FedTaxEvaluationCategory(val label: String) {
    FEDERAL_RESERVE_TAX_EXEMPTION("12 U.S.C. § 531 & Federal Instrumentality Immunity"),
    DIRECT_TAX_APPORTIONMENT("Art. I, § 8, cl. 1 & Art. I, § 9, cl. 4 (Apportionment)"),
    SIXTEENTH_AMENDMENT_INCOME("16th Amendment Income Tax Reach"),
    UCC_ARTICLE_9_COMMERCIAL_SCOPE("UCC Article 9 & Secured Party Jurisprudence"),
}

data class FedTaxAuditInput(
    val entityOrSubjectName: String,
    val category: FedTaxEvaluationCategory,
    val assertsFederalReserveExemptionUnder531: Boolean,
    val assertsDirectTaxApportionmentRule: Boolean,
    val assertsSixteenthAmendmentScope: Boolean,
    val assertsUccArticle9CollateralScope: Boolean,
    val additionalContextNotes: String,
)

data class FedTaxAuditPacket(
    val id: String,
    val subjectName: String,
    val category: FedTaxEvaluationCategory,
    val findingStatus: String, // STATUTORily_exempt, standard_tax_application, commercial_scope_limited
    val analysisText: String,
    val legalCitations: List<String>,
    val createdAtUtc: String,
    val sha256: String,
)

data class FedTaxResource(
    val title: String,
    val subtitle: String,
    val url: String,
)

object FedTaxConstitutionalAuditEngine {

    const val NOTICE =
        "Independent constitutional & statutory tax research tool regarding 12 U.S.C. § 531 and federal banking instrumentalities. Not legal or tax advice."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val officialResources: List<FedTaxResource> = listOf(
        FedTaxResource(
            title = "12 U.S.C. § 531 — Federal Reserve Tax Exemption",
            subtitle = "Statutory exemption of Federal Reserve Banks from federal, state, and local taxation (except real estate)",
            url = "https://www.law.cornell.edu/uscode/text/12/531",
        ),
        FedTaxResource(
            title = "U.S. Constitution Article I, Section 8, Clause 1",
            subtitle = "Power of Congress to lay and collect taxes, duties, imposts, and excises",
            url = "https://www.law.cornell.edu/constitution/articlei#section8",
        ),
        FedTaxResource(
            title = "U.S. Constitution Article I, Section 9, Clause 4",
            subtitle = "Requirement that capitations and other direct taxes be proportioned to the census",
            url = "https://www.law.cornell.edu/constitution/articlei#section9",
        ),
        FedTaxResource(
            title = "16th Amendment — Federal Income Tax",
            subtitle = "Constitutional authorization of income taxes without apportionment among the several states",
            url = "https://www.law.cornell.edu/constitution/amendmentxvi",
        ),
        FedTaxResource(
            title = "UCC Article 9 — Secured Transactions",
            subtitle = "Governs commercial security interests and collateral in personal property",
            url = "https://www.law.cornell.edu/ucc/9",
        ),
    )

    fun defaultControls(): List<FedTaxControl> {
        val now = nowIso()
        return listOf(
            FedTaxControl(
                id = "ft_sec_531",
                title = "Federal Reserve Bank Tax Exemption Audit",
                statutoryCitation = "12 U.S.C. § 531",
                constitutionalReference = "Federal Instrumentality Doctrine",
                requirement = "Verify that Federal Reserve Banks, capital stock, surplus, and income remain exempt from direct corporate taxation (excluding real estate).",
                status = FedTaxControlStatus.COMPLIANT,
                updatedAtUtc = now,
            ),
            FedTaxControl(
                id = "ft_art1_sec8",
                title = "Taxing & Spending Clause Compliance",
                statutoryCitation = "Internal Revenue Code Title 26",
                constitutionalReference = "U.S. Const. art. I, § 8, cl. 1",
                requirement = "Ensure federal excise, duty, and income taxes comply with uniformity and congressional taxing power standards.",
                status = FedTaxControlStatus.COMPLIANT,
                updatedAtUtc = now,
            ),
            FedTaxControl(
                id = "ft_direct_tax",
                title = "Direct Tax Apportionment & 16th Amendment",
                statutoryCitation = "26 U.S.C. § 1 et seq.",
                constitutionalReference = "U.S. Const. art. I, § 9, cl. 4 & 16th Amend.",
                requirement = "Distinguish un-apportioned direct property/poll taxes from constitutional income and excise levies.",
                status = FedTaxControlStatus.STATUTORY_REVIEW,
                updatedAtUtc = now,
            ),
            FedTaxControl(
                id = "ft_ucc9_scope",
                title = "UCC Article 9 & Secured Party Jurisdiction",
                statutoryCitation = "UCC § 9-109 / § 9-334",
                constitutionalReference = "Commercial Collateral Scope",
                requirement = "Ensure UCC financing statements are restricted to bona fide commercial collateral rather than personal tax status or non-commercial filings.",
                status = FedTaxControlStatus.COMPLIANT,
                updatedAtUtc = now,
            ),
        )
    }

    fun loadControls(context: Context): List<FedTaxControl> {
        val raw = context.getSharedPreferences(FED_TAX_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FED_TAX_CONTROLS, null) ?: return defaultControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { FedTaxControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(FedTaxControlStatus.PENDING)
                FedTaxControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    statutoryCitation = obj.optString("statutoryCitation", "12 U.S.C. § 531"),
                    constitutionalReference = obj.optString("constitutionalReference", "Constitution"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultControls() else parsed
        }.getOrDefault(defaultControls())
    }

    fun cycleControlStatus(context: Context, controlId: String): List<FedTaxControl> {
        val updated = loadControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    FedTaxControlStatus.PENDING -> FedTaxControlStatus.COMPLIANT
                    FedTaxControlStatus.COMPLIANT -> FedTaxControlStatus.STATUTORY_REVIEW
                    FedTaxControlStatus.STATUTORY_REVIEW -> FedTaxControlStatus.PENDING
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
                    put("statutoryCitation", c.statutoryCitation)
                    put("constitutionalReference", c.constitutionalReference)
                    put("requirement", c.requirement)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(FED_TAX_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FED_TAX_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    fun evaluateFedTaxAudit(input: FedTaxAuditInput): FedTaxAuditPacket {
        val findings = mutableListOf<String>()
        val citations = mutableListOf<String>()
        var status = "standard_tax_application"

        when (input.category) {
            FedTaxEvaluationCategory.FEDERAL_RESERVE_TAX_EXEMPTION -> {
                findings.add("12 U.S.C. § 531 explicitly exempts Federal Reserve Banks and their surplus/income from federal, state, and local taxation (except real estate).")
                citations.add("12 U.S.C. § 531; McCulloch v. Maryland, 17 U.S. 316 (1819)")
                if (input.assertsFederalReserveExemptionUnder531) {
                    findings.add("Entity asserts Federal Reserve structural tax exemption status under § 531; note that this statutory privilege applies strictly to federally chartered reserve banks and instrumentalities rather than private individual taxpayers.")
                    status = "statutorily_exempt"
                }
            }
            FedTaxEvaluationCategory.DIRECT_TAX_APPORTIONMENT -> {
                findings.add("Article I, Section 8, Clause 1 grants Congress broad taxing power, while Article I, Section 9, Clause 4 requires capitations and direct taxes to be apportioned by state population.")
                citations.add("U.S. Const. art. I, § 8, cl. 1; U.S. Const. art. I, § 9, cl. 4")
                if (input.assertsDirectTaxApportionmentRule) {
                    findings.add("Constitutional review: Under established jurisprudence, income taxes authorized by the 16th Amendment are classified as indirect or excise taxes on gains and do not require state-by-state apportionment.")
                    citations.add("U.S. Const. amend. XVI; Brushaber v. Union Pacific R. Co., 240 U.S. 1 (1916)")
                }
            }
            FedTaxEvaluationCategory.SIXTEENTH_AMENDMENT_INCOME -> {
                findings.add("The 16th Amendment empowers Congress to levy taxes on incomes from whatever source derived without apportionment.")
                citations.add("U.S. Const. amend. XVI; 26 U.S.C. § 1")
                if (input.assertsSixteenthAmendmentScope) {
                    findings.add("Statutory review: Federal income tax statutes apply universally to all forms of taxable compensation and business income within U.S. jurisdiction.")
                    status = "standard_tax_application"
                }
            }
            FedTaxEvaluationCategory.UCC_ARTICLE_9_COMMERCIAL_SCOPE -> {
                findings.add("UCC Article 9 governs commercial secured transactions and collateral (equipment, inventory, accounts receivable).")
                citations.add("UCC § 9-109; 12 U.S.C. § 531")
                if (input.assertsUccArticle9CollateralScope) {
                    findings.add("Commercial scope note: UCC financing statements cannot be used to place liens on personal tax obligations or assert non-commercial tax exemption claims against tax statutes.")
                    status = "commercial_scope_limited"
                }
            }
        }

        if (input.additionalContextNotes.isNotBlank()) {
            findings.add("Auditor Notes: ${input.additionalContextNotes.trim()}")
        }

        val id = "FTA-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val subject = input.entityOrSubjectName.trim().ifEmpty { "Federal Reserve / Tax Subject" }
        val ts = nowIso()

        val text = buildString {
            appendLine("=== FEDERAL RESERVE & UCC CONSTITUTIONAL TAX AUDIT PACKET ===")
            appendLine("Packet ID: $id | Created UTC: $ts")
            appendLine("Subject: $subject | Category: ${input.category.label}")
            appendLine("Evaluation Status: $status")
            appendLine()
            appendLine("FINDINGS & STATUTORY ANALYSIS:")
            findings.forEach { appendLine("- $it") }
            appendLine()
            appendLine("LEGAL CITATIONS:")
            citations.distinct().forEach { appendLine("- $it") }
            appendLine()
            appendLine("NOTICE: $NOTICE")
        }

        return FedTaxAuditPacket(
            id = id,
            subjectName = subject,
            category = input.category,
            findingStatus = status,
            analysisText = text,
            legalCitations = citations.distinct(),
            createdAtUtc = ts,
            sha256 = sha256Hex(text),
        )
    }

    fun loadTaxPackets(context: Context): List<FedTaxAuditPacket> {
        val raw = context.getSharedPreferences(FED_TAX_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FED_TAX_PACKETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = runCatching { FedTaxEvaluationCategory.valueOf(obj.getString("category")) }
                    .getOrDefault(FedTaxEvaluationCategory.FEDERAL_RESERVE_TAX_EXEMPTION)
                val citArr = obj.optJSONArray("legalCitations") ?: JSONArray()
                FedTaxAuditPacket(
                    id = obj.getString("id"),
                    subjectName = obj.optString("subjectName", ""),
                    category = cat,
                    findingStatus = obj.optString("findingStatus", ""),
                    analysisText = obj.optString("analysisText", ""),
                    legalCitations = (0 until citArr.length()).map { citArr.optString(it) },
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTaxPacket(context: Context, packet: FedTaxAuditPacket): List<FedTaxAuditPacket> {
        val updated = listOf(packet) + loadTaxPackets(context).take(29)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("subjectName", p.subjectName)
                    put("category", p.category.name)
                    put("findingStatus", p.findingStatus)
                    put("analysisText", p.analysisText)
                    put("legalCitations", JSONArray(p.legalCitations))
                    put("createdAtUtc", p.createdAtUtc)
                    put("sha256", p.sha256)
                },
            )
        }
        context.getSharedPreferences(FED_TAX_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FED_TAX_PACKETS, arr.toString())
            .apply()
        return updated
    }
}
