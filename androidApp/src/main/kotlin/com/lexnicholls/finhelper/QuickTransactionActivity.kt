package com.lexnicholls.finhelper

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.util.*
import kotlinx.coroutines.launch

class QuickTransactionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        initPlatformContext(this)

        val type = intent.getStringExtra("EXTRA_TYPE") ?: "EXPENSE"

        setContent {
            MaterialTheme(colorScheme = OledColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = OLED_BG.copy(alpha = 0.85f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QuickTransactionDialogContent(
                            type = type,
                            onClose = { finish() },
                            onOpenMain = {
                                startActivity(Intent(this@QuickTransactionActivity, MainActivity::class.java))
                                finish()
                            },
                            onSaved = {
                                Toast.makeText(this@QuickTransactionActivity, "Movimiento guardado", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickTransactionDialogContent(
    type: String,
    onClose: () -> Unit,
    onOpenMain: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isIncome = type == "INCOME"

    val userEmail = Backend.currentUserEmail()
    val isLoggedIn = userEmail != null

    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val cachedAccountsStr = remember { getPreference("quicktile_accounts", "") }
    val cachedCategoriesStr = remember { getPreference("quicktile_categories", "") }

    val initialAccounts = remember(cachedAccountsStr) {
        if (cachedAccountsStr.isNotBlank()) {
            cachedAccountsStr.split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
        } else {
            emptyList()
        }
    }

    val initialCategories = remember(cachedCategoriesStr) {
        if (cachedCategoriesStr.isNotBlank()) {
            cachedCategoriesStr.split("|")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapNotNull {
                    val parts = it.split(":")
                    if (parts.size == 2) CategoryItem(name = parts[0].trim(), type = parts[1].trim())
                    else if (parts.isNotEmpty()) CategoryItem(name = parts[0].trim(), type = "EXPENSE")
                    else null
                }
                .distinctBy { it.name.lowercase() }
        } else {
            emptyList()
        }
    }

    var accountsList by remember { mutableStateOf(initialAccounts) }
    var categoryItems by remember { mutableStateOf(initialCategories) }

    val displayAccounts = remember(accountsList) {
        val list = if (accountsList.isNotEmpty()) accountsList else DEFAULT_ACCOUNTS
        list.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    }
    val categories = remember(type, categoryItems) {
        getCategoriesForType(type, categoryItems)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    var selectedAccount by remember(displayAccounts) { mutableStateOf(displayAccounts.firstOrNull() ?: "Nequi") }
    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull() ?: "Otros") }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(userEmail) {
        if (isLoggedIn) {
            scope.launch {
                val freshAccounts = Backend.getAccounts(userEmail ?: "")
                if (freshAccounts.isNotEmpty()) {
                    val accNames = freshAccounts
                        .map { it.name.trim() }
                        .filter { it.isNotBlank() }
                        .distinctBy { it.lowercase() }
                    accountsList = accNames
                    if (selectedAccount.isBlank() || !accNames.contains(selectedAccount)) {
                        selectedAccount = accNames.firstOrNull() ?: ""
                    }
                    savePreference(
                        "quicktile_accounts",
                        accNames.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.joinToString("|")
                    )
                }
                val freshCategories = Backend.getCategories()
                if (freshCategories.isNotEmpty()) {
                    val deduplicatedCategories = freshCategories
                        .distinctBy { it.name.trim().lowercase() }
                    categoryItems = deduplicatedCategories
                    val availableCats = getCategoriesForType(type, deduplicatedCategories)
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinctBy { it.lowercase() }
                    if (selectedCategory.isBlank() || !availableCats.contains(selectedCategory)) {
                        selectedCategory = availableCats.firstOrNull() ?: ""
                    }
                    val catStrings = deduplicatedCategories
                        .map { "${it.name.trim()}:${it.type.trim()}" }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinctBy { it.lowercase() }
                    savePreference(
                        "quicktile_categories",
                        catStrings.joinToString("|")
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OLED_BORDER, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = OLED_SURFACE,
        contentColor = OLED_TEXT_PRIMARY
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isIncome) "Nuevo Ingreso" else "Nuevo Gasto",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) OLED_GREEN else OLED_RED
                )

                IconButton(onClick = onClose) {
                    Text("✕", color = OLED_TEXT_MUTED, fontSize = 18.sp)
                }
            }

            if (!isLoggedIn) {
                Text(
                    text = "Inicia sesión en FinHelper primero para guardar movimientos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OLED_AMBER
                )
                Button(
                    onClick = onOpenMain,
                    colors = ButtonDefaults.buttonColors(containerColor = OLED_GREEN, contentColor = OLED_BG),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Abrir FinHelper", fontWeight = FontWeight.Bold)
                }
            } else {
                // 2. Amount ($)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monto ($)", color = OLED_TEXT_MUTED) },
                    visualTransformation = remember { ColombianCurrencyVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG,
                        unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = if (isIncome) OLED_GREEN else OLED_RED,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                // 3. Description (optional)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)", color = OLED_TEXT_MUTED) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OLED_BG,
                        unfocusedContainerColor = OLED_BG,
                        focusedBorderColor = OLED_BORDER,
                        unfocusedBorderColor = OLED_BORDER,
                        focusedTextColor = OLED_TEXT_PRIMARY,
                        unfocusedTextColor = OLED_TEXT_PRIMARY
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. Account Selector
                Text(
                    text = if (isIncome) "¿A qué cuenta entró?" else "¿De qué cuenta salió?",
                    style = MaterialTheme.typography.labelMedium,
                    color = OLED_TEXT_MUTED
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(displayAccounts) { acc ->
                        FilterChip(
                            selected = selectedAccount == acc,
                            onClick = { selectedAccount = acc },
                            label = { Text(acc, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OLED_BG,
                                selectedLabelColor = OLED_GREEN,
                                containerColor = OLED_SURFACE,
                                labelColor = OLED_TEXT_MUTED
                            )
                        )
                    }
                }

                // 5. Category Selector
                Text(
                    text = "Categoría:",
                    style = MaterialTheme.typography.labelMedium,
                    color = OLED_TEXT_MUTED
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OLED_BG,
                                selectedLabelColor = if (isIncome) OLED_GREEN else OLED_RED,
                                containerColor = OLED_SURFACE,
                                labelColor = OLED_TEXT_MUTED
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 6. Save Button
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            val finalDescription = description.ifBlank { selectedCategory }
                            scope.launch {
                                try {
                                    Backend.addTransaction(
                                        Transaction(
                                            description = finalDescription,
                                            amount = amt,
                                            category = selectedCategory,
                                            type = type,
                                            account = selectedAccount,
                                            date = todayDateString()
                                        )
                                    )
                                    onSaved()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    },
                    enabled = amountText.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isIncome) OLED_GREEN else OLED_RED,
                        contentColor = OLED_BG
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Movimiento", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
