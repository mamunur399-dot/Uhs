package com.example

import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun `2027 routine metadata and assembly notice match official schedule`() {
    assertEquals("ক্লাস রুটিন – ২০২৭", SchoolDefaultSeeds.CLASS_ROUTINE_TITLE_BN)
    assertTrue(SchoolDefaultSeeds.ASSEMBLY_INFO_2027_BN.contains("১০.০০-১০.১৫"))
    assertTrue(SchoolDefaultSeeds.ASSEMBLY_INFO_2027_BN.contains("কায়েম উদ্দীন"))
  }

  @Test
  fun `2027 routine replaces previous slots with verified entries`() {
    val slots = SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS
    assertTrue(slots.isNotEmpty())
    assertTrue(
      slots.any {
        it.dayOfWeek == "রবিবার" &&
          it.periodNumber == 3L &&
          it.schoolClass == "১০" &&
          it.teacherName == "মাহবুবা খানম" &&
          it.subject == "বাঃ বিঃ পঃ"
      }
    )
    assertTrue(
      slots.any {
        it.dayOfWeek == "মঙ্গলবার" &&
          it.periodNumber == 7L &&
          it.schoolClass == "৮" &&
          it.teacherName == "সুমন কুমার মন্ডল" &&
          it.subject == "হিন্দু ধর্ম"
      }
    )
    assertTrue(
      slots.any {
        it.dayOfWeek == "বৃহস্পতিবার" &&
          it.periodNumber == 4L &&
          it.schoolClass == "৬" &&
          it.teacherName == "ছবি রাণী মন্ডল" &&
          it.subject == "বাঃ বিঃ পঃ" &&
          it.timeRange == "12.40-1.20"
      }
    )
    assertTrue(slots.filter { it.periodNumber == 1L }.all { it.timeRange == "10.15-11.15" })
    assertTrue(
      slots.any {
        it.dayOfWeek == "বৃহস্পতিবার" &&
          it.periodNumber == 6L &&
          it.schoolClass == "১০" &&
          it.teacherName == "নয়ন কুমার মন্ডল" &&
          it.subject == "ভূগোল"
      }
    )
  }

  @Test
  fun `teacher name matching ignores parenthetical suffixes`() {
    assertTrue(
      SchoolFormatters.slotMatchesTeacher(
        teacherEmail = "",
        teacherName = "মাহবুবা খানম",
        loggedInEmailLower = "mahbuba@example.com",
        loggedInName = "মাহবুবা খানম (আলম)",
      )
    )
  }

  @Test
  fun `live quiz grading, bangla digits, and 6-subject sample bank work accurately`() {
    assertEquals("A+", com.example.model.QuestionBuilderDefaults.calculateLiveQuizGrade(85))
    assertEquals("A", com.example.model.QuestionBuilderDefaults.calculateLiveQuizGrade(72))
    assertEquals("F", com.example.model.QuestionBuilderDefaults.calculateLiveQuizGrade(20))
    assertEquals("২০২৬", com.example.model.QuestionBuilderDefaults.toBanglaDigits(2026))
    com.example.model.QuestionBuilderDefaults.SUBJECTS.forEach { subj ->
      assertTrue(com.example.model.QuestionBuilderDefaults.sampleForSubject(subj).isNotEmpty())
    }
    assertTrue(com.example.model.QuestionBuilderDefaults.MATH_CHEM_SYMBOLS.contains("H₂SO₄"))
    assertEquals("****5678", com.example.security.DeviceSecurityHelper.maskSensitiveNumber("01712345678"))
    assertTrue(com.example.security.DeviceSecurityHelper.isValidTransactionId("TXN99887766"))
    assertTrue(com.example.security.SchoolWebsiteSecurity.isAllowedInAppPortalUrl("https://uttargramblhighschool.edu.bd/"))
  }

  @Test
  fun `paper orientation, columns, and table data models behave correctly`() {
    assertEquals(
      com.example.model.PaperOrientation.LANDSCAPE,
      com.example.model.PaperOrientation.fromRaw("landscape"),
    )
    assertEquals(
      com.example.model.PaperOrientation.PORTRAIT,
      com.example.model.PaperOrientation.fromRaw("unknown"),
    )
    val meta = com.example.model.QuestionPaperMeta(
      orientation = com.example.model.PaperOrientation.LANDSCAPE,
      paperColumns = 2,
    )
    assertEquals(com.example.model.PaperOrientation.LANDSCAPE, meta.orientation)
    assertEquals(2, meta.paperColumns)

    val blankTable = com.example.model.QuestionTableData(
      headers = listOf("", ""),
      rows = listOf(listOf("", "")),
    )
    assertTrue(!blankTable.isMeaningful())
    val filledTable = com.example.model.QuestionTableData(
      headers = listOf("ক্রমিক", "তাপমাত্রা"),
      rows = listOf(listOf("১", "৩০°C")),
    )
    assertTrue(filledTable.isMeaningful())
  }

  @Test
  fun `ssc coaching routine seeds cover all batches and multiple weekdays`() {
    val slots = SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS
    assertTrue(slots.size >= 10)
    assertTrue(slots.any { it.batchName == "সকল ব্যাচ" })
    assertTrue(slots.any { it.batchName == "বিজ্ঞান" || it.topicNote.contains("বিজ্ঞান") })
    assertTrue(slots.any { it.batchName == "মানবিক" || it.topicNote.contains("মানবিক") })
    assertTrue(slots.any { it.timeRange.startsWith("১০.০০") })
    assertTrue(slots.map { it.dayOfWeek }.distinct().size >= 5)
    assertTrue(
      SchoolDefaultSeeds.SSC_COACHING_TITLE_BN.contains("এস.এস.সি") ||
        SchoolDefaultSeeds.SSC_COACHING_TITLE_BN.contains("এসএসসি")
    )
  }

  @Test
  fun `ssc candidate 2027 class formatting and notification defaults work correctly`() {
    assertTrue(com.example.data.SCHOOL_CLASSES.contains(com.example.data.SSC_CANDIDATE_2027_CLASS))
    assertEquals(
      "এসএসসি পরীক্ষার্থী ২০২৭",
      SchoolFormatters.formatClassLabel(com.example.data.SSC_CANDIDATE_2027_CLASS),
    )
    assertEquals(
      "শ্রেণি ১০",
      SchoolFormatters.formatClassLabel("১০"),
    )
    assertEquals(
      "এসএসসি '২৭",
      SchoolFormatters.formatClassShortLabel(com.example.data.SSC_CANDIDATE_2027_CLASS),
    )
    assertEquals(
      "ssc_2027",
      SchoolFormatters.classToDocKey(com.example.data.SSC_CANDIDATE_2027_CLASS),
    )
  }

  @Test
  fun `apk direct download url detection differentiates binary links from web pages`() {
    assertTrue(
      com.example.export.FileSaveHelper.isDirectApkDownloadUrl(
        "https://uttargramblhighschool.edu.bd/uttargram-school.apk"
      )
    )
    assertTrue(
      com.example.export.FileSaveHelper.isDirectApkDownloadUrl(
        "https://github.com/school/app/releases/download/v1.0/app-release.apk"
      )
    )
    assertTrue(
      !com.example.export.FileSaveHelper.isDirectApkDownloadUrl(
        com.example.security.SchoolOfficialInfo.APP_SHARE_UPDATE_URL
      )
    )
    assertTrue(
      !com.example.export.FileSaveHelper.isDirectApkDownloadUrl(
        "http://insecure.example.com/app.apk"
      )
    )
  }

  @Test
  fun `nirbachoni exam routine seeds cover class 10 subjects with valid rules fields`() {
    val entries = SchoolDefaultSeeds.DEFAULT_NIRBACHONI_EXAM_ROUTINES
    assertTrue(entries.size >= 12)
    assertTrue(entries.all { it.schoolClass == "১০" && it.examType == "নির্বাচনী" })
    assertTrue(entries.all { it.subject.length in 1..80 && it.examDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) })
    assertTrue(entries.any { it.subject.contains("বাংলা ১ম পত্র") })
    assertTrue(entries.any { it.subject.contains("সাধারণ গণিত") })
    assertTrue(entries.any { it.subject.contains("পদার্থবিজ্ঞান") })
    assertTrue(SchoolDefaultSeeds.ALL_EXAM_DATE_MATRIX.containsKey("2026-10-15"))
    assertTrue(SchoolDefaultSeeds.ALL_EXAM_DATE_MATRIX.containsKey("2026-11-19"))
  }

  @Test
  fun `school pad certificates, student auto-fill, and plain text export work cleanly`() {
    val requiredKeys = listOf(
      com.example.model.PadTemplateKey.ATTESTATION,
      com.example.model.PadTemplateKey.TESTIMONIAL,
      com.example.model.PadTemplateKey.CHARACTER,
      com.example.model.PadTemplateKey.TRANSFER,
      com.example.model.PadTemplateKey.BONAFIDE,
      com.example.model.PadTemplateKey.APPLICATION,
      com.example.model.PadTemplateKey.NOTICE,
      com.example.model.PadTemplateKey.MEETING,
    )
    requiredKeys.forEach { key ->
      val tpl = com.example.model.PadTemplates.byKey(key)
      assertTrue(tpl.title.isNotBlank())
      assertTrue(tpl.body.isNotBlank())
      assertTrue(com.example.model.PadTemplates.chipTemplates.contains(tpl))
    }

    val transferBody = com.example.model.PadTemplates.formatStudentDocumentBody(
      templateKey = com.example.model.PadTemplateKey.TRANSFER,
      studentName = "আরিফুল ইসলাম",
      guardianName = "মোঃ রফিকুল ইসলাম",
      schoolClass = "১০ম",
      rollNo = "05",
      academicYear = "2026",
      subjectOrReason = "বদলি",
      extraDetails = "পিতার কর্মস্থল পরিবর্তনের কারণে",
    )
    assertTrue(transferBody.contains("আরিফুল ইসলাম"))
    assertTrue(transferBody.contains("০৫"))
    assertTrue(transferBody.contains("২০২৬"))
    assertTrue(transferBody.contains("ছাড়পত্র"))

    val txtExport = com.example.model.PadTemplates.buildPlainTextExport(
      com.example.model.PadState(
        title = "চারিত্রিক সনদপত্র",
        body = transferBody,
      )
    )
    assertTrue(txtExport.contains("উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়"))
    assertTrue(txtExport.contains("চারিত্রিক সনদপত্র"))
    assertTrue(txtExport.contains("আরিফুল ইসলাম"))
  }

  @Test
  fun `merit roll ranker orders highest GPA then highest total marks and puts F last`() {
    val st1 = com.example.data.Student(id = "s1", schoolClass = "৬", roll = "5", name = "শিক্ষার্থী ১")
    val st2 = com.example.data.Student(id = "s2", schoolClass = "৬", roll = "2", name = "শিক্ষার্থী ২")
    val st3 = com.example.data.Student(id = "s3", schoolClass = "৬", roll = "1", name = "শিক্ষার্থী ৩")
    val st4 = com.example.data.Student(id = "s4", schoolClass = "৬", roll = "3", name = "শিক্ষার্থী ৪")

    val ranked =
      com.example.data.MeritRollRanker.rankCandidates(
        listOf(
          com.example.data.MeritRollCandidate(st3, gpa = 0.0, totalMarks = 490L, letterGrade = "F", subjectCount = 6, isPassed = false),
          com.example.data.MeritRollCandidate(st1, gpa = 4.50, totalMarks = 520L, letterGrade = "A", subjectCount = 6, isPassed = true),
          com.example.data.MeritRollCandidate(st2, gpa = 4.50, totalMarks = 545L, letterGrade = "A", subjectCount = 6, isPassed = true),
          com.example.data.MeritRollCandidate(st4, gpa = 5.00, totalMarks = 510L, letterGrade = "A+", subjectCount = 6, isPassed = true),
        )
      )

    assertEquals(listOf("s4", "s2", "s1", "s3"), ranked.map { it.student.id })
    assertEquals(listOf("1", "2", "3", "4"), ranked.map { it.newRoll })
  }

  @Test
  fun `ssc coaching 10am to 2pm schedule has three 45m periods followed by 40m periods`() {
    val sundaySlots =
      SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS.filter { it.dayOfWeek == "রবিবার" }
    assertEquals(6, sundaySlots.size)
    assertEquals(
      listOf(
        "১০.০০ – ১০.৪৫",
        "১০.৪৫ – ১১.৩০",
        "১১.৩০ – ১২.১৫",
        "১২.১৫ – ১২.৫৫",
        "১২.৫৫ – ১.৩৫",
        "১.৩৫ – ২.০০",
      ),
      sundaySlots.map { it.timeRange },
    )
    assertTrue(
      SchoolFormatters.slotMatchesTeacher(
        teacherEmail = "",
        teacherName = "নয়ন কুমার মন্ডল / মামুনুর রশিদ",
        loggedInEmailLower = "mamun@example.com",
        loggedInName = "মোঃ মামুনুর রশিদ",
      )
    )
  }

  @Test
  fun `paper layout supports 3 columns and orientation metadata without external json`() {
    val meta3 = com.example.model.QuestionPaperMeta(
      orientation = com.example.model.PaperOrientation.LANDSCAPE,
      paperColumns = 3,
    )
    assertEquals(3, meta3.paperColumns)
    assertEquals(com.example.model.PaperOrientation.LANDSCAPE, meta3.orientation)
  }
}
