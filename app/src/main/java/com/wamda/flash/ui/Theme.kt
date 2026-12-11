package com.wamda.flash.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.wamda.flash.core.Store

/** Amber: the colour of warm light. Dark mode is plain matte black; colour lives only in accents. */
data class WColors(
    val dark: Boolean,
    val bg: Color, val card: Color, val line: Color,
    val tx: Color, val tx2: Color, val acc: Color,
    val a1: Color, val a2: Color, val track: Color,
    val glass: Color, val rim: Color, val chip: Color, val tint: Color,
) {
    val onGrad = Color(0xFF231505)
    val grad get() = Brush.linearGradient(listOf(a1, a2))
}

val LightW = WColors(
    dark = false,
    bg = Color(0xFFFBF8F2), card = Color.White, line = Color(0x1C46300A),
    tx = Color(0xFF1E1912), tx2 = Color(0xFF665E52), acc = Color(0xFFB45309),
    a1 = Color(0xFFF59E0B), a2 = Color(0xFFF97316), track = Color(0xFFE6E0D6),
    glass = Color(0xBDFFFFFF), rim = Color(0xF2FFFFFF), chip = Color(0xFFF3EEE5), tint = Color(0x1FF59E0B),
)

val DarkW = WColors(
    dark = true,
    bg = Color(0xFF0D0D0D), card = Color(0xFF161616), line = Color(0x17FFFFFF),
    tx = Color(0xFFEDEDED), tx2 = Color(0xFFA3A3A3), acc = Color(0xFFFBBF24),
    a1 = Color(0xFFFBBF24), a2 = Color(0xFFFB923C), track = Color(0xFF2C2C2C),
    glass = Color(0xB31C1C1C), rim = Color(0x38FFFFFF), chip = Color(0xFF1F1F1F), tint = Color(0x1FFBBF24),
)

val LocalW = staticCompositionLocalOf { LightW }

/** The device's own font everywhere. */
val Sys = TextStyle(fontFamily = FontFamily.Default)

@Composable
fun WamdaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalW provides if (isSystemInDarkTheme()) DarkW else LightW, content = content)
}

/** Light haptic tick, unless the user turned haptics off. */
@Composable
fun rememberTick(): (strong: Boolean) -> Unit {
    val view = LocalView.current
    val s by Store.flow.collectAsState()
    return { strong ->
        if (s.haptics) view.performHapticFeedback(
            if (strong) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
        )
    }
}
