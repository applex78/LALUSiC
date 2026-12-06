package com.lalusic.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lalusic.LALusicApp
import com.lalusic.data.MediaScanner
import com.lalusic.data.db.Playlist
import com.lalusic.data.db.PlaylistSong
import com.lalusic.data.db.Song
import com.lalusic.data.prefs.SettingsStore
import com.lalusic.data.prefs.ThemeMode
import com.lalusic.data.prefs.UserPreferences
import com.lalusic.player.AudioEffectsController
import com.lalusic.player.PlayerConnection
import com.lalusic.player.PlayerState
import com.lalusic.player.RepeatMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortField { TITLE, ARTIST, ALBUM, DATE_ADDED, DURATION }
enum class SortOrder { ASCENDING, DESCENDING }

data class LibraryTab(val key: String, val label: String)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LALusicApp
    private val db = app.database
    private val dao = db.songDao()
    private val playlistDao = db.playlistDao()
    private val historyDao = db.historyDao()
    private val store: SettingsStore = app.settings
    val player: PlayerConnection = app.player

    val playerState: StateFlow<PlayerState> = player.state

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanMessage = MutableStateFlow<String?>(null)
    val scanMessage: StateFlow<String?> = _scanMessage.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _sortField = MutableStateFlow(SortField.TITLE)
    val sortField: StateFlow<SortField> = _sortField.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _libraryTab = MutableStateFlow("songs")
    val libraryTab: StateFlow<String> = _libraryTab.asStateFlow()

    private val _sleepTimerEnd = MutableStateFlow<Long?>(null)
    val sleepTimerEnd: StateFlow<Long?> = _sleepTimerEnd.asStateFlow()

    private var sleepJob: Job? = null
    private var sleepAtTrackEnd: Boolean = false
    private var lastTrackId: Long? = null

    val preferences: StateFlow<UserPreferences> = store.prefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())
    val onboarded: StateFlow<Boolean> = store.onboarded
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val recentSearches: StateFlow<List<String>> = store.recentSearches
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allSongs: StateFlow<List<Song>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<Song>> = dao.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentlyAdded: StateFlow<List<Song>> = dao.observeRecentlyAdded()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mostPlayed: StateFlow<List<Song>> = dao.observeMostPlayed()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentlyPlayed: StateFlow<List<Song>> = dao.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val continueListening: StateFlow<Song?> = dao.observeContinueListening()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val playlists = playlistDao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val songCount = dao.observeCount().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val artistCount = dao.observeArtistCount().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val albumCount = dao.observeAlbumCount().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val totalDuration = dao.observeTotalDuration().stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val sortedSongs: StateFlow<List<Song>> = combine(allSongs, sortField, sortOrder) { songs, field, order ->
        val comparator = when (field) {
            SortField.TITLE -> compareBy<Song> { it.title.lowercase() }
            SortField.ARTIST -> compareBy<Song> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            SortField.ALBUM -> compareBy<Song> { it.album.lowercase() }.thenBy { it.title.lowercase() }
            SortField.DATE_ADDED -> compareBy { it.dateAdded }
            SortField.DURATION -> compareBy { it.duration }
        }
        if (order == SortOrder.ASCENDING) songs.sortedWith(comparator) else songs.sortedWith(comparator.reversed())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchResults: StateFlow<SearchResults> = combine(allSongs, playlists, _query) { songs, lists, q ->
        if (q.isBlank()) SearchResults()
        else {
            val needle = q.trim().lowercase()
            SearchResults(
                songs = songs.filter {
                    it.title.lowercase().contains(needle) ||
                        it.artist.lowercase().contains(needle) ||
                        it.album.lowercase().contains(needle)
                },
                playlists = lists.filter { it.name.lowercase().contains(needle) }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SearchResults())

    val artists: StateFlow<List<ArtistGroup>> = sortedSongs
        .combine(_sortOrder) { songs, order ->
            val grouped = songs.groupBy { it.artist }
                .map { (artist, list) -> ArtistGroup(artist, list) }
                .sortedBy { it.name.lowercase() }
            if (order == SortOrder.ASCENDING) grouped else grouped.reversed()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<AlbumGroup>> = sortedSongs
        .combine(_sortOrder) { songs, order ->
            val grouped = songs.groupBy { it.album }
                .map { (album, list) ->
                    AlbumGroup(
                        name = album,
                        artist = list.firstOrNull()?.artist.orEmpty(),
                        artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri,
                        songs = list
                    )
                }
                .sortedBy { it.name.lowercase() }
            if (order == SortOrder.ASCENDING) grouped else grouped.reversed()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderGroup>> = sortedSongs
        .map { songs ->
            songs.groupBy { it.filePath.substringBeforeLast('/', "Unknown") }
                .map { (path, list) -> FolderGroup(path, list) }
                .sortedBy { it.path.lowercase() }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            playerState.collect { state ->
                state.currentSongId?.let { id ->
                    recordPlayback(id)
                    if (sleepAtTrackEnd && lastTrackId != null && lastTrackId != id) {
                        sleepAtTrackEnd = false
                        player.pause()
                    }
                    lastTrackId = id
                }
            }
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                AudioEffectsController.setPreset(prefs.eqPreset)
                AudioEffectsController.setBassBoost(prefs.bassBoost)
                AudioEffectsController.setVirtualizer(prefs.virtualizer)
            }
        }
    }

    private suspend fun recordPlayback(songId: Long) {
        val song = dao.byId(songId) ?: return
        if (song.lastPlayedAt != null && System.currentTimeMillis() - song.lastPlayedAt < 1500) return
        dao.incrementPlay(songId)
        historyDao.insert(com.lalusic.data.db.PlaybackHistory(songId = songId))
    }

    fun scanMusic() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _scanMessage.value = null
            try {
                val excluded = preferences.value.excludedFolders
                val scanned = MediaScanner.scan(getApplication(), excluded)
                val existingList = dao.observeAll().first()
                val byKey = existingList.associateBy { it.filePath }
                val merged = scanned.map { song ->
                    val old = byKey[song.filePath]
                    if (old != null) {
                        song.copy(
                            id = old.id,
                            playCount = old.playCount,
                            isFavorite = old.isFavorite,
                            lastPlayedAt = old.lastPlayedAt
                        )
                    } else song
                }
                val keepIds = merged.map { it.id }
                dao.insertAll(merged)
                val aliveList = dao.observeAll().first()
                val aliveIds = aliveList.map { it.id }
                dao.deleteMissing(aliveIds)
                _scanMessage.value = "Imported ${merged.size} tracks"
            } catch (e: Exception) {
                _scanMessage.value = "Scan failed: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun clearScanMessage() { _scanMessage.value = null }

    fun setQuery(value: String) { _query.value = value }

    fun commitSearch(value: String) {
        if (value.isNotBlank()) {
            viewModelScope.launch { store.addRecentSearch(value.trim()) }
        }
    }

    fun clearRecentSearches() { viewModelScope.launch { store.clearRecentSearches() } }

    fun setLibraryTab(tab: String) { _libraryTab.value = tab }
    fun setSortField(field: SortField) { _sortField.value = field }
    fun setSortOrder(order: SortOrder) { _sortOrder.value = order }
    fun toggleSortOrder() {
        _sortOrder.value = if (_sortOrder.value == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { dao.setFavorite(song.id, !song.isFavorite) }
    }

    fun playSongs(songs: List<Song>, index: Int = 0) = player.playQueue(songs, index)
    fun playShuffled(songs: List<Song>) {
        if (songs.isEmpty()) return
        player.setShuffle(true)
        player.playQueue(songs.shuffled())
    }

    fun setShuffle(enabled: Boolean) = player.setShuffle(enabled)
    fun setRepeatMode(mode: RepeatMode) = player.setRepeatMode(mode)
    fun setSpeed(speed: Float) = player.setSpeed(speed)

    fun createPlaylist(name: String, artworkUri: String? = null): Long {
        var id = 0L
        viewModelScope.launch {
            id = playlistDao.insertPlaylist(Playlist(name = name.trim(), artworkUri = artworkUri))
        }
        return id
    }

    fun createPlaylistWithSong(name: String, songId: Long) {
        viewModelScope.launch {
            val newId = playlistDao.insertPlaylist(Playlist(name = name.trim()))
            playlistDao.insertPlaylistSongs(
                listOf(PlaylistSong(playlistId = newId, songId = songId, position = 0))
            )
        }
    }

    fun renamePlaylist(id: Long, name: String) {
        viewModelScope.launch { playlistDao.rename(id, name.trim()) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { playlistDao.deletePlaylist(id) }
    }

    fun setPlaylistFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch { playlistDao.setFavorite(id, favorite) }
    }

    fun addToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch {
            var position = playlistDao.nextPosition(playlistId)
            val existing = playlistDao.songIds(playlistId).toSet()
            val entries = songIds.filter { it !in existing }.map {
                PlaylistSong(playlistId = playlistId, songId = it, position = position++)
            }
            if (entries.isNotEmpty()) {
                playlistDao.insertPlaylistSongs(entries)
                playlistDao.touch(playlistId)
            }
        }
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            playlistDao.removeSong(playlistId, songId)
            playlistDao.touch(playlistId)
        }
    }

    fun reorderPlaylist(playlistId: Long, orderedSongIds: List<Long>) {
        viewModelScope.launch {
            orderedSongIds.forEachIndexed { index, songId ->
                playlistDao.setPosition(playlistId, songId, index)
            }
            playlistDao.touch(playlistId)
        }
    }

    fun playlistSongs(playlistId: Long): StateFlow<List<Song>> = allSongs
        .map { songs ->
            val ids = playlistDao.songIds(playlistId)
            songs.filter { it.id in ids }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun saveQueueAsPlaylist(name: String): Long {
        var id = 0L
        viewModelScope.launch {
            val newId = playlistDao.insertPlaylist(Playlist(name = name.trim()))
            val songIds = playerState.value.queue.map { it.songId }
            playlistDao.insertPlaylistSongs(
                songIds.mapIndexed { index, songId ->
                    PlaylistSong(playlistId = newId, songId = songId, position = index)
                }
            )
            id = newId
        }
        return id
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerEnd.value = null
            return
        }
        val end = System.currentTimeMillis() + minutes * 60_000L
        _sleepTimerEnd.value = end
        sleepJob = viewModelScope.launch {
            val remaining = end - System.currentTimeMillis()
            if (remaining > 0) delay(remaining)
            player.pause()
            _sleepTimerEnd.value = null
        }
    }

    fun startSleepTimerAtTrackEnd() {
        sleepJob?.cancel()
        sleepAtTrackEnd = true
        _sleepTimerEnd.value = null
    }

    fun stopSleepTimer() {
        sleepAtTrackEnd = false
        sleepJob?.cancel()
        _sleepTimerEnd.value = null
    }

    fun sleepTimerRemainingMs(): Long =
        _sleepTimerEnd.value?.minus(System.currentTimeMillis())?.coerceAtLeast(0) ?: 0

    fun setTheme(mode: ThemeMode) { viewModelScope.launch { store.setTheme(mode) } }
    fun setAccent(color: String) { viewModelScope.launch { store.setAccent(color) } }
    fun setExcludedFolders(folders: Set<String>) { viewModelScope.launch { store.setExcludedFolders(folders) } }
    fun setEqPreset(preset: String) { viewModelScope.launch { store.setEqPreset(preset) } }
    fun setBassBoost(enabled: Boolean) { viewModelScope.launch { store.setBassBoost(enabled) } }
    fun setVirtualizer(enabled: Boolean) { viewModelScope.launch { store.setVirtualizer(enabled) } }
    fun setResumeOnStart(enabled: Boolean) { viewModelScope.launch { store.setResumeOnStart(enabled) } }
    fun setGapless(enabled: Boolean) { viewModelScope.launch { store.setGapless(enabled) } }
    fun setSkipSilence(enabled: Boolean) { viewModelScope.launch { store.setSkipSilence(enabled) } }
    fun setOnboarded(value: Boolean) { viewModelScope.launch { store.setOnboarded(value) } }
    fun resetPreferences() { viewModelScope.launch { store.resetPreferences() } }

    fun clearHistory() { viewModelScope.launch { historyDao.clear() } }

    fun clearLibrary() {
        viewModelScope.launch {
            dao.clear()
            dao.clearFavorites()
        }
    }
}

data class SearchResults(
    val songs: List<Song> = emptyList(),
    val playlists: List<com.lalusic.data.db.PlaylistWithCount> = emptyList()
)

data class ArtistGroup(val name: String, val songs: List<Song>)
data class AlbumGroup(val name: String, val artist: String, val artworkUri: String?, val songs: List<Song>)
data class FolderGroup(val path: String, val songs: List<Song>)
