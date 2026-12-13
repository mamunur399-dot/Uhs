package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val PRIMARY_HEAD_TEACHER_EMAIL = "mamunur399@gmail.com"

const val SSC_CANDIDATE_2027_CLASS = "এসএসসি পরীক্ষার্থী ২০২৭"
val SCHOOL_CLASSES = listOf("৬", "৭", "৮", "৯", "১০", SSC_CANDIDATE_2027_CLASS)
val GUARDIAN_RELATIONS = listOf("পিতা", "মাতা", "অভিভাবক")
val GENDER_OPTIONS = listOf("নির্বাচন করুন", "ছেলে", "মেয়ে")
val EXAM_TYPES = listOf("অর্ধবার্ষিক", "বার্ষিক", "প্রাক-নির্বাচনী", "নির্বাচনী", "মডেল টেস্ট", "জুনিয়র বৃত্তি")
val DAYS_OF_WEEK = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শনিবার")
val NOTICE_CATEGORIES = listOf("সাধারণ", "পরীক্ষা", "ভর্তি", "ছুটি", "জরুরি")
val FEE_TYPES = listOf(
  "পরীক্ষার ফি",
  "সেশন ফি",
  "ভর্তি ফি",
  "ফরম ফিলাপ ফি",
  "রেজিস্ট্রেশন ফি",
  "বিদ্যুৎ ও বিদ্যালয় ফি",
)
val PAYMENT_METHODS = listOf("বিকাশ", "নগদ", "রকেট", "কৃষি ব্যাংক")
val PAYMENT_STATUS_VALUES = listOf("pending", "verified", "rejected")

enum class UserRole(val raw: String, val labelBn: String) {
  ADMIN("admin", "প্রধান শিক্ষক (এডমিন)"),
  TEACHER("teacher", "সহকারী শিক্ষক"),
  GUARDIAN("guardian", "অভিভাবক / সর্বসাধারণ");

  val isStaff: Boolean
    get() = this == ADMIN || this == TEACHER

  val canEditSchoolData: Boolean
    get() = this == ADMIN

  val canMarkAttendance: Boolean
    get() = this == ADMIN || this == TEACHER

  companion object {
    fun fromRaw(raw: String?): UserRole =
      when (raw?.lowercase()) {
        "admin" -> ADMIN
        "teacher" -> TEACHER
        else -> GUARDIAN
      }
  }
}

data class SchoolSubjectDef(
  val key: String,
  val nameBn: String,
  val shortBn: String,
)

val SCHOOL_SUBJECTS =
  listOf(
    SchoolSubjectDef("bangla_1", "বাংলা ১ম পত্র", "বাংলা ১ম"),
    SchoolSubjectDef("bangla_2", "বাংলা ২য় পত্র", "বাংলা ২য়"),
    SchoolSubjectDef("english_1", "ইংরেজি ১ম পত্র", "ইংরেজি ১ম"),
    SchoolSubjectDef("english_2", "ইংরেজি ২য় পত্র", "ইংরেজি ২য়"),
    SchoolSubjectDef("math", "গণিত", "গণিত"),
    SchoolSubjectDef("science", "বিজ্ঞান", "বিজ্ঞান"),
    SchoolSubjectDef("bgs", "বাংলাদেশ ও বিশ্বপরিচয়", "বি. ও বিশ্ব"),
    SchoolSubjectDef("religion", "ধর্ম ও নৈতিক শিক্ষা", "ধর্ম"),
    SchoolSubjectDef("ict", "আইসিটি (তথ্য ও যোগাযোগ প্রযুক্তি)", "আইসিটি"),
    SchoolSubjectDef("agriculture", "কৃষি শিক্ষা", "কৃষি"),
    SchoolSubjectDef("physics", "পদার্থবিজ্ঞান", "পদার্থ"),
    SchoolSubjectDef("chemistry", "রসায়ন", "রসায়ন"),
    SchoolSubjectDef("biology", "জীববিজ্ঞান", "জীববিজ্ঞান"),
    SchoolSubjectDef("higher_math", "উচ্চতর গণিত", "উচ্চতর গণিত"),
    SchoolSubjectDef("career_education", "ক্যারিয়ার শিক্ষা", "ক্যারিয়ার"),
    SchoolSubjectDef("physical_education", "শারীরিক শিক্ষা, স্বাস্থ্য বিজ্ঞান ও খেলাধুলা", "শারীরিক শিক্ষা"),
  )

enum class AttendanceStatus(val raw: String, val labelBn: String) {
  PRESENT("present", "উপস্থিত"),
  ABSENT("absent", "অনুপস্থিত"),
  LATE("late", "দেরি");

  companion object {
    fun fromRaw(raw: String?): AttendanceStatus? =
      entries.firstOrNull { it.raw == raw }
  }
}

enum class ApplicationStatus(val raw: String, val labelBn: String) {
  PENDING("Pending", "অপেক্ষমান"),
  APPROVED("Approved", "অনুমোদিত"),
  REJECTED("Rejected", "বাতিল");

