package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.service.SmsSyncHelper
import com.example.ui.theme.Amber300
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.Teal400

@Composable
fun SmsTrackingPermissionCard(
    isSyncing: Boolean,
    onSyncSms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(SmsSyncHelper.hasSmsPermission(context)) }
    var hasNotifListener by remember { mutableStateOf(SmsSyncHelper.hasNotificationListenerPermission(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(SmsSyncHelper.isIgnoringBatteryOptimizations(context)) }
    var showDisclosureDialog by rememberSaveable { mutableStateOf(false) }
    var showRestrictedDialog by rememberSaveable { mutableStateOf(false) }
    var canRetryPrompt by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasPermission = SmsSyncHelper.hasSmsPermission(context)
        hasNotifListener = SmsSyncHelper.hasNotificationListenerPermission(context)
        isBatteryUnrestricted = SmsSyncHelper.isIgnoringBatteryOptimizations(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = SmsSyncHelper.hasSmsPermission(context)
                hasNotifListener = SmsSyncHelper.hasNotificationListenerPermission(context)
                isBatteryUnrestricted = SmsSyncHelper.isIgnoringBatteryOptimizations(context)
                if (hasPermission) {
                    showRestrictedDialog = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val smsGranted = SmsSyncHelper.hasSmsPermission(context)
        hasPermission = smsGranted
        if (smsGranted) {
            showRestrictedDialog = false
            onSyncSms()
        } else {
            canRetryPrompt = SmsSyncHelper.shouldShowSmsRationale(context)
            showRestrictedDialog = true
        }
    }

    val isAutoActive = hasPermission || hasNotifListener

    Glass3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sms_tracking_permission_card"),
        shape = ChamferedTechShape(14.dp),
        elevation = 12.dp,
        accentGlow = if (isAutoActive) Emerald500 else Teal400,
        glowIntensity = if (isAutoActive) 0.18f else 0.20f,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background((if (isAutoActive) Emerald500 else Teal400).copy(alpha = 0.18f))
                            .border(0.8.dp, (if (isAutoActive) Emerald400 else Teal400).copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isAutoActive) Icons.Default.CheckCircle else Icons.Default.MarkEmailRead,
                            contentDescription = null,
                            tint = if (isAutoActive) Emerald300 else Teal400,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = when {
                            hasPermission && hasNotifListener -> "Full Auto-Tracking Active"
                            hasPermission -> "SMS Auto-Tracking Active"
                            hasNotifListener -> "Notification Capture Active"
                            else -> "Automatic UPI Capture"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MintTextPrimary
                    )
                }

                GlassBevelBadge(color = if (isAutoActive) AuroraGold else Teal400) {
                    Text(
                        text = if (isAutoActive) "AUTO ⚡" else "SETUP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isAutoActive) Amber300 else Teal400,
                        fontSize = 10.sp
                    )
                }
            }

            Text(
                text = when {
                    hasPermission && hasNotifListener ->
                        "Both Bank SMS and UPI app notifications (GPay, PhonePe, Paytm) are automatically logged in real time."
                    hasPermission ->
                        "Bank SMS are captured live. Enable Notification Capture below to tag the exact UPI app (GPay, PhonePe, Paytm, CRED) when bank SMS omits it."
                    hasNotifListener ->
                        "UPI payment notifications are automatically captured in real time with zero copy-paste."
                    else ->
                        "Enable automatic capture via Bank SMS or UPI App Notifications so every payment is saved automatically in the background."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MintTextSecondary,
                lineHeight = 18.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Emerald300.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "100% On-Device: Financial SMS messages stay private on your phone.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            if (!hasPermission) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tactile3DButton(
                        onClick = {
                            if (SmsSyncHelper.hasAcceptedSmsDisclosure(context)) {
                                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
                            } else {
                                showDisclosureDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_sms_permission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enable Automatic SMS Capture", fontWeight = FontWeight.Bold)
                    }

                    if (!hasNotifListener) {
                        Tactile3DOutlinedButton(
                            onClick = { SmsSyncHelper.openNotificationListenerSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enable_notification_listener_button"),
                            accentColor = Teal400
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enable UPI Notification Auto-Capture", fontSize = 12.sp)
                        }
                    }

                    Tactile3DOutlinedButton(
                        onClick = { SmsSyncHelper.openAppSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_info_card_button"),
                        accentColor = MintTextSecondary
                    ) {
                        Text("Open App Info (Allow Restricted Settings)", fontSize = 12.sp)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Tactile3DOutlinedButton(
                            onClick = onSyncSms,
                            enabled = !isSyncing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_sms_button"),
                            accentColor = Emerald300
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Emerald300
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scanning...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan & Sync SMS", fontWeight = FontWeight.Bold)
                            }
                        }

                        Tactile3DOutlinedButton(
                            onClick = { SmsSyncHelper.openAppSettings(context) },
                            modifier = Modifier
                                .width(104.dp)
                                .testTag("open_settings_shortcut_button"),
                            accentColor = MintTextSecondary
                        ) {
                            Text("Settings", fontSize = 12.sp)
                        }
                    }

                    if (!hasNotifListener) {
                        Tactile3DOutlinedButton(
                            onClick = { SmsSyncHelper.openNotificationListenerSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enable_notification_listener_button"),
                            accentColor = Teal400
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Also Enable GPay / PhonePe Notification Capture", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (isAutoActive && !isBatteryUnrestricted) {
                Tactile3DOutlinedButton(
                    onClick = { SmsSyncHelper.openBatteryOptimizationSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("battery_unrestricted_button"),
                    accentColor = Emerald300
                ) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.battery_unrestricted_button_label),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showDisclosureDialog) {
        SmsAutoTrackingDisclosureDialog(
            onContinueAndAllow = {
                SmsSyncHelper.setSmsDisclosureChoice(context, accepted = true)
                showDisclosureDialog = false
                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
            },
            onSkipManual = {
                SmsSyncHelper.setSmsDisclosureChoice(context, accepted = false)
                showDisclosureDialog = false
            }
        )
    }

    if (showRestrictedDialog) {
        SmsRestrictedSettingsDialog(
            canRetryPrompt = canRetryPrompt,
            onOpenAppSettings = {
                showRestrictedDialog = false
                SmsSyncHelper.openAppSettings(context)
            },
            onRetryPermission = {
                showRestrictedDialog = false
                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
            },
            onOpenNotificationAccess = {
                showRestrictedDialog = false
                SmsSyncHelper.openNotificationListenerSettings(context)
            },
            onDismiss = {
                showRestrictedDialog = false
            }
        )
    }
}
