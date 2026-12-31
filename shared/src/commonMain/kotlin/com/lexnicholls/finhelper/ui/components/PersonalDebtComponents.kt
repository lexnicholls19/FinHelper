package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.PersonalDebt
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.TrashIcon
import com.lexnicholls.finhelper.domain.DebtCategory
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.ColombianCurrencyVisualTransformation
import com.lexnicholls.finhelper.util.formatCop
import com.lexnicholls.finhelper.util.parseAmount

@Composable
fun PersonalDebtsSection(
    personalDebts: List<PersonalDebt>,
    onAddDebtClick: () -> Unit,
    onPayDebtClick: (PersonalDebt) -> Unit,
    onDeleteDebtClick: (PersonalDebt) -> Unit,
    onEditDebtClick: (PersonalDebt) -> Unit = {},
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    selectedDebtTab: String? = null,
    onDebtTabChange: ((String) -> Unit)? = null
) {
    var internalTab by remember { mutableStateOf("DEBO") }
    val selectedTab = selectedDebtTab ?: internalTab
    fun selectTab(tab: String) {
        internalTab = tab
        onDebtTabChange?.invoke(tab)
    }

    val activeDebtsOfTab = remember(personalDebts, selectedTab) {
        personalDebts.filter { debt ->
            val matchesType = when (selectedTab) {
                "DEBO" -> debt.debtType == "DEBO" || debt.debtType == "OWED_BY_ME" || debt.debtType == "DEBT"
                "ME_DEBEN" -> debt.debtType == "ME_DEBEN" || debt.debtType == "OWED_TO_ME" || debt.debtType == "RECEIVABLE"
                else -> debt.debtType == selectedTab
            }
            matchesType && !debt.isSettled && debt.remainingAmount > 0
        }
    }
    val settledDebtsOfTab = remember(personalDebts, selectedTab) {
        personalDebts.filter { debt ->
            val matchesType = when (selectedTab) {
                "DEBO" -> debt.debtType == "DEBO" || debt.debtType == "OWED_BY_ME" || debt.debtType == "DEBT"
                "ME_DEBEN" -> debt.debtType == "ME_DEBEN" || debt.debtType == "OWED_TO_ME" || debt.debtType == "RECEIVABLE"
                else -> debt.debtType == selectedTab
            }
            matchesType && (debt.isSettled || debt.remainingAmount <= 0)
        }
    }

    val totalPending = remember(activeDebtsOfTab) {
        activeDebtsOfTab.sumOf { it.remainingAmount }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Selector interno ("Debo" / "Me deben")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(OLED_BG, shape = RoundedCornerShape(12.dp))
                .border(1.dp, OLED_BORDER, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Surface(
                onClick = { selectTab("DEBO") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = if (selectedTab == "DEBO") OLED_SURFACE else Color.Transparent
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Debo (Yo debo)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedTab == "DEBO") FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTab == "DEBO") OLED_RED else OLED_TEXT_MUTED
                    )
                }
            }
            Surface(
                onClick = { selectTab("ME_DEBEN") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                color = if (selectedTab == "ME_DEBEN") OLED_SURFACE else Color.Transparent
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Me deben (A mí)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedTab == "ME_DEBEN") FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTab == "ME_DEBEN") OLED_GREEN else OLED_TEXT_MUTED
                    )
                }
            }
        }

        // Tarjeta resumen superior con total pendiente
        OledCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = if (selectedTab == "DEBO") "Total que debo" else "Total por cobrar",
                    style = MaterialTheme.typography.labelMedium,
                    color = OLED_TEXT_MUTED
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = totalPending.formatCop(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedTab == "DEBO") OLED_RED else OLED_GREEN
                )
            }
        }

        // Lista de Deudas
        if (activeDebtsOfTab.isEmpty() && settledDebtsOfTab.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedTab == "DEBO") "No tienes deudas pendientes por pagar." else "No tienes deudas pendientes por cobrar.",
                    color = OLED_TEXT_MUTED,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            if (scrollable) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(activeDebtsOfTab, key = { it.id ?: "" }) { debt ->
                        PersonalDebtCard(
                            debt = debt,
                            onPayClick = { onPayDebtClick(debt) },
                            onEditClick = { onEditDebtClick(debt) },
                            onDeleteClick = { onDeleteDebtClick(debt) }
                        )
                    }

                    if (settledDebtsOfTab.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Deudas Saldadas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_MUTED,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(settledDebtsOfTab, key = { it.id ?: "" }) { debt ->
                            PersonalDebtCard(
                                debt = debt,
                                onPayClick = { onPayDebtClick(debt) },
                                onEditClick = { onEditDebtClick(debt) },
                                onDeleteClick = { onDeleteDebtClick(debt) }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeDebtsOfTab.forEach { debt ->
                        PersonalDebtCard(
                            debt = debt,
                            onPayClick = { onPayDebtClick(debt) },
                            onEditClick = { onEditDebtClick(debt) },
                            onDeleteClick = { onDeleteDebtClick(debt) }
                        )
                    }

                    if (settledDebtsOfTab.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Deudas Saldadas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_MUTED,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        settledDebtsOfTab.forEach { debt ->
                            PersonalDebtCard(
                                debt = debt,
                                onPayClick = { onPayDebtClick(debt) },
                                onEditClick = { onEditDebtClick(debt) },
                                onDeleteClick = { onDeleteDebtClick(debt) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalDebtCard(
    debt: PersonalDebt,
    onPayClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit
) {
    val isSettled = debt.isSettled || debt.remainingAmount <= 0.0
    val paidAmount = maxOf(0.0, debt.totalAmount - debt.remainingAmount)
    val progress = if (debt.totalAmount > 0) (paidAmount / debt.totalAmount).toFloat().coerceIn(0f, 1f) else 1f

    OledCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() }
            .border(
                1.dp,
                if (isSettled) OLED_BORDER else if (debt.debtType == "DEBO") OLED_RED.copy(alpha = 0.3f) else OLED_GREEN.copy(alpha = 0.3f),
                RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettled) OLED_TEXT_MUTED else OLED_TEXT_PRIMARY,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!debt.description.isNullOrBlank()) {
                        Text(
                            text = debt.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = OLED_TEXT_MUTED,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isSettled) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = OLED_BORDER
                    ) {
                        Text(
                            text = "Saldada",
                            style = MaterialTheme.typography.labelSmall,
                            color = OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (debt.debtType == "DEBO") OLED_RED.copy(alpha = 0.15f) else OLED_GREEN.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (debt.debtType == "DEBO") "Debo" else "Me deben",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (debt.debtType == "DEBO") OLED_RED else OLED_GREEN,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pendiente", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(
                        text = debt.remainingAmount.formatCop(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettled) OLED_TEXT_MUTED else if (debt.debtType == "DEBO") OLED_RED else OLED_GREEN
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Inicial", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(
                        text = debt.totalAmount.formatCop(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OLED_TEXT_MUTED
                    )
                }
            }

            // Barra de progreso del pago
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isSettled) OLED_TEXT_MUTED else if (debt.debtType == "DEBO") OLED_RED else OLED_GREEN,
                trackColor = OLED_BORDER
            )

            // Fila de acciones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSettled) {
                    Button(
                        onClick = onPayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OLED_SURFACE,
                            contentColor = OLED_GREEN
                        ),
                        border = BorderStroke(1.dp, OLED_GREEN),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "Abonar",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = TrashIcon,
                        contentDescription = "Eliminar deuda",
                        tint = OLED_RED,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PersonalDebtFormDialog(
    debtToEdit: PersonalDebt? = null,
    onDismiss: () -> Unit,
    onSave: (PersonalDebt) -> Unit
) {
    val isEdit = debtToEdit != null
    var personName by remember { mutableStateOf(debtToEdit?.personName ?: "") }
    var description by remember { mutableStateOf(debtToEdit?.description ?: "") }
    var totalAmountText by remember {
        mutableStateOf(debtToEdit?.totalAmount?.let { if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else "" } ?: "")
    }
    var debtType by remember { mutableStateOf(debtToEdit?.debtType ?: "DEBO") } // "DEBO" or "ME_DEBEN"
    var interestRateEAText by remember {
        mutableStateOf(debtToEdit?.interestRateEA?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var minimumMonthlyPaymentText by remember {
        mutableStateOf(debtToEdit?.minimumMonthlyPayment?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var debtCategory by remember {
        mutableStateOf(debtToEdit?.debtCategory ?: "PERSONAL")
    }
    var isPaused by remember {
        mutableStateOf(debtToEdit?.isPaused ?: false)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OLED_SURFACE,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = if (isEdit) "Editar Deuda Natural" else "Nueva Deuda Natural",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Selector DEBO / ME_DEBEN
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OLED_BG, shape = RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Surface(
                        onClick = { debtType = "DEBO" },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        color = if (debtType == "DEBO") OLED_RED.copy(alpha = 0.2f) else Color.Transparent,
                        border = if (debtType == "DEBO") BorderStroke(1.dp, OLED_RED) else null
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Debo (Yo debo)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (debtType == "DEBO") OLED_RED else OLED_TEXT_MUTED
                            )
                        }
                    }
                    Surface(
                        onClick = { debtType = "ME_DEBEN" },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp),
                        color = if (debtType == "ME_DEBEN") OLED_GREEN.copy(alpha = 0.2f) else Color.Transparent,
                        border = if (debtType == "ME_DEBEN") BorderStroke(1.dp, OLED_GREEN) else null
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Me deben (A mi)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (debtType == "ME_DEBEN") OLED_GREEN else OLED_TEXT_MUTED
                            )
                        }
                    }
                }

                // Campo Persona
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("Nombre de la persona", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Campo Monto Total
                OutlinedTextField(
                    value = totalAmountText,
                    onValueChange = { totalAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto total ($)", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Campo Descripción (Opcional)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción / Nota (opcional)", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = OLED_BORDER)

                Text("Configuración Plan de Pagos (Opcional):", style = MaterialTheme.typography.labelSmall, color = OLED_AMBER)

                OutlinedTextField(
                    value = interestRateEAText,
                    onValueChange = { interestRateEAText = it },
                    label = { Text("Tasa E.A. (%)", color = OLED_TEXT_MUTED) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minimumMonthlyPaymentText,
                    onValueChange = { minimumMonthlyPaymentText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cuota mínima mensual ($)", color = OLED_TEXT_MUTED) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseAmount(totalAmountText)
                    if (personName.isNotBlank() && amount > 0) {
                        onSave(
                            (debtToEdit ?: PersonalDebt()).copy(
                                personName = personName.trim(),
                                description = description.trim().ifBlank { null },
                                totalAmount = amount,
                                remainingAmount = if (isEdit) (debtToEdit?.remainingAmount ?: amount) else amount,
                                debtType = debtType,
                                isSettled = if (isEdit) (debtToEdit?.isSettled ?: false) else false,
                                interestRateEA = interestRateEAText.toDoubleOrNull() ?: 0.0,
                                minimumMonthlyPayment = minimumMonthlyPaymentText.toLongOrNull() ?: 0L,
                                debtCategory = debtCategory,
                                isPaused = isPaused
                            )
                        )
                    }
                },
                enabled = personName.isNotBlank() && parseAmount(totalAmountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG)
            ) {
                Text(if (isEdit) "Actualizar Deuda" else "Guardar Deuda", fontWeight = FontWeight.Bold)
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
fun PersonalDebtSidePanelForm(
    debtToEdit: PersonalDebt? = null,
    onCancel: () -> Unit,
    onSave: (PersonalDebt) -> Unit,
    onDelete: ((PersonalDebt) -> Unit)? = null
) {
    val isEdit = debtToEdit != null
    var personName by remember(debtToEdit) { mutableStateOf(debtToEdit?.personName ?: "") }
    var description by remember(debtToEdit) { mutableStateOf(debtToEdit?.description ?: "") }
    var totalAmountText by remember(debtToEdit) {
        mutableStateOf(debtToEdit?.totalAmount?.let { if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else "" } ?: "")
    }
    var debtType by remember(debtToEdit) { mutableStateOf(debtToEdit?.debtType ?: "DEBO") }
    var interestRateEAText by remember(debtToEdit) {
        mutableStateOf(debtToEdit?.interestRateEA?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var minimumMonthlyPaymentText by remember(debtToEdit) {
        mutableStateOf(debtToEdit?.minimumMonthlyPayment?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var debtCategory by remember(debtToEdit) {
        mutableStateOf(debtToEdit?.debtCategory ?: "PERSONAL")
    }
    var isPaused by remember(debtToEdit) {
        mutableStateOf(debtToEdit?.isPaused ?: false)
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
                    text = if (isEdit) "Editar Deuda Natural" else "Nueva Deuda Natural",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY
                )
                TextButton(onClick = onCancel, contentPadding = PaddingValues(0.dp)) {
                    Text("Cancelar", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                }
            }

            // Selector DEBO / ME_DEBEN
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OLED_BG, shape = RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    onClick = { debtType = "DEBO" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = if (debtType == "DEBO") OLED_RED.copy(alpha = 0.2f) else Color.Transparent,
                    border = if (debtType == "DEBO") BorderStroke(1.dp, OLED_RED) else null
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Debo (Yo debo)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (debtType == "DEBO") OLED_RED else OLED_TEXT_MUTED
                        )
                    }
                }
                Surface(
                    onClick = { debtType = "ME_DEBEN" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    color = if (debtType == "ME_DEBEN") OLED_GREEN.copy(alpha = 0.2f) else Color.Transparent,
                    border = if (debtType == "ME_DEBEN") BorderStroke(1.dp, OLED_GREEN) else null
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Me deben (A mí)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (debtType == "ME_DEBEN") OLED_GREEN else OLED_TEXT_MUTED
                        )
                    }
                }
            }

            OutlinedTextField(
                value = personName,
                onValueChange = { personName = it },
                label = { Text("Nombre de la persona", color = OLED_TEXT_MUTED) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = totalAmountText,
                onValueChange = { totalAmountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Monto total ($)", color = OLED_TEXT_MUTED) },
                visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción / Nota (opcional)", color = OLED_TEXT_MUTED) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isEdit && onDelete != null && debtToEdit != null) {
                OutlinedButton(
                    onClick = { onDelete(debtToEdit) },
                    border = BorderStroke(1.dp, OLED_RED),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Text("Eliminar", color = OLED_RED, fontSize = 12.sp)
                }
            }

            Button(
                onClick = {
                    val amount = parseAmount(totalAmountText)
                    if (personName.isNotBlank() && amount > 0) {
                        onSave(
                            (debtToEdit ?: PersonalDebt()).copy(
                                personName = personName.trim(),
                                description = description.trim().ifBlank { null },
                                totalAmount = amount,
                                remainingAmount = if (isEdit) (debtToEdit?.remainingAmount ?: amount) else amount,
                                debtType = debtType,
                                isSettled = if (isEdit) (debtToEdit?.isSettled ?: false) else false,
                                interestRateEA = interestRateEAText.toDoubleOrNull() ?: 0.0,
                                minimumMonthlyPayment = minimumMonthlyPaymentText.toLongOrNull() ?: 0L,
                                debtCategory = debtCategory,
                                isPaused = isPaused
                            )
                        )
                    }
                },
                enabled = personName.isNotBlank() && parseAmount(totalAmountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEdit) "Actualizar" else "Guardar Deuda", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun PayPersonalDebtDialog(
    debt: PersonalDebt,
    activeAccounts: List<String> = emptyList(),
    principalAccount: String = "Nequi",
    onDismiss: () -> Unit,
    onConfirmPay: (amount: Double, selectedAccount: String, createTransaction: Boolean) -> Unit
) {
    var paymentAmountText by remember { mutableStateOf("") }
    val currentRemaining = debt.remainingAmount

    val isDebo = debt.debtType == "DEBO" || debt.debtType == "OWED_BY_ME" || debt.debtType == "DEBT"
    val defaultAcc = remember(activeAccounts, principalAccount) {
        activeAccounts.firstOrNull { it.equals(principalAccount, ignoreCase = true) }
            ?: activeAccounts.firstOrNull()
            ?: principalAccount
    }
    var selectedAccount by remember { mutableStateOf(defaultAcc) }
    var createTransaction by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OLED_SURFACE,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Abonar a Deuda",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = OLED_BG,
                    modifier = Modifier.fillMaxWidth().border(1.dp, OLED_BORDER, RoundedCornerShape(8.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(debt.personName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                        if (!debt.description.isNullOrBlank()) {
                            Text(debt.description, style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Saldo pendiente:", style = MaterialTheme.typography.bodySmall, color = OLED_TEXT_MUTED)
                            Text(currentRemaining.formatCop(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = if (isDebo) OLED_RED else OLED_GREEN)
                        }
                    }
                }

                OutlinedTextField(
                    value = paymentAmountText,
                    onValueChange = { paymentAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto a abonar ($)", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_INPUT_BG,
                        unfocusedContainerColor = OLED_INPUT_BG,
                        focusedBorderColor = OLED_GREEN,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Botón rápido "Saldar todo"
                OutlinedButton(
                    onClick = {
                        paymentAmountText = currentRemaining.toLong().toString()
                    },
                    border = BorderStroke(1.dp, OLED_AMBER),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OLED_AMBER),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "★ Saldar todo (${currentRemaining.formatCop()})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownSelector(
                    label = if (isDebo) "¿De qué cuenta sale el dinero?" else "¿A qué cuenta entra el dinero?",
                    selectedValue = selectedAccount,
                    options = if (activeAccounts.isNotEmpty()) activeAccounts else listOf("Nequi", "Lulo", "Bancolombia", "Efectivo"),
                    onSelect = { selectedAccount = it }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { createTransaction = !createTransaction }
                ) {
                    Checkbox(
                        checked = createTransaction,
                        onCheckedChange = { createTransaction = it },
                        colors = CheckboxDefaults.colors(checkedColor = OLED_GREEN)
                    )
                    Text(
                        text = "Registrar movimiento en la cuenta seleccionada",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_PRIMARY
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseAmount(paymentAmountText)
                    if (amount > 0) {
                        onConfirmPay(amount, selectedAccount, createTransaction)
                    }
                },
                enabled = parseAmount(paymentAmountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG)
            ) {
                Text("Confirmar Abono", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = OLED_TEXT_MUTED)
            }
        }
    )
}
