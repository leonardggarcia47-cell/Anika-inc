package com.example.ucc

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class PlatformTab(val label: String, val tag: String) {
    COMMAND("Command", "plat_tab_command"),
    SEARCH("Global Search", "plat_tab_search"),
    LAW_LIBRARY("Law Library", "plat_tab_laws"),
    EXPORT("Export", "plat_tab_export"),
}

enum class PlatformSearchDomain(val label: String, val tag: String) {
    ALL("All", "plat_dom_all"),
    CHANNELS_APIS("Channels & APIs", "plat_dom_channels"),
    CONSTITUTION_FED("Constitution & Fed", "plat_dom_fed"),
    BANKING("Banking & CMPs", "plat_dom_bank"),
    CHILD_PROTECTION("Child Protection", "plat_dom_child"),
    REPORTING("Reporting Hotlines", "plat_dom_report"),
}

data class PlatformModuleDescriptor(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val route: String,
    val statutesSummary: String,
    val apiCountLabel: String,
)

data class PlatformSearchHit(
    val id: String,
    val domain: PlatformSearchDomain,
    val title: String,
    val subtitle: String,
    val detail: String,
    val targetRoute: String?,
    val externalUrl: String? = null,
)

data class StatutoryCorpusEntry(
    val id: String,
    val domain: String,
    val title: String,
    val citation: String,
    val enforcementAgency: String,
    val summary: String,
    val targetRoute: String,
)

data class AnchorPulseResult(
    val pillar: String,
    val endpointLabel: String,
    val endpointUrl: String,
    val healthy: Boolean,
    val httpStatusCode: Int,
    val latencyMs: Long,
    val note: String,
)

data class PlatformSnapshotBundle(
    val jsonManifest: String,
    val htmlDossier: String,
    val sha256Digest: String,
    val totalIndexedRecords: Int,
    val generatedAtUtc: String,
)

object CivicOversightPlatformEngine {

    const val PLATFORM_NAME = "Anika Accountability & Compliance Platform"
    const val PLATFORM_DISCLAIMER =
        "Constitutional authority flows from the consent of the people (Preamble: \"We the People\"; Amendments I, IX, X; Art. VI). This platform equips the public to exercise that authority through live public-data audits, verifiable SHA-256 evidence records, Right to Petition filings, FOIA/APA comments, and statutory referrals to offices bound by oath to enforce federal law."

