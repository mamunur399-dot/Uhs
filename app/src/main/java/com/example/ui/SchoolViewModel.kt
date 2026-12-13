package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AdmissionApplication
import com.example.data.AiQuestionRepository
import com.example.data.AppUpdateConfig
import com.example.data.AttendanceRecord
import com.example.data.AttendanceSyncOutcome
import com.example.data.CachedClassRoutineSlot
import com.example.data.CachedExamSchedule
import com.example.data.ChapterNote
import com.example.data.ClassPromotionLog
import com.example.data.ClassPromotionSnapshot
import com.example.data.ClassRoutineSlot
import com.example.data.ClassroomCameraFeed
import com.example.data.ConsecutiveAbsenceAlert
import com.example.data.DailyLessonTopic
import com.example.data.DashboardNoticeCategory
import com.example.data.DashboardNoticeItem
import com.example.data.DashboardNotificationConfig
import com.example.data.ExamInstructionsConfig
import com.example.data.ExamResult
import com.example.data.ExamRoutineEntry
import com.example.data.ExamSyllabusEntry
import com.example.data.FeePaymentRecord
import com.example.data.GalleryPhoto
import com.example.data.GuardianLookupResult
import com.example.data.HeadTeacherProfile
import com.example.data.LetterheadDocument
import com.example.data.LiveQuizSession
import com.example.data.LiveQuizSubmission
import com.example.data.LiveRoutineSnapshot
import com.example.data.MeritRollCandidate
import com.example.data.NotificationSettings
import com.example.data.OnlineClassSession
import com.example.data.PRIMARY_HEAD_TEACHER_EMAIL
import com.example.data.PaymentAccountsConfig
import com.example.data.PinPreferencesRepository
import com.example.data.PinVerifyResult
import com.example.data.PublicStaffProfile
import com.example.data.RecordedClassVideo
import com.example.data.RosterSeedEntry
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SSC_CANDIDATE_2027_CLASS
import com.example.data.SavedQuestionPaper
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.data.SchoolNotice
import com.example.data.SchoolRepository
import com.example.data.SchoolSubjectDef
import com.example.data.SscCoachingLog
import com.example.data.SscCoachingSlot
import com.example.data.StaffMember
import com.example.data.StaffPinSettings
import com.example.data.Student
import com.example.data.StudentsRepository
import com.example.data.SubjectMark
import com.example.data.SubjectMarksSheet
import com.example.data.SubjectStudentMarkEntry
import com.example.data.TeacherAuthorizedSubject
import com.example.data.TeacherSubjectAssignment
import com.example.data.UserRole
import com.example.export.FileSaveHelper
import com.example.model.BuiltQuestion
import com.example.model.ExamDifficulty
import com.example.model.QuestionBuilderDefaults
import com.example.model.QuestionJsonCodec
import com.example.model.QuestionType
import com.example.notifications.ClassPeriodReminderWorker
import com.example.notifications.DuePeriodSummary
import com.example.notifications.ExamReminderWorker
import com.example.notifications.SchoolNotificationHelper
import com.example.security.SchoolOfficialInfo
import com.example.security.SchoolWebsiteSecurity
import com.example.util.AdmissionDocKeys
import com.example.util.MediaDocumentHelper
import com.example.util.PendingAdmissionAttachment
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

sealed interface GuardianSearchState {
  data object Idle : GuardianSearchState

  data object Loading : GuardianSearchState

  data class Results(val items: List<GuardianLookupResult>) : GuardianSearchState

