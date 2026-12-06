package com.lalusic.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.lalusic.data.db.Song
import com.lalusic.util.playUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RepeatMode { OFF, ALL, ONE }

data class QueueEntry(
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: String?,
    val durationMs: Long
)

data class PlayerState(
    val connected: Boolean = false,
    val currentSongId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val bufferedMs: Long = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val speed: Float = 1.0f,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1
) {
    val hasTrack: Boolean get() = currentSongId != null
}

class PlayerConnection(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainExecutor = androidx.core.content.ContextCompat.getMainExecutor(context)
    private var controller: MediaController? = null
    private var positionJob: Job? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            pushState(player)
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.onSuccess { newController ->
                controller = newController
                newController.addListener(listener)
                pushState(newController)
                startPositionUpdates()
            }
        }, mainExecutor)
    }

    fun release() {
        positionJob?.cancel()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        _state.value = PlayerState()
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (true) {
                controller?.let { pushState(it, includePosition = true) }
                delay(500)
            }
        }
    }

    private fun pushState(player: Player, includePosition: Boolean = true) {
        val mediaItem = player.currentMediaItem
        val metadata = mediaItem?.mediaMetadata
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        _state.value = PlayerState(
            connected = true,
            currentSongId = mediaItem?.mediaId?.toLongOrNull(),
            title = metadata?.title?.toString().orEmpty(),
            artist = metadata?.artist?.toString().orEmpty(),
            album = metadata?.albumTitle?.toString().orEmpty(),
            artworkUri = metadata?.artworkUri?.toString(),
            durationMs = if (player.duration > 0) player.duration else 0,
            positionMs = if (includePosition) player.currentPosition.coerceAtLeast(0) else _state.value.positionMs,
            bufferedMs = player.bufferedPosition.coerceAtLeast(0),
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeat,
            speed = player.playbackParameters.speed,
            queue = (0 until player.mediaItemCount).map { i ->
                val item = player.getMediaItemAt(i)
                QueueEntry(
                    songId = item.mediaId.toLongOrNull() ?: 0L,
                    title = item.mediaMetadata.title?.toString().orEmpty(),
                    artist = item.mediaMetadata.artist?.toString().orEmpty(),
                    album = item.mediaMetadata.albumTitle?.toString().orEmpty(),
                    artworkUri = item.mediaMetadata.artworkUri?.toString(),
                    durationMs = 0
                )
            },
            currentIndex = player.currentMediaItemIndex
        )
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val items = songs.map { song ->
            PlaybackService.mediaItemFor(
                id = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                artworkUri = song.artworkUri,
                uri = song.playUri().toString(),
                durationMs = song.duration
            )
        }
        c.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun playSong(song: Song) {
        val c = controller ?: return
        val item = PlaybackService.mediaItemFor(
            song.id, song.title, song.artist, song.album, song.artworkUri,
            song.playUri().toString(), song.duration
        )
        c.setMediaItem(item)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun play() { controller?.play() }
    fun pause() { controller?.pause() }

    fun next() { controller?.seekToNextMediaItem() }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 4000) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs) }

    fun seekToQueueIndex(index: Int, positionMs: Long = 0L) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, positionMs)
        }
    }

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val target = (c.currentPosition + deltaMs).coerceIn(0, maxOf(c.duration, 0))
        c.seekTo(target)
    }

    fun setShuffle(enabled: Boolean) { controller?.shuffleModeEnabled = enabled }
    fun setRepeatMode(mode: RepeatMode) {
        controller?.repeatMode = when (mode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setSpeed(speed: Float) {
        controller?.playbackParameters = PlaybackParameters(speed)
    }

    fun addToQueue(songs: List<Song>) {
        val c = controller ?: return
        val items = songs.map { song ->
            PlaybackService.mediaItemFor(
                song.id, song.title, song.artist, song.album, song.artworkUri,
                song.playUri().toString(), song.duration
            )
        }
        c.addMediaItems(items)
    }

    fun playNext(songs: List<Song>) {
        val c = controller ?: return
        val items = songs.map { song ->
            PlaybackService.mediaItemFor(
                song.id, song.title, song.artist, song.album, song.artworkUri,
                song.playUri().toString(), song.duration
            )
        }
        val index = c.currentMediaItemIndex
        c.addMediaItems(index + 1, items)
    }

    fun removeFromQueue(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        controller?.moveMediaItem(from, to)
    }

    fun clearQueue() {
        controller?.setMediaItems(emptyList())
    }

    fun removeFromQueue(songId: Long) {
        val c = controller ?: return
        for (i in 0 until c.mediaItemCount) {
            if (c.getMediaItemAt(i).mediaId.toLongOrNull() == songId) {
                c.removeMediaItem(i)
                break
            }
        }
    }

    fun isInQueue(songId: Long): Boolean =
        controller?.let { c ->
            (0 until c.mediaItemCount).any { index ->
                c.getMediaItemAt(index).mediaId.toLongOrNull() == songId
            }
        } ?: false
}
