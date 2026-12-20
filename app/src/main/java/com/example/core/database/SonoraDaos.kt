package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY isFavoritePlaylist DESC, createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId ASC, position ASC")
    fun observeAllPlaylistSongs(): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeSongIdsForPlaylist(playlistId: Long): Flow<List<Long>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String)

    @Query("UPDATE playlists SET isFavoritePlaylist = :isFavorite WHERE id = :playlistId")
    suspend fun setFavoritePlaylist(playlistId: Long, isFavorite: Boolean)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Transaction
    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        clearPlaylistSongs(playlistId)
        orderedSongIds.forEachIndexed { index, songId ->
            insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, index))
        }
    }
}

@Dao
interface SongStatsDao {
    @Query("SELECT * FROM song_stats")
    fun observeAllStats(): Flow<List<SongStatsEntity>>

    @Query("SELECT * FROM song_stats WHERE songId = :songId")
    suspend fun getStats(songId: Long): SongStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: SongStatsEntity)

    @Transaction
    suspend fun recordPlay(songId: Long, timestamp: Long = System.currentTimeMillis()) {
        val current = getStats(songId) ?: SongStatsEntity(songId = songId)
        upsertStats(current.copy(playCount = current.playCount + 1, lastPlayedAt = timestamp))
    }

    @Transaction
    suspend fun toggleFavorite(songId: Long): Boolean {
        val current = getStats(songId) ?: SongStatsEntity(songId = songId)
        val next = !current.isFavorite
        upsertStats(current.copy(isFavorite = next))
        return next
    }

    @Transaction
    suspend fun updateTags(
        songId: Long,
        title: String?,
        artist: String?,
        album: String?,
        artworkUri: String?
    ) {
        val current = getStats(songId) ?: SongStatsEntity(songId = songId)
        upsertStats(
            current.copy(
                customTitle = title?.takeIf { it.isNotBlank() },
                customArtist = artist?.takeIf { it.isNotBlank() },
                customAlbum = album?.takeIf { it.isNotBlank() },
                customArtworkUri = artworkUri ?: current.customArtworkUri
            )
        )
    }
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM song_lyrics WHERE songId = :songId")
    fun observeLyrics(songId: Long): Flow<LyricsEntity?>

    @Query("SELECT * FROM song_lyrics WHERE songId = :songId")
    suspend fun getLyrics(songId: Long): LyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(lyrics: LyricsEntity)

    @Query("DELETE FROM song_lyrics WHERE songId = :songId")
    suspend fun deleteLyrics(songId: Long)
}

@Dao
interface HiddenFolderDao {
    @Query("SELECT folderPath FROM hidden_folders")
    fun observeHiddenFolders(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideFolder(entity: HiddenFolderEntity)

    @Query("DELETE FROM hidden_folders WHERE folderPath = :folderPath")
    suspend fun unhideFolder(folderPath: String)
}

@Dao
interface SavedQueueDao {
    @Query("SELECT * FROM saved_queue ORDER BY position ASC")
    suspend fun getSavedQueue(): List<SavedQueueEntity>

    @Query("DELETE FROM saved_queue")
    suspend fun clearQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SavedQueueEntity>)

    @Transaction
    suspend fun replaceQueue(items: List<SavedQueueEntity>) {
        clearQueue()
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Dao
interface CreativeProjectDao {
    @Query("SELECT * FROM creative_projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<CreativeProjectEntity>>

    @Query("SELECT * FROM creative_projects WHERE id = :id")
    suspend fun getProjectById(id: Long): CreativeProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: CreativeProjectEntity): Long

    @Query("UPDATE creative_projects SET name = :newName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: Long, newName: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM creative_projects WHERE id = :id")
    suspend fun deleteProject(id: Long)
}
