package com.musoplayer.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.R
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.MusoTopBar
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.utils.formatSize

@Composable
fun SettingsScreen(
    vm: MusoViewModel,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAnimationStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenWidgetSettings: () -> Unit = {},
    onOpenAppearance: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val totalBytes = remember(songs) { songs.sumOf { it.sizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            "Settings",
            color = MusoColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            modifier = Modifier.padding(vertical = 12.dp),
        )

        GlassCard {
            Text("Storage", color = MusoColors.TextSecondary, fontSize = 13.sp)
            Text(
                "${songs.size} songs • ${formatSize(totalBytes)}",
                color = MusoColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
        }
        Spacer(Modifier.height(12.dp))

        SettingsRow(
            icon = Icons.Filled.Apps,
            title = "Home Screen Widgets",
            subtitle = "Look, corners and what each widget shows",
            onClick = onOpenWidgetSettings,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Refresh,
            title = "Scan Music",
            subtitle = "Refresh the library from device storage",
            onClick = { vm.refreshLibrary() },
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Lock,
            title = "Permissions",
            subtitle = "Manage music access in system settings",
            onClick = onOpenAppSettings,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Palette,
            title = "Appearance",
            subtitle = "Light or dark theme, shadows, corners, layout",
            onClick = onOpenAppearance,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Equalizer,
            title = "Equalizer",
            subtitle = "Presets, bands, bass boost and virtualizer",
            onClick = onOpenEqualizer,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Animation,
            title = "Animation Studio",
            subtitle = "Choose and customize player animations",
            onClick = onOpenAnimationStudio,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Info,
            title = "About Application",
            subtitle = "Version ${com.musoplayer.app.BuildConfig.VERSION_NAME}",
            onClick = onOpenAbout,
        )
        Spacer(Modifier.height(10.dp))
        SettingsRow(
            icon = Icons.Filled.Description,
            title = "Privacy Policy",
            subtitle = "How your data is handled",
            onClick = onOpenPrivacy,
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MusoColors.TextPrimary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = MusoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = MusoColors.TextSecondary, fontSize = 12.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MusoColors.TextSecondary)
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusoColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        MusoTopBar(title = "Privacy Policy", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            Text(
                stringResource(R.string.privacy_policy_body),
                color = MusoColors.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
        }
    }
}
