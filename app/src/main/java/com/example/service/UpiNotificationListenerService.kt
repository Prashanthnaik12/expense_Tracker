package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.TransactionItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Automatically captures UPI payment and bank debit notifications in real time
 * (e.g., Google Pay, PhonePe, Paytm, CRED, BHIM, Amazon Pay, and banking apps)
 * with zero copy-paste required.
 */
class UpiNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val TAG = "UpiNotifListener"

        private val PACKAGE_TO_UPI_APP = mapOf(
            "com.google.android.apps.nbu.paisa.user" to "Google Pay",
            "com.phonepe.app" to "PhonePe",
            "net.one97.paytm" to "Paytm UPI",
            "in.org.npci.upiapp" to "BHIM UPI",
            "com.dreamplug.androidapp" to "CRED UPI",
            "in.amazon.mShop.android.shopping" to "Amazon Pay",
            "com.whatsapp" to "WhatsApp Pay",
            "com.csam.icici.bank.imobile" to "iMobile Pay",
            "com.snapwork.hdfc" to "HDFC Bank",
            "com.sbi.lotusintouch" to "YONO SBI",
            "com.axis.mobile" to "Axis Mobile",
            "com.msf.kbank.mobile" to "Kotak811"
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        // Ignore our own Expense Tracker notifications to prevent feedback loops
        if (sbn.packageName == applicationContext.packageName) return
        if (sbn.isOngoing) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = bigText.ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty() }

        val combined = "$title $text".trim()
        if (combined.isBlank()) return

        val parsed = UpiParserService.parseUpiMessage(combined) ?: return
        if (parsed.amount <= 0.0) return

        val resolvedApp = if (parsed.upiApp == "UPI") {
            PACKAGE_TO_UPI_APP[sbn.packageName] ?: "UPI"
        } else {
            parsed.upiApp
        }

        val timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val appContext = applicationContext

        serviceScope.launch {
            try {
                val db = AppDatabase.getDatabase(appContext)
                val existing = db.transactionDao().getAllTransactionsList()

                val isDuplicate = existing.any { tx ->
                    (parsed.upiRef != null && tx.notes?.contains(parsed.upiRef) == true) ||
                        (kotlin.math.abs(tx.timestamp - timestamp) < 120_000 &&
                            kotlin.math.abs(tx.amount - parsed.amount) < 0.01)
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
                        notes = "Auto-captured ($resolvedApp)${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}",
                        isRecurring = false,
                        createdAt = System.currentTimeMillis()
                    )
                    db.transactionDao().insertTransaction(TransactionEntity.fromDomain(newItem))
                    Log.d(TAG, "Auto-captured ₹${parsed.amount} to ${parsed.merchantName} from $resolvedApp")
                    NotificationHelper.showTransactionLoggedNotification(appContext, newItem)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving notification transaction", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
