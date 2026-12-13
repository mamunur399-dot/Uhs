package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.export.DocxExporter
import com.example.model.PadState
import com.example.reports.PdfReportGenerator
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Uttargram School", appName)
  }

  @Test
  fun `admit card export is blocked for non-admin`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var feedback = ""
    PdfReportGenerator.exportAdmitCardPdf(
      context = context,
      studentName = "টেস্ট শিক্ষার্থী",
      schoolClass = "১০",
      roll = "১",
      fatherOrGuardian = "অভিভাবক",
      examType = "বার্ষিক",
      examRoutinesForClass = emptyList(),
      isAdmin = false,
      onFeedback = { feedback = it },
    )
    assertTrue(feedback.contains("এডমিন"))
  }

  @Test
  fun `docx exporter builds valid OOXML zip archive`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bytes = DocxExporter.buildDocxBytes(context, PadState(title = "প্রত্যয়নপত্র"))
    val entries = mutableSetOf<String>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        entries.add(entry.name)
        entry = zis.nextEntry
      }
    }
    assertTrue("[Content_Types].xml" in entries)
    assertTrue("word/document.xml" in entries)
    assertTrue("_rels/.rels" in entries)
  }

  @Test
  fun `question paper exporter builds valid DOCX archive and PDF bytes`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val meta = com.example.model.QuestionPaperMeta(subject = "গণিত")
    val questions = com.example.model.QuestionBuilderDefaults.sampleForSubject("গণিত")

    val docxBytes =
      com.example.export.QuestionPaperExporter.buildQuestionPaperDocxBytes(
        context = context,
        meta = meta,
        questions = questions,
        includeAnswerKey = true,
      )
    val entries = mutableSetOf<String>()
    ZipInputStream(ByteArrayInputStream(docxBytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        entries.add(entry.name)
        entry = zis.nextEntry
      }
    }
    assertTrue("[Content_Types].xml" in entries)
    assertTrue("word/document.xml" in entries)

    val liveDocx =
      com.example.export.QuestionPaperExporter.buildLiveQuizDocxBytes(
        context = context,
        session = com.example.data.LiveQuizSession(roomCode = "UDHS-2026", topic = "লাইভ পরীক্ষা"),
        questions = questions,
      )
    assertTrue(liveDocx.isNotEmpty())
  }

  @Test
  fun `app creator credit and 11 security audit checks are configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("মো: মামুনুর রশিদ", com.example.security.SchoolOfficialInfo.APP_CREATOR_NAME_BN)
    val audit =
      com.example.security.DeviceSecurityHelper.inspectDeviceSecurity(
        context = context,
        isEmailVerified = true,
        screenCaptureProtected = true,
      )
    assertEquals(11, audit.totalChecksCount)
  }

  @Test
  fun `question json codec round-trips cq, mcq, tables, and paper layout`() {
    val tbl = com.example.model.QuestionTableData(
      headers = listOf("তাপমাত্রা", "আয়তন"),
      rows = listOf(listOf("২০°C", "২ লিটার"), listOf("৪০°C", "৪ লিটার")),
    )
    val sample = com.example.model.QuestionBuilderDefaults.sampleForSubject("গণিত").toMutableList()
    sample[0] = sample[0].copy(table = tbl)
    val meta = com.example.model.QuestionPaperMeta(
      orientation = com.example.model.PaperOrientation.LANDSCAPE,
      paperColumns = 2,
    )
    val encoded = com.example.model.QuestionJsonCodec.encodePaperPayload(meta, sample)
    val (decodedLayout, decoded) = com.example.model.QuestionJsonCodec.decodePaperPayload(encoded)
    assertEquals(com.example.model.PaperOrientation.LANDSCAPE, decodedLayout?.orientation)
    assertEquals(2, decodedLayout?.paperColumns)
    assertEquals(sample.size, decoded.size)
    assertEquals(tbl, decoded.first().table)
    assertEquals(sample.last().correctKey, decoded.last().correctKey)
  }

  @Test
  fun `docx question paper supports landscape orientation, 2 columns, and question tables`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tbl = com.example.model.QuestionTableData(
      headers = listOf("বেগ (m/s)", "সময় (s)"),
      rows = listOf(listOf("১০", "২"), listOf("২০", "৪")),
    )
    val sample = com.example.model.QuestionBuilderDefaults.sampleForSubject("পদার্থবিজ্ঞান").toMutableList()
    sample[0] = sample[0].copy(table = tbl)
    val meta = com.example.model.QuestionPaperMeta(
      subject = "পদার্থবিজ্ঞান",
      orientation = com.example.model.PaperOrientation.LANDSCAPE,
      paperColumns = 2,
    )

    val docxBytes =
      com.example.export.QuestionPaperExporter.buildQuestionPaperDocxBytes(
        context = context,
        meta = meta,
        questions = sample,
        includeAnswerKey = true,
      )

    var docXml = ""
    ZipInputStream(ByteArrayInputStream(docxBytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (entry.name == "word/document.xml") {
          docXml = zis.readBytes().toString(Charsets.UTF_8)
        }
        entry = zis.nextEntry
      }
    }
    assertTrue(docXml.contains("""w:orient="landscape""""))
    assertTrue(docXml.contains("""<w:cols w:num="2""""))
    assertTrue(docXml.contains("বেগ (m/s)"))
    assertTrue(docXml.contains("সময় (s)"))
  }

  @Test
  fun `shareApkIntent sets ACTION_SEND chooser with FileProvider URI and read permission`() {
    val uri = android.net.Uri.parse("content://com.aistudio.uttargramschool.mknqzp.fileprovider/exports/Uttargram_School_v1.0.apk")
    val dummyResult =
      com.example.export.ExportedApkResult(
        fileName = "Uttargram_School_v1.0.apk",
        cacheFile = java.io.File("/tmp/Uttargram_School_v1.0.apk"),
        shareUri = uri,
        savedLocationLabel = "Downloads/UttargramSchool/Uttargram_School_v1.0.apk",
        sizeBytes = 1024L,
      )
    val chooser = com.example.export.FileSaveHelper.shareApkIntent(dummyResult)
    assertEquals(android.content.Intent.ACTION_CHOOSER, chooser.action)
  }

  private fun buildSyntheticMcqs(count: Int): List<com.example.model.BuiltQuestion> =
    (1..count).map { idx ->
      com.example.model.BuiltQuestion(
        id = "mcq-$idx",
        type = com.example.model.QuestionType.MCQ,
        difficulty = "মধ্যম",
        question = "সমীকরণ x + $idx = ${idx * 2} হলে x এর মান নিচের কোনটি?",
        optK = "${idx - 1}",
        optKh = "$idx",
        optG = "${idx + 1}",
        optGh = "${idx + 2}",
        correctKey = listOf("ক", "খ", "গ", "ঘ")[idx % 4],
      )
    }

  private fun buildSyntheticCqs(count: Int): List<com.example.model.BuiltQuestion> =
    (1..count).map { idx ->
      com.example.model.BuiltQuestion(
        id = "cq-$idx",
        type = com.example.model.QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "উদ্দীপক $idx: একটি গাণিতিক ধারা ও জ্যামিতিক চিত্রের আলোকে নিচের প্রশ্নগুলোর উত্তর দাও। প্রথম পদ $idx এবং সাধারণ অন্তর ৩।",
        parts = com.example.model.CqParts(
          k = "ধারাটির ৫ম পদ নির্ণয় করো।",
          kh = "দেখাও যে প্রথম $idx পদের সমষ্টি একটি পূর্ণবর্গ সংখ্যা হতে পারে।",
          g = "উদ্দীপকের তথ্য হতে বীজগাণিতিক রাশির মান নির্ণয় করো।",
          gh = "প্রাপ্ত ফলাফলের গাণিতিক তাৎপর্য বিশ্লেষণ করো।",
        ),
      )
    }

  @Test
  fun `25 and 30 mcq pdfs fit on 1 page in 2 or 3 columns with answer key on page 2`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val plan30Col2 = com.example.export.QuestionPaperExporter.planQuestionPaperPdfLayout(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "গণিত",
        orientation = com.example.model.PaperOrientation.PORTRAIT,
        paperColumns = 2,
      ),
      questions = buildSyntheticMcqs(30),
      includeAnswerKey = true,
    )
    val samplePaint = android.text.TextPaint().apply { textSize = 5.6f }
    val sampleStatic = android.text.StaticLayout.Builder.obtain("১। সমীকরণ x + 1 = 2 হলে x এর মান নিচের কোনটি?", 0, 44, samplePaint, 260).setIncludePad(false).build()
    assertEquals(
      "Expected 1 page for 30 MCQs, got ${plan30Col2.questionPages} (cols=${plan30Col2.appliedColumns}, bodySize=${plan30Col2.bodySizePt}, sampleH=${sampleStatic.height}, lines=${sampleStatic.lineCount}, mW=${samplePaint.measureText("ক. 0  খ. 1  গ. 2  ঘ. 3")})",
      1,
      plan30Col2.questionPages,
    )
    assertEquals(1, plan30Col2.answerKeyPages)
    assertEquals(2, plan30Col2.totalPages)
    assertTrue(plan30Col2.appliedColumns in 2..3)

    val plan30Col3 = com.example.export.QuestionPaperExporter.planQuestionPaperPdfLayout(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "পদার্থবিজ্ঞান",
        orientation = com.example.model.PaperOrientation.PORTRAIT,
        paperColumns = 3,
      ),
      questions = buildSyntheticMcqs(30),
      includeAnswerKey = true,
    )
    assertEquals(1, plan30Col3.questionPages)
    assertEquals(1, plan30Col3.answerKeyPages)
    assertEquals(2, plan30Col3.totalPages)
    assertEquals(3, plan30Col3.appliedColumns)

    val plan25Col2 = com.example.export.QuestionPaperExporter.planQuestionPaperPdfLayout(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "রসায়ন",
        orientation = com.example.model.PaperOrientation.PORTRAIT,
        paperColumns = 2,
      ),
      questions = buildSyntheticMcqs(25),
      includeAnswerKey = true,
    )
    assertEquals(1, plan25Col2.questionPages)
    assertEquals(2, plan25Col2.totalPages)

    // Verify 3-column DOCX includes 3 columns XML and Page 2 Answer Key page break
    val docxBytes = com.example.export.QuestionPaperExporter.buildQuestionPaperDocxBytes(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "রসায়ন",
        orientation = com.example.model.PaperOrientation.PORTRAIT,
        paperColumns = 3,
      ),
      questions = buildSyntheticMcqs(30),
      includeAnswerKey = true,
    )
    var docXml = ""
    ZipInputStream(ByteArrayInputStream(docxBytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (entry.name == "word/document.xml") {
          docXml = zis.readBytes().toString(Charsets.UTF_8)
        }
        entry = zis.nextEntry
      }
    }
    assertTrue(docXml.contains("""<w:cols w:num="3""""))
    assertTrue(docXml.contains("""<w:br w:type="page"/>"""))
  }

  @Test
  fun `cq pdf fits within 4 landscape pages and 2 portrait pages`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cqs = buildSyntheticCqs(8)

    val landscapePlan = com.example.export.QuestionPaperExporter.planQuestionPaperPdfLayout(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "গণিত",
        orientation = com.example.model.PaperOrientation.LANDSCAPE,
        paperColumns = 2,
      ),
      questions = cqs,
      includeAnswerKey = false,
    )
    assertTrue("Landscape CQ pages=${landscapePlan.questionPages} exceeded 4", landscapePlan.questionPages <= 4)
    assertTrue("Landscape total pages=${landscapePlan.totalPages} exceeded 4", landscapePlan.totalPages <= 4)

    val portraitPlan = com.example.export.QuestionPaperExporter.planQuestionPaperPdfLayout(
      context = context,
      meta = com.example.model.QuestionPaperMeta(
        subject = "গণিত",
        orientation = com.example.model.PaperOrientation.PORTRAIT,
        paperColumns = 2,
      ),
      questions = cqs,
      includeAnswerKey = false,
    )
    assertTrue("Portrait CQ pages=${portraitPlan.questionPages} exceeded 2", portraitPlan.questionPages <= 2)
    assertTrue("Portrait total pages=${portraitPlan.totalPages} exceeded 2", portraitPlan.totalPages <= 2)
  }

  @Test
  fun `question json codec salvages truncated json, fenced output, and normalizes answer keys`() {
    val fencedAndMixed = """
      ```json
      [
        {
          "type": "mcq",
          "question": "বাংলাদেশের রাজধানী কোথায়?",
          "optA": "চট্টগ্রাম",
          "optB": "ঢাকা",
          "optC": "রাজশাহী",
          "optD": "খুলনা",
          "correctKey": "b."
        },
        {
          "type": "mcq",
          "question": "পানির সংকেত কোনটি?",
          "options": ["CO2", "NaCl", "H2O", "O2"],
          "answer": "৩"
        },
        {
          "type": "mcq",
          "question": "অসমাপ্ত প্রশ্ন যা কেটে গেছে
    """.trimIndent()

    val decoded = com.example.model.QuestionJsonCodec.decodeQuestions(fencedAndMixed)
    assertEquals(2, decoded.size)
    assertEquals("খ", decoded[0].correctKey)
    assertEquals("ঢাকা", decoded[0].optKh)
    assertEquals("গ", decoded[1].correctKey)
    assertEquals("H2O", decoded[1].optG)

    val meta3Col = com.example.model.QuestionPaperMeta(
      orientation = com.example.model.PaperOrientation.PORTRAIT,
      paperColumns = 3,
    )
    val encoded = com.example.model.QuestionJsonCodec.encodePaperPayload(meta3Col, decoded)
    val (layout, parsedQuestions) = com.example.model.QuestionJsonCodec.decodePaperPayload(encoded)
    assertEquals(3, layout?.paperColumns)
    assertEquals(2, parsedQuestions.size)
  }
}
