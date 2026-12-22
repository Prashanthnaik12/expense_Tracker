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
        shape = RoundedCornerShape(28.dp),
        elevation = 16.dp,
        accentGlow = Emerald500,
        glowIntensity = 0.22f,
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
                // --- 3D Animated Glass Orb ---
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                manualSpinOffset += dragAmount.x * 0.02f
                            }
                        }
                        .testTag("today_3d_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(152.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f + floatBob
                        val orbR = size.minDimension * 0.37f
                        val angle = orbitAngle + manualSpinOffset

                        // 1) Cast shadow hovering beneath orb
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Emerald500.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, size.height * 0.90f),
                                radius = orbR * 1.15f
                            ),
                            topLeft = Offset(cx - orbR * 0.9f, size.height * 0.84f),
                            size = Size(orbR * 1.8f, 16.dp.toPx())
                        )

                        // 2) Outer radiant energy halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Emerald500.copy(alpha = 0.32f),
                                    Teal400.copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = orbR * 1.38f * corePulse
                            ),
                            radius = orbR * 1.38f * corePulse,
                            center = Offset(cx, cy)
                        )

                        // 3) Back orbital ring arcs
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.24f,
                            radiusY = orbR * 0.36f,
                            rotationDeg = -18f + (sin(angle * 0.5f) * 8f),
                            color = AuroraCyan.copy(alpha = 0.50f),
                            strokeWidth = 2.dp.toPx(),
                            frontHalf = false
                        )
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.16f,
                            radiusY = orbR * 0.32f,
                            rotationDeg = 28f,
                            color = AuroraViolet.copy(alpha = 0.45f),
                            strokeWidth = 1.5.dp.toPx(),
                            frontHalf = false
                        )

                        // 4) 3D Prismatic Aurora & Midnight Velvet Indigo Glass Sphere Body
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AuroraCyan.copy(alpha = 0.62f),
                                    AuroraViolet.copy(alpha = 0.78f),
                                    Color(0xFF1F1248),
                                    Color(0xFF0A051D)
                                ),
                                center = Offset(cx - orbR * 0.28f, cy - orbR * 0.30f),
                                radius = orbR * 1.28f
                            ),
                            radius = orbR,
                            center = Offset(cx, cy)
                        )

                        // 5) Rotating inner meridian wireframe ellipses for true 3D volume
                        for (i in 0..2) {
                            val phase = angle + i * (PI.toFloat() / 3f)
                            val meridianRx = kotlin.math.abs(cos(phase)) * orbR * 0.94f
                            if (meridianRx > 3f) {
                                drawOval(
                                    color = if (i == 0) AuroraCyan.copy(alpha = 0.22f) else AuroraCoral.copy(alpha = 0.14f),
                                    topLeft = Offset(cx - meridianRx, cy - orbR * 0.94f),
                                    size = Size(meridianRx * 2f, orbR * 1.88f),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                        }

                        // 6) Fresnel iridescent glass rim highlight
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xCCECFEFF),
                                    AuroraCyan.copy(alpha = 0.65f),
                                    AuroraViolet.copy(alpha = 0.45f),
                                    AuroraCoral.copy(alpha = 0.55f)
                                ),
                                start = Offset(cx - orbR, cy - orbR),
                                end = Offset(cx + orbR, cy + orbR)
                            ),
                            radius = orbR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.8.dp.toPx())
                        )

                        // 7) Glossy specular top-left lens reflection
                        drawOval(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(cx - orbR * 0.55f, cy - orbR * 0.78f),
                            size = Size(orbR * 0.95f, orbR * 0.45f)
                        )

                        // 8) Front orbital ring arcs (drawn over the sphere for real 3D occlusion!)
                        drawOrbitalRing(
                            center = Offset(cx, cy),
                            radiusX = orbR * 1.24f,
                            radiusY = orbR * 0.36f,
                            rotationDeg = -18f + (sin(angle * 0.5f) * 8f),
                            color = AuroraCyan.copy(alpha = 0.90f),
                            strokeWidth = 2.2.dp.toPx(),
                            frontHalf = true
                        )

                        // 9) Orbiting glowing molten-gold satellite particle
                        val satX = cx + cos(angle) * orbR * 1.22f
                        val satY = cy + sin(angle) * orbR * 0.34f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, AuroraGold, Color.Transparent),
                                center = Offset(satX, satY),
                                radius = 10.dp.toPx()
                            ),
                            radius = 10.dp.toPx(),
                            center = Offset(satX, satY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.8.dp.toPx(),
                            center = Offset(satX, satY)
                        )
                    }

                    // Crisp Today's Total Spend floating in the orb core
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = summary.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald100.copy(alpha = 0.85f),
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = AnalyticsEngine.formatShortRupees(summary.todayTotal),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("today_spend_orb_value")
                        )
                        Text(
                            text = "${summary.todayCount} ${if (summary.todayCount == 1) "txn" else "txns"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald200,
                            fontSize = 10.sp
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
                                                Emerald100,
                                                AuroraCyan,
                                                AuroraViolet,
                                                Color(0xFF3B1A78)
                                            )
                                            item.isZeroSpend -> listOf(
                                                Color(0xFF2D2156),
                                                Color(0xFF1D153B),
                                                Color(0xFF130D29),
                                                Color(0xFF0A0618)
                                            )
                                            else -> listOf(
                                                AuroraCoral.copy(alpha = 0.82f),
                                                AuroraViolet.copy(alpha = 0.82f),
                                                Color(0xFF4C1D95),
                                                Color(0xFF27114D)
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
    frontHalf: Boolean
) {
    val rad = rotationDeg * (PI / 180.0).toFloat()
    val cosR = cos(rad)
    val sinR = sin(rad)
    val path = Path()
    val steps = 40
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

    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth)
    )
}
