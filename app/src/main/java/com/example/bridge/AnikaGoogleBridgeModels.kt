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

data class BackendToolSpec(
    val toolId: String,
    val title: String,
    val domain: String,
    val permissionTier: String,
    val requiredScope: String,
    val description: String,
    val origin: String = "BUILT_IN",
    val artifactHash: String = "",
)

data class BackendToolExecutionResponse(
    val toolId: String,
    val domain: String,
    val permissionTier: String,
    val scopeEnforced: String,
    val executionChannel: String, // LIVE_CLOUD_BRIDGE vs LOCAL_SANDBOX_MIRROR
    val resultJson: String,
    val summary: String,
    val eventId: String? = null,
    val executedAtUtc: String,
)

data class CloudAssetResourceSpec(
    val id: String,
    val projectId: String,
    val projectNumber: String,
    val assetType: String,
    val displayName: String,
    val resourceIdentifier: String,
    val regionOrScope: String,
)

object AnikaGoogleBindings {
    const val GCP_PROJECT_ID = "gen-lang-client-0783264732"
    const val GCP_PROJECT_NUMBER = "706410201219"
    const val FIRESTORE_DATABASE_ID = "ai-studio-android-anikainc-7023f7ed-4c77-46a9-b905-cea1d7d483ea"
    const val GCS_BUCKET_NAME = "gen-lang-client-0783264732.firebasestorage.app"
    const val ANDROID_PACKAGE_NAME = "com.aistudio.anikainc.vqrmtx"
    const val OPERATOR_EMAIL = "leonardggarcia47@gmail.com"
    const val OWNER_ENS = "leonardg.base.eth"
    const val TREASURY_WALLET = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"

    const val WORKSPACE_PROJECT_ID = "project-f9da57cd-bc34-4d2a-99c"
    const val WORKSPACE_PROJECT_NUMBER = "547951550102"
    const val WORKSPACE_AUTH_DOMAIN = "project-f9da57cd-bc34-4d2a-99c.firebaseapp.com"
    const val WORKSPACE_STORAGE_BUCKET = "project-f9da57cd-bc34-4d2a-99c.firebasestorage.app"
    const val WORKSPACE_ASSET_INVENTORY_URL =
        "https://console.cloud.google.com/iam-admin/asset-inventory/resources?project=project-f9da57cd-bc34-4d2a-99c"
    const val PRIMARY_ASSET_INVENTORY_URL =
        "https://console.cloud.google.com/iam-admin/asset-inventory/resources?project=gen-lang-client-0783264732"

    fun provisionedAssetInventory(): List<CloudAssetResourceSpec> = listOf(
        CloudAssetResourceSpec(
            id = "workspace_oauth_web_client",
            projectId = WORKSPACE_PROJECT_ID,
            projectNumber = WORKSPACE_PROJECT_NUMBER,
            assetType = "iam.googleapis.com/OAuthClient",
            displayName = "Workspace OAuth Client (Drive/Gmail/Sheets/Docs/Cal)",
            resourceIdentifier = "547951550102-o1o39nb16kdpp81k0kde8iteivc74qvk.apps.googleusercontent.com",
            regionOrScope = "global",
        ),
        CloudAssetResourceSpec(
            id = "workspace_firebase_web_app",
            projectId = WORKSPACE_PROJECT_ID,
            projectNumber = WORKSPACE_PROJECT_NUMBER,
            assetType = "firebase.googleapis.com/WebApp",
            displayName = "Anika Applet Web Registration & Auth Domain",
            resourceIdentifier = "1:547951550102:web:ea924e7ae10a6998d96cb7 ($WORKSPACE_AUTH_DOMAIN)",
            regionOrScope = "global",
        ),
        CloudAssetResourceSpec(
            id = "workspace_gcs_bucket",
            projectId = WORKSPACE_PROJECT_ID,
            projectNumber = WORKSPACE_PROJECT_NUMBER,
            assetType = "storage.googleapis.com/Bucket",
            displayName = "Workspace Firebase Storage Bucket",
            resourceIdentifier = "gs://$WORKSPACE_STORAGE_BUCKET",
            regionOrScope = "us-multi",
        ),
        CloudAssetResourceSpec(
            id = "primary_android_sdk_app",
            projectId = GCP_PROJECT_ID,
            projectNumber = GCP_PROJECT_NUMBER,
            assetType = "firebase.googleapis.com/AndroidApp",
            displayName = "ANIKA Android Mobile SDK App",
            resourceIdentifier = "$ANDROID_PACKAGE_NAME (1:706410201219:android:9bfa6037bc4ea541af9bb6)",
            regionOrScope = "global",
        ),
        CloudAssetResourceSpec(
            id = "primary_cloud_run_bridge",
            projectId = GCP_PROJECT_ID,
            projectNumber = GCP_PROJECT_NUMBER,
            assetType = "run.googleapis.com/Service",
            displayName = "Cloud Run ANIKA Google Bridge",
            resourceIdentifier = "anika-google-bridge-706410201219.us-west2.run.app",
            regionOrScope = "us-west2",
        ),
        CloudAssetResourceSpec(
            id = "primary_firestore_named_db",
            projectId = GCP_PROJECT_ID,
            projectNumber = GCP_PROJECT_NUMBER,
            assetType = "firestore.googleapis.com/Database",
            displayName = "Cloud Firestore Named Database",
            resourceIdentifier = FIRESTORE_DATABASE_ID,
            regionOrScope = "nam5",
        ),
        CloudAssetResourceSpec(
            id = "primary_gcs_bucket",
            projectId = GCP_PROJECT_ID,
            projectNumber = GCP_PROJECT_NUMBER,
            assetType = "storage.googleapis.com/Bucket",
            displayName = "Primary Asset Storage Bucket",
            resourceIdentifier = "gs://$GCS_BUCKET_NAME",
            regionOrScope = "us-multi",
        ),
        CloudAssetResourceSpec(
            id = "primary_pubsub_topic",
            projectId = GCP_PROJECT_ID,
            projectNumber = GCP_PROJECT_NUMBER,
            assetType = "pubsub.googleapis.com/Topic",
            displayName = "Bridge Event & Audit Topic",
            resourceIdentifier = "projects/$GCP_PROJECT_ID/topics/anika-bridge-events",
            regionOrScope = "global",
        ),
    )
}

data class BridgeEndpointPreset(
    val id: String,
    val label: String,
    val url: String,
)

data class ConnectionCheckItem(
    val id: String,
    val title: String,
    val ready: Boolean,
    val detail: String,
)

data class BridgeConnectionReport(
    val overallReady: Boolean,
    val principalRole: String,
    val checks: List<ConnectionCheckItem>,
)

data class AnikaGoogleBridgeUiState(
    val bridgeBaseUrl: String = "",
    val isBusy: Boolean = false,
    val healthStatus: String = "NOT_CONNECTED",
    val keysShippedToAndroid: Boolean = false,
    val callerRole: String = "unauthenticated",
    val firestoreSyncVerified: Boolean = false,
    val connectionChecks: List<ConnectionCheckItem> = emptyList(),
    val connectionOverallReady: Boolean = false,
    val lastConnectionCheckedAt: String = "",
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
        fun endpointPresets(): List<BridgeEndpointPreset> = listOf(
            BridgeEndpointPreset(
                id = "cloud_run_prod",
                label = "Cloud Run (us-west2)",
                url = "https://anika-google-bridge-706410201219.us-west2.run.app",
            ),
            BridgeEndpointPreset(
                id = "emulator_local",
                label = "Android Emulator (8080)",
                url = "http://10.0.2.2:8080",
            ),
        )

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
