package com.example.data.local

import android.content.Context
import com.example.engine.AnalyticsEngine
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.service.ExportService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ArchivedDayRecord(
    val date: LocalDate,
    val totalAmount: Double,
    val transactionCount: Int,
    val frozenAtMillis: Long,
    val archiveFilePath: String? = null
)

/**
 * Pure JVM helper logic for determining which calendar days have crossed the 12:00:00 AM cutoff
 * and should be frozen & archived.
 */
object DailyArchiveLogic {
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun computeDaysToFreeze(
        today: LocalDate,
        lastActiveDay: LocalDate?,
        transactionDates: Set<LocalDate>,
        alreadyFrozen: Set<LocalDate>
    ): List<LocalDate> {
        val candidates = mutableSetOf<LocalDate>()
        if (lastActiveDay != null && lastActiveDay.isBefore(today)) {
            candidates.add(lastActiveDay)
        }
        transactionDates.filterTo(candidates) { it.isBefore(today) }
        return candidates
            .filter { it !in alreadyFrozen }
            .sorted()
    }

    fun formatDateKey(date: LocalDate): String = date.format(isoFormatter)

    fun parseDateKey(raw: String): LocalDate? = try {
        LocalDate.parse(raw, isoFormatter)
    } catch (_: Exception) {
        null
    }

    fun serializeRecord(record: ArchivedDayRecord): String =
        listOf(
            formatDateKey(record.date),
            "%.2f".format(Locale.ROOT, record.totalAmount),
            record.transactionCount.toString(),
            record.frozenAtMillis.toString(),
            record.archiveFilePath.orEmpty()
        ).joinToString("|")

    fun parseRecord(raw: String): ArchivedDayRecord? {
        val parts = raw.split("|")
        if (parts.size < 4) return null
        val date = parseDateKey(parts[0]) ?: return null
        val total = parts[1].toDoubleOrNull() ?: 0.0
        val count = parts[2].toIntOrNull() ?: 0
        val frozenAt = parts[3].toLongOrNull() ?: 0L
        val path = parts.getOrNull(4)?.takeIf { it.isNotBlank() }
        return ArchivedDayRecord(date, total, count, frozenAt, path)
    }
}

/**
 * Automatically freezes and archives completed daily transaction sheets (12:00 AM – 11:59 PM)
 * to local SharedPreferences metadata and immutable CSV snapshots in internal storage
 * (`filesDir/daily_archives/DailyLedger_YYYY-MM-DD.csv`).
 *
 * Individual Room transaction rows are preserved permanently so browsing historical dates
 * and exporting remains instantaneous and lossless.
 */
class DailyArchiveManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val archiveDir: File
        get() = File(context.filesDir, ARCHIVE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun getLastActiveDay(defaultDay: LocalDate = LocalDate.now()): LocalDate {
        val stored = prefs.getString(KEY_LAST_ACTIVE_DAY, null)
        return stored?.let { DailyArchiveLogic.parseDateKey(it) } ?: defaultDay
    }

    fun setLastActiveDay(day: LocalDate) {
        prefs.edit().putString(KEY_LAST_ACTIVE_DAY, DailyArchiveLogic.formatDateKey(day)).apply()
    }

    fun getFrozenDays(): Set<LocalDate> {
        val rawSet = prefs.getStringSet(KEY_FROZEN_DAYS, emptySet()) ?: emptySet()
        return rawSet.mapNotNull { DailyArchiveLogic.parseDateKey(it) }.toSet()
    }

    fun getArchivedRecords(): Map<LocalDate, ArchivedDayRecord> {
        val rawSet = prefs.getStringSet(KEY_ARCHIVE_RECORDS, emptySet()) ?: emptySet()
        return rawSet.mapNotNull { DailyArchiveLogic.parseRecord(it) }
            .associateBy { it.date }
    }

    /**
     * Freezes and archives every completed calendar day strictly before [today].
     * Writes an Excel-compatible UTF-8 BOM CSV snapshot to internal storage for each
     * newly completed day that has transactions, and permanently marks the day frozen.
     *
     * @return the newly frozen dates during this call.
     */
    suspend fun freezeAndArchiveCompletedDays(
        today: LocalDate,
        allTransactions: List<TransactionItem>,
        zoneId: ZoneId = AnalyticsEngine.defaultZoneId,
        nowMillis: Long = System.currentTimeMillis()
    ): List<LocalDate> = withContext(Dispatchers.IO) {
        val lastActive = getLastActiveDay(defaultDay = today)
        val alreadyFrozen = getFrozenDays()
        val debitTransactions = allTransactions.filter { it.type == TransactionType.DEBIT }
        val txDates = debitTransactions.map { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }.toSet()
        val toFreeze = DailyArchiveLogic.computeDaysToFreeze(
            today = today,
            lastActiveDay = lastActive,
            transactionDates = txDates,
            alreadyFrozen = alreadyFrozen
        )

        if (toFreeze.isEmpty()) {
            if (lastActive != today) {
                setLastActiveDay(today)
            }
            return@withContext emptyList()
        }

        val updatedFrozen = alreadyFrozen.toMutableSet()
        val updatedRecords = getArchivedRecords().toMutableMap()

        val byDate = debitTransactions.groupBy { AnalyticsEngine.toLocalDate(it.timestamp, zoneId) }

        toFreeze.forEach { day ->
            val dayTxs = byDate[day].orEmpty().sortedBy { it.timestamp }
            val total = dayTxs.sumOf { it.amount }
            val csvPath = if (dayTxs.isNotEmpty()) {
                writeDailySnapshotCsv(day, dayTxs, zoneId)
            } else {
                null
            }
            updatedFrozen.add(day)
            updatedRecords[day] = ArchivedDayRecord(
                date = day,
                totalAmount = total,
                transactionCount = dayTxs.size,
                frozenAtMillis = nowMillis,
                archiveFilePath = csvPath
            )
        }

        prefs.edit()
            .putString(KEY_LAST_ACTIVE_DAY, DailyArchiveLogic.formatDateKey(today))
            .putStringSet(KEY_FROZEN_DAYS, updatedFrozen.map { DailyArchiveLogic.formatDateKey(it) }.toSet())
            .putStringSet(KEY_ARCHIVE_RECORDS, updatedRecords.values.map { DailyArchiveLogic.serializeRecord(it) }.toSet())
            .apply()

        toFreeze
    }

    /**
     * Clears archive metadata when the user explicitly wipes all app data to start fresh.
     */
    fun clearArchives() {
        prefs.edit().clear().apply()
        archiveDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun writeDailySnapshotCsv(
        date: LocalDate,
        dayTxs: List<TransactionItem>,
        zoneId: ZoneId
    ): String? = try {
        val fileName = "DailyLedger_${DailyArchiveLogic.formatDateKey(date)}.csv"
        val label = "${date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))} (12:00 AM - 11:59 PM • Frozen Archive)"
        val content = ExportService.buildLedgerCsvContent(dayTxs, summaryLabel = label, zoneId = zoneId)
        val outFile = File(archiveDir, fileName)
        FileOutputStream(outFile).use { fos ->
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
        outFile.absolutePath
    } catch (_: Exception) {
        null
    }

    companion object {
        private const val PREFS_NAME = "daily_archive_prefs"
        private const val ARCHIVE_DIR_NAME = "daily_archives"
        private const val KEY_LAST_ACTIVE_DAY = "last_active_day"
        private const val KEY_FROZEN_DAYS = "frozen_days"
        private const val KEY_ARCHIVE_RECORDS = "archive_records"
    }
}
