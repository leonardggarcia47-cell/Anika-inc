package com.example.ucc

import com.example.data.model.AnikaSeedData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class MasterChannelCategory(val label: String, val tag: String) {
    ALL("All", "owh_cat_all"),
    ANIKA_BRAND("Anika Brand", "owh_cat_brand"),
    BASE_ONCHAIN("Base L2", "owh_cat_base"),
    BUSINESS_UCC("Business & UCC", "owh_cat_ucc"),
    CONSTITUTION_FED("Constitution & Fed", "owh_cat_fed"),
    FEDERAL_DATA_APIS("Federal Data APIs", "owh_cat_data"),
}

enum class ChannelAuthBadge(val label: String) {
    ZERO_KEY_LIVE("ZERO-KEY API"),
    USER_AGENT_REQ("USER-AGENT"),
    API_KEY_REQ("API KEY REQ"),
    OFFICIAL_PORTAL("OFFICIAL PORTAL"),
    PUBLIC_SOCIAL("PUBLIC CHANNEL"),
}

enum class ProbeStatus(val label: String) {
    PASS("LIVE"),
    WARN("WARN"),
    ERROR("ERROR"),
    UNTESTED("IDLE"),
}

data class UnifiedConnectionChannel(
    val id: String,
    val name: String,
    val category: MasterChannelCategory,
    val authBadge: ChannelAuthBadge,
    val authorityOrOwner: String,
    val description: String,
    val portalUrl: String,
    val apiEndpointUrl: String? = null,
    val probeSupported: Boolean = false,
    val requiredHeaderNote: String? = null,
    val inAppRoute: String? = null,
)

data class ChannelProbeResult(
    val channelId: String,
    val channelName: String,
    val status: ProbeStatus,
    val httpStatusCode: Int,
    val latencyMs: Long,
    val preview: String,
    val checkedAtUtc: String,
    val endpointUrl: String,
)

data class WebsiteExportBundle(
    val indexHtml: String,
    val channelsJson: String,
    val sitemapXml: String,
    val robotsTxt: String,
    val htmlSha256: String,
    val generatedAtUtc: String,
)

data class HostingOptionSpec(
    val id: String,
    val provider: String,
    val costLabel: String,
    val steps: List<String>,
    val portalUrl: String,
)

object OfficialSiteAndConnectionHubEngine {

    const val SITE_DISPLAY_NAME = "Anika Incorporated — Official Website & Connection Channel"
    const val CANONICAL_PLACEHOLDER_DOMAIN = "https://anika-inc.github.io"
    const val INDEPENDENCE_DISCLAIMER =
        "Anika Incorporated is an independent private technology & creative publishing company. Official U.S. government, Federal Reserve, Treasury, eCFR, FDIC, CFPB, SEC, and state portals linked below are operated solely by their respective public authorities."

    const val GITHUB_REPO_URL = "https://github.com/leonardggarcia47-cell/Anika-inc"
    const val CONTACT_EMAIL = "leonardggarcia47@gmail.com"

