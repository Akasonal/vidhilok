package com.vidhilok.feature.home

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.MuktaFamily
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/*
 * "Ask the Panchang" on Home: a chat answered on the phone from the Panchang's own data ([ask]). What was
 * asked stays on this phone for two hours, also when the app is closed, and is then deleted.
 */

internal const val CHAT_KEEP_MS = 2 * 60 * 60 * 1000L

/**
 * One question: when it was asked, the day it was asked on, and the answer before it ([ctx]), which holds the words of the
 * question asked at [root]. [leans]: this one makes sense only with that ("when is its parana?"), so the two are deleted together.
 */
internal class ChatLine(val text: String, val at: Long, val day: LocalDate, val ctx: PAskCtx? = null, val root: Long = at, val leans: Boolean = false)

/** The chat kept on this phone. Answers are not kept: they are worked out again from the question. */
internal class HomeChat private constructor(ctx: Context) {
    private val app = ctx.applicationContext
    private val file = File(app.noBackupFilesDir, "home_chat.json")
    private val _lines = mutableStateListOf<ChatLine>()
    val lines: List<ChatLine> get() = _lines

    init { _lines += read() }

    fun add(line: ChatLine) { _lines += line; save() }

    fun clear() { _lines.clear(); save() }

    /** Deletes every question asked two hours ago or more. */
    fun prune(now: Long = System.currentTimeMillis()) {
        // a time ahead of the clock means the clock was moved back: its age is unknown, so it goes too
        fun over(at: Long) = now - at !in 0 until CHAT_KEEP_MS
        val left = _lines.filterNot { over(it.at) || (it.leans && over(it.root)) }.map { if (it.ctx != null && over(it.root)) ChatLine(it.text, it.at, it.day) else it }
        if (left != _lines.toList()) { _lines.clear(); _lines += left; save() } else if (left.isNotEmpty()) wake()
    }

    private fun save() {
        if (_lines.isEmpty()) { file.delete(); return }
        val a = JSONArray()
        for (l in _lines) a.put(JSONObject().put("q", l.text).put("at", l.at).put("day", l.day.toString()).put("root", l.root).put("leans", l.leans).apply {
            l.ctx?.let { c -> put("ctx", JSONObject().put("date", c.date?.toString()).put("q", c.q).put("kind", c.kind?.name)) }
        })
        runCatching { file.writeText(a.toString()) }
        wake()
    }

    private fun read(): List<ChatLine> = if (!file.exists()) emptyList() else runCatching {
        val a = JSONArray(file.readText())
        fun JSONObject.text(k: String) = if (isNull(k)) null else getString(k)
        List(a.length()) { a.getJSONObject(it) }.map { o ->
            val c = o.optJSONObject("ctx")?.let { c -> PAskCtx(c.text("date")?.let(LocalDate::parse), c.text("q"), c.text("kind")?.let(PKind::valueOf)) }
            ChatLine(o.getString("q"), o.getLong("at"), LocalDate.parse(o.getString("day")), c, o.getLong("root"), o.getBoolean("leans"))
        }
    }.getOrElse { file.delete(); emptyList() }

    /** Deletes the oldest question when its two hours are over, even if the app is closed by then. */
    private fun wake() {
        val at = (_lines.minOfOrNull { minOf(it.at, it.root) } ?: return) + CHAT_KEEP_MS
        val pi = PendingIntent.getBroadcast(app, 7202, Intent(app, HomeChatEraser::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        app.getSystemService(AlarmManager::class.java)?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    companion object {
        @Volatile private var one: HomeChat? = null
        fun get(ctx: Context) = one ?: synchronized(this) { one ?: HomeChat(ctx).also { one = it } }

        /** As after the app was closed and opened again. For tests. */
        internal fun forget() { one = null }
    }
}

/** Wakes when a question's two hours are over, and after the phone was restarted. */
class HomeChatEraser : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = HomeChat.get(context).prune()
}

private object ChTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val kept = L("ई बातचीत २ घंटा बाद फोनसँ मेटा जाएत", "यह बातचीत 2 घंटे बाद फ़ोन से मिट जाती है", "This chat is deleted from your phone after 2 hours")
    val send = L("पठाउ", "भेजें", "Send")
    val speak = L("बाजि कऽ पूछू", "बोलकर पूछें", "Ask by voice")
}

private val NIGHT = Color(0xFF1A1550)
private val VIOLET = Color(0xFF3A2F8F)
private val SEND_ICON = "M3.5 20l17-8-17-8v6.300l10 1.700-10 1.700z"
private val MIC_ICON = "M12 3.500a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0v-5a3 3 0 0 1 3-3zM6 11.500a6 6 0 0 0 12 0M12 17.500v3"

/** The round button that floats over Home. */
@Composable
internal fun ChatButton(lang: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val label = P4.chatT.pick(lang)
    Box(
        modifier.size(56.dp).shadow(8.dp, CircleShape, spotColor = Color(0xFFC77A1E)).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFFFFE7A8), Color(0xFFE8A64A), Color(0xFFC77A1E)))).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text("💬", fontSize = 23.dp.fixedSp(), modifier = Modifier.clearAndSetSemantics {}) }
}

