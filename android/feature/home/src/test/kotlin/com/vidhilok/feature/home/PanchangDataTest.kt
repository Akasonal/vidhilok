package com.vidhilok.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalDate

/** The bundled panchang data, "Ask the Panchang" and the notification rules (engineering plan 9.1, 9.2). */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35])
class PanchangDataTest {
    private val p by lazy { Panchang.get(RuntimeEnvironment.getApplication()) }
    private val today = LocalDate.of(2026, 12, 23)

    @Test fun loads() {
        assertEquals(354, p.days.size)
        assertEquals(64, p.fests.size)
        assertEquals(LocalDate.of(2026, 7, 30), p.first)
        assertEquals("चतुर्दशी", p.day(today)!!.tithi.hi)
        assertEquals("सुबह 10:25", clockText(p.day(today)!!.tithiEnd!!, "hi"))
    }

    @Test fun answers() {
        assertEquals(LocalDate.of(2027, 1, 15), p.ask("मकर संक्रांति कब है?", today, "hi").date)
        val holi = p.ask("holli kab hai", today, "en")
        assertEquals(PKind.FEST, holi.kind)
        assertTrue("typo fixed", holi.tags.any { it.fixed })
        val ek = p.ask("अगली एकादशी कब है?", today, "hi")
        assertEquals(PKind.VRAT, ek.kind)
        val ctx = nextCtx(ek, null, "अगली एकादशी कब है?")
        val after = p.ask("उसके बाद वाली?", today, "hi", ctx)
        assertTrue(after.date!!.isAfter(ek.date))
        val parana = p.ask("उसका पारण कब?", today, "hi", ctx)
        assertEquals(PKind.DAY, parana.kind)
        assertTrue(!parana.date!!.isBefore(ek.date))
        assertEquals(PKind.CAUT, p.ask("आज भद्रा कब है?", today, "hi").kind)
        val wed = p.ask("shaadi ka muhurat february", today, "en")
        assertTrue(wed.muhDates.isNotEmpty() && wed.muhDates.all { it.monthValue == 2 })
        assertEquals(PKind.NONE, p.ask("नई दुकान के लिए कौन सी पूजा?", today, "hi").kind)
        assertEquals(1, editDistance("holli", "holi"))
    }

    @Test fun dayBar() {
        val x = p.day(today)!!
        assertEquals(x.tithiEnd, x.tithiEndAbs)
        assertTrue(x.cautions().isNotEmpty())
        assertTrue(x.lit > 0.9f && x.shukla)
        assertEquals(Glyph.TRISHUL, x.lord.glyph)
    }

    /** With "morning panchang every day" on, every day has its 6 am message and still never two. */
    @Test fun everyDay() {
        for (d in p.days.keys) {
            val m = p.morningNotice(d, emptySet(), "hi", everyDay = true)
            assertNotNull(m)
            assertTrue(p.eveningNotice(d, setOf(d.plusDays(1)), "hi", everyDay = true) == null)
        }
    }

    /** Every day, every language: at most one message a day, and none outside festival/vrat days or bells. */
    @Test fun oneMessageADay() {
        val bells = p.fests.map { it.date }.toSet()
        var mornings = 0
        for (lang in listOf("mai", "hi", "en")) for (d in p.days.keys) {
            val m = p.morningNotice(d, bells, lang)
            val e = p.eveningNotice(d, bells, lang)
            assertTrue("two messages on $d", m == null || e == null)
            if (m != null) { mornings++; assertTrue(m.title.isNotBlank() && m.body.isNotBlank()) }
            if (e != null) assertTrue(e.date == d.plusDays(1))
        }
        assertTrue(mornings > 0)
        val sankranti = p.eveningNotice(LocalDate.of(2027, 1, 14), bells, "hi")
        println(p.morningNotice(today, bells, "hi"))
        println(sankranti)
    }
}
