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
import kotlinx.coroutines.sync.withLock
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
            "com.google.android.apps.nbu.paisa.merchant" to "Google Pay",
            "com.phonepe.app" to "PhonePe",
            "com.phonepe.app.business" to "PhonePe",
            "net.one97.paytm" to "Paytm UPI",
            "com.paytm.business" to "Paytm UPI",
            "in.org.npci.upiapp" to "BHIM UPI",
            "com.dreamplug.androidapp" to "CRED UPI",
            "in.amazon.mShop.android.shopping" to "Amazon Pay",
            "com.whatsapp" to "WhatsApp Pay",
            "com.whatsapp.w4b" to "WhatsApp Pay",
            "com.mobikwik_new" to "MobiKwik",
            "com.freecharge.android" to "Freecharge",
            "indwin.c3.shareapp" to "Slice",
            "com.slice.pay" to "Slice",
            "money.super.payments" to "super.money",
            "com.naviapp" to "Navi UPI",
            "in.fampay.app" to "FamPay",
            "com.fampay.in" to "FamPay",
            "com.tatadigital.tcp" to "Tata Neu",
            "com.myairtelapp" to "Airtel Pay",
            "com.jio.myjio" to "JioPay",
            "money.jupiter" to "Jupiter",
            "com.epifi.paisa" to "Fi Money",
            "com.popclub.android" to "POP UPI",
            "com.nextbillion.groww" to "Groww Pay",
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

        val rawParsed = UpiParserService.parseUpiMessage(combined) ?: return
        if (rawParsed.amount <= 0.0) return

        // Use notification title directly when body didn't yield a real merchant (e.g., GPay "Swiggy" / "You paid ₹250")
        val titleMerchant = if (UpiParserService.isGenericMerchantName(rawParsed.merchantName)) {
            UpiParserService.extractNotificationTitleMerchant(title)
        } else {
            null
        }
        val parsed = if (titleMerchant != null) {
            rawParsed.copy(
                merchantName = titleMerchant,
                category = if (rawParsed.type == com.example.model.TransactionType.DEBIT) {
                    UpiParserService.autoCategorize(titleMerchant, combined)
                } else {
                    rawParsed.category
                }
            )
        } else {
            rawParsed
        }

        val resolvedApp = if (parsed.upiApp == "UPI") {
            PACKAGE_TO_UPI_APP[sbn.packageName] ?: "UPI"
        } else {
            parsed.upiApp
        }

        val timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val appContext = applicationContext

        serviceScope.launch {
            try {
                UpiDeduplicationHelper.saveMutex.withLock {
                    val db = AppDatabase.getDatabase(appContext)
                    val existing = db.transactionDao().getAllTransactionsList()

                    val duplicate = UpiDeduplicationHelper.findMatchingEntity(existing, parsed, timestamp)

                    if (duplicate != null) {
                        val enriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(
                            existing = duplicate,
                            parsed = parsed,
                            preferredAppLabel = resolvedApp
                        )
                        if (enriched != null) {
                            db.transactionDao().updateTransaction(enriched)
                            Log.d(TAG, "Merged duplicate notif '${duplicate.merchantName}' -> '${enriched.merchantName}' from $resolvedApp")
                        }
                    } else {
                        val isCredit = parsed.type == com.example.model.TransactionType.CREDIT
                        val notePrefix = if (isCredit) {
                            "${parsed.creditSubtype ?: UpiParserService.inferCreditSubtype(parsed.merchantName)} ($resolvedApp)"
                        } else {
                            "Auto-captured ($resolvedApp)"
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
                        Log.d(TAG, "Auto-captured ${parsed.type.name} ₹${parsed.amount} (${parsed.merchantName}) from $resolvedApp")
                        NotificationHelper.showTransactionLoggedNotification(appContext, newItem)
                    }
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
