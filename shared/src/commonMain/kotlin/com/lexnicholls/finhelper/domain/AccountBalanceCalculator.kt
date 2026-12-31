package com.lexnicholls.finhelper.domain

import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.util.getEndOfMonthDate
import com.lexnicholls.finhelper.util.parseYearMonth

val AccountItem.isCredit: Boolean
    get() = type.trim().equals("CREDIT", ignoreCase = true) ||
            type.trim().equals("CREDITO", ignoreCase = true) ||
            type.trim().equals("CRÉDITO", ignoreCase = true) ||
            name.contains("crédito", ignoreCase = true) ||
            name.contains("credito", ignoreCase = true)

fun getAccountItemForName(name: String, accountItems: List<AccountItem>, userEmail: String): AccountItem {
    val found = accountItems.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }
    if (found != null) {
        return if (found.ownerEmail.isBlank()) found.copy(ownerEmail = userEmail) else found
    }
    val isCredit = name.contains("crédito", ignoreCase = true) || name.contains("credito", ignoreCase = true)
    return AccountItem(
        ownerEmail = userEmail,
        name = name,
        type = if (isCredit) "CREDIT" else "DEBIT",
        creditLimit = 0.0
    )
}

data class AccountDetailState(
    val account: AccountItem,
    val accumulatedBalance: Double = 0.0,
    val usedCredit: Double = 0.0,
    val availableCredit: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlyTransfersIn: Double = 0.0,
    val monthlyTransfersOut: Double = 0.0,
    val pockets: List<AccountPocket> = emptyList(),
    val pocketsTotal: Double = 0.0,
    val totalWithPockets: Double = accumulatedBalance + pocketsTotal
)

fun calculateAccountDetails(
    accountItem: AccountItem,
    allTransactions: List<Transaction>,
    year: Int,
    month: Int,
    pocketsForAccount: List<AccountPocket> = emptyList()
): AccountDetailState {
    val nameTrimmed = accountItem.name.trim()
    val endMonthStr = getEndOfMonthDate(year, month).trim()
    val startDate = accountItem.balanceStartDate.trim()

    val historicalTxs = allTransactions.filter { tx ->
        val txDate = tx.date.trim()
        val matchEnd = txDate <= endMonthStr
        val matchStart = startDate.isBlank() || txDate >= startDate
        matchEnd && matchStart
    }
    val monthTxs = allTransactions.filter { tx ->
        val ym = parseYearMonth(tx.date)
        ym != null && ym.first == year && ym.second == month
    }

    val pocketsTotal = pocketsForAccount.sumOf { it.balance }
    val isCredit = accountItem.isCredit

    if (isCredit) {
        var historicalExpenses = 0.0
        var historicalAbonos = 0.0

        for (tx in historicalTxs) {
            if (tx.category.trim().equals("Bolsillos", ignoreCase = true)) continue
            val isSrc = tx.account.trim().equals(nameTrimmed, ignoreCase = true)
            val destAcc = tx.destinationAccount ?: tx.toAccount
            val isDest = destAcc?.trim()?.equals(nameTrimmed, ignoreCase = true) == true

            when (tx.type) {
                "EXPENSE" -> if (isSrc) historicalExpenses += tx.amount
                "INCOME" -> if (isSrc) historicalAbonos += tx.amount
                "TRANSFER" -> {
                    if (isSrc) historicalExpenses += tx.amount
                    if (isDest) historicalAbonos += tx.amount
                }
            }
        }

        var mExpenses = 0.0
        var mAbonos = 0.0

        for (tx in monthTxs) {
            if (tx.category.trim().equals("Bolsillos", ignoreCase = true)) continue
            val isSrc = tx.account.trim().equals(nameTrimmed, ignoreCase = true)
            val destAcc = tx.destinationAccount ?: tx.toAccount
            val isDest = destAcc?.trim()?.equals(nameTrimmed, ignoreCase = true) == true

            when (tx.type) {
                "EXPENSE" -> if (isSrc) mExpenses += tx.amount
                "INCOME" -> if (isSrc) mAbonos += tx.amount
                "TRANSFER" -> {
                    if (isSrc) mExpenses += tx.amount
                    if (isDest) mAbonos += tx.amount
                }
            }
        }

        val calculatedUsed = maxOf(0.0, accountItem.initialBalance + historicalExpenses - historicalAbonos)
        val monthlyUnpaid = maxOf(0.0, mExpenses - mAbonos)
        val usedCredit = maxOf(calculatedUsed, monthlyUnpaid)
        val availableCredit = maxOf(0.0, accountItem.creditLimit - usedCredit)

        return AccountDetailState(
            account = accountItem,
            accumulatedBalance = 0.0,
            usedCredit = usedCredit,
            availableCredit = availableCredit,
            monthlyIncome = mAbonos,
            monthlyExpenses = mExpenses,
            pockets = emptyList(),
            pocketsTotal = 0.0
        )
    } else {
        var rawAccountBalance = accountItem.initialBalance
        for (tx in historicalTxs) {
            if (tx.category.trim().equals("Bolsillos", ignoreCase = true)) continue
            val isSrc = tx.account.trim().equals(nameTrimmed, ignoreCase = true)
            val destAcc = tx.destinationAccount ?: tx.toAccount
            val isDest = destAcc?.trim()?.equals(nameTrimmed, ignoreCase = true) == true

            when (tx.type) {
                "INCOME" -> if (isSrc) rawAccountBalance += tx.amount
                "EXPENSE" -> if (isSrc) rawAccountBalance -= tx.amount
                "TRANSFER" -> {
                    if (isSrc) rawAccountBalance -= tx.amount
                    if (isDest) rawAccountBalance += tx.amount
                }
            }
        }

        var mIncome = 0.0
        var mExpense = 0.0
        var mTransIn = 0.0
        var mTransOut = 0.0

        for (tx in monthTxs) {
            if (tx.category.trim().equals("Bolsillos", ignoreCase = true)) continue
            val isSrc = tx.account.trim().equals(nameTrimmed, ignoreCase = true)
            val destAcc = tx.destinationAccount ?: tx.toAccount
            val isDest = destAcc?.trim()?.equals(nameTrimmed, ignoreCase = true) == true

            when (tx.type) {
                "INCOME" -> if (isSrc) mIncome += tx.amount
                "EXPENSE" -> if (isSrc) mExpense += tx.amount
                "TRANSFER" -> {
                    if (isSrc) mTransOut += tx.amount
                    if (isDest) mTransIn += tx.amount
                }
            }
        }

        val freeAvailableBalance = rawAccountBalance - pocketsTotal

        return AccountDetailState(
            account = accountItem,
            accumulatedBalance = freeAvailableBalance,
            monthlyIncome = mIncome,
            monthlyExpenses = mExpense,
            monthlyTransfersIn = mTransIn,
            monthlyTransfersOut = mTransOut,
            pockets = pocketsForAccount,
            pocketsTotal = pocketsTotal,
            totalWithPockets = rawAccountBalance
        )
    }
}
