package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaymentConfig
import com.example.data.VaultItem
import com.example.ui.components.Base64ImageView
import com.example.ui.theme.BotimBlue
import com.example.ui.theme.EAndMoneyRed
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.compressImageToBase64
import com.example.util.copyToClipboard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentSheet(
    item: VaultItem,
    paymentConfig: PaymentConfig,
    language: AppLanguage,
    existingRejectedRequestId: String?,
    onDismiss: () -> Unit,
    onSubmit: (method: String, txRef: String, screenshotBase64: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMethod by remember { mutableStateOf("BOTIM") }
    var txRef by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            scope.launch {
                val res = compressImageToBase64(context, uri)
                isCompressing = false
                res.onSuccess { b64 ->
                    screenshotBase64 = b64
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Failed to load screenshot")
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t(language, "ਪੇਮੈਂਟ ਕਰੋ ਤੇ ਸਕ੍ਰੀਨਸ਼ਾਟ ਲਾਓ", "Pay & Upload Screenshot"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.locationName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Amount banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = AppStrings.t(language, "ਦੇਣ ਵਾਲੀ ਰਕਮ", "Amount to Pay"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (paymentConfig.accountHolderName.isNotBlank()) {
                            Text(
                                text = paymentConfig.accountHolderName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Text(
                        text = "${item.currency} ${formatAmount(item.priceAmount)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (paymentConfig.instructions.isNotBlank()) {
                Text(
                    text = paymentConfig.instructions,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = AppStrings.t(language, "1. ਪੇਮੈਂਟ ਨੰਬਰ ਕਾਪੀ ਕਰਕੇ ਪੇ ਕਰੋ:", "1. Select & Copy Payment Number:"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            // Botim Option Card
            PaymentNumberCard(
                label = AppStrings.botimNumber(language),
                number = paymentConfig.botimNumber.ifBlank {
                    AppStrings.t(language, "ਐਡਮਿਨ ਨੇ ਹਾਲੇ ਨੰਬਰ ਨਹੀਂ ਪਾਇਆ", "Not added yet by Admin")
                },
                accentColor = BotimBlue,
                selected = selectedMethod == "BOTIM",
                onSelect = { selectedMethod = "BOTIM" },
                onCopy = {
                    if (paymentConfig.botimNumber.isNotBlank()) {
                        copyToClipboard(context, "Botim", paymentConfig.botimNumber)
                        onNotify(AppStrings.numberCopied(language))
                    }
                },
                modifier = Modifier.testTag("select_botim_card")
            )

            // e& money Option Card
            PaymentNumberCard(
                label = AppStrings.eAndMoneyNumber(language),
                number = paymentConfig.eAndMoneyNumber.ifBlank {
                    AppStrings.t(language, "ਐਡਮਿਨ ਨੇ ਹਾਲੇ ਨੰਬਰ ਨਹੀਂ ਪਾਇਆ", "Not added yet by Admin")
                },
                accentColor = EAndMoneyRed,
                selected = selectedMethod == "E_AND_MONEY",
                onSelect = { selectedMethod = "E_AND_MONEY" },
                onCopy = {
                    if (paymentConfig.eAndMoneyNumber.isNotBlank()) {
                        copyToClipboard(context, "e& money", paymentConfig.eAndMoneyNumber)
                        onNotify(AppStrings.numberCopied(language))
                    }
                },
                modifier = Modifier.testTag("select_eand_card")
            )

            OutlinedTextField(
                value = txRef,
                onValueChange = { txRef = it },
                label = {
                    Text(
                        AppStrings.t(
                            language,
                            "ਟ੍ਰਾਂਜੈਕਸ਼ਨ ਨੰਬਰ / ਨੋਟ (ਵਿਕਲਪਿਕ)",
                            "Transaction Ref / Note (optional)"
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_tx_ref_input")
            )

            Text(
                text = AppStrings.t(language, "2. ਪੇਮੈਂਟ ਦਾ ਸਕ੍ਰੀਨਸ਼ਾਟ ਅਪਲੋਡ ਕਰੋ:", "2. Upload Payment Screenshot:"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isCompressing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("upload_screenshot_button")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isCompressing) {
                        AppStrings.t(language, "ਫੋਟੋ ਤਿਆਰ ਹੋ ਰਹੀ ਹੈ...", "Preparing image...")
                    } else if (screenshotBase64.isNotBlank()) {
                        AppStrings.t(language, "ਸਕ੍ਰੀਨਸ਼ਾਟ ਬਦਲੋ", "Change Screenshot")
                    } else {
                        AppStrings.uploadScreenshot(language)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (screenshotBase64.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, EmeraldPrimary, RoundedCornerShape(16.dp))
                ) {
                    Base64ImageView(
                        base64 = screenshotBase64,
                        contentDescription = "Uploaded payment screenshot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = AppStrings.t(language, "ਅਟੈਚ", "Ready"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { onSubmit(selectedMethod, txRef.trim(), screenshotBase64) },
                enabled = screenshotBase64.isNotBlank() && !isCompressing,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_payment_button")
            ) {
                Text(
                    text = if (existingRejectedRequestId != null) {
                        AppStrings.reuploadScreenshot(language)
                    } else {
                        AppStrings.submitProof(language)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PaymentNumberCard(
    label: String,
    number: String,
    accentColor: Color,
    selected: Boolean,
    onSelect: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = accentColor
                )
            }
        }
    }
}
