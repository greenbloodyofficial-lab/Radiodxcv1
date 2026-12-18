package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.ui.RadioMainUiState
import com.example.ui.StationFilter
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.NeonAudioVisualizer
import com.example.ui.components.StationArtwork
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StationsScreen(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    onSelectFilter: (StationFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayStation: (StationEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteCustomStation: (String) -> Unit,
    onOpenFullPlayer: () -> Unit,
    onOpenAddCustomDialog: () -> Unit,
    onSyncDirectory: () -> Unit,
    onToggleRecording: () -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val activeStation = uiState.playback.activeStation
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val isBuffering = uiState.playback.status == PlaybackStatus.BUFFERING

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 760.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Header
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "හෙළවේව් FM",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ශ්‍රී ලංකා සිංහල සහ බෞද්ධ ගුවන්විදුලි",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSyncDirectory,
                            modifier = Modifier.testTag("sync_directory_button")
                        ) {
                            if (uiState.isSyncingDirectory) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = neon.primary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "නාලිකා යාවත්කාලීන කරන්න",
                                    tint = neon.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenAddCustomDialog,
                            modifier = Modifier.testTag("add_custom_station_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "නව නාලිකාවක් එක් කරන්න",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Hero Now Playing Liquid Glass Card
            if (activeStation != null) {
                item(span = { GridItemSpan(columns) }) {
                    LiquidGlassSurface(
                        isHighlighted = true,
                        onClick = onOpenFullPlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hero_now_playing_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StationArtwork(
                                    station = activeStation,
                                    size = 64.dp,
                                    isPlaying = isPlaying
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    LiveBadgePill(
                                        isLive = isPlaying,
                                        isBuffering = isBuffering,
                                        isRecording = uiState.playback.isRecording
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = activeStation.nameSinhala,
                                        color = TextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = uiState.playback.icyMetadata
                                            ?: "${activeStation.frequency} • ${activeStation.category.sinhalaLabel}",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = onToggleRecording,
                                    modifier = Modifier.testTag("hero_record_button")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.playback.isRecording) {
                                            Icons.Default.Stop
                                        } else {
                                            Icons.Default.RadioButtonChecked
                                        },
                                        contentDescription = if (uiState.playback.isRecording) {
                                            "පටිගත කිරීම නතර කරන්න"
                                        } else {
                                            "සජීවීව පටිගත කරන්න"
                                        },
                                        tint = if (uiState.playback.isRecording) LiveRed else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Surface(
                                    onClick = onTogglePlayPause,
                                    shape = CircleShape,
                                    color = neon.primary,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("hero_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isBuffering) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                color = Color.Black,
                                                strokeWidth = 2.5.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "නවත්වන්න" else "වාදනය කරන්න",
                                                tint = Color.Black,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.preferences.visualizerEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))
                                NeonAudioVisualizer(
                                    bars = spectrumBars,
                                    isPlaying = isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                )
                            }

                            AnimatedVisibility(visible = uiState.playback.errorMessage != null) {
                                Text(
                                    text = uiState.playback.errorMessage.orEmpty(),
                                    color = LiveRed,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Search Bar
            item(span = { GridItemSpan(columns) }) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "නාලිකාව හෝ FM අංකය සොයන්න...",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = neon.primary
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "සෙවුම හිස් කරන්න",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlassBaseLow,
                        unfocusedContainerColor = GlassBaseLow,
                        focusedBorderColor = neon.primary.copy(alpha = 0.7f),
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

            // Category Filter Chips
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StationFilter.entries.forEach { filter ->
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassBaseLow,
                                labelColor = TextSecondary,
                                selectedContainerColor = neon.primary.copy(alpha = 0.22f),
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlassRimSoft,
                                selectedBorderColor = neon.primary
                            ),
                            shape = CircleShape,
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Recently Played Horizontal Strip
            if (uiState.recentStations.isNotEmpty() && uiState.searchQuery.isBlank() && uiState.selectedFilter == StationFilter.ALL) {
                item(span = { GridItemSpan(columns) }) {
                    Column {
                        LiquidGlassSectionHeader(
                            title = "මෑතකදී ඇසූ නාලිකා",
                            subtitle = "ඉක්මනින් නැවත සම්බන්ධ වන්න"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.recentStations, key = { "recent_${it.id}" }) { station ->
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(20.dp),
                                    isHighlighted = activeStation?.id == station.id && isPlaying,
                                    onClick = { onPlayStation(station) },
                                    modifier = Modifier.width(176.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StationArtwork(
                                            station = station,
                                            size = 42.dp,
                                            isPlaying = activeStation?.id == station.id && isPlaying
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = station.nameSinhala,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = station.frequency,
                                                color = neon.primary,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Station Grid Section Header
            item(span = { GridItemSpan(columns) }) {
                LiquidGlassSectionHeader(
                    title = "සිංහල සහ බෞද්ධ නාලිකා",
                    subtitle = "නාලිකා ${uiState.filteredStations.size} ක් හමු විය"
                )
            }

            // Empty State
            if (uiState.filteredStations.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "ගැළපෙන නාලිකා හමු නොවීය",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "වෙනත් ප්‍රවර්ගයක් තෝරන්න හෝ '+' මගින් නව සිංහල/බෞද්ධ URL එකක් එක් කරන්න.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredStations, key = { it.id }) { station ->
                    val isCurrent = activeStation?.id == station.id
                    val isStationPlaying = isCurrent && isPlaying
                    StationGridCard(
                        station = station,
                        isCurrent = isCurrent,
                        isPlaying = isStationPlaying,
                        onClick = { onPlayStation(station) },
                        onToggleFavorite = { onToggleFavorite(station.id) },
                        onDeleteCustom = { onDeleteCustomStation(station.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StationGridCard(
    station: StationEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteCustom: () -> Unit
) {
    val neon = LocalNeonPalette.current
    val categoryColor = when (station.category) {
        StationCategory.BUDDHIST -> Color(0xFFFFD60A)
        StationCategory.NEWS_TALK -> neon.secondary
        else -> neon.primary
    }

    LiquidGlassSurface(
        isHighlighted = isCurrent,
        shape = RoundedCornerShape(24.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_card_${station.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                StationArtwork(
                    station = station,
                    size = 52.dp,
                    isPlaying = isPlaying
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (station.isCustom) {
                        IconButton(onClick = onDeleteCustom) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "අභිරුචි නාලිකාව මකන්න",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_btn_${station.id}")
                    ) {
                        Icon(
                            imageVector = if (station.isFavorite) {
                                Icons.Default.Favorite
                            } else {
                                Icons.Default.FavoriteBorder
                            },
                            contentDescription = "ප්‍රියතම ලැයිස්තුවට එක් කරන්න",
                            tint = if (station.isFavorite) LiveRed else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = station.nameSinhala,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 19.sp,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = station.subtitleSinhala,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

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
                        text = station.category.sinhalaLabel,
                        color = categoryColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "වාදනය වේ",
                        tint = neon.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = station.frequency,
                        color = TextMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
