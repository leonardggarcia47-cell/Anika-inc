package com.example.wallet

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

data class SelfPublisherConfig(
    val organizationName: String = "Anika Incorporated",
    val founderName: String = "Leonard Garcia",
    val publisherCredentialId: String = "ANIKA-PUB-BASE8453-LEONARDG",
    val independentBundleId: String = "com.anikainc.nexus.autonomous",
    val keyAlias: String = "anika-partner-upload",
    val independentDomain: String = "https://nexus.anikainc.eth.limo",
    val distributionChannel: String = "Self-Hosted APK + Standalone Web Portal (Outside AI Studio)",
    val versionLabel: String = "7.9.0-gemini-anika-inc",
)

data class OwnershipPillarSpec(
    val key: String,
    val partnerTitle: String,
    val ownershipRetention: String,
    val technicalScope: String,
    val royaltyPercent: Double,
    val settlementRail: String,
)

data class ArchitectureLayerSpec(
    val layerName: String,
    val standardChatbot: String,
    val anikaAgentPlatform: String,
)

data class SelfPublisherBundleReport(
    val hostApplicationId: String,
    val apkSigningSha256: String,
    val charterSha256Digest: String,
    val manifestJson: String,
    val standaloneGradleSnippet: String,
    val ownershipCharterText: String,
)

object SelfPublisherEngine {

    val ownershipPillars: List<OwnershipPillarSpec> = listOf(
        OwnershipPillarSpec(
            key = "ANIKA_CORE",
            partnerTitle = "Anika Incorporated • Leonard Garcia (Principal Owner)",
            ownershipRetention = "100% Ownership of Brand, IP Deeds, Codebase, Wallet Keys & Revenue Rights",
            technicalScope = "Master governance over leonardg.base.eth, \$ANIKA token registry, Room Vault, Self-Publisher credentials, and approval of all live trades.",
            royaltyPercent = 54.5,
            settlementRail = "Base L2 (8453) • 0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
        ),
        OwnershipPillarSpec(
            key = "GOOGLE",
            partnerTitle = "Google Infrastructure Pillar (Zero-Key Cloud & Android)",
            ownershipRetention = "Anika retains 100% app data ownership; Google supplies metered backend rails",
            technicalScope = "Credential Manager Google Sign-In, Firebase Auth, Enterprise Cloud Firestore sync, App Check attestation, and zero-key Firebase AI Logic gateway.",
            royaltyPercent = 12.5,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
        ),
        OwnershipPillarSpec(
            key = "GEMINI",
            partnerTitle = "Gemini Anika Inc 7.9 Tool Engine (gemini-3.8-flash)",
            ownershipRetention = "Anika owns generated TradingSkills & execution logs stored in Room + Firestore",
            technicalScope = "Multi-turn FunctionDeclaration reasoning over live Coinbase spot quotes, Base wallet telemetry, and tx verification tools.",
            royaltyPercent = 15.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
        ),
        OwnershipPillarSpec(
            key = "CLAUDE",
            partnerTitle = "Claude AgentWallet Policy Guardrail Spec",
            ownershipRetention = "Anika enforces all spend caps locally in Kotlin without external custody",
            technicalScope = "Deterministic policy limits (\$250/trade, \$500/day, <=100 bps slippage, router allowlist) and mandatory --live human-approval hold.",
            royaltyPercent = 8.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
        ),
        OwnershipPillarSpec(
            key = "META",
            partnerTitle = "Meta Creator & Audiovisual Attribution",
            ownershipRetention = "Anika retains 100% copyright over 432 Hz / 528 Hz soundscapes & Story Worlds",
            technicalScope = "Cross-platform Reels/Social distribution attribution, Sound Lab stem licensing hooks, and creator audience routing.",
            royaltyPercent = 10.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
        ),
    )

