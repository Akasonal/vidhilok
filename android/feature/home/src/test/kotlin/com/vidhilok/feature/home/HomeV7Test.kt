package com.vidhilok.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Home v7, Bookings v4 and the puja page: pictures in build/screens, and the rules behind them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class HomeV7Test {
    @get:Rule val rule = createComposeRule()
    private val today = LocalDate.of(2026, 12, 25)
    private val rupees = mapOf(
        "satyanarayan-katha" to 2100, "rudrabhishek" to 2500, "griha-pravesh" to 4500, "sundarkand-path" to 2100, "lakshmi-ganesh-puja" to 1500,
        "durga-saptashati-path" to 3800, "navgraha-shanti" to 2500, "mundan" to 3800, "upanayan" to 11000,
    )
    private val services = ServicesState.Ready(rupees.map { (id, r) -> PujaService(id, "home_puja", id, id, id, 120, "small", r * 100, 0) })
    private val book = BookSummary("durga-saptashati", Localized("दुर्गा सप्तशती", "दुर्गा सप्तशती", "Durga Saptashati"), 43, mithila = false)

    private fun save(name: String) {
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show(name: String, content: @Composable () -> Unit, then: () -> Unit = {}) {
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { content() } }
        Thread.sleep(1500) // the Panchang loads off the main thread
        rule.mainClock.advanceTimeBy(2000)
        then()
        settle()
        save(name)
    }

    private fun settle() = repeat(4) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(400) }

    private fun main(tab: MainTab) = @Composable {
        MainScreen(
            HomeUser(name = "Akhil", isPanditji = false, pendingVerification = false, cityName = "पटना", cityTier = "patna"),
            onOpenPujas = {}, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {}, appVersion = "0", library = Load.Ready(listOf(book)), onLoadLibrary = {},
            onOpenBook = {}, onOpenMithila = {}, initialTab = tab, services = services, today = today, lastBook = book.id, lastChapterOf = { 14 },
        )
    }

    private fun scroll(i: Int) = rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(i)

    @Test @Config(qualifiers = "+w360dp-h3000dp-xhdpi") fun whole() = show("v7-home-whole", main(MainTab.HOME))
    @Test @Config(qualifiers = "en-w360dp-h3000dp-xhdpi") fun wholeEnglish() = show("v7-home-whole-en", main(MainTab.HOME))
    @Test @Config(qualifiers = "+w360dp-h1500dp-xhdpi") fun bookings() = show("v7-bookings", main(MainTab.BOOKINGS)) { rule.onNodeWithText("आने वाली पूजा").assertExists() }

    @Test fun coming() = show("v7-coming", main(MainTab.HOME)) { rule.onNodeWithContentDescription("आने वाले पर्व").performClick(); settle(); rule.onNodeWithText("घंटी दबाएँ", substring = true).assertExists()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val before = PanchangPrefs.bells(ctx)
        rule.onAllNodes(hasContentDescription("याद दिलाएँ", substring = true)).onFirst().performClick(); settle()
        assertEquals(1, (PanchangPrefs.bells(ctx) - before).size)
    }
    @Test fun bag() = show("v7-bag", main(MainTab.HOME)) { rule.onNodeWithContentDescription("आपकी बुकिंग").performClick(); settle(); rule.onNodeWithText("अभी कोई बुकिंग नहीं").assertExists() }
    @Test fun askChat() = show("v7-chat", main(MainTab.HOME)) { scroll(3); rule.onNodeWithText("अगली एकादशी कब है?").performClick(); settle() }

    /** The day's question: the answer shows after a tap and stays when the screen is opened again. */
    @Test fun question() = show("v7-question", main(MainTab.HOME)) {
        scroll(1)
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val q = Panchang.get(ctx).quizFor(today, "hi")!!
        rule.onNodeWithText(q.question).performClick(); settle()
        val wrong = q.options.indices.first { it != q.right }
        rule.onAllNodes(hasText(q.options[wrong])).onLast().performClick(); settle()
        rule.onNodeWithText("फिर कोशिश", substring = true).assertExists()
        rule.onAllNodes(hasText(q.options[q.right])).onLast().performClick(); settle()
        rule.onNodeWithText("सही!", substring = true).assertExists()
        assertEquals(q.right, QuizPrefs.answered(ctx)[today])
    }

    /** On call shows only the pujas done on call, and never a price the server did not give. */
    @Test fun onCall() = show("v7-oncall", main(MainTab.HOME)) {
        scroll(2)
        rule.onNodeWithText("📞 कॉल पर").performClick(); settle()
        rule.onAllNodes(hasText("कीमत जल्द")).onFirst().assertExists()
        rule.onNodeWithText("₹2,100").assertDoesNotExist()
    }

    @Test @Config(qualifiers = "+w360dp-h2300dp-xhdpi") fun pujaPage() = show("v7-puja", { PujaDetailScreen(services.services.first { it.id == "griha-pravesh" }, "पटना", {}) })
    @Test @Config(qualifiers = "en-w360dp-h2300dp-xhdpi") fun pujaPageCall() =
        show("v7-puja-call", { PujaDetailScreen(services.services.first { it.id == "satyanarayan-katha" }, "Patna", {}, initialMode = PujaMode.CALL) }) { rule.onNodeWithText("₹2,100").assertDoesNotExist() }
    @Test fun pujaList() = show("v7-puja-list", { PujaListScreen(services, "पटना", {}, {}, {}) })

    /** Eight parts that cover the daylight without a gap, one of them Rahu kaal, on every day of the Panchang. */
    @Test fun dayParts() {
        val p = Panchang.get(ApplicationProvider.getApplicationContext())
        for (x in p.days.values) {
            val parts = x.dayParts()
            assertEquals(8, parts.size); assertEquals(x.sunrise, parts.first().from); assertEquals(x.sunset, parts.last().to)
            parts.zipWithNext { a, b -> assertEquals("${x.date}", a.to, b.from) }
            val rahu = parts.filter { it.name.en == "Rahu kaal" }
            assertEquals("${x.date}", 1, rahu.size); assertEquals(PartKind.HOLD, rahu.single().kind)
        }
        // Friday begins with Char, Labh, Amrit; its fourth part is Rahu kaal.
        assertEquals(listOf("Char", "Labh", "Amrit", "Rahu kaal", "Shubh"), p.day(today)!!.dayParts().take(5).map { it.name.en })
    }

    /** Every puja has all three languages, and every puja that needs a muhurat finds its dates in the Panchang. */
    @Test fun catalogue() {
        val p = Panchang.get(ApplicationProvider.getApplicationContext())
        assertEquals(rupees.keys, PUJAS.map { it.id }.toSet())
        for (c in PUJAS) {
            for (t in listOf(c.name, c.deity, c.best, c.why, c.steps) + c.facts) assertTrue(c.id, !t.mai.isNullOrBlank() && !t.hi.isNullOrBlank() && !t.en.isNullOrBlank())
            c.muhurat?.let { k -> assertNotNull("${c.id}: $k", p.muhurat.firstOrNull { it.key == k }) }
        }
    }
}
