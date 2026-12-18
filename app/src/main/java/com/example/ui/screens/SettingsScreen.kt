package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NeonThemePreset
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    uiState: RadioMainUiState,
    onSelectNeonTheme: (NeonThemePreset) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    onToggleCarMode: (Boolean) -> Unit,
    onSyncDirectory: () -> Unit,
    onOpenAddCustomDialog: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val prefs = uiState.preferences

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "සැකසුම් සහ Neon Themes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AMOLED Black සහ Liquid Glass පෙනුම ඔබේ රුචිකත්වය අනුව වෙනස් කරන්න",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Neon Theme Selector
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = neon.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Neon වර්ණ තේමාව (AMOLED Neon)",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            .size(36.dp)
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
                                            text = preset.sinhalaTitle,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = preset.sinhalaSubtitle,
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "තෝරා ඇත",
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

        // Player Behavior Toggles
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    LiquidGlassSectionHeader(title = "ප්ලේයර් පහසුකම්")
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "සජීවී ශබ්ද තරංග (Visualizer)",
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "ප්ලේයරය මත Neon තරංග පෙන්වන්න",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = prefs.visualizerEnabled,
                            onCheckedChange = onToggleVisualizer,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = neon.primary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = neon.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "රිය පැදවීමේ ප්‍රකාරය (Car Mode)",
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "පූර්ණ ප්ලේයරයේ විශාල බොත්තම් පෙන්වන්න",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = prefs.carModeDefault,
                            onCheckedChange = onToggleCarMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = neon.secondary
                            ),
                            modifier = Modifier.testTag("car_mode_switch")
                        )
                    }
                }
            }
        }

        // Stations & Custom Stream Management
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    LiquidGlassSectionHeader(
                        title = "නාලිකා කළමනාකරණය",
                        subtitle = "සිංහල සහ බෞද්ධ නාලිකා පමණක් පෙරා යාවත්කාලීන කරයි"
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
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("නාලිකා Sync", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("නව URL", color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // App Info
        item {
            LiquidGlassSurface {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Radio,
                        contentDescription = null,
                        tint = neon.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "හෙළවේව් FM (HelaWave)",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "ශ්‍රී ලංකා සිංහල සහ බෞද්ධ ගුවන්විදුලි • iOS 26 Liquid Glass AMOLED සංස්කරණය",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
