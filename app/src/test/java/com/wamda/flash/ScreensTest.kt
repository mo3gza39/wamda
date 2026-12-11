package com.wamda.flash

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import com.android.resources.ScreenOrientation
import com.wamda.flash.core.Torch
import com.wamda.flash.core.Preset
import com.wamda.flash.core.Pattern
import com.wamda.flash.core.Settings
import com.wamda.flash.core.Store
import com.wamda.flash.ui.AppInfo
import com.wamda.flash.ui.AppsScreen
import com.wamda.flash.ui.GlassNav
import com.wamda.flash.ui.HomeScreen
import com.wamda.flash.ui.LocalW
import com.wamda.flash.ui.NavItem
import com.wamda.flash.ui.PatternScreen
import com.wamda.flash.ui.SettingsScreen
import com.wamda.flash.ui.WIcons
import com.wamda.flash.ui.WamdaTheme
import com.wamda.flash.ui.cachedApps
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Renders every screen in Arabic/English x light/dark, at the Honor 400's size and a tall size for scrolling content. */
@RunWith(Parameterized::class)
class ScreensTest(private val lang: String, private val dark: Boolean, private val tall: Boolean) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}-{1}-{2}")
        fun params() = listOf("ar", "en").flatMap { l -> listOf(false, true).flatMap { d -> listOf(false, true).map { t -> arrayOf(l, d, t) } } }
    }

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenHeight = if (tall) 6000 else 2700, screenWidth = 1224, xdpi = 460, ydpi = 460,
            orientation = ScreenOrientation.PORTRAIT, nightMode = if (dark) NightMode.NIGHT else NightMode.NOTNIGHT,
            locale = lang, density = com.android.resources.Density.XXHIGH,
            layoutDirection = if (lang == "ar") com.android.resources.LayoutDirection.RTL else com.android.resources.LayoutDirection.LTR,
        ),
        maxPercentDifference = 1.0,
    )

    private fun fakeIcon(c: Int) = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also {
        Canvas(it).drawRoundRect(0f, 0f, 96f, 96f, 24f, 24f, Paint().apply { color = c })
    }.asImageBitmap()

    private fun shot(tab: Int, content: @Composable () -> Unit) {
        Torch.camId = "0"; Torch.maxLevel = 5
        cachedApps = listOf(
            AppInfo("com.whatsapp", if (lang == "ar") "واتساب" else "WhatsApp", fakeIcon(0xFF15803D.toInt())),
            AppInfo("com.google.android.apps.messaging", if (lang == "ar") "الرسائل" else "Messages", fakeIcon(0xFF2563EB.toInt())),
            AppInfo("com.google.android.gm", "Gmail", fakeIcon(0xFFC2410C.toInt())),
            AppInfo("org.telegram.messenger", if (lang == "ar") "تيليجرام" else "Telegram", fakeIcon(0xFF0369A1.toInt())),
            AppInfo("com.instagram.android", if (lang == "ar") "إنستجرام" else "Instagram", fakeIcon(0xFFBE185D.toInt())),
            AppInfo("com.facebook.katana", if (lang == "ar") "فيسبوك" else "Facebook", fakeIcon(0xFF1D4ED8.toInt())),
            AppInfo("com.hihonor.calendar", if (lang == "ar") "التقويم" else "Calendar", fakeIcon(0xFF7C3AED.toInt())),
        )
        paparazzi.snapshot {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    if (lang == "ar") androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
            WamdaTheme {
                val haze = rememberHazeState()
                Box(Modifier.fillMaxSize().background(LocalW.current.bg)) {
                    Box(Modifier.fillMaxSize().hazeSource(haze)) { content() }
                    GlassNav(
                        listOf(
                            NavItem(stringResource(R.string.tab_home), WIcons.Torch),
                            NavItem(stringResource(R.string.tab_pattern), WIcons.Bars),
                            NavItem(stringResource(R.string.tab_apps), WIcons.Apps),
                            NavItem(stringResource(R.string.tab_settings), WIcons.Sliders),
                        ),
                        tab, haze, Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                    ) {}
                }
            }
            }
        }
    }

    @Test fun home() = shot(0) { HomeScreen(listenerOk = true) {} }
    @Test fun homeOn() { Torch.manualOn.value = true; try { shot(0) { HomeScreen(listenerOk = false) {} } } finally { Torch.manualOn.value = false } }
    @Test fun homeDim() {
        Torch.manualOn.value = true; Store.setForTest(Settings(torchLvl = 0.6f))
        try { shot(0) { HomeScreen(listenerOk = true) {} } } finally { Torch.manualOn.value = false; Store.setForTest(Settings()) }
    }
    @Test fun patternApple() {
        Store.setForTest(Settings(callPat = Pattern.DEFAULT_CALL.withPreset(Preset.APPLE, true)))
        try { shot(1) { PatternScreen("call") {} } } finally { Store.setForTest(Settings()) }
    }
    @Test fun patternCall() = shot(1) { PatternScreen("call") {} }
    @Test fun patternNotif() = shot(1) { PatternScreen("notif") {} }
    @Test fun apps() = shot(2) { AppsScreen() }
    @Test fun settings() = shot(3) {
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = object : androidx.activity.result.ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: androidx.activity.result.contract.ActivityResultContract<I, O>, input: I, options: androidx.core.app.ActivityOptionsCompat?) {}
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) { SettingsScreen(0) }
    }
}
