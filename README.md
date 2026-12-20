# SONORA — Offline Music Player & Audio Visualizer

**Tagline:** *Music. Feel. Create.*

SONORA is a native, offline-first Android Music Player written in Kotlin and Jetpack Compose with a built-in Photo + Music + Audio Spectrum + Custom Text Visualizer and MP4 Exporter.

## Core Modules

1. **Offline Music Player** — AndroidX Media3 ExoPlayer + `MediaSessionService` background playback, lock screen & Bluetooth controls, audio focus, becoming-noisy auto-pause, incremental MediaStore library scanner, SAF audio file import, Room playlists with reordering, 10-band Equalizer/DSP, stereo balance, sleep timer, synchronized `.lrc` lyrics, tag/artwork editor, hidden folders, and duplicate detection.
2. **Integrated Music Visualizer** — Real-time Radix-2 FFT audio spectrum analysis via a custom Media3 PCM `AudioProcessor` (zero microphone permission required), 4-step workflow inside the Visualizer tab:
   - **Step 1: Select Photo** (Android Photo Picker, crop/shape, scale, position, zoom, rounded corners, optional border & glow).
   - **Step 2: Select Music** (library songs or local file import, start offset, beat-reactive photo animation).
   - **Step 3: Select Spectrum Style** (Circular, Linear, Waveform, Wave Ring, Bass Pulse, Neon, Minimal).
   - **Step 4: Add Custom Text** (English & Bengali quotes/status with proper যুক্তাক্ষর shaping, bundled Google Fonts, typography presets, alignment, shadow, backdrop pill, animations, and direct drag-to-reposition on the live preview).
3. **Native MP4 Video Exporter** — `MediaExtractor` + `MediaCodec` (H.264 + AAC) + `MediaMuxer` pipeline supporting 30s / 60s / 90s / Full Song / Custom durations (with short-song validation that never silently loops audio), 9:16 / 1:1 / 16:9 aspect ratios, 720p / 1080p, 30 / 60 FPS, Gallery save, video preview, and Android native Sharesheet.

## Architecture

- `core/model` — Music models, visualizer composition models, export duration validator & JSON codec
- `core/database` — Room DB (`PlaylistDao`, `SongStatsDao`, `LyricsDao`, `HiddenFolderDao`, `SavedQueueDao`)
- `core/datastore` — DataStore Preferences (`SettingsRepository`)
- `core/design` & `ui/theme` — Premium Dark & Light themes, customizable accents, bundled English & Bengali fonts
- `feature_home` — Home dashboard
- `feature_library` — Incremental MediaStore + SAF repository & 9-tab library UI
- `feature_player` — `SonoraPlaybackService`, `SonoraAudioTapProcessor`, `PlaybackController`, `NowPlayingScreen`, `SonoraMiniPlayer`
- `feature_equalizer` — `AudioEffectsManager` & `EqualizerScreen`
- `feature_lyrics` — `LrcParser` & `LyricsRepository`
- `feature_visualizer` — `FftSpectrumAnalyzer`, `StudioFrameRenderer`, `VisualizerPreview`, `TextOverlayEditor`, `VisualizerScreen`
- `feature_export` — Native `VideoExportManager` & `ExportScreen`
- `feature_settings` — `SettingsScreen`

## Building & Testing

```bash
# Run JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug
```