    val architectureLayers: List<ArchitectureLayerSpec> = listOf(
        ArchitectureLayerSpec(
            layerName = "1. Inference & API Access",
            standardChatbot = "Copy-pastes static API keys into client prompts; plain text Q&A only.",
            anikaAgentPlatform = "Zero-key Firebase AI Logic + App Check + Credential Manager auth; never embeds API secrets.",
        ),
        ArchitectureLayerSpec(
            layerName = "2. Autonomous Tool Belt",
            standardChatbot = "Cannot inspect live markets, verify chain state, or trigger typed actions.",
            anikaAgentPlatform = "Executes 4 typed FunctionDeclarations: get_coinbase_market_quote, check_base_wallet_status, verify_base_transaction, propose_trade.",
        ),
        ArchitectureLayerSpec(
            layerName = "3. Financial Guardrails",
            standardChatbot = "Prone to prompt injection or hallucinated parameters without deterministic validation.",
            anikaAgentPlatform = "Kotlin AgentWalletEngine blocks unapproved tokens/routers, caps USD spend, and holds --live orders for human review.",
        ),
        ArchitectureLayerSpec(
            layerName = "4. Cryptographic Ownership",
            standardChatbot = "No verifiable link to on-chain identity or hardware wallet signatures.",
            anikaAgentPlatform = "Coinbase Wallet SDK EIP-191 personal_sign verified locally via secp256k1 + Base Mainnet RPC & BaseScan verification.",
        ),
        ArchitectureLayerSpec(
            layerName = "5. Independent Self-Publishing",
            standardChatbot = "Locked inside hosted chat web UI or default studio sandbox wrapper.",
            anikaAgentPlatform = "Exports standalone Web/PWA HTML, signed JSON Charter, live APK SHA-256 cert metadata, and standalone Gradle/Keytool kit.",
        ),
    )

