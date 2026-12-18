package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NeonThemePreset
import com.example.player.NetworkUsageHelper
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    uiState: RadioMainUiState,
    onSelectNeonTheme: (NeonThemePreset) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    onToggleCompactMode: (Boolean) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleAutoPauseNoisy: (Boolean) -> Unit,
    onResetDataUsage: () -> Unit,
    onToggleCarMode: (Boolean) -> Unit,
    onSyncDirectory: () -> Unit,
    onOpenAddCustomDialog: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTimers: () -> Unit,
    onOpenDhammaSchedule: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val prefs = uiState.preferences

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
            Column {
                Text(
                    text = "Settings & Neon Themes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Customize AMOLED Liquid Glass, Data Guard, and DXCRADIO studio info",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Brand Identity Card featuring BOTH DXCRADIO Logo & Main DXCFLIX STUDIO Logo
        item {
            LiquidGlassSurface(isHighlighted = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dxcradio_logo),
                        contentDescription = "DXCRADIO Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_dxcflix_main_logo),
                        contentDescription = "DXCFLIX Studio Main Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DXCRADIO",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Powered by DXCFLIX STUDIO",
                            color = neon.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Package: com.dxc.radio • Sri Lanka Sinhala & Buddhist",
                            color = TextSecondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Data Usage & Network Guard Card
        item {
            LiquidGlassSurface {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSectionHeader(
                        title = "Data Usage & Network Guard",
                        subtitle = "Save mobile data & protect active streams"
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.Wifi,
                        iconTint = neon.primary,
                        title = "Wi-Fi Only Streaming",
                        subtitle = "Block streaming on mobile cellular data",
                        checked = prefs.wifiOnlyStreaming,
                        onCheckedChange = onToggleWifiOnly,
                        tag = "settings_wifi_only_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.HeadsetOff,
                        iconTint = neon.secondary,
                        title = "Auto-Pause on Call / Unplug",
                        subtitle = "Pause playback if headphones unplug or a call arrives",
                        checked = prefs.autoPauseOnCallAndNoisy,
                        onCheckedChange = onToggleAutoPauseNoisy,
                        tag = "settings_noisy_pause_switch"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.DataUsage, contentDescription = null, tint = neon.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Streaming Data Counter", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "Session: ${NetworkUsageHelper.formatBytes(uiState.playback.sessionDataBytes)} • Total: ${NetworkUsageHelper.formatBytes(prefs.totalDataBytesUsed)}",
                                    color = neon.primary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onResetDataUsage,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.secondary.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Neon Theme Selector
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = neon.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AMOLED Neon Color Theme",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonThemePreset.entries.forEach { preset ->
                            val selected = prefs.neonTheme == preset
                            val primaryColor = Color(preset.primaryHex)
                            val secondaryColor = Color(preset.secondaryHex)

                            LiquidGlassSurface(
                                isHighlighted = selected,
                                shape = RoundedCornerShape(18.dp),
                                onClick = { onSelectNeonTheme(preset) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("theme_option_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(primaryColor, secondaryColor)
                                                )
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = Color.White.copy(alpha = 0.65f),
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.title,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = primaryColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Player & Display Toggles
        item {
            LiquidGlassSurface {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSectionHeader(title = "Playback & Display")

                    SettingsToggleRow(
                        icon = Icons.Default.GraphicEq,
                        iconTint = neon.primary,
                        title = "Live Spectrum Visualizer",
                        subtitle = "Show animated neon audio bars on players",
                        checked = prefs.visualizerEnabled,
                        onCheckedChange = onToggleVisualizer,
                        tag = "settings_visualizer_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.GridView,
                        iconTint = neon.secondary,
                        title = "Compact 4-Column Channel Grid",
                        subtitle = "Fit more Sinhala & Buddhist channels across on screen",
                        checked = prefs.compactGridMode,
                        onCheckedChange = onToggleCompactMode,
                        tag = "settings_compact_grid_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.Sync,
                        iconTint = neon.primary,
                        title = "Auto-Reconnect Stream",
                        subtitle = "Automatically retry when mobile network drops",
                        checked = prefs.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect,
                        tag = "settings_auto_reconnect_switch"
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.DirectionsCar,
                        iconTint = neon.secondary,
                        title = "Car Mode Controls",
                        subtitle = "Use oversized transport buttons in Full Player",
                        checked = prefs.carModeDefault,
                        onCheckedChange = onToggleCarMode,
                        tag = "car_mode_switch"
                    )
                }
            }
        }

        // Quick Tools & Channel Management
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(14.dp)) {
                    LiquidGlassSectionHeader(
                        title = "Channel Directory & Shortcuts",
                        subtitle = "Curated Sri Lankan Sinhala & Buddhist streams only"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSyncDirectory,
                            enabled = !uiState.isSyncingDirectory,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = neon.primary,
                                contentColor = Color.Black
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isSyncingDirectory) "Syncing..." else "Sync Channels",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenAddCustomDialog,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_add_custom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = neon.secondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add URL", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenEqualizer,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_open_eq_button")
                        ) {
                            Icon(Icons.Default.Equalizer, contentDescription = null, tint = neon.primary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Equalizer FX", color = TextPrimary, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenDhammaSchedule,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_open_poya_button")
                        ) {
                            Icon(Icons.Default.Brightness3, contentDescription = null, tint = Color(0xFFFFD60A), modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Poya Schedule", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenTimers,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, neon.secondary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_open_timers_button")
                        ) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Timers & Local Audio", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Storage Info
        item {
            LiquidGlassSurface {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = neon.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Recordings Folder", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(
                            text = "Downloads/Radio (${uiState.recordings.size} saved clips)",
                            color = TextSecondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = iconTint
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
