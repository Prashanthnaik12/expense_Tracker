package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.BevelTopHighlight
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBright
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Chamfered corner shape retained for callers that explicitly pass it.
 */
class ChamferedTechShape(val chamferSize: Dp = 14.dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val c = with(density) { chamferSize.toPx() }.coerceAtMost(minOf(size.width, size.height) * 0.35f)
        val path = Path().apply {
            moveTo(c, 0f)
            lineTo(size.width - c, 0f)
            lineTo(size.width, c)
            lineTo(size.width, size.height - c)
            lineTo(size.width - c, size.height)
            lineTo(c, size.height)
            lineTo(0f, size.height - c)
            lineTo(0f, c)
            close()
        }
        return Outline.Generic(path)
    }
}

private data class HoloParticle(
    val xFrac: Float,
    val ySeed: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val phase: Float,
    val color: Color,
    val baseAlpha: Float
)

private val AmbientParticles: List<HoloParticle> = listOf(
    HoloParticle(0.10f, 0.12f, 2.2f, 1.0f, 0.025f, 0.2f, Color(0xFF67E8F9), 0.55f),
    HoloParticle(0.24f, 0.68f, 1.6f, 0.7f, 0.018f, 1.1f, Color(0xFFA78BFA), 0.48f),
    HoloParticle(0.36f, 0.34f, 1.4f, 0.85f, 0.020f, 2.3f, Color(0xFFFFFFFF), 0.42f),
    HoloParticle(0.48f, 0.82f, 2.4f, 1.15f, 0.022f, 0.7f, Color(0xFFF0ABFC), 0.44f),
    HoloParticle(0.62f, 0.22f, 1.8f, 0.90f, 0.018f, 3.0f, Color(0xFF67E8F9), 0.50f),
    HoloParticle(0.74f, 0.54f, 2.0f, 0.75f, 0.024f, 1.9f, Color(0xFFFCD34D), 0.38f),
    HoloParticle(0.86f, 0.16f, 1.5f, 1.05f, 0.016f, 4.1f, Color(0xFFFFFFFF), 0.52f),
    HoloParticle(0.92f, 0.74f, 2.3f, 0.80f, 0.022f, 2.8f, Color(0xFFA78BFA), 0.46f),
    HoloParticle(0.16f, 0.44f, 1.3f, 0.65f, 0.015f, 3.5f, Color(0xFFF0ABFC), 0.36f),
    HoloParticle(0.42f, 0.58f, 1.7f, 0.95f, 0.020f, 5.0f, Color(0xFF67E8F9), 0.40f),
    HoloParticle(0.56f, 0.10f, 1.5f, 0.78f, 0.017f, 0.9f, Color(0xFFA78BFA), 0.42f),
    HoloParticle(0.70f, 0.90f, 2.1f, 1.10f, 0.021f, 2.2f, Color(0xFF67E8F9), 0.46f),
    HoloParticle(0.82f, 0.40f, 1.4f, 0.72f, 0.014f, 4.6f, Color(0xFFF0ABFC), 0.40f),
    HoloParticle(0.30f, 0.92f, 1.9f, 0.88f, 0.019f, 1.5f, Color(0xFFFCD34D), 0.32f),
    HoloParticle(0.06f, 0.84f, 1.6f, 0.82f, 0.018f, 3.9f, Color(0xFF67E8F9), 0.44f),
    HoloParticle(0.66f, 0.66f, 1.3f, 0.68f, 0.016f, 5.5f, Color(0xFFFFFFFF), 0.38f)
)

/**
 * Full 3D dark-navy holographic studio environment:
 * - Layered deep navy void gradient
 * - Subtle perspective horizon/floor depth grid receding into Z-space
 * - Animated volumetric cyan, electric violet & soft magenta light beams
 * - Soft glowing ambient orbs drifting smoothly in depth (GPU-only transforms)
 * - Floating holographic bokeh particles rising gently on two parallax planes
 * - Crisp crystal viewport rim reflection
 */
