package com.wamda.flash.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.wamda.flash.R
import com.wamda.flash.core.Store
import com.wamda.flash.core.Torch
import com.wamda.flash.service.AlertListener
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

object Perms {
    private inline fun safe(f: () -> Boolean) = try { f() } catch (_: Throwable) { false }
    fun listener(ctx: Context) = safe { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName) }
    fun phone(ctx: Context) = safe { ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED }
    fun battery(ctx: Context) = safe { ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName) }

    fun openListener(ctx: Context) {
        val cn = ComponentName(ctx, AlertListener::class.java)
        val tries = buildList {
            if (Build.VERSION.SDK_INT >= 30) add(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, cn.flattenToString())
            )
            add(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        start(ctx, tries)
    }

    @SuppressLint("BatteryLife")
    fun openBattery(ctx: Context) = start(
        ctx, listOf(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${ctx.packageName}".toUri()),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        )
    )

    /** Honor / Huawei "App launch" manager, then the app's own info page as a fallback. */
    fun openHonor(ctx: Context) = start(
        ctx, listOf(
            Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
            Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.optimize.process.ProtectActivity")),
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
            appInfo(ctx),
        )
    )

    fun appInfo(ctx: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${ctx.packageName}".toUri())

    private fun start(ctx: Context, tries: List<Intent>) {
        for (i in tries) {
            try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
        }
    }
}

private fun fmtTime(min: Int): String =
    LocalTime.of(min / 60, min % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    SectionLabel(title)
    WCard(padding = PaddingValues(0.dp), radius = 22.dp) { content() }
}

@Composable
private fun Sep() = Box(Modifier.fillMaxWidth().height(1.dp).background(LocalW.current.line))

@Composable
private fun RowBase(label: String, sub: String? = null, trailing: @Composable () -> Unit) {
    val w = LocalW.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(label, 15.5.sp)
            if (sub != null) T(sub, 13.sp, color = w.tx2, modifier = Modifier.padding(top = 3.dp), lineHeight = 18.sp)
        }
        Spacer(Modifier.width(14.dp))
        trailing()
    }
}

@Composable
private fun SwitchRow(label: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) =
    RowBase(label, sub) { WSwitch(checked, label, onChange) }

