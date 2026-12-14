package com.musoplayer.app.ui.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.audio.BeatAudioMonitor
import com.musoplayer.app.audio.BeatAudioSession
import com.musoplayer.app.audio.EqualizerPresets
import com.musoplayer.app.audio.EqualizerSettings
import com.musoplayer.app.audio.MusoEqualizer
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.TextInputDialog
import com.musoplayer.app.ui.theme.MusoColors

/**
 * Premium equalizer. Changes apply to the audio session of the music that is playing,
 * and the spectrum shows the real frequency levels of that audio.
 */
@Composable
fun EqualizerScreen(vm: MusoViewModel, onBack: () -> Unit) {
    val settings by vm.equalizerSettings.collectAsStateWithLifecycle()
    val canRestore by vm.canRestorePrevious.collectAsStateWithLifecycle()
    val gains = EqualizerPresets.gainsFor(settings)
    var showSavePreset by remember { mutableStateOf(false) }

    // Keep the visualizer running only while this screen is open and music is playing.
    val sessionId by BeatAudioSession.sessionId.collectAsStateWithLifecycle()
    DisposableEffect(sessionId) {
        if (sessionId > 0) BeatAudioMonitor.acquire(sessionId)
        onDispose { if (sessionId > 0) BeatAudioMonitor.release() }
    }

    fun update(change: EqualizerSettings.() -> EqualizerSettings) {
        vm.updateEqualizer(settings.change())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MusoColors.TextPrimary)
            }
            Text(
                "Equalizer",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = settings.enabled, onCheckedChange = { value -> update { copy(enabled = value) } })
        }

        GlassCard {
            Text("Live spectrum", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            if (sessionId > 0) {
                SpectrumBars()
            } else {
                Text(
                    "Play a song to see the live frequency levels.",
                    color = MusoColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Presets", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            EqualizerPresets.allNames(settings).chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { name ->
                        FilterChip(
                            selected = settings.preset == name,
                            onClick = { update { copy(preset = name) } },
                            label = { Text(name, fontSize = 12.sp) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showSavePreset = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
                ) { Text("Save as preset") }
                if (settings.userPresets.any { it.name == settings.preset }) {
                    OutlinedButton(
                        onClick = { vm.deleteUserPreset(settings.preset) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextSecondary),
                    ) { Text("Delete preset") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("10-Band Premium Equalizer", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            EqualizerPresets.labels.forEachIndexed { index, label ->
                BandRow(label = label, gain = gains[index]) { value ->
                    val newCustom = gains.toMutableList().also { it[index] = value }
                    update { copy(preset = "Custom", custom = newCustom) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Effects", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            EffectRow(
                title = "Bass Boost",
                value = settings.bassBoost,
                supported = MusoEqualizer.bassSupported,
            ) { v -> update { copy(bassBoost = v) } }
            EffectRow(
                title = "Virtualizer",
                value = settings.virtualizer,
                supported = MusoEqualizer.virtualizerSupported,
            ) { v -> update { copy(virtualizer = v) } }

            Spacer(Modifier.height(10.dp))
            Text(
                if (MusoEqualizer.reverbSupported) "Reverb" else "Reverb: not available on this phone",
                color = MusoColors.TextSecondary,
                fontSize = 13.sp,
            )
            if (MusoEqualizer.reverbSupported) {
                EqualizerPresets.reverbNames.chunked(4).forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { colIndex, name ->
                            val id = EqualizerPresets.reverbIds[rowIndex * 4 + colIndex]
                            FilterChip(
                                selected = settings.reverb == id,
                                onClick = { update { copy(reverb = id) } },
                                label = { Text(name, fontSize = 12.sp) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { vm.restorePreviousEqualizer() },
                enabled = canRestore,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
            ) { Text("Restore previous") }
            OutlinedButton(
                onClick = {
                    update {
                        copy(preset = "Normal", custom = List(10) { 0f }, bassBoost = 0, virtualizer = 0, reverb = 0)
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
            ) { Text("Reset") }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showSavePreset) {
        TextInputDialog(
            title = "Save preset",
            initialValue = "My preset",
            confirmLabel = "Save",
            onConfirm = { name ->
                vm.saveUserPreset(name)
                showSavePreset = false
            },
            onDismiss = { showSavePreset = false },
        )
    }
}

/** Live spectrum: ten bars, one per equalizer band, driven by the real audio FFT. */
@Composable
private fun SpectrumBars() {
    val bands by BeatAudioMonitor.bands.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        ) {
            val slot = size.width / bands.size
            val barWidth = slot * 0.56f
            bands.forEachIndexed { index, level ->
                val fraction = level.coerceIn(0.04f, 1f)
                val barHeight = size.height * fraction
                val left = index * slot + (slot - barWidth) / 2f
                drawRoundRect(
                    color = Color(0x40FFFFFF),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            EqualizerPresets.labels.forEach { label ->
                Text(
                    label,
                    color = MusoColors.TextSecondary,
                    fontSize = 9.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BandRow(label: String, gain: Float, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row {
            Text(label, color = MusoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(String.format("%+.0f dB", gain), color = MusoColors.TextPrimary, fontSize = 13.sp)
        }
        Slider(
            value = gain,
            onValueChange = onChange,
            valueRange = -12f..12f,
            colors = SliderDefaults.colors(
                thumbColor = MusoColors.TextPrimary,
                activeTrackColor = MusoColors.TextPrimary,
                inactiveTrackColor = Color(0x40FFFFFF),
            ),
        )
    }
}

@Composable
private fun EffectRow(title: String, value: Int, supported: Boolean, onChange: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row {
            Text(title, color = MusoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(
                if (supported) "${value / 10}%" else "Not on this phone",
                color = MusoColors.TextPrimary,
                fontSize = 13.sp,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..1000f,
            enabled = supported,
            colors = SliderDefaults.colors(
                thumbColor = MusoColors.TextPrimary,
                activeTrackColor = MusoColors.TextPrimary,
                inactiveTrackColor = Color(0x40FFFFFF),
            ),
        )
    }
}
