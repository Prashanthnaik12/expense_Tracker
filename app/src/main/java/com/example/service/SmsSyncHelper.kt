package com.example.service

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.provider.Telephony
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.TransactionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

data class DevicePermissionGuide(
    val deviceLabel: String,
    val title: String,
    val subtitle: String,
    val steps: List<String>,
    val isRestrictedSettingsApplicable: Boolean
)

object SmsSyncHelper {

    private const val TAG = "SmsSyncHelper"

    private const val PREFS_NAME = "sms_disclosure_prefs"
    private const val KEY_DISCLOSURE_ACCEPTED = "disclosure_accepted"
    private const val KEY_DISCLOSURE_SKIPPED = "disclosure_skipped"

    /**
     * Array of minimal runtime permissions required for automatic SMS tracking.
     */
    fun getRequiredPermissions(): Array<String> = getSmsPermissions()

    /**
     * Array of core SMS runtime permissions.
     */
    fun getSmsPermissions(): Array<String> = arrayOf(
        Manifest.permission.READ_SMS,
        Manifest.permission.RECEIVE_SMS
    )

    /**
     * Checks if all required minimal runtime permissions (READ_SMS and RECEIVE_SMS) are granted.
     */
    fun hasAllRequiredPermissions(context: Context): Boolean = hasSmsPermission(context)

    fun hasAcceptedSmsDisclosure(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISCLOSURE_ACCEPTED, false)

    fun hasSkippedSmsDisclosure(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISCLOSURE_SKIPPED, false)

    fun hasRespondedToSmsDisclosure(context: Context): Boolean =
        hasAcceptedSmsDisclosure(context) || hasSkippedSmsDisclosure(context)

