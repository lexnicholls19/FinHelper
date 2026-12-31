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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.ArrowBackIcon
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*
import kotlinx.coroutines.launch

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
    onAbonoClick: ((creditAccount: AccountItem, usedCredit: Double) -> Unit)? = null,
    onAddPocket: (AccountPocket) -> Unit = {},
    onUpdatePocket: (AccountPocket) -> Unit = {},
    onDeletePocket: (Long) -> Unit = {},
    onTransferPocket: (pocket: AccountPocket, amount: Double, toPocket: Boolean) -> Unit = { _, _, _ -> },
    allCdts: List<CdtItem> = emptyList(),
    onAddCdt: (CdtItem, Boolean) -> Unit = { _, _ -> },
    onRedeemCdt: (CdtItem, Double) -> Unit = { _, _ -> },
    onDeleteCdt: (Long) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val acc = accountState.account
    val isCredit = acc.type == "CREDIT"
    val accName = acc.name.trim()

    var filterPill by remember { mutableStateOf("Movimientos del mes") }
    var showCreatePocketDialog by remember { mutableStateOf(false) }
    var selectedPocketForAction by remember { mutableStateOf<AccountPocket?>(null) }
    var selectedPocketForEdit by remember { mutableStateOf<AccountPocket?>(null) }
    var showAbonoDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var selectedTxForEdit by remember { mutableStateOf<Transaction?>(null) }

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
            val isSrc = tx.account.trim().equals(accName, ignoreCase = true)
            val destAcc = tx.destinationAccount ?: tx.toAccount
            val isDest = tx.type == "TRANSFER" && destAcc?.trim()?.equals(accName, ignoreCase = true) == true
            isSrc || isDest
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
<<<<<<< Updated upstream
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (filterPill == "Movimientos del mes") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { filterPill = "Movimientos del mes" }
                    ) {
                        Text(
                            text = "Movimientos del mes",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (filterPill == "Movimientos del mes") FontWeight.Bold else FontWeight.Normal,
                            color = if (filterPill == "Movimientos del mes") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (filterPill == "Historial completo") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { filterPill = "Historial completo" }
                    ) {
                        Text(
                            text = "Historial completo",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (filterPill == "Historial completo") FontWeight.Bold else FontWeight.Normal,
                            color = if (filterPill == "Historial completo") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
=======
                Text(
                    text = "Movimientos (${relevantTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isCredit) {
                        Button(
                            onClick = {
                                if (onAbonoClick != null) {
                                    onAbonoClick(acc, accountState.usedCredit)
                                } else {
                                    showAbonoDialog = true
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.width(116.dp).height(36.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Abono",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = { onAddTxForAccount(acc.name) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.width(116.dp).height(36.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(PlusIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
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
                    } else {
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
>>>>>>> Stashed changes
                    }
                }
            }

            Button(
                onClick = { onAddTxForAccount(acc.name) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = OLED_BG),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(14.dp))
                    Text("Movimiento", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

    selectedPocketForAction?.let { pocketToAct ->
        PocketActionDialog(
            pocket = pocketToAct,
            accountName = acc.name,
            onDismiss = { selectedPocketForAction = null },
            onTransfer = { amount, toPocket ->
                selectedPocketForAction = null
                onTransferPocket(pocketToAct, amount, toPocket)
            },
            onEdit = {
                selectedPocketForEdit = pocketToAct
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

    selectedCdtForRedeem?.let { cdtToRedeem ->
        RedeemCdtDialog(
            cdt = cdtToRedeem,
            onDismiss = { selectedCdtForRedeem = null },
            onConfirmRedeem = { finalAmt ->
                selectedCdtForRedeem = null
                onRedeemCdt(cdtToRedeem, finalAmt)
            }
        )
    }

    if (selectedTxForEdit != null) {
        val allAccountsList by Backend.accounts.collectAsState()
        val activeAccountNames = remember(allAccountsList) {
            allAccountsList.map { it.name }
        }

        TransactionFormDialog(
            transactionToEdit = selectedTxForEdit,
            activeAccounts = activeAccountNames,
            principalAccount = acc.name,
            lockedAccountName = if (isCredit) acc.name else null,
            onDismiss = { selectedTxForEdit = null },
            onSave = { tx ->
                selectedTxForEdit = null
                scope.launch {
                    try {
                        Backend.updateTransaction(tx)
                    } catch (e: Exception) {
                        println("Error updating transaction: ${e.message}")
                    }
                }
                onEditTx(tx)
            },
            onDelete = { txToDelete ->
                selectedTxForEdit = null
                scope.launch {
                    txToDelete.id?.let { Backend.deleteTransaction(it) }
                }
            }
        )
    }

    if (showAddTxDialog) {
        val allAccountsList by Backend.accounts.collectAsState()
        val activeAccountNames = remember(allAccountsList) {
            allAccountsList.map { it.name }
        }

        TransactionFormDialog(
            transactionToEdit = null,
            activeAccounts = activeAccountNames,
            principalAccount = acc.name,
            lockedAccountName = acc.name,
            onDismiss = { showAddTxDialog = false },
            onSave = { tx ->
                showAddTxDialog = false
                scope.launch {
                    try {
                        Backend.addTransaction(tx)
                    } catch (e: Exception) {
                        println("Error adding transaction: ${e.message}")
                    }
                }
            }
        )
    }

    if (showAbonoDialog) {
        val allAccountsList by Backend.accounts.collectAsState()
        val debitAccountNames = remember(allAccountsList) {
            val debitList = allAccountsList.filter { !it.isCredit }.map { it.name }
            if (debitList.isEmpty()) listOf("Lulo", "Nequi", "Efectivo") else debitList
        }

        CreditCardAbonoDialog(
            creditAccountName = acc.name,
            usedCredit = accountState.usedCredit,
            debitAccounts = debitAccountNames,
            onDismiss = { showAbonoDialog = false },
            onSaveAbono = { fromAccount, amount, date ->
                showAbonoDialog = false
                val abonoTx = Transaction(
                    description = "Abono a ${acc.name}",
                    amount = amount,
                    category = "Pago Tarjeta",
                    type = "TRANSFER",
                    account = fromAccount,
                    destinationAccount = acc.name,
                    date = date
                )
                scope.launch {
                    try {
                        Backend.addTransaction(abonoTx)
                    } catch (e: Exception) {
                        println("Error saving abono: ${e.message}")
                    }
                }
            }
        )
    }
}

@Composable
fun CreditCardAbonoDialog(
    creditAccountName: String,
    usedCredit: Double,
    debitAccounts: List<String>,
    onDismiss: () -> Unit,
    onSaveAbono: (fromAccount: String, amount: Double, date: String) -> Unit
) {
    var selectedDebitAccount by remember { mutableStateOf(debitAccounts.firstOrNull() ?: "Lulo") }
    var amountText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(todayDateString()) }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text("Abono a $creditAccountName") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelector(
                    label = "Cuenta origen (Débito):",
                    selectedValue = selectedDebitAccount,
                    options = debitAccounts,
                    onSelect = { selectedDebitAccount = it }
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto del abono ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (usedCredit > 0) {
                    TextButton(
                        onClick = { amountText = (if (usedCredit % 1.0 == 0.0) usedCredit.toLong().toString() else usedCredit.toString()) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Pagar total usado (${usedCredit.formatCop()})",
                            fontSize = 12.sp,
                            color = OLED_GREEN,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = formatDateAutoDashes(it, dateText) },
                    label = { Text("Fecha (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parseAmount(amountText)
                    if (amt > 0 && selectedDebitAccount.isNotBlank()) {
                        onSaveAbono(selectedDebitAccount, amt, dateText.ifBlank { todayDateString() })
                    }
                },
                enabled = amountText.isNotBlank() && parseAmount(amountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White)
            ) {
                Text("Confirmar Abono", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = OLED_TEXT_MUTED) }
        }
    )
}

@Composable
fun CreditCardAbonoSidePanelForm(
    creditAccountName: String,
    usedCredit: Double,
    debitAccounts: List<String>,
    onCancel: () -> Unit,
    onSaveAbono: (fromAccount: String, amount: Double, date: String) -> Unit
) {
    var selectedDebitAccount by remember { mutableStateOf(debitAccounts.firstOrNull() ?: "Lulo") }
    var amountText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(todayDateString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Abono a $creditAccountName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )
                TextButton(onClick = onCancel, contentPadding = PaddingValues(0.dp)) {
                    Text("Cancelar", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                }
            }

            DropdownSelector(
                label = "Cuenta origen (Débito):",
                selectedValue = selectedDebitAccount,
                options = if (debitAccounts.isNotEmpty()) debitAccounts else listOf("Lulo", "Nequi", "Efectivo"),
                onSelect = { selectedDebitAccount = it }
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Monto del abono ($)", color = OLED_TEXT_MUTED) },
                visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (usedCredit > 0) {
                TextButton(
                    onClick = { amountText = (if (usedCredit % 1.0 == 0.0) usedCredit.toLong().toString() else usedCredit.toString()) },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Pagar total usado (${usedCredit.formatCop()})",
                        fontSize = 12.sp,
                        color = OLED_GREEN,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = formatDateAutoDashes(it, dateText) },
                label = { Text("Fecha (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val amt = parseAmount(amountText)
                if (amt > 0 && selectedDebitAccount.isNotBlank()) {
                    onSaveAbono(selectedDebitAccount, amt, dateText.ifBlank { todayDateString() })
                }
            },
            enabled = amountText.isNotBlank() && parseAmount(amountText) > 0,
            colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Confirmar Abono", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
