package com.example

import com.example.service.SmsSyncHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsSyncHelperTest {

    @Test
    fun `android 7 to 12 returns standard sms setup without restricted settings`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("Google", "Pixel", 29)
        assertFalse(guide.isRestrictedSettingsApplicable)
        assertEquals(3, guide.steps.size)
        assertTrue(guide.deviceLabel.contains("API 29"))
    }

    @Test
    fun `iqoo and vivo android 13 plus returns funtouch os guide`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("vivo", "iQOO", 35)
        assertTrue(guide.isRestrictedSettingsApplicable)
        assertTrue(guide.deviceLabel.contains("iQOO / Vivo"))
        assertTrue(guide.deviceLabel.contains("Android 15"))
        assertTrue(guide.steps.any { it.contains("Allow restricted settings") })
    }

    @Test
    fun `samsung one ui guide mentions auto blocker and restricted settings`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("samsung", "samsung", 34)
        assertTrue(guide.isRestrictedSettingsApplicable)
        assertTrue(guide.deviceLabel.contains("Samsung One UI"))
        assertTrue(guide.steps.any { it.contains("Auto Blocker") })
    }

    @Test
    fun `xiaomi redmi poco guide covers hyperos and miui`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("Xiaomi", "POCO", 35)
        assertTrue(guide.isRestrictedSettingsApplicable)
        assertTrue(guide.deviceLabel.contains("Xiaomi / Redmi / POCO"))
        assertTrue(guide.steps.any { it.contains("Battery saver") })
    }

    @Test
    fun `oneplus oppo realme guide covers oxygenos and coloros`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("OnePlus", "OnePlus", 33)
        assertTrue(guide.isRestrictedSettingsApplicable)
        assertTrue(guide.deviceLabel.contains("OnePlus / Oppo / Realme"))
    }

    @Test
    fun `other android brands fallback cleanly to all android guide`() {
        val guide = SmsSyncHelper.getDevicePermissionGuide("motorola", "motorola", 36)
        assertTrue(guide.isRestrictedSettingsApplicable)
        assertTrue(guide.deviceLabel.contains("All Android"))
        assertTrue(guide.deviceLabel.contains("Android 16"))
    }
}
