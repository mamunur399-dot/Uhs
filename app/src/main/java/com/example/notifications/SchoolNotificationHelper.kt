package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SchoolNotificationHelper {
  const val CHANNEL_EXAMS = "upcoming_exams"
  const val CHANNEL_SYLLABUS = "syllabus_updates"
  const val CHANNEL_ABSENCE_ALERTS = "attendance_alerts"
  const val CHANNEL_CLASS_PERIODS = "teacher_class_periods_v2"
  const val CHANNEL_NOTICES = "school_notices"
  private const val LEGACY_CHANNEL_CLASS_PERIODS = "teacher_class_periods"

  const val EXTRA_OPEN_ROUTE = "open_route"
  const val EXTRA_ACADEMICS_TAB = "academics_tab"
  const val EXTRA_ATTENDANCE_CLASS = "open_attendance_class"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val examChannel =
        NotificationChannel(
          CHANNEL_EXAMS,
          "আসন্ন পরীক্ষার রিমাইন্ডার",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "আসন্ন পরীক্ষার তারিখ, সময় এবং কক্ষ সম্পর্কে শিক্ষার্থী ও অভিভাবকদের রিমাইন্ডার।"
        }
      val syllabusChannel =
        NotificationChannel(
          CHANNEL_SYLLABUS,
          "সিলেবাস হালনাগাদ বিজ্ঞপ্তি",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "নতুন বা হালনাগাদ পরীক্ষার সিলেবাস প্রকাশিত হলে তাৎক্ষণিক বিজ্ঞপ্তি।"
        }
      val absenceChannel =
        NotificationChannel(
          CHANNEL_ABSENCE_ALERTS,
          "একটানা অনুপস্থিতি সতর্কতা",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "কোনো শিক্ষার্থী একটানা ৩ দিন বা তার বেশি অনুপস্থিত থাকলে শিক্ষক ও প্রধান শিক্ষককে সতর্ক করে।"
          enableVibration(true)
        }

      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttributes =
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()

      val periodChannel =
        NotificationChannel(
          CHANNEL_CLASS_PERIODS,
          "ক্লাস শুরুর পপ-আপ নোটিফিকেশন",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "ক্লাস শুরুর সময় কখন কার ক্লাস রয়েছে তা স্ক্রিনে হেডস-আপ নোটিফিকেশন হিসেবে দেখায়।"
          enableVibration(true)
          vibrationPattern = longArrayOf(0L, 300L, 150L, 300L)
          enableLights(true)
          setShowBadge(true)
          setSound(soundUri, audioAttributes)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

      val noticeChannel =
        NotificationChannel(
          CHANNEL_NOTICES,
          "বিদ্যালয়ের নোটিশ বোর্ড",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "বিদ্যালয়ের নতুন নোটিশ, ছুটি ও জরুরি বিজ্ঞপ্তি প্রকাশিত হলে সবাইকে জানায়।"
          enableVibration(true)
          setShowBadge(true)
        }

      runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_CLASS_PERIODS) }
      manager.createNotificationChannel(examChannel)
      manager.createNotificationChannel(syllabusChannel)
      manager.createNotificationChannel(absenceChannel)
      manager.createNotificationChannel(periodChannel)
      manager.createNotificationChannel(noticeChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun postUpcomingExamNotification(
    context: Context,
    notificationKey: String,
    title: String,
    body: String,
  ): Boolean {
    return postInternal(
      context = context,
      channelId = CHANNEL_EXAMS,
      notificationId = ("exam_$notificationKey").hashCode(),
      title = title,
      body = body,
      route = "academics",
      academicsTab = 1,
      priority = NotificationCompat.PRIORITY_DEFAULT,
    )
  }

  fun postSyllabusUpdateNotification(
    context: Context,
    notificationKey: String,
    title: String,
    body: String,
  ): Boolean {
    return postInternal(
      context = context,
      channelId = CHANNEL_SYLLABUS,
      notificationId = ("syl_$notificationKey").hashCode(),
      title = title,
      body = body,
      route = "academics",
      academicsTab = 2,
      priority = NotificationCompat.PRIORITY_DEFAULT,
    )
  }

  fun postConsecutiveAbsenceNotification(
    context: Context,
    notificationKey: String,
    title: String,
    body: String,
  ): Boolean {
    return postInternal(
      context = context,
      channelId = CHANNEL_ABSENCE_ALERTS,
      notificationId = ("abs_$notificationKey").hashCode(),
      title = title,
      body = body,
      route = "dashboard",
      academicsTab = 0,
      priority = NotificationCompat.PRIORITY_HIGH,
    )
  }

  fun postClassPeriodNotification(
    context: Context,
    notificationKey: String,
    title: String,
    body: String,
    shortBody: String = body,
    attendanceClass: String? = null,
    includeAttendanceAction: Boolean = true,
  ): Boolean {
    return postInternal(
      context = context,
      channelId = CHANNEL_CLASS_PERIODS,
      notificationId = ("period_$notificationKey").hashCode(),
      title = title,
      body = body,
      shortBody = shortBody,
      route = "academics",
      academicsTab = 0,
      priority = NotificationCompat.PRIORITY_MAX,
      isHeadsUpClassAlert = true,
      attendanceClass = attendanceClass,
      includeAttendanceAction = includeAttendanceAction,
    )
  }

  fun postNoticeNotification(
    context: Context,
    notificationKey: String,
    title: String,
    body: String,
  ): Boolean {
    return postInternal(
      context = context,
      channelId = CHANNEL_NOTICES,
      notificationId = ("notice_$notificationKey").hashCode(),
      title = title,
      body = body,
      route = "notices",
      academicsTab = 0,
      priority = NotificationCompat.PRIORITY_HIGH,
    )
  }

  private fun postInternal(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    shortBody: String = body,
    route: String,
    academicsTab: Int,
    priority: Int,
    isHeadsUpClassAlert: Boolean = false,
    attendanceClass: String? = null,
    includeAttendanceAction: Boolean = true,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannels(context)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_ROUTE, route)
        putExtra(EXTRA_ACADEMICS_TAB, academicsTab)
        if (!attendanceClass.isNullOrBlank()) {
          putExtra(EXTRA_ATTENDANCE_CLASS, attendanceClass)
        }
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val builder =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_notification_school)
        .setContentTitle(title)
        .setContentText(shortBody)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(priority)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)

    if (isHeadsUpClassAlert) {
      builder
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setTicker(title)

      if (includeAttendanceAction) {
        val attendanceIntent =
          Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROUTE, "attendance")
            putExtra(EXTRA_ACADEMICS_TAB, 0)
            if (!attendanceClass.isNullOrBlank()) {
              putExtra(EXTRA_ATTENDANCE_CLASS, attendanceClass)
            }
          }
        val attendancePending =
          PendingIntent.getActivity(
            context,
            notificationId + 1009,
            attendanceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        builder.addAction(
          R.drawable.ic_notification_school,
          "হাজিরা নিন",
          attendancePending,
        )
      }
      builder.addAction(
        R.drawable.ic_notification_school,
        "রুটিন দেখুন",
        pendingIntent,
      )
    }

    return try {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
      true
    } catch (_: SecurityException) {
      false
    }
  }
}
