package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.PI
import kotlin.math.sin

private data class MicroBubble(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val alpha: Float,
    val color: Color,
    val phase: Float
)

private val CrystalMicroBubbles = listOf(
    MicroBubble(0.09f, 0.34f, 2.2f, 0.70f, Color.White, 0.2f),
    MicroBubble(0.14f, 0.62f, 1.3f, 0.55f, AuroraCyan, 1.1f),
    MicroBubble(0.22f, 0.42f, 1.8f, 0.50f, AuroraViolet, 2.0f),
    MicroBubble(0.28f, 0.70f, 1.1f, 0.65f, Color.White, 0.7f),
    MicroBubble(0.35f, 0.30f, 2.4f, 0.48f, AuroraCyan, 1.8f),
    MicroBubble(0.41f, 0.56f, 1.5f, 0.60f, AuroraCoral, 2.9f),
    MicroBubble(0.48f, 0.38f, 1.2f, 0.75f, Color.White, 3.6f),
    MicroBubble(0.55f, 0.66f, 2.0f, 0.50f, AuroraGold, 0.4f),
    MicroBubble(0.62f, 0.32f, 1.6f, 0.62f, AuroraViolet, 1.4f),
    MicroBubble(0.68f, 0.58f, 1.3f, 0.70f, Color.White, 2.5f),
    MicroBubble(0.76f, 0.40f, 2.1f, 0.52f, AuroraCyan, 3.2f),
    MicroBubble(0.83f, 0.64f, 1.4f, 0.60f, AuroraCoral, 0.9f),
    MicroBubble(0.90f, 0.36f, 1.9f, 0.66f, AuroraGold, 2.1f),
    MicroBubble(0.94f, 0.58f, 1.2f, 0.55f, Color.White, 4.0f)
)

/**
 * Multi-layer 3D transparent frosted-acrylic glass typography:
 * - Extruded obsidian + iridescent refraction depth stack
 * - Crystal-clear translucent fill with cyan / violet / magenta / amber specular sheen
 * - Beveled glossy outline stroke around every glyph
 * - Optional dynamic 3D perspective angle
 */
