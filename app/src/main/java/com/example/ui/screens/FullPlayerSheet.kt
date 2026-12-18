package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.bouncePressScale
import com.example.ui.theme.DeepVoid
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun FullPlayerPane(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRandomStation: () -> Unit,
    onReconnectStream: () -> Unit,
    onUpdateVolume: (Float) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleRecording: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onShareStation: (StationEntity) -> Unit,
    onToggleCarMode: (Boolean) -> Unit,
    onCycleTheme: () -> Unit,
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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCloseButton) {
                    val closeIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onClose,
                        interactionSource = closeIx,
                        modifier = Modifier
                            .bouncePressScale(closeIx, pressedScale = 0.86f)
                            .testTag("close_full_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Minimize Player",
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val themeIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onCycleTheme,
                        interactionSource = themeIx,
                        modifier = Modifier
                            .bouncePressScale(themeIx, pressedScale = 0.86f)
                            .testTag("full_player_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Switch Neon Theme",
                            tint = neon.secondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    val carIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { onToggleCarMode(!isCarMode) },
                        interactionSource = carIx,
                        modifier = Modifier
                            .bouncePressScale(carIx, pressedScale = 0.86f)
                            .testTag("toggle_car_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = "Car Mode",
                            tint = if (isCarMode) neon.primary else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Artwork Disc with Pulsing Neon Halo
            Box(
                modifier = Modifier.size(if (isCarMode) 160.dp else 210.dp),
                contentAlignment = Alignment.Center
            ) {
                PulsingHaloRing(
                    audioEnergy = energy,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
                StationArtwork(
                    station = station,
                    size = if (isCarMode) 120.dp else 160.dp,
                    isPlaying = isPlaying,
                    rotateWhenPlaying = true
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = station?.nameSinhala ?: "Select a Channel",
                color = TextPrimary,
                fontSize = if (isCarMode) 24.sp else 21.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = uiState.playback.icyMetadata
                    ?: station?.subtitleSinhala
                    ?: "Sri Lanka Sinhala & Buddhist Live Radio",
                color = neon.primary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = listOfNotNull(
                    station?.frequency?.takeIf { it.isNotBlank() },
                    station?.category?.displayLabel,
                    uiState.playback.bitrateInfo
                ).joinToString(" • "),
                color = TextSecondary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            if (uiState.playback.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uiState.playback.errorMessage,
                        color = LiveRed,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    OutlinedButton(
                        onClick = onReconnectStream,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, neon.primary)
                    ) {
                        Text("Retry", color = neon.primary, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.preferences.visualizerEnabled) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NeonAudioVisualizer(
                        bars = spectrumBars,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume",
                    tint = neon.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = uiState.preferences.playerVolume,
                    onValueChange = onUpdateVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = neon.primary,
                        activeTrackColor = neon.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("full_player_volume_slider")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(uiState.preferences.playerVolume * 100).roundToInt()}%",
                    color = TextSecondary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val randomIx = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onRandomStation,
                    interactionSource = randomIx,
                    modifier = Modifier
                        .bouncePressScale(randomIx, pressedScale = 0.86f)
                        .testTag("player_random_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Random Channel",
                        tint = neon.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                val prevIx = remember { MutableInteractionSource() }
                Surface(
                    onClick = onPrevious,
                    interactionSource = prevIx,
                    shape = CircleShape,
                    color = GlassBaseLow,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .bouncePressScale(prevIx, pressedScale = 0.88f)
                        .size(if (isCarMode) 68.dp else 54.dp)
                        .testTag("player_previous_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Channel",
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCarMode) 34.dp else 26.dp)
                        )
                    }
                }

                val playIx = remember { MutableInteractionSource() }
                Surface(
                    onClick = onPlayPause,
                    interactionSource = playIx,
                    shape = CircleShape,
                    color = neon.primary,
                    modifier = Modifier
                        .bouncePressScale(playIx, pressedScale = 0.88f)
                        .size(if (isCarMode) 90.dp else 74.dp)
                        .testTag("player_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(if (isCarMode) 44.dp else 36.dp)
                            )
                        }
                    }
                }

                val nextIx = remember { MutableInteractionSource() }
                Surface(
                    onClick = onNext,
                    interactionSource = nextIx,
                    shape = CircleShape,
                    color = GlassBaseLow,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .bouncePressScale(nextIx, pressedScale = 0.88f)
                        .size(if (isCarMode) 68.dp else 54.dp)
                        .testTag("player_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Channel",
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCarMode) 34.dp else 26.dp)
                        )
                    }
                }

                val reconnectIx = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onReconnectStream,
                    interactionSource = reconnectIx,
                    modifier = Modifier
                        .bouncePressScale(reconnectIx, pressedScale = 0.86f)
                        .testTag("player_reconnect_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reconnect Stream",
                        tint = neon.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                        val favIx = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = { onToggleFavorite(station.id) },
                            interactionSource = favIx,
                            modifier = Modifier
                                .bouncePressScale(favIx, pressedScale = 0.85f)
                                .testTag("full_player_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (station.isFavorite) LiveRed else TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    val recIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onToggleRecording,
                        interactionSource = recIx,
                        modifier = Modifier
                            .bouncePressScale(recIx, pressedScale = 0.85f)
                            .testTag("full_player_record_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.playback.isRecording) Icons.Default.Stop else Icons.Default.RadioButtonChecked,
                            contentDescription = "Record Live to Downloads/Radio",
                            tint = if (uiState.playback.isRecording) LiveRed else TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val sleepIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { showSleepPicker = true },
                        interactionSource = sleepIx,
                        modifier = Modifier
                            .bouncePressScale(sleepIx, pressedScale = 0.85f)
                            .testTag("full_player_sleep_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = if (uiState.playback.sleepTimerRemainingSec != null) neon.primary else TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val eqIx = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onOpenEqualizer,
                        interactionSource = eqIx,
                        modifier = Modifier
                            .bouncePressScale(eqIx, pressedScale = 0.85f)
                            .testTag("full_player_eq_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Equalizer,
                            contentDescription = "Equalizer",
                            tint = if (uiState.preferences.eqEnabled) neon.primary else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (station != null) {
                        val shareIx = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = { onShareStation(station) },
                            interactionSource = shareIx,
                            modifier = Modifier
                                .bouncePressScale(shareIx, pressedScale = 0.85f)
                                .testTag("full_player_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Channel",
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
                    text = "● REC to Downloads/Radio: ${formatSeconds(uiState.playback.recordingSeconds)}",
                    color = LiveRed,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            uiState.playback.sleepTimerRemainingSec?.let { rem ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Sleep Timer: ${formatSeconds(rem)} remaining",
                    color = neon.primary,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp
                )
            }
        }
    }

    if (showSleepPicker) {
        CustomSleepTimerDialog(
            isTimerActive = uiState.playback.sleepTimerRemainingSec != null,
            onDismiss = { showSleepPicker = false },
            onStart = { totalMinutes ->
                onStartSleepTimer(totalMinutes)
                showSleepPicker = false
            },
            onCancelTimer = {
                onCancelSleepTimer()
                showSleepPicker = false
            }
        )
    }
}

@Composable
private fun CustomSleepTimerDialog(
    isTimerActive: Boolean,
    onDismiss: () -> Unit,
    onStart: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    val neon = LocalNeonPalette.current
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = { Text("Custom Sleep Timer", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose any hours & minutes. Volume fades out smoothly before stopping.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("HOURS", color = TextMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(onClick = { hours = (hours - 1).coerceAtLeast(0) }) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease hours", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                                Text("${hours}h", color = neon.primary, fontFamily = JetBrainsMonoFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { hours = (hours + 1).coerceAtMost(24) }) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase hours", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    LiquidGlassSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("MINUTES", color = TextMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(onClick = { minutes = if (minutes >= 5) minutes - 5 else 55 }) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease minutes", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                                Text("${minutes}m", color = neon.secondary, fontFamily = JetBrainsMonoFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { minutes = (minutes + 5) % 60 }) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase minutes", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
                        FilterChip(
                            selected = false,
                            onClick = { onStart(mins) },
                            label = { Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp) }
                        )
                    }
                }

                if (isTimerActive) {
                    TextButton(onClick = onCancelTimer) {
                        Text("Cancel Active Sleep Timer", color = LiveRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(hours * 60 + minutes) },
                enabled = (hours * 60 + minutes) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black)
            ) {
                Text("Start ${hours}h ${minutes}m", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
fun AddCustomStationDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, frequency: String, category: StationCategory, logoUri: Uri?) -> Unit
) {
    val neon = LocalNeonPalette.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(StationCategory.SINHALA_MUSIC) }
    var pickedLogoUri by remember { mutableStateOf<Uri?>(null) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedLogoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = {
            Text(
                text = "Add Sinhala / Buddhist Channel",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name (e.g. Sithumina FM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (http:// or https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = frequency,
                    onValueChange = { frequency = it },
                    label = { Text("Frequency (e.g. 99.5 FM - optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (pickedLogoUri != null) neon.primary else neon.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = if (pickedLogoUri != null) neon.primary else neon.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (pickedLogoUri != null) "Custom Logo Selected ✓" else "Pick Channel Logo (Gallery)",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }

                Text("Category:", color = TextSecondary, fontSize = 12.sp)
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
                            label = { Text(cat.displayLabel, fontSize = 12.sp) },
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
                        onConfirm(name, url, frequency, category, pickedLogoUri)
                    }
                },
                enabled = name.isNotBlank() && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = neon.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("Add Channel", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
