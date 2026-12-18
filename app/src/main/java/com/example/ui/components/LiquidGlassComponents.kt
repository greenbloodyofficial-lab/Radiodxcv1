package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.DockFrostBottom
import com.example.ui.theme.DockFrostTop
import com.example.ui.theme.GlassBaseHigh
import com.example.ui.theme.GlassBaseLow
import com.example.ui.theme.GlassBaseMedium
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.GlassRimSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalNeonPalette
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Spring physics press-bounce modifier for buttons, chips, icon controls, and nav pills.
 */
fun Modifier.bouncePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btnBounceScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * GPU-accelerated liquid depth & scale animation as LazyColumn items scroll through the viewport.
 */
fun Modifier.scrollItemFluidMotion(
    listState: LazyListState,
    itemIndex: Int
): Modifier = composed {
    val transformState by remember(listState, itemIndex) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }
                ?: return@derivedStateOf 1f to 1f
            val vpStart = layoutInfo.viewportStartOffset.toFloat()
            val vpEnd = layoutInfo.viewportEndOffset.toFloat()
            val vpHeight = (vpEnd - vpStart).coerceAtLeast(1f)
            val itemTop = itemInfo.offset.toFloat()
            val itemBottom = itemTop + itemInfo.size.toFloat()

            val bottomReveal = ((vpEnd - itemTop) / (vpHeight * 0.24f)).coerceIn(0f, 1f)
            val topReveal = ((itemBottom - vpStart) / (vpHeight * 0.16f)).coerceIn(0f, 1f)
            val visibility = minOf(bottomReveal, topReveal)
            val scale = 0.93f + 0.07f * visibility
            val alpha = 0.68f + 0.32f * visibility
            scale to alpha
        }
    }
    this.graphicsLayer {
        scaleX = transformState.first
        scaleY = transformState.first
        alpha = transformState.second
    }
}

/**
 * GPU-accelerated liquid depth & scale animation as LazyVerticalGrid items scroll through the viewport.
 */
fun Modifier.gridItemFluidMotion(
    gridState: LazyGridState,
    itemIndex: Int
): Modifier = composed {
    val transformState by remember(gridState, itemIndex) {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }
                ?: return@derivedStateOf 1f to 1f
            val vpStart = layoutInfo.viewportStartOffset.toFloat()
            val vpEnd = layoutInfo.viewportEndOffset.toFloat()
            val vpHeight = (vpEnd - vpStart).coerceAtLeast(1f)
            val itemTop = itemInfo.offset.y.toFloat()
            val itemBottom = itemTop + itemInfo.size.height.toFloat()

            val bottomReveal = ((vpEnd - itemTop) / (vpHeight * 0.22f)).coerceIn(0f, 1f)
            val topReveal = ((itemBottom - vpStart) / (vpHeight * 0.14f)).coerceIn(0f, 1f)
            val visibility = minOf(bottomReveal, topReveal)
            val scale = 0.91f + 0.09f * visibility
            val alpha = 0.64f + 0.36f * visibility
            scale to alpha
        }
    }
    this.graphicsLayer {
        scaleX = transformState.first
        scaleY = transformState.first
        alpha = transformState.second
    }
}

