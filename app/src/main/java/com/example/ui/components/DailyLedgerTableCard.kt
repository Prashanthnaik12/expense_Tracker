package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalyticsEngine
import com.example.engine.DailyLedgerHelper
import com.example.engine.DailyLedgerRow
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.service.SmsSyncHelper
import com.example.service.UpiParserService
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber700
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Indigo500
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.Teal400
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ColSnWidth: Dp = 38.dp
private val ColDateTimeWidth: Dp = 78.dp
private val ColAmountWidth: Dp = 88.dp
private val ColMerchantWidth: Dp = 172.dp
private val ColUpiAppWidth: Dp = 104.dp

/**
 * Obsidian Vault Signature 3D Daily Ledger Slab:
 * - Frosted dark glass slab with subtle 3D perspective tilt & extruded bottom lip
 * - JetBrains Mono tabular numerals for SN, Date & Time, and ₹ amounts
 * - High-value spends tinted soft Coral (#F43F5E)
 * - Auto-generated category icon badge beside Merchant Name
 * - Glossy 3D brand-tinted UPI App badges (GPay blue, PhonePe purple, Paytm cyan, BHIM emerald)
 * - Glowing emerald-and-gold 3D footer bar pulsing live when a new transaction is logged
 */
@Composable
fun DailyLedgerTableCard(
    date: LocalDate,
    transactions: List<TransactionItem>,
    onTransactionClick: (TransactionItem) -> Unit,
    modifier: Modifier = Modifier,
    isToday: Boolean = false,
    isFrozen: Boolean = false,
    maxBodyHeight: Dp = 360.dp,
    titleOverride: String? = null,
    onExportDay: (() -> Unit)? = null,
    transactionType: TransactionType = TransactionType.DEBIT
) {
    val isCredit = transactionType == TransactionType.CREDIT
    val ledger = remember(date, transactions, transactionType) {
        DailyLedgerHelper.buildDailyLedger(date, transactions, transactionType = transactionType)
    }
    val dateLabelFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val headerTitle = titleOverride ?: if (isCredit) {
        if (isToday) {
            "Received Money (${date.format(dateLabelFmt)})"
        } else {
            "Received • ${date.format(dateLabelFmt)}"
        }
    } else {
        if (isToday) {
            "Today's Vault Ledger (${date.format(dateLabelFmt)})"
        } else {
            "Vault Ledger • ${date.format(dateLabelFmt)}"
        }
    }
    val horizontalScrollState = rememberScrollState()
    val bodyScrollState = rememberScrollState()
    val slabShape = RoundedCornerShape(24.dp)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifListener by remember {
        mutableStateOf(SmsSyncHelper.hasNotificationListenerPermission(context))
    }
    LaunchedEffect(Unit) {
        hasNotifListener = SmsSyncHelper.hasNotificationListenerPermission(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifListener = SmsSyncHelper.hasNotificationListenerPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasGenericUpiRow = remember(ledger.rows) {
        ledger.rows.any { it.upiApp.equals("UPI", ignoreCase = true) }
    }
    val showNotifTipBanner = !hasNotifListener && (ledger.rows.isEmpty() || hasGenericUpiRow)

    // Trigger subtle pulse animation whenever a new transaction changes the count or total
    val totalPulseScale = remember { Animatable(1f) }
    val totalPulseGlow = remember { Animatable(0.32f) }
    var lastObservedCount by remember(date) { mutableStateOf(ledger.rows.size) }
    var lastObservedTotal by remember(date) { mutableStateOf(ledger.totalAmount) }

    LaunchedEffect(ledger.rows.size, ledger.totalAmount) {
        if (ledger.rows.size != lastObservedCount || ledger.totalAmount != lastObservedTotal) {
            lastObservedCount = ledger.rows.size
            lastObservedTotal = ledger.totalAmount
            totalPulseScale.snapTo(1.035f)
            totalPulseGlow.snapTo(0.85f)
            totalPulseScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
            totalPulseGlow.animateTo(
                targetValue = 0.32f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Physical extruded 3D slab wall beneath the card
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 4.dp)
                .clip(slabShape)
                .background(Color(0x6604060C))
                .border(0.8.dp, Color(0xFF67E8F9).copy(alpha = 0.35f), slabShape)
        )

        Glass3DCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(if (isCredit) "received_ledger_table_card" else "daily_ledger_table_card"),
            shape = slabShape,
            elevation = 14.dp,
            accentGlow = if (isCredit) AuroraCyan else Color(0xFFA78BFA),
            glowIntensity = 0.18f,
            enableTilt = true,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header with title, count, and tactile 3D Export button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0x30A78BFA),
                                    Color(0x2067E8F9),
                                    Color(0x24151B2B)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Emerald500.copy(alpha = 0.28f), Emerald900.copy(alpha = 0.45f))
                                    )
                                )
                                .border(1.dp, SpecularWhite, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.TableChart,
                                contentDescription = if (isCredit) "Received Money Ledger Table" else "Obsidian Vault Daily Ledger Table",
                                tint = Emerald300,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isFrozen && !isToday) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Frozen archive",
                                        tint = Amber300,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                Text(
                                    text = if (isFrozen && !isToday) {
                                        "12:00 AM – 11:59 PM • FROZEN • ${ledger.rows.size} ${if (ledger.rows.size == 1) "entry" else "entries"}"
                                    } else {
                                        "12:00 AM – 11:59 PM • ${ledger.rows.size} ${if (ledger.rows.size == 1) "entry" else "entries"}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isFrozen && !isToday) Amber300 else MintTextSecondary,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 3D Export Button (one-tap .csv for this exact day)
                    if (onExportDay != null) {
                        val btnShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    role = Role.Button,
                                    onClick = onExportDay
                                )
                                .testTag("ledger_card_export_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = btnShape,
                                        ambientColor = Color.Black,
                                        spotColor = Emerald500.copy(alpha = 0.55f)
                                    )
                                    .clip(btnShape)
                                    .background(Color(0x66060911))
                                    .padding(bottom = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(btnShape)
                                        .background(
                                            brush = Brush.verticalGradient(listOf(Emerald400, Emerald600))
                                        )
                                        .border(
                                            width = 0.9.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.85f), Emerald700.copy(alpha = 0.6f))
                                            ),
                                            shape = btnShape
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Export this day's ledger CSV",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Export CSV",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    } else {
                        GlassBevelBadge(color = Teal400) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwipeRight,
                                    contentDescription = null,
                                    tint = Teal400,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "5 cols",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald100,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                // Specular emerald divider line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SpecularWhite, Emerald400.copy(alpha = 0.45f), Amber500.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )
                )

                if (showNotifTipBanner) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0x36FBBF24), Color(0x28A78BFA), Color(0x2C22D3EE))
                                )
                            )
                            .border(0.6.dp, Color(0x66FFFFFF))
                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("ledger_notif_capture_tip_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x33FBBF24))
                                .border(0.8.dp, Color(0x99FFFFFF), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Notification capture tip",
                                tint = Amber300,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Bank SMS often omits PhonePe/GPay. Turn on Notification Capture to auto-tag the exact app (or tap a row to edit).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintTextPrimary,
                            fontSize = 10.sp,
                            lineHeight = 13.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        val enableShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClick = { SmsSyncHelper.openNotificationListenerSettings(context) }
                                )
                                .padding(horizontal = 2.dp)
                                .testTag("ledger_enable_notif_capture_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                modifier = Modifier
                                    .clip(enableShape)
                                    .background(
                                        brush = Brush.verticalGradient(listOf(Emerald400, Emerald600))
                                    )
                                    .border(0.9.dp, Color.White.copy(alpha = 0.85f), enableShape)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Unified 5-column ledger table: swipe completely left-to-right across all columns
                // with zero middle split, seam line, or scrollbar control bar clipping merchant names.
                val tableWidth = ColSnWidth + ColDateTimeWidth + ColAmountWidth + ColMerchantWidth + ColUpiAppWidth + 28.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScrollState)
                ) {
                    Column(modifier = Modifier.width(tableWidth)) {
                        // Exact 5-Column Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0x36FFFFFF), Color(0x28A78BFA), Color(0x2C22D3EE))
                                    )
                                )
                                .border(0.6.dp, Color(0x55FFFFFF))
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .testTag("daily_ledger_header_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeaderCell(text = "SN", width = ColSnWidth, textAlign = TextAlign.Center)
                            HeaderCell(text = "Date &\nTime", width = ColDateTimeWidth, textAlign = TextAlign.Start)
                            HeaderCell(
                                text = if (isCredit) "Amount\n(+₹)" else "Transaction\nAmount",
                                width = ColAmountWidth,
                                textAlign = TextAlign.End
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            HeaderCell(
                                text = if (isCredit) "Sender / Source" else "Merchant Name",
                                width = ColMerchantWidth,
                                textAlign = TextAlign.Start
                            )
                            HeaderCell(
                                text = if (isCredit) "Received\nVia" else "Sent From",
                                width = ColUpiAppWidth,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (ledger.rows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x33080C16))
                                    .padding(vertical = 24.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = if (isCredit) "No received money for this day" else "Vault sheet is empty for this day",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MintTextPrimary
                                    )
                                    Text(
                                        text = if (isCredit) {
                                            "Credits, refunds, cashbacks, and deposits between 12:00 AM – 11:59 PM appear here starting at SN #1."
                                        } else {
                                            "Transactions logged between 12:00 AM – 11:59 PM appear here starting at SN #1."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = maxBodyHeight)
                                    .verticalScroll(bodyScrollState)
                            ) {
                                ledger.rows.forEachIndexed { idx, row ->
                                    val isHighValue = !isCredit && (
                                        row.amount >= 1000.0 ||
                                            (ledger.rows.size > 1 && ledger.totalAmount > 0.0 && (row.amount / ledger.totalAmount) >= 0.35)
                                        )
                                    DailyLedgerDataRow(
                                        row = row,
                                        isStriped = idx % 2 == 1,
                                        isHighValue = isHighValue,
                                        isCredit = isCredit,
                                        onClick = { onTransactionClick(row.transaction) }
                                    )
                                    if (idx < ledger.rows.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(0.6.dp)
                                                .background(Color(0x18FFFFFF))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned Luminous Embossed 3D Bottom Footer ("Total Amount = ₹[sum]" in Neon Turquoise & Molten Gold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x66060911))
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                        .testTag("daily_ledger_footer_row")
                ) {
                    val footerShape = RoundedCornerShape(15.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = totalPulseScale.value
                                scaleY = totalPulseScale.value
                            }
                            .drawBehind {
                                // Luminous molten-gold & neon-turquoise outer halo
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            AuroraCyan.copy(alpha = totalPulseGlow.value * 0.95f),
                                            AuroraGold.copy(alpha = totalPulseGlow.value * 0.90f)
                                        )
                                    ),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(17.dp.toPx())
                                )
                            }
                    ) {
                        // Deep embossed 3D bottom lip
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(y = 3.5.dp)
                                .clip(footerShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0x88312E81), Color(0x884C1D95), Color(0x880E7490))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(footerShape)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            Color(0x4867E8F9),
                                            Color(0x48A78BFA),
                                            Color(0x48FBBF24)
                                        )
                                    )
                                )
                                .drawBehind {
                                    // Crisp embossed top specular light bevel
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                AuroraCyan.copy(alpha = 0.85f),
                                                Color.White.copy(alpha = 0.65f),
                                                AuroraGold.copy(alpha = 0.90f)
                                            )
                                        ),
                                        start = Offset(14.dp.toPx(), 1.dp.toPx()),
                                        end = Offset(size.width - 14.dp.toPx(), 1.dp.toPx()),
                                        strokeWidth = 1.4.dp.toPx()
                                    )
                                }
                                .border(
                                    border = BorderStroke(
                                        width = 1.2.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                AuroraCyan.copy(alpha = 0.90f),
                                                SpecularWhite,
                                                AuroraGold.copy(alpha = 0.92f)
                                            )
                                        )
                                    ),
                                    shape = footerShape
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(listOf(Color.White, AuroraCyan, AuroraGold))
                                        )
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.testTag("daily_ledger_total_text")
                                ) {
                                    Text(
                                        text = if (isCredit) "Total Received = " else "Total Amount = ",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AuroraCyan,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isCredit) {
                                            "+${DailyLedgerHelper.formatLedgerAmount(ledger.totalAmount)}"
                                        } else {
                                            DailyLedgerHelper.formatLedgerAmount(ledger.totalAmount)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isCredit) AuroraCyan else AuroraGold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ObsidianDeep.copy(alpha = 0.55f))
                                    .border(
                                        0.9.dp,
                                        Brush.horizontalGradient(listOf(AuroraCyan.copy(alpha = 0.6f), AuroraGold.copy(alpha = 0.7f))),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isToday) "TODAY" else date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())).uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AuroraGold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    text: String,
    width: Dp,
    textAlign: TextAlign
) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Emerald300,
        fontSize = 8.5.sp,
        lineHeight = 10.sp,
        letterSpacing = 0.5.sp,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 3.dp)
    )
}

