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

enum class OfficialRulesTab(val label: String, val tag: String) {
    RULEBOOK("Rulebook", "cor_tab_rulebook"),
    EDITOR("Rule Editor", "cor_tab_editor"),
    AUDIT("Official Audit", "cor_tab_audit"),
    HISTORY_EXPORT("History & Export", "cor_tab_history"),
}

enum class OfficialBranch(val label: String, val shortLabel: String, val tag: String) {
    ALL("All Branches", "ALL", "cor_br_all"),
    ALL_OFFICIALS("All Officials", "OATH / ALL", "cor_br_all_officials"),
    LEGISLATIVE("Legislative", "CONGRESS", "cor_br_legislative"),
    EXECUTIVE("Executive", "EXECUTIVE", "cor_br_executive"),
    JUDICIAL("Judicial", "JUDICIAL", "cor_br_judicial"),
    BILL_OF_RIGHTS("Bill of Rights", "RIGHTS", "cor_br_rights"),
}

enum class RuleSeverity(val label: String) {
    CRITICAL("Critical"),
    HIGH("High"),
    STANDARD("Standard"),
}

enum class RuleLifecycleStatus(val label: String) {
    ACTIVE("Active"),
    DRAFT("Draft"),
    UNDER_REVIEW("Under Review"),
    ARCHIVED("Archived"),
}

enum class RuleAuditFinding(val label: String, val shortLabel: String) {
    UNREVIEWED("Unreviewed", "—"),
    COMPLIANT("Compliant", "PASS"),
    REVIEW_NEEDED("Review Needed", "REV"),
    VIOLATION_FLAGGED("Violation Flagged", "FLAG"),
    NOT_APPLICABLE("N/A", "N/A"),
}

enum class DiffLineKind {
    UNCHANGED,
    REMOVED,
    ADDED,
}

data class RedlineDiffLine(
    val kind: DiffLineKind,
    val field: String,
    val text: String,
)

data class OfficialRule(
    val id: String,
    val code: String,
    val title: String,
    val branch: OfficialBranch,
    val citation: String,
    val implementingStatute: String,
    val requirement: String,
    val violationTrigger: String,
    val accountabilityRemedy: String,
    val severity: RuleSeverity,
    val status: RuleLifecycleStatus = RuleLifecycleStatus.ACTIVE,
    val isCustom: Boolean = false,
    val isModifiedFromBaseline: Boolean = false,
    val updatedAtUtc: String = ConstitutionalOfficialRulesEngine.BASELINE_TIMESTAMP,
)

data class RuleDraft(
    val code: String = "",
    val title: String = "",
    val branch: OfficialBranch = OfficialBranch.ALL_OFFICIALS,
    val citation: String = "",
    val implementingStatute: String = "",
    val requirement: String = "",
    val violationTrigger: String = "",
    val accountabilityRemedy: String = "",
    val severity: RuleSeverity = RuleSeverity.HIGH,
    val status: RuleLifecycleStatus = RuleLifecycleStatus.DRAFT,
    val revisionNote: String = "",
) {
    companion object {
        fun fromRule(rule: OfficialRule): RuleDraft = RuleDraft(
            code = rule.code,
            title = rule.title,
            branch = if (rule.branch == OfficialBranch.ALL) OfficialBranch.ALL_OFFICIALS else rule.branch,
            citation = rule.citation,
            implementingStatute = rule.implementingStatute,
            requirement = rule.requirement,
            violationTrigger = rule.violationTrigger,
            accountabilityRemedy = rule.accountabilityRemedy,
            severity = rule.severity,
            status = rule.status,
            revisionNote = "",
        )
    }
}

data class RuleValidationResult(
    val isValid: Boolean,
    val errors: List<String>,
    val warnings: List<String>,
)

data class RuleRevisionEntry(
    val sequence: Int,
    val timestampUtc: String,
    val action: String,
    val ruleId: String,
    val ruleCode: String,
    val summary: String,
    val prevHash: String,
    val entryHash: String,
)

data class OfficialAuditSubject(
    val officialName: String = "",
    val officeOrAgency: String = "",
    val jurisdiction: String = "",
    val caseNotes: String = "",
)

data class OfficialRulesWorkspaceState(
    val rules: List<OfficialRule>,
    val revisions: List<RuleRevisionEntry>,
    val auditSubject: OfficialAuditSubject = OfficialAuditSubject(),
    val findings: Map<String, RuleAuditFinding> = emptyMap(),
    val findingNotes: Map<String, String> = emptyMap(),
)

data class OfficialRulesScorecard(
    val totalRules: Int,
    val activeRules: Int,
    val customizedOrEdited: Int,
    val compliantCount: Int,
    val reviewNeededCount: Int,
    val violationCount: Int,
    val unreviewedCount: Int,
    val chainValid: Boolean,
)

data class OfficialRulesExportBundle(
    val jsonManifest: String,
    val htmlReport: String,
    val noticeDraftText: String,
    val sha256Digest: String,
    val generatedAtUtc: String,
    val scorecard: OfficialRulesScorecard,
)

object ConstitutionalOfficialRulesEngine {

    const val BASELINE_TIMESTAMP = "2026-01-01T00:00:00Z"
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"
    const val PLATFORM_HEADER =
        "Constitutional rules binding federal and state officials, grounded in \"We the People\" (Preamble), the Supremacy & Oath Clauses (Art. VI), Articles I–III, and the Bill of Rights. Create, edit, diff, revert, and audit rules locally with a SHA-256 hash-chained revision log."

    private const val PREFS_NAME = "anika_constitutional_official_rules"
    private const val PREFS_KEY_STATE = "workspace_state_json_v1"