    val platformModules: List<PlatformModuleDescriptor> = listOf(
        PlatformModuleDescriptor(
            id = "mod_official_rules",
            title = "Constitutional Rules & Editor",
            subtitle = "18 constitutional rules for government officials with live rule editing, redline diffs, SHA-256 history, and conduct audits.",
            badge = "RULES EDIT",
            route = "constitutional_official_rules",
            statutesSummary = "U.S. Const. Art. VI · Arts. I–III · Amends. I, IV, V, X, XIV, XXVII",
            apiCountLabel = "Local SHA-256 Revision Chain",
        ),
        PlatformModuleDescriptor(
            id = "mod_gov_spend_regulation",
            title = "Government Spend Regulation",
            subtitle = "Live USAspending & Treasury MTS outlays, 12 spend rules + editor, Anti-Deficiency cap calculator, and GAO/IG/FOIA writer.",
            badge = "SPEND REG",
            route = "gov_spend_regulation",
            statutesSummary = "U.S. Const. Art. I, § 9, cl. 7 · 31 U.S.C. §§ 1341, 1502, 1517 · 41 U.S.C. § 3301",
            apiCountLabel = "USAspending.gov · Treasury MTS · SHA-256 Log",
        ),
        PlatformModuleDescriptor(
            id = "mod_lawyer_tools",
            title = "Lawyer Tools & Official Connections",
            subtitle = "Live CourtListener, eCFR & Federal Register search, official court/bar directory, FRCP deadlines, conflicts & legal drafter.",
            badge = "LAW / COURTS",
            route = "lawyer_tools_connections",
            statutesSummary = "U.S. Const. Art. III · 28 U.S.C. § 1331 · FRCP Rules 6, 11, 12, 37, 45 · 5 U.S.C. § 552",
            apiCountLabel = "CourtListener v4 · eCFR · FedReg",
        ),
        PlatformModuleDescriptor(
            id = "mod_constitutional_log",
            title = "Constitutional & Fed Audit Log",
            subtitle = "Real-time SHA-256 hash-chained checks against Art. I, § 8 and the Federal Reserve Act.",
            badge = "LIVE LOG",
            route = "constitutional_audit_log",
            statutesSummary = "U.S. Const. Art. I, § 8 · 12 U.S.C. §§ 225b, 391, 412 · 31 U.S.C. § 714",
            apiCountLabel = "Treasury · FRED · Fed RSS · FedReg",
        ),
        PlatformModuleDescriptor(
            id = "mod_bank_audit",
            title = "Bank Audit & Penalty Suite",
            subtitle = "Live FDIC BankFind & CFPB complaint audits, charter routing, 2025/2026 CMP calculator, and referral packets.",
            badge = "BANK CMP",
            route = "bank_compliance_audit",
            statutesSummary = "12 U.S.C. § 1818(i)(2) · 12 U.S.C. § 5565(c) · 31 U.S.C. § 5321",
            apiCountLabel = "FDIC BankFind · CFPB API",
        ),
        PlatformModuleDescriptor(
            id = "mod_child_protection",
            title = "Child Protection & Federal Awards",
            subtitle = "USAspending.gov funding screening, $700K FAR 52.222-50/56 flags, FLSA CMP calculator, and urgent reporting.",
            badge = "FAR / TVPA",
            route = "child_protection_compliance",
            statutesSummary = "FAR 52.222-50 · 22 U.S.C. § 7104 · 29 U.S.C. § 212 · 19 U.S.C. § 1307",
            apiCountLabel = "USAspending.gov POST API",
        ),
        PlatformModuleDescriptor(
            id = "mod_official_website",
            title = "Official Website & Connection Hub",
            subtitle = "Static HTML5 website builder, 30+ verified channels, live multi-API diagnostics, and free hosting kit.",
            badge = "WEB HUB",
            route = "official_website_hub",
            statutesSummary = "Public transparency index · Zero-JS static publishing spec",
            apiCountLabel = "12+ Zero-Key Public APIs",
        ),
        PlatformModuleDescriptor(
            id = "mod_ucc_registry",
            title = "UCC & Corporate Registry Search",
            subtitle = "State UCC filings, corporate charters, GLEIF LEI, SEC EDGAR, and UCC Article 9 compliance audits.",
            badge = "UCC / SOS",
            route = "ucc_corporate_registry",
            statutesSummary = "UCC Article 9 §§ 9-108, 9-307, 9-310, 9-502, 9-515 · ISO 17442",
            apiCountLabel = "CO SOS SODA · GLEIF · SEC EDGAR",
        ),
        PlatformModuleDescriptor(
            id = "mod_contract_writers",
            title = "Contract Tools & Writer Suite",
            subtitle = "10 tools where every tool writes persistent records and contract sales settle directly to your wallet.",
            badge = "10 WRITERS",
            route = "contract_writer_toolsuite",
            statutesSummary = "Base 8453 smart contracts · Room DB ledger receipts · RCW 42.56 · UCC Art. 9 · RSS 2.0",
            apiCountLabel = "Base 8453 · Room DB Ledger · Wayback",
        ),
        PlatformModuleDescriptor(
            id = "mod_ucc_connect",
            title = "UCC, Business & Legal Channels",
            subtitle = "Corporate registry connectors (GLEIF LEI, SEC EDGAR, Colorado SOS), UCC filings, and Fed oversight panels.",
            badge = "UCC / BIZ",
            route = "universal_connect_v5",
            statutesSummary = "UCC Articles 3/4/4A/9 · Securities filings · State SOS registries",
            apiCountLabel = "GLEIF · SEC EDGAR · CO SOS",
        ),
        PlatformModuleDescriptor(
            id = "mod_consumer_integrity",
            title = "Consumer Integrity & FTC § 5 Audit",
            subtitle = "Conduct checks, SHA-256 evidentiary exhibits, violation clock, and remediation controls.",
            badge = "FTC § 5",
            route = "consumer_integrity_audit",
            statutesSummary = "15 U.S.C. § 45 (FTC Act § 5) · Consumer protection disclosures",
            apiCountLabel = "Local SHA-256 Evidence Ledger",
        ),
    )

