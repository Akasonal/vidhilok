package com.vidhilok.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import java.time.LocalDate

/*
 * What Granthalaya (design granth-v4) says about each book: its colour, pictures, one line, two
 * facts and opening words. The books themselves come from the server; one we do not know yet still
 * gets a place, with its drawn cover and the colours of [lookOf].
 */

internal class GBook(
    val id: String,
    val color: Color,
    /** The painted cover and the deity's picture; 0 when there is none. */
    @param:DrawableRes val cover: Int,
    @param:DrawableRes val god: Int,
    val line: Localized?,
    val facts: List<Localized>,
    val about: Localized?,
    /** The first words of the book, as they stand in it. */
    val opening: List<String>,
    /** A katha is told, not chanted: the end says so. */
    val katha: Boolean = false,
)

private fun g(mai: String, hi: String, en: String) = Localized(mai, hi, en)
private fun col(hex: Long) = Color(0xFF000000 or hex)

private val GBOOKS: Map<String, GBook> = listOf(
    GBook(
        "durga-saptashati", col(0xB8304F), R.drawable.cover_durga_saptashati, R.drawable.god_durga,
        g("मार्कण्डेय पुराणसँ", "मार्कण्डेय पुराण से", "From the Markandeya Purana"),
        listOf(g("13 अध्याय", "13 अध्याय", "13 chapters"), g("700 श्लोक", "700 श्लोक", "700 shlokas")),
        g("माँ दुर्गाक महिमाक 700 श्लोक: मधु-कैटभ, महिषासुर आ शुम्भ-निशुम्भक वधक कथा।", "माँ दुर्गा की महिमा के 700 श्लोक: मधु-कैटभ, महिषासुर और शुम्भ-निशुम्भ के वध की कथा।", "Seven hundred shlokas on Maa Durga’s glory and her victories over Mahishasura, Shumbha and Nishumbha."),
        listOf("शक्रादयः सुरगणा निहतेऽतिवीर्ये", "तस्मिन्दुरात्मनि सुरारिबले च देव्या।", "तां तुष्टुवुः प्रणतिनम्रशिरोधरांसा", "वाग्भिः प्रहर्षपुलकोद्गमचारुदेहाः॥२॥"),
    ),
    GBook(
        "hanuman-chalisa", col(0xC44812), R.drawable.cover_hanuman_chalisa, R.drawable.god_hanuman,
        g("गोस्वामी तुलसीदासक रचना", "गोस्वामी तुलसीदास की रचना", "By Goswami Tulsidas"),
        listOf(g("40 चौपाइ", "40 चौपाई", "40 chaupais"), g("अवधी", "अवधी", "Awadhi")),
        g("तुलसीदास जीक 40 चौपाइ, जाहिमे हनुमान जीक भक्ति, बल आ विनम्रताक गान अछि।", "तुलसीदास जी की 40 चौपाइयाँ, जिनमें हनुमान जी की भक्ति, बल और विनम्रता का गान है।", "Forty chaupais by Tulsidas on Hanuman ji’s devotion, strength and humility."),
        listOf("श्रीगुरु चरन सरोज रज, निजमन मुकुरु सुधारि ।", "बरनउं रघुबर बिमल जसु, जो दायक फल चारि ।।"),
    ),
    GBook(
        "shiv-chalisa", col(0x3A5FB8), R.drawable.cover_shiv_chalisa, R.drawable.god_shiv,
        g("अयोध्यादासक रचना", "अयोध्यादास की रचना", "Attributed to Ayodhyadas"),
        listOf(g("40 चौपाइ", "40 चौपाई", "40 chaupais"), g("सोम दिन", "सोमवार", "Mondays")),
        g("महादेवक रूप आ लीलाक 40 चौपाइ, जाहिमे भगीरथक गंगा आ विषपानक कथा अबैत अछि।", "शिव जी के रूप और लीलाओं की 40 चौपाइयाँ, जिनमें भगीरथ की गंगा और विषपान की कथा आती है।", "Forty chaupais on Shiv ji’s form and deeds, from holding the Ganga to drinking the poison."),
        listOf("जय गणेश गिरिजासुवन, मंगल मूल सुजान ।", "कहत अयोध्यादास तुम, देउ अभय वरदान ॥"),
    ),
    GBook(
        "ganesh-stuti", col(0x2C9459), R.drawable.cover_ganesh_stuti, R.drawable.god_ganesh,
        g("ब्रह्मपुराणसँ", "ब्रह्मपुराण से", "From the Brahma Purana"),
        listOf(g("14 श्लोक", "14 श्लोक", "14 shlokas"), g("संस्कृत", "संस्कृत", "Sanskrit")),
        g("सभ देवता मिलि कऽ विघ्नराज गणेश जीक स्तुति करैत छथि; अंतिम श्लोक स्वयं गणेश जीक अछि।", "सब देवता मिलकर विघ्नराज गणेश जी की स्तुति करते हैं; अंतिम श्लोक स्वयं गणेश जी का है।", "All the gods together praise Ganesh ji; the last shloka is spoken by Ganesh ji himself."),
        listOf("यः सर्वकार्येषु सदा सुराणामपीशविष्ण्वम्बुजसम्भवानाम् ।", "पूज्यो नमस्यः परिचिन्तनीयस्तं विघ्नराजं शरणं व्रजामः ॥१॥"),
    ),
    GBook(
        "vishnu-sahasranama", col(0x3350B8), R.drawable.cover_vishnu_sahasranama, R.drawable.god_vishnu,
        g("महाभारतसँ", "महाभारत से", "From the Mahabharata"),
        listOf(g("1000 नाम", "1000 नाम", "1000 names"), g("संस्कृत", "संस्कृत", "Sanskrit")),
        g("भगवान विष्णुक हजार नाम, जे भीष्म पितामह युधिष्ठिरकेँ सुनौलनि।", "भगवान विष्णु के हज़ार नाम, जो भीष्म पितामह ने युधिष्ठिर को सुनाए।", "The thousand names of Bhagwan Vishnu, told by Bhishma to Yudhishthira."),
        listOf("ॐ विश्वं विष्णुर्वषट्कारो भूतभव्यभवत्प्रभुः ।", "भूतकृद्भूतभृद्भावो भूतात्मा भूतभावनः ॥ १॥"),
    ),
    GBook(
        "satyanarayan-katha", col(0x946408), R.drawable.cover_satyanarayan_katha, R.drawable.god_satya,
        g("पाँच अध्याय आ आरती", "पाँच अध्याय और आरती", "Five chapters and the aarti"),
        listOf(g("5 अध्याय", "5 अध्याय", "5 chapters"), g("आरती", "आरती", "Aarti")),
        g("पूर्णिमा आ शुभ अवसर पर घर-घर सुनल जाए वाली सत्य आ संकल्पक कथा।", "पूर्णिमा और शुभ अवसरों पर घर-घर सुनी जाने वाली सत्य और संकल्प की कथा।", "The story of truth and promise, heard in homes on Purnima and happy occasions."),
        listOf("एक समय नैमिषारण्य तीर्थ में शौनक आदि सभी ऋषियों तथा मुनियों ने पुराणशास्त्र के वेत्ता श्रीसूतजी महाराज से पूछा …"),
        katha = true,
    ),
    GBook(
        "sundarkand", col(0x1F7F77), R.drawable.cover_sundarkand, R.drawable.god_ram,
        g("श्रीरामचरितमानससँ", "श्रीरामचरितमानस से", "From the Ramcharitmanas"),
        listOf(g("60 दोहा", "60 दोहे", "60 dohas"), g("अवधी", "अवधी", "Awadhi")),
        g("हनुमान जी समुद्र पार कऽ लंका जाइत छथि, सीता जीसँ भेंट करैत छथि आ श्रीरामक संदेश दैत छथि।", "हनुमान जी समुद्र पार कर लंका जाते हैं, सीता जी से मिलते हैं और श्रीराम का संदेश देते हैं।", "Hanuman ji crosses the ocean to Lanka, finds Sita ji and gives her Shri Ram’s message."),
        listOf("शान्तं शाश्वतमप्रमेयमनघं निर्वाणशान्तिप्रदं", "ब्रह्माशम्भुफणीन्द्रसेव्यमनिशं वेदान्तवेद्यं विभुम्।", "रामाख्यं जगदीश्वरं सुरगुरुं मायामनुष्यं हरिं", "वन्देऽहं करुणाकरं रघुवरं भूपालचूडामणिम्॥१॥"),
    ),
    GBook(
        "aditya-hridayam", col(0xBD540E), R.drawable.cover_aditya_hridayam, R.drawable.god_surya,
        g("वाल्मीकि रामायण, युद्धकाण्ड", "वाल्मीकि रामायण, युद्धकाण्ड", "Valmiki Ramayana, Yuddha Kanda"),
        listOf(g("31 श्लोक", "31 श्लोक", "31 shlokas"), g("रवि दिन", "रविवार", "Sundays")),
        g("युद्धमे थाकल श्रीरामकेँ अगस्त्य मुनि सूर्यदेवक यैह स्तोत्र सिखौने छलाह।", "युद्ध में थके श्रीराम को अगस्त्य मुनि ने सूर्यदेव का यही स्तोत्र सिखाया था।", "The hymn to the Sun that sage Agastya taught Shri Ram in the middle of battle."),
        listOf("ततो युद्धपरिश्रान्तं समरे चिन्तया स्थितम् ।", "रावणं चाग्रतो दृष्ट्वा युद्धाय समुपस्थितम् ॥१॥"),
    ),
    GBook(
        "shiv-stuti", col(0x56689E), R.drawable.cover_shiv_stuti, R.drawable.god_shivstuti,
        g("आशुतोष शशांक शेखर", "आशुतोष शशांक शेखर", "Ashutosh Shashank Shekhar"),
        listOf(g("छोट पाठ", "छोटा पाठ", "Short hymn"), g("हिन्दी", "हिन्दी", "Hindi")),
        g("महादेवकेँ आशुतोष, चन्द्रमौली, दिगम्बर सन अनेक नामसँ पुकारैत लोकप्रिय स्तुति।", "शिव जी को आशुतोष, चन्द्रमौली, दिगम्बर जैसे अनेक नामों से पुकारती लोकप्रिय स्तुति।", "A loved hymn that calls Shiv ji by many names: Ashutosh, Chandramauli, Digambar."),
        listOf("आशुतोष शशांक शेखर, चन्द्र मौली चिदंबरा,", "कोटि कोटि प्रणाम शम्भू, कोटि नमन दिगम्बरा ॥"),
    ),
    GBook(
        "sama-chakeva", col(0xB8322A), R.drawable.cover_sama_chakeva, R.drawable.god_sama,
        g("भाइ-बहिनक पावनि", "भाई-बहन का पर्व", "The brother and sister festival"),
        listOf(g("2 कथा", "2 कथा", "2 stories"), g("मैथिली", "मैथिली", "Maithili")),
        g("मिथिलामे बहिन भाइ लेल ई पावनि मनबैत छथि। कथा, गीत आ खेलक परम्परा एक संग।", "मिथिला में बहनें भाई के लिए यह पर्व मनाती हैं। कथा, गीत और खेल की परम्परा साथ में।", "Mithila’s sisters keep this festival for their brothers. Its stories, songs and play, in one granth."),
        listOf("सामा–चकेवा मिथिलामे मनाएल जाएवला भाइ–बहिनक पावनि अछि।"),
        katha = true,
    ),
    GBook(
        "bajrang-baan", col(0xA8431A), R.drawable.cover_bajrang_baan, R.drawable.god_bajrang,
        g("हनुमान जीसँ संकट हरबाक विनती", "हनुमान जी से संकट हरने की विनती", "A call to Hanuman ji in hard times"),
        listOf(g("दोहा + चौपाइ", "दोहा + चौपाई", "Dohas + chaupais"), g("अवधी", "अवधी", "Awadhi")),
        g("“बजरंग” माने वज्र सन अंग, “बाण” माने तीर। भक्त हनुमान जीकेँ वीर रूपमे पुकारैत अछि।", "“बजरंग” यानी वज्र जैसे अंग, “बाण” यानी तीर। भक्त हनुमान जी को वीर रूप में पुकारता है।", "“Bajrang” is one with limbs like a thunderbolt; “baan” is an arrow. The devotee calls on Hanuman ji as a warrior."),
        listOf("निश्चय प्रेम प्रतीति ते, बिनय करैं सनमान।", "तेहि के कारज सकल शुभ, सिद्ध करैं हनुमान॥"),
    ),
    GBook(
        "jitiya-vrat-katha", col(0x3E7D4F), R.drawable.cover_jitiya_vrat_katha, R.drawable.god_jitiya,
        g("मायक व्रत, संतान लेल", "माँ का व्रत, संतान के लिए", "A mother’s fast for her children"),
        listOf(g("3 कथा भाग", "3 कथा भाग", "3 story parts"), g("मैथिली", "मैथिली", "Maithili")),
        g("राजा जीमूतवाहन आ चील्ह-सियारिनक कथा, जे माय सभ जितिया व्रतमे सुनैत छथि।", "राजा जीमूतवाहन और चील्ह-सियारिन की कथा, जो माताएँ जितिया व्रत में सुनती हैं।", "King Jimutavahana, and the kite and the jackal: the stories mothers hear on Jitiya."),
        listOf("धौम्य कहलखिन – सत्ययुगमे जीमूतवाहन नामक राजा छलाह, जे सत्य बजैत छलाह, सत्यक अनुसरण करैत छलाह आ समतापूर्ण व्यक्ति छलाह ।"),
        katha = true,
    ),
    GBook(
        "madhushravani", col(0xA8457A), R.drawable.cover_madhushravani, R.drawable.god_madhu,
        g("नव-विवाहिताक पहिल साओन", "नव-विवाहिता का पहला सावन", "A new bride’s first Shravan"),
        listOf(g("3 कथा", "3 कथा", "3 stories"), g("मैथिली", "मैथिली", "Maithili")),
        g("विवाहक पहिल साओनमे कहल जाए वाली कथा: विषहरा, बिहुला आ गौरी-शंकर।", "विवाह के पहले सावन में कही जाने वाली कथाएँ: विषहरा, बिहुला और गौरी-शंकर।", "Told in the first Shravan after marriage: Vishahara, Bihula, and Gauri with Shankar."),
        listOf("मधुश्रावणी मिथिलाक एकटा विशेष पावनि थिक, जे नव-विवाहिता कनिया अपन विवाहक पहिल साओनमे करैत छथि।"),
        katha = true,
    ),
).associateBy { it.id }

