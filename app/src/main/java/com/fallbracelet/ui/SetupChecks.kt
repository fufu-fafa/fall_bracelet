package com.fallbracelet.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.app.NotificationManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fallbracelet.manager
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Tokens
import kotlinx.coroutines.delay

/** Something that stops alerts getting out, with the fix if the app can offer one. */
data class SetupProblem(val text: String, val fixLabel: String? = null, val fix: ((Context) -> Unit)? = null)

/** What the wearer phone last learned from the relay. */
data class RelayHealth(val url: String, val registered: Boolean, val error: String?, val caregivers: Int?)

fun setupProblems(context: Context, relay: RelayHealth?): List<SetupProblem> = buildList {
    if (relay != null && !context.manager.canConnect()) {
        add(SetupProblem("Izin Perangkat di sekitar nonaktif sehingga aplikasi tidak dapat menjangkau gelang.", "Buka pengaturan aplikasi", ::openAppSettings))
    }
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        add(SetupProblem("Notifikasi nonaktif sehingga alarm tidak akan muncul di ponsel ini.", "Aktifkan notifikasi", ::openNotificationSettings))
    }
    val power = context.getSystemService(PowerManager::class.java)
    if (!power.isIgnoringBatteryOptimizations(context.packageName)) {
        add(SetupProblem("Optimasi baterai dapat menghentikan aplikasi di latar belakang sehingga peringatan dapat terlewat.", "Izinkan berjalan di latar belakang", ::requestBatteryExemption))
    }
    if (Build.VERSION.SDK_INT >= 34 && !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) {
        add(SetupProblem("Alarm layar penuh diblokir sehingga kejadian jatuh hanya akan muncul sebagai notifikasi.", "Izinkan alarm layar penuh", ::openFullScreenSettings))
    }
    if (!hasInternet(context)) {
        add(SetupProblem("Tidak ada koneksi internet sehingga peringatan tidak dapat sampai ke pendamping."))
    }
    when {
        relay == null -> Unit // caregiver phone: its own status card covers the relay
        relay.url.isBlank() -> add(SetupProblem("Alamat relay belum diatur di Pengaturan sehingga peringatan hanya tersimpan di ponsel ini."))
        relay.error != null -> add(SetupProblem("Relay tidak dapat dijangkau (${relay.error}). Kejadian disimpan di ponsel ini dan akan dikirim setelah relay tersedia kembali."))
        !relay.registered -> add(SetupProblem("Menghubungkan ke relay…"))
        relay.caregivers == 0 -> add(SetupProblem("Belum ada pendamping yang tertaut sehingga tidak ada orang lain yang menerima peringatan. Silakan undang pendamping di Pengaturan."))
    }
}

private fun openFullScreenSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
    }.onFailure { openAppSettings(context) }
}

private fun hasInternet(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

// The whole point of the app is to run in the background, which is the permitted use case.
@SuppressLint("BatteryLife")
private fun requestBatteryExemption(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
    runCatching { context.startActivity(intent) }
        .onFailure { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
}

private fun openAppSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
}

/** Lists what stops alerts getting out (APP-10). Re-checked on resume and every 15 s. Null relay = caregiver phone. */
@Composable
fun SetupWarnings(relay: RelayHealth?) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) { delay(15_000); tick++ }
    }
    val problems = remember(tick, relay) { setupProblems(context, relay) }
    if (problems.isEmpty()) return

    Card(background = Tokens.WrongBg, border = Tokens.Wrong) {
        SectionLabel("Peringatan mungkin tidak terkirim")
        problems.forEachIndexed { i, p ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Text(p.text, style = MaterialTheme.typography.bodyMedium)
            if (p.fix != null) {
                OutlinedButton(onClick = { p.fix.invoke(context) }) { Text(p.fixLabel ?: "Perbaiki") }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Peringatan ini akan hilang dengan sendirinya setelah masalah diperbaiki.", color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall)
    }
}
