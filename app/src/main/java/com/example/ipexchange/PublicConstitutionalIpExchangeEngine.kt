package com.example.ipexchange

import android.content.Context
import com.example.BuildConfig
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

private const val PREFS_NAME = "anika_public_ip_exchange_v1"
private const val KEY_LISTINGS = "public_ip_listings_json"
private const val KEY_SETTLEMENTS = "public_ip_settlements_json"
private const val KEY_SKILL_RECEIPTS = "public_ip_skill_receipts_json"

const val PUBLIC_IP_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class IpRightCategory(
    val label: String,
    val constitutionalClause: String,
    val federalStatute: String,
    val uccClassification: String,
    val recordationOffice: String,
    val termRuleSummary: String,
) {
    COPYRIGHT_WORK(
        label = "Copyrighted Work (Audio, Film, Code, Art)",
        constitutionalClause = "U.S. Const. art. I, § 8, cl. 8",
        federalStatute = "17 U.S.C. §§ 102, 106, 204, 205, 302",
        uccClassification = "General Intangible (UCC § 9-102(a)(42)) + USCO Preemption",
        recordationOffice = "U.S. Copyright Office (copyright.gov)",
        termRuleSummary = "Individual author: Life + 70 years; Work made for hire: shorter of 95 yrs from publication or 120 yrs from creation.",
    ),
    PATENT_INVENTION(
        label = "Utility / Design Patent",
        constitutionalClause = "U.S. Const. art. I, § 8, cl. 8",
        federalStatute = "35 U.S.C. §§ 101, 154, 261",
        uccClassification = "General Intangible (UCC § 9-310) + USPTO 3-Month Notice",
        recordationOffice = "USPTO Assignment Center (assignmentcenter.uspto.gov)",
        termRuleSummary = "Utility patent: 20 years from earliest effective filing date (subject to maintenance fees); Design: 15 years from grant.",
    ),
    TRADEMARK_BRAND(
        label = "Trademark / Service Mark",
        constitutionalClause = "U.S. Const. art. I, § 8, cl. 3 (Commerce Clause)",
        federalStatute = "15 U.S.C. §§ 1051, 1060 (Lanham Act)",
        uccClassification = "General Intangible (UCC § 9-310) + Goodwill Assignment Rule",
        recordationOffice = "USPTO Trademark Status & Document Retrieval (tsdr.uspto.gov)",
        termRuleSummary = "Indefinite duration while continuously used in commerce and renewed every 10 years (§§ 8 & 9 filings).",
    ),
    TRADE_SECRET(
        label = "Trade Secret / Proprietary Process",
        constitutionalClause = "U.S. Const. amends. V & XIV (Property & Due Process)",
        federalStatute = "18 U.S.C. §§ 1833(b), 1836 (Defend Trade Secrets Act)",
        uccClassification = "General Intangible (UCC § 9-102) + Secrecy Covenants",
        recordationOffice = "No public registration (protected via NDA & access controls)",
        termRuleSummary = "Indefinite while reasonable secrecy measures are maintained and information retains independent economic value.",
    ),
    CONTROLLABLE_ELECTRONIC_IP(
        label = "Digital IP Record (2022 UCC Art. 12 CER)",
        constitutionalClause = "U.S. Const. art. I, § 8, cls. 3 & 8",
        federalStatute = "17 U.S.C. § 204 (underlying work) + State UCC Art. 12",
        uccClassification = "Controllable Electronic Record (UCC §§ 12-104, 12-105)",
        recordationOffice = "Electronic Control Registry + USCO/USPTO as applicable",
        termRuleSummary = "Control transfers take-free priority under § 12-104(e); underlying copyright/patent term remains governed by federal law.",
    ),
}

enum class IpExchangeDealType(
    val label: String,
    val statuteRule: String,
    val requiresSignedWriting: Boolean,
) {
    NON_EXCLUSIVE_LICENSE(
        label = "Public Non-Exclusive License",
        statuteRule = "UCC § 9-408 / Contract Law",
        requiresSignedWriting = false,
    ),
    EXCLUSIVE_LICENSE(
        label = "Exclusive Territory License",
        statuteRule = "17 U.S.C. § 204(a) (writing required for copyright)",
        requiresSignedWriting = true,
    ),
    FULL_ASSIGNMENT(
        label = "Full IP Rights Assignment",
        statuteRule = "17 U.S.C. § 204 / 35 U.S.C. § 261 / 15 U.S.C. § 1060",
        requiresSignedWriting = true,
    ),
    ROYALTY_STREAM_SHARE(
        label = "Royalty Receivable Share",
        statuteRule = "UCC § 9-406 / § 9-102(a)(61) Payment Intangible",
        requiresSignedWriting = true,
    ),
    CROSS_LICENSE_SWAP(
        label = "Bilateral IP Cross-License Swap",
        statuteRule = "UCC Article 2/9 Analogy + Mutual Consideration",
        requiresSignedWriting = true,
    ),
}

data class IpClearanceInput(
    val assetTitle: String,
    val category: IpRightCategory,
    val dealType: IpExchangeDealType,
    val originOrFilingYear: Int,
    val isWorkMadeForHire: Boolean,
    val hasSignedWriting: Boolean,
    val includesGoodwillForTrademark: Boolean,
    val hasFederalRecordation: Boolean,
    val hasUcc1Filing: Boolean,
    val includesDtsaImmunityNotice: Boolean,
    val hasExclusiveElectronicControl: Boolean,
)

data class IpComplianceCheck(
    val ruleName: String,
    val citation: String,
    val passed: Boolean,
    val guidance: String,
)

data class IpClearanceReport(
    val reportId: String,
    val assetTitle: String,
    val category: IpRightCategory,
    val dealType: IpExchangeDealType,
    val estimatedExpirationYear: String,
    val publicReadyScore: Int,
    val overallCompliant: Boolean,
    val checks: List<IpComplianceCheck>,
    val summary: String,
    val generatedAtUtc: String,
    val sha256: String,
)

data class PublicIpListing(
    val listingId: String,
    val title: String,
    val ownerName: String,
    val category: IpRightCategory,
    val dealType: IpExchangeDealType,
    val jurisdiction: String,
    val askingPriceUsd: Double,
    val royaltyRatePct: Double,
    val clearingFeeBps: Int,
    val registrationRef: String,
    val status: String, // OPEN, SETTLED
    val listedAtUtc: String,
    val listingSha256: String,
)