    val masterChannels: List<UnifiedConnectionChannel> = listOf(
        // 1. Anika Brand & Creator
        UnifiedConnectionChannel(
            id = "anika_github",
            name = "Anika Inc Source & Pages Repository",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Anika Incorporated",
            description = "Public source code repository and GitHub Pages static website deployment host.",
            portalUrl = GITHUB_REPO_URL,
            inAppRoute = "self_publisher_portal",
        ),
        UnifiedConnectionChannel(
            id = "anika_basename",
            name = "Base Name Identity (leonardg.base.eth)",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Anika Incorporated / Base",
            description = "Primary verified Base identity profile for Leonard Joseph Garcia.",
            portalUrl = AnikaSeedData.BASE_NAME_PROFILE_URL,
            inAppRoute = "hub",
        ),
        UnifiedConnectionChannel(
            id = "anika_coinbase_profile",
            name = "Coinbase Wallet Public Profile",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Anika Incorporated / Coinbase",
            description = "Designated treasury and creator wallet profile link.",
            portalUrl = AnikaSeedData.COINBASE_WALLET_PROFILE_URL,
            inAppRoute = "browser_wallet",
        ),
        UnifiedConnectionChannel(
            id = "anika_instagram",
            name = "Instagram (@ANIKA_INC_)",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Anika Incorporated",
            description = "Official visual announcements, releases, and brand updates.",
            portalUrl = "https://www.instagram.com/ANIKA_INC_/",
            inAppRoute = "muse_social_command_center",
        ),
        UnifiedConnectionChannel(
            id = "anika_tiktok",
            name = "TikTok (@ANIKA_INC_)",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Anika Incorporated",
            description = "Short-form video demos, sound lab clips, and public releases.",
            portalUrl = "https://www.tiktok.com/@ANIKA_INC_",
            inAppRoute = "video_production_maker",
        ),
        UnifiedConnectionChannel(
            id = "anika_suno",
            name = "Suno Studio (@anikainc)",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Garcia Sounds / Anika Inc",
            description = "Primary music release and harmonic audio catalog channel.",
            portalUrl = "https://suno.com/@anikainc",
            inAppRoute = "sound_lab",
        ),
        UnifiedConnectionChannel(
            id = "anika_spotify",
            name = "Spotify Artist Catalog",
            category = MasterChannelCategory.ANIKA_BRAND,
            authBadge = ChannelAuthBadge.PUBLIC_SOCIAL,
            authorityOrOwner = "Garcia Sounds / Anika Inc",
            description = "Streaming discovery link for Anika Inc Revolution releases.",
            portalUrl = "https://open.spotify.com/search/Anika%20Inc%20Revolution",
            inAppRoute = "music_asset_registry",
        ),

        // 2. Base L2 & Onchain
        UnifiedConnectionChannel(
            id = "base_treasury_explorer",
            name = "BaseScan Treasury Address",
            category = MasterChannelCategory.BASE_ONCHAIN,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "BaseScan (Base Mainnet 8453)",
            description = "Public block explorer ledger for the designated Base L2 treasury address.",
            portalUrl = AnikaSeedData.VALIDATOR_BASESCAN_URL,
            inAppRoute = "live_mainnet_settlement_log",
        ),
        UnifiedConnectionChannel(
            id = "base_anika_token",
            name = "\$ANIKA Token Contract (BaseScan)",
            category = MasterChannelCategory.BASE_ONCHAIN,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "BaseScan (Base Mainnet 8453)",
            description = "Public smart contract explorer view for \$ANIKA ERC-20.",
            portalUrl = "https://basescan.org/address/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}",
            inAppRoute = "base_ip_token_analytics",
        ),
        UnifiedConnectionChannel(
            id = "base_ip_vault",
            name = "Anika IP Vault Contract (BaseScan)",
            category = MasterChannelCategory.BASE_ONCHAIN,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "BaseScan (Base Mainnet 8453)",
            description = "Public explorer reference for IP vault deeds and registrations.",
            portalUrl = "https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}",
            inAppRoute = "base_tokenization_contracts",
        ),
        UnifiedConnectionChannel(
            id = "base_mainnet_rpc",
            name = "Base Mainnet Public JSON-RPC",
            category = MasterChannelCategory.BASE_ONCHAIN,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Base / Coinbase",
            description = "Zero-key public Chain ID 8453 RPC endpoint (`eth_blockNumber`, gas, read calls).",
            portalUrl = "https://docs.base.org/docs/network-information/",
            apiEndpointUrl = "https://mainnet.base.org",
            probeSupported = false, // POST-only JSON-RPC
            inAppRoute = "gas_optimizer",
        ),

        // 3. Business & UCC Filings
        UnifiedConnectionChannel(
            id = "biz_gleif_lei",
            name = "GLEIF LEI Lookup API v1",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "GLEIF (Global Legal Entity Identifier Foundation)",
            description = "CC0 open API verifying global Legal Entity Identifiers used in SEC, CFTC, and OFR reporting.",
            portalUrl = "https://www.gleif.org/en/lei-data/gleif-lei-lookup-api",
            apiEndpointUrl = "https://api.gleif.org/api/v1/lei-records?filter[fulltext]=Apple%20Inc&page[size]=1",
            probeSupported = true,
            inAppRoute = "muse_business_v4",
        ),
        UnifiedConnectionChannel(
            id = "biz_sec_edgar",
            name = "SEC EDGAR Submissions API",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.USER_AGENT_REQ,
            authorityOrOwner = "U.S. Securities and Exchange Commission",
            description = "Official corporate filings JSON endpoint (10-K, 10-Q, 8-K). Requires descriptive User-Agent header.",
            portalUrl = "https://www.sec.gov/search-filings/edgar-application-programming-interfaces",
            apiEndpointUrl = "https://data.sec.gov/submissions/CIK0000320193.json",
            probeSupported = true,
            requiredHeaderNote = "User-Agent: ${OfficialChannelConnectorEngine.SEC_USER_AGENT}",
            inAppRoute = "muse_business_v4",
        ),
        UnifiedConnectionChannel(
            id = "biz_co_sos_entities",
            name = "Colorado SOS Business Entities API",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Colorado Secretary of State (Socrata)",
            description = "Zero-key public SODA dataset (`4ykn-tg5h`) for registered business entities.",
            portalUrl = "https://data.colorado.gov/Business/Business-Entities-in-Colorado/4ykn-tg5h",
            apiEndpointUrl = "https://data.colorado.gov/resource/4ykn-tg5h.json?\$limit=1",
            probeSupported = true,
            inAppRoute = "universal_connect_v5",
        ),
        UnifiedConnectionChannel(
            id = "biz_co_sos_ucc",
            name = "Colorado SOS UCC Filings API",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Colorado Secretary of State (Socrata)",
            description = "Zero-key public SODA dataset (`wffy-3uut`) for Uniform Commercial Code filings.",
            portalUrl = "https://data.colorado.gov/Business/Uniform-Commercial-Code-UCC-Filings/wffy-3uut",
            apiEndpointUrl = "https://data.colorado.gov/resource/wffy-3uut.json?\$limit=1",
            probeSupported = true,
            inAppRoute = "universal_connect_v5",
        ),
        UnifiedConnectionChannel(
            id = "biz_ca_sos",
            name = "California SOS bizfile Online & Dev Portal",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.API_KEY_REQ,
            authorityOrOwner = "California Secretary of State",
            description = "Official business entity & UCC XML portal (`calicodev.sos.ca.gov` requires subscription key).",
            portalUrl = "https://bizfileonline.sos.ca.gov",
            inAppRoute = "universal_connect_v5",
        ),
        UnifiedConnectionChannel(
            id = "biz_uspto",
            name = "USPTO Trademark & Patent Portal",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. Patent and Trademark Office",
            description = "Official federal IP search, filing, and Open Data Portal.",
            portalUrl = "https://www.uspto.gov",
            inAppRoute = "master_ip_catalog",
        ),

        // 4. Constitution & Federal Reserve Oversight
        UnifiedConnectionChannel(
            id = "fed_treasury_tga",
            name = "U.S. Treasury Operating Cash (TGA at Fed)",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "U.S. Department of the Treasury — Fiscal Data",
            description = "Daily Treasury Statement API tracking the Treasury General Account (FRA § 15, 12 U.S.C. § 391).",
            portalUrl = "https://fiscaldata.treasury.gov/datasets/daily-treasury-statement/",
            apiEndpointUrl = TreasuryFiscalEndpoint.TGA_OPERATING_CASH.endpointUrl,
            probeSupported = true,
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_treasury_debt",
            name = "U.S. Treasury Debt to the Penny API",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "U.S. Department of the Treasury — Fiscal Data",
            description = "Daily public debt transparency dataset (U.S. Const. Art. I, § 8, cl. 2).",
            portalUrl = "https://fiscaldata.treasury.gov/datasets/debt-to-the-penny/",
            apiEndpointUrl = TreasuryFiscalEndpoint.DEBT_TO_PENNY.endpointUrl,
            probeSupported = true,
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_fred_h41",
            name = "FRED H.4.1 Weekly Balance Sheet CSV",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Federal Reserve Bank of St. Louis (FRED)",
            description = "Zero-key CSV feed for Total Assets (`WALCL`), Currency (`WCURCIR`), Unemployment (`UNRATE`), and `FEDFUNDS`.",
            portalUrl = "https://fred.stlouisfed.org/release?rid=20",
            apiEndpointUrl = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=WALCL,WCURCIR,UNRATE,FEDFUNDS&cosd=2026-10-01",
            probeSupported = true,
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_board_rss",
            name = "Federal Reserve Monetary Policy RSS",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Board of Governors of the Federal Reserve System",
            description = "Official FOMC statements & monetary policy releases (12 U.S.C. § 225b oversight).",
            portalUrl = "https://www.federalreserve.gov/feeds/feeds.htm",
            apiEndpointUrl = "https://www.federalreserve.gov/feeds/press_monetary.xml",
            probeSupported = true,
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_register_api",
            name = "Federal Register v1 API (APA § 553)",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "National Archives / Office of the Federal Register",
            description = "Zero-key public rulemaking API tracking Federal Reserve proposed & final rules for public comment.",
            portalUrl = "https://www.federalregister.gov/reader-aids/developer-resources",
            apiEndpointUrl = "https://www.federalregister.gov/api/v1/documents.json?per_page=3&conditions[agencies][]=federal-reserve-system",
            probeSupported = true,
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_gao_oversight",
            name = "U.S. GAO Banking & Fed Oversight",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. Government Accountability Office",
            description = "Official congressional audit portal under 31 U.S.C. § 714.",
            portalUrl = "https://www.gao.gov/topics/banking-and-financial-markets",
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_congress_banking",
            name = "U.S. Senate Banking & House Financial Services",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. Congress (Article I Oversight)",
            description = "Primary committees conducting semi-annual Federal Reserve testimony (12 U.S.C. § 225b).",
            portalUrl = "https://www.banking.senate.gov",
            inAppRoute = "constitutional_audit_log",
        ),
        UnifiedConnectionChannel(
            id = "fed_foia_board",
            name = "Federal Reserve Board FOIA Portal",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "Board of Governors FOIA Office",
            description = "Official public record request intake under 5 U.S.C. § 552.",
            portalUrl = "https://www.federalreserve.gov/foia/request.htm",
            inAppRoute = "muse_business_v4",
        ),
        UnifiedConnectionChannel(
            id = "fed_regulations_gov",
            name = "Regulations.gov Public Comment Docket",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. General Services Administration",
            description = "Official federal notice-and-comment submission portal (5 U.S.C. § 553).",
            portalUrl = "https://www.regulations.gov",
            inAppRoute = "muse_business_v4",
        ),
        UnifiedConnectionChannel(
            id = "fed_congress_api",
            name = "Congress.gov API v3",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.API_KEY_REQ,
            authorityOrOwner = "Library of Congress / api.data.gov",
            description = "Bills, laws, and actions feed (free api.data.gov key required, 5,000 req/hr).",
            portalUrl = "https://api.congress.gov/",
        ),

        // 5. NEW Federal Transparency & Regulatory Data APIs (Zero-Key)
        UnifiedConnectionChannel(
            id = "api_ecfr_titles",
            name = "eCFR API — Code of Federal Regulations",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Office of the Federal Register (GPO)",
            description = "Continuously updated Title 12 (Banks & Banking, Reg. J/CC/Z) versioner metadata JSON API.",
            portalUrl = "https://www.ecfr.gov/current/title-12",
            apiEndpointUrl = "https://www.ecfr.gov/api/versioner/v1/titles.json",
            probeSupported = true,
        ),
        UnifiedConnectionChannel(
            id = "api_fdic_bankfind",
            name = "FDIC BankFind Institutions API",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Federal Deposit Insurance Corporation",
            description = "Zero-key REST API returning active FDIC-insured banks, assets, locations, and certifications.",
            portalUrl = "https://banks.data.fdic.gov/bankfind-suite/",
            apiEndpointUrl = "https://banks.data.fdic.gov/api/institutions?filters=ACTIVE:1&fields=CERT,NAME,CITY,STALP,ASSET&sort_by=ASSET&sort_order=DESC&limit=3&format=json",
            probeSupported = true,
        ),
        UnifiedConnectionChannel(
            id = "api_usaspending_agencies",
            name = "USAspending.gov Federal Agencies API",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "U.S. Department of the Treasury (DATA Act)",
            description = "Zero-key public spending API exposing toptier federal agency budgets, obligations, and outlays.",
            portalUrl = "https://api.usaspending.gov",
            apiEndpointUrl = "https://api.usaspending.gov/api/v2/references/toptier_agencies/",
            probeSupported = true,
        ),
        UnifiedConnectionChannel(
            id = "api_cfpb_complaints",
            name = "CFPB Consumer Complaint Database API",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Consumer Financial Protection Bureau",
            description = "Open public API for financial product and service complaints routed to companies for response.",
            portalUrl = "https://www.consumerfinance.gov/data-research/consumer-complaints/",
            apiEndpointUrl = "https://www.consumerfinance.gov/data-research/consumer-complaints/search/api/v1/?size=3&sort=created_date_desc",
            probeSupported = true,
        ),
        UnifiedConnectionChannel(
            id = "portal_data_gov",
            name = "Data.gov Federal Open Data Catalog",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. General Services Administration",
            description = "Central CKAN open-government catalog indexing federal, state, and local datasets.",
            portalUrl = "https://data.gov",
        ),
        UnifiedConnectionChannel(
            id = "portal_usa_gov",
            name = "USA.gov Official Agency Directory",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. General Services Administration",
            description = "Official directory pointing to every verified U.S. federal service and agency.",
            portalUrl = "https://www.usa.gov/agency-index",
        ),
        // 6. Federal & State Courts, Statutes & Practitioner Connections
        UnifiedConnectionChannel(
            id = "api_courtlistener_courts",
            name = "CourtListener / Free Law Project v4 API",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.ZERO_KEY_LIVE,
            authorityOrOwner = "Free Law Project (Federal & State Appellate Opinions)",
            description = "Public REST v4 endpoint for federal/state judicial opinions, dockets, RECAP filings, and court metadata.",
            portalUrl = "https://www.courtlistener.com",
            apiEndpointUrl = LawyerToolsAndConnectionsEngine.COURTLISTENER_COURTS_PROBE_URL,
            probeSupported = true,
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_uscourts_finder",
            name = "U.S. Courts Official Court Locator",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "Administrative Office of the U.S. Courts",
            description = "Official directory for federal district, appellate, and bankruptcy courts plus federal rules (FRCP/FRAP).",
            portalUrl = "https://www.uscourts.gov/court-locator",
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_pacer_pcl",
            name = "PACER Case Locator (Federal Dockets)",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "Administrative Office of the U.S. Courts",
            description = "Official nationwide federal court docket and electronic case filing index.",
            portalUrl = "https://pcl.uscourts.gov",
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_scotus",
            name = "Supreme Court of the United States Docket",
            category = MasterChannelCategory.CONSTITUTION_FED,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "Supreme Court of the United States",
            description = "Official SCOTUS docket, slip opinions, cert petitions, and oral argument transcripts.",
            portalUrl = "https://www.supremecourt.gov",
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_wa_courts",
            name = "Washington State Courts & WSBA Directory",
            category = MasterChannelCategory.BUSINESS_UCC,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "WA Administrative Office of the Courts / WSBA",
            description = "Washington state court case search, RCW/WAC statutes, and WSBA licensed attorney verification.",
            portalUrl = "https://www.courts.wa.gov",
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_govinfo_gpo",
            name = "GovInfo U.S. Code, Statutes & Bills",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. Government Publishing Office",
            description = "Authenticated official repository for the United States Code, Statutes at Large, and congressional bills.",
            portalUrl = "https://www.govinfo.gov",
            inAppRoute = "lawyer_tools_connections",
        ),
        UnifiedConnectionChannel(
            id = "portal_foia_gov",
            name = "FOIA.gov Central Federal Portal",
            category = MasterChannelCategory.FEDERAL_DATA_APIS,
            authBadge = ChannelAuthBadge.OFFICIAL_PORTAL,
            authorityOrOwner = "U.S. Department of Justice (OIP)",
            description = "Centralized portal for submitting and tracking Freedom of Information Act requests across agencies.",
            portalUrl = "https://www.foia.gov",
            inAppRoute = "lawyer_tools_connections",
        ),
    )

