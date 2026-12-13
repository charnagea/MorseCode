@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.charnagea.cwpractice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charnagea.cwpractice.KeyType
import com.charnagea.cwpractice.MainViewModel
import com.charnagea.cwpractice.Settings
import kotlin.math.min
import kotlin.math.roundToInt

private data class Tab(val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Key", Icons.AutoMirrored.Filled.Send),
    Tab("Type", Icons.Filled.Edit),
    Tab("Listen", Icons.Filled.PlayArrow),
)

@Composable
fun CwApp(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val tab by vm.activeTab.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CW Practice") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { vm.selectTab(i) },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.title) },
                    )
                }
            }
        },
    ) { inner ->
        val contentModifier = Modifier
            .padding(inner)
            .consumeWindowInsets(inner)
            .imePadding()
        when (tab) {
            MainViewModel.TAB_KEY -> KeyScreen(vm, settings, contentModifier)
            MainViewModel.TAB_TYPE -> TypeScreen(vm, settings, contentModifier)
            else -> ListenScreen(vm, settings, contentModifier)
        }
    }

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SettingsContent(settings) { change -> vm.updateSettings(change) }
        }
    }
}

@Composable
private fun SettingsContent(s: Settings, update: ((Settings) -> Settings) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionTitle("Sending (Key tab)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyType.values().forEach { type ->
                FilterChip(
                    selected = s.keyType == type,
                    onClick = { update { it.copy(keyType = type) } },
                    label = { Text(type.label) },
                )
            }
        }
        LabeledSlider(
            label = if (s.keyType == KeyType.STRAIGHT) "Starting speed" else "Keyer speed",
            value = s.sendWpm,
            range = 5..40,
            valueText = { "$it WPM" },
            onChange = { v -> update { it.copy(sendWpm = v) } },
        )
        if (s.keyType == KeyType.STRAIGHT) {
            SwitchRow(
                title = "Follow my speed",
                subtitle = "Learns your dit and dah lengths as you send",
                checked = s.adaptiveStraightKey,
                onChange = { v -> update { it.copy(adaptiveStraightKey = v) } },
            )
        } else {
            SwitchRow(
                title = "Swap paddles",
                subtitle = "Dah on the left, for left-handed sending",
                checked = s.swapPaddles,
                onChange = { v -> update { it.copy(swapPaddles = v) } },
            )
        }
        SwitchRow(
            title = "Volume buttons as key",
            subtitle = "Volume down = dit (left), volume up = dah (right)",
            checked = s.volumeKeysAsPaddles,
            onChange = { v -> update { it.copy(volumeKeysAsPaddles = v) } },
        )

        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        SectionTitle("Playback (Type and Listen tabs)")
        LabeledSlider(
            label = "Character speed",
            value = s.listenWpm,
            range = 5..45,
            valueText = { "$it WPM" },
            onChange = { v ->
                update {
                    val keepEqual = it.effectiveWpm >= it.listenWpm
                    it.copy(listenWpm = v, effectiveWpm = if (keepEqual) v else min(it.effectiveWpm, v))
                }
            },
        )
        LabeledSlider(
            label = "Overall speed (Farnsworth)",
            value = s.effectiveWpm,
            range = 3..s.listenWpm,
            valueText = { if (it >= s.listenWpm) "Off" else "$it WPM" },
            onChange = { v -> update { it.copy(effectiveWpm = v) } },
        )
        Text(
            "Lower the overall speed to hear each character at full speed with longer gaps between them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        SectionTitle("Sound")
        LabeledSlider(
            label = "Tone",
            value = s.toneHz,
            range = 300..1000,
            step = 10,
            valueText = { "$it Hz" },
            onChange = { v -> update { it.copy(toneHz = v) } },
        )
        LabeledSlider(
            label = "Volume",
            value = (s.volume * 100).roundToInt(),
            range = 0..100,
            step = 5,
            valueText = { "$it%" },
            onChange = { v -> update { it.copy(volume = v / 100f) } },
        )
        SwitchRow(
            title = "Keep screen on",
            subtitle = null,
            checked = s.keepScreenOn,
            onChange = { v -> update { it.copy(keepScreenOn = v) } },
        )

        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        Text(
            "Physical key: on the Key tab, a keyboard or key adapter works too. " +
                "[ , Z or left Ctrl = dit (left paddle); ] . X or right Ctrl = dah (right paddle). " +
                "With the straight key, any of them is the key.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A slider over whole numbers in [range], moving in [step]s. */
@Composable
fun LabeledSlider(
    label: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    valueText: (Int) -> String = { it.toString() },
    onChange: (Int) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(valueText(value), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        if (range.last > range.first) {
            Slider(
                value = value.coerceIn(range).toFloat(),
                onValueChange = { f ->
                    val snapped = range.first + ((f - range.first) / step).roundToInt() * step
                    onChange(snapped.coerceIn(range))
                },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = ((range.last - range.first) / step - 1).coerceAtLeast(0),
            )
        }
    }
}
