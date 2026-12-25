package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.IbosDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.IbosRepository
import com.example.domain.model.TrustScoreEngine
import com.example.util.PinHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaunchReadinessTest {

    @Test
    fun `pin hasher uses unique random salt and verifies legacy hashes`() {
        val hashA = PinHasher.hashPin("4821")
        val hashB = PinHasher.hashPin("4821")
        assertNotEquals(hashA, hashB)
        assertTrue(hashA.startsWith("pbkdf2$"))
        assertTrue(PinHasher.verifyPin("4821", hashA))
        assertFalse(PinHasher.verifyPin("0000", hashA))
        assertFalse(PinHasher.needsRehash(hashA))

        val legacyHash = MessageDigest.getInstance("SHA-256")
            .digest("IBOS_SALT:4821".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(PinHasher.verifyPin("4821", legacyHash))
        assertTrue(PinHasher.needsRehash(legacyHash))
    }

    @Test
    fun `trust score engine starts clean at baseline and rewards real activity`() {
        val empty = TrustScoreEngine.calculate(
            salesCount = 0,
            totalRevenueZar = 0.0,
            expenseCount = 0,
            inventoryCount = 0,
            settledDebtorsCount = 0,
            totalDebtorsCount = 0,
            stokvelContributionCount = 0,
            complianceCompleted = 0,
            complianceTotal = 4
        )
        assertEquals(0, empty.communityTrustScore)
        assertEquals(300, empty.creditScore)
        assertEquals(0.0, empty.preApprovedLimitZar, 0.001)
        assertTrue(empty.endorsements.isEmpty())

        val active = TrustScoreEngine.calculate(
            salesCount = 6,
            totalRevenueZar = 12_000.0,
            expenseCount = 4,
            inventoryCount = 5,
            settledDebtorsCount = 2,
            totalDebtorsCount = 2,
            stokvelContributionCount = 3,
            complianceCompleted = 4,
            complianceTotal = 4
        )
        assertTrue(active.communityTrustScore >= 80)
        assertTrue(active.creditScore >= 740)
        assertTrue(active.preApprovedLimitZar > 0.0)
        assertEquals(4, active.endorsements.size)
        assertEquals(100, active.compliancePercent)
    }

    @Test
    fun `repository creates clean account, rejects removed demo shortcut, updates compliance, and deletes all user data`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, IbosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val prefs = SessionPreferences(context)
            val repo = IbosRepository(context, db, prefs)

            // Removed demo login shortcut should fail when no account exists
            val demoAttempt = repo.signIn("demo@ibos.africa", "1234", keepActive = false)
            assertTrue(demoAttempt.isFailure)

            val created = repo.createAccount(
                fullName = "Nomsa Dube",
                businessName = "Dube Fresh Market",
                phone = "0825551234",
                email = "nomsa@example.co.za",
                pin = "2468",
                category = "Fresh Produce"
            ).getOrThrow()

            // Verify zero fake inventory or debtors auto-seeded
            assertTrue(db.inventoryDao().getAll(created.id).isEmpty())
            assertTrue(db.debtorDao().getAll(created.id).isEmpty())
            assertTrue(db.saleDao().observeAll(created.id).first().isEmpty())

            // Verify 4 unchecked compliance milestones initialized
            val milestones = db.complianceDao().getAll(created.id)
            assertEquals(4, milestones.size)
            assertTrue(milestones.none { it.completed })

            // Update one compliance milestone and confirm persistence
            val firstMilestone = milestones.first()
            repo.updateComplianceMilestone(created.id, firstMilestone.id, true, "LED-2026-01", "Dec 2027")
            val updated = db.complianceDao().getAll(created.id).first { it.id == firstMilestone.id }
            assertTrue(updated.completed)
            assertEquals("LED-2026-01", updated.referenceNumber)

            // Record SKU, expense, debtor, stokvel, and loan
            repo.addInventorySku(created.id, "Apples", 10.0, 15.0, 20, 5, "bag")
            repo.logExpense(created.id, "Fuel", "Transport", 150.0, "Market run")
            repo.addDebtor(created.id, "Sipho", "0830001111", 40.0, "Tab")
            repo.addStokvelContribution(created.id, 1250.0, "Oct 2026")
            repo.submitLoanApplication(created.id, 2000.0, "Stock", 30, "Weekly EFT", 70.0, 200.0, 200.0, null)

            assertNotNull(db.profileDao().getProfile(created.id))

            // Delete account and verify complete cleanup
            repo.deleteAccount(created.id)

            assertNull(db.profileDao().getProfile(created.id))
            assertTrue(db.inventoryDao().getAll(created.id).isEmpty())
            assertTrue(db.saleDao().observeAll(created.id).first().isEmpty())
            assertTrue(db.expenseDao().observeAll(created.id).first().isEmpty())
            assertTrue(db.debtorDao().getAll(created.id).isEmpty())
            assertTrue(db.stokvelDao().observeAll(created.id).first().isEmpty())
            assertTrue(db.loanDao().observeAll(created.id).first().isEmpty())
            assertTrue(db.complianceDao().getAll(created.id).isEmpty())
            assertNull(repo.getActiveUserId())
        } finally {
            db.close()
        }
    }
}