@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "holo_env")
    val ambientPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "env_phase"
    )
    val beamBreath by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_breath"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Layer 1: Cached deep 3D dark navy gradient + subtle perspective depth grid + glowing orbs + edge rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val baseBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF040814),
                            Color(0xFF070F26),
                            Color(0xFF060B1D),
                            Color(0xFF02050D)
                        )
                    )

                    val cyanCenter = Offset(x = w * 0.88f, y = h * 0.16f)
                    val cyanRadius = w * 0.80f
                    val cyanBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.34f),
                            Color(0xFF0284C7).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = cyanCenter,
                        radius = cyanRadius
                    )

                    val violetCenter = Offset(x = w * 0.08f, y = h * 0.26f)
                    val violetRadius = w * 0.78f
                    val violetBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8B5CF6).copy(alpha = 0.36f),
                            Color(0xFF4C1D95).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = violetCenter,
                        radius = violetRadius
                    )

                    val amberCenter = Offset(x = w * 0.76f, y = h * 0.06f)
                    val amberRadius = w * 0.44f
                    val amberBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFBBF24).copy(alpha = 0.24f),
                            Color(0xFFEA580C).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = amberCenter,
                        radius = amberRadius
                    )

                    val magentaCenter = Offset(x = w * 0.12f, y = h * 0.72f)
                    val magentaRadius = w * 0.76f
                    val magentaBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE879F9).copy(alpha = 0.32f),
                            Color(0xFF86198F).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = magentaCenter,
                        radius = magentaRadius
                    )

                    val bottomCyanCenter = Offset(x = w * 0.86f, y = h * 0.86f)
                    val bottomCyanRadius = w * 0.68f
                    val bottomCyanBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF67E8F9).copy(alpha = 0.30f),
                            Color(0xFF4F46E5).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = bottomCyanCenter,
                        radius = bottomCyanRadius
                    )

                    // Subtle volumetric diagonal light beams
                    val beamCyan = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF22D3EE).copy(alpha = 0.11f),
                            Color(0xFF67E8F9).copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.95f, h * 0.05f),
                        end = Offset(w * 0.12f, h * 0.62f)
                    )
                    val beamViolet = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFA78BFA).copy(alpha = 0.10f),
                            Color(0xFFF0ABFC).copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.02f, h * 0.18f),
                        end = Offset(w * 0.88f, h * 0.78f)
                    )
                    val cyanBeamPath = Path().apply {
                        moveTo(w * 0.62f, 0f)
                        lineTo(w * 1.05f, 0f)
                        lineTo(w * 0.42f, h * 0.72f)
                        lineTo(w * 0.06f, h * 0.72f)
                        close()
                    }
                    val violetBeamPath = Path().apply {
                        moveTo(0f, h * 0.12f)
                        lineTo(w * 0.28f, h * 0.12f)
                        lineTo(w * 1.0f, h * 0.88f)
                        lineTo(w * 0.64f, h * 0.88f)
                        close()
                    }

                    // Perspective 3D vanishing floor grid for genuine spatial depth
                    val horizonY = h * 0.56f
                    val vanishX = w * 0.50f
                    val gridCyan = Color(0xFF67E8F9)
                    val edgeRimStroke = Stroke(width = 2.0.dp.toPx())
                    val edgeRimBrush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xAAFFFFFF),
                            Color(0x88F0ABFC),
                            Color(0x8867E8F9),
                            Color(0x88A78BFA),
                            Color(0x78FCD34D)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )

                    onDrawBehind {
                        drawRect(brush = baseBrush)
                        drawCircle(brush = cyanBrush, radius = cyanRadius, center = cyanCenter)
                        drawCircle(brush = violetBrush, radius = violetRadius, center = violetCenter)
                        drawCircle(brush = amberBrush, radius = amberRadius, center = amberCenter)
                        drawCircle(brush = magentaBrush, radius = magentaRadius, center = magentaCenter)
                        drawCircle(brush = bottomCyanBrush, radius = bottomCyanRadius, center = bottomCyanCenter)

                        // Volumetric diagonal light beams
                        drawPath(path = cyanBeamPath, brush = beamCyan)
                        drawPath(path = violetBeamPath, brush = beamViolet)

                        // Perspective floor grid lines receding smoothly into distance
                        for (i in -4..4) {
                            val bottomX = vanishX + i * (w * 0.28f)
                            drawLine(
                                color = gridCyan.copy(alpha = 0.055f),
                                start = Offset(vanishX, horizonY),
                                end = Offset(bottomX, h),
                                strokeWidth = 1f
                            )
                        }
                        var t = 0.14f
                        while (t <= 1.0f) {
                            val y = horizonY + (h - horizonY) * (t * t)
                            drawLine(
                                color = gridCyan.copy(alpha = 0.025f + t * 0.04f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1f
                            )
                            t += 0.16f
                        }

                        // Subtle crystal frame rim around viewport
                        drawRoundRect(
                            brush = edgeRimBrush,
                            topLeft = Offset(1f, 1f),
                            size = Size((w - 2f).coerceAtLeast(1f), (h - 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = edgeRimStroke
                        )
                    }
                }
        )

        // Layer 2: Soft breathing holographic orb pulse (pure GPU alpha/scale transform)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = beamBreath
                    scaleY = beamBreath
                    alpha = 0.65f
                }
                .drawWithCache {
                    val center1 = Offset(size.width * 0.50f, size.height * 0.42f)
                    val radius1 = size.width * 0.55f
                    val orbBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.12f),
                            Color(0xFFA78BFA).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center1,
                        radius = radius1
                    )
                    onDrawBehind {
                        drawCircle(brush = orbBrush, radius = radius1, center = center1)
                    }
                }
        )

        // Layer 3: Calm floating holographic dust particles (2 depth planes, single Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tau = (2.0 * PI).toFloat()
            AmbientParticles.forEach { p ->
                val progress = (p.ySeed - ambientPhase * p.speed + 2f) % 1f
                val drift = sin(ambientPhase * tau * p.speed + p.phase) * p.driftAmp
                val px = ((p.xFrac + drift).coerceIn(0.02f, 0.98f)) * w
                val py = progress * h
                val edgeFade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                val r = p.radiusDp.dp.toPx()
                drawCircle(
                    color = p.color.copy(alpha = p.baseAlpha * edgeFade * 0.42f),
                    radius = r * 2.5f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = p.color.copy(alpha = p.baseAlpha * edgeFade),
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }

        // Layer 4: Foreground UI content
        content()
    }
}