    val statutoryCorpus: List<StatutoryCorpusEntry> = listOf(
        StatutoryCorpusEntry("law_preamble_supremacy", "U.S. Constitution", "Consent of the People, Supreme Law & Oath of Office", "U.S. Const. Preamble · Art. VI, cl. 2–3", "The People / Oath-Bound Officers", "Establishes that constitutional authority derives from \"We the People,\" makes the Constitution the supreme law of the land, and binds all legislative, executive, and judicial officers by oath to support it.", "constitutional_audit_log"),
        StatutoryCorpusEntry("law_1a_9a_10a", "U.S. Constitution", "Right to Petition & Powers Reserved to the People", "U.S. Const. Amends. I, IX & X", "The People / Congress / Courts", "Protects speech, press, peaceful assembly, and petitioning the government for redress of grievances; retains unenumerated rights and reserves non-delegated powers to the States or to the people.", "official_website_hub"),
        StatutoryCorpusEntry("law_art1", "U.S. Constitution", "Borrowing, Coinage & Necessary/Proper Powers", "U.S. Const. Art. I, § 8, cl. 2, 5, 18", "U.S. Congress", "Grants Congress authority over public borrowing, coining money/regulating value, and implementing federal monetary statutes.", "constitutional_audit_log"),
        StatutoryCorpusEntry("law_appropriations_clause", "Government Spending", "Appropriations Clause & Public Statement of Accounts", "U.S. Const. Art. I, § 9, cl. 7", "Congress / Treasury / GAO / The People", "Prohibits drawing Treasury funds without enacted appropriations by law and mandates regular public statements and accounts of public expenditures.", "gov_spend_regulation"),
        StatutoryCorpusEntry("law_antideficiency_1341", "Government Spending", "Anti-Deficiency Act & Bona Fide Needs Cap", "31 U.S.C. §§ 1301, 1341, 1502, 1517", "GAO / Agency OIG / Congress", "Prohibits obligating or expending funds exceeding enacted appropriations, diverts against purpose violations, and bars Q4 year-end spending dumps.", "gov_spend_regulation"),
        StatutoryCorpusEntry("law_fra_225b", "Federal Reserve Act", "Congressional Oversight & Semi-Annual Reporting", "12 U.S.C. § 225a & § 225b", "House Financial Services / Senate Banking", "Establishes the dual mandate and semi-annual testimony obligations before Congress.", "constitutional_audit_log"),
        StatutoryCorpusEntry("law_fra_412", "Federal Reserve Act", "Federal Reserve Note Collateral Backing", "12 U.S.C. § 412", "Board of Governors / Public H.4.1", "Requires eligible collateral backing at least 100% of issued Federal Reserve notes.", "constitutional_audit_log"),
        StatutoryCorpusEntry("law_gao_714", "Federal Audit Authority", "GAO Audits of Federal Reserve Operations", "31 U.S.C. § 714", "U.S. Government Accountability Office", "Authorizes audits of Reserve Bank operations and emergency § 13(3) facilities while noting § 714(b) policy exclusions.", "constitutional_audit_log"),
        StatutoryCorpusEntry("law_fdia_1818", "Banking Enforcement", "FDIA Civil Money Penalties (Tiers 1–3)", "12 U.S.C. § 1818(i)(2)", "OCC / FDIC / Federal Reserve", "2025/2026 inflation-adjusted daily maximums: $12,567 (Tier 1), $62,829 (Tier 2), lesser of $2,513,215 or 1% assets (Tier 3).", "bank_compliance_audit"),
        StatutoryCorpusEntry("law_cfpb_5565", "Banking Consumer Law", "CFPB Civil Money Penalties & UDAAP", "12 U.S.C. §§ 5531, 5565(c)", "CFPB", "2025/2026 daily maximums: $7,217 (Tier 1), $36,083 (Tier 2), $1,443,275 (Tier 3) for consumer financial violations.", "bank_compliance_audit"),
        StatutoryCorpusEntry("law_bsa_5321", "AML & Financial Crime", "Bank Secrecy Act Penalties", "31 U.S.C. § 5321 / 31 CFR § 1010.821", "FinCEN (U.S. Treasury)", "2025/2026 caps: $1,430 single negligent, $111,308 pattern of negligence, $71,545–$286,184 willful per violation.", "bank_compliance_audit"),
        StatutoryCorpusEntry("law_far_5222250", "Child Protection & Contracts", "Combating Trafficking in Persons (Zero Tolerance)", "FAR 52.222-50 & FAR 52.222-56", "Contracting Officers / Agency IG / SDO", "Zero-tolerance bar for contractors/subcontractors; $700,000 compliance plan & certification threshold; debarment remedies.", "child_protection_compliance"),
        StatutoryCorpusEntry("law_tvpa_7104", "Child Protection & Grants", "Federal Grant & Cooperative Agreement Termination", "22 U.S.C. § 7104(g) (TVPA)", "Federal Granting Agencies / OIG", "Authorizes unilateral termination of federal grants and cooperative agreements for trafficking violations.", "child_protection_compliance"),
        StatutoryCorpusEntry("law_flsa_212", "Child Labor Enforcement", "Oppressive Child Labor & CMPs", "29 U.S.C. §§ 212, 216(e)(1)(A); 29 CFR § 579.1", "DOL Wage & Hour Division", "Bans hot goods in interstate commerce; 2025/2026 caps: $16,035 standard, $72,876 injury/death, $145,752 willful/repeated.", "child_protection_compliance"),
        StatutoryCorpusEntry("law_tariff_307", "Imports & Supply Chain", "Forced / Indentured Child Labor Import Ban", "19 U.S.C. § 1307 (Tariff Act § 307)", "U.S. Customs & Border Protection", "Prohibits importing merchandise made with forced or indentured child labor via Withhold Release Orders.", "child_protection_compliance"),
        StatutoryCorpusEntry("law_tvpra_crim", "Criminal & Civil Remedies", "Forced Labor, Minor Trafficking & Financial Benefit", "18 U.S.C. §§ 1589, 1591, 1595", "DOJ / FBI / HSI / Federal Courts", "Criminal penalties for forced labor and minor exploitation plus private civil liability for knowing financial beneficiaries.", "child_protection_compliance"),
        StatutoryCorpusEntry("law_foia_apa", "Transparency & Rulemaking", "FOIA Records & Federal Rulemaking Comment", "5 U.S.C. §§ 552, 553", "Agency FOIA Offices / Federal Register", "20-business-day FOIA clock and mandatory notice-and-comment rulemaking procedures.", "official_website_hub"),
        StatutoryCorpusEntry("law_judicial_practice", "Judicial & Legal Practice", "Federal Courts, FRCP Deadlines & Bar Connections", "U.S. Const. Art. III · FRCP Rules 6, 11, 12, 45 · RCW 42.56", "Federal Courts / DOJ / WSBA", "Live CourtListener opinions, eCFR regulations, deterministic FRCP/FOIA/WA deadline calculations, and official judicial filing portals.", "lawyer_tools_connections"),
        StatutoryCorpusEntry("law_ucc", "Commercial & Corporate Law", "Uniform Commercial Code & Public Registries", "UCC Arts. 3, 4, 4A, 9 · State SOS", "State Secretaries of State / GLEIF / SEC", "Governs negotiable instruments, payment finality, secured liens, legal entity verification, and corporate filings.", "universal_connect_v5"),
    )

