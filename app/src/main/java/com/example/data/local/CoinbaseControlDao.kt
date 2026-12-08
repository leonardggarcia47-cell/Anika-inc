package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CbAccountOrderPreviewEntity
import com.example.data.model.CbAgentKitSecurityPolicyEntity
import com.example.data.model.CbAllowedDestinationEntity
import com.example.data.model.CbBaseAssetLinkEntity
import com.example.data.model.CbControlAuditEventEntity
import com.example.data.model.CbPaymentInvoiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoinbaseControlDao {

    @Query("SELECT * FROM cb_account_orders ORDER BY createdAtEpochMs DESC")
    fun observeAccountOrders(): Flow<List<CbAccountOrderPreviewEntity>>

    @Query("SELECT * FROM cb_account_orders ORDER BY createdAtEpochMs DESC")
    suspend fun getAccountOrdersOnce(): List<CbAccountOrderPreviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccountOrder(order: CbAccountOrderPreviewEntity)

    @Query("SELECT * FROM cb_base_asset_links ORDER BY updatedAtEpochMs DESC")
    fun observeBaseAssetLinks(): Flow<List<CbBaseAssetLinkEntity>>

    @Query("SELECT * FROM cb_base_asset_links ORDER BY updatedAtEpochMs DESC")
    suspend fun getBaseAssetLinksOnce(): List<CbBaseAssetLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBaseAssetLink(link: CbBaseAssetLinkEntity)

    @Query("SELECT * FROM cb_payment_invoices ORDER BY createdAtEpochMs DESC")
    fun observePaymentInvoices(): Flow<List<CbPaymentInvoiceEntity>>

    @Query("SELECT * FROM cb_payment_invoices ORDER BY createdAtEpochMs DESC")
    suspend fun getPaymentInvoicesOnce(): List<CbPaymentInvoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentInvoice(invoice: CbPaymentInvoiceEntity)

    @Query("SELECT * FROM cb_agentkit_policies LIMIT 1")
    fun observeSecurityPolicy(): Flow<CbAgentKitSecurityPolicyEntity?>

    @Query("SELECT * FROM cb_agentkit_policies LIMIT 1")
    suspend fun getSecurityPolicyOnce(): CbAgentKitSecurityPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityPolicy(policy: CbAgentKitSecurityPolicyEntity)

    @Query("SELECT * FROM cb_allowed_destinations ORDER BY createdAtEpochMs ASC")
    fun observeAllowedDestinations(): Flow<List<CbAllowedDestinationEntity>>

    @Query("SELECT * FROM cb_allowed_destinations ORDER BY createdAtEpochMs ASC")
    suspend fun getAllowedDestinationsOnce(): List<CbAllowedDestinationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllowedDestination(destination: CbAllowedDestinationEntity)

    @Query("SELECT * FROM cb_control_audit_events ORDER BY timestampEpochMs DESC LIMIT 120")
    fun observeControlAuditEvents(): Flow<List<CbControlAuditEventEntity>>

    @Query("SELECT * FROM cb_control_audit_events ORDER BY timestampEpochMs DESC LIMIT 120")
    suspend fun getControlAuditEventsOnce(): List<CbControlAuditEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertControlAuditEvent(event: CbControlAuditEventEntity)
}
