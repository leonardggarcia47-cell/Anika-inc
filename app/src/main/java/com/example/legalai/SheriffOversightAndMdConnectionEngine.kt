package com.example.legalai

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val SHERIFF_MD_PREFS = "anika_sheriff_oversight_md_v1"
private const val KEY_MD_NODES = "sheriff_md_nodes_chain_json"

const val SHERIFF_MD_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

data class MdConnectionNode(
    val nodeId: String,
    val slug: String,
    val fileName: String,
    val toolType: SheriffMdToolType,
    val title: String,
    val agencyName: String,
    val countyState: String,
    val scorePercent: Int?,
    val markdownContent: String,
    val linkedSlugs: List<String>,
    val isImported: Boolean,
    val createdAtUtc: String,
    val prevHash: String,
    val chainSha256: String,
)

data class MdConnectionGraphSummary(
    val totalNodes: Int,
    val totalDirectedLinks: Int,
    val brokenLinkRefs: List<Pair<String, String>>,
    val agenciesTracked: List<String>,
    val countByType: Map<SheriffMdToolType, Int>,
)

object SheriffOversightAndMdConnectionEngine {

    const val NOTICE =
        "County sheriff oversight audits, misconduct citation records, and qualified-immunity legal-research briefs — " +
            "all built as interlinked Markdown (.md) files with SHA-256 chain integrity. Informational tool only — " +
            "cannot unilaterally remove qualified immunity (which only courts or statutes can do), not affiliated with any government agency, and not legal advice."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun slugify(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "record" }

    fun computeNodeHash(
        nodeId: String,
        slug: String,
        toolType: SheriffMdToolType,
        agencyName: String,
        markdownContent: String,
        createdAtUtc: String,
        prevHash: String,
    ): String {
        val bodyHash = sha256Hex(markdownContent)
        return sha256Hex("$nodeId|$slug|${toolType.name}|$agencyName|$bodyHash|$createdAtUtc|$prevHash")
    }

    fun extractMdLinks(markdown: String): List<String> {
        val results = linkedSetOf<String>()
        Regex("""\[\[([^\]|#]+)(?:[|#][^\]]*)?]]""").findAll(markdown).forEach { m ->
            val target = m.groupValues[1].trim().removeSuffix(".md")
            if (target.isNotBlank()) results.add(target)
        }
        Regex("""\[[^\]]+]\(([^)#\s]+\.md)\)""").findAll(markdown).forEach { m ->
            val target = m.groupValues[1].substringAfterLast('/').removeSuffix(".md").trim()
            if (target.isNotBlank()) results.add(target)
        }
        return results.toList()
    }

