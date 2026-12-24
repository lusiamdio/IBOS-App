package com.example.sync

import com.example.data.local.DebtorEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.InventoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StokvelContributionEntity
import com.example.domain.model.SyncActionType
import org.json.JSONArray
import org.json.JSONObject

data class SyncEnvelope(
    val actionType: SyncActionType,
    val targetTable: String,
    val recordId: String,
    val payloadJson: String
)

object SyncPayloadSerializer {

    fun serializeProfile(profile: ProfileEntity): SyncEnvelope {
        val json = JSONObject().apply {
            put("id", profile.id)
            put("business_name", profile.businessName)
            put("phone", profile.phone)
            put("full_name", profile.fullName)
            put("category", profile.category)
            put("region", profile.region)
            put("operator_code", profile.operatorCode)
            put("updated_at", profile.updatedAt)
        }
        return SyncEnvelope(SyncActionType.PROFILE_UPDATE, "profiles", profile.id, json.toString())
    }

    fun serializeInventory(item: InventoryEntity, isNew: Boolean): SyncEnvelope {
        val data = JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("cost_price_zar", item.costPriceZar)
            put("selling_price_zar", item.sellingPriceZar)
            put("quantity", item.quantity)
            put("low_stock_threshold", item.lowStockThreshold)
            put("unit", item.unit)
        }
        val root = JSONObject().apply {
            put("id", item.id)
            put("user_id", item.userId)
            put("data", data)
            put("created_at", item.createdAt)
        }
        return SyncEnvelope(
            if (isNew) SyncActionType.INVENTORY_ADD else SyncActionType.INVENTORY_UPDATE,
            "inventory",
            item.id,
            root.toString()
        )
    }

    fun serializeSale(sale: SaleEntity): SyncEnvelope {
        val data = JSONObject().apply {
            put("total_zar", sale.totalZar)
            put("item_count", sale.itemCount)
            put("payment_method", sale.paymentMethod)
            put("items", sale.itemsJson)
            put("currency_displayed", sale.currencyDisplayed)
        }
        val root = JSONObject().apply {
            put("id", sale.id)
            put("user_id", sale.userId)
            put("data", data)
            put("created_at", sale.createdAt)
        }
        return SyncEnvelope(SyncActionType.SALE_CREATE, "sales", sale.id, root.toString())
    }

    fun serializeExpense(expense: ExpenseEntity): SyncEnvelope {
        val data = JSONObject().apply {
            put("title", expense.title)
            put("category", expense.category)
            put("amount_zar", expense.amountZar)
            put("notes", expense.notes)
        }
        val root = JSONObject().apply {
            put("id", expense.id)
            put("user_id", expense.userId)
            put("data", data)
            put("created_at", expense.createdAt)
        }
        return SyncEnvelope(SyncActionType.EXPENSE_CREATE, "expenses", expense.id, root.toString())
    }

    fun serializeLoan(loan: LoanEntity): SyncEnvelope {
        val root = JSONObject().apply {
            put("loan_id", loan.loanId)
            put("borrower_id", loan.borrowerId)
            put("amount", loan.amountZar)
            put("purpose", loan.purpose)
            put("duration_days", loan.durationDays)
            put("repayment_type", loan.repaymentType)
            put("daily_amount", loan.dailyAmountZar)
            put("avg_daily_sales", loan.avgDailySalesZar)
            put("inventory_value", loan.inventoryValueZar)
            put("trust_score", loan.trustScore)
            put("status", loan.status)
            put("created_at", loan.createdAt)
            put("updated_at", loan.updatedAt)
        }
        return SyncEnvelope(SyncActionType.LOAN_CREATE, "loans", loan.loanId, root.toString())
    }

    fun serializeStokvelContribution(item: StokvelContributionEntity): SyncEnvelope {
        val data = JSONObject().apply {
            put("circle_name", item.circleName)
        }
        val root = JSONObject().apply {
            put("id", item.id)
            put("user_id", item.userId)
            put("amount", item.amountZar)
            put("cycle_month", item.cycleMonth)
            put("status", item.status)
            put("data", data)
            put("created_at", item.createdAt)
        }
        return SyncEnvelope(
            SyncActionType.STOKVEL_CONTRIBUTION,
            "stokvel_contributions",
            item.id,
            root.toString()
        )
    }

    fun serializeDebtors(userId: String, debtors: List<DebtorEntity>): SyncEnvelope {
        val arr = JSONArray()
        debtors.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("customer_name", d.customerName)
                put("phone", d.phone)
                put("amount_zar", d.amountZar)
                put("note", d.note)
                put("settled", d.settled)
            })
        }
        val root = JSONObject().apply {
            put("user_id", userId)
            put("records", arr)
            put("updated_at", System.currentTimeMillis())
        }
        return SyncEnvelope(SyncActionType.DEBTORS_UPDATE, "debtors", userId, root.toString())
    }
}
