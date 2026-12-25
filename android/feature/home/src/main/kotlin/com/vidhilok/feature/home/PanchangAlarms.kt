package com.vidhilok.feature.home

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/*
 * Panchang notifications, built on the phone from the bundled data (engineering plan 9.1):
 * a 6 am message on festival/vrat days, and a 7 pm reminder the evening before a belled festival.
 * Two daily alarms (±10 minutes) wake [PanchangAlarmReceiver], which decides what, if anything, to
 * show. They are set again after every alarm, app start, reboot and clock change.
 */

/** Small on-phone Panchang settings: the belled festivals and the language to write messages in. */
object PanchangPrefs {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("vidhilok_panchang", Context.MODE_PRIVATE)

    fun bells(c: Context): Set<LocalDate> =
        prefs(c).getStringSet("bells", null)?.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }?.toSet()
            ?: setOf(LocalDate.of(2027, 1, 15)).also { setBells(c, it) } // Makar Sankranti is belled for everyone to start with

    fun setBells(c: Context, bells: Set<LocalDate>) {
        prefs(c).edit().putStringSet("bells", bells.map { it.toString() }.toSet()).apply()
    }

    /** The last day of "morning panchang every day" (set for a month from the calendar), or null. */
    fun dailyUntil(c: Context): LocalDate? = prefs(c).getString("daily_until", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun setDailyUntil(c: Context, d: LocalDate?) { prefs(c).edit().putString("daily_until", d?.toString()).apply() }

    /** Festival days marked "मैंने मनाया" (a diya lit on the card). */
    fun lit(c: Context): Set<LocalDate> =
        prefs(c).getStringSet("lit", null)?.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }?.toSet() ?: emptySet()
    fun setLit(c: Context, lit: Set<LocalDate>) { prefs(c).edit().putStringSet("lit", lit.map { it.toString() }.toSet()).apply() }

    fun lang(c: Context): String = prefs(c).getString("lang", "hi") ?: "hi"
    fun setLang(c: Context, lang: String) {
        if (lang != lang(c)) prefs(c).edit().putString("lang", lang).apply()
    }
}

/** A tapped notification asks the app to open the Panchang on this day, and [act] says what to do there. */
object PanchangLink {
    const val EXTRA = "vidhilok_panchang_date"
    const val EXTRA_ACT = "vidhilok_panchang_act"
    const val BOOK = "book"
    const val SHARE = "share"
    val date = mutableStateOf<LocalDate?>(null)
    val act = mutableStateOf<String?>(null)

    fun from(intent: Intent?) {
        act.value = intent?.getStringExtra(EXTRA_ACT)
        intent?.getStringExtra(EXTRA)?.let { s -> runCatching { LocalDate.parse(s) }.getOrNull()?.let { date.value = it } }
    }
}

object PanchangAlarms {
    private const val MORNING = "com.vidhilok.panchang.MORNING"
    private const val EVENING = "com.vidhilok.panchang.EVENING"
    private const val CHANNEL = "panchang"

    fun canNotify(c: Context) = Build.VERSION.SDK_INT < 33 ||
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Sets both daily alarms for their next time. Safe to call often. */
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        listOf(MORNING to LocalTime.of(6, 0), EVENING to LocalTime.of(19, 0)).forEach { (action, at) ->
            var t = LocalDateTime.of(LocalDate.now(), at)
            if (!t.isAfter(LocalDateTime.now().plusMinutes(10))) t = t.plusDays(1)
            val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            runCatching { am.setWindow(AlarmManager.RTC_WAKEUP, ms - 10 * 60_000L, 20 * 60_000L, pending(c, action)) }
        }
    }

    private fun pending(c: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        c, action.hashCode(), Intent(c, PanchangAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal fun fire(c: Context, action: String?) {
        schedule(c)
        if (!canNotify(c)) return
        val p = runCatching { Panchang.get(c) }.getOrNull() ?: return
        val lang = PanchangPrefs.lang(c)
        val bells = PanchangPrefs.bells(c)
        val today = LocalDate.now()
        val daily = PanchangPrefs.dailyUntil(c)?.let { !today.isAfter(it) } == true
        val notice = when (action) {
            MORNING -> p.morningNotice(today, bells, lang, daily)
            EVENING -> p.eveningNotice(today, bells, lang, everyDay = daily)
            else -> null
        } ?: return
        show(c, notice, lang, if (action == MORNING) 601 else 1901)
    }

    private fun show(c: Context, n: PNotice, lang: String, id: Int) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, PTx.title.pick(lang), NotificationManager.IMPORTANCE_DEFAULT),
        )
        fun open(act: String?): PendingIntent? = c.packageManager.getLaunchIntentForPackage(c.packageName)?.let { go ->
            go.putExtra(PanchangLink.EXTRA, n.date.toString()).putExtra(PanchangLink.EXTRA_ACT, act).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            PendingIntent.getActivity(c, id + act.hashCode(), go, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val t = PanTx(lang)
        // the evening before a festival: book its puja, see the day, or tell the family
        val acts = if (!n.festival) emptyList() else listOf(t.bookPuja to PanchangLink.BOOK, t("दिन देखू", "दिन देखें", "See the day") to null, t("पठाउ", "भेजें", "Share") to PanchangLink.SHARE)
        val note = android.app.Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_panchang_diya)
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setStyle(android.app.Notification.BigTextStyle().bigText(n.body))
            .setAutoCancel(true)
            .apply {
                open(null)?.let { setContentIntent(it) }
                acts.forEach { (name, act) -> open(act)?.let { addAction(android.app.Notification.Action.Builder(null, name, it).build()) } }
            }
            .build()
        runCatching { nm.notify(id, note) }
    }
}

/** Wakes at 6 am and 7 pm (and after reboot or a clock change, to set the alarms again). */
class PanchangAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> PanchangAlarms.schedule(context)
            else -> PanchangAlarms.fire(context, intent.action)
        }
    }
}
