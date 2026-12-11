package com.wamda.flash.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.wamda.flash.R
import com.wamda.flash.core.Store
import com.wamda.flash.core.Torch

@Composable
fun HomeScreen(listenerOk: Boolean, onStatus: () -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    val on by Torch.manualOn.collectAsState()
    val s by Store.flow.collectAsState()
    val alertsOn = s.calls || s.notifs

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppMark(30.dp)
            Spacer(Modifier.width(10.dp))
            T(stringResource(R.string.app_name), 21.sp, FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            val pillShape = RoundedCornerShape(18.dp)
            Row(
                Modifier.height(36.dp).clip(pillShape).background(w.card).border(1.dp, w.line, pillShape)
                    .clickable(role = Role.Button) { tick(false); onStatus() }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dot = when {
                    !listenerOk -> Brush.linearGradient(listOf(Color(0xFFDC2626), Color(0xFFDC2626)))
                    alertsOn -> w.grad
                    else -> Brush.linearGradient(listOf(w.track, w.track))
                }
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(8.dp))
                T(
                    stringResource(if (!listenerOk) R.string.needs_access else if (alertsOn) R.string.alerts_on else R.string.alerts_off),
                    13.sp, FontWeight.SemiBold,
                )
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            val pulse = rememberInfiniteTransition(label = "glow")
            val g by pulse.animateFloat(0.45f, 0.7f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "g")
            val iconColor by animateColorAsState(if (on) Color(0xFF2A1805) else w.tx2, label = "ic")
            val desc = stringResource(R.string.torch_cd)
            TorchDial(on, g, s.torchLvl, tick) {
                Box(
                    Modifier.size(216.dp)
                        .then(if (on) Modifier else Modifier.shadow(20.dp, CircleShape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000)))
                        .clip(CircleShape)
                        .background(
                            if (on) Brush.radialGradient(listOf(Color(0xFFFFF7DC), Color(0xFFFCD34D), Color(0xFFF59E0B), Color(0xFFF97316)))
                            else Brush.linearGradient(listOf(w.card, w.card))
                        )
                        .border(1.dp, if (on) Color.Transparent else w.line, CircleShape)
                        .toggleable(on, enabled = Torch.hasFlash, role = Role.Switch, interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            tick(true); Torch.setManual(it)
                        }
                        .semantics { contentDescription = desc },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(WIcons.Power, null, Modifier.size(64.dp), tint = iconColor)
                }
            }
            Spacer(Modifier.height(18.dp))
            T(stringResource(if (on) R.string.torch_on else R.string.torch_off), 21.sp, FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            T(
                stringResource(if (!Torch.hasFlash) R.string.no_flash else if (on) R.string.torch_on_sub else R.string.torch_off_sub),
                14.sp, color = w.tx2,
            )
            if (Torch.hasFlash) {
                Spacer(Modifier.height(4.dp))
                T(
                    stringResource(if (Torch.strengthSupported) R.string.dial_hint else R.string.dial_unsupported),
                    13.sp, color = w.tx2.copy(alpha = 0.75f), textAlign = TextAlign.Center, lineHeight = 19.sp,
                )
            }
        }
    }
}

private const val SWEEP = 270f
private const val START = 135f

/**
 * The flashlight button wrapped in a brightness arc: drag around the ring to dim or brighten,
 * live. The arc starts bottom-left and grows clockwise (mirrored in Arabic). The ring itself
 * glows when the light is on.
 */