/**
 * Reusable smooth 3D perspective tilt modifier responding to hover (mouse/tablet) and touch press/drag.
 */
@Composable
fun Modifier.tilt3DOnPointer(
    maxTiltDegrees: Float = 6.5f,
    pressScale: Float = 0.982f,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "tilt_rotX"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "tilt_rotY"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "tilt_scale"
    )

    return this
        .onSizeChanged { size = it }
        .pointerInput(maxTiltDegrees) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: continue
                    val w = size.width.coerceAtLeast(1).toFloat()
                    val h = size.height.coerceAtLeast(1).toFloat()
                    val nx = ((change.position.x / w) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                    val ny = ((change.position.y / h) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f

                    when (event.type) {
                        PointerEventType.Enter,
                        PointerEventType.Move -> {
                            targetRotY = nx * maxTiltDegrees
                            targetRotX = -ny * maxTiltDegrees
                        }
                        PointerEventType.Press -> {
                            isPressed = true
                            targetRotY = nx * maxTiltDegrees
                            targetRotX = -ny * maxTiltDegrees
                        }
                        PointerEventType.Release,
                        PointerEventType.Exit -> {
                            isPressed = false
                            targetRotX = 0f
                            targetRotY = 0f
                        }
                    }
                }
            }
        }
        .then(
            if (rotX != 0f || rotY != 0f || scale != 1f) {
                Modifier.graphicsLayer {
                    rotationX = rotX
                    rotationY = rotY
                    scaleX = scale
                    scaleY = scale
                    cameraDistance = 11f * density.density
                }
            } else {
                Modifier
            }
        )
}

