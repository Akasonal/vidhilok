package com.vidhilok.feature.home

import androidx.compose.ui.graphics.Color

val Saffron = Color(0xFFF07B2B)
val SaffronDeep = Color(0xFFD25E17)


// ───────────────────────── continue reading ─────────────────────────

/** Where the reader stopped in a long book: a short line and how far through it is; null if not tracked. */
fun readingSpot(bookId: String, chapter: Int, lang: String): Pair<String, Float>? = when {
    bookId == DURGA && chapter in DURGA_ADHYAYS -> "${Tx.chapter.pick(lang)} ${num(chapter - DURGA_ADHYAYS.first + 1, lang)}" to (chapter - DURGA_ADHYAYS.first) / 13f
    bookId == SUNDARKAND && chapter in SUNDAR_DOHAS -> "${Tx.kinds.getValue("doha").pick(lang)} ${num(chapter - SUNDAR_DOHAS.first + 1, lang)}" to (chapter - SUNDAR_DOHAS.first) / 60f
    else -> null
}
