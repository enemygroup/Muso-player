package com.musoplayer.app.ui.animation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.animation.ANIMATION_STYLE_NAMES
import com.musoplayer.app.animation.AnimationColor
import com.musoplayer.app.animation.AnimationSettings
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.theme.MusoColors

/** Animation Studio: pick a style, tune it, and see a live preview. Every change is saved at once. */
@Composable
fun AnimationStudioScreen(vm: MusoViewModel, onBack: () -> Unit) {
    val settings by vm.animationSettings.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val beatPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) vm.updateAnimationSettings(settings.copy(beatSync = true))
    }

    fun update(change: AnimationSettings.() -> AnimationSettings) {
        vm.updateAnimationSettings(settings.change())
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
                "Animation Studio",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
        }

        GlassCard {
            Text("Live preview", color = MusoColors.TextSecondary, fontSize = 12.sp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                MusoVisualizer(settings = settings, isPlaying = playback.isPlaying, modifier = Modifier.fillMaxSize())
            }
            Text(
                ANIMATION_STYLE_NAMES[settings.style],
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            SwitchRow("Animations", settings.enabled) { value -> update { copy(enabled = value) } }
            SwitchRow("Apply to Now Playing", settings.applyNowPlaying) { value -> update { copy(applyNowPlaying = value) } }
            SwitchRow("Apply to Mini Player", settings.applyMiniPlayer) { value -> update { copy(applyMiniPlayer = value) } }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Beat Sync", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            SwitchRow("Animate with song beats", settings.beatSync) { enabled ->
                if (enabled) beatPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                else update { copy(beatSync = false) }
            }
            Text(
                "Uses the playing track's audio-session waveform for live bass and beat response. Android may ask for audio permission; no recording is saved.",
                color = MusoColors.TextSecondary,
                fontSize = 12.sp,
            )
            SliderRow("Beat sensitivity", settings.beatSensitivity, 0.1f..1f, "%.0f%%".format(settings.beatSensitivity * 100f)) { v -> update { copy(beatSensitivity = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Low" to 0.3f, "Medium" to 0.6f, "High" to 1f).forEach { (label, value) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.beatSensitivity - value) < 0.08f,
                        onClick = { update { copy(beatSensitivity = value) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Customize", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            SliderRow("Speed", settings.speed, 0.25f..2f, "%.2fx".format(settings.speed)) { v -> update { copy(speed = v) } }
            SliderRow("Size", settings.size, 0.5f..1.5f, "%.0f%%".format(settings.size * 100f)) { v -> update { copy(size = v) } }
            SliderRow("Intensity", settings.intensity, 0f..1f, "%.0f%%".format(settings.intensity * 100f)) { v -> update { copy(intensity = v) } }
            SliderRow("Glow", settings.glow, 0f..1f, "%.0f%%".format(settings.glow * 100f)) { v -> update { copy(glow = v) } }
            SliderRow("Transparency", settings.transparency, 0f..1f, "%.0f%%".format(settings.transparency * 100f)) { v -> update { copy(transparency = v) } }

            Spacer(Modifier.height(8.dp))
            Text("Color", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationColor.entries.forEach { option ->
                    FilterChip(
                        selected = settings.color == option,
                        onClick = { update { copy(color = option) } },
                        label = { Text(option.label) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Style", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            ANIMATION_STYLE_NAMES.forEachIndexed { index, name ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { update { copy(style = index) } }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = settings.style == index, onClick = { update { copy(style = index) } })
                    Text(
                        "${index + 1}. $name",
                        color = if (settings.style == index) MusoColors.TextPrimary else MusoColors.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { vm.updateAnimationSettings(AnimationSettings()) },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Text("Reset Settings")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = MusoColors.TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row {
            Text(title, color = MusoColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = MusoColors.TextPrimary, fontSize = 13.sp)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MusoColors.TextPrimary,
                activeTrackColor = MusoColors.TextPrimary,
                inactiveTrackColor = Color(0x40FFFFFF),
            ),
        )
    }
}