/** The books in the order the stage shows them. */
internal val GRANTH_ORDER: List<String> = GBOOKS.keys.toList()

internal fun granthOf(id: String): GBook =
    GBOOKS[id] ?: GBook(id, lookOf(id).accent, 0, 0, null, emptyList(), null, emptyList())

/** The stage's order; books the app does not know follow, as the server sent them. */
internal fun stageOrder(books: List<BookSummary>): List<BookSummary> =
    books.sortedBy { b -> GRANTH_ORDER.indexOf(b.id).let { if (it < 0) Int.MAX_VALUE else it } }

/** Today's book: the first of the weekday's books that the library holds. */
internal fun bookOfDay(books: List<BookSummary>, date: LocalDate): String? =
    DAY_BOOKS[date.dayOfWeek.value - 1].firstOrNull { id -> books.any { it.id == id } }

/** An arch of "choose your deity"; [picture]: whose picture stands in it. */
internal class GDeity(val id: String, val name: Localized, val picture: String, val mantra: Localized, val books: List<String>)

private fun om(text: String) = Localized(text, text, text)

internal val GDEITIES = listOf(
    GDeity("dev", g("माँ दुर्गा", "माँ दुर्गा", "Maa Durga"), "durga-saptashati", om("ॐ दुं दुर्गायै नमः"), listOf("durga-saptashati")),
    GDeity("han", g("हनुमान जी", "हनुमान जी", "Hanuman ji"), "hanuman-chalisa", om("ॐ हनुमते नमः"), listOf("hanuman-chalisa", "bajrang-baan", "sundarkand")),
    GDeity("shi", g("महादेव", "शिव जी", "Shiv ji"), "shiv-chalisa", om("ॐ नमः शिवाय"), listOf("shiv-chalisa", "shiv-stuti")),
    GDeity("gan", g("गणेश जी", "गणेश जी", "Ganesh ji"), "ganesh-stuti", om("ॐ गं गणपतये नमः"), listOf("ganesh-stuti")),
    GDeity("sur", g("सूर्यदेव", "सूर्यदेव", "Surya Dev"), "aditya-hridayam", om("ॐ सूर्याय नमः"), listOf("aditya-hridayam")),
    GDeity("vis", g("विष्णु जी", "विष्णु जी", "Vishnu ji"), "vishnu-sahasranama", om("ॐ नमो भगवते वासुदेवाय"), listOf("vishnu-sahasranama")),
    GDeity("sat", g("सत्यनारायण", "सत्यनारायण", "Satyanarayan"), "satyanarayan-katha", om("ॐ श्री सत्यनारायणाय नमः"), listOf("satyanarayan-katha")),
    GDeity("mit", g("मिथिला", "मिथिला", "Mithila"), "sama-chakeva", g("अपन माटिक कथा सभ", "हमारी माटी की कथाएँ", "Stories of our soil"), listOf("sama-chakeva", "jitiya-vrat-katha", "madhushravani")),
)

