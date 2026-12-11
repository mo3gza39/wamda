package com.wamda.flash.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.wamda.flash.core.Blinker
import com.wamda.flash.core.Gate
import com.wamda.flash.core.Preset
import com.wamda.flash.core.Store

/** Starts and stops the call blink. Safe to call repeatedly with the same state. */
object CallFlash {
    fun onState(ctx: Context, state: Int) {
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> startCall(ctx, null)
            else -> if (Blinker.kind == "call" && Blinker.sourceKey == null) Blinker.stop()
        }
    }

    fun startCall(ctx: Context, key: String?) {
        if (Blinker.active && Blinker.kind == "call") return
        if (!Gate.allowed(ctx, isCall = true)) return
        val p = Store.s.callPat.forPlay(isCall = true)
        Blinker.play(
            p.cycle(), if (p.until) Int.MAX_VALUE else p.repeat, p.strength, "call",
            maxMs = if (p.until) 90_000 else 120_000, key = key,
        )
    }
}

/** Backup path: the system's phone-state broadcast. */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            else -> TelephonyManager.CALL_STATE_IDLE
        }
        CallFlash.onState(context.applicationContext, state)
    }
}

/**
 * Reads notifications (only to decide whether to blink; nothing is stored or sent anywhere)
 * and keeps a call-state listener alive while the system keeps this service bound.
 */
class AlertListener : NotificationListenerService() {
    private var tm: TelephonyManager? = null
    private var callback: Any? = null
    /** Notification key -> (content signature, elapsed time) of the last blink. */
    private val lastBlink = HashMap<String, Pair<Int, Long>>()

    override fun onListenerConnected() {
        connected = true
        registerCalls()
    }

    override fun onListenerDisconnected() {
        connected = false
        unregisterCalls()
        requestRebind(ComponentName(this, AlertListener::class.java))
    }

    override fun onDestroy() {
        unregisterCalls()
        super.onDestroy()
    }

    private fun registerCalls() {
        if (callback != null) return
        val t = getSystemService(TelephonyManager::class.java) ?: return
        tm = t
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                if (!granted) return
                val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) = CallFlash.onState(applicationContext, state)
                }
                t.registerTelephonyCallback(mainExecutor, cb)
                callback = cb
            } else {
                @Suppress("DEPRECATION")
                val l = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) = CallFlash.onState(applicationContext, state)
                }
                @Suppress("DEPRECATION")
                t.listen(l, PhoneStateListener.LISTEN_CALL_STATE)
                callback = l
            }
        } catch (_: SecurityException) {
        }
    }

    private fun unregisterCalls() {
        val t = tm ?: return
        val cb = callback ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= 31 && cb is TelephonyCallback) t.unregisterTelephonyCallback(cb)
            else @Suppress("DEPRECATION") t.listen(cb as PhoneStateListener, PhoneStateListener.LISTEN_NONE)
        }
        callback = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        // The phone permission may have been granted after we connected.
        if (callback == null) registerCalls()

        val n = sbn.notification
        val choice = Store.s.apps[sbn.packageName] ?: return

        // Calls from apps such as WhatsApp arrive as call notifications.
        if (n.category == Notification.CATEGORY_CALL) {
            if (isIncomingCall(n)) CallFlash.startCall(applicationContext, sbn.key)
            else if (Blinker.kind == "call" && Blinker.sourceKey == sbn.key) Blinker.stop()
            return
        }

        if (sbn.isOngoing) return
        if (n.flags and (Notification.FLAG_FOREGROUND_SERVICE or Notification.FLAG_GROUP_SUMMARY) != 0) return

        // Respect Do Not Disturb and silent / low-importance channels.
        val r = Ranking()
        if (currentRanking?.getRanking(sbn.key, r) == true) {
            if (!r.matchesInterruptionFilter()) return
            if (r.importance in 0 until NotificationManager.IMPORTANCE_DEFAULT) return
        }

        // Messaging apps update the same notification (same key, often with
        // FLAG_ONLY_ALERT_ONCE) for every new message, so the key alone cannot
        // tell a new message from a cosmetic update — the content can.
        // Same content as the last blink = update, skip. New content = blink,
        // with a short throttle so a burst does not strobe endlessly.
        val sig = contentSig(n)
        val now = SystemClock.elapsedRealtime()
        val last = lastBlink[sbn.key]
        if (last != null && (last.first == sig || now - last.second < 4000)) return
        if (lastBlink.size > 200) lastBlink.clear()

        if (Blinker.active && Blinker.kind == "call") return
        if (!Gate.allowed(applicationContext, isCall = false)) return
        lastBlink[sbn.key] = sig to now

        val base = Store.s.notifPat
        val p = (if (choice == "default") base else base.withPreset(Preset.of(choice), isCall = false)).forPlay(isCall = false)
        Blinker.play(p.cycle(), p.repeat.coerceAtLeast(1), p.strength, "notif")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        lastBlink.remove(sbn.key)
        if (Blinker.kind == "call" && Blinker.sourceKey == sbn.key) Blinker.stop()
    }

    /** What the notification says; changes when a new message lands in it. */
    private fun contentSig(n: Notification): Int {
        val e = n.extras
        var h = n.number
        for (k in arrayOf(
            Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT, Notification.EXTRA_SUMMARY_TEXT,
        )) h = 31 * h + (e?.getCharSequence(k)?.toString()?.hashCode() ?: 0)
        return h
    }

    private fun isIncomingCall(n: Notification): Boolean {
        val type = n.extras?.getInt("android.callType", 0) ?: 0 // Notification.EXTRA_CALL_TYPE
        return when (type) {
            1 -> true   // incoming
            2, 3 -> false // ongoing, screening
            else -> n.fullScreenIntent != null
        }
    }

    companion object {
        @Volatile var connected = false
    }
}
