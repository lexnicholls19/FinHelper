package com.lexnicholls.finhelper

import com.lexnicholls.finhelper.domain.AccountDetailState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExcelExporterTest {

    @Test
    fun testGenerateMonthlyExcelWithCompleteData() {
        val monthLabel = "Julio 2026"

        val accountItem1 = AccountItem(id = 1L, ownerEmail = "user@test.com", name = "Nequi", type = "DEBIT", initialBalance = 500.0)
        val accountItem2 = AccountItem(id = 2L, ownerEmail = "user@test.com", name = "Tarjeta de Crédito", type = "CREDIT", creditLimit = 2000.0)

        val pocket1 = AccountPocket(id = 10L, accountId = 1L, name = "Ahorro", balance = 150.0)

        val accountState1 = AccountDetailState(
            account = accountItem1,
            accumulatedBalance = 800.0,
            pockets = listOf(pocket1),
            pocketsTotal = 150.0
        )
        val accountState2 = AccountDetailState(
            account = accountItem2,
            usedCredit = 300.0,
            availableCredit = 1700.0
        )

        val transactions = listOf(
            Transaction(id = 1L, description = "Salario", amount = 1000.0, category = "Nómina", type = "INCOME", account = "Nequi", date = "2026-07-01"),
            Transaction(id = 2L, description = "Supermercado", amount = 200.0, category = "Mercado", type = "EXPENSE", account = "Nequi", date = "2026-07-05"),
            Transaction(id = 3L, description = "Restaurante", amount = 50.0, category = "Restaurantes y Domicilios", type = "EXPENSE", account = "Nequi", date = "2026-07-10")
        )

        val cdts = listOf(
            CdtItem(
                id = 100L,
                name = "CDT Lulo 90d",
                accountName = "Lulo",
                principalAmount = 1000.0,
                annualRate = 10.5,
                termDays = 90,
                startDate = "2026-06-01",
                endDate = "2026-08-30",
                status = "ACTIVE"
            )
        )

        val excelBytes = generateMonthlyExcel(
            monthLabel = monthLabel,
            transactions = transactions,
            accountStates = listOf(accountState1, accountState2),
            cdts = cdts,
            allTransactions = transactions,
            currentYear = 2026,
            currentMonth = 7
        )

        assertNotNull(excelBytes)
        assertTrue(excelBytes.isNotEmpty(), "The generated excel file byte array should not be empty")
        // Check zip header signature: PK\u0003\u0004 (0x50, 0x4B, 0x03, 0x04)
        assertTrue(excelBytes.size > 100, "The generated excel zip size should be greater than 100 bytes")
        assertEquals(0x50.toByte(), excelBytes[0])
        assertEquals(0x4B.toByte(), excelBytes[1])
    }
}
