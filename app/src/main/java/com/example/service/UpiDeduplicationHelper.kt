package com.example.service

import com.example.data.local.TransactionEntity
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.model.TransactionType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import kotlin.math.abs

/**
 * Shared deduplication and merchant-enrichment engine for SMS broadcasts, inbox sync,
 * shared payment text, and real-time UPI app notifications.
 *
 * Rules:
 * 1. Match by UPI Reference Number / UTR first (case-insensitive, trimmed).
 * 2. Otherwise, match same transaction type + exact same amount within 3 minutes (180,000 ms).
 * 3. When merging duplicates, always prefer a real merchant name over generic placeholders
 *    (e.g., "your bank account", "your bank accoun...", "UPI Payment", "Unknown Merchant")
 *    and prefer a specific UPI app name (PhonePe, GPay, Paytm, BHIM, CRED, Amazon Pay)
 *    over generic "UPI".
 * 4. All check-then-save operations share [saveMutex] so simultaneous SMS + Notification
 *    events for the same payment cannot race and insert duplicate rows.
 */
object UpiDeduplicationHelper {

    /** Strict 3-minute (180 seconds) fallback deduplication window when UTR is unavailable. */
    const val TIME_MATCH_WINDOW_MS: Long = 180_000L

    /** Global mutex preventing concurrent SMS + Notification inserts from creating duplicates. */
    val saveMutex: Mutex = Mutex()

    private val REF_EXTRACT_REGEX = Regex("""(?i)\b(?:ref|utr)\s*[:#]?\s*([0-9A-Za-z]{8,24})\b""")

    private val AUTO_TRACKED_MARKERS = listOf(
        "auto-synced",
        "auto-captured",
        "auto-saved",
        "via sms",
        "via gpay",
        "via phonepe",
        "via paytm",
        "via bhim",
        "via cred",
        "via whatsapp",
        "via amazon",
        "via mobikwik",
        "via slice",
        "via super.money",
        "via fampay",
        "via navi",
        "via jupiter",
        "via payzapp",
        "via samsung",
        "via bharatpe",
        "ref:",
        "utr:"
    )

    data class DbMergePlan(
        val entitiesToUpdate: List<TransactionEntity>,
        val idsToDelete: List<String>
    )

    fun extractRefFromNotes(notes: String?): String? {
        if (notes.isNullOrBlank()) return null
        return REF_EXTRACT_REGEX.find(notes)?.groupValues?.getOrNull(1)?.trim()?.uppercase(Locale.ROOT)
    }

    fun isAutoTrackedNote(notes: String?): Boolean {
        if (notes.isNullOrBlank()) return false
        val lower = notes.lowercase(Locale.ROOT)
        return AUTO_TRACKED_MARKERS.any { it in lower }
    }

    fun extractSpecificAppLabel(notes: String?): String? {
        if (notes.isNullOrBlank()) return null
        return UpiParserService.detectSpecificUpiApp(notes)
    }

    private fun normalizeRef(ref: String?): String? {
        val trimmed = ref?.trim()?.uppercase(Locale.ROOT)
        return trimmed?.takeIf { it.length >= 6 }
    }

    private fun isSameNormalizedRef(existingNotes: String?, candidateRef: String?): Boolean {
        val normCandidate = normalizeRef(candidateRef) ?: return false
        if (existingNotes.isNullOrBlank()) return false
        val existingRef = normalizeRef(extractRefFromNotes(existingNotes))
        if (existingRef != null && existingRef == normCandidate) return true
        return existingNotes.uppercase(Locale.ROOT).contains(normCandidate)
    }

    fun isSameTransaction(
        existingType: String,
        existingTimestamp: Long,
        existingAmount: Double,
        existingNotes: String?,
        candidateType: TransactionType,
        candidateTimestamp: Long,
        candidateAmount: Double,
        candidateRef: String?
    ): Boolean {
        if (existingType != candidateType.name) return false
        // 1. Primary key: UTR / UPI Reference Number match (regardless of time gap)
        if (isSameNormalizedRef(existingNotes, candidateRef)) {
            return true
        }
        // 2. Fallback: exact same amount within 3 minutes (180 seconds)
        return abs(existingTimestamp - candidateTimestamp) <= TIME_MATCH_WINDOW_MS &&
            abs(existingAmount - candidateAmount) < 0.01
    }

    fun findMatchingEntity(
        existingList: List<TransactionEntity>,
        parsed: ParsedUpiData,
        timestamp: Long
    ): TransactionEntity? {
        // First pass: prefer exact UTR match across the whole list
        val normRef = normalizeRef(parsed.upiRef)
        if (normRef != null) {
            existingList.firstOrNull { tx ->
                tx.transactionType == parsed.type.name && isSameNormalizedRef(tx.notes, normRef)
            }?.let { return it }
        }
        // Second pass: exact same amount within 3 minutes (180s)
        return existingList.firstOrNull { tx ->
            tx.transactionType == parsed.type.name &&
                abs(tx.timestamp - timestamp) <= TIME_MATCH_WINDOW_MS &&
                abs(tx.amount - parsed.amount) < 0.01
        }
    }

