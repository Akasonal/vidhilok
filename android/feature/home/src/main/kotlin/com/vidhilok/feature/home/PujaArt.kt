package com.vidhilok.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser

/** One shape of a small drawn picture: an SVG path with its fill and outline colours. */
internal class PMark(d: String, val fill: Long?, val line: Long?, val width: Float, val dashed: Boolean = false) {
    val path by lazy { PathParser().parsePathString(d).toPath() }
}

internal fun DrawScope.draw(m: PMark) {
    if (m.fill != null) drawPath(m.path, Color(m.fill))
    if (m.line != null) {
        val dash = if (m.dashed) PathEffect.dashPathEffect(floatArrayOf(3f, 4f)) else null
        drawPath(m.path, Color(m.line), style = Stroke(m.width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    }
}
