package com.example.engine

import com.example.model.DateRange
import com.example.model.ExpenseFilterState
import com.example.model.PaymentMethod
import com.example.model.PresetRange
import com.example.model.TransactionCategory
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import java.util.regex.Pattern

data class ParsedQueryResult(
    val filterState: ExpenseFilterState,
    val matchedSummary: String,
    val matchedTags: List<String>
)

object NaturalLanguageQueryParser {

    private val MONTH_MAP = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER
    )

    fun parse(
        query: String,
        currentFilter: ExpenseFilterState,
        referenceTime: Long = System.currentTimeMillis(),
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId
    ): ParsedQueryResult {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) {
            return ParsedQueryResult(currentFilter, "Showing all", emptyList())
        }

        val today = AnalyticsEngine.toLocalDate(referenceTime, zoneId)
        val currentYear = today.year

        var dateRange: DateRange = currentFilter.range
        var dateRangeMatched = false
        val matchedTags = mutableListOf<String>()

        // 1. Check Date Range Pattern: "between ... and ..." or "from ... to ..."
        // E.g.: "between August 1 and August 21", "between 1 August and 15 August", "between 1 Aug and 21 Aug"
        val betweenPattern = Pattern.compile(
            """(?:between|from)\s+([a-z]+|\d{1,2}(?:st|nd|rd|th)?)(?:\s+([a-z]+|\d{1,2}(?:st|nd|rd|th)?))?\s*(?:and|to|-)\s+([a-z]+|\d{1,2}(?:st|nd|rd|th)?)(?:\s+([a-z]+|\d{1,2}(?:st|nd|rd|th)?))?"""
        )
        val matcher = betweenPattern.matcher(q)

        if (matcher.find()) {
            val part1A = cleanToken(matcher.group(1))
            val part1B = cleanToken(matcher.group(2))
            val part2A = cleanToken(matcher.group(3))
            val part2B = cleanToken(matcher.group(4))

            val monthInPart1 = MONTH_MAP[part1A.lowercase(Locale.ROOT)] ?: MONTH_MAP[part1B.lowercase(Locale.ROOT)]
            val monthInPart2 = MONTH_MAP[part2A.lowercase(Locale.ROOT)] ?: MONTH_MAP[part2B.lowercase(Locale.ROOT)]
            val inferredMonth = monthInPart1 ?: monthInPart2 ?: today.month

            val startParsed = parseDateTokens(part1A, part1B, inferredMonth, currentYear)
            val endParsed = parseDateTokens(part2A, part2B, startParsed?.month ?: inferredMonth, currentYear)

            if (startParsed != null && endParsed != null) {
                val startDay = if (startParsed.isAfter(endParsed)) endParsed else startParsed
                val endDay = if (startParsed.isAfter(endParsed)) startParsed else endParsed
                dateRange = DateRange(
                    startDate = AnalyticsEngine.toStartOfDay(startDay, zoneId),
                    endDate = AnalyticsEngine.toEndOfDay(endDay, zoneId),
                    preset = PresetRange.CUSTOM
                )
                dateRangeMatched = true
                matchedTags.add("${startDay.dayOfMonth} ${startDay.month.name.take(3)} – ${endDay.dayOfMonth} ${endDay.month.name.take(3)}")
            }
        }

        // 2. Check Presets if no custom between range
        if (!dateRangeMatched) {
            when {
                q.contains("today") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.TODAY, referenceTime, zoneId)
                    matchedTags.add("Today")
                }
                q.contains("yesterday") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.YESTERDAY, referenceTime, zoneId)
                    matchedTags.add("Yesterday")
                }
                q.contains("last 7 days") || q.contains("past 7 days") || q.contains("7 days") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.LAST_7_DAYS, referenceTime, zoneId)
                    matchedTags.add("Last 7 Days")
                }
                q.contains("last 30 days") || q.contains("past 30 days") || q.contains("30 days") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.LAST_30_DAYS, referenceTime, zoneId)
                    matchedTags.add("Last 30 Days")
                }
                q.contains("this week") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_WEEK, referenceTime, zoneId)
                    matchedTags.add("This Week")
                }
                q.contains("last week") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.LAST_WEEK, referenceTime, zoneId)
                    matchedTags.add("Last Week")
                }
                q.contains("this month") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_MONTH, referenceTime, zoneId)
                    matchedTags.add("This Month")
                }
                q.contains("last month") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.LAST_MONTH, referenceTime, zoneId)
                    matchedTags.add("Last Month")
                }
                q.contains("this year") -> {
                    dateRange = AnalyticsEngine.computePresetDateRange(PresetRange.THIS_YEAR, referenceTime, zoneId)
                    matchedTags.add("This Year")
                }
            }
        }

        // 3. Amount Filters: "above 1000", "over ₹500", "more than 2000", "below 500", "under 1,000"
        var minAmount: Double? = null
        var maxAmount: Double? = null

        val abovePattern = Pattern.compile("""(?:above|over|more than|greater than|>)\s*(?:₹|rs\.?|inr)?\s*([0-9,]+)""")
        val aboveMatcher = abovePattern.matcher(q)
        if (aboveMatcher.find()) {
            val numStr = aboveMatcher.group(1).replace(",", "")
            minAmount = numStr.toDoubleOrNull()
            if (minAmount != null) {
                matchedTags.add("> ₹%,.0f".format(minAmount))
            }
        }

        val belowPattern = Pattern.compile("""(?:below|under|less than|<)\s*(?:₹|rs\.?|inr)?\s*([0-9,]+)""")
        val belowMatcher = belowPattern.matcher(q)
        if (belowMatcher.find()) {
            val numStr = belowMatcher.group(1).replace(",", "")
            maxAmount = numStr.toDoubleOrNull()
            if (maxAmount != null) {
                matchedTags.add("< ₹%,.0f".format(maxAmount))
            }
        }

        // 4. Category detection
        var category = "ALL"
        for (cat in TransactionCategory.entries) {
            val catName = cat.name.lowercase(Locale.ROOT)
            val dispName = cat.displayName.lowercase(Locale.ROOT)
            if (q.contains(catName) || q.contains(dispName)) {
                category = cat.name
                matchedTags.add(cat.displayName)
                break
            }
        }

        // 5. Merchant detection: "at [Merchant Name]" or specific known merchants
        var merchant = "ALL"
        val atPattern = Pattern.compile("""at\s+([a-zA-Z0-9\s&'-]+?)(?:\s+(?:between|from|above|below|this|last|today|yesterday|in|on)|$)""")
        val atMatcher = atPattern.matcher(query) // keep original case for merchant
        if (atMatcher.find()) {
            val matchedMerchant = atMatcher.group(1).trim()
            if (matchedMerchant.isNotBlank() && matchedMerchant.length > 1) {
                merchant = matchedMerchant
                matchedTags.add("At $merchant")
            }
        }

        // 6. Payment method: "upi", "cash", "card", "credit card", "net banking"
        var paymentMode = "ALL"
        when {
            q.contains("upi") -> {
                paymentMode = PaymentMethod.UPI.name
                matchedTags.add("UPI")
            }
            q.contains("cash") -> {
                paymentMode = PaymentMethod.CASH.name
                matchedTags.add("Cash")
            }
            q.contains("card") || q.contains("debit") || q.contains("credit") -> {
                paymentMode = PaymentMethod.CREDIT_CARD.name
                matchedTags.add("Card")
            }
            q.contains("net banking") || q.contains("netbanking") -> {
                paymentMode = PaymentMethod.NET_BANKING.name
                matchedTags.add("Net Banking")
            }
        }

        val finalFilter = ExpenseFilterState(
            range = dateRange,
            category = category,
            merchant = merchant,
            paymentMode = paymentMode,
            minAmount = minAmount,
            maxAmount = maxAmount,
            searchQuery = if (matchedTags.isEmpty()) query else ""
        )

        val summary = if (matchedTags.isNotEmpty()) {
            "Parsed: " + matchedTags.joinToString(" • ")
        } else {
            "Search: \"$query\""
        }

        return ParsedQueryResult(finalFilter, summary, matchedTags)
    }

    private fun cleanToken(token: String?): String {
        return token.orEmpty().replace(Regex("(?<=\\d)(?:st|nd|rd|th)"), "").trim()
    }

    private fun parseDateTokens(token1: String, token2: String, defaultMonth: Month, defaultYear: Int): LocalDate? {
        val t1 = token1.trim().lowercase(Locale.ROOT)
        val t2 = token2.trim().lowercase(Locale.ROOT)

        val month1 = MONTH_MAP[t1]
        val month2 = MONTH_MAP[t2]
        val day1 = t1.toIntOrNull()
        val day2 = t2.toIntOrNull()

        return when {
            month1 != null && day2 != null -> {
                val maxDay = YearMonth.of(defaultYear, month1).lengthOfMonth()
                LocalDate.of(defaultYear, month1, minOf(day2, maxDay))
            }
            day1 != null && month2 != null -> {
                val maxDay = YearMonth.of(defaultYear, month2).lengthOfMonth()
                LocalDate.of(defaultYear, month2, minOf(day1, maxDay))
            }
            day1 != null && t2.isBlank() -> {
                val maxDay = YearMonth.of(defaultYear, defaultMonth).lengthOfMonth()
                LocalDate.of(defaultYear, defaultMonth, minOf(day1, maxDay))
            }
            month1 != null && t2.isBlank() -> {
                LocalDate.of(defaultYear, month1, 1)
            }
            else -> null
        }
    }
}