@Composable
fun Crystal3DGlassText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    letterSpacing: TextUnit = 1.6.sp,
    fontFamily: FontFamily = OrbitronFontFamily,
    fontWeight: FontWeight = FontWeight.Black,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    extrusionLayers: Int = 4,
    perspectivePitch: Float = 0f,
    perspectiveYaw: Float = 0f,
    shimmerPhase: Float = 0f,
    upperCase: Boolean = true
) {
    val density = LocalDensity.current.density
    val displayText = remember(text, upperCase) {
        if (upperCase) text.uppercase() else text
    }

    val baseStyle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        letterSpacing = letterSpacing,
        textAlign = textAlign,
        fontFeatureSettings = "tnum"
    )

    val shift = sin(shimmerPhase * 2f * PI.toFloat()) * 40f

    val faceBrush = remember(shift) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xF5FFFFFF),
                Color(0xCCF0F9FF),
                Color(0xB867E8F9),
                Color(0xB8E0E7FF),
                Color(0xCCF0ABFC),
                Color(0xD8FDE68A),
                Color(0xF2FFFFFF)
            ),
            start = Offset(shift, 0f),
            end = Offset(320f + shift, 88f)
        )
    }

    val bevelRimBrush = remember(shift) {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                AuroraCyan,
                AuroraViolet,
                AuroraCoral,
                AuroraGold,
                Color.White
            ),
            start = Offset(shift * 0.5f, 0f),
            end = Offset(300f + shift * 0.5f, 70f)
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            if (perspectivePitch != 0f || perspectiveYaw != 0f) {
                rotationX = perspectivePitch
                rotationY = perspectiveYaw
                cameraDistance = 12f * density
            }
        },
        contentAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
    ) {
        // 1) Extruded 3D acrylic thickness wall (deep obsidian -> electric violet -> cyan refraction)
        for (layer in extrusionLayers downTo 1) {
            val layerFraction = layer.toFloat() / extrusionLayers.coerceAtLeast(1)
            val tint = when {
                layer == extrusionLayers -> Color(0xCC030714)
                layer == extrusionLayers - 1 -> AuroraViolet.copy(alpha = 0.55f)
                layer == 2 -> AuroraCoral.copy(alpha = 0.45f)
                else -> AuroraCyan.copy(alpha = 0.62f)
            }
            Text(
                text = displayText,
                style = baseStyle.copy(color = tint),
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    translationX = layer * 1.15f * density
                    translationY = layer * (1.25f + layerFraction * 0.25f) * density
                }
            )
        }

        // 2) Wide iridescent outer halo rim stroke behind the crystal face
        Text(
            text = displayText,
            style = baseStyle.copy(
                brush = bevelRimBrush,
                drawStyle = Stroke(
                    width = (fontSize.value * 0.14f).coerceIn(1.6f, 4.4f) * density * 0.6f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )

        // 3) Translucent frosted acrylic interior fill
        Text(
            text = displayText,
            style = baseStyle.copy(brush = faceBrush),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )

        // 4) Razor-sharp glossy white beveled specular edge highlight on top-left face
        Text(
            text = displayText,
            style = baseStyle.copy(
                color = Color.White.copy(alpha = 0.72f),
                drawStyle = Stroke(
                    width = (0.7f * density).coerceAtLeast(1.0f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                translationX = -0.35f * density
                translationY = -0.35f * density
            }
        )
    }
}

/**
 * Hero 3D transparent glass typography showcase framed by floating translucent geometric
 * UI brackets, internal crystal micro-bubbles, warm amber/magenta/violet/cyan rim lighting,
 * and subtle interactive perspective tilt.
 */
@Composable
fun Crystal3DGlassHeroBanner(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    fontSize: TextUnit = 24.sp,
    compact: Boolean = false,
    enableInteractiveTilt: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "glass_type_shimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass_shimmer_phase"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glass_glow_pulse"
    )

    val verticalPad: Dp = if (compact) 10.dp else 16.dp
    val horizontalPad: Dp = if (compact) 14.dp else 18.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .tilt3DOnPointer(maxTiltDegrees = 7f, pressScale = 0.985f, enabled = enableInteractiveTilt)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val r = 20.dp.toPx()
                val bracketLen = if (compact) 16.dp.toPx() else 22.dp.toPx()
                val bracketStroke = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val inset = 2.dp.toPx()

                val panelFill = Brush.linearGradient(
                    listOf(
                        Color(0x1EFFFFFF),
                        Color(0x0EE0F2FE),
                        Color(0x148B5CF6),
                        Color(0x12F472B6)
                    )
                )
                val edgeRefraction = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        AuroraCyan.copy(alpha = 0.55f),
                        AuroraViolet.copy(alpha = 0.45f),
                        AuroraCoral.copy(alpha = 0.45f),
                        AuroraGold.copy(alpha = 0.50f)
                    )
                )
                val cyanOrb = Brush.radialGradient(
                    colors = listOf(AuroraCyan.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.30f),
                    radius = h * 1.1f
                )
                val magentaOrb = Brush.radialGradient(
                    colors = listOf(AuroraCoral.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * 0.84f, h * 0.72f),
                    radius = h * 1.05f
                )
                val amberOrb = Brush.radialGradient(
                    colors = listOf(AuroraGold.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.62f, h * 0.24f),
                    radius = h * 0.85f
                )

                val topLeftBracket = Path().apply {
                    moveTo(inset, inset + bracketLen)
                    lineTo(inset, inset + 6.dp.toPx())
                    lineTo(inset + 6.dp.toPx(), inset)
                    lineTo(inset + bracketLen, inset)
                }
                val topRightBracket = Path().apply {
                    moveTo(w - inset - bracketLen, inset)
                    lineTo(w - inset - 6.dp.toPx(), inset)
                    lineTo(w - inset, inset + 6.dp.toPx())
                    lineTo(w - inset, inset + bracketLen)
                }
                val bottomLeftBracket = Path().apply {
                    moveTo(inset, h - inset - bracketLen)
                    lineTo(inset, h - inset - 6.dp.toPx())
                    lineTo(inset + 6.dp.toPx(), h - inset)
                    lineTo(inset + bracketLen, h - inset)
                }
                val bottomRightBracket = Path().apply {
                    moveTo(w - inset - bracketLen, h - inset)
                    lineTo(w - inset - 6.dp.toPx(), h - inset)
                    lineTo(w - inset, h - inset - 6.dp.toPx())
                    lineTo(w - inset, h - inset - bracketLen)
                }

                onDrawBehind {
                    // Extruded rear acrylic depth plate
                    drawRoundRect(
                        color = Color(0x44030714),
                        topLeft = Offset(2.dp.toPx(), 4.dp.toPx()),
                        size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Translucent crystal panel background
                    drawRoundRect(
                        brush = panelFill,
                        topLeft = Offset(inset, inset),
                        size = Size((w - inset * 2).coerceAtLeast(1f), (h - inset * 2).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Iridescent studio rim lighting pools
                    drawCircle(brush = cyanOrb, radius = h * 1.1f, center = Offset(w * 0.16f, h * 0.30f))
                    drawCircle(brush = magentaOrb, radius = h * 1.05f, center = Offset(w * 0.84f, h * 0.72f))
                    drawCircle(brush = amberOrb, radius = h * 0.85f, center = Offset(w * 0.62f, h * 0.24f))

                    // Subtle refractive frame outline
                    drawRoundRect(
                        brush = edgeRefraction,
                        topLeft = Offset(inset, inset),
                        size = Size((w - inset * 2).coerceAtLeast(1f), (h - inset * 2).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 0.9.dp.toPx())
                    )

                    // Floating translucent geometric UI brackets
                    drawPath(topLeftBracket, color = AuroraCyan.copy(alpha = 0.92f), style = bracketStroke)
                    drawPath(topRightBracket, color = AuroraGold.copy(alpha = 0.88f), style = bracketStroke)
                    drawPath(bottomLeftBracket, color = AuroraViolet.copy(alpha = 0.88f), style = bracketStroke)
                    drawPath(bottomRightBracket, color = AuroraCoral.copy(alpha = 0.92f), style = bracketStroke)

                    // Small glowing corner reticle dots
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(inset + bracketLen + 5.dp.toPx(), inset))
                    drawCircle(color = AuroraCyan, radius = 1.8.dp.toPx(), center = Offset(w - inset - bracketLen - 5.dp.toPx(), h - inset))
                }
            }
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        contentAlignment = Alignment.Center
    ) {
        // Internal micro-bubbles floating gently inside the frosted acrylic band
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tau = (2.0 * PI).toFloat()
            CrystalMicroBubbles.forEach { b ->
                val yOff = sin(shimmerPhase * tau + b.phase) * 3.dp.toPx()
                val cx = b.xFrac * w
                val cy = (b.yFrac * h + yOff).coerceIn(4f, (h - 4f).coerceAtLeast(4f))
                val r = b.radiusDp.dp.toPx()
                // Translucent bubble core + glossy top-left dot
                drawCircle(
                    color = b.color.copy(alpha = b.alpha * 0.24f * glowPulse),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = b.color.copy(alpha = b.alpha * 0.82f * glowPulse),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.7.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * glowPulse),
                    radius = (r * 0.35f).coerceAtLeast(0.8f),
                    center = Offset(cx - r * 0.32f, cy - r * 0.32f)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            Crystal3DGlassText(
                text = title,
                fontSize = fontSize,
                letterSpacing = if (compact) 1.6.sp else 2.2.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                extrusionLayers = if (compact) 3 else 5,
                perspectivePitch = 5f,
                perspectiveYaw = -4f + sin(shimmerPhase * 2f * PI.toFloat()) * 3f,
                shimmerPhase = shimmerPhase
            )

            if (!subtitle.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(modifier = Modifier.padding(top = 1.dp).width(20.dp).height(2.dp)) {
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, AuroraCyan)),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    Text(
                        text = subtitle.uppercase(),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 8.5.sp else 9.5.sp,
                        letterSpacing = 2.0.sp,
                        color = Color(0xFFDCE4F2).copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Canvas(modifier = Modifier.padding(top = 1.dp).width(20.dp).height(2.dp)) {
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(AuroraCoral, Color.Transparent)),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                }
            }
        }
    }
}
