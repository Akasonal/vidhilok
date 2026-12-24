package com.vidhilok.feature.onboarding

import android.content.Context

/** The two roles a person can join as. One email has one role (PRD R-ROLE-1). */
enum class Role { DEVOTEE, PANDITJI }

/** What the person agreed to on the profile screen (PRD R-CONSENT-1). Age comes from the birth year. */
data class ConsentChoices(
    val reminders: Boolean,
    val professionAnalytics: Boolean,
    val appAnalytics: Boolean,
    val noticeVersion: String,
    val acceptedAtMillis: Long,
)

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
    val email: String?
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
    val phone: String?,
    val email: String?,
    /** "female", "male" or "other". */
    val gender: String?,
    val birthYear: Int?,
    /** Where the family comes from (village or town, district), as the person wrote it. */
    val nativePlace: String?,
    val gotra: String?,
    /** False until every required field is filled; the app then asks for the rest. */
    val complete: Boolean,
    /** This login may use the app as a devotee and as a Panditji (decided by the server). */
    val bothRoles: Boolean = false,
) {
    val asRole: Role get() = if (role == "panditji") Role.PANDITJI else Role.DEVOTEE

    fun toProfileInput() = ProfileInput(
        name = name.orEmpty(),
        cityId = cityId.orEmpty(),
        profession = profession,
        phone = phone.orEmpty(),
        gender = gender,
        birthYear = birthYear,
        nativePlace = nativePlace.orEmpty(),
        gotra = gotra.orEmpty(),
    )
}

sealed interface AccountStatus {
    data class Registered(val account: Account) : AccountStatus
    /** The person came in as one role, but this email already belongs to the other one: [account]. */
    data class OtherRole(val account: Account) : AccountStatus
    data class NotRegistered(val googleName: String?) : AccountStatus
    data object NoNetwork : AccountStatus
    data class Error(val reason: String) : AccountStatus
}

/** A city from the server's list. [group] is "bihar", "delhi_ncr" or "other". */
data class City(val id: String, val group: String, val nameEn: String, val nameHi: String)

/** What the person fills in on the profile screen. Gotra and profession are optional. */
data class ProfileInput(
    val name: String,
    val cityId: String,
    val profession: String?,
    val phone: String,
    val gender: String?,
    val birthYear: Int?,
    val nativePlace: String,
    val gotra: String,
)

/** Professions offered (analytics only, PRD R-PROF-1). Ids match the server. */
val Professions = listOf("job", "business", "farming", "student", "homemaker", "retired", "other")

/** Genders offered. Ids match the server. */
val Genders = listOf("female", "male", "other")

sealed interface SaveResult {
    data class Saved(val account: Account) : SaveResult
    data object NoNetwork : SaveResult
    /** The server refused the input; [code] such as "invalid_phone". */
    data class Rejected(val code: String) : SaveResult
    data class Failed(val reason: String) : SaveResult
}

/** The role chosen on the Welcome page, remembered on the phone. Implemented in :app. */
interface RoleDoor {
    var role: Role?
}

/** Talks to our server about the signed-in person. Implemented in :app with :core:network. */
interface AccountGateway {
    suspend fun me(): AccountStatus
    /** null if the list could not be loaded. */
    suspend fun cities(): List<City>?
    /**
     * Creates the account. With [skipDetails] ("Skip for now") blank or missing details are left out
     * and filled in later from the profile.
     */
    suspend fun register(
        role: Role,
        language: String,
        consent: ConsentChoices,
        profile: ProfileInput,
        skipDetails: Boolean = false,
    ): SaveResult
    /** Changes only what is given: a profile, a language, or both. */
    suspend fun update(profile: ProfileInput? = null, language: String? = null): SaveResult
    /** Saves only the fields given (the pop-up after login); null fields are left as they are. */
    suspend fun updateBasics(name: String?, phone: String?, cityId: String?): SaveResult = SaveResult.Failed("unsupported")
}
