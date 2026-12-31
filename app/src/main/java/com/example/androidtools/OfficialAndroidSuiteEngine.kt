package com.example.androidtools

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import androidx.core.app.NotificationManagerCompat
import com.example.BuildConfig
import com.example.bridge.sha256Hex
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.legalai.LawyerFilingAndCaseLawAiEngine
import com.example.legalai.LegalPracticeToolsEngine
import com.example.legalai.SheriffOversightAndMdConnectionEngine
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.tokenization.ConstitutionalTokenizationAndBankingEngine
import com.example.wallet.GoogleWeeklySettlementEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AndroidDeviceDiagnostics(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
    val deviceModel: String,
    val manufacturer: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val freeStorageMb: Long,
    val notificationsEnabled: Boolean,
    val localeTag: String,
    val capturedAtUtc: String,
)

data class SuiteLedgerAuditItem(
    val ledgerId: String,
    val moduleName: String,
    val totalRecords: Int,
    val isIntact: Boolean,
    val headHash: String,
    val detail: String,
)

data class FullSuiteAuditReport(
    val diagnostics: AndroidDeviceDiagnostics,
    val capabilities: GoogleAndroidCapabilities,
    val ledgers: List<SuiteLedgerAuditItem>,
    val allChainsIntact: Boolean,
    val totalAuditedRecords: Int,
    val playBridgeAppsCount: Int,
    val legalDictionaryCount: Int,
    val landmarkCasesCount: Int,
    val publicSkillsCount: Int,
    val exportJson: String,
    val reportSha256: String,
    val generatedAtUtc: String,
)

data class OfficialAndroidDocTarget(
    val id: String,
    val name: String,
    val url: String,
    val description: String,
)

data class AndroidDocProbeResult(
    val targetId: String,
    val isReachable: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val detail: String,
)

object OfficialAndroidSuiteEngine {

    const val NOTICE =
        "Official Android Suite Command Center: real device & Google capability diagnostics (zero extra permissions), " +
            "native PDF/Print & SAF export, unified SHA-256 verification across all 8 ANIKA ledgers, and official Android/Google developer references."

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    val officialAndroidDocs: List<OfficialAndroidDocTarget> = listOf(
        OfficialAndroidDocTarget(
            id = "android_dev_docs",
            name = "Android Developers Documentation",
            url = "https://developer.android.com/docs",
            description = "Official Jetpack Compose, target SDK, and Android platform guides.",
        ),
        OfficialAndroidDocTarget(
            id = "play_console",
            name = "Google Play Console",
            url = "https://play.google.com/console/about/",
            description = "App signing fingerprints, releases, Data Safety, and Play distribution.",
        ),
        OfficialAndroidDocTarget(
            id = "android_app_links",
            name = "Android App Links & Digital Asset Links",
            url = "https://developer.android.com/training/app-links/verify-android-applinks",
            description = "Official specification for hosting .well-known/assetlinks.json.",
        ),
        OfficialAndroidDocTarget(
            id = "play_policy_center",
            name = "Google Play Policy Center",
            url = "https://play.google/developer-content-policy/",
            description = "Current permission, metadata, privacy, and content policies.",
        ),
        OfficialAndroidDocTarget(
            id = "firebase_app_check",
            name = "Firebase AI Logic & App Check",
            url = "https://firebase.google.com/docs/ai-logic",
            description = "Official Gemini SDK & zero-API-key App Check attestation docs.",
        ),
        OfficialAndroidDocTarget(
            id = "android_pdf_print",
            name = "Android Printing & PdfDocument API",
            url = "https://developer.android.com/training/printing/custom-docs",
            description = "Native zero-permission PDF rendering and system Save-as-PDF printing.",
        ),
        OfficialAndroidDocTarget(
            id = "google_calendar_intents",
            name = "Android Calendar Common Intents",
            url = "https://developer.android.com/guide/components/intents-common#Calendar",
            description = "Zero-permission court deadline handoff to Google Calendar.",
        ),
        OfficialAndroidDocTarget(
            id = "android_saf_drive",
            name = "Storage Access Framework (Google Drive)",
            url = "https://developer.android.com/training/data-storage/shared/documents-files",
            description = "Create/export PDF & JSON files directly to Downloads or Google Drive.",
        ),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun collectAndroidDiagnostics(context: Context): AndroidDeviceDiagnostics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val (availRamMb, totalRamMb) = if (am != null) {
            am.getMemoryInfo(memInfo)
            (memInfo.availMem / (1024L * 1024L)) to (memInfo.totalMem / (1024L * 1024L))
        } else {
            0L to 0L
        }

        val freeStorageMb = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        }.getOrDefault(0L)

