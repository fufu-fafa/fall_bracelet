package com.fallbracelet.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.HorizontalDivider
import com.fallbracelet.ui.theme.Type
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.fallbracelet.ble.FoundDevice
import com.fallbracelet.data.AppMode
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Mono
import com.fallbracelet.ui.theme.Tokens

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Beranda", Icons.Outlined.Home),
    Events("Riwayat", Icons.AutoMirrored.Outlined.List),
    Live("Live", Icons.Outlined.PlayArrow),
    Settings("Pengaturan", Icons.Outlined.Settings),
}

@Composable
fun App(vm: AppViewModel, enableBluetooth: () -> Unit) {
    val settings by vm.settings.collectAsState()
    when (settings.mode) {
        null -> { ModeScreen(vm::setMode); return }
        AppMode.CAREGIVER -> { CaregiverScreen(vm); return }
        AppMode.WEARER -> Unit
    }
    if (settings.deviceAddress == null) {
        PairScreen(vm, enableBluetooth)
        return
    }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    Scaffold(
        containerColor = Tokens.Bg,
        topBar = { AppBar() },
        bottomBar = {
          Column {
            HorizontalDivider(color = Tokens.Line)
            NavigationBar(containerColor = Tokens.Bg, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label, style = Type.Label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Tokens.Accent,
                            selectedTextColor = Tokens.Accent,
                            indicatorColor = Tokens.AccentSoft,
                            unselectedIconColor = Tokens.Muted,
                            unselectedTextColor = Tokens.Muted,
                        ),
                    )
                }
            }
          }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                Tab.Home -> HomeScreen(vm)
                Tab.Events -> EventsScreen(vm)
                Tab.Live -> LiveScreen(vm)
                Tab.Settings -> SettingsScreen(vm)
            }
        }
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, eyebrow: String? = null) {
    Column(Modifier.padding(start = Tokens.Gutter, end = Tokens.Gutter, top = 12.dp, bottom = 18.dp)) {
        if (eyebrow != null) Eyebrow(eyebrow)
        Text(title, style = Type.H2, color = Tokens.Text)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = Tokens.Muted, style = Type.Body)
        }
    }
}

@Composable
private fun PairScreen(vm: AppViewModel, enableBluetooth: () -> Unit) {
    val found by vm.found.collectAsState()
    val error by vm.scanError.collectAsState()
    DisposableEffect(Unit) {
        vm.startScan()
        onDispose { vm.stopScan() }
    }
    Scaffold(containerColor = Tokens.Bg, topBar = { AppBar() }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            ScreenTitle("Pasangkan gelang", "Nyalakan gelang (tekan dan tahan tombol selama 3 detik), lalu dekatkan ke ponsel.", eyebrow = "Langkah 1")
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Tokens.Gutter),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (error != null) item {
                    Banner(Tone.Warn, error!!) {
                        Text("Aktifkan Bluetooth dan berikan izin akses Perangkat di sekitar.", color = Tokens.Soft, style = Type.Label)
                        Spacer(Modifier.size(12.dp))
                        PrimaryButton(onClick = enableBluetooth) { Text("Aktifkan Bluetooth") }
                    }
                }
                if (found.isEmpty() && error == null) item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Tokens.Accent)
                        Spacer(Modifier.size(12.dp))
                        Text("Mencari gelang di sekitar…", color = Tokens.Muted)
                    }
                }
                items(found, key = { it.address }) { d -> DeviceRow(d) { vm.pair(d) } }
            }
            Column(Modifier.padding(Tokens.Gutter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(onClick = vm::startScan, modifier = Modifier.fillMaxWidth()) {
                    Text("Cari kembali")
                }
                // Nothing is paired yet, so there's nothing to confirm before switching.
                TextButton(onClick = { vm.setMode(AppMode.CAREGIVER) }, modifier = Modifier.fillMaxWidth().height(Tokens.TouchMin)) {
                    Text("Gunakan ponsel ini sebagai pendamping", color = Tokens.Accent, style = Type.Label)
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(d: FoundDevice, onClick: () -> Unit) {
    Card(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.name, style = Type.Title, color = Tokens.Text)
                Spacer(Modifier.height(4.dp))
                Text("${d.address} · ${d.rssi} dBm", color = Tokens.Muted, style = Type.Code.copy(fontSize = Type.Caption.fontSize))
            }
            Spacer(Modifier.size(12.dp))
            PrimaryButton(onClick = onClick) { Text("Pasangkan") }
        }
    }
}
