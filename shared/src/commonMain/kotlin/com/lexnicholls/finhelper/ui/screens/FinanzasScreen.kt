package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.SearchIcon
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.ObligationSourceType
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*
import kotlinx.coroutines.launch

@Composable
fun FinanzasSectionDesktop(
    customDisplayName: String,
    activeAccounts: List<String>,
    principalAccount: String,
    allTransactions: List<Transaction>,
    monthTransactions: List<Transaction>,
    scheduledPayments: List<ScheduledPayment>,
    accountDetailStates: List<AccountDetailState> = emptyList(),
    selectedYear: Int,
    selectedMonth: Int,
    selectedTxForEdit: Transaction?,
    onSelectTxForEdit: (Transaction?) -> Unit,
    onNewScheduledPaymentClick: () -> Unit,
    onEditScheduledPayment: (ScheduledPayment) -> Unit,
    onDeleteScheduledPayment: (ScheduledPayment) -> Unit,
    searchFocusRequester: FocusRequester,
    amountFocusRequester: FocusRequester,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var subTab by rememberSaveable { mutableStateOf("Movimientos") }
    var searchQuery by remember { mutableStateOf("") }
    var personFilter by remember { mutableStateOf("Todos") }

<<<<<<< Updated upstream
=======
    val personalDebts by Backend.personalDebts.collectAsState()
    var showAddDebtDialog by rememberSaveable { mutableStateOf(false) }
    var selectedDebtToEdit by remember { mutableStateOf<PersonalDebt?>(null) }
    var selectedAccountToEdit by remember { mutableStateOf<AccountItem?>(null) }
    var selectedDebtForPay by remember { mutableStateOf<PersonalDebt?>(null) }

>>>>>>> Stashed changes
    val currentUserEmail = Backend.currentUserEmail()
    val currentUserEmailStr = currentUserEmail ?: ""
    val filteredTransactions = remember(monthTransactions, personFilter, searchQuery, customDisplayName, currentUserEmail) {
        monthTransactions
            .filter { tx ->
                if (personFilter == "Todos") true
                else getPersonName(tx.createdBy, currentUserEmail, customDisplayName) == personFilter
            }
            .filter { tx ->
                if (searchQuery.isBlank()) true
                else {
                    val q = searchQuery.lowercase()
                    tx.description.lowercase().contains(q) ||
                            tx.category.lowercase().contains(q) ||
                            tx.account.lowercase().contains(q)
                }
            }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
            // Fila 1: Subtab Segmented Control
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OLED_BG,
                modifier = Modifier.border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Movimientos") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Movimientos" }
                    ) {
                        Text(
                            text = "Movimientos",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Movimientos") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Movimientos") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Programados") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Programados" }
                    ) {
                        Text(
                            text = "Programados",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Programados") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Programados") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
<<<<<<< Updated upstream
                }
            }

            // Fila 2: MonthSelectorRow centrado
            MonthSelectorRow(
                year = selectedYear,
                month = selectedMonth,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth
            )

            if (subTab == "Movimientos") {
                // Fila 3: Search bar (Ctrl + F) con SearchIcon como leadingIcon
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar... (Ctrl + F)", color = OLED_TEXT_MUTED, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(SearchIcon, contentDescription = "Buscar", tint = OLED_TEXT_MUTED, modifier = Modifier.size(16.dp))
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_SURFACE,
                        unfocusedContainerColor = OLED_SURFACE,
                        focusedBorderColor = OLED_BORDER,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
=======
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Deudas Naturales") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Deudas Naturales" }
                    ) {
                        Text(
                            text = "Deudas Naturales",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Deudas Naturales") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Deudas Naturales") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Plan") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Plan" }
                    ) {
                        Text(
                            text = "Plan de Pagos",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Plan") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Plan") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Fila 2: MonthSelectorRow centrado (Oculto en Deudas Naturales y Plan)
            if (subTab != "Deudas Naturales" && subTab != "Plan") {
                MonthSelectorRow(
                    year = selectedYear,
                    month = selectedMonth,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
>>>>>>> Stashed changes
                )

                PersonFilterRow(
                    selected = personFilter,
                    customDisplayName = customDisplayName,
                    onSelect = { personFilter = it }
                )

                // Structured Table View
                OledCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Table Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(OLED_NAV_BG)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Fecha", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.14f))
                            Text("Descripción", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.24f))
                            Text("Cuenta", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.16f))
                            Text("Categoría", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.16f))
                            Text("Usuario", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.14f))
                            Text("Monto", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.16f))
                        }
                        HorizontalDivider(color = OLED_BORDER)

                        if (filteredTransactions.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No hay movimientos registrados", color = OLED_TEXT_MUTED)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(filteredTransactions, key = { it.id ?: 0L }) { tx ->
                                    val isSelected = selectedTxForEdit?.id == tx.id
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val isHovered by interactionSource.collectIsHoveredAsState()

                                    val bg = when {
                                        isSelected -> Color(0xFF222228)
                                        isHovered -> Color(0xFF1C1C22)
                                        else -> Color.Transparent
                                    }
                                    val person = getPersonName(tx.createdBy, currentUserEmail, customDisplayName)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(bg)
                                            .border(1.dp, if (isSelected) OLED_GREEN else Color.Transparent)
                                            .hoverable(interactionSource)
                                            .clickable { onSelectTxForEdit(tx) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tx.date, fontSize = 12.sp, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.14f))
                                        Text(
                                            tx.description.ifBlank { tx.category },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OLED_TEXT_PRIMARY,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.24f)
                                        )
                                        Text(tx.account, fontSize = 12.sp, color = OLED_TEXT_PRIMARY, modifier = Modifier.weight(0.16f))
                                        Text(tx.category, fontSize = 12.sp, color = OLED_TEXT_MUTED, modifier = Modifier.weight(0.16f))
                                        Text(
                                            person,
                                            fontSize = 12.sp,
                                            color = OLED_TEXT_MUTED,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.14f)
                                        )

                                        val amtColor = when (tx.type) {
                                            "INCOME" -> OLED_GREEN
                                            "TRANSFER" -> OLED_BLUE
                                            else -> OLED_RED
                                        }
                                        val prefix = if (tx.type == "INCOME") "+" else if (tx.type == "EXPENSE") "-" else ""
                                        Text(
                                            "$prefix${tx.amount.formatCop()}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = amtColor,
                                            modifier = Modifier.weight(0.16f)
                                        )
                                    }
                                    HorizontalDivider(color = OLED_BORDER.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
<<<<<<< Updated upstream
            } else {
                ProgramadosView(
                    scheduledPayments = scheduledPayments,
                    selectedYear = selectedYear,
                    selectedMonth = selectedMonth,
                    onMarkAsPaid = { payment -> scope.launch { Backend.markScheduledPaymentAsPaid(payment) } },
                    onEdit = onEditScheduledPayment,
                    onDelete = onDeleteScheduledPayment,
                    onNewScheduledPaymentClick = onNewScheduledPaymentClick,
                    modifier = Modifier.weight(1f)
                )
=======
                "Programados" -> {
                    ProgramadosView(
                        scheduledPayments = scheduledPayments,
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        onMarkAsPaid = { payment -> scope.launch { Backend.markScheduledPaymentAsPaid(payment) } },
                        onEdit = onEditScheduledPayment,
                        onDelete = onDeleteScheduledPayment,
                        onNewScheduledPaymentClick = onNewScheduledPaymentClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                "Deudas Naturales" -> {
                    PersonalDebtsSection(
                        personalDebts = personalDebts,
                        onAddDebtClick = { showAddDebtDialog = true },
                        onPayDebtClick = { debt -> selectedDebtForPay = debt },
                        onDeleteDebtClick = { debt -> scope.launch { debt.id?.let { Backend.deletePersonalDebt(it) } } },
                        onEditDebtClick = { debt -> selectedDebtToEdit = debt },
                        modifier = Modifier.weight(1f)
                    )
                }
                "Plan" -> {
                    DebtPlanScreen(
                        accountDetailStates = accountDetailStates,
                        personalDebts = personalDebts,
                        scheduledPayments = scheduledPayments,
                        activeAccounts = activeAccounts,
                        principalAccount = principalAccount,
                        onPayObligation = { obl, amt, srcAcc ->
                            scope.launch {
                                val tx = Transaction(
                                    description = "Abono a ${obl.name}",
                                    amount = amt,
                                    category = obl.debtCategory.displayName,
                                    type = "EXPENSE",
                                    account = srcAcc,
                                    date = todayDateString(),
                                    createdBy = currentUserEmail
                                )
                                Backend.addTransaction(tx)

                                when (obl.sourceType) {
                                    ObligationSourceType.PERSONAL_DEBT -> {
                                        val d = personalDebts.firstOrNull { it.id == obl.originalId }
                                        if (d != null) Backend.payPersonalDebt(d, amt)
                                    }
                                    ObligationSourceType.SCHEDULED_PAYMENT -> {
                                        val s = scheduledPayments.firstOrNull { it.id?.toString() == obl.originalId }
                                        if (s != null) Backend.markScheduledPaymentAsPaid(s)
                                    }
                                    ObligationSourceType.ACCOUNT_CREDIT -> {}
                                }
                            }
                        },
                        onEditObligation = { obl ->
                            when (obl.sourceType) {
                                ObligationSourceType.PERSONAL_DEBT -> {
                                    val d = personalDebts.firstOrNull { it.id == obl.originalId || it.personName.equals(obl.name.replace("Deuda: ", "").substringBefore(" ("), ignoreCase = true) }
                                    selectedDebtToEdit = d
                                }
                                ObligationSourceType.SCHEDULED_PAYMENT -> {
                                    val s = scheduledPayments.firstOrNull { it.id?.toString() == obl.originalId || it.title.equals(obl.name, ignoreCase = true) }
                                    if (s != null) onEditScheduledPayment(s)
                                }
                                ObligationSourceType.ACCOUNT_CREDIT -> {
                                    scope.launch {
                                        val accs = Backend.getAccounts(currentUserEmail ?: "")
                                        val acc = accs.firstOrNull { it.id?.toString() == obl.originalId || it.name.equals(obl.name, ignoreCase = true) }
                                        if (acc != null) selectedAccountToEdit = acc
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
>>>>>>> Stashed changes
            }
        }

        if (showAddDebtDialog || selectedDebtToEdit != null) {
            PersonalDebtFormDialog(
                debtToEdit = selectedDebtToEdit,
                onDismiss = {
                    showAddDebtDialog = false
                    selectedDebtToEdit = null
                },
                onSave = { debt ->
                    scope.launch {
                        if (debt.id != null) {
                            Backend.updatePersonalDebt(debt)
                        } else {
                            Backend.addPersonalDebt(debt)
                        }
                    }
                    showAddDebtDialog = false
                    selectedDebtToEdit = null
                }
            )
        }
<<<<<<< Updated upstream
    }
=======

        if (selectedAccountToEdit != null) {
            AccountFormDialog(
                accountToEdit = selectedAccountToEdit,
                onDismiss = { selectedAccountToEdit = null },
                onSave = { acc ->
                    scope.launch { Backend.updateAccount(acc) }
                    selectedAccountToEdit = null
                }
            )
        }

        selectedDebtForPay?.let { debtToPay ->
            PayPersonalDebtDialog(
                debt = debtToPay,
                activeAccounts = activeAccounts,
                principalAccount = principalAccount,
                onDismiss = { selectedDebtForPay = null },
                onConfirmPay = { amt, selectedAcc, createTx ->
                    selectedDebtForPay = null
                    scope.launch { Backend.payPersonalDebt(debtToPay, amt, selectedAcc, createTx) }
                }
            )
        }
>>>>>>> Stashed changes
}

@Composable
fun TransactionSidePanelForm(
    transactionToEdit: Transaction?,
    activeAccounts: List<String>,
    principalAccount: String,
    amountFocusRequester: FocusRequester,
    onCancelEdit: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val isEdit = transactionToEdit != null
    val initialType = transactionToEdit?.type ?: "EXPENSE"

    var description by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.description ?: "") }
    var amountText by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.amount?.let { if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else "" } ?: "") }
    var type by remember(transactionToEdit) { mutableStateOf(initialType) }
    var category by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.category ?: getCategoriesForType(initialType).first()) }
    var account by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.account ?: principalAccount) }
    var destinationAccount by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.destinationAccount ?: activeAccounts.getOrElse(1) { "Bancolombia" }) }
    var dateText by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.date?.ifBlank { todayDateString() } ?: todayDateString()) }

    val categories = getCategoriesForType(type)

    LaunchedEffect(transactionToEdit) {
        withFrameNanos { }
        runCatching { amountFocusRequester.requestFocus() }
    }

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
                    text = if (isEdit) "Editar Movimiento" else "Nuevo Movimiento",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )

                if (isEdit) {
                    TextButton(onClick = onCancelEdit, contentPadding = PaddingValues(0.dp)) {
                        Text("Cancelar edición", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                    }
                }
            }

            // Type Selector Chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FilterChip(
                    selected = type == "EXPENSE",
                    onClick = { type = "EXPENSE"; category = EXPENSE_CATEGORIES.first() },
                    label = { Text("Gasto", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = type == "INCOME",
                    onClick = { type = "INCOME"; category = INCOME_CATEGORIES.first() },
                    label = { Text("Ingreso", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = type == "TRANSFER",
                    onClick = { type = "TRANSFER"; category = "Transferencia" },
                    label = { Text("Transf.", fontSize = 11.sp) }
                )
            }

            if (type != "TRANSFER") {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocusRequester)
            )

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = formatDateAutoDashes(it, dateText) },
                label = { Text("Fecha (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (type == "TRANSFER") {
                DropdownSelector(
                    label = "Cuenta Origen:",
                    selectedValue = account,
                    options = activeAccounts,
                    onSelect = { account = it }
                )
                DropdownSelector(
                    label = "Cuenta Destino:",
                    selectedValue = destinationAccount,
                    options = activeAccounts,
                    onSelect = { destinationAccount = it }
                )
            } else {
                DropdownSelector(
                    label = "Categoría:",
                    selectedValue = category,
                    options = categories,
                    onSelect = { category = it }
                )
                DropdownSelector(
                    label = "Cuenta:",
                    selectedValue = account,
                    options = activeAccounts,
                    onSelect = { account = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isEdit && transactionToEdit != null) {
                OutlinedButton(
                    onClick = { onDelete(transactionToEdit) },
                    border = BorderStroke(1.dp, OLED_RED),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Text("Eliminar", color = OLED_RED, fontSize = 12.sp)
                }
            }

            Button(
                onClick = {
                    val amt = parseAmount(amountText)
                    val finalTx = (transactionToEdit ?: Transaction()).copy(
                        id = transactionToEdit?.id,
                        description = if (type == "TRANSFER") "Transferencia de $account a $destinationAccount" else description,
                        amount = amt,
                        category = if (type == "TRANSFER") "Transferencia" else category,
                        type = type,
                        account = account,
                        destinationAccount = if (type == "TRANSFER") destinationAccount else null,
                        date = dateText.ifBlank { todayDateString() }
                    )
                    onSave(finalTx)
                    if (transactionToEdit == null) {
                        description = ""
                        amountText = ""
                        dateText = todayDateString()
                        account = principalAccount
                        category = getCategoriesForType(type).first()
                    }
                },
                enabled = amountText.isNotBlank() && parseAmount(amountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEdit) "Actualizar" else "Guardar Movimiento", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun FinanzasSectionMobile(
    customDisplayName: String,
    activeAccounts: List<String>,
    principalAccount: String,
    allTransactions: List<Transaction>,
    monthTransactions: List<Transaction>,
    scheduledPayments: List<ScheduledPayment>,
    accountDetailStates: List<AccountDetailState> = emptyList(),
    selectedYear: Int,
    selectedMonth: Int,
    onNewScheduledPaymentClick: () -> Unit,
    onEditScheduledPayment: (ScheduledPayment) -> Unit,
    onDeleteScheduledPayment: (ScheduledPayment) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var subTab by rememberSaveable { mutableStateOf("Movimientos") }
    var debtSubTab by rememberSaveable { mutableStateOf("DEBO") }
    var searchQuery by remember { mutableStateOf("") }
    var personFilter by remember { mutableStateOf("Todos") }
    val searchFocusRequester = remember { FocusRequester() }

    var selectedTxForEdit by remember { mutableStateOf<Transaction?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

<<<<<<< Updated upstream
=======
    val personalDebts by Backend.personalDebts.collectAsState()
    var showAddDebtDialog by rememberSaveable { mutableStateOf(false) }
    var selectedDebtToEdit by remember { mutableStateOf<PersonalDebt?>(null) }
    var selectedAccountToEdit by remember { mutableStateOf<AccountItem?>(null) }
    var selectedDebtForPay by remember { mutableStateOf<PersonalDebt?>(null) }

>>>>>>> Stashed changes
    val currentUserEmail = Backend.currentUserEmail()
    val filteredTransactions = remember(monthTransactions, personFilter, searchQuery, customDisplayName, currentUserEmail) {
        monthTransactions
            .filter { tx ->
                if (personFilter == "Todos") true
                else getPersonName(tx.createdBy, currentUserEmail, customDisplayName) == personFilter
            }
            .filter { tx ->
                if (searchQuery.isBlank()) true
                else {
                    val q = searchQuery.lowercase()
                    tx.description.lowercase().contains(q) ||
                            tx.category.lowercase().contains(q) ||
                            tx.account.lowercase().contains(q)
                }
            }
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
    }

<<<<<<< Updated upstream
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fila 1: Selector segmentado (Movimientos | Programados) a la izquierda y Botón Píldora (+ Movimiento / + Pago) a la derecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
=======
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
>>>>>>> Stashed changes
        ) {
            // Fila 1: Selector segmentado a todo el ancho (4 pestañas con distribución equitativa)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OLED_BG,
<<<<<<< Updated upstream
                modifier = Modifier.border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Movimientos") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Movimientos" }
                    ) {
                        Text(
                            text = "Movimientos",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Movimientos") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Movimientos") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Programados") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier.clickable { subTab = "Programados" }
                    ) {
                        Text(
                            text = "Programados",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (subTab == "Programados") FontWeight.Bold else FontWeight.Normal,
                            color = if (subTab == "Programados") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
=======
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(2.dp)) {
                    listOf(
                        "Movimientos" to "Movimientos",
                        "Programados" to "Programados",
                        "Deudas Naturales" to "Deudas",
                        "Plan" to "Plan"
                    ).forEach { (tabKey, tabLabel) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (subTab == tabKey) OLED_SURFACE else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { subTab = tabKey }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tabLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (subTab == tabKey) FontWeight.Bold else FontWeight.Normal,
                                    color = if (subTab == tabKey) OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
>>>>>>> Stashed changes
                    }
                }
            }

<<<<<<< Updated upstream
            Button(
                onClick = {
                    if (subTab == "Programados") {
                        onNewScheduledPaymentClick()
                    } else {
                        showAddDialog = true
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (subTab == "Programados") OLED_AMBER else Color.White,
                    contentColor = OLED_BG
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(14.dp))
                    Text(if (subTab == "Programados") "Pago" else "Movimiento", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Fila 2: MonthSelectorRow centrado horizontalmente
        MonthSelectorRow(
            year = selectedYear,
            month = selectedMonth,
            onPrevMonth = onPrevMonth,
            onNextMonth = onNextMonth
        )

        // Fila 3: Barra de búsqueda Buscar... con SearchIcon como leadingIcon
        if (subTab == "Movimientos") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar...", color = OLED_TEXT_MUTED, fontSize = 12.sp) },
                leadingIcon = {
                    Icon(SearchIcon, contentDescription = "Buscar", tint = OLED_TEXT_MUTED, modifier = Modifier.size(16.dp))
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = OLED_SURFACE,
                    unfocusedContainerColor = OLED_SURFACE,
                    focusedBorderColor = OLED_BORDER,
                    unfocusedBorderColor = OLED_BORDER,
                    focusedTextColor = OLED_TEXT_PRIMARY,
                    unfocusedTextColor = OLED_TEXT_PRIMARY
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester)
            )

            PersonFilterRow(
                selected = personFilter,
                customDisplayName = customDisplayName,
                onSelect = { personFilter = it }
            )

            // Transactions list
            if (filteredTransactions.isEmpty()) {
                OledCard {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No hay movimientos registrados", color = OLED_TEXT_MUTED, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                filteredTransactions.forEach { tx ->
                    TransactionItemCard(
                        transaction = tx,
                        customDisplayName = customDisplayName,
                        onEdit = { selectedTxForEdit = tx },
                        onDelete = {
                            scope.launch { tx.id?.let { Backend.deleteTransaction(it) } }
                        }
                    )
                }
            }
        } else {
            ProgramadosView(
                scheduledPayments = scheduledPayments,
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                onMarkAsPaid = { payment -> scope.launch { Backend.markScheduledPaymentAsPaid(payment) } },
                onEdit = onEditScheduledPayment,
                onDelete = onDeleteScheduledPayment,
                onNewScheduledPaymentClick = onNewScheduledPaymentClick,
                modifier = Modifier.fillMaxWidth(),
                scrollable = false
            )
        }
=======
            // Fila 2: MonthSelectorRow centrado horizontalmente (Oculto en Deudas Naturales y Plan)
            if (subTab != "Deudas Naturales" && subTab != "Plan") {
                MonthSelectorRow(
                    year = selectedYear,
                    month = selectedMonth,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
                )
            }

            when (subTab) {
                "Movimientos" -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar...", color = OLED_TEXT_MUTED, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(SearchIcon, contentDescription = "Buscar", tint = OLED_TEXT_MUTED, modifier = Modifier.size(16.dp))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_SURFACE,
                            unfocusedContainerColor = OLED_SURFACE,
                            focusedBorderColor = OLED_BORDER,
                            unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY,
                            unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                    )

                    PersonFilterRow(
                        selected = personFilter,
                        customDisplayName = customDisplayName,
                        onSelect = { personFilter = it }
                    )

                    if (filteredTransactions.isEmpty()) {
                        OledCard {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No hay movimientos registrados", color = OLED_TEXT_MUTED, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        filteredTransactions.forEach { tx ->
                            TransactionItemCard(
                                transaction = tx,
                                customDisplayName = customDisplayName,
                                onEdit = { selectedTxForEdit = tx },
                                onDelete = {
                                    scope.launch { tx.id?.let { Backend.deleteTransaction(it) } }
                                }
                            )
                        }
                    }
                }
                "Programados" -> {
                    ProgramadosView(
                        scheduledPayments = scheduledPayments,
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        onMarkAsPaid = { payment -> scope.launch { Backend.markScheduledPaymentAsPaid(payment) } },
                        onEdit = onEditScheduledPayment,
                        onDelete = onDeleteScheduledPayment,
                        onNewScheduledPaymentClick = onNewScheduledPaymentClick,
                        modifier = Modifier.fillMaxWidth(),
                        scrollable = false
                    )
                }
                "Deudas Naturales" -> {
                    PersonalDebtsSection(
                        personalDebts = personalDebts,
                        onAddDebtClick = {
                            selectedDebtToEdit = null
                            showAddDebtDialog = true
                        },
                        onPayDebtClick = { debt -> selectedDebtForPay = debt },
                        onDeleteDebtClick = { debt -> scope.launch { debt.id?.let { Backend.deletePersonalDebt(it) } } },
                        onEditDebtClick = { debt -> selectedDebtToEdit = debt },
                        modifier = Modifier.fillMaxWidth(),
                        scrollable = false,
                        selectedDebtTab = debtSubTab,
                        onDebtTabChange = { debtSubTab = it }
                    )
                }
                "Plan" -> {
                    DebtPlanScreen(
                        accountDetailStates = accountDetailStates,
                        personalDebts = personalDebts,
                        scheduledPayments = scheduledPayments,
                        activeAccounts = activeAccounts,
                        principalAccount = principalAccount,
                        onPayObligation = { obl, amt, srcAcc ->
                            scope.launch {
                                val tx = Transaction(
                                    description = "Abono a ${obl.name}",
                                    amount = amt,
                                    category = obl.debtCategory.displayName,
                                    type = "EXPENSE",
                                    account = srcAcc,
                                    date = todayDateString(),
                                    createdBy = currentUserEmail
                                )
                                Backend.addTransaction(tx)

                                when (obl.sourceType) {
                                    ObligationSourceType.PERSONAL_DEBT -> {
                                        val d = personalDebts.firstOrNull { it.id == obl.originalId }
                                        if (d != null) Backend.payPersonalDebt(d, amt)
                                    }
                                    ObligationSourceType.SCHEDULED_PAYMENT -> {
                                        val s = scheduledPayments.firstOrNull { it.id?.toString() == obl.originalId }
                                        if (s != null) Backend.markScheduledPaymentAsPaid(s)
                                    }
                                    ObligationSourceType.ACCOUNT_CREDIT -> {}
                                }
                            }
                        },
                        onEditObligation = { obl ->
                            when (obl.sourceType) {
                                ObligationSourceType.PERSONAL_DEBT -> {
                                    val d = personalDebts.firstOrNull { it.id == obl.originalId || it.personName.equals(obl.name.replace("Deuda: ", "").substringBefore(" ("), ignoreCase = true) }
                                    selectedDebtToEdit = d
                                }
                                ObligationSourceType.SCHEDULED_PAYMENT -> {
                                    val s = scheduledPayments.firstOrNull { it.id?.toString() == obl.originalId || it.title.equals(obl.name, ignoreCase = true) }
                                    if (s != null) onEditScheduledPayment(s)
                                }
                                ObligationSourceType.ACCOUNT_CREDIT -> {
                                    scope.launch {
                                        val accs = Backend.getAccounts(currentUserEmail ?: "")
                                        val acc = accs.firstOrNull { it.id?.toString() == obl.originalId || it.name.equals(obl.name, ignoreCase = true) }
                                        if (acc != null) selectedAccountToEdit = acc
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        scrollable = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        val fabText = when (subTab) {
            "Programados" -> "Nuevo pago"
            "Deudas Naturales" -> "Nueva deuda"
            "Plan" -> "Nuevo abono"
            else -> "Nuevo movimiento"
        }
        val fabBgColor = when (subTab) {
            "Programados" -> OLED_AMBER
            "Deudas Naturales" -> if (debtSubTab == "DEBO") Color(0xFFEF4444) else Color(0xFF22C55E)
            "Plan" -> Color(0xFF10B981)
            else -> Color(0xFF22C55E)
        }
        val fabContentColor = when (subTab) {
            "Deudas Naturales" -> if (debtSubTab == "DEBO") Color.White else OLED_BG
            else -> OLED_BG
        }

        // Botón de acción flotante (FAB) cómodo en la esquina inferior derecha
        ExtendedFloatingActionButton(
            onClick = {
                when (subTab) {
                    "Programados" -> onNewScheduledPaymentClick()
                    "Deudas Naturales" -> {
                        selectedDebtToEdit = null
                        showAddDebtDialog = true
                    }
                    else -> showAddDialog = true
                }
            },
            icon = { Icon(PlusIcon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            text = {
                Text(
                    text = fabText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            },
            containerColor = fabBgColor,
            contentColor = fabContentColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp)
        )
>>>>>>> Stashed changes
    }

    if (selectedTxForEdit != null) {
        TransactionFormDialog(
            transactionToEdit = selectedTxForEdit,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { selectedTxForEdit = null },
            onSave = { tx ->
                scope.launch { Backend.updateTransaction(tx) }
                selectedTxForEdit = null
            },
            onDelete = { txToDelete ->
                scope.launch { txToDelete.id?.let { Backend.deleteTransaction(it) } }
                selectedTxForEdit = null
            }
        )
    }

    if (showAddDialog) {
        TransactionFormDialog(
            transactionToEdit = null,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { showAddDialog = false },
            onSave = { tx ->
                scope.launch { Backend.addTransaction(tx) }
                showAddDialog = false
            }
        )
    }
<<<<<<< Updated upstream
=======

    if (showAddDebtDialog || selectedDebtToEdit != null) {
        PersonalDebtFormDialog(
            debtToEdit = selectedDebtToEdit,
            onDismiss = {
                showAddDebtDialog = false
                selectedDebtToEdit = null
            },
            onSave = { debt ->
                scope.launch {
                    if (debt.id != null) {
                        Backend.updatePersonalDebt(debt)
                    } else {
                        Backend.addPersonalDebt(debt)
                    }
                }
                showAddDebtDialog = false
                selectedDebtToEdit = null
            }
        )
    }

    if (selectedAccountToEdit != null) {
        AccountFormDialog(
            accountToEdit = selectedAccountToEdit,
            onDismiss = { selectedAccountToEdit = null },
            onSave = { acc ->
                scope.launch { Backend.updateAccount(acc) }
                selectedAccountToEdit = null
            }
        )
    }

    selectedDebtForPay?.let { debtToPay ->
        PayPersonalDebtDialog(
            debt = debtToPay,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { selectedDebtForPay = null },
            onConfirmPay = { amt, selectedAcc, createTx ->
                selectedDebtForPay = null
                scope.launch { Backend.payPersonalDebt(debtToPay, amt, selectedAcc, createTx) }
            }
        )
    }
>>>>>>> Stashed changes
}

@Composable
fun ProgramadosView(
    scheduledPayments: List<ScheduledPayment>,
    selectedYear: Int,
    selectedMonth: Int,
    onMarkAsPaid: (ScheduledPayment) -> Unit,
    onEdit: (ScheduledPayment) -> Unit,
    onDelete: (ScheduledPayment) -> Unit,
    onNewScheduledPaymentClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true
) {
    val totalPending = scheduledPayments.sumOf { it.amount }
    val cardBills = scheduledPayments.filter { it.isCreditCardBill }
    val upcoming = scheduledPayments.filter { !it.isCreditCardBill }

    Box(modifier = modifier) {
        val colModifier = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier

        Column(
            modifier = colModifier,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OledCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Text(
                        text = "POR PAGAR · ${MONTH_NAMES.getOrElse(selectedMonth - 1) { "MES" }.uppercase()} $selectedYear",
                        style = MaterialTheme.typography.labelSmall,
                        color = OLED_TEXT_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = totalPending.formatCop(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_AMBER,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

        if (cardBills.isNotEmpty()) {
            Text("FACTURAS DE TARJETAS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_AMBER)
            cardBills.forEach { payment ->
                ScheduledItemCard(
                    payment = payment,
                    onMarkAsPaid = { onMarkAsPaid(payment) },
                    onEdit = { onEdit(payment) },
                    onDelete = { onDelete(payment) }
                )
            }
        }

        Text("ESTA SEMANA / PRÓXIMOS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
        if (upcoming.isEmpty() && cardBills.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No hay pagos programados aún", color = OLED_TEXT_MUTED)
            }
        } else {
            upcoming.forEach { payment ->
                ScheduledItemCard(
                    payment = payment,
                    onMarkAsPaid = { onMarkAsPaid(payment) },
                    onEdit = { onEdit(payment) },
                    onDelete = { onDelete(payment) }
                )
            }
        }
    }
}
}

@Composable
fun FinanzasSection(
    customDisplayName: String,
    activeAccounts: List<String>,
    principalAccount: String,
    allTransactions: List<Transaction>,
    monthTransactions: List<Transaction>,
    scheduledPayments: List<ScheduledPayment>,
    selectedYear: Int,
    selectedMonth: Int,
    onNewScheduledPaymentClick: () -> Unit = {},
    onEditScheduledPayment: (ScheduledPayment) -> Unit = {},
    onDeleteScheduledPayment: (ScheduledPayment) -> Unit = {},
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    FinanzasSectionMobile(
        customDisplayName = customDisplayName,
        activeAccounts = activeAccounts,
        principalAccount = principalAccount,
        allTransactions = allTransactions,
        monthTransactions = monthTransactions,
        scheduledPayments = scheduledPayments,
        selectedYear = selectedYear,
        selectedMonth = selectedMonth,
        onNewScheduledPaymentClick = onNewScheduledPaymentClick,
        onEditScheduledPayment = onEditScheduledPayment,
        onDeleteScheduledPayment = onDeleteScheduledPayment,
        onPrevMonth = onPrevMonth,
        onNextMonth = onNextMonth
    )
}
