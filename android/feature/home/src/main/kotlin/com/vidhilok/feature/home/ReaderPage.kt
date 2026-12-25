package com.vidhilok.feature.home

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily

/*
 * The words of the reading page and its smaller parts: what a verse is, a chapter's story, the panels
 * for a verse and for reading along, and "go to…". The page itself is in GranthReader.
 */

internal object RdTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val meaning = L("अर्थ", "अर्थ", "Meaning"); val showing = L("देखा रहल", "दिख रहा", "showing"); val hidden = L("नुकाएल", "छिपा", "hidden")
    val along = L("संग पढ़ू", "साथ पढ़ें", "Read along"); val byVoice = L("बाजि कऽ", "बोलकर", "by voice")
    val sizeT = L("अक्षर", "अक्षर", "Text size"); val colour = L("रंग", "रंग", "Colour")
    val original = L("मूल", "मूल", "Original"); val both = L("मूल + अर्थ", "मूल + अर्थ", "With meaning")
    val simple = L("सरल अर्थ", "सरल अर्थ", "SIMPLE MEANING")
    val sizeHead = L("अक्षर छोट-पैघ करू", "अक्षर छोटे-बड़े करें", "Make the text smaller or bigger")
    val pinch = L("दू आंगुरसँ सेहो: पसारू तँ पैघ, समेटू तँ छोट", "दो उँगलियों से भी: फैलाएँ तो बड़ा, सिकोड़ें तो छोटा", "Pinch works too: spread for bigger, pinch for smaller")
    val colourHead = L("पन्नाक रंग चुनू", "पन्ने का रंग चुनें", "Choose the page colour")
    val own = L("एहि किताबक अपन रंग · सिंदूरी", "इस किताब का अपना रंग · सिंदूरी", "This pothi’s own colour · Sindoori")
    val what = L("की करी?", "क्या करें?", "what would you like?")
    val highlight = L("रंग लगाउ", "रंग लगाएँ", "Highlight"); val close = L("बंद", "बंद", "Close")
    val listening = L("सुनि रहल छी… अहाँ बाजि कऽ पढ़ू", "सुन रहा हूँ… आप बोलकर पढ़ें", "Listening… read aloud")
    val paused = L("अहाँ रुकल छी · जगह एतहि अछि", "आप रुके हैं · जगह यहीं है", "You paused · your place is kept")
    val listenSub = L("जहिना अहाँ बाजब, अगिला शब्द अपने आओत। आवाज फोनक स्पीच सेवा सुनैत अछि; विधिलोक नहि रखैत अछि।", "जैसे-जैसे आप बोलेंगे, अगला शब्द अपने आप आएगा। आवाज़ फ़ोन की स्पीच सेवा सुनती है; विधिलोक नहीं रखता।", "The next word follows as you speak. Your phone’s speech service listens; Vidhilok keeps no sound.")
    val pausedSub = L("जखन चाही आगाँ बाजू, पाठ ओतहिसँ चलत", "जब चाहें आगे बोलें, पाठ वहीं से चलेगा", "Carry on whenever you like; it moves on from here")
    val noService = L("एहि फोनमे आवाज चिन्हबाक सेवा नहि अछि। शब्द छुबि कऽ आगाँ बढ़ू।", "इस फ़ोन में आवाज़ पहचानने की सेवा नहीं है। शब्द छूकर आगे बढ़ें।", "This phone has no speech service. Tap a word to move on.")
    val noNet = L("आवाज चिन्हबा लेल इन्टरनेट चाही। माइक दबा कऽ फेर देखू।", "आवाज़ पहचानने के लिए इंटरनेट चाहिए। माइक दबाकर फिर कोशिश करें।", "Hearing you needs the internet. Tap the mic to try again.")
    val stopped = L("माइक नहि चलि सकल। दबा कऽ फेर देखू।", "माइक नहीं चल सका। दबाकर फिर कोशिश करें।", "The mic could not run. Tap it to try again.")
    val denied = L("माइकक अनुमति नहि भेटल। फोनक सेटिंगमे अनुमति दऽ सकैत छी।", "माइक की अनुमति नहीं मिली। फ़ोन की सेटिंग में अनुमति दे सकते हैं।", "The microphone is not allowed. You can allow it in the phone’s settings.")
    val heard = L("सुनल:", "सुना:", "Heard:"); val again = L("↺ एहि पदसँ", "↺ इस पद से", "↺ This verse again")
    val cont = L("जारी राखू", "जारी रखें", "Continue")
    val coachHead = L("पढ़ब कोना?", "कैसे पढ़ें?", "How to read")
    val coach = listOf(
        "👆" to L("पद छुबू: अगिला पद", "पद छुएँ: अगला पद", "Tap the verse: on to the next"),
        "👈" to L("आंगुर घसकाउ: पन्ना पलटत", "उँगली सरकाएँ: पन्ना पलटेगा", "Swipe: the page turns"),
        "अ" to L("बुन्दी बला शब्द छुबू: ओकर अर्थ", "बिंदी वाला शब्द छुएँ: उसका अर्थ", "Tap a dotted word: its meaning"),
        "✋" to L("पद दबा कऽ राखू: अर्थ आ रंग", "पद दबाए रखें: अर्थ और रंग", "Hold a verse: its meaning, or a highlight"),
    )
    val noWord = L("एहि शब्दक अर्थ एखन शब्दकोशमे नहि अछि।", "इस शब्द का अर्थ अभी शब्दकोश में नहीं है।", "This word is not in our dictionary yet.")
    val verseMeans = L("पदक अर्थ:", "पद का अर्थ:", "The verse means:")
    val ok = L("बुझलहुँ", "समझ गए", "Got it")
    val done = L("पाठ पूरा", "पाठ पूरा", "Paath complete"); val family = L("✆ परिवारकेँ पठाउ", "✆ परिवार को भेजें", "✆ Share with family"); val reread = L("↺ फेरसँ पढ़ू", "↺ फिर से पढ़ें", "↺ Read again")
    val partDone = L("पूरा", "पूरा", "complete")
    val stopHere = L("एतहि रुकू", "यहीं रुकें", "Stop here"); val saved = L("जगह राखल रहत", "जगह सहेजी जाएगी", "your place is saved")
    val next = L("आगाँ", "आगे", "Next"); val fullDone = L("सम्पूर्ण पाठ पूरा", "सम्पूर्ण पाठ पूरा", "Full paath complete"); val finish = L("🙏 पाठ पूरा करू", "🙏 पाठ पूरा करें", "🙏 Finish the paath")
    val where = L("कतय जाउ?", "कहाँ जाएँ?", "go to…"); val before = L("पाठसँ पहिने", "पाठ से पहले", "Before the paath"); val after = L("पाठक बाद", "पाठ के बाद", "After the paath")
    val marks = L("अहाँक निशान", "आपके निशान", "Your bookmarks"); val now = L("अखन", "अभी", "now"); val index = L("किताबक पहिल पन्ना", "किताब का पहला पन्ना", "The book’s first page")
    val samput = L("सम्पुट मंत्र", "सम्पुट मंत्र", "Samput mantra"); val samputSub = L("हर श्लोकक पहिने आ बाद एक मंत्र (अपन इच्छासँ)", "हर श्लोक के पहले और बाद एक मंत्र (अपनी इच्छा से)", "A mantra before and after each verse (if you wish)")
    val on = L("चालू", "चालू", "On"); val off = L("बंद", "बंद", "Off"); val samputOn = L("⟲ सम्पुट चालू: हर श्लोकक पहिने आ बाद", "⟲ सम्पुट चालू: हर श्लोक के पहले और बाद", "⟲ Samput on: before and after every verse"); val turnOff = L("बंद करू", "बंद करें", "Turn off")
    val fold = L("विनियोग · ध्यान", "विनियोग · ध्यान", "Viniyoga · Dhyana"); val full = L("पूरा पढ़ू ▾", "पूरा पढ़ें ▾", "Read in full ▾")
    val about = L("किताबक परिचय", "किताब का परिचय", "About this book"); val hideAbout = L("परिचय बंद करू", "परिचय बंद करें", "Close")
}

