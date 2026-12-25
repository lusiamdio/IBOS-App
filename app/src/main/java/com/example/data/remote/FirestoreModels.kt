package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreProfile(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val businessName: String = "",
    val category: String = "",
    val region: String = "",
    val phone: String = "",
    val email: String = "",
    val operatorCode: String = "",
    val openingFloatZar: Double = 0.0,
    val monthlyTurnoverEstZar: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreInventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val costPriceZar: Double = 0.0,
    val sellingPriceZar: Double = 0.0,
    val quantity: Int = 0,
    val lowStockThreshold: Int = 5,
    val unit: String = "unit",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSaleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val totalZar: Double = 0.0,
    val itemCount: Int = 0,
    val paymentMethod: String = "CASH",
    val itemsJson: String = "[]",
    val currencyDisplayed: String = "ZAR",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Other",
    val amountZar: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreDebtorRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val amountZar: Double = 0.0,
    val note: String = "",
    val settled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStokvelRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val circleName: String = "",
    val amountZar: Double = 0.0,
    val cycleMonth: String = "",
    val status: String = "PAID",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLoanRecord(
    @DocumentId val id: String = "",
    val borrowerId: String = "",
    val amountZar: Double = 0.0,
    val purpose: String = "",
    val durationDays: Int = 30,
    val repaymentType: String = "",
    val dailyAmountZar: Double = 0.0,
    val avgDailySalesZar: Double = 0.0,
    val inventoryValueZar: Double = 0.0,
    val trustScore: Int = 0,
    val hasVoicePitch: Boolean = false,
    val status: String = "UNDER_REVIEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreComplianceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stageKey: String = "",
    val title: String = "",
    val description: String = "",
    val referenceNumber: String = "",
    val expiryLabel: String = "",
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
