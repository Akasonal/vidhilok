package com.vidhilok.feature.home

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.vidhilok.core.designsystem.TiroFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/*
 * "Send to family": a neat card, or the whole graphic exactly as it is on screen;
 * for a muhurat also how much: just this date, this month, or all months. The picture is made on
 * the phone and sent on WhatsApp (or any app, if WhatsApp is not there), or saved to the gallery.
 */

private val PInk = Color(0xFF141C38)
private val PInk2 = Color(0xFF454E6A)

internal sealed interface ShareReq {
    data class Day(val x: PDay, val full: Boolean) : ShareReq
}

/** Records what a composable draws into [layer] (to send it as a picture later) and draws it. */
internal fun Modifier.recordInto(layer: GraphicsLayer) = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

private object ShTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val title = L("परिवारकेँ पठाउ", "परिवार को भेजें", "Send to family")
    val card = L("सुन्दर कार्ड", "सुंदर कार्ड", "Neat card")
    val full = L("पूरा चित्र, जेना देखाइत अछि", "पूरा चित्र, जैसा दिख रहा", "Whole graphic, as on screen")
    val save = L("चित्र सहेजू", "चित्र सहेजें", "Save picture")
    val wa = L("WhatsApp पर पठाउ", "WhatsApp पर भेजें", "Send on WhatsApp")
    val saved = L("चित्र सहेजल गेल", "चित्र सहेज लिया", "Picture saved")
    val brand = L("विधिलोक पंचांग", "विधिलोक पंचांग", "VIDHILOK PANCHANG")
    val from = L("विधिलोक पंचांगसँ", "विधिलोक पंचांग से", "from Vidhilok Panchang")
    val todays = L("आइक पंचांग", "आज का पंचांग", "TODAY'S PANCHANG")
    val daysP = L("दिनक पंचांग", "दिन का पंचांग", "THE DAY'S PANCHANG")
    fun since(t: String, c: String, lang: String) = when (lang) { "en" -> "$t from $c"; "mai" -> "$t $c सँ"; else -> "$t $c से" }
}

private fun fullDate(d: LocalDate, x: PDay?, lang: String) = "${x?.weekday?.pick(lang) ?: ""}, ${dateLabel(d, if (lang == "en") "enFull" else lang, true)}".trimStart(',', ' ')

/** The neat card's words: a small line on top, the big name, and the lines under it. */
private data class Post(val small: String, val big: String, val lines: List<String>)

private fun postOf(r: ShareReq, p: Panchang, lang: String): Post = when (r) {
    is ShareReq.Day -> {
        val x = r.x
        val next = p.day(x.date.plusDays(1))
        val change = x.tithiEndAbs?.takeIf { it in 0 until 1440 }
        val lines = mutableListOf(fullDate(x.date, x, lang))
        val big = x.events.filter { it.major }.map { it.t.pick(lang).short() }
        val head = buildString {
            if (big.isNotEmpty()) append("★ " + big.joinToString(" · "))
            if (change != null && next != null) { if (isNotEmpty()) append(" · "); append(ShTx.since(next.tithi.pick(lang), clockText(change, lang), lang)) }
        }
        if (head.isNotEmpty()) lines += head
        x.cautions().forEach { c -> lines += "⚠ ${c.e.n?.pick(lang)?.short().orEmpty()} ${cautionText(c.e, lang)}" }
        lines += "☀ ${clockText(x.sunrise, lang)} · ${PTx.sunset.pick(lang)} ${clockText(x.sunset, lang)}"
        Post(
            if (x.date == LocalDate.now()) ShTx.todays.pick(lang) else ShTx.daysP.pick(lang),
            if (change != null && next != null) "${x.tithi.pick(lang)} → ${next.tithi.pick(lang)}" else x.tithi.pick(lang),
            lines,
        )
    }
}

