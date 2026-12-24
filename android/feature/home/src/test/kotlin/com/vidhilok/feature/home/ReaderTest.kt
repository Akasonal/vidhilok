package com.vidhilok.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTest {
    private val words = WORD.findAll("जय हनुमान ज्ञान गुन सागर।\nजय कपीस तिहुँ लोक उजागर॥ १ ॥\nराम दूत अतुलित बल धामा।").map { it.value }.toList()

    @Test fun wordsLeaveOutDandasAndNumbers() = assertEquals(15, words.size)

    @Test fun hearsAsThePhoneWritesIt() {
        // The phone writes modern spellings: गुण for गुन, तीहुं for तिहुँ.
        assertEquals(5, follow(words, 0, "जय हनुमान ज्ञान गुण सागर".split(" ")))
        assertEquals(10, follow(words, 5, "जय कपीश तीहुं लोक उजागर".split(" ")))
    }

    @Test fun aMissedWordDoesNotStopIt() = assertEquals(5, follow(words, 0, "जय ज्ञान सागर".split(" ")))

    @Test fun otherTalkDoesNotMoveIt() = assertEquals(0, follow(words, 0, "चाय बना दो बेटा".split(" ")))

    @Test fun neverJumpsFarAhead() = assertEquals(0, follow(words, 0, listOf("अतुलित")))

    @Test fun shortWordsMustMatch() { assertFalse(nearWord("के", "को")); assertTrue(nearWord("चरण", "चरन")) }

    @Test fun viniyogaAndDhyanaFoldBeforeTheFirstSpeaker() {
        fun v(t: String) = Verse(t, 1, "shloka", t)
        val texts = listOf("ध्यानम्", "ॐ उद्यद्भानुसहस्रकान्तिम्", "‘ॐ’ ऋषिरुवाच॥१॥", "निहन्यमानं तत्सैन्यम्")
        val t = Localized("x", "x", "x")
        val book = Book(DURGA, t, null, checked = true, chapters = List(39) { Chapter(it + 1, t, texts.map(::v)) })
        assertEquals(2 to 2, foldOpening(book, 13).let { it.first.size to it.second.size })
        assertEquals(0, foldOpening(book, 3).first.size) // Kavach keeps its opening
    }
}
