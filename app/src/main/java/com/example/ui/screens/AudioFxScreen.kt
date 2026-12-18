package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.model.EqualizerPreset
import com.example.data.model.PlaybackStatus
import com.example.ui.RadioMainUiState
import com.example.ui.components.LiquidGlassSectionHeader
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.NeonAudioVisualizer
import com.example.ui.components.bouncePressScale
import com.example.ui.components.scrollItemFluidMotion
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val eqBandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
private val eqBandNames = listOf("Sub Bass", "Low Mid", "Vocal Clarity", "Presence", "Brilliance")

@Composable
fun AudioFxScreen(
    uiState: RadioMainUiState,
    spectrumBars: List<Float>,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onResetFlat: () -> Unit,
    onUpdateBand: (Int, Int) -> Unit,
    onUpdateBassBoost: (Int) -> Unit,
    onUpdateVirtualizer: (Int) -> Unit,
    onUpdateLoudness: (Int) -> Unit,
    onUpdateVolume: (Float) -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val prefs = uiState.preferences
    val isPlaying = uiState.playback.status == PlaybackStatus.PLAYING
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollItemFluidMotion(listState, 0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio FX & Equalizer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tune 5-band EQ, Bass, Virtualizer & Master Gain",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                val resetIx = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onResetFlat,
                    interactionSource = resetIx,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, neon.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .bouncePressScale(resetIx, pressedScale = 0.92f)
                        .testTag("reset_eq_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = neon.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Live Visualizer & Master Volume Card
        item {
            LiquidGlassSurface(
                isHighlighted = isPlaying,
                modifier = Modifier.scrollItemFluidMotion(listState, 1)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = neon.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Live Spectrum Analyzer", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Switch(
                            checked = prefs.visualizerEnabled,
                            onCheckedChange = onToggleVisualizer,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neon.primary),
                            modifier = Modifier.testTag("visualizer_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    NeonAudioVisualizer(
                        bars = spectrumBars,
                        isPlaying = isPlaying && prefs.visualizerEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = neon.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Player Master Volume", color = TextPrimary, fontSize = 13.sp)
                        }
                        Text(
                            text = "${(prefs.playerVolume * 100).roundToInt()}%",
                            color = neon.primary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = prefs.playerVolume,
                        onValueChange = onUpdateVolume,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = neon.primary,
                            activeTrackColor = neon.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("master_volume_slider")
                    )
                }
            }
        }

        // 5-Band Equalizer Card
        item {
            LiquidGlassSurface(modifier = Modifier.scrollItemFluidMotion(listState, 2)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Equalizer, contentDescription = null, tint = neon.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("5-Band Equalizer", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    text = if (prefs.eqEnabled) "Active • ${prefs.eqPreset.displayName}" else "Bypassed",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = prefs.eqEnabled,
                            onCheckedChange = onToggleEqEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = neon.primary),
                            modifier = Modifier.testTag("eq_master_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                            val selected = prefs.eqPreset == preset
                            val chipIx = remember { MutableInteractionSource() }
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                enabled = prefs.eqEnabled,
                                interactionSource = chipIx,
                                label = {
                                    Text(
                                        text = preset.displayName,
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
                                modifier = Modifier
                                    .bouncePressScale(chipIx, pressedScale = 0.92f)
                                    .testTag("eq_preset_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    eqBandLabels.forEachIndexed { index, freq ->
                        val dbVal = prefs.eqBandsDb.getOrElse(index) { 0 }
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$freq • ${eqBandNames[index]}",
                                    color = if (prefs.eqEnabled) TextPrimary else TextMuted,
                                    fontSize = 12.sp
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

        // Bass Boost, Virtualizer & Loudness Card
        item {
            LiquidGlassSurface(modifier = Modifier.scrollItemFluidMotion(listState, 3)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    LiquidGlassSectionHeader(title = "Bass, Surround & Loudness")
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speaker, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Deep Bass Boost", color = TextPrimary, fontSize = 13.sp)
                        }
                        Text(
                            text = "${prefs.bassBoostStrength / 10}%",
                            color = neon.secondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SpatialAudioOff, contentDescription = null, tint = neon.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("3D Stereo Virtualizer", color = TextPrimary, fontSize = 13.sp)
                        }
                        Text(
                            text = "${prefs.virtualizerStrength / 10}%",
                            color = neon.primary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = prefs.virtualizerStrength.toFloat(),
                        onValueChange = { onUpdateVirtualizer(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = neon.primary,
                            activeTrackColor = neon.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("virtualizer_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SurroundSound, contentDescription = null, tint = neon.secondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Loudness Enhancer", color = TextPrimary, fontSize = 13.sp)
                        }
                        Text(
                            text = "+${prefs.loudnessGainMb / 100} dB",
                            color = neon.secondary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = prefs.loudnessGainMb.toFloat(),
                        onValueChange = { onUpdateLoudness(it.roundToInt()) },
                        valueRange = 0f..1200f,
                        enabled = prefs.eqEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = neon.secondary,
                            activeTrackColor = neon.secondary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("loudness_slider")
                    )
                }
            }
        }
    }
}
