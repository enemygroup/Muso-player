package com.musoplayer.app.ui.equalizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.audio.EqualizerPresets
import com.musoplayer.app.audio.EqualizerSettings
import com.musoplayer.app.audio.MusoEqualizer
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.theme.MusoColors

/** Equalizer: presets, five adjustable bands, bass boost and virtualizer. Changes apply to the music right away. */
@Composable
fun EqualizerScreen(vm: MusoViewModel, onBack: () -> Unit) {
    val settings by vm.equalizerSettings.collectAsStateWithLifecycle()
    val gains = EqualizerPresets.gainsFor(settings)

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
            Text("Presets", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            EqualizerPresets.names.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { name ->
                        FilterChip(
                            selected = settings.preset == name,
                            onClick = { update { copy(preset = name) } },
                            label = { Text(name) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Bands", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { update { copy(preset = "Normal", custom = listOf(0f, 0f, 0f, 0f, 0f), bassBoost = 0, virtualizer = 0) } },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Text("Reset Equalizer")
        }
        Spacer(Modifier.height(24.dp))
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