    fun buildUnifiedSearchIndex(): List<PlatformSearchHit> = buildList {
        OfficialSiteAndConnectionHubEngine.masterChannels.forEach { ch ->
            add(
                PlatformSearchHit(
                    id = "ch_${ch.id}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = ch.name,
                    subtitle = "${ch.authorityOrOwner} · ${ch.authBadge.label}",
                    detail = ch.description,
                    targetRoute = ch.inAppRoute ?: "official_website_hub",
                    externalUrl = ch.portalUrl,
                ),
            )
        }
        TreasuryAndFedChannelsEngine.properChannelRoutes.forEach { r ->
            add(
                PlatformSearchHit(
                    id = "route_${r.id}",
                    domain = PlatformSearchDomain.CONSTITUTION_FED,
                    title = r.issueCategory,
                    subtitle = "${r.branch} · ${r.authority}",
                    detail = "${r.officialOffice} — ${r.authorizedScope}",
                    targetRoute = "constitutional_audit_log",
                    externalUrl = r.officialUrl,
                ),
            )
        }
        TreasuryAndFedChannelsEngine.fedDistrictBanks.forEach { b ->
            add(
                PlatformSearchHit(
                    id = "dist_${b.districtNumber}",
                    domain = PlatformSearchDomain.CONSTITUTION_FED,
                    title = "District ${b.districtNumber}: ${b.legalName}",
                    subtitle = "${b.city} · States: ${b.statesCovered.joinToString(", ")}",
                    detail = b.statutoryNote,
                    targetRoute = "universal_connect_v5",
                    externalUrl = b.officialUrl,
                ),
            )
        }
        BankComplianceAuditEngine.auditControls.forEach { ctl ->
            add(
                PlatformSearchHit(
                    id = "bctl_${ctl.id}",
                    domain = PlatformSearchDomain.BANKING,
                    title = "${ctl.code} · ${ctl.title}",
                    subtitle = ctl.citation,
                    detail = ctl.checkGuidance,
                    targetRoute = "bank_compliance_audit",
                ),
            )
        }
        BankComplianceAuditEngine.regulatorPortals.forEach { p ->
            add(
                PlatformSearchHit(
                    id = "breg_${p.id}",
                    domain = PlatformSearchDomain.BANKING,
                    title = p.agency,
                    subtitle = "Bank Regulator & Enforcement Portal",
                    detail = p.scope,
                    targetRoute = "bank_compliance_audit",
                    externalUrl = p.enforcementUrl,
                ),
            )
        }
        ChildProtectionComplianceEngine.complianceControls.forEach { ctl ->
            add(
                PlatformSearchHit(
                    id = "cpctl_${ctl.id}",
                    domain = PlatformSearchDomain.CHILD_PROTECTION,
                    title = "${ctl.code} · ${ctl.title}",
                    subtitle = ctl.citation,
                    detail = "${ctl.requirement} Consequence: ${ctl.federalConsequence}",
                    targetRoute = "child_protection_compliance",
                ),
            )
        }
        ChildProtectionComplianceEngine.reportingChannels.forEach { rep ->
            add(
                PlatformSearchHit(
                    id = "cprep_${rep.id}",
                    domain = PlatformSearchDomain.REPORTING,
                    title = rep.name,
                    subtitle = listOfNotNull(rep.category, rep.phoneDisplay).joinToString(" · "),
                    detail = rep.description,
                    targetRoute = "child_protection_compliance",
                    externalUrl = rep.portalUrl,
                ),
            )
        }
        statutoryCorpus.forEach { law ->
            val domain = when (law.targetRoute) {
                "bank_compliance_audit" -> PlatformSearchDomain.BANKING
                "child_protection_compliance" -> PlatformSearchDomain.CHILD_PROTECTION
                "constitutional_audit_log" -> PlatformSearchDomain.CONSTITUTION_FED
                else -> PlatformSearchDomain.CHANNELS_APIS
            }
            add(
                PlatformSearchHit(
                    id = "stat_${law.id}",
                    domain = domain,
                    title = law.title,
                    subtitle = "${law.citation} · ${law.enforcementAgency}",
                    detail = law.summary,
                    targetRoute = law.targetRoute,
                ),
            )
        }
        ConstitutionalOfficialRulesEngine.baselineRules.forEach { r ->
            add(
                PlatformSearchHit(
                    id = "cor_${r.id}",
                    domain = PlatformSearchDomain.CONSTITUTION_FED,
                    title = "${r.code} · ${r.title}",
                    subtitle = "${r.citation} · ${r.branch.shortLabel}",
                    detail = "${r.requirement} Remedy: ${r.accountabilityRemedy}",
                    targetRoute = "constitutional_official_rules",
                ),
            )
        }
        UccCorporateRegistrySearchEngine.complianceControls.forEach { ctl ->
            add(
                PlatformSearchHit(
                    id = "ucc_ctl_${ctl.id}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = "${ctl.code} · ${ctl.title}",
                    subtitle = "${ctl.citation} · ${ctl.governingAuthority}",
                    detail = "${ctl.requirement} Risk: ${ctl.riskIfFailed}",
                    targetRoute = "ucc_corporate_registry",
                ),
            )
        }
        UccCorporateRegistrySearchEngine.stateSosDirectory.forEach { st ->
            add(
                PlatformSearchHit(
                    id = "ucc_sos_${st.stateCode}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = "${st.stateName} (${st.stateCode}) Secretary of State UCC Portal",
                    subtitle = "Fee: ${st.ucc1ElectronicFilingFee} · Search: ${st.searchFee}",
                    detail = st.uccArticle9AdoptionNotes,
                    targetRoute = "ucc_corporate_registry",
                    externalUrl = st.portalUrl,
                ),
            )
        }
        com.example.contractwriter.ContractToolTab.entries.forEach { tool ->
            add(
                PlatformSearchHit(
                    id = "cwt_${tool.name.lowercase(Locale.US)}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = "Tool #${tool.index}: ${tool.title}",
                    subtitle = "Smart Contract Connected Writer Tool",
                    detail = "Writes persistent records; financial transactions route through Base smart contracts settling to your wallet.",
                    targetRoute = "contract_writer_toolsuite",
                ),
            )
        }
        GovSpendRegulationEngine.baselineRules.forEach { rule ->
            add(
                PlatformSearchHit(
                    id = "gsr_${rule.id}",
                    domain = PlatformSearchDomain.CONSTITUTION_FED,
                    title = "${rule.code} · ${rule.title}",
                    subtitle = "${rule.citation} · ${rule.category.label}",
                    detail = "${rule.requirement} Cap: ${rule.thresholdLabel}. Remedy: ${rule.remedy}",
                    targetRoute = "gov_spend_regulation",
                ),
            )
        }
        LawyerToolsAndConnectionsEngine.officialConnections.forEach { conn ->
            add(
                PlatformSearchHit(
                    id = "law_conn_${conn.id}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = conn.name,
                    subtitle = "${conn.authority} · ${conn.authNote}",
                    detail = conn.scope,
                    targetRoute = "lawyer_tools_connections",
                    externalUrl = conn.portalUrl,
                ),
            )
        }
        LegalRuleDeadlineType.entries.forEach { rule ->
            add(
                PlatformSearchHit(
                    id = "law_dl_${rule.name.lowercase(Locale.US)}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = rule.label,
                    subtitle = "${rule.citation} · ${rule.countValue} ${if (rule.businessDaysOnly) "business" else "calendar"} days",
                    detail = "FRCP 6(a) weekend rollover and ${if (rule.supportsFrcp6dMailAdd) "FRCP 6(d) +3 mail days" else "non-mail statutory deadline"} rule.",
                    targetRoute = "lawyer_tools_connections",
                ),
            )
        }
        LegalAutomationToolsEngine.playbooks.forEach { pb ->
            add(
                PlatformSearchHit(
                    id = "law_pb_${pb.id}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = "Playbook: ${pb.title}",
                    subtitle = pb.governingCitation,
                    detail = pb.subtitle,
                    targetRoute = "lawyer_tools_connections",
                ),
            )
        }
        AnikaUniversalSkillsEngine.builtInSkills.forEach { sk ->
            add(
                PlatformSearchHit(
                    id = "skill_${sk.id}",
                    domain = PlatformSearchDomain.CHANNELS_APIS,
                    title = "Skill ${sk.code}: ${sk.name}",
                    subtitle = "${sk.domain.label} · ${sk.citationOrStandard}",
                    detail = sk.description,
                    targetRoute = sk.targetRoute,
                ),
            )
        }
    }

