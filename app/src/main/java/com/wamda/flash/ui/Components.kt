package com.wamda.flash.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun T(
    text: String, size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal,
    color: Color = LocalW.current.tx, modifier: Modifier = Modifier, lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE, textAlign: TextAlign? = null,
) = Text(text, modifier, color = color, fontSize = size, fontWeight = weight, style = Sys, lineHeight = lineHeight, maxLines = maxLines, textAlign = textAlign)

@Composable
fun WCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(18.dp), radius: Dp = 24.dp, content: @Composable ColumnScope.() -> Unit) {
    val w = LocalW.current
    val shape = RoundedCornerShape(radius)
    Column(
        modifier.fillMaxWidth().clip(shape).background(w.card).border(1.dp, w.line, shape).padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String) {
    T(text, 13.sp, FontWeight.SemiBold, LocalW.current.tx2, Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 2.dp))
}

@Composable
fun ScreenTitle(title: String, sub: String?) {
    Column(Modifier.padding(horizontal = 4.dp)) {
        T(title, 30.sp, FontWeight.Bold)
        if (sub != null) T(sub, 14.sp, color = LocalW.current.tx2, modifier = Modifier.padding(top = 6.dp), lineHeight = 21.sp)
    }
}

@Composable
fun GradButton(text: String, icon: ImageVector?, modifier: Modifier = Modifier, height: Dp = 50.dp, onClick: () -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    Row(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(16.dp)).background(w.grad)
            .clickable(role = Role.Button) { tick(true); onClick() },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = w.onGrad); Spacer(Modifier.width(8.dp)) }
        T(text, 16.sp, FontWeight.Bold, w.onGrad)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null, height: Dp = 48.dp, onClick: () -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier.fillMaxWidth().height(height).clip(shape).background(w.chip).border(1.dp, w.line, shape)
            .clickable(role = Role.Button) { tick(false); onClick() },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(8.dp)) }
        T(text, 15.sp, FontWeight.SemiBold)
    }
}

/** iOS 7 style switch: white round knob, soft shadow, accent-gradient track. Mirrors in RTL. */
@Composable
fun WSwitch(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow), label = "knob")
    val fill by animateFloatAsState(if (checked) 1f else 0f, tween(180), label = "fill")
    Box(
        Modifier.size(51.dp, 31.dp).clip(RoundedCornerShape(16.dp)).background(w.track)
            .toggleable(checked, role = Role.Switch, interactionSource = remember { MutableInteractionSource() }, indication = null) {
                tick(false); onChange(it)
            }
            .semantics { contentDescription = label },
    ) {
        Box(Modifier.matchParentSize().background(w.grad, alpha = fill))
        Box(
            Modifier.padding(2.dp).offset { androidx.compose.ui.unit.IntOffset(x.roundToPx(), 0) }.size(27.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Color.White)
        )
    }
}

/**
 * Apple-style slider: thin track, white knob. While dragging, the knob grows into a clear glass
 * lens that magnifies the track beneath it, then shrinks back. Mirrors in RTL.
 */
