package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.ui.RadioMainUiState
import com.example.ui.components.AmoledLiquidBackground
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.NeonAudioVisualizer
import com.example.ui.components.PulsingHaloRing
import com.example.ui.components.StationArtwork
import com.example.ui.theme.DeepVoid
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FullPlayerPane(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleRecording: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onShareStation: (StationEntity) -> Unit,
    onToggleCarMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val station = uiState.playback.activeStation
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val isBuffering = uiState.playback.status == PlaybackStatus.BUFFERING
    val isCarMode = uiState.preferences.carModeDefault
    val energy = spectrumBars.take(8).ifEmpty { listOf(0.1f) }.average().toFloat().coerceIn(0.08f, 1.0f)

    var showSleepPicker by remember { mutableStateOf(false) }

    AmoledLiquidBackground(
        isPlaying = isPlaying,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCloseButton) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_full_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "පහළට දමන්න",
                            tint = TextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                LiveBadgePill(
                    isLive = isPlaying,
                    isBuffering = isBuffering,
                    isRecording = uiState.playback.isRecording
                )

                IconButton(
                    onClick = { onToggleCarMode(!isCarMode) },
                    modifier = Modifier.testTag("toggle_car_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "රිය පැදවීමේ ප්‍රකාරය",
                        tint = if (isCarMode) neon.primary else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Artwork Disc with Pulsing Neon Halo
            Box(
                modifier = Modifier.size(if (isCarMode) 170.dp else 230.dp),
                contentAlignment = Alignment.Center
            ) {
                PulsingHaloRing(
                    audioEnergy = energy,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
                StationArtwork(
                    station = station,
                    size = if (isCarMode) 128.dp else 174.dp,
                    isPlaying = isPlaying,
                    rotateWhenPlaying = true
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Station title + favorite
            Text(
                text = if (uiState.playback.isPlayingClip) {
                    uiState.playback.playingClipTitle ?: "පටිගත කළ විකාශනය"
                } else {
                    station?.nameSinhala ?: "නාලිකාවක් තෝරන්න"
                },
                color = TextPrimary,
                fontSize = if (isCarMode) 24.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = uiState.playback.icyMetadata
                    ?: station?.subtitleSinhala
                    ?: "ශ්‍රී ලංකා සිංහල සහ බෞද්ධ ගුවන්විදුලි",
                color = neon.primary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${station?.frequency ?: ""} • ${uiState.playback.bitrateInfo}",
                color = TextSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp
            )

            if (uiState.playback.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.playback.errorMessage,
                    color = LiveRed,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Visualizer inside glass capsule
            if (uiState.preferences.visualizerEnabled) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NeonAudioVisualizer(
                        bars = spectrumBars,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Primary Transport Controls (Extra large in Car Mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPrevious,
                    shape = CircleShape,
                    color = GlassBaseLow,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .size(if (isCarMode) 72.dp else 56.dp)
                        .testTag("player_previous_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "පෙර නාලිකාව",
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCarMode) 36.dp else 28.dp)
                        )
                    }
                }

                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = neon.primary,
                    modifier = Modifier
                        .size(if (isCarMode) 96.dp else 78.dp)
                        .testTag("player_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "නවත්වන්න" else "වාදනය කරන්න",
                                tint = Color.Black,
                                modifier = Modifier.size(if (isCarMode) 48.dp else 38.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onNext,
                    shape = CircleShape,
                    color = GlassBaseLow,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .size(if (isCarMode) 72.dp else 56.dp)
                        .testTag("player_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "ඊළඟ නාලිකාව",
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCarMode) 36.dp else 28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Liquid Glass Action Dock (Favorite, Record, Sleep Timer, EQ, Share)
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (station != null) {
                        IconButton(
                            onClick = { onToggleFavorite(station.id) },
                            modifier = Modifier.testTag("full_player_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "ප්‍රියතම",
                                tint = if (station.isFavorite) LiveRed else TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleRecording,
                        modifier = Modifier.testTag("full_player_record_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.playback.isRecording) Icons.Default.Stop else Icons.Default.RadioButtonChecked,
                            contentDescription = "පටිගත කරන්න",
                            tint = if (uiState.playback.isRecording) LiveRed else TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = { showSleepPicker = true },
                        modifier = Modifier.testTag("full_player_sleep_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "නින්ද කාල ගණකය",
                            tint = if (uiState.playback.sleepTimerRemainingSec != null) neon.primary else TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier.testTag("full_player_eq_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Equalizer,
                            contentDescription = "ඊක්වලයිසර්",
                            tint = if (uiState.preferences.eqEnabled) neon.primary else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (station != null) {
                        IconButton(
                            onClick = { onShareStation(station) },
                            modifier = Modifier.testTag("full_player_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "බෙදාගන්න",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.playback.isRecording) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "● පටිගත වේ: ${formatSeconds(uiState.playback.recordingSeconds)}",
                    color = LiveRed,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            uiState.playback.sleepTimerRemainingSec?.let { rem ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "නින්ද කාල ගණකය: ${formatSeconds(rem)}",
                    color = neon.primary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp
                )
            }
        }
    }

    if (showSleepPicker) {
        AlertDialog(
            onDismissRequest = { showSleepPicker = false },
            containerColor = DeepVoid,
            title = { Text("නින්ද කාල ගණකය", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "තෝරන ලද කාලය අවසානයේ ශබ්දය ක්‍රමයෙන් අඩු වී නතර වේ.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onStartSleepTimer(mins)
                                    showSleepPicker = false
                                },
                                label = { Text("මිනි. $mins") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (uiState.playback.sleepTimerRemainingSec != null) {
                    TextButton(
                        onClick = {
                            onCancelSleepTimer()
                            showSleepPicker = false
                        }
                    ) {
                        Text("කාල ගණකය නතර කරන්න", color = LiveRed)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleepPicker = false }) {
                    Text("වසන්න", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun AddCustomStationDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, frequency: String, category: StationCategory) -> Unit
) {
    val neon = LocalNeonPalette.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(StationCategory.SINHALA_MUSIC) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = {
            Text(
                text = "නව සිංහල / බෞද්ධ නාලිකාවක්",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("නාලිකාවේ නම (උදා: සිතුමිණ FM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (http:// හෝ https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = frequency,
                    onValueChange = { frequency = it },
                    label = { Text("සංඛ්‍යාතය (උදා: 99.5 FM - අත්‍යවශ්‍ය නොවේ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("ප්‍රවර්ගය:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        StationCategory.BUDDHIST,
                        StationCategory.SINHALA_MUSIC,
                        StationCategory.NEWS_TALK,
                        StationCategory.CUSTOM
                    ).forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.sinhalaLabel, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = neon.primary.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && url.isNotBlank()) {
                        onConfirm(name, url, frequency, category)
                    }
                },
                enabled = name.isNotBlank() && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = neon.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("එකතු කරන්න", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("අවලංගු කරන්න", color = TextSecondary)
            }
        }
    )
}
