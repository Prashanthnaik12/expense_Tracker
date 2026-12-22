package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class TransactionCategory(val displayName: String, val color: Color) {
    Food("Food", Color(0xFFF97316)),
    Groceries("Groceries", Color(0xFF10B981)),
    Shopping("Shopping", Color(0xFFEC4899)),
    Fuel("Fuel", Color(0xFFEAB308)),
    Transport("Transport", Color(0xFF06B6D4)),
    Bills("Bills", Color(0xFF8B5CF6)),
    Medical("Medical", Color(0xFFEF4444)),
    Entertainment("Entertainment", Color(0xFF6366F1)),
    Travel("Travel", Color(0xFF14B8A6)),
    Other("Other", Color(0xFF64748B));

    val icon: ImageVector
        get() = when (this) {
            Food -> Icons.Default.Fastfood
            Groceries -> Icons.Default.ShoppingCart
            Shopping -> Icons.Default.ShoppingBag
            Fuel -> Icons.Default.LocalGasStation
            Transport -> Icons.Default.DirectionsCar
            Bills -> Icons.Default.ReceiptLong
            Medical -> Icons.Default.LocalHospital
            Entertainment -> Icons.Default.Movie
            Travel -> Icons.Default.Flight
            Other -> Icons.Default.MoreHoriz
        }

    companion object {
        fun fromString(value: String): TransactionCategory {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) } ?: Other
        }
    }
}

enum class TransactionType(val displayName: String) {
    DEBIT("Expense"),
    CREDIT("Received");

    companion object {
        fun fromString(value: String?): TransactionType {
            return if (value.equals("CREDIT", ignoreCase = true) ||
                value.equals("RECEIVED", ignoreCase = true) ||
                value.equals("INCOME", ignoreCase = true)
            ) {
                CREDIT
            } else {
                DEBIT
            }
        }
    }
}

enum class PaymentMethod(val displayName: String) {
    UPI("UPI"),
    CASH("Cash"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    NET_BANKING("Net Banking");

    companion object {
        fun fromString(value: String): PaymentMethod {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) } ?: UPI
        }
    }
}
