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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.data.db.Song
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.components.Artwork
import com.lalusic.ui.components.EmptyState
import com.lalusic.ui.components.PlayingIndicator
import com.lalusic.ui.components.PrimaryButton
import com.lalusic.ui.components.SongOverflowMenu
import com.lalusic.ui.components.SongRow
import com.lalusic.ui.theme.Surface

@Composable
fun PlaylistsScreen(
    vm: MusicViewModel,
    onOpenPlaylist: (Long) -> Unit
) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Playlists",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showCreate = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "New playlist", tint = MaterialTheme.colorScheme.primary)
            }
        }

        if (playlists.isEmpty()) {
            EmptyState(
                title = "No playlists yet",
                message = "Create a playlist to group your favourite tracks. Playlists are stored only on this device.",
                actionLabel = "Create playlist",
                onAction = { showCreate = true }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Surface)
                            .clickable { onOpenPlaylist(playlist.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(playlist.artworkUri, size = 64.dp, corner = 16.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${playlist.songCount} tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (playlist.isFavorite) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    if (showCreate) {
        NameDialog(
            title = "New playlist",
            value = newName,
            onValueChange = { newName = it },
            onConfirm = {
                if (newName.isNotBlank()) {
                    vm.createPlaylist(newName)
                    newName = ""
                }
                showCreate = false
            },
            onDismiss = { showCreate = false }
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    vm: MusicViewModel,
    playlistId: Long,
    onBack: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    val playlistSongsFlow = remember(playlistId) { vm.playlistSongs(playlistId) }
    val songs by playlistSongsFlow.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var renameValue by remember(playlistId) { mutableStateOf(playlist?.name.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                playlist?.name ?: "Playlist",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(onClick = { showRename = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { playlist?.let { vm.setPlaylistFavorite(it.id, !it.isFavorite) } }) {
                Icon(
                    if (playlist?.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favourite playlist",
                    tint = if (playlist?.isFavorite == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showDelete = true }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (playlist == null) {
            EmptyState(title = "Playlist not found", message = "This playlist may have been deleted.")
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(playlist.artworkUri, size = 96.dp, corner = 20.dp, showGlow = true)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "${playlist.songCount} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { vm.playSongs(songs); onOpenPlayer() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface)
                            .clickable { vm.playShuffled(songs) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            EmptyState(
                title = "This playlist is empty",
                message = "Use the ⋮ menu on any song to add it to this playlist."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(songs, key = { it.id }) { song ->
                    val index = songs.indexOf(song)
                    SongRow(
                        title = song.title,
                        subtitle = song.artist,
                        artworkUri = song.artworkUri,
                        isActive = playerState.currentSongId == song.id,
                        onClick = { vm.playSongs(songs, index); onOpenPlayer() },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (playerState.currentSongId == song.id && playerState.isPlaying) {
                                    PlayingIndicator(true)
                                    Spacer(Modifier.width(6.dp))
                                }
                                IconButton(onClick = {
                                    val reordered = songs.toMutableList()
                                    if (index > 0) {
                                        val tmp = reordered[index]
                                        reordered[index] = reordered[index - 1]
                                        reordered[index - 1] = tmp
                                        vm.reorderPlaylist(playlistId, reordered.map { it.id })
                                    }
                                }) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    val reordered = songs.toMutableList()
                                    if (index < reordered.lastIndex) {
                                        val tmp = reordered[index]
                                        reordered[index] = reordered[index + 1]
                                        reordered[index + 1] = tmp
                                        vm.reorderPlaylist(playlistId, reordered.map { it.id })
                                    }
                                }) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { vm.removeFromPlaylist(playlistId, song.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showRename) {
        NameDialog(
            title = "Rename playlist",
            value = renameValue,
            onValueChange = { renameValue = it },
            onConfirm = {
                if (renameValue.isNotBlank()) vm.renamePlaylist(playlistId, renameValue)
                showRename = false
            },
            onDismiss = { showRename = false }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete playlist?") },
            text = { Text("This removes \"${playlist?.name}\" from your device. Your audio files are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlaylist(playlistId)
                    showDelete = false
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NameDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Save", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
