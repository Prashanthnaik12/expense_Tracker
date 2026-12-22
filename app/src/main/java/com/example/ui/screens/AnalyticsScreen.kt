package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.ComparisonMetrics
import com.example.model.ExpenseFilterState
import com.example.model.PeriodSummaryMetrics
import com.example.model.TodaySpendSummary
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.Crystal3DGlassHeroBanner
import com.example.ui.components.DailyLedgerTableCard
import com.example.ui.components.DailySpendingChart
import com.example.ui.components.Glass3DCard
import com.example.ui.components.MetricCardsGrid
import com.example.ui.components.SaveFirstUpiTransactionCard
import com.example.ui.components.SmsTrackingPermissionCard
import com.example.ui.components.Tactile3DOutlinedButton
import com.example.ui.components.Today3DSpendHero
import java.time.LocalDate
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary

@Composable
fun AnalyticsScreen(
    metrics: PeriodSummaryMetrics,
    comparison: ComparisonMetrics,
    filterState: ExpenseFilterState,
    onCategoryFilterClick: (String) -> Unit,
    onNavigateToMerchants: () -> Unit,
    modifier: Modifier = Modifier,
    todaySummary: TodaySpendSummary = TodaySpendSummary(),
    selectedDay: LocalDate = todaySummary.activeDate,
    currentDay: LocalDate = LocalDate.now(),
    selectedDayTransactions: List<TransactionItem> = emptyList(),
    onTransactionClick: ((TransactionItem) -> Unit)? = null,
    onExportDayLedger: ((LocalDate, List<TransactionItem>) -> Unit)? = null,
    onOpenExport: (() -> Unit)? = null,
    onSaveFirstUpiTransaction: ((amount: Double, merchant: String, category: TransactionCategory, upiApp: String, upiRef: String?) -> Unit)? = null,
    onAddExamples: (() -> Unit)? = null,
    onSyncSms: (() -> Unit)? = null,
    isSyncingSms: Boolean = false
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("analytics_screen_content"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 3D Transparent Glass Typography Hero Banner with floating geometric brackets
        Crystal3DGlassHeroBanner(
            title = "EXPENSE TRACKER",
            subtitle = "3D Crystal Analytics",
            fontSize = 20.sp,
            compact = true,
            modifier = Modifier.testTag("analytics_3d_glass_hero_banner")
        )

        // 3D Animated Summary Orb + 3D Floating 7-Day Bar Chart showing Today's Total Spend
        Today3DSpendHero(summary = todaySummary)

        if (onSyncSms != null) {
            SmsTrackingPermissionCard(
                isSyncing = isSyncingSms,
                onSyncSms = onSyncSms
            )
        }

        // Exact 5-column 3D Daily Data Table Card for the currently selected date (12:00 AM – 11:59 PM)
        DailyLedgerTableCard(
            date = selectedDay,
            transactions = selectedDayTransactions,
            isToday = selectedDay == currentDay,
            isFrozen = selectedDay.isBefore(currentDay),
            onTransactionClick = { tx -> onTransactionClick?.invoke(tx) },
            onExportDay = onExportDayLedger?.let { export -> { export(selectedDay, selectedDayTransactions) } },
            modifier = Modifier.testTag("analytics_daily_ledger_card")
        )

        if (metrics.transactionCount == 0 && onSaveFirstUpiTransaction != null) {
            SaveFirstUpiTransactionCard(
                onSaveUpiTransaction = { amt, merch, cat, app, ref ->
                    onSaveFirstUpiTransaction(amt, merch, cat, app, ref)
                },
                onAddExamples = {
                    onAddExamples?.invoke()
                },
                onSyncSms = onSyncSms,
                isSyncingSms = isSyncingSms
            )
        }

        // Elevated 3D Metric Cards Grid (Hero, Burn Rate, 2x2 grid, streaks, weekend/weekday, anomalies)
        MetricCardsGrid(
            metrics = metrics,
            comparison = comparison
        )

        if (metrics.transactionCount > 0 && onOpenExport != null) {
            Tactile3DOutlinedButton(
                onClick = onOpenExport,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_export_report_btn"),
                shape = RoundedCornerShape(14.dp),
                accentColor = Emerald300
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Emerald300
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export ${filterState.range.preset.label} Data (${metrics.transactionCount} txns)",
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
            }
        }

        // 3D Extruded Floating Daily Spending Bar Chart
        DailySpendingChart(
            dailySpending = metrics.dailySpending,
            averagePerDay = metrics.averagePerDay
        )

        // 3D Elevated Category Donut Chart (Interactive)
        CategoryDonutChart(
            categories = metrics.categoryBreakdown,
            totalSpent = metrics.totalSpent,
            activeCategoryFilter = filterState.category,
            onCategoryClick = onCategoryFilterClick
        )

        // Top Merchants Floating Glass Card
        if (metrics.merchantBreakdown.isNotEmpty()) {
            Glass3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top_merchants_card"),
                shape = RoundedCornerShape(22.dp),
                elevation = 10.dp,
                accentGlow = Emerald500,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Emerald500.copy(alpha = 0.18f))
                                    .border(1.dp, Emerald400.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = Emerald300,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Top Merchants",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MintTextPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onNavigateToMerchants() }
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "View All (${metrics.merchantBreakdown.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald300,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Emerald300
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.merchantBreakdown.take(4).forEach { merchant ->
                            val pct = if (metrics.totalSpent > 0) (merchant.total / metrics.totalSpent) * 100 else 0.0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                merchant.topCategory.color.copy(alpha = 0.09f),
                                                Emerald500.copy(alpha = 0.03f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = merchant.topCategory.color.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(merchant.topCategory.color.copy(alpha = 0.20f))
                                            .border(1.dp, merchant.topCategory.color.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = merchant.topCategory.icon,
                                            contentDescription = null,
                                            tint = merchant.topCategory.color,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = merchant.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MintTextPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${merchant.count} ${if (merchant.count == 1) "txn" else "txns"} • ${merchant.topCategory.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MintTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = AnalyticsEngine.formatRupees(merchant.total),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MintTextPrimary
                                    )
                                    Text(
                                        text = "%.1f%%".format(pct),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald300,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(84.dp)) // clearance for floating 3D dock & FAB
    }
}
