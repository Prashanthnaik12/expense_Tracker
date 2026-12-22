package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.DailySpendingItem
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Teal400

@Composable
fun DailySpendingChart(
    dailySpending: List<DailySpendingItem>,
    averagePerDay: Double,
    modifier: Modifier = Modifier
) {
    if (dailySpending.isEmpty()) return

    val maxDaily = remember(dailySpending, averagePerDay) {
        val maxVal = dailySpending.maxOfOrNull { it.total } ?: 0.0
        maxOf(maxVal, averagePerDay * 1.2, 100.0)
    }

    val peakDay = remember(dailySpending) {
        dailySpending.maxByOrNull { it.total }
    }

    var selectedItem by remember { mutableStateOf<DailySpendingItem?>(null) }

    Glass3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_spending_chart_card"),
        shape = RoundedCornerShape(22.dp),
        elevation = 12.dp,
        accentGlow = Emerald500,
        glowIntensity = 0.14f,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Emerald500.copy(alpha = 0.18f))
                            .border(0.8.dp, Emerald400.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = Emerald300,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "3D Daily Spending",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MintTextPrimary
                    )
                }

                GlassBevelBadge(color = Teal400) {
                    Text(
                        text = "Avg ${AnalyticsEngine.formatShortRupees(averagePerDay)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Teal400,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            // Interactive Floating Tooltip when bar tapped
            selectedItem?.let { selected ->
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Emerald500.copy(alpha = 0.22f), Color(0xAA130C2B))
                            )
                        )
                        .border(0.8.dp, Emerald400.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selected.dateString} (${selected.dayLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MintTextPrimary
                        )
                        Text(
                            text = if (selected.isZeroSpend) "₹0 Zero Spend" else "${AnalyticsEngine.formatRupees(selected.total)} (${selected.count})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected.isZeroSpend) Emerald300 else Amber500
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val scrollState = rememberScrollState()
            val chartHeight = 166.dp
            val barColumnWidth = 36.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
            ) {
                // Dashed glowing average reference line
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight - 36.dp)
                ) {
                    val avgRatio = (averagePerDay / maxDaily).coerceIn(0.0, 1.0).toFloat()
                    val yPos = size.height * (1f - avgRatio)
                    drawLine(
                        color = Teal400.copy(alpha = 0.55f),
                        start = Offset(0f, yPos),
                        end = Offset(size.width, yPos),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                // Horizontally scrollable 3D extruded bars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    dailySpending.forEach { item ->
                        val isPeak = peakDay?.timestamp == item.timestamp && item.total > 0
                        val isSelected = selectedItem?.timestamp == item.timestamp
                        val barFraction = if (item.isZeroSpend) 0.06f else (item.total / maxDaily).coerceIn(0.09, 1.0).toFloat()

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(barColumnWidth)
                                .clickable {
                                    selectedItem = if (selectedItem?.timestamp == item.timestamp) null else item
                                }
                        ) {
                            if (isPeak) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(Rose500, CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("▲", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Canvas(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(chartHeight - 48.dp)
                            ) {
                                val depthX = 6.dp.toPx()
                                val depthY = 5.dp.toPx()
                                val frontW = (size.width - depthX).coerceAtLeast(8f)
                                val maxH = size.height - depthY - 6.dp.toPx()
                                val barH = (maxH * barFraction).coerceAtLeast(6.dp.toPx())
                                val baseY = size.height - 4.dp.toPx()
                                val topY = baseY - barH

                                val (topCol, frontTop, frontBot, sideCol) = when {
                                    isSelected -> listOf(
                                        Color.White,
                                        Color(0xFFDBEAFE),
                                        Color(0xFF3B82F6),
                                        Color(0xFF1E3A8A)
                                    )
                                    isPeak -> listOf(
                                        Color(0xFFFECDD3),
                                        Rose400,
                                        Rose500,
                                        Color(0xFF881337)
                                    )
                                    item.isZeroSpend -> listOf(
                                        Color(0xFF2349B5),
                                        Color(0xFF15348F),
                                        Color(0xFF0C2266),
                                        Color(0xFF061547)
                                    )
                                    else -> listOf(
                                        Color(0xFFBFDBFE),
                                        Color(0xFF60A5FA),
                                        Color(0xFF1D4ED8),
                                        Color(0xFF0F2A70)
                                    )
                                }

                                // Soft ambient glow/shadow beneath each floating 3D bar
                                drawOval(
                                    color = when {
                                        isSelected -> Amber500.copy(alpha = 0.35f)
                                        isPeak -> Rose500.copy(alpha = 0.35f)
                                        item.isZeroSpend -> Color.Black.copy(alpha = 0.35f)
                                        else -> Emerald500.copy(alpha = 0.25f)
                                    },
                                    topLeft = Offset(0f, baseY - 1.dp.toPx()),
                                    size = Size(frontW + depthX, 5.dp.toPx())
                                )

                                // Front lit face
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(frontTop, frontBot),
                                        startY = topY,
                                        endY = baseY
                                    ),
                                    topLeft = Offset(0f, topY),
                                    size = Size(frontW, barH)
                                )

                                // Side extruded 3D bevel face
                                val sidePath = Path().apply {
                                    moveTo(frontW, topY)
                                    lineTo(frontW + depthX, topY - depthY)
                                    lineTo(frontW + depthX, baseY - depthY)
                                    lineTo(frontW, baseY)
                                    close()
                                }
                                drawPath(sidePath, color = sideCol)

                                // Top isometric lit cap
                                val topPath = Path().apply {
                                    moveTo(0f, topY)
                                    lineTo(depthX, topY - depthY)
                                    lineTo(frontW + depthX, topY - depthY)
                                    lineTo(frontW, topY)
                                    close()
                                }
                                drawPath(topPath, color = topCol)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = item.dateString.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected || isPeak) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Amber500 else if (isPeak) Rose400 else MintTextSecondary
                            )

                            Text(
                                text = item.dayLabel.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MintTextSecondary.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(color = Emerald400, label = "Daily")
                ChartLegendItem(color = Rose400, label = "Peak Day")
                ChartLegendItem(color = Color(0xFF2D2156), label = "Zero-Spend")
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MintTextSecondary,
            fontSize = 10.sp
        )
    }
}
