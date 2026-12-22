package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyArchiveManager
import com.example.data.repository.ExpenseRepository
import com.example.engine.AnalyticsEngine
import com.example.engine.NaturalLanguageQueryParser
import com.example.engine.ParsedQueryResult
import com.example.model.ComparisonMetrics
import com.example.model.DailySpendingItem
import com.example.model.DateRange
import com.example.model.DaySheetSummary
import com.example.model.ExpenseFilterState
import com.example.model.PaymentMethod
import com.example.model.PaymentModeBreakdown
import com.example.model.PeriodSummaryMetrics
import com.example.model.PresetRange
import com.example.model.TodaySpendSummary
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.model.WeekdayWeekendComparison
import com.example.service.AnomalyFlag
import com.example.service.ExportService
import com.example.service.SmsSyncHelper
import com.example.service.UpiDeduplicationHelper
import com.example.service.UpiParserService
import kotlinx.coroutines.sync.withLock
import com.example.ui.components.ExportFormat
import com.example.ui.components.ExportScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class AppTab(val label: String) {
    ANALYTICS("Analytics"),
    TRANSACTIONS("Expenses"),
    RECEIVED("Received"),
    MERCHANTS("Merchants")
}

class ExpenseViewModel(
    private val repository: ExpenseRepository,
    private val referenceTime: Long = System.currentTimeMillis(),
    private val archiveManager: DailyArchiveManager? = null
) : ViewModel() {

    private val initialDay: LocalDate = AnalyticsEngine.toLocalDate(referenceTime)

    private val _currentDay = MutableStateFlow(initialDay)
    val currentDay: StateFlow<LocalDate> = _currentDay.asStateFlow()

    private val _selectedDay = MutableStateFlow(initialDay)
    val selectedDay: StateFlow<LocalDate> = _selectedDay.asStateFlow()

    private val _frozenDays = MutableStateFlow(archiveManager?.getFrozenDays() ?: emptySet())
    val frozenDays: StateFlow<Set<LocalDate>> = _frozenDays.asStateFlow()

    private val initialRange: DateRange = AnalyticsEngine.computePresetDateRange(
        PresetRange.TODAY,
        referenceTime
    )

    private val _filterState = MutableStateFlow(
        ExpenseFilterState(
            range = initialRange,
            category = "ALL",
            merchant = "ALL",
            paymentMode = "ALL",
            minAmount = null,
            maxAmount = null,
            searchQuery = ""
        )
    )
    val filterState: StateFlow<ExpenseFilterState> = _filterState.asStateFlow()

    private val _effectiveReferenceTime = MutableStateFlow(referenceTime)

    val allTransactions: StateFlow<List<TransactionItem>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Single source of truth: strictly deduplicated by UTR first, then same amount within 3 min (180s)
    val deduplicatedTransactions: StateFlow<List<TransactionItem>> = allTransactions
        .map { list -> UpiDeduplicationHelper.deduplicateTransactions(list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Strictly DEBIT (sent/expense) deduplicated transactions — drives ALL expense metrics, orbs, charts & daily ledger
    val allExpenses: StateFlow<List<TransactionItem>> = deduplicatedTransactions
        .map { list -> list.filter { it.type == TransactionType.DEBIT } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Strictly CREDIT (received/refund/cashback/deposit) deduplicated transactions — drives Received Money tab only
    val allReceived: StateFlow<List<TransactionItem>> = deduplicatedTransactions
        .map { list -> list.filter { it.type == TransactionType.CREDIT } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _receivedSubtypeFilter = MutableStateFlow("ALL")
    val receivedSubtypeFilter: StateFlow<String> = _receivedSubtypeFilter.asStateFlow()

    private val _currentTab = MutableStateFlow(AppTab.ANALYTICS)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _isDatePickerOpen = MutableStateFlow(false)
    val isDatePickerOpen: StateFlow<Boolean> = _isDatePickerOpen.asStateFlow()

    private val _isExportSheetOpen = MutableStateFlow(false)
    val isExportSheetOpen: StateFlow<Boolean> = _isExportSheetOpen.asStateFlow()

    private val _isAddSheetOpen = MutableStateFlow(false)
    val isAddSheetOpen: StateFlow<Boolean> = _isAddSheetOpen.asStateFlow()

    private val _editingTransaction = MutableStateFlow<TransactionItem?>(null)
    val editingTransaction: StateFlow<TransactionItem?> = _editingTransaction.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _parsedQueryFeedback = MutableStateFlow<ParsedQueryResult?>(null)
    val parsedQueryFeedback: StateFlow<ParsedQueryResult?> = _parsedQueryFeedback.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Filtered EXPENSE (DEBIT only) transactions for current range & filters
    val filteredTransactions: StateFlow<List<TransactionItem>> = combine(
        allExpenses,
        _filterState
    ) { txs, filter ->
        AnalyticsEngine.filterTransactions(txs, filter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current period summary metrics (single source of truth matching filtered deduplicated debits)
    val periodMetrics: StateFlow<PeriodSummaryMetrics> = combine(
        filteredTransactions,
        _filterState,
        _effectiveReferenceTime
    ) { txs, filter, refTime ->
        AnalyticsEngine.computePeriodSummary(
            currentTransactions = txs,
            range = filter.range,
            referenceTime = refTime
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PeriodSummaryMetrics(
            totalSpent = 0.0,
            transactionCount = 0,
            averagePerDay = 0.0,
            activeDays = 1,
            paymentModeBreakdown = PaymentModeBreakdown(0.0, 0, 0.0, 0, 0.0, 0, 0.0, 0),
            weekdayVsWeekend = WeekdayWeekendComparison(0.0, 0, 0.0, 0.0, 0, 0.0, 0.0)
        )
    )

    // Smart Anomaly flags for transactions exceeding >30% of total spend in the period
    val anomalyFlags: StateFlow<Map<String, AnomalyFlag>> = periodMetrics.map { metrics ->
        metrics.anomalyFlags.associateBy { it.transaction.id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    // Comparison metrics with previous equivalent period (DEBIT expenses only)
    val comparisonMetrics: StateFlow<ComparisonMetrics> = combine(
        allExpenses,
        _filterState,
        periodMetrics
    ) { expenses, filter, currentMetrics ->
        val (prevStart, prevEnd) = AnalyticsEngine.computePreviousEquivalentRange(filter.range)
        val prevTransactions = expenses.filter { it.timestamp in prevStart..prevEnd }
        AnalyticsEngine.computeComparisonMetrics(
            currentTotal = currentMetrics.totalSpent,
            previousTransactions = prevTransactions,
            durationDays = filter.range.durationDays,
            prevStartDate = prevStart,
            prevEndDate = prevEnd
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ComparisonMetrics(
            currentTotal = 0.0,
            previousTotal = 0.0,
            percentageChange = 0.0,
            insightText = "Calculating...",
            hasSufficientData = false,
            prevStartDate = 0L,
            prevEndDate = 0L,
            comparisonLabel = ""
        )
    )

    // Permanently archived daily EXPENSE totals across all dates stored in Room + frozen midnight status
    val archivedDaySummaries: StateFlow<Map<LocalDate, DaySheetSummary>> = combine(
        allExpenses,
        _currentDay,
        _frozenDays
    ) { expenses, todayDate, frozenSet ->
        val zoneId = AnalyticsEngine.defaultZoneId
        expenses.groupBy { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }
            .mapValues { (date, txs) ->
                DaySheetSummary(
                    date = date,
                    total = txs.sumOf { it.amount },
                    count = txs.size,
                    isToday = date == todayDate,
                    isFrozen = date.isBefore(todayDate) || date in frozenSet
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    // Strict daily sheet EXPENSE transactions (12:00:00 AM - 11:59:59 PM) for the currently selected day
    val selectedDayTransactions: StateFlow<List<TransactionItem>> = combine(
        allExpenses,
        _selectedDay
    ) { expenses, activeDate ->
        val zoneId = AnalyticsEngine.defaultZoneId
        val startMs = AnalyticsEngine.toStartOfDay(activeDate, zoneId)
        val endMs = AnalyticsEngine.toEndOfDay(activeDate, zoneId)
        expenses
            .filter { it.timestamp in startMs..endMs }
            .sortedBy { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Strict daily RECEIVED (CREDIT only) transactions for the currently selected day
    val selectedDayReceivedTransactions: StateFlow<List<TransactionItem>> = combine(
        allReceived,
        _selectedDay
    ) { received, activeDate ->
        val zoneId = AnalyticsEngine.defaultZoneId
        val startMs = AnalyticsEngine.toStartOfDay(activeDate, zoneId)
        val endMs = AnalyticsEngine.toEndOfDay(activeDate, zoneId)
        received
            .filter { it.timestamp in startMs..endMs }
            .sortedBy { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Filtered RECEIVED (CREDIT only) transactions for current range + subtype chip + search query
    val filteredReceivedTransactions: StateFlow<List<TransactionItem>> = combine(
        allReceived,
        _filterState,
        _receivedSubtypeFilter
    ) { received, filter, subtype ->
        val q = filter.searchQuery.trim().lowercase(Locale.ROOT)
        received.filter { tx ->
            if (tx.timestamp !in filter.range.startDate..filter.range.endDate) return@filter false
            if (subtype != "ALL") {
                val inferred = UpiParserService.inferCreditSubtype(tx.merchantName, tx.notes)
                if (!inferred.equals(subtype, ignoreCase = true)) return@filter false
            }
            if (q.isNotBlank()) {
                val matchesMerchant = tx.merchantName.lowercase(Locale.ROOT).contains(q)
                val matchesNotes = tx.notes?.lowercase(Locale.ROOT)?.contains(q) == true
                val matchesAmount = tx.amount.toString().contains(q)
                if (!matchesMerchant && !matchesNotes && !matchesAmount) return@filter false
            }
            true
        }.sortedByDescending { it.timestamp }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val receivedPeriodTotal: StateFlow<Double> = filteredReceivedTransactions
        .map { list -> list.sumOf { it.amount } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    val receivedSelectedDayTotal: StateFlow<Double> = selectedDayReceivedTransactions
        .map { list -> list.sumOf { it.amount } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    val receivedLast7Days: StateFlow<List<DailySpendingItem>> = combine(
        allReceived,
        _selectedDay
    ) { received, activeDate ->
        val zoneId = AnalyticsEngine.defaultZoneId
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val byDate = received.groupBy { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }
        (6L downTo 0L).map { offset ->
            val d = activeDate.minusDays(offset)
            val txs = byDate[d].orEmpty()
            val total = txs.sumOf { it.amount }
            DailySpendingItem(
                dateString = d.format(dateFmt),
                dayLabel = d.format(dayFmt),
                timestamp = AnalyticsEngine.toStartOfDay(d, zoneId),
                total = total,
                count = txs.size,
                isZeroSpend = total == 0.0
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Selected-day EXPENSE summary & 7-day trend anchored to selectedDay (drives 3D Hero Orb & Bars — DEBIT ONLY)
    val todaySpendSummary: StateFlow<TodaySpendSummary> = combine(
        allExpenses,
        _selectedDay,
        _currentDay
    ) { expenses, activeDate, todayDate ->
        val zoneId = AnalyticsEngine.defaultZoneId
        val yesterdayDate = activeDate.minusDays(1)
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val orbFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

        val byDate = expenses.groupBy { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }
        val activeList = byDate[activeDate].orEmpty()
        val prevList = byDate[yesterdayDate].orEmpty()

        val last7 = (6L downTo 0L).map { offset ->
            val d = activeDate.minusDays(offset)
            val txs = byDate[d].orEmpty()
            val total = txs.sumOf { it.amount }
            DailySpendingItem(
                dateString = d.format(dateFmt),
                dayLabel = d.format(dayFmt),
                timestamp = AnalyticsEngine.toStartOfDay(d, zoneId),
                total = total,
                count = txs.size,
                isZeroSpend = total == 0.0
            )
        }

        val isViewingToday = activeDate == todayDate
        TodaySpendSummary(
            todayTotal = activeList.sumOf { it.amount },
            todayCount = activeList.size,
            yesterdayTotal = prevList.sumOf { it.amount },
            last7Days = last7,
            activeDate = activeDate,
            isViewingToday = isViewingToday,
            dateLabel = if (isViewingToday) "TODAY" else activeDate.format(orbFmt).uppercase(Locale.getDefault())
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodaySpendSummary(activeDate = initialDay)
    )

    init {
        // Freeze & archive any completed prior days and silently merge any pre-existing auto-tracked duplicates
        viewModelScope.launch {
            allTransactions.collect { txs ->
                if (txs.size > 1) {
                    val entities = txs.map { com.example.data.local.TransactionEntity.fromDomain(it) }
                    val mergePlan = UpiDeduplicationHelper.computeDbMergePlan(entities)
                    if (mergePlan.idsToDelete.isNotEmpty() || mergePlan.entitiesToUpdate.isNotEmpty()) {
                        UpiDeduplicationHelper.saveMutex.withLock {
                            mergePlan.entitiesToUpdate.forEach { entity ->
                                repository.updateTransaction(entity.toDomain())
                            }
                            mergePlan.idsToDelete.forEach { dupId ->
                                repository.deleteTransaction(dupId)
                            }
                        }
                        return@collect
                    }
                }
                if (archiveManager != null && txs.isNotEmpty()) {
                    val newlyFrozen = archiveManager.freezeAndArchiveCompletedDays(
                        today = _currentDay.value,
                        allTransactions = txs
                    )
                    if (newlyFrozen.isNotEmpty()) {
                        _frozenDays.value = archiveManager.getFrozenDays()
                    }
                }
            }
        }

        // Automatic 12:00:00 AM midnight rollover timer: freezes & archives the completed day
        // to local storage, then resets the main display to a fresh daily log for the new day.
        viewModelScope.launch {
            while (isActive) {
                val waitMs = AnalyticsEngine.millisUntilNextMidnight(System.currentTimeMillis())
                delay(waitMs + 100L)
                checkForNewDayRollover(System.currentTimeMillis())
            }
        }
    }

    /**
     * Checks if the calendar date crossed 12:00:00 AM midnight. If so, automatically freezes
     * and archives the completed day's transactions to local storage (metadata + CSV snapshot),
     * then resets the main display to a fresh daily log for the new day when following Today.
     */
    fun checkForNewDayRollover(nowMillis: Long = System.currentTimeMillis()) {
        val zoneId = AnalyticsEngine.defaultZoneId
        val actualToday = AnalyticsEngine.toLocalDate(nowMillis, zoneId)
        val trackedToday = _currentDay.value
        if (actualToday.isAfter(trackedToday) || actualToday.isBefore(trackedToday)) {
            val wasFollowingToday = _selectedDay.value == trackedToday || _filterState.value.range.preset == PresetRange.TODAY
            _currentDay.value = actualToday
            _effectiveReferenceTime.value = nowMillis

            viewModelScope.launch {
                val manager = archiveManager ?: return@launch
                val newlyFrozen = manager.freezeAndArchiveCompletedDays(
                    today = actualToday,
                    allTransactions = allTransactions.value,
                    zoneId = zoneId,
                    nowMillis = nowMillis
                )
                if (newlyFrozen.isNotEmpty()) {
                    _frozenDays.value = manager.getFrozenDays()
                }
            }

            if (wasFollowingToday) {
                _selectedDay.value = actualToday
                val freshRange = DateRange(
                    startDate = AnalyticsEngine.toStartOfDay(actualToday, zoneId),
                    endDate = AnalyticsEngine.toEndOfDay(actualToday, zoneId),
                    preset = PresetRange.TODAY
                )
                _filterState.value = _filterState.value.copy(range = freshRange)
                val label = actualToday.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                _toastMessage.value = "Midnight rollover: previous day frozen & archived • Fresh log for $label"
            }
        }
    }

    /**
     * Switches the active sheet to the exact calendar day (12:00:00 AM - 11:59:59 PM).
     */
    fun selectDay(date: LocalDate) {
        val zoneId = AnalyticsEngine.defaultZoneId
        val today = _currentDay.value
        if (date.isAfter(today)) return
        _selectedDay.value = date
        val preset = when (date) {
            today -> PresetRange.TODAY
            today.minusDays(1) -> PresetRange.YESTERDAY
            else -> PresetRange.CUSTOM
        }
        val dayRange = DateRange(
            startDate = AnalyticsEngine.toStartOfDay(date, zoneId),
            endDate = AnalyticsEngine.toEndOfDay(date, zoneId),
            preset = preset
        )
        _filterState.value = _filterState.value.copy(range = dayRange)
    }

    fun goToPreviousDay() {
        selectDay(_selectedDay.value.minusDays(1))
    }

    fun goToNextDay() {
        val next = _selectedDay.value.plusDays(1)
        if (!next.isAfter(_currentDay.value)) {
            selectDay(next)
        }
    }

    fun jumpToToday() {
        checkForNewDayRollover(System.currentTimeMillis())
        selectDay(_currentDay.value)
    }

    fun saveFirstUpiTransaction(
        amount: Double,
        merchant: String,
        category: TransactionCategory,
        upiApp: String = "Google Pay",
        upiRef: String? = null,
        notes: String? = null
    ) {
        viewModelScope.launch {
            val activeTimestamp = AnalyticsEngine.defaultTimestampForDate(_selectedDay.value)
            val noteDetails = buildString {
                append("UPI via $upiApp")
                if (!upiRef.isNullOrBlank()) {
                    append(" • Ref: $upiRef")
                }
                if (!notes.isNullOrBlank()) {
                    append(" • $notes")
                }
            }
            val item = TransactionItem(
                id = UUID.randomUUID().toString(),
                amount = amount,
                currency = "INR",
                timestamp = activeTimestamp,
                merchantName = merchant.trim().ifBlank { "UPI Merchant" },
                category = category,
                paymentMethod = PaymentMethod.UPI,
                notes = noteDetails,
                isRecurring = false,
                createdAt = System.currentTimeMillis()
            )
            repository.insertTransaction(item)
            _toastMessage.value = "Transaction saved (${AnalyticsEngine.formatRupees(amount)} to $merchant)!"
        }
    }

    fun addExampleTransactions() {
        viewModelScope.launch {
            repository.resetToSampleData(referenceTime)
            _toastMessage.value = "Loaded 20+ example Indian UPI transactions"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.deleteAll()
            archiveManager?.clearArchives()
            _frozenDays.value = emptySet()
            _toastMessage.value = "All data cleared. Ready for your 1st UPI transaction!"
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openDatePicker(open: Boolean) {
        _isDatePickerOpen.value = open
    }

    fun openAddSheet(open: Boolean, item: TransactionItem? = null) {
        _editingTransaction.value = item
        _isAddSheetOpen.value = open
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setPresetRange(preset: PresetRange) {
        val now = System.currentTimeMillis()
        val newRange = AnalyticsEngine.computePresetDateRange(preset, now)
        _filterState.value = _filterState.value.copy(range = newRange)
        val zoneId = AnalyticsEngine.defaultZoneId
        _selectedDay.value = AnalyticsEngine.toLocalDate(newRange.endDate, zoneId)
        _isDatePickerOpen.value = false
    }

    fun setCustomDateRange(startDate: Long, endDate: Long) {
        val newRange = DateRange(
            startDate = startDate,
            endDate = endDate,
            preset = PresetRange.CUSTOM
        )
        _filterState.value = _filterState.value.copy(range = newRange)
        _selectedDay.value = AnalyticsEngine.toLocalDate(endDate)
        _isDatePickerOpen.value = false
    }

    fun setCategoryFilter(category: String) {
        val current = _filterState.value.category
        val next = if (current.equals(category, ignoreCase = true)) "ALL" else category
        _filterState.value = _filterState.value.copy(category = next)
    }

    fun setMerchantFilter(merchant: String) {
        val current = _filterState.value.merchant
        val next = if (current.equals(merchant, ignoreCase = true)) "ALL" else merchant
        _filterState.value = _filterState.value.copy(merchant = next)
    }

    fun setPaymentModeFilter(mode: String) {
        val current = _filterState.value.paymentMode
        val next = if (current.equals(mode, ignoreCase = true)) "ALL" else mode
        _filterState.value = _filterState.value.copy(paymentMode = next)
    }

    fun setAmountFilter(min: Double?, max: Double?) {
        _filterState.value = _filterState.value.copy(minAmount = min, maxAmount = max)
    }

    fun setReceivedSubtypeFilter(subtype: String) {
        val current = _receivedSubtypeFilter.value
        _receivedSubtypeFilter.value = if (current.equals(subtype, ignoreCase = true)) "ALL" else subtype
    }

    fun clearAllFilters() {
        _filterState.value = _filterState.value.copy(
            category = "ALL",
            merchant = "ALL",
            paymentMode = "ALL",
            minAmount = null,
            maxAmount = null,
            searchQuery = ""
        )
        _searchQuery.value = ""
        _parsedQueryFeedback.value = null
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _parsedQueryFeedback.value = null
            _filterState.value = _filterState.value.copy(searchQuery = "")
        } else {
            // Run natural language parser
            val parsed = NaturalLanguageQueryParser.parse(
                query = query,
                currentFilter = _filterState.value,
                referenceTime = referenceTime
            )
            _parsedQueryFeedback.value = parsed
            _filterState.value = parsed.filterState
        }
    }

    fun saveTransaction(
        id: String?,
        amount: Double,
        merchant: String,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        timestamp: Long,
        notes: String?,
        isRecurring: Boolean,
        type: TransactionType = TransactionType.DEBIT
    ) {
        viewModelScope.launch {
            val item = TransactionItem(
                id = id ?: UUID.randomUUID().toString(),
                amount = amount,
                currency = "INR",
                timestamp = timestamp,
                merchantName = merchant.trim(),
                category = if (type == TransactionType.CREDIT) TransactionCategory.Other else category,
                paymentMethod = paymentMethod,
                notes = notes?.trim()?.ifBlank { null },
                isRecurring = if (type == TransactionType.CREDIT) false else isRecurring,
                createdAt = System.currentTimeMillis(),
                type = type
            )
            if (id == null) {
                repository.insertTransaction(item)
                _toastMessage.value = if (type == TransactionType.CREDIT) {
                    "Received +${AnalyticsEngine.formatRupees(amount)} routed to Received Money"
                } else {
                    "Expense of ${AnalyticsEngine.formatRupees(amount)} added"
                }
            } else {
                repository.updateTransaction(item)
                _toastMessage.value = if (type == TransactionType.CREDIT) {
                    "Received entry updated"
                } else {
                    "Expense updated"
                }
            }
            _isAddSheetOpen.value = false
            _editingTransaction.value = null
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _toastMessage.value = "Transaction deleted"
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData(referenceTime)
            _toastMessage.value = "Reset to sample Indian expense dataset"
        }
    }

    fun openExportSheet(open: Boolean) {
        _isExportSheetOpen.value = open
    }

    fun exportDailyLedgerCsv(
        context: Context,
        date: LocalDate,
        transactions: List<TransactionItem>,
        isCreditLedger: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val file = ExportService.generateDailyLedgerCsv(
                    context = context,
                    date = date,
                    transactions = transactions,
                    isCreditLedger = isCreditLedger
                )
                val savedUri = ExportService.saveCsvToDownloads(context, file)
                ExportService.shareFile(context, file, "text/csv")
                val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
                _toastMessage.value = if (savedUri != null) {
                    "Saved ${file.name} to Downloads (${date.format(dateFmt)})"
                } else {
                    "Exported ${file.name} (${date.format(dateFmt)})"
                }
            } catch (e: Exception) {
                _toastMessage.value = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    fun exportReceivedCsv(
        context: Context,
        transactions: List<TransactionItem>,
        label: String
    ) {
        viewModelScope.launch {
            try {
                val file = ExportService.generateReceivedCsv(
                    context = context,
                    transactions = transactions,
                    label = label
                )
                val savedUri = ExportService.saveCsvToDownloads(context, file)
                ExportService.shareFile(context, file, "text/csv")
                _toastMessage.value = if (savedUri != null) {
                    "Saved ${file.name} to Downloads (${transactions.size} received)"
                } else {
                    "Exported ${file.name}"
                }
            } catch (e: Exception) {
                _toastMessage.value = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    fun exportData(context: Context, format: ExportFormat, scope: ExportScope) {
        viewModelScope.launch {
            try {
                val targetTransactions = when (scope) {
                    ExportScope.SELECTED_DAY -> selectedDayTransactions.value
                    ExportScope.CURRENT_PERIOD -> filteredTransactions.value
                    ExportScope.ALL_TIME -> if (format == ExportFormat.JSON) allTransactions.value else allExpenses.value
                }

                if (scope != ExportScope.SELECTED_DAY && targetTransactions.isEmpty()) {
                    _toastMessage.value = "No expenses found to export"
                    return@launch
                }

                when (format) {
                    ExportFormat.CSV -> {
                        val file = if (scope == ExportScope.SELECTED_DAY) {
                            ExportService.generateDailyLedgerCsv(
                                context = context,
                                date = _selectedDay.value,
                                transactions = targetTransactions
                            )
                        } else {
                            val effectiveFilter = if (scope == ExportScope.ALL_TIME && targetTransactions.isNotEmpty()) {
                                val minTs = targetTransactions.minOf { it.timestamp }
                                val maxTs = targetTransactions.maxOf { it.timestamp }
                                _filterState.value.copy(
                                    range = DateRange(
                                        startDate = AnalyticsEngine.toStartOfDay(AnalyticsEngine.toLocalDate(minTs)),
                                        endDate = AnalyticsEngine.toEndOfDay(AnalyticsEngine.toLocalDate(maxTs)),
                                        preset = PresetRange.CUSTOM
                                    )
                                )
                            } else {
                                _filterState.value
                            }
                            ExportService.generateCsv(
                                context = context,
                                transactions = targetTransactions,
                                filter = effectiveFilter,
                                metrics = periodMetrics.value
                            )
                        }
                        val savedUri = ExportService.saveCsvToDownloads(context, file)
                        ExportService.shareFile(context, file, "text/csv")
                        _toastMessage.value = if (savedUri != null) {
                            "Saved ${file.name} to Downloads (${targetTransactions.size} rows)"
                        } else {
                            "Sharing CSV with ${targetTransactions.size} rows"
                        }
                    }
                    ExportFormat.SUMMARY -> {
                        val report = ExportService.generatePrintableSummary(
                            context = context,
                            transactions = targetTransactions,
                            filter = _filterState.value,
                            metrics = periodMetrics.value
                        )
                        ExportService.shareText(context, report, "Expense Tracker Report")
                        _toastMessage.value = "Sharing Summary Report"
                    }
                    ExportFormat.JSON -> {
                        val file = ExportService.generateJsonBackup(
                            context = context,
                            transactions = targetTransactions
                        )
                        ExportService.shareFile(context, file, "application/json")
                        _toastMessage.value = "Sharing JSON Backup (${targetTransactions.size} transactions)"
                    }
                }
            } catch (e: Exception) {
                _toastMessage.value = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            try {
                val file = ExportService.generateCsv(
                    context = context,
                    transactions = filteredTransactions.value,
                    filter = _filterState.value,
                    metrics = periodMetrics.value
                )
                val savedUri = ExportService.saveCsvToDownloads(context, file)
                ExportService.shareFile(context, file, "text/csv")
                _toastMessage.value = if (savedUri != null) {
                    "Saved ${file.name} to Downloads"
                } else {
                    "Exported ${file.name}"
                }
            } catch (e: Exception) {
                _toastMessage.value = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    fun exportPrintableSummary(context: Context) {
        viewModelScope.launch {
            try {
                val report = ExportService.generatePrintableSummary(
                    context = context,
                    transactions = filteredTransactions.value,
                    filter = _filterState.value,
                    metrics = periodMetrics.value
                )
                ExportService.shareText(context, report, "Expense Tracker Report")
            } catch (e: Exception) {
                _toastMessage.value = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    private val _isSyncingSms = MutableStateFlow(false)
    val isSyncingSms: StateFlow<Boolean> = _isSyncingSms.asStateFlow()

    fun syncSmsTransactions(context: Context) {
        viewModelScope.launch {
            _isSyncingSms.value = true
            try {
                val result = SmsSyncHelper.scanExistingSmsDetailed(context)
                _toastMessage.value = when {
                    result.debitCount > 0 && result.creditCount > 0 ->
                        "Synced ${result.debitCount} expenses & ${result.creditCount} received from SMS"
                    result.debitCount > 0 ->
                        "Synced ${result.debitCount} expenses from SMS"
                    result.creditCount > 0 ->
                        "Synced ${result.creditCount} received entries to Received Money"
                    else ->
                        "No new UPI SMS found"
                }
            } catch (e: Exception) {
                _toastMessage.value = "SMS sync failed: ${e.localizedMessage}"
            } finally {
                _isSyncingSms.value = false
            }
        }
    }

    fun autoSaveSharedPaymentText(sharedText: String) {
        viewModelScope.launch {
            val parsed = UpiParserService.parseUpiMessage(sharedText)
            if (parsed == null || parsed.amount <= 0.0) {
                _toastMessage.value = "No UPI transaction amount detected in shared message"
                return@launch
            }
            val now = System.currentTimeMillis()
            UpiDeduplicationHelper.saveMutex.withLock {
                val existingList = allTransactions.value
                val duplicate = existingList.firstOrNull { tx ->
                    UpiDeduplicationHelper.isSameTransaction(
                        existingType = tx.type.name,
                        existingTimestamp = tx.timestamp,
                        existingAmount = tx.amount,
                        existingNotes = tx.notes,
                        candidateType = parsed.type,
                        candidateTimestamp = now,
                        candidateAmount = parsed.amount,
                        candidateRef = parsed.upiRef
                    )
                }
                if (duplicate != null) {
                    val enriched = UpiDeduplicationHelper.buildEnrichedItemOrNull(
                        existing = duplicate,
                        parsed = parsed,
                        preferredAppLabel = parsed.upiApp
                    )
                    if (enriched != null) {
                        repository.updateTransaction(enriched)
                        _toastMessage.value = "Merged duplicate ${AnalyticsEngine.formatRupees(parsed.amount)} (${enriched.merchantName})"
                    } else {
                        _toastMessage.value = "Already logged ${AnalyticsEngine.formatRupees(parsed.amount)} (duplicate skipped)"
                    }
                    return@withLock
                }

                val subtypePrefix = if (parsed.type == TransactionType.CREDIT) {
                    "${UpiParserService.inferCreditSubtype(parsed.merchantName, sharedText)} • "
                } else {
                    ""
                }
                val item = TransactionItem(
                    id = UUID.randomUUID().toString(),
                    amount = parsed.amount,
                    currency = "INR",
                    timestamp = now,
                    merchantName = parsed.merchantName,
                    category = if (parsed.type == TransactionType.CREDIT) TransactionCategory.Other else parsed.category,
                    paymentMethod = parsed.paymentMethod,
                    notes = "${subtypePrefix}Auto-saved (${parsed.upiApp})${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}",
                    isRecurring = false,
                    createdAt = now,
                    type = parsed.type
                )
                repository.insertTransaction(item)
                _toastMessage.value = if (parsed.type == TransactionType.CREDIT) {
                    "Auto-saved +${AnalyticsEngine.formatRupees(parsed.amount)} received from ${parsed.merchantName}"
                } else {
                    "Auto-saved ${AnalyticsEngine.formatRupees(parsed.amount)} expense to ${parsed.merchantName}"
                }
            }
        }
    }

    class Factory(
        private val repository: ExpenseRepository,
        private val referenceTime: Long = System.currentTimeMillis(),
        private val archiveManager: DailyArchiveManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseViewModel(repository, referenceTime, archiveManager) as T
        }
    }
}