/**
 * iOS 27 Dark Frosted Liquid Glass container on AMOLED Black:
 * - Spring press-scale micro-interaction + specular brightness flare when clickable
 * - Smoked glass backing so scrolling cards never muddy UI text
 * - Specular top-left highlight sheen + refractive diagonal rim border
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    isHighlighted: Boolean = false,
    isFrostedDock: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val neon = LocalNeonPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.955f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glassPressScale"
    )

    val pressSheenBoost by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.15f else 0f,
        animationSpec = tween(140),
        label = "glassPressSheen"
    )

    val borderAlpha by animateColorAsState(
        targetValue = if (isHighlighted || (isPressed && onClick != null)) {
            neon.primary.copy(alpha = 0.92f)
        } else {
            GlassRimBright
        },
        animationSpec = tween(260),
        label = "glassBorderAnim"
    )

    val fillBrush = when {
        isFrostedDock -> Brush.verticalGradient(
            colors = listOf(DockFrostTop, DockFrostBottom)
        )
        isHighlighted -> Brush.linearGradient(
            colors = listOf(
                neon.primary.copy(alpha = 0.24f),
                GlassBaseHigh,
                neon.secondary.copy(alpha = 0.18f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
        else -> Brush.linearGradient(
            colors = listOf(GlassBaseMedium, GlassBaseLow, Color(0xD6080B13)),
            start = Offset.Zero,
            end = Offset(500f, 500f)
        )
    }

    val borderBrush = if (isHighlighted || isFrostedDock) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.56f),
                borderAlpha,
                neon.secondary.copy(alpha = 0.50f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                GlassRimBright,
                GlassRimSoft,
                neon.primary.copy(alpha = 0.26f)
            )
        )
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isFrostedDock) 0.11f else 0.085f) + pressSheenBoost),
                    Color.Transparent,
                    neon.primary.copy(alpha = if (isHighlighted) 0.07f else 0.03f)
                ),
                start = Offset.Zero,
                end = Offset(520f, 520f)
            ),
            shape = shape
        )
        .border(
            border = BorderStroke(
                width = if (isHighlighted || isFrostedDock) 1.35.dp else 1.05.dp,
                brush = borderBrush
            ),
            shape = shape
        )
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
            } else m
        }

    Box(modifier = baseModifier, content = content)
}

@Composable
fun AmoledLiquidBackground(
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val neon = LocalNeonPalette.current
    val infinite = rememberInfiniteTransition(label = "bgAura")
    val pulse by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .drawBehind {
                val intensity = if (isPlaying) 0.22f else 0.12f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            neon.primary.copy(alpha = intensity * pulse),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.20f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.20f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            neon.secondary.copy(alpha = (intensity * 0.8f) * pulse),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.26f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.88f, size.height * 0.26f)
                )
            },
        content = content
    )
}

private val stationAccentPalette = listOf(
    Color(0xFF00F5FF),
    Color(0xFFFFD60A),
    Color(0xFFBF5AF2),
    Color(0xFFFF2D55),
    Color(0xFF30D158),
    Color(0xFF0A84FF),
    Color(0xFFFF9F0A),
    Color(0xFF64D2FF)
)

@Composable
fun StationArtwork(
    station: StationEntity?,
    size: Dp,
    isPlaying: Boolean = false,
    rotateWhenPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val fallbackRes = when (station?.category) {
        StationCategory.BUDDHIST -> R.drawable.img_buddhist_cover
        else -> R.drawable.img_sinhala_fm_cover
    }

    val infinite = rememberInfiniteTransition(label = "discSpin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    val shape = if (rotateWhenPlaying) CircleShape else RoundedCornerShape(14.dp)
    val tintColor = if (station != null) {
        stationAccentPalette[abs(station.id.hashCode()) % stationAccentPalette.size]
    } else {
        neon.primary
    }

    val context = LocalContext.current
    val artUrl = station?.artworkUrl
    val painter = if (!artUrl.isNullOrBlank()) {
        rememberAsyncImagePainter(
            model = ImageRequest.Builder(context)
                .data(artUrl)
                .crossfade(true)
                .build()
        )
    } else {
        null
    }
    val hasLoadedRemoteImage = painter?.state is AsyncImagePainter.State.Success

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(AmoledBlack)
            .border(
                width = if (isPlaying) 1.8.dp else 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (isPlaying) neon.primary else tintColor.copy(alpha = 0.75f),
                        if (isPlaying) neon.secondary else GlassRimSoft
                    )
                ),
                shape = shape
            )
            .graphicsLayer {
                if (rotateWhenPlaying && isPlaying) {
                    rotationZ = angle
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = station?.nameSinhala ?: "DXCRADIO Artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (!hasLoadedRemoteImage && station != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.30f),
                                Color.Black.copy(alpha = 0.45f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                val initials = station.nameSinhala
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "FM" }

                if (size >= 38.dp) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = initials,
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = when {
                                size >= 70.dp -> 16.sp
                                size >= 46.dp -> 12.sp
                                else -> 10.sp
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = station?.nameSinhala,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun NeonAudioVisualizer(
    bars: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val infinite = rememberInfiniteTransition(label = "idleWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "idlePhase"
    )

    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(12)
        val spacing = size.width * 0.016f
        val barWidth = ((size.width - spacing * (count - 1)) / count).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (i in 0 until count) {
            val rawLevel = if (isPlaying) {
                bars.getOrElse(i) { 0.1f }.coerceIn(0.08f, 1.0f)
            } else {
                0.15f + 0.07f * sin(phase + i * 0.45f)
            }

            val barHeight = (size.height * rawLevel).coerceAtLeast(6f)
            val x = i * (barWidth + spacing)
            val y = centerY - barHeight / 2f
            val fraction = i.toFloat() / (count - 1).coerceAtLeast(1)

            val barColor = Color(
                red = neon.primary.red * (1f - fraction) + neon.secondary.red * fraction,
                green = neon.primary.green * (1f - fraction) + neon.secondary.green * fraction,
                blue = neon.primary.blue * (1f - fraction) + neon.secondary.blue * fraction,
                alpha = 1f
            )

            drawRoundRect(
                color = barColor.copy(alpha = if (isPlaying) 0.28f else 0.12f),
                topLeft = Offset(x - 2f, y - 3f),
                size = Size(barWidth + 4f, barHeight + 6f),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(barColor, barColor.copy(alpha = 0.65f))
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }
    }
}

@Composable
fun LiveBadgePill(
    isLive: Boolean,
    isBuffering: Boolean,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    val infinite = rememberInfiniteTransition(label = "liveDot")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val label = when {
        isRecording -> "REC LIVE"
        isBuffering -> "CONNECTING"
        isLive -> "ON AIR"
        else -> "READY"
    }

    val dotColor = when {
        isRecording || isLive -> LiveRed
        isBuffering -> neon.secondary
        else -> neon.primary
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (isLive || isRecording) alpha else 1f))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = TextPrimary,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LiquidGlassSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    color = TextPrimary.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun PulsingHaloRing(
    audioEnergy: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonPalette.current
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val energy = if (isPlaying) audioEnergy.coerceIn(0.1f, 1f) else 0.15f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    neon.primary.copy(alpha = 0.25f * energy),
                    neon.secondary.copy(alpha = 0.12f * energy),
                    Color.Transparent
                )
            ),
            radius = radius * (0.85f + 0.15f * energy)
        )
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    neon.primary.copy(alpha = 0.75f),
                    neon.secondary.copy(alpha = 0.55f),
                    neon.primary.copy(alpha = 0.75f)
                )
            ),
            radius = radius * 0.76f,
            style = Stroke(width = (2.dp.toPx()) + 3.dp.toPx() * energy)
        )
    }
}
