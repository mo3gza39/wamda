package com.wamda.flash.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

/** Everything the user can set. Kept on the device only. */
data class Settings(
    val calls: Boolean = true,
    val notifs: Boolean = true,
    val ring: Boolean = true,
    val vib: Boolean = true,
    val sil: Boolean = true,
    val quiet: Boolean = false,
    val qFrom: Int = 0,          // minutes after midnight
    val qTo: Int = 7 * 60,
    val screen: Boolean = true,  // skip while the phone is unlocked and in use
    val batt: Boolean = true,
    val battLvl: Int = 15,
    val autoOff: Boolean = true,
    val haptics: Boolean = true,
    /** Home flashlight brightness, 0..1 (used when the phone allows brightness control). */
    val torchLvl: Float = 1f,
    val callPat: Pattern = Pattern.DEFAULT_CALL,
    val notifPat: Pattern = Pattern.DEFAULT_NOTIF,
    /** Enabled apps: package -> "default" or a preset id. Absent = off. */
    val apps: Map<String, String> = emptyMap(),
    val appsInit: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("calls", calls).put("notifs", notifs).put("ring", ring).put("vib", vib).put("sil", sil)
        .put("quiet", quiet).put("qFrom", qFrom).put("qTo", qTo).put("screen", screen)
        .put("batt", batt).put("battLvl", battLvl).put("autoOff", autoOff).put("haptics", haptics)
        .put("torchLvl", torchLvl.toDouble())
        .put("callPat", callPat.toJson()).put("notifPat", notifPat.toJson())
        .put("apps", JSONObject().apply { apps.forEach { (k, v) -> put(k, v) } })
        .put("appsInit", appsInit)

    companion object {
        fun fromJson(o: JSONObject): Settings {
            val d = Settings()
            val apps = o.optJSONObject("apps")?.let { a -> a.keys().asSequence().associateWith { a.getString(it) } } ?: emptyMap()
            return Settings(
                calls = o.optBoolean("calls", d.calls), notifs = o.optBoolean("notifs", d.notifs),
                ring = o.optBoolean("ring", d.ring), vib = o.optBoolean("vib", d.vib), sil = o.optBoolean("sil", d.sil),
                quiet = o.optBoolean("quiet", d.quiet), qFrom = o.optInt("qFrom", d.qFrom), qTo = o.optInt("qTo", d.qTo),
                screen = o.optBoolean("screen", d.screen), batt = o.optBoolean("batt", d.batt),
                battLvl = o.optInt("battLvl", d.battLvl), autoOff = o.optBoolean("autoOff", d.autoOff),
                haptics = o.optBoolean("haptics", d.haptics),
                torchLvl = o.optDouble("torchLvl", d.torchLvl.toDouble()).toFloat().coerceIn(0f, 1f),
                callPat = o.optJSONObject("callPat")?.let { Pattern.fromJson(it, d.callPat) } ?: d.callPat,
                notifPat = o.optJSONObject("notifPat")?.let { Pattern.fromJson(it, d.notifPat) } ?: d.notifPat,
                apps = apps, appsInit = o.optBoolean("appsInit", false),
            )
        }
    }
}

object Store {
    private lateinit var sp: SharedPreferences
    private val _flow = MutableStateFlow(Settings())
    val flow: StateFlow<Settings> = _flow
    val s: Settings get() = _flow.value

    /** Messaging apps switched on the first time, if installed. */
    private val DEFAULT_APPS = listOf(
        "com.whatsapp", "com.whatsapp.w4b", "com.google.android.apps.messaging", "com.android.mms",
        "com.hihonor.mms", "com.huawei.message", "org.telegram.messenger", "com.facebook.orca",
    )

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("wamda", Context.MODE_PRIVATE)
        _flow.value = sp.getString("s", null)?.let { runCatching { Settings.fromJson(JSONObject(it)) }.getOrNull() } ?: Settings()
        if (!s.appsInit) {
            val pm = ctx.packageManager
            val found = DEFAULT_APPS.filter { pm.getLaunchIntentForPackage(it) != null }
            update { it.copy(apps = found.associateWith { "default" }, appsInit = true) }
        }
    }

    /** For screenshot tests only: sets the state without touching storage. */
    internal fun setForTest(n: Settings) { _flow.value = n }

    @Synchronized
    fun update(f: (Settings) -> Settings) {
        val n = f(_flow.value)
        _flow.value = n
        sp.edit { putString("s", n.toJson().toString()) }
    }
}
