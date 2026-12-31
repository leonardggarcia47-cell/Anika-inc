package com.example.legalai

import java.util.Locale

enum class SheriffMdToolType(
    val slugPrefix: String,
    val label: String,
    val shortLabel: String,
    val primaryAuthority: String,
) {
    SHERIFF_AUDIT_REPORT(
        slugPrefix = "sheriff-audit",
        label = "Sheriff Dept. Audit Report (.md)",
        shortLabel = "Audit",
        primaryAuthority = "34 U.S.C. § 12601 · Public Records Laws",
    ),
    MISCONDUCT_CITATION(
        slugPrefix = "misconduct-citation",
        label = "Misconduct Citation Sheet (.md)",
        shortLabel = "Citation",
        primaryAuthority = "U.S. Const. amends. IV / XIV · 18 U.S.C. § 242",
    ),
    QUALIFIED_IMMUNITY_CHALLENGE(
        slugPrefix = "qi-challenge",
        label = "Qualified Immunity Challenge Brief (.md)",
        shortLabel = "QI Brief",
        primaryAuthority = "42 U.S.C. § 1983 · Garner · Hope · Monell",
    ),
    CONSTITUTIONAL_QI_CHALLENGE(
        slugPrefix = "constitutional-qi-brief",
        label = "Constitutional & Supremacy QI Brief (.md)",
        shortLabel = "Const. QI",
        primaryAuthority = "U.S. Const. art. VI cl. 2 · amends. IV/V/XIV · 18 U.S.C. §§ 242, 1385",
    ),
    PUBLIC_RECORDS_FOIA(
        slugPrefix = "public-records",
        label = "Public Records / FOIA Demand (.md)",
        shortLabel = "Records",
        primaryAuthority = "State Open Records Acts · 5 U.S.C. § 552",
    ),
    OVERSIGHT_REFERRAL_MEMO(
        slugPrefix = "oversight-referral",
        label = "DOJ / POST / Prosecutor Referral (.md)",
        shortLabel = "Referral",
        primaryAuthority = "34 U.S.C. § 12601 · 18 U.S.C. § 242 · Brady/Giglio",
    ),
    MD_INDEX_MANIFEST(
        slugPrefix = "oversight-index",
        label = "Connected MD Graph Index (.md)",
        shortLabel = "Index",
        primaryAuthority = "YAML Frontmatter + [[wikilink]] Manifest",
    ),
}

enum class SheriffAuditCategory(
    val id: String,
    val label: String,
    val legalBenchmark: String,
) {
    USE_OF_FORCE_POLICY("uof_policy", "Written Use-of-Force & De-escalation Policy", "Graham v. Connor / Garner standards"),
    DEADLY_FORCE_REVIEW("deadly_force", "Independent Deadly-Force Review Board", "Timely independent investigation protocol"),
    BWC_RETENTION("bwc_retention", "Body-Worn Camera Activation & Retention", "Public preservation & anti-spoliation policy"),
    IN_CUSTODY_DEATHS("custody_deaths", "In-Custody Mortality & Medical Logs", "Death in Custody Reporting Act (34 U.S.C. § 60105)"),
    BRADY_GIGLIO_LIST("brady_giglio", "Brady / Giglio Officer Disclosure Tracking", "Brady v. Maryland / Giglio v. U.S."),
    INTERNAL_AFFAIRS("ia_transparency", "Internal Affairs & Discipline Transparency", "Sustained-finding disclosure & complaint intake"),
    PATTERN_HISTORY("pattern_history", "Litigation, Settlement & DOJ Consent Review", "34 U.S.C. § 12601 pattern-or-practice indicators"),
    CIVILIAN_OVERSIGHT("civilian_oversight", "Independent Civilian Oversight Authority", "Subpoena / audit / policy recommendation power"),
    RECORDS_TIMELINESS("records_timeliness", "Public-Records / FOIA Compliance", "Statutory response timelines & fee fairness"),
    CRISIS_TRAINING("crisis_training", "De-escalation, Medical & CIT Training", "City of Canton v. Harris failure-to-train check"),
}

enum class AuditScoreStatus(val label: String, val points: Int) {
    COMPLIANT("Compliant", 2),
    PARTIAL("Partial / Unclear", 1),
    DEFICIENT("Deficient / Missing", 0),
    NOT_VERIFIED("Pending Records", 0),
}

