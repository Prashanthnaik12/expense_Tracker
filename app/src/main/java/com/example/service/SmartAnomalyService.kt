package com.example.service

import com.example.model.TransactionItem
import java.util.Locale

/**
 * Metadata and details for a transaction flagged as an anomaly.
 */
data class AnomalyFlag(
    val transaction: TransactionItem,
    val percentageOfTotal: Double,       // e.g. 35.5 (meaning 35.5%)
    val totalPeriodSpend: Double,        // Total spend of the selected period
    val threshold: Double = SmartAnomalyService.DEFAULT_THRESHOLD, // e.g. 0.30 (30%)
    val label: String = "Anomaly • ${String.format(Locale.US, "%.0f%%", percentageOfTotal)} of spend"
) {
    val formattedPercentage: String
        get() = String.format(Locale.US, "%.0f%%", percentageOfTotal)

    val detailedSummary: String
        get() = "Transaction of ₹${String.format(Locale.US, "%,.2f", transaction.amount)} at ${transaction.merchantName} accounts for $formattedPercentage of the selected period's spend."
}

/**
 * 'Smart Anomaly' service that detects and flags any single transaction
 * representing more than 30% of the selected period's total spending.
 */
object SmartAnomalyService {
    const val DEFAULT_THRESHOLD: Double = 0.30 // 30% of selected period's total spending

    /**
     * Checks whether a single transaction represents more than the threshold (default 30%)
     * of the selected period's total spending.
     */
    fun isAnomaly(
        transaction: TransactionItem,
        totalPeriodSpend: Double,
        threshold: Double = DEFAULT_THRESHOLD
    ): Boolean {
        if (totalPeriodSpend <= 0.0 || transaction.amount <= 0.0) return false
        val ratio = transaction.amount / totalPeriodSpend
        return ratio > threshold
    }

    /**
     * Evaluates a single transaction against the total period spend and returns an [AnomalyFlag]
     * if it represents more than 30% of the total spending.
     */
    fun evaluateTransaction(
        transaction: TransactionItem,
        totalPeriodSpend: Double,
        threshold: Double = DEFAULT_THRESHOLD
    ): AnomalyFlag? {
        if (!isAnomaly(transaction, totalPeriodSpend, threshold)) return null

        val percentage = (transaction.amount / totalPeriodSpend) * 100.0
        return AnomalyFlag(
            transaction = transaction,
            percentageOfTotal = percentage,
            totalPeriodSpend = totalPeriodSpend,
            threshold = threshold
        )
    }

    /**
     * Evaluates a collection of transactions against the selected period's total spending.
     * Flags and returns all transactions exceeding the threshold (>30%).
     *
     * If [totalPeriodSpend] is omitted, it defaults to the sum of transaction amounts.
     */
    fun detectAnomalies(
        transactions: List<TransactionItem>,
        totalPeriodSpend: Double = transactions.sumOf { it.amount },
        threshold: Double = DEFAULT_THRESHOLD,
        requireMultipleTransactions: Boolean = true
    ): List<AnomalyFlag> {
        if (totalPeriodSpend <= 0.0 || transactions.isEmpty()) return emptyList()
        if (requireMultipleTransactions && transactions.size < 2) return emptyList()

        return transactions
            .mapNotNull { evaluateTransaction(it, totalPeriodSpend, threshold) }
            .sortedByDescending { it.transaction.amount }
    }

    /**
     * Returns a lookup map from transactionId to [AnomalyFlag] for fast O(1) query in UI cards.
     */
    fun detectAnomalyMap(
        transactions: List<TransactionItem>,
        totalPeriodSpend: Double = transactions.sumOf { it.amount },
        threshold: Double = DEFAULT_THRESHOLD,
        requireMultipleTransactions: Boolean = true
    ): Map<String, AnomalyFlag> {
        return detectAnomalies(transactions, totalPeriodSpend, threshold, requireMultipleTransactions)
            .associateBy { it.transaction.id }
    }
}
