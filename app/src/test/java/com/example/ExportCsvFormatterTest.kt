package com.example

import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.service.ExportService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

class ExportCsvFormatterTest {

    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, Month.DECEMBER, 21)

    private fun tx(
        id: String,
        hour: Int,
        minute: Int,
        amount: Double,
        merchant: String,
        method: PaymentMethod = PaymentMethod.UPI,
        notes: String? = null,
        type: TransactionType = TransactionType.DEBIT
    ): TransactionItem {
        val ts = day.atTime(hour, minute, 0).atZone(zone).toInstant().toEpochMilli()
        return TransactionItem(
            id = id,
            amount = amount,
            timestamp = ts,
            merchantName = merchant,
            category = TransactionCategory.Food,
            paymentMethod = method,
            notes = notes,
            type = type
        )
    }

    @Test
    fun buildLedgerCsvContent_hasExactFiveColumnsChronologicalSnAndTotalRow() {
        val entries = listOf(
            tx("2", 20, 45, 450.50, "Sharma, Chai & Co.", notes = "UPI via PhonePe • Ref: 99"),
            tx("1", 8, 10, 120.00, "Swiggy", notes = "UPI via Google Pay"),
            tx("3", 22, 5, 30.00, "Metro", method = PaymentMethod.CASH)
        )

        val csv = ExportService.buildLedgerCsvContent(
            transactions = entries,
            summaryLabel = "21 Dec 2026 (12:00 AM - 11:59 PM)",
            zoneId = zone
        )
        val lines = csv.trimEnd().split("\r\n")

        // Header + 3 rows + Total Amount = summary row
        assertEquals(5, lines.size)
        assertEquals("SN,Date & Time,Transaction Amount,Merchant Name,UPI App", lines[0])

        // SN 1 is earliest (08:10 Swiggy GPay)
        assertTrue(lines[1].startsWith("1,"))
        assertTrue(lines[1].contains("120.00"))
        assertTrue(lines[1].contains("Swiggy"))
        assertTrue(lines[1].endsWith(",GPay"))

        // SN 2 escapes merchant comma cleanly
        assertTrue(lines[2].startsWith("2,"))
        assertTrue(lines[2].contains("450.50"))
        assertTrue(lines[2].contains("\"Sharma, Chai & Co.\""))
        assertTrue(lines[2].endsWith(",PhonePe"))

        // SN 3 cash fallback
        assertTrue(lines[3].startsWith("3,"))
        assertTrue(lines[3].endsWith(",Cash"))

        // Bottom summary row
        assertTrue(lines[4].startsWith("Total Amount =,"))
        assertTrue(lines[4].contains("21 Dec 2026 (12:00 AM - 11:59 PM)"))
        assertTrue(lines[4].contains("600.50"))
    }

    @Test
    fun buildLedgerCsvContent_emptyDayExportsHeaderAndZeroTotalRow() {
        val csv = ExportService.buildLedgerCsvContent(
            transactions = emptyList(),
            summaryLabel = "21 Dec 2026",
            zoneId = zone
        )
        val lines = csv.trimEnd().split("\r\n")

        assertEquals(2, lines.size)
        assertEquals("SN,Date & Time,Transaction Amount,Merchant Name,UPI App", lines[0])
        assertTrue(lines[1].startsWith("Total Amount =,"))
        assertTrue(lines[1].contains("0.00"))
    }

    @Test
    fun buildLedgerCsvContent_separatesExpensesAndReceivedMoney() {
        val mixed = listOf(
            tx("d1", 9, 0, 200.0, "Swiggy", notes = "UPI via GPay", type = TransactionType.DEBIT),
            tx("c1", 11, 0, 1500.0, "Rahul", notes = "UPI via PhonePe", type = TransactionType.CREDIT)
        )

        val expenseCsv = ExportService.buildLedgerCsvContent(mixed, "21 Dec", zone, isCreditLedger = false)
        val expenseLines = expenseCsv.trimEnd().split("\r\n")
        assertEquals(3, expenseLines.size)
        assertEquals("SN,Date & Time,Transaction Amount,Merchant Name,UPI App", expenseLines[0])
        assertTrue(expenseLines[1].contains("Swiggy"))
        assertTrue(expenseLines[2].startsWith("Total Amount =,"))
        assertTrue(expenseLines[2].contains("200.00"))

        val receivedCsv = ExportService.buildLedgerCsvContent(mixed, "21 Dec", zone, isCreditLedger = true)
        val receivedLines = receivedCsv.trimEnd().split("\r\n")
        assertEquals(3, receivedLines.size)
        assertEquals("SN,Date & Time,Amount Received,Sender / Source,UPI App", receivedLines[0])
        assertTrue(receivedLines[1].contains("Rahul"))
        assertTrue(receivedLines[2].startsWith("Total Received =,"))
        assertTrue(receivedLines[2].contains("1,500.00"))
    }
}
