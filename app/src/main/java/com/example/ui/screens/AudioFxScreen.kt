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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EqualizerPreset
import com.example.data.model.PlaybackStatus
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NeonAudioVisualizer
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val eqBandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
private val eqBandSinhala = listOf("ගැඹුරු බේස්", "පහළ මධ්‍යම", "කටහඬ", "පැහැදිලි බව", "උච්ච ස්වර")

@Composable
fun AudioFxScreen(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onUpdateBand: (Int, Int) -> Unit,
    onUpdateBassBoost: (Int) -> Unit,
    onUpdateLoudness: (Int) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val prefs = uiState.preferences
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING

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
                    text = "ශබ්ද පාලනය (Audio FX)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ධර්ම දේශනා හෝ සංගීතයට ගැළපෙන පරිදි ශබ්දය සකසන්න",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Live Spectrum Monitor Card
        item {
            LiquidGlassSurface(isHighlighted = isPlaying) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "සජීවී ශබ්ද තරංග (Visualizer)",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                        Switch(
                            checked = prefs.visualizerEnabled,
                            onCheckedChange = onToggleVisualizer,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = neon.primary
                            ),
                            modifier = Modifier.testTag("visualizer_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    NeonAudioVisualizer(
                        bars = spectrumBars,
                        isPlaying = isPlaying && prefs.visualizerEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )
                }
            }
        }

        // Master Equalizer Card
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "ඊක්වලයිසර් (5-Band EQ)",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (prefs.eqEnabled) "සක්‍රීයයි • ${prefs.eqPreset.sinhalaName}" else "අක්‍රීයයි",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Switch(
                            checked = prefs.eqEnabled,
                            onCheckedChange = onToggleEqEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = neon.primary
                            ),
                            modifier = Modifier.testTag("eq_master_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                            val selected = prefs.eqPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                enabled = prefs.eqEnabled,
                                label = {
                                    Text(
                                        text = preset.sinhalaName,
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
                                    enabled = prefs.eqEnabled,
                                    selected = selected,
                                    borderColor = GlassRimSoft,
                                    selectedBorderColor = neon.primary
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 5 Frequency Band Sliders
                    eqBandLabels.forEachIndexed { index, freq ->
                        val dbVal = prefs.eqBandsDb.getOrElse(index) { 0 }
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$freq • ${eqBandSinhala[index]}",
                                    color = if (prefs.eqEnabled) TextPrimary else TextMuted,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${if (dbVal > 0) "+" else ""}$dbVal dB",
                                    color = if (prefs.eqEnabled) neon.primary else TextMuted,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = dbVal.toFloat(),
                                onValueChange = { onUpdateBand(index, it.roundToInt()) },
                                valueRange = -12f..12f,
                                enabled = prefs.eqEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = neon.primary,
                                    activeTrackColor = neon.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag("eq_band_slider_$index")
                            )
                        }
                    }
                }
            }
        }

        // Bass Boost & Loudness Card
        item {
            LiquidGlassSurface {
                Column(modifier = Modifier.padding(16.dp)) {
                    LiquidGlassSectionHeader(
                        title = "බේස් සහ ශබ්ද තීව්‍රතාව (Bass & Loudness)"
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Speaker,
                                contentDescription = null,
                                tint = neon.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ගැඹුරු බේස් (Bass Boost)",
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = "${(prefs.bassBoostStrength / 10)}%",
                            color = neon.secondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = prefs.bassBoostStrength.toFloat(),
                        onValueChange = { onUpdateBassBoost(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = neon.secondary,
                            activeTrackColor = neon.secondary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("bass_boost_slider")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SurroundSound,
                                contentDescription = null,
                                tint = neon.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ශබ්ද වර්ධකය (Loudness Boost)",
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = "+${prefs.loudnessGainMb / 100} dB",
                            color = neon.primary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = prefs.loudnessGainMb.toFloat(),
                        onValueChange = { onUpdateLoudness(it.roundToInt()) },
                        valueRange = 0f..1200f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = neon.primary,
                            activeTrackColor = neon.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("loudness_slider")
                    )
                }
            }
        }
    }
}
