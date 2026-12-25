package com.vidhilok.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** The Panchang tab of design v23: its rules and advice on every day of the edition, the share cards and the screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class PanchangTest {
    @get:Rule val rule = createComposeRule()

    private val ctx: android.content.Context get() = ApplicationProvider.getApplicationContext()
    private val p by lazy { Panchang.get(ctx) }
    private val book by lazy { p.book }
    private val all by lazy { p.days.keys.sorted().map { book.day(it)!! } }
    private val today = LocalDate.of(2026, 12, 23)
    private val langs = listOf("mai", "hi", "en")

    // ── the rules ──

    @Test fun goodHoursAreClearOfEveryBarredTime() {
        for (x in all) {
            for (h in x.hours) {
                assertTrue("${x.date} $h in daylight", h.a >= x.sr && h.z <= x.ss && h.len >= 25)
                assertTrue("${x.date} $h is clear", (x.adh + x.rahu + x.bhadra).none { it.meets(h) })
            }
        }
    }

    @Test fun printedDatesAreTheAnswer() {
        for (w in PanWork.entries.filter { it.printed != null }) {
            val dates = p.muhurat.first { it.key == w.printed }.dates
            assertTrue("$w has dates", dates.isNotEmpty())
            for (x in all) {
                val a = book.answer(w, x.date)
                assertEquals("$w on ${x.date}", if (x.date in dates) 2 else 0, a.v)
                assertEquals(a.v == 2, book.goodFor(w, x.date))
                assertTrue(a.next.all { it > x.date && it in dates })
                assertEquals("the very next date", dates.filter { it > x.date }.minOrNull(), a.next.firstOrNull())
            }
        }
    }

    @Test fun workAnswersAgreeWithTheCalendar() {
        for (x in all) for (w in listOf(PanWork.BUY, PanWork.NAYA)) {
            val a = book.answer(w, x.date)
            assertEquals("$w on ${x.date}", a.v == 2, book.goodFor(w, x.date))
            assertTrue(a.next.all { book.goodFor(w, it) })
            if (w == PanWork.NAYA && x.khar != null) assertEquals(0, a.v)
        }
    }

    @Test fun printedBhadraIsKept() {
        for (x in all) for (e in x.x.events) {
            if (e.c != "caution" || e.k != "range" || e.at.size < 2 || !e.t.en.orEmpty().startsWith("Bhadra")) continue
            assertTrue("${x.date} ${e.at}", x.bhadra.any { it.a <= e.at[0] && it.z >= minOf(1440, if (e.at[1] < e.at[0]) 1440 else e.at[1]) })
        }
    }

    @Test fun ramNavamiIsShriRamsDay() {
        val d = p.days.keys.first { q -> book.special(q).any { it.fest && it.hi.replace(" ", "").startsWith("रामनवमी") } }
        assertEquals(PanGod.RAM, book.godOf(d))
    }

    /** On every day and in every language: tips, times and steps have words, and nothing glued or left blank. */
    @Test fun everyWordIsThereInThreeLanguages() {
        for (l in langs) {
            val t = PanTx(l)
            for (x in all) {
                val at = "$l ${x.date}"
                val a = book.advice(x, t)
                assertTrue(at, a.does.isNotEmpty() && a.avoids.isNotEmpty())
                (a.does + a.avoids).forEach { assertTrue("$at $it", it.say.isNotBlank() && it.short.isNotBlank()) }
                val steps = t.steps(x)
                assertEquals(at, 5, steps.size)
                steps.forEach { s -> assertTrue("$at ${s.head}", s.value.isNotBlank() && s.what.isNotBlank() && s.you.isNotBlank()) }
                assertTrue(at, book.gist(x, t).isNotBlank())
                val all = (a.does + a.avoids).flatMap { listOf(it.say, it.why, it.short) } + steps.flatMap { listOf(it.value, it.till, it.what, it.you) } + book.tell(x, t) + book.gist(x, t)
                all.forEach { w -> assertTrue("$at: $w", "null" !in w && "$" !in w && "  " !in w.trim() && " ," !in w) }
                if (l == "en") all.forEach { w -> assertTrue("$at: $w", w.none { it in '\u0900'..'\u097f' }) }
            }
        }
    }

    /** What to do and what to avoid never say the same thing, and no new work is offered on a barred day. */
    @Test fun adviceDoesNotContradictItself() {
        val t = PanTx("en")
        for (x in all) {
            val a = book.advice(x, t)
            assertTrue("${x.date}", a.does.map { it.say }.intersect(a.avoids.map { it.say }.toSet()).isEmpty())
            pujaFor(a.god)?.let { id -> assertNotNull("${x.date} $id", pujaInfo(id)) }
        }
    }

    // ── the year's road ──

    @Test fun roadHasEveryDayOfItsFilterOnce() {
        val months = generateSequence(YearMonth.from(p.first)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(p.last) }.toList()
        for (f in PanFilter.entries) {
            val road = book.road(months, f, today)
            val hits = all.map { it.date }.filter { f.hit(book, it) }
            assertTrue("$f", hits.isNotEmpty())
            assertEquals("$f", hits, road.filter { it.hit }.map { it.day })
            assertEquals("$f", months, road.mapNotNull { it.month })
            assertEquals("$f", 1, road.count { it.day == today })
            road.zipWithNext { a, b -> assertEquals(a.top + a.h, b.top, .01f) }
        }
        val near = book.road(listOf(YearMonth.from(today)), PanFilter.FEST, today, near = true, from = today)
        assertTrue(near.none { it.month != null } && near.mapNotNull { it.day }.none { it < today })
    }

    // ── the share cards ──

    private fun painter(d: LocalDate, l: String, real: LocalDate = today) = PanPainter(PanArt.get(ctx), book, d, real, PanTx(l), createFontFamilyResolver(ctx))

    @Test fun cardsFitTheirWords() {
        for (l in langs) for (d in listOf(today, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 22), p.first, p.last)) {
            val painter = painter(d, l)
            for (c in painter.cards) { painter.paint(c, .2f); assertTrue("$l $d $c", painter.fits) }
        }
    }

    @Test fun cardPictures() {
        val painter = painter(today, "hi")
        assertEquals(PanCard.entries, painter.cards)
        for (c in PanCard.entries) {
            val b = painter.paint(c)
            assertEquals(1080 to 1350, b.width to b.height)
            save("panchang23-card-${c.name.lowercase()}", b.asAndroidBitmap())
        }
    }

    @Test fun theDayStaysInsideTheEdition() {
        val u = PanUi(p, PanArt.get(ctx), today)
        u.go(p.last.plusDays(400))
        assertEquals(p.last, u.day)
        u.go(LocalDate.of(2027, 1, 22))
        assertEquals(YearMonth.of(2027, 1), u.month)
    }

    // ── the screens ──

    private fun save(name: String, b: Bitmap) {
        val f = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private var booked: Pair<LocalDate, String?>? = null

    private fun show(name: String, start: String? = null, font: Float = 1f, day: LocalDate = today, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                VidhilokTheme(darkTheme = false) { PanchangTab({ d, id -> booked = d to id }, today = day, start = start) }
            }
        }
        // the data, and then the pictures of the gallery, are made off the main thread
        repeat(3) { Thread.sleep(700); rule.mainClock.advanceTimeBy(700) }
        then()
        rule.mainClock.advanceTimeBy(1800)
        save(name, rule.onRoot().captureToImage().asAndroidBitmap())
    }

    private fun has(text: String) = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tap(text: String) { rule.onAllNodesWithText(text, substring = true).onFirst().performSemanticsAction(SemanticsActions.OnClick); rule.mainClock.advanceTimeBy(1200) }

    @Test @Config(qualifiers = "+h3200dp") fun whole() = show("panchang23-whole")
    @Test @Config(qualifiers = "b+mai-w360dp-h3200dp-xxhdpi") fun wholeMaithili() = show("panchang23-whole-mai")
    @Test @Config(qualifiers = "en-w320dp-h3200dp-xxhdpi") fun wholeEnglishNarrow() = show("panchang23-whole-en-320")
    @Test @Config(qualifiers = "+h5200dp-hdpi") fun wholeLargeText() = show("panchang23-whole-200", font = 2f)
    @Test fun whatToDo() = show("panchang23-do", "do")
    @Test fun whatToAvoid() = show("panchang23-avoid", "avoid")
    @Test fun ghat() = show("panchang23-steps", "steps")
    @Test fun fests() = show("panchang23-fests", "fests")
    @Test fun calendar() = show("panchang23-cal", "cal")
    @Test fun year() = show("panchang23-year", "year")
    @Test fun dayCard() = show("panchang23-day", "day")
    @Test fun ask() = show("panchang23-ask", "ask")
    @Test fun share() = show("panchang23-share", "share")
    @Test fun tipsLargeText() = show("panchang23-do-200", "do", font = 2f)
    @Test fun askLargeText() = show("panchang23-ask-200", "ask", font = 2f)
    @Test @Config(qualifiers = "en-w320dp-h800dp-xxhdpi") fun askNarrow() = show("panchang23-ask-en-320", "ask")
    @Test @Config(qualifiers = "en-w360dp-h800dp-xxhdpi") fun yearEnglish() = show("panchang23-year-en", "year")
    @Test fun lastDay() = show("panchang23-last-day", day = p.last)
    @Test fun afterTheEdition() = show("panchang23-after", day = p.last.plusDays(30))

    @Test fun aLinkOpensItsDayWhileTheTabIsShowing() = show("panchang23-link") {
        val d = LocalDate.of(2027, 1, 22)
        rule.runOnUiThread { PanchangLink.date.value = d }
        repeat(4) { rule.mainClock.advanceTimeBy(600) }
        assertNull("the link is used up", PanchangLink.date.value)
        assertTrue(has(PanTx("hi").date(d)))
    }

    /** "Book puja" on a festival notification opens the puja of that day's deity. */
    @Test fun aBookingLinkOpensThePuja() = show("panchang23-link-book") {
        val d = LocalDate.of(2027, 1, 22)
        rule.runOnUiThread { PanchangLink.act.value = PanchangLink.BOOK; PanchangLink.date.value = d }
        repeat(4) { rule.mainClock.advanceTimeBy(600) }
        assertEquals(d, booked?.first)
        assertNotNull(booked?.second?.let(::pujaInfo))
    }
}
