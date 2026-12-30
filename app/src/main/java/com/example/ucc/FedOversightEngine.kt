package com.example.ucc

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class FedOversightTab(val label: String, val tag: String) {
    RULEBOOK("Rulebook", "fed_tab_rulebook"),
    COMPLIANCE("§13(3) & §412", "fed_tab_compliance"),
    PAYMENT_LAW("UCC vs Reg J", "fed_tab_payment_law"),
    LIVE_FEEDS("Live Oversight", "fed_tab_live_feeds"),
}

enum class LawPillar(val label: String) {
    ALL("All"),
    CONSTITUTION("Constitution"),
    FEDERAL_RESERVE_ACT("Fed Act"),
    UCC_REG_J("UCC / Reg J"),
}

data class StatutoryRuleItem(
    val id: String,
    val pillar: LawPillar,
    val citation: String,
    val title: String,
    val summary: String,
    val oversightScope: String,
    val officialUrl: String,
)

data class Section133Input(
    val unusualAndExigent: Boolean = true,
    val broadBasedFivePlusEligible: Boolean = true,
    val borrowersAreSolvent: Boolean = true,
    val treasurySecretaryApproved: Boolean = true,
    val sufficientTaxpayerCollateral: Boolean = true,
    val congressionalDisclosurePlan: Boolean = true,
    val notesRequestedUsd: String = "1000000000",
    val eligibleCollateralUsd: String = "1050000000",
)

data class Section133Evaluation(
    val all133ConditionsMet: Boolean,
    val failed133Items: List<String>,
    val notesRequestedUsd: Double,
    val eligibleCollateralUsd: Double,
    val collateralCoveragePct: Double,
    val collateralSufficient412: Boolean,
    val collateralDeltaUsd: Double,
)

enum class PaymentInstrumentKind(
    val label: String,
    val governingAuthority: String,
    val uccInteraction: String,
    val preemptionRule: String,
    val keyCitations: String,
) {
    FEDERAL_RESERVE_NOTE_CASH(
        label = "Federal Reserve Note (Cash)",
        governingAuthority = "Federal Reserve Act § 16 (12 U.S.C. § 411–412) & 31 U.S.C. § 5103",
        uccInteraction = "EXCLUDED from UCC Article 3: § 3-102(a) states Article 3 does not apply to 'money' (§ 1-201(b)(24)).",
        preemptionRule = "Federal legal-tender and currency statutes govern; state UCC negotiable-instrument rules do not apply to cash.",
        keyCitations = "12 U.S.C. §§ 411–412 · 31 U.S.C. § 5103 · UCC § 3-102(a)",
    ),
    PROMISSORY_NOTE_COMMERCIAL(
        label = "Commercial Promissory Note",
        governingAuthority = "State-enacted UCC Article 3 (when meeting § 3-104 negotiability criteria)",
        uccInteraction = "GOVERNED by UCC Article 3 as a negotiable instrument if unconditional promise to pay fixed amount.",
        preemptionRule = "Generally state commercial law unless held/collected by a Reserve Bank under Regulation J.",
        keyCitations = "UCC §§ 3-102, 3-104, 3-412",
    ),
    CHECK_COLLECTION(
        label = "Check / Paper Item Clearing",
        governingAuthority = "UCC Articles 3 & 4 + Federal Reserve Reg. CC (12 CFR 229) & Reg. J Subpart A (12 CFR 210)",
        uccInteraction = "State UCC Art. 4 governs general bank-customer relations; Reg. J Subpart A governs Reserve Bank check clearing.",
        preemptionRule = "Supremacy Clause (Art. VI, cl. 2): Reg. CC & Reg. J supersede conflicting state UCC Art. 4 terms.",
        keyCitations = "12 CFR Part 210 Subpart A · 12 CFR Part 229 · UCC Art. 4",
    ),
    FEDWIRE_WHOLESALE(
        label = "Fedwire Funds Transfer",
        governingAuthority = "Federal Reserve Regulation J Subpart B (12 CFR Part 210) + Operating Circular 6",
        uccInteraction = "Incorporates UCC Article 4A as federal substantive law (Appendix A to Subpart B).",
        preemptionRule = "Under UCC § 4A-107 & Art. VI, Reg. J and Fed Operating Circulars preempt inconsistent state Art. 4A provisions.",
        keyCitations = "12 CFR Part 210 Subpart B · UCC § 4A-107",
    ),
    FEDNOW_INSTANT(
        label = "FedNow Instant Payment",
        governingAuthority = "Federal Reserve Regulation J Subpart C (12 CFR Part 210)",
        uccInteraction = "Applies federal funds-transfer rules modeled alongside UCC Article 4A and consumer carve-outs.",
        preemptionRule = "Federal Reg. J Subpart C & Operating Circulars control where inconsistent with state law.",
        keyCitations = "12 CFR Part 210 Subpart C · UCC § 4A-108",
    ),
    CONSUMER_EFT(
        label = "Consumer ACH / Debit Card",
        governingAuthority = "Electronic Fund Transfer Act (15 U.S.C. § 1693) & Regulation E (12 CFR Part 1005)",
        uccInteraction = "EXCLUDED from UCC Article 4A under § 4A-108(a) to avoid conflict with federal consumer protections.",
        preemptionRule = "Federal EFTA / Reg. E controls unauthorized-transfer limits, error resolution, and disclosures.",
        keyCitations = "15 U.S.C. § 1693 · 12 CFR Part 1005 · UCC § 4A-108",
    ),
}