internal fun deityOf(bookId: String): GDeity? = GDEITIES.firstOrNull { bookId in it.books }

internal class GShelf(val name: Localized, val books: List<BookSummary>)

private val SHELF_BOOKS = listOf(
    g("नित्य पाठ", "रोज़ का पाठ", "Daily paath") to listOf("hanuman-chalisa", "shiv-chalisa", "bajrang-baan", "shiv-stuti", "ganesh-stuti"),
    g("महान ग्रन्थ", "महान ग्रंथ", "The great granths") to listOf("durga-saptashati", "sundarkand", "vishnu-sahasranama", "aditya-hridayam"),
    g("व्रत आ मिथिलाक कथा", "व्रत और मिथिला की कथाएँ", "Vrat and Mithila kathas") to listOf("satyanarayan-katha", "sama-chakeva", "jitiya-vrat-katha", "madhushravani"),
)

/** The wooden case. Every book of the server stands somewhere: new Mithila books on the kathas' shelf, other new ones with the daily paath. */
internal fun shelvesOf(books: List<BookSummary>): List<GShelf> {
    val known = SHELF_BOOKS.flatMap { it.second }.toSet()
    val new = books.filter { it.id !in known }
    return SHELF_BOOKS.mapIndexed { i, (name, ids) ->
        val more = when (i) { 0 -> new.filter { !it.mithila }; 2 -> new.filter { it.mithila }; else -> emptyList() }
        GShelf(name, ids.mapNotNull { id -> books.firstOrNull { it.id == id } } + more)
    }.filter { it.books.isNotEmpty() }
}

