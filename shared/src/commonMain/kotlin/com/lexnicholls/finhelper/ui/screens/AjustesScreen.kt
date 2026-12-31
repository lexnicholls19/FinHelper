package com.lexnicholls.finhelper.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.AppPreferences
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.CategoryItem
import com.lexnicholls.finhelper.CheckIcon
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.DownloadIcon
import com.lexnicholls.finhelper.DriveConsentRequiredException
import com.lexnicholls.finhelper.EditIcon
import com.lexnicholls.finhelper.PlusIcon
import com.lexnicholls.finhelper.StarIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.TrashIcon
import com.lexnicholls.finhelper.WarningIcon
import com.lexnicholls.finhelper.domain.AccountDetailState
<<<<<<< Updated upstream
=======
import com.lexnicholls.finhelper.domain.getAccountItemForName
import com.lexnicholls.finhelper.domain.isCredit
>>>>>>> Stashed changes
import com.lexnicholls.finhelper.exportAndUploadToDrive
import com.lexnicholls.finhelper.generateMonthlyExcel
import com.lexnicholls.finhelper.getPreference
import com.lexnicholls.finhelper.isDesktopPlatform
import com.lexnicholls.finhelper.isNotificationListenerEnabled
import com.lexnicholls.finhelper.openNotificationListenerSettings
import com.lexnicholls.finhelper.rememberDriveConsentLauncher
import com.lexnicholls.finhelper.savePreference
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
<<<<<<< Updated upstream
import com.lexnicholls.finhelper.isDesktopPlatform
=======
>>>>>>> Stashed changes
import com.lexnicholls.finhelper.isNotificationListenerEnabled
import com.lexnicholls.finhelper.openNotificationListenerSettings
import com.lexnicholls.finhelper.rememberDriveConsentLauncher
import com.lexnicholls.finhelper.domain.getAccountItemForName
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.ui.components.*
import com.lexnicholls.finhelper.util.*

