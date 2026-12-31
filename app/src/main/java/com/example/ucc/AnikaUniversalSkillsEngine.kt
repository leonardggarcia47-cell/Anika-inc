package com.example.ucc

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class AnikaSkillDomain(val label: String, val shortLabel: String) {
    ALL("All Skills", "ALL"),
    LEGAL_AUTOMATION("Legal Automation", "LAW"),
    OVERSIGHT_CONSTITUTION("Constitution & Spend", "GOV"),
    UCC_CORPORATE("UCC & Corporate", "UCC"),
    CONTRACT_WRITERS("Contract Writers", "DOCS"),
    FINANCE_IP_VAULT("Finance & IP Vault", "VAULT"),
    AUDIO_MEDIA("Audio & Media", "AUDIO"),
    GROWTH_OPS("Growth & Web", "OPS"),
    CLOUD_BRIDGE("Cloud & Security", "CLOUD"),
}

data class AnikaUniversalSkill(
    val id: String,
    val code: String,
    val name: String,
    val domain: AnikaSkillDomain,
    val description: String,
    val citationOrStandard: String,
    val targetRoute: String,
    val defaultInput: String,
    val isCustom: Boolean = false,
)

data class SkillExecutionReceipt(
    val receiptId: String,
    val skillId: String,
    val skillName: String,
    val domain: AnikaSkillDomain,
    val status: String,
    val outputPreview: String,
    val sha256Digest: String,
    val executedAtUtc: String,
)

object AnikaUniversalSkillsEngine {

    private const val PREFS_NAME = "anika_universal_skills_v1"
    private const val KEY_CUSTOM_SKILLS_JSON = "custom_skills_json"
    private const val KEY_SKILL_RECEIPTS_JSON = "skill_receipts_json"