    val baselineRules: List<OfficialRule> = listOf(
        OfficialRule(
            id = "rule_oath_supremacy",
            code = "CONST-OATH-01",
            title = "Oath of Office & Supremacy of the Constitution",
            branch = OfficialBranch.ALL_OFFICIALS,
            citation = "U.S. Const. Art. VI, cl. 2–3",
            implementingStatute = "5 U.S.C. § 3331",
            requirement = "Every federal and state legislator, executive officer, and judge must swear or affirm to support the U.S. Constitution as the supreme law of the land; no religious test may ever be required as a qualification for public office.",
            violationTrigger = "Refusing the oath, substituting loyalty to a private interest or unconstitutional directive over the Constitution, or imposing a religious qualification.",
            accountabilityRemedy = "Disqualification challenges, impeachment or removal proceedings, inspector general referral, FOIA record requests, and judicial review.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_leg_enumerated",
            code = "CONST-LEG-01",
            title = "Enumerated Powers Boundary",
            branch = OfficialBranch.LEGISLATIVE,
            citation = "U.S. Const. Art. I, § 8; Amend. X",
            implementingStatute = "5 U.S.C. § 706 (APA review of delegated acts)",
            requirement = "Congress may enact laws only within powers enumerated in the Constitution (taxation, borrowing, coining money and regulating its value, interstate commerce, necessary and proper execution).",
            violationTrigger = "Enacting statutes or delegating unchecked authority beyond constitutional limits or encroaching on powers reserved to the States or to the people.",
            accountabilityRemedy = "Constitutional challenge in federal court, First Amendment petitions for repeal, public comment on agency rules, and voter accountability.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_leg_appropriations",
            code = "CONST-LEG-02",
            title = "Appropriations & Public Treasury Accounting",
            branch = OfficialBranch.LEGISLATIVE,
            citation = "U.S. Const. Art. I, § 9, cl. 7",
            implementingStatute = "31 U.S.C. § 1341 (Antideficiency Act)",
            requirement = "No money may be drawn from the Treasury except pursuant to lawful congressional appropriations, and a regular statement and account of public receipts and expenditures must be published.",
            violationTrigger = "Spending public funds without statutory appropriation, concealing receipts/expenditures, or failing to publish regular Treasury accounting.",
            accountabilityRemedy = "GAO audit request (31 U.S.C. § 714), Antideficiency Act violation report to Congress/OMB, Inspector General complaint, and Treasury data audit.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_leg_foreign_emoluments",
            code = "CONST-LEG-03",
            title = "Foreign Emoluments, Gifts & Titles Prohibition",
            branch = OfficialBranch.ALL_OFFICIALS,
            citation = "U.S. Const. Art. I, § 9, cl. 8",
            implementingStatute = "5 U.S.C. § 7342 (Foreign Gifts & Decorations Act)",
            requirement = "No person holding an Office of Profit or Trust under the United States may accept any present, emolument, office, or title from a foreign state or monarch without the consent of Congress.",
            violationTrigger = "Accepting undisclosed payments, business benefits, gifts above statutory thresholds, or titles from foreign governments without congressional consent.",
            accountabilityRemedy = "House/Senate ethics complaint, Office of Government Ethics referral, financial disclosure audit (5 U.S.C. § 13103), and impeachment inquiry.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_leg_incompatibility",
            code = "CONST-LEG-04",
            title = "Incompatibility & Dual-Office Restriction",
            branch = OfficialBranch.LEGISLATIVE,
            citation = "U.S. Const. Art. I, § 6, cl. 2",
            implementingStatute = "House Rule XXIII / Senate Rule XXXVII",
            requirement = "No Senator or Representative may hold another federal civil office while serving in Congress, nor be appointed during that term to a civil office whose pay was increased during the term.",
            violationTrigger = "Simultaneous service in Congress and an executive/judicial federal office, or appointment to a newly created or pay-raised office during the same term.",
            accountabilityRemedy = "Chamber qualifications challenge, Ethics Committee complaint, and public quo warranto / declaratory challenges.",
            severity = RuleSeverity.HIGH,
        ),
        OfficialRule(
            id = "rule_leg_journal_discipline",
            code = "CONST-LEG-05",
            title = "Public Journal of Votes & Member Discipline",
            branch = OfficialBranch.LEGISLATIVE,
            citation = "U.S. Const. Art. I, § 5, cl. 2–3",
            implementingStatute = "2 U.S.C. § 21 (Congressional Record)",
            requirement = "Each House of Congress must keep and publish a Journal of proceedings, record Yeas and Nays when requested by one-fifth of those present, and may punish or expel (2/3 vote) disorderly members.",
            violationTrigger = "Secret roll-call votes lacking constitutional secrecy findings, altering official proceedings records, or failing to address misconduct rules.",
            accountabilityRemedy = "Public record demand, Ethics Committee filing, petition to chamber leadership, and constituent oversight.",
            severity = RuleSeverity.STANDARD,
        ),
        OfficialRule(
            id = "rule_leg_pay_amend27",
            code = "CONST-LEG-06",
            title = "Delayed Congressional Compensation Changes",
            branch = OfficialBranch.LEGISLATIVE,
            citation = "U.S. Const. Amend. XXVII",
            implementingStatute = "2 U.S.C. § 4501",
            requirement = "No law varying the compensation for the services of Senators and Representatives may take effect until an election of Representatives has intervened.",
            violationTrigger = "Implementing immediate mid-term pay raises for sitting members of Congress before a general House election intervenes.",
            accountabilityRemedy = "Taxpayer/public record challenge, GAO review request, and constitutional petition to Congress.",
            severity = RuleSeverity.HIGH,
        ),
        OfficialRule(
            id = "rule_exec_take_care",
            code = "CONST-EXEC-01",
            title = "Faithful Execution of the Laws (Take Care Clause)",
            branch = OfficialBranch.EXECUTIVE,
            citation = "U.S. Const. Art. II, § 3",
            implementingStatute = "5 U.S.C. § 706 (APA) · 18 U.S.C. § 208",
            requirement = "Executive officers must take care that the laws passed by Congress are faithfully executed, and may not unilaterally suspend statutes, rewrite legislation by memo, or selectively disregard legal mandates.",
            violationTrigger = "Ignoring statutory deadlines, enforcing repealed/nonexistent rules, unauthorized spending freezes, or issuing ultra vires executive directives.",
            accountabilityRemedy = "APA judicial review (5 U.S.C. § 706), Inspector General complaint, congressional oversight subpoena, and writ of mandamus petition.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_exec_domestic_emoluments",
            code = "CONST-EXEC-02",
            title = "Presidential Domestic Emoluments Limit",
            branch = OfficialBranch.EXECUTIVE,
            citation = "U.S. Const. Art. II, § 1, cl. 7",
            implementingStatute = "5 U.S.C. § 13103 (Ethics in Government Act)",
            requirement = "The President receives a fixed compensation that may neither increase nor decrease during the term, and may not receive any other emolument from the United States or any State.",
            violationTrigger = "Receiving outside government payments, contracts, subsidies, or benefits from federal or state treasuries during the presidential term.",
            accountabilityRemedy = "Congressional oversight investigation, GAO/OGE review, public financial disclosure audit, and impeachment inquiry.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_exec_appointments",
            code = "CONST-EXEC-03",
            title = "Senate Advice & Consent for Principal Officers",
            branch = OfficialBranch.EXECUTIVE,
            citation = "U.S. Const. Art. II, § 2, cl. 2",
            implementingStatute = "5 U.S.C. § 3345 (Federal Vacancies Reform Act)",
            requirement = "Ambassadors, Supreme Court Justices, and principal officers of the United States must be nominated by the President and confirmed by the Senate; temporary acting officers must obey FVRA limits.",
            violationTrigger = "Allowing unconfirmed persons to exercise principal-officer authority permanently or exceeding statutory acting-official time limits.",
            accountabilityRemedy = "GAO FVRA noncompliance referral, Senate oversight inquiry, and judicial challenge invalidating unauthorized agency actions.",
            severity = RuleSeverity.HIGH,
        ),
        OfficialRule(
            id = "rule_exec_impeachment",
            code = "CONST-EXEC-04",
            title = "Accountability for Treason, Bribery & High Crimes",
            branch = OfficialBranch.EXECUTIVE,
            citation = "U.S. Const. Art. II, § 4; Art. I, § 2–3",
            implementingStatute = "18 U.S.C. § 201 (Bribery & Graft)",
            requirement = "The President, Vice President, and all civil Officers of the United States are subject to impeachment by the House and removal upon Senate conviction for Treason, Bribery, or other high Crimes and Misdemeanors.",
            violationTrigger = "Soliciting/accepting bribes, obstructing justice, abusing official authority for private gain, or violating constitutional duties.",
            accountabilityRemedy = "DOJ Public Integrity Section referral, Inspector General report, congressional impeachment petition, and criminal prosecution post-office.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_jud_good_behavior",
            code = "CONST-JUD-01",
            title = "Good Behavior, Impartiality & Financial Recusal",
            branch = OfficialBranch.JUDICIAL,
            citation = "U.S. Const. Art. III, § 1",
            implementingStatute = "28 U.S.C. § 455 (Judicial Disqualification)",
            requirement = "Federal judges hold office during good behavior with protected compensation and must disqualify themselves from any proceeding where impartiality might reasonably be questioned or a financial interest exists.",
            violationTrigger = "Sitting on cases with undisclosed gifts, family/financial conflicts, ex parte influence, or willful misconduct outside good behavior.",
            accountabilityRemedy = "Judicial Conduct & Disability complaint (28 U.S.C. § 351), recusal motion, ethics disclosure audit, and House impeachment review.",
            severity = RuleSeverity.HIGH,
        ),
        OfficialRule(
            id = "rule_jud_jurisdiction",
            code = "CONST-JUD-02",
            title = "Case-or-Controversy & Constitutional Limits",
            branch = OfficialBranch.JUDICIAL,
            citation = "U.S. Const. Art. III, § 2",
            implementingStatute = "28 U.S.C. § 1331",
            requirement = "Federal judicial power extends only to actual Cases and Controversies under the Constitution, federal laws, and treaties — courts must decide disputes neutrally and within lawful jurisdiction.",
            violationTrigger = "Issuing binding orders outside subject-matter jurisdiction, advisory opinions without real dispute, or refusing to apply constitutional text.",
            accountabilityRemedy = "Appellate review, writ of mandamus/prohibition, en banc rehearing, and petition for Supreme Court certiorari.",
            severity = RuleSeverity.HIGH,
        ),
        OfficialRule(
            id = "rule_rights_1a_petition",
            code = "CONST-BOR-01",
            title = "Speech, Press, Assembly & Right to Petition",
            branch = OfficialBranch.BILL_OF_RIGHTS,
            citation = "U.S. Const. Amend. I",
            implementingStatute = "18 U.S.C. § 242 · 42 U.S.C. § 1983",
            requirement = "No official may abridge freedom of speech, press, peaceful assembly, religious exercise, or the right of the people to petition the government for a redress of grievances.",
            violationTrigger = "Retaliating against whistleblowers, citizens, or journalists; unlawful viewpoint censorship; blocking lawful petitioning or peaceful assembly.",
            accountabilityRemedy = "Civil rights action (42 U.S.C. § 1983 / Bivens), DOJ Civil Rights Division complaint, Inspector General whistleblower filing, and injunction.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_rights_4a_warrant",
            code = "CONST-BOR-02",
            title = "Probable Cause & Warrant Requirement",
            branch = OfficialBranch.BILL_OF_RIGHTS,
            citation = "U.S. Const. Amend. IV",
            implementingStatute = "Fed. R. Crim. P. 41 · 18 U.S.C. § 242",
            requirement = "Officials must respect the right of the people to be secure against unreasonable searches and seizures; warrants require probable cause, oath/affirmation, and particular description of places/items.",
            violationTrigger = "Warrantless searches lacking a recognized exception, general/overbroad warrants, or false affidavits submitted to obtain warrants.",
            accountabilityRemedy = "Motion to suppress evidence, internal affairs / OIG complaint, civil rights lawsuit (42 U.S.C. § 1983), and DOJ referral.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_rights_5a_due_process",
            code = "CONST-BOR-03",
            title = "Due Process, Self-Incrimination & Just Compensation",
            branch = OfficialBranch.BILL_OF_RIGHTS,
            citation = "U.S. Const. Amend. V",
            implementingStatute = "5 U.S.C. § 554 · 42 U.S.C. § 1983",
            requirement = "No person may be deprived of life, liberty, or property without due process of law, compelled to witness against themselves, placed twice in jeopardy, or have private property taken for public use without just compensation.",
            violationTrigger = "Punitive action or asset seizure without notice/hearing, coerced confessions, double jeopardy, or uncompensated property takings.",
            accountabilityRemedy = "Due process hearing demand, Tucker Act / takings claim, habeas corpus petition, appellate reversal, and OIG complaint.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_rights_14a_equal",
            code = "CONST-BOR-04",
            title = "Equal Protection & State Official Accountability",
            branch = OfficialBranch.BILL_OF_RIGHTS,
            citation = "U.S. Const. Amend. XIV, § 1",
            implementingStatute = "42 U.S.C. § 1983 · 18 U.S.C. § 242",
            requirement = "State and local officials may not abridge privileges or immunities of citizens, deprive any person of life, liberty, or property without due process, or deny equal protection of the laws.",
            violationTrigger = "Discriminatory enforcement, selective denial of statutory rights, arbitrary administrative penalties, or acting under color of law to violate rights.",
            accountabilityRemedy = "Civil rights suit under 42 U.S.C. § 1983, criminal referral under 18 U.S.C. § 242, State Attorney General complaint, and DOJ Civil Rights review.",
            severity = RuleSeverity.CRITICAL,
        ),
        OfficialRule(
            id = "rule_rights_14a_disqual",
            code = "CONST-BOR-05",
            title = "Oath-Breaker Disqualification Clause",
            branch = OfficialBranch.ALL_OFFICIALS,
            citation = "U.S. Const. Amend. XIV, § 3",
            implementingStatute = "18 U.S.C. § 2383 (as applicable by federal law)",
            requirement = "Officers who previously swore an oath to support the Constitution and engage in insurrection or rebellion against it, or give aid or comfort to its enemies, face disqualification unless Congress removes the disability by a 2/3 vote.",
            violationTrigger = "Engaging in insurrection or rebellion after taking a constitutional oath of office.",
            accountabilityRemedy = "Congressional enforcement legislation / proceedings under applicable federal law, ethics review, and official public record verification.",
            severity = RuleSeverity.HIGH,
        ),
    )

