package com.vidhilok.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import java.time.LocalDate

/** The app's language: "mai", "hi" or "en". Follows the per-app language chosen by the person. */
@Composable
fun appLanguage(): String {
    val lang = LocalConfiguration.current.locales[0].language
    return if (lang == "mai" || lang == "hi") lang else "en"
}

/** "Tuesday, 22 December" in the app's language, from our own translated names (no system formats). */
@Composable
fun todayText(date: LocalDate = LocalDate.now()): String {
    val weekdays = stringArrayResource(R.array.weekday_names) // Monday first
    val months = stringArrayResource(R.array.month_names)
    return stringResource(R.string.date_line, weekdays[date.dayOfWeek.value - 1], date.dayOfMonth, months[date.monthValue - 1])
}

/** 90 → "1½ hours", 120 → "2 hours", 1440 → "24 hours". */
@Composable
fun durationText(minutes: Int): String {
    val whole = minutes / 60
    val half = minutes % 60 >= 30
    if (whole == 0) return stringResource(R.string.duration_minutes, minutes)
    val number = if (half) "$whole½" else "$whole"
    return if (whole == 1 && !half) stringResource(R.string.duration_one_hour) else stringResource(R.string.duration_hours, number)
}

@Composable
fun sizeText(service: PujaService): String =
    stringResource(if (service.isLarge) R.string.size_large else R.string.size_small)
