package com.charnagea.cwpractice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charnagea.cwpractice.KeyInput
import com.charnagea.cwpractice.KeyType
import com.charnagea.cwpractice.MainViewModel
import com.charnagea.cwpractice.Settings

/** Key tab: you send on the on-screen key or paddles, and the decoded text appears. */
@Composable
fun KeyScreen(vm: MainViewModel, settings: Settings, modifier: Modifier = Modifier) {
    val decoded by vm.decoded.collectAsStateWithLifecycle()
    val pattern by vm.pattern.collectAsStateWithLifecycle()
    val last by vm.lastChar.collectAsStateWithLifecycle()
    val toneOn by vm.toneOn.collectAsStateWithLifecycle()
    val pressed by vm.pressed.collectAsStateWithLifecycle()
    val measuredWpm by vm.measuredWpm.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth().weight(1f)) {
            val scroll = rememberScrollState()
            LaunchedEffect(decoded) { scroll.animateScrollTo(scroll.maxValue) }
            val empty = decoded.isEmpty()
            Text(
                text = if (empty) "Start keying. Letters appear here as you send." else decoded,
                modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
                style = if (empty) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Monospace,
                color = if (empty) colors.onSurfaceVariant else colors.onSurface,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(52.dp), contentAlignment = Alignment.CenterStart) {
                val lastChar = last
                if (pattern.isNotEmpty()) {
                    MorsePattern(pattern, unit = 14.dp)
                } else if (lastChar != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            lastChar.text,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.width(12.dp))
                        MorsePattern(lastChar.pattern, unit = 9.dp, color = colors.onSurfaceVariant)
                    }
                }
            }
            val speed = when {
                settings.keyType != KeyType.STRAIGHT -> "${settings.sendWpm} WPM"
                measuredWpm != null -> "~$measuredWpm WPM"
                else -> null
            }
            if (speed != null) {
                Text(speed, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            }
            IconButton(onClick = vm::clearDecoded) {
                Icon(Icons.Filled.Delete, contentDescription = "Clear")
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (settings.keyType == KeyType.STRAIGHT) {
                KeyPad(
                    label = "KEY",
                    hint = "Hold for dah, tap for dit",
                    active = toneOn,
                    modifier = Modifier.fillMaxSize(),
                    onPress = { down, at -> vm.keyEvent(KeyInput.LEFT, down, at) },
                )
            } else {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KeyPad(
                        label = if (settings.swapPaddles) "DAH" else "DIT",
                        active = KeyInput.LEFT in pressed,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onPress = { down, at -> vm.keyEvent(KeyInput.LEFT, down, at) },
                    )
                    KeyPad(
                        label = if (settings.swapPaddles) "DIT" else "DAH",
                        active = KeyInput.RIGHT in pressed,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onPress = { down, at -> vm.keyEvent(KeyInput.RIGHT, down, at) },
                    )
                }
            }
        }
    }
}
