package com.vidhilok.feature.onboarding

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** One email, one role (PRD R-ROLE-1), and pictures of the joining pages in build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class RoleTest {
    @get:Rule val rule = createComposeRule()

    private fun account(role: Role, both: Boolean = false) = Account(
        role = role.name.lowercase(), status = "active", language = "hi", name = "Test", cityId = "patna", cityTier = "patna", profession = null,
        phone = "9800000000", email = "name@example.com", gender = "male", birthYear = 1980, nativePlace = "Test", gotra = null, complete = true, bothRoles = both,
    )

    private class Door(override var role: Role?) : RoleDoor

    private object Auth : AuthService {
        override val isSignedIn = true
        override val displayName = "Test"
        override val email = "name@example.com"
        override suspend fun signInWithGoogle(activityContext: Context) = SignInResult.Success
        override suspend fun idToken(forceRefresh: Boolean) = "token"
        override suspend fun signOut() {}
    }

    /** Like the server: one account, or for a listed email the account of the asked role. */
    private inner class Server(val door: Door, val has: List<Role>, val both: Boolean = false) : AccountGateway {
        override suspend fun me(): AccountStatus {
            val role = if (both) door.role?.let { r -> if (r in has) r else return AccountStatus.NotRegistered("Test") } ?: has.first() else has.firstOrNull()
            return role?.let { AccountStatus.Registered(account(it, both)) } ?: AccountStatus.NotRegistered("Test")
        }
        override suspend fun cities() = emptyList<City>()
        override suspend fun register(role: Role, language: String, consent: ConsentChoices, profile: ProfileInput, skipDetails: Boolean) = SaveResult.Saved(account(role, both))
        override suspend fun update(profile: ProfileInput?, language: String?) = SaveResult.Saved(account(has.first(), both))
    }

    private fun open(door: Door, server: Server): Pair<OnboardingViewModel, AccountStatus> {
        val vm = OnboardingViewModel(Auth, server, door)
        vm.loadWelcome("hi"); ShadowLooper.idleMainLooper()
        return vm to status(vm)
    }

    private fun status(vm: OnboardingViewModel) = (vm.welcome.value as WelcomeUiState.Ready).account

    @Test fun aDevoteeCannotComeInAsPanditji() {
        val door = Door(Role.PANDITJI)
        val (vm, s) = open(door, Server(door, listOf(Role.DEVOTEE)))
        assertTrue(s is AccountStatus.OtherRole)
        vm.useRole(Role.DEVOTEE, "hi"); ShadowLooper.idleMainLooper()
        assertEquals(Role.DEVOTEE, (status(vm) as AccountStatus.Registered).account.asRole)
    }

    @Test fun aPanditjiCannotComeInAsDevotee() {
        val door = Door(Role.DEVOTEE)
        assertTrue(open(door, Server(door, listOf(Role.PANDITJI))).second is AccountStatus.OtherRole)
    }

    @Test fun theListedEmailOpensBothAndSwitches() {
        val door = Door(Role.PANDITJI)
        val (vm, s) = open(door, Server(door, listOf(Role.DEVOTEE, Role.PANDITJI), both = true))
        assertEquals(Role.PANDITJI, (s as AccountStatus.Registered).account.asRole)
        vm.useRole(Role.DEVOTEE, "hi"); ShadowLooper.idleMainLooper()
        assertEquals(Role.DEVOTEE, (status(vm) as AccountStatus.Registered).account.asRole)
    }

    @Test fun theListedEmailJoinsInTheSecondRole() {
        val door = Door(Role.PANDITJI)
        assertTrue(open(door, Server(door, listOf(Role.DEVOTEE), both = true)).second is AccountStatus.NotRegistered)
    }

    /** Signed in with an earlier version of the app, which did not remember a door. */
    @Test fun anExistingLoginKeepsItsRole() {
        val door = Door(null)
        assertTrue(open(door, Server(door, listOf(Role.PANDITJI))).second is AccountStatus.Registered)
        assertEquals(Role.PANDITJI, door.role)
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { content() } }
        repeat(4) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(500) }
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun join(step: Int) = @Composable {
        PanditjiJoinScreen("Test", "name@example.com", CitiesUiState.Ready(listOf(City("patna", "bihar", "Patna", "पटना"))), SaveUiState.Idle, {}, { _, _ -> }, {}, {}, initialStep = step)
    }

    @Test fun welcomeDevotee() = shot("welcome-devotee") { WelcomeScreen("hi", {}, Role.DEVOTEE, SignInUiState.Idle, { _, _ -> }, {}, {}, reduceMotion = true) }
    @Test fun welcomePanditji() = shot("welcome-panditji") { WelcomeScreen("hi", {}, Role.PANDITJI, SignInUiState.Idle, { _, _ -> }, {}, {}, reduceMotion = true) }
    @Test fun otherRole() = shot("other-role") { OtherRoleScreen(account(Role.DEVOTEE), {}, {}) }
    @Test fun join1() = shot("join-1", join(0))
    @Test fun join2() = shot("join-2", join(1))
    @Test fun join3() = shot("join-3", join(2))
}
