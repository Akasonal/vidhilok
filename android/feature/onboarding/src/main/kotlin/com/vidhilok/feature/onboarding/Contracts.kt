package com.vidhilok.feature.onboarding

import android.content.Context
import kotlinx.coroutines.flow.Flow

/** The two roles a person can join as. One role per account (PRD R-ROLE-1). */
enum class Role { DEVOTEE, PANDITJI }

/** What the person agreed to on the consent screen (PRD R-CONSENT-1, R-AGE-1). */
data class ConsentChoices(
    val reminders: Boolean,
    val professionAnalytics: Boolean,
    val appAnalytics: Boolean,
    val isAdult: Boolean,
    val noticeVersion: String,
    val acceptedAtMillis: Long,
)

data class OnboardingPrefs(
    val role: Role?,
    val consent: ConsentChoices?,
)

/** Saves onboarding progress on the phone. Implemented in :app with DataStore. */
interface OnboardingStore {
    val prefs: Flow<OnboardingPrefs>
    suspend fun setRole(role: Role)
    suspend fun setConsent(consent: ConsentChoices)
    suspend fun clear()
}

sealed interface SignInResult {
    data object Success : SignInResult
    data object Cancelled : SignInResult
    data object NotConfigured : SignInResult
    data object NoGoogleAccount : SignInResult
    data object NoNetwork : SignInResult
    data class Failed(val reason: String) : SignInResult
}

/** Google sign-in through Firebase. Implemented in :app. */
interface AuthService {
    val isSignedIn: Boolean
    val displayName: String?
    suspend fun signInWithGoogle(activityContext: Context): SignInResult
    suspend fun idToken(forceRefresh: Boolean = false): String?
    suspend fun signOut()
}

sealed interface AccountStatus {
    data class Registered(val role: String, val status: String) : AccountStatus
    data class NotRegistered(val googleName: String?) : AccountStatus
    data object NoNetwork : AccountStatus
    data class Error(val reason: String) : AccountStatus
}

/** Asks our server who the signed-in person is. Implemented in :app with :core:network. */
interface AccountGateway {
    suspend fun me(): AccountStatus
}
