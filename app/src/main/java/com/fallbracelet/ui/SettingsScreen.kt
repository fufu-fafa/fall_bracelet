package com.fallbracelet.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.sp
import com.fallbracelet.ble.BraceletConfig
import com.fallbracelet.ble.Command
import com.fallbracelet.ble.LinkState
import com.fallbracelet.data.AppMode
import com.fallbracelet.data.WearerProfile
import java.util.Calendar
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Mono
import com.fallbracelet.ui.theme.Tokens
import com.fallbracelet.ui.theme.Type

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val link by vm.link.collectAsState()
    val config by vm.config.collectAsState()
    val saveResult by vm.saveResult.collectAsState()
    val connected = link == LinkState.CONNECTED

    Column(Modifier.verticalScroll(rememberScrollState())) {
        ScreenTitle("Pengaturan", eyebrow = "Gelang dan keluarga")
        Column(Modifier.padding(horizontal = Tokens.Gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BraceletSettings(config, connected, saveResult, onSave = vm::saveConfig, onShown = vm::clearSaveResult)

            ProfileCard(settings.profile, onSave = vm::setProfile)

            CaregiversCard(vm)

            OfflineAlertCard(settings.offlineAlertMin, vm::setOfflineAlert)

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
            Text("Hubungkan ke gelang untuk mengubah pengaturan ini.", color = Tokens.Muted)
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
            Text("$countdown detik", style = Type.Code, color = Tokens.Text)
        }
        Slider(
            value = countdown.toFloat(), onValueChange = { countdown = it.toInt() },
            valueRange = 5f..60f, steps = 10, enabled = connected,
            colors = SliderDefaults.colors(thumbColor = Tokens.Accent, activeTrackColor = Tokens.Accent, inactiveTrackColor = Tokens.Line, activeTickColor = Tokens.OnAccent, inactiveTickColor = Tokens.Muted),
        )
        Text("Waktu yang lebih lama mengurangi peringatan palsu, tetapi bantuan akan datang lebih lambat.", color = Tokens.Muted, style = Type.Caption)
        Spacer(Modifier.height(12.dp))
        Text("Waktu laporan harian")
        Spacer(Modifier.height(8.dp)) // space-2 between a field label and its fields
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
        PrimaryButton(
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
            Text(saveResult, color = if (saveResult.startsWith("Tersimpan")) Tokens.Ok else Tokens.Bad)
            LaunchedEffect(saveResult) {
                kotlinx.coroutines.delay(3_000)
                onShown()
            }
        }
    }
}

/** The emergency details caregivers see on the alarm screen and read out to 119. */
@Composable
private fun ProfileCard(profile: WearerProfile, onSave: (WearerProfile) -> Unit) {
    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var year by remember(profile) { mutableStateOf(profile.birthYear?.toString().orEmpty()) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var conditions by remember(profile) { mutableStateOf(profile.conditions) }
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    val birthYear = year.toIntOrNull()?.takeIf { it in 1900..thisYear }
    val yearInvalid = year.isNotEmpty() && birthYear == null
    val edited = WearerProfile(fullName.trim(), birthYear, address.trim(), conditions.trim())

    Card {
        SectionLabel("Data darurat")
        Text(
            "Ditampilkan kepada pendamping saat alarm berbunyi, agar dapat dibacakan ke petugas 119.",
            color = Tokens.Muted, style = Type.Caption,
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fullName, onValueChange = { fullName = it.take(80) },
                label = { Text("Nama lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = year, onValueChange = { year = it.filter(Char::isDigit).take(4) },
                label = { Text("Tahun lahir") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                isError = yearInvalid,
                supportingText = if (yearInvalid) ({ Text("Tahun antara 1900 dan $thisYear") }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            OutlinedTextField(
                value = address, onValueChange = { address = it.take(200) },
                label = { Text("Alamat rumah") }, minLines = 2, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = conditions, onValueChange = { conditions = it.take(200) },
                label = { Text("Kondisi penyerta (mis. hipertensi, diabetes)") }, minLines = 2, modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            onClick = { onSave(edited) },
            enabled = !yearInvalid && edited != profile,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Simpan data darurat") }
    }
}

@Composable
private fun DeviceActions(vm: AppViewModel, connected: Boolean, name: String?, address: String?) {
    var confirm by remember { mutableStateOf<String?>(null) }
    Card {
        SectionLabel("Perangkat")
        Text(name ?: "Gelang", style = Type.Title)
        Spacer(Modifier.height(4.dp)) // space-1 between a title and its caption
        Text(address ?: "", color = Tokens.Muted, fontFamily = Mono, style = Type.Caption)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(onClick = { confirm = "off" }, enabled = connected, modifier = Modifier.fillMaxWidth()) {
                Text("Matikan gelang")
            }
            SecondaryButton(onClick = { confirm = "history" }, modifier = Modifier.fillMaxWidth()) {
                Text("Hapus riwayat kejadian")
            }
            SecondaryButton(onClick = { confirm = "forget" }, modifier = Modifier.fillMaxWidth()) {
                Text("Lupakan gelang ini", color = Tokens.Bad)
            }
            SecondaryButton(onClick = { confirm = "caregiver" }, modifier = Modifier.fillMaxWidth()) {
                Text("Gunakan ponsel ini sebagai pendamping")
            }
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
        shape = androidx.compose.foundation.shape.RoundedCornerShape(Tokens.Radius),
        titleContentColor = Tokens.Text,
        title = { Text(title) },
        text = { Text(body, color = Tokens.Muted) },
        confirmButton = { TextButton(onClick = { action(); confirm = null }) { Text("Ya, lanjutkan", color = Tokens.Bad) } },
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
            color = Tokens.Muted, style = Type.Caption,
        )
        Spacer(Modifier.height(12.dp))
        caregivers.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.name)
                    Text("Ditautkan ${relativeTime(c.linkedAt)}", color = Tokens.Muted, style = Type.Caption)
                }
                TextButton(onClick = { vm.removeCaregiver(c.id) }) { Text("Hapus", color = Tokens.Bad) }
            }
        }
        if (caregivers.isEmpty() && settings.wearerToken != null) Text("Belum ada pendamping yang tertaut.")
        Spacer(Modifier.height(8.dp))
        PrimaryButton(onClick = vm::newInvite, enabled = settings.relayUrl.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Undang pendamping")
        }
        invite?.let { inv ->
            if (inv.expiresAt > System.currentTimeMillis()) {
                Spacer(Modifier.height(8.dp))
                Text("Kode undangan", color = Tokens.Muted, style = Type.Caption)
                Text(inv.code.chunked(3).joinToString(" "), style = Type.Stat.copy(fontFamily = Mono, letterSpacing = 4.sp), color = Tokens.Accent)
                Text(
                    "Di ponsel pendamping, pilih \"Saya pendamping\" lalu masukkan kode ini. Kode ini hanya dapat digunakan satu kali dan akan kedaluwarsa ${relativeTime(inv.expiresAt)}.",
                    color = Tokens.Muted, style = Type.Caption,
                )
            }
        }
        message?.let { Text(it, color = Tokens.Bad) }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("Alamat relay") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        val finding by vm.finding.collectAsState()
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(onClick = vm::findRelay, enabled = !finding, modifier = Modifier.fillMaxWidth()) { Text(if (finding) "Mencari…" else "Cari relay di WiFi ini") }
            if (url.trim() != settings.relayUrl) {
                PrimaryButton(onClick = { vm.setRelayUrl(url) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan alamat relay") }
            }
        }
    }
}