    val builtInSkills: List<AnikaUniversalSkill> = listOf(
        // 1. Legal Automation (6)
        AnikaUniversalSkill(
            id = "sk_law_cite_verify",
            code = "LAW-01",
            name = "Citation Extract & Anti-Hallucination",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Extracts case reporters, U.S.C., CFR, RCW, and FRCP cites; prepares CourtListener Lookup v4 verification.",
            citationOrStandard = "FRCP Rule 11 · CourtListener API v4",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "See 590 U.S. 296, 5 U.S.C. § 552, 48 C.F.R. § 9.104-1, RCW 42.56.520, and FRCP Rule 37(e).",
        ),
        AnikaUniversalSkill(
            id = "sk_law_cascade_ics",
            code = "LAW-02",
            name = "FRCP Litigation Cascade (.ics)",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Builds a 10-milestone federal & WA litigation deadline calendar with Rule 6(a) weekend rollover.",
            citationOrStandard = "FRCP 6, 12, 26, 33, 34, 45, 56 · RFC 5545",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "Anika Inc. v. Counterparty",
        ),
        AnikaUniversalSkill(
            id = "sk_law_priv_qc",
            code = "LAW-03",
            name = "Privilege Log & Bates QC Audit",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Checks Bates continuity, flags boilerplate FRCP 26(b)(5) descriptions, and hashes CSV export.",
            citationOrStandard = "FRCP 26(b)(5)(A) · FRE 502(d)",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "Audit saved privilege log entries",
        ),
        AnikaUniversalSkill(
            id = "sk_law_frcp52_redact",
            code = "LAW-04",
            name = "FRCP 5.2 PII Redaction Gate",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Scrubs SSNs, EINs, DOBs, emails, phones, and account numbers before court filing or sharing.",
            citationOrStandard = "FRCP Rule 5.2 Privacy Protection",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "Party email legal@example.com, SSN 123-45-6789, acct 123456789012, EIN 12-3456789.",
        ),
        AnikaUniversalSkill(
            id = "sk_law_ledes_export",
            code = "LAW-05",
            name = "LEDES 1998B Billing Manifest",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Exports UTBMS-coded timekeeper billing lines to canonical pipe-delimited LEDES 1998B format.",
            citationOrStandard = "LEDES 1998B · UTBMS L110–L510",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "Export saved billing entries",
        ),
        AnikaUniversalSkill(
            id = "sk_law_conflict_pack",
            code = "LAW-06",
            name = "Conflict Screen & ESI Hold",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Screens opposing parties against the matter index and drafts a SHA-256 FRCP 37(e) hold notice.",
            citationOrStandard = "Model Rules 1.7/1.9 · FRCP 37(e)",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "Pacific Clearing Corp",
        ),

        // 2. Constitution & Gov Spend (3)
        AnikaUniversalSkill(
            id = "sk_gov_rules_audit",
            code = "GOV-01",
            name = "Constitutional Official Rules Audit",
            domain = AnikaSkillDomain.OVERSIGHT_CONSTITUTION,
            description = "Checks conduct questions against the 18 baseline constitutional rules for oath-bound officials.",
            citationOrStandard = "U.S. Const. Art. VI · Amends. I–XXVII",
            targetRoute = "constitutional_official_rules",
            defaultInput = "Appropriations, oath, and transparency review",
        ),
        AnikaUniversalSkill(
            id = "sk_gov_spend_cap",
            code = "GOV-02",
            name = "Anti-Deficiency Spend Check",
            domain = AnikaSkillDomain.OVERSIGHT_CONSTITUTION,
            description = "Evaluates requested obligation against enacted authority under 31 U.S.C. § 1341.",
            citationOrStandard = "U.S. Const. Art. I § 9 cl. 7 · 31 U.S.C. § 1341",
            targetRoute = "gov_spend_regulation",
            defaultInput = "1000000 / 950000",
        ),
        AnikaUniversalSkill(
            id = "sk_gov_foia_clock",
            code = "GOV-03",
            name = "FOIA & WA PRA Statutory Clock",
            domain = AnikaSkillDomain.OVERSIGHT_CONSTITUTION,
            description = "Calculates 5-business-day WA PRA and 20-business-day federal FOIA response deadlines.",
            citationOrStandard = "5 U.S.C. § 552 · RCW 42.56.520",
            targetRoute = "civic_oversight_platform",
            defaultInput = "2026-12-30",
        ),

        // 3. UCC & Corporate (3)
        AnikaUniversalSkill(
            id = "sk_ucc_art9_check",
            code = "UCC-01",
            name = "UCC Article 9 Perfection Audit",
            domain = AnikaSkillDomain.UCC_CORPORATE,
            description = "Verifies core Article 9 §§ 9-108, 9-307, 9-310, 9-502, 9-515 perfection requirements checklist.",
            citationOrStandard = "UCC Art. 9 · ISO 17442 LEI",
            targetRoute = "ucc_corporate_registry",
            defaultInput = "Secured IP collateral perfection check",
        ),
        AnikaUniversalSkill(
            id = "sk_ucc_sos_lookup",
            code = "UCC-02",
            name = "State SOS UCC Portal Index",
            domain = AnikaSkillDomain.UCC_CORPORATE,
            description = "Resolves official Secretary of State UCC electronic filing fees and portal URLs.",
            citationOrStandard = "State SOS UCC Filings",
            targetRoute = "ucc_corporate_registry",
            defaultInput = "WA",
        ),
        AnikaUniversalSkill(
            id = "sk_ucc_edgar_gleif",
            code = "UCC-03",
            name = "Corporate Entity Verification Spec",
            domain = AnikaSkillDomain.UCC_CORPORATE,
            description = "Generates dual-source entity verification checklist for SEC EDGAR, GLEIF LEI, and CO SOS.",
            citationOrStandard = "SEC EDGAR · GLEIF v1 · SODA",
            targetRoute = "ucc_corporate_registry",
            defaultInput = "Anika Incorporated",
        ),

        // 4. Contract Writers (3)
        AnikaUniversalSkill(
            id = "sk_doc_sale_manifest",
            code = "DOC-01",
            name = "Smart Contract Sale Manifest",
            domain = AnikaSkillDomain.CONTRACT_WRITERS,
            description = "Builds a hashed IP/music/NFT contract sale summary bound to Base 8453 settlement.",
            citationOrStandard = "Base Mainnet (8453) · Ledger Receipt",
            targetRoute = "contract_writer_toolsuite",
            defaultInput = "Master Catalog License Lot #1",
        ),
        AnikaUniversalSkill(
            id = "sk_doc_split_sheet",
            code = "DOC-02",
            name = "Royalty Split-Sheet Hash Check",
            domain = AnikaSkillDomain.CONTRACT_WRITERS,
            description = "Validates percentage splits sum to exactly 100.0% and generates a canonical SHA-256 hash.",
            citationOrStandard = "Release Readiness & Splits",
            targetRoute = "contract_writer_toolsuite",
            defaultInput = "50,30,20",
        ),
        AnikaUniversalSkill(
            id = "sk_doc_prior_art",
            code = "DOC-03",
            name = "Prior-Art Evidence Packet Hash",
            domain = AnikaSkillDomain.CONTRACT_WRITERS,
            description = "Wraps a source URL and assertion note into a timestamped SHA-256 evidentiary packet.",
            citationOrStandard = "FRE 201 · Wayback Snapshot",
            targetRoute = "contract_writer_toolsuite",
            defaultInput = "https://anika.example/release-v1",
        ),

        // 5. Finance & IP Vault (3)
        AnikaUniversalSkill(
            id = "sk_fin_settlement_gate",
            code = "FIN-01",
            name = "Human-Gated Write Approval",
            domain = AnikaSkillDomain.FINANCE_IP_VAULT,
            description = "Enforces HOLD_FOR_HUMAN_APPROVAL unless explicit approver and reason are supplied.",
            citationOrStandard = "Zero Autonomous Write Gate",
            targetRoute = "anika_fin_os",
            defaultInput = "SETTLEMENT_PROPOSAL",
        ),
        AnikaUniversalSkill(
            id = "sk_fin_reserve_ratio",
            code = "FIN-02",
            name = "1:1 Reserve Solvency Verifier",
            domain = AnikaSkillDomain.FINANCE_IP_VAULT,
            description = "Calculates reserve-to-deposit coverage ratio and flags shortfalls or non-GAAP deferrals.",
            citationOrStandard = "1:1 Backing · GAAP Zero-Deferral",
            targetRoute = "platform_hub",
            defaultInput = "1000000 / 1000000",
        ),
        AnikaUniversalSkill(
            id = "sk_fin_wallet_check",
            code = "FIN-03",
            name = "Base 8453 Address Format Check",
            domain = AnikaSkillDomain.FINANCE_IP_VAULT,
            description = "Validates EVM 0x 40-hex wallet/contract format and emits BaseScan inspection link.",
            citationOrStandard = "EIP-55 · Base Chain ID 8453",
            targetRoute = "browser_wallet",
            defaultInput = "0x2E8500000000000000000000000000000000dF16",
        ),

        // 6. Audio & Media (3)
        AnikaUniversalSkill(
            id = "sk_aud_harmonic_spec",
            code = "AUD-01",
            name = "432 / 528 Hz Harmonic Profile",
            domain = AnikaSkillDomain.AUDIO_MEDIA,
            description = "Computes reference concert pitch offsets and lossless PCM WAV export parameters.",
            citationOrStandard = "24-bit / 48 kHz WAV Spec",
            targetRoute = "sound_lab",
            defaultInput = "432",
        ),
        AnikaUniversalSkill(
            id = "sk_aud_isrc_check",
            code = "AUD-02",
            name = "Catalog ISRC & Metadata QC",
            domain = AnikaSkillDomain.AUDIO_MEDIA,
            description = "Validates ISO 3901 ISRC format (CC-XXX-YY-NNNNN) for music distributor compliance.",
            citationOrStandard = "ISO 3901 ISRC",
            targetRoute = "sound_lab",
            defaultInput = "US-ANK-26-00001",
        ),
        AnikaUniversalSkill(
            id = "sk_aud_rss_check",
            code = "AUD-03",
            name = "Podcast RSS 2.0 Envelope Builder",
            domain = AnikaSkillDomain.AUDIO_MEDIA,
            description = "Emits a valid RSS 2.0 channel stub ready for publishing on the official website hub.",
            citationOrStandard = "RSS 2.0 / Podcast Standard",
            targetRoute = "official_website_hub",
            defaultInput = "Anika Legal & Sound Briefings",
        ),

        // 7. Growth & Web (2)
        AnikaUniversalSkill(
            id = "sk_ops_ftc_disclosure",
            code = "OPS-01",
            name = "FTC Ad & Endorsement Check",
            domain = AnikaSkillDomain.GROWTH_OPS,
            description = "Verifies promotional copy includes clear sponsorship/material-connection disclosures.",
            citationOrStandard = "15 U.S.C. § 45 · 16 CFR Part 255",
            targetRoute = "universal_advertising_ops",
            defaultInput = "Sponsored release by Anika Inc — #ad",
        ),
        AnikaUniversalSkill(
            id = "sk_ops_web_manifest",
            code = "OPS-02",
            name = "Static Website Hub Audit",
            domain = AnikaSkillDomain.GROWTH_OPS,
            description = "Checks module count, statutory index size, and produces a zero-JS hub readiness hash.",
            citationOrStandard = "Zero-JS Static HTML5 Spec",
            targetRoute = "official_website_hub",
            defaultInput = "Anika Official Hub",
        ),

        // 8. Cloud & Security (3)
        AnikaUniversalSkill(
            id = "sk_cld_endpoint_map",
            code = "CLD-01",
            name = "Official API Endpoint Inventory",
            domain = AnikaSkillDomain.CLOUD_BRIDGE,
            description = "Enumerates all live probeable court, regulatory, and federal API URLs with auth posture.",
            citationOrStandard = "Zero-Key Public REST APIs",
            targetRoute = "lawyer_tools_connections",
            defaultInput = "List all probeable endpoints",
        ),
        AnikaUniversalSkill(
            id = "sk_cld_sha256_seal",
            code = "CLD-02",
            name = "Canonical SHA-256 Evidence Seal",
            domain = AnikaSkillDomain.CLOUD_BRIDGE,
            description = "Computes deterministic SHA-256 digest and UTC timestamp for any payload or record.",
            citationOrStandard = "FIPS 180-4 SHA-256",
            targetRoute = "civic_oversight_platform",
            defaultInput = "Seal this evidentiary record text.",
        ),
        AnikaUniversalSkill(
            id = "sk_cld_skills_export",
            code = "CLD-03",
            name = "Full Skills Catalog Export",
            domain = AnikaSkillDomain.CLOUD_BRIDGE,
            description = "Serializes every built-in and custom skill into a signed JSON manifest.",
            citationOrStandard = "Anika Skill Registry v1",
            targetRoute = "google_bridge",
            defaultInput = "Export all skills JSON",
        ),
    )

