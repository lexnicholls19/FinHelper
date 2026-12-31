package com.lexnicholls.finhelper.domain

import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.Transaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinancialDomainTest {

    @Test
    fun testAccountBalanceAndPocketsCalculation() {
        val account = AccountItem(
            id = 1L,
            ownerEmail = "test@example.com",
            name = "Bancolombia",
            type = "DEBIT",
            initialBalance = 1000.0
        )

        val txs = listOf(
            Transaction(id = 1L, description = "Salario", amount = 500.0, category = "Nómina", type = "INCOME", account = "Bancolombia", date = "2026-03-01"),
            Transaction(id = 2L, description = "Mercado", amount = 200.0, category = "Mercado", type = "EXPENSE", account = "Bancolombia", date = "2026-03-05")
        )

        val pockets = listOf(
            AccountPocket(id = 10L, accountId = 1L, name = "Ahorro Viaje", balance = 300.0),
            AccountPocket(id = 11L, accountId = 1L, name = "Emergencia", balance = 200.0)
        )

        val state = calculateAccountDetails(account, txs, 2026, 3, pockets)

        assertEquals(800.0, state.accumulatedBalance)  // (1000 + 500 - 200) - 500 = 800 free balance
        assertEquals(500.0, state.pocketsTotal)        // 300 + 200 = 500
        assertEquals(1300.0, state.totalWithPockets)   // 800 + 500 = 1300 total account balance
        assertEquals(500.0, state.monthlyIncome)
        assertEquals(200.0, state.monthlyExpenses)
    }

    @Test
    fun testFinancialSummary() {
        val debitAcc = AccountItem(id = 1L, ownerEmail = "a@b.com", name = "Nequi", type = "DEBIT", initialBalance = 0.0)
        val debitState = calculateAccountDetails(
            debitAcc,
            listOf(Transaction(amount = 1000.0, type = "INCOME", account = "Nequi", date = "2026-03-01")),
            2026, 3,
            listOf(AccountPocket(balance = 200.0))
        )

        val cdts = listOf(
            CdtItem(id = 1L, name = "CDT Lulo", principalAmount = 500.0, annualRate = 10.0, termDays = 90, startDate = "2026-01-01", endDate = "2026-04-01", status = "ACTIVE")
        )

        val monthTxs = listOf(
            Transaction(amount = 1000.0, type = "INCOME", date = "2026-03-01"),
            Transaction(amount = 300.0, type = "EXPENSE", date = "2026-03-02")
        )

<<<<<<< Updated upstream
        val summary = calculateFinancialSummary(
            accountStates = listOf(debitState),
=======
        val creditAcc = AccountItem(id = 2L, ownerEmail = "a@b.com", name = "Visa", type = "CREDIT", creditLimit = 2000.0)
        val creditState = calculateAccountDetails(
            creditAcc,
            listOf(Transaction(amount = 500.0, type = "EXPENSE", account = "Visa", date = "2026-03-01")),
            2026, 3
        )

        val summaryDefault = calculateFinancialSummary(
            accountStates = listOf(debitState, creditState),
>>>>>>> Stashed changes
            cdts = cdts,
            monthTransactions = monthTxs
        )

<<<<<<< Updated upstream
        assertEquals(1000.0, summary.liquidBalance)
        assertEquals(200.0, summary.totalPockets)
        assertEquals(500.0, summary.totalCdtsInvested)
        assertEquals(1700.0, summary.totalNetWorth) // 1000 + 200 + 500 = 1700
        assertEquals(1000.0, summary.monthlyIncome)
        assertEquals(300.0, summary.monthlyExpenses)
        assertEquals(700.0, summary.monthlyNetFlow)
=======
        assertEquals(800.0, summaryDefault.liquidBalance)
        assertEquals(200.0, summaryDefault.totalPockets)
        assertEquals(500.0, summaryDefault.totalCdtsInvested)
        assertEquals(500.0, summaryDefault.totalUsedCredit)
        assertEquals(1500.0, creditState.availableCredit)
        assertEquals(1000.0, summaryDefault.totalNetWorth) // (800 + 200 + 500) - 500 = 1000
        assertEquals(800.0, summaryDefault.freeAvailableBalance) // debit liquid balance only by default
        assertEquals(1000.0, summaryDefault.monthlyIncome)
        assertEquals(300.0, summaryDefault.monthlyExpenses)
        assertEquals(700.0, summaryDefault.monthlyNetFlow)

        val summaryWithCredit = calculateFinancialSummary(
            accountStates = listOf(debitState, creditState),
            cdts = cdts,
            monthTransactions = monthTxs,
            includeCreditInAvailableBalance = true
        )
        assertEquals(2300.0, summaryWithCredit.freeAvailableBalance) // (1000 - 200) + 1500 = 2300
>>>>>>> Stashed changes
    }

    @Test
    fun testCdtProgressSummary() {
        val cdtActive = CdtItem(
            id = 1L,
            name = "CDT Nu",
            principalAmount = 1000.0,
            annualRate = 12.0,
            termDays = 365,
            startDate = "2026-01-01",
            endDate = "2026-12-31",
            status = "ACTIVE"
        )

        val summary = calculateCdtProgressSummary(cdtActive, todayIso = "2026-07-02")

        assertTrue(summary.elapsedDays > 0)
        assertTrue(summary.remainingDays > 0)
        assertTrue(summary.progressFraction in 0.0f..1.0f)
        assertFalse(summary.isMatured)
        assertTrue(summary.estimatedReturn > 1000.0)

        val cdtMatured = cdtActive.copy(endDate = "2026-03-01")
        val maturedSummary = calculateCdtProgressSummary(cdtMatured, todayIso = "2026-03-05")

        assertTrue(maturedSummary.isMatured)
        assertEquals(1.0f, maturedSummary.progressFraction)
        assertEquals(0, maturedSummary.remainingDays)
    }
}
