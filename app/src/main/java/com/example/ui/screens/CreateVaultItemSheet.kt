package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.data.VaultItemDraft
import com.example.ui.components.Base64ImageView
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.MAX_AUDIO_CHUNKS
import com.example.util.MAX_VIDEO_CHUNKS
import com.example.util.VoiceNoteRecorder
import com.example.util.compressImageToBase64
import com.example.util.formatFileSize
import com.example.util.readMediaToChunks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateVaultItemSheet(
    paymentConfig: PaymentConfig,
    users: List<UserProfile>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (VaultItemDraft) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var locationUrl by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf(formatAmount(paymentConfig.defaultAmount)) }
    var currency by remember { mutableStateOf(paymentConfig.currency.ifBlank { "AED" }) }
    var visibility by remember { mutableStateOf("all") }
    var assignedUser by remember { mutableStateOf<UserProfile?>(null) }
    var userDropdownExpanded by remember { mutableStateOf(false) }
    var secretNote by remember { mutableStateOf("") }

    // Media state
    var photoBase64 by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var videoChunks by remember { mutableStateOf<List<String>>(emptyList()) }
    var videoMime by remember { mutableStateOf("video/mp4") }
    var videoSummary by remember { mutableStateOf("") }

    var audioUrl by remember { mutableStateOf("") }
    var audioChunks by remember { mutableStateOf<List<String>>(emptyList()) }
    var audioMime by remember { mutableStateOf("audio/mp4") }
    var audioSummary by remember { mutableStateOf("") }

    // Voice recorder
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRecording) {
        recordSeconds = 0
        while (isRecording) {
            delay(1000)
            recordSeconds++
        }
    }

    DisposableEffect(Unit) {
        onDispose { recorder.stopRecording() }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressImageToBase64(context, uri)
                    .onSuccess { photoBase64 = it }
                    .onFailure { onNotify(it.localizedMessage ?: "Failed to process photo") }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                readMediaToChunks(context, uri, MAX_VIDEO_CHUNKS, "video/mp4")
                    .onSuccess { encoded ->
                        videoChunks = encoded.chunks
                        videoMime = encoded.mimeType
                        videoSummary = "${formatFileSize(encoded.totalBytes)} (${encoded.chunks.size} parts)"
                    }
                    .onFailure { onNotify(it.localizedMessage ?: "Video too large") }
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                readMediaToChunks(context, uri, MAX_AUDIO_CHUNKS, "audio/mpeg")
                    .onSuccess { encoded ->
                        audioChunks = encoded.chunks
                        audioMime = encoded.mimeType
                        audioSummary = "${formatFileSize(encoded.totalBytes)} (${encoded.chunks.size} parts)"
                    }
                    .onFailure { onNotify(it.localizedMessage ?: "Audio too large") }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recorder.startRecording()
                .onSuccess { isRecording = true }
                .onFailure { onNotify("Could not start recording") }
        } else {
            onNotify(AppStrings.t(language, "ਮਾਈਕ ਦੀ ਇਜਾਜ਼ਤ ਨਹੀਂ ਮਿਲੀ", "Microphone permission denied"))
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.createItem(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = locationName,
                onValueChange = { locationName = it },
                label = { Text(AppStrings.t(language, "ਲੋਕੇਸ਼ਨ ਦਾ ਨਾਮ (ਸਭ ਤੋਂ ਉੱਪਰ ਦਿਖੇਗਾ)*", "Location Name (shown at top)*")) },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("create_location_name_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(AppStrings.t(language, "ਚੀਜ਼ / ਫੋਟੋ ਦਾ ਨਾਮ*", "Item Title*")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("create_item_title_input")
            )

            OutlinedTextField(
                value = locationUrl,
                onValueChange = { locationUrl = it },
                label = { Text(AppStrings.t(language, "Google Maps ਲੋਕੇਸ਼ਨ URL", "Google Maps Location URL")) },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("create_location_url_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(AppStrings.t(language, "ਕੀਮਤ (Pay)", "Price")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.uppercase().take(10) },
                    label = { Text(AppStrings.t(language, "ਕਰੰਸੀ", "Currency")) },
                    singleLine = true,
                    modifier = Modifier.width(110.dp)
                )
            }

            // Visibility Selection
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = visibility == "all",
                    onClick = { visibility = "all" },
                    label = { Text(AppStrings.t(language, "ਸਾਰੇ ਯੂਜ਼ਰਾਂ ਲਈ", "All Users")) }
                )
                FilterChip(
                    selected = visibility == "specific",
                    onClick = { visibility = "specific" },
                    label = { Text(AppStrings.t(language, "ਖ਼ਾਸ ਯੂਜ਼ਰ ਲਈ", "Specific User")) }
                )
            }

            if (visibility == "specific") {
                ExposedDropdownMenuBox(
                    expanded = userDropdownExpanded,
                    onExpandedChange = { userDropdownExpanded = !userDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = assignedUser?.displayName ?: AppStrings.t(language, "ਯੂਜ਼ਰ ਚੁਣੋ", "Select User"),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = userDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = userDropdownExpanded,
                        onDismissRequest = { userDropdownExpanded = false }
                    ) {
                        users.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.displayName} (${u.email})") },
                                onClick = {
                                    assignedUser = u
                                    userDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // PHOTO UPLOAD
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(AppStrings.t(language, "ਫੋਟੋ ਅਪਲੋਡ", "Photo Upload"), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            if (photoBase64.isNotBlank()) AppStrings.t(language, "ਫੋਟੋ ਬਦਲੋ", "Change Photo")
                            else AppStrings.t(language, "ਗੈਲਰੀ ਤੋਂ ਫੋਟੋ ਚੁਣੋ", "Pick Photo")
                        )
                    }
                    if (photoBase64.isNotBlank()) {
                        Base64ImageView(
                            base64 = photoBase64,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, EmeraldPrimary, RoundedCornerShape(12.dp))
                        )
                    }
                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it },
                        label = { Text(AppStrings.t(language, "ਜਾਂ ਫੋਟੋ ਲਿੰਕ (ਵਿਕਲਪਿਕ)", "Or Photo URL (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // VIDEO UPLOAD
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(AppStrings.t(language, "ਵੀਡੀਓ ਅਪਲੋਡ (≤ 3.2 MB ਜਾਂ ਲਿੰਕ)", "Video Upload (≤ 3.2 MB or link)"), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            if (videoSummary.isNotBlank()) videoSummary
                            else AppStrings.t(language, "ਵੀਡੀਓ ਚੁਣੋ", "Pick Short Video")
                        )
                    }
                    if (videoChunks.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Text(videoSummary, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                        }
                    }
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { Text(AppStrings.t(language, "ਜਾਂ ਵੀਡੀਓ ਲਿੰਕ (YouTube/Drive/MP4)", "Or Video Link (YouTube/Drive/MP4)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // AUDIO UPLOAD + VOICE RECORD
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(AppStrings.t(language, "ਆਡੀਓ / ਆਵਾਜ਼ ਅਪਲੋਡ", "Audio / Voice Upload"), fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { audioPicker.launch("audio/*") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(AppStrings.t(language, "ਫਾਈਲ ਚੁਣੋ", "Pick Audio"))
                        }
                        Button(
                            onClick = {
                                if (isRecording) {
                                    isRecording = false
                                    val file = recorder.stopRecording()
                                    if (file != null && file.exists()) {
                                        scope.launch {
                                            readMediaToChunks(context, Uri.fromFile(file), MAX_AUDIO_CHUNKS, "audio/mp4")
                                                .onSuccess { encoded ->
                                                    audioChunks = encoded.chunks
                                                    audioMime = "audio/mp4"
                                                    audioSummary = "Voice (${formatFileSize(encoded.totalBytes)})"
                                                }
                                                .onFailure { onNotify(it.localizedMessage ?: "Recording too large") }
                                        }
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        recorder.startRecording()
                                            .onSuccess { isRecording = true }
                                            .onFailure { onNotify("Cannot record audio") }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) ErrorRed else MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRecording) "${recordSeconds}s" else AppStrings.t(language, "ਰਿਕਾਰਡ", "Record"))
                        }
                    }
                    if (audioChunks.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Text(audioSummary, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                        }
                    }
                    OutlinedTextField(
                        value = audioUrl,
                        onValueChange = { audioUrl = it },
                        label = { Text(AppStrings.t(language, "ਜਾਂ ਆਡੀਓ ਲਿੰਕ (ਵਿਕਲਪਿਕ)", "Or Audio Link (optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = secretNote,
                onValueChange = { secretNote = it },
                label = { Text(AppStrings.secretNote(language)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val assignedId = if (visibility == "specific") {
                        assignedUser?.let { it.userId.ifBlank { it.id } } ?: ""
                    } else ""
                    if (visibility == "specific" && assignedId.isBlank()) {
                        onNotify(AppStrings.t(language, "ਕਿਰਪਾ ਕਰਕੇ ਖ਼ਾਸ ਯੂਜ਼ਰ ਚੁਣੋ", "Please select a user"))
                        return@Button
                    }
                    onSave(
                        VaultItemDraft(
                            title = title.trim(),
                            locationName = locationName.trim(),
                            locationUrl = locationUrl.trim(),
                            priceAmount = priceText.toDoubleOrNull() ?: paymentConfig.defaultAmount,
                            currency = currency.ifBlank { "AED" },
                            visibility = visibility,
                            assignedUserId = assignedId,
                            secretNote = secretNote.trim(),
                            photoBase64 = photoBase64,
                            photoUrl = photoUrl.trim(),
                            videoUrl = videoUrl.trim(),
                            videoMimeType = videoMime,
                            videoChunks = videoChunks,
                            audioUrl = audioUrl.trim(),
                            audioMimeType = audioMime,
                            audioChunks = audioChunks
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && locationName.trim().isNotEmpty() && !isRecording,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_vault_item_button")
            ) {
                Text(
                    text = AppStrings.t(language, "ਸੇਵ ਕਰੋ ਤੇ ਲੌਕ ਲਗਾਓ", "Save & Lock Item"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
