package com.example.service

import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import java.util.regex.Pattern

data class ParsedUpiData(
    val amount: Double,
    val merchantName: String,
    val category: TransactionCategory,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val upiApp: String = "UPI",
    val upiRef: String? = null,
    val rawText: String = ""
)

object UpiParserService {

    // Indicators of non-transactional or non-debit SMS
    private val OTP_PATTERNS = listOf(
        Pattern.compile("""\b(?:otp|one[- ]time[- ]password|verification[- ]code|secret[- ]code)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bdo\s+not\s+share\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\bvalid\s+(?:for|till)\s+\d+\s*(?:mins?|minutes?|seconds?)\b""", Pattern.CASE_INSENSITIVE)
    )

    private val PROMOTIONAL_PATTERNS = listOf(
        Pattern.compile("""\b(?:pre[- ]approved|apply\s+now|click\s+here|avail\s+loan|congratulations|hurry|win\s+up\s+to|reward\s+points)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:interest\s+rate|credit\s+limit\s+increase|claim\s+your)\b""", Pattern.CASE_INSENSITIVE)
    )

    private val CREDIT_INDICATORS = listOf(
        Pattern.compile("""\b(?:credited\s+(?:by|with|to)|has\s+been\s+credited|received\s+(?:from|rs|inr)|cashback\s+credited|refund\s+of\s+rs|salary\s+credited|reversal)\b""", Pattern.CASE_INSENSITIVE)
    )

    private val DEBIT_INDICATORS = listOf(
        Pattern.compile("""\b(?:debited\s+(?:by|for|from|with)|spent|sent|paid|transferred\s+to|dr\s+to|payment\s+of|purchase\s+at|withdrawn)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:txn\s+of|transaction\s+of)\s*(?:inr|rs\.?|₹)?\s*[\d,]+(?:\.\d{1,2})?\s*(?:done|successful|completed)\b""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""\b(?:vpa|upi\s+txn|upi/)\b""", Pattern.CASE_INSENSITIVE)
    )

