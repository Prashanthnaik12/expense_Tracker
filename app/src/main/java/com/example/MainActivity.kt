package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.example.data.local.AppDatabase
import com.example.data.local.DailyArchiveManager
import com.example.data.repository.ExpenseRepository
import com.example.engine.AnalyticsEngine
import com.example.model.TransactionType
import com.example.service.SmsSyncHelper
import com.example.ui.components.AddEditTransactionSheet
import com.example.ui.components.DateRangeBottomSheet
import com.example.ui.components.DateRangeSelectorBar
import com.example.ui.components.DayCarousel3D
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.SmsAutoTrackingDisclosureDialog
import com.example.ui.components.SmsRestrictedSettingsDialog
import com.example.ui.components.Tactile3DFab
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.MerchantsScreen
import com.example.ui.screens.ReceivedMoneyScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.BevelTopHighlight
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald700
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianDeep
import com.example.viewmodel.AppTab
import com.example.viewmodel.ExpenseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val _pendingSharedText = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        extractSharedText(intent)

        val database = AppDatabase.getDatabase(this)
        val repository = ExpenseRepository(database.transactionDao())
        val archiveManager = DailyArchiveManager(applicationContext)

        setContent {
            MyApplicationTheme {
                val viewModel: ExpenseViewModel = viewModel(
                    factory = ExpenseViewModel.Factory(
                        repository = repository,
                        archiveManager = archiveManager
                    )
                )
                val sharedText by _pendingSharedText.asStateFlow().collectAsStateWithLifecycle()
                LaunchedEffect(sharedText) {
                    sharedText?.let { text ->
                        viewModel.autoSaveSharedPaymentText(text)
                        _pendingSharedText.value = null
                    }
                }
                ExpenseTrackerApp(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) {
                _pendingSharedText.value = text
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerApp(viewModel: ExpenseViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val periodMetrics by viewModel.periodMetrics.collectAsStateWithLifecycle()
    val comparisonMetrics by viewModel.comparisonMetrics.collectAsStateWithLifecycle()
    val todaySpendSummary by viewModel.todaySpendSummary.collectAsStateWithLifecycle()
    val anomalyFlags by viewModel.anomalyFlags.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val parsedFeedback by viewModel.parsedQueryFeedback.collectAsStateWithLifecycle()
    val isDatePickerOpen by viewModel.isDatePickerOpen.collectAsStateWithLifecycle()
    val isExportSheetOpen by viewModel.isExportSheetOpen.collectAsStateWithLifecycle()
    val isAddSheetOpen by viewModel.isAddSheetOpen.collectAsStateWithLifecycle()
    val editingTransaction by viewModel.editingTransaction.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isSyncingSms by viewModel.isSyncingSms.collectAsStateWithLifecycle()
    val currentDay by viewModel.currentDay.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val archivedDaySummaries by viewModel.archivedDaySummaries.collectAsStateWithLifecycle()
    val selectedDayTransactions by viewModel.selectedDayTransactions.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val selectedDayReceived by viewModel.selectedDayReceivedTransactions.collectAsStateWithLifecycle()
    val filteredReceived by viewModel.filteredReceivedTransactions.collectAsStateWithLifecycle()
    val receivedSelectedDayTotal by viewModel.receivedSelectedDayTotal.collectAsStateWithLifecycle()
    val receivedPeriodTotal by viewModel.receivedPeriodTotal.collectAsStateWithLifecycle()
    val receivedLast7Days by viewModel.receivedLast7Days.collectAsStateWithLifecycle()
    val receivedSubtypeFilter by viewModel.receivedSubtypeFilter.collectAsStateWithLifecycle()

    val datePickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val exportSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val addTransactionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showSmsDisclosureDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicyDialog by rememberSaveable { mutableStateOf(false) }
    var showRestrictedSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var canRetrySmsPrompt by rememberSaveable { mutableStateOf(false) }
    var hasRequestedInitialPermissions by rememberSaveable { mutableStateOf(false) }
    var hasSyncedSmsInSession by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val smsGranted = SmsSyncHelper.hasSmsPermission(context)
        if (smsGranted) {
            showRestrictedSettingsDialog = false
            hasSyncedSmsInSession = true
            viewModel.syncSmsTransactions(context)
        } else {
            canRetrySmsPrompt = SmsSyncHelper.shouldShowSmsRationale(context)
            showRestrictedSettingsDialog = true
        }
    }

    val triggerSmsSyncOrPrompt: () -> Unit = {
        if (SmsSyncHelper.hasSmsPermission(context)) {
            hasSyncedSmsInSession = true
            viewModel.syncSmsTransactions(context)
        } else if (SmsSyncHelper.hasAcceptedSmsDisclosure(context)) {
            permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
        } else {
            showSmsDisclosureDialog = true
        }
    }

    LaunchedEffect(Unit) {
        if (!hasRequestedInitialPermissions) {
            hasRequestedInitialPermissions = true
            val hasSms = SmsSyncHelper.hasSmsPermission(context)
            val hasNotifCapture = SmsSyncHelper.hasNotificationListenerPermission(context)
            if (!hasSms && !hasNotifCapture) {
                if (!SmsSyncHelper.hasRespondedToSmsDisclosure(context)) {
                    // Let frame 0 finish SurfaceSyncGroup cleanly before opening a second window.
                    delay(250L)
                    showSmsDisclosureDialog = true
                }
            } else if (hasSms && !hasSyncedSmsInSession) {
                hasSyncedSmsInSession = true
                delay(400L)
                viewModel.syncSmsTransactions(context)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkForNewDayRollover()
                if (SmsSyncHelper.hasSmsPermission(context)) {
                    showRestrictedSettingsDialog = false
                    if (!hasSyncedSmsInSession) {
                        hasSyncedSmsInSession = true
                        viewModel.syncSmsTransactions(context)
                    }
                }
            }
        }
        val dateReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.checkForNewDayRollover()
            }
        }
        val dateFilter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            dateReceiver,
            dateFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                context.unregisterReceiver(dateReceiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    ObsidianBackdrop {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DateRangeSelectorBar(
                        currentRange = filterState.range,
                        isLiveToday = selectedDay == currentDay,
                        periodTotal = periodMetrics.totalSpent,
                        onOpenDatePicker = { viewModel.openDatePicker(true) },
                        onOpenExport = { viewModel.openExportSheet(true) },
                        onExportCsv = { viewModel.exportCsv(context) },
                        onExportReport = { viewModel.exportPrintableSummary(context) },
                        onResetSampleData = { viewModel.resetToSampleData() },
                        onAddExamples = { viewModel.addExampleTransactions() },
                        onClearAllData = { viewModel.clearAllData() },
                        onSyncSms = triggerSmsSyncOrPrompt,
                        onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true }
                    )
                    DayCarousel3D(
                        currentDay = currentDay,
                        selectedDay = selectedDay,
                        daySummaries = archivedDaySummaries,
                        onSelectDay = { viewModel.selectDay(it) },
                        onPreviousDay = { viewModel.goToPreviousDay() },
                        onNextDay = { viewModel.goToNextDay() },
                        onExportCsv = {
                            if (currentTab == AppTab.RECEIVED) {
                                viewModel.exportDailyLedgerCsv(
                                    context,
                                    selectedDay,
                                    selectedDayReceived,
                                    isCreditLedger = true
                                )
                            } else {
                                viewModel.exportDailyLedgerCsv(context, selectedDay, selectedDayTransactions)
                            }
                        },
                        onJumpToToday = { viewModel.jumpToToday() },
                        onOpenCalendar = { viewModel.openDatePicker(true) }
                    )
                }
            },
            bottomBar = {
                Floating3DTabBar(
                    currentTab = currentTab,
                    onSelectTab = { viewModel.selectTab(it) }
                )
            },
            floatingActionButton = {
                Tactile3DFab(
                    onClick = { viewModel.openAddSheet(true) },
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .testTag("add_expense_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (currentTab == AppTab.RECEIVED) "Add Received Money" else "Add Expense",
                        modifier = Modifier.size(28.dp),
                        tint = Color.White
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val goingForward = targetState.ordinal >= initialState.ordinal
                        val slideOffset = if (goingForward) 48 else -48
                        (fadeIn(animationSpec = tween(220)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(220)) +
                            slideInHorizontally(animationSpec = tween(220)) { slideOffset })
                            .togetherWith(
                                fadeOut(animationSpec = tween(160)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(160)) +
                                    slideOutHorizontally(animationSpec = tween(160)) { -slideOffset / 2 }
                            )
                    },
                    label = "tab_3d_transition"
                ) { tab ->
                    when (tab) {
                        AppTab.ANALYTICS -> {
                            AnalyticsScreen(
                                metrics = periodMetrics,
                                comparison = comparisonMetrics,
                                todaySummary = todaySpendSummary,
                                selectedDay = selectedDay,
                                currentDay = currentDay,
                                selectedDayTransactions = selectedDayTransactions,
                                onTransactionClick = { tx -> viewModel.openAddSheet(true, tx) },
                                onExportDayLedger = { date, txs -> viewModel.exportDailyLedgerCsv(context, date, txs) },
                                filterState = filterState,
                                onCategoryFilterClick = { catName ->
                                    viewModel.setCategoryFilter(catName)
                                    viewModel.selectTab(AppTab.TRANSACTIONS)
                                },
                                onNavigateToMerchants = {
                                    viewModel.selectTab(AppTab.MERCHANTS)
                                },
                                onOpenExport = { viewModel.openExportSheet(true) },
                                onSaveFirstUpiTransaction = { amt, merch, cat, app, ref ->
                                    viewModel.saveFirstUpiTransaction(amt, merch, cat, app, ref)
                                },
                                onAddExamples = {
                                    viewModel.addExampleTransactions()
                                },
                                onSyncSms = triggerSmsSyncOrPrompt,
                                isSyncingSms = isSyncingSms
                            )
                        }
                        AppTab.TRANSACTIONS -> {
                            TransactionsScreen(
                                transactions = filteredTransactions,
                                filterState = filterState,
                                searchQuery = searchQuery,
                                parsedFeedback = parsedFeedback,
                                anomalyFlags = anomalyFlags,
                                selectedDay = selectedDay,
                                currentDay = currentDay,
                                onExportDayLedger = { date, txs -> viewModel.exportDailyLedgerCsv(context, date, txs) },
                                onSearchQueryChanged = { viewModel.onSearchQueryChanged(it) },
                                onCategorySelected = { viewModel.setCategoryFilter(it) },
                                onClearFilters = { viewModel.clearAllFilters() },
                                onTransactionClick = { tx -> viewModel.openAddSheet(true, tx) },
                                onTransactionDelete = { id -> viewModel.deleteTransaction(id) },
                                onOpenExport = { viewModel.openExportSheet(true) },
                                onSaveFirstUpiTransaction = { amt, merch, cat, app, ref ->
                                    viewModel.saveFirstUpiTransaction(amt, merch, cat, app, ref)
                                },
                                onAddExamples = {
                                    viewModel.addExampleTransactions()
                                },
                                onSyncSms = triggerSmsSyncOrPrompt,
                                isSyncingSms = isSyncingSms
                            )
                        }
                        AppTab.RECEIVED -> {
                            ReceivedMoneyScreen(
                                selectedDay = selectedDay,
                                currentDay = currentDay,
                                range = filterState.range,
                                selectedDayReceived = selectedDayReceived,
                                filteredReceived = filteredReceived,
                                selectedDayTotal = receivedSelectedDayTotal,
                                periodReceivedTotal = receivedPeriodTotal,
                                periodSpentTotal = periodMetrics.totalSpent,
                                last7Days = receivedLast7Days,
                                activeSubtypeFilter = receivedSubtypeFilter,
                                isSyncingSms = isSyncingSms,
                                onSubtypeSelected = { viewModel.setReceivedSubtypeFilter(it) },
                                onAddReceivedClick = { viewModel.openAddSheet(true) },
                                onSyncSms = triggerSmsSyncOrPrompt,
                                onTransactionClick = { tx -> viewModel.openAddSheet(true, tx) },
                                onTransactionDelete = { id -> viewModel.deleteTransaction(id) },
                                onExportDayCsv = { date, txs ->
                                    viewModel.exportDailyLedgerCsv(context, date, txs, isCreditLedger = true)
                                },
                                onExportPeriodCsv = { txs, label ->
                                    viewModel.exportReceivedCsv(context, txs, label)
                                }
                            )
                        }
                        AppTab.MERCHANTS -> {
                            MerchantsScreen(
                                merchants = periodMetrics.merchantBreakdown,
                                totalSpent = periodMetrics.totalSpent,
                                filterState = filterState,
                                onMerchantSelected = { merchantName ->
                                    viewModel.setMerchantFilter(merchantName)
                                    viewModel.selectTab(AppTab.TRANSACTIONS)
                                },
                                onClearMerchantFilter = { viewModel.setMerchantFilter("ALL") }
                            )
                        }
                    }
                }
            }
        }
    }

    // Date Range Bottom Sheet
    if (isDatePickerOpen) {
        DateRangeBottomSheet(
            sheetState = datePickerSheetState,
            currentRange = filterState.range,
            onDismiss = { viewModel.openDatePicker(false) },
            onApplyPreset = { preset -> viewModel.setPresetRange(preset) },
            onApplyCustomRange = { start, end -> viewModel.setCustomDateRange(start, end) }
        )
    }

    // Export & Backup Bottom Sheet (expense totals strictly DEBIT-only)
    if (isExportSheetOpen) {
        ExportBottomSheet(
            sheetState = exportSheetState,
            currentRange = filterState.range,
            filteredTransactionsCount = filteredTransactions.size,
            filteredTotalSpent = filteredTransactions.sumOf { it.amount },
            allTransactionsCount = allExpenses.size,
            allTotalSpent = allExpenses.sumOf { it.amount },
            selectedDay = selectedDay,
            selectedDayCount = selectedDayTransactions.size,
            selectedDayTotal = selectedDayTransactions.sumOf { it.amount },
            onDismiss = { viewModel.openExportSheet(false) },
            onExport = { format, scope ->
                viewModel.exportData(context, format, scope)
            }
        )
    }

    // Add / Edit Transaction Sheet (pre-selects Received when on Received tab)
    if (isAddSheetOpen) {
        val editingItem = editingTransaction
        val isFrozenEdit = editingItem != null &&
            AnalyticsEngine.toLocalDate(editingItem.timestamp).isBefore(currentDay)
        val defaultSheetType = if (currentTab == AppTab.RECEIVED) {
            TransactionType.CREDIT
        } else {
            TransactionType.DEBIT
        }
        AddEditTransactionSheet(
            sheetState = addTransactionSheetState,
            initialItem = editingItem,
            initialType = defaultSheetType,
            defaultTimestamp = AnalyticsEngine.defaultTimestampForDate(currentDay),
            isFrozenArchive = isFrozenEdit,
            onDismiss = { viewModel.openAddSheet(false) },
            onSave = { id, amount, merchant, category, paymentMethod, timestamp, notes, isRecurring, type ->
                viewModel.saveTransaction(
                    id = id,
                    amount = amount,
                    merchant = merchant,
                    category = category,
                    paymentMethod = paymentMethod,
                    timestamp = timestamp,
                    notes = notes,
                    isRecurring = isRecurring,
                    type = type
                )
            }
        )
    }

    // Prominent In-App SMS Auto-Tracking Disclosure (required before system SMS prompt)
    if (showSmsDisclosureDialog) {
        SmsAutoTrackingDisclosureDialog(
            onContinueAndAllow = {
                SmsSyncHelper.setSmsDisclosureChoice(context, accepted = true)
                showSmsDisclosureDialog = false
                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
            },
            onSkipManual = {
                SmsSyncHelper.setSmsDisclosureChoice(context, accepted = false)
                showSmsDisclosureDialog = false
            }
        )
    }

    // Built-in Privacy Policy Screen
    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false },
            onExportData = { viewModel.openExportSheet(true) },
            onDeleteAllData = { viewModel.clearAllData() },
            onOpenAppSettings = { SmsSyncHelper.openAppSettings(context) }
        )
    }

    // Restricted Settings / SMS Permission Guidance Dialog
    if (showRestrictedSettingsDialog) {
        SmsRestrictedSettingsDialog(
            canRetryPrompt = canRetrySmsPrompt,
            onOpenAppSettings = {
                showRestrictedSettingsDialog = false
                SmsSyncHelper.openAppSettings(context)
            },
            onRetryPermission = {
                showRestrictedSettingsDialog = false
                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
            },
            onOpenNotificationAccess = {
                showRestrictedSettingsDialog = false
                SmsSyncHelper.openNotificationListenerSettings(context)
            },
            onDismiss = {
                showRestrictedSettingsDialog = false
            }
        )
    }
}

