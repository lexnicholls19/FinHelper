package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.CategoryItem
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.TrashIcon
import com.lexnicholls.finhelper.domain.DebtCategory
import com.lexnicholls.finhelper.domain.isCredit
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*

@Composable
fun TransactionFormDialog(
    transactionToEdit: Transaction?,
    activeAccounts: List<String>,
    principalAccount: String,
    lockedAccountName: String? = null,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit = {}
) {
    val isEdit = transactionToEdit != null
    val allAccounts by Backend.accounts.collectAsState()

    val defaultAccount = transactionToEdit?.account ?: lockedAccountName ?: principalAccount
    val isLockedAccountCredit = remember(lockedAccountName, allAccounts) {
        if (lockedAccountName == null) false
        else {
            val acc = allAccounts.firstOrNull { it.name.trim().equals(lockedAccountName.trim(), ignoreCase = true) }
            acc?.isCredit == true || lockedAccountName.contains("crédito", ignoreCase = true) || lockedAccountName.contains("credito", ignoreCase = true)
        }
    }

    val initialType = transactionToEdit?.type ?: "EXPENSE"

    val accountOptions = remember(activeAccounts, transactionToEdit, lockedAccountName) {
        val list = activeAccounts.toMutableList()
        if (transactionToEdit != null && transactionToEdit.account.isNotBlank() && list.none { it.equals(transactionToEdit.account, ignoreCase = true) }) {
            list.add(transactionToEdit.account)
        }
        if (lockedAccountName != null && list.none { it.equals(lockedAccountName, ignoreCase = true) }) {
            list.add(lockedAccountName)
        }
        list
    }

    var type by rememberSaveable(transactionToEdit) { mutableStateOf(initialType) }

    val allCategories by Backend.categories.collectAsState()
    val categories = remember(type, allCategories) { getCategoriesForType(type, allCategories) }

    var description by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.description ?: "") }
    var amountText by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.amount?.let { if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else "" } ?: "") }
    var category by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.category ?: categories.firstOrNull() ?: "Mercado") }
    var account by rememberSaveable(transactionToEdit, lockedAccountName) { mutableStateOf(defaultAccount) }
    var destinationAccount by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.destinationAccount ?: accountOptions.getOrElse(1) { "Bancolombia" }) }
    var dateText by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.date?.ifBlank { todayDateString() } ?: todayDateString()) }

    val isCurrentAccountCredit = remember(account, allAccounts) {
        val accItem = allAccounts.firstOrNull { it.name.trim().equals(account.trim(), ignoreCase = true) }
        accItem?.isCredit == true || account.contains("crédito", ignoreCase = true) || account.contains("credito", ignoreCase = true)
    }

    var installmentsText by rememberSaveable(transactionToEdit) { mutableStateOf(transactionToEdit?.installments?.toString() ?: "1") }

    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isEdit) "Editar Transacción" else "Nueva Transacción")

                if (isEdit && transactionToEdit != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = TrashIcon,
                            contentDescription = "Eliminar",
                            tint = OLED_RED,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = {
                            type = "EXPENSE"
                            category = getCategoriesForType("EXPENSE", allCategories).firstOrNull() ?: "Mercado"
                        },
                        label = { Text("Gasto", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = {
                            type = "INCOME"
                            category = getCategoriesForType("INCOME", allCategories).firstOrNull() ?: "Nómina"
                        },
                        label = { Text("Ingreso", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = type == "TRANSFER",
                        onClick = { type = "TRANSFER"; category = "Transferencia" },
                        label = { Text("Transf.", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (type == "TRANSFER") "Descripción (Opcional)" else "Descripción", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    if (lockedAccountName == null) {
                        DropdownSelector(
                            label = "Cuenta Origen:",
                            selectedValue = account,
                            options = accountOptions,
                            onSelect = { account = it }
                        )
                    }
                    DropdownSelector(
                        label = "Cuenta Destino:",
                        selectedValue = destinationAccount,
                        options = accountOptions,
                        onSelect = { destinationAccount = it }
                    )
                } else {
                    DropdownSelector(
                        label = "Categoría:",
                        selectedValue = category,
                        options = categories,
                        onSelect = { category = it }
                    )
                    if (lockedAccountName == null) {
                        DropdownSelector(
                            label = "Cuenta:",
                            selectedValue = account,
                            options = accountOptions,
                            onSelect = { account = it }
                        )
                    }
                }

                if (type == "EXPENSE" && isCurrentAccountCredit) {
                    HorizontalDivider(color = OLED_BORDER.copy(alpha = 0.5f))
                    Text("Número de cuotas:", style = MaterialTheme.typography.labelSmall, color = OLED_AMBER, fontWeight = FontWeight.Bold)
                    val quickInstallments = listOf(1, 3, 6, 12, 24)
                    val currentInst = installmentsText.toIntOrNull() ?: 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickInstallments.forEach { inst ->
                            val isSel = currentInst == inst
                            FilterChip(
                                selected = isSel,
                                onClick = { installmentsText = inst.toString() },
                                label = { Text("${inst}x", fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = installmentsText,
                        onValueChange = { installmentsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cuotas (editar si es necesario)", color = OLED_TEXT_MUTED) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val amt = parseAmount(amountText)
                    val instCount = installmentsText.toIntOrNull() ?: 1
                    if (amt > 0 && instCount > 0) {
                        val estPerMonth = amt / instCount
                        Text(
                            text = "Cuota estimada: ${estPerMonth.formatCop()} / mes ($instCount cuotas)",
                            style = MaterialTheme.typography.bodySmall,
                            color = OLED_GREEN,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parseAmount(amountText)
                    val finalDescription = if (type == "TRANSFER") {
                        if (description.isBlank()) "Transferencia $account → $destinationAccount" else description
                    } else description

                    val finalInstallments = if (type == "EXPENSE" && isCurrentAccountCredit) {
                        (installmentsText.toIntOrNull() ?: 1)
                    } else null

                    val finalTx = (transactionToEdit ?: Transaction()).copy(
                        id = transactionToEdit?.id,
                        description = finalDescription,
                        amount = amt,
                        category = if (type == "TRANSFER") "Transferencia" else category,
                        type = type,
                        account = account,
                        destinationAccount = if (type == "TRANSFER") destinationAccount else null,
                        date = dateText.ifBlank { todayDateString() },
                        installments = finalInstallments
                    )
                    onSave(finalTx)
                },
                enabled = amountText.isNotBlank() && parseAmount(amountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG)
            ) {
                Text(if (isEdit) "Actualizar" else "Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = OLED_TEXT_MUTED) }
        }
    )

    if (showDeleteConfirm && transactionToEdit != null) {
        AlertDialog(
            containerColor = OLED_SURFACE,
            titleContentColor = OLED_TEXT_PRIMARY,
            textContentColor = OLED_TEXT_MUTED,
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar esta transacción?") },
            text = { Text("¿Estás seguro de que deseas eliminar permanentemente este registro de Supabase?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(transactionToEdit)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_RED)
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar", color = OLED_TEXT_MUTED) }
            }
        )
    }
}

@Composable
fun ScheduledPaymentFormDialog(
    paymentToEdit: ScheduledPayment?,
    activeAccounts: List<String>,
    principalAccount: String,
    onDismiss: () -> Unit,
    onSave: (ScheduledPayment) -> Unit,
    onDelete: ((ScheduledPayment) -> Unit)? = null
) {
    val isEdit = paymentToEdit != null
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    val allCategories by Backend.categories.collectAsState()
    val expenseCategories = remember(allCategories) { getCategoriesForType("EXPENSE", allCategories) }

    var title by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.title ?: "") }
    var amountText by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.amount?.let { if (it > 0) it.toLong().toString() else "" } ?: "") }
    var category by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.category ?: expenseCategories.firstOrNull() ?: "Otros") }
    var account by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.account ?: principalAccount) }
    var frequency by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.frequency ?: "MENSUAL") }
    var dueDate by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.dueDate?.ifBlank { todayDateString() } ?: todayDateString()) }
    var isCreditCardBill by rememberSaveable(paymentToEdit) { mutableStateOf(paymentToEdit?.isCreditCardBill ?: false) }
    var interestRateEAText by rememberSaveable(paymentToEdit) {
        mutableStateOf(paymentToEdit?.interestRateEA?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var minimumMonthlyPaymentText by rememberSaveable(paymentToEdit) {
        mutableStateOf(paymentToEdit?.minimumMonthlyPayment?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var debtCategory by rememberSaveable(paymentToEdit) {
        mutableStateOf(paymentToEdit?.debtCategory ?: "BANK_LOAN")
    }
    var isPaused by rememberSaveable(paymentToEdit) {
        mutableStateOf(paymentToEdit?.isPaused ?: false)
    }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Editar Pago Programado" else "Nuevo Pago Programado") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título / Concepto", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = formatDateAutoDashes(it, dueDate) },
                    label = { Text("Fecha de vencimiento (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(
                        checked = isCreditCardBill,
                        onCheckedChange = { isCreditCardBill = it },
                        colors = CheckboxDefaults.colors(checkedColor = OLED_AMBER)
                    )
                    Text("Es factura de tarjeta de crédito", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
                }

                Text("Frecuencia:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("MENSUAL", "QUINCENAL", "UNICO").forEach { freq ->
                        FilterChip(selected = frequency == freq, onClick = { frequency = freq }, label = { Text(freq, fontSize = 11.sp) })
                    }
                }

                DropdownSelector(
                    label = "Categoría:",
                    selectedValue = category,
                    options = expenseCategories,
                    onSelect = { category = it }
                )

                DropdownSelector(
                    label = "Cuenta de cobro:",
                    selectedValue = account,
                    options = activeAccounts,
                    onSelect = { account = it }
                )

                Divider(color = OLED_BORDER)

                Text("Configuración Plan de Pagos (Opcional):", style = MaterialTheme.typography.labelSmall, color = OLED_AMBER)

                OutlinedTextField(
                    value = interestRateEAText,
                    onValueChange = { interestRateEAText = it },
                    label = { Text("Tasa E.A. (%)", color = OLED_TEXT_MUTED) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minimumMonthlyPaymentText,
                    onValueChange = { minimumMonthlyPaymentText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cuota mínima mensual ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DropdownSelector(
                    label = "Tipo de Deuda:",
                    selectedValue = DebtCategory.fromString(debtCategory).displayName,
                    options = DebtCategory.entries.map { it.displayName },
                    onSelect = { selectedName ->
                        val matched = DebtCategory.entries.firstOrNull { it.displayName == selectedName }
                        if (matched != null) debtCategory = matched.name
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(
                        checked = isPaused,
                        onCheckedChange = { isPaused = it },
                        colors = CheckboxDefaults.colors(checkedColor = OLED_AMBER)
                    )
                    Text("Pausar temporalmente en el Plan", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val finalPayment = (paymentToEdit ?: ScheduledPayment()).copy(
                        title = title,
                        amount = amt,
                        category = category,
                        account = account,
                        frequency = frequency,
                        dueDate = dueDate.ifBlank { todayDateString() },
                        isCreditCardBill = isCreditCardBill,
                        interestRateEA = interestRateEAText.toDoubleOrNull() ?: 0.0,
                        minimumMonthlyPayment = minimumMonthlyPaymentText.toLongOrNull() ?: 0L,
                        debtCategory = debtCategory,
                        isPaused = isPaused
                    )
                    onSave(finalPayment)
                },
                enabled = title.isNotBlank() && amountText.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_AMBER, contentColor = OLED_BG)
            ) {
                Text(if (isEdit) "Actualizar" else "Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEdit && onDelete != null && paymentToEdit != null) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text("Eliminar", color = OLED_RED)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar", color = OLED_TEXT_MUTED) }
            }
        }
    )

    if (showDeleteConfirm && paymentToEdit != null && onDelete != null) {
        AlertDialog(
            containerColor = OLED_SURFACE,
            titleContentColor = OLED_TEXT_PRIMARY,
            textContentColor = OLED_TEXT_MUTED,
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar este pago programado?") },
            text = { Text("¿Estás seguro de que deseas eliminar permanentemente este pago programado?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(paymentToEdit)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_RED)
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar", color = OLED_TEXT_MUTED) }
            }
        )
    }
}

@Composable
fun ScheduledPaymentSidePanelForm(
    paymentToEdit: ScheduledPayment? = null,
    activeAccounts: List<String>,
    principalAccount: String,
    onCancel: () -> Unit,
    onSave: (ScheduledPayment) -> Unit,
    onDelete: ((ScheduledPayment) -> Unit)? = null
) {
    val isEdit = paymentToEdit != null
    val allCategories by Backend.categories.collectAsState()
    val expenseCategories = remember(allCategories) { getCategoriesForType("EXPENSE", allCategories) }

    var title by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.title ?: "") }
    var amountText by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.amount?.let { if (it > 0) it.toLong().toString() else "" } ?: "") }
    var category by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.category ?: expenseCategories.firstOrNull() ?: "Otros") }
    var account by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.account ?: principalAccount) }
    var frequency by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.frequency ?: "MENSUAL") }
    var dueDate by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.dueDate?.ifBlank { todayDateString() } ?: todayDateString()) }
    var isCreditCardBill by remember(paymentToEdit) { mutableStateOf(paymentToEdit?.isCreditCardBill ?: false) }
    var interestRateEAText by remember(paymentToEdit) {
        mutableStateOf(paymentToEdit?.interestRateEA?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var minimumMonthlyPaymentText by remember(paymentToEdit) {
        mutableStateOf(paymentToEdit?.minimumMonthlyPayment?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var debtCategory by remember(paymentToEdit) {
        mutableStateOf(paymentToEdit?.debtCategory ?: "BANK_LOAN")
    }
    var isPaused by remember(paymentToEdit) {
        mutableStateOf(paymentToEdit?.isPaused ?: false)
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
                    text = if (isEdit) "Editar Pago Programado" else "Nuevo Pago Programado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )
                TextButton(onClick = onCancel, contentPadding = PaddingValues(0.dp)) {
                    Text("Cancelar", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título / Concepto", color = OLED_TEXT_MUTED) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = formatDateAutoDashes(it, dueDate) },
                label = { Text("Fecha de vencimiento (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(
                    checked = isCreditCardBill,
                    onCheckedChange = { isCreditCardBill = it },
                    colors = CheckboxDefaults.colors(checkedColor = OLED_AMBER)
                )
                Text("Es factura de tarjeta de crédito", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
            }

            Text("Frecuencia:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("MENSUAL", "QUINCENAL", "UNICO").forEach { freq ->
                    FilterChip(selected = frequency == freq, onClick = { frequency = freq }, label = { Text(freq, fontSize = 11.sp) })
                }
            }

            DropdownSelector(
                label = "Categoría:",
                selectedValue = category,
                options = expenseCategories,
                onSelect = { category = it }
            )

            DropdownSelector(
                label = "Cuenta de cobro:",
                selectedValue = account,
                options = activeAccounts,
                onSelect = { account = it }
            )

            HorizontalDivider(color = OLED_BORDER)

            Text("Configuración Plan de Pagos (Opcional):", style = MaterialTheme.typography.labelSmall, color = OLED_AMBER)

            OutlinedTextField(
                value = interestRateEAText,
                onValueChange = { interestRateEAText = it },
                label = { Text("Tasa E.A. (%)", color = OLED_TEXT_MUTED) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = minimumMonthlyPaymentText,
                onValueChange = { minimumMonthlyPaymentText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Cuota mínima mensual ($)", color = OLED_TEXT_MUTED) },
                visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelector(
                label = "Tipo de Deuda:",
                selectedValue = DebtCategory.fromString(debtCategory).displayName,
                options = DebtCategory.entries.map { it.displayName },
                onSelect = { selectedName ->
                    val matched = DebtCategory.entries.firstOrNull { it.displayName == selectedName }
                    if (matched != null) debtCategory = matched.name
                }
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(
                    checked = isPaused,
                    onCheckedChange = { isPaused = it },
                    colors = CheckboxDefaults.colors(checkedColor = OLED_AMBER)
                )
                Text("Pausar temporalmente en el Plan", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isEdit && onDelete != null && paymentToEdit != null) {
                OutlinedButton(
                    onClick = { onDelete(paymentToEdit) },
                    border = BorderStroke(1.dp, OLED_RED),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Text("Eliminar", color = OLED_RED, fontSize = 12.sp)
                }
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val finalPayment = (paymentToEdit ?: ScheduledPayment()).copy(
                        title = title,
                        amount = amt,
                        category = category,
                        account = account,
                        frequency = frequency,
                        dueDate = dueDate.ifBlank { todayDateString() },
                        isCreditCardBill = isCreditCardBill,
                        interestRateEA = interestRateEAText.toDoubleOrNull() ?: 0.0,
                        minimumMonthlyPayment = minimumMonthlyPaymentText.toLongOrNull() ?: 0L,
                        debtCategory = debtCategory,
                        isPaused = isPaused
                    )
                    onSave(finalPayment)
                },
                enabled = title.isNotBlank() && amountText.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_AMBER, contentColor = OLED_BG),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEdit) "Actualizar" else "Guardar Pago Programado", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AccountFormDialog(
    accountToEdit: AccountItem?,
    onDismiss: () -> Unit,
    onSave: (AccountItem) -> Unit
) {
    val isEdit = accountToEdit != null
    var name by rememberSaveable(accountToEdit) { mutableStateOf(accountToEdit?.name ?: "") }
    var type by rememberSaveable(accountToEdit) { mutableStateOf(accountToEdit?.type ?: "DEBIT") }
    var creditLimitText by rememberSaveable(accountToEdit) {
        mutableStateOf(
            accountToEdit?.creditLimit?.let {
                if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var initialBalanceText by rememberSaveable(accountToEdit) {
        mutableStateOf(
            accountToEdit?.initialBalance?.let {
                if (it != 0.0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var balanceStartDateText by rememberSaveable(accountToEdit) {
        mutableStateOf(
            accountToEdit?.balanceStartDate ?: (if (accountToEdit == null) getFirstDayOfPreviousMonth() else "")
        )
    }
    var interestRateEAText by rememberSaveable(accountToEdit) {
        mutableStateOf(accountToEdit?.interestRateEA?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var minimumMonthlyPaymentText by rememberSaveable(accountToEdit) {
        mutableStateOf(accountToEdit?.minimumMonthlyPayment?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var debtCategory by rememberSaveable(accountToEdit) {
        mutableStateOf(accountToEdit?.debtCategory ?: "CREDIT_CARD")
    }
    var isPaused by rememberSaveable(accountToEdit) {
        mutableStateOf(accountToEdit?.isPaused ?: false)
    }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Editar Cuenta" else "Nueva Cuenta") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la cuenta", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: RappiPay, Tarjeta Nu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo de cuenta:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == "DEBIT",
                        onClick = { type = "DEBIT" },
                        label = { Text("Débito / Efectivo", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == "CREDIT",
                        onClick = { type = "CREDIT" },
                        label = { Text("Tarjeta de Crédito", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (type == "CREDIT") {
                    OutlinedTextField(
                        value = creditLimitText,
                        onValueChange = { creditLimitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cupo total ($)", color = OLED_TEXT_MUTED) },
                        placeholder = { Text("Ej: 2000000") },
                        visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = interestRateEAText,
                        onValueChange = { interestRateEAText = it },
                        label = { Text("Tasa E.A. (%) [Plan de Pagos]", color = OLED_TEXT_MUTED) },
                        placeholder = { Text("Ej: 28.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = minimumMonthlyPaymentText,
                        onValueChange = { minimumMonthlyPaymentText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cuota mínima mensual ($)", color = OLED_TEXT_MUTED) },
                        placeholder = { Text("Ej: 100000") },
                        visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownSelector(
                        label = "Categoría de Deuda:",
                        selectedValue = DebtCategory.fromString(debtCategory).displayName,
                        options = DebtCategory.entries.map { it.displayName },
                        onSelect = { selectedName ->
                            val matched = DebtCategory.entries.firstOrNull { it.displayName == selectedName }
                            if (matched != null) debtCategory = matched.name
                        }
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(
                            checked = isPaused,
                            onCheckedChange = { isPaused = it },
                            colors = CheckboxDefaults.colors(checkedColor = OLED_AMBER)
                        )
                        Text("Pausar temporalmente en el Plan", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_PRIMARY)
                    }
                }

                OutlinedTextField(
                    value = initialBalanceText,
                    onValueChange = { initialBalanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Saldo inicial ($)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 500000") },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balanceStartDateText,
                    onValueChange = { balanceStartDateText = formatDateAutoDashes(it, balanceStartDateText) },
                    label = { Text("Contar movimientos desde (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 2026-01-01") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotBlank()) {
                        val limit = if (type == "CREDIT") parseAmount(creditLimitText) else 0.0
                        val initBal = parseAmount(initialBalanceText)
                        val startDate = balanceStartDateText.trim()
                        val item = (accountToEdit ?: AccountItem(ownerEmail = "", name = trimmed)).copy(
                            name = trimmed,
                            type = type,
                            creditLimit = limit,
                            initialBalance = initBal,
                            balanceStartDate = startDate,
                            interestRateEA = interestRateEAText.toDoubleOrNull() ?: 0.0,
                            minimumMonthlyPayment = minimumMonthlyPaymentText.toLongOrNull() ?: 0L,
                            debtCategory = debtCategory,
                            isPaused = isPaused
                        )
                        onSave(item)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == "CREDIT") OLED_AMBER else OLED_GREEN,
                    contentColor = Color.White
                )
            ) {
                Text(if (isEdit) "Guardar Cambios" else "Añadir Cuenta", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = OLED_TEXT_MUTED)
            }
        }
    )
}

@Composable
fun CategoryFormDialog(
    categoryToEdit: CategoryItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEdit = categoryToEdit != null
    var name by rememberSaveable(categoryToEdit) { mutableStateOf(categoryToEdit?.name ?: "") }
    var type by rememberSaveable(categoryToEdit) { mutableStateOf(categoryToEdit?.type ?: "EXPENSE") }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Editar Categoría" else "Nueva Categoría") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la categoría", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: Mercado, Mascotas, Gimnasio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo de categoría:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == "EXPENSE",
                        onClick = { type = "EXPENSE" },
                        label = { Text("Gasto", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME" },
                        label = { Text("Ingreso", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotBlank()) {
                        onSave(trimmed, type)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == "INCOME") OLED_GREEN else OLED_RED,
                    contentColor = Color.White
                )
            ) {
                Text(if (isEdit) "Guardar Cambios" else "Añadir Categoría", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEdit && onDelete != null && categoryToEdit?.id != null) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text("Eliminar", color = OLED_RED)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = OLED_TEXT_MUTED)
                }
            }
        }
    )

    if (showDeleteConfirm && categoryToEdit?.id != null && onDelete != null) {
        AlertDialog(
            containerColor = OLED_SURFACE,
            titleContentColor = OLED_TEXT_PRIMARY,
            textContentColor = OLED_TEXT_MUTED,
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar categoría?") },
            text = { Text("¿Estás seguro de que deseas eliminar permanentemente esta categoría?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(categoryToEdit.id)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_RED)
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar", color = OLED_TEXT_MUTED) }
            }
        )
    }
}
