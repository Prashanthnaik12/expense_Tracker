package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.service.SmsSyncHelper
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
fun SmsAutoTrackingDisclosureDialog(
    onContinueAndAllow: () -> Unit,
    onSkipManual: () -> Unit,
    onOpenPrivacyPolicy: (() -> Unit)? = null
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onSkipManual,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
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
                                AuroraCyan.copy(alpha = 0.85f),
                                AuroraViolet.copy(alpha = 0.72f),
                                AuroraGold.copy(alpha = 0.65f)
                            )
                        )
                    ),
                    shape = cardShape
                )
                .testTag("sms_disclosure_dialog"),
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                listOf(
                                    AuroraCyan.copy(alpha = 0.28f),
                                    AuroraViolet.copy(alpha = 0.16f),
                                    Emerald900.copy(alpha = 0.65f)
                                )
                            )
                        )
                        .border(1.2.dp, AuroraCyan.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = stringResource(R.string.sms_disclosure_title),
                        tint = Emerald300,
                        modifier = Modifier.size(30.dp)
                    )
                }

                GlassBevelBadge(color = Emerald400) {
                    Text(
                        text = stringResource(R.string.sms_disclosure_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald300,
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = stringResource(R.string.sms_disclosure_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MintTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.sms_disclosure_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintTextPrimary,
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp
                )

                // Highlighted Privacy Guarantee panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Emerald900.copy(alpha = 0.65f),
                                    ObsidianDeep.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(1.dp, BevelBorderMint, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AuroraGold,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.sms_disclosure_privacy_guarantee),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald300,
                            lineHeight = 19.sp
                        )
                    }
                }

                // Compact data-minimization reassurance
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AuroraCyan,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.sms_disclosure_data_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary,
                        lineHeight = 18.sp
                    )
                }

                // Clickable external link: Read Full Privacy Policy
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (onOpenPrivacyPolicy != null) {
                                onOpenPrivacyPolicy()
                            } else {
                                SmsSyncHelper.openPrivacyPolicy(context)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("sms_disclosure_privacy_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sms_disclosure_read_full_policy),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AuroraCyan,
                        textDecoration = TextDecoration.Underline,
                        fontSize = 13.sp
                    )
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = stringResource(R.string.sms_disclosure_read_full_policy),
                        tint = AuroraCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Tactile3DButton(
                    onClick = onContinueAndAllow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("sms_disclosure_allow_btn")
                ) {
                    Text(
                        text = stringResource(R.string.sms_disclosure_allow_button),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                Tactile3DOutlinedButton(
                    onClick = onSkipManual,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sms_disclosure_skip_btn"),
                    accentColor = MintTextSecondary
                ) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.sms_disclosure_skip_button),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MintTextPrimary
                    )
                }
            }
        }
    }
}
