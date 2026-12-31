package com.lexnicholls.finhelper.domain

import kotlinx.serialization.Serializable
import kotlin.math.pow

@Serializable
enum class PayoffStrategy(val displayName: String, val description: String) {
    HYBRID_CO(
        "Híbrido CO",
        "Estrategia optimizada para Colombia: Prioriza deudas con interés por Tasa E.A. descendente y luego por Saldo menor."
    ),
    AVALANCHE(
        "Avalancha",
        "Prioriza estrictamente deudas con mayor Tasa E.A. (ahorra el máximo de intereses)."
    ),
    SNOWBALL(
        "Bola de Nieve",
        "Prioriza deudas de menor saldo a mayor (psicológicamente motivador)."
    )
}

@Serializable
enum class ObligationAttackStatus {
    IN_ATTACK,
    PAYING_MINIMUM,
    PAUSED,
    PAID_OFF
}

@Serializable
data class ObligationMonthlyDetail(
    val obligationId: String,
    val name: String,
    val startingBalance: Double,
    val interestCharged: Double,
    val minimumPayment: Double,
    val extraPayment: Double,
    val totalPaymentThisMonth: Double,
    val endingBalance: Double,
    val status: ObligationAttackStatus
)

@Serializable
data class MonthlyPlanSnapshot(
    val monthIndex: Int,
    val monthIso: String,
    val targetInAttackName: String,
    val totalPaymentMonth: Long,
    val totalCapitalPaid: Long,
    val totalInterestMonth: Long,
    val totalRemainingBalance: Long,
    val debtsPaidOffThisMonth: List<String>,
    val obligationDetails: List<ObligationMonthlyDetail>
)

@Serializable
data class DebtPayoffSummaryItem(
    val obligation: UnifiedDebtObligation,
    val status: ObligationAttackStatus,
    val assignedMonthlyPayment: Long,
    val extraMonthlyPayment: Long,
    val projectedPayoffMonthIso: String,
    val totalInterestToPay: Long
)

@Serializable
data class DebtPlanSimulationResult(
    val totalMonthlyBudget: Long,
    val strategy: PayoffStrategy,
    val activeObligationsCount: Int,
    val pausedObligationsCount: Int,
    val totalInitialDebt: Long,
    val minimumBudgetRequired: Long,
    val extraPaymentBudget: Long,
    val debtFreeDateIso: String,
    val totalMonthsToDebtFree: Int,
    val totalInterestPaid: Long,
    val totalInterestSaved: Long,
    val monthlySnapshots: List<MonthlyPlanSnapshot>,
    val projectedDebtSummaries: List<DebtPayoffSummaryItem>
)

/**
 * Motor de simulación en cascada para plan de pagos de deudas.
 */