    fun searchAll(
        domain: PlatformSearchDomain,
        query: String,
    ): List<PlatformSearchHit> {
        val needle = query.trim().lowercase(Locale.US)
        return buildUnifiedSearchIndex().filter { hit ->
            val domOk = domain == PlatformSearchDomain.ALL || hit.domain == domain
            val txtOk = needle.isBlank() ||
                hit.title.lowercase(Locale.US).contains(needle) ||
                hit.subtitle.lowercase(Locale.US).contains(needle) ||
                hit.detail.lowercase(Locale.US).contains(needle)
            domOk && txtOk
        }
    }

    suspend fun runCrossPlatformPulse(transport: UccHttpTransport): List<AnchorPulseResult> {
        data class AnchorSpec(val pillar: String, val label: String, val url: String, val usePost: Boolean = false, val postBody: String = "")
        val anchors = listOf(
            AnchorSpec(
                pillar = "Constitution & Treasury",
                label = "U.S. Treasury Debt to the Penny",
                url = TreasuryFiscalEndpoint.DEBT_TO_PENNY.endpointUrl,
            ),
            AnchorSpec(
                pillar = "Banking Oversight",
                label = "FDIC BankFind Institutions",
                url = "https://banks.data.fdic.gov/api/institutions?filters=ACTIVE:1&fields=CERT,NAME&limit=1&format=json",
            ),
            AnchorSpec(
                pillar = "Child Protection & Awards",
                label = "USAspending.gov Agencies",
                url = "https://api.usaspending.gov/api/v2/references/toptier_agencies/",
            ),
            AnchorSpec(
                pillar = "Rulemaking & APA § 553",
                label = "Federal Register v1 API",
                url = "https://www.federalregister.gov/api/v1/documents.json?per_page=1&conditions[agencies][]=federal-reserve-system",
            ),
        )
        return anchors.map { spec ->
            val start = System.currentTimeMillis()
            val resp = runCatching {
                transport.get(spec.url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaOversightPlatform/1.0"))
            }.getOrElse { err ->
                val ms = (System.currentTimeMillis() - start).coerceAtLeast(0L)
                return@map AnchorPulseResult(spec.pillar, spec.label, spec.url, false, 0, ms, "Error: ${err.message ?: err.javaClass.simpleName}")
            }
            val ms = (System.currentTimeMillis() - start).coerceAtLeast(0L)
            val ok = resp.statusCode in 200..299
            AnchorPulseResult(
                pillar = spec.pillar,
                endpointLabel = spec.label,
                endpointUrl = spec.url,
                healthy = ok,
                httpStatusCode = resp.statusCode,
                latencyMs = ms,
                note = if (ok) "HTTP ${resp.statusCode} · ${resp.body.length} bytes" else "Upstream HTTP ${resp.statusCode}",
            )
        }
    }

    fun exportPlatformSnapshot(
        pulseResults: List<AnchorPulseResult> = emptyList(),
        generatedAtUtc: String = nowUtcIso(),
    ): PlatformSnapshotBundle {
        val index = buildUnifiedSearchIndex()
        val root = JSONObject().apply {
            put("platformName", PLATFORM_NAME)
            put("generatedAtUtc", generatedAtUtc)
            put("disclaimer", PLATFORM_DISCLAIMER)
            put("totalModules", platformModules.size)
            put("totalIndexedRecords", index.size)
            put("totalStatutes", statutoryCorpus.size)
            put("modules", JSONArray().apply {
                platformModules.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("title", m.title)
                        put("route", m.route)
                        put("badge", m.badge)
                        put("statutesSummary", m.statutesSummary)
                        put("apis", m.apiCountLabel)
                    })
                }
            })
            put("statutes", JSONArray().apply {
                statutoryCorpus.forEach { s ->
                    put(JSONObject().apply {
                        put("domain", s.domain)
                        put("title", s.title)
                        put("citation", s.citation)
                        put("agency", s.enforcementAgency)
                        put("summary", s.summary)
                    })
                }
            })
            put("urgentReportingChannels", JSONArray().apply {
                ChildProtectionComplianceEngine.reportingChannels.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("category", r.category)
                        if (!r.phoneDisplay.isNullOrBlank()) put("phone", r.phoneDisplay)
                        put("portalUrl", r.portalUrl)
                    })
                }
            })
            if (pulseResults.isNotEmpty()) {
                put("anchorPulse", JSONArray().apply {
                    pulseResults.forEach { p ->
                        put(JSONObject().apply {
                            put("pillar", p.pillar)
                            put("healthy", p.healthy)
                            put("httpStatusCode", p.httpStatusCode)
                            put("latencyMs", p.latencyMs)
                        })
                    }
                })
            }
        }
        val json = root.toString(2)
        val digest = sha256Hex(json)

        val modHtml = platformModules.joinToString("\n") { m ->
            """
            <article class="card">
              <div class="top"><strong>${escapeHtml(m.title)}</strong><span class="badge">${escapeHtml(m.badge)}</span></div>
              <p>${escapeHtml(m.subtitle)}</p>
              <div class="meta">${escapeHtml(m.statutesSummary)}</div>
            </article>
            """.trimIndent()
        }
        val lawHtml = statutoryCorpus.joinToString("\n") { l ->
            """
            <tr>
              <td><strong>${escapeHtml(l.domain)}</strong></td>
              <td>${escapeHtml(l.title)}<br/><span class="meta">${escapeHtml(l.citation)}</span></td>
              <td>${escapeHtml(l.enforcementAgency)}</td>
              <td>${escapeHtml(l.summary)}</td>
            </tr>
            """.trimIndent()
        }
        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>${escapeHtml(PLATFORM_NAME)}</title>
