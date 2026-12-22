package com.vidhilok.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vidhilok.feature.onboarding.ConsentChoices
import com.vidhilok.feature.onboarding.OnboardingPrefs
import com.vidhilok.feature.onboarding.OnboardingStore
import com.vidhilok.feature.onboarding.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "onboarding")

/** Saves onboarding progress (role, consent) on the phone with Jetpack DataStore. */
class DataStoreOnboardingStore(private val context: Context) : OnboardingStore {

    private object Keys {
        val role = stringPreferencesKey("role")
        val consentVersion = stringPreferencesKey("consent_version")
        val consentAt = longPreferencesKey("consent_at")
        val reminders = booleanPreferencesKey("consent_reminders")
        val profession = booleanPreferencesKey("consent_profession")
        val analytics = booleanPreferencesKey("consent_analytics")
        val adult = booleanPreferencesKey("is_adult")
    }

    override val prefs: Flow<OnboardingPrefs> = context.onboardingDataStore.data.map { it.toPrefs() }

    override suspend fun setRole(role: Role) {
        context.onboardingDataStore.edit { it[Keys.role] = role.name }
    }

    override suspend fun setConsent(consent: ConsentChoices) {
        context.onboardingDataStore.edit {
            it[Keys.consentVersion] = consent.noticeVersion
            it[Keys.consentAt] = consent.acceptedAtMillis
            it[Keys.reminders] = consent.reminders
            it[Keys.profession] = consent.professionAnalytics
            it[Keys.analytics] = consent.appAnalytics
            it[Keys.adult] = consent.isAdult
        }
    }

    override suspend fun clear() {
        context.onboardingDataStore.edit { it.clear() }
    }

    private fun Preferences.toPrefs(): OnboardingPrefs {
        val role = this[Keys.role]?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        val version = this[Keys.consentVersion]
        val consent = if (version == null) null else ConsentChoices(
            reminders = this[Keys.reminders] ?: false,
            professionAnalytics = this[Keys.profession] ?: false,
            appAnalytics = this[Keys.analytics] ?: false,
            isAdult = this[Keys.adult] ?: false,
            noticeVersion = version,
            acceptedAtMillis = this[Keys.consentAt] ?: 0L,
        )
        return OnboardingPrefs(role = role, consent = consent)
    }
}
