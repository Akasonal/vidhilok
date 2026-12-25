package com.vidhilok.feature.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/*
 * What the reader (design granth-v4) stands on: its page colours, what it remembers
 * on this phone, the word meanings, and following a voice through the text.
 */

/** A page colour: background, its glow, text, quiet text, accent, gold, card and hairline. */
internal class RT(val id: String, val name: Localized, val bg: Color, val glow: Color, val tx: Color, val mu: Color, val ac: Color, val gd: Color, val card: Color, val line: Color, val dark: Boolean = true)

private fun c(hex: Long) = Color(0xFF000000 or hex)

private fun rt(id: String, name: Localized, page: Long, leaf: Long, tx: Long, mu: Long, ac: Long, gd: Long, line: Long, dark: Boolean) =
    RT(id, name, c(page), c(leaf), c(tx), c(mu), c(ac), c(gd), c(leaf), c(line), dark)

/** The eight page colours of design granth-v4; the first is for whoever has not chosen. */
internal val THEMES = listOf(
    rt("chandan", Localized("चंदन", "चंदन", "Sandal"), 0xEBD6B0, 0xFBF0D9, 0x3A2210, 0x735536, 0x97391F, 0xA87420, 0xD2B582, dark = false),
    rt("paper", Localized("काग़ज़", "काग़ज़", "Paper"), 0xF3EBDB, 0xFFFCF4, 0x2A1A12, 0x70604F, 0x97391F, 0xA07828, 0xDDD0B7, dark = false),
    rt("kamal", Localized("कमल", "कमल", "Lotus"), 0xF0D6D2, 0xFFF3EF, 0x46151F, 0x80535A, 0xA32B4B, 0xB07A3A, 0xE0BDB8, dark = false),
    rt("tulsi", Localized("तुलसी", "तुलसी", "Tulsi"), 0x0E1C15, 0x234A35, 0xEAF2E4, 0xA3BAA9, 0xF2B45C, 0xD8B85A, 0x31513F, dark = true),
    rt("neel", Localized("नीलकंठ", "नीलकंठ", "Neelkanth"), 0x0D1230, 0x2A3473, 0xECEAF8, 0xABB0D2, 0xF2B45C, 0xD9B15A, 0x343F75, dark = true),
    rt("kesar", Localized("केसरिया", "केसरिया", "Kesariya"), 0x2A0F0A, 0x74301D, 0xFCE7C8, 0xD3A88C, 0xFFB37A, 0xF2C45C, 0x6A3322, dark = true),
    rt("sindoor", Localized("सिंदूरी", "सिंदूरी", "Sindoori"), 0x22070F, 0x6B1833, 0xF9E8CA, 0xD0A897, 0xF4C06A, 0xE7C27A, 0x63283A, dark = true),
    rt("night", Localized("राति", "रात", "Night"), 0x15100C, 0x3C281A, 0xF1E3CC, 0xAE9B84, 0xF0A36B, 0xE0B455, 0x46382A, dark = true),
)

internal fun themeOf(id: String): RT = THEMES.first { it.id == id }

/** What the reader remembers on this phone. Nothing here is sent anywhere. */
internal class ReaderPrefs private constructor(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("vidhilok_reader", Context.MODE_PRIVATE)
    private var themeId by mutableStateOf(p.getString("theme", null))
    private var _size by mutableFloatStateOf(p.getFloat("size", 21f))
    private var _layer by mutableStateOf(p.getString("layer", "both")!!)
    private var _coach by mutableStateOf(p.getBoolean("coach4", false))
    private var _marks by mutableStateOf(p.getStringSet("marks", emptySet())!!.toSet())
    private var _colors by mutableStateOf(p.getStringSet("colors", emptySet())!!.associate { it.substringBeforeLast('=') to it.substringAfterLast('=') })

    /** The chosen colour, the same for every book. */
    @Suppress("UNUSED_PARAMETER")
    fun theme(bookId: String): RT = THEMES.firstOrNull { it.id == themeId } ?: THEMES[0]
    fun setTheme(id: String) { themeId = id; p.edit().putString("theme", id).apply() }

    var size: Float
        get() = _size
        set(v) { _size = v.coerceIn(MIN_SIZE, MAX_SIZE); p.edit().putFloat("size", _size).apply() }
    /** With meanings on: "mool" (the text), "both" or "arth" (only the meaning). */
    var layer: String
        // "Meaning only" was removed: a saved "arth" now shows the text with its meaning.
        get() = if (_layer == "arth") "both" else _layer
        set(v) { _layer = v; p.edit().putString("layer", v).apply() }
    var coachSeen: Boolean
        get() = _coach
        set(v) { _coach = v; p.edit().putBoolean("coach4", v).apply() }

    private fun key(bookId: String, verseId: String) = "$bookId/$verseId"
    fun marked(bookId: String, verseId: String) = key(bookId, verseId) in _marks
    fun marksOf(bookId: String): Set<String> = _marks.filter { it.startsWith("$bookId/") }.map { it.substringAfter('/') }.toSet()
    fun toggleMark(bookId: String, verseId: String) {
        val k = key(bookId, verseId)
        _marks = if (k in _marks) _marks - k else _marks + k
        p.edit().putStringSet("marks", _marks).apply()
    }

    /** "k" kumkum, "h" haldi, "t" tulsi, or null. */
    fun colorOf(bookId: String, verseId: String): String? = _colors[key(bookId, verseId)]
    fun setColor(bookId: String, verseId: String, color: String?) {
        val k = key(bookId, verseId)
        _colors = if (color == null) _colors - k else _colors + (k to color)
        p.edit().putStringSet("colors", _colors.map { "${it.key}=${it.value}" }.toSet()).apply()
    }

    /** The verse last read in a book. */
    fun place(bookId: String): String? = p.getString("place/$bookId", null)
    fun setPlace(bookId: String, verseId: String?) = p.edit().putString("place/$bookId", verseId).apply()

    companion object {
        const val MIN_SIZE = 15f
        const val MAX_SIZE = 31f
        @Volatile private var one: ReaderPrefs? = null
        fun get(ctx: Context) = one ?: synchronized(this) { one ?: ReaderPrefs(ctx).also { one = it } }
    }
}