    /**
     * Locates an existing transaction whose stored UPI app is still generic ("UPI") and matches
     * the exact same amount within a wider window (default 10 minutes), so delayed bank SMS
     * alerts can still be enriched with the exact UPI app from a payment notification without
     * creating duplicates.
     */
    fun findGenericAppEntityToEnrich(
        existingList: List<TransactionEntity>,
        amount: Double,
        type: TransactionType,
        timestamp: Long,
        windowMs: Long = 600_000L
    ): TransactionEntity? {
        return existingList
            .filter { tx ->
                tx.transactionType == type.name &&
                    abs(tx.amount - amount) < 0.01 &&
                    abs(tx.timestamp - timestamp) <= windowMs &&
                    extractSpecificAppLabel(tx.notes) == null
            }
            .minByOrNull { abs(it.timestamp - timestamp) }
    }

    private fun upgradeAppTagInNotes(existingNotes: String, preferredAppLabel: String): Pair<String, Boolean> {
        val isSpecific = !preferredAppLabel.equals("UPI", ignoreCase = true) && preferredAppLabel.isNotBlank()
        if (!isSpecific) return existingNotes to false

        if (existingNotes.contains("(UPI)", ignoreCase = true)) {
            return existingNotes.replace(Regex("""(?i)\(UPI\)"""), "($preferredAppLabel)") to true
        }
        if (existingNotes.contains("via UPI", ignoreCase = true)) {
            return existingNotes.replace(Regex("""(?i)\bvia\s+UPI\b"""), "via $preferredAppLabel") to true
        }
        // If existing note has no specific UPI app label yet, append the app cleanly
        if (extractSpecificAppLabel(existingNotes) == null) {
            val updated = if (existingNotes.isBlank()) {
                "Auto-captured ($preferredAppLabel)"
            } else {
                "$existingNotes • $preferredAppLabel"
            }
            return updated to true
        }
        return existingNotes to false
    }

    private fun appendMissingRef(notes: String, ref: String?): Pair<String, Boolean> {
        val cleanRef = ref?.trim()?.takeIf { it.isNotBlank() } ?: return notes to false
        if (notes.uppercase(Locale.ROOT).contains(cleanRef.uppercase(Locale.ROOT))) return notes to false
        val updated = if (notes.isBlank()) "Ref: $cleanRef" else "$notes • Ref: $cleanRef"
        return updated to true
    }

    /**
     * Returns an updated [TransactionEntity] when [parsed] improves [existing]
     * (overwriting a generic placeholder merchant name with a real name, improving
     * category from Other on debits, upgrading generic UPI app tags, or attaching
     * a missing UPI reference number). Returns null if no change is needed.
     */
    fun buildEnrichedEntityOrNull(
        existing: TransactionEntity,
        parsed: ParsedUpiData,
        preferredAppLabel: String = parsed.upiApp
    ): TransactionEntity? {
        val overwriteMerchant = UpiParserService.shouldOverwriteMerchant(existing.merchantName, parsed.merchantName)
        val (notesWithApp, upgradedApp) = upgradeAppTagInNotes(existing.notes.orEmpty(), preferredAppLabel)
        val (finalNotes, addedRef) = appendMissingRef(notesWithApp, parsed.upiRef)

        if (!overwriteMerchant && !upgradedApp && !addedRef) {
            return null
        }

        val updatedMerchant = if (overwriteMerchant) parsed.merchantName else existing.merchantName
        val updatedCategory = if (
            overwriteMerchant &&
            parsed.type == TransactionType.DEBIT &&
            existing.category == TransactionCategory.Other.name &&
            parsed.category != TransactionCategory.Other
        ) {
            parsed.category.name
        } else {
            existing.category
        }

        return existing.copy(
            merchantName = updatedMerchant,
            category = updatedCategory,
            notes = finalNotes.ifBlank { null }
        )
    }

    /**
     * In-memory variant used while deduplicating a batch of scanned SMS messages before DB insert.
     */
    fun buildEnrichedItemOrNull(
        existing: TransactionItem,
        parsed: ParsedUpiData,
        preferredAppLabel: String = parsed.upiApp
    ): TransactionItem? {
        val overwriteMerchant = UpiParserService.shouldOverwriteMerchant(existing.merchantName, parsed.merchantName)
        val (notesWithApp, upgradedApp) = upgradeAppTagInNotes(existing.notes.orEmpty(), preferredAppLabel)
        val (finalNotes, addedRef) = appendMissingRef(notesWithApp, parsed.upiRef)

        if (!overwriteMerchant && !upgradedApp && !addedRef) {
            return null
        }

        val updatedMerchant = if (overwriteMerchant) parsed.merchantName else existing.merchantName
        val updatedCategory = if (
            overwriteMerchant &&
            parsed.type == TransactionType.DEBIT &&
            existing.category == TransactionCategory.Other &&
            parsed.category != TransactionCategory.Other
        ) {
            parsed.category
        } else {
            existing.category
        }

        return existing.copy(
            merchantName = updatedMerchant,
            category = updatedCategory,
            notes = finalNotes.ifBlank { null }
        )
    }

