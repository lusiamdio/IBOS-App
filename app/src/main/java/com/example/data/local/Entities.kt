package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val businessName: String,
    val category: String,
    val region: String,
    val phone: String,
    val email: String,
    val pinHash: String,
    val operatorCode: String,
    val openingFloatZar: Double = 500.0,
    val monthlyTurnoverEstZar: Double = 25000.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory")
data class InventoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val costPriceZar: Double,
    val sellingPriceZar: Double,
    val quantity: Int,
    val lowStockThreshold: Int = 5,
    val unit: String = "unit",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val totalZar: Double,
    val itemCount: Int,
    val paymentMethod: String, // "CASH", "CARD", "QR"
    val itemsJson: String,
    val currencyDisplayed: String = "ZAR",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val amountZar: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val loanId: String,
    val borrowerId: String,
    val amountZar: Double,
    val purpose: String,
    val durationDays: Int,
    val repaymentType: String,
    val dailyAmountZar: Double,
    val avgDailySalesZar: Double,
    val inventoryValueZar: Double,
    val trustScore: Int = 0,
    val voicePitchPath: String? = null,
    val status: String = "UNDER_REVIEW",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "loan_endorsements")
data class LoanEndorsementEntity(
    @PrimaryKey val id: String,
    val loanId: String,
    val endorserName: String,
    val status: String = "ENDORSED",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "stokvel_contributions")
data class StokvelContributionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val circleName: String,
    val amountZar: Double,
    val cycleMonth: String,
    val status: String = "PAID",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "debtors")
data class DebtorEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val customerName: String,
    val phone: String = "",
    val amountZar: Double,
    val note: String = "",
    val settled: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "compliance_items")
data class ComplianceItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val stageKey: String,
    val title: String,
    val description: String,
    val referenceNumber: String = "",
    val expiryLabel: String = "",
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val queueId: Long = 0L,
    val actionType: String,
    val targetTable: String,
    val recordId: String,
    val payloadJson: String,
    val retryCount: Int = 0,
    val status: String = "PENDING", // PENDING, SYNCING, FAILED, SYNCED
    val createdAt: Long = System.currentTimeMillis()
)
