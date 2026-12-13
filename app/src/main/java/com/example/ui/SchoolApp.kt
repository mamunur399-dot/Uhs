package com.example.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Grading
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.PinPreferencesRepository
import com.example.data.SchoolFormatters
import com.example.data.SchoolRepository
import com.example.data.SchoolRoster2026
import com.example.data.StudentsRepository
import com.example.notifications.ClassPeriodReminderWorker
import com.example.ui.components.FloatingPeriodAlertOverlay
import com.example.ui.components.LiveFloatingRoutineBanner
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.StaffPinLockScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.security.SchoolOfficialInfo
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.AdmissionScreen
import com.example.ui.screens.AgeCalculatorScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FeePaymentScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.OnlineClassesScreen
import com.example.ui.screens.PhotoGalleryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.LetterheadPadScreen
import com.example.ui.screens.QuestionBuilderScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SchoolPortalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffDirectoryScreen
import com.example.ui.screens.StudentsScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_ATTENDANCE = "attendance"
const val ROUTE_STUDENTS = "students"
const val ROUTE_ADMISSION = "admission"
const val ROUTE_RESULTS = "results"
const val ROUTE_NOTICES = "notices"
const val ROUTE_ACADEMICS = "academics"
const val ROUTE_REPORTS = "reports"
const val ROUTE_WEBSITE = "website"
const val ROUTE_STAFF = "staff"
const val ROUTE_GALLERY = "gallery"
const val ROUTE_FEES = "fees"
const val ROUTE_AGE_CALC = "age_calculator"
const val ROUTE_ONLINE_CLASSES = "online_classes"
const val ROUTE_LETTERHEAD_PAD = "letterhead_pad"
const val ROUTE_QUESTION_BUILDER = "question_builder"
const val ROUTE_SETTINGS = "settings"

private data class SchoolDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val staffPrimaryDestinations =
  listOf(
    SchoolDestination(
      ROUTE_DASHBOARD,
      R.string.nav_dashboard,
      Icons.Rounded.Dashboard,
      Icons.Outlined.Dashboard,
    ),
    SchoolDestination(
      ROUTE_ATTENDANCE,
      R.string.nav_attendance,
      Icons.Rounded.AssignmentTurnedIn,
      Icons.Outlined.AssignmentTurnedIn,
    ),
    SchoolDestination(
      ROUTE_STUDENTS,
      R.string.nav_students,
      Icons.Rounded.Groups,
      Icons.Outlined.Groups,
    ),
    SchoolDestination(
      ROUTE_ADMISSION,
      R.string.nav_admission,
      Icons.Rounded.HowToReg,
      Icons.Outlined.HowToReg,
    ),
    SchoolDestination(
      ROUTE_RESULTS,
      R.string.nav_results,
      Icons.Rounded.Grading,
      Icons.Outlined.Grading,
    ),
  )

private val guardianPrimaryDestinations =
  listOf(
    SchoolDestination(
      ROUTE_DASHBOARD,
      R.string.nav_dashboard,
      Icons.Rounded.Dashboard,
      Icons.Outlined.Dashboard,
    ),
    SchoolDestination(
      ROUTE_RESULTS,
      R.string.nav_guardian,
      Icons.Rounded.Search,
      Icons.Outlined.Search,
    ),
    SchoolDestination(
      ROUTE_NOTICES,
      R.string.nav_notices,
      Icons.Rounded.Campaign,
      Icons.Outlined.Campaign,
    ),
    SchoolDestination(
      ROUTE_ACADEMICS,
      R.string.nav_academics,
      Icons.Rounded.MenuBook,
      Icons.Outlined.MenuBook,
    ),
    SchoolDestination(
      ROUTE_FEES,
      R.string.nav_fees,
      Icons.Rounded.Payments,
      Icons.Outlined.Payments,
    ),
  )

private val secondaryStaffDestinations =
  listOf(
    SchoolDestination(
      ROUTE_NOTICES,
      R.string.nav_notices,
      Icons.Rounded.Campaign,
      Icons.Outlined.Campaign,
    ),
    SchoolDestination(
      ROUTE_ACADEMICS,
      R.string.nav_academics,
      Icons.Rounded.MenuBook,
      Icons.Outlined.MenuBook,
    ),
    SchoolDestination(
      ROUTE_REPORTS,
      R.string.nav_reports,
      Icons.Rounded.Assessment,
      Icons.Outlined.Assessment,
    ),
    SchoolDestination(
      ROUTE_SETTINGS,
      R.string.nav_settings,
      Icons.Rounded.Settings,
      Icons.Outlined.Settings,
    ),
  )

private val admissionDestination =
  SchoolDestination(
    ROUTE_ADMISSION,
    R.string.nav_admission,
    Icons.Rounded.HowToReg,
    Icons.Outlined.HowToReg,
  )

private val staffDestination =
  SchoolDestination(
    ROUTE_STAFF,
    R.string.nav_staff,
    Icons.Rounded.Badge,
    Icons.Outlined.Badge,
  )

private val galleryDestination =
  SchoolDestination(
    ROUTE_GALLERY,
    R.string.nav_gallery,
    Icons.Rounded.PhotoLibrary,
    Icons.Outlined.PhotoLibrary,
  )

private val feesDestination =
  SchoolDestination(
    ROUTE_FEES,
    R.string.nav_fees,
    Icons.Rounded.Payments,
    Icons.Outlined.Payments,
  )

private val ageCalcDestination =
  SchoolDestination(
    ROUTE_AGE_CALC,
    R.string.nav_age_calc,
    Icons.Rounded.Cake,
    Icons.Outlined.Cake,
  )

private val onlineClassesDestination =
  SchoolDestination(
    ROUTE_ONLINE_CLASSES,
    R.string.nav_online_classes,
    Icons.Rounded.OndemandVideo,
    Icons.Outlined.OndemandVideo,
  )

private val letterheadPadDestination =
  SchoolDestination(
    ROUTE_LETTERHEAD_PAD,
    R.string.nav_letterhead_pad,
    Icons.Rounded.Description,
    Icons.Outlined.Description,
  )

private val questionBuilderDestination =
  SchoolDestination(
    ROUTE_QUESTION_BUILDER,
    R.string.nav_question_builder,
    Icons.Rounded.Quiz,
    Icons.Outlined.Quiz,
  )

