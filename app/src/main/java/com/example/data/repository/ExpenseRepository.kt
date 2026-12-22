package com.example.data.repository

import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.engine.AnalyticsEngine
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class ExpenseRepository(private val dao: TransactionDao) {

    val allTransactions: Flow<List<TransactionItem>> = dao.getAllTransactions().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun insertTransaction(item: TransactionItem) {
        dao.insertTransaction(TransactionEntity.fromDomain(item))
    }

    suspend fun updateTransaction(item: TransactionItem) {
        dao.updateTransaction(TransactionEntity.fromDomain(item))
    }

    suspend fun deleteTransaction(id: String) {
        dao.deleteById(id)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }

    suspend fun seedSampleDataIfEmpty(referenceTime: Long = System.currentTimeMillis()) {
        // Intentionally kept as no-op to guarantee fresh installs start with zero transactions
    }

    suspend fun resetToSampleData(referenceTime: Long = System.currentTimeMillis()) {
        dao.deleteAll()
        seedSampleData(referenceTime)
    }

    private suspend fun seedSampleData(referenceTime: Long) {
        val zoneId = ZoneId.systemDefault()
        val today = AnalyticsEngine.toLocalDate(referenceTime, zoneId)

        val samples = mutableListOf<TransactionItem>()

        fun addTx(
            daysAgo: Long,
            hour: Int,
            minute: Int,
            merchant: String,
            amount: Double,
            category: TransactionCategory,
            paymentMethod: PaymentMethod,
            notes: String? = null,
            isRecurring: Boolean = false
        ) {
            val date = today.minusDays(daysAgo)
            val time = date.atTime(hour, minute).atZone(zoneId).toInstant().toEpochMilli()
            samples.add(
                TransactionItem(
                    id = UUID.randomUUID().toString(),
                    amount = amount,
                    currency = "INR",
                    timestamp = time,
                    merchantName = merchant,
                    category = category,
                    paymentMethod = paymentMethod,
                    notes = notes,
                    isRecurring = isRecurring,
                    createdAt = time
                )
            )
        }

        // --- Current Month (days 0 to 20 days ago) ---
        // Day 0 (Today)
        addTx(0, 9, 30, "Prashanth Provision Store", 480.0, TransactionCategory.Groceries, PaymentMethod.UPI, "Morning dairy & bread")
        addTx(0, 13, 15, "Swiggy", 390.0, TransactionCategory.Food, PaymentMethod.UPI, "Biryani lunch")

        // Day 1 (Yesterday)
        addTx(1, 10, 0, "Uber", 220.0, TransactionCategory.Transport, PaymentMethod.UPI, "Ride to office")
        addTx(1, 19, 45, "Shell Fuel Station", 1600.0, TransactionCategory.Fuel, PaymentMethod.CREDIT_CARD, "Full tank petrol")

        // Day 2 (Two days ago) - ZERO SPEND DAY (deliberately no transactions to demonstrate zero-spend visualizer)

        // Day 3
        addTx(3, 12, 30, "Zomato", 520.0, TransactionCategory.Food, PaymentMethod.UPI, "Pasta & garlic bread")
        addTx(3, 17, 20, "Apollo Pharmacy", 650.0, TransactionCategory.Medical, PaymentMethod.DEBIT_CARD, "Vitamins and first aid")

        // Day 4 - Weekend (Saturday)
        addTx(4, 11, 0, "Reliance Smart", 3150.0, TransactionCategory.Groceries, PaymentMethod.CREDIT_CARD, "Bi-weekly household supplies")
        addTx(4, 18, 30, "BookMyShow", 950.0, TransactionCategory.Entertainment, PaymentMethod.UPI, "Movie tickets for two")

        // Day 5 - Weekend (Sunday)
        addTx(5, 14, 0, "Punjab Grill", 2400.0, TransactionCategory.Food, PaymentMethod.CREDIT_CARD, "Family Sunday dinner")
        addTx(5, 16, 45, "Starbucks", 580.0, TransactionCategory.Food, PaymentMethod.UPI, "Cold brew & muffin")

        // Day 6 & 7 - ZERO SPEND DAYS (Demonstrating a 2-day zero spend streak!)

        // Day 8
        addTx(8, 9, 15, "Metro Card Recharge", 500.0, TransactionCategory.Transport, PaymentMethod.UPI, "Monthly commute pass")
        addTx(8, 11, 45, "Prashanth Provision Store", 1120.0, TransactionCategory.Groceries, PaymentMethod.CASH, "Weekly pantry items")

        // Day 9
        addTx(9, 10, 30, "BESCOM Electricity Bill", 2450.0, TransactionCategory.Bills, PaymentMethod.NET_BANKING, "August electricity bill", isRecurring = true)

        // Day 10
        addTx(10, 15, 0, "Airtel Broadband", 1179.0, TransactionCategory.Bills, PaymentMethod.UPI, "Fiber 200Mbps monthly plan", isRecurring = true)
        addTx(10, 18, 30, "Amazon India", 1450.0, TransactionCategory.Shopping, PaymentMethod.CREDIT_CARD, "Wireless ergonomic mouse")

        // Day 11
        addTx(11, 13, 0, "Chai Point", 180.0, TransactionCategory.Food, PaymentMethod.UPI, "Ginger tea & samosa")

        // Day 12 - Weekend
        addTx(12, 17, 0, "Croma Electronics", 5200.0, TransactionCategory.Shopping, PaymentMethod.CREDIT_CARD, "Noise cancelling headphones (Anomaly >30%)")

        // Day 13 - Weekend
        addTx(13, 12, 30, "McDonald's", 680.0, TransactionCategory.Food, PaymentMethod.UPI, "Burgers & fries combo")

        // Day 14
        addTx(14, 8, 30, "Shell Fuel Station", 1400.0, TransactionCategory.Fuel, PaymentMethod.UPI, "Bike fuel")

        // Day 15 - ZERO SPEND DAY

        // Day 16
        addTx(16, 11, 0, "Netflix Subscription", 649.0, TransactionCategory.Entertainment, PaymentMethod.CREDIT_CARD, "Premium Ultra HD plan", isRecurring = true)
        addTx(16, 16, 20, "Uber", 310.0, TransactionCategory.Transport, PaymentMethod.UPI, "Ride from airport")

        // Day 18
        addTx(18, 14, 15, "Prashanth Provision Store", 890.0, TransactionCategory.Groceries, PaymentMethod.UPI, "Snacks & pulses")

        // Day 20
        addTx(20, 10, 0, "Apollo Pharmacy", 420.0, TransactionCategory.Medical, PaymentMethod.CASH, "Pain relief spray")

        // --- Prior Period (days 21 to 45 days ago) to support Equivalent Period Comparison! ---
        addTx(22, 10, 0, "Prashanth Provision Store", 1300.0, TransactionCategory.Groceries, PaymentMethod.UPI, "Groceries")
        addTx(23, 14, 0, "Swiggy", 450.0, TransactionCategory.Food, PaymentMethod.UPI, "Lunch")
        addTx(25, 9, 30, "Shell Fuel Station", 1500.0, TransactionCategory.Fuel, PaymentMethod.UPI, "Fuel")
        addTx(26, 12, 0, "BESCOM Electricity Bill", 2300.0, TransactionCategory.Bills, PaymentMethod.NET_BANKING, "Electricity bill", isRecurring = true)
        addTx(27, 18, 0, "Reliance Smart", 2800.0, TransactionCategory.Groceries, PaymentMethod.CREDIT_CARD, "Monthly grocery haul")
        addTx(29, 20, 0, "Zomato", 620.0, TransactionCategory.Food, PaymentMethod.UPI, "Dinner")
        addTx(31, 15, 0, "Amazon India", 2100.0, TransactionCategory.Shopping, PaymentMethod.CREDIT_CARD, "Books and desk lamp")
        addTx(33, 11, 0, "Airtel Broadband", 1179.0, TransactionCategory.Bills, PaymentMethod.UPI, "Internet", isRecurring = true)
        addTx(35, 17, 30, "Indigo Airlines", 4800.0, TransactionCategory.Travel, PaymentMethod.CREDIT_CARD, "Flight to Mumbai")
        addTx(38, 13, 0, "Starbucks", 490.0, TransactionCategory.Food, PaymentMethod.UPI, "Coffee")
        addTx(40, 10, 0, "Uber", 340.0, TransactionCategory.Transport, PaymentMethod.UPI, "Taxi")
        addTx(42, 16, 0, "Apollo Pharmacy", 750.0, TransactionCategory.Medical, PaymentMethod.UPI, "Medicines")

        dao.insertAll(samples.map { TransactionEntity.fromDomain(it) })
    }
}
