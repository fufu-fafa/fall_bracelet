package com.fallbracelet.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fallbracelet.ui.theme.Tokens
import com.fallbracelet.ui.theme.Type

/** Minutes the bracelet may be out of reach before the family is warned; 0 = never. */
private val OPTIONS = listOf(0 to "Tidak pernah", 15 to "15 menit", 30 to "30 menit", 60 to "1 jam", 120 to "2 jam")

private fun labelOf(min: Int) = OPTIONS.firstOrNull { it.first == min }?.second ?: "$min menit"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineAlertCard(minutes: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Card {
        SectionLabel("Peringatan di luar jangkauan")
        Text("Beri tahu keluarga apabila gelang tidak terhubung selama:", style = Type.Body, color = Tokens.Soft)
        Spacer(Modifier.height(12.dp))
        ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
            OutlinedTextField(
                value = labelOf(minutes), onValueChange = {}, readOnly = true, singleLine = true,
                label = { Text("Peringatan setelah") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Tokens.Card) {
                OPTIONS.forEach { (min, text) ->
                    DropdownMenuItem(
                        text = { Text(text, style = Type.Body, color = if (min == minutes) Tokens.Accent else Tokens.Text) },
                        onClick = { onChange(min); open = false },
                        modifier = Modifier.heightIn(min = Tokens.TouchMin),
                    )
                }
            }
        }
    }
}
