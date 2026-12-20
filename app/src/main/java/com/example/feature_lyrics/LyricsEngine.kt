package com.example.feature_lyrics

import com.example.core.database.LyricsEntity
import com.example.core.database.SonoraDatabase
import com.example.core.model.LyricsLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object LrcParser {

    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parse(rawContent: String): List<LyricsLine> {
        if (rawContent.isBlank()) return emptyList()
        val timed = mutableListOf<LyricsLine>()
        val untimedFallback = mutableListOf<LyricsLine>()

        rawContent.lines().forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            val matches = lineRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                // Support multiple timestamps on one line e.g. [00:12.00][00:45.00]Chorus
                val lastMatch = matches.last()
                val lyricText = lastMatch.groupValues[4].trim()
                if (lyricText.isNotEmpty()) {
                    val timestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
                    timestampRegex.findAll(trimmed).forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val ms = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        timed.add(LyricsLine(min * 60_000L + sec * 1000L + ms, lyricText))
                    }
                }
            } else if (!trimmed.startsWith("[")) {
                untimedFallback.add(LyricsLine(index * 4000L, trimmed))
            }
        }

        return if (timed.isNotEmpty()) timed.sortedBy { it.timestampMs } else untimedFallback
    }

    fun activeLineIndex(lines: List<LyricsLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs) active = i else break
        }
        return active
    }
}

class LyricsRepository(private val database: SonoraDatabase) {

    fun observeLyricsRaw(songId: Long): Flow<String> =
        database.lyricsDao().observeLyrics(songId).map { it?.lrcContent.orEmpty() }

    suspend fun saveLyrics(songId: Long, rawContent: String) {
        if (rawContent.isBlank()) {
            database.lyricsDao().deleteLyrics(songId)
        } else {
            database.lyricsDao().upsertLyrics(LyricsEntity(songId = songId, lrcContent = rawContent))
        }
    }
}