@Composable
private fun DailyLedgerDataRow(
    row: DailyLedgerRow,
    isStriped: Boolean,
    isHighValue: Boolean,
    isCredit: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isHovered by remember { mutableStateOf(false) }
    val isActive = isHovered || isPressed

    val rowBg by animateColorAsState(
        targetValue = when {
            isActive -> Color(0x40A78BFA)
            isStriped -> Color(0x1CFFFFFF)
            else -> Color(0x10FFFFFF)
        },
        label = "ledger_row_bg"
    )
    val liftY by animateDpAsState(
        targetValue = if (isHovered) (-1.5).dp else if (isPressed) 1.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "ledger_row_lift"
    )
    val rowScale by animateFloatAsState(
        targetValue = if (isPressed) 0.992f else if (isHovered) 1.004f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "ledger_row_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp) // >= 48.dp touch target & pixel-locked height across pinned + scrollable halves
            .offset(y = liftY)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isHovered = true
                            PointerEventType.Exit -> isHovered = false
                        }
                    }
                }
            }
            .background(rowBg)
            .then(
                if (isActive) {
                    Modifier.border(0.8.dp, Emerald400.copy(alpha = 0.35f))
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Emerald400.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp)
            .testTag("daily_ledger_row_${row.sn}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. SN inside a recessed 3D circular pill (JetBrains Mono)
        Box(
            modifier = Modifier.width(ColSnWidth),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x55FFFFFF), Color(0x44A78BFA))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0x66000000), SpecularWhite, Emerald400.copy(alpha = 0.35f))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = row.sn.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Emerald300,
                    fontSize = 10.5.sp
                )
            }
        }

        // 2. Date & Time in crisp tabular monospace ("10:24 AM" prominent, "22 Dec" subtle caption)
        Column(
            modifier = Modifier
                .width(ColDateTimeWidth)
                .padding(horizontal = 3.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = row.timeOnlyText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MintTextPrimary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (row.dateOnlyText.isNotBlank()) {
                Text(
                    text = row.dateOnlyText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MintTextSecondary.copy(alpha = 0.72f),
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 3. Transaction Amount bolded in ₹ INR + always-visible compact UPI App badge underneath
        Column(
            modifier = Modifier
                .width(ColAmountWidth)
                .padding(horizontal = 3.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (isCredit) {
                    "+${DailyLedgerHelper.formatLedgerAmount(row.amount)}"
                } else {
                    DailyLedgerHelper.formatLedgerAmount(row.amount)
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    isCredit -> AuroraCyan
                    isHighValue -> Rose500
                    else -> MintTextPrimary
                },
                fontSize = 12.5.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            UpiApp3DPillBadge(
                label = row.upiApp,
                compact = true,
                modifier = Modifier.testTag("daily_ledger_pinned_upi_badge_${row.sn}")
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // 4. Merchant Name (or Sender / Source for credits) with auto-generated 3D icon badge — never clipped
        val iconColor = if (isCredit) AuroraCyan else row.transaction.category.color
        Row(
            modifier = Modifier
                .width(ColMerchantWidth)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                iconColor.copy(alpha = 0.28f),
                                iconColor.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            listOf(SpecularWhite, iconColor.copy(alpha = 0.35f))
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Default.ArrowDownward else row.transaction.category.icon,
                    contentDescription = if (isCredit) "Received money" else row.transaction.category.displayName,
                    tint = iconColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Column {
                Text(
                    text = row.merchantName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MintTextPrimary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCredit) {
                    val subtype = remember(row.merchantName, row.transaction.notes) {
                        UpiParserService.inferCreditSubtype(row.merchantName, row.transaction.notes)
                    }
                    Text(
                        text = subtype,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AuroraCyan.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. UPI App — Glossy 3D brand-tinted badge
        Box(
            modifier = Modifier.width(ColUpiAppWidth),
            contentAlignment = Alignment.Center
        ) {
            UpiApp3DPillBadge(
                label = row.upiApp,
                modifier = Modifier.testTag("daily_ledger_upi_badge_${row.sn}")
            )
        }
    }
}

private data class BadgePalette(
    val faceTop: Color,
    val faceBottom: Color,
    val depthLip: Color,
    val borderTop: Color,
    val textColor: Color
)

@Composable
fun UpiApp3DPillBadge(
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = remember(label) {
        when (label.lowercase(Locale.ROOT)) {
            "gpay", "google pay" -> BadgePalette(
                faceTop = Color(0xFF3B82F6),
                faceBottom = Color(0xFF1D4ED8),
                depthLip = Color(0xFF1E3A8A),
                borderTop = Color(0xFFBFDBFE),
                textColor = Color.White
            )
            "phonepe" -> BadgePalette(
                faceTop = Color(0xFF8B5CF6),
                faceBottom = Color(0xFF5B21B6),
                depthLip = Color(0xFF3B0764),
                borderTop = Color(0xFFDDD6FE),
                textColor = Color.White
            )
            "paytm", "paytm upi" -> BadgePalette(
                faceTop = Cyan500,
                faceBottom = Color(0xFF0E7490),
                depthLip = Color(0xFF164E63),
                borderTop = Color(0xFFCFFAFE),
                textColor = Color.White
            )
            // BHIM styled in vibrant Aurora Turquoise/Emerald
            "bhim", "bhim upi" -> BadgePalette(
                faceTop = Color(0xFF34D399),
                faceBottom = Color(0xFF059669),
                depthLip = Color(0xFF065F46),
                borderTop = Color(0xFFA7F3D0),
                textColor = ObsidianDeep
            )
            "amazon pay" -> BadgePalette(
                faceTop = Amber500,
                faceBottom = Amber700,
                depthLip = Color(0xFF78350F),
                borderTop = Amber300,
                textColor = ObsidianDeep
            )
            "cred", "cred upi" -> BadgePalette(
                faceTop = Color(0xFFE2E8F0),
                faceBottom = Color(0xFF94A3B8),
                depthLip = Color(0xFF475569),
                borderTop = Color.White,
                textColor = ObsidianDeep
            )
            "whatsapp", "whatsapp pay" -> BadgePalette(
                faceTop = Color(0xFF22C55E),
                faceBottom = Color(0xFF15803D),
                depthLip = Color(0xFF14532D),
                borderTop = Color(0xFFBBF7D0),
                textColor = Color.White
            )
            "mobikwik" -> BadgePalette(
                faceTop = Color(0xFF0EA5E9),
                faceBottom = Color(0xFF0369A1),
                depthLip = Color(0xFF0C4A6E),
                borderTop = Color(0xFFBAE6FD),
                textColor = Color.White
            )
            "slice" -> BadgePalette(
                faceTop = Color(0xFFA855F7),
                faceBottom = Color(0xFFDB2777),
                depthLip = Color(0xFF831843),
                borderTop = Color(0xFFFBCFE8),
                textColor = Color.White
            )
            "super.money" -> BadgePalette(
                faceTop = Color(0xFF38BDF8),
                faceBottom = Color(0xFF2563EB),
                depthLip = Color(0xFF1E3A8A),
                borderTop = Color(0xFFBAE6FD),
                textColor = Color.White
            )
            "fampay", "pop upi" -> BadgePalette(
                faceTop = Color(0xFFFACC15),
                faceBottom = Color(0xFFCA8A04),
                depthLip = Color(0xFF713F12),
                borderTop = Color(0xFFFEF08A),
                textColor = ObsidianDeep
            )
            "tata neu" -> BadgePalette(
                faceTop = Color(0xFFC026D3),
                faceBottom = Color(0xFF7E22CE),
                depthLip = Color(0xFF581C87),
                borderTop = Color(0xFFF5D0FE),
                textColor = Color.White
            )
            "airtel pay" -> BadgePalette(
                faceTop = Color(0xFFEF4444),
                faceBottom = Color(0xFFB91C1C),
                depthLip = Color(0xFF7F1D1D),
                borderTop = Color(0xFFFECACA),
                textColor = Color.White
            )
            "freecharge" -> BadgePalette(
                faceTop = Color(0xFFFB923C),
                faceBottom = Color(0xFFEA580C),
                depthLip = Color(0xFF7C2D12),
                borderTop = Color(0xFFFED7AA),
                textColor = Color.White
            )
            "jiopay" -> BadgePalette(
                faceTop = Color(0xFF2563EB),
                faceBottom = Color(0xFF1E40AF),
                depthLip = Color(0xFF1E3A8A),
                borderTop = Color(0xFF93C5FD),
                textColor = Color.White
            )
            "navi", "navi upi" -> BadgePalette(
                faceTop = Color(0xFF2DD4BF),
                faceBottom = Color(0xFF4F46E5),
                depthLip = Color(0xFF312E81),
                borderTop = Color(0xFF99F6E4),
                textColor = Color.White
            )
            "jupiter" -> BadgePalette(
                faceTop = Color(0xFFFB7185),
                faceBottom = Color(0xFFE11D48),
                depthLip = Color(0xFF881337),
                borderTop = Color(0xFFFECDD3),
                textColor = Color.White
            )
            "fi money" -> BadgePalette(
                faceTop = Color(0xFF14B8A6),
                faceBottom = Color(0xFF0F766E),
                depthLip = Color(0xFF134E4A),
                borderTop = Color(0xFF99F6E4),
                textColor = Color.White
            )
            "groww pay" -> BadgePalette(
                faceTop = Color(0xFF00D09C),
                faceBottom = Color(0xFF059669),
                depthLip = Color(0xFF064E3B),
                borderTop = Color(0xFFA7F3D0),
                textColor = ObsidianDeep
            )
            "payzapp" -> BadgePalette(
                faceTop = Color(0xFF38BDF8),
                faceBottom = Color(0xFF1D4ED8),
                depthLip = Color(0xFF1E3A8A),
                borderTop = Color(0xFFBAE6FD),
                textColor = Color.White
            )
            "samsung pay" -> BadgePalette(
                faceTop = Color(0xFF60A5FA),
                faceBottom = Color(0xFF1E40AF),
                depthLip = Color(0xFF172554),
                borderTop = Color(0xFFBFDBFE),
                textColor = Color.White
            )
            "bharatpe" -> BadgePalette(
                faceTop = Color(0xFF2DD4BF),
                faceBottom = Color(0xFF0F766E),
                depthLip = Color(0xFF115E59),
                borderTop = Color(0xFF99F6E4),
                textColor = ObsidianDeep
            )
            "canara ai1", "vyom upi", "bob world", "pnb one", "bhim sbi pay", "idfc first",
            "imobile pay", "hdfc bank", "yono sbi", "axis mobile", "kotak811" -> BadgePalette(
                faceTop = Color(0xFF6366F1),
                faceBottom = Color(0xFF4338CA),
                depthLip = Color(0xFF312E81),
                borderTop = Color(0xFFC7D2FE),
                textColor = Color.White
            )
            "cash" -> BadgePalette(
                faceTop = Teal400,
                faceBottom = Color(0xFF6D28D9),
                depthLip = Color(0xFF3B0764),
                borderTop = Color(0xFFEDE9FE),
                textColor = Color.White
            )
            "credit card", "debit card" -> BadgePalette(
                faceTop = Indigo500,
                faceBottom = Color(0xFF4338CA),
                depthLip = Color(0xFF312E81),
                borderTop = Color(0xFFA5B4FC),
                textColor = Color.White
            )
            "net banking" -> BadgePalette(
                faceTop = Rose400,
                faceBottom = Color(0xFFBE123C),
                depthLip = Color(0xFF881337),
                borderTop = Color(0xFFFECDD3),
                textColor = Color.White
            )
            "upi" -> BadgePalette(
                faceTop = Color(0xFF334155),
                faceBottom = Color(0xFF1E293B),
                depthLip = Color(0xFF0F172A),
                borderTop = Color(0xFF94A3B8),
                textColor = MintTextPrimary
            )
            else -> BadgePalette(
                faceTop = Emerald500,
                faceBottom = Emerald700,
                depthLip = Color(0xFF2E1065),
                borderTop = Emerald200,
                textColor = Color.White
            )
        }
    }

    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (compact) 2.dp else 5.dp,
                shape = pillShape,
                ambientColor = Color.Black,
                spotColor = palette.faceTop.copy(alpha = 0.6f)
            )
            .clip(pillShape)
            .background(palette.depthLip)
            .padding(bottom = if (compact) 1.dp else 2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(listOf(palette.faceTop, palette.faceBottom))
                )
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.52f
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
                    )
                    if (!compact) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.50f),
                            start = Offset(9.dp.toPx(), 1.2.dp.toPx()),
                            end = Offset(size.width - 9.dp.toPx(), 1.2.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
                .border(
                    width = if (compact) 0.6.dp else 0.8.dp,
                    brush = Brush.verticalGradient(listOf(palette.borderTop, Color.Transparent)),
                    shape = pillShape
                )
                .padding(
                    horizontal = if (compact) 6.dp else 10.dp,
                    vertical = if (compact) 1.5.dp else 4.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textColor,
                fontSize = if (compact) 8.sp else 10.sp,
                lineHeight = if (compact) 9.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
