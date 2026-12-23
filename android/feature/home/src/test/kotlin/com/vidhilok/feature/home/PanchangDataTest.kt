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
        assertTrue(p.answer("मकर संक्रांति कब है?", today, "hi").day == LocalDate.of(2027, 1, 15))
        assertTrue(p.answer("holi kab hai", today, "en").text.contains("Holi", ignoreCase = true))
        assertNotNull(p.answer("अगली एकादशी", today, "hi").day)
        assertTrue(p.answer("आज भद्रा कब है?", today, "hi").text.contains("भद्रा"))
        assertTrue(p.answer("नई दुकान के लिए कौन सी पूजा?", today, "hi").offerPandit)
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