    val hostingOptions: List<HostingOptionSpec> = listOf(
        HostingOptionSpec(
            id = "github_pages",
            provider = "GitHub Pages (Recommended)",
            costLabel = "Free · HTTPS Included",
            steps = listOf(
                "Commit `public/website/index.html`, `channels.json`, `sitemap.xml`, and `robots.txt` to GitHub.",
                "Open repository Settings → Pages → Source: Deploy from branch (or GitHub Actions).",
                "Select `/public/website` (or move to `/docs`) and save to publish live with automatic TLS.",
            ),
            portalUrl = "$GITHUB_REPO_URL/settings/pages",
        ),
        HostingOptionSpec(
            id = "cloudflare_pages",
            provider = "Cloudflare Pages",
            costLabel = "Free · Global CDN + Custom Domain",
            steps = listOf(
                "Connect `leonardggarcia47-cell/Anika-inc` inside Cloudflare Dashboard → Workers & Pages.",
                "Set Build output directory to `public/website` with no build command required.",
                "Attach your custom domain (e.g. `anikainc.com`) with automatic DNS & SSL.",
            ),
            portalUrl = "https://pages.cloudflare.com",
        ),
        HostingOptionSpec(
            id = "firebase_hosting",
            provider = "Firebase Hosting",
            costLabel = "Free Spark Tier · Fast CDN",
            steps = listOf(
                "Add `\"hosting\": { \"public\": \"public/website\" }` to `firebase.json`.",
                "Run `firebase deploy --only hosting` from a machine with Firebase CLI signed in.",
                "Verify live URL and optionally link a custom domain in Firebase Console.",
            ),
            portalUrl = "https://firebase.google.com/docs/hosting",
        ),
    )

