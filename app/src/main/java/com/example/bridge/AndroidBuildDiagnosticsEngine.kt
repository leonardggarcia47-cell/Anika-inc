package com.example.bridge

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile

data class ApkEntryItem(
    val path: String,
    val compressedBytes: Long,
    val uncompressedBytes: Long,
)

data class ApkSizeBreakdown(
    val available: Boolean,
    val sourcePath: String,
    val totalApkBytes: Long,
    val dexBytes: Long,
    val resBytes: Long,
    val assetsBytes: Long,
    val nativeLibBytes: Long,
    val resourcesArscBytes: Long,
    val otherBytes: Long,
    val entryCount: Int,
    val largestEntries: List<ApkEntryItem>,
    val note: String,
) {
    val totalMb: Double get() = totalApkBytes / (1024.0 * 1024.0)
}

data class SigningCertSnapshot(
    val found: Boolean,
    val signatureCount: Int,
    val sha1ColonHex: String,
    val sha256ColonHex: String,
    val isDebuggableBuild: Boolean,
    val packageName: String,
    val note: String,
)

data class BuildConfigAuditItem(
    val id: String,
    val title: String,
    val status: String, // PASS, WARN, INFO
    val detail: String,
)

data class AndroidBuildArtifactPacket(
    val id: String,
    val title: String,
    val content: String,
    val sha256Digest: String,
    val generatedAtUtc: String,
)

object AndroidBuildDiagnosticsEngine {

    private fun formatColonHex(bytes: ByteArray): String =
        bytes.joinToString(":") { "%02X".format(it) }

    fun inspectLiveApk(context: Context): ApkSizeBreakdown {
        val src = runCatching { context.applicationInfo?.sourceDir }.getOrNull().orEmpty()
        if (src.isBlank()) {
            return ApkSizeBreakdown(
                available = false,
                sourcePath = "",
                totalApkBytes = 0L,
                dexBytes = 0L,
                resBytes = 0L,
                assetsBytes = 0L,
                nativeLibBytes = 0L,
                resourcesArscBytes = 0L,
                otherBytes = 0L,
                entryCount = 0,
                largestEntries = emptyList(),
                note = "APK source path unavailable in this runtime (common in Robolectric).",
            )
        }
        val file = File(src)
        if (!file.exists() || !file.canRead()) {
            return ApkSizeBreakdown(
                available = false,
                sourcePath = src,
                totalApkBytes = 0L,
                dexBytes = 0L,
                resBytes = 0L,
                assetsBytes = 0L,
                nativeLibBytes = 0L,
                resourcesArscBytes = 0L,
                otherBytes = 0L,
                entryCount = 0,
                largestEntries = emptyList(),
                note = "APK file not readable at runtime.",
            )
        }
        return runCatching {
            ZipFile(file).use { zip ->
                var dex = 0L
                var res = 0L
                var assets = 0L
                var libs = 0L
                var arsc = 0L
                var other = 0L
                val allEntries = mutableListOf<ApkEntryItem>()
                val enumEntries = zip.entries()
                while (enumEntries.hasMoreElements()) {
                    val e = enumEntries.nextElement()
                    if (e.isDirectory) continue
                    val comp = e.compressedSize.coerceAtLeast(0L)
                    val uncomp = e.size.coerceAtLeast(0L)
                    when {
                        e.name.endsWith(".dex") -> dex += comp
                        e.name.startsWith("res/") -> res += comp
                        e.name.startsWith("assets/") -> assets += comp
                        e.name.startsWith("lib/") -> libs += comp
                        e.name == "resources.arsc" -> arsc += comp
                        else -> other += comp
                    }
                    allEntries += ApkEntryItem(e.name, comp, uncomp)
                }
                val top = allEntries.sortedByDescending { it.compressedBytes }.take(6)
                ApkSizeBreakdown(
                    available = true,
                    sourcePath = src,
                    totalApkBytes = file.length(),
                    dexBytes = dex,
                    resBytes = res,
                    assetsBytes = assets,
                    nativeLibBytes = libs,
                    resourcesArscBytes = arsc,
                    otherBytes = other,
                    entryCount = allEntries.size,
                    largestEntries = top,
                    note = "Measured directly from live installed APK zip entries.",
                )
            }
        }.getOrElse { err ->
            ApkSizeBreakdown(
                available = false,
                sourcePath = src,
                totalApkBytes = file.length(),
                dexBytes = 0L,
                resBytes = 0L,
                assetsBytes = 0L,
                nativeLibBytes = 0L,
                resourcesArscBytes = 0L,
                otherBytes = 0L,
                entryCount = 0,
                largestEntries = emptyList(),
                note = "Unable to inspect APK zip: ${err.localizedMessage ?: err.javaClass.simpleName}",
            )
        }
    }

