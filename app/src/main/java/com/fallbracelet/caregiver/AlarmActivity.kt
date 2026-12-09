package com.fallbracelet.caregiver

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.fallbracelet.caregiver
import com.fallbracelet.data.WearerProfile
import com.fallbracelet.ui.Banner
import com.fallbracelet.ui.Card
import com.fallbracelet.ui.PrimaryButton
import com.fallbracelet.ui.Tone
import com.fallbracelet.ui.relativeTime
import com.fallbracelet.ui.theme.FallBraceletTheme
import com.fallbracelet.ui.theme.Tokens
import com.fallbracelet.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Full-screen FALL / SOS alarm shown over the lock screen until the caregiver acknowledges it.
 * Laid out as the FallSafe design system's AlarmScreen: kicker, headline, meta chips, the two
 * actions, then the summary a caregiver reads out to 119. Does not animate.
 */
class AlarmActivity : ComponentActivity() {
    private data class Shown(
        val id: Long, val type: String, val wearer: String, val message: String, val at: Long,
        val escalations: Int, val profile: WearerProfile?,
    )

    private var shown by mutableStateOf(Shown(-1, "FALL", "", "", 0, 0, null))

    private fun show(i: Intent) {
        shown = Shown(
            i.getLongExtra(EXTRA_ID, -1),
            i.getStringExtra(EXTRA_TYPE) ?: "FALL",
            i.getStringExtra(EXTRA_WEARER).orEmpty(),
            i.getStringExtra(EXTRA_MESSAGE).orEmpty(),
            i.getLongExtra(EXTRA_AT, 0),
            i.getIntExtra(EXTRA_ESCALATIONS, 0),
            WearerProfile(
                fullName = i.getStringExtra(EXTRA_FULL_NAME).orEmpty(),
                birthYear = i.getIntExtra(EXTRA_BIRTH_YEAR, 0).takeIf { it > 0 },
                address = i.getStringExtra(EXTRA_ADDRESS).orEmpty(),
                conditions = i.getStringExtra(EXTRA_CONDITIONS).orEmpty(),
            ).takeUnless { it.isEmpty },
        )
    }

