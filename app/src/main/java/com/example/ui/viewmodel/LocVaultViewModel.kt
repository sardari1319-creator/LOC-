package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DecodedSecretMedia
import com.example.data.InvitedUser
import com.example.data.LocVaultRepository
import com.example.data.PaymentConfig
import com.example.data.PaymentRequest
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VaultItem
import com.example.data.VaultItemDraft
import com.example.data.VaultUnlock
import com.example.util.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LocVaultViewModel(
    private val repository: LocVaultRepository,
    val currentUserId: String
) : ViewModel() {

    private val _language = MutableStateFlow(AppLanguage.PUNJABI)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _previewAsUser = MutableStateFlow(false)
    val previewAsUser: StateFlow<Boolean> = _previewAsUser.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _busyLabel = MutableStateFlow("")
    val busyLabel: StateFlow<String> = _busyLabel.asStateFlow()

    private val _unlockedMediaState = MutableStateFlow<UiState<DecodedSecretMedia>?>(null)
    val unlockedMediaState: StateFlow<UiState<DecodedSecretMedia>?> = _unlockedMediaState.asStateFlow()

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = repository.isCurrentEmailOwnerAdmin()
        )

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow("profile", error) { emit(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val paymentConfig: StateFlow<PaymentConfig> = repository.observePaymentConfig()
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(PaymentConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = PaymentConfig()
        )

    val vaultItems: StateFlow<UiState<List<VaultItem>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminVaultItems()
            else repository.observeUserVaultItems(currentUserId)
        }
        .map<List<VaultItem>, UiState<List<VaultItem>>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow("vaultItems", error) { emit(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val paymentRequests: StateFlow<UiState<List<PaymentRequest>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminPaymentRequests()
            else repository.observeUserPaymentRequests(currentUserId)
        }
        .map<List<PaymentRequest>, UiState<List<PaymentRequest>>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow("paymentRequests", error) { emit(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val userUnlockedIds: StateFlow<Set<String>> = repository.observeUserUnlocks(currentUserId)
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptySet()
        )

    val allUnlocks: StateFlow<List<VaultUnlock>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllUnlocks() else flowOf(emptyList())
        }
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allUsers: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllUsers() else flowOf(emptyList())
        }
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val invitedUsers: StateFlow<List<InvitedUser>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeInvitedUsers() else flowOf(emptyList())
        }
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val adminGrantUids: StateFlow<Set<String>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminGrants() else flowOf(emptySet())
        }
        .catch { error ->
            if (findFirestoreError(error) == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptySet()
        )

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.PUNJABI) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.PUNJABI
        }
    }

    fun setPreviewAsUser(enabled: Boolean) {
        _previewAsUser.value = enabled
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun saveUserProfile(
        displayName: String,
        phone: String,
        inviteCode: String,
        existingProfile: UserProfile?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Saving profile..."
            val result = repository.saveUserProfile(displayName, phone, inviteCode, existingProfile)
            _isBusy.value = false
            _busyLabel.value = ""
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਅਕਾਊਂਟ ਸੇਵ ਹੋ ਗਿਆ!"
                    else "Account saved!"
                )
                onSuccess()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Failed to save account")
            }
        }
    }

    fun savePaymentConfig(config: PaymentConfig) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Saving payment info..."
            val result = repository.savePaymentConfig(config)
            _isBusy.value = false
            _busyLabel.value = ""
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "Botim ਤੇ e& money ਨੰਬਰ ਸੇਵ ਹੋ ਗਏ!"
                    else "Payment numbers updated!"
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Failed to save settings")
            }
        }
    }

    fun saveVaultItem(draft: VaultItemDraft, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Preparing media..."
            val result = repository.saveVaultItemWithMedia(draft) { status ->
                _busyLabel.value = status
            }
            _isBusy.value = false
            _busyLabel.value = ""
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਲੋਕੇਸ਼ਨ ਸੇਵ ਤੇ ਲੌਕ ਹੋ ਗਈ!"
                    else "Location item saved & locked!"
                )
                onComplete()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Upload failed")
            }
        }
    }

    fun deleteVaultItem(itemId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Deleting..."
            val result = repository.deleteVaultItem(itemId)
            _isBusy.value = false
            _busyLabel.value = ""
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਲੋਕੇਸ਼ਨ ਮਿਟਾ ਦਿੱਤੀ ਗਈ"
                    else "Item deleted"
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun loadSecretMedia(itemId: String) {
        viewModelScope.launch {
            _unlockedMediaState.value = UiState.Loading
            val result = repository.loadUnlockedSecretMedia(itemId)
            result.onSuccess { media ->
                _unlockedMediaState.value = UiState.Success(media)
            }.onFailure { err ->
                _unlockedMediaState.value = UiState.Error(
                    err.localizedMessage ?: "Locked or unable to load media"
                )
            }
        }
    }

    fun clearSecretMedia() {
        _unlockedMediaState.value = null
    }

    fun submitPaymentRequest(
        item: VaultItem,
        paymentMethod: String,
        transactionRef: String,
        screenshotBase64: String,
        existingRejectedRequestId: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Uploading screenshot..."
            val currentProfile = (userProfile.value as? UiState.Success)?.data
            val result = repository.submitPaymentRequest(
                item = item,
                userProfile = currentProfile,
                paymentMethod = paymentMethod,
                transactionRef = transactionRef,
                screenshotBase64 = screenshotBase64,
                existingRejectedRequestId = existingRejectedRequestId
            )
            _isBusy.value = false
            _busyLabel.value = ""
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਸਕ੍ਰੀਨਸ਼ਾਟ ਐਡਮਿਨ ਨੂੰ ਭੇਜ ਦਿੱਤਾ ਗਿਆ!"
                    else "Screenshot submitted to Admin!"
                )
                onSuccess()
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Submission failed")
            }
        }
    }

    fun approveRequest(request: PaymentRequest, adminNote: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approvePaymentRequest(request, adminNote)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਮਨਜ਼ੂਰ! ਯੂਜ਼ਰ ਦਾ ਲੌਕ ਖੁੱਲ੍ਹ ਗਿਆ।"
                    else "Approved! Vault unlocked for user."
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Approve failed")
            }
        }
    }

    fun rejectRequest(request: PaymentRequest, adminNote: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectPaymentRequest(request, adminNote)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਪੇਮੈਂਟ ਰੱਦ ਕਰ ਦਿੱਤੀ ਗਈ।"
                    else "Payment rejected."
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Reject failed")
            }
        }
    }

    fun revokeUnlock(itemId: String, userId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.revokeUnlock(itemId, userId)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਲੌਕ ਦੁਬਾਰਾ ਲਾ ਦਿੱਤਾ ਗਿਆ।"
                    else "Access locked again."
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Failed to revoke access")
            }
        }
    }

    fun createInvitedUser(
        name: String,
        phone: String,
        email: String,
        note: String,
        customCode: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInvitedUser(name, phone, email, note, customCode)
            _isBusy.value = false
            result.onSuccess { code ->
                _messages.emit(
                    if (_language.value == AppLanguage.PUNJABI) "ਯੂਜ਼ਰ ਬਣ ਗਿਆ! ਕੋਡ: $code"
                    else "User created! Invite code: $code"
                )
                onCreated(code)
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Could not create user")
            }
        }
    }

    fun deleteInvitedUser(inviteId: String) {
        viewModelScope.launch {
            val result = repository.deleteInvitedUser(inviteId)
            result.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun toggleUserAdmin(user: UserProfile, makeAdmin: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.setAdminRole(user, makeAdmin)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit(
                    if (makeAdmin) "Admin access granted" else "Admin access removed"
                )
            }.onFailure { err ->
                _messages.emit(err.localizedMessage ?: "Role update failed")
            }
        }
    }

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private suspend fun emitErrorOrRethrow(
        stream: String,
        error: Throwable,
        emitFn: suspend (UiState.Error) -> Unit
    ) {
        val fsError = findFirestoreError(error)
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Error observing $stream", root)
        emitFn(UiState.Error(root.message ?: "Failed to load $stream"))
    }

    private companion object {
        const val TAG = "LocVaultVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
