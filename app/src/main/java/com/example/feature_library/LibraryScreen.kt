package com.example.feature_library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.SonoraAlbumArt
import com.example.core.design.SonoraEmptyState
import com.example.core.design.sonoraGlass
import com.example.core.model.PlaylistUiModel
import com.example.core.model.Song
import com.example.core.utils.SonoraFormatUtils

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    GENRES("Genres"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    MOST_PLAYED("Most Played")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    library: LibrarySnapshot,
    currentPlayingSongId: Long?,
    onRequestAudioPermission: () -> Unit,
    onRefreshScan: () -> Unit,
    onImportAudioFile: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onUpdateSongTags: (Long, String, String, String, String?) -> Unit,
    onHideFolder: (String) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onCreatePlaylist: (String, Boolean) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
    onReorderPlaylistSongs: (Long, List<Long>) -> Unit,
    onOpenInVisualizer: (Song) -> Unit,
    contentPadding: PaddingValues
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
    var searchQuery by remember { mutableStateOf("") }
    var drilldownTitle by remember { mutableStateOf<String?>(null) }
    var drilldownSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var activePlaylistId by remember { mutableStateOf<Long?>(null) }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<PlaylistUiModel?>(null) }
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var tagEditorSong by remember { mutableStateOf<Song?>(null) }
    var showDuplicatesSheet by remember { mutableStateOf(false) }
    var showHiddenFoldersSheet by remember { mutableStateOf(false) }
    var showOverflowTools by remember { mutableStateOf(false) }

    val filteredSongs = remember(library.songs, searchQuery) {
        if (searchQuery.isBlank()) library.songs
        else {
            val q = searchQuery.trim()
            library.songs.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true)
            }
        }
    }

    val songsById = remember(library.songs) { library.songs.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (drilldownTitle != null || activePlaylistId != null) {
                IconButton(onClick = { drilldownTitle = null; activePlaylistId = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Text(
                text = drilldownTitle
                    ?: library.playlists.firstOrNull { it.id == activePlaylistId }?.name
                    ?: "Library",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onImportAudioFile,
                modifier = Modifier.testTag("library_import_btn")
            ) {
                Icon(Icons.Rounded.FileOpen, contentDescription = "Import audio file")
            }
            Box {
                IconButton(
                    onClick = { showOverflowTools = true },
                    modifier = Modifier.testTag("library_tools_btn")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Library tools")
                }
                DropdownMenu(expanded = showOverflowTools, onDismissRequest = { showOverflowTools = false }) {
                    DropdownMenuItem(
                        text = { Text("Refresh Scan") },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                        onClick = { showOverflowTools = false; onRefreshScan() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate Finder (${library.duplicates.size})") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = { showOverflowTools = false; showDuplicatesSheet = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Hidden Folders (${library.hiddenFolders.size})") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOff, contentDescription = null) },
                        onClick = { showOverflowTools = false; showHiddenFoldersSheet = true }
                    )
                }
            }
        }

        if (library.isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Search input & Category Chips (hidden during drilldown)
        if (drilldownTitle == null && activePlaylistId == null) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search songs, artists, albums, folders...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("library_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        val listBottomPadding = contentPadding.calculateBottomPadding() + 24.dp

        // Playlist detail view with reordering & removal
        if (activePlaylistId != null) {
            val playlist = library.playlists.firstOrNull { it.id == activePlaylistId }
            val playlistSongs = playlist?.songIds?.mapNotNull { songsById[it] }.orEmpty()
            if (playlistSongs.isEmpty()) {
                SonoraEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Empty Playlist",
                    subtitle = "Tap the menu next to any song in your library to add tracks to ${playlist?.name ?: "this playlist"}."
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                    itemsIndexed(playlistSongs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaySong(song, playlistSongs) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SonoraAlbumArt(song.artworkUri, song.title, cornerRadius = 10.dp, modifier = Modifier.size(46.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(song.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            if (idx > 0 && playlist != null) {
                                IconButton(onClick = {
                                    val reordered = playlist.songIds.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx - 1, moved)
                                    onReorderPlaylistSongs(playlist.id, reordered)
                                }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (playlist != null && idx < playlistSongs.lastIndex) {
                                IconButton(onClick = {
                                    val reordered = playlist.songIds.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx + 1, moved)
                                    onReorderPlaylistSongs(playlist.id, reordered)
                                }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (playlist != null) {
                                IconButton(onClick = { onRemoveSongFromPlaylist(playlist.id, song.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove from playlist", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else if (drilldownTitle != null) {
            SongListColumn(
                songs = drilldownSongs,
                currentPlayingSongId = currentPlayingSongId,
                bottomPadding = listBottomPadding,
                onPlay = { s -> onPlaySong(s, drilldownSongs) },
                onPlayNext = onPlayNext,
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = { addToPlaylistSong = it },
                onEditTags = { tagEditorSong = it },
                onOpenVisualizer = onOpenInVisualizer
            )
        } else if (!library.hasPermission && library.songs.isEmpty() && selectedTab != LibraryTab.PLAYLISTS) {
            SonoraEmptyState(
                icon = Icons.Rounded.LibraryMusic,
                title = "Audio Permission Needed",
                subtitle = "Grant audio access to browse local MP3, FLAC, M4A, WAV, and OGG files—or import individual songs.",
                primaryActionLabel = "Grant Audio Access",
                onPrimaryAction = onRequestAudioPermission,
                secondaryActionLabel = "Import Audio File",
                onSecondaryAction = onImportAudioFile
            )
        } else {
            when (selectedTab) {
                LibraryTab.SONGS -> {
                    if (filteredSongs.isEmpty()) {
                        SonoraEmptyState(
                            icon = Icons.Rounded.LibraryMusic,
                            title = if (searchQuery.isBlank()) "No Songs Found" else "No Matches",
                            subtitle = if (searchQuery.isBlank()) "Import an audio track or check Hidden Folders / Short Audio Filter in Settings."
                            else "Try a different keyword for title, artist, album, or folder.",
                            primaryActionLabel = if (searchQuery.isBlank()) "Import Audio File" else null,
                            onPrimaryAction = onImportAudioFile
                        )
                    } else {
                        SongListColumn(
                            songs = filteredSongs,
                            currentPlayingSongId = currentPlayingSongId,
                            bottomPadding = listBottomPadding,
                            onPlay = { s -> onPlaySong(s, filteredSongs) },
                            onPlayNext = onPlayNext,
                            onToggleFavorite = onToggleFavorite,
                            onAddToPlaylist = { addToPlaylistSong = it },
                            onEditTags = { tagEditorSong = it },
                            onOpenVisualizer = onOpenInVisualizer
                        )
                    }
                }
                LibraryTab.ALBUMS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                        items(library.albums, key = { "${it.id}_${it.title}" }) { album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { drilldownTitle = album.title; drilldownSongs = album.songs }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonoraAlbumArt(
                                    artworkUri = album.artworkUri,
                                    contentDescription = album.title,
                                    placeholderIcon = Icons.Rounded.Album,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artist} • ${album.songCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                LibraryTab.ARTISTS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                        items(library.artists, key = { it.name }) { artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { drilldownTitle = artist.name; drilldownSongs = artist.songs }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonoraAlbumArt(
                                    artworkUri = artist.artworkUri,
                                    contentDescription = artist.name,
                                    placeholderIcon = Icons.Rounded.Person,
                                    cornerRadius = 27.dp,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${artist.albumCount} albums • ${artist.songCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                LibraryTab.FOLDERS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                        items(library.folders, key = { it.path }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { drilldownTitle = folder.name; drilldownSongs = folder.songs }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text("${folder.songCount} tracks • ${folder.path}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onHideFolder(folder.path) }) {
                                    Icon(Icons.Rounded.FolderOff, contentDescription = "Hide folder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                LibraryTab.GENRES -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                        items(library.genres, key = { it.name }) { genre ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { drilldownTitle = genre.name; drilldownSongs = genre.songs }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(genre.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${genre.songCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                LibraryTab.PLAYLISTS -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = listBottomPadding)) {
                        item {
                            OutlinedButton(
                                onClick = { showCreatePlaylistDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                                    .testTag("create_playlist_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create New Playlist")
                            }
                        }
                        if (library.playlists.isEmpty()) {
                            item {
                                SonoraEmptyState(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    title = "No Playlists Yet",
                                    subtitle = "Create custom or favorite playlists to organize your offline music."
                                )
                            }
                        } else {
                            items(library.playlists, key = { it.id }) { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activePlaylistId = pl.id }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (pl.isFavoritePlaylist) Icons.Rounded.Star else Icons.Rounded.LibraryMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text("${pl.songIds.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { renamePlaylistTarget = pl }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist")
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist")
                                    }
                                }
                            }
                        }
                    }
                }
                LibraryTab.FAVORITES -> SongListColumn(
                    songs = library.favorites,
                    currentPlayingSongId = currentPlayingSongId,
                    bottomPadding = listBottomPadding,
                    onPlay = { s -> onPlaySong(s, library.favorites) },
                    onPlayNext = onPlayNext,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = { addToPlaylistSong = it },
                    onEditTags = { tagEditorSong = it },
                    onOpenVisualizer = onOpenInVisualizer
                )
                LibraryTab.RECENT -> SongListColumn(
                    songs = library.recentlyPlayed.ifEmpty { library.recentlyAdded },
                    currentPlayingSongId = currentPlayingSongId,
                    bottomPadding = listBottomPadding,
                    onPlay = { s -> onPlaySong(s, library.recentlyPlayed.ifEmpty { library.recentlyAdded }) },
                    onPlayNext = onPlayNext,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = { addToPlaylistSong = it },
                    onEditTags = { tagEditorSong = it },
                    onOpenVisualizer = onOpenInVisualizer
                )
                LibraryTab.MOST_PLAYED -> SongListColumn(
                    songs = library.mostPlayed,
                    currentPlayingSongId = currentPlayingSongId,
                    bottomPadding = listBottomPadding,
                    onPlay = { s -> onPlaySong(s, library.mostPlayed) },
                    onPlayNext = onPlayNext,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = { addToPlaylistSong = it },
                    onEditTags = { tagEditorSong = it },
                    onOpenVisualizer = onOpenInVisualizer
                )
            }
        }
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        var isFav by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        modifier = Modifier.testTag("playlist_name_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isFav, onCheckedChange = { isFav = it })
                        Text("Mark as Favorite Playlist")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name, isFav)
                            showCreatePlaylistDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_playlist_btn")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Rename Playlist Dialog
    renamePlaylistTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamePlaylistTarget = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) onRenamePlaylist(target.id, newName)
                    renamePlaylistTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamePlaylistTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Add Song to Playlist Dialog
    addToPlaylistSong?.let { song ->
        AlertDialog(
            onDismissRequest = { addToPlaylistSong = null },
            title = { Text("Add to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (library.playlists.isEmpty()) {
                        Text("No playlists yet. Create one first.")
                    } else {
                        library.playlists.forEach { pl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddSongToPlaylist(pl.id, song.id)
                                        addToPlaylistSong = null
                                    }
                            ) {
                                Text(
                                    text = "${pl.name} (${pl.songIds.size})",
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToPlaylistSong = null; showCreatePlaylistDialog = true }) {
                    Text("New Playlist")
                }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistSong = null }) { Text("Close") }
            }
        )
    }

    // Audio Tag & Album Art Editor Dialog (uses zero-permission Photo Picker)
    tagEditorSong?.let { song ->
        var editTitle by remember(song.id) { mutableStateOf(song.title) }
        var editArtist by remember(song.id) { mutableStateOf(song.artist) }
        var editAlbum by remember(song.id) { mutableStateOf(song.album) }
        var pickedArtUri by remember(song.id) { mutableStateOf(song.artworkUri?.toString()) }

        val artPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) pickedArtUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { tagEditorSong = null },
            title = { Text("Edit Track Info & Artwork") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SonoraAlbumArt(
                            artworkUri = pickedArtUri?.let(Uri::parse),
                            contentDescription = "Track art",
                            modifier = Modifier.size(64.dp)
                        )
                        OutlinedButton(onClick = {
                            artPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) { Text("Change Artwork") }
                    }
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = editArtist, onValueChange = { editArtist = it }, label = { Text("Artist") }, singleLine = true)
                    OutlinedTextField(value = editAlbum, onValueChange = { editAlbum = it }, label = { Text("Album") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSongTags(song.id, editTitle, editArtist, editAlbum, pickedArtUri)
                    tagEditorSong = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { tagEditorSong = null }) { Text("Cancel") }
            }
        )
    }

    // Duplicate Song Detection Sheet
    if (showDuplicatesSheet) {
        ModalBottomSheet(onDismissRequest = { showDuplicatesSheet = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Duplicate Audio Detection", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                if (library.duplicates.isEmpty()) {
                    Text(
                        "No duplicate tracks detected in your visible library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(Modifier.height(340.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(library.duplicates, key = { it.key }) { group ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("${group.title} — ${group.artist}", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    group.songs.forEach { dup ->
                                        Text(
                                            text = "• ${dup.folderName}/${dup.displayName} (${SonoraFormatUtils.formatBytes(dup.sizeBytes)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Hidden Folders Sheet
    if (showHiddenFoldersSheet) {
        ModalBottomSheet(onDismissRequest = { showHiddenFoldersSheet = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Folder Visibility", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Toggle folders off to hide voice memos or ringtones from your library.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.height(340.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(library.allUnfilteredFolders) { path ->
                        val isHidden = path in library.hiddenFolders
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(path.substringAfterLast('/').ifBlank { path }, style = MaterialTheme.typography.titleSmall)
                                Text(path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(
                                checked = !isHidden,
                                onCheckedChange = { visible ->
                                    if (visible) onUnhideFolder(path) else onHideFolder(path)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SongListColumn(
    songs: List<Song>,
    currentPlayingSongId: Long?,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlay: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onEditTags: (Song) -> Unit,
    onOpenVisualizer: (Song) -> Unit
) {
    if (songs.isEmpty()) {
        SonoraEmptyState(
            icon = Icons.Rounded.LibraryMusic,
            title = "Nothing Here Yet",
            subtitle = "Tracks matching this view will appear automatically."
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
        items(songs, key = { it.id }) { song ->
            var menuExpanded by remember { mutableStateOf(false) }
            val isPlayingThis = song.id == currentPlayingSongId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isPlayingThis) 12.dp else 0.dp, vertical = if (isPlayingThis) 2.dp else 0.dp)
                    .then(
                        if (isPlayingThis) Modifier.sonoraGlass(shape = RoundedCornerShape(16.dp), accentTint = true)
                        else Modifier
                    )
                    .clickable { onPlay(song) }
                    .padding(start = if (isPlayingThis) 10.dp else 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SonoraAlbumArt(
                    artworkUri = song.artworkUri,
                    contentDescription = song.title,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} • ${SonoraFormatUtils.formatDuration(song.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onToggleFavorite(song.id) }) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (song.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Play Next") },
                            leadingIcon = { Icon(Icons.Rounded.QueuePlayNext, contentDescription = null) },
                            onClick = { menuExpanded = false; onPlayNext(song) }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                            onClick = { menuExpanded = false; onAddToPlaylist(song) }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in Visualizer") },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenVisualizer(song) }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Tags & Artwork") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; onEditTags(song) }
                        )
                    }
                }
            }
        }
    }
}
