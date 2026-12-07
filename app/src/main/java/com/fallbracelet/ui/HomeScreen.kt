package com.fallbracelet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fallbracelet.ble.BraceletState
import com.fallbracelet.ble.BraceletStatus
import com.fallbracelet.ble.Command
import com.fallbracelet.ble.LinkState
import com.fallbracelet.data.EventEntity
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Mono
import com.fallbracelet.ui.theme.Tokens

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import com.fallbracelet.ui.theme.Type
@Composable
fun HomeScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val link by vm.link.collectAsState()
    val status by vm.status.collectAsState()
    val events by vm.events.collectAsState()
    val lastCheckin by vm.lastCheckin.collectAsState()
    val connected = link == LinkState.CONNECTED

    Column(Modifier.verticalScroll(rememberScrollState())) {
        val who = settings.wearerName.ifBlank { null }
        ScreenTitle(who?.let { "Gelang $it" } ?: (settings.deviceName ?: "Gelang"), eyebrow = "Beranda")
        Column(Modifier.padding(horizontal = Tokens.Gutter), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            status?.let { s -> if (s.state == BraceletState.COUNTDOWN) CountdownCard(s, who) { vm.command(Command.CANCEL) } }
            BraceletCard(link, settings.deviceName, settings.lastSeenAt, status)
            SetupWarnings(vm.relayHealth.collectAsState().value)
            StatusBanners(link, settings.lastSeenAt, status)
            CheckinCard(lastCheckin)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    onClick = { vm.command(Command.FIND) },
                    enabled = connected,
                    modifier = Modifier.weight(1f),
                ) { Text("Getarkan gelang", style = Type.Label) }
                SecondaryButton(
                    onClick = { vm.command(Command.TEST) },
                    enabled = connected,
                    modifier = Modifier.weight(1f),
                ) { Text("Kirim uji", style = Type.Label) }
            }
            RecentCard(events.take(4))
            Spacer(Modifier.height(Tokens.Gutter))
        }
    }
}

/** The bracelet: name, state, connection and battery chips, battery meter. */
@Composable
private fun BraceletCard(link: LinkState, name: String?, lastSeenAt: Long, s: BraceletStatus?) {
    Card {
        SectionLabel("Gelang")
        Text(s?.state?.label ?: (name ?: "Gelang"), style = Type.H2, color = Tokens.Text)
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                link != LinkState.CONNECTED && lastSeenAt > 0 -> "Terakhir terdeteksi ${relativeTime(lastSeenAt)}."
                s != null -> stateHint(s.state)
                else -> "Menunggu status dari gelang."
            },
            color = Tokens.Soft, style = Type.Body,
        )
        Spacer(Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (link) {
                LinkState.CONNECTED -> StatusChip("Terhubung", Tone.Ok)
                LinkState.CONNECTING -> StatusChip("Mencari…", Tone.Neutral)
                LinkState.DISCONNECTED -> StatusChip("Terputus", Tone.Warn)
            }
            if (s != null) {
                StatusChip("Baterai ${s.batteryPct}%", if (s.lowBattery || s.batteryPct <= 20) Tone.Warn else Tone.Neutral)
                if (s.state == BraceletState.MONITORING) StatusChip("Terlindungi", Tone.Ok)
            }
        }
        if (s != null) {
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = Tokens.Line)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("BATERAI", style = Type.Th, color = Tokens.Muted)
                    Text("${s.batteryPct}%", style = Type.Stat, color = Tokens.Text)
                }
                Text("%.2f V".format(s.batteryMv / 1000f), color = Tokens.Muted, style = Type.Code)
            }
            Spacer(Modifier.height(8.dp))
            Meter(s.batteryPct / 100f, if (s.lowBattery || s.batteryPct <= 20) Tokens.Warn else Tokens.Accent)
            Spacer(Modifier.height(8.dp))
            Text("Diperkirakan dari tegangan; nilainya lebih tinggi saat sedang diisi daya.", color = Tokens.Muted, style = Type.Caption)
        }
    }
}