/** The chat over Home. [today] is a day the Panchang covers. */
@Composable
internal fun ChatPage(p: Panchang, today: LocalDate, lang: String, onClose: () -> Unit, onOpenDay: (LocalDate) -> Unit, clock: () -> Long = System::currentTimeMillis) {
    BackHandler(onBack = onClose)
    val ctx = LocalContext.current
    val chat = remember { HomeChat.get(ctx) }
    LaunchedEffect(chat) { while (true) { chat.prune(clock()); delay(20_000) } }
    val (bells, onBell) = rememberBells()
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val send: (String) -> Unit = { raw ->
        val q = raw.trim().take(200)
        if (q.isNotEmpty()) {
            val last = chat.lines.lastOrNull()
            val was = last?.let { nextCtx(p.ask(it.text, it.day, lang, it.ctx), it.ctx, it.text) }
            val now = clock()
            val root = if (last == null || was == null) now else if (was.q == last.text || last.ctx == null) last.at else last.root
            chat.add(ChatLine(q, now, today, was, root, leans = was != null && p.ask(q, today, lang, was) != p.ask(q, today, lang)))
            input = ""
        }
    }
    LaunchedEffect(chat.lines.size) { if (chat.lines.isNotEmpty()) list.animateScrollToItem(chat.lines.size) }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(send)
    }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFFFFF6EA), .6f to Color(0xFFF7F1FF), 1f to Color(0xFFEEF3FF)))
            .clickable(remember { MutableInteractionSource() }, null) {}.windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars).union(WindowInsets.ime)),
    ) {
        Column(Modifier.padding(horizontal = 14.dp)) {
            PageHead(P4.chatT.pick(lang), lang, onClose)
            Text(P4.chatS.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2)
            Text("🕑 " + ChTx.kept.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, color = HC.ink2, modifier = Modifier.padding(bottom = 8.dp))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "hello") { Hello(lang, send) }
            itemsIndexed(chat.lines, key = { i, l -> "${l.at}-$i" }) { i, l ->
                val r = remember(l, lang) { p.ask(l.text, l.day, lang, l.ctx) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        l.text, fontSize = 15.sp, lineHeight = 21.sp, color = Color.White,
                        modifier = Modifier.align(Alignment.End).padding(start = 48.dp).clip(RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp)).background(NIGHT).padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                    Answer(p, r, l.day, today, lang, bells, onBell, onOpenDay, last = i == chat.lines.lastIndex)
                    val more = P4.fu[r.kind].orEmpty()
                    if (more.isNotEmpty() && i == chat.lines.lastIndex) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { more.forEach { q -> Chip(q.pick(lang), send) } }
                }
            }
        }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(26.dp)
            Row(Modifier.weight(1f).heightIn(min = 52.dp).shadow(3.dp, shape).clip(shape).background(Color.White).padding(start = 16.dp, end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                val hint = P4.typeQ.pick(lang)
                Box(Modifier.weight(1f)) {
                    if (input.isEmpty()) Text(hint, fontSize = 15.sp, color = Color(0xFF6B6478), maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
                    BasicTextField(
                        input, { input = it.take(200) }, singleLine = true, textStyle = TextStyle(fontSize = 15.sp, color = HC.ink, fontFamily = MuktaFamily),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
                    )
                }
                Round(SEND_ICON, ChTx.send.pick(lang), Color(0xFFB4530C), Color.White) { send(input) }
            }
            Spacer(Modifier.width(6.dp))
            Round(MIC_ICON, ChTx.speak.pick(lang), NIGHT, Color(0xFFFFD98A)) {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "en") "en-IN" else "hi-IN").putExtra(RecognizerIntent.EXTRA_PROMPT, P4.listening.pick(lang))
                try { speech.launch(i) } catch (_: ActivityNotFoundException) { }
            }
        }
    }
}

