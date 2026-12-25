package com.vidhilok.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.LocalDate

/*
 * Bookings (design bookings-v5). The server cannot take bookings yet, so the screen is the one for a family
 * with no booking: a puja recommended for its next good day, and every other puja. The
 * tracker, cancel page and same-day request are drawn in the design and come with the server side.
 */

private object BkTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val title = L("बुकिंग", "बुकिंग", "Bookings")
    fun hello(name: String?, lang: String) = name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }?.let { n -> when (lang) { "en" -> "Namaste, $n ji"; "mai" -> "प्रणाम, $n जी"; else -> "नमस्ते, $n जी" } }
    val starts = L("अहाँक पूजा-यात्रा एतयसँ शुरू होएत", "आपकी पूजा-यात्रा यहाँ से शुरू होगी", "Your puja journey starts here")
    val none = L("एखन कोनो बुकिंग नहि अछि", "अभी कोई बुकिंग नहीं है", "You have no booking yet")
    val rec = L("अहाँ लेल सुझाव", "आपके लिए सुझाव", "Recommended for you")
    val book = L("पूजा बुक करू", "पूजा बुक करें", "Book puja")
    val all = L("सभ पूजा देखू", "सब पूजाएँ देखें", "Explore all pujas")
    val remind = L("एक दिन पहिने मोन पाड़ू", "एक दिन पहले याद दिलाएँ", "Remind me the evening before")
}

/** The next Purnima from [today], the usual day for a Satyanarayan Katha. */
internal fun Panchang.nextPurnima(today: LocalDate): LocalDate? =
    days.values.filter { it.tithiN == 15 && !it.date.isBefore(today) }.minOfOrNull { it.date }

private fun purnimaLine(d: LocalDate, lang: String): String {
    val day = "${Tx.daysFull[d.dayOfWeek.value - 1].pick(lang)} ${dateLabel(d, if (lang == "en") "enFull" else lang)}"
    return if (lang == "en") "Purnima, $day" else "पूर्णिमा, $day"
}

@Composable
internal fun BookingsTab(
    user: HomeUser, services: ServicesState, onOpenPujas: () -> Unit, onOpenPuja: (String, PujaMode) -> Unit, onOpenDay: (LocalDate) -> Unit, onOpenSameDay: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val lang = appLanguage()
    val ctx = LocalContext.current
    val p by produceState<Panchang?>(null) { value = withContext(Dispatchers.IO) { Panchang.get(ctx) } }
    var mode by rememberSaveable { mutableStateOf(PujaMode.HOME) }
    Column(Modifier.fillMaxSize().background(HC.ivory).verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).padding(bottom = 20.dp)) {
        Row(Modifier.padding(start = 18.dp, end = 14.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(BkTx.title.pick(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 33.sp, color = HC.ink)
                BkTx.hello(user.name, lang)?.let { Text(it, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3) }
            }
            user.cityName?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = HC.ink2, modifier = Modifier.clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFE8DFD0), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp)) }
        }
        val dark = RoundedCornerShape(24.dp)
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp).fillMaxWidth().clip(dark).background(Brush.linearGradient(listOf(Color(0xFF24123A), Color(0xFF3A1A4A), Color(0xFF5A2440)))).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f)).border(1.5.dp, Color(0xFFF6D990), CircleShape), contentAlignment = Alignment.Center) { Text("🪔", fontSize = 20.sp) }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(BkTx.starts.pick(lang), fontFamily = TiroFamily, fontSize = 20.sp, lineHeight = 26.sp, color = Color(0xFFF6ECFF))
                    Text(BkTx.none.pick(lang), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE4D6F2))
                }
            }
            Recommended(p, today, lang, onOpenPujas, onOpenPuja, onOpenDay)
        }
        SectionHead(PjC.title.pick(lang), PjC.sub.pick(lang), PjC.all.pick(lang), onOpenPujas)
        Spacer(Modifier.height(10.dp))
        ModeSwitch(listOf(PujaMode.HOME to PjC.home.pick(lang), PujaMode.CALL to PjC.call.pick(lang)), mode, Modifier.padding(horizontal = 14.dp), on = Color.White, onText = HC.ink) { mode = it }
        PujaRow(mode, services, p, today, lang, onOpenPuja)
        Spacer(Modifier.height(18.dp))
        SameDayCard(lang, onOpen = onOpenSameDay)
    }
}

/** The puja worth booking next, with its day: Satyanarayan Katha on the coming Purnima. */
@Composable
private fun Recommended(p: Panchang?, today: LocalDate, lang: String, onOpenPujas: () -> Unit, onOpenPuja: (String, PujaMode) -> Unit, onOpenDay: (LocalDate) -> Unit) {
    val puja = pujaInfo("satyanarayan-katha")!!
    val d = p?.nextPurnima(today)
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFFBF2)).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GodPicture(puja.god, Modifier.size(64.dp, 74.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.padding(start = 11.dp).weight(1f).clip(RoundedCornerShape(12.dp)).clickable(enabled = d != null) { d?.let(onOpenDay) }) {
                Text(BkTx.rec.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A4A0C))
                Text(puja.name.pick(lang), fontFamily = TiroFamily, fontSize = 18.5.sp, lineHeight = 24.sp, color = HC.ink)
                if (d != null) Text(purnimaLine(d, lang), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = HC.ink2)
            }
            if (d != null) {
                val (bells, onBell) = rememberBells()
                val on = d in bells
                val label = BkTx.remind.pick(lang)
                Box(Modifier.size(48.dp).clip(CircleShape).toggleable(on, role = Role.Switch) { onBell(d) }.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (on) HC.gold else Color.Transparent), contentAlignment = Alignment.Center) { StrokeIcon(BELL, if (on) Color.White else Color(0xFF8A4A0C)) }
                }
            }
        }
        Row(Modifier.padding(top = 10.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanSlab(BkTx.book.pick(lang), Pan.book, Pan.bookFoot, Modifier.weight(1f).fillMaxHeight()) { onOpenPuja(puja.id, PujaMode.HOME) }
            PanButton(BkTx.all.pick(lang), Modifier.weight(1f).fillMaxHeight(), Color(0xFFF3E6CE)) { onOpenPujas() }
        }
    }
}

/** A section's heading: its name, a thin gold thread, and a link where there is more to see. */
@Composable
internal fun SectionHead(title: String, sub: String? = null, link: String? = null, onLink: () -> Unit = {}) {
    Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 22.dp)) {
        Row(Modifier.heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = HC.ink)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color(0xFFD9B676), Color.Transparent))))
            if (link != null) Box(Modifier.clip(CircleShape).clickable(onClick = onLink).heightIn(min = 48.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text(link, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = HC.gold2) }
        }
        if (sub != null) Text(sub, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = HC.ink3)
    }
}