    fun filterChannels(
        category: MasterChannelCategory,
        query: String,
    ): List<UnifiedConnectionChannel> {
        val needle = query.trim().lowercase(Locale.US)
        return masterChannels.filter { ch ->
            val catOk = category == MasterChannelCategory.ALL || ch.category == category
            val textOk = needle.isBlank() ||
                ch.name.lowercase(Locale.US).contains(needle) ||
                ch.description.lowercase(Locale.US).contains(needle) ||
                ch.authorityOrOwner.lowercase(Locale.US).contains(needle) ||
                ch.portalUrl.lowercase(Locale.US).contains(needle)
            catOk && textOk
        }
    }

    fun probeableChannels(): List<UnifiedConnectionChannel> =
        masterChannels.filter { it.probeSupported && !it.apiEndpointUrl.isNullOrBlank() }

    suspend fun probeChannel(
        channel: UnifiedConnectionChannel,
        transport: UccHttpTransport,
    ): ChannelProbeResult {
        val url = channel.apiEndpointUrl
        if (url.isNullOrBlank()) {
            return ChannelProbeResult(
                channelId = channel.id,
                channelName = channel.name,
                status = ProbeStatus.WARN,
                httpStatusCode = 0,
                latencyMs = 0L,
                preview = "No direct GET endpoint configured.",
                checkedAtUtc = nowUtcIso(),
                endpointUrl = channel.portalUrl,
            )
        }
        val headers = buildMap {
            put("Accept", "application/json, application/xml, text/csv, */*")
            if (channel.authBadge == ChannelAuthBadge.USER_AGENT_REQ) {
                put("User-Agent", OfficialChannelConnectorEngine.SEC_USER_AGENT)
            } else {
                put("User-Agent", "AnikaIncConnectionHub/1.0")
            }
        }
        val startMs = System.currentTimeMillis()
        val resp = runCatching { transport.get(url, headers) }
            .getOrElse { err ->
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                return ChannelProbeResult(
                    channelId = channel.id,
                    channelName = channel.name,
                    status = ProbeStatus.ERROR,
                    httpStatusCode = 0,
                    latencyMs = latency,
                    preview = "Network error: ${err.message ?: err.javaClass.simpleName}",
                    checkedAtUtc = nowUtcIso(),
                    endpointUrl = url,
                )
            }
        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
        if (resp.statusCode !in 200..299) {
            return ChannelProbeResult(
                channelId = channel.id,
                channelName = channel.name,
                status = ProbeStatus.ERROR,
                httpStatusCode = resp.statusCode,
                latencyMs = latency,
                preview = "Upstream returned HTTP ${resp.statusCode}.",
                checkedAtUtc = nowUtcIso(),
                endpointUrl = url,
            )
        }
        val preview = parsePreviewForChannel(channel.id, resp.body)
        return ChannelProbeResult(
            channelId = channel.id,
            channelName = channel.name,
            status = ProbeStatus.PASS,
            httpStatusCode = resp.statusCode,
            latencyMs = latency,
            preview = preview,
            checkedAtUtc = nowUtcIso(),
            endpointUrl = url,
        )
    }

