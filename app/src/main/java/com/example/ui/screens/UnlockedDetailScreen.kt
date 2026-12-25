package com.example.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.DecodedSecretMedia
import com.example.data.UiState
import com.example.data.VaultItem
import com.example.ui.components.Base64ImageView
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullscreenBase64ImageDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MidnightNavy
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.copyToClipboard
import com.example.util.openExternalUrl
import com.example.util.openLocationInMap
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnlockedDetailScreen(
    item: VaultItem,
    mediaState: UiState<DecodedSecretMedia>?,
    language: AppLanguage,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var fullscreenPhoto by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    if (fullscreenPhoto != null) {
        FullscreenBase64ImageDialog(
            base64 = fullscreenPhoto!!,
            title = item.title,
            onDismiss = { fullscreenPhoto = null }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.locationName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("unlocked_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    StatusBadge(status = "unlocked", language = language, modifier = Modifier.padding(end = 12.dp))
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (mediaState) {
                null, is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = AppStrings.t(
                                    language,
                                    "ਫੋਟੋ, ਵੀਡੀਓ ਤੇ ਆਡੀਓ ਖੁੱਲ੍ਹ ਰਹੀ ਹੈ...",
                                    "Loading photo, video & audio..."
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Rounded.LocationOn,
                            title = AppStrings.t(language, "ਮੀਡੀਆ ਨਹੀਂ ਖੁੱਲ੍ਹਿਆ", "Cannot load media"),
                            subtitle = mediaState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val decoded = mediaState.data
                    val secret = decoded.secret
                    val mapUrl = secret.locationUrl.ifBlank { item.locationUrl }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Location + Open Map + Copy URL Hero Card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MidnightNavy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(MidnightNavy, Color(0xFF064E3B))
                                        )
                                    )
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldBright.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = EmeraldBright,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AppStrings.locationWhere(language),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFA7F3D0)
                                        )
                                        Text(
                                            text = item.locationName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (mapUrl.isNotBlank()) {
                                    Text(
                                        text = mapUrl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 2
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val ok = openLocationInMap(context, mapUrl, item.locationName)
                                            if (!ok) {
                                                onNotify(AppStrings.t(language, "ਮੈਪ ਐਪ ਨਹੀਂ ਮਿਲਿਆ", "No map app found"))
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldBright,
                                            contentColor = MidnightNavy
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("open_map_button")
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = AppStrings.openMap(language),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, "Location URL", mapUrl.ifBlank { item.locationName })
                                            onNotify(AppStrings.urlCopied(language))
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier
                                            .height(50.dp)
                                            .testTag("unlocked_copy_url_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = AppStrings.copyUrl(language))
                                    }
                                }
                            }
                        }

                        // 2. Photo Card
                        if (secret.photoBase64.isNotBlank() || secret.photoUrl.isNotBlank()) {
                            SectionCard(
                                icon = Icons.Rounded.PhotoCamera,
                                title = AppStrings.photo(language)
                            ) {
                                if (secret.photoBase64.isNotBlank()) {
                                    Base64ImageView(
                                        base64 = secret.photoBase64,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        onClick = { fullscreenPhoto = secret.photoBase64 },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Text(
                                        text = AppStrings.t(language, "ਵੱਡਾ ਦੇਖਣ ਲਈ ਫੋਟੋ 'ਤੇ ਟੈਪ ਕਰੋ", "Tap photo to view fullscreen"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    AsyncImage(
                                        model = secret.photoUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                        }

                        // 3. Video Card
                        if (!decoded.videoFilePath.isNullOrBlank() || secret.videoUrl.isNotBlank()) {
                            SectionCard(
                                icon = Icons.Rounded.Videocam,
                                title = AppStrings.video(language)
                            ) {
                                if (!decoded.videoFilePath.isNullOrBlank()) {
                                    EmbeddedVideoPlayer(filePath = decoded.videoFilePath)
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            if (!openExternalUrl(context, secret.videoUrl)) {
                                                onNotify("Unable to open video link")
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(AppStrings.t(language, "ਵੀਡੀਓ ਲਿੰਕ ਖੋਲ੍ਹੋ", "Open Video Link"))
                                    }
                                }
                            }
                        }

                        // 4. Audio Card
                        if (!decoded.audioFilePath.isNullOrBlank() || secret.audioUrl.isNotBlank()) {
                            SectionCard(
                                icon = Icons.Rounded.Audiotrack,
                                title = AppStrings.audio(language)
                            ) {
                                if (!decoded.audioFilePath.isNullOrBlank()) {
                                    EmbeddedAudioPlayer(filePath = decoded.audioFilePath)
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            if (!openExternalUrl(context, secret.audioUrl)) {
                                                onNotify("Unable to open audio link")
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(AppStrings.t(language, "ਆਡੀਓ ਲਿੰਕ ਖੋਲ੍ਹੋ", "Open Audio Link"))
                                    }
                                }
                            }
                        }

                        // 5. Secret Directions / Note Card
                        if (secret.secretNote.isNotBlank()) {
                            SectionCard(
                                icon = Icons.Rounded.Description,
                                title = AppStrings.secretNote(language)
                            ) {
                                Text(
                                    text = secret.secretNote,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun EmbeddedVideoPlayer(filePath: String) {
    val file = remember(filePath) { File(filePath) }
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.fromFile(file))
                setOnPreparedListener { mp ->
                    mp.isLooping = false
                    seekTo(1)
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
    )
}

@Composable
private fun EmbeddedAudioPlayer(filePath: String) {
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }

    val player = remember(filePath) {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            try {
                setDataSource(filePath)
                prepare()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(player) {
        durationMs = player.duration.coerceAtLeast(1)
        player.setOnCompletionListener {
            isPlaying = false
            positionMs = 0
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = try {
                player.currentPosition
            } catch (_: Exception) {
                0
            }
            delay(250)
        }
    }

    DisposableEffect(player) {
        onDispose {
            try {
                if (player.isPlaying) player.stop()
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledIconButton(
                onClick = {
                    if (isPlaying) {
                        player.pause()
                        isPlaying = false
                    } else {
                        player.start()
                        isPlaying = true
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause audio" else "Play audio"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { newVal ->
                        positionMs = newVal.toInt()
                        try {
                            player.seekTo(positionMs)
                        } catch (_: Exception) {
                        }
                    },
                    valueRange = 0f..durationMs.toFloat()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelMedium)
                    Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%d:%02d", min, sec)
}
