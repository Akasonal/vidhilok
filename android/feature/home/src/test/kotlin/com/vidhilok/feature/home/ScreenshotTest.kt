package com.vidhilok.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the main screens to PNG files in build/screens (in Hindi, on a 360 × 800 dp phone),
 * so the design can be checked on the computer. Run: gradlew :feature:home:testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun l(hi: String) = Localized(hi, hi, hi)

    private val books = listOf(
        "hanuman-chalisa" to "हनुमान चालीसा", "bajrang-baan" to "बजरंग बाण", "sundarkand" to "सुंदरकांड",
        "shiv-chalisa" to "शिव चालीसा", "shiv-stuti" to "शिव स्तुति", "durga-saptashati" to "दुर्गा सप्तशती",
        "ganesh-stuti" to "गणेश स्तुति", "aditya-hridayam" to "आदित्य हृदयम्", "vishnu-sahasranama" to "विष्णु सहस्रनाम",
        "satyanarayan-katha" to "सत्यनारायण कथा", "sama-chakeva" to "सामा–चकेवा", "jitiya-vrat-katha" to "जितिया व्रत कथा",
    ).map { (id, t) -> BookSummary(id, l(t), 43, mithila = id in setOf("sama-chakeva", "jitiya-vrat-katha")) }

    /** The first paath of today, as the Home stage shows it. */
    private val DAY_BOOKS_TITLE get() = books.first { it.id == DAY_BOOKS[java.time.LocalDate.now().dayOfWeek.value - 1].first() }.title.hi!!

    private val user = HomeUser(name = "Akhil", isPanditji = false, pendingVerification = false, cityName = "पटना", cityTier = "patna")

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { content() } }
        rule.mainClock.advanceTimeBy(2000)
        save(name)
    }

    private fun save(name: String) {
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun main(tab: MainTab) = @Composable {
        MainScreen(
            user, onOpenPujas = {}, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {}, appVersion = "0.7.0",
            library = Load.Ready(books), onLoadLibrary = {}, onOpenBook = {}, onOpenMithila = {}, initialTab = tab,
            lastBook = "hanuman-chalisa", lastChapterOf = { if (it == "durga-saptashati") 14 else -1 },
        )
    }

    @Test fun home() = shot("home", main(MainTab.HOME))

    /** Halfway through opening a book from the day's chips. */
    @Test fun opening() {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { main(MainTab.HOME)() } }
        rule.mainClock.advanceTimeBy(1000)
        rule.onAllNodes(hasClickAction()).filterToOne(hasText(DAY_BOOKS_TITLE)).performClick()
        rule.mainClock.advanceTimeBy(560)
        save("opening")
    }

    @Test fun library() = shot("library", main(MainTab.LIBRARY))

    @Test fun durga() {
        val chapters = (0 until 39).map { i ->
            val title = when (i) { 3 -> "अथ देव्याः कवचम्"; in 11..23 -> "अध्याय ${i - 10}"; 24 -> "उपसंहारः"; else -> "पाठ ${i + 1}" }
            Chapter(i + 1, l(title), List(10 + i % 7) { Verse("v$i-$it", it + 1, "shloka", "॥ श्लोक ॥") })
        }
        val book = Book("durga-saptashati", l("दुर्गा सप्तशती"), null, checked = true, chapters = chapters)
        shot("durga") { BookScreen(Load.Ready(book), onRetry = {}, onBack = {}, lastChapter = 14) }
    }
}
