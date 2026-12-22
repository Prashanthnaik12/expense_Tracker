package com.example.model

enum class PresetRange(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("7 Days"),
    LAST_30_DAYS("30 Days"),
    THIS_WEEK("This Week"),
    LAST_WEEK("Last Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom")
}

data class DateRange(
    val startDate: Long, // 00:00:00.000 local time
    val endDate: Long,   // 23:59:59.999 local time
    val preset: PresetRange
) {
    val durationDays: Int
        get() {
            val diffMs = endDate - startDate
            val days = (diffMs / (1000L * 60 * 60 * 24)).toInt() + 1
            return maxOf(1, days)
        }
}

data class ExpenseFilterState(
    val range: DateRange,
    val category: String = "ALL",
    val merchant: String = "ALL",
    val paymentMode: String = "ALL",
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val searchQuery: String = ""
)

data class TransactionItem(
    val id: String,
    val amount: Double,
    val currency: String = "INR",
    val timestamp: Long,
    val merchantName: String,
    val category: TransactionCategory,
    val paymentMethod: PaymentMethod,
    val notes: String? = null,
    val isRecurring: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val type: TransactionType = TransactionType.DEBIT
)

data class CategorySummary(
    val category: TransactionCategory,
    val total: Double,
    val count: Int,
    val percentage: Double
)

data class MerchantSummary(
    val name: String,
    val total: Double,
    val count: Int,
    val topCategory: TransactionCategory
)

data class PaymentModeBreakdown(
    val upiTotal: Double,
    val upiCount: Int,
    val cashTotal: Double,
    val cashCount: Int,
    val cardTotal: Double,
    val cardCount: Int,
    val netBankingTotal: Double,
    val netBankingCount: Int
)

data class DailySpendingItem(
    val dateString: String,      // e.g. "12 Aug" or "2026-08-12"
    val dayLabel: String,       // e.g. "Mon", "Tue"
    val timestamp: Long,        // start of day
    val total: Double,
    val count: Int,
    val isZeroSpend: Boolean
)

data class WeekdayWeekendComparison(
    val weekdayTotal: Double,
    val weekdayDays: Int,
    val weekdayAverage: Double,
    val weekendTotal: Double,
    val weekendDays: Int,
    val weekendAverage: Double,
    val percentageDiff: Double // positive if weekend > weekday
)

data class ComparisonMetrics(
    val currentTotal: Double,
    val previousTotal: Double,
    val percentageChange: Double, // e.g. +21.4 or -12.1
    val insightText: String,
    val hasSufficientData: Boolean,
    val prevStartDate: Long,
    val prevEndDate: Long,
    val comparisonLabel: String // e.g. "vs prev. 21 days"
)

data class BurnRateProjection(
    val dailyBurnRate: Double,          // current daily average trend
    val projectedMonthlySpend: Double,  // projected total spend for full month
    val daysElapsed: Int,              // elapsed days in the month/period
    val totalDaysInMonth: Int,         // total calendar days in the month
    val daysRemaining: Int,            // days remaining in the month
    val percentageOfMonthElapsed: Float = 0f,
    val monthName: String = "",
    val isPacingHigh: Boolean = false
)

data class PeriodSummaryMetrics(
    val totalSpent: Double,
    val transactionCount: Int,
    val averagePerDay: Double,
    val activeDays: Int,
    val highestTransaction: TransactionItem? = null,
    val lowestTransaction: TransactionItem? = null,
    val topCategory: CategorySummary? = null,
    val categoryBreakdown: List<CategorySummary> = emptyList(),
    val topMerchant: MerchantSummary? = null,
    val merchantBreakdown: List<MerchantSummary> = emptyList(),
    val paymentModeBreakdown: PaymentModeBreakdown,
    val dailySpending: List<DailySpendingItem> = emptyList(),
    val zeroSpendDaysCount: Int = 0,
    val zeroSpendStreak: Int = 0,
    val maxZeroSpendStreak: Int = 0,
    val weekdayVsWeekend: WeekdayWeekendComparison,
    val projectedMonthEndSpend: Double? = null,
    val burnRate: BurnRateProjection? = null,
    val anomalyTransactions: List<TransactionItem> = emptyList(),
    val anomalyFlags: List<com.example.service.AnomalyFlag> = emptyList(),
    val recurringSpendTotal: Double = 0.0
)

data class DaySheetSummary(
    val date: java.time.LocalDate,
    val total: Double = 0.0,
    val count: Int = 0,
    val isToday: Boolean = false,
    val isFrozen: Boolean = false
)

data class TodaySpendSummary(
    val todayTotal: Double = 0.0,
    val todayCount: Int = 0,
    val yesterdayTotal: Double = 0.0,
    val last7Days: List<DailySpendingItem> = emptyList(),
    val activeDate: java.time.LocalDate = java.time.LocalDate.now(),
    val isViewingToday: Boolean = true,
    val dateLabel: String = "TODAY"
)

