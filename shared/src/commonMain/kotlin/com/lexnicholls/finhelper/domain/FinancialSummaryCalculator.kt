package com.lexnicholls.finhelper.domain

import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.util.MONTH_SHORT_NAMES
import com.lexnicholls.finhelper.util.parseYearMonth

data class FinancialSummary(
    val liquidBalance: Double = 0.0,
    val totalPockets: Double = 0.0,
    val totalCdtsInvested: Double = 0.0,
    val totalUsedCredit: Double = 0.0,
    val totalNetWorth: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlyNetFlow: Double = 0.0
)

fun calculateFinancialSummary(
    accountStates: List<AccountDetailState>,
    cdts: List<CdtItem>,
    monthTransactions: List<Transaction>,
    includeCreditInAvailableBalance: Boolean = false
): FinancialSummary {
    var liquidBalance = 0.0
    var totalPockets = 0.0
    var totalUsedCredit = 0.0

    for (state in accountStates) {
        if (state.account.type == "CREDIT") {
            totalUsedCredit += state.usedCredit
<<<<<<< Updated upstream
        } else {
            liquidBalance += state.accumulatedBalance
            totalPockets += state.pocketsTotal
=======
            totalAvailableCredit += state.availableCredit
            if (includeCreditInAvailableBalance) {
                freeAvailableBalance += maxOf(0.0, state.availableCredit)
            }
        } else {
            liquidBalance += state.accumulatedBalance
            totalPockets += state.pocketsTotal
            val accountFreeBalance = maxOf(0.0, state.accumulatedBalance)
            freeAvailableBalance += accountFreeBalance
>>>>>>> Stashed changes
        }
    }

    val activeCdts = cdts.filter { it.status == "ACTIVE" }
    val totalCdtsInvested = activeCdts.sumOf { it.principalAmount }

    val monthlyIncome = monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val monthlyExpenses = monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val monthlyNetFlow = monthlyIncome - monthlyExpenses

    val totalNetWorth = (liquidBalance + totalPockets + totalCdtsInvested) - totalUsedCredit

    return FinancialSummary(
        liquidBalance = liquidBalance,
        totalPockets = totalPockets,
        totalCdtsInvested = totalCdtsInvested,
        totalUsedCredit = totalUsedCredit,
        totalNetWorth = totalNetWorth,
        monthlyIncome = monthlyIncome,
        monthlyExpenses = monthlyExpenses,
        monthlyNetFlow = monthlyNetFlow
    )
}

data class CategoryExpenseBreakdown(
    val category: String,
    val amount: Double,
    val percentage: Double
)

fun calculateCategoryExpenses(monthTransactions: List<Transaction>): Pair<Double, List<CategoryExpenseBreakdown>> {
    val expenses = monthTransactions.filter { it.type == "EXPENSE" }
    val total = expenses.sumOf { it.amount }
    if (total <= 0.0) return Pair(0.0, emptyList())

    val breakdown = expenses.groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }
        .map { (cat, amt) ->
            CategoryExpenseBreakdown(
                category = cat,
                amount = amt,
                percentage = (amt / total) * 100.0
            )
        }

    return Pair(total, breakdown)
}

data class MonthEvolutionItem(
    val label: String,
    val income: Double,
    val expense: Double
)

fun calculateMonthlyEvolution(
    allTransactions: List<Transaction>,
    currentYear: Int,
    currentMonth: Int,
    monthsCount: Int = 6
): List<MonthEvolutionItem> {
    val list = mutableListOf<MonthEvolutionItem>()
    var y = currentYear
    var m = currentMonth
    for (i in 0 until monthsCount) {
        val label = "${MONTH_SHORT_NAMES[m - 1]} ${y.toString().takeLast(2)}"
        val mTransactions = allTransactions.filter { tx ->
            val ym = parseYearMonth(tx.date)
            ym != null && ym.first == y && ym.second == m
        }
        val inc = mTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        val exp = mTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        list.add(0, MonthEvolutionItem(label, inc, exp))

        if (m == 1) {
            m = 12
            y--
        } else {
            m--
        }
    }
    return list
}
