package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.ComparisonMetrics
import com.example.model.DateRange
import com.example.model.PeriodSummaryMetrics
import com.example.model.PresetRange
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Teal400

@Composable
fun MetricCardsGrid(
    metrics: PeriodSummaryMetrics,
    comparison: ComparisonMetrics,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. HERO ROW: TOTAL SPENT CARD & BURN RATE CARD ALONGSIDE EACH OTHER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Glass3DCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_total_spent_card"),
                shape = RoundedCornerShape(22.dp),
                elevation = 12.dp,
                accentGlow = Emerald500,
                glowIntensity = 0.18f,
                contentPadding = PaddingValues(15.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Emerald400.copy(alpha = 0.28f), Emerald900.copy(alpha = 0.55f))
                                        )
                                    )
                                    .border(0.8.dp, Emerald300.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Emerald300,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PERIOD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextSecondary,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                        }

                        if (comparison.hasSufficientData) {
                            val isIncrease = comparison.percentageChange > 0
                            val badgeColor = if (isIncrease) Rose400 else Emerald300
                            GlassBevelBadge(
                                color = badgeColor,
                                modifier = Modifier.testTag("comparison_delta_badge")
                            ) {
                                Text(
                                    text = "${if (isIncrease) "+" else ""}${String.format(java.util.Locale.US, "%.1f", comparison.percentageChange)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    fontSize = 10.sp
                                )
                            }
                        } else {
                            GlassBevelBadge(color = Emerald400) {
                                Text(
                                    text = "Base",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald300,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = AnalyticsEngine.formatRupees(metrics.totalSpent),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MintTextPrimary,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = if (comparison.hasSufficientData) comparison.comparisonLabel else "Across ${metrics.activeDays} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x88100A26))
                            .border(0.8.dp, Emerald400.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${metrics.transactionCount} transactions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintTextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val burnRateData = metrics.burnRate ?: AnalyticsEngine.computeBurnRateProjection(
                totalSpent = metrics.totalSpent,
                averagePerDay = metrics.averagePerDay,
                range = DateRange(0, 0, PresetRange.THIS_MONTH)
            )

            BurnRateCard(
                burnRate = burnRateData,
                modifier = Modifier
                    .weight(1f)
                    .testTag("burn_rate_card")
            )
        }

        // --- 2. SECONDARY 2x2 METRIC GRID ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricSmallCard(
                title = "Avg / Day",
                value = AnalyticsEngine.formatRupees(metrics.averagePerDay),
                subtitle = "Across ${metrics.activeDays} days",
                icon = Icons.Default.CalendarToday,
                iconTint = Emerald300,
                modifier = Modifier.weight(1f)
            )
            MetricSmallCard(
                title = "Total Txns",
                value = "${metrics.transactionCount}",
                subtitle = if (metrics.transactionCount > 0) "Avg ₹${(metrics.totalSpent / metrics.transactionCount).toInt()} / tx" else "No txns",
                icon = Icons.Default.Receipt,
                iconTint = Teal400,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricSmallCard(
                title = "Highest Expense",
                value = metrics.highestTransaction?.let { AnalyticsEngine.formatRupees(it.amount) } ?: "₹0",
                subtitle = metrics.highestTransaction?.merchantName ?: "No transactions",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconTint = Rose400,
                modifier = Modifier.weight(1f)
            )
            MetricSmallCard(
                title = "UPI vs Cash",
                value = "${AnalyticsEngine.formatShortRupees(metrics.paymentModeBreakdown.upiTotal)} / ${AnalyticsEngine.formatShortRupees(metrics.paymentModeBreakdown.cashTotal)}",
                subtitle = "${metrics.paymentModeBreakdown.upiCount} UPI • ${metrics.paymentModeBreakdown.cashCount} Cash",
                icon = Icons.Default.LocalAtm,
                iconTint = Amber500,
                modifier = Modifier.weight(1f)
            )
        }

        // --- 3. ZERO-SPEND DAY & STREAK BANNER ---
        Glass3DCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = 8.dp,
            accentGlow = Emerald400,
            glowIntensity = 0.12f,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(listOf(Emerald400.copy(alpha = 0.25f), Emerald900.copy(alpha = 0.6f)))
                        )
                        .border(0.8.dp, Emerald300.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Emerald300,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${metrics.zeroSpendDaysCount} Zero-Spend Days in Period",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MintTextPrimary
                    )
                    Text(
                        text = if (metrics.maxZeroSpendStreak > 0) {
                            "Longest streak: ${metrics.maxZeroSpendStreak} days ${if (metrics.zeroSpendStreak > 0) "• Current: ${metrics.zeroSpendStreak}d active" else ""}"
                        } else {
                            "Track days with zero discretionary spend"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary
                    )
                }
            }
        }

        // --- 4. WEEKEND VS. WEEKDAY RUN RATE ---
        if (metrics.weekdayVsWeekend.weekdayDays > 0 || metrics.weekdayVsWeekend.weekendDays > 0) {
            Glass3DCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                elevation = 8.dp,
                accentGlow = Teal400,
                glowIntensity = 0.12f,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = null,
                                tint = Teal400,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Weekend vs. Weekday",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MintTextPrimary
                            )
                        }

                        val pct = metrics.weekdayVsWeekend.percentageDiff
                        val sign = if (pct > 0) "+" else ""
                        GlassBevelBadge(color = Teal400) {
                            Text(
                                text = "$sign${String.format(java.util.Locale.US, "%.0f", pct)}% Shift",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Teal400,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Weekday Avg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary
                            )
                            Text(
                                text = AnalyticsEngine.formatRupees(metrics.weekdayVsWeekend.weekdayAverage),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MintTextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Weekend Avg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary
                            )
                            Text(
                                text = AnalyticsEngine.formatRupees(metrics.weekdayVsWeekend.weekendAverage),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Emerald300
                            )
                        }
                    }
                }
            }
        }

        // --- 5. SMART ANOMALY FLAGS ---
        if (metrics.anomalyTransactions.isNotEmpty()) {
            metrics.anomalyTransactions.forEach { anomaly ->
                val pct = if (metrics.totalSpent > 0) (anomaly.amount / metrics.totalSpent) * 100 else 0.0
                Glass3DCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anomaly_alert_card_${anomaly.id}"),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 8.dp,
                    accentGlow = Rose500,
                    glowIntensity = 0.16f,
                    borderColor = Rose400.copy(alpha = 0.45f),
                    containerColor = Color(0xD9241115),
                    elevatedColor = Color(0xE633161C),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Smart Anomaly Alert",
                            tint = Rose400,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Smart Anomaly Flag",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Rose400
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Rose500)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("anomaly_highlight_pill")
                                ) {
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.0f%%", pct)} of spend",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${AnalyticsEngine.formatRupees(anomaly.amount)} at ${anomaly.merchantName} accounts for ${String.format(java.util.Locale.US, "%.0f%%", pct)} of this period's spend.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // --- 6. RECURRING EXPENSES TAGGING ---
        if (metrics.recurringSpendTotal > 0) {
            Glass3DCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = 6.dp,
                accentGlow = Emerald400,
                glowIntensity = 0.08f,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = null,
                        tint = Emerald300,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${AnalyticsEngine.formatRupees(metrics.recurringSpendTotal)} in recurring subscriptions & fixed bills",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricSmallCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Glass3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = 8.dp,
        accentGlow = iconTint,
        glowIntensity = 0.12f,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.16f))
                        .border(0.8.dp, iconTint.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MintTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MintTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
