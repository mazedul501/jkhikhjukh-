package com.example.feature_library

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.core.database.HiddenFolderEntity
import com.example.core.database.PlaylistEntity
import com.example.core.database.PlaylistSongCrossRef
import com.example.core.database.SongStatsEntity
import com.example.core.database.SonoraDatabase
import com.example.core.datastore.SettingsRepository
import com.example.core.model.Album
import com.example.core.model.Artist
import com.example.core.model.DuplicateGroup
import com.example.core.model.GenreGroup
import com.example.core.model.MusicFolder
import com.example.core.model.PlaylistUiModel
import com.example.core.model.Song
import com.example.core.utils.SonoraPermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class LibrarySnapshot(
    val songs: List<Song> = emptyList(),
    val allUnfilteredFolders: List<String> = emptyList(),
    val hiddenFolders: Set<String> = emptySet(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
    val genres: List<GenreGroup> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val recentlyAdded: List<Song> = emptyList(),
    val mostPlayed: List<Song> = emptyList(),
    val favorites: List<Song> = emptyList(),
    val duplicates: List<DuplicateGroup> = emptyList(),
    val playlists: List<PlaylistUiModel> = emptyList(),
    val isScanning: Boolean = false,
    val hasPermission: Boolean = false
)

class MusicRepository(
    private val context: Context,
    private val database: SonoraDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val rawMediaStoreSongs = MutableStateFlow<List<Song>>(emptyList())
    private val importedSafSongs = MutableStateFlow<List<Song>>(emptyList())
    private val isScanningFlow = MutableStateFlow(false)
    private val hasPermissionFlow = MutableStateFlow(SonoraPermissions.hasAudioPermission(context))

    // Incremental scan tracking: only queries MediaStore entries newer than lastScanMaxModified when refreshing
    private val cachedSongsById = LinkedHashMap<Long, Song>()
    private var lastFullScanAtMs: Long = 0L

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scope.launch { refreshLibrary(forceFullRescan = false) }
        }
    }

    init {
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
        }
    }

    val playlistsFlow: Flow<List<PlaylistUiModel>> = combine(
        database.playlistDao().observePlaylists(),
        database.playlistDao().observeAllPlaylistSongs()
    ) { playlists, refs ->
        val grouped = refs.groupBy { it.playlistId }
        playlists.map { p ->
            PlaylistUiModel(
                id = p.id,
                name = p.name,
                isFavoritePlaylist = p.isFavoritePlaylist,
                createdAt = p.createdAt,
                songIds = grouped[p.id].orEmpty().sortedBy { it.position }.map { it.songId }
            )
        }
    }

    val libraryState: StateFlow<LibrarySnapshot> = combine(
        combine(rawMediaStoreSongs, importedSafSongs) { ms, saf ->
            (ms + saf).distinctBy { it.id }
        },
        database.songStatsDao().observeAllStats(),
        database.hiddenFolderDao().observeHiddenFolders(),
        settingsRepository.settingsFlow,
        combine(playlistsFlow, isScanningFlow, hasPermissionFlow) { pl, scanning, perm ->
            Triple(pl, scanning, perm)
        }
    ) { rawSongs, statsList, hiddenList, settings, (playlists, scanning, perm) ->
        val statsMap = statsList.associateBy { it.songId }
        val hiddenSet = hiddenList.toSet()
        val minDurationMs = settings.excludeShortUnderSec * 1000L

        val enrichedAll = rawSongs.map { song ->
            val st: SongStatsEntity? = statsMap[song.id]
            if (st != null) {
                song.copy(
                    title = st.customTitle ?: song.title,
                    artist = st.customArtist ?: song.artist,
                    album = st.customAlbum ?: song.album,
                    artworkUri = st.customArtworkUri?.let(Uri::parse) ?: song.artworkUri,
                    playCount = st.playCount,
                    lastPlayedAt = st.lastPlayedAt,
                    isFavorite = st.isFavorite
                )
            } else song
        }

        val allFolderPaths = enrichedAll.map { it.folderPath }.filter { it.isNotBlank() }.distinct().sorted()

        val visibleSongs = enrichedAll.filter { song ->
            song.durationMs >= minDurationMs && song.folderPath !in hiddenSet
        }

        val albums = visibleSongs
            .groupBy { it.albumId to it.album }
            .map { (key, list) ->
                Album(
                    id = key.first,
                    title = key.second,
                    artist = list.first().artist,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri },
                    songCount = list.size,
                    songs = list
                )
            }
            .sortedBy { it.title.lowercase(Locale.getDefault()) }

        val artists = visibleSongs
            .groupBy { it.artist }
            .map { (name, list) ->
                Artist(
                    name = name,
                    songCount = list.size,
                    albumCount = list.map { it.album }.distinct().size,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri },
                    songs = list
                )
            }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }

        val folders = visibleSongs
            .groupBy { it.folderPath }
            .map { (path, list) ->
                MusicFolder(
                    path = path,
                    name = list.first().folderName,
                    songCount = list.size,
                    songs = list
                )
            }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }

        val genres = visibleSongs
            .groupBy { it.genre.ifBlank { "Other" } }
            .map { (name, list) -> GenreGroup(name = name, songCount = list.size, songs = list) }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }

        val duplicates = detectDuplicates(visibleSongs)

        LibrarySnapshot(
            songs = visibleSongs,
            allUnfilteredFolders = allFolderPaths,
            hiddenFolders = hiddenSet,
            albums = albums,
            artists = artists,
            folders = folders,
            genres = genres,
            recentlyPlayed = visibleSongs.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt },
            recentlyAdded = visibleSongs.sortedByDescending { it.dateAddedSec },
            mostPlayed = visibleSongs.filter { it.playCount > 0 }.sortedByDescending { it.playCount },
            favorites = visibleSongs.filter { it.isFavorite },
            duplicates = duplicates,
            playlists = playlists,
            isScanning = scanning,
            hasPermission = perm
        )
    }.stateIn(scope, SharingStarted.Eagerly, LibrarySnapshot())

    suspend fun refreshLibrary(forceFullRescan: Boolean = false) {
        val granted = SonoraPermissions.hasAudioPermission(context)
        hasPermissionFlow.value = granted
        if (!granted) {
            rawMediaStoreSongs.value = emptyList()
            return
        }
        isScanningFlow.value = true
        try {
            val scanned = withContext(Dispatchers.IO) {
                scanMediaStoreIncremental(forceFullRescan)
            }
            rawMediaStoreSongs.value = scanned
        } finally {
            isScanningFlow.value = false
        }
    }

    private fun scanMediaStoreIncremental(forceFullRescan: Boolean): List<Song> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val currentIds = HashSet<Long>()
        val nowMs = System.currentTimeMillis()
        val shouldRebuild = forceFullRescan || cachedSongsById.isEmpty() || (nowMs - lastFullScanAtMs > 60_000L)

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    currentIds.add(id)
                    if (!shouldRebuild && cachedSongsById.containsKey(id)) continue

                    val duration = cursor.getLong(durCol)
                    if (duration <= 0L) continue
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    val displayName = cursor.getString(displayCol) ?: "Unknown"
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: displayName.substringBeforeLast('.')
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Single" else rawAlbum
                    val albumId = cursor.getLong(albumIdCol)

                    val folderPath = when {
                        relPathCol >= 0 -> cursor.getString(relPathCol)?.trimEnd('/') ?: "Internal Storage"
                        dataCol >= 0 -> cursor.getString(dataCol)?.let { File(it).parent } ?: "Internal Storage"
                        else -> "Internal Storage"
                    }
                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Music" }
                    val genre = if (genreCol >= 0) cursor.getString(genreCol).orEmpty() else ""

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
                    } else null

                    cachedSongsById[id] = Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = duration,
                        contentUri = contentUri,
                        artworkUri = artUri,
                        folderPath = folderPath,
                        folderName = folderName,
                        genre = genre,
                        dateAddedSec = cursor.getLong(dateAddedCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        mimeType = mime,
                        displayName = displayName
                    )
                }
            }
        }

        // Remove deleted files incrementally
        cachedSongsById.keys.retainAll(currentIds)
        if (shouldRebuild) lastFullScanAtMs = nowMs
        return cachedSongsById.values.toList()
    }

    /**
     * Imports a user-selected audio document via Android Storage Access Framework (SAF)
     * without requiring broad storage permissions.
     */
    suspend fun importAudioUri(uri: Uri): Song? = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "Imported Track"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) displayName = c.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = c.getLong(sizeIdx)
                }
            }

            val retriever = MediaMetadataRetriever()
            var title = displayName.substringBeforeLast('.')
            var artist = "Unknown Artist"
            var album = "Imported"
            var durationMs = 0L
            var genre = ""

            runCatching {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationMs = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                    ?.let { genre = it }
            }
            runCatching { retriever.release() }

            val stableId = -kotlin.math.abs(uri.toString().hashCode().toLong()).coerceAtLeast(1L)
            val song = Song(
                id = stableId,
                title = title,
                artist = artist,
                album = album,
                albumId = 0L,
                durationMs = durationMs.coerceAtLeast(1000L),
                contentUri = uri,
                artworkUri = null,
                folderPath = "Imported Files",
                folderName = "Imported Files",
                genre = genre,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                sizeBytes = sizeBytes,
                mimeType = context.contentResolver.getType(uri) ?: "audio/*",
                displayName = displayName
            )
            importedSafSongs.value = (importedSafSongs.value.filterNot { it.id == stableId } + song)
            song
        }.getOrNull()
    }

    suspend fun toggleFavorite(songId: Long): Boolean = database.songStatsDao().toggleFavorite(songId)

    suspend fun updateSongTags(
        songId: Long,
        title: String,
        artist: String,
        album: String,
        artworkUri: String?
    ) {
        database.songStatsDao().updateTags(songId, title, artist, album, artworkUri)
    }

    suspend fun hideFolder(folderPath: String) {
        database.hiddenFolderDao().hideFolder(HiddenFolderEntity(folderPath))
    }

    suspend fun unhideFolder(folderPath: String) {
        database.hiddenFolderDao().unhideFolder(folderPath)
    }

    // Playlists
    suspend fun createPlaylist(name: String, isFavoritePlaylist: Boolean = false): Long =
        database.playlistDao().insertPlaylist(
            PlaylistEntity(name = name.trim(), isFavoritePlaylist = isFavoritePlaylist)
        )

    suspend fun renamePlaylist(playlistId: Long, newName: String) =
        database.playlistDao().renamePlaylist(playlistId, newName.trim())

    suspend fun toggleFavoritePlaylist(playlistId: Long, isFavorite: Boolean) =
        database.playlistDao().setFavoritePlaylist(playlistId, isFavorite)

    suspend fun deletePlaylist(playlistId: Long) =
        database.playlistDao().deletePlaylist(playlistId)

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPos = database.playlistDao().getMaxPosition(playlistId) + 1
        database.playlistDao().insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, nextPos))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        database.playlistDao().removeSongFromPlaylist(playlistId, songId)

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) =
        database.playlistDao().reorderPlaylistSongs(playlistId, orderedSongIds)

    companion object {
        fun detectDuplicates(songs: List<Song>): List<DuplicateGroup> {
            return songs
                .groupBy { song ->
                    val normTitle = song.title.lowercase(Locale.ROOT)
                        .replace(Regex("[^\\p{L}\\p{N}]"), "")
                    val normArtist = song.artist.lowercase(Locale.ROOT)
                        .replace(Regex("[^\\p{L}\\p{N}]"), "")
                    val durBucket = song.durationMs / 3000L
                    "$normTitle|$normArtist|$durBucket"
                }
                .filter { (_, group) -> group.size > 1 }
                .map { (key, group) ->
                    DuplicateGroup(
                        key = key,
                        title = group.first().title,
                        artist = group.first().artist,
                        songs = group
                    )
                }
        }
    }
}
