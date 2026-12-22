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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.TodaySpendSummary
import com.example.ui.theme.Amber500
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.Rose400
import com.example.ui.theme.Teal400
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Main Dashboard 3D Hero featuring:
 * 1) An animated 3D rotating emerald glass summary orb displaying Today's Total Spend
 *    (supports touch-drag spinning to inspect the orbital geometry).
 * 2) A floating 3D isometric 7-day prism bar chart highlighting today's spending bar.
 */
@Composable
fun Today3DSpendHero(
    summary: TodaySpendSummary,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_3d_orb")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val floatBob by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )
    val corePulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    var manualSpinOffset by remember { mutableFloatStateOf(0f) }
    var manualTiltOffset by remember { mutableFloatStateOf(0f) }
    var selectedBarIndex by remember(summary.activeDate) { mutableIntStateOf(6) } // Default highlight: Active day

    val deltaPct = remember(summary.todayTotal, summary.yesterdayTotal) {
        if (summary.yesterdayTotal <= 0.0) null
        else ((summary.todayTotal - summary.yesterdayTotal) / summary.yesterdayTotal) * 100.0
    }

    val bars = summary.last7Days
    val maxBarValue = remember(bars) {
        maxOf(bars.maxOfOrNull { it.total } ?: 0.0, 100.0)
    }

    Glass3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_3d_spend_hero_card"),
        shape = ChamferedTechShape(16.dp),
        elevation = 16.dp,
        accentGlow = Emerald500,
        glowIntensity = 0.24f,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Emerald400, CircleShape)
                    )
                    Text(
                        text = "LIVE 3D SPEND CORE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald300,
                        letterSpacing = 1.2.sp
                    )
                }

                if (deltaPct != null) {
                    val isUp = deltaPct > 0
                    val badgeColor = if (isUp) Rose400 else Emerald400
                    GlassBevelBadge(color = badgeColor) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${if (isUp) "+" else ""}${String.format(java.util.Locale.US, "%.0f", deltaPct)}% vs prev",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                fontSize = 10.sp
                            )
                        }
                    }
                } else {
                    GlassBevelBadge(color = if (summary.isViewingToday) Emerald400 else Teal400) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (summary.isViewingToday) Emerald400 else Teal400,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = when {
                                    !summary.isViewingToday -> "Archived Day Sheet"
                                    summary.todayCount == 0 -> "Zero-Spend Day"
                                    else -> "Live 12 AM – 11:59 PM"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald100,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Main Split: Animated 3D Emerald Orb + 3D Isometric 7-Day Bar Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // --- Clean 3D Rotating Spend Globe (Amount Only, Rotates in 3D With Globe) ---
                val globeAngleRad = orbitAngle + manualSpinOffset
                val rawDeg = ((Math.toDegrees(globeAngleRad.toDouble()).toFloat() % 360f) + 360f) % 360f
                // Keep text readable right-side-up on both front & back hemispheres as the globe rotates 360°
                val hemiMod = rawDeg % 180f
                val faceYawDeg = if (hemiMod > 90f) hemiMod - 180f else hemiMod
                val faceYawRad = Math.toRadians(faceYawDeg.toDouble()).toFloat()
                val faceVisibility = cos(faceYawRad).coerceIn(0f, 1f)
                val facePitchDeg = (manualTiltOffset + sin(globeAngleRad * 0.65f) * 6f).coerceIn(-22f, 22f)
                val spentDisplayText = AnalyticsEngine.formatShortRupees(summary.todayTotal)
                val amountFontSize = when {
                    spentDisplayText.length <= 4 -> 26.sp
                    spentDisplayText.length <= 6 -> 22.sp
                    spentDisplayText.length <= 8 -> 19.sp
                    else -> 16.sp
                }

                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                manualSpinOffset += dragAmount.x * 0.02f
                                manualTiltOffset = (manualTiltOffset - dragAmount.y * 0.14f).coerceIn(-18f, 18f)
                            }
                        }
                        .testTag("today_3d_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(152.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f + floatBob
                        val orbR = size.minDimension * 0.365f
                        val angle = globeAngleRad

                        // 1) Soft warm amber-gold floor glow
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFBBF24).copy(alpha = 0.34f),
                                    Color(0xFFD97706).copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy + orbR * 0.98f),
                                radius = orbR * 1.18f
                            ),
                            topLeft = Offset(cx - orbR * 0.98f, cy + orbR * 0.80f),
                            size = Size(orbR * 1.96f, 20.dp.toPx())
                        )

                        // 2) Atmospheric champagne -> amber-gold -> bronze halo bloom behind globe
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFEF08A).copy(alpha = 0.28f),
                                    Color(0xFFF59E0B).copy(alpha = 0.32f),
                                    Color(0xFFB45309).copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = orbR * 1.50f * corePulse
                            ),
                            radius = orbR * 1.50f * corePulse,
                            center = Offset(cx, cy)
                        )

                        // 3) Back halves of the 3 intersecting glowing orbital rings (champagne, gold, warm amber)
                        val cyanRingRot = -24f + sin(angle * 0.4f) * 4f
                        val magentaRingRot = 30f + cos(angle * 0.35f) * 3f
                        val goldRingRot = -6f - sin(angle * 0.3f) * 3f
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.34f,
                            radiusY = orbR * 0.35f,
                            rotationDeg = cyanRingRot,
                            color = Color(0xFFFEF08A).copy(alpha = 0.56f),
                            strokeWidth = 1.6.dp.toPx(),
                            frontHalf = false,
                            glowAlpha = 0.26f
                        )
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.26f,
                            radiusY = orbR * 0.38f,
                            rotationDeg = magentaRingRot,
                            color = Color(0xFFFBBF24).copy(alpha = 0.52f),
                            strokeWidth = 1.45.dp.toPx(),
                            frontHalf = false,
                            glowAlpha = 0.24f
                        )
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.21f,
                            radiusY = orbR * 0.30f,
                            rotationDeg = goldRingRot,
                            color = Color(0xFFF59E0B).copy(alpha = 0.48f),
                            strokeWidth = 1.2.dp.toPx(),
                            frontHalf = false,
                            glowAlpha = 0.20f
                        )

                        // 4) Rich molten-gold -> amber -> bronze crystalline glass sphere body
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xDDFBBF24),
                                    Color(0xE8D97706),
                                    Color(0xEE92400E),
                                    Color(0xF5451A03)
                                ),
                                start = Offset(cx - orbR, cy - orbR),
                                end = Offset(cx + orbR, cy + orbR)
                            ),
                            radius = orbR,
                            center = Offset(cx, cy)
                        )

                        // Soft inner sunlit golden sheen
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0x66FEF9C3),
                                    Color(0x44FCD34D),
                                    Color(0x33F59E0B),
                                    Color.Transparent
                                ),
                                center = Offset(cx - orbR * 0.25f, cy - orbR * 0.28f),
                                radius = orbR * 1.05f
                            ),
                            radius = orbR,
                            center = Offset(cx, cy)
                        )

                        // 5) Crisp fine champagne/gold Latitude wireframe mesh (7 rings)
                        val latFactors = floatArrayOf(-0.80f, -0.56f, -0.28f, 0f, 0.28f, 0.56f, 0.80f)
                        val tiltRad = Math.toRadians(facePitchDeg.toDouble()).toFloat()
                        for (lat in latFactors) {
                            val halfWidth = kotlin.math.sqrt((1f - lat * lat).coerceAtLeast(0f)) * orbR * 0.96f
                            val latY = cy + lat * orbR * 0.92f
                            val latHeight = (orbR * 0.24f * (0.46f + kotlin.math.abs(sin(tiltRad)) * 0.85f))
                            val latColor = when {
                                lat < -0.2f -> Color(0xFFFEF08A).copy(alpha = 0.50f)
                                lat > 0.2f -> Color(0xFFFBBF24).copy(alpha = 0.42f)
                                else -> Color(0xFFFEF9C3).copy(alpha = 0.68f)
                            }
                            drawOval(
                                color = latColor,
                                topLeft = Offset(cx - halfWidth, latY - latHeight / 2f),
                                size = Size(halfWidth * 2f, latHeight),
                                style = Stroke(width = if (lat == 0f) 1.0.dp.toPx() else 0.72.dp.toPx())
                            )
                        }

                        // 6) Crisp fine rotating gold/amber Longitude meridian mesh (6 arcs)
                        val meridianCount = 6
                        for (i in 0 until meridianCount) {
                            val phase = angle + i * (PI.toFloat() / meridianCount)
                            val meridianRx = kotlin.math.abs(cos(phase)) * orbR * 0.96f
                            if (meridianRx > 2f) {
                                val edgeBrightness = (0.34f + 0.34f * kotlin.math.abs(sin(phase)))
                                drawOval(
                                    color = when (i % 3) {
                                        0 -> Color(0xFFFEF9C3).copy(alpha = edgeBrightness)
                                        1 -> Color(0xFFFDE047).copy(alpha = edgeBrightness)
                                        else -> Color(0xFFF59E0B).copy(alpha = edgeBrightness * 0.95f)
                                    },
                                    topLeft = Offset(cx - meridianRx, cy - orbR * 0.96f),
                                    size = Size(meridianRx * 2f, orbR * 1.92f),
                                    style = Stroke(width = 0.78.dp.toPx())
                                )
                            }
                        }

                        // Soft warm golden core glow behind center ₹ amount
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFEF9C3).copy(alpha = 0.38f),
                                    Color(0xFFFBBF24).copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = orbR * 0.58f
                            ),
                            radius = orbR * 0.58f,
                            center = Offset(cx, cy)
                        )

                        // Delicate glittering golden-white node sparkles along the wireframe sphere
                        val sparkleCount = 16
                        for (s in 0 until sparkleCount) {
                            val sTheta = angle + s * ((2f * PI.toFloat()) / sparkleCount)
                            val sLat = sin(s * 1.9f) * 0.72f
                            val zDepth = cos(sTheta)
                            if (zDepth > -0.1f) {
                                val ringR = kotlin.math.sqrt((1f - sLat * sLat).coerceAtLeast(0f)) * orbR * 0.95f
                                val sx = cx + sin(sTheta) * ringR
                                val sy = cy + sLat * orbR * 0.90f
                                val dotAlpha = ((zDepth + 0.1f) / 1.1f).coerceIn(0f, 1f) * 0.94f
                                val dotColor = when (s % 3) {
                                    0 -> Color(0xFFFFFFFF)
                                    1 -> Color(0xFFFEF9C3)
                                    else -> Color(0xFFFCD34D)
                                }
                                if (s % 4 == 0 && dotAlpha > 0.45f) {
                                    drawFourPointSparkle(
                                        center = Offset(sx, sy),
                                        radius = (4.2f + 2.2f * dotAlpha).dp.toPx(),
                                        color = dotColor.copy(alpha = dotAlpha)
                                    )
                                } else {
                                    drawCircle(
                                        color = dotColor.copy(alpha = dotAlpha),
                                        radius = (1.1f + 0.85f * dotAlpha).dp.toPx(),
                                        center = Offset(sx, sy)
                                    )
                                }
                            }
                        }

                        // 7) Luminous champagne-white -> amber-gold -> rich gold Fresnel rim highlight
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFFBEB),
                                    Color(0xFFFDE047).copy(alpha = 0.95f),
                                    Color(0xFFF59E0B).copy(alpha = 0.90f),
                                    Color(0xFFFEF08A).copy(alpha = 0.92f)
                                ),
                                start = Offset(cx - orbR, cy - orbR),
                                end = Offset(cx + orbR, cy + orbR)
                            ),
                            radius = orbR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.65.dp.toPx())
                        )

                        // 8) Top-left glossy glass dome specular crescent
                        drawOval(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFFFFBEB).copy(alpha = 0.52f),
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(cx - orbR * 0.50f, cy - orbR * 0.78f),
                            size = Size(orbR * 0.86f, orbR * 0.36f)
                        )

                        // 9) Front halves of the 3 intersecting glowing golden orbital rings wrapping around the sphere
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.34f,
                            radiusY = orbR * 0.35f,
                            rotationDeg = cyanRingRot,
                            color = Color(0xFFFEF9C3).copy(alpha = 0.96f),
                            strokeWidth = 1.75.dp.toPx(),
                            frontHalf = true,
                            glowAlpha = 0.44f
                        )
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.26f,
                            radiusY = orbR * 0.38f,
                            rotationDeg = magentaRingRot,
                            color = Color(0xFFFBBF24).copy(alpha = 0.94f),
                            strokeWidth = 1.55.dp.toPx(),
                            frontHalf = true,
                            glowAlpha = 0.40f
                        )
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.21f,
                            radiusY = orbR * 0.30f,
                            rotationDeg = goldRingRot,
                            color = Color(0xFFFDE68A).copy(alpha = 0.92f),
                            strokeWidth = 1.25.dp.toPx(),
                            frontHalf = true,
                            glowAlpha = 0.36f
                        )

                        // Travelling luminous golden-white sparkle nodes along the orbital rings
                        val cyanNode = orbitalRingPoint(
                            Offset(cx, cy), orbR * 1.34f, orbR * 0.35f, cyanRingRot, angle * 1.15f
                        )
                        drawFourPointSparkle(cyanNode, 5.8.dp.toPx(), Color(0xFFFFFFFF))

                        val magentaNode = orbitalRingPoint(
                            Offset(cx, cy), orbR * 1.26f, orbR * 0.38f, magentaRingRot, -angle * 0.9f + 2.1f
                        )
                        drawFourPointSparkle(magentaNode, 5.0.dp.toPx(), Color(0xFFFEF3C7))

                        val goldNode = orbitalRingPoint(
                            Offset(cx, cy), orbR * 1.21f, orbR * 0.30f, goldRingRot, angle * 0.75f + 4.0f
                        )
                        drawFourPointSparkle(goldNode, 4.6.dp.toPx(), Color(0xFFFDE047))
                    }

                    // 3D Sculpted Luminous Golden-White Sent Amount rotating smoothly along with the globe
                    val curveShiftX = sin(faceYawRad) * 18f
                    val depthStepDir = -sin(faceYawRad).coerceIn(-1f, 1f)
                    val scaleOnSphere = 0.86f + 0.14f * faceVisibility
                    val textAlpha = (0.18f + 0.82f * faceVisibility).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier.graphicsLayer {
                            translationY = floatBob * 0.85f
                            translationX = curveShiftX * density
                            rotationY = faceYawDeg * 0.80f
                            rotationX = facePitchDeg * 0.65f
                            scaleX = scaleOnSphere
                            scaleY = scaleOnSphere
                            cameraDistance = 10f * density
                            alpha = textAlpha
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        // Deep bronze -> amber -> gold 3D extrusion stack behind bright golden-white face
                        for (layer in 4 downTo 1) {
                            val layerColor = when (layer) {
                                4 -> Color(0xFF2D1202).copy(alpha = 0.86f)
                                3 -> Color(0xFF78350F).copy(alpha = 0.90f)
                                2 -> Color(0xFFB45309).copy(alpha = 0.92f)
                                else -> Color(0xFFF59E0B).copy(alpha = 0.95f)
                            }
                            Text(
                                text = spentDisplayText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                    shadow = null
                                ),
                                fontWeight = FontWeight.Black,
                                color = layerColor,
                                fontSize = amountFontSize,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer {
                                    translationX = layer * (0.55f + depthStepDir * 0.25f) * density
                                    translationY = layer * 0.55f * density
                                }
                            )
                        }

                        // Front luminous golden-white specular 3D face displaying only the spent amount
                        Text(
                            text = spentDisplayText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum",
                                shadow = null,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFFEF9C3),
                                        Color(0xFFFCD34D)
                                    )
                                )
                            ),
                            fontWeight = FontWeight.Black,
                            fontSize = amountFontSize,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("today_spend_orb_value")
                        )
                    }
                }

                // --- Right Column: 3D Floating Isometric 7-Day Bar Chart ---
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val safeIdx = selectedBarIndex.coerceIn(0, (bars.size - 1).coerceAtLeast(0))
                    val activeDay = bars.getOrNull(safeIdx)

                    Column {
                        Text(
                            text = when {
                                safeIdx == bars.lastIndex && summary.isViewingToday -> "Today's Total Spent"
                                safeIdx == bars.lastIndex -> "${activeDay?.dateString.orEmpty()} (${activeDay?.dayLabel.orEmpty()}) • Day Total"
                                else -> "${activeDay?.dateString.orEmpty()} (${activeDay?.dayLabel.orEmpty()})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (safeIdx == bars.lastIndex && summary.isViewingToday) AuroraCyan else MintTextSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = AnalyticsEngine.formatRupees(activeDay?.total ?: summary.todayTotal),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (safeIdx == bars.lastIndex) AuroraGold else MintTextPrimary,
                            fontSize = 20.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Animated 3D Isometric Prism Mini Bar Chart
                    if (bars.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            bars.forEachIndexed { idx, item ->
                                val isSelected = idx == safeIdx
                                val isToday = idx == bars.lastIndex
                                val targetFrac = if (item.total <= 0.0) 0.10f else (item.total / maxBarValue).toFloat().coerceIn(0.16f, 1f)
                                val animatedFrac by animateFloatAsState(
                                    targetValue = targetFrac,
                                    animationSpec = spring(
                                        dampingRatio = 0.62f,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    label = "hero_bar_height_$idx"
                                )
                                val barLift by animateDpAsState(
                                    targetValue = if (isSelected) 3.dp else 0.dp,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                                    label = "hero_bar_lift_$idx"
                                )
                                val wavePulse = if (isSelected || isToday) 0.94f + 0.06f * sin(orbitAngle * 2f + idx * 0.5f) else 1f

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedBarIndex = idx },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(66.dp)
                                            .padding(horizontal = 2.dp)
                                    ) {
                                        val depthX = 4.dp.toPx()
                                        val depthY = 4.dp.toPx()
                                        val frontW = (size.width - depthX).coerceAtLeast(6f)
                                        val liftPx = barLift.toPx()
                                        val maxH = size.height - depthY - 8.dp.toPx()
                                        val barH = (maxH * animatedFrac * wavePulse).coerceAtLeast(5.dp.toPx())
                                        val baseY = size.height - 4.dp.toPx() - liftPx
                                        val topY = baseY - barH

                                        val (topColor, frontTop, frontBot, sideColor) = when {
                                            isToday || isSelected -> listOf(
                                                Color.White,
                                                Color(0xFF67E8F9),
                                                Color(0xFF8B5CF6),
                                                Color(0xFF4C1D95)
                                            )
                                            item.isZeroSpend -> listOf(
                                                Color(0x55FFFFFF),
                                                Color(0x36FFFFFF),
                                                Color(0x2264748B),
                                                Color(0x181E293B)
                                            )
                                            else -> listOf(
                                                Color(0xFFE0F2FE),
                                                Color(0xFF67E8F9),
                                                Color(0xFF6366F1),
                                                Color(0xFF312E81)
                                            )
                                        }

                                        // Soft shadow beneath floating 3D bar
                                        drawOval(
                                            color = if (isSelected || isToday) Emerald500.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.45f),
                                            topLeft = Offset(0f, baseY - 1.dp.toPx()),
                                            size = Size(frontW + depthX, 5.dp.toPx())
                                        )

                                        // Front face
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(frontTop, frontBot),
                                                startY = topY,
                                                endY = baseY
                                            ),
                                            topLeft = Offset(0f, topY),
                                            size = Size(frontW, barH)
                                        )

                                        // Right 3D extruded bevel face
                                        val sidePath = Path().apply {
                                            moveTo(frontW, topY)
                                            lineTo(frontW + depthX, topY - depthY)
                                            lineTo(frontW + depthX, baseY - depthY)
                                            lineTo(frontW, baseY)
                                            close()
                                        }
                                        drawPath(sidePath, color = sideColor)

                                        // Top 3D isometric lit cap
                                        val topPath = Path().apply {
                                            moveTo(0f, topY)
                                            lineTo(depthX, topY - depthY)
                                            lineTo(frontW + depthX, topY - depthY)
                                            lineTo(frontW, topY)
                                            close()
                                        }
                                        drawPath(topPath, color = topColor)
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (isToday && summary.isViewingToday) "TD" else item.dayLabel.take(2),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        fontSize = 8.5.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected || isToday) AuroraCyan else MintTextSecondary.copy(alpha = 0.78f),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected || isToday) 4.dp else 0.dp)
                                            .background(if (isToday) AuroraGold else AuroraCyan, CircleShape)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Drag orb to spin • Tap bar for day spend",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintTextSecondary.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawOrbitalRing(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    rotationDeg: Float,
    color: Color,
    strokeWidth: Float,
    frontHalf: Boolean,
    glowAlpha: Float = 0.28f
) {
    val rad = rotationDeg * (PI / 180.0).toFloat()
    val cosR = cos(rad)
    val sinR = sin(rad)
    val path = Path()
    val steps = 44
    val startT = if (frontHalf) 0f else PI.toFloat()
    val endT = if (frontHalf) PI.toFloat() else (2 * PI).toFloat()

    for (i in 0..steps) {
        val t = startT + (endT - startT) * (i.toFloat() / steps)
        val x0 = cos(t) * radiusX
        val y0 = sin(t) * radiusY
        val rx = center.x + x0 * cosR - y0 * sinR
        val ry = center.y + x0 * sinR + y0 * cosR
        if (i == 0) path.moveTo(rx, ry) else path.lineTo(rx, ry)
    }

    // Soft outer neon glow pass
    drawPath(
        path = path,
        color = color.copy(alpha = glowAlpha),
        style = Stroke(width = strokeWidth * 3.2f)
    )
    // Crisp bright inner core stroke
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth)
    )
}

private fun orbitalRingPoint(
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    rotationDeg: Float,
    t: Float
): Offset {
    val rad = rotationDeg * (PI / 180.0).toFloat()
    val cosR = cos(rad)
    val sinR = sin(rad)
    val x0 = cos(t) * radiusX
    val y0 = sin(t) * radiusY
    return Offset(
        x = center.x + x0 * cosR - y0 * sinR,
        y = center.y + x0 * sinR + y0 * cosR
    )
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.65f), Color.Transparent),
            center = center,
            radius = radius * 1.4f
        ),
        radius = radius * 1.4f,
        center = center
    )
    drawPath(path = path, color = color)
}


