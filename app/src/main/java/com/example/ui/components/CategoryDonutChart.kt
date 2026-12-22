package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.CategorySummary
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import kotlin.math.atan2

@Composable
fun CategoryDonutChart(
    categories: List<CategorySummary>,
    totalSpent: Double,
    activeCategoryFilter: String,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty() || totalSpent <= 0) return

    val isFiltered = activeCategoryFilter != "ALL"

    Glass3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_donut_chart_card"),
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
                            imageVector = Icons.Default.PieChart,
                            contentDescription = null,
                            tint = Emerald300,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "3D Category Ring",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MintTextPrimary
                    )
                }

                if (isFiltered) {
                    GlassBevelBadge(
                        color = Emerald400,
                        modifier = Modifier.clickable { onCategoryClick(activeCategoryFilter) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activeCategoryFilter,
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald300,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear filter",
                                modifier = Modifier.size(12.dp),
                                tint = Emerald300
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3D Extruded Donut Chart with soft cast shadow & depth wall
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(196.dp)
                        .pointerInput(categories) {
                            detectTapGestures { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val angleRad = atan2(offset.y - center.y, offset.x - center.x)
                                var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat() + 90f
                                if (angleDeg < 0) angleDeg += 360f

                                var currentAngle = 0f
                                for (cat in categories) {
                                    val sweep = ((cat.total / totalSpent) * 360f).toFloat()
                                    if (angleDeg in currentAngle..(currentAngle + sweep)) {
                                        onCategoryClick(cat.category.name)
                                        break
                                    }
                                    currentAngle += sweep
                                }
                            }
                        }
                ) {
                    val strokeWidth = 30.dp.toPx()
                    val diameter = size.minDimension - strokeWidth - 10.dp.toPx()
                    val arcSize = Size(diameter, diameter)
                    val baseLeft = (size.width - diameter) / 2f
                    val baseTop = (size.height - diameter) / 2f - 4.dp.toPx()
                    val extrusionOffset = 7.dp.toPx()

                    // Layer 1: Soft black drop shadow under extruded ring
                    drawArc(
                        color = Color.Black.copy(alpha = 0.55f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(baseLeft, baseTop + extrusionOffset + 5.dp.toPx()),
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 4.dp.toPx())
                    )

                    // Layer 2: Extruded darker 3D lower wall
                    var startAngle = -90f
                    categories.forEach { cat ->
                        val sweep = ((cat.total / totalSpent) * 360f).toFloat()
                        val isCurrentSelected = activeCategoryFilter.equals(cat.category.name, ignoreCase = true)
                        val alpha = if (isFiltered && !isCurrentSelected) 0.2f else 0.42f

                        drawArc(
                            color = cat.category.color.copy(alpha = alpha),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(baseLeft, baseTop + extrusionOffset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        startAngle += sweep
                    }

                    // Layer 3: Lit top glossy ring segments
                    startAngle = -90f
                    categories.forEach { cat ->
                        val sweep = ((cat.total / totalSpent) * 360f).toFloat()
                        val isCurrentSelected = activeCategoryFilter.equals(cat.category.name, ignoreCase = true)
                        val arcStroke = if (isCurrentSelected) strokeWidth + 5.dp.toPx() else strokeWidth
                        val alpha = if (isFiltered && !isCurrentSelected) 0.3f else 1f

                        drawArc(
                            color = cat.category.color.copy(alpha = alpha),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(baseLeft, baseTop),
                            size = arcSize,
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )

                        // Subtle specular highlight rim on top edge of lit segment
                        if (!isFiltered || isCurrentSelected) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.22f),
                                startAngle = startAngle,
                                sweepAngle = (sweep - 4f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(baseLeft, baseTop),
                                size = arcSize,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        startAngle += sweep
                    }
                }

                // Floating glass center disc
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .background(Color(0xE6140E2F))
                        .border(1.dp, Emerald400.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        val centerLabel = if (isFiltered) activeCategoryFilter else "Total"
                        val centerAmount = if (isFiltered) {
                            categories.firstOrNull { it.category.name.equals(activeCategoryFilter, ignoreCase = true) }?.total ?: totalSpent
                        } else totalSpent

                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald300,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Text(
                            text = AnalyticsEngine.formatShortRupees(centerAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MintTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${categories.size} categories",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintTextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend items
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = activeCategoryFilter.equals(cat.category.name, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) cat.category.color.copy(alpha = 0.16f)
                                else Color(0x66100A26)
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (isSelected) cat.category.color.copy(alpha = 0.5f) else Emerald400.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onCategoryClick(cat.category.name) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(cat.category.color, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = cat.category.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MintTextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${cat.count})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintTextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = AnalyticsEngine.formatRupees(cat.total),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MintTextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "%.1f%%".format(cat.percentage),
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald300,
                                modifier = Modifier.width(42.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}
