package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.TransactionItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * BroadcastReceiver listening to incoming SMS broadcasts (SMS_RECEIVED).
 * Parses UPI/Bank debit SMS in real-time and saves them as transactions.
 */
class UpiSmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "UpiSmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract SMS messages from intent", e)
            return
        }

        if (messages.isNullOrEmpty()) return

        val fullBody = buildString {
            for (sms in messages) {
                append(sms.displayMessageBody ?: "")
            }
        }

        val parsed = UpiParserService.parseUpiMessage(fullBody) ?: return

        // Only record transactions with valid positive amount
        if (parsed.amount <= 0.0) return

        val timestamp = messages.firstOrNull()?.timestampMillis?.takeIf { it > 0 } ?: System.currentTimeMillis()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val existing = db.transactionDao().getAllTransactionsList()

                // Prevent duplicate insertion
                val isDuplicate = existing.any { tx ->
                    (parsed.upiRef != null && tx.notes?.contains(parsed.upiRef) == true) ||
                    (Math.abs(tx.timestamp - timestamp) < 120_000 && Math.abs(tx.amount - parsed.amount) < 0.01)
                }

                if (!isDuplicate) {
                    val newItem = TransactionItem(
                        id = UUID.randomUUID().toString(),
                        amount = parsed.amount,
                        currency = "INR",
                        timestamp = timestamp,
                        merchantName = parsed.merchantName,
                        category = parsed.category,
                        paymentMethod = PaymentMethod.UPI,
                        notes = "Auto-synced from SMS (${parsed.upiApp})${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}",
                        isRecurring = false,
                        createdAt = System.currentTimeMillis()
                    )
                    db.transactionDao().insertTransaction(TransactionEntity.fromDomain(newItem))
                    Log.d(TAG, "Recorded new UPI transaction of ₹${parsed.amount} to ${parsed.merchantName}")
                    NotificationHelper.showTransactionLoggedNotification(context, newItem)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving auto-parsed SMS transaction", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