private val settingsDestination =
  SchoolDestination(
    ROUTE_SETTINGS,
    R.string.nav_settings,
    Icons.Rounded.Settings,
    Icons.Outlined.Settings,
  )

@Composable
fun AppContent(
  auth: FirebaseAuth = Firebase.auth,
  deepLinkRoute: String? = null,
  deepLinkAcademicsTab: Int = 0,
  deepLinkAttendanceClass: String? = null,
  deepLinkNonce: Int = 0,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val currentUser by
    auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  LaunchedEffect(Unit) {
    if (auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {},
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedSchoolShell(
        currentUserId = user.uid,
        userEmail = user.email,
        userName = user.displayName,
        isEmailVerified = user.isEmailVerified,
        deepLinkRoute = deepLinkRoute,
        deepLinkAcademicsTab = deepLinkAcademicsTab,
        deepLinkAttendanceClass = deepLinkAttendanceClass,
        deepLinkNonce = deepLinkNonce,
        onSignOut = {
          ClassPeriodReminderWorker.cancelAllPeriodAlarms(context)
          scope.launch {
            PinPreferencesRepository(context).clearLoggedInUserIdentity()
          }
          signOutUser(credentialManager = credentialManager, scope = scope)
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSchoolShell(
  currentUserId: String,
  userEmail: String?,
  userName: String?,
  isEmailVerified: Boolean,
  deepLinkRoute: String?,
  deepLinkAcademicsTab: Int,
  deepLinkAttendanceClass: String?,
  deepLinkNonce: Int,
  onSignOut: () -> Unit,
) {
  val viewModel: SchoolViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            SchoolViewModel(
              appContext = app,
              repository = SchoolRepository(db),
              studentsRepository = StudentsRepository(db),
              pinPreferences = PinPreferencesRepository(app),
              currentUserId = currentUserId,
              currentUserEmail = userEmail,
              currentUserName = userName,
              isEmailVerified = isEmailVerified,
              rosterEntries = SchoolRoster2026.loadFromRaw(app),
            )
          }
        },
    )

  val userRole by viewModel.userRole.collectAsStateWithLifecycle()
  val ownStaffMember by viewModel.ownStaffMember.collectAsStateWithLifecycle()
  val pinSettings by viewModel.pinSettings.collectAsStateWithLifecycle()
  val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
  val staffDirectoryState by viewModel.staffDirectoryState.collectAsStateWithLifecycle()
  val guardianSearchState by viewModel.guardianSearchState.collectAsStateWithLifecycle()
  val savedGuardianQuery by viewModel.savedGuardianQuery.collectAsStateWithLifecycle()
  val savedGuardianClass by viewModel.savedGuardianClass.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var pinUnlocked by rememberSaveable(currentUserId) { mutableStateOf(false) }
  var lastBackgroundedAtMs by rememberSaveable(currentUserId) { mutableStateOf(0L) }
  val isLockedScreen = userRole.isStaff && pinSettings.pinLockEnabled && !pinUnlocked

  // Re-lock staff session automatically after 60s of background inactivity
  androidx.compose.runtime.DisposableEffect(
    lifecycleOwner,
    userRole,
    pinSettings.pinLockEnabled,
  ) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_STOP -> {
            if (userRole.isStaff && pinSettings.pinLockEnabled && pinUnlocked) {
              lastBackgroundedAtMs = System.currentTimeMillis()
            }
          }
          Lifecycle.Event.ON_START -> {
            if (userRole.isStaff &&
              pinSettings.pinLockEnabled &&
              pinUnlocked &&
              lastBackgroundedAtMs > 0L &&
              System.currentTimeMillis() - lastBackgroundedAtMs >= 60_000L
            ) {
              pinUnlocked = false
              lastBackgroundedAtMs = 0L
            }
          }
          else -> Unit
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Apply FLAG_SECURE screenshot & screen-recording protection dynamically on the Activity window
  val enforceSecureWindow = pinSettings.screenCaptureProtectionEnabled || isLockedScreen
  androidx.compose.runtime.DisposableEffect(context, enforceSecureWindow) {
    val window = (context as? Activity)?.window
    if (enforceSecureWindow) {
      window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    onDispose {}
  }

  if (isLockedScreen) {
    StaffPinLockScreen(
      pinSettings = pinSettings,
      onVerifyPin = viewModel::verifyStaffPin,
      onBiometricUnlocked = {
        viewModel.resetPinLockout()
        pinUnlocked = true
      },
      onSignOut = onSignOut,
    )
    return
  }

  val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
  val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
  val attendancePendingDocIds by viewModel.attendancePendingDocIds.collectAsStateWithLifecycle()
  val attendanceFromCache by viewModel.attendanceFromCache.collectAsStateWithLifecycle()
  val applicationsState by viewModel.applicationsState.collectAsStateWithLifecycle()
  val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
  val teacherAssignmentsState by viewModel.teacherAssignmentsState.collectAsStateWithLifecycle()
  val subjectMarksSheetsState by viewModel.subjectMarksSheetsState.collectAsStateWithLifecycle()
  val authorizedTeacherSubjects by viewModel.authorizedTeacherSubjects.collectAsStateWithLifecycle()
  val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
  val classRoutinesState by viewModel.classRoutinesState.collectAsStateWithLifecycle()
  val examRoutinesState by viewModel.examRoutinesState.collectAsStateWithLifecycle()
  val examSyllabiState by viewModel.examSyllabiState.collectAsStateWithLifecycle()
  val lessonTopicsState by viewModel.lessonTopicsState.collectAsStateWithLifecycle()
  val sscCoachingRoutinesState by viewModel.sscCoachingRoutinesState.collectAsStateWithLifecycle()
  val sscCoachingLogsState by viewModel.sscCoachingLogsState.collectAsStateWithLifecycle()
  val headTeacherProfile by viewModel.headTeacherProfile.collectAsStateWithLifecycle()
  val publicStaffProfilesState by viewModel.publicStaffProfilesState.collectAsStateWithLifecycle()
  val galleryPhotosState by viewModel.galleryPhotosState.collectAsStateWithLifecycle()
  val appUpdateConfig by viewModel.appUpdateConfig.collectAsStateWithLifecycle()
  val paymentAccountsConfig by viewModel.paymentAccountsConfig.collectAsStateWithLifecycle()
  val feePaymentsState by viewModel.feePaymentsState.collectAsStateWithLifecycle()
  val onlineClassesState by viewModel.onlineClassesState.collectAsStateWithLifecycle()
  val recordedClassesState by viewModel.recordedClassesState.collectAsStateWithLifecycle()
  val classroomCamerasState by viewModel.classroomCamerasState.collectAsStateWithLifecycle()
  val letterheadDocsState by viewModel.letterheadDocsState.collectAsStateWithLifecycle()
  val liveQuizSessionsState by viewModel.liveQuizSessionsState.collectAsStateWithLifecycle()
  val liveQuizSubmissionsState by viewModel.liveQuizSubmissionsState.collectAsStateWithLifecycle()
  val savedQuestionPapersState by viewModel.savedQuestionPapersState.collectAsStateWithLifecycle()
  val aiQuestionGenState by viewModel.aiQuestionGenState.collectAsStateWithLifecycle()
  val chapterNotesState by viewModel.chapterNotesState.collectAsStateWithLifecycle()
  val examInstructionsConfig by viewModel.examInstructionsConfig.collectAsStateWithLifecycle()
  val topicAiAnswerState by viewModel.topicAiAnswerState.collectAsStateWithLifecycle()
  val liveRoutineSnapshot by viewModel.liveRoutineSnapshot.collectAsStateWithLifecycle()
  val consecutiveAbsenceAlerts by viewModel.consecutiveAbsenceAlerts.collectAsStateWithLifecycle()
  val todayTeacherClasses by viewModel.todayTeacherClasses.collectAsStateWithLifecycle()
  val activeFloatingPeriodAlert by viewModel.activeFloatingPeriodAlert.collectAsStateWithLifecycle()
  val dashboardNotificationConfig by viewModel.dashboardNotificationConfig.collectAsStateWithLifecycle()
  val dashboardNoticeItems by viewModel.dashboardNoticeItems.collectAsStateWithLifecycle()
  val floatingAlertPositionTop by viewModel.floatingAlertPositionTop.collectAsStateWithLifecycle()
  val liveBannerPositionTop by viewModel.liveBannerPositionTop.collectAsStateWithLifecycle()
  val liveBannerOffset by viewModel.liveBannerOffset.collectAsStateWithLifecycle()
  val promotionHistory by viewModel.promotionHistory.collectAsStateWithLifecycle()
  val lastPromotionSnapshot by viewModel.lastPromotionSnapshot.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  var requestedAcademicsTab by rememberSaveable { mutableIntStateOf(0) }
  var requestedAcademicsClassFilter by rememberSaveable { mutableStateOf<String?>(null) }
  var requestedAcademicsExamType by rememberSaveable { mutableStateOf<String?>(null) }
  var academicsTabNonce by rememberSaveable { mutableIntStateOf(0) }
  var requestedQuestionMode by rememberSaveable { mutableStateOf("editor") }
  var questionModeNonce by rememberSaveable { mutableIntStateOf(0) }
  var requestedOnlineClassesTab by rememberSaveable { mutableIntStateOf(0) }
  var onlineClassesTabNonce by rememberSaveable { mutableIntStateOf(0) }
  var requestedResultsTab by rememberSaveable { mutableIntStateOf(0) }
  var resultsTabNonce by rememberSaveable { mutableIntStateOf(0) }
  var requestedAttendanceClass by rememberSaveable { mutableStateOf<String?>(null) }
  var attendanceClassNonce by rememberSaveable { mutableIntStateOf(0) }
  var requestedWebsiteUrl by rememberSaveable { mutableStateOf(SchoolOfficialInfo.WEBSITE_BASE_URL) }
  var websiteUrlNonce by rememberSaveable { mutableIntStateOf(0) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

  val navigateTopLevel: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  LaunchedEffect(deepLinkNonce) {
    if (deepLinkNonce > 0) {
      when (deepLinkRoute) {
        ROUTE_ATTENDANCE -> {
          if (!deepLinkAttendanceClass.isNullOrBlank()) {
            requestedAttendanceClass = deepLinkAttendanceClass
            attendanceClassNonce++
          }
          navigateTopLevel(ROUTE_ATTENDANCE)
        }
        ROUTE_ACADEMICS -> {
          requestedAcademicsTab = deepLinkAcademicsTab.coerceIn(0, 5)
          academicsTabNonce++
          navigateTopLevel(ROUTE_ACADEMICS)
        }
        ROUTE_NOTICES -> navigateTopLevel(ROUTE_NOTICES)
        ROUTE_DASHBOARD -> navigateTopLevel(ROUTE_DASHBOARD)
      }
    }
  }

  // Enforce strict Role-Based route guards:
  // - Guardians cannot access Staff Attendance/Students/Reports.
  // - Admission Form is open for Guardians/Public, Teachers, and Admin.
  LaunchedEffect(userRole, currentRoute) {
    if (!userRole.isStaff &&
      (currentRoute == ROUTE_ATTENDANCE ||
        currentRoute == ROUTE_STUDENTS ||
        currentRoute == ROUTE_REPORTS)
    ) {
      navigateTopLevel(ROUTE_DASHBOARD)
    }
  }

  val primaryDestinations =
    when (userRole) {
      com.example.data.UserRole.ADMIN -> staffPrimaryDestinations
      com.example.data.UserRole.TEACHER ->
        staffPrimaryDestinations.filter { it.route != ROUTE_ADMISSION }
      com.example.data.UserRole.GUARDIAN -> guardianPrimaryDestinations
    }
  val railDestinations =
    when (userRole) {
      com.example.data.UserRole.ADMIN ->
        staffPrimaryDestinations +
          feesDestination +
          onlineClassesDestination +
          questionBuilderDestination +
          letterheadPadDestination +
          ageCalcDestination +
          secondaryStaffDestinations.filter { it.route != ROUTE_SETTINGS } +
          staffDestination +
          galleryDestination +
          settingsDestination
      com.example.data.UserRole.TEACHER ->
        staffPrimaryDestinations.filter { it.route != ROUTE_ADMISSION } +
          admissionDestination +
          feesDestination +
          onlineClassesDestination +
          questionBuilderDestination +
          letterheadPadDestination +
          ageCalcDestination +
          secondaryStaffDestinations.filter { it.route != ROUTE_SETTINGS } +
          staffDestination +
          galleryDestination +
          settingsDestination
      com.example.data.UserRole.GUARDIAN ->
        guardianPrimaryDestinations +
          admissionDestination +
          feesDestination +
          onlineClassesDestination +
          questionBuilderDestination +
          letterheadPadDestination +
          ageCalcDestination +
          staffDestination +
          galleryDestination +
          settingsDestination
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 600.dp

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        if (!isExpanded) {
          val isSecondary =
            currentRoute == ROUTE_REPORTS ||
              currentRoute == ROUTE_SETTINGS ||
              currentRoute == ROUTE_STAFF ||
              currentRoute == ROUTE_GALLERY ||
              currentRoute == ROUTE_FEES ||
              currentRoute == ROUTE_AGE_CALC ||
              currentRoute == ROUTE_WEBSITE ||
              currentRoute == ROUTE_ONLINE_CLASSES ||
              currentRoute == ROUTE_LETTERHEAD_PAD ||
              currentRoute == ROUTE_QUESTION_BUILDER ||
              (userRole != com.example.data.UserRole.ADMIN && currentRoute == ROUTE_ADMISSION) ||
              (userRole.isStaff &&
                (currentRoute == ROUTE_NOTICES ||
                  currentRoute == ROUTE_ACADEMICS))
          if (isSecondary) {
            CenterAlignedTopAppBar(
              title = {
                Text(
                  text =
                    when (currentRoute) {
                      ROUTE_ADMISSION -> stringResource(R.string.nav_admission)
                      ROUTE_NOTICES -> stringResource(R.string.nav_notices)
                      ROUTE_ACADEMICS -> stringResource(R.string.nav_academics)
                      ROUTE_REPORTS -> stringResource(R.string.nav_reports)
                      ROUTE_WEBSITE -> stringResource(R.string.nav_website)
                      ROUTE_STAFF -> stringResource(R.string.nav_staff)
                      ROUTE_GALLERY -> stringResource(R.string.nav_gallery)
                      ROUTE_FEES -> stringResource(R.string.nav_fees)
                      ROUTE_AGE_CALC -> stringResource(R.string.nav_age_calc)
                      ROUTE_ONLINE_CLASSES -> stringResource(R.string.nav_online_classes)
                      ROUTE_LETTERHEAD_PAD -> stringResource(R.string.nav_letterhead_pad)
                      ROUTE_QUESTION_BUILDER -> stringResource(R.string.nav_question_builder)
                      else -> stringResource(R.string.nav_settings)
                    },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              navigationIcon = {
                IconButton(
                  onClick = { navController.popBackStack() },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                  )
                }
              },
              colors =
                TopAppBarDefaults.centerAlignedTopAppBarColors(
                  containerColor = MaterialTheme.colorScheme.surface
                ),
            )
          } else {
            TopAppBar(
              title = {
                Text(
                  text = stringResource(R.string.school_title_bn),
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              actions = {
                if (userRole.isStaff) {
                  IconButton(
                    onClick = { navigateTopLevel(ROUTE_NOTICES) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("top_notices_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Campaign,
                      contentDescription = stringResource(R.string.cd_notices),
                    )
                  }
                  IconButton(
                    onClick = { navigateTopLevel(ROUTE_ACADEMICS) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("top_academics_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.MenuBook,
                      contentDescription = stringResource(R.string.cd_academics),
                    )
                  }
                  IconButton(
                    onClick = { navigateTopLevel(ROUTE_REPORTS) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("top_reports_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Assessment,
                      contentDescription = stringResource(R.string.cd_reports),
                    )
                  }
                }
                if (!userRole.isStaff) {
                  IconButton(
                    onClick = { navigateTopLevel(ROUTE_ADMISSION) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("top_admission_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.HowToReg,
                      contentDescription = stringResource(R.string.cd_admission),
                    )
                  }
                }
                IconButton(
                  onClick = { navigateTopLevel(ROUTE_GALLERY) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("top_gallery_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = stringResource(R.string.cd_gallery),
                  )
                }
                IconButton(
                  onClick = { navigateTopLevel(ROUTE_STAFF) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("top_staff_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = stringResource(R.string.cd_staff),
                  )
                }
                IconButton(
                  onClick = { navigateTopLevel(ROUTE_SETTINGS) },
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("top_settings_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                  )
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.surface
                ),
            )
          }
        }
      },
      bottomBar = {
        if (!isExpanded && currentRoute in primaryDestinations.map { it.route }) {
          NavigationBar {
            primaryDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              val label = stringResource(dest.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag("nav_${dest.route}"),
              )
            }
          }
        }
      },
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isExpanded) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            railDestinations.forEach { dest ->
              val selected = currentRoute == dest.route
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
        }

        var liveBannerContainerSize by remember { mutableStateOf(IntSize.Zero) }
        var liveBannerCardSize by remember { mutableStateOf(IntSize.Zero) }
        var liveBannerDragX by remember { mutableFloatStateOf(liveBannerOffset.first) }
        var liveBannerDragY by remember { mutableFloatStateOf(liveBannerOffset.second) }

        LaunchedEffect(liveBannerOffset, liveBannerPositionTop) {
          liveBannerDragX = liveBannerOffset.first
          liveBannerDragY = liveBannerOffset.second
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(
            modifier =
              Modifier.widthIn(max = 880.dp)
                .fillMaxSize()
                .onSizeChanged { liveBannerContainerSize = it },
          ) {
            NavHost(
              navController = navController,
              startDestination = ROUTE_DASHBOARD,
            ) {
              composable(ROUTE_DASHBOARD) {
                DashboardScreen(
                  userRole = userRole,
                  userEmail = userEmail,
                  studentsState = studentsState,
                  attendanceState = attendanceState,
                  applicationsState = applicationsState,
                  noticesState = noticesState,
                  classRoutinesState = classRoutinesState,
                  examRoutinesState = examRoutinesState,
                  examSyllabiState = examSyllabiState,
                  consecutiveAbsenceAlerts = consecutiveAbsenceAlerts,
                  todayTeacherClasses = todayTeacherClasses,
                  guardianSearchState = guardianSearchState,
                  savedGuardianQuery = savedGuardianQuery,
                  savedGuardianClass = savedGuardianClass,
                  headTeacherProfile = headTeacherProfile,
                  liveRoutineSnapshot = liveRoutineSnapshot,
                  galleryPhotosState = galleryPhotosState,
                  appUpdateConfig = appUpdateConfig,
                  examInstructionsConfig = examInstructionsConfig,
                  dashboardNotificationConfig = dashboardNotificationConfig,
                  dashboardNoticeItems = dashboardNoticeItems,
                  onToggleDashboardNotifications = viewModel::setDashboardNotificationsEnabled,
                  onMoveDashboardNoticeUp = viewModel::moveDashboardNotificationUp,
                  onMoveDashboardNoticeDown = viewModel::moveDashboardNotificationDown,
                  onDismissDashboardNotice = viewModel::dismissDashboardNotification,
                  onRestoreDashboardNotifications = viewModel::restoreDashboardNotifications,
                  onSearchGuardianChild = { q, cls, date ->
                    viewModel.searchGuardianChild(q, cls, date)
                  },
                  onRefreshGuardianChild = viewModel::refreshSavedChildAttendance,
                  onClearSavedGuardianChild = viewModel::clearSavedChildLookup,
                  onNavigateToAttendance = { navigateTopLevel(ROUTE_ATTENDANCE) },
                  onNavigateToAdmission = { navigateTopLevel(ROUTE_ADMISSION) },
                  onNavigateToNotices = { navigateTopLevel(ROUTE_NOTICES) },
                  onNavigateToAcademicsTab = { tab ->
                    requestedAcademicsTab = tab
                    requestedAcademicsClassFilter = null
                    requestedAcademicsExamType = null
                    academicsTabNonce++
                    navigateTopLevel(ROUTE_ACADEMICS)
                  },
                  onNavigateToExamRoutine = { clsFilter, examType ->
                    requestedAcademicsTab = 1
                    requestedAcademicsClassFilter = clsFilter
                    requestedAcademicsExamType = examType
                    academicsTabNonce++
                    navigateTopLevel(ROUTE_ACADEMICS)
                  },
                  onNavigateToGuardianLookup = {
                    requestedResultsTab = 2
                    resultsTabNonce++
                    navigateTopLevel(ROUTE_RESULTS)
                  },
                  onNavigateToStaffDirectory = { navigateTopLevel(ROUTE_STAFF) },
                  onNavigateToGallery = { navigateTopLevel(ROUTE_GALLERY) },
                  onNavigateToFees = { navigateTopLevel(ROUTE_FEES) },
                  onNavigateToAgeCalculator = { navigateTopLevel(ROUTE_AGE_CALC) },
                  onNavigateToWebsite = { url ->
                    requestedWebsiteUrl = url
                    websiteUrlNonce++
                    navigateTopLevel(ROUTE_WEBSITE)
                  },
                  onNavigateToOnlineClasses = {
                    requestedOnlineClassesTab = 0
                    onlineClassesTabNonce++
                    navigateTopLevel(ROUTE_ONLINE_CLASSES)
                  },
                  onNavigateToCctvMonitor = {
                    if (userRole == com.example.data.UserRole.ADMIN) {
                      requestedOnlineClassesTab = 2
                      onlineClassesTabNonce++
                      navigateTopLevel(ROUTE_ONLINE_CLASSES)
                    } else {
                      viewModel.showMessage("শুধু প্রধান শিক্ষক (Admin) সিসি ক্যামেরা দেখতে পারবেন।")
                    }
                  },
                  onNavigateToLetterheadPad = { navigateTopLevel(ROUTE_LETTERHEAD_PAD) },
                  onNavigateToQuestionBuilder = { navigateTopLevel(ROUTE_QUESTION_BUILDER) },
                  onNavigateToQuestionBuilderMode = { mode ->
                    requestedQuestionMode = mode
                    questionModeNonce++
                    navigateTopLevel(ROUTE_QUESTION_BUILDER)
                  },
                  onCheckForUpdateAndSync = viewModel::checkForAppUpdateAndSync,
                  onOpenSettings = { navigateTopLevel(ROUTE_SETTINGS) },
                  onPreviewFloatingPeriodAlert = viewModel::showLivePeriodOverlayPreview,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_ATTENDANCE) {
                AttendanceScreen(
                  studentsState = studentsState,
                  attendanceState = attendanceState,
                  pendingSyncDocIds = attendancePendingDocIds,
                  isFromCache = attendanceFromCache,
                  isBusy = isBusy,
                  defaultClass = ownStaffMember?.assignedClass ?: "৬",
                  requestedClass = requestedAttendanceClass,
                  classRequestNonce = attendanceClassNonce,
                  isAssistantTeacher = userRole == com.example.data.UserRole.TEACHER,
                  canViewPhone = userRole == com.example.data.UserRole.ADMIN,
                  onSaveAttendance = viewModel::saveAttendance,
                )
              }
              composable(ROUTE_STUDENTS) {
                StudentsScreen(
                  studentsState = studentsState,
                  isBusy = isBusy,
                  canEdit = userRole.canEditSchoolData,
                  canViewPhone = userRole == com.example.data.UserRole.ADMIN,
                  onAddStudent = viewModel::addStudent,
                  onUpdateStudent = viewModel::updateStudent,
                  onDeleteStudent = viewModel::deleteStudent,
                  onSync2026Roster = viewModel::sync2026Roster,
                  promotionHistory = promotionHistory,
                  canRollbackPromotion =
                    lastPromotionSnapshot?.let {
                      it.previousClassByStudentId.isNotEmpty() || it.previousRollByStudentId.isNotEmpty()
                    } == true,
                  lastPromotionSummary = lastPromotionSnapshot?.summaryText.orEmpty(),
                  onPromoteClasses = viewModel::promoteStudentsAfterAnnualExam,
                  onRollbackPromotion = viewModel::rollbackLastPromotion,
                  onOpenMeritRollPromotion = {
                    if (userRole == com.example.data.UserRole.ADMIN) {
                      requestedResultsTab = 3
                      resultsTabNonce++
                      navigateTopLevel(ROUTE_RESULTS)
                    } else {
                      viewModel.showMessage("শুধু প্রধান শিক্ষক (Admin) মেধা ও রোল সেকশন ব্যবহার করতে পারবেন।")
                    }
                  },
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_ADMISSION) {
                if (userRole != com.example.data.UserRole.ADMIN) {
                  BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                }
                AdmissionScreen(
                  applicationsState = applicationsState,
                  studentsState = studentsState,
                  isBusy = isBusy,
                  canReview = userRole.canEditSchoolData,
                  isStaff = userRole.isStaff,
                  onSubmitAdmission = viewModel::submitAdmission,
                  onApproveApplication = viewModel::approveApplication,
                  onRejectApplication = viewModel::rejectApplication,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_RESULTS) {
                val examRoutines = (examRoutinesState as? UiState.Success)?.data ?: emptyList()
                val subjectMarksSheets = (subjectMarksSheetsState as? UiState.Success)?.data ?: emptyList()
                val teacherAssignments = (teacherAssignmentsState as? UiState.Success)?.data ?: emptyList()
                val staffMembers = (staffDirectoryState as? UiState.Success)?.data ?: emptyList()
                ResultsScreen(
                  userRole = userRole,
                  studentsState = studentsState,
                  resultsState = resultsState,
                  examRoutines = examRoutines,
                  authorizedSubjects = authorizedTeacherSubjects,
                  subjectMarksSheets = subjectMarksSheets,
                  teacherAssignments = teacherAssignments,
                  staffMembers = staffMembers,
                  examInstructionsConfig = examInstructionsConfig,
                  guardianSearchState = guardianSearchState,
                  onSearchGuardianChild = { q, cls, date ->
                    viewModel.searchGuardianChild(q, cls, date)
                  },
                  onResetGuardianSearch = viewModel::resetGuardianSearch,
                  savedGuardianQuery = savedGuardianQuery,
                  savedGuardianClass = savedGuardianClass,
                  onClearSavedGuardianChild = viewModel::clearSavedChildLookup,
                  requestedTab = requestedResultsTab,
                  requestNonce = resultsTabNonce,
                  isBusy = isBusy,
                  onSaveSubjectMarksSheet = { cls, exam, subKey, entries, lockSheet ->
                    viewModel.saveSubjectMarksSheet(cls, exam, subKey, entries, lockSheet)
                  },
                  onToggleSubjectSheetLock = viewModel::setSubjectMarksSheetLocked,
                  onDeleteSubjectMarksSheet = viewModel::deleteSubjectMarksSheet,
                  onMergeSubjectMarksSheet = { sheet, publish ->
                    viewModel.mergeSubjectMarksSheetToExamResults(sheet, publish)
                  },
                  onSaveTeacherAssignment = { email, name, cls, subKey ->
                    viewModel.saveTeacherSubjectAssignment(email, name, cls, subKey)
                  },
                  onDeleteTeacherAssignment = viewModel::deleteTeacherSubjectAssignment,
                  onExportSubjectMarksCsv = viewModel::exportSubjectMarksCsv,
                  onExportSubjectMarksBackupJson = viewModel::exportSubjectMarksBackupJson,
                  onImportSubjectMarksBackupJson = viewModel::importSubjectMarksBackupJson,
                  onToggleResultPublish = viewModel::setExamResultPublished,
                  onBulkPublishExam = viewModel::publishExamResultsForExam,
                  onSaveMeritMarksBatch = viewModel::saveMeritMarksBatch,
                  onApplyMeritRollPromotion = viewModel::applyMeritRollPromotion,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_NOTICES) {
                if (userRole.isStaff) {
                  BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                }
                NoticesScreen(
                  noticesState = noticesState,
                  canEdit = userRole.canEditSchoolData,
                  isBusy = isBusy,
                  onSaveNotice = viewModel::saveNotice,
                  onDeleteNotice = viewModel::deleteNotice,
                )
              }
              composable(ROUTE_ACADEMICS) {
                if (userRole.isStaff) {
                  BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                }
                val staffMembers = (staffDirectoryState as? UiState.Success)?.data ?: emptyList()
                AcademicsScreen(
                  classRoutinesState = classRoutinesState,
                  examRoutinesState = examRoutinesState,
                  examSyllabiState = examSyllabiState,
                  lessonTopicsState = lessonTopicsState,
                  sscCoachingState = sscCoachingRoutinesState,
                  sscCoachingLogsState = sscCoachingLogsState,
                  chapterNotesState = chapterNotesState,
                  examInstructionsConfig = examInstructionsConfig,
                  topicAiAnswerState = topicAiAnswerState,
                  staffMembers = staffMembers,
                  requestedTab = requestedAcademicsTab,
                  requestedClassFilter = requestedAcademicsClassFilter,
                  requestedExamType = requestedAcademicsExamType,
                  requestNonce = academicsTabNonce,
                  isBusy = isBusy,
                  canEdit = userRole.canEditSchoolData,
                  canEditLesson = userRole.isStaff,
                  onSaveClassRoutine = viewModel::saveClassRoutineSlot,
                  onDeleteClassRoutine = viewModel::deleteClassRoutineSlot,
                  onSaveExamRoutine = viewModel::saveExamRoutineEntry,
                  onDeleteExamRoutine = viewModel::deleteExamRoutineEntry,
                  onSaveExamSyllabus = viewModel::saveExamSyllabusEntry,
                  onDeleteExamSyllabus = viewModel::deleteExamSyllabusEntry,
                  onSaveLessonTopic = viewModel::saveLessonTopic,
                  onDeleteLessonTopic = viewModel::deleteLessonTopic,
                  onSaveSscCoaching = viewModel::saveSscCoachingSlot,
                  onDeleteSscCoaching = viewModel::deleteSscCoachingSlot,
                  onRecordSscCoachingLog = { slot, status, note ->
                    viewModel.recordSscCoachingLog(slot = slot, status = status, note = note)
                  },
                  onDeleteSscCoachingLog = viewModel::deleteSscCoachingLog,
                  onSaveRoutineInstructions = viewModel::saveExamRoutineInstructions,
                  onResetRoutineInstructions = { onDone ->
                    viewModel.resetExamInstructions(routine = true, admit = false, onSuccess = onDone)
                  },
                  onSaveChapterNote = viewModel::saveChapterNote,
                  onDeleteChapterNote = viewModel::deleteChapterNote,
                  onAskAiTopicAnswer = viewModel::askAiForTopicAnswer,
                  onClearTopicAiAnswer = viewModel::clearTopicAiAnswer,
                  onSyncPdfRoutine = viewModel::syncPdfClassRoutines,
                  onSyncAnnualExamRoutine = viewModel::syncAnnualExamRoutines,
                  onSyncNirbachoniExamRoutine = viewModel::syncNirbachoniExamRoutines,
                  onSyncSyllabi2026 = viewModel::syncSyllabi2026,
                  onSyncSscCoaching = viewModel::syncSscCoachingRoutine,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_REPORTS) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                ReportsScreen(
                  studentsState = studentsState,
                  attendanceState = attendanceState,
                  buildCsv = viewModel::buildAttendanceCsv,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_WEBSITE) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                SchoolPortalScreen(
                  isAdmin = userRole.canEditSchoolData,
                  headTeacherProfile = headTeacherProfile,
                  initialPortalUrl = requestedWebsiteUrl,
                  portalUrlNonce = websiteUrlNonce,
                  onNavigateToClassRoutine = {
                    requestedAcademicsTab = 0
                    academicsTabNonce++
                    navigateTopLevel(ROUTE_ACADEMICS)
                  },
                  onNavigateToAdmission = { navigateTopLevel(ROUTE_ADMISSION) },
                  onNavigateToNotices = { navigateTopLevel(ROUTE_NOTICES) },
                  onNavigateToResults = { navigateTopLevel(ROUTE_RESULTS) },
                  onNavigateToStaffDirectory = { navigateTopLevel(ROUTE_STAFF) },
                  onNavigateToGallery = { navigateTopLevel(ROUTE_GALLERY) },
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_ONLINE_CLASSES) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                OnlineClassesScreen(
                  userRole = userRole,
                  currentUserId = currentUserId,
                  defaultTeacherName = ownStaffMember?.name?.takeIf { it.isNotBlank() } ?: userName.orEmpty(),
                  onlineClassesState = onlineClassesState,
                  recordedClassesState = recordedClassesState,
                  camerasState = classroomCamerasState,
                  liveRoutineSnapshot = liveRoutineSnapshot,
                  lessonTopicsState = lessonTopicsState,
                  studentsState = studentsState,
                  attendanceState = attendanceState,
                  requestedTab = requestedOnlineClassesTab,
                  requestNonce = onlineClassesTabNonce,
                  isBusy = isBusy,
                  onSaveOnlineClass = viewModel::saveOnlineClass,
                  onDeleteOnlineClass = viewModel::deleteOnlineClass,
                  onSaveRecordedClass = viewModel::saveRecordedClass,
                  onDeleteRecordedClass = viewModel::deleteRecordedClass,
                  onSaveCamera = viewModel::saveClassroomCamera,
                  onDeleteCamera = viewModel::deleteClassroomCamera,
                  onSyncDefaultCameras = viewModel::syncDefaultClassroomCameras,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_LETTERHEAD_PAD) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                LetterheadPadScreen(
                  userRole = userRole,
                  letterheadDocsState = letterheadDocsState,
                  isBusy = isBusy,
                  onSaveDocument = viewModel::saveLetterheadDocument,
                  onDeleteDocument = viewModel::deleteLetterheadDocument,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_QUESTION_BUILDER) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                QuestionBuilderScreen(
                  userRole = userRole,
                  liveQuizSessionsState = liveQuizSessionsState,
                  liveQuizSubmissionsState = liveQuizSubmissionsState,
                  savedQuestionPapersState = savedQuestionPapersState,
                  aiQuestionGenState = aiQuestionGenState,
                  isBusy = isBusy,
                  requestedMode = requestedQuestionMode,
                  modeRequestNonce = questionModeNonce,
                  onGenerateAiQuestions = viewModel::generateAiQuestions,
                  onGenerateAiWorkflow = viewModel::generateAiQuestionsForWorkflow,
                  onGenerateLiveQuizMcqs = viewModel::generateAiQuestionsForLiveQuiz,
                  onExtractAiFromImage = viewModel::extractAiQuestionsFromUri,
                  onClearAiState = viewModel::clearAiQuestionState,
                  onSaveLiveSession = viewModel::saveLiveQuizSession,
                  onSubmitLiveAttempt = viewModel::submitLiveQuizAttempt,
                  onResetLiveSubmissions = viewModel::resetLiveQuizSubmissions,
                  onSaveQuestionPaper = viewModel::saveQuestionPaper,
                  onDeleteQuestionPaper = viewModel::deleteQuestionPaper,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_GALLERY) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                PhotoGalleryScreen(
                  userRole = userRole,
                  galleryPhotosState = galleryPhotosState,
                  isBusy = isBusy,
                  onSavePhoto = viewModel::saveGalleryPhoto,
                  onDeletePhoto = viewModel::deleteGalleryPhoto,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_STAFF) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                StaffDirectoryScreen(
                  userRole = userRole,
                  headTeacherProfile = headTeacherProfile,
                  staffProfilesState = publicStaffProfilesState,
                  isBusy = isBusy,
                  onSaveHeadTeacher = viewModel::saveHeadTeacherProfile,
                  onSavePublicStaff = viewModel::savePublicStaffProfile,
                  onDeletePublicStaff = viewModel::deletePublicStaffProfile,
                  onSyncWebsiteStaff = viewModel::syncWebsiteStaffProfiles,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_FEES) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                val studentsList = (studentsState as? UiState.Success)?.data ?: emptyList()
                val examRoutinesList = (examRoutinesState as? UiState.Success)?.data ?: emptyList()
                FeePaymentScreen(
                  userRole = userRole,
                  paymentAccountsConfig = paymentAccountsConfig,
                  examInstructionsConfig = examInstructionsConfig,
                  feePaymentsState = feePaymentsState,
                  students = studentsList,
                  examRoutines = examRoutinesList,
                  guardianSearchState = guardianSearchState,
                  isBusy = isBusy,
                  onSavePaymentAccountsConfig = viewModel::savePaymentAccountsConfig,
                  onSaveAdmitInstructions = viewModel::saveAdmitCardInstructions,
                  onResetAdmitInstructions = { onDone ->
                    viewModel.resetExamInstructions(routine = false, admit = true, onSuccess = onDone)
                  },
                  onSubmitFeePayment = viewModel::submitFeePayment,
                  onVerifyOrRejectFeePayment = viewModel::verifyOrRejectFeePayment,
                  onDeleteFeePayment = viewModel::deleteFeePayment,
                  onFeedback = viewModel::showMessage,
                )
              }
              composable(ROUTE_AGE_CALC) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                AgeCalculatorScreen()
              }
              composable(ROUTE_SETTINGS) {
                BackHandler { navigateTopLevel(ROUTE_DASHBOARD) }
                SettingsScreen(
                  userEmail = userEmail,
                  userName = userName,
                  isEmailVerified = isEmailVerified,
                  userRole = userRole,
                  pinSettings = pinSettings,
                  notificationSettings = notificationSettings,
                  staffDirectoryState = staffDirectoryState,
                  appUpdateConfig = appUpdateConfig,
                  isBusy = isBusy,
                  onToggleExamReminders = viewModel::setExamRemindersEnabled,
                  onToggleSyllabusAlerts = viewModel::setSyllabusAlertsEnabled,
                  onToggleAbsenceAlerts = viewModel::setAbsenceAlertsEnabled,
                  onToggleClassPeriodAlerts = viewModel::setClassPeriodAlertsEnabled,
                  onToggleAllTeachersPeriodAlerts = viewModel::setAllTeachersPeriodAlertsEnabled,
                  onToggleGuardianPeriodAlerts = viewModel::setGuardianPeriodAlertsEnabled,
                  onToggleNoticeAlerts = viewModel::setNoticeAlertsEnabled,
                  onChangePeriodLeadMinutes = viewModel::setPeriodReminderLeadMinutes,
                  onChangeReminderDays = viewModel::setReminderDaysAhead,
                  onChangeNotificationClass = viewModel::setNotificationTargetClass,
                  onTriggerNotificationTest = viewModel::triggerNotificationCheckNow,
                  onAddStaffMember = viewModel::addStaffMember,
                  onRemoveStaffMember = viewModel::removeStaffMember,
                  onCheckForAppUpdateAndSync = viewModel::checkForAppUpdateAndSync,
                  onSaveAppUpdateConfig = viewModel::saveAppUpdateConfig,
                  onTogglePinLock = viewModel::setPinLockEnabled,
                  onToggleBiometricUnlock = viewModel::setBiometricUnlockEnabled,
                  onToggleScreenCaptureProtection = viewModel::setScreenCaptureProtectionEnabled,
                  onChangePin = viewModel::changePin,
                  onSignOut = onSignOut,
                  onFeedback = viewModel::showMessage,
                )
              }
            }

            val hideBannerForOverlap =
              activeFloatingPeriodAlert != null &&
                (floatingAlertPositionTop == liveBannerPositionTop) &&
                liveBannerDragY == 0f
            if (!hideBannerForOverlap) {
              val maxDx =
                ((liveBannerContainerSize.width - liveBannerCardSize.width).coerceAtLeast(0)) / 2f
              val minY =
                if (liveBannerPositionTop) 0f
                else -((liveBannerContainerSize.height - liveBannerCardSize.height - 16).coerceAtLeast(0)).toFloat()
              val maxY =
                if (liveBannerPositionTop) ((liveBannerContainerSize.height - liveBannerCardSize.height - 16).coerceAtLeast(0)).toFloat()
                else 0f
              val clampedX = liveBannerDragX.coerceIn(-maxDx, maxDx)
              val clampedY = liveBannerDragY.coerceIn(minY, maxY)

              LiveFloatingRoutineBanner(
                snapshot = liveRoutineSnapshot,
                onOpenFullRoutine = {
                  requestedAcademicsTab = 0
                  academicsTabNonce++
                  navigateTopLevel(ROUTE_ACADEMICS)
                },
                isPositionedTop = liveBannerPositionTop,
                onTogglePosition = {
                  liveBannerDragX = 0f
                  liveBannerDragY = 0f
                  viewModel.resetLiveBannerPosition()
                  viewModel.toggleLiveBannerPosition()
                },
                offsetX = clampedX,
                offsetY = clampedY,
                onDragBy = { dx, dy ->
                  val curMaxDx =
                    ((liveBannerContainerSize.width - liveBannerCardSize.width).coerceAtLeast(0)) / 2f
                  val curMinY =
                    if (liveBannerPositionTop) 0f
                    else -((liveBannerContainerSize.height - liveBannerCardSize.height - 16).coerceAtLeast(0)).toFloat()
                  val curMaxY =
                    if (liveBannerPositionTop) ((liveBannerContainerSize.height - liveBannerCardSize.height - 16).coerceAtLeast(0)).toFloat()
                    else 0f
                  liveBannerDragX = (liveBannerDragX + dx).coerceIn(-curMaxDx, curMaxDx)
                  liveBannerDragY = (liveBannerDragY + dy).coerceIn(curMinY, curMaxY)
                },
                onDragFinished = {
                  viewModel.saveLiveBannerOffset(liveBannerDragX, liveBannerDragY)
                },
                onResetPosition = {
                  liveBannerDragX = 0f
                  liveBannerDragY = 0f
                  viewModel.resetLiveBannerPosition()
                },
                modifier =
                  Modifier.align(if (liveBannerPositionTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .onSizeChanged { liveBannerCardSize = it },
              )
            }
          }
        }
      }
    }

    val todayIso = remember { SchoolFormatters.todayIsoDate() }
    FloatingPeriodAlertOverlay(
      alert = activeFloatingPeriodAlert,
      todayIso = todayIso,
      isStaff = userRole.isStaff,
      isPositionedTop = floatingAlertPositionTop,
      onTogglePosition = viewModel::toggleFloatingAlertPosition,
      onTakeAttendance = { targetCls ->
        requestedAttendanceClass = targetCls
        attendanceClassNonce++
        navigateTopLevel(ROUTE_ATTENDANCE)
      },
      onViewRoutine = {
        requestedAcademicsTab = 0
        academicsTabNonce++
        navigateTopLevel(ROUTE_ACADEMICS)
      },
      onDismiss = viewModel::dismissFloatingPeriodAlert,
      modifier = Modifier.align(if (floatingAlertPositionTop) Alignment.TopCenter else Alignment.BottomCenter),
    )
  }
}
