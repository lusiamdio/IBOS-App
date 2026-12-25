package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class,
        InventoryEntity::class,
        SaleEntity::class,
        ExpenseEntity::class,
        LoanEntity::class,
        LoanEndorsementEntity::class,
        StokvelContributionEntity::class,
        DebtorEntity::class,
        ComplianceItemEntity::class,
        SyncQueueEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IbosDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun saleDao(): SaleDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun loanDao(): LoanDao
    abstract fun stokvelDao(): StokvelDao
    abstract fun debtorDao(): DebtorDao
    abstract fun complianceDao(): ComplianceDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: IbosDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `compliance_items` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `stageKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `referenceNumber` TEXT NOT NULL,
                        `expiryLabel` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): IbosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IbosDatabase::class.java,
                    "ibos_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object ComplianceMilestones {
    fun defaultsForUser(userId: String): List<ComplianceItemEntity> = listOf(
        ComplianceItemEntity(
            id = "comp_${userId}_led_permit",
            userId = userId,
            stageKey = "led_permit",
            title = "1. Municipal LED Trading Permit",
            description = "Record your local municipality hawker or spaza stall permit",
            completed = false,
            sortOrder = 1
        ),
        ComplianceItemEntity(
            id = "comp_${userId}_sars_tax",
            userId = userId,
            stageKey = "sars_tax",
            title = "2. SARS Micro-Business Tax Registration",
            description = "Track your SARS tax number and turnover/SBC filing schedule",
            completed = false,
            sortOrder = 2
        ),
        ComplianceItemEntity(
            id = "comp_${userId}_bank_sep",
            userId = userId,
            stageKey = "bank_sep",
            title = "3. Separate Business Bank Account",
            description = "Keep trading cash flow isolated from household spending",
            completed = false,
            sortOrder = 3
        ),
        ComplianceItemEntity(
            id = "comp_${userId}_cipc",
            userId = userId,
            stageKey = "cipc",
            title = "4. CIPC Enterprise Registration",
            description = "Optional Pty (Ltd) registration for wholesale credit and tenders",
            completed = false,
            sortOrder = 4
        )
    )
}

/**
 * Optional starter catalog items that a merchant can explicitly choose to load
 * when setting up an empty store. Never auto-inserted with fake sales or debtors.
 */
object StarterSeeds {
    fun sampleInventory(userId: String): List<InventoryEntity> = listOf(
        InventoryEntity("sku_${userId}_bread", userId, "Bread", 12.0, 18.0, 15, 5, "loaf"),
        InventoryEntity("sku_${userId}_airtime", userId, "Airtime", 9.5, 10.0, 100, 15, "voucher"),
        InventoryEntity("sku_${userId}_drink", userId, "Cold Drink", 9.0, 15.0, 24, 10, "can"),
        InventoryEntity("sku_${userId}_kota", userId, "Kota", 20.0, 35.0, 50, 8, "meal"),
        InventoryEntity("sku_${userId}_tomato", userId, "Tomatoes", 8.0, 12.0, 30, 10, "kg"),
        InventoryEntity("sku_${userId}_haircut", userId, "Haircut", 0.0, 50.0, 999, 0, "service")
    )
}
