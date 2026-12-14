package com.musoplayer.app.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.MusoTopBar
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.widget.WidgetRenderer
import com.musoplayer.app.widget.WidgetSettings
import com.musoplayer.app.widget.WidgetSettingsStore

/** Widget Settings: look, corners and what each MUSO widget shows. Saved and applied at once. */
@Composable
fun WidgetSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(WidgetSettingsStore.read(context)) }

    fun change(updated: WidgetSettings) {
        settings = updated
        WidgetSettingsStore.save(context, updated)
        WidgetRenderer.updateAll(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        MusoTopBar(title = "Home Screen Widgets", onBack = onBack)

        GlassCard {
            Text("Background", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.pureBlack, onClick = { change(settings.copy(pureBlack = true)) }, label = { Text("Pure Black") })
                FilterChip(selected = !settings.pureBlack, onClick = { change(settings.copy(pureBlack = false)) }, label = { Text("Dark Grey") })
            }
            Spacer(Modifier.height(10.dp))
            Text("Corners", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.largeCorners, onClick = { change(settings.copy(largeCorners = true)) }, label = { Text("Rounded") })
                FilterChip(selected = !settings.largeCorners, onClick = { change(settings.copy(largeCorners = false)) }, label = { Text("Soft") })
            }
            Spacer(Modifier.height(10.dp))
            Text("Opacity: ${(settings.opacity * 100).toInt()}%", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Slider(
                value = settings.opacity,
                onValueChange = { change(settings.copy(opacity = it)) },
                valueRange = 0.4f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MusoColors.TextPrimary,
                    activeTrackColor = MusoColors.TextPrimary,
                    inactiveTrackColor = Color(0x40FFFFFF),
                ),
            )
        }

        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text("Show on widgets", color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            ToggleRow("Thin white border", settings.border) { change(settings.copy(border = it)) }
            ToggleRow("Album artwork", settings.showArt) { change(settings.copy(showArt = it)) }
            ToggleRow("Song title", settings.showTitle) { change(settings.copy(showTitle = it)) }
            ToggleRow("Artist and album", settings.showArtist) { change(settings.copy(showArtist = it)) }
            ToggleRow("Progress and time", settings.showProgress) { change(settings.copy(showProgress = it)) }
            ToggleRow("Buttons (previous, next, favorite, shuffle, repeat)", settings.showButtons) {
                change(settings.copy(showButtons = it))
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Mini (2x2), Compact (4x1), Premium (4x2) and Expanded (4x4) widgets are in the widget picker. " +
                "These settings apply to all of them.",
            color = MusoColors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = MusoColors.TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
