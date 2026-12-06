package com.lexnicholls.finhelper.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexnicholls.finhelper.AccountItem
import com.lexnicholls.finhelper.AccountPocket
import com.lexnicholls.finhelper.BackHandler
import com.lexnicholls.finhelper.Backend
import com.lexnicholls.finhelper.CalendarIcon
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.HomeIcon
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.SettingsIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.WalletIcon
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.calculateAccountDetails
import com.lexnicholls.finhelper.domain.calculateFinancialSummary
import com.lexnicholls.finhelper.domain.getAccountItemForName
import com.lexnicholls.finhelper.getPreference
import com.lexnicholls.finhelper.savePreference
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.ui.components.CdtFormDialog
import com.lexnicholls.finhelper.ui.components.RedeemCdtDialog
import com.lexnicholls.finhelper.ui.components.ScheduledPaymentFormDialog
import com.lexnicholls.finhelper.ui.components.TransactionFormDialog
import com.lexnicholls.finhelper.ui.screens.*
import com.lexnicholls.finhelper.util.*
import io.github.jan.supabase.annotations.SupabaseExperimental
import kotlinx.coroutines.launch

@OptIn(SupabaseExperimental::class)
@Composable
fun MainScreen(userEmail: String) {
    val scope = rememberCoroutineScope()
    var selectedSection by remember { mutableStateOf("Inicio") }
    var selectedAccountForDetail by remember { mutableStateOf<AccountItem?>(null) }

    BackHandler(enabled = selectedAccountForDetail != null) {
        selectedAccountForDetail = null
    }

    var accountItems by remember { mutableStateOf<List<AccountItem>>(emptyList()) }

    // Persistent preferences & Supabase state
    var customDisplayName by remember {
        mutableStateOf(getPreference("custom_display_name", ""))
    }
    var activeAccounts by remember {
        mutableStateOf(
            getPreference("active_accounts", "").let { stored ->
                if (stored.isBlank()) DEFAULT_ACCOUNTS
                else stored.split("|").filter { it.isNotBlank() }
            }
        )
    }
    var principalAccount by remember {
        mutableStateOf(getPreference("principal_account", "Nequi"))
    }

    var showAddTxDialog by remember { mutableStateOf(false) }
    var selectedTxForEdit by remember { mutableStateOf<Transaction?>(null) }
    var showAddScheduledPaymentDialog by remember { mutableStateOf(false) }
    var selectedPaymentForEdit by remember { mutableStateOf<ScheduledPayment?>(null) }

    var showAddCdtDialog by remember { mutableStateOf(false) }
    var selectedCdtForRedeem by remember { mutableStateOf<CdtItem?>(null) }

    val searchFocusRequester = remember { FocusRequester() }
    val amountFocusRequester = remember { FocusRequester() }

    val allTransactions by Backend.transactions.collectAsState()
    val scheduledPayments by Backend.scheduledPayments.collectAsState()
    val allPockets by Backend.pockets.collectAsState()
    val allCdts by Backend.cdts.collectAsState()

    val (initialYear, initialMonth) = remember {
        parseYearMonth(todayDateString()) ?: Pair(2026, 3)
    }
    var selectedYear by remember { mutableStateOf(initialYear) }
    var selectedMonth by remember { mutableStateOf(initialMonth) }

    fun refreshFromSupabase() {
        if (userEmail.isBlank()) return
        scope.launch {
            Backend.refreshAllData()

            val profile = Backend.getUserProfile(userEmail)
            if (profile != null && profile.displayName.isNotBlank()) {
                customDisplayName = profile.displayName
                savePreference("custom_display_name", profile.displayName)
            }

            val loadedAccounts = Backend.getAccounts(userEmail)
            accountItems = loadedAccounts

            val userAccountNames = loadedAccounts.map { it.name }
            val historicalAccountNames = allTransactions.map { it.account.trim() }.filter { it.isNotBlank() }.distinct()
            val combined = (userAccountNames + historicalAccountNames).distinct()

            if (combined.isNotEmpty()) {
                activeAccounts = combined
                savePreference("active_accounts", combined.joinToString("|"))
            }

            val primaryName = loadedAccounts.firstOrNull { it.isPrimary }?.name
                ?: loadedAccounts.firstOrNull()?.name
                ?: "Nequi"
            principalAccount = primaryName
            savePreference("principal_account", primaryName)
        }
    }

    LaunchedEffect(userEmail, allTransactions) {
        refreshFromSupabase()
    }

    val monthTransactions = remember(allTransactions, selectedYear, selectedMonth) {
        allTransactions.filter { tx ->
            val ym = parseYearMonth(tx.date)
            if (ym != null) ym.first == selectedYear && ym.second == selectedMonth
            else true
        }
    }

    val accountDetailStates = remember(allTransactions, activeAccounts, accountItems, allPockets, selectedYear, selectedMonth, userEmail) {
        activeAccounts.map { accName ->
            val item = getAccountItemForName(accName, accountItems, userEmail)
            val pocketsForAcc = allPockets.filter { p ->
                (item.id != null && item.id != 0L && p.accountId == item.id) ||
                (p.accountName.isNotBlank() && p.accountName.trim().equals(item.name.trim(), ignoreCase = true))
            }
            calculateAccountDetails(item, allTransactions, selectedYear, selectedMonth, pocketsForAcc)
        }
    }

    val financialSummary = remember(accountDetailStates, allCdts, monthTransactions) {
        calculateFinancialSummary(accountDetailStates, allCdts, monthTransactions)
    }

    val totalExpenses = financialSummary.monthlyExpenses
    val totalIncome = financialSummary.monthlyIncome
    val netBalance = financialSummary.totalNetWorth

    fun handlePrevMonth() {
        if (selectedMonth == 1) {
            selectedMonth = 12
            selectedYear--
        } else {
            selectedMonth--
        }
    }

    fun handleNextMonth() {
        if (selectedMonth == 12) {
            selectedMonth = 1
            selectedYear++
        } else {
            selectedMonth++
        }
    }

    fun copyFixedFromPreviousMonth() {
        val (prevYear, prevMonth) = if (selectedMonth == 1) Pair(selectedYear - 1, 12) else Pair(selectedYear, selectedMonth - 1)
        val prevTransactions = allTransactions.filter { tx ->
            val ym = parseYearMonth(tx.date)
            ym != null && ym.first == prevYear && ym.second == prevMonth &&
                    tx.type == "EXPENSE" && tx.category in FIXED_CATEGORIES
        }

        val targetDate = "$selectedYear-${selectedMonth.toString().padStart(2, '0')}-01"
        scope.launch {
            prevTransactions.forEach { tx ->
                Backend.addTransaction(
                    tx.copy(id = null, date = targetDate)
                )
            }
        }
    }

    fun updateCustomDisplayName(newName: String) {
        customDisplayName = newName
        savePreference("custom_display_name", newName)
        scope.launch {
            Backend.upsertUserProfile(userEmail, newName)
            refreshFromSupabase()
        }
    }

    fun handleAddAccount(
        name: String,
        type: String = "DEBIT",
        creditLimit: Double = 0.0,
        initialBalance: Double = 0.0,
        balanceStartDate: String = ""
    ) {
        scope.launch {
            Backend.addAccount(userEmail, name, type, creditLimit, initialBalance, balanceStartDate)
            refreshFromSupabase()
        }
    }

    fun handleUpdateAccount(acc: AccountItem) {
        scope.launch {
            Backend.updateAccount(acc)
            refreshFromSupabase()
        }
    }

    fun handleDeleteAccount(accToDelete: String) {
        val item = accountItems.firstOrNull { it.name.equals(accToDelete, ignoreCase = true) }
        scope.launch {
            if (item?.id != null) {
                Backend.deleteAccount(item.id)
            }
            refreshFromSupabase()
        }
    }

    fun handleSetPrincipalAccount(newPrincipal: String) {
        val item = accountItems.firstOrNull { it.name.equals(newPrincipal, ignoreCase = true) }
        scope.launch {
            if (item?.id != null) {
                Backend.setPrimaryAccount(userEmail, item.id)
            }
            refreshFromSupabase()
        }
        principalAccount = newPrincipal
        savePreference("principal_account", newPrincipal)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OLED_BG)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.N) {
                        selectedSection = "Finanzas"
                        selectedTxForEdit = null
                        try { amountFocusRequester.requestFocus() } catch (_: Exception) {}
                        true
                    } else if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.F) {
                        selectedSection = "Finanzas"
                        try { searchFocusRequester.requestFocus() } catch (_: Exception) {}
                        true
                    } else false
                } else false
            }
    ) {
        val isDesktop = maxWidth >= 900.dp

        if (isDesktop) {
            // Desktop Layout with 210.dp Sidebar
            Row(modifier = Modifier.fillMaxSize()) {
                DesktopSidebar(
                    selectedSection = selectedSection,
                    userEmail = userEmail,
                    customDisplayName = customDisplayName,
                    onSelectSection = {
                        selectedAccountForDetail = null
                        selectedSection = it
                    },
                    onNewMovementClick = {
                        selectedAccountForDetail = null
                        selectedSection = "Finanzas"
                        selectedTxForEdit = null
                        try { amountFocusRequester.requestFocus() } catch (_: Exception) {}
                    },
                    onNewScheduledPaymentClick = {
                        showAddScheduledPaymentDialog = true
                    },
                    onSignOut = { scope.launch { Backend.signOut() } }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(20.dp)
                ) {
                    when (selectedSection) {
                        "Inicio" -> {
                            if (selectedAccountForDetail != null) {
                                val currentDetailState = accountDetailStates.firstOrNull {
                                    it.account.name.trim().equals(selectedAccountForDetail?.name?.trim(), ignoreCase = true)
                                } ?: calculateAccountDetails(selectedAccountForDetail!!, allTransactions, selectedYear, selectedMonth)

                                AccountDetailScreen(
                                    accountState = currentDetailState,
                                    allTransactions = allTransactions,
                                    monthTransactions = monthTransactions,
                                    selectedYear = selectedYear,
                                    selectedMonth = selectedMonth,
                                    customDisplayName = customDisplayName,
                                    onBack = { selectedAccountForDetail = null },
                                    onPrevMonth = { handlePrevMonth() },
                                    onNextMonth = { handleNextMonth() },
                                    onEditTx = { tx ->
                                        selectedSection = "Finanzas"
                                        selectedTxForEdit = tx
                                    },
                                    onAddTxForAccount = { _ ->
                                        showAddTxDialog = true
                                    },
                                    onAddPocket = { pocket ->
                                        scope.launch { Backend.addPocket(pocket) }
                                    },
                                    onUpdatePocket = { pocket ->
                                        scope.launch { Backend.updatePocket(pocket) }
                                    },
                                    onDeletePocket = { pocketId ->
                                        scope.launch { Backend.deletePocket(pocketId) }
                                    },
                                    onTransferPocket = { pocket, amount, toPocket ->
                                        scope.launch {
                                            Backend.transferBetweenAccountAndPocket(
                                                userEmail = userEmail,
                                                accountName = currentDetailState.account.name,
                                                pocket = pocket,
                                                amount = amount,
                                                toPocket = toPocket
                                            )
                                        }
                                    },
                                    allCdts = allCdts,
                                    onAddCdt = { cdt, deduct -> scope.launch { Backend.addCdt(cdt, deduct) } },
                                    onRedeemCdt = { cdt, finalAmt -> scope.launch { Backend.redeemCdt(cdt, finalAmt) } },
                                    onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } }
                                )
                            } else {
                                InicioSectionDesktop(
                                    userEmail = userEmail,
                                    customDisplayName = customDisplayName,
                                    activeAccounts = activeAccounts,
                                    principalAccount = principalAccount,
                                    selectedYear = selectedYear,
                                    selectedMonth = selectedMonth,
                                    balance = netBalance,
                                    totalIncome = totalIncome,
                                    totalExpenses = totalExpenses,
                                    accountDetailStates = accountDetailStates,
                                    monthTransactions = monthTransactions,
                                    allTransactions = allTransactions,
                                    scheduledPayments = scheduledPayments,
                                    onPrevMonth = { handlePrevMonth() },
                                    onNextMonth = { handleNextMonth() },
                                    onCopyFixed = { copyFixedFromPreviousMonth() },
                                    onOpenAddTx = {
                                        selectedSection = "Finanzas"
                                        selectedTxForEdit = null
                                    },
                                    onNavigateToFinanzas = { selectedSection = "Finanzas" },
                                    onSelectAccount = { accItem -> selectedAccountForDetail = accItem },
                                    allCdts = allCdts,
                                    onRedeemCdt = { cdt -> selectedCdtForRedeem = cdt },
                                    onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } },
                                    onOpenAddCdt = { showAddCdtDialog = true }
                                )
                            }
                        }
                        "Finanzas" -> FinanzasSectionDesktop(
                            customDisplayName = customDisplayName,
                            activeAccounts = activeAccounts,
                            principalAccount = principalAccount,
                            allTransactions = allTransactions,
                            monthTransactions = monthTransactions,
                            scheduledPayments = scheduledPayments,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            selectedTxForEdit = selectedTxForEdit,
                            onSelectTxForEdit = { selectedTxForEdit = it },
                            onNewScheduledPaymentClick = { showAddScheduledPaymentDialog = true },
                            onEditScheduledPayment = { selectedPaymentForEdit = it },
                            onDeleteScheduledPayment = { payment -> scope.launch { payment.id?.let { Backend.deleteScheduledPayment(it) } } },
                            searchFocusRequester = searchFocusRequester,
                            amountFocusRequester = amountFocusRequester,
                            onPrevMonth = { handlePrevMonth() },
                            onNextMonth = { handleNextMonth() }
                        )
                        "Calendario" -> CalendarioSectionDesktop(
                            monthTransactions = monthTransactions,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            onPrevMonth = { handlePrevMonth() },
                            onNextMonth = { handleNextMonth() }
                        )
                        "Ajustes" -> AjustesSectionDesktop(
                            userEmail = userEmail,
                            customDisplayName = customDisplayName,
                            activeAccounts = activeAccounts,
                            accountItems = accountItems,
                            principalAccount = principalAccount,
                            monthTransactions = monthTransactions,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            accountStates = accountDetailStates,
                            allCdts = allCdts,
                            allTransactions = allTransactions,
                            onUpdateDisplayName = { updateCustomDisplayName(it) },
                            onAddAccount = { name, type, creditLimit, initialBalance, balanceStartDate ->
                                handleAddAccount(name, type, creditLimit, initialBalance, balanceStartDate)
                            },
                            onUpdateAccount = { handleUpdateAccount(it) },
                            onDeleteAccount = { handleDeleteAccount(it) },
                            onSetPrincipalAccount = { handleSetPrincipalAccount(it) }
                        )
                    }
                }
            }
        } else {
            // Mobile Layout
            Scaffold(
                containerColor = OLED_BG,
                bottomBar = {
                    NavigationBar(
                        containerColor = OLED_NAV_BG,
                        contentColor = OLED_TEXT_PRIMARY,
                        modifier = Modifier.border(width = 1.dp, color = OLED_BORDER)
                    ) {
                        NavigationBarItem(
                            selected = selectedSection == "Inicio",
                            onClick = {
                                selectedAccountForDetail = null
                                selectedSection = "Inicio"
                            },
                            icon = { Icon(HomeIcon, contentDescription = "Inicio", tint = if (selectedSection == "Inicio") OLED_TEXT_PRIMARY else OLED_NAV_INACTIVE) },
                            label = { Text("Inicio", fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OLED_TEXT_PRIMARY,
                                selectedTextColor = OLED_TEXT_PRIMARY,
                                indicatorColor = Color(0xFF27272A),
                                unselectedIconColor = OLED_NAV_INACTIVE,
                                unselectedTextColor = OLED_NAV_INACTIVE
                            )
                        )
                        NavigationBarItem(
                            selected = selectedSection == "Finanzas",
                            onClick = {
                                selectedAccountForDetail = null
                                selectedSection = "Finanzas"
                            },
                            icon = { Icon(WalletIcon, contentDescription = "Finanzas", tint = if (selectedSection == "Finanzas") OLED_TEXT_PRIMARY else OLED_NAV_INACTIVE) },
                            label = { Text("Finanzas", fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OLED_TEXT_PRIMARY,
                                selectedTextColor = OLED_TEXT_PRIMARY,
                                indicatorColor = Color(0xFF27272A),
                                unselectedIconColor = OLED_NAV_INACTIVE,
                                unselectedTextColor = OLED_NAV_INACTIVE
                            )
                        )
                        NavigationBarItem(
                            selected = selectedSection == "Calendario",
                            onClick = {
                                selectedAccountForDetail = null
                                selectedSection = "Calendario"
                            },
                            icon = { Icon(CalendarIcon, contentDescription = "Calendario", tint = if (selectedSection == "Calendario") OLED_TEXT_PRIMARY else OLED_NAV_INACTIVE) },
                            label = { Text("Calendario", fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OLED_TEXT_PRIMARY,
                                selectedTextColor = OLED_TEXT_PRIMARY,
                                indicatorColor = Color(0xFF27272A),
                                unselectedIconColor = OLED_NAV_INACTIVE,
                                unselectedTextColor = OLED_NAV_INACTIVE
                            )
                        )
                        NavigationBarItem(
                            selected = selectedSection == "Ajustes",
                            onClick = {
                                selectedAccountForDetail = null
                                selectedSection = "Ajustes"
                            },
                            icon = { Icon(SettingsIcon, contentDescription = "Ajustes", tint = if (selectedSection == "Ajustes") OLED_TEXT_PRIMARY else OLED_NAV_INACTIVE) },
                            label = { Text("Ajustes", fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OLED_TEXT_PRIMARY,
                                selectedTextColor = OLED_TEXT_PRIMARY,
                                indicatorColor = Color(0xFF27272A),
                                unselectedIconColor = OLED_NAV_INACTIVE,
                                unselectedTextColor = OLED_NAV_INACTIVE
                            )
                        )
                    }
                }
            ) { innerPad ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = 4.dp,
                            bottom = innerPad.calculateBottomPadding(),
                            start = 12.dp,
                            end = 12.dp
                        )
                ) {
                    if (selectedAccountForDetail != null) {
                        val currentDetailState = accountDetailStates.firstOrNull {
                            it.account.name.trim().equals(selectedAccountForDetail?.name?.trim(), ignoreCase = true)
                        } ?: calculateAccountDetails(selectedAccountForDetail!!, allTransactions, selectedYear, selectedMonth)

                        AccountDetailScreen(
                            accountState = currentDetailState,
                            allTransactions = allTransactions,
                            monthTransactions = monthTransactions,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            customDisplayName = customDisplayName,
                            onBack = { selectedAccountForDetail = null },
                            onPrevMonth = { handlePrevMonth() },
                            onNextMonth = { handleNextMonth() },
                            onEditTx = { tx ->
                                selectedTxForEdit = tx
                            },
                            onAddTxForAccount = { _ ->
                                showAddTxDialog = true
                            },
                            onAddPocket = { pocket ->
                                scope.launch { Backend.addPocket(pocket) }
                            },
                            onUpdatePocket = { pocket ->
                                scope.launch { Backend.updatePocket(pocket) }
                            },
                            onDeletePocket = { pocketId ->
                                scope.launch { Backend.deletePocket(pocketId) }
                            },
                            onTransferPocket = { pocket, amount, toPocket ->
                                scope.launch {
                                    Backend.transferBetweenAccountAndPocket(
                                        userEmail = userEmail,
                                        accountName = currentDetailState.account.name,
                                        pocket = pocket,
                                        amount = amount,
                                        toPocket = toPocket
                                    )
                                }
                            },
                            allCdts = allCdts,
                            onAddCdt = { cdt, deduct -> scope.launch { Backend.addCdt(cdt, deduct) } },
                            onRedeemCdt = { cdt, finalAmt -> scope.launch { Backend.redeemCdt(cdt, finalAmt) } },
                            onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } }
                        )
                    } else {
                        when (selectedSection) {
                            "Inicio" -> InicioSectionMobile(
                                userEmail = userEmail,
                                customDisplayName = customDisplayName,
                                activeAccounts = activeAccounts,
                                principalAccount = principalAccount,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                balance = netBalance,
                                totalIncome = totalIncome,
                                totalExpenses = totalExpenses,
                                accountDetailStates = accountDetailStates,
                                monthTransactions = monthTransactions,
                                allTransactions = allTransactions,
                                scheduledPayments = scheduledPayments,
                                onPrevMonth = { handlePrevMonth() },
                                onNextMonth = { handleNextMonth() },
                                onCopyFixed = { copyFixedFromPreviousMonth() },
                                onOpenAddTx = { showAddTxDialog = true },
                                onNavigateToFinanzas = { selectedSection = "Finanzas" },
                                onSelectAccount = { accItem -> selectedAccountForDetail = accItem },
                                allCdts = allCdts,
                                onRedeemCdt = { cdt -> selectedCdtForRedeem = cdt },
                                onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } },
                                onOpenAddCdt = { showAddCdtDialog = true }
                            )
                            "Finanzas" -> FinanzasSectionMobile(
                                customDisplayName = customDisplayName,
                                activeAccounts = activeAccounts,
                                principalAccount = principalAccount,
                                allTransactions = allTransactions,
                                monthTransactions = monthTransactions,
                                scheduledPayments = scheduledPayments,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                onNewScheduledPaymentClick = { showAddScheduledPaymentDialog = true },
                                onEditScheduledPayment = { selectedPaymentForEdit = it },
                                onDeleteScheduledPayment = { payment -> scope.launch { payment.id?.let { Backend.deleteScheduledPayment(it) } } },
                                onPrevMonth = { handlePrevMonth() },
                                onNextMonth = { handleNextMonth() }
                            )
                            "Calendario" -> CalendarioSectionMobile(
                                monthTransactions = monthTransactions,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                onPrevMonth = { handlePrevMonth() },
                                onNextMonth = { handleNextMonth() }
                            )
                            "Ajustes" -> AjustesSectionDesktop(
                                userEmail = userEmail,
                                customDisplayName = customDisplayName,
                                activeAccounts = activeAccounts,
                                accountItems = accountItems,
                                principalAccount = principalAccount,
                                monthTransactions = monthTransactions,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                accountStates = accountDetailStates,
                                allCdts = allCdts,
                                allTransactions = allTransactions,
                                onUpdateDisplayName = { updateCustomDisplayName(it) },
                                onAddAccount = { name, type, creditLimit, initialBalance, balanceStartDate ->
                                    handleAddAccount(name, type, creditLimit, initialBalance, balanceStartDate)
                                },
                                onUpdateAccount = { handleUpdateAccount(it) },
                                onDeleteAccount = { handleDeleteAccount(it) },
                                onSetPrincipalAccount = { handleSetPrincipalAccount(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTxDialog) {
        TransactionFormDialog(
            transactionToEdit = null,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { showAddTxDialog = false },
            onSave = { tx ->
                scope.launch { Backend.addTransaction(tx) }
                showAddTxDialog = false
            }
        )
    }

    if (showAddScheduledPaymentDialog || selectedPaymentForEdit != null) {
        ScheduledPaymentFormDialog(
            paymentToEdit = selectedPaymentForEdit,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = {
                showAddScheduledPaymentDialog = false
                selectedPaymentForEdit = null
            },
            onSave = { payment ->
                scope.launch {
                    if (payment.id != null) {
                        Backend.updateScheduledPayment(payment)
                    } else {
                        Backend.addScheduledPayment(payment)
                    }
                }
                showAddScheduledPaymentDialog = false
                selectedPaymentForEdit = null
            },
            onDelete = { payment ->
                scope.launch {
                    payment.id?.let { Backend.deleteScheduledPayment(it) }
                }
                showAddScheduledPaymentDialog = false
                selectedPaymentForEdit = null
            }
        )
    }

    if (showAddCdtDialog) {
        CdtFormDialog(
            activeAccounts = activeAccounts,
            defaultAccount = "Lulo",
            onDismiss = { showAddCdtDialog = false },
            onSave = { cdt, deduct ->
                scope.launch { Backend.addCdt(cdt, deduct) }
                showAddCdtDialog = false
            }
        )
    }

    if (selectedCdtForRedeem != null) {
        RedeemCdtDialog(
            cdt = selectedCdtForRedeem!!,
            onDismiss = { selectedCdtForRedeem = null },
            onConfirmRedeem = { finalAmt ->
                scope.launch { Backend.redeemCdt(selectedCdtForRedeem!!, finalAmt) }
                selectedCdtForRedeem = null
            }
        )
    }
}
