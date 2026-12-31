package com.lexnicholls.finhelper.ui.navigation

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.CalendarIcon
import com.lexnicholls.finhelper.HomeIcon
import com.lexnicholls.finhelper.LogoutIcon
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.SettingsIcon
import com.lexnicholls.finhelper.WalletIcon
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.getPersonName

@Composable
fun DesktopSidebar(
    selectedSection: String,
    userEmail: String,
    customDisplayName: String,
    onSelectSection: (String) -> Unit,
    onNewMovementClick: () -> Unit,
    onNewScheduledPaymentClick: () -> Unit,
    onNewDebtClick: () -> Unit = {},
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(210.dp)
            .fillMaxHeight()
            .background(OLED_NAV_BG)
            .border(width = 1.dp, color = OLED_BORDER)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // App Title
            Text(
                text = "FinHelper",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Prominent White Button (Nuevo Movimiento)
                Button(
                    onClick = onNewMovementClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = OLED_BG),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(16.dp))
                        Text("Nuevo Movimiento", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Amber Button (Pago Programado)
                Button(
                    onClick = onNewScheduledPaymentClick,
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_AMBER, contentColor = OLED_BG),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(PlusIcon, contentDescription = null, tint = OLED_BG, modifier = Modifier.size(16.dp))
                        Text("Pago Programado", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Red/Coral Button (Nueva Deuda Natural)
                Button(
                    onClick = onNewDebtClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(PlusIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Nueva Deuda Natural", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Navigation Items
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SidebarNavItem(
                    label = "Inicio",
                    icon = HomeIcon,
                    isSelected = selectedSection == "Inicio",
                    onClick = { onSelectSection("Inicio") }
                )
                SidebarNavItem(
                    label = "Finanzas",
                    icon = WalletIcon,
                    isSelected = selectedSection == "Finanzas",
                    onClick = { onSelectSection("Finanzas") }
                )
                SidebarNavItem(
                    label = "Calendario",
                    icon = CalendarIcon,
                    isSelected = selectedSection == "Calendario",
                    onClick = { onSelectSection("Calendario") }
                )
                SidebarNavItem(
                    label = "Ajustes",
                    icon = SettingsIcon,
                    isSelected = selectedSection == "Ajustes",
                    onClick = { onSelectSection("Ajustes") }
                )
            }
        }

        // Bottom User Profile & Sign Out
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OLED_BORDER, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(OLED_GREEN.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = getPersonName(userEmail, userEmail, customDisplayName).take(1).uppercase(),
                        color = OLED_GREEN,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = getPersonName(userEmail, userEmail, customDisplayName),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = OLED_TEXT_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSignOut() }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(LogoutIcon, contentDescription = "Cerrar sesión", tint = OLED_RED, modifier = Modifier.size(16.dp))
                Text("Cerrar sesión", fontSize = 11.sp, color = OLED_RED, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun SidebarNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) Color(0xFF222228) else Color.Transparent
    val contentColor = if (isSelected) OLED_TEXT_PRIMARY else OLED_NAV_INACTIVE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = contentColor
        )
    }
}
