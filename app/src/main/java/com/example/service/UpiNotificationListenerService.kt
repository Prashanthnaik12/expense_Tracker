package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.TransactionItem
import com.example.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import java.util.UUID

/**
 * Automatically captures UPI payment and bank debit notifications in real time
 * (e.g., Google Pay, PhonePe, Paytm, CRED, BHIM, Amazon Pay, PayZapp, and banking apps)
 * with zero copy-paste required, and retroactively enriches existing SMS rows with the
 * exact UPI app used.
 */
class UpiNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val TAG = "UpiNotifListener"
        private const val APP_ENRICH_WINDOW_MS = 600_000L // 10 minutes for generic "UPI" enrichment only

        private val AMOUNT_ONLY_REGEX = Regex("""(?:₹|INR|Rs\.?)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)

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
            "com.hdfcbank.payzapp" to "PayZapp",
            "com.samsung.android.spay" to "Samsung Pay",
            "com.samsung.android.spaymini" to "Samsung Pay",
            "com.bharatpe.merchant" to "BharatPe",
            "com.canarabank.mobility" to "Canara ai1",
            "com.unionbank.ecommerce.mobile.android" to "Vyom UPI",
            "com.bankofbaroda.mconnect" to "bob World",
            "com.pnb.one" to "PNB One",
            "com.sbi.upi" to "BHIM SBI Pay",
            "com.idfcfirstbank.optimus" to "IDFC FIRST",
            "com.csam.icici.bank.imobile" to "iMobile Pay",
            "com.snapwork.hdfc" to "HDFC Bank",
            "com.sbi.lotusintouch" to "YONO SBI",
            "com.axis.mobile" to "Axis Mobile",
            "com.msf.kbank.mobile" to "Kotak811"
        )

        private fun resolveAppFromPackage(packageName: String?): String? {
            if (packageName.isNullOrBlank()) return null
            PACKAGE_TO_UPI_APP[packageName]?.let { return it }
            val lower = packageName.lowercase(Locale.ROOT)
            return when {
                "paisa.user" in lower || "paisa.merchant" in lower || "google" in lower && "pay" in lower -> "Google Pay"
                "phonepe" in lower -> "PhonePe"
                "paytm" in lower -> "Paytm UPI"
                "npci.upiapp" in lower || "bhim" in lower -> "BHIM UPI"
                "dreamplug" in lower -> "CRED UPI"
                "amazon" in lower && "mshop" in lower -> "Amazon Pay"
                "mobikwik" in lower -> "MobiKwik"
                "freecharge" in lower -> "Freecharge"
                "slice" in lower -> "Slice"
                "money.super" in lower -> "super.money"
                "naviapp" in lower -> "Navi UPI"
                "fampay" in lower -> "FamPay"
                "payzapp" in lower -> "PayZapp"
                "samsung" in lower && "spay" in lower -> "Samsung Pay"
                "bharatpe" in lower -> "BharatPe"
                "jupiter" in lower -> "Jupiter"
                "epifi" in lower -> "Fi Money"
                "popclub" in lower -> "POP UPI"
                "groww" in lower -> "Groww Pay"
                else -> null
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Scan already-visible notifications so matching generic "UPI" rows get tagged immediately.
        val current = try {
            activeNotifications
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read active notifications on connect", e)
            null
        } ?: return
        for (sbn in current) {
            handleStatusBarNotification(sbn, enrichOnly = true)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        handleStatusBarNotification(sbn, enrichOnly = false)
    }

    private fun handleStatusBarNotification(sbn: StatusBarNotification, enrichOnly: Boolean) {
        // Ignore our own Expense Tracker notifications to prevent feedback loops
        if (sbn.packageName == applicationContext.packageName) return
        if (sbn.isOngoing) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigTitle = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString().orEmpty()
        val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString().orEmpty()
        val tickerText = sbn.notification?.tickerText?.toString().orEmpty()
        val linesText = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString(" ") { it?.toString().orEmpty() }
            .orEmpty()
        @Suppress("DEPRECATION")
        val messagesText = (extras.getParcelableArray(Notification.EXTRA_MESSAGES))
            ?.mapNotNull { it as? android.os.Bundle }
            ?.joinToString(" ") { bundle ->
                val msg = bundle.getCharSequence("text")?.toString().orEmpty()
                val sender = bundle.getCharSequence("sender")?.toString().orEmpty()
                "$sender $msg".trim()
            }
            .orEmpty()

        val combined = listOf(title, bigTitle, bigText, text, subText, summaryText, infoText, tickerText, linesText, messagesText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .trim()
        if (combined.isBlank()) return

        val knownPackageApp = resolveAppFromPackage(sbn.packageName)
        val rawParsed = UpiParserService.parseUpiMessage(combined, knownPackageApp)
        val timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val appContext = applicationContext

        // Fallback enrichment path: if a known UPI app posts a terse alert like "REDDY • ₹100.00"
        // without explicit debit keywords, enrich any matching generic "UPI" row within 10 minutes
        // without inserting a new transaction.
        if (rawParsed == null) {
            if (knownPackageApp != null) {
                val amountMatch = AMOUNT_ONLY_REGEX.find(combined)
                val amount = amountMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()
                if (amount != null && amount > 0.0) {
                    val inferredType = UpiParserService.classifyTransactionType(combined) ?: TransactionType.DEBIT
                    val titleMerchant = UpiParserService.extractNotificationTitleMerchant(title)
                    val dummyParsed = ParsedUpiData(
                        amount = amount,
                        merchantName = titleMerchant ?: "Unknown Merchant",
                        category = if (titleMerchant != null && inferredType == TransactionType.DEBIT) {
                            UpiParserService.autoCategorize(titleMerchant, combined)
                        } else {
                            com.example.model.TransactionCategory.Other
                        },
                        paymentMethod = PaymentMethod.UPI,
                        upiApp = knownPackageApp,
                        upiRef = null,
                        rawText = "",
                        type = inferredType
                    )
                    serviceScope.launch {
                        try {
                            UpiDeduplicationHelper.saveMutex.withLock {
                                val db = AppDatabase.getDatabase(appContext)
                                val existing = db.transactionDao().getAllTransactionsList()
                                val match = UpiDeduplicationHelper.findGenericAppEntityToEnrich(
                                    existingList = existing,
                                    amount = amount,
                                    type = inferredType,
                                    timestamp = timestamp,
                                    windowMs = APP_ENRICH_WINDOW_MS
                                )
                                if (match != null) {
                                    val enriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(
                                        existing = match,
                                        parsed = dummyParsed,
                                        preferredAppLabel = knownPackageApp
                                    )
                                    if (enriched != null) {
                                        db.transactionDao().updateTransaction(enriched)
                                        Log.d(TAG, "Enriched existing generic UPI row ₹$amount with $knownPackageApp")
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed enriching transaction from terse UPI notification", e)
                        }
                    }
                }
            }
            return
        }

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
                category = if (rawParsed.type == TransactionType.DEBIT) {
                    UpiParserService.autoCategorize(titleMerchant, combined)
                } else {
                    rawParsed.category
                }
            )
        } else {
            rawParsed
        }

        val resolvedApp = if (parsed.upiApp == "UPI") {
            knownPackageApp ?: "UPI"
        } else {
            parsed.upiApp
        }

        serviceScope.launch {
            try {
                UpiDeduplicationHelper.saveMutex.withLock {
                    val db = AppDatabase.getDatabase(appContext)
                    val existing = db.transactionDao().getAllTransactionsList()

                    val duplicate = UpiDeduplicationHelper.findMatchingEntity(existing, parsed, timestamp)
                        ?: if (resolvedApp != "UPI") {
                            UpiDeduplicationHelper.findGenericAppEntityToEnrich(
                                existingList = existing,
                                amount = parsed.amount,
                                type = parsed.type,
                                timestamp = timestamp,
                                windowMs = APP_ENRICH_WINDOW_MS
                            )
                        } else {
                            null
                        }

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
                    } else if (!enrichOnly) {
                        val isCredit = parsed.type == TransactionType.CREDIT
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