enum class MisconductCategory(
    val label: String,
    val constitutionalHook: String,
    val primaryCases: List<String>,
    val nonQiPathways: List<String>,
) {
    DEADLY_FORCE(
        label = "Unreasonable Deadly Force / Fatal Shooting",
        constitutionalHook = "U.S. Const. amend. IV (Seizure / Deadly Force)",
        primaryCases = listOf("Tennessee v. Garner, 471 U.S. 1 (1985)", "Graham v. Connor, 490 U.S. 386 (1989)"),
        nonQiPathways = listOf("Monell county liability (no QI)", "18 U.S.C. § 242 criminal referral (no QI)", "State wrongful-death / civil rights statute"),
    ),
    EXCESSIVE_NON_LETHAL(
        label = "Excessive Non-Lethal Force / Restraint / Asphyxia",
        constitutionalHook = "U.S. Const. amends. IV / XIV",
        primaryCases = listOf("Graham v. Connor, 490 U.S. 386 (1989)", "Kingsley v. Hendrickson, 576 U.S. 389 (2015)"),
        nonQiPathways = listOf("Monell failure-to-train (City of Canton)", "DOJ § 12601 pattern-or-practice", "POST decertification complaint"),
    ),
    CUSTODY_MEDICAL_NEGLECT(
        label = "In-Custody Medical Neglect / Preventable Death",
        constitutionalHook = "U.S. Const. amends. VIII / XIV (Due Process)",
        primaryCases = listOf("Estelle v. Gamble, 429 U.S. 97 (1976)", "Taylor v. Riojas, 592 U.S. 7 (2020)"),
        nonQiPathways = listOf("County Monell custom/policy claim (no QI)", "Death in Custody Reporting Act audit", "Injunctive jail-condition relief (no QI)"),
    ),
    FAILURE_TO_INTERVENE(
        label = "Failure to Intervene / Duty to Protect",
        constitutionalHook = "U.S. Const. amend. IV / XIV",
        primaryCases = listOf("Hope v. Pelzer, 536 U.S. 730 (2002)", "Graham v. Connor, 490 U.S. 386 (1989)"),
        nonQiPathways = listOf("Individual bystander-liability § 1983 count", "Supervisory liability / Monell policy review"),
    ),
    UNLAWFUL_SEIZURE_SEARCH(
        label = "Unlawful Stop, Detention, or Warrantless Search",
        constitutionalHook = "U.S. Const. amend. IV",
        primaryCases = listOf("Terry v. Ohio, 392 U.S. 1 (1968)", "Mapp v. Ohio, 367 U.S. 643 (1961)"),
        nonQiPathways = listOf("Criminal motion to suppress", "§ 1983 declaratory/injunctive claim"),
    ),
    EVIDENCE_BRADY_SUPPRESSION(
        label = "BWC Spoliation / Brady-Giglio Nondisclosure",
        constitutionalHook = "U.S. Const. amends. V / XIV (Due Process)",
        primaryCases = listOf("Brady v. Maryland, 373 U.S. 83 (1963)", "Giglio v. United States, 405 U.S. 150 (1972)"),
        nonQiPathways = listOf("FRCP 37(e) spoliation sanctions", "Prosecutor Brady notification / court motion"),
    ),
    FIRST_AMEND_RETALIATION(
        label = "Retaliation Against Recording / Speech",
        constitutionalHook = "U.S. Const. amend. I",
        primaryCases = listOf("New York Times Co. v. Sullivan, 376 U.S. 254 (1964)"),
        nonQiPathways = listOf("§ 1983 First Amendment claim", "Official-capacity injunctive relief"),
    ),
}

data class QiAuthorityRef(
    val id: String,
    val title: String,
    val citation: String,
    val roleInFatalForceOrQi: String,
    val eliminatesOrBypassesQi: Boolean,
)

object SheriffOversightMarkdownTemplates {