/**
 * Multi-layer 3D holographic crystal glass card:
 * - Offset extruded rear acrylic thickness lip (bottom-right) drawn cleanly without muddy HWUI shadows
 * - Translucent frosted transparent glass face revealing the animated 3D navy environment underneath
 * - Diagonal specular studio gloss sheen + corner optical glints
 * - Secondary inner refraction bevel + glowing neon cyan/violet/magenta/amber outer rim
 * - Smooth 3D perspective tilt on hover/touch + physical press-down depth
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 10.dp,
    accentGlow: Color = AuroraCyan,
    glowIntensity: Float = 0.16f,
    containerColor: Color = ObsidianGlass,
    elevatedColor: Color = ObsidianGlassBright,
    enableTilt: Boolean = true,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedOffsetY by animateDpAsState(
        targetValue = if (isPressed && onClick != null) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessHigh),
        label = "card_press_y"
    )

    val effectiveShape = if (shape is ChamferedTechShape) RoundedCornerShape(22.dp) else shape

    val topBorder = borderColor ?: BevelTopHighlight
    val sideBorder = borderColor?.copy(alpha = 0.58f) ?: BevelBorderMint
    val bottomBorder = borderColor?.copy(alpha = 0.34f) ?: AuroraViolet.copy(alpha = 0.58f)

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = accentGlow.copy(alpha = 0.32f)),
            role = Role.Button,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .tilt3DOnPointer(maxTiltDegrees = 5.5f, pressScale = if (onClick != null) 0.98f else 0.994f, enabled = enableTilt)
            // Draw extruded rear 3D acrylic thickness rim + soft neon edge halo behind the card (no HWUI shadow mud!)
            .drawWithCache {
                val r = 22.dp.toPx()
                val lipX = 1.8.dp.toPx()
                val lipY = 3.6.dp.toPx()
                val haloStroke = Stroke(width = 7.dp.toPx())
                val lipStroke = Stroke(width = 1.6.dp.toPx())
                val haloBrush = Brush.linearGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = (glowIntensity * 1.15f).coerceAtMost(0.24f)),
                        AuroraViolet.copy(alpha = (glowIntensity * 0.95f).coerceAtMost(0.20f)),
                        AuroraCoral.copy(alpha = (glowIntensity * 0.85f).coerceAtMost(0.18f))
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                val rearLipBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        AuroraCyan.copy(alpha = 0.38f),
                        AuroraViolet.copy(alpha = 0.48f),
                        AuroraCoral.copy(alpha = 0.42f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                onDrawBehind {
                    drawRoundRect(
                        brush = haloBrush,
                        topLeft = Offset(0f, lipY * 0.5f),
                        size = size,
                        cornerRadius = CornerRadius(r, r),
                        style = haloStroke
                    )
                    // Physical 3D extruded glass thickness wall along bottom-right edge
                    drawRoundRect(
                        brush = rearLipBrush,
                        topLeft = Offset(lipX, lipY),
                        size = size,
                        cornerRadius = CornerRadius(r, r),
                        style = lipStroke
                    )
                }
            }
            .offset(y = animatedOffsetY)
            .clip(effectiveShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x22FFFFFF),
                        Color(0x0EE0F2FE),
                        Color(0x08A78BFA),
                        Color(0x14FFFFFF)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 920f)
                )
            )
            .drawWithCache {
                val cornerPx = 22.dp.toPx()
                val specularGlare = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color(0xFFBAE6FD).copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.58f, size.height * 0.42f)
                )
                val innerTopRim = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.80f),
                        AuroraCyan.copy(alpha = 0.65f),
                        AuroraCoral.copy(alpha = 0.48f),
                        Color.Transparent
                    )
                )
                val innerStroke = Stroke(width = 1.05.dp.toPx())
                val insetBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color(0xFF67E8F9).copy(alpha = 0.28f),
                        Color(0xFFA78BFA).copy(alpha = 0.28f),
                        Color(0xFFF0ABFC).copy(alpha = 0.24f),
                        Color(0xFFFCD34D).copy(alpha = 0.20f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                val insetOffset = 2.8.dp.toPx()
                val insetSize = Size(
                    (size.width - insetOffset * 2f).coerceAtLeast(1f),
                    (size.height - insetOffset * 2f).coerceAtLeast(1f)
                )
                val insetCorner = CornerRadius((cornerPx - 2.8f).coerceAtLeast(4f))

                // Optical specular corner glint dots
                val glintBrushTL = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(cornerPx * 0.55f, cornerPx * 0.55f),
                    radius = 22.dp.toPx()
                )
                val glintBrushBR = Brush.radialGradient(
                    colors = listOf(AuroraCyan.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width - cornerPx * 0.55f, size.height - cornerPx * 0.55f),
                    radius = 20.dp.toPx()
                )

                onDrawWithContent {
                    drawContent()
                    drawRect(brush = specularGlare)
                    drawRect(brush = glintBrushTL)
                    drawRect(brush = glintBrushBR)
                    drawRoundRect(
                        brush = insetBrush,
                        topLeft = Offset(insetOffset, insetOffset),
                        size = insetSize,
                        cornerRadius = insetCorner,
                        style = innerStroke
                    )
                    drawLine(
                        brush = innerTopRim,
                        start = Offset(cornerPx * 0.7f, 1.3f),
                        end = Offset((size.width - cornerPx * 0.7f).coerceAtLeast(cornerPx), 1.3f),
                        strokeWidth = 2.6f
                    )
                }
            }
            .border(
                border = BorderStroke(
                    width = 1.35.dp,
                    brush = if (borderColor != null) {
                        Brush.linearGradient(
                            colors = listOf(topBorder, sideBorder, bottomBorder),
                            start = Offset(0f, 0f),
                            end = Offset(500f, 600f)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.94f),
                                AuroraCyan.copy(alpha = 0.80f),
                                AuroraViolet.copy(alpha = 0.76f),
                                AuroraCoral.copy(alpha = 0.70f),
                                AuroraGold.copy(alpha = 0.55f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(620f, 760f)
                        )
                    }
                ),
                shape = effectiveShape
            )
            .then(clickableMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Raised 3D extruded glass pill button with translucent neon base lip and physical press-down travel.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    faceStartColor: Color = Color(0x8CA78BFA),
    faceEndColor: Color = Color(0x8C22D3EE),
    depthColor: Color = Color(0x664C1D95),
    contentColor: Color = Color.White,
    depthHeight: Dp = 3.5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffsetY by animateDpAsState(
        targetValue = if (isPressed || !enabled) depthHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessHigh),
        label = "btn_press_y"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "btn_scale"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                brush = if (enabled) {
                    Brush.horizontalGradient(
                        listOf(
                            depthColor,
                            AuroraCyan.copy(alpha = 0.36f),
                            depthColor
                        )
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color(0x0EFFFFFF), Color(0x0EFFFFFF)))
                }
            )
            .border(
                width = 0.8.dp,
                color = if (enabled) AuroraCyan.copy(alpha = 0.45f) else Color(0x22FFFFFF),
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 44.5.dp)
                .clip(shape)
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(
                            listOf(faceStartColor, AuroraCoral.copy(alpha = 0.48f), faceEndColor)
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x0AFFFFFF)))
                    }
                )
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                            endY = size.height * 0.52f
                        )
                    )
                }
                .border(
                    width = 1.3.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (enabled) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.28f),
                            if (enabled) AuroraCyan.copy(alpha = 0.90f) else Color.Transparent,
                            if (enabled) AuroraCoral.copy(alpha = 0.80f) else Color.Transparent
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
            ) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                    content()
                }
            }
        }
    }
}

/**
 * Raised transparent acrylic outlined pill button with extruded thin glass rim & 3D press-down motion.
 */
