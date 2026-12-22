package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBright
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated

/**
 * Sleek chamfered corner shape retained for callers that explicitly pass it.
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
 * Deep obsidian studio backdrop with subtle refracted ambient light pools in iridescent cyan,
 * electric violet, soft magenta, and warm amber glowing softly behind translucent crystal glass.
 */
@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawWithCache {
                val w = size.width
                val h = size.height

                val baseBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0F1A),
                        Color(0xFF070B13),
                        Color(0xFF050810),
                        Color(0xFF03050A)
                    )
                )

                // Soft studio cyan pool (upper-right / behind crystal edges)
                val cyanCenter = Offset(x = w * 0.86f, y = h * 0.14f)
                val cyanRadius = w * 0.72f
                val cyanBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22D3EE).copy(alpha = 0.22f),
                        Color(0xFF0891B2).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = cyanCenter,
                    radius = cyanRadius
                )

                // Electric violet prism pool (upper-left)
                val violetCenter = Offset(x = w * 0.10f, y = h * 0.22f)
                val violetRadius = w * 0.68f
                val violetBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8B5CF6).copy(alpha = 0.24f),
                        Color(0xFF4C1D95).copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = violetCenter,
                    radius = violetRadius
                )

                // Warm amber studio accent (top-right edge behind Export button)
                val amberCenter = Offset(x = w * 0.78f, y = h * 0.06f)
                val amberRadius = w * 0.36f
                val amberBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFBBF24).copy(alpha = 0.16f),
                        Color(0xFFEA580C).copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = amberCenter,
                    radius = amberRadius
                )

                // Soft magenta refraction pool (lower-left & mid-right)
                val magentaCenter = Offset(x = w * 0.16f, y = h * 0.76f)
                val magentaRadius = w * 0.66f
                val magentaBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE879F9).copy(alpha = 0.20f),
                        Color(0xFF86198F).copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = magentaCenter,
                    radius = magentaRadius
                )

                // Deep cyan balance glow (bottom-right behind floating + orb & dock)
                val bottomCyanCenter = Offset(x = w * 0.88f, y = h * 0.84f)
                val bottomCyanRadius = w * 0.58f
                val bottomCyanBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF67E8F9).copy(alpha = 0.18f),
                        Color(0xFF6366F1).copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = bottomCyanCenter,
                    radius = bottomCyanRadius
                )

                // Subtle crystal frame studio rim vignette along the screen edges
                val edgeRimStroke = Stroke(width = 1.6.dp.toPx())
                val edgeRimBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x55FFFFFF),
                        Color(0x44A78BFA),
                        Color(0x4467E8F9),
                        Color(0x44F0ABFC),
                        Color(0x44FCD34D)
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
                    drawRoundRect(
                        brush = edgeRimBrush,
                        topLeft = Offset(1f, 1f),
                        size = Size((w - 2f).coerceAtLeast(1f), (h - 2f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = edgeRimStroke
                    )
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
 * 3D transparent frosted acrylic card with soft rounded corners, subtle inner shadow,
 * specular top glass reflection, and iridescent cyan/violet/magenta/amber edge refraction.
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 10.dp,
    accentGlow: Color = AuroraCyan,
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
        targetValue = if (isPressed && onClick != null) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "card_press_y"
    )

    val effectiveShape = if (shape is ChamferedTechShape) RoundedCornerShape(22.dp) else shape

    val topBorder = borderColor ?: BevelTopHighlight
    val sideBorder = borderColor?.copy(alpha = 0.55f) ?: BevelBorderMint
    val bottomBorder = borderColor?.copy(alpha = 0.28f) ?: AuroraViolet.copy(alpha = 0.45f)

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
            .tilt3DOnPointer(maxTiltDegrees = 4.0f, pressScale = if (onClick != null) 0.982f else 0.994f, enabled = enableTilt)
            .offset(y = animatedOffsetY)
            .drawWithCache {
                val glowRadius = size.maxDimension * 0.72f
                val glowCorner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val glowBrush = if (glowIntensity > 0f) {
                    Brush.radialGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = (glowIntensity * 0.72f).coerceAtMost(0.24f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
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
            .shadow(
                elevation = animatedElevation.coerceAtMost(8.dp),
                shape = effectiveShape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = accentGlow.copy(alpha = 0.28f)
            )
            .clip(effectiveShape)
            .background(
                // Clear smoked acrylic frosted translucency letting obsidian & prism glow shine through
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x3DF0F6FF),
                        Color(0x22B8C7E2),
                        Color(0x2A232B42),
                        Color(0x38151B2B)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 920f)
                )
            )
            .drawWithCache {
                val cornerPx = 22.dp.toPx()
                // Diagonal crystal glare across upper-left glass plane
                val specularGlare = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color(0xFFBAE6FD).copy(alpha = 0.06f),
                        Color(0xFFC4B5FD).copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.65f, size.height * 0.50f)
                )
                // Soft inner top light-catcher line + subtle bottom inner shadow
                val innerTopRim = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.52f),
                        AuroraCyan.copy(alpha = 0.42f),
                        AuroraCoral.copy(alpha = 0.30f),
                        Color.Transparent
                    )
                )
                val innerBottomShadow = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.22f)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                )
                val innerStroke = Stroke(width = 1.2.dp.toPx())
                val insetBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color(0xFF67E8F9).copy(alpha = 0.16f),
                        Color(0xFFA78BFA).copy(alpha = 0.18f),
                        Color(0xFFFCD34D).copy(alpha = 0.14f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                val insetOffset = 2.dp.toPx()
                val insetSize = Size(
                    (size.width - insetOffset * 2f).coerceAtLeast(1f),
                    (size.height - insetOffset * 2f).coerceAtLeast(1f)
                )
                val insetCorner = CornerRadius((cornerPx - 2f).coerceAtLeast(4f))

                onDrawWithContent {
                    drawContent()
                    drawRect(brush = specularGlare)
                    drawRect(brush = innerBottomShadow)
                    drawRoundRect(
                        brush = insetBrush,
                        topLeft = Offset(insetOffset, insetOffset),
                        size = insetSize,
                        cornerRadius = insetCorner,
                        style = innerStroke
                    )
                    drawLine(
                        brush = innerTopRim,
                        start = Offset(cornerPx * 0.65f, 1.2f),
                        end = Offset((size.width - cornerPx * 0.65f).coerceAtLeast(cornerPx), 1.2f),
                        strokeWidth = 2.2f
                    )
                }
            }
            .border(
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = if (borderColor != null) {
                        Brush.linearGradient(
                            colors = listOf(topBorder, sideBorder, bottomBorder),
                            start = Offset(0f, 0f),
                            end = Offset(500f, 600f)
                        )
                    } else {
                        // Iridescent refracted prism rim: white → cyan → violet → soft magenta → warm amber
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.80f),
                                AuroraCyan.copy(alpha = 0.68f),
                                AuroraViolet.copy(alpha = 0.65f),
                                AuroraCoral.copy(alpha = 0.56f),
                                AuroraGold.copy(alpha = 0.42f)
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
 * Floating translucent iridescent crystal pill button with glowing violet→cyan face,
 * specular top highlight, and smooth tactile depress.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    faceStartColor: Color = Color(0xCC9B7BFF),
    faceEndColor: Color = Color(0xCC38BDF8),
    depthColor: Color = Color(0x88141A2B),
    contentColor: Color = Color.White,
    depthHeight: Dp = 3.dp,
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
        targetValue = if (isPressed || !enabled) 2.dp else 7.dp,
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
                spotColor = if (enabled) AuroraViolet.copy(alpha = 0.55f) else Color.Transparent
            )
            .clip(shape)
            .background(if (enabled) depthColor else ObsidianSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 45.dp)
                .clip(shape)
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(
                            listOf(faceStartColor, AuroraCoral.copy(alpha = 0.72f), faceEndColor)
                        )
                    } else {
                        Brush.verticalGradient(listOf(ObsidianSurfaceElevated, ObsidianSurface))
                    }
                )
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                            endY = size.height * 0.55f
                        )
                    )
                }
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (enabled) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.22f),
                            if (enabled) AuroraCyan.copy(alpha = 0.85f) else Color.Transparent,
                            if (enabled) AuroraCoral.copy(alpha = 0.70f) else Color.Transparent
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
 * Floating frosted clear acrylic outlined pill button with iridescent cyan-violet-white rim.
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
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "obtn_depress"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Color(0x66060911))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = depthHeight)
                .offset(y = faceOffsetY)
                .heightIn(min = 45.dp)
                .clip(shape)
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0x38FFFFFF),
                            Color(0x208899BB),
                            Color(0x2A1A2133)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.82f),
                            accentColor.copy(alpha = 0.72f),
                            AuroraViolet.copy(alpha = 0.65f)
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
 * Translucent glowing floating crystal orb "+" FAB with cyan→violet refraction & glass crescent sheen.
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
        targetValue = if (isPressed) 3.5.dp else 0.dp,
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
        initialValue = 0.90f,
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
                            Color(0xFF67E8F9).copy(alpha = 0.58f),
                            Color(0xFFA78BFA).copy(alpha = 0.34f),
                            Color(0xFFF0ABFC).copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush, radius = size.minDimension * 0.66f)
                    }
                }
        )
        // Subtle extruded crystal shadow ring
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = 3.dp)
                .shadow(8.dp, CircleShape, ambientColor = Color.Black, spotColor = AuroraCyan)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xCC0E2A40), Color(0xCC312062), Color(0xCC0E1729))
                    )
                )
        )
        // Translucent frosted crystal dome orb
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = depressY)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xE0E0F7FF),
                            Color(0xCC7DD3FC),
                            Color(0xCC818CF8),
                            Color(0xCCC084FC)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(130f, 130f)
                    )
                )
                .drawBehind {
                    drawOval(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.72f), Color.Transparent)
                        ),
                        topLeft = Offset(size.width * 0.17f, size.height * 0.08f),
                        size = Size(size.width * 0.60f, size.height * 0.30f)
                    )
                }
                .border(
                    width = 1.6.dp,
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
 * Small frosted crystal glass pill badge used for status, rank, and delta indicators.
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
                        Color(0x28FFFFFF)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.72f),
                        color.copy(alpha = 0.52f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
