package com.vidhilok.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/*
 * Granth Sangrah (design v4): how each book looks, the words of the library screens in all three
 * languages side by side (so a Maithili reviewer sees them together), and the Mithila festival year.
 */

// ───────────────────────── line-art emblems (48 × 48 box, drawn as strokes) ─────────────────────────

/** A circle as SVG path data. */
private fun c(cx: Float, cy: Float, r: Float) = "M${cx - r} $cy a$r $r 0 1 0 ${2 * r} 0 a$r $r 0 1 0 ${-2 * r} 0"

enum class Emblem(val d: String) {
    GADA(c(24f, 15f, 9f) + "M17 11h14M16.5 16h15M18 20.5h12M24 24v17M20 41h8"),
    ARROW("M10 38 37 11M37 11h-9M37 11v9M10 38l2-7M10 38l7-2M14 34l2-7M14 34l7-2"),
    CHAKRA(c(24f, 24f, 14f) + c(24f, 24f, 4f) + "M24 10v10M24 28v10M10 24h10M28 24h10M14 14l7 7M27 27l7 7M34 14l-7 7M21 27l-7 7"),
    WAVES("M8 30c3-3 6-3 8 0s5 3 8 0 5-3 8 0 5 3 8 0M8 37c3-3 6-3 8 0s5 3 8 0 5-3 8 0 5 3 8 0M12 26 21 12l5 7 4-5 7 12"),
    TRISHUL("M24 8v34M14 12c0 8 4 12 10 12s10-4 10-12M14 12l-2 4M34 12l2 4M24 8l-3 5M24 8l3 5M20 30h8"),
    LOTUS("M24 36c-6-5-6-14 0-22 6 8 6 17 0 22zM24 36c-8 0-14-6-15-14 7 0 12 4 15 9M24 36c8 0 14-6 15-14-7 0-12 4-15 9M12 40h24"),
    SUN(c(24f, 24f, 9f) + "M24 7v6M24 35v6M7 24h6M35 24h6M12 12l4 4M32 32l4 4M36 12l-4 4M16 32l-4 4"),
    BIRDS("M9 30c4-10 15-14 25-9l7-2-3 6c0 8-8 14-18 13-5 0-8-3-11-8zM17 27c5-2 9-1 12 3" + c(33f, 23f, 1.3f) + "M9 30 4 25M9 30l-5 3M19 36l-1 6M25 36v6"),
    MODAK("M12 36c0-9 5-19 12-25 7 6 12 16 12 25zM18 36c0-8 2-15 6-21M30 36c0-8-2-15-6-21M10 36h28v3a3 3 0 0 1-3 3H13a3 3 0 0 1-3-3z"),
    DAMRU("M14 10h20L26 24l8 14H14l8-14zM22 24h4M14 10c-3 2-5 5-6 8M34 38c3-2 5-5 6-8" + c(8f, 20f, 2f) + c(40f, 28f, 2f)),
    KALASH("M15 23c-4 5-3 12 3 16h12c6-4 7-11 3-16zM17 23h14M20 19h8l-1 4h-6zM24 19c-4-4-2-9 0-12 2 3 4 8 0 12"),
    TREE(c(24f, 16f, 10f) + "M24 42V24M24 30l-6-5M24 28l6-4M17 34v8M31 34v8M13 42h22"),
    NAG("M12 40c11 0 15-5 11-10s-11-6-7-12 13-4 13-10" + c(31f, 8f, 3.5f) + "M34 9l4 1"),
    MOON("M30 7a16 16 0 1 0 11 27A13 13 0 0 1 30 7z"),
    LEAF("M24 41C9 31 9 16 17 10c3 3 7 3 7 3s4 0 7-3c8 6 8 21-7 31zM24 13v28"),
    CHHATH("M12 30a12 12 0 0 1 24 0M24 10v4M13 16l3 3M35 16l-3 3M6 35c3-2 6-2 9 0s6 2 9 0 6-2 9 0 6 2 9 0M10 41c3-2 6-2 9 0s6 2 9 0 6-2 9 0"),
    KITE("M24 6l12 14-12 14-12-14zM24 6v28M12 20h24M24 34c-2 4 2 6 0 9"),
    VEENA(c(14f, 34f, 7f) + "M19 29 38 10" + c(38f, 10f, 3f) + "M23 29l2 2M27 25l2 2M31 21l2 2"),
    DROPS("M16 25c-4 5-4 10 0 12s8-1 6-6-6-6-6-6zM31 9c-4 5-4 10 0 12s8-1 6-6-6-6-6-6zM34 29c-3 4-3 7 0 8s6-1 4-4-4-4-4-4z"),
    BOOK("M12 10h20a4 4 0 0 1 4 4v24H16a4 4 0 0 1-4-4zM12 34a4 4 0 0 1 4-4h20M18 17h12M18 22h9"),
}

