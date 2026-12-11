package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.FinOsCapitalFacilityEntity
import com.example.data.model.FinOsCollateralPledgeEntity
import com.example.data.model.FinOsCustomerEntity
import com.example.data.model.FinOsEntityAccountEntity
import com.example.data.model.FinOsInvoiceEntity
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.FinOsSubscriptionEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.data.model.UniversalTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnikaFinOsDao {

    // 1. Business Entities
    @Query("SELECT * FROM finos_business_entities ORDER BY entityId ASC")
    fun observeEntities(): Flow<List<FinOsEntityAccountEntity>>

    @Query("SELECT * FROM finos_business_entities ORDER BY entityId ASC")
    suspend fun getEntitiesOnce(): List<FinOsEntityAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntities(entities: List<FinOsEntityAccountEntity>)

    // 2. Banking & Treasury Accounts
    @Query("SELECT * FROM finos_bank_treasury_accounts ORDER BY entityId ASC, accountId ASC")
    fun observeTreasuryAccounts(): Flow<List<FinOsTreasuryAccountEntity>>

    @Query("SELECT * FROM finos_bank_treasury_accounts ORDER BY entityId ASC, accountId ASC")
    suspend fun getTreasuryAccountsOnce(): List<FinOsTreasuryAccountEntity>

    @Query("SELECT * FROM finos_bank_treasury_accounts WHERE accountId = :accountId LIMIT 1")
    suspend fun getTreasuryAccountById(accountId: String): FinOsTreasuryAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreasuryAccount(account: FinOsTreasuryAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreasuryAccounts(accounts: List<FinOsTreasuryAccountEntity>)

    // 3. Commerce Customers
    @Query("SELECT * FROM finos_commerce_customers ORDER BY updatedAtEpochMs DESC")
    fun observeCustomers(): Flow<List<FinOsCustomerEntity>>

    @Query("SELECT * FROM finos_commerce_customers ORDER BY updatedAtEpochMs DESC")
    suspend fun getCustomersOnce(): List<FinOsCustomerEntity>

    @Query("SELECT * FROM finos_commerce_customers WHERE customerId = :customerId LIMIT 1")
    suspend fun getCustomerById(customerId: String): FinOsCustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: FinOsCustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<FinOsCustomerEntity>)

    // 4. Commerce Subscriptions
    @Query("SELECT * FROM finos_commerce_subscriptions ORDER BY updatedAtEpochMs DESC")
    fun observeSubscriptions(): Flow<List<FinOsSubscriptionEntity>>

    @Query("SELECT * FROM finos_commerce_subscriptions ORDER BY updatedAtEpochMs DESC")
    suspend fun getSubscriptionsOnce(): List<FinOsSubscriptionEntity>

    @Query("SELECT * FROM finos_commerce_subscriptions WHERE subscriptionId = :subscriptionId LIMIT 1")
    suspend fun getSubscriptionById(subscriptionId: String): FinOsSubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(sub: FinOsSubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptions(subs: List<FinOsSubscriptionEntity>)

    // 5. Commerce Invoices
    @Query("SELECT * FROM finos_commerce_invoices ORDER BY updatedAtEpochMs DESC")
    fun observeInvoices(): Flow<List<FinOsInvoiceEntity>>

    @Query("SELECT * FROM finos_commerce_invoices ORDER BY updatedAtEpochMs DESC")
    suspend fun getInvoicesOnce(): List<FinOsInvoiceEntity>

    @Query("SELECT * FROM finos_commerce_invoices WHERE invoiceId = :invoiceId LIMIT 1")
    suspend fun getInvoiceById(invoiceId: String): FinOsInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(invoice: FinOsInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(invoices: List<FinOsInvoiceEntity>)

    // 6. Tokenized Collateral Pledges
    @Query("SELECT * FROM finos_tokenized_collateral_pledges ORDER BY updatedAtEpochMs DESC")
    fun observeCollateralPledges(): Flow<List<FinOsCollateralPledgeEntity>>

    @Query("SELECT * FROM finos_tokenized_collateral_pledges ORDER BY updatedAtEpochMs DESC")
    suspend fun getCollateralPledgesOnce(): List<FinOsCollateralPledgeEntity>

    @Query("SELECT * FROM finos_tokenized_collateral_pledges WHERE pledgeId = :pledgeId LIMIT 1")
    suspend fun getCollateralPledgeById(pledgeId: String): FinOsCollateralPledgeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollateralPledge(pledge: FinOsCollateralPledgeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollateralPledges(pledges: List<FinOsCollateralPledgeEntity>)

    // 7. ANIKA CAPITAL Financing Facilities
    @Query("SELECT * FROM finos_capital_facilities ORDER BY updatedAtEpochMs DESC")
    fun observeCapitalFacilities(): Flow<List<FinOsCapitalFacilityEntity>>

    @Query("SELECT * FROM finos_capital_facilities ORDER BY updatedAtEpochMs DESC")
    suspend fun getCapitalFacilitiesOnce(): List<FinOsCapitalFacilityEntity>

    @Query("SELECT * FROM finos_capital_facilities WHERE facilityId = :facilityId LIMIT 1")
    suspend fun getCapitalFacilityById(facilityId: String): FinOsCapitalFacilityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCapitalFacility(facility: FinOsCapitalFacilityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCapitalFacilities(facilities: List<FinOsCapitalFacilityEntity>)

    // 8. Garcia Sounds Royalty Statements
    @Query("SELECT * FROM finos_garcia_royalty_statements ORDER BY updatedAtEpochMs DESC")
    fun observeRoyaltyStatements(): Flow<List<FinOsRoyaltyStatementEntity>>

    @Query("SELECT * FROM finos_garcia_royalty_statements ORDER BY updatedAtEpochMs DESC")
    suspend fun getRoyaltyStatementsOnce(): List<FinOsRoyaltyStatementEntity>

    @Query("SELECT * FROM finos_garcia_royalty_statements WHERE statementId = :statementId LIMIT 1")
    suspend fun getRoyaltyStatementById(statementId: String): FinOsRoyaltyStatementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoyaltyStatement(statement: FinOsRoyaltyStatementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoyaltyStatements(statements: List<FinOsRoyaltyStatementEntity>)

    // 9. Universal Transaction Execution Log
    @Query("SELECT * FROM finos_universal_transactions ORDER BY updatedAtEpochMs DESC")
    fun observeUniversalTransactions(): Flow<List<UniversalTransactionEntity>>

    @Query("SELECT * FROM finos_universal_transactions ORDER BY updatedAtEpochMs DESC")
    suspend fun getUniversalTransactionsOnce(): List<UniversalTransactionEntity>

    @Query("SELECT * FROM finos_universal_transactions WHERE txId = :txId LIMIT 1")
    suspend fun getUniversalTransactionById(txId: String): UniversalTransactionEntity?

    @Query("SELECT * FROM finos_universal_transactions WHERE idempotencyKey = :idempotencyKey LIMIT 1")
    suspend fun getUniversalTransactionByIdempotencyKey(idempotencyKey: String): UniversalTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUniversalTransaction(tx: UniversalTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUniversalTransactions(txs: List<UniversalTransactionEntity>)
}
