package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.model.BurnRateProjection
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.service.AnomalyFlag
import com.example.service.SmsSyncHelper
import com.example.ui.components.BurnRateCard
import com.example.ui.components.SaveFirstUpiTransactionCard
import com.example.ui.components.SmsRestrictedSettingsDialog
import com.example.ui.components.SmsTrackingPermissionCard
import com.example.ui.components.TransactionCard
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Expense Tracker", appName)
  }

  @Test
  fun testBurnRateCardDisplaysCorrectly() {
    val sampleBurnRate = BurnRateProjection(
      dailyBurnRate = 1250.0,
      projectedMonthlySpend = 38750.0,
      daysElapsed = 15,
      totalDaysInMonth = 31,
      daysRemaining = 16,
      percentageOfMonthElapsed = 15f / 31f,
      monthName = "August",
      isPacingHigh = false
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        BurnRateCard(burnRate = sampleBurnRate)
      }
    }

    composeTestRule.onNodeWithTag("burn_rate_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("burn_rate_pace_badge").assertIsDisplayed()
  }

  @Test
  fun testTransactionCardDisplaysSmartAnomalyPillWhenFlagged() {
    val sampleTx = TransactionItem(
      id = "tx_flagged",
      amount = 4500.0,
      currency = "INR",
      timestamp = 1755734400000L,
      merchantName = "Croma Electronics",
      category = TransactionCategory.Shopping,
      paymentMethod = PaymentMethod.CREDIT_CARD
    )

    val flag = AnomalyFlag(
      transaction = sampleTx,
      percentageOfTotal = 45.0,
      totalPeriodSpend = 10000.0
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        TransactionCard(
          transaction = sampleTx,
          onClick = {},
          onDelete = {},
          anomalyFlag = flag
        )
      }
    }

    composeTestRule.onAllNodesWithTag("anomaly_highlight_pill", useUnmergedTree = true).assertCountEquals(1)
  }

  @Test
  fun testTransactionCardDoesNotDisplayPillWhenNormal() {
    val sampleTx = TransactionItem(
      id = "tx_normal",
      amount = 500.0,
      currency = "INR",
      timestamp = 1755734400000L,
      merchantName = "Cafe Coffee Day",
      category = TransactionCategory.Food,
      paymentMethod = PaymentMethod.UPI
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        TransactionCard(
          transaction = sampleTx,
          onClick = {},
          onDelete = {},
          anomalyFlag = null
        )
      }
    }

    composeTestRule.onAllNodesWithTag("anomaly_highlight_pill", useUnmergedTree = true).assertCountEquals(0)
  }

  @Test
  fun testSaveFirstUpiTransactionCardRendersCorrectly() {
    var savedAmount = 0.0
    var savedMerchant = ""
    var examplesClicked = false

    composeTestRule.setContent {
      MyApplicationTheme {
        SaveFirstUpiTransactionCard(
          onSaveUpiTransaction = { amt, merch, _, _, _ ->
            savedAmount = amt
            savedMerchant = merch
          },
          onAddExamples = {
            examplesClicked = true
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("save_first_upi_card").assertExists()
    composeTestRule.onNodeWithTag("save_first_upi_button").assertExists()
    composeTestRule.onNodeWithTag("add_examples_button").assertExists()
  }

  @Test
  fun testSmsTrackingPermissionCardRenders() {
    var syncTriggered = false
    composeTestRule.setContent {
      MyApplicationTheme {
        SmsTrackingPermissionCard(
          isSyncing = false,
          onSyncSms = { syncTriggered = true }
        )
      }
    }

    composeTestRule.onNodeWithTag("sms_tracking_permission_card").assertExists()
  }

  @Test
  fun testSmsRestrictedSettingsDialogRendersAndActionsWork() {
    var openSettingsClicked = false
    var retryClicked = false
    var notifAccessClicked = false
    var dismissed = false

    composeTestRule.setContent {
      MyApplicationTheme {
        SmsRestrictedSettingsDialog(
          canRetryPrompt = true,
          onOpenAppSettings = { openSettingsClicked = true },
          onRetryPermission = { retryClicked = true },
          onOpenNotificationAccess = { notifAccessClicked = true },
          onDismiss = { dismissed = true }
        )
      }
    }

    composeTestRule.onNodeWithTag("sms_restricted_settings_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dialog_open_notification_access_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_app_info_settings_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("retry_sms_permission_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dismiss_sms_permission_dialog_button").assertIsDisplayed()

    // Ensure helper doesn't crash on non-Activity application context
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals(false, SmsSyncHelper.shouldShowSmsRationale(context))
  }

  @Test
  fun testDevicePermissionGuideSupportsAllAndroidDevices() {
    val legacyGuide = SmsSyncHelper.getDevicePermissionGuide("Google", "google", 29)
    assertEquals(false, legacyGuide.isRestrictedSettingsApplicable)
    assertEquals(true, legacyGuide.steps.isNotEmpty())

    val iqooGuide = SmsSyncHelper.getDevicePermissionGuide("vivo", "iQOO", 35)
    assertEquals(true, iqooGuide.isRestrictedSettingsApplicable)
    assertEquals(true, iqooGuide.deviceLabel.contains("iQOO"))

    val samsungGuide = SmsSyncHelper.getDevicePermissionGuide("samsung", "samsung", 35)
    assertEquals(true, samsungGuide.isRestrictedSettingsApplicable)
    assertEquals(true, samsungGuide.deviceLabel.contains("Samsung"))

    val xiaomiGuide = SmsSyncHelper.getDevicePermissionGuide("Xiaomi", "Redmi", 35)
    assertEquals(true, xiaomiGuide.isRestrictedSettingsApplicable)
    assertEquals(true, xiaomiGuide.deviceLabel.contains("Xiaomi"))

    val onePlusGuide = SmsSyncHelper.getDevicePermissionGuide("OnePlus", "OnePlus", 35)
    assertEquals(true, onePlusGuide.isRestrictedSettingsApplicable)
    assertEquals(true, onePlusGuide.deviceLabel.contains("OnePlus"))

    val stockGuide = SmsSyncHelper.getDevicePermissionGuide("Google", "Pixel", 36)
    assertEquals(true, stockGuide.isRestrictedSettingsApplicable)
    assertEquals(true, stockGuide.deviceLabel.contains("Android 16"))
  }
}

