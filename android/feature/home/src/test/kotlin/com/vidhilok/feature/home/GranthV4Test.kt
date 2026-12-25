package com.vidhilok.feature.home

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Granthalaya v4: how the library is filled, how a text is laid on leaves, what is remembered; and pictures of the pages in build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class GranthV4Test {
    @get:Rule val rule = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<Context>()
    private fun l(t: String) = Localized(t, t, t)
    private fun summary(id: String, title: String = id, mithila: Boolean = false) = BookSummary(id, l(title), 43, mithila)

    private val books = listOf(
        "hanuman-chalisa" to "हनुमान चालीसा", "bajrang-baan" to "बजरंग बाण", "sundarkand" to "सुंदरकांड", "shiv-chalisa" to "शिव चालीसा", "shiv-stuti" to "शिव स्तुति",
        "durga-saptashati" to "दुर्गा सप्तशती", "ganesh-stuti" to "गणेश स्तुति", "aditya-hridayam" to "आदित्य हृदयम्", "vishnu-sahasranama" to "विष्णु सहस्रनाम",
        "satyanarayan-katha" to "सत्यनारायण कथा", "sama-chakeva" to "सामा–चकेवा", "jitiya-vrat-katha" to "जितिया व्रत कथा", "madhushravani" to "मधुश्रावणी",
    ).map { (id, t) -> summary(id, t, id in setOf("sama-chakeva", "jitiya-vrat-katha", "madhushravani")) }

    @Before fun fresh() {
        val prefs = ReaderPrefs.get(ctx)
        prefs.coachSeen = true; prefs.setTheme("chandan"); prefs.size = 21f; prefs.setPlace("hanuman-chalisa", null)
        PothiOpening.seen.clear()
    }

    // ───────────────────────── the library ─────────────────────────

    @Test fun everyBookOfTheServerHasAPlace() {
        val all = books + summary("new-stotra") + summary("new-katha", mithila = true)
        val shelves = shelvesOf(all)
        assertEquals(all.map { it.id }.toSet(), shelves.flatMap { s -> s.books.map { it.id } }.toSet())
        assertEquals(all.size, shelves.sumOf { it.books.size })
        assertTrue(shelves[0].books.any { it.id == "new-stotra" }); assertTrue(shelves[2].books.any { it.id == "new-katha" })
        assertEquals("durga-saptashati", stageOrder(all).first().id)
        assertEquals(setOf("new-stotra", "new-katha"), stageOrder(all).takeLast(2).map { it.id }.toSet())
        assertEquals(1, shelvesOf(listOf(summary("sundarkand"))).size) // no empty shelves
    }

    @Test fun everyKnownBookHasItsPictureAndWords() = books.forEach { b ->
        val g = granthOf(b.id)
        assertTrue(b.id, g.cover != 0 && g.god != 0 && g.opening.isNotEmpty() && g.facts.size == 2)
        for (t in g.facts + listOfNotNull(g.line, g.about)) assertTrue(b.id, listOf(t.mai, t.hi, t.en).none { it.isNullOrBlank() })
        assertEquals(b.id, 1, GDEITIES.count { b.id in it.books })
    }

    @Test fun theStageOpensOnTheDaysBook() {
        assertEquals("durga-saptashati", bookOfDay(books, LocalDate.of(2026, 12, 25))) // a Friday
        assertEquals("sundarkand", bookOfDay(books, LocalDate.of(2026, 12, 26)))
        assertEquals("hanuman-chalisa", bookOfDay(books.filter { it.id != "sundarkand" }, LocalDate.of(2026, 12, 26)))
        assertNull(bookOfDay(emptyList(), LocalDate.of(2026, 12, 26)))
    }

    @Test fun theRingOfBooksClosesOnItself() {
        assertEquals(-1f, ringGap(12, 0f, 13), .001f)
        assertEquals(1f, ringGap(0, 12f, 13), .001f)
        assertEquals(0f, ringGap(5, 5f - 13f * 3, 13), .001f)
        assertEquals(12, ringIndex(-1f, 13)); assertEquals(0, ringIndex(26.2f, 13))
    }

    @Test fun progressComesFromTheLastChapter() {
        granthProgress(DURGA, 14).let { assertEquals(3, it.done); assertEquals(13, it.total); assertEquals(4, it.chapter) }
        assertTrue(granthProgress(DURGA, 24).complete)
        assertNull(granthProgress(DURGA, 5).chapter)
        assertNull(granthProgress("hanuman-chalisa", 0).total)
    }

    // ───────────────────────── what is remembered ─────────────────────────

    @Test fun aDaysReadingIsAddedUpAndSurvivesBeingWritten() {
        val day = LocalDate.of(2026, 12, 25)
        val d = DayRead(day, emptyMap()).plus("a", 90, 2).plus("b", 15, 1).plus("a", 90, 1)
        val back = DayRead.parse(day, d.text())
        assertEquals(195, back.seconds); assertEquals(4, back.verses); assertEquals("a", back.book); assertEquals(3, back.minutes); assertTrue(back.lit)
        DayRead.parse(day, "broken;x:1;y:a:b").let { assertTrue(it.books.isEmpty()); assertNull(it.book); assertEquals(0, it.minutes) }
    }

    @Test fun theWeekEndsToday() {
        val today = LocalDate.of(2031, 5, 7)
        val h = GranthHistory.get(ctx)
        h.add("hanuman-chalisa", 600, 40, today.minusDays(2)); h.add("shiv-stuti", 60, 3, today)
        val week = h.week(today)
        assertEquals(7, week.size); assertEquals(today, week.last().date)
        assertEquals(listOf(4, 6), week.indices.filter { week[it].lit }); assertEquals(11, week.sumOf { it.minutes })
        assertEquals(0f, flameHeight(0), 0f); assertTrue(flameHeight(1) > 14f); assertEquals(52f, flameHeight(90), .01f)
    }

    // ───────────────────────── the leaves ─────────────────────────

    private fun wordsOf(t: String) = WORD.findAll(t).map { it.value }.toList()

    @Test fun piecesLoseNoWord() {
        val prose = Verse("p", 1, "prose", "एक समय नैमिषारण्य तीर्थ में ऋषियों ने पूछा। ".repeat(14) + "॥ १ ॥")
        val poem = Verse("s", 1, "shloka", (1..9).joinToString("\n") { "पंक्ति $it यहाँ है" })
        for (v in listOf(prose, poem)) {
            val p = piecesOf(v)
            assertTrue(p.size > 1); assertEquals(wordsOf(v.text), p.flatMap { wordsOf(it) })
            assertTrue(p.none { s -> s.none { it.isLetter() } })
        }
        assertTrue(piecesOf(prose).all { it.length < 300 }); assertEquals(listOf(4, 5), piecesOf(poem).map { it.lines().size })
        assertEquals(1, piecesOf(Verse("c", 1, "chaupai", "जय हनुमान ज्ञान गुन सागर।\nजय कपीस तिहुँ लोक उजागर॥")).size)
    }

    @Test fun shortLinesGoWithTheVerseAfterThem() {
        val v = listOf(Verse("a", 1, "shloka", "ऋषिरुवाच ॥१॥"), Verse("b", 2, "shloka", "सावर्णिः सूर्यतनयो यो मनुः कथ्यतेऽष्टमः। निशामय तदुत्पत्तिम् ॥२॥"), Verse("c", 3, "prose", "इति"))
        val book = Book("x", l("x"), null, checked = true, chapters = listOf(Chapter(1, l("एक"), v)))
        val texts = bitsOf(book, listOf(0), false, emptySet()).filterIsInstance<Bit.Text>()
        assertEquals(listOf("b", "c"), texts.map { it.verse.id }); assertEquals(listOf("a"), texts[0].lead.map { it.id })
        assertTrue(bitsOf(book, listOf(0), false, emptySet()).first() is Bit.Title)
    }

    @Test fun leavesHoldWhatFits() {
        fun pages(h: List<Float>, keep: Set<Int> = emptySet(), alone: Set<Int> = emptySet()) = leavesOf(h, h.indices.map { it in keep }, h.indices.map { it in alone }, 100f)
        assertEquals(listOf(0..1, 2..3), pages(listOf(40f, 50f, 40f, 50f)))
        assertEquals(listOf(0..0, 1..2), pages(listOf(70f, 20f, 60f), keep = setOf(1))) // a heading goes with its verse
        assertEquals(listOf(0..0, 1..1, 2..2), pages(listOf(30f, 300f, 30f))) // too tall: a leaf of its own
        assertEquals(listOf(0..0, 1..1), pages(listOf(0f, 20f), alone = setOf(0)))
        val many = pages(List(57) { 13f + it % 7 * 9 }, keep = setOf(3, 4, 30))
        assertEquals((0..56).toList(), many.flatten())
        assertTrue(pages(emptyList()).isEmpty())
    }

    @Test fun namesAndTheirMeanings() {
        val (head, rows) = nameMeanings("vishnu-sahasranama", "(1-2) विश्वं — सब कुछ; विष्णुः — व्यापक।")!!
        assertEquals("1-2", head); assertEquals(listOf("विश्वं" to "सब कुछ", "विष्णुः" to "व्यापक"), rows)
        assertNull(nameMeanings("hanuman-chalisa", "अ — ब; क — ख"))
    }

    // ───────────────────────── pictures ─────────────────────────

    private fun show(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { content() } }
        rule.mainClock.advanceTimeBy(2000)
    }

    private fun settle(ms: Long = 1200) = repeat(4) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(ms / 4) }

    private fun save(name: String) {
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(File("build/screens").apply { mkdirs() }, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val tab = @Composable { LibraryTab(Load.Ready(books), onLoad = {}, onOpen = {}, onOpenMithila = {}, lastChapterOf = { if (it == DURGA) 14 else -1 }, started = { it == DURGA }) }

    @Test fun library() { show(tab); save("granth-library") }
    @Test @Config(qualifiers = "+w360dp-h2200dp") fun libraryWhole() {
        GranthHistory.get(ctx).add("hanuman-chalisa", 720, 43); GranthHistory.get(ctx).add(DURGA, 1500, 80, LocalDate.now().minusDays(2))
        show(tab); save("granth-library-whole")
        rule.onNodeWithText("अध्याय ४ से आगे").assertExists()
    }
    @Test @Config(qualifiers = "en-w320dp-h2200dp") fun librarySmallEnglish() { show(tab); save("granth-library-small") }
    @Test @Config(qualifiers = "+w360dp-h2600dp", fontScale = 2f) fun libraryLargeText() { show(tab); save("granth-library-large-text") }

    @Test fun deityPages() {
        show(tab)
        rule.onNode(hasClickAction() and hasText("हनुमान जी")).performScrollTo().performClick(); settle(); save("granth-deity-hanuman")
        rule.onNodeWithContentDescription("वापस").performClick(); settle()
        rule.onNode(hasClickAction() and hasText("गणेश जी")).performScrollTo().performClick(); settle(); save("granth-deity-ganesh")
        rule.onNodeWithText("ॐ गं गणपतये नमः").assertExists()
    }

    /** The book flies up, opens, the deity stands; then, and only then, the book is opened. */
    @Test fun openingMoment() {
        var opened: String? = null
        show { BookOpenerHost({ "दुर्गा सप्तशती" }, { opened = it }) { open -> LibraryTab(Load.Ready(books), {}, open, {}) } }
        rule.onAllNodes(hasClickAction() and hasContentDescription("ग्रंथ खोलें", substring = true)).onFirst().performClick()
        rule.waitForIdle()
        for (at in listOf(400, 1100, 2100, 3000)) { rule.mainClock.advanceTimeBy(if (at == 400) 400L else 800L); save("granth-opening-$at") }
        assertNull(opened)
        rule.mainClock.advanceTimeBy(1200); rule.waitForIdle()
        assertTrue(opened != null)
    }

    private val chalisa = Book(
        "hanuman-chalisa", l("हनुमान चालीसा"), l("## परिचय\nहनुमान चालीसा"), checked = false,
        chapters = listOf(
            Chapter(1, l("दोहा"), listOf(Verse("d1", 1, "doha", "श्रीगुरु चरन सरोज रज, निज मनु मुकुरु सुधारि।\nबरनउँ रघुबर बिमल जसु, जो दायकु फल चारि॥", l("गुरु के चरणों की धूल से मन रूपी दर्पण को साफ़ करके मैं श्री राम के निर्मल यश का वर्णन करता हूँ।")))),
            Chapter(2, l("चौपाई"), (1..12).map { Verse("c$it", it, "chaupai", "अतुलित बल पद $it यहाँ है।\nअंजनि पुत्र पवनसुत नामा॥ $it ॥", l("यह पद $it का अर्थ है।")) }),
        ),
    )

    private fun reading(meaning: Boolean = true) = @Composable { BookScreen(Load.Ready(chalisa), onRetry = {}, onBack = {}, showMeaning = meaning, senderName = "Sunita") }

    @Test fun readerFirstLeaf() { show(reading()); save("granth-reader"); rule.onNodeWithText("१३ में से ० फूल").assertExists() }
    @Test fun readerNight() { ReaderPrefs.get(ctx).setTheme("neel"); show(reading(false)); save("granth-reader-neel") }
    @Test @Config(fontScale = 2f) fun readerLargeText() { show(reading()); save("granth-reader-large-text") }

    /** A swipe turns the leaf; the verses gone past become flowers. */
    @Test fun aSwipeTurnsTheLeaf() {
        show(reading())
        rule.onRoot().performTouchInput { swipeLeft(startX = right * .85f, endX = right * .3f, durationMillis = 200) }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(260); save("granth-reader-turning")
        settle(1600); save("granth-reader-second")
        rule.onNodeWithText("१३ में से ० फूल").assertDoesNotExist()
    }

    @Test fun colours() {
        show(reading())
        rule.onNode(hasClickAction() and hasText("रंग")).performClick(); settle(); save("granth-colours")
        rule.onNode(hasClickAction() and hasText("कमल")).performClick(); settle()
        assertEquals("kamal", ReaderPrefs.get(ctx).theme("hanuman-chalisa").id)
    }

    @Test fun aboutTheGranth() {
        show(reading())
        rule.onNodeWithContentDescription("ग्रंथ का परिचय").performClick(); settle(); save("granth-info")
        rule.onNode(hasClickAction() and hasText("चौपाई")).assertExists()
    }

    @Test fun theGarlandIsOffered() {
        show { GranthFinish(chalisa, null, 13, themeOf("chandan"), "hi", still = false, onAgain = {}, onShare = {}, onHome = {}) }
        save("granth-finish")
        rule.onNode(hasClickAction() and hasText("हनुमान जी को माला अर्पित करें")).performScrollTo().performClick(); settle(2400); save("granth-finish-given")
        rule.onNodeWithText("स्वीकार हो आपकी श्रद्धा").assertExists()
        rule.onNode(hasClickAction() and hasText("ग्रंथालय लौटें")).assertExists()
    }

    @Test fun chaptersPage() {
        val book = Book(DURGA, l("दुर्गा सप्तशती"), null, checked = true, chapters = (0 until 39).map { i -> Chapter(i + 1, l("पाठ ${i + 1}"), List(12) { Verse("v$i-$it", it + 1, "shloka", "सर्वमङ्गलमङ्गल्ये शिवे सर्वार्थसाधिके।\nशरण्ये त्र्यम्बके गौरि ॥${it + 1}॥") }) })
        show { BookScreen(Load.Ready(book), onRetry = {}, onBack = {}, lastChapter = 14) }
        save("granth-chapters")
        rule.onNodeWithText("▶ पढ़ें").performClick(); settle(); save("granth-durga-chapter")
        rule.onAllNodes(hasScrollAction()).onFirst().assertExists()
    }
}
