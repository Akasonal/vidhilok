package com.vidhilok.feature.home

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ───────────────────────── a verse as a picture ─────────────────────────

private class CardLook(val glow: Color, val top: Color, val foot: Color, val ink: Color, val name: Localized)

private val CARDS = listOf(
    CardLook(Color(0xFFB5462A), Color(0xFF5A1E12), Color(0xFF2A0F0A), Color(0xFFFCE7B2), THEMES[1].name),
    CardLook(Color(0xFF2C3A7A), Color(0xFF0B0F26), Color(0xFF141B44), Color(0xFFF3EAD8), THEMES[2].name),
    CardLook(Color(0xFF2D6146), Color(0xFF0C1A12), Color(0xFF143024), Color(0xFFF1EAD0), THEMES[3].name),
    CardLook(Color(0xFFFFFDF6), Color(0xFFFBF1DC), Color(0xFFEFDDB8), Color(0xFF3A1A10), THEMES[4].name),
)

private object VsTx {
    val head = Localized("चित्र बना कऽ पठाउ", "चित्र बनाकर भेजें", "Share as an image")
    val send = Localized("✆ WhatsApp पर पठाउ", "✆ WhatsApp पर भेजें", "✆ Send on WhatsApp")
    val save = Localized("⬇ राखू", "⬇ सहेजें", "⬇ Save")
    val saved = Localized("फोटोमे राखल गेल", "फ़ोटो में सहेजा गया", "Saved to Photos")
    val notSaved = Localized("एतय राखल नहि जा सकल; WhatsApp पर पठाउ", "यहाँ सहेजा नहीं जा सका; WhatsApp पर भेजें", "Could not save here; send it on WhatsApp")
    fun from(name: String?, lang: String) = when {
        name.isNullOrBlank() -> "Vidhilok"
        lang == "en" -> "From $name · Vidhilok"
        lang == "mai" -> "$name क दिससँ · Vidhilok"
        else -> "$name की ओर से · Vidhilok"
    }
}

@Composable
internal fun VerseShare(book: Book, row: Row_.V, part: String?, sender: String?, lang: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var style by rememberSaveable { mutableIntStateOf(0) }
    val k = CARDS[style]
    Column(Modifier.fillMaxSize().background(Color(0xFF120C08)).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)) {
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClose).semantics { contentDescription = "Close" }, contentAlignment = Alignment.Center) { Text("✕", fontSize = 18.sp, color = Color(0xFFFBEBD0)) }
            Text(VsTx.head.pick(lang), fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFBEBD0))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp)) {
            // The square corners go into the picture; the round ones are only for the screen.
            Box(Modifier.clip(RoundedCornerShape(22.dp))) {
                Column(
                    Modifier.recordInto(layer).fillMaxWidth().heightIn(min = 390.dp).background(Brush.verticalGradient(listOf(k.top, k.foot))).drawBehind {
                        drawRect(Brush.radialGradient(listOf(k.glow, k.glow.copy(alpha = 0f)), Offset(size.width / 2, size.height * .38f), size.width * .75f))
                        aripan(k.ink.copy(alpha = .12f), 300.dp.toPx())
                    }.padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val text = row.verse.text.trim()
                    Text(listOfNotNull(book.title.pick(lang), part).joinToString(" · "), fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = k.ink.copy(alpha = .8f), textAlign = TextAlign.Center)
                    val size = if (text.length > 420) 15f else if (text.length > 200) 18f else 21f
                    Text(text, fontFamily = TiroFamily, fontSize = size.sp, lineHeight = (size * 1.7f).sp, color = k.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 14.dp))
                    row.verse.meaning?.let { Text(it.pick(lang), fontSize = 13.sp, lineHeight = 20.sp, color = k.ink.copy(alpha = .88f), textAlign = TextAlign.Center, maxLines = 12, overflow = TextOverflow.Ellipsis) }
                    Text(VsTx.from(sender, lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = k.ink.copy(alpha = .75f), modifier = Modifier.padding(top = 18.dp))
                }
            }
            Row(Modifier.padding(top = 14.dp).align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CARDS.forEachIndexed { i, c ->
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(c.glow, c.foot))).border(if (i == style) 2.5.dp else 1.dp, if (i == style) Color(0xFFF2B45C) else Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                            .clickable { style = i }.semantics { contentDescription = c.name.pick(lang) },
                    )
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareButton(VsTx.send.pick(lang), Color(0xFF1E8E4A), Modifier.weight(1.5f)) { scope.launch { sendPicture(ctx, layer.toImageBitmap(), book.title.pick(lang), whatsapp = true) } }
            ShareButton(VsTx.save.pick(lang), Color(0x22FFFFFF), Modifier.weight(1f)) {
                scope.launch { Toast.makeText(ctx, (if (savePicture(ctx, layer.toImageBitmap())) VsTx.saved else VsTx.notSaved).pick(lang), Toast.LENGTH_SHORT).show() }
            }
        }
    }
}

