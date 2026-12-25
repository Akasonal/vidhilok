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
import java.time.LocalDate

/*
 * Bookings (design bookings-v4). The server cannot take bookings yet, so the "journey" and the
 * upcoming puja are shown as they truly are: empty, with the next good day from the Panchang. The
 * tracker, cancel page and same-day request are drawn in the design and come with the server side.
 */

private object BkTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val title = L("बुकिंग", "बुकिंग", "Bookings")
    fun hello(name: String?, lang: String) = name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }?.let { n -> when (lang) { "en" -> "Namaste, $n ji"; "mai" -> "प्रणाम, $n जी"; else -> "नमस्ते, $n जी" } }
    val journey = L("अहाँक पूजा-यात्रा", "आपकी पूजा-यात्रा", "Your puja journey")
    val each = L("पहिल पूजासँ शुरू होएत", "पहली पूजा से शुरू होगी", "begins with your first puja")
    val upcoming = L("आगामी पूजा", "आने वाली पूजा", "Upcoming puja")
}

/** The next Purnima from [today], the usual day for a Satyanarayan Katha. */
internal fun Panchang.nextPurnima(today: LocalDate): LocalDate? =
    days.values.filter { it.tithiN == 15 && !it.date.isBefore(today) }.minOfOrNull { it.date }

internal fun purnimaLine(d: LocalDate, today: LocalDate, lang: String): String {
    val at = dateLabel(d, lang)
    val inDays = if (d == today) PTx.today.pick(lang) else PTx.inDays(daysBetween(today, d), lang)
    return when (lang) {
        "en" -> "Purnima, $at ($inDays): a day for Satyanarayan Katha"
        "mai" -> "पूर्णिमा, $at ($inDays): सत्यनारायण कथाक दिन"
        else -> "पूर्णिमा, $at ($inDays): सत्यनारायण कथा का दिन"
    }
}

@Composable
internal fun BookingsTab(
    user: HomeUser, services: ServicesState, onOpenPujas: () -> Unit, onOpenPuja: (String, PujaMode) -> Unit, onOpenDay: (LocalDate) -> Unit,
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
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f)), contentAlignment = Alignment.Center) { Text("🪔", fontSize = 20.sp) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(BkTx.journey.pick(lang), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF6ECFF))
                    Text(BkTx.each.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, color = Color(0xFFD6C6EA))
                }
            }
            p?.let { pan -> pan.nextPurnima(today)?.let { d ->
                Row(Modifier.padding(top = 11.dp).fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .09f)).clickable { onOpenDay(d) }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(purnimaLine(d, today, lang), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF3E6FF), modifier = Modifier.weight(1f))
                    Text("›", fontSize = 20.sp, color = Color(0xFFFFE2A8))
                }
            } }
        }
        SectionHead(BkTx.upcoming.pick(lang))
        val card = RoundedCornerShape(22.dp)
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp).fillMaxWidth().clip(card).background(Color.White).border(1.dp, Color(0xFFEBE2D3), card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.bookings_empty_title), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink)
            Text(stringResource(R.string.bookings_empty_body), fontSize = 14.sp, lineHeight = 20.sp, color = HC.ink2)
        }
        SectionHead(PjC.title.pick(lang), PjC.sub.pick(lang), PjC.all.pick(lang), onOpenPujas)
        Spacer(Modifier.height(10.dp))
        ModeSwitch(listOf(PujaMode.HOME to PjC.home.pick(lang), PujaMode.CALL to PjC.call.pick(lang)), mode, Modifier.padding(horizontal = 14.dp), on = Color.White, onText = HC.ink) { mode = it }
        PujaRow(mode, services, p, today, lang, onOpenPuja)
        Spacer(Modifier.height(18.dp))
        SameDayCard(lang)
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
