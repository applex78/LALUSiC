package com.lalusic.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val artworkUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean,
    val songCount: Int
)

@Dao
interface SongDao {

    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun byId(id: Long): Song?

    @Query("SELECT * FROM songs WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<Song>>

    @Query("SELECT * FROM songs ORDER BY playCount DESC, title COLLATE NOCASE ASC LIMIT :limit")
    fun observeMostPlayed(limit: Int = 20): Flow<List<Song>>

    @Query("SELECT * FROM songs ORDER BY dateAdded DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int = 20): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 20): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT 1")
    fun observeContinueListening(): Flow<Song?>

    @Query("SELECT COUNT(*) FROM songs")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT artist) FROM songs")
    fun observeArtistCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT album) FROM songs")
    fun observeAlbumCount(): Flow<Int>

    @Query("SELECT SUM(duration) FROM songs")
    fun observeTotalDuration(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<Song>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: Song): Long

    @Update
    suspend fun update(song: Song)

    @Query("UPDATE songs SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE songs SET isFavorite = 1")
    suspend fun favoriteAll()

    @Query("UPDATE songs SET isFavorite = 0")
    suspend fun clearFavorites()

    @Query("UPDATE songs SET playCount = playCount + 1, lastPlayedAt = :time WHERE id = :id")
    suspend fun incrementPlay(id: Long, time: Long = System.currentTimeMillis())

    @Query("DELETE FROM songs WHERE id NOT IN (:keepIds)")
    suspend fun deleteMissing(keepIds: List<Long>)

    @Query("DELETE FROM songs")
    suspend fun clear()

    @Query("UPDATE songs SET lastPlayedAt = NULL, playCount = 0")
    suspend fun resetStats()
}

@Dao
interface PlaylistDao {

    @Transaction
    @Query(
        "SELECT p.id, p.name, p.artworkUri, p.createdAt, p.updatedAt, p.isFavorite, " +
            "(SELECT COUNT(*) FROM playlist_songs ps WHERE ps.playlistId = p.id) AS songCount " +
            "FROM playlists p ORDER BY p.updatedAt DESC"
    )
    fun observePlaylists(): Flow<List<PlaylistWithCount>>

    @Transaction
    @Query(
        "SELECT p.id, p.name, p.artworkUri, p.createdAt, p.updatedAt, p.isFavorite, " +
            "(SELECT COUNT(*) FROM playlist_songs ps WHERE ps.playlistId = p.id) AS songCount " +
            "FROM playlists p WHERE p.id = :id"
    )
    fun observePlaylist(id: Long): Flow<PlaylistWithCount?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun byId(id: Long): Playlist?

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeSongIds(playlistId: Long): Flow<List<Long>>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun songIds(playlistId: Long): List<Long>

    @Insert
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongs(songs: List<PlaylistSong>)

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Query("UPDATE playlists SET name = :name, updatedAt = :time WHERE id = :id")
    suspend fun rename(id: Long, name: String, time: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET artworkUri = :uri, updatedAt = :time WHERE id = :id")
    suspend fun setArtwork(id: Long, uri: String?, time: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearSongs(playlistId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSong(playlistId: Long, songId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Query("UPDATE playlist_songs SET position = :position WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun setPosition(playlistId: Long, songId: Long, position: Int)

    @Query("UPDATE playlists SET updatedAt = :time WHERE id = :id")
    suspend fun touch(id: Long, time: Long = System.currentTimeMillis())
}

@Dao
interface HistoryDao {

    @Query("SELECT * FROM playback_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<PlaybackHistory>>

    @Insert
    suspend fun insert(entry: PlaybackHistory)

    @Query("DELETE FROM playback_history")
    suspend fun clear()

    @Query("DELETE FROM playback_history WHERE playedAt < :threshold")
    suspend fun prune(threshold: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE key = 'settings'")
    fun observe(): Flow<AppSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}