@Composable
private fun TorchDial(on: Boolean, glow: Float, saved: Float, tick: (Boolean) -> Unit, content: @Composable () -> Unit) {
    val w = LocalW.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val supported = Torch.strengthSupported
    var lvl by remember { mutableFloatStateOf(saved.coerceIn(MIN_LVL, 1f)) }
    var dragging by remember { mutableStateOf(false) }
    val shown = if (supported) lvl else 1f
    val pct = (shown * 100).roundToInt()
    val label = stringResource(R.string.dial_label)
    val pctTxt = stringResource(R.string.pct_fmt, pct.toString())

    Box(
        Modifier.size(310.dp)
            .semantics {
                contentDescription = label
                stateDescription = pctTxt
                if (supported) progressBarRangeInfo = ProgressBarRangeInfo(lvl, MIN_LVL..1f, 19)
                if (supported) setProgress { v ->
                    lvl = v.coerceIn(MIN_LVL, 1f); Torch.setManualLevel(lvl); Store.update { it.copy(torchLvl = lvl) }; true
                }
            }
            .pointerInput(supported, rtl) {
                if (!supported || !Torch.hasFlash) return@pointerInput
                val c = Offset(size.width / 2f, size.height / 2f)
                val inner = 112.dp.toPx()
                val outer = size.width / 2f
                fun frac(p: Offset): Float {
                    val dx = (p.x - c.x) * (if (rtl) -1 else 1)
                    val deg = (Math.toDegrees(atan2((p.y - c.y).toDouble(), dx.toDouble())).toFloat() + 360f) % 360f
                    val rel = (deg - START + 360f) % 360f
                    val f = if (rel <= SWEEP) rel / SWEEP else if (rel < SWEEP + (360f - SWEEP) / 2) 1f else 0f
                    return f.coerceIn(MIN_LVL, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val d = (down.position - c).getDistance()
                    if (d < inner || d > outer) return@awaitEachGesture
                    down.consume()
                    dragging = true
                    var lastHw = -1
                    fun apply(p: Offset) {
                        lvl = frac(p)
                        val hw = Torch.levelFor(lvl)
                        if (hw != lastHw) { if (lastHw != -1) tick(false); lastHw = hw }
                        Torch.setManualLevel(lvl)
                    }
                    apply(down.position)
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) { ch.consume(); break }
                        ch.consume()
                        apply(ch.position)
                    }
                    dragging = false
                    Store.update { it.copy(torchLvl = lvl) }
                }
            }
            .drawBehind {
                val stroke = 10.dp.toPx()
                val r = size.minDimension / 2f - 22.dp.toPx()
                val tl = Offset(center.x - r, center.y - r)
                val sz = Size(r * 2, r * 2)
                if (on) drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = glow * shown.coerceAtLeast(0.35f)), Color.Transparent), radius = size.minDimension * 0.55f),
                    radius = size.minDimension * 0.55f,
                )
                scale(if (rtl) -1f else 1f, 1f) {
                    drawArc(w.track, START, SWEEP, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(
                        (if (supported && on) 1f else 0.45f).let { al -> Brush.linearGradient(listOf(w.a1.copy(alpha = al), w.a2.copy(alpha = al))) },
                        START, SWEEP * shown, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    // Ticks every 10% outside the track.
                    for (i in 0..10) {
                        val a = Math.toRadians((START + SWEEP * i / 10f).toDouble())
                        val r1 = r + stroke / 2 + 5.dp.toPx(); val r2 = r1 + (if (i % 5 == 0) 6.dp else 3.dp).toPx()
                        drawLine(
                            w.tx2.copy(alpha = if (i / 10f <= shown && supported) 0.7f else 0.3f),
                            Offset(center.x + r1 * cos(a).toFloat(), center.y + r1 * sin(a).toFloat()),
                            Offset(center.x + r2 * cos(a).toFloat(), center.y + r2 * sin(a).toFloat()),
                            strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round,
                        )
                    }
                    if (supported) {
                        // Glass knob at the current level.
                        val a = Math.toRadians((START + SWEEP * shown).toDouble())
                        val k = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                        val kr = (if (dragging) 17.dp else 14.dp).toPx()
                        drawCircle(Color.Black.copy(alpha = 0.18f), kr + 1.5.dp.toPx(), k + Offset(0f, 1.5.dp.toPx()))
                        drawCircle(Color.White, kr, k)
                        drawCircle(Brush.radialGradient(listOf(w.a1, w.a2), center = k, radius = kr * 0.55f), kr * 0.45f, k)
                        drawCircle(Color.Black.copy(alpha = 0.06f), kr, k, style = Stroke(1.dp.toPx()))
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
        // Percentage in the gap at the bottom of the arc.
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(WIcons.Sun, null, Modifier.size(16.dp), tint = if (on) w.acc else w.tx2)
            Spacer(Modifier.width(5.dp))
            T(pctTxt, 14.sp, FontWeight.Bold, if (on) w.acc else w.tx2)
        }
    }
}

private const val MIN_LVL = 0.05f