internal val HL = mapOf("k" to Color(0xFFE8742B), "h" to Color(0xFFE9B530), "t" to Color(0xFF3FA56C))
private val HL_NAME = mapOf("k" to Localized("कुमकुम", "कुमकुम", "Kumkum"), "h" to Localized("हरदि", "हल्दी", "Haldi"), "t" to Localized("तुलसी", "तुलसी", "Tulsi"))

/** A chapter's viniyoga and dhyana (before the first speaker), and the rest. Only Durga Saptashati's chapters have them. */
internal fun foldOpening(book: Book, ch: Int): Pair<List<Verse>, List<Verse>> {
    val v = book.chapters[ch].verses
    if (book.id != DURGA || ch !in DURGA_ADHYAYS) return emptyList<Verse>() to v
    val n = v.indexOfFirst { "उवाच" in it.text || "ऊचु" in it.text || "रुवाच" in it.text }
    val opens = v.firstOrNull()?.text.orEmpty().let { "विनियोग" in it || "ध्यान" in it || "चरित्र" in it }
    return if (n > 0 && opens) v.take(n) to v.drop(n) else emptyList<Verse>() to v
}

// ───────────────────────── the page ─────────────────────────

@Composable
internal fun Ornament(t: RT, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(60.dp, 1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, t.gd))))
        Text("✦", fontSize = 10.sp, color = t.gd)
        Box(Modifier.size(60.dp, 1.dp).background(Brush.horizontalGradient(listOf(t.gd, Color.Transparent))))
    }
}

