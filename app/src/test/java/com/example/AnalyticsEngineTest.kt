package com.example

import com.example.engine.AnalyticsEngine
import com.example.engine.NaturalLanguageQueryParser
import com.example.model.DateRange
import com.example.model.ExpenseFilterState
import com.example.model.PaymentMethod
import com.example.model.PresetRange
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

class AnalyticsEngineTest {

    private val testZoneId = ZoneId.of("UTC")
    // Reference date: 2026-08-21 12:00:00 UTC
    private val refDate = LocalDate.of(2026, Month.AUGUST, 21)
    private val refTime = refDate.atTime(12, 0).atZone(testZoneId).toInstant().toEpochMilli()

    @Test
    fun testDateBoundaryHandling() {
        // "From: 01 Aug 2026" must start at 2026-08-01 00:00:00.000
        val aug1 = LocalDate.of(2026, Month.AUGUST, 1)
        val startMillis = AnalyticsEngine.toStartOfDay(aug1, testZoneId)
        val expectedStart = aug1.atStartOfDay(testZoneId).toInstant().toEpochMilli()
        assertEquals(expectedStart, startMillis)

        // "To: 21 Aug 2026" must terminate at 2026-08-21 23:59:59.999
        val endMillis = AnalyticsEngine.toEndOfDay(refDate, testZoneId)
        val expectedEnd = refDate.atTime(java.time.LocalTime.MAX).atZone(testZoneId).toInstant().toEpochMilli()
        assertEquals(expectedEnd, endMillis)
    }

    @Test
    fun testEquivalentPeriodComparisonLogic() {
        // Example from spec: 01 Aug -> 21 Aug (21 days) compares strictly with 11 Jul -> 31 Jul (21 days)
        val startMillis = AnalyticsEngine.toStartOfDay(LocalDate.of(2026, Month.AUGUST, 1), testZoneId)
        val endMillis = AnalyticsEngine.toEndOfDay(LocalDate.of(2026, Month.AUGUST, 21), testZoneId)
        val currentRange = DateRange(startMillis, endMillis, PresetRange.CUSTOM)

        assertEquals(21, currentRange.durationDays)

        val (prevStart, prevEnd) = AnalyticsEngine.computePreviousEquivalentRange(currentRange, testZoneId)

        val prevStartDate = AnalyticsEngine.toLocalDate(prevStart, testZoneId)
        val prevEndDate = AnalyticsEngine.toLocalDate(prevEnd, testZoneId)

        assertEquals(LocalDate.of(2026, Month.JULY, 11), prevStartDate)
        assertEquals(LocalDate.of(2026, Month.JULY, 31), prevEndDate)

        // Duration of previous period must also be exactly 21 days
        val prevDuration = java.time.temporal.ChronoUnit.DAYS.between(prevStartDate, prevEndDate) + 1
        assertEquals(21L, prevDuration)
    }

    @Test
    fun testDailyAveragePrecision() {
        val startMillis = AnalyticsEngine.toStartOfDay(LocalDate.of(2026, Month.AUGUST, 1), testZoneId)
        val endMillis = AnalyticsEngine.toEndOfDay(LocalDate.of(2026, Month.AUGUST, 10), testZoneId)
        val range = DateRange(startMillis, endMillis, PresetRange.CUSTOM) // 10 days

        val transactions = listOf(
            TransactionItem(
                id = "1",
                amount = 1000.0,
                timestamp = startMillis + 1000,
                merchantName = "Test",
                category = TransactionCategory.Food,
                paymentMethod = PaymentMethod.UPI
            ),
            TransactionItem(
                id = "2",
                amount = 500.0,
                timestamp = startMillis + 2000,
                merchantName = "Test 2",
                category = TransactionCategory.Groceries,
                paymentMethod = PaymentMethod.CASH
            )
        )

        val metrics = AnalyticsEngine.computePeriodSummary(transactions, range, refTime, testZoneId)
        assertEquals(1500.0, metrics.totalSpent, 0.001)
        assertEquals(10, metrics.activeDays)
        assertEquals(150.0, metrics.averagePerDay, 0.001)
        assertEquals(2, metrics.transactionCount)
    }

    @Test
    fun testZeroSpendDaysAndStreak() {
        val startMillis = AnalyticsEngine.toStartOfDay(LocalDate.of(2026, Month.AUGUST, 1), testZoneId)
        val endMillis = AnalyticsEngine.toEndOfDay(LocalDate.of(2026, Month.AUGUST, 5), testZoneId)
        val range = DateRange(startMillis, endMillis, PresetRange.CUSTOM) // 5 days: Aug 1, 2, 3, 4, 5

        // Only spend on Aug 1 and Aug 4. Aug 2, 3, 5 are zero-spend days!
        val aug1Time = AnalyticsEngine.toStartOfDay(LocalDate.of(2026, Month.AUGUST, 1), testZoneId) + 3600000
        val aug4Time = AnalyticsEngine.toStartOfDay(LocalDate.of(2026, Month.AUGUST, 4), testZoneId) + 3600000

        val transactions = listOf(
            TransactionItem("1", 200.0, "INR", aug1Time, "M1", TransactionCategory.Food, PaymentMethod.UPI),
            TransactionItem("2", 300.0, "INR", aug4Time, "M2", TransactionCategory.Fuel, PaymentMethod.UPI)
        )

        val metrics = AnalyticsEngine.computePeriodSummary(transactions, range, refTime, testZoneId)
        assertEquals(3, metrics.zeroSpendDaysCount) // Aug 2, 3, 5
        assertEquals(2, metrics.maxZeroSpendStreak) // Aug 2 & 3
    }

