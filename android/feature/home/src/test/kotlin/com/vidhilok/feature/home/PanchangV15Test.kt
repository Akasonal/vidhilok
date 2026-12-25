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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

/** The Panchang tab of design v15: its rules on every day of the edition, the daily question, the share cards and the screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class PanchangV15Test {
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
            assertTrue("${x.date} best", x.best == x.sandhya || x.hours.any { x.best.a >= it.a && x.best.z <= it.z })
            assertEquals("${x.date} petals", 8, x.petals.size)
            assertEquals(x.sr, x.petals.first().span.a)
            assertEquals(x.ss, x.petals.last().span.z)
            x.petals.zipWithNext().forEach { (a, b) -> assertEquals(a.span.z, b.span.a) }
        }
    }

    @Test fun printedDatesAreTheAnswer() {
        for (w in PanWork.entries.filter { it.printed != null }) {
            val dates = p.muhurat.first { it.key == w.printed }.dates
            assertTrue("$w has dates", dates.isNotEmpty())
            for (x in all) {
                val a = book.answer(w, x.date)
                assertEquals("$w on ${x.date}", if (x.date in dates) 2 else 0, a.v)
                assertEquals(a.v == 2, book.goodFor(w, x.date, null))
                assertTrue(a.next.all { it > x.date && it in dates })
                assertEquals("the very next date", dates.filter { it > x.date }.minOrNull(), a.next.firstOrNull())
            }
        }
    }

    @Test fun workAnswersAgreeWithTheCalendar() {
        for (x in all) for (w in listOf(PanWork.BUY, PanWork.NAYA)) {
            val a = book.answer(w, x.date)
            assertEquals("$w on ${x.date}", a.v == 2, book.goodFor(w, x.date, null))
            assertTrue(a.next.all { book.goodFor(w, it, null) })
            if (w == PanWork.NAYA && x.khar != null) assertEquals(0, a.v)
        }
        for (x in all) assertEquals("never towards Dishashool", 0, book.answer(PanWork.TRAVEL, x.date, x.dik).v)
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

    @Test fun everyWordIsThereInThreeLanguages() {
        for (l in langs) {
            val t = PanTx(l)
            for (x in all) {
                for (i in 0..4) t.limb(x, i).let { (a, b) -> assertTrue("$l ${x.date} limb $i", a.isNotBlank() && b.isNotBlank()) }
                x.petals.forEach { q -> assertTrue(t.petal(x, q).second.isNotBlank()) }
                assertTrue(t.timings(x).all { it.third.isNotBlank() })
            }
        }
    }

    // ── the daily question ──

    @Test fun oneQuestionTheSameInEveryLanguage() {
        for (x in all) {
            val q = langs.map { p.quizFor(x.date, it)!! }
            assertEquals("${x.date}", 1, q.map { it.right }.distinct().size)
            q.forEach { assertTrue("${x.date} ${it.options}", it.right in it.options.indices && it.options.distinct().size == it.options.size && it.why.isNotBlank()) }
        }
        assertNull(p.quizFor(p.last.plusDays(1), "hi"))
    }

    @Test fun mySkyHoldsOnlyRealAnswers() {
        assertTrue("empty at first", QuizPrefs.sky(ctx).isEmpty() && QuizPrefs.answered(ctx).isEmpty())
        val right = p.quizFor(today, "hi")!!.right
        val wrong = if (right == 0) 1 else 0
        QuizPrefs.answer(ctx, today, wrong)
        assertEquals(wrong, QuizPrefs.answered(ctx)[today])
        assertTrue("no star for a wrong answer", QuizPrefs.sky(ctx).isEmpty())
        QuizPrefs.answer(ctx, today, right)
        assertEquals(setOf(book.day(today)!!.nak), QuizPrefs.sky(ctx))
        QuizPrefs.answer(ctx, today, wrong)
        assertEquals("a right answer stands", right, QuizPrefs.answered(ctx)[today])
        val next = today.plusDays(1)
        QuizPrefs.answer(ctx, next, -1)
        QuizPrefs.answer(ctx, next, p.quizFor(next, "hi")!!.right)
        assertEquals("told is final", -1, QuizPrefs.answered(ctx)[next])
        assertEquals(1, QuizPrefs.sky(ctx).size)
    }

    // ── the share cards ──

    private fun ui(day: LocalDate) = PanUi(p, PanArt.get(ctx), day, still = true, CoroutineScope(Dispatchers.Unconfined))

    @Test fun cardsFitTheirWords() {
        val fonts = createFontFamilyResolver(ctx)
        for (l in langs) for (d in listOf(today, LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 22), p.first, p.last)) {
            val u = ui(d)
            for (w in listOf(null, PanWork.VIVAH, PanWork.PUJA)) {
                u.choose(w)
                val painter = PanPainter(u, PanTx(l), setOf(3, 9), fonts)
                for (c in painter.cards) {
                    // the work only changes these two
                    if (w != null && c != PanCard.DATES && c != PanCard.MONTH) continue
                    painter.paint(c, .2f)
                    assertTrue("$l $d $w $c", painter.fits)
                }
            }
        }
    }

    @Test fun cardPictures() {
        val u = ui(today)
        val painter = PanPainter(u, PanTx("hi"), setOf(3, 9, 14), createFontFamilyResolver(ctx))
        for (c in PanCard.entries) {
            val b = painter.paint(c)
            assertEquals(1080 to 1350, b.width to b.height)
            save("panchang-card-${c.name.lowercase()}", b.asAndroidBitmap())
        }
        u.choose(PanWork.VIVAH)
        save("panchang-card-vivah", painter.paint(PanCard.DATES).asAndroidBitmap())
        save("panchang-card-vivah-month", painter.paint(PanCard.MONTH).asAndroidBitmap())
    }

    @Test fun choosingAWorkOpensTheMonthOfItsNextDay() {
        val u = ui(today)
        u.choose(PanWork.VIVAH)
        val next = book.answer(PanWork.VIVAH, today).next.first()
        assertEquals(YearMonth.from(next), u.month)
        u.go(next)
        assertEquals(next, u.day)
        assertEquals(book.index(next).toFloat(), u.pos)
        u.go(p.last.plusDays(400))
        assertEquals("kept inside the edition", p.last, u.day)
    }

    // ── the screens ──

    private fun save(name: String, b: Bitmap) {
        val f = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(name: String, start: String? = null, font: Float = 1f, day: LocalDate = today, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                VidhilokTheme(darkTheme = false) { PanchangTab({}, {}, {}, today = day, nowMinutes = 11 * 60, start = start) }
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

    @Test @Config(qualifiers = "+h3200dp") fun whole() = show("panchang15-whole")
    @Test @Config(qualifiers = "b+mai-w360dp-h3200dp-xxhdpi") fun wholeMaithili() = show("panchang15-whole-mai")
    @Test @Config(qualifiers = "en-w320dp-h3200dp-xxhdpi") fun wholeEnglishNarrow() = show("panchang15-whole-en-320")
    @Test @Config(qualifiers = "+h5200dp-hdpi") fun wholeLargeText() = show("panchang15-whole-200", font = 2f)
    @Test fun lotus() = show("panchang15-lotus", "lotus")
    @Test fun fests() = show("panchang15-fests", "fest")
    @Test fun gallery() = show("panchang15-gallery", "share")
    @Test fun quiz() = show("panchang15-quiz", "quiz")
    @Test fun quizLargeText() = show("panchang15-quiz-200", "quiz", font = 2f)
    @Test fun lastDay() = show("panchang15-last-day", day = p.last)
    @Test fun afterTheEdition() = show("panchang15-after", day = p.last.plusDays(30))

    @Test @Config(qualifiers = "+h2400dp") fun workThenWhy() = show("panchang15-answer") {
        tap("विवाह")
        tap("क्यों?")
        assertTrue("the answer is open", has("पंडितजी से पक्का करें"))
    }

    @Test fun aRightAnswerWinsTheStar() = show("panchang15-won", "quiz") {
        val q = p.quizFor(today, "hi")!!
        tap(q.options[q.right])
        assertEquals(q.right, QuizPrefs.answered(ctx)[today])
        tap("तारा लें")
        assertTrue(has("आपका हुआ"))
    }

    @Test fun aLinkOpensItsDayWhileTheTabIsShowing() = show("panchang15-link") {
        val d = LocalDate.of(2027, 1, 22)
        rule.runOnUiThread { PanchangLink.date.value = d }
        repeat(4) { rule.mainClock.advanceTimeBy(600) }
        assertNull("the link is used up", PanchangLink.date.value)
        assertTrue(has(PanTx("hi").date(d)))
        assertNotNull(book.day(d))
    }
}