/** A chapter of Durga Saptashati: its episode, name and story, its length, and where it stands among the thirteen. */
@Composable
internal fun AdhyayHead(book: Book, nav: ChapterNav, ch: Int, t: RT, lang: String) {
    val n = ch - DURGA_ADHYAYS.first
    val part = nav.long.partOf(ch) ?: return
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${nav.long.sideText(part, lang)} · ${DURGA_FORMS[part.group].pick(lang)}", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.ac, textAlign = TextAlign.Center)
        Text(book.chapters[ch].title.hi.orEmpty().substringBefore(" — "), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 34.sp, color = t.ac, textAlign = TextAlign.Center)
        Text(nav.long.fullTitle(part, lang), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = t.tx, textAlign = TextAlign.Center)
        Text(DURGA_STORY[n].pick(lang), fontSize = 14.5.sp, lineHeight = 22.sp, color = t.tx.copy(alpha = .86f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Text(
            "${num(book.chapters[ch].verses.size, lang)} ${Tx.shlokas.pick(lang)} · ${timeText(minutesOf(book, ch..ch), lang)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = t.mu,
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            nav.long.parts.filter { it.side == Side.MAIN }.groupBy { it.group }.forEach { (g, parts) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { parts.forEach { Dot(it.id in nav.read, it === part, t) } }
                    Text(DURGA_FORMS[g].pick(lang), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = t.mu, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun Dot(read: Boolean, here: Boolean, t: RT) {
    Box(Modifier.size(if (here) 9.dp else 7.dp).clip(CircleShape).background(if (here) t.ac else if (read) t.gd else t.line))
}

private val NUMBERED = Regex("[॥।]\\s*[०-९\\d]")
private val END_NUMBER = Regex("[॥।]{1,2}\\s*([०-९\\d]+)\\s*[॥।]{1,2}\\s*$")
private val SPEAKS = Regex("[ुउ]वाच|ऊचुः")

/** The verse's own number when the text ends with one (॥ १० ॥), else its place in the chapter. */
internal fun verseNumber(v: Verse): Int =
    END_NUMBER.find(v.text.trim())?.groupValues?.get(1)?.map { ch -> "०१२३४५६७८९".indexOf(ch).takeIf { it >= 0 } ?: (ch - '0') }
        ?.fold(0) { acc, d -> acc * 10 + d } ?: v.n

internal fun shown(v: Verse) = v.text.trim()
internal fun speaks(v: Verse) = SPEAKS.containsMatchIn(v.text) && v.text.trim().length < 44
internal fun rubric(v: Verse): Boolean {
    val tx = v.text.trim()
    if ('\n' in tx || speaks(v)) return false
    return (tx.startsWith("॥") && tx.endsWith("॥")) || (tx.length < 34 && !NUMBERED.containsMatchIn(tx) && (v.kind == "prose" || v.kind == "shloka"))
}

/** A word's meaning, right under its verse. */
@Composable
internal fun WordBubble(word: String, m: WordMeaning?, verseMeaning: Localized?, lang: String) {
    val shape = RoundedCornerShape(16.dp)
    val soft = Color(0xFFFBEBD0)
    Column(Modifier.padding(top = 8.dp).fillMaxWidth().shadow(10.dp, shape).clip(shape).background(Color(0xFF2A1406)).border(1.dp, Color(0x66E0B455), shape).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(word, fontFamily = TiroFamily, fontSize = 22.sp, color = Color(0xFFFCE7B2))
            if (m != null) Text(m.say, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = soft.copy(alpha = .75f), modifier = Modifier.padding(start = 8.dp))
        }
        if (m != null) Text(if (lang == "en") m.en else m.hi, fontSize = 14.sp, lineHeight = 21.sp, color = soft)
        else {
            // Not in the word list yet: say so, and give the verse's own meaning when there is one.
            Text(RdTx.noWord.pick(lang), fontSize = 12.5.sp, lineHeight = 18.sp, color = soft.copy(alpha = .75f))
            verseMeaning?.let { Text("${RdTx.verseMeans.pick(lang)} ${it.pick(lang)}", fontSize = 14.sp, lineHeight = 21.sp, color = soft, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

internal fun Modifier.panel(t: RT): Modifier {
    val shape = RoundedCornerShape(22.dp)
    return fillMaxWidth().shadow(14.dp, shape).clip(shape).background(t.card).border(1.dp, t.line, shape)
        .pointerInput(Unit) { detectTapGestures { } } // taps on the panel are not taps on the page
}

/** What to do with the verse that was tapped. */
@Composable
internal fun Actions(bookId: String, v: Verse, t: RT, lang: String, prefs: ReaderPrefs, modifier: Modifier, meaningOn: Boolean, onMeaning: () -> Unit, onShare: () -> Unit, onClose: () -> Unit) {
    Column(modifier.panel(t).padding(12.dp)) {
        Text("${Tx.kinds[v.kind]?.pick(lang).orEmpty()} ${num(verseNumber(v), lang)} · ${RdTx.what.pick(lang)}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.mu)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val cell = @Composable { icon: String, label: String, onClick: () -> Unit ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .12f)).clickable(onClick = onClick).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(icon, fontSize = 19.sp); Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = t.tx, textAlign = TextAlign.Center)
                }
            }
            if (v.meaning != null && !meaningOn) cell("📜", RdTx.meaning.pick(lang), onMeaning)
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(RdTx.highlight.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.mu, modifier = Modifier.padding(end = 4.dp))
            val now = prefs.colorOf(bookId, v.id)
            HL.forEach { (k, color) ->
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { prefs.setColor(bookId, v.id, if (now == k) null else k); onClose() }.semantics { contentDescription = HL_NAME.getValue(k).pick(lang); selected = now == k }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(color).border(2.dp, if (now == k) t.tx else t.line, CircleShape))
                }
            }
            Spacer(Modifier.weight(1f))
            Text(RdTx.close.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = t.mu, modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(horizontal = 14.dp, vertical = 12.dp))
        }
    }
}

@Composable
internal fun VoicePanel(vo: VoiceFollow, t: RT, lang: String, modifier: Modifier, onVerse: () -> Unit, onClose: () -> Unit) {
    val ring by rememberInfiniteTransition(label = "mic").animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ring")
    Column(modifier.panel(t).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).drawBehind {
                    if (!vo.paused) for (k in 0..1) { val q = (ring + k * .5f) % 1f; drawCircle(t.gd.copy(alpha = .5f * (1 - q)), size.minDimension / 2 * (1 + q * .8f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())) }
                }.clip(CircleShape).background(if (vo.paused) Brush.linearGradient(listOf(t.line, t.line)) else Brush.linearGradient(listOf(t.gd, t.ac))).clickable(role = Role.Button) { vo.toggle() }.semantics { contentDescription = "Mic" },
                contentAlignment = Alignment.Center,
            ) { Text(if (vo.paused) "▶" else "🎤", fontSize = 21.sp, color = t.tx) }
            Column(Modifier.padding(start = 14.dp)) {
                Text((if (vo.paused) RdTx.paused else RdTx.listening).pick(lang), fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = t.tx)
                val sub = when (vo.problem) {
                    VoiceFollow.Problem.NO_SERVICE -> RdTx.noService
                    VoiceFollow.Problem.NO_NETWORK -> RdTx.noNet
                    VoiceFollow.Problem.STOPPED -> RdTx.stopped
                    null -> if (vo.paused) RdTx.pausedSub else RdTx.listenSub
                }
                Text(sub.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = t.mu)
            }
        }
        Text(
            buildAnnotatedString { append(RdTx.heard.pick(lang) + "  "); pushStyle(SpanStyle(color = t.tx, fontFamily = TiroFamily, fontSize = 14.sp)); append(vo.heard.ifEmpty { "…" }); pop() },
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = t.mu, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .1f)).padding(horizontal = 10.dp, vertical = 8.dp),
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton(RdTx.again.pick(lang), t, Modifier.weight(1f), onVerse)
            SoftButton("✕ " + RdTx.close.pick(lang), t, Modifier.weight(1f), onClose)
        }
    }
}

@Composable
private fun SoftButton(text: String, t: RT, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(t.gd.copy(alpha = .14f)).clickable(onClick = onClick).padding(6.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = t.tx, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun Diya(modifier: Modifier) {
    val f by rememberInfiniteTransition(label = "diya").animateFloat(1f, 1.1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "flame")
    Canvas(modifier) {
        val s = size.width / 120f
        drawCircle(Color(0xFFFFC46B).copy(alpha = .16f), 56 * s, Offset(60 * s, 60 * s))
        drawPath(Path().apply { moveTo(22 * s, 70 * s); lineTo(98 * s, 70 * s); cubicTo(94 * s, 90 * s, 78 * s, 100 * s, 60 * s, 100 * s); cubicTo(42 * s, 100 * s, 26 * s, 90 * s, 22 * s, 70 * s); close() }, Color(0xFFC9A24E))
        scale(2f - f, f, Offset(60 * s, 66 * s)) {
            drawPath(Path().apply { moveTo(60 * s, 22 * s); cubicTo(72 * s, 38 * s, 72 * s, 50 * s, 60 * s, 66 * s); cubicTo(48 * s, 50 * s, 48 * s, 38 * s, 60 * s, 22 * s); close() }, Color(0xFFF2B45C))
            drawPath(Path().apply { moveTo(60 * s, 40 * s); cubicTo(65 * s, 48 * s, 65 * s, 54 * s, 60 * s, 62 * s); cubicTo(55 * s, 54 * s, 55 * s, 48 * s, 60 * s, 40 * s); close() }, Color(0xFFFFF2D2))
        }
    }
}

// ───────────────────────── go to… ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoSheet(
    book: Book, nav: ChapterNav?, prefs: ReaderPrefs, t: RT, lang: String, mala: Boolean, samput: Boolean, onSamput: () -> Unit,
    onClose: () -> Unit, onMala: () -> Unit, onVerse: (Int, String) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(interactionSource = null, indication = null, onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        androidx.compose.animation.AnimatedVisibility(remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }, enter = slideInVertically { it }) {
            Column(
                Modifier.fillMaxWidth().padding(top = 90.dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(t.card).pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(t.line))
                Text("${book.title.pick(lang)} · ${RdTx.where.pick(lang)}", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = t.tx, modifier = Modifier.padding(top = 10.dp))
                if (mala) Box(Modifier.padding(top = 10.dp)) { SoftButton("◎ " + Tx.mala.pick(lang), t, Modifier.fillMaxWidth(), onMala) }
                if (nav != null) {
                    Row(Modifier.padding(vertical = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        nav.long.path.forEach { Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(if (it === nav.part) t.ac else if (it.id in nav.read) t.gd else t.line)) }
                    }
                }
                val marks = prefs.marksOf(book.id)
                if (marks.isNotEmpty()) {
                    SheetHead("🔖 " + RdTx.marks.pick(lang), t)
                    book.chapters.forEachIndexed { ch, c -> c.verses.filter { it.id in marks }.forEach { v ->
                        Text(
                            "${num(verseNumber(v), lang)} · ${shown(v).lines().first()}", fontFamily = TiroFamily, fontSize = 14.5.sp, color = t.tx, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onVerse(ch, v.id) }.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    } }
                }
                if (nav == null) return@Column
                SheetHead(nav.long.mainTitle.pick(lang), t)
                nav.long.parts.filter { it.side == Side.MAIN }.groupBy { it.group }.forEach { (g, parts) ->
                    nav.long.groups.getOrNull(g)?.let { Text(it.name.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = t.gd, modifier = Modifier.padding(top = 6.dp)) }
                    parts.forEach { part ->
                        val here = part === nav.part; val read = part.id in nav.read
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (here) t.gd.copy(alpha = .16f) else Color.Transparent).clickable { onClose(); if (!here) nav.onGo(part.sections.first, null) }.heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(if (here) t.ac else t.line), contentAlignment = Alignment.Center) {
                                Text(if (read && !here) "✓" else part.numbers?.let { num(it.first, lang) } ?: "✦", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (here) t.bg else t.tx)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(nav.long.fullTitle(part, lang), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = t.tx)
                                Text(timeText(minutesOf(book, part.sections), lang), fontSize = 12.sp, lineHeight = 15.sp, color = t.mu)
                            }
                            if (here) Text(RdTx.now.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = t.ac)
                        }
                    }
                }
                for ((side, head) in listOf(Side.BEFORE to RdTx.before, Side.AFTER to RdTx.after)) {
                    val parts = nav.long.parts.filter { it.side == side }.ifEmpty { null } ?: continue
                    SheetHead(head.pick(lang), t)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        parts.forEach { part ->
                            Text(
                                (if (part.id in nav.read) "✓ " else "") + part.title.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (part === nav.part) t.ac else t.tx,
                                modifier = Modifier.padding(vertical = 3.dp).clip(CircleShape).background(t.gd.copy(alpha = .13f)).clickable { onClose(); if (part !== nav.part) nav.onGo(part.sections.first, null) }.padding(horizontal = 13.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                if (book.id == DURGA) {
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.gd.copy(alpha = .1f)).clickable(onClick = onSamput).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(RdTx.samput.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = t.tx)
                            Text(RdTx.samputSub.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, color = t.mu)
                        }
                        Text((if (samput) RdTx.on else RdTx.off).pick(lang), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.ac)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHead(text: String, t: RT) = Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = t.ac, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))

/** Off when the phone's animations are off. */
internal fun stillPhone(ctx: android.content.Context) = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
