package com.vidhilok.feature.home

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import java.time.LocalDate

/*
 * One question a day, made from that day's real panchang, and "my sky": the nakshatras whose star was
 * won by answering right. Home and the Panchang tab read and write the same answers, kept on the phone.
 */

/** [right] is the index of the right option; [why] explains it. */
internal data class DayQuiz(val question: String, val options: List<String>, val right: Int, val why: String)

/** The picture shown with a question. */
internal enum class PanQuizArt { MOON, STARS, COMPASS }

/** A question with its pictures: [art] above it, [gods] on the options. */
internal class PanQuiz(val quiz: DayQuiz, val art: PanQuizArt?, val gods: List<PanGod>?)

/** The same question in every language and on every screen; null outside the edition. */
internal fun Panchang.quizFor(date: LocalDate, lang: String): DayQuiz? = panQuiz(date, lang)?.quiz

/** The right answer put among two others, its place ([slot]) changing from day to day. */
private fun <T> mixed(ok: T, others: List<T>, slot: Int): List<T> = others.toMutableList().apply { add(slot, ok) }

internal fun Panchang.panQuiz(date: LocalDate, lang: String): PanQuiz? {
    val x = book.day(date) ?: return null
    val t = PanTx(lang)
    val i = book.index(date)
    val slot = i % 3
    return when ((i + 1) % 5) {
        0 -> PanQuiz(
            DayQuiz(
                t("आइक चान देखू। ओ बढ़ि रहल छथि वा घटि रहल छथि?", "आज का चाँद देखें। वह बढ़ रहा है या घट रहा है?", "Look at today’s Moon. Is it growing or shrinking?"),
                listOf(t("बढ़ि रहल छथि", "बढ़ रहा है", "Growing"), t("घटि रहल छथि", "घट रहा है", "Shrinking")),
                if (x.x.shukla) 0 else 1,
                if (x.x.shukla) t("शुक्ल पक्षमे चान सब दिन बढ़ैत छथि, पूर्णिमा धरि।", "शुक्ल पक्ष में चाँद रोज़ बढ़ता है, पूर्णिमा तक।", "In Shukla paksha the Moon grows every day, up to Purnima.")
                else t("कृष्ण पक्षमे चान सब दिन घटैत छथि, अमावस्या धरि।", "कृष्ण पक्ष में चाँद रोज़ घटता है, अमावस्या तक।", "In Krishna paksha the Moon shrinks every day, down to Amavasya."),
            ),
            PanQuizArt.MOON, null,
        )
        1 -> {
            fun sign(k: Int) = t(PanWords.NAK[k % 27].sign)
            val nak = t.nak(x)
            PanQuiz(
                DayQuiz(
                    t("चान $nak नक्षत्रमे छथि। एकर चिह्न की अछि?", "चाँद $nak नक्षत्र में है। इसका चिह्न क्या है?", "The Moon is in $nak. What is its sign?"),
                    mixed(sign(x.nak), listOf(sign(x.nak + 5), sign(x.nak + 14)), slot), slot,
                    t("${nak}क चिह्न अछि: ${sign(x.nak)}।", "$nak का चिह्न है: ${sign(x.nak)}।", "The sign of $nak is ${sign(x.nak)}."),
                ),
                PanQuizArt.STARS, null,
            )
        }
        3 -> {
            val day = t.weekday(date)
            val dirs = mixed(x.dik, listOf(PanDir.N, PanDir.E, PanDir.S, PanDir.W).filter { it != x.dik }.take(2), slot)
            PanQuiz(
                DayQuiz(
                    t("आइ कोन दिशाक यात्रा टारल जाइत अछि?", "आज किस दिशा की यात्रा टालते हैं?", "Which direction is avoided for travel today?"),
                    dirs.map { t.dir(it) }, slot,
                    t("$day केँ ${t.dir(x.dik)}मे दिशाशूल होइत अछि।", "$day को ${t.dir(x.dik)} में दिशाशूल होता है।", "On $day Dishashool lies to the ${t.dir(x.dik).lowercase()}."),
                ),
                PanQuizArt.COMPASS, null,
            )
        }
        4 -> firstFestival(date, t, slot) ?: weekdayGod(x, t, slot)
        else -> weekdayGod(x, t, slot)
    }
}

