package com.vidhilok.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Pill-shaped main button, Agni colour, 56 dp tall. Shows a spinner while busy. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, Vidhilok.palette.line),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = Vidhilok.palette.ink)
    }
}

/** A large tappable card for single choices (language, role). Easy to hit for elders. */
@Composable
fun ChoiceCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tattva: Tattva? = null,
) {
    val p = Vidhilok.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(MaterialTheme.shapes.large)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = MaterialTheme.shapes.large,
        color = if (selected) p.agni.tint else p.paper,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.agni.deep else p.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tattva != null) {
                TattvaBadge(tattva, size = 44)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = p.muted)
                }
            }
            Spacer(Modifier.width(12.dp))
            SelectDot(selected)
        }
    }
}

@Composable
private fun SelectDot(selected: Boolean) {
    val p = Vidhilok.palette
    Canvas(Modifier.size(24.dp)) {
        if (selected) {
            drawCircle(p.agni.deep)
            drawCircle(p.agni.onDeep, size.minDimension * 0.18f)
        } else {
            drawCircle(p.line, size.minDimension / 2 - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        }
    }
}

/** A tattva sign on its tint, in a rounded square. */
@Composable
fun TattvaBadge(tattva: Tattva, size: Int = 52, modifier: Modifier = Modifier) {
    val c = Vidhilok.palette.of(tattva)
    Box(
        modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.32f).dp))
            .background(c.tint),
        contentAlignment = Alignment.Center,
    ) {
        TattvaIcon(tattva, c.deep, Modifier.size((size * 0.78f).dp))
    }
}

/** Service tile for the horizontal rows on Home: tattva badge, title, one line. */
@Composable
fun ServiceTile(
    title: String,
    line: String,
    tattva: Tattva,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    val p = Vidhilok.palette
    val c = p.of(tattva)
    Surface(
        modifier = modifier.width(148.dp).heightIn(min = 176.dp).clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = c.tint,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(p.paper),
                    contentAlignment = Alignment.Center,
                ) { TattvaIcon(tattva, c.deep, Modifier.size(38.dp)) }
                Spacer(Modifier.weight(1f))
                if (badge != null) {
                    Text(
                        badge,
                        modifier = Modifier.clip(CircleShape).background(p.paper).padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.deep,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.deep, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(line, style = MaterialTheme.typography.bodySmall, color = p.ink.copy(alpha = 0.75f), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Small rounded label on a tattva tint. */
@Composable
fun Chip(text: String, tattva: Tattva = Tattva.PRITHVI, modifier: Modifier = Modifier) {
    val c = Vidhilok.palette.of(tattva)
    Text(
        text,
        modifier = modifier.clip(CircleShape).background(c.tint).padding(horizontal = 10.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        color = c.deep,
    )
}

/** A rounded paper card with a soft border. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Vidhilok.palette.paper,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = Vidhilok.palette
    Surface(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        color = color,
        border = BorderStroke(1.dp, p.line),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Section heading with an optional small action on the right. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = Vidhilok.palette
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelMedium,
                color = p.agni.deep,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

/** A row of aripan dots: the divider used under titles (Design System section 5). */
@Composable
fun AripanRule(color: Color = Vidhilok.palette.gold, modifier: Modifier = Modifier) {
    Canvas(modifier.width(120.dp).height(8.dp)) {
        val y = size.height / 2
        drawLine(color.copy(alpha = 0.6f), Offset(0f, y), Offset(size.width * 0.38f, y), 1.dp.toPx())
        drawLine(color.copy(alpha = 0.6f), Offset(size.width * 0.62f, y), Offset(size.width, y), 1.dp.toPx())
        for (i in -1..1) drawCircle(color, if (i == 0) 3.dp.toPx() else 2.dp.toPx(), Offset(size.width / 2 + i * 9.dp.toPx(), y))
    }
}

/** Deep header band in one element's colour, with a faint aripan in the corner. */
@Composable
fun ElementHeader(
    tattva: Tattva,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    top: @Composable () -> Unit = {},
) {
    val c = Vidhilok.palette.of(tattva)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(c.deep, c.deep.copy(alpha = 0.86f).compositeOver(Color.Black)))),
    ) {
        Aripan(
            t = 99f,
            modifier = Modifier.size(220.dp).align(Alignment.TopEnd).padding(start = 40.dp),
            line = c.onDeep.copy(alpha = 0.10f),
            showTattvas = false,
            showDiya = false,
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            top()
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = c.onDeep)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.onDeep.copy(alpha = 0.82f))
            }
        }
    }
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

/** One line of a bill: label on the left, amount on the right. */
@Composable
fun BillLine(label: String, amount: String, strong: Boolean = false, note: String? = null) {
    val p = Vidhilok.palette
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = p.ink,
                modifier = Modifier.weight(1f),
            )
            Text(amount, style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = p.ink)
        }
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = p.muted)
    }
}

/** Indian rupee format with lakh grouping: 125100 → "₹1,25,100". */
fun formatRupees(paise: Int): String {
    val rupees = paise / 100
    val s = rupees.toString()
    if (s.length <= 3) return "₹$s"
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    return "₹$rest,$last3"
}
