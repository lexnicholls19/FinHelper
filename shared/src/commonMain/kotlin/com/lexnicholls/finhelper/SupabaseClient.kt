package com.lexnicholls.finhelper

import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.selectAsFlow
import io.github.jan.supabase.auth.FlowType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class Transaction(
    val id: Long? = null,
    val description: String = "",
    val amount: Double = 0.0,
    val category: String = "Mercado",
    val type: String = "EXPENSE", // "EXPENSE", "INCOME", or "TRANSFER"
    val account: String = "Bancolombia",
    @SerialName("destination_account")
    val destinationAccount: String? = null,
    val date: String = "",
    @SerialName("created_by")
<<<<<<< Updated upstream
    val createdBy: String? = null
)
=======
    val createdBy: String? = null,
    @SerialName("household_id")
    val householdId: String? = null,
    val installments: Int? = null
) {
    val toAccount: String? get() = destinationAccount
}
>>>>>>> Stashed changes

@Serializable
data class ScheduledPayment(
    val id: Long? = null,
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "Otros",
    val account: String = "Bancolombia",
    val type: String = "EXPENSE", // "EXPENSE" or "INCOME"
    val frequency: String = "MENSUAL", // "MENSUAL", "QUINCENAL", "UNICO"
    @SerialName("due_date")
    val dueDate: String = "",
    @SerialName("is_credit_card_bill")
    val isCreditCardBill: Boolean = false,
    @SerialName("installments_info")
    val installmentsInfo: String? = null,
    @SerialName("created_by")
<<<<<<< Updated upstream
    val createdBy: String? = null
=======
    val createdBy: String? = null,
    @SerialName("household_id")
    val householdId: String? = null,
    @SerialName("interest_rate_ea")
    val interestRateEA: Double = 0.0,
    @SerialName("minimum_monthly_payment")
    val minimumMonthlyPayment: Long = 0L,
    @SerialName("debt_category")
    val debtCategory: String = "BANK_LOAN",
    @SerialName("is_paused")
    val isPaused: Boolean = false
>>>>>>> Stashed changes
)

@Serializable
data class UserProfile(
    val email: String,
    @SerialName("display_name")
    val displayName: String
)

@Serializable
data class AccountItem(
    val id: Long? = null,
    @SerialName("owner_email")
    val ownerEmail: String,
    val name: String,
    val type: String = "DEBIT", // "DEBIT" or "CREDIT"
    @SerialName("credit_limit")
    val creditLimit: Double = 0.0,
    @SerialName("initial_balance")
    val initialBalance: Double = 0.0,
    @SerialName("balance_start_date")
    val balanceStartDate: String = "",
    @SerialName("is_primary")
    val isPrimary: Boolean = false,
    @SerialName("sort_order")
<<<<<<< Updated upstream
    val sortOrder: Int = 0
=======
    val sortOrder: Int = 0,
    @SerialName("household_id")
    val householdId: String? = null,
    @SerialName("interest_rate_ea")
    val interestRateEA: Double = 0.0,
    @SerialName("minimum_monthly_payment")
    val minimumMonthlyPayment: Long = 0L,
    @SerialName("debt_category")
    val debtCategory: String = "CREDIT_CARD",
    @SerialName("is_paused")
    val isPaused: Boolean = false
>>>>>>> Stashed changes
)

@Serializable
data class AccountPocket(
    val id: Long? = null,
    @SerialName("account_id")
    val accountId: Long = 0L,
    @SerialName("account_name")
    val accountName: String = "",
    @SerialName("owner_email")
    val ownerEmail: String = "",
    val name: String = "",
    val balance: Double = 0.0,
    @SerialName("target_amount")
    val targetAmount: Double = 0.0,
    @SerialName("color_hex")
    val colorHex: String = "#3B82F6"
)

@Serializable
data class CdtItem(
    val id: Long? = null,
    @SerialName("account_id")
    val accountId: Long? = null,
    @SerialName("account_name")
    val accountName: String = "Lulo",
    @SerialName("owner_email")
    val ownerEmail: String = "",
    val name: String = "",
    @SerialName("principal_amount")
    val principalAmount: Double = 0.0,
    @SerialName("annual_rate")
    val annualRate: Double = 0.0,
    @SerialName("term_days")
    val termDays: Int = 90,
    @SerialName("start_date")
    val startDate: String = "",
    @SerialName("end_date")
    val endDate: String = "",
    val status: String = "ACTIVE"
)

<<<<<<< Updated upstream
=======
@Serializable
data class PersonalDebt(
    val id: String? = null,
    @SerialName("household_id")
    val householdId: String? = null,
    @SerialName("person_name")
    val personName: String = "",
    val description: String? = null,
    @SerialName("total_amount")
    val totalAmount: Double = 0.0,
    @SerialName("remaining_amount")
    val remainingAmount: Double = 0.0,
    @SerialName("debt_type")
    val debtType: String = "DEBO", // "DEBO" or "ME_DEBEN"
    @SerialName("is_settled")
    val isSettled: Boolean = false,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("interest_rate_ea")
    val interestRateEA: Double = 0.0,
    @SerialName("minimum_monthly_payment")
    val minimumMonthlyPayment: Long = 0L,
    @SerialName("debt_category")
    val debtCategory: String = "PERSONAL",
    @SerialName("is_paused")
    val isPaused: Boolean = false
)

@Serializable
data class CategoryItem(
    val id: Long? = null,
    @SerialName("household_id")
    val householdId: String? = null,
    val name: String = "",
    val type: String = "EXPENSE" // "EXPENSE" or "INCOME"
)
>>>>>>> Stashed changes

