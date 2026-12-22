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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.ProvideTextStyle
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.BevelBottomShade
import com.example.ui.theme.BevelTopHighlight
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBright
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.Teal400
import com.example.ui.theme.VelvetIndigo
import com.example.ui.theme.VelvetSurface
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-bleed atmospheric obsidian/emerald backdrop with ambient glowing orbs
 * and subtle perspective depth grid so floating glass cards feel suspended in 3D space.
 */
@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "obsidian_ambient")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Midnight Velvet Indigo to Cosmic Obsidian base canvas (#0C071E -> #140E2D)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            VelvetIndigo,
                            VelvetSurface,
                            ObsidianBg,
                            ObsidianDeep
                        )
                    )
                )

                // Top-left Aurora Neon Turquoise radial glow (#00F5D4)
                val orb1Center = Offset(
                    x = w * 0.14f + sin(drift) * 30f,
                    y = h * 0.09f + sin(drift * 0.7f) * 20f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = 0.22f),
                            AuroraCyan.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = w * 0.68f * glowPulse
                    ),
                    radius = w * 0.68f * glowPulse,
                    center = orb1Center
                )

                // Mid-right Electric Violet-Purple aurora nebula (#A855F7)
                val orb2Center = Offset(
                    x = w * 0.90f - sin(drift * 0.9f) * 28f,
                    y = h * 0.34f + sin(drift * 1.1f) * 26f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraViolet.copy(alpha = 0.26f),
                            Color(0xFF4C1D95).copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = w * 0.64f
                    ),
                    radius = w * 0.64f,
                    center = orb2Center
                )

                // Lower-left Neon Coral holographic reflection (#FF5E7E)
                val orb3Center = Offset(
                    x = w * 0.28f + sin(drift * 0.6f) * 32f,
                    y = h * 0.84f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraCoral.copy(alpha = 0.15f),
                            AuroraViolet.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = orb3Center,
                        radius = w * 0.62f * (2f - glowPulse * 0.85f)
                    ),
                    radius = w * 0.62f * (2f - glowPulse * 0.85f),
                    center = orb3Center
                )

                // Subtle prismatic spatial depth grid
                val gridColor = AuroraViolet.copy(alpha = 0.05f)
                val step = 54.dp.toPx()
                var y = step
                while (y < h) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
                var x = step
                while (x < w) {
                    drawLine(
                        color = AuroraCyan.copy(alpha = 0.032f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                    x += step
                }
            },
        content = content
    )
}

/**
 * Reusable subtle 3D perspective tilt modifier responding to hover (tablets/mouse) and press.
 */
@Composable
fun Modifier.tilt3DOnPointer(
    maxTiltDegrees: Float = 5.5f,
    pressScale: Float = 0.985f,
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
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tilt_rotX"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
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
        .graphicsLayer {
            rotationX = rotX
            rotationY = rotY
            scaleX = scale
            scaleY = scale
            cameraDistance = 14f * density.density
        }
}

