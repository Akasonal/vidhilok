package com.vidhilok.app

import android.app.Application
import android.content.Context
import com.vidhilok.app.data.ApiAccountGateway
import com.vidhilok.app.data.ApiLibraryGateway
import com.vidhilok.app.data.ApiServicesGateway
import com.vidhilok.app.data.DataStoreOnboardingStore
import com.vidhilok.app.data.FirebaseGoogleAuthService
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.home.LibraryGateway
import com.vidhilok.feature.home.ServicesGateway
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
    val servicesGateway: ServicesGateway by lazy { ApiServicesGateway(api) }
    val libraryGateway: LibraryGateway by lazy { ApiLibraryGateway(api, appContext) }

    /** Small on-phone flags for the interface (not account data). */
    private val uiFlags by lazy { appContext.getSharedPreferences("vidhilok_ui", Context.MODE_PRIVATE) }

    /** True once the full opening has been shown; later opens use the short version. */
    var openingSeen: Boolean
        get() = uiFlags.getBoolean("opening_seen", false)
        set(value) { uiFlags.edit().putBoolean("opening_seen", value).apply() }

    /** Show verse meanings in the reader. One choice for every book and page; remembered on the phone. */
    var showMeaning: Boolean
        get() = uiFlags.getBoolean("show_meaning", true)
        set(value) { uiFlags.edit().putBoolean("show_meaning", value).apply() }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as VidhilokApp).container