/** Device problems for the family, in `warn`. */
@Composable
private fun StatusBanners(link: LinkState, lastSeenAt: Long, s: BraceletStatus?) {
    if (link == LinkState.DISCONNECTED) {
        Banner(Tone.Warn, "Gelang tidak terhubung") {
            Text(
                (if (lastSeenAt > 0) "Terakhir terdeteksi ${relativeTime(lastSeenAt)}. " else "") +
                    "Dekatkan gelang ke ponsel ini dan pastikan gelang menyala.",
                color = Tokens.Soft, style = Type.Label,
            )
        }
    }
    if (s == null) return
    if (s.state == BraceletState.OFF) {
        Banner(Tone.Warn, "Gelang dimatikan") {
            Text("Tekan dan tahan tombol selama 3 detik untuk menyalakan.", color = Tokens.Soft, style = Type.Label)
        }
    }
    if (s.lowBattery || s.batteryPct <= 20) {
        Banner(Tone.Warn, "Baterai lemah, ${s.batteryPct}%") {
            Text("Isi daya gelang hari ini agar tetap memantau.", color = Tokens.Soft, style = Type.Label)
        }
    }
    if (s.pendingEvents > 0 || !s.clockSet) {
        Banner(Tone.Info, if (s.pendingEvents > 0) "${s.pendingEvents} kejadian menunggu sinkronisasi" else "Jam gelang belum diatur") {
            if (s.pendingEvents > 0 && !s.clockSet) Text("Jam gelang belum diatur.", color = Tokens.Soft, style = Type.Label)
        }
    }
}

@Composable
private fun CountdownCard(s: BraceletStatus, who: String?, onCancel: () -> Unit) {
    Card(background = Tokens.BadSoft, border = Tokens.Bad) {
        Eyebrow("FALL · hitung mundur", color = Tokens.Bad)
        Text(who?.let { "$it jatuh?" } ?: "Jatuh terdeteksi", color = Tokens.Text, style = Type.H2)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${s.countdownRemaining}", color = Tokens.Bad, style = Type.Display)
            Spacer(Modifier.width(8.dp))
            Text("detik sebelum keluarga diberi tahu.", color = Tokens.Soft, style = Type.Lead)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
            color = Tokens.Bad,
            minHeight = Tokens.TouchElder,
        ) { Text("Saya baik-baik saja, batalkan", style = Type.Lead.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) }
    }
}

private fun stateHint(s: BraceletState) = when (s) {
    BraceletState.MONITORING -> "Sedang dipakai dan memantau kejadian jatuh."
    BraceletState.IDLE -> "Tidak ada gerakan untuk sementara. Gelang tidur hingga ada gerakan kembali."
    BraceletState.COUNTDOWN -> "Bergetar selama waktu pembatalan."
    BraceletState.SENDING_ALERT -> "Sedang mengirim peringatan ke ponsel ini."
    BraceletState.OFF -> "Nonaktif. Tekan dan tahan tombol selama 3 detik untuk menyalakan."
    BraceletState.UNKNOWN -> "Status tidak dikenal. Perbarui aplikasi atau firmware."
}

@Composable
private fun CheckinCard(last: EventEntity?) {
    Card {
        SectionLabel("Laporan harian")
        if (last == null) {
            Text("Belum ada laporan harian yang diterima.", color = Tokens.Muted, style = Type.Body)
        } else {
            val at = java.text.SimpleDateFormat("d MMM, HH.mm", com.fallbracelet.INDONESIAN).format(java.util.Date(last.occurredAt))
            Text("Laporan terakhir $at", style = Type.Title, color = Tokens.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                "${relativeTime(last.occurredAt)} · baterai ${last.batteryPct}% · " +
                    "${last.alarms24h} alarm, ${last.cancelled24h} dibatalkan dalam 24 jam",
                color = Tokens.Muted,
                style = Type.Caption,
            )
        }
    }
}

@Composable
private fun RecentCard(events: List<EventEntity>) {
    Card {
        SectionLabel("Kejadian terbaru")
        if (events.isEmpty()) {
            Text("Belum ada kejadian.", color = Tokens.Muted, style = Type.Body)
        }
        events.forEachIndexed { i, e ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Tokens.Line)
            EventLine(e)
        }
    }
}
