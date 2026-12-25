package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE email = :identifier OR phone = :identifier LIMIT 1")
    suspend fun findByIdentifier(identifier: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory WHERE userId = :userId ORDER BY name ASC")
    fun observeAll(userId: String): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory WHERE userId = :userId")
    suspend fun getAll(userId: String): List<InventoryEntity>

    @Query("SELECT * FROM inventory WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): InventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<InventoryEntity>)

    @Query("UPDATE inventory SET quantity = MAX(0, quantity - :delta) WHERE id = :id")
    suspend fun decrementStock(id: String, delta: Int)

    @Query("DELETE FROM inventory WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sales: List<SaleEntity>)

    @Query("DELETE FROM sales WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE borrowerId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<LoanEntity>>

    @Query("SELECT loanId FROM loans WHERE borrowerId = :userId")
    suspend fun getLoanIdsForUser(userId: String): List<String>

    @Query("SELECT * FROM loans WHERE loanId = :loanId LIMIT 1")
    suspend fun getById(loanId: String): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(loans: List<LoanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEndorsement(endorsement: LoanEndorsementEntity)

    @Query("SELECT * FROM loan_endorsements WHERE loanId = :loanId")
    suspend fun getEndorsements(loanId: String): List<LoanEndorsementEntity>

    @Query("DELETE FROM loan_endorsements WHERE loanId IN (SELECT loanId FROM loans WHERE borrowerId = :userId)")
    suspend fun deleteEndorsementsForUser(userId: String)

    @Query("DELETE FROM loans WHERE borrowerId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface StokvelDao {
    @Query("SELECT * FROM stokvel_contributions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<StokvelContributionEntity>>

    @Query("SELECT * FROM stokvel_contributions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StokvelContributionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contribution: StokvelContributionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StokvelContributionEntity>)

    @Query("DELETE FROM stokvel_contributions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface DebtorDao {
    @Query("SELECT * FROM debtors WHERE userId = :userId ORDER BY settled ASC, updatedAt DESC")
    fun observeAll(userId: String): Flow<List<DebtorEntity>>

    @Query("SELECT * FROM debtors WHERE userId = :userId")
    suspend fun getAll(userId: String): List<DebtorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(debtor: DebtorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(debtors: List<DebtorEntity>)

    @Query("UPDATE debtors SET settled = 1, updatedAt = :timestamp WHERE id = :id")
    suspend fun markSettled(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM debtors WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface ComplianceDao {
    @Query("SELECT * FROM compliance_items WHERE userId = :userId ORDER BY sortOrder ASC")
    fun observeAll(userId: String): Flow<List<ComplianceItemEntity>>

    @Query("SELECT * FROM compliance_items WHERE userId = :userId ORDER BY sortOrder ASC")
    suspend fun getAll(userId: String): List<ComplianceItemEntity>

    @Query("SELECT * FROM compliance_items WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getById(id: String, userId: String): ComplianceItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ComplianceItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ComplianceItemEntity>)

    @Query("UPDATE compliance_items SET completed = :completed, referenceNumber = :referenceNumber, expiryLabel = :expiryLabel, updatedAt = :timestamp WHERE id = :id AND userId = :userId")
    suspend fun updateMilestone(
        id: String,
        userId: String,
        completed: Boolean,
        referenceNumber: String,
        expiryLabel: String,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM compliance_items WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE status IN ('PENDING', 'FAILED') ORDER BY createdAt ASC")
    suspend fun getPending(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status IN ('PENDING', 'FAILED')")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entry: SyncQueueEntity): Long

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retries WHERE queueId = :queueId")
    suspend fun updateStatus(queueId: Long, status: String, retries: Int)

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED'")
    suspend fun pruneSynced()

    @Query("DELETE FROM sync_queue WHERE recordId = :userId OR payloadJson LIKE '%' || :userId || '%'")
    suspend fun deleteForUser(userId: String)

    @Update
    suspend fun update(entry: SyncQueueEntity)
}
