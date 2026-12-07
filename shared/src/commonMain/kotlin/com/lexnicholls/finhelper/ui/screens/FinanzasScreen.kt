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
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.PersonalDebt
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.SearchIcon
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.Transaction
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
    var subTab by remember { mutableStateOf("Movimientos") }
    var searchQuery by remember { mutableStateOf("") }
    var personFilter by remember { mutableStateOf("Todos") }

    val personalDebts by Backend.personalDebts.collectAsState()
    var showAddDebtDialog by remember { mutableStateOf(false) }
    var selectedDebtForPay by remember { mutableStateOf<PersonalDebt?>(null) }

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

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Column (65%): Structured Table / List
        Column(
            modifier = Modifier.weight(0.65f).fillMaxHeight(),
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
                }
            }

            // Fila 2: MonthSelectorRow centrado (Oculto en Deudas Naturales)
            if (subTab != "Deudas Naturales") {
                MonthSelectorRow(
                    year = selectedYear,
                    month = selectedMonth,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
                )
            }

            when (subTab) {
                "Movimientos" -> {
                    // Search bar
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
                    )

                    PersonFilterRow(
                        selected = personFilter,
                        customDisplayName = customDisplayName,
                        onSelect = { personFilter = it }
                    )

                    OledCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.fillMaxSize()) {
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
                        modifier = Modifier.weight(1f)
                    )
                }
                "Deudas Naturales" -> {
                    PersonalDebtsSection(
                        personalDebts = personalDebts,
                        onAddDebtClick = { showAddDebtDialog = true },
                        onPayDebtClick = { debt -> selectedDebtForPay = debt },
                        onDeleteDebtClick = { debt -> scope.launch { debt.id?.let { Backend.deletePersonalDebt(it) } } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Right Column (35%): Permanent Side Panel for Creation / Editing
        OledCard(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight()
        ) {
            TransactionSidePanelForm(
                transactionToEdit = selectedTxForEdit,
                activeAccounts = activeAccounts,
                principalAccount = principalAccount,
                amountFocusRequester = amountFocusRequester,
                onCancelEdit = { onSelectTxForEdit(null) },
                onSave = { tx ->
                    scope.launch {
                        if (tx.id != null) Backend.updateTransaction(tx)
                        else Backend.addTransaction(tx)
                    }
                    onSelectTxForEdit(null)
                },
                onDelete = { txToDelete ->
                    scope.launch { txToDelete.id?.let { Backend.deleteTransaction(it) } }
                    onSelectTxForEdit(null)
                }
            )
        }
    }

    if (showAddDebtDialog) {
        PersonalDebtFormDialog(
            onDismiss = { showAddDebtDialog = false },
            onSave = { debt ->
                scope.launch { Backend.addPersonalDebt(debt) }
                showAddDebtDialog = false
            }
        )
    }

    if (selectedDebtForPay != null) {
        PayPersonalDebtDialog(
            debt = selectedDebtForPay!!,
            onDismiss = { selectedDebtForPay = null },
            onConfirmPay = { amt ->
                scope.launch { Backend.payPersonalDebt(selectedDebtForPay!!, amt) }
                selectedDebtForPay = null
            }
        )
    }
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
    selectedYear: Int,
    selectedMonth: Int,
    onNewScheduledPaymentClick: () -> Unit,
    onEditScheduledPayment: (ScheduledPayment) -> Unit,
    onDeleteScheduledPayment: (ScheduledPayment) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var subTab by remember { mutableStateOf("Movimientos") }
    var searchQuery by remember { mutableStateOf("") }
    var personFilter by remember { mutableStateOf("Todos") }
    val searchFocusRequester = remember { FocusRequester() }

    var selectedTxForEdit by remember { mutableStateOf<Transaction?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val personalDebts by Backend.personalDebts.collectAsState()
    var showAddDebtDialog by remember { mutableStateOf(false) }
    var selectedDebtForPay by remember { mutableStateOf<PersonalDebt?>(null) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fila 1: Selector segmentado a la izquierda y Botón Píldora a la derecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OLED_BG,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .border(1.dp, OLED_BORDER, RoundedCornerShape(20.dp))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Movimientos") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { subTab = "Movimientos" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Movimientos",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (subTab == "Movimientos") FontWeight.Bold else FontWeight.Normal,
                                color = if (subTab == "Movimientos") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Programados") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { subTab = "Programados" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Programados",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (subTab == "Programados") FontWeight.Bold else FontWeight.Normal,
                                color = if (subTab == "Programados") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (subTab == "Deudas Naturales") OLED_SURFACE else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { subTab = "Deudas Naturales" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Deudas",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (subTab == "Deudas Naturales") FontWeight.Bold else FontWeight.Normal,
                                color = if (subTab == "Deudas Naturales") OLED_TEXT_PRIMARY else OLED_TEXT_MUTED,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Button(
                onClick = {
                    when (subTab) {
                        "Programados" -> onNewScheduledPaymentClick()
                        "Deudas Naturales" -> showAddDebtDialog = true
                        else -> showAddDialog = true
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (subTab) {
                        "Programados" -> OLED_AMBER
                        "Deudas Naturales" -> OLED_GREEN
                        else -> Color.White
                    },
                    contentColor = OLED_BG
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(14.dp))
                    Text(
                        text = when (subTab) {
                            "Programados" -> "Pago"
                            "Deudas Naturales" -> "Deuda"
                            else -> "Mov."
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Fila 2: MonthSelectorRow centrado horizontalmente (Oculto en Deudas Naturales)
        if (subTab != "Deudas Naturales") {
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
                    onAddDebtClick = { showAddDebtDialog = true },
                    onPayDebtClick = { debt -> selectedDebtForPay = debt },
                    onDeleteDebtClick = { debt -> scope.launch { debt.id?.let { Backend.deletePersonalDebt(it) } } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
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

    if (showAddDebtDialog) {
        PersonalDebtFormDialog(
            onDismiss = { showAddDebtDialog = false },
            onSave = { debt ->
                scope.launch { Backend.addPersonalDebt(debt) }
                showAddDebtDialog = false
            }
        )
    }

    if (selectedDebtForPay != null) {
        PayPersonalDebtDialog(
            debt = selectedDebtForPay!!,
            onDismiss = { selectedDebtForPay = null },
            onConfirmPay = { amt ->
                scope.launch { Backend.payPersonalDebt(selectedDebtForPay!!, amt) }
                selectedDebtForPay = null
            }
        )
    }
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

    val colModifier = if (scrollable) modifier.verticalScroll(rememberScrollState()) else modifier

    Column(
        modifier = colModifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OledCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("POR PAGAR · ${MONTH_NAMES.getOrElse(selectedMonth - 1) { "MES" }.uppercase()} $selectedYear", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(totalPending.formatCop(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = OLED_AMBER)
                }

                if (onNewScheduledPaymentClick != null) {
                    Button(
                        onClick = onNewScheduledPaymentClick,
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_AMBER, contentColor = OLED_BG),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(16.dp))
                            Text("+ Pago Programado", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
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
