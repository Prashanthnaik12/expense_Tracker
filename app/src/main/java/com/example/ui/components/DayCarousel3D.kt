package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.model.DaySheetSummary
import com.example.ui.theme.Amber300
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.BevelTopHighlight
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald900
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.Teal400
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * 3D floating Day Carousel / Date Picker pinned at the top of the app.
 * Groups every transaction into an exact calendar-day sheet (12:00:00 AM – 11:59:59 PM)
 * so the user can seamlessly switch between Today's live sheet and any archived previous date.
 */
@Composable
fun DayCarousel3D(
    currentDay: LocalDate,
    selectedDay: LocalDate,
    daySummaries: Map<LocalDate, DaySheetSummary>,
    onSelectDay: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviousDay: (() -> Unit)? = null,
    onNextDay: (() -> Unit)? = null,
    onExportCsv: (() -> Unit)? = null
) {
    val dates = remember(currentDay, daySummaries.keys) {
        val defaultStart = currentDay.minusDays(59)
        val earliestArchived = daySummaries.keys.minOrNull()?.takeIf { it.isBefore(currentDay) }
        val startDate = if (earliestArchived != null && earliestArchived.isBefore(defaultStart)) {
            earliestArchived
        } else {
            defaultStart
        }
        val list = mutableListOf<LocalDate>()
        var cursor = startDate
        while (!cursor.isAfter(currentDay)) {
            list.add(cursor)
            cursor = cursor.plusDays(1)
        }
        list
    }

    val selectedIndex = remember(dates, selectedDay) {
        dates.indexOf(selectedDay).takeIf { it >= 0 } ?: (dates.size - 1).coerceAtLeast(0)
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0)
    )

    // Scroll smoothly whenever the selected day changes (including midnight rollover or Today jump)
    LaunchedEffect(selectedIndex, dates.size) {
        val target = selectedIndex.coerceIn(0, (dates.size - 1).coerceAtLeast(0))
        val layoutInfo = listState.layoutInfo
        val itemSizePx = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
        val viewportWidth = layoutInfo.viewportSize.width
        val centerOffset = if (viewportWidth > 0 && itemSizePx > 0) {
            -((viewportWidth - itemSizePx) / 2)
        } else {
            0
        }
        listState.animateScrollToItem(index = target, scrollOffset = centerOffset)
    }

    val isViewingToday = selectedDay == currentDay
    val isViewingYesterday = selectedDay == currentDay.minusDays(1)
    val canGoNext = selectedDay.isBefore(currentDay)
    val activeSummary = daySummaries[selectedDay]
    val isSelectedFrozen = !isViewingToday || (activeSummary?.isFrozen == true)
    val shortDateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }
    val fullDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val density = LocalDensity.current

    val activeTitleText = when {
        isViewingToday -> "Today"
        isViewingYesterday -> "Yesterday"
        else -> selectedDay.format(shortDateFmt)
    }
    val activeSubtitleText = when {
        isViewingToday -> "${selectedDay.format(fullDateFmt)} • Live"
        isSelectedFrozen -> "${selectedDay.format(fullDateFmt)} • Frozen Archive"
        else -> selectedDay.format(fullDateFmt)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp)
            .testTag("day_carousel_3d"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 3D Day-Switcher Control Bar: [ < ]  [ Today / Date ]  [ > ]  [ Export CSV ]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavArrowButton3D(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous day",
                enabled = true,
                onClick = { onPreviousDay?.invoke() ?: onSelectDay(selectedDay.minusDays(1)) },
                modifier = Modifier.testTag("carousel_prev_day_btn")
            )

            // Central 3D Day Readout Pill showing "Today" (or selected archived date)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                if (isViewingToday) {
                                    listOf(Color(0x99EC4899), Color(0x668B5CF6), Color(0x8822D3EE))
                                } else {
                                    listOf(Color(0x55FBBF24), Color(0x33A78BFA), Color(0x4422D3EE))
                                }
                            )
                        )
                        .border(
                            width = 1.25.dp,
                            brush = Brush.linearGradient(
                                if (isViewingToday) {
                                    listOf(Color.White.copy(alpha = 0.95f), Color(0xFFF0ABFC).copy(alpha = 0.90f), Color(0xFF67E8F9).copy(alpha = 0.95f))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.86f), Color(0xFFFCD34D).copy(alpha = 0.78f), Color(0xFF67E8F9).copy(alpha = 0.75f))
                                }
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                if (isViewingToday) onOpenCalendar() else onJumpToToday()
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("carousel_active_day_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSelectedFrozen) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Frozen archived day",
                            tint = AuroraGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(AuroraCyan, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeTitleText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isViewingToday) MintTextPrimary else Amber300,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val txCount = activeSummary?.count ?: 0
                            if (txCount > 0) {
                                Text(
                                    text = "• ${AnalyticsEngine.formatShortRupees(activeSummary?.total ?: 0.0)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isViewingToday) AuroraCyan else Amber300,
                                    fontSize = 10.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = activeSubtitleText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MintTextSecondary.copy(alpha = 0.85f),
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            NavArrowButton3D(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next day",
                enabled = canGoNext,
                onClick = {
                    if (canGoNext) {
                        onNextDay?.invoke() ?: onSelectDay(selectedDay.plusDays(1))
                    }
                },
                modifier = Modifier.testTag("carousel_next_day_btn")
            )

            // Tactile 3D Export CSV Button right beside the day switcher
            if (onExportCsv != null) {
                CarouselExportCsvButton3D(
                    onClick = onExportCsv,
                    modifier = Modifier.testTag("carousel_export_csv_btn")
                )
            }
        }

        // Horizontal 3D Day Tiles + Pinned Calendar Picker Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) {
                itemsIndexed(
                    items = dates,
                    key = { _, date -> date.toEpochDay() }
                ) { index, date ->
                    val summary = daySummaries[date]
                    val isSelected = date == selectedDay
                    val isToday = date == currentDay

                    val distanceFraction by remember(index) {
                        derivedStateOf {
                            val layoutInfo = listState.layoutInfo
                            val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            if (info == null || viewportCenter <= 0f) {
                                0f
                            } else {
                                val itemCenter = info.offset + info.size / 2f
                                ((itemCenter - viewportCenter) / viewportCenter).coerceIn(-1f, 1f)
                            }
                        }
                    }

                    DayTile3D(
                        date = date,
                        summary = summary,
                        isSelected = isSelected,
                        isToday = isToday,
                        isFrozen = !isToday || (summary?.isFrozen == true),
                        tiltFraction = distanceFraction,
                        densityValue = density.density,
                        onClick = { onSelectDay(date) }
                    )
                }
            }

            // Pinned Calendar Jump Button (48.dp+ touch target)
            CalendarJumpButton3D(
                onClick = onOpenCalendar,
                modifier = Modifier.testTag("carousel_open_calendar_btn")
            )
        }

        // Compact quick-jump strip when inspecting a frozen archived day
        if (!isViewingToday) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0x2EFBBF24), Color(0x1EA78BFA), Color(0x2667E8F9))
                        )
                    )
                    .border(
                        width = 1.0.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.78f), Color(0xFFFCD34D).copy(alpha = 0.65f), Color(0xFF67E8F9).copy(alpha = 0.65f))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AuroraGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Archived & Frozen at 12:00 AM • Read-only snapshot",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MintTextPrimary,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            brush = Brush.verticalGradient(listOf(Emerald400, Emerald600))
                        )
                        .border(0.8.dp, Emerald200.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onJumpToToday
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("carousel_jump_today_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTile3D(
    date: LocalDate,
    summary: DaySheetSummary?,
    isSelected: Boolean,
    isToday: Boolean,
    isFrozen: Boolean,
    tiltFraction: Float,
    densityValue: Float,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depthHeight = if (isSelected) 4.dp else 3.dp
    val faceOffsetY by animateDpAsState(
        targetValue = if (isPressed) depthHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "day_tile_depress"
    )
    val baseColor by animateColorAsState(
        targetValue = if (isSelected) Color(0x338B5CF6) else Color.Transparent,
        label = "day_tile_base"
    )

    val dayOfWeek = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())).uppercase(Locale.getDefault())
    }
    val dayNumber = remember(date) { date.dayOfMonth.toString() }
    val monthShort = remember(date) {
        date.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase(Locale.getDefault())
    }
    val hasSpend = (summary?.total ?: 0.0) > 0.0
    val tileShape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp)

    val scale = 1f - (abs(tiltFraction) * 0.07f).coerceAtMost(0.08f)
    val rotY = (-tiltFraction * 14f).coerceIn(-16f, 16f)

    val accessibilityLabel = buildString {
        if (isToday) append("Today, ")
        append(date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())))
        if (hasSpend) {
            append(", spent ${AnalyticsEngine.formatShortRupees(summary?.total ?: 0.0)}")
        } else {
            append(", zero spend")
        }
        if (isSelected) append(", selected")
    }

    val floatY by animateDpAsState(
        targetValue = if (isSelected) (-3).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "day_tile_float"
    )

    Box(
        modifier = Modifier
            .width(62.dp)
            .height(78.dp)
            .offset(y = floatY)
            .graphicsLayer {
                rotationY = rotY
                scaleX = if (isSelected) 1.06f else scale
                scaleY = if (isSelected) 1.06f else scale
                cameraDistance = 12f * densityValue
            }
            .drawWithCache {
                val r = 16.dp.toPx()
                val glowBrush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xAA67E8F9), Color(0xBBF0ABFC), Color.Transparent)
                )
                val lipStroke = Stroke(width = 1.1.dp.toPx())
                val lipBrush = Brush.verticalGradient(
                    listOf(Color(0x6667E8F9), Color(0x888B5CF6))
                )
                onDrawBehind {
                    if (isSelected) {
                        // Soft ambient neon floor reflection under floating selected day tile
                        drawOval(
                            brush = glowBrush,
                            topLeft = Offset(size.width * 0.08f, size.height - 5.dp.toPx()),
                            size = Size(size.width * 0.84f, 10.dp.toPx())
                        )
                        // Extruded rear 3D neon acrylic thickness lip
                        drawRoundRect(
                            color = Color(0x553B1D80),
                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width, size.height - 3.dp.toPx()),
                            cornerRadius = CornerRadius(r, r)
                        )
                        drawRoundRect(
                            brush = lipBrush,
                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width, size.height - 3.dp.toPx()),
                            cornerRadius = CornerRadius(r, r),
                            style = lipStroke
                        )
                    }
                }
            }
            .clip(tileShape)
            .background(baseColor)
            .semantics { contentDescription = accessibilityLabel }
            .testTag("day_tile_$date")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp - depthHeight)
                .offset(y = faceOffsetY)
                .clip(tileShape)
                .background(
                    brush = when {
                        isSelected -> Brush.linearGradient(
                            listOf(
                                Color(0xB867E8F9),
                                Color(0x9960A5FA),
                                Color(0x998B5CF6),
                                Color(0x99E879F9)
                            )
                        )
                        hasSpend -> Brush.verticalGradient(
                            listOf(Color(0x1EFFFFFF), Color(0x0DE6F2FF), Color(0x12A78BFA))
                        )
                        else -> Brush.verticalGradient(
                            listOf(Color(0x18FFFFFF), Color(0x09E6F2FF), Color(0x0EFFFFFF))
                        )
                    }
                )
                .border(
                    border = BorderStroke(
                        width = if (isSelected) 1.65.dp else 1.1.dp,
                        brush = Brush.linearGradient(
                            when {
                                isSelected -> listOf(Color.White, Color(0xFF67E8F9), Color(0xFFF0ABFC), Color.White)
                                isToday -> listOf(Color.White.copy(alpha = 0.92f), Color(0xFF67E8F9).copy(alpha = 0.80f), Color(0xFFA78BFA).copy(alpha = 0.72f))
                                hasSpend -> listOf(Color.White.copy(alpha = 0.82f), Color(0xFFA78BFA).copy(alpha = 0.58f), Color(0xFF67E8F9).copy(alpha = 0.55f))
                                else -> listOf(Color.White.copy(alpha = 0.72f), Color(0x66A78BFA), Color(0x5567E8F9))
                            }
                        )
                    ),
                    shape = tileShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = if (isSelected) Color.White.copy(alpha = 0.35f) else Emerald400.copy(alpha = 0.3f)),
                    role = Role.Tab,
                    onClick = onClick
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Day of Week (or TODAY tag / tiny lock dot on frozen days with spends)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isToday && !isSelected) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(AuroraCyan, CircleShape)
                    )
                } else if (isFrozen && hasSpend && !isSelected) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AuroraGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(8.dp)
                    )
                }
                Text(
                    text = if (isToday) "TDY" else dayOfWeek,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        isSelected -> Color.White
                        isToday -> Color.White
                        else -> MintTextSecondary
                    },
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1
                )
            }

            // Crisp White 3D Day Number + Month
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 18.sp,
                    lineHeight = 19.sp
                )
                Text(
                    text = monthShort,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) Color.White.copy(alpha = 0.90f) else MintTextSecondary.copy(alpha = 0.85f),
                    fontSize = 8.sp,
                    letterSpacing = 0.5.sp
                )
            }

            // Spend badge / zero dot
            if (hasSpend) {
                Text(
                    text = AnalyticsEngine.formatShortRupees(summary?.total ?: 0.0),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) Color.White.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.22f)
                        )
                )
            }
        }
    }
}

