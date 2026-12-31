package com.lexnicholls.finhelper.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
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
import com.lexnicholls.finhelper.AppPreferences
import com.lexnicholls.finhelper.CdtItem
import com.lexnicholls.finhelper.HomeIcon
import com.lexnicholls.finhelper.isDesktopPlatform
import kotlin.coroutines.cancellation.CancellationException
import com.lexnicholls.finhelper.PersonalDebt
import com.lexnicholls.finhelper.ScheduledPayment
import com.lexnicholls.finhelper.SettingsIcon
import com.lexnicholls.finhelper.Transaction
import com.lexnicholls.finhelper.WalletIcon
import com.lexnicholls.finhelper.domain.AccountDetailState
import com.lexnicholls.finhelper.domain.calculateAccountDetails
import com.lexnicholls.finhelper.domain.calculateFinancialSummary
import com.lexnicholls.finhelper.domain.getAccountItemForName
import com.lexnicholls.finhelper.domain.isCredit
import com.lexnicholls.finhelper.getPreference
import com.lexnicholls.finhelper.savePreference
import com.lexnicholls.finhelper.theme.*
import com.lexnicholls.finhelper.todayDateString
import com.lexnicholls.finhelper.ui.components.CdtFormDialog
import com.lexnicholls.finhelper.ui.components.PersonalDebtSidePanelForm
import com.lexnicholls.finhelper.ui.components.RedeemCdtDialog
import com.lexnicholls.finhelper.ui.components.ScheduledPaymentFormDialog
import com.lexnicholls.finhelper.ui.components.ScheduledPaymentSidePanelForm
import com.lexnicholls.finhelper.ui.components.TransactionFormDialog
import com.lexnicholls.finhelper.ui.screens.*
import com.lexnicholls.finhelper.util.*
import io.github.jan.supabase.annotations.SupabaseExperimental
import kotlinx.coroutines.launch

sealed interface DesktopDrawerState {
    data object None : DesktopDrawerState
    data class TransactionForm(val transactionToEdit: Transaction? = null, val lockedAccountName: String? = null) : DesktopDrawerState
    data class ScheduledPaymentForm(val paymentToEdit: ScheduledPayment? = null) : DesktopDrawerState
    data class DebtForm(val debtToEdit: PersonalDebt? = null) : DesktopDrawerState
    data class CreditCardPaymentForm(val creditAccount: AccountItem, val usedCredit: Double = 0.0) : DesktopDrawerState
}