@Composable
internal fun ShareSheet(
    req: ShareReq?, lang: String, p: Panchang, sourceOf: (ShareReq) -> GraphicsLayer?,
    onClose: () -> Unit, onToast: (String) -> Unit,
    /** Offer the whole graphic as well as the neat card; off where there is no graphic on screen. */
    wholeGraphic: Boolean = true,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var last by remember { mutableStateOf(req) }
    if (req != null) last = req
    val r = last
    var mode by remember(req) { mutableStateOf(if ((req as? ShareReq.Day)?.full == true) "full" else "card") }
    var shot by remember(req) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(req, mode) {
        if (req != null && mode == "full" && shot == null) {
            // the graphic may not be drawn yet when the sheet opens with the page
            var tries = 0
            while ((sourceOf(req)?.size?.width ?: 0) == 0 && tries++ < 30) kotlinx.coroutines.delay(100)
            shot = runCatching { sourceOf(req)?.toImageBitmap() }.getOrNull()
        }
    }
    val postLayer = rememberGraphicsLayer()

    AnimatedVisibility(req != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0x6614123A)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(req != null, enter = slideInVertically(tween(450)) { it }, exit = slideOutVertically(tween(300)) { it }) {
            if (r == null) return@AnimatedVisibility
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(.96f).wrapContentHeight(Alignment.Bottom)
                    .shadow(20.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color.White)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFFD7DDE8)))
                Spacer(Modifier.height(8.dp))
                Text("📷 " + ShTx.title.pick(lang), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = PInk)
                Spacer(Modifier.height(8.dp))
                // neat card, or the whole graphic
                if (wholeGraphic) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F3F8)).padding(3.dp)) {
                    for ((k, t) in listOf("card" to "🖼 " + ShTx.card.pick(lang), "full" to "📱 " + ShTx.full.pick(lang))) {
                        Text(
                            t, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = if (mode == k) PInk else PInk2, textAlign = TextAlign.Center, maxLines = 1,
                            modifier = Modifier.weight(1f).then(if (mode == k) Modifier.shadow(2.dp, RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                                .background(if (mode == k) Color.White else Color.Transparent).clickable { mode = k }.padding(vertical = 6.dp, horizontal = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // the picture that will be sent
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).graphicsLayer { rotationZ = -1.5f }, contentAlignment = Alignment.Center) {
                    Box(Modifier.recordInto(postLayer)) {
                        PostCard(
                            if (mode == "full") null else postOf(r, p, lang), lang,
                            shot = if (mode == "full") shot else null,
                            caption = if (mode == "full") "${ShTx.brand.pick(lang)} · ${dateLabel(dateOf(r), if (lang == "en") "enFull" else lang, true)}" else null,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "⬇ " + ShTx.save.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = PInk, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF4F6FA)).clickable {
                            scope.launch {
                                val bmp = runCatching { postLayer.toImageBitmap() }.getOrNull() ?: return@launch
                                val ok = withContext(Dispatchers.IO) { savePicture(ctx, bmp) }
                                if (ok) onToast(ShTx.saved.pick(lang)) else sendPicture(ctx, bmp, textOf(r, p, lang), whatsapp = false)
                            }
                        }.padding(10.dp),
                    )
                    Text(
                        ShTx.wa.pick(lang), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF25A35A)).clickable {
                            scope.launch {
                                val bmp = runCatching { postLayer.toImageBitmap() }.getOrNull() ?: return@launch
                                sendPicture(ctx, bmp, textOf(r, p, lang), whatsapp = true)
                                onClose()
                            }
                        }.padding(10.dp),
                    )
                }
            }
        }
    }
}

private fun dateOf(r: ShareReq) = when (r) { is ShareReq.Day -> r.x.date }

private fun textOf(r: ShareReq, p: Panchang, lang: String): String {
    val post = postOf(r, p, lang)
    return (listOf(post.big) + post.lines.take(4) + PTx.src.pick(lang)).joinToString("\n")
}

/** The card in the Mithila manner: a red-and-pink striped edge around a cream panel. */
@Composable
private fun PostCard(post: Post?, lang: String, shot: ImageBitmap?, caption: String?) {
    val density = LocalDensity.current
    Box(
        Modifier.widthIn(max = 330.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
            .drawBehind {
                drawRect(Color(0xFFF6A291))
                val s = 6.dp.toPx() / 2
                var x = -size.height
                while (x < size.width) { drawLine(Color(0xFFC8321A), Offset(x, size.height), Offset(x + size.height, 0f), s * 1.0f); x += s * 2 }
            }
            .padding(6.dp),
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFF8EA)).border(1.5.dp, Color(0xFF8A2E0C), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (post != null) {
                Text(post.small, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8A2E0C), letterSpacing = .4.sp, textAlign = TextAlign.Center)
                Text(post.big, fontFamily = TiroFamily, fontSize = 24.sp, lineHeight = 29.sp, color = Color(0xFF5C150F), textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 2.dp))
                Column(horizontalAlignment = if (post.lines.size > 3) Alignment.Start else Alignment.CenterHorizontally) {
                    post.lines.forEach { Text(it, fontSize = 11.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF454E6A), textAlign = if (post.lines.size > 3) TextAlign.Start else TextAlign.Center) }
                }
            } else {
                if (caption != null) Text(caption, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF8A2E0C), letterSpacing = .4.sp)
                if (shot != null) {
                    val w = shot.width.toFloat(); val h = shot.height.toFloat()
                    val k = minOf(with(density) { 270.dp.toPx() } / w, with(density) { 330.dp.toPx() } / h)
                    Image(
                        shot, null, contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp).size(with(density) { (w * k).toDp() }, with(density) { (h * k).toDp() })
                            .shadow(4.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)),
                    )
                } else Box(Modifier.size(270.dp, 200.dp))
            }
            Text("🪔 " + ShTx.from.pick(lang), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB0632E), modifier = Modifier.padding(top = 6.dp))
        }
    }
}

private fun pngFile(ctx: Context, bmp: ImageBitmap): File {
    val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
    val f = File(dir, "vidhilok-panchang.png")
    f.outputStream().use { bmp.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    return f
}

/** Sends the picture on WhatsApp when it is there ([whatsapp]); otherwise through any app the person picks. */
internal suspend fun sendPicture(ctx: Context, bmp: ImageBitmap, text: String, whatsapp: Boolean) {
    val f = withContext(Dispatchers.IO) { pngFile(ctx, bmp) }
    val uri = runCatching { FileProvider.getUriForFile(ctx, ctx.packageName + ".share", f) }.getOrNull() ?: return
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (whatsapp) {
        try { ctx.startActivity(Intent(send).setPackage("com.whatsapp").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: ActivityNotFoundException) {}
    }
    runCatching { ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Saves the picture to Pictures/Vidhilok. Below Android 10 this needs a permission the app does not ask for, so it says no. */
internal fun savePicture(ctx: Context, bmp: ImageBitmap): Boolean {
    if (Build.VERSION.SDK_INT < 29) return false
    return runCatching {
        val v = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "vidhilok-panchang-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Vidhilok")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.use { bmp.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) } != null
    }.getOrDefault(false)
}
