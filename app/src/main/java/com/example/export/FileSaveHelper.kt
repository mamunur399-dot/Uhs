package com.example.export

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.security.SchoolWebsiteSecurity
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExportedFileResult(
    val fileName: String,
    val mimeType: String,
    val shareUri: Uri,
    val savedLocationLabel: String,
    val bytes: ByteArray
)

data class ExportedApkResult(
    val fileName: String,
    val cacheFile: File,
    val shareUri: Uri,
    val savedLocationLabel: String,
    val sizeBytes: Long
)

object FileSaveHelper {

    const val MIME_APK = "application/vnd.android.package-archive"

    private fun sanitizeFileName(rawName: String): String {
        val leaf = rawName.substringAfterLast('/').substringAfterLast('\\')
        val safe = leaf.replace(Regex("[^\\u0980-\\u09FFa-zA-Z0-9._-]"), "_")
            .replace("..", "_")
            .trim('_', '.')
        return safe.ifBlank { "uttargram_pad.pdf" }
    }

    suspend fun saveExportedFile(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): ExportedFileResult = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(fileName)
        val exportCacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cacheFile = File(exportCacheDir, safeName)
        val baseCanonical = exportCacheDir.canonicalPath
        require(cacheFile.canonicalPath.startsWith(baseCanonical + File.separator)) {
            "Confined export path violation"
        }
        FileOutputStream(cacheFile).use { it.write(bytes) }

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        var locationLabel = "অ্যাপ এক্সপোর্ট ফোল্ডার (শেয়ার বা অন্যত্র সেভ করুন)"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val savedToDownloads = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UttargramPad")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        out.write(bytes)
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (savedToDownloads) {
                locationLabel = "Downloads/UttargramPad/$safeName"
            }
        } else {
            val appExternal = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            if (appExternal != null) {
                val dest = File(appExternal, safeName)
                if (dest.canonicalPath.startsWith(appExternal.canonicalPath + File.separator)) {
                    FileOutputStream(dest).use { it.write(bytes) }
                    locationLabel = dest.name
                }
            }
        }

        ExportedFileResult(
            fileName = safeName,
            mimeType = mimeType,
            shareUri = shareUri,
            savedLocationLabel = locationLabel,
            bytes = bytes
        )
    }

    suspend fun exportInstalledApk(
        context: Context,
        versionName: String
    ): Result<ExportedApkResult> = withContext(Dispatchers.IO) {
        runCatching {
            val sourcePath = context.applicationInfo.publicSourceDir ?: context.applicationInfo.sourceDir
            val sourceFile = File(sourcePath)
            require(sourceFile.exists() && sourceFile.canRead()) {
                "এই ডিভাইসে অ্যাপের APK ফাইলটি পড়া যায়নি।"
            }
            val safeVersion = versionName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "1.0" }
            val safeName = sanitizeFileName("Uttargram_School_v$safeVersion.apk")
            val exportCacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cacheFile = File(exportCacheDir, safeName)
            val baseCanonical = exportCacheDir.canonicalPath
            require(cacheFile.canonicalPath.startsWith(baseCanonical + File.separator)) {
                "Confined export path violation"
            }

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            var locationLabel = "অ্যাপ ক্যাশ (নিচের বাটনে শেয়ার বা ফোল্ডারে সেভ করুন)"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val savedToDownloads = runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, MIME_APK)
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/UttargramSchool")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (itemUri != null) {
                        resolver.openOutputStream(itemUri)?.use { out ->
                            FileInputStream(cacheFile).use { input ->
                                input.copyTo(out, bufferSize = 64 * 1024)
                            }
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(itemUri, values, null, null)
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)
                if (savedToDownloads) {
                    locationLabel = "Downloads/UttargramSchool/$safeName"
                }
            } else {
                val appExternal = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (appExternal != null) {
                    val dest = File(appExternal, safeName)
                    if (dest.canonicalPath.startsWith(appExternal.canonicalPath + File.separator)) {
                        FileInputStream(cacheFile).use { input ->
                            FileOutputStream(dest).use { out ->
                                input.copyTo(out, bufferSize = 64 * 1024)
                            }
                        }
                        locationLabel = "App Downloads/${dest.name}"
                    }
                }
            }

            ExportedApkResult(
                fileName = safeName,
                cacheFile = cacheFile,
                shareUri = shareUri,
                savedLocationLabel = locationLabel,
                sizeBytes = cacheFile.length()
            )
        }
    }

    fun isDirectApkDownloadUrl(url: String): Boolean {
        val clean = url.trim().lowercase()
        if (!clean.startsWith("https://")) return false
        return clean.contains(".apk") ||
            clean.contains("/releases/download/") ||
            clean.contains("export=download") ||
            clean.contains("download=1")
    }

    fun enqueueHttpsFileDownload(
        context: Context,
        url: String,
        suggestedFileName: String? = null,
        mimeType: String? = null,
        onFeedback: (String) -> Unit
    ): Boolean {
        if (!SchoolWebsiteSecurity.isSafePublicHttpsUrl(url)) {
            onFeedback("শুধুমাত্র বৈধ নিরাপদ https:// ডাউনলোড লিংক অনুমোদিত।")
            return false
        }
        return runCatching {
            val uri = Uri.parse(url.trim())
            val rawName = suggestedFileName?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.takeIf { it.isNotBlank() }
                ?: if (isDirectApkDownloadUrl(url)) "Uttargram_School_Update.apk" else "uttargram_file"
            val safeName = sanitizeFileName(rawName)
            val resolvedMime = mimeType ?: if (safeName.endsWith(".apk", ignoreCase = true)) MIME_APK else "application/octet-stream"
            val request = DownloadManager.Request(uri).apply {
                setTitle(safeName)
                setDescription("উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয় — ফাইল ডাউনলোড হচ্ছে")
                setMimeType(resolvedMime)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            if (dm != null) {
                dm.enqueue(request)
                onFeedback("ডাউনলোড শুরু হয়েছে: Downloads/$safeName (নোটিফিকেশন বার দেখুন)।")
                true
            } else {
                false
            }
        }.getOrElse {
            false
        }
    }

    fun cleanExportCache(context: Context): Int {
        val exportCacheDir = File(context.cacheDir, "exports")
        if (!exportCacheDir.exists()) return 0
        var count = 0
        exportCacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.delete()) count++
        }
        return count
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            }
            true
        }.getOrDefault(false)
    }

    fun copyFileToUri(context: Context, sourceFile: File, destUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            }
            true
        }.getOrDefault(false)
    }

    fun openFileIntent(result: ExportedFileResult): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(result.shareUri, result.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareFileIntent(result: ExportedFileResult): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, result.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, result.fileName)
    }

    fun shareApkIntent(result: ExportedApkResult): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_APK
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, result.fileName)
            putExtra(Intent.EXTRA_TEXT, "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয় অফিসিয়াল অ্যান্ড্রয়েড অ্যাপ (${result.fileName})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "APK শেয়ার করুন: ${result.fileName}")
    }
}
