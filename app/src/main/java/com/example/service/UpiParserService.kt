package com.example.service

import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import java.util.Locale
import java.util.regex.Pattern

data class ParsedUpiData(
    val amount: Double,
    val merchantName: String,
    val category: TransactionCategory,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val upiApp: String = "UPI",
    val upiRef: String? = null,
    val rawText: String = "",
    val type: TransactionType = TransactionType.DEBIT,
    val creditSubtype: String? = null
)

object UpiParserService {

    // Guard against OTP, 2FA, and verification messages
    private val OTP_PATTERNS = listOf(
        Pattern.compile("""\b(?:otp|one[\s-]+time[\s-]+password|verification[\s-]+code|security[\s-]+code|login[\s-]+code|secret[\s-]+code|auth(?:entication)?[\s-]+code|passcode|2fa|cvv)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bdo\s+not\s+share\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bvalid\s+(?:for|till)\s+\d+\s*(?:mins?|minutes?|seconds?)\b""", Pattern.CASE_INSENSITIVE)
    )

    // Guard against promotional loan / marketing spam
    private val PROMOTIONAL_PATTERNS = listOf(
        Pattern.compile("""\b(?:pre[- ]approved|apply\s+now|click\s+here|avail\s+loan|hurry|win\s+up\s+to|reward\s+points)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:interest\s+rate|credit\s+limit\s+increase|claim\s+your|flat\s+\d+%\s+off|get\s+up\s+to)\b""", Pattern.CASE_INSENSITIVE)
    )

    // Strict Received / Income (Credit) keywords
    private val CREDIT_PATTERNS = listOf(
        Pattern.compile("""\bcredited\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\breceived\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\badded\s+to\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\brefund(?:ed)?\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bcashback\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bdeposited\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\breversal\b""", Pattern.CASE_INSENSITIVE)
    )

    // Strict Sent / Expense (Debit) keywords
    private val DEBIT_PATTERNS = listOf(
        Pattern.compile("""\bdebited\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bsent\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bpaid\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\btransferred\s+to\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bspent\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bwithdrawn\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bdr\s+to\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bpayment\s+(?:of|to|successful)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bmoney\s+sent\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\btransfer\s+of\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bpurchase\s+at\b""", Pattern.CASE_INSENSITIVE)
    )

    // Strip trailing balance notices so "Bal Rs 12,450" is never mistaken for txn amount
    private val BALANCE_SUFFIX_PATTERN = Pattern.compile(
        """(?i)(?:avl\.?\s*bal(?:ance)?|avail(?:able)?\s*bal(?:ance)?|total\s*bal(?:ance)?|closing\s*bal(?:ance)?|curr(?:ent)?\s*bal(?:ance)?|\bbal\b\.?)\s*(?:is|:|-)?\s*(?:INR|Rs\.?|₹)?\s*[\d,]+(?:\.\d{1,2})?"""
    )

    // Promo tail mentioning future cashback on a debit SMS (e.g. "Earn cashback Rs.50")
    private val PROMO_CASHBACK_OFFER_PATTERN = Pattern.compile(
        """(?i)\b(?:enjoy|earn|win|get|unlock|eligible\s+for)\b[^.\n]{0,30}\bcashback\b|\bcashback\s+offer\b"""
    )

    // Amount regexes prioritizing action-linked amounts first
    private val DEBIT_AMOUNT_PATTERNS = listOf(
        Pattern.compile("""(?:debited\s+(?:by|for|with)?|spent|sent|paid|transferred|withdrawn|payment\s+of)\s*(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)\s*(?:debited|paid|spent|sent|transferred|withdrawn)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""([\d,]+(?:\.\d{1,2})?)\s*(?:INR|Rs\.?|₹)""", Pattern.CASE_INSENSITIVE)
    )

    private val CREDIT_AMOUNT_PATTERNS = listOf(
        Pattern.compile("""(?:credited\s+(?:by|with|for)?|received|refund\s+(?:of)?|cashback\s+(?:of)?|deposited|added)\s*(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)\s*(?:credited|received|refunded|deposited|added)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""([\d,]+(?:\.\d{1,2})?)\s*(?:INR|Rs\.?|₹)""", Pattern.CASE_INSENSITIVE)
    )

    // Strict delimiter lookahead for merchant/sender extraction
    private const val PARTY_TERMINATORS =
        """(?:\s+(?:on|from|via|by|ref|refno|utr|using|dated|with|through|towards|toward|for|txn|info|vpa|upi|avl|avail|available|bal|balance|successful|completed|in|into|at)\b|[.,;\n|()]+|$)"""

    // Info: narration pattern (common in ICICI, Axis, HDFC, Kotak, SBI alerts)
    private val INFO_PATTERNS = listOf(
        Pattern.compile("""\binfo\s*[:\-]\s*([^\n;,|]+?)(?=\s+(?:on|via|ref|refno|utr|avl|avail|available|bal|balance|vpa|if\s+not)\b|[.;,\n|]|$)""", Pattern.CASE_INSENSITIVE)
    )

