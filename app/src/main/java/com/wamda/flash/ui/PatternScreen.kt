package com.wamda.flash.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wamda.flash.R
import com.wamda.flash.core.Blinker
import com.wamda.flash.core.APPLE_BURST
import com.wamda.flash.core.PARAMS
import com.wamda.flash.core.Pattern
import com.wamda.flash.core.Preset
import com.wamda.flash.core.Seg
import com.wamda.flash.core.Store
import com.wamda.flash.core.Torch
import java.util.Locale

@Composable
fun presetName(p: Preset) = stringResource(
    when (p) {
        Preset.PULSE -> R.string.p_pulse; Preset.DOUBLE -> R.string.p_double; Preset.TRIPLE -> R.string.p_triple
        Preset.SOS -> R.string.p_sos; Preset.STROBE -> R.string.p_strobe; Preset.RAMP -> R.string.p_ramp
        Preset.CUSTOM -> R.string.p_custom; Preset.APPLE -> R.string.p_apple
    }
)

@Composable
fun secs(ms: Int) = stringResource(R.string.sec_fmt, String.format(Locale.US, "%.2f", ms / 1000f))

/** Repeats a cycle until it fills [minMs], for drawing. */
fun filled(segs: List<Seg>, minMs: Int, cap: Int): List<Seg> {
    if (segs.isEmpty()) return segs
    val out = ArrayList<Seg>(); var t = 0
    do { out += segs; t += segs.sumOf { it.ms } } while (t < minMs && out.size + segs.size <= cap)
    return out
}

@Composable
fun Timeline(segs: List<Seg>, height: Int, onH: Int, offH: Int, onBrush: Brush, offColor: Color, gap: Int, minW: Float) {
    Row(Modifier.fillMaxWidth().height(height.dp), verticalAlignment = Alignment.CenterVertically) {
        segs.forEach { s ->
            Box(
                Modifier.weight(s.ms.toFloat().coerceAtLeast(minW)).padding(horizontal = (gap / 2f).dp)
                    .height((if (s.on) onH else offH).dp).clip(RoundedCornerShape(4.dp))
                    .background(if (s.on) onBrush else Brush.linearGradient(listOf(offColor, offColor)))
            )
        }
    }
}