fun simulateDebtPayoff(
    obligations: List<UnifiedDebtObligation>,
    totalMonthlyBudget: Long,
    strategy: PayoffStrategy = PayoffStrategy.HYBRID_CO,
    startDateIso: String = "2026-04"
): DebtPlanSimulationResult {
    if (obligations.isEmpty()) {
        return DebtPlanSimulationResult(
            totalMonthlyBudget = totalMonthlyBudget,
            strategy = strategy,
            activeObligationsCount = 0,
            pausedObligationsCount = 0,
            totalInitialDebt = 0L,
            minimumBudgetRequired = 0L,
            extraPaymentBudget = 0L,
            debtFreeDateIso = startDateIso,
            totalMonthsToDebtFree = 0,
            totalInterestPaid = 0L,
            totalInterestSaved = 0L,
            monthlySnapshots = emptyList(),
            projectedDebtSummaries = emptyList()
        )
    }

    val pausedList = obligations.filter { it.isPaused || it.currentBalance <= 0.0 }
    val activeList = obligations.filter { !it.isPaused && it.currentBalance > 0.0 }

    val sortedActive = when (strategy) {
        PayoffStrategy.HYBRID_CO -> {
            val withInterest = activeList.filter { it.interestRateEA > 0.0 }
                .sortedWith(compareByDescending<UnifiedDebtObligation> { it.interestRateEA }.thenBy { it.currentBalance })
            val zeroInterest = activeList.filter { it.interestRateEA <= 0.0 }
                .sortedBy { it.currentBalance }
            withInterest + zeroInterest
        }
        PayoffStrategy.AVALANCHE -> {
            activeList.sortedWith(compareByDescending<UnifiedDebtObligation> { it.interestRateEA }.thenBy { it.currentBalance })
        }
        PayoffStrategy.SNOWBALL -> {
            activeList.sortedWith(compareBy<UnifiedDebtObligation> { it.currentBalance }.thenByDescending { it.interestRateEA })
        }
    }

    val minimumBudgetRequired = sortedActive.sumOf { it.minimumMonthlyPayment }
    val effectiveBudget = maxOf(totalMonthlyBudget, minimumBudgetRequired)
    val totalInitialDebt = obligations.sumOf { it.currentBalance }.toLong()

    class SimDebtState(
        val obligation: UnifiedDebtObligation,
        var currentBalance: Double
    ) {
        var totalInterestPaid: Double = 0.0
        var payoffMonthIso: String = ""
        var isPaidOff: Boolean = currentBalance <= 0.0
    }

    val debtStates = sortedActive.map { SimDebtState(it, it.currentBalance) }

    val snapshots = mutableListOf<MonthlyPlanSnapshot>()
    val (startYear, startMonth) = parseIsoYearMonth(startDateIso)
    var currYear = startYear
    var currMonth = startMonth

    var monthIndex = 0
    val maxMonthsLimit = 240

    while (debtStates.any { !it.isPaidOff } && monthIndex < maxMonthsLimit) {
        monthIndex++
        val monthIso = formatIsoYearMonth(currYear, currMonth)

        val unpaids = debtStates.filter { !it.isPaidOff }
        val targetInAttack = unpaids.firstOrNull()

        var availableMonthlyCash = effectiveBudget.toDouble()
        var monthTotalInterest = 0.0
        var monthTotalCapital = 0.0
        val monthPaidOffNames = mutableListOf<String>()
        val monthDetails = mutableListOf<ObligationMonthlyDetail>()

        val monthInterestMap = mutableMapOf<SimDebtState, Double>()
        unpaids.forEach { d ->
            val rateEA = d.obligation.interestRateEA
            val monthlyRate = if (rateEA > 0.0) (1.0 + rateEA / 100.0).pow(1.0 / 12.0) - 1.0 else 0.0
            val interest = d.currentBalance * monthlyRate
            monthInterestMap[d] = interest
            d.totalInterestPaid += interest
            monthTotalInterest += interest
        }

        val minPayMap = mutableMapOf<SimDebtState, Double>()
        unpaids.forEach { d ->
            val interest = monthInterestMap[d] ?: 0.0
            val balanceWithInterest = d.currentBalance + interest
            val minPay = minOf(d.obligation.minimumMonthlyPayment.toDouble(), balanceWithInterest)
            minPayMap[d] = minPay
            availableMonthlyCash -= minPay
        }

        var extraCash = maxOf(0.0, availableMonthlyCash)

        unpaids.forEach { d ->
            val startingBal = d.currentBalance
            val interest = monthInterestMap[d] ?: 0.0
            val minPay = minPayMap[d] ?: 0.0

            val isTarget = (d == targetInAttack)
            var extraForDebt = 0.0

            if (isTarget && extraCash > 0.0) {
                val remNeeded = (startingBal + interest) - minPay
                extraForDebt = minOf(extraCash, maxOf(0.0, remNeeded))
                extraCash -= extraForDebt
            }

            val totalPaymentForDebt = minPay + extraForDebt
            val capitalPaid = maxOf(0.0, totalPaymentForDebt - interest)
            val newBal = maxOf(0.0, startingBal + interest - totalPaymentForDebt)

            d.currentBalance = newBal
            monthTotalCapital += capitalPaid

            if (newBal <= 0.01) {
                d.currentBalance = 0.0
                d.isPaidOff = true
                d.payoffMonthIso = monthIso
                monthPaidOffNames.add(d.obligation.name)
            }

            val status = when {
                d.isPaidOff -> ObligationAttackStatus.PAID_OFF
                isTarget -> ObligationAttackStatus.IN_ATTACK
                else -> ObligationAttackStatus.PAYING_MINIMUM
            }

            monthDetails.add(
                ObligationMonthlyDetail(
                    obligationId = d.obligation.id,
                    name = d.obligation.name,
                    startingBalance = startingBal,
                    interestCharged = interest,
                    minimumPayment = minPay,
                    extraPayment = extraForDebt,
                    totalPaymentThisMonth = totalPaymentForDebt,
                    endingBalance = d.currentBalance,
                    status = status
                )
            )
        }

        pausedList.forEach { p ->
            monthDetails.add(
                ObligationMonthlyDetail(
                    obligationId = p.id,
                    name = p.name,
                    startingBalance = p.currentBalance,
                    interestCharged = 0.0,
                    minimumPayment = 0.0,
                    extraPayment = 0.0,
                    totalPaymentThisMonth = 0.0,
                    endingBalance = p.currentBalance,
                    status = ObligationAttackStatus.PAUSED
                )
            )
        }

        val totalRemaining = debtStates.sumOf { it.currentBalance }.toLong() + pausedList.sumOf { it.currentBalance }.toLong()

        snapshots.add(
            MonthlyPlanSnapshot(
                monthIndex = monthIndex,
                monthIso = monthIso,
                targetInAttackName = targetInAttack?.obligation?.name ?: "Ninguna (Deudas liquidadas)",
                totalPaymentMonth = (effectiveBudget - maxOf(0.0, extraCash)).toLong(),
                totalCapitalPaid = monthTotalCapital.toLong(),
                totalInterestMonth = monthTotalInterest.toLong(),
                totalRemainingBalance = totalRemaining,
                debtsPaidOffThisMonth = monthPaidOffNames,
                obligationDetails = monthDetails
            )
        )

        currMonth++
        if (currMonth > 12) {
            currMonth = 1
            currYear++
        }
    }

    val debtFreeDateIso = snapshots.lastOrNull()?.monthIso ?: startDateIso
    val totalInterestPaid = debtStates.sumOf { it.totalInterestPaid }.toLong()

    val baselineInterest = calculateBaselineInterest(sortedActive)
    val totalInterestSaved = maxOf(0L, baselineInterest - totalInterestPaid)

    val projectedSummaries = debtStates.map { d ->
        val firstSnapshot = snapshots.firstOrNull()
        val detailInFirst = firstSnapshot?.obligationDetails?.firstOrNull { it.obligationId == d.obligation.id }
        val status = detailInFirst?.status ?: if (d.isPaidOff) ObligationAttackStatus.PAID_OFF else ObligationAttackStatus.PAYING_MINIMUM

        DebtPayoffSummaryItem(
            obligation = d.obligation,
            status = status,
            assignedMonthlyPayment = (detailInFirst?.totalPaymentThisMonth ?: d.obligation.minimumMonthlyPayment.toDouble()).toLong(),
            extraMonthlyPayment = (detailInFirst?.extraPayment ?: 0.0).toLong(),
            projectedPayoffMonthIso = if (d.payoffMonthIso.isNotBlank()) d.payoffMonthIso else debtFreeDateIso,
            totalInterestToPay = d.totalInterestPaid.toLong()
        )
    } + pausedList.map { p ->
        DebtPayoffSummaryItem(
            obligation = p,
            status = ObligationAttackStatus.PAUSED,
            assignedMonthlyPayment = 0L,
            extraMonthlyPayment = 0L,
            projectedPayoffMonthIso = "Pausado",
            totalInterestToPay = 0L
        )
    }

    return DebtPlanSimulationResult(
        totalMonthlyBudget = effectiveBudget,
        strategy = strategy,
        activeObligationsCount = sortedActive.size,
        pausedObligationsCount = pausedList.size,
        totalInitialDebt = totalInitialDebt,
        minimumBudgetRequired = minimumBudgetRequired,
        extraPaymentBudget = maxOf(0L, effectiveBudget - minimumBudgetRequired),
        debtFreeDateIso = debtFreeDateIso,
        totalMonthsToDebtFree = monthIndex,
        totalInterestPaid = totalInterestPaid,
        totalInterestSaved = totalInterestSaved,
        monthlySnapshots = snapshots,
        projectedDebtSummaries = projectedSummaries
    )
}

private fun calculateBaselineInterest(activeList: List<UnifiedDebtObligation>): Long {
    var totalInterest = 0.0
    val maxMonths = 240

    activeList.forEach { debt ->
        var bal = debt.currentBalance
        val rateEA = debt.interestRateEA
        val monthlyRate = if (rateEA > 0.0) (1.0 + rateEA / 100.0).pow(1.0 / 12.0) - 1.0 else 0.0
        val minPay = maxOf(30_000.0, debt.minimumMonthlyPayment.toDouble())

        var m = 0
        while (bal > 0.0 && m < maxMonths) {
            m++
            val interest = bal * monthlyRate
            totalInterest += interest
            val balWithInterest = bal + interest
            val pay = minOf(minPay, balWithInterest)
            bal = maxOf(0.0, balWithInterest - pay)
        }
    }

    return totalInterest.toLong()
}

private fun parseIsoYearMonth(iso: String): Pair<Int, Int> {
    val parts = iso.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 4
    return Pair(y, m)
}

private fun formatIsoYearMonth(year: Int, month: Int): String {
    return "$year-${month.toString().padStart(2, '0')}"
}
