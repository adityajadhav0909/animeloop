package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Locale

class StorageRepository {
    private val storage by lazy { Firebase.storage }

    suspend fun uploadPosterImage(
        context: Context,
        animeId: String,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadMedia(
        context = context,
        storagePathPrefix = "posters/${sanitizeSegment(animeId, "anime")}",
        uri = uri,
        expectedTypePrefix = "image/",
        defaultMimeType = "image/jpeg",
        maxBytes = MAX_IMAGE_BYTES,
        mediaLabel = "poster image",
        onProgress = onProgress
    )

    suspend fun uploadEpisodeVideo(
        context: Context,
        animeId: String,
        seasonNumber: Long,
        episodeNumber: Long,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadMedia(
        context = context,
        storagePathPrefix = "videos/${sanitizeSegment(animeId, "anime")}/s${seasonNumber}_e${episodeNumber}",
        uri = uri,
        expectedTypePrefix = "video/",
        defaultMimeType = "video/mp4",
        maxBytes = MAX_VIDEO_BYTES,
        mediaLabel = "video file",
        onProgress = onProgress
    )

    private suspend fun uploadMedia(
        context: Context,
        storagePathPrefix: String,
        uri: Uri,
        expectedTypePrefix: String,
        defaultMimeType: String,
        maxBytes: Long,
        mediaLabel: String,
        onProgress: (Float) -> Unit
    ): Result<String> {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.takeIf { it.isNotBlank() } ?: defaultMimeType
            require(mimeType.startsWith(expectedTypePrefix)) {
                "Unsupported file type ($mimeType). Please pick a valid $mediaLabel."
            }

            val sizeBytes = queryFileSize(context, uri)
            if (sizeBytes > maxBytes) {
                val maxMb = maxBytes / (1024 * 1024)
                throw IllegalArgumentException("Selected $mediaLabel exceeds the ${maxMb} MB limit.")
            }

            val ext = extensionForMime(mimeType, if (expectedTypePrefix == "image/") "jpg" else "mp4")
            val fileName = "${System.currentTimeMillis()}.$ext"
            val ref = storage.reference.child("$storagePathPrefix/$fileName")
            val metadata = StorageMetadata.Builder()
                .setContentType(mimeType)
                .build()

            val uploadTask = ref.putFile(uri, metadata)
            uploadTask.addOnProgressListener { snap ->
                val total = snap.totalByteCount
                if (total > 0L) {
                    val pct = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    onProgress(pct)
                }
            }
            uploadTask.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            if (!downloadUrl.startsWith("https://")) {
                throw IllegalStateException("Storage did not return a secure HTTPS download URL.")
            }
            onProgress(1f)
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val friendly = mapStorageError(e, mediaLabel)
            Log.e(TAG, "Firebase Storage upload failed [$mediaLabel]: ${e.message}", e)
            Result.failure(IllegalStateException(friendly, e))
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getLong(idx) else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun sanitizeSegment(raw: String, fallback: String): String {
        val cleaned = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(64)
        return cleaned.ifEmpty { fallback }
    }

    private fun extensionForMime(mime: String, fallback: String): String = when (mime.lowercase(Locale.ROOT)) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/jpeg", "image/jpg" -> "jpg"
        "video/webm" -> "webm"
        "video/quicktime" -> "mov"
        "video/mp4" -> "mp4"
        else -> fallback
    }

    private fun mapStorageError(error: Throwable, mediaLabel: String): String {
        val storageErr = generateSequence(error) { it.cause }
            .filterIsInstance<StorageException>()
            .firstOrNull()
        return when (storageErr?.errorCode) {
            StorageException.ERROR_BUCKET_NOT_FOUND,
            StorageException.ERROR_PROJECT_NOT_FOUND ->
                "Firebase Storage is not configured for this project yet. Enable Storage in the Firebase Console and apply storage.rules, or paste a direct HTTPS URL."
            StorageException.ERROR_NOT_AUTHORIZED ->
                "Permission denied by Firebase Storage rules. Verify your admin account and apply storage.rules in the Firebase Console."
            StorageException.ERROR_NOT_AUTHENTICATED ->
                "Please sign in with an authorized administrator Google account before uploading."
            StorageException.ERROR_QUOTA_EXCEEDED ->
                "Firebase Storage free-tier quota exceeded. Wait or paste an authorized HTTPS URL."
            StorageException.ERROR_OBJECT_NOT_FOUND ->
                "Storage bucket or path was not found. Confirm Firebase Storage is enabled in the Firebase Console, or paste a direct HTTPS URL."
            StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                "Upload timed out. Check your connection and try uploading the $mediaLabel again."
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: "Could not upload $mediaLabel. Ensure Firebase Storage is enabled, or paste a direct HTTPS URL."
        }
    }

    companion object {
        private const val TAG = "StorageRepo"
        private const val MAX_IMAGE_BYTES = 8L * 1024L * 1024L
        private const val MAX_VIDEO_BYTES = 200L * 1024L * 1024L
    }
}
