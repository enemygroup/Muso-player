package com.musoplayer.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musoplayer.app.R
import com.musoplayer.app.ui.MusoViewModel
import com.musoplayer.app.ui.components.EmptyMessage
import com.musoplayer.app.ui.components.GlassCard
import com.musoplayer.app.ui.components.LibraryGate
import com.musoplayer.app.ui.components.PlayActionRow
import com.musoplayer.app.ui.components.SectionHeader
import com.musoplayer.app.ui.components.SongArtwork
import com.musoplayer.app.ui.components.SongRow
import com.musoplayer.app.ui.components.artworkFor
import com.musoplayer.app.ui.theme.MusoColors
import com.musoplayer.app.ui.theme.neumorphic
import kotlin.random.Random

@Composable
fun HomeScreen(
    vm: MusoViewModel,
    onOpenSearch: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val library by vm.library.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val recent by vm.recentSongs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val overrides by vm.artworkOverrides.collectAsStateWithLifecycle()
    val playback by vm.playback.state.collectAsStateWithLifecycle()

    LibraryGate(library, onRequestPermission) {
        if (songs.isEmpty()) {
            EmptyMessage("No music found on this device.")
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.muso_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "MUSO PLAYER",
                            color = MusoColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .neumorphic(corner = 20.dp, depth = 4.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenSearch)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = MusoColors.TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Search", color = MusoColors.TextSecondary, fontSize = 14.sp)
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Music Never Ends",
                                    color = MusoColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                )
                                Text(
                                    "Your Music. Your World.",
                                    color = MusoColors.TextSecondary,
                                    fontSize = 13.sp,
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.headphone_hero),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(104.dp),
                            )
                        }
                        PlayActionRow(
                            enabled = songs.isNotEmpty(),
                            onPlayAll = { vm.playback.playQueue(songs, 0, false, overrides) },
                            onShuffle = {
                                vm.playback.playQueue(songs, Random.nextInt(songs.size), true, overrides)
                            },
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    item { SectionHeader("Recently Played") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(recent, key = { it.id }) { song ->
                                Column(
                                    modifier = Modifier
                                        .width(110.dp)
                                        .clickable {
                                            vm.playback.playQueue(recent, recent.indexOf(song), false, overrides)
                                        },
                                ) {
                                    SongArtwork(artworkFor(song.id, song.albumId, overrides), 110.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        song.title,
                                        color = MusoColors.TextPrimary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                item { SectionHeader("Artists") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(artists, key = { it.name }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(76.dp)
                                    .clickable { onOpenArtist(artist.name) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x33FFFFFF))
                                        .border(1.dp, MusoColors.Border, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        artist.name.firstOrNull()?.uppercase() ?: "?",
                                        color = MusoColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    artist.name,
                                    color = MusoColors.TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                item { SectionHeader("Albums") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albums, key = { it.id }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(130.dp)
                                    .clickable { onOpenAlbum(album.id) },
                            ) {
                                SongArtwork(album.artworkUri, 130.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    album.name,
                                    color = MusoColors.TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${album.songCount} songs",
                                    color = MusoColors.TextSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }

                item { SectionHeader("All Songs") }
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song = song,
                        artworkUri = artworkFor(song.id, song.albumId, overrides),
                        onHold = { vm.openSongMenu(song) },
                        isCurrent = song.id == playback.songId,
                        onClick = { vm.playback.playQueue(songs, index, false, overrides) },
                    )
                }
            }
        }
    }
}
