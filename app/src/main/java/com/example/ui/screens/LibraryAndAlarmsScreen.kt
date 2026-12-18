package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LocalAudioTrackEntity
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.ScheduledRecordingEntity
import com.example.data.model.StationEntity
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.DeepVoid
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun LibraryAndAlarmsScreen(
    uiState: RadioMainUiState,
    onStartSleepTimer: (Int) -> Unit,
    onAddSleepMinutes: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleRecording: () -> Unit,
    onPlayRecording: (RecordedClipEntity) -> Unit,
    onPlayLocalTrack: (LocalAudioTrackEntity) -> Unit,
    onImportLocalAudio: (List<Uri>) -> Unit,
    onDeleteLocalTrack: (LocalAudioTrackEntity) -> Unit,
    onToggleClipPlayPause: () -> Unit,
    onSeekClipTo: (Long) -> Unit,
    onSeekClipBy: (Long) -> Unit,
    onNextLocalTrack: () -> Unit,
    onPrevLocalTrack: () -> Unit,
    onResumeLiveRadio: () -> Unit,
    onStopClipOnly: () -> Unit,
    onRenameRecording: (RecordedClipEntity, String) -> Unit,
    onShareRecording: (RecordedClipEntity) -> Unit,
    onDeleteRecording: (RecordedClipEntity) -> Unit,
    onAddAlarm: (StationEntity, Int, Int, Int, String) -> Unit,
    onToggleAlarm: (RadioAlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (RadioAlarmEntity) -> Unit,
    onAddScheduledRecording: (StationEntity, Int, Int, Int, Int, String) -> Unit,
    onToggleScheduledRecording: (ScheduledRecordingEntity, Boolean) -> Unit,
    onDeleteScheduledRecording: (ScheduledRecordingEntity) -> Unit,
    onOpenDhammaSchedule: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    var showAddAlarmDialog by remember { mutableStateOf(false) }
    var showAddAutoRecordDialog by remember { mutableStateOf(false) }
    var clipToRename by remember { mutableStateOf<RecordedClipEntity?>(null) }

    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(30) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportLocalAudio(uris)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 10.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Timers, Alarms & Audio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sleep Timer, Scheduled Auto-Rec, Downloads/Radio & Local MP3",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onOpenDhammaSchedule,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("timers_open_poya_button")
                ) {
                    Icon(Icons.Default.Brightness3, contentDescription = null, tint = Color(0xFFFFD60A), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Poya", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Custom Hours + Minutes Sleep Timer Card
        item {
            val remaining = uiState.playback.sleepTimerRemainingSec
            LiquidGlassSurface(isHighlighted = remaining != null) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = neon.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Sleep Timer (Hours & Minutes)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    text = if (remaining != null) {
                                        "Stopping in ${formatSeconds(remaining)} (smooth fade-out)"
                                    } else {
                                        "Set any custom hours and minutes"
                                    },
                                    color = if (remaining != null) neon.primary else TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (remaining != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onAddSleepMinutes(10) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, neon.primary)
                                ) {
                                    Text("+10m", color = neon.primary, fontSize = 11.sp)
                                }
                                TextButton(
                                    onClick = onCancelSleepTimer,
                                    modifier = Modifier.testTag("cancel_sleep_timer_btn")
                                ) {
                                    Text("Cancel", color = LiveRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("HOURS", color = TextMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = { customHours = (customHours - 1).coerceAtLeast(0) },
                                        modifier = Modifier.testTag("sleep_hours_minus")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease hours", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "${customHours}h",
                                        color = neon.primary,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { customHours = (customHours + 1).coerceAtMost(24) },
                                        modifier = Modifier.testTag("sleep_hours_plus")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase hours", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("MINUTES", color = TextMuted, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = {
                                            customMinutes = if (customMinutes >= 5) customMinutes - 5 else 55
                                        },
                                        modifier = Modifier.testTag("sleep_minutes_minus")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease minutes", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "${customMinutes}m",
                                        color = neon.secondary,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            customMinutes = (customMinutes + 5) % 60
                                        },
                                        modifier = Modifier.testTag("sleep_minutes_plus")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase minutes", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { customMinutes = (customMinutes + 1) % 60 },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.secondary.copy(alpha = 0.5f))
                        ) {
                            Text("+1 min", color = TextPrimary, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onStartSleepTimer(customHours * 60 + customMinutes) },
                            enabled = (customHours * 60 + customMinutes) > 0,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_custom_sleep_timer_btn")
                        ) {
                            Text(
                                text = "Start ${customHours}h ${customMinutes}m Timer",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
                            Surface(
                                onClick = { onStartSleepTimer(mins) },
                                shape = CircleShape,
                                color = GlassBaseLow,
                                border = BorderStroke(1.dp, neon.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.testTag("sleep_timer_${mins}_min")
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Auto-Record Section
        item {
            LiquidGlassSectionHeader(
                title = "Scheduled Auto-Record (${uiState.scheduledRecordings.size})",
                subtitle = "Record programs automatically to Downloads/Radio",
                trailing = {
                    Button(
                        onClick = { showAddAutoRecordDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = LiveRed, contentColor = Color.White),
                        shape = CircleShape,
                        modifier = Modifier.testTag("add_scheduled_record_button")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
        }

        if (uiState.scheduledRecordings.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = LiveRed, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Tap 'Schedule' to auto-record daily Pirith or shows while you're away.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(uiState.scheduledRecordings, key = { "sched_${it.id}" }) { sched ->
                LiquidGlassSurface(isHighlighted = sched.isEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = String.format("%02d:%02d • %dm", sched.hour, sched.minute, sched.durationMinutes),
                                color = if (sched.isEnabled) LiveRed else TextMuted,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(sched.stationName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${sched.label} • ${formatRepeatDays(sched.repeatDaysMask)}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = { onDeleteScheduledRecording(sched) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Auto-Record", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                        Switch(
                            checked = sched.isEnabled,
                            onCheckedChange = { onToggleScheduledRecording(sched, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LiveRed)
                        )
                    }
                }
            }
        }

        // Wake-Up Radio Alarms Section
        item {
            LiquidGlassSectionHeader(
                title = "Wake-Up Radio Alarms (${uiState.alarms.size})",
                subtitle = "Auto-play Pirith or Sinhala FM on schedule",
                trailing = {
                    Button(
                        onClick = { showAddAlarmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black),
                        shape = CircleShape,
                        modifier = Modifier.testTag("add_alarm_button")
                    ) {
                        Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Alarm", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
        }

        if (uiState.alarms.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "No alarms scheduled yet. Tap 'New Alarm' to wake up with Rangiri, Shraddha, or Hiru FM.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(uiState.alarms, key = { "alarm_${it.id}" }) { alarm ->
                LiquidGlassSurface(isHighlighted = alarm.isEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = String.format("%02d:%02d", alarm.hour, alarm.minute),
                                color = if (alarm.isEnabled) neon.primary else TextMuted,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(alarm.stationName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatRepeatDays(alarm.repeatDaysMask), color = TextSecondary, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onDeleteAlarm(alarm) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Alarm", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                        Switch(
                            checked = alarm.isEnabled,
                            onCheckedChange = { onToggleAlarm(alarm, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neon.primary)
                        )
                    }
                }
            }
        }

        // Independent In-App Offline Player Card (Serves BOTH Recorded Clips & Local MP3s!)
        item {
            val clipState = uiState.clipPlayback
            AnimatedVisibility(visible = clipState.activeClipId != null || clipState.activeTrackId != null) {
                LiquidGlassSurface(isHighlighted = true) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (clipState.isLocalTrack) "LOCAL AUDIO PLAYER" else "RECORDING PLAYER",
                                    color = neon.primary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = clipState.title.orEmpty(),
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onStopClipOnly) {
                                Icon(Icons.Default.Close, contentDescription = "Close Audio Player", tint = TextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }

                        if (clipState.errorMessage != null) {
                            Text(clipState.errorMessage, color = LiveRed, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }

                        val maxMs = clipState.durationMs.coerceAtLeast(1000L)
                        Slider(
                            value = clipState.positionMs.coerceIn(0L, maxMs).toFloat(),
                            onValueChange = { onSeekClipTo(it.toLong()) },
                            valueRange = 0f..maxMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = neon.primary,
                                activeTrackColor = neon.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatSeconds((clipState.positionMs / 1000L).toInt()), color = TextSecondary, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                            Text(formatSeconds((clipState.durationMs / 1000L).toInt()), color = TextSecondary, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (clipState.isLocalTrack) {
                                IconButton(onClick = onPrevLocalTrack) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", tint = TextPrimary, modifier = Modifier.size(22.dp))
                                }
                            } else {
                                IconButton(onClick = { onSeekClipBy(-10_000L) }) {
                                    Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s", tint = TextPrimary, modifier = Modifier.size(24.dp))
                                }
                            }

                            Surface(
                                onClick = onToggleClipPlayPause,
                                shape = CircleShape,
                                color = neon.primary,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (clipState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or Pause",
                                        tint = Color.Black,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            if (clipState.isLocalTrack) {
                                IconButton(onClick = onNextLocalTrack) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = TextPrimary, modifier = Modifier.size(22.dp))
                                }
                            } else {
                                IconButton(onClick = { onSeekClipBy(10_000L) }) {
                                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = TextPrimary, modifier = Modifier.size(24.dp))
                                }
                            }

                            OutlinedButton(
                                onClick = onResumeLiveRadio,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, neon.secondary)
                            ) {
                                Icon(Icons.Default.Radio, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Live Radio", color = TextPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Local MP3 / Pirith File Player Section
        item {
            LiquidGlassSectionHeader(
                title = "Local MP3 & Pirith Library (${uiState.localTracks.size})",
                subtitle = "Play songs & Dhamma audio files from your phone",
                trailing = {
                    Button(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black),
                        modifier = Modifier.testTag("add_local_audio_button")
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add MP3", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
        }

        if (uiState.localTracks.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = neon.primary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Tap 'Add MP3' to pick Sinhala songs, Pirith, or Bana files from your device.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(uiState.localTracks, key = { "track_${it.id}" }) { track ->
                val isPlayingThis = uiState.clipPlayback.activeTrackId == track.id && uiState.clipPlayback.isPlaying
                LiquidGlassSurface(isHighlighted = uiState.clipPlayback.activeTrackId == track.id) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                if (uiState.clipPlayback.activeTrackId == track.id) onToggleClipPlayPause()
                                else onPlayLocalTrack(track)
                            },
                            shape = CircleShape,
                            color = neon.secondary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, neon.secondary),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play Local Audio",
                                    tint = neon.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} • ${formatSeconds((track.durationMs / 1000L).toInt())}",
                                color = TextSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = { onDeleteLocalTrack(track) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Track", tint = LiveRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Live Recordings Section (Saved to Downloads/Radio)
        item {
            LiquidGlassSectionHeader(
                title = "Recordings (${uiState.recordings.size})",
                subtitle = "Saved in Downloads/Radio",
                trailing = {
                    val rec = uiState.playback.isRecording
                    Button(
                        onClick = onToggleRecording,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (rec) LiveRed else neon.secondary,
                            contentColor = if (rec) Color.White else Color.Black
                        ),
                        modifier = Modifier.testTag("library_record_toggle")
                    ) {
                        Icon(
                            imageVector = if (rec) Icons.Default.Stop else Icons.Default.RadioButtonChecked,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (rec) "Stop (${formatSeconds(uiState.playback.recordingSeconds)})" else "Record Live",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }

        if (uiState.recordings.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = neon.primary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "No recordings yet. Tap 'Record Live' to capture streams directly to Downloads/Radio.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(uiState.recordings, key = { "clip_${it.id}" }) { clip ->
                val isPlayingThisClip = uiState.clipPlayback.activeClipId == clip.id && uiState.clipPlayback.isPlaying
                LiquidGlassSurface(isHighlighted = uiState.clipPlayback.activeClipId == clip.id) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                if (uiState.clipPlayback.activeClipId == clip.id) onToggleClipPlayPause()
                                else onPlayRecording(clip)
                            },
                            shape = CircleShape,
                            color = neon.primary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, neon.primary),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlayingThisClip) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play Recording",
                                    tint = neon.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.title,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatSeconds((clip.durationMs / 1000L).toInt())} • ${clip.fileSizeBytes / 1024} KB • Downloads/Radio",
                                color = TextSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = { clipToRename = clip }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onShareRecording(clip) }) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = neon.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteRecording(clip) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = LiveRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddAlarmDialog && uiState.stations.isNotEmpty()) {
        AddRadioAlarmDialog(
            stations = uiState.stations,
            defaultStation = uiState.playback.activeStation ?: uiState.stations.first(),
            onDismiss = { showAddAlarmDialog = false },
            onSave = { station, hour, minute, mask, label ->
                onAddAlarm(station, hour, minute, mask, label)
                showAddAlarmDialog = false
            }
        )
    }

    if (showAddAutoRecordDialog && uiState.stations.isNotEmpty()) {
        AddScheduledRecordingDialog(
            stations = uiState.stations,
            defaultStation = uiState.playback.activeStation ?: uiState.stations.first(),
            onDismiss = { showAddAutoRecordDialog = false },
            onSave = { station, hour, minute, durMin, mask, label ->
                onAddScheduledRecording(station, hour, minute, durMin, mask, label)
                showAddAutoRecordDialog = false
            }
        )
    }

    clipToRename?.let { clip ->
        var newName by remember(clip.id) { mutableStateOf(clip.title) }
        AlertDialog(
            onDismissRequest = { clipToRename = null },
            containerColor = DeepVoid,
            title = { Text("Rename Recording", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Clip Title") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameRecording(clip, newName)
                    clipToRename = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { clipToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRadioAlarmDialog(
    stations: List<StationEntity>,
    defaultStation: StationEntity,
    onDismiss: () -> Unit,
    onSave: (StationEntity, Int, Int, Int, String) -> Unit
) {
    val neon = LocalNeonPalette.current
    val timeState = rememberTimePickerState(initialHour = 5, initialMinute = 0, is24Hour = false)
    var selectedStation by remember { mutableStateOf(defaultStation) }
    var daysMask by remember { mutableIntStateOf(0b1111111) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = {
            Text("Schedule Radio Alarm", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TimePicker(state = timeState)

                Text("Station:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stations.take(12).forEach { station ->
                        val selected = selectedStation.id == station.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedStation = station },
                            label = { Text(station.nameSinhala, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = neon.primary.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }

                Text("Repeat Days:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLabels.forEachIndexed { idx, label ->
                        val active = (daysMask and (1 shl idx)) != 0
                        FilterChip(
                            selected = active,
                            onClick = { daysMask = daysMask xor (1 shl idx) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedStation,
                        timeState.hour,
                        timeState.minute,
                        daysMask,
                        "Morning Radio Alarm"
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black)
            ) {
                Text("Save Alarm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddScheduledRecordingDialog(
    stations: List<StationEntity>,
    defaultStation: StationEntity,
    onDismiss: () -> Unit,
    onSave: (StationEntity, Int, Int, Int, Int, String) -> Unit
) {
    val neon = LocalNeonPalette.current
    val timeState = rememberTimePickerState(initialHour = 5, initialMinute = 0, is24Hour = false)
    var selectedStation by remember { mutableStateOf(defaultStation) }
    var durationMinutes by remember { mutableIntStateOf(30) }
    var daysMask by remember { mutableIntStateOf(0b1111111) }
    var label by remember { mutableStateOf("Daily Dhamma / Program") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = {
            Text("Schedule Auto-Recording", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimePicker(state = timeState)

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text("Recording Label") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Duration:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 30, 45, 60, 90, 120).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Station:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stations.take(12).forEach { station ->
                        val selected = selectedStation.id == station.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedStation = station },
                            label = { Text(station.nameSinhala, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = neon.primary.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }

                Text("Repeat Days:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLabels.forEachIndexed { idx, dLabel ->
                        val active = (daysMask and (1 shl idx)) != 0
                        FilterChip(
                            selected = active,
                            onClick = { daysMask = daysMask xor (1 shl idx) },
                            label = { Text(dLabel, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedStation,
                        timeState.hour,
                        timeState.minute,
                        durationMinutes,
                        daysMask,
                        label
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = LiveRed, contentColor = Color.White)
            ) {
                Text("Schedule Rec", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

fun formatSeconds(sec: Int): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}

private fun formatRepeatDays(mask: Int): String {
    if (mask == 0) return "One-time"
    if (mask == 0b1111111) return "Every day"
    val days = dayLabels.filterIndexed { index, _ -> (mask and (1 shl index)) != 0 }
    return days.joinToString(", ")
}
