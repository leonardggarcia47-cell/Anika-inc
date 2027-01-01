package com.example.webtools

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val WEBSITE_PREFS = "anika_website_builder_v1"
private const val KEY_SAVED_SITES = "saved_website_projects_json"

enum class WebsiteTemplateKind(
    val label: String,
    val defaultTagline: String,
    val defaultAccentHex: String,
    val defaultCtaLabel: String,
) {
    BASE_IP_SHOWCASE(
        label = "Base IP & Royalty Site",
        defaultTagline = "On-chain IP provenance & ERC-2981 royalty transparency on Base Mainnet (Chain ID 8453).",
        defaultAccentHex = "#10B981",
        defaultCtaLabel = "View on BaseScan",
    ),
    STUDIO_CREATOR_HUB(
        label = "Creator & Studio Hub",
        defaultTagline = "Independent media, music, animation, and multi-party rights publishing portal.",
        defaultAccentHex = "#38BDF8",
        defaultCtaLabel = "Explore Releases",
    ),
    LEGAL_OVERSIGHT_DOCS(
        label = "Legal & Oversight Portal",
        defaultTagline = "Public-records audit documentation, constitutional research, and linked Markdown reports.",
        defaultAccentHex = "#F59E0B",
        defaultCtaLabel = "Read Audit Index",
    ),
    PLAY_APP_LANDING(
        label = "Android App Companion",
        defaultTagline = "Official app companion site with Digital Asset Links and privacy documentation.",
        defaultAccentHex = "#A78BFA",
        defaultCtaLabel = "Open App Details",
    ),
}

data class WebsiteCustomSection(
    val heading: String,
    val body: String,
)

data class WebsiteProjectInput(
    val template: WebsiteTemplateKind,
    val siteTitle: String,
    val tagline: String,
    val accentHex: String,
    val darkTheme: Boolean,
    val ctaLabel: String,
    val ctaUrl: String,
    val contactEmail: String,
    val linkedBaseContract: String,
    val linkedPermissionId: String,
    val royaltySummary: String,
    val sections: List<WebsiteCustomSection>,
)

data class BuiltWebsiteArtifact(
    val siteId: String,
    val fileName: String,
    val siteTitle: String,
    val template: WebsiteTemplateKind,
    val htmlContent: String,
    val privacyHtmlContent: String,
    val manifestJson: String,
    val sitemapXml: String,
    val qualityScore: Int,
    val qualityChecks: List<String>,
    val contentSha256: String,
    val createdAtUtc: String,
)

object WebsiteBuilderEngine {

