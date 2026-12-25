package com.vidhilok.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.test.core.app.ApplicationProvider
import org.robolectric.RobolectricTestRunner
import com.vidhilok.core.designsystem.VidhilokTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** The Panchang tab on the real clock, and on every day of the data at several times: nothing may throw. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "hi-w360dp-h800dp-xxhdpi")
class PanchangCrashTest {
    @get:Rule val rule = createComposeRule()

    @Test fun realClock() {
        rule.setContent { VidhilokTheme(darkTheme = false) { PanchangTab({}, {}, {}) } }
        Thread.sleep(1500)
        rule.waitForIdle()
        rule.onRoot().captureToImage()
    }

    @Config(qualifiers = "en-w360dp-h800dp-mdpi") @Test fun everyDayEnglish() = everyDay()
    @Config(qualifiers = "b+mai-w360dp-h800dp-mdpi") @Test fun everyDayMaithili() = everyDay()
    @Config(qualifiers = "en-w360dp-h800dp-xxhdpi") @Test fun realClockEnglish() = realClock()

    // mdpi: the same layout and drawing code with a ninth of the pixels, so the whole year takes minutes less.
    @Config(qualifiers = "hi-w360dp-h800dp-mdpi") @Test fun everyDay() {
        val p = Panchang.get(ApplicationProvider.getApplicationContext())
        var day by mutableStateOf(p.days.keys.min())
        var now by mutableStateOf(0)
        rule.mainClock.autoAdvance = false
        rule.setContent { VidhilokTheme(darkTheme = false) { androidx.compose.runtime.key(day, now) { PanchangTab({}, {}, {}, today = day, nowMinutes = now) } } }
        Thread.sleep(1500)
        for (d in p.days.keys.sorted()) for (m in listOf(0, 370, 1000, 1439)) {
            day = d; now = m
            try {
                rule.mainClock.advanceTimeBy(600)
                rule.onRoot().captureToImage()
            } catch (t: Throwable) { throw AssertionError("crash on $d at $m", t) }
        }
    }
}
