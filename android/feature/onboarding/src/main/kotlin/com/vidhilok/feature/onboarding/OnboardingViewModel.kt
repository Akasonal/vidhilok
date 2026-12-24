package com.vidhilok.feature.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val auth: AuthService,
    private val gateway: AccountGateway,
    private val door: RoleDoor,
) : ViewModel() {

    val isSignedIn: Boolean get() = auth.isSignedIn
    val googleEmail: String? get() = auth.email
    val chosenRole: Role? get() = door.role

    private val _signIn = MutableStateFlow<SignInUiState>(SignInUiState.Idle)
    val signIn: StateFlow<SignInUiState> = _signIn.asStateFlow()

    private val _welcome = MutableStateFlow<WelcomeUiState>(WelcomeUiState.Loading)
    val welcome: StateFlow<WelcomeUiState> = _welcome.asStateFlow()

    private val _cities = MutableStateFlow<CitiesUiState>(CitiesUiState.Loading)
    val cities: StateFlow<CitiesUiState> = _cities.asStateFlow()

    private val _save = MutableStateFlow<SaveUiState>(SaveUiState.Idle)
    val save: StateFlow<SaveUiState> = _save.asStateFlow()

    /** [activityContext] is used only for this call (Google's account picker needs an Activity). */
    fun signInWithGoogle(activityContext: Context, role: Role) {
        if (_signIn.value == SignInUiState.Loading) return
        door.role = role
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
            if (status is AccountStatus.Registered) status = checkDoor(status.account)
            // A failed background refresh keeps the account already on screen.
            val failed = status is AccountStatus.NoNetwork || status is AccountStatus.Error
            if (!(known && failed)) _welcome.value = WelcomeUiState.Ready(auth.displayName, status)
        }
    }

    /** One email is one role: an account of the other role is not opened as if it were the chosen one. */
    private fun checkDoor(account: Account): AccountStatus {
        val chosen = door.role
        if (chosen != null && chosen != account.asRole) return AccountStatus.OtherRole(account)
        door.role = account.asRole
        return AccountStatus.Registered(account)
    }

    /** Uses the app as [role]: after "this email is a … account", or a switch by someone who has both. */
    fun useRole(role: Role, appLanguage: String?) {
        door.role = role
        basicsAsked = false
        _save.value = SaveUiState.Idle
        _welcome.value = WelcomeUiState.Loading
        loadWelcome(appLanguage)
    }

    fun loadCities() {
        if (_cities.value is CitiesUiState.Ready) return
        _cities.value = CitiesUiState.Loading
        viewModelScope.launch {
            _cities.value = gateway.cities()?.let { CitiesUiState.Ready(it) } ?: CitiesUiState.Error
        }
    }

    /** Creates the account (first time, with [role] and [consent]) or saves changes (when both are null). */
    fun saveProfile(profile: ProfileInput, appLanguage: String, role: Role? = null, consent: ConsentChoices? = null) {
        if (_save.value == SaveUiState.Saving) return
        _save.value = SaveUiState.Saving
        viewModelScope.launch {
            val result = if (role != null && consent != null) {
                gateway.register(role, appLanguage, consent, profile)
            } else {
                gateway.update(profile = profile)
            }
            _save.value = if (result is SaveResult.Saved) {
                _welcome.value = WelcomeUiState.Ready(auth.displayName, checkDoor(result.account))
                SaveUiState.Saved
            } else {
                SaveUiState.Error(result)
            }
        }
    }

    /** Panditji joining: makes the account with the details asked there (the rest are filled later). */
    fun skipDetails(profile: ProfileInput, appLanguage: String, role: Role, consent: ConsentChoices) {
        if (_save.value == SaveUiState.Saving) return
        _save.value = SaveUiState.Saving
        viewModelScope.launch {
            val result = gateway.register(role, appLanguage, consent, profile, skipDetails = true)
            _save.value = if (result is SaveResult.Saved) {
                _welcome.value = WelcomeUiState.Ready(auth.displayName, checkDoor(result.account))
                SaveUiState.Saved
            } else {
                SaveUiState.Error(result)
            }
        }
    }

    /** The pop-up for missing details was shown in this run of the app (it asks once per app start). */
    var basicsAsked: Boolean = false

    private val _basics = MutableStateFlow<BasicsUiState>(BasicsUiState.Idle)
    val basics: StateFlow<BasicsUiState> = _basics.asStateFlow()

    /**
     * First login of a devotee, from the pop-up over Home: makes the account with the Google name
     * (or the one typed) and, if given, the mobile number. Only reminders are asked; analytics stay off.
     */
    fun startBasics(name: String?, phone: String?, reminders: Boolean, appLanguage: String) = runBasics {
        val profile = ProfileInput(name ?: auth.displayName.orEmpty(), "", null, phone.orEmpty(), null, null, "", "")
        val consent = ConsentChoices(reminders, false, false, CONSENT_NOTICE_VERSION, System.currentTimeMillis())
        gateway.register(Role.DEVOTEE, appLanguage, consent, profile, skipDetails = true)
    }

    /** Saves what the pop-up collected (name, mobile or city); null fields are not touched. */
    fun saveBasics(name: String?, phone: String?, cityId: String?) = runBasics {
        if (name == null && phone == null && cityId == null) null else gateway.updateBasics(name, phone, cityId)
    }

    private fun runBasics(block: suspend () -> SaveResult?) {
        if (_basics.value == BasicsUiState.Saving) return
        _basics.value = BasicsUiState.Saving
        viewModelScope.launch {
            val result = block()
            _basics.value = when (result) {
                null -> BasicsUiState.Saved
                is SaveResult.Saved -> {
                    _welcome.value = WelcomeUiState.Ready(auth.displayName, checkDoor(result.account))
                    BasicsUiState.Saved
                }
                else -> BasicsUiState.Error(result)
            }
        }
    }

    fun consumeBasics() {
        _basics.value = BasicsUiState.Idle
    }

    fun consumeSaved() {
        if (_save.value == SaveUiState.Saved) _save.value = SaveUiState.Idle
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            auth.signOut()
            basicsAsked = false
            _signIn.value = SignInUiState.Idle
            _welcome.value = WelcomeUiState.Loading
            _save.value = SaveUiState.Idle
            onDone()
        }
    }

    companion object {
        /** Version of the consent notice text; bump when the wording changes. */
        const val CONSENT_NOTICE_VERSION = "2026-12-22"
    }
}
