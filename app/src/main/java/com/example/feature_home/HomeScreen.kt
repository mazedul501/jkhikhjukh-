package com.example.feature_home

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
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import com.example.core.design.SonoraAlbumArt
import com.example.core.design.SonoraEmptyState
import com.example.core.design.SonoraGlassCard
import com.example.core.design.SonoraSectionHeader
import com.example.core.design.sonoraGlass
import com.example.core.model.Song
import com.example.core.utils.SonoraFormatUtils
import com.example.feature_library.LibrarySnapshot
import com.example.ui.theme.LocalSonoraIsDark

@Composable
fun HomeScreen(
    library: LibrarySnapshot,
    onRequestAudioPermission: () -> Unit,
    onImportAudioFile: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SONORA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Music. Feel. Create.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (LocalSonoraIsDark.current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier.testTag("home_equalizer_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .sonoraGlass(shape = CircleShape, accentTint = true, elevated = true),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = "Audio Effects",
                                tint = if (LocalSonoraIsDark.current) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .sonoraGlass(shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Audio Permission Prompt Card (only if not yet granted)
        if (!library.hasPermission) {
            item {
                SonoraGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    cornerRadius = 22.dp,
                    accentTint = true,
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Access Your Local Music",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "SONORA plays music directly from your device offline. Grant audio access to scan songs, albums, and folders—or import individual files anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestAudioPermission,
                                modifier = Modifier.testTag("home_grant_audio_btn")
                            ) {
                                Text("Grant Audio Access")
                            }
                            FilledTonalButton(
                                onClick = onImportAudioFile,
                                modifier = Modifier.testTag("home_import_audio_btn")
                            ) {
                                Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }
        }

        // Music Player Quick Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickFeatureCard(
                    title = "Music Visualizer",
                    subtitle = "Photo, Spectrum & Quote MP4",
                    icon = Icons.Rounded.GraphicEq,
                    onClick = onOpenVisualizer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_visualizer")
                )
                QuickFeatureCard(
                    title = "Equalizer & DSP",
                    subtitle = "10-Band EQ & Bass Boost",
                    icon = Icons.Rounded.Equalizer,
                    onClick = onOpenEqualizer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_equalizer")
                )
            }
        }

        // Quick Stats & Shuffle Row
        if (library.songs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onShuffleAll,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shuffle_all_btn")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Shuffle ${library.songs.size} Songs")
                    }
                    FilledTonalButton(
                        onClick = onImportAudioFile,
                        modifier = Modifier.testTag("home_import_quick_btn")
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
        }

        // Recently Played Shelf
        if (library.recentlyPlayed.isNotEmpty()) {
            item {
                SonoraSectionHeader(title = "Recently Played", actionLabel = "Library", onActionClick = onOpenLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(library.recentlyPlayed.take(12), key = { it.id }) { song ->
                        SquareSongTile(
                            song = song,
                            onClick = { onPlaySong(song, library.recentlyPlayed) }
                        )
                    }
                }
            }
        }

        // Favorites Shelf
        if (library.favorites.isNotEmpty()) {
            item {
                SonoraSectionHeader(title = "Favorites")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(library.favorites.take(12), key = { "fav_${it.id}" }) { song ->
                        SquareSongTile(
                            song = song,
                            onClick = { onPlaySong(song, library.favorites) }
                        )
                    }
                }
            }
        }

        // Recently Added / Library Tracks
        if (library.recentlyAdded.isNotEmpty()) {
            item {
                SonoraSectionHeader(
                    title = "Recently Added",
                    actionLabel = "All (${library.songs.size})",
                    onActionClick = onOpenLibrary
                )
            }
            items(library.recentlyAdded.take(8), key = { "added_${it.id}" }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlaySong(song, library.recentlyAdded) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SonoraAlbumArt(
                        artworkUri = song.artworkUri,
                        contentDescription = song.title,
                        cornerRadius = 11.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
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
                    if (song.isFavorite) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (library.hasPermission && !library.isScanning) {
            item {
                SonoraEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "No Local Audio Found",
                    subtitle = "Add MP3, FLAC, M4A, WAV, or OGG tracks to your device, or import an audio file directly. You can also explore the Music Visualizer right away.",
                    primaryActionLabel = "Import Audio File",
                    onPrimaryAction = onImportAudioFile,
                    secondaryActionLabel = "Open Visualizer",
                    onSecondaryAction = onOpenVisualizer
                )
            }
        }
    }
}

@Composable
private fun QuickFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SonoraGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        accentTint = true,
        elevated = true,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SquareSongTile(
    song: Song,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        SonoraAlbumArt(
            artworkUri = song.artworkUri,
            contentDescription = song.title,
            cornerRadius = 16.dp,
            placeholderIcon = Icons.Rounded.MusicNote,
            modifier = Modifier.size(132.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
