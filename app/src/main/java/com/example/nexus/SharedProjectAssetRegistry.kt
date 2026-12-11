package com.example.nexus

import com.example.data.model.DevBuildTestReportEntity
import com.example.data.model.DevRepoCommitEntity
import com.example.data.model.DevToolRegistryEntity
import com.example.data.model.DevWorkspaceFileEntity
import com.example.data.model.SmartContractArtifactEntity
import com.example.data.model.SocialFollowerDashboardState
import com.example.data.model.UniversalAssetRecordEntity
import com.example.data.model.VerifiedAssetRecord
import com.example.wallet.LeonardGarciaRegistry

/**
 * Shared Project & Asset Registry connecting Native Dev Studio (AiDevPlatformDao)
 * directly to IP-LIQUIDATOR (VerifiedAssetDao / UniversalAssetMobilityDao) inside
 * the existing ANIKA INC platform without duplicate databases or standalone modules.
 */
data class SharedProjectAssetRecord(
    val projectId: String,
    val projectTitle: String,
    val moduleCategory: String,
    val owner: String,
    val creatorAgent: String,
    val sourceFilePaths: List<String>,
    val versionTag: String,
    val commitCount: Int,
    val latestCommitHash: String,
    val buildPassCount: Int,
    val buildTotalCount: Int,
    val lastBuildStatus: String,
    val smartContractNames: List<String>,
    val declaredValuationUsd: Double,
    val ipLiquidatorAssetId: String?,
    val ipLiquidatorStatus: String,
    val publicPreviewSummary: String,
    val isLinkedToIpLiquidator: Boolean,
)

data class NativeAnalyticsSummary(
    val devWorkspaceFilesCount: Int,
    val devRepoCommitsCount: Int,
    val devToolsExecutionCount: Int,
    val buildsPassedCount: Int,
    val buildsFailedCount: Int,
    val socialCombinedFollowers: Long,
    val socialCombinedViews: Long,
    val socialEngagementEvents: Long,
    val adTrackedSpendUsd: Double,
    val adAttributedRevenueUsd: Double,
    val baseChainId: Long,
    val baseBlockNumber: Long,
    val ethUsdPrice: Double,
    val walletConnected: Boolean,
    val linkedProjectsCount: Int,
    val totalIpLiquidatorValuationUsd: Double,
    val totalDevProjectValuationUsd: Double,
)

object SharedProjectAssetRegistry {

