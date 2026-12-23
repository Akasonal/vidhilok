package com.vidhilok.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

private val Night = Color(0xFF0F1E4A)
private val Gold = Color(0xFFE8C46A)
private val Leaf = Color(0xFF3E9A5A)
val Saffron = Color(0xFFF07B2B)
val SaffronDeep = Color(0xFFD25E17)

/** The first book of each day (Monday = 0) gives the day its god, colours and emblem. */
private fun dayBook(day: Int) = DAY_BOOKS[day].first()

// ───────────────────────── continue reading ─────────────────────────

/** Where the reader stopped in a long book: a short line and how far through it is; null if not tracked. */
fun readingSpot(bookId: String, chapter: Int, lang: String): Pair<String, Float>? = when {
    bookId == DURGA && chapter in DURGA_ADHYAYS -> "${Tx.chapter.pick(lang)} ${num(chapter - DURGA_ADHYAYS.first + 1, lang)}" to (chapter - DURGA_ADHYAYS.first) / 13f
    bookId == SUNDARKAND && chapter in SUNDAR_DOHAS -> "${Tx.kinds.getValue("doha").pick(lang)} ${num(chapter - SUNDAR_DOHAS.first + 1, lang)}" to (chapter - SUNDAR_DOHAS.first) / 60f
    else -> null
}

/** "Continue": the last book opened, and where in it. */
@Composable
fun ResumeCard(book: BookSummary, chapter: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    val spot = readingSpot(book.id, chapter, lang)
    Surface(
        modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(18.dp), spotColor = Night.copy(alpha = 0.25f)).clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = p.paper,
    ) {
        Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            BookObject(book.id, 30.dp, 40.dp, elevation = 3.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.resume.pick(lang), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.muted)
                Text(book.title.pick(lang) + (spot?.let { " · " + it.first } ?: ""), style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1)
                if (spot != null) {
                    Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(p.akash.tint)) {
                        Box(
                            Modifier.fillMaxWidth(max(0.04f, spot.second)).height(4.dp).clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0E97A3), Color(0xFF2F7FD0)))),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            PageTurnIcon(Saffron)
        }
    }
}

// ───────────────────────── sections and services ─────────────────────────

/** Section title with an optional link on the right. */
@Composable
fun SectionRow(title: String, link: String? = null, onLink: () -> Unit = {}) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
        if (link != null) Text(link, style = MaterialTheme.typography.labelLarge, color = p.akash.deep, modifier = Modifier.clip(CircleShape).clickable(onClick = onLink).padding(4.dp))
    }
}
