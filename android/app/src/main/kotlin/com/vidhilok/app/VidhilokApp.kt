package com.vidhilok.app

import android.app.Application
import android.content.Context
import com.vidhilok.app.data.ApiAccountGateway
import com.vidhilok.app.data.DataStoreOnboardingStore
import com.vidhilok.app.data.FirebaseGoogleAuthService
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.onboarding.AccountGateway
import com.vidhilok.feature.onboarding.AuthService
import com.vidhilok.feature.onboarding.OnboardingStore

class VidhilokApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/**
 * Creates and holds the app's shared objects (one of each), so screens receive them
 * instead of building their own. Simple manual dependency injection.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val api: VidhilokApi by lazy { VidhilokApi(BuildConfig.API_BASE_URL) }
    val onboardingStore: OnboardingStore by lazy { DataStoreOnboardingStore(appContext) }
    val authService: AuthService by lazy { FirebaseGoogleAuthService(appContext) }
    val accountGateway: AccountGateway by lazy { ApiAccountGateway(api, authService) }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as VidhilokApp).container