    // VPA patterns supporting optional display name in parentheses or plain handle
    private val VPA_PATTERNS = listOf(
        Pattern.compile("""\bvpa\s*[:\-]?\s*[A-Za-z0-9._-]+@[A-Za-z0-9_-]+\s*\(([^)]+)\)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:to|from)?\s*\bvpa\s*[:\-]?\s*([A-Za-z0-9._-]+@[A-Za-z0-9_-]+)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bvpa\s*[:\-]\s*([A-Za-z0-9][A-Za-z0-9\s&.'_-]{1,40}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE)
    )

    // Merchant extraction patterns for Sent / Debit messages (ordered by specificity)
    private val DEBIT_MERCHANT_PATTERNS = listOf(
        Pattern.compile("""\b(?:paid\s+to|transferred\s+to|trf\s+to|sent\s+to|debited\s+(?:towards|to)|spent\s+at|paid\s+at|purchase\s+at)\s+([A-Za-z0-9][A-Za-z0-9\s&.'_/\-@]{1,50}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bto\s+([A-Za-z0-9][A-Za-z0-9\s&.'_/\-@]{1,50}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:towards|at)\s+([A-Za-z0-9][A-Za-z0-9\s&.'_/\-@]{1,50}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE)
    )

    // Sender / Source extraction patterns for Received / Credit messages (ordered by specificity)
    private val CREDIT_SOURCE_PATTERNS = listOf(
        Pattern.compile("""\b(?:received\s+from|credited\s+(?:by|from)|refund\s+from|cashback\s+from|deposited\s+by|sent\s+by)\s+([A-Za-z0-9][A-Za-z0-9\s&.'_/\-@]{1,50}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:from|by)\s+([A-Za-z0-9][A-Za-z0-9\s&.'_/\-@]{1,50}?)$PARTY_TERMINATORS""", Pattern.CASE_INSENSITIVE)
    )

    // NPCI/Bank UPI slash narration segments to skip when locating the real party name
    private val UPI_SLASH_SKIP_SEGMENTS = setOf(
        "p2m", "p2a", "p2p", "dr", "cr", "upi", "imps", "neft", "rtgs", "na",
        "payment", "pay", "transfer", "trf", "info", "ref", "utr", "in",
        "hdfc", "hdfcbank", "sbin", "sbi", "icic", "icici", "utib", "axis",
        "kkbk", "kotak", "yesb", "indb", "idfb", "barc", "pnb", "cnrb", "ubin",
        "okhdfcbank", "okaxis", "oksbi", "okicici", "ybl", "ibl", "axl", "apl"
    )

    // Generic / placeholder merchant names that must never be persisted as real recipients
    private val EXACT_GENERIC_NAMES = setOf(
        "your bank account", "your bank", "bank account", "my bank account",
        "linked bank account", "linked account", "primary account", "default account",
        "savings account", "saving account", "current account", "salary account",
        "bank", "account", "acct", "a/c", "ac", "wallet", "upi wallet",
        "upi payment", "upi merchant", "upi transfer", "upi transaction", "upi txn",
        "upi debit", "upi credit", "upi", "online payment", "bill payment",
        "payment", "transfer", "money transfer", "money received", "debit", "credit",
        "transaction", "txn", "unknown", "unknown merchant", "unknown recipient",
        "unknown sender", "merchant", "payee", "recipient", "beneficiary", "sender",
        "self", "user", "customer", "dear customer", "dear user", "upi user",
        "your", "you", "yours", "rs", "inr", "linked", "na", "n/a", "none", "null",
        "info", "ref", "utr", "p2m", "p2a", "p2p", "dr", "cr", "imps", "neft", "rtgs",
        "pos", "ecom", "hdfc", "hdfc bank", "sbi", "state bank", "icici", "icici bank",
        "axis", "axis bank", "kotak", "kotak bank", "kotak811", "pnb", "bob",
        "canara bank", "union bank", "indusind", "yes bank", "idfc",
        "phonepe", "google pay", "gpay", "paytm", "paytm upi", "bhim", "bhim upi",
        "cred", "cred upi", "whatsapp pay", "payment successful", "transaction alert",
        "debit alert", "credit alert", "account alert", "bank alert", "money alert",
        "sent", "paid", "received", "debited", "credited"
    )

    private val GENERIC_MERCHANT_REGEXES = listOf(
        // Matches full or truncated "your bank account", "your bank accoun...", "bank acc", "your a/c", etc.
        Regex("""^(?:your|my|the|a|linked|primary|default|savings?|current|salary|bank)\s+(?:bank\s+)?a/?c(?:c(?:o(?:u(?:n(?:t)?)?)?)?|t)?$"""),
        Regex("""^your\s+bank\b.*"""),
        Regex("""^(?:my|the|linked|primary|savings?|current|salary)\s+bank\b.*"""),
        Regex("""^bank\s+a/?c(?:c(?:o(?:u(?:n(?:t)?)?)?)?|t)?\b.*"""),
        Regex("""^(?:upi|online|card|net\s*banking|bank)\s+(?:payment|transfer|txn|transaction|debit|credit|merchant|alert)s?$"""),
        Regex("""^(?:payment|transaction|txn|alert)\s+(?:of|to|from|alert|successful|completed|received|sent|paid|debited|credited)\b.*"""),
        Regex("""^(?:dear|hi|hello)\s+(?:customer|user|upi\s+user|member|cardholder)\b.*"""),
        Regex("""^(?:a/?c|acct|account)\s*(?:no\.?)?\s*[x*•\d-]*.*$"""),
        Regex("""^[x*•#]+[\d\s-]*$"""),
        Regex("""^\d+$"""),
        Regex("""^(?:rs\.?|inr|₹)\s*[\d,]+(?:\.\d{1,2})?$""")
    )

    // Patterns for UPI Reference / UTR
    private val UPI_REF_PATTERNS = listOf(
        Pattern.compile("""(?:UPI\s*(?:ref|reference|txn|transaction|id|no\.?)?[:\s#]*|UTR[:\s#]*)([0-9]{8,18})""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:Txn\s*ID|Ref\s*No\.?)[:\s#]*([0-9A-Za-z]{8,24})""", Pattern.CASE_INSENSITIVE)
    )

    /**
     * Strictly classifies a bank/UPI message into [TransactionType.DEBIT] (Sent/Expense)
     * or [TransactionType.CREDIT] (Received/Income). Returns null if neither can be confirmed.
     */
    fun classifyTransactionType(rawText: String): TransactionType? {
        val text = rawText.trim()
        if (text.isBlank()) return null

        // Ignore promotional cashback mentions inside debit alerts (e.g. "Debited Rs 250. Earn cashback offer!")
        val cleanedForCredit = PROMO_CASHBACK_OFFER_PATTERN.matcher(text).replaceAll(" ")

        val firstCreditIdx = firstMatchIndex(CREDIT_PATTERNS, cleanedForCredit)
        val firstDebitIdx = firstMatchIndex(DEBIT_PATTERNS, text)

        if (firstCreditIdx != null && firstDebitIdx == null) {
            return TransactionType.CREDIT
        }
        if (firstDebitIdx != null && firstCreditIdx == null) {
            return TransactionType.DEBIT
        }
        if (firstCreditIdx != null && firstDebitIdx != null) {
            val lower = cleanedForCredit.lowercase(Locale.ROOT)
            val isExplicitRefundOrReversal =
                lower.contains("refund") || lower.contains("reversal") ||
                    lower.contains("credited") || lower.contains("deposited") ||
                    lower.contains("added to")
            val isStrongDebitFirst =
                firstDebitIdx < firstCreditIdx &&
                    (Regex("""\b(?:debited|sent|withdrawn|spent)\b""", RegexOption.IGNORE_CASE).find(text)?.range?.first
                        ?.let { it < firstCreditIdx } == true)

            return if (isStrongDebitFirst && !lower.contains("refunded") && !lower.contains("credited back")) {
                TransactionType.DEBIT
            } else if (isExplicitRefundOrReversal && firstCreditIdx <= firstDebitIdx) {
                TransactionType.CREDIT
            } else if (firstCreditIdx < firstDebitIdx) {
                TransactionType.CREDIT
            } else {
                TransactionType.DEBIT
            }
        }

        // Strictly ignore messages without explicit bank/UPI debit or credit indicators (e.g., personal chats mentioning "UPI")
        return null
    }

    private fun firstMatchIndex(patterns: List<Pattern>, text: String): Int? {
        var best: Int? = null
        for (pattern in patterns) {
            val m = pattern.matcher(text)
            if (m.find()) {
                val idx = m.start()
                if (best == null || idx < best) best = idx
            }
        }
        return best
    }

    /**
     * Parses a bank or UPI transaction message into structured [ParsedUpiData].
     * Strictly tags every transaction as [TransactionType.DEBIT] (Expense) or
     * [TransactionType.CREDIT] (Received Money) so credits never count as expenses.
     * Returns null for OTPs, promotional spam, or non-transactional messages.
     */
    fun parseUpiMessage(rawText: String, senderAddress: String? = null): ParsedUpiData? {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return null

        // 1. Guard against OTP messages
        if (OTP_PATTERNS.any { it.matcher(trimmed).find() }) {
            return null
        }

        // 2. Guard against Promotional / Loan spam
        if (PROMOTIONAL_PATTERNS.any { it.matcher(trimmed).find() }) {
            return null
        }

        // 3. Strictly classify Debit vs Credit
        val txType = classifyTransactionType(trimmed) ?: return null

        // 4. Strip trailing balance snippet so balance amount is never parsed as txn amount
        val textWithoutBalance = BALANCE_SUFFIX_PATTERN.matcher(trimmed).replaceAll(" ")

        // 5. Extract Amount
        val amountPatterns = if (txType == TransactionType.CREDIT) CREDIT_AMOUNT_PATTERNS else DEBIT_AMOUNT_PATTERNS
        var amount: Double? = null
        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(textWithoutBalance)
            if (matcher.find()) {
                val cleanStr = matcher.group(1)?.replace(",", "")
                val candidate = cleanStr?.toDoubleOrNull()
                if (candidate != null && candidate > 0) {
                    amount = candidate
                    break
                }
            }
        }

        // Fallback for quick manual paste like "150 Swiggy"
        if (amount == null) {
            val fallbackMatcher = Pattern.compile("""^(\d+(?:\.\d{1,2})?)\b""").matcher(textWithoutBalance)
            if (fallbackMatcher.find()) {
                amount = fallbackMatcher.group(1)?.toDoubleOrNull()
            }
        }

        if (amount == null || amount <= 0.0) return null

        // 6. Extract real Merchant (Debit) or Sender / Source (Credit), rejecting generic placeholders
        val fallbackLabel = if (txType == TransactionType.CREDIT) "Unknown Sender" else "Unknown Merchant"
        val extractedRealParty = extractBestPartyName(textWithoutBalance, txType)
        val finalMerchant = extractedRealParty ?: if (txType == TransactionType.CREDIT) {
            extractFallbackCreditSource(trimmed)
        } else {
            extractFallbackMerchant(trimmed)
        }.ifBlank { fallbackLabel }

        // 7. Extract UPI App from message text, VPA handles, and SMS sender ID
        val upiApp = detectUpiApp(trimmed, senderAddress)

        // 8. Extract UPI Reference Number (UTR)
        var upiRef: String? = null
        for (pattern in UPI_REF_PATTERNS) {
            val matcher = pattern.matcher(trimmed)
            if (matcher.find()) {
                val r = matcher.group(1)?.trim()
                if (!r.isNullOrBlank()) {
                    upiRef = r
                    break
                }
            }
        }

        // 9. Categorize & compute subtype in memory so raw SMS text is never retained or persisted
        val category = if (txType == TransactionType.CREDIT) {
            TransactionCategory.Other
        } else {
            autoCategorize(finalMerchant, trimmed)
        }
        val creditSubtype = if (txType == TransactionType.CREDIT) {
            inferCreditSubtype(finalMerchant, trimmed)
        } else {
            null
        }

        return ParsedUpiData(
            amount = amount,
            merchantName = finalMerchant,
            category = category,
            paymentMethod = PaymentMethod.UPI,
            upiApp = upiApp,
            upiRef = upiRef,
            rawText = "",
            type = txType,
            creditSubtype = creditSubtype
        )
    }

    /**
     * Returns true when [name] is empty, masked, truncated, or a generic placeholder such as
     * `"your bank account"`, `"your bank accoun..."`, `"UPI Payment"`, or `"Unknown Merchant"`.
     */
    fun isGenericMerchantName(name: String?): Boolean {
        if (name.isNullOrBlank()) return true
        val normalized = name
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("""[.…]+$"""), "")
            .replace(Regex("""^[:;\-\s]+|[:;\-\s]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (normalized.length <= 1) return true
        if (normalized in EXACT_GENERIC_NAMES) return true
        if (normalized.startsWith("a/c") || normalized.startsWith("ac ") || normalized.startsWith("acct ")) return true
        if (GENERIC_MERCHANT_REGEXES.any { it.matches(normalized) }) return true
        // Masked account fragments like "xx1234", "*4321", "bank xx4321"
        if (Regex("""^[a-z]{0,4}[x*•]+\d{2,}$""").matches(normalized)) return true
        return false
    }

    /**
     * Returns true when [existingMerchant] is a generic placeholder and [candidateMerchant]
     * is an actual recipient/merchant name that should replace it.
     */
    fun shouldOverwriteMerchant(existingMerchant: String?, candidateMerchant: String?): Boolean {
        return isGenericMerchantName(existingMerchant) && !isGenericMerchantName(candidateMerchant)
    }

    /**
     * Extracts a clean recipient name directly from a UPI app notification title (e.g., GPay
     * sends `title = "Swiggy"`, `text = "You paid ₹250.00"` without a "to" keyword).
     */
    fun extractNotificationTitleMerchant(title: String?): String? {
        if (title.isNullOrBlank()) return null
        val raw = title.trim()
        val lower = raw.lowercase(Locale.ROOT)
        // Skip titles that are full payment sentences or alerts instead of a payee name
        val sentenceMarkers = listOf(
            "paid", "sent", "debited", "credited", "received", "withdrawn", "deposited",
            "refund", "cashback", "₹", "rs.", "inr", "successful", "failed", "pending",
            "alert", "reminder", "otp", "balance"
        )
        if (sentenceMarkers.any { it in lower }) return null
        val cleaned = cleanMerchantName(raw, fallbackLabel = "")
        return cleaned.takeIf { it.isNotBlank() && !isGenericMerchantName(it) }
    }

    private fun extractBestPartyName(text: String, txType: TransactionType): String? {
        // 1. Check "Info:" field first (handles ICICI/Axis/Kotak/HDFC narrations reliably)
        for (pattern in INFO_PATTERNS) {
            val matcher = pattern.matcher(text)
            while (matcher.find()) {
                val infoBody = matcher.group(1)?.trim().orEmpty()
                if (infoBody.contains("UPI/", ignoreCase = true)) {
                    extractFromUpiSlashNarration(infoBody)?.let { return it }
                }
                val fromInfo = validateAndCleanCandidate(infoBody)
                if (fromInfo != null) return fromInfo
            }
        }

        // 2. Check structured "UPI/..." slash narration anywhere in the message
        extractFromUpiSlashNarration(text)?.let { return it }

        // 3. Check explicit "to"/"paid to" (debit) or "from"/"by" (credit) — iterate ALL matches
        //    so generic phrases like "to your bank account" are skipped cleanly.
        val partyPatterns = if (txType == TransactionType.CREDIT) CREDIT_SOURCE_PATTERNS else DEBIT_MERCHANT_PATTERNS
        for (pattern in partyPatterns) {
            val matcher = pattern.matcher(text)
            while (matcher.find()) {
                val rawCandidate = matcher.group(1)?.trim().orEmpty()
                if (rawCandidate.contains("UPI/", ignoreCase = true)) {
                    extractFromUpiSlashNarration(rawCandidate)?.let { return it }
                }
                // Check if "to VPA user@bank (Display Name)" or "to VPA user@bank"
                if (rawCandidate.startsWith("vpa", ignoreCase = true)) {
                    extractFromVpaPatterns(text)?.let { return it }
                    extractFromVpaPatterns(rawCandidate)?.let { return it }
                }
                val cleaned = validateAndCleanCandidate(rawCandidate)
                if (cleaned != null) return cleaned
            }
        }

        // 4. Check standalone "VPA ..." anywhere in the text
        extractFromVpaPatterns(text)?.let { return it }

        return null
    }

    private fun extractFromVpaPatterns(text: String): String? {
        for (pattern in VPA_PATTERNS) {
            val matcher = pattern.matcher(text)
            while (matcher.find()) {
                val cleaned = validateAndCleanCandidate(matcher.group(1))
                if (cleaned != null) return cleaned
            }
        }
        return null
    }

    private fun extractFromUpiSlashNarration(text: String): String? {
        val narrationMatcher = Pattern.compile(
            """\bUPI/([^\n;,|.]+?)(?=\s+(?:on|via|ref|refno|utr|avl|avail|available|bal|balance|vpa|if\s+not|debited|credited|successful|completed|for|using)\b|[.,;\n|]|$)""",
            Pattern.CASE_INSENSITIVE
        ).matcher(text)
        while (narrationMatcher.find()) {
            val fullNarration = narrationMatcher.group(1) ?: continue
            val segments = fullNarration.split("/")
            // First pass: prefer a plain human-readable name segment (skip P2M/DR/digits/IFSC/VPA)
            for (seg in segments) {
                val trimmed = seg.trim()
                if (trimmed.isBlank() || trimmed.contains("@")) continue
                val segLower = trimmed.lowercase(Locale.ROOT)
                if (segLower in UPI_SLASH_SKIP_SEGMENTS) continue
                if (trimmed.all { it.isDigit() || it == '-' || it == '*' || it == 'x' || it == 'X' }) continue
                // Skip 11-char IFSC codes like HDFC0001234 or SBIN0004321
                if (Regex("""^[A-Za-z]{4}0[A-Za-z0-9]{6}$""").matches(trimmed)) continue
                val cleaned = validateAndCleanCandidate(trimmed)
                if (cleaned != null) return cleaned
            }
            // Second pass: fall back to a VPA handle inside the slash narration
            for (seg in segments) {
                val trimmed = seg.trim()
                if (trimmed.contains("@")) {
                    val cleaned = validateAndCleanCandidate(trimmed)
                    if (cleaned != null) return cleaned
                }
            }
        }
        return null
    }

    private fun validateAndCleanCandidate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (isGenericMerchantName(trimmed)) return null
        val cleaned = cleanMerchantName(trimmed, fallbackLabel = "")
        if (cleaned.isBlank() || isGenericMerchantName(cleaned)) return null
        return cleaned
    }

    private fun cleanMerchantName(raw: String, fallbackLabel: String = "Unknown Merchant"): String {
        var cleaned = raw.trim()
        if (cleaned.contains("@")) {
            val handlePrefix = cleaned.substringBefore("@")
            cleaned = handlePrefix.replace(Regex("""\d+"""), "").replace(".", " ").replace("_", " ")
        }

        cleaned = cleaned
            .replace(Regex("""(?i)^(?:info|vpa|upi|mr|mrs|ms|dr)[:.\-\s]+"""), "")
            .replace(Regex("""(?i)\b(pvt|ltd|limited|llp|inc|corp|vpa|inf|info)\b"""), "")
            .replace(Regex("""[.…]+$"""), "")
            .replace(Regex("""[0-9/_-]+"""), " ")
            .replace(Regex("""^[:;,\-\s]+|[:;,\-\s]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        return if (cleaned.isBlank() || isGenericMerchantName(cleaned)) {
            fallbackLabel
        } else {
            cleaned
        }
    }

    private fun extractFallbackCreditSource(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            "salary" in lower -> "Salary Credit"
            "refund" in lower -> {
                when {
                    "amazon" in lower -> "Amazon Refund"
                    "flipkart" in lower -> "Flipkart Refund"
                    "swiggy" in lower -> "Swiggy Refund"
                    "zomato" in lower -> "Zomato Refund"
                    "myntra" in lower -> "Myntra Refund"
                    else -> "Refund Credit"
                }
            }
            "cashback" in lower -> {
                when {
                    "google pay" in lower || "gpay" in lower -> "Google Pay Cashback"
                    "phonepe" in lower -> "PhonePe Cashback"
                    "paytm" in lower -> "Paytm Cashback"
                    "amazon" in lower -> "Amazon Pay Cashback"
                    "cred" in lower -> "CRED Cashback"
                    else -> "Cashback Reward"
                }
            }
            "deposited" in lower -> "Cash / Bank Deposit"
            "added to" in lower -> "Wallet Top-up"
            "amazon" in lower -> "Amazon Pay"
            else -> "Unknown Sender"
        }
    }

    private fun extractFallbackMerchant(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            "swiggy" in lower -> "Swiggy"
            "zomato" in lower -> "Zomato"
            "blinkit" in lower -> "Blinkit"
            "zepto" in lower -> "Zepto"
            "instamart" in lower -> "Instamart"
            "bigbasket" in lower -> "BigBasket"
            "dmart" in lower -> "DMart"
            "uber" in lower -> "Uber"
            "ola" in lower -> "Ola"
            "rapido" in lower -> "Rapido"
            "chai" in lower || "tea" in lower -> "Chai Point"
            "fuel" in lower || "petrol" in lower || "diesel" in lower -> "Fuel Station"
            "reliance" in lower -> "Reliance Smart"
            "amazon" in lower -> "Amazon Pay"
            "flipkart" in lower -> "Flipkart"
            "netflix" in lower -> "Netflix"
            "airtel" in lower -> "Airtel"
            "jio" in lower -> "Jio"
            "apollo" in lower -> "Apollo Pharmacy"
            "atm" in lower || "withdrawn" in lower -> "ATM Withdrawal"
            else -> "Unknown Merchant"
        }
    }

    /**
     * Infers a clean income/credit subtype label for display & filtering inside Received Money tab.
     */
    fun inferCreditSubtype(merchantName: String, notes: String? = null): String {
        val combined = "$merchantName ${notes.orEmpty()}".lowercase(Locale.ROOT)
        return when {
            "refund" in combined || "reversal" in combined -> "Refund"
            "cashback" in combined || "reward" in combined -> "Cashback"
            "salary" in combined -> "Salary"
            "deposit" in combined -> "Deposit"
            "added" in combined || "top-up" in combined || "wallet" in combined -> "Added"
            else -> "Received"
        }
    }

    private val UPI_APP_RULES: List<Pair<Regex, String>> = listOf(
        // Google Pay (handles, names, sender IDs)
        Regex("""(?:@okhdfcbank|@okhdfc|@okaxis|@oksbi|@okicici|@okicic|@okbizaxis|@okbizicici|@okbizhdfc|@okbizsbi|\bgoogle[\s-]*pay\b|\bg[\s-]*pay\b|\bgpayin\b|\bgpay\.in\b|\btez\b|\bokhdfc\b|\bokaxis\b|\boksbi\b|\bokicici\b|\bokicic\b)""", RegexOption.IGNORE_CASE) to "Google Pay",
        // PhonePe (handles, names, sender IDs)
        Regex("""(?:@ybl|@ibl|@axl|\bphone[\s-]*pe\b|\bphonepay\b|\bphonpe\b|\bphnpe\b|\bphpe\b|\bphonepe\.com\b)""", RegexOption.IGNORE_CASE) to "PhonePe",
        // Paytm (handles, names, sender IDs)
        Regex("""(?:@paytm|@paytmqr|@pthdfc|@ptaxis|@ptsbi|@ptyes|@ptpay|\bpaytm(?:b|bank|wallet|merchant|upi|qr)?\b|\bpaytm\.com\b)""", RegexOption.IGNORE_CASE) to "Paytm UPI",
        // Amazon Pay
        Regex("""(?:@apl|@yapl|@rapl|\bamazon[\s-]*pay\b|\bamazonpay\b|\bamzpay\b)""", RegexOption.IGNORE_CASE) to "Amazon Pay",
        // WhatsApp Pay
        Regex("""(?:@waaxis|@wahdfcbank|@wahdfc|@wasbi|@waicici|@waicic|\bwhatsapp(?:\s*pay)?\b|\bwa[\s-]*pay\b)""", RegexOption.IGNORE_CASE) to "WhatsApp Pay",
        // CRED (strict word boundaries so "credited" / "credit" NEVER match!)
        Regex("""(?:@axisb|\bcred[\s-]*pay\b|\bcredin\b|\bcred\.club\b|\bcred\s+upi\b|\bcred\b)""", RegexOption.IGNORE_CASE) to "CRED UPI",
        // BHIM
        Regex("""(?:\bbhim[\s-]*sbi[\s-]*pay\b)""", RegexOption.IGNORE_CASE) to "BHIM SBI Pay",
        Regex("""(?:\bbhim(?:up|upi)?\b)""", RegexOption.IGNORE_CASE) to "BHIM UPI",
        // PayZapp
        Regex("""(?:@payzapp|@pz\b|\bpayzapp\b|\bpzapp\b)""", RegexOption.IGNORE_CASE) to "PayZapp",
        // Samsung Pay
        Regex("""(?:@pingpay|\bsamsung[\s-]*pay\b)""", RegexOption.IGNORE_CASE) to "Samsung Pay",
        // BharatPe
        Regex("""(?:\bbharat[\s-]*pe\b)""", RegexOption.IGNORE_CASE) to "BharatPe",
        // MobiKwik
        Regex("""(?:@ikwik|\bmobikwik\b|\bmobikw\b)""", RegexOption.IGNORE_CASE) to "MobiKwik",
        // Slice
        Regex("""(?:@sliceaxis|@slice|\bslice[\s-]*pay\b|\bslicep\b)""", RegexOption.IGNORE_CASE) to "Slice",
        // super.money
        Regex("""(?:@superyes|\bsuper\.?money\b|\bsupmny\b)""", RegexOption.IGNORE_CASE) to "super.money",
        // FamPay
        Regex("""(?:@fam|\bfampay\b)""", RegexOption.IGNORE_CASE) to "FamPay",
        // Tata Neu
        Regex("""(?:@tapicici|\btata[\s-]*neu\b|\btatane\b)""", RegexOption.IGNORE_CASE) to "Tata Neu",
        // Airtel Payments Bank
        Regex("""(?:@airtel|\bairtel[\s-]*pay(?:ments)?\b)""", RegexOption.IGNORE_CASE) to "Airtel Pay",
        // Freecharge
        Regex("""(?:@freecharge|\bfreecharge\b)""", RegexOption.IGNORE_CASE) to "Freecharge",
        // JioPay
        Regex("""(?:@jio|\bjio[\s-]*pay\b)""", RegexOption.IGNORE_CASE) to "JioPay",
        // Navi
        Regex("""(?:@naviaxis|\bnavi[\s-]*upi\b|\bnavfin\b|\bvia\s+navi\b|\(navi\b)""", RegexOption.IGNORE_CASE) to "Navi UPI",
        // Jupiter
        Regex("""(?:@jupiteraxis|\bjupiter\b)""", RegexOption.IGNORE_CASE) to "Jupiter",
        // Fi Money
        Regex("""(?:@fifederal|\bfi[\s-]*money\b)""", RegexOption.IGNORE_CASE) to "Fi Money",
        // POP UPI
        Regex("""(?:@popyes|\bpop[\s-]*upi\b|\bpopclub\b)""", RegexOption.IGNORE_CASE) to "POP UPI",
        // Groww Pay
        Regex("""(?:\bgroww[\s-]*pay\b|\bgroww\b)""", RegexOption.IGNORE_CASE) to "Groww Pay",
        // Major Indian Bank UPI apps when explicitly mentioned
        Regex("""(?:\bimobile(?:\s*pay)?\b)""", RegexOption.IGNORE_CASE) to "iMobile Pay",
        Regex("""(?:\byono(?:\s*sbi)?\b)""", RegexOption.IGNORE_CASE) to "YONO SBI",
        Regex("""(?:\bbob\s*world\b)""", RegexOption.IGNORE_CASE) to "bob World",
        Regex("""(?:\bcanara\s*ai1\b)""", RegexOption.IGNORE_CASE) to "Canara ai1",
        Regex("""(?:\bpnb\s*one\b)""", RegexOption.IGNORE_CASE) to "PNB One",
        Regex("""(?:\bvyom(?:\s*upi)?\b)""", RegexOption.IGNORE_CASE) to "Vyom UPI",
        Regex("""(?:\bkotak\s*811\b)""", RegexOption.IGNORE_CASE) to "Kotak811"
    )

    // Indian bank SMS narrations often strip the '@' symbol (e.g. "UPI/DR/123/SHOP/YBL." or "Refno:123(ybl)").
    private val NARRATION_PSP_TOKEN_RULES: List<Pair<Regex, String>> = listOf(
        Regex("""(?:^|[/@\-_\s.:,();])(okhdfcbank|okhdfc|okaxis|oksbi|okicici|okicic|okbizaxis|okbizicici|okbizhdfc|okbizsbi|gpay)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Google Pay",
        Regex("""(?:^|[/@\-_\s.:,();])(ybl|ibl|axl|phpe|phonpe|phnpe)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "PhonePe",
        Regex("""(?:^|[/@\-_\s.:,();])(paytm|pthdfc|ptaxis|ptsbi|ptyes|ptpay|pytm|paytmqr)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Paytm UPI",
        Regex("""(?:^|[/@\-_\s.:,();])(apl|yapl|rapl|amzpay)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Amazon Pay",
        Regex("""(?:^|[/@\-_\s.:,();])(waaxis|wahdfcbank|wahdfc|wasbi|waicici|waicic)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "WhatsApp Pay",
        Regex("""(?:^|[/@\-_\s.:,();])(axisb)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "CRED UPI",
        Regex("""(?:^|[/@\-_\s.:,();])(ikwik)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "MobiKwik",
        Regex("""(?:^|[/@\-_\s.:,();])(sliceaxis)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Slice",
        Regex("""(?:^|[/@\-_\s.:,();])(superyes)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "super.money",
        Regex("""(?:^|[/@\-_\s.:,();])(naviaxis)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Navi UPI",
        Regex("""(?:^|[/@\-_\s.:,();])(jupiteraxis)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Jupiter",
        Regex("""(?:^|[/@\-_\s.:,();])(fifederal)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Fi Money",
        Regex("""(?:^|[/@\-_\s.:,();])(popyes)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "POP UPI",
        Regex("""(?:^|[/@\-_\s.:,();])(tapicici)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Tata Neu",
        Regex("""(?:^|[/@\-_\s.:,();])(pingpay)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "Samsung Pay",
        Regex("""(?:^|[/@\-_\s.:,();])(payzapp)(?:$|[/@\-_\s.:,();])""", RegexOption.IGNORE_CASE) to "PayZapp"
    )

    private val BHIM_AT_UPI_FALLBACK = Regex("""@upi\b""", RegexOption.IGNORE_CASE)

    /**
     * Returns a specific UPI app name if detected in [text] or [senderAddress], or null if generic/unknown.
     * Uses strict word boundaries so bank words like "credited" never false-match "CRED".
     */
    fun detectSpecificUpiApp(text: String, senderAddress: String? = null): String? {
        val combined = if (senderAddress.isNullOrBlank()) text else "$senderAddress $text"
        for ((regex, label) in UPI_APP_RULES) {
            if (regex.containsMatchIn(combined)) {
                return label
            }
        }
        // Check '@'-less PSP handle codes inside bank UPI slash/hyphen narrations
        if (combined.contains("upi", ignoreCase = true) || combined.contains("/") || combined.contains("-")) {
            for ((regex, label) in NARRATION_PSP_TOKEN_RULES) {
                if (regex.containsMatchIn(combined)) {
                    return label
                }
            }
        }
        // Lowest-priority handle check: NPCI BHIM "@upi"
        if (BHIM_AT_UPI_FALLBACK.containsMatchIn(combined)) {
            return "BHIM UPI"
        }
        // Extra fallback: check common sender-ID substrings like "VM-GPAY", "AD-PHONPE", "JD-PAYTMB"
        if (!senderAddress.isNullOrBlank()) {
            val senderUpper = senderAddress.uppercase(Locale.ROOT)
            return when {
                "GPAY" in senderUpper || "GOOGLE" in senderUpper -> "Google Pay"
                "PHONPE" in senderUpper || "PHONEP" in senderUpper -> "PhonePe"
                "PAYTM" in senderUpper -> "Paytm UPI"
                "BHIM" in senderUpper -> "BHIM UPI"
                "AMZPAY" in senderUpper || "AMAZON" in senderUpper -> "Amazon Pay"
                "WHATSP" in senderUpper || "WHTSAP" in senderUpper -> "WhatsApp Pay"
                "PAYZAP" in senderUpper -> "PayZapp"
                "MOBIKW" in senderUpper -> "MobiKwik"
                "SLICE" in senderUpper -> "Slice"
                "FAMPAY" in senderUpper -> "FamPay"
                "SUPMNY" in senderUpper -> "super.money"
                "NAVI" in senderUpper -> "Navi UPI"
                "JUPITR" in senderUpper -> "Jupiter"
                "BHARAT" in senderUpper -> "BharatPe"
                else -> null
            }
        }
        return null
    }

    private fun detectUpiApp(text: String, senderAddress: String? = null): String {
        return detectSpecificUpiApp(text, senderAddress) ?: "UPI"
    }

    fun autoCategorize(merchant: String, rawText: String = ""): TransactionCategory {
        val combined = "$merchant $rawText".lowercase(Locale.ROOT)
        return when {
            combined.containsAny(
                "swiggy", "zomato", "restaurant", "cafe", "coffee", "tea", "chai",
                "mcdonald", "burger", "pizza", "starbucks", "bakery", "sweets",
                "dining", "biryani", "dhaba", "food", "eatclub", "kfc", "domino",
                "subway", "haldiram", "chaayos", "third wave"
            ) -> TransactionCategory.Food

            combined.containsAny(
                "provision", "grocery", "groceries", "supermarket", "blinkit", "zepto",
                "instamart", "bigbasket", "dmart", "reliance smart", "milk", "vegetable",
                "dairy", "store", "fruits", "kirana", "more retail", "spencers", "mandi"
            ) -> TransactionCategory.Groceries

            combined.containsAny(
                "uber", "ola", "rapido", "metro", "auto", "train", "flight", "taxi",
                "bus", "transport", "irctc", "railways", "fastag", "toll", "parking",
                "blusmart", "dmrc"
            ) -> TransactionCategory.Transport

            combined.containsAny(
                "fuel", "petrol", "diesel", "cng", "shell", "hpcl", "bpcl", "ioc",
                "iocl", "gas station", "hindustan petroleum", "bharat petroleum", "indian oil"
            ) -> TransactionCategory.Fuel

            combined.containsAny(
                "electricity", "water", "broadband", "wifi", "airtel", "jio", "vi",
                "recharge", "bill", "rent", "dth", "tata play", "bescom", "utility",
                "gas bill", "mseb", "tneb", "act fibernet"
            ) -> TransactionCategory.Bills

            combined.containsAny(
                "pharmacy", "medical", "hospital", "clinic", "doctor", "apollo",
                "medplus", "netmeds", "1mg", "medicine", "health", "pharmeasy",
                "practo", "diagnostic", "chemist", "dental"
            ) -> TransactionCategory.Medical

            combined.containsAny(
                "bookmyshow", "pvr", "inox", "cinema", "movie", "game", "netflix",
                "prime", "hotstar", "spotify", "entertainment", "cinepolis", "sonyliv",
                "youtube"
            ) -> TransactionCategory.Entertainment

            combined.containsAny(
                "amazon", "flipkart", "myntra", "ajio", "meesho", "zara", "h&m",
                "croma", "cloth", "fashion", "mall", "nykaa", "tata neu", "reliance digital",
                "vijay sales"
            ) -> TransactionCategory.Shopping

            combined.containsAny(
                "hotel", "flight", "resort", "trip", "holiday", "travel", "makemytrip",
                "goibibo", "cleartrip", "yatra", "easemytrip", "indigo", "air india"
            ) -> TransactionCategory.Travel

            else -> TransactionCategory.Other
        }
    }

    private fun String.containsAny(vararg keywords: String): Boolean {
        return keywords.any { this.contains(it) }
    }
}
