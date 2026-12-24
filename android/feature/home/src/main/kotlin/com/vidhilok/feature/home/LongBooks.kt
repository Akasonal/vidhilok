package com.vidhilok.feature.home

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/*
 * What the index of a long book holds (design durga-chapters-v5): the parts before the paath, the
 * chapters in story groups, and the parts after. Durga Saptashati, Sundarkand and Vishnu Sahasranama
 * are laid out by hand (their sections' order in the content is fixed); every other book with
 * [MIN_SECTIONS] or more sections is laid out from its section titles, so a new book needs no code.
 */

const val DURGA = "durga-saptashati"
const val SUNDARKAND = "sundarkand"
private const val VISHNU = "vishnu-sahasranama"

/** Durga Saptashati: sections 0–10 come before the paath, 11–23 are adhyay 1–13, the rest after. */
val DURGA_ADHYAYS = 11..23

/** Sundarkand: sections 4–63 are doha 1–60; before them the opening, after them the closing. */
val SUNDAR_DOHAS = 4..63

/** Shorter books (a chalisa: doha, chaupai, doha) open straight on their one page. */
private const val MIN_SECTIONS = 4

internal enum class Side { BEFORE, MAIN, AFTER }

/** One card of the index: [sections] of the book read together. [numbers]: the chapters or dohas it holds. */
internal class Part(
    val sections: IntRange,
    val side: Side,
    val title: Localized,
    val group: Int = -1,
    val numbers: IntRange? = null,
    /** Part of the full paath; the others are optional and read only when picked. */
    val needed: Boolean = true,
    /** Other spellings people search with. */
    val aliases: String = "",
) {
    /** Names the part in the saved reading record. */
    val id get() = sections.first
}

internal class StoryGroup(val name: Localized, val color: Color, val tint: Color)

internal class LongBook(
    val parts: List<Part>,
    val groups: List<StoryGroup>,
    /** "Chapter", "Doha": goes before a part's number. */
    val unit: Localized,
    /** Heading of the middle panel. */
    val mainTitle: Localized,
    /** What the middle panel's parts are, after their count. */
    val countOf: Localized,
    val searchHint: Localized,
    val suggestions: List<Localized>,
) {
    /** The full paath in reading order. */
    val path = parts.filter { it.needed }

    fun partOf(section: Int) = parts.firstOrNull { section in it.sections }

    /** What to read after [part]: the next needed part, also when [part] itself is optional. */
    fun after(part: Part) = path.firstOrNull { it.id > part.id }

    /**
     * Where to go on from: the part last open if it is not finished, else the next unread part
     * after it, else the first unread one. Null when the whole paath is read.
     */
    fun resume(last: Int, read: Set<Int>): Part? {
        val at = partOf(last)
        val unread = path.filter { it.id !in read }
        return when {
            unread.isEmpty() -> null
            at != null && at.id !in read -> at
            else -> unread.firstOrNull { it.id > last } ?: unread.first()
        }
    }

    /** The parts before the last open one: the reading record for a book opened before the app kept one. */
    fun readBefore(last: Int): Set<Int> = path.filter { it.sections.last < last }.map { it.id }.toSet()
}

private fun T(mai: String, hi: String, en: String) = Localized(mai, hi, en)
private fun T(same: String, en: String) = Localized(same, same, en)

private val STORY = listOf(
    Color(0xFF5B6299) to Color(0xFFE0E2F2),
    Color(0xFFD0653A) to Color(0xFFFBE0D1),
    Color(0xFF3A86BD) to Color(0xFFD8EAF6),
)

private fun group(k: Int, name: Localized) = StoryGroup(name, STORY[k].first, STORY[k].second)

internal fun longBook(book: Book): LongBook? = when {
    book.id == DURGA && book.chapters.size == 39 -> DURGA_BOOK
    book.id == SUNDARKAND && book.chapters.size == 69 -> SUNDAR_BOOK
    book.id == VISHNU && book.chapters.size == 6 -> vishnu(book)
    book.chapters.size >= MIN_SECTIONS -> fromTitles(book)
    else -> null
}

