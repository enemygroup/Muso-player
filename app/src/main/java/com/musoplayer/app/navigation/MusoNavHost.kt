package com.musoplayer.app.navigation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.musoplayer.app.permissions.AudioPermission
import com.musoplayer.app.permissions.NotificationPermission
import com.musoplayer.app.permissions.StartupPermissions
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.about.AboutScreen
import com.musoplayer.app.ui.animation.AnimationStudioScreen
import com.musoplayer.app.ui.equalizer.EqualizerScreen
import com.musoplayer.app.ui.settings.AppearanceScreen
import com.musoplayer.app.ui.components.MiniPlayer
import com.musoplayer.app.ui.download.DownloadScreen
import com.musoplayer.app.ui.home.AlbumDetailScreen
import com.musoplayer.app.ui.home.ArtistDetailScreen
import com.musoplayer.app.ui.home.HomeScreen
import com.musoplayer.app.ui.menu.SongActionHost
import com.musoplayer.app.ui.player.NowPlayingScreen
import com.musoplayer.app.ui.playlist.PlaylistDetailScreen
import com.musoplayer.app.ui.playlist.PlaylistsScreen
import com.musoplayer.app.ui.queue.QueueScreen
import com.musoplayer.app.ui.search.SearchScreen
import com.musoplayer.app.ui.settings.PrivacyScreen
import com.musoplayer.app.ui.settings.SettingsScreen
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.widget.WidgetSettingsScreen
import com.musoplayer.app.ui.theme.neumorphic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
object Routes {
    const val HOME = "home"
    const val PLAYLISTS = "playlists"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val ANIMATION_STUDIO = "animation_studio"
    const val EQUALIZER = "equalizer"
    const val WIDGET_SETTINGS = "widget_settings"
    const val APPEARANCE = "appearance"
    const val NOW_PLAYING = "now_playing"
    const val QUEUE = "queue"
    const val SEARCH = "search"
    const val PLAYLIST = "playlist/{playlistId}"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistName}"

    fun playlist(id: Long) = "playlist/$id"
    fun album(id: Long) = "album/$id"
    fun artist(name: String) = "artist/${Uri.encode(name)}"
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Filled.Home),
    BottomTab(Routes.PLAYLISTS, "Playlist", Icons.Filled.QueueMusic),
    BottomTab(Routes.DOWNLOADS, "Download", Icons.Filled.Download),
    BottomTab(Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

@Composable
private fun MusoBottomBar(selectedRoute: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .neumorphic(corner = 24.dp, depth = 6.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        bottomTabs.forEach { tab ->
            val selected = tab.route == selectedRoute
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onSelect(tab.route) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, contentDescription = tab.label, tint = MusoColors.TextPrimary, modifier = Modifier.size(22.dp))
                Text(
                    tab.label,
                    fontSize = 11.sp,
                    color = if (selected) MusoColors.TextPrimary else MusoColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
fun MusoRoot() {
    val vm: MusoViewModel = viewModel()
    val context = LocalContext.current
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()
    val playback by vm.playback.state.collectAsStateWithLifecycle()
    val openNowPlaying by NavRequests.openNowPlaying.collectAsStateWithLifecycle()
    LaunchedEffect(openNowPlaying) {
        if (openNowPlaying) {
            nav.navigate(Routes.NOW_PLAYING)
            NavRequests.consume()
        }
    }
    val animation by vm.animationSettings.collectAsStateWithLifecycle()

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.refreshLibrary()
    }
    val requestAudio: () -> Unit = { audioLauncher.launch(AudioPermission.required) }

    LaunchedEffect(Unit) {
        if (AudioPermission.isGranted(context)) vm.refreshLibrary()
    }

    // Ask for all permissions as soon as the app opens (audio, notifications, nearby devices).
    StartupPermissions(onDone = { vm.refreshLibrary() })

    // Notification permission is asked once, when playback first starts. Playback works without it.
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }
    var askedNotification by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playback.isPlaying) {
        val permission = NotificationPermission.required
        if (playback.isPlaying && permission != null && !askedNotification && !NotificationPermission.isGranted(context)) {
            askedNotification = true
            notificationLauncher.launch(permission)
        }
    }

    fun navigateToTab(route: String) {
        nav.navigate(route) {
            popUpTo(nav.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    SongActionHost(vm = vm)

    val rootRoutes = setOf(Routes.HOME, Routes.PLAYLISTS, Routes.DOWNLOADS, Routes.SETTINGS)
    val showBottomBar = currentRoute in rootRoutes
    val showMiniPlayer = playback.songId != null && currentRoute != Routes.NOW_PLAYING

    Scaffold(
        containerColor = MusoColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically { it } + fadeIn(tween(260)),
                    exit = slideOutVertically { it } + fadeOut(tween(200)),
                ) {
                    MiniPlayer(
                        state = playback,
                        onOpen = { nav.navigate(Routes.NOW_PLAYING) },
                        onToggle = { vm.playback.togglePlayPause() },
                        onNext = { vm.playback.next() },
                        animation = animation,
                    )
                }
                if (showBottomBar) {
                    MusoBottomBar(selectedRoute = currentRoute, onSelect = ::navigateToTab)
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(320)) + slideInHorizontally(tween(320)) { it / 8 } },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(320)) },
            popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 8 } },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    vm = vm,
                    onOpenSearch = { nav.navigate(Routes.SEARCH) },
                    onOpenAlbum = { nav.navigate(Routes.album(it)) },
                    onOpenArtist = { nav.navigate(Routes.artist(it)) },
                    onRequestPermission = requestAudio,
                )
            }
            composable(Routes.PLAYLISTS) {
                PlaylistsScreen(vm = vm, onOpenPlaylist = { nav.navigate(Routes.playlist(it)) })
            }
            composable(
                Routes.PLAYLIST,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
            ) { entry ->
                PlaylistDetailScreen(
                    vm = vm,
                    playlistId = entry.arguments?.getLong("playlistId") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.DOWNLOADS) {
                DownloadScreen(vm = vm, onRequestPermission = requestAudio)
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    vm = vm,
                    onOpenAbout = { nav.navigate(Routes.ABOUT) },
                    onOpenPrivacy = { nav.navigate(Routes.PRIVACY) },
                    onOpenAnimationStudio = { nav.navigate(Routes.ANIMATION_STUDIO) },
                    onOpenEqualizer = { nav.navigate(Routes.EQUALIZER) },
                    onOpenWidgetSettings = { nav.navigate(Routes.WIDGET_SETTINGS) },
                    onOpenAppearance = { nav.navigate(Routes.APPEARANCE) },
                    onOpenAppSettings = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                        )
                    },
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { nav.popBackStack() },
                    onPrivacyClick = { nav.navigate(Routes.PRIVACY) },
                )
            }
            composable(Routes.APPEARANCE) {
                AppearanceScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.WIDGET_SETTINGS) {
                WidgetSettingsScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.EQUALIZER) {
                EqualizerScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.ANIMATION_STUDIO) {
                AnimationStudioScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.PRIVACY) {
                PrivacyScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.NOW_PLAYING) {
                NowPlayingScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenQueue = { nav.navigate(Routes.QUEUE) },
                )
            }
            composable(Routes.QUEUE) {
                QueueScreen(vm = vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenAlbum = { nav.navigate(Routes.album(it)) },
                    onOpenArtist = { nav.navigate(Routes.artist(it)) },
                    onOpenPlaylist = { nav.navigate(Routes.playlist(it)) },
                )
            }
            composable(
                Routes.ALBUM,
                arguments = listOf(navArgument("albumId") { type = NavType.LongType }),
            ) { entry ->
                AlbumDetailScreen(
                    vm = vm,
                    albumId = entry.arguments?.getLong("albumId") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                Routes.ARTIST,
                arguments = listOf(navArgument("artistName") { type = NavType.StringType }),
            ) { entry ->
                ArtistDetailScreen(
                    vm = vm,
                    artistName = Uri.decode(entry.arguments?.getString("artistName").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onOpenAlbum = { nav.navigate(Routes.album(it)) },
                )
            }
        }
    }
}
