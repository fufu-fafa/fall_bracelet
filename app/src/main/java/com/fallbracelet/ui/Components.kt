package com.fallbracelet.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fallbracelet.ui.theme.Tokens
import com.fallbracelet.ui.theme.Type

/** Status tones. Red is only for FALL / SOS / 119; device problems are `Warn`. */
enum class Tone(val fg: Color, val soft: Color, val icon: ImageVector) {
    Ok(Tokens.Ok, Tokens.OkSoft, Icons.Outlined.CheckCircle),
    Warn(Tokens.Warn, Tokens.WarnSoft, Icons.Outlined.Warning),
    Bad(Tokens.Bad, Tokens.BadSoft, Icons.Outlined.Warning),
    Info(Tokens.Accent, Tokens.AccentSoft, Icons.Outlined.Info),
    Neutral(Tokens.Muted, Color.Transparent, Icons.Outlined.Info),
}

/** Raised surface: `card` over `bg`, 1px `line` hairline, `radius`, no shadow. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    background: Color = Tokens.Card,
    border: Color = Tokens.Line,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Tokens.Radius),
        color = background,
        contentColor = Tokens.Text,
        border = BorderStroke(1.dp, border),
    ) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

/** Uppercase kicker above a title, in `accent`. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Tokens.Accent) {
    Text(text.uppercase(), modifier = modifier.padding(bottom = 12.dp), style = Type.Eyebrow, color = color)
}

/** Card section kicker. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) = Eyebrow(text, modifier)

/** Pill chip with a status dot so the state never relies on colour alone. */
@Composable
fun StatusChip(text: String, tone: Tone, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(tone.soft, RoundedCornerShape(50))
            .border(1.dp, if (tone == Tone.Neutral) Tokens.Line else tone.fg.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(tone.fg, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = if (tone == Tone.Neutral) Tokens.Soft else tone.fg, style = Type.Chip)
    }
}

/** Event-type code chip (FALL, SOS, …): uppercase, tinted, with a dot. */
@Composable
fun CodeChip(text: String, tone: Tone) = StatusChip(text, tone)

/** Status banner: soft ground, icon + word, then what to do. */
@Composable
fun Banner(
    tone: Tone,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Tokens.Radius),
        color = tone.soft,
        border = BorderStroke(1.dp, tone.fg.copy(alpha = 0.45f)),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Icon(tone.icon, contentDescription = null, tint = tone.fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = tone.fg, style = Type.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                content()
            }
        }
    }
}

/** Primary action: filled, `radius`, dark ink label. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Tokens.Accent,
    minHeight: Dp = Tokens.TouchMin,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(Tokens.Radius),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = Tokens.OnAccent,
            disabledContainerColor = color.copy(alpha = Tokens.OpacityInactive),
            disabledContentColor = Tokens.OnAccent.copy(alpha = 0.7f),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        content = content,
    )
}

/** Secondary action: transparent with a `muted` edge (a `line` edge alone is too faint for a control). */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Tokens.Text,
    minHeight: Dp = Tokens.TouchMin,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(Tokens.Radius),
        border = BorderStroke(1.dp, if (enabled) Tokens.Muted else Tokens.Muted.copy(alpha = Tokens.OpacityInactive)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = color,
            disabledContentColor = color.copy(alpha = Tokens.OpacityInactive),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        content = content,
    )
}

/** The FallSafe mark: accent ring around a pulse line with a motion spike. */
@Composable
fun Mark(size: Dp = Tokens.MarkSize, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        // Drawn on the launcher icon's 108 grid, cropped to the mark (x/y 26..82).
        val u = this.size.width / 56f
        fun p(x: Float, y: Float) = Offset((x - 26f) * u, (y - 26f) * u)
        drawCircle(Tokens.Accent, radius = 24f * u, center = p(54f, 54f), style = Stroke(width = 5f * u))
        val pulse = Path().apply {
            val pts = listOf(36f to 56f, 45f to 56f, 50f to 44f, 57f to 66f, 62f to 56f, 72f to 56f)
            pts.forEachIndexed { i, (x, y) -> val o = p(x, y); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
        }
        drawPath(pulse, Tokens.Text, style = Stroke(width = 4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** App bar: mark + wordmark. */
@Composable
fun AppBar(trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Tokens.Gutter).height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Mark()
        Text("FallSafe", style = Type.Title, color = Tokens.Text, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A horizontal meter (battery, progress). */
@Composable
fun Meter(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(modifier.fillMaxWidth().height(height).background(Tokens.Line, RoundedCornerShape(50))) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height)
                .background(color, RoundedCornerShape(50))
        )
    }
}
