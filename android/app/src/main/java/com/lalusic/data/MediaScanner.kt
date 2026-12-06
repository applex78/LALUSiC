package com.lalusic.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.lalusic.data.db.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaScanner {

    private val SUPPORTED_MIME = setOf(
        "audio/mpeg", "audio/mp4", "audio/aac", "audio/flac", "audio/wav",
        "audio/x-wav", "audio/wave", "audio/ogg", "audio/x-mpegurl", "audio/3gpp"
    )

    private val SUPPORTED_EXT = setOf(
        "mp3", "m4a", "aac", "flac", "wav", "ogg", "oga", "3gp", "mp4", "m4b"
    )

    private val ALBUM_ART_BASE = Uri.parse("content://media/external/audio/albumart")

    suspend fun scan(context: Context, excludedFolders: Set<String> = emptySet()): List<Song> =
        withContext(Dispatchers.IO) {
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.SIZE
            )

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
                "${MediaStore.Audio.Media.IS_PODCAST} != 0 OR " +
                "${MediaStore.Audio.Media.IS_AUDIOBOOK} != 0"

            val songs = mutableListOf<Song>()
            val seen = mutableSetOf<String>()

            context.contentResolver.query(collection, projection, selection, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                while (cursor.moveToNext()) {
                    val path = cursor.getStringOrNull(dataCol).orEmpty()
                    val mime = cursor.getStringOrNull(mimeCol)?.lowercase().orEmpty()
                    val ext = path.substringAfterLast('.', "").lowercase()
                    if (mime !in SUPPORTED_MIME && ext !in SUPPORTED_EXT) continue

                    val duration = cursor.getLong(durationCol)
                    if (duration <= 1000) continue

                    val folder = path.substringBeforeLast('/', "")
                    if (excludedFolders.any { folder.startsWith(it) }) continue

                    val mediaId = cursor.getLong(idCol)
                    val key = path.ifBlank { "id:$mediaId" }
                    if (!seen.add(key)) continue

                    val albumId = cursor.getLong(albumIdCol)
                    val artwork = if (albumId > 0) {
                        ContentUris.withAppendedId(ALBUM_ART_BASE, albumId).toString()
                    } else null

                    songs += Song(
                        mediaStoreId = mediaId,
                        title = cursor.getStringOrNull(titleCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                            ?: path.substringAfterLast('/').substringBeforeLast('.'),
                        artist = cursor.getStringOrNull(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                            ?: "Unknown Artist",
                        album = cursor.getStringOrNull(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                            ?: "Unknown Album",
                        duration = duration,
                        filePath = path,
                        artworkUri = artwork,
                        dateAdded = cursor.getLong(addedCol) * 1000,
                        mimeType = mime.takeIf { it.isNotBlank() },
                        sizeBytes = cursor.getLong(sizeCol)
                    )
                }
            }
            songs
        }

    private fun Cursor.getStringOrNull(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null
}
