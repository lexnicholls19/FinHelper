package com.lexnicholls.finhelper.domain

import com.lexnicholls.finhelper.PersonalDebt
import com.lexnicholls.finhelper.ScheduledPayment
import kotlinx.serialization.Serializable

@Serializable
enum class DebtCategory(val displayName: String) {
    MICROCREDIT("Microcrédito"),
    CREDIT_CARD("Tarjeta de Crédito"),
    BANK_LOAN("Crédito Bancario"),
    PERSONAL("Personal / Familiar");

    companion object {
        fun fromString(str: String?): DebtCategory {
            if (str.isNullOrBlank()) return PERSONAL
            return entries.firstOrNull {
                it.name.equals(str, ignoreCase = true) ||
                it.displayName.equals(str, ignoreCase = true)
            } ?: PERSONAL
        }
    }
}

@Serializable
enum class ObligationSourceType {
    ACCOUNT_CREDIT,
    PERSONAL_DEBT,
    SCHEDULED_PAYMENT
}

@Serializable
data class UnifiedDebtObligation(
    val id: String,
    val originalId: String,
    val sourceType: ObligationSourceType,
    val name: String,
    val currentBalance: Double,
    val interestRateEA: Double = 0.0,
    val minimumMonthlyPayment: Long = 0L,
    val debtCategory: DebtCategory = DebtCategory.PERSONAL,
    val isPaused: Boolean = false,
    val accountName: String = "Bancolombia"
)

fun buildUnifiedObligations(
    accountStates: List<AccountDetailState>,
    personalDebts: List<PersonalDebt>,
    scheduledPayments: List<ScheduledPayment>
): List<UnifiedDebtObligation> {
    val list = mutableListOf<UnifiedDebtObligation>()

    // 1. Credit accounts where type == "CREDIT", with usedCredit > 0
    accountStates.filter { state ->
        val acc = state.account
        acc.type.equals("CREDIT", ignoreCase = true) && state.usedCredit > 0.0
    }.forEach { state ->
        val acc = state.account
        val minPay = if (acc.minimumMonthlyPayment > 0L) acc.minimumMonthlyPayment
        else maxOf(30_000L, (state.usedCredit * 0.05).toLong())
        val cat = if (acc.debtCategory.isNotBlank()) DebtCategory.fromString(acc.debtCategory) else DebtCategory.CREDIT_CARD

        list.add(
            UnifiedDebtObligation(
                id = "acc_${acc.id ?: acc.name}",
                originalId = acc.id?.toString() ?: acc.name,
                sourceType = ObligationSourceType.ACCOUNT_CREDIT,
                name = acc.name,
                currentBalance = state.usedCredit,
                interestRateEA = acc.interestRateEA,
                minimumMonthlyPayment = minPay,
                debtCategory = cat,
                isPaused = acc.isPaused,
                accountName = acc.name
            )
        )
    }

    // 2. Personal debts owed by me ("DEBO" / "OWED_BY_ME" / "DEBT")
    personalDebts.filter { debt ->
        val isOwedByMe = debt.debtType == "DEBO" || debt.debtType == "OWED_BY_ME" || debt.debtType == "DEBT"
        isOwedByMe && !debt.isSettled && debt.remainingAmount > 0.0
    }.forEach { debt ->
        val minPay = if (debt.minimumMonthlyPayment > 0L) debt.minimumMonthlyPayment
        else minOf(debt.remainingAmount.toLong(), 100_000L)
        val cat = DebtCategory.fromString(debt.debtCategory)

        list.add(
            UnifiedDebtObligation(
                id = "pdebt_${debt.id ?: debt.personName}",
                originalId = debt.id ?: "",
                sourceType = ObligationSourceType.PERSONAL_DEBT,
                name = "Deuda: ${debt.personName}${if (!debt.description.isNullOrBlank()) " (${debt.description})" else ""}",
                currentBalance = debt.remainingAmount,
                interestRateEA = debt.interestRateEA,
                minimumMonthlyPayment = minPay,
                debtCategory = cat,
                isPaused = debt.isPaused,
                accountName = "Efectivo"
            )
        )
    }

    // 3. Scheduled payments marked as debt/credit or with interest/min payment
    scheduledPayments.filter { p ->
        p.isCreditCardBill || p.minimumMonthlyPayment > 0L || p.interestRateEA > 0.0 || p.type == "EXPENSE"
    }.filter { p ->
        // Exclude if already represented by a credit account with same name
        val isCreditAcc = accountStates.any { it.account.name.equals(p.title, ignoreCase = true) && it.account.type.equals("CREDIT", ignoreCase = true) }
        !isCreditAcc && p.amount > 0.0
    }.forEach { p ->
        val minPay = if (p.minimumMonthlyPayment > 0L) p.minimumMonthlyPayment else p.amount.toLong()
        val cat = if (p.isCreditCardBill) DebtCategory.CREDIT_CARD else DebtCategory.fromString(p.debtCategory)

        list.add(
            UnifiedDebtObligation(
                id = "sched_${p.id ?: p.title}",
                originalId = p.id?.toString() ?: "",
                sourceType = ObligationSourceType.SCHEDULED_PAYMENT,
                name = p.title,
                currentBalance = p.amount,
                interestRateEA = p.interestRateEA,
                minimumMonthlyPayment = minPay,
                debtCategory = cat,
                isPaused = p.isPaused,
                accountName = p.account
            )
        )
    }

    return list
}
