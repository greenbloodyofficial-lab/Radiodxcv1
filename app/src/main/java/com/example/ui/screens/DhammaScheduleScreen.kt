package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhammaProgramSlot
import com.example.data.model.DhammaScheduleData
import com.example.data.model.PoyaDayInfo
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun DhammaScheduleScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onPlayStationById: (String) -> Unit,
    onSetProgramAlarm: (DhammaProgramSlot) -> Unit,
    onScheduleProgramRecord: (DhammaProgramSlot) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val nextPoyaPair = remember { findNextPoyaDay(DhammaScheduleData.poyaDays) }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 10.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dhamma_schedule_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Poya & Dhamma Schedule",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sri Lanka Poya Calendar & Daily Pirith / Bana Reminders",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Upcoming Poya Hero Card
        nextPoyaPair?.let { (nextPoya, daysLeft) ->
            item {
                val saffronGold = Color(0xFFFFD60A)
                LiquidGlassSurface(
                    isHighlighted = true,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = saffronGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, saffronGold),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Brightness3,
                                contentDescription = "Next Poya",
                                tint = saffronGold,
                                modifier = Modifier.padding(11.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (daysLeft) {
                                    0L -> "TODAY IS POYA DAY"
                                    1L -> "TOMORROW • NEXT POYA DAY"
                                    else -> "NEXT POYA IN $daysLeft DAYS"
                                },
                                color = saffronGold,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = nextPoya.name,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${nextPoya.displayDate} • ${nextPoya.description}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Daily Dhamma & Pirith Programs
        item {
            LiquidGlassSectionHeader(
                title = "Daily Pirith & Dhamma Programs",
                subtitle = "1-tap Play Live, Set Wake/Reminder Alarm, or Auto-Record"
            )
        }

        items(DhammaScheduleData.dailyDhammaPrograms, key = { it.id }) { slot ->
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = null,
                                tint = Color(0xFFFFD60A),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(slot.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${slot.stationName} • ${slot.durationMinutes} min",
                                    color = neon.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFD60A).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = slot.timeLabel,
                                color = Color(0xFFFFD60A),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(slot.description, color = TextSecondary, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onPlayStationById(slot.stationId) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = neon.primary, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Listen", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { onSetProgramAlarm(slot) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.secondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddAlarm, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alarm", color = TextPrimary, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { onScheduleProgramRecord(slot) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LiveRed.copy(alpha = 0.8f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.RadioButtonChecked, contentDescription = null, tint = LiveRed, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto-Rec", color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Full Poya Calendar List
        item {
            LiquidGlassSectionHeader(
                title = "Sri Lanka Full Moon Poya Calendar",
                subtitle = "2026 – 2027 Poya Observance Days"
            )
        }

        items(DhammaScheduleData.poyaDays, key = { it.dateIso }) { poya ->
            val isNext = nextPoyaPair?.first?.dateIso == poya.dateIso
            LiquidGlassSurface(isHighlighted = isNext) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (isNext) Color(0xFFFFD60A) else neon.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(poya.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(poya.description, color = TextSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = poya.displayDate,
                        color = if (isNext) Color(0xFFFFD60A) else TextMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun findNextPoyaDay(list: List<PoyaDayInfo>): Pair<PoyaDayInfo, Long>? {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayStr = sdf.format(Date())
    val todayMs = runCatching { sdf.parse(todayStr)?.time }.getOrNull() ?: return list.firstOrNull()?.let { it to 0L }

    for (item in list) {
        val itemMs = runCatching { sdf.parse(item.dateIso)?.time }.getOrNull() ?: continue
        if (itemMs >= todayMs) {
            val diffDays = TimeUnit.MILLISECONDS.toDays(itemMs - todayMs)
            return item to diffDays
        }
    }
    return list.lastOrNull()?.let { it to 0L }
}
