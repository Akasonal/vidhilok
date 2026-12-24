package com.vidhilok.app.navigation

import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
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
import com.vidhilok.app.update.UpdatePrompt
import com.vidhilok.feature.home.BookScreen
import com.vidhilok.feature.home.HomeError
import com.vidhilok.feature.home.HomeLoading
import com.vidhilok.feature.home.HomeUser
import com.vidhilok.feature.home.LibraryViewModel
import com.vidhilok.feature.home.MainScreen
import com.vidhilok.feature.home.MithilaScreen
import com.vidhilok.feature.home.PanditApp
import com.vidhilok.feature.home.PujaDetailScreen
import com.vidhilok.feature.home.PujaListScreen
import com.vidhilok.feature.home.ServicesViewModel
import com.vidhilok.feature.onboarding.Account
import com.vidhilok.feature.onboarding.AccountStatus
import com.vidhilok.feature.onboarding.CitiesUiState
import com.vidhilok.feature.onboarding.LanguageScreen
import com.vidhilok.feature.onboarding.OnboardingViewModel
import com.vidhilok.feature.onboarding.OtherRoleScreen
import com.vidhilok.feature.onboarding.PanditjiJoinScreen
import com.vidhilok.feature.onboarding.PanditjiPhoto
import com.vidhilok.feature.onboarding.ProfileScreen
import com.vidhilok.feature.onboarding.Role
import com.vidhilok.feature.onboarding.WelcomeScreen
import com.vidhilok.feature.onboarding.WelcomeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val PROFILE_NEW = "profile_new"
    const val PANDITJI_JOIN = "panditji_join"
    const val EXPLORE = "explore"
    const val PROFILE_COMPLETE = "profile_complete"
    const val PROFILE_EDIT = "profile_edit"
    const val LANGUAGE_CHANGE = "language_change"
    const val PUJAS = "pujas"
    const val PUJA = "puja/{id}"
    fun puja(id: String) = "puja/$id"
    const val BOOK = "book/{id}"
    fun book(id: String) = "book/$id"
    const val MITHILA = "mithila"
}

/** Current per-app language tag ("mai", "hi", "en"), or null if never chosen. */
private fun currentLanguageTag(): String? =
    AppCompatDelegate.getApplicationLocales().takeIf { !it.isEmpty }?.get(0)?.language

/**
 * Signed-out people see the Welcome page and choose their door: devotee or Panditji. Signed-in
 * people go straight Home, which is a different app for each. One email is one role: an account of
 * the other role gets a page that says so. Home sends a new devotee to the profile page and a new
 * Panditji to the three joining steps. Android's own launch splash covers app start.
 */
@Composable
fun VidhilokRoot(container: AppContainer) {
    val vm: OnboardingViewModel = viewModel(
        factory = viewModelFactory { initializer { OnboardingViewModel(container.authService, container.accountGateway, container.roleDoor) } },
    )
    AppNavHost(container, vm)
    if (!BuildConfig.DEBUG) UpdatePrompt(container.updater)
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
    email = email,
    phone = phone,
    gender = gender,
    birthYear = birthYear,
    nativePlace = nativePlace,
    gotra = gotra,
    bothRoles = bothRoles,
)

