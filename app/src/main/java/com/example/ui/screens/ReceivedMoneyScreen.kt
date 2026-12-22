package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.engine.DailyLedgerHelper
import com.example.model.DailySpendingItem
import com.example.model.DateRange
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.service.UpiParserService
import com.example.ui.components.Crystal3DGlassHeroBanner
import com.example.ui.components.Crystal3DGlassText
import com.example.ui.components.DailyLedgerTableCard
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GlassBevelBadge
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DOutlinedButton
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald900
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SpecularWhite
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CreditSubtypeChips = listOf(
    "ALL" to "All",
    "Received" to "Received",
    "Refund" to "Refund",
    "Cashback" to "Cashback",
    "Salary" to "Salary",
    "Deposit" to "Deposit",
    "Added" to "Added"
)

@Composable
fun ReceivedMoneyScreen(
    selectedDay: LocalDate,
    currentDay: LocalDate,
    range: DateRange,
    selectedDayReceived: List<TransactionItem>,
    filteredReceived: List<TransactionItem>,
    selectedDayTotal: Double,
    periodReceivedTotal: Double,
    periodSpentTotal: Double,
    last7Days: List<DailySpendingItem>,
    activeSubtypeFilter: String,
    isSyncingSms: Boolean,
    onSubtypeSelected: (String) -> Unit,
    onAddReceivedClick: () -> Unit,
    onSyncSms: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    onTransactionDelete: (String) -> Unit,
    onExportDayCsv: (LocalDate, List<TransactionItem>) -> Unit,
    onExportPeriodCsv: (List<TransactionItem>, String) -> Unit
) {
    val isViewingToday = selectedDay == currentDay
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    val rowTimeFmt = remember { DateTimeFormatter.ofPattern("dd MMM, h:mm a", Locale.getDefault()) }
    val netBalance = periodReceivedTotal - periodSpentTotal

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("received_money_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. 3D Transparent Glass Typography Header Banner
        item(key = "received_glass_banner") {
            Crystal3DGlassHeroBanner(
                title = "RECEIVED MONEY",
                subtitle = "3D Crystal Income Vault",
                fontSize = 19.sp,
                compact = true,
                modifier = Modifier.testTag("received_3d_glass_hero_banner")
            )
        }

        // 1. 3D Received Money Hero Summary Card
        item(key = "received_hero") {
            ReceivedHero3DCard(
                dateLabel = if (isViewingToday) "TODAY RECEIVED" else "${selectedDay.format(dateFmt).uppercase(Locale.getDefault())} RECEIVED",
                selectedDayTotal = selectedDayTotal,
                selectedDayCount = selectedDayReceived.size,
                periodReceivedTotal = periodReceivedTotal,
                periodSpentTotal = periodSpentTotal,
                netBalance = netBalance,
                rangeLabel = range.preset.label,
                last7Days = last7Days,
                isSyncingSms = isSyncingSms,
                onAddReceivedClick = onAddReceivedClick,
                onSyncSms = onSyncSms
            )
        }

        // 2. Subtype Filter Chips (All / Received / Refund / Cashback / Salary / Deposit / Added)
        item(key = "received_subtype_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CreditSubtypeChips.forEach { (key, label) ->
                    val isSelected = activeSubtypeFilter.equals(key, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSubtypeSelected(key) },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x12FFFFFF),
                            labelColor = MintTextSecondary,
                            selectedContainerColor = Color(0x998B5CF6),
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = BevelBorderMint,
                            selectedBorderColor = Color.White
                        ),
                        modifier = Modifier.testTag("received_chip_$key")
                    )
                }
            }
        }

        // 3. Exact 5-column 3D Received Money Ledger Table for the selected day (12:00 AM – 11:59 PM)
        item(key = "received_daily_ledger") {
            DailyLedgerTableCard(
                date = selectedDay,
                transactions = selectedDayReceived,
                onTransactionClick = onTransactionClick,
                isToday = isViewingToday,
                isFrozen = !isViewingToday && selectedDay.isBefore(currentDay),
                transactionType = TransactionType.CREDIT,
                onExportDay = { onExportDayCsv(selectedDay, selectedDayReceived) }
            )
        }

        // 4. Period List Header + Export All Credits CSV
        item(key = "received_period_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "All Received (${range.preset.label})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MintTextPrimary
                    )
                    Text(
                        text = "${filteredReceived.size} ${if (filteredReceived.size == 1) "credit" else "credits"} • Separated from expense totals",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintTextSecondary,
                        fontSize = 10.sp
                    )
                }
                if (filteredReceived.isNotEmpty()) {
                    Tactile3DOutlinedButton(
                        onClick = { onExportPeriodCsv(filteredReceived, "${range.preset.label} • ${filteredReceived.size} credits") },
                        accentColor = AuroraCyan,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("received_export_period_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Export Received CSV",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (filteredReceived.isEmpty()) {
            item(key = "received_empty_state") {
                Glass3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = AuroraCyan,
                    glowIntensity = 0.14f,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(AuroraCyan.copy(alpha = 0.16f))
                                .border(1.dp, AuroraCyan.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "No received money yet",
                                tint = AuroraCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "No received money recorded yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MintTextPrimary
                        )
                        Text(
                            text = "Credits, refunds, cashbacks, and deposits are automatically routed here and never counted as expenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(filteredReceived, key = { it.id }) { tx ->
                ReceivedTransactionRowCard(
                    transaction = tx,
                    formattedTime = Instant.ofEpochMilli(tx.timestamp)
                        .atZone(AnalyticsEngine.defaultZoneId)
                        .format(rowTimeFmt),
                    onClick = { onTransactionClick(tx) },
                    onDelete = { onTransactionDelete(tx.id) }
                )
            }
        }
    }
}

@Composable
private fun ReceivedHero3DCard(
    dateLabel: String,
    selectedDayTotal: Double,
    selectedDayCount: Int,
    periodReceivedTotal: Double,
    periodSpentTotal: Double,
    netBalance: Double,
    rangeLabel: String,
    last7Days: List<DailySpendingItem>,
    isSyncingSms: Boolean,
    onAddReceivedClick: () -> Unit,
    onSyncSms: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "received_dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "received_dot_alpha"
    )
    val maxDay = remember(last7Days) {
        (last7Days.maxOfOrNull { it.total } ?: 0.0).coerceAtLeast(1.0)
    }

    Glass3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("received_hero_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = 16.dp,
        accentGlow = AuroraCyan,
        glowIntensity = 0.24f,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassBevelBadge(color = AuroraCyan) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AuroraCyan.copy(alpha = dotAlpha))
                        )
                        Text(
                            text = "INCOME LEDGER • EXCLUDED FROM SPEND",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald300,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // Big Selected Day Received Total
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MintTextSecondary,
                    letterSpacing = 0.8.sp
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Crystal3DGlassText(
                        text = "+${DailyLedgerHelper.formatLedgerAmount(selectedDayTotal)}",
                        fontSize = 24.sp,
                        letterSpacing = 0.8.sp,
                        extrusionLayers = 4,
                        upperCase = false,
                        modifier = Modifier.testTag("received_selected_day_total")
                    )
                    Text(
                        text = "$selectedDayCount ${if (selectedDayCount == 1) "credit" else "credits"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintTextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            // 3 Compact Stat Tiles: Period Received | Period Spent | Net Balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReceivedMiniStat(
                    label = rangeLabel.uppercase(Locale.getDefault()),
                    value = "+${AnalyticsEngine.formatShortRupees(periodReceivedTotal)}",
                    valueColor = AuroraCyan,
                    modifier = Modifier.weight(1f)
                )
                ReceivedMiniStat(
                    label = "EXPENSES",
                    value = AnalyticsEngine.formatShortRupees(periodSpentTotal),
                    valueColor = AuroraCoral,
                    modifier = Modifier.weight(1f)
                )
                ReceivedMiniStat(
                    label = "NET FLOW",
                    value = "${if (netBalance >= 0) "+" else "-"}${AnalyticsEngine.formatShortRupees(kotlin.math.abs(netBalance))}",
                    valueColor = if (netBalance >= 0) AuroraGold else AuroraCoral,
                    modifier = Modifier.weight(1f)
                )
            }

            // Mini 7-Day Incoming 3D Bar Strip
            if (last7Days.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x14FFFFFF))
                        .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    last7Days.forEach { day ->
                        val ratio = (day.total / maxDay).toFloat().coerceIn(0f, 1f)
                        val barHeight = (ratio * 24f).dp.coerceAtLeast(if (day.total > 0) 5.dp else 2.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        if (day.total > 0) {
                                            Brush.verticalGradient(listOf(AuroraCyan, AuroraViolet))
                                        } else {
                                            Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x18FFFFFF)))
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayLabel.take(2),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                fontSize = 8.5.sp,
                                color = if (day.total > 0) Emerald300 else MintTextSecondary.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Tactile3DButton(
                    onClick = onAddReceivedClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("log_received_btn"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Received", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, maxLines = 1)
                }
                Tactile3DOutlinedButton(
                    onClick = onSyncSms,
                    enabled = !isSyncingSms,
                    accentColor = AuroraCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("received_sync_sms_btn"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSyncingSms) "Syncing…" else "Sync SMS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceivedMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x16FFFFFF))
            .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MintTextSecondary,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReceivedTransactionRowCard(
    transaction: TransactionItem,
    formattedTime: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val subtype = remember(transaction.merchantName, transaction.notes) {
        UpiParserService.inferCreditSubtype(transaction.merchantName, transaction.notes)
    }
    val upiApp = remember(transaction) { DailyLedgerHelper.extractUpiApp(transaction) }

    Glass3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("received_tx_card_${transaction.id}"),
        shape = RoundedCornerShape(18.dp),
        elevation = 8.dp,
        accentGlow = AuroraCyan,
        glowIntensity = 0.12f,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(AuroraCyan.copy(alpha = 0.28f), Emerald900.copy(alpha = 0.55f))
                        )
                    )
                    .border(0.9.dp, AuroraCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = "Received credit",
                    tint = AuroraCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = transaction.merchantName.ifBlank { "UPI Sender" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subtype,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AuroraCyan,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AuroraCyan.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    Text(
                        text = "$upiApp • $formattedTime",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MintTextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "+${DailyLedgerHelper.formatLedgerAmount(transaction.amount)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = AuroraCyan,
                fontSize = 14.sp
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete received entry",
                    tint = MintTextSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
