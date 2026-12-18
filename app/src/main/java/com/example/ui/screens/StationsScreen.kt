package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.ui.RadioMainUiState
import com.example.ui.StationFilter
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.NeonAudioVisualizer
import com.example.ui.components.StationArtwork
import com.example.ui.components.bouncePressScale
import com.example.ui.components.gridItemFluidMotion
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun StationsScreen(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    onSelectFilter: (StationFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayStation: (StationEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onReconnectStream: () -> Unit,
    onRandomStation: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveStation: (String, Boolean) -> Unit,
    onPickStationArtwork: (String, Uri) -> Unit,
    onDeleteCustomStation: (String) -> Unit,
    onShareStation: (StationEntity) -> Unit,
    onOpenFullPlayer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAlarmsSleep: () -> Unit,
    onOpenDhammaSchedule: () -> Unit,
    onOpenAddCustomDialog: () -> Unit,
    onSyncDirectory: () -> Unit,
    onToggleRecording: () -> Unit,
    onToggleCompactMode: (Boolean) -> Unit,
    onCycleTheme: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val activeStation = uiState.playback.activeStation
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val isBuffering = uiState.playback.status == PlaybackStatus.BUFFERING
    val compactMode = uiState.preferences.compactGridMode
    var showSearchBar by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    var artworkTargetStationId by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val stationId = artworkTargetStationId
        if (uri != null && stationId != null) {
            onPickStationArtwork(stationId, uri)
        }
        artworkTargetStationId = null
    }

    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollTop by remember { derivedStateOf { gridState.firstVisibleItemIndex >= 4 } }
    val prefs = uiState.preferences

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactFourGrid = compactMode && !reorderMode
        val columns = when {
            reorderMode || !compactMode -> if (maxWidth >= 880.dp) 3 else 2
            maxWidth >= 880.dp -> 6
            maxWidth >= 600.dp -> 5
            else -> 4
        }

        val gridHeaderCount = 3 +
            (if (reorderMode) 1 else 0) +
            (if (showSearchBar || uiState.searchQuery.isNotEmpty()) 1 else 0) +
            (if (activeStation != null) 1 else 0)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(
                    start = if (isCompactFourGrid) 10.dp else 12.dp,
                    end = if (isCompactFourGrid) 10.dp else 12.dp,
                    top = 6.dp,
                    bottom = bottomContentPadding
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactFourGrid) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactFourGrid) 7.dp else 10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Brand Header with DXCRADIO Logo + Quick Action Buttons
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_dxcradio_logo),
                                contentDescription = "DXCRADIO Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "DXCRADIO",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Sinhala & Buddhist • ${uiState.filteredStations.size} Channels",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val searchBtnIx = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = { showSearchBar = !showSearchBar },
                                interactionSource = searchBtnIx,
                                modifier = Modifier
                                    .bouncePressScale(searchBtnIx, pressedScale = 0.86f)
                                    .testTag("toggle_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search Channels",
                                    tint = if (showSearchBar || uiState.searchQuery.isNotEmpty()) neon.primary else TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            val reorderBtnIx = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = { reorderMode = !reorderMode },
                                interactionSource = reorderBtnIx,
                                modifier = Modifier
                                    .bouncePressScale(reorderBtnIx, pressedScale = 0.86f)
                                    .testTag("toggle_reorder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = "Reorder & Edit Artwork",
                                    tint = if (reorderMode) neon.secondary else TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            val densityBtnIx = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = { onToggleCompactMode(!compactMode) },
                                interactionSource = densityBtnIx,
                                modifier = Modifier
                                    .bouncePressScale(densityBtnIx, pressedScale = 0.86f)
                                    .testTag("toggle_grid_density_button")
                            ) {
                                Icon(
                                    imageVector = if (compactMode) Icons.Default.ViewAgenda else Icons.Default.GridView,
                                    contentDescription = "Switch Grid Density",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            val syncBtnIx = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = onSyncDirectory,
                                interactionSource = syncBtnIx,
                                modifier = Modifier
                                    .bouncePressScale(syncBtnIx, pressedScale = 0.86f)
                                    .testTag("sync_directory_button")
                            ) {
                                if (uiState.isSyncingDirectory) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = neon.primary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Channels",
                                        tint = neon.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            val addBtnIx = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = onOpenAddCustomDialog,
                                interactionSource = addBtnIx,
                                modifier = Modifier
                                    .bouncePressScale(addBtnIx, pressedScale = 0.86f)
                                    .testTag("add_custom_station_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Custom URL",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

            // Reorder Mode Banner
            if (reorderMode) {
                item(span = { GridItemSpan(columns) }) {
                    LiquidGlassSurface(isHighlighted = true, shape = RoundedCornerShape(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customize Mode: Move channels up/down or pick custom logos",
                                color = neon.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { reorderMode = false },
                                shape = CircleShape,
                                color = neon.primary
                            ) {
                                Text(
                                    text = "Done",
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Search Bar
            if (showSearchBar || uiState.searchQuery.isNotEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text("Search Sinhala or Buddhist FM...", color = TextMuted, fontSize = 13.sp)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = neon.primary)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                onSearchChange("")
                                showSearchBar = false
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear Search", tint = TextSecondary)
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = GlassBaseLow,
                            unfocusedContainerColor = GlassBaseLow,
                            focusedBorderColor = neon.primary,
                            unfocusedBorderColor = GlassRimSoft,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = neon.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("station_search_input")
                    )
                }
            }

            // Compact Hero Player Strip
            if (activeStation != null) {
                item(span = { GridItemSpan(columns) }) {
                    LiquidGlassSurface(
                        isHighlighted = true,
                        shape = RoundedCornerShape(22.dp),
                        onClick = onOpenFullPlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hero_now_playing_card")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StationArtwork(
                                    station = activeStation,
                                    size = 50.dp,
                                    isPlaying = isPlaying
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        LiveBadgePill(
                                            isLive = isPlaying,
                                            isBuffering = isBuffering,
                                            isRecording = uiState.playback.isRecording
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = activeStation.frequency,
                                            color = neon.primary,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                        if (prefs.lowDataMode) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF30D158).copy(alpha = 0.2f),
                                                border = BorderStroke(0.8.dp, Color(0xFF30D158).copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = "LOW DATA",
                                                    color = Color(0xFF30D158),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (prefs.dataLimitEnabled) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = neon.secondary.copy(alpha = 0.18f),
                                                border = BorderStroke(0.8.dp, neon.secondary.copy(alpha = 0.65f))
                                            ) {
                                                Text(
                                                    text = "LIMIT",
                                                    color = neon.secondary,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = activeStation.nameSinhala,
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = uiState.playback.icyMetadata ?: activeStation.subtitleSinhala,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val heroRecIx = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = onToggleRecording,
                                    interactionSource = heroRecIx,
                                    modifier = Modifier
                                        .bouncePressScale(heroRecIx, pressedScale = 0.86f)
                                        .testTag("hero_record_button")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.playback.isRecording) Icons.Default.Stop else Icons.Default.RadioButtonChecked,
                                        contentDescription = "Record Stream",
                                        tint = if (uiState.playback.isRecording) LiveRed else TextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                val heroPlayIx = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onTogglePlayPause,
                                    interactionSource = heroPlayIx,
                                    shape = CircleShape,
                                    color = neon.primary,
                                    modifier = Modifier
                                        .bouncePressScale(heroPlayIx, pressedScale = 0.89f)
                                        .size(48.dp)
                                        .testTag("hero_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isBuffering) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = Color.Black,
                                                strokeWidth = 2.5.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = Color.Black,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.preferences.visualizerEnabled) {
                                Spacer(modifier = Modifier.height(8.dp))
                                NeonAudioVisualizer(
                                    bars = spectrumBars,
                                    isPlaying = isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                )
                            }

                            AnimatedVisibility(visible = uiState.playback.errorMessage != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.playback.errorMessage.orEmpty(),
                                        color = LiveRed,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = onReconnectStream,
                                        shape = CircleShape,
                                        color = neon.primary.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, neon.primary)
                                    ) {
                                        Text(
                                            text = "Retry",
                                            color = neon.primary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Action Pill Buttons Strip
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionPill(
                        icon = Icons.Default.Brightness3,
                        label = "Poya & Dhamma",
                        accent = Color(0xFFFFD60A),
                        onClick = onOpenDhammaSchedule
                    )
                    QuickActionPill(
                        icon = Icons.Default.Shuffle,
                        label = "Random",
                        accent = neon.primary,
                        onClick = onRandomStation
                    )
                    QuickActionPill(
                        icon = Icons.Default.Equalizer,
                        label = "Equalizer",
                        accent = neon.secondary,
                        onClick = onOpenEqualizer
                    )
                    QuickActionPill(
                        icon = Icons.Default.Bedtime,
                        label = if (uiState.playback.sleepTimerRemainingSec != null) {
                            "Sleep ${formatSeconds(uiState.playback.sleepTimerRemainingSec)}"
                        } else {
                            "Sleep & Local"
                        },
                        accent = neon.primary,
                        onClick = onOpenAlarmsSleep
                    )
                    QuickActionPill(
                        icon = Icons.Default.SwapVert,
                        label = if (reorderMode) "Finish Edit" else "Reorder",
                        accent = neon.secondary,
                        onClick = { reorderMode = !reorderMode }
                    )
                    QuickActionPill(
                        icon = Icons.Default.Palette,
                        label = "Theme",
                        accent = neon.primary,
                        onClick = onCycleTheme
                    )
                    QuickActionPill(
                        icon = Icons.Default.Refresh,
                        label = "Reconnect",
                        accent = neon.secondary,
                        onClick = onReconnectStream
                    )
                }
            }

            // Category Filter Chips
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StationFilter.entries.forEach { filter ->
                        val selected = uiState.selectedFilter == filter
                        val chipIx = remember { MutableInteractionSource() }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            interactionSource = chipIx,
                            label = {
                                Text(
                                    text = filter.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassBaseLow,
                                labelColor = TextSecondary,
                                selectedContainerColor = neon.primary.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlassRimSoft,
                                selectedBorderColor = neon.primary
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .bouncePressScale(chipIx, pressedScale = 0.92f)
                                .testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Empty State
            if (uiState.filteredStations.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Radio, contentDescription = null, tint = neon.primary, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No matching channels found", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Switch filters or tap '+' to add a custom Sinhala/Buddhist URL.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                itemsIndexed(uiState.filteredStations, key = { _, item -> item.id }) { idx, station ->
                    val isCurrent = activeStation?.id == station.id
                    val isStationPlaying = isCurrent && isPlaying
                    val itemGridIndex = gridHeaderCount + idx
                    val scrollMotionMod = Modifier
                        .animateItem(
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        .gridItemFluidMotion(gridState, itemGridIndex)
                    val pickLogoAction = {
                        artworkTargetStationId = station.id
                        logoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    if (compactMode && !reorderMode) {
                        CompactStationTile(
                            station = station,
                            isCurrent = isCurrent,
                            isPlaying = isStationPlaying,
                            onClick = { onPlayStation(station) },
                            modifier = scrollMotionMod
                        )
                    } else {
                        DetailedStationCard(
                            station = station,
                            isCurrent = isCurrent,
                            isPlaying = isStationPlaying,
                            reorderMode = reorderMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < uiState.filteredStations.lastIndex,
                            onClick = { onPlayStation(station) },
                            onMoveUp = { onMoveStation(station.id, true) },
                            onMoveDown = { onMoveStation(station.id, false) },
                            onPickLogo = pickLogoAction,
                            onToggleFavorite = { onToggleFavorite(station.id) },
                            onShare = { onShareStation(station) },
                            onDeleteCustom = { onDeleteCustomStation(station.id) },
                            modifier = scrollMotionMod
                        )
                    }
                }
            }
        }

            // Floating Liquid Glass "Top" Quick-Scroll Pill
            AnimatedVisibility(
                visible = showScrollTop,
                enter = fadeIn() + scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ),
                exit = fadeOut() + scaleOut(targetScale = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomContentPadding + 8.dp)
            ) {
                LiquidGlassSurface(
                    isHighlighted = true,
                    isFrostedDock = true,
                    shape = CircleShape,
                    onClick = {
                        coroutineScope.launch { gridState.animateScrollToItem(0) }
                    },
                    modifier = Modifier.testTag("stations_scroll_top_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Scroll to Top",
                            tint = neon.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Top",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = GlassBaseLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier.bouncePressScale(interactionSource, pressedScale = 0.91f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CompactStationTile(
    station: StationEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val catColor = when (station.category) {
        StationCategory.BUDDHIST -> Color(0xFFFFD60A)
        StationCategory.NEWS_TALK -> neon.secondary
        else -> neon.primary
    }

    LiquidGlassSurface(
        isHighlighted = isCurrent,
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("station_card_${station.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                StationArtwork(
                    station = station,
                    size = 42.dp,
                    isPlaying = isPlaying,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (station.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = LiveRed,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = station.nameSinhala,
                color = TextPrimary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = station.frequency,
                    color = catColor,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPlaying) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Playing",
                        tint = neon.primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedStationCard(
    station: StationEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    reorderMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onPickLogo: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onDeleteCustom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val categoryColor = when (station.category) {
        StationCategory.BUDDHIST -> Color(0xFFFFD60A)
        StationCategory.NEWS_TALK -> neon.secondary
        else -> neon.primary
    }

    LiquidGlassSurface(
        isHighlighted = isCurrent,
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("station_card_${station.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                StationArtwork(
                    station = station,
                    size = 50.dp,
                    isPlaying = isPlaying
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (reorderMode) {
                        IconButton(onClick = onPickLogo) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "Pick Custom Logo",
                                tint = neon.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (canMoveUp) {
                            IconButton(onClick = onMoveUp) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "Move Up",
                                    tint = neon.secondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (canMoveDown) {
                            IconButton(onClick = onMoveDown) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Move Down",
                                    tint = neon.secondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    } else {
                        if (station.isCustom) {
                            IconButton(onClick = onDeleteCustom) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Custom Channel",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(onClick = onShare) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Channel",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("favorite_btn_${station.id}")
                        ) {
                            Icon(
                                imageVector = if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (station.isFavorite) LiveRed else TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = station.nameSinhala,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = station.subtitleSinhala,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = categoryColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = station.category.displayLabel,
                        color = categoryColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Playing",
                        tint = neon.primary,
                        modifier = Modifier.size(17.dp)
                    )
                } else {
                    Text(
                        text = station.frequency,
                        color = TextMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
