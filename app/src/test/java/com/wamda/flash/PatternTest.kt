package com.wamda.flash

import com.wamda.flash.core.Gate
import com.wamda.flash.core.APPLE_BURST
import com.wamda.flash.core.Pattern
import com.wamda.flash.core.Preset
import com.wamda.flash.core.Seg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternTest {
    @Test fun strobeIsThreeShortFlashesLikeIphone() {
        val notif = Pattern.DEFAULT_NOTIF.withPreset(Preset.STROBE, isCall = false)
        assertEquals(3, notif.cycle().count { it.on })
        assertEquals(1, notif.repeat)
        assertTrue(notif.cycle().filter { it.on }.all { it.ms == 110 })
        val call = Pattern.DEFAULT_CALL.copy(until = false).withPreset(Preset.STROBE, isCall = true)
        assertTrue(call.until)
    }

    @Test fun groupsAlternateOnAndOff() {
        val p = Pattern.DEFAULT_CALL // double
        assertEquals(listOf(Seg(true, 90), Seg(false, 140), Seg(true, 90), Seg(false, 700)), p.cycle())
        assertEquals(1020, p.cycleMs())
    }

    @Test fun sosSpellsThreeShortThreeLongThreeShort() {
        val on = Pattern.DEFAULT_NOTIF.withPreset(Preset.SOS, false).cycle().filter { it.on }.map { it.ms }
        assertEquals(listOf(140, 140, 140, 420, 420, 420, 140, 140, 140), on)
    }

    @Test fun speedScalesFixedShapes() {
        val p = Pattern.DEFAULT_NOTIF.withPreset(Preset.RAMP, false)
        assertEquals((p.cycleMs() / 2).toDouble(), p.copy(speed = 2f).cycleMs().toDouble(), 20.0)
    }

    @Test fun customRhythmPlaysAsRecorded() {
        val rec = listOf(Seg(true, 300), Seg(false, 200), Seg(true, 50), Seg(false, 700))
        assertEquals(rec, Pattern.DEFAULT_NOTIF.copy(preset = Preset.CUSTOM, rec = rec).cycle())
    }

    @Test fun quietHoursWrapPastMidnight() {
        // 00:00 to 00:00 is "off"; a range that crosses midnight covers both sides.
        assertFalse(Gate.inQuietHours(0, 0))
        val c = java.util.Calendar.getInstance()
        val now = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
        assertTrue(Gate.inQuietHours((now + 1440 - 30) % 1440, (now + 30) % 1440))
        assertFalse(Gate.inQuietHours((now + 60) % 1440, (now + 120) % 1440))
    }

    @Test fun appleIsLockedAndIgnoresUserSettings() {
        val notif = Pattern.DEFAULT_NOTIF.copy(repeat = 9, strength = 1, speed = 2f).withPreset(Preset.APPLE, false)
        assertEquals(APPLE_BURST, notif.copy(on = 999, count = 6, speed = 0.5f).cycle())
        assertEquals(3, notif.cycle().count { it.on })
        val n = notif.copy(repeat = 7, strength = 2).forPlay(isCall = false)
        assertEquals(1, n.repeat); assertEquals(5, n.strength); assertFalse(n.until)
        val c = Pattern.DEFAULT_CALL.copy(until = false, strength = 1).withPreset(Preset.APPLE, true).copy(until = false).forPlay(isCall = true)
        assertTrue(c.until); assertEquals(5, c.strength)
        // Unlocked presets play exactly as set.
        val d = Pattern.DEFAULT_NOTIF.copy(strength = 2)
        assertEquals(d, d.forPlay(false))
    }
}
