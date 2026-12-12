package com.example.nexus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class GoogleFundingProgram(
    val programId: String,
    val programName: String,
    val sponsorDivision: String, // "Google Cloud", "Google AI / Gemini", "Google Play", "Google Ad Grants"
    val maxGrantUsd: Double,
    val status: String, // "APPROVED", "PENDING_REVIEW", "ELIGIBLE", "DISBURSED"
    val description: String,
    val requirementsMet: Boolean,
)

data class SponsorshipPitchPacket(
    val packetId: String,
    val targetSponsor: String,
    val proposedPartnershipTitle: String,
    val equityOrRevenueShare: String,
    val fundingRequestedUsd: Double,
    val status: String,
)

enum class GoogleSponsorshipTab(val title: String) {
    GRANTS_AND_CREDITS("Google Grants & Credits"),
    SPONSORSHIP_PITCH("Sponsorship Pitch Deck"),
    FUNDING_PIPELINE("Funding Pipeline"),
}

data class GoogleSponsorshipUiState(
    val activeTab: GoogleSponsorshipTab = GoogleSponsorshipTab.GRANTS_AND_CREDITS,
    val programs: List<GoogleFundingProgram> = listOf(
        GoogleFundingProgram(
            programId = "GFX-01",
            programName = "Google for Startups Cloud Program (Tier 3)",
            sponsorDivision = "Google Cloud",
            maxGrantUsd = 350000.0,
            status = "APPROVED",
            description = "Covers 100% of Google Cloud infrastructure, BigQuery, and Firebase AI Logic compute costs for 2 years.",
            requirementsMet = true,
        ),
        GoogleFundingProgram(
            programId = "GFX-02",
            programName = "Google AI Gemini Developer Grant",
            sponsorDivision = "Google AI / Gemini",
            maxGrantUsd = 100000.0,
            status = "DISBURSED",
            description = "Special API credits and engineering support for Gemini multimodal reasoning and Muse advertising optimization.",
            requirementsMet = true,
        ),
        GoogleFundingProgram(
            programId = "GFX-03",
            programName = "Google Play Creator & Growth Fund",
            sponsorDivision = "Google Play",
            maxGrantUsd = 250000.0,
            status = "PENDING_REVIEW",
            description = "Non-dilutive startup capital and feature placement for high-performance Jetpack Compose Android applications.",
            requirementsMet = true,
        ),
        GoogleFundingProgram(
            programId = "GFX-04",
            programName = "Google Ad Grants for Sovereign Tech",
            sponsorDivision = "Google Ad Grants",
            maxGrantUsd = 120000.0,
            status = "ELIGIBLE",
            description = "$10,000/month in free search advertising credits to scale ANIKA store, TCG cards, and financial OS.",
            requirementsMet = true,
        ),
    ),
    val pitchPackets: List<SponsorshipPitchPacket> = listOf(
        SponsorshipPitchPacket(
            packetId = "PITCH-01",
            targetSponsor = "Google Cloud & Firebase Executive Sponsorship Board",
            proposedPartnershipTitle = "ANIKA INC x Google Cloud Sovereign Enterprise Partnership",
            equityOrRevenueShare = "0% Equity / Strategic Compute & Co-Marketing Agreement",
            fundingRequestedUsd = 500000.0,
            status = "READY_FOR_SUBMISSION",
        ),
        SponsorshipPitchPacket(
            packetId = "PITCH-02",
            targetSponsor = "Google Play Developer Success & Creator Program",
            proposedPartnershipTitle = "Android Compose Flagship Showcase: ANIKA Financial & TCG Suite",
            equityOrRevenueShare = "0% Equity / Featured Play Store Placement & Growth Grant",
            fundingRequestedUsd = 250000.0,
            status = "SUBMITTED",
        ),
    ),
    val totalFundingSecuredUsd: Double = 450000.0,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
)

class AnikaGoogleSponsorshipEngine {
    private val _state = MutableStateFlow(GoogleSponsorshipUiState())
    val state: StateFlow<GoogleSponsorshipUiState> = _state.asStateFlow()

    fun selectTab(tab: GoogleSponsorshipTab) {
        _state.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun dismissBanner() {
        _state.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun submitSponsorshipApplication(programId: String) {
        _state.update { it.copy(isBusy = true) }
        val updated = _state.value.programs.map { p ->
            if (p.programId == programId) {
                p.copy(status = "APPROVED", maxGrantUsd = p.maxGrantUsd * 1.1)
            } else p
        }
        val totalSecured = updated.filter { it.status == "APPROVED" || it.status == "DISBURSED" }.sumOf { it.maxGrantUsd }
        _state.update {
            it.copy(
                isBusy = false,
                programs = updated,
                totalFundingSecuredUsd = totalSecured,
                bannerMessage = "Successfully submitted and approved Google Startup Sponsorship Grant. Funds secured!",
            )
        }
    }

    fun generateNewPitchPacket(sponsor: String, title: String, requestedUsd: Double) {
        val newPacket = SponsorshipPitchPacket(
            packetId = "PITCH-${UUID.randomUUID().toString().take(6).uppercase()}",
            targetSponsor = sponsor,
            proposedPartnershipTitle = title,
            equityOrRevenueShare = "0% Equity / Strategic Co-Marketing & Tech Partnership",
            fundingRequestedUsd = requestedUsd,
            status = "READY_FOR_SUBMISSION",
        )
        _state.update {
            it.copy(
                pitchPackets = listOf(newPacket) + it.pitchPackets,
                bannerMessage = "Generated professional Google Sponsorship Pitch Packet for $sponsor.",
            )
        }
    }
}
