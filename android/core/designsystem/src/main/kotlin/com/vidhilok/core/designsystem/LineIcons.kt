package com.vidhilok.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/** Interface icons: simple outlines, rounded ends (Design System section 5). Drawn on a 24-unit grid. */
enum class LineIcon { HOME, CALENDAR, BOOKINGS, BOOK, PROFILE, BACK, SEARCH, CLOCK, CHECK, AUDIO }

@Composable
fun LineIconView(icon: LineIcon, color: Color, modifier: Modifier = Modifier, strokeWidth: Float = 1.8f) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val st = Stroke(width = strokeWidth * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun path(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = st)
        when (icon) {
            LineIcon.HOME -> path {
                moveTo(3.5f * u, 11f * u); lineTo(12f * u, 4f * u); lineTo(20.5f * u, 11f * u)
                moveTo(5.5f * u, 9.5f * u); lineTo(5.5f * u, 20f * u); lineTo(18.5f * u, 20f * u); lineTo(18.5f * u, 9.5f * u)
                moveTo(10f * u, 20f * u); lineTo(10f * u, 14.5f * u); lineTo(14f * u, 14.5f * u); lineTo(14f * u, 20f * u)
            }
            LineIcon.CALENDAR -> {
                drawRoundRect(color, o(4f, 5.5f), Size(16f * u, 14.5f * u), CornerRadius(3f * u), style = st)
                drawLine(color, o(4f, 10f), o(20f, 10f), st.width, StrokeCap.Round)
                drawLine(color, o(8.5f, 3.5f), o(8.5f, 7f), st.width, StrokeCap.Round)
                drawLine(color, o(15.5f, 3.5f), o(15.5f, 7f), st.width, StrokeCap.Round)
                drawCircle(color, 1.2f * u, o(12f, 15f))
            }
            LineIcon.BOOKINGS -> {
                drawRoundRect(color, o(5f, 4f), Size(14f * u, 16.5f * u), CornerRadius(3f * u), style = st)
                drawLine(color, o(8.5f, 9f), o(15.5f, 9f), st.width, StrokeCap.Round)
                drawLine(color, o(8.5f, 12.5f), o(15.5f, 12.5f), st.width, StrokeCap.Round)
                drawLine(color, o(8.5f, 16f), o(12.5f, 16f), st.width, StrokeCap.Round)
            }
            LineIcon.BOOK -> path {
                moveTo(12f * u, 6.5f * u)
                cubicTo(9.5f * u, 4.8f * u, 6.5f * u, 4.5f * u, 3.5f * u, 5f * u); lineTo(3.5f * u, 18.5f * u)
                cubicTo(6.5f * u, 18f * u, 9.5f * u, 18.3f * u, 12f * u, 20f * u)
                cubicTo(14.5f * u, 18.3f * u, 17.5f * u, 18f * u, 20.5f * u, 18.5f * u); lineTo(20.5f * u, 5f * u)
                cubicTo(17.5f * u, 4.5f * u, 14.5f * u, 4.8f * u, 12f * u, 6.5f * u); lineTo(12f * u, 20f * u)
            }
            LineIcon.PROFILE -> {
                drawCircle(color, 3.8f * u, o(12f, 8.5f), style = st)
                path {
                    moveTo(4.5f * u, 20f * u)
                    cubicTo(5.5f * u, 15.5f * u, 8.5f * u, 14f * u, 12f * u, 14f * u)
                    cubicTo(15.5f * u, 14f * u, 18.5f * u, 15.5f * u, 19.5f * u, 20f * u)
                }
            }
            LineIcon.AUDIO -> {
                path {
                    moveTo(4.2f * u, 15f * u); lineTo(4.2f * u, 12.5f * u)
                    cubicTo(4.2f * u, 1.8f * u, 19.8f * u, 1.8f * u, 19.8f * u, 12.5f * u); lineTo(19.8f * u, 15f * u)
                }
                drawRoundRect(color, o(4.2f, 13f), Size(4f * u, 7f * u), CornerRadius(1.8f * u), style = st)
                drawRoundRect(color, o(15.8f, 13f), Size(4f * u, 7f * u), CornerRadius(1.8f * u), style = st)
            }
            LineIcon.BACK -> path {
                moveTo(14.5f * u, 5.5f * u); lineTo(8f * u, 12f * u); lineTo(14.5f * u, 18.5f * u)
            }
            LineIcon.SEARCH -> {
                drawCircle(color, 6f * u, o(10.5f, 10.5f), style = st)
                drawLine(color, o(15f, 15f), o(20f, 20f), st.width, StrokeCap.Round)
            }
            LineIcon.CLOCK -> {
                drawCircle(color, 8.5f * u, o(12f, 12f), style = st)
                path { moveTo(12f * u, 7.5f * u); lineTo(12f * u, 12f * u); lineTo(15f * u, 14f * u) }
            }
            LineIcon.CHECK -> path {
                moveTo(5f * u, 12.5f * u); lineTo(10f * u, 17.5f * u); lineTo(19f * u, 7f * u)
            }
        }
    }
}
