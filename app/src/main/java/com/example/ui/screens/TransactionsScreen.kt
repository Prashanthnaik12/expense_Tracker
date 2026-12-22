package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.engine.ParsedQueryResult
import com.example.model.ExpenseFilterState
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.service.AnomalyFlag
import com.example.service.SmartAnomalyService
import com.example.ui.components.Crystal3DGlassHeroBanner
import com.example.ui.components.DailyLedgerTableCard
import com.example.ui.components.Glass3DCard
import com.example.ui.components.SaveFirstUpiTransactionCard
import com.example.ui.components.SmsTrackingPermissionCard
import com.example.ui.components.TransactionCard
import com.example.ui.components.glass3DTextFieldColors
import com.example.ui.components.recessed3DGlassField
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionItem>,
    filterState: ExpenseFilterState,
    searchQuery: String,
    parsedFeedback: ParsedQueryResult?,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onClearFilters: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    onTransactionDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
    anomalyFlags: Map<String, AnomalyFlag> = emptyMap(),
    selectedDay: LocalDate? = null,
    currentDay: LocalDate = LocalDate.now(),
    onExportDayLedger: ((LocalDate, List<TransactionItem>) -> Unit)? = null,
    onOpenExport: (() -> Unit)? = null,
    onSaveFirstUpiTransaction: ((amount: Double, merchant: String, category: TransactionCategory, upiApp: String, upiRef: String?) -> Unit)? = null,
    onAddExamples: (() -> Unit)? = null,
    onSyncSms: (() -> Unit)? = null,
    isSyncingSms: Boolean = false
) {
    val zoneId = remember { AnalyticsEngine.defaultZoneId }
    val today = currentDay
    val headerFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()) }
    var showLedgerTable by rememberSaveable { mutableStateOf(true) }

    val effectiveAnomalyFlags = remember(transactions, anomalyFlags) {
        if (anomalyFlags.isNotEmpty()) anomalyFlags
        else SmartAnomalyService.detectAnomalyMap(transactions, transactions.sumOf { it.amount })
    }

    val groupedTransactions = remember(transactions) {
        transactions.groupBy { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }
    }

    val hasActiveFilters = filterState.category != "ALL" ||
            filterState.merchant != "ALL" ||
            filterState.paymentMode != "ALL" ||
            filterState.minAmount != null ||
            filterState.maxAmount != null ||
            searchQuery.isNotBlank()

    val suggestedQueries = listOf(
        "Food this month",
        "Above ₹1,000",
        "UPI this week",
        "At Prashanth Provision Store",
        "Fuel yesterday"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen_content")
    ) {
        // --- 3D Transparent Glass Header Banner ---
        Crystal3DGlassHeroBanner(
            title = "EXPENSES",
            subtitle = "Smart Search & Vault Ledger",
            fontSize = 19.sp,
            compact = true,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("transactions_3d_glass_hero_banner")
        )

        // --- Glass Search Bar ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = {
                    Text(
                        "Search or ask ('Food this month', 'Above ₹1,000')...",
                        fontSize = 13.sp,
                        maxLines = 1,
                        color = MintTextSecondary.copy(alpha = 0.7f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Emerald300
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = MintTextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glass3DTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .recessed3DGlassField(18.dp)
                    .testTag("natural_language_search_input")
            )

            parsedFeedback?.let { feedback ->
                if (feedback.matchedTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Emerald500.copy(alpha = 0.16f))
                            .border(0.8.dp, Emerald400.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "✨ ${feedback.matchedSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald300,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            if (searchQuery.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestedQueries.forEach { suggestion ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x12FFFFFF))
                                .border(0.8.dp, Color(0x77FFFFFF), RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = MintTextSecondary,
                                modifier = Modifier.testTag("suggestion_$suggestion"),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Category Filter Chips Row ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filterState.category == "ALL",
                onClick = { onCategorySelected("ALL") },
                label = { Text("All Categories", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color(0x12FFFFFF),
                    labelColor = MintTextSecondary,
                    selectedContainerColor = Color(0x998B5CF6),
                    selectedLabelColor = Color.White
                )
            )

            TransactionCategory.entries.forEach { cat ->
                val isSelected = filterState.category.equals(cat.name, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(cat.name) },
                    leadingIcon = {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isSelected) Color.White else cat.color
                        )
                    },
                    label = { Text(cat.displayName, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color(0x12FFFFFF),
                        labelColor = MintTextSecondary,
                        selectedContainerColor = cat.color.copy(alpha = 0.62f),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // --- Active Filter Summary & Export Toolbar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasActiveFilters) {
                    "Filtered: ${transactions.size} (${AnalyticsEngine.formatRupees(transactions.sumOf { it.amount })})"
                } else if (transactions.isNotEmpty()) {
                    "${transactions.size} transactions (${AnalyticsEngine.formatRupees(transactions.sumOf { it.amount })})"
                } else {
                    ""
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MintTextSecondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (hasActiveFilters) {
                    TextButton(onClick = onClearFilters) {
                        Text("Clear All", fontSize = 12.sp, color = Emerald300)
                    }
                }
                if (transactions.isNotEmpty()) {
                    TextButton(
                        onClick = { showLedgerTable = !showLedgerTable },
                        modifier = Modifier.testTag("toggle_ledger_view_btn")
                    ) {
                        Icon(
                            imageVector = if (showLedgerTable) Icons.Default.ViewAgenda else Icons.Default.TableChart,
                            contentDescription = if (showLedgerTable) "Switch to card view" else "Switch to 3D ledger table view",
                            modifier = Modifier.size(15.dp),
                            tint = Emerald300
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showLedgerTable) "Cards" else "Table",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Emerald300
                        )
                    }
                }
                if (onOpenExport != null && transactions.isNotEmpty()) {
                    TextButton(
                        onClick = onOpenExport,
                        modifier = Modifier.testTag("transactions_export_action_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = Emerald300
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Export",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Emerald300
                        )
                    }
                }
            }
        }

        // --- Smart Anomaly Banner ---
        if (effectiveAnomalyFlags.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Rose500.copy(alpha = 0.14f))
                    .border(1.dp, Rose400.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("smart_anomaly_period_banner")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Smart Anomaly Alert",
                        tint = Rose400,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${effectiveAnomalyFlags.size} Smart Anomaly detected (>30% of period spend)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Rose400,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // --- Transaction List Grouped by Date ---
        if (transactions.isEmpty()) {
            if (!hasActiveFilters && onSaveFirstUpiTransaction != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (onSyncSms != null) {
                        SmsTrackingPermissionCard(
                            isSyncing = isSyncingSms,
                            onSyncSms = onSyncSms
                        )
                    }

                    if (selectedDay != null) {
                        DailyLedgerTableCard(
                            date = selectedDay,
                            transactions = emptyList(),
                            isToday = selectedDay == today,
                            isFrozen = selectedDay.isBefore(today),
                            onTransactionClick = onTransactionClick,
                            onExportDay = onExportDayLedger?.let { export -> { export(selectedDay, emptyList()) } },
                            modifier = Modifier.testTag("transactions_empty_ledger_card")
                        )
                    }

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
                    Spacer(modifier = Modifier.height(84.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Glass3DCard(
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Emerald500.copy(alpha = 0.16f))
                                    .border(1.dp, Emerald400.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = Emerald300,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No Transactions Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MintTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No expenses match your date range or filter criteria.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary
                            )
                            if (hasActiveFilters) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = onClearFilters) {
                                    Text("Clear Filters", color = Emerald300, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onSyncSms != null) {
                    item {
                        SmsTrackingPermissionCard(
                            isSyncing = isSyncingSms,
                            onSyncSms = onSyncSms,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                if (showLedgerTable) {
                    groupedTransactions.entries.sortedByDescending { it.key }.forEach { (date, dayTxs) ->
                        item(key = "ledger_${date.toEpochDay()}") {
                            DailyLedgerTableCard(
                                date = date,
                                transactions = dayTxs,
                                isToday = date == today,
                                isFrozen = date.isBefore(today),
                                onTransactionClick = onTransactionClick,
                                onExportDay = onExportDayLedger?.let { export -> { export(date, dayTxs) } },
                                titleOverride = when (date) {
                                    today -> "Today's Ledger (${date.dayOfMonth} ${date.month.name.take(3)})"
                                    today.minusDays(1) -> "Yesterday's Ledger (${date.dayOfMonth} ${date.month.name.take(3)})"
                                    else -> "Daily Ledger • ${date.format(headerFormatter)}"
                                },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                } else {
                    groupedTransactions.forEach { (date, dayTxs) ->
                        val dayTotal = dayTxs.sumOf { it.amount }
                        val dateHeader = when (date) {
                            today -> "Today (${date.dayOfMonth} ${date.month.name.take(3)})"
                            today.minusDays(1) -> "Yesterday (${date.dayOfMonth} ${date.month.name.take(3)})"
                            else -> date.format(headerFormatter)
                        }

                        stickyHeader {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xA60B1733), Color(0x70070D20))
                                        )
                                    )
                                    .border(
                                        0.8.dp,
                                        Brush.horizontalGradient(
                                            listOf(Color.White.copy(alpha = 0.25f), Color(0x4467E8F9))
                                        ),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MintTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = AnalyticsEngine.formatRupees(dayTotal),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Emerald300,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        items(dayTxs, key = { it.id }) { tx ->
                            TransactionCard(
                                transaction = tx,
                                onClick = { onTransactionClick(tx) },
                                onDelete = { onTransactionDelete(tx.id) },
                                anomalyFlag = effectiveAnomalyFlags[tx.id]
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(84.dp))
                }
            }
        }
    }
}
