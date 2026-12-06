package com.lalusic.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.player.AudioEffectsController
import com.lalusic.ui.MusicViewModel

@Composable
fun EqualizerDialog(vm: MusicViewModel, onDismiss: () -> Unit) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val supported = AudioEffectsController.isSupported

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Equalizer & audio effects") },
        text = {
            Column {
                if (!supported) {
                    Text(
                        "This device does not expose equalizer effects. Playback continues unaffected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Preset: ${prefs.eqPreset}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    AudioEffectsController.presetNames.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.setEqPreset(preset) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                preset,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (prefs.eqPreset == preset) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Custom bands",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val bands = AudioEffectsController.customBands
                    for (index in bands.indices) {
                        var value by remember(index) { mutableFloatStateOf(bands[index].toFloat()) }
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Slider(
                                value = value,
                                onValueChange = {
                                    value = it
                                    AudioEffectsController.setCustomBand(index, it.toInt())
                                },
                                valueRange = -1500f..1500f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = MaterialTheme.colorScheme.primary) } }
    )
}
