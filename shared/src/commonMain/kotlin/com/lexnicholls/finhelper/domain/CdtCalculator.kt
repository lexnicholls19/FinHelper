package com.lexnicholls.finhelper.domain

import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.util.calculateCdtEstimatedReturn
import com.lexnicholls.finhelper.util.calculateCdtProgress

data class CdtProgressSummary(
    val cdt: CdtItem,
    val elapsedDays: Int,
    val totalDays: Int,
    val remainingDays: Int,
    val progressFraction: Float,
    val isMatured: Boolean,
    val estimatedReturn: Double,
    val estimatedProfit: Double = maxOf(0.0, estimatedReturn - cdt.principalAmount)
)

fun calculateCdtProgressSummary(
    cdt: CdtItem,
    todayIso: String = todayDateString()
): CdtProgressSummary {
    val progressInfo = calculateCdtProgress(cdt.startDate, cdt.endDate, todayIso)
    val returnVal = calculateCdtEstimatedReturn(cdt.principalAmount, cdt.annualRate, cdt.termDays)
    return CdtProgressSummary(
        cdt = cdt,
        elapsedDays = progressInfo.elapsedDays,
        totalDays = progressInfo.totalDays,
        remainingDays = progressInfo.remainingDays,
        progressFraction = progressInfo.progressFraction,
        isMatured = progressInfo.isMatured,
        estimatedReturn = returnVal,
        estimatedProfit = maxOf(0.0, returnVal - cdt.principalAmount)
    )
}

data class CdtsOverview(
    val activeCdts: List<CdtProgressSummary> = emptyList(),
    val totalInvested: Double = 0.0,
    val totalProjectedReturn: Double = 0.0,
    val totalProjectedProfit: Double = 0.0
)

fun calculateCdtsOverview(
    cdts: List<CdtItem>,
    todayIso: String = todayDateString()
): CdtsOverview {
    val activeCdts = cdts.filter { it.status == "ACTIVE" }.map { cdt ->
        calculateCdtProgressSummary(cdt, todayIso)
    }
    val totalInvested = activeCdts.sumOf { it.cdt.principalAmount }
    val totalProjectedReturn = activeCdts.sumOf { it.estimatedReturn }
    val totalProjectedProfit = activeCdts.sumOf { it.estimatedProfit }
    return CdtsOverview(
        activeCdts = activeCdts,
        totalInvested = totalInvested,
        totalProjectedReturn = totalProjectedReturn,
        totalProjectedProfit = totalProjectedProfit
    )
}
