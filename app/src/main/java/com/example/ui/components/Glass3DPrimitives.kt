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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
 * Sleek chamfered/angled tech-corner polygon shape with 45-degree beveled cuts on all corners.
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

/**
 * Full-bleed atmospheric midnight navy cyber-glass backdrop with ambient glowing cyan, violet,
 * and soft pink orbs plus a subtle perspective depth grid so floating cards feel suspended in 3D space.
 */
@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // Cached static cyber-glass backdrop avoids full-screen radial gradient & grid redraws every frame.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawWithCache {
                val w = size.width
                val h = size.height

                val baseBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D2982),
                        Color(0xFF0A226E),
                        Color(0xFF06164D),
                        Color(0xFF030B2B)
                    )
                )

                val orb1Center = Offset(x = w * 0.14f, y = h * 0.08f)
                val orb1Radius = w * 0.78f
                val orb1Brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = 0.34f),
                        Color(0xFF1D4ED8).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = orb1Radius
                )

                val orb2Center = Offset(x = w * 0.90f, y = h * 0.36f)
                val orb2Radius = w * 0.70f
                val orb2Brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF60A5FA).copy(alpha = 0.24f),
                        Color(0xFF1E40AF).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = orb2Radius
                )

                val orb3Center = Offset(x = w * 0.78f, y = h * 0.84f)
                val orb3Radius = w * 0.68f
                val orb3Brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2563EB).copy(alpha = 0.24f),
                        Color(0xFF1E3A8A).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = orb3Radius
                )

                val hGridColor = Color.White.copy(alpha = 0.036f)
                val vGridColor = Color(0xFF93C5FD).copy(alpha = 0.030f)
                val step = 54.dp.toPx()

                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                    drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                    drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)

                    var y = step
                    while (y < h) {
                        drawLine(
                            color = hGridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                    var x = step
                    while (x < w) {
                        drawLine(
                            color = vGridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1f
                        )
                        x += step
                    }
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
        .then(
            if (rotX != 0f || rotY != 0f || scale != 1f) {
                Modifier.graphicsLayer {
                    rotationX = rotX
                    rotationY = rotY
                    scaleX = scale
                    scaleY = scale
                    cameraDistance = 14f * density.density
                }
            } else {
                Modifier
            }
        )
}

/**
 * Elevated 3D glassmorphic floating card with layered soft shadow, translucent obsidian-emerald
 * gradient fill, bevelled inner mint highlight rim, glossy specular sheen, and optional 3D tilt.
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = ChamferedTechShape(14.dp),
    elevation: Dp = 12.dp,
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

    // Avoid Modifier.shadow() on Outline.Generic shapes (ChamferedTechShape) because HWUI falls back
    // to expensive software shadow-mask generation during initial frame sync.
    val shadowMod = if (shape is ChamferedTechShape) {
        Modifier
    } else {
        Modifier.shadow(
            elevation = animatedElevation.coerceAtMost(8.dp),
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.7f),
            spotColor = accentGlow.copy(alpha = 0.4f)
        )
    }

    Box(
        modifier = modifier
            .tilt3DOnPointer(maxTiltDegrees = 4.2f, pressScale = if (onClick != null) 0.98f else 0.992f, enabled = enableTilt)
            .offset(y = animatedOffsetY)
            .drawWithCache {
                val glowRadius = size.maxDimension * 0.72f
                val glowCorner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val glowBrush = if (glowIntensity > 0f) {
                    Brush.radialGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = glowIntensity),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.55f),
                        radius = glowRadius.coerceAtLeast(1f)
                    )
                } else null
                onDrawBehind {
                    if (glowBrush != null) {
                        drawRoundRect(
                            brush = glowBrush,
                            cornerRadius = glowCorner,
                            size = size
                        )
                    }
                }
            }
            .then(shadowMod)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xE016379C),
                        Color(0xD80D2675),
                        Color(0xE0091D5E)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 900f)
                )
            )
            .drawWithCache {
                val reflectionBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.095f),
                        Color(0xFF93C5FD).copy(alpha = 0.05f),
                        Color(0xFF3B82F6).copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.70f, size.height * 0.55f)
                )

                val inset = 1.2.dp.toPx()
                val bracketLenX = (size.width * 0.25f).coerceAtMost(98.dp.toPx())
                val bracketLenY = (size.height * 0.28f).coerceAtMost(66.dp.toPx())
                val brLenX = (size.width * 0.22f).coerceAtMost(84.dp.toPx())
                val brLenY = (size.height * 0.22f).coerceAtMost(48.dp.toPx())

                val (tlPath, brPath) = if (shape is ChamferedTechShape) {
                    val c = shape.chamferSize.toPx().coerceAtMost(minOf(size.width, size.height) * 0.35f)
                    val topLeft = Path().apply {
                        moveTo(inset, bracketLenY)
                        lineTo(inset, c)
                        lineTo(c, inset)
                        lineTo(bracketLenX, inset)
                    }
                    val bottomRight = Path().apply {
                        moveTo(size.width - inset - brLenX, size.height - inset)
                        lineTo(size.width - c, size.height - inset)
                        lineTo(size.width - inset, size.height - c)
                        lineTo(size.width - inset, size.height - inset - brLenY)
                    }
                    topLeft to bottomRight
                } else {
                    val cornerArc = 16.dp.toPx()
                    val topLeft = Path().apply {
                        moveTo(inset, bracketLenY)
                        lineTo(inset, cornerArc)
                        quadraticTo(inset, inset, cornerArc, inset)
                        lineTo(bracketLenX, inset)
                    }
                    val bottomRight = Path().apply {
                        moveTo(size.width - inset - brLenX, size.height - inset)
                        lineTo(size.width - cornerArc, size.height - inset)
                        quadraticTo(size.width - inset, size.height - inset, size.width - inset, size.height - cornerArc)
                        lineTo(size.width - inset, size.height - inset - brLenY)
                    }
                    topLeft to bottomRight
                }

                val tlGlowStroke = Stroke(width = 6.5.dp.toPx())
                val tlEdgeStroke = Stroke(width = 2.6.dp.toPx())
                val tlEdgeBrush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0xFFBFDBFE), Color(0xFF60A5FA).copy(alpha = 0.35f)),
                    start = Offset(0f, 0f),
                    end = Offset(bracketLenX, bracketLenY)
                )
                val tlGlowColor = Color(0xFF93C5FD).copy(alpha = 0.30f)

                val brGlowStroke = Stroke(width = 6.0.dp.toPx())
                val brEdgeStroke = Stroke(width = 2.4.dp.toPx())
                val brEdgeBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.45f), Color(0xFF93C5FD), Color.White),
                    start = Offset(size.width - brLenX, size.height),
                    end = Offset(size.width, size.height - brLenY)
                )
                val brGlowColor = Color(0xFF60A5FA).copy(alpha = 0.28f)

                onDrawWithContent {
                    drawContent()
                    drawRect(brush = reflectionBrush)
                    drawPath(path = tlPath, color = tlGlowColor, style = tlGlowStroke)
                    drawPath(path = tlPath, brush = tlEdgeBrush, style = tlEdgeStroke)
                    drawPath(path = brPath, color = brGlowColor, style = brGlowStroke)
                    drawPath(path = brPath, brush = brEdgeBrush, style = brEdgeStroke)
                }
            }
            .border(
                border = BorderStroke(
                    width = 1.15.dp,
                    brush = if (borderColor != null) {
                        Brush.linearGradient(
                            colors = listOf(topBorder, sideBorder, bottomBorder),
                            start = Offset(0f, 0f),
                            end = Offset(500f, 600f)
                        )
                    } else {
                        // Deep royal blue gleaming white -> sapphire -> ice-blue bevel border
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color(0xFF60A5FA).copy(alpha = 0.60f),
                                Color(0xFFDBEAFE).copy(alpha = 0.68f)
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
    depthColor: Color = Color(0xFF071A59),
    contentColor: Color = Color.White,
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
                spotColor = if (enabled) Color(0xFF60A5FA).copy(alpha = 0.6f) else Color.Transparent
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
                        Brush.horizontalGradient(listOf(faceStartColor, faceEndColor, Color(0xFF2563EB)))
                    } else {
                        Brush.verticalGradient(listOf(ObsidianSurfaceElevated, ObsidianSurface))
                    }
                )
                .border(
                    width = 1.1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            if (enabled) Color(0xCCFFFFFF) else BevelBorderMint.copy(alpha = 0.2f),
                            if (enabled) Emerald700.copy(alpha = 0.65f) else Color.Transparent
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
            .background(Color(0xFF04113B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 45.dp)
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xE013369A),
                            Color(0xE01A44B8),
                            Color(0xE0112F8A)
                        )
                    )
                )
                .border(
                    width = 1.35.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            Color(0xFF60A5FA).copy(alpha = 0.85f),
                            Color(0xFFBFDBFE).copy(alpha = 0.85f)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.3f)),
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
            .size(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        // Cached pulsing halo scaled on GPU without reallocating radial gradient brushes per frame
        Box(
            modifier = Modifier
                .size(68.dp)
                .graphicsLayer {
                    scaleX = glowPulse
                    scaleY = glowPulse
                }
                .drawWithCache {
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF93C5FD).copy(alpha = 0.62f),
                            Color(0xFF2563EB).copy(alpha = 0.36f),
                            Color(0xFF1D4ED8).copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush, radius = size.minDimension * 0.65f)
                    }
                }
        )
        // 3D extruded base wall
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = 3.5.dp)
                .shadow(8.dp, CircleShape, ambientColor = Color.Black, spotColor = Color(0xFF60A5FA))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0A2472), Color(0xFF1E3A8A), Color(0xFF1D4ED8))
                    )
                )
        )
        // Royal blue sapphire glowing orb face with crisp white bevel rim
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = depressY)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF60A5FA),
                            Color(0xFF3B82F6),
                            Color(0xFF1D4ED8),
                            Color(0xFF1E3A8A)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(130f, 130f)
                    )
                )
                .drawBehind {
                    // Soft translucent glass dome sheen
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.58f), Color.Transparent)
                        ),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.08f),
                        size = Size(size.width * 0.56f, size.height * 0.30f)
                    )
                }
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White, Color(0xFFBFDBFE), Color(0xFF60A5FA))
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