internal class WordMeaning(val hi: String, val en: String, val say: String)

/** Meanings of hard words, for the books that have them (assets/reader/words.json). */
internal object Words {
    @Volatile private var all: Map<String, Map<String, WordMeaning>>? = null
    fun of(ctx: Context, bookId: String): Map<String, WordMeaning> {
        val m = all ?: runCatching {
            val o = JSONObject(ctx.assets.open("reader/words.json").bufferedReader().use { it.readText() })
            o.keys().asSequence().associateWith { b ->
                val w = o.getJSONObject(b)
                w.keys().asSequence().associateWith { k -> w.getJSONArray(k).let { WordMeaning(it.getString(0), it.getString(1), it.getString(2)) } }
            }
        }.getOrDefault(emptyMap()).also { all = it }
        return m[bookId].orEmpty()
    }
}

// ───────────────────────── following a voice ─────────────────────────

/** Runs of Devanagari letters: no dandas, digits or hyphens. */
internal val WORD = Regex("[\\u0900-\\u0963\\u0970-\\u097F\\u200C\\u200D]+")

private val SILENT = Regex("[ऽ़\\u200C\\u200D]")
private fun normWord(w: String) = w.replace(SILENT, "").replace('ँ', 'ं').replace('ॉ', 'ा')

private fun distance(a: String, b: String): Int {
    var p = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val c = IntArray(b.length + 1); c[0] = i
        for (j in 1..b.length) c[j] = minOf(p[j] + 1, c[j - 1] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        p = c
    }
    return p[b.length]
}

/** Is the heard word [a] close enough to the written one [b]? Old spellings differ from what the phone writes. */
internal fun nearWord(a: String, b: String): Boolean {
    val x = normWord(a); val y = normWord(b)
    if (x.isEmpty() || y.isEmpty()) return false
    if (x == y) return true
    val n = maxOf(x.length, y.length)
    return n > 2 && distance(x, y) <= maxOf(1, n / 3)
}

/** The next word to be read, after hearing [heard] from the word [from] on. Looks at most five words ahead. */
internal fun follow(words: List<String>, from: Int, heard: List<String>): Int {
    var p = from
    for (h in heard) {
        for (k in 0 until 5) {
            val w = words.getOrNull(p + k) ?: break
            if (nearWord(h, w)) { p += k + 1; break }
        }
    }
    return p
}

/**
 * Listens with the phone's own speech service and moves [at] along [words]. The app keeps no sound.
 * The service stops at every silence, so it is started again until [stop].
 */
internal class VoiceFollow(private val ctx: Context, val words: List<String>, start: Int) {
    enum class Problem { NO_SERVICE, NO_NETWORK, STOPPED }

    var at by mutableIntStateOf(start); private set
    var heard by mutableStateOf(""); private set
    var paused by mutableStateOf(false); private set
    var problem by mutableStateOf<Problem?>(null); private set

    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var base = start // where the present stretch of speech began
    private var failures = 0
    private val quiet = Runnable { paused = true }

    fun start() {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { problem = Problem.NO_SERVICE; paused = true; return }
        problem = null; paused = false; failures = 0
        rec = SpeechRecognizer.createSpeechRecognizer(ctx).also { it.setRecognitionListener(listener) }
        listen()
    }

    fun stop() {
        main.removeCallbacksAndMessages(null)
        rec?.runCatching { cancel(); destroy() }
        rec = null
    }

