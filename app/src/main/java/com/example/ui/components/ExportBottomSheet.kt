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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.DateRange
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianGlassModal

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ExportFormat(val label: String, val extension: String, val description: String) {
    CSV("Ledger CSV", ".csv", "Excel / Sheets ready: SN, Date & Time, Transaction Amount, Merchant Name, UPI App + Total Amount ="),
    SUMMARY("Summary Report", ".txt", "Clean printable text breakdown with averages and anomalies"),
    JSON("JSON Backup", ".json", "Complete machine-readable raw data for full backups")
}

enum class ExportScope(val label: String) {
    SELECTED_DAY("Selected Day"),
    CURRENT_PERIOD("Current Filtered Period"),
    ALL_TIME("All-Time History")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    sheetState: SheetState,
    currentRange: DateRange,
    filteredTransactionsCount: Int,
    filteredTotalSpent: Double,
    allTransactionsCount: Int,
    allTotalSpent: Double,
    selectedDay: LocalDate = LocalDate.now(),
    selectedDayCount: Int = filteredTransactionsCount,
    selectedDayTotal: Double = filteredTotalSpent,
    onDismiss: () -> Unit,
    onExport: (format: ExportFormat, scope: ExportScope) -> Unit
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var selectedScope by remember { mutableStateOf(ExportScope.SELECTED_DAY) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianGlassModal,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Emerald500.copy(alpha = 0.2f))
                            .border(1.dp, Emerald400.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = Emerald300,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Export Expenses",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MintTextPrimary
                        )
                        Text(
                            text = "Download or share your transactions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintTextSecondary
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close sheet", tint = MintTextSecondary)
                }
            }

            // Scope Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SELECT RANGE TO EXPORT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald300,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Glass3DCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_scope_day"),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (selectedScope == ExportScope.SELECTED_DAY) 10.dp else 4.dp,
                        borderColor = if (selectedScope == ExportScope.SELECTED_DAY) Emerald400 else null,
                        glowIntensity = if (selectedScope == ExportScope.SELECTED_DAY) 0.2f else 0.05f,
                        onClick = { selectedScope = ExportScope.SELECTED_DAY },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column {
                            Text(
                                text = selectedDay.format(dayFmt),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald300,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$selectedDayCount txns",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = AnalyticsEngine.formatShortRupees(selectedDayTotal),
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Glass3DCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_scope_period"),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (selectedScope == ExportScope.CURRENT_PERIOD) 10.dp else 4.dp,
                        borderColor = if (selectedScope == ExportScope.CURRENT_PERIOD) Emerald400 else null,
                        glowIntensity = if (selectedScope == ExportScope.CURRENT_PERIOD) 0.2f else 0.05f,
                        onClick = { selectedScope = ExportScope.CURRENT_PERIOD },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column {
                            Text(
                                text = currentRange.preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald300,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$filteredTransactionsCount txns",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = AnalyticsEngine.formatShortRupees(filteredTotalSpent),
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Glass3DCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_scope_all"),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (selectedScope == ExportScope.ALL_TIME) 10.dp else 4.dp,
                        borderColor = if (selectedScope == ExportScope.ALL_TIME) Emerald400 else null,
                        glowIntensity = if (selectedScope == ExportScope.ALL_TIME) 0.2f else 0.05f,
                        onClick = { selectedScope = ExportScope.ALL_TIME },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "All Days",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald300,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$allTransactionsCount txns",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = AnalyticsEngine.formatShortRupees(allTotalSpent),
                                style = MaterialTheme.typography.bodySmall,
                                color = MintTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Format Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SELECT FILE FORMAT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald300,
                    letterSpacing = 0.8.sp
                )

                ExportFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    Glass3DCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("format_${format.name}"),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (isSelected) 8.dp else 3.dp,
                        borderColor = if (isSelected) Emerald400 else null,
                        glowIntensity = if (isSelected) 0.16f else 0.04f,
                        enableTilt = false,
                        onClick = { selectedFormat = format },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (format) {
                                    ExportFormat.CSV -> Icons.Default.TableChart
                                    ExportFormat.SUMMARY -> Icons.Default.Description
                                    ExportFormat.JSON -> Icons.Default.Code
                                },
                                contentDescription = null,
                                tint = if (isSelected) Emerald300 else MintTextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = format.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MintTextPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    GlassBevelBadge(color = Emerald400) {
                                        Text(
                                            text = format.extension,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Emerald300,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = format.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MintTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedFormat = format },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Emerald400,
                                    unselectedColor = MintTextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Tactile3DButton(
                onClick = {
                    onExport(selectedFormat, selectedScope)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_export_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export & Share ${selectedFormat.label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
