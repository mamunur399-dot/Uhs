package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppUpdateConfig
import com.example.data.NotificationSettings
import com.example.data.PRIMARY_HEAD_TEACHER_EMAIL
import com.example.data.SCHOOL_CLASSES
import com.example.data.SchoolFormatters
import com.example.data.StaffMember
import com.example.data.StaffPinSettings
import com.example.data.UserRole
import com.example.export.ExportedApkResult
import com.example.export.FileSaveHelper
import com.example.notifications.SchoolNotificationHelper
import com.example.security.AppCheckInitializer
import com.example.security.DeviceSecurityHelper
import com.example.security.SchoolOfficialInfo
import com.example.security.SchoolWebsiteSecurity
import com.example.ui.UiState
import com.example.ui.components.SchoolSocialContactsRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  userEmail: String?,
  userName: String?,
  isEmailVerified: Boolean = true,
  userRole: UserRole,
  pinSettings: StaffPinSettings,
  notificationSettings: NotificationSettings,
  staffDirectoryState: UiState<List<StaffMember>>,
  appUpdateConfig: AppUpdateConfig = AppUpdateConfig(),
  isBusy: Boolean,
  onToggleExamReminders: (Boolean) -> Unit,
  onToggleSyllabusAlerts: (Boolean) -> Unit,
  onToggleAbsenceAlerts: (Boolean) -> Unit,
  onToggleClassPeriodAlerts: (Boolean) -> Unit,
  onToggleAllTeachersPeriodAlerts: (Boolean) -> Unit,
  onToggleGuardianPeriodAlerts: (Boolean) -> Unit = {},
  onToggleNoticeAlerts: (Boolean) -> Unit = {},
  onChangePeriodLeadMinutes: (Int) -> Unit,
  onChangeReminderDays: (Int) -> Unit,
  onChangeNotificationClass: (String) -> Unit,
  onTriggerNotificationTest: () -> Unit,
  onAddStaffMember: (
    email: String,
    name: String,
    designation: String,
    assignedClass: String,
    role: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onRemoveStaffMember: (String) -> Unit,
  onCheckForAppUpdateAndSync: () -> Unit = {},
  onSaveAppUpdateConfig: (
    latestVersionCode: Long,
    latestVersionName: String,
    apkDownloadUrl: String,
    releaseNotesBn: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _ -> },
  onTogglePinLock: (Boolean) -> Unit,
  onToggleBiometricUnlock: (Boolean) -> Unit = {},
  onToggleScreenCaptureProtection: (Boolean) -> Unit = {},
  onChangePin: (
    oldPin: String,
    newPin: String,
    confirmPin: String,
    onComplete: (Boolean, String) -> Unit,
  ) -> Unit,
  onSignOut: () -> Unit,
  onFeedback: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val schoolColors = LocalSchoolColors.current
  val securityAudit =
    remember(context, isEmailVerified, pinSettings.screenCaptureProtectionEnabled) {
      DeviceSecurityHelper.inspectDeviceSecurity(
        context = context,
        isEmailVerified = isEmailVerified,
        screenCaptureProtected = pinSettings.screenCaptureProtectionEnabled,
      )
    }
  val deviceSecure = securityAudit.deviceLockScreenEnabled
  val canUseBiometric = securityAudit.biometricReady
  val isDebugBuild = securityAudit.isDebuggableBuild

  var hasNotifPermission by remember {
    mutableStateOf(SchoolNotificationHelper.hasNotificationPermission(context))
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted || SchoolNotificationHelper.hasNotificationPermission(context)
    }

  var teacherEmail by rememberSaveable { mutableStateOf("") }
  var teacherName by rememberSaveable { mutableStateOf("") }
  var teacherDesignation by rememberSaveable { mutableStateOf("সহকারী শিক্ষক") }
  var teacherAssignedClass by rememberSaveable { mutableStateOf("all") }
  var staffRoleSelection by rememberSaveable { mutableStateOf("teacher") }

  var showUpdateEditor by rememberSaveable { mutableStateOf(false) }
  var editVersionCode by rememberSaveable(appUpdateConfig.latestVersionCode) {
    mutableStateOf(appUpdateConfig.latestVersionCode.toString())
  }
  var editVersionName by rememberSaveable(appUpdateConfig.latestVersionName) {
    mutableStateOf(appUpdateConfig.latestVersionName)
  }
  var editApkUrl by rememberSaveable(appUpdateConfig.apkDownloadUrl) {
    mutableStateOf(appUpdateConfig.apkDownloadUrl)
  }
  var editReleaseNotes by rememberSaveable(appUpdateConfig.releaseNotesBn) {
    mutableStateOf(appUpdateConfig.releaseNotesBn)
  }

  val scope = rememberCoroutineScope()
  var isExportingApk by remember { mutableStateOf(false) }
  var exportedApkResult by remember { mutableStateOf<ExportedApkResult?>(null) }
  val saveApkAsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FileSaveHelper.MIME_APK)) { uri ->
      val pending = exportedApkResult ?: return@rememberLauncherForActivityResult
      if (uri != null) {
        val copied = FileSaveHelper.copyFileToUri(context, pending.cacheFile, uri)
        onFeedback(
          if (copied) "APK ফাইল (${pending.fileName}) নির্বাচিত ফোল্ডারে সেভ হয়েছে!"
          else "APK ফাইলটি সেভ করা যায়নি।"
        )
      }
    }

  var oldPass by rememberSaveable { mutableStateOf("") }
  var newPass by rememberSaveable { mutableStateOf("") }
  var confirmPass by rememberSaveable { mutableStateOf("") }
  var statusMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Account & Role Badge Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = userName?.takeIf { it.isNotBlank() } ?: "ব্যবহারকারী অ্যাকাউন্ট",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = userEmail ?: "Google অ্যাকাউন্ট সংযুক্ত",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusBadge(
            text = userRole.labelBn,
            containerColor =
              when (userRole) {
                UserRole.ADMIN -> schoolColors.presentContainer
                UserRole.TEACHER -> MaterialTheme.colorScheme.primaryContainer
                UserRole.GUARDIAN -> MaterialTheme.colorScheme.secondaryContainer
              },
            contentColor =
              when (userRole) {
                UserRole.ADMIN -> schoolColors.onPresentContainer
                UserRole.TEACHER -> MaterialTheme.colorScheme.onPrimaryContainer
                UserRole.GUARDIAN -> MaterialTheme.colorScheme.onSecondaryContainer
              },
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_role_permissions_box"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "আপনার ব্যবহারের অনুমতি:",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                when (userRole) {
                  UserRole.ADMIN ->
                    "• প্রধান শিক্ষক (এডমিন): শিক্ষার্থী, ফলাফল (ব্যবহারিক নম্বরসহ), রুটিন, সিলেবাস, নোটিশ, ভর্তি ও অভিভাবকের মোবাইল নম্বর দেখা ও সম্পাদনা করতে পারবেন।"
                  UserRole.TEACHER ->
                    "• সহকারী শিক্ষক: শুধু শিক্ষার্থীদের দৈনিক হাজিরা নিতে এবং রুটিন, নোটিশ ও রিপোর্ট দেখতে পারবেন। তথ্য সম্পাদনা বা অভিভাবকের মোবাইল নম্বর দেখা এডমিনের জন্য সংরক্ষিত।"
                  UserRole.GUARDIAN ->
                    "• অভিভাবক / শিক্ষার্থী: সন্তানের উপস্থিতি, ফলাফল (PDF), নোটিশ বোর্ড, ক্লাস রুটিন ও স্কুলের ফেসবুক/জিমেইল/ওয়েবসাইট দেখতে পারবেন।"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (userRole == UserRole.GUARDIAN && !userEmail.isNullOrBlank()) {
              Text(
                text = "শিক্ষক হিসেবে হাজিরা নেওয়ার অনুমতি পেতে প্রধান শিক্ষক ($PRIMARY_HEAD_TEACHER_EMAIL)-কে আপনার Gmail ($userEmail) যুক্ত করতে বলুন।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("sign_out_btn"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.action_sign_out))
        }
      }
    }

    // 2. Local Notification & Exam / Syllabus Reminder Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = stringResource(R.string.cd_notifications),
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "নোটিফিকেশন ও রিমাইন্ডার",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "পরীক্ষা, সিলেবাস, ৩ দিন অনুপস্থিতি এবং আপনার Gmail-ভিত্তিক ক্লাস পিরিয়ড বিজ্ঞপ্তি।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
          Surface(
            color = schoolColors.lateContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "এই ডিভাইসে রিমাইন্ডার পাঠাতে বিজ্ঞপ্তির অনুমতি (Notification Permission) প্রয়োজন।",
                style = MaterialTheme.typography.bodySmall,
                color = schoolColors.onLateContainer,
              )
              Button(
                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("grant_notif_permission_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text("বিজ্ঞপ্তির অনুমতি দিন")
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("আসন্ন পরীক্ষার রিমাইন্ডার", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              text = "পরীক্ষার আগে নিয়মিত রিমাইন্ডার পাঠাবে",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = notificationSettings.examRemindersEnabled,
            onCheckedChange = onToggleExamReminders,
            modifier = Modifier.testTag("switch_exam_reminders"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("নতুন নোটিশ বিজ্ঞপ্তি", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              text = "বিদ্যালয়ের নতুন বা জরুরি নোটিশ প্রকাশিত হলেই নোটিফিকেশন পাবেন",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = notificationSettings.noticeAlertsEnabled,
            onCheckedChange = onToggleNoticeAlerts,
            modifier = Modifier.testTag("switch_notice_alerts"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("সিলেবাস হালনাগাদ বিজ্ঞপ্তি", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
              text = "নতুন বা পরিবর্তিত সিলেবাস প্রকাশ হলেই জানাবে",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = notificationSettings.syllabusAlertsEnabled,
            onCheckedChange = onToggleSyllabusAlerts,
            modifier = Modifier.testTag("switch_syllabus_alerts"),
          )
        }

        if (userRole.isStaff) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("একটানা ৩ দিন অনুপস্থিতি সতর্কতা", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = "কোনো শিক্ষার্থী টানা ৩+ দিন অনুপস্থিত থাকলে সতর্ক করবে",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = notificationSettings.absenceAlertsEnabled,
              onCheckedChange = onToggleAbsenceAlerts,
              modifier = Modifier.testTag("switch_absence_alerts"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("ক্লাস শুরুর ও পরবর্তী পিরিয়ড বিজ্ঞপ্তি (শুধু শিক্ষক)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = "শুধু শিক্ষকদের জন্য: কার ক্লাস কখন শুরু ও পরবর্তীতে কার ক্লাস আছে তা স্ক্রিনে ভেসে উঠবে (${userEmail ?: ""})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = notificationSettings.classPeriodAlertsEnabled,
              onCheckedChange = onToggleClassPeriodAlerts,
              modifier = Modifier.testTag("switch_class_period_alerts"),
            )
          }

          if (notificationSettings.classPeriodAlertsEnabled) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "সকল শিক্ষকের ও পরবর্তী পিরিয়ডের তালিকা দেখান",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "প্রতিটি পিরিয়ড শুরুর সময় কখন কার ক্লাস শুরু ও পরবর্তীতে কার ক্লাস আছে সব শিক্ষকের তালিকা স্ক্রিনে ভেসে উঠবে",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = notificationSettings.allTeachersPeriodAlertsEnabled,
                onCheckedChange = onToggleAllTeachersPeriodAlerts,
                modifier = Modifier.testTag("switch_all_teachers_period_alerts"),
              )
            }

            Text(
              text = "ক্লাস পিরিয়ডের কত আগে নোটিফিকেশন পাবেন:",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0 to "ক্লাস শুরুর সময় (০ মি.)", 5 to "৫ মিনিট আগে", 10 to "১০ মিনিট আগে").forEach { (mins, label) ->
                FilterChip(
                  selected = notificationSettings.periodReminderLeadMinutes == mins,
                  onClick = { onChangePeriodLeadMinutes(mins) },
                  label = { Text(label) },
                )
              }
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "প্রতি পিরিয়ডের ক্লাস বিজ্ঞপ্তি",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "কোন পিরিয়ডে কোন শ্রেণিতে কার ক্লাস আছে তা নোটিফিকেশনে পেতে চালু করুন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = notificationSettings.guardianPeriodAlertsEnabled,
              onCheckedChange = onToggleGuardianPeriodAlerts,
              modifier = Modifier.testTag("switch_guardian_period_alerts"),
            )
          }
        }

        Text(
          text = "কত দিন আগে থেকে রিমাইন্ডার পাবেন:",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(1, 3, 7).forEach { days ->
            FilterChip(
              selected = notificationSettings.reminderDaysAhead == days,
              onClick = { onChangeReminderDays(days) },
              label = { Text("$days দিন আগে") },
            )
          }
        }

        Text(
          text = "কোন শ্রেণির নোটিফিকেশন:",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = notificationSettings.targetClass == "all",
            onClick = { onChangeNotificationClass("all") },
            label = { Text("সকল শ্রেণি") },
          )
          SCHOOL_CLASSES.forEach { cls ->
            FilterChip(
              selected = notificationSettings.targetClass == cls,
              onClick = { onChangeNotificationClass(cls) },
              label = { Text(SchoolFormatters.formatClassLabel(cls)) },
            )
          }
        }

        OutlinedButton(
          onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
              permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onTriggerNotificationTest()
            }
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("check_notifications_now_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("এখনই সকল নোটিফিকেশন যাচাই করুন")
        }
      }
    }

    // 3. Admin-Only Assistant Teacher Roster Management Card
    if (userRole == UserRole.ADMIN) {
      val staffList = (staffDirectoryState as? UiState.Success)?.data ?: emptyList()

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "শিক্ষক ও এডমিন ব্যবস্থাপনা (এডমিন)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "নতুন এডমিন বা সহকারী শিক্ষকের Gmail যুক্ত করুন। 'এডমিন' ভূমিকা দিলে তিনি সব তথ্য সম্পাদনা করতে পারবেন; 'সহকারী শিক্ষক' শুধু হাজিরা নিতে পারবেন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text = "ব্যবহারকারীর ভূমিকা নির্বাচন:",
            style = MaterialTheme.typography.labelLarge,
          )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = staffRoleSelection == "teacher",
              onClick = {
                staffRoleSelection = "teacher"
                if (teacherDesignation == "এডমিন / প্রধান শিক্ষক") {
                  teacherDesignation = "সহকারী শিক্ষক"
                }
              },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.testTag("role_select_teacher"),
            ) {
              Text("সহকারী শিক্ষক", maxLines = 1)
            }
            SegmentedButton(
              selected = staffRoleSelection == "admin",
              onClick = {
                staffRoleSelection = "admin"
                if (teacherDesignation == "সহকারী শিক্ষক") {
                  teacherDesignation = "এডমিন"
                }
              },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.testTag("role_select_admin"),
            ) {
              Text("নতুন এডমিন", maxLines = 1)
            }
          }

          OutlinedTextField(
            value = teacherEmail,
            onValueChange = { teacherEmail = it },
            label = { Text(if (staffRoleSelection == "admin") "নতুন এডমিনের Gmail*" else "সহকারী শিক্ষকের Gmail*") },
            placeholder = { Text("user@gmail.com") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth().testTag("staff_email_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = teacherName,
              onValueChange = { teacherName = it },
              label = { Text("নাম") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("staff_name_input"),
            )
            OutlinedTextField(
              value = teacherDesignation,
              onValueChange = { teacherDesignation = it },
              label = { Text("পদবি") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }

          Text(
            text = "দায়িত্বপ্রাপ্ত শ্রেণি:",
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = teacherAssignedClass == "all",
              onClick = { teacherAssignedClass = "all" },
              label = { Text("সকল শ্রেণি") },
            )
            SCHOOL_CLASSES.forEach { cls ->
              FilterChip(
                selected = teacherAssignedClass == cls,
                onClick = { teacherAssignedClass = cls },
                label = { Text(SchoolFormatters.formatClassLabel(cls)) },
              )
            }
          }

          Button(
            onClick = {
              onAddStaffMember(
                teacherEmail,
                teacherName,
                teacherDesignation,
                teacherAssignedClass,
                staffRoleSelection,
              ) {
                teacherEmail = ""
                teacherName = ""
                teacherDesignation = if (staffRoleSelection == "admin") "এডমিন" else "সহকারী শিক্ষক"
                teacherAssignedClass = "all"
              }
            },
            enabled = !isBusy && teacherEmail.contains("@"),
            modifier = Modifier.fillMaxWidth().height(48.dp).minimumInteractiveComponentSize().testTag("add_staff_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (staffRoleSelection == "admin") "নতুন এডমিন যুক্ত করুন" else "সহকারী শিক্ষক যুক্ত করুন")
          }

          HorizontalDivider()

          Text(
            text = "প্রধান এডমিন: $PRIMARY_HEAD_TEACHER_EMAIL",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )

          if (staffList.isEmpty()) {
            Text(
              text = "এখনো কোনো অতিরিক্ত শিক্ষক বা এডমিন যুক্ত করা হয়নি।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            staffList.forEach { member ->
              val isMemberAdmin = member.role.lowercase() == "admin" || member.email.lowercase() == PRIMARY_HEAD_TEACHER_EMAIL
              Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = member.name.ifBlank { member.email },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      StatusBadge(
                        text = if (isMemberAdmin) "এডমিন" else "শিক্ষক",
                        containerColor =
                          if (isMemberAdmin) schoolColors.presentContainer
                          else MaterialTheme.colorScheme.primaryContainer,
                        contentColor =
                          if (isMemberAdmin) schoolColors.onPresentContainer
                          else MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                    Text(
                      text = "${member.email} • ${member.designation} (${if (member.assignedClass == "all") "সকল শ্রেণি" else SchoolFormatters.formatClassLabel(member.assignedClass)})",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (member.email.lowercase() != PRIMARY_HEAD_TEACHER_EMAIL) {
                    IconButton(
                      onClick = { onRemoveStaffMember(member.email) },
                      enabled = !isBusy,
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_remove_staff),
                        tint = MaterialTheme.colorScheme.error,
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

    // 4. Security Center & Privacy Controls (All Users)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth().testTag("security_center_card"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "শক্তিশালী নিরাপত্তা কেন্দ্র",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "তথ্য, ওয়েবসাইট ও অ্যাকাউন্ট সুরক্ষার অবস্থা",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusBadge(
            text = "${securityAudit.passedChecksCount}/${securityAudit.totalChecksCount} সুরক্ষিত",
            containerColor = schoolColors.presentContainer,
            contentColor = schoolColors.onPresentContainer,
          )
        }

        SecurityAuditCheckRow(
          label = AppCheckInitializer.activeProviderLabelBn.ifBlank {
            "Firebase App Check (Play Integrity) অ্যাটাস্টেশন সুরক্ষা"
          },
          active = securityAudit.appCheckEnabled,
        )
        SecurityAuditCheckRow(
          label = "যাচাইকৃত Google লগইন ও ক্লাউড Zero-Trust RBAC সুরক্ষা",
          active = securityAudit.isEmailVerified && !userEmail.isNullOrBlank(),
        )
        SecurityAuditCheckRow(
          label = "এনক্রিপ্টেড HTTPS সংযোগ (${SchoolOfficialInfo.WEBSITE_HOST}) ও ক্লিয়ারটেক্সট HTTP ব্লক",
          active = securityAudit.cleartextBlocked,
        )
        SecurityAuditCheckRow(
          label = "ডিভাইস ক্লাউড ব্যাকআপ ও অননুমোদিত ডেটা এক্সট্র্যাকশন ব্লক",
          active = securityAudit.backupDisabled,
        )
        SecurityAuditCheckRow(
          label =
            if (securityAudit.debuggerAttached) "সতর্কতা: ডিবাগার সংযুক্ত শনাক্ত হয়েছে"
            else "অ্যান্টি-ট্যাম্পারিং: কোনো ডিবাগার সংযুক্ত নেই",
          active = !securityAudit.debuggerAttached,
        )
        SecurityAuditCheckRow(
          label =
            if (securityAudit.rootOrTestKeysDetected) "সতর্কতা: রুট বা টেস্ট-কী পরিবেশ শনাক্ত হয়েছে"
            else "ডিভাইস অখণ্ডতা (রুট / অননুমোদিত সিস্টেম মুক্ত)",
          active = !securityAudit.rootOrTestKeysDetected,
        )
        SecurityAuditCheckRow(
          label = "ডিভাইস স্ক্রিন-লক এবং ফিঙ্গারপ্রিন্ট / পিন সুরক্ষা",
          active = securityAudit.deviceLockScreenEnabled,
        )
        SecurityAuditCheckRow(
          label = "পেমেন্ট হিসাব নম্বর মাস্কিং (PIN ছাড়া শুধু TrxID যাচাই)",
          active = true,
        )
        SecurityAuditCheckRow(
          label =
            if (isDebugBuild) "প্রিভিউ/ডিবাগ বিল্ড মোড (রিলিজ সাইনিং আলাদা)"
            else "রিলিজ-যাচাইকৃত অ্যাপ পরিবেশ",
          active = !isDebugBuild,
        )
        SecurityAuditCheckRow(
          label =
            if (securityAudit.signingIntegrityValid) "অ্যাপ সাইনিং সার্টিফিকেট (SHA-256) অখণ্ডতা যাচাইকৃত"
            else "সতর্কতা: সাইনিং সার্টিফিকেট অসংগতিপূর্ণ",
          active = securityAudit.signingIntegrityValid,
        )
        SecurityAuditCheckRow(
          label =
            if (!securityAudit.hookingFrameworkDetected) "অ্যান্টি-হুকিং সুরক্ষা (Frida / Xposed / Substrate মুক্ত)"
            else "সতর্কতা: রানটাইম হুকিং ফ্রেমওয়ার্ক শনাক্ত হয়েছে",
          active = !securityAudit.hookingFrameworkDetected,
        )

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.ScreenshotMonitor,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "স্ক্রিনশট ও স্ক্রিন রেকর্ডিং ব্লক",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "গোপন পিন, শিক্ষার্থী ও ফলাফলের স্ক্রিনশট বা রেকর্ডিং সুরক্ষা চালু রাখে",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = pinSettings.screenCaptureProtectionEnabled,
            onCheckedChange = onToggleScreenCaptureProtection,
            modifier = Modifier.testTag("screen_capture_protection_switch"),
          )
        }
      }
    }

    // 5. Staff PIN Lock, Biometric & Salted Credential Card (Staff Only)
    if (userRole.isStaff) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text("স্টাফ অ্যাপ লক (PBKDF2 সুরক্ষিত)", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "অ্যাপ খোলার সময় পিন যাচাই ও ৫ বার ভুলে স্বয়ংক্রিয় লকআউট সুরক্ষা",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = pinSettings.pinLockEnabled,
              onCheckedChange = onTogglePinLock,
              modifier = Modifier.testTag("pin_lock_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = "ফিঙ্গারপ্রিন্ট / ডিভাইস স্ক্রিন-লক আনলক",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text =
                    if (deviceSecure) "ফোনের বায়োমেট্রিক বা স্ক্রিন পিন দিয়ে দ্রুত আনলক"
                    else "ফোনে স্ক্রিন-লক সেট করা থাকলে এটি ব্যবহার করা যাবে",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = pinSettings.biometricUnlockEnabled,
              enabled = canUseBiometric,
              onCheckedChange = onToggleBiometricUnlock,
              modifier = Modifier.testTag("biometric_unlock_switch"),
            )
          }

          if (!pinSettings.isCustomPinSet) {
            Surface(
              color = schoolColors.lateContainer,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "নিরাপত্তা পরামর্শ: ডিফল্ট পিন (1234) বদলে নিচে কমপক্ষে ৪ অক্ষরের নিজস্ব শক্তিশালী পিন সেট করুন।",
                style = MaterialTheme.typography.labelMedium,
                color = schoolColors.onLateContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          HorizontalDivider()

          Text(
            text = "পিন / পাসওয়ার্ড পরিবর্তন",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "বর্তমান পাসওয়ার্ড দিয়ে যাচাই করে নতুন শক্তিশালী পিন নির্ধারণ করুন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          OutlinedTextField(
            value = oldPass,
            onValueChange = { oldPass = it },
            label = { Text("বর্তমান পাসওয়ার্ড") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().testTag("old_pass_input"),
          )

          OutlinedTextField(
            value = newPass,
            onValueChange = { newPass = it },
            label = { Text("নতুন শক্তিশালী পিন (কমপক্ষে ৪ অক্ষর)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().testTag("new_pass_input"),
          )

          OutlinedTextField(
            value = confirmPass,
            onValueChange = { confirmPass = it },
            label = { Text("নতুন পিন আবার লিখুন") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().testTag("confirm_pass_input"),
          )

          Button(
            onClick = {
              onChangePin(oldPass, newPass, confirmPass) { success, msg ->
                statusMsg = success to msg
                if (success) {
                  oldPass = ""
                  newPass = ""
                  confirmPass = ""
                }
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).minimumInteractiveComponentSize().testTag("change_pass_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("শক্তিশালী পিন সংরক্ষণ করুন")
          }

          statusMsg?.let { (isSuccess, msg) ->
            Surface(
              color =
                if (isSuccess) schoolColors.presentContainer else schoolColors.absentContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = msg,
                color =
                  if (isSuccess) schoolColors.onPresentContainer else schoolColors.onAbsentContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "দাপ্তরিক ফেসবুক, জিমেইল ও যোগাযোগ",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${SchoolOfficialInfo.NAME_BN} • EIIN: ${SchoolOfficialInfo.EIIN_BN}\nইমেইল: ${SchoolOfficialInfo.OFFICIAL_EMAIL} • হেল্পলাইন: ${SchoolOfficialInfo.HELPLINE_PHONE_DISPLAY}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SchoolSocialContactsRow(onFeedback = onFeedback)
      }
    }

    // 6. App Update & Live Cloud Data Sync Card
    val hasNewApkUpdate = appUpdateConfig.latestVersionCode > BuildConfig.VERSION_CODE.toLong()
    val safeConfiguredUpdateUrl =
      appUpdateConfig.apkDownloadUrl.trim().takeIf { SchoolWebsiteSecurity.isSafePublicHttpsUrl(it) }
    val activeUpdateShareUrl = safeConfiguredUpdateUrl ?: SchoolOfficialInfo.APP_SHARE_UPDATE_URL
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border =
        if (hasNewApkUpdate) BorderStroke(1.2.dp, schoolColors.present.copy(alpha = 0.4f))
        else null,
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth().testTag("settings_app_update_card"),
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
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "অ্যাপ আপডেট ও লাইভ ডাটা সিঙ্ক",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "বর্তমান সংস্করণ: v${BuildConfig.VERSION_NAME} (কোড ${BuildConfig.VERSION_CODE}) • সর্বশেষ: v${appUpdateConfig.latestVersionName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          StatusBadge(
            text = if (hasNewApkUpdate) "নতুন আপডেট" else "হালনাগাদ",
            containerColor =
              if (hasNewApkUpdate) schoolColors.lateContainer else schoolColors.presentContainer,
            contentColor =
              if (hasNewApkUpdate) schoolColors.onLateContainer else schoolColors.onPresentContainer,
          )
        }

        if (appUpdateConfig.releaseNotesBn.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "হালনাগাদ বিবরণ: ${appUpdateConfig.releaseNotesBn}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth().testTag("official_app_update_link_box"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "অফিশিয়াল অ্যাপ লিংক (আপডেট ও শেয়ার):",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = activeUpdateShareUrl,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  clipboardManager.setText(AnnotatedString(activeUpdateShareUrl))
                  onFeedback("অ্যাপ আপডেট লিংক কপি করা হয়েছে!")
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("copy_app_update_link_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("লিংক কপি", maxLines = 1)
              }
              FilledTonalButton(
                onClick = { openExternalUrlSafely(context, activeUpdateShareUrl, onFeedback) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_app_update_link_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("লিংক খুলুন", maxLines = 1)
              }
            }
          }
        }

        Button(
          onClick = {
            if (!isExportingApk) {
              isExportingApk = true
              scope.launch {
                val res = FileSaveHelper.exportInstalledApk(context, BuildConfig.VERSION_NAME)
                isExportingApk = false
                res
                  .onSuccess { exported ->
                    exportedApkResult = exported
                    onFeedback("APK প্রস্তুত: ${exported.savedLocationLabel}")
                  }
                  .onFailure { err ->
                    onFeedback(err.localizedMessage ?: "APK ফাইল তৈরি করা যায়নি।")
                  }
              }
            }
          },
          enabled = !isExportingApk,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("export_installed_apk_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            if (isExportingApk) "APK প্রস্তুত হচ্ছে..."
            else "APK ফাইল ডাউনলোড / সেভ করুন (v${BuildConfig.VERSION_NAME})"
          )
        }

        if (safeConfiguredUpdateUrl != null) {
          FilledTonalButton(
            onClick = {
              handleApkLinkDownloadOrOpen(
                context = context,
                url = safeConfiguredUpdateUrl,
                versionName = appUpdateConfig.latestVersionName,
                onFeedback = onFeedback,
              )
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("download_new_apk_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              if (hasNewApkUpdate) "অনলাইন আপডেট APK ডাউনলোড (v${appUpdateConfig.latestVersionName})"
              else "অনলাইন APK লিংক ডাউনলোড (v${appUpdateConfig.latestVersionName})"
            )
          }
        }

        OutlinedButton(
          onClick = onCheckForAppUpdateAndSync,
          enabled = !isBusy,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("check_app_update_sync_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("আপডেট চেক ও স্কুল তথ্য লাইভ সিঙ্ক করুন")
        }

        if (userRole == UserRole.ADMIN) {
          OutlinedButton(
            onClick = { showUpdateEditor = !showUpdateEditor },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("toggle_admin_update_editor_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(if (showUpdateEditor) "আপডেট সেটিংস বন্ধ করুন" else "এডমিন: নতুন ভার্সন ও আপডেট প্রকাশ করুন")
          }

          if (showUpdateEditor) {
            OutlinedTextField(
              value = editVersionCode,
              onValueChange = { raw -> editVersionCode = raw.filter { it.isDigit() }.take(6) },
              label = { Text("নতুন ভার্সন কোড* (সংখ্যা)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = editVersionName,
              onValueChange = { editVersionName = it },
              label = { Text("নতুন ভার্সন নাম* (যেমন: 1.1)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = editApkUrl,
              onValueChange = { editApkUrl = it },
              label = { Text("সরাসরি APK ডাউনলোড লিংক (https://.../.apk)") },
              placeholder = { Text(SchoolOfficialInfo.APP_SHARE_UPDATE_URL) },
              supportingText = {
                Text("সরাসরি .apk বা ডাউনলোড লিংক দিলে ফোনের DownloadManager দিয়ে ডাউনলোড হবে।")
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = editApkUrl.trim() == SchoolOfficialInfo.APP_SHARE_UPDATE_URL,
                onClick = { editApkUrl = SchoolOfficialInfo.APP_SHARE_UPDATE_URL },
                label = { Text("অফিশিয়াল অ্যাপ লিংক বসান") },
                modifier = Modifier.testTag("preset_official_app_link_chip"),
              )
              FilterChip(
                selected = editApkUrl.trim() == SchoolOfficialInfo.SCHOOL_APK_FALLBACK_URL,
                onClick = { editApkUrl = SchoolOfficialInfo.SCHOOL_APK_FALLBACK_URL },
                label = { Text("ওয়েবসাইট APK লিংক") },
                modifier = Modifier.testTag("preset_website_apk_link_chip"),
              )
            }
            OutlinedTextField(
              value = editReleaseNotes,
              onValueChange = { editReleaseNotes = it },
              label = { Text("নতুন ফিচার / আপডেট বিবরণ") },
              minLines = 2,
              maxLines = 4,
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              onClick = {
                val trimmedUrl = editApkUrl.trim()
                if (trimmedUrl.isNotEmpty() && !SchoolWebsiteSecurity.isSafePublicHttpsUrl(trimmedUrl)) {
                  onFeedback("শুধুমাত্র বৈধ নিরাপদ https:// লিংক অনুমোদিত।")
                  return@Button
                }
                val code = editVersionCode.toLongOrNull() ?: BuildConfig.VERSION_CODE.toLong()
                onSaveAppUpdateConfig(code, editVersionName, trimmedUrl, editReleaseNotes) {
                  showUpdateEditor = false
                }
              },
              enabled = !isBusy && editVersionName.isNotBlank(),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("publish_app_update_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("সব ব্যবহারকারীর জন্য আপডেট প্রকাশ ও সিঙ্ক")
            }
          }
        }
      }
    }
  }

  exportedApkResult?.let { apk ->
    val sizeMb = String.format(java.util.Locale.US, "%.2f", apk.sizeBytes / (1024.0 * 1024.0))
    AlertDialog(
      onDismissRequest = { exportedApkResult = null },
      icon = {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = schoolColors.present,
        )
      },
      title = { Text("APK ফাইল তৈরি ও সেভ হয়েছে") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("ফাইল: ${apk.fileName}", fontWeight = FontWeight.Bold)
          Text("আকার: $sizeMb MB")
          Text("অবস্থান: ${apk.savedLocationLabel}", style = MaterialTheme.typography.bodySmall)
          Spacer(Modifier.height(4.dp))
          FilledTonalButton(
            onClick = {
              runCatching {
                context.startActivity(FileSaveHelper.shareApkIntent(apk))
              }.onFailure {
                onFeedback("শেয়ার অ্যাপ পাওয়া যায়নি।")
              }
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("share_exported_apk_btn"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("শেয়ার করুন (WhatsApp / Drive)")
          }
          OutlinedButton(
            onClick = { saveApkAsLauncher.launch(apk.fileName) },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_as_exported_apk_btn"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("অন্য ফোল্ডারে সেভ করুন (Save As)")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { exportedApkResult = null }) {
          Text("বন্ধ করুন")
        }
      },
    )
  }
}

private fun handleApkLinkDownloadOrOpen(
  context: android.content.Context,
  url: String,
  versionName: String,
  onFeedback: (String) -> Unit,
) {
  if (FileSaveHelper.isDirectApkDownloadUrl(url)) {
    val cleanVersion = versionName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "update" }
    val enqueued =
      FileSaveHelper.enqueueHttpsFileDownload(
        context = context,
        url = url,
        suggestedFileName = "Uttargram_School_v$cleanVersion.apk",
        mimeType = FileSaveHelper.MIME_APK,
        onFeedback = onFeedback,
      )
    if (!enqueued) {
      openExternalUrlSafely(context, url, onFeedback)
    }
  } else {
    openExternalUrlSafely(context, url, onFeedback)
  }
}

@Composable
private fun SecurityAuditCheckRow(
  label: String,
  active: Boolean,
) {
  val schoolColors = LocalSchoolColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.VerifiedUser,
      contentDescription = null,
      tint = if (active) schoolColors.present else schoolColors.late,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