data class IpExchangeSettlement(
    val settlementId: String,
    val listingId: String,
    val assetTitle: String,
    val sellerName: String,
    val buyerName: String,
    val dealType: IpExchangeDealType,
    val grossPriceUsd: Double,
    val clearingFeeUsd: Double,
    val netToSellerUsd: Double,
    val governingAuthority: String,
    val settledAtUtc: String,
    val prevHash: String,
    val settlementSha256: String,
)

data class IpSettlementChainStatus(
    val totalRecords: Int,
    val isIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val message: String,
)

enum class PublicSkillDomain(val label: String) {
    CONSTITUTIONAL_IP("Constitutional IP"),
    FAIR_USE("Fair Use & 1st Amend."),
    UCC_EXCHANGE("UCC Exchange"),
    RIGHTS_TRANSFER("Transfers & Goodwill"),
    TRADE_SECRETS("Trade Secrets"),
}

data class PublicConstitutionalSkill(
    val skillId: String,
    val code: String,
    val name: String,
    val domain: PublicSkillDomain,
    val citation: String,
    val description: String,
    val defaultInput: String,
    val inputHint: String,
    val publicAccessBadge: String = "PUBLIC / OPEN",
)

data class PublicSkillReceipt(
    val receiptId: String,
    val skillId: String,
    val skillCode: String,
    val skillName: String,
    val inputSummary: String,
    val outputText: String,
    val citation: String,
    val executedAtUtc: String,
    val sha256: String,
)

data class OfficialPlatformWebsiteBundle(
    val siteTitle: String,
    val androidPackageId: String,
    val androidVersionLabel: String,
    val indexHtml: String,
    val skillsCatalogJson: String,
    val exchangeCatalogJson: String,
    val sitemapXml: String,
    val robotsTxt: String,
    val manifestSha256: String,
    val generatedAtUtc: String,
)

object PublicConstitutionalIpExchangeEngine {

    const val NOTICE =
        "Public Constitutional & UCC IP Exchange Platform built directly from the ANIKA Android build. " +
            "References U.S. Constitution art. I § 8 cls. 3 & 8, amends. I, V & XIV, Federal IP statutes (15, 17, 18, 35 U.S.C.), " +
            "and Uniform Commercial Code Articles 2, 3, 9 & 12. Informational software tools only — not legal advice."

    const val DEFAULT_CLEARING_FEE_BPS = 150 // 1.50%
    const val OFFICIAL_PUBLIC_DOMAIN = "https://anika-inc.github.io/public-ip-exchange"
    const val GITHUB_SOURCE_URL = "https://github.com/leonardggarcia47-cell/Anika-inc"

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val publicSkills: List<PublicConstitutionalSkill> = listOf(
        PublicConstitutionalSkill(
            skillId = "pub_ip_term",
            code = "IP-CONST-01",
            name = "IP Clause Term & Public Domain Calculator",
            domain = PublicSkillDomain.CONSTITUTIONAL_IP,
            citation = "U.S. Const. art. I, § 8, cl. 8 · 17 U.S.C. § 302 · 35 U.S.C. § 154",
            description = "Computes statutory expiration windows for Copyrights (Work-for-Hire vs. Individual) and Patents, identifying Public Domain eligibility.",
            defaultInput = "COPYRIGHT_WFH|2026",
            inputHint = "TYPE|YEAR (e.g. COPYRIGHT_WFH|2026, PATENT_UTILITY|2020, PATENT_DESIGN|2024)",
        ),
        PublicConstitutionalSkill(
            skillId = "pub_fair_use",
            code = "IP-FAIR-02",
            name = "First Amendment & Fair Use 4-Factor Screener",
            domain = PublicSkillDomain.FAIR_USE,
            citation = "U.S. Const. amend. I · 17 U.S.C. § 107",
            description = "Screens transformative purpose, factual nature, portion used, and market impact for public educational or commentary reuse.",
            defaultInput = "transformative|factual|small_excerpt|no_market_harm",
            inputHint = "purpose|nature|amount|market (e.g. transformative|factual|small_excerpt|no_market_harm)",
        ),
        PublicConstitutionalSkill(
            skillId = "pub_ucc9_ip",
            code = "IP-UCC9-03",
            name = "UCC § 9-310 / § 9-408 Perfection & Override Check",
            domain = PublicSkillDomain.UCC_EXCHANGE,
            citation = "UCC §§ 9-102, 9-310, 9-406, 9-408 · 17 U.S.C. § 205",
            description = "Determines whether state UCC-1 filing suffices or federal USCO/USPTO recordation is required to protect against preemption or bona fide purchasers.",
            defaultInput = "REGISTERED_COPYRIGHT",
            inputHint = "REGISTERED_COPYRIGHT, UNREGISTERED_COPYRIGHT, PATENT, TRADEMARK, ROYALTY_RECEIVABLE",
        ),
        PublicConstitutionalSkill(
            skillId = "pub_transfer_check",
            code = "IP-TRNS-04",
            name = "Statutory Transfer & Goodwill Validity Verifier",
            domain = PublicSkillDomain.RIGHTS_TRANSFER,
            citation = "17 U.S.C. § 204(a) · 15 U.S.C. § 1060 · 35 U.S.C. § 261",
            description = "Verifies written instrument requirements, Lanham Act goodwill conveyance rules, and 3-month USPTO assignment notice timelines.",
            defaultInput = "TRADEMARK|signed=true|goodwill=true",
            inputHint = "TYPE|signed=true|goodwill=true (COPYRIGHT, PATENT, or TRADEMARK)",
        ),
        PublicConstitutionalSkill(
            skillId = "pub_royalty_parity",
            code = "IP-EXCH-05",
            name = "Public Exchange Fee & Cross-License Parity Tool",
            domain = PublicSkillDomain.UCC_EXCHANGE,
            citation = "UCC §§ 2-305, 9-109 · Mutual Consideration",
            description = "Calculates net seller proceeds, clearing fee (bps), and cross-license parity balancing boot between two IP valuations.",
            defaultInput = "250000|180000|150",
            inputHint = "ASSET_A_USD|ASSET_B_USD|FEE_BPS (e.g. 250000|180000|150)",
        ),
        PublicConstitutionalSkill(
            skillId = "pub_dtsa_notice",
            code = "IP-DTSA-06",
            name = "DTSA Secrecy & Whistleblower Immunity Notice",
            domain = PublicSkillDomain.TRADE_SECRETS,
            citation = "18 U.S.C. §§ 1833(b), 1836 (Defend Trade Secrets Act)",
            description = "Generates the federally mandated 18 U.S.C. § 1833(b) immunity disclosure clause required in NDAs/contractor agreements to preserve exemplary damages.",
            defaultInput = "Anika Incorporated Public Partner NDA",
            inputHint = "Agreement or organization name",
        ),
    )

