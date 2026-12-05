package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.ChevronLeftIcon
import com.lexnicholls.finhelper.ChevronRightIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*

@Composable
fun CalendarioSectionDesktop(
    monthTransactions: List<Transaction>,
    selectedYear: Int,
    selectedMonth: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    var mode by remember { mutableStateOf("Mes") }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        when (selectedMonth) {
            2 -> if ((selectedYear % 4 == 0 && selectedYear % 100 != 0) || selectedYear % 400 == 0) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }

    val dayTxMap = remember(monthTransactions) {
        val map = mutableMapOf<Int, MutableList<Transaction>>()
        for (tx in monthTransactions) {
            val d = parseDay(tx.date)
            if (d != null) {
                map.getOrPut(d) { mutableListOf() }.add(tx)
            }
        }
        map
    }

    val defaultSelectedDay = remember(dayTxMap) {
        dayTxMap.keys.maxOrNull() ?: parseDay(todayDateString()) ?: 1
    }
    var selectedDayNumber by remember(selectedYear, selectedMonth) { mutableStateOf<Int?>(defaultSelectedDay) }

    val activeDays = dayTxMap.keys.size
    val constanciaPct = ((activeDays.toDouble() / 30) * 100).coerceAtMost(100.0)

    val maxStreak = remember(dayTxMap) {
        var maxS = 0
        var currentS = 0
        for (day in 1..31) {
            if (dayTxMap.containsKey(day)) {
                currentS++
                if (currentS > maxS) maxS = currentS
            } else currentS = 0
        }
        maxS
    }

    val dayOfWeekDistribution = remember(monthTransactions) {
        val dist = IntArray(7)
        for (tx in monthTransactions) {
            val d = parseDay(tx.date) ?: continue
            val dow = (d - 1) % 7
            dist[dow]++
        }
        dist
    }

    val dayItems = (1..daysInMonth).toList()
    val chunked = dayItems.chunked(7)
    val currentWeekDays = remember(chunked, selectedDayNumber) {
        val target = selectedDayNumber ?: 1
        chunked.firstOrNull { target in it } ?: chunked.first()
    }
    val startDay = currentWeekDays.first()
    val endDay = currentWeekDays.last()
    val monthName = MONTH_NAMES.getOrElse(selectedMonth - 1) { "Mes" }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Column (58%): Metrics & Heatmap Calendar
        Column(
            modifier = Modifier.weight(0.58f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Actividad de Registros", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = OLED_BG,
                        modifier = Modifier.border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (mode == "Mes") OLED_SURFACE else Color.Transparent,
                                modifier = Modifier.clickable { mode = "Mes" }
                            ) {
                                Text(
                                    text = "Mes",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (mode == "Mes") FontWeight.Bold else FontWeight.Normal,
                                    color = if (mode == "Mes") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (mode == "Semana") OLED_SURFACE else Color.Transparent,
                                modifier = Modifier.clickable { mode = "Semana" }
                            ) {
                                Text(
                                    text = "Semana",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (mode == "Semana") FontWeight.Bold else FontWeight.Normal,
                                    color = if (mode == "Semana") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (mode == "Semana") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val prevDay = (startDay - 7).coerceAtLeast(1)
                                selectedDayNumber = prevDay
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(ChevronLeftIcon, contentDescription = "Semana anterior", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
                        }
                        Text("Semana del $startDay al $endDay", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                        IconButton(
                            onClick = {
                                val nextDay = (endDay + 1).coerceAtMost(daysInMonth)
                                selectedDayNumber = nextDay
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(ChevronRightIcon, contentDescription = "Semana siguiente", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    MonthSelectorHeader(year = selectedYear, month = selectedMonth, onPrevious = onPrevMonth, onNext = onNextMonth)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard("Días activos", "$activeDays d", modifier = Modifier.weight(1f))
                MetricCard("Mejor racha", "$maxStreak d", modifier = Modifier.weight(1f))
                MetricCard("Constancia", "${formatPctOneDec(constanciaPct)}%", modifier = Modifier.weight(1f))
            }

            OledCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("L", "M", "X", "J", "V", "S", "D").forEach { dayLabel ->
                            Text(dayLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OLED_TEXT_MUTED)
                        }
                    }

                    val rowsToShow = if (mode == "Semana") listOf(currentWeekDays) else chunked
                    rowsToShow.forEach { rowDays ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            rowDays.forEach { dayNum ->
                                val txs = dayTxMap[dayNum] ?: emptyList()
                                val count = txs.size
                                val dayNet = txs.filter { it.type == "INCOME" }.sumOf { it.amount } - txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                                val bgColor = when {
                                    count == 0 -> OLED_SURFACE
                                    count == 1 -> Color(0xFF27272A)
                                    count in 2..3 -> Color(0xFF52525B)
                                    else -> Color(0xFFF4F4F6)
                                }
                                val textColor = if (count >= 4) Color(0xFF0B0B0D) else OLED_TEXT_PRIMARY

                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .border(1.dp, if (selectedDayNumber == dayNum) OLED_GREEN else OLED_BORDER, RoundedCornerShape(8.dp))
                                        .clickable { selectedDayNumber = dayNum }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.TopStart
                                ) {
                                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                        Text("$dayNum", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = textColor)
                                        if (count > 0) {
                                            Text(
                                                if (dayNet != 0.0) dayNet.formatCop() else "$count mov.",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (count >= 4) Color(0xFF0B0B0D) else if (dayNet >= 0) OLED_GREEN else OLED_RED
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Column (42%): Day Detail Panel, Week Net Summary & Weekly Bar Chart
        Column(
            modifier = Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val dayNum = selectedDayNumber ?: 1
            val dayTxs = dayTxMap[dayNum] ?: emptyList()

            if (mode == "Semana") {
                val weekTxs = currentWeekDays.flatMap { dayTxMap[it] ?: emptyList() }
                val weekIncome = weekTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
                val weekExpenses = weekTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                val weekNet = weekIncome - weekExpenses

                OledCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Resumen Neto (Semana del $startDay al $endDay de $monthName)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Balance Neto semanal:", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = weekNet.formatCop(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (weekNet >= 0) OLED_GREEN else OLED_RED
                            )
                        }

                        Divider(color = OLED_BORDER.copy(alpha = 0.5f))

                        val dayNames = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
                        currentWeekDays.forEachIndexed { idx, dNum ->
                            val txs = dayTxMap[dNum] ?: emptyList()
                            val dNet = txs.filter { it.type == "INCOME" }.sumOf { it.amount } - txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                            val dayLabel = dayNames.getOrElse(idx) { "Día $dNum" }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$dayLabel $dNum", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                                Text(
                                    text = if (txs.isEmpty()) "Sin registros" else dNet.formatCop(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (txs.isEmpty()) OLED_TEXT_MUTED else if (dNet >= 0) OLED_GREEN else OLED_RED
                                )
                            }
                        }
                    }
                }
            }

            OledCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Movimientos del $dayNum de $monthName (${dayTxs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )

                    if (dayTxs.isEmpty()) {
                        Text("Sin registros este día", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                    } else {
                        dayTxs.forEach { tx ->
                            TransactionItemCard(transaction = tx, customDisplayName = "", onEdit = {}, onDelete = {})
                        }
                    }
                }
            }

            OledCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Actividad por Día de la Semana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                    val maxDist = (dayOfWeekDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
                    val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

                    Row(
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dayOfWeekDistribution.forEachIndexed { index, cnt ->
                            val ratio = (cnt.toFloat() / maxDist).coerceIn(0.05f, 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight(ratio)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (cnt > 0) OLED_GREEN else OLED_BORDER)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(dayLabels[index], style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarioSectionMobile(
    monthTransactions: List<Transaction>,
    selectedYear: Int,
    selectedMonth: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    var mode by remember { mutableStateOf("Mes") }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        when (selectedMonth) {
            2 -> if ((selectedYear % 4 == 0 && selectedYear % 100 != 0) || selectedYear % 400 == 0) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }

    val dayTxMap = remember(monthTransactions) {
        val map = mutableMapOf<Int, MutableList<Transaction>>()
        for (tx in monthTransactions) {
            val d = parseDay(tx.date)
            if (d != null) {
                map.getOrPut(d) { mutableListOf() }.add(tx)
            }
        }
        map
    }

    val defaultSelectedDay = remember(dayTxMap) {
        dayTxMap.keys.maxOrNull() ?: parseDay(todayDateString()) ?: 1
    }
    var selectedDayNumber by remember(selectedYear, selectedMonth) { mutableStateOf<Int?>(defaultSelectedDay) }

    val activeDays = dayTxMap.keys.size
    val constanciaPct = ((activeDays.toDouble() / 30) * 100).coerceAtMost(100.0)

    val maxStreak = remember(dayTxMap) {
        var maxS = 0
        var currentS = 0
        for (day in 1..31) {
            if (dayTxMap.containsKey(day)) {
                currentS++
                if (currentS > maxS) maxS = currentS
            } else currentS = 0
        }
        maxS
    }

    val dayOfWeekDistribution = remember(monthTransactions) {
        val dist = IntArray(7)
        for (tx in monthTransactions) {
            val d = parseDay(tx.date) ?: continue
            val dow = (d - 1) % 7
            dist[dow]++
        }
        dist
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OLED_BG,
                modifier = Modifier.border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (mode == "Mes") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { mode = "Mes" }
                    ) {
                        Text(
                            text = "Mes",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (mode == "Mes") FontWeight.Bold else FontWeight.Normal,
                            color = if (mode == "Mes") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (mode == "Semana") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { mode = "Semana" }
                    ) {
                        Text(
                            text = "Semana",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (mode == "Semana") FontWeight.Bold else FontWeight.Normal,
                            color = if (mode == "Semana") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            MonthSelectorHeader(
                year = selectedYear,
                month = selectedMonth,
                onPrevious = onPrevMonth,
                onNext = onNextMonth
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricCard("Días activos", "$activeDays d", modifier = Modifier.weight(1f))
            MetricCard("Mejor racha", "$maxStreak d", modifier = Modifier.weight(1f))
            MetricCard("Constancia", "${formatPctOneDec(constanciaPct)}%", modifier = Modifier.weight(1f))
        }

        OledCard {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("L", "M", "X", "J", "V", "S", "D").forEach { dayLabel ->
                        Text(
                            dayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_MUTED,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                val dayItems = (1..daysInMonth).toList()
                val chunked = dayItems.chunked(7)
                val rowsToShow = if (mode == "Semana") {
                    val targetDay = selectedDayNumber ?: 1
                    chunked.filter { targetDay in it }.ifEmpty { listOf(chunked.first()) }
                } else {
                    chunked
                }
                rowsToShow.forEach { rowDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowDays.forEach { dayNum ->
                            val txs = dayTxMap[dayNum] ?: emptyList()
                            val count = txs.size
                            val dayNet = txs.filter { it.type == "INCOME" }.sumOf { it.amount } - txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                            val bgColor = when {
                                count == 0 -> OLED_SURFACE
                                count == 1 -> Color(0xFF27272A)
                                count in 2..3 -> Color(0xFF52525B)
                                else -> Color(0xFFF4F4F6)
                            }
                            val textColor = if (count >= 4) Color(0xFF0B0B0D) else OLED_TEXT_PRIMARY

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgColor)
                                    .border(
                                        1.dp,
                                        if (selectedDayNumber == dayNum) OLED_GREEN else OLED_BORDER,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedDayNumber = dayNum }
                                    .padding(4.dp),
                                contentAlignment = Alignment.TopStart
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "$dayNum",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    if (count > 0) {
                                        Text(
                                            if (dayNet != 0.0) dayNet.formatCop() else "$count mov.",
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (count >= 4) Color(0xFF0B0B0D) else if (dayNet >= 0) OLED_GREEN else OLED_RED,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        repeat(7 - rowDays.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        val dayNum = selectedDayNumber ?: 1
        val dayTxs = dayTxMap[dayNum] ?: emptyList()
        val monthName = MONTH_NAMES.getOrElse(selectedMonth - 1) { "Mes" }

        OledCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Movimientos del $dayNum de $monthName (${dayTxs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )

                if (dayTxs.isEmpty()) {
                    Text("Sin registros este día", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                } else {
                    dayTxs.forEach { tx ->
                        TransactionItemCard(transaction = tx, customDisplayName = "", onEdit = {}, onDelete = {})
                    }
                }
            }
        }

        OledCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Actividad por Día de la Semana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                val maxDist = (dayOfWeekDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
                val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

                Row(
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dayOfWeekDistribution.forEachIndexed { index, cnt ->
                        val ratio = (cnt.toFloat() / maxDist).coerceIn(0.05f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (cnt > 0) OLED_GREEN else OLED_BORDER)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(dayLabels[index], style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarioSection(
    monthTransactions: List<Transaction>,
    selectedYear: Int,
    selectedMonth: Int,
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {}
) {
    CalendarioSectionMobile(
        monthTransactions = monthTransactions,
        selectedYear = selectedYear,
        selectedMonth = selectedMonth,
        onPrevMonth = onPrevMonth,
        onNextMonth = onNextMonth
    )
}
