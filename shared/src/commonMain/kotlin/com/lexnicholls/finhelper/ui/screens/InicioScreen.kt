package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.CopyIcon
import com.lexnicholls.finhelper.LightbulbIcon
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.AppPreferences
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.calculateFinancialSummary
import com.lexnicholls.finhelper.isDesktopPlatform
import com.lexnicholls.finhelper.isNotificationListenerEnabled
import com.lexnicholls.finhelper.openNotificationListenerSettings
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*

@Composable
fun InicioSectionDesktop(
    userEmail: String,
    customDisplayName: String,
    activeAccounts: List<String>,
    principalAccount: String,
    selectedYear: Int,
    selectedMonth: Int,
    balance: Double,
    totalIncome: Double,
    totalExpenses: Double,
    accountDetailStates: List<AccountDetailState>,
    monthTransactions: List<Transaction>,
    allTransactions: List<Transaction>,
    scheduledPayments: List<ScheduledPayment>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCopyFixed: () -> Unit,
    onOpenAddTx: () -> Unit,
    onNavigateToFinanzas: () -> Unit,
    onSelectAccount: (AccountItem) -> Unit,
    allCdts: List<CdtItem> = emptyList(),
    onRedeemCdt: (CdtItem) -> Unit = {},
    onDeleteCdt: (Long) -> Unit = {},
    onOpenAddCdt: () -> Unit = {},
    includeCreditInAvailableBalance: Boolean = AppPreferences.getIncludeCreditInAvailableBalance(),
    onEditTx: ((Transaction) -> Unit)? = null
) {
    val upcomingPayment = remember(scheduledPayments) {
        scheduledPayments.firstOrNull { p ->
            val (isSoon, _) = isDueSoon(p.dueDate)
            isSoon
        }
    }
    val summary = remember(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance) {
        calculateFinancialSummary(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 1440.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header Row (Greeting left, Month selector right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hola, ${getPersonName(userEmail, userEmail, customDisplayName)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )

                MonthSelectorHeader(
                    year = selectedYear,
                    month = selectedMonth,
                    onPrevious = onPrevMonth,
                    onNext = onNextMonth
                )
            }

            // 2. KPIs Row (3 Equal Horizontal Cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OledCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Disponible Libre", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = summary.freeAvailableBalance.formatCop(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.freeAvailableBalance >= 0) OLED_TEXT_PRIMARY else OLED_RED
                        )
                    }
                }
                OledCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Ingresos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+${summary.monthlyIncome.formatCop()}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_GREEN
                        )
                    }
                }
                OledCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Gastos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "-${summary.monthlyExpenses.formatCop()}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_RED
                        )
                    }
                }
            }

            // Banner when month has 0 transactions
            if (monthTransactions.isEmpty()) {
                OledCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mes sin movimientos.", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                        TextButton(onClick = onCopyFixed) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(CopyIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(14.dp))
                                Text("Copiar fijos del mes anterior", fontSize = 12.sp, color = OLED_GREEN, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // 3. Compact Accounts Row
            AccountsHorizontalCarousel(
                accountDetailStates = accountDetailStates,
                principalAccount = principalAccount,
                onSelectAccount = onSelectAccount
            )

            // 3.25. Recent Transactions
            RecentTransactionsCard(
                monthTransactions = monthTransactions,
                customDisplayName = customDisplayName,
                onNavigateToFinanzas = onNavigateToFinanzas,
                onEditTx = onEditTx
            )

            // 3.5. CDTs Summary Card
            CdtsSummaryCard(
                cdts = allCdts,
                onRedeemCdt = onRedeemCdt,
                onDeleteCdt = onDeleteCdt,
                onOpenAddCdt = onOpenAddCdt
            )

            // 4. Bento Grid 2 Columns (60% left / 40% right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Column (60%)
                Column(
                    modifier = Modifier.weight(0.6f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Evolution6MonthsCard(
                        allTransactions = allTransactions,
                        currentYear = selectedYear,
                        currentMonth = selectedMonth
                    )
                }

                // Right Column (40%)
                Column(
                    modifier = Modifier.weight(0.4f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CategoryBreakdownCard(
                        monthTransactions = monthTransactions,
                        onOpenAddTx = onOpenAddTx
                    )

                    // Upcoming Payments Card
                    OledCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Próximos Pagos Programados", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)

                            if (upcomingPayment != null) {
                                val (_, daysLeft) = isDueSoon(upcomingPayment.dueDate)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(upcomingPayment.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                                        Text("Vence en $daysLeft días (${upcomingPayment.dueDate})", style = MaterialTheme.typography.bodySmall, color = OLED_AMBER)
                                    }
                                    Text(upcomingPayment.amount.formatCop(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_AMBER)
                                }
                            } else {
                                Text("Sin pagos próximos este mes", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InicioSectionMobile(
    userEmail: String,
    customDisplayName: String,
    activeAccounts: List<String>,
    principalAccount: String,
    selectedYear: Int,
    selectedMonth: Int,
    balance: Double,
    totalIncome: Double,
    totalExpenses: Double,
    accountDetailStates: List<AccountDetailState>,
    monthTransactions: List<Transaction>,
    allTransactions: List<Transaction>,
    scheduledPayments: List<ScheduledPayment>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCopyFixed: () -> Unit,
    onOpenAddTx: () -> Unit,
    onNavigateToFinanzas: () -> Unit,
    onSelectAccount: (AccountItem) -> Unit,
    allCdts: List<CdtItem> = emptyList(),
    onRedeemCdt: (CdtItem) -> Unit = {},
    onDeleteCdt: (Long) -> Unit = {},
    onOpenAddCdt: () -> Unit = {},
    includeCreditInAvailableBalance: Boolean = AppPreferences.getIncludeCreditInAvailableBalance(),
    onEditTx: ((Transaction) -> Unit)? = null
) {
    val upcomingPayment = remember(scheduledPayments) {
        scheduledPayments.firstOrNull { p ->
            val (isSoon, _) = isDueSoon(p.dueDate)
            isSoon
        }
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
            Text(
                text = "Hola, ${getPersonName(userEmail, userEmail, customDisplayName)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (!isDesktopPlatform()) {
<<<<<<< Updated upstream
                if (isAutoListenerActive) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(OLED_GREEN))
                        Text("Auto-registro activo", color = OLED_TEXT_MUTED, fontSize = 11.sp, maxLines = 1)
                    }
                } else {
                    TextButton(onClick = { openNotificationListenerSettings() }, contentPadding = PaddingValues(0.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(LightbulbIcon, contentDescription = null, tint = OLED_AMBER, modifier = Modifier.size(14.dp))
                            Text("Activar auto-registro", color = OLED_AMBER, fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
=======
                Button(
                    onClick = onOpenAddTx,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF22C55E),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = PlusIcon,
                            contentDescription = "Nuevo Movimiento",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Movimiento",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
>>>>>>> Stashed changes
                    }
                }
            }
        }

        MonthSelectorHeader(
            year = selectedYear,
            month = selectedMonth,
            onPrevious = onPrevMonth,
            onNext = onNextMonth
        )

        val summary = remember(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance) {
            calculateFinancialSummary(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance)
        }

        SummaryCard(summary)

        if (monthTransactions.isEmpty()) {
            OledCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mes sin movimientos.", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                    TextButton(onClick = onCopyFixed) {
                        Text("Copiar fijos del mes anterior", fontSize = 11.sp, color = OLED_GREEN, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        AccountsHorizontalCarousel(
            accountDetailStates = accountDetailStates,
            principalAccount = principalAccount,
            onSelectAccount = onSelectAccount
        )

        RecentTransactionsCard(
            monthTransactions = monthTransactions,
            customDisplayName = customDisplayName,
            onNavigateToFinanzas = onNavigateToFinanzas,
            onEditTx = onEditTx
        )

        CdtsSummaryCard(
            cdts = allCdts,
            onRedeemCdt = onRedeemCdt,
            onDeleteCdt = onDeleteCdt,
            onOpenAddCdt = onOpenAddCdt
        )

        if (upcomingPayment != null) {
            val (_, daysLeft) = isDueSoon(upcomingPayment.dueDate)
            OledCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("PRÓXIMO VENCIMIENTO", style = MaterialTheme.typography.labelSmall, color = OLED_AMBER, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        Text("${upcomingPayment.title} · Vence en $daysLeft d", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = OLED_TEXT_PRIMARY)
                    }
                    Text(upcomingPayment.amount.formatCop(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_AMBER)
                }
            }
        }

        CategoryBreakdownCard(
            monthTransactions = monthTransactions,
            onOpenAddTx = onOpenAddTx
        )

        Evolution6MonthsCard(
            allTransactions = allTransactions,
            currentYear = selectedYear,
            currentMonth = selectedMonth
        )
    }
}
