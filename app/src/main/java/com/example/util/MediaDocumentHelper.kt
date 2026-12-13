package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.security.SchoolWebsiteSecurity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AdmissionDocKeys {
  const val PHOTO_PDF = "photo_pdf"
  const val PARENTS_NID_PDF = "parents_nid_pdf"
  const val BIRTH_REG_PDF = "birth_reg_pdf"
  const val CLASS5_CERT_PDF = "class5_cert_pdf"
  const val TESTIMONIAL_PDF = "testimonial_pdf"

  val ALL_KEYS =
    listOf(
      PHOTO_PDF to "ছবির PDF",
      PARENTS_NID_PDF to "বাবা-মায়ের ভোটার আইডির PDF",
      BIRTH_REG_PDF to "শিক্ষার্থীর জন্ম নিবন্ধনের PDF",
      CLASS5_CERT_PDF to "পঞ্চম শ্রেণীর সার্টিফিকেটের PDF",
      TESTIMONIAL_PDF to "প্রত্যয়ন পত্রের PDF",
    )
}

data class PendingAdmissionAttachment(
  val docKey: String,
  val labelBn: String,
  val fileName: String,
  val tempFile: File,
  val sizeBytes: Long,
)

data class StoredAdmissionAttachment(
  val docKey: String,
  val labelBn: String,
  val fileName: String,
  val file: File,
)

data class StoredVideoPickResult(
  val localFileRef: String,
  val fileName: String,
  val sizeBytes: Long,
  val durationLabel: String,
  val thumbnailBase64: String,
  val videoBase64: String,
  val syncedDirectlyToCloud: Boolean,
)

object MediaDocumentHelper {
  private const val MAX_DIMENSION_PX = 320
  private const val MAX_BASE64_LENGTH = 36_000
  private const val MAX_VIDEO_CLOUD_BYTES = 440_000L
  private const val MAX_DOWNLOAD_IMAGE_BYTES = 4 * 1024 * 1024

  fun decodeUriToCompactBase64(context: Context, uri: Uri): String? {
    return runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX)
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
      val decoded =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