<style>
  body { background:#070b12; color:#eef4ff; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; padding:18px; line-height:1.5; }
  .wrap { max-width:1080px; margin:0 auto; }
  .hero { background:#0f1622; border:1px solid #38bdf8; border-radius:14px; padding:18px; margin-bottom:14px; }
  .disc { background:rgba(245,158,11,0.12); border:1px solid rgba(245,158,11,0.5); border-radius:10px; padding:12px; color:#fde68a; font-size:12px; margin-bottom:14px; }
  .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(260px,1fr)); gap:12px; margin:12px 0 18px; }
  .card { background:#0f1622; border:1px solid #263449; border-radius:12px; padding:14px; }
  .top { display:flex; justify-content:space-between; gap:8px; margin-bottom:6px; }
  .badge { font-size:10px; font-weight:700; color:#38bdf8; background:rgba(56,189,248,0.14); padding:3px 7px; border-radius:6px; white-space:nowrap; }
  .meta { font-size:11px; color:#9eb0c9; margin-top:4px; }
  table { width:100%; border-collapse:collapse; background:#0f1622; border-radius:12px; overflow:hidden; font-size:12px; }
  th, td { padding:10px; border-bottom:1px solid #263449; text-align:left; vertical-align:top; }
  th { background:#161f30; color:#9eb0c9; font-size:11px; text-transform:uppercase; }
  footer { text-align:center; color:#9eb0c9; font-size:11px; margin-top:18px; }
</style>
</head>
<body>
<div class="wrap">
  <div class="hero">
    <h1>${escapeHtml(PLATFORM_NAME)}</h1>
    <p>Unified Snapshot: ${platformModules.size} modules &middot; ${index.size} indexed records &middot; ${statutoryCorpus.size} statutory anchors &middot; Generated ${escapeHtml(generatedAtUtc)}</p>
    <p class="meta">SHA-256 JSON Digest: ${escapeHtml(digest)}</p>
  </div>
  <div class="disc">${escapeHtml(PLATFORM_DISCLAIMER)}</div>
  <h2>Platform Modules</h2>
  <div class="grid">$modHtml</div>
  <h2>Statutory &amp; Regulatory Corpus</h2>
  <table>
    <thead><tr><th>Domain</th><th>Statute</th><th>Agency</th><th>Scope</th></tr></thead>
    <tbody>$lawHtml</tbody>
  </table>
  <footer>Anika Incorporated &middot; Zero-JS Static Platform Dossier &middot; ${escapeHtml(generatedAtUtc)}</footer>
</div>
</body>
</html>
        """.trimIndent()

        return PlatformSnapshotBundle(
            jsonManifest = json,
            htmlDossier = html,
            sha256Digest = digest,
            totalIndexedRecords = index.size,
            generatedAtUtc = generatedAtUtc,
        )
    }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    internal fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
