package com.example.ucc

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class LiveChannelType(
    val id: String,
    val label: String,
    val officialName: String,
    val queryHint: String,
    val sampleQuery: String,
    val baseEndpoint: String,
    val authSummary: String,
) {
    GLEIF_LEI(
        id = "GLEIF_LEI",
        label = "GLEIF LEI",
        officialName = "GLEIF Global Legal Entity Identifier API v1",
        queryHint = "Legal name or 20-char LEI (e.g. Apple Inc)",
        sampleQuery = "Apple Inc",
        baseEndpoint = "https://api.gleif.org/api/v1/lei-records",
        authSummary = "Free CC0 open API · No API key required",
    ),
    SEC_EDGAR(
        id = "SEC_EDGAR",
        label = "SEC EDGAR",
        officialName = "U.S. SEC EDGAR Company Submissions API",
        queryHint = "CIK number (auto-padded to 10 digits, e.g. 320193)",
        sampleQuery = "0000320193",
        baseEndpoint = "https://data.sec.gov/submissions",
        authSummary = "Free federal API · No key (mandatory User-Agent header, <=10 req/sec)",
    ),
    CO_SOS_ENTITIES(
        id = "CO_SOS_ENTITIES",
        label = "CO Entities",
        officialName = "Colorado SOS Business Entities (Socrata 4ykn-tg5h)",
        queryHint = "Entity name keyword (e.g. ANIKA)",
        sampleQuery = "DENVER",
        baseEndpoint = "https://data.colorado.gov/resource/4ykn-tg5h.json",
        authSummary = "Free SODA open data API · No API key required",
    ),
    CO_SOS_UCC(
        id = "CO_SOS_UCC",
        label = "CO UCC",
        officialName = "Colorado SOS UCC Filings (Socrata wffy-3uut)",
        queryHint = "UCC file ID or leave blank for latest filings",
        sampleQuery = "",
        baseEndpoint = "https://data.colorado.gov/resource/wffy-3uut.json",
        authSummary = "Free SODA open data API · Companion collateral dataset: 4am6-w6u4",
    ),
}

enum class OfficialChannelAccessMode(val badge: String) {
    API_KEY_REQUIRED("API KEY REQ"),
    AUTHORIZED_ONLY("AUTHORIZED ONLY"),
    BULK_OPEN_SFTP("BULK / SFTP"),
    DOMESTIC_EXEMPT("EXEMPT (2026 RULE)"),
}

data class OfficialChannelDescriptor(
    val id: String,
    val name: String,
    val jurisdiction: String,
    val accessMode: OfficialChannelAccessMode,
    val protocol: String,
    val endpointOrSpec: String,
    val portalUrl: String,
    val credentialRequirement: String,
    val notes: String,
)

data class ChannelEntityRecord(
    val title: String,
    val identifier: String,
    val status: String,
    val jurisdiction: String,
    val detail: String,
)

