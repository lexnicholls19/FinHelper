package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.TrashIcon
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*

@Composable
fun TransactionFormDialog(
    transactionToEdit: Transaction?,
    activeAccounts: List<String>,
    principalAccount: String,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit = {}
) {
    val isEdit = transactionToEdit != null
    val initialType = transactionToEdit?.type ?: "EXPENSE"

    val accountOptions = remember(activeAccounts, transactionToEdit) {
        val list = activeAccounts.toMutableList()
        if (transactionToEdit != null && transactionToEdit.account.isNotBlank() && list.none { it.equals(transactionToEdit.account, ignoreCase = true) }) {
            list.add(transactionToEdit.account)
        }
        list
    }

    var description by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.description ?: "") }
    var amountText by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.amount?.let { if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else "" } ?: "") }
    var type by remember(transactionToEdit) { mutableStateOf(initialType) }
    var category by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.category ?: getCategoriesForType(initialType).first()) }
    var account by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.account ?: principalAccount) }
    var destinationAccount by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.destinationAccount ?: accountOptions.getOrElse(1) { "Bancolombia" }) }
    var dateText by remember(transactionToEdit) { mutableStateOf(transactionToEdit?.date?.ifBlank { todayDateString() } ?: todayDateString()) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val categories = getCategoriesForType(type)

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
                        onClick = { type = "EXPENSE"; category = EXPENSE_CATEGORIES.first() },
                        label = { Text("Gasto", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = type == "INCOME",
                        onClick = { type = "INCOME"; category = INCOME_CATEGORIES.first() },
                        label = { Text("Ingreso", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = type == "TRANSFER",
                        onClick = { type = "TRANSFER"; category = "Transferencia" },
                        label = { Text("Transf.", fontSize = 12.sp, maxLines = 1, softWrap = false) }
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
                    DropdownSelector(
                        label = "Cuenta Origen:",
                        selectedValue = account,
                        options = accountOptions,
                        onSelect = { account = it }
                    )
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
                    DropdownSelector(
                        label = "Cuenta:",
                        selectedValue = account,
                        options = accountOptions,
                        onSelect = { account = it }
                    )
                }
            }
        },
        confirmButton = {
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
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf(paymentToEdit?.title ?: "") }
    var amountText by remember { mutableStateOf(paymentToEdit?.amount?.let { if (it > 0) it.toLong().toString() else "" } ?: "") }
    var category by remember { mutableStateOf(paymentToEdit?.category ?: EXPENSE_CATEGORIES.first()) }
    var account by remember { mutableStateOf(paymentToEdit?.account ?: principalAccount) }
    var frequency by remember { mutableStateOf(paymentToEdit?.frequency ?: "MENSUAL") }
    var dueDate by remember { mutableStateOf(paymentToEdit?.dueDate?.ifBlank { todayDateString() } ?: todayDateString()) }
    var isCreditCardBill by remember { mutableStateOf(paymentToEdit?.isCreditCardBill ?: false) }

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
                    label = "Cuenta de cobro:",
                    selectedValue = account,
                    options = activeAccounts,
                    onSelect = { account = it }
                )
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
                        isCreditCardBill = isCreditCardBill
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
fun AccountFormDialog(
    accountToEdit: AccountItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, creditLimit: Double, initialBalance: Double, balanceStartDate: String) -> Unit
) {
    val isEdit = accountToEdit != null
    var name by remember(accountToEdit) { mutableStateOf(accountToEdit?.name ?: "") }
    var type by remember(accountToEdit) { mutableStateOf(accountToEdit?.type ?: "DEBIT") }
    var creditLimitText by remember(accountToEdit) {
        mutableStateOf(
            accountToEdit?.creditLimit?.let {
                if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var initialBalanceText by remember(accountToEdit) {
        mutableStateOf(
            accountToEdit?.initialBalance?.let {
                if (it != 0.0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var balanceStartDateText by remember(accountToEdit) {
        mutableStateOf(
            accountToEdit?.balanceStartDate ?: (if (accountToEdit == null) getFirstDayOfPreviousMonth() else "")
        )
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG,
                        unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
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
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_BG,
                            unfocusedContainerColor = OLED_BG,
                            focusedBorderColor = OLED_AMBER,
                            unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY,
                            unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = initialBalanceText,
                    onValueChange = { initialBalanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Saldo inicial ($)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 500000") },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG,
                        unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balanceStartDateText,
                    onValueChange = { balanceStartDateText = formatDateAutoDashes(it, balanceStartDateText) },
                    label = { Text("Contar movimientos desde (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 2026-01-01") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG,
                        unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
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
                        onSave(trimmed, type, limit, initBal, startDate)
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