/** How far a book is read. [total] only where the chapters can be counted from the last one opened. */
internal class GProgress(val done: Int, val total: Int?, val chapter: Int?) {
    val complete get() = total != null && done >= total
}

internal fun granthProgress(id: String, last: Int): GProgress {
    val range = when (id) { DURGA -> DURGA_ADHYAYS; SUNDARKAND -> SUNDAR_DOHAS; else -> return GProgress(0, null, null) }
    val done = when { last > range.last -> range.count(); last in range -> last - range.first; else -> 0 }
    return GProgress(done, range.count(), if (last in range) done + 1 else null)
}

/** The words of Granthalaya v4. */
internal object GTx {
    val title = g("ग्रन्थालय", "ग्रंथालय", "Granthalaya")
    val search = g("ग्रन्थ खोजू", "ग्रंथ खोजें", "Search the granths")
    val open = g("ग्रन्थ खोलू", "ग्रंथ खोलें", "Open the granth")
    val choose = g("अपन आराध्य चुनू", "अपने आराध्य को चुनें", "Choose your deity")
    val all = g("सभ ग्रन्थ", "सभी ग्रंथ", "All granths")
    val my = g("हमर पाठ", "मेरा पाठ", "My reading")
    val week = g("एहि सप्ताह", "इस सप्ताह", "This week")
    val goOn = g("जतय रुकल रही, ओतहिसँ", "जहाँ रुके थे, वहीं से", "Pick up where you stopped")
    val rest = g("विश्रामक दिन। दीप अहाँक बाट जोहैत अछि।", "विश्राम का दिन। दीया आपकी राह देख रहा है।", "A day of rest. The diya waits for you.")
    val longest = g("अहाँक सबसँ नमहर पाठ", "आपका सबसे लंबा पाठ", "your longest sitting")
    val none = g("एखन दीप सभ बाट जोहैत अछि। एक पद पढ़ू, आजुक दीप जरि उठत।", "अभी दीये आपकी राह देख रहे हैं। एक पद पढ़िए, आज का दीया जल उठेगा।", "The diyas are waiting. Read one verse and today’s will be lit.")
    val kept = g("ई हिसाब मात्र एहि फोनमे रहैत अछि।", "यह हिसाब केवल इस फ़ोन में रहता है।", "This is kept only on this phone.")
    val versesRead = g("पद पढ़ल", "पद पढ़े", "verses read")
    val granths = g("ग्रन्थ", "ग्रंथ", "granths")
    val lit = g("दिन दीप जरल", "दिन दीया जला", "days lit")
    val back = g("पाछाँ", "वापस", "Back")
    val close = g("बंद करू", "बंद करें", "Close")
    val skip = g("आगाँ बढ़बा लेल छुबू", "आगे बढ़ने के लिए छुएँ", "Tap to go on")
    val free = g("निःशुल्क", "निःशुल्क", "Free")
    val inside = g("एहिमे की-की अछि", "इसमें क्या-क्या है", "What is inside")
    val read = g("पढ़ू", "पढ़ें", "Read")
    val info = g("ग्रन्थक परिचय", "ग्रंथ का परिचय", "About this granth")
    val pages = g("पन्ना पलटू", "पन्ना पलटें", "Turn the page")
    val nextVerse = g("अगिला पद", "अगला पद", "Next verse")
    val verseMenu = g("अर्थ आ रंग", "अर्थ और रंग", "Meaning and highlight")
    val smaller = g("छोट", "छोटा", "Zoom out")
    val bigger = g("पैघ", "बड़ा", "Zoom in")
    val offered = g("अहाँक श्रद्धा स्वीकार हो", "स्वीकार हो आपकी श्रद्धा", "May your devotion be accepted")
    val paathDone = g("अहाँक पाठ पूरा भेल", "आपका पाठ पूरा हुआ", "Your paath is complete")
    val kathaDone = g("कथा पूरा भेल", "कथा पूरी हुई", "The katha is complete")
    val home = g("ग्रन्थालय घुरू", "ग्रंथालय लौटें", "Back to Granthalaya")
    val beads = g("पाठ-माला", "पाठ-माला", "Garland")