    fun parseFrontmatter(markdown: String): Map<String, String> {
        val trimmed = markdown.trimStart()
        if (!trimmed.startsWith("---")) return emptyMap()
        val endIdx = trimmed.indexOf("\n---", startIndex = 3)
        if (endIdx < 0) return emptyMap()
        val block = trimmed.substring(3, endIdx)
        val out = mutableMapOf<String, String>()
        block.lineSequence().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase(Locale.US)
                val value = line.substring(idx + 1).trim().trim('"')
                if (key.isNotBlank()) out[key] = value
            }
        }
        return out
    }

    private fun saveNodeList(context: Context, list: List<MdConnectionNode>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("nodeId", n.nodeId)
                    put("slug", n.slug)
                    put("fileName", n.fileName)
                    put("toolType", n.toolType.name)
                    put("title", n.title)
                    put("agencyName", n.agencyName)
                    put("countyState", n.countyState)
                    if (n.scorePercent != null) put("scorePercent", n.scorePercent) else put("scorePercent", JSONObject.NULL)
                    put("markdownContent", n.markdownContent)
                    put("linkedSlugs", JSONArray().apply { n.linkedSlugs.forEach { put(it) } })
                    put("isImported", n.isImported)
                    put("createdAtUtc", n.createdAtUtc)
                    put("prevHash", n.prevHash)
                    put("chainSha256", n.chainSha256)
                },
            )
        }
        context.getSharedPreferences(SHERIFF_MD_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MD_NODES, arr.toString())
            .apply()
    }

    private fun appendNode(
        context: Context,
        toolType: SheriffMdToolType,
        title: String,
        agencyName: String,
        countyState: String,
        scorePercent: Int?,
        buildMarkdown: (nodeId: String, slug: String, fileName: String, linkedSlugs: List<String>, ts: String, prevHash: String) -> String,
        explicitLinks: List<String> = emptyList(),
        isImported: Boolean = false,
        overrideSlug: String? = null,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> {
        val existing = loadNodes(context)
        val prevHash = existing.lastOrNull()?.chainSha256 ?: SHERIFF_MD_GENESIS_HASH
        val id = "MD-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val agencyClean = agencyName.trim().ifBlank { "County Sheriff Department" }
        val countyClean = countyState.trim().ifBlank { "County / State TBD" }
        val slug = overrideSlug?.let { slugify(it) }
            ?: "${toolType.slugPrefix}-${slugify(agencyClean)}-${id.takeLast(4).lowercase(Locale.US)}"
        val fileName = "$slug.md"
        val ts = nowIso()

        // Auto-connect to latest existing nodes for the same agency so tools form a real MD graph.
        val sameAgencyAutoLinks = existing
            .filter { it.agencyName.equals(agencyClean, ignoreCase = true) }
            .takeLast(4)
            .map { it.slug }
        val combinedLinks = (explicitLinks + sameAgencyAutoLinks).distinct().filter { it != slug }

        val md = buildMarkdown(id, slug, fileName, combinedLinks, ts, prevHash)
        val parsedLinks = (combinedLinks + extractMdLinks(md)).distinct().filter { it != slug }
        val chainHash = computeNodeHash(id, slug, toolType, agencyClean, md, ts, prevHash)

        val node = MdConnectionNode(
            nodeId = id,
            slug = slug,
            fileName = fileName,
            toolType = toolType,
            title = title.trim().ifBlank { toolType.label },
            agencyName = agencyClean,
            countyState = countyClean,
            scorePercent = scorePercent,
            markdownContent = md,
            linkedSlugs = parsedLinks,
            isImported = isImported,
            createdAtUtc = ts,
            prevHash = prevHash,
            chainSha256 = chainHash,
        )
        val updated = existing + node
        saveNodeList(context, updated)
        return node to updated
    }

    fun createAuditReportNode(
        context: Context,
        agencyName: String,
        countyState: String,
        scores: Map<SheriffAuditCategory, AuditScoreStatus>,
        notes: String,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> {
        var computedScore = 0
        return appendNode(
            context = context,
            toolType = SheriffMdToolType.SHERIFF_AUDIT_REPORT,
            title = "Sheriff Audit — ${agencyName.ifBlank { "County Sheriff" }}",
            agencyName = agencyName,
            countyState = countyState,
            scorePercent = null,
            buildMarkdown = { id, _, fileName, links, ts, prevHash ->
                val (pct, text) = SheriffOversightMarkdownTemplates.renderAuditMarkdown(
                    nodeId = id,
                    fileName = fileName,
                    agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                    countyState = countyState.trim().ifBlank { "County / State TBD" },
                    scores = scores,
                    notes = notes,
                    linkedSlugs = links,
                    createdAtUtc = ts,
                    prevHash = prevHash,
                )
                computedScore = pct
                text
            },
        ).let { (node, list) ->
            // Persist exact calculated transparency score into stored record.
            val patched = node.copy(scorePercent = computedScore)
            val updatedList = list.dropLast(1) + patched
            saveNodeList(context, updatedList)
            patched to updatedList
        }
    }

    fun createMisconductCitationNode(
        context: Context,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        category: MisconductCategory,
        involvedRoleOrUnit: String,
        factualSummary: String,
        policyViolated: String,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> {
        val evidenceRefs = LegalPracticeToolsEngine.loadEvidenceRecords(context).map {
            "${it.evidenceId} — ${it.itemLabel} (SHA-256: ${it.fileSha256.take(16)}…)"
        }
        return appendNode(
            context = context,
            toolType = SheriffMdToolType.MISCONDUCT_CITATION,
            title = "Citation: ${category.label}",
            agencyName = agencyName,
            countyState = countyState,
            scorePercent = null,
            buildMarkdown = { id, _, fileName, links, ts, prevHash ->
                SheriffOversightMarkdownTemplates.renderMisconductCitationMarkdown(
                    nodeId = id,
                    fileName = fileName,
                    agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                    countyState = countyState.trim().ifBlank { "County / State TBD" },
                    incidentDate = incidentDate,
                    category = category,
                    involvedRoleOrUnit = involvedRoleOrUnit,
                    factualSummary = factualSummary,
                    policyViolated = policyViolated,
                    evidenceRefs = evidenceRefs,
                    linkedSlugs = links,
                    createdAtUtc = ts,
                    prevHash = prevHash,
                )
            },
        )
    }

    fun createQiChallengeNode(
        context: Context,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        decedentOrVictimLabel: String,
        threatAnalysis: String,
        factualIndicators: Map<String, Boolean>,
        priorCaseAnalogy: String,
        countyPolicyGap: String,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> {
        var pct = 0
        return appendNode(
            context = context,
            toolType = SheriffMdToolType.QUALIFIED_IMMUNITY_CHALLENGE,
            title = "QI Challenge — ${agencyName.ifBlank { "County Sheriff" }}",
            agencyName = agencyName,
            countyState = countyState,
            scorePercent = null,
            buildMarkdown = { id, _, fileName, links, ts, prevHash ->
                val (p, text) = SheriffOversightMarkdownTemplates.renderQiChallengeMarkdown(
                    nodeId = id,
                    fileName = fileName,
                    agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                    countyState = countyState.trim().ifBlank { "County / State TBD" },
                    incidentDate = incidentDate,
                    decedentOrVictimLabel = decedentOrVictimLabel,
                    threatAnalysis = threatAnalysis,
                    factualIndicators = factualIndicators,
                    priorCaseAnalogy = priorCaseAnalogy,
                    countyPolicyGap = countyPolicyGap,
                    linkedSlugs = links,
                    createdAtUtc = ts,
                    prevHash = prevHash,
                )
                pct = p
                text
            },
        ).let { (node, list) ->
            val patched = node.copy(scorePercent = pct)
            val updatedList = list.dropLast(1) + patched
            saveNodeList(context, updatedList)
            patched to updatedList
        }
    }

    fun createConstitutionalQiBriefNode(
        context: Context,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        selectedClauseIds: Set<String>,
        preservationThesis: String,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> {
        var pct = 0
        return appendNode(
            context = context,
            toolType = SheriffMdToolType.CONSTITUTIONAL_QI_CHALLENGE,
            title = "Constitutional QI Brief — ${agencyName.ifBlank { "County Sheriff" }}",
            agencyName = agencyName,
            countyState = countyState,
            scorePercent = null,
            buildMarkdown = { id, _, fileName, links, ts, prevHash ->
                val (p, text) = ConstitutionalQiAnalysisBuilder.renderConstitutionalQiBriefMarkdown(
                    nodeId = id,
                    fileName = fileName,
                    agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                    countyState = countyState.trim().ifBlank { "County / State TBD" },
                    incidentDate = incidentDate,
                    selectedClauseIds = selectedClauseIds,
                    preservationThesis = preservationThesis,
                    linkedSlugs = links,
                    createdAtUtc = ts,
                    prevHash = prevHash,
                )
                pct = p
                text
            },
        ).let { (node, list) ->
            val patched = node.copy(scorePercent = pct)
            val updatedList = list.dropLast(1) + patched
            saveNodeList(context, updatedList)
            patched to updatedList
        }
    }

    fun createPublicRecordsNode(
        context: Context,
        agencyName: String,
        countyState: String,
        incidentDate: String,
        requesterName: String,
        extraScope: String,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> = appendNode(
        context = context,
        toolType = SheriffMdToolType.PUBLIC_RECORDS_FOIA,
        title = "Records Demand — ${agencyName.ifBlank { "County Sheriff" }}",
        agencyName = agencyName,
        countyState = countyState,
        scorePercent = null,
        buildMarkdown = { id, _, fileName, links, ts, prevHash ->
            SheriffOversightMarkdownTemplates.renderPublicRecordsMarkdown(
                nodeId = id,
                fileName = fileName,
                agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                countyState = countyState.trim().ifBlank { "County / State TBD" },
                incidentDate = incidentDate,
                requesterName = requesterName,
                extraScope = extraScope,
                linkedSlugs = links,
                createdAtUtc = ts,
                prevHash = prevHash,
            )
        },
    )

    fun createReferralMemoNode(
        context: Context,
        agencyName: String,
        countyState: String,
        incidentSummary: String,
        recipients: List<String>,
    ): Pair<MdConnectionNode, List<MdConnectionNode>> = appendNode(
        context = context,
        toolType = SheriffMdToolType.OVERSIGHT_REFERRAL_MEMO,
        title = "Referral Memo — ${agencyName.ifBlank { "County Sheriff" }}",
        agencyName = agencyName,
        countyState = countyState,
        scorePercent = null,
        buildMarkdown = { id, _, fileName, links, ts, prevHash ->
            SheriffOversightMarkdownTemplates.renderReferralMemoMarkdown(
                nodeId = id,
                fileName = fileName,
                agencyName = agencyName.trim().ifBlank { "County Sheriff Department" },
                countyState = countyState.trim().ifBlank { "County / State TBD" },
                incidentSummary = incidentSummary,
                recipients = recipients,
                linkedSlugs = links,
                createdAtUtc = ts,
                prevHash = prevHash,
            )
        },
    )

    fun importMarkdownNode(
        context: Context,
        originalFileName: String,
        rawMarkdown: String,
    ): Result<Pair<MdConnectionNode, List<MdConnectionNode>>> {
        val clean = rawMarkdown.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Imported Markdown file is empty."))
        }
        val fm = parseFrontmatter(clean)
        val slugBase = originalFileName.removeSuffix(".md").ifBlank { fm["title"] ?: "imported-note" }
        val type = fm["type"]?.let { t ->
            SheriffMdToolType.entries.firstOrNull { it.slugPrefix.equals(t, ignoreCase = true) }
        } ?: SheriffMdToolType.SHERIFF_AUDIT_REPORT
        val title = fm["title"]?.takeIf { it.isNotBlank() }
            ?: clean.lineSequence().firstOrNull { it.startsWith("# ") }?.removePrefix("# ")?.trim()
            ?: slugBase
        val agency = fm["agency"]?.takeIf { it.isNotBlank() } ?: "Imported Oversight Record"
        val county = fm["county_state"]?.takeIf { it.isNotBlank() } ?: "External MD"
        val links = extractMdLinks(clean)

        val pair = appendNode(
            context = context,
            toolType = type,
            title = title,
            agencyName = agency,
            countyState = county,
            scorePercent = null,
            explicitLinks = links,
            isImported = true,
            overrideSlug = slugBase,
            buildMarkdown = { _, _, _, _, _, _ -> clean },
        )
        return Result.success(pair)
    }

    fun loadNodes(context: Context): List<MdConnectionNode> {
        val raw = context.getSharedPreferences(SHERIFF_MD_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MD_NODES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { SheriffMdToolType.valueOf(o.getString("toolType")) }
                    .getOrDefault(SheriffMdToolType.SHERIFF_AUDIT_REPORT)
                val linksArr = o.optJSONArray("linkedSlugs") ?: JSONArray()
                val links = (0 until linksArr.length()).mapNotNull { linksArr.optString(it, null) }
                MdConnectionNode(
                    nodeId = o.getString("nodeId"),
                    slug = o.optString("slug", ""),
                    fileName = o.optString("fileName", ""),
                    toolType = type,
                    title = o.optString("title", ""),
                    agencyName = o.optString("agencyName", ""),
                    countyState = o.optString("countyState", ""),
                    scorePercent = if (o.isNull("scorePercent")) null else o.optInt("scorePercent"),
                    markdownContent = o.optString("markdownContent", ""),
                    linkedSlugs = links,
                    isImported = o.optBoolean("isImported", false),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    prevHash = o.optString("prevHash", SHERIFF_MD_GENESIS_HASH),
                    chainSha256 = o.optString("chainSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyMdChain(context: Context): ChainVerificationSummary {
        val nodes = loadNodes(context)
        if (nodes.isEmpty()) {
            return ChainVerificationSummary(0, true, null, SHERIFF_MD_GENESIS_HASH, "No sheriff oversight .md records yet — genesis state intact.")
        }
        var expectedPrev = SHERIFF_MD_GENESIS_HASH
        for (i in nodes.indices) {
            val n = nodes[i]
            if (n.prevHash != expectedPrev) {
                return ChainVerificationSummary(nodes.size, false, i, n.chainSha256, "Oversight MD chain break at index $i.")
            }
            val computed = computeNodeHash(n.nodeId, n.slug, n.toolType, n.agencyName, n.markdownContent, n.createdAtUtc, n.prevHash)
            if (computed != n.chainSha256) {
                return ChainVerificationSummary(nodes.size, false, i, n.chainSha256, "Oversight MD SHA-256 mismatch at index $i.")
            }
            expectedPrev = n.chainSha256
        }
        return ChainVerificationSummary(
            totalRecords = nodes.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = nodes.last().chainSha256,
            message = "Verified ${nodes.size} linked sheriff oversight .md record(s) — chain intact.",
        )
    }

    fun summarizeGraph(nodes: List<MdConnectionNode>): MdConnectionGraphSummary {
        val knownSlugs = nodes.map { it.slug }.toSet()
        val broken = mutableListOf<Pair<String, String>>()
        var directed = 0
        nodes.forEach { n ->
            n.linkedSlugs.forEach { target ->
                directed++
                if (target !in knownSlugs) broken.add(n.slug to target)
            }
        }
        val byType = nodes.groupingBy { it.toolType }.eachCount()
        return MdConnectionGraphSummary(
            totalNodes = nodes.size,
            totalDirectedLinks = directed,
            brokenLinkRefs = broken,
            agenciesTracked = nodes.map { it.agencyName }.distinct().sorted(),
            countByType = byType,
        )
    }

    fun buildMasterIndexMarkdown(context: Context): String {
        val nodes = loadNodes(context)
        val chain = verifyMdChain(context)
        val graph = summarizeGraph(nodes)
        val evidence = LegalPracticeToolsEngine.loadEvidenceRecords(context)
        val filings = LawyerFilingAndCaseLawAiEngine.loadFilingPackets(context)
        val ts = nowIso()
        return buildString {
            append(
                SheriffOversightMarkdownTemplates.frontmatter(
                    nodeId = "INDEX",
                    fileName = "INDEX.md",
                    type = SheriffMdToolType.MD_INDEX_MANIFEST,
                    title = "County Sheriff Oversight & QI Markdown Knowledge Graph",
                    agencyName = graph.agenciesTracked.joinToString("; ").ifBlank { "All Tracked Agencies" },
                    countyState = "Multi-County Oversight Index",
                    createdAtUtc = ts,
                    linkedSlugs = nodes.map { it.slug },
                    prevHash = chain.headHash,
                    tags = listOf("index", "md-graph", "sheriff-oversight", "qualified-immunity"),
                ),
            )
            appendLine("# County Sheriff Oversight & Qualified Immunity MD Index")
            appendLine()
            appendLine("> **Chain Integrity:** ${if (chain.isIntact) "VERIFIED INTACT" else "CHECK ALERT"} — ${chain.message}  ")
            appendLine("> **Linked Records:** ${graph.totalNodes} `.md` nodes · ${graph.totalDirectedLinks} cross-links · ${evidence.size} evidence hashes · ${filings.size} court filing drafts  ")
            appendLine("> **Legal Notice:** Informational civil-rights research & documentation index only — not legal advice; qualified immunity can only be overcome in court or changed by statute.")
            appendLine()
            appendLine("## Connected Markdown Documents")
            if (nodes.isEmpty()) {
                appendLine("- *(Create an Audit, Misconduct Citation, QI Brief, Records Request, or Referral Memo to populate this index.)*")
            } else {
                nodes.forEach { n ->
                    val scoreTag = n.scorePercent?.let { " — **${it}%**" } ?: ""
                    val linksStr = if (n.linkedSlugs.isNotEmpty()) " → ${n.linkedSlugs.joinToString(", ") { "[[$it]]" }}" else ""
                    appendLine("- [[${n.slug}]] ([${n.fileName}](${n.fileName})) · *${n.toolType.shortLabel}* · ${n.agencyName}$scoreTag$linksStr")
                }
            }
            if (evidence.isNotEmpty()) {
                appendLine()
                appendLine("## Linked Evidence Chain-of-Custody (Practice Tools)")
                evidence.forEach { e ->
                    appendLine("- `${e.evidenceId}` — ${e.itemLabel} (`${e.fileSha256.take(16)}…`)")
                }
            }
            if (filings.isNotEmpty()) {
                appendLine()
                appendLine("## Linked Court Filing Drafts (Filing Tools)")
                filings.forEach { f ->
                    appendLine("- `${f.packetId}` — ${f.filingTitle} (${f.courtName})")
                }
            }
            appendLine()
            appendLine("## Connection Map (Mermaid)")
            appendLine("```mermaid")
            appendLine("graph LR")
            if (nodes.isEmpty()) {
                appendLine("    INDEX[INDEX.md]")
            } else {
                nodes.forEach { n ->
                    val safeId = n.slug.replace("-", "_")
                    val label = "${n.toolType.shortLabel}: ${n.nodeId}"
                    appendLine("    $safeId[\"$label\"]")
                    n.linkedSlugs.forEach { target ->
                        appendLine("    $safeId --> ${target.replace("-", "_")}")
                    }
                }
            }
            appendLine("```")
        }
    }

    fun buildConnectedBundleMarkdown(context: Context): String {
        val nodes = loadNodes(context)
        return buildString {
            appendLine("<!-- FILE: INDEX.md -->")
            appendLine(buildMasterIndexMarkdown(context))
            nodes.forEach { n ->
                appendLine()
                appendLine("<!-- FILE: ${n.fileName} | SHA-256: ${n.chainSha256} -->")
                appendLine(n.markdownContent)
            }
        }
    }
}
