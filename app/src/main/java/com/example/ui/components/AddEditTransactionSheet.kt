package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Lock
import com.example.engine.DailyLedgerHelper
import com.example.model.PaymentMethod
import com.example.model.TransactionCategory
import com.example.model.TransactionItem
import com.example.service.UpiParserService
import com.example.ui.theme.Amber300
import com.example.ui.theme.AuroraGold
import com.example.ui.theme.BevelBorderMint
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald900
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextSecondary
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianGlassModal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    sheetState: SheetState,
    initialItem: TransactionItem?,
    defaultTimestamp: Long = System.currentTimeMillis(),
    isFrozenArchive: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        amount: Double,
        merchant: String,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        timestamp: Long,
        notes: String?,
        isRecurring: Boolean
    ) -> Unit
) {
    var amountText by remember { mutableStateOf(initialItem?.let { "%.2f".format(it.amount) } ?: "") }
    var merchantText by remember { mutableStateOf(initialItem?.merchantName ?: "") }
    var selectedCategory by remember { mutableStateOf(initialItem?.category ?: TransactionCategory.Food) }
    var selectedPaymentMethod by remember { mutableStateOf(initialItem?.paymentMethod ?: PaymentMethod.UPI) }
    var selectedUpiApp by remember { mutableStateOf(DailyLedgerHelper.resolveSelectableUpiApp(initialItem)) }
    var notesText by remember { mutableStateOf(initialItem?.notes ?: "") }
    var isRecurring by remember { mutableStateOf(initialItem?.isRecurring ?: false) }
    var amountError by remember { mutableStateOf(false) }
    var merchantError by remember { mutableStateOf(false) }
    var showSmsPaste by remember { mutableStateOf(false) }
    var smsPasteInput by remember { mutableStateOf("") }

    val quickMerchants = listOf(
        "Swiggy", "Zomato", "Chai Point", "Provision Store", "Reliance Smart",
        "Shell Fuel Station", "Apollo Pharmacy", "Uber", "Blinkit", "Zepto", "Amazon Pay"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xBB1E1542),
        unfocusedContainerColor = Color(0x99130C2B),
        focusedBorderColor = Emerald400,
        unfocusedBorderColor = BevelBorderMint,
        focusedTextColor = MintTextPrimary,
        unfocusedTextColor = MintTextPrimary,
        focusedLabelColor = Emerald300,
        unfocusedLabelColor = MintTextSecondary,
        cursorColor = Emerald400
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianGlassModal,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isFrozenArchive -> "Archived Transaction"
                        initialItem == null -> "Add UPI Expense"
                        else -> "Edit Expense"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MintTextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isFrozenArchive) {
                        TextButton(
                            onClick = { showSmsPaste = !showSmsPaste },
                            modifier = Modifier.testTag("sheet_toggle_sms_btn")
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = Emerald300)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showSmsPaste) "Manual" else "Paste SMS", fontSize = 12.sp, color = Emerald300)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MintTextSecondary)
                    }
                }
            }

            if (isFrozenArchive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AuroraGold.copy(alpha = 0.14f))
                        .border(0.9.dp, AuroraGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("frozen_archive_notice"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Frozen archive",
                        tint = Amber300,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Frozen & archived at 12:00 AM cutoff. View-only snapshot saved to local storage.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Amber300,
                        lineHeight = 14.sp
                    )
                }
            }

            AnimatedVisibility(visible = showSmsPaste) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x99100A26))
                        .border(0.9.dp, BevelBorderMint, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Paste UPI Debit SMS to auto-fill:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald300
                        )
                        OutlinedTextField(
                            value = smsPasteInput,
                            onValueChange = { input ->
                                smsPasteInput = input
                                val parsed = UpiParserService.parseUpiMessage(input)
                                if (parsed != null) {
                                    amountText = parsed.amount.toString()
                                    merchantText = parsed.merchantName
                                    selectedCategory = parsed.category
                                    selectedPaymentMethod = PaymentMethod.UPI
                                    selectedUpiApp = when {
                                        parsed.upiApp.contains("Google Pay", true) || parsed.upiApp.contains("GPay", true) -> "Google Pay"
                                        parsed.upiApp.contains("PhonePe", true) -> "PhonePe"
                                        parsed.upiApp.contains("Paytm", true) -> "Paytm"
                                        parsed.upiApp.contains("BHIM", true) -> "BHIM"
                                        parsed.upiApp.contains("Amazon", true) -> "Amazon Pay"
                                        parsed.upiApp.contains("CRED", true) -> "CRED"
                                        else -> selectedUpiApp
                                    }
                                    notesText = "UPI via ${parsed.upiApp}${if (parsed.upiRef != null) " • Ref: ${parsed.upiRef}" else ""}"
                                    amountError = false
                                    merchantError = false
                                }
                            },
                            placeholder = { Text("e.g. Sent Rs.250 to Swiggy via UPI Ref 62651234", fontSize = 12.sp, color = MintTextSecondary.copy(alpha = 0.6f)) },
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sheet_sms_input"),
                            shape = RoundedCornerShape(10.dp),
                            minLines = 2,
                            maxLines = 3
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    amountError = false
                },
                label = { Text("Amount (₹ INR)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = Emerald300) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError,
                supportingText = if (amountError) { { Text("Please enter a valid amount") } } else null,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input_field"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = merchantText,
                onValueChange = {
                    merchantText = it
                    merchantError = false
                },
                label = { Text("Merchant / Store Name") },
                singleLine = true,
                isError = merchantError,
                supportingText = if (merchantError) { { Text("Merchant name is required") } } else null,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_input_field"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickMerchants.forEach { m ->
                    FilterChip(
                        selected = merchantText.equals(m, ignoreCase = true),
                        onClick = { merchantText = m },
                        label = { Text(m, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x991A123B),
                            labelColor = MintTextSecondary,
                            selectedContainerColor = Emerald900,
                            selectedLabelColor = Emerald300
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "CATEGORY",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Emerald300,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransactionCategory.entries.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) ObsidianDeep else cat.color
                            )
                        },
                        label = { Text(cat.displayName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x991A123B),
                            labelColor = MintTextSecondary,
                            selectedContainerColor = cat.color,
                            selectedLabelColor = ObsidianDeep
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "PAYMENT METHOD",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Emerald300,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = selectedPaymentMethod == method,
                        onClick = { selectedPaymentMethod = method },
                        label = { Text(method.displayName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0x991A123B),
                            labelColor = MintTextSecondary,
                            selectedContainerColor = Emerald500,
                            selectedLabelColor = ObsidianDeep
                        )
                    )
                }
            }

            AnimatedVisibility(visible = selectedPaymentMethod == PaymentMethod.UPI) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = "UPI APP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Emerald300,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DailyLedgerHelper.selectableUpiApps.forEach { app ->
                            FilterChip(
                                selected = selectedUpiApp == app,
                                onClick = { selectedUpiApp = app },
                                label = { Text(app, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0x991A123B),
                                    labelColor = MintTextSecondary,
                                    selectedContainerColor = Emerald900,
                                    selectedLabelColor = Emerald300
                                ),
                                modifier = Modifier.testTag("sheet_upi_app_$app")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recurring Subscription / Bill",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MintTextPrimary
                    )
                    Text(
                        text = "Marks this expense as fixed recurring cost",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintTextSecondary
                    )
                }
                Switch(
                    checked = isRecurring,
                    onCheckedChange = { isRecurring = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianDeep,
                        checkedTrackColor = Emerald400
                    ),
                    modifier = Modifier.testTag("recurring_expense_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (Optional)") },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(22.dp))

            Tactile3DButton(
                onClick = {
                    if (isFrozenArchive) {
                        onDismiss()
                        return@Tactile3DButton
                    }
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0) {
                        amountError = true
                        return@Tactile3DButton
                    }
                    if (merchantText.isBlank()) {
                        merchantError = true
                        return@Tactile3DButton
                    }
                    onSave(
                        initialItem?.id,
                        amount,
                        merchantText.trim(),
                        selectedCategory,
                        selectedPaymentMethod,
                        initialItem?.timestamp ?: defaultTimestamp,
                        DailyLedgerHelper.mergeUpiAppIntoNotes(
                            paymentMethod = selectedPaymentMethod,
                            selectedUpiApp = selectedUpiApp,
                            existingNotes = notesText
                        ),
                        isRecurring
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_expense_button")
            ) {
                Icon(
                    imageVector = if (isFrozenArchive) Icons.Default.Lock else Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isFrozenArchive -> "Close Frozen Archive"
                        initialItem == null -> "Add Expense"
                        else -> "Save Changes"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(26.dp))
        }
    }
}
