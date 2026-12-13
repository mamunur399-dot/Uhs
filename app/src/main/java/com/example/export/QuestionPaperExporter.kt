package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.data.LiveQuizSession
import com.example.model.BuiltQuestion
import com.example.model.PaperOrientation
import com.example.model.QuestionBuilderDefaults
import com.example.model.QuestionPaperMeta
import com.example.model.QuestionTableData
import com.example.model.QuestionType
import com.example.security.CryptoVault
import com.example.security.SchoolOfficialInfo
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.ceil
import kotlin.math.max

data class QuestionPdfRenderResult(
  val bytes: ByteArray,
  val questionPages: Int,
  val totalPages: Int,
  val appliedColumns: Int,
)

data class QuestionPdfLayoutPlan(
  val questionPages: Int,
  val answerKeyPages: Int,
  val totalPages: Int,
  val appliedColumns: Int,
  val bodySizePt: Float,
  internal val config: QuestionPaperExporter.PdfLayoutConfig,
)

object QuestionPaperExporter {

  private const val A4_WIDTH_PT = 595
  private const val A4_HEIGHT_PT = 842

  data class PdfLayoutConfig(
    val cols: Int,
    val bodySize: Float,
    val sectionSize: Float,
    val lineSpacing: Float,
    val itemGap: Float,
    val subItemGap: Float,
    val marginX: Float,
    val marginTop: Float,
    val marginBottom: Float,
    val colGap: Float,
    val compactHeader: Boolean,
  )

  fun buildQuestionPaperPdfBytes(
    context: Context,
    meta: QuestionPaperMeta,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
  ): ByteArray {
    return buildQuestionPaperPdfWithMetrics(
      context = context,
      meta = meta,
      questions = questions,
      includeAnswerKey = includeAnswerKey,
    ).bytes
  }