@Composable
fun PatternScreen(kind: String, onKind: (String) -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    val s by Store.flow.collectAsState()
    val isCall = kind == "call"
    val p = if (isCall) s.callPat else s.notifPat
    val lit by Blinker.lit.collectAsState()
    var previewing by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var padLit by remember { mutableStateOf(false) }
    var recCount by remember { mutableIntStateOf(0) }
    val rec = remember { ArrayList<Seg>() }
    var downAt by remember { mutableStateOf<Long?>(null) }
    var lastUp by remember { mutableStateOf<Long?>(null) }

    fun save(np: Pattern) = Store.update { if (isCall) it.copy(callPat = np) else it.copy(notifPat = np) }
    fun stopPreview() { if (Blinker.kind == "preview") Blinker.stop(); previewing = false }

    // Stop the real flash when leaving this screen.
    DisposableEffect(Unit) { onDispose { if (Blinker.kind == "preview") Blinker.stop(); if (padLit) Torch.set(false) } }
    val running by Blinker.running.collectAsState()
    val playingNow = previewing && running == "preview"
    val strength by androidx.compose.runtime.rememberUpdatedState(p.strength)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 16.dp).navigationBarsPadding().padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenTitle(stringResource(R.string.pattern_title), stringResource(R.string.pattern_sub))

        // Calls | Notifications
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(w.chip).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("call" to (R.string.calls to WIcons.Phone), "notif" to (R.string.notifs to WIcons.Bell)).forEach { (k, v) ->
                val act = k == kind
                Row(
                    Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (act) w.card else Color.Transparent)
                        .clickable(role = Role.Tab) { if (!act) { tick(false); stopPreview(); recording = false; onKind(k) } }
                        .semantics { selected = act },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    val c = if (act) w.tx else w.tx2
                    Icon(v.second, null, Modifier.size(18.dp), tint = c)
                    Spacer(Modifier.width(8.dp))
                    T(stringResource(v.first), 15.sp, FontWeight.SemiBold, c)
                }
            }
        }

        // Preview card
        val cycle = p.cycle()
        val locked = p.preset.locked
        WCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Lens(lit = (playingNow && lit) || padLit, size = 88)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    T(stringResource(R.string.current), 13.sp, color = w.tx2)
                    T(presetName(p.preset), 20.sp, FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
                    T(stringResource(R.string.cycle, secs(cycle.sumOf { it.ms })), 13.sp, color = w.tx2, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Timeline(filled(cycle, 2400, 40), 34, 30, 6, Brush.verticalGradient(listOf(w.a1, w.a2)), w.track, 3, 30f)
            Spacer(Modifier.height(14.dp))
            GradButton(
                stringResource(if (playingNow) R.string.stop else R.string.play),
                if (playingNow) WIcons.Stop else WIcons.Play,
            ) {
                if (playingNow) stopPreview()
                else {
                    if (Torch.manualOn.value) Torch.setManual(false)
                    val pp = p.forPlay(isCall)
                    val reps = if (isCall) (if (pp.until) 4 else pp.repeat) else pp.repeat
                    Blinker.play(cycle, reps.coerceAtLeast(1), pp.strength, "preview")
                    previewing = true
                }
            }
        }

        // Presets: a 3-column grid
        SectionLabel(stringResource(R.string.presets))
        AppleTile(act = locked) { tick(false); stopPreview(); save(p.withPreset(Preset.APPLE, isCall)) }
        Preset.entries.filter { !it.locked }.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { pr ->
                    val act = p.preset == pr
                    val shape = RoundedCornerShape(17.dp)
                    val sample = (PARAMS[pr]?.let { d -> p.copy(preset = pr, on = d.on, off = d.off, count = d.count, gap = d.gap, speed = 1f) }
                        ?: p.copy(preset = pr, speed = 1f)).cycle()
                    Column(
                        Modifier.weight(1f).clip(shape)
                            .background(if (act) w.tint else w.card)
                            .border(if (act) 1.5.dp else 1.dp, if (act) w.a1 else w.line, shape)
                            .clickable(role = Role.RadioButton) {
                                tick(false); stopPreview(); save(p.withPreset(pr, isCall))
                            }
                            .semantics { selected = act }
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                    ) {
                        Timeline(filled(sample, 1400, 16), 18, 16, 3, Brush.linearGradient(listOf(w.acc, w.acc)), w.track, 2, 15f)
                        Spacer(Modifier.height(10.dp))
                        T(presetName(pr), 14.sp, FontWeight.SemiBold, maxLines = 1)
                    }
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // Record your own rhythm
        WCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(w.tint), contentAlignment = Alignment.Center) {
                    Icon(WIcons.Hand, null, Modifier.size(22.dp), tint = w.acc)
                }
                Spacer(Modifier.width(12.dp))
                T(stringResource(R.string.rec_title), 17.sp, FontWeight.Bold)
            }
            T(stringResource(R.string.rec_sub), 14.sp, color = w.tx2, modifier = Modifier.padding(top = 10.dp), lineHeight = 21.sp)
            Spacer(Modifier.height(14.dp))
            if (!recording) {
                SoftButton(stringResource(R.string.rec_start), leading = {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFDC2626)))
                }) {
                    stopPreview()
                    if (Torch.manualOn.value) Torch.setManual(false)
                    rec.clear(); recCount = 0; downAt = null; lastUp = null; recording = true
                }
            } else {
                val padShape = RoundedCornerShape(20.dp)
                Column(
                    Modifier.fillMaxWidth().height(130.dp).clip(padShape)
                        .background(
                            if (padLit) Brush.radialGradient(listOf(Color(0xFFFFF6D6), Color(0xFFFBBF24), Color(0xFFF97316)))
                            else Brush.linearGradient(listOf(w.chip, w.chip))
                        )
                        .drawBehind {
                            if (!padLit) drawRoundRect(
                                w.line, style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
                            )
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown()
                                val now = SystemClock.uptimeMillis()
                                lastUp?.let { if (rec.size < 40) rec += Seg(false, (now - it).toInt().coerceIn(40, 2000)) }
                                downAt = now; padLit = true; Torch.set(true, strength)
                                waitForUpOrCancellation()
                                val up = SystemClock.uptimeMillis()
                                if (rec.size < 40) rec += Seg(true, (up - now).toInt().coerceIn(30, 2000))
                                lastUp = up; downAt = null; padLit = false; Torch.set(false)
                                recCount = rec.count { it.on }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    val c = if (padLit) w.onGrad else w.tx
                    T(stringResource(R.string.rec_pad), 19.sp, FontWeight.Bold, c)
                    Spacer(Modifier.height(6.dp))
                    T(stringResource(R.string.rec_pad_sub), 13.sp, color = c.copy(alpha = 0.8f))
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(stringResource(R.string.rec_count), 14.sp, color = w.tx2, modifier = Modifier.weight(1f))
                    T(recCount.toString(), 14.sp, FontWeight.Bold, w.acc)
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftButton(stringResource(R.string.rec_cancel), Modifier.weight(1f), height = 46.dp) { recording = false }
                    GradButton(stringResource(R.string.rec_save), null, Modifier.weight(1f), height = 46.dp) {
                        if (rec.any { it.on }) {
                            val r = ArrayList(rec); if (r.last().on) r += Seg(false, 700)
                            save(p.copy(preset = Preset.CUSTOM, rec = r, speed = 1f))
                        }
                        recording = false
                    }
                }
            }
        }

        if (locked) {
            WCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(w.tint), contentAlignment = Alignment.Center) {
                        Icon(WIcons.Lock, null, Modifier.size(21.dp), tint = w.acc)
                    }
                    Spacer(Modifier.width(12.dp))
                    T(stringResource(R.string.apple_locked), 17.sp, FontWeight.Bold)
                }
                T(
                    stringResource(if (isCall) R.string.apple_locked_call else R.string.apple_locked_notif),
                    14.sp, color = w.tx2, modifier = Modifier.padding(top = 10.dp), lineHeight = 21.sp,
                )
            }
            return@Column
        }

        // Fine-tune
        WCard {
            T(stringResource(R.string.adjust), 17.sp, FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
            if (p.preset.parametric) {
                WSlider(p.on.toFloat(), 30f, 600f, 10f, stringResource(R.string.s_on), secs(p.on)) { save(p.copy(on = it.toInt())) }
                if (p.count > 1) WSlider(p.off.toFloat(), 40f, 800f, 10f, stringResource(R.string.s_off), secs(p.off)) { save(p.copy(off = it.toInt())) }
                WSlider(p.count.toFloat(), 1f, 6f, 1f, stringResource(R.string.s_count), p.count.toString()) { save(p.copy(count = it.toInt())) }
                WSlider(p.gap.toFloat(), 40f, 2000f, 20f, stringResource(R.string.s_gap), secs(p.gap)) { save(p.copy(gap = it.toInt())) }
            } else {
                WSlider(p.speed, 0.5f, 2f, 0.25f, stringResource(R.string.s_speed), "×" + String.format(Locale.US, "%.2f", p.speed).trimEnd('0').trimEnd('.')) {
                    save(p.copy(speed = it))
                }
            }
        }

        // Repeats
        WCard(padding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp)) {
            if (isCall) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(stringResource(R.string.until), 15.sp, FontWeight.SemiBold)
                        T(stringResource(R.string.until_sub), 13.sp, color = w.tx2, modifier = Modifier.padding(top = 3.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    WSwitch(p.until, stringResource(R.string.until)) { save(p.copy(until = it)) }
                }
            }
            if (!isCall || !p.until) {
                val txt = androidx.compose.ui.res.pluralStringResource(R.plurals.times_n, p.repeat, p.repeat.toString())
                WSlider(p.repeat.toFloat(), 1f, if (isCall) 20f else 10f, 1f, stringResource(R.string.times), txt) { save(p.copy(repeat = it.toInt())) }
            }
        }

        // Brightness
        WCard {
            WSlider(
                p.strength.toFloat(), 1f, 5f, 1f, stringResource(R.string.strength), "${p.strength} / 5",
                enabled = Torch.strengthSupported,
            ) { save(p.copy(strength = it.toInt())) }
            T(
                stringResource(if (Torch.strengthSupported) R.string.strength_note else R.string.strength_unsupported),
                13.sp, color = w.tx2, lineHeight = 19.sp,
            )
        }
    }
}

