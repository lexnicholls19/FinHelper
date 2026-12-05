package com.lexnicholls.finhelper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.ArrowDownIcon
import com.lexnicholls.finhelper.ArrowRightLeftIcon
import com.lexnicholls.finhelper.ArrowUpIcon
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.TrashIcon
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*

@Composable
fun TransactionItemCard(
    transaction: Transaction,
    customDisplayName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val currentUserEmail = Backend.currentUserEmail()
    val personName = getPersonName(transaction.createdBy, currentUserEmail, customDisplayName)
    val isExpense = transaction.type == "EXPENSE"
    val isTransfer = transaction.type == "TRANSFER"

    val titleText = when {
        isTransfer -> "${transaction.account} ➔ ${transaction.destinationAccount ?: "Destino"}"
        else -> transaction.description.ifBlank { transaction.category }
    }

    val subtitleText = when {
        isTransfer -> "Transferencia • ${transaction.date}"
        else -> "${transaction.account} · ${transaction.category} · ${transaction.date}"
    }

    val amountColor = when {
        isTransfer -> OLED_BLUE
        isExpense -> OLED_RED
        else -> OLED_GREEN
    }

    val iconVector = when {
        isTransfer -> ArrowRightLeftIcon
        isExpense -> ArrowDownIcon
        else -> ArrowUpIcon
    }

    val amountPrefix = when {
        isTransfer -> ""
        isExpense -> "- "
        else -> "+ "
    }

    OledCard(modifier = Modifier.clickable { onEdit() }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(amountColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(iconVector, contentDescription = null, tint = amountColor, modifier = Modifier.size(18.dp))
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = OLED_SURFACE,
                            modifier = Modifier.border(1.dp, OLED_BORDER, RoundedCornerShape(4.dp))
                        ) {
                            Text(
                                text = personName,
                                style = MaterialTheme.typography.labelSmall,
                                color = OLED_TEXT_MUTED,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$amountPrefix${transaction.amount.formatCop()}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }
        }
    }
}

@Composable
fun AccountTransactionItemCard(
    transaction: Transaction,
    accountName: String,
    isCreditCard: Boolean,
    customDisplayName: String,
    onEdit: () -> Unit
) {
    val currentUserEmail = Backend.currentUserEmail()
    val personName = getPersonName(transaction.createdBy, currentUserEmail, customDisplayName)

    val isIncomingTransfer = transaction.type == "TRANSFER" && transaction.destinationAccount?.trim()?.equals(accountName.trim(), ignoreCase = true) == true
    val isOutgoingTransfer = transaction.type == "TRANSFER" && transaction.account.trim().equals(accountName.trim(), ignoreCase = true)
    val isExpense = transaction.type == "EXPENSE"
    val isIncome = transaction.type == "INCOME"

    val (badgeText, badgeColor, amountPrefix, amtColor, icon) = when {
        isCreditCard -> {
            if (isExpense || isOutgoingTransfer) {
                Tuple5("Compra", OLED_RED, "- ", OLED_RED, ArrowDownIcon)
            } else {
                Tuple5("Abono", OLED_GREEN, "+ ", OLED_GREEN, ArrowUpIcon)
            }
        }
        else -> {
            when {
                isIncome || isIncomingTransfer -> Tuple5("Ingreso / Entrante", OLED_GREEN, "+ ", OLED_GREEN, ArrowUpIcon)
                isExpense -> Tuple5("Gasto", OLED_RED, "- ", OLED_RED, ArrowDownIcon)
                else -> Tuple5("Transferencia Saliente", OLED_BLUE, "- ", OLED_BLUE, ArrowRightLeftIcon)
            }
        }
    }

    val titleText = when {
        transaction.type == "TRANSFER" -> {
            if (isIncomingTransfer) "De ${transaction.account}" else "Hacia ${transaction.destinationAccount ?: "Otra cuenta"}"
        }
        else -> transaction.description.ifBlank { transaction.category }
    }

    val subtitleText = "${transaction.category} · ${transaction.date}"

    OledCard(modifier = Modifier.clickable { onEdit() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(amtColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = amtColor, modifier = Modifier.size(18.dp))
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$subtitleText · $personName",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )
                }
            }

            Text(
                text = "$amountPrefix${transaction.amount.formatCop()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = amtColor
            )
        }
    }
}

@Composable
fun ScheduledItemCard(
    payment: ScheduledPayment,
    onMarkAsPaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    OledCard(modifier = Modifier.clickable { onEdit() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(payment.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = OLED_TEXT_PRIMARY)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (payment.isCreditCardBill) OLED_AMBER.copy(alpha = 0.2f) else OLED_BLUE.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (payment.isCreditCardBill) "Tarjeta" else payment.frequency,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (payment.isCreditCardBill) OLED_AMBER else OLED_BLUE,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Vence: ${payment.dueDate}${payment.installmentsInfo?.let { " • $it" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OLED_TEXT_MUTED
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(payment.amount.formatCop(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = OLED_AMBER)
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onMarkAsPaid,
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text("Marcar pagado", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(TrashIcon, contentDescription = "Eliminar", tint = OLED_RED, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