@Composable
private fun AppNavHost(container: AppContainer, vm: OnboardingViewModel) {
    val nav = rememberNavController()
    val servicesVm: ServicesViewModel = viewModel(
        factory = viewModelFactory { initializer { ServicesViewModel(container.servicesGateway) } },
    )
    val libraryVm: LibraryViewModel = viewModel(
        factory = viewModelFactory { initializer { LibraryViewModel(container.libraryGateway) } },
    )
    val context = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    // Decide the first screen once; later steps navigate explicitly.
    val start = remember { if (vm.isSignedIn) Routes.HOME else Routes.WELCOME }
    val registered = { (vm.welcome.value as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered }

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.WELCOME) {
            val state by vm.signIn.collectAsStateWithLifecycle()
            val systemLang = LocalConfiguration.current.locales[0].language
            WelcomeScreen(
                currentTag = currentLanguageTag() ?: systemLang.takeIf { it == "hi" || it == "mai" } ?: "en",
                // Switching restarts the screen in the new language; the Welcome page stays where it is.
                onLanguage = ::applyLanguage,
                initialRole = vm.chosenRole ?: Role.DEVOTEE,
                state = state,
                onSignIn = vm::signInWithGoogle,
                onLookAround = { nav.next(Routes.EXPLORE) },
                onDone = {
                    vm.consumeSignInDone()
                    nav.navigate(Routes.HOME) { popUpTo(0) }
                },
                reduceMotion = reduceMotion,
            )
        }
        composable(Routes.HOME) {
            val state by vm.welcome.collectAsStateWithLifecycle()
            val cities by vm.cities.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.loadWelcome(currentLanguageTag()); vm.loadCities() }
            val account = (state as? WelcomeUiState.Ready)?.account
            val signOut = { PanditjiPhoto.delete(context); vm.signOut { nav.navigate(Routes.WELCOME) { popUpTo(0) } } }
            LaunchedEffect(account) {
                when {
                    account is AccountStatus.NotRegistered -> when (vm.chosenRole) {
                        Role.DEVOTEE -> nav.navigate(Routes.PROFILE_NEW) { popUpTo(0) }
                        Role.PANDITJI -> nav.navigate(Routes.PANDITJI_JOIN) { popUpTo(0) }
                        // Signed in with an earlier version, which asked for the role later: choose the door first.
                        null -> signOut()
                    }
                    // Incomplete profiles are asked for the rest, unless the person tapped "Skip for now".
                    account is AccountStatus.Registered && account.account.mustComplete(vm) ->
                        nav.navigate(Routes.PROFILE_COMPLETE) { popUpTo(0) }
                }
            }
            when (account) {
                null, is AccountStatus.NotRegistered -> HomeLoading()
                is AccountStatus.OtherRole -> OtherRoleScreen(
                    account.account,
                    onOpenAccount = { vm.useRole(account.account.asRole, currentLanguageTag()) },
                    onOtherEmail = signOut,
                )
                is AccountStatus.Registered -> if (account.account.mustComplete(vm)) {
                    HomeLoading()
                } else if (account.account.asRole == Role.PANDITJI) {
                    var welcomed by remember { mutableStateOf(container.panditjiWelcomed) }
                    PanditApp(
                        user = account.account.toHomeUser(cities),
                        library = libraryVm.books.collectAsStateWithLifecycle().value,
                        onLoadLibrary = { libraryVm.loadBooks() },
                        onOpenBook = { container.lastBook = it; nav.next(Routes.book(it)) },
                        onOpenMithila = { nav.next(Routes.MITHILA) },
                        onJoin = {},
                        onEditProfile = { nav.next(Routes.PROFILE_EDIT) },
                        onChangeLanguage = { nav.next(Routes.LANGUAGE_CHANGE) },
                        onSignOut = signOut,
                        appVersion = BuildConfig.VERSION_NAME,
                        photo = panditjiPhoto(),
                        welcomed = welcomed,
                        onWelcomed = { welcomed = true; container.panditjiWelcomed = true },
                        onSwitchRole = { vm.useRole(Role.DEVOTEE, currentLanguageTag()) },
                        lastBook = container.lastBook,
                        lastChapterOf = container::lastChapter,
                    )
                } else {
                    val tier = account.account.cityTier
                    LaunchedEffect(tier) { servicesVm.load(tier) }
                    MainScreen(
                        library = libraryVm.books.collectAsStateWithLifecycle().value,
                        onLoadLibrary = { libraryVm.loadBooks() },
                        onOpenBook = { container.lastBook = it; nav.next(Routes.book(it)) },
                        onOpenMithila = { nav.next(Routes.MITHILA) },
                        lastBook = container.lastBook,
                        lastChapterOf = container::lastChapter,
                        user = account.account.toHomeUser(cities),
                        services = servicesVm.state.collectAsStateWithLifecycle().value,
                        onOpenPujas = { nav.next(Routes.PUJAS) },
                        onOpenPuja = { nav.next(Routes.puja(it)) },
                        onEditProfile = { nav.next(Routes.PROFILE_EDIT) },
                        onChangeLanguage = { nav.next(Routes.LANGUAGE_CHANGE) },
                        onSignOut = signOut,
                        onSwitchRole = { vm.useRole(Role.PANDITJI, currentLanguageTag()) },
                        appVersion = BuildConfig.VERSION_NAME,
                    )
                }
                else -> HomeError(
                    noNetwork = account == AccountStatus.NoNetwork,
                    onRetry = { vm.loadWelcome(currentLanguageTag()) },
                    onSignOut = signOut,
                )
            }
        }
        composable(Routes.PUJAS) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val account = registered()?.account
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
            val cities by vm.cities.collectAsStateWithLifecycle()
            PujaDetailScreen(
                service = servicesVm.find(id),
                cityName = cityName(cities, registered()?.account?.cityId),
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
                lastChapter = container.lastChapter(id),
                onChapterOpened = { container.setLastChapter(id, it) },
                readParts = remember(id) { container.readParts(id) },
                onReadPartsChange = { container.setReadParts(id, it) },
                senderName = registered()?.account?.name,
            )
        }
        composable(Routes.MITHILA) {
            val books by libraryVm.books.collectAsStateWithLifecycle()
            MithilaScreen(
                library = books,
                onLoadLibrary = { libraryVm.loadBooks() },
                onOpenBook = { container.lastBook = it; nav.next(Routes.book(it)) },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.LANGUAGE_CHANGE) {
            LanguageScreen(currentTag = currentLanguageTag()) { tag ->
                // Leave this screen first, so the app reopens on Home in the new language.
                nav.popBackStack()
                applyLanguage(tag)
            }
        }
        composable(Routes.PROFILE_NEW) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val save by vm.save.collectAsStateWithLifecycle()
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            val googleName = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.NotRegistered)?.googleName
                ?: (welcome as? WelcomeUiState.Ready)?.googleName
            ProfileScreen(
                initial = null,
                isNew = true,
                isDevotee = true,
                suggestedName = googleName,
                email = vm.googleEmail,
                cities = cities,
                save = save,
                onLoadCities = vm::loadCities,
                onSave = { input, role, consent -> vm.saveProfile(input, currentLanguageTag() ?: "mai", role, consent) },
                onSkip = { input, role, consent -> vm.skipDetails(input, currentLanguageTag() ?: "mai", role, consent) },
                onSaved = {
                    vm.consumeSaved()
                    nav.navigate(Routes.HOME) { popUpTo(0) }
                },
            )
        }
        // Three short steps: details, photo, phone. The server marks the account "pending" until the team approves it.
        composable(Routes.PANDITJI_JOIN) {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val save by vm.save.collectAsStateWithLifecycle()
            val welcome by vm.welcome.collectAsStateWithLifecycle()
            PanditjiJoinScreen(
                suggestedName = (welcome as? WelcomeUiState.Ready)?.googleName,
                email = vm.googleEmail,
                cities = cities,
                save = save,
                onLoadCities = vm::loadCities,
                // Gender and native place are not asked here, so the profile is saved as "to be completed".
                onSend = { input, consent -> vm.skipDetails(input, currentLanguageTag() ?: "mai", Role.PANDITJI, consent) },
                onSaved = {
                    vm.consumeSaved()
                    nav.navigate(Routes.HOME) { popUpTo(0) }
                },
                onLeave = { PanditjiPhoto.delete(context); vm.signOut { nav.navigate(Routes.WELCOME) { popUpTo(0) } } },
            )
        }
        // Looking around before joining: Panchang and Pothi are open, bookings are samples.
        composable(Routes.EXPLORE) {
            PanditApp(
                user = null,
                library = libraryVm.books.collectAsStateWithLifecycle().value,
                onLoadLibrary = { libraryVm.loadBooks() },
                onOpenBook = { nav.next(Routes.book(it)) },
                onOpenMithila = { nav.next(Routes.MITHILA) },
                onJoin = { container.roleDoor.role = Role.PANDITJI; nav.popBackStack() },
                onEditProfile = {},
                onChangeLanguage = { nav.next(Routes.LANGUAGE_CHANGE) },
                onSignOut = {},
                appVersion = BuildConfig.VERSION_NAME,
                lastChapterOf = container::lastChapter,
            )
        }
        // Accounts made before the profile had phone, native place etc.: filled once, then Home.
        composable(Routes.PROFILE_COMPLETE) {
            ProfileEditRoute(vm, nav, complete = true)
        }
        composable(Routes.PROFILE_EDIT) {
            ProfileEditRoute(vm, nav, complete = false)
        }
    }
}

