package com.vidhilok.app.navigation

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
import com.vidhilok.feature.onboarding.AccountStatus
import com.vidhilok.feature.onboarding.ConsentScreen
import com.vidhilok.feature.onboarding.HomeScreen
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

    when {
        !splashDone -> SplashScreen(onFinished = { splashDone = true })
        prefs == null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        else -> AppNavHost(vm, prefs!!)
    }
}

@Composable
private fun AppNavHost(vm: OnboardingViewModel, prefs: OnboardingPrefs) {
    val nav = rememberNavController()
    // Decide the first screen once; later steps navigate explicitly.
    val start = remember { startRoute(prefs, vm.isSignedIn) }
    val latestPrefs by vm.prefs.collectAsStateWithLifecycle()

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.LANGUAGE) {
            LanguageScreen(currentTag = currentLanguageTag()) { tag ->
                if (tag == currentLanguageTag()) {
                    nav.next(Routes.ROLE)
                } else {
                    // Changes the app language; Android restarts the screen in the new language
                    // and onboarding resumes at the role step.
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }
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
            HomeScreen(
                state = state,
                cities = cities,
                onLoad = { vm.loadWelcome(currentLanguageTag()) },
                onLoadCities = vm::loadCities,
                onNeedsProfile = { nav.navigate(Routes.PROFILE_NEW) { popUpTo(0) } },
                onEditProfile = { nav.next(Routes.PROFILE_EDIT) },
                onSignOut = { vm.signOut { nav.navigate(Routes.SIGN_IN) { popUpTo(0) } } },
            )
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

private fun NavHostController.next(route: String) = navigate(route) { launchSingleTop = true }