    fun evaluateIpClearance(input: IpClearanceInput): IpClearanceReport {
        val currentYear = LocalDate.now().year
        val safeYear = input.originOrFilingYear.coerceIn(1900, currentYear + 5)
        val checks = mutableListOf<IpComplianceCheck>()

        // 1. Written instrument requirement
        val writingPassed = !input.dealType.requiresSignedWriting || input.hasSignedWriting
        checks.add(
            IpComplianceCheck(
                ruleName = "Signed Writing Requirement",
                citation = "17 U.S.C. § 204(a) / 35 U.S.C. § 261",
                passed = writingPassed,
                guidance = if (writingPassed) {
                    "Written conveyance requirement satisfied for ${input.dealType.label}."
                } else {
                    "Obtain a signed writing (wet or ESIGN/UETA electronic signature) before transferring ${input.dealType.label}."
                },
            ),
        )

        // 2. Category-specific federal & UCC rules
        when (input.category) {
            IpRightCategory.COPYRIGHT_WORK -> {
                checks.add(
                    IpComplianceCheck(
                        ruleName = "USCO Federal Recordation",
                        citation = "17 U.S.C. § 205",
                        passed = input.hasFederalRecordation,
                        guidance = if (input.hasFederalRecordation) {
                            "Recorded with U.S. Copyright Office to defeat conflicting subsequent transfers."
                        } else {
                            "Record transfer/security interest with copyright.gov (UCC-1 alone does not defeat federal preemption)."
                        },
                    ),
                )
            }
            IpRightCategory.PATENT_INVENTION -> {
                checks.add(
                    IpComplianceCheck(
                        ruleName = "USPTO Assignment Recordation (3-Month Rule)",
                        citation = "35 U.S.C. § 261",
                        passed = input.hasFederalRecordation,
                        guidance = if (input.hasFederalRecordation) {
                            "Recorded with USPTO Assignment Center for constructive notice against bona fide purchasers."
                        } else {
                            "File assignment with USPTO within 3 months of execution to preserve priority over subsequent purchasers."
                        },
                    ),
                )
            }
            IpRightCategory.TRADEMARK_BRAND -> {
                checks.add(
                    IpComplianceCheck(
                        ruleName = "Lanham Act Goodwill Conveyance",
                        citation = "15 U.S.C. § 1060",
                        passed = input.includesGoodwillForTrademark,
                        guidance = if (input.includesGoodwillForTrademark) {
                            "Goodwill of the business symbolized by the mark is included; avoids assignment-in-gross."
                        } else {
                            "Include the associated business goodwill in trademark assignments or the transfer may be deemed invalid."
                        },
                    ),
                )
            }
            IpRightCategory.TRADE_SECRET -> {
                checks.add(
                    IpComplianceCheck(
                        ruleName = "DTSA Whistleblower Immunity Notice",
                        citation = "18 U.S.C. § 1833(b)",
                        passed = input.includesDtsaImmunityNotice,
                        guidance = if (input.includesDtsaImmunityNotice) {
                            "Preserves eligibility for exemplary damages and attorney's fees under DTSA."
                        } else {
                            "Add the 18 U.S.C. § 1833(b) notice to employee/contractor confidentiality agreements."
                        },
                    ),
                )
            }
            IpRightCategory.CONTROLLABLE_ELECTRONIC_IP -> {
                checks.add(
                    IpComplianceCheck(
                        ruleName = "UCC Article 12 Exclusive Electronic Control",
                        citation = "UCC §§ 12-104, 12-105",
                        passed = input.hasExclusiveElectronicControl,
                        guidance = if (input.hasExclusiveElectronicControl) {
                            "Exclusive power to transfer/enjoy record verified; eligible for qualifying purchaser take-free rules."
                        } else {
                            "Establish cryptographic single-control transferability to qualify under 2022 UCC Article 12."
                        },
                    ),
                )
            }
        }

        // 3. UCC Article 9 perfection check
        val uccNeeded = input.dealType == IpExchangeDealType.ROYALTY_STREAM_SHARE ||
            input.category == IpRightCategory.TRADEMARK_BRAND ||
            input.category == IpRightCategory.PATENT_INVENTION ||
            input.category == IpRightCategory.TRADE_SECRET
        val uccPassed = !uccNeeded || input.hasUcc1Filing
        checks.add(
            IpComplianceCheck(
                ruleName = "UCC Article 9 Perfection & Receivables",
                citation = "UCC §§ 9-310, 9-406, 9-408",
                passed = uccPassed,
                guidance = if (uccPassed) {
                    "Commercial notice filing posture aligned with UCC Article 9."
                } else {
                    "File a UCC-1 financing statement in the debtor's jurisdiction for payment intangibles / general intangibles."
                },
            ),
        )

        val expirationYear = when (input.category) {
            IpRightCategory.COPYRIGHT_WORK, IpRightCategory.CONTROLLABLE_ELECTRONIC_IP ->
                if (input.isWorkMadeForHire) "${safeYear + 95} (95-yr published work-for-hire)"
                else "Author's Life + 70 yrs (est. ${safeYear + 100}+)"
            IpRightCategory.PATENT_INVENTION -> "${safeYear + 20} (20-yr utility patent term from filing)"
            IpRightCategory.TRADEMARK_BRAND -> "Renewable every 10 yrs while in commercial use (next: ${safeYear + 10})"
            IpRightCategory.TRADE_SECRET -> "Indefinite while reasonable secrecy is maintained"
        }

        val passedCount = checks.count { it.passed }
        val score = ((passedCount.toDouble() / checks.size.coerceAtLeast(1)) * 100).toInt()
        val compliant = checks.all { it.passed }
        val id = "IPCLR-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val title = input.assetTitle.trim().ifBlank { "Untitled IP Asset" }
        val summary = if (compliant) {
            "Public Exchange Ready: '$title' satisfies all ${checks.size} statutory Constitutional & UCC checks for ${input.dealType.label}."
        } else {
            "Action Required: '$title' passed $passedCount/${checks.size} checks. Address flagged statutory items before public listing."
        }
        val sha = sha256Hex("$id|$title|${input.category.name}|${input.dealType.name}|$score|$ts")

        return IpClearanceReport(
            reportId = id,
            assetTitle = title,
            category = input.category,
            dealType = input.dealType,
            estimatedExpirationYear = expirationYear,
            publicReadyScore = score,
            overallCompliant = compliant,
            checks = checks,
            summary = summary,
            generatedAtUtc = ts,
            sha256 = sha,
        )
    }