// ───────────────────────── Durga Saptashati ─────────────────────────

private val DURGA_BOOK: LongBook by lazy {
    fun before(i: Int, title: Localized, aliases: String, needed: Boolean = false) = Part(i..i, Side.BEFORE, title, needed = needed, aliases = aliases)
    fun after(i: Int, title: Localized, aliases: String, needed: Boolean = false) = Part(i..i, Side.AFTER, title, needed = needed, aliases = aliases)
    fun adhyay(n: Int, title: Localized, aliases: String) = (DURGA_ADHYAYS.first + n - 1).let {
        Part(it..it, Side.MAIN, title, group = if (n == 1) 0 else if (n <= 4) 1 else 2, numbers = n..n, aliases = aliases)
    }
    LongBook(
        parts = listOf(
            before(0, T("सप्तश्लोकी दुर्गा", "Saptashloki Durga"), "saptashloki 7 shlok"),
            before(1, T("108 नाम स्तोत्र", "108 names"), "ashtottar shatanama 108 naam"),
            before(2, T("पाठ-विधि", "How to do the paath"), "path vidhi niyam rules"),
            before(3, T("देवी कवच", "Devi Kavach"), "kavach kavacham kawach", needed = true),
            before(4, T("अर्गला स्तोत्र", "Argala Stotra"), "argala stotram", needed = true),
            before(5, T("कीलक", "Kilak"), "kilak keelak kilakam", needed = true),
            before(6, T("वेदोक्त रात्रिसूक्त", "Vedic Ratri Suktam"), "ratri sukt suktam ved"),
            before(7, T("तन्त्रोक्त रात्रिसूक्त", "Tantrik Ratri Suktam"), "ratri sukt suktam tantra"),
            before(8, T("देवी अथर्वशीर्ष", "Devi Atharvashirsha"), "atharvashirsha atharvashirsh"),
            before(9, T("नवार्ण मन्त्र विधि", "Navarna mantra"), "navarna mantra aim hreem kleem"),
            before(10, T("सप्तशती न्यास", "Nyasa"), "nyas nyasa"),
            adhyay(1, T("मधु-कैटभ वध", "Madhu and Kaitabha slain"), "madhu kaitabh"),
            adhyay(2, T("देवी प्रकट भेलीह", "देवी प्रकट हुईं", "The Devi appears"), "prakat mahishasur"),
            adhyay(3, T("महिषासुर वध", "Mahishasura slain"), "mahishasur mahisasur"),
            adhyay(4, T("देवता सभक स्तुति", "देवताओं की स्तुति", "The gods praise her"), "stuti shakradi"),
            adhyay(5, T("शुम्भक दूत", "शुम्भ का दूत", "Shumbha’s messenger"), "doot dut shumbh"),
            adhyay(6, T("धूम्रलोचन वध", "Dhumralochana slain"), "dhumralochan"),
            adhyay(7, T("चण्ड-मुण्ड वध", "Chanda and Munda slain"), "chand mund chamunda"),
            adhyay(8, T("रक्तबीज वध", "Raktabija slain"), "raktbeej raktabeej"),
            adhyay(9, T("निशुम्भ वध", "Nishumbha slain"), "nishumbh"),
            adhyay(10, T("शुम्भ वध", "Shumbha slain"), "shumbh"),
            adhyay(11, T("देवता सभकेँ वरदान", "देवताओं को वरदान", "A boon to the gods"), "vardan narayani stuti"),
            adhyay(12, T("पाठक महिमा", "पाठ की महिमा", "Why this paath matters"), "mahima phal"),
            adhyay(13, T("सुरथ-वैश्यकेँ वर", "सुरथ-वैश्य को वर", "Boons to Suratha"), "surath vaishya"),
            after(24, T("उपसंहार", "Closing"), "upsanhar"),
            after(25, T("ऋग्वेदोक्त देवीसूक्त", "Vedic Devi Suktam"), "devi sukt suktam rigved"),
            after(26, T("तन्त्रोक्त देवीसूक्त", "Tantrik Devi Suktam"), "devi sukt suktam ya devi sarvabhuteshu"),
            after(27, T("प्राधानिक रहस्य", "Pradhanika Rahasya"), "rahasya pradhanik"),
            after(28, T("वैकृतिक रहस्य", "Vaikritika Rahasya"), "rahasya vaikritik"),
            after(29, T("मूर्ति रहस्य", "Murti Rahasya"), "rahasya murti"),
            after(30, T("क्षमा-प्रार्थना", "Prayer for forgiveness"), "kshama prarthana maafi", needed = true),
            after(31, T("दुर्गा मानस-पूजा", "Durga Manas Puja"), "manas puja"),
            after(32, T("दुर्गाक 32 नाम", "दुर्गा के 32 नाम", "32 names of Durga"), "battis 32 naam namamala"),
            after(33, T("देवी अपराध-क्षमापन", "Devi Aparadha Kshamapana"), "aparadh kshamapan stotra"),
            after(34, T("सिद्धकुंजिका स्तोत्र", "Siddha Kunjika"), "kunjika kunjika stotra"),
            after(35, T("सम्पुट मन्त्र", "Samput mantras"), "samput mantra siddh"),
            after(36, T("देवी जीक आरती", "देवी जी की आरती", "Aarti of the Devi"), "aarti arti jagjanani", needed = true),
            after(37, T("अम्बा जीक आरती", "अम्बा जी की आरती", "Aarti of Amba ji"), "aarti arti jai ambe gauri"),
            after(38, T("देवीमयी", "Devimayi"), "devimayi"),
        ),
        groups = listOf(
            group(0, T("प्रथम चरित्र", "First episode")),
            group(1, T("मध्यम चरित्र", "Middle episode")),
            group(2, T("उत्तम चरित्र", "Final episode")),
        ),
        unit = Tx.chapter, mainTitle = T("अध्याय", "Chapters"), countOf = T("अध्याय", "chapters"),
        searchHint = T("कवच, आरती, अध्याय 8… खोजू", "कवच, आरती, अध्याय 8… खोजें", "Search Kavach, aarti, chapter 8…"),
        suggestions = listOf(T("कवच", "kavach"), T("कुंजिका", "kunjika"), T("आरती", "aarti"), T("रक्तबीज", "raktabeej")),
    )
}

