package com.example.engine

import com.example.model.PaymentMethod
import com.example.model.TransactionItem
import com.example.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Single row inside the exact 5-column Daily 3D Ledger Table.
 */
data class DailyLedgerRow(
    val sn: Int,
    val dateTimeText: String,
    val amount: Double,
    val merchantName: String,
    val upiApp: String,
    val transaction: TransactionItem,
    val timeOnlyText: String = dateTimeText,
    val dateOnlyText: String = ""
)

/**
 * Immutable daily ledger snapshot bounded strictly to 12:00:00.000 AM – 11:59:59.999 PM
 * for a single calendar date.
 */
data class DailyLedgerTable(
    val date: LocalDate,
    val rows: List<DailyLedgerRow>,
    val totalAmount: Double
)

object DailyLedgerHelper {

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault())
    private val timeOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val dateOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())

    /**
     * Formats INR amounts cleanly for the 3D Daily Ledger table:
     * whole rupees show as "₹180" / "₹1,250", while fractional values show "₹180.50".
     */
    fun formatLedgerAmount(amount: Double): String {
        val isWhole = kotlin.math.abs(amount - kotlin.math.round(amount)) < 0.005
        val inLocale = Locale("en", "IN")
        return if (isWhole) {
            "₹%,.0f".format(inLocale, amount)
        } else {
            "₹%,.2f".format(inLocale, amount)
        }
    }

    val selectableUpiApps: List<String> = listOf(
        "Google Pay",
        "PhonePe",
        "Paytm",
        "BHIM",
        "Amazon Pay",
        "CRED",
        "WhatsApp Pay",
        "PayZapp",
        "MobiKwik",
        "Slice",
        "super.money",
        "Navi",
        "FamPay",
        "Tata Neu",
        "Airtel Pay",
        "Freecharge",
        "JioPay",
        "Jupiter",
        "Fi Money",
        "POP UPI",
        "Groww Pay",
        "Samsung Pay",
        "BharatPe"
    )

    /**
     * Resolves a concise, standardized UPI App / Payment Badge label from a transaction.
     * Uses word-boundary safe detection so words like "credited" never false-match "CRED".
     */
    fun extractUpiApp(transaction: TransactionItem): String {
        val raw = transaction.notes.orEmpty()
        val detected = if (raw.isNotBlank()) com.example.service.UpiParserService.detectSpecificUpiApp(raw) else null
        return when (detected) {
            "Google Pay" -> "GPay"
            "PhonePe" -> "PhonePe"
            "Paytm UPI" -> "Paytm"
            "BHIM UPI" -> "BHIM"
            "CRED UPI" -> "CRED"
            "Amazon Pay" -> "Amazon Pay"
            "WhatsApp Pay" -> "WhatsApp"
            "PayZapp" -> "PayZapp"
            "Samsung Pay" -> "Samsung Pay"
            "BharatPe" -> "BharatPe"
            "Navi UPI" -> "Navi"
            "MobiKwik" -> "MobiKwik"
            "Slice" -> "Slice"
            "super.money" -> "super.money"
            "FamPay" -> "FamPay"
            "Tata Neu" -> "Tata Neu"
            "Airtel Pay" -> "Airtel Pay"
            "Freecharge" -> "Freecharge"
            "JioPay" -> "JioPay"
            "Jupiter" -> "Jupiter"
            "Fi Money" -> "Fi Money"
            "POP UPI" -> "POP UPI"
            "Groww Pay" -> "Groww Pay"
            else -> when (transaction.paymentMethod) {
                PaymentMethod.UPI -> "UPI"
                PaymentMethod.CASH -> "Cash"
                PaymentMethod.DEBIT_CARD -> "Debit Card"
                PaymentMethod.CREDIT_CARD -> "Credit Card"
                PaymentMethod.NET_BANKING -> "Net Banking"
            }
        }
    }

    /**
     * Maps a short badge label back to the full display label used in selectors.
     */
    fun resolveSelectableUpiApp(transaction: TransactionItem?): String {
        if (transaction == null) return "Google Pay"
        return when (extractUpiApp(transaction)) {
            "GPay" -> "Google Pay"
            "PhonePe" -> "PhonePe"
            "Paytm" -> "Paytm"
            "BHIM" -> "BHIM"
            "Amazon Pay" -> "Amazon Pay"
            "CRED" -> "CRED"
            "WhatsApp" -> "WhatsApp Pay"
            "PayZapp" -> "PayZapp"
            "Samsung Pay" -> "Samsung Pay"
            "BharatPe" -> "BharatPe"
            "MobiKwik" -> "MobiKwik"
            "Slice" -> "Slice"
            "super.money" -> "super.money"
            "Navi" -> "Navi"
            "FamPay" -> "FamPay"
            "Tata Neu" -> "Tata Neu"
            "Airtel Pay" -> "Airtel Pay"
            "Freecharge" -> "Freecharge"
            "JioPay" -> "JioPay"
            "Jupiter" -> "Jupiter"
            "Fi Money" -> "Fi Money"
            "POP UPI" -> "POP UPI"
            "Groww Pay" -> "Groww Pay"
            else -> "Google Pay"
        }
    }

    /**
     * Ensures the saved notes string retains the selected UPI app tag when payment method is UPI,
     * replacing any prior auto-synced `(App)` or `UPI via App` tag while preserving references.
     */
    fun mergeUpiAppIntoNotes(
        paymentMethod: PaymentMethod,
        selectedUpiApp: String,
        existingNotes: String
    ): String? {
        val trimmed = existingNotes.trim()
        if (paymentMethod != PaymentMethod.UPI) {
            return trimmed.ifBlank { null }
        }
        if (trimmed.isBlank()) {
            return "UPI via $selectedUpiApp"
        }
        val viaRegex = Regex("""(?i)(UPI\s+via\s+)([^•\n]+?)(\s*(?:•|\n|$))""")
        if (viaRegex.containsMatchIn(trimmed)) {
            return viaRegex.replaceFirst(trimmed, "$1$selectedUpiApp$3")
        }
        val hasKnownApp = com.example.service.UpiParserService.detectSpecificUpiApp(trimmed) != null
        val parenRegex = Regex("""\(([^)]+)\)""")
        val parenMatch = parenRegex.findAll(trimmed).firstOrNull { match ->
            val inside = match.groupValues[1]
            inside.equals("UPI", ignoreCase = true) ||
                com.example.service.UpiParserService.detectSpecificUpiApp(inside) != null
        }
        if (parenMatch != null) {
            return trimmed.replaceRange(parenMatch.range, "($selectedUpiApp)")
        }
        return if (hasKnownApp) {
            trimmed
        } else {
            "UPI via $selectedUpiApp • $trimmed"
        }
    }

    /**
     * Builds the exact 5-column ledger table for [date] (strictly 12:00:00.000 AM – 11:59:59.999 PM).
     * Rows are ordered chronologically ascending so SN starts at 1 for the first transaction of the day.
     */
    fun buildDailyLedger(
        date: LocalDate,
        transactions: List<TransactionItem>,
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId,
        transactionType: TransactionType = TransactionType.DEBIT
    ): DailyLedgerTable {
        val startMs = AnalyticsEngine.toStartOfDay(date, zoneId)
        val endMs = AnalyticsEngine.toEndOfDay(date, zoneId)

        val dayTransactions = transactions
            .filter { it.timestamp in startMs..endMs && it.type == transactionType }
            .sortedBy { it.timestamp }

        val rows = dayTransactions.mapIndexed { index, tx ->
            val zoned = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId)
            val formattedTime = zoned.format(dateTimeFormatter)
            DailyLedgerRow(
                sn = index + 1,
                dateTimeText = formattedTime,
                amount = tx.amount,
                merchantName = tx.merchantName.ifBlank { "UPI Merchant" },
                upiApp = extractUpiApp(tx),
                transaction = tx,
                timeOnlyText = zoned.format(timeOnlyFormatter),
                dateOnlyText = zoned.format(dateOnlyFormatter)
            )
        }

        return DailyLedgerTable(
            date = date,
            rows = rows,
            totalAmount = rows.sumOf { it.amount }
        )
    }
}
