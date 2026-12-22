package com.vidhilok.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidhilok.core.designsystem.VidhilokTheme
import com.vidhilok.feature.home.BookScreen
import com.vidhilok.feature.home.HomeUser
import com.vidhilok.feature.home.LibraryViewModel
import com.vidhilok.feature.home.MainScreen
import com.vidhilok.feature.home.MainTab
import com.vidhilok.feature.home.PujaDetailScreen
import com.vidhilok.feature.home.PujaListScreen
import com.vidhilok.feature.home.ServicesState
import com.vidhilok.feature.home.ServicesViewModel
import com.vidhilok.feature.home.MithilaScreen
import com.vidhilok.feature.onboarding.CitiesUiState
import com.vidhilok.feature.onboarding.LanguageScreen
import com.vidhilok.feature.onboarding.ProfileScreen
import com.vidhilok.feature.onboarding.SaveUiState
import com.vidhilok.feature.onboarding.SignInUiState
import com.vidhilok.feature.onboarding.WelcomeScreen

/**
 * Debug only. Shows one screen with sample data so designs can be checked on an emulator
 * without signing in. Prices come from the live public price list.
 *
 *   adb shell am start -n com.vidhilok.app/.DesignPreviewActivity --es screen home
 *   screens: welcome, signup, home, panchang, bookings, library, profile, mithila, pujas, puja, book:<id>, language
 */
class DesignPreviewActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val screen = intent.getStringExtra("screen") ?: "home"
        val vm = ServicesViewModel(appContainer.servicesGateway)
        val lib = LibraryViewModel(appContainer.libraryGateway)
        val user = HomeUser(name = "Akhil", isPanditji = false, pendingVerification = false, cityName = "Patna", cityTier = "patna")
        setContent {
            VidhilokTheme {
                when {
                    screen == "welcome" -> WelcomeScreen("mai", {}, SignInUiState.Idle, {}, {}, reduceMotion = false)
                    screen == "signup" -> ProfileScreen(
                        initial = null, isNew = true, isDevotee = true, suggestedName = "Akhil", email = "name@example.com",
                        cities = CitiesUiState.Loading, save = SaveUiState.Idle, onLoadCities = {}, onSave = { _, _, _ -> }, onSaved = {},
                    )
                    screen == "language" -> LanguageScreen(currentTag = "mai") {}
                    screen == "mithila" -> {
                        val books by lib.books.collectAsStateWithLifecycle()
                        MithilaScreen(books, onLoadLibrary = { lib.loadBooks() }, onOpenBook = {}, onBack = {})
                    }
                    screen.startsWith("book") -> {
                        val book by lib.book.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { lib.openBook(screen.substringAfter(":", "hanuman-chalisa")) }
                        BookScreen(book, onRetry = {}, onBack = {})
                    }
                    screen == "pujas" || screen == "puja" -> {
                        val state by vm.state.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { vm.load("patna") }
                        if (screen == "pujas") {
                            PujaListScreen(state, "Patna", onLoad = {}, onBack = {}, onOpen = {})
                        } else if (state is ServicesState.Ready) {
                            PujaDetailScreen(vm.find("griha-pravesh"), "Patna", onBack = {})
                        }
                    }
                    else -> {
                        val tab = remember { MainTab.entries.firstOrNull { it.name.equals(screen, true) } ?: MainTab.HOME }
                        val books by lib.books.collectAsStateWithLifecycle()
                        MainScreen(
                            user, onOpenPujas = {}, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {},
                            appVersion = BuildConfig.VERSION_NAME, library = books, onLoadLibrary = { lib.loadBooks() },
                            onOpenBook = {}, onOpenMithila = {}, initialTab = tab,
                        )
                    }
                }
            }
        }
    }
}
