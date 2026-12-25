package com.vidhilok.feature.home

import android.content.Context
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily

/* Home's lower half (design home-premium-v8): ask a Panditji, and what is coming soon. */

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

private object HsTx {
    val ask = L("पंडित जीसँ पूछू", "पंडित जी से पूछें", "Ask Panditji")
    val mind = L("कोनो परेशानी अछि जे पंडित जीकेँ कहए चाहैत छी?", "कोई परेशानी है जो पंडित जी को बताना चाहें?", "Any problem you want to share with Panditji?")
    val free = L("जल्दी खुजत", "जल्द खुलेगा", "Opens soon")
    val body = L("अपन बात लिखि वा बाजि कऽ बताउ। पंडित जी अहाँकेँ कॉल करताह।", "अपनी बात लिखकर या बोलकर बताएँ। पंडित जी आपको कॉल करेंगे।", "Type it or say it. Panditji will call you.")
    val such = L("जेना:", "जैसे:", "For example:")
    val qs = listOf(
        L("तारीखक दुविधा", "तारीख़ की उलझन", "Choosing a date"),
        L("घरक परेशानी", "घर की परेशानी", "A problem at home"),
        L("कोन पूजा कराबी?", "कौन-सी पूजा कराऊँ?", "Which puja do I need?"),
    )
    val soon = L("जल्दी आबि रहल अछि", "जल्द आ रहा है", "Coming soon")
    val notify = L("हमरा बताउ", "मुझे बताएँ", "Notify me")
    val whenOpen = L("खुजलापर हमरा बताउ", "खुलने पर मुझे बताएँ", "Tell me when it opens")
    val told = L("हम बताएब", "हम बताएँगे", "We’ll tell you")
    val noted = L("खुजलापर ऐपमे बताएब", "खुलते ही ऐप में बताएँगे", "We’ll tell you in the app")
}

/** Which coming features the person wants to hear about, kept on the phone; read when one of them opens. */
internal object SoonPrefs {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("vidhilok_home", Context.MODE_PRIVATE)
    fun wanted(c: Context): Set<String> = prefs(c).getStringSet("notify_soon", null)?.toSet().orEmpty()
    fun toggle(c: Context, id: String): Set<String> {
        val now = wanted(c).let { if (id in it) it - id else it + id }
        prefs(c).edit().putStringSet("notify_soon", now).apply()
        return now
    }
}

