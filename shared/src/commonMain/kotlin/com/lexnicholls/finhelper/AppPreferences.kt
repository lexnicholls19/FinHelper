package com.lexnicholls.finhelper

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppPreferences {
    private const val KEY_INCLUDE_CREDIT_IN_AVAILABLE = "include_credit_in_available_balance"

    private val _includeCreditInAvailableBalance by lazy {
        MutableStateFlow(getPreference(KEY_INCLUDE_CREDIT_IN_AVAILABLE, false))
    }

    val includeCreditInAvailableBalance: StateFlow<Boolean> by lazy {
        _includeCreditInAvailableBalance.asStateFlow()
    }

    fun setIncludeCreditInAvailableBalance(value: Boolean) {
        _includeCreditInAvailableBalance.value = value
        savePreference(KEY_INCLUDE_CREDIT_IN_AVAILABLE, value)
    }

    fun getIncludeCreditInAvailableBalance(): Boolean {
        return _includeCreditInAvailableBalance.value
    }
}
