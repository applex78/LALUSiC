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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lalusic.data.db.Song
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.SortField
import com.lalusic.ui.SortOrder
import com.lalusic.ui.components.Artwork
import com.lalusic.ui.components.EmptyState
import com.lalusic.ui.components.PlayingIndicator
import com.lalusic.ui.components.SongOverflowMenu
import com.lalusic.ui.components.SongRow
import com.lalusic.ui.theme.Surface

@Composable
fun LibraryScreen(
    vm: MusicViewModel,
    onAddToPlaylist: (Song) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val songs by vm.sortedSongs.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val recentlyAdded by vm.recentlyAdded.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sortField by vm.sortField.collectAsStateWithLifecycle()
    val sortOrder by vm.sortOrder.collectAsStateWithLifecycle()
    val libraryTab by vm.libraryTab.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()

    val tabs = listOf("Songs" to Icons.Rounded.MusicNote, "Artists" to Icons.Rounded.Person, "Albums" to Icons.Rounded.Album, "Folders" to Icons.Rounded.Folder, "Recent" to Icons.Rounded.Schedule)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(top = 24.dp)) {
            Text(
                "Library",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { vm.setQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search songs, artists, albums") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.setQuery("") }) {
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
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { (label, icon) ->
                    val selected = label.lowercase().startsWith(libraryTab)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else Surface
                            )
                            .clickable { vm.setLibraryTab(label.lowercase()) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SortMenu(sortField, sortOrder) { field -> vm.setSortField(field) }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surface)
                        .clickable { vm.toggleSortOrder() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        if (sortOrder == SortOrder.ASCENDING) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = "Toggle order",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (songs.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface)
                            .clickable { vm.playShuffled(songs) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle all",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (query.isBlank() && recentSearches.isNotEmpty() && libraryTab == "songs") {
                item {
                    Text(
                        "Recent searches",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                items(recentSearches) { term ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.setQuery(term); vm.commitSearch(term) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(term, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            val visible = if (query.isBlank()) songs else songs.filter {
                it.title.lowercase().contains(query.trim().lowercase()) ||
                    it.artist.lowercase().contains(query.trim().lowercase()) ||
                    it.album.lowercase().contains(query.trim().lowercase())
            }

            when (libraryTab) {
                "songs" -> {
                    if (visible.isEmpty()) {
                        item {
                            EmptyState(
                                title = if (query.isBlank()) "No music found" else "No results",
                                message = if (query.isBlank())
                                    "Scan your device to import local audio files into your library."
                                else "Nothing matched your search. Try a different title, artist or album."
                            )
                        }
                    } else {
                        items(visible, key = { it.id }) { song ->
                            SongRow(
                                title = song.title,
                                subtitle = "${song.artist} • ${song.album}",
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

                "artists" -> {
                    items(artists) { group ->
                        SongRow(
                            title = group.name,
                            subtitle = "${group.songs.size} tracks",
                            artworkUri = group.songs.firstOrNull()?.artworkUri,
                            onClick = { vm.playSongs(group.songs) }
                        )
                    }
                }

                "albums" -> {
                    items(albums) { group ->
                        SongRow(
                            title = group.name,
                            subtitle = "${group.artist} • ${group.songs.size} tracks",
                            artworkUri = group.artworkUri,
                            onClick = { vm.playSongs(group.songs) }
                        )
                    }
                }

                "folders" -> {
                    items(folders) { group ->
                        SongRow(
                            title = group.path.substringAfterLast('/'),
                            subtitle = "${group.songs.size} tracks",
                            artworkUri = group.songs.firstOrNull()?.artworkUri,
                            onClick = { vm.playSongs(group.songs) }
                        )
                    }
                }

                "recent" -> {
                    items(recentlyAdded, key = { it.id }) { song ->
                        SongRow(
                            title = song.title,
                            subtitle = song.artist,
                            artworkUri = song.artworkUri,
                            onClick = { vm.playSongs(recentlyAdded, recentlyAdded.indexOf(song)); onOpenPlayer() },
                            trailing = { SongOverflowMenu(song, vm, onAddToPlaylist) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortMenu(currentField: SortField, currentOrder: SortOrder, onSelect: (SortField) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Surface)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                when (currentField) {
                    SortField.TITLE -> "Title"
                    SortField.ARTIST -> "Artist"
                    SortField.ALBUM -> "Album"
                    SortField.DATE_ADDED -> "Date added"
                    SortField.DURATION -> "Duration"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortField.entries.forEach { field ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (field) {
                                SortField.TITLE -> "Title"
                                SortField.ARTIST -> "Artist"
                                SortField.ALBUM -> "Album"
                                SortField.DATE_ADDED -> "Date added"
                                SortField.DURATION -> "Duration"
                            }
                        )
                    },
                    onClick = { expanded = false; onSelect(field) }
                )
            }
        }
    }
}