@Composable
fun AjustesSectionDesktop(
    userEmail: String,
    customDisplayName: String,
    activeAccounts: List<String>,
    accountItems: List<AccountItem> = emptyList(),
    principalAccount: String,
    monthTransactions: List<Transaction> = emptyList(),
    selectedYear: Int = 2026,
    selectedMonth: Int = 7,
    accountStates: List<AccountDetailState> = emptyList(),
    allCdts: List<CdtItem> = emptyList(),
    allTransactions: List<Transaction> = monthTransactions,
    includeCreditInAvailableBalance: Boolean = AppPreferences.getIncludeCreditInAvailableBalance(),
    onToggleIncludeCreditInAvailableBalance: (Boolean) -> Unit = { AppPreferences.setIncludeCreditInAvailableBalance(it) },
    categoriesList: List<CategoryItem> = emptyList(),
    onAddCategory: (name: String, type: String) -> Unit = { _, _ -> },
    onUpdateCategory: (id: Long, newName: String, type: String) -> Unit = { _, _, _ -> },
    onDeleteCategory: (id: Long) -> Unit = {},
    onUpdateDisplayName: (String) -> Unit,
    onAddAccount: (name: String, type: String, creditLimit: Double, initialBalance: Double, balanceStartDate: String) -> Unit,
    onUpdateAccount: (AccountItem) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSetPrincipalAccount: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var nameInput by remember(customDisplayName) { mutableStateOf(customDisplayName) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var accountToEditState by remember { mutableStateOf<AccountItem?>(null) }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToEditState by remember { mutableStateOf<CategoryItem?>(null) }

    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var pendingExportLambda by remember { mutableStateOf<(() -> Unit)?>(null) }

    val handleConsentLaunch = rememberDriveConsentLauncher {
        pendingExportLambda?.invoke()
    }

    fun performExport() {
        scope.launch {
            isExporting = true
            exportMessage = null
            try {
                val formattedMonth = selectedMonth.toString().padStart(2, '0')
                val fileName = "Presupuesto mensual $formattedMonth-$selectedYear.xlsx"
                val monthName = MONTH_NAMES.getOrElse(selectedMonth - 1) { "Mes" }
                val monthLabel = "$monthName $selectedYear"

                val result = withContext(Dispatchers.IO) {
                    val bytes = generateMonthlyExcel(
                        monthLabel = monthLabel,
                        transactions = monthTransactions,
                        accountStates = accountStates,
                        cdts = allCdts,
                        allTransactions = allTransactions,
                        currentYear = selectedYear,
                        currentMonth = selectedMonth
                    )
                    exportAndUploadToDrive(fileName, bytes, selectedYear.toString())
                }
                result.fold(
                    onSuccess = { msg -> exportMessage = msg },
                    onFailure = { err ->
                        if (err is DriveConsentRequiredException) {
                            pendingExportLambda = { performExport() }
                            val launched = handleConsentLaunch(err)
                            if (!launched) {
                                exportMessage = "Error: Se requiere autorización de Google Drive"
                            }
                        } else {
                            exportMessage = "Error: ${err.message ?: "Falló la exportación"}"
                        }
                    }
                )
            } catch (e: Exception) {
                exportMessage = "Error: ${e.message ?: "Ocurrió un error inesperado"}"
            } finally {
                isExporting = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Configuración",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OLED_TEXT_PRIMARY
            )

            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Perfil de Usuario",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )

                    Text(
                        text = "Correo: $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nombre a mostrar en la app", color = OLED_TEXT_MUTED) },
                        placeholder = { Text("Ej: Juan") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = OLED_SURFACE,
                            unfocusedContainerColor = OLED_SURFACE,
                            focusedBorderColor = OLED_GREEN,
                            unfocusedBorderColor = OLED_BORDER,
                            focusedTextColor = OLED_TEXT_PRIMARY,
                            unfocusedTextColor = OLED_TEXT_PRIMARY
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onUpdateDisplayName(nameInput.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Guardar Nombre", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Preferencias de Cálculo
            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Preferencias de Cálculo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Incluir cupo de tarjeta de crédito en el disponible",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (includeCreditInAvailableBalance) {
                                    "El saldo disponible suma también el cupo disponible de tus tarjetas de crédito."
                                } else {
                                    "El saldo disponible muestra solo tu dinero real (cuentas débito y efectivo)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = OLED_TEXT_MUTED
                            )
                        }

                        Switch(
                            checked = includeCreditInAvailableBalance,
                            onCheckedChange = { onToggleIncludeCreditInAvailableBalance(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = OLED_GREEN,
                                uncheckedThumbColor = OLED_TEXT_MUTED,
                                uncheckedTrackColor = OLED_SURFACE
                            )
                        )
                    }
                }
            }

            // Exportar Respaldo en Excel
            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Exportar Respaldo en Excel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )

                    Text(
                        text = "Genera y guarda una copia de seguridad en formato Excel (.xlsx) para el mes seleccionado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )

                    Button(
                        onClick = { performExport() },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_SURFACE, contentColor = OLED_TEXT_PRIMARY),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = OLED_GREEN,
                                    strokeWidth = 2.dp
                                )
                                Text("Generando y guardando...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(DownloadIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(18.dp))
                                Text("Exportar mes actual a Google Drive", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    exportMessage?.let { msg ->
                        val isError = msg.startsWith("Error")
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) OLED_RED else OLED_GREEN,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gestión de Cuentas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY
                            )
                            Text(
                                text = "Añade, edita, elimina o marca tu cuenta principal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OLED_TEXT_MUTED
                            )
                        }

                        Button(
                            onClick = {
                                accountToEditState = null
                                showAddAccountDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(PlusIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Añadir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    activeAccounts.forEach { accName ->
                        val accItem = getAccountItemForName(accName, accountItems, userEmail)
                        val isPrincipal = accName.equals(principalAccount, ignoreCase = true)
                        val isCredit = accItem.type == "CREDIT"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OLED_BORDER, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = accName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OLED_TEXT_PRIMARY
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isCredit) OLED_AMBER.copy(alpha = 0.15f) else OLED_GREEN.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (isCredit) "Crédito (${accItem.creditLimit.formatCop()})" else "Débito",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCredit) OLED_AMBER else OLED_GREEN,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (accItem.initialBalance != 0.0 || accItem.balanceStartDate.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = OLED_SURFACE
                                    ) {
                                        val detailsText = buildString {
                                            if (accItem.initialBalance != 0.0) append("Ini: ${accItem.initialBalance.formatCop()}")
                                            if (accItem.balanceStartDate.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("Desde: ${accItem.balanceStartDate}")
                                            }
                                        }
                                        Text(
                                            text = detailsText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OLED_TEXT_MUTED,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (isPrincipal) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = OLED_GREEN.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(StarIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(12.dp))
                                            Text("Principal", style = MaterialTheme.typography.labelSmall, color = OLED_GREEN)
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { accountToEditState = accItem },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = EditIcon,
                                        contentDescription = "Editar cuenta",
                                        tint = OLED_TEXT_MUTED,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (!isPrincipal) {
                                    TextButton(
                                        onClick = { onSetPrincipalAccount(accName) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Hacer principal", fontSize = 11.sp, color = OLED_TEXT_MUTED)
                                    }

                                    if (activeAccounts.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteAccount(accName) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = TrashIcon,
                                                contentDescription = "Eliminar cuenta",
                                                tint = OLED_RED,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Gestión de Categorías
            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gestionar Categorías",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OLED_TEXT_PRIMARY
                            )
                            Text(
                                text = "Añade, edita o elimina tus categorías de gastos e ingresos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OLED_TEXT_MUTED
                            )
                        }

                        Button(
                            onClick = {
                                categoryToEditState = null
                                showAddCategoryDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(PlusIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Añadir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val expenseCategoryNames = remember(categoriesList) {
                        getCategoriesForType("EXPENSE", categoriesList)
                    }
                    val incomeCategoryNames = remember(categoriesList) {
                        getCategoriesForType("INCOME", categoriesList)
                    }

                    Text("Gastos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OLED_RED)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(expenseCategoryNames) { catName ->
                            val catItem = categoriesList.firstOrNull { it.name.equals(catName, ignoreCase = true) && it.type.equals("EXPENSE", ignoreCase = true) }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    categoryToEditState = catItem ?: CategoryItem(name = catName, type = "EXPENSE")
                                },
                                label = { Text(catName, fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(EditIcon, contentDescription = "Editar", tint = OLED_TEXT_MUTED, modifier = Modifier.size(12.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = OLED_SURFACE,
                                    labelColor = OLED_TEXT_PRIMARY
                                ),
                                border = BorderStroke(1.dp, OLED_BORDER)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text("Ingresos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OLED_GREEN)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(incomeCategoryNames) { catName ->
                            val catItem = categoriesList.firstOrNull { it.name.equals(catName, ignoreCase = true) && it.type.equals("INCOME", ignoreCase = true) }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    categoryToEditState = catItem ?: CategoryItem(name = catName, type = "INCOME")
                                },
                                label = { Text(catName, fontSize = 11.sp) },
                                trailingIcon = {
                                    Icon(EditIcon, contentDescription = "Editar", tint = OLED_TEXT_MUTED, modifier = Modifier.size(12.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = OLED_SURFACE,
                                    labelColor = OLED_TEXT_PRIMARY
                                ),
                                border = BorderStroke(1.dp, OLED_BORDER)
                            )
                        }
                    }
                }
            }

            // Notificaciones Bancarias (Android only)
            if (!isDesktopPlatform()) {
                OledCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Captura Automática de Notificaciones",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY
                        )

                        val isListenerEnabled = isNotificationListenerEnabled()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isListenerEnabled) {
                                Icon(CheckIcon, contentDescription = null, tint = OLED_GREEN, modifier = Modifier.size(16.dp))
                                Text("Estado: Activo", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_GREEN)
                            } else {
                                Icon(
                                    imageVector = WarningIcon,
                                    contentDescription = null,
                                    tint = OLED_AMBER,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("Estado: Desactivado", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = OLED_AMBER)
                            }
                        }

                        Text(
                            text = "Escucha notificaciones de compras/pagos en Bancolombia, Nequi, Nu, Lulo, Daviplata y Google Wallet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OLED_TEXT_MUTED
                        )

                        Button(
                            onClick = { openNotificationListenerSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = OLED_SURFACE, contentColor = OLED_TEXT_PRIMARY),
                            border = BorderStroke(1.dp, OLED_BORDER)
                        ) {
                            Text("Abrir Ajustes de Notificaciones", fontSize = 12.sp)
                        }
                    }
                }
            }

            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cuenta de Supabase",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )

                    Text(
                        text = "Tu sesión es permanente hasta que decidas cerrarla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )

                    Button(
                        onClick = { scope.launch { Backend.signOut() } },
                        colors = ButtonDefaults.buttonColors(containerColor = OLED_RED, contentColor = OLED_TEXT_PRIMARY)
                    ) {
                        Text("Cerrar Sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }

            OledCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "FinHelper v${AppBuildInfo.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OLED_TEXT_PRIMARY
                    )
                    Text(
                        text = "Gestión financiera multiplataforma con sincronización en tiempo real.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OLED_TEXT_MUTED
                    )
                }
            }
        }
    }

    if (showAddAccountDialog || accountToEditState != null) {
        AccountFormDialog(
            accountToEdit = accountToEditState,
            onDismiss = {
                showAddAccountDialog = false
                accountToEditState = null
            },
            onSave = { acc ->
                if (accountToEditState != null) {
                    onUpdateAccount(acc)
                } else {
                    onAddAccount(
                        acc.name,
                        acc.type,
                        acc.creditLimit,
                        acc.initialBalance,
                        acc.balanceStartDate
                    )
                }
                showAddAccountDialog = false
                accountToEditState = null
            }
        )
    }
<<<<<<< Updated upstream
=======

    if (showAddCategoryDialog || categoryToEditState != null) {
        CategoryFormDialog(
            categoryToEdit = categoryToEditState,
            onDismiss = {
                showAddCategoryDialog = false
                categoryToEditState = null
            },
            onSave = { newName, type ->
                val editing = categoryToEditState
                if (editing != null && editing.id != null) {
                    onUpdateCategory(editing.id, newName, type)
                } else {
                    onAddCategory(newName, type)
                }
                showAddCategoryDialog = false
                categoryToEditState = null
            },
            onDelete = { catId ->
                onDeleteCategory(catId)
                showAddCategoryDialog = false
                categoryToEditState = null
            }
        )
    }

    if (showFolderPickerDialog) {
        DriveFolderPickerDialog(
            initialFolderId = driveFolderId,
            initialFolderName = driveFolderName,
            onDismiss = { showFolderPickerDialog = false },
            onFolderSelected = { id, name ->
                driveFolderId = id
                driveFolderName = name
                savePreference("drive_folder_id", id)
                savePreference("drive_folder_name", name)
                showFolderPickerDialog = false
            },
            onRequestConsent = { ex ->
                pendingExportLambda = { showFolderPickerDialog = true }
                val launched = handleConsentLaunch(ex)
                if (!launched) {
                    exportMessage = "Error: Se requiere autorización de Google Drive"
                }
            }
        )
    }
>>>>>>> Stashed changes
}

@Composable
fun AjustesSection(
    userEmail: String,
    customDisplayName: String,
    activeAccounts: List<String>,
    accountItems: List<AccountItem> = emptyList(),
    principalAccount: String,
    monthTransactions: List<Transaction> = emptyList(),
    selectedYear: Int = 2026,
    selectedMonth: Int = 7,
    accountStates: List<AccountDetailState> = emptyList(),
    allCdts: List<CdtItem> = emptyList(),
    allTransactions: List<Transaction> = monthTransactions,
    includeCreditInAvailableBalance: Boolean = AppPreferences.getIncludeCreditInAvailableBalance(),
    onToggleIncludeCreditInAvailableBalance: (Boolean) -> Unit = { AppPreferences.setIncludeCreditInAvailableBalance(it) },
    categoriesList: List<CategoryItem> = emptyList(),
    onAddCategory: (name: String, type: String) -> Unit = { _, _ -> },
    onUpdateCategory: (id: Long, newName: String, type: String) -> Unit = { _, _, _ -> },
    onDeleteCategory: (id: Long) -> Unit = {},
    onUpdateDisplayName: (String) -> Unit,
    onAddAccount: (name: String, type: String, creditLimit: Double, initialBalance: Double, balanceStartDate: String) -> Unit,
    onUpdateAccount: (AccountItem) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSetPrincipalAccount: (String) -> Unit
) {
    AjustesSectionDesktop(
        userEmail = userEmail,
        customDisplayName = customDisplayName,
        activeAccounts = activeAccounts,
        accountItems = accountItems,
        principalAccount = principalAccount,
        monthTransactions = monthTransactions,
        selectedYear = selectedYear,
        selectedMonth = selectedMonth,
        accountStates = accountStates,
        allCdts = allCdts,
        allTransactions = allTransactions,
        includeCreditInAvailableBalance = includeCreditInAvailableBalance,
        onToggleIncludeCreditInAvailableBalance = onToggleIncludeCreditInAvailableBalance,
        categoriesList = categoriesList,
        onAddCategory = onAddCategory,
        onUpdateCategory = onUpdateCategory,
        onDeleteCategory = onDeleteCategory,
        onUpdateDisplayName = onUpdateDisplayName,
        onAddAccount = onAddAccount,
        onUpdateAccount = onUpdateAccount,
        onDeleteAccount = onDeleteAccount,
        onSetPrincipalAccount = onSetPrincipalAccount
    )
}
