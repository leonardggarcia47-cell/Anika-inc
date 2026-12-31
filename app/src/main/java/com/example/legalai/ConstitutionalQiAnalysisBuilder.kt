package com.example.legalai

data class ConstitutionalClauseCheck(
    val id: String,
    val clauseTitle: String,
    val citation: String,
    val constitutionalRule: String,
    val conflictWithJudgeMadeQi: String,
)

data class ForceAuthorityComparisonRow(
    val actorCategory: String,
    val legalFramework: String,
    val deadlyForceRule: String,
    val immunityScope: String,
    val criminalAccountability: String,
)

data class QiConstitutionalAuthority(
    val id: String,
    val title: String,
    val citation: String,
    val viewpoint: String,
    val summary: String,
)

object ConstitutionalQiAnalysisBuilder {

    const val CORE_NOTICE =
        "Constitutional-level research comparing the text of the U.S. Constitution, original 42 U.S.C. § 1983, " +
            "and civilian vs. military use-of-force law. Informational brief builder only — does not override binding precedent; " +
            "use to preserve constitutional arguments for appellate or Supreme Court review with a licensed attorney."

    val clauseChecks: List<ConstitutionalClauseCheck> = listOf(
        ConstitutionalClauseCheck(
            id = "cl_supremacy",
            clauseTitle = "Supremacy Clause",
            citation = "U.S. Const. art. VI, cl. 2",
            constitutionalRule = "The Constitution and valid federal statutes are the supreme law of the land; state laws and immunities cannot defeat federal rights.",
            conflictWithJudgeMadeQi = "Critics argue judge-made qualified immunity should not operate to nullify constitutional remedies Congress enacted under the Supremacy Clause and § 1983.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_4th",
            clauseTitle = "Fourth Amendment (Deadly Force / Seizure)",
            citation = "U.S. Const. amend. IV",
            constitutionalRule = "Bars unreasonable seizures, including deadly force unless the officer has probable cause of a significant threat of death or serious injury (Tennessee v. Garner, 471 U.S. 1 (1985)).",
            conflictWithJudgeMadeQi = "Modern QI can dismiss even an unconstitutional fatal seizure if no prior published opinion matched the exact facts.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_5th_14th",
            clauseTitle = "Life & Due Process Clauses",
            citation = "U.S. Const. amends. V & XIV, § 1",
            constitutionalRule = "No government actor may deprive any person of life, liberty, or property without due process of law.",
            conflictWithJudgeMadeQi = "No clause in the 5th or 14th Amendments grants domestic officers personal immunity from accountability for unlawful deprivation of life.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_14th_s5_1983",
            clauseTitle = "14th Amendment § 5 & Original Text of § 1983",
            citation = "U.S. Const. amend. XIV, § 5 · 42 U.S.C. § 1983 (1871)",
            constitutionalRule = "Enacted text states 'every person' acting under color of law who deprives rights 'shall be liable to the party injured.' Contains zero qualified-immunity language.",
            conflictWithJudgeMadeQi = "Scholars and dissenting jurists note the 'clearly established' test was created judicially in Harlow v. Fitzgerald (1982), not written by Congress.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_military_civilian",
            clauseTitle = "Military Authority vs. Domestic Law Enforcement",
            citation = "U.S. Const. art. I, § 8 · 18 U.S.C. § 1385 (Posse Comitatus)",
            constitutionalRule = "Only Congress governs military rules of war (UCMJ / Geneva Conventions). Domestic sheriffs and police are civilians barred from operating as military combatants.",
            conflictWithJudgeMadeQi = "Domestic officers have NO constitutional 'license to kill' with immunity; even military personnel face UCMJ/war-crimes prosecution for unlawful killings.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_criminal_242",
            clauseTitle = "Federal Criminal Liability (Zero Immunity)",
            citation = "18 U.S.C. § 242 · Screws v. United States, 325 U.S. 91 (1945)",
            constitutionalRule = "Willful deprivation of constitutional rights under color of law is a federal felony (up to death if death results). Upheld against a county sheriff in Screws.",
            conflictWithJudgeMadeQi = "Qualified immunity NEVER blocks criminal prosecution — reinforcing that the Constitution grants no right to kill with immunity.",
        ),
        ConstitutionalClauseCheck(
            id = "cl_marbury",
            clauseTitle = "Right-to-Remedy Principle",
            citation = "Marbury v. Madison, 5 U.S. 137, 163 (1803)",
            constitutionalRule = "A law repugnant to the Constitution is void, and the essence of civil liberty includes the right to claim legal protection for every injury.",
            conflictWithJudgeMadeQi = "Blocking civil damages where a right was admittedly violated creates tension with Marbury's remedy maxim.",
        ),
    )

