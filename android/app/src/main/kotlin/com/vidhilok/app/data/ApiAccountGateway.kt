package com.vidhilok.app.data

import com.vidhilok.core.network.ApiException
import com.vidhilok.core.network.ConsentDto
import com.vidhilok.core.network.MeResponse
import com.vidhilok.core.network.MeUser
import com.vidhilok.core.network.RegisterRequest
import com.vidhilok.core.network.UpdateMeRequest
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.onboarding.Account
import com.vidhilok.feature.onboarding.AccountGateway
import com.vidhilok.feature.onboarding.AccountStatus
import com.vidhilok.feature.onboarding.AuthService
import com.vidhilok.feature.onboarding.City
import com.vidhilok.feature.onboarding.ConsentChoices
import com.vidhilok.feature.onboarding.ProfileInput
import com.vidhilok.feature.onboarding.Role
import com.vidhilok.feature.onboarding.SaveResult
import java.io.IOException

/**
 * Talks to the Vidhilok server about the signed-in person, using the Firebase login token.
 * [door]: the role the person is using the app as, once chosen.
 */
class ApiAccountGateway(
    private val api: VidhilokApi,
    private val auth: AuthService,
    private val door: () -> Role?,
) : AccountGateway {

    @Volatile private var cachedCities: List<City>? = null

    override suspend fun me(): AccountStatus = try {
        val me = withToken { api.me(it, doorName()) }
        val user = me.user
        if (me.registered && user != null) AccountStatus.Registered(user.toAccount())
        else AccountStatus.NotRegistered(me.googleName)
    } catch (e: ApiException) {
        AccountStatus.Error(e.code ?: "http_${e.status}")
    } catch (e: NotSignedIn) {
        AccountStatus.Error("not_signed_in")
    } catch (e: IOException) {
        AccountStatus.NoNetwork
    }

    override suspend fun cities(): List<City>? {
        cachedCities?.let { return it }
        return try {
            api.cities().cities
                .map { City(id = it.id, group = it.group, nameEn = it.name.en, nameHi = it.name.hi) }
                .also { cachedCities = it }
        } catch (e: IOException) {
            null
        }
    }

    override suspend fun register(
        role: Role,
        language: String,
        consent: ConsentChoices,
        profile: ProfileInput,
        skipDetails: Boolean,
    ): SaveResult = save {
        // When skipping, blank details are not sent at all, so the server does not reject them.
        fun String.orSkip(): String? = if (skipDetails) ifBlank { null } else this
        val request = RegisterRequest(
            role = role.name.lowercase(),
            language = language,
            name = profile.name.orSkip(),
            city = profile.cityId.orSkip(),
            phone = profile.phone.orSkip(),
            gender = if (skipDetails) profile.gender else profile.gender.orEmpty(),
            birthYear = if (skipDetails) profile.birthYear else profile.birthYear ?: 0,
            nativePlace = profile.nativePlace.orSkip(),
            gotra = profile.gotra.ifBlank { null },
            profession = profile.profession,
            consent = ConsentDto(
                reminders = consent.reminders,
                professionAnalytics = consent.professionAnalytics,
                appAnalytics = consent.appAnalytics,
                noticeVersion = consent.noticeVersion,
                acceptedAt = consent.acceptedAtMillis,
            ),
            skipDetails = if (skipDetails) true else null,
        )
        try {
            withToken { api.register(it, request) }
        } catch (e: ApiException) {
            // Already registered (e.g. app reinstalled): load the account. Its role may be the other one,
            // since an email is a devotee or a Panditji, never both; the caller compares.
            if (e.code == "already_registered" || e.code == "other_role") withToken { api.me(it, role.name.lowercase()) } else throw e
        }
    }

    override suspend fun update(profile: ProfileInput?, language: String?): SaveResult = save {
        withToken {
            api.updateMe(
                it,
                UpdateMeRequest(
                    name = profile?.name,
                    city = profile?.cityId,
                    profession = profile?.profession,
                    language = language,
                    phone = profile?.phone,
                    gender = profile?.gender,
                    birthYear = profile?.birthYear,
                    nativePlace = profile?.nativePlace,
                    // Sent as "" to clear it; the server stores no gotra then.
                    gotra = profile?.gotra,
                ),
                doorName(),
            )
        }
    }

    override suspend fun updateBasics(name: String?, phone: String?, cityId: String?): SaveResult = save {
        withToken { api.updateMe(it, UpdateMeRequest(name = name, phone = phone, city = cityId), doorName()) }
    }

    private fun doorName() = door()?.name?.lowercase()

    private suspend fun save(block: suspend () -> MeResponse): SaveResult = try {
        val user = block().user
        if (user != null) SaveResult.Saved(user.toAccount()) else SaveResult.Failed("no_user")
    } catch (e: ApiException) {
        if (e.status == 400) SaveResult.Rejected(e.code ?: "invalid") else SaveResult.Failed(e.code ?: "http_${e.status}")
    } catch (e: NotSignedIn) {
        SaveResult.Failed("not_signed_in")
    } catch (e: IOException) {
        SaveResult.NoNetwork
    }

    /** Runs [call] with the login token; if the token just expired, refreshes it once and retries. */
    private suspend fun <T> withToken(call: suspend (String) -> T): T {
        val token = auth.idToken() ?: throw NotSignedIn()
        return try {
            call(token)
        } catch (e: ApiException) {
            if (e.status != 401) throw e
            call(auth.idToken(forceRefresh = true) ?: throw NotSignedIn())
        }
    }

    private class NotSignedIn : Exception()

    private fun MeUser.toAccount() = Account(
        role = role,
        status = status,
        language = language,
        name = name,
        cityId = city,
        cityTier = cityTier,
        profession = profession,
        phone = phone,
        email = email,
        gender = gender,
        birthYear = birthYear,
        nativePlace = nativePlace,
        gotra = gotra,
        complete = complete,
        bothRoles = bothRoles,
    )
}
