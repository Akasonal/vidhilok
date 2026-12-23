package com.vidhilok.app

import android.app.Application
import android.content.Context
import com.vidhilok.app.data.ApiAccountGateway
import com.vidhilok.app.data.ApiLibraryGateway
import com.vidhilok.app.data.ApiServicesGateway
import com.vidhilok.app.data.FirebaseGoogleAuthService
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.home.LibraryGateway
import com.vidhilok.feature.home.ServicesGateway
import com.vidhilok.feature.onboarding.AccountGateway
import com.vidhilok.feature.onboarding.AuthService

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
    val authService: AuthService by lazy { FirebaseGoogleAuthService(appContext) }
    val accountGateway: AccountGateway by lazy { ApiAccountGateway(api, authService) }
    val servicesGateway: ServicesGateway by lazy { ApiServicesGateway(api) }
    val libraryGateway: LibraryGateway by lazy { ApiLibraryGateway(api, appContext) }

    /** Small on-phone flags for the interface (not account data). */
    private val uiFlags by lazy { appContext.getSharedPreferences("vidhilok_ui", Context.MODE_PRIVATE) }

    /** Show verse meanings in the reader. One choice for every book and page; remembered on the phone. */
    var showMeaning: Boolean
        get() = uiFlags.getBoolean("show_meaning", true)
        set(value) { uiFlags.edit().putBoolean("show_meaning", value).apply() }

    /** Last chapter opened per book (chapter-wise books such as Durga Saptashati), to continue from there. */
    fun lastChapter(bookId: String): Int = uiFlags.getInt("last_ch_$bookId", -1)
    fun setLastChapter(bookId: String, chapter: Int) { uiFlags.edit().putInt("last_ch_$bookId", chapter).apply() }

    /** The last book opened, for "Continue" on Home. */
    var lastBook: String?
        get() = uiFlags.getString("last_book", null)
        set(value) { uiFlags.edit().putString("last_book", value).apply() }

    /** Home's day covers have shown, once, that they can be swiped. */
    var swipeHintSeen: Boolean
        get() = uiFlags.getBoolean("swipe_hint_seen", false)
        set(value) { uiFlags.edit().putBoolean("swipe_hint_seen", value).apply() }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as VidhilokApp).container
