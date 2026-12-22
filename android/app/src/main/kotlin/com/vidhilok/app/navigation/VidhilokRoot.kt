package com.vidhilok.app.navigation

import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vidhilok.app.AppContainer
import com.vidhilok.app.BuildConfig
import com.vidhilok.feature.home.HomeError
import com.vidhilok.feature.home.HomeLoading
import com.vidhilok.feature.home.BookScreen
import com.vidhilok.feature.home.HomeUser
import com.vidhilok.feature.home.LibraryViewModel
import com.vidhilok.feature.home.MainScreen
import com.vidhilok.feature.home.PujaDetailScreen
import com.vidhilok.feature.home.PujaListScreen
import com.vidhilok.feature.home.ServicesViewModel
import com.vidhilok.feature.onboarding.Account
import com.vidhilok.feature.onboarding.CitiesUiState
import com.vidhilok.feature.onboarding.AccountStatus
import com.vidhilok.feature.onboarding.ConsentScreen
import com.vidhilok.feature.onboarding.LanguageScreen
import com.vidhilok.feature.onboarding.OnboardingPrefs
import com.vidhilok.feature.onboarding.OnboardingViewModel
import com.vidhilok.feature.onboarding.ProfileInput
import com.vidhilok.feature.onboarding.ProfileScreen
import com.vidhilok.feature.onboarding.Role
import com.vidhilok.feature.onboarding.RoleScreen
import com.vidhilok.feature.onboarding.SignInScreen
import com.vidhilok.feature.onboarding.SplashScreen
import com.vidhilok.feature.onboarding.WelcomeUiState

private object Routes {
    const val LANGUAGE = "language"
    const val ROLE = "role"
    const val CONSENT = "consent"
    const val SIGN_IN = "sign_in"
    const val HOME = "home"
    const val PROFILE_NEW = "profile_new"
    const val PROFILE_EDIT = "profile_edit"
    const val LANGUAGE_CHANGE = "language_change"
    const val PUJAS = "pujas"
    const val PUJA = "puja/{id}"
    fun puja(id: String) = "puja/$id"
    const val BOOK = "book/{id}"
    fun book(id: String) = "book/$id"
}

/** Current per-app language tag ("mai", "hi", "en"), or null if never chosen. */
private fun currentLanguageTag(): String? =
    AppCompatDelegate.getApplicationLocales().takeIf { !it.isEmpty }?.get(0)?.language

/** Where to resume, based on what is already saved. Signed-in people go Home, which sends
 *  them to the profile screen if their account does not exist yet. */
private fun startRoute(prefs: OnboardingPrefs, signedIn: Boolean): String = when {
    currentLanguageTag() == null -> Routes.LANGUAGE
    prefs.role == null -> Routes.ROLE
    prefs.consent == null -> Routes.CONSENT
    !signedIn -> Routes.SIGN_IN
    else -> Routes.HOME
}

@Composable
fun VidhilokRoot(container: AppContainer) {
    val vm: OnboardingViewModel = viewModel(
        factory = viewModelFactory {
            initializer { OnboardingViewModel(container.onboardingStore, container.authService, container.accountGateway) }
        },
    )
    // Survives the activity restart that happens when the language changes.
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val prefs by vm.prefs.collectAsStateWithLifecycle()

    val context = LocalContext.current
    // The full opening plays on the very first open only; later opens use the short one.
    val fullOpening = remember { !container.openingSeen }
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

    when {
        !splashDone -> SplashScreen(
            onFinished = { container.openingSeen = true; splashDone = true },
            full = fullOpening,
            reduceMotion = reduceMotion,
        )
        prefs == null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        else -> AppNavHost(container, vm, prefs!!)
    }
}

/** City name in the app's language ("hi"/"mai" use the Hindi name). */
private fun cityName(cities: CitiesUiState, id: String?): String? {
    val city = (cities as? CitiesUiState.Ready)?.cities?.firstOrNull { it.id == id } ?: return null
    return if (currentLanguageTag() == "hi" || currentLanguageTag() == "mai") city.nameHi else city.nameEn
}

private fun Account.toHomeUser(cities: CitiesUiState) = HomeUser(
    name = name,
    isPanditji = role == "panditji",
    pendingVerification = status == "pending",
    cityName = cityName(cities, cityId),
    cityTier = cityTier,
)