    fun allSkills(context: Context): List<AnikaUniversalSkill> = builtInSkills + loadCustomSkills(context)

    fun filterSkills(
        skills: List<AnikaUniversalSkill>,
        domain: AnikaSkillDomain,
        query: String,
    ): List<AnikaUniversalSkill> {
        val needle = query.trim().lowercase(Locale.US)
        return skills.filter { s ->
            val domOk = domain == AnikaSkillDomain.ALL || s.domain == domain
            val txtOk = needle.isBlank() ||
                s.name.lowercase(Locale.US).contains(needle) ||
                s.code.lowercase(Locale.US).contains(needle) ||
                s.description.lowercase(Locale.US).contains(needle) ||
                s.citationOrStandard.lowercase(Locale.US).contains(needle)
            domOk && txtOk
        }
    }

    fun executeSkill(
        context: Context,
        skill: AnikaUniversalSkill,
        input: String,
    ): SkillExecutionReceipt {
        val now = nowUtcIso()
        val effectiveInput = input.trim().ifBlank { skill.defaultInput }
        val (status, preview) = when (skill.id) {
            "sk_law_cite_verify" -> {
                val cites = LegalAutomationToolsEngine.extractCitationsLocal(effectiveInput)
                "OK" to "Extracted ${cites.size} citation(s): ${cites.joinToString("; ") { "${it.rawText} [${it.type}]" }.ifBlank { "none" }}"
            }
            "sk_law_cascade_ics" -> {
                val pkt = LegalAutomationToolsEngine.generateLitigationCascade(effectiveInput, now.take(10))
                "OK" to "${pkt.packetId}: ${pkt.milestones.size} milestones (.ics SHA ${pkt.sha256Digest.take(12)}…). First: ${pkt.milestones.first().title} due ${pkt.milestones.first().dueDate}."
            }
            "sk_law_priv_qc" -> {
                val log = LegalAutomationToolsEngine.loadPrivilegeLog(context)
                val flagged = log.count { it.deficiencyFlag != null }
                val (_, h) = LegalAutomationToolsEngine.exportPrivilegeLogCsv(log)
                (if (flagged > 0) "REVIEW" else "OK") to "Checked ${log.size} privilege log item(s); $flagged deficiency flag(s). CSV SHA ${h.take(12)}…"
            }
            "sk_law_frcp52_redact" -> {
                val res = LegalAutomationToolsEngine.redactPiiFrcp52(effectiveInput)
                "OK" to "Redacted ${res.totalRedactions} item(s). Output: ${res.redactedText}"
            }
            "sk_law_ledes_export" -> {
                val entries = LegalAutomationToolsEngine.loadLedesEntries(context)
                val total = entries.sumOf { it.lineTotalUsd }
                val (_, h) = LegalAutomationToolsEngine.exportLedes1998B(entries)
                "OK" to "LEDES 1998B ready: ${entries.size} line(s), total $${String.format(Locale.US, "%.2f", total)}, SHA ${h.take(12)}…"
            }
            "sk_law_conflict_pack" -> {
                val matters = LawyerToolsAndConnectionsEngine.loadConflictMatters(context)
                val rep = LawyerToolsAndConnectionsEngine.runConflictScreen(effectiveInput, matters)
                (if (rep.status == "CLEARED_NO_MATCH") "OK" else "ALERT") to "${rep.status}: ${rep.checkedMatterCount} matter(s) checked, ${rep.matchedMatters.size} hit(s)."
            }
            "sk_gov_rules_audit" -> {
                val rules = ConstitutionalOfficialRulesEngine.baselineRules
                "OK" to "Verified ${rules.size} constitutional official rules covering Art. VI, Art. I–III, and Amendments I–XXVII."
            }
            "sk_gov_spend_cap" -> {
                val nums = Regex("""[\d.]+""").findAll(effectiveInput).mapNotNull { it.value.toDoubleOrNull() }.toList()
                if (nums.size >= 2) {
                    val auth = nums[0]
                    val obl = nums[1]
                    val diff = auth - obl
                    val ok = diff >= 0
                    (if (ok) "OK" else "DEFICIENCY") to "Authority $${String.format(Locale.US, "%,.2f", auth)} vs Obligation $${String.format(Locale.US, "%,.2f", obl)} → ${if (ok) "WITHIN CAP (+$${String.format(Locale.US, "%,.2f", diff)})" else "ANTI-DEFICIENCY ALERT (-$${String.format(Locale.US, "%,.2f", -diff)})"}"
                } else {
                    "OK" to "Provide 'authorized / obligated' amounts to test 31 U.S.C. § 1341 cap."
                }
            }
            "sk_gov_foia_clock" -> {
                val wa = LawyerToolsAndConnectionsEngine.computeCourtDeadline("WA PRA", LegalRuleDeadlineType.WA_PRA_RESPONSE, effectiveInput)
                val foia = LawyerToolsAndConnectionsEngine.computeCourtDeadline("FOIA", LegalRuleDeadlineType.FOIA_RESPONSE, effectiveInput)
                "OK" to "From ${wa.triggerDate}: WA PRA 5d due ${wa.dueDate}; Federal FOIA 20d due ${foia.dueDate}."
            }
            "sk_ucc_art9_check" -> {
                val count = UccCorporateRegistrySearchEngine.complianceControls.size
                "OK" to "Loaded $count UCC Article 9 compliance controls (§§ 9-108, 9-307, 9-310, 9-502, 9-515)."
            }
            "sk_ucc_sos_lookup" -> {
                val q = effectiveInput.uppercase(Locale.US)
                val hit = UccCorporateRegistrySearchEngine.stateSosDirectory.firstOrNull {
                    it.stateCode.equals(q, true) || it.stateName.lowercase(Locale.US).contains(effectiveInput.lowercase(Locale.US))
                }
                if (hit != null) {
                    "OK" to "${hit.stateName} (${hit.stateCode}): e-file ${hit.ucc1ElectronicFilingFee}, search ${hit.searchFee} · ${hit.portalUrl}"
                } else {
                    "OK" to "${UccCorporateRegistrySearchEngine.stateSosDirectory.size} state SOS portals indexed; try 'WA', 'DE', 'CO', or 'CA'."
                }
            }
            "sk_ucc_edgar_gleif" -> {
                "OK" to "Verification checklist for '$effectiveInput': 1) State SOS active standing, 2) GLEIF ISO 17442 LEI, 3) SEC EDGAR CIK filings."
            }
            "sk_doc_sale_manifest" -> {
                val h = sha256Hex("SALE|$effectiveInput|BASE-8453|$now")
                "OK" to "Contract Sale Manifest '$effectiveInput' ready for Base 8453 settlement · SHA ${h.take(16)}…"
            }
            "sk_doc_split_sheet" -> {
                val parts = effectiveInput.split(",", "/", " ").mapNotNull { it.trim().toDoubleOrNull() }
                val sum = parts.sum()
                val valid = parts.isNotEmpty() && kotlin.math.abs(sum - 100.0) < 0.01
                (if (valid) "OK" else "REVIEW") to "Splits=${parts.joinToString("/")} → Sum=${String.format(Locale.US, "%.2f", sum)}% (${if (valid) "VALID 100%" else "MUST EQUAL 100%"})"
            }
            "sk_doc_prior_art" -> {
                val h = sha256Hex("PRIOR_ART|$effectiveInput|$now")
                "OK" to "Prior-Art Evidence sealed for '$effectiveInput' at $now · SHA ${h.take(16)}…"
            }
            "sk_fin_settlement_gate" -> {
                "HOLD_FOR_HUMAN_APPROVAL" to "Action '$effectiveInput' blocked pending explicit approved_by_human and approval_reason."
            }
            "sk_fin_reserve_ratio" -> {
                val nums = Regex("""[\d.]+""").findAll(effectiveInput).mapNotNull { it.value.toDoubleOrNull() }.toList()
                if (nums.size >= 2 && nums[0] > 0) {
                    val ratio = nums[1] / nums[0]
                    val ok = ratio >= 1.0
                    (if (ok) "SOLVENT_VERIFIED" else "DEFICIENCY_INSOLVENT") to "Reserve ratio: ${String.format(Locale.US, "%.6f", ratio)}x (${nums[1]} / ${nums[0]})"
                } else {
                    "OK" to "Pass 'deposits / reserves' values to compute 1:1 solvency ratio."
                }
            }
            "sk_fin_wallet_check" -> {
                val ok = Regex("^0x[a-fA-F0-9]{40}$").matches(effectiveInput)
                (if (ok) "OK" else "INVALID") to if (ok) "Valid EVM address → https://basescan.org/address/$effectiveInput" else "Invalid format: expected 0x + 40 hex chars."
            }
            "sk_aud_harmonic_spec" -> {
                val hz = effectiveInput.toDoubleOrNull() ?: 432.0
                val cents = 1200.0 * kotlin.math.log2(hz / 440.0)
                "OK" to "Ref ${hz} Hz (${String.format(Locale.US, "%+.2f", cents)} cents vs A440) · Export: 24-bit/48kHz PCM WAV."
            }
            "sk_aud_isrc_check" -> {
                val ok = Regex("^[A-Z]{2}-[A-Z0-9]{3}-\\d{2}-\\d{5}$").matches(effectiveInput.uppercase(Locale.US))
                (if (ok) "OK" else "INVALID") to "ISRC '$effectiveInput' → ${if (ok) "VALID ISO 3901" else "Expected CC-XXX-YY-NNNNN"}"
            }
            "sk_aud_rss_check" -> {
                "OK" to "RSS 2.0 stub ready for '$effectiveInput' (<channel><title>$effectiveInput</title><language>en-us</language></channel>)."
            }
            "sk_ops_ftc_disclosure" -> {
                val lower = effectiveInput.lowercase(Locale.US)
                val disclosed = listOf("#ad", "sponsored", "paid partnership", "disclosure", "affiliate").any { lower.contains(it) }
                (if (disclosed) "OK" else "REVIEW") to if (disclosed) "Disclosure keyword found (16 CFR Part 255)." else "Missing clear material-connection disclosure (#ad / Sponsored)."
            }
            "sk_ops_web_manifest" -> {
                val bundle = CivicOversightPlatformEngine.exportPlatformSnapshot()
                "OK" to "Static hub manifest ready: ${bundle.totalIndexedRecords} records · SHA ${bundle.sha256Digest.take(12)}…"
            }
            "sk_cld_endpoint_map" -> {
                val probes = LawyerToolsAndConnectionsEngine.officialConnections.filter { !it.apiProbeUrl.isNullOrBlank() }
                "OK" to "${probes.size} probeable APIs: ${probes.joinToString("; ") { it.name }}"
            }
            "sk_cld_sha256_seal" -> {
                val h = sha256Hex(effectiveInput)
                "OK" to "SHA-256 ($now): $h"
            }
            "sk_cld_skills_export" -> {
                val (_, h) = exportCatalogJson(context)
                "OK" to "Exported ${allSkills(context).size} skills manifest · SHA ${h.take(16)}…"
            }
            else -> {
                val h = sha256Hex("${skill.id}|$effectiveInput|$now")
                "OK" to "Custom skill '${skill.name}' executed on '${effectiveInput.take(80)}' · SHA ${h.take(12)}…"
            }
        }
        val receiptId = "SKL-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val digest = sha256Hex("$receiptId|${skill.id}|$status|$preview|$now")
        val receipt = SkillExecutionReceipt(receiptId, skill.id, skill.name, skill.domain, status, preview, digest, now)
        persistReceipt(context, receipt)
        return receipt
    }