  data class Error(val message: String) : GuardianSearchState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
  private val appContext: Context,
  private val repository: SchoolRepository,
  private val studentsRepository: StudentsRepository,
  private val pinPreferences: PinPreferencesRepository,
  private val currentUserId: String,
  private val currentUserEmail: String?,
  private val currentUserName: String?,
  private val isEmailVerified: Boolean,
  private val rosterEntries: List<RosterSeedEntry> = emptyList(),
) : ViewModel() {

  private val emailLower: String = currentUserEmail.orEmpty().trim().lowercase()

  private fun <T> Flow<List<T>>.asUiState(label: String): StateFlow<UiState<List<T>>> =
    map<List<T>, UiState<List<T>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "$label লোড করা যায়নি।"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val ownStaffMember: StateFlow<StaffMember?> =
    (if (isEmailVerified && emailLower.isNotBlank()) {
      repository.observeOwnStaffProfile(emailLower)
    } else {
      flowOf(null)
    })
      .catch { emit(null) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
      )

  val userRole: StateFlow<UserRole> =
    ownStaffMember
      .map { staff ->
        when {
          isEmailVerified && emailLower == PRIMARY_HEAD_TEACHER_EMAIL -> UserRole.ADMIN
          staff != null -> UserRole.fromRaw(staff.role)
          else -> UserRole.GUARDIAN
        }
      }
      .distinctUntilChanged()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue =
          if (isEmailVerified && emailLower == PRIMARY_HEAD_TEACHER_EMAIL) UserRole.ADMIN
          else UserRole.GUARDIAN,
      )

  val staffDirectoryState: StateFlow<UiState<List<StaffMember>>> =
    userRole
      .flatMapLatest { role ->
        if (role == UserRole.ADMIN) repository.observeStaffDirectory()
        else flowOf(emptyList())
      }
      .asUiState("শিক্ষক তালিকা")

  val studentsState: StateFlow<UiState<List<Student>>> =
    userRole
      .flatMapLatest { role ->
        when (role) {
          UserRole.ADMIN ->
            combine(
              studentsRepository.observeStudents(),
              studentsRepository.observeStudentContacts(isAdmin = true),
            ) { students, contacts ->
              val contactMap = contacts.associate { it.studentId to it.phone }
              val legacyStudentsWithPhone = students.filter { it.phone.isNotBlank() }
              if (legacyStudentsWithPhone.isNotEmpty() && !legacyPhoneMigrationTriggered) {
                legacyPhoneMigrationTriggered = true
                viewModelScope.launch {
                  studentsRepository.migrateLegacyPhonesToContacts(legacyStudentsWithPhone)
                }
              }
              students.map { st ->
                val resolvedPhone = contactMap[st.id]?.takeIf { it.isNotBlank() } ?: st.phone
                st.copy(phone = resolvedPhone)
              }
            }
          UserRole.TEACHER ->
            studentsRepository.observeStudents().map { list -> list.map { it.copy(phone = "") } }
          UserRole.GUARDIAN -> flowOf(emptyList())
        }
      }
      .asUiState("শিক্ষার্থী তালিকা")

  private val _attendancePendingDocIds = MutableStateFlow<Set<String>>(emptySet())
  val attendancePendingDocIds: StateFlow<Set<String>> = _attendancePendingDocIds.asStateFlow()

  private val _attendanceFromCache = MutableStateFlow(false)
  val attendanceFromCache: StateFlow<Boolean> = _attendanceFromCache.asStateFlow()

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) {
          repository.observeAttendanceWithSync().map { snap ->
            _attendancePendingDocIds.value = snap.pendingDocIds
            _attendanceFromCache.value = snap.isFromCache
            snap.records
          }
        } else {
          _attendancePendingDocIds.value = emptySet()
          _attendanceFromCache.value = false
          flowOf(emptyList())
        }
      }
      .asUiState("হাজিরার তথ্য")

  val applicationsState: StateFlow<UiState<List<AdmissionApplication>>> =
    userRole
      .flatMapLatest { role -> repository.observeApplications(isAdmin = role == UserRole.ADMIN) }
      .asUiState("ভর্তি আবেদন")

  val resultsState: StateFlow<UiState<List<ExamResult>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) repository.observeResults()
        else flowOf(emptyList())
      }
      .asUiState("পরীক্ষার ফলাফল")

  val teacherAssignmentsState: StateFlow<UiState<List<TeacherSubjectAssignment>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) {
          repository.observeTeacherAssignments(
            isAdmin = role == UserRole.ADMIN,
            teacherEmailLower = emailLower,
          )
        } else {
          flowOf(emptyList())
        }
      }
      .asUiState("শিক্ষকের বিষয় বরাদ্দ")

  val subjectMarksSheetsState: StateFlow<UiState<List<SubjectMarksSheet>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) {
          repository.observeSubjectMarksSheets(
            isAdmin = role == UserRole.ADMIN,
            teacherEmailLower = emailLower,
          )
        } else {
          flowOf(emptyList())
        }
      }
      .asUiState("বিষয়ভিত্তিক নম্বরপত্র")

  val noticesState: StateFlow<UiState<List<SchoolNotice>>> =
    repository.observeNotices().asUiState("নোটিশ বোর্ড")

  val classRoutinesState: StateFlow<UiState<List<ClassRoutineSlot>>> =
    repository.observeClassRoutines()
      .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS } }
      .asUiState("ক্লাস রুটিন")

  val sscCoachingRoutinesState: StateFlow<UiState<List<SscCoachingSlot>>> =
    repository.observeSscCoachingRoutines()
      .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS } }
      .asUiState("এসএসসি কোচিং রুটিন")

  val sscCoachingLogsState: StateFlow<UiState<List<SscCoachingLog>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) repository.observeSscCoachingLogs()
        else flowOf(emptyList())
      }
      .asUiState("অতিরিক্ত ক্লাস লগ")

  val examRoutinesState: StateFlow<UiState<List<ExamRoutineEntry>>> =
    repository.observeExamRoutines()
      .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_ANNUAL_2026_EXAM_ROUTINES } }
      .asUiState("পরীক্ষার রুটিন")

  val authorizedTeacherSubjects: StateFlow<List<TeacherAuthorizedSubject>> =
    combine(
      userRole,
      ownStaffMember,
      teacherAssignmentsState,
      classRoutinesState,
    ) { role, ownStaff, assignState, routineState ->
      when (role) {
        UserRole.GUARDIAN -> emptyList()
        UserRole.ADMIN ->
          SCHOOL_CLASSES.flatMap { cls ->
            SCHOOL_SUBJECTS.map { sub ->
              TeacherAuthorizedSubject(
                schoolClass = cls,
                subjectKey = sub.key,
                subjectName = sub.nameBn,
                sourceLabel = "প্রধান শিক্ষক (সকল)",
              )
            }
          }
        UserRole.TEACHER -> {
          val assignments = (assignState as? UiState.Success)?.data.orEmpty()
          val routines = (routineState as? UiState.Success)?.data.orEmpty()
          val out = linkedMapOf<String, TeacherAuthorizedSubject>()

          assignments
            .filter { it.teacherEmail.trim().equals(emailLower, ignoreCase = true) }
            .forEach { a ->
              val k = "${a.schoolClass}::${a.subjectKey}"
              out[k] =
                TeacherAuthorizedSubject(
                  schoolClass = a.schoolClass,
                  subjectKey = a.subjectKey,
                  subjectName = a.subjectName.ifBlank { SchoolFormatters.subjectNameForKey(a.subjectKey) },
                  sourceLabel = "বরাদ্দকৃত",
                )
            }

          val normalizedSelfName = normalizeTeacherMatchName(ownStaff?.name ?: currentUserName.orEmpty())
          routines
            .filter { slot ->
              !slot.subject.contains("সমাবেশ") &&
                (slot.teacherEmail.trim().equals(emailLower, ignoreCase = true) ||
                  (normalizedSelfName.length >= 3 &&
                    normalizeTeacherMatchName(slot.teacherName) == normalizedSelfName))
            }
            .forEach { slot ->
              matchSubjectDefsForRoutineLabel(slot.subject).forEach { sub ->
                val k = "${slot.schoolClass}::${sub.key}"
                out.putIfAbsent(
                  k,
                  TeacherAuthorizedSubject(
                    schoolClass = slot.schoolClass,
                    subjectKey = sub.key,
                    subjectName = sub.nameBn,
                    sourceLabel = "রুটিন",
                  ),
                )
              }
            }

          out.values.sortedWith(
            compareBy(
              { SCHOOL_CLASSES.indexOf(it.schoolClass) },
              { SCHOOL_SUBJECTS.indexOfFirst { s -> s.key == it.subjectKey } },
            )
          )
        }
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val examSyllabiState: StateFlow<UiState<List<ExamSyllabusEntry>>> =
    repository.observeExamSyllabi()
      .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_2026_2027_SYLLABI } }
      .asUiState("পরীক্ষার সিলেবাস")

  val classroomCamerasState: StateFlow<UiState<List<ClassroomCameraFeed>>> =
    userRole
      .flatMapLatest { role ->
        if (role == UserRole.ADMIN) {
          repository.observeClassroomCameras()
            .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_CLASSROOM_CAMERAS } }
        } else {
          flowOf(emptyList())
        }
      }
      .asUiState("কক্ষ সিসি ক্যামেরা")

  val letterheadDocsState: StateFlow<UiState<List<LetterheadDocument>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) repository.observeLetterheadDocuments()
        else flowOf(emptyList())
      }
      .asUiState("বিদ্যালয়ের প্যাড নথি")

  private val aiQuestionRepository = AiQuestionRepository()

  private val _aiQuestionGenState = MutableStateFlow<UiState<List<BuiltQuestion>>?>(null)
  val aiQuestionGenState: StateFlow<UiState<List<BuiltQuestion>>?> = _aiQuestionGenState.asStateFlow()

  private val _topicAiAnswerState = MutableStateFlow<UiState<String>?>(null)
  val topicAiAnswerState: StateFlow<UiState<String>?> = _topicAiAnswerState.asStateFlow()

  val liveQuizSessionsState: StateFlow<UiState<List<LiveQuizSession>>> =
    repository.observeLiveQuizSessions()
      .map { sessions ->
        sessions.ifEmpty {
          listOf(
            LiveQuizSession(
              id = "primary_live_room",
              roomCode = "UDHS-2026",
              subjectLine = "৯ম শ্রেণি — গণিত ও বিজ্ঞান",
              topic = "বীজগাণিতিক রাশি, রাসায়নিক বিক্রিয়া ও গতিসূত্র মূল্যায়ন",
              durationMinutes = 10L,
              boardNote = "প্রিয় শিক্ষার্থীবৃন্দ, আজকের লাইভ ক্লাসে স্বাগতম! নিচের প্রশ্নগুলোর সঠিক উত্তর নির্বাচন করে সাবমিট করো এবং সাথে সাথে তোমার ফলাফল ও মেধাতালিকা দেখে নাও।",
              active = true,
              questionsJson = QuestionJsonCodec.encodeQuestions(QuestionBuilderDefaults.defaultLiveQuizQuestions()),
              teacherName = SchoolOfficialInfo.APP_CREATOR_NAME_BN,
              teacherEmail = PRIMARY_HEAD_TEACHER_EMAIL,
            )
          )
        }
      }
      .asUiState("লাইভ ক্লাস কুইজ")

  val liveQuizSubmissionsState: StateFlow<UiState<List<LiveQuizSubmission>>> =
    userRole
      .flatMapLatest { role -> repository.observeLiveQuizSubmissions(isStaff = role.isStaff) }
      .asUiState("লাইভ কুইজের ফলাফল")

  val savedQuestionPapersState: StateFlow<UiState<List<SavedQuestionPaper>>> =
    userRole
      .flatMapLatest { role ->
        if (role.isStaff) repository.observeSavedQuestionPapers()
        else flowOf(emptyList())
      }
      .asUiState("সংরক্ষিত প্রশ্নপত্র")

  val headTeacherProfile: StateFlow<HeadTeacherProfile> =
    repository.observeHeadTeacherProfile()
      .map { profile ->
        profile ?: SchoolDefaultSeeds.DEFAULT_HEAD_TEACHER_PROFILE
      }
      .catch {
        emit(SchoolDefaultSeeds.DEFAULT_HEAD_TEACHER_PROFILE)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SchoolDefaultSeeds.DEFAULT_HEAD_TEACHER_PROFILE,
      )

  val publicStaffProfilesState: StateFlow<UiState<List<PublicStaffProfile>>> =
    repository.observePublicStaffProfiles()
      .map { list -> list.ifEmpty { SchoolDefaultSeeds.DEFAULT_PUBLIC_STAFF_PROFILES } }
      .asUiState("শিক্ষক ও কর্মচারী তালিকা")

  val lessonTopicsState: StateFlow<UiState<List<DailyLessonTopic>>> =
    repository.observeLessonTopics().asUiState("প্রতিদিনের পাঠের শিরোনাম")

  val chapterNotesState: StateFlow<UiState<List<ChapterNote>>> =
    repository.observeChapterNotes().asUiState("অধ্যায়ভিত্তিক নোট ও PDF")

  val examInstructionsConfig: StateFlow<ExamInstructionsConfig> =
    repository.observeExamInstructionsConfig()
      .map { it ?: ExamInstructionsConfig() }
      .catch { emit(ExamInstructionsConfig()) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ExamInstructionsConfig(),
      )

  val galleryPhotosState: StateFlow<UiState<List<GalleryPhoto>>> =
    repository.observePhotoGallery().asUiState("ফটো গ্যালারী")

  val onlineClassesState: StateFlow<UiState<List<OnlineClassSession>>> =
    repository.observeOnlineClasses().asUiState("অনলাইন লাইভ ক্লাস")

  val recordedClassesState: StateFlow<UiState<List<RecordedClassVideo>>> =
    repository.observeRecordedClasses().asUiState("রেকর্ড ক্লাস ভিডিও")

  val appUpdateConfig: StateFlow<AppUpdateConfig> =
    repository.observeAppUpdateConfig()
      .map { cfg ->
        cfg ?: AppUpdateConfig(
          latestVersionCode = BuildConfig.VERSION_CODE.toLong(),
          latestVersionName = BuildConfig.VERSION_NAME,
        )
      }
      .catch {
        emit(
          AppUpdateConfig(
            latestVersionCode = BuildConfig.VERSION_CODE.toLong(),
            latestVersionName = BuildConfig.VERSION_NAME,
          )
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUpdateConfig(
          latestVersionCode = BuildConfig.VERSION_CODE.toLong(),
          latestVersionName = BuildConfig.VERSION_NAME,
        ),
      )

  val paymentAccountsConfig: StateFlow<PaymentAccountsConfig> =
    repository.observePaymentAccountsConfig()
      .map { it ?: PaymentAccountsConfig() }
      .catch { emit(PaymentAccountsConfig()) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PaymentAccountsConfig(),
      )

  val feePaymentsState: StateFlow<UiState<List<FeePaymentRecord>>> =
    userRole
      .flatMapLatest { role -> repository.observeFeePayments(isAdmin = role == UserRole.ADMIN) }
      .asUiState("ফি প্রদানের তথ্য")

  private val _liveClockMillis = MutableStateFlow(System.currentTimeMillis())

  val liveRoutineSnapshot: StateFlow<LiveRoutineSnapshot> =
    combine(classRoutinesState, _liveClockMillis) { crState, _ ->
      val slots =
        (crState as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
          ?: SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS
      SchoolFormatters.findLiveAndNextPeriods(slots, Calendar.getInstance())
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SchoolFormatters.findLiveAndNextPeriods(
          SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS,
          Calendar.getInstance(),
        ),
      )

  val pinSettings: StateFlow<StaffPinSettings> =
    pinPreferences.pinSettingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = StaffPinSettings(),
    )

  val notificationSettings: StateFlow<NotificationSettings> =
    pinPreferences.notificationSettingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = NotificationSettings(),
    )

  val dashboardNotificationConfig: StateFlow<DashboardNotificationConfig> =
    pinPreferences.dashboardNotificationConfigFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = DashboardNotificationConfig(),
    )

  val floatingAlertPositionTop: StateFlow<Boolean> =
    pinPreferences.floatingAlertPositionTopFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = true,
    )

  val liveBannerPositionTop: StateFlow<Boolean> =
    pinPreferences.liveBannerPositionTopFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = false,
    )

  val liveBannerOffset: StateFlow<Pair<Float, Float>> =
    pinPreferences.liveBannerOffsetFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = 0f to 0f,
    )

  val promotionHistory: StateFlow<List<ClassPromotionLog>> =
    pinPreferences.promotionHistoryFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val lastPromotionSnapshot: StateFlow<ClassPromotionSnapshot?> =
    pinPreferences.lastPromotionSnapshotFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = null,
    )

  val dashboardNoticeItems: StateFlow<List<DashboardNoticeItem>> =
    combine(
      sscCoachingRoutinesState,
      liveRoutineSnapshot,
      noticesState,
      dashboardNotificationConfig,
    ) { coachingSt, routineSnap, noticesSt, config ->
      val coachingSlots =
        (coachingSt as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
          ?: SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS
      val notices = (noticesSt as? UiState.Success)?.data.orEmpty()
      val todayDay = routineSnap.dayOfWeekBn

      val rawItems = buildList {
        // 1. Coaching / SSC Extra Class Notification (starts at 10:00 AM, unchanged)
        val todayCoaching =
          coachingSlots
            .filter { it.dayOfWeek == todayDay }
            .sortedBy { SchoolFormatters.parseRoutineStartMinutes(it.timeRange) ?: Int.MAX_VALUE }
        if (todayCoaching.isNotEmpty()) {
          val firstCoach = todayCoaching.first()
          val lastCoach = todayCoaching.last()
          val previewSubjects =
            todayCoaching.take(3).joinToString(", ") { "${it.subject} (${it.timeRange})" }
          add(
            DashboardNoticeItem(
              id = "coaching_today",
              category = DashboardNoticeCategory.COACHING,
              title = "আজকের অতিরিক্ত ক্লাস / কোচিং ($todayDay • সকাল ১০:০০–২:০০)",
              subtitle = "১ম সেশন: ${firstCoach.timeRange} • মোট ${todayCoaching.size}টি সেশন ($previewSubjects${if (todayCoaching.size > 3) "..." else ""}) • শেষ: ${lastCoach.timeRange}",
              badgeLabel = "১০:০০ কোচিং",
              isUrgent = true,
            )
          )
        } else {
          val nextDaySlot = coachingSlots.firstOrNull()
          add(
            DashboardNoticeItem(
              id = "coaching_overview",
              category = DashboardNoticeCategory.COACHING,
              title = "এসএসসি ২০২৭ অতিরিক্ত ক্লাস (সকাল ১০:০০ থেকে)",
              subtitle = if (nextDaySlot != null) {
                "আজ ($todayDay) কোচিং ছুটি। পরবর্তী সেশন শুরু: ${nextDaySlot.dayOfWeek} সকাল ১০:০০ (${nextDaySlot.subject})।"
              } else {
                "অতিরিক্ত ক্লাস পূর্বের রুটিন অনুযায়ী সকাল ১০:০০ – দুপুর ২:০০ পর্যন্ত চলবে।"
              },
              badgeLabel = "১০:০০ কোচিং",
              isUrgent = false,
            )
          )
        }

        // 2. Class 6-10 Regular Routine Live Notification (starts at 10:15 AM)
        val activeFirst = routineSnap.activeNow.firstOrNull()?.slot
        val nextFirst = routineSnap.upcomingNext.firstOrNull()?.slot
        val routineTitle =
          when {
            activeFirst != null ->
              "চলমান ক্লাস: ${SchoolFormatters.formatClassLabel(activeFirst.schoolClass)} • ${activeFirst.subject}"
            nextFirst != null ->
              "আসন্ন পিরিয়ড (${nextFirst.timeRange}): ${SchoolFormatters.formatClassLabel(nextFirst.schoolClass)} • ${nextFirst.subject}"
            else -> "৬ষ্ঠ–১০ম শ্রেণি নিয়মিত ক্লাস: সকাল ১০:১৫ – বিকাল ৪:০০"
          }
        val routineSubtitle =
          "${routineSnap.phaseStatusBn} • সমাবেশ: ১০:০০–১০:১৫ (কায়েম উদ্দীন) • আজ মোট ${routineSnap.todayAllCount}টি ক্লাস"
        add(
          DashboardNoticeItem(
            id = "regular_routine_live",
            category = DashboardNoticeCategory.REGULAR_CLASS,
            title = routineTitle,
            subtitle = routineSubtitle,
            badgeLabel = if (activeFirst != null) "এখন চলছে" else "১০:১৫ ক্লাস",
            isUrgent = activeFirst != null,
          )
        )

        // 3. Recent pinned/urgent School Notices (top 3)
        notices.take(3).forEach { notice ->
          add(
            DashboardNoticeItem(
              id = "notice_${notice.id}",
              category = DashboardNoticeCategory.NOTICE,
              title = notice.title,
              subtitle = "${notice.noticeDate} (${notice.category}) • ${notice.body.take(120)}",
              badgeLabel = if (notice.pinned) "জরুরি" else notice.category,
              isUrgent = notice.pinned || notice.category == "জরুরি",
            )
          )
        }
      }

      val visible = rawItems.filter { it.id !in config.dismissedIds }
      val orderIndex = config.orderedIds.withIndex().associate { (idx, id) -> id to idx }
      visible.sortedBy { orderIndex[it.id] ?: Int.MAX_VALUE }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val consecutiveAbsenceAlerts: StateFlow<List<ConsecutiveAbsenceAlert>> =
    combine(studentsState, attendanceState) { stState, attState ->
      val students = (stState as? UiState.Success)?.data ?: emptyList()
      val records = (attState as? UiState.Success)?.data ?: emptyList()
      SchoolFormatters.computeConsecutiveAbsences(students, records, minDays = 3)
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  val todayTeacherClasses: StateFlow<List<ClassRoutineSlot>> =
    combine(classRoutinesState, userRole, ownStaffMember) { crState, role, staff ->
      if (!role.isStaff || emailLower.isBlank()) return@combine emptyList()
      val slots = (crState as? UiState.Success)?.data ?: return@combine emptyList()
      val todayDay = SchoolFormatters.todayDayOfWeekBn()
      val resolvedName = staff?.name?.takeIf { it.isNotBlank() } ?: currentUserName
      slots
        .filter { slot ->
          slot.dayOfWeek == todayDay &&
            SchoolFormatters.slotMatchesTeacher(
              teacherEmail = slot.teacherEmail,
              teacherName = slot.teacherName,
              loggedInEmailLower = emailLower,
              loggedInName = resolvedName,
            )
        }
        .sortedBy { it.periodNumber }
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
      )

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _guardianSearchState = MutableStateFlow<GuardianSearchState>(GuardianSearchState.Idle)
  val guardianSearchState: StateFlow<GuardianSearchState> = _guardianSearchState.asStateFlow()

  private val _savedGuardianQuery = MutableStateFlow("")
  val savedGuardianQuery: StateFlow<String> = _savedGuardianQuery.asStateFlow()

  private val _savedGuardianClass = MutableStateFlow("all")
  val savedGuardianClass: StateFlow<String> = _savedGuardianClass.asStateFlow()

  private val _activeFloatingPeriodAlert = MutableStateFlow<DuePeriodSummary?>(null)
  val activeFloatingPeriodAlert: StateFlow<DuePeriodSummary?> =
    _activeFloatingPeriodAlert.asStateFlow()

  private var rosterImportInFlight = false
  private var legacyPhoneMigrationTriggered = false
  private var portalBackfillTriggered = false

  init {
    SchoolNotificationHelper.ensureChannels(appContext)
    ExamReminderWorker.schedulePeriodic(appContext)
    ClassPeriodReminderWorker.schedulePeriodic(appContext)

    // Restore pinned/last-checked child so parents immediately see today's live attendance on Dashboard
    viewModelScope.launch {
      val saved = pinPreferences.getGuardianChildFilter(currentUserId)
      if (saved != null) {
        _savedGuardianQuery.value = saved.query
        _savedGuardianClass.value = saved.classFilter
        if (userRole.value.isStaff) {
          studentsState.filterIsInstance<UiState.Success<List<Student>>>().first()
        }
        searchGuardianChild(
          query = saved.query,
          classFilter = saved.classFilter.takeIf { it != "all" },
          checkDate = SchoolFormatters.todayIsoDate(),
          persistPreference = false,
        )
      }
    }

    // Admin auto-seed 2026 Class 6-10 shared roster once
    viewModelScope.launch {
      if (rosterEntries.isEmpty()) return@launch
      userRole.first { it == UserRole.ADMIN }
      if (pinPreferences.hasImported2026Roster()) return@launch
      val existing =
        studentsState.filterIsInstance<UiState.Success<List<Student>>>().first().data
      performRosterImport(existingStudents = existing, silentIfZero = true)
    }

    // Admin auto-seed official website Teachers & Staff + full PDF Class Routine once
    viewModelScope.launch {
      userRole.first { it == UserRole.ADMIN }
      if (!pinPreferences.hasSeededDefaultStaff()) {
        val res = repository.seedDefaultPublicStaff(SchoolDefaultSeeds.DEFAULT_PUBLIC_STAFF_PROFILES)
        if (res.isSuccess) {
          pinPreferences.markDefaultStaffSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultRoutine()) {
        val res =
          repository.seedDefaultClassRoutines(
            slots = SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS,
            overwriteExisting = true,
            replacePrevious = true,
          )
        if (res.isSuccess) {
          pinPreferences.markDefaultRoutineSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultExamRoutine()) {
        val res =
          repository.seedDefaultExamRoutines(SchoolDefaultSeeds.DEFAULT_ANNUAL_2026_EXAM_ROUTINES)
        if (res.isSuccess) {
          pinPreferences.markDefaultExamRoutineSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultNirbachoniExamRoutine()) {
        val res =
          repository.seedDefaultExamRoutines(SchoolDefaultSeeds.DEFAULT_NIRBACHONI_EXAM_ROUTINES)
        if (res.isSuccess) {
          pinPreferences.markDefaultNirbachoniExamRoutineSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultModelTestExamRoutine()) {
        val res =
          repository.seedDefaultExamRoutines(SchoolDefaultSeeds.DEFAULT_MODEL_TEST_2027_ROUTINES)
        if (res.isSuccess) {
          pinPreferences.markDefaultModelTestExamRoutineSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultJuniorScholarshipExamRoutine()) {
        val res =
          repository.seedDefaultExamRoutines(SchoolDefaultSeeds.DEFAULT_JUNIOR_SCHOLARSHIP_2026_ROUTINES)
        if (res.isSuccess) {
          pinPreferences.markDefaultJuniorScholarshipExamRoutineSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultSyllabus()) {
        val res =
          repository.seedDefaultExamSyllabi(SchoolDefaultSeeds.DEFAULT_2026_2027_SYLLABI)
        if (res.isSuccess) {
          pinPreferences.markDefaultSyllabusSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultCameras()) {
        val res =
          repository.seedDefaultClassroomCameras(SchoolDefaultSeeds.DEFAULT_CLASSROOM_CAMERAS)
        if (res.isSuccess) {
          pinPreferences.markDefaultCamerasSeeded()
        }
      }
      if (!pinPreferences.hasSeededDefaultSscCoaching()) {
        val res =
          repository.seedDefaultSscCoachingRoutines(
            slots = SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS,
            overwriteExisting = true,
            replacePrevious = true,
          )
        if (res.isSuccess) {
          pinPreferences.markDefaultSscCoachingSeeded()
        }
      }
    }

    // Watch remote appUpdateConfig forceSyncNonce to refresh local data automatically on update push
    viewModelScope.launch {
      appUpdateConfig.collect { cfg ->
        val handledNonce = pinPreferences.getLastHandledSyncNonce()
        if (cfg.forceSyncNonce > handledNonce) {
          pinPreferences.saveLastHandledSyncNonce(cfg.forceSyncNonce)
          if (handledNonce > 0L) {
            repository.forceRefreshSchoolDataFromServer(includeAdminResources = userRole.value == UserRole.ADMIN)
          }
        }
      }
    }

    // Admin once-per-session backfill so every existing student & published result is synced to parent_portals
    viewModelScope.launch {
      userRole.first { it == UserRole.ADMIN }
      combine(studentsState, resultsState) { st, res -> st to res }
        .collect { (stState, resState) ->
          if (portalBackfillTriggered) return@collect
          val students = (stState as? UiState.Success)?.data ?: return@collect
          val results = (resState as? UiState.Success)?.data ?: return@collect
          if (students.isNotEmpty()) {
            portalBackfillTriggered = true
            studentsRepository.syncPortalForStudents(
              changedStudents = students,
              allStudents = students,
            )
            if (results.isNotEmpty()) {
              repository.syncAllPublishedResultsToPortal(students, results)
            }
          }
        }
    }

    // Watch exam routines: cache for WorkManager + fire timely local exam reminders
    viewModelScope.launch {
      combine(examRoutinesState, notificationSettings) { state, settings -> state to settings }
        .collect { (state, settings) ->
          val entries = (state as? UiState.Success)?.data ?: return@collect
          pinPreferences.saveCachedExams(entries)
          if (settings.examRemindersEnabled) {
            notifyUpcomingExams(entries, settings, forceSummary = false)
          }
        }
    }

    // Watch syllabus updates: detect new or updated syllabus entries and notify students/parents locally
    viewModelScope.launch {
      combine(examSyllabiState, notificationSettings) { state, settings -> state to settings }
        .collect { (state, settings) ->
          val entries = (state as? UiState.Success)?.data ?: return@collect
          handleSyllabusUpdates(entries, settings)
        }
    }

    // Watch notice board updates: notify Admin, Teachers, and Guardians whenever new notices appear
    viewModelScope.launch {
      combine(noticesState, notificationSettings) { state, settings -> state to settings }
        .collect { (state, settings) ->
          val notices = (state as? UiState.Success)?.data ?: return@collect
          handleNoticeUpdates(notices, settings)
        }
    }

    // Watch 3+ consecutive days absent students for staff & trigger local alerts
    viewModelScope.launch {
      combine(consecutiveAbsenceAlerts, notificationSettings, userRole) { alerts, settings, role ->
        Triple(alerts, settings, role)
      }
        .collect { (alerts, settings, role) ->
          if (role.isStaff && settings.absenceAlertsEnabled && alerts.isNotEmpty()) {
            notifyConsecutiveAbsences(alerts, settings, forceSummary = false)
          }
        }
    }

    // Sync logged-in teacher Gmail + class routine + SSC coaching schedule to DataStore & WorkManager
    viewModelScope.launch {
      combine(
        classRoutinesState,
        sscCoachingRoutinesState,
        notificationSettings,
        userRole,
        ownStaffMember,
      ) { crState, coachingSt, settings, role, staff ->
        listOf(crState, coachingSt, settings, role, staff)
      }
        .collect { tuple ->
          @Suppress("UNCHECKED_CAST")
          val crState = tuple[0] as UiState<List<ClassRoutineSlot>>
          @Suppress("UNCHECKED_CAST")
          val coachingSt = tuple[1] as UiState<List<SscCoachingSlot>>
          val settings = tuple[2] as NotificationSettings
          val role = tuple[3] as UserRole
          val staff = tuple[4] as StaffMember?

          val resolvedName = staff?.name?.takeIf { it.isNotBlank() } ?: currentUserName.orEmpty()
          pinPreferences.saveLoggedInUserIdentity(
            email = emailLower,
            name = resolvedName,
            roleRaw = role.raw,
          )

          val slots = (crState as? UiState.Success)?.data ?: return@collect
          val coachingSlots =
            (coachingSt as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
              ?: SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS
          pinPreferences.saveCachedClassRoutines(slots)
          pinPreferences.saveCachedSscCoachingRoutines(coachingSlots)
          ClassPeriodReminderWorker.scheduleTodayPeriodsForTeacher(
            context = appContext,
            slots = slots,
            coachingSlots = coachingSlots,
            loggedInEmailLower = emailLower,
            loggedInName = resolvedName,
            userRole = role,
            settings = settings,
          )
          ClassPeriodReminderWorker.checkAndPostDuePeriodNotifications(appContext, pinPreferences)
          refreshFloatingPeriodAlert()
        }
    }

    // Foreground 15-second check so floating class-start alerts and live routine ticker stay current
    viewModelScope.launch {
      while (true) {
        delay(15_000L)
        _liveClockMillis.value = System.currentTimeMillis()
        ClassPeriodReminderWorker.checkAndPostDuePeriodNotifications(appContext, pinPreferences)
        refreshFloatingPeriodAlert()
      }
    }
  }

  private suspend fun refreshFloatingPeriodAlert(forcePreview: Boolean = false) {
    val role = userRole.value
    val settings = notificationSettings.value
    val allowAlerts =
      if (role.isStaff) settings.classPeriodAlertsEnabled && emailLower.isNotBlank()
      else settings.guardianPeriodAlertsEnabled
    if (!allowAlerts) {
      _activeFloatingPeriodAlert.value = null
      return
    }
    val resolvedName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() } ?: currentUserName.orEmpty()
    val rawRegularSlots = (classRoutinesState.value as? UiState.Success)?.data ?: emptyList()
    val rawCoachingSlots =
      ClassPeriodReminderWorker.sscCoachingSlotsToRoutineSlots(
        (sscCoachingRoutinesState.value as? UiState.Success)?.data?.takeIf { it.isNotEmpty() }
          ?: SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS
      ).let { converted ->
        when (role) {
          UserRole.TEACHER ->
            converted.filter { slot ->
              SchoolFormatters.slotMatchesTeacher(
                teacherEmail = slot.teacherEmail,
                teacherName = slot.teacherName,
                loggedInEmailLower = emailLower,
                loggedInName = resolvedName,
              )
            }
          else -> converted
        }
      }
    val rawSlots = rawRegularSlots + rawCoachingSlots
    if (rawSlots.isEmpty()) {
      _activeFloatingPeriodAlert.value = null
      return
    }
    val filteredRawSlots =
      if (role.isStaff || settings.targetClass == "all") {
        rawSlots
      } else {
        rawSlots.filter { it.schoolClass == settings.targetClass }
      }
    val cachedSlots =
      filteredRawSlots.map { s ->
        CachedClassRoutineSlot(
          id = s.id,
          schoolClass = s.schoolClass,
          dayOfWeek = s.dayOfWeek,
          periodNumber = s.periodNumber,
          timeRange = s.timeRange,
          subject = s.subject,
          teacherName = s.teacherName,
          teacherEmail = s.teacherEmail,
          room = s.room,
        )
      }
    val todayDay = SchoolFormatters.todayDayOfWeekBn()
    val todayIso = SchoolFormatters.todayIsoDate()
    val nowMinutes = SchoolFormatters.currentMinutesOfDay()
    val dueGroups =
      ClassPeriodReminderWorker.findDuePeriodSummaries(
        slots = cachedSlots,
        todayDay = todayDay,
        nowMinutes = nowMinutes,
        leadMinutes = settings.periodReminderLeadMinutes,
        loggedInEmailLower = if (role.isStaff) emailLower else "",
        loggedInName = if (role.isStaff) resolvedName else null,
        includeAllTeachersPeriods = if (role.isStaff) settings.allTeachersPeriodAlertsEnabled else true,
        forceIgnoreWindow = forcePreview,
      )
    val dismissed =
      if (forcePreview) emptySet() else pinPreferences.getDismissedFloatingPeriodTokens()
    val eligible = dueGroups.filter { it.tokenForDate(todayIso) !in dismissed }
    _activeFloatingPeriodAlert.value =
      if (forcePreview) {
        eligible.firstOrNull { it.minutesUntilStart >= -45 }
          ?: eligible.minByOrNull { abs(it.minutesUntilStart) }
      } else {
        eligible.maxByOrNull { it.startMinutes }
      }
  }

  private suspend fun notifyUpcomingExams(
    entries: List<ExamRoutineEntry>,
    settings: NotificationSettings,
    forceSummary: Boolean,
  ): Int {
    if (!SchoolNotificationHelper.hasNotificationPermission(appContext)) return 0
    val cached =
      entries.map {
        CachedExamSchedule(
          id = it.id,
          schoolClass = it.schoolClass,
          examType = it.examType,
          examDate = it.examDate,
          timeRange = it.timeRange,
          subject = it.subject,
          room = it.room,
        )
      }
    val todayIso = SchoolFormatters.todayIsoDate()
    val alreadyNotified = if (forceSummary) emptySet() else pinPreferences.getNotifiedExamTokens()
    val newlyNotified = mutableSetOf<String>()
    val dueExams =
      ExamReminderWorker.findUpcomingDueExams(
        exams = cached,
        todayIso = todayIso,
        daysAhead = settings.reminderDaysAhead,
        targetClass = settings.targetClass,
      )
    var sentCount = 0
    dueExams.forEach { (exam, daysUntil) ->
      val token = "$todayIso:${exam.id}:${exam.examDate}"
      if (token !in alreadyNotified) {
        val whenLabel =
          when (daysUntil) {
            0 -> "আজ"
            1 -> "আগামীকাল"
            else -> "$daysUntil দিন পর"
          }
        val title = "পরীক্ষার রিমাইন্ডার: ${exam.subject} ($whenLabel)"
        val body =
          buildString {
            append("${SchoolFormatters.formatClassLabel(exam.schoolClass)} • ${exam.examType} • তারিখ: ${exam.examDate} (${exam.timeRange})")
            if (exam.room.isNotBlank()) append(" • কক্ষ: ${exam.room}")
          }
        if (SchoolNotificationHelper.postUpcomingExamNotification(appContext, token, title, body)) {
          newlyNotified.add(token)
          sentCount++
        }
      }
    }
    if (newlyNotified.isNotEmpty()) {
      pinPreferences.recordNotifiedExamTokens(todayIso, newlyNotified)
    }
    return sentCount
  }

  private suspend fun handleSyllabusUpdates(
    entries: List<ExamSyllabusEntry>,
    settings: NotificationSettings,
  ) {
    val tokensWithEntry =
      entries.map { e ->
        val token = "${e.id}:${e.updatedAt?.seconds ?: 0L}"
        token to e
      }
    val allTokens = tokensWithEntry.map { it.first }.toSet()
    val baselineReady = pinPreferences.isSyllabusBaselineReady()
    if (!baselineReady) {
      pinPreferences.updateSeenSyllabusTokens(allTokens, markBaselineReady = true)
      return
    }
    val previousTokens = pinPreferences.getSeenSyllabusTokens()
    val newOrUpdated = tokensWithEntry.filter { (token, _) -> token !in previousTokens }
    if (newOrUpdated.isEmpty()) return

    if (settings.syllabusAlertsEnabled && SchoolNotificationHelper.hasNotificationPermission(appContext)) {
      newOrUpdated
        .filter { (_, entry) ->
          settings.targetClass == "all" || entry.schoolClass == settings.targetClass
        }
        .take(5)
        .forEach { (token, entry) ->
          val title = "নতুন সিলেবাস আপডেট: ${SchoolFormatters.formatClassLabel(entry.schoolClass)} - ${entry.subject}"
          val body = "${entry.examType}: ${entry.topics.take(140)}"
          SchoolNotificationHelper.postSyllabusUpdateNotification(appContext, token, title, body)
        }
    }
    pinPreferences.updateSeenSyllabusTokens(allTokens, markBaselineReady = true)
  }

  private suspend fun handleNoticeUpdates(
    notices: List<SchoolNotice>,
    settings: NotificationSettings,
  ) {
    val tokensWithNotice =
      notices.map { n ->
        val token = "${n.id}:${n.updatedAt?.seconds ?: 0L}"
        token to n
      }
    val allTokens = tokensWithNotice.map { it.first }.toSet()
    val baselineReady = pinPreferences.isNoticeBaselineReady()
    if (!baselineReady) {
      pinPreferences.updateSeenNoticeTokens(allTokens, markBaselineReady = true)
      return
    }
    val previousTokens = pinPreferences.getSeenNoticeTokens()
    val newOrUpdated = tokensWithNotice.filter { (token, _) -> token !in previousTokens }
    if (newOrUpdated.isEmpty()) return

    if (settings.noticeAlertsEnabled && SchoolNotificationHelper.hasNotificationPermission(appContext)) {
      newOrUpdated.take(5).forEach { (token, notice) ->
        val prefix = if (notice.pinned) "জরুরি নোটিশ" else "নতুন নোটিশ"
        val title = "$prefix (${notice.category}): ${notice.title}"
        val body = "${notice.noticeDate} • ${notice.body.take(150)}"
        SchoolNotificationHelper.postNoticeNotification(appContext, token, title, body)
      }
    }
    pinPreferences.updateSeenNoticeTokens(allTokens, markBaselineReady = true)
  }

  private suspend fun notifyConsecutiveAbsences(
    alerts: List<ConsecutiveAbsenceAlert>,
    settings: NotificationSettings,
    forceSummary: Boolean,
  ): Int {
    if (!SchoolNotificationHelper.hasNotificationPermission(appContext)) return 0
    val alreadyNotified = if (forceSummary) emptySet() else pinPreferences.getNotifiedAbsenceTokens()
    val newlyNotified = mutableSetOf<String>()
    val includeGuardianPhone = userRole.value == UserRole.ADMIN
    val filtered =
      alerts.filter {
        settings.targetClass == "all" || it.student.schoolClass == settings.targetClass
      }
    var sentCount = 0
    filtered.take(10).forEach { alert ->
      val token = "${alert.student.id}:${alert.latestAbsentDate}:${alert.streakDays}"
      if (token !in alreadyNotified) {
        val title =
          "একটানা ${alert.streakDays} দিন অনুপস্থিত: ${alert.student.name}"
        val body =
          buildString {
            append("${SchoolFormatters.formatClassLabel(alert.student.schoolClass)}, রোল ${alert.student.roll} • সর্বশেষ অনুপস্থিত: ${alert.latestAbsentDate}")
            if (includeGuardianPhone && alert.student.phone.isNotBlank()) {
              append(" • অভিভাবক: ${alert.student.phone}")
            }
          }
        if (SchoolNotificationHelper.postConsecutiveAbsenceNotification(appContext, token, title, body)) {
          newlyNotified.add(token)
          sentCount++
        }
      }
    }
    if (newlyNotified.isNotEmpty() && !forceSummary) {
      pinPreferences.recordNotifiedAbsenceTokens(newlyNotified)
    }
    return sentCount
  }

  fun triggerNotificationCheckNow() {
    viewModelScope.launch {
      if (!SchoolNotificationHelper.hasNotificationPermission(appContext)) {
        _feedbackMessage.value = "নোটিফিকেশন পাঠাতে অনুগ্রহ করে বিজ্ঞপ্তির অনুমতি (Allow) প্রদান করুন।"
        return@launch
      }
      val exams = (examRoutinesState.value as? UiState.Success)?.data ?: emptyList()
      val settings = notificationSettings.value
      val examSent = notifyUpcomingExams(exams, settings, forceSummary = true)
      val absenceSent =
        if (userRole.value.isStaff && settings.absenceAlertsEnabled) {
          notifyConsecutiveAbsences(consecutiveAbsenceAlerts.value, settings, forceSummary = true)
        } else {
          0
        }
      val periodAlertsEnabled =
        if (userRole.value.isStaff) settings.classPeriodAlertsEnabled
        else settings.guardianPeriodAlertsEnabled
      val periodSent =
        if (periodAlertsEnabled) {
          refreshFloatingPeriodAlert(forcePreview = true)
          ClassPeriodReminderWorker.checkAndPostDuePeriodNotifications(
            context = appContext,
            prefs = pinPreferences,
            forceIgnoreWindow = true,
          )
        } else {
          0
        }

      val totalSent = examSent + absenceSent + periodSent
      if (totalSent > 0) {
        _feedbackMessage.value =
          "মোট $totalSent টি নোটিফিকেশন পাঠানো হয়েছে (পরীক্ষা: $examSent, অনুপস্থিতি: $absenceSent, ক্লাস পিরিয়ড: $periodSent)।"
      } else {
        val posted =
          if (userRole.value.isStaff) {
            SchoolNotificationHelper.postClassPeriodNotification(
              context = appContext,
              notificationKey = "test_period_${System.currentTimeMillis()}",
              title = "ক্লাস শুরুর ও পরবর্তী ক্লাস বিজ্ঞপ্তি (উত্তরগ্রাম স্কুল)",
              body = "আজকের ক্লাস রুটিন যুক্ত থাকলে প্রতি পিরিয়ড শুরুর সময় কখন কার ক্লাস শুরু হচ্ছে এবং পরবর্তীতে কার ক্লাস আছে তা এভাবেই স্ক্রিনে ভেসে উঠবে।",
              shortBody = "এখন কার ক্লাস শুরু ও পরবর্তীতে কার ক্লাস আছে—তা স্ক্রিনে ভেসে উঠবে।",
              includeAttendanceAction = true,
            )
          } else {
            SchoolNotificationHelper.postUpcomingExamNotification(
              context = appContext,
              notificationKey = "test_${System.currentTimeMillis()}",
              title = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয় - বিজ্ঞপ্তি চালু",
              body = "সিস্টেম সক্রিয় আছে। ক্লাস পিরিয়ড, আসন্ন পরীক্ষার রুটিন ও সিলেবাস আপডেট পাবেন।",
            )
          }
        _feedbackMessage.value =
          if (posted) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে।"
          else "নোটিফিকেশন পাঠানো যায়নি।"
      }
    }
  }

  fun showLivePeriodOverlayPreview() {
    viewModelScope.launch {
      if (!userRole.value.isStaff && !notificationSettings.value.guardianPeriodAlertsEnabled) {
        pinPreferences.setGuardianPeriodAlertsEnabled(true)
      }
      refreshFloatingPeriodAlert(forcePreview = true)
      if (_activeFloatingPeriodAlert.value == null) {
        _feedbackMessage.value =
          "আজ (${SchoolFormatters.todayDayOfWeekBn()}) কোনো ক্লাস রুটিন যুক্ত নেই। রুটিন যুক্ত থাকলে এখন ও পরবর্তী ক্লাস স্ক্রিনে ভেসে উঠবে।"
      }
    }
  }

  fun dismissFloatingPeriodAlert(token: String) {
    _activeFloatingPeriodAlert.value = null
    viewModelScope.launch {
      pinPreferences.dismissFloatingPeriodToken(SchoolFormatters.todayIsoDate(), token)
    }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun showMessage(message: String) {
    _feedbackMessage.value = message
  }

  fun setExamRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setExamRemindersEnabled(enabled) }
  }

  fun setSyllabusAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setSyllabusAlertsEnabled(enabled) }
  }

  fun setAbsenceAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setAbsenceAlertsEnabled(enabled) }
  }

  fun setClassPeriodAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setClassPeriodAlertsEnabled(enabled) }
  }

  fun setAllTeachersPeriodAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setAllTeachersPeriodAlertsEnabled(enabled) }
  }

  fun setGuardianPeriodAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setGuardianPeriodAlertsEnabled(enabled) }
  }

  fun setNoticeAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { pinPreferences.setNoticeAlertsEnabled(enabled) }
  }

  fun setPeriodReminderLeadMinutes(minutes: Int) {
    viewModelScope.launch { pinPreferences.setPeriodReminderLeadMinutes(minutes) }
  }

  fun setReminderDaysAhead(days: Int) {
    viewModelScope.launch { pinPreferences.setReminderDaysAhead(days) }
  }

  fun setNotificationTargetClass(schoolClass: String) {
    viewModelScope.launch { pinPreferences.setNotificationTargetClass(schoolClass) }
  }

  fun setDashboardNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      pinPreferences.setDashboardNotificationsEnabled(enabled)
      _feedbackMessage.value =
        if (enabled) "ড্যাশবোর্ড নোটিফিকেশন ও অতিরিক্ত ক্লাস বিজ্ঞপ্তি চালু করা হয়েছে।"
        else "ড্যাশবোর্ড নোটিফিকেশন বন্ধ করা হয়েছে।"
    }
  }

  fun moveDashboardNotificationUp(itemId: String) {
    val currentIds = dashboardNoticeItems.value.map { it.id }.toMutableList()
    val index = currentIds.indexOf(itemId)
    if (index <= 0) return
    val swapped = currentIds[index - 1]
    currentIds[index - 1] = currentIds[index]
    currentIds[index] = swapped
    viewModelScope.launch {
      pinPreferences.saveDashboardNotificationOrder(currentIds)
    }
  }

  fun moveDashboardNotificationDown(itemId: String) {
    val currentIds = dashboardNoticeItems.value.map { it.id }.toMutableList()
    val index = currentIds.indexOf(itemId)
    if (index < 0 || index >= currentIds.lastIndex) return
    val swapped = currentIds[index + 1]
    currentIds[index + 1] = currentIds[index]
    currentIds[index] = swapped
    viewModelScope.launch {
      pinPreferences.saveDashboardNotificationOrder(currentIds)
    }
  }

  fun dismissDashboardNotification(itemId: String) {
    viewModelScope.launch {
      pinPreferences.dismissDashboardNotification(itemId)
      _feedbackMessage.value = "নোটিফিকেশনটি ড্যাশবোর্ড থেকে সরানো হয়েছে।"
    }
  }

  fun restoreDashboardNotifications() {
    viewModelScope.launch {
      pinPreferences.restoreDismissedDashboardNotifications()
      _feedbackMessage.value = "অপসারিত নোটিফিকেশনগুলো পুনরায় ফিরিয়ে আনা হয়েছে।"
    }
  }

  fun toggleFloatingAlertPosition() {
    val nextTop = !floatingAlertPositionTop.value
    viewModelScope.launch {
      pinPreferences.setFloatingAlertPositionTop(nextTop)
      _feedbackMessage.value =
        if (nextTop) "লাইভ নোটিফিকেশন স্ক্রিনের উপরের অংশে স্থানান্তর করা হয়েছে।"
        else "লাইভ নোটিফিকেশন স্ক্রিনের নিচের অংশে স্থানান্তর করা হয়েছে।"
    }
  }

  fun toggleLiveBannerPosition() {
    val nextTop = !liveBannerPositionTop.value
    viewModelScope.launch {
      pinPreferences.setLiveBannerPositionTop(nextTop)
      _feedbackMessage.value =
        if (nextTop) "লাইভ ক্লাস রুটিন ব্যানার উপরের অংশে স্থানান্তর করা হয়েছে।"
        else "লাইভ ক্লাস রুটিন ব্যানার নিচের অংশে স্থানান্তর করা হয়েছে।"
    }
  }

  fun saveLiveBannerOffset(offsetX: Float, offsetY: Float) {
    viewModelScope.launch {
      pinPreferences.saveLiveBannerOffset(offsetX, offsetY)
    }
  }

  fun resetLiveBannerPosition() {
    viewModelScope.launch {
      pinPreferences.resetLiveBannerPosition()
    }
  }

  fun promoteStudentsAfterAnnualExam(
    includeClass8To9: Boolean,
    onComplete: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) বার্ষিক পরীক্ষার পর শ্রেণি পরিবর্তন করতে পারবেন।"
      return
    }
    val allStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
    if (allStudents.isEmpty()) {
      _feedbackMessage.value = "শ্রেণি পরিবর্তন করার জন্য কোনো শিক্ষার্থী পাওয়া যায়নি।"
      return
    }

    val updates = linkedMapOf<String, String>()
    val previousClasses = linkedMapOf<String, String>()
    var c10ToSsc = 0
    var c9To10 = 0
    var c8To9 = 0
    var c7To8 = 0
    var c6To7 = 0

    allStudents.forEach { st ->
      val nextClass =
        when (st.schoolClass) {
          "১০" -> { c10ToSsc++; SSC_CANDIDATE_2027_CLASS }
          "৯" -> { c9To10++; "১০" }
          "৮" -> if (includeClass8To9) { c8To9++; "৯" } else null
          "৭" -> { c7To8++; "৮" }
          "৬" -> { c6To7++; "৭" }
          else -> null
        }
      if (nextClass != null) {
        updates[st.id] = nextClass
        previousClasses[st.id] = st.schoolClass
      }
    }

    if (updates.isEmpty()) {
      _feedbackMessage.value = "উন্নীত করার মতো শ্রেণি ৬ষ্ঠ–১০ম এর শিক্ষার্থী নেই।"
      return
    }

    val parts = buildList {
      if (c10ToSsc > 0) add("১০ম→এসএসসি'২৭: $c10ToSsc")
      if (c9To10 > 0) add("৯ম→১০ম: $c9To10")
      if (c8To9 > 0) add("৮ম→৯ম: $c8To9")
      if (c7To8 > 0) add("৭ম→৮ম: $c7To8")
      if (c6To7 > 0) add("৬ষ্ঠ→৭ম: $c6To7")
    }
    val summary = parts.joinToString(" | ")
    val nowDisplay =
      java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(java.util.Date())
    val logId = "promo_${System.currentTimeMillis()}"

    viewModelScope.launch {
      _isBusy.value = true
      val res = studentsRepository.batchUpdateStudentClasses(updates, allStudents)
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.savePromotionSnapshotAndLog(
            snapshot = ClassPromotionSnapshot(
              logId = logId,
              timestampDisplay = nowDisplay,
              includeClass8To9 = includeClass8To9,
              summaryText = summary,
              previousClassByStudentId = previousClasses,
            ),
            log = ClassPromotionLog(
              id = logId,
              timestampDisplay = nowDisplay,
              promotedCount = count,
              includeClass8To9 = includeClass8To9,
              summaryText = summary,
              reverted = false,
            ),
          )
          _feedbackMessage.value =
            "বার্ষিক পরীক্ষার রেজাল্ট অনুযায়ী মোট $count জন শিক্ষার্থীর শ্রেণি পরিবর্তন সম্পন্ন হয়েছে ($summary)।"
          onComplete()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "শ্রেণি পরিবর্তন ব্যর্থ হয়েছে।"
        }
    }
  }

  fun rollbackLastPromotion(onComplete: () -> Unit = {}) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) পূর্বাবস্থায় ফেরাতে পারবেন।"
      return
    }
    val snap = lastPromotionSnapshot.value
    if (snap == null || (snap.previousClassByStudentId.isEmpty() && snap.previousRollByStudentId.isEmpty())) {
      _feedbackMessage.value = "পূর্বাবস্থায় ফেরানোর মতো কোনো শ্রেণি পরিবর্তনের ব্যাকআপ নেই।"
      return
    }
    val allStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        studentsRepository.batchUpdateStudentsClassAndRoll(
          classUpdates = snap.previousClassByStudentId,
          rollUpdates = snap.previousRollByStudentId,
          allStudents = allStudents,
        )
      _isBusy.value = false
      res
        .onSuccess { restoredCount ->
          pinPreferences.markLastPromotionReverted(snap.logId)
          val rollNote = if (snap.previousRollByStudentId.isNotEmpty()) " ও রোল নম্বর" else ""
          _feedbackMessage.value =
            "মোট $restoredCount জন শিক্ষার্থীর পূর্বের শ্রেণি$rollNote সফলভাবে ফিরিয়ে আনা হয়েছে।"
          onComplete()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "পূর্বাবস্থায় ফেরানো ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveMeritMarksBatch(
    examType: String,
    entries: List<Pair<Student, Map<String, SubjectMark>>>,
    published: Boolean = true,
    onComplete: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) চূড়ান্ত নম্বরপত্র ও ফলাফল সংরক্ষণ করতে পারবেন।"
      return
    }
    val nonEmpty = entries.filter { it.second.isNotEmpty() }
    if (nonEmpty.isEmpty()) {
      _feedbackMessage.value = "সংরক্ষণের জন্য কমপক্ষে একজন শিক্ষার্থীর বিষয়ভিত্তিক নম্বর এন্ট্রি করুন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.batchSaveExamResults(
          entries = nonEmpty,
          examType = examType,
          resultDate = SchoolFormatters.todayIsoDate(),
          published = published,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          _feedbackMessage.value = "$count জন শিক্ষার্থীর বিষয়ভিত্তিক নম্বর ও GPA সফলভাবে সংরক্ষিত হয়েছে।"
          onComplete()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নম্বর সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun applyMeritRollPromotion(
    sourceClass: String,
    targetClass: String,
    examType: String,
    rankedCandidates: List<MeritRollCandidate>,
    subjectMarksByStudentId: Map<String, Map<String, SubjectMark>> = emptyMap(),
    onComplete: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) মেধাক্রম অনুযায়ী রোল ও শ্রেণি পরিবর্তন করতে পারবেন।"
      return
    }
    if (rankedCandidates.isEmpty()) {
      _feedbackMessage.value = "মেধাক্রম নির্ধারণের জন্য কোনো শিক্ষার্থী পাওয়া যায়নি।"
      return
    }
    val allStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
    val rollUpdates = linkedMapOf<String, String>()
    val classUpdates = linkedMapOf<String, String>()
    val prevClasses = linkedMapOf<String, String>()
    val prevRolls = linkedMapOf<String, String>()
    val changeClass = targetClass.isNotBlank() && targetClass != sourceClass && targetClass in SCHOOL_CLASSES

    rankedCandidates.forEach { cand ->
      val newRoll = cand.newRoll.trim()
      if (newRoll.isNotEmpty()) {
        rollUpdates[cand.student.id] = newRoll
        prevRolls[cand.student.id] = cand.student.roll
      }
      if (changeClass) {
        classUpdates[cand.student.id] = targetClass
        prevClasses[cand.student.id] = cand.student.schoolClass
      }
    }

    val summary =
      if (changeClass) {
        "মেধাক্রম রোল ও উন্নীতকরণ: ${SchoolFormatters.formatClassShortLabel(sourceClass)} → ${SchoolFormatters.formatClassShortLabel(targetClass)} ($examType)"
      } else {
        "মেধাক্রম অনুযায়ী রোল নির্ধারণ: ${SchoolFormatters.formatClassShortLabel(sourceClass)} ($examType)"
      }
    val nowDisplay =
      java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(java.util.Date())
    val logId = "merit_${System.currentTimeMillis()}"

    viewModelScope.launch {
      _isBusy.value = true
      val markEntries =
        rankedCandidates.mapNotNull { cand ->
          val marks = subjectMarksByStudentId[cand.student.id]
          if (!marks.isNullOrEmpty()) cand.student to marks else null
        }
      if (markEntries.isNotEmpty()) {
        repository.batchSaveExamResults(
          entries = markEntries,
          examType = examType,
          resultDate = SchoolFormatters.todayIsoDate(),
          published = true,
        )
      }
      val res =
        studentsRepository.batchUpdateStudentsClassAndRoll(
          classUpdates = classUpdates,
          rollUpdates = rollUpdates,
          allStudents = allStudents,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.savePromotionSnapshotAndLog(
            snapshot = ClassPromotionSnapshot(
              logId = logId,
              timestampDisplay = nowDisplay,
              includeClass8To9 = true,
              summaryText = summary,
              previousClassByStudentId = prevClasses,
              previousRollByStudentId = prevRolls,
            ),
            log = ClassPromotionLog(
              id = logId,
              timestampDisplay = nowDisplay,
              promotedCount = count,
              includeClass8To9 = true,
              summaryText = summary,
              reverted = false,
            ),
          )
          _feedbackMessage.value =
            "$count জন শিক্ষার্থীর GPA ও মোট নম্বর অনুযায়ী নতুন রোল নম্বর${if (changeClass) " ও শ্রেণি" else ""} নির্ধারিত হয়েছে।"
          onComplete()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "রোল নম্বর হালনাগাদ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun resetGuardianSearch() {
    _guardianSearchState.value = GuardianSearchState.Idle
  }

  fun clearSavedChildLookup() {
    _savedGuardianQuery.value = ""
    _savedGuardianClass.value = "all"
    _guardianSearchState.value = GuardianSearchState.Idle
    viewModelScope.launch { pinPreferences.clearGuardianChildFilter() }
  }

  fun refreshSavedChildAttendance(checkDate: String = SchoolFormatters.todayIsoDate()) {
    val q = _savedGuardianQuery.value
    if (q.isBlank()) return
    val cls = _savedGuardianClass.value.takeIf { it != "all" }
    searchGuardianChild(
      query = q,
      classFilter = cls,
      checkDate = checkDate,
      persistPreference = false,
    )
  }

  fun searchGuardianChild(
    query: String,
    classFilter: String?,
    checkDate: String,
    persistPreference: Boolean = true,
  ) {
    val cleanQuery = query.trim()
    val normalizedClass = classFilter?.takeIf { it in SCHOOL_CLASSES } ?: "all"
    if (cleanQuery.isEmpty()) {
      _guardianSearchState.value = GuardianSearchState.Results(emptyList())
      return
    }
    if (userRole.value.isStaff) {
      val canViewPhones = userRole.value == UserRole.ADMIN
      val students = (studentsState.value as? UiState.Success)?.data ?: emptyList()
      val records = (attendanceState.value as? UiState.Success)?.data ?: emptyList()
      val results = (resultsState.value as? UiState.Success)?.data ?: emptyList()
      val qLower = cleanQuery.lowercase()
      val qDigits = SchoolFormatters.normalizePhoneDigits(cleanQuery)
      val qRoll = SchoolFormatters.normalizeRoll(cleanQuery)
      val matched =
        students
          .filter { st ->
            (normalizedClass == "all" || st.schoolClass == normalizedClass) &&
              (st.id == cleanQuery ||
                SchoolFormatters.normalizeRoll(st.roll).equals(qRoll, ignoreCase = true) ||
                st.name.lowercase().contains(qLower) ||
                (canViewPhones &&
                  (st.phone.lowercase().contains(qLower) ||
                    (qDigits.length >= 4 &&
                      SchoolFormatters.normalizePhoneDigits(st.phone).contains(qDigits)))))
          }
          .sortedWith(
            compareBy(
              { SCHOOL_CLASSES.indexOf(it.schoolClass) },
              { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
              { it.roll },
            )
          )
          .map { st ->
            GuardianLookupResult(
              student = if (canViewPhones) st else st.copy(phone = ""),
              attendanceRecords = records.filter { it.schoolClass == st.schoolClass },
              results = results.filter { it.studentId == st.id },
            )
          }
      _guardianSearchState.value = GuardianSearchState.Results(matched)
      if (persistPreference && matched.isNotEmpty()) {
        _savedGuardianQuery.value = cleanQuery
        _savedGuardianClass.value = normalizedClass
        viewModelScope.launch {
          pinPreferences.saveGuardianChildFilter(currentUserId, cleanQuery, normalizedClass)
        }
      }
      return
    }

    viewModelScope.launch {
      _guardianSearchState.value = GuardianSearchState.Loading
      val res =
        repository.lookupChildForGuardian(
          query = cleanQuery,
          selectedClassFilter = normalizedClass.takeIf { it != "all" },
          checkDate = checkDate,
        )
      res
        .onSuccess { list ->
          _guardianSearchState.value = GuardianSearchState.Results(list)
          if (persistPreference && list.isNotEmpty()) {
            _savedGuardianQuery.value = cleanQuery
            _savedGuardianClass.value = normalizedClass
            pinPreferences.saveGuardianChildFilter(currentUserId, cleanQuery, normalizedClass)
          }
        }
        .onFailure { err ->
          _guardianSearchState.value =
            GuardianSearchState.Error(err.localizedMessage ?: "তথ্য খোঁজা যায়নি।")
        }
    }
  }

  fun sync2026Roster(existingStudents: List<Student>) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) শিক্ষার্থী তালিকা যুক্ত করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      performRosterImport(
        existingStudents = existingStudents,
        silentIfZero = false,
        forcePortalSync = true,
      )
    }
  }

  private suspend fun performRosterImport(
    existingStudents: List<Student>,
    silentIfZero: Boolean,
    forcePortalSync: Boolean = false,
  ) {
    if (rosterEntries.isEmpty() || rosterImportInFlight) return
    rosterImportInFlight = true
    _isBusy.value = true
    try {
      val result =
        studentsRepository.importRosterStudents(
          entries = rosterEntries,
          existingStudents = existingStudents,
          forcePortalSync = forcePortalSync,
        )
      result
        .onSuccess { addedCount ->
          pinPreferences.mark2026RosterImported()
          if (addedCount > 0) {
            _feedbackMessage.value =
              "২০২৬ শিক্ষাবর্ষের শ্রেণি ৬ষ্ঠ–১০ম এর $addedCount জন শিক্ষার্থী যুক্ত ও সিঙ্ক হয়েছে।"
          } else if (!silentIfZero) {
            _feedbackMessage.value = "সকল শিক্ষার্থীর তালিকা এবং অভিভাবক পোর্টাল হালনাগাদ করা হয়েছে।"
          }
        }
        .onFailure { err ->
          if (!silentIfZero) {
            _feedbackMessage.value =
              err.localizedMessage ?: "শিক্ষার্থী তালিকা যুক্ত করা যায়নি।"
          }
        }
    } finally {
      _isBusy.value = false
      rosterImportInFlight = false
    }
  }

  fun addStaffMember(
    email: String,
    name: String,
    designation: String,
    assignedClass: String,
    role: String = "teacher",
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন নতুন শিক্ষক বা এডমিন যুক্ত করতে পারবেন।"
      return
    }
    val validRole = if (role == "admin") "admin" else "teacher"
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveStaffMember(
          email = email,
          name = name,
          designation = designation,
          assignedClass = assignedClass,
          role = validRole,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value =
            if (validRole == "admin") {
              "নতুন এডমিন যুক্ত করা হয়েছে। তিনি Google লগইন করেই বিদ্যালয়ের সকল তথ্য পরিচালনা করতে পারবেন।"
            } else {
              "সহকারী শিক্ষক যুক্ত করা হয়েছে। তিনি Google লগইন করেই হাজিরা নিতে পারবেন।"
            }
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "তথ্য যুক্ত করা যায়নি।"
        }
    }
  }

  fun removeStaffMember(email: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.removeStaffMember(email)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "সহকারী শিক্ষকের অনুমতি প্রত্যাহার করা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun addStudent(
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String = SchoolFormatters.todayIsoDate(),
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    existingStudents: List<Student>,
    photoBase64: String = "",
    photoUrl: String = "",
    onSuccess: () -> Unit,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক শিক্ষার্থী যোগ করতে পারবেন।"
      return
    }
    val cleanRoll = roll.trim()
    val cleanName = name.trim()
    val cleanAdmissionDate = admissionDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }
    if (cleanRoll.isEmpty() || cleanName.isEmpty()) {
      _feedbackMessage.value = "শ্রেণি, রোল এবং শিক্ষার্থীর নাম আবশ্যক।"
      return
    }
    val hasDuplicateRoll =
      existingStudents.any { it.schoolClass == schoolClass && it.roll.trim() == cleanRoll }
    if (hasDuplicateRoll) {
      _feedbackMessage.value = "এই শ্রেণিতে এই রোল নম্বরটি আগে থেকেই আছে।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        studentsRepository.addStudent(
          schoolClass = schoolClass,
          roll = cleanRoll,
          name = cleanName,
          admissionDate = cleanAdmissionDate,
          guardian = guardian,
          phone = phone,
          relation = relation,
          father = father,
          existingStudents = existingStudents,
          photoBase64 = photoBase64,
          photoUrl = photoUrl,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "শিক্ষার্থী সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "শিক্ষার্থী যোগ করা যায়নি।"
        }
    }
  }

  fun updateStudent(
    studentId: String,
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    existingStudents: List<Student>,
    photoBase64: String = "",
    photoUrl: String = "",
    onSuccess: () -> Unit,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক শিক্ষার্থীর তথ্য সম্পাদনা করতে পারবেন।"
      return
    }
    val cleanRoll = roll.trim()
    val cleanName = name.trim()
    val cleanAdmissionDate = admissionDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() }
    if (cleanRoll.isEmpty() || cleanName.isEmpty()) {
      _feedbackMessage.value = "শ্রেণি, রোল এবং শিক্ষার্থীর নাম আবশ্যক।"
      return
    }
    val hasDuplicateRoll =
      existingStudents.any {
        it.id != studentId && it.schoolClass == schoolClass && it.roll.trim() == cleanRoll
      }
    if (hasDuplicateRoll) {
      _feedbackMessage.value = "এই শ্রেণিতে এই রোল নম্বরটি আগে থেকেই আছে।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        studentsRepository.updateStudent(
          studentId = studentId,
          schoolClass = schoolClass,
          roll = cleanRoll,
          name = cleanName,
          admissionDate = cleanAdmissionDate,
          guardian = guardian,
          phone = phone,
          relation = relation,
          father = father,
          existingStudents = existingStudents,
          photoBase64 = photoBase64,
          photoUrl = photoUrl,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "শিক্ষার্থীর তথ্য হালনাগাদ হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "শিক্ষার্থীর তথ্য হালনাগাদ করা যায়নি।"
        }
    }
  }

  fun deleteStudent(studentId: String) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক শিক্ষার্থী মুছে ফেলতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result = studentsRepository.deleteStudent(studentId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "শিক্ষার্থী তালিকা থেকে মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "শিক্ষার্থী মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveAttendance(
    schoolClass: String,
    date: String,
    statuses: Map<String, String>,
  ) {
    val role = userRole.value
    if (!role.canMarkAttendance) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক বা অনুমোদিত সহকারী শিক্ষক হাজিরা নিতে পারবেন।"
      return
    }
    val markerName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: emailLower.ifBlank { "শিক্ষক" }
    val knownExisting =
      ((attendanceState.value as? UiState.Success)?.data ?: emptyList())
        .any { it.schoolClass == schoolClass && it.date == date }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveAttendance(
          schoolClass = schoolClass,
          date = date,
          statuses = statuses,
          markedByName = markerName,
          markedByEmail = emailLower,
          markedByRole = role,
          knownExistingRecord = knownExisting,
        )
      _isBusy.value = false
      result
        .onSuccess { outcome ->
          _feedbackMessage.value =
            when (outcome) {
              AttendanceSyncOutcome.SYNCED_CLOUD -> "হাজিরা Firestore-এ লাইভ সিঙ্ক হয়েছে।"
              AttendanceSyncOutcome.QUEUED_OFFLINE ->
                "হাজিরা ডিভাইসে সংরক্ষিত হয়েছে — ইন্টারনেট পেলেই Firestore-এ সিঙ্ক হবে।"
            }
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "হাজিরা সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun submitAdmission(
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
    pendingAttachments: Map<String, PendingAdmissionAttachment> = emptyMap(),
    onSubmitted: (AdmissionApplication) -> Unit,
  ) {
    if (name.isBlank() || father.isBlank() || phone.isBlank()) {
      _feedbackMessage.value = "শিক্ষার্থীর নাম, পিতার নাম এবং মোবাইল নম্বর আবশ্যক।"
      return
    }
    val photoPdfName = pendingAttachments[AdmissionDocKeys.PHOTO_PDF]?.fileName.orEmpty()
    val parentsNidPdfName = pendingAttachments[AdmissionDocKeys.PARENTS_NID_PDF]?.fileName.orEmpty()
    val birthRegPdfName = pendingAttachments[AdmissionDocKeys.BIRTH_REG_PDF]?.fileName.orEmpty()
    val class5CertPdfName = pendingAttachments[AdmissionDocKeys.CLASS5_CERT_PDF]?.fileName.orEmpty()
    val testimonialPdfName = pendingAttachments[AdmissionDocKeys.TESTIMONIAL_PDF]?.fileName.orEmpty()

    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.submitAdmission(
          name = name,
          englishName = englishName,
          dob = dob,
          gender = gender,
          father = father,
          mother = mother,
          guardian = guardian,
          phone = phone,
          relation = relation,
          previousSchool = previousSchool,
          birthRegNo = birthRegNo,
          applicationDate = applicationDate,
          address = address,
          fatherNid = fatherNid,
          motherNid = motherNid,
          studentPhotoBase64 = studentPhotoBase64,
          photoPdfName = photoPdfName,
          parentsNidPdfName = parentsNidPdfName,
          birthRegPdfName = birthRegPdfName,
          class5CertPdfName = class5CertPdfName,
          testimonialPdfName = testimonialPdfName,
        )
      _isBusy.value = false
      result
        .onSuccess { appId ->
          MediaDocumentHelper.commitAdmissionAttachments(appContext, appId, pendingAttachments)
          val submittedApp =
            AdmissionApplication(
              id = appId,
              name = name.trim(),
              englishName = englishName.trim(),
              dob = dob.trim(),
              gender = gender.trim(),
              father = father.trim(),
              mother = mother.trim(),
              guardian = guardian.trim(),
              phone = phone.trim(),
              relation = relation.trim().ifEmpty { "পিতা" },
              previousSchool = previousSchool.trim(),
              birthRegNo = birthRegNo.trim(),
              applicationDate = applicationDate.trim().ifEmpty { SchoolFormatters.todayIsoDate() },
              address = address.trim(),
              fatherNid = fatherNid.trim(),
              motherNid = motherNid.trim(),
              studentPhotoBase64 = studentPhotoBase64,
              photoPdfName = photoPdfName,
              parentsNidPdfName = parentsNidPdfName,
              birthRegPdfName = birthRegPdfName,
              class5CertPdfName = class5CertPdfName,
              testimonialPdfName = testimonialPdfName,
              status = "Pending",
            )
          _feedbackMessage.value = "আবেদন জমা হয়েছে (ID: $appId)। এখন ভর্তি ফরমের PDF ডাউনলোড করতে পারেন।"
          onSubmitted(submittedApp)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "আবেদন জমা দেওয়া যায়নি।"
        }
    }
  }

  fun approveApplication(
    application: AdmissionApplication,
    currentStudents: List<Student>,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক ভর্তি অনুমোদন করতে পারবেন।"
      return
    }
    val class6Students = currentStudents.filter { it.schoolClass == "৬" }
    val maxNumericRoll =
      class6Students.mapNotNull { it.roll.trim().toIntOrNull() }.maxOrNull() ?: class6Students.size
    val nextRoll = (maxNumericRoll + 1).toString()

    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.approveApplication(
          application = application,
          nextRoll = nextRoll,
          existingStudents = currentStudents,
          studentsRepository = studentsRepository,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value =
            "ভর্তি অনুমোদিত হয়েছে; শিক্ষার্থী ষষ্ঠ শ্রেণির রোল $nextRoll হিসেবে যুক্ত হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "আবেদন অনুমোদন করা যায়নি।"
        }
    }
  }

  fun rejectApplication(applicationId: String) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক আবেদন বাতিল করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.rejectApplication(applicationId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "ভর্তি আবেদন বাতিল করা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "আবেদন বাতিল করা যায়নি।"
        }
    }
  }

  fun saveExamResult(
    student: Student,
    examType: String,
    subjectMarks: Map<String, SubjectMark>,
    published: Boolean = true,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক নম্বর এন্ট্রি ও ফলাফল প্রকাশ করতে পারবেন।"
      return
    }
    if (student.id.isBlank()) {
      _feedbackMessage.value = "শিক্ষার্থী নির্বাচন করুন।"
      return
    }
    if (subjectMarks.isEmpty()) {
      _feedbackMessage.value = "কমপক্ষে একটি বিষয়ের লিখিত বা এমসিকিউ নম্বর লিখুন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveExamResult(
          student = student,
          examType = examType,
          subjectMarks = subjectMarks,
          resultDate = SchoolFormatters.todayIsoDate(),
          published = published,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value =
            if (published) "নম্বর সংরক্ষিত ও অভিভাবকদের জন্য ফলাফল প্রকাশিত হয়েছে।"
            else "নম্বর খসড়া হিসেবে সংরক্ষিত হয়েছে (প্রকাশিত হলে অভিভাবকরা দেখতে পাবেন)।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফলাফল সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun setExamResultPublished(
    student: Student,
    result: ExamResult,
    published: Boolean,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক ফলাফল প্রকাশ বা স্থগিত করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.setExamResultPublished(student = student, result = result, published = published)
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value =
            if (published) "${student.name}-এর ${result.examType} ফলাফল প্রকাশ করা হয়েছে।"
            else "${student.name}-এর ${result.examType} ফলাফল অপ্রকাশিত (খসড়া) করা হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফলাফল প্রকাশের অবস্থা পরিবর্তন করা যায়নি।"
        }
    }
  }

  fun publishExamResultsForExam(
    examType: String,
    schoolClassFilter: String?,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক ফলাফল প্রকাশ করতে পারবেন।"
      return
    }
    val students = (studentsState.value as? UiState.Success)?.data ?: emptyList()
    val results = (resultsState.value as? UiState.Success)?.data ?: emptyList()
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.publishExamResultsForExam(
          examType = examType,
          schoolClassFilter = schoolClassFilter,
          students = students,
          results = results,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          _feedbackMessage.value =
            if (count > 0) "$examType পরীক্ষার $count জন শিক্ষার্থীর ফলাফল একসাথে প্রকাশ করা হয়েছে।"
            else "প্রকাশের মতো কোনো অপ্রকাশিত ফলাফল বাকি নেই।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফলাফল প্রকাশ করা যায়নি।"
        }
    }
  }

  fun saveClassRoutineSlot(
    slotId: String?,
    schoolClass: String,
    dayOfWeek: String,
    periodNumber: Long,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক ক্লাস রুটিন সম্পাদনা করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveClassRoutineSlot(
          slotId = slotId,
          schoolClass = schoolClass,
          dayOfWeek = dayOfWeek,
          periodNumber = periodNumber,
          timeRange = timeRange,
          subject = subject,
          teacherName = teacherName,
          teacherEmail = teacherEmail,
          room = room,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "ক্লাস রুটিন সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ক্লাস রুটিন সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteClassRoutineSlot(slotId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteClassRoutineSlot(slotId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "ক্লাস রুটিন মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveSscCoachingSlot(
    slotId: String?,
    dayOfWeek: String,
    batchName: String,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    topicNote: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক এসএসসি কোচিং রুটিন সম্পাদনা করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveSscCoachingSlot(
          slotId = slotId,
          dayOfWeek = dayOfWeek,
          batchName = batchName,
          timeRange = timeRange,
          subject = subject,
          teacherName = teacherName,
          teacherEmail = teacherEmail,
          room = room,
          topicNote = topicNote,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "এসএসসি কোচিং রুটিন সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "এসএসসি কোচিং রুটিন সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteSscCoachingSlot(slotId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteSscCoachingSlot(slotId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "এসএসসি কোচিং রুটিন মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun recordSscCoachingLog(
    slot: SscCoachingSlot,
    status: String = "completed",
    note: String = "",
    coachingDate: String = SchoolFormatters.todayIsoDate(),
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন অতিরিক্ত ক্লাসের হাজিরা/অবস্থা সংরক্ষণ করতে পারবেন।"
      return
    }
    val recorder =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: "প্রধান শিক্ষক"
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveSscCoachingLog(
          slot = slot,
          coachingDate = coachingDate,
          status = status,
          note = note,
          recordedByName = recorder,
        )
      _isBusy.value = false
      res
        .onSuccess {
          val stBn =
            when (status) {
              "ongoing" -> "চলমান"
              "cancelled" -> "স্থগিত"
              else -> "সম্পন্ন"
            }
          _feedbackMessage.value = "${slot.subject} (${slot.timeRange}) — $stBn হিসেবে সংরক্ষিত হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "অতিরিক্ত ক্লাস লগ সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteSscCoachingLog(logId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteSscCoachingLog(logId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "অতিরিক্ত ক্লাস লগ মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveExamRoutineEntry(
    entryId: String?,
    schoolClass: String,
    examType: String,
    examDate: String,
    timeRange: String,
    subject: String,
    room: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক পরীক্ষার রুটিন সম্পাদনা করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveExamRoutineEntry(
          entryId = entryId,
          schoolClass = schoolClass,
          examType = examType,
          examDate = examDate,
          timeRange = timeRange,
          subject = subject,
          room = room,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "পরীক্ষার রুটিন সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "পরীক্ষার রুটিন সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteExamRoutineEntry(entryId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteExamRoutineEntry(entryId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "পরীক্ষার রুটিন মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveExamSyllabusEntry(
    syllabusId: String?,
    schoolClass: String,
    examType: String,
    subject: String,
    topics: String,
    marksDistribution: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক পরীক্ষার সিলেবাস সম্পাদনা করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveExamSyllabusEntry(
          syllabusId = syllabusId,
          schoolClass = schoolClass,
          examType = examType,
          subject = subject,
          topics = topics,
          marksDistribution = marksDistribution,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "পরীক্ষার সিলেবাস সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "সিলেবাস সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteExamSyllabusEntry(syllabusId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteExamSyllabusEntry(syllabusId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "সিলেবাস মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveNotice(
    noticeId: String?,
    title: String,
    body: String,
    category: String,
    noticeDate: String,
    pinned: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) নোটিশ যোগ বা সম্পাদনা করতে পারবেন।"
      return
    }
    val publisherName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: "প্রধান শিক্ষক"
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        repository.saveNotice(
          noticeId = noticeId,
          title = title,
          body = body,
          category = category,
          noticeDate = noticeDate,
          publishedByName = publisherName,
          pinned = pinned,
        )
      _isBusy.value = false
      result
        .onSuccess {
          _feedbackMessage.value = "নোটিশ প্রকাশিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নোটিশ সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteNotice(noticeId: String) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক নোটিশ মুছে ফেলতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteNotice(noticeId)
      _isBusy.value = false
      result
        .onSuccess { _feedbackMessage.value = "নোটিশ মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নোটিশ মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveHeadTeacherProfile(
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    messageBn: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) এই তথ্য সম্পাদনা করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveHeadTeacherProfile(
          name = name,
          designation = designation,
          subject = subject,
          phone = phone,
          email = email,
          photoBase64 = photoBase64,
          messageBn = messageBn,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "প্রধান শিক্ষকের তথ্য ও ছবি সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্রধান শিক্ষকের তথ্য সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun savePublicStaffProfile(
    staffId: String?,
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    displayOrder: Long,
    isHeadTeacher: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক (এডমিন) শিক্ষক ও কর্মচারীর তথ্য যোগ করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.savePublicStaffProfile(
          staffId = staffId,
          name = name,
          designation = designation,
          subject = subject,
          phone = phone,
          email = email,
          photoBase64 = photoBase64,
          displayOrder = displayOrder,
          isHeadTeacher = isHeadTeacher,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "শিক্ষক/কর্মচারীর প্রোফাইল সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্রোফাইল সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deletePublicStaffProfile(staffId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deletePublicStaffProfile(staffId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "প্রোফাইল তালিকা থেকে সরানো হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveLessonTopic(
    topicId: String?,
    schoolClass: String,
    lessonDate: String,
    periodNumber: Long,
    subject: String,
    lessonTitle: String,
    details: String,
    onSuccess: () -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক বা সহকারী শিক্ষক আজকের পাঠের শিরোনাম যোগ করতে পারবেন।"
      return
    }
    val teacherName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: emailLower.ifBlank { "শিক্ষক" }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveLessonTopic(
          topicId = topicId,
          schoolClass = schoolClass,
          lessonDate = lessonDate,
          periodNumber = periodNumber,
          subject = subject,
          lessonTitle = lessonTitle,
          details = details,
          teacherName = teacherName,
          teacherEmail = emailLower,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "আজকের ক্লাসের পাঠ শিরোনাম সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "পাঠের শিরোনাম সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteLessonTopic(topicId: String) {
    if (!userRole.value.isStaff) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteLessonTopic(topicId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "পাঠের শিরোনাম মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveGalleryPhoto(
    photoId: String?,
    title: String,
    category: String,
    caption: String,
    photoDate: String,
    imageBase64: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন ফটো গ্যালারীতে ছবি যোগ বা সম্পাদনা করতে পারবেন।"
      return
    }
    val uploader =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: "এডমিন"
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveGalleryPhoto(
          photoId = photoId,
          title = title,
          category = category,
          caption = caption,
          photoDate = photoDate,
          imageBase64 = imageBase64,
          uploadedByName = uploader,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "ছবি ফটো গ্যালারীতে সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ছবি সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteGalleryPhoto(photoId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteGalleryPhoto(photoId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "ছবি ফটো গ্যালারী থেকে মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ছবি মুছে ফেলা যায়নি।"
        }
    }
  }

  fun syncWebsiteStaffProfiles() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন শিক্ষক ও কর্মচারীদের তালিকা সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultPublicStaff(
          profiles = SchoolDefaultSeeds.DEFAULT_PUBLIC_STAFF_PROFILES,
          overwriteDetails = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultStaffSeeded()
          _feedbackMessage.value =
            "বিদ্যালয়ের ওয়েবসাইটের $count জন শিক্ষক ও কর্মচারীর তালিকা লাইভ সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "শিক্ষক তালিকা সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun syncPdfClassRoutines() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন মূল ক্লাস রুটিন সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultClassRoutines(
          slots = SchoolDefaultSeeds.DEFAULT_CLASS_ROUTINE_SLOTS,
          overwriteExisting = true,
          replacePrevious = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultRoutineSeeded()
          _feedbackMessage.value =
            "২০২৭ মূল ক্লাস রুটিনের $count টি পিরিয়ড লাইভ সিঙ্ক হয়েছে (পূর্বের রুটিন প্রতিস্থাপিত)।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ক্লাস রুটিন সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun syncAnnualExamRoutines() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন বার্ষিক পরীক্ষার রুটিন সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultExamRoutines(
          entries = SchoolDefaultSeeds.DEFAULT_ANNUAL_2026_EXAM_ROUTINES,
          overwriteExisting = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultExamRoutineSeeded()
          _feedbackMessage.value =
            "বার্ষিক পরীক্ষা ২০২৬-এর $count টি পরীক্ষার সময়সূচি লাইভ সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "পরীক্ষার রুটিন সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun syncNirbachoniExamRoutines() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন নির্বাচনী পরীক্ষার রুটিন সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultExamRoutines(
          entries = SchoolDefaultSeeds.DEFAULT_NIRBACHONI_EXAM_ROUTINES,
          overwriteExisting = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultNirbachoniExamRoutineSeeded()
          _feedbackMessage.value =
            "নির্বাচনী পরীক্ষা ২০২৬ (১০ম শ্রেণি)-এর $count টি পরীক্ষার সময়সূচি লাইভ সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নির্বাচনী পরীক্ষার রুটিন সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun syncSscCoachingRoutine() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক এসএসসি কোচিং রুটিন সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultSscCoachingRoutines(
          slots = SchoolDefaultSeeds.DEFAULT_SSC_COACHING_SLOTS,
          overwriteExisting = true,
          replacePrevious = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultSscCoachingSeeded()
          _feedbackMessage.value =
            "এসএসসি ২০২৭ অতিরিক্ত ক্লাস রুটিন ($count টি সেশন) লাইভ সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "এসএসসি কোচিং রুটিন সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveAppUpdateConfig(
    latestVersionCode: Long,
    latestVersionName: String,
    apkDownloadUrl: String,
    releaseNotesBn: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন অ্যাপ আপডেট তথ্য প্রকাশ করতে পারবেন।"
      return
    }
    val nextNonce = maxOf(appUpdateConfig.value.forceSyncNonce + 1L, System.currentTimeMillis() / 1000L)
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveAppUpdateConfig(
          latestVersionCode = latestVersionCode,
          latestVersionName = latestVersionName,
          apkDownloadUrl = apkDownloadUrl,
          releaseNotesBn = releaseNotesBn,
          forceSyncNonce = nextNonce,
        )
      _isBusy.value = false
      res
        .onSuccess {
          pinPreferences.saveLastHandledSyncNonce(nextNonce)
          _feedbackMessage.value = "নতুন অ্যাপ আপডেট ও সিঙ্ক নোটিশ সবার জন্য প্রকাশিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "আপডেট প্রকাশ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun checkForAppUpdateAndSync() {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.forceRefreshSchoolDataFromServer(includeAdminResources = userRole.value == UserRole.ADMIN)
      _isBusy.value = false
      pinPreferences.markUpdateCheckedNow()
      res
        .onSuccess { latestCfg ->
          val installedCode = BuildConfig.VERSION_CODE.toLong()
          if (latestCfg != null && latestCfg.latestVersionCode > installedCode) {
            _feedbackMessage.value =
              "নতুন ভার্সন v${latestCfg.latestVersionName} উপলব্ধ আছে! নিচ থেকে APK ডাউনলোড করুন।"
          } else {
            val latestName = latestCfg?.latestVersionName ?: BuildConfig.VERSION_NAME
            _feedbackMessage.value =
              "সকল রুটিন, শিক্ষক তালিকা, ফটো গ্যালারী ও নোটিশ সার্ভার থেকে সিঙ্ক হয়েছে (ভার্সন v$latestName)।"
          }
        }
        .onFailure { err ->
          _feedbackMessage.value =
            err.localizedMessage ?: "সার্ভারের সাথে আপডেট যাচাই করা যায়নি। ইন্টারনেট সংযোগ দেখুন।"
        }
    }
  }

  fun setPinLockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      pinPreferences.setPinLockEnabled(enabled)
      _feedbackMessage.value =
        if (enabled) "অ্যাপ লক পিন চালু করা হয়েছে।" else "অ্যাপ লক পিন বন্ধ করা হয়েছে।"
    }
  }

  fun setBiometricUnlockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      pinPreferences.setBiometricUnlockEnabled(enabled)
      _feedbackMessage.value =
        if (enabled) "ফিঙ্গারপ্রিন্ট / ডিভাইস স্ক্রিন-লক আনলক চালু হয়েছে।"
        else "ডিভাইস লক আনলক বন্ধ করা হয়েছে।"
    }
  }

  fun setScreenCaptureProtectionEnabled(enabled: Boolean) {
    viewModelScope.launch {
      pinPreferences.setScreenCaptureProtectionEnabled(enabled)
      _feedbackMessage.value =
        if (enabled) "স্ক্রিনশট ও স্ক্রিন রেকর্ডিং সুরক্ষা চালু করা হয়েছে।"
        else "স্ক্রিনশট সুরক্ষা বন্ধ করা হয়েছে।"
    }
  }

  suspend fun verifyStaffPin(enteredPin: String): PinVerifyResult =
    pinPreferences.verifyPin(enteredPin)

  fun resetPinLockout() {
    viewModelScope.launch { pinPreferences.resetPinLockout() }
  }

  fun changePin(
    oldPin: String,
    newPin: String,
    confirmPin: String,
    onComplete: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val result = pinPreferences.changePin(oldPin, newPin, confirmPin)
      result
        .onSuccess { msg -> onComplete(true, msg) }
        .onFailure { err -> onComplete(false, err.message ?: "পাসওয়ার্ড পরিবর্তন ব্যর্থ হয়েছে।") }
    }
  }

  fun buildAttendanceCsv(
    selectedClass: String,
    date: String,
    students: List<Student>,
    records: List<AttendanceRecord>,
  ): String {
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
    val recordByClass =
      records.filter { it.date == date }.associateBy { it.schoolClass }

    val sb = StringBuilder()
    sb.append('\uFEFF')
    sb.append("Class,Roll,Name,Attendance\n")
    filteredStudents.forEach { st ->
      val statusRaw = recordByClass[st.schoolClass]?.statuses?.get(st.id) ?: "Not marked"
      val row = listOf(st.schoolClass, st.roll, st.name, statusRaw)
      sb.append(row.joinToString(",") { cell -> SchoolWebsiteSecurity.sanitizeCsvCell(cell) })
      sb.append('\n')
    }
    return sb.toString()
  }

  fun savePaymentAccountsConfig(
    config: PaymentAccountsConfig,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন বিদ্যালয়ের ফি-র একাউন্ট নম্বর ও ফি-র হার পরিবর্তন করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.savePaymentAccountsConfig(config)
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "বিদ্যালয়ের পেমেন্ট একাউন্ট ও ফি-র হার সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "পেমেন্ট তথ্য সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun submitFeePayment(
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
    onSuccess: (FeePaymentRecord) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.submitFeePayment(
          payerEmail = emailLower,
          studentName = studentName,
          schoolClass = schoolClass,
          roll = roll,
          feeType = feeType,
          paymentMethod = paymentMethod,
          amountBdt = amountBdt,
          transactionId = transactionId,
          payerAccountRaw = payerAccountRaw,
          paymentDate = paymentDate,
          note = note,
        )
      _isBusy.value = false
      res
        .onSuccess { created ->
          _feedbackMessage.value = "ফি প্রদানের তথ্য জমা হয়েছে! রশিদ তালিকা থেকে PDF ডাউনলোড করুন।"
          onSuccess(created)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফি জমা ব্যর্থ হয়েছে।"
        }
    }
  }

  fun verifyOrRejectFeePayment(
    payment: FeePaymentRecord,
    newStatus: String,
    note: String = payment.note,
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন ফি পেমেন্ট যাচাই বা বাতিল করতে পারবেন।"
      return
    }
    val verifierName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.updateFeePaymentStatus(
          payment = payment,
          newStatus = newStatus,
          verifiedByName = verifierName,
          note = note,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value =
            if (newStatus == "verified") "ফি পেমেন্ট যাচাইকৃত হিসেবে অনুমোদিত হয়েছে।"
            else "ফি পেমেন্ট বাতিল করা হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "স্ট্যাটাস পরিবর্তন ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteFeePayment(paymentId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteFeePayment(paymentId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "ফি রেকর্ড মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveOnlineClass(
    sessionId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    teacherName: String,
    meetingUrl: String,
    scheduledDate: String,
    timeRange: String,
    liveNow: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন অনলাইন ভিডিও ক্লাস যোগ করতে পারবেন।"
      return
    }
    val resolvedTeacher =
      teacherName.trim().ifBlank {
        ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
          ?: currentUserName?.takeIf { it.isNotBlank() }
          ?: "শিক্ষক"
      }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveOnlineClass(
          sessionId = sessionId,
          schoolClass = schoolClass,
          subject = subject,
          title = title,
          teacherName = resolvedTeacher,
          teacherEmail = emailLower,
          meetingUrl = meetingUrl,
          scheduledDate = scheduledDate,
          timeRange = timeRange,
          liveNow = liveNow,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "অনলাইন ভিডিও ক্লাস সংরক্ষিত ও প্রকাশিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "অনলাইন ক্লাস সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteOnlineClass(sessionId: String) {
    if (!userRole.value.isStaff) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteOnlineClass(sessionId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "অনলাইন ক্লাস মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "অনলাইন ক্লাস মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveRecordedClass(
    videoId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    description: String,
    teacherName: String,
    videoUrl: String,
    thumbnailBase64: String,
    videoBase64: String,
    localFileRef: String,
    durationLabel: String,
    recordedDate: String,
    onSuccess: () -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন রেকর্ড ক্লাস ভিডিও আপলোড করতে পারবেন।"
      return
    }
    val resolvedTeacher =
      teacherName.trim().ifBlank {
        ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
          ?: currentUserName?.takeIf { it.isNotBlank() }
          ?: "শিক্ষক"
      }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveRecordedClass(
          videoId = videoId,
          schoolClass = schoolClass,
          subject = subject,
          title = title,
          description = description,
          teacherName = resolvedTeacher,
          teacherEmail = emailLower,
          videoUrl = videoUrl,
          thumbnailBase64 = thumbnailBase64,
          videoBase64 = videoBase64,
          localFileRef = localFileRef,
          durationLabel = durationLabel,
          recordedDate = recordedDate,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "রেকর্ড ক্লাস ভিডিও সংরক্ষিত হয়েছে — শিক্ষার্থীরা এখন দেখতে পারবেন।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "রেকর্ড ক্লাস ভিডিও আপলোড ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteRecordedClass(videoId: String) {
    if (!userRole.value.isStaff) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteRecordedClass(videoId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "রেকর্ড ক্লাস ভিডিও মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ভিডিও মুছে ফেলা যায়নি।"
        }
    }
  }

  fun syncSyllabi2026() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন ২০২৬–২০২৭ সিলেবাস লাইভ সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultExamSyllabi(
          entries = SchoolDefaultSeeds.DEFAULT_2026_2027_SYLLABI,
          overwriteExisting = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultSyllabusSeeded()
          _feedbackMessage.value = "২০২৬–২০২৭ শিক্ষাবর্ষের $count টি বিষয়ের সিলেবাস লাইভ সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "সিলেবাস সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveClassroomCamera(
    roomId: String?,
    roomNumber: String,
    roomName: String,
    schoolClass: String,
    cameraLabel: String,
    streamUrl: String,
    isOnline: Boolean,
    statusNote: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন রুম সিসি ক্যামেরা যুক্ত বা পরিবর্তন করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveClassroomCamera(
          roomId = roomId,
          roomNumber = roomNumber,
          roomName = roomName,
          schoolClass = schoolClass,
          cameraLabel = cameraLabel,
          streamUrl = streamUrl,
          isOnline = isOnline,
          statusNote = statusNote,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "কক্ষ সিসি ক্যামেরার তথ্য সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ক্যামেরার তথ্য সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteClassroomCamera(roomId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteClassroomCamera(roomId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "সিসি ক্যামেরা তালিকা থেকে মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ক্যামেরা মুছে ফেলা যায়নি।"
        }
    }
  }

  fun syncDefaultClassroomCameras() {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন রুম সিসি ক্যামেরা সিঙ্ক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.seedDefaultClassroomCameras(
          cameras = SchoolDefaultSeeds.DEFAULT_CLASSROOM_CAMERAS,
          overwriteExisting = true,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          pinPreferences.markDefaultCamerasSeeded()
          _feedbackMessage.value = "$count টি কক্ষের সিসি ক্যামেরা প্রোফাইল সিঙ্ক হয়েছে।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "সিসি ক্যামেরা সিঙ্ক ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveLetterheadDocument(
    docId: String?,
    templateType: String,
    referenceNo: String,
    docDate: String,
    title: String,
    recipient: String,
    bodyText: String,
    tableEncoded: String,
    includeTable: Boolean,
    onSuccess: (String) -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন অফিশিয়াল প্যাড নথি সংরক্ষণ করতে পারবেন।"
      return
    }
    val creator =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveLetterheadDocument(
          docId = docId,
          templateType = templateType,
          referenceNo = referenceNo,
          docDate = docDate,
          title = title,
          recipient = recipient,
          bodyText = bodyText,
          tableEncoded = tableEncoded,
          includeTable = includeTable,
          creatorName = creator,
          creatorEmail = emailLower,
        )
      _isBusy.value = false
      res
        .onSuccess { savedId ->
          _feedbackMessage.value = "বিদ্যালয়ের প্যাড নথি নিরাপদভাবে সংরক্ষিত হয়েছে।"
          onSuccess(savedId)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্যাড নথি সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteLetterheadDocument(docId: String) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন সংরক্ষিত প্যাড নথি মুছতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteLetterheadDocument(docId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "প্যাড নথি মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নথি মুছে ফেলা যায়নি।"
        }
    }
  }

  fun clearAiQuestionState() {
    _aiQuestionGenState.value = null
  }

  fun generateAiQuestions(
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    targetType: String,
    topic: String,
    count: Int,
  ) {
    if (!userRole.value.isStaff) {
      _aiQuestionGenState.value = UiState.Error("শুধু শিক্ষক বা এডমিন স্বয়ংক্রিয় AI প্রশ্ন তৈরি করতে পারবেন।")
      return
    }
    viewModelScope.launch {
      _aiQuestionGenState.value = UiState.Loading
      val res = aiQuestionRepository.generateQuestions(
        subject = subject,
        className = className,
        difficulty = difficulty,
        targetType = targetType,
        topic = topic,
        count = count,
      )
      res
        .onSuccess { generated ->
          _aiQuestionGenState.value = UiState.Success(generated)
          _feedbackMessage.value = "$subject (${difficulty.labelBn} মান) এর ${QuestionBuilderDefaults.toBanglaDigits(generated.size)}টি প্রশ্ন তৈরি হয়েছে।"
        }
        .onFailure { err ->
          _aiQuestionGenState.value = UiState.Error(err.localizedMessage ?: "AI প্রশ্ন তৈরি করা যায়নি।")
        }
    }
  }

  fun extractAiQuestionsFromUri(
    imageUri: Uri,
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    targetType: String,
  ) {
    if (!userRole.value.isStaff) {
      _aiQuestionGenState.value = UiState.Error("শুধু শিক্ষক বা এডমিন ছবি থেকে AI প্রশ্ন তৈরি করতে পারবেন।")
      return
    }
    viewModelScope.launch {
      _aiQuestionGenState.value = UiState.Loading
      val res = aiQuestionRepository.extractQuestionsFromUri(
        context = appContext,
        imageUri = imageUri,
        subject = subject,
        className = className,
        difficulty = difficulty,
        targetType = targetType,
      )
      res
        .onSuccess { extracted ->
          _aiQuestionGenState.value = UiState.Success(extracted)
          _feedbackMessage.value = "ছবি থেকে ${QuestionBuilderDefaults.toBanglaDigits(extracted.size)}টি প্রশ্ন তৈরি হয়ে যুক্ত হয়েছে।"
        }
        .onFailure { err ->
          _aiQuestionGenState.value = UiState.Error(err.localizedMessage ?: "ছবি বিশ্লেষণ করে প্রশ্ন তৈরি ব্যর্থ হয়েছে।")
        }
    }
  }

  fun generateAiQuestionsForWorkflow(
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    targetType: String,
    topic: String,
    count: Int,
    onResult: (Result<List<BuiltQuestion>>) -> Unit,
  ) {
    if (!userRole.value.isStaff) {
      val msg = "শুধু শিক্ষক বা এডমিন স্বয়ংক্রিয় AI প্রশ্ন তৈরি করতে পারবেন।"
      _aiQuestionGenState.value = UiState.Error(msg)
      onResult(Result.failure(IllegalStateException(msg)))
      return
    }
    viewModelScope.launch {
      _aiQuestionGenState.value = UiState.Loading
      val res = aiQuestionRepository.generateQuestions(
        subject = subject,
        className = className,
        difficulty = difficulty,
        targetType = targetType,
        topic = topic,
        count = count.coerceIn(1, 30),
      )
      res
        .onSuccess { generated ->
          _aiQuestionGenState.value = null
          _feedbackMessage.value = "$subject (${difficulty.labelBn} মান) এর ${QuestionBuilderDefaults.toBanglaDigits(generated.size)}টি প্রশ্ন তৈরি হয়েছে।"
        }
        .onFailure { err ->
          val msg = err.localizedMessage ?: "AI প্রশ্ন তৈরি করা যায়নি।"
          _aiQuestionGenState.value = UiState.Error(msg)
          _feedbackMessage.value = msg
        }
      onResult(res)
    }
  }

  fun generateAiQuestionsForLiveQuiz(
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    topic: String,
    count: Int,
    onResult: (Result<List<BuiltQuestion>>) -> Unit,
  ) {
    if (!userRole.value.isStaff) {
      val msg = "শুধু শিক্ষক বা এডমিন AI দিয়ে লাইভ পরীক্ষার প্রশ্ন তৈরি করতে পারবেন।"
      _feedbackMessage.value = msg
      onResult(Result.failure(IllegalStateException(msg)))
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = aiQuestionRepository.generateQuestions(
        subject = subject,
        className = className,
        difficulty = difficulty,
        targetType = "mcq",
        topic = topic,
        count = count.coerceIn(1, 30),
      )
      _isBusy.value = false
      val finalResult = res.mapCatching { generated ->
        val mcqs = generated.filter { it.type == QuestionType.MCQ }
        if (mcqs.isEmpty()) {
          throw IllegalStateException("সঠিক MCQ প্রশ্ন তৈরি হয়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
        }
        mcqs
      }
      finalResult
        .onSuccess { mcqs ->
          _feedbackMessage.value = "লাইভ পরীক্ষার জন্য ${QuestionBuilderDefaults.toBanglaDigits(mcqs.size)}টি MCQ প্রস্তুত হয়েছে!"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "AI দিয়ে MCQ প্রশ্ন তৈরি করা যায়নি।"
        }
      onResult(finalResult)
    }
  }

  fun saveExamRoutineInstructions(
    routineInstructions: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন পরীক্ষার রুটিনের নির্দেশিকা পরিবর্তন করতে পারবেন।"
      return
    }
    val currentAdmit = examInstructionsConfig.value.admitInstructions
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveExamInstructionsConfig(
        routineInstructions = routineInstructions,
        admitInstructions = currentAdmit,
      )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "পরীক্ষার রুটিনের নির্দেশিকা সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নির্দেশিকা সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveAdmitCardInstructions(
    admitInstructions: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু এডমিন প্রবেশপত্রের নির্দেশিকা পরিবর্তন করতে পারবেন।"
      return
    }
    val currentRoutine = examInstructionsConfig.value.routineInstructions
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveExamInstructionsConfig(
        routineInstructions = currentRoutine,
        admitInstructions = admitInstructions,
      )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "প্রবেশপত্রের নির্দেশিকা সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্রবেশপত্রের নির্দেশিকা সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun resetExamInstructions(
    routine: Boolean,
    admit: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) return
    val current = examInstructionsConfig.value
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveExamInstructionsConfig(
        routineInstructions = if (routine) "" else current.routineInstructions,
        admitInstructions = if (admit) "" else current.admitInstructions,
      )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "নির্দেশিকা পূর্বনির্ধারিত (Default) অবস্থায় ফিরিয়ে আনা হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "রিসেট ব্যর্থ হয়েছে।"
        }
    }
  }

  fun saveChapterNote(
    noteId: String?,
    schoolClass: String,
    subject: String,
    noteDate: String,
    chapterTitle: String,
    noteContent: String,
    attachmentName: String,
    attachmentMime: String,
    attachmentBase64: String,
    onSuccess: () -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন অধ্যায়ভিত্তিক নোট আপলোড করতে পারবেন।"
      return
    }
    val teacherName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: "শিক্ষক"
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveChapterNote(
        noteId = noteId,
        schoolClass = schoolClass,
        subject = subject,
        noteDate = noteDate,
        chapterTitle = chapterTitle,
        noteContent = noteContent,
        attachmentName = attachmentName,
        attachmentMime = attachmentMime,
        attachmentBase64 = attachmentBase64,
        teacherName = teacherName,
        teacherEmail = emailLower,
      )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "অধ্যায় নোট সফলভাবে সংরক্ষিত ও প্রকাশিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "অধ্যায় নোট সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteChapterNote(noteId: String) {
    if (!userRole.value.isStaff) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteChapterNote(noteId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "অধ্যায় নোট মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "অধ্যায় নোট মুছে ফেলা যায়নি।"
        }
    }
  }

  fun clearTopicAiAnswer() {
    _topicAiAnswerState.value = null
  }

  fun askAiForTopicAnswer(
    className: String,
    subject: String,
    topicTitle: String,
    details: String = "",
  ) {
    viewModelScope.launch {
      _topicAiAnswerState.value = UiState.Loading
      val res = aiQuestionRepository.answerAcademicTopic(
        className = className,
        subject = subject,
        topicTitle = topicTitle,
        details = details,
      )
      res
        .onSuccess { answer ->
          _topicAiAnswerState.value = UiState.Success(answer)
        }
        .onFailure { err ->
          _topicAiAnswerState.value = UiState.Error(err.localizedMessage ?: "AI থেকে উত্তর আনা যায়নি।")
        }
    }
  }

  fun saveLiveQuizSession(
    sessionId: String?,
    roomCode: String,
    subjectLine: String,
    topic: String,
    durationMinutes: Long,
    boardNote: String,
    active: Boolean,
    questionsJson: String,
    onSuccess: (String) -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন লাইভ ক্লাস কুইজ পরিচালনা করতে পারবেন।"
      return
    }
    val teacherName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveLiveQuizSession(
        sessionId = sessionId,
        roomCode = roomCode,
        subjectLine = subjectLine,
        topic = topic,
        durationMinutes = durationMinutes,
        boardNote = boardNote,
        active = active,
        questionsJson = questionsJson,
        teacherName = teacherName,
        teacherEmail = emailLower,
      )
      _isBusy.value = false
      res
        .onSuccess { savedId ->
          _feedbackMessage.value = "লাইভ ক্লাস ও প্রশ্নপত্র ক্লাউডে প্রকাশিত হয়েছে।"
          onSuccess(savedId)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "লাইভ সেশন সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun submitLiveQuizAttempt(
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
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.submitLiveQuizAttempt(
        sessionId = sessionId,
        roomCode = roomCode,
        studentName = studentName,
        roll = roll,
        schoolClass = schoolClass,
        score = score,
        total = total,
        percentage = percentage,
        grade = grade,
        answersJson = answersJson,
        submittedByEmail = emailLower,
      )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "উত্তরপত্র জমা হয়েছে এবং তাৎক্ষণিক ফলাফল তৈরি হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফলাফল সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun resetLiveQuizSubmissions(sessionId: String) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন লাইভ ফলাফল রিসেট করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.clearLiveQuizSubmissionsForSession(sessionId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "লাইভ ফলাফল তালিকা রিসেট করা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "ফলাফল রিসেট করা যায়নি।"
        }
    }
  }

  fun saveQuestionPaper(
    paperId: String?,
    title: String,
    schoolClass: String,
    subject: String,
    examName: String,
    fullMarks: String,
    timeLabel: String,
    questionsJson: String,
    onSuccess: (String) -> Unit = {},
  ) {
    if (!userRole.value.isStaff) {
      _feedbackMessage.value = "শুধু শিক্ষক বা এডমিন প্রশ্নপত্র সংরক্ষণ করতে পারবেন।"
      return
    }
    val creator =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveQuestionPaper(
        paperId = paperId,
        title = title,
        schoolClass = schoolClass,
        subject = subject,
        examName = examName,
        fullMarks = fullMarks,
        timeLabel = timeLabel,
        questionsJson = questionsJson,
        creatorName = creator,
        creatorEmail = emailLower,
      )
      _isBusy.value = false
      res
        .onSuccess { id ->
          _feedbackMessage.value = "প্রশ্নপত্র ক্লাউডে নিরাপদভাবে সংরক্ষিত হয়েছে।"
          onSuccess(id)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্রশ্নপত্র সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteQuestionPaper(paperId: String) {
    if (!userRole.value.isStaff) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteQuestionPaper(paperId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "সংরক্ষিত প্রশ্নপত্র মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "প্রশ্নপত্র মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveTeacherSubjectAssignment(
    teacherEmail: String,
    teacherName: String,
    schoolClass: String,
    subjectKey: String,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক বিষয়ের দায়িত্ব বরাদ্দ করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveTeacherAssignment(
          teacherEmail = teacherEmail,
          teacherName = teacherName,
          schoolClass = schoolClass,
          subjectKey = subjectKey,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "শিক্ষকের শ্রেণি ও বিষয় বরাদ্দ সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "বিষয় বরাদ্দ সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun deleteTeacherSubjectAssignment(assignmentId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteTeacherAssignment(assignmentId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "বিষয় বরাদ্দ তালিকা থেকে মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "বরাদ্দ মুছে ফেলা যায়নি।"
        }
    }
  }

  fun saveSubjectMarksSheet(
    schoolClass: String,
    examType: String,
    subjectKey: String,
    entries: List<SubjectStudentMarkEntry>,
    lockSheet: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    val role = userRole.value
    if (!role.isStaff) {
      _feedbackMessage.value = "শুধু অনুমোদিত শিক্ষক বা প্রধান শিক্ষক নম্বর এন্ট্রি করতে পারবেন।"
      return
    }
    if (role == UserRole.TEACHER) {
      val allowed =
        authorizedTeacherSubjects.value.any {
          it.schoolClass == schoolClass && it.subjectKey == subjectKey
        }
      if (!allowed) {
        _feedbackMessage.value = "আপনার প্রোফাইলে এই শ্রেণি ও বিষয় বরাদ্দ নেই।"
        return
      }
    }
    val teacherName =
      ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
        ?: currentUserName?.takeIf { it.isNotBlank() }
        ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN

    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.saveSubjectMarksSheet(
          schoolClass = schoolClass,
          examType = examType,
          subjectKey = subjectKey,
          teacherEmail = emailLower,
          teacherName = teacherName,
          callerEmailLower = emailLower,
          entries = entries,
          locked = lockSheet,
          isAdmin = role == UserRole.ADMIN,
        )
      _isBusy.value = false
      res
        .onSuccess { sheet ->
          val clsDisplay = SchoolFormatters.formatClassLabel(sheet.schoolClass)
          _feedbackMessage.value =
            if (sheet.locked) "${sheet.subjectName} ($clsDisplay) সংরক্ষণ ও লক সম্পন্ন হয়েছে (${sheet.entryCount} জন)।"
            else "${sheet.subjectName} ($clsDisplay) খসড়া হিসেবে সংরক্ষিত হয়েছে (${sheet.entryCount} জন)।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "বিষয়ভিত্তিক নম্বর সংরক্ষণ ব্যর্থ হয়েছে।"
        }
    }
  }

  fun setSubjectMarksSheetLocked(sheetId: String, locked: Boolean) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক লক বা আনলক করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.setSubjectMarksSheetLocked(sheetId, locked, emailLower)
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value =
            if (locked) "নম্বরপত্রটি পুনরায় লক করা হয়েছে।" else "নম্বরপত্রটি আনলক করা হয়েছে; শিক্ষক এখন সম্পাদনা করতে পারবেন।"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "লক অবস্থা পরিবর্তন করা যায়নি।"
        }
    }
  }

  fun deleteSubjectMarksSheet(sheetId: String) {
    if (userRole.value != UserRole.ADMIN) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteSubjectMarksSheet(sheetId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = "বিষয়ভিত্তিক নম্বরপত্র মুছে ফেলা হয়েছে।" }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "নম্বরপত্র মুছে ফেলা যায়নি।"
        }
    }
  }

  fun mergeSubjectMarksSheetToExamResults(
    sheet: SubjectMarksSheet,
    publishToPortal: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (userRole.value != UserRole.ADMIN) {
      _feedbackMessage.value = "শুধু প্রধান শিক্ষক চূড়ান্ত ফলাফলে নম্বর সমন্বয় করতে পারবেন।"
      return
    }
    val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
    val results = (resultsState.value as? UiState.Success)?.data.orEmpty()
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.mergeSubjectMarksSheetToExamResults(
          sheet = sheet,
          students = students,
          existingResults = results,
          publishToPortal = publishToPortal,
        )
      _isBusy.value = false
      res
        .onSuccess { count ->
          val clsDisplay = SchoolFormatters.formatClassLabel(sheet.schoolClass)
          _feedbackMessage.value =
            "${sheet.subjectName} ($clsDisplay) থেকে $count জন শিক্ষার্থীর মূল ফলাফলে নম্বর যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "মূল ফলাফলে সমন্বয় ব্যর্থ হয়েছে।"
        }
    }
  }

  fun exportSubjectMarksCsv(
    schoolClass: String,
    examType: String,
    subjectKey: String,
    subjectName: String,
    entries: List<SubjectStudentMarkEntry>,
  ) {
    val maxTotal = SchoolFormatters.subjectMaxTotal(schoolClass, subjectKey)
    val sorted =
      entries.sortedWith(
        compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll })
      )
    val sb = StringBuilder()
    sb.append('\uFEFF')
    sb.append("Class,Exam,Subject,Roll,Student Name,CQ,MCQ,Practical,Total,MaxTotal,Grade\n")
    sorted.forEach { e ->
      val row =
        listOf(
          schoolClass,
          examType,
          subjectName,
          e.roll,
          e.name,
          e.cq.toString(),
          e.mcq.toString(),
          e.practical.toString(),
          e.total.toString(),
          maxTotal.toString(),
          e.grade,
        )
      sb.append(row.joinToString(",") { SchoolWebsiteSecurity.sanitizeCsvCell(it) })
      sb.append('\n')
    }
    val fileName =
      "uttargram_marks_${SchoolFormatters.classToDocKey(schoolClass)}_${SchoolFormatters.examToDocKey(examType)}_${subjectKey}.csv"
    val csvBytes = sb.toString().toByteArray(Charsets.UTF_8)
    viewModelScope.launch {
      runCatching {
        val exported = FileSaveHelper.saveExportedFile(appContext, fileName, "text/csv", csvBytes)
        runCatching {
          appContext.startActivity(
            FileSaveHelper.shareFileIntent(exported).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
        "CSV সেভ হয়েছে: ${exported.savedLocationLabel}"
      }
        .onSuccess { _feedbackMessage.value = it }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "CSV সংরক্ষণ ব্যর্থ হয়েছে।" }
    }
  }

  fun exportSubjectMarksBackupJson(sheets: List<SubjectMarksSheet>) {
    if (sheets.isEmpty()) {
      _feedbackMessage.value = "ব্যাকআপ নেওয়ার মতো কোনো নম্বরপত্র পাওয়া যায়নি।"
      return
    }
    val arr = JSONArray()
    sheets.forEach { sheet ->
      val entriesArr = JSONArray()
      sheet.entries.values
        .sortedWith(compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll }))
        .forEach { e ->
          entriesArr.put(
            JSONObject().apply {
              put("studentId", e.studentId)
              put("roll", e.roll)
              put("name", e.name)
              put("cq", e.cq)
              put("mcq", e.mcq)
              put("practical", e.practical)
              put("total", e.total)
              put("grade", e.grade)
            }
          )
        }
      arr.put(
        JSONObject().apply {
          put("id", sheet.id)
          put("schoolClass", sheet.schoolClass)
          put("examType", sheet.examType)
          put("subjectKey", sheet.subjectKey)
          put("subjectName", sheet.subjectName)
          put("teacherEmail", sheet.teacherEmail)
          put("teacherName", sheet.teacherName)
          put("locked", sheet.locked)
          put("maxTotal", sheet.maxTotal)
          put("resultDate", sheet.resultDate)
          put("entries", entriesArr)
        }
      )
    }
    val payload =
      JSONObject().apply {
        put("app", "UttargramSchoolMarksBackup")
        put("exportedAt", SchoolFormatters.todayIsoDate())
        put("sheets", arr)
      }.toString(2)

    val fileName = "uttargram_marks_backup_${SchoolFormatters.todayIsoDate()}.json"
    val jsonBytes = payload.toByteArray(Charsets.UTF_8)
    viewModelScope.launch {
      runCatching {
        val exported = FileSaveHelper.saveExportedFile(appContext, fileName, "application/json", jsonBytes)
        runCatching {
          appContext.startActivity(
            FileSaveHelper.shareFileIntent(exported).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
        "JSON ব্যাকআপ সেভ হয়েছে: ${exported.savedLocationLabel}"
      }
        .onSuccess { _feedbackMessage.value = it }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "JSON ব্যাকআপ সংরক্ষণ ব্যর্থ হয়েছে।" }
    }
  }

  fun importSubjectMarksBackupJson(uri: Uri) {
    val role = userRole.value
    if (!role.isStaff) {
      _feedbackMessage.value = "শুধু অনুমোদিত শিক্ষক বা এডমিন ব্যাকআপ রিস্টোর করতে পারবেন।"
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      var restoredCount = 0
      var skippedCount = 0
      runCatching {
        val raw =
          appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalArgumentException("ফাইল পড়া যায়নি।")
        val root = JSONObject(raw)
        val arr = root.optJSONArray("sheets") ?: JSONArray()
        val allowed = authorizedTeacherSubjects.value
        val teacherName =
          ownStaffMember.value?.name?.takeIf { it.isNotBlank() }
            ?: currentUserName?.takeIf { it.isNotBlank() }
            ?: SchoolOfficialInfo.APP_CREATOR_NAME_BN

        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val cls = obj.optString("schoolClass")
          val exam = obj.optString("examType")
          val subKey = obj.optString("subjectKey")
          if (role == UserRole.TEACHER && allowed.none { it.schoolClass == cls && it.subjectKey == subKey }) {
            skippedCount++
            continue
          }
          val entriesArr = obj.optJSONArray("entries") ?: continue
          val parsedEntries =
            buildList {
              for (j in 0 until entriesArr.length()) {
                val e = entriesArr.optJSONObject(j) ?: continue
                add(
                  SubjectStudentMarkEntry(
                    studentId = e.optString("studentId"),
                    roll = e.optString("roll"),
                    name = e.optString("name"),
                    cq = e.optLong("cq", 0L),
                    mcq = e.optLong("mcq", 0L),
                    practical = e.optLong("practical", 0L),
                    total = e.optLong("total", 0L),
                    grade = e.optString("grade", "F"),
                  )
                )
              }
            }
          if (parsedEntries.isNotEmpty()) {
            val res =
              repository.saveSubjectMarksSheet(
                schoolClass = cls,
                examType = exam,
                subjectKey = subKey,
                teacherEmail = if (role == UserRole.ADMIN) obj.optString("teacherEmail").ifBlank { emailLower } else emailLower,
                teacherName = obj.optString("teacherName").ifBlank { teacherName },
                callerEmailLower = emailLower,
                entries = parsedEntries,
                locked = false,
                isAdmin = role == UserRole.ADMIN,
              )
            if (res.isSuccess) restoredCount++ else skippedCount++
          }
        }
      }.onSuccess {
        _feedbackMessage.value =
          "JSON ব্যাকআপ রিস্টোর সম্পন্ন: $restoredCount টি নম্বরপত্র যুক্ত হয়েছে" +
            if (skippedCount > 0) " ($skippedCount টি অনুমোদন/লক সীমায় বাদ পড়েছে)।" else "।"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "JSON ব্যাকআপ ফাইল পড়া যায়নি।"
      }
      _isBusy.value = false
    }
  }

  private fun normalizeTeacherMatchName(raw: String): String =
    raw.trim()
      .lowercase()
      .replace("মোঃ", "")
      .replace("মোহাঃ", "")
      .replace("মোছাঃ", "")
      .replace("মো.", "")
      .replace("ড.", "")
      .replace(Regex("[.\\s]+"), "")

  private fun matchSubjectDefsForRoutineLabel(label: String): List<SchoolSubjectDef> {
    val clean = label.trim()
    if (clean.isEmpty()) return emptyList()
    val matched = mutableListOf<SchoolSubjectDef>()
    fun addKey(key: String) {
      SCHOOL_SUBJECTS.firstOrNull { it.key == key }?.let { if (it !in matched) matched.add(it) }
    }
    if (clean.contains("বাংলা ১")) addKey("bangla_1")
    if (clean.contains("বাংলা ২")) addKey("bangla_2")
    if (clean.contains("বাংলা") && !clean.contains("বাংলা ১") && !clean.contains("বাংলা ২") && !clean.contains("বাংলাদেশ")) {
      addKey("bangla_1")
      addKey("bangla_2")
    }
    if (clean.contains("ইংরেজি ১")) addKey("english_1")
    if (clean.contains("ইংরেজি ২")) addKey("english_2")
    if (clean.contains("ইংরেজি") && !clean.contains("ইংরেজি ১") && !clean.contains("ইংরেজি ২")) {
      addKey("english_1")
      addKey("english_2")
    }
    if (clean.contains("উচ্চতর গণিত")) addKey("higher_math")
    if (clean.contains("গণিত") && !clean.contains("উচ্চতর গণিত")) addKey("math")
    if (clean.contains("পদার্থ")) addKey("physics")
    if (clean.contains("রসায়ন") || clean.contains("রসায়ন")) addKey("chemistry")
    if (clean.contains("জীব")) addKey("biology")
    if (clean.contains("বিজ্ঞান") && !clean.contains("পদার্থ") && !clean.contains("তথ্য")) addKey("science")
    if (clean.contains("বিশ্বপরিচ") || clean.contains("বা. ও বিশ্ব") || clean.contains("বাংঃবিঃ")) addKey("bgs")
    if (clean.contains("ধর্ম")) addKey("religion")
    if (clean.contains("আইসিটি") || clean.contains("তথ্য")) addKey("ict")
    if (clean.contains("কৃষি") || clean.contains("গার্হস্থ্য")) addKey("agriculture")
    if (clean.contains("ক্যারিয়ার") || clean.contains("ক্যারিয়ার")) addKey("career_education")
    if (clean.contains("শারীরিক")) addKey("physical_education")
    return matched
  }

  private companion object {
    const val TAG = "SchoolVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
