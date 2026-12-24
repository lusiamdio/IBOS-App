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
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<SaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sales: List<SaleEntity>)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(expenses: List<ExpenseEntity>)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE borrowerId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<LoanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(loans: List<LoanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEndorsement(endorsement: LoanEndorsementEntity)

    @Query("SELECT * FROM loan_endorsements WHERE loanId = :loanId")
    suspend fun getEndorsements(loanId: String): List<LoanEndorsementEntity>
}

@Dao
interface StokvelDao {
    @Query("SELECT * FROM stokvel_contributions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<StokvelContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contribution: StokvelContributionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StokvelContributionEntity>)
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

    @Update
    suspend fun update(entry: SyncQueueEntity)
}
