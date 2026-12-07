package com.fallbracelet.caregiver

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fallbracelet.ui.PrimaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fallbracelet.caregiver
import com.fallbracelet.ui.theme.FallBraceletTheme
import com.fallbracelet.ui.theme.Tokens
import com.fallbracelet.ui.theme.Type
import java.text.SimpleDateFormat
import java.util.Date

/** Full-screen FALL / SOS alarm shown over the lock screen until the caregiver acknowledges it. Does not animate. */
class AlarmActivity : ComponentActivity() {
    private data class Shown(val id: Long, val type: String, val wearer: String, val message: String, val at: Long)

    private var shown by mutableStateOf(Shown(-1, "FALL", "", "", 0))

    private fun show(i: Intent) {
        shown = Shown(
            i.getLongExtra(EXTRA_ID, -1),
            i.getStringExtra(EXTRA_TYPE) ?: "FALL",
            i.getStringExtra(EXTRA_WEARER).orEmpty(),
            i.getStringExtra(EXTRA_MESSAGE).orEmpty(),
            i.getLongExtra(EXTRA_AT, 0),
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
        setContent {
            val (id, type, wearer, message, at) = shown
            val who = wearer.ifBlank { "Pemakai" }
            val time = SimpleDateFormat("HH.mm", com.fallbracelet.INDONESIAN).format(Date(at))
            FallBraceletTheme {
                Column(
                    Modifier.fillMaxSize().background(Tokens.Bg)
                        .border(4.dp, Tokens.Bad)
                        .systemBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Warning, contentDescription = null, tint = Tokens.Bad, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("$type · $time", color = Tokens.Bad, style = Type.Eyebrow.copy(fontSize = 14.sp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        if (type == "SOS") "$who menekan SOS" else "$who jatuh",
                        color = Tokens.Text, style = Type.Display,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (message.isNotBlank()) Text(message, color = Tokens.Soft, style = Type.Lead)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Peringatan dikirim ulang tiap 2 menit hingga ada yang menanggapi.",
                        color = Tokens.Muted, style = Type.Label,
                    )
                    Spacer(Modifier.height(32.dp))
                    PrimaryButton(
                        onClick = { caregiver.acknowledge(id); finish() },
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = Tokens.TouchElder,
                    ) { Text("Saya tangani", style = Type.Lead.copy(fontWeight = FontWeight.SemiBold)) }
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
                }
            }
        }
    }

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_TYPE = "type"
        private const val EXTRA_WEARER = "wearer"
        private const val EXTRA_MESSAGE = "message"
        private const val EXTRA_AT = "at"

        fun intent(context: Context, e: RemoteEvent, wearer: String): Intent =
            Intent(context, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_ID, e.id)
                .putExtra(EXTRA_TYPE, if (e.type.name == "SOS") "SOS" else "FALL")
                .putExtra(EXTRA_WEARER, wearer)
                .putExtra(EXTRA_MESSAGE, e.message)
                .putExtra(EXTRA_AT, e.occurredAt)
    }
}