    val militaryVsCivilianComparison: List<ForceAuthorityComparisonRow> = listOf(
        ForceAuthorityComparisonRow(
            actorCategory = "County Sheriff / Local Police (Domestic)",
            legalFramework = "U.S. Const. amends. IV, V, XIV · State Law · 42 U.S.C. § 1983",
            deadlyForceRule = "Only imminent threat of death or serious bodily injury (Garner / Graham); subject to state deadly-force statutes.",
            immunityScope = "NO right to kill with immunity. Only judge-made QI defense to civil money damages (barred in Monell, injunctions, criminal cases, and states like CO/NM).",
            criminalAccountability = "Full state homicide/manslaughter law + federal 18 U.S.C. § 242 (zero QI).",
        ),
        ForceAuthorityComparisonRow(
            actorCategory = "Federal Law Enforcement (Domestic)",
            legalFramework = "U.S. Const. amends. IV, V · Federal Statutes · 18 U.S.C. § 242",
            deadlyForceRule = "Same 4th Amendment imminent-threat standard; Bivens civil damages are severely restricted by courts.",
            immunityScope = "NO right to kill with immunity. Civil damages face QI and Bivens limits, but criminal law and injunctions still apply.",
            criminalAccountability = "Federal prosecution (18 U.S.C. § 242 / Title 18) and state charges where applicable.",
        ),
        ForceAuthorityComparisonRow(
            actorCategory = "U.S. Armed Forces (Armed Conflict Only)",
            legalFramework = "U.S. Const. art. I, § 8 · UCMJ (10 U.S.C. §§ 801–946a) · Laws of War",
            deadlyForceRule = "Lawful combatant acts strictly limited to valid military targets, distinction, proportionality, and Rules of Engagement.",
            immunityScope = "NOT unlimited immunity — combatant privilege applies ONLY to lawful acts of war against lawful targets abroad, NOT domestic policing or civilians.",
            criminalAccountability = "Unlawful killings are war crimes / murder prosecutable under UCMJ court-martial & federal law.",
        ),
        ForceAuthorityComparisonRow(
            actorCategory = "Private Citizen",
            legalFramework = "State Self-Defense Law · Federal & State Criminal Codes",
            deadlyForceRule = "Justified defense of life or serious bodily harm only.",
            immunityScope = "No qualified immunity.",
            criminalAccountability = "Full criminal and civil liability if force is unjustified.",
        ),
    )