      compressBitmapToCompactBase64(decoded)
    }.getOrNull()
  }

  fun compressBitmapToCompactBase64(
    bitmap: Bitmap,
    maxDimensionPx: Int = MAX_DIMENSION_PX,
    maxBase64Length: Int = MAX_BASE64_LENGTH,
  ): String {
    val scaled = scaleDownIfNeeded(bitmap, maxDimensionPx)
    if (scaled !== bitmap) bitmap.recycle()

    var quality = 80
    var encoded = ""
    while (quality >= 25) {
      val baos = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
      encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
      if (encoded.length <= maxBase64Length) break
      quality -= 12
    }
    scaled.recycle()
    return if (encoded.length > maxBase64Length) encoded.take(maxBase64Length) else encoded
  }

  fun isSafePublicHttpsImageUrl(rawUrl: String): Boolean =
    SchoolWebsiteSecurity.isSafePublicHttpsUrl(rawUrl)

  suspend fun downloadHttpsImageAsCompactBase64(rawUrl: String): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanUrl = rawUrl.trim()
        require(isSafePublicHttpsImageUrl(cleanUrl)) {
          "শুধুমাত্র নিরাপদ HTTPS ছবির লিংক অনুমোদিত।"
        }
        val uri = URI(cleanUrl)
        val host = uri.host.orEmpty()
        val addresses = InetAddress.getAllByName(host)
        require(addresses.none { it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress }) {
          "অসুরক্ষিত নেটওয়ার্ক ঠিকানা অনুমোদিত নয়।"
        }

        val conn =
          (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 12_000
            instanceFollowRedirects = false
            requestMethod = "GET"
            setRequestProperty("User-Agent", "UttargramSchoolAndroid/1.0")
          }
        try {
          val code = conn.responseCode
          require(code in 200..299) { "ছবি ডাউনলোড করা যায়নি (HTTP $code)।" }
          val bytes =
            conn.inputStream.use { input ->
              val buffer = ByteArrayOutputStream()
              val chunk = ByteArray(8192)
              var total = 0
              while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                require(total <= MAX_DOWNLOAD_IMAGE_BYTES) { "ছবির আকার ৪ এমবি-এর বেশি।" }
                buffer.write(chunk, 0, read)
              }
              buffer.toByteArray()
            }
          val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
          val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX)
          val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
          val bmp =
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
              ?: error("ওয়েবসাইটের ফাইলটি বৈধ ছবি নয়।")
          compressBitmapToCompactBase64(bmp)
        } finally {
          conn.disconnect()
        }
      }
    }

  fun decodeUriToGalleryBase64(context: Context, uri: Uri): String? {
    return runCatching {
      val maxGalleryDim = 720
      val maxGalleryBase64 = 95_000
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxGalleryDim, maxGalleryDim)
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
      val decoded =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

      compressBitmapToCompactBase64(decoded, maxGalleryDim, maxGalleryBase64)
    }.getOrNull()
  }

  fun decodeBase64ToBitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
      val clean = base64.substringAfter("base64,", base64)
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  suspend fun savePickedVideoToAppStorage(context: Context, uri: Uri): StoredVideoPickResult? =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, "recorded_videos").apply { mkdirs() }
        val displayName = queryDisplayName(context, uri, "class_video.mp4")
        val safeName = "vid_${System.currentTimeMillis()}.mp4"
        val outFile = File(dir, safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: return@runCatching null

        val sizeBytes = outFile.length()
        if (sizeBytes <= 0L) {
          outFile.delete()
          return@runCatching null
        }

        val retriever = MediaMetadataRetriever()
        var durationLabel = ""
        var thumbBase64 = ""
        try {
          retriever.setDataSource(outFile.absolutePath)
          val durationMs =
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
          if (durationMs > 0L) {
            val totalSec = (durationMs / 1000L).toInt()
            val min = totalSec / 60
            val sec = totalSec % 60
            durationLabel = String.format(Locale.US, "%d:%02d মি.", min, sec)
          }
          val frame =
            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
              ?: retriever.getFrameAtTime(0L)
          if (frame != null) {
            thumbBase64 = compressBitmapToCompactBase64(frame, maxDimensionPx = 360, maxBase64Length = 42_000)
          }
        } catch (_: Exception) {
          // Thumbnail/duration extraction is best-effort across codecs
        } finally {
          runCatching { retriever.release() }
        }

        val syncDirectly = sizeBytes <= MAX_VIDEO_CLOUD_BYTES
        val videoBase64 =
          if (syncDirectly) {
            Base64.encodeToString(outFile.readBytes(), Base64.NO_WRAP).take(630_000)
          } else {
            ""
          }

        StoredVideoPickResult(
          localFileRef = "recorded_videos/$safeName",
          fileName = displayName,
          sizeBytes = sizeBytes,
          durationLabel = durationLabel.ifBlank { formatFileSizeLabel(sizeBytes) },
          thumbnailBase64 = thumbBase64,
          videoBase64 = videoBase64,
          syncedDirectlyToCloud = syncDirectly,
        )
      }.getOrNull()
    }

  fun resolvePlayableVideoUri(
    context: Context,
    localFileRef: String,
    videoBase64: String,
    videoUrl: String,
  ): Uri? {
    if (localFileRef.isNotBlank() && !localFileRef.contains("..")) {
      val cleanRel = localFileRef.trimStart('/')
      val videosRoot = File(context.filesDir, "recorded_videos")
      val localFile = File(context.filesDir, cleanRel)
      val insideVideosRoot =
        runCatching {
          localFile.canonicalPath.startsWith(videosRoot.canonicalPath + File.separator)
        }.getOrDefault(false)
      if (insideVideosRoot && localFile.exists() && localFile.length() > 0L) {
        return Uri.fromFile(localFile)
      }
    }
    if (videoBase64.isNotBlank()) {
      val cached =
        runCatching {
          val dir = File(context.cacheDir, "recorded_cache").apply { mkdirs() }
          val target = File(dir, "clip_${videoBase64.hashCode()}.mp4")
          if (!target.exists() || target.length() == 0L) {
            val bytes = Base64.decode(videoBase64, Base64.DEFAULT)
            target.writeBytes(bytes)
          }
          Uri.fromFile(target)
        }.getOrNull()
      if (cached != null) return cached
    }
    if (videoUrl.isNotBlank() && isDirectStreamableMediaUrl(videoUrl)) {
      return Uri.parse(videoUrl.trim())
    }
    return null
  }

  fun isDirectStreamableMediaUrl(rawUrl: String): Boolean {
    if (!SchoolWebsiteSecurity.isSafePublicHttpsUrl(rawUrl)) return false
    val clean = rawUrl.trim().lowercase(Locale.US)
    val pathOnly = clean.substringBefore('?').substringBefore('#')
    return pathOnly.endsWith(".mp4") ||
      pathOnly.endsWith(".m4v") ||
      pathOnly.endsWith(".webm") ||
      pathOnly.endsWith(".3gp") ||
      pathOnly.endsWith(".mkv")
  }

  private fun formatFileSizeLabel(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) String.format(Locale.US, "%.1f MB", kb / 1024.0)
    else "${kb.toInt().coerceAtLeast(1)} KB"
  }

  fun queryDisplayName(context: Context, uri: Uri, fallbackName: String): String {
    val queried =
      runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else {
            null
          }
        }
      }.getOrNull()
    return queried?.takeIf { it.isNotBlank() } ?: fallbackName
  }

  fun saveTempAttachment(
    context: Context,
    uri: Uri,
    docKey: String,
    labelBn: String,
  ): PendingAdmissionAttachment? {
    return runCatching {
      val tempDir = File(context.cacheDir, "pending_admissions").apply { mkdirs() }
      val displayName = queryDisplayName(context, uri, "${docKey}.pdf")
      val ext =
        when {
          displayName.endsWith(".png", ignoreCase = true) -> "png"
          displayName.endsWith(".jpg", ignoreCase = true) ||
            displayName.endsWith(".jpeg", ignoreCase = true) -> "jpg"
          else -> "pdf"
        }
      val outFile = File(tempDir, "${docKey}_${System.currentTimeMillis()}.$ext")
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(outFile).use { output -> input.copyTo(output) }
      } ?: return null
      PendingAdmissionAttachment(
        docKey = docKey,
        labelBn = labelBn,
        fileName = displayName,
        tempFile = outFile,
        sizeBytes = outFile.length(),
      )
    }.getOrNull()
  }

  fun commitAdmissionAttachments(
    context: Context,
    appId: String,
    pending: Map<String, PendingAdmissionAttachment>,
  ) {
    if (pending.isEmpty()) return
    val targetDir = File(context.filesDir, "admissions/$appId").apply { mkdirs() }
    pending.values.forEach { att ->
      if (!att.tempFile.exists()) return@forEach
      val ext = att.tempFile.extension.ifBlank { "pdf" }
      val destFile = File(targetDir, "${att.docKey}.$ext")
      runCatching {
        att.tempFile.copyTo(destFile, overwrite = true)
        File(targetDir, "${att.docKey}.name").writeText(att.fileName)
      }
    }
  }

  fun loadAdmissionAttachmentFiles(
    context: Context,
    appId: String,
  ): List<StoredAdmissionAttachment> {
    val dir = File(context.filesDir, "admissions/$appId")
    if (!dir.exists() || !dir.isDirectory) return emptyList()
    return AdmissionDocKeys.ALL_KEYS.mapNotNull { (key, labelBn) ->
      val matchingFile =
        listOf("pdf", "jpg", "png")
          .map { File(dir, "$key.$it") }
          .firstOrNull { it.exists() && it.length() > 0L }
          ?: return@mapNotNull null
      val nameFile = File(dir, "$key.name")
      val displayName =
        if (nameFile.exists()) nameFile.readText().trim().ifBlank { matchingFile.name }
        else matchingFile.name
      StoredAdmissionAttachment(
        docKey = key,
        labelBn = labelBn,
        fileName = displayName,
        file = matchingFile,
      )
    }
  }

  private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
      val halfHeight = height / 2
      val halfWidth = width / 2
      while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
        inSampleSize *= 2
      }
    }
    return inSampleSize.coerceAtLeast(1)
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = minOf(maxDim.toFloat() / w.toFloat(), maxDim.toFloat() / h.toFloat())
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}