  fun buildQuestionPaperPdfWithMetrics(
    context: Context,
    meta: QuestionPaperMeta,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
  ): QuestionPdfRenderResult {
    return buildPdfInternal(
      context = context,
      institution = meta.institution.ifBlank { SchoolOfficialInfo.NAME_BN },
      examTitle = meta.examName.ifBlank { "বার্ষিক পরীক্ষা - ২০২৬" },
      subLine = "শ্রেণি: ${meta.className}  |  বিষয়: ${meta.subject}",
      timeLine = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(meta.time)}",
      marksLine = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(meta.fullMarks)}",
      questions = questions,
      includeAnswerKey = includeAnswerKey,
      orientation = meta.orientation,
      paperColumns = meta.paperColumns,
    )
  }

  fun buildLiveQuizPdfBytes(
    context: Context,
    session: LiveQuizSession,
    questions: List<BuiltQuestion>,
  ): ByteArray {
    val autoCols = if (questions.size >= 16) 2 else 1
    return buildPdfInternal(
      context = context,
      institution = SchoolOfficialInfo.NAME_BN,
      examTitle = "লাইভ ক্লাস মূল্যায়ন — রুম: ${session.roomCode}",
      subLine = "${session.subjectLine}  |  টপিক: ${session.topic}",
      timeLine = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(session.durationMinutes.toInt())} মিনিট",
      marksLine = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(questions.size)}",
      questions = questions,
      includeAnswerKey = false,
      orientation = PaperOrientation.PORTRAIT,
      paperColumns = autoCols,
    ).bytes
  }

  fun buildQuestionPaperDocxBytes(
    context: Context,
    meta: QuestionPaperMeta,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
  ): ByteArray {
    return buildDocxInternal(
      institution = meta.institution.ifBlank { SchoolOfficialInfo.NAME_BN },
      examTitle = meta.examName.ifBlank { "বার্ষিক পরীক্ষা - ২০২৬" },
      subLine = "শ্রেণি: ${meta.className}  |  বিষয়: ${meta.subject}",
      timeLine = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(meta.time)}",
      marksLine = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(meta.fullMarks)}",
      questions = questions,
      includeAnswerKey = includeAnswerKey,
      orientation = meta.orientation,
      paperColumns = meta.paperColumns,
    )
  }

  fun buildLiveQuizDocxBytes(
    context: Context,
    session: LiveQuizSession,
    questions: List<BuiltQuestion>,
  ): ByteArray {
    return buildDocxInternal(
      institution = SchoolOfficialInfo.NAME_BN,
      examTitle = "লাইভ ক্লাস মূল্যায়ন — রুম: ${session.roomCode}",
      subLine = "${session.subjectLine}  |  টপিক: ${session.topic}",
      timeLine = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(session.durationMinutes.toInt())} মিনিট",
      marksLine = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(questions.size)}",
      questions = questions,
      includeAnswerKey = false,
      orientation = PaperOrientation.PORTRAIT,
      paperColumns = if (questions.size >= 16) 2 else 1,
    )
  }

  fun printQuestionPaperPdf(
    context: Context,
    jobName: String,
    pdfBytes: ByteArray,
    orientation: PaperOrientation = PaperOrientation.PORTRAIT,
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: android.os.Bundle?,
      ) {
        if (cancellationSignal?.isCanceled == true) {
          callback?.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder("Uttargram_Question_Paper.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .build()
        callback?.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?,
      ) {
        if (cancellationSignal?.isCanceled == true || destination == null) {
          callback?.onWriteCancelled()
          return
        }
        try {
          FileOutputStream(destination.fileDescriptor).use { out ->
            out.write(pdfBytes)
          }
          callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback?.onWriteFailed(e.message)
        }
      }
    }
    val mediaSize =
      if (orientation == PaperOrientation.LANDSCAPE) PrintAttributes.MediaSize.ISO_A4.asLandscape()
      else PrintAttributes.MediaSize.ISO_A4
    printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(mediaSize).build())
  }

  fun planQuestionPaperPdfLayout(
    context: Context,
    meta: QuestionPaperMeta,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
  ): QuestionPdfLayoutPlan {
    return planPdfLayoutInternal(
      context = context,
      institution = meta.institution.ifBlank { SchoolOfficialInfo.NAME_BN },
      examTitle = meta.examName.ifBlank { "বার্ষিক পরীক্ষা - ২০২৬" },
      subLine = "শ্রেণি: ${meta.className}  |  বিষয়: ${meta.subject}",
      timeLine = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(meta.time)}",
      marksLine = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(meta.fullMarks)}",
      questions = questions,
      includeAnswerKey = includeAnswerKey,
      orientation = meta.orientation,
      paperColumns = meta.paperColumns,
    )
  }

  private fun planPdfLayoutInternal(
    context: Context,
    institution: String,
    examTitle: String,
    subLine: String,
    timeLine: String,
    marksLine: String,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
    orientation: PaperOrientation,
    paperColumns: Int,
  ): QuestionPdfLayoutPlan {
    val baseTypeface = SealAndImageHelper.loadHindSiliguriTypeface(context)
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
    val serifTypeface = SealAndImageHelper.loadNotoSerifTypeface(context)
    val serifBold = Typeface.create(serifTypeface, Typeface.BOLD)

    val pageW = if (orientation == PaperOrientation.LANDSCAPE) A4_HEIGHT_PT else A4_WIDTH_PT
    val pageH = if (orientation == PaperOrientation.LANDSCAPE) A4_WIDTH_PT else A4_HEIGHT_PT
    val requestedCols = paperColumns.coerceIn(1, 3)

    val cqList = questions.filter { it.type == QuestionType.CQ }
    val mcqList = questions.filter { it.type == QuestionType.MCQ }
    val hasSeparateAnswerPage = includeAnswerKey && mcqList.isNotEmpty()

    val targetQuestionMaxPages = when {
      cqList.isEmpty() && mcqList.isNotEmpty() -> 1
      orientation == PaperOrientation.LANDSCAPE -> 4
      else -> 2
    }

    val logoBmp = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.school_logo) }.getOrNull()

    fun measureHeaderHeight(cfg: PdfLayoutConfig): Float {
      val contentW = pageW - cfg.marginX * 2f
      val titleSize = if (cfg.compactHeader) 13.5f else 16.0f
      val examSize = if (cfg.compactHeader) 10.8f else 12.6f
      val subSize = if (cfg.compactHeader) 8.8f else 10.2f
      val metaSize = if (cfg.compactHeader) 8.8f else 10.2f

      val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = titleSize; typeface = serifBold }
      val ePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = examSize; typeface = boldTypeface }
      val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = subSize; typeface = baseTypeface }
      val mPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = metaSize; typeface = boldTypeface }

      val logoColW = if (logoBmp != null) (if (cfg.compactHeader) 36f else 44f) else 0f
      val centerW = (contentW - logoColW * 2f).coerceAtLeast(100f)

      var cy = cfg.marginTop
      cy += buildLayout(institution, tPaint, centerW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.12f).height + 1.5f
      cy += buildLayout(examTitle, ePaint, centerW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.12f).height + 1.5f
      cy += buildLayout(subLine, sPaint, centerW.toInt(), Layout.Alignment.ALIGN_CENTER, 1.12f).height

      val minLogoH = if (logoBmp != null) (if (cfg.compactHeader) 34f else 42f) else 0f
      var y = max(cfg.marginTop + minLogoH, cy) + (if (cfg.compactHeader) 4f else 7f)
      y += 4f
      val tH = buildLayout(timeLine, mPaint, (contentW / 2f).toInt(), Layout.Alignment.ALIGN_NORMAL, 1.12f).height
      val mH = buildLayout(marksLine, mPaint, (contentW / 2f).toInt(), Layout.Alignment.ALIGN_OPPOSITE, 1.12f).height
      y += max(tH, mH) + (if (cfg.compactHeader) 4f else 6f)
      y += if (cfg.compactHeader) 7f else 11f
      return y
    }

    fun measureTableHeight(table: QuestionTableData, colWidth: Float, bodySize: Float): Float {
      val tCols = table.headers.size.coerceAtLeast(1)
      val tblW = colWidth - 6f
      val cellW = tblW / tCols
      val padH = 3.5f
      val padV = 3f
      val cellTextW = (cellW - padH * 2f).toInt().coerceAtLeast(12)
      val tblHdrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = (bodySize - 0.6f).coerceAtLeast(6.5f); typeface = boldTypeface }
      val tblCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = (bodySize - 0.6f).coerceAtLeast(6.5f); typeface = baseTypeface }
      val headerRowH = (table.headers.maxOfOrNull { h ->
        buildLayout(h.ifBlank { " " }, tblHdrPaint, cellTextW, Layout.Alignment.ALIGN_CENTER, 1.1f).height
      } ?: 10) + padV * 2f
      var h = headerRowH
      table.rows.forEach { row ->
        val rH = ((0 until tCols).maxOfOrNull { cIdx ->
          val cellTxt = row.getOrNull(cIdx).orEmpty().ifBlank { " " }
          buildLayout(cellTxt, tblCellPaint, cellTextW, Layout.Alignment.ALIGN_NORMAL, 1.1f).height
        } ?: 10) + padV * 2f
        h += rH
      }
      return h + 5f
    }

    fun simulateQuestionPages(cfg: PdfLayoutConfig): Int {
      val cols = cfg.cols.coerceIn(1, 3)
      val contentWidth = pageW - cfg.marginX * 2f
      val colWidth = if (cols > 1) (contentWidth - cfg.colGap * (cols - 1)) / cols else contentWidth

      var pageNum = 1
      var y = measureHeaderHeight(cfg)
      var currentCol = 0
      var columnsTopY = y
      val maxY = pageH - cfg.marginBottom

      fun simEnsureSpace(needed: Float) {
        val usableColH = maxY - columnsTopY
        val clampedNeeded = needed.coerceAtMost(usableColH)
        if (y + clampedNeeded > maxY) {
          if (currentCol < cols - 1) {
            currentCol += 1
            y = columnsTopY
          } else {
            pageNum += 1
            currentCol = 0
            columnsTopY = cfg.marginTop
            y = cfg.marginTop
          }
        }
      }

      val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = cfg.sectionSize; typeface = boldTypeface }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = cfg.bodySize; typeface = baseTypeface }
      val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = cfg.bodySize; typeface = boldTypeface }

      if (cqList.isNotEmpty()) {
        val secH = buildLayout("ক বিভাগ: সৃজনশীল (CQ)", sectionPaint, (colWidth * 0.7f).toInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f).height
        simEnsureSpace(secH + 14f)
        y += secH + 10f

        cqList.forEachIndexed { idx, q ->
          val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
          val stimLayout = buildLayout("$numBn। ${q.stimulus}", bodyPaint, colWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
          val tblH = q.table?.takeIf { it.isMeaningful() }?.let { measureTableHeight(it, colWidth, cfg.bodySize) } ?: 0f
          val subIndent = if (cols >= 2) 10f else 14f
          val subW = (colWidth - subIndent).toInt().coerceAtLeast(30)
          val subLayouts = listOf(
            "ক. ${q.parts.k}  [১]",
            "খ. ${q.parts.kh}  [২]",
            "গ. ${q.parts.g}  [৩]",
            "ঘ. ${q.parts.gh}  [৪]",
          ).map { buildLayout(it, bodyPaint, subW, Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing) }

          val fullBlockH = stimLayout.height + 3f + tblH + subLayouts.sumOf { it.height } + subLayouts.size * cfg.subItemGap + cfg.itemGap
          val usableColH = maxY - columnsTopY
          if (fullBlockH <= usableColH) {
            simEnsureSpace(fullBlockH)
            y += fullBlockH
          } else {
            simEnsureSpace(stimLayout.height + 24f)
            y += stimLayout.height + 3f
            if (tblH > 0f) {
              simEnsureSpace(tblH.coerceAtMost(usableColH))
              y += tblH
            }
            subLayouts.forEach { sl ->
              simEnsureSpace(sl.height + cfg.subItemGap)
              y += sl.height + cfg.subItemGap
            }
            y += cfg.itemGap
          }
        }
      }

      if (mcqList.isNotEmpty()) {
        val secH = buildLayout("বহুনির্বাচনী (MCQ)", sectionPaint, (colWidth * 0.7f).toInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f).height
        simEnsureSpace(secH + 26f)
        y += secH + (if (cfg.compactHeader) 4f else 10f)

        val optIndent = if (cols >= 3) 4f else 6f
        val optGap = if (cols >= 3) 3f else 4f
        val optColW = ((colWidth - optIndent - optGap) / 2f).coerceAtLeast(24f)
        val inlineAvailW = (colWidth - optIndent).coerceAtLeast(30f)

        mcqList.forEachIndexed { idx, q ->
          val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
          val qLayout = buildLayout("$numBn। ${q.question}", bodyBoldPaint, colWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
          val tblH = q.table?.takeIf { it.isMeaningful() }?.let { measureTableHeight(it, colWidth, cfg.bodySize) } ?: 0f

          val inlineText = "ক. ${q.optK}  খ. ${q.optKh}  গ. ${q.optG}  ঘ. ${q.optGh}"
          val inlineLayout =
            if (bodyPaint.measureText(inlineText) <= inlineAvailW) {
              buildLayout(inlineText, bodyPaint, inlineAvailW.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
            } else {
              null
            }

          val optionsH =
            if (inlineLayout != null && inlineLayout.lineCount <= 1) {
              inlineLayout.height + cfg.itemGap
            } else {
              val lK = buildLayout("ক. ${q.optK}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
              val lKh = buildLayout("খ. ${q.optKh}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
              val lG = buildLayout("গ. ${q.optG}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
              val lGh = buildLayout("ঘ. ${q.optGh}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, cfg.lineSpacing)
              val row1H = max(lK.height, lKh.height) + 1.5f
              val row2H = max(lG.height, lGh.height) + cfg.itemGap
              row1H + row2H
            }

          val blockH = qLayout.height + 2.0f + tblH + optionsH
          simEnsureSpace(blockH)
          y += blockH
        }
      }

      return pageNum
    }

    fun buildCandidates(): List<PdfLayoutConfig> {
      val list = mutableListOf<PdfLayoutConfig>()
      val isMcqOnly = cqList.isEmpty() && mcqList.isNotEmpty()
      val fontSteps =
        if (isMcqOnly) listOf(9.8f, 9.2f, 8.6f, 8.1f, 7.6f, 7.2f, 6.8f, 6.4f, 6.0f, 5.6f, 5.2f)
        else listOf(10.2f, 9.5f, 8.9f, 8.3f, 7.8f, 7.3f, 6.9f, 6.5f, 6.1f, 5.7f)

      val colAttempts = buildList {
        add(requestedCols)
        if (isMcqOnly) {
          if (requestedCols == 1 && mcqList.size >= 18) {
            add(2)
            add(3)
          } else if (requestedCols == 2 && mcqList.size >= 24) {
            add(3)
          }
        } else if (cqList.isNotEmpty()) {
          if (requestedCols == 1) {
            add(2)
            add(3)
          } else if (requestedCols == 2) {
            add(3)
          }
        }
      }.distinct()

      for (colsAttempt in colAttempts) {
        for ((stepIdx, bodySz) in fontSteps.withIndex()) {
          val compact = stepIdx >= 2 || (isMcqOnly && mcqList.size >= 20) || colsAttempt == 3
          val ultraCompact = stepIdx >= 5 || (isMcqOnly && mcqList.size >= 25 && stepIdx >= 3)
          val marginX = when {
            ultraCompact -> 16f
            colsAttempt == 3 -> 20f
            compact -> 24f
            else -> 34f
          }
          val marginTop = when {
            ultraCompact -> 14f
            compact -> 18f
            else -> 28f
          }
          val marginBottom = when {
            ultraCompact -> 16f
            compact -> 20f
            else -> 30f
          }
          val colGap = when {
            colsAttempt == 3 -> 9f
            compact -> 12f
            else -> 18f
          }
          val lineSpacing = when {
            stepIdx >= 5 -> 1.0f
            stepIdx >= 3 -> 1.05f
            compact -> 1.11f
            else -> 1.20f
          }
          val itemGap = when {
            stepIdx >= 5 -> if (isMcqOnly) 1.5f else 3.5f
            stepIdx >= 3 -> if (isMcqOnly) 2.5f else 5.0f
            compact -> if (isMcqOnly) 4.0f else 7.0f
            else -> if (isMcqOnly) 6.5f else 9.5f
          }
          val subGap = when {
            stepIdx >= 5 -> 0.8f
            stepIdx >= 3 -> 1.2f
            else -> 2.0f
          }
          list.add(
            PdfLayoutConfig(
              cols = colsAttempt,
              bodySize = bodySz,
              sectionSize = (bodySz + 1.0f).coerceAtLeast(8.0f),
              lineSpacing = lineSpacing,
              itemGap = itemGap,
              subItemGap = subGap,
              marginX = marginX,
              marginTop = marginTop,
              marginBottom = marginBottom,
              colGap = colGap,
              compactHeader = compact,
            )
          )
        }
      }
      return list
    }

    val candidates = buildCandidates()
    var chosenConfig = candidates.first()
    var simulatedQuestionPages = simulateQuestionPages(chosenConfig)
    for (candidate in candidates) {
      chosenConfig = candidate
      simulatedQuestionPages = simulateQuestionPages(candidate)
      if (simulatedQuestionPages <= targetQuestionMaxPages) {
        break
      }
    }

    val answerPages = if (hasSeparateAnswerPage) 1 else 0
    return QuestionPdfLayoutPlan(
      questionPages = simulatedQuestionPages,
      answerKeyPages = answerPages,
      totalPages = simulatedQuestionPages + answerPages,
      appliedColumns = chosenConfig.cols.coerceIn(1, 3),
      bodySizePt = chosenConfig.bodySize,
      config = chosenConfig,
    )
  }

  private fun buildPdfInternal(
    context: Context,
    institution: String,
    examTitle: String,
    subLine: String,
    timeLine: String,
    marksLine: String,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
    orientation: PaperOrientation = PaperOrientation.PORTRAIT,
    paperColumns: Int = 1,
  ): QuestionPdfRenderResult {
    val doc = PdfDocument()
    try {
      val baseTypeface = SealAndImageHelper.loadHindSiliguriTypeface(context)
      val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
      val serifTypeface = SealAndImageHelper.loadNotoSerifTypeface(context)
      val serifBold = Typeface.create(serifTypeface, Typeface.BOLD)

      val pageW = if (orientation == PaperOrientation.LANDSCAPE) A4_HEIGHT_PT else A4_WIDTH_PT
      val pageH = if (orientation == PaperOrientation.LANDSCAPE) A4_WIDTH_PT else A4_HEIGHT_PT

      val cqList = questions.filter { it.type == QuestionType.CQ }
      val mcqList = questions.filter { it.type == QuestionType.MCQ }
      val hasSeparateAnswerPage = includeAnswerKey && mcqList.isNotEmpty()
      val logoBmp = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.school_logo) }.getOrNull()

      fun measureTableHeight(table: QuestionTableData, colWidth: Float, bodySize: Float): Float {
        val tCols = table.headers.size.coerceAtLeast(1)
        val tblW = colWidth - 6f
        val cellW = tblW / tCols
        val padH = 3.5f
        val padV = 3f
        val cellTextW = (cellW - padH * 2f).toInt().coerceAtLeast(12)
        val tblHdrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = (bodySize - 0.6f).coerceAtLeast(6.5f); typeface = boldTypeface }
        val tblCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = (bodySize - 0.6f).coerceAtLeast(6.5f); typeface = baseTypeface }
        val headerRowH = (table.headers.maxOfOrNull { h ->
          buildLayout(h.ifBlank { " " }, tblHdrPaint, cellTextW, Layout.Alignment.ALIGN_CENTER, 1.1f).height
        } ?: 10) + padV * 2f
        var h = headerRowH
        table.rows.forEach { row ->
          val rH = ((0 until tCols).maxOfOrNull { cIdx ->
            val cellTxt = row.getOrNull(cIdx).orEmpty().ifBlank { " " }
            buildLayout(cellTxt, tblCellPaint, cellTextW, Layout.Alignment.ALIGN_NORMAL, 1.1f).height
          } ?: 10) + padV * 2f
          h += rH
        }
        return h + 5f
      }

      val plan = planPdfLayoutInternal(
        context = context,
        institution = institution,
        examTitle = examTitle,
        subLine = subLine,
        timeLine = timeLine,
        marksLine = marksLine,
        questions = questions,
        includeAnswerKey = includeAnswerKey,
        orientation = orientation,
        paperColumns = paperColumns,
      )
      val chosenConfig = plan.config
      val cols = chosenConfig.cols.coerceIn(1, 3)
      val marginX = chosenConfig.marginX
      val marginTop = chosenConfig.marginTop
      val marginBottom = chosenConfig.marginBottom
      val contentWidth = pageW - marginX * 2f
      val colGap = chosenConfig.colGap
      val colWidth = if (cols > 1) (contentWidth - colGap * (cols - 1)) / cols else contentWidth

      var pageNum = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
      var canvas = page.canvas
      var y = marginTop
      var currentCol = 0
      var columnsTopY = marginTop

      val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 0.75f
      }
      val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 7.8f
        typeface = baseTypeface
      }

      fun drawColumnDividersForCurrentPage(bottomLimit: Float) {
        if (cols <= 1) return
        val endY = bottomLimit.coerceAtMost(pageH - marginBottom)
        for (c in 0 until cols - 1) {
          val divX = marginX + (c + 1) * colWidth + c * colGap + colGap / 2f
          canvas.drawLine(divX, columnsTopY, divX, endY, dividerPaint)
        }
      }

      fun drawPageFooter(currentPageNumber: Int) {
        val label = "পৃষ্ঠা ${QuestionBuilderDefaults.toBanglaDigits(currentPageNumber)} • ${SchoolOfficialInfo.NAME_BN}"
        drawStaticText(
          canvas = canvas,
          text = label,
          paint = footerPaint,
          x = marginX,
          y = pageH - marginBottom + 5f,
          width = contentWidth,
          alignment = Layout.Alignment.ALIGN_OPPOSITE,
          spacingMult = 1.0f,
        )
      }

      fun colX(): Float = marginX + currentCol * (colWidth + colGap)

      fun ensureSpace(needed: Float) {
        val usableColH = (pageH - marginBottom) - columnsTopY
        val clampedNeeded = needed.coerceAtMost(usableColH)
        if (y + clampedNeeded > pageH - marginBottom) {
          if (currentCol < cols - 1) {
            currentCol += 1
            y = columnsTopY
          } else {
            drawColumnDividersForCurrentPage(pageH - marginBottom)
            drawPageFooter(pageNum)
            doc.finishPage(page)
            pageNum += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            currentCol = 0
            columnsTopY = marginTop
            y = marginTop
          }
        }
      }

      val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F4C81")
        textSize = if (chosenConfig.compactHeader) 13.5f else 16.0f
        typeface = serifBold
      }
      val examPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = if (chosenConfig.compactHeader) 10.8f else 12.6f
        typeface = boldTypeface
      }
      val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        textSize = if (chosenConfig.compactHeader) 8.8f else 10.2f
        typeface = baseTypeface
      }
      val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = if (chosenConfig.compactHeader) 8.8f else 10.2f
        typeface = boldTypeface
      }

      // Header with crest
      val headerStartY = y
      val logoColW = if (logoBmp != null) (if (chosenConfig.compactHeader) 36f else 44f) else 0f
      val centerW = (contentWidth - logoColW * 2f).coerceAtLeast(100f)
      var cy = headerStartY
      cy = drawStaticText(canvas, institution, titlePaint, marginX + logoColW, cy, centerW, Layout.Alignment.ALIGN_CENTER, 1.12f)
      cy += 1.5f
      cy = drawStaticText(canvas, examTitle, examPaint, marginX + logoColW, cy, centerW, Layout.Alignment.ALIGN_CENTER, 1.12f)
      cy += 1.5f
      cy = drawStaticText(canvas, subLine, subPaint, marginX + logoColW, cy, centerW, Layout.Alignment.ALIGN_CENTER, 1.12f)

      if (logoBmp != null) {
        val logoSize = if (chosenConfig.compactHeader) 34f else 42f
        val top = headerStartY + (max(logoSize, cy - headerStartY) - logoSize) / 2f
        canvas.drawBitmap(logoBmp, null, RectF(marginX, top, marginX + logoSize, top + logoSize), Paint(Paint.FILTER_BITMAP_FLAG))
      }

      val minLogoH = if (logoBmp != null) (if (chosenConfig.compactHeader) 34f else 42f) else 0f
      y = max(headerStartY + minLogoH, cy) + (if (chosenConfig.compactHeader) 4f else 7f)
      val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.9f }
      canvas.drawLine(marginX, y, marginX + contentWidth, y, linePaint)
      y += 4f

      val timeH = drawStaticText(canvas, timeLine, metaBoldPaint, marginX, y, contentWidth / 2f, Layout.Alignment.ALIGN_NORMAL, 1.12f)
      val marksH = drawStaticText(canvas, marksLine, metaBoldPaint, marginX + contentWidth / 2f, y, contentWidth / 2f, Layout.Alignment.ALIGN_OPPOSITE, 1.12f)
      y = max(timeH, marksH) + (if (chosenConfig.compactHeader) 4f else 6f)

      val headerBottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); strokeWidth = 1.4f }
      canvas.drawLine(marginX, y, marginX + contentWidth, y, headerBottomPaint)
      y += if (chosenConfig.compactHeader) 7f else 11f
      columnsTopY = y

      val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F4C81")
        textSize = chosenConfig.sectionSize
        typeface = boldTypeface
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = chosenConfig.bodySize
        typeface = baseTypeface
      }
      val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = chosenConfig.bodySize
        typeface = boldTypeface
      }
      val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = (chosenConfig.bodySize - 0.6f).coerceAtLeast(6.5f)
        typeface = boldTypeface
      }
      val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textSize = (chosenConfig.bodySize - 0.6f).coerceAtLeast(6.5f)
        typeface = baseTypeface
      }
      val tblHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        style = Paint.Style.FILL
      }
      val tblZebraBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        style = Paint.Style.FILL
      }
      val tblBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
      }

      fun drawQuestionTablePdf(table: QuestionTableData) {
        val tCols = table.headers.size.coerceAtLeast(1)
        val tblW = colWidth - 6f
        val cellW = tblW / tCols
        val padH = 3.5f
        val padV = 3f
        val cellTextW = (cellW - padH * 2f).toInt().coerceAtLeast(12)

        val headerLayouts = table.headers.map { h ->
          buildLayout(h.ifBlank { " " }, tableHeaderPaint, cellTextW, Layout.Alignment.ALIGN_CENTER, 1.1f)
        }
        val headerRowH = (headerLayouts.maxOfOrNull { it.height } ?: 10) + padV * 2f

        ensureSpace(headerRowH + 18f)
        val tableStartX = colX() + 3f

        for (cIdx in 0 until tCols) {
          val cxLeft = tableStartX + cIdx * cellW
          canvas.drawRect(cxLeft, y, cxLeft + cellW, y + headerRowH, tblHeaderBgPaint)
          canvas.drawRect(cxLeft, y, cxLeft + cellW, y + headerRowH, tblBorderPaint)
          val layout = headerLayouts.getOrNull(cIdx) ?: continue
          val textTop = y + (headerRowH - layout.height) / 2f
          drawLayout(canvas, layout, cxLeft + padH, textTop)
        }
        y += headerRowH

        table.rows.forEachIndexed { rIdx, row ->
          val rowLayouts = (0 until tCols).map { cIdx ->
            val cellTxt = row.getOrNull(cIdx).orEmpty().ifBlank { " " }
            buildLayout(cellTxt, tableCellPaint, cellTextW, Layout.Alignment.ALIGN_NORMAL, 1.1f)
          }
          val rowH = (rowLayouts.maxOfOrNull { it.height } ?: 10) + padV * 2f
          ensureSpace(rowH)
          val drawX = colX() + 3f
          for (cIdx in 0 until tCols) {
            val cxLeft = drawX + cIdx * cellW
            if (rIdx % 2 == 1) {
              canvas.drawRect(cxLeft, y, cxLeft + cellW, y + rowH, tblZebraBgPaint)
            }
            canvas.drawRect(cxLeft, y, cxLeft + cellW, y + rowH, tblBorderPaint)
            val layout = rowLayouts[cIdx]
            drawLayout(canvas, layout, cxLeft + padH, y + padV)
          }
          y += rowH
        }
        y += 5f
      }

      if (cqList.isNotEmpty()) {
        val secMarks = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(cqList.size * 10)}"
        val s1Probe = buildLayout("ক বিভাগ: সৃজনশীল (CQ)", sectionPaint, (colWidth * 0.68f).toInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f).height
        ensureSpace(s1Probe + 14f)
        val xStart = colX()
        val s1 = drawStaticText(canvas, "ক বিভাগ: সৃজনশীল (CQ)", sectionPaint, xStart, y, colWidth * 0.68f, Layout.Alignment.ALIGN_NORMAL, 1.15f)
        val s2 = drawStaticText(canvas, secMarks, metaBoldPaint, xStart + colWidth * 0.68f, y, colWidth * 0.32f, Layout.Alignment.ALIGN_OPPOSITE, 1.15f)
        y = max(s1, s2) + 3f
        canvas.drawLine(xStart, y, xStart + colWidth, y, linePaint)
        y += 7f

        cqList.forEachIndexed { idx, q ->
          val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
          val stimLayout = buildLayout("$numBn। ${q.stimulus}", bodyPaint, colWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
          val qTable = q.table?.takeIf { it.isMeaningful() }
          val tblH = qTable?.let { measureTableHeight(it, colWidth, chosenConfig.bodySize) } ?: 0f
          val subIndent = if (cols >= 2) 10f else 14f
          val subW = (colWidth - subIndent).toInt().coerceAtLeast(30)
          val subLayouts = listOf(
            "ক. ${q.parts.k}  [১]",
            "খ. ${q.parts.kh}  [২]",
            "গ. ${q.parts.g}  [৩]",
            "ঘ. ${q.parts.gh}  [৪]",
          ).map { buildLayout(it, bodyPaint, subW, Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing) }

          val fullBlockH = stimLayout.height + 3f + tblH + subLayouts.sumOf { it.height } + subLayouts.size * chosenConfig.subItemGap + chosenConfig.itemGap
          val usableColH = (pageH - marginBottom) - columnsTopY
          if (fullBlockH <= usableColH) {
            ensureSpace(fullBlockH)
          } else {
            ensureSpace(stimLayout.height + 24f)
          }
          y = drawLayout(canvas, stimLayout, colX(), y) + 3f
          if (qTable != null) {
            drawQuestionTablePdf(qTable)
          }
          subLayouts.forEach { sl ->
            ensureSpace(sl.height + chosenConfig.subItemGap)
            y = drawLayout(canvas, sl, colX() + subIndent, y) + chosenConfig.subItemGap
          }
          y += chosenConfig.itemGap
        }
      }

      if (mcqList.isNotEmpty()) {
        val secLabel = if (cqList.isEmpty()) "বহুনির্বাচনী (MCQ)" else "খ বিভাগ: বহুনির্বাচনী (MCQ)"
        val secMarks = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(mcqList.size)}"
        val s1Probe = buildLayout(secLabel, sectionPaint, (colWidth * 0.68f).toInt(), Layout.Alignment.ALIGN_NORMAL, 1.15f).height
        ensureSpace(s1Probe + 26f)
        val xStart = colX()
        val s1 = drawStaticText(canvas, secLabel, sectionPaint, xStart, y, colWidth * 0.68f, Layout.Alignment.ALIGN_NORMAL, 1.15f)
        val s2 = drawStaticText(canvas, secMarks, metaBoldPaint, xStart + colWidth * 0.68f, y, colWidth * 0.32f, Layout.Alignment.ALIGN_OPPOSITE, 1.15f)
        y = max(s1, s2) + 2f
        canvas.drawLine(xStart, y, xStart + colWidth, y, linePaint)
        y += if (chosenConfig.compactHeader) 4f else 7f

        val optIndent = if (cols >= 3) 4f else 6f
        val optGap = if (cols >= 3) 3f else 4f
        val optColW = ((colWidth - optIndent - optGap) / 2f).coerceAtLeast(24f)
        val inlineAvailW = (colWidth - optIndent).coerceAtLeast(30f)

        mcqList.forEachIndexed { idx, q ->
          val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
          val qLayout = buildLayout("$numBn। ${q.question}", bodyBoldPaint, colWidth.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
          val qTable = q.table?.takeIf { it.isMeaningful() }
          val tblH = qTable?.let { measureTableHeight(it, colWidth, chosenConfig.bodySize) } ?: 0f

          val inlineText = "ক. ${q.optK}  খ. ${q.optKh}  গ. ${q.optG}  ঘ. ${q.optGh}"
          val inlineLayout =
            if (bodyPaint.measureText(inlineText) <= inlineAvailW) {
              buildLayout(inlineText, bodyPaint, inlineAvailW.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
            } else {
              null
            }
          val singleLineInline = inlineLayout?.takeIf { it.lineCount <= 1 }

          if (singleLineInline != null) {
            val blockH = qLayout.height + 2.0f + tblH + singleLineInline.height + chosenConfig.itemGap
            ensureSpace(blockH)
            val qX = colX()
            y = drawLayout(canvas, qLayout, qX, y) + 2.0f
            if (qTable != null) {
              drawQuestionTablePdf(qTable)
            }
            val optX = qX + optIndent
            y = drawLayout(canvas, singleLineInline, optX, y) + chosenConfig.itemGap
          } else {
            val lK = buildLayout("ক. ${q.optK}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
            val lKh = buildLayout("খ. ${q.optKh}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
            val lG = buildLayout("গ. ${q.optG}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)
            val lGh = buildLayout("ঘ. ${q.optGh}", bodyPaint, optColW.toInt(), Layout.Alignment.ALIGN_NORMAL, chosenConfig.lineSpacing)

            val row1H = max(lK.height, lKh.height) + 1.5f
            val row2H = max(lG.height, lGh.height) + chosenConfig.itemGap
            val blockH = qLayout.height + 2.0f + tblH + row1H + row2H

            ensureSpace(blockH)
            val qX = colX()
            y = drawLayout(canvas, qLayout, qX, y) + 2.0f
            if (qTable != null) {
              drawQuestionTablePdf(qTable)
            }

            val optX = qX + optIndent
            drawLayout(canvas, lK, optX, y)
            drawLayout(canvas, lKh, optX + optColW + optGap, y)
            y += row1H

            drawLayout(canvas, lG, optX, y)
            drawLayout(canvas, lGh, optX + optColW + optGap, y)
            y += row2H
          }
        }
      }

      drawColumnDividersForCurrentPage(pageH - marginBottom)
      drawPageFooter(pageNum)
      doc.finishPage(page)

      val questionPages = pageNum

      // Dedicated Page 2 (or final page) Answer Key when Answer Key toggle is enabled and MCQs exist
      if (hasSeparateAnswerPage) {
        pageNum += 1
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        canvas = page.canvas
        var ay = 28f
        val ansMarginX = 30f
        val ansContentW = pageW - ansMarginX * 2f

        val ansTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F4C81")
          textSize = 15f
          typeface = serifBold
        }
        val ansSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#047857")
          textSize = 12f
          typeface = boldTypeface
        }
        val ansMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#334155")
          textSize = 10f
          typeface = baseTypeface
        }
        val ansKeyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#047857")
          textSize = 9.8f
          typeface = boldTypeface
        }
        val ansTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F172A")
          textSize = 9.0f
          typeface = baseTypeface
        }
        val ansCellBgAlt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#F8FAFC")
          style = Paint.Style.FILL
        }
        val ansHdrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#ECFDF5")
          style = Paint.Style.FILL
        }

        ay = drawStaticText(canvas, institution, ansTitlePaint, ansMarginX, ay, ansContentW, Layout.Alignment.ALIGN_CENTER, 1.15f) + 2f
        ay = drawStaticText(canvas, "$examTitle — উত্তরমালা / উত্তরপত্র", ansSubPaint, ansMarginX, ay, ansContentW, Layout.Alignment.ALIGN_CENTER, 1.15f) + 2f
        ay = drawStaticText(canvas, subLine, ansMetaPaint, ansMarginX, ay, ansContentW, Layout.Alignment.ALIGN_CENTER, 1.15f) + 8f
        canvas.drawLine(ansMarginX, ay, ansMarginX + ansContentW, ay, headerBottomPaint)
        ay += 14f

        val ansGridCols = if (orientation == PaperOrientation.LANDSCAPE) 5 else 3
        val cellW = ansContentW / ansGridCols
        val totalGridRows = ceil(mcqList.size.toDouble() / ansGridCols).toInt().coerceAtLeast(1)

        // Header strip for answer grid
        val hdrH = 22f
        for (gc in 0 until ansGridCols) {
          val cx = ansMarginX + gc * cellW
          canvas.drawRect(cx, ay, cx + cellW, ay + hdrH, ansHdrBg)
          canvas.drawRect(cx, ay, cx + cellW, ay + hdrH, tblBorderPaint)
          drawStaticText(canvas, "প্রশ্ন নং • সঠিক উত্তর", ansKeyPaint, cx + 6f, ay + 5f, cellW - 12f, Layout.Alignment.ALIGN_CENTER, 1.0f)
        }
        ay += hdrH

        for (r in 0 until totalGridRows) {
          // Compute row height dynamically based on answer texts in this row
          val cellContents = (0 until ansGridCols).map { gc ->
            val qIdx = r + gc * totalGridRows
            if (qIdx < mcqList.size) {
              val q = mcqList[qIdx]
              val qNoBn = QuestionBuilderDefaults.toBanglaDigits(qIdx + 1)
              val optVal = q.optionValue(q.correctKey).trim()
              "$qNoBn. (${q.correctKey}) $optVal"
            } else {
              ""
            }
          }
          val cellLayouts = cellContents.map { txt ->
            buildLayout(txt.ifBlank { " " }, ansTextPaint, (cellW - 12f).toInt().coerceAtLeast(20), Layout.Alignment.ALIGN_NORMAL, 1.15f)
          }
          val rowH = ((cellLayouts.maxOfOrNull { it.height } ?: 14) + 12f).coerceAtLeast(24f)

          if (ay + rowH > pageH - 44f) {
            drawPageFooter(pageNum)
            doc.finishPage(page)
            pageNum += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            ay = 30f
          }

          for (gc in 0 until ansGridCols) {
            val cx = ansMarginX + gc * cellW
            if (r % 2 == 1) {
              canvas.drawRect(cx, ay, cx + cellW, ay + rowH, ansCellBgAlt)
            }
            canvas.drawRect(cx, ay, cx + cellW, ay + rowH, tblBorderPaint)
            val txt = cellContents[gc]
            if (txt.isNotBlank()) {
              val qIdx = r + gc * totalGridRows
              val q = mcqList[qIdx]
              val qNoBn = QuestionBuilderDefaults.toBanglaDigits(qIdx + 1)
              val prefix = "$qNoBn. (${q.correctKey}) "
              val pW = ansKeyPaint.measureText(prefix)
              drawStaticText(canvas, prefix, ansKeyPaint, cx + 6f, ay + 6f, cellW - 12f, Layout.Alignment.ALIGN_NORMAL, 1.12f)
              val valLayout = buildLayout(q.optionValue(q.correctKey).trim(), ansTextPaint, (cellW - 14f - pW).toInt().coerceAtLeast(24), Layout.Alignment.ALIGN_NORMAL, 1.12f)
              if (pW < cellW * 0.55f) {
                drawLayout(canvas, valLayout, cx + 6f + pW, ay + 6.5f)
              } else {
                drawStaticText(canvas, q.optionValue(q.correctKey).trim(), ansTextPaint, cx + 6f, ay + 19f, cellW - 12f, Layout.Alignment.ALIGN_NORMAL, 1.12f)
              }
            }
          }
          ay += rowH
        }

        // Quick OMR summary strip
        ay += 14f
        if (ay + 40f < pageH - 28f) {
          val quickStrip = mcqList.mapIndexed { i, q ->
            "${QuestionBuilderDefaults.toBanglaDigits(i + 1)}:${q.correctKey}"
          }.joinToString("   •   ")
          drawStaticText(canvas, "এক নজরে সঠিক উত্তর সংকেত:", ansKeyPaint, ansMarginX, ay, ansContentW, Layout.Alignment.ALIGN_NORMAL, 1.15f)
          ay += 16f
          drawStaticText(canvas, quickStrip, ansTextPaint, ansMarginX, ay, ansContentW, Layout.Alignment.ALIGN_NORMAL, 1.35f)
        }

        drawPageFooter(pageNum)
        doc.finishPage(page)
      }

      val out = ByteArrayOutputStream()
      doc.writeTo(out)
      return QuestionPdfRenderResult(
        bytes = out.toByteArray(),
        questionPages = questionPages,
        totalPages = pageNum,
        appliedColumns = cols,
      )
    } finally {
      doc.close()
    }
  }

  private fun buildDocxInternal(
    institution: String,
    examTitle: String,
    subLine: String,
    timeLine: String,
    marksLine: String,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
    orientation: PaperOrientation = PaperOrientation.PORTRAIT,
    paperColumns: Int = 1,
  ): ByteArray {
    val cols = paperColumns.coerceIn(1, 3)
    val pgSzXml =
      if (orientation == PaperOrientation.LANDSCAPE) {
        """<w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/>"""
      } else {
        """<w:pgSz w:w="11906" w:h="16838"/>"""
      }
    val pgMarXml = """<w:pgMar w:top="720" w:right="760" w:bottom="720" w:left="760"/>"""
    val usableDxa = if (orientation == PaperOrientation.LANDSCAPE) 15300 else 10380
    val colsXml = if (cols > 1) """<w:cols w:num="$cols" w:space="340" w:sep="1"/>""" else ""

    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
      val bodyXml = buildDocxBodyXml(
        institution = institution,
        examTitle = examTitle,
        subLine = subLine,
        timeLine = timeLine,
        marksLine = marksLine,
        questions = questions,
        includeAnswerKey = includeAnswerKey,
        usableDxa = usableDxa,
        cols = cols,
        pgSzXml = pgSzXml,
        pgMarXml = pgMarXml,
      )
      val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr>$pgSzXml$pgMarXml$colsXml</w:sectPr>
  </w:body>
</w:document>"""

      val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

      val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

      putEntry(zip, "[Content_Types].xml", contentTypesXml.toByteArray(StandardCharsets.UTF_8))
      putEntry(zip, "_rels/.rels", rootRelsXml.toByteArray(StandardCharsets.UTF_8))
      putEntry(zip, "word/document.xml", documentXml.toByteArray(StandardCharsets.UTF_8))
    }
    return out.toByteArray()
  }

  private fun buildDocxBodyXml(
    institution: String,
    examTitle: String,
    subLine: String,
    timeLine: String,
    marksLine: String,
    questions: List<BuiltQuestion>,
    includeAnswerKey: Boolean,
    usableDxa: Int,
    cols: Int,
    pgSzXml: String,
    pgMarXml: String,
  ): String {
    val sb = StringBuilder()
    sb.append(p(institution, align = "center", bold = true, sz = 30, color = "0F4C81", after = 30))
    sb.append(p(examTitle, align = "center", bold = true, sz = 24, after = 30))
    sb.append(p(subLine, align = "center", sz = 20, color = "334155", after = 60))

    val halfUsable = usableDxa / 2
    sb.append(
      """
      <w:tbl>
        <w:tblPr>
          <w:tblW w:w="$usableDxa" w:type="dxa"/>
          <w:tblBorders>
            <w:top w:val="single" w:sz="4" w:color="CBD5E1"/>
            <w:bottom w:val="double" w:sz="10" w:color="0F172A"/>
            <w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
          </w:tblBorders>
        </w:tblPr>
        <w:tr>
          <w:tc><w:tcPr><w:tcW w:w="$halfUsable" w:type="dxa"/></w:tcPr>${p(timeLine, bold = true, sz = 20, before = 40, after = 60)}</w:tc>
          <w:tc><w:tcPr><w:tcW w:w="$halfUsable" w:type="dxa"/></w:tcPr>${p(marksLine, align = "right", bold = true, sz = 20, before = 40, after = 60)}</w:tc>
        </w:tr>
      </w:tbl>
      """.trimIndent()
    )

    if (cols > 1) {
      sb.append("""<w:p><w:pPr><w:sectPr>$pgSzXml$pgMarXml<w:type w:val="continuous"/></w:sectPr></w:pPr></w:p>""")
    }

    val colAreaDxa = if (cols > 1) (usableDxa - 340 * (cols - 1)) / cols else usableDxa
    val cqList = questions.filter { it.type == QuestionType.CQ }
    val mcqList = questions.filter { it.type == QuestionType.MCQ }

    if (cqList.isNotEmpty()) {
      val cqTitle = "ক বিভাগ: সৃজনশীল প্রশ্ন (পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(cqList.size * 10)})"
      sb.append(p(cqTitle, bold = true, underline = true, sz = 23, color = "0F4C81", before = 140, after = 80))
      cqList.forEachIndexed { idx, q ->
        val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
        sb.append(p("$numBn। ${q.stimulus}", bold = false, sz = 20, after = 40))
        val qTable = q.table
        if (qTable != null && qTable.isMeaningful()) {
          sb.append(buildDocxQuestionTable(qTable, colAreaDxa))
        }
        sb.append(p("    ক. ${q.parts.k}  [১]", sz = 19, after = 20))
        sb.append(p("    খ. ${q.parts.kh}  [২]", sz = 19, after = 20))
        sb.append(p("    গ. ${q.parts.g}  [৩]", sz = 19, after = 20))
        sb.append(p("    ঘ. ${q.parts.gh}  [৪]", sz = 19, after = 80))
      }
    }

    if (mcqList.isNotEmpty()) {
      val mcqTitle = "খ বিভাগ: বহুনির্বাচনী প্রশ্ন (পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(mcqList.size)})"
      sb.append(p(mcqTitle, bold = true, underline = true, sz = 23, color = "0F4C81", before = 120, after = 60))
      val halfColDxa = colAreaDxa / 2
      mcqList.forEachIndexed { idx, q ->
        val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
        sb.append(p("$numBn। ${q.question}", bold = true, sz = 19, after = 20, line = 240))
        val qTable = q.table
        if (qTable != null && qTable.isMeaningful()) {
          sb.append(buildDocxQuestionTable(qTable, colAreaDxa))
        }
        sb.append(
          """
          <w:tbl>
            <w:tblPr><w:tblW w:w="$colAreaDxa" w:type="dxa"/><w:tblBorders><w:top w:val="none"/><w:bottom w:val="none"/><w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/></w:tblBorders></w:tblPr>
            <w:tr>
              <w:tc><w:tcPr><w:tcW w:w="$halfColDxa" w:type="dxa"/></w:tcPr>${p("  ক. ${q.optK}", sz = 18, after = 10, line = 230)}</w:tc>
              <w:tc><w:tcPr><w:tcW w:w="$halfColDxa" w:type="dxa"/></w:tcPr>${p("  খ. ${q.optKh}", sz = 18, after = 10, line = 230)}</w:tc>
            </w:tr>
            <w:tr>
              <w:tc><w:tcPr><w:tcW w:w="$halfColDxa" w:type="dxa"/></w:tcPr>${p("  গ. ${q.optG}", sz = 18, after = 30, line = 230)}</w:tc>
              <w:tc><w:tcPr><w:tcW w:w="$halfColDxa" w:type="dxa"/></w:tcPr>${p("  ঘ. ${q.optGh}", sz = 18, after = 30, line = 230)}</w:tc>
            </w:tr>
          </w:tbl>
          """.trimIndent()
        )
      }
    }

    if (includeAnswerKey && mcqList.isNotEmpty()) {
      sb.append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
      sb.append(p("$examTitle — উত্তরমালা (Page 2)", align = "center", bold = true, sz = 26, color = "047857", after = 100))
      mcqList.forEachIndexed { idx, q ->
        val numBn = QuestionBuilderDefaults.toBanglaDigits(idx + 1)
        val ansText = "$numBn. (${q.correctKey}) ${q.optionValue(q.correctKey)}"
        sb.append(p(ansText, bold = true, sz = 20, after = 40))
      }
    }

    return sb.toString()
  }

  private fun buildDocxQuestionTable(table: QuestionTableData, maxWidthDxa: Int): String {
    val colCount = table.headers.size.coerceAtLeast(1)
    val cellDxa = (maxWidthDxa / colCount).coerceAtLeast(600)
    val sb = StringBuilder()
    sb.append(
      """
      <w:tbl>
        <w:tblPr>
          <w:tblW w:w="$maxWidthDxa" w:type="dxa"/>
          <w:tblBorders>
            <w:top w:val="single" w:sz="6" w:color="64748B"/>
            <w:bottom w:val="single" w:sz="6" w:color="64748B"/>
            <w:left w:val="single" w:sz="6" w:color="64748B"/>
            <w:right w:val="single" w:sz="6" w:color="64748B"/>
            <w:insideH w:val="single" w:sz="4" w:color="94A3B8"/>
            <w:insideV w:val="single" w:sz="4" w:color="94A3B8"/>
          </w:tblBorders>
        </w:tblPr>
      """.trimIndent()
    )
    sb.append("<w:tr>")
    table.headers.forEach { headerText ->
      sb.append(
        """<w:tc><w:tcPr><w:tcW w:w="$cellDxa" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="E2E8F0"/></w:tcPr>${p(headerText, align = "center", bold = true, sz = 19, before = 40, after = 40)}</w:tc>"""
      )
    }
    sb.append("</w:tr>")
    table.rows.forEach { row ->
      sb.append("<w:tr>")
      for (cIdx in 0 until colCount) {
        val cellVal = row.getOrNull(cIdx).orEmpty()
        sb.append(
          """<w:tc><w:tcPr><w:tcW w:w="$cellDxa" w:type="dxa"/></w:tcPr>${p(cellVal, sz = 19, before = 40, after = 40)}</w:tc>"""
        )
      }
      sb.append("</w:tr>")
    }
    sb.append("</w:tbl>")
    return sb.toString()
  }

  private fun putEntry(zip: ZipOutputStream, path: String, data: ByteArray) {
    zip.putNextEntry(ZipEntry(path))
    zip.write(data)
    zip.closeEntry()
  }

  private fun p(
    text: String,
    align: String? = null,
    before: Int = 0,
    after: Int = 80,
    line: Int = 260,
    bold: Boolean = false,
    underline: Boolean = false,
    sz: Int = 22,
    color: String? = null,
  ): String {
    val alignXml = if (align != null) """<w:jc w:val="$align"/>""" else ""
    val spaceXml = """<w:spacing w:before="$before" w:after="$after" w:line="$line" w:lineRule="auto"/>"""
    val boldXml = if (bold) "<w:b/>" else ""
    val uXml = if (underline) """<w:u w:val="single"/>""" else ""
    val szXml = """<w:sz w:val="$sz"/><w:szCs w:val="$sz"/>"""
    val colorXml = if (color != null) """<w:color w:val="$color"/>""" else ""
    return """<w:p><w:pPr>$alignXml$spaceXml</w:pPr><w:r><w:rPr>$boldXml$uXml$szXml$colorXml</w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
  }

  private fun xmlEscape(str: String): String {
    val clean = CryptoVault.sanitizeXmlText(str)
    return buildString(clean.length) {
      for (ch in clean) {
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("&apos;")
          else -> append(ch)
        }
      }
    }
  }

  private fun buildLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    alignment: Layout.Alignment,
    spacingMult: Float,
  ): StaticLayout {
    return StaticLayout.Builder
      .obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
      .setAlignment(alignment)
      .setLineSpacing(0f, spacingMult)
      .setIncludePad(false)
      .build()
  }

  private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float): Float {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
  }

  private fun drawStaticText(
    canvas: Canvas,
    text: String,
    paint: TextPaint,
    x: Float,
    y: Float,
    width: Float,
    alignment: Layout.Alignment,
    spacingMult: Float,
  ): Float {
    val layout = buildLayout(text, paint, width.toInt(), alignment, spacingMult)
    return drawLayout(canvas, layout, x, y)
  }
}
