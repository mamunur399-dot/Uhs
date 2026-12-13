package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AdmissionApplication
import com.example.data.AppUpdateConfig
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.ClassRoutineSlot
import com.example.data.ConsecutiveAbsenceAlert
import com.example.data.DAYS_OF_WEEK
import com.example.data.DashboardNoticeCategory
import com.example.data.DashboardNoticeItem
import com.example.data.DashboardNotificationConfig
import com.example.data.ExamInstructionsConfig
import com.example.data.ExamRoutineEntry
import com.example.data.ExamSyllabusEntry
import com.example.data.GalleryPhoto
import com.example.data.HeadTeacherProfile
import com.example.data.LiveRoutineSnapshot
import com.example.data.SCHOOL_CLASSES
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.data.SchoolNotice
import com.example.data.Student
import com.example.data.UserRole
import com.example.notifications.SchoolNotificationHelper
import com.example.security.SchoolOfficialInfo
import com.example.ui.GuardianSearchState
import com.example.ui.UiState
import com.example.ui.components.CallGuardianIconButton
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.SchoolOfficialLogoImage
import com.example.ui.components.SchoolSocialContactsRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.components.launchGuardianDialer
import com.example.ui.components.openSchoolGmail
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper

@Composable
fun DashboardScreen(
  userRole: UserRole,
  userEmail: String? = null,
  studentsState: UiState<List<Student>>,
  attendanceState: UiState<List<AttendanceRecord>>,
  applicationsState: UiState<List<AdmissionApplication>>,
  noticesState: UiState<List<SchoolNotice>> = UiState.Loading,
  classRoutinesState: UiState<List<ClassRoutineSlot>>,
  examRoutinesState: UiState<List<ExamRoutineEntry>>,
  examSyllabiState: UiState<List<ExamSyllabusEntry>>,
  consecutiveAbsenceAlerts: List<ConsecutiveAbsenceAlert> = emptyList(),
  todayTeacherClasses: List<ClassRoutineSlot> = emptyList(),
  guardianSearchState: GuardianSearchState = GuardianSearchState.Idle,
  savedGuardianQuery: String = "",
  savedGuardianClass: String = "all",
  headTeacherProfile: HeadTeacherProfile = HeadTeacherProfile(),
  liveRoutineSnapshot: LiveRoutineSnapshot = LiveRoutineSnapshot(
    dayOfWeekBn = SchoolFormatters.todayDayOfWeekBn(),
    activeNow = emptyList(),
    upcomingNext = emptyList(),
    todayAllCount = 0,
  ),
  galleryPhotosState: UiState<List<GalleryPhoto>> = UiState.Loading,
  appUpdateConfig: AppUpdateConfig = AppUpdateConfig(),
  examInstructionsConfig: ExamInstructionsConfig = ExamInstructionsConfig(),
  dashboardNotificationConfig: DashboardNotificationConfig = DashboardNotificationConfig(),
  dashboardNoticeItems: List<DashboardNoticeItem> = emptyList(),
  onToggleDashboardNotifications: (Boolean) -> Unit = {},
  onMoveDashboardNoticeUp: (String) -> Unit = {},
  onMoveDashboardNoticeDown: (String) -> Unit = {},
  onDismissDashboardNotice: (String) -> Unit = {},
  onRestoreDashboardNotifications: () -> Unit = {},
  onSearchGuardianChild: (String, String?, String) -> Unit = { _, _, _ -> },
  onRefreshGuardianChild: () -> Unit = {},
  onClearSavedGuardianChild: () -> Unit = {},
  onNavigateToAttendance: () -> Unit,
  onNavigateToAdmission: () -> Unit,
  onNavigateToNotices: () -> Unit = {},
  onNavigateToAcademicsTab: (Int) -> Unit = {},
  onNavigateToExamRoutine: (schoolClass: String, examType: String) -> Unit = { _, _ -> },
  onNavigateToGuardianLookup: () -> Unit = {},
  onNavigateToStaffDirectory: () -> Unit = {},
  onNavigateToGallery: () -> Unit = {},
  onNavigateToFees: () -> Unit = {},
  onNavigateToAgeCalculator: () -> Unit = {},
  onNavigateToWebsite: (String) -> Unit = {},
  onNavigateToOnlineClasses: () -> Unit = {},
  onNavigateToCctvMonitor: () -> Unit = {},
  onNavigateToLetterheadPad: () -> Unit = {},
  onNavigateToQuestionBuilder: () -> Unit = {},
  onNavigateToQuestionBuilderMode: (String) -> Unit = { _ -> onNavigateToQuestionBuilder() },
  onCheckForUpdateAndSync: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onPreviewFloatingPeriodAlert: () -> Unit = {},
  onFeedback: (String) -> Unit = {},
) {
  var selectedDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  val schoolColors = LocalSchoolColors.current
  val context = LocalContext.current
  var hasNotifPermission by remember {
    mutableStateOf(SchoolNotificationHelper.hasNotificationPermission(context))
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted || SchoolNotificationHelper.hasNotificationPermission(context)
    }

  val classRoutines = (classRoutinesState as? UiState.Success)?.data ?: emptyList()
  val exams = (examRoutinesState as? UiState.Success)?.data ?: emptyList()
  val syllabi = (examSyllabiState as? UiState.Success)?.data ?: emptyList()
  val notices = (noticesState as? UiState.Success)?.data ?: emptyList()
  val todayIso = remember { SchoolFormatters.todayIsoDate() }
  val annualAndUpcomingExams =
    remember(exams, todayIso) {
      val upcoming = exams.filter { it.examDate >= todayIso }.sortedBy { it.examDate }
      if (upcoming.isNotEmpty()) upcoming else exams.sortedBy { it.examDate }
    }
  val recentSyllabi =
    remember(syllabi) {
      syllabi.sortedByDescending { it.updatedAt?.seconds ?: 0L }.take(3)
    }
  val topNotices =
    remember(notices) {
      notices.take(3)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dashboard_lazy_column"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      // Hero Banner Card with Active Role Badge
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
              Brush.linearGradient(
                listOf(schoolColors.navyBannerStart, schoolColors.navyBannerEnd)
              )
            )
            .padding(20.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SchoolOfficialLogoImage(modifier = Modifier.size(54.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = SchoolOfficialInfo.NAME_BN,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${SchoolOfficialInfo.ADDRESS_BN} • EIIN: ${SchoolOfficialInfo.EIIN_BN}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.18f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("dashboard_role_badge"),
          ) {
            Text(
              text = "ভূমিকা: ${userRole.labelBn}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (userRole.canMarkAttendance) {
              Button(
                onClick = onNavigateToAttendance,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_attendance_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("হাজিরা নিন", maxLines = 1)
              }
            } else {
              Button(
                onClick = onNavigateToGuardianLookup,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_guardian_primary_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("সন্তানের তথ্য", maxLines = 1)
              }
            }
            FilledTonalButton(
              onClick = onNavigateToAdmission,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("quick_admission_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("ভর্তি ফরম", maxLines = 1)
            }
          }
        }
      }
    }

    // Official School Campus Photo Card + Facebook / Gmail / Website links
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("dashboard_campus_photo_card"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
            Image(
              painter = painterResource(id = R.drawable.school_campus_photo),
              contentDescription = stringResource(R.string.cd_school_campus),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                    )
                  )
            )
            Column(
              modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = SchoolOfficialInfo.NAME_BN,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text = "স্থাপিত: ১৯৪২ • ${SchoolOfficialInfo.ADDRESS_BN} • EIIN ${SchoolOfficialInfo.EIIN_BN}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SchoolSocialContactsRow(
              onFeedback = onFeedback,
              onOpenWebsite = { onNavigateToWebsite(SchoolOfficialInfo.WEBSITE_BASE_URL) },
              onOpenBoardWebsite = { onNavigateToWebsite(SchoolOfficialInfo.RAJSHAHI_BOARD_URL) },
            )
          }
        }
      }
    }

    // Interactive Dashboard Notification Center (SSC Extra Coaching 10:00 + 6-10 Live Routine 10:15 + Notices)
    item {
      DashboardNotificationsCenterCard(
        config = dashboardNotificationConfig,
        items = dashboardNoticeItems,
        onToggleEnabled = onToggleDashboardNotifications,
        onMoveUp = onMoveDashboardNoticeUp,
        onMoveDown = onMoveDashboardNoticeDown,
        onDismiss = onDismissDashboardNotice,
        onRestoreDismissed = onRestoreDashboardNotifications,
        onOpenItem = { item ->
          when (item.category) {
            DashboardNoticeCategory.COACHING -> onNavigateToAcademicsTab(4)
            DashboardNoticeCategory.REGULAR_CLASS -> onNavigateToAcademicsTab(0)
            DashboardNoticeCategory.NOTICE -> onNavigateToNotices()
          }
        },
      )
    }

    // Featured Question Paper Builder & Live Class Quiz Portal Card (Prominent Dashboard Feature)
    item {
      FeaturedQuestionBuilderDashboardCard(
        isStaff = userRole.isStaff,
        onOpenEditor = { onNavigateToQuestionBuilderMode("editor") },
        onOpenPreview = { onNavigateToQuestionBuilderMode("preview") },
        onOpenLiveClass = { onNavigateToQuestionBuilderMode("live") },
        onOpenOnlineClasses = onNavigateToOnlineClasses,
      )
    }

    // Live Period & Active Classes Board ("এখন কোন পিরিয়ড • কখন কার ক্লাস আছে")
    item {
      LivePeriodDashboardCard(
        snapshot = liveRoutineSnapshot,
        onPreviewFloating = onPreviewFloatingPeriodAlert,
        onOpenRoutine = { onNavigateToAcademicsTab(0) },
      )
    }

    if (!userRole.isStaff) {
      item {
        ChildLiveAttendanceCard(
          guardianSearchState = guardianSearchState,
          savedQuery = savedGuardianQuery,
          savedClassFilter = savedGuardianClass,
          onSearch = onSearchGuardianChild,
          onRefresh = onRefreshGuardianChild,
          onClearSaved = onClearSavedGuardianChild,
          onOpenDetailedLookup = onNavigateToGuardianLookup,
        )
      }
    }

    if (userRole != UserRole.ADMIN) {
      item {
        RoleAccessInfoBanner(
          userRole = userRole,
          userEmail = userEmail,
        )
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = schoolColors.lateContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = schoolColors.onLateContainer,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "ক্লাস শুরুর পপ-আপ নোটিফিকেশন চালু করুন",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = schoolColors.onLateContainer,
              )
            }
            Text(
              text = "প্রতিটি পিরিয়ড শুরুর সময় কখন কার ক্লাস রয়েছে তা স্ক্রিনে ভাসমান বিজ্ঞপ্তি হিসেবে পেতে অনুমতি দিন।",
              style = MaterialTheme.typography.bodySmall,
              color = schoolColors.onLateContainer,
            )
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("dashboard_enable_notif_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text("বিজ্ঞপ্তির অনুমতি দিন")
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = if (userRole == UserRole.ADMIN) "ফি, রশিদ ও প্রবেশপত্র" else "ফি ও রশিদ",
            icon = Icons.Rounded.Payments,
            onClick = onNavigateToFees,
            modifier = Modifier.weight(1f).testTag("quick_fees_admit_btn"),
          )
          QuickServiceTile(
            title = "এজ ক্যালকুলেটর",
            icon = Icons.Rounded.Cake,
            onClick = onNavigateToAgeCalculator,
            modifier = Modifier.weight(1f).testTag("quick_age_calc_btn"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = "ক্লাস রুটিন",
            icon = Icons.Rounded.Schedule,
            onClick = { onNavigateToAcademicsTab(0) },
            modifier = Modifier.weight(1f).testTag("quick_class_routine_btn"),
          )
          QuickServiceTile(
            title = "পরীক্ষার রুটিন",
            icon = Icons.Rounded.EventNote,
            onClick = { onNavigateToAcademicsTab(1) },
            modifier = Modifier.weight(1f).testTag("quick_exam_routine_btn"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = "পরীক্ষার সিলেবাস",
            icon = Icons.Rounded.MenuBook,
            onClick = { onNavigateToAcademicsTab(2) },
            modifier = Modifier.weight(1f).testTag("quick_syllabus_btn"),
          )
          QuickServiceTile(
            title = "সন্তানের হাজিরা/ফলাফল",
            icon = Icons.Rounded.Search,
            onClick = onNavigateToGuardianLookup,
            modifier = Modifier.weight(1f).testTag("quick_guardian_lookup_btn"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = "সকল শিক্ষক ও কর্মচারী",
            icon = Icons.Rounded.Badge,
            onClick = onNavigateToStaffDirectory,
            modifier = Modifier.weight(1f).testTag("quick_staff_directory_btn"),
          )
          QuickServiceTile(
            title = "আজকের পাঠের শিরোনাম",
            icon = Icons.Rounded.EditNote,
            onClick = { onNavigateToAcademicsTab(3) },
            modifier = Modifier.weight(1f).testTag("quick_lesson_topics_btn"),
          )
        }
        val galleryCount = (galleryPhotosState as? UiState.Success)?.data?.size ?: 0
        val hasAppUpdate = appUpdateConfig.latestVersionCode > BuildConfig.VERSION_CODE.toLong()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = if (galleryCount > 0) "ফটো গ্যালারী ($galleryCount)" else "ফটো গ্যালারী",
            icon = Icons.Rounded.PhotoLibrary,
            onClick = onNavigateToGallery,
            modifier = Modifier.weight(1f).testTag("quick_photo_gallery_btn"),
          )
          QuickServiceTile(
            title =
              if (hasAppUpdate) "নতুন আপডেট (${appUpdateConfig.latestVersionName})"
              else "আপডেট ও সিঙ্ক (v${BuildConfig.VERSION_NAME})",
            icon = if (hasAppUpdate) Icons.Rounded.SystemUpdate else Icons.Rounded.Sync,
            onClick = {
              onCheckForUpdateAndSync()
              if (hasAppUpdate) onOpenSettings()
            },
            modifier = Modifier.weight(1f).testTag("quick_app_update_sync_btn"),
          )
        }
        Surface(
          onClick = { onNavigateToAcademicsTab(1) },
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
          tonalElevation = 2.dp,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("quick_annual_exam_routine_banner_btn"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column {
                Text(
                  text = "বার্ষিক পরীক্ষা — ২০২৬ (পরীক্ষার সময়সূচি)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "১৯/১১/২৬ – ০৬/১২/২৬ • ${SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(
              text = "রুটিন",
              containerColor = schoolColors.presentContainer,
              contentColor = schoolColors.onPresentContainer,
            )
          }
        }
        Surface(
          onClick = { onNavigateToExamRoutine("১০", "নির্বাচনী") },
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, schoolColors.late.copy(alpha = 0.42f)),
          tonalElevation = 2.dp,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("quick_nirbachoni_exam_banner_btn"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(
                color = schoolColors.lateContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.EventNote,
                    contentDescription = null,
                    tint = schoolColors.onLateContainer,
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column {
                Text(
                  text = "নির্বাচনী পরীক্ষা — ২০২৬ (১০ম শ্রেণি রুটিন)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "১৫/১০/২৬ – ০২/১১/২৬ • সকাল ১০:০০ - ১:০০ • PDF ডাউনলোড",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(
              text = "নির্বাচনী",
              containerColor = schoolColors.lateContainer,
              contentColor = schoolColors.onLateContainer,
            )
          }
        }
        Surface(
          onClick = onNavigateToOnlineClasses,
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
          tonalElevation = 2.dp,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("quick_online_classes_btn"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.OndemandVideo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column {
                Text(
                  text = "অনলাইন ভিডিও ও রেকর্ড ক্লাস",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "লাইভ ভিডিও ক্লাস, ক্লাস ভিডিও আপলোড ও রেকর্ড ক্লাস দেখুন",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(
              text = "ভিডিও ক্লাস",
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickServiceTile(
            title = "স্কুল প্যাড, সনদ ও ছক",
            icon = Icons.Rounded.Description,
            onClick = onNavigateToLetterheadPad,
            modifier = Modifier.weight(1f).testTag("quick_letterhead_pad_btn"),
          )
          if (userRole == UserRole.ADMIN) {
            QuickServiceTile(
              title = "রুম সিসি ক্যামেরা লাইভ",
              icon = Icons.Rounded.Videocam,
              onClick = onNavigateToCctvMonitor,
              modifier = Modifier.weight(1f).testTag("quick_cctv_monitor_btn"),
            )
          }
        }
      }
    }

    if (userRole.isStaff && todayTeacherClasses.isNotEmpty()) {
      item {
        TodayTeacherClassesCard(
          todayClasses = todayTeacherClasses,
          onViewFullRoutine = { onNavigateToAcademicsTab(0) },
        )
      }
    }

    item {
      PeriodScheduleOverviewCard(
        slots = classRoutines,
        isStaff = userRole.isStaff,
        canEdit = userRole.canEditSchoolData,
        onOpenFullRoutine = { onNavigateToAcademicsTab(0) },
        onPreviewFloatingPeriodAlert = onPreviewFloatingPeriodAlert,
      )
    }

    // Latest Notices Card (open for everyone to read)
    item {
      LatestNoticesSummaryCard(
        notices = topNotices,
        onViewAllNotices = onNavigateToNotices,
      )
    }

    if (userRole.isStaff && consecutiveAbsenceAlerts.isNotEmpty()) {
      item {
        ConsecutiveAbsenceAlertCard(
          alerts = consecutiveAbsenceAlerts,
          canViewPhone = userRole == UserRole.ADMIN,
        )
      }
    }

    if (userRole.isStaff) {
      item {
        DateSelectorField(
          label = "তারিখ নির্বাচন করুন",
          dateIso = selectedDate,
          onDateSelected = { selectedDate = it },
          testTag = "dashboard_date_selector",
        )
      }

      item {
        UiStateSection(state = studentsState) { students ->
          val records = (attendanceState as? UiState.Success)?.data ?: emptyList()
          val applications = (applicationsState as? UiState.Success)?.data ?: emptyList()

          val recordByClass = remember(records, selectedDate) {
            records.filter { it.date == selectedDate }.associateBy { it.schoolClass }
          }

          val totalStudents = students.size
          var presentCount = 0
          var absentCount = 0
          var lateCount = 0
          students.forEach { st ->
            when (recordByClass[st.schoolClass]?.statuses?.get(st.id)) {
              AttendanceStatus.PRESENT.raw -> presentCount++
              AttendanceStatus.ABSENT.raw -> absentCount++
              AttendanceStatus.LATE.raw -> lateCount++
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              StatTileCard(
                title = "মোট শিক্ষার্থী",
                value = totalStudents.toString(),
                icon = Icons.Rounded.Groups,
                accent = MaterialTheme.colorScheme.primary,
                container = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f),
              )
              StatTileCard(
                title = "উপস্থিত",
                value = presentCount.toString(),
                icon = Icons.Rounded.CheckCircle,
                accent = schoolColors.present,
                container = schoolColors.presentContainer,
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              StatTileCard(
                title = "অনুপস্থিত",
                value = absentCount.toString(),
                icon = Icons.Rounded.PersonOff,
                accent = schoolColors.absent,
                container = schoolColors.absentContainer,
                modifier = Modifier.weight(1f),
              )
              StatTileCard(
                title = if (userRole.canEditSchoolData) "ভর্তি আবেদন" else "নোটিশ বোর্ড",
                value = if (userRole.canEditSchoolData) applications.size.toString() else notices.size.toString(),
                icon = if (userRole.canEditSchoolData) Icons.Rounded.HowToReg else Icons.Rounded.Campaign,
                accent = schoolColors.late,
                container = schoolColors.lateContainer,
                modifier = Modifier.weight(1f),
              )
            }

            // Head Teacher (Admin) Live Attendance Monitor
            if (userRole == UserRole.ADMIN) {
              HeadTeacherLiveMonitorCard(
                selectedDate = selectedDate,
                students = students,
                recordByClass = recordByClass,
                presentCount = presentCount,
                absentCount = absentCount,
                lateCount = lateCount,
                onNavigateToAttendance = onNavigateToAttendance,
              )
            }

            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Text(
                  text = "শ্রেণিভিত্তিক পরিসংখ্যান",
                  style = MaterialTheme.typography.titleMedium,
                )

                SCHOOL_CLASSES.forEach { cls ->
                  val classStudents = students.filter { it.schoolClass == cls }
                  val statuses = recordByClass[cls]?.statuses ?: emptyMap()
                  val clsPresent = classStudents.count { statuses[it.id] == AttendanceStatus.PRESENT.raw }
                  val clsAbsent = classStudents.count { statuses[it.id] == AttendanceStatus.ABSENT.raw }
                  val rate =
                    if (classStudents.isNotEmpty()) (clsPresent * 100f / classStudents.size).toInt()
                    else 0

                  ClassBreakdownRow(
                    schoolClass = cls,
                    total = classStudents.size,
                    present = clsPresent,
                    absent = clsAbsent,
                    ratePercent = rate,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Annual Exam 2026 Routine & Syllabus Card for Students, Parents, and Staff
    item {
      UpcomingExamsAndSyllabusCard(
        allExams = exams,
        upcomingExams = annualAndUpcomingExams,
        recentSyllabi = recentSyllabi,
        examInstructionsConfig = examInstructionsConfig,
        onViewExams = { onNavigateToAcademicsTab(1) },
        onViewSyllabus = { onNavigateToAcademicsTab(2) },
      )
    }

    // Featured Head Teacher Contact Card (Moved to bottom of Dashboard as requested)
    item {
      HeadTeacherContactDashboardCard(
        profile = headTeacherProfile,
        onCall = { launchGuardianDialer(context, headTeacherProfile.phone) },
        onEmail = {
          openSchoolGmail(
            context = context,
            subject = "প্রধান শিক্ষকের সাথে যোগাযোগ — ${headTeacherProfile.name}",
            onFeedback = onFeedback,
          )
        },
        onOpenDirectory = onNavigateToStaffDirectory,
      )
    }

    // Junior Scholarship Exam Schedule 2026 Card
    item {
      JuniorScholarshipRoutineDashboardCard(
        onViewRoutine = { onNavigateToAcademicsTab(1) },
      )
    }


    // App Creator Attribution Card (At the very bottom)
    item {
      AppCreatorDashboardFooterCard(
        appVersion = BuildConfig.VERSION_NAME,
        hasNewUpdate = appUpdateConfig.latestVersionCode > BuildConfig.VERSION_CODE.toLong(),
        onOpenSettings = onOpenSettings,
      )
    }
  }
}

@Composable
private fun TodayTeacherClassesCard(
  todayClasses: List<ClassRoutineSlot>,
  onViewFullRoutine: () -> Unit,
) {
  val todayDay = remember { SchoolFormatters.todayDayOfWeekBn() }
  Card(
    modifier = Modifier.fillMaxWidth().testTag("today_teacher_classes_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "আজকের আমার ক্লাসসমূহ ($todayDay)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        StatusBadge(
          text = "${todayClasses.size} টি",
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }

      todayClasses.forEach { slot ->
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          onClick = onViewFullRoutine,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "পিরিয়ড ${slot.periodNumber} • ${slot.subject} (${SchoolFormatters.formatClassLabel(slot.schoolClass)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  buildString {
                    append("সময়: ${slot.timeRange}")
                    if (slot.room.isNotBlank()) append(" • কক্ষ: ${slot.room}")
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusBadge(
              text = slot.timeRange,
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PeriodScheduleOverviewCard(
  slots: List<ClassRoutineSlot>,
  isStaff: Boolean,
  canEdit: Boolean,
  onOpenFullRoutine: () -> Unit,
  onPreviewFloatingPeriodAlert: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val todayBn = remember { SchoolFormatters.todayDayOfWeekBn() }
  val defaultDay = remember(todayBn) { if (todayBn in DAYS_OF_WEEK) todayBn else DAYS_OF_WEEK.first() }
  var selectedDay by rememberSaveable { mutableStateOf(defaultDay) }
  var selectedClassFilter by rememberSaveable { mutableStateOf("all") }

  val nowMinutes = remember { SchoolFormatters.currentMinutesOfDay() }
  val hasTodaySlots = remember(slots, todayBn) { slots.any { it.dayOfWeek == todayBn } }

  val filteredSlots =
    remember(slots, selectedDay, selectedClassFilter) {
      slots
        .filter { slot ->
          slot.dayOfWeek == selectedDay &&
            (selectedClassFilter == "all" || slot.schoolClass == selectedClassFilter)
        }
        .sortedWith(
          compareBy(
            { it.periodNumber },
            { SCHOOL_CLASSES.indexOf(it.schoolClass) },
          )
        )
    }

  val groupedByPeriod =
    remember(filteredSlots) {
      filteredSlots.groupBy { it.periodNumber }.toSortedMap()
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("period_schedule_overview_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = "কোন পিরিয়ডে কার ক্লাস ($selectedDay)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "সবার জন্য উন্মুক্ত • পিরিয়ড অনুযায়ী শিক্ষক ও বিষয়ের তালিকা",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(onClick = onOpenFullRoutine) {
          Text(if (canEdit) "রুটিন যোগ/দেখুন" else "সব দেখুন")
        }
      }

      if (hasTodaySlots) {
        FilledTonalButton(
          onClick = onPreviewFloatingPeriodAlert,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("preview_floating_period_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("এখন কার ক্লাস শুরু ও পরবর্তীতে কার ক্লাস (ভাসমান পপ-আপ)")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DAYS_OF_WEEK.forEach { day ->
          val label = if (day == todayBn) "$day (আজ)" else day
          FilterChip(
            selected = selectedDay == day,
            onClick = { selectedDay = day },
            label = { Text(label, maxLines = 1, softWrap = false) },
          )
        }
      }

      ClassFilterRow(
        selectedClass = selectedClassFilter,
        onSelectClass = { selectedClassFilter = it },
        includeAll = true,
      )

      if (groupedByPeriod.isEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "$selectedDay-এর জন্য কোনো ক্লাস রুটিন এখনো যুক্ত করা হয়নি।",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onOpenFullRoutine) {
              Text(if (canEdit) "ক্লাস রুটিন যুক্ত করুন" else "অন্য দিনের রুটিন দেখুন")
            }
          }
        }
      } else {
        groupedByPeriod.forEach { (periodNo, periodSlots) ->
          val timeRange = periodSlots.firstOrNull { it.timeRange.isNotBlank() }?.timeRange.orEmpty()
          val startMin = remember(timeRange) { SchoolFormatters.parseRoutineStartMinutes(timeRange) }
          val isCurrentPeriod =
            selectedDay == todayBn && startMin != null && nowMinutes in startMin..(startMin + 45)

          Surface(
            color =
              if (isCurrentPeriod) schoolColors.presentContainer.copy(alpha = 0.45f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(14.dp),
            border =
              if (isCurrentPeriod) BorderStroke(1.dp, schoolColors.present.copy(alpha = 0.5f))
              else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    buildString {
                      append("পিরিয়ড $periodNo")
                      if (timeRange.isNotBlank()) append(" • $timeRange")
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (isCurrentPeriod) schoolColors.onPresentContainer else MaterialTheme.colorScheme.primary,
                )
                StatusBadge(
                  text = if (isCurrentPeriod) "এখন চলছে" else "${periodSlots.size} জন শিক্ষক",
                  containerColor =
                    if (isCurrentPeriod) schoolColors.present
                    else MaterialTheme.colorScheme.primaryContainer,
                  contentColor =
                    if (isCurrentPeriod) Color.White
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }

              periodSlots.forEach { slot ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = slot.teacherName.ifBlank { "শিক্ষক নির্ধারিত নয়" },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        buildString {
                          append("বিষয়: ${slot.subject}")
                          if (slot.room.isNotBlank()) append(" • কক্ষ: ${slot.room}")
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  StatusBadge(
                    text = SchoolFormatters.formatClassLabel(slot.schoolClass),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LatestNoticesSummaryCard(
  notices: List<SchoolNotice>,
  onViewAllNotices: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("dashboard_notices_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = stringResource(R.string.cd_notices),
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "স্কুল নোটিশ বোর্ড",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        TextButton(onClick = onViewAllNotices, modifier = Modifier.testTag("dashboard_view_all_notices_btn")) {
          Text("সব নোটিশ")
        }
      }
      if (notices.isEmpty()) {
        Text(
          text = "নতুন কোনো নোটিশ প্রকাশিত হলে সবাই এখানে দেখতে পারবেন এবং মোবাইলে বিজ্ঞপ্তি পাবেন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        notices.forEach { notice ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            onClick = onViewAllNotices,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  if (notice.pinned) {
                    Icon(
                      imageVector = Icons.Rounded.PushPin,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                  Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                StatusBadge(
                  text = notice.category,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Text(
                text = notice.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConsecutiveAbsenceAlertCard(
  alerts: List<ConsecutiveAbsenceAlert>,
  canViewPhone: Boolean,
) {
  val schoolColors = LocalSchoolColors.current
  Card(
    modifier = Modifier.fillMaxWidth().testTag("consecutive_absence_alert_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, schoolColors.absent.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.PersonOff,
            contentDescription = null,
            tint = schoolColors.absent,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = "একটানা ৩+ দিন অনুপস্থিত শিক্ষার্থী",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (canViewPhone) "অভিভাবকের সাথে যোগাযোগ করুন"
                else "প্রধান শিক্ষক অভিভাবকের সাথে যোগাযোগ করবেন",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        StatusBadge(
          text = "${alerts.size} জন",
          containerColor = schoolColors.absentContainer,
          contentColor = schoolColors.onAbsentContainer,
        )
      }

      alerts.take(15).forEach { alert ->
        val st = alert.student
        Surface(
          color = schoolColors.absentContainer.copy(alpha = 0.35f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "${st.name} (${SchoolFormatters.formatClassLabel(st.schoolClass)}, রোল ${st.roll})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "শেষ ৩+ তারিখ: ${alert.absentDates.take(3).joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (canViewPhone && st.phone.isNotBlank()) {
                Text(
                  text = "অভিভাবক: ${st.phone}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              StatusBadge(
                text = "টানা ${alert.streakDays} দিন",
                containerColor = schoolColors.absentContainer,
                contentColor = schoolColors.onAbsentContainer,
              )
              if (canViewPhone) {
                CallGuardianIconButton(
                  phone = st.phone,
                  modifier = Modifier.testTag("call_streak_absent_${st.id}"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeadTeacherLiveMonitorCard(
  selectedDate: String,
  students: List<Student>,
  recordByClass: Map<String, AttendanceRecord>,
  presentCount: Int,
  absentCount: Int,
  lateCount: Int,
  onNavigateToAttendance: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val attentionStudents =
    remember(students, recordByClass) {
      val list = mutableListOf<Pair<Student, AttendanceStatus>>()
      students
        .sortedWith(
          compareBy(
            { SCHOOL_CLASSES.indexOf(it.schoolClass) },
            { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
          )
        )
        .forEach { st ->
          val raw = recordByClass[st.schoolClass]?.statuses?.get(st.id)
          val status = AttendanceStatus.fromRaw(raw)
          if (status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE) {
            list.add(st to status)
          }
        }
      list
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("head_teacher_live_monitor"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "লাইভ হাজিরা পর্যবেক্ষণ (প্রধান শিক্ষক)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "তারিখ: $selectedDate • উপস্থিত: $presentCount • অনুপস্থিত: $absentCount • দেরি: $lateCount",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(
          text = "LIVE",
          containerColor = schoolColors.presentContainer,
          contentColor = schoolColors.onPresentContainer,
        )
      }

      HorizontalDivider()

      Text(
        text = "শ্রেণিভিত্তিক শিক্ষক আপডেট",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
      SCHOOL_CLASSES.forEach { cls ->
        val rec = recordByClass[cls]
        val clsTotal = students.count { it.schoolClass == cls }
        val clsMarked = rec?.statuses?.size ?: 0
        val markerInfo =
          if (rec != null && rec.markedByName.isNotBlank()) {
            val ts = SchoolFormatters.formatTimestampShort(rec.updatedAt)
            if (ts.isNotBlank()) "${rec.markedByName} ($ts)" else rec.markedByName
          } else if (rec != null) {
            "সংরক্ষিত"
          } else {
            "হাজিরা নেওয়া হয়নি"
          }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${SchoolFormatters.formatClassLabel(cls)} ($clsMarked/$clsTotal)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = markerInfo,
            style = MaterialTheme.typography.bodySmall,
            color =
              if (rec != null) schoolColors.present
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (attentionStudents.isNotEmpty()) {
        HorizontalDivider()
        Text(
          text = "আজ অনুপস্থিত ও দেরিতে আসা শিক্ষার্থী (${attentionStudents.size} জন)",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        attentionStudents.take(15).forEach { (st, stStatus) ->
          val (bg, fg) =
            if (stStatus == AttendanceStatus.ABSENT) {
              schoolColors.absentContainer to schoolColors.onAbsentContainer
            } else {
              schoolColors.lateContainer to schoolColors.onLateContainer
            }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${st.name} (${SchoolFormatters.formatClassLabel(st.schoolClass)}, রোল ${st.roll})",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (st.phone.isNotBlank()) {
                  Text(
                    text = "অভিভাবক: ${st.phone}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                StatusBadge(
                  text = stStatus.labelBn,
                  containerColor = bg,
                  contentColor = fg,
                )
                CallGuardianIconButton(
                  phone = st.phone,
                  modifier = Modifier.testTag("call_absent_student_${st.id}"),
                )
              }
            }
          }
        }
      }

      FilledTonalButton(
        onClick = onNavigateToAttendance,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("হাজিরা পাতায় যান")
      }
    }
  }
}

@Composable
private fun UpcomingExamsAndSyllabusCard(
  allExams: List<ExamRoutineEntry>,
  upcomingExams: List<ExamRoutineEntry>,
  recentSyllabi: List<ExamSyllabusEntry>,
  examInstructionsConfig: ExamInstructionsConfig = ExamInstructionsConfig(),
  onViewExams: () -> Unit,
  onViewSyllabus: () -> Unit,
) {
  var selectedExamClass by rememberSaveable { mutableStateOf("৬") }
  var showAllDates by rememberSaveable { mutableStateOf(false) }

  val filteredRoutine =
    remember(allExams, selectedExamClass) {
      allExams
        .filter { selectedExamClass == "all" || it.schoolClass == selectedExamClass }
        .sortedBy { it.examDate }
    }
  val displayRows =
    remember(filteredRoutine, upcomingExams, selectedExamClass, showAllDates) {
      val base =
        if (selectedExamClass == "all") upcomingExams.ifEmpty { filteredRoutine }
        else filteredRoutine
      if (showAllDates) base else base.take(6)
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("dashboard_exam_routine_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.EventNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text =
                if (selectedExamClass == "১০") "নির্বাচনী পরীক্ষা — ২০২৬ (১০ম শ্রেণি)"
                else "বার্ষিক ও নির্বাচনী পরীক্ষা — ২০২৬",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (selectedExamClass == "১০") SchoolDefaultSeeds.NIRBACHONI_EXAM_TIME_BN
                else SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        TextButton(onClick = onViewExams) {
          Text("পূর্ণ রুটিন ও PDF")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        (SCHOOL_CLASSES + "all").forEach { cls ->
          FilterChip(
            selected = selectedExamClass == cls,
            onClick = { selectedExamClass = cls },
            label = {
              Text(
                when (cls) {
                  "all" -> "সব শ্রেণি"
                  "১০" -> "শ্রেণি ১০ (নির্বাচনী)"
                  else -> SchoolFormatters.formatClassLabel(cls)
                }
              )
            },
          )
        }
      }

      if (displayRows.isEmpty() && recentSyllabi.isEmpty()) {
        Text(
          text = "নতুন পরীক্ষার রুটিন বা সিলেবাস প্রকাশিত হলে এখানে দেখতে পাবেন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        displayRows.forEach { exam ->
          val bnDate =
            SchoolDefaultSeeds.ALL_EXAM_DATE_MATRIX[exam.examDate]
              ?.let { "${it.displayDateBn} (${it.dayNameBn})" }
              ?: exam.examDate
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(10.dp),
            onClick = onViewExams,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${exam.subject} (${SchoolFormatters.formatClassLabel(exam.schoolClass)})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "$bnDate • ${exam.examType} • ${exam.timeRange}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadge(
                text = SchoolFormatters.formatClassLabel(exam.schoolClass),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              )
            }
          }
        }

        if (filteredRoutine.size > 6) {
          TextButton(
            onClick = { showAllDates = !showAllDates },
            modifier = Modifier.align(Alignment.End),
          ) {
            Text(
              if (showAllDates) "সংক্ষিপ্ত দেখুন"
              else "আরও ${filteredRoutine.size - 6}টি পরীক্ষার তারিখ দেখুন",
            )
          }
        }

        val resolvedInstructions = remember(examInstructionsConfig, selectedExamClass) {
          val examTypeHint = if (selectedExamClass == "১০") "নির্বাচনী পরীক্ষা" else "বার্ষিক পরীক্ষা"
          examInstructionsConfig.resolvedRoutineInstructions(examTypeHint)
        }
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "বিশেষ নির্দেশাবলি:",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            resolvedInstructions.forEach { rule ->
              Text(
                text = rule,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }

        recentSyllabi.forEach { syl ->
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(10.dp),
            onClick = onViewSyllabus,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "সিলেবাস: ${SchoolFormatters.formatClassLabel(syl.schoolClass)} • ${syl.subject} (${syl.examType})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = syl.topics,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatTileCard(
  title: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  container: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
          modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(container),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.displaySmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun ClassBreakdownRow(
  schoolClass: String,
  total: Int,
  present: Int,
  absent: Int,
  ratePercent: Int,
) {
  val schoolColors = LocalSchoolColors.current
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = SchoolFormatters.formatClassLabel(schoolClass),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "মোট: $total  •  উপস্থিত: $present  •  অনুপস্থিত: $absent  •  $ratePercent%",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    LinearProgressIndicator(
      progress = { (ratePercent / 100f).coerceIn(0f, 1f) },
      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
      color = schoolColors.present,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
    )
  }
}

@Composable
private fun QuickServiceTile(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
      )
    }
  }
}

@Composable
private fun HeadTeacherContactDashboardCard(
  profile: HeadTeacherProfile,
  onCall: () -> Unit,
  onEmail: () -> Unit,
  onOpenDirectory: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val bitmap = remember(profile.photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(profile.photoBase64) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_head_teacher_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProfileAvatar(bitmap = bitmap, sizeDp = 58)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          StatusBadge(
            text = profile.designation.ifBlank { "প্রধান শিক্ষক" },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = profile.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (profile.phone.isNotBlank()) {
            Text(
              text = "প্রধান শিক্ষক নম্বর: ${profile.phone}",
              style = MaterialTheme.typography.labelLarge,
              color = schoolColors.present,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        TextButton(onClick = onOpenDirectory) {
          Text("সকল শিক্ষক", maxLines = 1)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (profile.phone.isNotBlank()) {
          Button(
            onClick = onCall,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dashboard_call_head_teacher_btn"),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("প্রধান শিক্ষককে কল", maxLines = 1)
          }
        }
        FilledTonalButton(
          onClick = onEmail,
          modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize(),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("জিমেইল", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun LivePeriodDashboardCard(
  snapshot: LiveRoutineSnapshot,
  onPreviewFloating: () -> Unit,
  onOpenRoutine: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val hasActive = snapshot.activeNow.isNotEmpty()
  val activePeriodNo = snapshot.activeNow.firstOrNull()?.slot?.periodNumber
  val nextPeriodNo = snapshot.upcomingNext.firstOrNull()?.slot?.periodNumber

  Card(
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (hasActive) schoolColors.presentContainer.copy(alpha = 0.22f)
          else MaterialTheme.colorScheme.surface
      ),
    border =
      BorderStroke(
        1.2.dp,
        if (hasActive) schoolColors.present.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_live_period_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = if (hasActive) Icons.Rounded.PlayArrow else Icons.Rounded.Schedule,
            contentDescription = null,
            tint = if (hasActive) schoolColors.present else MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text =
                if (activePeriodNo != null) "এখন চলছে: ${activePeriodNo}ম পিরিয়ড (লাইভ)"
                else "লাইভ ক্লাস ও চলমান পিরিয়ড",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                buildString {
                  append(snapshot.dayOfWeekBn)
                  if (snapshot.currentTimeDisplay.isNotBlank()) append(" • সময়: ${snapshot.currentTimeDisplay}")
                  if (snapshot.phaseStatusBn.isNotBlank()) append("\n${snapshot.phaseStatusBn}")
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        StatusBadge(
          text = if (hasActive) "চলমান" else "সময়সূচি",
          containerColor =
            if (hasActive) schoolColors.present else MaterialTheme.colorScheme.primaryContainer,
          contentColor =
            if (hasActive) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }

      if (hasActive) {
        Text(
          text = "এখন যাদের ক্লাস চলছে:",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = schoolColors.present,
        )
        snapshot.activeNow.forEach { info ->
          val slot = info.slot
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, schoolColors.present.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${SchoolFormatters.formatClassLabel(slot.schoolClass)} • ${slot.subject}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "শিক্ষক: ${slot.teacherName.ifBlank { "নির্ধারিত শিক্ষক" }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadge(
                text = slot.timeRange,
                containerColor = schoolColors.presentContainer,
                contentColor = schoolColors.onPresentContainer,
              )
            }
          }
        }
      }

      if (snapshot.upcomingNext.isNotEmpty()) {
        Text(
          text =
            if (nextPeriodNo != null) "পরবর্তীতে কার ক্লাস (পিরিয়ড $nextPeriodNo):"
            else "পরবর্তীতে কার ক্লাস আছে:",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        snapshot.upcomingNext.forEach { info ->
          val slot = info.slot
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${SchoolFormatters.formatClassLabel(slot.schoolClass)} • ${slot.subject}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "শিক্ষক: ${slot.teacherName.ifBlank { "নির্ধারিত শিক্ষক" }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = slot.timeRange,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onPreviewFloating,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("live_card_floating_popup_btn"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("ভাসমান পপ-আপ", maxLines = 1)
        }
        Button(
          onClick = onOpenRoutine,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("live_card_full_routine_btn"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("সব রুটিন", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun DashboardNotificationsCenterCard(
  config: DashboardNotificationConfig,
  items: List<DashboardNoticeItem>,
  onToggleEnabled: (Boolean) -> Unit,
  onMoveUp: (String) -> Unit,
  onMoveDown: (String) -> Unit,
  onDismiss: (String) -> Unit,
  onRestoreDismissed: () -> Unit,
  onOpenItem: (DashboardNoticeItem) -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (config.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_notifications_center_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Surface(
            color =
              if (config.enabled) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (config.enabled) Icons.Rounded.NotificationsActive
                  else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint =
                  if (config.enabled) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ড্যাশবোর্ড নোটিফিকেশন ও অতিরিক্ত ক্লাস",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (config.enabled) "কোচিং (১০:০০) ও ক্লাস রুটিন (১০:১৫) • উপরে/নিচে সাজান"
                else "নোটিফিকেশন সাময়িকভাবে বন্ধ আছে",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = config.enabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("dashboard_notif_switch"),
        )
      }

      if (config.enabled) {
        if (config.dismissedIds.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = onRestoreDismissed,
              modifier = Modifier.testTag("restore_dashboard_notices_btn"),
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("সরানো নোটিফিকেশন ফিরিয়ে আনুন (${config.dismissedIds.size})")
            }
          }
        }
        if (items.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "সকল নোটিফিকেশন তালিকা থেকে সরানো হয়েছে। উপরে 'ফিরিয়ে আনুন' বাটনে চাপ দিন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(12.dp),
            )
          }
        } else {
          items.forEachIndexed { idx, item ->
            val (badgeBg, badgeFg) =
              when (item.category) {
                DashboardNoticeCategory.COACHING -> schoolColors.lateContainer to schoolColors.onLateContainer
                DashboardNoticeCategory.REGULAR_CLASS -> schoolColors.presentContainer to schoolColors.onPresentContainer
                DashboardNoticeCategory.NOTICE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
              }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
              onClick = { onOpenItem(item) },
              modifier = Modifier.fillMaxWidth().testTag("dashboard_notice_item_${item.id}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  StatusBadge(
                    text = item.badgeLabel,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onMoveUp(item.id) },
                      enabled = idx > 0,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("notif_up_${item.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "উপরে নিন",
                      )
                    }
                    IconButton(
                      onClick = { onMoveDown(item.id) },
                      enabled = idx < items.lastIndex,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("notif_down_${item.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "নিচে নিন",
                      )
                    }
                    IconButton(
                      onClick = { onDismiss(item.id) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("notif_dismiss_${item.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "অপসারণ করুন",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = item.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FeaturedQuestionBuilderDashboardCard(
  isStaff: Boolean,
  onOpenEditor: () -> Unit,
  onOpenPreview: () -> Unit,
  onOpenLiveClass: () -> Unit,
  onOpenOnlineClasses: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_featured_question_builder_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                listOf(schoolColors.navyBannerStart, schoolColors.navyBannerEnd)
              )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(
              color = Color.White.copy(alpha = 0.18f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Quiz,
                  contentDescription = null,
                  tint = Color.White,
                )
              }
            }
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = if (isStaff) "প্রশ্নপত্র নির্মাতা ও লাইভ ক্লাস কুইজ" else "লাইভ ক্লাস ও অনলাইন কুইজ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text =
                  if (isStaff) "CQ/MCQ প্রশ্ন তৈরি • ছবি/ভয়েস/AI • DOCX/PDF • লাইভ ফলাফল"
                  else "প্রশ্নপত্র তৈরি বন্ধ (শিক্ষক সংরক্ষিত) • লাইভ ক্লাস সক্রিয়",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          StatusBadge(
            text = if (isStaff) "স্মার্ট টুল" else "লাইভ ক্লাস",
            containerColor = schoolColors.presentContainer,
            contentColor = schoolColors.onPresentContainer,
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isStaff) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              "লিখে ও ছক/টেবিল",
              "ছবি স্ক্যান • ভয়েস • AI",
              "Word (.docx) ও PDF",
              "পোর্ট্রেট/ল্যান্ডস্কেপ",
              "লাইভ কুইজ (UDHS-2026)",
            ).forEach { feature ->
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = feature,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onOpenEditor,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("quick_question_builder_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("প্রশ্ন তৈরি (CQ/MCQ)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
              onClick = onOpenLiveClass,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("dashboard_qb_live_class_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("লাইভ কুইজ ও ফল", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
          FilledTonalButton(
            onClick = onOpenPreview,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("dashboard_qb_preview_export_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("A4 প্রিভিউ, কলাম/ল্যান্ডস্কেপ ও Word/PDF ডাউনলোড", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        } else {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("dashboard_qb_blocked_notice"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "প্রশ্নপত্র তৈরি বন্ধ",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "শিক্ষার্থী ও অভিভাবকদের জন্য প্রশ্নপত্র তৈরি অপশন ব্লক করা রয়েছে — লাইভ ক্লাস ও কুইজ সক্রিয় আছে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onOpenLiveClass,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("quick_question_builder_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("লাইভ কুইজ (UDHS)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
              onClick = onOpenOnlineClasses,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("dashboard_open_live_online_class_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.OndemandVideo, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("অনলাইন লাইভ ক্লাস", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppCreatorDashboardFooterCard(
  appVersion: String,
  hasNewUpdate: Boolean,
  onOpenSettings: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
    border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("dashboard_creator_footer_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector = Icons.Rounded.Verified,
          contentDescription = null,
          tint = Color(0xFFB45309),
          modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = "অ্যাপ প্রস্তুতকারক: ${SchoolOfficialInfo.APP_CREATOR_NAME_BN}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = Color(0xFF451A03),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = SchoolOfficialInfo.APP_CREATOR_ROLE_BN,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF78350F),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "${SchoolOfficialInfo.APP_CREATOR_EMAIL} • সংস্করণ v$appVersion",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF92400E),
          )
        }
      }
      TextButton(onClick = onOpenSettings) {
        Text(
          text = if (hasNewUpdate) "আপডেট / APK" else "APK ও সেটিংস",
          color = Color(0xFF78350F),
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun RoutineRowItem(day: String, subject: String, teacher: String) {
  Row(
    modifier = Modifier.fillMaxWidth().background(Color(0xFFF0FDF4), RoundedCornerShape(8.dp)).padding(8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = day, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
    Text(text = subject, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    Text(text = teacher, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun JuniorScholarshipRoutineDashboardCard(onViewRoutine: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("junior_scholarship_routine_dashboard_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, Color(0xFF1E3A8A).copy(alpha = 0.3f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.EventNote, contentDescription = null, tint = Color(0xFF1E3A8A))
          Text(
            text = "২০২৬ সালের জুনিয়র বৃত্তি পরীক্ষার সময়সূচি",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        TextButton(onClick = onViewRoutine) {
          Text("বিস্তারিত", color = Color(0xFF1E3A8A), fontWeight = FontWeight.Bold)
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      Text(
        text = "পরীক্ষার সময়: সকাল ১০:০০ টা থেকে ১:০০ টা পর্যন্ত",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RoutineRowItem("০৮/১২/২০২৬ (মঙ্গল)", "বাংলা (কোড ১০১)", "সকাল ১০টা - ১টা")
        RoutineRowItem("১০/১২/২০২৬ (বৃহস্পতি)", "ইংরেজি (কোড ১০৭)", "সকাল ১০টা - ১টা")
        RoutineRowItem("১৩/১২/২০২৬ (রবি)", "গণিত (কোড ১০৯)", "সকাল ১০টা - ১টা")
        RoutineRowItem("১৫/১২/২০২৬ (মঙ্গল)", "বিজ্ঞান (কোড ১২৭) ও বাঃবিঃপঃ (১৫০)", "সকাল ১০টা - ১টা")
      }
    }
  }
}