    fun setSmsDisclosureChoice(context: Context, accepted: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISCLOSURE_ACCEPTED, accepted)
            .putBoolean(KEY_DISCLOSURE_SKIPPED, !accepted)
            .apply()
    }

    /**
     * Checks if both SMS permissions (READ_SMS and RECEIVE_SMS) are granted.
     */
    fun hasSmsPermission(context: Context): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        val receive = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        return read && receive
    }

    /**
     * Checks if at least READ_SMS is granted for scanning existing inbox messages.
     */
    fun hasReadSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Returns tailored permission enablement steps for all Android versions (API 24-36)
     * and major OEM skins (iQOO/Vivo, Samsung, Xiaomi/Redmi/POCO, OnePlus/Oppo/Realme, Stock Android).
     */
    fun getDevicePermissionGuide(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
        sdkInt: Int = Build.VERSION.SDK_INT
    ): DevicePermissionGuide {
        val oem = "$manufacturer $brand".lowercase()
        val androidVersion = when {
            sdkInt >= 36 -> "Android 16"
            sdkInt == 35 -> "Android 15"
            sdkInt == 34 -> "Android 14"
            sdkInt == 33 -> "Android 13"
            else -> "Android"
        }

        // Android 7 - 12 (API 24-32): No Restricted Settings lock
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
            return DevicePermissionGuide(
                deviceLabel = "$androidVersion (API $sdkInt)",
                title = "Enable SMS Permission",
                subtitle = "Allow SMS access so Expense Tracker can automatically scan and record your UPI bank payments.",
                steps = listOf(
                    "1. Tap \"Open App Info\" below.",
                    "2. Tap Permissions → SMS.",
                    "3. Select \"Allow\" and return to Expense Tracker."
                ),
                isRestrictedSettingsApplicable = false
            )
        }

        return when {
            "vivo" in oem || "iqoo" in oem -> DevicePermissionGuide(
                deviceLabel = "iQOO / Vivo · $androidVersion",
                title = "Unlock SMS Access (Funtouch OS)",
                subtitle = "Android locks SMS access for apps installed outside Play Store. Unlock it once on your iQOO / Vivo device:",
                steps = listOf(
                    "1. Tap \"Open App Info\" → Permissions → SMS (if \"App was denied access\" pops up, tap Close, then Back ← twice to App Info).",
                    "2. On App Info, tap the top-right menu (⋮) OR scroll to the very bottom → tap \"Allow restricted settings\" → confirm PIN/Fingerprint.",
                    "3. Tap Permissions → SMS → Allow. For reliable background capture, also set App battery usage → Unrestricted."
                ),
                isRestrictedSettingsApplicable = true
            )

            "samsung" in oem -> DevicePermissionGuide(
                deviceLabel = "Samsung One UI · $androidVersion",
                title = "Unlock SMS Access (One UI)",
                subtitle = "Samsung & Android lock SMS access for sideloaded apps until you allow restricted settings once:",
                steps = listOf(
                    "1. Tap \"Open App Info\" → tap the top-right menu (⋮) → select \"Allow restricted settings\" → confirm PIN/Fingerprint.",
                    "2. If (⋮) is missing, check Settings → Security and privacy → Auto Blocker (turn OFF temporarily), or tap Permissions → SMS once and return to App Info.",
                    "3. Tap Permissions → SMS → Allow, then return to Expense Tracker."
                ),
                isRestrictedSettingsApplicable = true
            )

            "xiaomi" in oem || "redmi" in oem || "poco" in oem -> DevicePermissionGuide(
                deviceLabel = "Xiaomi / Redmi / POCO · $androidVersion",
                title = "Unlock SMS Access (HyperOS / MIUI)",
                subtitle = "Xiaomi / Android locks SMS access for sideloaded apps until you unlock restricted settings once:",
                steps = listOf(
                    "1. Tap \"Open App Info\" → scroll to the bottom → turn ON \"Allow restricted settings\" (or tap top-right ⋮) → confirm PIN/Fingerprint.",
                    "2. Tap App permissions → SMS → Allow (and under Other permissions enable Service SMS if shown).",
                    "3. Set Battery saver → No restrictions so background auto-saving stays active."
                ),
                isRestrictedSettingsApplicable = true
            )

            "oneplus" in oem || "oppo" in oem || "realme" in oem -> DevicePermissionGuide(
                deviceLabel = "OnePlus / Oppo / Realme · $androidVersion",
                title = "Unlock SMS Access ($androidVersion)",
                subtitle = "Android locks SMS access for apps installed outside Play Store. Unlock it once in App Info:",
                steps = listOf(
                    "1. Tap \"Open App Info\" → tap top-right menu (⋮) → select \"Allow restricted settings\" → confirm PIN/Fingerprint.",
                    "2. If (⋮) doesn't appear yet, tap Permissions → SMS once, tap Close, go back to App Info, and tap (⋮).",
                    "3. Tap Permissions → SMS → Allow, then return to Expense Tracker."
                ),
                isRestrictedSettingsApplicable = true
            )

            else -> DevicePermissionGuide(
                deviceLabel = "All Android · $androidVersion",
                title = "Unlock Restricted Permission",
                subtitle = "Android blocks SMS & Notification permissions for apps downloaded outside Play Store. Unlock it once in Settings:",
                steps = listOf(
                    "1. Tap \"Open App Info\" → Permissions → SMS (if \"App was denied access\" appears, tap Close & Back ← twice to App Info).",
                    "2. On App Info, tap top-right menu (⋮) OR scroll to the bottom → \"Allow restricted settings\" → confirm PIN/Fingerprint.",
                    "3. Tap Permissions → SMS → Allow, then return here."
                ),
                isRestrictedSettingsApplicable = true
            )
        }
    }

    /**
     * Unwraps ContextWrapper chain safely to locate the hosting Activity, if any.
     */
    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    /**
     * Returns true if the system allows showing the permission rationale (i.e. denied once,
     * NOT permanently denied or blocked by Android's Restricted Settings).
     */
    fun shouldShowSmsRationale(context: Context): Boolean {
        val activity = findActivity(context) ?: return false
        return try {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_SMS) ||
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECEIVE_SMS)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query permission rationale", e)
            false
        }
    }

    /**
     * Opens the system App Info screen (ACTION_APPLICATION_DETAILS_SETTINGS) so the user can
     * tap the top-right menu (⋮) -> "Allow restricted settings" and grant SMS permissions.
     */
    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open application details settings", e)
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Failed to open fallback system settings", fallbackErr)
            }
        }
    }

    const val PRIVACY_POLICY_URL = "https://sites.google.com/view/prashanthnai-expense-tracker-/home"

    /**
     * Opens the hosted Privacy Policy page in the user's browser.
     * Returns true if an activity handled the link, false otherwise.
     */
    fun openPrivacyPolicy(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Privacy Policy URL", e)
            android.widget.Toast.makeText(
                context,
                context.getString(com.example.R.string.privacy_policy_open_error),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    const val HELP_EMAIL = "cchatgptt@gmail.com"

    /**
     * Opens the user's email app pre-addressed to the Help & Support inbox.
     * Falls back to a Toast displaying the email address if no email client is installed.
     */
    fun openHelpEmail(context: Context): Boolean {
        return try {
            val subject = context.getString(com.example.R.string.help_support_email_subject)
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$HELP_EMAIL")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(HELP_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open email client for Help & Support", e)
            android.widget.Toast.makeText(
                context,
                context.getString(com.example.R.string.help_support_open_error),
                android.widget.Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    /**
     * Checks whether the user has enabled Notification Access for automatic UPI notification capture.
     */
    fun hasNotificationListenerPermission(context: Context): Boolean {
        return try {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            enabledListeners.contains(context.packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to check notification listener access", e)
            false
        }
    }

    /**
     * Opens Notification Access settings so the user can enable real-time UPI notification capture.
     */
    fun openNotificationListenerSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open notification listener settings", e)
            openAppSettings(context)
        }
    }

    /**
     * Checks whether the app is exempt from aggressive OEM battery optimization
     * so background SMS and UPI notification capture stays active on all Android brands.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to check battery optimization state", e)
            true
        }
    }

    /**
     * Opens system Battery Optimization settings (zero special permissions required)
     * with safe fallback to App Info for devices that customize battery menus.
     */
    fun openBatteryOptimizationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Battery optimization settings unavailable; opening App Info", e)
            openAppSettings(context)
        }
    }

    data class SmsSyncResult(
        val debitCount: Int,
        val creditCount: Int
    ) {
        val totalCount: Int get() = debitCount + creditCount
    }

    /**
     * Scans recent SMS messages from inbox and imports detected UPI/bank transactions,
     * strictly separating DEBIT (Expenses) and CREDIT (Received Money).
     */
    suspend fun scanExistingSms(context: Context, maxCount: Int = 500): Int =
        scanExistingSmsDetailed(context, maxCount).totalCount

    suspend fun scanExistingSmsDetailed(context: Context, maxCount: Int = 500): SmsSyncResult = withContext(Dispatchers.IO) {
        if (!hasReadSmsPermission(context)) {
            Log.w(TAG, "READ_SMS permission not granted; aborting SMS scan")
            return@withContext SmsSyncResult(0, 0)
        }

        val contentResolver = context.contentResolver
        var cursor = try {
            contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.ADDRESS),
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query SMS Inbox URI", e)
            null
        }

        if (cursor == null || cursor.count == 0) {
            cursor?.close()
            cursor = try {
                contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.ADDRESS),
                    "${Telephony.Sms.TYPE} = ?",
                    arrayOf("1"), // 1 = Inbox/Received SMS
                    "${Telephony.Sms.DATE} DESC"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to query General SMS URI", e)
                null
            }
        }

        if (cursor == null) return@withContext SmsSyncResult(0, 0)

        var debitImported = 0
        var creditImported = 0
        try {
            UpiDeduplicationHelper.saveMutex.withLock {
                val db = AppDatabase.getDatabase(context)
                val existingTxs = db.transactionDao().getAllTransactionsList().toMutableList()
                val updatedEntities = mutableMapOf<String, TransactionEntity>()
                val newTransactions = mutableListOf<TransactionItem>()

                cursor.use {
                    val bodyIdx = it.getColumnIndex(Telephony.Sms.BODY)
                    val dateIdx = it.getColumnIndex(Telephony.Sms.DATE)
                    val addressIdx = it.getColumnIndex(Telephony.Sms.ADDRESS)
                    var count = 0

                    while (it.moveToNext() && count < maxCount) {
                        count++
                        val body = if (bodyIdx != -1) it.getString(bodyIdx) else null ?: continue
                        val date = if (dateIdx != -1) it.getLong(dateIdx) else System.currentTimeMillis()
                        val address = if (addressIdx != -1) it.getString(addressIdx) else null

                        val parsed = UpiParserService.parseUpiMessage(body, address)
                        if (parsed != null && parsed.amount > 0.0) {
                            val matchedEntity = UpiDeduplicationHelper.findMatchingEntity(existingTxs, parsed, date)
                                ?: if (parsed.upiApp != "UPI") {
                                    UpiDeduplicationHelper.findGenericAppEntityToEnrich(
                                        existingList = existingTxs,
                                        amount = parsed.amount,
                                        type = parsed.type,
                                        timestamp = date
                                    )
                                } else {
                                    null
                                }
                            val dbMatchIdx = if (matchedEntity != null) existingTxs.indexOfFirst { it.id == matchedEntity.id } else -1
                            if (dbMatchIdx != -1) {
                                val existingMatch = existingTxs[dbMatchIdx]
                                val enriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(
                                    existing = existingMatch,
                                    parsed = parsed,
                                    preferredAppLabel = parsed.upiApp
                                )
                                if (enriched != null) {
                                    existingTxs[dbMatchIdx] = enriched
                                    updatedEntities[enriched.id] = enriched
                                }
                                continue
                            }

                            val batchMatchIdx = newTransactions.indexOfFirst { tx ->
                                UpiDeduplicationHelper.isSameTransaction(
                                    existingType = tx.type.name,
                                    existingTimestamp = tx.timestamp,
                                    existingAmount = tx.amount,
                                    existingNotes = tx.notes,
                                    candidateType = parsed.type,
                                    candidateTimestamp = date,
                                    candidateAmount = parsed.amount,
                                    candidateRef = parsed.upiRef
                                )
                            }
                            if (batchMatchIdx != -1) {
                                val enrichedBatch = UpiDeduplicationHelper.buildEnrichedItemOrNull(
                                    existing = newTransactions[batchMatchIdx],
                                    parsed = parsed,
                                    preferredAppLabel = parsed.upiApp
                                )
                                if (enrichedBatch != null) {
                                    newTransactions[batchMatchIdx] = enrichedBatch
                                }
                                continue
                            }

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
                                timestamp = date,
                                merchantName = parsed.merchantName,
                                category = parsed.category,
                                paymentMethod = PaymentMethod.UPI,
                                notes = "$notePrefix${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}",
                                isRecurring = false,
                                createdAt = System.currentTimeMillis(),
                                type = parsed.type
                            )
                            newTransactions.add(newItem)
                            if (isCredit) creditImported++ else debitImported++
                        }
                    }
                }

                // Merge any pre-existing auto-tracked duplicates already stored in Room
                val mergePlan = UpiDeduplicationHelper.computeDbMergePlan(existingTxs)
                mergePlan.entitiesToUpdate.forEach { entity ->
                    updatedEntities[entity.id] = entity
                }

                if (updatedEntities.isNotEmpty()) {
                    updatedEntities.values.forEach { db.transactionDao().updateTransaction(it) }
                    Log.d(TAG, "Updated ${updatedEntities.size} existing transactions with real merchant names/apps/refs")
                }

                if (mergePlan.idsToDelete.isNotEmpty()) {
                    mergePlan.idsToDelete.forEach { dupId -> db.transactionDao().deleteById(dupId) }
                    Log.d(TAG, "Removed ${mergePlan.idsToDelete.size} duplicate auto-tracked transactions from DB")
                }

                if (newTransactions.isNotEmpty()) {
                    db.transactionDao().insertAll(newTransactions.map { TransactionEntity.fromDomain(it) })
                    Log.d(TAG, "Successfully synced $debitImported debit & $creditImported credit UPI transactions from SMS")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error while processing inbox SMS messages", e)
        }

        SmsSyncResult(debitImported, creditImported)
    }
}
