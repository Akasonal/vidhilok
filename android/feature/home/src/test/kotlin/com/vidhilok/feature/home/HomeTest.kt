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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import java.io.File
import java.time.LocalDate

/** Home v8, Bookings v5, all pujas, the same-day page and the puja page: pictures in build/screens, and the rules behind them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class HomeTest {
    @get:Rule val rule = createComposeRule()
    private var today = LocalDate.of(2026, 12, 25)
    private val rupees = mapOf(
        "satyanarayan-katha" to 2100, "rudrabhishek" to 2500, "griha-pravesh" to 4500, "sundarkand-path" to 2100, "lakshmi-ganesh-puja" to 1500,
        "durga-saptashati-path" to 3800, "navgraha-shanti" to 2500, "mundan" to 3800, "upanayan" to 11000,
    )
    private val services = ServicesState.Ready(rupees.map { (id, r) -> PujaService(id, "home_puja", id, id, id, 120, "small", r * 100, 0) })
    private val book = BookSummary("durga-saptashati", Localized("दुर्गा सप्तशती", "दुर्गा सप्तशती", "Durga Saptashati"), 43, mithila = false)

    private var opened = ""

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
            onOpenPujas = { opened = "pujas" }, onEditProfile = {}, onChangeLanguage = {}, onSignOut = {}, appVersion = "0", library = Load.Ready(listOf(book)), onLoadLibrary = {},
            onOpenBook = {}, initialTab = tab, services = services, onOpenPuja = { id, m -> opened = "puja $id $m" }, onOpenSameDay = { opened = "same day $it" }, onSetLanguage = { opened = "language $it" }, today = today, lastBook = book.id, lastChapterOf = { 14 },
        )
    }

    private fun scroll(i: Int) = rule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToIndex(i)

    @Test @Config(qualifiers = "+w360dp-h3000dp-xhdpi") fun whole() = show("home8-home-whole", main(MainTab.HOME))
    @Test @Config(qualifiers = "en-w360dp-h3000dp-xhdpi") fun wholeEnglish() = show("home8-home-whole-en", main(MainTab.HOME))
    @Test @Config(qualifiers = "+w360dp-h1500dp-xhdpi") fun bookings() = show("home8-bookings", main(MainTab.BOOKINGS)) { 
        rule.onNodeWithText("अभी कोई बुकिंग नहीं है").assertExists(); rule.onNodeWithText("आने वाली पूजा").assertDoesNotExist()
        rule.onNodeWithText("पूर्णिमा, शुक्रवार 22 जनवरी").assertExists()
        rule.onNodeWithText("पूजा बुक करें").performClick(); assertEquals("puja satyanarayan-katha HOME", opened)
        rule.onNodeWithText("सब पूजाएँ देखें").performClick(); assertEquals("pujas", opened)
        rule.onNodeWithText("आज की पूजा कैसे होगी, देखें").performClick(); assertEquals("same day null", opened)
    }
    @Test @Config(qualifiers = "en-w320dp-h1500dp-xhdpi") fun bookingsNarrow() = show("home8-bookings-320", main(MainTab.BOOKINGS))

    @Test fun coming() = show("home8-coming", main(MainTab.HOME)) { rule.onNodeWithContentDescription("आने वाले पर्व").performClick(); settle(); rule.onNodeWithText("घंटी दबाएँ", substring = true).assertExists()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val before = PanchangPrefs.bells(ctx)
        rule.onAllNodes(hasContentDescription("याद दिलाएँ", substring = true)).onFirst().performClick(); settle()
        assertEquals(1, (PanchangPrefs.bells(ctx) - before).size)
    }
    /** The account is opened from the header; its Back goes to Home. The bar has Books and Audio. */
    @Test fun account() = show("home8-account", main(MainTab.HOME)) {
        listOf("होम", "पंचांग", "बुकिंग", "किताबें", "ऑडियो").forEach { rule.onNode(hasText(it) and androidx.compose.ui.test.isSelectable()).assertExists() }
        rule.onNodeWithText("प्रोफ़ाइल").assertDoesNotExist()
        rule.onNodeWithContentDescription("आपका खाता").performClick(); settle(); rule.onNodeWithText("आपका खाता").assertExists(); save("home8-account-page")
        rule.onNodeWithContentDescription("वापस").performClick(); settle(); rule.onNodeWithContentDescription("आपका खाता").assertExists()
    }

    /** Nothing is recorded yet: no play button, only a wish to be told, and the books to read. */
    @Test fun audio() = show("home8-audio", main(MainTab.AUDIO)) {
        rule.onNodeWithText("खुलने पर मुझे बताएँ", substring = true).performClick(); settle()
        assertTrue("audio" in SoonPrefs.wanted(ApplicationProvider.getApplicationContext()))
        rule.onNodeWithText("दुर्गा सप्तशती").assertExists()
    }
    @Test @Config(qualifiers = "en-w320dp-h640dp-xhdpi") fun audioNarrow() = show("home8-audio-320", main(MainTab.AUDIO))

    /** The puja row moves on by itself, and stops once it is swiped. */
    @Test fun pujaRowDrifts() {
        lateinit var row: androidx.compose.foundation.lazy.LazyListState
        rule.mainClock.autoAdvance = false
        rule.setContent {
            row = androidx.compose.foundation.lazy.rememberLazyListState()
            DriftingRow(row, 0, 100.dp)
            androidx.compose.foundation.lazy.LazyRow(state = row) { items(9) { androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.size(100.dp)) } }
        }
        rule.mainClock.advanceTimeBy(2500); assertEquals(0, row.firstVisibleItemIndex)
        rule.mainClock.advanceTimeBy(2000); assertEquals(1, row.firstVisibleItemIndex)
        rule.onNode(hasScrollToIndexAction()).performTouchInput { swipeLeft(startX = right * .8f, endX = right * .5f, durationMillis = 200) }
        rule.mainClock.advanceTimeBy(2000); val at = row.firstVisibleItemIndex
        rule.mainClock.advanceTimeBy(12_000); assertEquals(at, row.firstVisibleItemIndex)
    }

    @Test fun languageButton() = show("home8-top", main(MainTab.HOME)) { rule.onNodeWithContentDescription("Change language to English").performClick(); assertEquals("language en", opened) }

    /** Nothing on the server takes a message yet, so there is no field and no "sent": only a wish to be told. */
    @Test fun askPanditji() = show("home8-ask", main(MainTab.HOME)) {
        scroll(3)
        assertTrue(rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("खुलने पर मुझे बताएँ", substring = true).performClick(); settle()
        assertTrue("ask" in SoonPrefs.wanted(ApplicationProvider.getApplicationContext()))
    }

    /** The journey card opens the Panchang. */
    @Test fun journeyOpensPanchang() = show("home8-to-panchang", main(MainTab.HOME)) {
        scroll(1); rule.onNodeWithContentDescription("आज की यात्रा", substring = true).performClick(); settle(); Thread.sleep(1500); settle()
        rule.onAllNodes(hasText("क्या करें", substring = true)).onFirst().assertExists()
    }

    private fun card(name: String, now: Int, day: LocalDate = today, font: Float = 1f) = show(name, {
        val p = Panchang.get(ApplicationProvider.getApplicationContext())
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(androidx.compose.ui.platform.LocalDensity.current.density, font)) {
            JourneyCard(p.book, p.day(day)!!, today, appLanguage(), {}, {}, { now })
        }
    })
    @Test @Config(qualifiers = "en-w360dp-h190dp-xxhdpi") fun journeyRahu() = card("journey-rahu", 655)
    @Test @Config(qualifiers = "+w320dp-h190dp-xxhdpi") fun journeyNarrow() = card("journey-320", 710)
    @Test @Config(qualifiers = "b+mai-w360dp-h190dp-xxhdpi") fun journeyWednesday() = card("journey-wed-mai", 600, LocalDate.of(2026, 12, 30))
    @Test @Config(qualifiers = "+w360dp-h260dp-xxhdpi") fun journeyLargeText() = card("journey-200", 1100, font = 2f)

    /** Every day has its times in order, with Rahu kaal once; and at noon what is said about now is true. */
    @Test fun journeySteps() {
        val b = Panchang.get(ApplicationProvider.getApplicationContext<android.content.Context>()).book
        val t = PanTx("en")
        for (d in b.p.days.keys) {
            val x = b.day(d)!!; val s = x.journey()
            assertTrue("$d", s.size in 3..5 && s.zipWithNext().all { (a, z) -> a.at <= z.at } && s.count { it.v == 0 } == 1)
            assertEquals("$d", 0, t.nowLine(x, x.rahu.a).second)
            assertTrue("$d", t.nowLine(x, x.rahu.a).first.startsWith("Now Rahu"))
            for (m in 0 until 1440 step 7) if (t.nowLine(x, m).first.startsWith("Now Abhijit")) assertTrue(m in x.abhijit!! && m !in x.rahu)
        }
    }

    /** On call shows only the pujas done on call, and never a price the server did not give. */
    @Test fun onCall() = show("home8-oncall", main(MainTab.HOME)) {
        scroll(2)
        rule.onNodeWithText("📞 कॉल पर").performClick(); settle()
        rule.onAllNodes(hasText("कीमत जल्द")).onFirst().assertExists()
        rule.onNodeWithText("₹2,100").assertDoesNotExist()
    }

    @Test @Config(qualifiers = "+w360dp-h2300dp-xhdpi") fun pujaPage() = show("home8-puja", { PujaDetailScreen(services.services.first { it.id == "griha-pravesh" }, "पटना", {}) })
    @Test @Config(qualifiers = "en-w360dp-h2300dp-xhdpi") fun pujaPageCall() =
        show("home8-puja-call", { PujaDetailScreen(services.services.first { it.id == "satyanarayan-katha" }, "Patna", {}, initialMode = PujaMode.CALL) }) { rule.onNodeWithText("₹2,100").assertDoesNotExist() }
    @Test fun pujaList() = show("home8-puja-list", { PujaListScreen(services, "पटना", {}, {}, { id, m -> opened = "$id $m" }) }) { rule.onNodeWithText("रुद्राभिषेक").performClick(); assertEquals("rudrabhishek HOME", opened) }
    @Test fun pujaListOffline() = show("home8-puja-list-offline", { PujaListScreen(ServicesState.NoNetwork, null, {}, {}, { _, _ -> }) })
    @Test fun sameDay() = show("home8-same-day", { SameDayScreen("rudrabhishek", {}, {}) }) { rule.onNodeWithText("बदलें").performClick(); settle() }
    @Test @Config(qualifiers = "en-w320dp-h800dp-xhdpi") fun sameDayEnglish() = show("home8-same-day-en", { SameDayScreen(null, {}, {}) })

    /** The lamp on the day's book counts only days really read, and today is not needed yet. */
    @Test fun readingStreak() {
        val h = GranthHistory.get(ApplicationProvider.getApplicationContext())
        today = LocalDate.of(2026, 9, 18) // a Friday, for the Durga book; no other test reads on these days
        assertEquals(0, h.streak(today))
        for (i in listOf(1L, 2L, 3L, 5L)) h.add(book.id, 120, 3, today.minusDays(i))
        assertEquals(3, h.streak(today))
        h.add(book.id, 120, 3, today)
        assertEquals(4, h.streak(today))
        show("home8-streak", main(MainTab.HOME)) { rule.onNodeWithContentDescription("लगातार 4 दिन पाठ").assertExists() }
    }

    private fun chat(): HomeChat { HomeChat.forget(); return HomeChat.get(ApplicationProvider.getApplicationContext()) }

    /** Two hours after a question it is gone from the screen and from the phone; a newer one stays until its own time. */
    @Test fun chatIsDeletedAfterTwoHours() {
        val t = 1_800_000_000_000L
        val file = File(ApplicationProvider.getApplicationContext<android.content.Context>().noBackupFilesDir, "home_chat.json")
        val one = ChatLine("अगली एकादशी कब है?", t, today, null)
        val ctx = PAskCtx(LocalDate.of(2027, 1, 3), one.text, PKind.VRAT)
        val leaning = ChatLine("उसका पारण कब?", t + 30_000, today, ctx, t, leans = true)
        val two = ChatLine("होली कब है?", t + 60_000, today, ctx, t)
        chat().run { clear(); add(one); add(leaning); add(two); prune(t + CHAT_KEEP_MS - 1); assertEquals(3, lines.size) }
        // closed and opened again: all are back. Then the first goes, and with it the one that means nothing without it
        chat().run {
            assertEquals(listOf(one.text, leaning.text, two.text), lines.map { it.text }); assertEquals(ctx, lines[1].ctx)
            prune(t + CHAT_KEEP_MS); assertEquals(listOf(two.text), lines.map { it.text })
        }
        assertTrue(file.exists() && one.text !in file.readText())
        // the app is closed; the alarm alone deletes the rest
        HomeChat.forget()
        HomeChatEraser().onReceive(ApplicationProvider.getApplicationContext(), android.content.Intent())
        assertTrue(!file.exists() && chat().lines.isEmpty())
        // a clock moved back does not keep it longer
        chat().run { add(one); prune(t - 1); assertTrue(lines.isEmpty() && !file.exists()) }
    }

    @Test fun chatOnHome() = show("home8-chat", { androidx.compose.runtime.remember { chat().clear() }; main(MainTab.HOME)() }) {
        rule.onNodeWithContentDescription("पंचांग से पूछें").performClick(); settle()
        rule.onNodeWithText("अगली एकादशी कब है?").performClick(); settle()
        rule.onNodeWithText("सफला एकादशी", substring = true).assertExists()
        rule.onNodeWithText("उसका पारण कब?").performClick(); settle()
        rule.onNodeWithText("4 जनवरी", substring = true).assertExists()
        rule.onNodeWithText("होम").assertDoesNotExist() // the bar steps aside
        assertEquals(2, HomeChat.get(ApplicationProvider.getApplicationContext()).lines.size)
    }
    @Test @Config(qualifiers = "en-w320dp-h800dp-xhdpi") fun chatNarrow() = show("home8-chat-320", { androidx.compose.runtime.remember { chat().clear() }; main(MainTab.HOME)() }) {
        rule.onNodeWithContentDescription("Ask the Panchang").performClick(); settle(); rule.onNodeWithText("Wedding muhurat").performClick(); settle()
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