  companion object {
    fun fromRaw(raw: String?): ApplicationStatus =
      entries.firstOrNull { it.raw == raw } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
  @DocumentId val id: String = "",
  val email: String = "",
  val name: String = "",
  val designation: String = "সহকারী শিক্ষক",
  val assignedClass: String = "all",
  val role: String = "teacher",
  val addedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val roll: String = "",
  val name: String = "",
  val admissionDate: String = "",
  val guardian: String = "",
  val phone: String = "",
  val relation: String = "পিতা",
  val father: String = "",
  val photoBase64: String = "",
  val photoUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val date: String = "",
  val statuses: Map<String, String> = emptyMap(),
  val markedByUid: String = "",
  val markedByName: String = "",
  val markedByEmail: String = "",
  val markedByRole: String = "admin",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
  @DocumentId val id: String = "",
  val userId: String = "",
  val applicantUid: String = "",
  val applicantEmail: String = "",
  val name: String = "",
  val englishName: String = "",
  val dob: String = "",
  val gender: String = "",
  val father: String = "",
  val mother: String = "",
  val guardian: String = "",
  val phone: String = "",
  val relation: String = "পিতা",
  val previousSchool: String = "",
  val birthRegNo: String = "",
  val applicationDate: String = "",
  val address: String = "",
  val fatherNid: String = "",
  val motherNid: String = "",
  val studentPhotoBase64: String = "",
  val photoPdfName: String = "",
  val parentsNidPdfName: String = "",
  val birthRegPdfName: String = "",
  val class5CertPdfName: String = "",
  val testimonialPdfName: String = "",
  val status: String = "Pending",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubjectMark(
  val cq: Long = 0L,
  val mcq: Long = 0L,
  val practical: Long = 0L,
  val total: Long = 0L,
) {
  fun resolvedMarkTotal(): Long =
    if (cq > 0L || mcq > 0L || practical > 0L) cq + mcq + practical else total
}

@Keep
@IgnoreExtraProperties
data class ExamResult(
  @DocumentId val id: String = "",
  val userId: String = "",
  val studentId: String = "",
  val examType: String = "অর্ধবার্ষিক",
  val subjectMarks: Map<String, SubjectMark> = emptyMap(),
  val subjectCount: Long = 0L,
  val bangla: Long = 0L,
  val english: Long = 0L,
  val math: Long = 0L,
  val science: Long = 0L,
  val bgs: Long = 0L,
  val religion: Long = 0L,
  val total: Long = 0L,
  val published: Boolean = true,
  val resultDate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun resolvedSubjectMarks(): Map<String, SubjectMark> {
    if (subjectMarks.isNotEmpty()) return subjectMarks
    val legacy = linkedMapOf<String, SubjectMark>()
    if (bangla > 0L) legacy["bangla_1"] = SubjectMark(cq = bangla, mcq = 0L, total = bangla)
    if (english > 0L) legacy["english_1"] = SubjectMark(cq = english, mcq = 0L, total = english)
    if (math > 0L) legacy["math"] = SubjectMark(cq = math, mcq = 0L, total = math)
    if (science > 0L) legacy["science"] = SubjectMark(cq = science, mcq = 0L, total = science)
    if (bgs > 0L) legacy["bgs"] = SubjectMark(cq = bgs, mcq = 0L, total = bgs)
    if (religion > 0L) legacy["religion"] = SubjectMark(cq = religion, mcq = 0L, total = religion)
    return legacy
  }

  fun resolvedSubjectCount(): Int {
    val map = resolvedSubjectMarks()
    return when {
      subjectCount > 0L -> subjectCount.toInt()
      map.isNotEmpty() -> map.size
      else -> 6
    }
  }

  fun resolvedTotal(): Long {
    val map = resolvedSubjectMarks()
    return if (map.isNotEmpty()) map.values.sumOf { it.resolvedMarkTotal() } else total
  }
}

@Keep
@IgnoreExtraProperties
data class ClassRoutineSlot(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val dayOfWeek: String = "রবিবার",
  val periodNumber: Long = 1L,
  val timeRange: String = "",
  val subject: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  val room: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

val SSC_COACHING_BATCHES = listOf("সকল ব্যাচ", "বিজ্ঞান", "মানবিক")

@Keep
@IgnoreExtraProperties
data class SscCoachingSlot(
  @DocumentId val id: String = "",
  val userId: String = "",
  val dayOfWeek: String = "রবিবার",
  val batchName: String = "সকল ব্যাচ",
  val timeRange: String = "",
  val subject: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  val room: String = "",
  val topicNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SscCoachingLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val slotId: String = "",
  val coachingDate: String = "",
  val dayOfWeek: String = "রবিবার",
  val timeRange: String = "",
  val subject: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  val status: String = "completed",
  val note: String = "",
  val recordedByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeacherSubjectAssignment(
  @DocumentId val id: String = "",
  val userId: String = "",
  val teacherEmail: String = "",
  val teacherName: String = "",
  val schoolClass: String = "৬",
  val subjectKey: String = "math",
  val subjectName: String = "গণিত",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubjectStudentMarkEntry(
  val studentId: String = "",
  val roll: String = "",
  val name: String = "",
  val cq: Long = 0L,
  val mcq: Long = 0L,
  val practical: Long = 0L,
  val total: Long = 0L,
  val grade: String = "F",
)

@Keep
@IgnoreExtraProperties
data class SubjectMarksSheet(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val examType: String = "বার্ষিক",
  val subjectKey: String = "math",
  val subjectName: String = "গণিত",
  val teacherEmail: String = "",
  val teacherName: String = "",
  val updatedByEmail: String = "",
  val locked: Boolean = false,
  val maxTotal: Long = 100L,
  val entryCount: Long = 0L,
  val resultDate: String = "",
  val entries: Map<String, SubjectStudentMarkEntry> = emptyMap(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class TeacherAuthorizedSubject(
  val schoolClass: String,
  val subjectKey: String,
  val subjectName: String,
  val sourceLabel: String = "",
)

data class ConsecutiveAbsenceAlert(
  val student: Student,
  val streakDays: Int,
  val latestAbsentDate: String,
  val absentDates: List<String>,
)

@Keep
@IgnoreExtraProperties
data class ExamRoutineEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val examType: String = "অর্ধবার্ষিক",
  val examDate: String = "",
  val timeRange: String = "",
  val subject: String = "",
  val room: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamSyllabusEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val examType: String = "অর্ধবার্ষিক",
  val subject: String = "",
  val topics: String = "",
  val marksDistribution: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PortalLookupIndex(
  @DocumentId val id: String = "",
  val studentIds: List<String> = emptyList(),
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublishedResultProjection(
  val examType: String = "",
  val subjectCount: Long = 0L,
  val total: Long = 0L,
  val resultDate: String = "",
  val subjectMarks: Map<String, SubjectMark> = emptyMap(),
)

@Keep
@IgnoreExtraProperties
data class ParentPortalProjection(
  @DocumentId val id: String = "",
  val studentId: String = "",
  val schoolClass: String = "৬",
  val roll: String = "",
  val name: String = "",
  val guardian: String = "",
  val father: String = "",
  val maskedPhone: String = "",
  val publishedResults: Map<String, PublishedResultProjection> = emptyMap(),
  val photoBase64: String = "",
  val photoUrl: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentContact(
  @DocumentId val id: String = "",
  val userId: String = "",
  val studentId: String = "",
  val phone: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = "সাধারণ",
  val noticeDate: String = "",
  val publishedByName: String = "",
  val pinned: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class AttendanceReportPeriod(val labelBn: String) {
  DAILY("দৈনিক"),
  WEEKLY("সাপ্তাহিক"),
  MONTHLY("মাসিক"),
}

data class StudentAttendanceSummary(
  val student: Student,
  val presentDays: Int,
  val lateDays: Int,
  val absentDays: Int,
  val markedDays: Int,
) {
  val attendanceRatePercent: Double
    get() =
      if (markedDays <= 0) 0.0
      else ((presentDays + lateDays).toDouble() / markedDays.toDouble()) * 100.0
}

data class PeriodAttendanceReport(
  val period: AttendanceReportPeriod,
  val anchorDateIso: String,
  val periodLabelBn: String,
  val classBreakdown: Map<String, Double>,
  val studentSummaries: List<StudentAttendanceSummary>,
  val totalMarksCount: Int,
  val totalAttendedCount: Int,
  val totalAbsentCount: Int,
  val overallRatePercent: Double,
)

data class GuardianLookupResult(
  val student: Student,
  val attendanceRecords: List<AttendanceRecord>,
  val results: List<ExamResult>,
)

@Keep
@IgnoreExtraProperties
data class HeadTeacherProfile(
  @DocumentId val id: String = "head_teacher",
  val userId: String = "",
  val name: String = "মোঃ ফজলুর রহমান",
  val designation: String = "প্রধান শিক্ষক",
  val subject: String = "সভাপতি, একাডেমিক ও পরীক্ষা কমিটি",
  val phone: String = "+8801718220269",
  val email: String = "uttargramblhighschool@gmail.com",
  val photoBase64: String = "",
  val messageBn: String = "শিক্ষাই জাতির মেরুদণ্ড — নিয়মিত উপস্থিতি ও নৈতিক শিক্ষায় আমাদের অঙ্গীকার।",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicStaffProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val designation: String = "সহকারী শিক্ষক",
  val subject: String = "",
  val phone: String = "",
  val email: String = "",
  val photoBase64: String = "",
  val displayOrder: Long = 10L,
  @get:PropertyName("isHeadTeacher")
  @field:PropertyName("isHeadTeacher")
  val isHeadTeacher: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyLessonTopic(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val lessonDate: String = "",
  val periodNumber: Long = 1L,
  val subject: String = "",
  val lessonTitle: String = "",
  val details: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

val GALLERY_CATEGORIES = listOf("সব", "বিদ্যালয় ক্যাম্পাস", "অনুষ্ঠান", "শ্রেণিকক্ষ", "পুরস্কার", "অন্যান্য")

@Keep
@IgnoreExtraProperties
data class GalleryPhoto(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val category: String = "বিদ্যালয় ক্যাম্পাস",
  val caption: String = "",
  val photoDate: String = "",
  val imageBase64: String = "",
  val uploadedByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
  @DocumentId val id: String = "app_update",
  val userId: String = "",
  val latestVersionCode: Long = 1L,
  val latestVersionName: String = "1.0",
  val apkDownloadUrl: String = com.example.security.SchoolOfficialInfo.APP_SHARE_UPDATE_URL,
  val releaseNotesBn: String = "বিদ্যালয় রুটিন, ফটো গ্যালারী ও সকল শিক্ষক-কর্মচারীর তথ্য হালনাগাদ করা হয়েছে।",
  val forceSyncNonce: Long = 1L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentAccountsConfig(
  @DocumentId val id: String = "payment_accounts",
  val userId: String = "",
  val bkashNumber: String = "01718220269",
  val bkashType: String = "মার্চেন্ট / এজেন্ট পেমেন্ট",
  val nagadNumber: String = "01718220269",
  val nagadType: String = "মার্চেন্ট / সেন্ড মানি",
  val rocketNumber: String = "01718220269",
  val rocketType: String = "এজেন্ট / সেন্ড মানি",
  val krishiBankAccountName: String = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়",
  val krishiBankAccountNumber: String = "হিসাব নম্বর বিদ্যালয় অফিস হতে হালনাগাদযোগ্য",
  val krishiBankBranch: String = "মহাদেবপুর শাখা, নওগাঁ",
  val krishiBankRouting: String = "035641485",
  val examFeeDefault: Long = 350L,
  val sessionFeeDefault: Long = 500L,
  val admissionFeeDefault: Long = 800L,
  val formFillupFeeDefault: Long = 1800L,
  val registrationFeeDefault: Long = 300L,
  val utilityFeeDefault: Long = 200L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExamInstructionsConfig(
  @DocumentId val id: String = "exam_instructions",
  val userId: String = "",
  val routineInstructions: String = "",
  val admitInstructions: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun resolvedRoutineInstructions(examType: String = "বার্ষিক"): List<String> {
    val parsed = routineInstructions.lines().map { it.trim() }.filter { it.isNotBlank() }
    return parsed.ifEmpty {
      if (examType == "নির্বাচনী") SchoolDefaultSeeds.NIRBACHONI_EXAM_INSTRUCTIONS_BN
      else SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN
    }
  }

  fun resolvedAdmitInstructions(): List<String> {
    val parsed = admitInstructions.lines().map { it.trim() }.filter { it.isNotBlank() }
    return parsed.ifEmpty { SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN }
  }
}

@Keep
@IgnoreExtraProperties
data class ChapterNote(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val subject: String = "",
  val noteDate: String = "",
  val chapterTitle: String = "",
  val noteContent: String = "",
  val attachmentName: String = "",
  val attachmentMime: String = "",
  val attachmentBase64: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeePaymentRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val payerEmail: String = "",
  val studentName: String = "",
  val schoolClass: String = "৬",
  val roll: String = "",
  val feeType: String = "পরীক্ষার ফি",
  val paymentMethod: String = "বিকাশ",
  val amountBdt: Long = 0L,
  val transactionId: String = "",
  val payerAccountMasked: String = "",
  val paymentDate: String = "",
  val receiptNumber: String = "",
  val note: String = "",
  val status: String = "pending",
  val verifiedByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OnlineClassSession(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val subject: String = "",
  val title: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  val meetingUrl: String = "",
  val scheduledDate: String = "",
  val timeRange: String = "",
  val liveNow: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RecordedClassVideo(
  @DocumentId val id: String = "",
  val userId: String = "",
  val schoolClass: String = "৬",
  val subject: String = "",
  val title: String = "",
  val description: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  val videoUrl: String = "",
  val thumbnailBase64: String = "",
  val videoBase64: String = "",
  val localFileRef: String = "",
  val durationLabel: String = "",
  val recordedDate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MarksDistributionRow(
  val subject: String,
  val fullMarks: String,
  val creativeOrWritten: String,
  val mcq: String,
  val practical: String,
  val groupLabel: String = "",
)

@Keep
@IgnoreExtraProperties
data class ClassroomCameraFeed(
  @DocumentId val id: String = "",
  val userId: String = "",
  val roomNumber: String = "",
  val roomName: String = "",
  val schoolClass: String = "৬",
  val cameraLabel: String = "",
  val streamUrl: String = "",
  val isOnline: Boolean = true,
  val statusNote: String = "",
  val displayOrder: Long = 1L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ClassroomLiveStatus(
  val camera: ClassroomCameraFeed,
  val activePeriod: LivePeriodSlotInfo?,
  val nextPeriod: LivePeriodSlotInfo?,
  val todayTopic: DailyLessonTopic?,
  val totalClassStudents: Int,
  val presentStudents: List<Student>,
  val lateStudents: List<Student>,
  val absentStudents: List<Student>,
  val presentCount: Int,
  val lateCount: Int,
  val absentCount: Int,
  val attendanceMarkedToday: Boolean,
) {
  val isClassOngoingNow: Boolean
    get() = activePeriod != null
}

enum class LetterheadTemplateType(
  val raw: String,
  val titleBn: String,
) {
  ATTESTATION(raw = "attestation", titleBn = "প্রত্যয়নপত্র"),
  TESTIMONIAL(raw = "testimonial", titleBn = "প্রশংসাপত্র"),
  APPLICATION(raw = "application", titleBn = "আবেদনপত্র"),
  OFFICIAL_NOTICE(raw = "official_notice", titleBn = "অফিশিয়াল পত্র / বিজ্ঞপ্তি"),
  CUSTOM_TABLE(raw = "custom_table", titleBn = "মুক্ত লেখা ও ছক");

  companion object {
    fun fromRaw(raw: String): LetterheadTemplateType =
      entries.firstOrNull { it.raw == raw } ?: ATTESTATION
  }
}

data class LetterheadTableData(
  val columns: List<String> = listOf("ক্রমিক", "বিবরণ / নাম", "শ্রেণি / পদবি", "মন্তব্য"),
  val rows: List<List<String>> =
    listOf(
      listOf("০১", "", "", ""),
      listOf("০২", "", "", ""),
      listOf("০৩", "", "", ""),
    ),
)

@Keep
@IgnoreExtraProperties
data class LetterheadDocument(
  @DocumentId val id: String = "",
  val userId: String = "",
  val templateType: String = LetterheadTemplateType.ATTESTATION.raw,
  val referenceNo: String = "উঃদ্বিঃউঃবিঃ/২০২৬/",
  val docDate: String = "",
  val title: String = "",
  val recipient: String = "",
  val bodyText: String = "",
  val tableEncoded: String = "",
  val includeTable: Boolean = false,
  val creatorName: String = "",
  val creatorEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveQuizSession(
  @DocumentId val id: String = "",
  val userId: String = "",
  val roomCode: String = "UDHS-2026",
  val subjectLine: String = "৯ম শ্রেণি — গণিত ও বিজ্ঞান",
  val topic: String = "বীজগাণিতিক রাশি, রাসায়নিক বিক্রিয়া ও গতিসূত্র মূল্যায়ন",
  val durationMinutes: Long = 10L,
  val boardNote: String = "প্রিয় শিক্ষার্থীবৃন্দ, আজকের লাইভ ক্লাসে স্বাগতম! নিচের প্রশ্নগুলোর সঠিক উত্তর নির্বাচন করে সাবমিট করো এবং সাথে সাথে তোমার ফলাফল ও মেধাতালিকা দেখে নাও।",
  @get:PropertyName("active") val active: Boolean = true,
  val questionsJson: String = "",
  val teacherName: String = "",
  val teacherEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveQuizSubmission(
  @DocumentId val id: String = "",
  val userId: String = "",
  val sessionId: String = "",
  val roomCode: String = "UDHS-2026",
  val studentName: String = "",
  val roll: String = "",
  val schoolClass: String = "৯ম",
  val score: Long = 0L,
  val total: Long = 0L,
  val percentage: Long = 0L,
  val grade: String = "F",
  val answersJson: String = "",
  val submittedByEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedQuestionPaper(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val schoolClass: String = "৯ম শ্রেণি",
  val subject: String = "গণিত",
  val examName: String = "বার্ষিক পরীক্ষা - ২০২৬",
  val fullMarks: String = "১০০",
  val timeLabel: String = "৩ ঘণ্টা",
  val questionsJson: String = "",
  val creatorName: String = "",
  val creatorEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AgeCalculationResult(
  val years: Int,
  val months: Int,
  val days: Int,
  val totalDays: Long,
  val totalWeeks: Long,
  val remainingWeekDays: Int,
  val totalMonths: Int,
  val daysUntilNextBirthday: Int,
  val birthDateIso: String,
  val targetDateIso: String,
  val schoolClassGuidanceBn: String,
)

data class GradeScaleRow(
  val markRange: String,
  val letterGrade: String,
  val gradePoint: Double,
  val minMark: Int,
  val maxMark: Int,
  val minGpa: Double,
)

val BANGLADESH_GRADE_SCALE: List<GradeScaleRow> =
  listOf(
    GradeScaleRow("৮০ - ১০০", "A+", 5.00, 80, 100, 5.00),
    GradeScaleRow("৭০ - ৭৯", "A", 4.00, 70, 79, 4.00),
    GradeScaleRow("৬০ - ৬৯", "A-", 3.50, 60, 69, 3.50),
    GradeScaleRow("৫০ - ৫৯", "B", 3.00, 50, 59, 3.00),
    GradeScaleRow("৪০ - ৪৯", "C", 2.00, 40, 49, 2.00),
    GradeScaleRow("৩৩ - ৩৯", "D", 1.00, 33, 39, 1.00),
    GradeScaleRow("০ - ৩২", "F", 0.00, 0, 32, 0.00),
  )

data class SubjectGradeEvaluation(
  val subjectName: String,
  val mark: SubjectMark,
  val totalMarks: Long,
  val letterGrade: String,
  val gradePoint: Double,
) {
  val isPassed: Boolean
    get() = totalMarks >= 33L
}

data class BangladeshResultSummary(
  val subjectEvaluations: List<SubjectGradeEvaluation>,
  val totalMarks: Long,
  val subjectCount: Int,
  val gpa: Double,
  val overallGrade: String,
  val isPassed: Boolean,
  val failedSubjects: List<String>,
) {
  val formattedGpa: String
    get() = String.format(Locale.US, "%.2f", gpa)
}

data class LivePeriodSlotInfo(
  val slot: ClassRoutineSlot,
  val startMinutes: Int,
  val endMinutes: Int,
  val isActiveNow: Boolean,
) {
  val remainingMinutes: Int
    get() = (endMinutes - SchoolFormatters.currentMinutesOfDay()).coerceAtLeast(0)

  val startsInMinutes: Int
    get() = (startMinutes - SchoolFormatters.currentMinutesOfDay()).coerceAtLeast(0)
}

data class LiveRoutineSnapshot(
  val dayOfWeekBn: String,
  val activeNow: List<LivePeriodSlotInfo>,
  val upcomingNext: List<LivePeriodSlotInfo>,
  val todayAllCount: Int,
  val currentTimeDisplay: String = "",
  val phaseStatusBn: String = "",
)

object SchoolFormatters {
  fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun formatTimestampShort(ts: Timestamp?): String {
    if (ts == null) return ""
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(ts.toDate())
  }

  fun formatClassLabel(schoolClass: String): String =
    when (schoolClass.trim()) {
      "all" -> "সকল শ্রেণি"
      SSC_CANDIDATE_2027_CLASS -> SSC_CANDIDATE_2027_CLASS
      else -> "শ্রেণি ${schoolClass.trim()}"
    }

  fun formatClassShortLabel(schoolClass: String): String =
    when (schoolClass.trim()) {
      SSC_CANDIDATE_2027_CLASS -> "এসএসসি '২৭"
      "all" -> "সকল"
      else -> schoolClass.trim()
    }

  fun classToDocKey(schoolClass: String): String =
    when (schoolClass) {
      "৬" -> "6"
      "৭" -> "7"
      "৮" -> "8"
      "৯" -> "9"
      "১০" -> "10"
      SSC_CANDIDATE_2027_CLASS -> "ssc_2027"
      else -> "6"
    }

  fun attendanceDocId(schoolClass: String, date: String): String =
    "class_${classToDocKey(schoolClass)}_${date}"

  fun examToDocKey(examType: String): String =
    when (examType.trim()) {
      "বার্ষিক" -> "annual"
      "প্রাক-নির্বাচনী" -> "pre_test"
      "নির্বাচনী" -> "test"
      "মডেল টেস্ট" -> "model_test"
      "জুনিয়র বৃত্তি", "জুনিয়র বৃত্তি" -> "junior_scholarship"
      else -> "half_yearly"
    }

  fun resultDocId(studentId: String, examType: String): String =
    "${studentId}_${examToDocKey(examType)}"

  fun subjectMaxTotal(schoolClass: String, subjectKey: String): Long =
    when {
      schoolClass in listOf("৬", "৭", "৮") && subjectKey in setOf("bangla_2", "english_2", "ict") -> 50L
      schoolClass in listOf("৯", "১০", SSC_CANDIDATE_2027_CLASS) && subjectKey == "ict" -> 50L
      else -> 100L
    }

  fun subjectNameForKey(subjectKey: String): String =
    SCHOOL_SUBJECTS.firstOrNull { it.key == subjectKey }?.nameBn ?: subjectKey

  fun subjectMarksSheetDocId(schoolClass: String, examType: String, subjectKey: String): String =
    "${classToDocKey(schoolClass)}_${examToDocKey(examType)}_${subjectKey.trim()}"

  fun teacherAssignmentDocId(teacherEmail: String, schoolClass: String, subjectKey: String): String =
    "ta_${sha256Hex("${teacherEmail.trim().lowercase()}_${classToDocKey(schoolClass)}_${subjectKey.trim()}").take(24)}"

  fun gradeAndPointForSubject(marks: Long, maxTotal: Long): Pair<String, Double> {
    val pct =
      if (maxTotal == 50L) kotlin.math.round((marks.toDouble() / 50.0) * 100.0).toLong()
      else marks
    return gradeAndPointForMark(pct)
  }

  fun gradeAndPointForMark(marks: Long): Pair<String, Double> =
    when {
      marks >= 80L -> "A+" to 5.00
      marks >= 70L -> "A" to 4.00
      marks >= 60L -> "A-" to 3.50
      marks >= 50L -> "B" to 3.00
      marks >= 40L -> "C" to 2.00
      marks >= 33L -> "D" to 1.00
      else -> "F" to 0.00
    }

  fun gradeForGpa(gpa: Double, isPassed: Boolean): String {
    if (!isPassed) return "F"
    return when {
      gpa >= 5.0 -> "A+"
      gpa >= 4.0 -> "A"
      gpa >= 3.5 -> "A-"
      gpa >= 3.0 -> "B"
      gpa >= 2.0 -> "C"
      gpa >= 1.0 -> "D"
      else -> "F"
    }
  }

  fun evaluateBangladeshResult(subjectMarks: Map<String, SubjectMark>): BangladeshResultSummary {
    if (subjectMarks.isEmpty()) {
      return BangladeshResultSummary(
        subjectEvaluations = emptyList(),
        totalMarks = 0L,
        subjectCount = 0,
        gpa = 0.0,
        overallGrade = "F",
        isPassed = false,
        failedSubjects = emptyList(),
      )
    }
    val evals =
      subjectMarks.entries.map { (subject, mark) ->
        val score = mark.resolvedMarkTotal()
        val (grade, gp) = gradeAndPointForMark(score)
        SubjectGradeEvaluation(
          subjectName = subject,
          mark = mark,
          totalMarks = score,
          letterGrade = grade,
          gradePoint = gp,
        )
      }
    val failed = evals.filter { !it.isPassed }.map { it.subjectName }
    val isPassed = failed.isEmpty()
    val rawAvgGpa = evals.sumOf { it.gradePoint } / evals.size.toDouble()
    val finalGpa = if (isPassed) ((rawAvgGpa * 100.0).toInt() / 100.0).coerceIn(0.0, 5.0) else 0.0
    val roundedGpa = if (isPassed) kotlin.math.round(rawAvgGpa * 100.0) / 100.0 else 0.0
    val overallGrade = gradeForGpa(roundedGpa, isPassed)
    return BangladeshResultSummary(
      subjectEvaluations = evals,
      totalMarks = evals.sumOf { it.totalMarks },
      subjectCount = evals.size,
      gpa = if (isPassed) roundedGpa else finalGpa,
      overallGrade = overallGrade,
      isPassed = isPassed,
      failedSubjects = failed,
    )
  }

  fun computeGrade(total: Long, subjectCount: Int = 6): String {
    val avg = total / subjectCount.coerceAtLeast(1).toDouble()
    return gradeAndPointForMark(avg.toLong()).first
  }

  fun normalizePhoneDigits(phone: String): String {
    val asciiDigits = normalizeDigits(phone).filter { it in '0'..'9' }
    return if (asciiDigits.length == 13 && asciiDigits.startsWith("8801")) {
      asciiDigits.drop(2)
    } else {
      asciiDigits
    }
  }

  fun maskPhone(phone: String): String {
    val digits = normalizePhoneDigits(phone)
    if (digits.length < 5) return if (phone.isBlank()) "তথ্য নেই" else "****"
    return "${digits.take(3)}*****${digits.takeLast(2)}"
  }

  fun sha256Hex(raw: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun phoneLookupHash(phone: String): String? {
    val digits = normalizePhoneDigits(phone)
    if (digits.length < 6) return null
    return sha256Hex("phone:$digits")
  }

  fun phoneLookupCandidates(query: String): List<String> {
    val digits = normalizePhoneDigits(query)
    if (digits.length < 6) return emptyList()
    val candidates = linkedSetOf(sha256Hex("phone:$digits"))
    if (digits.length == 10 && digits.startsWith("1")) {
      candidates.add(sha256Hex("phone:0$digits"))
    }
    return candidates.toList()
  }

  fun normalizeRoll(roll: String): String {
    val clean = normalizeDigits(roll.trim())
    val stripped = clean.trimStart('0')
    return if (clean.isNotEmpty() && clean.all { it in '0'..'9' }) {
      stripped.ifEmpty { "0" }
    } else {
      clean
    }
  }

  fun classRollLookupHash(schoolClass: String, roll: String): String? {
    val r = normalizeRoll(roll)
    if (schoolClass !in SCHOOL_CLASSES || r.isEmpty()) return null
    return sha256Hex("cr:${classToDocKey(schoolClass)}:$r")
  }

  fun classRollLookupCandidates(schoolClass: String, roll: String): List<String> {
    if (schoolClass !in SCHOOL_CLASSES) return emptyList()
    val rawClean = normalizeDigits(roll.trim())
    if (rawClean.isEmpty()) return emptyList()
    val normalized = normalizeRoll(rawClean)
    return linkedSetOf(
      sha256Hex("cr:${classToDocKey(schoolClass)}:$normalized"),
      sha256Hex("cr:${classToDocKey(schoolClass)}:$rawClean"),
    ).toList()
  }

  fun classNameLookupHash(schoolClass: String, name: String): String? {
    val cleanName = name.trim().lowercase().replace(Regex("\\s+"), " ")
    if (schoolClass !in SCHOOL_CLASSES || cleanName.isEmpty()) return null
    return sha256Hex("cn:${classToDocKey(schoolClass)}:$cleanName")
  }

  private fun tokenizeNameForIndex(raw: String): List<String> {
    val cleaned =
      raw
        .trim()
        .lowercase()
        .replace("মোঃ", " ")
        .replace("মো.", " ")
        .replace("md.", " ")
        .replace("md ", " ")
        .replace("মোছাঃ", " ")
        .replace("মোছা.", " ")
        .replace(Regex("[.,:/()\\-]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.isEmpty()) return emptyList()
    val words = cleaned.split(' ').filter { it.length >= 2 }
    return (listOf(cleaned) + words).distinct()
  }

  fun nameTokenHashesForStudent(
    schoolClass: String,
    name: String,
    father: String,
    guardian: String,
  ): List<String> {
    if (schoolClass !in SCHOOL_CLASSES) return emptyList()
    val classKey = classToDocKey(schoolClass)
    val tokens = linkedSetOf<String>()
    tokens.addAll(tokenizeNameForIndex(name))
    tokens.addAll(tokenizeNameForIndex(father))
    tokens.addAll(tokenizeNameForIndex(guardian))
    return tokens.map { token -> sha256Hex("cnt:$classKey:$token") }
  }

  fun nameTokenLookupCandidates(schoolClass: String, query: String): List<String> {
    if (schoolClass !in SCHOOL_CLASSES) return emptyList()
    val classKey = classToDocKey(schoolClass)
    val tokens = tokenizeNameForIndex(query)
    val out = linkedSetOf<String>()
    classNameLookupHash(schoolClass, query)?.let { out.add(it) }
    tokens.forEach { token -> out.add(sha256Hex("cnt:$classKey:$token")) }
    return out.toList()
  }

  fun normalizeDigits(raw: String): String =
    buildString(raw.length) {
      for (ch in raw) {
        if (ch in '\u09E6'..'\u09EF') {
          append(('0'.code + (ch.code - '\u09E6'.code)).toChar())
        } else {
          append(ch)
        }
      }
    }

  fun todayDayOfWeekBn(calendar: Calendar = Calendar.getInstance()): String =
    when (calendar.get(Calendar.DAY_OF_WEEK)) {
      Calendar.SUNDAY -> "রবিবার"
      Calendar.MONDAY -> "সোমবার"
      Calendar.TUESDAY -> "মঙ্গলবার"
      Calendar.WEDNESDAY -> "বুধবার"
      Calendar.THURSDAY -> "বৃহস্পতিবার"
      Calendar.FRIDAY -> "শুক্রবার"
      Calendar.SATURDAY -> "শনিবার"
      else -> "রবিবার"
    }

  fun currentMinutesOfDay(calendar: Calendar = Calendar.getInstance()): Int =
    calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

  private fun parseSingleTimeToken(part: String): Int? {
    val clean = part.trim()
    if (clean.isEmpty()) return null
    val lower = clean.lowercase(Locale.US)
    val hasAm = lower.contains("am") || lower.contains("a.m") || clean.contains("সকাল")
    val hasPm =
      lower.contains("pm") ||
        lower.contains("p.m") ||
        clean.contains("দুপুর") ||
        clean.contains("বিকাল") ||
        clean.contains("বিকেল")

    val ascii = normalizeDigits(clean)
    val match = Regex("""(\d{1,2})(?:\s*[:.]\s*(\d{1,2}))?""").find(ascii) ?: return null
    var hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
    if (hour !in 0..23 || minute !in 0..59) return null

    when {
      hasPm && hour in 1..11 -> hour += 12
      hasAm && hour == 12 -> hour = 0
      !hasAm && !hasPm && hour in 1..6 -> hour += 12
    }
    return hour * 60 + minute
  }

  fun parseRoutineStartMinutes(timeRange: String): Int? {
    val startPart =
      timeRange
        .split('-', '–', '—')
        .firstOrNull()
        ?.trim()
        .orEmpty()
    return parseSingleTimeToken(startPart)
  }

  fun parseRoutineEndMinutes(timeRange: String): Int? {
    val parts = timeRange.split('-', '–', '—')
    val startMin = parseSingleTimeToken(parts.firstOrNull().orEmpty()) ?: return null
    val endMin = parts.getOrNull(1)?.let { parseSingleTimeToken(it) }
    return if (endMin != null && endMin > startMin) endMin else startMin + 45
  }

  fun findLiveAndNextPeriods(
    slots: List<ClassRoutineSlot>,
    calendar: Calendar = Calendar.getInstance(),
  ): LiveRoutineSnapshot {
    val dayBn = todayDayOfWeekBn(calendar)
    val nowMinutes = currentMinutesOfDay(calendar)
    val todaySlots =
      slots
        .filter { it.dayOfWeek == dayBn }
        .sortedWith(compareBy({ it.periodNumber }, { SCHOOL_CLASSES.indexOf(it.schoolClass) }))

    val parsed =
      todaySlots.mapNotNull { slot ->
        val start = parseRoutineStartMinutes(slot.timeRange) ?: return@mapNotNull null
        val end = parseRoutineEndMinutes(slot.timeRange) ?: (start + 45)
        LivePeriodSlotInfo(
          slot = slot,
          startMinutes = start,
          endMinutes = end,
          isActiveNow = nowMinutes in start until end,
        )
      }

    val active = parsed.filter { it.isActiveNow }
    val nextSlots =
      if (active.isNotEmpty()) {
        val nextStart = parsed.filter { it.startMinutes > nowMinutes }.minOfOrNull { it.startMinutes }
        if (nextStart != null) parsed.filter { it.startMinutes == nextStart } else emptyList()
      } else {
        val nearestUpcoming =
          parsed.filter { it.startMinutes >= nowMinutes }.minOfOrNull { it.startMinutes }
        if (nearestUpcoming != null) {
          parsed.filter { it.startMinutes == nearestUpcoming }
        } else {
          emptyList()
        }
      }

    val currentTimeDisplay = SimpleDateFormat("hh:mm a", Locale.US).format(calendar.time)
    val phaseStatusBn =
      when {
        todaySlots.isEmpty() -> "সাপ্তাহিক ছুটি / কোনো ক্লাস নেই ($dayBn)"
        nowMinutes in 600 until 615 -> "প্রাত্যহিক সমাবেশ চলছে (১০:০০–১০:১৫)"
        active.isNotEmpty() -> {
          val firstActive = active.first().slot
          "এখন ${firstActive.periodNumber}ম পিরিয়ড চলছে (${firstActive.timeRange})"
        }
        nowMinutes in 800 until 840 -> "টিফিন বিরতি (১:২০–২:০০)"
        nowMinutes < 600 -> "সকাল ১০:০০ টায় প্রাত্যহিক সমাবেশ ও ১০:১৫-তে ১ম পিরিয়ড"
        nextSlots.isNotEmpty() -> {
          val firstNext = nextSlots.first().slot
          "পরবর্তী ${firstNext.periodNumber}ম পিরিয়ড (${firstNext.timeRange})"
        }
        else -> "আজকের সকল পিরিয়ডের ক্লাস সমাপ্ত"
      }

    return LiveRoutineSnapshot(
      dayOfWeekBn = dayBn,
      activeNow = active,
      upcomingNext = nextSlots,
      todayAllCount = todaySlots.size,
      currentTimeDisplay = currentTimeDisplay,
      phaseStatusBn = phaseStatusBn,
    )
  }

  fun slotMatchesTeacher(
    teacherEmail: String,
    teacherName: String,
    loggedInEmailLower: String,
    loggedInName: String?,
  ): Boolean {
    val cleanUserEmail = loggedInEmailLower.trim().lowercase(Locale.US)
    if (cleanUserEmail.isEmpty()) return false
    val slotEmails =
      teacherEmail
        .split('/', ',', ';')
        .map { it.trim().lowercase(Locale.US) }
        .filter { it.isNotEmpty() }
    if (slotEmails.isNotEmpty() && cleanUserEmail in slotEmails) {
      return true
    }
    val cleanUserName =
      loggedInName.orEmpty().replace(Regex("\\s*\\([^)]*\\)"), "").trim()
    if (cleanUserName.isEmpty()) return false
    val candidateNames =
      teacherName
        .split('/', ',', '&', '|')
        .map { it.replace(Regex("\\s*\\([^)]*\\)"), "").trim() }
        .filter { it.isNotEmpty() }
    return candidateNames.any { cand ->
      cand.equals(cleanUserName, ignoreCase = true) ||
        cand.contains(cleanUserName, ignoreCase = true) ||
        cleanUserName.contains(cand, ignoreCase = true)
    } || teacherName.trim().equals(loggedInName.orEmpty().trim(), ignoreCase = true)
  }

  fun computeConsecutiveAbsences(
    students: List<Student>,
    records: List<AttendanceRecord>,
    minDays: Int = 3,
  ): List<ConsecutiveAbsenceAlert> {
    if (students.isEmpty() || records.isEmpty()) return emptyList()
    val sortedRecordsByClass =
      records
        .filter { it.date.isNotBlank() && it.statuses.isNotEmpty() }
        .groupBy { it.schoolClass }
        .mapValues { (_, list) -> list.sortedByDescending { it.date } }

    return students
      .mapNotNull { student ->
        val classRecords = sortedRecordsByClass[student.schoolClass] ?: return@mapNotNull null
        val absentDates = mutableListOf<String>()
        for (record in classRecords) {
          val status = record.statuses[student.id] ?: continue
          if (status == AttendanceStatus.ABSENT.raw) {
            absentDates.add(record.date)
          } else {
            break
          }
        }
        if (absentDates.size >= minDays) {
          ConsecutiveAbsenceAlert(
            student = student,
            streakDays = absentDates.size,
            latestAbsentDate = absentDates.first(),
            absentDates = absentDates,
          )
        } else {
          null
        }
      }
      .sortedWith(
        compareByDescending<ConsecutiveAbsenceAlert> { it.streakDays }
          .thenBy { SCHOOL_CLASSES.indexOf(it.student.schoolClass) }
          .thenBy { it.student.roll.toIntOrNull() ?: Int.MAX_VALUE }
          .thenBy { it.student.roll }
      )
  }

  fun computePeriodAttendanceReport(
    period: AttendanceReportPeriod,
    anchorDateIso: String,
    selectedClass: String,
    students: List<Student>,
    records: List<AttendanceRecord>,
  ): PeriodAttendanceReport {
    val cleanAnchor =
      if (anchorDateIso.length == 10) anchorDateIso else todayIsoDate()
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val datePredicate: (String) -> Boolean
    val periodLabelBn: String

    when (period) {
      AttendanceReportPeriod.DAILY -> {
        datePredicate = { it == cleanAnchor }
        periodLabelBn = "তারিখ: $cleanAnchor"
      }
      AttendanceReportPeriod.WEEKLY -> {
        val anchorDate = runCatching { sdf.parse(cleanAnchor) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply { time = anchorDate }
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val startIso = sdf.format(cal.time)
        datePredicate = { dt -> dt.length == 10 && dt >= startIso && dt <= cleanAnchor }
        periodLabelBn = "সপ্তাহ: $startIso থেকে $cleanAnchor (৭ দিন)"
      }
      AttendanceReportPeriod.MONTHLY -> {
        val monthPrefix = cleanAnchor.take(7)
        datePredicate = { dt -> dt.startsWith(monthPrefix) }
        periodLabelBn = "মাস: $monthPrefix"
      }
    }

    val filteredStudents =
      students
        .filter { selectedClass == "all" || it.schoolClass == selectedClass }
        .sortedWith(
          compareBy(
            { SCHOOL_CLASSES.indexOf(it.schoolClass) },
            { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
            { it.roll },
          )
        )

    val matchingRecords =
      records.filter { rec ->
        (selectedClass == "all" || rec.schoolClass == selectedClass) && datePredicate(rec.date)
      }

    val recordsByClass = matchingRecords.groupBy { it.schoolClass }

    val summaries =
      filteredStudents.map { student ->
        val classRecs = recordsByClass[student.schoolClass].orEmpty()
        var present = 0
        var late = 0
        var absent = 0
        classRecs.forEach { rec ->
          when (rec.statuses[student.id]) {
            AttendanceStatus.PRESENT.raw -> present++
            AttendanceStatus.LATE.raw -> late++
            AttendanceStatus.ABSENT.raw -> absent++
          }
        }
        val marked = present + late + absent
        StudentAttendanceSummary(
          student = student,
          presentDays = present,
          lateDays = late,
          absentDays = absent,
          markedDays = marked,
        )
      }

    val classBreakdown = linkedMapOf<String, Double>()
    val targetClasses =
      if (selectedClass == "all") SCHOOL_CLASSES else listOf(selectedClass)
    targetClasses.forEach { cls ->
      val clsSummaries = summaries.filter { it.student.schoolClass == cls }
      val clsMarked = clsSummaries.sumOf { it.markedDays }
      val clsAttended = clsSummaries.sumOf { it.presentDays + it.lateDays }
      classBreakdown[cls] =
        if (clsMarked > 0) (clsAttended.toDouble() / clsMarked.toDouble()) * 100.0 else 0.0
    }

    val totalMarked = summaries.sumOf { it.markedDays }
    val totalAttended = summaries.sumOf { it.presentDays + it.lateDays }
    val totalAbsent = summaries.sumOf { it.absentDays }
    val overallRate =
      if (totalMarked > 0) (totalAttended.toDouble() / totalMarked.toDouble()) * 100.0 else 0.0

    return PeriodAttendanceReport(
      period = period,
      anchorDateIso = cleanAnchor,
      periodLabelBn = periodLabelBn,
      classBreakdown = classBreakdown,
      studentSummaries = summaries,
      totalMarksCount = totalMarked,
      totalAttendedCount = totalAttended,
      totalAbsentCount = totalAbsent,
      overallRatePercent = overallRate,
    )
  }

  fun paymentStatusLabelBn(status: String): String =
    when (status.lowercase(Locale.US)) {
      "verified" -> "যাচাইকৃত (পরিশোধিত)"
      "rejected" -> "বাতিলকৃত"
      else -> "অপেক্ষমাণ (যাচাই চলছে)"
    }

  fun defaultFeeAmount(config: PaymentAccountsConfig, feeType: String): Long =
    when (feeType) {
      "পরীক্ষার ফি" -> config.examFeeDefault
      "সেশন ফি" -> config.sessionFeeDefault
      "ভর্তি ফি" -> config.admissionFeeDefault
      "ফরম ফিলাপ ফি" -> config.formFillupFeeDefault
      "রেজিস্ট্রেশন ফি" -> config.registrationFeeDefault
      "বিদ্যুৎ ও বিদ্যালয় ফি" -> config.utilityFeeDefault
      else -> 300L
    }

  fun calculateAge(
    birthDateIso: String,
    targetDateIso: String = todayIsoDate(),
  ): Result<AgeCalculationResult> {
    val cleanBirth = normalizeDigits(birthDateIso.trim())
    val cleanTarget = normalizeDigits(targetDateIso.trim())
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    val birthDate = runCatching { sdf.parse(cleanBirth) }.getOrNull()
      ?: return Result.failure(IllegalArgumentException("সঠিক জন্ম তারিখ দিন (YYYY-MM-DD)।"))
    val targetDate = runCatching { sdf.parse(cleanTarget) }.getOrNull()
      ?: return Result.failure(IllegalArgumentException("সঠিক লক্ষ্য তারিখ দিন (YYYY-MM-DD)।"))

    val bCal = Calendar.getInstance().apply {
      time = birthDate
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val tCal = Calendar.getInstance().apply {
      time = targetDate
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    if (bCal.after(tCal)) {
      return Result.failure(IllegalArgumentException("জন্ম তারিখ লক্ষ্য তারিখের পর হতে পারবে না।"))
    }

    var years = tCal.get(Calendar.YEAR) - bCal.get(Calendar.YEAR)
    var months = tCal.get(Calendar.MONTH) - bCal.get(Calendar.MONTH)
    var days = tCal.get(Calendar.DAY_OF_MONTH) - bCal.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
      val prevMonth = (tCal.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.DAY_OF_MONTH, -1)
      }
      days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
      months--
    }
    if (months < 0) {
      months += 12
      years--
    }

    val diffMillis = tCal.timeInMillis - bCal.timeInMillis
    val totalDays = kotlin.math.round(diffMillis / 86_400_000.0).toLong().coerceAtLeast(0L)
    val totalWeeks = totalDays / 7L
    val remainingWeekDays = (totalDays % 7L).toInt()
    val totalMonths = years * 12 + months

    val nextBirthday = (bCal.clone() as Calendar).apply {
      set(Calendar.YEAR, tCal.get(Calendar.YEAR))
      if (get(Calendar.DAY_OF_YEAR) < tCal.get(Calendar.DAY_OF_YEAR)) {
        add(Calendar.YEAR, 1)
      }
      // Handle Feb 29 safely if non-leap year clamped to Feb 28
      if (bCal.get(Calendar.MONTH) == Calendar.FEBRUARY && bCal.get(Calendar.DAY_OF_MONTH) == 29) {
        val maxFeb = getActualMaximum(Calendar.DAY_OF_MONTH)
        if (get(Calendar.DAY_OF_MONTH) > maxFeb) {
          set(Calendar.DAY_OF_MONTH, maxFeb)
        }
      }
    }
    val nextMillis = nextBirthday.timeInMillis - tCal.timeInMillis
    val daysUntilNext = kotlin.math.round(nextMillis / 86_400_000.0).toInt().coerceAtLeast(0)

    val guidance =
      when {
        years < 10 -> "প্রাথমিক স্তরের বয়স (১০+ বছর হলে ষষ্ঠ শ্রেণিতে ভর্তির উপযোগী)।"
        years == 10 -> "ষষ্ঠ শ্রেণিতে ভর্তির উপযোগী বয়স (সর্বনিম্ন ১০+ বছর)।"
        years == 11 -> "ষষ্ঠ বা সপ্তম শ্রেণির উপযোগী বয়স।"
        years == 12 -> "সপ্তম বা অষ্টম শ্রেণির উপযোগী বয়স।"
        years == 13 -> "অষ্টম বা নবম শ্রেণির উপযোগী বয়স (জেএসসি/বোর্ড নিবন্ধন)।"
        years == 14 -> "নবম শ্রেণির উপযোগী বয়স (এসএসসি বোর্ড রেজিস্ট্রেশন শুরু)।"
        years in 15..17 -> "দশম শ্রেণি ও এসএসসি পরীক্ষার উপযোগী বয়স।"
        else -> "সাধারণ বয়স হিসাব সম্পন্ন হয়েছে (১৮+ বছর)।"
      }

    return Result.success(
      AgeCalculationResult(
        years = years,
        months = months,
        days = days,
        totalDays = totalDays,
        totalWeeks = totalWeeks,
        remainingWeekDays = remainingWeekDays,
        totalMonths = totalMonths,
        daysUntilNextBirthday = daysUntilNext,
        birthDateIso = cleanBirth,
        targetDateIso = cleanTarget,
        schoolClassGuidanceBn = guidance,
      )
    )
  }

  fun computeClassroomLiveStatus(
    camera: ClassroomCameraFeed,
    snapshot: LiveRoutineSnapshot,
    lessonTopics: List<DailyLessonTopic>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    todayIso: String = todayIsoDate(),
  ): ClassroomLiveStatus {
    val activePeriod =
      snapshot.activeNow.firstOrNull { info ->
        (camera.schoolClass != "all" && info.slot.schoolClass == camera.schoolClass) ||
          (camera.roomNumber.isNotBlank() && info.slot.room.contains(camera.roomNumber))
      }
    val nextPeriod =
      snapshot.upcomingNext.firstOrNull { info ->
        (camera.schoolClass != "all" && info.slot.schoolClass == camera.schoolClass) ||
          (camera.roomNumber.isNotBlank() && info.slot.room.contains(camera.roomNumber))
      }

    val todayClassTopics =
      lessonTopics.filter { topic ->
        topic.lessonDate == todayIso &&
          (camera.schoolClass != "all" && topic.schoolClass == camera.schoolClass)
      }
    val todayTopic =
      if (activePeriod != null) {
        todayClassTopics.firstOrNull { it.periodNumber == activePeriod.slot.periodNumber }
          ?: todayClassTopics.maxByOrNull { it.periodNumber }
      } else {
        todayClassTopics.maxByOrNull { it.periodNumber }
      }

    val classStudents =
      if (camera.schoolClass in SCHOOL_CLASSES) {
        students
          .filter { it.schoolClass == camera.schoolClass }
          .sortedWith(compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll }))
      } else {
        emptyList()
      }
    val todayRecord =
      if (camera.schoolClass in SCHOOL_CLASSES) {
        attendanceRecords.firstOrNull { it.schoolClass == camera.schoolClass && it.date == todayIso }
      } else {
        null
      }

    val presentList = mutableListOf<Student>()
    val lateList = mutableListOf<Student>()
    val absentList = mutableListOf<Student>()
    classStudents.forEach { st ->
      when (todayRecord?.statuses?.get(st.id)) {
        AttendanceStatus.PRESENT.raw -> presentList.add(st)
        AttendanceStatus.LATE.raw -> lateList.add(st)
        AttendanceStatus.ABSENT.raw -> absentList.add(st)
      }
    }

    val totalPresent =
      if (presentList.isNotEmpty() || classStudents.isNotEmpty()) presentList.size
      else todayRecord?.statuses?.values?.count { it == AttendanceStatus.PRESENT.raw } ?: 0
    val totalLate =
      if (lateList.isNotEmpty() || classStudents.isNotEmpty()) lateList.size
      else todayRecord?.statuses?.values?.count { it == AttendanceStatus.LATE.raw } ?: 0
    val totalAbsent =
      if (absentList.isNotEmpty() || classStudents.isNotEmpty()) absentList.size
      else todayRecord?.statuses?.values?.count { it == AttendanceStatus.ABSENT.raw } ?: 0

    return ClassroomLiveStatus(
      camera = camera,
      activePeriod = activePeriod,
      nextPeriod = nextPeriod,
      todayTopic = todayTopic,
      totalClassStudents = classStudents.size,
      presentStudents = presentList,
      lateStudents = lateList,
      absentStudents = absentList,
      presentCount = totalPresent,
      lateCount = totalLate,
      absentCount = totalAbsent,
      attendanceMarkedToday = todayRecord != null && todayRecord.statuses.isNotEmpty(),
    )
  }

  private fun escapeTableField(value: String): String =
    buildString(value.length + 4) {
      value.forEach { ch ->
        when (ch) {
          '\\' -> append("\\\\")
          '|' -> append("\\p")
          '\n' -> append("\\n")
          '\r' -> Unit
          ';' -> append("\\s")
          else -> append(ch)
        }
      }
    }

  private fun unescapeTableField(value: String): String {
    val out = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
      val ch = value[i]
      if (ch == '\\' && i + 1 < value.length) {
        when (value[i + 1]) {
          '\\' -> { out.append('\\'); i += 2; continue }
          'p' -> { out.append('|'); i += 2; continue }
          'n' -> { out.append('\n'); i += 2; continue }
          's' -> { out.append(';'); i += 2; continue }
        }
      }
      out.append(ch)
      i++
    }
    return out.toString()
  }

  fun encodeLetterheadTable(table: LetterheadTableData): String {
    val cols = table.columns.take(8).joinToString("|") { escapeTableField(it) }
    val rows =
      table.rows.take(50).joinToString(";") { row ->
        table.columns.indices.joinToString("|") { idx ->
          escapeTableField(row.getOrElse(idx) { "" })
        }
      }
    return "COLS:$cols\nROWS:$rows"
  }

  fun decodeLetterheadTable(encoded: String): LetterheadTableData {
    if (encoded.isBlank()) return LetterheadTableData()
    val lines = encoded.lines()
    val colsRaw = lines.firstOrNull { it.startsWith("COLS:") }?.removePrefix("COLS:") ?: return LetterheadTableData()
    val rowsRaw = lines.firstOrNull { it.startsWith("ROWS:") }?.removePrefix("ROWS:").orEmpty()
    val columns =
      splitEscaped(colsRaw, '|').map { unescapeTableField(it) }.ifEmpty {
        LetterheadTableData().columns
      }
    val rows =
      if (rowsRaw.isBlank()) {
        listOf(List(columns.size) { "" })
      } else {
        splitEscaped(rowsRaw, ';').map { rowStr ->
          val cells = splitEscaped(rowStr, '|').map { unescapeTableField(it) }
          List(columns.size) { idx -> cells.getOrElse(idx) { "" } }
        }
      }
    return LetterheadTableData(columns = columns, rows = rows)
  }

  private fun splitEscaped(input: String, delimiter: Char): List<String> {
    if (input.isEmpty()) return emptyList()
    val parts = mutableListOf<String>()
    val current = StringBuilder()
    var escaped = false
    for (ch in input) {
      if (escaped) {
        current.append('\\').append(ch)
        escaped = false
      } else if (ch == '\\') {
        escaped = true
      } else if (ch == delimiter) {
        parts.add(current.toString())
        current.clear()
      } else {
        current.append(ch)
      }
    }
    if (escaped) current.append('\\')
    parts.add(current.toString())
    return parts
  }
}

enum class DashboardNoticeCategory(val labelBn: String) {
  COACHING("অতিরিক্ত ক্লাস (১০:০০–২:০০)"),
  REGULAR_CLASS("নিয়মিত ক্লাস (১০:১৫)"),
  NOTICE("বিদ্যালয় নোটিশ"),
}

data class DashboardNoticeItem(
  val id: String,
  val category: DashboardNoticeCategory,
  val title: String,
  val subtitle: String,
  val badgeLabel: String,
  val isUrgent: Boolean = false,
)

data class DashboardNotificationConfig(
  val enabled: Boolean = true,
  val orderedIds: List<String> = emptyList(),
  val dismissedIds: Set<String> = emptySet(),
)

data class ClassPromotionLog(
  val id: String,
  val timestampDisplay: String,
  val promotedCount: Int,
  val includeClass8To9: Boolean,
  val summaryText: String,
  val reverted: Boolean = false,
)

data class ClassPromotionSnapshot(
  val logId: String,
  val timestampDisplay: String,
  val includeClass8To9: Boolean,
  val summaryText: String,
  val previousClassByStudentId: Map<String, String>,
  val previousRollByStudentId: Map<String, String> = emptyMap(),
)

data class MeritRollCandidate(
  val student: Student,
  val gpa: Double,
  val totalMarks: Long,
  val letterGrade: String,
  val subjectCount: Int,
  val isPassed: Boolean,
  val newRoll: String = "",
  val meritPosition: Int = 0,
)

object MeritRollRanker {
  fun rankCandidates(candidates: List<MeritRollCandidate>): List<MeritRollCandidate> {
    if (candidates.isEmpty()) return emptyList()
    val sorted =
      candidates.sortedWith(
        compareByDescending<MeritRollCandidate> { it.isPassed && it.gpa > 0.0 }
          .thenByDescending { it.gpa }
          .thenByDescending { it.totalMarks }
          .thenBy { SchoolFormatters.normalizeDigits(it.student.roll).toIntOrNull() ?: Int.MAX_VALUE }
          .thenBy { it.student.name }
      )
    return sorted.mapIndexed { idx, item ->
      val pos = idx + 1
      item.copy(newRoll = pos.toString(), meritPosition = pos)
    }
  }
}