object Backend {
    val client = createSupabaseClient(
        supabaseUrl = SupabaseConfig.URL,
        supabaseKey = SupabaseConfig.ANON_KEY
    ) {
        defaultSerializer = KotlinXSerializer(Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        })
        install(Auth) {
            flowType = FlowType.PKCE
            scheme = "com.lexnicholls.finhelper"
            host = "login"
        }
        install(Postgrest)
        install(Realtime)
    }

    private val backendScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    suspend fun signInWithGoogle() {
        client.auth.signInWith(Google)
    }

    suspend fun signOut() {
<<<<<<< Updated upstream
        client.auth.signOut()
=======
        try {
            client.auth.signOut()
        } catch (_: Exception) {}
        _currentHouseholdId.value = null
        _transactions.value = emptyList()
        _scheduledPayments.value = emptyList()
        _pockets.value = emptyList()
        _cdts.value = emptyList()
        _personalDebts.value = emptyList()
        _categories.value = emptyList()
>>>>>>> Stashed changes
    }

    fun currentUserEmail(): String? = client.auth.currentUserOrNull()?.email

    val sessionStatus: Flow<SessionStatus> = client.auth.sessionStatus

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _scheduledPayments = MutableStateFlow<List<ScheduledPayment>>(emptyList())
    val scheduledPayments: StateFlow<List<ScheduledPayment>> = _scheduledPayments.asStateFlow()

    private val _pockets = MutableStateFlow<List<AccountPocket>>(emptyList())
    val pockets: StateFlow<List<AccountPocket>> = _pockets.asStateFlow()

    private val _cdts = MutableStateFlow<List<CdtItem>>(emptyList())
    val cdts: StateFlow<List<CdtItem>> = _cdts.asStateFlow()

<<<<<<< Updated upstream
=======
    private val _personalDebts = MutableStateFlow<List<PersonalDebt>>(emptyList())
    val personalDebts: StateFlow<List<PersonalDebt>> = _personalDebts.asStateFlow()

    private val _accounts = MutableStateFlow<List<AccountItem>>(emptyList())
    val accounts: StateFlow<List<AccountItem>> = _accounts.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryItem>>(emptyList())
    val categories: StateFlow<List<CategoryItem>> = _categories.asStateFlow()

>>>>>>> Stashed changes
    fun getTransactionsFlow(): Flow<List<Transaction>> = transactions
    fun getScheduledPaymentsFlow(): Flow<List<ScheduledPayment>> = scheduledPayments
    fun getPocketsFlow(): Flow<List<AccountPocket>> = pockets
    fun getCdtsFlow(): Flow<List<CdtItem>> = cdts
<<<<<<< Updated upstream
=======
    fun getPersonalDebtsFlow(): Flow<List<PersonalDebt>> = personalDebts
    fun getAccountsFlow(): Flow<List<AccountItem>> = accounts
    fun getCategoriesFlow(): Flow<List<CategoryItem>> = categories
>>>>>>> Stashed changes

    private var isRefreshingTransactions = false
    private var isRefreshingScheduledPayments = false
    private var isRefreshingPockets = false
    private var isRefreshingCdts = false