/** The flash lens used in the preview: dark glass when off, warm glow when lit. */
@Composable
fun Lens(lit: Boolean, size: Int) {
    Box(
        Modifier.size(size.dp)
            .drawBehind {
                if (lit) drawCircle(Brush.radialGradient(listOf(Color(0x99FBBF24), Color.Transparent), radius = this.size.minDimension * 0.9f), radius = this.size.minDimension * 0.9f)
            }
            .clip(CircleShape)
            .background(
                if (lit) Brush.radialGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFCD34D), Color(0xFFF59E0B), Color(0xFFF97316)))
                else Brush.radialGradient(listOf(Color(0xFF4A4A4A), Color(0xFF2A2A2A)))
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size((size * 0.48f).dp).border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape))
    }
}

/** The fixed iPhone-style preset, shown as its own wide slot above the editable ones. */
@Composable
private fun AppleTile(act: Boolean, onPick: () -> Unit) {
    val w = LocalW.current
    val shape = RoundedCornerShape(17.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (act) w.tint else w.card)
            .border(if (act) 1.5.dp else 1.dp, if (act) w.a1 else w.line, shape)
            .clickable(role = Role.RadioButton, onClick = onPick)
            .semantics { selected = act }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(stringResource(R.string.p_apple), 15.sp, FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Icon(WIcons.Lock, null, Modifier.size(14.dp), tint = w.tx2)
            }
            T(stringResource(R.string.apple_sub), 12.5.sp, color = w.tx2, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.width(120.dp)) {
            Timeline(filled(APPLE_BURST, 1400, 16), 18, 16, 3, Brush.linearGradient(listOf(w.acc, w.acc)), w.track, 2, 15f)
        }
    }
}
