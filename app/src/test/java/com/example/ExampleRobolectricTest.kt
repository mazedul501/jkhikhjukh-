package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.CreativeProjectEntity
import com.example.core.database.PlaylistEntity
import com.example.core.database.PlaylistSongCrossRef
import com.example.core.database.SonoraDatabase
import com.example.core.model.AspectRatioPreset
import com.example.core.model.CreativeCategory
import com.example.core.model.Song
import com.example.core.model.StudioJsonCodec
import com.example.core.model.StudioProjectConfig
import com.example.core.model.TextAnimationPreset
import com.example.core.model.TextLayer
import com.example.core.model.VisualizerStyle
import com.example.feature_library.MusicRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: SonoraDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SonoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appNameMatchesSonoraBrand() {
        assertEquals("SONORA", context.getString(R.string.app_name))
        assertEquals("Music. Feel. Create.", context.getString(R.string.app_tagline))
    }

    @Test
    fun roomPlaylistPersistenceAndReorderingWorks() = runTest {
        val playlistId = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Late Night Mix", isFavoritePlaylist = true))
        db.playlistDao().insertPlaylistSong(PlaylistSongCrossRef(playlistId, 101L, 0))
        db.playlistDao().insertPlaylistSong(PlaylistSongCrossRef(playlistId, 102L, 1))
        db.playlistDao().insertPlaylistSong(PlaylistSongCrossRef(playlistId, 103L, 2))

        val initialIds = db.playlistDao().observeSongIdsForPlaylist(playlistId).first()
        assertEquals(listOf(101L, 102L, 103L), initialIds)

        db.playlistDao().reorderPlaylistSongs(playlistId, listOf(103L, 101L, 102L))
        val reordered = db.playlistDao().observeSongIdsForPlaylist(playlistId).first()
        assertEquals(listOf(103L, 101L, 102L), reordered)
    }

    @Test
    fun studioProjectSaveAndRestoreRoundTripPreservesBengaliLayers() = runTest {
        val original = StudioProjectConfig(
            projectName = "বৃষ্টি ভেজা সন্ধ্যা",
            category = CreativeCategory.SAD_QUOTES,
            aspectRatio = AspectRatioPreset.VERTICAL_9_16,
            visualizerStyle = VisualizerStyle.NEON_SPECTRUM,
            textLayers = listOf(
                TextLayer(
                    text = "নীরব সুরে লুকিয়ে থাকে অনেক কথা।",
                    fontKey = "hind_siliguri",
                    fontSizeSp = 26f,
                    animation = TextAnimationPreset.TYPEWRITER
                ),
                TextLayer(
                    text = "SONORA Studio",
                    fontKey = "outfit",
                    fontSizeSp = 18f,
                    animation = TextAnimationPreset.SLIDE_UP
                )
            )
        )

        val encoded = StudioJsonCodec.encode(original)
        val insertedId = db.creativeProjectDao().upsertProject(
            CreativeProjectEntity(
                name = original.projectName,
                categoryKey = original.category.key,
                aspectRatioKey = original.aspectRatio.key,
                thumbnailUri = null,
                configJson = encoded
            )
        )

        val loadedEntity = db.creativeProjectDao().getProjectById(insertedId)!!
        val restored = StudioJsonCodec.decode(loadedEntity.configJson, loadedEntity.id)

        assertEquals("বৃষ্টি ভেজা সন্ধ্যা", restored.projectName)
        assertEquals(VisualizerStyle.NEON_SPECTRUM, restored.visualizerStyle)
        assertEquals(2, restored.textLayers.size)
        assertEquals("নীরব সুরে লুকিয়ে থাকে অনেক কথা।", restored.textLayers[0].text)
        assertEquals(TextAnimationPreset.TYPEWRITER, restored.textLayers[0].animation)
    }

    @Test
    fun duplicateSongDetectionGroupsMatchingTracks() {
        val sampleUri = Uri.parse("content://media/external/audio/media/1")
        val songs = listOf(
            Song(1L, "Midnight Rain", "Arijit", "Single", 1L, 210_000L, sampleUri, null, "/Music", "Music", "Pop", 1L, 4_000_000L, "audio/mpeg", "a.mp3"),
            Song(2L, "midnight rain!", "Arijit", "Downloads", 2L, 211_000L, sampleUri, null, "/Download", "Download", "Pop", 2L, 4_100_000L, "audio/mpeg", "b.mp3"),
            Song(3L, "Different Song", "Other", "Other", 3L, 180_000L, sampleUri, null, "/Music", "Music", "Pop", 3L, 3_000_000L, "audio/mpeg", "c.mp3")
        )
        val duplicates = MusicRepository.detectDuplicates(songs)
        assertEquals(1, duplicates.size)
        assertTrue(duplicates.first().songs.map { it.id }.containsAll(listOf(1L, 2L)))
    }
}
