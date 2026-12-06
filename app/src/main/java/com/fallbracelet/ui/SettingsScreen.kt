package com.fallbracelet.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fallbracelet.ble.BraceletConfig
import com.fallbracelet.ble.Command
import com.fallbracelet.ble.LinkState
import com.fallbracelet.data.AppMode
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Mono
import com.fallbracelet.ui.theme.Tokens

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val link by vm.link.collectAsState()
    val config by vm.config.collectAsState()
    val saveResult by vm.saveResult.collectAsState()
    val connected = link == LinkState.CONNECTED

    Column(Modifier.verticalScroll(rememberScrollState())) {
        ScreenTitle("Pengaturan")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BraceletSettings(config, connected, saveResult, onSave = vm::saveConfig, onShown = vm::clearSaveResult)

            CaregiversCard(vm)

            Card {
                SectionLabel("Peringatan di luar jangkauan")
                Text("Berikan peringatan apabila gelang tidak terhubung selama:", color = AppTheme.extra.muted)
                Spacer(Modifier.height(8.dp))
                // Wraps onto a second line on narrow screens instead of cutting the last options off.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Tidak pernah", 15 to "15 menit", 30 to "30 menit", 60 to "1 jam", 120 to "2 jam").forEach { (min, text) ->
                        FilterChip(
                            selected = settings.offlineAlertMin == min,
                            onClick = { vm.setOfflineAlert(min) },
                            label = { Text(text) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Tokens.Accent,
                                selectedLabelColor = Tokens.AccentText,
                            ),
                        )
                    }
                }
            }

            DeviceActions(vm, connected, settings.deviceName, settings.deviceAddress)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BraceletSettings(
    config: BraceletConfig?,
    connected: Boolean,
    saveResult: String?,
    onSave: (BraceletConfig) -> Unit,
    onShown: () -> Unit,
) {
    val c = config ?: BraceletConfig()
    var name by remember(config) { mutableStateOf(c.wearerName) }
    var countdown by remember(config) { mutableIntStateOf(c.countdownS) }
    var hour by remember(config) { mutableStateOf(c.checkinHour.toString()) }
    var minute by remember(config) { mutableStateOf("%02d".format(c.checkinMinute)) }

    Card {
        SectionLabel("Di gelang")
        if (!connected) {
            Text("Hubungkan ke gelang untuk mengubah pengaturan ini.", color = AppTheme.extra.muted)
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = name, onValueChange = { if (it.toByteArray().size <= 20) name = it },
            label = { Text("Nama pemakai (dipakai dalam pesan)") },
            singleLine = true, enabled = connected, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Waktu pembatalan", modifier = Modifier.weight(1f))
            Text("$countdown detik", fontFamily = Mono)
        }
        Slider(
            value = countdown.toFloat(), onValueChange = { countdown = it.toInt() },
            valueRange = 5f..60f, steps = 10, enabled = connected,
            colors = SliderDefaults.colors(thumbColor = Tokens.Accent, activeTrackColor = Tokens.Accent),
        )
        Text("Waktu yang lebih lama mengurangi peringatan palsu, tetapi bantuan akan datang lebih lambat.", color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        Text("Waktu laporan harian")
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = hour, onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                singleLine = true, enabled = connected, modifier = Modifier.width(72.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Text(" : ", fontFamily = Mono)
            OutlinedTextField(
                value = minute, onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                singleLine = true, enabled = connected, modifier = Modifier.width(72.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSave(
                    c.copy(
                        wearerName = name.trim(),
                        countdownS = countdown,
                        checkinHour = (hour.toIntOrNull() ?: 8).coerceIn(0, 23),
                        checkinMinute = (minute.toIntOrNull() ?: 0).coerceIn(0, 59),
                    )
                )
            },
            enabled = connected,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Simpan ke gelang") }
        if (saveResult != null) {
            Text(saveResult, color = if (saveResult.startsWith("Tersimpan")) Tokens.Correct else Tokens.Wrong)
            LaunchedEffect(saveResult) {
                kotlinx.coroutines.delay(3_000)
                onShown()
            }
        }
    }
}

@Composable
private fun DeviceActions(vm: AppViewModel, connected: Boolean, name: String?, address: String?) {
    var confirm by remember { mutableStateOf<String?>(null) }
    Card {
        SectionLabel("Perangkat")
        Text(name ?: "Gelang", style = MaterialTheme.typography.titleMedium)
        Text(address ?: "", color = AppTheme.extra.muted, fontFamily = Mono, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { confirm = "off" }, enabled = connected, modifier = Modifier.fillMaxWidth()) {
            Text("Matikan gelang")
        }
        OutlinedButton(onClick = { confirm = "history" }, modifier = Modifier.fillMaxWidth()) {
            Text("Hapus riwayat kejadian")
        }
        OutlinedButton(onClick = { confirm = "forget" }, modifier = Modifier.fillMaxWidth()) {
            Text("Lupakan gelang ini", color = Tokens.Wrong)
        }
        OutlinedButton(onClick = { confirm = "caregiver" }, modifier = Modifier.fillMaxWidth()) {
            Text("Gunakan ponsel ini sebagai pendamping")
        }
    }

    val (title, body, action) = when (confirm) {
        "off" -> Triple("Matikan gelang?", "Gelang akan berhenti memantau dan memberi tahu pendamping bahwa gelang telah dimatikan.", { vm.command(Command.POWER_OFF); Unit })
        "history" -> Triple("Hapus riwayat?", "Menghapus daftar kejadian hanya di ponsel ini.", { vm.clearHistory(); Unit })
        "forget" -> Triple("Lupakan gelang?", "Ponsel ini akan berhenti menerima peringatan dari gelang hingga dipasangkan kembali.", { vm.forget(); Unit })
        "caregiver" -> Triple(
            "Beralih ke mode pendamping?",
            "Ponsel ini akan melupakan gelang dan berhenti menerima kejadiannya. Gunakan opsi ini pada ponsel pendamping, bukan ponsel pemakai.",
            { vm.setMode(AppMode.CAREGIVER); Unit },
        )
        else -> return
    }
    AlertDialog(
        onDismissRequest = { confirm = null },
        containerColor = Tokens.Card,
        title = { Text(title) },
        text = { Text(body, color = AppTheme.extra.muted) },
        confirmButton = { TextButton(onClick = { action(); confirm = null }) { Text("Ya, lanjutkan", color = Tokens.Wrong) } },
        dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal") } },
    )
}

/** Relay address, invites and linked caregivers (APP-9, APP-14). */
@Composable
private fun CaregiversCard(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val invite by vm.invite.collectAsState()
    val caregivers by vm.caregivers.collectAsState()
    val message by vm.relayMessage.collectAsState()
    val health by vm.relayHealth.collectAsState()
    var url by remember(settings.relayUrl) { mutableStateOf(settings.relayUrl) }
    LaunchedEffect(settings.wearerToken, health?.caregivers) { vm.refreshCaregivers() }

    Card {
        SectionLabel("Pendamping")
        Text(
            "Pendamping yang tertaut menerima alarm di aplikasi FallBracelet pada ponsel mereka sendiri, melalui relay di Raspberry Pi.",
            color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        caregivers.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.name)
                    Text("Ditautkan ${relativeTime(c.linkedAt)}", color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { vm.removeCaregiver(c.id) }) { Text("Hapus", color = Tokens.Wrong) }
            }
        }
        if (caregivers.isEmpty() && settings.wearerToken != null) Text("Belum ada pendamping yang tertaut.")
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::newInvite, enabled = settings.relayUrl.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Undang pendamping")
        }
        invite?.let { inv ->
            if (inv.expiresAt > System.currentTimeMillis()) {
                Spacer(Modifier.height(8.dp))
                Text("Kode undangan", color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall)
                Text(inv.code.chunked(3).joinToString(" "), style = MaterialTheme.typography.headlineMedium, fontFamily = Mono)
                Text(
                    "Di ponsel pendamping, pilih \"Saya pendamping\" lalu masukkan kode ini. Kode ini hanya dapat digunakan satu kali dan akan kedaluwarsa ${relativeTime(inv.expiresAt)}.",
                    color = AppTheme.extra.muted, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        message?.let { Text(it, color = Tokens.Wrong) }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("Alamat relay") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        val finding by vm.finding.collectAsState()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = vm::findRelay, enabled = !finding) { Text(if (finding) "Mencari…" else "Cari relay di WiFi ini") }
            if (url.trim() != settings.relayUrl) {
                OutlinedButton(onClick = { vm.setRelayUrl(url) }) { Text("Simpan") }
            }
        }
    }
}