    internal fun parsePreviewForChannel(channelId: String, body: String): String {
        return runCatching {
            when (channelId) {
                "api_ecfr_titles" -> {
                    val titles = JSONObject(body).optJSONArray("titles") ?: JSONArray()
                    val t12 = (0 until titles.length())
                        .mapNotNull { titles.optJSONObject(it) }
                        .firstOrNull { it.optInt("number") == 12 }
                    val upToDate = t12?.optString("up_to_date_as_of").orEmpty()
                    "eCFR ${titles.length()} titles · Title 12 updated ${upToDate.ifBlank { "active" }}"
                }
                "api_fdic_bankfind" -> {
                    val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val top = data.optJSONObject(0)?.optJSONObject("data")
                    val name = top?.optString("NAME").orEmpty()
                    val state = top?.optString("STALP").orEmpty()
                    "FDIC active feed · ${data.length()} sample rows (top: ${name.ifBlank { "OK" }} ${state})"
                }
                "api_usaspending_agencies" -> {
                    val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
                    val fy = results.optJSONObject(0)?.optString("active_fy").orEmpty()
                    "USAspending ${results.length()} toptier agencies · FY${fy.ifBlank { "?" }}"
                }
                "api_cfpb_complaints" -> {
                    val hits = JSONObject(body).optJSONObject("hits")
                    val totalObj = hits?.opt("total")
                    val total = when (totalObj) {
                        is JSONObject -> totalObj.optLong("value", 0L)
                        is Number -> totalObj.toLong()
                        else -> 0L
                    }
                    "CFPB public database reachable · $total indexed records"
                }
                "fed_treasury_tga" -> {
                    val rows = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val first = rows.optJSONObject(0)
                    "TGA record ${first?.optString("record_date").orEmpty()} · close \$${first?.optString("close_today_bal").orEmpty()}M"
                }
                "fed_treasury_debt" -> {
                    val rows = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val first = rows.optJSONObject(0)
                    "Debt record ${first?.optString("record_date").orEmpty()} · \$${first?.optString("tot_pub_debt_out_amt").orEmpty()}"
                }
                "fed_fred_h41" -> {
                    val lines = body.lines().filter { it.isNotBlank() }
                    val last = lines.lastOrNull().orEmpty()
                    "FRED CSV ${lines.size - 1} obs · latest: ${last.take(64)}"
                }
                "fed_board_rss" -> {
                    val items = body.split("<item>").size - 1
                    "Fed RSS reachable · $items items in feed"
                }
                "fed_register_api" -> {
                    val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
                    val title = arr.optJSONObject(0)?.optString("title").orEmpty().take(54)
                    "Federal Register ${arr.length()} recent docs · ${title.ifBlank { "OK" }}"
                }
                "biz_gleif_lei" -> {
                    val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val name = arr.optJSONObject(0)?.optJSONObject("attributes")?.optJSONObject("entity")?.optJSONObject("legalName")?.optString("name").orEmpty()
                    "GLEIF active · ${name.ifBlank { "${arr.length()} record(s)" }}"
                }
                "biz_sec_edgar" -> {
                    val obj = JSONObject(body)
                    "SEC EDGAR active · ${obj.optString("name")} (CIK ${obj.optString("cik")})"
                }
                "biz_co_sos_entities", "biz_co_sos_ucc" -> {
                    val arr = JSONArray(body)
                    "Colorado SODA live · ${arr.length()} record(s) returned"
                }
                "api_courtlistener_courts" -> {
                    val root = JSONObject(body)
                    val count = root.optInt("count", root.optJSONArray("results")?.length() ?: 0)
                    "CourtListener v4 live · $count indexed court(s)"
                }
                else -> "Reachable (${body.length} bytes)"
            }
        }.getOrElse {
            "HTTP 200 received (${body.length} bytes)"
        }
    }

