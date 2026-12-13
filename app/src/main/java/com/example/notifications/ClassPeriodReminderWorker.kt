package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.CachedClassRoutineSlot
import com.example.data.CachedSscCoachingSlot
import com.example.data.ClassRoutineSlot
import com.example.data.NotificationSettings
import com.example.data.PinPreferencesRepository
import com.example.data.SCHOOL_CLASSES
import com.example.data.SSC_CANDIDATE_2027_CLASS
import com.example.data.SchoolFormatters
import com.example.data.SscCoachingSlot
import com.example.data.UserRole
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class DuePeriodSummary(
  val periodNumber: Long,
  val startMinutes: Int,
  val timeRange: String,
  val mySlots: List<CachedClassRoutineSlot>,
  val allSlots: List<CachedClassRoutineSlot>,
  val nextPeriodSlots: List<CachedClassRoutineSlot>,
  val minutesUntilStart: Int,
) {
  fun tokenForDate(todayIso: String): String {
    val isEx = allSlots.isNotEmpty() && allSlots.all { it.id.startsWith("coach_") }
    return "$todayIso:p${periodNumber}_m${startMinutes}${if (isEx) "_ex" else ""}"
  }
}

class ClassPeriodReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = PinPreferencesRepository(applicationContext)
    checkAndPostDuePeriodNotifications(applicationContext, prefs)
    return Result.success()
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "uttargram_class_period_reminders_periodic"
    private const val PERIOD_ONE_TIME_TAG = "uttargram_teacher_period_slot"
    private const val UNIQUE_SLOT_PREFIX = "uttargram_period_slot_"
    private const val ALARM_REQUEST_BASE = 91000
    private const val MAX_ALARM_SLOTS = 24

    fun schedulePeriodic(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<ClassPeriodReminderWorker>(15, TimeUnit.MINUTES)
          .build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          PERIODIC_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }

    fun cancelAllPeriodAlarms(context: Context) {
      val appCtx = context.applicationContext
      WorkManager.getInstance(appCtx).cancelAllWorkByTag(PERIOD_ONE_TIME_TAG)
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      for (idx in 0 until MAX_ALARM_SLOTS) {
        val intent = Intent(appCtx, ClassPeriodAlarmReceiver::class.java)
        val pi =
          PendingIntent.getBroadcast(
            appCtx,
            ALARM_REQUEST_BASE + idx,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
          )
        if (pi != null) {
          alarmManager.cancel(pi)
          pi.cancel()
        }
      }
    }

    fun sscCoachingSlotsToRoutineSlots(coachingSlots: List<SscCoachingSlot>): List<ClassRoutineSlot> {
      val byDay = coachingSlots.groupBy { it.dayOfWeek }
      return byDay.flatMap { (_, dayList) ->
        val sortedTimes =
          dayList.map { it.timeRange }
            .distinct()
            .sortedBy { SchoolFormatters.parseRoutineStartMinutes(it) ?: Int.MAX_VALUE }
        dayList.map { slot ->
          val periodIdx = (sortedTimes.indexOf(slot.timeRange).takeIf { it >= 0 } ?: 0) + 1L
          ClassRoutineSlot(
            id = "coach_${slot.id}",
            schoolClass = SSC_CANDIDATE_2027_CLASS,
            dayOfWeek = slot.dayOfWeek,
            periodNumber = periodIdx,
            timeRange = slot.timeRange,
            subject = "[অতিরিক্ত ক্লাস] ${slot.subject} (${slot.batchName})",
            teacherName = slot.teacherName,
            teacherEmail = slot.teacherEmail,
            room = slot.room,
          )
        }
      }
    }

    fun cachedCoachingToRoutineSlots(coachingSlots: List<CachedSscCoachingSlot>): List<CachedClassRoutineSlot> {
      val byDay = coachingSlots.groupBy { it.dayOfWeek }
      return byDay.flatMap { (_, dayList) ->
        val sortedTimes =
          dayList.map { it.timeRange }
            .distinct()
            .sortedBy { SchoolFormatters.parseRoutineStartMinutes(it) ?: Int.MAX_VALUE }
        dayList.map { slot ->
          val periodIdx = (sortedTimes.indexOf(slot.timeRange).takeIf { it >= 0 } ?: 0) + 1L
          CachedClassRoutineSlot(
            id = "coach_${slot.id}",
            schoolClass = SSC_CANDIDATE_2027_CLASS,
            dayOfWeek = slot.dayOfWeek,
            periodNumber = periodIdx,
            timeRange = slot.timeRange,
            subject = "[অতিরিক্ত ক্লাস] ${slot.subject} (${slot.batchName})",
            teacherName = slot.teacherName,
            teacherEmail = slot.teacherEmail,
            room = slot.room,
          )
        }
      }
    }

    fun scheduleTodayPeriodsForTeacher(
      context: Context,
      slots: List<ClassRoutineSlot>,
      coachingSlots: List<SscCoachingSlot> = emptyList(),
      loggedInEmailLower: String,
      loggedInName: String?,
      userRole: UserRole,
      settings: NotificationSettings,
    ) {
      val appCtx = context.applicationContext
      cancelAllPeriodAlarms(appCtx)
      val allowAlerts =
        if (userRole.isStaff) settings.classPeriodAlertsEnabled
        else settings.guardianPeriodAlertsEnabled
      if (!allowAlerts) {
        return
      }

      val nowCal = Calendar.getInstance()
      val todayDay = SchoolFormatters.todayDayOfWeekBn(nowCal)
      val nowMinutes = SchoolFormatters.currentMinutesOfDay(nowCal)
      val secondOfMinute = nowCal.get(Calendar.SECOND)
      val leadMin = settings.periodReminderLeadMinutes.coerceIn(0, 30)

      val combinedSlots = slots + sscCoachingSlotsToRoutineSlots(coachingSlots)
      val relevantPeriods =
        combinedSlots
          .filter { slot ->
            slot.dayOfWeek == todayDay &&
              (userRole.isStaff ||
                settings.targetClass == "all" ||
                slot.schoolClass == settings.targetClass)
          }
          .mapNotNull { slot ->
            val startMin = SchoolFormatters.parseRoutineStartMinutes(slot.timeRange) ?: return@mapNotNull null
            val isMine =
              userRole.isStaff &&
                SchoolFormatters.slotMatchesTeacher(
                  teacherEmail = slot.teacherEmail,
                  teacherName = slot.teacherName,
                  loggedInEmailLower = loggedInEmailLower,
                  loggedInName = loggedInName,
                )
            val isCoaching = slot.id.startsWith("coach_")
            // For extra class coaching, always schedule when this teacher has a class even if allTeachers toggle differs
            if (userRole.isStaff && !isMine && (isCoaching || !settings.allTeachersPeriodAlertsEnabled)) return@mapNotNull null
            (slot.periodNumber to startMin)
          }
          .distinct()
          .sortedBy { it.second }

      val wm = WorkManager.getInstance(appCtx)
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

      relevantPeriods.take(MAX_ALARM_SLOTS).forEachIndexed { idx, (periodNumber, startMin) ->
        val triggerMin = (startMin - leadMin).coerceAtLeast(0)
        val delaySeconds =
          when {
            triggerMin > nowMinutes -> ((triggerMin - nowMinutes) * 60L - secondOfMinute).coerceAtLeast(3L)
            nowMinutes <= startMin + 15 -> 2L
            else -> return@forEachIndexed
          }

        val request =
          OneTimeWorkRequestBuilder<ClassPeriodReminderWorker>()
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .addTag(PERIOD_ONE_TIME_TAG)
            .build()

        wm.enqueueUniqueWork(
          "$UNIQUE_SLOT_PREFIX${periodNumber}_$startMin",
          ExistingWorkPolicy.REPLACE,
          request,
        )

        if (alarmManager != null) {
          val triggerCal =
            Calendar.getInstance().apply {
              set(Calendar.HOUR_OF_DAY, triggerMin / 60)
              set(Calendar.MINUTE, triggerMin % 60)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
            }
          val triggerMillis =
            if (triggerCal.timeInMillis > System.currentTimeMillis()) triggerCal.timeInMillis
            else System.currentTimeMillis() + 2_000L

          val alarmIntent = Intent(appCtx, ClassPeriodAlarmReceiver::class.java)
          val pi =
            PendingIntent.getBroadcast(
              appCtx,
              ALARM_REQUEST_BASE + idx,
              alarmIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
          runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
          }
        }
      }
    }

    suspend fun checkAndPostDuePeriodNotifications(
      context: Context,
      prefs: PinPreferencesRepository,
      nowCal: Calendar = Calendar.getInstance(),
      forceIgnoreWindow: Boolean = false,
    ): Int {
      val settings = prefs.getNotificationSettings()
      if (!SchoolNotificationHelper.hasNotificationPermission(context)) return 0

      val identity = prefs.getLoggedInUserIdentity()
      val role = UserRole.fromRaw(identity.roleRaw)
      val allowAlerts =
        if (role.isStaff) settings.classPeriodAlertsEnabled
        else settings.guardianPeriodAlertsEnabled
      if (!allowAlerts) return 0

      val cachedRegular = prefs.getCachedClassRoutines()
      val cachedCoachingAll = cachedCoachingToRoutineSlots(prefs.getCachedSscCoachingRoutines())
      val cachedCoaching =
        when (role) {
          UserRole.TEACHER ->
            cachedCoachingAll.filter { slot ->
              SchoolFormatters.slotMatchesTeacher(
                teacherEmail = slot.teacherEmail,
                teacherName = slot.teacherName,
                loggedInEmailLower = identity.emailLower,
                loggedInName = identity.name,
              )
            }
          else -> cachedCoachingAll
        }
      val cachedSlots = cachedRegular + cachedCoaching
      if (cachedSlots.isEmpty()) return 0

      val effectiveSlots =
        if (role.isStaff || settings.targetClass == "all") {
          cachedSlots
        } else {
          cachedSlots.filter { it.schoolClass == settings.targetClass }
        }
      if (effectiveSlots.isEmpty()) return 0

      val todayDay = SchoolFormatters.todayDayOfWeekBn(nowCal)
      val todayIso = SchoolFormatters.todayIsoDate()
      val nowMin = SchoolFormatters.currentMinutesOfDay(nowCal)
      val leadMin = settings.periodReminderLeadMinutes.coerceIn(0, 30)
      val alreadyNotified = if (forceIgnoreWindow) emptySet() else prefs.getNotifiedPeriodTokens()
      val newlyNotified = mutableSetOf<String>()

      val dueGroups =
        findDuePeriodSummaries(
          slots = effectiveSlots,
          todayDay = todayDay,
          nowMinutes = nowMin,
          leadMinutes = leadMin,
          loggedInEmailLower = if (role.isStaff) identity.emailLower else "",
          loggedInName = if (role.isStaff) identity.name else null,
          includeAllTeachersPeriods = if (role.isStaff) settings.allTeachersPeriodAlertsEnabled else true,
          forceIgnoreWindow = forceIgnoreWindow,
        )

      var sentCount = 0
      dueGroups.forEach { group ->
        val token = group.tokenForDate(todayIso)
        if (token !in alreadyNotified) {
          val timingLabel =
            when {
              group.minutesUntilStart > 0 -> "${group.minutesUntilStart} মিনিট পর শুরু"
              group.minutesUntilStart == 0 -> "এখন ক্লাস শুরু"
              else -> "চলমান পিরিয়ড"
            }

          val primarySlot = group.mySlots.firstOrNull()
          val isExtraClassGroup = group.allSlots.any { it.id.startsWith("coach_") }
          val title =
            when {
              primarySlot != null && primarySlot.id.startsWith("coach_") ->
                "অতিরিক্ত ক্লাস শুরু ($timingLabel): আপনার ${primarySlot.subject}"
              primarySlot != null ->
                "ক্লাস শুরু ($timingLabel): আপনার ${SchoolFormatters.formatClassLabel(primarySlot.schoolClass)} • ${primarySlot.subject}"
              isExtraClassGroup ->
                "অতিরিক্ত ক্লাস • পিরিয়ড ${group.periodNumber} ($timingLabel • ${group.timeRange})"
              else ->
                "পিরিয়ড ${group.periodNumber} ($timingLabel • ${group.timeRange}) • কার ক্লাস কখন"
            }

          val currentCompact =
            group.allSlots.joinToString(", ") { slot ->
              val tName = slot.teacherName.ifBlank { "শিক্ষক" }
              "${SchoolFormatters.formatClassLabel(slot.schoolClass)}: $tName (${slot.subject})"
            }

          val nextTime =
            group.nextPeriodSlots.firstOrNull { it.timeRange.isNotBlank() }?.timeRange.orEmpty()
          val nextPeriodNo = group.nextPeriodSlots.firstOrNull()?.periodNumber
          val nextCompact =
            if (group.nextPeriodSlots.isNotEmpty()) {
              group.nextPeriodSlots.joinToString(", ") { slot ->
                val tName = slot.teacherName.ifBlank { "শিক্ষক" }
                "${SchoolFormatters.formatClassLabel(slot.schoolClass)}: $tName (${slot.subject})"
              }
            } else {
              ""
            }

          val shortSummary =
            buildString {
              append("এখন (${group.timeRange}): $currentCompact")
              if (nextCompact.isNotEmpty() && nextPeriodNo != null) {
                append(" | পরবর্তীতে (পিরিয়ড $nextPeriodNo")
                if (nextTime.isNotBlank()) append(" • $nextTime")
                append("): $nextCompact")
              }
            }

          val currentLines =
            group.allSlots.joinToString("\n") { slot ->
              val tName = slot.teacherName.ifBlank { "শিক্ষক নির্ধারিত নয়" }
              val roomPart = if (slot.room.isNotBlank()) " • কক্ষ ${slot.room}" else ""
              val mineMark = if (slot in group.mySlots) " ★ (আপনার ক্লাস)" else ""
              "• ${SchoolFormatters.formatClassLabel(slot.schoolClass)}: $tName — ${slot.subject}$roomPart$mineMark"
            }

          val nextLines =
            if (group.nextPeriodSlots.isNotEmpty()) {
              group.nextPeriodSlots.joinToString("\n") { slot ->
                val tName = slot.teacherName.ifBlank { "শিক্ষক নির্ধারিত নয়" }
                val roomPart = if (slot.room.isNotBlank()) " • কক্ষ ${slot.room}" else ""
                val isMineNext =
                  SchoolFormatters.slotMatchesTeacher(
                    teacherEmail = slot.teacherEmail,
                    teacherName = slot.teacherName,
                    loggedInEmailLower = identity.emailLower,
                    loggedInName = identity.name,
                  )
                val mineMark = if (isMineNext) " ★ (আপনার পরবর্তী ক্লাস)" else ""
                "• ${SchoolFormatters.formatClassLabel(slot.schoolClass)}: $tName — ${slot.subject}$roomPart$mineMark"
              }
            } else {
              ""
            }

          val body =
            buildString {
              append("কার ক্লাস কখন শুরু • পিরিয়ড ${group.periodNumber} (${group.timeRange}):\n")
              append(currentLines)
              if (nextLines.isNotEmpty() && nextPeriodNo != null) {
                append("\n\nপরবর্তীতে কার ক্লাস আছে • পিরিয়ড $nextPeriodNo")
                if (nextTime.isNotBlank()) append(" ($nextTime)")
                append(":\n")
                append(nextLines)
              } else {
                append("\n\nআজকের পরবর্তী আর কোনো পিরিয়ড নেই।")
              }
            }

          val posted =
            SchoolNotificationHelper.postClassPeriodNotification(
              context = context,
              notificationKey = token,
              title = title,
              body = body,
              shortBody = shortSummary,
              attendanceClass = primarySlot?.schoolClass ?: group.allSlots.firstOrNull()?.schoolClass,
              includeAttendanceAction = role.isStaff,
            )
          if (posted) {
            newlyNotified.add(token)
            sentCount++
          }
        }
      }

      if (newlyNotified.isNotEmpty() && !forceIgnoreWindow) {
        prefs.recordNotifiedPeriodTokens(todayIso, newlyNotified)
      }
      return sentCount
    }

    fun findDuePeriodSummaries(
      slots: List<CachedClassRoutineSlot>,
      todayDay: String,
      nowMinutes: Int,
      leadMinutes: Int,
      loggedInEmailLower: String,
      loggedInName: String?,
      includeAllTeachersPeriods: Boolean,
      forceIgnoreWindow: Boolean = false,
    ): List<DuePeriodSummary> {
      val todaySlots =
        slots
          .filter { it.dayOfWeek == todayDay }
          .sortedWith(
            compareBy(
              { it.periodNumber },
              { SCHOOL_CLASSES.indexOf(it.schoolClass) },
            )
          )
      if (todaySlots.isEmpty()) return emptyList()

      val groupedByPeriod =
        todaySlots.mapNotNull { slot ->
          val startMin = SchoolFormatters.parseRoutineStartMinutes(slot.timeRange) ?: return@mapNotNull null
          Triple(slot.periodNumber, startMin, slot)
        }.groupBy { (periodNo, startMin, _) -> periodNo to startMin }

      val sortedKeys = groupedByPeriod.keys.sortedWith(compareBy({ it.second }, { it.first }))

      return sortedKeys.mapIndexedNotNull { idx, key ->
        val (periodNo, startMin) = key
        val isDue =
          if (forceIgnoreWindow) {
            true
          } else {
            nowMinutes in (startMin - leadMinutes)..(startMin + 20)
          }
        if (!isDue) return@mapIndexedNotNull null

        val periodSlots = groupedByPeriod[key]?.map { it.third }.orEmpty()
        val mySlots =
          periodSlots.filter { slot ->
            SchoolFormatters.slotMatchesTeacher(
              teacherEmail = slot.teacherEmail,
              teacherName = slot.teacherName,
              loggedInEmailLower = loggedInEmailLower,
              loggedInName = loggedInName,
            )
          }

        if (!includeAllTeachersPeriods && mySlots.isEmpty()) return@mapIndexedNotNull null

        val nextKey = sortedKeys.getOrNull(idx + 1)
        val nextSlots =
          if (nextKey != null) groupedByPeriod[nextKey]?.map { it.third }.orEmpty()
          else emptyList()

        val displayTime = periodSlots.firstOrNull { it.timeRange.isNotBlank() }?.timeRange.orEmpty()
        DuePeriodSummary(
          periodNumber = periodNo,
          startMinutes = startMin,
          timeRange = displayTime,
          mySlots = mySlots,
          allSlots = periodSlots,
          nextPeriodSlots = nextSlots,
          minutesUntilStart = startMin - nowMinutes,
        )
      }
    }

    fun findMatchingTeacherPeriods(
      slots: List<CachedClassRoutineSlot>,
      todayDay: String,
      loggedInEmailLower: String,
      loggedInName: String?,
    ): List<CachedClassRoutineSlot> {
      return slots
        .filter { slot ->
          slot.dayOfWeek == todayDay &&
            SchoolFormatters.slotMatchesTeacher(
              teacherEmail = slot.teacherEmail,
              teacherName = slot.teacherName,
              loggedInEmailLower = loggedInEmailLower,
              loggedInName = loggedInName,
            )
        }
        .sortedBy { it.periodNumber }
    }
  }
}
