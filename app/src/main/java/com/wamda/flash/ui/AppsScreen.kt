package com.wamda.flash.ui

import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.wamda.flash.R
import com.wamda.flash.core.Preset
import com.wamda.flash.core.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

data class AppInfo(val pkg: String, val label: String, val icon: ImageBitmap?)

internal var cachedApps: List<AppInfo>? = null

private fun Drawable.small(): ImageBitmap? = runCatching { toBitmap(96, 96).asImageBitmap() }.getOrNull()

@Composable
fun AppsScreen() {
    val w = LocalW.current
    val ctx = LocalContext.current
    val tick = rememberTick()
    val s by Store.flow.collectAsState()
    var q by rememberSaveable { mutableStateOf("") }
    val apps by produceState(cachedApps ?: emptyList()) {
        if (cachedApps == null) {
            value = withContext(Dispatchers.IO) {
                val pm = ctx.packageManager
                val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val coll = Collator.getInstance()
                pm.queryIntentActivities(launch, 0)
                    .map { it.activityInfo.applicationInfo }
                    .filter { it.packageName != ctx.packageName }
                    .distinctBy { it.packageName }
                    .map { AppInfo(it.packageName, it.loadLabel(pm).toString(), it.loadIcon(pm).small()) }
                    .sortedWith { a, b -> coll.compare(a.label, b.label) }
            }.also { cachedApps = it }
        }
    }
    val shown = remember(apps, q) { if (q.isBlank()) apps else apps.filter { it.label.contains(q.trim(), ignoreCase = true) } }
    val options = listOf("default") + Preset.entries.map { it.id }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = top + 16.dp, bottom = bottom + 120.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                ScreenTitle(stringResource(R.string.apps_title), stringResource(R.string.apps_sub))
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(15.dp)).background(w.chip).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(WIcons.Search, null, Modifier.size(18.dp), tint = w.tx2)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) T(stringResource(R.string.search), 15.sp, color = w.tx2)
                        BasicTextField(
                            q, { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            textStyle = Sys.copy(color = w.tx, fontSize = 15.sp), cursorBrush = SolidColor(w.acc),
                        )
                    }
                }
                val onCount = apps.count { s.apps.containsKey(it.pkg) }
                T(stringResource(R.string.enabled_of, onCount.toString(), apps.size.toString()), 13.sp, FontWeight.SemiBold, w.tx2, Modifier.padding(horizontal = 6.dp))
            }
        }
        itemsIndexed(shown, key = { _, a -> a.pkg }) { i, a ->
            val first = i == 0
            val last = i == shown.lastIndex
            val shape = RoundedCornerShape(
                topStart = if (first) 24.dp else 0.dp, topEnd = if (first) 24.dp else 0.dp,
                bottomStart = if (last) 24.dp else 0.dp, bottomEnd = if (last) 24.dp else 0.dp,
            )
            val choice = s.apps[a.pkg]
            val on = choice != null
            Column(Modifier.fillMaxWidth().clip(shape).background(w.card)) {
                if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(w.line))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).alpha(if (on) 1f else 0.6f)) {
                        a.icon?.let { Image(it, null, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))) }
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f).alpha(if (on) 1f else 0.6f)) {
                        T(a.label, 16.sp, FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.height(5.dp))
                        val cur = choice ?: "default"
                        Row(
                            Modifier.height(28.dp).clip(RoundedCornerShape(9.dp)).background(w.tint)
                                .clickable(role = Role.Button) {
                                    tick(false)
                                    val next = options[(options.indexOf(cur) + 1) % options.size]
                                    Store.update { st -> st.copy(apps = st.apps + (a.pkg to next)) }
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(WIcons.Bars, null, Modifier.size(13.dp), tint = w.acc)
                            Spacer(Modifier.width(6.dp))
                            T(
                                if (cur == "default") stringResource(R.string.same_as) else presetName(Preset.of(cur)),
                                12.5.sp, FontWeight.SemiBold, w.acc, maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    WSwitch(on, a.label) { v ->
                        Store.update { st -> st.copy(apps = if (v) st.apps + (a.pkg to (choice ?: "default")) else st.apps - a.pkg) }
                    }
                }
            }
            if (last) Box(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                T(stringResource(R.string.apps_note), 13.sp, color = w.tx2, modifier = Modifier.padding(horizontal = 6.dp), lineHeight = 19.sp)
            }
        }
    }
}
