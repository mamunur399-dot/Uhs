package com.example.reports

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AdmissionApplication
import com.example.data.BANGLADESH_GRADE_SCALE
import com.example.data.ChapterNote
import com.example.data.ClassRoutineSlot
import com.example.data.DAYS_OF_WEEK
import com.example.data.ExamResult
import com.example.data.ExamRoutineEntry
import com.example.data.ExamSyllabusEntry
import com.example.data.FeePaymentRecord
import com.example.data.LetterheadDocument
import com.example.data.LetterheadTableData
import com.example.data.LetterheadTemplateType
import com.example.data.MarksDistributionRow
import com.example.data.MeritRollCandidate
import com.example.data.PeriodAttendanceReport
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.data.SscCoachingSlot
import com.example.data.Student
import com.example.security.SchoolOfficialInfo
import com.example.util.MediaDocumentHelper
import com.example.util.StoredAdmissionAttachment
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfReportGenerator {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

  private val navyColor = Color.rgb(15, 76, 129)
  private val slateColor = Color.rgb(51, 65, 85)
  private val mutedColor = Color.rgb(100, 116, 139)
  private val borderColor = Color.rgb(203, 213, 225)
  private val softBgColor = Color.rgb(241, 245, 249)
  private val tintBlueColor = Color.rgb(239, 246, 255)
  private val greenColor = Color.rgb(21, 128, 61)
  private val redColor = Color.rgb(185, 28, 28)

  fun exportAttendanceRatePdf(
    context: Context,
    report: PeriodAttendanceReport,
    selectedClass: String,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val classLabel = if (selectedClass == "all") "সকল শ্রেণি (৬ষ্ঠ–১০ম)" else SchoolFormatters.formatClassLabel(selectedClass)
      val fileName =
        "uttargram_attendance_${report.period.name.lowercase(Locale.US)}_${report.anchorDateIso}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "${report.period.labelBn} উপস্থিতির হার প্রতিবেদন",
          subtitle = "$classLabel • ${report.periodLabelBn}",
        )

      // Summary KPI box
      val summaryBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 54f)
      val boxPaint = Paint().apply { color = tintBlueColor }
      val strokePaint = Paint().apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1f
      }
      canvas.drawRoundRect(summaryBox, 8f, 8f, boxPaint)
      canvas.drawRoundRect(summaryBox, 8f, 8f, strokePaint)

      val kpiTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
      }
      val kpiValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
      }

      val rateText = String.format(Locale.US, "%.1f%%", report.overallRatePercent)
      canvas.drawText("গড় উপস্থিতির হার", MARGIN + 14f, y + 20f, kpiTitlePaint)
      canvas.drawText(rateText, MARGIN + 14f, y + 40f, kpiValuePaint)

      canvas.drawText("উপস্থিত / দেরি", MARGIN + 150f, y + 20f, kpiTitlePaint)
      canvas.drawText("${report.totalAttendedCount} বার", MARGIN + 150f, y + 40f, kpiValuePaint)

      canvas.drawText("অনুপস্থিত", MARGIN + 290f, y + 20f, kpiTitlePaint)
      canvas.drawText(
        "${report.totalAbsentCount} বার",
        MARGIN + 290f,
        y + 40f,
        TextPaint(kpiValuePaint).apply { color = redColor },
      )

      canvas.drawText("মোট শিক্ষার্থী", MARGIN + 410f, y + 20f, kpiTitlePaint)
      canvas.drawText("${report.studentSummaries.size} জন", MARGIN + 410f, y + 40f, kpiValuePaint)
      y += 68f

      // Class-wise breakdown pills if multiple classes
      if (report.classBreakdown.size > 1) {
        val breakdownLine =
          report.classBreakdown.entries.joinToString("   |   ") { (cls, rate) ->
            "${SchoolFormatters.formatClassLabel(cls)}: ${String.format(Locale.US, "%.1f%%", rate)}"
          }
        val bPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = slateColor
          textSize = 9.5f
          typeface = Typeface.DEFAULT_BOLD
        }
        y = drawWrappedText(canvas, "শ্রেণিভিত্তিক হার: $breakdownLine", MARGIN, y, CONTENT_WIDTH, bPaint)
        y += 10f
      }

      // Table Header
      y = drawAttendanceTableHeader(canvas, y)

      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 9.5f
      }
      val boldRowPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val linePaint = Paint().apply {
        color = borderColor
        strokeWidth = 0.7f
      }
      val altRowPaint = Paint().apply { color = softBgColor }

      report.studentSummaries.forEachIndexed { idx, item ->
        if (y > PAGE_HEIGHT - 64f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "${report.period.labelBn} উপস্থিতির হার প্রতিবেদন (পৃষ্ঠা $pageNumber)",
              subtitle = "$classLabel • ${report.periodLabelBn}",
            )
          y = drawAttendanceTableHeader(canvas, y)
        }

        val rowHeight = 24f
        if (idx % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowPaint)
        }
        val textY = y + 16f
        canvas.drawText(SchoolFormatters.formatClassShortLabel(item.student.schoolClass), MARGIN + 6f, textY, rowPaint)
        canvas.drawText(item.student.roll, MARGIN + 64f, textY, boldRowPaint)
        canvas.drawText(truncateText(item.student.name, 24), MARGIN + 106f, textY, rowPaint)
        canvas.drawText(item.presentDays.toString(), MARGIN + 295f, textY, rowPaint)
        canvas.drawText(item.lateDays.toString(), MARGIN + 350f, textY, rowPaint)
        canvas.drawText(item.absentDays.toString(), MARGIN + 398f, textY, rowPaint)
        val pctLabel =
          if (item.markedDays == 0) "-"
          else String.format(Locale.US, "%.0f%%", item.attendanceRatePercent)
        val pctPaint =
          TextPaint(boldRowPaint).apply {
            color =
              when {
                item.markedDays == 0 -> mutedColor
                item.attendanceRatePercent >= 75.0 -> greenColor
                item.attendanceRatePercent < 50.0 -> redColor
                else -> navyColor
              }
          }
        canvas.drawText(pctLabel, MARGIN + 455f, textY, pctPaint)

        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "উপস্থিতির PDF তৈরি করা যায়নি।")
    }
  }

  fun exportStudentMarksheetPdf(
    context: Context,
    student: Student,
    result: ExamResult,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val fileName =
        "uttargram_result_${SchoolFormatters.classToDocKey(student.schoolClass)}_roll_${SchoolFormatters.normalizeRoll(student.roll)}_${SchoolFormatters.examToDocKey(result.examType)}.pdf"

      val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
      val canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "একাডেমিক ফলাফল ও মার্কশিট",
          subtitle = "পরীক্ষা: ${result.examType} • প্রকাশের তারিখ: ${result.resultDate.ifBlank { SchoolFormatters.todayIsoDate() }}",
        )

      // Student Info Card (Strictly NO guardian phone number in PDF)
      val infoBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
      canvas.drawRoundRect(infoBox, 8f, 8f, Paint().apply { color = tintBlueColor })
      canvas.drawRoundRect(
        infoBox,
        8f,
        8f,
        Paint().apply {
          color = borderColor
          style = Paint.Style.STROKE
          strokeWidth = 1f
        },
      )

      val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 9.5f
      }
      val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }

      canvas.drawText("শিক্ষার্থীর নাম:", MARGIN + 14f, y + 20f, labelPaint)
      canvas.drawText(truncateText(student.name, 32), MARGIN + 90f, y + 20f, valPaint)

      canvas.drawText("শ্রেণি ও রোল:", MARGIN + 14f, y + 38f, labelPaint)
      canvas.drawText("${SchoolFormatters.formatClassLabel(student.schoolClass)} • রোল ${student.roll}", MARGIN + 90f, y + 38f, valPaint)

      val fatherOrGuardian = student.father.ifBlank { student.guardian }.ifBlank { "-" }
      canvas.drawText("পিতা/অভিভাবক:", MARGIN + 14f, y + 56f, labelPaint)
      canvas.drawText(truncateText(fatherOrGuardian, 32), MARGIN + 90f, y + 56f, valPaint)

      val subjectMap = result.resolvedSubjectMarks()
      val bdSummary = SchoolFormatters.evaluateBangladeshResult(subjectMap)
      val totalScore = bdSummary.totalMarks
      val subCount = bdSummary.subjectCount.coerceAtLeast(result.resolvedSubjectCount())
      val grade = bdSummary.overallGrade
      val gradePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (!bdSummary.isPassed) redColor else greenColor
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText("মোট নম্বর / GPA", MARGIN + 365f, y + 20f, labelPaint)
      canvas.drawText("$totalScore / ${subCount * 100}  •  GPA: ${bdSummary.formattedGpa}", MARGIN + 365f, y + 38f, valPaint)
      canvas.drawText(
        "গ্রেড: $grade (${if (bdSummary.isPassed) "উত্তীর্ণ" else "অকৃতকার্য"})",
        MARGIN + 365f,
        y + 58f,
        gradePaint,
      )

      y += 82f

      // Subject Marks Table Header
      val headerBg = Paint().apply { color = navyColor }
      canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f, headerBg)
      val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 9.0f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText("বিষয়", MARGIN + 8f, y + 17f, hPaint)
      canvas.drawText("লিখিত", MARGIN + 190f, y + 17f, hPaint)
      canvas.drawText("এমসিকিউ", MARGIN + 245f, y + 17f, hPaint)
      canvas.drawText("ব্যবহারিক", MARGIN + 306f, y + 17f, hPaint)
      canvas.drawText("মোট", MARGIN + 372f, y + 17f, hPaint)
      canvas.drawText("গ্রেড", MARGIN + 422f, y + 17f, hPaint)
      canvas.drawText("জিপি (GP)", MARGIN + 472f, y + 17f, hPaint)
      y += 26f

      val orderedKeys =
        SCHOOL_SUBJECTS.map { it.key }.filter { it in subjectMap } +
          subjectMap.keys.filter { key -> SCHOOL_SUBJECTS.none { it.key == key } }

      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 9.5f
      }
      val boldRowPaint = TextPaint(rowPaint).apply {
        color = navyColor
        typeface = Typeface.DEFAULT_BOLD
      }
      val linePaint = Paint().apply {
        color = borderColor
        strokeWidth = 0.7f
      }
      val altRowPaint = Paint().apply { color = softBgColor }

      orderedKeys.forEachIndexed { idx, key ->
        val mark = subjectMap[key] ?: return@forEachIndexed
        val subjectLabel = SCHOOL_SUBJECTS.firstOrNull { it.key == key }?.nameBn ?: key
        val subTotal = mark.resolvedMarkTotal()
        val (subGrade, subGp) = SchoolFormatters.gradeAndPointForMark(subTotal)
        val rowHeight = 23f
        if (idx % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowPaint)
        }
        val textY = y + 16f
        canvas.drawText(truncateText(subjectLabel, 26), MARGIN + 8f, textY, rowPaint)
        canvas.drawText(mark.cq.toString(), MARGIN + 198f, textY, rowPaint)
        canvas.drawText(mark.mcq.toString(), MARGIN + 260f, textY, rowPaint)
        canvas.drawText(mark.practical.toString(), MARGIN + 322f, textY, rowPaint)
        canvas.drawText(subTotal.toString(), MARGIN + 376f, textY, boldRowPaint)
        val subGradePaint = TextPaint(boldRowPaint).apply {
          color = if (subGrade == "F") redColor else greenColor
        }
        canvas.drawText(subGrade, MARGIN + 428f, textY, subGradePaint)
        canvas.drawText(String.format(Locale.US, "%.2f", subGp), MARGIN + 478f, textY, rowPaint)
        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      y += 16f
      val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText(
        "বিষয়: $subCount টি  •  সর্বমোট নম্বর: $totalScore  •  GPA: ${bdSummary.formattedGpa} / 5.00  •  গ্রেড: $grade",
        MARGIN,
        y,
        summaryPaint,
      )
      y += 16f

      // Bangladesh Official Grading System Table
      if (y < PAGE_HEIGHT - 175f) {
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = navyColor
          textSize = 9.5f
          typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("বাংলাদেশ শিক্ষা বোর্ড প্রচলিত গ্রেডিং পদ্ধতি (৫.০০ স্কেল):", MARGIN, y + 6f, tableHeaderPaint)
        y += 14f

        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, Paint().apply { color = slateColor })
        val ghPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 8.5f
          typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("নম্বরের পরিসর (%)", MARGIN + 10f, y + 13f, ghPaint)
        canvas.drawText("লেটার গ্রেড (Letter Grade)", MARGIN + 210f, y + 13f, ghPaint)
        canvas.drawText("গ্রেড পয়েন্ট (Grade Point)", MARGIN + 390f, y + 13f, ghPaint)
        y += 20f

        val gPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = slateColor
          textSize = 8.5f
        }
        BANGLADESH_GRADE_SCALE.forEachIndexed { idx, row ->
          val rH = 16f
          if (idx % 2 == 1) {
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rH, altRowPaint)
          }
          canvas.drawText(row.markRange, MARGIN + 14f, y + 12f, gPaint)
          canvas.drawText(
            row.letterGrade,
            MARGIN + 250f,
            y + 12f,
            TextPaint(gPaint).apply {
              typeface = Typeface.DEFAULT_BOLD
              color = if (row.letterGrade == "F") redColor else navyColor
            },
          )
          canvas.drawText(String.format(Locale.US, "%.2f", row.gradePoint), MARGIN + 420f, y + 12f, gPaint)
          y += rH
          canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        }
      }

      drawCenterWatermark(canvas, logo)
      drawFooter(canvas, 1)
      doc.finishPage(page)

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "ফলাফল PDF তৈরি করা যায়নি।")
    }
  }

  fun exportClassResultsPdf(
    context: Context,
    schoolClass: String,
    examType: String,
    rows: List<Pair<Student, ExamResult>>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val clsLabel = if (schoolClass == "all") "সকল শ্রেণি" else SchoolFormatters.formatClassLabel(schoolClass)
      val fileName =
        "uttargram_class_results_${if (schoolClass == "all") "all" else SchoolFormatters.classToDocKey(schoolClass)}_${SchoolFormatters.examToDocKey(examType)}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "শ্রেণিভিত্তিক পরীক্ষার ফলাফল ট্যাবুলেশন",
          subtitle = "$clsLabel • পরীক্ষা: $examType • মোট শিক্ষার্থী: ${rows.size} জন",
        )

      y = drawClassResultHeader(canvas, y)
      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 9.5f
      }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val linePaint = Paint().apply {
        color = borderColor
        strokeWidth = 0.7f
      }
      val altRowPaint = Paint().apply { color = softBgColor }

      rows.forEachIndexed { idx, (student, res) ->
        if (y > PAGE_HEIGHT - 64f) {
          drawCenterWatermark(canvas, logo)
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "শ্রেণিভিত্তিক ফলাফল ট্যাবুলেশন (পৃষ্ঠা $pageNumber)",
              subtitle = "$clsLabel • পরীক্ষা: $examType",
            )
          y = drawClassResultHeader(canvas, y)
        }

        val rowHeight = 24f
        if (idx % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowPaint)
        }
        val bdSummary = SchoolFormatters.evaluateBangladeshResult(res.resolvedSubjectMarks())
        val total = bdSummary.totalMarks
        val subCount = bdSummary.subjectCount.coerceAtLeast(res.resolvedSubjectCount())
        val avg = total.toDouble() / subCount.coerceAtLeast(1)
        val grade = bdSummary.overallGrade

        val textY = y + 16f
        canvas.drawText(SchoolFormatters.formatClassShortLabel(student.schoolClass), MARGIN + 6f, textY, rowPaint)
        canvas.drawText(student.roll, MARGIN + 62f, textY, boldPaint)
        canvas.drawText(truncateText(student.name, 22), MARGIN + 102f, textY, rowPaint)
        canvas.drawText("$subCount টি", MARGIN + 275f, textY, rowPaint)
        canvas.drawText("$total", MARGIN + 325f, textY, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", avg), MARGIN + 375f, textY, rowPaint)
        canvas.drawText(bdSummary.formattedGpa, MARGIN + 422f, textY, boldPaint)
        canvas.drawText(
          grade,
          MARGIN + 476f,
          textY,
          TextPaint(boldPaint).apply { color = if (!bdSummary.isPassed) redColor else greenColor },
        )

        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      drawCenterWatermark(canvas, logo)
      drawFooter(canvas, pageNumber)
      doc.finishPage(page)

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "শ্রেণির ফলাফল PDF তৈরি করা যায়নি।")
    }
  }

  fun exportAdmissionApplicationPdf(
    context: Context,
    application: AdmissionApplication,
    attachments: List<StoredAdmissionAttachment>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val studentBitmap = MediaDocumentHelper.decodeBase64ToBitmap(application.studentPhotoBase64)
      val safeId = application.id.ifBlank { "ADM_${System.currentTimeMillis()}" }
      val fileName = "uttargram_admission_${safeId}.pdf"

      var pageNumber = 1
      val page1 = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      val canvas = page1.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "নতুন শিক্ষার্থী ভর্তি আবেদন ফরম (শ্রেণি ৬ষ্ঠ)",
          subtitle = "আবেদন নং: $safeId • তারিখ: ${application.applicationDate.ifBlank { SchoolFormatters.todayIsoDate() }} • অবস্থা: ${application.status}",
        )

      // Top Student Photo Box (Right corner) + Name Summary (Left)
      val photoSize = 86f
      val photoBox = RectF(PAGE_WIDTH - MARGIN - photoSize, y, PAGE_WIDTH - MARGIN, y + photoSize + 14f)
      canvas.drawRoundRect(photoBox, 6f, 6f, Paint().apply { color = softBgColor })
      canvas.drawRoundRect(
        photoBox,
        6f,
        6f,
        Paint().apply {
          color = borderColor
          style = Paint.Style.STROKE
          strokeWidth = 1f
        },
      )
      if (studentBitmap != null) {
        val imgRect = RectF(photoBox.left + 4f, photoBox.top + 4f, photoBox.right - 4f, photoBox.top + photoSize - 4f)
        canvas.drawBitmap(studentBitmap, null, imgRect, null)
      }
      val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 8f
      }
      canvas.drawText("শিক্ষার্থীর ছবি", photoBox.left + 16f, photoBox.bottom - 5f, capPaint)

      val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 9.5f
      }
      val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 10.5f
        typeface = Typeface.DEFAULT_BOLD
      }

      val leftMaxW = PAGE_WIDTH - MARGIN * 2 - photoSize - 16f
      val basicRows =
        listOf(
          "শিক্ষার্থীর নাম (বাংলা)" to application.name,
          "ইংরেজি নাম" to application.englishName.ifBlank { "-" },
          "জন্ম তারিখ ও লিঙ্গ" to "${application.dob.ifBlank { "-" }} (${application.gender.ifBlank { "-" }})",
          "জন্ম নিবন্ধন নম্বর" to application.birthRegNo.ifBlank { "-" },
        )
      basicRows.forEach { (lbl, value) ->
        canvas.drawText("$lbl:", MARGIN, y + 12f, labelPaint)
        y = drawWrappedText(canvas, value, MARGIN + 126f, y + 2f, leftMaxW - 126f, valuePaint) + 8f
      }

      y = maxOf(y, photoBox.bottom + 14f)

      // Parent & NID Card
      val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }
      val linePaint = Paint().apply {
        color = borderColor
        strokeWidth = 0.8f
      }

      canvas.drawText("পিতা-মাতা, অভিভাবক ও ঠিকানার বিবরণ", MARGIN, y, sectionTitlePaint)
      y += 6f
      canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      y += 14f

      val detailRows =
        listOf(
          "পিতার নাম" to application.father,
          "পিতার ভোটার আইডি (NID)" to application.fatherNid.ifBlank { "সংযুক্ত নেই" },
          "মাতার নাম" to application.mother.ifBlank { "-" },
          "মাতার ভোটার আইডি (NID)" to application.motherNid.ifBlank { "সংযুক্ত নেই" },
          "অভিভাবক ও সম্পর্ক" to "${application.guardian.ifBlank { application.father }} (${application.relation})",
          "মোবাইল নম্বর" to application.phone,
          "পূর্ববর্তী বিদ্যালয়" to application.previousSchool.ifBlank { "-" },
          "স্থায়ী ও বর্তমান ঠিকানা" to application.address.ifBlank { "-" },
        )

      detailRows.forEachIndexed { idx, (lbl, value) ->
        if (idx % 2 == 0) {
          canvas.drawRect(MARGIN, y - 4f, PAGE_WIDTH - MARGIN, y + 18f, Paint().apply { color = softBgColor })
        }
        canvas.drawText("$lbl:", MARGIN + 6f, y + 10f, labelPaint)
        y = drawWrappedText(canvas, value, MARGIN + 165f, y, CONTENT_WIDTH - 170f, valuePaint) + 8f
      }

      y += 10f
      canvas.drawText("সংযুক্ত কাগজপত্র ও ডকুমেন্ট তালিকা", MARGIN, y, sectionTitlePaint)
      y += 6f
      canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      y += 14f

      val docStatusRows =
        listOf(
          "১. শিক্ষার্থীর ছবির PDF" to application.photoPdfName,
          "২. বাবা-মায়ের ভোটার আইডির PDF" to application.parentsNidPdfName,
          "৩. শিক্ষার্থীর জন্ম নিবন্ধনের PDF" to application.birthRegPdfName,
          "৪. পঞ্চম শ্রেণীর সার্টিফিকেটের PDF" to application.class5CertPdfName,
          "৫. প্রত্যয়ন পত্রের PDF" to application.testimonialPdfName,
        )
      docStatusRows.forEach { (lbl, docName) ->
        val attachedText = if (docName.isNotBlank()) "সংযুক্ত ($docName)" else "সংযুক্ত নয়"
        val statusColor = if (docName.isNotBlank()) greenColor else mutedColor
        canvas.drawText(lbl, MARGIN + 6f, y + 10f, valuePaint)
        canvas.drawText(
          truncateText(attachedText, 38),
          MARGIN + 230f,
          y + 10f,
          TextPaint(labelPaint).apply { color = statusColor; typeface = Typeface.DEFAULT_BOLD },
        )
        y += 20f
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page1)

      // Append stored attachment pages (PDF or Image) directly into the downloadable application PDF
      attachments.forEach { att ->
        if (!att.file.exists()) return@forEach
        if (att.file.extension.equals("pdf", ignoreCase = true)) {
          runCatching {
            ParcelFileDescriptor.open(att.file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
              PdfRenderer(pfd).use { renderer ->
                val maxPages = renderer.pageCount.coerceAtMost(4)
                for (pIdx in 0 until maxPages) {
                  pageNumber++
                  val rPage = renderer.openPage(pIdx)
                  val renderScale = 2
                  val bmpW = (rPage.width * renderScale).coerceIn(400, 1200)
                  val bmpH = (rPage.height * renderScale).coerceIn(500, 1700)
                  val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                  bmp.eraseColor(Color.WHITE)
                  rPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  rPage.close()

                  val attPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                  val attCanvas = attPage.canvas
                  attCanvas.drawText(
                    "সংযুক্তি: ${att.labelBn} (${att.fileName}) — পৃষ্ঠা ${pIdx + 1}",
                    MARGIN,
                    MARGIN + 10f,
                    sectionTitlePaint,
                  )
                  val dst = fitRectInside(bmp.width, bmp.height, MARGIN, MARGIN + 24f, CONTENT_WIDTH, PAGE_HEIGHT - MARGIN - 64f)
                  attCanvas.drawBitmap(bmp, null, dst, null)
                  bmp.recycle()
                  drawFooter(attCanvas, pageNumber)
                  doc.finishPage(attPage)
                }
              }
            }
          }
        } else {
          runCatching {
            val bmp = BitmapFactory.decodeFile(att.file.absolutePath)
            if (bmp != null) {
              pageNumber++
              val attPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
              val attCanvas = attPage.canvas
              attCanvas.drawText(
                "সংযুক্তি: ${att.labelBn} (${att.fileName})",
                MARGIN,
                MARGIN + 10f,
                sectionTitlePaint,
              )
              val dst = fitRectInside(bmp.width, bmp.height, MARGIN, MARGIN + 24f, CONTENT_WIDTH, PAGE_HEIGHT - MARGIN - 64f)
              attCanvas.drawBitmap(bmp, null, dst, null)
              bmp.recycle()
              drawFooter(attCanvas, pageNumber)
              doc.finishPage(attPage)
            }
          }
        }
      }

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      studentBitmap?.recycle()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "ভর্তি আবেদন PDF তৈরি করা যায়নি।")
    }
  }

  fun exportAdmitCardPdf(
    context: Context,
    studentName: String,
    schoolClass: String,
    roll: String,
    fatherOrGuardian: String,
    examType: String,
    examRoutinesForClass: List<ExamRoutineEntry>,
    studentPhotoBase64: String = "",
    isAdmin: Boolean = false,
    onFeedback: (String) -> Unit,
    customInstructions: List<String>? = null,
  ) {
    if (!isAdmin) {
      onFeedback("এডমিট কার্ড শুধুমাত্র এডমিন ডাউনলোড করতে পারবেন।")
      return
    }
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val studentPhotoBitmap = MediaDocumentHelper.decodeBase64ToBitmap(studentPhotoBase64)
      val cleanRoll = SchoolFormatters.normalizeRoll(roll).ifBlank { "0" }
      val fileName =
        "uttargram_admit_${SchoolFormatters.classToDocKey(schoolClass)}_roll_${cleanRoll}_${SchoolFormatters.examToDocKey(examType)}.pdf"

      val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
      val canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "প্রবেশপত্র (ADMIT CARD) — $examType পরীক্ষা",
          subtitle = "ইস্যু তারিখ: ${SchoolFormatters.todayIsoDate()} • ${SchoolFormatters.formatClassLabel(schoolClass)} • রোল: $roll",
        )

      val infoBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 90f)
      canvas.drawRoundRect(infoBox, 8f, 8f, Paint().apply { color = tintBlueColor })
      canvas.drawRoundRect(
        infoBox,
        8f,
        8f,
        Paint().apply {
          color = navyColor
          style = Paint.Style.STROKE
          strokeWidth = 1.2f
        },
      )

      val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 9.0f
      }
      val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 10.5f
        typeface = Typeface.DEFAULT_BOLD
      }

      // Student Passport Photo Box on right side of infoBox
      val photoBoxSize = 64f
      val photoRight = PAGE_WIDTH - MARGIN - 10f
      val photoLeft = photoRight - photoBoxSize
      val photoTop = y + 7f
      val photoBottom = photoTop + 66f
      val photoRect = RectF(photoLeft, photoTop, photoRight, photoBottom)
      canvas.drawRoundRect(photoRect, 5f, 5f, Paint().apply { color = Color.WHITE })
      canvas.drawRoundRect(
        photoRect,
        5f,
        5f,
        Paint().apply {
          color = borderColor
          style = Paint.Style.STROKE
          strokeWidth = 0.9f
        },
      )
      if (studentPhotoBitmap != null) {
        val imgRect = RectF(photoLeft + 2.5f, photoTop + 2.5f, photoRight - 2.5f, photoBottom - 2.5f)
        canvas.drawBitmap(studentPhotoBitmap, null, imgRect, null)
      } else {
        val phPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = mutedColor
          textSize = 7.5f
          textAlign = Paint.Align.CENTER
        }
        canvas.drawText("শিক্ষার্থীর", photoRect.centerX(), photoRect.centerY() - 3f, phPaint)
        canvas.drawText("ছবি", photoRect.centerX(), photoRect.centerY() + 7f, phPaint)
      }
      val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 7.0f
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("পরীক্ষার্থীর ছবি", photoRect.centerX(), y + 83f, capPaint)

      canvas.drawText("পরীক্ষার্থীর নাম:", MARGIN + 12f, y + 24f, labelPaint)
      canvas.drawText(truncateText(studentName, 24), MARGIN + 94f, y + 24f, valPaint)

      canvas.drawText("পিতা / অভিভাবক:", MARGIN + 12f, y + 46f, labelPaint)
      canvas.drawText(truncateText(fatherOrGuardian.ifBlank { "-" }, 24), MARGIN + 94f, y + 46f, valPaint)

      canvas.drawText("শ্রেণি ও রোল নং:", MARGIN + 12f, y + 68f, labelPaint)
      canvas.drawText("${SchoolFormatters.formatClassLabel(schoolClass)} • রোল $roll", MARGIN + 94f, y + 68f, valPaint)

      canvas.drawText("পরীক্ষার নাম:", MARGIN + 266f, y + 24f, labelPaint)
      canvas.drawText(truncateText(examType, 14), MARGIN + 332f, y + 24f, valPaint)
      canvas.drawText("কেন্দ্র / বিদ্যালয়:", MARGIN + 266f, y + 46f, labelPaint)
      canvas.drawText("নিজ বিদ্যালয়", MARGIN + 332f, y + 46f, valPaint)
      canvas.drawText("EIIN কোড:", MARGIN + 266f, y + 68f, labelPaint)
      canvas.drawText(SchoolOfficialInfo.EIIN_BN, MARGIN + 332f, y + 68f, valPaint)

      y += 108f

      val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText("নির্ধারিত পরীক্ষার সময়সূচি:", MARGIN, y, secPaint)
      y += 10f

      canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, Paint().apply { color = navyColor })
      val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 9f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText("তারিখ", MARGIN + 8f, y + 15f, hPaint)
      canvas.drawText("সময়", MARGIN + 115f, y + 15f, hPaint)
      canvas.drawText("বিষয়", MARGIN + 245f, y + 15f, hPaint)
      canvas.drawText("হল / কক্ষ", MARGIN + 435f, y + 15f, hPaint)
      y += 22f

      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.5f }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      val sortedRoutines = examRoutinesForClass.sortedBy { it.examDate }
      val rowHeight = if (sortedRoutines.size > 10) 19f else 22f
      val rowTextOffset = if (sortedRoutines.size > 10) 13.5f else 15f
      if (sortedRoutines.isEmpty()) {
        canvas.drawText("প্রধান শিক্ষক কর্তৃক প্রকাশিত পরীক্ষার রুটিন অনুযায়ী উপস্থিত থাকতে হবে।", MARGIN + 8f, y + 18f, rowPaint)
        y += 28f
      } else {
        val matrixByDate = SchoolDefaultSeeds.DEFAULT_ANNUAL_2026_EXAM_MATRIX.associateBy { it.isoDate }
        sortedRoutines.take(14).forEachIndexed { idx, entry ->
          if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowPaint)
          val mRow = matrixByDate[entry.examDate]
          val dateCell = if (mRow != null) "${mRow.displayDateBn} (${mRow.dayNameBn})" else entry.examDate
          val timeCell =
            if (entry.timeRange == SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_RANGE) "সকাল ১০:০০ - ১:০০"
            else entry.timeRange
          canvas.drawText(truncateText(dateCell, 22), MARGIN + 8f, y + rowTextOffset, rowPaint)
          canvas.drawText(truncateText(timeCell, 22), MARGIN + 115f, y + rowTextOffset, rowPaint)
          canvas.drawText(truncateText(entry.subject, 28), MARGIN + 245f, y + rowTextOffset, rowPaint)
          canvas.drawText(truncateText(entry.room.ifBlank { "-" }, 14), MARGIN + 435f, y + rowTextOffset, rowPaint)
          y += rowHeight
          canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        }
      }

      y += 14f
      canvas.drawText("বিশেষ নির্দেশাবলি ও পরীক্ষার্থীর করণীয়:", MARGIN, y, secPaint)
      y += 12f
      val rulePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 8.5f }
      val admitRules =
        customInstructions?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
          ?: SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN
      admitRules.forEach { rule ->
        if (y < PAGE_HEIGHT - 102f) {
          y = drawWrappedText(canvas, rule, MARGIN + 6f, y, CONTENT_WIDTH - 12f, rulePaint) + 3f
        }
      }

      // Signature area
      val signY = PAGE_HEIGHT - 84f
      canvas.drawLine(MARGIN + 10f, signY, MARGIN + 155f, signY, linePaint)
      canvas.drawText("শ্রেণি শিক্ষকের স্বাক্ষর", MARGIN + 30f, signY + 14f, labelPaint)

      canvas.drawLine(PAGE_WIDTH - MARGIN - 165f, signY, PAGE_WIDTH - MARGIN - 10f, signY, linePaint)
      canvas.drawText("প্রধান শিক্ষকের স্বাক্ষর ও সিল", PAGE_WIDTH - MARGIN - 155f, signY + 14f, labelPaint)

      drawCenterWatermark(canvas, logo)
      drawFooter(canvas, 1)
      doc.finishPage(page)

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      studentPhotoBitmap?.recycle()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "প্রবেশপত্র PDF তৈরি করা যায়নি।")
    }
  }

  fun exportFeeReceiptPdf(
    context: Context,
    payment: FeePaymentRecord,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val receiptDisplay = payment.receiptNumber.ifBlank { "DRAFT-${payment.id.take(6).uppercase(Locale.US)}" }
      val fileName = "uttargram_fee_receipt_${receiptDisplay.replace(Regex("[^A-Za-z0-9_\\-]"), "_")}.pdf"

      val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
      val canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "বিদ্যালয় ফি প্রদানের অফিশিয়াল রশিদ (FEE RECEIPT)",
          subtitle = "রশিদ নং: $receiptDisplay • তারিখ: ${payment.paymentDate} • অবস্থা: ${SchoolFormatters.paymentStatusLabelBn(payment.status)}",
        )

      val statusBg = if (payment.status == "verified") tintBlueColor else softBgColor
      val box = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 250f)
      canvas.drawRoundRect(box, 10f, 10f, Paint().apply { color = statusBg })
      canvas.drawRoundRect(
        box,
        10f,
        10f,
        Paint().apply {
          color = navyColor
          style = Paint.Style.STROKE
          strokeWidth = 1.2f
        },
      )

      val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedColor; textSize = 10f }
      val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      val rows = listOf(
        "রশিদ নম্বর" to receiptDisplay,
        "শিক্ষার্থীর নাম" to payment.studentName,
        "শ্রেণি ও রোল" to "${SchoolFormatters.formatClassLabel(payment.schoolClass)} • রোল ${payment.roll}",
        "ফি-র ধরন" to payment.feeType,
        "পেমেন্ট মাধ্যম" to payment.paymentMethod,
        "পরিশোধিত টাকার পরিমাণ" to "${payment.amountBdt} টাকা (BDT)",
        "TrxID / ব্যাংক স্লিপ নং" to payment.transactionId,
        "প্রেরকের হিসাব / নম্বর" to payment.payerAccountMasked.ifBlank { "-" },
        "যাচাই অবস্থা" to SchoolFormatters.paymentStatusLabelBn(payment.status),
        "মন্তব্য" to payment.note.ifBlank { "-" },
      )

      var rowY = y + 22f
      rows.forEachIndexed { idx, (lbl, v) ->
        canvas.drawText("$lbl:", MARGIN + 16f, rowY, labelPaint)
        val vPaint = if (idx == 5) TextPaint(valPaint).apply { color = greenColor; textSize = 12.5f } else valPaint
        canvas.drawText(truncateText(v, 44), MARGIN + 175f, rowY, vPaint)
        if (idx < rows.lastIndex) {
          canvas.drawLine(MARGIN + 12f, rowY + 7f, PAGE_WIDTH - MARGIN - 12f, rowY + 7f, linePaint)
        }
        rowY += 23f
      }

      y += 276f
      canvas.drawText(
        "বি.দ্র.: এই রশিদটি ডিজিটাল পদ্ধতিতে প্রস্তুত। বিদ্যালয়ের হিসাব যাচাই সাপেক্ষে চূড়ান্ত অনুমোদন কার্যকর হয়।",
        MARGIN,
        y,
        labelPaint,
      )

      val signY = y + 70f
      canvas.drawLine(PAGE_WIDTH - MARGIN - 175f, signY, PAGE_WIDTH - MARGIN - 10f, signY, linePaint)
      val verifierText =
        if (payment.verifiedByName.isNotBlank()) "হিসাব রক্ষক / এডমিন (${payment.verifiedByName})"
        else "আদায়কারীর / প্রধান শিক্ষকের স্বাক্ষর"
      canvas.drawText(verifierText, PAGE_WIDTH - MARGIN - 180f, signY + 15f, labelPaint)

      drawFooter(canvas, 1)
      doc.finishPage(page)

      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "ফি রশিদ PDF তৈরি করা যায়নি।")
    }
  }

  fun exportClassRoutinePdf(
    context: Context,
    schoolClass: String,
    selectedDay: String,
    slots: List<ClassRoutineSlot>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val clsLabel = if (schoolClass == "all") "সকল শ্রেণি (৬ষ্ঠ–১০ম)" else SchoolFormatters.formatClassLabel(schoolClass)
      val dayLabel = if (selectedDay == "all") "সকল কার্যদিবস" else selectedDay
      val fileName = "uttargram_class_routine_${if (schoolClass == "all") "all" else SchoolFormatters.classToDocKey(schoolClass)}.pdf"

      val sorted = slots.sortedWith(
        compareBy(
          { DAYS_OF_WEEK.indexOf(it.dayOfWeek) },
          { it.periodNumber },
          { SCHOOL_CLASSES.indexOf(it.schoolClass) },
        )
      )

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "সাপ্তাহিক ক্লাস রুটিন",
          subtitle = "$clsLabel • $dayLabel • মোট পিরিয়ড: ${sorted.size}টি",
        )

      y = drawClassRoutineTableHeader(canvas, y)
      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9f }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      sorted.forEachIndexed { idx, slot ->
        if (y > PAGE_HEIGHT - 64f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "সাপ্তাহিক ক্লাস রুটিন (পৃষ্ঠা $pageNumber)",
              subtitle = "$clsLabel • $dayLabel",
            )
          y = drawClassRoutineTableHeader(canvas, y)
        }
        val rH = 22f
        if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rH, altRowPaint)
        val ty = y + 15f
        canvas.drawText(slot.dayOfWeek, MARGIN + 6f, ty, rowPaint)
        canvas.drawText(SchoolFormatters.formatClassShortLabel(slot.schoolClass), MARGIN + 72f, ty, boldPaint)
        canvas.drawText("${slot.periodNumber}ম", MARGIN + 124f, ty, rowPaint)
        canvas.drawText(truncateText(slot.timeRange, 16), MARGIN + 158f, ty, rowPaint)
        canvas.drawText(truncateText(slot.subject, 20), MARGIN + 252f, ty, boldPaint)
        canvas.drawText(truncateText(slot.teacherName.ifBlank { "-" }, 20), MARGIN + 382f, ty, rowPaint)
        y += rH
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "ক্লাস রুটিন PDF তৈরি করা যায়নি।")
    }
  }

  private fun drawClassRoutineTableHeader(canvas: Canvas, y: Float): Float {
    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, Paint().apply { color = navyColor })
    val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9f
      typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("বার", MARGIN + 6f, y + 16f, hPaint)
    canvas.drawText("শ্রেণি", MARGIN + 72f, y + 16f, hPaint)
    canvas.drawText("পিরিয়ড", MARGIN + 116f, y + 16f, hPaint)
    canvas.drawText("সময়", MARGIN + 158f, y + 16f, hPaint)
    canvas.drawText("বিষয়", MARGIN + 252f, y + 16f, hPaint)
    canvas.drawText("শিক্ষক", MARGIN + 382f, y + 16f, hPaint)
    return y + 24f
  }

  fun exportSscCoachingRoutinePdf(
    context: Context,
    selectedBatch: String,
    selectedDay: String,
    slots: List<SscCoachingSlot>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val batchLabel = if (selectedBatch == "all") "সকল ব্যাচ (বিজ্ঞান ও মানবিক)" else "ব্যাচ: $selectedBatch"
      val dayLabel = if (selectedDay == "all") "সকল কার্যদিবস" else selectedDay
      val fileName = "uttargram_ssc_coaching_routine.pdf"

      val sorted = slots.sortedWith(
        compareBy(
          { DAYS_OF_WEEK.indexOf(it.dayOfWeek) },
          { SchoolFormatters.parseRoutineStartMinutes(it.timeRange) ?: Int.MAX_VALUE },
          { it.batchName },
        )
      )

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = SchoolDefaultSeeds.SSC_COACHING_TITLE_BN,
          subtitle = "$batchLabel • $dayLabel • মোট ক্লাস: ${sorted.size}টি",
        )

      y = drawSscCoachingTableHeader(canvas, y)
      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9f }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      sorted.forEachIndexed { idx, slot ->
        if (y > PAGE_HEIGHT - 84f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "${SchoolDefaultSeeds.SSC_COACHING_TITLE_BN} (পৃষ্ঠা $pageNumber)",
              subtitle = "$batchLabel • $dayLabel",
            )
          y = drawSscCoachingTableHeader(canvas, y)
        }
        val rH = 22f
        if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rH, altRowPaint)
        val ty = y + 15f
        canvas.drawText(slot.dayOfWeek, MARGIN + 6f, ty, rowPaint)
        canvas.drawText(truncateText(slot.batchName, 11), MARGIN + 68f, ty, boldPaint)
        canvas.drawText(truncateText(slot.timeRange, 15), MARGIN + 132f, ty, rowPaint)
        canvas.drawText(truncateText(slot.subject, 22), MARGIN + 224f, ty, boldPaint)
        canvas.drawText(truncateText(slot.teacherName.ifBlank { "-" }, 18), MARGIN + 356f, ty, rowPaint)
        canvas.drawText(truncateText(slot.room.ifBlank { "-" }, 12), MARGIN + 462f, ty, rowPaint)
        y += rH
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      y += 10f
      if (y > PAGE_HEIGHT - 84f) {
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = page.canvas
        y =
          drawSchoolHeader(
            canvas = canvas,
            logo = logo,
            reportTitle = "${SchoolDefaultSeeds.SSC_COACHING_TITLE_BN} (নির্দেশনা)",
            subtitle = "$batchLabel • $dayLabel",
          )
      }
      val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedColor; textSize = 8.5f }
      drawWrappedText(
        canvas = canvas,
        text = SchoolDefaultSeeds.SSC_COACHING_MASTER_NOTES_BN,
        x = MARGIN,
        y = y,
        maxWidth = PAGE_WIDTH - MARGIN * 2,
        paint = notePaint,
      )

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "এসএসসি কোচিং রুটিন PDF তৈরি করা যায়নি।")
    }
  }

  private fun drawSscCoachingTableHeader(canvas: Canvas, y: Float): Float {
    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, Paint().apply { color = navyColor })
    val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9f
      typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("বার", MARGIN + 6f, y + 16f, hPaint)
    canvas.drawText("ব্যাচ", MARGIN + 68f, y + 16f, hPaint)
    canvas.drawText("সময়", MARGIN + 132f, y + 16f, hPaint)
    canvas.drawText("বিষয়", MARGIN + 224f, y + 16f, hPaint)
    canvas.drawText("শিক্ষক", MARGIN + 356f, y + 16f, hPaint)
    canvas.drawText("কক্ষ", MARGIN + 462f, y + 16f, hPaint)
    return y + 24f
  }

  fun exportExamRoutinePdf(
    context: Context,
    schoolClass: String,
    examType: String,
    entries: List<ExamRoutineEntry>,
    onFeedback: (String) -> Unit,
    customInstructions: List<String>? = null,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val isAllClasses = schoolClass == "all"
      val classDocKey = if (isAllClasses) "all" else SchoolFormatters.classToDocKey(schoolClass)
      val clsLabel =
        when {
          !isAllClasses -> SchoolFormatters.formatClassLabel(schoolClass)
          examType == "নির্বাচনী" -> "১০ম শ্রেণি (নির্বাচনী)"
          else -> "সকল শ্রেণি (৬ষ্ঠ–১০ম)"
        }
      val fileName = "uttargram_exam_routine_${classDocKey}_${SchoolFormatters.examToDocKey(examType)}.pdf"
      val sorted =
        entries.sortedWith(
          compareBy<ExamRoutineEntry> { it.examDate }
            .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
        )
      val matrixByDate = SchoolDefaultSeeds.ALL_EXAM_DATE_MATRIX

      fun drawExamTableHeader(c: Canvas, topY: Float): Float {
        c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 24f, Paint().apply { color = navyColor })
        val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 9.0f
          typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("তারিখ ও বার", MARGIN + 6f, topY + 16f, hPaint)
        c.drawText("শ্রেণি", MARGIN + 126f, topY + 16f, hPaint)
        c.drawText("সময়", MARGIN + 174f, topY + 16f, hPaint)
        c.drawText("বিষয়", MARGIN + 286f, topY + 16f, hPaint)
        c.drawText("কক্ষ", MARGIN + 462f, topY + 16f, hPaint)
        return topY + 24f
      }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "$examType পরীক্ষা — ২০২৬ (পরীক্ষার সময়সূচি)",
          subtitle = "$clsLabel • ${SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN} • মোট: ${sorted.size}টি",
        )

      y = drawExamTableHeader(canvas, y)

      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.0f }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD; color = navyColor }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      sorted.forEachIndexed { idx, entry ->
        if (y > PAGE_HEIGHT - 64f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawSchoolHeader(
            canvas,
            logo,
            "$examType পরীক্ষা — ২০২৬ (পৃষ্ঠা $pageNumber)",
            "$clsLabel • ${SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN}",
          )
          y = drawExamTableHeader(canvas, y)
        }
        val rH = 22f
        if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rH, altRowPaint)
        val mRow = matrixByDate[entry.examDate]
        val dateText = if (mRow != null) "${mRow.displayDateBn} (${mRow.dayNameBn})" else entry.examDate
        val timeText =
          if (entry.timeRange == SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_RANGE) "সকাল ১০:০০ - ১:০০"
          else entry.timeRange
        canvas.drawText(truncateText(dateText, 22), MARGIN + 6f, y + 15f, rowPaint)
        canvas.drawText(SchoolFormatters.formatClassShortLabel(entry.schoolClass), MARGIN + 126f, y + 15f, boldPaint)
        canvas.drawText(truncateText(timeText, 20), MARGIN + 174f, y + 15f, rowPaint)
        canvas.drawText(truncateText(entry.subject, 28), MARGIN + 286f, y + 15f, rowPaint)
        canvas.drawText(truncateText(entry.room.ifBlank { "-" }, 12), MARGIN + 462f, y + 15f, rowPaint)
        y += rH
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      if (y > PAGE_HEIGHT - 160f) {
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = page.canvas
        y = drawSchoolHeader(
          canvas,
          logo,
          "$examType পরীক্ষা — ২০২৬ (নির্দেশাবলি)",
          "$clsLabel • ${SchoolOfficialInfo.NAME_BN}",
        )
      }

      y += 14f
      val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = redColor
        textSize = 10.5f
        typeface = Typeface.DEFAULT_BOLD
      }
      canvas.drawText("বিশেষ নির্দেশাবলি:", MARGIN, y, secPaint)
      y += 12f
      val instructions =
        customInstructions?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
          ?: if (examType == "নির্বাচনী") SchoolDefaultSeeds.NIRBACHONI_EXAM_INSTRUCTIONS_BN
          else SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN
      instructions.forEach { rule ->
        y = drawWrappedText(canvas, rule, MARGIN + 6f, y, CONTENT_WIDTH - 12f, rowPaint) + 3f
      }

      y += 26f
      if (y < PAGE_HEIGHT - 55f) {
        canvas.drawLine(PAGE_WIDTH - MARGIN - 165f, y, PAGE_WIDTH - MARGIN - 10f, y, linePaint)
        canvas.drawText("প্রধান শিক্ষক", PAGE_WIDTH - MARGIN - 115f, y + 14f, boldPaint)
        canvas.drawText(SchoolOfficialInfo.NAME_BN, PAGE_WIDTH - MARGIN - 155f, y + 26f, rowPaint)
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "পরীক্ষার রুটিন PDF তৈরি করা যায়নি।")
    }
  }

  fun exportExamSyllabusPdf(
    context: Context,
    schoolClass: String,
    examType: String,
    entries: List<ExamSyllabusEntry>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val fileName = "uttargram_syllabus_${SchoolFormatters.classToDocKey(schoolClass)}_${SchoolFormatters.examToDocKey(examType)}.pdf"
      val sorted = entries.sortedBy { it.subject }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "পরীক্ষার সিলেবাস ও নম্বর বণ্টন",
          subtitle = "${SchoolFormatters.formatClassLabel(schoolClass)} • পরীক্ষা: $examType • মোট বিষয়: ${sorted.size}টি",
        )

      val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }
      val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        textSize = 9.5f
        typeface = Typeface.DEFAULT_BOLD
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.5f }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.8f }

      sorted.forEach { syl ->
        if (y > PAGE_HEIGHT - 120f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawSchoolHeader(canvas, logo, "পরীক্ষার সিলেবাস (পৃষ্ঠা $pageNumber)", "${SchoolFormatters.formatClassLabel(schoolClass)} • $examType")
        }
        canvas.drawText(syl.subject, MARGIN, y + 12f, titlePaint)
        y += 16f
        if (syl.marksDistribution.isNotBlank()) {
          canvas.drawText("নম্বর বণ্টন: ${syl.marksDistribution}", MARGIN, y + 10f, badgePaint)
          y += 15f
        }
        y = drawWrappedText(canvas, "পাঠ্যসূচি: ${syl.topics}", MARGIN, y, CONTENT_WIDTH, bodyPaint) + 8f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 10f
      }

      // Subject-wise Marks Distribution Table (২০২৬ ও ২০২৭ শিক্ষাবর্ষ)
      val marksRows: List<MarksDistributionRow> =
        if (schoolClass in listOf("৬", "৭", "৮")) SchoolDefaultSeeds.DEFAULT_MARKS_DISTRIBUTION_6_TO_8
        else SchoolDefaultSeeds.DEFAULT_MARKS_DISTRIBUTION_9_TO_10
      val marksHeading =
        if (schoolClass in listOf("৬", "৭", "৮")) "বিষয়ভিত্তিক পরীক্ষার নম্বর বণ্টন (৬ষ্ঠ – ৮ম শ্রেণি)"
        else "বিষয়ভিত্তিক পরীক্ষার নম্বর বণ্টন (৯ম – ১০ম শ্রেণি — বিজ্ঞান ও মানবিক)"

      fun drawMarksTableHeader(c: Canvas, topY: Float): Float {
        c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f, Paint().apply { color = navyColor })
        val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 8.5f
          typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("বিষয়", MARGIN + 6f, topY + 15f, hPaint)
        c.drawText("পূর্ণমান", MARGIN + 178f, topY + 15f, hPaint)
        c.drawText("সৃজনশীল / রচনামূলক", MARGIN + 220f, topY + 15f, hPaint)
        c.drawText("বহুনির্বাচনি (MCQ)", MARGIN + 356f, topY + 15f, hPaint)
        c.drawText("ব্যবহারিক", MARGIN + 462f, topY + 15f, hPaint)
        return topY + 22f
      }

      if (y > PAGE_HEIGHT - 160f) {
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = page.canvas
        y = drawSchoolHeader(canvas, logo, "নম্বর বণ্টন (পৃষ্ঠা $pageNumber)", "${SchoolFormatters.formatClassLabel(schoolClass)} • ২০২৬–২০২৭ শিক্ষাবর্ষ")
      } else {
        y += 6f
      }

      canvas.drawText(marksHeading, MARGIN, y + 12f, titlePaint)
      y += 18f
      y = drawMarksTableHeader(canvas, y)

      val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 8.2f }
      val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 8.2f
        typeface = Typeface.DEFAULT_BOLD
      }
      var lastGroup = ""
      marksRows.forEachIndexed { idx, row ->
        if (y > PAGE_HEIGHT - 80f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawSchoolHeader(canvas, logo, marksHeading, "${SchoolFormatters.formatClassLabel(schoolClass)} • পৃষ্ঠা $pageNumber")
          y = drawMarksTableHeader(canvas, y)
        }
        if (row.groupLabel.isNotBlank() && row.groupLabel != lastGroup && schoolClass !in listOf("৬", "৭", "৮")) {
          lastGroup = row.groupLabel
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, Paint().apply { color = tintBlueColor })
          canvas.drawText(row.groupLabel, MARGIN + 6f, y + 13f, cellBoldPaint)
          y += 18f
        }
        if (idx % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, Paint().apply { color = softBgColor })
        }
        canvas.drawText(truncateText(row.subject, 28), MARGIN + 6f, y + 14f, cellBoldPaint)
        canvas.drawText(row.fullMarks, MARGIN + 182f, y + 14f, cellPaint)
        canvas.drawText(truncateText(row.creativeOrWritten, 24), MARGIN + 220f, y + 14f, cellPaint)
        canvas.drawText(truncateText(row.mcq, 18), MARGIN + 356f, y + 14f, cellPaint)
        canvas.drawText(truncateText(row.practical, 15), MARGIN + 462f, y + 14f, cellPaint)
        canvas.drawLine(MARGIN, y + 20f, PAGE_WIDTH - MARGIN, y + 20f, linePaint)
        y += 20f
      }

      y += 10f
      if (y > PAGE_HEIGHT - 95f) {
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = page.canvas
        y = drawSchoolHeader(canvas, logo, marksHeading, "বিশেষ নির্দেশনা • পৃষ্ঠা $pageNumber")
      }
      canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f, Paint().apply { color = Color.rgb(254, 249, 195) })
      drawWrappedText(
        canvas = canvas,
        text = SchoolDefaultSeeds.SYLLABUS_SPECIAL_NOTE_BN,
        x = MARGIN + 8f,
        y = y + 8f,
        maxWidth = CONTENT_WIDTH - 16f,
        paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 8.5f },
      )

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "সিলেবাস PDF তৈরি করা যায়নি।")
    }
  }

  fun exportLetterheadPadPdf(
    context: Context,
    document: LetterheadDocument,
    tableData: LetterheadTableData,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val safeTitle =
        document.title
          .trim()
          .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
          .trim('_')
          .take(28)
          .ifEmpty { "pad_doc" }
      val fileName = "uttargram_pad_${safeTitle}_${System.currentTimeMillis() % 10000}.pdf"

      val padNavy = Color.rgb(26, 60, 109)
      val padRed = Color.rgb(185, 28, 28)
      val padGold = Color.rgb(180, 130, 30)
      val white = Color.WHITE

      fun drawPadHeader(c: Canvas, isContinuation: Boolean): Float {
        // Double ornamental border frame matching Uttargram_High_School_Letterhead_Pad-v6.docx
        val outerBorder = Paint().apply {
          color = padNavy
          style = Paint.Style.STROKE
          strokeWidth = 1.6f
        }
        val innerBorder = Paint().apply {
          color = borderColor
          style = Paint.Style.STROKE
          strokeWidth = 0.7f
        }
        c.drawRect(18f, 18f, PAGE_WIDTH - 18f, PAGE_HEIGHT - 18f, outerBorder)
        c.drawRect(22f, 22f, PAGE_WIDTH - 22f, PAGE_HEIGHT - 22f, innerBorder)

        // Subtle watermark logo in center
        if (logo != null) {
          val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 18 }
          val wmSize = 230f
          val wmRect = RectF(
            (PAGE_WIDTH - wmSize) / 2f,
            (PAGE_HEIGHT - wmSize) / 2f + 20f,
            (PAGE_WIDTH + wmSize) / 2f,
            (PAGE_HEIGHT + wmSize) / 2f + 20f,
          )
          c.drawBitmap(logo, null, wmRect, wmPaint)
        }

        var y = 34f
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = greenColor
          textSize = 10f
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
        }
        c.drawText("বিসমিল্লাহির রাহমানির রাহিম", PAGE_WIDTH / 2f, y + 8f, bismillahPaint)
        y += 14f

        if (logo != null) {
          val dst = RectF(34f, y, 92f, y + 58f)
          c.drawBitmap(logo, null, dst, null)
        }

        val officePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = padRed
          textSize = 10f
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
        }
        val schoolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = padNavy
          textSize = 17.5f
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
        }
        val addrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = slateColor
          textSize = 9.8f
          textAlign = Paint.Align.CENTER
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = padNavy
          textSize = 8.8f
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
        }

        val centerX = PAGE_WIDTH / 2f + 16f
        c.drawText("প্রধান শিক্ষক/সম্পাদকের কার্যালয়", centerX, y + 10f, officePaint)
        c.drawText(SchoolOfficialInfo.NAME_BN, centerX, y + 29f, schoolPaint)
        c.drawText("ডাকঘরঃ উত্তরগ্রাম, উপজেলাঃ মহাদেবপুর, জেলাঃ নওগাঁ ।", centerX, y + 43f, addrPaint)
        c.drawText(
          "EIIN: ১২৩৩৫১, মোবাইল নংঃ ০১৩০৯-১২৩৩৫১  |  MPO: ৮৩০৫০৬১৩০২",
          centerX,
          y + 56f,
          metaPaint,
        )
        c.drawText(
          "Email: ${SchoolOfficialInfo.OFFICIAL_EMAIL}  |  Web: www.${SchoolOfficialInfo.WEBSITE_HOST}",
          centerX,
          y + 68f,
          addrPaint.apply { textSize = 8.4f },
        )

        y += 76f
        c.drawLine(34f, y, PAGE_WIDTH - 34f, y, Paint().apply { color = padNavy; strokeWidth = 2.0f })
        c.drawLine(34f, y + 3f, PAGE_WIDTH - 34f, y + 3f, Paint().apply { color = padGold; strokeWidth = 0.9f })
        y += 14f

        if (!isContinuation) {
          val metaRowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateColor
            textSize = 9.8f
            typeface = Typeface.DEFAULT_BOLD
          }
          val refLabel =
            if (document.referenceNo.isNotBlank()) "স্মারক নং: ${document.referenceNo}"
            else "স্মারক নং: উঃদ্বিঃউঃবিঃ/২০২৬/____"
          val dateLabel = "তারিখ: ${document.docDate.ifBlank { SchoolFormatters.todayIsoDate() }}"
          c.drawText(refLabel, 36f, y, metaRowPaint)
          val datePaintRight = TextPaint(metaRowPaint).apply { textAlign = Paint.Align.RIGHT }
          c.drawText(dateLabel, PAGE_WIDTH - 36f, y, datePaintRight)
          y += 16f

          val typeEnum = LetterheadTemplateType.fromRaw(document.templateType)
          val pillW = 190f
          val pillLeft = (PAGE_WIDTH - pillW) / 2f
          c.drawRoundRect(
            RectF(pillLeft, y - 4f, pillLeft + pillW, y + 18f),
            8f,
            8f,
            Paint().apply { color = tintBlueColor },
          )
          c.drawText(
            typeEnum.titleBn,
            PAGE_WIDTH / 2f,
            y + 11f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
              color = padNavy
              textSize = 11.5f
              typeface = Typeface.DEFAULT_BOLD
              textAlign = Paint.Align.CENTER
            },
          )
          y += 28f
        }
        return y
      }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y = drawPadHeader(canvas, isContinuation = false)

      val subjectPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = padNavy
        textSize = 11.5f
        typeface = Typeface.DEFAULT_BOLD
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 41, 59)
        textSize = 10.5f
      }
      val recipientPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateColor
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
      }

      if (document.recipient.isNotBlank()) {
        y = drawWrappedText(canvas, document.recipient.trim(), MARGIN, y, CONTENT_WIDTH, recipientPaint) + 8f
      }

      if (document.title.isNotBlank()) {
        y = drawWrappedText(canvas, "বিষয়: ${document.title.trim()}", MARGIN, y, CONTENT_WIDTH, subjectPaint) + 10f
      }

      if (document.bodyText.isNotBlank()) {
        val paragraphs = document.bodyText.split("\n")
        paragraphs.forEach { para ->
          val cleanPara = para.trimEnd()
          if (cleanPara.isBlank()) {
            y += 8f
          } else {
            if (y > PAGE_HEIGHT - 90f) {
              drawFooter(canvas, pageNumber)
              doc.finishPage(page)
              pageNumber++
              page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
              canvas = page.canvas
              y = drawPadHeader(canvas, isContinuation = true)
            }
            y = drawWrappedText(canvas, cleanPara, MARGIN, y, CONTENT_WIDTH, bodyPaint) + 4f
          }
        }
        y += 8f
      }

      // Dynamic Table Grid ("ছক / কলাম / রো")
      if (document.includeTable && tableData.columns.isNotEmpty()) {
        val colCount = tableData.columns.size.coerceIn(1, 8)
        val colWidth = CONTENT_WIDTH / colCount.toFloat()
        val cellTextWidth = (colWidth - 8f).coerceAtLeast(24f)
        val tableBorderPaint = Paint().apply {
          color = slateColor
          style = Paint.Style.STROKE
          strokeWidth = 0.8f
        }
        val headerBgPaint = Paint().apply { color = padNavy }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = white
          textSize = 9.2f
          typeface = Typeface.DEFAULT_BOLD
        }
        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.rgb(30, 41, 59)
          textSize = 9.0f
        }

        fun drawTableHeaderRow(c: Canvas, topY: Float): Float {
          val headerLayouts = tableData.columns.take(colCount).map { colTitle ->
            StaticLayout.Builder.obtain(colTitle.ifBlank { "কলাম" }, 0, colTitle.ifBlank { "কলাম" }.length, headerTextPaint, cellTextWidth.toInt())
              .setAlignment(Layout.Alignment.ALIGN_NORMAL)
              .setLineSpacing(1.5f, 1.0f)
              .build()
          }
          val rowH = (headerLayouts.maxOfOrNull { it.height } ?: 14).toFloat() + 10f
          c.drawRect(MARGIN, topY, MARGIN + CONTENT_WIDTH, topY + rowH, headerBgPaint)
          c.drawRect(MARGIN, topY, MARGIN + CONTENT_WIDTH, topY + rowH, tableBorderPaint)
          for (ci in 0 until colCount) {
            val left = MARGIN + ci * colWidth
            if (ci > 0) c.drawLine(left, topY, left, topY + rowH, tableBorderPaint)
            c.save()
            c.translate(left + 4f, topY + 5f)
            headerLayouts[ci].draw(c)
            c.restore()
          }
          return topY + rowH
        }

        if (y > PAGE_HEIGHT - 120f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawPadHeader(canvas, isContinuation = true)
        }

        y = drawTableHeaderRow(canvas, y)

        tableData.rows.forEachIndexed { rIdx, rowCells ->
          val layouts = (0 until colCount).map { ci ->
            val txt = rowCells.getOrElse(ci) { "" }.ifBlank { "—" }
            StaticLayout.Builder.obtain(txt, 0, txt.length, cellTextPaint, cellTextWidth.toInt())
              .setAlignment(Layout.Alignment.ALIGN_NORMAL)
              .setLineSpacing(1.5f, 1.0f)
              .build()
          }
          val rowH = maxOf(22f, (layouts.maxOfOrNull { it.height } ?: 12).toFloat() + 10f)
          if (y + rowH > PAGE_HEIGHT - 85f) {
            drawFooter(canvas, pageNumber)
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = drawPadHeader(canvas, isContinuation = true)
            y = drawTableHeaderRow(canvas, y)
          }
          if (rIdx % 2 == 1) {
            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + rowH, Paint().apply { color = softBgColor })
          }
          canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + rowH, tableBorderPaint)
          for (ci in 0 until colCount) {
            val left = MARGIN + ci * colWidth
            if (ci > 0) canvas.drawLine(left, y, left, y + rowH, tableBorderPaint)
            canvas.save()
            canvas.translate(left + 4f, y + 5f)
            layouts[ci].draw(canvas)
            canvas.restore()
          }
          y += rowH
        }
        y += 14f
      }

      // Signature Block
      if (y > PAGE_HEIGHT - 105f) {
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        pageNumber++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = page.canvas
        y = drawPadHeader(canvas, isContinuation = true)
      }
      val sigY = maxOf(y + 26f, PAGE_HEIGHT - 115f)
      val sigLinePaint = Paint().apply { color = slateColor; strokeWidth = 1.0f }
      canvas.drawLine(PAGE_WIDTH - MARGIN - 175f, sigY, PAGE_WIDTH - MARGIN - 6f, sigY, sigLinePaint)
      canvas.drawText(
        "প্রধান শিক্ষক",
        PAGE_WIDTH - MARGIN - 90f,
        sigY + 14f,
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = padNavy
          textSize = 10.5f
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
        },
      )
      canvas.drawText(
        SchoolOfficialInfo.NAME_BN,
        PAGE_WIDTH - MARGIN - 90f,
        sigY + 27f,
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = slateColor
          textSize = 9f
          textAlign = Paint.Align.CENTER
        },
      )
      canvas.drawText(
        "মহাদেবপুর, নওগাঁ",
        PAGE_WIDTH - MARGIN - 90f,
        sigY + 39f,
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = mutedColor
          textSize = 8.5f
          textAlign = Paint.Align.CENTER
        },
      )

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "বিদ্যালয়ের প্যাড PDF তৈরি করা যায়নি।")
    }
  }

  private fun fitRectInside(srcW: Int, srcH: Int, left: Float, top: Float, maxW: Float, maxH: Float): RectF {
    if (srcW <= 0 || srcH <= 0) return RectF(left, top, left + maxW, top + maxH)
    val scale = minOf(maxW / srcW.toFloat(), maxH / srcH.toFloat())
    val w = srcW * scale
    val h = srcH * scale
    val xOffset = left + (maxW - w) / 2f
    return RectF(xOffset, top, xOffset + w, top + h)
  }

  private fun drawSchoolHeader(
    canvas: Canvas,
    logo: Bitmap?,
    reportTitle: String,
    subtitle: String,
  ): Float {
    var y = MARGIN
    if (logo != null) {
      val dst = RectF(MARGIN, y, MARGIN + 46f, y + 46f)
      canvas.drawBitmap(logo, null, dst, null)
    }
    val textStart = if (logo != null) MARGIN + 58f else MARGIN

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = navyColor
      textSize = 15f
      typeface = Typeface.DEFAULT_BOLD
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = slateColor
      textSize = 9.5f
    }
    val reportPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = navyColor
      textSize = 12f
      typeface = Typeface.DEFAULT_BOLD
    }

    canvas.drawText(SchoolOfficialInfo.NAME_BN, textStart, y + 15f, titlePaint)
    canvas.drawText(
      "${SchoolOfficialInfo.NAME_EN} • EIIN: ${SchoolOfficialInfo.EIIN_BN} (${SchoolOfficialInfo.EIIN})",
      textStart,
      y + 30f,
      subPaint,
    )
    canvas.drawText(
      "${SchoolOfficialInfo.ADDRESS_BN} • ${SchoolOfficialInfo.WEBSITE_HOST}",
      textStart,
      y + 43f,
      subPaint,
    )
    y += 56f

    canvas.drawLine(
      MARGIN,
      y,
      PAGE_WIDTH - MARGIN,
      y,
      Paint().apply {
        color = navyColor
        strokeWidth = 1.5f
      },
    )
    y += 16f
    canvas.drawText(reportTitle, MARGIN, y, reportPaint)
    y += 14f
    canvas.drawText(subtitle, MARGIN, y, subPaint)
    return y + 14f
  }

  private fun drawAttendanceTableHeader(canvas: Canvas, y: Float): Float {
    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, Paint().apply { color = navyColor })
    val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9.5f
      typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("শ্রেণি", MARGIN + 6f, y + 16f, hPaint)
    canvas.drawText("রোল", MARGIN + 64f, y + 16f, hPaint)
    canvas.drawText("শিক্ষার্থীর নাম", MARGIN + 106f, y + 16f, hPaint)
    canvas.drawText("উপস্থিত", MARGIN + 286f, y + 16f, hPaint)
    canvas.drawText("দেরি", MARGIN + 345f, y + 16f, hPaint)
    canvas.drawText("অনুপস্থিত", MARGIN + 385f, y + 16f, hPaint)
    canvas.drawText("উপস্থিতির হার", MARGIN + 445f, y + 16f, hPaint)
    return y + 24f
  }

  private fun drawClassResultHeader(canvas: Canvas, y: Float): Float {
    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, Paint().apply { color = navyColor })
    val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9.5f
      typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("শ্রেণি", MARGIN + 6f, y + 16f, hPaint)
    canvas.drawText("রোল", MARGIN + 62f, y + 16f, hPaint)
    canvas.drawText("শিক্ষার্থীর নাম", MARGIN + 102f, y + 16f, hPaint)
    canvas.drawText("বিষয়", MARGIN + 272f, y + 16f, hPaint)
    canvas.drawText("মোট", MARGIN + 325f, y + 16f, hPaint)
    canvas.drawText("গড়", MARGIN + 375f, y + 16f, hPaint)
    canvas.drawText("GPA", MARGIN + 422f, y + 16f, hPaint)
    canvas.drawText("গ্রেড", MARGIN + 472f, y + 16f, hPaint)
    return y + 24f
  }

  private fun drawFooter(canvas: Canvas, pageNumber: Int) {
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedColor
      textSize = 8.5f
    }
    canvas.drawLine(
      MARGIN,
      PAGE_HEIGHT - 36f,
      PAGE_WIDTH - MARGIN,
      PAGE_HEIGHT - 36f,
      Paint().apply {
        color = borderColor
        strokeWidth = 0.7f
      },
    )
    canvas.drawText(
      "প্রস্তুতের তারিখ: ${SchoolFormatters.todayIsoDate()} • ${SchoolOfficialInfo.NAME_BN}",
      MARGIN,
      PAGE_HEIGHT - 22f,
      footerPaint,
    )
    canvas.drawText("পৃষ্ঠা $pageNumber", PAGE_WIDTH - MARGIN - 45f, PAGE_HEIGHT - 22f, footerPaint)
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    maxWidth: Float,
    paint: TextPaint,
  ): Float {
    val layout =
      StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt())
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(2f, 1.0f)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
  }

  private fun drawCenterWatermark(canvas: Canvas, logo: Bitmap?) {
    if (logo == null) return
    val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      alpha = 22
      isFilterBitmap = true
    }
    val wmSize = 240f
    val wmRect = RectF(
      (PAGE_WIDTH - wmSize) / 2f,
      (PAGE_HEIGHT - wmSize) / 2f + 16f,
      (PAGE_WIDTH + wmSize) / 2f,
      (PAGE_HEIGHT + wmSize) / 2f + 16f,
    )
    canvas.drawBitmap(logo, null, wmRect, wmPaint)
  }

  private fun loadSchoolLogo(context: Context): Bitmap? =
    runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.school_official_logo)
    }.getOrNull()

  fun exportMeritRollListPdf(
    context: Context,
    sourceClass: String,
    targetClass: String,
    examType: String,
    rankedCandidates: List<MeritRollCandidate>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val sourceLabel = SchoolFormatters.formatClassLabel(sourceClass)
      val targetLabel =
        if (targetClass == sourceClass || targetClass.isBlank()) "শুধু রোল পুনর্নির্ধারণ ($sourceLabel)"
        else SchoolFormatters.formatClassLabel(targetClass)
      val fileName =
        "uttargram_merit_roll_${SchoolFormatters.classToDocKey(sourceClass)}_${SchoolFormatters.examToDocKey(examType)}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "মেধাক্রম (GPA ও মোট নম্বর) ও নতুন রোল নম্বর তালিকা",
          subtitle = "বর্তমান: $sourceLabel • লক্ষ্য: $targetLabel • পরীক্ষা: $examType • মোট: ${rankedCandidates.size} জন",
        )

      fun drawMeritHeader(c: Canvas, topY: Float): Float {
        c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 24f, Paint().apply { color = navyColor })
        val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 9.0f
          typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("মেধা", MARGIN + 6f, topY + 16f, hPaint)
        c.drawText("নতুন রোল", MARGIN + 46f, topY + 16f, hPaint)
        c.drawText("পূর্বের রোল", MARGIN + 104f, topY + 16f, hPaint)
        c.drawText("শিক্ষার্থীর নাম", MARGIN + 166f, topY + 16f, hPaint)
        c.drawText("মোট নম্বর", MARGIN + 356f, topY + 16f, hPaint)
        c.drawText("GPA", MARGIN + 418f, topY + 16f, hPaint)
        c.drawText("গ্রেড", MARGIN + 468f, topY + 16f, hPaint)
        return topY + 24f
      }

      y = drawMeritHeader(canvas, y)
      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.2f }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      rankedCandidates.forEachIndexed { idx, cand ->
        if (y > PAGE_HEIGHT - 64f) {
          drawCenterWatermark(canvas, logo)
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "মেধাক্রম ও নতুন রোল তালিকা (পৃষ্ঠা $pageNumber)",
              subtitle = "$sourceLabel → $targetLabel • পরীক্ষা: $examType",
            )
          y = drawMeritHeader(canvas, y)
        }

        val rowHeight = 22f
        if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altRowPaint)
        val ty = y + 15f
        canvas.drawText("${cand.meritPosition}", MARGIN + 10f, ty, boldPaint)
        canvas.drawText(
          cand.newRoll,
          MARGIN + 60f,
          ty,
          TextPaint(boldPaint).apply { color = navyColor },
        )
        canvas.drawText(cand.student.roll, MARGIN + 120f, ty, rowPaint)
        canvas.drawText(truncateText(cand.student.name, 26), MARGIN + 166f, ty, rowPaint)
        canvas.drawText("${cand.totalMarks}", MARGIN + 368f, ty, boldPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", cand.gpa), MARGIN + 416f, ty, boldPaint)
        canvas.drawText(
          cand.letterGrade,
          MARGIN + 472f,
          ty,
          TextPaint(boldPaint).apply { color = if (cand.isPassed && cand.gpa > 0.0) greenColor else redColor },
        )
        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      drawCenterWatermark(canvas, logo)
      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "মেধাক্রম রোল তালিকা PDF তৈরি করা যায়নি।")
    }
  }

  fun exportSubjectMarksPdf(
    context: Context,
    schoolClass: String,
    examType: String,
    subjectKey: String,
    subjectName: String,
    teacherName: String,
    locked: Boolean,
    maxTotal: Long,
    entries: List<com.example.data.SubjectStudentMarkEntry>,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val sorted =
        entries.sortedWith(
          compareBy(
            { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
            { it.roll },
          )
        )
      val lockLabel = if (locked) "লকড (চূড়ান্ত)" else "খসড়া (অন-লক)"
      val fileName =
        "uttargram_marks_${SchoolFormatters.classToDocKey(schoolClass)}_${SchoolFormatters.examToDocKey(examType)}_${subjectKey}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y =
        drawSchoolHeader(
          canvas = canvas,
          logo = logo,
          reportTitle = "বিষয়ভিত্তিক নম্বরপত্র — $subjectName",
          subtitle = "শ্রেণি: ${schoolClass}ম • পরীক্ষা: $examType • পূর্ণমান: $maxTotal • অবস্থা: $lockLabel",
        )

      val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.5f }
      canvas.drawText("বিষয় শিক্ষক: ${teacherName.ifBlank { "নির্ধারিত শিক্ষক" }} • মোট শিক্ষার্থী: ${sorted.size} জন", MARGIN, y, metaPaint)
      y += 14f

      fun drawSubjectTableHeader(c: Canvas, startY: Float): Float {
        c.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 24f, Paint().apply { color = navyColor })
        val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 9f
          typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText("রোল", MARGIN + 6f, startY + 16f, hPaint)
        c.drawText("শিক্ষার্থীর নাম", MARGIN + 48f, startY + 16f, hPaint)
        c.drawText("CQ", MARGIN + 265f, startY + 16f, hPaint)
        c.drawText("MCQ", MARGIN + 315f, startY + 16f, hPaint)
        c.drawText("ব্যব.", MARGIN + 365f, startY + 16f, hPaint)
        c.drawText("মোট", MARGIN + 415f, startY + 16f, hPaint)
        c.drawText("গ্রেড", MARGIN + 470f, startY + 16f, hPaint)
        return startY + 24f
      }

      y = drawSubjectTableHeader(canvas, y)
      val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9f }
      val boldPaint = TextPaint(rowPaint).apply { typeface = Typeface.DEFAULT_BOLD }
      val altRowPaint = Paint().apply { color = softBgColor }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.7f }

      sorted.forEachIndexed { idx, entry ->
        if (y > PAGE_HEIGHT - 86f) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y =
            drawSchoolHeader(
              canvas = canvas,
              logo = logo,
              reportTitle = "বিষয়ভিত্তিক নম্বরপত্র — $subjectName (পৃষ্ঠা $pageNumber)",
              subtitle = "শ্রেণি: ${schoolClass}ম • পরীক্ষা: $examType",
            )
          y = drawSubjectTableHeader(canvas, y)
        }
        val rH = 20f
        if (idx % 2 == 1) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rH, altRowPaint)
        val ty = y + 14f
        canvas.drawText(entry.roll, MARGIN + 6f, ty, boldPaint)
        canvas.drawText(truncateText(entry.name, 30), MARGIN + 48f, ty, rowPaint)
        canvas.drawText(entry.cq.toString(), MARGIN + 265f, ty, rowPaint)
        canvas.drawText(entry.mcq.toString(), MARGIN + 315f, ty, rowPaint)
        canvas.drawText(entry.practical.toString(), MARGIN + 365f, ty, rowPaint)
        canvas.drawText("${entry.total}/$maxTotal", MARGIN + 415f, ty, boldPaint)
        canvas.drawText(entry.grade, MARGIN + 470f, ty, boldPaint)
        y += rH
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      }

      y += 28f
      if (y < PAGE_HEIGHT - 64f) {
        val sigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedColor; textSize = 9f }
        canvas.drawText("বিষয় শিক্ষকের স্বাক্ষর: _____________________", MARGIN, y, sigPaint)
        canvas.drawText("প্রধান শিক্ষকের স্বাক্ষর: _____________________", PAGE_WIDTH - MARGIN - 205f, y, sigPaint)
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "নম্বরপত্রের PDF তৈরি করা যায়নি।")
    }
  }

  fun exportSingleTopicOrLessonPdf(
    context: Context,
    headerTitle: String,
    subtitle: String,
    subject: String,
    topicBody: String,
    aiAnswer: String = "",
    teacherOrMeta: String = "",
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val safeSub = subject.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').take(24).ifBlank { "topic" }
      val fileName = "uttargram_lesson_${safeSub}_${System.currentTimeMillis() % 10000}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y = drawSchoolHeader(
        canvas = canvas,
        logo = logo,
        reportTitle = headerTitle.ifBlank { "পাঠ ও বিষয়বস্তু বিবরণী" },
        subtitle = subtitle,
      )

      val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
      }
      val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        textSize = 9.8f
        typeface = Typeface.DEFAULT_BOLD
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 10f }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.8f }

      fun ensureSpace(needed: Float = 80f) {
        if (y > PAGE_HEIGHT - needed) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawSchoolHeader(canvas, logo, "$headerTitle (পৃষ্ঠা $pageNumber)", subtitle)
        }
      }

      canvas.drawText("বিষয়: $subject", MARGIN, y + 10f, secPaint)
      y += 18f
      if (teacherOrMeta.isNotBlank()) {
        canvas.drawText(teacherOrMeta, MARGIN, y + 8f, badgePaint)
        y += 16f
      }
      canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      y += 10f

      topicBody.split("\n").forEach { para ->
        val line = para.trimEnd()
        if (line.isBlank()) {
          y += 6f
        } else {
          ensureSpace(70f)
          y = drawWrappedText(canvas, line, MARGIN, y, CONTENT_WIDTH, bodyPaint) + 3f
        }
      }

      if (aiAnswer.isNotBlank()) {
        y += 12f
        ensureSpace(95f)
        canvas.drawRoundRect(
          RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f),
          6f,
          6f,
          Paint().apply { color = tintBlueColor },
        )
        canvas.drawText("AI ও পাঠ্যক্রম ভিত্তিক সমাধান / সারসংক্ষেপ:", MARGIN + 8f, y + 15f, secPaint)
        y += 30f
        aiAnswer.split("\n").forEach { para ->
          val line = para.trimEnd()
          if (line.isBlank()) {
            y += 6f
          } else {
            ensureSpace(70f)
            y = drawWrappedText(canvas, line, MARGIN, y, CONTENT_WIDTH, bodyPaint) + 3f
          }
        }
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "পাঠের PDF তৈরি করা যায়নি।")
    }
  }

  fun exportChapterNotePdf(
    context: Context,
    note: ChapterNote,
    onFeedback: (String) -> Unit,
  ) {
    runCatching {
      val doc = PdfDocument()
      val logo = loadSchoolLogo(context)
      val safeSub = note.subject.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').take(24).ifBlank { "note" }
      val fileName = "uttargram_note_${SchoolFormatters.classToDocKey(note.schoolClass)}_${safeSub}_${System.currentTimeMillis() % 10000}.pdf"

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      val subtitle = "${SchoolFormatters.formatClassLabel(note.schoolClass)} • ${note.subject} • তারিখ: ${note.noteDate}"
      var y = drawSchoolHeader(
        canvas = canvas,
        logo = logo,
        reportTitle = "অধ্যায়ভিত্তিক ক্লাস নোট ও পাঠ সহায়িকা",
        subtitle = subtitle,
      )

      val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyColor
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
      }
      val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        textSize = 9.5f
        typeface = Typeface.DEFAULT_BOLD
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 10f }
      val linePaint = Paint().apply { color = borderColor; strokeWidth = 0.8f }

      fun ensureSpace(needed: Float = 80f) {
        if (y > PAGE_HEIGHT - needed) {
          drawFooter(canvas, pageNumber)
          doc.finishPage(page)
          pageNumber++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
          canvas = page.canvas
          y = drawSchoolHeader(canvas, logo, "অধ্যায়ভিত্তিক নোট (পৃষ্ঠা $pageNumber)", subtitle)
        }
      }

      y = drawWrappedText(canvas, note.chapterTitle, MARGIN, y, CONTENT_WIDTH, titlePaint) + 6f
      canvas.drawText("শিক্ষক: ${note.teacherName.ifBlank { "শিক্ষক" }}", MARGIN, y + 10f, metaPaint)
      y += 18f
      if (note.attachmentName.isNotBlank()) {
        canvas.drawText("সংযুক্ত ফাইল: ${note.attachmentName}", MARGIN, y + 8f, bodyPaint)
        y += 14f
      }
      canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
      y += 10f

      if (note.noteContent.isNotBlank()) {
        note.noteContent.split("\n").forEach { para ->
          val line = para.trimEnd()
          if (line.isBlank()) {
            y += 6f
          } else {
            ensureSpace(70f)
            y = drawWrappedText(canvas, line, MARGIN, y, CONTENT_WIDTH, bodyPaint) + 3f
          }
        }
      }

      var imgBitmap: Bitmap? = null
      if (note.attachmentMime.startsWith("image/") && note.attachmentBase64.isNotBlank()) {
        imgBitmap = MediaDocumentHelper.decodeBase64ToBitmap(note.attachmentBase64)
        if (imgBitmap != null) {
          y += 12f
          ensureSpace(220f)
          val ratio = imgBitmap.height.toFloat() / imgBitmap.width.toFloat().coerceAtLeast(1f)
          val drawW = minOf(CONTENT_WIDTH, 380f)
          val drawH = (drawW * ratio).coerceAtMost(PAGE_HEIGHT - y - 70f)
          val imgRect = RectF(MARGIN, y, MARGIN + drawW, y + drawH)
          canvas.drawBitmap(imgBitmap, null, imgRect, null)
        }
      }

      drawFooter(canvas, pageNumber)
      doc.finishPage(page)
      val savedMsg = saveAndOpenPdf(context, doc, fileName)
      doc.close()
      imgBitmap?.recycle()
      logo?.recycle()
      onFeedback(savedMsg)
    }.onFailure { err ->
      onFeedback(err.localizedMessage ?: "অধ্যায় নোটের PDF তৈরি করা যায়নি।")
    }
  }

  private fun truncateText(text: String, maxChars: Int): String =
    if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"

  private fun saveAndOpenPdf(
    context: Context,
    doc: PdfDocument,
    fileName: String,
  ): String {
    val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
    val localFile = File(reportsDir, fileName)
    FileOutputStream(localFile).use { out -> doc.writeTo(out) }

    var savedToDownloads = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      runCatching {
        val values =
          ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(
              MediaStore.MediaColumns.RELATIVE_PATH,
              "${Environment.DIRECTORY_DOWNLOADS}/UttargramSchool",
            )
          }
        val uri =
          context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            localFile.inputStream().use { input -> input.copyTo(out) }
          }
          savedToDownloads = true
        }
      }
    }

    val fileUri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
    val viewIntent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(fileUri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val openedViewer =
      runCatching {
        val chooser = Intent.createChooser(viewIntent, "PDF প্রতিবেদন দেখুন বা সেভ করুন")
        context.startActivity(chooser)
        true
      }.getOrElse {
        runCatching {
          val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "application/pdf"
              putExtra(Intent.EXTRA_STREAM, fileUri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          context.startActivity(Intent.createChooser(shareIntent, "PDF শেয়ার / সংরক্ষণ করুন"))
          true
        }.getOrDefault(false)
      }

    return when {
      savedToDownloads && openedViewer ->
        "PDF তৈরি হয়েছে ও Downloads/UttargramSchool ফোল্ডারে সেভ হয়েছে।"
      savedToDownloads ->
        "PDF সেভ হয়েছে: Downloads/UttargramSchool/$fileName"
      openedViewer ->
        "PDF তৈরি ও প্রিভিউয়ের জন্য খোলা হয়েছে।"
      else ->
        "PDF তৈরি হয়েছে ($fileName)।"
    }
  }
}
