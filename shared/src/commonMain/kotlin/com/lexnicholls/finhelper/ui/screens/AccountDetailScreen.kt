package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.ArrowBackIcon
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.isCredit
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*

@Composable
fun AccountDetailScreen(
    accountState: AccountDetailState,
    allTransactions: List<Transaction>,
    monthTransactions: List<Transaction>,
    selectedYear: Int,
    selectedMonth: Int,
    customDisplayName: String,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditTx: (Transaction) -> Unit,
    onAddTxForAccount: (String) -> Unit,
    onAddPocket: (AccountPocket) -> Unit = {},
    onUpdatePocket: (AccountPocket) -> Unit = {},
    onDeletePocket: (Long) -> Unit = {},
    onTransferPocket: (pocket: AccountPocket, amount: Double, toPocket: Boolean) -> Unit = { _, _, _ -> },
    allCdts: List<CdtItem> = emptyList(),
    onAddCdt: (CdtItem, Boolean) -> Unit = { _, _ -> },
    onRedeemCdt: (CdtItem, Double) -> Unit = { _, _ -> },
    onDeleteCdt: (Long) -> Unit = {}
) {
    val acc = accountState.account
    val isCredit = acc.isCredit
    val accName = acc.name.trim()

    var filterPill by remember { mutableStateOf("Movimientos del mes") }
    var showCreatePocketDialog by remember { mutableStateOf(false) }
    var selectedPocketForAction by remember { mutableStateOf<AccountPocket?>(null) }
    var selectedPocketForEdit by remember { mutableStateOf<AccountPocket?>(null) }

    val accountCdts = remember(allCdts, accName) {
        allCdts.filter { it.accountName.trim().equals(accName, ignoreCase = true) }
    }
    var showCreateCdtDialog by remember { mutableStateOf(false) }
    var selectedCdtForRedeem by remember { mutableStateOf<CdtItem?>(null) }

    val relevantTransactions = remember(allTransactions, filterPill, selectedYear, selectedMonth, accName) {
        val baseList = if (filterPill == "Movimientos del mes") {
            monthTransactions
        } else {
            val endMonthStr = getEndOfMonthDate(selectedYear, selectedMonth)
            allTransactions.filter { it.date <= endMonthStr }
        }

        baseList.filter { tx ->
            tx.account.trim().equals(accName, ignoreCase = true) ||
                    tx.destinationAccount?.trim()?.equals(accName, ignoreCase = true) == true
        }.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 600.dp

            if (isNarrow) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            border = BorderStroke(1.dp, OLED_BORDER),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ArrowBackIcon, contentDescription = "Volver", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
                                Text("Inicio", fontSize = 12.sp, color = OLED_TEXT_PRIMARY)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isCredit) OLED_AMBER.copy(alpha = 0.2f) else OLED_GREEN.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (isCredit) "Crédito" else "Débito",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCredit) OLED_AMBER else OLED_GREEN,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MonthSelectorRow(
                            year = selectedYear,
                            month = selectedMonth,
                            onPrevMonth = onPrevMonth,
                            onNextMonth = onNextMonth
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            border = BorderStroke(1.dp, OLED_BORDER),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(ArrowBackIcon, contentDescription = "Volver", tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(16.dp))
                                Text("Inicio", fontSize = 12.sp, color = OLED_TEXT_PRIMARY)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isCredit) OLED_AMBER.copy(alpha = 0.2f) else OLED_GREEN.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (isCredit) "Crédito" else "Débito",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCredit) OLED_AMBER else OLED_GREEN,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    MonthSelectorRow(
                        year = selectedYear,
                        month = selectedMonth,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth
                    )
                }
            }
        }

        OledCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCredit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cupo Disponible", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = accountState.availableCredit.formatCop(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_GREEN
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Cupo Usado", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = accountState.usedCredit.formatCop(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = OLED_RED
                            )
                        }
                    }

                    val usagePct = if (acc.creditLimit > 0) (accountState.usedCredit / acc.creditLimit).toFloat().coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Uso del cupo: ${formatPctOneDec((usagePct * 100).toDouble())}%", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text("Cupo total: ${acc.creditLimit.formatCop()}", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                        }
                        LinearProgressIndicator(
                            progress = { usagePct },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (usagePct > 0.8f) OLED_RED else OLED_AMBER,
                            trackColor = OLED_BORDER
                        )
                    }

                    HorizontalDivider(color = OLED_BORDER.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Compras del mes", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = "-${accountState.monthlyExpenses.formatCop()}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = OLED_RED
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Abonos del mes", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = "+${accountState.monthlyIncome.formatCop()}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = OLED_GREEN
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Disponible libre", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = accountState.accumulatedBalance.formatCop(),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (accountState.accumulatedBalance >= 0) OLED_TEXT_PRIMARY else OLED_RED
                            )
                        }

                        if (accountState.pocketsTotal > 0) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("En bolsillos", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                                Text(
                                    text = accountState.pocketsTotal.formatCop(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OLED_GREEN
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Total cuenta: ${accountState.totalWithPockets.formatCop()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OLED_TEXT_MUTED
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = OLED_BORDER.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Ingresos del mes", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = "+${accountState.monthlyIncome.formatCop()}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_GREEN
                            )
                        }
                        Column {
                            Text("Gastos del mes", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = "-${accountState.monthlyExpenses.formatCop()}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_RED
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Transf. Entrantes / Salientes", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = "+${accountState.monthlyTransfersIn.formatCop()} / -${accountState.monthlyTransfersOut.formatCop()}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_BLUE
                            )
                        }
                    }
                }
            }
        }

        // Section: Bolsillos de Ahorro
        if (!isCredit) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bolsillos de Ahorro",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )
                    Text(
                        text = "${accountState.pockets.size} bolsillos",
                        style = MaterialTheme.typography.labelSmall,
                        color = OLED_TEXT_MUTED
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accountState.pockets, key = { it.id ?: it.name }) { pocket ->
                        PocketItemCard(
                            pocket = pocket,
                            onClick = { selectedPocketForAction = pocket }
                        )
                    }

                    item {
                        CreatePocketButtonCard(
                            onClick = { showCreatePocketDialog = true }
                        )
                    }
                }
            }
        }

        // Section: Mis CDTs
        if (!isCredit) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mis CDTs (Inversión)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )
                    Text(
                        text = "${accountCdts.size} CDTs",
                        style = MaterialTheme.typography.labelSmall,
                        color = OLED_TEXT_MUTED
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accountCdts, key = { it.id ?: it.name }) { cdt ->
                        CdtCard(
                            cdt = cdt,
                            onRedeem = { selectedCdtForRedeem = cdt },
                            onDelete = { cdt.id?.let { onDeleteCdt(it) } }
                        )
                    }

                    item {
                        CreateCdtButtonCard(
                            onClick = { showCreateCdtDialog = true }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Fila 1: Título de sección y Botón "+ Movimiento"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Movimientos (${relevantTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )

                Button(
                    onClick = { onAddTxForAccount(acc.name) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = OLED_BG),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Movimiento",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Fila 2: Selector de pestañas a ancho completo
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OLED_BG,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (filterPill == "Movimientos del mes") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filterPill = "Movimientos del mes" }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Movimientos del mes",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (filterPill == "Movimientos del mes") FontWeight.Bold else FontWeight.Normal,
                                color = if (filterPill == "Movimientos del mes") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (filterPill == "Historial completo") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filterPill = "Historial completo" }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Historial completo",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (filterPill == "Historial completo") FontWeight.Bold else FontWeight.Normal,
                                color = if (filterPill == "Historial completo") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (relevantTransactions.isEmpty()) {
            OledCard {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay movimientos registrados para esta cuenta",
                        color = OLED_TEXT_MUTED,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                relevantTransactions.forEach { tx ->
                    AccountTransactionItemCard(
                        transaction = tx,
                        accountName = accName,
                        isCreditCard = isCredit,
                        customDisplayName = customDisplayName,
                        onEdit = { onEditTx(tx) }
                    )
                }
            }
        }
    }

    if (showCreatePocketDialog || selectedPocketForEdit != null) {
        CreateEditPocketDialog(
            pocketToEdit = selectedPocketForEdit,
            accountId = acc.id ?: 0L,
            accountName = acc.name,
            ownerEmail = acc.ownerEmail,
            onDismiss = {
                showCreatePocketDialog = false
                selectedPocketForEdit = null
            },
            onSave = { pocket ->
                if (selectedPocketForEdit != null) {
                    onUpdatePocket(pocket)
                } else {
                    onAddPocket(pocket)
                }
                showCreatePocketDialog = false
                selectedPocketForEdit = null
            },
            onDelete = { pocketId ->
                onDeletePocket(pocketId)
                showCreatePocketDialog = false
                selectedPocketForEdit = null
            }
        )
    }

    if (selectedPocketForAction != null) {
        PocketActionDialog(
            pocket = selectedPocketForAction!!,
            accountName = acc.name,
            onDismiss = { selectedPocketForAction = null },
            onTransfer = { amount, toPocket ->
                onTransferPocket(selectedPocketForAction!!, amount, toPocket)
                selectedPocketForAction = null
            },
            onEdit = {
                selectedPocketForEdit = selectedPocketForAction
                selectedPocketForAction = null
            }
        )
    }

    if (showCreateCdtDialog) {
        CdtFormDialog(
            activeAccounts = listOf(acc.name),
            defaultAccount = acc.name,
            onDismiss = { showCreateCdtDialog = false },
            onSave = { cdt, deduct ->
                onAddCdt(cdt, deduct)
                showCreateCdtDialog = false
            }
        )
    }

    if (selectedCdtForRedeem != null) {
        RedeemCdtDialog(
            cdt = selectedCdtForRedeem!!,
            onDismiss = { selectedCdtForRedeem = null },
            onConfirmRedeem = { finalAmt ->
                onRedeemCdt(selectedCdtForRedeem!!, finalAmt)
                selectedCdtForRedeem = null
            }
        )
    }
}