    val doctrineDebateAuthorities: List<QiConstitutionalAuthority> = listOf(
        QiConstitutionalAuthority(
            id = "deb_marbury",
            title = "Marbury v. Madison",
            citation = "5 U.S. 137 (1803)",
            viewpoint = "Constitutional Foundation",
            summary = "Established judicial review: the Constitution is superior paramount law, and acts repugnant to it are void.",
        ),
        QiConstitutionalAuthority(
            id = "deb_screws",
            title = "Screws v. United States",
            citation = "325 U.S. 91 (1945)",
            viewpoint = "No Criminal Immunity",
            summary = "Upheld federal civil-rights criminal prosecution of a county sheriff for a fatal beating under color of law (predecessor to 18 U.S.C. § 242).",
        ),
        QiConstitutionalAuthority(
            id = "deb_lanier",
            title = "United States v. Lanier",
            citation = "520 U.S. 259 (1997)",
            viewpoint = "Fair-Warning Alignment",
            summary = "Linked § 242 criminal and § 1983 civil 'fair warning' standards: an official need not see a prior case with identical facts if unlawfulness is apparent.",
        ),
        QiConstitutionalAuthority(
            id = "deb_ziglar",
            title = "Ziglar v. Abbasi (Thomas, J., concurring)",
            citation = "582 U.S. 120 (2017)",
            viewpoint = "Original-Text Critique",
            summary = "Expressed 'growing concern' that modern policy-based qualified immunity strays from the historical common-law immunities when § 1983 was enacted in 1871.",
        ),
        QiConstitutionalAuthority(
            id = "deb_baxter",
            title = "Baxter v. Bracey (Thomas, J., dissenting from denial)",
            citation = "140 S. Ct. 1862 (2020)",
            viewpoint = "Original-Text Critique",
            summary = "Noted the text of § 1983 makes no mention of any immunity defense and urged the Court to re-examine qualified immunity.",
        ),
        QiConstitutionalAuthority(
            id = "deb_harlow",
            title = "Harlow v. Fitzgerald (Majority Rationale)",
            citation = "457 U.S. 800 (1982)",
            viewpoint = "Current Controlling Precedent",
            summary = "Defenders and current precedent hold the 'clearly established' objective rule protects officials from hindsight damages suits when law is ambiguous — requiring lower courts to apply QI unless overturned by SCOTUS or Congress.",
        ),
    )

