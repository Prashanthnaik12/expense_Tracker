package com.example

import com.example.data.local.ArchivedDayRecord
import com.example.data.local.DailyArchiveLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyArchiveLogicTest {

    @Test
    fun computeDaysToFreeze_freezesLastActiveAndPriorTransactionDaysOnly() {
        val today = LocalDate.of(2026, 12, 22)
        val yesterday = LocalDate.of(2026, 12, 21)
        val twoDaysAgo = LocalDate.of(2026, 12, 20)
        val threeDaysAgo = LocalDate.of(2026, 12, 19)

        val result = DailyArchiveLogic.computeDaysToFreeze(
            today = today,
            lastActiveDay = yesterday,
            transactionDates = setOf(today, yesterday, twoDaysAgo, threeDaysAgo),
            alreadyFrozen = setOf(threeDaysAgo)
        )

        assertEquals(listOf(twoDaysAgo, yesterday), result)
    }

    @Test
    fun computeDaysToFreeze_returnsEmptyWhenAlreadyFrozenOrTodayOnly() {
        val today = LocalDate.of(2026, 12, 22)
        val yesterday = LocalDate.of(2026, 12, 21)

        val result = DailyArchiveLogic.computeDaysToFreeze(
            today = today,
            lastActiveDay = today,
            transactionDates = setOf(today, yesterday),
            alreadyFrozen = setOf(yesterday)
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun archivedDayRecord_roundTripsSerializationCleanly() {
        val original = ArchivedDayRecord(
            date = LocalDate.of(2026, 12, 21),
            totalAmount = 1485.5,
            transactionCount = 4,
            frozenAtMillis = 1797897600100L,
            archiveFilePath = "/data/user/0/com.example/files/daily_archives/DailyLedger_2026-12-21.csv"
        )

        val serialized = DailyArchiveLogic.serializeRecord(original)
        val parsed = DailyArchiveLogic.parseRecord(serialized)

        assertNotNull(parsed)
        assertEquals(original.date, parsed!!.date)
        assertEquals(original.totalAmount, parsed.totalAmount, 0.001)
        assertEquals(original.transactionCount, parsed.transactionCount)
        assertEquals(original.frozenAtMillis, parsed.frozenAtMillis)
        assertEquals(original.archiveFilePath, parsed.archiveFilePath)
    }
}