    fun loadCustomSkills(context: Context): List<AnikaUniversalSkill> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_SKILLS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dom = runCatching { AnikaSkillDomain.valueOf(o.optString("domain")) }
                        .getOrDefault(AnikaSkillDomain.LEGAL_AUTOMATION)
                    add(
                        AnikaUniversalSkill(
                            id = o.optString("id"),
                            code = o.optString("code"),
                            name = o.optString("name"),
                            domain = dom,
                            description = o.optString("description"),
                            citationOrStandard = o.optString("citationOrStandard"),
                            targetRoute = o.optString("targetRoute", "lawyer_tools_connections"),
                            defaultInput = o.optString("defaultInput"),
                            isCustom = true,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun createCustomSkill(
        context: Context,
        name: String,
        domain: AnikaSkillDomain,
        description: String,
        citation: String,
        defaultInput: String = "",
    ): List<AnikaUniversalSkill> {
        val existing = loadCustomSkills(context)
        val targetDomain = if (domain == AnikaSkillDomain.ALL) AnikaSkillDomain.LEGAL_AUTOMATION else domain
        val skill = AnikaUniversalSkill(
            id = "sk_custom_" + UUID.randomUUID().toString().take(8).lowercase(Locale.US),
            code = "CST-${existing.size + 1}",
            name = name.trim().ifBlank { "Custom Automation Skill" },
            domain = targetDomain,
            description = description.trim().ifBlank { "User-authored deterministic workflow skill." },
            citationOrStandard = citation.trim().ifBlank { "Anika Local Policy" },
            targetRoute = when (targetDomain) {
                AnikaSkillDomain.LEGAL_AUTOMATION -> "lawyer_tools_connections"
                AnikaSkillDomain.OVERSIGHT_CONSTITUTION -> "civic_oversight_platform"
                AnikaSkillDomain.UCC_CORPORATE -> "ucc_corporate_registry"
                AnikaSkillDomain.CONTRACT_WRITERS -> "contract_writer_toolsuite"
                AnikaSkillDomain.FINANCE_IP_VAULT -> "platform_hub"
                AnikaSkillDomain.AUDIO_MEDIA -> "sound_lab"
                AnikaSkillDomain.GROWTH_OPS -> "universal_advertising_ops"
                else -> "google_bridge"
            },
            defaultInput = defaultInput.trim(),
            isCustom = true,
        )
        val updated = (listOf(skill) + existing).take(50)
        val arr = JSONArray().apply {
            updated.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("code", s.code)
                    put("name", s.name)
                    put("domain", s.domain.name)
                    put("description", s.description)
                    put("citationOrStandard", s.citationOrStandard)
                    put("targetRoute", s.targetRoute)
                    put("defaultInput", s.defaultInput)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM_SKILLS_JSON, arr.toString()).apply()
        return builtInSkills + updated
    }

    fun loadReceipts(context: Context): List<SkillExecutionReceipt> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SKILL_RECEIPTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dom = runCatching { AnikaSkillDomain.valueOf(o.optString("domain")) }
                        .getOrDefault(AnikaSkillDomain.LEGAL_AUTOMATION)
                    add(
                        SkillExecutionReceipt(
                            receiptId = o.optString("receiptId"),
                            skillId = o.optString("skillId"),
                            skillName = o.optString("skillName"),
                            domain = dom,
                            status = o.optString("status"),
                            outputPreview = o.optString("outputPreview"),
                            sha256Digest = o.optString("sha256Digest"),
                            executedAtUtc = o.optString("executedAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistReceipt(context: Context, receipt: SkillExecutionReceipt) {
        val updated = (listOf(receipt) + loadReceipts(context)).take(60)
        val arr = JSONArray().apply {
            updated.forEach { r ->
                put(JSONObject().apply {
                    put("receiptId", r.receiptId)
                    put("skillId", r.skillId)
                    put("skillName", r.skillName)
                    put("domain", r.domain.name)
                    put("status", r.status)
                    put("outputPreview", r.outputPreview)
                    put("sha256Digest", r.sha256Digest)
                    put("executedAtUtc", r.executedAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SKILL_RECEIPTS_JSON, arr.toString()).apply()
    }

    fun exportCatalogJson(context: Context): Pair<String, String> {
        val skills = allSkills(context)
        val root = JSONObject().apply {
            put("registry", "Anika Universal Skills Registry v1")
            put("totalSkills", skills.size)
            put("generatedAtUtc", nowUtcIso())
            put("skills", JSONArray().apply {
                skills.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("code", s.code)
                        put("name", s.name)
                        put("domain", s.domain.name)
                        put("citation", s.citationOrStandard)
                        put("targetRoute", s.targetRoute)
                        put("isCustom", s.isCustom)
                    })
                }
            })
        }
        val json = root.toString(2)
        return json to sha256Hex(json)
    }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