@Composable
fun Tactile3DOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    accentColor: Color = AuroraCyan,
    depthHeight: Dp = 2.5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffsetY by animateDpAsState(
        targetValue = if (isPressed || !enabled) depthHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessHigh),
        label = "obtn_press_y"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "obtn_scale"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.22f),
                        AuroraViolet.copy(alpha = 0.22f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 45.5.dp)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x20FFFFFF), Color(0x0BFFFFFF))
                    )
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            accentColor.copy(alpha = 0.78f),
                            AuroraViolet.copy(alpha = 0.68f)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.30f)),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) Color.White else Color.White.copy(alpha = 0.45f)
            ) {
                ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                    content()
                }
            }
        }
    }
}

/**
 * Floating 3D holographic circular orb "+" FAB with an orbiting tilted neon prism ring,
 * breathing radial halo, spherical dome specular crescent, and spring press-down feel.
 */
@Composable
fun Tactile3DFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "fab_scale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessHigh),
        label = "fab_press_y"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "fab_holo")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fab_halo_scale"
    )
    val ringSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fab_ring_spin"
    )

    Box(
        modifier = modifier
            .size(72.dp)
            .offset(y = pressOffsetY)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        // Soft breathing outer prism halo
        Box(
            modifier = Modifier
                .size(70.dp)
                .graphicsLayer {
                    scaleX = glowPulse
                    scaleY = glowPulse
                }
                .drawWithCache {
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF67E8F9).copy(alpha = 0.58f),
                            Color(0xFFA78BFA).copy(alpha = 0.34f),
                            Color(0xFFF0ABFC).copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush, radius = size.minDimension * 0.65f)
                    }
                }
        )

        // Orbiting 3D tilted holographic ellipse ring
        Canvas(modifier = Modifier.size(72.dp)) {
            val w = size.width
            val h = size.height
            rotate(degrees = -22f + ringSpin * 0.0f) {
                drawOval(
                    brush = Brush.sweepGradient(
                        listOf(
                            AuroraCyan.copy(alpha = 0.90f),
                            Color.White.copy(alpha = 0.95f),
                            AuroraCoral.copy(alpha = 0.80f),
                            AuroraViolet.copy(alpha = 0.35f),
                            AuroraCyan.copy(alpha = 0.90f)
                        )
                    ),
                    topLeft = Offset(w * 0.03f, h * 0.30f),
                    size = Size(w * 0.94f, h * 0.40f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            val angleRad = (ringSpin * PI / 180.0)
            val rx = w * 0.47f
            val ry = h * 0.20f
            val localX = (cos(angleRad) * rx).toFloat()
            val localY = (sin(angleRad) * ry).toFloat()
            val tiltRad = (-22.0 * PI / 180.0)
            val px = w * 0.5f + (localX * cos(tiltRad) - localY * sin(tiltRad)).toFloat()
            val py = h * 0.5f + (localX * sin(tiltRad) + localY * cos(tiltRad)).toFloat()
            drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(px, py))
            drawCircle(color = AuroraCyan.copy(alpha = 0.55f), radius = 6.dp.toPx(), center = Offset(px, py))
        }

        // Translucent glowing 3D crystal dome orb
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x9AE0F7FF),
                            Color(0x667DD3FC),
                            Color(0x66818CF8),
                            Color(0x66E879F9)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(130f, 130f)
                    )
                )
                .drawBehind {
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.82f), Color.Transparent)
                        ),
                        topLeft = Offset(size.width * 0.16f, size.height * 0.08f),
                        size = Size(size.width * 0.62f, size.height * 0.30f)
                    )
                }
                .border(
                    width = 1.7.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White, AuroraCyan, AuroraCoral)
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.45f)),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                content()
            }
        }
    }
}

