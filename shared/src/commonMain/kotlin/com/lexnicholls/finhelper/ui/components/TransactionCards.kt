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
import androidx.compose.ui.text.style.TextOverflow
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
    val isPocket = transaction.category.trim().equals("Bolsillos", ignoreCase = true)
    val isExpense = transaction.type == "EXPENSE"
    val isTransfer = transaction.type == "TRANSFER"

    val titleText = when {
        transaction.description.isNotBlank() -> transaction.description
        isTransfer -> "${transaction.account} ➔ ${transaction.destinationAccount ?: "Destino"}"
        else -> transaction.category
    }

    val subtitleText = when {
        isPocket -> "Bolsillo · ${transaction.date}"
        isTransfer -> "Transferencia · ${transaction.date}"
        else -> "${transaction.account} · ${transaction.category} · ${transaction.date}"
    }

    val amountColor = when {
        isPocket -> OLED_BLUE
        isTransfer -> OLED_BLUE
        isExpense -> OLED_RED
        else -> OLED_GREEN
    }

    val iconVector = when {
        isPocket -> ArrowRightLeftIcon
        isTransfer -> ArrowRightLeftIcon
        isExpense -> ArrowDownIcon
        else -> ArrowUpIcon
    }

    val amountPrefix = when {
        isPocket -> ""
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
                        if (transaction.installments != null && transaction.installments > 1) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = OLED_AMBER.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${transaction.installments} cuotas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OLED_AMBER,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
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

    val isPocket = transaction.category.trim().equals("Bolsillos", ignoreCase = true)
    val accountTrimmed = accountName.trim()
    val destAcc = (transaction.destinationAccount ?: transaction.toAccount ?: "").trim()

    val isIncomingTransfer = transaction.type == "TRANSFER" && destAcc.equals(accountTrimmed, ignoreCase = true)
    val isOutgoingTransfer = transaction.type == "TRANSFER" && transaction.account.trim().equals(accountTrimmed, ignoreCase = true)
    val isExpense = transaction.type == "EXPENSE"
    val isIncome = transaction.type == "INCOME"

    val (badgeText, badgeColor, amountPrefix, amtColor, icon) = when {
        isPocket -> {
            if (isIncomingTransfer) {
                Tuple5("Bolsillo", OLED_BLUE, "+ ", OLED_GREEN, ArrowUpIcon)
            } else {
                Tuple5("Bolsillo", OLED_BLUE, "- ", OLED_BLUE, ArrowDownIcon)
            }
        }
        isCreditCard -> {
            if (isExpense || isOutgoingTransfer) {
                Tuple5("Compra", OLED_RED, "- ", OLED_RED, ArrowDownIcon)
            } else {
                Tuple5("Abono", OLED_GREEN, "+ ", OLED_GREEN, ArrowUpIcon)
            }
        }
        else -> {
            when {
                isIncomingTransfer -> Tuple5("Transf. Entrante", OLED_GREEN, "+ ", OLED_GREEN, ArrowUpIcon)
                isOutgoingTransfer -> Tuple5("Transf. Saliente", OLED_BLUE, "- ", OLED_BLUE, ArrowDownIcon)
                isIncome -> Tuple5("Ingreso", OLED_GREEN, "+ ", OLED_GREEN, ArrowUpIcon)
                isExpense -> Tuple5("Gasto", OLED_RED, "- ", OLED_RED, ArrowDownIcon)
                else -> Tuple5("Transferencia", OLED_BLUE, "- ", OLED_BLUE, ArrowDownIcon)
            }
        }
    }

    val transferAccountSub = if (isIncomingTransfer) {
        "Desde ${transaction.account}"
    } else {
        "Hacia ${if (destAcc.isNotBlank()) destAcc else "Otra cuenta"}"
    }

    val titleText = when {
        transaction.type == "TRANSFER" -> {
            if (transaction.description.isNotBlank() && !transaction.description.startsWith("Transferencia")) {
                transaction.description
            } else {
                transferAccountSub
            }
        }
        transaction.description.isNotBlank() -> transaction.description
        else -> transaction.category
    }

    val subtitleText = when {
        transaction.type == "TRANSFER" -> {
            if (transaction.description.isNotBlank() && !transaction.description.startsWith("Transferencia")) {
                "$transferAccountSub · ${transaction.date}"
            } else {
                "${transaction.category} · ${transaction.date}"
            }
        }
        else -> "${transaction.category} · ${transaction.date}"
    }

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
                        if (transaction.installments != null && transaction.installments > 1) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = OLED_AMBER.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${transaction.installments} cuotas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OLED_AMBER,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = payment.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = OLED_TEXT_PRIMARY,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (payment.isCreditCardBill) OLED_AMBER.copy(alpha = 0.2f) else OLED_BLUE.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (payment.isCreditCardBill) "Tarjeta" else payment.frequency,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (payment.isCreditCardBill) OLED_AMBER else OLED_BLUE,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (payment.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = OLED_SURFACE
                        ) {
                            Text(
                                text = payment.category,
                                fontSize = 11.sp,
                                color = OLED_TEXT_MUTED,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "• Vence: ${payment.dueDate}${payment.installmentsInfo?.let { " ($it)" } ?: ""}",
                        fontSize = 11.sp,
                        color = OLED_TEXT_MUTED,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        Text(
                            text = "Marcar pagado",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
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