    /** A newer alarm while this one is open replaces it; the older one keeps ringing in the shade. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(intent)
        // Opened from a push with the app asleep: fetch the dashboard so who took it, resends and
        // the profile can follow the relay while this is on screen.
        lifecycleScope.launch { runCatching { caregiver.refresh() } }
        setContent {
            FallBraceletTheme { Screen(shown) }
        }
    }

    @Composable
    private fun Screen(s: Shown) {
        val wearers by caregiver.wearers.collectAsState()
        val live = wearers.firstNotNullOfOrNull { w -> w.events.firstOrNull { it.id == s.id } }
        val profile = s.profile ?: wearers.firstOrNull { w -> w.events.any { it.id == s.id } }?.profile
        val escalations = maxOf(s.escalations, live?.escalations ?: 0)
        val ackedBy = live?.ackedBy

        // "4 menit lalu" keeps counting while the screen is open.
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }

        val who = s.wearer.ifBlank { "Pemakai" }
        val time = SimpleDateFormat("HH.mm", com.fallbracelet.INDONESIAN).format(Date(s.at))

        Column(
            Modifier.fillMaxSize().background(Tokens.Bg)
                .border(6.dp, Tokens.Bad)
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(Tokens.Bad, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(
                    ("Peringatan" + if (escalations > 0) " · dikirim ulang ke-$escalations" else "").uppercase(),
                    color = Tokens.Bad, style = Type.Eyebrow,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(if (s.type == "SOS") "$who menekan SOS" else "$who jatuh", color = Tokens.Bad, style = Type.Display)
            Spacer(Modifier.height(12.dp))
            if (s.message.isNotBlank()) Text(s.message, color = Tokens.Soft, style = Type.Lead)
            Spacer(Modifier.height(16.dp))
            MetaChips(
                listOf(
                    s.type,
                    remember(now, s.at) { relativeTime(s.at) },
                    ackedBy?.let { "Ditangani $it" } ?: "Belum ada yang menangani",
                )
            )

            if (ackedBy != null) {
                Spacer(Modifier.height(20.dp))
                Banner(Tone.Ok, "Sudah ditangani oleh $ackedBy") {
                    Text("Peringatan tidak lagi dikirim ulang.", color = Tokens.Soft, style = Type.Label)
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text("Peringatan dikirim ulang tiap 2 menit hingga ada yang menanggapi.", color = Tokens.Muted, style = Type.Label)
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                onClick = { if (ackedBy == null) caregiver.acknowledge(s.id); finish() },
                modifier = Modifier.fillMaxWidth(),
                color = Tokens.Text,
                minHeight = Tokens.TouchElder,
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Tokens.Bg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (ackedBy == null) "Saya tangani" else "Tutup", color = Tokens.Bg, style = Type.Lead.copy(fontWeight = FontWeight.SemiBold))
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                onClick = { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:119"))) },
                modifier = Modifier.fillMaxWidth(),
                color = Tokens.Bad,
                minHeight = Tokens.TouchElder,
            ) {
                Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Telepon 119", style = Type.Lead.copy(fontWeight = FontWeight.SemiBold))
            }

            Spacer(Modifier.height(24.dp))
            Summary(
                buildList {
                    val name = profile?.fullName?.ifBlank { null } ?: who
                    add("Nama" to (profile?.age()?.let { "$name, $it th" } ?: name))
                    profile?.address?.ifBlank { null }?.let { add("Alamat" to it) }
                    add("Kejadian" to "${s.type} · $time")
                    profile?.conditions?.ifBlank { null }?.let { add("Kondisi" to it) }
                    add("Ditangani" to (ackedBy ?: "Belum ada"))
                },
                missingProfile = profile == null,
            )
        }
    }

    /** `bad` outlines with `text` labels, so the state reads without colour. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun MetaChips(items: List<String>) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach {
                Text(
                    it, color = Tokens.Text, style = Type.Chip,
                    modifier = Modifier.border(1.dp, Tokens.Bad, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }

    /** What to read out to the 119 operator: `text` on `card`, 16sp. */
    @Composable
    private fun Summary(rows: List<Pair<String, String>>, missingProfile: Boolean) {
        Card {
            Text("UNTUK PETUGAS 119", color = Tokens.Muted, style = Type.Eyebrow)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { (label, value) ->
                    Row {
                        Text(label, color = Tokens.Muted, style = Type.Body, modifier = Modifier.width(96.dp))
                        Text(value, color = Tokens.Text, style = Type.Body, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (missingProfile) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Alamat dan kondisi belum diisi. Isi \"Data darurat\" di Pengaturan pada ponsel pemakai.",
                    color = Tokens.Muted, style = Type.Caption,
                )
            }
        }
    }

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_TYPE = "type"
        private const val EXTRA_WEARER = "wearer"
        private const val EXTRA_MESSAGE = "message"
        private const val EXTRA_AT = "at"
        private const val EXTRA_ESCALATIONS = "escalations"
        private const val EXTRA_FULL_NAME = "fullName"
        private const val EXTRA_BIRTH_YEAR = "birthYear"
        private const val EXTRA_ADDRESS = "address"
        private const val EXTRA_CONDITIONS = "conditions"

        fun intent(context: Context, e: RemoteEvent, wearer: String, profile: WearerProfile? = null): Intent =
            Intent(context, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_ID, e.id)
                .putExtra(EXTRA_TYPE, if (e.type.name == "SOS") "SOS" else "FALL")
                .putExtra(EXTRA_WEARER, wearer)
                .putExtra(EXTRA_MESSAGE, e.message)
                .putExtra(EXTRA_AT, e.occurredAt)
                .putExtra(EXTRA_ESCALATIONS, e.escalations)
                .apply {
                    if (profile == null) return@apply
                    putExtra(EXTRA_FULL_NAME, profile.fullName)
                    putExtra(EXTRA_BIRTH_YEAR, profile.birthYear ?: 0)
                    putExtra(EXTRA_ADDRESS, profile.address)
                    putExtra(EXTRA_CONDITIONS, profile.conditions)
                }
    }
}
