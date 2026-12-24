package com.vidhilok.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
        "madhushravani" to "मधुश्रावणी व्रत कथा",
    ).map { (id, t) -> BookSummary(id, l(t), 43, mithila = id in setOf("sama-chakeva", "jitiya-vrat-katha", "madhushravani")) }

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
            user, onOpenPujas = {}, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {}, appVersion = "0.11.0",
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

    /** Tap a deity: Hanuman ji's books grow upward, Shiv ji's downward. */
    @Test fun libraryHanuman() {
        shot("library-pre", main(MainTab.LIBRARY))
        rule.onAllNodes(hasText("हनुमान जी"))[0].performClick()
        rule.mainClock.advanceTimeBy(3000)
        save("library-hanuman")
    }

    @Test fun libraryShiv() {
        shot("library-pre", main(MainTab.LIBRARY))
        rule.onAllNodes(hasText("शिव जी"))[0].performClick()
        rule.mainClock.advanceTimeBy(3000)
        save("library-shiv")
    }

    @Test fun services() {
        shot("services-pre", main(MainTab.HOME))
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(3)
        rule.mainClock.advanceTimeBy(1500)
        save("services")
    }

    @Test fun libraryScrolled() {
        shot("library-pre", main(MainTab.LIBRARY))
        rule.onAllNodes(androidx.compose.ui.test.hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = bottom * 0.9f, endY = bottom * 0.25f, durationMillis = 600) }
        rule.mainClock.advanceTimeBy(1500)
        save("library-scrolled")
    }

    @Test fun libraryMithila() {
        shot("mithila-pre", main(MainTab.LIBRARY))
        repeat(3) { rule.onAllNodes(androidx.compose.ui.test.hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = bottom * 0.9f, endY = bottom * 0.1f, durationMillis = 400) } }
        rule.mainClock.advanceTimeBy(1500)
        save("library-mithila")
    }

    private fun search(name: String, q: String) = shot(name) {
        LibraryTab(Load.Ready(books), onLoad = {}, onOpen = {}, onOpenMithila = {}, initialQuery = q)
    }

    @Test fun searchChalisa() = search("search-chalisa", "chalisa")
    @Test fun searchTypo() = search("search-typo", "sundrkand")
    @Test fun searchMadhu() = search("search-madhu", "madhu")

    private val chalisa = Book(
        "hanuman-chalisa", l("हनुमान चालीसा"), l("## परिचय\nहनुमान चालीसा"), checked = true,
        chapters = listOf(
            Chapter(1, l("दोहा"), listOf(Verse("d1", 1, "doha", "श्रीगुरु चरन सरोज रज, निज मनु मुकुरु सुधारि।\nबरनउँ रघुबर बिमल जसु, जो दायकु फल चारि॥", l("गुरु के चरणों की धूल से मन रूपी दर्पण को साफ़ करके मैं श्री राम के निर्मल यश का वर्णन करता हूँ।")))),
            Chapter(2, l("चौपाई"), (1..12).map { Verse("c$it", it, "chaupai", "जय हनुमान ज्ञान गुन सागर।\nजय कपीस तिहुँ लोक उजागर॥ $it ॥", l("हे हनुमान जी, आपकी जय हो! आप ज्ञान और गुणों के सागर हैं।")) }),
        ),
    )

    @Test fun reader() {
        shot("reader") { BookScreen(Load.Ready(chalisa), onRetry = {}, onBack = {}, showMeaning = false) }
        rule.onAllNodes(hasText("जय हनुमान", substring = true))[0].performClick()
        rule.mainClock.advanceTimeBy(800)
        save("reader-tap")
    }

    @Test fun readerEnd() {
        shot("reader-end-pre") { BookScreen(Load.Ready(chalisa), onRetry = {}, onBack = {}, showMeaning = true) }
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(16)
        rule.mainClock.advanceTimeBy(1500)
        save("reader-end")
    }

    // ── Books with an index (design durga-chapters-v5) ──

    private fun durgaBook() = Book(
        "durga-saptashati", l("दुर्गा सप्तशती"), null, checked = true,
        chapters = (0 until 39).map { i -> Chapter(i + 1, l("पाठ ${i + 1}"), List(if (i in 11..23) 50 + i else 12 + i % 9) { Verse("v$i-$it", it + 1, "shloka", "॥ श्लोक ॥") }) },
    )

    private fun durgaAt(last: Int = 15) = @Composable {
        BookScreen(Load.Ready(durgaBook()), onRetry = {}, onBack = {}, lastChapter = last)
    }

    @Test fun durga() = shot("durga", durgaAt())

    @Test @Config(qualifiers = "+w360dp-h1500dp") fun durgaWhole() = shot("durga-whole", durgaAt())

    @Test @Config(qualifiers = "en-w360dp-h1500dp") fun durgaEnglish() = shot("durga-english", durgaAt(-1))

    /** The doors halfway open. */
    @Test fun durgaDoors() {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { durgaAt()() } }
        rule.mainClock.advanceTimeBy(1000)
        save("durga-doors")
    }

    @Test fun durgaSearch() {
        shot("durga-search-pre", durgaAt())
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("कवच")
        rule.mainClock.advanceTimeBy(500)
        save("durga-search")
        rule.onNode(hasClickAction() and hasText("देवी कवच")).performClick()
        rule.mainClock.advanceTimeBy(1000)
        rule.onNodeWithText("देवी कवच").assertExists() // the reader's line under the book's name
        save("durga-reader")
    }

    /** "Done, next" at the end of a chapter opens the next one from its top and ticks the first. */
    @Test fun durgaDoneNext() {
        var read = emptySet<Int>()
        var last = -1
        shot("durga-next-pre") {
            BookScreen(Load.Ready(durgaBook()), onRetry = {}, onBack = {}, lastChapter = 5, onChapterOpened = { last = it }, onReadPartsChange = { read = it })
        }
        rule.onNodeWithText("▶ पढ़ें").performClick()
        rule.mainClock.advanceTimeBy(1000)
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(20) // 2 rows, the heading, 17 verses, then the end
        rule.mainClock.advanceTimeBy(1000)
        save("durga-done")
        rule.onNodeWithText("पूरा ✓ · आगे", substring = true).performClick()
        rule.mainClock.advanceTimeBy(1000)
        save("durga-next")
        org.junit.Assert.assertEquals(setOf(3, 4, 5), read)
        org.junit.Assert.assertEquals(11, last)
        rule.onNodeWithText("अध्याय १ · मधु-कैटभ वध").assertExists()
    }

    @Test @Config(qualifiers = "+w360dp-h1100dp") fun sundarkand() {
        val book = Book("sundarkand", l("सुंदरकांड"), null, checked = true, chapters = (0 until 69).map { i -> Chapter(i + 1, l("दोहा ${i - 3}"), List(6) { Verse("s$i-$it", it + 1, "chaupai", "चौपाई") }) })
        shot("sundarkand") { BookScreen(Load.Ready(book), onRetry = {}, onBack = {}, lastChapter = 14) }
    }

    @Test fun satyanarayan() {
        val titles = listOf("प्रथम अध्याय", "द्वितीय अध्याय", "तृतीय अध्याय", "चतुर्थ अध्याय", "पंचम अध्याय", "श्री सत्यनारायण जी की आरती")
        val book = Book("satyanarayan-katha", l("सत्यनारायण कथा"), null, checked = true, chapters = titles.mapIndexed { i, t -> Chapter(i + 1, l(t), List(9) { Verse("k$i-$it", it + 1, "prose", "कथा ".repeat(70)) }) })
        shot("satyanarayan") { BookScreen(Load.Ready(book), onRetry = {}, onBack = {}) }
    }

    // ── Panchang (design v10), on 23 Dec 2026 at 11 am ──

    private val pDay = java.time.LocalDate.of(2026, 12, 23)

    private fun panchang(name: String, start: String? = null, day: java.time.LocalDate = pDay, now: Int = 11 * 60, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { PanchangTab({}, {}, {}, today = day, nowMinutes = now, start = start) } }
        Thread.sleep(1500) // the data loads off the main thread
        rule.mainClock.advanceTimeBy(2000)
        then()
        rule.mainClock.advanceTimeBy(3000)
        save(name)
    }

    @Test fun panchangToday() = panchang("panchang-today")
    @Test fun panchangEvening() = panchang("panchang-evening", now = 19 * 60 + 40)
    @Test fun panchangFullMoon() = panchang("panchang-fullmoon", day = java.time.LocalDate.of(2027, 1, 22))
    @Test fun panchangSunrise() = panchang("panchang-sunrise") { rule.onAllNodes(hasText("सूर्योदय", substring = true))[0].performClick() }
    @Test fun panchangCalendar() = panchang("panchang-calendar", "cal")
    @Test fun panchangDeck() = panchang("panchang-deck", "deck")
    @Test fun panchangMuhurat() = panchang("panchang-muhurat", "muhurat")
    @Test fun panchangShare() = panchang("panchang-share") {
        rule.onRoot().captureToImage() // draws the page once, as a phone would before any tap
        rule.onAllNodes(hasText("भेजें", substring = true))[0].performClick()
        rule.mainClock.advanceTimeBy(800)
        rule.onAllNodes(hasText("पूरा चित्र", substring = true))[0].performClick()
    }
    @Test fun panchangShareMuhurat() = panchang("panchang-sharemu", "sharemu")
    @Test fun panchangAsk() = panchang("panchang-ask", "ask")
}