/**
 * Elevated 3D glassmorphic floating card with layered soft shadow, translucent obsidian-emerald
 * gradient fill, bevelled inner mint highlight rim, glossy specular sheen, and optional 3D tilt.
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 10.dp,
    accentGlow: Color = Emerald500,
    glowIntensity: Float = 0.14f,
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
    val animatedElevation by animateDpAsState(
        targetValue = if (isPressed && onClick != null) (elevation / 2.5f).coerceAtLeast(2.dp) else elevation,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "card_elevation"
    )
    val animatedOffsetY by animateDpAsState(
        targetValue = if (isPressed && onClick != null) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "card_press_y"
    )

    val topBorder = borderColor ?: BevelTopHighlight
    val sideBorder = borderColor?.copy(alpha = 0.5f) ?: BevelBorderMint
    val bottomBorder = borderColor?.copy(alpha = 0.25f) ?: Color(0x55010605)

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = accentGlow.copy(alpha = 0.35f)),
            role = Role.Button,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .tilt3DOnPointer(maxTiltDegrees = 4.2f, pressScale = if (onClick != null) 0.98f else 0.992f, enabled = enableTilt)
            .offset(y = animatedOffsetY)
            .drawBehind {
                // Soft ambient outer emerald glow beneath card for physical Z-lift
                if (glowIntensity > 0f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlow.copy(alpha = glowIntensity),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.55f),
                            radius = size.maxDimension * 0.72f
                        ),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        size = size
                    )
                }
            }
            .shadow(
                elevation = animatedElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.75f),
                spotColor = accentGlow.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        elevatedColor,
                        containerColor,
                        Color(0xC8100A26)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 900f)
                )
            )
            .drawWithContent {
                drawContent()
                // Holographic diagonal light-catcher reflection across glass face
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = 0.06f),
                            AuroraViolet.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.62f, size.height * 0.45f)
                    )
                )
                // Crisp 1px top iridescent specular rim (#00F5D4 -> #A855F7 -> #FF5E7E)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = 0.65f),
                            SpecularWhite,
                            AuroraViolet.copy(alpha = 0.42f),
                            AuroraCoral.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(12.dp.toPx(), 1f),
                    end = Offset(size.width - 12.dp.toPx(), 1f),
                    strokeWidth = 1.1.dp.toPx()
                )
                // Crisp 1px left specular rim
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = 0.50f),
                            AuroraViolet.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(1f, 12.dp.toPx()),
                    end = Offset(1f, size.height * 0.72f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    brush = if (borderColor != null) {
                        Brush.linearGradient(
                            colors = listOf(topBorder, sideBorder, bottomBorder),
                            start = Offset(0f, 0f),
                            end = Offset(500f, 600f)
                        )
                    } else {
                        // Iridescent cyan -> violet -> neon coral beveled glass edge
                        Brush.linearGradient(
                            colors = listOf(
                                AuroraCyan.copy(alpha = 0.46f),
                                AuroraViolet.copy(alpha = 0.34f),
                                AuroraCoral.copy(alpha = 0.26f),
                                Color(0x44080415)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(560f, 700f)
                        )
                    }
                ),
                shape = shape
            )
            .then(clickableMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Physically extruded 3D primary button with darker Z-depth base wall, glowing emerald face,
 * bevelled top highlight, and smooth tactile depress animation.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    faceStartColor: Color = Emerald400,
    faceEndColor: Color = Emerald600,
    depthColor: Color = Color(0xFF22144C),
    contentColor: Color = ObsidianDeep,
    depthHeight: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val faceOffsetY by animateDpAsState(
        targetValue = if (isPressed || !enabled) depthHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "btn_depress"
    )
    val shadowElev by animateDpAsState(
        targetValue = if (isPressed || !enabled) 2.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "btn_shadow"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = shadowElev,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = if (enabled) AuroraCyan.copy(alpha = 0.55f) else Color.Transparent
            )
            .clip(shape)
            .background(if (enabled) depthColor else ObsidianSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 44.dp)
                .clip(shape)
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(listOf(faceStartColor, faceEndColor, Color(0xFF00B8D4)))
                    } else {
                        Brush.verticalGradient(listOf(ObsidianSurfaceElevated, ObsidianSurface))
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            if (enabled) Color(0x88D1FAE5) else BevelBorderMint.copy(alpha = 0.2f),
                            if (enabled) Emerald700.copy(alpha = 0.5f) else Color.Transparent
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
 * Tactile 3D glass outlined button with subtle extruded depth and emerald rim glow.
 */
@Composable
fun Tactile3DOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    accentColor: Color = Emerald400,
    depthHeight: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val faceOffsetY by animateDpAsState(
        targetValue = if (isPressed || !enabled) depthHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "obtn_depress"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Color(0xFF09051A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 45.dp)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xEB22174A),
                            Color(0xEB140E2F)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.55f),
                            accentColor.copy(alpha = 0.22f)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = accentColor.copy(alpha = 0.3f)),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) accentColor else accentColor.copy(alpha = 0.45f)
            ) {
                ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                    content()
                }
            }
        }
    }
}

/**
 * Glowing floating 3D extruded "+" orb FAB in electric turquoise (#00F5D4) with pulsing halo,
 * glass dome highlight, and tactile depress animation.
 */
@Composable
fun Tactile3DFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressY by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh),
        label = "fab_depress"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "fab_scale"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "fab_glow_pulse")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fab_halo_scale"
    )

    Box(
        modifier = modifier
            .size(66.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                // Pulsing electric turquoise halo glow beneath the floating "+" orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = 0.58f),
                            AuroraCyan.copy(alpha = 0.22f),
                            AuroraViolet.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension * 0.82f * glowPulse
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 3D extruded base wall
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = 4.5.dp)
                .shadow(16.dp, CircleShape, ambientColor = Color.Black, spotColor = AuroraCyan)
                .clip(CircleShape)
                .background(Color(0xFF006B61))
        )
        // Electric turquoise lit dome face
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = depressY)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFD8FFF9),
                            AuroraCyan,
                            Color(0xFF00C9B7),
                            Color(0xFF008F86)
                        ),
                        center = Offset(30f, 22f),
                        radius = 126f
                    )
                )
                .drawBehind {
                    // Glossy top-left dome reflection
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        topLeft = Offset(size.width * 0.22f, size.height * 0.10f),
                        size = Size(size.width * 0.52f, size.height * 0.28f)
                    )
                }
                .border(
                    width = 1.6.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xEEECFEFF), Color(0xFF007D73))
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
            CompositionLocalProvider(LocalContentColor provides ObsidianDeep) {
                content()
            }
        }
    }
}

/**
 * Small bevelled glass badge/pill used for status, rank, and delta indicators.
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
                        color.copy(alpha = 0.24f),
                        color.copy(alpha = 0.12f)
                    )
                )
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.55f),
                        color.copy(alpha = 0.18f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
