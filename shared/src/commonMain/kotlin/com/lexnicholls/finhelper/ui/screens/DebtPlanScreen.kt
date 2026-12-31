package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.domain.*
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.DropdownSelector
import com.lexnicholls.finhelper.ui.components.OledCard
import com.lexnicholls.finhelper.util.ColombianCurrencyVisualTransformation
import com.lexnicholls.finhelper.util.formatCop
import com.lexnicholls.finhelper.util.parseAmount

val PLAN_GREEN = Color(0xFF10B981)
val PLAN_CARD_BG = Color(0xFF14181F)

@Composable
fun DebtPlanScreen(
    accountDetailStates: List<AccountDetailState>,
    personalDebts: List<com.lexnicholls.finhelper.PersonalDebt>,
    scheduledPayments: List<com.lexnicholls.finhelper.ScheduledPayment>,
    activeAccounts: List<String>,
    principalAccount: String,
    onPayObligation: (obligation: UnifiedDebtObligation, amount: Double, sourceAccount: String) -> Unit,
    onEditObligation: (obligation: UnifiedDebtObligation) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true
) {
    val unifiedObligations = remember(accountDetailStates, personalDebts, scheduledPayments) {
        buildUnifiedObligations(accountDetailStates, personalDebts, scheduledPayments)
    }

    val minRequired = remember(unifiedObligations) {
        unifiedObligations.filter { !it.isPaused }.sumOf { it.minimumMonthlyPayment }
    }

    val defaultBudget = remember(minRequired) {
        if (minRequired <= 0) 500_000L
        else maxOf(minRequired, (minRequired * 1.25).toLong())
    }

    var monthlyBudgetInput by rememberSaveable { mutableStateOf("") }
    val strategy = PayoffStrategy.AVALANCHE

    val userBudget = parseAmount(monthlyBudgetInput).toLong()
    val effectiveBudget = if (userBudget > 0L) maxOf(userBudget, minRequired) else defaultBudget

    val simulation = remember(unifiedObligations, effectiveBudget, strategy) {
        simulateDebtPayoff(
            obligations = unifiedObligations,
            totalMonthlyBudget = effectiveBudget,
            strategy = strategy
        )
    }

    var selectedObligationForPay by remember { mutableStateOf<UnifiedDebtObligation?>(null) }

    val colModifier = if (scrollable) modifier.fillMaxSize().verticalScroll(rememberScrollState()) else modifier.fillMaxWidth()

    Column(
        modifier = colModifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header — Motor de Presupuesto de Ataque
        OledCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PLAN DE PAGOS DE DEUDAS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PLAN_GREEN
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = OLED_BG,
                        border = BorderStroke(1.dp, OLED_BORDER)
                    ) {
                        Text(
                            text = "Estrategia: Avalancha (Mayor tasa E.A. primero)",
                            fontSize = 11.sp,
                            color = OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Presupuesto Mensual de Ataque",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY
                        )
                        Text(
                            text = "Mínimo requerido: ${minRequired.formatCop()}",
                            fontSize = 12.sp,
                            color = OLED_TEXT_MUTED
                        )
                    }

                    OutlinedTextField(
                        value = if (monthlyBudgetInput.isBlank()) effectiveBudget.toString() else monthlyBudgetInput,
                        onValueChange = { monthlyBudgetInput = it.filter { ch -> ch.isDigit() } },
                        visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_BG,
                            unfocusedContainerColor = OLED_BG,
                            focusedBorderColor = PLAN_GREEN,
                            unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY,
                            unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.width(160.dp)
                    )
                }

                // Slider sincronizado
                val sliderMin = minRequired.toFloat().coerceAtLeast(100_000f)
                val sliderMax = (sliderMin * 4f).coerceAtLeast(10_000_000f)
                val sliderVal = effectiveBudget.toFloat().coerceIn(sliderMin, sliderMax)

                Slider(
                    value = sliderVal,
                    onValueChange = { monthlyBudgetInput = it.toLong().toString() },
                    valueRange = sliderMin..sliderMax,
                    colors = SliderDefaults.colors(
                        thumbColor = PLAN_GREEN,
                        activeTrackColor = PLAN_GREEN,
                        inactiveTrackColor = OLED_BORDER
                    )
                )

                HorizontalDivider(color = OLED_BORDER)

                // 2 Tarjetas Métricas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OLED_BG,
                        border = BorderStroke(1.dp, OLED_BORDER),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Libertad Financiera", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = simulation.debtFreeDateIso,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY
                            )
                            Text(
                                text = "En ${simulation.totalMonthsToDebtFree} meses",
                                fontSize = 11.sp,
                                color = OLED_TEXT_MUTED
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OLED_BG,
                        border = BorderStroke(1.dp, OLED_BORDER),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Intereses Ahorrados", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = simulation.totalInterestSaved.formatCop(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PLAN_GREEN
                            )
                            Text(
                                text = "vs. Solo mínimos",
                                fontSize = 11.sp,
                                color = OLED_TEXT_MUTED
                            )
                        }
                    }
                }
            }
        }

        // 2. Focus Card — "Objetivo Actual #1"
        val targetItem = simulation.projectedDebtSummaries.firstOrNull { it.status == ObligationAttackStatus.IN_ATTACK }
        if (targetItem != null) {
            val debt = targetItem.obligation
            val minPay = targetItem.assignedMonthlyPayment - targetItem.extraMonthlyPayment
            val extraPay = targetItem.extraMonthlyPayment
            val totalPay = targetItem.assignedMonthlyPayment

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PLAN_CARD_BG,
                border = BorderStroke(1.5.dp, PLAN_GREEN),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PLAN_GREEN.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "OBJETIVO ACTUAL #1",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PLAN_GREEN,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = "${debt.interestRateEA}% E.A.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OLED_AMBER
                        )
                    }

                    Text(
                        text = debt.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Saldo pendiente", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = debt.currentBalance.formatCop(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = OLED_RED
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pago mensual sugerido", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(
                                text = totalPay.formatCop(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PLAN_GREEN
                            )
                        }
                    }

                    // Desglose cuota + abono
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = OLED_BG,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mínimo: ${minPay.formatCop()}", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                            Text("+", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                            Text("Abono extra: ${extraPay.formatCop()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PLAN_GREEN)
                            Text("=", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                            Text("Total: ${totalPay.formatCop()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                        }
                    }

                    Button(
                        onClick = { selectedObligationForPay = debt },
                        colors = ButtonDefaults.buttonColors(containerColor = PLAN_GREEN, contentColor = OLED_BG),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(PlusIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Abonar / Registrar Pago", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Cola de Ataque en Cascada
        Text(
            text = "COLA DE ATAQUE EN CASCADA",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = OLED_TEXT_PRIMARY
        )

        if (simulation.projectedDebtSummaries.isEmpty()) {
            OledCard {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No hay obligaciones de deuda registradas", color = OLED_TEXT_MUTED)
                }
            }
        } else {
            simulation.projectedDebtSummaries.forEach { item ->
                val d = item.obligation
                val isTarget = item.status == ObligationAttackStatus.IN_ATTACK

                OledCard(
                    modifier = Modifier.clickable { onEditObligation(d) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (item.status) {
                                        ObligationAttackStatus.IN_ATTACK -> PLAN_GREEN.copy(alpha = 0.2f)
                                        ObligationAttackStatus.PAYING_MINIMUM -> OLED_AMBER.copy(alpha = 0.2f)
                                        ObligationAttackStatus.PAUSED -> Color.Gray.copy(alpha = 0.2f)
                                        ObligationAttackStatus.PAID_OFF -> PLAN_GREEN.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = when (item.status) {
                                            ObligationAttackStatus.IN_ATTACK -> "En Ataque"
                                            ObligationAttackStatus.PAYING_MINIMUM -> "Pagando mínimo"
                                            ObligationAttackStatus.PAUSED -> "En Pausa"
                                            ObligationAttackStatus.PAID_OFF -> "Liquidada"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (item.status) {
                                            ObligationAttackStatus.IN_ATTACK -> PLAN_GREEN
                                            ObligationAttackStatus.PAYING_MINIMUM -> OLED_AMBER
                                            ObligationAttackStatus.PAUSED -> Color.Gray
                                            ObligationAttackStatus.PAID_OFF -> PLAN_GREEN
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = d.debtCategory.displayName,
                                    fontSize = 11.sp,
                                    color = OLED_TEXT_MUTED
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = d.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "Saldo: ${d.currentBalance.formatCop()} • ${d.interestRateEA}% E.A. • Proyección: ${item.projectedPayoffMonthIso}",
                                fontSize = 11.sp,
                                color = OLED_TEXT_MUTED
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = item.assignedMonthlyPayment.formatCop(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTarget) PLAN_GREEN else OLED_TEXT_PRIMARY
                            )
                            Text(
                                text = "/mes",
                                fontSize = 11.sp,
                                color = OLED_TEXT_MUTED
                            )
                        }
                    }
                }
            }
        }
    }

    selectedObligationForPay?.let { obligationToPay ->
        PayObligationDialog(
            initialObligation = obligationToPay,
            allObligations = unifiedObligations,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { selectedObligationForPay = null },
            onConfirmPay = { chosenObligation, amt, srcAcc ->
                onPayObligation(chosenObligation, amt, srcAcc)
                selectedObligationForPay = null
            }
        )
    }
}

@Composable
fun PayObligationDialog(
    initialObligation: UnifiedDebtObligation,
    allObligations: List<UnifiedDebtObligation> = emptyList(),
    activeAccounts: List<String>,
    principalAccount: String,
    onDismiss: () -> Unit,
    onConfirmPay: (obligation: UnifiedDebtObligation, amount: Double, sourceAccount: String) -> Unit
) {
    var selectedObligation by remember { mutableStateOf(initialObligation) }
    var amountText by remember(selectedObligation) {
        mutableStateOf(
            if (selectedObligation.minimumMonthlyPayment > 0) selectedObligation.minimumMonthlyPayment.toString()
            else selectedObligation.currentBalance.toLong().toString()
        )
    }
    var selectedAccount by remember { mutableStateOf(principalAccount) }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text("Registrar Abono a Deuda") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (allObligations.size > 1) {
                    DropdownSelector(
                        label = "Deuda a abonar:",
                        selectedValue = selectedObligation.name,
                        options = allObligations.map { it.name },
                        onSelect = { name ->
                            val found = allObligations.firstOrNull { it.name == name }
                            if (found != null) selectedObligation = found
                        }
                    )
                } else {
                    Text(
                        text = "Abonando a: ${selectedObligation.name}",
                        fontSize = 13.sp,
                        color = OLED_TEXT_MUTED
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto del abono ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DropdownSelector(
                    label = "Cuenta de donde sale el dinero:",
                    selectedValue = selectedAccount,
                    options = activeAccounts,
                    onSelect = { selectedAccount = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parseAmount(amountText)
                    if (amt > 0) {
                        onConfirmPay(selectedObligation, amt, selectedAccount)
                    }
                },
                enabled = parseAmount(amountText) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = PLAN_GREEN, contentColor = OLED_BG)
            ) {
                Text("Confirmar Abono", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = OLED_TEXT_MUTED) }
        }
    )
}