@Composable
private fun CalendarJumpButton3D(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressY by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "cal_btn_depress"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .width(48.dp)
            .height(74.dp)
            .clip(shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .offset(y = depressY)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x1CFFFFFF), Color(0x0BFFFFFF))
                    )
                )
                .border(
                    border = BorderStroke(
                        width = 1.1.dp,
                        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color(0xFF67E8F9).copy(alpha = 0.68f), Color(0xFFA78BFA).copy(alpha = 0.60f)))
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Emerald400.copy(alpha = 0.3f)),
                    role = Role.Button,
                    onClick = onClick
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = "Open full calendar date picker",
                tint = Emerald300,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "ALL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MintTextSecondary,
                fontSize = 8.sp,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun NavArrowButton3D(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressY by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "nav_arrow_depress"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 48.dp)
                .offset(y = depressY)
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        if (enabled) listOf(Color(0x1EFFFFFF), Color(0x0BFFFFFF))
                        else listOf(Color(0x0EFFFFFF), Color(0x06FFFFFF))
                    )
                )
                .border(
                    border = BorderStroke(
                        width = 1.1.dp,
                        brush = Brush.linearGradient(
                            if (enabled) listOf(Color.White.copy(alpha = 0.85f), Color(0xFF67E8F9).copy(alpha = 0.65f), Color(0xFFA78BFA).copy(alpha = 0.58f))
                            else listOf(Color(0x33FFFFFF), Color.Transparent)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = AuroraCyan.copy(alpha = 0.3f)),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) AuroraCyan else MintTextSecondary.copy(alpha = 0.32f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun CarouselExportCsvButton3D(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressY by animateDpAsState(
        targetValue = if (isPressed) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "carousel_csv_depress"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .offset(y = depressY)
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0x2A67E8F9), Color(0x1AFFFFFF), Color(0x22A78BFA))
                    )
                )
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.92f), Color(0xFF67E8F9).copy(alpha = 0.85f), Color(0xFFF0ABFC).copy(alpha = 0.78f))
                    ),
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = AuroraCyan.copy(alpha = 0.3f)),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Export CSV for selected day",
                tint = AuroraCyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Export\nCSV",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MintTextPrimary,
                fontSize = 8.5.sp,
                lineHeight = 9.5.sp
            )
        }
    }
}