    private fun shouldMergeStoredItems(a: TransactionItem, b: TransactionItem): Boolean {
        if (a.type != b.type) return false
        val refA = normalizeRef(extractRefFromNotes(a.notes))
        val refB = normalizeRef(extractRefFromNotes(b.notes))
        if (refA != null && refB != null && refA == refB) {
            return true
        }
        val withinWindow = abs(a.timestamp - b.timestamp) <= TIME_MATCH_WINDOW_MS
        val sameAmount = abs(a.amount - b.amount) < 0.01
        if (withinWindow && sameAmount) {
            // Protect deliberate manual duplicate entries; always merge auto-tracked SMS/notif duplicates
            return isAutoTrackedNote(a.notes) || isAutoTrackedNote(b.notes)
        }
        return false
    }

    private fun mergeTwoItems(keep: TransactionItem, duplicate: TransactionItem): TransactionItem {
        val overwriteMerchant = UpiParserService.shouldOverwriteMerchant(keep.merchantName, duplicate.merchantName)
        val mergedMerchant = if (overwriteMerchant) duplicate.merchantName else keep.merchantName
        val mergedCategory = if (
            keep.type == TransactionType.DEBIT &&
            keep.category == TransactionCategory.Other &&
            duplicate.category != TransactionCategory.Other
        ) {
            duplicate.category
        } else {
            keep.category
        }
        val dupApp = extractSpecificAppLabel(duplicate.notes).orEmpty()
        val (notesWithApp, _) = upgradeAppTagInNotes(keep.notes.orEmpty(), dupApp)
        val dupRef = extractRefFromNotes(duplicate.notes)
        val (mergedNotes, _) = appendMissingRef(notesWithApp, dupRef)

        return keep.copy(
            merchantName = mergedMerchant,
            category = mergedCategory,
            timestamp = minOf(keep.timestamp, duplicate.timestamp),
            notes = mergedNotes.ifBlank { null }
        )
    }

    /**
     * Produces a strictly deduplicated list preserving original order semantics
     * (sorted chronologically by timestamp ascending internally for deterministic merging,
     * then sorted descending by timestamp for display consistency).
     * Guarantees already-stored duplicate SMS/notification rows never inflate totals or charts.
     */
    fun deduplicateTransactions(items: List<TransactionItem>): List<TransactionItem> {
        if (items.size <= 1) return items
        val sorted = items.sortedBy { it.timestamp }
        val result = mutableListOf<TransactionItem>()
        for (candidate in sorted) {
            val matchIdx = result.indexOfFirst { existing -> shouldMergeStoredItems(existing, candidate) }
            if (matchIdx != -1) {
                result[matchIdx] = mergeTwoItems(result[matchIdx], candidate)
            } else {
                result.add(candidate)
            }
        }
        return result.sortedByDescending { it.timestamp }
    }

    /**
     * Computes a safe database cleanup plan merging existing auto-tracked duplicate rows
     * already stored in Room into the single richest record per real payment.
     */
    fun computeDbMergePlan(entities: List<TransactionEntity>): DbMergePlan {
        if (entities.size <= 1) return DbMergePlan(emptyList(), emptyList())
        val sorted = entities.sortedBy { it.timestamp }
        val kept = mutableListOf<Pair<TransactionEntity, TransactionItem>>()
        val updatedIds = mutableSetOf<String>()
        val idsToDelete = mutableListOf<String>()

        for (entity in sorted) {
            val item = entity.toDomain()
            val matchIdx = kept.indexOfFirst { (_, existingItem) -> shouldMergeStoredItems(existingItem, item) }
            if (matchIdx != -1) {
                val (origEntity, existingItem) = kept[matchIdx]
                val merged = mergeTwoItems(existingItem, item)
                if (merged != existingItem) {
                    kept[matchIdx] = origEntity to merged
                    updatedIds.add(origEntity.id)
                }
                idsToDelete.add(entity.id)
            } else {
                kept.add(entity to item)
            }
        }

        val toUpdate = kept
            .filter { (orig, _) -> orig.id in updatedIds }
            .map { (orig, mergedItem) ->
                orig.copy(
                    merchantName = mergedItem.merchantName,
                    category = mergedItem.category.name,
                    timestamp = mergedItem.timestamp,
                    notes = mergedItem.notes
                )
            }

        return DbMergePlan(entitiesToUpdate = toUpdate, idsToDelete = idsToDelete)
    }
}