    fun today(day: Int, lang: String): String {
        val name = Tx.daysFull[day].pick(lang); val god = Tx.gods[day].pick(lang)
        return when (lang) { "mai" -> "आइ $name, ${god}क दिन"; "hi" -> "आज $name, $god का दिन"; else -> "Today is $name, $god’s day" }
    }
    fun fromChapter(n: Int, doha: Boolean, lang: String): String {
        val k = num(n, lang)
        return when (lang) {
            "mai" -> if (doha) "दोहा $k सँ आगाँ" else "अध्याय $k सँ आगाँ"
            "hi" -> if (doha) "दोहा $k से आगे" else "अध्याय $k से आगे"
            else -> if (doha) "Continue from doha $k" else "Continue from chapter $k"
        }
    }
    fun doneOf(done: Int, total: Int, lang: String) = when (lang) {
        "mai" -> "${num(total, lang)} मे ${num(done, lang)} पूरा"; "hi" -> "${num(total, lang)} में से ${num(done, lang)} पूरे"; else -> "$done of $total done"
    }
    fun gave(minutes: Int, lang: String): String {
        val n = num(minutes, lang)
        val times = (minutes / 12f).toInt()
        val t = num(times, lang)
        return when (lang) {
            "mai" -> "एहि सप्ताह अहाँ पाठकेँ $n मिनट देलहुँ" + if (times > 1) ", जेना $t बेर हनुमान चालीसा पढ़ने होइ।" else "।"
            "hi" -> "इस सप्ताह आपने पाठ को $n मिनट दिए" + if (times > 1) ", जैसे $t बार हनुमान चालीसा पढ़ी हो।" else "।"
            else -> "You gave your paath $n ${if (minutes == 1) "minute" else "minutes"} this week" + if (times > 1) ", like reading the Hanuman Chalisa $t times." else "."
        }
    }
    fun flowers(n: Int, total: Int, lang: String) = when (lang) {
        "mai" -> "${num(total, lang)} मे ${num(n, lang)} फूल"; "hi" -> "${num(total, lang)} में से ${num(n, lang)} फूल"; else -> "$n of $total flowers"
    }
    fun became(n: Int, lang: String) = when (lang) {
        "mai" -> "${num(n, lang)} पद ${num(n, lang)} फूलक माला बनि गेल"; "hi" -> "${num(n, lang)} पद ${num(n, lang)} फूलों की माला बन गए"
        else -> if (n == 1) "One verse became a flower" else "$n verses became a garland of $n flowers"
    }
    fun offer(god: String?, lang: String) = when (lang) {
        "mai" -> if (god == null) "माला अर्पित करू" else "${god}केँ माला अर्पित करू"
        "hi" -> if (god == null) "माला अर्पित करें" else "$god को माला अर्पित करें"
        else -> if (god == null) "Offer the garland" else "Offer the garland to $god"
    }
    fun next(name: String, lang: String) = when (lang) { "mai" -> "आगाँ: $name"; "hi" -> "आगे: $name"; else -> "Next: $name" }
    fun page(n: Int, of: Int, lang: String) = when (lang) {
        "mai" -> "पन्ना ${num(n, lang)}, कुल ${num(of, lang)}"; "hi" -> "पन्ना ${num(n, lang)}, कुल ${num(of, lang)}"; else -> "Page $n of $of"
    }
}