/** Draws an [Emblem] in [color], filling the canvas. */
@Composable
fun EmblemIcon(emblem: Emblem, color: Color, modifier: Modifier, strokeWidth: Float = 2.2f) {
    val path: Path = remember(emblem) { PathParser().parsePathString(emblem.d).toPath() }
    Canvas(modifier) {
        val k = size.minDimension / 48f
        translate((size.width - 48f * k) / 2, (size.height - 48f * k) / 2) {
            scale(k, k, pivot = Offset.Zero) {
                drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

// ───────────────────────── each book's look ─────────────────────────

/** Reading layout: one page; one page with a jump-anywhere mala (long books); or chapter by chapter (Durga). */
enum class Layout { SCROLL, MAP, CHAPTERS }

/** [cat]: 1 chalisa, 2 stotra, 3 paath, 4 katha (the filter chips). */
data class BookLook(val emblem: Emblem, val c1: Color, val c2: Color, val accent: Color, val cat: Int)

private val LOOKS = mapOf(
    "hanuman-chalisa" to BookLook(Emblem.GADA, Color(0xFFF4A261), Color(0xFFE0652A), Color(0xFFE8762B), 1),
    "bajrang-baan" to BookLook(Emblem.ARROW, Color(0xFFD7A56E), Color(0xFFA86B35), Color(0xFFB9763C), 2),
    "ganesh-stuti" to BookLook(Emblem.MODAK, Color(0xFF8CCB8A), Color(0xFF3E9467), Color(0xFF3E9467), 2),
    "shiv-chalisa" to BookLook(Emblem.DAMRU, Color(0xFFA3ACDD), Color(0xFF5A64A8), Color(0xFF5A64A8), 1),
    "shiv-stuti" to BookLook(Emblem.MOON, Color(0xFF8FB6E8), Color(0xFF4F7FC4), Color(0xFF4F7FC4), 2),
    "aditya-hridayam" to BookLook(Emblem.SUN, Color(0xFFF7A072), Color(0xFFD9443A), Color(0xFFD9533A), 2),
    "vishnu-sahasranama" to BookLook(Emblem.CHAKRA, Color(0xFF7B9BE0), Color(0xFF3D5DB0), Color(0xFF4A68BC), 2),
    "sundarkand" to BookLook(Emblem.WAVES, Color(0xFF5BC0B4), Color(0xFF2A8A85), Color(0xFF2E9189), 3),
    "durga-saptashati" to BookLook(Emblem.TRISHUL, Color(0xFFEE8A98), Color(0xFFC24660), Color(0xFFC94C64), 3),
    "satyanarayan-katha" to BookLook(Emblem.LOTUS, Color(0xFFF2C35E), Color(0xFFD79A2B), Color(0xFFC98B1E), 4),
    "sama-chakeva" to BookLook(Emblem.BIRDS, Color(0xFFF08A7E), Color(0xFFB8322A), Color(0xFFB8322A), 4),
    "jitiya-vrat-katha" to BookLook(Emblem.SUN, Color(0xFF8CC79A), Color(0xFF3E7D4F), Color(0xFF3E7D4F), 4),
    "madhushravani" to BookLook(Emblem.NAG, Color(0xFFE79BC0), Color(0xFFA8457A), Color(0xFFA8457A), 4),
)

private val DEFAULT_LOOK = BookLook(Emblem.BOOK, Color(0xFFB8A6D9), Color(0xFF6E5A9E), Color(0xFF6E5A9E), 2)

fun lookOf(id: String): BookLook = LOOKS[id] ?: DEFAULT_LOOK

/** The order books appear in, as designed; books not listed follow in the server's order. */
val BOOK_ORDER = LOOKS.keys.toList()

fun layoutOf(id: String, verseCount: Int): Layout = when {
    id == "durga-saptashati" -> Layout.CHAPTERS
    verseCount > 80 -> Layout.MAP
    else -> Layout.SCROLL
}

/** Books counted in shlokas rather than verses on the tile line. */
private val SHLOKA_BOOKS = setOf("vishnu-sahasranama", "ganesh-stuti", "aditya-hridayam", "durga-saptashati")

fun bookMeta(b: BookSummary, lang: String): String {
    TILE_LINES[b.id]?.let { return it.pick(lang) }
    val unit = if (b.id in SHLOKA_BOOKS) Tx.shlokas else Tx.verses
    return "${num(b.verseCount, lang)} ${unit.pick(lang)}"
}

private val TILE_LINES = mapOf(
    "durga-saptashati" to Localized("13 अध्याय · 700 श्लोक", "13 अध्याय · 700 श्लोक", "13 chapters · 700 shlokas"),
    "sundarkand" to Localized("60 दोहा · पाठ-माला", "60 दोहे · पाठ-माला", "60 dohas · paath-mala"),
    "satyanarayan-katha" to Localized("5 अध्याय · आरती", "5 अध्याय · आरती", "5 chapters · aarti"),
)

/** Devanagari digits for Maithili and Hindi. */
fun num(n: Int, lang: String): String = if (lang == "en") n.toString() else n.toString().map { if (it.isDigit()) "०१२३४५६७८९"[it - '0'] else it }.joinToString("")

// ───────────────────────── weekday: the god of the day and that day's paath ─────────────────────────

/** Monday first, as java.time's DayOfWeek. */
val DAY_BOOKS = listOf(
    listOf("shiv-chalisa", "shiv-stuti"),
    listOf("hanuman-chalisa", "bajrang-baan"),
    listOf("ganesh-stuti"),
    listOf("vishnu-sahasranama", "satyanarayan-katha"),
    listOf("durga-saptashati"),
    listOf("sundarkand", "hanuman-chalisa"),
    listOf("aditya-hridayam"),
)
val DAY_COLORS = listOf(0xFF4F7FC4, 0xFFE8762B, 0xFF3E9467, 0xFFC99A12, 0xFFC94C64, 0xFF4A5285, 0xFFD9443A).map { Color(it) }

// ───────────────────────── words ─────────────────────────

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

/** Every new word of the library screens, in Maithili, Hindi and English. */
object Tx {
    val title = L("ग्रन्थ संग्रह", "ग्रंथ संग्रह", "Scriptures")
    val forToday = L("आइ लेल", "आज के लिए", "For today")
    val swipe = L("दिन घुमाउ", "दिन घुमाएँ", "swipe the days")
    val all = L("सब ग्रन्थ", "सब ग्रंथ", "All scriptures")
    val cats = listOf(L("सब", "सब", "All"), L("चालीसा", "चालीसा", "Chalisa"), L("स्तोत्र", "स्तोत्र", "Stotra"), L("पाठ", "पाठ", "Paath"), L("कथा", "कथा", "Katha"))
    val daysShort = listOf(L("सोम", "सोम", "Mon"), L("मंगल", "मंगल", "Tue"), L("बुध", "बुध", "Wed"), L("बृहस्पति", "गुरु", "Thu"), L("शुक्र", "शुक्र", "Fri"), L("शनि", "शनि", "Sat"), L("रवि", "रवि", "Sun"))
    val daysFull = listOf(
        L("सोम दिन", "सोमवार", "Monday"), L("मंगल दिन", "मंगलवार", "Tuesday"), L("बुध दिन", "बुधवार", "Wednesday"),
        L("बृहस्पति दिन", "गुरुवार", "Thursday"), L("शुक्र दिन", "शुक्रवार", "Friday"), L("शनि दिन", "शनिवार", "Saturday"), L("रवि दिन", "रविवार", "Sunday"),
    )
    val gods = listOf(
        L("महादेव", "शिव जी", "Lord Shiva"), L("हनुमान जी", "हनुमान जी", "Hanuman ji"), L("गणेश जी", "गणेश जी", "Ganesh ji"),
        L("विष्णु भगवान", "विष्णु भगवान", "Lord Vishnu"), L("माँ दुर्गा", "माँ दुर्गा", "Maa Durga"), L("हनुमान जी", "हनुमान जी", "Hanuman ji"), L("सूर्य देव", "सूर्य देव", "Surya Dev"),
    )
    val today = L("आइ", "आज", "today")
    val todayPaath = L("आजुक पाठ", "आज का पाठ", "Today's paath")
    val dayPaath = L("एहि दिनक पाठ", "इस दिन का पाठ", "Paath for this day")

    val meaning = L("अर्थ", "अर्थ", "Meaning")
    val meaningInHindi = L("अर्थ · हिन्दीमे", "अर्थ", "Meaning · in Hindi")
    val show = L("देखाउ", "दिखाएँ", "Show")
    val hide = L("नुकाउ", "छुपाएँ", "Hide")
    val peek = L("अर्थ देखू ▾", "अर्थ देखें ▾", "Show meaning ▾")
    val meaningOn = L("आब सब ग्रन्थमे अर्थ देखाएत", "अर्थ अब हर ग्रंथ में दिखेगा", "Meanings now show in every book")
    val meaningOff = L("आब सब ग्रन्थमे अर्थ नुकाएल रहत", "अर्थ अब हर ग्रंथ में छुपा रहेगा", "Meanings now hidden in every book")
    val verses = L("पद", "पद", "verses")
    val shlokas = L("श्लोक", "श्लोक", "shlokas")
    val chapter = L("अध्याय", "अध्याय", "Chapter")
    val kinds = mapOf(
        "chaupai" to L("चौपाई", "चौपाई", "Chaupai"), "doha" to L("दोहा", "दोहा", "Doha"), "sortha" to L("सोरठा", "सोरठा", "Sortha"),
        "shloka" to L("श्लोक", "श्लोक", "Shloka"), "verse" to L("छन्द", "छंद", "Verse"), "prose" to L("गद्य", "गद्य", "Prose"),
    )
    val mala = L("पाठ-माला", "पाठ-माला", "Paath-mala")
    val malaHint = L("मनका छुबू — ओतहिसँ पढ़ू", "मनका छुएँ — वहीं से पढ़ें", "Tap a bead to read from there")
    val next = L("अगिला", "अगला", "Next")
    val chapterDone = L("अध्याय पूरा 🙏", "अध्याय पूर्ण 🙏", "Chapter complete 🙏")
    val paathDone = L("पाठ पूर्ण 🙏", "पाठ पूर्ण 🙏", "Paath complete 🙏")
    val plan = L("नवरात्रि पाठ-क्रम", "नवरात्रि पाठ-क्रम", "Navratri reading plan")
    val day = L("दिन", "दिन", "Day")
    val fullPaath = L("पूरा पाठ", "पूरा पाठ", "Full paath")
    val start = L("शुरू करू", "शुरू करें", "Start")
    val minutes = L("मिनट", "मिनट", "min")
    val daily = L("सब दिन पहिने: कवच · अर्गला · कीलक", "हर दिन पहले: कवच · अर्गला · कीलक", "Every day first: Kavach · Argala · Kilak")
    val before = L("पाठसँ पहिने", "पाठ से पहले", "Before the paath")
    val after = L("पाठक बाद", "पाठ के बाद", "After the paath")
    val thirteen = L("13 अध्याय", "13 अध्याय", "13 chapters")
    val continueAt = L("आगाँ पढ़ू", "आगे पढ़ें", "Continue")
    val charitra = listOf(L("प्रथम चरित्र", "प्रथम चरित्र", "First episode"), L("मध्यम चरित्र", "मध्यम चरित्र", "Middle episode"), L("उत्तम चरित्र", "उत्तम चरित्र", "Final episode"))
    val chapters = L("अध्याय-सूची", "अध्याय-सूची", "Chapters")

    val mithila = L("मिथिला पोथी", "मिथिला पोथी", "Mithila Pothi")
    val wheel = L("पावनि-चक्र", "पर्व-चक्र", "Festival wheel")
    val wheelSub = L("चक्र घुमाउ — जे मासक पावनि, तकर पोथी", "चक्र घुमाएँ — जिस माह का पर्व, उसकी पोथी", "Spin the wheel — each month, its festival, its book")
    val wheelHint = L("चक्र घुमाउ वा मास छुबू", "चक्र घुमाएँ या माह छुएँ", "drag the wheel or tap a month")
    val nextFestival = L("अगिला पावनि", "अगला पर्व", "Next festival")
    val now = L("आब", "अभी", "Now")
    val quiet = L("एहि मासमे कोनो पैघ पावनि नहि", "इस माह में कोई बड़ा पर्व नहीं", "No major festival this month")
    val read = L("पढ़ू", "पढ़ें", "Read")
    val bookSoon = L("पोथी जल्दी", "पोथी जल्द", "book soon")
    val mithilaBooks = L("मिथिलाक पोथी", "मिथिला की पोथियाँ", "Books of Mithila")
    val ritu = L("ऋतु", "ऋतु", "season")
    val approxNote = L("मास अनुमानसँ — पंचांग जल्दी आओत", "माह अनुमान से — पंचांग जल्द आएगा", "Month is approximate — Panchang coming soon")
}

// ───────────────────────── Mithila festival year ─────────────────────────

data class Ritu(val name: Localized, val tint: Color, val strong: Color)

val RITUS = listOf(
    Ritu(L("वसंत", "वसंत", "Spring"), Color(0xFFF7D3DB), Color(0xFFC24660)),
    Ritu(L("ग्रीष्म", "ग्रीष्म", "Summer"), Color(0xFFFCE0BC), Color(0xFFD9622A)),
    Ritu(L("वर्षा", "वर्षा", "Monsoon"), Color(0xFFD3E7F6), Color(0xFF2E6E9E)),
    Ritu(L("शरद", "शरद", "Autumn"), Color(0xFFDCEFDC), Color(0xFF3E7D4F)),
    Ritu(L("हेमंत", "हेमंत", "Pre-winter"), Color(0xFFF5E6BC), Color(0xFFA87C0E)),
    Ritu(L("शिशिर", "शिशिर", "Winter"), Color(0xFFDFE0F5), Color(0xFF3A4E9A)),
)

/** [book]: its own katha in the Mithila collection; [recommend]: a book to read on the day. */
data class Festival(
    val title: Localized,
    val about: Localized,
    val whenText: Localized,
    val emblem: Emblem,
    val book: String? = null,
    val recommend: String? = null,
)

data class Month(val name: Localized, val ritu: Int, val festivals: List<Festival>)

val MONTHS = listOf(
    Month(L("चैत", "चैत्र", "Chaitra"), 0, emptyList()),
    Month(L("बैसाख", "वैशाख", "Vaishakh"), 0, listOf(
        Festival(L("जुड़-शीतल", "जुड़-शीतल", "Jur Sital"), L("मैथिल नव वर्ष · जल आ बासि भात", "मैथिल नव वर्ष · जल और बासी भात", "Maithil New Year · water and stale rice"), L("बैसाख १", "वैशाख 1", "Vaishakh 1"), Emblem.KALASH),
    )),
    Month(L("जेठ", "ज्येष्ठ", "Jyeshtha"), 1, listOf(
        Festival(L("बरसाइत", "बरसाइत", "Barsait"), L("वट सावित्री · सोहागक पावनि", "वट सावित्री · सुहाग का पर्व", "Vat Savitri · for married women"), L("जेठ अमावस्या", "ज्येष्ठ अमावस्या", "Jyeshtha Amavasya"), Emblem.TREE),
    )),
    Month(L("अखाढ़", "आषाढ़", "Ashadh"), 1, emptyList()),
    Month(L("साओन", "श्रावण", "Shravan"), 2, listOf(
        Festival(L("मधुश्रावणी", "मधुश्रावणी", "Madhushravani"), L("नव विवाहिताक पावनि आ कथा", "नव-विवाहिताओं का पर्व और कथा", "Festival and katha of the newly-wed"), L("साओन", "श्रावण", "Shravan"), Emblem.NAG, book = "madhushravani"),
    )),
    Month(L("भादव", "भाद्रपद", "Bhadra"), 2, listOf(
        Festival(L("चौरचन", "चौरचन", "Chaurchan"), L("चौठचन्द्र पूजा", "चौठचन्द्र पूजा", "Moon worship (Chauthchandra)"), L("भादव शुक्ल चतुर्थी", "भाद्रपद शुक्ल चतुर्थी", "Bhadra Shukla Chaturthi"), Emblem.MOON),
    )),
    Month(L("आसिन", "आश्विन", "Ashwin"), 3, listOf(
        Festival(L("जितिया", "जितिया", "Jitiya"), L("संतानक मंगल लेल व्रत", "संतान के मंगल के लिए व्रत", "Fast for the children’s wellbeing"), L("आसिन कृष्ण अष्टमी", "आश्विन कृष्ण अष्टमी", "Ashwin Krishna Ashtami"), Emblem.SUN, book = "jitiya-vrat-katha"),
        Festival(L("कोजागरा", "कोजागरा", "Kojagara"), L("नव वरक पावनि · मखान आ पान", "नव-वर का पर्व · मखाना और पान", "Festival of the new groom · makhana and paan"), L("आसिन पूर्णिमा", "आश्विन पूर्णिमा", "Ashwin Purnima"), Emblem.LEAF),
    )),
    Month(L("कातिक", "कार्तिक", "Kartik"), 3, listOf(
        Festival(L("सामा–चकेवा", "सामा–चकेवा", "Sama Chakeva"), L("भाइ–बहिनक पावनि · कथा आ गीत", "भाई-बहन का पर्व · कथा और गीत", "Brother–sister festival · story and songs"), L("कातिक शुक्ल द्वितीया–पूर्णिमा", "कार्तिक शुक्ल द्वितीया–पूर्णिमा", "Kartik Shukla 2 – Purnima"), Emblem.BIRDS, book = "sama-chakeva"),
        Festival(L("छठि", "छठ", "Chhath"), L("सूर्य उपासना", "सूर्य उपासना", "Worship of the Sun"), L("कातिक शुक्ल षष्ठी", "कार्तिक शुक्ल षष्ठी", "Kartik Shukla Shashthi"), Emblem.CHHATH, recommend = "aditya-hridayam"),
    )),
    Month(L("अगहन", "अगहन", "Agahan"), 4, emptyList()),
    Month(L("पूस", "पौष", "Paush"), 4, emptyList()),
    Month(L("माघ", "माघ", "Magh"), 5, listOf(
        Festival(L("तिला सकराइत", "तिला संक्रांति", "Tila Sakrait"), L("तिल, चूड़ा–दही", "तिल, चूड़ा-दही", "Sesame, chura and curd"), L("माघ संक्रान्ति", "मकर संक्रांति", "Makar Sankranti"), Emblem.KITE, recommend = "aditya-hridayam"),
        Festival(L("सरस्वती पूजा", "सरस्वती पूजा", "Saraswati Puja"), L("वसन्त पंचमी", "वसंत पंचमी", "Vasant Panchami"), L("माघ शुक्ल पंचमी", "माघ शुक्ल पंचमी", "Magh Shukla Panchami"), Emblem.VEENA),
    )),
    Month(L("फागुन", "फाल्गुन", "Phalgun"), 5, listOf(
        Festival(L("फगुआ", "फगुआ (होली)", "Phagua (Holi)"), L("रंग आ जोगीरा", "रंग और जोगीरा", "Colours and jogira songs"), L("फागुन पूर्णिमा", "फाल्गुन पूर्णिमा", "Phalgun Purnima"), Emblem.DROPS),
    )),
)

/**
 * The Mithila month for a date, approximately: lunar months start near the new moon, which moves
 * by up to two weeks each year. Good enough to open the wheel on the right month until the
 * Panchang (with exact dates) is built; the screen says it is approximate.
 */
fun approxMonthIndex(date: java.time.LocalDate): Int {
    // From about the 20th of each month the next lunar month has begun: 22 Dec → Paush, 5 Apr → Chaitra.
    val base = (date.monthValue - 1 - 3 + 12) % 12
    return (base + if (date.dayOfMonth >= 20) 1 else 0) % 12
}