/** The scene of the design: a tangled thought on the left becomes a straight line to a Panditji who calls (332 × 112 units). */
private val SCENE = listOf(
    PMark("M92 44c-16-22 22-34 30-12s-34 28-34 6 40-20 38 2-36 18-28-2 34-14 30 6-20 14-26 4", null, 0xFF7A66C8, 2f),
    PMark("M128 46c22 14 34 14 52 14h50", null, 0xFF2F9D5A, 2f, dashed = true),
    PMark("M72.6 54a3.4 3.4 0 1 0 6.8 0a3.4 3.4 0 1 0 -6.8 0ZM64.800 60a2.200 2.200 0 1 0 4.400 0a2.200 2.200 0 1 0 -4.400 0Z", 0xFF7A66C8, null, 0f),
    PMark("M8 112c2-24 14-32 32-32s31 8 33 32z", 0xFFE59A5C, null, 0f),
    PMark("M34 70h12v13q-6 5-12 0z", 0xFFD9A077, null, 0f),
    PMark("M25 60a15 15 0 1 0 30 0a15 15 0 1 0 -30 0Z", 0xFFE8B48C, null, 0f),
    PMark("M25 60c-2-22 32-22 30-1-6-2-9-6-11-9-4 5-11 8-19 10z", 0xFF33232B, null, 0f),
    PMark("M33 61q2.500-2 5 0M43 61q2.500-2 5 0M38 69q3-2 6 0", null, 0xFF33232B, 1.5f),
    PMark("M60 104C64 92 58 82 50 76", null, 0xFFE8B48C, 7f),
    PMark("M238 48q-7 12 0 24M229 42q-11 18 0 36", null, 0xFF2F9D5A, 2f),
    PMark("M242 58a40 40 0 1 0 80 0a40 40 0 1 0 -80 0Z", 0xBFFFFFFF, null, 0f),
    PMark("M250 112c2-22 14-29 32-29s30 7 32 29z", 0xFFFFF8E8, 0xFFE6D3A8, 1f),
    PMark("M268 85c4 14 10 22 18 27M296 85l-8 27", null, 0xFFD9862A, 5f),
    PMark("M276 72h12v13q-6 5-12 0z", 0xFFC98F66, null, 0f),
    PMark("M266 60a16 16 0 1 0 32 0a16 16 0 1 0 -32 0Z", 0xFFDDA57C, null, 0f),
    PMark("M266 58c0-19 32-19 32 0-5-8-27-8-32 0z", 0xFF3A2A2A, null, 0f),
    PMark("M281 42c-4-8 6-12 7-5", null, 0xFF3A2A2A, 4f),
    PMark("M277 50v5q5 3 10 0v-5", null, 0xFFF6C24A, 1.8f),
    PMark("M282 49v7", null, 0xFFC83A2A, 2f),
    PMark("M273 61q3 2.500 6 0M285 61q3 2.500 6 0M276 68q6 5 12 0", null, 0xFF33232B, 1.5f),
    PMark("M287 78a13 13 0 1 0 26 0a13 13 0 1 0 -26 0Z", 0xFF1F7A48, null, 0f),
    PMark("M296.400 73.600h3.100l1.600 3.900-2 1.200a8.600 8.600 0 0 0 3.900 3.900l1.200-2 3.900 1.600v3.100a1.600 1.600 0 0 1-1.600 1.600A12.500 12.500 0 0 1 294.800 75.200a1.600 1.600 0 0 1 1.600-1.600z", null, 0xFFFFFFFF, 1.6f),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AskPanditji(lang: String) {
    val ctx = LocalContext.current
    var wanted by remember { mutableStateOf("ask" in SoonPrefs.wanted(ctx)) }
    val shape = RoundedCornerShape(24.dp)
    Column {
        SectionHead(HsTx.ask.pick(lang))
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp).fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Color(0xFFEFE6D8), shape)) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(332f / 112f).background(Brush.horizontalGradient(listOf(Color(0xFFECE7FA), Color(0xFFF6EEF1), Color(0xFFE4F3E9))))) {
                val k = size.width / 332f
                scale(k, k, Offset.Zero) { SCENE.forEach { draw(it) } }
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(HsTx.mind.pick(lang), fontFamily = TiroFamily, fontSize = 19.sp, lineHeight = 26.sp, color = Color(0xFF2E2658), modifier = Modifier.weight(1f))
                    Text(HsTx.free.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E6B3E), modifier = Modifier.clip(CircleShape).background(Color(0xFFE3F1E6)).padding(horizontal = 9.dp, vertical = 3.dp))
                }
                Text(HsTx.body.pick(lang), fontSize = 14.sp, lineHeight = 20.sp, color = HC.ink2)
                Text(HsTx.such.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = HC.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HsTx.qs.forEach { q -> Text(q.pick(lang), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A3A7A), modifier = Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)).background(Color(0xFFF1ECFF)).padding(horizontal = 12.dp, vertical = 9.dp)) }
                }
                // it takes no message yet, because nothing on the server would receive it
                NotifyButton(wanted, lang) { wanted = "ask" in SoonPrefs.toggle(ctx, "ask") }
            }
        }
    }
}

/** A wide "tell me when it opens" button; the wish is kept on the phone. */
@Composable
internal fun NotifyButton(on: Boolean, lang: String, onTap: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(16.dp)).background(if (on) Color(0xFFE3F1E6) else Color(0xFF1F7A48)).clickable(role = Role.Switch, onClick = onTap)
            .semantics { toggleableState = if (on) ToggleableState.On else ToggleableState.Off }.padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(if (on) "✓ " + HsTx.told.pick(lang) else "🔔 " + HsTx.whenOpen.pick(lang), fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, color = if (on) Color(0xFF1E6B3E) else Color.White, textAlign = TextAlign.Center) }
}