@Composable
private fun Floating3DTabBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val dockShape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .drawWithCache {
                val glowBrush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color(0x5522D3EE),
                        Color(0x66A855F7),
                        Color(0x55F0ABFC),
                        Color.Transparent
                    )
                )
                val lipStrokeBrush = Brush.horizontalGradient(
                    listOf(
                        Color(0x5567E8F9),
                        Color(0x77A78BFA),
                        Color(0x66F0ABFC),
                        Color(0x5567E8F9)
                    )
                )
                val lipFillBrush = Brush.verticalGradient(
                    listOf(
                        Color(0x280D1B3D),
                        Color(0x45050918)
                    )
                )
                val r = 30.dp.toPx()
                val lipY = 3.5.dp.toPx()
                val lipStroke = Stroke(width = 1.2.dp.toPx())
                onDrawBehind {
                    // Ambient cyan/magenta floor reflection pool beneath floating 3D dock
                    drawOval(
                        brush = glowBrush,
                        topLeft = Offset(size.width * 0.08f, size.height - 8.dp.toPx()),
                        size = Size(size.width * 0.84f, 14.dp.toPx())
                    )
                    // Extruded rear 3D acrylic glass thickness lip
                    drawRoundRect(
                        brush = lipFillBrush,
                        topLeft = Offset(0f, lipY),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(r, r)
                    )
                    drawRoundRect(
                        brush = lipStrokeBrush,
                        topLeft = Offset(0f, lipY),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(r, r),
                        style = lipStroke
                    )
                }
            }
            .testTag("main_navigation_bar")
    ) {
        // Floating completely transparent crystal capsule dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(dockShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0x2EFFFFFF),
                            Color(0x14E6F2FF),
                            Color(0x20A78BFA)
                        )
                    )
                )
                .drawBehind {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0x00FFFFFF),
                                Color(0xEEF0ABFC),
                                Color(0xFFFFFFFF),
                                Color(0xEE67E8F9),
                                Color(0x00FFFFFF)
                            )
                        ),
                        start = Offset(24.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 24.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
                .border(
                    border = BorderStroke(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xF5FFFFFF),
                                Color(0xCCA78BFA),
                                Color(0xCC67E8F9),
                                Color(0xBBF0ABFC)
                            )
                        )
                    ),
                    shape = dockShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Floating3DTabItem(
                selected = currentTab == AppTab.ANALYTICS,
                icon = Icons.Default.BarChart,
                label = "Analytics",
                onClick = { onSelectTab(AppTab.ANALYTICS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_analytics")
            )
            Floating3DTabItem(
                selected = currentTab == AppTab.TRANSACTIONS,
                icon = Icons.Default.ReceiptLong,
                label = "Expenses",
                onClick = { onSelectTab(AppTab.TRANSACTIONS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_transactions")
            )
            Floating3DTabItem(
                selected = currentTab == AppTab.RECEIVED,
                icon = Icons.Default.ArrowDownward,
                label = "Received",
                onClick = { onSelectTab(AppTab.RECEIVED) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_received")
            )
            Floating3DTabItem(
                selected = currentTab == AppTab.MERCHANTS,
                icon = Icons.Default.Storefront,
                label = "Merchants",
                onClick = { onSelectTab(AppTab.MERCHANTS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_merchants")
            )
        }
    }
}

@Composable
private fun Floating3DTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = when {
            isPressed -> 2.dp
            selected -> (-7).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "tab_offset"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MintTextSecondary.copy(alpha = 0.85f),
        label = "tab_color"
    )
    Box(
        modifier = modifier
            .height(54.dp)
            .offset(y = pressOffset)
            .drawWithCache {
                val activeGlow = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color(0x9967E8F9),
                        Color(0xAAF0ABFC),
                        Color.Transparent
                    )
                )
                onDrawBehind {
                    if (selected) {
                        // Neon under-lighting pool beneath raised active pedestal
                        drawOval(
                            brush = activeGlow,
                            topLeft = Offset(size.width * 0.10f, size.height - 4.dp.toPx()),
                            size = Size(size.width * 0.80f, 10.dp.toPx())
                        )
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .then(
                    if (selected) {
                        Modifier
                            .background(
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color(0x7AE0F2FE),
                                        Color(0x5CC4B5FD),
                                        Color(0x5267E8F9)
                                    )
                                )
                            )
                            .drawBehind {
                                // White top specular dome highlight for raised 3D glass cap
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.92f), Color.Transparent)
                                    ),
                                    start = Offset(12.dp.toPx(), 1.2.dp.toPx()),
                                    end = Offset(size.width - 12.dp.toPx(), 1.2.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx()
                                )
                            }
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White,
                                        Color(0xFFF0ABFC).copy(alpha = 0.92f),
                                        Color(0xFF67E8F9).copy(alpha = 0.96f)
                                    )
                                ),
                                shape = RoundedCornerShape(24.dp)
                            )
                    } else {
                        Modifier
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Emerald400.copy(alpha = 0.3f)),
                    role = Role.Tab,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(if (selected) 24.dp else 21.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = contentColor,
                    fontSize = 10.sp,
                    maxLines = 1
                )
                if (selected) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 2.8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFFF0ABFC), Color.White, Color(0xFF67E8F9)))
                            )
                    )
                }
            }
        }
    }
}
