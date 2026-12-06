package com.lalusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.data.prefs.ThemeMode
import com.lalusic.player.AudioEffectsController
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.components.PrimaryButton
import com.lalusic.ui.theme.AccentPresets
import com.lalusic.ui.theme.Surface
import com.lalusic.ui.theme.accentFromHex
import com.lalusic.util.formatLongDuration

@Composable
fun SettingsScreen(vm: MusicViewModel) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val songCount by vm.songCount.collectAsStateWithLifecycle()
    val totalDuration by vm.totalDuration.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    var showExcluded by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showClearHistory by remember { mutableStateOf(false) }
    var excludedInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)
            )
        }

        item { SettingsHeader("Appearance") }
        item {
            SettingsCard {
                Text("Theme", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.DARK to "Dark", ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light")
                        .forEach { (mode, label) ->
                            Chip(
                                label = label,
                                selected = prefs.themeMode == mode,
                                onClick = { vm.setTheme(mode) }
                            )
                        }
                }
                Spacer(Modifier.height(18.dp))
                Text("Accent colour", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPresets.forEach { (hex, name) ->
                        val selected = prefs.accentColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accentFromHex(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                                    shape = CircleShape
                                )
                                .clickable { vm.setAccent(hex) }
                        )
                    }
                }
            }
        }

        item { SettingsHeader("Playback") }
        item {
            SettingsCard {
                ToggleRow("Resume playback on start", "Restore the last track when LALUSiC opens", prefs.resumeOnStart) {
                    vm.setResumeOnStart(it)
                }
                ToggleRow("Gapless playback", "Smooth transitions between tracks", prefs.gapless) {
                    vm.setGapless(it)
                }
                ToggleRow("Skip silence", "Trim silent leading and trailing audio", prefs.skipSilence) {
                    vm.setSkipSilence(it)
                }
            }
        }

        item { SettingsHeader("Audio & equalizer") }
        item {
            SettingsCard {
                Text(
                    if (AudioEffectsController.isSupported) "Device audio effects are available"
                    else "This device does not expose equalizer effects — playback is unaffected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioEffectsController.presetNames.forEach { preset ->
                        Chip(
                            label = preset,
                            selected = prefs.eqPreset == preset,
                            onClick = { vm.setEqPreset(preset) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ToggleRow("Bass boost", "Add low-end weight to every track", prefs.bassBoost) {
                    vm.setBassBoost(it)
                    AudioEffectsController.setBassBoost(it)
                }
                ToggleRow("Virtualizer", "Widen the stereo image", prefs.virtualizer) {
                    vm.setVirtualizer(it)
                    AudioEffectsController.setVirtualizer(it)
                }
            }
        }

        item { SettingsHeader("Library") }
        item {
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$songCount tracks imported", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            "${formatLongDuration(totalDuration ?: 0L)} of music • stored locally",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(if (isScanning) "Scanning…" else "Scan music", { vm.scanMusic() }, enabled = !isScanning)
                Spacer(Modifier.height(8.dp))
                ActionRow("Excluded folders", "${prefs.excludedFolders.size} folders", Icons.Rounded.ChevronRight) {
                    showExcluded = true
                }
                ActionRow("Clear playback history", "", Icons.Rounded.Delete) {
                    showClearHistory = true
                }
            }
        }

        item { SettingsHeader("About") }
        item {
            SettingsCard {
                Text("LALUSiC", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Version 1.0.0 • Offline-first personal music player",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Your music never leaves this device. No account, no cloud, no internet permission required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                ActionRow("Reset preferences", "Restore defaults", Icons.Rounded.ChevronRight) {
                    showReset = true
                }
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }

    if (showExcluded) {
        AlertDialog(
            onDismissRequest = { showExcluded = false },
            title = { Text("Excluded folders") },
            text = {
                Column {
                    Text(
                        "Folders listed here are skipped while scanning.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = excludedInput,
                        onValueChange = { excludedInput = it },
                        placeholder = { Text("/storage/emulated/0/Ringtones") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (prefs.excludedFolders.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        prefs.excludedFolders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    folder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    vm.setExcludedFolders(prefs.excludedFolders - folder)
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (excludedInput.isNotBlank()) {
                        vm.setExcludedFolders(prefs.excludedFolders + excludedInput.trim())
                    }
                    excludedInput = ""
                    showExcluded = false
                }) { Text("Add", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showExcluded = false }) { Text("Close") } }
        )
    }

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            title = { Text("Clear playback history?") },
            text = { Text("Recently played entries will be removed. Your music and favourites stay untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearHistory()
                    showClearHistory = false
                }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClearHistory = false }) { Text("Cancel") } }
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset preferences?") },
            text = { Text("Theme, accent and audio settings return to their defaults. Your music library is not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetPreferences()
                    showReset = false
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surface)
            .padding(18.dp),
        content = content
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Surface)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}