    fun renderConstitutionalQiBriefMarkdown(
        nodeId: String,
        fileName: String,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        selectedClauseIds: Set<String>,
        preservationThesis: String,
        linkedSlugs: List<String>,
        createdAtUtc: String,
        prevHash: String,
    ): Pair<Int, String> {
        val chosen = clauseChecks.filter { it.id in selectedClauseIds }.ifEmpty { clauseChecks }
        val coveragePct = ((chosen.size * 100) / clauseChecks.size).coerceIn(0, 100)

        val md = buildString {
            append(
                SheriffOversightMarkdownTemplates.frontmatter(
                    nodeId = nodeId,
                    fileName = fileName,
                    type = SheriffMdToolType.CONSTITUTIONAL_QI_CHALLENGE,
                    title = "Constitutional & Supremacy Clause QI Challenge — $agencyName",
                    agencyName = agencyName,
                    countyState = countyState,
                    createdAtUtc = createdAtUtc,
                    linkedSlugs = linkedSlugs,
                    prevHash = prevHash,
                    tags = listOf("supremacy-clause", "article-vi", "section-1983", "no-immunity-to-kill", "md-connection"),
                ),
            )
            appendLine("# Constitutional Challenge to Qualified Immunity (Supremacy Clause & Original Text)")
            appendLine()
            appendLine("> **Agency / Jurisdiction:** $agencyName ($countyState)  ")
            appendLine("> **Incident Date:** ${incidentDate.ifBlank { "Pending Verification" }}  ")
            appendLine("> **Constitutional Clause Coverage:** **${chosen.size} / ${clauseChecks.size} ($coveragePct%)**  ")
            appendLine("> **Legal Accuracy Notice:** Under current U.S. Supreme Court precedent (*Harlow v. Fitzgerald*, 457 U.S. 800 (1982)), lower courts must still apply qualified immunity unless the Supreme Court overturns it or Congress amends 42 U.S.C. § 1983. This brief **preserves constitutional objections** for Rule 56 opposition, appeal, *en banc* review, or Supreme Court certiorari — and does **not** claim to unilaterally invalidate court precedent.")
            appendLine()
            appendLine("## I. Core Thesis: No Domestic Right to Kill with Immunity")
            appendLine("1. **Supremacy of the Constitution (Art. VI, cl. 2):** No statute, policy, or state rule can override constitutional rights to life and freedom from unreasonable deadly force.")
            appendLine("2. **Zero Immunity Text in the Constitution or § 1983:** Neither the Fourth, Fifth, Eighth, nor Fourteenth Amendments—nor the enacted text of 42 U.S.C. § 1983 (Civil Rights Act of 1871)—contains any clause creating qualified immunity.")
            appendLine("3. **Civilian Policing ≠ Military Combat:** Domestic county sheriffs are bound by civilian constitutional limits (4th/5th/14th Amendments) and state/federal criminal law. Under the Posse Comitatus framework (18 U.S.C. § 1385) and Article I, § 8, armed-conflict combatant privilege does **not** apply to domestic policing—and even military personnel face UCMJ/war-crimes prosecution for unlawful killings.")
            appendLine("4. **Criminal & Systemic Remedies Confirm No License to Kill:** Federal criminal law (18 U.S.C. § 242; *Screws v. United States*, 325 U.S. 91 (1945)) and *Monell* county liability carry **zero qualified immunity**.")
            if (preservationThesis.isNotBlank()) {
                appendLine()
                appendLine("### Matter-Specific Preservation Argument")
                appendLine(preservationThesis.trim())
            }
            appendLine()
            appendLine("## II. Constitutional Clauses Invoked for Preservation")
            appendLine()
            appendLine("| Clause | Citation | Constitutional Mandate | Tension with Judge-Made QI |")
            appendLine("|---|---|---|---|")
            chosen.forEach { cl ->
                appendLine("| **${cl.clauseTitle}** | `${cl.citation}` | ${cl.constitutionalRule} | ${cl.conflictWithJudgeMadeQi} |")
            }
            appendLine()
            appendLine("## III. Deadly-Force & Immunity Matrix: Civilian Police vs. Military")
            appendLine()
            appendLine("| Actor | Governing Law | Deadly-Force Standard | Immunity Scope | Criminal Liability |")
            appendLine("|---|---|---|---|---|")
            militaryVsCivilianComparison.forEach { row ->
                appendLine("| **${row.actorCategory}** | ${row.legalFramework} | ${row.deadlyForceRule} | ${row.immunityScope} | ${row.criminalAccountability} |")
            }
            appendLine()
            appendLine("## IV. Key Supreme Court & Debate Authorities (Balanced Preservation Record)")
            doctrineDebateAuthorities.forEach { auth ->
                appendLine("- **${auth.title}**, ${auth.citation} (*${auth.viewpoint}*): ${auth.summary}")
            }
            appendLine()
            appendLine("## V. Suggested Issue-Preservation Language (For Licensed Counsel Review)")
            appendLine("> *\"Plaintiff/Claimant preserves for appellate and Supreme Court review the contention that modern judge-made qualified immunity—absent from the text of the U.S. Constitution (art. VI, cl. 2; amends. IV, V, XIV) and 42 U.S.C. § 1983—cannot lawfully bar a civil remedy for an unconstitutional deprivation of life by a domestic civilian officer. See Ziglar v. Abbasi, 582 U.S. 120 (2017) (Thomas, J., concurring); Baxter v. Bracey, 140 S. Ct. 1862 (2020) (Thomas, J., dissenting from denial of certiorari). In the alternative, Plaintiff defeats qualified immunity under controlling precedent (Garner, Hope, Taylor) and proceeds on non-QI claims (Monell; injunctive relief; state statutory claims).\"*")
            appendLine()
            appendLine("## Connected Markdown Documents")
            if (linkedSlugs.isEmpty()) {
                appendLine("- *(Auto-connects to Audit Report, Misconduct Citation, QI Brief, FOIA Demand, and Referral Memo.)*")
            } else {
                linkedSlugs.forEach { appendLine("- [[$it]] ([Open $it.md]($it.md))") }
            }
        }
        return coveragePct to md
    }
}
