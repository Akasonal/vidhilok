package com.vidhilok.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.Vidhilok
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

private val Night = Color(0xFF0F1E4A)
val Saffron = Color(0xFFF07B2B)
val SaffronDeep = Color(0xFFD25E17)

/** The god of the day: Monday = 0 … Sunday = 6, from the day's first book. */
private fun deityOfDay(day: Int) = lookOf(DAY_BOOKS[day].first()).deity

/**
 * Home's top stage (design v6): the seven days as book covers to swipe, today's in the middle and
 * the neighbours peeking in on both sides. The sky glows in the colour of the chosen day's god.
 * The first time, the covers nudge once and a hint says they can be swiped ([hintSeen]).
 */
@Composable
fun TodayStage(books: List<BookSummary>, onOpen: (String) -> Unit, hintSeen: Boolean, onHintSeen: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    val today = LocalDate.now().dayOfWeek.value - 1
    val pager = rememberPagerState(initialPage = today) { 7 }
    val scope = rememberCoroutineScope()
    val byId = books.associateBy { it.id }
    val sel = pager.currentPage
    val glow by animateColorAsState(deityOfDay(sel).glow.copy(alpha = 0.45f), tween(400), label = "glow")
    var hint by remember { mutableStateOf(!hintSeen) }

    LaunchedEffect(Unit) {
        if (!hintSeen) {
            delay(700)
            pager.animateScrollToPage(today, pageOffsetFraction = 0.3f, animationSpec = tween(450))
            pager.animateScrollToPage(today, animationSpec = tween(450))
            delay(2600)
            hint = false
            onHintSeen()
        }
    }
    LaunchedEffect(sel) { if (sel != today && hint) { hint = false; onHintSeen() } }

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(Night, Color(0xFF1D4699), Color(0xFF1677A8), Color(0xFF0E97A3))))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(size.width / 2, size.height * 0.33f), radius = size.width * 0.55f))
                // A few stars and the river at the foot.
                listOf(0.12f to 0.05f, 0.30f to 0.09f, 0.74f to 0.04f, 0.90f to 0.10f, 0.55f to 0.02f).forEach { (x, y) ->
                    drawCircle(Color.White.copy(alpha = 0.6f), 1.3.dp.toPx(), Offset(size.width * x, size.height * y))
                }
                fun wave(top: Float, amp: Float, color: Color) {
                    val w = size.width
                    val path = Path().apply {
                        moveTo(0f, top)
                        val seg = w / 3
                        for (i in 0 until 3) {
                            val x0 = i * seg
                            quadraticTo(x0 + seg / 4, top - amp, x0 + seg / 2, top)
                            quadraticTo(x0 + seg * 3 / 4, top + amp, x0 + seg, top)
                        }
                        lineTo(w, size.height); lineTo(0f, size.height); close()
                    }
                    drawPath(path, color)
                }
                wave(size.height - 64.dp.toPx(), 10.dp.toPx(), Color(0xFF62D5D6).copy(alpha = 0.2f))
                wave(size.height - 40.dp.toPx(), 7.dp.toPx(), Color.White.copy(alpha = 0.1f))
                wave(size.height - 20.dp.toPx(), 5.dp.toPx(), Color.White.copy(alpha = 0.08f))
            },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Tx.dailyPaath.pick(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.88f), modifier = Modifier.weight(1f))
                Text(todayText(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                val cover = 128.dp
                HorizontalPager(
                    state = pager,
                    pageSize = PageSize.Fixed(cover),
                    contentPadding = PaddingValues(horizontal = (maxWidth - cover) / 2),
                    modifier = Modifier.fillMaxWidth().height(212.dp),
                ) { page ->
                    val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                    val ad = abs(d)
                    val first = DAY_BOOKS[page].first()
                    Column(
                        Modifier
                            .zIndex(10f - ad)
                            .graphicsLayer {
                                translationX = -d * 26.dp.toPx()
                                val s = max(0.62f, 1f - ad * 0.2f)
                                scaleX = s; scaleY = s
                                rotationY = -d * 10f
                                cameraDistance = 12f * density
                                alpha = max(0.35f, 1f - ad * 0.3f)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.padding(top = 8.dp)) {
                            BookCover(
                                first,
                                Modifier
                                    .size(cover, 172.dp)
                                    .clickable { if (page == pager.currentPage) onOpen(first) else scope.launch { pager.animateScrollToPage(page) } },
                                elevation = if (ad < 0.5f) 16.dp else 6.dp,
                            )
                            if (page == today) {
                                Text(
                                    Tx.today.pick(lang),
                                    fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                                    modifier = Modifier.align(Alignment.TopCenter).offset(y = (-8).dp)
                                        .clip(CircleShape).background(Saffron).padding(horizontal = 9.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            Tx.daysFull[page].pick(lang),
                            fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = if (ad < 0.5f) 1f else 0f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                val hintAlpha by animateFloatAsState(if (hint) 1f else 0f, tween(300), label = "hint")
                if (hintAlpha > 0f) {
                    Text(
                        "‹  " + Tx.swipeHint.pick(lang) + "  ›",
                        fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.align(Alignment.Center).alpha(hintAlpha)
                            .clip(CircleShape).background(Color(0xFF0C1433).copy(alpha = 0.85f)).padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                (0 until 7).forEach { j ->
                    Box(
                        Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (j == sel) 18.dp else 6.dp)
                            .clip(CircleShape).background(Color.White.copy(alpha = if (j == sel) 1f else 0.3f))
                            .clickable { scope.launch { pager.animateScrollToPage(j) } },
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text((if (sel == today) Tx.todayPaath else Tx.dayPaath).pick(lang), fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                Text(Tx.gods[sel].pick(lang), fontFamily = TiroFamily, fontSize = 27.sp, color = Color.White, textAlign = TextAlign.Center)
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DAY_BOOKS[sel].mapNotNull { byId[it] }.forEach { b -> PlayPill(b.title.pick(lang), lookOf(b.id).deity.c2) { onOpen(b.id) } }
            }
        }
    }
}

/** White pill with a coloured ▶ dot: open a paath. */
@Composable
fun PlayPill(text: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .shadow(8.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(start = 7.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text("▶", fontSize = 9.sp, color = Color.White)
        }
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Night)
    }
}

/** Round saffron ▶ button. */
@Composable
fun PlayButton(onClick: () -> Unit, size: Int = 40) {
    Box(
        Modifier
            .size(size.dp)
            .shadow(8.dp, CircleShape, spotColor = SaffronDeep)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFFF9447), Color(0xFFE2601B))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("▶", fontSize = (size * 0.32f).sp, color = Color.White) }
}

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
        modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(22.dp), spotColor = Night.copy(alpha = 0.3f)).clip(RoundedCornerShape(22.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        color = p.paper,
    ) {
        Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book.id, Modifier.size(46.dp, 62.dp), elevation = 4.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.resume.pick(lang), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
                Text(
                    book.title.pick(lang) + (spot?.let { " · " + it.first } ?: ""),
                    style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1,
                )
                if (spot != null) {
                    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(p.akash.tint)) {
                        Box(
                            Modifier.fillMaxWidth(max(0.04f, spot.second)).height(5.dp).clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0E97A3), Color(0xFF2F7FD0)))),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            PlayButton(onOpen)
        }
    }
}

/** A sideways shelf of covers. */
@Composable
fun BookShelf(books: List<BookSummary>, lastChapterOf: (String) -> Int, onOpen: (String) -> Unit) {
    val lang = appLanguage()
    val p = Vidhilok.palette
    LazyRow(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(books, key = { it.id }) { b ->
            Column(Modifier.width(92.dp).clickable { onOpen(b.id) }) {
                BookCover(b.id, Modifier.size(92.dp, 124.dp), progress = readingSpot(b.id, lastChapterOf(b.id), lang)?.second, elevation = 8.dp)
                Spacer(Modifier.height(8.dp))
                Text(b.title.pick(lang), style = MaterialTheme.typography.labelLarge, color = p.ink, maxLines = 1)
                Text(bookMeta(b, lang), style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
            }
        }
    }
}

/** Section title with an optional link on the right. */
@Composable
fun SectionRow(title: String, link: String? = null, onLink: () -> Unit = {}) {
    val p = Vidhilok.palette
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.ink, modifier = Modifier.weight(1f))
        if (link != null) Text(link, style = MaterialTheme.typography.labelLarge, color = p.akash.deep, modifier = Modifier.clip(CircleShape).clickable(onClick = onLink).padding(4.dp))
    }
}

