@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.charnagea.cwpractice.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charnagea.cwpractice.MainViewModel
import com.charnagea.cwpractice.Settings
import com.charnagea.cwpractice.core.Morse

/** Type tab: whatever you type is shown as Morse and played. */
@Composable
fun TypeScreen(vm: MainViewModel, settings: Settings, modifier: Modifier = Modifier) {
    val typed by vm.typed.collectAsStateWithLifecycle()
    val playing by vm.playingIndex.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The character being played, or the last one typed, shown big.
        val focusIndex = if (playing in typed.indices) playing else typed.indexOfLast { !Morse.isWordBreak(it) }
        val focusChar = typed.getOrNull(focusIndex)?.takeIf { !Morse.isWordBreak(it) }
        val code = focusChar?.let { Morse.encode(it) }
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = focusChar?.toString() ?: "–",
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                    if (code != null) MorsePattern(code, unit = 16.dp)
                }
                Text(
                    text = when {
                        code != null -> phonetic(code)
                        focusChar != null -> "No Morse code for this character"
                        else -> "Type something below"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        OutlinedTextField(
            value = typed,
            onValueChange = vm::onTypedChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Type here") },
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.titleLarge.fontSize),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
            ),
            minLines = 1,
            maxLines = 3,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = settings.playAsYouType,
                onClick = { vm.updateSettings { it.copy(playAsYouType = !it.playAsYouType) } },
                label = { Text("Sound as I type") },
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = vm::playTyped, enabled = typed.isNotBlank()) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play all")
            }
            IconButton(onClick = vm::stopPlayback, enabled = playing >= 0) {
                Icon(Icons.Filled.Close, contentDescription = "Stop")
            }
            IconButton(onClick = vm::clearTyped, enabled = typed.isNotEmpty()) {
                Icon(Icons.Filled.Delete, contentDescription = "Clear")
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                typed.forEachIndexed { i, c ->
                    if (Morse.isWordBreak(c)) {
                        Spacer(Modifier.width(14.dp).height(48.dp))
                    } else {
                        CharCell(c, highlighted = i == playing)
                    }
                }
            }
        }
    }
}

@Composable
private fun CharCell(c: Char, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    val code = Morse.encode(c)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) colors.primaryContainer else colors.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            c.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            color = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
        )
        if (code != null) {
            MorsePattern(code, unit = 5.dp, color = if (highlighted) colors.onPrimaryContainer else colors.primary)
        } else {
            Text("?", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}
