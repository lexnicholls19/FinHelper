package com.lexnicholls.finhelper.util

import com.lexnicholls.finhelper.todayDateString
import kotlin.math.pow

fun parseYearMonth(dateStr: String): Pair<Int, Int>? {
    val parts = dateStr.trim().split("-")
    if (parts.size >= 2) {
        val year = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        if (year != null && month != null && month in 1..12) {
            return Pair(year, month)
        }
    }
    return null
}

fun parseDay(dateStr: String): Int? {
    val parts = dateStr.trim().split("-")
    if (parts.size >= 3) {
        return parts[2].toIntOrNull()
    }
    return null
}

fun isDueSoon(dueDateStr: String): Pair<Boolean, Int> {
    val today = todayDateString()
    val todayParts = today.split("-").mapNotNull { it.toIntOrNull() }
    val dueParts = dueDateStr.split("-").mapNotNull { it.toIntOrNull() }
    if (todayParts.size == 3 && dueParts.size == 3) {
        val todayDays = todayParts[0] * 365 + todayParts[1] * 30 + todayParts[2]
        val dueDays = dueParts[0] * 365 + dueParts[1] * 30 + dueParts[2]
        val diff = dueDays - todayDays
        if (diff in 0..7) {
            return Pair(true, diff)
        }
    }
    return Pair(false, 0)
}

fun getDaysInMonth(year: Int, month: Int): Int {
    return when (month) {
        2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
}

fun getEndOfMonthDate(year: Int, month: Int): String {
    val lastDay = getDaysInMonth(year, month)
    return "$year-${month.toString().padStart(2, '0')}-${lastDay.toString().padStart(2, '0')}"
}

fun getFirstDayOfPreviousMonth(): String {
    val today = todayDateString()
    val parts = today.split("-")
    if (parts.size >= 2) {
        val y = parts[0].toIntOrNull() ?: 2026
        val m = parts[1].toIntOrNull() ?: 1
        val (prevY, prevM) = if (m == 1) Pair(y - 1, 12) else Pair(y, m - 1)
        return "$prevY-${prevM.toString().padStart(2, '0')}-01"
    }
    return ""
}

fun formatDateAutoDashes(newText: String, oldText: String): String {
    if (newText.length < oldText.length) {
        return newText
    }
    val digits = newText.filter { it.isDigit() }.take(8)
    val sb = StringBuilder()
    for (i in digits.indices) {
        if (i == 4 || i == 6) {
            sb.append('-')
        }
        sb.append(digits[i])
    }
    return sb.toString()
}

data class CdtProgressInfo(
    val elapsedDays: Int,
    val totalDays: Int,
    val remainingDays: Int,
    val progressFraction: Float,
    val isMatured: Boolean
)

private fun dateToEpochDays(year: Int, month: Int, day: Int): Long {
    var y = year.toLong()
    var m = month.toLong()
    if (m <= 2) {
        y -= 1
        m += 12
    }
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m - 3) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

private fun epochDaysToDate(epochDays: Long): String {
    val z = epochDays + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    var y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = mp + if (mp < 10) 3 else -9
    if (m <= 2) y += 1
    return "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

fun addDaysToDate(startDateIso: String, days: Int): String {
    val parts = startDateIso.split("-").mapNotNull { it.toIntOrNull() }
    if (parts.size != 3) return startDateIso
    val epoch = dateToEpochDays(parts[0], parts[1], parts[2])
    return epochDaysToDate(epoch + days)
}

fun calculateCdtProgress(
    startDateIso: String,
    endDateIso: String,
    todayIso: String = todayDateString()
): CdtProgressInfo {
    val startParts = startDateIso.split("-").mapNotNull { it.toIntOrNull() }
    val endParts = endDateIso.split("-").mapNotNull { it.toIntOrNull() }
    val todayParts = todayIso.split("-").mapNotNull { it.toIntOrNull() }

    if (startParts.size != 3 || endParts.size != 3 || todayParts.size != 3) {
        return CdtProgressInfo(0, 1, 1, 0f, false)
    }

    val startEpoch = dateToEpochDays(startParts[0], startParts[1], startParts[2])
    val endEpoch = dateToEpochDays(endParts[0], endParts[1], endParts[2])
    val todayEpoch = dateToEpochDays(todayParts[0], todayParts[1], todayParts[2])

    val totalDays = maxOf(1, (endEpoch - startEpoch).toInt())
    val elapsedDays = (todayEpoch - startEpoch).toInt().coerceIn(0, totalDays)
    val remainingDays = maxOf(0, (endEpoch - todayEpoch).toInt())
    val progressFraction = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    val isMatured = todayEpoch >= endEpoch

    return CdtProgressInfo(
        elapsedDays = elapsedDays,
        totalDays = totalDays,
        remainingDays = remainingDays,
        progressFraction = progressFraction,
        isMatured = isMatured
    )
}

fun calculateCdtEstimatedReturn(principal: Double, annualRatePercent: Double, termDays: Int): Double {
    if (principal <= 0.0 || termDays <= 0) return principal
    val rateDecimal = annualRatePercent / 100.0
    val years = termDays / 365.0
    return principal * (1.0 + rateDecimal).pow(years)
}
