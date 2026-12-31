package com.example.legalai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "LegalAiFilingEngine"
private const val PREFS_NAME = "anika_legal_ai_filing_v1"
private const val KEY_FILINGS = "court_filing_packets_json"
private const val KEY_BRIEFS = "attorney_referral_briefs_json"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

const val LEGAL_FILING_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class LegalDomain(val label: String) {
    CIVIL_RIGHTS("Civil Rights"),
    CRIMINAL_LAW("Criminal Law"),
    CONSTITUTIONAL("Constitutional"),
    PROCEDURE("Procedure & Evidence"),
    COMMERCIAL_IP("Commercial / IP / UCC"),
}

data class LawDictionaryEntry(
    val term: String,
    val domain: LegalDomain,
    val citation: String,
    val definition: String,
    val exampleUsage: String,
)

data class LandmarkCaseEntry(
    val id: String,
    val caseName: String,
    val citation: String,
    val year: Int,
    val domain: LegalDomain,
    val constitutionalHook: String,
    val holding: String,
    val legalStandard: String,
)

enum class FilingPacketType(
    val label: String,
    val courtLevel: String,
    val primaryCitation: String,
    val checklistHints: List<String>,
) {
    CIVIL_RIGHTS_1983_COMPLAINT(
        label = "42 U.S.C. § 1983 Civil Rights Complaint",
        courtLevel = "U.S. District Court",
        primaryCitation = "42 U.S.C. § 1983 · FRCP Rule 8",
        checklistHints = listOf(
            "Verify state-actor ('under color of law') allegation",
            "State specific constitutional amendment(s) violated",
            "Check municipal policy/custom allegation if naming a city (Monell)",
            "Redact SSN/DOB/financial account numbers (FRCP 5.2)",
        ),
    ),
    MOTION_TO_SUPPRESS_CRIMINAL(
        label = "Motion to Suppress Evidence",
        courtLevel = "Federal / State Trial Court",
        primaryCitation = "U.S. Const. amend. IV / V · Fed. R. Crim. P. 12",
        checklistHints = listOf(
            "Attach supporting sworn declaration or factual record cites",
            "Identify warrant/stop/search date and specific items challenged",
            "Cite controlling Fourth/Fifth Amendment precedent",
            "Confirm local rule filing deadline prior to trial",
        ),
    ),
    MOTION_BRADY_DISCOVERY(
        label = "Brady / Exculpatory Discovery Motion",
        courtLevel = "Federal / State Criminal Court",
        primaryCitation = "Brady v. Maryland, 373 U.S. 83 · Fed. R. Crim. P. 16",
        checklistHints = listOf(
            "Request all favorable/material impeachment evidence (Giglio)",
            "Record prior conferral with prosecuting counsel",
            "Check protective order terms for sensitive records",
        ),
    ),
    HABEAS_CORPUS_OUTLINE(
        label = "Habeas Corpus Petition Outline",
        courtLevel = "U.S. District Court",
        primaryCitation = "28 U.S.C. §§ 2254 / 2255",
        checklistHints = listOf(
            "Verify 1-year AEDPA statute of limitations",
            "Document exhaustion of state remedies (for § 2254)",
            "List each constitutional ground distinctly",
        ),
    ),
    APPELLATE_NOTICE(
        label = "Notice of Appeal Draft",
        courtLevel = "U.S. Court of Appeals / State Appellate",
        primaryCitation = "Fed. R. App. P. 3 & 4",
        checklistHints = listOf(
            "Confirm strict filing deadline (typically 30 days civil / 14 days criminal federal)",
            "Specify exact judgment or order appealed",
            "Verify appellate filing fee or IFP motion",
        ),
    ),
    USCO_UCC_RECORDATION_COVER(
        label = "Copyright / UCC Recordation Cover",
        courtLevel = "U.S. Copyright Office / State SOS",
        primaryCitation = "17 U.S.C. § 205 · UCC § 9-310",
        checklistHints = listOf(
            "Attach signed written instrument (17 U.S.C. § 204(a))",
            "Verify exact work title, registration number & owner",
            "Remove trade-secret text from public UCC-1 collateral line",
        ),
    ),
    TRO_PRELIMINARY_INJUNCTION(
        label = "TRO / Preliminary Injunction Motion",
        courtLevel = "U.S. District Court",
        primaryCitation = "FRCP Rule 65 · Winter v. NRDC, 555 U.S. 7",
        checklistHints = listOf(
            "Address likelihood of success, irreparable harm, balance of equities & public interest",
            "Certify notice efforts to opposing party (Rule 65(b)(1)(B))",
            "Attach proposed order & security bond statement (Rule 65(c))",
        ),
    ),
    RULE_12B6_RESPONSE(
        label = "Opposition to Rule 12(b)(6) Motion",
        courtLevel = "U.S. District Court",
        primaryCitation = "FRCP Rule 12(b)(6) · Twombly / Iqbal",
        checklistHints = listOf(
            "Check court's local page limit & response deadline (FRCP Rule 6(a))",
            "Cite well-pleaded factual allegations accepted as true",
            "Request leave to amend under FRCP Rule 15(a)(2) in the alternative",
        ),
    ),
    FOIA_PUBLIC_RECORDS_REQUEST(
        label = "FOIA / Public Records Request",
        courtLevel = "Federal / State Agency FOIA Officer",
        primaryCitation = "5 U.S.C. § 552 (20 Bus. Day Window)",
        checklistHints = listOf(
            "Reasonably describe records, date ranges, and custodians",
            "Include fee-waiver or fee-category statement if applicable",
            "Track 20-business-day statutory response deadline",
        ),
    ),
    EXTENSION_OF_TIME_MOTION(
        label = "Motion for Extension of Time",
        courtLevel = "Federal / State Trial or Appellate Court",
        primaryCitation = "FRCP Rule 6(b) · Local Rules",
        checklistHints = listOf(
            "Confirm conferral with opposing counsel (opposed vs. unopposed)",
            "State good cause and exact new proposed deadline",
            "File prior to expiration of current deadline when possible",
        ),
    ),
}