/** Devotees fill the whole profile. A Panditji's joining steps ask for less, and the team checks the rest on the phone. */
private fun Account.mustComplete(vm: OnboardingViewModel) = asRole == Role.DEVOTEE && !complete && !vm.detailsSkipped

@Composable
private fun panditjiPhoto(): ImageBitmap? {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null) { value = withContext(Dispatchers.IO) { PanditjiPhoto.load(context)?.asImageBitmap() } }
    return photo
}

@Composable
private fun ProfileEditRoute(vm: OnboardingViewModel, nav: NavHostController, complete: Boolean) {
    val cities by vm.cities.collectAsStateWithLifecycle()
    val save by vm.save.collectAsStateWithLifecycle()
    val welcome by vm.welcome.collectAsStateWithLifecycle()
    val account = ((welcome as? WelcomeUiState.Ready)?.account as? AccountStatus.Registered)?.account
    if (account == null) {
        LaunchedEffect(Unit) { nav.navigate(Routes.HOME) { popUpTo(0) } }
        return
    }
    ProfileScreen(
        initial = account.toProfileInput(),
        isNew = false,
        isDevotee = account.role == "devotee",
        suggestedName = null,
        email = account.email ?: vm.googleEmail,
        cities = cities,
        save = save,
        onLoadCities = vm::loadCities,
        onSave = { input, _, _ -> vm.saveProfile(input, currentLanguageTag() ?: "mai") },
        onSaved = {
            vm.consumeSaved()
            if (complete) nav.navigate(Routes.HOME) { popUpTo(0) } else nav.popBackStack()
        },
        onBack = if (complete) null else ({ nav.popBackStack() }),
        // Only when the app asks for missing details; editing from the profile tab has Back instead.
        onSkip = if (complete) ({ _, _, _ -> vm.skipDetails(null, currentLanguageTag() ?: "mai") }) else null,
    )
}

/** Sets the language for the whole app, whatever the phone's own language is. Android
 *  remembers it and restarts the screen in it; nothing happens if it is already set. */
private fun applyLanguage(tag: String) {
    if (tag != currentLanguageTag()) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

private fun NavHostController.next(route: String) = navigate(route) { launchSingleTop = true }
