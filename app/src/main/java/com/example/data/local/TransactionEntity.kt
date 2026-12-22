package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"], name = "idx_tx_timestamp"),
        Index(value = ["timestamp", "category"], name = "idx_tx_range_cat"),
        Index(value = ["timestamp", "merchant_name"], name = "idx_tx_range_merchant")
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "currency", defaultValue = "INR")
    val currency: String = "INR",

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "merchant_name")
    val merchantName: String,

    @ColumnInfo(name = "category")
    val category: String,

    @ColumnInfo(name = "payment_method")
    val paymentMethod: String,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "is_recurring", defaultValue = "0")
    val isRecurring: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "transaction_type", defaultValue = "DEBIT")
    val transactionType: String = "DEBIT"
) {
    fun toDomain(): TransactionItem {
        return TransactionItem(
            id = id,
            amount = amount,
            currency = currency,
            timestamp = timestamp,
            merchantName = merchantName,
            category = TransactionCategory.fromString(category),
            paymentMethod = PaymentMethod.fromString(paymentMethod),
            notes = notes,
            isRecurring = isRecurring,
            createdAt = createdAt,
            type = TransactionType.fromString(transactionType)
        )
    }

    companion object {
        fun fromDomain(item: TransactionItem): TransactionEntity {
            return TransactionEntity(
                id = item.id,
                amount = item.amount,
                currency = item.currency,
                timestamp = item.timestamp,
                merchantName = item.merchantName,
                category = item.category.name,
                paymentMethod = item.paymentMethod.name,
                notes = item.notes,
                isRecurring = item.isRecurring,
                createdAt = item.createdAt,
                transactionType = item.type.name
            )
        }
    }
}