    // Regex patterns for extracting amount
    private val AMOUNT_PATTERNS = listOf(
        // "debited by Rs. 450.00", "debited for INR 150.00", "paid Rs 200"
        Pattern.compile("""(?:debited\s+(?:by|for|with)?|spent|sent|paid|payment\s+of)\s*(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        // "Rs. 450.00 debited", "INR 250 paid"
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)\s*(?:debited|paid|spent|sent|transferred)""", Pattern.CASE_INSENSITIVE),
        // General "Rs. 450.00" or "INR 450"
        Pattern.compile("""(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        // "450 INR"
        Pattern.compile("""([\d,]+(?:\.\d{1,2})?)\s*(?:INR|Rs\.?|₹)""", Pattern.CASE_INSENSITIVE)
    )

    // Patterns for merchant extraction
    private val MERCHANT_PATTERNS = listOf(
        // UPI/MERCHANT/REF/Payment (ICICI, Axis, HDFC format)
        Pattern.compile("""UPI/([^/]+)/""", Pattern.CASE_INSENSITIVE),
        // "to VPA [handle]" e.g. "to VPA swiggy@icici" or "to vpa merchant@okaxis"
        Pattern.compile("""(?:to\s+vpa|vpa)\s+([A-Za-z0-9._-]+@[A-Za-z0-9_-]+)""", Pattern.CASE_INSENSITIVE),
        // "to Swiggy on", "to ZOMATO via", "to Chai Point ref", "to Blinkit."
        Pattern.compile("""(?:to|paid\s+to|transferred\s+to|spent\s+at)\s+([A-Za-z0-9\s&.'_-]+?)(?:\s+(?:on|via|by|ref|using|dated|at|with|through|towards)|\.|\,|\n|$)""", Pattern.CASE_INSENSITIVE),
        // "Paid Rs 40 to Chai Point"
        Pattern.compile("""(?:paid|sent)\s+.*?to\s+([A-Za-z0-9\s&.'_-]+?)(?:\s+(?:via|using|through|on|ref|for)|\.|\,|$)""", Pattern.CASE_INSENSITIVE)
    )

    // Patterns for UPI Reference / UTR
    private val UPI_REF_PATTERNS = listOf(
        Pattern.compile("""(?:UPI\s*(?:ref|reference|txn|transaction|id|no\.?)?[:\s#]*|UTR[:\s#]*)([0-9]{8,18})""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:Txn\s*ID|Ref\s*No\.?)[:\s#]*([0-9A-Za-z]{8,24})""", Pattern.CASE_INSENSITIVE)
    )

    /**
     * Parses a bank or UPI transaction message into structured [ParsedUpiData].
     * Returns null if the SMS is an OTP, promotional spam, credit message, or not a debit.
     */
    fun parseUpiMessage(rawText: String): ParsedUpiData? {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return null

        // 1. Guard against OTP messages
        for (pattern in OTP_PATTERNS) {
            if (pattern.matcher(trimmed).find()) {
                return null
            }
        }

        // 2. Guard against Promotional / Loan spam
        for (pattern in PROMOTIONAL_PATTERNS) {
            if (pattern.matcher(trimmed).find()) {
                return null
            }
        }

        // 3. Guard against Credit / Received messages (unless clearly a debit)
        val hasCredit = CREDIT_INDICATORS.any { it.matcher(trimmed).find() }
        val hasDebit = DEBIT_INDICATORS.any { it.matcher(trimmed).find() }

        if (hasCredit && !hasDebit) {
            return null
        }

        // If neither debit nor credit indicator is found, only allow if explicitly mentions UPI and an amount
        if (!hasDebit && !trimmed.contains("UPI", ignoreCase = true)) {
            return null
        }

        // 4. Extract Amount
        var amount: Double? = null
        for (pattern in AMOUNT_PATTERNS) {
            val matcher = pattern.matcher(trimmed)
            if (matcher.find()) {
                val cleanStr = matcher.group(1)?.replace(",", "")
                val candidate = cleanStr?.toDoubleOrNull()
                if (candidate != null && candidate > 0) {
                    amount = candidate
                    break
                }
            }
        }

        // Fallback for manual user paste like "150 Swiggy"
        if (amount == null) {
            val fallbackMatcher = Pattern.compile("""^(\d+(?:\.\d{1,2})?)\b""").matcher(trimmed)
            if (fallbackMatcher.find()) {
                amount = fallbackMatcher.group(1)?.toDoubleOrNull()
            }
        }

        if (amount == null || amount <= 0.0) return null

        // 5. Extract Merchant Name
        var merchant: String? = null
        for (pattern in MERCHANT_PATTERNS) {
            val matcher = pattern.matcher(trimmed)
            if (matcher.find()) {
                val candidate = matcher.group(1)?.trim()
                if (!candidate.isNullOrBlank() && candidate.length > 1 && !candidate.equals("UPI", ignoreCase = true)) {
                    merchant = candidate
                    break
                }
            }
        }

        // Fallback merchant if none extracted
        val finalMerchant = cleanMerchantName(merchant ?: extractFallbackMerchant(trimmed))

        // 6. Extract UPI App
        val upiApp = detectUpiApp(trimmed)

        // 7. Extract UPI Reference Number (UTR)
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

        // 8. Categorize based on merchant and text
        val category = autoCategorize(finalMerchant, trimmed)

        return ParsedUpiData(
            amount = amount,
            merchantName = finalMerchant,
            category = category,
            paymentMethod = PaymentMethod.UPI,
            upiApp = upiApp,
            upiRef = upiRef,
            rawText = trimmed
        )
    }

    private fun cleanMerchantName(raw: String): String {
        var cleaned = raw
        // Handle VPA handles e.g. "swiggy@icici" or "merchant.123@paytm"
        if (cleaned.contains("@")) {
            val handlePrefix = cleaned.substringBefore("@")
            cleaned = handlePrefix.replace(Regex("""\d+"""), "").replace(".", " ")
        }

        return cleaned
            .replace(Regex("""(?i)\b(pvt|ltd|limited|services|store|india|vpa|inf|info)\b"""), "")
            .replace(Regex("""[0-9/_-]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { "UPI Merchant" }
    }

    private fun extractFallbackMerchant(text: String): String {
        val lower = text.lowercase()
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
            else -> "UPI Payment"
        }
    }

    private fun detectUpiApp(text: String): String {
        val lower = text.lowercase()
        return when {
            "google pay" in lower || "gpay" in lower || "okhdfcbank" in lower || "okaxis" in lower || "oksbi" in lower || "okicici" in lower -> "Google Pay"
            "phonepe" in lower || "@ybl" in lower || "@ibl" in lower || "@axl" in lower -> "PhonePe"
            "paytm" in lower || "@paytm" in lower -> "Paytm UPI"
            "cred" in lower -> "CRED UPI"
            "bhim" in lower -> "BHIM UPI"
            "amazon" in lower || "@apl" in lower -> "Amazon Pay"
            "navi" in lower -> "Navi UPI"
            "jupiter" in lower -> "Jupiter"
            else -> "UPI"
        }
    }

    fun autoCategorize(merchant: String, rawText: String = ""): TransactionCategory {
        val combined = "$merchant $rawText".lowercase()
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