/** The main service: book a Panditji at home. */
@Composable
fun MainServiceCard(title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val lang = appLanguage()
    Box(
        modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(24.dp), spotColor = SaffronDeep)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFE8641C), Color(0xFFF39A3C))))
            .clickable(onClick = onClick),
    ) {
        EmblemIcon(Emblem.KALASH, Color.White.copy(alpha = 0.85f), Modifier.size(124.dp).align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 0.dp), strokeWidth = 1.6f)
        Column(Modifier.padding(16.dp).fillMaxWidth(0.68f)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(line, fontSize = 12.5.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.95f), modifier = Modifier.padding(top = 2.dp))
            Text(
                Tx.choosePuja.pick(lang),
                fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = SaffronDeep,
                modifier = Modifier.padding(top = 12.dp).clip(CircleShape).background(Color.White).padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

/** A smaller service card: icon, title, one line, an optional badge. */
@Composable
fun SmallServiceCard(title: String, line: String, emblem: Emblem, tint: Color, deep: Color, badge: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = Vidhilok.palette
    Surface(
        modifier.shadow(6.dp, RoundedCornerShape(22.dp), spotColor = Night.copy(alpha = 0.2f)).clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = p.paper,
    ) {
        Box(Modifier.padding(13.dp)) {
            Column {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(tint), contentAlignment = Alignment.Center) {
                    EmblemIcon(emblem, deep, Modifier.size(26.dp), strokeWidth = 2.6f)
                }
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.padding(top = 10.dp), maxLines = 1)
                Text(line, style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 2)
            }
            if (badge != null) {
                Text(
                    badge, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = deep,
                    modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(tint).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
