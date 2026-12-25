package com.example.data

import android.content.Context
import com.example.R
import com.example.util.writeChunksToCacheFile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LocVaultRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        context.applicationContext
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentEmailOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    }

    fun observeIsAdmin(uid: String): Flow<Boolean> {
        if (isCurrentEmailOwnerAdmin()) {
            return flow { emit(true) }
        }
        val path = "admins/$uid"
        return db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError, OperationType.GET, path)
                }
                emit(false)
            }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = findFirestoreException(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (fsError != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        phone: String,
        inviteCode: String,
        existingProfile: UserProfile?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name is required" }
            val cleanPhone = phone.trim().take(30)
            val cleanInvite = inviteCode.trim().take(32)
            val email = (auth.currentUser?.email ?: "").take(120)

            val docRef = db.collection("users").document(uid)
            if (existingProfile == null || existingProfile.createdAt == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to email,
                    "phone" to cleanPhone,
                    "inviteCode" to cleanInvite,
                    "role" to "user",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "phone" to cleanPhone,
                        "inviteCode" to cleanInvite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePaymentConfig(): Flow<PaymentConfig> {
        val path = "app_config/payment"
        return db.collection("app_config").document("payment")
            .snapshots()
            .map { snap ->
                snap.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PaymentConfig()
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.GET, path)
                }
                emit(PaymentConfig())
            }
    }

    suspend fun savePaymentConfig(config: PaymentConfig): Result<Unit> {
        val path = "app_config/payment"
        return try {
            requireUserId()
            val payload = mapOf(
                "botimNumber" to config.botimNumber.trim().take(40),
                "eAndMoneyNumber" to config.eAndMoneyNumber.trim().take(40),
                "accountHolderName" to config.accountHolderName.trim().take(80),
                "defaultAmount" to config.defaultAmount.coerceIn(0.0, 1_000_000.0),
                "currency" to config.currency.trim().ifBlank { "AED" }.take(10),
                "instructions" to config.instructions.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("payment").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Vault Items (Rule-Aligned Queries) ----------

    fun observeAdminVaultItems(): Flow<List<VaultItem>> {
        val path = "vault_items"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserVaultItems(uid: String): Flow<List<VaultItem>> {
        val path = "vault_items"
        val publicFlow = db.collection(path)
            .whereEqualTo("visibility", "all")
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        val assignedFlow = db.collection(path)
            .whereEqualTo("assignedUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        return combine(publicFlow, assignedFlow) { pubList, privList ->
            (pubList + privList)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.catch { error ->
            val fsError = findFirestoreException(error)
            if (fsError == null && error is CancellationException) throw error
            if (fsError != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError, OperationType.LIST, path)
            }
            throw error
        }
    }

    suspend fun saveVaultItemWithMedia(
        draft: VaultItemDraft,
        onProgress: (String) -> Unit = {}
    ): Result<String> {
        var currentPath = "vault_items"
        return try {
            val uid = requireUserId()
            val cleanTitle = draft.title.trim().take(120)
            val cleanLocName = draft.locationName.trim().take(160)
            require(cleanTitle.isNotEmpty() && cleanLocName.isNotEmpty()) {
                "Title and Location Name are required"
            }

            val isEdit = !draft.existingItemId.isNullOrBlank()
            val itemRef = if (isEdit) {
                db.collection("vault_items").document(draft.existingItemId!!)
            } else {
                db.collection("vault_items").document()
            }
            val itemId = itemRef.id

            val videoCount = when {
                draft.videoChunks.isNotEmpty() -> draft.videoChunks.size
                draft.keepExistingVideoChunks -> draft.existingVideoChunkCount
                else -> 0
            }
            val audioCount = when {
                draft.audioChunks.isNotEmpty() -> draft.audioChunks.size
                draft.keepExistingAudioChunks -> draft.existingAudioChunkCount
                else -> 0
            }

            // Upload new video chunks first if provided
            if (draft.videoChunks.isNotEmpty()) {
                for ((idx, chunkData) in draft.videoChunks.withIndex()) {
                    onProgress("Uploading video ${idx + 1}/${draft.videoChunks.size}...")
                    val chunkId = "${itemId}_video_$idx"
                    currentPath = "media_chunks/$chunkId"
                    db.collection("media_chunks").document(chunkId).set(
                        mapOf(
                            "itemId" to itemId,
                            "kind" to "video",
                            "chunkIndex" to idx,
                            "mimeType" to draft.videoMimeType.take(80),
                            "dataBase64" to chunkData,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Upload new audio chunks if provided
            if (draft.audioChunks.isNotEmpty()) {
                for ((idx, chunkData) in draft.audioChunks.withIndex()) {
                    onProgress("Uploading audio ${idx + 1}/${draft.audioChunks.size}...")
                    val chunkId = "${itemId}_audio_$idx"
                    currentPath = "media_chunks/$chunkId"
                    db.collection("media_chunks").document(chunkId).set(
                        mapOf(
                            "itemId" to itemId,
                            "kind" to "audio",
                            "chunkIndex" to idx,
                            "mimeType" to draft.audioMimeType.take(80),
                            "dataBase64" to chunkData,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val hasPhoto = draft.photoBase64.isNotBlank() || draft.photoUrl.isNotBlank()
            val hasVideo = videoCount > 0 || draft.videoUrl.isNotBlank()
            val hasAudio = audioCount > 0 || draft.audioUrl.isNotBlank()
            val cleanUrl = draft.locationUrl.trim().take(600)
            val cleanAssigned = if (draft.visibility == "specific") draft.assignedUserId.trim().take(128) else ""

            onProgress("Saving location item...")
            currentPath = "vault_items/$itemId"
            if (isEdit) {
                itemRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "locationName" to cleanLocName,
                        "locationUrl" to cleanUrl,
                        "priceAmount" to draft.priceAmount.coerceIn(0.0, 1_000_000.0),
                        "currency" to draft.currency.trim().ifBlank { "AED" }.take(10),
                        "hasPhoto" to hasPhoto,
                        "hasVideo" to hasVideo,
                        "hasAudio" to hasAudio,
                        "locked" to true,
                        "visibility" to draft.visibility,
                        "assignedUserId" to cleanAssigned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                itemRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "locationName" to cleanLocName,
                        "locationUrl" to cleanUrl,
                        "priceAmount" to draft.priceAmount.coerceIn(0.0, 1_000_000.0),
                        "currency" to draft.currency.trim().ifBlank { "AED" }.take(10),
                        "hasPhoto" to hasPhoto,
                        "hasVideo" to hasVideo,
                        "hasAudio" to hasAudio,
                        "locked" to true,
                        "visibility" to draft.visibility,
                        "assignedUserId" to cleanAssigned,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            currentPath = "vault_secrets/$itemId"
            val secretRef = db.collection("vault_secrets").document(itemId)
            if (isEdit) {
                secretRef.update(
                    mapOf(
                        "secretNote" to draft.secretNote.trim().take(2000),
                        "locationUrl" to cleanUrl,
                        "photoBase64" to draft.photoBase64,
                        "photoUrl" to draft.photoUrl.trim().take(800),
                        "videoUrl" to draft.videoUrl.trim().take(800),
                        "videoChunkCount" to videoCount,
                        "audioUrl" to draft.audioUrl.trim().take(800),
                        "audioChunkCount" to audioCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                secretRef.set(
                    mapOf(
                        "itemId" to itemId,
                        "secretNote" to draft.secretNote.trim().take(2000),
                        "locationUrl" to cleanUrl,
                        "photoBase64" to draft.photoBase64,
                        "photoUrl" to draft.photoUrl.trim().take(800),
                        "videoUrl" to draft.videoUrl.trim().take(800),
                        "videoChunkCount" to videoCount,
                        "audioUrl" to draft.audioUrl.trim().take(800),
                        "audioChunkCount" to audioCount,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVaultItem(itemId: String): Result<Unit> {
        val path = "vault_items/$itemId"
        return try {
            requireUserId()
            // Read secret first to clean up any chunks
            val secret = try {
                db.collection("vault_secrets").document(itemId).get().await()
                    .toObject(VaultSecret::class.java)
            } catch (_: Exception) {
                null
            }
            if (secret != null) {
                for (i in 0 until secret.videoChunkCount) {
                    db.collection("media_chunks").document("${itemId}_video_$i").delete().await()
                }
                for (i in 0 until secret.audioChunkCount) {
                    db.collection("media_chunks").document("${itemId}_audio_$i").delete().await()
                }
                db.collection("vault_secrets").document(itemId).delete().await()
            }
            db.collection("vault_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun loadUnlockedSecretMedia(itemId: String): Result<DecodedSecretMedia> {
        val path = "vault_secrets/$itemId"
        return try {
            requireUserId()
            val secretSnap = db.collection("vault_secrets").document(itemId).get().await()
            val secret = secretSnap.toObject(
                VaultSecret::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Media details not found"))

            var videoPath: String? = null
            if (secret.videoChunkCount > 0) {
                val (mime, chunks) = fetchChunks(itemId, "video", secret.videoChunkCount)
                if (chunks.isNotEmpty()) {
                    val ext = mimeToExtension(mime, "mp4")
                    val file = writeChunksToCacheFile(appContext, "vault_video_${itemId}.$ext", chunks)
                    videoPath = file.absolutePath
                }
            }

            var audioPath: String? = null
            if (secret.audioChunkCount > 0) {
                val (mime, chunks) = fetchChunks(itemId, "audio", secret.audioChunkCount)
                if (chunks.isNotEmpty()) {
                    val ext = mimeToExtension(mime, "m4a")
                    val file = writeChunksToCacheFile(appContext, "vault_audio_${itemId}.$ext", chunks)
                    audioPath = file.absolutePath
                }
            }

            Result.success(DecodedSecretMedia(secret, videoPath, audioPath))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private suspend fun fetchChunks(
        itemId: String,
        kind: String,
        count: Int
    ): Pair<String, List<String>> = coroutineScope {
        val results = (0 until count).map { idx ->
            async {
                val doc = db.collection("media_chunks").document("${itemId}_${kind}_$idx").get().await()
                doc.toObject(MediaChunk::class.java)
            }
        }.awaitAll().filterNotNull().sortedBy { it.chunkIndex }
        val mime = results.firstOrNull()?.mimeType ?: ""
        mime to results.map { it.dataBase64 }
    }

    private fun mimeToExtension(mime: String, fallback: String): String = when {
        mime.contains("mp4") -> "mp4"
        mime.contains("3gpp") -> "3gp"
        mime.contains("webm") -> "webm"
        mime.contains("mpeg") -> "mp3"
        mime.contains("wav") -> "wav"
        mime.contains("aac") || mime.contains("m4a") -> "m4a"
        mime.contains("ogg") -> "ogg"
        else -> fallback
    }

    // ---------- Payment Requests & Unlocks ----------

    fun observeAdminPaymentRequests(): Flow<List<PaymentRequest>> {
        val path = "payment_requests"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserPaymentRequests(uid: String): Flow<List<PaymentRequest>> {
        val path = "payment_requests"
        return db.collection(path)
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserUnlocks(uid: String): Flow<Set<String>> {
        val path = "vault_unlocks"
        return db.collection(path)
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultUnlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.itemId }
                    .toSet()
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAllUnlocks(): Flow<List<VaultUnlock>> {
        val path = "vault_unlocks"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultUnlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun submitPaymentRequest(
        item: VaultItem,
        userProfile: UserProfile?,
        paymentMethod: String,
        transactionRef: String,
        screenshotBase64: String,
        existingRejectedRequestId: String? = null
    ): Result<Unit> {
        var docPath = "payment_requests"
        return try {
            val uid = requireUserId()
            require(screenshotBase64.isNotBlank()) { "Payment screenshot is required" }

            if (!existingRejectedRequestId.isNullOrBlank()) {
                val ref = db.collection("payment_requests").document(existingRejectedRequestId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "paymentMethod" to paymentMethod,
                        "transactionRef" to transactionRef.trim().take(80),
                        "screenshotBase64" to screenshotBase64,
                        "status" to "pending",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = db.collection("payment_requests").document()
                docPath = ref.path
                val displayName = (userProfile?.displayName?.ifBlank { null }
                    ?: auth.currentUser?.displayName?.ifBlank { null }
                    ?: "User").take(80)
                val email = (userProfile?.email?.ifBlank { null }
                    ?: auth.currentUser?.email ?: "").take(120)
                ref.set(
                    mapOf(
                        "itemId" to item.id,
                        "itemTitle" to item.title.take(120),
                        "locationName" to item.locationName.take(160),
                        "userId" to uid,
                        "userName" to displayName,
                        "userEmail" to email,
                        "amount" to item.priceAmount.coerceIn(0.0, 1_000_000.0),
                        "currency" to item.currency.ifBlank { "AED" }.take(10),
                        "paymentMethod" to paymentMethod,
                        "transactionRef" to transactionRef.trim().take(80),
                        "screenshotBase64" to screenshotBase64,
                        "status" to "pending",
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentRequest(
        request: PaymentRequest,
        adminNote: String
    ): Result<Unit> {
        val unlockId = "${request.itemId}_${request.userId}"
        val path = "payment_requests/${request.id}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val reqRef = db.collection("payment_requests").document(request.id)
            batch.update(
                reqRef,
                mapOf(
                    "status" to "approved",
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val unlockRef = db.collection("vault_unlocks").document(unlockId)
            batch.set(
                unlockRef,
                mapOf(
                    "itemId" to request.itemId,
                    "userId" to request.userId,
                    "paymentRequestId" to request.id,
                    "approvedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        request: PaymentRequest,
        adminNote: String
    ): Result<Unit> {
        val path = "payment_requests/${request.id}"
        return try {
            requireUserId()
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to "rejected",
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeUnlock(itemId: String, userId: String): Result<Unit> {
        val unlockId = "${itemId}_${userId}"
        val path = "vault_unlocks/$unlockId"
        return try {
            requireUserId()
            db.collection("vault_unlocks").document(unlockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------- Admin Users & Invites ----------

    fun observeAllUsers(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeInvitedUsers(): Flow<List<InvitedUser>> {
        val path = "invited_users"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(InvitedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAdminGrants(): Flow<Set<String>> {
        val path = "admins"
        return db.collection(path)
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .catch { error ->
                val fsError = findFirestoreException(error)
                if (fsError == null && error is CancellationException) throw error
                if (fsError != null && auth.currentUser != null) {
                    handleFirestoreError(fsError, OperationType.LIST, path)
                }
                emit(emptySet())
            }
    }

    suspend fun createInvitedUser(
        displayName: String,
        phone: String,
        email: String,
        note: String,
        customCode: String
    ): Result<String> {
        val path = "invited_users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name is required" }
            val code = customCode.trim().uppercase().take(32).ifBlank {
                "LV-" + UUID.randomUUID().toString().take(6).uppercase()
            }
            db.collection(path).document().set(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "email" to email.trim().take(120),
                    "inviteCode" to code,
                    "note" to note.trim().take(300),
                    "status" to "pending",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInvitedUser(inviteId: String): Result<Unit> {
        val path = "invited_users/$inviteId"
        return try {
            requireUserId()
            db.collection("invited_users").document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminRole(targetUser: UserProfile, makeAdmin: Boolean): Result<Unit> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        val adminPath = "admins/$targetUid"
        return try {
            val myUid = requireUserId()
            if (makeAdmin) {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "email" to targetUser.email.take(120),
                        "grantedBy" to myUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("admins").document(targetUid).delete().await()
            }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to if (makeAdmin) "admin" else "user",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, adminPath)
            Result.failure(e)
        }
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
