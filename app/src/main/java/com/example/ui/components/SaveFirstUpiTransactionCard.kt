package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.TransactionCategory
import com.example.service.SmsSyncHelper
import com.example.service.UpiParserService
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.Teal400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveFirstUpiTransactionCard(
    onSaveUpiTransaction: (amount: Double, merchant: String, category: TransactionCategory, upiApp: String, upiRef: String?) -> Unit,
    onAddExamples: () -> Unit,
    modifier: Modifier = Modifier,
    onSyncSms: (() -> Unit)? = null,
    isSyncingSms: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasSmsPermission by remember { mutableStateOf(SmsSyncHelper.hasSmsPermission(context)) }
    var showDisclosureDialog by rememberSaveable { mutableStateOf(false) }
    var showRestrictedDialog by rememberSaveable { mutableStateOf(false) }
    var canRetryPrompt by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasSmsPermission = SmsSyncHelper.hasSmsPermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSmsPermission = SmsSyncHelper.hasSmsPermission(context)
                if (hasSmsPermission) {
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
        val granted = SmsSyncHelper.hasSmsPermission(context)
        hasSmsPermission = granted
        if (granted) {
            showRestrictedDialog = false
            onSyncSms?.invoke()
        } else {
            canRetryPrompt = SmsSyncHelper.shouldShowSmsRationale(context)
            showRestrictedDialog = true
        }
    }

    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.Other) }
    var selectedUpiApp by remember { mutableStateOf("Google Pay") }
    var upiRefText by remember { mutableStateOf("") }
    var isAmountError by remember { mutableStateOf(false) }

    val upiApps = listOf("Google Pay", "PhonePe", "Paytm", "CRED", "BHIM", "Amazon Pay")
    val quickPresets = listOf(
        Triple("☕ Chai", 20.0, "Chai Point"),
        Triple("🍛 Swiggy", 250.0, "Swiggy"),
        Triple("🛒 Kirana", 420.0, "Provision Store"),
        Triple("⛽ Petrol", 500.0, "Shell Fuel Station"),
        Triple("🚕 Uber", 180.0, "Uber")
    )

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0x36FFFFFF),
        unfocusedContainerColor = Color(0x22FFFFFF),
        focusedBorderColor = Color(0xFF67E8F9),
        unfocusedBorderColor = Color(0x88FFFFFF),
        focusedTextColor = MintTextPrimary,
        unfocusedTextColor = MintTextPrimary,
        focusedLabelColor = Color.White,
        unfocusedLabelColor = MintTextSecondary,
        cursorColor = Color(0xFF67E8F9)
    )

    Glass3DCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("save_first_upi_card"),
        shape = RoundedCornerShape(26.dp),
        elevation = 14.dp,
        accentGlow = Emerald500,
        glowIntensity = 0.2f,
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassBevelBadge(color = Emerald400) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = Emerald300,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "READY FOR PRODUCTION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald300,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                Text(
                    text = "UPI Enabled",
                    style = MaterialTheme.typography.labelMedium,
                    color = MintTextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Save Your 1st UPI Transaction",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MintTextPrimary
                )
                Text(
                    text = "Log your very first UPI payment to begin tracking, or load realistic examples to explore the 3D analytics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintTextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Presets:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MintTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPresets.forEach { (label, amt, merch) ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(Color(0x2AFFFFFF))
                                .border(1.dp, Color(0x77FFFFFF), CircleShape)
                                .clickable {
                                    amountText = amt.toInt().toString()
                                    merchantText = merch
                                    selectedCategory = UpiParserService.autoCategorize(merch)
                                    isAmountError = false
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MintTextPrimary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaction Details",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
                TextButton(
                    onClick = {
                        if (!hasSmsPermission) {
                            if (SmsSyncHelper.hasAcceptedSmsDisclosure(context)) {
                                permissionLauncher.launch(SmsSyncHelper.getRequiredPermissions())
                            } else {
                                showDisclosureDialog = true
                            }
                        } else {
                            onSyncSms?.invoke()
                        }
                    },
                    modifier = Modifier.testTag("auto_scan_sms_header_btn")
                ) {
                    if (isSyncingSms) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Emerald300)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scanning...", fontSize = 12.sp, color = Emerald300)
                    } else {
                        Icon(
                            imageVector = if (hasSmsPermission) Icons.Default.Sync else Icons.Default.MarkEmailRead,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (hasSmsPermission) Emerald300 else Teal400
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hasSmsPermission) "Auto-Sync SMS" else "Enable Auto-Sync",
                            fontSize = 12.sp,
                            color = if (hasSmsPermission) Emerald300 else Teal400
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    isAmountError = false
                },
                label = { Text("Amount (₹ INR)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = Emerald300) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = isAmountError,
                supportingText = if (isAmountError) { { Text("Please enter a valid amount") } } else null,
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("first_upi_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = merchantText,
                onValueChange = {
                    merchantText = it
                    selectedCategory = UpiParserService.autoCategorize(it)
                },
                label = { Text("Merchant / Payee Name") },
                placeholder = { Text("e.g. Swiggy, Zomato, Chai Point, Kirana", color = MintTextSecondary.copy(alpha = 0.6f)) },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("first_upi_merchant_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "UPI App / Handle:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    upiApps.forEach { app ->
                        FilterChip(
                            selected = selectedUpiApp == app,
                            onClick = { selectedUpiApp = app },
                            label = { Text(app, fontSize = 12.sp) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x28FFFFFF),
                                labelColor = MintTextSecondary,
                                selectedContainerColor = Color(0xCC8B5CF6),
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedUpiApp == app,
                                borderColor = Color(0x66FFFFFF),
                                selectedBorderColor = Color(0xEEFFFFFF),
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.25.dp
                            )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        TransactionCategory.Food,
                        TransactionCategory.Groceries,
                        TransactionCategory.Transport,
                        TransactionCategory.Fuel,
                        TransactionCategory.Bills,
                        TransactionCategory.Shopping,
                        TransactionCategory.Medical
                    ).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName, fontSize = 12.sp) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x26FFFFFF),
                                labelColor = MintTextSecondary,
                                selectedContainerColor = cat.color.copy(alpha = 0.78f),
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategory == cat,
                                borderColor = Color(0x55FFFFFF),
                                selectedBorderColor = Color.White.copy(alpha = 0.85f),
                                borderWidth = 0.9.dp,
                                selectedBorderWidth = 1.2.dp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Tactile3DButton(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0) {
                        isAmountError = true
                    } else {
                        onSaveUpiTransaction(
                            amt,
                            merchantText.trim().ifBlank { "UPI Merchant" },
                            selectedCategory,
                            selectedUpiApp,
                            upiRefText.trim().ifBlank { null }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_first_upi_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save 1st UPI Transaction",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(BevelBorderMint)
                )
                Text(
                    text = "  OR  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintTextSecondary
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(BevelBorderMint)
                )
            }

            Tactile3DOutlinedButton(
                onClick = onAddExamples,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_examples_button"),
                accentColor = Emerald300
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Emerald300,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add Examples (Load Demo Data)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MintTextPrimary
                )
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