@Composable
fun DesktopSideDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    onDismiss()
                }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }),
        exit = slideOutHorizontally(targetOffsetX = { it }),
        modifier = Modifier.fillMaxHeight()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                modifier = Modifier
                    .width(420.dp)
                    .fillMaxHeight()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { /* Consumes click propagation */ },
                color = Color(0xFF141518),
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, OLED_BORDER)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@OptIn(SupabaseExperimental::class)
@Composable
fun MainScreen(userEmail: String) {
    val scope = rememberCoroutineScope()
    var selectedSection by rememberSaveable { mutableStateOf("Inicio") }
    var selectedAccountNameForDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var accountItems by remember { mutableStateOf<List<AccountItem>>(emptyList()) }

    val selectedAccountForDetail = remember(selectedAccountNameForDetail, accountItems, userEmail) {
        selectedAccountNameForDetail?.let { accName ->
            getAccountItemForName(accName, accountItems, userEmail)
        }
    }

    BackHandler(enabled = selectedAccountForDetail != null) {
        selectedAccountNameForDetail = null
    }

    // Persistent preferences & Supabase state
    val includeCreditInAvailableBalance by AppPreferences.includeCreditInAvailableBalance.collectAsState()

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

    val snackbarHostState = remember { SnackbarHostState() }

    var drawerState by remember { mutableStateOf<DesktopDrawerState>(DesktopDrawerState.None) }
    var showAddTxDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTxForEdit by remember { mutableStateOf<Transaction?>(null) }
    var showAddScheduledPaymentDialog by rememberSaveable { mutableStateOf(false) }
    var selectedPaymentForEdit by remember { mutableStateOf<ScheduledPayment?>(null) }

    var showAddCdtDialog by rememberSaveable { mutableStateOf(false) }
    var selectedCdtForRedeem by remember { mutableStateOf<CdtItem?>(null) }

    val searchFocusRequester = remember { FocusRequester() }
    val amountFocusRequester = remember { FocusRequester() }

    val allTransactions by Backend.transactions.collectAsState()
    val scheduledPayments by Backend.scheduledPayments.collectAsState()
    val allPockets by Backend.pockets.collectAsState()
    val allCdts by Backend.cdts.collectAsState()
    val allCategories by Backend.categories.collectAsState()

    val (initialYear, initialMonth) = remember {
        parseYearMonth(todayDateString()) ?: Pair(2026, 3)
    }
    var selectedYear by rememberSaveable { mutableStateOf(initialYear) }
    var selectedMonth by rememberSaveable { mutableStateOf(initialMonth) }

    fun refreshFromSupabase() {
        if (userEmail.isBlank()) return
        Backend.refreshAllDataAsync()
        scope.launch {
            try {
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
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    println("Error loading local preferences in refreshFromSupabase: ${e.message}")
                }
            }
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

    val financialSummary = remember(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance) {
        calculateFinancialSummary(accountDetailStates, allCdts, monthTransactions, includeCreditInAvailableBalance)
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
                    if (drawerState != DesktopDrawerState.None && keyEvent.key == Key.Escape) {
                        drawerState = DesktopDrawerState.None
                        true
                    } else if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.N) {
                        drawerState = DesktopDrawerState.TransactionForm()
                        true
                    } else if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.F) {
                        selectedSection = "Finanzas"
                        try { searchFocusRequester.requestFocus() } catch (_: Exception) {}
                        true
                    } else false
                } else false
            }
    ) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    DesktopSidebar(
                        selectedSection = selectedSection,
                        userEmail = userEmail,
                        customDisplayName = customDisplayName,
                        onSelectSection = {
                            selectedAccountNameForDetail = null
                            selectedSection = it
                        },
                        onNewMovementClick = {
                            drawerState = DesktopDrawerState.TransactionForm()
                        },
                        onNewScheduledPaymentClick = {
                            drawerState = DesktopDrawerState.ScheduledPaymentForm()
                        },
                        onNewDebtClick = {
                            drawerState = DesktopDrawerState.DebtForm()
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
                                    val accDetail = selectedAccountForDetail
                                    val currentDetailState = accountDetailStates.firstOrNull {
                                        it.account.name.trim().equals(accDetail.name.trim(), ignoreCase = true)
                                    } ?: calculateAccountDetails(accDetail, allTransactions, selectedYear, selectedMonth)

                                    AccountDetailScreen(
                                        accountState = currentDetailState,
                                        allTransactions = allTransactions,
                                        monthTransactions = monthTransactions,
                                        selectedYear = selectedYear,
                                        selectedMonth = selectedMonth,
                                        customDisplayName = customDisplayName,
                                        onBack = { selectedAccountNameForDetail = null },
                                        onPrevMonth = { handlePrevMonth() },
                                        onNextMonth = { handleNextMonth() },
                                        onEditTx = { tx ->
                                            drawerState = DesktopDrawerState.TransactionForm(transactionToEdit = tx)
                                        },
                                        onAddTxForAccount = { accName ->
                                            drawerState = DesktopDrawerState.TransactionForm(lockedAccountName = accName)
                                        },
                                        onAbonoClick = { creditAccount, usedCredit ->
                                            drawerState = DesktopDrawerState.CreditCardPaymentForm(creditAccount = creditAccount, usedCredit = usedCredit)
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
                                                    accountName = accDetail.name,
                                                    pocket = pocket,
                                                    amount = amount,
                                                    toPocket = toPocket
                                                )
                                            }
                                        },
                                        allCdts = allCdts,
                                        onAddCdt = { cdt, deduct ->
                                            scope.launch {
                                                try {
                                                    Backend.addCdt(cdt, deduct)
                                                } catch (e: Exception) {
                                                    snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al crear el CDT"))
                                                }
                                            }
                                        },
                                        onRedeemCdt = { cdt, finalAmt ->
                                            scope.launch {
                                                try {
                                                    Backend.redeemCdt(cdt, finalAmt)
                                                } catch (e: Exception) {
                                                    snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al redimir el CDT"))
                                                }
                                            }
                                        },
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
                                            drawerState = DesktopDrawerState.TransactionForm()
                                        },
                                        onNavigateToFinanzas = { selectedSection = "Finanzas" },
                                        onSelectAccount = { accItem -> selectedAccountNameForDetail = accItem.name },
                                        allCdts = allCdts,
                                        onRedeemCdt = { cdt -> selectedCdtForRedeem = cdt },
                                        onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } },
                                        onOpenAddCdt = { showAddCdtDialog = true },
                                        includeCreditInAvailableBalance = includeCreditInAvailableBalance,
                                        onEditTx = { tx ->
                                            drawerState = DesktopDrawerState.TransactionForm(transactionToEdit = tx)
                                        }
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
                                accountDetailStates = accountDetailStates,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                selectedTxForEdit = selectedTxForEdit,
                                onSelectTxForEdit = { tx ->
                                    if (tx != null) {
                                        drawerState = DesktopDrawerState.TransactionForm(transactionToEdit = tx)
                                    }
                                },
                                onNewScheduledPaymentClick = {
                                    drawerState = DesktopDrawerState.ScheduledPaymentForm()
                                },
                                onEditScheduledPayment = { payment ->
                                    drawerState = DesktopDrawerState.ScheduledPaymentForm(paymentToEdit = payment)
                                },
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
                                includeCreditInAvailableBalance = includeCreditInAvailableBalance,
                                onToggleIncludeCreditInAvailableBalance = { AppPreferences.setIncludeCreditInAvailableBalance(it) },
                                categoriesList = allCategories,
                                onAddCategory = { name, type -> scope.launch { Backend.addCategory(name, type) } },
                                onUpdateCategory = { id, newName, type -> scope.launch { Backend.updateCategory(id, newName, type) } },
                                onDeleteCategory = { id -> scope.launch { Backend.deleteCategory(id) } },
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

                DesktopSideDrawer(
                    visible = drawerState != DesktopDrawerState.None,
                    onDismiss = { drawerState = DesktopDrawerState.None }
                ) {
                    when (val state = drawerState) {
                        is DesktopDrawerState.TransactionForm -> {
                            TransactionSidePanelForm(
                                transactionToEdit = state.transactionToEdit,
                                activeAccounts = activeAccounts,
                                principalAccount = principalAccount,
                                amountFocusRequester = amountFocusRequester,
                                onCancelEdit = { drawerState = DesktopDrawerState.None },
                                onSave = { tx ->
                                    scope.launch {
                                        try {
                                            if (tx.id != null) Backend.updateTransaction(tx)
                                            else Backend.addTransaction(tx)
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al guardar el movimiento"))
                                        }
                                    }
                                    drawerState = DesktopDrawerState.None
                                },
                                onDelete = { txToDelete ->
                                    scope.launch { txToDelete.id?.let { Backend.deleteTransaction(it) } }
                                    drawerState = DesktopDrawerState.None
                                }
                            )
                        }
                        is DesktopDrawerState.ScheduledPaymentForm -> {
                            ScheduledPaymentSidePanelForm(
                                paymentToEdit = state.paymentToEdit,
                                activeAccounts = activeAccounts,
                                principalAccount = principalAccount,
                                onCancel = { drawerState = DesktopDrawerState.None },
                                onSave = { payment ->
                                    scope.launch {
                                        try {
                                            if (payment.id != null) Backend.updateScheduledPayment(payment)
                                            else Backend.addScheduledPayment(payment)
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al guardar el pago programado"))
                                        }
                                    }
                                    drawerState = DesktopDrawerState.None
                                },
                                onDelete = { paymentToDelete ->
                                    scope.launch { paymentToDelete.id?.let { Backend.deleteScheduledPayment(it) } }
                                    drawerState = DesktopDrawerState.None
                                }
                            )
                        }
                        is DesktopDrawerState.DebtForm -> {
                            PersonalDebtSidePanelForm(
                                debtToEdit = state.debtToEdit,
                                onCancel = { drawerState = DesktopDrawerState.None },
                                onSave = { debt ->
                                    scope.launch {
                                        try {
                                            if (debt.id != null) Backend.updatePersonalDebt(debt)
                                            else Backend.addPersonalDebt(debt)
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al guardar la deuda"))
                                        }
                                    }
                                    drawerState = DesktopDrawerState.None
                                },
                                onDelete = { debtToDelete ->
                                    scope.launch { debtToDelete.id?.let { Backend.deletePersonalDebt(it) } }
                                    drawerState = DesktopDrawerState.None
                                }
                            )
                        }
                        is DesktopDrawerState.CreditCardPaymentForm -> {
                            val debitAccountNames = remember(activeAccounts, accountItems) {
                                val debitList = accountItems.filter { !it.isCredit }.map { it.name }
                                if (debitList.isEmpty()) listOf("Lulo", "Nequi", "Efectivo") else debitList
                            }

                            CreditCardAbonoSidePanelForm(
                                creditAccountName = state.creditAccount.name,
                                usedCredit = state.usedCredit,
                                debitAccounts = debitAccountNames,
                                onCancel = { drawerState = DesktopDrawerState.None },
                                onSaveAbono = { fromAccount, amount, date ->
                                    val abonoTx = Transaction(
                                        description = "Abono a ${state.creditAccount.name}",
                                        amount = amount,
                                        category = "Pago Tarjeta",
                                        type = "TRANSFER",
                                        account = fromAccount,
                                        destinationAccount = state.creditAccount.name,
                                        date = date
                                    )
                                    scope.launch {
                                        try {
                                            Backend.addTransaction(abonoTx)
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al guardar el abono"))
                                        }
                                    }
                                    drawerState = DesktopDrawerState.None
                                }
                            )
                        }
                        DesktopDrawerState.None -> {}
                    }
                }
            }
        } else {
            // Mobile Layout
            Scaffold(
                containerColor = OLED_BG,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = OLED_NAV_BG,
                        contentColor = OLED_TEXT_PRIMARY,
                        modifier = Modifier.border(width = 1.dp, color = OLED_BORDER)
                    ) {
                        NavigationBarItem(
                            selected = selectedSection == "Inicio",
                            onClick = {
                                selectedAccountNameForDetail = null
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
                                selectedAccountNameForDetail = null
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
                                selectedAccountNameForDetail = null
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
                                selectedAccountNameForDetail = null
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
                        val accDetail = selectedAccountForDetail!!
                        val currentDetailState = accountDetailStates.firstOrNull {
                            it.account.name.trim().equals(accDetail.name.trim(), ignoreCase = true)
                        } ?: calculateAccountDetails(accDetail, allTransactions, selectedYear, selectedMonth)

                        AccountDetailScreen(
                            accountState = currentDetailState,
                            allTransactions = allTransactions,
                            monthTransactions = monthTransactions,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            customDisplayName = customDisplayName,
                            onBack = { selectedAccountNameForDetail = null },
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
                                        accountName = accDetail.name,
                                        pocket = pocket,
                                        amount = amount,
                                        toPocket = toPocket
                                    )
                                }
                            },
                            allCdts = allCdts,
                            onAddCdt = { cdt, deduct ->
                                scope.launch {
                                    try {
                                        Backend.addCdt(cdt, deduct)
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al crear el CDT"))
                                    }
                                }
                            },
                            onRedeemCdt = { cdt, finalAmt ->
                                scope.launch {
                                    try {
                                        Backend.redeemCdt(cdt, finalAmt)
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al redimir el CDT"))
                                    }
                                }
                            },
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
                                onSelectAccount = { accItem -> selectedAccountNameForDetail = accItem.name },
                                allCdts = allCdts,
                                onRedeemCdt = { cdt -> selectedCdtForRedeem = cdt },
                                onDeleteCdt = { cdtId -> scope.launch { Backend.deleteCdt(cdtId) } },
                                onOpenAddCdt = { showAddCdtDialog = true },
                                includeCreditInAvailableBalance = includeCreditInAvailableBalance,
                                onEditTx = { tx -> selectedTxForEdit = tx }
                            )
                            "Finanzas" -> FinanzasSectionMobile(
                                customDisplayName = customDisplayName,
                                activeAccounts = activeAccounts,
                                principalAccount = principalAccount,
                                allTransactions = allTransactions,
                                monthTransactions = monthTransactions,
                                scheduledPayments = scheduledPayments,
                                accountDetailStates = accountDetailStates,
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
                                includeCreditInAvailableBalance = includeCreditInAvailableBalance,
                                onToggleIncludeCreditInAvailableBalance = { AppPreferences.setIncludeCreditInAvailableBalance(it) },
                                categoriesList = allCategories,
                                onAddCategory = { name, type -> scope.launch { Backend.addCategory(name, type) } },
                                onUpdateCategory = { id, newName, type -> scope.launch { Backend.updateCategory(id, newName, type) } },
                                onDeleteCategory = { id -> scope.launch { Backend.deleteCategory(id) } },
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
                scope.launch {
                    try {
                        Backend.addTransaction(tx)
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al guardar el movimiento"))
                    }
                }
                showAddTxDialog = false
            }
        )
    }

    if (selectedTxForEdit != null) {
        TransactionFormDialog(
            transactionToEdit = selectedTxForEdit,
            activeAccounts = activeAccounts,
            principalAccount = principalAccount,
            onDismiss = { selectedTxForEdit = null },
            onSave = { tx ->
                scope.launch {
                    try {
                        Backend.updateTransaction(tx)
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al actualizar la transacción"))
                    }
                }
                selectedTxForEdit = null
            },
            onDelete = { txToDelete ->
                scope.launch {
                    txToDelete.id?.let { Backend.deleteTransaction(it) }
                }
                selectedTxForEdit = null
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
                scope.launch {
                    try {
                        Backend.addCdt(cdt, deduct)
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al crear el CDT"))
                    }
                }
                showAddCdtDialog = false
            }
        )
    }

    selectedCdtForRedeem?.let { cdtToRedeem ->
        RedeemCdtDialog(
            cdt = cdtToRedeem,
            onDismiss = { selectedCdtForRedeem = null },
            onConfirmRedeem = { finalAmt ->
                selectedCdtForRedeem = null
                scope.launch {
                    try {
                        Backend.redeemCdt(cdtToRedeem, finalAmt)
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(e.toCleanErrorMessage("Error al redimir el CDT"))
                    }
                }
            }
        )
    }
}