@Composable
private fun ShareButton(text: String, bg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
}

private fun DrawScope.aripan(color: Color, side: Float) {
    val s = side / 360f
    val c = Offset(size.width / 2, size.height / 2)
    fun at(r: Float, a: Float) = Offset(c.x + r * s * cos(a), c.y + r * s * sin(a))
    val stroke = Stroke(2 * s)
    for (i in 0 until 8) {
        val a = (i * PI / 4 - PI / 2).toFloat()
        val b = at(38f, a); val l = at(80f, a - .36f); val r = at(80f, a + .36f); val tip = at(104f, a)
        drawPath(Path().apply { moveTo(b.x, b.y); quadraticTo(l.x, l.y, tip.x, tip.y); quadraticTo(r.x, r.y, b.x, b.y) }, color, style = stroke)
    }
    for (r in listOf(30f, 116f, 132f)) drawCircle(color, r * s, c, style = stroke)
}

// ───────────────────────── the pothi opens ─────────────────────────

internal object PothiOpening {
    /** Books already opened while the app is running: the pothi unwraps once, not at every visit. */
    val seen = mutableSetOf<String>()
    fun wanted(ctx: Context, bookId: String) = bookId !in seen && !stillPhone(ctx)
}

/** The red cloth slides off, the cover turns, and the first words rise. A tap skips it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PothiOpening(book: Book, lang: String, onDone: () -> Unit) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        PothiOpening.seen += book.id
        time.animateTo(4400f, tween(4400, easing = LinearEasing))
        onDone()
    }
    val first = remember(book.id) {
        if (book.id == DURGA) "या देवी सर्वभूतेषु शक्तिरूपेण संस्थिता।\nनमस्तस्यै नमस्तस्यै नमस्तस्यै नमो नमः॥"
        else book.chapters.firstOrNull { it.verses.any { v -> v.kind != "prose" } }?.verses?.first { it.kind != "prose" }?.text?.trim() ?: book.title.pick(lang)
    }
    val turn = remember { CubicBezierEasing(.6f, 0f, .3f, 1f) }
    fun part(from: Float, length: Float) = ((time.value - from) / length).coerceIn(0f, 1f)
    val d = lookOf(book.id).deity
    Box(
        Modifier.fillMaxSize().background(Color(0xFF140A06)).drawBehind { drawRect(Brush.radialGradient(listOf(Color(0xFF7A2A18), Color(0x007A2A18)), Offset(size.width / 2, size.height * .4f), size.width * .9f)) }
            .clickable(interactionSource = null, indication = null, onClick = onDone),
        contentAlignment = Alignment.Center,
    ) {
        val leaf = RoundedCornerShape(topStart = 6.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 6.dp)
        Box(Modifier.size(244.dp, 318.dp)) {
            Column(
                Modifier.fillMaxSize().shadow(20.dp, leaf).clip(leaf).background(Color(0xFF221A14)).border(1.dp, Color(0xFF3A2D22), leaf).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text("॥ ${book.title.pick(lang)} ॥", fontFamily = TiroFamily, fontSize = 13.sp, color = Color(0xFFF0A36B), textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { alpha = part(2200f, 500f) })
                Spacer(Modifier.height(12.dp))
                var i = 0
                first.lines().take(4).forEach { line ->
                    FlowRow(horizontalArrangement = Arrangement.Center) {
                        line.split(' ').filter { it.isNotBlank() }.take(14).forEach { w ->
                            val n = i++
                            Text(w, fontFamily = TiroFamily, fontSize = 15.sp, lineHeight = 27.sp, color = Color(0xFFF1E3CC), modifier = Modifier.padding(horizontal = 2.dp).graphicsLayer { val q = part(2450f + n * 90f, 420f); alpha = q; translationY = (1 - q) * 12.dp.toPx() })
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val q = turn.transform(part(1200f, 1050f))
                    transformOrigin = TransformOrigin(0f, .5f); cameraDistance = 14f; rotationY = -150f * q; alpha = 1f - ((q - .6f) / .4f).coerceIn(0f, 1f)
                }.clip(leaf).background(Brush.linearGradient(listOf(d.c2, d.c3))).padding(7.dp).border(1.dp, Color(0x99F4D58A), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.TopCenter,
            ) { Text(book.title.pick(lang), fontFamily = TiroFamily, fontSize = 25.sp, lineHeight = 34.sp, color = Color(0xFFFCE7B2), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 44.dp, start = 16.dp, end = 16.dp)) }
            Box(
                Modifier.offset(x = (-14).dp, y = 158.dp).graphicsLayer { val q = part(400f, 800f).let { it * it }; translationX = size.width * 1.2f * q; rotationZ = 8f * q; alpha = 1f - q }
                    .width(272.dp).height(48.dp).background(Brush.verticalGradient(listOf(Color(0xFFB3261E), Color(0xFF7A1410)))),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFD9A845))) }
        }
    }
}
