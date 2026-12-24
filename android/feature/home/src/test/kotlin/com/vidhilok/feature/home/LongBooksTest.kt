package com.vidhilok.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LongBooksTest {
    private fun book(id: String, titles: List<String>) =
        Book(id, Localized(id, id, id), null, checked = true, chapters = titles.mapIndexed { i, t -> Chapter(i + 1, Localized(t, t, t), listOf(Verse("$i", 1, "shloka", "॥"))) })

    private val durga = book(DURGA, List(39) { "पाठ $it" })
    private val sundar = book(SUNDARKAND, List(69) { "दोहा $it" })
    private val satya = book("satyanarayan-katha", listOf("प्रथम अध्याय", "द्वितीय अध्याय", "तृतीय अध्याय", "चतुर्थ अध्याय", "पंचम अध्याय", "आरती"))
    private val sama = book("sama-chakeva", listOf("परिचय", "पहिल कथा", "दोसर कथा", "सामा–खेल: परम्परा आ विधान", "निष्कर्ष"))
    private val jitiya = book("jitiya-vrat-katha", listOf("कथाक आरम्भ", "जीमूतवाहनक कथा", "चील्ह आ सियारिनक कथा", "कथाक फल"))
    private val madhu = book("madhushravani", listOf("परिचय", "पूजाक विधि", "विषहराक कथा", "बिहुला आ बाला लखन्दरक कथा", "गौरी आ शंकरक कथा", "समापन"))
    private val vishnu = book("vishnu-sahasranama", listOf("पूर्वपीठिका", "पूर्वन्यास", "ध्यानम्", "स्तोत्रम्", "फलश्रुति", "समापन श्लोक"))

    @Test fun everySectionIsInExactlyOnePartInOrder() {
        for (b in listOf(durga, sundar, satya, sama, jitiya, madhu, vishnu)) {
            assertEquals(b.id, b.chapters.indices.toList(), longBook(b)!!.parts.flatMap { it.sections })
        }
    }

    @Test fun panelsOfTheSmallerBooks() {
        fun sides(b: Book) = longBook(b)!!.parts.groupingBy { it.side }.eachCount().let { m -> Side.entries.map { m[it] ?: 0 } }
        assertEquals(listOf(0, 5, 1), sides(satya))
        assertEquals(listOf(1, 3, 1), sides(sama))
        assertEquals(listOf(1, 2, 1), sides(jitiya))
        assertEquals(listOf(2, 3, 1), sides(madhu))
        assertEquals(listOf(3, 1, 2), sides(vishnu))
    }

    @Test fun shortBooksHaveNoIndex() = assertNull(longBook(book("hanuman-chalisa", listOf("दोहा", "चौपाई", "दोहा"))))

    @Test fun durgaPaathOrder() {
        val long = longBook(durga)!!
        assertEquals(listOf(3, 4, 5) + (11..23) + listOf(30, 36), long.path.map { it.id })
        assertEquals(11, long.after(long.partOf(5)!!)!!.id)
        assertEquals(11, long.after(long.partOf(8)!!)!!.id) // an optional part leads back into the paath
        assertNull(long.after(long.partOf(36)!!))
    }

    @Test fun resumes() {
        val long = longBook(durga)!!
        assertEquals(3, long.resume(-1, emptySet())!!.id)
        assertEquals(14, long.resume(14, long.readBefore(14))!!.id) // an older version's reader goes on from its chapter
        assertEquals(15, long.resume(14, long.readBefore(14) + 14)!!.id)
        assertNull(long.resume(36, long.path.map { it.id }.toSet()))
    }

    @Test fun search() {
        val long = longBook(durga)!!
        fun ids(q: String) = long.search(durga, q).map { it.section }
        for (q in listOf("कवच", "kavach", "Kavach")) assertTrue(q, 3 in ids(q))
        for (q in listOf("8", "८", "अध्याय 8", "chapter 8")) assertEquals(q, 18, long.search(durga, q).first { it.number != null }.section)
        assertEquals(ids("कुंजिका"), ids("कुञ्जिका"))
        assertEquals(listOf(34), ids("kunjika"))
        assertEquals(listOf(36, 37), ids("आरती"))
        assertTrue(ids("zzz").isEmpty())

        val doha = longBook(sundar)!!.search(sundar, "दोहा 36").first { it.number != null }
        assertEquals(SUNDAR_DOHAS.first + 35, doha.section)
        assertEquals(35..49, doha.part.numbers)
        assertNotNull(longBook(satya)!!.search(satya, "aarti").singleOrNull())
    }
}