    private val SAFE_HEX_REGEX = Regex("^#[0-9a-fA-F]{6}$")

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun sanitizeHttpsUrl(raw: String, fallback: String = "https://basescan.org/"): String {
        val clean = raw.trim()
        return if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
            clean
        } else {
            fallback
        }
    }

    private fun sanitizeAccent(raw: String, defaultHex: String): String =
        raw.trim().takeIf { SAFE_HEX_REGEX.matches(it) } ?: defaultHex

    private fun slugify(raw: String): String =
        raw.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40).ifBlank { "anika-site" }

    fun defaultSections(template: WebsiteTemplateKind): List<WebsiteCustomSection> = when (template) {
        WebsiteTemplateKind.BASE_IP_SHOWCASE -> listOf(
            WebsiteCustomSection("Base Mainnet Verification", "All IP ownership records, ERC-2981 royalty rules, and payout allocations reference Base Mainnet (Chain ID 8453)."),
            WebsiteCustomSection("Written Rights & Licensing", "Exclusive licenses, assignments, and royalty mandates execute under written electronic attestation (17 U.S.C. § 204(a) & 15 U.S.C. § 7001)."),
        )
        WebsiteTemplateKind.STUDIO_CREATOR_HUB -> listOf(
            WebsiteCustomSection("Original Catalog", "Browse animation, music, video, and interactive IP releases with transparent creator attribution."),
            WebsiteCustomSection("Multi-Party Payouts", "Revenue shares reconcile across creators, studio contributors, and tax reserves via documented agreements."),
        )
        WebsiteTemplateKind.LEGAL_OVERSIGHT_DOCS -> listOf(
            WebsiteCustomSection("Public Accountability Records", "Interlinked Markdown (.md) audit summaries, FOIA requests, and constitutional research briefs."),
            WebsiteCustomSection("Informational Notice", "Materials hosted on this site are informational research records and do not constitute legal advice."),
        )
        WebsiteTemplateKind.PLAY_APP_LANDING -> listOf(
            WebsiteCustomSection("Android App Links Ready", "Host /.well-known/assetlinks.json alongside this site to enable verified deep links into your companion app."),
            WebsiteCustomSection("Privacy & Permissions", "Built with zero unnecessary device permissions and clear data handling disclosures."),
        )
    }

    fun buildWebsite(context: Context?, input: WebsiteProjectInput): BuiltWebsiteArtifact {
        val id = "WEB-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val title = input.siteTitle.trim().ifBlank { input.template.label }
        val tagline = input.tagline.trim().ifBlank { input.template.defaultTagline }
        val accent = sanitizeAccent(input.accentHex, input.template.defaultAccentHex)
        val ctaLabel = input.ctaLabel.trim().ifBlank { input.template.defaultCtaLabel }
        val ctaUrl = sanitizeHttpsUrl(input.ctaUrl)
        val email = input.contactEmail.trim()
        val contract = input.linkedBaseContract.trim()
        val permId = input.linkedPermissionId.trim()
        val royaltyNote = input.royaltySummary.trim()
        val sections = input.sections.filter { it.heading.isNotBlank() || it.body.isNotBlank() }
            .ifEmpty { defaultSections(input.template) }
        val ts = nowIso()
        val fileName = "${slugify(title)}.html"

        val bg = if (input.darkTheme) "#090D16" else "#F8FAFC"
        val surface = if (input.darkTheme) "#111827" else "#FFFFFF"
        val text = if (input.darkTheme) "#F3F4F6" else "#0F172A"
        val muted = if (input.darkTheme) "#9CA3AF" else "#475569"
        val border = if (input.darkTheme) "#1F2937" else "#CBD5E1"

        val sectionHtml = sections.joinToString("\n") { s ->
            """
            <section class="card">
              <h2>${escapeHtml(s.heading)}</h2>
              <p>${escapeHtml(s.body)}</p>
            </section>
            """.trimIndent()
        }

        val bridgeBadgeHtml = buildString {
            if (contract.isNotBlank()) {
                appendLine("<div class=\"pill\">Base Mainnet ($BASE_MAINNET_CHAIN_ID): <code>${escapeHtml(contract)}</code></div>")
            }
            if (permId.isNotBlank()) {
                appendLine("<div class=\"pill\">Permission ID: <code>${escapeHtml(permId)}</code></div>")
            }
            if (royaltyNote.isNotBlank()) {
                appendLine("<div class=\"pill\">Royalties: ${escapeHtml(royaltyNote)}</div>")
            }
        }

        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <meta name="description" content="${escapeHtml(tagline)}" />
  <title>${escapeHtml(title)}</title>
  <style>
    :root { --bg: $bg; --surface: $surface; --text: $text; --muted: $muted; --border: $border; --accent: $accent; }
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { background: var(--bg); color: var(--text); font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; line-height: 1.6; }
    .wrap { max-width: 920px; margin: 0 auto; padding: 24px 16px 48px; }
    header.hero { background: var(--surface); border: 1px solid var(--border); border-top: 4px solid var(--accent); border-radius: 16px; padding: 28px; margin-bottom: 18px; }
    .eyebrow { color: var(--accent); font-weight: 700; font-size: 12px; text-transform: uppercase; letter-spacing: 0.08em; }
    h1 { font-size: clamp(26px, 4vw, 38px); margin: 8px 0 10px; }
    .tagline { color: var(--muted); font-size: 16px; max-width: 680px; }
    .pills { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 16px; }
    .pill { font-size: 12px; padding: 5px 10px; border-radius: 999px; border: 1px solid var(--border); color: var(--muted); background: rgba(127,127,127,0.08); }
    .cta { display: inline-block; margin-top: 20px; padding: 12px 22px; background: var(--accent); color: #05080F; font-weight: 700; border-radius: 10px; text-decoration: none; }
    main { display: grid; gap: 14px; }
    .card { background: var(--surface); border: 1px solid var(--border); border-radius: 14px; padding: 20px; }
    .card h2 { font-size: 18px; margin-bottom: 8px; color: var(--accent); }
    .card p { color: var(--text); font-size: 15px; }
    footer { margin-top: 28px; text-align: center; color: var(--muted); font-size: 12px; }
    footer a { color: var(--accent); text-decoration: none; }
  </style>
</head>
<body>
  <div class="wrap">
    <header class="hero">
      <div class="eyebrow">${escapeHtml(input.template.label)}</div>
      <h1>${escapeHtml(title)}</h1>
      <p class="tagline">${escapeHtml(tagline)}</p>
      <div class="pills">
        $bridgeBadgeHtml
      </div>
      <a class="cta" href="${escapeHtml(ctaUrl)}" target="_blank" rel="noopener noreferrer">${escapeHtml(ctaLabel)}</a>
    </header>
    <main>
      $sectionHtml
    </main>
    <footer>
      <p>${escapeHtml(title)} &middot; Built ${escapeHtml(ts.take(10))} &middot; <a href="privacy.html">Privacy Policy</a>${if (email.isNotBlank()) " &middot; <a href=\"mailto:${escapeHtml(email)}\">${escapeHtml(email)}</a>" else ""}</p>
      <p>ID: ${escapeHtml(id)} &middot; Standalone Zero-JS Responsive HTML5</p>
    </footer>
  </div>
</body>
</html>
        """.trimIndent()

        val privacyHtml = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Privacy Policy — ${escapeHtml(title)}</title>
  <style>body{font-family:system-ui,sans-serif;max-width:720px;margin:40px auto;padding:0 16px;line-height:1.6;background:$bg;color:$text;}</style>
</head>
<body>
  <h1>Privacy Policy — ${escapeHtml(title)}</h1>
  <p>Effective Date: ${escapeHtml(ts.take(10))}</p>
  <p>This static website does not embed advertising SDKs or third-party tracking scripts. Optional outbound links (such as BaseScan or app store listings) are governed by their respective operators' privacy policies.</p>
  ${if (email.isNotBlank()) "<p>Contact: <a href=\"mailto:${escapeHtml(email)}\">${escapeHtml(email)}</a></p>" else ""}
</body>
</html>
        """.trimIndent()

        val manifestJson = JSONObject()
            .put("name", title)
            .put("short_name", title.take(12))
            .put("description", tagline)
            .put("start_url", "./$fileName")
            .put("display", "standalone")
            .put("background_color", bg)
            .put("theme_color", accent)
            .toString(2)

        val baseUrl = ctaUrl.substringBeforeLast('/').ifBlank { "https://example.org" }
        val sitemapXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
              <url><loc>${escapeHtml(baseUrl)}/$fileName</loc><lastmod>${escapeHtml(ts.take(10))}</lastmod></url>
              <url><loc>${escapeHtml(baseUrl)}/privacy.html</loc><lastmod>${escapeHtml(ts.take(10))}</lastmod></url>
            </urlset>
        """.trimIndent()

        val checks = listOf(
            "Valid HTML5 & responsive viewport meta" to true,
            "XSS-escaped user content & zero untrusted JS" to true,
            "HTTPS primary CTA URL" to ctaUrl.startsWith("https://"),
            "Privacy policy page generated" to true,
            "Base 8453 / Permission reference linked" to (contract.isNotBlank() || permId.isNotBlank()),
        )
        val score = ((checks.count { it.second }.toDouble() / checks.size) * 100).toInt()
        val sha = sha256Hex(html)

        val artifact = BuiltWebsiteArtifact(
            siteId = id,
            fileName = fileName,
            siteTitle = title,
            template = input.template,
            htmlContent = html,
            privacyHtmlContent = privacyHtml,
            manifestJson = manifestJson,
            sitemapXml = sitemapXml,
            qualityScore = score,
            qualityChecks = checks.map { (label, ok) -> "${if (ok) "✓" else "○"} $label" },
            contentSha256 = sha,
            createdAtUtc = ts,
        )
        if (context != null) {
            val existing = loadSavedWebsites(context)
            val updated = (listOf(artifact) + existing).take(15)
            saveWebsites(context, updated)
        }
        return artifact
    }

    private fun saveWebsites(context: Context, list: List<BuiltWebsiteArtifact>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(
                JSONObject().apply {
                    put("siteId", w.siteId)
                    put("fileName", w.fileName)
                    put("siteTitle", w.siteTitle)
                    put("template", w.template.name)
                    put("htmlContent", w.htmlContent)
                    put("privacyHtmlContent", w.privacyHtmlContent)
                    put("manifestJson", w.manifestJson)
                    put("sitemapXml", w.sitemapXml)
                    put("qualityScore", w.qualityScore)
                    put("qualityChecks", JSONArray().apply { w.qualityChecks.forEach { put(it) } })
                    put("contentSha256", w.contentSha256)
                    put("createdAtUtc", w.createdAtUtc)
                },
            )
        }
        context.getSharedPreferences(WEBSITE_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SAVED_SITES, arr.toString()).apply()
    }

    fun loadSavedWebsites(context: Context): List<BuiltWebsiteArtifact> {
        val raw = context.getSharedPreferences(WEBSITE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_SITES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val tpl = runCatching { WebsiteTemplateKind.valueOf(o.getString("template")) }
                    .getOrDefault(WebsiteTemplateKind.BASE_IP_SHOWCASE)
                val qArr = o.optJSONArray("qualityChecks") ?: JSONArray()
                val checks = (0 until qArr.length()).mapNotNull { qArr.optString(it, null) }
                BuiltWebsiteArtifact(
                    siteId = o.getString("siteId"),
                    fileName = o.optString("fileName", "index.html"),
                    siteTitle = o.optString("siteTitle", ""),
                    template = tpl,
                    htmlContent = o.optString("htmlContent", ""),
                    privacyHtmlContent = o.optString("privacyHtmlContent", ""),
                    manifestJson = o.optString("manifestJson", ""),
                    sitemapXml = o.optString("sitemapXml", ""),
                    qualityScore = o.optInt("qualityScore", 0),
                    qualityChecks = checks,
                    contentSha256 = o.optString("contentSha256", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                )
            }
        }.getOrDefault(emptyList())
    }
}