    /** The mic button: rest, or go on. */
    fun toggle() { if (rec == null || paused) start() else { stop(); paused = true } }

    fun moveTo(word: Int) {
        at = word.coerceIn(0, words.size); base = at; heard = ""
        if (rec != null) { rec?.cancel(); again() }
    }

    private fun listen() {
        base = at
        rec?.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true),
        )
        main.removeCallbacks(quiet); main.postDelayed(quiet, 2500)
    }

    private fun again() {
        main.removeCallbacksAndMessages(null)
        main.postDelayed({ if (rec != null) listen() }, 200)
        if (paused.not()) main.postDelayed(quiet, 2500)
    }

    private fun hear(b: Bundle?) {
        val text = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        val got = WORD.findAll(text).map { it.value }.toList()
        if (got.isEmpty()) return
        failures = 0
        // Each partial result repeats the whole stretch, so follow it from where the stretch began.
        at = maxOf(at, follow(words, base, got))
        heard = got.takeLast(5).joinToString(" ")
        paused = false
        main.removeCallbacks(quiet); main.postDelayed(quiet, 2500)
    }

    private val listener = object : RecognitionListener {
        override fun onPartialResults(b: Bundle?) = hear(b)
        override fun onResults(b: Bundle?) { hear(b); again() }
        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { stop(); problem = Problem.STOPPED; paused = true }
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> again() // only silence
                else -> if (++failures >= 4) {
                    stop(); paused = true
                    problem = if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) Problem.NO_NETWORK else Problem.STOPPED
                } else again()
            }
        }
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}

// ───────────────────────── Durga Saptashati ─────────────────────────

/** Who speaks: the strip's colour and a plain line under it. */
internal enum class Speaker(val color: Color?, val who: Localized) {
    RISHI(null, Localized("मेधा ऋषि बजलाह", "मेधा ऋषि बोले", "The sage Medha speaks")),
    DEVA(Color(0xFF8FC3C6), Localized("देवता सभ बजलाह", "देवता बोले", "The gods speak")),
    DEVI(Color(0xFFF59A78), Localized("देवी बजलीह", "देवी बोलीं", "The Devi speaks")),
    DOOT(Color(0xFFC4B0E8), Localized("दूत बाजल", "दूत बोला", "The messenger speaks")),
}

internal fun speakerOf(text: String): Speaker? = when {
    "ऋषिरुवाच" in text -> Speaker.RISHI
    "देवा ऊचुः" in text || "देवा ऊचु" in text -> Speaker.DEVA
    "देव्युवाच" in text -> Speaker.DEVI
    "दूत उवाच" in text -> Speaker.DOOT
    else -> null
}

