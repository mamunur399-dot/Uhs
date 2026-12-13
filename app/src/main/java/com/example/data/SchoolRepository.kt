package com.example.data

import android.content.Context
import com.example.R
import com.example.security.DeviceSecurityHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class AttendanceSyncOutcome {
  SYNCED_CLOUD,
  QUEUED_OFFLINE,
}

data class AttendanceSyncSnapshot(
  val records: List<AttendanceRecord> = emptyList(),
  val pendingDocIds: Set<String> = emptySet(),
  val isFromCache: Boolean = false,
)

class SchoolRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Google দিয়ে লগইন করা প্রয়োজন।")

  private fun <T> observeSharedCollection(
    collectionName: String,
    mapper: (DocumentSnapshot) -> T?,
  ): Flow<List<T>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection(collectionName)
        .snapshots()
        .map { snapshot -> snapshot.documents.mapNotNull(mapper) }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
          }
          throw error
        }
    )
  }

  fun observeOwnStaffProfile(emailLower: String): Flow<StaffMember?> {
    if (emailLower.isBlank()) return flowOf(null)
    return flow {
      val uid = requireUserId()
      val path = "staff_directory/$emailLower"
      emitAll(
        db.collection("staff_directory")
          .document(emailLower)
          .snapshots()
          .map { doc ->
            if (doc.exists()) {
              doc.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
              null
            }
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              emit(null)
              return@catch
            }
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.GET, path)
            }
            throw error
          }
      )
    }
  }

  fun observeStaffDirectory(): Flow<List<StaffMember>> =
    observeSharedCollection("staff_directory") { doc ->
      doc.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeAttendanceWithSync(): Flow<AttendanceSyncSnapshot> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("attendance")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snapshot ->
          val records =
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(
                AttendanceRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            }
          val pendingIds =
            snapshot.documents
              .filter { it.metadata.hasPendingWrites() }
              .map { it.id }
              .toSet()
          AttendanceSyncSnapshot(
            records = records,
            pendingDocIds = pendingIds,
            isFromCache = snapshot.metadata.isFromCache,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, "attendance")
          }
          throw error
        }
    )
  }

  fun observeAttendance(): Flow<List<AttendanceRecord>> =
    observeAttendanceWithSync().map { it.records }

  fun observeApplications(isAdmin: Boolean): Flow<List<AdmissionApplication>> {
    if (isAdmin) {
      return observeSharedCollection("applications") { doc ->
        doc.toObject(
          AdmissionApplication::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }
    }
    return flow {
      val uid = requireUserId()
      emitAll(
        db.collection("applications")
          .whereEqualTo("applicantUid", uid)
          .snapshots()
          .map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(
                AdmissionApplication::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            }
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, "applications")
            }
            throw error
          }
      )
    }
  }

  fun observeResults(): Flow<List<ExamResult>> =
    observeSharedCollection("results") { doc ->
      doc.toObject(ExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeClassRoutines(): Flow<List<ClassRoutineSlot>> =
    observeSharedCollection("class_routines") { doc ->
      doc.toObject(ClassRoutineSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeSscCoachingRoutines(): Flow<List<SscCoachingSlot>> =
    observeSharedCollection("ssc_coaching_routines") { doc ->
      doc.toObject(SscCoachingSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeSscCoachingLogs(): Flow<List<SscCoachingLog>> =
    observeSharedCollection("ssc_coaching_logs") { doc ->
      doc.toObject(SscCoachingLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeTeacherAssignments(
    isAdmin: Boolean,
    teacherEmailLower: String,
  ): Flow<List<TeacherSubjectAssignment>> {
    if (isAdmin) {
      return observeSharedCollection("teacher_assignments") { doc ->
        doc.toObject(
          TeacherSubjectAssignment::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }
    }
    if (teacherEmailLower.isBlank()) return flowOf(emptyList())
    return flow {
      val uid = requireUserId()
      emitAll(
        db.collection("teacher_assignments")
          .whereEqualTo("teacherEmail", teacherEmailLower)
          .snapshots()
          .map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(
                TeacherSubjectAssignment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            }
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, "teacher_assignments")
            }
            throw error
          }
      )
    }
  }

  fun observeSubjectMarksSheets(
    isAdmin: Boolean,
    teacherEmailLower: String,
  ): Flow<List<SubjectMarksSheet>> {
    if (isAdmin) {
      return observeSharedCollection("subject_marks_sheets") { doc ->
        doc.toObject(
          SubjectMarksSheet::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }
    }
    if (teacherEmailLower.isBlank()) return flowOf(emptyList())
    return flow {
      val uid = requireUserId()
      emitAll(
        db.collection("subject_marks_sheets")
          .whereEqualTo("teacherEmail", teacherEmailLower)
          .snapshots()
          .map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(
                SubjectMarksSheet::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            }
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, "subject_marks_sheets")
            }
            throw error
          }
      )
    }
  }

  fun observeExamRoutines(): Flow<List<ExamRoutineEntry>> =
    observeSharedCollection("exam_routines") { doc ->
      doc.toObject(ExamRoutineEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeExamSyllabi(): Flow<List<ExamSyllabusEntry>> =
    observeSharedCollection("exam_syllabi") { doc ->
      doc.toObject(ExamSyllabusEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeNotices(): Flow<List<SchoolNotice>> =
    observeSharedCollection("notices") { doc ->
      doc.toObject(SchoolNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeHeadTeacherProfile(): Flow<HeadTeacherProfile?> = flow {
    val uid = requireUserId()
    val path = "school_config/head_teacher"
    emitAll(
      db.collection("school_config")
        .document("head_teacher")
        .snapshots()
        .map { doc ->
          if (doc.exists()) {
            doc.toObject(HeadTeacherProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observePublicStaffProfiles(): Flow<List<PublicStaffProfile>> =
    observeSharedCollection("staff_profiles") { doc ->
      doc.toObject(PublicStaffProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeLessonTopics(): Flow<List<DailyLessonTopic>> =
    observeSharedCollection("lesson_topics") { doc ->
      doc.toObject(DailyLessonTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observePhotoGallery(): Flow<List<GalleryPhoto>> =
    observeSharedCollection("photo_gallery") { doc ->
      doc.toObject(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observeAppUpdateConfig(): Flow<AppUpdateConfig?> = flow {
    val uid = requireUserId()
    val path = "school_config/app_update"
    emitAll(
      db.collection("school_config")
        .document("app_update")
        .snapshots()
        .map { doc ->
          if (doc.exists()) {
            doc.toObject(AppUpdateConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeExamInstructionsConfig(): Flow<ExamInstructionsConfig?> = flow {
    val uid = requireUserId()
    val path = "school_config/exam_instructions"
    emitAll(
      db.collection("school_config")
        .document("exam_instructions")
        .snapshots()
        .map { doc ->
          if (doc.exists()) {
            doc.toObject(ExamInstructionsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeChapterNotes(): Flow<List<ChapterNote>> =
    observeSharedCollection("chapter_notes") { doc ->
      doc.toObject(ChapterNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

  fun observePaymentAccountsConfig(): Flow<PaymentAccountsConfig?> = flow {
    val uid = requireUserId()
    val path = "school_config/payment_accounts"
    emitAll(
      db.collection("school_config")
        .document("payment_accounts")
        .snapshots()
        .map { doc ->
          if (doc.exists()) {
            doc.toObject(PaymentAccountsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeFeePayments(isAdmin: Boolean): Flow<List<FeePaymentRecord>> {
    if (isAdmin) {
      return observeSharedCollection("fee_payments") { doc ->
        doc.toObject(FeePaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }
    return flow {
      val uid = requireUserId()
      emitAll(
        db.collection("fee_payments")
          .whereEqualTo("userId", uid)
          .snapshots()
          .map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(FeePaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
          }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, "fee_payments")
            }
            throw error
          }
      )
    }
  }

  suspend fun saveStaffMember(
    email: String,
    name: String,
    designation: String,
    assignedClass: String,
    role: String = "teacher",
  ): Result<Unit> {
    val cleanEmail = email.trim().lowercase()
    val docPath = "staff_directory/$cleanEmail"
    return try {
      val uid = requireUserId()
      require(cleanEmail.contains("@") && cleanEmail.contains(".") && cleanEmail.length in 5..160) {
        "সঠিক Gmail ঠিকানা লিখুন।"
      }
      val cleanName = name.trim().take(120)
      val cleanDesignation = designation.trim().ifEmpty { "সহকারী শিক্ষক" }.take(80)
      require(cleanName.isNotEmpty()) { "শিক্ষকের নাম লিখুন।" }
      val validClass = if (assignedClass == "all" || assignedClass in SCHOOL_CLASSES) assignedClass else "all"
      val validRole = if (role == "admin") "admin" else "teacher"

      val docRef = db.collection("staff_directory").document(cleanEmail)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef
          .update(
            mapOf(
              "name" to cleanName,
              "designation" to cleanDesignation,
              "assignedClass" to validClass,
              "role" to validRole,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "email" to cleanEmail,
              "name" to cleanName,
              "designation" to cleanDesignation,
              "assignedClass" to validClass,
              "role" to validRole,
              "addedByUid" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun removeStaffMember(email: String): Result<Unit> {
    val cleanEmail = email.trim().lowercase()
    val docPath = "staff_directory/$cleanEmail"
    return try {
      requireUserId()
      require(cleanEmail.isNotBlank())
      db.collection("staff_directory").document(cleanEmail).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveAttendance(
    schoolClass: String,
    date: String,
    statuses: Map<String, String>,
    markedByName: String,
    markedByEmail: String,
    markedByRole: UserRole,
    knownExistingRecord: Boolean = false,
  ): Result<AttendanceSyncOutcome> {
    val docId = SchoolFormatters.attendanceDocId(schoolClass, date)
    var docPath = "attendance/$docId"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(date.length == 10) { "তারিখের ফরম্যাট সঠিক নয়।" }
      val validStatusValues = setOf("present", "absent", "late")
      val cleanStatuses =
        statuses
          .filterKeys { it.isNotBlank() }
          .filterValues { it in validStatusValues }
      require(cleanStatuses.size <= 500) { "একবারে সর্বোচ্চ ৫০০ শিক্ষার্থীর হাজিরা সংরক্ষণ করা যাবে।" }

      val cleanMarkerName =
        markedByName.trim().ifEmpty { markedByEmail.ifEmpty { "শিক্ষক" } }.take(120)
      val cleanMarkerEmail = markedByEmail.trim().lowercase().take(160)
      val roleRaw = if (markedByRole == UserRole.ADMIN) "admin" else "teacher"

      val docRef = db.collection("attendance").document(docId)
      docPath = docRef.path
      val cachedSnap = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
      val resolvedExisting =
        when {
          cachedSnap != null && cachedSnap.exists() -> true
          else -> {
            val serverSnap = withTimeoutOrNull(3_000L) { runCatching { docRef.get().await() }.getOrNull() }
            serverSnap?.exists() ?: knownExistingRecord
          }
        }

      val writeTask =
        if (resolvedExisting) {
          docRef.update(
            mapOf(
              "statuses" to cleanStatuses,
              "markedByUid" to uid,
              "markedByName" to cleanMarkerName,
              "markedByEmail" to cleanMarkerEmail,
              "markedByRole" to roleRaw,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        } else {
          docRef.set(
            mapOf(
              "userId" to uid,
              "schoolClass" to schoolClass,
              "date" to date,
              "statuses" to cleanStatuses,
              "markedByUid" to uid,
              "markedByName" to cleanMarkerName,
              "markedByEmail" to cleanMarkerEmail,
              "markedByRole" to roleRaw,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }

      val syncedOnline = withTimeoutOrNull(5_000L) { writeTask.await(); true } ?: false
      Result.success(
        if (syncedOnline) AttendanceSyncOutcome.SYNCED_CLOUD
        else AttendanceSyncOutcome.QUEUED_OFFLINE
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitAdmission(
    name: String,
    englishName: String,
    dob: String,
    gender: String,
    father: String,
    mother: String,
    guardian: String,
    phone: String,
    relation: String,
    previousSchool: String,
    birthRegNo: String,
    applicationDate: String,
    address: String,
    fatherNid: String = "",
    motherNid: String = "",
    studentPhotoBase64: String = "",
    photoPdfName: String = "",
    parentsNidPdfName: String = "",
    birthRegPdfName: String = "",
    class5CertPdfName: String = "",
    testimonialPdfName: String = "",
  ): Result<String> {
    val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
    val appId = "ADM-${System.currentTimeMillis().toString().takeLast(6)}-$suffix"
    var docPath = "applications/$appId"
    return try {
      val uid = requireUserId()
      val email = auth.currentUser?.email.orEmpty().trim().lowercase().take(160)
      val cleanName = name.trim()
      val cleanFather = father.trim()
      val cleanPhone = phone.trim()

      require(cleanName.isNotEmpty() && cleanName.length <= 120) { "শিক্ষার্থীর বাংলা নাম লিখুন।" }
      require(cleanFather.isNotEmpty() && cleanFather.length <= 120) { "পিতার নাম লিখুন।" }
      require(cleanPhone.isNotEmpty() && cleanPhone.length <= 30) { "অভিভাবকের মোবাইল নম্বর লিখুন।" }

      val docRef = db.collection("applications").document(appId)
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "applicantUid" to uid,
          "applicantEmail" to email,
          "name" to cleanName,
          "englishName" to englishName.trim().take(120),
          "dob" to dob.trim().take(20),
          "gender" to gender.trim().take(30),
          "father" to cleanFather,
          "mother" to mother.trim().take(120),
          "guardian" to guardian.trim().take(120),
          "phone" to cleanPhone,
          "relation" to (relation.trim().ifEmpty { "পিতা" }).take(40),
          "previousSchool" to previousSchool.trim().take(160),
          "birthRegNo" to birthRegNo.trim().take(40),
          "applicationDate" to applicationDate.trim().take(20),
          "address" to address.trim().take(300),
          "fatherNid" to fatherNid.trim().take(30),
          "motherNid" to motherNid.trim().take(30),
          "studentPhotoBase64" to studentPhotoBase64.take(55_000),
          "photoPdfName" to photoPdfName.trim().take(160),
          "parentsNidPdfName" to parentsNidPdfName.trim().take(160),
          "birthRegPdfName" to birthRegPdfName.trim().take(160),
          "class5CertPdfName" to class5CertPdfName.trim().take(160),
          "testimonialPdfName" to testimonialPdfName.trim().take(160),
          "status" to "Pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(appId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun approveApplication(
    application: AdmissionApplication,
    nextRoll: String,
    existingStudents: List<Student>,
    studentsRepository: StudentsRepository,
  ): Result<Unit> {
    var docPath = "applications/${application.id}"
    return try {
      val uid = requireUserId()
      require(application.id.isNotBlank()) { "Application ID cannot be blank." }
      require(application.status == "Pending") { "এই আবেদনটি ইতোমধ্যে প্রক্রিয়া করা হয়েছে।" }

      val appRef = db.collection("applications").document(application.id)
      val studentRef = db.collection(StudentsRepository.COLLECTION_STUDENTS).document()
      val contactRef =
        db.collection(StudentsRepository.COLLECTION_STUDENT_CONTACTS).document(studentRef.id)
      docPath = appRef.path

      val admDate = application.applicationDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(20)
      val cleanGuardian = application.guardian.ifBlank { application.father }.trim().take(120)
      val cleanRelation = if (application.relation in GUARDIAN_RELATIONS) application.relation else "পিতা"
      val cleanPhone = application.phone.trim().take(30)
      val cleanFather = application.father.trim().take(120)
      val cleanName = application.name.trim().take(120)
      val cleanRoll = nextRoll.trim().take(20)
      val cleanPhotoBase64 = application.studentPhotoBase64.trim().take(60_000)

      val batch = db.batch()
      batch.set(
        studentRef,
        mapOf(
          "userId" to uid,
          "schoolClass" to "৬",
          "roll" to cleanRoll,
          "name" to cleanName,
          "admissionDate" to admDate,
          "guardian" to cleanGuardian,
          "phone" to "",
          "relation" to cleanRelation,
          "father" to cleanFather,
          "photoBase64" to cleanPhotoBase64,
          "photoUrl" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        contactRef,
        mapOf(
          "userId" to uid,
          "studentId" to studentRef.id,
          "phone" to cleanPhone,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        appRef,
        mapOf(
          "status" to "Approved",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      val newStudent =
        Student(
          id = studentRef.id,
          userId = uid,
          schoolClass = "৬",
          roll = cleanRoll,
          name = cleanName,
          admissionDate = admDate,
          guardian = cleanGuardian,
          phone = cleanPhone,
          relation = cleanRelation,
          father = cleanFather,
          photoBase64 = cleanPhotoBase64,
        )
      studentsRepository.syncPortalForStudents(
        changedStudents = listOf(newStudent),
        allStudents = existingStudents + newStudent,
      )

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun rejectApplication(applicationId: String): Result<Unit> {
    var docPath = "applications/$applicationId"
    return try {
      requireUserId()
      require(applicationId.isNotBlank()) { "Application ID cannot be blank." }
      val appRef = db.collection("applications").document(applicationId)
      docPath = appRef.path
      appRef
        .update(
          mapOf(
            "status" to "Rejected",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveExamResult(
    student: Student,
    examType: String,
    subjectMarks: Map<String, SubjectMark>,
    resultDate: String,
    published: Boolean = true,
  ): Result<Unit> {
    val docId = SchoolFormatters.resultDocId(student.id, examType)
    var docPath = "results/$docId"
    return try {
      val uid = requireUserId()
      require(student.id.isNotBlank()) { "শিক্ষার্থী নির্বাচন করুন।" }
      require(examType in EXAM_TYPES) { "সঠিক পরীক্ষা নির্বাচন করুন।" }
      require(subjectMarks.isNotEmpty() && subjectMarks.size <= 18) {
        "কমপক্ষে একটি বিষয়ের লিখিত, এমসিকিউ বা ব্যবহারিক নম্বর লিখুন।"
      }

      val validSubjectKeys = SCHOOL_SUBJECTS.map { it.key }.toSet()
      val serializedMarks = linkedMapOf<String, Map<String, Long>>()
      var total = 0L
      subjectMarks.forEach { (key, mark) ->
        require(key in validSubjectKeys) { "অবৈধ বিষয়: $key" }
        require(mark.cq in 0L..100L && mark.mcq in 0L..100L && mark.practical in 0L..100L) {
          "লিখিত, এমসিকিউ ও ব্যবহারিক নম্বর ০ থেকে ১০০ এর মধ্যে হতে হবে।"
        }
        val subjectTotal = mark.cq + mark.mcq + mark.practical
        require(subjectTotal in 0L..100L) {
          "একটি বিষয়ের লিখিত, এমসিকিউ ও ব্যবহারিক মোট নম্বর সর্বোচ্চ ১০০ হতে পারবে।"
        }
        serializedMarks[key] =
          mapOf(
            "cq" to mark.cq,
            "mcq" to mark.mcq,
            "practical" to mark.practical,
            "total" to subjectTotal,
          )
        total += subjectTotal
      }

      val subjectCount = serializedMarks.size.toLong()
      val docRef = db.collection("results").document(docId)
      docPath = docRef.path
      val existing = docRef.get().await()
      val existingCreatedAt = existing.getTimestamp("createdAt")
      val cleanDate = resultDate.trim().take(20)
      if (existing.exists() && existingCreatedAt != null) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "studentId" to student.id,
              "examType" to examType,
              "subjectMarks" to serializedMarks,
              "subjectCount" to subjectCount,
              "total" to total,
              "published" to published,
              "resultDate" to cleanDate,
              "createdAt" to existingCreatedAt,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "studentId" to student.id,
              "examType" to examType,
              "subjectMarks" to serializedMarks,
              "subjectCount" to subjectCount,
              "total" to total,
              "published" to published,
              "resultDate" to cleanDate,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      if (published) {
        syncPublishedResultToPortal(
          student = student,
          examType = examType,
          subjectMarks = serializedMarks,
          subjectCount = subjectCount,
          total = total,
          resultDate = cleanDate,
        )
      } else {
        removePublishedResultFromPortal(studentId = student.id, examType = examType)
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setExamResultPublished(
    student: Student,
    result: ExamResult,
    published: Boolean,
  ): Result<Unit> {
    val docId = result.id.ifBlank { SchoolFormatters.resultDocId(student.id, result.examType) }
    val docPath = "results/$docId"
    return try {
      requireUserId()
      val subjectMarks = result.resolvedSubjectMarks()
      val serializedMarks =
        subjectMarks.mapValues { (_, mark) ->
          val total = mark.resolvedMarkTotal()
          mapOf(
            "cq" to mark.cq,
            "mcq" to mark.mcq,
            "practical" to mark.practical,
            "total" to total,
          )
        }
      val total = result.resolvedTotal()
      val subjectCount = result.resolvedSubjectCount().toLong()
      val cleanDate = result.resultDate.ifBlank { SchoolFormatters.todayIsoDate() }.take(20)

      db.collection("results")
        .document(docId)
        .update(
          mapOf(
            "subjectMarks" to serializedMarks,
            "subjectCount" to subjectCount,
            "total" to total,
            "published" to published,
            "resultDate" to cleanDate,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      if (published) {
        syncPublishedResultToPortal(
          student = student,
          examType = result.examType,
          subjectMarks = serializedMarks,
          subjectCount = subjectCount,
          total = total,
          resultDate = cleanDate,
        )
      } else {
        removePublishedResultFromPortal(studentId = student.id, examType = result.examType)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun publishExamResultsForExam(
    examType: String,
    schoolClassFilter: String?,
    students: List<Student>,
    results: List<ExamResult>,
  ): Result<Int> {
    return try {
      requireUserId()
      val studentMap = students.associateBy { it.id }
      val targets =
        results.filter { res ->
          res.examType == examType &&
            !res.published &&
            studentMap[res.studentId]?.let { st ->
              schoolClassFilter.isNullOrBlank() || schoolClassFilter == "all" || st.schoolClass == schoolClassFilter
            } == true
        }
      var count = 0
      targets.forEach { res ->
        val student = studentMap[res.studentId] ?: return@forEach
        val outcome = setExamResultPublished(student = student, result = res, published = true)
        if (outcome.isSuccess) count++
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun syncAllPublishedResultsToPortal(
    students: List<Student>,
    results: List<ExamResult>,
  ) {
    val studentMap = students.associateBy { it.id }
    results
      .filter { it.published }
      .forEach { res ->
        val st = studentMap[res.studentId] ?: return@forEach
        val marks =
          res.resolvedSubjectMarks().mapValues { (_, mark) ->
            mapOf(
              "cq" to mark.cq,
              "mcq" to mark.mcq,
              "practical" to mark.practical,
              "total" to mark.resolvedMarkTotal(),
            )
          }
        if (marks.isNotEmpty()) {
          runCatching {
            syncPublishedResultToPortal(
              student = st,
              examType = res.examType,
              subjectMarks = marks,
              subjectCount = marks.size.toLong(),
              total = marks.values.sumOf { it["total"] ?: 0L },
              resultDate = res.resultDate.ifBlank { SchoolFormatters.todayIsoDate() },
            )
          }
        }
      }
  }

  private suspend fun syncPublishedResultToPortal(
    student: Student,
    examType: String,
    subjectMarks: Map<String, Map<String, Long>>,
    subjectCount: Long,
    total: Long,
    resultDate: String,
  ) {
    val examKey = SchoolFormatters.examToDocKey(examType)
    val portalRef = db.collection(StudentsRepository.COLLECTION_PARENT_PORTALS).document(student.id)
    val resultEntry =
      mapOf(
        "examType" to examType,
        "subjectCount" to subjectCount,
        "total" to total,
        "resultDate" to resultDate,
        "subjectMarks" to subjectMarks,
      )
    val existingPortal = runCatching { portalRef.get().await() }.getOrNull()
    if (existingPortal != null && existingPortal.exists()) {
      portalRef
        .update(
          mapOf(
            "publishedResults.$examKey" to resultEntry,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } else {
      portalRef
        .set(
          mapOf(
            "studentId" to student.id,
            "schoolClass" to student.schoolClass,
            "roll" to student.roll.trim().take(20),
            "name" to student.name.trim().take(120),
            "guardian" to student.guardian.trim().take(120),
            "father" to student.father.trim().take(120),
            "maskedPhone" to "",
            "publishedResults" to mapOf(examKey to resultEntry),
            "photoBase64" to student.photoBase64.trim().take(60_000),
            "photoUrl" to if (student.photoUrl.trim().startsWith("https://")) student.photoUrl.trim().take(500) else "",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    }
  }

  private suspend fun removePublishedResultFromPortal(studentId: String, examType: String) {
    val examKey = SchoolFormatters.examToDocKey(examType)
    val portalRef = db.collection(StudentsRepository.COLLECTION_PARENT_PORTALS).document(studentId)
    val existingPortal = runCatching { portalRef.get().await() }.getOrNull() ?: return
    if (existingPortal.exists()) {
      runCatching {
        portalRef
          .update(
            mapOf(
              "publishedResults.$examKey" to FieldValue.delete(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    }
  }

  /**
   * Parent/Student lookup combining SHA-256 portal_index, sanitized parent_portals query fallback,
   * and class attendance records (zero guardian phone PII exposed).
   */
  suspend fun lookupChildForGuardian(
    query: String,
    selectedClassFilter: String?,
    checkDate: String,
  ): Result<List<GuardianLookupResult>> = coroutineScope {
    try {
      requireUserId()
      val cleanQuery = query.trim()
      if (cleanQuery.isEmpty()) return@coroutineScope Result.success(emptyList())

      val targetClasses =
        if (selectedClassFilter != null && selectedClassFilter in SCHOOL_CLASSES) {
          listOf(selectedClassFilter)
        } else {
          SCHOOL_CLASSES
        }

      val hashes = linkedSetOf<String>()
      hashes.addAll(SchoolFormatters.phoneLookupCandidates(cleanQuery))
      targetClasses.forEach { cls ->
        hashes.addAll(SchoolFormatters.classRollLookupCandidates(cls, cleanQuery))
        hashes.addAll(SchoolFormatters.nameTokenLookupCandidates(cls, cleanQuery))
      }

      val studentIds = linkedSetOf<String>()
      val indexSnapshots =
        hashes.take(36).map { h ->
          async {
            runCatching {
              db.collection(StudentsRepository.COLLECTION_PORTAL_INDEX).document(h).get().await()
            }.getOrNull()
          }
        }.awaitAll()

      indexSnapshots.forEach { snap ->
        if (snap != null && snap.exists()) {
          val indexObj = snap.toObject(PortalLookupIndex::class.java)
          indexObj?.studentIds?.forEach { sid -> if (sid.isNotBlank()) studentIds.add(sid) }
        }
      }

      val indexedPortals =
        studentIds.take(15).map { sid ->
          async {
            runCatching {
              db.collection(StudentsRepository.COLLECTION_PARENT_PORTALS).document(sid).get().await()
                .toObject(ParentPortalProjection::class.java)
            }.getOrNull()
          }
        }.awaitAll().filterNotNull()

      // Fallback flexible query on sanitized parent_portals (zero phone PII) so partial names/rolls never fail.
      val portalById = linkedMapOf<String, ParentPortalProjection>()
      indexedPortals.forEach { p ->
        val key = p.studentId.ifBlank { p.id }
        if (key.isNotBlank()) portalById[key] = p.copy(studentId = key)
      }

      val normalizedRollQuery = SchoolFormatters.normalizeRoll(cleanQuery)
      val normalizedTextQuery = normalizeQueryText(cleanQuery)
      val queryTokens = normalizedTextQuery.split(' ').filter { it.length >= 2 }

      if (portalById.isEmpty() || normalizedTextQuery.length >= 2) {
        val candidateDocs =
          runCatching {
            val baseCol = db.collection(StudentsRepository.COLLECTION_PARENT_PORTALS)
            val snap =
              if (selectedClassFilter != null && selectedClassFilter in SCHOOL_CLASSES) {
                baseCol.whereEqualTo("schoolClass", selectedClassFilter).get().await()
              } else {
                baseCol.limit(500).get().await()
              }
            snap.documents.mapNotNull { doc ->
              doc.toObject(ParentPortalProjection::class.java)?.let { p ->
                val sid = p.studentId.ifBlank { doc.id }
                p.copy(studentId = sid)
              }
            }
          }.getOrDefault(emptyList())

        candidateDocs
          .filter { p ->
            (selectedClassFilter == null || selectedClassFilter !in SCHOOL_CLASSES || p.schoolClass == selectedClassFilter) &&
              portalMatchesQuery(p, cleanQuery, normalizedRollQuery, normalizedTextQuery, queryTokens)
          }
          .forEach { p ->
            if (p.studentId.isNotBlank() && p.studentId !in portalById) {
              portalById[p.studentId] = p
            }
          }
      }

      val portals = portalById.values.toList()
      if (portals.isEmpty()) return@coroutineScope Result.success(emptyList())

      // Fetch full attendance history for matched classes + recent explicit date docs for quick sync
      val classesNeeded = portals.map { it.schoolClass }.distinct()
      val datesToFetch = buildRecentDatesIncluding(checkDate, daysBack = 21)

      val queryAttendanceDeferred =
        classesNeeded.map { cls ->
          async {
            runCatching {
              db.collection("attendance")
                .whereEqualTo("schoolClass", cls)
                .get()
                .await()
                .documents
                .mapNotNull { doc ->
                  doc.toObject(
                    AttendanceRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
                }
            }.getOrDefault(emptyList())
          }
        }

      val directAttendanceDeferred =
        classesNeeded.flatMap { cls ->
          datesToFetch.map { dt ->
            async {
              val docId = SchoolFormatters.attendanceDocId(cls, dt)
              runCatching {
                db.collection("attendance").document(docId).get().await()
                  .toObject(
                    AttendanceRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
              }.getOrNull()
            }
          }
        }

      val attendanceById = linkedMapOf<String, AttendanceRecord>()
      queryAttendanceDeferred.awaitAll().flatten().forEach { rec ->
        val key = rec.id.ifBlank { SchoolFormatters.attendanceDocId(rec.schoolClass, rec.date) }
        attendanceById[key] = rec
      }
      directAttendanceDeferred.awaitAll().filterNotNull().forEach { rec ->
        val key = rec.id.ifBlank { SchoolFormatters.attendanceDocId(rec.schoolClass, rec.date) }
        attendanceById.putIfAbsent(key, rec)
      }
      val attendanceDocs = attendanceById.values.toList()

      val mapped =
        portals
          .sortedWith(
            compareBy(
              { SCHOOL_CLASSES.indexOf(it.schoolClass) },
              { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
              { it.roll },
            )
          )
          .take(15)
          .map { portal ->
            val st =
              Student(
                id = portal.studentId,
                schoolClass = portal.schoolClass,
                roll = portal.roll,
                name = portal.name,
                guardian = portal.guardian,
                father = portal.father,
                phone = "",
                photoBase64 = portal.photoBase64,
                photoUrl = portal.photoUrl,
              )
            val resList =
              portal.publishedResults.values.map { p ->
                ExamResult(
                  id = SchoolFormatters.resultDocId(portal.studentId, p.examType),
                  studentId = portal.studentId,
                  examType = p.examType,
                  subjectMarks = p.subjectMarks,
                  subjectCount = p.subjectCount,
                  total = p.total,
                  published = true,
                  resultDate = p.resultDate,
                )
              }
            GuardianLookupResult(
              student = st,
              attendanceRecords = attendanceDocs.filter { it.schoolClass == portal.schoolClass },
              results = resList,
            )
          }
      Result.success(mapped)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun normalizeQueryText(raw: String): String =
    raw
      .trim()
      .lowercase()
      .replace("মোঃ", "")
      .replace("মো.", "")
      .replace("md.", "")
      .replace("md ", "")
      .replace("মোছাঃ", "")
      .replace("মোছা.", "")
      .replace(Regex("[.,:/()\\-]+"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()

  private fun portalMatchesQuery(
    portal: ParentPortalProjection,
    rawQuery: String,
    normalizedRollQuery: String,
    normalizedTextQuery: String,
    queryTokens: List<String>,
  ): Boolean {
    if (normalizedRollQuery.isNotEmpty() &&
      (SchoolFormatters.normalizeRoll(portal.roll) == normalizedRollQuery ||
        portal.roll.trim().equals(rawQuery.trim(), ignoreCase = true))
    ) {
      return true
    }
    if (normalizedTextQuery.length < 2) return false
    val combined =
      normalizeQueryText("${portal.name} ${portal.father} ${portal.guardian}")
    if (combined.contains(normalizedTextQuery)) return true
    return queryTokens.isNotEmpty() && queryTokens.all { token -> combined.contains(token) }
  }

  private fun buildRecentDatesIncluding(selectedDate: String, daysBack: Int): List<String> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val set = linkedSetOf<String>()
    if (selectedDate.length == 10) set.add(selectedDate)
    val cal = Calendar.getInstance()
    for (i in 0..daysBack) {
      set.add(sdf.format(cal.time))
      cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return set.toList()
  }

  suspend fun saveClassRoutineSlot(
    slotId: String?,
    schoolClass: String,
    dayOfWeek: String,
    periodNumber: Long,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
  ): Result<Unit> {
    var docPath = "class_routines"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(dayOfWeek in DAYS_OF_WEEK) { "সঠিক বার নির্বাচন করুন।" }
      require(periodNumber in 1L..12L) { "পিরিয়ড নম্বর ১ থেকে ১২ এর মধ্যে হতে হবে।" }
      val cleanTime = timeRange.trim().take(40)
      val cleanSubject = subject.trim().take(80)
      val cleanTeacherEmail = teacherEmail.trim().lowercase().take(160)
      require(cleanTime.isNotEmpty()) { "সময় উল্লেখ করুন (যেমন: ১০:০০ - ১০:৪৫)।" }
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }

      val colRef = db.collection("class_routines")
      val docRef = if (slotId.isNullOrBlank()) colRef.document() else colRef.document(slotId)
      docPath = docRef.path
      if (slotId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to schoolClass,
              "dayOfWeek" to dayOfWeek,
              "periodNumber" to periodNumber,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to teacherName.trim().take(80),
              "teacherEmail" to cleanTeacherEmail,
              "room" to room.trim().take(40),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "schoolClass" to schoolClass,
              "dayOfWeek" to dayOfWeek,
              "periodNumber" to periodNumber,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to teacherName.trim().take(80),
              "teacherEmail" to cleanTeacherEmail,
              "room" to room.trim().take(40),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteClassRoutineSlot(slotId: String): Result<Unit> {
    var docPath = "class_routines/$slotId"
    return try {
      requireUserId()
      require(slotId.isNotBlank())
      val docRef = db.collection("class_routines").document(slotId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveSscCoachingSlot(
    slotId: String?,
    dayOfWeek: String,
    batchName: String,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    topicNote: String,
  ): Result<Unit> {
    var docPath = "ssc_coaching_routines"
    return try {
      val uid = requireUserId()
      require(dayOfWeek in DAYS_OF_WEEK) { "সঠিক বার নির্বাচন করুন।" }
      require(batchName in SSC_COACHING_BATCHES) { "সঠিক ব্যাচ নির্বাচন করুন।" }
      val cleanTime = timeRange.trim().take(40)
      val cleanSubject = subject.trim().take(80)
      val cleanTeacherEmail = teacherEmail.trim().lowercase().take(160)
      require(cleanTime.isNotEmpty()) { "সময় উল্লেখ করুন (যেমন: ০৮:৩০ - ০৯:১৫)।" }
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }

      val colRef = db.collection("ssc_coaching_routines")
      val docRef = if (slotId.isNullOrBlank()) colRef.document() else colRef.document(slotId)
      docPath = docRef.path
      if (slotId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "dayOfWeek" to dayOfWeek,
              "batchName" to batchName,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to teacherName.trim().take(80),
              "teacherEmail" to cleanTeacherEmail,
              "room" to room.trim().take(40),
              "topicNote" to topicNote.trim().take(200),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "dayOfWeek" to dayOfWeek,
              "batchName" to batchName,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to teacherName.trim().take(80),
              "teacherEmail" to cleanTeacherEmail,
              "room" to room.trim().take(40),
              "topicNote" to topicNote.trim().take(200),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSscCoachingSlot(slotId: String): Result<Unit> {
    var docPath = "ssc_coaching_routines/$slotId"
    return try {
      requireUserId()
      require(slotId.isNotBlank())
      val docRef = db.collection("ssc_coaching_routines").document(slotId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveSscCoachingLog(
    slot: SscCoachingSlot,
    coachingDate: String,
    status: String,
    note: String,
    recordedByName: String,
  ): Result<Unit> {
    val cleanDate = coachingDate.trim().ifBlank { SchoolFormatters.todayIsoDate() }.take(10)
    val cleanSlotId = slot.id.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "slot" }.take(50)
    val docId = "${cleanSlotId}_${cleanDate.replace("-", "")}".take(120)
    var docPath = "ssc_coaching_logs/$docId"
    return try {
      val uid = requireUserId()
      val cleanDay = if (slot.dayOfWeek in DAYS_OF_WEEK) slot.dayOfWeek else SchoolFormatters.todayDayOfWeekBn()
      val cleanStatus = if (status in listOf("completed", "ongoing", "cancelled")) status else "completed"
      val cleanTeacher = slot.teacherName.trim().ifBlank { recordedByName }.ifBlank { "শিক্ষক" }.take(100)
      val cleanSubject = slot.subject.trim().ifBlank { "অতিরিক্ত ক্লাস" }.take(100)
      val cleanTime = slot.timeRange.trim().ifBlank { "১০.০০ - ১০.৪৫" }.take(40)
      val cleanRecorder = recordedByName.trim().ifBlank { "প্রধান শিক্ষক" }.take(100)
      val cleanNote = note.trim().take(250)
      val cleanTeacherEmail = slot.teacherEmail.trim().lowercase().take(160)

      val docRef = db.collection("ssc_coaching_logs").document(docId)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef
          .update(
            mapOf(
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanTeacherEmail,
              "status" to cleanStatus,
              "note" to cleanNote,
              "recordedByName" to cleanRecorder,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "slotId" to cleanSlotId,
              "coachingDate" to cleanDate,
              "dayOfWeek" to cleanDay,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanTeacherEmail,
              "status" to cleanStatus,
              "note" to cleanNote,
              "recordedByName" to cleanRecorder,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSscCoachingLog(logId: String): Result<Unit> {
    var docPath = "ssc_coaching_logs/$logId"
    return try {
      requireUserId()
      require(logId.isNotBlank())
      val docRef = db.collection("ssc_coaching_logs").document(logId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveExamRoutineEntry(
    entryId: String?,
    schoolClass: String,
    examType: String,
    examDate: String,
    timeRange: String,
    subject: String,
    room: String,
  ): Result<Unit> {
    var docPath = "exam_routines"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(examType in EXAM_TYPES) { "সঠিক পরীক্ষা নির্বাচন করুন।" }
      val cleanDate = examDate.trim().take(30)
      val cleanTime = timeRange.trim().take(40)
      val cleanSubject = subject.trim().take(80)
      require(cleanDate.isNotEmpty()) { "পরীক্ষার তারিখ নির্বাচন করুন।" }
      require(cleanTime.isNotEmpty()) { "পরীক্ষার সময় লিখুন।" }
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }

      val colRef = db.collection("exam_routines")
      val docRef = if (entryId.isNullOrBlank()) colRef.document() else colRef.document(entryId)
      docPath = docRef.path
      if (entryId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to schoolClass,
              "examType" to examType,
              "examDate" to cleanDate,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "room" to room.trim().take(40),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "schoolClass" to schoolClass,
              "examType" to examType,
              "examDate" to cleanDate,
              "timeRange" to cleanTime,
              "subject" to cleanSubject,
              "room" to room.trim().take(40),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteExamRoutineEntry(entryId: String): Result<Unit> {
    var docPath = "exam_routines/$entryId"
    return try {
      requireUserId()
      require(entryId.isNotBlank())
      val docRef = db.collection("exam_routines").document(entryId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveExamSyllabusEntry(
    syllabusId: String?,
    schoolClass: String,
    examType: String,
    subject: String,
    topics: String,
    marksDistribution: String,
  ): Result<Unit> {
    var docPath = "exam_syllabi"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(examType in EXAM_TYPES) { "সঠিক পরীক্ষা নির্বাচন করুন।" }
      val cleanSubject = subject.trim().take(80)
      val cleanTopics = topics.trim().take(1000)
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
      require(cleanTopics.isNotEmpty()) { "সিলেবাসের অধ্যায়/বিষয়বস্তু লিখুন।" }

      val colRef = db.collection("exam_syllabi")
      val docRef = if (syllabusId.isNullOrBlank()) colRef.document() else colRef.document(syllabusId)
      docPath = docRef.path
      if (syllabusId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to schoolClass,
              "examType" to examType,
              "subject" to cleanSubject,
              "topics" to cleanTopics,
              "marksDistribution" to marksDistribution.trim().take(120),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "schoolClass" to schoolClass,
              "examType" to examType,
              "subject" to cleanSubject,
              "topics" to cleanTopics,
              "marksDistribution" to marksDistribution.trim().take(120),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteExamSyllabusEntry(syllabusId: String): Result<Unit> {
    var docPath = "exam_syllabi/$syllabusId"
    return try {
      requireUserId()
      require(syllabusId.isNotBlank())
      val docRef = db.collection("exam_syllabi").document(syllabusId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveNotice(
    noticeId: String?,
    title: String,
    body: String,
    category: String,
    noticeDate: String,
    publishedByName: String,
    pinned: Boolean,
  ): Result<Unit> {
    var docPath = "notices"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(160)
      val cleanBody = body.trim().take(2000)
      val cleanCategory = if (category in NOTICE_CATEGORIES) category else "সাধারণ"
      val cleanDate = noticeDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(20)
      val cleanPublisher = publishedByName.trim().ifEmpty { "প্রধান শিক্ষক" }.take(120)
      require(cleanTitle.isNotEmpty()) { "নোটিশের শিরোনাম লিখুন।" }
      require(cleanBody.isNotEmpty()) { "নোটিশের বিস্তারিত লিখুন।" }

      val colRef = db.collection("notices")
      val docRef = if (noticeId.isNullOrBlank()) colRef.document() else colRef.document(noticeId)
      docPath = docRef.path
      if (noticeId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "title" to cleanTitle,
              "body" to cleanBody,
              "category" to cleanCategory,
              "noticeDate" to cleanDate,
              "publishedByName" to cleanPublisher,
              "pinned" to pinned,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "title" to cleanTitle,
              "body" to cleanBody,
              "category" to cleanCategory,
              "noticeDate" to cleanDate,
              "publishedByName" to cleanPublisher,
              "pinned" to pinned,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteNotice(noticeId: String): Result<Unit> {
    var docPath = "notices/$noticeId"
    return try {
      requireUserId()
      require(noticeId.isNotBlank())
      val docRef = db.collection("notices").document(noticeId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveHeadTeacherProfile(
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    messageBn: String,
  ): Result<Unit> {
    val docPath = "school_config/head_teacher"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(120)
      require(cleanName.isNotEmpty()) { "প্রধান শিক্ষকের নাম লিখুন।" }
      db.collection("school_config")
        .document("head_teacher")
        .set(
          mapOf(
            "userId" to uid,
            "name" to cleanName,
            "designation" to designation.trim().ifEmpty { "প্রধান শিক্ষক" }.take(80),
            "subject" to subject.trim().take(120),
            "phone" to phone.trim().take(30),
            "email" to email.trim().lowercase().take(160),
            "photoBase64" to photoBase64.take(55_000),
            "messageBn" to messageBn.trim().take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun savePublicStaffProfile(
    staffId: String?,
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    displayOrder: Long,
    isHeadTeacher: Boolean,
  ): Result<Unit> {
    var docPath = "staff_profiles"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(120)
      val cleanDesignation = designation.trim().ifEmpty { "সহকারী শিক্ষক" }.take(80)
      require(cleanName.isNotEmpty()) { "শিক্ষক বা কর্মচারীর নাম লিখুন।" }

      val colRef = db.collection("staff_profiles")
      val docRef = if (staffId.isNullOrBlank()) colRef.document() else colRef.document(staffId)
      docPath = docRef.path
      if (staffId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "name" to cleanName,
              "designation" to cleanDesignation,
              "subject" to subject.trim().take(120),
              "phone" to phone.trim().take(30),
              "email" to email.trim().lowercase().take(160),
              "photoBase64" to photoBase64.take(55_000),
              "displayOrder" to displayOrder.coerceIn(0L, 500L),
              "isHeadTeacher" to isHeadTeacher,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "name" to cleanName,
              "designation" to cleanDesignation,
              "subject" to subject.trim().take(120),
              "phone" to phone.trim().take(30),
              "email" to email.trim().lowercase().take(160),
              "photoBase64" to photoBase64.take(55_000),
              "displayOrder" to displayOrder.coerceIn(0L, 500L),
              "isHeadTeacher" to isHeadTeacher,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePublicStaffProfile(staffId: String): Result<Unit> {
    var docPath = "staff_profiles/$staffId"
    return try {
      requireUserId()
      require(staffId.isNotBlank())
      val docRef = db.collection("staff_profiles").document(staffId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveLessonTopic(
    topicId: String?,
    schoolClass: String,
    lessonDate: String,
    periodNumber: Long,
    subject: String,
    lessonTitle: String,
    details: String,
    teacherName: String,
    teacherEmail: String,
  ): Result<Unit> {
    var docPath = "lesson_topics"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      val cleanDate = lessonDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(10)
      require(cleanDate.length == 10) { "সঠিক তারিখ লিখুন (YYYY-MM-DD)।" }
      val cleanSubject = subject.trim().take(80)
      val cleanTitle = lessonTitle.trim().take(200)
      val cleanTeacherName = teacherName.trim().ifEmpty { "শিক্ষক" }.take(120)
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
      require(cleanTitle.isNotEmpty()) { "আজকের পাঠের শিরোনাম লিখুন।" }

      val colRef = db.collection("lesson_topics")
      val docRef = if (topicId.isNullOrBlank()) colRef.document() else colRef.document(topicId)
      docPath = docRef.path
      if (topicId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to schoolClass,
              "lessonDate" to cleanDate,
              "periodNumber" to periodNumber.coerceIn(1L, 12L),
              "subject" to cleanSubject,
              "lessonTitle" to cleanTitle,
              "details" to details.trim().take(1500),
              "teacherName" to cleanTeacherName,
              "teacherEmail" to teacherEmail.trim().lowercase().take(160),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "schoolClass" to schoolClass,
              "lessonDate" to cleanDate,
              "periodNumber" to periodNumber.coerceIn(1L, 12L),
              "subject" to cleanSubject,
              "lessonTitle" to cleanTitle,
              "details" to details.trim().take(1500),
              "teacherName" to cleanTeacherName,
              "teacherEmail" to teacherEmail.trim().lowercase().take(160),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteLessonTopic(topicId: String): Result<Unit> {
    var docPath = "lesson_topics/$topicId"
    return try {
      requireUserId()
      require(topicId.isNotBlank())
      val docRef = db.collection("lesson_topics").document(topicId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveGalleryPhoto(
    photoId: String?,
    title: String,
    category: String,
    caption: String,
    photoDate: String,
    imageBase64: String,
    uploadedByName: String,
  ): Result<Unit> {
    var docPath = "photo_gallery"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(120)
      val cleanCategory = category.trim().ifEmpty { "বিদ্যালয় ক্যাম্পাস" }.take(40)
      val cleanCaption = caption.trim().take(400)
      val cleanDate = photoDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(20)
      val cleanImage = imageBase64.take(110_000)
      val cleanUploader = uploadedByName.trim().ifEmpty { "প্রধান শিক্ষক" }.take(120)
      require(cleanTitle.isNotEmpty()) { "ছবির শিরোনাম লিখুন।" }
      require(cleanImage.length >= 20) { "অনুগ্রহ করে গ্যালারী থেকে একটি ছবি নির্বাচন করুন।" }

      val colRef = db.collection("photo_gallery")
      val docRef = if (photoId.isNullOrBlank()) colRef.document() else colRef.document(photoId)
      docPath = docRef.path
      if (photoId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "title" to cleanTitle,
              "category" to cleanCategory,
              "caption" to cleanCaption,
              "photoDate" to cleanDate,
              "imageBase64" to cleanImage,
              "uploadedByName" to cleanUploader,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "title" to cleanTitle,
              "category" to cleanCategory,
              "caption" to cleanCaption,
              "photoDate" to cleanDate,
              "imageBase64" to cleanImage,
              "uploadedByName" to cleanUploader,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteGalleryPhoto(photoId: String): Result<Unit> {
    var docPath = "photo_gallery/$photoId"
    return try {
      requireUserId()
      require(photoId.isNotBlank())
      val docRef = db.collection("photo_gallery").document(photoId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveAppUpdateConfig(
    latestVersionCode: Long,
    latestVersionName: String,
    apkDownloadUrl: String,
    releaseNotesBn: String,
    forceSyncNonce: Long,
  ): Result<Unit> {
    val docPath = "school_config/app_update"
    return try {
      val uid = requireUserId()
      val cleanVersionName = latestVersionName.trim().take(40)
      val cleanUrl = apkDownloadUrl.trim().take(500)
      require(latestVersionCode in 1L..999_999L) { "সঠিক ভার্সন কোড লিখুন (১–৯৯৯৯৯৯)।" }
      require(cleanVersionName.isNotEmpty()) { "ভার্সনের নাম লিখুন (যেমন: 1.1)।" }
      if (cleanUrl.isNotEmpty()) {
        require(com.example.security.SchoolWebsiteSecurity.isSafePublicHttpsUrl(cleanUrl)) {
          "নিরাপত্তার জন্য শুধুমাত্র বৈধ সর্বজনীন https:// ডাউনলোড লিংক গ্রহণযোগ্য।"
        }
      }
      db.collection("school_config")
        .document("app_update")
        .set(
          mapOf(
            "userId" to uid,
            "latestVersionCode" to latestVersionCode,
            "latestVersionName" to cleanVersionName,
            "apkDownloadUrl" to cleanUrl,
            "releaseNotesBn" to releaseNotesBn.trim().take(1000),
            "forceSyncNonce" to forceSyncNonce.coerceAtLeast(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultPublicStaff(
    profiles: List<PublicStaffProfile>,
    overwriteDetails: Boolean = false,
  ): Result<Int> {
    val docPath = "staff_profiles"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("staff_profiles")
      val existingDocs = colRef.get().await().documents.associateBy { it.id }

      var count = 0
      profiles.chunked(350).forEach { chunk ->
        val batch = db.batch()
        var opsInBatch = 0
        chunk.forEach { profile ->
          val docId = profile.id.ifBlank { return@forEach }
          val docRef = colRef.document(docId)
          val existing = existingDocs[docId]
          if (existing == null || !existing.exists()) {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "name" to profile.name.trim().take(120),
                "designation" to profile.designation.trim().take(80),
                "subject" to profile.subject.trim().take(120),
                "phone" to profile.phone.trim().take(30),
                "email" to profile.email.trim().lowercase().take(160),
                "photoBase64" to profile.photoBase64.take(55_000),
                "displayOrder" to profile.displayOrder.coerceIn(0L, 500L),
                "isHeadTeacher" to profile.isHeadTeacher,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          } else if (overwriteDetails) {
            val keptPhoto = existing.getString("photoBase64").orEmpty().ifBlank { profile.photoBase64 }
            batch.update(
              docRef,
              mapOf(
                "name" to profile.name.trim().take(120),
                "designation" to profile.designation.trim().take(80),
                "subject" to profile.subject.trim().take(120),
                "phone" to (existing.getString("phone")?.takeIf { it.isNotBlank() } ?: profile.phone).trim().take(30),
                "email" to (existing.getString("email")?.takeIf { it.isNotBlank() } ?: profile.email).trim().lowercase().take(160),
                "photoBase64" to keptPhoto.take(55_000),
                "displayOrder" to profile.displayOrder.coerceIn(0L, 500L),
                "isHeadTeacher" to profile.isHeadTeacher,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          }
        }
        if (opsInBatch > 0) {
          batch.commit().await()
        }
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultClassRoutines(
    slots: List<ClassRoutineSlot>,
    overwriteExisting: Boolean = false,
    replacePrevious: Boolean = false,
  ): Result<Int> {
    val docPath = "class_routines"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("class_routines")
      val existingIds = colRef.get().await().documents.map { it.id }.toSet()
      val newIds = slots.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()

      if (replacePrevious) {
        val staleIds = existingIds - newIds
        staleIds.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { staleId ->
            batch.delete(colRef.document(staleId))
          }
          batch.commit().await()
        }
      }

      var count = 0
      slots.chunked(350).forEach { chunk ->
        val batch = db.batch()
        var opsInBatch = 0
        chunk.forEach { slot ->
          val docId = slot.id.ifBlank { return@forEach }
          val docRef = colRef.document(docId)
          if (docId !in existingIds) {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "schoolClass" to slot.schoolClass,
                "dayOfWeek" to slot.dayOfWeek,
                "periodNumber" to slot.periodNumber.coerceIn(1L, 12L),
                "timeRange" to slot.timeRange.trim().take(40),
                "subject" to slot.subject.trim().take(80),
                "teacherName" to slot.teacherName.trim().take(80),
                "teacherEmail" to slot.teacherEmail.trim().lowercase().take(160),
                "room" to slot.room.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          } else if (overwriteExisting) {
            batch.update(
              docRef,
              mapOf(
                "schoolClass" to slot.schoolClass,
                "dayOfWeek" to slot.dayOfWeek,
                "periodNumber" to slot.periodNumber.coerceIn(1L, 12L),
                "timeRange" to slot.timeRange.trim().take(40),
                "subject" to slot.subject.trim().take(80),
                "teacherName" to slot.teacherName.trim().take(80),
                "teacherEmail" to slot.teacherEmail.trim().lowercase().take(160),
                "room" to slot.room.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          }
        }
        if (opsInBatch > 0) {
          batch.commit().await()
        }
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultSscCoachingRoutines(
    slots: List<SscCoachingSlot>,
    overwriteExisting: Boolean = false,
    replacePrevious: Boolean = false,
  ): Result<Int> {
    val docPath = "ssc_coaching_routines"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("ssc_coaching_routines")
      val existingIds = colRef.get().await().documents.map { it.id }.toSet()
      val newIds = slots.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()

      if (replacePrevious) {
        val staleIds = existingIds - newIds
        staleIds.chunked(350).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { staleId ->
            batch.delete(colRef.document(staleId))
          }
          batch.commit().await()
        }
      }

      var count = 0
      slots.chunked(350).forEach { chunk ->
        val batch = db.batch()
        var opsInBatch = 0
        chunk.forEach { slot ->
          val docId = slot.id.ifBlank { return@forEach }
          val docRef = colRef.document(docId)
          if (docId !in existingIds) {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "dayOfWeek" to slot.dayOfWeek,
                "batchName" to slot.batchName,
                "timeRange" to slot.timeRange.trim().take(40),
                "subject" to slot.subject.trim().take(80),
                "teacherName" to slot.teacherName.trim().take(80),
                "teacherEmail" to slot.teacherEmail.trim().lowercase().take(160),
                "room" to slot.room.trim().take(40),
                "topicNote" to slot.topicNote.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          } else if (overwriteExisting) {
            batch.update(
              docRef,
              mapOf(
                "dayOfWeek" to slot.dayOfWeek,
                "batchName" to slot.batchName,
                "timeRange" to slot.timeRange.trim().take(40),
                "subject" to slot.subject.trim().take(80),
                "teacherName" to slot.teacherName.trim().take(80),
                "teacherEmail" to slot.teacherEmail.trim().lowercase().take(160),
                "room" to slot.room.trim().take(40),
                "topicNote" to slot.topicNote.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          }
        }
        if (opsInBatch > 0) {
          batch.commit().await()
        }
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultExamRoutines(
    entries: List<ExamRoutineEntry>,
    overwriteExisting: Boolean = false,
  ): Result<Int> {
    val docPath = "exam_routines"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("exam_routines")
      val existingIds = colRef.get().await().documents.map { it.id }.toSet()

      var count = 0
      entries.chunked(350).forEach { chunk ->
        val batch = db.batch()
        var opsInBatch = 0
        chunk.forEach { entry ->
          val docId = entry.id.ifBlank { return@forEach }
          val docRef = colRef.document(docId)
          if (docId !in existingIds) {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "schoolClass" to entry.schoolClass,
                "examType" to entry.examType,
                "examDate" to entry.examDate.trim().take(30),
                "timeRange" to entry.timeRange.trim().take(40),
                "subject" to entry.subject.trim().take(80),
                "room" to entry.room.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          } else if (overwriteExisting) {
            batch.update(
              docRef,
              mapOf(
                "schoolClass" to entry.schoolClass,
                "examType" to entry.examType,
                "examDate" to entry.examDate.trim().take(30),
                "timeRange" to entry.timeRange.trim().take(40),
                "subject" to entry.subject.trim().take(80),
                "room" to entry.room.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          }
        }
        if (opsInBatch > 0) {
          batch.commit().await()
        }
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultExamSyllabi(
    entries: List<ExamSyllabusEntry>,
    overwriteExisting: Boolean = false,
  ): Result<Int> {
    val docPath = "exam_syllabi"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("exam_syllabi")
      val existingIds = colRef.get().await().documents.map { it.id }.toSet()

      var count = 0
      entries.chunked(300).forEach { chunk ->
        val batch = db.batch()
        var opsInBatch = 0
        chunk.forEach { entry ->
          val docId = entry.id.ifBlank { return@forEach }
          val docRef = colRef.document(docId)
          if (docId !in existingIds) {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "schoolClass" to entry.schoolClass,
                "examType" to entry.examType,
                "subject" to entry.subject.trim().take(80),
                "topics" to entry.topics.trim().take(1000),
                "marksDistribution" to entry.marksDistribution.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          } else if (overwriteExisting) {
            batch.update(
              docRef,
              mapOf(
                "schoolClass" to entry.schoolClass,
                "examType" to entry.examType,
                "subject" to entry.subject.trim().take(80),
                "topics" to entry.topics.trim().take(1000),
                "marksDistribution" to entry.marksDistribution.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
            opsInBatch++
            count++
          }
        }
        if (opsInBatch > 0) {
          batch.commit().await()
        }
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun forceRefreshSchoolDataFromServer(includeAdminResources: Boolean = false): Result<AppUpdateConfig?> = coroutineScope {
    try {
      requireUserId()
      val updateDeferred = async {
        runCatching {
          val doc = db.collection("school_config").document("app_update").get(Source.SERVER).await()
          if (doc.exists()) {
            doc.toObject(AppUpdateConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else null
        }.getOrNull()
      }
      val headDeferred = async {
        runCatching { db.collection("school_config").document("head_teacher").get(Source.SERVER).await() }
      }
      val examInstructionsDeferred = async {
        runCatching { db.collection("school_config").document("exam_instructions").get(Source.SERVER).await() }
      }
      val routinesDeferred = async {
        runCatching { db.collection("class_routines").get(Source.SERVER).await() }
      }
      val examRoutinesDeferred = async {
        runCatching { db.collection("exam_routines").get(Source.SERVER).await() }
      }
      val syllabiDeferred = async {
        runCatching { db.collection("exam_syllabi").get(Source.SERVER).await() }
      }
      val staffDeferred = async {
        runCatching { db.collection("staff_profiles").get(Source.SERVER).await() }
      }
      val noticesDeferred = async {
        runCatching { db.collection("notices").get(Source.SERVER).await() }
      }
      val galleryDeferred = async {
        runCatching { db.collection("photo_gallery").get(Source.SERVER).await() }
      }
      val paymentConfigDeferred = async {
        runCatching { db.collection("school_config").document("payment_accounts").get(Source.SERVER).await() }
      }
      val onlineClassesDeferred = async {
        runCatching { db.collection("online_classes").get(Source.SERVER).await() }
      }
      val recordedClassesDeferred = async {
        runCatching { db.collection("recorded_classes").get(Source.SERVER).await() }
      }
      val chapterNotesDeferred = async {
        runCatching { db.collection("chapter_notes").get(Source.SERVER).await() }
      }
      val cctvDeferred =
        if (includeAdminResources) {
          async { runCatching { db.collection("cctv_rooms").get(Source.SERVER).await() } }
        } else null
      val sscCoachingDeferred = async {
        runCatching { db.collection("ssc_coaching_routines").get(Source.SERVER).await() }
      }
      awaitAll(
        *listOfNotNull(
          headDeferred,
          examInstructionsDeferred,
          routinesDeferred,
          examRoutinesDeferred,
          syllabiDeferred,
          staffDeferred,
          noticesDeferred,
          galleryDeferred,
          paymentConfigDeferred,
          onlineClassesDeferred,
          recordedClassesDeferred,
          chapterNotesDeferred,
          cctvDeferred,
          sscCoachingDeferred,
        ).toTypedArray()
      )
      Result.success(updateDeferred.await())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveExamInstructionsConfig(
    routineInstructions: String,
    admitInstructions: String,
  ): Result<Unit> {
    val docPath = "school_config/exam_instructions"
    return try {
      val uid = requireUserId()
      db.collection("school_config")
        .document("exam_instructions")
        .set(
          mapOf(
            "userId" to uid,
            "routineInstructions" to routineInstructions.trim().take(6000),
            "admitInstructions" to admitInstructions.trim().take(6000),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveChapterNote(
    noteId: String?,
    schoolClass: String,
    subject: String,
    noteDate: String,
    chapterTitle: String,
    noteContent: String,
    attachmentName: String,
    attachmentMime: String,
    attachmentBase64: String,
    teacherName: String,
    teacherEmail: String,
  ): Result<Unit> {
    var docPath = "chapter_notes"
    return try {
      val uid = requireUserId()
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      val cleanDate = noteDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(10)
      require(cleanDate.length == 10) { "সঠিক তারিখ দিন (YYYY-MM-DD)।" }
      val cleanSubject = subject.trim().take(80)
      val cleanTitle = chapterTitle.trim().take(200)
      val cleanContent = noteContent.trim().take(8000)
      val cleanAttName = attachmentName.trim().take(160)
      val cleanAttMime = attachmentMime.trim().take(80)
      val cleanAttBase64 = attachmentBase64.trim()
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
      require(cleanTitle.isNotEmpty()) { "অধ্যায়ের শিরোনাম লিখুন।" }
      require(cleanContent.isNotEmpty() || cleanAttBase64.isNotEmpty()) {
        "নোটের বিবরণ লিখুন অথবা একটি PDF/ফাইল সংযুক্ত করুন।"
      }
      require(cleanAttBase64.length <= 550_000) {
        "সংযুক্ত ফাইলটি অত্যন্ত বড় (সর্বোচ্চ ~৪০০ KB)। অনুগ্রহ করে ছোট ফাইল বা সংকুচিত ছবি দিন।"
      }
      val cleanTeacher = teacherName.trim().ifEmpty { "শিক্ষক" }.take(120)
      val cleanEmail = teacherEmail.trim().lowercase().take(160)

      val colRef = db.collection("chapter_notes")
      val docRef = if (noteId.isNullOrBlank()) colRef.document() else colRef.document(noteId)
      docPath = docRef.path
      if (noteId.isNullOrBlank()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "schoolClass" to schoolClass,
            "subject" to cleanSubject,
            "noteDate" to cleanDate,
            "chapterTitle" to cleanTitle,
            "noteContent" to cleanContent,
            "attachmentName" to cleanAttName,
            "attachmentMime" to cleanAttMime,
            "attachmentBase64" to cleanAttBase64,
            "teacherName" to cleanTeacher,
            "teacherEmail" to cleanEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "schoolClass" to schoolClass,
            "subject" to cleanSubject,
            "noteDate" to cleanDate,
            "chapterTitle" to cleanTitle,
            "noteContent" to cleanContent,
            "attachmentName" to cleanAttName,
            "attachmentMime" to cleanAttMime,
            "attachmentBase64" to cleanAttBase64,
            "teacherName" to cleanTeacher,
            "teacherEmail" to cleanEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteChapterNote(noteId: String): Result<Unit> {
    val docPath = "chapter_notes/$noteId"
    return try {
      requireUserId()
      require(noteId.isNotBlank())
      db.collection("chapter_notes").document(noteId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun savePaymentAccountsConfig(config: PaymentAccountsConfig): Result<Unit> {
    val docPath = "school_config/payment_accounts"
    return try {
      val uid = requireUserId()
      db.collection("school_config")
        .document("payment_accounts")
        .set(
          mapOf(
            "userId" to uid,
            "bkashNumber" to DeviceSecurityHelper.sanitizePlainText(config.bkashNumber, 30),
            "bkashType" to DeviceSecurityHelper.sanitizePlainText(config.bkashType, 60),
            "nagadNumber" to DeviceSecurityHelper.sanitizePlainText(config.nagadNumber, 30),
            "nagadType" to DeviceSecurityHelper.sanitizePlainText(config.nagadType, 60),
            "rocketNumber" to DeviceSecurityHelper.sanitizePlainText(config.rocketNumber, 30),
            "rocketType" to DeviceSecurityHelper.sanitizePlainText(config.rocketType, 60),
            "krishiBankAccountName" to DeviceSecurityHelper.sanitizePlainText(config.krishiBankAccountName, 120),
            "krishiBankAccountNumber" to DeviceSecurityHelper.sanitizePlainText(config.krishiBankAccountNumber, 80),
            "krishiBankBranch" to DeviceSecurityHelper.sanitizePlainText(config.krishiBankBranch, 100),
            "krishiBankRouting" to DeviceSecurityHelper.sanitizePlainText(config.krishiBankRouting, 30),
            "examFeeDefault" to config.examFeeDefault.coerceIn(0L, 100_000L),
            "sessionFeeDefault" to config.sessionFeeDefault.coerceIn(0L, 100_000L),
            "admissionFeeDefault" to config.admissionFeeDefault.coerceIn(0L, 100_000L),
            "formFillupFeeDefault" to config.formFillupFeeDefault.coerceIn(0L, 100_000L),
            "registrationFeeDefault" to config.registrationFeeDefault.coerceIn(0L, 100_000L),
            "utilityFeeDefault" to config.utilityFeeDefault.coerceIn(0L, 100_000L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitFeePayment(
    payerEmail: String,
    studentName: String,
    schoolClass: String,
    roll: String,
    feeType: String,
    paymentMethod: String,
    amountBdt: Long,
    transactionId: String,
    payerAccountRaw: String,
    paymentDate: String,
    note: String,
  ): Result<FeePaymentRecord> {
    var docPath = "fee_payments"
    return try {
      val uid = requireUserId()
      val cleanName = DeviceSecurityHelper.sanitizePlainText(studentName, 120)
      val cleanRoll = DeviceSecurityHelper.sanitizePlainText(roll, 20)
      val cleanTrx = transactionId.trim().take(40)
      val cleanDate = paymentDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(10)
      val cleanNote = DeviceSecurityHelper.sanitizePlainText(note, 300)
      val maskedAccount = DeviceSecurityHelper.maskSensitiveNumber(payerAccountRaw)

      require(cleanName.isNotEmpty()) { "শিক্ষার্থীর নাম লিখুন।" }
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(cleanRoll.isNotEmpty()) { "শিক্ষার্থীর রোল নম্বর লিখুন।" }
      require(feeType in FEE_TYPES) { "সঠিক ফি-র ধরন নির্বাচন করুন।" }
      require(paymentMethod in PAYMENT_METHODS) { "সঠিক পেমেন্ট মাধ্যম নির্বাচন করুন।" }
      require(amountBdt in 1L..100_000L) { "সঠিক টাকার পরিমাণ লিখুন (১–১০০০০০ টাকা)।" }
      require(DeviceSecurityHelper.isValidTransactionId(cleanTrx)) {
        "সঠিক TrxID / ব্যাংক স্লিপ নম্বর দিন (কমপক্ষে ৫ অক্ষর, শুধু ইংরেজি অক্ষর ও সংখ্যা)।"
      }
      require(cleanDate.length == 10) { "তারিখ YYYY-MM-DD ফরম্যাটে দিন।" }

      val docRef = db.collection("fee_payments").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "payerEmail" to payerEmail.trim().lowercase().take(160),
            "studentName" to cleanName,
            "schoolClass" to schoolClass,
            "roll" to cleanRoll,
            "feeType" to feeType,
            "paymentMethod" to paymentMethod,
            "amountBdt" to amountBdt,
            "transactionId" to cleanTrx,
            "payerAccountMasked" to maskedAccount,
            "paymentDate" to cleanDate,
            "receiptNumber" to "",
            "note" to cleanNote,
            "status" to "pending",
            "verifiedByName" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      Result.success(
        FeePaymentRecord(
          id = docRef.id,
          userId = uid,
          payerEmail = payerEmail.trim().lowercase(),
          studentName = cleanName,
          schoolClass = schoolClass,
          roll = cleanRoll,
          feeType = feeType,
          paymentMethod = paymentMethod,
          amountBdt = amountBdt,
          transactionId = cleanTrx,
          payerAccountMasked = maskedAccount,
          paymentDate = cleanDate,
          receiptNumber = "",
          note = cleanNote,
          status = "pending",
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateFeePaymentStatus(
    payment: FeePaymentRecord,
    newStatus: String,
    verifiedByName: String,
    note: String,
  ): Result<Unit> {
    val docPath = "fee_payments/${payment.id}"
    return try {
      requireUserId()
      require(payment.id.isNotBlank())
      require(newStatus in listOf("verified", "rejected", "pending")) { "অবৈধ স্ট্যাটাস।" }
      val receiptNo =
        if (newStatus == "verified" && payment.receiptNumber.isBlank()) {
          val datePart = payment.paymentDate.replace("-", "").ifBlank { SchoolFormatters.todayIsoDate().replace("-", "") }
          val suffix = payment.id.take(4).uppercase(Locale.US)
          "UGHS-$datePart-$suffix"
        } else {
          payment.receiptNumber.take(40)
        }
      db.collection("fee_payments")
        .document(payment.id)
        .update(
          mapOf(
            "status" to newStatus,
            "receiptNumber" to receiptNo,
            "verifiedByName" to DeviceSecurityHelper.sanitizePlainText(verifiedByName, 120),
            "note" to DeviceSecurityHelper.sanitizePlainText(note, 300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteFeePayment(paymentId: String): Result<Unit> {
    val docPath = "fee_payments/$paymentId"
    return try {
      requireUserId()
      require(paymentId.isNotBlank())
      db.collection("fee_payments").document(paymentId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeOnlineClasses(): Flow<List<OnlineClassSession>> = flow {
    val uid = requireUserId()
    val path = "online_classes"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            OnlineClassSession::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveOnlineClass(
    sessionId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    teacherName: String,
    teacherEmail: String,
    meetingUrl: String,
    scheduledDate: String,
    timeRange: String,
    liveNow: Boolean,
  ): Result<Unit> {
    var docPath = "online_classes"
    return try {
      val uid = requireUserId()
      val cleanClass = schoolClass.trim()
      val cleanSubject = DeviceSecurityHelper.sanitizePlainText(subject, 80)
      val cleanTitle = DeviceSecurityHelper.sanitizePlainText(title, 160)
      val cleanTeacher = DeviceSecurityHelper.sanitizePlainText(teacherName, 120)
      val cleanEmail = teacherEmail.trim().lowercase().take(160)
      val cleanUrl = meetingUrl.trim().take(500)
      val cleanDate = scheduledDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(20)
      val cleanTime = DeviceSecurityHelper.sanitizePlainText(timeRange, 50).ifEmpty { "নির্ধারিত সময়" }

      require(cleanClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
      require(cleanTitle.isNotEmpty()) { "অনলাইন ক্লাসের শিরোনাম লিখুন।" }
      require(cleanTeacher.isNotEmpty()) { "শিক্ষকের নাম লিখুন।" }
      require(com.example.security.SchoolWebsiteSecurity.isSafePublicHttpsUrl(cleanUrl) && cleanUrl.length >= 10) {
        "অনলাইন ক্লাসের বৈধ নিরাপদ HTTPS ভিডিও মিটিং লিংক দিন (যেমন https://meet.google.com/...)।"
      }

      if (sessionId.isNullOrBlank()) {
        val docRef = db.collection("online_classes").document()
        docPath = docRef.path
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to cleanClass,
              "subject" to cleanSubject,
              "title" to cleanTitle,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanEmail,
              "meetingUrl" to cleanUrl,
              "scheduledDate" to cleanDate,
              "timeRange" to cleanTime,
              "liveNow" to liveNow,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        val docRef = db.collection("online_classes").document(sessionId)
        docPath = docRef.path
        docRef
          .update(
            mapOf(
              "schoolClass" to cleanClass,
              "subject" to cleanSubject,
              "title" to cleanTitle,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanEmail,
              "meetingUrl" to cleanUrl,
              "scheduledDate" to cleanDate,
              "timeRange" to cleanTime,
              "liveNow" to liveNow,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteOnlineClass(sessionId: String): Result<Unit> {
    val docPath = "online_classes/$sessionId"
    return try {
      requireUserId()
      require(sessionId.isNotBlank())
      db.collection("online_classes").document(sessionId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeRecordedClasses(): Flow<List<RecordedClassVideo>> = flow {
    val uid = requireUserId()
    val path = "recorded_classes"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            RecordedClassVideo::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveRecordedClass(
    videoId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    description: String,
    teacherName: String,
    teacherEmail: String,
    videoUrl: String,
    thumbnailBase64: String,
    videoBase64: String,
    localFileRef: String,
    durationLabel: String,
    recordedDate: String,
  ): Result<Unit> {
    var docPath = "recorded_classes"
    return try {
      val uid = requireUserId()
      val cleanClass = schoolClass.trim()
      val cleanSubject = DeviceSecurityHelper.sanitizePlainText(subject, 80)
      val cleanTitle = DeviceSecurityHelper.sanitizePlainText(title, 160)
      val cleanDesc = DeviceSecurityHelper.sanitizePlainText(description, 1000)
      val cleanTeacher = DeviceSecurityHelper.sanitizePlainText(teacherName, 120)
      val cleanEmail = teacherEmail.trim().lowercase().take(160)
      val cleanUrl = videoUrl.trim().take(600)
      val cleanThumb = thumbnailBase64.trim().take(80_000)
      val cleanVideoB64 = videoBase64.trim().take(650_000)
      val cleanLocalRef = localFileRef.trim().take(200)
      val cleanDuration = DeviceSecurityHelper.sanitizePlainText(durationLabel, 40)
      val cleanDate = recordedDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(20)

      require(cleanClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(cleanSubject.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
      require(cleanTitle.isNotEmpty()) { "রেকর্ড ক্লাসের শিরোনাম লিখুন।" }
      require(cleanTeacher.isNotEmpty()) { "শিক্ষকের নাম লিখুন।" }
      if (cleanUrl.isNotEmpty()) {
        require(com.example.security.SchoolWebsiteSecurity.isSafePublicHttpsUrl(cleanUrl)) {
          "ভিডিও লিংক অবশ্যই বৈধ নিরাপদ https:// ঠিকানা হতে হবে।"
        }
      }
      require(cleanUrl.isNotEmpty() || cleanVideoB64.isNotEmpty() || cleanLocalRef.isNotEmpty()) {
        "ফোন থেকে ক্লাস ভিডিও আপলোড করুন অথবা একটি বৈধ HTTPS ভিডিও লিংক দিন।"
      }

      if (videoId.isNullOrBlank()) {
        val docRef = db.collection("recorded_classes").document()
        docPath = docRef.path
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "schoolClass" to cleanClass,
              "subject" to cleanSubject,
              "title" to cleanTitle,
              "description" to cleanDesc,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanEmail,
              "videoUrl" to cleanUrl,
              "thumbnailBase64" to cleanThumb,
              "videoBase64" to cleanVideoB64,
              "localFileRef" to cleanLocalRef,
              "durationLabel" to cleanDuration,
              "recordedDate" to cleanDate,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        val docRef = db.collection("recorded_classes").document(videoId)
        docPath = docRef.path
        docRef
          .update(
            mapOf(
              "schoolClass" to cleanClass,
              "subject" to cleanSubject,
              "title" to cleanTitle,
              "description" to cleanDesc,
              "teacherName" to cleanTeacher,
              "teacherEmail" to cleanEmail,
              "videoUrl" to cleanUrl,
              "thumbnailBase64" to cleanThumb,
              "videoBase64" to cleanVideoB64,
              "localFileRef" to cleanLocalRef,
              "durationLabel" to cleanDuration,
              "recordedDate" to cleanDate,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteRecordedClass(videoId: String): Result<Unit> {
    val docPath = "recorded_classes/$videoId"
    return try {
      requireUserId()
      require(videoId.isNotBlank())
      db.collection("recorded_classes").document(videoId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeClassroomCameras(): Flow<List<ClassroomCameraFeed>> = flow {
    val uid = requireUserId()
    val path = "cctv_rooms"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ClassroomCameraFeed::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveClassroomCamera(
    roomId: String?,
    roomNumber: String,
    roomName: String,
    schoolClass: String,
    cameraLabel: String,
    streamUrl: String,
    isOnline: Boolean,
    statusNote: String,
  ): Result<Unit> {
    var docPath = "cctv_rooms"
    return try {
      val uid = requireUserId()
      val cleanRoomNo = DeviceSecurityHelper.sanitizePlainText(roomNumber, 30)
      val cleanRoomName = DeviceSecurityHelper.sanitizePlainText(roomName, 120)
      val cleanClass = schoolClass.trim()
      val cleanLabel = DeviceSecurityHelper.sanitizePlainText(cameraLabel, 120)
      val cleanUrl = streamUrl.trim().take(600)
      val cleanNote = DeviceSecurityHelper.sanitizePlainText(statusNote, 300)

      require(cleanRoomNo.isNotEmpty()) { "কক্ষ নম্বর লিখুন (যেমন কক্ষ ৬)।" }
      require(cleanRoomName.isNotEmpty()) { "কক্ষের নাম লিখুন।" }
      require(cleanClass == "all" || cleanClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(cleanLabel.isNotEmpty()) { "ক্যামেরার বিবরণ লিখুন।" }
      if (cleanUrl.isNotEmpty()) {
        require(com.example.security.SchoolWebsiteSecurity.isSafePublicHttpsUrl(cleanUrl)) {
          "ক্যামেরা ফিডের জন্য অবশ্যই নিরাপদ https:// স্ট্রিম লিংক দিন।"
        }
      }

      val colRef = db.collection("cctv_rooms")
      val docRef = if (roomId.isNullOrBlank()) colRef.document() else colRef.document(roomId)
      docPath = docRef.path
      if (roomId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "roomNumber" to cleanRoomNo,
              "roomName" to cleanRoomName,
              "schoolClass" to cleanClass,
              "cameraLabel" to cleanLabel,
              "streamUrl" to cleanUrl,
              "isOnline" to isOnline,
              "statusNote" to cleanNote,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "roomNumber" to cleanRoomNo,
              "roomName" to cleanRoomName,
              "schoolClass" to cleanClass,
              "cameraLabel" to cleanLabel,
              "streamUrl" to cleanUrl,
              "isOnline" to isOnline,
              "statusNote" to cleanNote,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteClassroomCamera(roomId: String): Result<Unit> {
    val docPath = "cctv_rooms/$roomId"
    return try {
      requireUserId()
      require(roomId.isNotBlank())
      db.collection("cctv_rooms").document(roomId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultClassroomCameras(
    cameras: List<ClassroomCameraFeed>,
    overwriteExisting: Boolean = false,
  ): Result<Int> {
    val docPath = "cctv_rooms"
    return try {
      val uid = requireUserId()
      val colRef = db.collection("cctv_rooms")
      val existingIds = colRef.get().await().documents.map { it.id }.toSet()

      var count = 0
      val batch = db.batch()
      var opsInBatch = 0
      cameras.forEach { cam ->
        val docId = cam.id.ifBlank { return@forEach }
        val docRef = colRef.document(docId)
        if (docId !in existingIds) {
          batch.set(
            docRef,
            mapOf(
              "userId" to uid,
              "roomNumber" to cam.roomNumber.take(30),
              "roomName" to cam.roomName.take(120),
              "schoolClass" to cam.schoolClass,
              "cameraLabel" to cam.cameraLabel.take(120),
              "streamUrl" to cam.streamUrl.take(600),
              "isOnline" to cam.isOnline,
              "statusNote" to cam.statusNote.take(300),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          opsInBatch++
          count++
        } else if (overwriteExisting) {
          batch.update(
            docRef,
            mapOf(
              "roomNumber" to cam.roomNumber.take(30),
              "roomName" to cam.roomName.take(120),
              "schoolClass" to cam.schoolClass,
              "cameraLabel" to cam.cameraLabel.take(120),
              "isOnline" to cam.isOnline,
              "statusNote" to cam.statusNote.take(300),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          opsInBatch++
          count++
        }
      }
      if (opsInBatch > 0) {
        batch.commit().await()
      }
      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeLetterheadDocuments(): Flow<List<LetterheadDocument>> = flow {
    val uid = requireUserId()
    val path = "letterhead_pads"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LetterheadDocument::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveLetterheadDocument(
    docId: String?,
    templateType: String,
    referenceNo: String,
    docDate: String,
    title: String,
    recipient: String,
    bodyText: String,
    tableEncoded: String,
    includeTable: Boolean,
    creatorName: String,
    creatorEmail: String,
  ): Result<String> {
    var docPath = "letterhead_pads"
    return try {
      val uid = requireUserId()
      val cleanTemplate =
        LetterheadTemplateType.fromRaw(templateType).raw
      val cleanRef = DeviceSecurityHelper.sanitizePlainText(referenceNo, 80)
      val cleanDate = docDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }.take(30)
      val cleanTitle = DeviceSecurityHelper.sanitizePlainText(title, 200)
      val cleanRecipient = DeviceSecurityHelper.sanitizePlainText(recipient, 300)
      val cleanBody = bodyText.trim().take(5000)
      val cleanTable = if (includeTable) tableEncoded.trim().take(8000) else ""
      val cleanCreator = DeviceSecurityHelper.sanitizePlainText(creatorName, 120)
      val cleanEmail = creatorEmail.trim().lowercase().take(160)

      require(cleanTitle.isNotEmpty()) { "প্যাডের শিরোনাম বা বিষয় লিখুন।" }
      require(cleanBody.isNotEmpty() || (includeTable && cleanTable.isNotEmpty())) {
        "প্যাডের মূল বক্তব্য অথবা ছকের তথ্য লিখুন।"
      }

      val colRef = db.collection("letterhead_pads")
      val docRef = if (docId.isNullOrBlank()) colRef.document() else colRef.document(docId)
      docPath = docRef.path
      if (docId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "templateType" to cleanTemplate,
              "referenceNo" to cleanRef,
              "docDate" to cleanDate,
              "title" to cleanTitle,
              "recipient" to cleanRecipient,
              "bodyText" to cleanBody,
              "tableEncoded" to cleanTable,
              "includeTable" to includeTable,
              "creatorName" to cleanCreator,
              "creatorEmail" to cleanEmail,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "templateType" to cleanTemplate,
              "referenceNo" to cleanRef,
              "docDate" to cleanDate,
              "title" to cleanTitle,
              "recipient" to cleanRecipient,
              "bodyText" to cleanBody,
              "tableEncoded" to cleanTable,
              "includeTable" to includeTable,
              "creatorName" to cleanCreator,
              "creatorEmail" to cleanEmail,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteLetterheadDocument(docId: String): Result<Unit> {
    val docPath = "letterhead_pads/$docId"
    return try {
      requireUserId()
      require(docId.isNotBlank())
      db.collection("letterhead_pads").document(docId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeLiveQuizSessions(): Flow<List<LiveQuizSession>> = flow {
    val uid = requireUserId()
    val path = "live_quiz_sessions"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LiveQuizSession::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveLiveQuizSession(
    sessionId: String?,
    roomCode: String,
    subjectLine: String,
    topic: String,
    durationMinutes: Long,
    boardNote: String,
    active: Boolean,
    questionsJson: String,
    teacherName: String,
    teacherEmail: String,
  ): Result<String> {
    var docPath = "live_quiz_sessions"
    return try {
      val uid = requireUserId()
      val cleanRoom = roomCode.trim().uppercase().ifBlank { "UDHS-2026" }.take(32)
      val cleanSubject = DeviceSecurityHelper.sanitizePlainText(subjectLine, 120).ifBlank { "৯ম শ্রেণি — গণিত ও বিজ্ঞান" }
      val cleanTopic = DeviceSecurityHelper.sanitizePlainText(topic, 240).ifBlank { "লাইভ ক্লাস মূল্যায়ন" }
      val cleanDuration = durationMinutes.coerceIn(1L, 180L)
      val cleanBoard = boardNote.trim().take(2000)
      val cleanQuestions = questionsJson.trim().take(155_000)
      val cleanTeacherName = DeviceSecurityHelper.sanitizePlainText(teacherName, 120)
      val cleanTeacherEmail = teacherEmail.trim().lowercase().take(160)

      val colRef = db.collection("live_quiz_sessions")
      val docRef = if (sessionId.isNullOrBlank()) colRef.document("primary_live_room") else colRef.document(sessionId)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "roomCode" to cleanRoom,
            "subjectLine" to cleanSubject,
            "topic" to cleanTopic,
            "durationMinutes" to cleanDuration,
            "boardNote" to cleanBoard,
            "active" to active,
            "questionsJson" to cleanQuestions,
            "teacherName" to cleanTeacherName,
            "teacherEmail" to cleanTeacherEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "roomCode" to cleanRoom,
            "subjectLine" to cleanSubject,
            "topic" to cleanTopic,
            "durationMinutes" to cleanDuration,
            "boardNote" to cleanBoard,
            "active" to active,
            "questionsJson" to cleanQuestions,
            "teacherName" to cleanTeacherName,
            "teacherEmail" to cleanTeacherEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeLiveQuizSubmissions(isStaff: Boolean): Flow<List<LiveQuizSubmission>> = flow {
    val uid = requireUserId()
    val path = "live_quiz_submissions"
    val query =
      if (isStaff) db.collection(path)
      else db.collection(path).whereEqualTo("userId", uid)
    emitAll(
      query.snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LiveQuizSubmission::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedWith(
            compareByDescending<LiveQuizSubmission> { it.percentage }
              .thenByDescending { it.score }
              .thenByDescending { it.createdAt?.seconds ?: 0L }
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun submitLiveQuizAttempt(
    sessionId: String,
    roomCode: String,
    studentName: String,
    roll: String,
    schoolClass: String,
    score: Long,
    total: Long,
    percentage: Long,
    grade: String,
    answersJson: String,
    submittedByEmail: String,
  ): Result<String> {
    var docPath = "live_quiz_submissions"
    return try {
      val uid = requireUserId()
      val cleanName = DeviceSecurityHelper.sanitizePlainText(studentName, 120)
      val cleanRoll = DeviceSecurityHelper.sanitizePlainText(roll, 40)
      val cleanClass = DeviceSecurityHelper.sanitizePlainText(schoolClass, 40)
      val cleanRoom = roomCode.trim().uppercase().ifBlank { "UDHS-2026" }.take(32)
      val cleanSessionId = sessionId.trim().ifBlank { "primary_live_room" }.take(80)
      val cleanGrade = grade.trim().take(10).ifBlank { "F" }
      val cleanAnswers = answersJson.trim().take(38_000)
      val cleanEmail = submittedByEmail.trim().lowercase().take(160)

      require(cleanName.isNotEmpty()) { "শিক্ষার্থীর নাম লিখুন।" }
      require(cleanRoll.isNotEmpty()) { "রোল নম্বর লিখুন।" }

      val docRef = db.collection("live_quiz_submissions").document()
      docPath = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "sessionId" to cleanSessionId,
          "roomCode" to cleanRoom,
          "studentName" to cleanName,
          "roll" to cleanRoll,
          "schoolClass" to cleanClass,
          "score" to score.coerceAtLeast(0L),
          "total" to total.coerceAtLeast(0L),
          "percentage" to percentage.coerceIn(0L, 100L),
          "grade" to cleanGrade,
          "answersJson" to cleanAnswers,
          "submittedByEmail" to cleanEmail,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun clearLiveQuizSubmissionsForSession(sessionId: String): Result<Int> {
    val colPath = "live_quiz_submissions"
    return try {
      requireUserId()
      val snap =
        if (sessionId.isBlank()) {
          db.collection(colPath).get().await()
        } else {
          db.collection(colPath).whereEqualTo("sessionId", sessionId).get().await()
        }
      var deleted = 0
      snap.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { doc ->
          batch.delete(doc.reference)
          deleted++
        }
        batch.commit().await()
      }
      Result.success(deleted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, colPath)
      Result.failure(e)
    }
  }

  fun observeSavedQuestionPapers(): Flow<List<SavedQuestionPaper>> = flow {
    val uid = requireUserId()
    val path = "question_papers"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            SavedQuestionPaper::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveQuestionPaper(
    paperId: String?,
    title: String,
    schoolClass: String,
    subject: String,
    examName: String,
    fullMarks: String,
    timeLabel: String,
    questionsJson: String,
    creatorName: String,
    creatorEmail: String,
  ): Result<String> {
    var docPath = "question_papers"
    return try {
      val uid = requireUserId()
      val cleanTitle = DeviceSecurityHelper.sanitizePlainText(title, 200)
      val cleanClass = DeviceSecurityHelper.sanitizePlainText(schoolClass, 60)
      val cleanSubject = DeviceSecurityHelper.sanitizePlainText(subject, 120)
      val cleanExamName = DeviceSecurityHelper.sanitizePlainText(examName, 160)
      val cleanMarks = DeviceSecurityHelper.sanitizePlainText(fullMarks, 30)
      val cleanTime = DeviceSecurityHelper.sanitizePlainText(timeLabel, 40)
      val cleanQuestions = questionsJson.trim().take(155_000)
      val cleanCreator = DeviceSecurityHelper.sanitizePlainText(creatorName, 120)
      val cleanEmail = creatorEmail.trim().lowercase().take(160)

      require(cleanTitle.isNotEmpty()) { "প্রশ্নপত্রের শিরোনাম লিখুন।" }
      require(cleanQuestions.isNotEmpty()) { "সংরক্ষণের আগে অন্তত একটি প্রশ্ন যুক্ত করুন।" }

      val colRef = db.collection("question_papers")
      val docRef = if (paperId.isNullOrBlank()) colRef.document() else colRef.document(paperId)
      docPath = docRef.path
      if (paperId.isNullOrBlank()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "title" to cleanTitle,
            "schoolClass" to cleanClass,
            "subject" to cleanSubject,
            "examName" to cleanExamName,
            "fullMarks" to cleanMarks,
            "timeLabel" to cleanTime,
            "questionsJson" to cleanQuestions,
            "creatorName" to cleanCreator,
            "creatorEmail" to cleanEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "title" to cleanTitle,
            "schoolClass" to cleanClass,
            "subject" to cleanSubject,
            "examName" to cleanExamName,
            "fullMarks" to cleanMarks,
            "timeLabel" to cleanTime,
            "questionsJson" to cleanQuestions,
            "creatorName" to cleanCreator,
            "creatorEmail" to cleanEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteQuestionPaper(paperId: String): Result<Unit> {
    val docPath = "question_papers/$paperId"
    return try {
      requireUserId()
      require(paperId.isNotBlank())
      db.collection("question_papers").document(paperId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveTeacherAssignment(
    teacherEmail: String,
    teacherName: String,
    schoolClass: String,
    subjectKey: String,
  ): Result<Unit> {
    val cleanEmail = teacherEmail.trim().lowercase().take(160)
    val docId = SchoolFormatters.teacherAssignmentDocId(cleanEmail, schoolClass, subjectKey)
    val docPath = "teacher_assignments/$docId"
    return try {
      val uid = requireUserId()
      require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "শিক্ষকের সঠিক Gmail লিখুন।" }
      require(schoolClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      val subjectDef = SCHOOL_SUBJECTS.firstOrNull { it.key == subjectKey }
        ?: throw IllegalArgumentException("অবৈধ বিষয় নির্বাচন করা হয়েছে।")
      val cleanName = DeviceSecurityHelper.sanitizePlainText(teacherName, 120)
      val docRef = db.collection("teacher_assignments").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "teacherEmail" to cleanEmail,
            "teacherName" to cleanName,
            "schoolClass" to schoolClass,
            "subjectKey" to subjectDef.key,
            "subjectName" to subjectDef.nameBn,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "teacherEmail" to cleanEmail,
            "teacherName" to cleanName,
            "schoolClass" to schoolClass,
            "subjectKey" to subjectDef.key,
            "subjectName" to subjectDef.nameBn,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteTeacherAssignment(assignmentId: String): Result<Unit> {
    val docPath = "teacher_assignments/$assignmentId"
    return try {
      requireUserId()
      require(assignmentId.isNotBlank())
      db.collection("teacher_assignments").document(assignmentId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveSubjectMarksSheet(
    schoolClass: String,
    examType: String,
    subjectKey: String,
    teacherEmail: String,
    teacherName: String,
    callerEmailLower: String,
    entries: List<SubjectStudentMarkEntry>,
    locked: Boolean,
    isAdmin: Boolean,
  ): Result<SubjectMarksSheet> {
    val cleanClass = schoolClass.trim()
    val cleanExam = examType.trim()
    val cleanSubjectKey = subjectKey.trim()
    val docId = SchoolFormatters.subjectMarksSheetDocId(cleanClass, cleanExam, cleanSubjectKey)
    val docPath = "subject_marks_sheets/$docId"
    return try {
      val uid = requireUserId()
      require(cleanClass in SCHOOL_CLASSES) { "সঠিক শ্রেণি নির্বাচন করুন।" }
      require(cleanExam in EXAM_TYPES) { "সঠিক পরীক্ষা নির্বাচন করুন।" }
      val subjectName = SchoolFormatters.subjectNameForKey(cleanSubjectKey)
      require(SCHOOL_SUBJECTS.any { it.key == cleanSubjectKey }) { "অবৈধ বিষয়: $cleanSubjectKey" }
      val cleanTeacherEmail = teacherEmail.trim().lowercase().take(160)
      val cleanCallerEmail = callerEmailLower.trim().lowercase().take(160)
      require(cleanTeacherEmail.contains("@") && cleanCallerEmail.contains("@")) {
        "শিক্ষকের যাচাইকৃত Gmail পাওয়া যায়নি।"
      }
      val maxTotal = SchoolFormatters.subjectMaxTotal(cleanClass, cleanSubjectKey)
      val cleanTeacherName = DeviceSecurityHelper.sanitizePlainText(teacherName, 120)
      val cleanDate = SchoolFormatters.todayIsoDate()

      val serializedEntries = linkedMapOf<String, Map<String, Any>>()
      val cleanEntriesMap = linkedMapOf<String, SubjectStudentMarkEntry>()
      entries.take(300).forEach { entry ->
        val sid = entry.studentId.trim()
        if (sid.isEmpty()) return@forEach
        require(entry.cq in 0L..maxTotal && entry.mcq in 0L..maxTotal && entry.practical in 0L..maxTotal) {
          "${entry.name}: প্রতিটি অংশের নম্বর ০ থেকে $maxTotal এর মধ্যে হতে হবে।"
        }
        val total = entry.cq + entry.mcq + entry.practical
        require(total in 0L..maxTotal) {
          "${entry.name} (রোল ${entry.roll}): মোট নম্বর ($total) পূর্ণমান $maxTotal এর বেশি হতে পারবে না।"
        }
        val grade = SchoolFormatters.gradeAndPointForSubject(total, maxTotal).first
        val cleanEntry =
          entry.copy(
            studentId = sid,
            roll = entry.roll.trim().take(20),
            name = DeviceSecurityHelper.sanitizePlainText(entry.name, 120),
            total = total,
            grade = grade,
          )
        cleanEntriesMap[sid] = cleanEntry
        serializedEntries[sid] =
          mapOf(
            "studentId" to cleanEntry.studentId,
            "roll" to cleanEntry.roll,
            "name" to cleanEntry.name,
            "cq" to cleanEntry.cq,
            "mcq" to cleanEntry.mcq,
            "practical" to cleanEntry.practical,
            "total" to cleanEntry.total,
            "grade" to cleanEntry.grade,
          )
      }

      val docRef = db.collection("subject_marks_sheets").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        val wasLocked = existing.getBoolean("locked") == true
        if (wasLocked && !isAdmin) {
          throw IllegalStateException("এই বিষয়ের নম্বরপত্রটি লক করা আছে। আনলক করতে প্রধান শিক্ষকের সহায়তা নিন।")
        }
        val updates = linkedMapOf<String, Any>(
          "entries" to serializedEntries,
          "entryCount" to serializedEntries.size.toLong(),
          "locked" to locked,
          "maxTotal" to maxTotal,
          "subjectName" to subjectName,
          "teacherName" to cleanTeacherName,
          "updatedByEmail" to cleanCallerEmail,
          "resultDate" to cleanDate,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (isAdmin) {
          updates["teacherEmail"] = cleanTeacherEmail
        }
        docRef.update(updates).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "schoolClass" to cleanClass,
            "examType" to cleanExam,
            "subjectKey" to cleanSubjectKey,
            "subjectName" to subjectName,
            "teacherEmail" to cleanTeacherEmail,
            "teacherName" to cleanTeacherName,
            "updatedByEmail" to cleanCallerEmail,
            "locked" to locked,
            "maxTotal" to maxTotal,
            "entryCount" to serializedEntries.size.toLong(),
            "resultDate" to cleanDate,
            "entries" to serializedEntries,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      Result.success(
        SubjectMarksSheet(
          id = docId,
          userId = uid,
          schoolClass = cleanClass,
          examType = cleanExam,
          subjectKey = cleanSubjectKey,
          subjectName = subjectName,
          teacherEmail = cleanTeacherEmail,
          teacherName = cleanTeacherName,
          updatedByEmail = cleanCallerEmail,
          locked = locked,
          maxTotal = maxTotal,
          entryCount = cleanEntriesMap.size.toLong(),
          resultDate = cleanDate,
          entries = cleanEntriesMap,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setSubjectMarksSheetLocked(
    sheetId: String,
    locked: Boolean,
    callerEmailLower: String,
  ): Result<Unit> {
    val docPath = "subject_marks_sheets/$sheetId"
    return try {
      requireUserId()
      require(sheetId.isNotBlank())
      db.collection("subject_marks_sheets")
        .document(sheetId)
        .update(
          mapOf(
            "locked" to locked,
            "updatedByEmail" to callerEmailLower.trim().lowercase().take(160),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSubjectMarksSheet(sheetId: String): Result<Unit> {
    val docPath = "subject_marks_sheets/$sheetId"
    return try {
      requireUserId()
      require(sheetId.isNotBlank())
      db.collection("subject_marks_sheets").document(sheetId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun mergeSubjectMarksSheetToExamResults(
    sheet: SubjectMarksSheet,
    students: List<Student>,
    existingResults: List<ExamResult>,
    publishToPortal: Boolean,
  ): Result<Int> {
    return try {
      requireUserId()
      val studentMap = students.filter { it.schoolClass == sheet.schoolClass }.associateBy { it.id }
      val existingByStudent =
        existingResults.filter { it.examType == sheet.examType }.associateBy { it.studentId }
      var mergedCount = 0
      sheet.entries.values.forEach { entry ->
        val student = studentMap[entry.studentId] ?: return@forEach
        val prevMarks = existingByStudent[student.id]?.resolvedSubjectMarks()?.toMutableMap() ?: linkedMapOf()
        prevMarks[sheet.subjectKey] =
          SubjectMark(
            cq = entry.cq,
            mcq = entry.mcq,
            practical = entry.practical,
            total = entry.total,
          )
        val res =
          saveExamResult(
            student = student,
            examType = sheet.examType,
            subjectMarks = prevMarks,
            resultDate = sheet.resultDate.ifBlank { SchoolFormatters.todayIsoDate() },
            published = publishToPortal,
          )
        if (res.isSuccess) mergedCount++
      }
      Result.success(mergedCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun batchSaveExamResults(
    entries: List<Pair<Student, Map<String, SubjectMark>>>,
    examType: String,
    resultDate: String,
    published: Boolean = true,
  ): Result<Int> {
    return try {
      requireUserId()
      var savedCount = 0
      var firstError: Throwable? = null
      entries.forEach { (student, marks) ->
        if (marks.isNotEmpty()) {
          val res =
            saveExamResult(
              student = student,
              examType = examType,
              subjectMarks = marks,
              resultDate = resultDate,
              published = published,
            )
          if (res.isSuccess) savedCount++
          else if (firstError == null) firstError = res.exceptionOrNull()
        }
      }
      if (savedCount == 0 && firstError != null) {
        Result.failure(firstError!!)
      } else {
        Result.success(savedCount)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