private class Soon(val id: String, @param:DrawableRes val pic: Int, val tint: Color, val accent: Color, val text: Color, val title: Localized, val line: Localized)

private val SOON_KIT = Soon("kit", R.drawable.soon_kit, Color(0xFFFCE7CB), Color(0xFFA34A0E), Color(0xFF5A2A0A), L("अपन किट मँगाउ", "अपनी किट मँगाएँ", "Order your kit"), L("पूजाक सभ सामग्री, एक डिब्बामे", "पूजा की सारी सामग्री, एक डिब्बे में", "Everything for your puja, in one box"))
private val SOON_AUDIO = Soon("audio", R.drawable.soon_audio, Color(0xFFE9E3F8), Color(0xFF5B47A0), Color(0xFF33246E), L("ऑडियो पाठ", "ऑडियो पाठ", "Audio paath"), L("किताब सुनू, पंडित जीक स्वरमे", "किताब सुनें, पंडित जी की आवाज़ में", "Listen to the books in a Panditji’s voice"))
private val SOON_BHOJ = Soon("bhoj", R.drawable.soon_bhoj, Color(0xFFE6F1D8), Color(0xFF4A7530), Color(0xFF2B481A), L("ब्राह्मण भोज", "ब्राह्मण भोज", "Brahman Bhoj"), L("श्राद्ध, बरखी, शुभ अवसरपर", "श्राद्ध, बरसी, शुभ अवसर पर", "For shraddh, barsi, good occasions"))

@Composable
internal fun ComingSoon(lang: String) {
    val ctx = LocalContext.current
    var wanted by remember { mutableStateOf(SoonPrefs.wanted(ctx)) }
    val toggle: (String) -> Unit = { wanted = SoonPrefs.toggle(ctx, it) }
    val list = listOf(SOON_AUDIO, SOON_BHOJ, SOON_KIT)
    val state = rememberLazyListState()
    Column {
        SectionHead(HsTx.soon.pick(lang))
        LazyRow(state = state, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), flingBehavior = rememberSnapFlingBehavior(state)) {
            items(list, key = { it.id }) { s -> SoonCard(s, s.id in wanted, lang, Modifier.width(158.dp), toggle) }
        }
        val at by remember { derivedStateOf { if (!state.canScrollForward) list.lastIndex else state.firstVisibleItemIndex } }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(list.size) { val on = it == at; Box(Modifier.height(6.dp).width(if (on) 20.dp else 6.dp).clip(CircleShape).background(if (on) HC.gold else Color(0xFFE2D8C6))) }
        }
    }
}

@Composable
private fun SoonCard(s: Soon, on: Boolean, lang: String, modifier: Modifier, onNotify: (String) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.clip(shape).background(s.tint).border(1.dp, s.accent.copy(alpha = .28f), shape)) {
        Box(Modifier.fillMaxWidth().height(122.dp)) {
            Image(painterResource(s.pic), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp).background(Brush.verticalGradient(listOf(s.tint.copy(alpha = 0f), s.tint))))
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)) {
            Text(s.title.pick(lang), fontFamily = TiroFamily, fontSize = 16.5.sp, lineHeight = 22.sp, color = s.text)
            Text(s.line.pick(lang), fontSize = 12.sp, lineHeight = 17.sp, color = s.text, minLines = 2)
            Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable { onNotify(s.id) }.semantics { toggleableState = if (on) ToggleableState.On else ToggleableState.Off }, contentAlignment = Alignment.CenterStart) {
                Text(
                    (if (on) "✓ " + HsTx.told.pick(lang) else "🔔 " + HsTx.notify.pick(lang)), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = if (on) s.text else Color.White,
                    modifier = Modifier.clip(CircleShape).background(if (on) Color.White else s.accent).padding(horizontal = 13.dp, vertical = 7.dp),
                )
            }
        }
    }
}
