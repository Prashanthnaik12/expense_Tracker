package com.example.service

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.engine.AnalyticsEngine
import com.example.engine.DailyLedgerHelper
import com.example.model.ExpenseFilterState
import com.example.model.PeriodSummaryMetrics
import com.example.model.TransactionItem
import com.example.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExportService {

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())
    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val dateTimeCsvFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val humanDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

    /**
     * Pure CSV formatter producing an Excel / Google Sheets compatible table with exact columns:
     * - Expense (default): SN,Date & Time,Transaction Amount,Merchant Name,UPI App + Total Amount =
     * - Received (isCreditLedger = true): SN,Date & Time,Amount Received,Sender / Source,UPI App + Total Received =
     */
    fun buildLedgerCsvContent(
        transactions: List<TransactionItem>,
        summaryLabel: String? = null,
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId,
        isCreditLedger: Boolean = false
    ): String {
        val targetType = if (isCreditLedger) TransactionType.CREDIT else TransactionType.DEBIT
        val sorted = transactions
            .filter { it.type == targetType }
            .sortedBy { it.timestamp }
        val total = sorted.sumOf { it.amount }
        val sb = StringBuilder()

        if (isCreditLedger) {
            sb.append("SN,Date & Time,Amount Received,Sender / Source,UPI App\r\n")
        } else {
            // Exact 5-column header matching the 3D Daily Ledger Table
            sb.append("SN,Date & Time,Transaction Amount,Merchant Name,UPI App\r\n")
        }

        sorted.forEachIndexed { index, tx ->
            val sn = index + 1
            val formattedDateTime = Instant.ofEpochMilli(tx.timestamp)
                .atZone(zoneId)
                .format(dateTimeCsvFormatter)
            val amountStr = "%.2f".format(Locale.ROOT, tx.amount)
            val fallbackName = if (isCreditLedger) "UPI Sender" else "UPI Merchant"
            val merchant = tx.merchantName.ifBlank { fallbackName }
            val upiApp = DailyLedgerHelper.extractUpiApp(tx)

            sb.append(sn)
                .append(',')
                .append(escapeCsv(formattedDateTime))
                .append(',')
                .append(amountStr)
                .append(',')
                .append(escapeCsv(merchant))
                .append(',')
                .append(escapeCsv(upiApp))
                .append("\r\n")
        }

        // Exact bottom summary row displaying Total Amount = or Total Received =
        val formattedTotal = AnalyticsEngine.formatRupees(total)
        val periodNote = summaryLabel ?: "${sorted.size} ${if (sorted.size == 1) "entry" else "entries"}"
        val footerLabel = if (isCreditLedger) "Total Received =" else "Total Amount ="
        sb.append(footerLabel)
            .append(',')
            .append(escapeCsv(periodNote))
            .append(',')
            .append(escapeCsv(formattedTotal))
            .append(",,\r\n")

        return sb.toString()
    }

    /**
     * Generates a single-day Excel-compatible CSV file strictly bounded to 12:00 AM – 11:59:59 PM.
     */
    suspend fun generateDailyLedgerCsv(
        context: Context,
        date: LocalDate,
        transactions: List<TransactionItem>,
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId,
        isCreditLedger: Boolean = false
    ): File = withContext(Dispatchers.IO) {
        val targetType = if (isCreditLedger) TransactionType.CREDIT else TransactionType.DEBIT
        val startMs = AnalyticsEngine.toStartOfDay(date, zoneId)
        val endMs = AnalyticsEngine.toEndOfDay(date, zoneId)
        val dayTxs = transactions.filter { it.timestamp in startMs..endMs && it.type == targetType }
        val prefix = if (isCreditLedger) "ReceivedMoney_" else "DailyLedger_"
        val fileName = "${prefix}${date.format(fileDateFormatter)}.csv"
        val label = "${date.format(humanDateFormatter)} (12:00 AM - 11:59 PM)"
        val content = buildLedgerCsvContent(
            dayTxs,
            summaryLabel = label,
            zoneId = zoneId,
            isCreditLedger = isCreditLedger
        )
        writeUtf8BomCsvFile(context, fileName, content)
    }

    /**
     * Generates an Excel-compatible CSV file strictly for Received Money (Credit) entries.
     */
    suspend fun generateReceivedCsv(
        context: Context,
        transactions: List<TransactionItem>,
        label: String,
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId
    ): File = withContext(Dispatchers.IO) {
        val creditTxs = transactions.filter { it.type == TransactionType.CREDIT }
        val fileName = "ReceivedMoney_${LocalDate.now(zoneId).format(fileDateFormatter)}.csv"
        val content = buildLedgerCsvContent(
            creditTxs,
            summaryLabel = label,
            zoneId = zoneId,
            isCreditLedger = true
        )
        writeUtf8BomCsvFile(context, fileName, content)
    }

    /**
     * Generates an Excel-compatible CSV file for any filtered range or all-time history
     * using the exact same 5 columns + bottom Total Amount = summary row (DEBIT expenses only).
     */
    suspend fun generateCsv(
        context: Context,
        transactions: List<TransactionItem>,
        filter: ExpenseFilterState,
        metrics: PeriodSummaryMetrics
    ): File = withContext(Dispatchers.IO) {
        val zoneId = AnalyticsEngine.defaultZoneId
        val debitOnly = transactions.filter { it.type == TransactionType.DEBIT }
        val startDate = AnalyticsEngine.toLocalDate(filter.range.startDate, zoneId)
        val endDate = AnalyticsEngine.toLocalDate(filter.range.endDate, zoneId)
        val isSingleDay = startDate == endDate
        val fileName = if (isSingleDay) {
            "DailyLedger_${startDate.format(fileDateFormatter)}.csv"
        } else {
            "ExpenseLedger_${startDate.format(fileDateFormatter)}_to_${endDate.format(fileDateFormatter)}.csv"
        }
        val label = if (isSingleDay) {
            "${startDate.format(humanDateFormatter)} (12:00 AM - 11:59 PM)"
        } else {
            "${startDate.format(humanDateFormatter)} to ${endDate.format(humanDateFormatter)} (${debitOnly.size} entries)"
        }
        val content = buildLedgerCsvContent(debitOnly, summaryLabel = label, zoneId = zoneId)
        writeUtf8BomCsvFile(context, fileName, content)
    }

    private fun writeUtf8BomCsvFile(context: Context, fileName: String, content: String): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { fos ->
            // UTF-8 BOM guarantees Excel/Sheets renders ₹ symbol cleanly
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
        return file
    }

    /**
     * Saves the UTF-8 BOM CSV directly into the device's Downloads folder on Android 10+ (API 29+)
     * with zero storage permissions required via MediaStore.Downloads.
     */
    suspend fun saveCsvToDownloads(context: Context, file: File): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
        try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ExpenseTracker")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Exception) {
            null
        }
    }

    suspend fun generateJsonBackup(
        context: Context,
        transactions: List<TransactionItem>
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "ExpenseTracker_Backup_${System.currentTimeMillis()}.json")

        FileOutputStream(file).use { fos ->
            OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                writer.appendLine("[")
                transactions.forEachIndexed { index, tx ->
                    val comma = if (index < transactions.size - 1) "," else ""
                    writer.appendLine("  {")
                    writer.appendLine("    \"id\": \"${tx.id}\",")
                    writer.appendLine("    \"transactionType\": \"${tx.type.name}\",")
                    writer.appendLine("    \"amount\": ${tx.amount},")
                    writer.appendLine("    \"currency\": \"${tx.currency}\",")
                    writer.appendLine("    \"merchantName\": \"${escapeJson(tx.merchantName)}\",")
                    writer.appendLine("    \"category\": \"${tx.category.name}\",")
                    writer.appendLine("    \"paymentMethod\": \"${tx.paymentMethod.name}\",")
                    writer.appendLine("    \"upiApp\": \"${escapeJson(DailyLedgerHelper.extractUpiApp(tx))}\",")
                    writer.appendLine("    \"timestamp\": ${tx.timestamp},")
                    writer.appendLine("    \"notes\": \"${escapeJson(tx.notes ?: "")}\",")
                    writer.appendLine("    \"isRecurring\": ${tx.isRecurring}")
                    writer.appendLine("  }$comma")
                }
                writer.appendLine("]")
                writer.flush()
            }
        }
        file
    }

    suspend fun generatePrintableSummary(
        context: Context,
        transactions: List<TransactionItem>,
        filter: ExpenseFilterState,
        metrics: PeriodSummaryMetrics
    ): String = withContext(Dispatchers.Default) {
        val zoneId = ZoneId.systemDefault()
        val startDateStr = AnalyticsEngine.toLocalDate(filter.range.startDate, zoneId).format(humanDateFormatter)
        val endDateStr = AnalyticsEngine.toLocalDate(filter.range.endDate, zoneId).format(humanDateFormatter)

        val debitOnly = transactions.filter { it.type == TransactionType.DEBIT }
        val sb = StringBuilder()
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("        EXPENSE TRACKER REPORT")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("Period: $startDateStr → $endDateStr")
        sb.appendLine("Preset: ${filter.range.preset.label} (${metrics.activeDays} days)")
        sb.appendLine("Generated: ${Instant.now().atZone(zoneId).format(humanDateFormatter)}")
        sb.appendLine("----------------------------------")
        sb.appendLine("PERIOD SUMMARY (EXPENSES ONLY):")
        sb.appendLine("• Total Spent:         ${AnalyticsEngine.formatRupees(metrics.totalSpent)}")
        sb.appendLine("• Total Transactions:  ${debitOnly.size}")
        sb.appendLine("• Average Per Day:     ${AnalyticsEngine.formatRupees(metrics.averagePerDay)}")
        sb.appendLine("• Top Category:        ${metrics.topCategory?.category?.displayName ?: "N/A"} (${AnalyticsEngine.formatRupees(metrics.topCategory?.total ?: 0.0)})")
        sb.appendLine("• Top Merchant:        ${metrics.topMerchant?.name ?: "N/A"} (${AnalyticsEngine.formatRupees(metrics.topMerchant?.total ?: 0.0)})")
        sb.appendLine("• Zero-Spend Days:     ${metrics.zeroSpendDaysCount} days")
        sb.appendLine("• Weekday vs Weekend:  Weekday avg ${AnalyticsEngine.formatRupees(metrics.weekdayVsWeekend.weekdayAverage)} vs Weekend avg ${AnalyticsEngine.formatRupees(metrics.weekdayVsWeekend.weekendAverage)}")
        sb.appendLine("----------------------------------")
        sb.appendLine("CATEGORY BREAKDOWN:")
        metrics.categoryBreakdown.forEach { cat ->
            sb.appendLine("• ${cat.category.displayName.padEnd(14)}: ${AnalyticsEngine.formatRupees(cat.total)} (%.1f%%, %d tx)".format(cat.percentage, cat.count))
        }
        sb.appendLine("----------------------------------")
        sb.appendLine("LEDGER ENTRIES (${debitOnly.take(30).size} of ${debitOnly.size}):")
        debitOnly.sortedBy { it.timestamp }.take(30).forEachIndexed { idx, tx ->
            val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).format(dateFormatter)
            val app = DailyLedgerHelper.extractUpiApp(tx)
            sb.appendLine("${idx + 1}. $dateStr | ${tx.merchantName.padEnd(14)} | $app | ${AnalyticsEngine.formatRupees(tx.amount)}")
        }
        sb.appendLine("----------------------------------")
        sb.appendLine("Total Amount = ${AnalyticsEngine.formatRupees(debitOnly.sumOf { it.amount })}")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.toString()
    }

    fun shareFile(context: Context, file: File, mimeType: String = "text/csv") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Expense Tracker Ledger (${file.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "Export / Open CSV in Excel or Sheets").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, file.readText())
                putExtra(Intent.EXTRA_SUBJECT, "Expense Tracker Ledger")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Expense Ledger").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareText(context: Context, text: String, title: String = "Expense Tracker Report") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Export / Share Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    private fun escapeJson(value: String): String {
        return value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
    }
}
