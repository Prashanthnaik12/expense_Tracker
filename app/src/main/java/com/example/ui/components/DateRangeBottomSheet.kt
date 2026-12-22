package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.DateRange
import com.example.model.PresetRange
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianGlassModal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeBottomSheet(
    sheetState: SheetState,
    currentRange: DateRange,
    onDismiss: () -> Unit,
    onApplyPreset: (PresetRange) -> Unit,
    onApplyCustomRange: (Long, Long) -> Unit,
    referenceTime: Long = System.currentTimeMillis()
) {
    val zoneId = remember { AnalyticsEngine.defaultZoneId }
    val today = remember(referenceTime) { AnalyticsEngine.toLocalDate(referenceTime, zoneId) }

    var selectedPreset by remember { mutableStateOf(currentRange.preset) }
    var selectedStartLocalDate by remember {
        mutableStateOf(AnalyticsEngine.toLocalDate(currentRange.startDate, zoneId))
    }
    var selectedEndLocalDate by remember {
        mutableStateOf(AnalyticsEngine.toLocalDate(currentRange.endDate, zoneId))
    }
    var viewingMonth by remember {
        mutableStateOf(YearMonth.from(selectedEndLocalDate))
    }
    var isSelectingEnd by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianGlassModal,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 16.dp,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Select Date Range",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MintTextPrimary
                    )
                    Text(
                        text = "Filter analytics & spending trends",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close sheet", tint = MintTextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "QUICK PRESETS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Emerald300,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetRange.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            if (preset != PresetRange.CUSTOM) {
                                val range = AnalyticsEngine.computePresetDateRange(preset, referenceTime, zoneId)
                                selectedStartLocalDate = AnalyticsEngine.toLocalDate(range.startDate, zoneId)
                                selectedEndLocalDate = AnalyticsEngine.toLocalDate(range.endDate, zoneId)
                                viewingMonth = YearMonth.from(selectedEndLocalDate)
                            }
                        },
                        label = { Text(preset.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x26FFFFFF),
                            labelColor = MintTextSecondary,
                            selectedContainerColor = Color(0xCC8B5CF6),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            val durationDays = ChronoUnit.DAYS.between(selectedStartLocalDate, selectedEndLocalDate) + 1
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x26FFFFFF))
                    .border(0.9.dp, Color(0x77FFFFFF), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ACTIVE RANGE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald300,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "${selectedStartLocalDate.format(formatter)} → ${selectedEndLocalDate.format(formatter)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MintTextPrimary
                        )
                    }
                    GlassBevelBadge(color = Emerald400) {
                        Text(
                            text = "$durationDays ${if (durationDays == 1L) "day" else "days"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald300
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { viewingMonth = viewingMonth.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Month", tint = MintTextPrimary)
                }
                val monthTitleFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
                Text(
                    text = viewingMonth.format(monthTitleFormatter),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
                IconButton(
                    onClick = {
                        val next = viewingMonth.plusMonths(1)
                        if (!next.isAfter(YearMonth.from(today))) {
                            viewingMonth = next
                        }
                    },
                    enabled = viewingMonth.isBefore(YearMonth.from(today))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Month", tint = MintTextPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MintTextSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            CalendarMonthGrid(
                yearMonth = viewingMonth,
                startDate = selectedStartLocalDate,
                endDate = selectedEndLocalDate,
                maxDate = today,
                onDateClick = { date ->
                    selectedPreset = PresetRange.CUSTOM
                    if (!isSelectingEnd) {
                        selectedStartLocalDate = date
                        if (selectedEndLocalDate.isBefore(date)) {
                            selectedEndLocalDate = date
                        }
                        isSelectingEnd = true
                    } else {
                        if (date.isBefore(selectedStartLocalDate)) {
                            selectedEndLocalDate = selectedStartLocalDate
                            selectedStartLocalDate = date
                        } else {
                            selectedEndLocalDate = date
                        }
                        isSelectingEnd = false
                    }
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            Tactile3DButton(
                onClick = {
                    if (selectedPreset != PresetRange.CUSTOM) {
                        onApplyPreset(selectedPreset)
                    } else {
                        val startMillis = AnalyticsEngine.toStartOfDay(selectedStartLocalDate, zoneId)
                        val endMillis = AnalyticsEngine.toEndOfDay(selectedEndLocalDate, zoneId)
                        onApplyCustomRange(startMillis, endMillis)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_date_range_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Apply Range ($durationDays ${if (durationDays == 1L) "Day" else "Days"})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    yearMonth: YearMonth,
    startDate: LocalDate,
    endDate: LocalDate,
    maxDate: LocalDate,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    val startOffset = firstDayOfMonth.dayOfWeek.value - 1
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    Column(modifier = Modifier.fillMaxWidth()) {
        for (row in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val dayNumber = cellIndex - startOffset + 1
                    if (dayNumber in 1..daysInMonth) {
                        val cellDate = yearMonth.atDay(dayNumber)
                        CalendarDayCell(
                            date = cellDate,
                            isStart = cellDate == startDate,
                            isEnd = cellDate == endDate,
                            isInRange = cellDate.isAfter(startDate) && cellDate.isBefore(endDate),
                            isFuture = cellDate.isAfter(maxDate),
                            onClick = { if (!cellDate.isAfter(maxDate)) onDateClick(cellDate) }
                        )
                    } else {
                        Spacer(modifier = Modifier.size(38.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isStart: Boolean,
    isEnd: Boolean,
    isInRange: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit
) {
    val rangeBgColor = Emerald500.copy(alpha = 0.22f)
    val endpointBgColor = Emerald400

    val backgroundModifier = when {
        isStart && isEnd -> Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(endpointBgColor)
        isStart -> Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(topStart = 19.dp, bottomStart = 19.dp))
            .background(endpointBgColor)
        isEnd -> Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(topEnd = 19.dp, bottomEnd = 19.dp))
            .background(endpointBgColor)
        isInRange -> Modifier
            .size(38.dp)
            .background(rangeBgColor)
        else -> Modifier.size(38.dp)
    }

    val textColor = when {
        isStart || isEnd -> ObsidianDeep
        isFuture -> MintTextSecondary.copy(alpha = 0.25f)
        isInRange -> Emerald300
        else -> MintTextPrimary
    }

    Box(
        modifier = backgroundModifier.clickable(enabled = !isFuture) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = textColor,
            fontWeight = if (isStart || isEnd) FontWeight.ExtraBold else FontWeight.Normal,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