    fun initialState(): OfficialRulesWorkspaceState = OfficialRulesWorkspaceState(
        rules = baselineRules,
        revisions = listOf(
            createRevisionEntry(
                sequence = 1,
                timestampUtc = BASELINE_TIMESTAMP,
                action = "SEED_BASELINE",
                ruleId = "ALL",
                ruleCode = "CONST-ALL",
                summary = "Loaded ${baselineRules.size} constitutional rules governing federal and state officials.",
                prevHash = GENESIS_HASH,
            ),
        ),
    )

    fun loadState(context: Context): OfficialRulesWorkspaceState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(PREFS_KEY_STATE, null) ?: return initialState()
        return runCatching { deserializeState(raw) }.getOrElse { initialState() }
    }

    fun saveState(context: Context, state: OfficialRulesWorkspaceState) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(PREFS_KEY_STATE, serializeState(state)).apply()
    }

    fun filterRules(
        rules: List<OfficialRule>,
        branch: OfficialBranch,
        statusFilter: RuleLifecycleStatus?,
        query: String,
    ): List<OfficialRule> {
        val needle = query.trim().lowercase(Locale.US)
        return rules.filter { r ->
            val branchOk = branch == OfficialBranch.ALL || r.branch == branch
            val statusOk = statusFilter == null || r.status == statusFilter
            val textOk = needle.isBlank() ||
                r.code.lowercase(Locale.US).contains(needle) ||
                r.title.lowercase(Locale.US).contains(needle) ||
                r.citation.lowercase(Locale.US).contains(needle) ||
                r.implementingStatute.lowercase(Locale.US).contains(needle) ||
                r.requirement.lowercase(Locale.US).contains(needle) ||
                r.violationTrigger.lowercase(Locale.US).contains(needle) ||
                r.accountabilityRemedy.lowercase(Locale.US).contains(needle)
            branchOk && statusOk && textOk
        }
    }

    fun validateRuleDraft(
        draft: RuleDraft,
        existingRules: List<OfficialRule>,
        editingRuleId: String?,
    ): RuleValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val code = draft.code.trim()
        if (code.length < 3) errors.add("Rule code must be at least 3 characters (e.g., CONST-EX-05).")
        val dup = existingRules.any {
            it.id != editingRuleId && it.code.equals(code, ignoreCase = true)
        }
        if (dup) errors.add("Rule code \"$code\" is already in use by another rule.")
        if (draft.title.trim().length < 5) errors.add("Title must be at least 5 characters.")
        if (draft.citation.trim().length < 4) errors.add("Constitutional citation is required (e.g., U.S. Const. Art. VI).")
        if (draft.requirement.trim().length < 15) errors.add("Requirement text must be at least 15 characters.")
        if (draft.violationTrigger.trim().length < 10) errors.add("Violation trigger must be at least 10 characters.")
        if (draft.accountabilityRemedy.trim().length < 10) errors.add("Accountability remedy must be at least 10 characters.")

        if (!draft.citation.contains("Art", ignoreCase = true) &&
            !draft.citation.contains("Amend", ignoreCase = true) &&
            !draft.citation.contains("Preamble", ignoreCase = true) &&
            !draft.citation.contains("U.S. Const", ignoreCase = true)
        ) {
            warnings.add("Citation does not explicitly reference a U.S. Constitution Article, Amendment, or Preamble.")
        }
        if (draft.implementingStatute.isBlank()) {
            warnings.add("Consider adding an implementing federal statute (e.g., 5 U.S.C., 18 U.S.C., 31 U.S.C.).")
        }
        if (draft.code.contains("sovereign", ignoreCase = true) ||
            draft.title.contains("sovereign", ignoreCase = true)
        ) {
            warnings.add("Use exact Constitutional phrasing rather than informal labels.")
        }
        return RuleValidationResult(errors.isEmpty(), errors, warnings)
    }

    fun saveOrUpdateRule(
        state: OfficialRulesWorkspaceState,
        draft: RuleDraft,
        editingRuleId: String?,
        timestampUtc: String = nowUtcIso(),
    ): Pair<OfficialRulesWorkspaceState, RuleValidationResult> {
        val validation = validateRuleDraft(draft, state.rules, editingRuleId)
        if (!validation.isValid) return state to validation

        val safeBranch = if (draft.branch == OfficialBranch.ALL) OfficialBranch.ALL_OFFICIALS else draft.branch
        val existing = editingRuleId?.let { id -> state.rules.find { it.id == id } }
        val baseline = editingRuleId?.let { id -> baselineRules.find { it.id == id } }

        val updatedRule = OfficialRule(
            id = existing?.id ?: "custom_${UUID.randomUUID().toString().take(8)}",
            code = draft.code.trim().uppercase(Locale.US),
            title = draft.title.trim(),
            branch = safeBranch,
            citation = draft.citation.trim(),
            implementingStatute = draft.implementingStatute.trim(),
            requirement = draft.requirement.trim(),
            violationTrigger = draft.violationTrigger.trim(),
            accountabilityRemedy = draft.accountabilityRemedy.trim(),
            severity = draft.severity,
            status = draft.status,
            isCustom = existing?.isCustom ?: true,
            isModifiedFromBaseline = if (baseline != null) {
                !equalsRuleContent(baseline, draft, safeBranch)
            } else {
                false
            },
            updatedAtUtc = timestampUtc,
        )

        val newRules = if (existing != null) {
            state.rules.map { if (it.id == existing.id) updatedRule else it }
        } else {
            listOf(updatedRule) + state.rules
        }

        val action = when {
            existing == null -> "CREATE_RULE"
            baseline != null && updatedRule.isModifiedFromBaseline -> "EDIT_BASELINE"
            else -> "UPDATE_RULE"
        }
        val note = draft.revisionNote.trim().ifBlank {
            if (existing == null) "Added rule ${updatedRule.code}" else "Updated ${updatedRule.code} (${updatedRule.status.label})"
        }
        val rev = appendRevision(state.revisions, action, updatedRule.id, updatedRule.code, note, timestampUtc)
        return state.copy(rules = newRules, revisions = rev) to validation
    }

    fun cloneRuleAsDraft(
        state: OfficialRulesWorkspaceState,
        sourceRuleId: String,
        timestampUtc: String = nowUtcIso(),
    ): Pair<OfficialRulesWorkspaceState, OfficialRule?> {
        val src = state.rules.find { it.id == sourceRuleId } ?: return state to null
        val newCodeBase = "${src.code}-COPY"
        var candidate = newCodeBase
        var n = 2
        while (state.rules.any { it.code.equals(candidate, ignoreCase = true) }) {
            candidate = "$newCodeBase$n"
            n++
        }
        val cloned = src.copy(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            code = candidate,
            title = "${src.title} (Custom Draft)",
            status = RuleLifecycleStatus.DRAFT,
            isCustom = true,
            isModifiedFromBaseline = false,
            updatedAtUtc = timestampUtc,
        )
        val rev = appendRevision(
            state.revisions,
            "CLONE_RULE",
            cloned.id,
            cloned.code,
            "Cloned from ${src.code} into custom draft.",
            timestampUtc,
        )
        return state.copy(rules = listOf(cloned) + state.rules, revisions = rev) to cloned
    }

    fun revertRuleToBaseline(
        state: OfficialRulesWorkspaceState,
        ruleId: String,
        timestampUtc: String = nowUtcIso(),
    ): OfficialRulesWorkspaceState {
        val baseline = baselineRules.find { it.id == ruleId } ?: return state
        val newRules = state.rules.map { if (it.id == ruleId) baseline else it }
        val rev = appendRevision(
            state.revisions,
            "REVERT_BASELINE",
            baseline.id,
            baseline.code,
            "Reverted ${baseline.code} to constitutional baseline text.",
            timestampUtc,
        )
        return state.copy(rules = newRules, revisions = rev)
    }

    fun deleteCustomRule(
        state: OfficialRulesWorkspaceState,
        ruleId: String,
        timestampUtc: String = nowUtcIso(),
    ): OfficialRulesWorkspaceState {
        val target = state.rules.find { it.id == ruleId } ?: return state
        if (!target.isCustom) return state
        val rev = appendRevision(
            state.revisions,
            "DELETE_RULE",
            target.id,
            target.code,
            "Deleted custom rule ${target.code}.",
            timestampUtc,
        )
        return state.copy(
            rules = state.rules.filterNot { it.id == ruleId },
            revisions = rev,
            findings = state.findings - ruleId,
            findingNotes = state.findingNotes - ruleId,
        )
    }

    fun setRuleFinding(
        state: OfficialRulesWorkspaceState,
        ruleId: String,
        finding: RuleAuditFinding,
        note: String? = null,
    ): OfficialRulesWorkspaceState {
        val nextFindings = state.findings.toMutableMap().apply { put(ruleId, finding) }
        val nextNotes = if (note != null) {
            state.findingNotes.toMutableMap().apply {
                if (note.isBlank()) remove(ruleId) else put(ruleId, note.trim())
            }
        } else {
            state.findingNotes
        }
        return state.copy(findings = nextFindings, findingNotes = nextNotes)
    }

    fun computeRedlineDiff(rule: OfficialRule): List<RedlineDiffLine> {
        val baseline = baselineRules.find { it.id == rule.id } ?: return emptyList()
        val out = mutableListOf<RedlineDiffLine>()
        fun diffField(label: String, oldVal: String, newVal: String) {
            if (oldVal == newVal) {
                out.add(RedlineDiffLine(DiffLineKind.UNCHANGED, label, newVal))
            } else {
                out.add(RedlineDiffLine(DiffLineKind.REMOVED, label, oldVal))
                out.add(RedlineDiffLine(DiffLineKind.ADDED, label, newVal))
            }
        }
        diffField("Title", baseline.title, rule.title)
        diffField("Citation", baseline.citation, rule.citation)
        diffField("Implementing Statute", baseline.implementingStatute, rule.implementingStatute)
        diffField("Requirement", baseline.requirement, rule.requirement)
        diffField("Violation Trigger", baseline.violationTrigger, rule.violationTrigger)
        diffField("Accountability Remedy", baseline.accountabilityRemedy, rule.accountabilityRemedy)
        diffField("Severity", baseline.severity.label, rule.severity.label)
        diffField("Status", baseline.status.label, rule.status.label)
        return out
    }

    fun computeScorecard(state: OfficialRulesWorkspaceState): OfficialRulesScorecard {
        var compliant = 0
        var review = 0
        var flagged = 0
        var unreviewed = 0
        state.rules.forEach { r ->
            when (state.findings[r.id] ?: RuleAuditFinding.UNREVIEWED) {
                RuleAuditFinding.COMPLIANT -> compliant++
                RuleAuditFinding.REVIEW_NEEDED -> review++
                RuleAuditFinding.VIOLATION_FLAGGED -> flagged++
                RuleAuditFinding.UNREVIEWED -> unreviewed++
                RuleAuditFinding.NOT_APPLICABLE -> Unit
            }
        }
        return OfficialRulesScorecard(
            totalRules = state.rules.size,
            activeRules = state.rules.count { it.status == RuleLifecycleStatus.ACTIVE },
            customizedOrEdited = state.rules.count { it.isCustom || it.isModifiedFromBaseline },
            compliantCount = compliant,
            reviewNeededCount = review,
            violationCount = flagged,
            unreviewedCount = unreviewed,
            chainValid = verifyRevisionChain(state.revisions),
        )
    }

    fun verifyRevisionChain(entries: List<RuleRevisionEntry>): Boolean {
        if (entries.isEmpty()) return true
        var expectedPrev = GENESIS_HASH
        entries.forEachIndexed { idx, e ->
            if (e.sequence != idx + 1) return false
            if (e.prevHash != expectedPrev) return false
            val recomputed = computeEntryHash(e.sequence, e.timestampUtc, e.action, e.ruleId, e.ruleCode, e.summary, e.prevHash)
            if (e.entryHash != recomputed) return false
            expectedPrev = e.entryHash
        }
        return true
    }

    fun exportBundle(
        state: OfficialRulesWorkspaceState,
        generatedAtUtc: String = nowUtcIso(),
    ): OfficialRulesExportBundle {
        val scorecard = computeScorecard(state)
        val root = JSONObject().apply {
            put("title", "U.S. Constitutional Rules for Government Officials — Rulebook & Audit")
            put("generatedAtUtc", generatedAtUtc)
            put("constitutionalBasis", "U.S. Const. Preamble ('We the People'); Art. VI, cl. 2–3; Arts. I–III; Amends. I, IV, V, X, XIV, XXVII")
            put("chainIntegrityValid", scorecard.chainValid)
            put("auditSubject", JSONObject().apply {
                put("officialName", state.auditSubject.officialName)
                put("officeOrAgency", state.auditSubject.officeOrAgency)
                put("jurisdiction", state.auditSubject.jurisdiction)
                put("caseNotes", state.auditSubject.caseNotes)
            })
            put("scorecard", JSONObject().apply {
                put("totalRules", scorecard.totalRules)
                put("activeRules", scorecard.activeRules)
                put("customizedOrEdited", scorecard.customizedOrEdited)
                put("compliant", scorecard.compliantCount)
                put("reviewNeeded", scorecard.reviewNeededCount)
                put("violationsFlagged", scorecard.violationCount)
                put("unreviewed", scorecard.unreviewedCount)
            })
            put("rules", JSONArray().apply {
                state.rules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("code", r.code)
                        put("title", r.title)
                        put("branch", r.branch.name)
                        put("citation", r.citation)
                        put("implementingStatute", r.implementingStatute)
                        put("requirement", r.requirement)
                        put("violationTrigger", r.violationTrigger)
                        put("accountabilityRemedy", r.accountabilityRemedy)
                        put("severity", r.severity.name)
                        put("status", r.status.name)
                        put("isCustom", r.isCustom)
                        put("isModifiedFromBaseline", r.isModifiedFromBaseline)
                        put("updatedAtUtc", r.updatedAtUtc)
                        put("finding", (state.findings[r.id] ?: RuleAuditFinding.UNREVIEWED).name)
                        val note = state.findingNotes[r.id].orEmpty()
                        if (note.isNotBlank()) put("findingNote", note)
                    })
                }
            })
            put("revisions", JSONArray().apply {
                state.revisions.forEach { rev ->
                    put(JSONObject().apply {
                        put("sequence", rev.sequence)
                        put("timestampUtc", rev.timestampUtc)
                        put("action", rev.action)
                        put("ruleCode", rev.ruleCode)
                        put("summary", rev.summary)
                        put("prevHash", rev.prevHash)
                        put("entryHash", rev.entryHash)
                    })
                }
            })
        }
        val json = root.toString(2)
        val digest = sha256Hex(json)

        val flaggedRules = state.rules.filter { state.findings[it.id] == RuleAuditFinding.VIOLATION_FLAGGED }
        val subjectLabel = state.auditSubject.officialName.ifBlank { "[Official Name / Office]" }
        val agencyLabel = state.auditSubject.officeOrAgency.ifBlank { "[Office / Agency]" }
        val jurisdictionLabel = state.auditSubject.jurisdiction.ifBlank { "[Jurisdiction]" }

        val notice = buildString {
            appendLine("CONSTITUTIONAL ACCOUNTABILITY & REDRESS NOTICE")
            appendLine("Generated UTC: $generatedAtUtc")
            appendLine("Evidence SHA-256 Digest: $digest")
            appendLine()
            appendLine("Basis: U.S. Constitution, Preamble (\"We the People\"), Article VI cl. 2–3 (Supremacy & Oath),")
            appendLine("and Amendment I (Right to Petition the Government for a Redress of Grievances).")
            appendLine()
            appendLine("Subject Official: $subjectLabel")
            appendLine("Office / Agency:  $agencyLabel")
            appendLine("Jurisdiction:     $jurisdictionLabel")
            if (state.auditSubject.caseNotes.isNotBlank()) {
                appendLine("Record Notes:     ${state.auditSubject.caseNotes}")
            }
            appendLine()
            if (flaggedRules.isEmpty()) {
                appendLine("Summary: ${scorecard.totalRules} constitutional rules indexed; ${scorecard.compliantCount} marked compliant, ${scorecard.reviewNeededCount} needing review, 0 violations flagged.")
            } else {
                appendLine("FLAGGED CONSTITUTIONAL RULE VIOLATIONS (${flaggedRules.size}):")
                flaggedRules.forEachIndexed { idx, r ->
                    appendLine("${idx + 1}. [${r.code}] ${r.title} (${r.citation})")
                    if (r.implementingStatute.isNotBlank()) appendLine("   Statute: ${r.implementingStatute}")
                    appendLine("   Rule:    ${r.requirement}")
                    appendLine("   Trigger: ${r.violationTrigger}")
                    appendLine("   Remedy:  ${r.accountabilityRemedy}")
                    state.findingNotes[r.id]?.takeIf { it.isNotBlank() }?.let {
                        appendLine("   Notes:   $it")
                    }
                    appendLine()
                }
            }
            appendLine("Requested Action: Review the cited constitutional and statutory obligations, preserve all public records,")
            appendLine("and respond through lawful oversight, Inspector General, ethics, judicial, or congressional channels.")
        }

        val ruleRows = state.rules.joinToString("\n") { r ->
            val finding = (state.findings[r.id] ?: RuleAuditFinding.UNREVIEWED).label
            """
            <tr>
              <td><strong>${esc(r.code)}</strong><br/><span class="meta">${esc(r.branch.shortLabel)} · ${esc(r.severity.label)}</span></td>
              <td><strong>${esc(r.title)}</strong><br/><span class="meta">${esc(r.citation)}</span></td>
              <td>${esc(r.requirement)}<br/><span class="meta">Trigger: ${esc(r.violationTrigger)}</span></td>
              <td>${esc(r.accountabilityRemedy)}<br/><span class="badge">${esc(finding)}</span></td>
            </tr>
            """.trimIndent()
        }

        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Constitutional Rules for Government Officials</title>
