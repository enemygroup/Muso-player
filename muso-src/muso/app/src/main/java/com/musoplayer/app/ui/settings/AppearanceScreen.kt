package com.musoplayer.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.UiSettings

/** Appearance: light or dark theme, shadow depth, corner radius and compact layout. Changes apply live. */
@Composable
fun AppearanceScreen(vm: MusoViewModel, onBack: () -> Unit) {
    val settings by vm.uiSettings.collectAsStateWithLifecycle()

    fun update(change: UiSettings.() -> UiSettings) {
        vm.updateUiSettings(settings.change())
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
                "Appearance",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
        }

        GlassCard {
            Text("Preview", color = MusoColors.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("Music Never Ends", color = MusoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Your Music. Your World.", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {},
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
            ) {
                Text("Sample button")
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Light theme", color = MusoColors.TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Switch(checked = !settings.dark, onCheckedChange = { light -> update { copy(dark = !light) } })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Compact layout", color = MusoColors.TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Switch(checked = settings.compact, onCheckedChange = { value -> update { copy(compact = value) } })
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Shadow depth (cards and buttons)", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Slider(
                value = settings.shadowScale,
                onValueChange = { v -> update { copy(shadowScale = v) } },
                valueRange = 0.5f..2f,
                colors = sliderColors(),
            )
            Text("Corner radius", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Slider(
                value = settings.cornerScale,
                onValueChange = { v -> update { copy(cornerScale = v) } },
                valueRange = 0.5f..1.5f,
                colors = sliderColors(),
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { vm.updateUiSettings(UiSettings()) },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MusoColors.TextPrimary),
        ) {
            Text("Reset Appearance")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = MusoColors.TextPrimary,
    activeTrackColor = MusoColors.TextPrimary,
    inactiveTrackColor = Color(0x40808080),
)
