package com.wamda.flash.core

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import android.os.BatteryManager
import android.os.PowerManager
import java.util.Calendar

/** Decides whether an alert may blink right now, from the user's conditions. */
object Gate {
    fun allowed(ctx: Context, isCall: Boolean): Boolean {
        val s = Store.s
        if (isCall && !s.calls) return false
        if (!isCall && !s.notifs) return false
        if (!Torch.hasFlash || Torch.manualOn.value) return false

        val am = ctx.getSystemService(AudioManager::class.java)
        val modeOk = when (am.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> s.sil
            AudioManager.RINGER_MODE_VIBRATE -> s.vib
            else -> s.ring
        }
        if (!modeOk) return false

        if (s.quiet && inQuietHours(s.qFrom, s.qTo)) return false

        if (s.screen) {
            val pm = ctx.getSystemService(PowerManager::class.java)
            val km = ctx.getSystemService(KeyguardManager::class.java)
            // Screen on and unlocked = the person is using the phone and can see the alert.
            if (pm.isInteractive && !km.isKeyguardLocked) return false
        }

        if (s.batt) {
            val bm = ctx.getSystemService(BatteryManager::class.java)
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (level in 0 until s.battLvl && !bm.isCharging) return false
        }
        return true
    }

    fun inQuietHours(from: Int, to: Int): Boolean {
        val c = Calendar.getInstance()
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return if (from == to) false else if (from < to) now in from until to else now >= from || now < to
    }
}