    @Test
    fun testNaturalLanguageQueryParserDateRange() {
        val currentFilter = ExpenseFilterState(
            range = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_MONTH, refTime, testZoneId)
        )

        // Query: "How much did I spend between August 1 and August 21?"
        val result = NaturalLanguageQueryParser.parse(
            "How much did I spend between August 1 and August 21?",
            currentFilter,
            refTime,
            testZoneId
        )

        val start = AnalyticsEngine.toLocalDate(result.filterState.range.startDate, testZoneId)
        val end = AnalyticsEngine.toLocalDate(result.filterState.range.endDate, testZoneId)

        assertEquals(LocalDate.of(2026, Month.AUGUST, 1), start)
        assertEquals(LocalDate.of(2026, Month.AUGUST, 21), end)
    }

    @Test
    fun testNaturalLanguageQueryParserAmountAndCategory() {
        val currentFilter = ExpenseFilterState(
            range = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_MONTH, refTime, testZoneId)
        )

        // Query: "Show payments above ₹1,000 between 1 August and 15 August"
        val result = NaturalLanguageQueryParser.parse(
            "Show payments above ₹1,000 between 1 August and 15 August",
            currentFilter,
            refTime,
            testZoneId
        )

        assertEquals(1000.0, result.filterState.minAmount ?: 0.0, 0.001)
        val start = AnalyticsEngine.toLocalDate(result.filterState.range.startDate, testZoneId)
        val end = AnalyticsEngine.toLocalDate(result.filterState.range.endDate, testZoneId)
        assertEquals(LocalDate.of(2026, Month.AUGUST, 1), start)
        assertEquals(LocalDate.of(2026, Month.AUGUST, 15), end)
    }

    @Test
    fun testNaturalLanguageQueryParserMerchantAndPreset() {
        val currentFilter = ExpenseFilterState(
            range = AnalyticsEngine.computePresetDateRange(PresetRange.LAST_7_DAYS, refTime, testZoneId)
        )

        // Query: "How much did I spend at Prashanth Provision Store this month?"
        val result = NaturalLanguageQueryParser.parse(
            "How much did I spend at Prashanth Provision Store this month?",
            currentFilter,
            refTime,
            testZoneId
        )

        assertTrue(result.filterState.merchant.contains("Prashanth Provision Store", ignoreCase = true))
        assertEquals(PresetRange.THIS_MONTH, result.filterState.range.preset)
    }

    @Test
    fun testBurnRateProjectionCalculation() {
        val range = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_MONTH, refTime, testZoneId)
        // Aug 21, 2026: Day 21 of 31.
        // Spent 21,000 across 21 days -> average 1,000/day.
        // Remaining 10 days -> projected total = 21,000 + 10,000 = 31,000.
        val burnRate = AnalyticsEngine.computeBurnRateProjection(
            totalSpent = 21000.0,
            averagePerDay = 1000.0,
            range = range,
            referenceTime = refTime,
            zoneId = testZoneId
        )

        assertEquals(1000.0, burnRate.dailyBurnRate, 0.001)
        assertEquals(31000.0, burnRate.projectedMonthlySpend, 0.001)
        assertEquals(21, burnRate.daysElapsed)
        assertEquals(31, burnRate.totalDaysInMonth)
        assertEquals(10, burnRate.daysRemaining)
        assertEquals(21f / 31f, burnRate.percentageOfMonthElapsed, 0.01f)
    }

    @Test
    fun testDailyCycleMidnightBoundariesNoOverlap() {
        val day1 = LocalDate.of(2026, Month.DECEMBER, 21)
        val day2 = day1.plusDays(1)
        val day1Start = AnalyticsEngine.toStartOfDay(day1, testZoneId)
        val day1End = AnalyticsEngine.toEndOfDay(day1, testZoneId)
        val day2Start = AnalyticsEngine.toStartOfDay(day2, testZoneId)

        // Day 1 runs strictly 12:00:00.000 AM to 11:59:59.999 PM; Day 2 starts 1 ms later
        assertEquals(day1End + 1L, day2Start)

        val day1StartZoned = java.time.Instant.ofEpochMilli(day1Start).atZone(testZoneId)
        val day1EndZoned = java.time.Instant.ofEpochMilli(day1End).atZone(testZoneId)
        assertEquals(0, day1StartZoned.hour)
        assertEquals(0, day1StartZoned.minute)
        assertEquals(0, day1StartZoned.second)
        assertEquals(23, day1EndZoned.hour)
        assertEquals(59, day1EndZoned.minute)
        assertEquals(59, day1EndZoned.second)
        assertEquals(999_000_000, day1EndZoned.nano)
    }

    @Test
    fun testMillisUntilNextMidnight() {
        val almostMidnight = LocalDate.of(2026, Month.DECEMBER, 21)
            .atTime(23, 59, 30, 0)
            .atZone(testZoneId)
            .toInstant()
            .toEpochMilli()

        val remaining = AnalyticsEngine.millisUntilNextMidnight(almostMidnight, testZoneId)
        assertEquals(30_000L, remaining)

        // Floor is 1_000ms to prevent tight loops right at midnight
        val rightBeforeMidnight = LocalDate.of(2026, Month.DECEMBER, 21)
            .atTime(23, 59, 59, 800_000_000)
            .atZone(testZoneId)
            .toInstant()
            .toEpochMilli()
        assertEquals(1_000L, AnalyticsEngine.millisUntilNextMidnight(rightBeforeMidnight, testZoneId))
    }

    @Test
    fun testDefaultTimestampForDate() {
        val today = LocalDate.of(2026, Month.DECEMBER, 21)
        val now = today.atTime(15, 42, 10).atZone(testZoneId).toInstant().toEpochMilli()
        val pastDay = today.minusDays(3)

        // Saving on Today keeps exact current timestamp
        assertEquals(now, AnalyticsEngine.defaultTimestampForDate(today, now, testZoneId))

        // Saving on an archived past day places it cleanly inside 12:00 AM - 11:59:59 PM of that day
        val pastTs = AnalyticsEngine.defaultTimestampForDate(pastDay, now, testZoneId)
        val pastStart = AnalyticsEngine.toStartOfDay(pastDay, testZoneId)
        val pastEnd = AnalyticsEngine.toEndOfDay(pastDay, testZoneId)
        assertTrue(pastTs in pastStart..pastEnd)
        assertEquals(pastDay, AnalyticsEngine.toLocalDate(pastTs, testZoneId))
    }

    @Test
    fun testCreditsExcludedFromAllExpenseMetricsAndComparisons() {
        val day1 = LocalDate.of(2026, Month.AUGUST, 10)
        val day2 = LocalDate.of(2026, Month.AUGUST, 11)
        val range = DateRange(
            AnalyticsEngine.toStartOfDay(day1, testZoneId),
            AnalyticsEngine.toEndOfDay(day2, testZoneId),
            PresetRange.CUSTOM
        )
        val d1Ts = day1.atTime(10, 0).atZone(testZoneId).toInstant().toEpochMilli()
        val d2Ts = day2.atTime(15, 0).atZone(testZoneId).toInstant().toEpochMilli()

        val mixed = listOf(
            TransactionItem("d1", 400.0, "INR", d1Ts, "Swiggy", TransactionCategory.Food, PaymentMethod.UPI, type = TransactionType.DEBIT),
            TransactionItem("c1", 50000.0, "INR", d1Ts + 1000, "Salary", TransactionCategory.Other, PaymentMethod.UPI, type = TransactionType.CREDIT),
            TransactionItem("c2", 1200.0, "INR", d2Ts, "Amazon Refund", TransactionCategory.Other, PaymentMethod.UPI, type = TransactionType.CREDIT)
        )

        val metrics = AnalyticsEngine.computePeriodSummary(mixed, range, d2Ts, testZoneId)
        assertEquals(400.0, metrics.totalSpent, 0.001)
        assertEquals(1, metrics.transactionCount)
        assertEquals(200.0, metrics.averagePerDay, 0.001)
        assertEquals(400.0 / 11.0, metrics.burnRate?.dailyBurnRate ?: 0.0, 0.001)
        assertEquals(1, metrics.zeroSpendDaysCount) // day2 has only credit -> zero spend day
        assertEquals(1, metrics.merchantBreakdown.size)
        assertEquals("Swiggy", metrics.merchantBreakdown.first().name)
        assertEquals(1, metrics.categoryBreakdown.size)

        val prevCreditOnly = listOf(
            TransactionItem("pc1", 9999.0, "INR", d1Ts - 86400_000L, "Cashback", TransactionCategory.Other, PaymentMethod.UPI, type = TransactionType.CREDIT)
        )
        val comparison = AnalyticsEngine.computeComparisonMetrics(
            currentTotal = metrics.totalSpent,
            previousTransactions = prevCreditOnly,
            durationDays = 2,
            prevStartDate = d1Ts - 172800_000L,
            prevEndDate = d1Ts - 1L
        )
        assertEquals(0.0, comparison.previousTotal, 0.001)
        assertFalse(comparison.hasSufficientData)
    }
}