    val qiAuthorities: List<QiAuthorityRef> = listOf(
        QiAuthorityRef(
            id = "auth_garner",
            title = "Tennessee v. Garner",
            citation = "471 U.S. 1 (1985)",
            roleInFatalForceOrQi = "Deadly force to prevent escape is unconstitutional unless the officer has probable cause the suspect poses a significant threat of death or serious physical injury.",
            eliminatesOrBypassesQi = false,
        ),
        QiAuthorityRef(
            id = "auth_graham",
            title = "Graham v. Connor",
            citation = "490 U.S. 386 (1989)",
            roleInFatalForceOrQi = "Objective reasonableness test for force during arrest/seizure: crime severity, immediate threat, and active resistance/flight.",
            eliminatesOrBypassesQi = false,
        ),
        QiAuthorityRef(
            id = "auth_hope",
            title = "Hope v. Pelzer",
            citation = "536 U.S. 730 (2002)",
            roleInFatalForceOrQi = "Defeats qualified immunity without an identical prior case where a general constitutional rule gave officials 'fair warning' of obvious unlawfulness.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_taylor",
            title = "Taylor v. Riojas",
            citation = "592 U.S. 7 (2020)",
            roleInFatalForceOrQi = "Reaffirmed that egregious, obviously unconstitutional conduct strips qualified immunity even without a prior case on exact matching facts.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_rivas",
            title = "Rivas-Villegas v. Cortesluna",
            citation = "595 U.S. 1 (2021)",
            roleInFatalForceOrQi = "Reminds plaintiffs that outside obvious-violation cases, courts require fact-specific controlling precedent placing the question beyond debate.",
            eliminatesOrBypassesQi = false,
        ),
        QiAuthorityRef(
            id = "auth_kingsley",
            title = "Kingsley v. Hendrickson",
            citation = "576 U.S. 389 (2015)",
            roleInFatalForceOrQi = "Pretrial detainees need only prove force was objectively unreasonable under the 14th Amendment — not subjective malice.",
            eliminatesOrBypassesQi = false,
        ),
        QiAuthorityRef(
            id = "auth_monell",
            title = "Monell v. Dept. of Social Services",
            citation = "436 U.S. 658 (1978)",
            roleInFatalForceOrQi = "Counties/municipalities CANNOT assert qualified immunity when an official policy, custom, or ratified practice caused the constitutional violation.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_canton",
            title = "City of Canton v. Harris",
            citation = "489 U.S. 378 (1989)",
            roleInFatalForceOrQi = "Deliberate indifference in failing to train officers on recurring deadly-force or medical-care duties creates county liability without QI.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_242",
            title = "Federal Criminal Civil Rights",
            citation = "18 U.S.C. § 242",
            roleInFatalForceOrQi = "Criminal prosecution for willful deprivation of rights under color of law (enhanced penalties when death results). Qualified immunity does NOT apply.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_12601",
            title = "DOJ Pattern-or-Practice Authority",
            citation = "34 U.S.C. § 12601",
            roleInFatalForceOrQi = "Authorizes U.S. Attorney General civil suits for systemic unconstitutional policing and court-enforced consent decrees. Qualified immunity does NOT bar relief.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_co_sb217",
            title = "Colorado Enhance Law Enforcement Integrity Act",
            citation = "C.R.S. § 13-21-131(2)(b)",
            roleInFatalForceOrQi = "State-law statutory cause of action for constitutional violations where qualified immunity is expressly NOT a defense.",
            eliminatesOrBypassesQi = true,
        ),
        QiAuthorityRef(
            id = "auth_nm_cra",
            title = "New Mexico Civil Rights Act",
            citation = "N.M. Stat. Ann. § 41-4A-4",
            roleInFatalForceOrQi = "State-law civil rights remedy expressly eliminating qualified immunity as a defense against state constitutional claims.",
            eliminatesOrBypassesQi = true,
        ),
    )

