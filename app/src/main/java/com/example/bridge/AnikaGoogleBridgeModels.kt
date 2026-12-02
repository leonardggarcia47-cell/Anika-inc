package com.example.bridge

data class BridgeModuleCapability(
    val moduleId: String,
    val title: String,
    val googleServices: List<String>,
    val readActions: List<String>,
    val writeActions: List<String>,
    val status: String,
)

data class BridgeAuditEntry(
    val seq: Int,
    val timestampUtc: String,
    val actorUid: String,
    val actorRole: String,
    val module: String,
    val action: String,
    val permissionTier: String,
    val resourceId: String,
    val outcome: String,
    val detail: String,
    val entryHash: String,
)

data class BridgeAuditIntegrity(
    val valid: Boolean = true,
    val checkedCount: Int = 0,
    val headHash: String = "",
)

data class BridgeIpAssetView(
    val assetId: String,
    val title: String,
    val docketOrContract: String,
    val valuationUsd: Double,
    val borrowingBaseUsd: Double,
    val drawnUsd: Double,
    val immutableDigest: String,
)

data class BridgeTrackView(
    val trackId: String,
    val title: String,
    val frequencyHz: Int,
    val bpm: Int,
    val creatorEns: String,
    val provenanceHash: String,
)

data class BridgeSyncResult(
    val ok: Boolean,
    val title: String,
    val summary: String,
    val permissionTier: String,
    val eventId: String? = null,
)

enum class ExplicitAuthOperation {
    IP_LIQUIDATOR_DRAWDOWN,
    GARCIA_SOUNDS_LICENSE_GRANT,
}

data class AnikaGoogleBridgeUiState(
    val bridgeBaseUrl: String = "",
    val isBusy: Boolean = false,
    val healthStatus: String = "NOT_CONNECTED",
    val keysShippedToAndroid: Boolean = false,
    val callerRole: String = "unauthenticated",
    val modules: List<BridgeModuleCapability> = defaultModuleDirectory(),
    val ipAssets: List<BridgeIpAssetView> = emptyList(),
    val ipLedgerCount: Int = 0,
    val garciaTracks: List<BridgeTrackView> = emptyList(),
    val garciaRoyaltyTotalUsd: Double = 0.0,
    val auditEntries: List<BridgeAuditEntry> = emptyList(),
    val auditIntegrity: BridgeAuditIntegrity = BridgeAuditIntegrity(),
    val lastSyncResult: BridgeSyncResult? = null,
    val errorMessage: String? = null,
    val pendingExplicitOp: ExplicitAuthOperation? = null,
) {
    companion object {
        fun defaultModuleDirectory(): List<BridgeModuleCapability> = listOf(
            BridgeModuleCapability(
                moduleId = "google_identity",
                title = "Google Identity",
                googleServices = listOf("Firebase Auth", "Cloud IAM"),
                readActions = listOf("authenticate_caller"),
                writeActions = emptyList(),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "drive",
                title = "Drive Bridge",
                googleServices = listOf("Google Drive v3", "Cloud Storage"),
                readActions = listOf("list_assets"),
                writeActions = listOf("stage_backup_revision"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "gmail",
                title = "Gmail Bridge",
                googleServices = listOf("Gmail API v1"),
                readActions = listOf("list_licensing_threads"),
                writeActions = listOf("send_licensing_notice"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "sheets",
                title = "Sheets Bridge",
                googleServices = listOf("Google Sheets v4"),
                readActions = listOf("read_royalty_schedule"),
                writeActions = listOf("append_royalty_row"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "docs",
                title = "Docs Bridge",
                googleServices = listOf("Google Docs v1"),
                readActions = listOf("read_agreement_doc"),
                writeActions = listOf("create_versioned_report"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "calendar",
                title = "Calendar Bridge",
                googleServices = listOf("Google Calendar v3"),
                readActions = listOf("list_settlement_milestones"),
                writeActions = listOf("schedule_royalty_review"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "gemini",
                title = "Gemini Bridge",
                googleServices = listOf("Gemini Backend", "Secret Manager"),
                readActions = listOf("classify_asset", "analyze_royalties"),
                writeActions = listOf("synthesize_compliance_brief"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "firebase",
                title = "Firebase Bridge",
                googleServices = listOf("Firebase Auth", "Cloud Firestore"),
                readActions = listOf("read_sync_metadata"),
                writeActions = listOf("upsert_sync_metadata"),
                status = "READY",
            ),
            BridgeModuleCapability(
                moduleId = "events",
                title = "Event Bridge",
                googleServices = listOf("Cloud Pub/Sub", "Cloud Logging"),
                readActions = listOf("list_events", "list_dead_letters"),
                writeActions = listOf("publish_event", "recover_dead_letters"),
                status = "READY",
            ),
        )
    }
}
