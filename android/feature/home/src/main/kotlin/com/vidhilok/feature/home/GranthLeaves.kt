package com.vidhilok.feature.home

/*
 * How a book is laid on the reader's leaves (design granth-v4): long verses and prose are cut into
 * pieces that fit the eye, short rubrics and "so-and-so spoke" lines go with the verse after them,
 * and the pieces are dealt out over pages by their measured heights.
 */

internal sealed interface Bit {
    /** The arch and the book's name, at the very beginning. */
    data object Title : Bit
    data class Head(val ch: Int) : Bit
    /** A chapter of Durga Saptashati: its story, on a page of its own. */
    data class Adhyay(val ch: Int) : Bit
    data class Fold(val ch: Int, val verses: List<Verse>) : Bit

    /**
     * One step of the reading. [piece]: the words shown, all of [verse] or a part of it, the [last] one
     * or not; [lead]: the short lines that stand over it.
     */
    data class Text(val ch: Int, val verse: Verse, val piece: Verse, val last: Boolean, val lead: List<Verse>) : Bit
}

/** Is this a place the reading stops at? */
internal val Bit.stop get() = this is Bit.Text || this is Bit.Adhyay

private const val LONG = 210
private const val ENDS = "।॥.?!"

/** Sentences with their stops; a scrap without letters ("१ ॥") stays with the sentence before it. */
internal fun sentences(t: String): List<String> {
    val cut = ArrayList<String>()
    var from = 0; var i = 0
    while (i < t.length) {
        if (t[i] in ENDS) {
            while (i + 1 < t.length && (t[i + 1] in ENDS || t[i + 1] in "”’\"')")) i++
            cut += t.substring(from, i + 1); from = i + 1
        }
        i++
    }
    if (from < t.length) cut += t.substring(from)
    val out = ArrayList<String>()
    for (s in cut) if (out.isNotEmpty() && (s.none { it.isLetter() } || out.last().none { it.isLetter() })) out[out.lastIndex] = out.last() + s else out += s
    return out
}

/** The pieces a verse is read in: prose by sentences, near [LONG] letters each; a long poem four lines at a time. */
internal fun piecesOf(v: Verse): List<String> {
    val t = v.text.trim()
    val lines = t.lines().filter { it.isNotBlank() }
    if (t.length > LONG && (v.kind == "prose" || lines.size < 3)) {
        val out = ArrayList<String>()
        for (s in sentences(t)) if (out.isNotEmpty() && out.last().length + s.length <= LONG * 1.15f) out[out.lastIndex] = out.last() + s else out += s
        return out.map { it.trim() }.filter { it.isNotEmpty() }
    }
    if (lines.size <= 6) return listOf(t)
    val four = lines.chunked(4).toMutableList()
    // A single line is not left standing alone.
    if (four.last().size == 1) { val l = four.removeAt(four.lastIndex); four[four.lastIndex] = four.last() + l }
    return four.map { it.joinToString("\n") }
}

/** The whole reading, in order. [unfolded]: chapters whose viniyoga and dhyana are open. */
internal fun bitsOf(book: Book, chapters: List<Int>, long: Boolean, unfolded: Collection<Int>): List<Bit> = buildList {
    if (!(long && book.id == DURGA && chapters.firstOrNull() in DURGA_ADHYAYS)) add(Bit.Title)
    for (ch in chapters) {
        if (long && book.id == DURGA && ch in DURGA_ADHYAYS) add(Bit.Adhyay(ch)) else if (book.chapters.size > 1) add(Bit.Head(ch))
        val (folded, rest) = foldOpening(book, ch)
        if (folded.isNotEmpty() && ch !in unfolded) add(Bit.Fold(ch, folded))
        val verses = if (ch in unfolded) folded + rest else rest
        val lead = ArrayList<Verse>()
        // Short lines with no verse of their own to follow them are read as they are.
        fun alone() { if (lead.isNotEmpty()) { val v = lead.removeAt(lead.lastIndex); add(Bit.Text(ch, v, v, true, lead.toList())); lead.clear() } }
        for (v in verses) {
            if (rubric(v) || speaks(v)) { if (lead.size == 3) alone(); lead += v; continue }
            val pieces = piecesOf(v)
            pieces.forEachIndexed { i, p ->
                add(Bit.Text(ch, v, if (pieces.size == 1) v else v.copy(id = "${v.id}#$i", text = p), i == pieces.lastIndex, if (i == 0) lead.toList() else emptyList()))
            }
            lead.clear()
        }
        alone()
    }
}

/**
 * Deals bits over pages [room] high. [keep]: this bit must not be the last of its page (a heading).
 * [alone]: this bit has a page to itself. A run that is taller than a page is broken where it must be;
 * a single bit taller than a page gets its own, which then scrolls.
 */
internal fun leavesOf(heights: List<Float>, keep: List<Boolean>, alone: List<Boolean>, room: Float): List<IntRange> {
    val pages = ArrayList<IntRange>()
    var start = 0; var used = 0f; var i = 0
    fun close(end: Int) { if (end > start) pages += start until end; start = end; used = 0f }
    while (i < heights.size) {
        if (alone[i]) { close(i); close(i + 1); i++; continue }
        var j = i
        while (keep[j] && j + 1 < heights.size && !alone[j + 1]) j++
        val run = (i..j).sumOf { heights[it].toDouble() }.toFloat()
        if (used > 0f && used + run > room) close(i)
        for (k in i..j) {
            if (used > 0f && used + heights[k] > room) close(k)
            used += heights[k]
        }
        i = j + 1
    }
    close(heights.size)
    return pages
}
