package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

const val MAX_IMAGE_BASE64_CHARS = 380_000
const val CHUNK_RAW_BYTES = 240_000 // ~320 KB Base64 per Firestore document
const val MAX_VIDEO_CHUNKS = 14 // ~3.3 MB max direct upload
const val MAX_AUDIO_CHUNKS = 9 // ~2.1 MB max direct upload

data class EncodedMediaChunks(
    val mimeType: String,
    val chunks: List<String>,
    val totalBytes: Int
)

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openLocationInMap(context: Context, locationUrl: String, locationName: String): Boolean {
    val trimmed = locationUrl.trim()
    val targetUri = when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("geo:") -> {
            Uri.parse(trimmed)
        }
        trimmed.isNotBlank() -> {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(trimmed)}")
        }
        locationName.isNotBlank() -> {
            Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(locationName)}")
        }
        else -> return false
    }
    return try {
        val intent = Intent(Intent.ACTION_VIEW, targetUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

fun openExternalUrl(context: Context, url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return false
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

suspend fun compressImageToBase64(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open image"))

            val maxDim = 960
            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext Result.failure(IllegalStateException("Cannot decode image"))

            val scaled = if (max(rawBitmap.width, rawBitmap.height) > maxDim) {
                val scale = maxDim.toFloat() / max(rawBitmap.width, rawBitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawBitmap
            }

            var quality = 78
            var encoded = ""
            while (quality >= 25) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_IMAGE_BASE64_CHARS) break
                quality -= 12
            }

            if (scaled !== rawBitmap) rawBitmap.recycle()
            if (encoded.length > MAX_IMAGE_BASE64_CHARS) {
                return@withContext Result.failure(IllegalStateException("Image is too large even after compression"))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

fun decodeBase64ToBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return try {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

suspend fun readMediaToChunks(
    context: Context,
    uri: Uri,
    maxChunks: Int,
    fallbackMime: String
): Result<EncodedMediaChunks> = withContext(Dispatchers.IO) {
    try {
        val mime = context.contentResolver.getType(uri) ?: fallbackMime
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext Result.failure(IllegalStateException("Cannot read selected file"))

        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Selected file is empty"))
        }

        val maxBytes = maxChunks * CHUNK_RAW_BYTES
        if (bytes.size > maxBytes) {
            val mb = String.format("%.1f", bytes.size / (1024f * 1024f))
            val limitMb = String.format("%.1f", maxBytes / (1024f * 1024f))
            return@withContext Result.failure(
                IllegalStateException("File size ($mb MB) exceeds direct upload limit ($limitMb MB). Please paste a video/audio link instead.")
            )
        }

        val chunks = mutableListOf<String>()
        var offset = 0
        while (offset < bytes.size) {
            val end = (offset + CHUNK_RAW_BYTES).coerceAtMost(bytes.size)
            val slice = bytes.copyOfRange(offset, end)
            chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
            offset = end
        }
        Result.success(EncodedMediaChunks(mime, chunks, bytes.size))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun writeChunksToCacheFile(
    context: Context,
    fileName: String,
    chunksBase64: List<String>
): File = withContext(Dispatchers.IO) {
    val file = File(context.cacheDir, fileName)
    FileOutputStream(file).use { out ->
        for (chunk in chunksBase64) {
            out.write(Base64.decode(chunk, Base64.NO_WRAP))
        }
    }
    file
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var outputFile: File? = null
        private set

    fun startRecording(): Result<File> {
        return try {
            stopRecording()
            val file = File(context.cacheDir, "voice_note_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(48000)
            r.setAudioSamplingRate(22050)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            outputFile = file
            Result.success(file)
        } catch (e: Exception) {
            recorder?.release()
            recorder = null
            outputFile = null
            Result.failure(e)
        }
    }

    fun stopRecording(): File? {
        val r = recorder ?: return null
        return try {
            r.stop()
            r.release()
            recorder = null
            outputFile
        } catch (_: Exception) {
            r.release()
            recorder = null
            outputFile?.delete()
            outputFile = null
            null
        }
    }
}

fun formatFileSize(bytes: Int): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024f * 1024f))
    }
}
