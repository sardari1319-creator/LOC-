package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.InvitedUser
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BotimBlue
import com.example.ui.theme.EAndMoneyRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.copyToClipboard

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    invitedUsers: List<InvitedUser>,
    adminGrantUids: Set<String>,
    currentUserId: String,
    language: AppLanguage,
    onCreateInvitedUser: (name: String, phone: String, email: String, note: String, code: String, onDone: () -> Unit) -> Unit,
    onDeleteInvitedUser: (String) -> Unit,
    onToggleAdmin: (UserProfile, Boolean) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(AppStrings.createUser(language)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = AppStrings.t(
                            language,
                            "ਇਸ ਨਾਲ ਨਵੇਂ ਯੂਜ਼ਰ ਦਾ ਇਨਵਾਈਟ ਕੋਡ ਬਣ ਜਾਵੇਗਾ।",
                            "Creates a pre-registered user profile with an invite code."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(AppStrings.fullName(language)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invite_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(AppStrings.phoneNumber(language)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(AppStrings.t(language, "ਈਮੇਲ (ਵਿਕਲਪਿਕ)", "Email (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text(AppStrings.t(language, "ਕੋਡ (ਖ਼ਾਲੀ = ਆਟੋ)", "Code (blank = auto)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(AppStrings.t(language, "ਨੋਟ", "Note")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onCreateInvitedUser(name, phone, email, note, code) {
                                showCreateDialog = false
                            }
                        }
                    },
                    enabled = name.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_create_user_button")
                ) {
                    Text(AppStrings.createUser(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(AppStrings.cancel(language))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .height(52.dp)
                    .testTag("admin_create_user_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(AppStrings.createUser(language), fontWeight = FontWeight.Bold)
            }
        }

        // Section: Admin-Created Invites
        item {
            Text(
                text = AppStrings.t(
                    language,
                    "ਤੁਹਾਡੇ ਬਣਾਏ ਯੂਜ਼ਰ (${invitedUsers.size})",
                    "Created Users / Invites (${invitedUsers.size})"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 6.dp)
            )
        }

        if (invitedUsers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PersonAdd,
                    title = AppStrings.t(language, "ਕੋਈ ਇਨਵਾਈਟ ਨਹੀਂ", "No Created Users Yet"),
                    subtitle = AppStrings.t(
                        language,
                        "ਉੱਪਰਲੇ ਬਟਨ ਨਾਲ ਯੂਜ਼ਰ ਦਾ ਨਾਮ ਤੇ ਕੋਡ ਬਣਾਓ।",
                        "Use the button above to create a user & invite code."
                    ),
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        } else {
            items(invitedUsers, key = { it.id }) { inv ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inv.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (inv.phone.isNotBlank()) {
                                Text(inv.phone, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (inv.email.isNotBlank()) {
                                Text(
                                    inv.email,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = inv.inviteCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(onClick = {
                            copyToClipboard(context, "Invite Code", inv.inviteCode)
                            onNotify(AppStrings.t(language, "ਕੋਡ ਕਾਪੀ ਹੋ ਗਿਆ!", "Invite code copied!"))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code")
                        }
                        IconButton(onClick = { onDeleteInvitedUser(inv.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ErrorRed)
                        }
                    }
                }
            }
        }

        // Section: Registered Online Users
        item {
            Text(
                text = AppStrings.t(
                    language,
                    "ਜੁੜੇ ਹੋਏ ਯੂਜ਼ਰ (${users.size})",
                    "Registered Online Users (${users.size})"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 12.dp)
            )
        }

        if (users.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Person,
                    title = AppStrings.t(language, "ਹਾਲੇ ਕੋਈ ਯੂਜ਼ਰ ਨਹੀਂ ਜੁੜਿਆ", "No Registered Users Yet"),
                    subtitle = AppStrings.t(
                        language,
                        "ਜਦੋਂ ਲੋਕ ਐਪ ਇੰਸਟਾਲ ਕਰਕੇ ਅਕਾਊਂਟ ਬਣਾਉਣਗੇ, ਉਹ ਇੱਥੇ ਦਿਖਣਗੇ।",
                        "Users who install the app and sign in will appear here."
                    ),
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        } else {
            items(users, key = { it.userId.ifBlank { it.id } }) { user ->
                val uid = user.userId.ifBlank { user.id }
                val isOwner = user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                val userIsAdmin = isOwner || adminGrantUids.contains(uid)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (userIsAdmin) {
                                    Icon(
                                        Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (user.phone.isNotBlank()) {
                                Text(user.phone, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (user.inviteCode.isNotBlank()) {
                                Text(
                                    text = "Code: ${user.inviteCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary
                                )
                            }
                        }

                        if (!isOwner && uid != currentUserId) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = AppStrings.t(language, "ਐਡਮਿਨ", "Admin"),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Switch(
                                    checked = userIsAdmin,
                                    onCheckedChange = { checked -> onToggleAdmin(user, checked) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun AdminPaymentSettingsTab(
    config: PaymentConfig,
    language: AppLanguage,
    onSave: (PaymentConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var botim by remember(config.botimNumber) { mutableStateOf(config.botimNumber) }
    var eAndMoney by remember(config.eAndMoneyNumber) { mutableStateOf(config.eAndMoneyNumber) }
    var holder by remember(config.accountHolderName) { mutableStateOf(config.accountHolderName) }
    var defaultAmount by remember(config.defaultAmount) { mutableStateOf(formatAmount(config.defaultAmount)) }
    var currency by remember(config.currency) { mutableStateOf(config.currency.ifBlank { "AED" }) }
    var instructions by remember(config.instructions) { mutableStateOf(config.instructions) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = AppStrings.t(
                        language,
                        "Botim ਤੇ e& money ਪੇਮੈਂਟ ਨੰਬਰ",
                        "Botim & e& money Numbers"
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = AppStrings.t(
                        language,
                        "ਜਦੋਂ ਯੂਜ਼ਰ 'ਪੇ' ਬਟਨ ਦਬਾਉਣਗੇ, ਉਨ੍ਹਾਂ ਨੂੰ ਇਹ ਨੰਬਰ ਦਿਖਣਗੇ।",
                        "Users see these exact numbers when they tap Pay."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = botim,
                    onValueChange = { botim = it },
                    label = { Text(AppStrings.botimNumber(language)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = BotimBlue)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_botim_input")
                )

                OutlinedTextField(
                    value = eAndMoney,
                    onValueChange = { eAndMoney = it },
                    label = { Text(AppStrings.eAndMoneyNumber(language)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = EAndMoneyRed)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_eand_input")
                )

                OutlinedTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = { Text(AppStrings.t(language, "ਅਕਾਊਂਟ ਹੋਲਡਰ ਨਾਮ", "Account Holder Name")) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = defaultAmount,
                        onValueChange = { defaultAmount = it },
                        label = { Text(AppStrings.t(language, "ਡਿਫਾਲਟ ਰਕਮ", "Default Amount")) },
                        leadingIcon = { Icon(Icons.Rounded.AttachMoney, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it.uppercase().take(10) },
                        label = { Text(AppStrings.t(language, "ਕਰੰਸੀ", "Currency")) },
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )
                }

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text(AppStrings.t(language, "ਪੇਮੈਂਟ ਹਦਾਇਤਾਂ", "Payment Instructions")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSave(
                            PaymentConfig(
                                botimNumber = botim.trim(),
                                eAndMoneyNumber = eAndMoney.trim(),
                                accountHolderName = holder.trim(),
                                defaultAmount = defaultAmount.toDoubleOrNull() ?: 50.0,
                                currency = currency.ifBlank { "AED" },
                                instructions = instructions.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_payment_config_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.saveSettings(language), fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
