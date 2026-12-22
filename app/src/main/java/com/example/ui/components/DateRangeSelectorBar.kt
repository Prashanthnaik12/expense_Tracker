package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.DateRange
import com.example.service.SmsSyncHelper
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.BevelTopHighlight
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassModal
import com.example.ui.theme.SpecularWhite
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DateRangeSelectorBar(
    currentRange: DateRange,
    onOpenDatePicker: () -> Unit,
    onOpenExport: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onExportReport: () -> Unit = {},
    onResetSampleData: () -> Unit = {},
    onAddExamples: () -> Unit = onResetSampleData,
    onClearAllData: () -> Unit = {},
    onSyncSms: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    isLiveToday: Boolean = true,
    periodTotal: Double? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val formatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val zoneId = remember { AnalyticsEngine.defaultZoneId }
    val startLocalDate = remember(currentRange.startDate) {
        AnalyticsEngine.toLocalDate(currentRange.startDate, zoneId)
    }
    val endLocalDate = remember(currentRange.endDate) {
        AnalyticsEngine.toLocalDate(currentRange.endDate, zoneId)
    }

    val dateRangeText = remember(startLocalDate, endLocalDate) {
        if (startLocalDate == endLocalDate) {
            startLocalDate.format(formatter)
        } else {
            "${startLocalDate.format(formatter)} → ${endLocalDate.format(formatter)}"
        }
    }

    val barShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Executive Top Vault Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = barShape,
                    ambientColor = Color.Black,
                    spotColor = Emerald500.copy(alpha = 0.25f)
                )
                .clip(barShape)
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0x40F2F7FF),
                            Color(0x229BB0D4),
                            Color(0x32181F30)
                        )
                    )
                )
                .border(
                    border = BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                Color(0xFF67E8F9).copy(alpha = 0.70f),
                                Color(0xFFA78BFA).copy(alpha = 0.65f),
                                Color(0xFFFCD34D).copy(alpha = 0.55f)
                            )
                        )
                    ),
                    shape = barShape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Minimal bespoke 3D isometric Vault + Rupee (₹) emblem
            ObsidianVaultLogo(size = 38.dp)

            // Range Pill Button
            val pillShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(pillShape)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0x38F472B6),
                                Color(0x2AA78BFA),
                                Color(0x2822D3EE)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.75f), Color(0xFFF0ABFC).copy(alpha = 0.45f), Color(0xFF67E8F9).copy(alpha = 0.50f))
                        ),
                        shape = pillShape
                    )
                    .clickable { onOpenDatePicker() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("date_range_picker_pill"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Select Date Range",
                    modifier = Modifier.size(18.dp),
                    tint = Emerald300
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = currentRange.preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald300,
                            fontSize = 11.sp
                        )
                        if (periodTotal != null) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "• ${AnalyticsEngine.formatShortRupees(periodTotal)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = com.example.ui.theme.AuroraGold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "(${currentRange.durationDays} ${if (currentRange.durationDays == 1) "day" else "days"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald100.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        }
                    }
                    Text(
                        text = dateRangeText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MintTextPrimary,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Expand date range",
                    modifier = Modifier.size(20.dp),
                    tint = Emerald200Color()
                )
            }

            // Elevated Export Pill — warm amber-gold fading into frosted crystal cyan
            val exportShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(exportShape)
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xCCF59E0B), Color(0x99FBBF24), Color(0xB838BDF8))
                        )
                    )
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.90f), Color(0xFFFDE68A).copy(alpha = 0.85f), AuroraCyan.copy(alpha = 0.90f))
                        ),
                        shape = exportShape
                    )
                    .clickable { onOpenExport() }
                    .padding(horizontal = 10.dp)
                    .testTag("direct_export_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Export Data",
                    tint = AuroraCyan,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Export",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary,
                    fontSize = 12.sp
                )
            }

            // Action Menu
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options",
                        tint = MintTextSecondary
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .background(ObsidianGlassModal)
                        .border(1.dp, BevelBorderMint, RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text("Export & Backup Options", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Emerald400, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenExport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Scan / Sync SMS Messages", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = Emerald400, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onSyncSms()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("App Permissions & Settings", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Emerald400, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            SmsSyncHelper.openAppSettings(context)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.privacy_policy_menu_label), color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Policy, contentDescription = null, tint = Emerald300, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = stringResource(R.string.sms_disclosure_read_full_policy),
                                tint = AuroraCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("menu_privacy_policy"),
                        onClick = {
                            menuExpanded = false
                            SmsSyncHelper.openPrivacyPolicy(context)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(stringResource(R.string.menu_help_support_label), color = MintTextPrimary)
                                Text(
                                    text = stringResource(R.string.help_support_email),
                                    color = AuroraCyan,
                                    fontSize = 11.sp
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = stringResource(R.string.menu_help_support_label),
                                tint = AuroraCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("menu_help_support"),
                        onClick = {
                            menuExpanded = false
                            SmsSyncHelper.openHelpEmail(context)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_delete_all_local_data), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        },
                        modifier = Modifier.testTag("menu_delete_all_local_data"),
                        onClick = {
                            menuExpanded = false
                            showDeleteConfirmDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add Examples (Demo Data)", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Emerald400, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onAddExamples()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export CSV File", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Download, contentDescription = null, tint = MintTextSecondary, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onExportCsv()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share Summary Report", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MintTextSecondary, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onExportReport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Sample Data", color = MintTextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = MintTextSecondary, modifier = Modifier.size(20.dp))
                        },
                        onClick = {
                            menuExpanded = false
                            onResetSampleData()
                        }
                    )
                }
            }
        }

        // Sleek top status indicator: "DAILY LOG • 12:00 AM – 11:59 PM • ACTIVE" with pulsing neon-cyan dot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            ActiveLogStatusPill(
                isLiveToday = isLiveToday,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = ObsidianGlassModal,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .testTag("menu_delete_confirm_dialog"),
            title = {
                Text(
                    text = stringResource(R.string.privacy_policy_delete_confirm_title),
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.privacy_policy_delete_confirm_body),
                    color = MintTextSecondary,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onClearAllData()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("menu_delete_confirm_yes_button")
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_delete_confirm_button),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("menu_delete_confirm_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_cancel_button),
                        color = MintTextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun Emerald200Color() = Emerald100.copy(alpha = 0.85f)
