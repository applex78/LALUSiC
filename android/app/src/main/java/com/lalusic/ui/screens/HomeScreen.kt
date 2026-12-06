package com.lalusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.data.db.Song
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.components.Artwork
import com.lalusic.ui.components.EmptyState
import com.lalusic.ui.components.PlayingIndicator
import com.lalusic.ui.components.PrimaryButton
import com.lalusic.ui.components.SectionHeader
import com.lalusic.ui.components.SongOverflowMenu
import com.lalusic.ui.components.SongRow
import com.lalusic.ui.theme.Card
import com.lalusic.ui.theme.Surface
import com.lalusic.util.formatLongDuration
import java.util.Calendar

@Composable
fun HomeScreen(
    vm: MusicViewModel,
    onAddToPlaylist: (Song) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlaylist: (Long) -> Unit
) {
    val allSongs by vm.allSongs.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val recentlyAdded by vm.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val recentlyPlayed by vm.recentlyPlayed.collectAsStateWithLifecycle()
    val continueSong by vm.continueListening.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val songCount by vm.songCount.collectAsStateWithLifecycle()
    val artistCount by vm.artistCount.collectAsStateWithLifecycle()
    val albumCount by vm.albumCount.collectAsStateWithLifecycle()
    val totalDuration by vm.totalDuration.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item { GreetingHeader(vm) }

        item {
            ScanCard(
                isScanning = isScanning,
                songCount = songCount,
                onScan = { vm.scanMusic() }
            )
        }

        if (songCount > 0) {
            item { StatsRow(songCount, artistCount, albumCount, totalDuration ?: 0L) }
        }

        if (continueSong != null) {
            item {
                SectionHeader("Continue listening", "Open") { onOpenPlayer() }
            }
            item {
                ContinueCard(
                    song = continueSong!!,
                    isPlaying = playerState.isPlaying && playerState.currentSongId == continueSong!!.id,
                    onPlay = {
                        vm.playSongs(listOf(continueSong!!), 0)
                        onOpenPlayer()
                    }
                )
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item { SectionHeader("Recently played") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyPlayed) { song ->
                        SongCard(song) { vm.playSongs(recentlyPlayed, recentlyPlayed.indexOf(song)) }
                    }
                }
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item { SectionHeader("Recently added") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyAdded) { song ->
                        SongCard(song) { vm.playSongs(recentlyAdded, recentlyAdded.indexOf(song)) }
                    }
                }
            }
        }

        if (mostPlayed.isNotEmpty()) {
            item { SectionHeader("Most played") }
            items(mostPlayed.take(10)) { song ->
                SongRow(
                    title = song.title,
                    subtitle = "${song.artist} • ${song.playCount} plays",
                    artworkUri = song.artworkUri,
                    isActive = playerState.currentSongId == song.id,
                    onClick = { vm.playSongs(mostPlayed, mostPlayed.indexOf(song)) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (playerState.currentSongId == song.id && playerState.isPlaying) {
                                PlayingIndicator(true)
                                Spacer(Modifier.width(10.dp))
                            }
                            SongOverflowMenu(song, vm, onAddToPlaylist)
                        }
                    }
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item { SectionHeader("Favourite tracks") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(favorites) { song ->
                        SongCard(song) { vm.playSongs(favorites, favorites.indexOf(song)) }
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item { SectionHeader("Your playlists") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists) { playlist ->
                        PlaylistCard(
                            name = playlist.name,
                            songCount = playlist.songCount,
                            artworkUri = playlist.artworkUri,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }
            }
        }

        if (allSongs.isEmpty()) {
            item {
                EmptyState(
                    title = "Your library is empty",
                    message = "Scan your device to import MP3, M4A, AAC, FLAC, WAV and OGG files stored locally. Nothing ever leaves your phone.",
                    actionLabel = "Scan music",
                    onAction = { vm.scanMusic() }
                )
            }
        }
    }
}

@Composable
private fun GreetingHeader(vm: MusicViewModel) {
    val hour = remember { currentHour() }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp)
    ) {
        Text(
            "LALUSiC",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "$greeting",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Your music. Your control. Anytime. Anywhere.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

@Composable
private fun ScanCard(isScanning: Boolean, songCount: Int, onScan: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        Card
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Text(
                "Scan Music",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (songCount == 0) "Find every audio file stored on this device."
                else "$songCount tracks imported • tap to rescan for new files.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(enabled = !isScanning) { onScan() }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Scanning…", style = MaterialTheme.typography.labelLarge, color = Color.White)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Scan device", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StatsRow(songs: Int, artists: Int, albums: Int, duration: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard(Icons.Rounded.MusicNote, "$songs", "Tracks", Modifier.weight(1f))
        StatCard(Icons.Rounded.Person, "$artists", "Artists", Modifier.weight(1f))
        StatCard(Icons.Rounded.Album, "$albums", "Albums", Modifier.weight(1f))
        StatCard(Icons.Rounded.Schedule, formatLongDuration(duration ?: 0L), "Runtime", Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ContinueCard(song: Song, isPlaying: Boolean, onPlay: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surface)
            .clickable(onClick = onPlay)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(song.artworkUri, size = 72.dp, corner = 18.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isPlaying) Icons.Rounded.Headphones else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isPlaying) "Playing now" else "Resume playback",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SongCard(song: Song, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        Artwork(song.artworkUri, size = 150.dp, corner = 18.dp, showGlow = true)
        Spacer(Modifier.height(10.dp))
        Text(
            song.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            song.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlaylistCard(
    name: String,
    songCount: Int,
    artworkUri: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Artwork(artworkUri, size = 150.dp, corner = 18.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "$songCount tracks",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
