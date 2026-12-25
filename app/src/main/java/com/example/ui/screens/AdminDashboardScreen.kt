package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentRequest
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VaultItem
import com.example.data.VaultUnlock
import com.example.ui.components.Base64ImageView
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaBadgeRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BotimBlue
import com.example.ui.theme.EAndMoneyRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.copyToClipboard

@Composable
fun AdminItemsTab(
    itemsState: UiState<List<VaultItem>>,
    allUnlocks: List<VaultUnlock>,
    users: List<UserProfile>,
    language: AppLanguage,
    onPreviewItem: (VaultItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<VaultItem?>(null) }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(AppStrings.t(language, "ਲੋਕੇਸ਼ਨ ਮਿਟਾਉਣੀ ਹੈ?", "Delete Location Item?")) },
            text = { Text("${target.locationName} (${target.title})") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteItem(target.id)
                    }
                ) {
                    Text(AppStrings.delete(language), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(AppStrings.cancel(language))
                }
            }
        )
    }

    when (itemsState) {
        is UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(Icons.Rounded.Lock, "Error", itemsState.message)
        }
        is UiState.Success -> {
            if (itemsState.data.isEmpty()) {
                Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.LocationOn,
                        title = AppStrings.t(language, "ਕੋਈ ਲੋਕੇਸ਼ਨ ਨਹੀਂ ਪਾਈ", "No Location Items Yet"),
                        subtitle = AppStrings.t(
                            language,
                            "ਹੇਠਾਂ + ਬਟਨ ਦਬਾ ਕੇ ਫੋਟੋ, ਵੀਡੀਓ, ਆਡੀਓ ਤੇ ਲੋਕੇਸ਼ਨ ਅਪਲੋਡ ਕਰੋ।",
                            "Tap the + button below to upload a photo, video, audio & location."
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(itemsState.data, key = { it.id }) { item ->
                        val unlockCount = allUnlocks.count { it.itemId == item.id }
                        val assignedName = if (item.visibility == "specific") {
                            users.firstOrNull { (it.userId.ifBlank { it.id }) == item.assignedUserId }?.displayName
                                ?: AppStrings.t(language, "ਖ਼ਾਸ ਯੂਜ਼ਰ", "Specific user")
                        } else {
                            AppStrings.t(language, "ਸਾਰੇ ਯੂਜ਼ਰ", "All users")
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .testTag("admin_item_card_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = EmeraldPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = item.locationName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${item.currency} ${formatAmount(item.priceAmount)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                MediaBadgeRow(
                                    hasPhoto = item.hasPhoto,
                                    hasVideo = item.hasVideo,
                                    hasAudio = item.hasAudio,
                                    language = language
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            if (item.visibility == "all") Icons.Rounded.Public else Icons.Rounded.People,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = assignedName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${AppStrings.t(language, "ਖੁੱਲ੍ਹੇ:", "Unlocked:")} $unlockCount",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldPrimary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onPreviewItem(item) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(AppStrings.t(language, "ਦੇਖੋ", "Open"))
                                    }
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(
                                                context,
                                                "Location URL",
                                                item.locationUrl.ifBlank { item.locationName }
                                            )
                                            onNotify(AppStrings.urlCopied(language))
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = AppStrings.copyUrl(language),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { pendingDelete = item }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = AppStrings.delete(language),
                                            tint = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminApprovalsTab(
    requestsState: UiState<List<PaymentRequest>>,
    language: AppLanguage,
    onApprove: (PaymentRequest, String) -> Unit,
    onReject: (PaymentRequest, String) -> Unit,
    onRevokeUnlock: (String, String) -> Unit,
    onOpenScreenshot: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("pending") }
    var actionTarget by remember { mutableStateOf<Pair<PaymentRequest, Boolean>?>(null) }
    var adminNote by remember { mutableStateOf("") }

    if (actionTarget != null) {
        val (req, isApprove) = actionTarget!!
        AlertDialog(
            onDismissRequest = { actionTarget = null; adminNote = "" },
            title = {
                Text(
                    if (isApprove) AppStrings.t(language, "ਪੇਮੈਂਟ ਮਨਜ਼ੂਰ ਕਰੋ?", "Approve Payment?")
                    else AppStrings.t(language, "ਪੇਮੈਂਟ ਰੱਦ ਕਰੋ?", "Reject Payment?")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${req.userName} • ${req.locationName} • ${req.currency} ${formatAmount(req.amount)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { adminNote = it },
                        label = {
                            Text(
                                AppStrings.t(
                                    language,
                                    "ਨੋਟ / ਕਾਰਨ (ਵਿਕਲਪਿਕ)",
                                    "Note / Reason (optional)"
                                )
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val note = adminNote.trim()
                        actionTarget = null
                        adminNote = ""
                        if (isApprove) onApprove(req, note) else onReject(req, note)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApprove) EmeraldPrimary else ErrorRed
                    ),
                    modifier = Modifier.testTag("confirm_review_button")
                ) {
                    Text(if (isApprove) AppStrings.approve(language) else AppStrings.reject(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { actionTarget = null; adminNote = "" }) {
                    Text(AppStrings.cancel(language))
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "pending" to AppStrings.pending(language),
                "approved" to AppStrings.approved(language),
                "rejected" to AppStrings.rejected(language)
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }

        when (requestsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(Icons.Rounded.ReceiptLong, "Error", requestsState.message)
            }
            is UiState.Success -> {
                val filtered = requestsState.data.filter { it.status == filter }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = AppStrings.t(language, "ਇੱਥੇ ਕੋਈ ਬੇਨਤੀ ਨਹੀਂ", "No Requests Here"),
                            subtitle = AppStrings.t(
                                language,
                                "ਯੂਜ਼ਰ ਵੱਲੋਂ ਭੇਜੇ ਗਏ ਪੇਮੈਂਟ ਸਕ੍ਰੀਨਸ਼ਾਟ ਇੱਥੇ ਆਉਣਗੇ।",
                                "Payment screenshots submitted by users will appear here."
                            )
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp)
                                    .testTag("approval_card_${req.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.userName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (req.userEmail.isNotBlank()) {
                                                Text(
                                                    text = req.userEmail,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${req.locationName} • ${req.itemTitle}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        StatusBadge(status = req.status, language = language)
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isBotim = req.paymentMethod == "BOTIM"
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = (if (isBotim) BotimBlue else EAndMoneyRed).copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = if (isBotim) "Botim" else "e& money",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isBotim) BotimBlue else EAndMoneyRed,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "${req.currency} ${formatAmount(req.amount)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (req.transactionRef.isNotBlank()) {
                                            Text(
                                                text = "• ${req.transactionRef}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (req.screenshotBase64.isNotBlank()) {
                                        Base64ImageView(
                                            base64 = req.screenshotBase64,
                                            contentDescription = "Payment screenshot from ${req.userName}",
                                            onClick = { onOpenScreenshot(req.screenshotBase64, "${req.userName} • ${req.locationName}") },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        Text(
                                            text = AppStrings.t(language, "ਵੱਡਾ ਦੇਖਣ ਲਈ ਸਕ੍ਰੀਨਸ਼ਾਟ 'ਤੇ ਟੈਪ ਕਰੋ", "Tap screenshot to zoom"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (req.adminNote.isNotBlank()) {
                                        Text(
                                            text = "${AppStrings.t(language, "ਨੋਟ:", "Note:")} ${req.adminNote}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (req.status == "pending") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { actionTarget = req to false },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .testTag("reject_button_${req.id}")
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(AppStrings.reject(language), fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { actionTarget = req to true },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldPrimary,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .testTag("approve_button_${req.id}")
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(AppStrings.approve(language), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else if (req.status == "approved") {
                                        OutlinedButton(
                                            onClick = { onRevokeUnlock(req.itemId, req.userId) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(AppStrings.t(language, "ਦੁਬਾਰਾ ਲੌਕ ਕਰੋ", "Lock Access Again"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
