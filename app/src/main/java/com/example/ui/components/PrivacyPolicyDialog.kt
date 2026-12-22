package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.service.SmsSyncHelper
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianGlassModal

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
    onExportData: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .drawWithCache {
                    val r = 28.dp.toPx()
                    val lipOffset = 3.5.dp.toPx()
                    val lipBrush = Brush.verticalGradient(
                        listOf(Color(0x3667E8F9), Color(0x44A78BFA))
                    )
                    val lipStroke = Stroke(width = 1.2.dp.toPx())
                    onDrawBehind {
                        drawRoundRect(
                            color = Color(0x38040816),
                            topLeft = Offset(2.dp.toPx(), lipOffset),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                        drawRoundRect(
                            brush = lipBrush,
                            topLeft = Offset(2.dp.toPx(), lipOffset),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(r, r),
                            style = lipStroke
                        )
                    }
                }
                .border(
                    border = BorderStroke(
                        width = 1.35.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.92f),
                                AuroraCyan.copy(alpha = 0.82f),
                                AuroraViolet.copy(alpha = 0.72f),
                                AuroraCoral.copy(alpha = 0.58f)
                            )
                        )
                    ),
                    shape = cardShape
                )
                .testTag("privacy_policy_dialog"),
            shape = cardShape,
            color = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xD80A1228),
                                Color(0xE0050A18)
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Emerald900.copy(alpha = 0.8f))
                                .border(1.dp, AuroraCyan.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Policy,
                                contentDescription = stringResource(R.string.privacy_policy_title),
                                tint = Emerald300,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.privacy_policy_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.privacy_policy_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Emerald300
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("privacy_policy_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.privacy_policy_close_button),
                            tint = MintTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Policy Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PolicySectionCard(
                        icon = Icons.Default.Sms,
                        accent = AuroraCyan,
                        title = stringResource(R.string.privacy_policy_section_sms_title),
                        body = stringResource(R.string.privacy_policy_section_sms_body)
                    )

                    PolicySectionCard(
                        icon = Icons.Default.FilterAlt,
                        accent = AuroraGold,
                        title = stringResource(R.string.privacy_policy_section_filter_title),
                        body = stringResource(R.string.privacy_policy_section_filter_body)
                    )

                    PolicySectionCard(
                        icon = Icons.Default.Lock,
                        accent = Emerald400,
                        title = stringResource(R.string.privacy_policy_section_storage_title),
                        body = stringResource(R.string.privacy_policy_section_storage_body)
                    )

                    PolicySectionCard(
                        icon = Icons.Default.Security,
                        accent = AuroraViolet,
                        title = stringResource(R.string.privacy_policy_section_permissions_title),
                        body = stringResource(R.string.privacy_policy_section_permissions_body)
                    )

                    PolicySectionCard(
                        icon = Icons.Default.VerifiedUser,
                        accent = AuroraCoral,
                        title = stringResource(R.string.privacy_policy_section_control_title),
                        body = stringResource(R.string.privacy_policy_section_control_body)
                    )

                    PolicySectionCard(
                        icon = Icons.Default.Email,
                        accent = AuroraCyan,
                        title = stringResource(R.string.privacy_policy_section_help_title),
                        body = stringResource(R.string.privacy_policy_section_help_body)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Data Control Actions
                    Tactile3DOutlinedButton(
                        onClick = { SmsSyncHelper.openPrivacyPolicy(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_open_web_policy_button"),
                        accentColor = Emerald300
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sms_disclosure_read_full_policy),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Tactile3DOutlinedButton(
                        onClick = { SmsSyncHelper.openHelpEmail(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_help_email_button"),
                        accentColor = AuroraCyan
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_help_button),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Tactile3DOutlinedButton(
                        onClick = {
                            onDismiss()
                            onExportData()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_export_data_button"),
                        accentColor = AuroraCyan
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_export_button),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Tactile3DOutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_revoke_permission_button"),
                        accentColor = AuroraGold
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_revoke_button),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Tactile3DOutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("privacy_delete_all_button"),
                        accentColor = MaterialTheme.colorScheme.error
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_delete_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Tactile3DButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("privacy_policy_done_button")
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_close_button),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianGlassModal,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .testTag("privacy_delete_confirm_dialog"),
            title = {
                Text(
                    text = stringResource(R.string.privacy_policy_delete_confirm_title),
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.privacy_policy_delete_confirm_body),
                    color = MintTextSecondary,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                        onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_delete_confirm_yes_button")
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_delete_confirm_button),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_delete_confirm_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_cancel_button),
                        color = MintTextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x1E0A1430))
            .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MintTextPrimary
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MintTextSecondary,
            lineHeight = 19.sp
        )
    }
}