data class FilingPacketInput(
    val packetType: FilingPacketType,
    val courtName: String,
    val caseNumber: String,
    val plaintiffOrMovant: String,
    val defendantOrRespondent: String,
    val filingTitle: String,
    val factualSummary: String,
    val reliefRequested: String,
    val citedAuthorities: String,
    val attorneyOrFilerName: String,
)

data class CourtFilingPacket(
    val packetId: String,
    val packetType: FilingPacketType,
    val courtName: String,
    val caseNumber: String,
    val filingTitle: String,
    val plaintiffOrMovant: String,
    val defendantOrRespondent: String,
    val documentText: String,
    val checklist: List<String>,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class AttorneyReferralBrief(
    val briefId: String,
    val matterTitle: String,
    val domain: LegalDomain,
    val jurisdiction: String,
    val opposingParty: String,
    val keyDeadline: String,
    val linkedRefId: String,
    val summaryNotes: String,
    val briefText: String,
    val createdAtUtc: String,
    val sha256: String,
)

data class LegalPortalTarget(
    val id: String,
    val name: String,
    val category: String,
    val url: String,
    val description: String,
)

data class LegalPortalProbeResult(
    val targetId: String,
    val name: String,
    val url: String,
    val isReachable: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val detail: String,
)

data class LegalFilingChainStatus(
    val totalRecords: Int,
    val isIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val message: String,
)

data class LegalAiResearchResult(
    val query: String,
    val modelUsed: String,
    val responseText: String,
    val groundedCases: List<String>,
    val groundedTerms: List<String>,
    val generatedAtUtc: String,
)

object LawyerFilingAndCaseLawAiEngine {

    const val NOTICE =
        "Legal research, law dictionary, landmark case library, filing draft packets, and attorney-handoff tools. " +
            "Not a law firm, not affiliated with PACER/courts, and not legal advice. Consult a licensed attorney before filing."

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val primaryAiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
        )
    }

    private val fallbackAiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
        )
    }

    val legalPortals: List<LegalPortalTarget> = listOf(
        LegalPortalTarget(
            id = "pacer_gov",
            name = "PACER (Federal Court Records)",
            category = "E-Filing / Dockets",
            url = "https://pacer.uscourts.gov/",
            description = "Official nationwide federal court docket lookup and CM/ECF access gateway.",
        ),
        LegalPortalTarget(
            id = "uscourts_cmecf",
            name = "U.S. Courts CM/ECF Info",
            category = "E-Filing",
            url = "https://www.uscourts.gov/court-records/electronic-filing-cm-ecf",
            description = "Official federal electronic case filing guidance and local rules directory.",
        ),
        LegalPortalTarget(
            id = "courtlistener_api",
            name = "CourtListener REST API (Free Law Project)",
            category = "Open Case Law API",
            url = "https://www.courtlistener.com/help/api/",
            description = "Public legal opinions, judges, and RECAP federal docket archive API docs.",
        ),
        LegalPortalTarget(
            id = "scotus_gov",
            name = "Supreme Court of the United States",
            category = "Case Law",
            url = "https://www.supremecourt.gov/",
            description = "Official slip opinions, orders, docket search, and Supreme Court rules.",
        ),
        LegalPortalTarget(
            id = "cornell_uscode",
            name = "Cornell LII — U.S. Code",
            category = "Statutes",
            url = "https://www.law.cornell.edu/uscode/text",
            description = "Public searchable U.S. Code including Titles 15, 17, 18, 28, 35, and 42.",
        ),
    )

    val lawDictionary: List<LawDictionaryEntry> = listOf(
        LawDictionaryEntry("Due Process", LegalDomain.CONSTITUTIONAL, "U.S. Const. amends. V & XIV", "Constitutional guarantee that government cannot deprive a person of life, liberty, or property without fair procedures and notice.", "Notice and an opportunity to be heard before termination of rights."),
        LawDictionaryEntry("Equal Protection", LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. XIV, § 1", "Requires states to apply laws equally to persons in similar circumstances, evaluated under strict, intermediate, or rational-basis scrutiny.", "Race-based classifications face strict scrutiny."),
        LawDictionaryEntry("Color of Law", LegalDomain.CIVIL_RIGHTS, "42 U.S.C. § 1983", "Acts performed by an official or state actor appearing to exercise governmental authority, even if exceeding that authority.", "An officer conducting a stop acts under color of state law."),
        LawDictionaryEntry("Qualified Immunity", LegalDomain.CIVIL_RIGHTS, "Harlow v. Fitzgerald, 457 U.S. 800", "Shields government officials from civil damages liability unless their conduct violated clearly established statutory or constitutional rights.", "Courts evaluate whether a reasonable official would know the act was unlawful."),
        LawDictionaryEntry("Monell Liability", LegalDomain.CIVIL_RIGHTS, "Monell v. DSS, 436 U.S. 658", "Allows § 1983 claims against municipalities when a constitutional injury stems from an official policy, custom, or failure to train.", "A city cannot be held liable solely on respondeat superior."),
        LawDictionaryEntry("Strict Scrutiny", LegalDomain.CONSTITUTIONAL, "Loving v. Virginia, 388 U.S. 1", "Highest standard of judicial review requiring a compelling government interest and narrowly tailored means.", "Applied to suspect classifications and fundamental rights burdens."),
        LawDictionaryEntry("Probable Cause", LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. IV", "Reasonable grounds based on specific facts and circumstances to believe a crime occurred or evidence will be found in a place.", "Required for arrests and most search warrants."),
        LawDictionaryEntry("Reasonable Suspicion", LegalDomain.CRIMINAL_LAW, "Terry v. Ohio, 392 U.S. 1", "Specific, articulable facts — more than a hunch — permitting a brief investigatory stop and limited protective frisk.", "Lower standard than probable cause."),
        LawDictionaryEntry("Exclusionary Rule", LegalDomain.CRIMINAL_LAW, "Mapp v. Ohio, 367 U.S. 643", "Prevents evidence obtained through an unconstitutional search or seizure from being used in the prosecution's case-in-chief.", "Implemented via a pretrial motion to suppress."),
        LawDictionaryEntry("Fruit of the Poisonous Tree", LegalDomain.CRIMINAL_LAW, "Wong Sun v. United States, 371 U.S. 471", "Extends the exclusionary rule to secondary evidence discovered as a direct result of an initial illegal search or confession.", "Subject to attenuation, independent source, and inevitable discovery exceptions."),
        LawDictionaryEntry("Miranda Warning", LegalDomain.CRIMINAL_LAW, "Miranda v. Arizona, 384 U.S. 436", "Mandatory advisement of the right to remain silent and right to counsel before custodial interrogation.", "Statements taken without warnings are generally inadmissible in the case-in-chief."),
        LawDictionaryEntry("Brady Material", LegalDomain.CRIMINAL_LAW, "Brady v. Maryland, 373 U.S. 83", "Favorable evidence material to guilt or punishment that prosecutors must disclose to the defense.", "Failure to disclose violates Fifth/Fourteenth Amendment Due Process."),
        LawDictionaryEntry("Giglio Material", LegalDomain.CRIMINAL_LAW, "Giglio v. United States, 405 U.S. 150", "Exculpatory evidence affecting the credibility of government witnesses, such as plea deals or disciplinary history.", "Treated as a subset of Brady disclosure obligations."),
        LawDictionaryEntry("Mens Rea", LegalDomain.CRIMINAL_LAW, "Model Penal Code § 2.02", "The culpable mental state required for criminal liability (e.g., purposely, knowingly, recklessly, negligently).", "Distinguishes intentional acts from accidents."),
        LawDictionaryEntry("Actus Reus", LegalDomain.CRIMINAL_LAW, "Common Law / Criminal Codes", "The voluntary physical act or unlawful omission required alongside mens rea to constitute a crime.", "A criminal statute generally requires both actus reus and mens rea."),
        LawDictionaryEntry("Ineffective Assistance of Counsel", LegalDomain.CRIMINAL_LAW, "Strickland v. Washington, 466 U.S. 668", "Sixth Amendment violation requiring both deficient attorney performance and a reasonable probability of a different outcome (prejudice).", "Raised commonly on collateral habeas review."),
        LawDictionaryEntry("Double Jeopardy", LegalDomain.CONSTITUTIONAL, "U.S. Const. amend. V", "Prohibits trying or punishing a defendant twice for the same offense by the same sovereign authority.", "Attaches when the jury is sworn in or first witness in bench trial."),
        LawDictionaryEntry("Confrontation Clause", LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. VI · Crawford", "Guarantees criminal defendants the right to confront and cross-examine witnesses offering testimonial hearsay.", "Testimonial statements generally require unavailability and prior cross."),
        LawDictionaryEntry("Habeas Corpus", LegalDomain.CONSTITUTIONAL, "U.S. Const. art. I, § 9 · 28 U.S.C. § 2254", "Court order commanding a custodian to bring a detained person before a judge to examine the legality of custody.", "Primary federal vehicle to challenge unconstitutional convictions."),
        LawDictionaryEntry("Subpoena Duces Tecum", LegalDomain.PROCEDURE, "FRCP 45 / Fed. R. Crim. P. 17", "Court order requiring a witness or entity to produce specified documents, records, or electronic data.", "Failure to comply may result in contempt sanctions."),
        LawDictionaryEntry("Prima Facie", LegalDomain.PROCEDURE, "Civil & Criminal Procedure", "Sufficient evidence presented initially to support a claim or defense unless contradicted by opposing proof.", "Plaintiff establishes a prima facie case to survive summary judgment."),
        LawDictionaryEntry("Summary Judgment", LegalDomain.PROCEDURE, "FRCP Rule 56", "Judgment entered without trial when no genuine dispute of material fact exists and the movant is entitled to judgment as a matter of law.", "Courts view facts in the light most favorable to the non-movant."),
        LawDictionaryEntry("Bona Fide Purchaser", LegalDomain.COMMERCIAL_IP, "UCC § 1-201 · 35 U.S.C. § 261", "A buyer who acquires property for value, in good faith, and without notice of adverse prior claims.", "Federal patent recordation within 3 months protects against later BFPs."),
        LawDictionaryEntry("Work Made for Hire", LegalDomain.COMMERCIAL_IP, "17 U.S.C. §§ 101, 201(b)", "Copyright doctrine vesting initial authorship in the employer or commissioning party under specific statutory conditions.", "95 yrs from publication or 120 yrs from creation."),
        LawDictionaryEntry("Controllable Electronic Record", LegalDomain.COMMERCIAL_IP, "UCC §§ 12-102, 12-105 (2022)", "A record stored in an electronic medium subject to exclusive control capable of transfer under modern commercial law.", "Qualifying purchasers may take free of competing property claims."),
        LawDictionaryEntry("Injunction", LegalDomain.PROCEDURE, "FRCP Rule 65", "Equitable court order compelling a party to do or refrain from doing a specified act.", "Requires likelihood of success, irreparable harm, balance of equities, and public interest."),
        LawDictionaryEntry("Standing", LegalDomain.CONSTITUTIONAL, "U.S. Const. art. III · Lujan", "Constitutional requirement showing concrete injury-in-fact, causation traceable to defendant, and redressability by court.", "Federal courts dismiss cases lacking Article III standing."),
        LawDictionaryEntry("Res Judicata", LegalDomain.PROCEDURE, "Claim Preclusion Doctrine", "Bars relitigating a claim that was or could have been finally decided on the merits between the same parties.", "Promotes finality and judicial economy."),
    )

    val landmarkCases: List<LandmarkCaseEntry> = listOf(
        // Civil Rights
        LandmarkCaseEntry("cr_brown", "Brown v. Board of Education", "347 U.S. 483", 1954, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. XIV (Equal Protection)", "Separate public school facilities are inherently unequal and violate the Equal Protection Clause.", "Rejected 'separate but equal' in public education."),
        LandmarkCaseEntry("cr_loving", "Loving v. Virginia", "388 U.S. 1", 1967, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. XIV (Equal Protection & Due Process)", "State laws banning interracial marriage violate both Equal Protection and substantive Due Process.", "Racial classifications are subject to strict scrutiny."),
        LandmarkCaseEntry("cr_obergefell", "Obergefell v. Hodges", "576 U.S. 644", 2015, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. XIV", "The fundamental right to marry is guaranteed to same-sex couples under Due Process and Equal Protection.", "State marriage restrictions must respect equal dignity."),
        LandmarkCaseEntry("cr_monroe", "Monroe v. Pape", "365 U.S. 167", 1961, LegalDomain.CIVIL_RIGHTS, "42 U.S.C. § 1983 · Amend. IV", "Revived § 1983 as a federal remedy for constitutional abuses committed under color of state law.", "Federal remedy is supplemental to state remedies."),
        LandmarkCaseEntry("cr_monell", "Monell v. Dept. of Social Services", "436 U.S. 658", 1978, LegalDomain.CIVIL_RIGHTS, "42 U.S.C. § 1983", "Municipalities are 'persons' under § 1983 and may be sued when an official policy or custom causes a violation.", "No vicarious/respondeat superior liability alone."),
        LandmarkCaseEntry("cr_graham", "Graham v. Connor", "490 U.S. 386", 1989, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. IV", "Excessive force claims during arrest or seizure are evaluated under objective reasonableness, not subjective intent.", "Balanced from the perspective of a reasonable officer on scene."),
        LandmarkCaseEntry("cr_garner", "Tennessee v. Garner", "471 U.S. 1", 1985, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. IV (Deadly Force)", "Deadly force against a fleeing suspect is unconstitutional absent probable cause of a significant threat of death or serious physical injury.", "Lethal force proportionality rule."),
        LandmarkCaseEntry("cr_hope", "Hope v. Pelzer", "536 U.S. 730", 2002, LegalDomain.CIVIL_RIGHTS, "Qualified Immunity — Fair Warning", "Qualified immunity may be overcome without a factually identical prior case when general precedent gave fair warning of obvious unlawfulness.", "Obvious-violation / fair-warning doctrine."),
        LandmarkCaseEntry("cr_taylor", "Taylor v. Riojas", "592 U.S. 7", 2020, LegalDomain.CIVIL_RIGHTS, "Qualified Immunity — Amend. VIII", "Reaffirmed that egregious, obviously unconstitutional conditions strip qualified immunity even lacking an identical prior precedent.", "No shield for extreme obvious violations."),
        LandmarkCaseEntry("cr_kingsley", "Kingsley v. Hendrickson", "576 U.S. 389", 2015, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. XIV (Pretrial Detention)", "Pretrial detainees need only prove force used against them was objectively unreasonable — not subjective malice.", "Objective unreasonableness for jail force."),
        LandmarkCaseEntry("cr_canton", "City of Canton v. Harris", "489 U.S. 378", 1989, LegalDomain.CIVIL_RIGHTS, "42 U.S.C. § 1983 (Monell Training)", "Municipalities/counties may be liable without qualified immunity when failure to train reflects deliberate indifference to constitutional rights.", "Deliberate-indifference failure-to-train."),
        LandmarkCaseEntry("cr_harlow", "Harlow v. Fitzgerald", "457 U.S. 800", 1982, LegalDomain.CIVIL_RIGHTS, "Qualified Immunity Doctrine", "Officials are shielded from civil damages unless violating clearly established rights a reasonable person would know.", "Objective reasonableness test."),
        LandmarkCaseEntry("cr_tinker", "Tinker v. Des Moines Indep. School Dist.", "393 U.S. 503", 1969, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. I", "Students retain free speech rights at school unless expression causes material and substantial disruption.", "Substantial disruption standard."),
        LandmarkCaseEntry("cr_sullivan", "New York Times Co. v. Sullivan", "376 U.S. 254", 1964, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. I", "Public officials cannot recover defamation damages without proving 'actual malice' (knowledge of falsity or reckless disregard).", "Protects robust public debate."),
        LandmarkCaseEntry("cr_bivens", "Bivens v. Six Unknown Named Agents", "403 U.S. 388", 1971, LegalDomain.CIVIL_RIGHTS, "U.S. Const. amend. IV", "Recognized an implied federal damages action against federal officers for certain Fourth Amendment violations.", "Strictly limited in later Supreme Court rulings."),
        // Criminal Law & Procedure
        LandmarkCaseEntry("crim_miranda", "Miranda v. Arizona", "384 U.S. 436", 1966, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. V", "Prosecution may not use statements stemming from custodial interrogation without procedural safeguards (Miranda warnings).", "Requires custody + interrogation + knowing/voluntary waiver."),
        LandmarkCaseEntry("crim_gideon", "Gideon v. Wainwright", "372 U.S. 335", 1963, LegalDomain.CRIMINAL_LAW, "U.S. Const. amends. VI & XIV", "States must appoint defense counsel for indigent criminal defendants facing felony charges.", "Right to counsel is fundamental and essential to a fair trial."),
        LandmarkCaseEntry("crim_brady", "Brady v. Maryland", "373 U.S. 83", 1963, LegalDomain.CRIMINAL_LAW, "U.S. Const. amends. V & XIV (Due Process)", "Suppression of evidence favorable to the accused violates due process where material to guilt or punishment.", "Mandatory prosecutorial disclosure duty."),
        LandmarkCaseEntry("crim_terry", "Terry v. Ohio", "392 U.S. 1", 1968, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. IV", "Officers may conduct brief investigatory stops upon reasonable suspicion and limited pat-downs for weapons.", "Totality of circumstances, articulable facts."),
        LandmarkCaseEntry("crim_strickland", "Strickland v. Washington", "466 U.S. 668", 1984, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. VI", "Ineffective assistance requires (1) deficient performance below objective norms and (2) prejudice affecting outcome.", "Two-prong deficiency + prejudice test."),
        LandmarkCaseEntry("crim_mapp", "Mapp v. Ohio", "367 U.S. 643", 1961, LegalDomain.CRIMINAL_LAW, "U.S. Const. amends. IV & XIV", "Evidence obtained through unconstitutional searches and seizures is inadmissible in state as well as federal courts.", "Incorporated exclusionary rule against the states."),
        LandmarkCaseEntry("crim_katz", "Katz v. United States", "389 U.S. 347", 1967, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. IV", "Fourth Amendment protects people, not places; governs where there is a reasonable expectation of privacy.", "Subjective expectation + society recognizes as reasonable."),
        LandmarkCaseEntry("crim_crawford", "Crawford v. Washington", "541 U.S. 36", 2004, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. VI (Confrontation Clause)", "Testimonial out-of-court statements are barred unless the witness is unavailable and defendant had prior cross-examination.", "Replaced Roberts reliability test for testimonial hearsay."),
        LandmarkCaseEntry("crim_batson", "Batson v. Kentucky", "476 U.S. 79", 1986, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. XIV", "Prohibits using peremptory jury challenges to exclude potential jurors solely based on race.", "Three-step burden-shifting inquiry."),
        LandmarkCaseEntry("crim_barker", "Barker v. Wingo", "407 U.S. 514", 1972, LegalDomain.CRIMINAL_LAW, "U.S. Const. amend. VI (Speedy Trial)", "Speedy trial claims balance length of delay, reason for delay, assertion of right, and prejudice to defendant.", "Four-factor balancing test."),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun searchDictionary(query: String, domainFilter: LegalDomain? = null): List<LawDictionaryEntry> {
        val q = query.trim().lowercase(Locale.US)
        return lawDictionary.filter { entry ->
            (domainFilter == null || entry.domain == domainFilter) &&
                (q.isEmpty() ||
                    entry.term.lowercase(Locale.US).contains(q) ||
                    entry.definition.lowercase(Locale.US).contains(q) ||
                    entry.citation.lowercase(Locale.US).contains(q))
        }
    }

    fun searchCases(query: String, domainFilter: LegalDomain? = null): List<LandmarkCaseEntry> {
        val q = query.trim().lowercase(Locale.US)
        return landmarkCases.filter { c ->
            (domainFilter == null || c.domain == domainFilter) &&
                (q.isEmpty() ||
                    c.caseName.lowercase(Locale.US).contains(q) ||
                    c.citation.lowercase(Locale.US).contains(q) ||
                    c.constitutionalHook.lowercase(Locale.US).contains(q) ||
                    c.holding.lowercase(Locale.US).contains(q))
        }
    }

    suspend fun probePortal(target: LegalPortalTarget): LegalPortalProbeResult =
        withContext(Dispatchers.IO) {
            val started = System.nanoTime()
            runCatching {
                val req = Request.Builder()
                    .url(target.url)
                    .get()
                    .header("User-Agent", "AnikaAndroid/${BuildConfig.VERSION_NAME}")
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val latency = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                    val code = res.code
                    LegalPortalProbeResult(
                        targetId = target.id,
                        name = target.name,
                        url = target.url,
                        isReachable = code in 200..499,
                        httpCode = code,
                        latencyMs = latency,
                        detail = if (res.isSuccessful) "Live HTTPS $code in ${latency} ms" else "Reachable (HTTP $code — restricted bot access or portal gate)",
                    )
                }
            }.getOrElse { err ->
                val latency = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                LegalPortalProbeResult(
                    targetId = target.id,
                    name = target.name,
                    url = target.url,
                    isReachable = false,
                    httpCode = 0,
                    latencyMs = latency,
                    detail = "Unavailable: ${err.javaClass.simpleName}",
                )
            }
        }

    fun computeFilingHash(
        packetId: String,
        packetType: FilingPacketType,
        courtName: String,
        filingTitle: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = sha256Hex("$packetId|${packetType.name}|$courtName|$filingTitle|$createdAtUtc|$prevHash")

    fun createFilingPacket(
        context: Context,
        input: FilingPacketInput,
    ): Pair<CourtFilingPacket, List<CourtFilingPacket>> {
        val existing = loadFilingPackets(context)
        val prevHash = existing.lastOrNull()?.recordSha256 ?: LEGAL_FILING_GENESIS_HASH
        val id = "FIL-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val court = input.courtName.trim().ifBlank { input.packetType.courtLevel }
        val caseNo = input.caseNumber.trim().ifBlank { "UNASSIGNED / NEW FILING" }
        val plaintiff = input.plaintiffOrMovant.trim().ifBlank { "Plaintiff / Movant" }
        val defendant = input.defendantOrRespondent.trim().ifBlank { "Defendant / Respondent" }
        val title = input.filingTitle.trim().ifBlank { input.packetType.label }
        val facts = input.factualSummary.trim().ifBlank { "[Insert chronological numbered factual allegations supported by evidence.]" }
        val relief = input.reliefRequested.trim().ifBlank { "[Specify exact relief, damages, injunction, suppression, or order requested.]" }
        val cites = input.citedAuthorities.trim().ifBlank { input.packetType.primaryCitation }
        val filer = input.attorneyOrFilerName.trim().ifBlank { "Counsel / Self-Represented Filer" }
        val ts = nowIso()

        val doc = buildString {
            appendLine("DRAFT FOR ATTORNEY REVIEW — NOT FILED WITH ANY COURT")
            appendLine("============================================================")
            appendLine("IN THE ${court.uppercase(Locale.US)}")
            appendLine("Case No.: $caseNo | Draft ID: $id")
            appendLine()
            appendLine("$plaintiff,")
            appendLine("    Plaintiff / Movant,")
            appendLine("v.")
            appendLine("$defendant,")
            appendLine("    Defendant / Respondent.")
            appendLine("------------------------------------------------------------")
            appendLine(title.uppercase(Locale.US))
            appendLine("Primary Authority: ${input.packetType.primaryCitation}")
            appendLine("------------------------------------------------------------")
            appendLine()
            appendLine("I. INTRODUCTION & JURISDICTION")
            appendLine("This draft filing outline is prepared under ${input.packetType.primaryCitation} for review and adaptation to local court rules before submission.")
            appendLine()
            appendLine("II. FACTUAL BACKGROUND")
            appendLine(facts)
            appendLine()
            appendLine("III. LEGAL AUTHORITIES & ARGUMENT")
            appendLine(cites)
            appendLine()
            appendLine("IV. RELIEF REQUESTED")
            appendLine(relief)
            appendLine()
            appendLine("V. SIGNATURE & RULE 11 / SERVICE PLACEHOLDER")
            appendLine("Dated: ${ts.take(10)}")
            appendLine("Submitted by: $filer (Bar No.: ____________)")
            appendLine("Certificate of Service: Served electronically / via CM-ECF or first-class mail on opposing counsel/parties.")
            appendLine()
            appendLine("PRE-FILING CHECKLIST:")
            input.packetType.checklistHints.forEach { hint -> appendLine("[ ] $hint") }
        }

        val sha = computeFilingHash(id, input.packetType, court, title, ts, prevHash)
        val packet = CourtFilingPacket(
            packetId = id,
            packetType = input.packetType,
            courtName = court,
            caseNumber = caseNo,
            filingTitle = title,
            plaintiffOrMovant = plaintiff,
            defendantOrRespondent = defendant,
            documentText = doc,
            checklist = input.packetType.checklistHints,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = existing + packet
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("packetId", p.packetId)
                    put("packetType", p.packetType.name)
                    put("courtName", p.courtName)
                    put("caseNumber", p.caseNumber)
                    put("filingTitle", p.filingTitle)
                    put("plaintiffOrMovant", p.plaintiffOrMovant)
                    put("defendantOrRespondent", p.defendantOrRespondent)
                    put("documentText", p.documentText)
                    put("checklist", JSONArray().apply { p.checklist.forEach { put(it) } })
                    put("createdAtUtc", p.createdAtUtc)
                    put("prevHash", p.prevHash)
                    put("recordSha256", p.recordSha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FILINGS, arr.toString())
            .apply()
        return packet to updated
    }

    fun loadFilingPackets(context: Context): List<CourtFilingPacket> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FILINGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { FilingPacketType.valueOf(o.getString("packetType")) }
                    .getOrDefault(FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT)
                val clArr = o.optJSONArray("checklist") ?: JSONArray()
                val cl = (0 until clArr.length()).mapNotNull { clArr.optString(it, null) }
                CourtFilingPacket(
                    packetId = o.getString("packetId"),
                    packetType = type,
                    courtName = o.optString("courtName", ""),
                    caseNumber = o.optString("caseNumber", ""),
                    filingTitle = o.optString("filingTitle", ""),
                    plaintiffOrMovant = o.optString("plaintiffOrMovant", ""),
                    defendantOrRespondent = o.optString("defendantOrRespondent", ""),
                    documentText = o.optString("documentText", ""),
                    checklist = cl,
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    prevHash = o.optString("prevHash", LEGAL_FILING_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyFilingChain(context: Context): LegalFilingChainStatus {
        val records = loadFilingPackets(context)
        if (records.isEmpty()) {
            return LegalFilingChainStatus(0, true, null, LEGAL_FILING_GENESIS_HASH, "No filing drafts yet — genesis state intact.")
        }
        var expectedPrev = LEGAL_FILING_GENESIS_HASH
        for (i in records.indices) {
            val p = records[i]
            if (p.prevHash != expectedPrev) {
                return LegalFilingChainStatus(records.size, false, i, p.recordSha256, "Filing chain break at index $i.")
            }
            val computed = computeFilingHash(p.packetId, p.packetType, p.courtName, p.filingTitle, p.createdAtUtc, p.prevHash)
            if (computed != p.recordSha256) {
                return LegalFilingChainStatus(records.size, false, i, p.recordSha256, "Filing SHA-256 mismatch at index $i.")
            }
            expectedPrev = p.recordSha256
        }
        return LegalFilingChainStatus(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().recordSha256,
            message = "Verified ${records.size} filing packet draft(s) — chain intact.",
        )
    }

    fun createAttorneyBrief(
        context: Context,
        matterTitle: String,
        domain: LegalDomain,
        jurisdiction: String,
        opposingParty: String,
        keyDeadline: String,
        linkedRefId: String,
        summaryNotes: String,
    ): Pair<AttorneyReferralBrief, List<AttorneyReferralBrief>> {
        val existing = loadAttorneyBriefs(context)
        val id = "BRF-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val title = matterTitle.trim().ifBlank { "Legal Matter Intake" }
        val ts = nowIso()
        val text = buildString {
            appendLine("ATTORNEY BRIDGE & CO-COUNSEL INTAKE BRIEF")
            appendLine("Brief ID: $id | Created UTC: $ts")
            appendLine("Domain: ${domain.label} | Jurisdiction: ${jurisdiction.ifBlank { "TBD" }}")
            appendLine("Matter: $title")
            appendLine("Opposing Party (for conflict check): ${opposingParty.ifBlank { "TBD" }}")
            appendLine("Key Statutory / Court Deadline: ${keyDeadline.ifBlank { "Verify immediately with counsel" }}")
            appendLine("Linked App Record ID: ${linkedRefId.ifBlank { "None" }}")
            appendLine("------------------------------------------------------------")
            appendLine("Summary & Questions for Counsel:")
            appendLine(summaryNotes.ifBlank { "[Summarize material facts, exhibits, and requested legal review.]" })
            appendLine()
            append("NOTICE: Prepared for licensed attorney review — transmission does not create an attorney-client relationship.")
        }
        val sha = sha256Hex("$id|$title|${domain.name}|$jurisdiction|$ts")
        val brief = AttorneyReferralBrief(id, title, domain, jurisdiction, opposingParty, keyDeadline, linkedRefId, summaryNotes, text, ts, sha)
        val updated = listOf(brief) + existing
        val arr = JSONArray()
        updated.take(25).forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("briefId", b.briefId)
                    put("matterTitle", b.matterTitle)
                    put("domain", b.domain.name)
                    put("jurisdiction", b.jurisdiction)
                    put("opposingParty", b.opposingParty)
                    put("keyDeadline", b.keyDeadline)
                    put("linkedRefId", b.linkedRefId)
                    put("summaryNotes", b.summaryNotes)
                    put("briefText", b.briefText)
                    put("createdAtUtc", b.createdAtUtc)
                    put("sha256", b.sha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BRIEFS, arr.toString())
            .apply()
        return brief to updated.take(25)
    }

    fun loadAttorneyBriefs(context: Context): List<AttorneyReferralBrief> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BRIEFS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val dom = runCatching { LegalDomain.valueOf(o.getString("domain")) }.getOrDefault(LegalDomain.CIVIL_RIGHTS)
                AttorneyReferralBrief(
                    briefId = o.getString("briefId"),
                    matterTitle = o.optString("matterTitle", ""),
                    domain = dom,
                    jurisdiction = o.optString("jurisdiction", ""),
                    opposingParty = o.optString("opposingParty", ""),
                    keyDeadline = o.optString("keyDeadline", ""),
                    linkedRefId = o.optString("linkedRefId", ""),
                    summaryNotes = o.optString("summaryNotes", ""),
                    briefText = o.optString("briefText", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    sha256 = o.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun isTransientAiError(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in m || Regex("\\b(?:400|401|403)\\b").containsMatchIn(m)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(m) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "resource exhausted").any { it in m }
        }
        return false
    }

    fun buildGroundedPrompt(
        userQuestion: String,
        matchedCases: List<LandmarkCaseEntry>,
        matchedTerms: List<LawDictionaryEntry>,
    ): String = buildString {
        appendLine("You are a careful U.S. legal research assistant. Provide informational analysis ONLY — not legal advice.")
        appendLine("Ground your response in the verified built-in references below when relevant. Never fabricate fake case citations; if uncertain about a citation, say so explicitly.")
        appendLine("Structure clearly with: (1) Issue Summary, (2) Applicable Constitutional/Statutory Law, (3) Relevant Case Precedent, (4) Procedural & Filing Considerations, (5) Questions for a Licensed Attorney.")
        appendLine()
        if (matchedCases.isNotEmpty()) {
            appendLine("VERIFIED BUILT-IN CASE LAW REFERENCES:")
            matchedCases.forEach { c ->
                appendLine("- ${c.caseName}, ${c.citation} (${c.year}) [${c.constitutionalHook}]: ${c.holding}")
            }
            appendLine()
        }
        if (matchedTerms.isNotEmpty()) {
            appendLine("VERIFIED BUILT-IN LAW DICTIONARY TERMS:")
            matchedTerms.forEach { t ->
                appendLine("- ${t.term} (${t.citation}): ${t.definition}")
            }
            appendLine()
        }
        append("USER RESEARCH QUESTION: ${userQuestion.trim()}")
    }

    suspend fun runLegalAiResearch(
        userQuestion: String,
        onStreamChunk: (String) -> Unit = {},
    ): Result<LegalAiResearchResult> {
        val cleanQuery = userQuestion.trim()
        if (cleanQuery.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a legal research question first."))
        }
        val words = cleanQuery.split(Regex("\\s+")).filter { it.length >= 4 }.take(6)
        val matchedCases = landmarkCases.filter { c ->
            words.any { w ->
                c.caseName.contains(w, true) ||
                    c.holding.contains(w, true) ||
                    c.constitutionalHook.contains(w, true) ||
                    c.domain.label.contains(w, true)
            }
        }.ifEmpty { landmarkCases.take(4) }.take(6)

        val matchedTerms = lawDictionary.filter { t ->
            words.any { w ->
                t.term.contains(w, true) || t.definition.contains(w, true)
            }
        }.take(6)

        val prompt = buildGroundedPrompt(cleanQuery, matchedCases, matchedTerms)

        suspend fun streamFrom(model: GenerativeModel, timeoutMs: Long): String = withTimeout(timeoutMs) {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    onStreamChunk(sb.toString())
                }
            }
            sb.toString().trim()
        }

        return try {
            val answer = streamFrom(primaryAiModel, PRIMARY_TIMEOUT_MS)
            Result.success(
                LegalAiResearchResult(
                    query = cleanQuery,
                    modelUsed = "gemini-4-hydrogen",
                    responseText = answer,
                    groundedCases = matchedCases.map { "${it.caseName}, ${it.citation} (${it.year})" },
                    groundedTerms = matchedTerms.map { it.term },
                    generatedAtUtc = nowIso(),
                ),
            )
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.e(TAG, "Primary Legal AI model timed out, trying fallback", e)
            runFallbackLegalAi(cleanQuery, prompt, matchedCases, matchedTerms, onStreamChunk)
        } catch (e: Exception) {
            if (isTransientAiError(e)) {
                Log.e(TAG, "Primary Legal AI transient error, trying fallback", e)
                runFallbackLegalAi(cleanQuery, prompt, matchedCases, matchedTerms, onStreamChunk)
            } else {
                Log.e(TAG, "Legal AI research failed", e)
                Result.failure(e)
            }
        }
    }

    private suspend fun runFallbackLegalAi(
        query: String,
        prompt: String,
        matchedCases: List<LandmarkCaseEntry>,
        matchedTerms: List<LawDictionaryEntry>,
        onStreamChunk: (String) -> Unit,
    ): Result<LegalAiResearchResult> = try {
        val answer = withTimeout(FALLBACK_TIMEOUT_MS) {
            val sb = StringBuilder()
            fallbackAiModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    onStreamChunk(sb.toString())
                }
            }
            sb.toString().trim()
        }
        Result.success(
            LegalAiResearchResult(
                query = query,
                modelUsed = "gemini-3.5-flash-lite",
                responseText = answer,
                groundedCases = matchedCases.map { "${it.caseName}, ${it.citation} (${it.year})" },
                groundedTerms = matchedTerms.map { it.term },
                generatedAtUtc = nowIso(),
            ),
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Fallback Legal AI timed out", e)
        Result.failure(IllegalStateException("Legal AI request timed out. Please check connectivity and try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Fallback Legal AI failed", e)
        Result.failure(e)
    }
}
