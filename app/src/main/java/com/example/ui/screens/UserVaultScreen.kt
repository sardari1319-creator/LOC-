package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PaymentRequest
import com.example.data.UiState
import com.example.data.VaultItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaBadgeRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MidnightNavy
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.copyToClipboard

@Composable
fun UserVaultScreen(
    itemsState: UiState<List<VaultItem>>,
    unlockedIds: Set<String>,
    userRequests: List<PaymentRequest>,
    language: AppLanguage,
    onPayClick: (item: VaultItem, rejectedRequest: PaymentRequest?) -> Unit,
    onOpenUnlocked: (item: VaultItem) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    when (itemsState) {
        is UiState.Loading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Lock,
                    title = AppStrings.t(language, "ਲੋਡ ਕਰਨ ਵਿੱਚ ਸਮੱਸਿਆ", "Unable to load vault"),
                    subtitle = itemsState.message
                )
            }
        }
        is UiState.Success -> {
            val items = itemsState.data
            if (items.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.LocationOn,
                        title = AppStrings.t(language, "ਹਾਲੇ ਕੋਈ ਲੋਕੇਸ਼ਨ ਨਹੀਂ", "No Locations Yet"),
                        subtitle = AppStrings.t(
                            language,
                            "ਜਦੋਂ ਐਡਮਿਨ ਤੁਹਾਡੇ ਲਈ ਫੋਟੋ, ਵੀਡੀਓ ਜਾਂ ਆਡੀਓ ਲੋਕੇਸ਼ਨ ਪਾਵੇਗਾ, ਉਹ ਇੱਥੇ ਦਿਖੇਗੀ।",
                            "When Admin posts a photo, video, or audio location for you, it will appear here."
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(items, key = { it.id }) { item ->
                        val isUnlocked = unlockedIds.contains(item.id)
                        val latestReq = userRequests.firstOrNull { it.itemId == item.id }
                        VaultPreviewCard(
                            item = item,
                            isUnlocked = isUnlocked,
                            latestRequest = latestReq,
                            language = language,
                            onCopyUrl = {
                                if (item.locationUrl.isNotBlank()) {
                                    copyToClipboard(context, "Location URL", item.locationUrl)
                                    onNotify(AppStrings.urlCopied(language))
                                } else {
                                    copyToClipboard(context, "Location Name", item.locationName)
                                    onNotify(AppStrings.urlCopied(language))
                                }
                            },
                            onPayClick = {
                                val rejected = if (latestReq?.status == "rejected") latestReq else null
                                onPayClick(item, rejected)
                            },
                            onOpenUnlocked = { onOpenUnlocked(item) },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun VaultPreviewCard(
    item: VaultItem,
    isUnlocked: Boolean,
    latestRequest: PaymentRequest?,
    language: AppLanguage,
    onCopyUrl: () -> Unit,
    onPayClick: () -> Unit,
    onOpenUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusKey = when {
        isUnlocked -> "unlocked"
        latestRequest?.status == "pending" -> "pending"
        latestRequest?.status == "rejected" -> "rejected"
        else -> "locked"
    }

    val previewBg = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_locked)
    } else null

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("vault_item_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // VERY TOP: Location Name + Copy Location URL button
            Surface(
                color = if (isUnlocked) EmeraldPrimary.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isUnlocked) EmeraldPrimary.copy(alpha = 0.16f)
                                else AmberGold.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Location",
                            tint = if (isUnlocked) EmeraldPrimary else AmberGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.locationWhere(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = item.locationName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onCopyUrl,
                        modifier = Modifier.testTag("copy_location_url_button_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = AppStrings.copyUrl(language),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Middle: Frosted Locked / Unlocked Vault Visual Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_vault_locked,
                    contentDescription = "Vault banner",
                    placeholder = previewBg,
                    error = previewBg,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightNavy.copy(alpha = 0.35f),
                                    MidnightNavy.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = statusKey, language = language)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = "${item.currency} ${formatAmount(item.priceAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            MediaBadgeRow(
                                hasPhoto = item.hasPhoto,
                                hasVideo = item.hasVideo,
                                hasAudio = item.hasAudio,
                                language = language,
                                tintOnDark = true
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) EmeraldBright else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Bottom Action Zone: Copy URL + Pay / Pending / Open Vault
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (latestRequest?.status == "rejected" && latestRequest.adminNote.isNotBlank() && !isUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorRed.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${AppStrings.t(language, "ਐਡਮਿਨ ਨੋਟ:", "Admin note:")} ${latestRequest.adminNote}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                when {
                    isUnlocked -> {
                        Button(
                            onClick = onOpenUnlocked,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_vault_button_${item.id}")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.openVault(language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    latestRequest?.status == "pending" -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberGold.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = AppStrings.t(
                                        language,
                                        "ਸਕ੍ਰੀਨਸ਼ਾਟ ਭੇਜਿਆ ਗਿਆ • ਐਡਮਿਨ ਮਨਜ਼ੂਰੀ ਦੀ ਉਡੀਕ",
                                        "Screenshot submitted • Waiting for Admin approval"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGold
                                )
                            }
                        }
                    }

                    latestRequest?.status == "rejected" -> {
                        Button(
                            onClick = onPayClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("reupload_button_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AppStrings.reuploadScreenshot(language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = onPayClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pay_button_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Payment, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${AppStrings.pay(language)} • ${item.currency} ${formatAmount(item.priceAmount)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (item.locationUrl.isNotBlank() && !isUnlocked) {
                    OutlinedButton(
                        onClick = onCopyUrl,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = AppStrings.copyUrl(language),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserPaymentsListScreen(
    requestsState: UiState<List<PaymentRequest>>,
    language: AppLanguage,
    onOpenImage: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (requestsState) {
        is UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(
            modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(Icons.Rounded.ReceiptLong, "Error", requestsState.message)
        }
        is UiState.Success -> {
            if (requestsState.data.isEmpty()) {
                Box(
                    modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = AppStrings.t(language, "ਕੋਈ ਪੇਮੈਂਟ ਰਿਕਾਰਡ ਨਹੀਂ", "No Payments Yet"),
                        subtitle = AppStrings.t(
                            language,
                            "ਤੁਹਾਡੇ ਵੱਲੋਂ ਭੇਜੇ ਗਏ Botim ਤੇ e& money ਸਕ੍ਰੀਨਸ਼ਾਟ ਇੱਥੇ ਦਿਖਣਗੇ।",
                            "Your submitted Botim & e& money screenshots will appear here."
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(requestsState.data, key = { it.id }) { req ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (req.screenshotBase64.isNotBlank()) {
                                    com.example.ui.components.Base64ImageView(
                                        base64 = req.screenshotBase64,
                                        contentDescription = "Payment screenshot",
                                        onClick = { onOpenImage(req.screenshotBase64, req.locationName) },
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.locationName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${if (req.paymentMethod == "BOTIM") "Botim" else "e& money"} • ${req.currency} ${formatAmount(req.amount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (req.adminNote.isNotBlank()) {
                                        Text(
                                            text = req.adminNote,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    StatusBadge(status = req.status, language = language)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) amount.toLong().toString()
    else String.format("%.2f", amount)
}
