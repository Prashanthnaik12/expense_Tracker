package com.example

import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.service.UpiParserService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    }
}