@Composable
fun WSlider(
    value: Float, min: Float, max: Float, step: Float, label: String, valueText: String,
    enabled: Boolean = true, onChange: (Float) -> Unit,
) {
    val w = LocalW.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tick = rememberTick()
    var dragging by remember { mutableStateOf(false) }
    val lens by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 500f), label = "lens")
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val density = LocalDensity.current
    val knobR = with(density) { 13.dp.toPx() }
    val trackH = with(density) { 4.dp.toPx() }
    val frac = ((value - min) / (max - min)).coerceIn(0f, 1f)
    val steps = ((max - min) / step).roundToInt() - 1

    fun snap(v: Float) = (min + ((v - min) / step).roundToInt() * step).coerceIn(min, max)

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            T(label, 15.sp, modifier = Modifier.weight(1f), color = if (enabled) w.tx else w.tx2)
            T(valueText, 14.sp, FontWeight.Bold, if (enabled) w.acc else w.tx2)
        }
        Canvas(
            Modifier.fillMaxWidth().height(44.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(value, min..max, steps.coerceAtLeast(0))
                    if (enabled) setProgress { t -> change(snap(t)); true }
                }
                .pointerInput(enabled, min, max, step, rtl) {
                    if (!enabled) return@pointerInput
                    fun at(x: Float) {
                        val span = size.width - 2 * knobR
                        var f = ((x - knobR) / span).coerceIn(0f, 1f)
                        if (rtl) f = 1f - f
                        val v = snap(min + f * (max - min))
                        if (abs(v - cur) > step / 1000f) { tick(false); change(v) }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        dragging = true
                        at(down.position.x)
                        drag(down.id) { at(it.position.x); it.consume() }
                        dragging = false
                    }
                },
        ) {
            val cy = size.height / 2
            val span = size.width - 2 * knobR
            val kx = if (rtl) size.width - knobR - frac * span else knobR + frac * span
            val startX = if (rtl) size.width - knobR else knobR
            val fillBrush = Brush.horizontalGradient(listOf(w.a1, w.a2), startX = minOf(startX, kx), endX = maxOf(startX, kx) + 1f)

            fun drawTrack() {
                drawRoundRect(w.track, Offset(knobR, cy - trackH / 2), Size(span, trackH), CornerRadius(trackH / 2))
                if (enabled) drawRoundRect(
                    fillBrush, Offset(minOf(startX, kx), cy - trackH / 2), Size(abs(kx - startX), trackH), CornerRadius(trackH / 2),
                )
            }
            drawTrack()

            val r = knobR * (1f + 0.6f * lens)
            // soft shadow
            drawCircle(Color.Black.copy(alpha = 0.10f + 0.06f * lens), r + 1.5f, Offset(kx, cy + 2.5f))
            if (lens < 0.02f) {
                drawCircle(if (enabled) Color.White else w.chip, r, Offset(kx, cy))
                drawCircle(Color.Black.copy(alpha = 0.05f), r, Offset(kx, cy), style = Stroke(1f))
            } else {
                // Clear glass: a light white body, then the magnified track inside, then a bright rim.
                val body = Color.White.copy(alpha = 1f - 0.78f * lens)
                drawCircle(body, r, Offset(kx, cy))
                val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(kx, cy), r - 1f)) }
                clipPath(clip) {
                    withTransform({ scale(1f + 0.6f * lens, 1f + 0.6f * lens, Offset(kx, cy)) }) { drawTrack() }
                }
                drawCircle(Color.White.copy(alpha = 0.9f), r, Offset(kx, cy), style = Stroke(1.4f))
                drawArc(
                    Color.White.copy(alpha = 0.85f * lens), 200f, 140f, false,
                    Offset(kx - r * 0.72f, cy - r * 0.72f), Size(r * 1.44f, r * 1.44f), style = Stroke(2f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/** Small mark of the app icon: flash lens inside a rhythm ring. */
@Composable
fun AppMark(size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316))), size = this.size, cornerRadius = CornerRadius(s * 0.24f))
        val u = s / 100f
        drawCircle(
            Color.White, 30 * u, center,
            style = Stroke(6 * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18 * u, 9 * u, 4 * u, 9 * u, 18 * u, 9 * u, 4 * u, 30 * u))),
        )
        drawCircle(Color.White, 12 * u, center)
    }
}

data class NavItem(val label: String, val icon: ImageVector)

/**
 * Floating glass tab bar: light blur of the content behind, faint tint, bright rim on top,
 * soft light along the bottom edge, and a highlight that slides to the active tab.
 */
@Composable
fun GlassNav(items: List<NavItem>, selected: Int, haze: HazeState, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    val shape = RoundedCornerShape(35.dp)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(70.dp)
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
            .clip(shape)
            .hazeEffect(haze, HazeStyle(backgroundColor = w.bg, tint = HazeTint(w.glass), blurRadius = 22.dp, noiseFactor = 0f, fallbackTint = HazeTint(w.bg.copy(alpha = 0.95f))))
            .border(1.dp, w.line, shape)
            .drawWithContent {
                drawContent()
                // bright rim along the top
                drawRoundRect(
                    Brush.verticalGradient(0f to w.rim, 0.06f to Color.Transparent),
                    cornerRadius = CornerRadius(size.height / 2), style = Stroke(1.5.dp.toPx()),
                )
                // soft light at the bottom edge
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = if (w.dark) 0.05f else 0.35f)), startY = size.height * 0.6f, endY = size.height),
                )
            }
            .padding(6.dp),
    ) {
        val tabW = maxWidth / items.size
        val x by animateDpAsState(tabW * selected, spring(dampingRatio = 0.72f, stiffness = 420f), label = "pill")
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(x.roundToPx(), 0) }.width(tabW).fillMaxHeight().clip(RoundedCornerShape(29.dp)).background(w.tint)
                .border(0.5.dp, Color.White.copy(alpha = if (w.dark) 0.08f else 0.5f), RoundedCornerShape(29.dp))
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            items.forEachIndexed { i, it ->
                val active = i == selected
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(29.dp))
                        .clickable(role = Role.Tab) { if (!active) { tick(false); onSelect(i) } },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    val c = if (active) w.acc else w.tx2
                    Icon(it.icon, null, Modifier.size(24.dp), tint = c)
                    Spacer(Modifier.height(3.dp))
                    T(it.label, 11.sp, FontWeight.SemiBold, c, maxLines = 1)
                }
            }
        }
    }
}
