package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.design.SonoraGlassBackdrop
import com.example.core.design.sonoraGlass
import com.example.core.utils.SonoraPermissions
import com.example.feature_equalizer.EqualizerScreen
import com.example.feature_export.ExportScreen
import com.example.feature_home.HomeScreen
import com.example.feature_library.LibraryScreen
import com.example.feature_player.NowPlayingScreen
import com.example.feature_player.SonoraMiniPlayer
import com.example.feature_settings.SettingsScreen
import com.example.feature_visualizer.VisualizerScreen
import com.example.ui.theme.LocalSonoraIsDark
import com.example.ui.theme.SonoraTheme

object SonoraRoutes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val VISUALIZER = "visualizer"
    const val SETTINGS = "settings"
    const val NOW_PLAYING = "now_playing"
    const val EQUALIZER = "equalizer"
    const val EXPORT = "export"
}

private data class NavSection(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PrimaryNavSections = listOf(
    NavSection(SonoraRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavSection(SonoraRoutes.LIBRARY, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavSection(SonoraRoutes.VISUALIZER, "Visualizer", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavSection(SonoraRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SonoraViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            SonoraTheme(
                themeMode = settings.themeMode,
                accentId = settings.accentId,
                useDynamicColor = settings.useDynamicColor
            ) {
                SonoraAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SonoraAppRoot(viewModel: SonoraViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val audioEffects by viewModel.audioEffects.collectAsStateWithLifecycle()
    val visualizerConfig by viewModel.visualizerConfig.collectAsStateWithLifecycle()
    val activeExportConfig by viewModel.activeExportConfig.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    var audioImportTarget by remember { mutableStateOf("library") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionResult()
    }

    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            when (audioImportTarget) {
                "visualizer" -> viewModel.importAudioFile(uri, playImmediately = false, attachToVisualizer = true)
                else -> viewModel.importAudioFile(uri, playImmediately = true)
            }
        }
    }

    fun requestPermissions() {
        val perms = buildList {
            add(SonoraPermissions.audioPermission())
            if (SonoraPermissions.needsNotificationPermission() && !SonoraPermissions.hasNotificationPermission(context)) {
                add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        audioPermissionLauncher.launch(perms)
    }

    fun launchAudioImport(target: String) {
        audioImportTarget = target
        audioFilePicker.launch(arrayOf("audio/*"))
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: SonoraRoutes.HOME
    val showPrimaryChrome = currentRoute in PrimaryNavSections.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    SonoraGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showPrimaryChrome && useNavRail) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxHeight()
                            .sonoraGlass(
                                shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                                elevated = true
                            )
                    ) {
                        PrimaryNavSections.forEach { section ->
                            val selected = currentRoute == section.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(section.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                        contentDescription = section.label
                                    )
                                },
                                label = { Text(section.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = if (LocalSonoraIsDark.current) Color.White else MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_rail_${section.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = Color.Transparent,
                    bottomBar = {
                        if (showPrimaryChrome) {
                            Column {
                                SonoraMiniPlayer(
                                    playbackState = playback,
                                    onOpenNowPlaying = { navController.navigate(SonoraRoutes.NOW_PLAYING) },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSkipNext = viewModel::skipNext
                                )
                                if (!useNavRail) {
                                    Box(
                                        modifier = Modifier.sonoraGlass(
                                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                            elevated = true
                                        )
                                    ) {
                                        NavigationBar(
                                            containerColor = Color.Transparent,
                                            tonalElevation = 0.dp
                                        ) {
                                            PrimaryNavSections.forEach { section ->
                                                val selected = currentRoute == section.route
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { navigateTopLevel(section.route) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                                            contentDescription = section.label
                                                        )
                                                    },
                                                    label = { Text(section.label) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                        selectedTextColor = if (LocalSonoraIsDark.current) Color.White else MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_bar_${section.route}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = SonoraRoutes.HOME
                    ) {
                        composable(SonoraRoutes.HOME) {
                            HomeScreen(
                                library = library,
                                onRequestAudioPermission = ::requestPermissions,
                                onImportAudioFile = { launchAudioImport("library") },
                                onPlaySong = viewModel::playSong,
                                onShuffleAll = viewModel::shuffleAll,
                                onOpenLibrary = { navigateTopLevel(SonoraRoutes.LIBRARY) },
                                onOpenVisualizer = { navigateTopLevel(SonoraRoutes.VISUALIZER) },
                                onOpenEqualizer = { navController.navigate(SonoraRoutes.EQUALIZER) },
                                onOpenSettings = { navigateTopLevel(SonoraRoutes.SETTINGS) },
                                contentPadding = innerPadding
                            )
                        }

                        composable(SonoraRoutes.LIBRARY) {
                            LibraryScreen(
                                library = library,
                                currentPlayingSongId = playback.currentSong?.id,
                                onRequestAudioPermission = ::requestPermissions,
                                onRefreshScan = { viewModel.refreshLibrary(true) },
                                onImportAudioFile = { launchAudioImport("library") },
                                onPlaySong = viewModel::playSong,
                                onPlayNext = viewModel::playNext,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onUpdateSongTags = viewModel::updateSongTags,
                                onHideFolder = viewModel::hideFolder,
                                onUnhideFolder = viewModel::unhideFolder,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                                onReorderPlaylistSongs = viewModel::reorderPlaylistSongs,
                                onOpenInVisualizer = { song ->
                                    viewModel.attachSongToVisualizer(song)
                                    navigateTopLevel(SonoraRoutes.VISUALIZER)
                                },
                                contentPadding = innerPadding
                            )
                        }

                        composable(SonoraRoutes.VISUALIZER) {
                            VisualizerScreen(
                                config = visualizerConfig,
                                songs = library.songs,
                                isPreviewPlaying = playback.isPlaying,
                                previewPositionMs = playback.positionMs,
                                onConfigChange = viewModel::updateVisualizerConfig,
                                onSelectSong = viewModel::attachSongToVisualizer,
                                onImportAudioFile = { launchAudioImport("visualizer") },
                                onTogglePreviewPlay = viewModel::toggleVisualizerPreviewPlay,
                                onOpenExport = { cfg ->
                                    viewModel.prepareExport(cfg)
                                    navController.navigate(SonoraRoutes.EXPORT)
                                },
                                contentPadding = innerPadding
                            )
                        }

                        composable(SonoraRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                contentPadding = innerPadding,
                                onThemeModeChange = viewModel::setThemeMode,
                                onAccentChange = viewModel::setAccentId,
                                onDynamicColorChange = viewModel::setUseDynamicColor,
                                onOpenEqualizer = { navController.navigate(SonoraRoutes.EQUALIZER) },
                                onExcludeShortChange = viewModel::setExcludeShortUnderSec,
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onGaplessChange = viewModel::setGaplessEnabled,
                                onSleepDefaultChange = viewModel::setSleepDefaultMin,
                                onRescanLibrary = { viewModel.refreshLibrary(true) },
                                onDefaultVizStyleChange = viewModel::setDefaultVizStyle,
                                onDefaultImageMotionChange = viewModel::setDefaultImageMotion,
                                onDefaultResolutionChange = viewModel::setDefaultResolution,
                                onDefaultAspectRatioChange = viewModel::setDefaultAspectRatio,
                                onDefaultQualityChange = viewModel::setDefaultQuality,
                                onDefaultFpsChange = viewModel::setDefaultFps,
                                onDefaultWatermarkChange = viewModel::setDefaultWatermark,
                                onDefaultFontChange = viewModel::setDefaultFontKey
                            )
                        }

                        composable(SonoraRoutes.NOW_PLAYING) {
                            NowPlayingScreen(
                                playbackState = playback,
                                lyricsRepository = viewModel.lyricsRepository,
                                onNavigateBack = { navController.popBackStack() },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onSeekTo = viewModel::seekTo,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeat,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSetSpeed = viewModel::setSpeed,
                                onStartSleepTimer = viewModel::startSleepTimer,
                                onCancelSleepTimer = viewModel::cancelSleepTimer,
                                onJumpQueueIndex = viewModel::jumpQueueIndex,
                                onRemoveQueueIndex = viewModel::removeQueueIndex,
                                onMoveQueueItem = viewModel::moveQueueItem,
                                onOpenEqualizer = { navController.navigate(SonoraRoutes.EQUALIZER) },
                                onOpenInVisualizer = { song ->
                                    viewModel.attachSongToVisualizer(song)
                                    navController.popBackStack()
                                    navigateTopLevel(SonoraRoutes.VISUALIZER)
                                }
                            )
                        }

                        composable(SonoraRoutes.EQUALIZER) {
                            EqualizerScreen(
                                state = audioEffects,
                                playbackSpeed = playback.playbackSpeed,
                                crossfadeSeconds = settings.crossfadeSeconds,
                                gaplessEnabled = settings.gaplessEnabled,
                                onNavigateBack = { navController.popBackStack() },
                                onToggleEnabled = viewModel::setEqEnabled,
                                onApplyPreset = viewModel::applyEqPreset,
                                onBandChange = viewModel::setEqBand,
                                onBassBoostChange = viewModel::setBassBoost,
                                onVirtualizerChange = viewModel::setVirtualizer,
                                onStereoBalanceChange = viewModel::setStereoBalance,
                                onVolumeNormalizationChange = viewModel::setVolumeNormalization,
                                onSpeedChange = viewModel::setSpeed,
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onGaplessChange = viewModel::setGaplessEnabled
                            )
                        }

                        composable(SonoraRoutes.EXPORT) {
                            ExportScreen(
                                projectConfig = activeExportConfig,
                                defaultResolution = settings.defaultExportResolution,
                                defaultQuality = settings.defaultExportQuality,
                                defaultFps = settings.defaultFps,
                                defaultWatermark = settings.defaultWatermark,
                                exportState = exportState,
                                onStartExport = viewModel::startExport,
                                onCancelExport = viewModel::cancelExport,
                                onResetExport = viewModel::resetExport,
                                onPreviewVideo = { completed ->
                                    val previewIntent = viewModel.buildPreviewIntent(completed.shareUri)
                                    runCatching { context.startActivity(previewIntent) }
                                        .onFailure { viewModel.showMessage("No video player found to preview MP4") }
                                },
                                onSaveToGallery = viewModel::saveCompletedToGallery,
                                onShareVideo = { completed ->
                                    val chooser = viewModel.buildShareIntent(
                                        completed.shareUri,
                                        activeExportConfig.projectName
                                    )
                                    runCatching { context.startActivity(chooser) }
                                },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
}