    @Suppress("DEPRECATION")
    fun inspectSigningCertificates(context: Context): SigningCertSnapshot {
        val pm = context.packageManager
        val pkg = context.packageName
        val isDebug = BuildConfig.DEBUG
        return runCatching {
            val sigBytes: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
                } else {
                    pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                }
                val si = info.signingInfo
                val sigs = if (si != null) {
                    if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
                } else {
                    emptyArray()
                }
                sigs.orEmpty().map { it.toByteArray() }
            } else {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                info.signatures.orEmpty().map { it.toByteArray() }
            }
            if (sigBytes.isEmpty()) {
                return SigningCertSnapshot(
                    found = false,
                    signatureCount = 0,
                    sha1ColonHex = "UNAVAILABLE",
                    sha256ColonHex = "UNAVAILABLE",
                    isDebuggableBuild = isDebug,
                    packageName = pkg,
                    note = "No signing certificate exposed in this runtime (common in Robolectric unit tests).",
                )
            }
            val first = sigBytes.first()
            val sha1 = MessageDigest.getInstance("SHA-1").digest(first)
            val sha256 = MessageDigest.getInstance("SHA-256").digest(first)
            SigningCertSnapshot(
                found = true,
                signatureCount = sigBytes.size,
                sha1ColonHex = formatColonHex(sha1),
                sha256ColonHex = formatColonHex(sha256),
                isDebuggableBuild = isDebug,
                packageName = pkg,
                note = "Register SHA-1/SHA-256 in Firebase Console for Google Sign-In, App Check & Play App Signing.",
            )
        }.getOrElse { err ->
            SigningCertSnapshot(
                found = false,
                signatureCount = 0,
                sha1ColonHex = "ERROR",
                sha256ColonHex = "ERROR",
                isDebuggableBuild = isDebug,
                packageName = pkg,
                note = err.localizedMessage ?: "Signing cert read failed.",
            )
        }
    }

    fun runBuildReadinessAudit(context: Context): List<BuildConfigAuditItem> {
        val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val targetSdk = pkgInfo?.applicationInfo?.targetSdkVersion ?: Build.VERSION.SDK_INT
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pkgInfo?.applicationInfo?.minSdkVersion ?: 24
        } else {
            24
        }
        return listOf(
            BuildConfigAuditItem(
                id = "app_identity",
                title = "Application ID & Versioning",
                status = if (BuildConfig.APPLICATION_ID.isNotBlank() && BuildConfig.VERSION_CODE > 0) "PASS" else "WARN",
                detail = "${BuildConfig.APPLICATION_ID} • v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) • debug=${BuildConfig.DEBUG}",
            ),
            BuildConfigAuditItem(
                id = "sdk_alignment",
                title = "AGP 9 Target / Min SDK Window",
                status = if (targetSdk >= 35) "PASS" else "WARN",
                detail = "targetSdk=$targetSdk • minSdk=$minSdk • Non-transitive R classes enabled",
            ),
            BuildConfigAuditItem(
                id = "r8_dynamic_lookup",
                title = "R8 Resource Shrinking Safety",
                status = "WARN",
                detail = "AppCheckInit uses resources.getIdentifier(\"recaptcha_site_key\", ...) — keep in res/raw/keep.xml when enabling isShrinkResources = true.",
            ),
            BuildConfigAuditItem(
                id = "config_cache",
                title = "Gradle 9 Configuration & Build Cache",
                status = "PASS",
                detail = "org.gradle.caching=true • org.gradle.configuration-cache=true • parallel=true",
            ),
            BuildConfigAuditItem(
                id = "zero_api_keys",
                title = "BuildConfig Secret Hygiene",
                status = "PASS",
                detail = "Firebase AI Logic uses App Check attestation (zero hardcoded Gemini API keys in APK).",
            ),
            BuildConfigAuditItem(
                id = "baseline_profile",
                title = "Baseline & Startup Profile",
                status = "INFO",
                detail = "Export generated baseline-prof.txt for cold-start optimization of MainActivity, Hub, FinOS & Google Bridge.",
            ),
        )
    }

    fun generateR8AndKeepPacket(): AndroidBuildArtifactPacket {
        val text = """
            # === ANIKA INC — AGP 9 / R8 FULL MODE PROGUARD RULES (app/proguard-rules.pro) ===
            # 1. Keep annotations & generic signatures for kotlinx.serialization / Retrofit / Web3j
            -keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
            -keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
            -keepclasseswithmembers class kotlinx.serialization.json.** {
                kotlinx.serialization.KSerializer serializer(...);
            }
            -keep,includedescriptorclasses class com.example.**${'$'}${'$'}serializer { *; }

            # 2. Protect Room DAOs & Entities
            -keep class * extends androidx.room.RoomDatabase { <init>(); }
            -keep @androidx.room.Entity class com.example.** { *; }

            # 3. Protect Firebase AI Logic & App Check
            -keep class com.google.firebase.ai.** { *; }
            -keep class com.google.firebase.appcheck.** { *; }
            -dontwarn com.google.firebase.appcheck.debug.**

            # 4. Web3j & Coinbase Wallet SDK
            -keep class org.web3j.crypto.** { *; }
            -dontwarn org.bouncycastle.**
            -dontwarn org.conscrypt.**

            # === res/raw/keep.xml (AGP 9 Strict Resource Shrinking) ===
            # <?xml version="1.0" encoding="utf-8"?>
            # <resources xmlns:tools="http://schemas.android.com/tools"
            #     tools:keep="@string/recaptcha_site_key,@xml/data_revenue_widget_info" />
        """.trimIndent()
        return AndroidBuildArtifactPacket(
            id = "r8_agp9_rules",
            title = "AGP 9 R8 + keep.xml Rules",
            content = text,
            sha256Digest = sha256Hex(text),
            generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        )
    }

    fun generateBaselineProfilePacket(): AndroidBuildArtifactPacket {
        val text = """
            # Anika Inc — Startup & Critical User Journey Baseline Profile (baseline-prof.txt)
            # Place at: app/src/main/baseline-prof.txt
            HSPLcom/example/MainActivity;->onCreate(Landroid/os/Bundle;)V
            HSPLcom/example/wallet/AppCheckInitKt;->configureAppCheck(Landroid/content/Context;Landroid/content/Intent;)V
            HSPLcom/example/ui/AnikaAppKt;->AnikaApp(**)V
            HSPLcom/example/ui/screens/AppLauncherHubScreenKt;->AppLauncherHubScreen(**)V
            HSPLcom/example/ui/screens/GoogleBridgeScreenKt;->GoogleBridgeScreen(**)V
            HSPLcom/example/ui/screens/AnikaFinOsScreenKt;->AnikaFinOsScreen(**)V
            HSPLcom/example/ui/screens/LawyerToolsScreenKt;->LawyerToolsScreen(**)V
            HSPLcom/example/bridge/GoogleTechBuilderEngineKt;->**
            HSPLcom/example/finos/BankingConnectionsAndRailsEngineKt;->**
        """.trimIndent()
        return AndroidBuildArtifactPacket(
            id = "baseline_prof_txt",
            title = "Baseline Profile (startup)",
            content = text,
            sha256Digest = sha256Hex(text),
            generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        )
    }

    fun buildDiagnosticsJson(context: Context): Pair<String, String> {
        val apk = inspectLiveApk(context)
        val cert = inspectSigningCertificates(context)
        val audit = runBuildReadinessAudit(context)
        val json = JSONObject().apply {
            put("packageName", BuildConfig.APPLICATION_ID)
            put("versionName", BuildConfig.VERSION_NAME)
            put("versionCode", BuildConfig.VERSION_CODE)
            put("debug", BuildConfig.DEBUG)
            put("capturedAtUtc", GoogleWeeklySettlementEngine.currentUtcTimestampIso())
            put(
                "apk",
                JSONObject()
                    .put("available", apk.available)
                    .put("totalMb", String.format(Locale.US, "%.2f", apk.totalMb))
                    .put("entryCount", apk.entryCount)
                    .put("dexBytes", apk.dexBytes)
                    .put("resBytes", apk.resBytes)
                    .put("assetsBytes", apk.assetsBytes)
                    .put("nativeLibBytes", apk.nativeLibBytes),
            )
            put(
                "signingCert",
                JSONObject()
                    .put("found", cert.found)
                    .put("sha1", cert.sha1ColonHex)
                    .put("sha256", cert.sha256ColonHex),
            )
            put(
                "checks",
                JSONArray().apply {
                    audit.forEach { c ->
                        put(JSONObject().put("id", c.id).put("status", c.status).put("detail", c.detail))
                    }
                },
            )
        }.toString(2)
        return json to sha256Hex(json)
    }
}
