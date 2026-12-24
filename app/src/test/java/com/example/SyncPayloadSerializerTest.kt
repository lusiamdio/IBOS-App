package com.example

import com.example.data.local.DebtorEntity
import com.example.data.local.SaleEntity
import com.example.data.local.StokvelContributionEntity
import com.example.domain.model.SyncActionType
import com.example.sync.SyncPayloadSerializer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SyncPayloadSerializerTest {

    @Test
    fun serializeSale_producesValidJsonEnvelope() {
        val sale = SaleEntity("sale_1", "u1", 125.50, 3, "CASH", "[]", "ZAR", 1000L)
        val env = SyncPayloadSerializer.serializeSale(sale)
        assertEquals(SyncActionType.SALE_CREATE, env.actionType)
        assertEquals("sales", env.targetTable)
        val json = JSONObject(env.payloadJson)
        assertEquals("sale_1", json.getString("id"))
        assertEquals(125.50, json.getJSONObject("data").getDouble("total_zar"), 0.001)
    }

    @Test
    fun serializeStokvelContribution_setsTableAndAmount() {
        val c = StokvelContributionEntity("stk_1", "u1", "Gauteng Traders Circle #4", 1250.0, "Oct 2026", "PAID", 2000L)
        val env = SyncPayloadSerializer.serializeStokvelContribution(c)
        assertEquals(SyncActionType.STOKVEL_CONTRIBUTION, env.actionType)
        assertEquals("stokvel_contributions", env.targetTable)
        val json = JSONObject(env.payloadJson)
        assertEquals(1250.0, json.getDouble("amount"), 0.001)
    }

    @Test
    fun serializeDebtors_encodesRecordsArray() {
        val debtors = listOf(
            DebtorEntity("d1", "u1", "Sipho", "073", 50.0, "Tab", false, 3000L),
            DebtorEntity("d2", "u1", "Mama Joy", "084", 120.0, "Groceries", true, 3000L)
        )
        val env = SyncPayloadSerializer.serializeDebtors("u1", debtors)
        assertEquals(SyncActionType.DEBTORS_UPDATE, env.actionType)
        val json = JSONObject(env.payloadJson)
        assertEquals(2, json.getJSONArray("records").length())
    }
}
