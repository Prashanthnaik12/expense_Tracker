package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.service.DevicePermissionGuide
import com.example.service.SmsSyncHelper
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianGlassModal
import com.example.ui.theme.Teal400

@Composable
fun SmsRestrictedSettingsDialog(
    canRetryPrompt: Boolean,
    onOpenAppSettings: () -> Unit,
    onRetryPermission: () -> Unit,
    onDismiss: () -> Unit,
    onOpenNotificationAccess: (() -> Unit)? = null,
    guide: DevicePermissionGuide = remember { SmsSyncHelper.getDevicePermissionGuide() }
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianGlassModal,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 16.dp,
        modifier = Modifier
            .border(1.dp, BevelBorderMint, RoundedCornerShape(26.dp))
            .testTag("sms_restricted_settings_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = guide.title,
                tint = Emerald300,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassBevelBadge(color = Emerald400) {
                    Text(
                        text = guide.deviceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald300
                    )
                }
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MintTextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = guide.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintTextSecondary,
                    lineHeight = 20.sp
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x1E080F24))
                        .border(1.dp, Color(0x77FFFFFF), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        guide.steps.forEachIndexed { index, stepText ->
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (index == 1 && guide.isRestrictedSettingsApplicable) {
                                    Emerald300
                                } else {
                                    MintTextPrimary
                                }
                            )
                        }
                    }
                }

                if (onOpenNotificationAccess != null) {
                    Tactile3DOutlinedButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_open_notification_access_button"),
                        accentColor = Teal400
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.sms_restricted_use_notification_capture),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Tactile3DButton(
                onClick = onOpenAppSettings,
                modifier = Modifier.testTag("open_app_info_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.sms_restricted_open_app_info),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canRetryPrompt) {
                    TextButton(
                        onClick = onRetryPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("retry_sms_permission_button")
                    ) {
                        Text(stringResource(R.string.sms_restricted_try_again), color = Emerald300)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dismiss_sms_permission_dialog_button")
                ) {
                    Text(stringResource(R.string.sms_restricted_not_now), color = MintTextSecondary)
                }
            }
        }
    )
}
