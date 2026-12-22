package com.example

import com.example.engine.AnalyticsEngine
import com.example.engine.DailyLedgerHelper
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

class DailyLedgerHelperTest {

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
        date: LocalDate = day,
        type: TransactionType = TransactionType.DEBIT
    ): TransactionItem {
        val ts = date.atTime(hour, minute, 0).atZone(zone).toInstant().toEpochMilli()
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
    fun buildDailyLedger_startsSerialAtOneAndExcludesOtherDays() {
        val list = listOf(
            tx("late", 21, 15, 450.0, "Zomato", notes = "UPI via PhonePe • Ref: 123"),
            tx("prev", 23, 59, 999.0, "Yesterday Store", date = day.minusDays(1)),
            tx("early", 8, 5, 25.0, "Chai Point", notes = "UPI via Google Pay"),
            tx("mid", 13, 30, 180.0, "Swiggy", notes = "Auto-synced from SMS (Paytm UPI)"),
            tx("next", 0, 0, 500.0, "Tomorrow Store", date = day.plusDays(1))
        )

        val table = DailyLedgerHelper.buildDailyLedger(day, list, zone)

        assertEquals(3, table.rows.size)
        assertEquals(listOf(1, 2, 3), table.rows.map { it.sn })
        assertEquals(listOf("Chai Point", "Swiggy", "Zomato"), table.rows.map { it.merchantName })
        assertEquals(listOf("GPay", "Paytm", "PhonePe"), table.rows.map { it.upiApp })
        assertEquals(655.0, table.totalAmount, 0.001)
    }

    @Test
    fun buildDailyLedger_emptyDayReturnsZeroTotal() {
        val table = DailyLedgerHelper.buildDailyLedger(day, emptyList(), zone)
        assertTrue(table.rows.isEmpty())
        assertEquals(0.0, table.totalAmount, 0.001)
    }

    @Test
    fun extractUpiApp_mapsAllCommonAppsAndFallbackMethods() {
        assertEquals("GPay", DailyLedgerHelper.extractUpiApp(tx("1", 10, 0, 10.0, "A", notes = "UPI via Google Pay")))
        assertEquals("GPay", DailyLedgerHelper.extractUpiApp(tx("2", 10, 0, 10.0, "A", notes = "merchant@okaxis")))
        assertEquals("PhonePe", DailyLedgerHelper.extractUpiApp(tx("3", 10, 0, 10.0, "A", notes = "Auto-synced (PhonePe)")))
        assertEquals("Paytm", DailyLedgerHelper.extractUpiApp(tx("4", 10, 0, 10.0, "A", notes = "Paytm UPI")))
        assertEquals("BHIM", DailyLedgerHelper.extractUpiApp(tx("5", 10, 0, 10.0, "A", notes = "UPI via BHIM")))
        assertEquals("Amazon Pay", DailyLedgerHelper.extractUpiApp(tx("6", 10, 0, 10.0, "A", notes = "Auto-saved (Amazon Pay)")))
        assertEquals("CRED", DailyLedgerHelper.extractUpiApp(tx("7", 10, 0, 10.0, "A", notes = "CRED UPI")))
        assertEquals("Cash", DailyLedgerHelper.extractUpiApp(tx("8", 10, 0, 10.0, "A", method = PaymentMethod.CASH)))
        assertEquals("Credit Card", DailyLedgerHelper.extractUpiApp(tx("9", 10, 0, 10.0, "A", method = PaymentMethod.CREDIT_CARD)))
        assertEquals("Debit Card", DailyLedgerHelper.extractUpiApp(tx("10", 10, 0, 10.0, "A", method = PaymentMethod.DEBIT_CARD)))
        assertEquals("Net Banking", DailyLedgerHelper.extractUpiApp(tx("11", 10, 0, 10.0, "A", method = PaymentMethod.NET_BANKING)))
        assertEquals("UPI", DailyLedgerHelper.extractUpiApp(tx("12", 10, 0, 10.0, "A", method = PaymentMethod.UPI)))
    }

    @Test
    fun mergeUpiAppIntoNotes_updatesViaTagAndPreservesRefs() {
        assertEquals(
            "UPI via PhonePe • Ref: 12345",
            DailyLedgerHelper.mergeUpiAppIntoNotes(
                PaymentMethod.UPI,
                "PhonePe",
                "UPI via Google Pay • Ref: 12345"
            )
        )
        assertEquals(
            "UPI via BHIM • Lunch with team",
            DailyLedgerHelper.mergeUpiAppIntoNotes(
                PaymentMethod.UPI,
                "BHIM",
                "Lunch with team"
            )
        )
        assertEquals(
            "Paid cash at counter",
            DailyLedgerHelper.mergeUpiAppIntoNotes(
                PaymentMethod.CASH,
                "Google Pay",
                "Paid cash at counter"
            )
        )
        assertEquals(
            "Auto-synced from SMS (PhonePe) • Ref: 99887766",
            DailyLedgerHelper.mergeUpiAppIntoNotes(
                PaymentMethod.UPI,
                "PhonePe",
                "Auto-synced from SMS (UPI) • Ref: 99887766"
            )
        )
        assertEquals(
            "Auto-captured (Paytm) • Ref: 11223344",
            DailyLedgerHelper.mergeUpiAppIntoNotes(
                PaymentMethod.UPI,
                "Paytm",
                "Auto-captured (Google Pay) • Ref: 11223344"
            )
        )
    }

    @Test
    fun formatLedgerAmount_andTimestampFields_matchDisplayFormat() {
        assertEquals("₹180", DailyLedgerHelper.formatLedgerAmount(180.0))
        assertEquals("₹1,250", DailyLedgerHelper.formatLedgerAmount(1250.0))
        assertEquals("₹180.50", DailyLedgerHelper.formatLedgerAmount(180.5))

        val item = tx("t1", 10, 24, 180.0, "Chai & Snacks Corner", notes = "UPI via GPay")
        val row = DailyLedgerHelper.buildDailyLedger(day, listOf(item), zone).rows.single()
        assertEquals("10:24 AM", row.timeOnlyText.uppercase())
        assertEquals("21 Dec", row.dateOnlyText)
    }

    @Test
    fun buildDailyLedger_strictlySeparatesDebitAndCreditLedgers() {
        val mixed = listOf(
            tx("d1", 9, 0, 150.0, "Chai Point", type = TransactionType.DEBIT),
            tx("c1", 10, 0, 2500.0, "Rahul Sharma", notes = "UPI via GPay", type = TransactionType.CREDIT),
            tx("d2", 13, 0, 350.0, "Swiggy", type = TransactionType.DEBIT),
            tx("c2", 18, 0, 499.0, "Amazon Refund", notes = "Refund • PhonePe", type = TransactionType.CREDIT)
        )

        val debitLedger = DailyLedgerHelper.buildDailyLedger(day, mixed, zone, TransactionType.DEBIT)
        assertEquals(2, debitLedger.rows.size)
        assertEquals(500.0, debitLedger.totalAmount, 0.001)
        assertEquals(listOf("Chai Point", "Swiggy"), debitLedger.rows.map { it.merchantName })
        assertEquals(listOf(1, 2), debitLedger.rows.map { it.sn })

        val creditLedger = DailyLedgerHelper.buildDailyLedger(day, mixed, zone, TransactionType.CREDIT)
        assertEquals(2, creditLedger.rows.size)
        assertEquals(2999.0, creditLedger.totalAmount, 0.001)
        assertEquals(listOf("Rahul Sharma", "Amazon Refund"), creditLedger.rows.map { it.merchantName })
        assertEquals(listOf(1, 2), creditLedger.rows.map { it.sn })
    }
}
