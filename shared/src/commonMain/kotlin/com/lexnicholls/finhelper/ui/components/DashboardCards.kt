package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.StarIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*

@Composable
fun SummaryCard(balance: Double, totalIncome: Double, totalExpenses: Double) {
    OledCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Balance Neto", style = MaterialTheme.typography.labelMedium, color = OLED_TEXT_MUTED)
            Text(
                text = balance.formatCop(),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (balance >= 0) OLED_TEXT_PRIMARY else OLED_RED
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Ingresos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(
                        "+${totalIncome.formatCop()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_GREEN
                    )
                }
                Column {
                    Text("Gastos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(
                        "-${totalExpenses.formatCop()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_RED
                    )
                }
            }
        }
    }
}

@Composable
fun AccountsHorizontalCarousel(
    accountDetailStates: List<AccountDetailState>,
    principalAccount: String,
    onSelectAccount: (AccountItem) -> Unit
) {
    val sortedStates = remember(accountDetailStates, principalAccount) {
        accountDetailStates.sortedWith(
            compareByDescending<AccountDetailState> { it.account.name.equals(principalAccount, ignoreCase = true) }
                .thenByDescending {
                    if (it.account.type == "CREDIT") it.usedCredit != 0.0
                    else it.accumulatedBalance != 0.0
                }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Balances por Cuenta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(sortedStates, key = { it.account.name }) { state ->
                val acc = state.account
                val isCredit = acc.type == "CREDIT"
                val isPrincipal = acc.name.equals(principalAccount, ignoreCase = true)

                OledCard(
                    modifier = Modifier
                        .width(if (isCredit) 185.dp else 140.dp)
                        .heightIn(min = 86.dp)
                        .let {
                            if (isPrincipal) it.border(1.dp, OLED_GREEN.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            else it
                        }
                        .clickable { onSelectAccount(acc) }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isCredit) {
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = OLED_AMBER.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "TDC",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OLED_AMBER,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (isPrincipal) {
                                Icon(StarIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(12.dp))
                            }
                        }

                        if (isCredit) {
                            Text(
                                text = "Usado: ${state.usedCredit.formatCop()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = OLED_RED,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Disp: ${state.availableCredit.formatCop()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = OLED_GREEN,
                                fontSize = 10.sp
                            )
                            val usagePct = if (acc.creditLimit > 0) (state.usedCredit / acc.creditLimit).toFloat().coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(
                                progress = { usagePct },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = if (usagePct > 0.8f) OLED_RED else OLED_AMBER,
                                trackColor = OLED_BORDER
                            )
                        } else {
                            val bal = state.accumulatedBalance
                            val balColor = when {
                                bal == 0.0 -> OLED_TEXT_PRIMARY
                                bal > 0 -> OLED_GREEN
                                else -> OLED_RED
                            }
                            Text(
                                text = bal.formatCop(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = balColor
                            )
                            if (state.pocketsTotal > 0) {
                                Text(
                                    text = "Bolsillos: ${state.pocketsTotal.formatCop()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OLED_GREEN.copy(alpha = 0.8f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(
    monthTransactions: List<Transaction>,
    onOpenAddTx: () -> Unit
) {
    val expenses = monthTransactions.filter { it.type == "EXPENSE" }
    val totalExpense = expenses.sumOf { it.amount }

    val categoryGrouped = remember(expenses) {
        expenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
    }

    OledCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gastos por Categoría", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)

            if (totalExpense == 0.0) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No hay gastos registrados este mes", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                    Button(
                        onClick = onOpenAddTx,
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_SURFACE, contentColor = OLED_GREEN),
                        border = BorderStroke(1.dp, OLED_GREEN),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("+ Registrar primer gasto", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                categoryGrouped.forEachIndexed { index, (cat, amount) ->
                    val pct = (amount / totalExpense) * 100
                    val color = CATEGORY_COLORS[index % CATEGORY_COLORS.size]

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                                Text(cat, style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
                            }
                            Text("${formatPctOneDec(pct)}% (${amount.formatCop()})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                        }
                        LinearProgressIndicator(
                            progress = { (pct / 100).toFloat() },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = OLED_BORDER
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Evolution6MonthsCard(allTransactions: List<Transaction>, currentYear: Int, currentMonth: Int) {
    val last6Months = remember(allTransactions, currentYear, currentMonth) {
        val list = mutableListOf<Triple<String, Double, Double>>()
        var y = currentYear
        var m = currentMonth
        for (i in 0 until 6) {
            val label = "${MONTH_SHORT_NAMES[m - 1]} ${y.toString().takeLast(2)}"
            val mTransactions = allTransactions.filter { tx ->
                val ym = parseYearMonth(tx.date)
                ym != null && ym.first == y && ym.second == m
            }
            val inc = mTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
            val exp = mTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            list.add(0, Triple(label, inc, exp))

            if (m == 1) {
                m = 12
                y--
            } else {
                m--
            }
        }
        list
    }

    OledCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Evolución Últimos 6 Meses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(OLED_GREEN))
                    Text("Ingresos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(OLED_RED))
                    Text("Gastos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                }
            }

            val maxVal = remember(last6Months) {
                val maxAmount = last6Months.maxOfOrNull { maxOf(it.second, it.third) } ?: 1.0
                if (maxAmount <= 0.0) 1.0 else maxAmount
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(140.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                last6Months.forEach { (label, inc, exp) ->
                    val incRatio = (inc / maxVal).toFloat().coerceIn(0.02f, 1f)
                    val expRatio = (exp / maxVal).toFloat().coerceIn(0.02f, 1f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.width(10.dp).fillMaxHeight(incRatio).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(OLED_GREEN))
                            Box(modifier = Modifier.width(10.dp).fillMaxHeight(expRatio).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(OLED_RED))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = OLED_TEXT_MUTED)
                    }
                }
            }
        }
    }
}

@Composable
fun RecentTransactionsCard(
    monthTransactions: List<Transaction>,
    customDisplayName: String,
    onNavigateToFinanzas: () -> Unit
) {
    val recentTxs = remember(monthTransactions) {
        monthTransactions
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
            .take(3)
    }

    OledCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Últimos Movimientos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                TextButton(onClick = onNavigateToFinanzas, contentPadding = PaddingValues(0.dp)) {
                    Text("Ver todos ➔", fontSize = 12.sp, color = OLED_GREEN)
                }
            }

            if (recentTxs.isEmpty()) {
                Text("Sin movimientos este mes", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
            } else {
                recentTxs.forEach { tx ->
                    TransactionItemCard(transaction = tx, customDisplayName = customDisplayName, onEdit = {}, onDelete = {})
                }
            }
        }
    }
}