        val notificationsEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(false)

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH ?: "Unknown"
        } else {
            "Pre-M"
        }

        return AndroidDeviceDiagnostics(
            applicationId = BuildConfig.APPLICATION_ID,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            deviceModel = Build.MODEL ?: "Android Device",
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = securityPatch,
            availableRamMb = availRamMb,
            totalRamMb = totalRamMb,
            freeStorageMb = freeStorageMb,
            notificationsEnabled = notificationsEnabled,
            localeTag = Locale.getDefault().toLanguageTag(),
            capturedAtUtc = nowIso(),
        )
    }

    fun runFullSuiteAudit(context: Context): FullSuiteAuditReport {
        val diag = collectAndroidDiagnostics(context)
        val caps = AndroidDocumentExportHelper.collectGoogleAndroidCapabilities(context)
        val ts = nowIso()

        val ipChain = PublicConstitutionalIpExchangeEngine.verifySettlementChain(context)
        val tokenChain = ConstitutionalTokenizationAndBankingEngine.verifyTokenRegistryChain(context)
        val permChain = AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)
        val contractChain = AnikaPermissionsOccPlayContractsEngine.verifyContractsChain(context)
        val filingChain = LawyerFilingAndCaseLawAiEngine.verifyFilingChain(context)
        val aiPermChain = AiWritePermissionsEngine.verifyAiPermissionsChain(context)
        val evidenceChain = LegalPracticeToolsEngine.verifyEvidenceChain(context)
        val sheriffMdChain = SheriffOversightAndMdConnectionEngine.verifyMdChain(context)

        val ledgers = listOf(
            SuiteLedgerAuditItem("ip_settlements", "Public IP Exchange Settlements", ipChain.totalRecords, ipChain.isIntact, ipChain.headHash, ipChain.message),
            SuiteLedgerAuditItem("token_blueprints", "Tokenization Blueprint Ledger", tokenChain.totalRecords, tokenChain.isIntact, tokenChain.headHash, tokenChain.message),
            SuiteLedgerAuditItem("writing_permissions", "Writing & Legal Permissions", permChain.totalRecords, permChain.isIntact, permChain.headHash, permChain.message),
            SuiteLedgerAuditItem("ai_write_permissions", "AI Write Permissions (Op. 512)", aiPermChain.totalRecords, aiPermChain.isIntact, aiPermChain.headHash, aiPermChain.message),
            SuiteLedgerAuditItem("payout_contracts", "Multi-Party Payout Contracts", contractChain.totalRecords, contractChain.isIntact, contractChain.headHash, contractChain.message),
            SuiteLedgerAuditItem("court_filings", "Court & Agency Filing Drafts", filingChain.totalRecords, filingChain.isIntact, filingChain.headHash, filingChain.message),
            SuiteLedgerAuditItem("evidence_custody", "Evidence Chain of Custody (FRE 902)", evidenceChain.totalRecords, evidenceChain.isIntact, evidenceChain.headHash, evidenceChain.message),
            SuiteLedgerAuditItem("sheriff_oversight_md", "Sheriff Oversight & QI (.md Graph)", sheriffMdChain.totalRecords, sheriffMdChain.isIntact, sheriffMdChain.headHash, sheriffMdChain.message),
        )

        val allIntact = ledgers.all { it.isIntact }
        val totalRecords = ledgers.sumOf { it.totalRecords }
        val playAppsCount = AnikaPermissionsOccPlayContractsEngine.loadPlayBridgeApps(context).size
        val dictCount = LawyerFilingAndCaseLawAiEngine.lawDictionary.size
        val casesCount = LawyerFilingAndCaseLawAiEngine.landmarkCases.size
        val skillsCount = PublicConstitutionalIpExchangeEngine.publicSkills.size

        val rawPayload = JSONObject().apply {
            put("schema", "anika.android.suite.audit.v2")
            put("generatedAtUtc", ts)
            put("allChainsIntact", allIntact)
            put("totalAuditedRecords", totalRecords)
            put(
                "android",
                JSONObject().apply {
                    put("applicationId", diag.applicationId)
                    put("versionName", diag.versionName)
                    put("versionCode", diag.versionCode)
                    put("deviceModel", diag.deviceModel)
                    put("manufacturer", diag.manufacturer)
                    put("androidRelease", diag.androidRelease)
                    put("sdkInt", diag.sdkInt)
                    put("securityPatch", diag.securityPatch)
                    put("availableRamMb", diag.availableRamMb)
                    put("freeStorageMb", diag.freeStorageMb)
                    put("notificationsEnabled", diag.notificationsEnabled)
                    put("gmsAvailable", caps.googlePlayServicesAvailable)
                    put("gmsVersion", caps.googlePlayServicesVersion)
                    put("webViewVersion", caps.webViewVersion)
                    put("printFrameworkAvailable", caps.printFrameworkAvailable)
                    put("supportedAbis", caps.supportedAbis)
                },
            )
            put(
                "catalogs",
                JSONObject().apply {
                    put("playBridgeApps", playAppsCount)
                    put("lawDictionaryTerms", dictCount)
                    put("landmarkCases", casesCount)
                    put("publicConstitutionalSkills", skillsCount)
                },
            )
            put(
                "ledgers",
                JSONArray().apply {
                    ledgers.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("id", l.ledgerId)
                                put("module", l.moduleName)
                                put("totalRecords", l.totalRecords)
                                put("isIntact", l.isIntact)
                                put("headHash", l.headHash)
                                put("detail", l.detail)
                            },
                        )
                    }
                },
            )
        }
        val sha = sha256Hex(rawPayload.toString())
        val exportJson = rawPayload.apply { put("auditSha256", sha) }.toString(2)

        return FullSuiteAuditReport(
            diagnostics = diag,
            capabilities = caps,
            ledgers = ledgers,
            allChainsIntact = allIntact,
            totalAuditedRecords = totalRecords,
            playBridgeAppsCount = playAppsCount,
            legalDictionaryCount = dictCount,
            landmarkCasesCount = casesCount,
            publicSkillsCount = skillsCount,
            exportJson = exportJson,
            reportSha256 = sha,
            generatedAtUtc = ts,
        )
    }

    suspend fun probeDocTarget(target: OfficialAndroidDocTarget): AndroidDocProbeResult =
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
                    AndroidDocProbeResult(
                        targetId = target.id,
                        isReachable = res.code in 200..499,
                        httpCode = res.code,
                        latencyMs = latency,
                        detail = if (res.isSuccessful) "Live HTTPS ${res.code} in ${latency} ms" else "Reachable (HTTP ${res.code})",
                    )
                }
            }.getOrElse { err ->
                val latency = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                AndroidDocProbeResult(target.id, false, 0, latency, "Unavailable: ${err.javaClass.simpleName}")
            }
        }
}
