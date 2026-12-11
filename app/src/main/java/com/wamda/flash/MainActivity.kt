package com.wamda.flash

import android.content.ComponentName
import android.os.Bundle
import android.service.notification.NotificationListenerService
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wamda.flash.service.AlertListener
import com.wamda.flash.ui.AppsScreen
import com.wamda.flash.ui.GlassNav
import com.wamda.flash.ui.HomeScreen
import com.wamda.flash.ui.LocalW
import com.wamda.flash.ui.NavItem
import com.wamda.flash.ui.PatternScreen
import com.wamda.flash.ui.Perms
import com.wamda.flash.ui.SettingsScreen
import com.wamda.flash.ui.WIcons
import com.wamda.flash.ui.WamdaTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WamdaTheme {
                val w = LocalW.current
                val ctx = LocalContext.current
                var tab by rememberSaveable { mutableIntStateOf(0) }
                // Kept here so it survives switching tabs.
                var kind by rememberSaveable { mutableStateOf("call") }
                val haze = rememberHazeState()
                val listenerOk = remember(resumeTick) { Perms.listener(ctx) }
                BackHandler(enabled = tab != 0) { tab = 0 }

                Box(Modifier.fillMaxSize().background(w.bg)) {
                    Box(Modifier.fillMaxSize().hazeSource(haze)) {
                        AnimatedContent(tab, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "tab") { t ->
                            when (t) {
                                0 -> HomeScreen(listenerOk) { tab = 3 }
                                1 -> PatternScreen(kind) { kind = it }
                                2 -> AppsScreen()
                                else -> SettingsScreen(resumeTick)
                            }
                        }
                    }
                    GlassNav(
                        listOf(
                            NavItem(stringResource(R.string.tab_home), WIcons.Torch),
                            NavItem(stringResource(R.string.tab_pattern), WIcons.Bars),
                            NavItem(stringResource(R.string.tab_apps), WIcons.Apps),
                            NavItem(stringResource(R.string.tab_settings), WIcons.Sliders),
                        ),
                        tab, haze,
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                    ) { tab = it }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        // If access is granted but the system has not bound the listener yet, ask it to.
        if (Perms.listener(this) && !AlertListener.connected) {
            runCatching { NotificationListenerService.requestRebind(ComponentName(this, AlertListener::class.java)) }
        }
    }
}