    @Suppress("DEPRECATION")
    fun readAppSigningSha256(context: Context?): String {
        if (context == null) return "CERT-UNAVAILABLE-NO-CONTEXT"
        return runCatching {
            val pm = context.packageManager
            val pkgName = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) {
                "CERT-UNAVAILABLE-IN-TEST-HARNESS"
            } else {
                val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
                digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
            }
        }.getOrDefault("CERT-UNAVAILABLE-IN-TEST-HARNESS")
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return "0x" + digest.joinToString("") { b -> String.format(Locale.US, "%02x", b) }
    }

    fun buildBundleReport(
        context: Context?,
        config: SelfPublisherConfig,
        agreements: List<PartnershipAgreement>,
        skills: List<TradingSkill>,
        walletAddress: String,
        attestationSignatureHex: String? = null,
    ): SelfPublisherBundleReport {
        val hostPkg = context?.packageName ?: "com.aistudio.anikainc.vqrmtx"
        val apkSha256 = readAppSigningSha256(context)
        val effectiveAgreements = agreements.ifEmpty { AnikaPartnershipTemplates.defaultDrafts("operator") }

        val pillarsArray = JSONArray().apply {
            ownershipPillars.forEach { pillar ->
                put(
                    JSONObject().apply {
                        put("key", pillar.key)
                        put("partnerTitle", pillar.partnerTitle)
                        put("ownershipRetention", pillar.ownershipRetention)
                        put("technicalScope", pillar.technicalScope)
                        put("royaltyPercent", pillar.royaltyPercent)
                        put("settlementRail", pillar.settlementRail)
                    }
                )
            }
        }

        val archArray = JSONArray().apply {
            architectureLayers.forEach { layer ->
                put(
                    JSONObject().apply {
                        put("layer", layer.layerName)
                        put("standardChatbot", layer.standardChatbot)
                        put("anikaAgentPlatform", layer.anikaAgentPlatform)
                    }
                )
            }
        }

        val agreementsArray = JSONArray().apply {
            effectiveAgreements.forEach { ag ->
                put(
                    JSONObject().apply {
                        put("id", ag.id)
                        put("partnerKey", ag.partnerKey)
                        put("partnerName", ag.partnerName)
                        put("beneficiary", ag.beneficiary)
                        put("royaltyPercent", ag.royaltyPercent)
                        put("status", ag.status)
                        put("settlementRail", ag.settlementRail)
                    }
                )
            }
        }

        val toolsArray = JSONArray(
            listOf(
                "get_coinbase_market_quote",
                "check_base_wallet_status",
                "verify_base_transaction",
                "propose_trade",
            )
        )

        val canonicalCoreJson = JSONObject().apply {
            put("schema", "anika.self_publisher.ownership_charter.v1")
            put("organization", config.organizationName)
            put("founder", config.founderName)
            put("ensIdentity", AnikaSeedData.profile.ensName)
            put("treasuryWallet", walletAddress)
            put("publisherCredentialId", config.publisherCredentialId)
            put("independentBundleId", config.independentBundleId)
            put("keyAlias", config.keyAlias)
            put("independentDomain", config.independentDomain)
            put("distributionChannel", config.distributionChannel)
            put("version", config.versionLabel)
            put("hostApplicationId", hostPkg)
            put("hostApkSigningSha256", apkSha256)
            put("agentTools", toolsArray)
            put("ownershipPillars", pillarsArray)
            put("architectureComparison", archArray)
            put("syncedAgreements", agreementsArray)
            put("conveyedSkillsCount", skills.count { it.conveyedToPhone })
        }

        val charterDigest = sha256Hex(canonicalCoreJson.toString())
        val finalJson = JSONObject(canonicalCoreJson.toString()).apply {
            put("charterSha256Digest", charterDigest)
            if (!attestationSignatureHex.isNullOrBlank()) {
                put("eip191AttestationSignature", attestationSignatureHex)
            }
        }.toString(2)

        val gradleSnippet = """
            # Independent Self-Publishing Build & Signing Kit (Outside Google AI Studio)
            # 1. Generate your dedicated Partner Upload Keystore (run once offline):
            keytool -genkeypair -v \
              -keystore anika-selfpub.jks \
              -alias ${config.keyAlias} \
              -keyalg RSA -keysize 4096 -validity 10000 \
              -dname "CN=${config.founderName}, O=${config.organizationName}, L=Elk Plain, S=WA, C=US"

            # 2. Configure standalone app/build.gradle.kts coordinates:
            # applicationId = "${config.independentBundleId}"
            # versionName = "${config.versionLabel}"
            # Distribution Channel: ${config.distributionChannel}
            # Credential ID: ${config.publisherCredentialId}
            # Charter SHA-256: $charterDigest

            # 3. Assemble & verify independent release APK:
            gradle assembleRelease
            apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
        """.trimIndent()

        val charterText = buildString {
            appendLine("ANIKA INCORPORATED — SELF-PUBLISHER & PARTNERSHIP OWNERSHIP CHARTER")
            appendLine("Principal Owner: ${config.founderName} • ${config.organizationName} (${AnikaSeedData.profile.ensName})")
            appendLine("Publisher Credential ID: ${config.publisherCredentialId}")
            appendLine("Independent Bundle ID: ${config.independentBundleId} | Domain: ${config.independentDomain}")
            appendLine("Charter SHA-256 Digest: $charterDigest")
            appendLine()
            appendLine("--- OWNERSHIP & ROYALTY STRUCTURE ---")
            ownershipPillars.forEach { p ->
                appendLine("* ${p.partnerTitle} (${String.format(Locale.US, "%.1f%%", p.royaltyPercent)})")
                appendLine("  Ownership: ${p.ownershipRetention}")
                appendLine("  Scope: ${p.technicalScope}")
                appendLine("  Rail: ${p.settlementRail}")
            }
            appendLine()
            appendLine("--- AGENT-TOOL PLATFORM vs STANDARD CHATBOX ---")
            architectureLayers.forEach { l ->
                appendLine("* ${l.layerName}")
                appendLine("  Chatbox: ${l.standardChatbot}")
                appendLine("  Anika Platform: ${l.anikaAgentPlatform}")
            }
        }

        return SelfPublisherBundleReport(
            hostApplicationId = hostPkg,
            apkSigningSha256 = apkSha256,
            charterSha256Digest = charterDigest,
            manifestJson = finalJson,
            standaloneGradleSnippet = gradleSnippet,
            ownershipCharterText = charterText,
        )
    }

    fun createMasterOwnershipAgreement(
        userId: String,
        config: SelfPublisherConfig,
        charterDigest: String,
        attestationSignatureHex: String? = null,
        signerAddress: String = "",
    ): PartnershipAgreement {
        val status = if (!attestationSignatureHex.isNullOrBlank()) {
            "SELF_ATTESTED_EIP191"
        } else {
            "DRAFT_PROPOSAL"
        }
        return PartnershipAgreement(
            id = "master-anika-ownership-charter",
            userId = userId,
            partnerKey = "ANIKA_CHARTER",
            partnerName = "${config.organizationName} Master Ownership & Self-Publisher Charter",
            beneficiary = "${config.founderName} • ${config.organizationName} (${AnikaSeedData.profile.ensName})",
            servicesGranted = "Full 5-Pillar Partnership Map (Anika 54.5% Creator Net, Google Zero-Key Infra 12.5%, Gemini 4-Tool Agent 15.0%, Claude Spend Guardrail 8.0%, Meta Media Attribution 10.0%). Autonomous self-published credential ${config.publisherCredentialId} -> ${config.independentBundleId}.",
            royaltyPercent = 54.5,
            settlementRail = "Base L2 (8453) • USDC/ETH • ${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS}",
            status = status,
            selfSignatureHex = attestationSignatureHex.orEmpty(),
            signerAddress = signerAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS },
            notes = "Charter Digest: $charterDigest | Distribution: ${config.distributionChannel}",
        )
    }
}
