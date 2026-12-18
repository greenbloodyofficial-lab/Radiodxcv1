package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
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
import com.example.data.model.RadioAlarmEntity
import com.example.data.model.RecordedClipEntity
import com.example.data.model.StationEntity
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.DeepVoid
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val sinhalaDayLabels = listOf("සඳු", "අඟ", "බදා", "බ්‍රහ", "සිකු", "සෙන", "ඉරි")

@Composable
fun LibraryAndAlarmsScreen(
    uiState: RadioMainUiState,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleRecording: () -> Unit,
    onPlayRecording: (RecordedClipEntity) -> Unit,
    onRenameRecording: (RecordedClipEntity, String) -> Unit,
    onShareRecording: (RecordedClipEntity) -> Unit,
    onDeleteRecording: (RecordedClipEntity) -> Unit,
    onAddAlarm: (StationEntity, Int, Int, Int, String) -> Unit,
    onToggleAlarm: (RadioAlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (RadioAlarmEntity) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    var showAddAlarmDialog by remember { mutableStateOf(false) }
    var clipToRename by remember { mutableStateOf<RecordedClipEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "කාලසටහන් සහ පටිගත කිරීම්",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "නින්ද කාල ගණකය, උදෑසන රේඩියෝ එලාම් සහ ඔබේ පටිගත කිරීම්",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Sleep Timer Card
        item {
            val remaining = uiState.playback.sleepTimerRemainingSec
            LiquidGlassSurface(isHighlighted = remaining != null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "නින්ද කාල ගණකය (Sleep Timer)",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (remaining != null) {
                                        "ඉතිරි කාලය: ${formatSeconds(remaining)} (මෘදුවෙන් නතර වේ)"
                                    } else {
                                        "නියමිත වේලාවකට පසු රේඩියෝව ස්වයංක්‍රීයව නතර කරයි"
                                    },
                                    color = if (remaining != null) neon.primary else TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (remaining != null) {
                            TextButton(
                                onClick = onCancelSleepTimer,
                                modifier = Modifier.testTag("cancel_sleep_timer_btn")
                            ) {
                                Text("අවලංගු කරන්න", color = LiveRed, fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            Surface(
                                onClick = { onStartSleepTimer(mins) },
                                shape = CircleShape,
                                color = GlassBaseLow,
                                border = BorderStroke(1.dp, neon.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.testTag("sleep_timer_${mins}_min")
                            ) {
                                Text(
                                    text = "මිනි. $mins",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wake-Up Radio Alarms Section
        item {
            LiquidGlassSectionHeader(
                title = "උදෑසන රේඩියෝ එලාම්",
                subtitle = "පිරිත් හෝ ප්‍රියතම නාලිකාවෙන් අවදි වන්න",
                trailing = {
                    Button(
                        onClick = { showAddAlarmDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = neon.primary,
                            contentColor = Color.Black
                        ),
                        shape = CircleShape,
                        modifier = Modifier.testTag("add_alarm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAlarm,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("එලාමයක්", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = neon.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "තවම එලාම් සකසා නොමැත. උදෑසන 5:00 පිරිත් විකාශනය සඳහා නව එලාමයක් එක් කරන්න.",
                            color = TextSecondary,
                            fontSize = 13.sp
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
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = alarm.stationName,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatRepeatDays(alarm.repeatDaysMask),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { onDeleteAlarm(alarm) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "එලාමය මකන්න",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Switch(
                            checked = alarm.isEnabled,
                            onCheckedChange = { onToggleAlarm(alarm, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = neon.primary
                            )
                        )
                    }
                }
            }
        }

        // Live Stream Recording Section
        item {
            LiquidGlassSectionHeader(
                title = "සජීවී පටිගත කිරීම් (${uiState.recordings.size})",
                subtitle = "ඔබ පටිගත කළ ධර්ම දේශනා සහ ගීත",
                trailing = {
                    val rec = uiState.playback.isRecording
                    OutlinedButton(
                        onClick = onToggleRecording,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (rec) LiveRed else neon.primary),
                        modifier = Modifier.testTag("library_record_toggle")
                    ) {
                        Icon(
                            imageVector = if (rec) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = if (rec) LiveRed else neon.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (rec) {
                                "නතර කරන්න (${formatSeconds(uiState.playback.recordingSeconds)})"
                            } else {
                                "පටිගත කරන්න"
                            },
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }

        if (uiState.recordings.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = LiveRed.copy(alpha = 0.7f),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "පටිගත කළ ගොනු තවම නොමැත",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "ඕනෑම නාලිකාවක් අසන අතරතුර Record බොත්තම ඔබා සජීවීව සුරකින්න.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(uiState.recordings, key = { "clip_${it.id}" }) { clip ->
                LiquidGlassSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onPlayRecording(clip) },
                            shape = CircleShape,
                            color = neon.primary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, neon.primary),
                            modifier = Modifier.size(48.dp)
                        ) {
                            BoxIconPlay()
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.title,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatSeconds((clip.durationMs / 1000L).toInt())} • ${clip.fileSizeBytes / 1024} KB",
                                color = TextSecondary,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = { clipToRename = clip }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "නම වෙනස් කරන්න",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = { onShareRecording(clip) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "බෙදාගන්න",
                                tint = neon.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteRecording(clip) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "මකන්න",
                                tint = LiveRed,
                                modifier = Modifier.size(19.dp)
                            )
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

    clipToRename?.let { clip ->
        var newName by remember(clip.id) { mutableStateOf(clip.title) }
        AlertDialog(
            onDismissRequest = { clipToRename = null },
            containerColor = DeepVoid,
            title = { Text("පටිගත කිරීමේ නම වෙනස් කරන්න", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("නව නම") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameRecording(clip, newName)
                        clipToRename = null
                    }
                ) {
                    Text("සුරකින්න")
                }
            },
            dismissButton = {
                TextButton(onClick = { clipToRename = null }) {
                    Text("අවලංගු කරන්න")
                }
            }
        )
    }
}

@Composable
private fun BoxIconPlay() {
    val neon = LocalNeonPalette.current
    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "වාදනය කරන්න",
            tint = neon.primary,
            modifier = Modifier.size(24.dp)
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
    var daysMask by remember { mutableIntStateOf(0b1111111) } // Default daily

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepVoid,
        title = {
            Text(
                text = "නව රේඩියෝ එලාමයක්",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TimePicker(state = timeState)

                Text("නාලිකාව තෝරන්න:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stations.take(8).forEach { station ->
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

                Text("දින තෝරන්න:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sinhalaDayLabels.forEachIndexed { idx, label ->
                        val active = (daysMask and (1 shl idx)) != 0
                        FilterChip(
                            selected = active,
                            onClick = {
                                daysMask = daysMask xor (1 shl idx)
                            },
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
                        "උදෑසන රේඩියෝ එලාමය"
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = neon.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("එලාමය සුරකින්න", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("අවලංගු කරන්න", color = TextSecondary)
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
    if (mask == 0) return "එක් වරක් පමණි"
    if (mask == 0b1111111) return "සෑම දිනකම"
    val days = sinhalaDayLabels.filterIndexed { index, _ -> (mask and (1 shl index)) != 0 }
    return days.joinToString(", ")
}
