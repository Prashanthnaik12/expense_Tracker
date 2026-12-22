package com.example

import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.service.SmartAnomalyService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartAnomalyServiceTest {

    private fun createTx(id: String, amount: Double, merchant: String = "Test Store"): TransactionItem {
        return TransactionItem(
            id = id,
            amount = amount,
            currency = "INR",
            timestamp = 1755734400000L, // fixed timestamp
            merchantName = merchant,
            category = TransactionCategory.Food,
            paymentMethod = PaymentMethod.UPI
        )
    }

    @Test
    fun testIsAnomalyThresholdCheck() {
        // Total spend 10,000 INR
        val totalSpend = 10000.0

        // 35% of total spend -> > 30% -> anomaly
        val txHigh = createTx("1", 3500.0)
        assertTrue(SmartAnomalyService.isAnomaly(txHigh, totalSpend))

        // 30% of total spend -> not strictly more than 30%
        val txExact30 = createTx("2", 3000.0)
        assertFalse(SmartAnomalyService.isAnomaly(txExact30, totalSpend))

        // 20% of total spend -> not anomaly
        val txLow = createTx("3", 2000.0)
        assertFalse(SmartAnomalyService.isAnomaly(txLow, totalSpend))
    }

    @Test
    fun testEvaluateTransactionReturnsFlagWithCorrectPercentage() {
        val totalSpend = 10000.0
        val tx = createTx("anom_1", 4500.0, "Croma Electronics")

        val flag = SmartAnomalyService.evaluateTransaction(tx, totalSpend)
        assertNotNull(flag)
        assertEquals(45.0, flag!!.percentageOfTotal, 0.001)
        assertEquals("45%", flag.formattedPercentage)
        assertEquals(totalSpend, flag.totalPeriodSpend, 0.001)
        assertEquals(0.30, flag.threshold, 0.001)
        assertTrue(flag.detailedSummary.contains("Croma Electronics"))
        assertTrue(flag.detailedSummary.contains("45%"))
    }

    @Test
    fun testEvaluateTransactionReturnsNullWhenBelowThreshold() {
        val totalSpend = 10000.0
        val tx = createTx("normal_1", 2500.0)

        val flag = SmartAnomalyService.evaluateTransaction(tx, totalSpend)
        assertNull(flag)
    }

    @Test
    fun testDetectAnomaliesInMultipleTransactions() {
        // Total: 10,000 INR
        // tx1: 5,000 (50% -> Anomaly)
        // tx2: 3,500 (35% -> Anomaly)
        // tx3: 1,500 (15% -> Not Anomaly)
        val tx1 = createTx("tx1", 5000.0)
        val tx2 = createTx("tx2", 3500.0)
        val tx3 = createTx("tx3", 1500.0)

        val anomalies = SmartAnomalyService.detectAnomalies(listOf(tx1, tx2, tx3), 10000.0)
        assertEquals(2, anomalies.size)
        assertEquals("tx1", anomalies[0].transaction.id)
        assertEquals(50.0, anomalies[0].percentageOfTotal, 0.001)
        assertEquals("tx2", anomalies[1].transaction.id)
        assertEquals(35.0, anomalies[1].percentageOfTotal, 0.001)
    }

    @Test
    fun testDetectAnomalyMapProvidesFastLookup() {
        val tx1 = createTx("tx1", 4000.0)
        val tx2 = createTx("tx2", 6000.0)
        val map = SmartAnomalyService.detectAnomalyMap(listOf(tx1, tx2), 10000.0)

        assertTrue(map.containsKey("tx1"))
        assertTrue(map.containsKey("tx2"))
        assertEquals("40%", map["tx1"]?.formattedPercentage)
        assertEquals("60%", map["tx2"]?.formattedPercentage)
    }

    @Test
    fun testZeroOrNegativeSpendHandledGracefully() {
        val tx = createTx("tx1", 100.0)
        assertFalse(SmartAnomalyService.isAnomaly(tx, 0.0))
        assertFalse(SmartAnomalyService.isAnomaly(tx, -500.0))
        assertNull(SmartAnomalyService.evaluateTransaction(tx, 0.0))
        assertTrue(SmartAnomalyService.detectAnomalies(listOf(tx), 0.0).isEmpty())
    }
}