@Composable
private fun Round(icon: String, label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { StrokeIcon(icon, fg) }
    }
}

@Composable
private fun Chip(text: String, onAsk: (String) -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button) { onAsk(text) }, contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = VIOLET, modifier = Modifier.clip(CircleShape).background(Color.White).border(1.5.dp, Color(0xFFCFC6FF), CircleShape).padding(horizontal = 13.dp, vertical = 7.dp))
    }
}

@Composable
private fun Hello(lang: String, onAsk: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)).background(Brush.linearGradient(listOf(NIGHT, VIOLET))).padding(14.dp)) {
        Text(P4.hello.pick(lang), fontSize = 15.sp, lineHeight = 22.sp, color = Color.White)
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            P4.sg.chunked(2).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { q ->
                        Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .14f)).clickable(role = Role.Button) { onAsk(q.pick(lang)) }.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                            Text(q.pick(lang), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Answer(p: Panchang, r: PReply, asked: LocalDate, today: LocalDate, lang: String, bells: Set<LocalDate>, onBell: (LocalDate) -> Unit, onOpenDay: (LocalDate) -> Unit, last: Boolean) {
    val shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    Column(
        Modifier.padding(end = 28.dp).fillMaxWidth().shadow(3.dp, shape).clip(shape).background(Color.White).padding(13.dp).semantics { if (last) liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (r.kind == PKind.NONE) { Text(P4.notFound.pick(lang), fontSize = 15.sp, lineHeight = 21.sp, color = HC.ink); return@Column }
        Text(P4.understood.pick(lang) + " " + r.tags.joinToString(" · ") { it.text }, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = HC.ink2)
        when (r.kind) {
            PKind.MUH -> {
                val name = p.muhurat.firstOrNull { it.key == r.muhKey }?.name?.pick(lang)?.short().orEmpty()
                Text(P4.muhNext(name, lang), fontSize = 15.sp, lineHeight = 21.sp, color = HC.ink)
                if (r.muhDates.isEmpty()) Text(P4.none.pick(lang), fontSize = 15.sp, color = HC.ink2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.muhDates.forEach { d ->
                        Column(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE3F6EA)).clickable(role = Role.Button) { onOpenDay(d) }.padding(horizontal = 11.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(dateLabel(d, lang), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0E5A30))
                            Text(p.day(d)?.weekday?.pick(lang).orEmpty(), fontSize = 12.sp, lineHeight = 15.sp, color = Color(0xFF0E5A30))
                        }
                    }
                }
            }
            PKind.CAUT -> {
                Text(r.title, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                if (r.cautions.isNotEmpty()) Text(P4.avoid.pick(lang), fontSize = 14.sp, lineHeight = 19.sp, color = Color(0xFF8A3A22))
            }
            else -> {
                val d = r.date ?: return@Column
                Text("${dateLabel(d, if (lang == "en") "enFull" else lang)} · ${PTx.inDays(daysBetween(today, d), lang)}".takeIf { !d.isBefore(today) } ?: dateLabel(d, if (lang == "en") "enFull" else lang), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB03A10))
                Text(r.title, fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 26.sp, color = HC.ink)
                if (r.sub.isNotEmpty()) Text(r.sub, fontSize = 14.sp, lineHeight = 19.sp, color = HC.ink2)
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.isAfter(today)) {
                        val on = d in bells
                        Act((if (on) PTx.reminded else PTx.remind).pick(lang), if (on) Color(0xFFFFE9B0) else Color(0xFFF3EEE4), Modifier.weight(1f)) { onBell(d) }
                    }
                    Act(P4.inCal.pick(lang), Color(0xFFF3EEE4), Modifier.weight(1f)) { onOpenDay(d) }
                }
            }
        }
    }
}

@Composable
private fun Act(text: String, bg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxHeight().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = HC.ink, textAlign = TextAlign.Center)
    }
}