/**
 * Recessed 3D glass input-field colors + inner shadow & lower rim reflection decorator.
 */
@Composable
fun glass3DTextFieldColors(
    focusColor: Color = AuroraCyan
): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color(0x1E080F24),
    unfocusedContainerColor = Color(0x28050A1A),
    focusedBorderColor = focusColor,
    unfocusedBorderColor = Color(0x88FFFFFF),
    focusedTextColor = MintTextPrimary,
    unfocusedTextColor = MintTextPrimary,
    focusedLabelColor = Color.White,
    unfocusedLabelColor = MintTextSecondary,
    cursorColor = focusColor
)

fun Modifier.recessed3DGlassField(
    cornerRadius: Dp = 14.dp
): Modifier = this.drawWithCache {
    val r = cornerRadius.toPx()
    val topShadow = Brush.verticalGradient(
        colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
        startY = 0f,
        endY = (size.height * 0.32f).coerceAtLeast(10f)
    )
    val leftShadow = Brush.horizontalGradient(
        colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent),
        startX = 0f,
        endX = (size.width * 0.08f).coerceAtLeast(8f)
    )
    val bottomLip = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.35f),
            AuroraCyan.copy(alpha = 0.35f),
            Color.Transparent
        )
    )
    onDrawWithContent {
        drawContent()
        drawRoundRect(brush = topShadow, cornerRadius = CornerRadius(r, r))
        drawRoundRect(brush = leftShadow, cornerRadius = CornerRadius(r, r))
        drawLine(
            brush = bottomLip,
            start = Offset(r * 0.7f, size.height - 1.dp.toPx()),
            end = Offset((size.width - r * 0.7f).coerceAtLeast(r), size.height - 1.dp.toPx()),
            strokeWidth = 1.4.dp.toPx()
        )
    }
}

/**
 * Small raised transparent crystal glass pill badge used for status, rank, and delta indicators.
 */
@Composable
fun GlassBevelBadge(
    modifier: Modifier = Modifier,
    color: Color = Emerald500,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.20f),
                        Color(0x0DFFFFFF)
                    )
                )
            )
            .border(
                width = 1.0.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.88f),
                        color.copy(alpha = 0.68f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
