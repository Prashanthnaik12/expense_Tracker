package com.example

import com.example.data.local.TransactionEntity
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.service.ParsedUpiData
import com.example.service.UpiDeduplicationHelper
import com.example.service.UpiParserService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiParserServiceTest {

    @Test
    fun testParseHdfcZomatoSms() {
        val sms = "Sent Rs.150.00 from HDFC Bank AC **4321 to ZOMATO on 21-09-26 via UPI Ref 626598765432"
        val parsed = UpiParserService.parseUpiMessage(sms)

        assertNotNull(parsed)
        assertEquals(150.0, parsed!!.amount, 0.01)
        assertEquals("ZOMATO", parsed.merchantName)
        assertEquals(TransactionCategory.Food, parsed.category)
        assertEquals("626598765432", parsed.upiRef)
        assertEquals(PaymentMethod.UPI, parsed.paymentMethod)
    }

    @Test
    fun testParseSbiSwiggySms() {
        val sms = "Dear SBI User, your A/c 1234 debited by Rs 450.00 on 21-Sep-26 by UPI ref no 626512345678 to Swiggy. Bal Rs 12,450.00"
        val parsed = UpiParserService.parseUpiMessage(sms)

        assertNotNull(parsed)
        assertEquals(450.0, parsed!!.amount, 0.01)
        assertEquals("Swiggy", parsed.merchantName)
        assertEquals(TransactionCategory.Food, parsed.category)
        assertEquals("626512345678", parsed.upiRef)
    }

    @Test
    fun testParseShellPetrolGooglePay() {
        val sms = "Paid Rs. 500 to Shell Petrol via Google Pay ref 9876543210"
        val parsed = UpiParserService.parseUpiMessage(sms)

        assertNotNull(parsed)
        assertEquals(500.0, parsed!!.amount, 0.01)
        assertEquals(TransactionCategory.Fuel, parsed.category)
        assertEquals("Google Pay", parsed.upiApp)
    }

    @Test
    fun testParsePhonePeChai() {
        val sms = "Paid Rs. 30 to Chai Point via PhonePe UPI ID chaipoint@ybl"
        val parsed = UpiParserService.parseUpiMessage(sms)

        assertNotNull(parsed)
        assertEquals(30.0, parsed!!.amount, 0.01)
        assertEquals(TransactionCategory.Food, parsed.category)
        assertEquals("PhonePe", parsed.upiApp)
    }

    @Test
    fun testParseGroceryProvisionStore() {
        val sms = "Paid Rs 320 to Provision Store via Paytm UPI"
        val parsed = UpiParserService.parseUpiMessage(sms)

        assertNotNull(parsed)
        assertEquals(320.0, parsed!!.amount, 0.01)
        assertEquals(TransactionCategory.Groceries, parsed.category)
        assertEquals("Paytm UPI", parsed.upiApp)
        assertEquals(TransactionType.DEBIT, parsed.type)
    }

    @Test
    fun testAllDebitKeywordsClassifiedAsDebit() {
        val samples = listOf(
            "Your A/c XX1234 debited by Rs.200 to Kirana Store. Bal Rs 9,800",
            "Sent Rs.150 from HDFC to Rahul via UPI Ref 1234567890",
            "Paid Rs 85 to Tea Stall via PhonePe",
            "INR 1,250.00 transferred to Landlord via UPI Ref 1111222233",
            "You spent Rs.640 at Blinkit via GPay",
            "Rs 2,000 withdrawn at ATM XX4321. Avl Bal Rs 15,000"
        )
        samples.forEach { sms ->
            val parsed = UpiParserService.parseUpiMessage(sms)
            assertNotNull("Expected parse success for: $sms", parsed)
            assertEquals("Expected DEBIT for: $sms", TransactionType.DEBIT, parsed!!.type)
        }
    }

    @Test
    fun testAllCreditKeywordsClassifiedAsCredit() {
        val samples = listOf(
            "A/c XX1234 credited with Rs 1,500.00 from Rahul Sharma via UPI Ref 5566778899. Bal Rs 14,200",
            "You received Rs.500 from Priya via Google Pay",
            "Rs.300 added to Paytm Wallet from Bank",
            "Refund of Rs.499.00 from Amazon India credited to A/c XX1234",
            "Cashback of Rs.25 received via PhonePe UPI",
            "INR 45,000.00 deposited by Acme Corp toward Salary"
        )
        samples.forEach { sms ->
            val parsed = UpiParserService.parseUpiMessage(sms)
            assertNotNull("Expected parse success for: $sms", parsed)
            assertEquals("Expected CREDIT for: $sms", TransactionType.CREDIT, parsed!!.type)
            assertEquals(TransactionCategory.Other, parsed.category)
        }
    }

    @Test
    fun testMixedDebitWithPromoCashbackStaysDebit() {
        val sms = "A/c XX1234 debited by Rs.250 paid to Zomato. Earn cashback offer up to Rs.50!"
        val parsed = UpiParserService.parseUpiMessage(sms)
        assertNotNull(parsed)
        assertEquals(TransactionType.DEBIT, parsed!!.type)
        assertEquals(250.0, parsed.amount, 0.01)
    }

    @Test
    fun testRefundOfPaidOrderIsCredit() {
        val sms = "Refund of Rs 450.00 for order paid at Amazon credited to your A/c XX9999. Avl Bal Rs 10,450"
        val parsed = UpiParserService.parseUpiMessage(sms)
        assertNotNull(parsed)
        assertEquals(TransactionType.CREDIT, parsed!!.type)
        assertEquals(450.0, parsed.amount, 0.01)
        assertEquals("Refund", UpiParserService.inferCreditSubtype(parsed.merchantName, sms))
    }

    @Test
    fun testBalanceIsNotMistakenForTransactionAmount() {
        val sms = "Credited Rs 750.00 from Ankit via GPay. Bal Rs 22,450.00"
        val parsed = UpiParserService.parseUpiMessage(sms)
        assertNotNull(parsed)
        assertEquals(TransactionType.CREDIT, parsed!!.type)
        assertEquals(750.0, parsed.amount, 0.01)
    }

    @Test
    fun testOtpAndPromoReturnNull() {
        assertNull(UpiParserService.parseUpiMessage("Your OTP for Rs.500 txn is 482910. Do not share with anyone."))
        assertNull(UpiParserService.parseUpiMessage("Your one time password for UPI login is 619204. Valid for 5 mins."))
        assertNull(UpiParserService.parseUpiMessage("Verification code 884210 for your bank account Rs.1000"))
        assertNull(UpiParserService.parseUpiMessage("Your security code for card ending 4321 is 991234"))
        assertNull(UpiParserService.parseUpiMessage("Pre-approved loan of Rs.5,00,000! Apply now for low interest rate."))
    }

    @Test
    fun testPersonalChatsMentioningUpiAreIgnoredAndRawTextIsCleared() {
        val personalChats = listOf(
            "Hey bro, share your UPI id?",
            "Can you send me Rs 200 on UPI later?",
            "Dinner tonight? I will bring Rs 500 cash or UPI",
            "Please check your UPI app settings"
        )
        personalChats.forEach { msg ->
            assertNull("Expected personal chat to be ignored: $msg", UpiParserService.parseUpiMessage(msg))
        }

        val parsed = UpiParserService.parseUpiMessage(
            "Refund of Rs.350.00 from Swiggy credited to A/c XX1234 via UPI Ref 1122334455"
        )
        assertNotNull(parsed)
        assertEquals("", parsed!!.rawText)
        assertEquals("Refund", parsed.creditSubtype)
        assertEquals(TransactionType.CREDIT, parsed.type)
    }

    @Test
    fun testGenericMerchantPlaceholdersAreRejected() {
        val badNames = listOf(
            "your bank account",
            "your bank accoun...",
            "your bank acc…",
            "bank account",
            "linked account",
            "UPI Payment",
            "UPI Merchant",
            "Unknown Merchant",
            "Unknown Sender",
            "A/c XX1234",
            "XX4321",
            "PhonePe",
            "Google Pay",
            "P2M"
        )
        badNames.forEach { bad ->
            assertTrue("Expected generic rejection for: $bad", UpiParserService.isGenericMerchantName(bad))
        }
        assertFalse(UpiParserService.isGenericMerchantName("Chai Corner"))
        assertFalse(UpiParserService.isGenericMerchantName("Kirana Store"))
        assertFalse(UpiParserService.isGenericMerchantName("Zomato"))
    }

    @Test
    fun testExtractsRealMerchantFromInfoVpaPaidToAndSkipsBankAccount() {
        val infoSlash = "Rs.150.00 debited from your bank account XX1234. Info: UPI/P2M/626512345678/Zomato Online/HDFC"
        assertEquals("Zomato Online", UpiParserService.parseUpiMessage(infoSlash)?.merchantName)

        val infoPlain = "ICICI Acct XX456 debited Rs.420.00 on 21-Dec-26; Info: Sharma Kirana Store. Ref 123456789012"
        assertEquals("Sharma Kirana Store", UpiParserService.parseUpiMessage(infoPlain)?.merchantName)

        val vpaWithDisplay = "Paid Rs.200 to VPA swiggy@ybl (Swiggy Food) Ref 1234567890"
        assertEquals("Swiggy Food", UpiParserService.parseUpiMessage(vpaWithDisplay)?.merchantName)

        val vpaHandleOnly = "Rs.99 debited from your bank account. Paid to your bank accoun... VPA: chaicorner@ybl"
        assertEquals("chaicorner", UpiParserService.parseUpiMessage(vpaHandleOnly)?.merchantName)

        val noMerchant = "Rs.180.00 debited from your bank account XX1234 via UPI Ref 626512345678"
        val parsedUnknown = UpiParserService.parseUpiMessage(noMerchant)
        assertNotNull(parsedUnknown)
        assertFalse(parsedUnknown!!.merchantName.equals("your bank account", ignoreCase = true))
        assertFalse(parsedUnknown.merchantName.equals("UPI Payment", ignoreCase = true))
        assertTrue(UpiParserService.isGenericMerchantName(parsedUnknown.merchantName))
    }

    @Test
    fun testNotificationTitleMerchantExtraction() {
        assertEquals("Swiggy", UpiParserService.extractNotificationTitleMerchant("Swiggy"))
        assertEquals("Chai Corner", UpiParserService.extractNotificationTitleMerchant("Chai Corner"))
        assertNull(UpiParserService.extractNotificationTitleMerchant("PhonePe"))
        assertNull(UpiParserService.extractNotificationTitleMerchant("Paid ₹250 to Zomato"))
        assertNull(UpiParserService.extractNotificationTitleMerchant("your bank accoun..."))
        assertNull(UpiParserService.extractNotificationTitleMerchant("Payment successful"))
    }

    @Test
    fun testDeduplicationOverwritesPlaceholderAndPreservesRealMerchant() {
        val ts = 1_766_300_000_000L
        val genericSmsEntity = TransactionEntity(
            id = "tx-1",
            amount = 250.0,
            currency = "INR",
            timestamp = ts,
            merchantName = "your bank accoun...",
            category = TransactionCategory.Other.name,
            paymentMethod = PaymentMethod.UPI.name,
            notes = "Auto-synced from SMS (UPI) • Ref: 626512345678",
            isRecurring = false,
            createdAt = ts,
            transactionType = TransactionType.DEBIT.name
        )
        val notifParsed = ParsedUpiData(
            amount = 250.0,
            merchantName = "Zomato",
            category = TransactionCategory.Food,
            paymentMethod = PaymentMethod.UPI,
            upiApp = "Google Pay",
            upiRef = null,
            rawText = "Zomato You paid ₹250",
            type = TransactionType.DEBIT
        )

        val matched = UpiDeduplicationHelper.findMatchingEntity(listOf(genericSmsEntity), notifParsed, ts + 15_000L)
        assertNotNull(matched)

        val enriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(matched!!, notifParsed, "Google Pay")
        assertNotNull(enriched)
        assertEquals("Zomato", enriched!!.merchantName)
        assertEquals(TransactionCategory.Food.name, enriched.category)
        assertTrue(enriched.notes!!.contains("(Google Pay)"))
        assertTrue(enriched.notes!!.contains("Ref: 626512345678"))

        // Reverse direction: generic SMS must NEVER overwrite real merchant "Zomato"
        val genericSmsParsed = ParsedUpiData(
            amount = 250.0,
            merchantName = "UPI Payment",
            category = TransactionCategory.Other,
            paymentMethod = PaymentMethod.UPI,
            upiApp = "UPI",
            upiRef = "999988887777",
            rawText = "Debited Rs 250 from your bank account",
            type = TransactionType.DEBIT
        )
        val reverseEnriched = UpiDeduplicationHelper.buildEnrichedEntityOrNull(enriched, genericSmsParsed, "UPI")
        assertNotNull(reverseEnriched)
        assertEquals("Zomato", reverseEnriched!!.merchantName)
        assertTrue(reverseEnriched.notes!!.contains("Ref: 999988887777"))
    }

    @Test
    fun testThreeMinuteWindowAndUtrMatching() {
        val ts = 1_766_400_000_000L
        assertTrue(
            UpiDeduplicationHelper.isSameTransaction(
                existingType = TransactionType.DEBIT.name,
                existingTimestamp = ts,
                existingAmount = 100.0,
                existingNotes = "Auto-synced from SMS (UPI)",
                candidateType = TransactionType.DEBIT,
                candidateTimestamp = ts + 170_000L, // 2m50s — inside 3-minute window
                candidateAmount = 100.0,
                candidateRef = null
            )
        )
        assertFalse(
            UpiDeduplicationHelper.isSameTransaction(
                existingType = TransactionType.DEBIT.name,
                existingTimestamp = ts,
                existingAmount = 100.0,
                existingNotes = "Auto-synced from SMS (UPI)",
                candidateType = TransactionType.DEBIT,
                candidateTimestamp = ts + 200_000L, // 3m20s — outside 3-minute window
                candidateAmount = 100.0,
                candidateRef = null
            )
        )
        // Same UTR matches even hours apart
        assertTrue(
            UpiDeduplicationHelper.isSameTransaction(
                existingType = TransactionType.DEBIT.name,
                existingTimestamp = ts,
                existingAmount = 100.0,
                existingNotes = "Auto-synced from SMS (UPI) • Ref: 626512345678",
                candidateType = TransactionType.DEBIT,
                candidateTimestamp = ts + 7_200_000L,
                candidateAmount = 100.0,
                candidateRef = "626512345678"
            )
        )
    }

    @Test
    fun testRetroactiveDeduplicationCollapsesThreeHundredIntoOneHundred() {
        val ts = 1_766_400_000_000L
        val sms = TransactionEntity(
            id = "dup-1",
            amount = 100.0,
            currency = "INR",
            timestamp = ts,
            merchantName = "your bank account",
            category = TransactionCategory.Other.name,
            paymentMethod = PaymentMethod.UPI.name,
            notes = "Auto-synced from SMS (UPI) • Ref: 626599887766",
            isRecurring = false,
            createdAt = ts,
            transactionType = TransactionType.DEBIT.name
        )
        val phonePe = TransactionEntity(
            id = "dup-2",
            amount = 100.0,
            currency = "INR",
            timestamp = ts + 8_000L,
            merchantName = "Chai Corner",
            category = TransactionCategory.Food.name,
            paymentMethod = PaymentMethod.UPI.name,
            notes = "Auto-captured (PhonePe)",
            isRecurring = false,
            createdAt = ts + 8_000L,
            transactionType = TransactionType.DEBIT.name
        )
        val cred = TransactionEntity(
            id = "dup-3",
            amount = 100.0,
            currency = "INR",
            timestamp = ts + 140_000L,
            merchantName = "Unknown Merchant",
            category = TransactionCategory.Other.name,
            paymentMethod = PaymentMethod.UPI.name,
            notes = "Auto-captured (CRED UPI)",
            isRecurring = false,
            createdAt = ts + 140_000L,
            transactionType = TransactionType.DEBIT.name
        )

        val deduped = UpiDeduplicationHelper.deduplicateTransactions(listOf(sms.toDomain(), phonePe.toDomain(), cred.toDomain()))
        assertEquals(1, deduped.size)
        assertEquals(100.0, deduped.first().amount, 0.001)
        assertEquals("Chai Corner", deduped.first().merchantName)
        assertEquals(TransactionCategory.Food, deduped.first().category)
        assertTrue(deduped.first().notes!!.contains("PhonePe"))
        assertTrue(deduped.first().notes!!.contains("626599887766"))

        val plan = UpiDeduplicationHelper.computeDbMergePlan(listOf(sms, phonePe, cred))
        assertEquals(2, plan.idsToDelete.size)
        assertEquals(1, plan.entitiesToUpdate.size)
        assertEquals("Chai Corner", plan.entitiesToUpdate.first().merchantName)

        // Two deliberate manual entries with no auto-tracked markers must NOT be collapsed
        val manual1 = sms.copy(id = "m-1", merchantName = "Tea Stall", notes = "Morning chai")
        val manual2 = sms.copy(id = "m-2", timestamp = ts + 10_000L, merchantName = "Tea Stall", notes = "Second cup")
        val manualResult = UpiDeduplicationHelper.deduplicateTransactions(listOf(manual1.toDomain(), manual2.toDomain()))
        assertEquals(2, manualResult.size)
    }

    @Test
    fun testDetectsAllUpiAppsFromHandlesSenderAndAvoidsCreditedFalsePositive() {
        assertEquals("Paytm UPI", UpiParserService.parseUpiMessage("Rs.150 debited to tea@pthdfc Ref 112233445566")?.upiApp)
        assertEquals("Google Pay", UpiParserService.parseUpiMessage("Rs.200 debited to chai@okbizaxis Ref 112233445566")?.upiApp)
        assertEquals("PhonePe", UpiParserService.parseUpiMessage("Rs.90 debited to shop@ibl Ref 112233445566")?.upiApp)
        assertEquals("WhatsApp Pay", UpiParserService.parseUpiMessage("Rs.300 debited to ramesh@waaxis Ref 112233445566")?.upiApp)
        assertEquals("MobiKwik", UpiParserService.parseUpiMessage("Rs.80 debited to store@ikwik Ref 112233445566")?.upiApp)
        assertEquals("Slice", UpiParserService.parseUpiMessage("Rs.120 debited to cafe@sliceaxis Ref 112233445566")?.upiApp)
        assertEquals("super.money", UpiParserService.parseUpiMessage("Rs.60 debited to stall@superyes Ref 112233445566")?.upiApp)
        assertEquals("Amazon Pay", UpiParserService.parseUpiMessage("Rs.450 debited to mart@yapl Ref 112233445566")?.upiApp)

        // Sender ID fallback when SMS body omits the UPI app name
        assertEquals("PhonePe", UpiParserService.parseUpiMessage("Rs.100 debited from A/c XX1234 to Chai Corner", "AD-PHONPE")?.upiApp)
        assertEquals("Google Pay", UpiParserService.parseUpiMessage("Rs.100 debited from A/c XX1234 to Chai Corner", "VM-GPAYIN")?.upiApp)
        assertEquals("Paytm UPI", UpiParserService.parseUpiMessage("Rs.100 debited from A/c XX1234 to Chai Corner", "JD-PAYTMB")?.upiApp)

        // Word-boundary safety: "credited" must NEVER false-match "CRED"
        assertEquals("UPI", UpiParserService.parseUpiMessage("Rs.500 credited to your A/c XX1234 by Rahul")?.upiApp)
        assertNull(UpiParserService.detectSpecificUpiApp("Credited to account via bank transfer"))
        assertEquals("CRED UPI", UpiParserService.detectSpecificUpiApp("Paid via CRED Ref 998877665544"))
    }

    @Test
    fun testDetectsSlashNarrationPspTokensAndDelayedEnrichment() {
        // Indian bank SMS narrations with '@' stripped
        assertEquals("PhonePe", UpiParserService.parseUpiMessage("Rs.100.00 debited from A/c XX1234 Info: UPI/DR/635612345678/REDDY/YESB/reddy/YBL")?.upiApp)
        assertEquals("PhonePe", UpiParserService.parseUpiMessage("Rs.200.00 debited Info: UPI/P2M/635612345678/SHOP/AXL")?.upiApp)
        assertEquals("Google Pay", UpiParserService.parseUpiMessage("Rs.150.00 debited Info: UPI-REDDY-OKHDFCBANK-635612345678")?.upiApp)
        assertEquals("Paytm UPI", UpiParserService.parseUpiMessage("Rs.250.00 debited Info: UPI/DR/123456/MART/PYTM")?.upiApp)
        assertEquals("BHIM UPI", UpiParserService.parseUpiMessage("Rs.50.00 debited to ramesh@upi Ref 112233445566")?.upiApp)
        assertEquals("PayZapp", UpiParserService.parseUpiMessage("Rs.300.00 paid via PayZapp to Zomato")?.upiApp)
        assertEquals("Samsung Pay", UpiParserService.parseUpiMessage("Rs.180.00 paid to cafe@pingpay")?.upiApp)
        assertEquals("BharatPe", UpiParserService.parseUpiMessage("Payment successful Rs.75.00 to Store via BharatPe")?.upiApp)

        // Delayed notification enrichment matches generic "UPI" row within 10 minutes
        val ts = 1_766_300_000_000L
        val genericSms = TransactionEntity(
            id = "sms-100",
            amount = 100.0,
            currency = "INR",
            timestamp = ts,
            merchantName = "REDDY",
            category = TransactionCategory.Other.name,
            paymentMethod = PaymentMethod.UPI.name,
            notes = "Auto-synced from SMS (UPI) • Ref: 635612345678",
            isRecurring = false,
            createdAt = ts,
            transactionType = TransactionType.DEBIT.name
        )
        val alreadyTagged = genericSms.copy(
            id = "sms-100-tagged",
            timestamp = ts + 10_000L,
            notes = "Auto-synced from SMS (Google Pay) • Ref: 635612345699"
        )

        val match = UpiDeduplicationHelper.findGenericAppEntityToEnrich(
            existingList = listOf(alreadyTagged, genericSms),
            amount = 100.0,
            type = TransactionType.DEBIT,
            timestamp = ts + 420_000L // 7 minutes later
        )
        assertNotNull(match)
        assertEquals("sms-100", match!!.id)

        // Punctuation-delimited PSP tokens & explicit bank UPI apps
        assertEquals("PhonePe", UpiParserService.parseUpiMessage("Rs.100.00 debited UPI/DR/123456/REDDY/YBL.")?.upiApp)
        assertEquals("Google Pay", UpiParserService.parseUpiMessage("Rs.120.00 debited to vpa:shop(okaxis) Ref 12345678")?.upiApp)
        assertEquals("Paytm UPI", UpiParserService.parseUpiMessage("Rs.90.00 debited Info:UPI:REDDY:PYTM, Ref 12345678")?.upiApp)
        assertEquals("iMobile Pay", UpiParserService.parseUpiMessage("Rs.250.00 paid via iMobile Pay to Store")?.upiApp)
        assertEquals("YONO SBI", UpiParserService.parseUpiMessage("Rs.400.00 sent via YONO SBI to Merchant")?.upiApp)
    }
}
