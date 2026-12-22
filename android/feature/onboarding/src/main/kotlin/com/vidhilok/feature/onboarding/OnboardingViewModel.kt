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
    data class Ready(val name: String?, val account: AccountStatus) : WelcomeUiState
}

class OnboardingViewModel(
    private val store: OnboardingStore,
    private val auth: AuthService,
    private val account: AccountGateway,
) : ViewModel() {

    /** null until the saved progress has been read from disk. */
    val prefs: StateFlow<OnboardingPrefs?> =
        store.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isSignedIn: Boolean get() = auth.isSignedIn

    private val _signIn = MutableStateFlow<SignInUiState>(SignInUiState.Idle)
    val signIn: StateFlow<SignInUiState> = _signIn.asStateFlow()

    private val _welcome = MutableStateFlow<WelcomeUiState>(WelcomeUiState.Loading)
    val welcome: StateFlow<WelcomeUiState> = _welcome.asStateFlow()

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

    fun loadWelcome() {
        _welcome.value = WelcomeUiState.Loading
        viewModelScope.launch {
            _welcome.value = WelcomeUiState.Ready(auth.displayName, account.me())
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            auth.signOut()
            _signIn.value = SignInUiState.Idle
            onDone()
        }
    }

    companion object {
        /** Version of the consent notice text; bump when the wording changes. */
        const val CONSENT_NOTICE_VERSION = "2026-12-22"
    }
}