// ───────────────────────── Sundarkand ─────────────────────────

private val SUNDAR_BOOK: LongBook by lazy {
    fun dohas(from: Int, to: Int, group: Int, title: Localized, aliases: String) =
        Part(SUNDAR_DOHAS.first + from - 1..SUNDAR_DOHAS.first + to - 1, Side.MAIN, title, group, from..to, aliases = aliases)
    LongBook(
        parts = listOf(
            Part(0..0, Side.BEFORE, T("जानकीनाथ जीक आरती", "जानकीनाथ जी की आरती", "Aarti of Janakinath"), needed = false, aliases = "aarti arti janki ram"),
            Part(1..1, Side.BEFORE, T("पारायण-विधि", "How to do the paath"), needed = false, aliases = "parayan vidhi niyam rules"),
            Part(2..2, Side.BEFORE, T("किष्किन्धाकाण्ड दोहा 29–30", "Kishkindha Kand, dohas 29–30"), needed = false, aliases = "kishkindha"),
            Part(3..3, Side.BEFORE, T("मंगलाचरण", "Opening verses"), aliases = "mangalacharan shlok"),
            dohas(1, 3, 0, T("समुद्र लाँघब", "समुद्र लाँघना", "Leaping the ocean"), "samudra langhna surasa"),
            dohas(4, 8, 0, T("लंकामे, विभीषण", "लंका में, विभीषण", "Lanka, Vibhishana"), "lanka vibhishan lankini"),
            dohas(9, 17, 1, T("सीता जीसँ भेंट", "सीता जी से भेंट", "Meeting Sita"), "sita mudrika"),
            dohas(18, 20, 1, T("अशोक वाटिका", "Ashoka garden"), "ashok vatika akshay"),
            dohas(21, 24, 1, T("रावणक सभा", "रावण की सभा", "Ravana’s court"), "ravan sabha"),
            dohas(25, 28, 1, T("लंका दहन", "Lanka set on fire"), "lanka dahan aag"),
            dohas(29, 34, 2, T("राम जी लग", "राम जी के पास", "Back to Shri Ram"), "ram"),
            dohas(35, 49, 2, T("विभीषणक शरण", "विभीषण की शरण", "Vibhishana’s refuge"), "vibhishan sharan"),
            dohas(50, 60, 2, T("समुद्रसँ विनती", "समुद्र से विनती", "The plea to the ocean"), "samudra vinay setu"),
            Part(64..64, Side.AFTER, T("समापन", "Closing"), aliases = "samapan"),
            Part(65..65, Side.AFTER, T("संकटमोचन हनुमानाष्टक", "Sankatmochan Hanumanashtak"), needed = false, aliases = "sankat mochan hanuman ashtak"),
            Part(66..66, Side.AFTER, T("रामायण जीक आरती", "रामायण जी की आरती", "Aarti of the Ramayana"), needed = false, aliases = "aarti arti ramayan"),
            Part(67..67, Side.AFTER, T("हनुमान जीक आरती", "हनुमान जी की आरती", "Aarti of Hanuman ji"), aliases = "aarti arti hanuman"),
            Part(68..68, Side.AFTER, T("श्रीराम-स्तुति", "Shri Ram Stuti"), needed = false, aliases = "ram stuti shri ramchandra kripalu"),
        ),
        groups = listOf(group(2, T("सागर पार", "Across the sea")), group(1, T("लंकामे", "लंका में", "In Lanka")), group(0, T("वापसी", "The return"))),
        unit = Tx.kinds.getValue("doha"), mainTitle = T("दोहा", "दोहे", "Dohas"), countOf = T("कथा-भाग", "story parts"),
        searchHint = T("सीता, लंका, दोहा 36… खोजू", "सीता, लंका, दोहा 36… खोजें", "Search Sita, Lanka, doha 36…"),
        suggestions = listOf(T("सीता", "sita"), T("लंका दहन", "lanka"), T("विभीषण", "vibhishan"), T("आरती", "aarti")),
    )
}

