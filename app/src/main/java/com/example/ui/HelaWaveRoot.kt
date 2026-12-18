package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.PlaybackStatus
import com.example.ui.components.AmoledLiquidBackground
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.StationArtwork
import com.example.ui.screens.AddCustomStationDialog
import com.example.ui.screens.AudioFxScreen
import com.example.ui.screens.FullPlayerPane
import com.example.ui.screens.LibraryAndAlarmsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StationsScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.serialization.Serializable

@Serializable object RouteStations
@Serializable object RouteAudioFx
@Serializable object RouteAlarmsLibrary
@Serializable object RouteSettings

private data class NavTab(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val appTabs = listOf(
    NavTab(RouteStations, "නාලිකා", Icons.Default.Radio, "nav_stations"),
    NavTab(RouteAudioFx, "ශබ්ද", Icons.Default.Equalizer, "nav_audio_fx"),
    NavTab(RouteAlarmsLibrary, "එලාම්", Icons.Default.Alarm, "nav_alarms_library"),
    NavTab(RouteSettings, "සැකසුම්", Icons.Default.Settings, "nav_settings")
)

@Composable
fun HelaWaveRoot(
    viewModel: RadioPlayerViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spectrumBars by viewModel.spectrumBars.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStack?.destination

    val snackbarHostState = remember { SnackbarHostState() }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val neon = LocalNeonPalette.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 820.dp

        AmoledLiquidBackground(isPlaying = isPlaying) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            ) { _ ->
                if (isWideScreen) {
                    // Desktop Mode / Tablet Adaptive Split Layout
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        NavigationRail(
                            containerColor = Color.White.copy(alpha = 0.05f),
                            contentColor = TextPrimary,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            appTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = neon.primary,
                                        indicatorColor = neon.primary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight()
                        ) {
                            HelaWaveNavHost(
                                navController = navController,
                                uiState = uiState,
                                spectrumBars = spectrumBars,
                                viewModel = viewModel,
                                bottomContentPadding = 24.dp,
                                onOpenFullPlayer = { showFullPlayer = true },
                                onOpenAddCustomDialog = { showAddCustomDialog = true },
                                onShareRecording = { clip ->
                                    viewModel.createShareRecordingIntent(clip)?.let { intent ->
                                        context.startActivity(Intent.createChooser(intent, "පටිගත කිරීම බෙදාගන්න"))
                                    }
                                }
                            )
                        }

                        // Persistent Right Supporting Player Pane in Desktop Mode
                        LiquidGlassSurface(
                            isHighlighted = isPlaying,
                            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            FullPlayerPane(
                                uiState = uiState,
                                spectrumBars = spectrumBars,
                                showCloseButton = false,
                                onClose = {},
                                onPlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::playNextStation,
                                onPrevious = viewModel::playPreviousStation,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleRecording = viewModel::toggleRecording,
                                onStartSleepTimer = viewModel::startSleepTimer,
                                onCancelSleepTimer = viewModel::cancelSleepTimer,
                                onOpenEqualizer = { navigateToTab(RouteAudioFx) },
                                onShareStation = { station ->
                                    val intent = viewModel.createShareStationIntent(station)
                                    context.startActivity(Intent.createChooser(intent, "නාලිකාව බෙදාගන්න"))
                                },
                                onToggleCarMode = viewModel::setCarModeDefault
                            )
                        }
                    }
                } else {
                    // Phone Portrait Layout with Floating Liquid Glass Mini-Player + Capsule Bottom Bar
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        HelaWaveNavHost(
                            navController = navController,
                            uiState = uiState,
                            spectrumBars = spectrumBars,
                            viewModel = viewModel,
                            bottomContentPadding = 168.dp,
                            onOpenFullPlayer = { showFullPlayer = true },
                            onOpenAddCustomDialog = { showAddCustomDialog = true },
                            onShareRecording = { clip ->
                                viewModel.createShareRecordingIntent(clip)?.let { intent ->
                                    context.startActivity(Intent.createChooser(intent, "පටිගත කිරීම බෙදාගන්න"))
                                }
                            }
                        )

                        // Floating Bottom Stack with smooth AMOLED fade scrim so scrolling cards never bleed through
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xDD000000),
                                            AmoledBlack
                                        )
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val activeStation = uiState.playback.activeStation
                                if (activeStation != null || uiState.playback.isPlayingClip) {
                                    MiniPlayerCapsule(
                                        uiState = uiState,
                                        onTap = { showFullPlayer = true },
                                        onPlayPause = viewModel::togglePlayPause,
                                        onNext = viewModel::playNextStation
                                    )
                                }

                                LiquidGlassCapsuleNavBar(
                                    tabs = appTabs,
                                    isSelected = { tab ->
                                        currentDestination?.hasRoute(tab.route::class) == true
                                    },
                                    onSelectTab = navigateToTab
                                )
                            }
                        }
                    }
                }
            }

            // Full Player Modal Overlay for Compact Screens
            AnimatedVisibility(
                visible = showFullPlayer && !isWideScreen,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                BackHandler { showFullPlayer = false }
                FullPlayerPane(
                    uiState = uiState,
                    spectrumBars = spectrumBars,
                    showCloseButton = true,
                    onClose = { showFullPlayer = false },
                    onPlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::playNextStation,
                    onPrevious = viewModel::playPreviousStation,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleRecording = viewModel::toggleRecording,
                    onStartSleepTimer = viewModel::startSleepTimer,
                    onCancelSleepTimer = viewModel::cancelSleepTimer,
                    onOpenEqualizer = {
                        showFullPlayer = false
                        navigateToTab(RouteAudioFx)
                    },
                    onShareStation = { station ->
                        val intent = viewModel.createShareStationIntent(station)
                        context.startActivity(Intent.createChooser(intent, "නාලිකාව බෙදාගන්න"))
                    },
                    onToggleCarMode = viewModel::setCarModeDefault
                )
            }
        }
    }

    if (showAddCustomDialog) {
        AddCustomStationDialog(
            onDismiss = { showAddCustomDialog = false },
            onConfirm = { name, url, freq, cat ->
                viewModel.addCustomStation(name, url, freq, cat)
                showAddCustomDialog = false
            }
        )
    }
}

