package com.wamda.flash.core

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

/** One step of a blink: light on or off for [ms] milliseconds. */
data class Seg(val on: Boolean, val ms: Int)

enum class Preset(val id: String) {
    PULSE("pulse"), DOUBLE("double"), TRIPLE("triple"), SOS("sos"), STROBE("strobe"), RAMP("ramp"), CUSTOM("custom"), APPLE("apple");

    /** Presets shaped as "groups of blinks" expose on/off/count/gap; the rest expose speed only. */
    val parametric get() = this in PARAMS

    /** Fixed presets: nothing about them can be changed by the user. */
    val locked get() = this == APPLE

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: DOUBLE
    }
}

data class Params(val on: Int, val off: Int, val count: Int, val gap: Int)

/**
 * Default timings. STROBE follows the iPhone "LED flash for alerts" behaviour:
 * three short flashes per burst (a notification gets one burst, a call repeats until answered).
 */
val PARAMS = mapOf(
    Preset.PULSE to Params(150, 300, 1, 450),
    Preset.DOUBLE to Params(90, 140, 2, 700),
    Preset.TRIPLE to Params(70, 110, 3, 800),
    Preset.STROBE to Params(110, 340, 3, 1100),
)

/**
 * The iPhone "LED flash for alerts" burst: three short flashes, then a pause.
 * A notification plays it once at full brightness; a call repeats it until answered.
 * Apple publishes no exact timings, so these follow how the flash is described and filmed.
 */
val APPLE_BURST = listOf(
    Seg(true, 110), Seg(false, 340), Seg(true, 110), Seg(false, 340), Seg(true, 110), Seg(false, 1100),
)

private val DEMO = listOf(Seg(true, 100), Seg(false, 120), Seg(true, 320), Seg(false, 200), Seg(true, 100), Seg(false, 700))

data class Pattern(
    val preset: Preset,
    val on: Int, val off: Int, val count: Int, val gap: Int,
    val speed: Float = 1f,
    val repeat: Int,
    val until: Boolean,
    val strength: Int,
    val rec: List<Seg> = emptyList(),
) {
    /** One cycle of the pattern. */
    fun cycle(): List<Seg> {
        val base = mutableListOf<Seg>()
        when (preset) {
            Preset.SOS -> {
                val u = 140
                val letters = listOf(listOf(1, 1, 1), listOf(3, 3, 3), listOf(1, 1, 1))
                letters.forEachIndexed { li, l ->
                    l.forEachIndexed { di, d ->
                        base += Seg(true, d * u)
                        base += Seg(false, if (di < l.size - 1) u else if (li < letters.size - 1) 3 * u else 7 * u)
                    }
                }
            }
            Preset.RAMP -> {
                listOf(560, 400, 280, 190, 120, 80, 50, 50, 50).forEach { base += Seg(true, 60); base += Seg(false, it) }
                base[base.size - 1] = Seg(false, 900)
            }
            Preset.CUSTOM -> base += rec.ifEmpty { DEMO }
            Preset.APPLE -> return APPLE_BURST
            else -> {
                for (i in 0 until count) {
                    base += Seg(true, on)
                    base += Seg(false, if (i < count - 1) off else gap)
                }
                return base
            }
        }
        val sp = if (speed <= 0f) 1f else speed
        return base.map { Seg(it.on, max(20, (it.ms / sp).roundToInt())) }
    }

    fun cycleMs() = cycle().sumOf { it.ms }

    /** What actually plays: locked presets ignore the user's repeat, "until answered" and brightness. */
    fun forPlay(isCall: Boolean): Pattern =
        if (preset.locked) copy(repeat = 1, until = isCall, strength = 5, speed = 1f) else this

    /** The same pattern switched to [p], with that preset's own timings. */
    fun withPreset(p: Preset, isCall: Boolean): Pattern {
        val d = PARAMS[p]
        var n = copy(preset = p, speed = 1f)
        if (d != null) n = n.copy(on = d.on, off = d.off, count = d.count, gap = d.gap)
        if (p == Preset.STROBE) n = if (isCall) n.copy(until = true) else n.copy(repeat = 1)
        if (p.locked) n = n.forPlay(isCall)
        return n
    }

    fun toJson(): JSONObject = JSONObject()
        .put("preset", preset.id).put("on", on).put("off", off).put("count", count).put("gap", gap)
        .put("speed", speed.toDouble()).put("repeat", repeat).put("until", until).put("strength", strength)
        .put("rec", JSONArray().apply { rec.forEach { put(if (it.on) it.ms else -it.ms) } })

    companion object {
        fun fromJson(o: JSONObject, fallback: Pattern): Pattern {
            val recArr = o.optJSONArray("rec")
            val rec = buildList {
                if (recArr != null) for (i in 0 until recArr.length()) {
                    val v = recArr.getInt(i); add(Seg(v > 0, kotlin.math.abs(v)))
                }
            }
            return Pattern(
                preset = Preset.of(o.optString("preset", fallback.preset.id)),
                on = o.optInt("on", fallback.on), off = o.optInt("off", fallback.off),
                count = o.optInt("count", fallback.count), gap = o.optInt("gap", fallback.gap),
                speed = o.optDouble("speed", fallback.speed.toDouble()).toFloat(),
                repeat = o.optInt("repeat", fallback.repeat), until = o.optBoolean("until", fallback.until),
                strength = o.optInt("strength", fallback.strength), rec = rec,
            )
        }

        val DEFAULT_CALL = Pattern(Preset.DOUBLE, 90, 140, 2, 700, 1f, repeat = 5, until = true, strength = 5)
        val DEFAULT_NOTIF = Pattern(Preset.TRIPLE, 70, 110, 3, 800, 1f, repeat = 3, until = false, strength = 4)
    }
}