// ───────────────────────── the other books ─────────────────────────

private fun sectionTitles(book: Book) = book.chapters.map { it.title }

private fun vishnu(book: Book): LongBook {
    val t = sectionTitles(book)
    val aliases = listOf("purvapithika", "nyas nyasa", "dhyan dhyanam", "stotra stotram sahasranama 1000 naam", "phalshruti phal", "samapan")
    return LongBook(
        parts = t.indices.map { i -> Part(i..i, if (i < 3) Side.BEFORE else if (i == 3) Side.MAIN else Side.AFTER, t[i], aliases = aliases[i]) },
        groups = emptyList(),
        unit = T("", ""), mainTitle = T("सहस्रनाम", "1000 names"), countOf = T("स्तोत्र", "stotra"),
        searchHint = T("ध्यानम्, फलश्रुति… खोजू", "ध्यानम्, फलश्रुति… खोजें", "Search dhyanam, phalashruti…"),
        suggestions = listOf(t[2], t[3], t[4]),
    )
}

private val OPENING = Regex("परिचय|आरम्भ|आरंभ|विधि|introduction|beginning|how the puja", RegexOption.IGNORE_CASE)
private val CLOSING = Regex("आरती|समापन|निष्कर्ष|कथाक फल|कथा का फल|aarti|closing|conclusion|blessing", RegexOption.IGNORE_CASE)