@Composable
private fun AppNavHost(container: AppContainer, vm: OnboardingViewModel, prefs: OnboardingPrefs) {
    val nav = rememberNavController()
    val servicesVm: ServicesViewModel = viewModel(
        factory = viewModelFactory { initializer { ServicesViewModel(container.servicesGateway) } },
    )
    val libraryVm: LibraryViewModel = viewModel(
        factory = viewModelFactory { initializer { LibraryViewModel(container.libraryGateway) } },
    )
    // Decide the first screen once; later steps navigate explicitly.
    val start = remember { startRoute(prefs, vm.isSignedIn) }
    val latestPrefs by vm.prefs.collectAsStateWithLifecycle()

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.LANGUAGE) {
            LanguageScreen(currentTag = currentLanguageTag()) { tag ->
                // Move on first, then switch the language. Switching restarts the screen, and the
                // restart restores the screens in place at that moment: if the language screen were
                // still on top, the person would land back on it and have to choose again.
                nav.next(Routes.ROLE)
                applyLanguage(tag)
            }
        }
        composable(Routes.ROLE) {
            RoleScreen(initial = latestPrefs?.role) { role ->
                vm.chooseRole(role)
                nav.next(Routes.CONSENT)
            }
        }
        composable(Routes.CONSENT) {
            ConsentScreen(role = latestPrefs?.role ?: Role.DEVOTEE) { consent ->
                vm.acceptConsent(consent)
                if (vm.isSignedIn) nav.navigate(Routes.HOME) { popUpTo(0) } else nav.next(Routes.SIGN_IN)
            }
        }
        composable(Routes.SIGN_IN) {
            val state by vm.signIn.collectAsStateWithLifecycle()
            SignInScreen(
                state = state,
                onSignIn = vm::signInWithGoogle,
                onDone = {
                    vm.consumeSignInDone()
                    nav.navigate(Routes.HOME) { popUpTo(0) }
                },
            )
        }
        composable(Routes.HOME) {
            val state by vm.welcome.collectAsStateWithLifecycle()
            val cities by vm.cities.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.loadWelcome(currentLanguageTag()); vm.loadCities() }
            val ready = state as? WelcomeUiState.Ready
            LaunchedEffect(ready) {
                if (ready?.account is AccountStatus.NotRegistered) nav.navigate(Routes.PROFILE_NEW) { popUpTo(0) }
            }
            val signOut = { vm.signOut { nav.navigate(Routes.SIGN_IN) { popUpTo(0) } } }
            when (val account = ready?.account) {
                null, is AccountStatus.NotRegistered -> HomeLoading()
                is AccountStatus.Registered -> MainScreen(
                    library = libraryVm.books.collectAsStateWithLifecycle().value,
                    onLoadLibrary = { libraryVm.loadBooks() },
                    onOpenBook = { nav.next(Routes.book(it)) },
                    user = account.account.toHomeUser(cities),
                    onOpenPujas = { nav.next(Routes.PUJAS) },
                    onEditProfile = { nav.next(Routes.PROFILE_EDIT) },
                    onChangeLanguage = { nav.next(Routes.LANGUAGE_CHANGE) },
                    onSignOut = signOut,
                    appVersion = BuildConfig.VERSION_NAME,
                )
                else -> HomeError(
                    noNetwork = account == AccountStatus.NoNetwork,
                    onRetry = { vm.loadWelcome(currentLanguageTag()) },
                    onSignOut = signOut,
                )
            }
        }
        composable(Routes.PUJAS) {
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            val cities by vm.cities.collectAsStateWithLifecycle()
            val account = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered)?.account
            val services by servicesVm.state.collectAsStateWithLifecycle()
            PujaListScreen(
                state = services,
                cityName = cityName(cities, account?.cityId),
                onLoad = { servicesVm.load(account?.cityTier) },
                onBack = { nav.popBackStack() },
                onOpen = { nav.next(Routes.puja(it)) },
            )
        }
        composable(Routes.PUJA) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            val cities by vm.cities.collectAsStateWithLifecycle()
            val account = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered)?.account
            PujaDetailScreen(
                service = servicesVm.find(id),
                cityName = cityName(cities, account?.cityId),
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.BOOK) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val book by libraryVm.book.collectAsStateWithLifecycle()
            LaunchedEffect(id) { libraryVm.openBook(id) }
            // The meaning choice is shared by every book and kept for next time.
            var showMeaning by remember { mutableStateOf(container.showMeaning) }
            BookScreen(
                state = book,
                onRetry = { libraryVm.openBook(id) },
                onBack = { nav.popBackStack() },
                showMeaning = showMeaning,
                onShowMeaningChange = { showMeaning = it; container.showMeaning = it },
            )
        }
        composable(Routes.LANGUAGE_CHANGE) {
            LanguageScreen(currentTag = currentLanguageTag()) { tag ->
                // Leave this screen first, so the app reopens on Home in the new language.
                nav.popBackStack()
                if (tag != currentLanguageTag()) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }
            }
        }
        composable(Routes.PROFILE_NEW) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val save by vm.save.collectAsStateWithLifecycle()
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            val googleName = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.NotRegistered)?.googleName
                ?: (welcome as? WelcomeUiState.Ready)?.googleName
            val consent = latestPrefs?.consent
            ProfileScreen(
                initial = null,
                suggestedName = googleName,
                askProfession = latestPrefs?.role == Role.DEVOTEE && consent?.professionAnalytics == true,
                cities = cities,
                save = save,
                onLoadCities = vm::loadCities,
                onSave = { vm.saveProfile(it, currentLanguageTag() ?: "mai", isEdit = false) },
                onSaved = {
                    vm.consumeSaved()
                    nav.navigate(Routes.HOME) { popUpTo(0) }
                },
            )
        }
        composable(Routes.PROFILE_EDIT) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val save by vm.save.collectAsStateWithLifecycle()
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            val account = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered)?.account
            if (account == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                ProfileScreen(
                    initial = ProfileInput(account.name.orEmpty(), account.cityId.orEmpty(), account.profession),
                    suggestedName = null,
                    askProfession = account.role == "devotee" &&
                        (account.profession != null || latestPrefs?.consent?.professionAnalytics == true),
                    cities = cities,
                    save = save,
                    onLoadCities = vm::loadCities,
                    onSave = { vm.saveProfile(it, currentLanguageTag() ?: "mai", isEdit = true) },
                    onSaved = {
                        vm.consumeSaved()
                        nav.popBackStack()
                    },
                )
            }
        }
    }
}

/** Sets the language for the whole app, whatever the phone's own language is. Android
 *  remembers it and restarts the screen in it; nothing happens if it is already set. */
private fun applyLanguage(tag: String) {
    if (tag != currentLanguageTag()) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

private fun NavHostController.next(route: String) = navigate(route) { launchSingleTop = true }
