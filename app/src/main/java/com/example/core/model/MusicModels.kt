package com.example.core.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val artworkUri: Uri?,
    val folderPath: String,
    val folderName: String,
    val genre: String,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val displayName: String,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val isFavorite: Boolean = false
)

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artworkUri: Uri?,
    val songCount: Int,
    val songs: List<Song>
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val artworkUri: Uri?,
    val songs: List<Song>
)

data class MusicFolder(
    val path: String,
    val name: String,
    val songCount: Int,
    val songs: List<Song>
)

data class GenreGroup(
    val name: String,
    val songCount: Int,
    val songs: List<Song>
)

data class DuplicateGroup(
    val key: String,
    val title: String,
    val artist: String,
    val songs: List<Song>
)

enum class RepeatModeState(val key: String, val label: String) {
    OFF("off", "Repeat Off"),
    ALL("all", "Repeat All"),
    ONE("one", "Repeat One");

    fun next(): RepeatModeState = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }

    companion object {
        fun fromKey(key: String): RepeatModeState = entries.firstOrNull { it.key == key } ?: OFF
    }
}

data class LyricsLine(
    val timestampMs: Long,
    val text: String
)

data class PlaylistUiModel(
    val id: Long,
    val name: String,
    val isFavoritePlaylist: Boolean,
    val createdAt: Long,
    val songIds: List<Long>
)
