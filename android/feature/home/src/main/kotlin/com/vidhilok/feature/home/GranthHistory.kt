package com.vidhilok.feature.home

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import kotlin.math.roundToInt

/** One day's reading: seconds and verses for each book. */
internal class DayRead(val date: LocalDate, val books: Map<String, Read>) {
    class Read(val seconds: Int, val verses: Int)

    val seconds = books.values.sumOf { it.seconds }
    val verses = books.values.sumOf { it.verses }
    val lit = verses > 0 || seconds >= 20
    val minutes = if (!lit) 0 else maxOf(1, (seconds / 60f).roundToInt())
    /** The book most read that day. */
    val book: String? = if (!lit) null else books.maxByOrNull { it.value.seconds * 100L + it.value.verses }?.key

    /** "book:seconds:verses;…", as kept on the phone. */
    fun text() = books.entries.joinToString(";") { "${it.key}:${it.value.seconds}:${it.value.verses}" }

    fun plus(book: String, seconds: Int, verses: Int): DayRead {
        val was = books[book]
        return DayRead(date, books + (book to Read((was?.seconds ?: 0) + seconds, (was?.verses ?: 0) + verses)))
    }

    companion object {
        fun parse(date: LocalDate, text: String?): DayRead = DayRead(
            date,
            text.orEmpty().split(';').mapNotNull { part ->
                val bits = part.split(':')
                val s = bits.getOrNull(1)?.toIntOrNull(); val v = bits.getOrNull(2)?.toIntOrNull()
                if (bits.size == 3 && s != null && v != null) bits[0] to Read(s, v) else null
            }.toMap(),
        )
    }
}

/** What "My reading" shows. It is written by the reader, on this phone only, and nothing of it is sent. */
internal class GranthHistory private constructor(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("vidhilok_granth", Context.MODE_PRIVATE)
    private var version by mutableIntStateOf(0) // redraws whoever shows it

    private fun key(day: LocalDate) = "day/$day"

    fun day(day: LocalDate): DayRead {
        version
        return DayRead.parse(day, p.getString(key(day), null))
    }

    /** The last seven days, today last. */
    fun week(today: LocalDate): List<DayRead> = (6 downTo 0).map { day(today.minusDays(it.toLong())) }

    /** Days read in a row up to today; a day not read yet today does not break it. */
    fun streak(today: LocalDate): Int {
        val from = if (day(today).lit) today else today.minusDays(1)
        return generateSequence(from) { it.minusDays(1) }.takeWhile { day(it).lit }.take(60).count()
    }

    fun add(book: String, seconds: Int, verses: Int, today: LocalDate = LocalDate.now()) {
        val e = p.edit().putString(key(today), day(today).plus(book, seconds, verses).text()).putLong("last/$book", System.currentTimeMillis())
        // Older days are of no use to the page.
        val oldest = key(today.minusDays(60))
        p.all.keys.filter { it.startsWith("day/") && it < oldest }.forEach { e.remove(it) }
        e.apply()
        version++
    }

    /** When the book was last read, 0 if never. */
    fun lastRead(book: String): Long { version; return p.getLong("last/$book", 0L) }

    companion object {
        @Volatile private var one: GranthHistory? = null
        fun get(ctx: Context) = one ?: synchronized(this) { one ?: GranthHistory(ctx).also { one = it } }
    }
}
