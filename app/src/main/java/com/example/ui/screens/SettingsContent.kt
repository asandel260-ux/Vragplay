package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.MusicViewModel
import com.example.ui.theme.CuratedAccentPresets
import com.example.ui.theme.MonoLabelSmall
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.contrastingOnColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToSleepTimer: () -> Unit,
    onImportAudio: () -> Unit
) {
    val context = LocalContext.current

    val themeMode by viewModel.themeMode.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()
    val visualizerEnabled by viewModel.visualizerEnabled.collectAsState()
    val pipEnabled by viewModel.pipEnabled.collectAsState()
    val interfaceScale by viewModel.interfaceScale.collectAsState()
    val crossfadeSeconds by viewModel.crossfadeSeconds.collectAsState()
    val skipSilence by viewModel.skipSilence.collectAsState()

    var showCustomHexDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Audio Engine Section
            item(key = "sec_audio") {
                SettingsCardGroup(title = "AUDIO ENGINE") {
                    SettingsNavRow(
                        icon = Icons.Default.GraphicEq,
                        title = "Equalizer & Bass Boost",
                        subtitle = "5-band parametric DSP and low-end punch",
                        onClick = onNavigateToEqualizer,
                        testTag = "settings_eq_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Default.Bedtime,
                        title = "Sleep Timer",
                        subtitle = "Pause playback automatically after a countdown",
                        onClick = onNavigateToSleepTimer,
                        testTag = "settings_sleep_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Crossfade duration selector
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Track Crossfade", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Smooth volume transition between consecutive tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (crossfadeSeconds == 0) "OFF" else "${crossfadeSeconds}s",
                                style = MonoLabelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 2, 4, 6, 8).forEach { sec ->
                                FilterChip(
                                    selected = crossfadeSeconds == sec,
                                    onClick = { viewModel.setCrossfadeSeconds(sec) },
                                    label = { Text(if (sec == 0) "Off" else "${sec}s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = "Skip Silence",
                        subtitle = "Automatically trim dead silence during playback",
                        checked = skipSilence,
                        onCheckedChange = { viewModel.setSkipSilence(it) }
                    )
                }
            }

            // 2. Appearance & Theme Section
            item(key = "sec_appearance") {
                SettingsCardGroup(title = "APPEARANCE") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Theme Surface", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ThemeMode.entries) { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Accent Swatches
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Studio Accent", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { showCustomHexDialog = true }) {
                                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Custom Hex")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CuratedAccentPresets.forEach { preset ->
                                val isSelected = accentColor.toHexUpper() == preset.primary.toHexUpper()
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .bounceClick { viewModel.setAccentColor(preset.primary) }
                                        .testTag("accent_preset_${preset.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = preset.name,
                                            tint = preset.primary.contrastingOnColor(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsToggleRow(
                        title = "Show Album Artwork",
                        subtitle = "Display embedded album covers across lists and player",
                        checked = showCovers,
                        onCheckedChange = { viewModel.setShowCovers(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        title = "Audio-Reactive Visualizer",
                        subtitle = "GPU Canvas waveform behind player controls",
                        checked = visualizerEnabled,
                        onCheckedChange = { viewModel.setVisualizerEnabled(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Safe Interface Density Scale (85%..120%)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Interface Density", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Tap badge to reset to 100%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.bounceClick { viewModel.setInterfaceScale(1.0f) }
                            ) {
                                Text(
                                    text = "${(interfaceScale * 100).toInt()}%",
                                    style = MonoLabelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Slider(
                            value = interfaceScale,
                            onValueChange = { viewModel.setInterfaceScale(it) },
                            valueRange = 0.85f..1.20f,
                            steps = 6
                        )
                    }
                }
            }

            // 3. Overlays & Library Section
            item(key = "sec_library") {
                SettingsCardGroup(title = "LIBRARY & OVERLAYS") {
                    SettingsToggleRow(
                        title = "Picture-in-Picture Mode",
                        subtitle = "Shrink into a floating mini-window when leaving the app while playing",
                        checked = pipEnabled,
                        onCheckedChange = { viewModel.setPipEnabled(it) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Default.FileOpen,
                        title = "Import Local Audio Files",
                        subtitle = "Pick MP3, FLAC, WAV, or M4A files directly via Android Picker",
                        onClick = onImportAudio,
                        testTag = "settings_import_audio"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Default.Refresh,
                        title = "Rescan Device Music",
                        subtitle = "Refresh MediaStore library and imported tracks",
                        onClick = {
                            viewModel.loadMedia()
                            viewModel.showMessage("Rescanning local library…")
                        }
                    )
                }
            }

            // 4. Storage & About Section
            item(key = "sec_storage") {
                SettingsCardGroup(title = "STORAGE & ABOUT") {
                    SettingsNavRow(
                        icon = Icons.Default.CleaningServices,
                        title = "Clear Artwork Cache",
                        subtitle = "Purges in-memory and disk thumbnail caches to free RAM & storage",
                        onClick = { viewModel.clearImageCache(context) },
                        testTag = "settings_clear_cache"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Default.Info,
                        title = "VragPlayer Studio",
                        subtitle = "Version 2.0 · Offline Media3 Audio Engine",
                        onClick = { viewModel.showMessage("VragPlayer 2.0 · Running Media3 ExoPlayer") }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showCustomHexDialog) {
        var hexInput by remember { mutableStateOf(accentColor.toHexUpper()) }
        val parsed = remember(hexInput) {
            try {
                val clean = if (hexInput.startsWith("#")) hexInput else "#$hexInput"
                if (clean.length == 7) Color(android.graphics.Color.parseColor(clean)) else null
            } catch (_: Exception) {
                null
            }
        }

        AlertDialog(
            onDismissRequest = { showCustomHexDialog = false },
            title = { Text("Custom Accent Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(parsed ?: accentColor)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it.take(7) },
                            label = { Text("Hex (e.g. #FF6B4A)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        parsed?.let { viewModel.setAccentColor(it) }
                        showCustomHexDialog = false
                    },
                    enabled = parsed != null
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomHexDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCardGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .bounceClick(pressedScale = 0.99f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(pressedScale = 0.99f) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun Color.toHexUpper(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}