/** Leading introductions go before the paath, trailing aartis and closings after it, the rest are numbered chapters. */
private fun fromTitles(book: Book): LongBook? {
    val t = sectionTitles(book)
    fun Localized.any(r: Regex) = listOfNotNull(mai, hi, en).any { r.containsMatchIn(it) }
    val first = t.indexOfFirst { !it.any(OPENING) }
    val last = t.indexOfLast { !it.any(CLOSING) }
    if (first < 0 || last < first) return null
    val main = first..last
    val adhyay = main.all { "अध्याय" in t[it].pick("hi") }
    return LongBook(
        parts = t.indices.map { i ->
            when {
                i < first -> Part(i..i, Side.BEFORE, t[i])
                i > last -> Part(i..i, Side.AFTER, t[i], aliases = if ("आरती" in t[i].pick("hi")) "aarti arti" else "")
                else -> (i - first + 1).let { Part(i..i, Side.MAIN, t[i], numbers = it..it, aliases = if (adhyay) "" else "katha story") }
            }
        },
        groups = emptyList(),
        unit = if (adhyay) Tx.chapter else T("भाग", "Part"),
        mainTitle = if (adhyay) T("अध्याय", "Chapters") else T("कथा", "Stories"),
        countOf = if (adhyay) T("अध्याय", "chapters") else T("भाग", "parts"),
        searchHint = T("नाम वा संख्या लिखि कऽ खोजू", "नाम या संख्या लिखकर खोजें", "Search by name or number"),
        suggestions = (listOf(t[first], t[last]) + listOfNotNull(t.lastOrNull { it.any(CLOSING) })).distinct(),
    )
}

// ───────────────────────── reading time ─────────────────────────

/** Minutes to read these sections: a verse takes about 16 seconds, prose goes by its length. */
internal fun minutesOf(book: Book, sections: IntRange): Int = maxOf(1, rawMinutes(book, sections).roundToInt())

private fun rawMinutes(book: Book, sections: IntRange) =
    sections.sumOf { i -> book.chapters[i].verses.sumOf { v -> if (v.kind == "prose") v.text.length / 800.0 else 0.27 } }

internal fun minutesOf(book: Book, parts: List<Part>): Int = maxOf(1, parts.sumOf { rawMinutes(book, it.sections) }.roundToInt())

internal fun timeText(minutes: Int, lang: String): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "${num(m, lang)} ${Tx.minutes.pick(lang)}"
        lang == "en" -> "$h h" + if (m > 0) " $m min" else ""
        else -> "${num(h, lang)} ${if (h > 1 && lang == "hi") "घंटे" else "घंटा"}" + if (m > 0) " ${num(m, lang)} मि." else ""
    }
}

// ───────────────────────── search ─────────────────────────

/** A result: [section] is where reading starts (doha 36 inside its part), [number] what the person typed. */
internal class PartHit(val part: Part, val section: Int, val number: Int?)

private val NASAL = Regex("[ङञणनम]्(?=[क-ह])")
private val DROP = Regex("[\u093C\u094D\u200B-\u200D]")
private val NUMBER = Regex("\\d+")

/** Lower case, plain digits, one spelling for कुञ्जिका / कुंजिका, no nukta or halant. */
private fun norm(s: String): String = s.lowercase()
    .map { c -> if (c in '०'..'९') '0' + (c - '०') else c }.joinToString("")
    .replace(NASAL, "ं").replace(DROP, "").replace('ँ', 'ं')

internal fun LongBook.search(book: Book, query: String): List<PartHit> {
    val q = norm(query).trim()
    if (q.isEmpty()) return emptyList()
    val number = NUMBER.find(q)?.value?.toIntOrNull()
    val words = q.split(Regex("\\s+"))
    val plain = words.map { it.replace(NUMBER, "") }.filter { it.isNotEmpty() }
    return parts.mapNotNull { p ->
        val own = p.sections.takeIf { it.first == it.last }?.let { book.chapters[it.first].title }
        val names = listOfNotNull(p.title.mai, p.title.hi, p.title.en, own?.hi, own?.en, p.aliases).joinToString(" ")
        val unitWords = if (p.numbers != null) listOfNotNull(unit.mai, unit.hi, unit.en).joinToString(" ") + " adhyay ch" else ""
        val hay = norm("$names $unitWords")
        when {
            number != null && p.numbers != null && number in p.numbers && plain.all { it in hay } ->
                PartHit(p, p.sections.first + number - p.numbers.first, number)
            // A number that is part of a name ("108 names"), or no number at all.
            words.all { it in hay } -> PartHit(p, p.sections.first, null)
            else -> null
        }
    }
}
