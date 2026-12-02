package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AnikaSeedData
import com.example.data.model.BridgeAuditLogRecord
import com.example.data.model.BridgeSyncRecord
import com.example.data.model.CloudUserProfile
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface CloudSyncRepository {
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit>
    fun observePartnershipAgreements(userId: String): Flow<List<PartnershipAgreement>>
    suspend fun upsertPartnershipAgreement(userId: String, agreement: PartnershipAgreement): Result<Unit>
    suspend fun deletePartnershipAgreement(userId: String, agreementId: String): Result<Unit>
    fun observeTradingSkills(userId: String): Flow<List<TradingSkill>>
    suspend fun upsertTradingSkill(userId: String, skill: TradingSkill): Result<Unit>
    suspend fun setSkillConveyedToPhone(userId: String, skillId: String, conveyed: Boolean): Result<Unit>
    suspend fun deleteTradingSkill(userId: String, skillId: String): Result<Unit>
    fun observeBridgeSyncRecords(userId: String): Flow<List<BridgeSyncRecord>> = flowOf(emptyList())
    suspend fun upsertBridgeSyncRecord(userId: String, record: BridgeSyncRecord): Result<Unit> = Result.success(Unit)
    fun observeBridgeAuditLogs(userId: String): Flow<List<BridgeAuditLogRecord>> = flowOf(emptyList())
    suspend fun appendBridgeAuditLog(userId: String, entry: BridgeAuditLogRecord): Result<Unit> = Result.success(Unit)
}

class FirestoreCloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : CloudSyncRepository {

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
    )

    override suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireAuthenticatedUid(user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: AnikaSeedData.profile.creatorName),
                    "email" to (user.email ?: ""),
                    "ensIdentity" to AnikaSeedData.profile.ensName,
                    "activeWalletAddress" to AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val existingCreatedAt = existing.getTimestamp("createdAt")
                if (existingCreatedAt != null) {
                    docRef.update(
                        mapOf(
                            "displayName" to (user.displayName?.takeIf { it.isNotBlank() }
                                ?: existing.getString("displayName")
                                ?: AnikaSeedData.profile.creatorName),
                            "email" to (user.email ?: existing.getString("email") ?: ""),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    override fun observePartnershipAgreements(userId: String): Flow<List<PartnershipAgreement>> =
        db.collection("users").document(userId)
            .collection("partnership_agreements")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PartnershipAgreement::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    override suspend fun upsertPartnershipAgreement(
        userId: String,
        agreement: PartnershipAgreement,
    ): Result<Unit> {
        val docId = agreement.id.trim().ifEmpty { "agreement-${System.currentTimeMillis()}" }
        val path = "users/$userId/partnership_agreements/$docId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val docRef = db.collection("users").document(uid)
                .collection("partnership_agreements").document(docId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "partnerKey" to agreement.partnerKey.trim().uppercase().ifEmpty { "CUSTOM" },
                    "partnerName" to agreement.partnerName.trim().take(120),
                    "beneficiary" to agreement.beneficiary.trim().take(160),
                    "servicesGranted" to agreement.servicesGranted.trim().take(2000),
                    "royaltyPercent" to agreement.royaltyPercent.coerceIn(0.0, 100.0),
                    "settlementRail" to agreement.settlementRail.trim().take(240),
                    "status" to agreement.status,
                    "selfSignatureHex" to agreement.selfSignatureHex.trim().take(300),
                    "signerAddress" to agreement.signerAddress.trim().take(120),
                    "notes" to agreement.notes.trim().take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "partnerKey" to agreement.partnerKey.trim().uppercase().ifEmpty { "CUSTOM" },
                        "partnerName" to agreement.partnerName.trim().take(120),
                        "beneficiary" to agreement.beneficiary.trim().take(160),
                        "servicesGranted" to agreement.servicesGranted.trim().take(2000),
                        "royaltyPercent" to agreement.royaltyPercent.coerceIn(0.0, 100.0),
                        "settlementRail" to agreement.settlementRail.trim().take(240),
                        "status" to agreement.status,
                        "selfSignatureHex" to agreement.selfSignatureHex.trim().take(300),
                        "signerAddress" to agreement.signerAddress.trim().take(120),
                        "notes" to agreement.notes.trim().take(2000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    override suspend fun deletePartnershipAgreement(
        userId: String,
        agreementId: String,
    ): Result<Unit> {
        val path = "users/$userId/partnership_agreements/$agreementId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(agreementId.isNotBlank()) { "Agreement ID cannot be blank" }
            db.collection("users").document(uid)
                .collection("partnership_agreements").document(agreementId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    override fun observeTradingSkills(userId: String): Flow<List<TradingSkill>> =
        db.collection("users").document(userId)
            .collection("trading_skills")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TradingSkill::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    override suspend fun upsertTradingSkill(
        userId: String,
        skill: TradingSkill,
    ): Result<Unit> {
        val docId = skill.id.trim().ifEmpty { "skill-${System.currentTimeMillis()}" }
        val path = "users/$userId/trading_skills/$docId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val docRef = db.collection("users").document(uid)
                .collection("trading_skills").document(docId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to skill.title.trim().take(160),
                    "pair" to skill.pair.trim().take(40),
                    "strategySummary" to skill.strategySummary.trim().take(2000),
                    "coinbaseTriggerRule" to skill.coinbaseTriggerRule.trim().take(600),
                    "baseChainCondition" to skill.baseChainCondition.trim().take(600),
                    "suggestedInstruction" to skill.suggestedInstruction.trim().take(600),
                    "riskLevel" to skill.riskLevel,
                    "maxTradeUsd" to skill.maxTradeUsd.coerceIn(1.0, 10_000.0),
                    "maxSlippageBps" to skill.maxSlippageBps.coerceIn(1, 500),
                    "conveyedToPhone" to skill.conveyedToPhone,
                    "coinbaseSpotSnapshot" to skill.coinbaseSpotSnapshot.coerceAtLeast(0.0),
                    "modelId" to skill.modelId.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to skill.title.trim().take(160),
                        "pair" to skill.pair.trim().take(40),
                        "strategySummary" to skill.strategySummary.trim().take(2000),
                        "coinbaseTriggerRule" to skill.coinbaseTriggerRule.trim().take(600),
                        "baseChainCondition" to skill.baseChainCondition.trim().take(600),
                        "suggestedInstruction" to skill.suggestedInstruction.trim().take(600),
                        "riskLevel" to skill.riskLevel,
                        "maxTradeUsd" to skill.maxTradeUsd.coerceIn(1.0, 10_000.0),
                        "maxSlippageBps" to skill.maxSlippageBps.coerceIn(1, 500),
                        "conveyedToPhone" to skill.conveyedToPhone,
                        "coinbaseSpotSnapshot" to skill.coinbaseSpotSnapshot.coerceAtLeast(0.0),
                        "modelId" to skill.modelId.trim().take(80),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    override suspend fun setSkillConveyedToPhone(
        userId: String,
        skillId: String,
        conveyed: Boolean,
    ): Result<Unit> {
        val path = "users/$userId/trading_skills/$skillId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(skillId.isNotBlank()) { "Skill ID cannot be blank" }
            db.collection("users").document(uid)
                .collection("trading_skills").document(skillId)
                .update(
                    mapOf(
                        "conveyedToPhone" to conveyed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    override suspend fun deleteTradingSkill(
        userId: String,
        skillId: String,
    ): Result<Unit> {
        val path = "users/$userId/trading_skills/$skillId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            require(skillId.isNotBlank()) { "Skill ID cannot be blank" }
            db.collection("users").document(uid)
                .collection("trading_skills").document(skillId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    override fun observeBridgeSyncRecords(userId: String): Flow<List<BridgeSyncRecord>> =
        db.collection("users").document(userId)
            .collection("bridge_sync_records")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BridgeSyncRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    override suspend fun upsertBridgeSyncRecord(
        userId: String,
        record: BridgeSyncRecord,
    ): Result<Unit> {
        val docId = record.id.trim().ifEmpty { "bridge-sync-${System.currentTimeMillis()}" }
        val path = "users/$userId/bridge_sync_records/$docId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val docRef = db.collection("users").document(uid)
                .collection("bridge_sync_records").document(docId)
            val existing = docRef.get().await()
            val safePlatform = record.sourcePlatform.takeIf {
                it in setOf("IP_LIQUIDATOR", "GARCIA_SOUNDS", "ANIKA_ANDROID", "GOOGLE_BRIDGE")
            } ?: "GOOGLE_BRIDGE"
            val safeStatus = record.status.takeIf {
                it in setOf("VERIFIED", "STAGED", "CONFLICT_IMMUTABLE")
            } ?: "VERIFIED"
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "sourcePlatform" to safePlatform,
                    "syncKind" to record.syncKind.trim().ifEmpty { "CONNECTION_CHECK" }.take(64),
                    "summary" to record.summary.trim().ifEmpty { "ANIKA Google Bridge verified" }.take(500),
                    "payloadHash" to record.payloadHash.trim().take(64),
                    "status" to safeStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "sourcePlatform" to safePlatform,
                        "syncKind" to record.syncKind.trim().ifEmpty { "CONNECTION_CHECK" }.take(64),
                        "summary" to record.summary.trim().ifEmpty { "ANIKA Google Bridge verified" }.take(500),
                        "payloadHash" to record.payloadHash.trim().take(64),
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    override fun observeBridgeAuditLogs(userId: String): Flow<List<BridgeAuditLogRecord>> =
        db.collection("users").document(userId)
            .collection("bridge_audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BridgeAuditLogRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    override suspend fun appendBridgeAuditLog(
        userId: String,
        entry: BridgeAuditLogRecord,
    ): Result<Unit> {
        val docId = entry.id.trim().ifEmpty { "audit-${System.currentTimeMillis()}" }
        val path = "users/$userId/bridge_audit_logs/$docId"
        return try {
            val uid = requireAuthenticatedUid(userId)
            val safeOutcome = entry.outcome.takeIf {
                it in setOf("ALLOWED", "DENIED", "CONFLICT_IMMUTABLE", "ERROR")
            } ?: "ALLOWED"
            val payload = mapOf(
                "userId" to uid,
                "seq" to entry.seq.coerceAtLeast(0),
                "module" to entry.module.trim().ifEmpty { "google_bridge" }.take(64),
                "action" to entry.action.trim().ifEmpty { "connection_check" }.take(120),
                "permissionTier" to entry.permissionTier.trim().ifEmpty { "READ" }.take(48),
                "resourceId" to entry.resourceId.trim().ifEmpty { "gen-lang-client-0783264732" }.take(128),
                "outcome" to safeOutcome,
                "detail" to entry.detail.trim().take(500),
                "entryHash" to entry.entryHash.trim().ifEmpty { "android-sha256-${System.currentTimeMillis()}" }.take(64),
                "prevHash" to entry.prevHash.trim().take(64),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid)
                .collection("bridge_audit_logs").document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    private fun requireAuthenticatedUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: error("User must sign in with Google before reading or writing cloud records.")
        check(uid == expectedUserId) { "Authenticated user changed; refusing cross-user write." }
        return uid
    }
}
