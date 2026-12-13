package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.PadState
import com.example.model.SealMode
import com.example.security.CryptoVault
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.ceil

object SealAndImageHelper {

    fun loadHindSiliguriTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
    }

    fun loadNotoSerifTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.noto_serif_bengali) ?: Typeface.SERIF
    }

    fun decodeImageFromUriAndSave(context: Context, uri: Uri, prefix: String, maxSizePx: Int = 720): String? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxSizePx || bounds.outHeight / sampleSize > maxSizePx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            saveBitmapToAppFiles(context, decoded, prefix)
        }.getOrNull()
    }

    fun saveBitmapToAppFiles(context: Context, bitmap: Bitmap, prefix: String): String {
        val dir = File(context.filesDir, "pad_assets").apply { mkdirs() }
        val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "${safePrefix}_${UUID.randomUUID()}.enc")
        val pngBytes = bitmapToPngBytes(bitmap)
        val encrypted = CryptoVault.encryptBytes(pngBytes)
        file.writeBytes(encrypted)
        return file.absolutePath
    }

    fun loadDecryptedBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            if (file.name.endsWith(".enc")) {
                val plainBytes = CryptoVault.decryptBytes(file.readBytes())
                BitmapFactory.decodeByteArray(plainBytes, 0, plainBytes.size)
            } else {
                BitmapFactory.decodeFile(file.absolutePath)
            }
        }.getOrNull()
    }

    fun renderSignatureStrokesToBitmap(
        strokes: List<List<Offset>>,
        canvasWidth: Float,
        canvasHeight: Float
    ): Bitmap? {
        if (strokes.isEmpty() || canvasWidth <= 1f || canvasHeight <= 1f) return null
        val outW = 640
        val outH = 200
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scaleX = outW / canvasWidth
        val scaleY = outH / canvasHeight
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (stroke in strokes) {
            if (stroke.isEmpty()) continue
            val path = Path()
            path.moveTo(stroke.first().x * scaleX, stroke.first().y * scaleY)
            if (stroke.size == 1) {
                path.lineTo(stroke.first().x * scaleX + 0.5f, stroke.first().y * scaleY + 0.5f)
            } else {
                for (i in 1 until stroke.size) {
                    path.lineTo(stroke[i].x * scaleX, stroke[i].y * scaleY)
                }
            }
            canvas.drawPath(path, paint)
        }
        return bitmap
    }

    fun renderSealBitmap(context: Context, state: PadState, sizePx: Int = 360): Bitmap? {
        if (!state.showSeal) return null
        if (state.sealMode == SealMode.UPLOAD) {
            return loadDecryptedBitmap(state.sealImagePath)
        }

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inkColor = runCatching { Color.parseColor(state.sealColorHex) }
            .getOrDefault(Color.parseColor("#1E3A8A"))
        val typeface = Typeface.create(loadHindSiliguriTypeface(context), Typeface.BOLD)
        val scale = sizePx / 180f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.STROKE
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
        }

        if (state.sealMode == SealMode.ROUND) {
            val cx = sizePx / 2f
            val cy = sizePx / 2f

            strokePaint.strokeWidth = 2.6f * scale
            canvas.drawCircle(cx, cy, 74f * scale, strokePaint)

            strokePaint.strokeWidth = 1.2f * scale
            canvas.drawCircle(cx, cy, 68f * scale, strokePaint)
            canvas.drawCircle(cx, cy, 42f * scale, strokePaint)

            textPaint.textSize = 12f * scale
            drawCenteredText(canvas, state.sealTop.ifBlank { "প্রধান শিক্ষক" }, cx, cy - 54f * scale, textPaint)

            textPaint.textSize = 11f * scale
            val mid = state.sealMid.trim()
            val words = if (mid.isEmpty()) emptyList() else mid.split(Regex("\\s+"))
            if (words.size > 2) {
                val half = ceil(words.size / 2.0).toInt()
                drawCenteredText(canvas, words.take(half).joinToString(" "), cx, cy - 8f * scale, textPaint)
                drawCenteredText(canvas, words.drop(half).joinToString(" "), cx, cy + 8f * scale, textPaint)
            } else {
                drawCenteredText(canvas, mid, cx, cy, textPaint)
            }

            textPaint.textSize = 11f * scale
            drawCenteredText(canvas, state.sealBot.ifBlank { "মহাদেবপুর, নওগাঁ" }, cx, cy + 54f * scale, textPaint)
        } else {
            val rectOuter = RectF(8f * scale, 36f * scale, (180f - 8f) * scale, (36f + 94f) * scale)
            val rectInner = RectF(12f * scale, 40f * scale, (180f - 12f) * scale, (40f + 86f) * scale)

            strokePaint.strokeWidth = 2.4f * scale
            canvas.drawRect(rectOuter, strokePaint)

            strokePaint.strokeWidth = 1.0f * scale
            canvas.drawRect(rectInner, strokePaint)

            val cx = sizePx / 2f
            textPaint.textSize = 13f * scale
            drawCenteredText(canvas, state.sealTop.ifBlank { "প্রধান শিক্ষক" }, cx, 60f * scale, textPaint)

            textPaint.textSize = 11.5f * scale
            drawCenteredText(
                canvas,
                state.sealMid.ifBlank { "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়" },
                cx,
                83f * scale,
                textPaint
            )

            textPaint.textSize = 11f * scale
            drawCenteredText(canvas, state.sealBot.ifBlank { "মহাদেবপুর, নওগাঁ" }, cx, 106f * scale, textPaint)
        }
        return bitmap
    }

    private fun drawCenteredText(canvas: Canvas, text: String, cx: Float, cy: Float, paint: Paint) {
        val fm = paint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, cx, baseline, paint)
    }

    fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    fun loadLogoPngBytes(context: Context): ByteArray? {
        val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.school_logo) ?: return null
        return bitmapToPngBytes(bmp)
    }
}