    fun frontmatter(
        nodeId: String,
        fileName: String,
        type: SheriffMdToolType,
        title: String,
        agencyName: String,
        countyState: String,
        createdAtUtc: String,
        linkedSlugs: List<String>,
        prevHash: String,
        tags: List<String>,
    ): String = buildString {
        appendLine("---")
        appendLine("id: $nodeId")
        appendLine("file: $fileName")
        appendLine("type: ${type.slugPrefix}")
        appendLine("title: \"${title.replace("\"", "'")}\"")
        appendLine("agency: \"${agencyName.replace("\"", "'")}\"")
        appendLine("county_state: \"${countyState.replace("\"", "'")}\"")
        appendLine("authority: \"${type.primaryAuthority}\"")
        appendLine("created_utc: $createdAtUtc")
        appendLine("prev_hash: $prevHash")
        appendLine("links: [${linkedSlugs.joinToString(", ") { "\"$it\"" }}]")
        appendLine("tags: [${tags.joinToString(", ") { "\"$it\"" }}]")
        appendLine("notice: \"Informational documentation only — not legal advice; not affiliated with any government agency.\"")
        appendLine("---")
        appendLine()
    }

    fun renderAuditMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        scores: Map<SheriffAuditCategory, AuditScoreStatus>,
        notes: String,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): Pair<Int, String> {
        val maxPoints = SheriffAuditCategory.entries.size * 2
        val earned = SheriffAuditCategory.entries.sumOf { (scores[it] ?: AuditScoreStatus.NOT_VERIFIED).points }
        val pct = if (maxPoints > 0) (earned * 100) / maxPoints else 0
        val rating = when {
            pct >= 80 -> "Strong Transparency Baseline"
            pct >= 55 -> "Moderate Gaps — Targeted Records Requests Advised"
            else -> "High Risk / Significant Oversight Deficiencies Documented"
        }

        val md = buildString {
            append(
                frontmatter(
                    nodeId = nodeId,
                    fileName = fileName,
                    type = SheriffMdToolType.SHERIFF_AUDIT_REPORT,
                    title = "Sheriff Department Audit — $agencyName",
                    agencyName = agencyName,
                    countyState = countyState,
                    createdAtUtc = createdAtUtc,
                    linkedSlugs = linkedSlugs,
                    prevHash = prevHash,
                    tags = listOf("sheriff-audit", "oversight", "public-records", "md-connection"),
                ),
            )
            appendLine("# County Sheriff Department Oversight Audit: $agencyName")
            appendLine()
            appendLine("> **Jurisdiction:** $countyState  ")
            appendLine("> **Transparency & Compliance Score:** **$earned / $maxPoints ($pct%)** — *$rating*  ")
            appendLine("> **Audit Date (UTC):** $createdAtUtc  ")
            appendLine("> **Legal Status:** User-entered public-oversight assessment for informational & legal-review purposes only. Not an official government finding.")
            appendLine()
            appendLine("## Connected Markdown Links")
            if (linkedSlugs.isEmpty()) {
                appendLine("- *(None yet — generate a Citation, QI Brief, or FOIA `.md` to auto-connect.)*")
            } else {
                linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
            }
            appendLine()
            appendLine("## Audit Scorecard (10 Accountability Domains)")
            appendLine()
            appendLine("| # | Domain | Status | Points | Legal Benchmark |")
            appendLine("|---|---|---|---|---|")
            SheriffAuditCategory.entries.forEachIndexed { idx, cat ->
                val st = scores[cat] ?: AuditScoreStatus.NOT_VERIFIED
                appendLine("| ${idx + 1} | ${cat.label} | ${st.label} | ${st.points}/2 | ${cat.legalBenchmark} |")
            }
            appendLine()
            appendLine("## Deficient or Pending Domains (Recommended Records Targets)")
            val gaps = SheriffAuditCategory.entries.filter {
                val st = scores[it] ?: AuditScoreStatus.NOT_VERIFIED
                st == AuditScoreStatus.DEFICIENT || st == AuditScoreStatus.NOT_VERIFIED
            }
            if (gaps.isEmpty()) {
                appendLine("- All 10 domains marked Compliant or Partial. Continue periodic re-verification.")
            } else {
                gaps.forEach { cat ->
                    appendLine("- [ ] Request documentary proof for **${cat.label}** (*${cat.legalBenchmark}*).")
                }
            }
            if (notes.isNotBlank()) {
                appendLine()
                appendLine("## Field & Source Notes")
                appendLine(notes.trim())
            }
        }
        return pct to md
    }

    fun renderMisconductCitationMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        category: MisconductCategory,
        involvedRoleOrUnit: String,
        factualSummary: String,
        policyViolated: String,
        evidenceRefs: List<String>,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): String = buildString {
        append(
            frontmatter(
                nodeId = nodeId,
                fileName = fileName,
                type = SheriffMdToolType.MISCONDUCT_CITATION,
                title = "Misconduct Citation — ${category.label}",
                agencyName = agencyName,
                countyState = countyState,
                createdAtUtc = createdAtUtc,
                linkedSlugs = linkedSlugs,
                prevHash = prevHash,
                tags = listOf("misconduct-citation", "civil-rights", "fre-902", "md-connection"),
            ),
        )
        appendLine("# Misconduct Citation Sheet: $nodeId")
        appendLine()
        appendLine("> **Agency:** $agencyName ($countyState)  ")
        appendLine("> **Incident Date:** ${incidentDate.ifBlank { "Date Pending Verification" }}  ")
        appendLine("> **Role / Unit / Badge (if public record):** ${involvedRoleOrUnit.ifBlank { "Deputy / Unit TBD (do not enter unverified personal PII)" }}  ")
        appendLine("> **Notice:** Allegations documented below are **unadjudicated factual assertions** entered for legal review, preservation, and formal filing/referral — not judicial findings.")
        appendLine()
        appendLine("## Primary Classification & Controlling Law")
        appendLine("- **Category:** ${category.label}")
        appendLine("- **Constitutional / Statutory Hook:** `${category.constitutionalHook}`")
        appendLine("- **Controlling Precedent:**")
        category.primaryCases.forEach { appendLine("  - $it") }
        if (policyViolated.isNotBlank()) {
            appendLine("- **Alleged Department Policy / General Order Cited:** $policyViolated")
        }
        appendLine()
        appendLine("## Objective Factual Summary")
        appendLine(factualSummary.trim().ifBlank { "[Insert chronological, witness-verifiable facts with timestamps, commands, threat level, medical response, and BWC status.]" })
        appendLine()
        appendLine("## Linked Evidence Custody Records (FRE 901 / 902(14))")
        if (evidenceRefs.isEmpty()) {
            appendLine("- [ ] Hash and attach BWC video, autopsy report, dispatch audio, or incident reports inside **Practice Tools → Evidence Custody**.")
        } else {
            evidenceRefs.forEach { appendLine("- `$it`") }
        }
        appendLine()
        appendLine("## Non-Qualified-Immunity Accountability Pathways")
        category.nonQiPathways.forEach { appendLine("- [ ] $it") }
        appendLine()
        appendLine("## Connected Markdown Documents")
        if (linkedSlugs.isEmpty()) {
            appendLine("- *(Connect to Audit Report, QI Challenge Brief, FOIA Demand, or Referral Memo.)*")
        } else {
            linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
        }
    }

    fun renderQiChallengeMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        decedentOrVictimLabel: String,
        threatAnalysis: String,
        factualIndicators: Map<String, Boolean>,
        priorCaseAnalogy: String,
        countyPolicyGap: String,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): Pair<Int, String> {
        val indicatorCount = factualIndicators.values.count { it }
        val totalIndicators = factualIndicators.size.coerceAtLeast(1)
        val readinessPct = (indicatorCount * 100) / totalIndicators

        val md = buildString {
            append(
                frontmatter(
                    nodeId = nodeId,
                    fileName = fileName,
                    type = SheriffMdToolType.QUALIFIED_IMMUNITY_CHALLENGE,
                    title = "Qualified Immunity Challenge & Fatal-Force Analysis — $agencyName",
                    agencyName = agencyName,
                    countyState = countyState,
                    createdAtUtc = createdAtUtc,
                    linkedSlugs = linkedSlugs,
                    prevHash = prevHash,
                    tags = listOf("qualified-immunity", "section-1983", "monell", "fatal-force", "md-connection"),
                ),
            )
            appendLine("# Qualified Immunity Challenge & Fatal-Force Framework")
            appendLine()
            appendLine("> **CRITICAL LEGAL ACCURACY NOTICE:** Neither this app nor any private citizen can *unilaterally remove* qualified immunity. Qualified immunity is a court-made defense in civil damages suits that can only be **overcome in court** (by defeating the two-prong test or invoking the obvious-violation exception), **bypassed** (via *Monell* county claims, injunctive relief, criminal prosecution under 18 U.S.C. § 242, or DOJ pattern-or-practice actions), or **abolished by statute** (state civil rights laws / legislation). Consult a licensed civil-rights attorney immediately before filing.")
            appendLine()
            appendLine("- **Agency / County:** $agencyName ($countyState)")
            appendLine("- **Incident Date:** ${incidentDate.ifBlank { "Pending" }}")
            appendLine("- **Matter / Estate Reference:** ${decedentOrVictimLabel.ifBlank { "Estate / Claimant (Placeholder)" }}")
            appendLine("- **Documented Challenge-Factor Coverage:** **$indicatorCount / $totalIndicators ($readinessPct%)**")
            appendLine()
            appendLine("## Part I — Two-Prong Qualified Immunity Opposition (§ 1983)")
            appendLine("### Prong 1: Constitutional Violation (4th / 8th / 14th Amendment)")
            appendLine("- **Deadly Force Standard:** *Tennessee v. Garner*, 471 U.S. 1 (1985); *Graham v. Connor*, 490 U.S. 386 (1989).")
            appendLine("- **Threat / Proportionality Facts:** ${threatAnalysis.trim().ifBlank { "[Document whether individual posed an immediate threat of death or serious bodily injury, whether weapon was present, warnings given, and de-escalation alternatives.]" }}")
            appendLine()
            appendLine("### Prong 2: 'Clearly Established' Law or 'Obvious Violation' Exception")
            appendLine("- **Specificity Rule:** *Rivas-Villegas v. Cortesluna*, 595 U.S. 1 (2021) — identify controlling circuit/Supreme Court precedent with analogous facts prior to incident date.")
            appendLine("- **Obvious Violation Exception:** *Hope v. Pelzer*, 536 U.S. 730 (2002) & *Taylor v. Riojas*, 592 U.S. 7 (2020) — fair warning without an identical prior case.")
            appendLine("- **Analogous Precedent / Circuit Case Research Notes:** ${priorCaseAnalogy.trim().ifBlank { "[Insert circuit-specific controlling case citations predating the incident — verify on CourtListener / PACER.]" }}")
            appendLine()
            appendLine("## Part II — Fact Indicators Logged")
            factualIndicators.forEach { (label, checked) ->
                appendLine("- [${if (checked) "x" else " "}] $label")
            }
            appendLine()
            appendLine("## Part III — Pathways Where Qualified Immunity Does NOT Apply")
            appendLine("1. **County / Municipal *Monell* Liability** (*Monell v. DSS*, 436 U.S. 658 (1978); *City of Canton v. Harris*, 489 U.S. 378 (1989)): Official policy, custom, ratification, or failure-to-train. **No QI defense.**")
            appendLine("   - *Policy / Custom / Training Gap Note:* ${countyPolicyGap.trim().ifBlank { "[Identify prior similar incidents, inadequate training, missing BWC rules, or supervisory ratification.]" }}")
            appendLine("2. **Official-Capacity Injunctive / Declaratory Relief:** Stops unconstitutional policies/practices going forward. **No QI defense.**")
            appendLine("3. **Criminal Civil-Rights Referral (18 U.S.C. § 242):** Willful deprivation of rights under color of law (felony / life penalty when death results). **No QI defense in criminal prosecution.**")
            appendLine("4. **DOJ Pattern-or-Practice Suit (34 U.S.C. § 12601):** Systemic consent decree / federal oversight. **No QI defense.**")
            appendLine("5. **State-Law Statutes Eliminating QI (Check Your State):** e.g., Colorado *C.R.S. § 13-21-131(2)(b)*, New Mexico *N.M. Stat. Ann. § 41-4A-4*, and state wrongful-death / tort claims.")
            appendLine("6. **POST Decertification & *Brady/Giglio* Tracking:** Administrative licensing removal and mandatory prosecutor disclosure.")
            appendLine()
            appendLine("## Connected Markdown Documents")
            if (linkedSlugs.isEmpty()) {
                appendLine("- *(Link Audit Report, Misconduct Citation, Records Demand, and Referral Memo.)*")
            } else {
                linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
            }
            appendLine()
            appendLine("## Verify Citation Before Court Filing")
            appendLine("- Check forum-state **personal-injury / wrongful-death statute of limitations** (often 1–3 years) and **state notice-of-claim deadlines** (sometimes 90–180 days).")
        }
        return readinessPct to md
    }

    fun renderPublicRecordsMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        requesterName: String,
        extraScope: String,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): String = buildString {
        append(
            frontmatter(
                nodeId = nodeId,
                fileName = fileName,
                type = SheriffMdToolType.PUBLIC_RECORDS_FOIA,
                title = "Public Records Request — $agencyName",
                agencyName = agencyName,
                countyState = countyState,
                createdAtUtc = createdAtUtc,
                linkedSlugs = linkedSlugs,
                prevHash = prevHash,
                tags = listOf("foia", "public-records", "preservation", "md-connection"),
            ),
        )
        appendLine("# Public Records & Litigation Preservation Request")
        appendLine()
        appendLine("**To:** Records Custodian / Public Information Officer, $agencyName ($countyState)  ")
        appendLine("**From:** ${requesterName.ifBlank { "[Requester / Counsel Name & Contact]" }}  ")
        appendLine("**Date (UTC):** ${createdAtUtc.take(10)} | **Ref ID:** `$nodeId`  ")
        appendLine("**Authority:** Applicable State Open Records / Public Information Act (and federal 5 U.S.C. § 552 where federal records apply).")
        appendLine()
        appendLine("## Requested Records (Incident / Window: ${incidentDate.ifBlank { "Specify Date Range" }})")
        appendLine("- [ ] All body-worn camera (BWC), dash-cam, and booking/jail surveillance video (unredacted preservation requested).")
        appendLine("- [ ] CAD dispatch logs, 911 audio, radio transcripts, and GPS/AVL patrol unit logs.")
        appendLine("- [ ] Use-of-force reports, supplemental deputy reports, and supervisor review forms.")
        appendLine("- [ ] Autopsy, medical-examiner, EMS run sheets, and Death in Custody Reporting Act (34 U.S.C. § 60105) submissions.")
        appendLine("- [ ] Active Use-of-Force, BWC, De-escalation, and In-Custody Medical General Orders / Policies.")
        appendLine("- [ ] Sustained Internal Affairs / disciplinary findings & *Brady/Giglio* policy manuals (to extent disclosable under state law).")
        appendLine("- [ ] Prior 5 years of fatal-force settlements, verdicts, and written training curricula (supporting *Monell* review).")
        if (extraScope.isNotBlank()) {
            appendLine("- [ ] Additional Scope: ${extraScope.trim()}")
        }
        appendLine()
        appendLine("## Preservation Notice (Anti-Spoliation)")
        appendLine("Please place an immediate litigation hold on all electronic data, video, metadata, audit logs, and written records described above pending potential civil or regulatory review (cf. FRCP Rule 37(e)).")
        appendLine()
        appendLine("## Connected Markdown Documents")
        linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
    }

    fun renderReferralMemoMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        incidentSummary: String,
        recipients: List<String>,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): String = buildString {
        append(
            frontmatter(
                nodeId = nodeId,
                fileName = fileName,
                type = SheriffMdToolType.OVERSIGHT_REFERRAL_MEMO,
                title = "Oversight & Accountability Referral — $agencyName",
                agencyName = agencyName,
                countyState = countyState,
                createdAtUtc = createdAtUtc,
                linkedSlugs = linkedSlugs,
                prevHash = prevHash,
                tags = listOf("doj-referral", "post-board", "prosecutor", "md-connection"),
            ),
        )
        appendLine("# Oversight, Criminal & Licensing Referral Memorandum")
        appendLine()
        appendLine("- **Subject Agency:** $agencyName ($countyState)")
        appendLine("- **Reference ID:** `$nodeId` | **Created (UTC):** $createdAtUtc")
        appendLine("- **Prepared For Review By:** ${recipients.ifEmpty { listOf("DOJ Civil Rights Division (§ 12601)", "Special Prosecutor / State AG (18 U.S.C. § 242 / State Law)", "State POST Decertification Board", "Licensed Civil-Rights Counsel") }.joinToString(" · ")}")
        appendLine()
        appendLine("## Summary of Request")
        appendLine(incidentSummary.trim().ifBlank { "[Summarize incident, attached .md audit/citation records, verified SHA-256 evidence hashes, and requested independent investigation.]" })
        appendLine()
        appendLine("## Official External Filing / Reporting Channels")
        appendLine("- **DOJ Civil Rights Division (Report a Violation):** https://civilrights.justice.gov/report/ (34 U.S.C. § 12601 / 18 U.S.C. § 242)")
        appendLine("- **State Attorney General / Special Prosecutor Office:** *(Locate via state .gov portal)*")
        appendLine("- **State POST Commission (Officer Certification Review):** *(Verify state decertification filing form)*")
        appendLine("- **Federal / State Bar Civil-Rights Referral:** *(Consult licensed counsel immediately regarding SOL)*")
        appendLine()
        appendLine("## Connected Markdown Packet")
        linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
        appendLine()
        appendLine("*Notice: Template for citizen/attorney submission only. Not affiliated with DOJ, any prosecutor, or any government body.*")
    }
}