enum class FedRssFeedType(
    val id: String,
    val label: String,
    val officialName: String,
    val feedUrl: String,
) {
    MONETARY_POLICY(
        id = "MONETARY_POLICY",
        label = "FOMC / Monetary",
        officialName = "Federal Reserve Monetary Policy Press Releases",
        feedUrl = "https://www.federalreserve.gov/feeds/press_monetary.xml",
    ),
    ALL_RELEASES(
        id = "ALL_RELEASES",
        label = "All Board Releases",
        officialName = "All Federal Reserve Board Press Releases",
        feedUrl = "https://www.federalreserve.gov/feeds/press_all.xml",
    ),
}

data class FedRssItem(
    val title: String,
    val pubDate: String,
    val link: String,
    val description: String,
)

data class FedRssFetchResult(
    val success: Boolean,
    val feedType: FedRssFeedType,
    val requestUrl: String,
    val httpStatusCode: Int,
    val checkedAtUtc: String,
    val items: List<FedRssItem> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class FedOversightPortal(
    val id: String,
    val name: String,
    val authority: String,
    val url: String,
    val description: String,
)

object FedOversightEngine {

    const val DISCLAIMER =
        "EDUCATIONAL STATUTORY REFERENCE & PUBLIC OVERSIGHT MONITOR — Grounded in U.S. Constitutional text, Title 12/31 U.S.C., and the UCC. This app does not regulate, bind, or file claims against the Federal Reserve System."

    val statutoryRulebook: List<StatutoryRuleItem> = listOf(
        StatutoryRuleItem(
            id = "const_art1_s8_c5",
            pillar = LawPillar.CONSTITUTION,
            citation = "U.S. Const. Art. I, § 8, cl. 5",
            title = "Coinage & Value Regulation Power",
            summary = "Grants Congress the power to coin money, regulate the value thereof, and of foreign coin, and fix the standard of weights and measures.",
            oversightScope = "Congressional plenary authority over U.S. monetary system (delegated operationally by statute).",
            officialUrl = "https://constitution.congress.gov/browse/article-1/section-8/clause-5/",
        ),
        StatutoryRuleItem(
            id = "const_art1_s8_c2_c18",
            pillar = LawPillar.CONSTITUTION,
            citation = "U.S. Const. Art. I, § 8, cl. 2 & cl. 18",
            title = "Borrowing & Necessary and Proper Clauses",
            summary = "Authorizes Congress to borrow money on the credit of the United States and enact laws necessary and proper to carry out federal powers.",
            oversightScope = "Upheld as supporting federal banking institutions in McCulloch v. Maryland (1819) and federal legal-tender statutes in Legal Tender Cases / Juilliard v. Greenman (1884).",
            officialUrl = "https://constitution.congress.gov/browse/article-1/section-8/clause-18/",
        ),
        StatutoryRuleItem(
            id = "const_art1_s10_c1",
            pillar = LawPillar.CONSTITUTION,
            citation = "U.S. Const. Art. I, § 10, cl. 1",
            title = "State Monetary Restrictions",
            summary = "Bars individual States from coining money, emitting bills of credit, or making anything but gold and silver coin a tender in payment of debts.",
            oversightScope = "Restricts States only — does not restrict the federal Congress.",
            officialUrl = "https://constitution.congress.gov/browse/article-1/section-10/clause-1/",
        ),
        StatutoryRuleItem(
            id = "const_art2_appointments",
            pillar = LawPillar.CONSTITUTION,
            citation = "U.S. Const. Art. II, § 2, cl. 2",
            title = "Appointments Clause Oversight",
            summary = "Members of the Federal Reserve Board of Governors are nominated by the President and confirmed with the advice and consent of the U.S. Senate.",
            oversightScope = "Primary executive/legislative accountability check on central-bank leadership.",
            officialUrl = "https://constitution.congress.gov/browse/article-2/section-2/clause-2/",
        ),
        StatutoryRuleItem(
            id = "const_art6_supremacy",
            pillar = LawPillar.CONSTITUTION,
            citation = "U.S. Const. Art. VI, cl. 2",
            title = "Supremacy Clause",
            summary = "The Constitution, federal statutes, and valid federal regulations (e.g., Regulation J & CC) are the supreme law of the land over conflicting state laws.",
            oversightScope = "Determines preemption when federal Reserve Bank rules intersect state-enacted UCC articles.",
            officialUrl = "https://constitution.congress.gov/browse/article-6/clause-2/",
        ),
        StatutoryRuleItem(
            id = "fra_225a",
            pillar = LawPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 225a (FRA § 2A)",
            title = "Statutory Monetary Policy Mandate",
            summary = "Requires the Board and FOMC to promote maximum employment, stable prices, and moderate long-term interest rates.",
            oversightScope = "Core substantive standard measured by Congress during monetary-policy oversight.",
            officialUrl = "https://www.law.cornell.edu/uscode/text/12/225a",
        ),
        StatutoryRuleItem(
            id = "fra_225b",
            pillar = LawPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 225b (FRA § 2B)",
            title = "Semi-Annual Testimony & Public 'Audit' Page",
            summary = "Mandates twice-yearly appearances before House/Senate banking committees plus a public 'Audit' webpage posting GAO reports, annual independent financial statements, and § 13(3) disclosures.",
            oversightScope = "Direct statutory transparency and legislative accountability obligation.",
            officialUrl = "https://www.law.cornell.edu/uscode/text/12/225b",
        ),
        StatutoryRuleItem(
            id = "fra_412",
            pillar = LawPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 412 (FRA § 16)",
            title = "100% Collateral Backing for Federal Reserve Notes",
            summary = "Requires Reserve Banks requesting Federal Reserve notes to tender eligible collateral equal to 100% of the notes' value (e.g., U.S. Treasury/agency obligations, gold/SDR certificates, eligible paper).",
            oversightScope = "Reported weekly in the H.4.1 balance sheet release and verified annually by independent auditors.",
            officialUrl = "https://www.law.cornell.edu/uscode/text/12/412",
        ),
        StatutoryRuleItem(
            id = "fra_343_133",
            pillar = LawPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 343 (FRA § 13(3))",
            title = "Dodd-Frank Emergency Lending Limits",
            summary = "Restricts emergency non-bank lending to broad-based facilities for solvent borrowers with prior Treasury Secretary approval, taxpayer-protection collateral, and Congressional reporting; bars single-firm bailouts.",
            oversightScope = "Strict statutory guardrail enacted by Dodd-Frank § 1101 (2010).",
            officialUrl = "https://www.law.cornell.edu/uscode/text/12/343",
        ),
        StatutoryRuleItem(
            id = "gao_31_714",
            pillar = LawPillar.FEDERAL_RESERVE_ACT,
            citation = "31 U.S.C. § 714",
            title = "GAO Audit Authority & Statutory Exclusions",
            summary = "Empowers GAO to audit Reserve Bank operations, financial controls, and § 13(3) emergency lending facilities (subsections (e)/(f)), while subsection (b) excludes monetary policy deliberations and foreign central-bank transactions.",
            oversightScope = "Balances independent oversight against short-term political interference in rate setting.",
            officialUrl = "https://www.law.cornell.edu/uscode/text/31/714",
        ),
        StatutoryRuleItem(
            id = "ucc_3_102",
            pillar = LawPillar.UCC_REG_J,
            citation = "UCC § 3-102(a) & § 1-201(b)(24)",
            title = "Article 3 Money Exclusion",
            summary = "UCC Article 3 governs negotiable instruments (checks, promissory notes, drafts) and explicitly DOES NOT apply to money, Article 4A payment orders, or Article 8 securities.",
            oversightScope = "Prevents conflating circulating legal-tender currency with private negotiable instruments.",
            officialUrl = "https://www.law.cornell.edu/ucc/3/3-102",
        ),
        StatutoryRuleItem(
            id = "ucc_reg_j_4",
            pillar = LawPillar.UCC_REG_J,
            citation = "12 CFR Part 210 Subpart A · UCC Art. 4",
            title = "Check Collection & Reserve Bank Clearing",
            summary = "Regulation J Subpart A governs collection of checks and cash items by Federal Reserve Banks alongside UCC Article 4 and Regulation CC (12 CFR Part 229).",
            oversightScope = "Uniform national clearing rules across depository institutions.",
            officialUrl = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-210",
        ),
        StatutoryRuleItem(
            id = "ucc_reg_j_4a",
            pillar = LawPillar.UCC_REG_J,
            citation = "12 CFR Part 210 Subparts B & C · UCC § 4A-107",
            title = "Fedwire, FedNow & Article 4A Preemption",
            summary = "Regulation J incorporates UCC Article 4A for wholesale wire transfers (Fedwire) and governs FedNow instant transfers. Under § 4A-107, federal Reg. J and Operating Circulars supersede inconsistent state UCC terms.",
            oversightScope = "Creates binding federal finality, security, and liability rules for interbank settlement.",
            officialUrl = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-210",
        ),
    )

    val oversightPortals: List<FedOversightPortal> = listOf(
        FedOversightPortal(
            id = "fed_h41",
            name = "H.4.1 Weekly Balance Sheet Release",
            authority = "12 U.S.C. § 412 / § 225b",
            url = "https://www.federalreserve.gov/releases/h41/",
            description = "Weekly statement of Reserve Bank assets, Treasury General Account, reverse repos, and note collateral.",
        ),
        FedOversightPortal(
            id = "fed_audit",
            name = "Audited Annual Financial Statements",
            authority = "12 U.S.C. § 225b",
            url = "https://www.federalreserve.gov/aboutthefed/audited-annual-financial-statements.htm",
            description = "Independent external audits of the Board of Governors and all 12 Federal Reserve Banks.",
        ),
        FedOversightPortal(
            id = "fed_act_text",
            name = "Federal Reserve Act Official Text",
            authority = "12 U.S.C. § 221 et seq.",
            url = "https://www.federalreserve.gov/aboutthefed/fract.htm",
            description = "Official Board compilation of the Federal Reserve Act as amended through Dodd-Frank.",
        ),
        FedOversightPortal(
            id = "gao_oversight",
            name = "GAO Banking & Fed Audit Reports",
            authority = "31 U.S.C. § 714",
            url = "https://www.gao.gov/topics/banking-and-financial-markets",
            description = "U.S. Government Accountability Office audits covering Reserve Bank controls and emergency facilities.",
        ),
        FedOversightPortal(
            id = "ecfr_reg_j",
            name = "eCFR Regulation J (12 CFR Part 210)",
            authority = "UCC Art. 4 / 4A Interface",
            url = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-210",
            description = "Live Electronic Code of Federal Regulations text governing Reserve Bank check clearing, Fedwire, and FedNow.",
        ),
        FedOversightPortal(
            id = "senate_banking",
            name = "Senate Banking & House Financial Services",
            authority = "12 U.S.C. § 225b Oversight",
            url = "https://www.banking.senate.gov",
            description = "Congressional oversight committees conducting semi-annual monetary-policy hearings and confirmations.",
        ),
    )

    fun filterRulebook(pillar: LawPillar, query: String): List<StatutoryRuleItem> {
        val needle = query.trim().lowercase(Locale.US)
        return statutoryRulebook.filter { item ->
            val pillarMatch = pillar == LawPillar.ALL || item.pillar == pillar
            val textMatch = needle.isBlank() ||
                item.citation.lowercase(Locale.US).contains(needle) ||
                item.title.lowercase(Locale.US).contains(needle) ||
                item.summary.lowercase(Locale.US).contains(needle) ||
                item.oversightScope.lowercase(Locale.US).contains(needle)
            pillarMatch && textMatch
        }
    }

    fun evaluateSection133And412(input: Section133Input): Section133Evaluation {
        val failed = mutableListOf<String>()
        if (!input.unusualAndExigent) failed += "Requires 'unusual and exigent circumstances' finding (12 U.S.C. § 343(3)(A))."
        if (!input.broadBasedFivePlusEligible) failed += "Must be broad-based (>=5 eligible firms); single-firm bailouts are barred by Dodd-Frank."
        if (!input.borrowersAreSolvent) failed += "Borrowers cannot be insolvent; must be excluded from § 13(3) facilities."
        if (!input.treasurySecretaryApproved) failed += "Prior approval of the Secretary of the Treasury is statutorily required."
        if (!input.sufficientTaxpayerCollateral) failed += "Collateral quality must protect taxpayers from losses."
        if (!input.congressionalDisclosurePlan) failed += "Mandatory reporting to Congress (terms, borrowers, collateral) must be scheduled."

        val notesReq = parseMoney(input.notesRequestedUsd)
        val collat = parseMoney(input.eligibleCollateralUsd)
        val coveragePct = if (notesReq > 0.0) (collat / notesReq) * 100.0 else if (collat > 0.0) 100.0 else 0.0
        val sufficient412 = collat >= notesReq && notesReq >= 0.0
        val delta = collat - notesReq

        return Section133Evaluation(
            all133ConditionsMet = failed.isEmpty(),
            failed133Items = failed,
            notesRequestedUsd = notesReq,
            eligibleCollateralUsd = collat,
            collateralCoveragePct = coveragePct,
            collateralSufficient412 = sufficient412,
            collateralDeltaUsd = delta,
        )
    }

    suspend fun fetchOfficialRssFeed(
        feedType: FedRssFeedType,
        transport: UccHttpTransport = OkHttpUccHttpTransport(),
    ): FedRssFetchResult {
        val timestamp = nowUtcIso()
        val response = try {
            transport.get(
                url = feedType.feedUrl,
                headers = mapOf(
                    "Accept" to "application/rss+xml, application/xml, text/xml",
                    "User-Agent" to OfficialChannelConnectorEngine.SEC_USER_AGENT,
                ),
            )
        } catch (t: Throwable) {
            return FedRssFetchResult(
                success = false,
                feedType = feedType,
                requestUrl = feedType.feedUrl,
                httpStatusCode = 0,
                checkedAtUtc = timestamp,
                summary = "Network error fetching ${feedType.label}.",
                errorMessage = t.message ?: t::class.java.simpleName,
            )
        }

        if (response.statusCode !in 200..299) {
            return FedRssFetchResult(
                success = false,
                feedType = feedType,
                requestUrl = feedType.feedUrl,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "HTTP ${response.statusCode} from ${feedType.label}.",
                errorMessage = response.body.take(160).replace("\n", " ").ifBlank { "No body returned" },
            )
        }

        val parsed = parseRssItems(response.body)
        return FedRssFetchResult(
            success = true,
            feedType = feedType,
            requestUrl = feedType.feedUrl,
            httpStatusCode = response.statusCode,
            checkedAtUtc = timestamp,
            items = parsed,
            summary = "Live HTTP ${response.statusCode} · ${parsed.size} release(s) from federalreserve.gov.",
        )
    }

    internal fun parseRssItems(xml: String, maxItems: Int = 8): List<FedRssItem> {
        val itemRegex = Regex("<item\\b[^>]*>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return itemRegex.findAll(xml).take(maxItems).map { match ->
            val block = match.groupValues[1]
            FedRssItem(
                title = decodeXml(extractXmlTag(block, "title")).ifBlank { "Untitled Release" },
                pubDate = decodeXml(extractXmlTag(block, "pubDate")).ifBlank { "Date unavailable" },
                link = decodeXml(extractXmlTag(block, "link")),
                description = decodeXml(extractXmlTag(block, "description"))
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim(),
            )
        }.toList()
    }

    private fun decodeXml(raw: String): String = raw
        .removePrefix("<![CDATA[")
        .removeSuffix("]]>")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .trim()

    private fun parseMoney(raw: String): Double =
        raw.replace(",", "").replace("$", "").trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
