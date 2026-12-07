package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*

@Composable
fun PocketItemCard(
    pocket: AccountPocket,
    onClick: () -> Unit
) {
    val parseColor = remember(pocket.colorHex) {
        try {
            Color(pocket.colorHex.removePrefix("#").toLong(16) or 0xFF000000)
        } catch (_: Exception) {
            OLED_BLUE
        }
    }

    OledCard(
        modifier = Modifier
            .width(160.dp)
            .heightIn(min = 96.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pocket.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(parseColor)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pocket.balance.formatCop(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OLED_GREEN
                )

                if (pocket.targetAmount > 0.0) {
                    val progress = (pocket.balance / pocket.targetAmount).toFloat().coerceIn(0f, 1f)
                    Text(
                        text = "Meta: ${pocket.targetAmount.formatCop()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = OLED_TEXT_MUTED
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = parseColor,
                        trackColor = OLED_BORDER
                    )
                } else {
                    Text(
                        text = "Toca para gestionar",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = OLED_TEXT_MUTED
                    )
                }
            }
        }
    }
}

@Composable
fun CreatePocketButtonCard(
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = OLED_SURFACE,
        border = BorderStroke(1.dp, OLED_BORDER),
        modifier = Modifier
            .width(130.dp)
            .height(96.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = PlusIcon,
                contentDescription = "Crear bolsillo",
                tint = OLED_GREEN,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "+ Crear bolsillo",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )
        }
    }
}

@Composable
fun CreateEditPocketDialog(
    pocketToEdit: AccountPocket?,
    accountId: Long,
    accountName: String,
    ownerEmail: String,
    onDismiss: () -> Unit,
    onSave: (AccountPocket) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val isEdit = pocketToEdit != null
    var name by remember(pocketToEdit) { mutableStateOf(pocketToEdit?.name ?: "") }
    var initialBalanceText by remember(pocketToEdit) {
        mutableStateOf(
            pocketToEdit?.balance?.let {
                if (it != 0.0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var targetAmountText by remember(pocketToEdit) {
        mutableStateOf(
            pocketToEdit?.targetAmount?.let {
                if (it > 0) (if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()) else ""
            } ?: ""
        )
    }
    var selectedColorHex by remember(pocketToEdit) { mutableStateOf(pocketToEdit?.colorHex ?: "#3B82F6") }

    val colorsList = listOf("#3B82F6", "#22C55E", "#F59E0B", "#EF4444", "#8B5CF6", "#EC4899")

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Editar Bolsillo" else "Crear Bolsillo de Ahorro") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del bolsillo", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: Emergencias, Arriendo, Viaje") },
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
                    value = initialBalanceText,
                    onValueChange = { initialBalanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Saldo inicial ($)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 100000") },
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
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Meta opcional ($)", color = OLED_TEXT_MUTED) },
                    placeholder = { Text("Ej: 2000000") },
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

                Text("Color distintivo:", style = MaterialTheme.typography.labelSmall, color = OLED_TEXT_MUTED)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    colorsList.forEach { hex ->
                        val colorVal = Color(hex.removePrefix("#").toLong(16) or 0xFF000000)
                        val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colorVal)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) OLED_TEXT_PRIMARY else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isNotBlank()) {
                        val initBal = parseAmount(initialBalanceText)
                        val targetVal = parseAmount(targetAmountText)
                        val pocket = (pocketToEdit ?: AccountPocket(
                            accountId = accountId,
                            accountName = accountName,
                            ownerEmail = ownerEmail
                        )).copy(
                            accountId = accountId,
                            accountName = accountName,
                            ownerEmail = ownerEmail,
                            name = trimmedName,
                            balance = initBal,
                            targetAmount = targetVal,
                            colorHex = selectedColorHex
                        )
                        onSave(pocket)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White)
            ) {
                Text(if (isEdit) "Guardar Cambios" else "Crear Bolsillo", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEdit && pocketToEdit.id != null && onDelete != null) {
                    TextButton(onClick = { onDelete(pocketToEdit.id) }) {
                        Text("Eliminar", color = OLED_RED)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = OLED_TEXT_MUTED)
                }
            }
        }
    )
}

@Composable
fun PocketActionDialog(
    pocket: AccountPocket,
    accountName: String,
    onDismiss: () -> Unit,
    onTransfer: (amount: Double, toPocket: Boolean) -> Unit,
    onEdit: () -> Unit
) {
    var mode by remember { mutableStateOf<String?>(null) } // "SAVING" (+), "WITHDRAWING" (-), or null
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        containerColor = OLED_SURFACE,
        titleContentColor = OLED_TEXT_PRIMARY,
        textContentColor = OLED_TEXT_PRIMARY,
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Bolsillo: ${pocket.name}")
                Text(
                    text = "Saldo actual: ${pocket.balance.formatCop()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OLED_GREEN,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (mode == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { mode = "SAVING" },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ Meter plata", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { mode = "WITHDRAWING" },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_AMBER, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("- Sacar plata", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }

                    HorizontalDivider(color = OLED_BORDER.copy(alpha = 0.5f))

                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Editar o Eliminar Bolsillo", color = OLED_TEXT_MUTED, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                } else {
                    val isSaving = mode == "SAVING"
                    Text(
                        text = if (isSaving) "Ahorrar en bolsillo desde $accountName" else "Retirar de bolsillo hacia $accountName",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                        placeholder = { Text("Ej: 50000") },
                        visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_BG,
                            unfocusedContainerColor = OLED_BG,
                            focusedBorderColor = if (isSaving) OLED_GREEN else OLED_AMBER,
                            unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY,
                            unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (mode != null) {
                val isSaving = mode == "SAVING"
                Button(
                    onClick = {
                        val amount = parseAmount(amountText)
                        if (amount > 0.0) {
                            onTransfer(amount, isSaving)
                        }
                    },
                    enabled = amountText.isNotBlank() && parseAmount(amountText) > 0.0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaving) OLED_GREEN else OLED_AMBER,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isSaving) "Ahorrar" else "Retirar", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (mode != null) mode = null
                    else onDismiss()
                }
            ) {
                Text(if (mode != null) "Atrás" else "Cerrar", color = OLED_TEXT_MUTED)
            }
        }
    )
}
