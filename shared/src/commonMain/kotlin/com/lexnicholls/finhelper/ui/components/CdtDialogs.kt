package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.domain.calculateCdtProgressSummary
import com.lexnicholls.finhelper.domain.calculateCdtsOverview
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.util.*

@Composable
fun CdtCard(
    cdt: CdtItem,
    onRedeem: () -> Unit,
    onDelete: () -> Unit
) {
    val summary = remember(cdt) {
        calculateCdtProgressSummary(cdt)
    }
    val pctInt = (summary.progressFraction * 100).toInt()

    Surface(
        modifier = Modifier.width(260.dp),
        shape = RoundedCornerShape(12.dp),
        color = OLED_SURFACE,
        border = BorderStroke(1.dp, if (summary.isMatured) OLED_GREEN.copy(alpha = 0.5f) else OLED_BORDER)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cdt.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY,
                        maxLines = 1
                    )
                    Text(
                        text = "Cuenta: ${cdt.accountName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OLED_TEXT_MUTED
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (summary.isMatured) OLED_GREEN.copy(alpha = 0.2f) else Color(0xFF3B82F6).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "${cdt.termDays} días · ${cdt.annualRate}% E.A.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.isMatured) OLED_GREEN else Color(0xFF60A5FA),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Capital: ${cdt.principalAmount.formatCop()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OLED_TEXT_MUTED
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Valor estimado:",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_PRIMARY
                    )
                    Text(
                        text = summary.estimatedReturn.formatCop(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_GREEN
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (summary.isMatured) "Vencido · Listo para redimir"
                               else "Faltan ${summary.remainingDays} días · Vence ${cdt.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (summary.isMatured) OLED_GREEN else OLED_TEXT_MUTED,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "$pctInt%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY,
                        fontSize = 10.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { summary.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (summary.isMatured) OLED_GREEN else Color(0xFF3B82F6),
                    trackColor = Color(0xFF27272A)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Eliminar", color = OLED_RED, fontSize = 11.sp)
                }

                if (cdt.status == "ACTIVE") {
                    Button(
                        onClick = onRedeem,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (summary.isMatured) OLED_GREEN else Color(0xFF27272A),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (summary.isMatured) "Redimir" else "Redimir ya",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF27272A)
                    ) {
                        Text(
                            text = "Redimido",
                            style = MaterialTheme.typography.labelSmall,
                            color = OLED_TEXT_MUTED,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CdtsSummaryCard(
    cdts: List<CdtItem>,
    onRedeemCdt: (CdtItem) -> Unit,
    onDeleteCdt: (Long) -> Unit,
    onOpenAddCdt: () -> Unit
) {
    val overview = remember(cdts) { calculateCdtsOverview(cdts) }
    if (overview.activeCdts.isEmpty() && cdts.isEmpty()) return

    val totalInvested = overview.totalInvested
    val totalProjected = overview.totalProjectedReturn
    val activeCdts = overview.activeCdts.map { it.cdt }

    OledCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Inversiones en CDT", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                    Surface(shape = RoundedCornerShape(4.dp), color = OLED_GREEN.copy(alpha = 0.2f)) {
                        Text("${activeCdts.size} activos", style = MaterialTheme.typography.labelSmall, color = OLED_GREEN, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                TextButton(onClick = onOpenAddCdt, contentPadding = PaddingValues(0.dp)) {
                    Text("+ Nuevo CDT", fontSize = 11.sp, color = OLED_GREEN, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Invertido", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(totalInvested.formatCop(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Proyectado al Vencimiento", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Text(totalProjected.formatCop(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_GREEN)
                }
            }

            if (activeCdts.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activeCdts, key = { it.id ?: it.name }) { cdt ->
                        CdtCard(
                            cdt = cdt,
                            onRedeem = { onRedeemCdt(cdt) },
                            onDelete = { cdt.id?.let { onDeleteCdt(it) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateCdtButtonCard(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(160.dp)
            .height(180.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = OLED_BG,
        border = BorderStroke(1.dp, OLED_BORDER)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF27272A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(PlusIcon, contentDescription = null, tint = OLED_TEXT_PRIMARY, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Nuevo CDT",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )
            Text(
                text = "Inversión a término",
                style = MaterialTheme.typography.labelSmall,
                color = OLED_TEXT_MUTED,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun CdtFormDialog(
    activeAccounts: List<String>,
    defaultAccount: String = "Lulo",
    onDismiss: () -> Unit,
    onSave: (cdt: CdtItem, deductFromAccount: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("CDT Lulo 90d") }
    var selectedAccount by remember { mutableStateOf(if (activeAccounts.contains(defaultAccount)) defaultAccount else activeAccounts.firstOrNull() ?: "Lulo") }
    var amountText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("10.5") }
    var startDateText by remember { mutableStateOf(todayDateString()) }
    var selectedTermDays by remember { mutableStateOf(90) }
    var customTermText by remember { mutableStateOf("") }
    var isCustomTerm by remember { mutableStateOf(false) }
    var deductFromAccount by remember { mutableStateOf(true) }

    val termDays = if (isCustomTerm) customTermText.toIntOrNull() ?: 90 else selectedTermDays
    val principal = parseAmount(amountText)
    val rate = rateText.toDoubleOrNull() ?: 0.0

    val endDateCalculated = remember(startDateText, termDays) {
        addDaysToDate(startDateText, termDays)
    }
    val estimatedReturn = remember(principal, rate, termDays) {
        calculateCdtEstimatedReturn(principal, rate, termDays)
    }
    val estimatedProfit = maxOf(0.0, estimatedReturn - principal)

    val quickTerms = listOf(90, 120, 180, 270, 360, 540)

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Certificado de Depósito (CDT)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del CDT", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: CDT Lulo 180d, CDT Bancolombia") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cuenta origen del dinero:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeAccounts.take(4).forEach { accName ->
                            val isSel = selectedAccount.equals(accName, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) OLED_GREEN.copy(alpha = 0.2f) else OLED_BG,
                                border = BorderStroke(1.dp, if (isSel) OLED_GREEN else OLED_BORDER),
                                modifier = Modifier.clickable {
                                    selectedAccount = accName
                                    if (name.startsWith("CDT")) {
                                        name = "CDT $accName ${termDays}d"
                                    }
                                }
                            ) {
                                Text(
                                    text = accName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) OLED_GREEN else OLED_TEXT_PRIMARY,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Monto ($)", color = OLED_TEXT_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("Ej: 1000000") },
                        visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                            focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.weight(1.35f)
                    )

                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Tasa E.A. (%)", color = OLED_TEXT_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("Ej: 10.5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                            focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = startDateText,
                    onValueChange = { startDateText = formatDateAutoDashes(it, startDateText) },
                    label = { Text("Fecha de inicio (AAAA-MM-DD)", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Plazo en días:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickTerms.chunked(3).forEach { rowTerms ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTerms.forEach { d ->
                                    val isSel = !isCustomTerm && selectedTermDays == d
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSel) OLED_GREEN.copy(alpha = 0.2f) else OLED_BG,
                                        border = BorderStroke(1.dp, if (isSel) OLED_GREEN else OLED_BORDER),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                isCustomTerm = false
                                                selectedTermDays = d
                                                if (name.startsWith("CDT")) {
                                                    name = "CDT $selectedAccount ${d}d"
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${d}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSel) OLED_GREEN else OLED_TEXT_PRIMARY,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isCustomTerm) {
                        OutlinedTextField(
                            value = customTermText,
                            onValueChange = { customTermText = it },
                            label = { Text("Plazo personalizado (días)", color = OLED_TEXT_MUTED) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                                focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                                focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        TextButton(
                            onClick = { isCustomTerm = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Usar plazo personalizado...", fontSize = 11.sp, color = OLED_GREEN)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = OLED_BG,
                    border = BorderStroke(1.dp, OLED_BORDER),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Fecha de vencimiento:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(endDateCalculated, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rendimiento estimado:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text("+${estimatedProfit.formatCop()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = OLED_GREEN)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total al vencimiento:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                            Text(estimatedReturn.formatCop(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OLED_GREEN)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { deductFromAccount = !deductFromAccount }
                ) {
                    Checkbox(
                        checked = deductFromAccount,
                        onCheckedChange = { deductFromAccount = it },
                        colors = CheckboxDefaults.colors(checkedColor = OLED_GREEN, checkmarkColor = Color.White)
                    )
                    Text(
                        text = "Descontar del saldo disponible de la cuenta",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_PRIMARY
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isNotBlank() && principal > 0) {
                        val cdt = CdtItem(
                            accountName = selectedAccount,
                            name = trimmedName,
                            principalAmount = principal,
                            annualRate = rate,
                            termDays = termDays,
                            startDate = startDateText,
                            endDate = endDateCalculated,
                            status = "ACTIVE"
                        )
                        onSave(cdt, deductFromAccount)
                    }
                },
                enabled = name.isNotBlank() && principal > 0,
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White)
            ) {
                Text("Crear CDT", fontWeight = FontWeight.Bold)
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
fun RedeemCdtDialog(
    cdt: CdtItem,
    onDismiss: () -> Unit,
    onConfirmRedeem: (finalAmount: Double) -> Unit
) {
    val estimatedReturn = remember(cdt.principalAmount, cdt.annualRate, cdt.termDays) {
        calculateCdtEstimatedReturn(cdt.principalAmount, cdt.annualRate, cdt.termDays)
    }
    var amountText by remember { mutableStateOf(if (estimatedReturn % 1.0 == 0.0) estimatedReturn.toLong().toString() else estimatedReturn.toString()) }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text("Redimir CDT: ${cdt.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Al redimir este CDT, el dinero final abonado regresará a la cuenta ${cdt.accountName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OLED_TEXT_MUTED
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto final recibido ($)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: ${estimatedReturn.formatCop()}") },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG, unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_GREEN, unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY, unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAmt = parseAmount(amountText)
                    onConfirmRedeem(if (finalAmt > 0) finalAmt else estimatedReturn)
                },
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White)
            ) {
                Text("Confirmar Redención", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = OLED_TEXT_MUTED)
            }
        }
    )
}
