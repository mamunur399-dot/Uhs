package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.model.PadState
import com.example.model.SignatureMode
import com.example.model.formatBnDate
import java.io.ByteArrayOutputStream
import kotlin.math.max

object PdfExporter {
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    fun buildPdfBytes(context: Context, state: PadState): ByteArray {
        val doc = PdfDocument()
        try {
            renderIntoPdfDocument(context, state, doc)
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    fun renderIntoPdfDocument(context: Context, state: PadState, doc: PdfDocument) {
        val baseTypeface = SealAndImageHelper.loadNotoSerifTypeface(context)
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val uiTypeface = SealAndImageHelper.loadHindSiliguriTypeface(context)
        val uiBoldTypeface = Typeface.create(uiTypeface, Typeface.BOLD)

        val marginX = 39f
        val marginTop = 34f
        val marginBottom = 38f
        val contentWidth = A4_WIDTH_PT - marginX * 2f

        val watermarkBitmap =
            if (state.showWatermark) BitmapFactory.decodeResource(context.resources, R.drawable.school_logo)
            else null
        val watermarkPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 22 }

        fun drawWatermarkOnPage(targetCanvas: Canvas) {
            val wm = watermarkBitmap ?: return
            val wmSize = 250f
            val cx = A4_WIDTH_PT / 2f
            val cy = A4_HEIGHT_PT / 2f
            val wmRect = RectF(cx - wmSize / 2f, cy - wmSize / 2f, cx + wmSize / 2f, cy + wmSize / 2f)
            targetCanvas.drawBitmap(wm, null, wmRect, watermarkPaint)
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create())
        var canvas = page.canvas
        drawWatermarkOnPage(canvas)
        var y = marginTop

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > A4_HEIGHT_PT - marginBottom) {
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create())
                canvas = page.canvas
                drawWatermarkOnPage(canvas)
                y = marginTop
            }
        }

        // 1. Centered Bismillah & Office Title
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 10.5f
            typeface = boldTypeface
        }
        if (state.bismillah.isNotBlank()) {
            y = drawStaticText(canvas, state.bismillah.trim(), bismillahPaint, marginX, y, contentWidth, Layout.Alignment.ALIGN_CENTER, 1.25f)
            y += 2f
        }

        val officePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#991B1B")
            textSize = 11f
            typeface = boldTypeface
        }
        if (state.officeTitle.isNotBlank()) {
            y = drawStaticText(canvas, state.officeTitle.trim(), officePaint, marginX, y, contentWidth, Layout.Alignment.ALIGN_CENTER, 1.25f)
            y += 6f
        }

        // 2. Symmetrical 3-column crest header
        val logoColW = 62f
        val centerColW = contentWidth - logoColW * 2f
        val headerStartY = y
        val schoolNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C81")
            textSize = 18f
            typeface = boldTypeface
        }
        val schoolAddrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            typeface = baseTypeface
        }
        val schoolMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C81")
            textSize = 9f
            typeface = uiBoldTypeface
        }

        var centerY = headerStartY
        val centerX = marginX + logoColW
        if (state.schoolName.isNotBlank()) {
            centerY = drawStaticText(canvas, state.schoolName.trim(), schoolNamePaint, centerX, centerY, centerColW, Layout.Alignment.ALIGN_CENTER, 1.18f)
            centerY += 2f
        }
        if (state.schoolAddr.isNotBlank()) {
            centerY = drawStaticText(canvas, state.schoolAddr.trim(), schoolAddrPaint, centerX, centerY, centerColW, Layout.Alignment.ALIGN_CENTER, 1.25f)
            centerY += 2f
        }
        if (state.schoolMeta.isNotBlank()) {
            centerY = drawStaticText(canvas, state.schoolMeta.trim(), schoolMetaPaint, centerX, centerY, centerColW, Layout.Alignment.ALIGN_CENTER, 1.25f)
        }

        val logoSize = 55f
        val headerHeight = max(logoSize, centerY - headerStartY)
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.school_logo)
        if (logoBitmap != null) {
            val logoTop = headerStartY + (headerHeight - logoSize) / 2f
            val destRect = RectF(marginX + (logoColW - logoSize) / 2f, logoTop, marginX + (logoColW + logoSize) / 2f, logoTop + logoSize)
            canvas.drawBitmap(logoBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        y = headerStartY + headerHeight + 8f

        // Double navy divider line
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4C81")
            strokeWidth = 2f
        }
        canvas.drawLine(marginX, y, marginX + contentWidth, y, dividerPaint)
        dividerPaint.strokeWidth = 0.85f
        canvas.drawLine(marginX, y + 3.5f, marginX + contentWidth, y + 3.5f, dividerPaint)
        y += 14f

        // 3. Reference & Date Row
        val refTrim = state.refNo.trim()
        val dateTrim = state.docDate.trim()
        if (refTrim.isNotEmpty() || dateTrim.isNotEmpty()) {
            val metaRowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10f
                typeface = baseTypeface
            }
            val metaBoldPaint = TextPaint(metaRowPaint).apply {
                typeface = boldTypeface
            }
            var rowBottom = y
            if (refTrim.isNotEmpty()) {
                val refLayout = buildLayout("স্মারক নং: $refTrim", metaBoldPaint, (contentWidth * 0.56f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                canvas.save()
                canvas.translate(marginX, y)
                refLayout.draw(canvas)
                canvas.restore()
                rowBottom = max(rowBottom, y + refLayout.height)
            }
            if (dateTrim.isNotEmpty()) {
                val dateLayout = buildLayout("তারিখ: ${formatBnDate(dateTrim)}", metaBoldPaint, (contentWidth * 0.42f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                canvas.save()
                canvas.translate(marginX + contentWidth * 0.58f, y)
                dateLayout.draw(canvas)
                canvas.restore()
                rowBottom = max(rowBottom, y + dateLayout.height)
            }
            y = rowBottom + 10f
        }

        // 4. Optional Pad Type Badge
        if (state.showPadType && state.padType.trim().isNotEmpty()) {
            val badgeText = state.padType.trim()
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F4C81")
                textSize = 9.5f
                typeface = uiBoldTypeface
            }
            val textWidth = badgePaint.measureText(badgeText)
            val pillW = textWidth + 24f
            val pillH = 20f
            val pillLeft = marginX + (contentWidth - pillW) / 2f
            val pillRect = RectF(pillLeft, y, pillLeft + pillW, y + pillH)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F0F7FF")
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F4C81")
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, fillPaint)
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, borderPaint)
            val fm = badgePaint.fontMetrics
            val textY = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
            badgePaint.textAlign = Paint.Align.CENTER
            canvas.drawText(badgeText, pillRect.centerX(), textY, badgePaint)
            y += pillH + 10f
        }

        // 5. Optional Underlined Title
        if (state.title.trim().isNotEmpty()) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 13.5f
                typeface = boldTypeface
                isUnderlineText = true
            }
            val layout = buildLayout(state.title.trim(), titlePaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER, 1.3f)
            ensureSpace(layout.height + 10f)
            canvas.save()
            canvas.translate(marginX, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        // 6. Optional Subject
        if (state.subject.trim().isNotEmpty()) {
            val subjPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 11f
                typeface = boldTypeface
            }
            val layout = buildLayout("বিষয়: ${state.subject.trim()}", subjPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, 1.35f)
            ensureSpace(layout.height + 10f)
            canvas.save()
            canvas.translate(marginX, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 9f
        }

        // 7. Optional Recipient
        if (state.recipient.trim().isNotEmpty()) {
            val recPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
                typeface = baseTypeface
            }
            val layout = buildLayout(state.recipient.trim(), recPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, 1.45f)
            ensureSpace(layout.height + 10f)
            canvas.save()
            canvas.translate(marginX, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 9f
        }

        // 8. Body paragraphs
        if (state.body.isNotEmpty()) {
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 11f
                typeface = baseTypeface
            }
            val paragraphs = state.body.split("\n")
            for (para in paragraphs) {
                if (para.isBlank()) {
                    y += 8f
                    continue
                }
                val layout = buildLayout(para, bodyPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, 1.6f)
                ensureSpace(layout.height + 6f)
                canvas.save()
                canvas.translate(marginX, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 6f
            }
            y += 6f
        }

        // 9. Optional Table
        if (state.includeTable && state.table.columns.isNotEmpty()) {
            val colCount = state.table.columns.size
            val colW = contentWidth / colCount
            val cellPadH = 6f
            val cellPadV = 5f
            val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F4C81")
                textSize = 9.5f
                typeface = uiBoldTypeface
            }
            val tdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
                typeface = baseTypeface
            }
            val headerFill = Paint().apply {
                color = Color.parseColor("#F1F5F9")
                style = Paint.Style.FILL
            }
            val borderPaint = Paint().apply {
                color = Color.parseColor("#475569")
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
            }

            fun drawTableRow(cells: List<String>, isHeader: Boolean) {
                val cellTextW = (colW - cellPadH * 2f).toInt().coerceAtLeast(10)
                val paintToUse = if (isHeader) thPaint else tdPaint
                val layouts = (0 until colCount).map { idx ->
                    buildLayout(cells.getOrElse(idx) { "" }, paintToUse, cellTextW, Layout.Alignment.ALIGN_NORMAL, 1.25f)
                }
                val rowH = (layouts.maxOfOrNull { it.height } ?: 12) + cellPadV * 2f
                ensureSpace(rowH + 4f)
                for (i in 0 until colCount) {
                    val left = marginX + i * colW
                    val rect = RectF(left, y, left + colW, y + rowH)
                    if (isHeader) {
                        canvas.drawRect(rect, headerFill)
                    }
                    canvas.drawRect(rect, borderPaint)
                    canvas.save()
                    canvas.translate(left + cellPadH, y + cellPadV)
                    layouts[i].draw(canvas)
                    canvas.restore()
                }
                y += rowH
            }

            drawTableRow(state.table.columns, isHeader = true)
            for (row in state.table.rows) {
                drawTableRow(row, isHeader = false)
            }
            y += 14f
        }

        // 10. Footer: Seal & Head Teacher Signature
        val footerBlockHeight = 115f
        ensureSpace(footerBlockHeight)
        val footerBottomY = max(y + footerBlockHeight, A4_HEIGHT_PT - marginBottom - 16f)

        // Left: Seal
        if (state.showSeal) {
            val sealBitmap = SealAndImageHelper.renderSealBitmap(context, state, sizePx = 360)
            if (sealBitmap != null) {
                val sealSize = 96f
                val sealCenterX = marginX + 82f
                val sealTop = footerBottomY - sealSize - 4f
                val dst = RectF(sealCenterX - sealSize / 2f, sealTop, sealCenterX + sealSize / 2f, sealTop + sealSize)
                canvas.drawBitmap(sealBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }

        // Right: Signature
        if (state.showSig) {
            val sigBoxW = 166f
            val sigBoxLeft = marginX + contentWidth - sigBoxW
            val sigCenterX = sigBoxLeft + sigBoxW / 2f

            val sigNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10.5f
                typeface = boldTypeface
            }
            val sigRolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10f
                typeface = boldTypeface
            }
            val sigOrgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9.5f
                typeface = baseTypeface
            }

            val nameL = buildLayout(state.sigName, sigNamePaint, sigBoxW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.2f)
            val roleL = buildLayout(state.sigRole, sigRolePaint, sigBoxW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.2f)
            val orgL = buildLayout(state.sigOrg, sigOrgPaint, sigBoxW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.2f)

            val textBlockH = nameL.height + roleL.height + orgL.height + 8f
            val lineY = footerBottomY - textBlockH

            // Signature image above line if drawn or uploaded
            if ((state.sigMode == SignatureMode.DRAW || state.sigMode == SignatureMode.UPLOAD) && !state.sigImagePath.isNullOrBlank()) {
                val sigBmp = SealAndImageHelper.loadDecryptedBitmap(state.sigImagePath)
                if (sigBmp != null) {
                    val maxImgW = 132f
                    val maxImgH = 44f
                    val ratio = minOf(maxImgW / sigBmp.width.coerceAtLeast(1), maxImgH / sigBmp.height.coerceAtLeast(1))
                    val drawW = sigBmp.width * ratio
                    val drawH = sigBmp.height * ratio
                    val imgRect = RectF(sigCenterX - drawW / 2f, lineY - drawH - 4f, sigCenterX + drawW / 2f, lineY - 4f)
                    canvas.drawBitmap(sigBmp, null, imgRect, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            }

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                strokeWidth = 1.1f
            }
            canvas.drawLine(sigBoxLeft, lineY, sigBoxLeft + sigBoxW, lineY, linePaint)

            var ty = lineY + 4f
            canvas.save()
            canvas.translate(sigBoxLeft, ty)
            nameL.draw(canvas)
            canvas.restore()
            ty += nameL.height + 1f

            canvas.save()
            canvas.translate(sigBoxLeft, ty)
            roleL.draw(canvas)
            canvas.restore()
            ty += roleL.height + 1f

            canvas.save()
            canvas.translate(sigBoxLeft, ty)
            orgL.draw(canvas)
            canvas.restore()
        }

        doc.finishPage(page)
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        spacingMult: Float = 1.25f
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(alignment)
            .setLineSpacing(0f, spacingMult)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float,
        alignment: Layout.Alignment,
        spacingMult: Float
    ): Float {
        val layout = buildLayout(text, paint, width.toInt(), alignment, spacingMult)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }
}