/** Which of three coming festivals is first; null near the end of the edition, when three are not left. */
private fun Panchang.firstFestival(date: LocalDate, t: PanTx, slot: Int): PanQuiz? {
    val next = mutableListOf<Pair<LocalDate, PanSpecial>>()
    var d = date.plusDays(1)
    while (!d.isAfter(last) && next.size < 3) {
        val s = book.special(d).firstOrNull { it.pictured && !PanBook.MINOR.containsMatchIn(it.hi) }
        if (s != null && next.none { it.second.god == s.god }) next.add(d to s)
        d = d.plusDays(1)
    }
    if (next.size < 3) return null
    val (day, s) = next[0]
    val todo = s.kind?.todo?.let { t(it) }.orEmpty()
    val order = mixed(next[0], next.drop(1), slot)
    return PanQuiz(
        DayQuiz(
            t("एहिमे सबसँ पहिने कोन पाबनि आओत?", "इनमें सबसे पहले कौन सा पर्व आएगा?", "Which of these comes first?"),
            order.map { t.name(it.second) }, slot,
            t("${t.name(s)} ${t.date(day)} केँ अछि। $todo।", "${t.name(s)} ${t.date(day)} को है। $todo।", "${t.name(s)} is on ${t.date(day)}. $todo."),
        ),
        null, order.map { it.second.god ?: PAN_VAAR[it.first.sundayIndex()] },
    )
}

private fun weekdayGod(x: PanDay, t: PanTx, slot: Int): PanQuiz {
    val god = PAN_VAAR[x.w]
    val others = listOf(PanGod.SURYA, PanGod.SHIV, PanGod.GANESH, PanGod.VISHNU, PanGod.DURGA).filter { it != god }.drop(slot).take(2)
    val gods = mixed(god, others, slot)
    val day = t.weekday(x.date)
    return PanQuiz(
        DayQuiz(t("$day किनकर पूजाक दिन थिक?", "$day किसकी पूजा का दिन है?", "Whose day is $day?"), gods.map { t(it.title) }, slot, t(PanWords.VAAR[x.w])),
        null, gods,
    )
}

/** The answers given, by day: the option's index, or -1 for "just tell me". */
internal object QuizPrefs {
    private const val ANSWERS = "quiz_answers"
    private const val SKY = "sky"

    /** Read in composition, it draws the screen again when an answer is given on any screen. */
    private val changes = mutableIntStateOf(0)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("vidhilok_sky", Context.MODE_PRIVATE)

    fun answered(c: Context): Map<LocalDate, Int> {
        changes.intValue
        return prefs(c).getStringSet(ANSWERS, null).orEmpty().mapNotNull { s ->
            runCatching { LocalDate.parse(s.substringBefore('=')) to s.substringAfter('=').toInt() }.getOrNull()
        }.toMap()
    }

    /**
     * Keeps [option] for [date]. A right answer wins the star of that day's nakshatra. A wrong one may be
     * tried again; a right answer and "just tell me" (-1) stand.
     */
    fun answer(c: Context, date: LocalDate, option: Int) {
        val p = Panchang.get(c)
        val right = p.quizFor(date, "hi")?.right ?: return
        val all = answered(c)
        if (all[date] == right || all[date] == -1) return
        val e = prefs(c).edit().putStringSet(ANSWERS, (all + (date to option)).map { "${it.key}=${it.value}" }.toSet())
        val nak = p.book.day(date)?.nak
        if (option == right && nak != null) e.putStringSet(SKY, (sky(c) + nak).map { it.toString() }.toSet())
        e.apply()
        changes.intValue++
    }

    /** The nakshatras (0–26) whose star has been won. Empty until the first right answer. */
    fun sky(c: Context): Set<Int> {
        changes.intValue
        return prefs(c).getStringSet(SKY, null).orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 0..26 }.toSet()
    }
}