    fun defaultPublicListings(): List<PublicIpListing> {
        val ts = "2026-12-31T12:00:00Z"
        return listOf(
            buildListing(
                id = "PIP-2026-001",
                title = "Garcia Sounds — 432 Hz Master Stem Public Sync License",
                owner = "Anika Incorporated",
                category = IpRightCategory.COPYRIGHT_WORK,
                dealType = IpExchangeDealType.NON_EXCLUSIVE_LICENSE,
                jurisdiction = "United States (17 U.S.C. § 106)",
                askingPriceUsd = 2500.0,
                royaltyRatePct = 8.0,
                regRef = "USCO-SR-2026-PENDING",
                listedAtUtc = ts,
            ),
            buildListing(
                id = "PIP-2026-002",
                title = "Anika FinOS Constitutional & UCC Rule Schema Library",
                owner = "Anika Incorporated",
                category = IpRightCategory.CONTROLLABLE_ELECTRONIC_IP,
                dealType = IpExchangeDealType.CROSS_LICENSE_SWAP,
                jurisdiction = "U.S. Federal / State UCC Art. 12",
                askingPriceUsd = 15000.0,
                royaltyRatePct = 5.0,
                regRef = "CER-ANK-2026-002",
                listedAtUtc = ts,
            ),
            buildListing(
                id = "PIP-2026-003",
                title = "ANIKA Animated Character & Brand Kit (Regional Merch License)",
                owner = "Leonard Joseph Garcia / Anika Inc.",
                category = IpRightCategory.TRADEMARK_BRAND,
                dealType = IpExchangeDealType.EXCLUSIVE_LICENSE,
                jurisdiction = "United States (15 U.S.C. § 1060)",
                askingPriceUsd = 45000.0,
                royaltyRatePct = 10.0,
                regRef = "USPTO-CLASS-009-041",
                listedAtUtc = ts,
            ),
        )
    }

    private fun buildListing(
        id: String,
        title: String,
        owner: String,
        category: IpRightCategory,
        dealType: IpExchangeDealType,
        jurisdiction: String,
        askingPriceUsd: Double,
        royaltyRatePct: Double,
        regRef: String,
        listedAtUtc: String,
        status: String = "OPEN",
    ): PublicIpListing {
        val sha = sha256Hex("$id|$title|$owner|${category.name}|${dealType.name}|$askingPriceUsd|$status|$listedAtUtc")
        return PublicIpListing(
            listingId = id,
            title = title,
            ownerName = owner,
            category = category,
            dealType = dealType,
            jurisdiction = jurisdiction,
            askingPriceUsd = askingPriceUsd,
            royaltyRatePct = royaltyRatePct,
            clearingFeeBps = DEFAULT_CLEARING_FEE_BPS,
            registrationRef = regRef,
            status = status,
            listedAtUtc = listedAtUtc,
            listingSha256 = sha,
        )
    }

