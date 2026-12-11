package com.wamda.flash.core

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

/** The camera flash used as a light. No camera permission is needed for torch mode. */
object Torch {
    private lateinit var cm: CameraManager
    private val main = Handler(Looper.getMainLooper())
    var camId: String? = null; internal set
    var maxLevel = 1; internal set

    /** True while the user's own flashlight is on (not a blink). */
    val manualOn = MutableStateFlow(false)

    val hasFlash get() = camId != null
    val strengthSupported get() = maxLevel > 1 && Build.VERSION.SDK_INT >= 33

    private val autoOff = Runnable { if (manualOn.value) setManual(false) }

    fun init(ctx: Context) {
        cm = ctx.getSystemService(CameraManager::class.java)
        runCatching {
            val withFlash = cm.cameraIdList.filter {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            camId = withFlash.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: withFlash.firstOrNull()
            if (Build.VERSION.SDK_INT >= 33) camId?.let {
                maxLevel = cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            }
        }
        runCatching {
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == camId && !Blinker.active) {
                        manualOn.value = enabled
                        if (!enabled) main.removeCallbacks(autoOff)
                    }
                }
            }, main)
        }
    }

    /** Raw on/off, used by the blinker. [strength] is 1..5. */
    fun set(on: Boolean, strength: Int = 5) {
        val id = camId ?: return
        try {
            if (on && strengthSupported) {
                val lvl = (strength.coerceIn(1, 5) / 5f * maxLevel).roundToInt().coerceIn(1, maxLevel)
                cm.turnOnTorchWithStrengthLevel(id, lvl)
            } else {
                cm.setTorchMode(id, on)
            }
        } catch (_: Exception) {
            // Camera in use by another app, or the system refused: skip this step quietly.
        }
    }

    /** Hardware level for a 0..1 brightness. */
    fun levelFor(f: Float) = (1 + f.coerceIn(0f, 1f) * (maxLevel - 1)).roundToInt().coerceIn(1, maxLevel)

    private var lastLevel = -1

    /** Lights the flashlight at a 0..1 brightness; skips repeat calls for the same hardware level. */
    private fun lightManual(f: Float) {
        val id = camId ?: return
        try {
            if (strengthSupported) {
                val lvl = levelFor(f)
                if (manualOn.value && lvl == lastLevel) return
                cm.turnOnTorchWithStrengthLevel(id, lvl)
                lastLevel = lvl
            } else cm.setTorchMode(id, true)
        } catch (_: Exception) {
        }
    }

    /** Brightness dial on the home screen: changes the light live, turning it on if needed. */
    fun setManualLevel(f: Float) {
        if (Blinker.active) Blinker.stop()
        val wasOn = manualOn.value
        lightManual(f)
        manualOn.value = true
        if (!wasOn) {
            main.removeCallbacks(autoOff)
            if (Store.s.autoOff) main.postDelayed(autoOff, 10 * 60_000L)
        }
    }

    /** The flashlight button on the home screen. */
    fun setManual(on: Boolean) {
        if (on && Blinker.active) Blinker.stop()
        lastLevel = -1
        if (on) lightManual(Store.s.torchLvl) else set(false)
        manualOn.value = on
        main.removeCallbacks(autoOff)
        if (on && Store.s.autoOff) main.postDelayed(autoOff, 10 * 60_000L)
    }
}

/** Plays a blink pattern on a background thread with steady timing. */
object Blinker {
    private val thread = HandlerThread("wamda-blink").apply { start() }
    private val h = Handler(thread.looper)
    private var token = Any()

    @Volatile var active = false; private set
    /** "call", "notif", "preview" or null. */
    @Volatile var kind: String? = null; private set
    /** Which notification started a call-style blink, to stop it when that notification goes. */
    @Volatile var sourceKey: String? = null; private set

    /** Mirrors the light for the on-screen preview lens. */
    val lit = MutableStateFlow(false)
    /** The kind that is playing now, observable by the UI. */
    val running = MutableStateFlow<String?>(null)

    fun play(segs: List<Seg>, repeats: Int, strength: Int, kind: String, maxMs: Long = 120_000, key: String? = null) {
        if (segs.isEmpty()) return
        stop()
        val t = Any(); token = t
        active = true; this.kind = kind; sourceKey = key; running.value = kind
        val start = SystemClock.uptimeMillis()
        var at = start
        var i = 0
        var rep = 0
        val step = object : Runnable {
            override fun run() {
                if (token !== t) return
                if (i >= segs.size) { i = 0; rep++ }
                if (rep >= repeats || at - start > maxMs) { finish(t); return }
                val s = segs[i++]
                Torch.set(s.on, strength)
                lit.value = s.on
                at += s.ms
                h.postAtTime(this, t, at)
            }
        }
        h.post(step)
    }

    private fun finish(t: Any) {
        if (token !== t) return
        Torch.set(false)
        lit.value = false
        running.value = null
        // Let the torch callback for the final "off" arrive before we stop ignoring it.
        h.postDelayed({ if (token === t) { active = false; kind = null; sourceKey = null } }, 150)
    }

    fun stop() {
        val wasActive = active
        token = Any()
        h.removeCallbacksAndMessages(null)
        active = false; kind = null; sourceKey = null; running.value = null
        if (wasActive) h.post { Torch.set(false); lit.value = false }
    }
}
