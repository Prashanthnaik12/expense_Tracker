package com.example.engine

import com.example.model.BurnRateProjection
import com.example.model.CategorySummary
import com.example.model.ComparisonMetrics
import com.example.model.DailySpendingItem
import com.example.model.DateRange
import com.example.model.ExpenseFilterState
import com.example.model.MerchantSummary
import com.example.model.PaymentMethod
import com.example.model.PaymentModeBreakdown
import com.example.model.PeriodSummaryMetrics
import com.example.model.PresetRange
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.model.WeekdayWeekendComparison
import com.example.service.SmartAnomalyService
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object AnalyticsEngine {

    val defaultZoneId: ZoneId
        get() = ZoneId.systemDefault()

    fun toStartOfDay(date: LocalDate, zoneId: ZoneId = defaultZoneId): Long {
        return date.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun toEndOfDay(date: LocalDate, zoneId: ZoneId = defaultZoneId): Long {
        return date.atTime(LocalTime.of(23, 59, 59, 999_000_000)).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun toLocalDate(epochMilli: Long, zoneId: ZoneId = defaultZoneId): LocalDate {
        return Instant.ofEpochMilli(epochMilli).atZone(zoneId).toLocalDate()
    }

    /**
     * Exact milliseconds remaining until the next 12:00:00.000 AM local calendar midnight.
     */
    fun millisUntilNextMidnight(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = defaultZoneId
    ): Long {
        val today = toLocalDate(nowMillis, zoneId)
        val nextMidnight = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return maxOf(1_000L, nextMidnight - nowMillis)
    }

    /**
     * Returns current epoch time when saving on today's live sheet, or midday inside the
     * selected archived calendar day (strictly within 12:00:00 AM - 11:59:59 PM).
     */
    fun defaultTimestampForDate(
        date: LocalDate,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = defaultZoneId
    ): Long {
        val today = toLocalDate(nowMillis, zoneId)
        return if (date == today) {
            nowMillis
        } else {
            date.atTime(12, 0, 0).atZone(zoneId).toInstant().toEpochMilli()
        }
    }

    /**
     * Computes start and end millis for any PresetRange based on a reference epoch timestamp.
     */
    fun computePresetDateRange(
        preset: PresetRange,
        referenceTime: Long = System.currentTimeMillis(),
        zoneId: ZoneId = defaultZoneId
    ): DateRange {
        val today = toLocalDate(referenceTime, zoneId)

        return when (preset) {
            PresetRange.TODAY -> {
                DateRange(
                    startDate = toStartOfDay(today, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.YESTERDAY -> {
                val yesterday = today.minusDays(1)
                DateRange(
                    startDate = toStartOfDay(yesterday, zoneId),
                    endDate = toEndOfDay(yesterday, zoneId),
                    preset = preset
                )
            }
            PresetRange.LAST_7_DAYS -> {
                val start = today.minusDays(6)
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.LAST_30_DAYS -> {
                val start = today.minusDays(29)
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.THIS_WEEK -> {
                // Monday to today or Sunday
                val dayOfWeek = today.dayOfWeek.value // 1 = Monday, 7 = Sunday
                val start = today.minusDays((dayOfWeek - 1).toLong())
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.LAST_WEEK -> {
                val currentMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                val lastWeekMonday = currentMonday.minusWeeks(1)
                val lastWeekSunday = lastWeekMonday.plusDays(6)
                DateRange(
                    startDate = toStartOfDay(lastWeekMonday, zoneId),
                    endDate = toEndOfDay(lastWeekSunday, zoneId),
                    preset = preset
                )
            }
            PresetRange.THIS_MONTH -> {
                val start = today.withDayOfMonth(1)
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.LAST_MONTH -> {
                val lastMonthYearMonth = YearMonth.from(today).minusMonths(1)
                val start = lastMonthYearMonth.atDay(1)
                val end = lastMonthYearMonth.atEndOfMonth()
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(end, zoneId),
                    preset = preset
                )
            }
            PresetRange.THIS_YEAR -> {
                val start = today.withDayOfYear(1)
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
            PresetRange.CUSTOM -> {
                // Default custom to current month so far
                val start = today.withDayOfMonth(1)
                DateRange(
                    startDate = toStartOfDay(start, zoneId),
                    endDate = toEndOfDay(today, zoneId),
                    preset = preset
                )
            }
        }
    }

    /**
     * Equivalent Period Comparison:
     * durationDays = differenceInCalendarDays(endDate, startDate) + 1
     * prevEndDate = startDate - 1 millisecond (which corresponds to prev day 23:59:59.999)
     * prevStartDate = prevEndDate - (durationDays - 1) days at 00:00:00.000
     */
    fun computePreviousEquivalentRange(
        range: DateRange,
        zoneId: ZoneId = defaultZoneId
    ): Pair<Long, Long> {
        val startLocalDate = toLocalDate(range.startDate, zoneId)
        val endLocalDate = toLocalDate(range.endDate, zoneId)
        val durationDays = ChronoUnit.DAYS.between(startLocalDate, endLocalDate) + 1

        val prevEndLocalDate = startLocalDate.minusDays(1)
        val prevStartLocalDate = prevEndLocalDate.minusDays(durationDays - 1)

        val prevStartMillis = toStartOfDay(prevStartLocalDate, zoneId)
        val prevEndMillis = toEndOfDay(prevEndLocalDate, zoneId)

        return Pair(prevStartMillis, prevEndMillis)
    }

    /**
     * Filters transactions based on ExpenseFilterState
     */
    fun filterTransactions(
        transactions: List<TransactionItem>,
        filter: ExpenseFilterState
    ): List<TransactionItem> {
        return transactions.filter { tx ->
            // Date boundary check
            val inDateRange = tx.timestamp in filter.range.startDate..filter.range.endDate
            if (!inDateRange) return@filter false

            // Category check
            if (filter.category != "ALL" && !tx.category.name.equals(filter.category, ignoreCase = true)) {
                return@filter false
            }

            // Merchant check
            if (filter.merchant != "ALL" && !tx.merchantName.equals(filter.merchant, ignoreCase = true)) {
                return@filter false
            }

            // Payment mode check
            if (filter.paymentMode != "ALL" && !tx.paymentMethod.name.equals(filter.paymentMode, ignoreCase = true)) {
                return@filter false
            }

            // Min Amount check
            if (filter.minAmount != null && tx.amount < filter.minAmount) {
                return@filter false
            }

            // Max Amount check
            if (filter.maxAmount != null && tx.amount > filter.maxAmount) {
                return@filter false
            }

            // Search query text check (merchant, notes, category)
            if (filter.searchQuery.isNotBlank()) {
                val q = filter.searchQuery.trim().lowercase(Locale.ROOT)
                val matchesMerchant = tx.merchantName.lowercase(Locale.ROOT).contains(q)
                val matchesCategory = tx.category.displayName.lowercase(Locale.ROOT).contains(q)
                val matchesNotes = tx.notes?.lowercase(Locale.ROOT)?.contains(q) == true
                val matchesAmount = tx.amount.toString().contains(q)
                if (!matchesMerchant && !matchesCategory && !matchesNotes && !matchesAmount) {
                    return@filter false
                }
            }

            true
        }
    }

    fun filterByType(
        transactions: List<TransactionItem>,
        type: TransactionType
    ): List<TransactionItem> = transactions.filter { it.type == type }

    /**
     * Calculates period summary metrics, daily spending (including zero-spend days),
     * weekend vs weekday run rate, anomalies, run-rate projections, etc.
     * Strictly considers DEBIT (sent/expense) transactions only — received/credited
     * money is never counted as an expense.
     */
    fun computePeriodSummary(
        currentTransactions: List<TransactionItem>,
        range: DateRange,
        referenceTime: Long = System.currentTimeMillis(),
        zoneId: ZoneId = defaultZoneId
    ): PeriodSummaryMetrics {
        val debitTransactions = currentTransactions.filter { it.type == TransactionType.DEBIT }
        val totalSpent = debitTransactions.sumOf { it.amount }
        val count = debitTransactions.size

        val startLocalDate = toLocalDate(range.startDate, zoneId)
        val endLocalDate = toLocalDate(range.endDate, zoneId)
        val durationDays = maxOf(1, (ChronoUnit.DAYS.between(startLocalDate, endLocalDate) + 1).toInt())
        val averagePerDay = if (durationDays > 0) totalSpent / durationDays else totalSpent

        // Highest & Lowest Transaction
        val highest = debitTransactions.maxByOrNull { it.amount }
        val lowest = debitTransactions.minByOrNull { it.amount }

        // Category breakdown
        val catMap = debitTransactions.groupBy { it.category }
        val categoryBreakdown = catMap.map { (cat, list) ->
            val sum = list.sumOf { it.amount }
            val pct = if (totalSpent > 0) (sum / totalSpent) * 100 else 0.0
            CategorySummary(
                category = cat,
                total = sum,
                count = list.size,
                percentage = pct
            )
        }.sortedByDescending { it.total }

        val topCategory = categoryBreakdown.firstOrNull()

        // Merchant breakdown
        val merchantMap = debitTransactions.groupBy { it.merchantName }
        val merchantBreakdown = merchantMap.map { (name, list) ->
            val sum = list.sumOf { it.amount }
            val topCat = list.groupBy { it.category }.maxByOrNull { it.value.size }?.key ?: TransactionCategory.Other
            MerchantSummary(
                name = name,
                total = sum,
                count = list.size,
                topCategory = topCat
            )
        }.sortedByDescending { it.total }

        val topMerchant = merchantBreakdown.firstOrNull()

        // Payment mode breakdown
        var upiTotal = 0.0
        var upiCount = 0
        var cashTotal = 0.0
        var cashCount = 0
        var cardTotal = 0.0
        var cardCount = 0
        var netBankingTotal = 0.0
        var netBankingCount = 0

        for (tx in debitTransactions) {
            when (tx.paymentMethod) {
                PaymentMethod.UPI -> {
                    upiTotal += tx.amount
                    upiCount++
                }
                PaymentMethod.CASH -> {
                    cashTotal += tx.amount
                    cashCount++
                }
                PaymentMethod.DEBIT_CARD, PaymentMethod.CREDIT_CARD -> {
                    cardTotal += tx.amount
                    cardCount++
                }
                PaymentMethod.NET_BANKING -> {
                    netBankingTotal += tx.amount
                    netBankingCount++
                }
            }
        }

        val paymentModeBreakdown = PaymentModeBreakdown(
            upiTotal = upiTotal,
            upiCount = upiCount,
            cashTotal = cashTotal,
            cashCount = cashCount,
            cardTotal = cardTotal,
            cardCount = cardCount,
            netBankingTotal = netBankingTotal,
            netBankingCount = netBankingCount
        )

        // Daily spending list covering every day in the calendar range
        val dailyFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        val dayNameFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val txByDate = debitTransactions.groupBy { toLocalDate(it.timestamp, zoneId) }

        val dailySpending = mutableListOf<DailySpendingItem>()
        var zeroSpendDays = 0
        var currentZeroStreak = 0
        var maxZeroStreak = 0
        var tempZeroStreak = 0

        var weekdayTotal = 0.0
        var weekdayDays = 0
        var weekendTotal = 0.0
        var weekendDays = 0

        var currDate = startLocalDate
        while (!currDate.isAfter(endLocalDate)) {
            val dayTxs = txByDate[currDate] ?: emptyList()
            val dayTotal = dayTxs.sumOf { it.amount }
            val dayCount = dayTxs.size
            val isZero = dayCount == 0 || dayTotal == 0.0

            if (isZero) {
                zeroSpendDays++
                tempZeroStreak++
                if (tempZeroStreak > maxZeroStreak) {
                    maxZeroStreak = tempZeroStreak
                }
            } else {
                tempZeroStreak = 0
            }

            val isWeekend = currDate.dayOfWeek == DayOfWeek.SATURDAY || currDate.dayOfWeek == DayOfWeek.SUNDAY
            if (isWeekend) {
                weekendTotal += dayTotal
                weekendDays++
            } else {
                weekdayTotal += dayTotal
                weekdayDays++
            }

            dailySpending.add(
                DailySpendingItem(
                    dateString = currDate.format(dailyFormatter),
                    dayLabel = currDate.format(dayNameFormatter),
                    timestamp = toStartOfDay(currDate, zoneId),
                    total = dayTotal,
                    count = dayCount,
                    isZeroSpend = isZero
                )
            )

            currDate = currDate.plusDays(1)
        }

        // Current zero spend streak ending at latest day
        currentZeroStreak = 0
        for (i in dailySpending.indices.reversed()) {
            if (dailySpending[i].isZeroSpend) {
                currentZeroStreak++
            } else {
                break
            }
        }

        // Weekday vs Weekend Comparison
        val weekdayAvg = if (weekdayDays > 0) weekdayTotal / weekdayDays else 0.0
        val weekendAvg = if (weekendDays > 0) weekendTotal / weekendDays else 0.0
        val pctDiff = if (weekdayAvg > 0) {
            ((weekendAvg - weekdayAvg) / weekdayAvg) * 100
        } else if (weekendAvg > 0) {
            100.0
        } else {
            0.0
        }

        val weekdayVsWeekend = WeekdayWeekendComparison(
            weekdayTotal = weekdayTotal,
            weekdayDays = weekdayDays,
            weekdayAverage = weekdayAvg,
            weekendTotal = weekendTotal,
            weekendDays = weekendDays,
            weekendAverage = weekendAvg,
            percentageDiff = pctDiff
        )

        // Anomaly Detection: Single transaction > 30% of total spend (using SmartAnomalyService)
        val anomalyFlags = SmartAnomalyService.detectAnomalies(
            transactions = debitTransactions,
            totalPeriodSpend = totalSpent,
            requireMultipleTransactions = true
        )
        val anomalies = anomalyFlags.map { it.transaction }

        // Recurring expense total
        val recurringTotal = debitTransactions.filter { it.isRecurring }.sumOf { it.amount }

        // Burn-rate / Run-Rate Projection:
        val burnRate = computeBurnRateProjection(
            totalSpent = totalSpent,
            averagePerDay = averagePerDay,
            range = range,
            referenceTime = referenceTime,
            zoneId = zoneId
        )
        val projectedMonthEndSpend: Double? = if (totalSpent > 0) burnRate.projectedMonthlySpend else null

        return PeriodSummaryMetrics(
            totalSpent = totalSpent,
            transactionCount = count,
            averagePerDay = averagePerDay,
            activeDays = durationDays,
            highestTransaction = highest,
            lowestTransaction = lowest,
            topCategory = topCategory,
            categoryBreakdown = categoryBreakdown,
            topMerchant = topMerchant,
            merchantBreakdown = merchantBreakdown,
            paymentModeBreakdown = paymentModeBreakdown,
            dailySpending = dailySpending,
            zeroSpendDaysCount = zeroSpendDays,
            zeroSpendStreak = currentZeroStreak,
            maxZeroSpendStreak = maxZeroStreak,
            weekdayVsWeekend = weekdayVsWeekend,
            projectedMonthEndSpend = projectedMonthEndSpend,
            burnRate = burnRate,
            anomalyTransactions = anomalies,
            anomalyFlags = anomalyFlags,
            recurringSpendTotal = recurringTotal
        )
    }

    /**
     * Calculates the Burn Rate projection estimating the total monthly spend
     * based on current daily average trends.
     */
    fun computeBurnRateProjection(
        totalSpent: Double,
        averagePerDay: Double,
        range: DateRange,
        referenceTime: Long = System.currentTimeMillis(),
        zoneId: ZoneId = defaultZoneId
    ): BurnRateProjection {
        val today = toLocalDate(referenceTime, zoneId)
        val ym = YearMonth.of(today.year, today.month)
        val totalDaysInMonth = ym.lengthOfMonth()

        val startLocalDate = toLocalDate(range.startDate, zoneId)
        val isThisMonth = range.preset == PresetRange.THIS_MONTH ||
            (startLocalDate.year == today.year && startLocalDate.month == today.month)

        val daysElapsed = if (isThisMonth) {
            minOf(today.dayOfMonth, totalDaysInMonth)
        } else {
            minOf(maxOf(1, range.durationDays), totalDaysInMonth)
        }
        val daysRemaining = maxOf(0, totalDaysInMonth - daysElapsed)

        // Current daily average trend
        val dailyBurnRate = if (isThisMonth && daysElapsed > 0) {
            totalSpent / daysElapsed
        } else if (averagePerDay > 0) {
            averagePerDay
        } else if (range.durationDays > 0) {
            totalSpent / range.durationDays
        } else {
            0.0
        }

        // Projected monthly spend based on daily average trend
        val projectedMonthly = if (isThisMonth) {
            totalSpent + (dailyBurnRate * daysRemaining)
        } else {
            dailyBurnRate * totalDaysInMonth
        }

        val pctElapsed = if (totalDaysInMonth > 0) (daysElapsed.toFloat() / totalDaysInMonth.toFloat()) else 0f
        val monthName = today.month.name.lowercase(Locale.ROOT)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }

        val isPacingHigh = if (projectedMonthly > 0 && pctElapsed > 0) {
            val spendRatio = (totalSpent / projectedMonthly).toFloat()
            spendRatio > (pctElapsed * 1.15f)
        } else false

        return BurnRateProjection(
            dailyBurnRate = dailyBurnRate,
            projectedMonthlySpend = projectedMonthly,
            daysElapsed = daysElapsed,
            totalDaysInMonth = totalDaysInMonth,
            daysRemaining = daysRemaining,
            percentageOfMonthElapsed = pctElapsed,
            monthName = monthName,
            isPacingHigh = isPacingHigh
        )
    }

    /**
     * Computes Comparison Metrics between current period and previous equivalent period.
     */
    fun computeComparisonMetrics(
        currentTotal: Double,
        previousTransactions: List<TransactionItem>,
        durationDays: Int,
        prevStartDate: Long,
        prevEndDate: Long
    ): ComparisonMetrics {
        val debitPrev = previousTransactions.filter { it.type == TransactionType.DEBIT }
        val previousTotal = debitPrev.sumOf { it.amount }
        val comparisonLabel = "vs prev. $durationDays ${if (durationDays == 1) "day" else "days"}"

        // Check sufficient data: if older period has 0 transactions while current has transactions,
        // or older period is not recorded in the DB, hasSufficientData is false.
        val hasSufficientData = debitPrev.isNotEmpty()

        val percentageChange = if (hasSufficientData && previousTotal > 0) {
            ((currentTotal - previousTotal) / previousTotal) * 100
        } else {
            0.0
        }

        val insightText = when {
            !hasSufficientData -> "No prior data for equivalent period"
            percentageChange > 0 -> "+%.1f%% more than previous period".format(percentageChange)
            percentageChange < 0 -> "%.1f%% less than previous period".format(percentageChange)
            else -> "Same spending as previous period"
        }

        return ComparisonMetrics(
            currentTotal = currentTotal,
            previousTotal = previousTotal,
            percentageChange = percentageChange,
            insightText = insightText,
            hasSufficientData = hasSufficientData,
            prevStartDate = prevStartDate,
            prevEndDate = prevEndDate,
            comparisonLabel = comparisonLabel
        )
    }

    fun formatRupees(amount: Double): String {
        return "₹%,.2f".format(Locale("en", "IN"), amount)
    }

    fun formatShortRupees(amount: Double): String {
        return when {
            amount >= 10000000 -> "₹%.2f Cr".format(amount / 10000000)
            amount >= 100000 -> "₹%.1f L".format(amount / 100000)
            amount >= 1000 -> "₹%,.0f".format(amount)
            else -> "₹%,.0f".format(amount)
        }
    }
}