data class LiveChannelLookupResult(
    val success: Boolean,
    val channel: LiveChannelType,
    val requestUrl: String,
    val httpStatusCode: Int,
    val checkedAtUtc: String,
    val records: List<ChannelEntityRecord> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

object OfficialChannelConnectorEngine {

    const val SEC_USER_AGENT = "AnikaIncBusinessToolkit/1.0 (legal-ops@anika-inc.com)"

    val officialChannelDirectory: List<OfficialChannelDescriptor> = listOf(
        OfficialChannelDescriptor(
            id = "CA_SOS_BIZFILE",
            name = "California SOS (bizfile Online & Dev Portal)",
            jurisdiction = "US-CA",
            accessMode = OfficialChannelAccessMode.API_KEY_REQUIRED,
            protocol = "Azure API Mgmt REST + UCC XML Guides",
            endpointOrSpec = "https://calicodev.sos.ca.gov (Ocp-Apim-Subscription-Key)",
            portalUrl = "https://bizfileonline.sos.ca.gov",
            credentialRequirement = "Register on CA SOS Developer Portal for subscription key (`CA_SOS_API_KEY`).",
            notes = "Supports Business Entity Search and UCC XML implementation guides.",
        ),
        OfficialChannelDescriptor(
            id = "TX_SOS_PORTAL",
            name = "Texas SOS (SOSPortal / SOSDirect)",
            jurisdiction = "US-TX",
            accessMode = OfficialChannelAccessMode.API_KEY_REQUIRED,
            protocol = "UCC Web Services XML + JSON Bulk Orders",
            endpointOrSpec = "https://www.sos.state.tx.us/ucc/",
            portalUrl = "https://www.sos.state.tx.us/ucc/",
            credentialRequirement = "Active SOSPortal/SOSDirect account + web services onboarding.",
            notes = "Texas transitioned UCC filings to electronic portal; paper UCC discontinued.",
        ),
        OfficialChannelDescriptor(
            id = "DE_CORP_ICIS",
            name = "Delaware Division of Corporations (ICIS / e-UCC)",
            jurisdiction = "US-DE",
            accessMode = OfficialChannelAccessMode.AUTHORIZED_ONLY,
            protocol = "Authorized UCC Submitter XML Gateway",
            endpointOrSpec = "https://corp.delaware.gov (Authorized Submitters Only)",
            portalUrl = "https://corp.delaware.gov",
            credentialRequirement = "Approved Delaware Authorized Submitter agreement or certified search agent.",
            notes = "Automated data mining / scraping of Delaware's public web search is prohibited.",
        ),
        OfficialChannelDescriptor(
            id = "FL_SUNBIZ_UCC",
            name = "Florida Sunbiz & Secured Transaction Registry",
            jurisdiction = "US-FL",
            accessMode = OfficialChannelAccessMode.BULK_OPEN_SFTP,
            protocol = "Free Daily/Quarterly SFTP + FloridaUCC Portal",
            endpointOrSpec = "sftp.floridados.gov (Public Bulk Files)",
            portalUrl = "https://dos.fl.gov/sunbiz/",
            credentialRequirement = "No fee for Sunbiz public data downloads; UCC filing via FloridaUCC.",
            notes = "Official corporate master and daily update files published directly by FL Dept. of State.",
        ),
        OfficialChannelDescriptor(
            id = "SAM_GOV_ENTITY",
            name = "SAM.gov Federal Entity Information API v3",
            jurisdiction = "US-FED",
            accessMode = OfficialChannelAccessMode.API_KEY_REQUIRED,
            protocol = "REST JSON (api.sam.gov / api.data.gov)",
            endpointOrSpec = "https://api.sam.gov/entity-information/v3/entities",
            portalUrl = "https://sam.gov",
            credentialRequirement = "api.data.gov key (`SAM_GOV_API_KEY`): 10 req/day public, 1,000 req/day registered entity.",
            notes = "Verifies federal UEI, CAGE code, active registration, and exclusions (/v4/exclusions).",
        ),
        OfficialChannelDescriptor(
            id = "FINCEN_BOI_INFO",
            name = "FinCEN BOI E-Filing System",
            jurisdiction = "US-FED",
            accessMode = OfficialChannelAccessMode.DOMESTIC_EXEMPT,
            protocol = "Federal E-Filing Portal (Foreign Entities Only)",
            endpointOrSpec = "https://boiefiling.fincen.gov",
            portalUrl = "https://boiefiling.fincen.gov",
            credentialRequirement = "Not required for domestic U.S. companies under Aug 14, 2026 final rule.",
            notes = "FinCEN final rule (Aug 11, 2026) permanently exempted U.S.-formed companies from BOI reporting; applies only to qualifying foreign reporting companies.",
        ),
    )

    fun buildRequest(channel: LiveChannelType, rawQuery: String): Pair<String, Map<String, String>> {
        val cleaned = rawQuery.trim()
        return when (channel) {
            LiveChannelType.GLEIF_LEI -> {
                val query = cleaned.ifBlank { channel.sampleQuery }
                val url = if (Regex("^[A-Za-z0-9]{20}$").matches(query)) {
                    "${channel.baseEndpoint}/${query.uppercase(Locale.US)}"
                } else {
                    val encoded = URLEncoder.encode(query, "UTF-8")
                    "${channel.baseEndpoint}?filter[entity.legalName]=$encoded&page[size]=5"
                }
                url to mapOf("Accept" to "application/vnd.api+json")
            }

            LiveChannelType.SEC_EDGAR -> {
                val digitsOnly = cleaned.filter { it.isDigit() }
                val cikPadded = (digitsOnly.ifBlank { channel.sampleQuery }).takeLast(10).padStart(10, '0')
                "${channel.baseEndpoint}/CIK$cikPadded.json" to mapOf(
                    "User-Agent" to SEC_USER_AGENT,
                    "Accept" to "application/json",
                )
            }

            LiveChannelType.CO_SOS_ENTITIES -> {
                val query = cleaned.ifBlank { channel.sampleQuery }
                    .uppercase(Locale.US)
                    .replace("'", "''")
                val where = URLEncoder.encode("upper(entityname) like '%$query%'", "UTF-8")
                "${channel.baseEndpoint}?\$where=$where&\$limit=8" to mapOf("Accept" to "application/json")
            }

            LiveChannelType.CO_SOS_UCC -> {
                val safeId = cleaned.uppercase(Locale.US).replace("'", "''")
                val url = if (safeId.isBlank()) {
                    "${channel.baseEndpoint}?\$limit=8&\$order=filingdate%20DESC"
                } else {
                    val where = URLEncoder.encode("fileid='$safeId'", "UTF-8")
                    "${channel.baseEndpoint}?\$where=$where&\$limit=8"
                }
                url to mapOf("Accept" to "application/json")
            }
        }
    }

    suspend fun executeLiveLookup(
        channel: LiveChannelType,
        rawQuery: String,
        transport: UccHttpTransport = OkHttpUccHttpTransport(),
    ): LiveChannelLookupResult {
        val (url, headers) = buildRequest(channel, rawQuery)
        val timestamp = nowUtcIso()

        if (!url.startsWith("https://")) {
            return LiveChannelLookupResult(
                success = false,
                channel = channel,
                requestUrl = url,
                httpStatusCode = 0,
                checkedAtUtc = timestamp,
                summary = "Blocked non-HTTPS endpoint.",
                errorMessage = "Refused insecure transport URL.",
            )
        }

        val response = try {
            transport.get(url, headers)
        } catch (t: Throwable) {
            return LiveChannelLookupResult(
                success = false,
                channel = channel,
                requestUrl = url,
                httpStatusCode = 0,
                checkedAtUtc = timestamp,
                summary = "Network request failed (${channel.label}).",
                errorMessage = t.message ?: t::class.java.simpleName,
            )
        }

        if (response.statusCode !in 200..299) {
            val detail = response.body.take(180).replace("\n", " ").ifBlank { "No body returned" }
            return LiveChannelLookupResult(
                success = false,
                channel = channel,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "HTTP ${response.statusCode} from ${channel.label}.",
                errorMessage = detail,
            )
        }

        return try {
            val records = when (channel) {
                LiveChannelType.GLEIF_LEI -> parseGleifResponse(response.body)
                LiveChannelType.SEC_EDGAR -> parseSecEdgarResponse(response.body)
                LiveChannelType.CO_SOS_ENTITIES -> parseColoradoEntitiesResponse(response.body)
                LiveChannelType.CO_SOS_UCC -> parseColoradoUccResponse(response.body)
            }
            LiveChannelLookupResult(
                success = true,
                channel = channel,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                records = records,
                summary = "Live HTTP ${response.statusCode} · ${records.size} record(s) returned from ${channel.label}.",
            )
        } catch (t: Throwable) {
            LiveChannelLookupResult(
                success = false,
                channel = channel,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "Response parse error from ${channel.label}.",
                errorMessage = t.message ?: "Unexpected JSON payload",
            )
        }
    }

    private fun parseGleifResponse(body: String): List<ChannelEntityRecord> {
        val root = JSONObject(body)
        val dataNode = root.opt("data") ?: return emptyList()
        val items = when (dataNode) {
            is JSONArray -> (0 until dataNode.length()).mapNotNull { dataNode.optJSONObject(it) }
            is JSONObject -> listOf(dataNode)
            else -> emptyList()
        }
        return items.map { item ->
            val lei = item.optString("id", "Unknown LEI")
            val attrs = item.optJSONObject("attributes") ?: JSONObject()
            val entity = attrs.optJSONObject("entity") ?: JSONObject()
            val legalName = entity.optJSONObject("legalName")?.optString("name").orEmpty().ifBlank { "Unnamed Entity" }
            val entityStatus = entity.optString("status", "UNKNOWN")
            val jurisdiction = entity.optString("jurisdiction", "N/A")
            val regStatus = attrs.optJSONObject("registration")?.optString("status").orEmpty()
            val legalCity = entity.optJSONObject("legalAddress")?.optString("city").orEmpty()
            ChannelEntityRecord(
                title = legalName,
                identifier = "LEI: $lei",
                status = entityStatus,
                jurisdiction = jurisdiction,
                detail = listOfNotNull(
                    regStatus.takeIf { it.isNotBlank() }?.let { "Reg: $it" },
                    legalCity.takeIf { it.isNotBlank() }?.let { "City: $it" },
                ).joinToString(" · ").ifBlank { "GLEIF Verified Record" },
            )
        }
    }

    private fun parseSecEdgarResponse(body: String): List<ChannelEntityRecord> {
        val root = JSONObject(body)
        val name = root.optString("name", "").ifBlank { return emptyList() }
        val cik = root.optString("cik", "").padStart(10, '0')
        val entityType = root.optString("entityType", "Unknown")
        val stateInc = root.optString("stateOfIncorporation", "N/A").ifBlank { "N/A" }
        val sicDesc = root.optString("sicDescription", "N/A")
        val ein = root.optString("ein", "").ifBlank { "N/A" }
        val fiscalEnd = root.optString("fiscalYearEnd", "").ifBlank { "N/A" }
        val recentForms = root.optJSONObject("filings")
            ?.optJSONObject("recent")
            ?.optJSONArray("form")
            ?.length() ?: 0

        return listOf(
            ChannelEntityRecord(
                title = name,
                identifier = "CIK: $cik",
                status = entityType.uppercase(Locale.US),
                jurisdiction = "US-$stateInc",
                detail = "EIN: $ein · SIC: $sicDesc · FYE: $fiscalEnd · Recent filings: $recentForms",
            ),
        )
    }

    private fun parseColoradoEntitiesResponse(body: String): List<ChannelEntityRecord> {
        val arr = JSONArray(body)
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val name = obj.optString("entityname", "Unnamed Entity")
            val entityId = obj.optString("entityid", "N/A")
            val status = obj.optString("entitystatus", "UNKNOWN")
            val type = obj.optString("entitytype", "Entity")
            val formed = obj.optString("entityformdate", "").take(10)
            val city = obj.optString("principalcity", "")
            val state = obj.optString("principalstate", "CO")
            ChannelEntityRecord(
                title = name,
                identifier = "CO ID: $entityId",
                status = status,
                jurisdiction = "US-$state",
                detail = listOfNotNull(
                    type.takeIf { it.isNotBlank() },
                    formed.takeIf { it.isNotBlank() }?.let { "Formed: $it" },
                    city.takeIf { it.isNotBlank() }?.let { "$it, $state" },
                ).joinToString(" · "),
            )
        }
    }

    private fun parseColoradoUccResponse(body: String): List<ChannelEntityRecord> {
        val arr = JSONArray(body)
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val fileId = obj.optString("fileid", "Unknown ID")
            val action = obj.optString("actiontype", "UCC Filing")
            val txnType = obj.optString("transactiontype", "").ifBlank { "UCC" }
            val recordStatus = obj.optString("recordstatus", "RECORDED")
            val filingDate = obj.optString("filingdate", "").take(10)
            val lapseDate = obj.optString("lapsedate", "").take(10)
            ChannelEntityRecord(
                title = "$txnType · $action",
                identifier = "File ID: $fileId",
                status = recordStatus,
                jurisdiction = "US-CO",
                detail = listOfNotNull(
                    filingDate.takeIf { it.isNotBlank() }?.let { "Filed: $it" },
                    lapseDate.takeIf { it.isNotBlank() }?.let { "Lapses: $it" },
                ).joinToString(" · ").ifBlank { "Colorado SOS UCC Record" },
            )
        }
    }

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
