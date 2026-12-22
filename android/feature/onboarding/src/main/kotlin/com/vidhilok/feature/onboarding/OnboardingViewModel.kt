package com.vidhilok.feature.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SignInUiState {
    data object Idle : SignInUiState
    data object Loading : SignInUiState
    data object Done : SignInUiState
    data class Error(val result: SignInResult) : SignInUiState
}

sealed interface WelcomeUiState {
    data object Loading : WelcomeUiState
    data class Ready(val googleName: String?, val account: AccountStatus) : WelcomeUiState
}

sealed interface CitiesUiState {
    data object Loading : CitiesUiState
    data class Ready(val cities: List<City>) : CitiesUiState
    data object Error : CitiesUiState
}

sealed interface SaveUiState {
    data object Idle : SaveUiState
    data object Saving : SaveUiState
    data object Saved : SaveUiState
    data class Error(val result: SaveResult) : SaveUiState
}

class OnboardingViewModel(
    private val store: OnboardingStore,
    private val auth: AuthService,
    private val gateway: AccountGateway,
) : ViewModel() {

    /** null until the saved progress has been read from disk. */
    val prefs: StateFlow<OnboardingPrefs?> =
        store.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isSignedIn: Boolean get() = auth.isSignedIn

    private val _signIn = MutableStateFlow<SignInUiState>(SignInUiState.Idle)
    val signIn: StateFlow<SignInUiState> = _signIn.asStateFlow()

    private val _welcome = MutableStateFlow<WelcomeUiState>(WelcomeUiState.Loading)
    val welcome: StateFlow<WelcomeUiState> = _welcome.asStateFlow()

    private val _cities = MutableStateFlow<CitiesUiState>(CitiesUiState.Loading)
    val cities: StateFlow<CitiesUiState> = _cities.asStateFlow()

    private val _save = MutableStateFlow<SaveUiState>(SaveUiState.Idle)
    val save: StateFlow<SaveUiState> = _save.asStateFlow()

    fun chooseRole(role: Role) {
        viewModelScope.launch { store.setRole(role) }
    }

    fun acceptConsent(consent: ConsentChoices) {
        viewModelScope.launch { store.setConsent(consent) }
    }

    /** [activityContext] is used only for this call (Google's account picker needs an Activity). */
    fun signInWithGoogle(activityContext: Context) {
        if (_signIn.value == SignInUiState.Loading) return
        _signIn.value = SignInUiState.Loading
        viewModelScope.launch {
            _signIn.value = when (val result = auth.signInWithGoogle(activityContext)) {
                SignInResult.Success -> SignInUiState.Done
                else -> SignInUiState.Error(result)
            }
        }
    }

    fun consumeSignInDone() {
        if (_signIn.value == SignInUiState.Done) _signIn.value = SignInUiState.Idle
    }

    /**
     * Loads the account from the server. If the app language was changed on this phone,
     * the server is told quietly so messages and reminders use the same language.
     */
    fun loadWelcome(appLanguage: String?) {
        // Keep showing a known account while refreshing (no loading flash when coming back to Home).
        // Sign-out resets this to Loading, so another person's data is never shown.
        val known = (_welcome.value as? WelcomeUiState.Ready)?.account is AccountStatus.Registered
        if (!known) _welcome.value = WelcomeUiState.Loading
        viewModelScope.launch {
            var status = gateway.me()
            if (status is AccountStatus.Registered && appLanguage != null && status.account.language != appLanguage) {
                val result = gateway.update(language = appLanguage)
                if (result is SaveResult.Saved) status = AccountStatus.Registered(result.account)
            }
            // A failed background refresh keeps the account already on screen.
            val failed = status is AccountStatus.NoNetwork || status is AccountStatus.Error
            if (!(known && failed)) _welcome.value = WelcomeUiState.Ready(auth.displayName, status)
        }
    }

    fun loadCities() {
        if (_cities.value is CitiesUiState.Ready) return
        _cities.value = CitiesUiState.Loading
        viewModelScope.launch {
            _cities.value = gateway.cities()?.let { CitiesUiState.Ready(it) } ?: CitiesUiState.Error
        }
    }

    /** Creates the account (first time) or saves changes (edit). */
    fun saveProfile(profile: ProfileInput, appLanguage: String, isEdit: Boolean) {
        if (_save.value == SaveUiState.Saving) return
        val prefs = prefs.value
        val role = prefs?.role
        val consent = prefs?.consent
        _save.value = SaveUiState.Saving
        viewModelScope.launch {
            val result = when {
                isEdit -> gateway.update(profile = profile)
                role != null && consent != null -> gateway.register(role, appLanguage, consent, profile)
                else -> SaveResult.Failed("onboarding_incomplete")
            }
            _save.value = if (result is SaveResult.Saved) {
                _welcome.value = WelcomeUiState.Ready(auth.displayName, AccountStatus.Registered(result.account))
                SaveUiState.Saved
            } else {
                SaveUiState.Error(result)
            }
        }
    }

    fun consumeSaved() {
        if (_save.value == SaveUiState.Saved) _save.value = SaveUiState.Idle
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            auth.signOut()
            _signIn.value = SignInUiState.Idle
            _welcome.value = WelcomeUiState.Loading
            onDone()
        }
    }

    companion object {
        /** Version of the consent notice text; bump when the wording changes. */
        const val CONSENT_NOTICE_VERSION = "2026-12-22"
    }
}
