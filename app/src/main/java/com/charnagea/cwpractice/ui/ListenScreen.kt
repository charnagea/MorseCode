@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.charnagea.cwpractice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charnagea.cwpractice.MainViewModel
import com.charnagea.cwpractice.Settings
import com.charnagea.cwpractice.core.DrillKind
import com.charnagea.cwpractice.core.Morse
import kotlin.math.roundToInt

/** Listen tab: the app sends, you type what you heard, and it marks each character. */
@Composable
fun ListenScreen(vm: MainViewModel, settings: Settings, modifier: Modifier = Modifier) {
    val st by vm.listen.collectAsStateWithLifecycle()
    val playing by vm.playingIndex.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }

    LaunchedEffect(st.target) {
        if (st.target.isNotEmpty()) runCatching { focus.requestFocus() }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DrillKind.values().forEach { kind ->
                FilterChip(
                    selected = settings.drillKind == kind,
                    onClick = { vm.updateSettings { it.copy(drillKind = kind) } },
                    label = { Text(kind.label) },
                )
            }
        }

        val groups = settings.drillKind in setOf(DrillKind.LETTERS, DrillKind.ALPHANUMERIC, DrillKind.ALL)
        if (groups) {
            LabeledSlider(
                label = "Characters per group",
                value = settings.groupLength,
                range = 1..10,
                onChange = { v -> vm.updateSettings { it.copy(groupLength = v) } },
            )
        }

        val farnsworth = settings.effectiveWpm < settings.listenWpm
        Text(
            text = "Sent at ${settings.listenWpm} WPM" +
                if (farnsworth) ", spaced out to ${settings.effectiveWpm} WPM" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = vm::nextDrill) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (st.target.isEmpty()) "Start" else "Next")
            }
            OutlinedButton(onClick = vm::replayDrill, enabled = st.target.isNotEmpty()) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Repeat")
            }
        }

        if (playing >= 0) LinearProgressIndicator(Modifier.fillMaxWidth())

        val answering = st.target.isNotEmpty() && st.result == null
        OutlinedTextField(
            value = st.answer,
            onValueChange = vm::onAnswerChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            enabled = answering,
            singleLine = true,
            label = { Text(if (st.target.isEmpty()) "Press Start, then type what you hear" else "What did you hear?") },
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = MaterialTheme.typography.titleLarge.fontSize),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { vm.checkAnswer() }),
        )

        Button(onClick = vm::checkAnswer, enabled = answering, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Check, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Check")
        }

        val result = st.result
        if (result != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val right = result.count { it }
                    Text(
                        text = if (right == result.size) "All correct" else "$right of ${result.size} correct",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (right == result.size) CorrectGreen else colors.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        st.target.forEachIndexed { i, c ->
                            val ok = result.getOrElse(i) { false }
                            val copied = st.answer.trim().getOrNull(i)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    c.toString(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (ok) CorrectGreen else colors.error,
                                )
                                Text(
                                    text = if (ok) " " else (copied?.toString() ?: "_"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.onSurfaceVariant,
                                )
                                Morse.encode(c)?.let {
                                    MorsePattern(it, unit = 5.dp, color = if (ok) colors.onSurfaceVariant else colors.error)
                                }
                            }
                        }
                    }
                    if (right < result.size) {
                        Text(
                            "Red: missed. Under it is what you typed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (st.items > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val pct = (100.0 * st.charsRight / st.charsTotal.coerceAtLeast(1)).roundToInt()
                Text(
                    "Score: ${st.charsRight}/${st.charsTotal} characters ($pct%) in ${st.items} " +
                        if (st.items == 1) "round" else "rounds",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = vm::resetScore) { Text("Reset") }
            }
        }
    }
}