<<<<<<< Updated upstream
=======
    private var isRefreshingPersonalDebts = false
    private var isRefreshingCategories = false

    suspend fun syncUserProfileAndHousehold(): UserProfile? {
        val currentUser = client.auth.currentUserOrNull() ?: return null
        val userId = currentUser.id
        val email = currentUser.email ?: return null

        val rawMetadata = currentUser.userMetadata
        val metadataName = (rawMetadata?.get("full_name") ?: rawMetadata?.get("name"))?.toString()?.takeIf { it.isNotBlank() }
        val displayName = metadataName ?: email.substringBefore('@').replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

        val profileByUserId = try {
            client.from("user_profiles")
                .select { filter { eq("user_id", userId) } }
                .decodeSingleOrNull<UserProfile>()
        } catch (_: Exception) { null }

        val profileByEmail = if (profileByUserId == null) {
            try {
                client.from("user_profiles")
                    .select { filter { eq("email", email) } }
                    .decodeSingleOrNull<UserProfile>()
            } catch (_: Exception) { null }
        } else null

        val existingProfile = profileByUserId ?: profileByEmail

        val finalProfile: UserProfile = if (existingProfile != null) {
            val preservedHouseholdId = existingProfile.householdId.takeIf { !it.isNullOrBlank() } ?: generateUuid()
            if (existingProfile.userId.isNullOrBlank() || existingProfile.userId != userId) {
                try {
                    client.from("user_profiles").update(buildJsonObject {
                        put("user_id", userId)
                        put("household_id", preservedHouseholdId)
                    }) {
                        filter { eq("email", email) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                existingProfile.copy(userId = userId, householdId = preservedHouseholdId)
            } else {
                existingProfile.copy(householdId = preservedHouseholdId)
            }
        } else {
            val newHouseholdId = generateUuid()
            val newProfile = UserProfile(
                email = email,
                displayName = displayName,
                userId = userId,
                householdId = newHouseholdId
            )
            try {
                client.from("user_profiles").insert(buildJsonObject {
                    put("email", email)
                    put("display_name", displayName)
                    put("user_id", userId)
                    put("household_id", newHouseholdId)
                })
            } catch (e: Exception) {
                e.printStackTrace()
            }
            newProfile
        }

        _currentHouseholdId.value = finalProfile.householdId
        return finalProfile
    }
>>>>>>> Stashed changes

    suspend fun refreshTransactions(force: Boolean = false) {
        if (isRefreshingTransactions && !force) return
        isRefreshingTransactions = true
        try {
            val list = getTransactions()
            _transactions.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching transactions: ${e.message}")
        } finally {
            isRefreshingTransactions = false
        }
    }

    suspend fun refreshScheduledPayments(force: Boolean = false) {
        if (isRefreshingScheduledPayments && !force) return
        isRefreshingScheduledPayments = true
        try {
<<<<<<< Updated upstream
            val list = client.from("scheduled_payments").select().decodeList<ScheduledPayment>()
=======
            val hId = currentHouseholdId()
            val userEmail = currentUserEmail() ?: ""
            val list = if (!hId.isNullOrBlank()) {
                client.from("scheduled_payments")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<ScheduledPayment>()
            } else if (userEmail.isNotBlank()) {
                client.from("scheduled_payments")
                    .select { filter { eq("created_by", userEmail) } }
                    .decodeList<ScheduledPayment>()
            } else {
                client.from("scheduled_payments")
                    .select()
                    .decodeList<ScheduledPayment>()
            }
>>>>>>> Stashed changes
            _scheduledPayments.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching scheduled payments: ${e.message}")
        } finally {
            isRefreshingScheduledPayments = false
        }
    }

    suspend fun refreshPockets(userEmail: String = currentUserEmail() ?: "", force: Boolean = false) {
        if (isRefreshingPockets && !force) return
        isRefreshingPockets = true
        try {
            val list = if (userEmail.isNotBlank()) {
                getPocketsForUser(userEmail)
            } else {
                client.from("account_pockets").select().decodeList<AccountPocket>()
            }
            _pockets.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching pockets: ${e.message}")
        } finally {
            isRefreshingPockets = false
        }
    }

    suspend fun refreshCdts(userEmail: String = currentUserEmail() ?: "", force: Boolean = false) {
        if (isRefreshingCdts && !force) return
        isRefreshingCdts = true
        try {
            val list = if (userEmail.isNotBlank()) {
                getCdtsForUser(userEmail)
            } else {
                client.from("cdts").select().decodeList<CdtItem>()
            }
            _cdts.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching CDTs: ${e.message}")
        } finally {
            isRefreshingCdts = false
        }
    }

<<<<<<< Updated upstream
    suspend fun refreshAllData() {
=======
    suspend fun refreshPersonalDebts(force: Boolean = false) {
        if (isRefreshingPersonalDebts && !force) return
        isRefreshingPersonalDebts = true
        try {
            val list = getPersonalDebts()
            _personalDebts.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching personal debts: ${e.message}")
        } finally {
            isRefreshingPersonalDebts = false
        }
    }

    suspend fun refreshCategories(force: Boolean = false) {
        if (isRefreshingCategories && !force) return
        isRefreshingCategories = true
        try {
            val list = getCategories()
            _categories.value = list
            if (list.isNotEmpty()) {
                val catStrings = list
                    .map { "${it.name.trim()}:${it.type.trim()}" }
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase() }
                savePreference("quicktile_categories", catStrings.joinToString("|"))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching categories: ${e.message}")
        } finally {
            isRefreshingCategories = false
        }
    }

    fun syncUserProfileAndHouseholdAsync(onComplete: ((UserProfile?) -> Unit)? = null) {
        backendScope.launch {
            try {
                val profile = syncUserProfileAndHousehold()
                refreshAllData()
                if (onComplete != null && profile != null) {
                    onComplete(profile)
                }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    println("Error in syncUserProfileAndHouseholdAsync: ${e.message}")
                }
            }
        }
    }

    fun refreshAllDataAsync() {
        backendScope.launch {
            try {
                refreshAllData()
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    println("Error in refreshAllDataAsync: ${e.message}")
                }
            }
        }
    }

    suspend fun refreshAllData() {
        if (_currentHouseholdId.value == null && client.auth.currentUserOrNull() != null) {
            try {
                syncUserProfileAndHousehold()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                println("Error syncing user profile during refreshAllData: ${e.message}")
            }
        }
>>>>>>> Stashed changes
        val email = currentUserEmail() ?: ""
        refreshTransactions(force = true)
        refreshScheduledPayments(force = true)
        refreshPockets(email, force = true)
        refreshCdts(email, force = true)
<<<<<<< Updated upstream
=======
        refreshPersonalDebts(force = true)
        refreshCategories(force = true)
>>>>>>> Stashed changes
    }

    init {
        startRealtimeSubscriptions()
    }

    @OptIn(SupabaseExperimental::class)
    private fun startRealtimeSubscriptions() {
        backendScope.launch {
<<<<<<< Updated upstream
            try {
                client.from("transactions").selectAsFlow(Transaction::id).collect { list ->
                    _transactions.value = list.sortedWith(
                        compareByDescending<Transaction> { it.date }
                            .thenByDescending { it.id ?: Long.MAX_VALUE }
                    )
=======
            while (true) {
                try {
                    client.from("transactions").selectAsFlow(Transaction::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        _transactions.value = filtered.sortedWith(
                            compareByDescending<Transaction> { it.date }
                                .thenByDescending { it.id ?: Long.MAX_VALUE }
                        )
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime transactions channel error: ${e.message}")
>>>>>>> Stashed changes
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
<<<<<<< Updated upstream
            try {
                client.from("scheduled_payments").selectAsFlow(ScheduledPayment::id).collect { list ->
                    _scheduledPayments.value = list
=======
            while (true) {
                try {
                    client.from("scheduled_payments").selectAsFlow(ScheduledPayment::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        _scheduledPayments.value = filtered
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime scheduled_payments channel error: ${e.message}")
>>>>>>> Stashed changes
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
<<<<<<< Updated upstream
            try {
                client.from("account_pockets").selectAsFlow(AccountPocket::id).collect { list ->
                    _pockets.value = list
=======
            while (true) {
                try {
                    client.from("account_pockets").selectAsFlow(AccountPocket::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        _pockets.value = filtered
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime account_pockets channel error: ${e.message}")
>>>>>>> Stashed changes
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
<<<<<<< Updated upstream
            try {
                client.from("cdts").selectAsFlow(CdtItem::id).collect { list ->
                    _cdts.value = list
=======
            while (true) {
                try {
                    client.from("cdts").selectAsFlow(CdtItem::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        _cdts.value = filtered
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime cdts channel error: ${e.message}")
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
            while (true) {
                try {
                    client.from("personal_debts").selectAsFlow(PersonalDebt::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        _personalDebts.value = filtered
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime personal_debts channel error: ${e.message}")
>>>>>>> Stashed changes
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
            while (true) {
                try {
                    client.from("accounts").selectAsFlow(AccountItem::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        val sorted = filtered.sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
                        val deduplicatedAccounts = sorted.distinctBy { it.name.trim().lowercase() }
                        _accounts.value = deduplicatedAccounts
                        if (deduplicatedAccounts.isNotEmpty()) {
                            val accNames = deduplicatedAccounts
                                .map { it.name.trim() }
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase() }
                            savePreference("quicktile_accounts", accNames.joinToString("|"))
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime accounts channel error: ${e.message}")
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        backendScope.launch {
            while (true) {
                try {
                    client.from("categories").selectAsFlow(CategoryItem::id).collect { list ->
                        val hId = currentHouseholdId()
                        val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                        val sorted = filtered.sortedBy { it.name }
                        val deduplicatedCategories = sorted.distinctBy { it.name.trim().lowercase() }
                        _categories.value = deduplicatedCategories
                        if (deduplicatedCategories.isNotEmpty()) {
                            val catStrings = deduplicatedCategories
                                .map { "${it.name.trim()}:${it.type.trim()}" }
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase() }
                            savePreference("quicktile_categories", catStrings.joinToString("|"))
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    println("Realtime categories channel error: ${e.message}")
                }
                kotlinx.coroutines.delay(5000)
            }
        }
    }

    suspend fun getTransactions(): List<Transaction> {
<<<<<<< Updated upstream
        return client.from("transactions").select().decodeList<Transaction>()
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
=======
        val hId = currentHouseholdId()
        val userEmail = currentUserEmail() ?: ""
        val list = try {
            if (!hId.isNullOrBlank()) {
                client.from("transactions")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<Transaction>()
            } else if (userEmail.isNotBlank()) {
                client.from("transactions")
                    .select { filter { eq("created_by", userEmail) } }
                    .decodeList<Transaction>()
            } else {
                client.from("transactions")
                    .select()
                    .decodeList<Transaction>()
            }
        } catch (_: Exception) {
            emptyList()
        }
        return list.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
>>>>>>> Stashed changes
    }

    suspend fun addTransaction(transaction: Transaction) {
        try {
            val userEmail = currentUserEmail() ?: ""
<<<<<<< Updated upstream
=======
            val hId = transaction.householdId ?: currentHouseholdId()
            val destAcc = transaction.destinationAccount ?: transaction.toAccount
            val fromAcc = transaction.account
            val finalCategory = if (transaction.type == "TRANSFER") "Transferencia" else transaction.category
            val finalDesc = if (transaction.type == "TRANSFER" && transaction.description.isBlank()) {
                "Transferencia $fromAcc → ${destAcc ?: ""}"
            } else transaction.description

>>>>>>> Stashed changes
            val insertJson = buildJsonObject {
                put("description", finalDesc)
                put("amount", transaction.amount)
                put("category", finalCategory)
                put("type", transaction.type)
                put("account", fromAcc)
                if (!destAcc.isNullOrBlank()) {
                    put("destination_account", destAcc)
                }
                put("date", transaction.date)
                if (transaction.installments != null) {
                    put("installments", transaction.installments)
                }
                val emailToUse = transaction.createdBy ?: userEmail
                if (emailToUse.isNotBlank()) {
                    put("created_by", emailToUse)
                }
            }
            client.from("transactions").insert(insertJson)
            refreshTransactions(force = true)
        } catch (e: Exception) {
            println("Error in addTransaction: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        val id = transaction.id ?: return
        try {
<<<<<<< Updated upstream
=======
            val hId = transaction.householdId ?: currentHouseholdId()
            val destAcc = transaction.destinationAccount ?: transaction.toAccount
            val fromAcc = transaction.account
            val finalCategory = if (transaction.type == "TRANSFER") "Transferencia" else transaction.category
            val finalDesc = if (transaction.type == "TRANSFER" && transaction.description.isBlank()) {
                "Transferencia $fromAcc → ${destAcc ?: ""}"
            } else transaction.description

>>>>>>> Stashed changes
            val updateJson = buildJsonObject {
                put("description", finalDesc)
                put("amount", transaction.amount)
                put("category", finalCategory)
                put("type", transaction.type)
                put("account", fromAcc)
                if (!destAcc.isNullOrBlank()) {
                    put("destination_account", destAcc)
                }
                put("date", transaction.date)
                if (transaction.installments != null) {
                    put("installments", transaction.installments)
                }
                if (transaction.createdBy != null) {
                    put("created_by", transaction.createdBy)
                }
            }
            client.from("transactions").update(updateJson) {
                filter {
                    eq("id", id)
                }
            }
            refreshTransactions(force = true)
        } catch (e: Exception) {
            println("Error in updateTransaction: ${e.message}")
            e.printStackTrace()
            throw e
        }
    }

    suspend fun deleteTransaction(id: Long) {
        try {
            client.from("transactions").delete {
                filter {
                    eq("id", id)
                }
            }
            refreshTransactions(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun addScheduledPayment(payment: ScheduledPayment) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val insertJson = buildJsonObject {
                put("title", payment.title)
                put("amount", payment.amount)
                put("category", payment.category)
                put("account", payment.account)
                put("type", payment.type)
                put("frequency", payment.frequency)
                put("due_date", payment.dueDate)
                put("is_credit_card_bill", payment.isCreditCardBill)
                put("interest_rate_ea", payment.interestRateEA)
                put("minimum_monthly_payment", payment.minimumMonthlyPayment)
                put("debt_category", payment.debtCategory)
                put("is_paused", payment.isPaused)
                if (payment.installmentsInfo != null) {
                    put("installments_info", payment.installmentsInfo)
                }
                val emailToUse = payment.createdBy ?: userEmail
                if (emailToUse.isNotBlank()) {
                    put("created_by", emailToUse)
                }
            }
            client.from("scheduled_payments").insert(insertJson)
            refreshScheduledPayments(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateScheduledPayment(payment: ScheduledPayment) {
        val id = payment.id ?: return
        try {
            val updateJson = buildJsonObject {
                put("title", payment.title)
                put("amount", payment.amount)
                put("category", payment.category)
                put("account", payment.account)
                put("type", payment.type)
                put("frequency", payment.frequency)
                put("due_date", payment.dueDate)
                put("is_credit_card_bill", payment.isCreditCardBill)
                put("interest_rate_ea", payment.interestRateEA)
                put("minimum_monthly_payment", payment.minimumMonthlyPayment)
                put("debt_category", payment.debtCategory)
                put("is_paused", payment.isPaused)
                if (payment.installmentsInfo != null) {
                    put("installments_info", payment.installmentsInfo)
                }
                if (payment.createdBy != null) {
                    put("created_by", payment.createdBy)
                }
            }
            client.from("scheduled_payments").update(updateJson) {
                filter {
                    eq("id", id)
                }
            }
            refreshScheduledPayments(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteScheduledPayment(id: Long) {
        try {
            client.from("scheduled_payments").delete {
                filter {
                    eq("id", id)
                }
            }
            refreshScheduledPayments(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun markScheduledPaymentAsPaid(payment: ScheduledPayment) {
        addTransaction(
            Transaction(
                description = payment.title,
                amount = payment.amount,
                category = payment.category,
                type = payment.type,
                account = payment.account,
                date = todayDateString(),
                createdBy = currentUserEmail()
            )
        )
        val nextDate = calculateNextDueDate(payment.dueDate, payment.frequency)
        updateScheduledPayment(payment.copy(dueDate = nextDate))
    }

    suspend fun getUserProfile(email: String): UserProfile? {
        if (email.isBlank()) return null
        return try {
            client.from("user_profiles")
                .select {
                    filter {
                        eq("email", email)
                    }
                }
                .decodeSingleOrNull<UserProfile>()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun upsertUserProfile(email: String, displayName: String) {
        if (email.isBlank()) return
        try {
            client.from("user_profiles").upsert(
                UserProfile(email = email, displayName = displayName)
            )
        } catch (_: Exception) {}
    }

    suspend fun getAccounts(ownerEmail: String): List<AccountItem> {
        if (ownerEmail.isBlank()) return emptyList()
        val accounts = try {
            client.from("accounts")
                .select {
                    filter {
                        eq("owner_email", ownerEmail)
                    }
                }
                .decodeList<AccountItem>()
                .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
        } catch (_: Exception) {
            emptyList()
        }

        if (accounts.isEmpty()) {
            val defaultAccounts = listOf(
                AccountItem(ownerEmail = ownerEmail, name = "Nequi", type = "DEBIT", creditLimit = 0.0, isPrimary = true, sortOrder = 1),
                AccountItem(ownerEmail = ownerEmail, name = "Efectivo", type = "DEBIT", creditLimit = 0.0, isPrimary = false, sortOrder = 2),
                AccountItem(ownerEmail = ownerEmail, name = "Tarjeta de Crédito", type = "CREDIT", creditLimit = 0.0, isPrimary = false, sortOrder = 3)
            )
            for (acc in defaultAccounts) {
                try {
                    client.from("accounts").insert(acc)
                } catch (_: Exception) {}
            }
            return try {
                client.from("accounts")
                    .select {
                        filter {
                            eq("owner_email", ownerEmail)
                        }
                    }
                    .decodeList<AccountItem>()
                    .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
<<<<<<< Updated upstream
=======
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }

        val deduplicatedAccounts = accounts.distinctBy { it.name.trim().lowercase() }

        if (deduplicatedAccounts.isEmpty() && (!hId.isNullOrBlank() || ownerEmail.isNotBlank())) {
            val defaultAccounts = listOf(
                AccountItem(ownerEmail = ownerEmail, name = "Nequi", type = "DEBIT", creditLimit = 0.0, isPrimary = true, sortOrder = 1, householdId = hId),
                AccountItem(ownerEmail = ownerEmail, name = "Efectivo", type = "DEBIT", creditLimit = 0.0, isPrimary = false, sortOrder = 2, householdId = hId),
                AccountItem(ownerEmail = ownerEmail, name = "Tarjeta de Crédito", type = "CREDIT", creditLimit = 0.0, isPrimary = false, sortOrder = 3, householdId = hId)
            )
            for (acc in defaultAccounts) {
                try {
                    val insertJson = buildJsonObject {
                        put("owner_email", acc.ownerEmail)
                        put("name", acc.name)
                        put("type", acc.type)
                        put("credit_limit", acc.creditLimit)
                        put("initial_balance", acc.initialBalance)
                        put("balance_start_date", acc.balanceStartDate)
                        put("is_primary", acc.isPrimary)
                        put("sort_order", acc.sortOrder)
                        if (!hId.isNullOrBlank()) put("household_id", hId)
                    }
                    client.from("accounts").insert(insertJson)
                } catch (_: Exception) {}
            }
            val result = try {
                if (!hId.isNullOrBlank()) {
                    client.from("accounts")
                        .select {
                            filter {
                                eq("household_id", hId)
                            }
                        }
                        .decodeList<AccountItem>()
                        .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
                } else {
                    client.from("accounts")
                        .select {
                            filter {
                                eq("owner_email", ownerEmail)
                            }
                        }
                        .decodeList<AccountItem>()
                        .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
                }
>>>>>>> Stashed changes
            } catch (_: Exception) {
                defaultAccounts
            }
            val distinctResult = result.distinctBy { it.name.trim().lowercase() }
            if (distinctResult.isNotEmpty()) {
                val accNames = distinctResult
                    .map { it.name.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase() }
                savePreference("quicktile_accounts", accNames.joinToString("|"))
            }
            _accounts.value = distinctResult
            return distinctResult
        }

        if (deduplicatedAccounts.isNotEmpty()) {
            val accNames = deduplicatedAccounts
                .map { it.name.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
            savePreference("quicktile_accounts", accNames.joinToString("|"))
        }
        _accounts.value = deduplicatedAccounts

        return deduplicatedAccounts
    }

    suspend fun getCategories(): List<CategoryItem> {
        val hId = currentHouseholdId()
        val list = try {
            if (!hId.isNullOrBlank()) {
                client.from("categories")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<CategoryItem>()
            } else {
                client.from("categories")
                    .select()
                    .decodeList<CategoryItem>()
            }
        } catch (_: Exception) {
            emptyList()
        }
        val sorted = list.sortedBy { it.name }
        val deduplicated = sorted.distinctBy { it.name.trim().lowercase() }
        if (deduplicated.isNotEmpty()) {
            val catStrings = deduplicated
                .map { "${it.name.trim()}:${it.type.trim()}" }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
            savePreference("quicktile_categories", catStrings.joinToString("|"))
        }
        _categories.value = deduplicated
        return deduplicated
    }

    suspend fun addCategory(name: String, type: String = "EXPENSE") {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        try {
            val hId = currentHouseholdId()
            val insertJson = buildJsonObject {
                put("name", trimmedName)
                put("type", type)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("categories").insert(insertJson)
            refreshCategories(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateCategory(id: Long, newName: String, type: String) {
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) return
        try {
            val hId = currentHouseholdId()
            val oldCategory = _categories.value.firstOrNull { it.id == id }
            val oldName = oldCategory?.name

            val updateJson = buildJsonObject {
                put("name", trimmedName)
                put("type", type)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("categories").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }

            if (!oldName.isNullOrBlank() && oldName != trimmedName) {
                try {
                    client.from("transactions").update(buildJsonObject { put("category", trimmedName) }) {
                        filter {
                            eq("category", oldName)
                            if (!hId.isNullOrBlank()) eq("household_id", hId)
                        }
                    }
                } catch (_: Exception) {}

                try {
                    client.from("scheduled_payments").update(buildJsonObject { put("category", trimmedName) }) {
                        filter {
                            eq("category", oldName)
                            if (!hId.isNullOrBlank()) eq("household_id", hId)
                        }
                    }
                } catch (_: Exception) {}
            }

            refreshCategories(force = true)
            refreshTransactions(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteCategory(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("categories").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshCategories(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun addAccount(
        ownerEmail: String,
        name: String,
        type: String = "DEBIT",
        creditLimit: Double = 0.0,
        initialBalance: Double = 0.0,
        balanceStartDate: String = "",
        interestRateEA: Double = 0.0,
        minimumMonthlyPayment: Long = 0L,
        debtCategory: String = "CREDIT_CARD",
        isPaused: Boolean = false
    ) {
        if (ownerEmail.isBlank() || name.isBlank()) return
        try {
<<<<<<< Updated upstream
            client.from("accounts").insert(
                AccountItem(
                    ownerEmail = ownerEmail,
                    name = name,
                    type = type,
                    creditLimit = creditLimit,
                    initialBalance = initialBalance,
                    balanceStartDate = balanceStartDate,
                    isPrimary = false,
                    sortOrder = 99
                )
            )
=======
            val hId = currentHouseholdId()
            val insertJson = buildJsonObject {
                put("owner_email", ownerEmail)
                put("name", name)
                put("type", type)
                put("credit_limit", creditLimit)
                put("initial_balance", initialBalance)
                put("balance_start_date", balanceStartDate)
                put("is_primary", false)
                put("sort_order", 99)
                put("interest_rate_ea", interestRateEA)
                put("minimum_monthly_payment", minimumMonthlyPayment)
                put("debt_category", debtCategory)
                put("is_paused", isPaused)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("accounts").insert(insertJson)
>>>>>>> Stashed changes
        } catch (_: Exception) {}
    }

    suspend fun updateAccount(account: AccountItem) {
        if (account.ownerEmail.isBlank() && account.name.isBlank()) return
        try {
            val updateJson = buildJsonObject {
                put("name", account.name)
                put("type", account.type)
                put("credit_limit", account.creditLimit)
                put("initial_balance", account.initialBalance)
                put("balance_start_date", account.balanceStartDate)
                put("is_primary", account.isPrimary)
<<<<<<< Updated upstream
=======
                put("interest_rate_ea", account.interestRateEA)
                put("minimum_monthly_payment", account.minimumMonthlyPayment)
                put("debt_category", account.debtCategory)
                put("is_paused", account.isPaused)
                if (!hId.isNullOrBlank()) put("household_id", hId)
>>>>>>> Stashed changes
            }
            if (account.id != null) {
                client.from("accounts").update(updateJson) {
                    filter {
                        eq("id", account.id)
                    }
                }
            } else {
                client.from("accounts").insert(
                    AccountItem(
                        ownerEmail = account.ownerEmail,
                        name = account.name,
                        type = account.type,
                        creditLimit = account.creditLimit,
                        initialBalance = account.initialBalance,
                        balanceStartDate = account.balanceStartDate,
                        isPrimary = account.isPrimary,
                        sortOrder = 99
                    )
                )
            }
        } catch (_: Exception) {}
    }

    suspend fun deleteAccount(id: Long) {
        try {
            client.from("accounts").delete {
                filter {
                    eq("id", id)
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun setPrimaryAccount(ownerEmail: String, targetId: Long) {
        if (ownerEmail.isBlank()) return
        try {
            client.from("accounts").update(buildJsonObject { put("is_primary", false) }) {
                filter {
                    eq("owner_email", ownerEmail)
                }
            }
            client.from("accounts").update(buildJsonObject { put("is_primary", true) }) {
                filter {
                    eq("id", targetId)
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun getPocketsForUser(email: String): List<AccountPocket> {
        if (email.isBlank()) return emptyList()
        return try {
            client.from("account_pockets")
                .select {
                    filter {
                        eq("owner_email", email)
                    }
                }
                .decodeList<AccountPocket>()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addPocket(pocket: AccountPocket) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (pocket.ownerEmail.isNotBlank()) pocket.ownerEmail else userEmail
            val insertJson = buildJsonObject {
                if (pocket.accountId != 0L) put("account_id", pocket.accountId)
                put("account_name", pocket.accountName)
                put("owner_email", finalOwnerEmail)
                put("name", pocket.name)
                put("balance", pocket.balance)
                put("target_amount", pocket.targetAmount)
                put("color_hex", pocket.colorHex)
            }
            client.from("account_pockets").insert(insertJson)
            refreshPockets(finalOwnerEmail, force = true)
        } catch (e: Exception) {
            println("Error adding pocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun updatePocket(pocket: AccountPocket) {
        val id = pocket.id ?: return
        try {
<<<<<<< Updated upstream
=======
            val userEmail = currentUserEmail() ?: ""
            val ownerEmailToUse = if (pocket.ownerEmail.isNotBlank()) pocket.ownerEmail else userEmail
            val hId = pocket.householdId ?: currentHouseholdId()
>>>>>>> Stashed changes
            val updateJson = buildJsonObject {
                if (pocket.accountId != 0L) put("account_id", pocket.accountId)
                put("account_name", pocket.accountName)
                if (ownerEmailToUse.isNotBlank()) put("owner_email", ownerEmailToUse)
                put("name", pocket.name)
                put("balance", pocket.balance)
                put("target_amount", pocket.targetAmount)
                put("color_hex", pocket.colorHex)
            }
            client.from("account_pockets").update(updateJson) {
                filter {
                    eq("id", id)
                }
            }
            refreshPockets(ownerEmailToUse, force = true)
        } catch (e: Exception) {
            println("Error updating pocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun deletePocket(id: Long) {
        try {
            client.from("account_pockets").delete {
                filter {
                    eq("id", id)
                }
            }
            refreshPockets(force = true)
        } catch (e: Exception) {
            println("Error deleting pocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun getCdtsForUser(email: String): List<CdtItem> {
        if (email.isBlank()) return emptyList()
        return try {
            client.from("cdts")
                .select {
                    filter {
                        eq("owner_email", email)
                    }
                }
                .decodeList<CdtItem>()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addCdt(cdt: CdtItem, deductFromAccount: Boolean) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (cdt.ownerEmail.isNotBlank()) cdt.ownerEmail else userEmail
            val insertJson = buildJsonObject {
                if (cdt.accountId != null && cdt.accountId != 0L) put("account_id", cdt.accountId)
                put("account_name", cdt.accountName)
                put("owner_email", finalOwnerEmail)
                put("name", cdt.name)
                put("principal_amount", cdt.principalAmount)
                put("annual_rate", cdt.annualRate)
                put("term_days", cdt.termDays)
                put("start_date", cdt.startDate)
                put("end_date", cdt.endDate)
                put("status", cdt.status)
            }
            client.from("cdts").insert(insertJson)
            refreshCdts(finalOwnerEmail, force = true)

            if (deductFromAccount && cdt.principalAmount > 0) {
<<<<<<< Updated upstream
                addTransaction(
                    Transaction(
                        description = "Inversión en CDT: ${cdt.name}",
                        amount = cdt.principalAmount,
                        category = "Transferencia",
                        type = "TRANSFER",
                        account = cdt.accountName,
                        destinationAccount = "CDT: ${cdt.name}",
                        date = if (cdt.startDate.isNotBlank()) cdt.startDate else todayDateString(),
                        createdBy = finalOwnerEmail
=======
                try {
                    addTransaction(
                        Transaction(
                            description = "Apertura CDT: ${cdt.name}",
                            amount = cdt.principalAmount,
                            category = "Inversión",
                            type = "TRANSFER",
                            account = cdt.accountName,
                            destinationAccount = "CDT: ${cdt.name}",
                            date = if (cdt.startDate.isNotBlank()) cdt.startDate else todayDateString(),
                            createdBy = finalOwnerEmail,
                            householdId = hId
                        )
>>>>>>> Stashed changes
                    )
                } catch (e: Exception) {
                    println("Error creating transaction for CDT deduction: ${e.message}")
                }
            }
        } catch (e: Exception) {
            println("Error adding CDT: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun redeemCdt(cdt: CdtItem, finalAmountReceived: Double) {
        val id = cdt.id ?: return
        try {
            client.from("cdts").update(buildJsonObject { put("status", "MATURED") }) {
                filter {
                    eq("id", id)
                }
            }
            refreshCdts(cdt.ownerEmail, force = true)

            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (cdt.ownerEmail.isNotBlank()) cdt.ownerEmail else userEmail
            val amount = if (finalAmountReceived > 0) finalAmountReceived else cdt.principalAmount

<<<<<<< Updated upstream
            addTransaction(
                Transaction(
                    description = "Redención de CDT: ${cdt.name}",
                    amount = amount,
                    category = "Transferencia",
                    type = "TRANSFER",
                    account = "CDT: ${cdt.name}",
                    destinationAccount = cdt.accountName,
                    date = todayDateString(),
                    createdBy = finalOwnerEmail
=======
            try {
                addTransaction(
                    Transaction(
                        description = "Redención CDT: ${cdt.name}",
                        amount = amount,
                        category = "Inversión",
                        type = "TRANSFER",
                        account = "CDT: ${cdt.name}",
                        destinationAccount = cdt.accountName,
                        date = todayDateString(),
                        createdBy = finalOwnerEmail,
                        householdId = hId
                    )
>>>>>>> Stashed changes
                )
            } catch (e: Exception) {
                println("Error creating transaction for CDT redemption: ${e.message}")
            }
        } catch (e: Exception) {
            println("Error redeeming CDT: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun deleteCdt(id: Long) {
        try {
<<<<<<< Updated upstream
=======
            val cdt = _cdts.value.firstOrNull { it.id == id }
            if (cdt != null) {
                val assocTx = _transactions.value.firstOrNull { tx ->
                    tx.account.trim().equals(cdt.accountName.trim(), ignoreCase = true) &&
                            tx.amount == cdt.principalAmount &&
                            (tx.description == "Apertura CDT: ${cdt.name}" || tx.description == "Inversión en CDT: ${cdt.name}")
                }
                if (assocTx?.id != null) {
                    try {
                        deleteTransaction(assocTx.id)
                    } catch (e: Exception) {
                        println("Error deleting associated CDT transaction: ${e.message}")
                    }
                }
            }
            val hId = currentHouseholdId()
>>>>>>> Stashed changes
            client.from("cdts").delete {
                filter {
                    eq("id", id)
                }
            }
            refreshCdts(force = true)
        } catch (e: Exception) {
            println("Error deleting CDT: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun transferBetweenAccountAndPocket(
        userEmail: String,
        accountName: String,
        pocket: AccountPocket,
        amount: Double,
        toPocket: Boolean
    ) {
        if (amount <= 0.0) return
        try {
            val emailToUse = if (userEmail.isNotBlank()) userEmail else (currentUserEmail() ?: "")
            val targetAccount = accountName.ifBlank { pocket.accountName }
            val newBalance = if (toPocket) pocket.balance + amount else maxOf(0.0, pocket.balance - amount)
            val updatedPocket = pocket.copy(
                balance = newBalance,
                accountName = if (pocket.accountName.isBlank()) targetAccount else pocket.accountName,
                ownerEmail = if (pocket.ownerEmail.isBlank()) emailToUse else pocket.ownerEmail
            )

            updatePocket(updatedPocket)

            val srcAccount = if (toPocket) targetAccount else "Bolsillo: ${pocket.name}"
            val destAccount = if (toPocket) "Bolsillo: ${pocket.name}" else targetAccount
            val desc = if (toPocket) "Ahorro en bolsillo: ${pocket.name}" else "Retiro de bolsillo: ${pocket.name}"

<<<<<<< Updated upstream
        val tx = Transaction(
            description = desc,
            amount = amount,
            category = "Transferencia",
            type = "TRANSFER",
            account = srcAccount,
            destinationAccount = destAccount,
            date = todayDateString(),
            createdBy = userEmail
        )
        addTransaction(tx)
    }
=======
            val tx = Transaction(
                description = desc,
                amount = amount,
                category = "Bolsillos",
                type = "TRANSFER",
                account = srcAccount,
                destinationAccount = destAccount,
                date = todayDateString(),
                createdBy = emailToUse,
                householdId = pocket.householdId ?: currentHouseholdId()
            )
            addTransaction(tx)
        } catch (e: Exception) {
            println("Error in transferBetweenAccountAndPocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun getPersonalDebts(): List<PersonalDebt> {
        val hId = currentHouseholdId()
        return try {
            if (!hId.isNullOrBlank()) {
                client.from("personal_debts")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<PersonalDebt>()
                    .sortedWith(compareBy<PersonalDebt> { it.isSettled }.thenByDescending { it.createdAt ?: "" })
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addPersonalDebt(debt: PersonalDebt) {
        try {
            val hId = debt.householdId ?: currentHouseholdId()
            val insertJson = buildJsonObject {
                put("person_name", debt.personName)
                if (!debt.description.isNullOrBlank()) {
                    put("description", debt.description)
                }
                put("total_amount", debt.totalAmount)
                put("remaining_amount", debt.remainingAmount)
                put("debt_type", debt.debtType)
                put("is_settled", debt.isSettled)
                put("interest_rate_ea", debt.interestRateEA)
                put("minimum_monthly_payment", debt.minimumMonthlyPayment)
                put("debt_category", debt.debtCategory)
                put("is_paused", debt.isPaused)
                if (!hId.isNullOrBlank()) {
                    put("household_id", hId)
                }
            }
            client.from("personal_debts").insert(insertJson)
            refreshPersonalDebts(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updatePersonalDebt(debt: PersonalDebt) {
        val id = debt.id ?: return
        try {
            val hId = debt.householdId ?: currentHouseholdId()
            val updateJson = buildJsonObject {
                put("person_name", debt.personName)
                if (!debt.description.isNullOrBlank()) {
                    put("description", debt.description)
                }
                put("total_amount", debt.totalAmount)
                put("remaining_amount", debt.remainingAmount)
                put("debt_type", debt.debtType)
                put("is_settled", debt.isSettled)
                put("interest_rate_ea", debt.interestRateEA)
                put("minimum_monthly_payment", debt.minimumMonthlyPayment)
                put("debt_category", debt.debtCategory)
                put("is_paused", debt.isPaused)
            }
            client.from("personal_debts").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshPersonalDebts(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun payPersonalDebt(
        debt: PersonalDebt,
        paymentAmount: Double,
        account: String? = null,
        createTransaction: Boolean = false
    ) {
        val id = debt.id ?: return
        try {
            val hId = debt.householdId ?: currentHouseholdId()
            val newRemaining = maxOf(0.0, debt.remainingAmount - paymentAmount)
            val isSettled = newRemaining <= 0.0

            val updateJson = buildJsonObject {
                put("remaining_amount", newRemaining)
                put("is_settled", isSettled)
            }
            client.from("personal_debts").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshPersonalDebts(force = true)

            if (createTransaction && !account.isNullOrBlank()) {
                val isDebo = debt.debtType == "DEBO" || debt.debtType == "OWED_BY_ME" || debt.debtType == "DEBT"
                val tx = Transaction(
                    description = "Abono deuda: ${debt.personName}",
                    amount = paymentAmount,
                    category = if (isDebo) "Obligaciones" else "Otros Ingresos",
                    type = if (isDebo) "EXPENSE" else "INCOME",
                    account = account,
                    date = todayDateString(),
                    createdBy = currentUserEmail()
                )
                addTransaction(tx)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deletePersonalDebt(id: String) {
        try {
            val hId = currentHouseholdId()
            client.from("personal_debts").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshPersonalDebts(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
>>>>>>> Stashed changes
}

fun calculateNextDueDate(currentDueDate: String, frequency: String): String {
    val parts = currentDueDate.trim().split("-")
    if (parts.size < 3) return currentDueDate
    var y = parts[0].toIntOrNull() ?: return currentDueDate
    var m = parts[1].toIntOrNull() ?: return currentDueDate
    var d = parts[2].toIntOrNull() ?: return currentDueDate

    when (frequency) {
        "MENSUAL" -> {
            m += 1
            if (m > 12) {
                m = 1
                y += 1
            }
        }
        "QUINCENAL" -> {
            d += 15
            if (d > 28) {
                d -= 28
                m += 1
                if (m > 12) {
                    m = 1
                    y += 1
                }
            }
        }
        else -> {
            // UNICO -> keep date or advance 1 month
            m += 1
            if (m > 12) {
                m = 1
                y += 1
            }
        }
    }
    return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}
