package com.lexnicholls.finhelper

import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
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
    val createdBy: String? = null,
    @SerialName("household_id")
    val householdId: String? = null
)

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
    val createdBy: String? = null,
    @SerialName("household_id")
    val householdId: String? = null
)

@Serializable
data class UserProfile(
    val email: String,
    @SerialName("display_name")
    val displayName: String,
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("household_id")
    val householdId: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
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
    val sortOrder: Int = 0,
    @SerialName("household_id")
    val householdId: String? = null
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
    val colorHex: String = "#3B82F6",
    @SerialName("household_id")
    val householdId: String? = null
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
    val status: String = "ACTIVE",
    @SerialName("household_id")
    val householdId: String? = null
)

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
    val createdAt: String? = null
)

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

    private val _currentHouseholdId = MutableStateFlow<String?>(null)
    val currentHouseholdIdState: StateFlow<String?> = _currentHouseholdId.asStateFlow()

    fun currentHouseholdId(): String? = _currentHouseholdId.value

    suspend fun signInWithGoogle() {
        client.auth.signInWith(Google)
    }

    suspend fun signInWithEmail(emailVal: String, passVal: String) {
        client.auth.signInWith(Email) {
            email = emailVal
            password = passVal
        }
    }

    suspend fun signUpWithEmail(emailVal: String, passVal: String) {
        client.auth.signUpWith(Email) {
            email = emailVal
            password = passVal
        }
    }

    suspend fun signOut() {
        try {
            client.auth.signOut()
        } catch (_: Exception) {}
        _currentHouseholdId.value = null
        _transactions.value = emptyList()
        _scheduledPayments.value = emptyList()
        _pockets.value = emptyList()
        _cdts.value = emptyList()
        _personalDebts.value = emptyList()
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

    private val _personalDebts = MutableStateFlow<List<PersonalDebt>>(emptyList())
    val personalDebts: StateFlow<List<PersonalDebt>> = _personalDebts.asStateFlow()

    fun getTransactionsFlow(): Flow<List<Transaction>> = transactions
    fun getScheduledPaymentsFlow(): Flow<List<ScheduledPayment>> = scheduledPayments
    fun getPocketsFlow(): Flow<List<AccountPocket>> = pockets
    fun getCdtsFlow(): Flow<List<CdtItem>> = cdts
    fun getPersonalDebtsFlow(): Flow<List<PersonalDebt>> = personalDebts

    private var isRefreshingTransactions = false
    private var isRefreshingScheduledPayments = false
    private var isRefreshingPockets = false
    private var isRefreshingCdts = false
    private var isRefreshingPersonalDebts = false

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
            val hId = currentHouseholdId()
            val list = if (!hId.isNullOrBlank()) {
                client.from("scheduled_payments")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<ScheduledPayment>()
            } else {
                emptyList()
            }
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
            val list = getPocketsForUser(userEmail)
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
            val list = getCdtsForUser(userEmail)
            _cdts.value = list
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            println("Error fetching CDTs: ${e.message}")
        } finally {
            isRefreshingCdts = false
        }
    }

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

    suspend fun refreshAllData() {
        if (_currentHouseholdId.value == null && client.auth.currentUserOrNull() != null) {
            syncUserProfileAndHousehold()
        }
        val email = currentUserEmail() ?: ""
        refreshTransactions(force = true)
        refreshScheduledPayments(force = true)
        refreshPockets(email, force = true)
        refreshCdts(email, force = true)
        refreshPersonalDebts(force = true)
    }

    init {
        startRealtimeSubscriptions()
    }

    @OptIn(SupabaseExperimental::class)
    private fun startRealtimeSubscriptions() {
        backendScope.launch {
            try {
                client.from("transactions").selectAsFlow(Transaction::id).collect { list ->
                    val hId = currentHouseholdId()
                    val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                    _transactions.value = filtered.sortedWith(
                        compareByDescending<Transaction> { it.date }
                            .thenByDescending { it.id ?: Long.MAX_VALUE }
                    )
                }
            } catch (_: Exception) {}
        }

        backendScope.launch {
            try {
                client.from("scheduled_payments").selectAsFlow(ScheduledPayment::id).collect { list ->
                    val hId = currentHouseholdId()
                    val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                    _scheduledPayments.value = filtered
                }
            } catch (_: Exception) {}
        }

        backendScope.launch {
            try {
                client.from("account_pockets").selectAsFlow(AccountPocket::id).collect { list ->
                    val hId = currentHouseholdId()
                    val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                    _pockets.value = filtered
                }
            } catch (_: Exception) {}
        }

        backendScope.launch {
            try {
                client.from("cdts").selectAsFlow(CdtItem::id).collect { list ->
                    val hId = currentHouseholdId()
                    val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                    _cdts.value = filtered
                }
            } catch (_: Exception) {}
        }

        backendScope.launch {
            try {
                client.from("personal_debts").selectAsFlow(PersonalDebt::id).collect { list ->
                    val hId = currentHouseholdId()
                    val filtered = if (!hId.isNullOrBlank()) list.filter { it.householdId == hId } else list
                    _personalDebts.value = filtered
                }
            } catch (_: Exception) {}
        }
    }


    suspend fun getTransactions(): List<Transaction> {
        val hId = currentHouseholdId()
        val list = try {
            if (!hId.isNullOrBlank()) {
                client.from("transactions")
                    .select { filter { eq("household_id", hId) } }
                    .decodeList<Transaction>()
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
        return list.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id ?: Long.MAX_VALUE })
    }

    suspend fun addTransaction(transaction: Transaction) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val hId = transaction.householdId ?: currentHouseholdId()
            val insertJson = buildJsonObject {
                put("description", transaction.description)
                put("amount", transaction.amount)
                put("category", transaction.category)
                put("type", transaction.type)
                put("account", transaction.account)
                if (transaction.destinationAccount != null) {
                    put("destination_account", transaction.destinationAccount)
                }
                put("date", transaction.date)
                val emailToUse = transaction.createdBy ?: userEmail
                if (emailToUse.isNotBlank()) {
                    put("created_by", emailToUse)
                }
                if (!hId.isNullOrBlank()) {
                    put("household_id", hId)
                }
            }
            client.from("transactions").insert(insertJson)
            refreshTransactions(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        val id = transaction.id ?: return
        try {
            val hId = transaction.householdId ?: currentHouseholdId()
            val updateJson = buildJsonObject {
                put("description", transaction.description)
                put("amount", transaction.amount)
                put("category", transaction.category)
                put("type", transaction.type)
                put("account", transaction.account)
                if (transaction.destinationAccount != null) {
                    put("destination_account", transaction.destinationAccount)
                }
                put("date", transaction.date)
                if (transaction.createdBy != null) {
                    put("created_by", transaction.createdBy)
                }
                if (!hId.isNullOrBlank()) {
                    put("household_id", hId)
                }
            }
            client.from("transactions").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshTransactions(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteTransaction(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("transactions").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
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
            val hId = payment.householdId ?: currentHouseholdId()
            val insertJson = buildJsonObject {
                put("title", payment.title)
                put("amount", payment.amount)
                put("category", payment.category)
                put("account", payment.account)
                put("type", payment.type)
                put("frequency", payment.frequency)
                put("due_date", payment.dueDate)
                put("is_credit_card_bill", payment.isCreditCardBill)
                if (payment.installmentsInfo != null) {
                    put("installments_info", payment.installmentsInfo)
                }
                val emailToUse = payment.createdBy ?: userEmail
                if (emailToUse.isNotBlank()) {
                    put("created_by", emailToUse)
                }
                if (!hId.isNullOrBlank()) {
                    put("household_id", hId)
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
            val hId = payment.householdId ?: currentHouseholdId()
            val updateJson = buildJsonObject {
                put("title", payment.title)
                put("amount", payment.amount)
                put("category", payment.category)
                put("account", payment.account)
                put("type", payment.type)
                put("frequency", payment.frequency)
                put("due_date", payment.dueDate)
                put("is_credit_card_bill", payment.isCreditCardBill)
                if (payment.installmentsInfo != null) {
                    put("installments_info", payment.installmentsInfo)
                }
                if (payment.createdBy != null) {
                    put("created_by", payment.createdBy)
                }
                if (!hId.isNullOrBlank()) {
                    put("household_id", hId)
                }
            }
            client.from("scheduled_payments").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshScheduledPayments(force = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteScheduledPayment(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("scheduled_payments").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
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
                createdBy = currentUserEmail(),
                householdId = payment.householdId ?: currentHouseholdId()
            )
        )
        val nextDate = calculateNextDueDate(payment.dueDate, payment.frequency)
        updateScheduledPayment(payment.copy(dueDate = nextDate))
    }

    suspend fun getUserProfile(email: String): UserProfile? {
        if (email.isBlank()) return null
        val hId = currentHouseholdId()
        return try {
            if (!hId.isNullOrBlank()) {
                client.from("user_profiles")
                    .select {
                        filter {
                            eq("household_id", hId)
                            eq("email", email)
                        }
                    }
                    .decodeSingleOrNull<UserProfile>()
            } else {
                client.from("user_profiles")
                    .select {
                        filter {
                            eq("email", email)
                        }
                    }
                    .decodeSingleOrNull<UserProfile>()
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun upsertUserProfile(email: String, displayName: String) {
        if (email.isBlank()) return
        try {
            val hId = currentHouseholdId()
            val userId = client.auth.currentUserOrNull()?.id
            val updateObj = buildJsonObject {
                put("email", email)
                put("display_name", displayName)
                if (!userId.isNullOrBlank()) put("user_id", userId)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("user_profiles").upsert(updateObj)
        } catch (_: Exception) {}
    }

    suspend fun getAccounts(ownerEmail: String): List<AccountItem> {
        val hId = currentHouseholdId()
        val accounts = try {
            if (!hId.isNullOrBlank()) {
                client.from("accounts")
                    .select {
                        filter {
                            eq("household_id", hId)
                        }
                    }
                    .decodeList<AccountItem>()
                    .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
            } else if (ownerEmail.isNotBlank()) {
                client.from("accounts")
                    .select {
                        filter {
                            eq("owner_email", ownerEmail)
                        }
                    }
                    .decodeList<AccountItem>()
                    .sortedWith(compareByDescending<AccountItem> { it.isPrimary }.thenBy { it.sortOrder })
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }

        if (accounts.isEmpty() && (!hId.isNullOrBlank() || ownerEmail.isNotBlank())) {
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
            return try {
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
            } catch (_: Exception) {
                defaultAccounts
            }
        }

        return accounts
    }

    suspend fun addAccount(
        ownerEmail: String,
        name: String,
        type: String = "DEBIT",
        creditLimit: Double = 0.0,
        initialBalance: Double = 0.0,
        balanceStartDate: String = ""
    ) {
        if (ownerEmail.isBlank() || name.isBlank()) return
        try {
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
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("accounts").insert(insertJson)
        } catch (_: Exception) {}
    }

    suspend fun updateAccount(account: AccountItem) {
        if (account.ownerEmail.isBlank() && account.name.isBlank()) return
        try {
            val hId = account.householdId ?: currentHouseholdId()
            val updateJson = buildJsonObject {
                put("name", account.name)
                put("type", account.type)
                put("credit_limit", account.creditLimit)
                put("initial_balance", account.initialBalance)
                put("balance_start_date", account.balanceStartDate)
                put("is_primary", account.isPrimary)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            if (account.id != null) {
                client.from("accounts").update(updateJson) {
                    filter {
                        eq("id", account.id)
                        if (!hId.isNullOrBlank()) {
                            eq("household_id", hId)
                        }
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
                        sortOrder = 99,
                        householdId = hId
                    )
                )
            }
        } catch (_: Exception) {}
    }

    suspend fun deleteAccount(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("accounts").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun setPrimaryAccount(ownerEmail: String, targetId: Long) {
        if (ownerEmail.isBlank()) return
        try {
            val hId = currentHouseholdId()
            client.from("accounts").update(buildJsonObject { put("is_primary", false) }) {
                filter {
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    } else {
                        eq("owner_email", ownerEmail)
                    }
                }
            }
            client.from("accounts").update(buildJsonObject { put("is_primary", true) }) {
                filter {
                    eq("id", targetId)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun getPocketsForUser(email: String): List<AccountPocket> {
        val hId = currentHouseholdId()
        return try {
            if (!hId.isNullOrBlank()) {
                client.from("account_pockets")
                    .select {
                        filter {
                            eq("household_id", hId)
                        }
                    }
                    .decodeList<AccountPocket>()
            } else if (email.isNotBlank()) {
                client.from("account_pockets")
                    .select {
                        filter {
                            eq("owner_email", email)
                        }
                    }
                    .decodeList<AccountPocket>()
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addPocket(pocket: AccountPocket) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (pocket.ownerEmail.isNotBlank()) pocket.ownerEmail else userEmail
            val hId = pocket.householdId ?: currentHouseholdId()
            val insertJson = buildJsonObject {
                if (pocket.accountId != 0L) put("account_id", pocket.accountId)
                put("account_name", pocket.accountName)
                put("owner_email", finalOwnerEmail)
                put("name", pocket.name)
                put("balance", pocket.balance)
                put("target_amount", pocket.targetAmount)
                put("color_hex", pocket.colorHex)
                if (!hId.isNullOrBlank()) put("household_id", hId)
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
            val hId = pocket.householdId ?: currentHouseholdId()
            val updateJson = buildJsonObject {
                if (pocket.accountId != 0L) put("account_id", pocket.accountId)
                put("account_name", pocket.accountName)
                put("owner_email", pocket.ownerEmail)
                put("name", pocket.name)
                put("balance", pocket.balance)
                put("target_amount", pocket.targetAmount)
                put("color_hex", pocket.colorHex)
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("account_pockets").update(updateJson) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshPockets(pocket.ownerEmail, force = true)
        } catch (e: Exception) {
            println("Error updating pocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun deletePocket(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("account_pockets").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshPockets(force = true)
        } catch (e: Exception) {
            println("Error deleting pocket: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun getCdtsForUser(email: String): List<CdtItem> {
        val hId = currentHouseholdId()
        return try {
            if (!hId.isNullOrBlank()) {
                client.from("cdts")
                    .select {
                        filter {
                            eq("household_id", hId)
                        }
                    }
                    .decodeList<CdtItem>()
            } else if (email.isNotBlank()) {
                client.from("cdts")
                    .select {
                        filter {
                            eq("owner_email", email)
                        }
                    }
                    .decodeList<CdtItem>()
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addCdt(cdt: CdtItem, deductFromAccount: Boolean) {
        try {
            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (cdt.ownerEmail.isNotBlank()) cdt.ownerEmail else userEmail
            val hId = cdt.householdId ?: currentHouseholdId()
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
                if (!hId.isNullOrBlank()) put("household_id", hId)
            }
            client.from("cdts").insert(insertJson)
            refreshCdts(finalOwnerEmail, force = true)

            if (deductFromAccount && cdt.principalAmount > 0) {
                addTransaction(
                    Transaction(
                        description = "Inversión en CDT: ${cdt.name}",
                        amount = cdt.principalAmount,
                        category = "Transferencia",
                        type = "TRANSFER",
                        account = cdt.accountName,
                        destinationAccount = "CDT: ${cdt.name}",
                        date = if (cdt.startDate.isNotBlank()) cdt.startDate else todayDateString(),
                        createdBy = finalOwnerEmail,
                        householdId = hId
                    )
                )
            }
        } catch (e: Exception) {
            println("Error adding CDT: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun redeemCdt(cdt: CdtItem, finalAmountReceived: Double) {
        val id = cdt.id ?: return
        try {
            val hId = cdt.householdId ?: currentHouseholdId()
            client.from("cdts").update(buildJsonObject { put("status", "MATURED") }) {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
                }
            }
            refreshCdts(cdt.ownerEmail, force = true)

            val userEmail = currentUserEmail() ?: ""
            val finalOwnerEmail = if (cdt.ownerEmail.isNotBlank()) cdt.ownerEmail else userEmail
            val amount = if (finalAmountReceived > 0) finalAmountReceived else cdt.principalAmount

            addTransaction(
                Transaction(
                    description = "Redención de CDT: ${cdt.name}",
                    amount = amount,
                    category = "Transferencia",
                    type = "TRANSFER",
                    account = "CDT: ${cdt.name}",
                    destinationAccount = cdt.accountName,
                    date = todayDateString(),
                    createdBy = finalOwnerEmail,
                    householdId = hId
                )
            )
        } catch (e: Exception) {
            println("Error redeeming CDT: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun deleteCdt(id: Long) {
        try {
            val hId = currentHouseholdId()
            client.from("cdts").delete {
                filter {
                    eq("id", id)
                    if (!hId.isNullOrBlank()) {
                        eq("household_id", hId)
                    }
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
        val newBalance = if (toPocket) pocket.balance + amount else maxOf(0.0, pocket.balance - amount)
        val updatedPocket = pocket.copy(balance = newBalance)

        updatePocket(updatedPocket)

        val srcAccount = if (toPocket) accountName else "Bolsillo: ${pocket.name}"
        val destAccount = if (toPocket) "Bolsillo: ${pocket.name}" else accountName
        val actionText = if (toPocket) "Ahorro" else "Retiro"
        val desc = "Bolsillo ${pocket.name}: $actionText"

        val tx = Transaction(
            description = desc,
            amount = amount,
            category = "Transferencia",
            type = "TRANSFER",
            account = srcAccount,
            destinationAccount = destAccount,
            date = todayDateString(),
            createdBy = userEmail,
            householdId = pocket.householdId ?: currentHouseholdId()
        )
        addTransaction(tx)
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

    suspend fun payPersonalDebt(debt: PersonalDebt, paymentAmount: Double) {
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