    fun buildChannelsJson(
        generatedAtUtc: String = nowUtcIso(),
        baseUrl: String = CANONICAL_PLACEHOLDER_DOMAIN,
    ): String {
        val root = JSONObject()
        root.put("siteName", SITE_DISPLAY_NAME)
        root.put("canonicalUrl", baseUrl)
        root.put("generatedAtUtc", generatedAtUtc)
        root.put("disclaimer", INDEPENDENCE_DISCLAIMER)
        root.put("contactEmail", CONTACT_EMAIL)
        root.put("repository", GITHUB_REPO_URL)
        root.put("baseChainId", 8453)
        root.put("baseTreasuryAddress", AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
        root.put("anikaTokenAddress", AnikaSeedData.ANIKA_TOKEN_ADDRESS)
        val arr = JSONArray()
        masterChannels.forEach { ch ->
            arr.put(
                JSONObject().apply {
                    put("id", ch.id)
                    put("name", ch.name)
                    put("category", ch.category.name)
                    put("categoryLabel", ch.category.label)
                    put("authMode", ch.authBadge.name)
                    put("authorityOrOwner", ch.authorityOrOwner)
                    put("description", ch.description)
                    put("portalUrl", ch.portalUrl)
                    if (!ch.apiEndpointUrl.isNullOrBlank()) put("apiEndpointUrl", ch.apiEndpointUrl)
                    if (!ch.requiredHeaderNote.isNullOrBlank()) put("requiredHeaderNote", ch.requiredHeaderNote)
                },
            )
        }
        root.put("channels", arr)
        return root.toString(2)
    }

    fun buildSitemapXml(
        baseUrl: String = CANONICAL_PLACEHOLDER_DOMAIN,
        dateIso: String = todayUtcDate(),
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        return """
<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url>
    <loc>$cleanBase/</loc>
    <lastmod>$dateIso</lastmod>
    <changefreq>weekly</changefreq>
    <priority>1.0</priority>
  </url>
  <url>
    <loc>$cleanBase/channels.json</loc>
    <lastmod>$dateIso</lastmod>
    <changefreq>weekly</changefreq>
    <priority>0.8</priority>
  </url>
</urlset>
        """.trimIndent()
    }

    fun buildRobotsTxt(baseUrl: String = CANONICAL_PLACEHOLDER_DOMAIN): String {
        val cleanBase = baseUrl.trimEnd('/')
        return """
User-agent: *
Allow: /

Sitemap: $cleanBase/sitemap.xml
        """.trimIndent()
    }

    fun buildUnifiedOfficialWebsiteHtml(
        probeResults: Map<String, ChannelProbeResult> = emptyMap(),
        generatedAtUtc: String = nowUtcIso(),
        operatorName: String = "Leonard Joseph Garcia",
        ensName: String = "leonardg.base.eth",
        walletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    ): WebsiteExportBundle {
        val zeroKeyCount = probeableChannels().size
        val livePassCount = probeResults.values.count { it.status == ProbeStatus.PASS }
        val categorySections = MasterChannelCategory.entries
            .filter { it != MasterChannelCategory.ALL }
            .joinToString("\n") { cat ->
                val cards = masterChannels.filter { it.category == cat }.joinToString("\n") { ch ->
                    val probe = probeResults[ch.id]
                    val probeTag = when (probe?.status) {
                        ProbeStatus.PASS -> "<span class=\"pill pill-live\">LIVE · HTTP ${probe.httpStatusCode} · ${probe.latencyMs}ms</span>"
                        ProbeStatus.WARN -> "<span class=\"pill pill-warn\">WARN · ${escapeHtml(probe.preview)}</span>"
                        ProbeStatus.ERROR -> "<span class=\"pill pill-err\">ERROR · HTTP ${probe.httpStatusCode}</span>"
                        else -> ""
                    }
                    val apiRow = if (!ch.apiEndpointUrl.isNullOrBlank()) {
                        "<div class=\"endpoint\">API: <code>${escapeHtml(ch.apiEndpointUrl)}</code></div>"
                    } else ""
                    val previewRow = if (probe != null && probe.preview.isNotBlank()) {
                        "<div class=\"meta-preview\">${escapeHtml(probe.preview)}</div>"
                    } else ""
                    """
                    <article class="card">
                      <div class="card-top">
                        <strong>${escapeHtml(ch.name)}</strong>
                        <span class="pill">${escapeHtml(ch.authBadge.label)}</span>
                      </div>
                      <div class="meta">${escapeHtml(ch.authorityOrOwner)}</div>
                      <p>${escapeHtml(ch.description)}</p>
                      $apiRow
                      $probeTag
                      $previewRow
                      <div class="card-actions">
                        <a class="link-btn" href="${escapeHtml(ch.portalUrl)}" target="_blank" rel="noopener noreferrer">Open Official Channel &rarr;</a>
                      </div>
                    </article>
                    """.trimIndent()
                }
                """
                <section class="group">
                  <div class="group-hdr">
                    <h3>${escapeHtml(cat.label)}</h3>
                    <span class="count">${masterChannels.count { it.category == cat }} channels</span>
                  </div>
                  <div class="grid">$cards</div>
                </section>
                """.trimIndent()
            }

        val probeTableRows = probeableChannels().joinToString("\n") { ch ->
            val p = probeResults[ch.id]
            val badgeClass = when (p?.status) {
                ProbeStatus.PASS -> "pill pill-live"
                ProbeStatus.WARN -> "pill pill-warn"
                ProbeStatus.ERROR -> "pill pill-err"
                else -> "pill"
            }
            val statusText = p?.let { "${it.status.label} (${it.httpStatusCode})" } ?: "NOT PROBED"
            val latencyText = p?.let { "${it.latencyMs} ms" } ?: "—"
            val detail = p?.preview ?: "Zero-key public endpoint ready for live verification."
            """
            <tr>
              <td><strong>${escapeHtml(ch.name)}</strong><br/><span class="meta">${escapeHtml(ch.authorityOrOwner)}</span></td>
              <td><span class="$badgeClass">${escapeHtml(statusText)}</span></td>
              <td class="mono">$latencyText</td>
              <td>${escapeHtml(detail)}</td>
            </tr>
            """.trimIndent()
        }

        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Anika Incorporated — Official Website &amp; Connection Channel</title>
<meta name="description" content="Official Anika Incorporated hub linking Base Mainnet contracts, creator channels, business/UCC registries, Constitutional &amp; Federal Reserve Act oversight portals, and zero-key U.S. public data APIs." />
<style>
  :root {
    --bg: #070b12;
    --surface: #0f1622;
    --surface-2: #161f30;
    --border: #263449;
    --cyan: #38bdf8;
    --emerald: #10b981;
    --amber: #f59e0b;
    --red: #f87171;
    --text: #eef4ff;
    --muted: #9eb0c9;
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: radial-gradient(circle at top right, rgba(56,189,248,0.14), transparent 36%), var(--bg);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
    line-height: 1.55;
    padding: 16px;
  }
  .wrap { max-width: 1080px; margin: 0 auto; }
  .topbar {
    display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px;
    padding: 14px 18px; background: var(--surface); border: 1px solid var(--border); border-radius: 14px;
    margin-bottom: 14px;
  }
  .brand { font-weight: 800; letter-spacing: 0.06em; font-size: 15px; color: #fff; }
  .brand-sub { font-size: 12px; color: var(--cyan); }
  .disclaimer {
    background: rgba(245,158,11,0.1); border: 1px solid rgba(245,158,11,0.45);
    border-radius: 12px; padding: 12px 14px; font-size: 12px; color: #fde68a; margin-bottom: 14px;
  }
  /* Zero-JS CSS radio tab switching for safe WebView & static CDN compatibility */
  .tab-radio { display: none; }
  .tab-nav { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
  .tab-lbl {
    padding: 9px 15px; border-radius: 10px; border: 1px solid var(--border);
    background: var(--surface); color: var(--muted); font-size: 13px; font-weight: 700; cursor: pointer;
  }
  #t-home:checked ~ .tab-nav label[for="t-home"],
  #t-dir:checked ~ .tab-nav label[for="t-dir"],
  #t-live:checked ~ .tab-nav label[for="t-live"],
  #t-spec:checked ~ .tab-nav label[for="t-spec"] {
    background: var(--cyan); color: #05111d; border-color: var(--cyan);
  }
  .panel { display: none; }
  #t-home:checked ~ .p-home,
  #t-dir:checked ~ .p-dir,
  #t-live:checked ~ .p-live,
  #t-spec:checked ~ .p-spec { display: block; }
  .hero {
    background: linear-gradient(135deg, #0c1320, #132136);
    border: 1px solid rgba(56,189,248,0.45); border-radius: 16px; padding: 22px; margin-bottom: 16px;
  }
  .eyebrow { font-size: 11px; letter-spacing: 0.1em; text-transform: uppercase; color: var(--cyan); font-weight: 700; }
  h1 { font-size: 24px; margin: 8px 0; color: #fff; }
  h2 { font-size: 16px; margin-bottom: 10px; color: #fff; }
  h3 { font-size: 14px; color: var(--cyan); letter-spacing: 0.03em; }
  .metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 10px; margin: 16px 0; }
  .metric { background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 14px; }
  .m-label { font-size: 11px; color: var(--muted); text-transform: uppercase; letter-spacing: 0.05em; }
  .m-val { font-size: 20px; font-weight: 800; color: #fff; margin-top: 4px; }
  .group { margin: 18px 0; }
  .group-hdr { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
  .count { font-size: 12px; color: var(--muted); }
  .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 12px; }
  .card {
    background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 14px;
    display: flex; flex-direction: column; gap: 6px;
  }
  .card-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; }
  .meta { font-size: 11px; color: var(--muted); }
  .meta-preview { font-size: 11px; color: #6ee7b7; font-family: ui-monospace, Menlo, monospace; margin-top: 2px; }
  .endpoint { font-size: 11px; color: var(--cyan); word-break: break-all; }
  p { font-size: 13px; color: #d5e1f2; }
  .pill {
    display: inline-block; font-size: 10px; font-weight: 700; padding: 3px 7px; border-radius: 6px;
    background: rgba(148,163,184,0.16); color: #cbd5e1; border: 1px solid rgba(148,163,184,0.35); white-space: nowrap;
  }
  .pill-live { background: rgba(16,185,129,0.18); color: #6ee7b7; border-color: rgba(16,185,129,0.5); }
  .pill-warn { background: rgba(245,158,11,0.18); color: #fcd34d; border-color: rgba(245,158,11,0.5); }
  .pill-err { background: rgba(248,113,113,0.18); color: #fca5a5; border-color: rgba(248,113,113,0.5); }
  .card-actions { margin-top: auto; padding-top: 6px; }
  .link-btn {
    display: inline-block; font-size: 12px; font-weight: 700; color: var(--cyan); text-decoration: none;
    border: 1px solid rgba(56,189,248,0.45); padding: 6px 10px; border-radius: 8px;
  }
  .btn-row { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 14px; }
  .btn {
    display: inline-block; padding: 9px 14px; border-radius: 9px; text-decoration: none;
    font-size: 12px; font-weight: 700; background: var(--cyan); color: #06121f;
  }
  .btn-alt { background: transparent; color: var(--cyan); border: 1px solid var(--cyan); }
  .tbl-wrap { overflow-x: auto; background: var(--surface); border: 1px solid var(--border); border-radius: 12px; }
  table { width: 100%; border-collapse: collapse; font-size: 12px; }
  th, td { padding: 10px 12px; text-align: left; border-bottom: 1px solid var(--border); vertical-align: top; }
  th { background: var(--surface-2); color: var(--muted); font-size: 11px; text-transform: uppercase; letter-spacing: 0.05em; }
  .mono { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; word-break: break-all; }
  footer { margin-top: 22px; padding-top: 14px; border-top: 1px solid var(--border); font-size: 11px; color: var(--muted); text-align: center; }
</style>
</head>
<body>
<div class="wrap">
  <header class="topbar">
    <div>
      <div class="brand">ANIKA INCORPORATED</div>
      <div class="brand-sub">Official Website &amp; Unified Connection Channel</div>
    </div>
    <span class="pill pill-live">Snapshot: ${escapeHtml(generatedAtUtc)}</span>
  </header>

  <div class="disclaimer">
    ${escapeHtml(INDEPENDENCE_DISCLAIMER)}
  </div>

  <input class="tab-radio" type="radio" name="tabs" id="t-home" checked />
  <input class="tab-radio" type="radio" name="tabs" id="t-dir" />
  <input class="tab-radio" type="radio" name="tabs" id="t-live" />
  <input class="tab-radio" type="radio" name="tabs" id="t-spec" />

  <nav class="tab-nav">
    <label class="tab-lbl" for="t-home">Home</label>
    <label class="tab-lbl" for="t-dir">All Connections (${masterChannels.size})</label>
    <label class="tab-lbl" for="t-live">Live Public APIs ($zeroKeyCount)</label>
    <label class="tab-lbl" for="t-spec">Statutory &amp; Publishing Spec</label>
  </nav>

  <div class="panel p-home">
    <div class="hero">
      <div class="eyebrow">Independent Publisher &bull; Base Mainnet 8453 &bull; Civic Transparency</div>
      <h1>${escapeHtml(operatorName)} &mdash; Anika Incorporated</h1>
      <p>One verified official entry point connecting Anika Inc&apos;s public brand channels, Base Mainnet smart contracts, UCC &amp; corporate registries, Constitutional &amp; Federal Reserve Act oversight portals, and zero-key U.S. government open-data APIs.</p>
      <div class="btn-row">
        <a class="btn" href="${escapeHtml(AnikaSeedData.VALIDATOR_BASESCAN_URL)}" target="_blank" rel="noopener noreferrer">BaseScan Treasury</a>
        <a class="btn btn-alt" href="${escapeHtml(GITHUB_REPO_URL)}" target="_blank" rel="noopener noreferrer">Source Repository</a>
        <a class="btn btn-alt" href="mailto:${escapeHtml(CONTACT_EMAIL)}">Contact</a>
      </div>
    </div>

    <div class="metrics">
      <div class="metric">
        <div class="m-label">Total Verified Links</div>
        <div class="m-val">${masterChannels.size}</div>
      </div>
      <div class="metric">
        <div class="m-label">Zero-Key Live APIs</div>
        <div class="m-val">$zeroKeyCount</div>
      </div>
      <div class="metric">
        <div class="m-label">Verified Live in Snapshot</div>
        <div class="m-val">$livePassCount</div>
      </div>
      <div class="metric">
        <div class="m-label">Base Chain ID</div>
        <div class="m-val">8453</div>
      </div>
    </div>

    <div class="card">
      <h2>Verified Core Identifiers</h2>
      <p class="mono">Base Name: ${escapeHtml(ensName)}</p>
      <p class="mono">Treasury:  ${escapeHtml(walletAddress)}</p>
      <p class="mono">${"$"}ANIKA:    ${escapeHtml(AnikaSeedData.ANIKA_TOKEN_ADDRESS)}</p>
      <p class="mono">IP Vault:  ${escapeHtml(AnikaSeedData.IP_VAULT_ADDRESS)}</p>
      <p class="mono">Contact:   ${escapeHtml(CONTACT_EMAIL)}</p>
    </div>
  </div>

  <div class="panel p-dir">
    $categorySections
  </div>

  <div class="panel p-live">
    <h2>Zero-Key Public API &amp; Endpoint Status</h2>
    <p style="margin-bottom:12px;">Every row below connects directly to official public government or open-registry HTTPS endpoints without private API keys.</p>
    <div class="tbl-wrap">
      <table>
        <thead>
          <tr><th>Channel</th><th>Status</th><th>Latency</th><th>Verified Preview</th></tr>
        </thead>
        <tbody>
          $probeTableRows
        </tbody>
      </table>
    </div>
  </div>

  <div class="panel p-spec">
    <div class="group">
      <h2>Constitutional &amp; Statutory Oversight Anchors</h2>
      <div class="grid">
        <article class="card"><strong>U.S. Const. Art. I, &sect; 8</strong><p>Congressional borrowing power (cl. 2), coinage/value authority (cl. 5), and necessary &amp; proper lawmaking (cl. 18).</p></article>
        <article class="card"><strong>Federal Reserve Act</strong><p>12 U.S.C. &sect; 225a (dual mandate), &sect; 225b (Congressional reporting), &sect; 343 (&sect; 13(3) emergency lending), &sect; 391 (TGA fiscal agent), and &sect; 412 (note collateral).</p></article>
        <article class="card"><strong>GAO, FOIA &amp; APA</strong><p>31 U.S.C. &sect; 714 (GAO audit scope), 5 U.S.C. &sect; 552 (FOIA 20-business-day clock), and 5 U.S.C. &sect; 553 (Federal Register public comment).</p></article>
      </div>
    </div>
    <div class="group">
      <h2>Self-Hosted Deployment (Zero Server Cost)</h2>
      <div class="card">
        <p>This website is 100% static HTML5 + CSS3 (zero tracking cookies, zero external CDN dependencies, zero client JavaScript). Deploy directly from <code>public/website/</code> to GitHub Pages, Cloudflare Pages, or Firebase Hosting, paired with <code>channels.json</code>, <code>sitemap.xml</code>, and <code>robots.txt</code>.</p>
      </div>
    </div>
  </div>

  <footer>
    Anika Incorporated &middot; Static Official Site Snapshot &middot; Generated ${escapeHtml(generatedAtUtc)} &middot; Zero Tracking &middot; Zero External Scripts
  </footer>
</div>
</body>
</html>
        """.trimIndent()

        val digest = sha256Hex(html)
        return WebsiteExportBundle(
            indexHtml = html,
            channelsJson = buildChannelsJson(generatedAtUtc = generatedAtUtc),
            sitemapXml = buildSitemapXml(),
            robotsTxt = buildRobotsTxt(),
            htmlSha256 = digest,
            generatedAtUtc = generatedAtUtc,
        )
    }

    internal fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    internal fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun todayUtcDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}

class OfficialConnectionProbeRunner(
    private val transport: UccHttpTransport = OkHttpUccHttpTransport(),
) {
    private val _results = MutableStateFlow<Map<String, ChannelProbeResult>>(emptyMap())
    val results: StateFlow<Map<String, ChannelProbeResult>> = _results.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    suspend fun probeAll() {
        if (_isProbing.value) return
        _isProbing.value = true
        try {
            val targets = OfficialSiteAndConnectionHubEngine.probeableChannels()
            val updated = _results.value.toMutableMap()
            for (ch in targets) {
                val res = OfficialSiteAndConnectionHubEngine.probeChannel(ch, transport)
                updated[ch.id] = res
                _results.value = updated.toMap()
            }
        } finally {
            _isProbing.value = false
        }
    }

    suspend fun probeSingle(channel: UnifiedConnectionChannel) {
        val res = OfficialSiteAndConnectionHubEngine.probeChannel(channel, transport)
        _results.value = _results.value + (channel.id to res)
    }

    fun clear() {
        _results.value = emptyMap()
    }
}
