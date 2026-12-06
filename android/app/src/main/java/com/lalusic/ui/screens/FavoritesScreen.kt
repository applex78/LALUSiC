package com.lalusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.data.db.Song
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.components.EmptyState
import com.lalusic.ui.components.PlayingIndicator
import com.lalusic.ui.components.SongOverflowMenu
import com.lalusic.ui.components.SongRow
import com.lalusic.ui.theme.Surface

@Composable
fun FavoritesScreen(
    vm: MusicViewModel,
    onAddToPlaylist: (Song) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }

    val visible = remember(favorites, search) {
        if (search.isBlank()) favorites
        else favorites.filter {
            it.title.lowercase().contains(search.trim().lowercase()) ||
                it.artist.lowercase().contains(search.trim().lowercase())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(top = 24.dp)) {
            Text(
                "Favourites",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))
            if (favorites.isNotEmpty()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text("Search favourites") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Surface,
                        unfocusedContainerColor = Surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxedAction("Play all", Icons.Rounded.PlayArrow) {
                        vm.playSongs(visible); onOpenPlayer()
                    }
                    BoxedAction("Shuffle", Icons.Rounded.Shuffle) {
                        vm.playShuffled(visible)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        if (favorites.isEmpty()) {
            EmptyState(
                title = "No favourites yet",
                message = "Tap the heart next to any track to keep it here. Your favourites survive restarts."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(visible, key = { it.id }) { song ->
                    SongRow(
                        title = song.title,
                        subtitle = song.artist,
                        artworkUri = song.artworkUri,
                        isActive = playerState.currentSongId == song.id,
                        onClick = { vm.playSongs(visible, visible.indexOf(song)); onOpenPlayer() },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (playerState.currentSongId == song.id && playerState.isPlaying) {
                                    PlayingIndicator(true)
                                    Spacer(Modifier.width(8.dp))
                                }
                                SongOverflowMenu(song, vm, onAddToPlaylist)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxedAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
