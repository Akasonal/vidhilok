package com.vidhilok.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What Home needs to know about the signed-in person. */
data class HomeUser(
    val name: String?,
    val isPanditji: Boolean,
    val pendingVerification: Boolean,
    val cityName: String?,
    /** "patna", "bihar_other", "delhi_ncr" or "other" (no bookings yet). */
    val cityTier: String?,
    val email: String? = null,
    val phone: String? = null,
    /** "female", "male" or "other". */
    val gender: String? = null,
    val birthYear: Int? = null,
    val nativePlace: String? = null,
    val gotra: String? = null,
    /** This login may also use the app in the other role (see [MainScreen]'s onSwitchRole). */
    val bothRoles: Boolean = false,
)

/** One service from the price list, with its full price for the person's city. */
data class PujaService(
    val id: String,
    val kind: String,
    val nameMai: String,
    val nameHi: String,
    val nameEn: String,
    val durationMin: Int,
    val size: String,
    val dakshinaPaise: Int,
    val kitPaise: Int,
) {
    val isLarge: Boolean get() = size == "large"

    /** Token to book (PRD R-PAY-1): ₹251 small, ₹1,001 large. Part of the total, not extra. */
    val tokenPaise: Int get() = if (isLarge) 100_100 else 25_100

    fun name(language: String): String = when (language) {
        "mai" -> nameMai
        "hi" -> nameHi
        else -> nameEn
    }
}

sealed interface ServicesState {
    data object Loading : ServicesState
    data class Ready(val services: List<PujaService>) : ServicesState
    /** The person's city has no bookings yet (tier "other"). */
    data object NotInYourCity : ServicesState
    data object NoNetwork : ServicesState
    data object Error : ServicesState
}

/** Loads the price list. Implemented in :app with :core:network. */
interface ServicesGateway {
    suspend fun services(tier: String): ServicesState
}

class ServicesViewModel(private val gateway: ServicesGateway) : ViewModel() {
    private val _state = MutableStateFlow<ServicesState>(ServicesState.Loading)
    val state: StateFlow<ServicesState> = _state.asStateFlow()
    private var loadedTier: String? = null

    fun load(tier: String?, force: Boolean = false) {
        if (tier == null || tier == "other") {
            _state.value = ServicesState.NotInYourCity
            return
        }
        if (!force && tier == loadedTier && _state.value is ServicesState.Ready) return
        _state.value = ServicesState.Loading
        viewModelScope.launch {
            val result = gateway.services(tier)
            if (result is ServicesState.Ready) loadedTier = tier
            _state.value = result
        }
    }

    fun find(id: String): PujaService? = (state.value as? ServicesState.Ready)?.services?.firstOrNull { it.id == id }
}