    fun loadPublicListings(context: Context): List<PublicIpListing> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LISTINGS, null) ?: return defaultPublicListings()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = runCatching { IpRightCategory.valueOf(o.getString("category")) }
                    .getOrDefault(IpRightCategory.COPYRIGHT_WORK)
                val dt = runCatching { IpExchangeDealType.valueOf(o.getString("dealType")) }
                    .getOrDefault(IpExchangeDealType.NON_EXCLUSIVE_LICENSE)
                PublicIpListing(
                    listingId = o.getString("listingId"),
                    title = o.getString("title"),
                    ownerName = o.optString("ownerName", "Anika Incorporated"),
                    category = cat,
                    dealType = dt,
                    jurisdiction = o.optString("jurisdiction", "United States"),
                    askingPriceUsd = o.optDouble("askingPriceUsd", 0.0),
                    royaltyRatePct = o.optDouble("royaltyRatePct", 0.0),
                    clearingFeeBps = o.optInt("clearingFeeBps", DEFAULT_CLEARING_FEE_BPS),
                    registrationRef = o.optString("registrationRef", ""),
                    status = o.optString("status", "OPEN"),
                    listedAtUtc = o.optString("listedAtUtc", "2026-12-31T12:00:00Z"),
                    listingSha256 = o.optString("listingSha256", ""),
                )
            }
            if (parsed.isEmpty()) defaultPublicListings() else parsed
        }.getOrDefault(defaultPublicListings())
    }

    private fun saveListings(context: Context, listings: List<PublicIpListing>) {
        val arr = JSONArray()
        listings.forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("listingId", l.listingId)
                    put("title", l.title)
                    put("ownerName", l.ownerName)
                    put("category", l.category.name)
                    put("dealType", l.dealType.name)
                    put("jurisdiction", l.jurisdiction)
                    put("askingPriceUsd", l.askingPriceUsd)
                    put("royaltyRatePct", l.royaltyRatePct)
                    put("clearingFeeBps", l.clearingFeeBps)
                    put("registrationRef", l.registrationRef)
                    put("status", l.status)
                    put("listedAtUtc", l.listedAtUtc)
                    put("listingSha256", l.listingSha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LISTINGS, arr.toString())
            .apply()
    }

    fun publishPublicListing(
        context: Context,
        title: String,
        ownerName: String,
        category: IpRightCategory,
        dealType: IpExchangeDealType,
        askingPriceUsd: Double,
        royaltyRatePct: Double,
        registrationRef: String,
    ): Pair<PublicIpListing, List<PublicIpListing>> {
        val current = loadPublicListings(context)
        val id = "PIP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safePrice = askingPriceUsd.coerceAtLeast(0.0)
        val safeRoyalty = royaltyRatePct.coerceIn(0.0, 50.0)
        val listing = buildListing(
            id = id,
            title = title.trim().ifBlank { "Public IP Listing" },
            owner = ownerName.trim().ifBlank { "Public Licensor" },
            category = category,
            dealType = dealType,
            jurisdiction = "United States (${category.constitutionalClause})",
            askingPriceUsd = safePrice,
            royaltyRatePct = safeRoyalty,
            regRef = registrationRef.trim().ifBlank { "SELF-DECLARED" },
            listedAtUtc = nowIso(),
        )
        val updated = listOf(listing) + current
        saveListings(context, updated)
        return listing to updated
    }

    fun computeSettlementHash(
        settlementId: String,
        listingId: String,
        sellerName: String,
        buyerName: String,
        dealType: IpExchangeDealType,
        grossPriceUsd: Double,
        clearingFeeUsd: Double,
        netToSellerUsd: Double,
        settledAtUtc: String,
        prevHash: String,
    ): String {
        val canonical = "$settlementId|$listingId|$sellerName|$buyerName|${dealType.name}|$grossPriceUsd|$clearingFeeUsd|$netToSellerUsd|$settledAtUtc|$prevHash"
        return sha256Hex(canonical)
    }

    fun loadSettlements(context: Context): List<IpExchangeSettlement> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SETTLEMENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val dt = runCatching { IpExchangeDealType.valueOf(o.getString("dealType")) }
                    .getOrDefault(IpExchangeDealType.NON_EXCLUSIVE_LICENSE)
                IpExchangeSettlement(
                    settlementId = o.getString("settlementId"),
                    listingId = o.getString("listingId"),
                    assetTitle = o.optString("assetTitle", ""),
                    sellerName = o.optString("sellerName", ""),
                    buyerName = o.optString("buyerName", ""),
                    dealType = dt,
                    grossPriceUsd = o.optDouble("grossPriceUsd", 0.0),
                    clearingFeeUsd = o.optDouble("clearingFeeUsd", 0.0),
                    netToSellerUsd = o.optDouble("netToSellerUsd", 0.0),
                    governingAuthority = o.optString("governingAuthority", ""),
                    settledAtUtc = o.optString("settledAtUtc", ""),
                    prevHash = o.optString("prevHash", PUBLIC_IP_GENESIS_HASH),
                    settlementSha256 = o.optString("settlementSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun executeExchangeTransfer(
        context: Context,
        listingId: String,
        buyerName: String,
    ): Pair<IpExchangeSettlement, List<IpExchangeSettlement>> {
        val listings = loadPublicListings(context)
        val target = listings.find { it.listingId == listingId }
            ?: throw IllegalArgumentException("Listing $listingId not found")

        val existing = loadSettlements(context)
        val prevHash = existing.lastOrNull()?.settlementSha256 ?: PUBLIC_IP_GENESIS_HASH
        val id = "IPSET-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safeBuyer = buyerName.trim().ifBlank { "Public Counterparty" }
        val fee = (target.askingPriceUsd * target.clearingFeeBps) / 10_000.0
        val net = (target.askingPriceUsd - fee).coerceAtLeast(0.0)
        val ts = nowIso()

        val sha = computeSettlementHash(
            settlementId = id,
            listingId = target.listingId,
            sellerName = target.ownerName,
            buyerName = safeBuyer,
            dealType = target.dealType,
            grossPriceUsd = target.askingPriceUsd,
            clearingFeeUsd = fee,
            netToSellerUsd = net,
            settledAtUtc = ts,
            prevHash = prevHash,
        )

        val settlement = IpExchangeSettlement(
            settlementId = id,
            listingId = target.listingId,
            assetTitle = target.title,
            sellerName = target.ownerName,
            buyerName = safeBuyer,
            dealType = target.dealType,
            grossPriceUsd = target.askingPriceUsd,
            clearingFeeUsd = fee,
            netToSellerUsd = net,
            governingAuthority = "${target.category.constitutionalClause} · ${target.dealType.statuteRule}",
            settledAtUtc = ts,
            prevHash = prevHash,
            settlementSha256 = sha,
        )

        val updatedSettlements = existing + settlement
        val arr = JSONArray()
        updatedSettlements.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("settlementId", s.settlementId)
                    put("listingId", s.listingId)
                    put("assetTitle", s.assetTitle)
                    put("sellerName", s.sellerName)
                    put("buyerName", s.buyerName)
                    put("dealType", s.dealType.name)
                    put("grossPriceUsd", s.grossPriceUsd)
                    put("clearingFeeUsd", s.clearingFeeUsd)
                    put("netToSellerUsd", s.netToSellerUsd)
                    put("governingAuthority", s.governingAuthority)
                    put("settledAtUtc", s.settledAtUtc)
                    put("prevHash", s.prevHash)
                    put("settlementSha256", s.settlementSha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SETTLEMENTS, arr.toString())
            .apply()

        val updatedListings = listings.map { l ->
            if (l.listingId == target.listingId) l.copy(status = "SETTLED") else l
        }
        saveListings(context, updatedListings)

        return settlement to updatedSettlements
    }

    fun verifySettlementChain(context: Context): IpSettlementChainStatus {
        val records = loadSettlements(context)
        if (records.isEmpty()) {
            return IpSettlementChainStatus(0, true, null, PUBLIC_IP_GENESIS_HASH, "No public exchange settlements yet — genesis state intact.")
        }
        var expectedPrev = PUBLIC_IP_GENESIS_HASH
        for (i in records.indices) {
            val s = records[i]
            if (s.prevHash != expectedPrev) {
                return IpSettlementChainStatus(records.size, false, i, s.settlementSha256, "Chain link mismatch at index $i.")
            }
            val computed = computeSettlementHash(
                settlementId = s.settlementId,
                listingId = s.listingId,
                sellerName = s.sellerName,
                buyerName = s.buyerName,
                dealType = s.dealType,
                grossPriceUsd = s.grossPriceUsd,
                clearingFeeUsd = s.clearingFeeUsd,
                netToSellerUsd = s.netToSellerUsd,
                settledAtUtc = s.settledAtUtc,
                prevHash = s.prevHash,
            )
            if (computed != s.settlementSha256) {
                return IpSettlementChainStatus(records.size, false, i, s.settlementSha256, "SHA-256 digest mismatch at index $i.")
            }
            expectedPrev = s.settlementSha256
        }
        return IpSettlementChainStatus(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().settlementSha256,
            message = "Verified ${records.size} public IP exchange settlement record(s) — chain intact.",
        )
    }

    fun executePublicSkill(
        context: Context,
        skillId: String,
        rawInput: String,
    ): PublicSkillReceipt {
        val skill = publicSkills.find { it.skillId == skillId } ?: publicSkills.first()
        val input = rawInput.trim().ifBlank { skill.defaultInput }
        val currentYear = LocalDate.now().year

        val output = when (skill.skillId) {
            "pub_ip_term" -> {
                val parts = input.split("|").map { it.trim() }
                val type = parts.getOrNull(0)?.uppercase(Locale.US) ?: "COPYRIGHT_WFH"
                val year = parts.getOrNull(1)?.toIntOrNull() ?: currentYear
                when (type) {
                    "PATENT_UTILITY" -> {
                        val exp = year + 20
                        "35 U.S.C. § 154: Utility patent filed $year expires ~$exp (20 yrs). Status: ${if (currentYear >= exp) "PUBLIC DOMAIN ELIGIBLE" else "${exp - currentYear} yrs remaining"}."
                    }
                    "PATENT_DESIGN" -> {
                        val exp = year + 15
                        "35 U.S.C. § 173: Design patent granted $year expires ~$exp (15 yrs). Status: ${if (currentYear >= exp) "PUBLIC DOMAIN ELIGIBLE" else "${exp - currentYear} yrs remaining"}."
                    }
                    else -> {
                        val exp = year + 95
                        "17 U.S.C. § 302(c): Work-for-hire published $year expires $exp (95 yrs; or 120 yrs from creation). Status: ${if (currentYear >= exp) "PUBLIC DOMAIN" else "${exp - currentYear} yrs remaining"}."
                    }
                }
            }
            "pub_fair_use" -> {
                val lower = input.lowercase(Locale.US)
                var score = 0
                if (lower.contains("transformative") || lower.contains("education") || lower.contains("criticism") || lower.contains("commentary")) score += 25
                if (lower.contains("factual") || lower.contains("news") || lower.contains("published")) score += 25
                if (lower.contains("small") || lower.contains("excerpt") || lower.contains("minimal")) score += 25
                if (lower.contains("no_market_harm") || lower.contains("noncommercial")) score += 25
                val band = when {
                    score >= 75 -> "FAVORABLE INDICATION (Consult counsel for fact-specific review)"
                    score >= 50 -> "MODERATE / MIXED FACTORS"
                    else -> "HIGH RISK — LICENSE RECOMMENDED"
                }
                "17 U.S.C. § 107 Four-Factor Screening Score: $score/100 — $band. Factors checked: purpose, nature, amount, market effect."
            }
            "pub_ucc9_ip" -> {
                when (input.uppercase(Locale.US)) {
                    "REGISTERED_COPYRIGHT" -> "DUAL RULE: Federal recordation at U.S. Copyright Office (17 U.S.C. § 205) is essential for the copyright; file UCC-1 for royalty receivables (§ 9-310)."
                    "PATENT" -> "DUAL PERFECTION: State UCC-1 protects against lien creditors (§ 9-310); USPTO filing within 3 months protects against bona fide purchasers (35 U.S.C. § 261)."
                    "TRADEMARK" -> "UCC-1 legally perfects security interests under the Lanham Act; USPTO recordation recommended as notice best practice (15 U.S.C. § 1060)."
                    "ROYALTY_RECEIVABLE" -> "UCC § 9-406 / § 9-408: Payment intangibles perfected by state UCC-1; anti-assignment clauses are generally ineffective to block creation of receivables liens."
                    else -> "State UCC-1 financing statement (UCC § 9-310) covers general intangibles; prompt federal copyright/patent registration recommended for full statutory remedies."
                }
            }
            "pub_transfer_check" -> {
                val lower = input.lowercase(Locale.US)
                val signed = lower.contains("signed=true")
                val goodwill = lower.contains("goodwill=true")
                when {
                    lower.startsWith("trademark") ->
                        if (signed && goodwill) "VALID FORM (15 U.S.C. § 1060): Signed writing + goodwill included. Record with USPTO."
                        else "DEFICIENT (15 U.S.C. § 1060): Trademark assignment requires a signed writing AND transfer of associated goodwill."
                    lower.startsWith("patent") ->
                        if (signed) "VALID FORM (35 U.S.C. § 261): Written assignment ready. Record at USPTO within 3 months."
                        else "DEFICIENT (35 U.S.C. § 261): Patent assignments must be in writing."
                    else ->
                        if (signed) "VALID FORM (17 U.S.C. § 204(a)): Signed written copyright transfer ready. Record at copyright.gov."
                        else "DEFICIENT (17 U.S.C. § 204(a)): Exclusive licenses and copyright assignments require a signed writing."
                }
            }
            "pub_royalty_parity" -> {
                val parts = input.split("|").map { it.trim() }
                val a = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                val b = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                val bps = (parts.getOrNull(2)?.toIntOrNull() ?: DEFAULT_CLEARING_FEE_BPS).coerceIn(0, 1000)
                val diff = kotlin.math.abs(a - b)
                val feeA = (a * bps) / 10_000.0
                val netA = (a - feeA).coerceAtLeast(0.0)
                val payer = if (a > b) "Party B pays boot" else if (b > a) "Party A pays boot" else "Even parity"
                String.format(
                    Locale.US,
                    "Asset A: $%,.2f (fee @ %d bps: $%,.2f, net: $%,.2f) | Asset B: $%,.2f | Balancing Boot: $%,.2f (%s).",
                    a, bps, feeA, netA, b, diff, payer,
                )
            }
            else -> {
                "18 U.S.C. § 1833(b) Immunity Notice for [$input]: An individual shall not be held criminally or civilly liable under any Federal or State trade secret law for the disclosure of a trade secret made in confidence to a government official or attorney solely to report or investigate a suspected violation of law, or in a sealed court filing."
            }
        }

        val receiptId = "SKR-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val sha = sha256Hex("$receiptId|${skill.skillId}|$input|$output|$ts")
        val receipt = PublicSkillReceipt(
            receiptId = receiptId,
            skillId = skill.skillId,
            skillCode = skill.code,
            skillName = skill.name,
            inputSummary = input.take(120),
            outputText = output,
            citation = skill.citation,
            executedAtUtc = ts,
            sha256 = sha,
        )

        val updated = (listOf(receipt) + loadSkillReceipts(context)).take(30)
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("receiptId", r.receiptId)
                    put("skillId", r.skillId)
                    put("skillCode", r.skillCode)
                    put("skillName", r.skillName)
                    put("inputSummary", r.inputSummary)
                    put("outputText", r.outputText)
                    put("citation", r.citation)
                    put("executedAtUtc", r.executedAtUtc)
                    put("sha256", r.sha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKILL_RECEIPTS, arr.toString())
            .apply()

        return receipt
    }

    fun loadSkillReceipts(context: Context): List<PublicSkillReceipt> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SKILL_RECEIPTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublicSkillReceipt(
                    receiptId = o.getString("receiptId"),
                    skillId = o.optString("skillId", ""),
                    skillCode = o.optString("skillCode", ""),
                    skillName = o.optString("skillName", ""),
                    inputSummary = o.optString("inputSummary", ""),
                    outputText = o.optString("outputText", ""),
                    citation = o.optString("citation", ""),
                    executedAtUtc = o.optString("executedAtUtc", ""),
                    sha256 = o.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun buildOfficialPlatformWebsite(context: Context): OfficialPlatformWebsiteBundle {
        val listings = loadPublicListings(context)
        val settlements = loadSettlements(context)
        val ts = nowIso()
        val pkgId = BuildConfig.APPLICATION_ID
        val versionLabel = "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"

        val skillsJson = JSONObject().apply {
            put("platform", "ANIKA Public Constitutional & UCC IP Exchange")
            put("androidApplicationId", pkgId)
            put("androidVersion", versionLabel)
            put("generatedAtUtc", ts)
            put("publicSkillsCount", publicSkills.size)
            put(
                "skills",
                JSONArray().apply {
                    publicSkills.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.skillId)
                                put("code", s.code)
                                put("name", s.name)
                                put("domain", s.domain.label)
                                put("citation", s.citation)
                                put("description", s.description)
                                put("defaultInput", s.defaultInput)
                                put("access", s.publicAccessBadge)
                            },
                        )
                    }
                },
            )
        }.toString(2)

        val exchangeJson = JSONObject().apply {
            put("platform", "ANIKA Public IP Exchange Order Book")
            put("androidApplicationId", pkgId)
            put("generatedAtUtc", ts)
            put("openListingsCount", listings.count { it.status == "OPEN" })
            put("settlementsCount", settlements.size)
            put(
                "listings",
                JSONArray().apply {
                    listings.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("listingId", l.listingId)
                                put("title", l.title)
                                put("owner", l.ownerName)
                                put("category", l.category.label)
                                put("dealType", l.dealType.label)
                                put("constitutionalClause", l.category.constitutionalClause)
                                put("federalStatute", l.category.federalStatute)
                                put("askingPriceUsd", l.askingPriceUsd)
                                put("royaltyRatePct", l.royaltyRatePct)
                                put("clearingFeeBps", l.clearingFeeBps)
                                put("status", l.status)
                                put("sha256", l.listingSha256)
                            },
                        )
                    }
                },
            )
        }.toString(2)

        val skillRowsHtml = publicSkills.joinToString("\n") { s ->
            """<tr><td><code>${escapeHtml(s.code)}</code></td><td><strong>${escapeHtml(s.name)}</strong><br><small>${escapeHtml(s.description)}</small></td><td>${escapeHtml(s.citation)}</td><td><span class="pill">${escapeHtml(s.publicAccessBadge)}</span></td></tr>"""
        }

        val listingRowsHtml = listings.joinToString("\n") { l ->
            """<tr><td><code>${escapeHtml(l.listingId)}</code></td><td><strong>${escapeHtml(l.title)}</strong><br><small>${escapeHtml(l.category.label)} · ${escapeHtml(l.ownerName)}</small></td><td>${escapeHtml(l.dealType.label)}</td><td>${String.format(Locale.US, "$%,.2f", l.askingPriceUsd)}<br><small>${l.royaltyRatePct}% royalty</small></td><td><span class="pill ${if (l.status == "OPEN") "open" else "done"}">${escapeHtml(l.status)}</span></td></tr>"""
        }

        val indexHtml = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Anika Incorporated — Public Constitutional &amp; UCC IP Exchange Platform</title>
  <meta name="description" content="Official public IP clearance tools, exchange order book, and executable Constitutional &amp; UCC skills generated from the ANIKA Android build.">
  <style>
    :root { --bg: #080d16; --card: #111927; --border: #1e2d44; --text: #eef3fb; --muted: #9ab0c9; --accent: #34d399; --cyan: #38bdf8; }
    * { box-sizing: border-box; }
    body { margin: 0; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; background: var(--bg); color: var(--text); line-height: 1.55; }
    header { background: linear-gradient(135deg, #0b1628, #0d2b2b); border-bottom: 1px solid var(--border); padding: 48px 24px; }
    .wrap { max-width: 1080px; margin: 0 auto; padding: 0 20px; }
    h1 { margin: 0 0 10px; font-size: clamp(1.7rem, 3.2vw, 2.5rem); color: var(--text); }
    h2 { margin: 32px 0 12px; font-size: 1.35rem; color: var(--cyan); border-bottom: 1px solid var(--border); padding-bottom: 8px; }
    p.lead { color: var(--muted); max-width: 780px; margin: 0 0 18px; }
    .meta { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 16px; }
    .badge { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 12px; font-weight: 600; background: rgba(56,189,248,.14); color: var(--cyan); border: 1px solid rgba(56,189,248,.35); }
    .badge.green { background: rgba(52,211,153,.14); color: var(--accent); border-color: rgba(52,211,153,.35); }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 14px; margin: 20px 0; }
    .card { background: var(--card); border: 1px solid var(--border); border-radius: 12px; padding: 16px; }
    .card h3 { margin: 0 0 6px; font-size: 1rem; color: var(--accent); }
    .card p { margin: 0; font-size: 0.9rem; color: var(--muted); }
    table { width: 100%; border-collapse: collapse; background: var(--card); border: 1px solid var(--border); border-radius: 12px; overflow: hidden; margin-bottom: 24px; }
    th, td { padding: 12px; text-align: left; border-bottom: 1px solid var(--border); font-size: 0.9rem; vertical-align: top; }
    th { background: #152236; color: var(--text); font-weight: 600; }
    code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 0.85em; color: var(--cyan); }
    .pill { display: inline-block; padding: 2px 8px; border-radius: 6px; font-size: 11px; font-weight: 700; background: rgba(56,189,248,.15); color: var(--cyan); }
    .pill.open { background: rgba(52,211,153,.15); color: var(--accent); }
    .pill.done { background: rgba(154,176,201,.15); color: var(--muted); }
    .notice { background: #0f1b2d; border-left: 4px solid var(--accent); padding: 14px 16px; border-radius: 6px; color: var(--muted); font-size: 0.88rem; margin: 24px 0; }
    footer { border-top: 1px solid var(--border); padding: 28px 0 44px; color: var(--muted); font-size: 0.85rem; }
    a { color: var(--cyan); text-decoration: none; }
    a:hover { text-decoration: underline; }
    @media (max-width: 720px) { table, thead, tbody, tr, th, td { display: block; } th { display: none; } td { border-bottom: 1px solid var(--border); } }
  </style>
</head>
<body>
  <header>
    <div class="wrap">
      <span class="badge green">PUBLIC PLATFORM · GENERATED FROM ANDROID BUILD</span>
      <h1>Anika Incorporated — Official IP, Exchange &amp; Constitutional Skills Platform</h1>
      <p class="lead">Open-access intellectual property clearance references, commercial exchange order book, and statutory skills aligned with the U.S. Constitution, federal IP statutes (Titles 15, 17, 18, and 35 U.S.C.), and Uniform Commercial Code Articles 2, 3, 9, and 12.</p>
      <div class="meta">
        <span class="badge">Android App ID: ${escapeHtml(pkgId)}</span>
        <span class="badge">Version: ${escapeHtml(versionLabel)}</span>
        <span class="badge green">${publicSkills.size} Public Skills</span>
        <span class="badge">${listings.size} Exchange Listings</span>
        <span class="badge">Zero-JS Static HTML5</span>
      </div>
    </div>
  </header>
  <main class="wrap">
    <div class="notice">${escapeHtml(NOTICE)}</div>

    <h2>Constitutional &amp; Statutory Pillars</h2>
    <div class="grid">
      <div class="card"><h3>U.S. Const. art. I, § 8, cl. 8</h3><p>IP Clause securing exclusive rights for limited times to authors and inventors (17 &amp; 35 U.S.C.).</p></div>
      <div class="card"><h3>U.S. Const. art. I, § 8, cl. 3</h3><p>Commerce Clause governing interstate trademark protection and commercial exchange (15 U.S.C. § 1060).</p></div>
      <div class="card"><h3>U.S. Const. amends. I, V &amp; XIV</h3><p>Fair use protection (17 U.S.C. § 107), due process, and property safeguards for IP holders.</p></div>
      <div class="card"><h3>UCC Articles 2, 3, 9 &amp; 12</h3><p>Commercial licensing, negotiable instruments, general/payment intangibles perfection, and electronic control records.</p></div>
    </div>

    <h2>Public Constitutional &amp; UCC Skills Catalog</h2>
    <table>
      <thead><tr><th>Code</th><th>Skill &amp; Scope</th><th>Statutory Citation</th><th>Access</th></tr></thead>
      <tbody>
        $skillRowsHtml
      </tbody>
    </table>

    <h2>Public IP Exchange Order Book</h2>
    <table>
      <thead><tr><th>ID</th><th>Asset &amp; Owner</th><th>Deal Type</th><th>Terms</th><th>Status</th></tr></thead>
      <tbody>
        $listingRowsHtml
      </tbody>
    </table>

    <h2>Official Public References &amp; Deployment</h2>
    <div class="grid">
      <div class="card"><h3>U.S. Copyright Office</h3><p><a href="https://www.copyright.gov/" rel="noopener">copyright.gov</a> — Registration &amp; § 205 recordation.</p></div>
      <div class="card"><h3>USPTO Assignment Center</h3><p><a href="https://assignmentcenter.uspto.gov/" rel="noopener">assignmentcenter.uspto.gov</a> — Patent &amp; trademark transfers.</p></div>
      <div class="card"><h3>Cornell LII — U.S. Constitution &amp; UCC</h3><p><a href="https://www.law.cornell.edu/ucc" rel="noopener">law.cornell.edu/ucc</a> — Public statutory texts.</p></div>
      <div class="card"><h3>Source Repository</h3><p><a href="${escapeHtml(GITHUB_SOURCE_URL)}" rel="noopener">github.com/leonardggarcia47-cell/Anika-inc</a> — Static hosting via GitHub Pages or Firebase Hosting.</p></div>
    </div>
  </main>
  <footer>
    <div class="wrap">
      Generated UTC: ${escapeHtml(ts)} · Settlements Logged: ${settlements.size} · Independent Private Platform — Anika Incorporated. Not a government agency and not legal advice.
    </div>
  </footer>
</body>
</html>"""

        val sitemapXml = """<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url><loc>$OFFICIAL_PUBLIC_DOMAIN/index.html</loc><lastmod>${ts.take(10)}</lastmod><priority>1.0</priority></url>
  <url><loc>$OFFICIAL_PUBLIC_DOMAIN/skills.json</loc><lastmod>${ts.take(10)}</lastmod><priority>0.8</priority></url>
  <url><loc>$OFFICIAL_PUBLIC_DOMAIN/exchange-catalog.json</loc><lastmod>${ts.take(10)}</lastmod><priority>0.8</priority></url>
</urlset>"""

        val robotsTxt = """User-agent: *
Allow: /
Sitemap: $OFFICIAL_PUBLIC_DOMAIN/sitemap.xml
"""

        val manifestSha = sha256Hex("$indexHtml|$skillsJson|$exchangeJson|$sitemapXml|$robotsTxt")

        return OfficialPlatformWebsiteBundle(
            siteTitle = "Anika Official Public IP Exchange & Skills Platform",
            androidPackageId = pkgId,
            androidVersionLabel = versionLabel,
            indexHtml = indexHtml,
            skillsCatalogJson = skillsJson,
            exchangeCatalogJson = exchangeJson,
            sitemapXml = sitemapXml,
            robotsTxt = robotsTxt,
            manifestSha256 = manifestSha,
            generatedAtUtc = ts,
        )
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
