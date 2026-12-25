package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "sardari1319@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val inviteCode: String = "",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminGrant(
    @DocumentId val id: String = "",
    val email: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvitedUser(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val phone: String = "",
    val email: String = "",
    val inviteCode: String = "",
    val note: String = "",
    val status: String = "pending",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "",
    val botimNumber: String = "",
    val eAndMoneyNumber: String = "",
    val accountHolderName: String = "",
    val defaultAmount: Double = 50.0,
    val currency: String = "AED",
    val instructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val locationName: String = "",
    val locationUrl: String = "",
    val priceAmount: Double = 0.0,
    val currency: String = "AED",
    val hasPhoto: Boolean = false,
    val hasVideo: Boolean = false,
    val hasAudio: Boolean = false,
    val locked: Boolean = true,
    val visibility: String = "all",
    val assignedUserId: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultSecret(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val secretNote: String = "",
    val locationUrl: String = "",
    val photoBase64: String = "",
    val photoUrl: String = "",
    val videoUrl: String = "",
    val videoChunkCount: Int = 0,
    val audioUrl: String = "",
    val audioChunkCount: Int = 0,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaChunk(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val kind: String = "",
    val chunkIndex: Int = 0,
    val mimeType: String = "",
    val dataBase64: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val locationName: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val amount: Double = 0.0,
    val currency: String = "AED",
    val paymentMethod: String = "BOTIM",
    val transactionRef: String = "",
    val screenshotBase64: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultUnlock(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val userId: String = "",
    val paymentRequestId: String = "",
    val approvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class VaultItemDraft(
    val existingItemId: String? = null,
    val title: String,
    val locationName: String,
    val locationUrl: String,
    val priceAmount: Double,
    val currency: String,
    val visibility: String,
    val assignedUserId: String,
    val secretNote: String,
    val photoBase64: String,
    val photoUrl: String,
    val videoUrl: String,
    val videoMimeType: String = "video/mp4",
    val videoChunks: List<String> = emptyList(),
    val keepExistingVideoChunks: Boolean = false,
    val existingVideoChunkCount: Int = 0,
    val audioUrl: String,
    val audioMimeType: String = "audio/mp4",
    val audioChunks: List<String> = emptyList(),
    val keepExistingAudioChunks: Boolean = false,
    val existingAudioChunkCount: Int = 0
)

data class DecodedSecretMedia(
    val secret: VaultSecret,
    val videoFilePath: String? = null,
    val audioFilePath: String? = null
)
