package com.fallbracelet.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fallbracelet.ble.EventType
import com.fallbracelet.data.EventEntity
import com.fallbracelet.ui.theme.AppTheme
import com.fallbracelet.ui.theme.Tokens
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import com.fallbracelet.INDONESIAN
import com.fallbracelet.ui.theme.Type

@Composable
fun EventsScreen(vm: AppViewModel) {
    val events by vm.events.collectAsState()
    val list = rememberLazyListState()
    // A new event lands above the first visible one; follow it if the list was at the top.
    LaunchedEffect(events.firstOrNull()?.id) {
        if (list.firstVisibleItemIndex <= 1) list.animateScrollToItem(0)
    }
    Column {
        ScreenTitle("Riwayat kejadian", "Semua yang dilaporkan gelang, terbaru di atas.", eyebrow = "Riwayat")
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = Tokens.Gutter, end = Tokens.Gutter, bottom = Tokens.Gutter),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (events.isEmpty()) item {
                Card { Text("Belum ada kejadian. Tekan “Kirim uji” di Beranda untuk menguji seluruh alur dari awal hingga akhir.", color = Tokens.Muted, style = Type.Body) }
            }
            items(events, key = { it.id }) { e -> Card { EventLine(e, full = true) } }
        }
    }
}

/** FALL / SOS in `bad`; device problems in `warn`; resolved and routine in `ok`. */
fun eventTone(type: EventType) = when (type) {
    EventType.FALL, EventType.SOS -> Tone.Bad
    EventType.LOW_BATTERY, EventType.OFF -> Tone.Warn
    EventType.CANCELLED, EventType.CHECKIN, EventType.ON -> Tone.Ok
    EventType.TEST -> Tone.Info
    else -> Tone.Neutral
}

/** Alarm types keep their uppercase code; the rest read as words. */
fun eventChipText(type: EventType) = if (type.isAlarm) type.name else type.label

@Composable
fun EventLine(e: EventEntity, full: Boolean = false) {
    val type = runCatching { EventType.valueOf(e.type) }.getOrDefault(EventType.UNKNOWN)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(eventChipText(type), eventTone(type))
            Spacer(Modifier.size(10.dp))
            Text(
                SimpleDateFormat("d MMM, HH.mm", INDONESIAN).format(Date(e.occurredAt)),
                color = Tokens.Muted,
                style = Type.Caption,
            )
        }
        Spacer(Modifier.size(6.dp))
        Text(e.message, style = Type.Body, color = Tokens.Soft)
        if (e.ackedBy != null) {
            Text("Ditangani oleh ${e.ackedBy} ${e.ackedAt?.let { relativeTime(it) } ?: ""}", color = Tokens.Ok, style = Type.Caption)
        }
        if (full) {
            if (e.receivedAt - e.occurredAt > 60_000) {
                Text("Diterima ${relativeTime(e.receivedAt)} (terkirim terlambat)", color = Tokens.Muted, style = Type.Caption)
            }
        }
    }
}

/** "baru saja", "5 menit yang lalu", "dalam 10 menit"… */
fun relativeTime(at: Long): String {
    val diff = System.currentTimeMillis() - at
    val s = kotlin.math.abs(diff) / 1000
    val span = when {
        s < 60 -> return if (diff < 0) "sebentar lagi" else "baru saja"
        s < 3600 -> "${s / 60} menit"
        s < 86400 -> "${s / 3600} jam"
        else -> "${s / 86400} hari"
    }
    return if (diff < 0) "dalam $span" else "$span yang lalu"
}