<style>
  body { background:#070b12; color:#eef4ff; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; padding:18px; line-height:1.45; }
  .wrap { max-width:1100px; margin:0 auto; }
  .hero { background:#0f1622; border:1px solid #38bdf8; border-radius:14px; padding:18px; margin-bottom:14px; }
  .meta { font-size:11px; color:#9eb0c9; }
  .badge { display:inline-block; margin-top:4px; font-size:10px; font-weight:700; color:#38bdf8; background:rgba(56,189,248,0.14); padding:2px 7px; border-radius:6px; }
  table { width:100%; border-collapse:collapse; background:#0f1622; border-radius:12px; overflow:hidden; font-size:12px; }
  th, td { padding:10px; border-bottom:1px solid #263449; text-align:left; vertical-align:top; }
  th { background:#161f30; color:#9eb0c9; font-size:11px; text-transform:uppercase; }
</style>
</head>
<body>
<div class="wrap">
  <div class="hero">
    <h1>Constitutional Rules for Government Officials</h1>
    <p>${esc(PLATFORM_HEADER)}</p>
    <p class="meta">Subject: ${esc(subjectLabel)} · ${esc(agencyLabel)} · Generated ${esc(generatedAtUtc)} · Hash Chain Valid: ${scorecard.chainValid}</p>
    <p class="meta">SHA-256 Digest: ${esc(digest)}</p>
  </div>
  <table>
    <thead><tr><th>Code</th><th>Rule &amp; Citation</th><th>Requirement &amp; Trigger</th><th>Remedy &amp; Finding</th></tr></thead>
    <tbody>$ruleRows</tbody>
  </table>
</div>
</body>
</html>
        """.trimIndent()

        return OfficialRulesExportBundle(
            jsonManifest = json,
            htmlReport = html,
            noticeDraftText = notice,
            sha256Digest = digest,
            generatedAtUtc = generatedAtUtc,
            scorecard = scorecard,
        )
    }

    private fun equalsRuleContent(base: OfficialRule, draft: RuleDraft, branch: OfficialBranch): Boolean =
        base.code.equals(draft.code.trim(), ignoreCase = true) &&
            base.title == draft.title.trim() &&
            base.branch == branch &&
            base.citation == draft.citation.trim() &&
            base.implementingStatute == draft.implementingStatute.trim() &&
            base.requirement == draft.requirement.trim() &&
            base.violationTrigger == draft.violationTrigger.trim() &&
            base.accountabilityRemedy == draft.accountabilityRemedy.trim() &&
            base.severity == draft.severity &&
            base.status == draft.status

    private fun appendRevision(
        current: List<RuleRevisionEntry>,
        action: String,
        ruleId: String,
        ruleCode: String,
        summary: String,
        timestampUtc: String,
    ): List<RuleRevisionEntry> {
        val prev = current.lastOrNull()?.entryHash ?: GENESIS_HASH
        val seq = current.size + 1
        return current + createRevisionEntry(seq, timestampUtc, action, ruleId, ruleCode, summary, prev)
    }

    private fun createRevisionEntry(
        sequence: Int,
        timestampUtc: String,
        action: String,
        ruleId: String,
        ruleCode: String,
        summary: String,
        prevHash: String,
    ): RuleRevisionEntry {
        val hash = computeEntryHash(sequence, timestampUtc, action, ruleId, ruleCode, summary, prevHash)
        return RuleRevisionEntry(sequence, timestampUtc, action, ruleId, ruleCode, summary, prevHash, hash)
    }

    private fun computeEntryHash(
        sequence: Int,
        timestampUtc: String,
        action: String,
        ruleId: String,
        ruleCode: String,
        summary: String,
        prevHash: String,
    ): String = sha256Hex("$sequence|$timestampUtc|$action|$ruleId|$ruleCode|$summary|$prevHash")

    internal fun serializeState(state: OfficialRulesWorkspaceState): String = JSONObject().apply {
        put("auditSubject", JSONObject().apply {
            put("officialName", state.auditSubject.officialName)
            put("officeOrAgency", state.auditSubject.officeOrAgency)
            put("jurisdiction", state.auditSubject.jurisdiction)
            put("caseNotes", state.auditSubject.caseNotes)
        })
        put("rules", JSONArray().apply {
            state.rules.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("code", r.code)
                    put("title", r.title)
                    put("branch", r.branch.name)
                    put("citation", r.citation)
                    put("implementingStatute", r.implementingStatute)
                    put("requirement", r.requirement)
                    put("violationTrigger", r.violationTrigger)
                    put("accountabilityRemedy", r.accountabilityRemedy)
                    put("severity", r.severity.name)
                    put("status", r.status.name)
                    put("isCustom", r.isCustom)
                    put("isModifiedFromBaseline", r.isModifiedFromBaseline)
                    put("updatedAtUtc", r.updatedAtUtc)
                })
            }
        })
        put("revisions", JSONArray().apply {
            state.revisions.forEach { rev ->
                put(JSONObject().apply {
                    put("sequence", rev.sequence)
                    put("timestampUtc", rev.timestampUtc)
                    put("action", rev.action)
                    put("ruleId", rev.ruleId)
                    put("ruleCode", rev.ruleCode)
                    put("summary", rev.summary)
                    put("prevHash", rev.prevHash)
                    put("entryHash", rev.entryHash)
                })
            }
        })
        put("findings", JSONObject().apply {
            state.findings.forEach { (k, v) -> put(k, v.name) }
        })
        put("findingNotes", JSONObject().apply {
            state.findingNotes.forEach { (k, v) -> put(k, v) }
        })
    }.toString()

    internal fun deserializeState(raw: String): OfficialRulesWorkspaceState {
        val obj = JSONObject(raw)
        val subjObj = obj.optJSONObject("auditSubject")
        val subject = OfficialAuditSubject(
            officialName = subjObj?.optString("officialName").orEmpty(),
            officeOrAgency = subjObj?.optString("officeOrAgency").orEmpty(),
            jurisdiction = subjObj?.optString("jurisdiction").orEmpty(),
            caseNotes = subjObj?.optString("caseNotes").orEmpty(),
        )
        val rulesArr = obj.optJSONArray("rules") ?: return initialState()
        val rules = buildList {
            for (i in 0 until rulesArr.length()) {
                val r = rulesArr.getJSONObject(i)
                add(
                    OfficialRule(
                        id = r.getString("id"),
                        code = r.getString("code"),
                        title = r.getString("title"),
                        branch = runCatching { OfficialBranch.valueOf(r.getString("branch")) }.getOrDefault(OfficialBranch.ALL_OFFICIALS),
                        citation = r.getString("citation"),
                        implementingStatute = r.optString("implementingStatute"),
                        requirement = r.getString("requirement"),
                        violationTrigger = r.getString("violationTrigger"),
                        accountabilityRemedy = r.getString("accountabilityRemedy"),
                        severity = runCatching { RuleSeverity.valueOf(r.getString("severity")) }.getOrDefault(RuleSeverity.HIGH),
                        status = runCatching { RuleLifecycleStatus.valueOf(r.getString("status")) }.getOrDefault(RuleLifecycleStatus.ACTIVE),
                        isCustom = r.optBoolean("isCustom", false),
                        isModifiedFromBaseline = r.optBoolean("isModifiedFromBaseline", false),
                        updatedAtUtc = r.optString("updatedAtUtc", BASELINE_TIMESTAMP),
                    ),
                )
            }
        }
        val revArr = obj.optJSONArray("revisions")
        val revisions = buildList {
            if (revArr != null) {
                for (i in 0 until revArr.length()) {
                    val v = revArr.getJSONObject(i)
                    add(
                        RuleRevisionEntry(
                            sequence = v.getInt("sequence"),
                            timestampUtc = v.getString("timestampUtc"),
                            action = v.getString("action"),
                            ruleId = v.getString("ruleId"),
                            ruleCode = v.getString("ruleCode"),
                            summary = v.getString("summary"),
                            prevHash = v.getString("prevHash"),
                            entryHash = v.getString("entryHash"),
                        ),
                    )
                }
            }
        }
        val findingsObj = obj.optJSONObject("findings")
        val findings = buildMap {
            findingsObj?.keys()?.forEach { key ->
                runCatching { RuleAuditFinding.valueOf(findingsObj.getString(key)) }
                    .getOrNull()?.let { put(key, it) }
            }
        }
        val notesObj = obj.optJSONObject("findingNotes")
        val notes = buildMap {
            notesObj?.keys()?.forEach { key ->
                put(key, notesObj.getString(key))
            }
        }
        return OfficialRulesWorkspaceState(
            rules = if (rules.isEmpty()) baselineRules else rules,
            revisions = if (revisions.isEmpty()) initialState().revisions else revisions,
            auditSubject = subject,
            findings = findings,
            findingNotes = notes,
        )
    }

    private fun esc(input: String): String = input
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
