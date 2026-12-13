package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.CachedExamSchedule
import com.example.data.PinPreferencesRepository
import com.example.data.SchoolFormatters
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class ExamReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = PinPreferencesRepository(applicationContext)
    val settings = prefs.getNotificationSettings()
    if (!settings.examRemindersEnabled) return Result.success()
    if (!SchoolNotificationHelper.hasNotificationPermission(applicationContext)) {
      return Result.success()
    }

    val cachedExams = prefs.getCachedExams()
    val todayIso = SchoolFormatters.todayIsoDate()
    val alreadyNotified = prefs.getNotifiedExamTokens()
    val newlyNotified = mutableSetOf<String>()

    val dueExams = findUpcomingDueExams(cachedExams, todayIso, settings.reminderDaysAhead, settings.targetClass)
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
        if (SchoolNotificationHelper.postUpcomingExamNotification(applicationContext, token, title, body)) {
          newlyNotified.add(token)
        }
      }
    }

    if (newlyNotified.isNotEmpty()) {
      prefs.recordNotifiedExamTokens(todayIso, newlyNotified)
    }

    return Result.success()
  }

  companion object {
    private const val UNIQUE_WORK_NAME = "uttargram_exam_reminders_periodic"

    fun schedulePeriodic(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<ExamReminderWorker>(12, TimeUnit.HOURS)
          .build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          UNIQUE_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }

    fun findUpcomingDueExams(
      exams: List<CachedExamSchedule>,
      todayIso: String,
      daysAhead: Int,
      targetClass: String,
    ): List<Pair<CachedExamSchedule, Int>> {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
      val todayMs = runCatching { sdf.parse(todayIso)?.time }.getOrNull() ?: return emptyList()
      val dayMs = 24L * 60L * 60L * 1000L

      return exams.mapNotNull { exam ->
        if (targetClass != "all" && exam.schoolClass != targetClass) return@mapNotNull null
        val examMs = runCatching { sdf.parse(exam.examDate.trim())?.time }.getOrNull() ?: return@mapNotNull null
        val diffDays = ((examMs - todayMs) / dayMs).toInt()
        if (diffDays in 0..daysAhead) exam to diffDays else null
      }.sortedBy { it.second }
    }
  }
}
