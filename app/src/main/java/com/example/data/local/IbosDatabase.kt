package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        SyncQueueEntity::class
    ],
    version = 1,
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
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: IbosDatabase? = null

        fun getInstance(context: Context): IbosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IbosDatabase::class.java,
                    "ibos_database.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object StarterSeeds {
    const val DEMO_USER_ID = "demo-user-ibos-001"
    const val DEMO_EMAIL = "demo@ibos.africa"
    const val DEMO_PIN = "1234"

    fun demoProfile() = ProfileEntity(
        id = DEMO_USER_ID,
        fullName = "Thabo Mokoena",
        businessName = "Mokoena Spaza & Kota Hub",
        category = "Spaza & FMCG",
        region = "Soweto",
        phone = "+27 82 441 9023",
        email = DEMO_EMAIL,
        pinHash = hashPin(DEMO_PIN),
        operatorCode = "OP-44102",
        openingFloatZar = 1200.0,
        monthlyTurnoverEstZar = 38000.0
    )

    fun starterInventory(userId: String): List<InventoryEntity> = listOf(
        InventoryEntity("sku_bread", userId, "Bread", 12.0, 18.0, 15, 5, "loaf"),
        InventoryEntity("sku_airtime", userId, "Airtime", 9.5, 10.0, 100, 15, "voucher"),
        InventoryEntity("sku_drink", userId, "Cold Drink", 9.0, 15.0, 24, 10, "can"),
        InventoryEntity("sku_kota", userId, "Kota", 20.0, 35.0, 50, 8, "meal"),
        InventoryEntity("sku_tomato", userId, "Tomatoes", 8.0, 12.0, 30, 10, "kg"),
        InventoryEntity("sku_haircut", userId, "Haircut", 0.0, 50.0, 999, 0, "service")
    )

    fun starterDebtors(userId: String): List<DebtorEntity> = listOf(
        DebtorEntity("debt_sipho", userId, "Sipho", "+27 73 210 4481", 50.0, "Bread & cold drinks tab", false),
        DebtorEntity("debt_mama_joy", userId, "Mama Joy", "+27 84 619 3305", 120.0, "Weekend groceries credit", false)
    )

    fun starterSales(userId: String): List<SaleEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            SaleEntity("sale_seed_1", userId, 185.0, 5, "CASH", "[{\"name\":\"Kota\",\"qty\":3,\"price\":35},{\"name\":\"Cold Drink\",\"qty\":2,\"price\":15},{\"name\":\"Bread\",\"qty\":1,\"price\":18},{\"name\":\"Tomatoes\",\"qty\":1,\"price\":12}]", "ZAR", now - 3_600_000L * 4),
            SaleEntity("sale_seed_2", userId, 240.0, 6, "CARD", "[{\"name\":\"Haircut\",\"qty\":2,\"price\":50},{\"name\":\"Kota\",\"qty\":4,\"price\":35}]", "ZAR", now - 3_600_000L * 18)
        )
    }

    fun starterExpenses(userId: String): List<ExpenseEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            ExpenseEntity("exp_seed_1", userId, "Bakery morning restock", "Stock Restock", 144.0, "12 loaves @ R12.00", now - 3_600_000L * 10),
            ExpenseEntity("exp_seed_2", userId, "Prepaid electricity voucher", "Utilities", 85.0, "Shop kiosk meter", now - 3_600_000L * 24)
        )
    }

    fun hashPin(pin: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("IBOS_SALT:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
