package com.vidhilok.feature.home

/**
 * A circle as SVG path data. Kept in its own file: the emblems are built from it while they load,
 * and a helper in Granth.kt would load the book looks, which need the emblems, before they exist.
 */
internal fun circlePath(cx: Float, cy: Float, r: Float) = "M${cx - r} $cy a$r $r 0 1 0 ${2 * r} 0 a$r $r 0 1 0 ${-2 * r} 0"