@Composable
private fun StatusRow(label: String, sub: String?, ok: Boolean, action: String, onAction: () -> Unit) {
    val w = LocalW.current
    val tick = rememberTick()
    RowBase(label, if (ok) null else sub) {
        if (ok) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(WIcons.Check, null, Modifier.size(18.dp), tint = w.acc)
            Spacer(Modifier.width(6.dp))
            T(stringResource(R.string.granted), 13.5.sp, FontWeight.SemiBold, w.acc)
        } else Box(
            Modifier.height(34.dp).clip(RoundedCornerShape(11.dp)).background(w.grad)
                .clickable(role = Role.Button) { tick(true); onAction() }.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { T(action, 14.sp, FontWeight.Bold, w.onGrad) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(resumeTick: Int) {
    val w = LocalW.current
    val ctx = LocalContext.current
    val tick = rememberTick()
    val s by Store.flow.collectAsState()
    var picking by remember { mutableStateOf<String?>(null) }
    val phoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Re-read permission state whenever the app comes back to the front.
    val listenerOk = remember(resumeTick) { Perms.listener(ctx) }
    val phoneOk = remember(resumeTick) { Perms.phone(ctx) }
    val batteryOk = remember(resumeTick) { Perms.battery(ctx) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 16.dp).navigationBarsPadding().padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        T(stringResource(R.string.set_title), 30.sp, FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp))

        Group(stringResource(R.string.g_alerts)) {
            SwitchRow(stringResource(R.string.s_calls), null, s.calls) { v -> Store.update { it.copy(calls = v) } }
            Sep()
            SwitchRow(stringResource(R.string.s_notifs), null, s.notifs) { v -> Store.update { it.copy(notifs = v) } }
        }

        SectionLabel(stringResource(R.string.g_when))
        WCard(padding = PaddingValues(14.dp), radius = 22.dp) {
            T(stringResource(R.string.when_sub), 13.sp, color = w.tx2, modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf(
                    Triple(R.string.m_ring, s.ring) { v: Boolean -> Store.update { it.copy(ring = v) } },
                    Triple(R.string.m_vib, s.vib) { v: Boolean -> Store.update { it.copy(vib = v) } },
                    Triple(R.string.m_sil, s.sil) { v: Boolean -> Store.update { it.copy(sil = v) } },
                )
                val count = modes.count { it.second }
                modes.forEach { (label, on, set) ->
                    val shape = RoundedCornerShape(13.dp)
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(shape)
                            .background(if (on) w.tint else w.chip)
                            .border(if (on) 1.5.dp else 1.dp, if (on) w.a1 else w.line, shape)
                            .clickable(role = Role.Checkbox) { if (!(on && count == 1)) { tick(false); set(!on) } }
                            .semantics { selected = on },
                        contentAlignment = Alignment.Center,
                    ) { T(stringResource(label), 14.5.sp, FontWeight.SemiBold, if (on) w.acc else w.tx2) }
                }
            }
        }

        Group(stringResource(R.string.g_cond)) {
            SwitchRow(stringResource(R.string.quiet), stringResource(R.string.quiet_sub), s.quiet) { v -> Store.update { it.copy(quiet = v) } }
            if (s.quiet) Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("from" to (R.string.from to s.qFrom), "to" to (R.string.to to s.qTo)).forEach { (k, v) ->
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier.weight(1f).height(52.dp).clip(shape).background(w.chip).border(1.dp, w.line, shape)
                            .clickable(role = Role.Button) { tick(false); picking = k },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        T(stringResource(v.first), 12.sp, color = w.tx2)
                        T(fmtTime(v.second), 15.sp, FontWeight.Bold)
                    }
                }
            }
            Sep()
            SwitchRow(stringResource(R.string.screen), stringResource(R.string.screen_sub), s.screen) { v -> Store.update { it.copy(screen = v) } }
            Sep()
            SwitchRow(stringResource(R.string.batt), stringResource(R.string.batt_sub), s.batt) { v -> Store.update { it.copy(batt = v) } }
            if (s.batt) Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                WSlider(s.battLvl.toFloat(), 5f, 50f, 5f, stringResource(R.string.batt_lbl), "${s.battLvl}%") { v ->
                    Store.update { it.copy(battLvl = v.toInt()) }
                }
            }
        }

        Group(stringResource(R.string.g_torch)) {
            SwitchRow(stringResource(R.string.auto_off), stringResource(R.string.auto_off_sub), s.autoOff) { v -> Store.update { it.copy(autoOff = v) } }
        }
        Group(stringResource(R.string.g_feel)) {
            SwitchRow(stringResource(R.string.haptics), null, s.haptics) { v -> Store.update { it.copy(haptics = v) } }
        }

        Group(stringResource(R.string.g_perm)) {
            StatusRow(stringResource(R.string.p_notif), stringResource(R.string.p_notif_sub), listenerOk, stringResource(R.string.allow)) { Perms.openListener(ctx) }
            Sep()
            StatusRow(stringResource(R.string.p_phone), null, phoneOk, stringResource(R.string.allow)) { phoneLauncher.launch(Manifest.permission.READ_PHONE_STATE) }
            Sep()
            RowBase(stringResource(R.string.p_flash)) {
                if (Torch.hasFlash) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(WIcons.Check, null, Modifier.size(18.dp), tint = w.acc)
                    Spacer(Modifier.width(6.dp))
                    T(stringResource(R.string.granted), 13.5.sp, FontWeight.SemiBold, w.acc)
                } else T(stringResource(R.string.missing), 13.5.sp, color = w.tx2)
            }
            Sep()
            StatusRow(stringResource(R.string.p_battery), stringResource(R.string.p_battery_sub), batteryOk, stringResource(R.string.allow)) { Perms.openBattery(ctx) }
            Sep()
            StatusRow(stringResource(R.string.p_honor), stringResource(R.string.p_honor_sub), false, stringResource(R.string.open)) { Perms.openHonor(ctx) }
        }

        Group(stringResource(R.string.g_about)) {
            RowBase(stringResource(R.string.lang_theme)) { T(stringResource(R.string.follow_sys), 14.sp, color = w.tx2) }
            Sep()
            RowBase(stringResource(R.string.version)) { T(appVersion(ctx), 14.sp, color = w.tx2) }
        }
        Group(stringResource(R.string.g_dev)) { DevCard() }
        T(stringResource(R.string.about_line), 13.sp, color = w.tx2, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp), lineHeight = 20.sp)
    }

    picking?.let { which ->
        val init = if (which == "from") s.qFrom else s.qTo
        val st = rememberTimePickerState(init / 60, init % 60)
        AlertDialog(
            onDismissRequest = { picking = null },
            containerColor = w.card,
            confirmButton = {
                TextButton({
                    val m = st.hour * 60 + st.minute
                    Store.update { if (which == "from") it.copy(qFrom = m) else it.copy(qTo = m) }
                    picking = null
                }) { T(stringResource(R.string.ok), 15.sp, FontWeight.Bold, w.acc) }
            },
            dismissButton = { TextButton({ picking = null }) { T(stringResource(R.string.cancel), 15.sp, color = w.tx2) } },
            text = {
                TimePicker(
                    st,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = w.chip, selectorColor = w.a1, containerColor = w.card,
                        periodSelectorSelectedContainerColor = w.tint, periodSelectorSelectedContentColor = w.acc,
                        periodSelectorUnselectedContentColor = w.tx2, periodSelectorBorderColor = w.line,
                        timeSelectorSelectedContainerColor = w.tint, timeSelectorSelectedContentColor = w.acc,
                        timeSelectorUnselectedContainerColor = w.chip, timeSelectorUnselectedContentColor = w.tx,
                        clockDialSelectedContentColor = w.onGrad, clockDialUnselectedContentColor = w.tx,
                    ),
                )
            },
        )
    }
}

private fun appVersion(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.1"

private const val DEV_NAME = "mo3gza39"
private const val DEV_URL = "https://github.com/mo3gza39"

/** The developer's signature card, the same one used in FluxLimiter's About page. */
@Composable
private fun DevCard() {
    val w = LocalW.current
    val ctx = LocalContext.current
    val tick = rememberTick()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) {
            tick(false)
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, DEV_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(15.dp)
        Image(
            painterResource(R.drawable.dev_avatar), null,
            Modifier.size(52.dp).clip(shape).border(1.5.dp, w.grad, shape),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            T(DEV_NAME, 17.sp, FontWeight.Bold)
            T(stringResource(R.string.dev_role), 13.sp, color = w.tx2, modifier = Modifier.padding(top = 2.dp))
        }
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).background(w.tint).padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            T(stringResource(R.string.dev_profile), 13.sp, FontWeight.SemiBold, w.acc)
            Spacer(Modifier.width(5.dp))
            Icon(WIcons.Out, null, Modifier.size(15.dp), tint = w.acc)
        }
    }
}
