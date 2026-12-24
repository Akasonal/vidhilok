package com.vidhilok.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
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

    private val user = HomeUser(name = "Akhil", isPanditji = false, pendingVerification = false, cityName = "पटना", cityTier = "patna")

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { content() } }
        rule.mainClock.advanceTimeBy(2000)
        save(name)
    }

    /** With the clock stopped, a tap needs the app to be idle before its effect is drawn. */
    private fun settle() = repeat(4) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(300) }

    private fun save(name: String) {
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val services = ServicesState.Ready(
        listOf("satyanarayan-katha" to 210000, "rudrabhishek" to 250000, "lakshmi-ganesh-puja" to 150000, "sundarkand-path" to 210000, "griha-pravesh" to 450000)
            .map { (id, paise) -> PujaService(id, "home_puja", id, id, id, 120, "small", paise, 0) },
    )

    private fun main(tab: MainTab) = @Composable {
        MainScreen(
            user, onOpenPujas = {}, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {}, appVersion = "0.11.0",
            library = Load.Ready(books), onLoadLibrary = {}, onOpenBook = {}, onOpenMithila = {}, initialTab = tab,
            services = services, today = java.time.LocalDate.of(2026, 12, 24),
            lastBook = "durga-saptashati", lastChapterOf = { if (it == "durga-saptashati") 14 else -1 },
        )
    }

    private fun home(name: String, scrollTo: Int = 0, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { main(MainTab.HOME)() } }
        Thread.sleep(1500) // the Panchang loads off the main thread
        rule.mainClock.advanceTimeBy(2000)
        if (scrollTo > 0) rule.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).onFirst().performScrollToIndex(scrollTo)
        then()
        rule.mainClock.advanceTimeBy(1500)
        save(name)
    }

    @Test fun home() = home("home")
    @Test fun homePuja() = home("home-puja", 1)
    @Test fun homeAsk() = home("home-ask", 3)
    @Test @Config(qualifiers = "en-w320dp-h640dp") fun homeSmall() = home("home-small")

    /** Tapping a day on the arc shows that day: 27 December. */
    @Test fun homeOtherDay() = home("home-day") {
        rule.onNodeWithText("27").performClick()
        rule.mainClock.advanceTimeBy(1500)
        rule.onAllNodes(hasText("27 दिसंबर", substring = true)).onFirst().assertExists()
    }

    /** Halfway through opening the day's book. */
    @Test fun opening() = home("opening-pre") {
        rule.onAllNodes(hasClickAction()).filterToOne(hasText("आज पढ़ें", substring = true)).performClick()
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

    private val prefs get() = ReaderPrefs.get(androidx.test.core.app.ApplicationProvider.getApplicationContext())

    /** No opening animation or first-time help, so a picture shows the page itself. */
    @org.junit.Before fun quietReader() {
        PothiOpening.seen += listOf("hanuman-chalisa", DURGA, "sundarkand", "satyanarayan-katha")
        prefs.coachSeen = true
        prefs.setTheme("night"); prefs.layer = "both"
    }

    private fun reading(meaning: Boolean = false, book: Book = chalisa) = @Composable {
        BookScreen(Load.Ready(book), onRetry = {}, onBack = {}, showMeaning = meaning, senderName = "Sunita")
    }

    /** Tapping a verse opens what can be done with it; "meaning" unrolls under it. */
    @Test fun reader() {
        shot("reader", reading())
        rule.onAllNodes(hasText("जय हनुमान", substring = true) and hasClickAction()).onFirst().performTouchInput { click(androidx.compose.ui.geometry.Offset(right - 20f, 20f)) }
        settle()
        save("reader-actions")
        rule.onAllNodes(hasClickAction() and hasText("📜")).onFirst().performClick()
        settle()
        save("reader-tap")
        rule.onAllNodes(hasText("आप ज्ञान और गुणों के सागर", substring = true)).onFirst().assertExists()
    }

    @Test fun readerMeaning() = shot("reader-meaning") { prefs.setTheme("paper"); reading(true)() }

    @Test fun readerColour() {
        shot("reader-colour-pre", reading())
        rule.onNode(hasClickAction() and hasText("रंग")).performClick()
        settle()
        save("reader-colour")
        rule.onNode(hasClickAction() and hasText("नीलकंठ")).performClick()
        settle()
        rule.onNode(hasClickAction() and hasText("अक्षर")).performClick()
        settle()
        save("reader-size")
        org.junit.Assert.assertEquals("neel", prefs.theme("hanuman-chalisa").id)
    }

    @Test fun readerCoach() { prefs.coachSeen = false; shot("reader-coach", reading()) }

    @Test fun readerOpening() {
        PothiOpening.seen.clear()
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { reading()() } }
        rule.mainClock.advanceTimeBy(1750); save("reader-opening-1")
        rule.mainClock.advanceTimeBy(1700); save("reader-opening-2")
        rule.mainClock.advanceTimeBy(2000)
        rule.onNode(hasClickAction() and hasText("साथ पढ़ें")).assertExists()
    }

    @Test fun readerShare() {
        shot("reader-share-pre", reading())
        rule.onAllNodes(hasText("जय हनुमान", substring = true) and hasClickAction()).onFirst().performTouchInput { click(androidx.compose.ui.geometry.Offset(right - 20f, 20f)) }
        settle()
        rule.onNode(hasClickAction() and hasText("चित्र भेजें")).performClick()
        settle()
        save("reader-share")
    }

    @Test fun readerEnd() {
        shot("reader-end-pre", reading(true))
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(16)
        rule.mainClock.advanceTimeBy(1500)
        save("reader-end")
        rule.onNodeWithText("पाठ पूरा").assertExists()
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
        rule.onNode(hasText("देवी कवच · ", substring = true)).assertExists() // the reader's line under the book's name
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
        rule.onNode(androidx.compose.ui.test.hasScrollToIndexAction()).performScrollToIndex(19) // the top, the heading, 17 verses, then the end
        rule.mainClock.advanceTimeBy(1000)
        save("durga-done")
        rule.onNode(hasClickAction() and hasText("आगे ›")).performClick()
        rule.mainClock.advanceTimeBy(1000)
        save("durga-next")
        org.junit.Assert.assertEquals(setOf(3, 4, 5), read)
        org.junit.Assert.assertEquals(11, last)
        rule.onNodeWithText("अध्याय १ · मधु-कैटभ वध").assertExists()
        rule.onNode(hasClickAction() and hasText(" ▾", substring = true)).performClick()
        rule.mainClock.advanceTimeBy(800)
        save("durga-sheet")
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

    // ── The Panditji's app (design panditji-v5) ──

    private fun pandit(name: String, tab: Int = 0, who: HomeUser? = user.copy(isPanditji = true, phone = "9800000000"), welcomed: Boolean = true, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            VidhilokTheme(darkTheme = false) {
                PanditApp(who, Load.Ready(books), {}, {}, {}, {}, {}, {}, {}, "0.12.0", welcomed = welcomed, initialTab = tab, today = java.time.LocalDate.of(2026, 12, 24))
            }
        }
        rule.mainClock.advanceTimeBy(300)
        Thread.sleep(1500)
        rule.mainClock.advanceTimeBy(2000)
        then()
        rule.mainClock.advanceTimeBy(800)
        save(name)
    }

    @Test fun panditToday() = pandit("pandit-today") { rule.onNodeWithText("अभी कोई पूजा नहीं").assertExists() }
    @Test fun panditRequests() = pandit("pandit-requests", 1)
    @Test @Config(qualifiers = "+w360dp-h1700dp") fun panditPanchang() = pandit("pandit-panchang", 2)
    @Test fun panditMe() = pandit("pandit-me", 4)
    @Test fun panditReview() = pandit("pandit-review", who = user.copy(isPanditji = true, pendingVerification = true, phone = "9800000000"))
    @Test fun panditWelcome() = pandit("pandit-welcome", welcomed = false)

    /** Before joining: sample bookings that say they are samples, and answering one asks to join. */
    @Test fun panditExplore() = pandit("pandit-explore", who = null) {
        save("pandit-explore-first")
        rule.onAllNodes(hasText("(नमूना)", substring = true)).onFirst().assertExists()
        rule.onAllNodes(hasClickAction() and hasText("स्वीकार")).onFirst().performClick()
        settle()
        rule.onNodeWithText("बुकिंग लेने के लिए जुड़ें").assertExists()
    }

    /** Switching roles is offered only to the few who have both. */
    @Test fun roleSwitchOnlyForBoth() = pandit("pandit-both", 4, user.copy(isPanditji = true, bothRoles = true)) {
        rule.onNodeWithText("🙏 भक्त वाले ऐप पर जाएँ").assertExists()
    }
    @Test fun noRoleSwitchForOthers() = pandit("pandit-me", 4) { rule.onNodeWithText("🙏 भक्त वाले ऐप पर जाएँ").assertDoesNotExist() }
}