    fun buildSharedProjectRecords(
        workspaceFiles: List<DevWorkspaceFileEntity>,
        repoHistory: List<DevRepoCommitEntity>,
        buildReports: List<DevBuildTestReportEntity>,
        smartContracts: List<SmartContractArtifactEntity>,
        verifiedAssets: List<VerifiedAssetRecord>,
        universalAssets: List<UniversalAssetRecordEntity>,
    ): List<SharedProjectAssetRecord> {
        val groupedByCategory = workspaceFiles.groupBy { file ->
            when {
                file.relativePath.startsWith("project-ref/") -> "ANIKA_CORE_ARCHITECTURE"
                file.relativePath.startsWith("sandbox/api/") -> "ANIKA_API_SERVICES"
                file.relativePath.startsWith("sandbox/db/") -> "ANIKA_DATA_SCHEMA"
                file.relativePath.startsWith("sandbox/") -> "ANIKA_SANDBOX_MODULES"
                else -> file.moduleCategory.ifBlank { "DEV_PROJECT_MODULE" }
            }
        }.toMutableMap()

        if (smartContracts.isNotEmpty() && !groupedByCategory.containsKey("BASE_SMART_CONTRACTS")) {
            groupedByCategory["BASE_SMART_CONTRACTS"] = emptyList()
        }

        val records = mutableListOf<SharedProjectAssetRecord>()
        groupedByCategory.entries.forEachIndexed { idx, (groupKey, files) ->
            val projectId = "DEVPROJ-$groupKey"
            val title = when (groupKey) {
                "ANIKA_CORE_ARCHITECTURE" -> "ANIKA INC Core Platform Architecture"
                "ANIKA_API_SERVICES" -> "ANIKA Native API & Integration Layer"
                "ANIKA_DATA_SCHEMA" -> "ANIKA Room & Persistent Data Schema"
                "ANIKA_SANDBOX_MODULES" -> "ANIKA Dev Studio Sandbox Modules"
                "BASE_SMART_CONTRACTS" -> "Base Mainnet Smart Contract Factory Suite"
                else -> groupKey.replace('_', ' ')
            }

            val relevantPaths = files.map { it.relativePath }
            val matchingCommits = repoHistory.filter { c ->
                c.affectedPathsCsv.split(",").any { p ->
                    val clean = p.trim()
                    clean.isNotEmpty() && relevantPaths.any { it.contains(clean, ignoreCase = true) || clean.contains(groupKey, ignoreCase = true) }
                } || (groupKey == "ANIKA_CORE_ARCHITECTURE" && c.actionType == "TAG_RELEASE")
            }.ifEmpty {
                if (idx == 0) repoHistory else emptyList()
            }

            val latestVersion = buildString {
                val maxFileVer = files.maxOfOrNull { it.versionNumber } ?: 1
                val relTag = matchingCommits.firstOrNull { it.releaseTag.isNotBlank() }?.releaseTag
                if (!relTag.isNullOrBlank()) {
                    append(relTag)
                } else {
                    append("v$maxFileVer.0")
                }
            }

            val matchingBuilds = if (groupKey == "BASE_SMART_CONTRACTS") {
                buildReports.filter { it.reportType.contains("STATIC") || it.reportType.contains("TEST") }
            } else {
                buildReports
            }
            val passedBuilds = matchingBuilds.count { it.status == "PASSED" }
            val lastBuild = matchingBuilds.firstOrNull()?.status ?: "NOT_RUN"

            val contractNames = if (groupKey == "BASE_SMART_CONTRACTS") {
                smartContracts.map { "${it.contractName} (${it.testingLabScore}/11)" }
            } else {
                emptyList()
            }

            val linkedVerifiedAsset = verifiedAssets.firstOrNull { va ->
                va.id.equals("va-${projectId.lowercase()}", ignoreCase = true) ||
                    va.docketOrReceipt.contains(projectId, ignoreCase = true) ||
                    va.title.contains(title, ignoreCase = true)
            }
            val linkedUamAsset = universalAssets.firstOrNull { uam ->
                uam.universalAssetId.contains(projectId, ignoreCase = true) ||
                    uam.assetName.equals(title, ignoreCase = true)
            }

            val baseEstimatedValuation = when (groupKey) {
                "ANIKA_CORE_ARCHITECTURE" -> 2_500_000.0
                "BASE_SMART_CONTRACTS" -> (smartContracts.size.coerceAtLeast(1) * 350_000.0)
                "ANIKA_SANDBOX_MODULES" -> (files.size.coerceAtLeast(1) * 125_000.0)
                else -> (files.size.coerceAtLeast(1) * 95_000.0)
            }
            val effectiveValuation = linkedVerifiedAsset?.valuationUsd?.toDouble()
                ?: linkedUamAsset?.ownerDeclaredValuationUsd
                ?: baseEstimatedValuation

            val latestAuthor = files.firstOrNull()?.lastModifiedByAgent
                ?: matchingCommits.firstOrNull()?.authorAgent
                ?: "ANIKA ARCHITECT"

            records += SharedProjectAssetRecord(
                projectId = projectId,
                projectTitle = title,
                moduleCategory = groupKey,
                owner = "Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})",
                creatorAgent = latestAuthor,
                sourceFilePaths = relevantPaths.ifEmpty { smartContracts.map { "${it.contractName}.sol" } },
                versionTag = latestVersion,
                commitCount = matchingCommits.size,
                latestCommitHash = matchingCommits.firstOrNull()?.commitHash ?: "uncommitted",
                buildPassCount = passedBuilds,
                buildTotalCount = matchingBuilds.size,
                lastBuildStatus = lastBuild,
                smartContractNames = contractNames,
                declaredValuationUsd = effectiveValuation,
                ipLiquidatorAssetId = linkedVerifiedAsset?.id ?: linkedUamAsset?.universalAssetId,
                ipLiquidatorStatus = linkedVerifiedAsset?.status ?: linkedUamAsset?.currentTransferStatus ?: "READY_TO_SYNC",
                publicPreviewSummary = buildString {
                    append("${files.size} file(s)")
                    if (contractNames.isNotEmpty()) append(", ${contractNames.size} contract(s)")
                    append(" • $latestVersion • Builds: $passedBuilds/${matchingBuilds.size} passed")
                },
                isLinkedToIpLiquidator = linkedVerifiedAsset != null || linkedUamAsset != null,
            )
        }

        return records
    }

    fun computeNativeAnalytics(
        socialState: SocialFollowerDashboardState,
        aiDevState: AiDevCenterUiState,
        verifiedAssets: List<VerifiedAssetRecord>,
    ): NativeAnalyticsSummary {
        val totalToolExecutions = aiDevState.devTools.sumOf { it.executionCount }
        val passedBuilds = aiDevState.buildReports.count { it.status == "PASSED" }
        val failedBuilds = aiDevState.buildReports.count { it.status == "FAILED" }
        val totalIpValuation = verifiedAssets.sumOf { it.valuationUsd.toDouble() }
        val devProjValuation = aiDevState.sharedProjectAssets.sumOf { it.declaredValuationUsd }
        val totalSocialEngagement = socialState.totalShares + socialState.totalComments + socialState.totalSaves

        return NativeAnalyticsSummary(
            devWorkspaceFilesCount = aiDevState.workspaceFiles.size,
            devRepoCommitsCount = aiDevState.repoHistory.size,
            devToolsExecutionCount = totalToolExecutions,
            buildsPassedCount = passedBuilds,
            buildsFailedCount = failedBuilds,
            socialCombinedFollowers = socialState.totalFollowers,
            socialCombinedViews = socialState.totalViews,
            socialEngagementEvents = totalSocialEngagement,
            adTrackedSpendUsd = socialState.adAttributionMetrics.trackedSpendUsd,
            adAttributedRevenueUsd = socialState.adAttributionMetrics.attributedRevenueUsd,
            baseChainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            baseBlockNumber = aiDevState.baseBlockNumber,
            ethUsdPrice = aiDevState.ethUsdPrice,
            walletConnected = !aiDevState.connectedWalletAddress.isNullOrBlank(),
            linkedProjectsCount = aiDevState.sharedProjectAssets.count { it.isLinkedToIpLiquidator },
            totalIpLiquidatorValuationUsd = totalIpValuation,
            totalDevProjectValuationUsd = devProjValuation,
        )
    }
}
