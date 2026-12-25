package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaymentRequest
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VaultItem
import com.example.data.signOutFromApp
import com.example.ui.components.BusyOverlayDialog
import com.example.ui.components.FullscreenBase64ImageDialog
import com.example.ui.components.LanguageToggleChip
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.viewmodel.LocVaultViewModel
import com.example.util.AppLanguage
import com.example.util.AppStrings
import kotlinx.coroutines.flow.collectLatest

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    viewModel: LocVaultViewModel,
    userEmail: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val previewAsUser by viewModel.previewAsUser.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfig.collectAsStateWithLifecycle()
    val itemsState by viewModel.vaultItems.collectAsStateWithLifecycle()
    val requestsState by viewModel.paymentRequests.collectAsStateWithLifecycle()
    val unlockedIds by viewModel.userUnlockedIds.collectAsStateWithLifecycle()
    val allUnlocks by viewModel.allUnlocks.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val invitedUsers by viewModel.invitedUsers.collectAsStateWithLifecycle()
    val adminGrants by viewModel.adminGrantUids.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val busyLabel by viewModel.busyLabel.collectAsStateWithLifecycle()
    val unlockedMediaState by viewModel.unlockedMediaState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateItemSheet by remember { mutableStateOf(false) }
    var paySheetTarget by remember { mutableStateOf<Pair<VaultItem, PaymentRequest?>?>(null) }
    var openedUnlockedItem by remember { mutableStateOf<VaultItem?>(null) }
    var zoomedImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    val showAdminMode = isAdmin && !previewAsUser

    LaunchedEffect(showAdminMode) {
        selectedTab = 0
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Wait for profile check (skip mandatory setup for Owner Admin if they jump straight in)
    val profile = (profileState as? UiState.Success)?.data
    if (profileState is UiState.Success && profile == null && !isAdmin) {
        ProfileSetupScreen(
            initialName = "",
            email = userEmail,
            language = language,
            onToggleLanguage = viewModel::toggleLanguage,
            onSave = { name, phone, code ->
                viewModel.saveUserProfile(name, phone, code, null)
            }
        )
        if (isBusy) BusyOverlayDialog(busyLabel)
        return
    }

    // Full-screen unlocked item view
    if (openedUnlockedItem != null) {
        UnlockedDetailScreen(
            item = openedUnlockedItem!!,
            mediaState = unlockedMediaState,
            language = language,
            onBack = {
                openedUnlockedItem = null
                viewModel.clearSecretMedia()
            },
            onNotify = viewModel::notifyMessage
        )
        return
    }

    if (zoomedImage != null) {
        FullscreenBase64ImageDialog(
            base64 = zoomedImage!!.first,
            title = zoomedImage!!.second,
            onDismiss = { zoomedImage = null }
        )
    }

    if (isBusy) {
        BusyOverlayDialog(busyLabel)
    }

    if (showCreateItemSheet) {
        CreateVaultItemSheet(
            paymentConfig = paymentConfig,
            users = allUsers,
            language = language,
            onDismiss = { showCreateItemSheet = false },
            onSave = { draft ->
                viewModel.saveVaultItem(draft) {
                    showCreateItemSheet = false
                }
            },
            onNotify = viewModel::notifyMessage
        )
    }

    if (paySheetTarget != null) {
        val (item, rejectedReq) = paySheetTarget!!
        PaymentSheet(
            item = item,
            paymentConfig = paymentConfig,
            language = language,
            existingRejectedRequestId = rejectedReq?.id,
            onDismiss = { paySheetTarget = null },
            onSubmit = { method, ref, base64 ->
                viewModel.submitPaymentRequest(
                    item = item,
                    paymentMethod = method,
                    transactionRef = ref,
                    screenshotBase64 = base64,
                    existingRejectedRequestId = rejectedReq?.id,
                    onSuccess = { paySheetTarget = null }
                )
            },
            onNotify = viewModel::notifyMessage
        )
    }

    val pendingApprovalsCount = if (showAdminMode && requestsState is UiState.Success) {
        (requestsState as UiState.Success).data.count { it.status == "pending" }
    } else 0

    val navTabs = if (showAdminMode) {
        listOf(
            NavTab(AppStrings.tabItems(language), Icons.Rounded.LocationOn),
            NavTab(AppStrings.tabApprovals(language), Icons.Rounded.ReceiptLong, pendingApprovalsCount),
            NavTab(AppStrings.tabUsers(language), Icons.Rounded.People),
            NavTab(AppStrings.tabPayment(language), Icons.Rounded.AccountBalanceWallet),
            NavTab(AppStrings.tabProfile(language), Icons.Rounded.Person)
        )
    } else {
        listOf(
            NavTab(AppStrings.tabMyVault(language), Icons.Rounded.LocationOn),
            NavTab(AppStrings.tabMyRequests(language), Icons.Rounded.ReceiptLong),
            NavTab(AppStrings.tabProfile(language), Icons.Rounded.Person)
        )
    }

    val safeTab = selectedTab.coerceIn(0, navTabs.lastIndex)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = AppStrings.appName(language),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isAdmin) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (showAdminMode) EmeraldPrimary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (showAdminMode) "Admin" else "User View",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (showAdminMode) EmeraldPrimary
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        LanguageToggleChip(
                            language = language,
                            onToggle = viewModel::toggleLanguage,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            },
            floatingActionButton = {
                if (showAdminMode && safeTab == 0) {
                    FloatingActionButton(
                        onClick = { showCreateItemSheet = true },
                        containerColor = EmeraldPrimary,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.testTag("fab_add_vault_item")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = AppStrings.createItem(language)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navTabs.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = safeTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    BadgedBox(badge = {
                                        if (tab.badgeCount > 0) {
                                            Badge { Text("${tab.badgeCount}") }
                                        }
                                    }) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.height(12.dp))
                        navTabs.forEachIndexed { index, tab ->
                            NavigationRailItem(
                                selected = safeTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    BadgedBox(badge = {
                                        if (tab.badgeCount > 0) {
                                            Badge { Text("${tab.badgeCount}") }
                                        }
                                    }) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (showAdminMode) {
                        when (safeTab) {
                            0 -> AdminItemsTab(
                                itemsState = itemsState,
                                allUnlocks = allUnlocks,
                                users = allUsers,
                                language = language,
                                onPreviewItem = { item ->
                                    openedUnlockedItem = item
                                    viewModel.loadSecretMedia(item.id)
                                },
                                onDeleteItem = viewModel::deleteVaultItem,
                                onNotify = viewModel::notifyMessage
                            )
                            1 -> AdminApprovalsTab(
                                requestsState = requestsState,
                                language = language,
                                onApprove = viewModel::approveRequest,
                                onReject = viewModel::rejectRequest,
                                onRevokeUnlock = viewModel::revokeUnlock,
                                onOpenScreenshot = { b64, title -> zoomedImage = b64 to title }
                            )
                            2 -> AdminUsersTab(
                                users = allUsers,
                                invitedUsers = invitedUsers,
                                adminGrantUids = adminGrants,
                                currentUserId = viewModel.currentUserId,
                                language = language,
                                onCreateInvitedUser = { name, phone, email, note, code, done ->
                                    viewModel.createInvitedUser(name, phone, email, note, code) { done() }
                                },
                                onDeleteInvitedUser = viewModel::deleteInvitedUser,
                                onToggleAdmin = viewModel::toggleUserAdmin,
                                onNotify = viewModel::notifyMessage
                            )
                            3 -> AdminPaymentSettingsTab(
                                config = paymentConfig,
                                language = language,
                                onSave = viewModel::savePaymentConfig
                            )
                            4 -> AccountTab(
                                profile = profile,
                                email = userEmail,
                                isAdmin = isAdmin,
                                previewAsUser = previewAsUser,
                                language = language,
                                onTogglePreviewAsUser = viewModel::setPreviewAsUser,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSaveProfile = { name, phone, code ->
                                    viewModel.saveUserProfile(name, phone, code, profile)
                                },
                                onSignOut = {
                                    signOutFromApp(credentialManager, scope, onSignedOut)
                                }
                            )
                        }
                    } else {
                        when (safeTab) {
                            0 -> UserVaultScreen(
                                itemsState = itemsState,
                                unlockedIds = unlockedIds,
                                userRequests = (requestsState as? UiState.Success)?.data ?: emptyList(),
                                language = language,
                                onPayClick = { item, rejected -> paySheetTarget = item to rejected },
                                onOpenUnlocked = { item ->
                                    openedUnlockedItem = item
                                    viewModel.loadSecretMedia(item.id)
                                },
                                onNotify = viewModel::notifyMessage
                            )
                            1 -> UserPaymentsListScreen(
                                requestsState = requestsState,
                                language = language,
                                onOpenImage = { b64, title -> zoomedImage = b64 to title }
                            )
                            2 -> AccountTab(
                                profile = profile,
                                email = userEmail,
                                isAdmin = isAdmin,
                                previewAsUser = previewAsUser,
                                language = language,
                                onTogglePreviewAsUser = viewModel::setPreviewAsUser,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSaveProfile = { name, phone, code ->
                                    viewModel.saveUserProfile(name, phone, code, profile)
                                },
                                onSignOut = {
                                    signOutFromApp(credentialManager, scope, onSignedOut)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountTab(
    profile: UserProfile?,
    email: String,
    isAdmin: Boolean,
    previewAsUser: Boolean,
    language: AppLanguage,
    onTogglePreviewAsUser: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var editing by remember { mutableStateOf(false) }

    if (editing) {
        androidx.activity.compose.BackHandler { editing = false }
        ProfileSetupScreen(
            initialName = profile?.displayName ?: "",
            email = email,
            language = language,
            onToggleLanguage = onToggleLanguage,
            onSave = { name, phone, code ->
                onSaveProfile(name, phone, code)
                editing = false
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = profile?.displayName?.ifBlank { null }
                                ?: if (isAdmin) "Admin" else "User",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!profile?.phone.isNullOrBlank()) {
                    Text(
                        text = "${AppStrings.phoneNumber(language)}: ${profile!!.phone}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!profile?.inviteCode.isNullOrBlank()) {
                    Text(
                        text = "Code: ${profile!!.inviteCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { editing = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(AppStrings.t(language, "ਪ੍ਰੋਫਾਈਲ ਬਦਲੋ", "Edit Profile"))
                }
            }
        }

        if (isAdmin) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = EmeraldPrimary)
                        Column {
                            Text(
                                text = AppStrings.t(language, "ਯੂਜ਼ਰ ਵਾਂਗ ਦੇਖੋ", "Preview as User"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppStrings.t(
                                    language,
                                    "ਦੇਖੋ ਯੂਜ਼ਰ ਨੂੰ ਲੌਕ ਤੇ ਪੇ ਬਟਨ ਕਿਵੇਂ ਦਿਖਦਾ ਹੈ",
                                    "See the locked & Pay screen as a regular user"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = previewAsUser,
                        onCheckedChange = onTogglePreviewAsUser,
                        modifier = Modifier.testTag("preview_as_user_switch")
                    )
                }
            }
        }

        Button(
            onClick = onSignOut,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(52.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(AppStrings.signOut(language), fontWeight = FontWeight.Bold)
        }
    }
}
