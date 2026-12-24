package com.vidhilok.app

import android.app.Application
import android.content.Context
import com.vidhilok.app.data.ApiAccountGateway
import com.vidhilok.app.data.ApiLibraryGateway
import com.vidhilok.app.data.ApiServicesGateway
import com.vidhilok.app.data.FirebaseGoogleAuthService
import com.vidhilok.app.update.AppUpdater
import com.vidhilok.core.network.AppReleases
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.home.LibraryGateway
import com.vidhilok.feature.home.ServicesGateway
import com.vidhilok.feature.onboarding.AccountGateway
import com.vidhilok.feature.onboarding.AuthService
import com.vidhilok.feature.onboarding.Role
import com.vidhilok.feature.onboarding.RoleDoor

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
    val accountGateway: AccountGateway by lazy { ApiAccountGateway(api, authService) { roleDoor.role } }
    val servicesGateway: ServicesGateway by lazy { ApiServicesGateway(api) }
    val libraryGateway: LibraryGateway by lazy { ApiLibraryGateway(api, appContext) }

    /** New versions of the app from our GitHub releases. */
    val updater: AppUpdater by lazy { AppUpdater(appContext, AppReleases(BuildConfig.RELEASES_REPO)) }

    /** Small on-phone flags for the interface (not account data). */
    private val uiFlags by lazy { appContext.getSharedPreferences("vidhilok_ui", Context.MODE_PRIVATE) }

    /** Devotee or Panditji, as chosen on the Welcome page. */
    val roleDoor = object : RoleDoor {
        override var role: Role?
            get() = uiFlags.getString("door", null)?.let { name -> Role.entries.firstOrNull { it.name == name } }
            set(value) { uiFlags.edit().putString("door", value?.name).apply() }
    }

    /** The approved Panditji has seen the welcome page. */
    var panditjiWelcomed: Boolean
        get() = uiFlags.getBoolean("panditji_welcomed", false)
        set(value) { uiFlags.edit().putBoolean("panditji_welcomed", value).apply() }

    /** Times the devotee tapped "Later" on the pop-up asking for name, mobile and city; it stops after 3. */
    var basicsLater: Int
        get() = uiFlags.getInt("basics_later", 0)
        set(value) { uiFlags.edit().putInt("basics_later", value).apply() }

    /** Show verse meanings in the reader. One choice for every book and page; remembered on the phone. */
    var showMeaning: Boolean
        get() = uiFlags.getBoolean("show_meaning", true)
        set(value) { uiFlags.edit().putBoolean("show_meaning", value).apply() }

    /** Last chapter opened per book (chapter-wise books such as Durga Saptashati), to continue from there. */
    fun lastChapter(bookId: String): Int = uiFlags.getInt("last_ch_$bookId", -1)
    fun setLastChapter(bookId: String, chapter: Int) { uiFlags.edit().putInt("last_ch_$bookId", chapter).apply() }

    /** The finished parts of a book with an index (each part's first section); null before any is recorded. */
    fun readParts(bookId: String): Set<Int>? =
        uiFlags.getStringSet("read_$bookId", null)?.mapNotNull { it.toIntOrNull() }?.toSet()
    fun setReadParts(bookId: String, parts: Set<Int>) { uiFlags.edit().putStringSet("read_$bookId", parts.map { it.toString() }.toSet()).apply() }

    /** The last book opened, for "Continue" on Home. */
    var lastBook: String?
        get() = uiFlags.getString("last_book", null)
        set(value) { uiFlags.edit().putString("last_book", value).apply() }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as VidhilokApp).container
