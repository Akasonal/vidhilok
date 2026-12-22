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

/** A Vidhilok account as the server knows it. */
data class Account(
    val role: String,
    val status: String,
    val language: String,
    val name: String?,
    val cityId: String?,
    /** Price tier of the city: "patna", "bihar_other", "delhi_ncr" or "other". */
    val cityTier: String?,
    val profession: String?,
)

sealed interface AccountStatus {
    data class Registered(val account: Account) : AccountStatus
    data class NotRegistered(val googleName: String?) : AccountStatus
    data object NoNetwork : AccountStatus
    data class Error(val reason: String) : AccountStatus
}

/** A city from the server's list. [group] is "bihar", "delhi_ncr" or "other". */
data class City(val id: String, val group: String, val nameEn: String, val nameHi: String)

/** What the person fills in on the profile screen. */
data class ProfileInput(val name: String, val cityId: String, val profession: String?)

/** Professions offered (analytics only, PRD R-PROF-1). Ids match the server. */
val Professions = listOf("job", "business", "farming", "student", "homemaker", "retired", "other")

sealed interface SaveResult {
    data class Saved(val account: Account) : SaveResult
    data object NoNetwork : SaveResult
    /** The server refused the input; [code] such as "invalid_name". */
    data class Rejected(val code: String) : SaveResult
    data class Failed(val reason: String) : SaveResult
}

/** Talks to our server about the signed-in person. Implemented in :app with :core:network. */
interface AccountGateway {
    suspend fun me(): AccountStatus
    /** null if the list could not be loaded. */
    suspend fun cities(): List<City>?
    suspend fun register(role: Role, language: String, consent: ConsentChoices, profile: ProfileInput): SaveResult
    /** Changes only what is given: a profile, a language, or both. */
    suspend fun update(profile: ProfileInput? = null, language: String? = null): SaveResult
}
