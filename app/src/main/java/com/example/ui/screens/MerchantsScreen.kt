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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.ExpenseFilterState
import com.example.model.MerchantSummary
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GlassBevelBadge
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary

@Composable
fun MerchantsScreen(
    merchants: List<MerchantSummary>,
    totalSpent: Double,
    filterState: ExpenseFilterState,
    onMerchantSelected: (String) -> Unit,
    onClearMerchantFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFiltered = filterState.merchant != "ALL"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("merchants_screen_content")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Merchant Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MintTextPrimary
                )
                Text(
                    text = "${merchants.size} merchants active in this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MintTextSecondary
                )
            }

            if (isFiltered) {
                GlassBevelBadge(
                    color = Emerald400,
                    modifier = Modifier.clickable { onClearMerchantFilter() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Filtered: ${filterState.merchant}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald300,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear merchant filter",
                            tint = Emerald300,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (merchants.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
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
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = Emerald300,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No Merchants Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MintTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try extending your date range to see merchant spending.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(merchants, key = { _, it -> it.name }) { index, merchant ->
                    val isSelected = filterState.merchant.equals(merchant.name, ignoreCase = true)
                    val pct = if (totalSpent > 0) (merchant.total / totalSpent).toFloat() else 0f
                    val avgPerTx = if (merchant.count > 0) merchant.total / merchant.count else 0.0

                    Glass3DCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("merchant_card_${merchant.name}"),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 10.dp,
                        accentGlow = merchant.topCategory.color,
                        glowIntensity = if (isSelected) 0.24f else 0.10f,
                        borderColor = if (isSelected) Emerald400.copy(alpha = 0.65f) else null,
                        onClick = { onMerchantSelected(merchant.name) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        merchant.topCategory.color.copy(alpha = 0.34f),
                                                        merchant.topCategory.color.copy(alpha = 0.12f)
                                                    )
                                                )
                                            )
                                            .border(1.dp, merchant.topCategory.color.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MintTextPrimary,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = merchant.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MintTextPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${merchant.count} ${if (merchant.count == 1) "transaction" else "transactions"} • Avg ${AnalyticsEngine.formatRupees(avgPerTx)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MintTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = AnalyticsEngine.formatRupees(merchant.total),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MintTextPrimary
                                    )
                                    Text(
                                        text = "%.1f%% of period".format(pct * 100),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald300,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x88100A26))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct.coerceIn(0.02f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(merchant.topCategory.color.copy(alpha = 0.7f), merchant.topCategory.color)
                                            )
                                        )
                                )
                            }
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
