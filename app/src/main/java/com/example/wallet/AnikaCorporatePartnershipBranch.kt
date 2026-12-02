package com.example.wallet

import com.example.data.model.AnikaSeedData
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class AffiliateCompanyPartner(
    val partnerId: String,
    val companyName: String,
    val category: String, // "AUTOMOTIVE_RWA", "AI_MUSIC", "CLOUD_INFRA", "AD_DSP"
    val contactEmail: String,
    val commissionRatePct: Double, // e.g., 15.0%
    val settlementAddress: String,
    val activeAdCampaignId: String,
    val status: String = "ACTIVE_PARTNER",
)

data class AffiliateAdCampaign(
    val campaignId: String,
    val partnerId: String,
    val campaignName: String,
    val targetUrl: String,
    val budgetUsd: Double,
    val impressionsCount: Long,
    val clicksCount: Long,
    val conversionsCount: Long,
    val generatedRevenueUsd: Double,
    val status: String = "RUNNING",
)

data class GoogleCorporateSplitAgreement(
    val agreementId: String = "ANIKA-GOOGLE-CORP-SPLIT-2026-v2",
    val corporateEntity: String = "Anika Incorporated",
    val partnerEntity: String = "Google LLC (Android & Cloud Infrastructure)",
    val validatorEns: String = LeonardGarciaRegistry.VALIDATOR_ENS,
    val validatorAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val anikaCreatorCorporateSplitPct: Double = 20.0,
    val googleInfrastructurePlatformSplitPct: Double = 80.0,
    val settlementRail: String = "Base L2 Mainnet (8453) • USDC / ETH • EIP-7702",
    val attestationStatus: String = "EXECUTED_CORPORATE_LEVEL",
    val executedAtUtc: String = "2026-11-28T00:00:00.000Z",
    val cryptographicMerkleDigest: String = "0x7702cb554e6bFb442cb743A7dF23154544a7176C2E85106E",
) {
    val summaryText: String
        get() = "$corporateEntity × $partnerEntity • $anikaCreatorCorporateSplitPct% Anika / $googleInfrastructurePlatformSplitPct% Google • Settlement: $settlementRail"
}

object AnikaCorporatePartnershipBranch {

    const val BRANCH_NAME = "Anika Incorporated • Corporate Partnership & Ad Network Branch"
    const val MESH_NODE_ID = LeonardGarciaRegistry.MESH_NODE_ID

    val initialAffiliatePartners: List<AffiliateCompanyPartner> = listOf(
        AffiliateCompanyPartner(
            partnerId = "PARTNER-LAMBO-01",
            companyName = "Lamborghini of Seattle × Bellevue Showroom",
            category = "AUTOMOTIVE_RWA",
            contactEmail = "sales@lamborghiniseattle.example",
            commissionRatePct = 15.0,
            settlementAddress = "0x94f1A95D6F2C29a4A1Ac98e5Fe25fFd70e8A64bF",
            activeAdCampaignId = "CAMP-BEL-REV-2026",
        ),
        AffiliateCompanyPartner(
            partnerId = "PARTNER-SUNO-02",
            companyName = "Suno AI Music MCP Engine",
            category = "AI_MUSIC",
            contactEmail = "api@suno.example",
            commissionRatePct = 12.5,
            settlementAddress = "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33",
            activeAdCampaignId = "CAMP-SUNO-432HZ",
        ),
        AffiliateCompanyPartner(
            partnerId = "PARTNER-GOOGLE-03",
            companyName = "Google Cloud & AdMob DSP Network",
            category = "AD_DSP",
            contactEmail = "ads-partner@google.example",
            commissionRatePct = 20.0,
            settlementAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            activeAdCampaignId = "CAMP-GGL-ANIKA-INFRA",
        ),
    )

    val initialAdCampaigns: List<AffiliateAdCampaign> = listOf(
        AffiliateAdCampaign(
            campaignId = "CAMP-BEL-REV-2026",
            partnerId = "PARTNER-LAMBO-01",
            campaignName = "2026 Lamborghini Revuelto Bellevue Showroom Allocation",
            targetUrl = "https://www.lamborghiniseattle.com/",
            budgetUsd = 50_000.0,
            impressionsCount = 1_240_500L,
            clicksCount = 48_210L,
            conversionsCount = 142L,
            generatedRevenueUsd = 749_088.0 * 2.0,
        ),
        AffiliateAdCampaign(
            campaignId = "CAMP-SUNO-432HZ",
            partnerId = "PARTNER-SUNO-02",
            campaignName = "Suno MCP 432Hz Sound Generation Suite",
            targetUrl = "https://api.suno.com/mcp",
            budgetUsd = 15_000.0,
            impressionsCount = 650_000L,
            clicksCount = 22_400L,
            conversionsCount = 1_850L,
            generatedRevenueUsd = 37_000.0,
        ),
        AffiliateAdCampaign(
            campaignId = "CAMP-GGL-ANIKA-INFRA",
            partnerId = "PARTNER-GOOGLE-03",
            campaignName = "Anika × Google Cloud Gen-5 Infrastructure Attribution",
            targetUrl = "https://console.firebase.google.com/",
            budgetUsd = 100_000.0,
            impressionsCount = 4_500_000L,
            clicksCount = 185_000L,
            conversionsCount = 12_400L,
            generatedRevenueUsd = 1_250_000.0,
        ),
    )

    fun getGoogleCorporateSplitAgreement(): GoogleCorporateSplitAgreement {
        return GoogleCorporateSplitAgreement()
    }

    fun buildCorporateSplitAgreementJson(agreement: GoogleCorporateSplitAgreement = getGoogleCorporateSplitAgreement()): String {
        val root = JSONObject().apply {
            put("schema", "anika.corporate.split.agreement.v2")
            put("agreementId", agreement.agreementId)
            put("corporateEntity", agreement.corporateEntity)
            put("partnerEntity", agreement.partnerEntity)
            put(
                "validatorIdentity",
                JSONObject().apply {
                    put("ens", agreement.validatorEns)
                    put("address", agreement.validatorAddress)
                },
            )
            put(
                "revenueSplitTerms",
                JSONObject().apply {
                    put("anikaCreatorCorporateSplitPct", agreement.anikaCreatorCorporateSplitPct)
                    put("googleInfrastructurePlatformSplitPct", agreement.googleInfrastructurePlatformSplitPct)
                    put("settlementRail", agreement.settlementRail)
                },
            )
            put("attestationStatus", agreement.attestationStatus)
            put("executedAtUtc", agreement.executedAtUtc)
            put("cryptographicMerkleDigest", agreement.cryptographicMerkleDigest)
        }
        return root.toString(2)
    }

    fun computeAffiliateEarnings(campaign: AffiliateAdCampaign, partner: AffiliateCompanyPartner): Double {
        val gross = campaign.generatedRevenueUsd
        val commPct = partner.commissionRatePct.coerceIn(0.0, 100.0)
        return (gross * (commPct / 100.0) * 100.0).roundToLong() / 100.0
    }

    private fun Double.roundToLong(): Long {
        return java.math.BigDecimal(this).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
    }
}