@Composable
private fun HelaWaveNavHost(
    navController: androidx.navigation.NavHostController,
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    viewModel: RadioPlayerViewModel,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onOpenFullPlayer: () -> Unit,
    onOpenAddCustomDialog: () -> Unit,
    onShareRecording: (com.example.data.model.RecordedClipEntity) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = RouteStations
    ) {
        composable<RouteStations> {
            StationsScreen(
                uiState = uiState,
                spectrumBars = spectrumBars,
                onSelectFilter = viewModel::selectFilter,
                onSearchChange = viewModel::updateSearchQuery,
                onPlayStation = viewModel::playStation,
                onTogglePlayPause = viewModel::togglePlayPause,
                onToggleFavorite = viewModel::toggleFavorite,
                onDeleteCustomStation = viewModel::deleteCustomStation,
                onOpenFullPlayer = onOpenFullPlayer,
                onOpenAddCustomDialog = onOpenAddCustomDialog,
                onSyncDirectory = viewModel::syncDirectory,
                onToggleRecording = viewModel::toggleRecording,
                bottomContentPadding = bottomContentPadding
            )
        }
        composable<RouteAudioFx> {
            AudioFxScreen(
                uiState = uiState,
                spectrumBars = spectrumBars,
                onToggleEqEnabled = viewModel::setEqEnabled,
                onSelectPreset = viewModel::selectEqPreset,
                onUpdateBand = viewModel::updateEqBand,
                onUpdateBassBoost = viewModel::setBassBoost,
                onUpdateLoudness = viewModel::setLoudnessGain,
                onToggleVisualizer = viewModel::setVisualizerEnabled,
                bottomContentPadding = bottomContentPadding
            )
        }
        composable<RouteAlarmsLibrary> {
            LibraryAndAlarmsScreen(
                uiState = uiState,
                onStartSleepTimer = viewModel::startSleepTimer,
                onCancelSleepTimer = viewModel::cancelSleepTimer,
                onToggleRecording = viewModel::toggleRecording,
                onPlayRecording = viewModel::playRecording,
                onRenameRecording = viewModel::renameRecording,
                onShareRecording = onShareRecording,
                onDeleteRecording = viewModel::deleteRecording,
                onAddAlarm = viewModel::addOrUpdateAlarm,
                onToggleAlarm = viewModel::toggleAlarm,
                onDeleteAlarm = viewModel::deleteAlarm,
                bottomContentPadding = bottomContentPadding
            )
        }
        composable<RouteSettings> {
            SettingsScreen(
                uiState = uiState,
                onSelectNeonTheme = viewModel::setNeonTheme,
                onToggleVisualizer = viewModel::setVisualizerEnabled,
                onToggleCarMode = viewModel::setCarModeDefault,
                onSyncDirectory = viewModel::syncDirectory,
                onOpenAddCustomDialog = onOpenAddCustomDialog,
                bottomContentPadding = bottomContentPadding
            )
        }
    }
}

@Composable
private fun MiniPlayerCapsule(
    uiState: RadioMainUiState,
    onTap: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val neon = LocalNeonPalette.current
    val station = uiState.playback.activeStation
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val isBuffering = uiState.playback.status == PlaybackStatus.BUFFERING

    LiquidGlassSurface(
        isHighlighted = isPlaying,
        isFrostedDock = true,
        shape = CircleShape,
        onClick = onTap,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mini_player_capsule")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StationArtwork(
                station = station,
                size = 40.dp,
                isPlaying = isPlaying,
                rotateWhenPlaying = true
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (uiState.playback.isPlayingClip) {
                        uiState.playback.playingClipTitle ?: "පටිගත කිරීම"
                    } else {
                        station?.nameSinhala ?: ""
                    },
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = uiState.playback.icyMetadata
                        ?: station?.frequency
                        ?: "සජීවී විකාශනය",
                    color = neon.primary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.testTag("mini_play_pause_button")
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = neon.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "නවත්වන්න" else "වාදනය කරන්න",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("mini_next_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "ඊළඟ නාලිකාව",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassCapsuleNavBar(
    tabs: List<NavTab>,
    isSelected: (NavTab) -> Boolean,
    onSelectTab: (Any) -> Unit
) {
    val neon = LocalNeonPalette.current

    LiquidGlassSurface(
        isFrostedDock = true,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = isSelected(tab)
                Surface(
                    onClick = { onSelectTab(tab.route) },
                    shape = CircleShape,
                    color = if (selected) neon.primary.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, neon.primary.copy(alpha = 0.65f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tab.tag)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) neon.primary else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (selected) TextPrimary else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