/** Each chapter's story in a line or two, in our own words. */
internal val DURGA_STORY = listOf(
    Localized("राज्य हारल राजा सुरथ आ घरसँ निकालल समाधि मेधा ऋषि लग अबैत छथि। ऋषि महामायाक कथा शुरू करैत छथि: विष्णुक योगनिद्रा टुटैत अछि आ मधु-कैटभक अंत होइत अछि।", "राज्य हार चुके राजा सुरथ और घर से निकाले गए समाधि मेधा ऋषि के पास आते हैं। ऋषि महामाया की कथा शुरू करते हैं: विष्णु की योगनिद्रा टूटती है और मधु-कैटभ का अंत होता है।", "King Suratha, who has lost his kingdom, and Samadhi, turned out of his home, come to the sage Medha. He begins the story of Mahamaya: Vishnu wakes, and Madhu and Kaitabha are slain."),
    Localized("महिषासुरसँ हारल देवता सभक तेजसँ देवी प्रकट होइत छथि। सभ देवता अपन अस्त्र दैत छथि, आ युद्ध शुरू होइत अछि।", "महिषासुर से हारे देवताओं के तेज से देवी प्रकट होती हैं। सब देवता उन्हें अपने अस्त्र देते हैं, और युद्ध शुरू होता है।", "From the light of the gods defeated by Mahishasura, the Devi appears. Each god gives her a weapon, and the battle begins."),
    Localized("महिषासुरक सेनापति सभ एक-एक कऽ मारल जाइत छथि। महिषासुर रूप बदलैत रहैत अछि, अंतमे देवी ओकर वध करैत छथि।", "महिषासुर के सेनापति एक-एक कर मारे जाते हैं। महिषासुर रूप बदलता रहता है, अंत में देवी उसका वध करती हैं।", "Mahishasura’s generals fall one by one. He keeps changing his form, and at last the Devi slays him."),
    Localized("इन्द्र आ सभ देवता देवीक स्तुति करैत छथि। देवी वर दैत छथि जे विपत्तिमे स्मरण केला पर रक्षा करतीह।", "इन्द्र और सब देवता देवी की स्तुति करते हैं। देवी वर देती हैं कि संकट में याद करने पर वे रक्षा करेंगी।", "Indra and all the gods praise the Devi. She grants that whenever they remember her in trouble, she will protect them."),
    Localized("हारल देवता सभ हिमालय पर देवीकेँ पुकारैत छथि: “या देवी सर्वभूतेषु…”। फेर शुम्भ देवी लग अपन दूत पठबैत अछि।", "हारे हुए देवता हिमालय पर देवी को पुकारते हैं: “या देवी सर्वभूतेषु…”। फिर शुम्भ देवी के पास अपना दूत भेजता है।", "The defeated gods call on the Devi in the Himalaya: “Ya Devi sarvabhuteshu…”. Then Shumbha sends his messenger to her."),
    Localized("शुम्भ धूम्रलोचनकेँ देवीकेँ आनए लेल पठबैत अछि। देवीक एक हुंकारसँ ओ भस्म भऽ जाइत अछि।", "शुम्भ धूम्रलोचन को देवी को लाने भेजता है। देवी की एक हुंकार से वह भस्म हो जाता है।", "Shumbha sends Dhumralochana to bring the Devi. With a single sound from her he is burnt to ash."),
    Localized("देवीक ललाटसँ काली प्रकट होइत छथि आ चण्ड-मुण्डक वध करैत छथि। तेँ हुनकर नाम चामुण्डा पड़ैत अछि।", "देवी के ललाट से काली प्रकट होती हैं और चण्ड-मुण्ड का वध करती हैं। इसी से उनका नाम चामुण्डा पड़ता है।", "Kali comes forth from the Devi’s brow and slays Chanda and Munda. So she is named Chamunda."),
    Localized("रक्तबीजक रक्तक हर बूँदसँ एकटा नव असुर जनमैत अछि। चामुण्डा रक्त धरती पर नहि खसए दैत छथि आ देवी ओकर वध करैत छथि।", "रक्तबीज के रक्त की हर बूँद से एक नया असुर पैदा होता है। चामुण्डा रक्त धरती पर नहीं गिरने देतीं और देवी उसका वध करती हैं।", "From every drop of Raktabija’s blood a new demon is born. Chamunda lets no drop reach the earth, and the Devi slays him."),
    Localized("शुम्भ आ निशुम्भ दुनू स्वयं युद्धमे अबैत छथि। देवी निशुम्भक वध करैत छथि।", "शुम्भ और निशुम्भ दोनों स्वयं युद्ध में आते हैं। देवी निशुम्भ का वध करती हैं।", "Shumbha and Nishumbha come to battle themselves. The Devi slays Nishumbha."),
    Localized("देवी सभ शक्तिकेँ अपनामे समेटि एकसरि शुम्भसँ लड़ैत छथि आ ओकर वध करैत छथि। संसारमे शांति अबैत अछि।", "देवी सब शक्तियों को अपने में समेटकर अकेली शुम्भ से लड़ती हैं और उसका वध करती हैं। संसार में शांति आती है।", "The Devi draws all her powers into herself, fights Shumbha alone and slays him. Peace returns to the world."),
    Localized("देवता सभ नारायणीक स्तुति करैत छथि। देवी आगाँ अवतार लेबाक वचन दैत छथि।", "देवता नारायणी की स्तुति करते हैं। देवी आगे भी अवतार लेने का वचन देती हैं।", "The gods sing the praise of Narayani. The Devi promises to come again whenever she is needed."),
    Localized("देवी स्वयं कहैत छथि जे ई पाठ सुनला आ पढ़लासँ की फल भेटैत अछि, आ कहिया पढ़बाक चाही।", "देवी स्वयं बताती हैं कि यह पाठ सुनने और पढ़ने से क्या फल मिलता है, और कब पढ़ना चाहिए।", "The Devi herself tells what comes of hearing and reading this paath, and when to read it."),
    Localized("राजा सुरथ आ वैश्य समाधि तप करैत छथि। देवी राजाकेँ राज्यक आ वैश्यकेँ ज्ञानक वर दैत छथि।", "राजा सुरथ और वैश्य समाधि तप करते हैं। देवी राजा को राज्य का और वैश्य को ज्ञान का वर देती हैं।", "King Suratha and the merchant Samadhi do penance. The Devi grants the king his kingdom, and the merchant true knowledge."),
)
internal val DURGA_FORMS = listOf(
    Localized("महाकाली", "महाकाली", "Mahakali"), Localized("महालक्ष्मी", "महालक्ष्मी", "Mahalakshmi"), Localized("महासरस्वती", "महासरस्वती", "Mahasaraswati"),
)
internal const val SAMPUT = "सर्वमङ्गलमङ्गल्ये शिवे सर्वार्थसाधिके। शरण्ये त्र्यम्बके गौरि नारायणि नमोऽस्तु ते॥"
