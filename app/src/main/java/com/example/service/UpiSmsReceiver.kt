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
import kotlinx.coroutines.sync.withLock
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

        val senderAddress = messages.firstOrNull()?.displayOriginatingAddress
        val parsed = UpiParserService.parseUpiMessage(fullBody, senderAddress) ?: return

        // Only record transactions with valid positive amount
        if (parsed.amount <= 0.0) return

        val timestamp = messages.firstOrNull()?.timestampMillis?.takeIf { it > 0 } ?: System.currentTimeMillis()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                UpiDeduplicationHelper.saveMutex.withLock {
                    val db = AppDatabase.getDatabase(context)
                    val existing = db.transactionDao().getAllTransactionsList()

                    // Match existing duplicate (UTR first, then exact same amount within 3 min,
                    // or enrich a generic "UPI" row within 10 min when this SMS names the app)
                    val duplicate = UpiDeduplicationHelper.findMatchingEntity(existing, parsed, timestamp)
                        ?: if (parsed.upiApp != "UPI") {
                            UpiDeduplicationHelper.findGenericAppEntityToEnrich(
                                existingList = existing,
                                amount = parsed.amount,
                                type = parsed.type,
                                timestamp = timestamp
                            )
                        } else {
                            null
                        }

                    if (duplicate != null) {
                        val enriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(
                            existing = duplicate,
                            parsed = parsed,
                            preferredAppLabel = parsed.upiApp
                        )
                        if (enriched != null) {
                            db.transactionDao().updateTransaction(enriched)
                            Log.d(TAG, "Merged duplicate SMS ${parsed.type.name} '${duplicate.merchantName}' -> '${enriched.merchantName}'")
                        }
                    } else {
                        val isCredit = parsed.type == com.example.model.TransactionType.CREDIT
                        val notePrefix = if (isCredit) {
                            "${parsed.creditSubtype ?: UpiParserService.inferCreditSubtype(parsed.merchantName)} via SMS (${parsed.upiApp})"
                        } else {
                            "Auto-synced from SMS (${parsed.upiApp})"
                        }
                        val newItem = TransactionItem(
                            id = UUID.randomUUID().toString(),
                            amount = parsed.amount,
                            currency = "INR",
                            timestamp = timestamp,
                            merchantName = parsed.merchantName,
                            category = parsed.category,
                            paymentMethod = PaymentMethod.UPI,
                            notes = "$notePrefix${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}",
                            isRecurring = false,
                            createdAt = System.currentTimeMillis(),
                            type = parsed.type
                        )
                        db.transactionDao().insertTransaction(TransactionEntity.fromDomain(newItem))
                        Log.d(TAG, "Recorded new ${parsed.type.name} transaction of ₹${parsed.amount} (${parsed.merchantName})")
                        NotificationHelper.showTransactionLoggedNotification(context, newItem)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving auto-parsed SMS transaction", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
