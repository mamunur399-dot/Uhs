package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.PinCryptoHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.schoolDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "uttargram_school_prefs")

data class StaffPinSettings(
  val pinLockEnabled: Boolean = false,
  val isCustomPinSet: Boolean = false,
  val biometricUnlockEnabled: Boolean = false,
  val screenCaptureProtectionEnabled: Boolean = true,
  val failedAttempts: Int = 0,
  val lockoutUntilMillis: Long = 0L,
)

sealed interface PinVerifyResult {
  data object Success : PinVerifyResult

  data class Invalid(val remainingAttempts: Int) : PinVerifyResult

  data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
}

data class NotificationSettings(
  val examRemindersEnabled: Boolean = true,
  val syllabusAlertsEnabled: Boolean = true,
  val absenceAlertsEnabled: Boolean = true,
  val classPeriodAlertsEnabled: Boolean = true,
  val allTeachersPeriodAlertsEnabled: Boolean = true,
  val guardianPeriodAlertsEnabled: Boolean = true,
  val noticeAlertsEnabled: Boolean = true,
  val periodReminderLeadMinutes: Int = 0,
  val reminderDaysAhead: Int = 3,
  val targetClass: String = "all",
)

data class CachedExamSchedule(
  val id: String,
  val schoolClass: String,
  val examType: String,
  val examDate: String,
  val timeRange: String,
  val subject: String,
  val room: String,
)

data class CachedClassRoutineSlot(
  val id: String,
  val schoolClass: String,
  val dayOfWeek: String,
  val periodNumber: Long,
  val timeRange: String,
  val subject: String,
  val teacherName: String,
  val teacherEmail: String,
  val room: String,
)

data class CachedSscCoachingSlot(
  val id: String,
  val dayOfWeek: String,
  val batchName: String,
  val timeRange: String,
  val subject: String,
  val teacherName: String,
  val teacherEmail: String,
  val room: String,
)

data class LoggedInUserCache(
  val emailLower: String = "",
  val name: String = "",
  val roleRaw: String = UserRole.GUARDIAN.raw,
)

data class SavedGuardianChildFilter(
  val query: String = "",
  val classFilter: String = "all",
)

class PinPreferencesRepository(private val context: Context) {
  private object Keys {
    val PIN_LOCK_ENABLED = booleanPreferencesKey("pin_lock_enabled")
    val STAFF_PIN = stringPreferencesKey("staff_pin") // legacy key removed upon migration
    val STAFF_PIN_HASH = stringPreferencesKey("staff_pin_pbkdf2_hash_v2")
    val STAFF_PIN_SALT = stringPreferencesKey("staff_pin_pbkdf2_salt_v2")
    val IS_CUSTOM_PIN_SET = booleanPreferencesKey("staff_pin_custom_set_v2")
    val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("staff_biometric_unlock_v2")
    val SCREEN_CAPTURE_PROTECTION = booleanPreferencesKey("screen_capture_protection_v2")
    val FAILED_PIN_ATTEMPTS = intPreferencesKey("staff_pin_failed_attempts_v2")
    val PIN_LOCKOUT_UNTIL_MS = androidx.datastore.preferences.core.longPreferencesKey("staff_pin_lockout_until_v2")
    val EXAM_REMINDERS_ENABLED = booleanPreferencesKey("notif_exam_reminders_enabled")
    val SYLLABUS_ALERTS_ENABLED = booleanPreferencesKey("notif_syllabus_alerts_enabled")
    val ABSENCE_ALERTS_ENABLED = booleanPreferencesKey("notif_absence_alerts_enabled")
    val CLASS_PERIOD_ALERTS_ENABLED = booleanPreferencesKey("notif_class_period_alerts_enabled")
    val GUARDIAN_PERIOD_ALERTS_ENABLED = booleanPreferencesKey("notif_guardian_period_alerts_v1")
    val PERIOD_REMINDER_LEAD_MINUTES = intPreferencesKey("notif_period_lead_minutes")
    val REMINDER_DAYS_AHEAD = intPreferencesKey("notif_reminder_days_ahead")
    val TARGET_CLASS = stringPreferencesKey("notif_target_class")
    val CACHED_EXAMS_JSON = stringPreferencesKey("cached_exam_routines_json")
    val CACHED_CLASS_ROUTINES_JSON = stringPreferencesKey("cached_class_routines_json_v1")
    val CACHED_SSC_COACHING_JSON = stringPreferencesKey("cached_ssc_coaching_json_v1")
    val LOGGED_IN_EMAIL = stringPreferencesKey("logged_in_email_v1")
    val LOGGED_IN_NAME = stringPreferencesKey("logged_in_name_v1")
    val LOGGED_IN_ROLE = stringPreferencesKey("logged_in_role_v1")
    val SEEN_SYLLABUS_TOKENS = stringSetPreferencesKey("seen_syllabus_tokens_v1")
    val SYLLABUS_BASELINE_READY = booleanPreferencesKey("syllabus_baseline_ready_v1")
    val NOTIFIED_EXAM_TOKENS = stringSetPreferencesKey("notified_exam_tokens_v1")
    val NOTIFIED_ABSENCE_TOKENS = stringSetPreferencesKey("notified_absence_tokens_v1")
    val NOTIFIED_PERIOD_TOKENS = stringSetPreferencesKey("notified_period_tokens_v1")
    val DISMISSED_FLOATING_PERIOD_TOKENS = stringSetPreferencesKey("dismissed_floating_period_tokens_v1")
    val ALL_TEACHERS_PERIOD_ALERTS = booleanPreferencesKey("notif_all_teachers_period_alerts_v1")
    val NOTICE_ALERTS_ENABLED = booleanPreferencesKey("notif_notice_alerts_enabled_v1")
    val SEEN_NOTICE_TOKENS = stringSetPreferencesKey("seen_notice_tokens_v1")
    val NOTICE_BASELINE_READY = booleanPreferencesKey("notice_baseline_ready_v1")
    val SHARED_ROSTER_SEEDED = booleanPreferencesKey("shared_2026_roster_seeded_v1")
    val DEFAULT_STAFF_SEEDED = booleanPreferencesKey("default_website_staff_seeded_v1")
    val DEFAULT_ROUTINE_SEEDED = booleanPreferencesKey("default_2027_routine_seeded_v3")
    val DEFAULT_EXAM_ROUTINE_SEEDED = booleanPreferencesKey("default_annual_2026_exam_routine_seeded_v1")
    val DEFAULT_NIRBACHONI_EXAM_SEEDED = booleanPreferencesKey("default_nirbachoni_2026_exam_routine_seeded_v1")
    val DEFAULT_MODEL_TEST_EXAM_SEEDED = booleanPreferencesKey("default_model_test_2027_exam_seeded_v1")
    val DEFAULT_JUNIOR_SCHOLARSHIP_EXAM_SEEDED = booleanPreferencesKey("default_junior_scholarship_2026_exam_seeded_v1")
    val DEFAULT_SYLLABUS_SEEDED = booleanPreferencesKey("default_2026_2027_syllabus_seeded_v1")
    val DEFAULT_CCTV_SEEDED = booleanPreferencesKey("default_cctv_rooms_seeded_v1")
    val DEFAULT_SSC_COACHING_SEEDED = booleanPreferencesKey("default_ssc_coaching_seeded_v3")
    val LAST_SYNC_NONCE = androidx.datastore.preferences.core.longPreferencesKey("app_last_sync_nonce_v1")
    val LAST_UPDATE_CHECK_MS = androidx.datastore.preferences.core.longPreferencesKey("app_last_update_check_ms_v1")
    val GUARDIAN_CHILD_OWNER = stringPreferencesKey("guardian_child_owner_v1")
    val GUARDIAN_CHILD_QUERY = stringPreferencesKey("guardian_child_query_v1")
    val GUARDIAN_CHILD_CLASS = stringPreferencesKey("guardian_child_class_v1")
    val DASHBOARD_NOTIF_ENABLED = booleanPreferencesKey("dashboard_notif_enabled_v1")
    val DASHBOARD_NOTIF_ORDER_JSON = stringPreferencesKey("dashboard_notif_order_json_v1")
    val DASHBOARD_NOTIF_DISMISSED_IDS = stringSetPreferencesKey("dashboard_notif_dismissed_v1")
    val FLOATING_ALERT_POSITION_TOP = booleanPreferencesKey("floating_alert_position_top_v1")
    val LIVE_BANNER_POSITION_TOP = booleanPreferencesKey("live_banner_position_top_v1")
    val LIVE_BANNER_OFFSET_X = floatPreferencesKey("live_banner_offset_x_v1")
    val LIVE_BANNER_OFFSET_Y = floatPreferencesKey("live_banner_offset_y_v1")
    val PROMOTION_HISTORY_JSON = stringPreferencesKey("class_promotion_history_json_v1")
    val LAST_PROMOTION_SNAPSHOT_JSON = stringPreferencesKey("last_class_promotion_snapshot_json_v1")
  }

  val pinSettingsFlow: Flow<StaffPinSettings> =
    context.schoolDataStore.data.map { prefs ->
      val legacyPlain = prefs[Keys.STAFF_PIN]
      val hasHash = !prefs[Keys.STAFF_PIN_HASH].isNullOrBlank()
      val customSet =
        prefs[Keys.IS_CUSTOM_PIN_SET]
          ?: (hasHash || (!legacyPlain.isNullOrBlank() && legacyPlain != DEFAULT_LEGACY_PIN))
      StaffPinSettings(
        pinLockEnabled = prefs[Keys.PIN_LOCK_ENABLED] ?: false,
        isCustomPinSet = customSet,
        biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
        screenCaptureProtectionEnabled = prefs[Keys.SCREEN_CAPTURE_PROTECTION] ?: true,
        failedAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
        lockoutUntilMillis = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L,
      )
    }

  val notificationSettingsFlow: Flow<NotificationSettings> =
    context.schoolDataStore.data.map { prefs ->
      NotificationSettings(
        examRemindersEnabled = prefs[Keys.EXAM_REMINDERS_ENABLED] ?: true,
        syllabusAlertsEnabled = prefs[Keys.SYLLABUS_ALERTS_ENABLED] ?: true,
        absenceAlertsEnabled = prefs[Keys.ABSENCE_ALERTS_ENABLED] ?: true,
        classPeriodAlertsEnabled = prefs[Keys.CLASS_PERIOD_ALERTS_ENABLED] ?: true,
        allTeachersPeriodAlertsEnabled = prefs[Keys.ALL_TEACHERS_PERIOD_ALERTS] ?: true,
        guardianPeriodAlertsEnabled = prefs[Keys.GUARDIAN_PERIOD_ALERTS_ENABLED] ?: true,
        noticeAlertsEnabled = prefs[Keys.NOTICE_ALERTS_ENABLED] ?: true,
        periodReminderLeadMinutes = (prefs[Keys.PERIOD_REMINDER_LEAD_MINUTES] ?: 0).coerceIn(0, 30),
        reminderDaysAhead = (prefs[Keys.REMINDER_DAYS_AHEAD] ?: 3).coerceIn(1, 14),
        targetClass = prefs[Keys.TARGET_CLASS] ?: "all",
      )
    }

  suspend fun getNotificationSettings(): NotificationSettings = notificationSettingsFlow.first()

  suspend fun setExamRemindersEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.EXAM_REMINDERS_ENABLED] = enabled }
  }

  suspend fun setSyllabusAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.SYLLABUS_ALERTS_ENABLED] = enabled }
  }

  suspend fun setAbsenceAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.ABSENCE_ALERTS_ENABLED] = enabled }
  }

  suspend fun setClassPeriodAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.CLASS_PERIOD_ALERTS_ENABLED] = enabled }
  }

  suspend fun setAllTeachersPeriodAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.ALL_TEACHERS_PERIOD_ALERTS] = enabled }
  }

  suspend fun setGuardianPeriodAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.GUARDIAN_PERIOD_ALERTS_ENABLED] = enabled }
  }

  suspend fun setNoticeAlertsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { it[Keys.NOTICE_ALERTS_ENABLED] = enabled }
  }

  suspend fun setPeriodReminderLeadMinutes(minutes: Int) {
    context.schoolDataStore.edit { it[Keys.PERIOD_REMINDER_LEAD_MINUTES] = minutes.coerceIn(0, 30) }
  }

  suspend fun setReminderDaysAhead(days: Int) {
    context.schoolDataStore.edit { it[Keys.REMINDER_DAYS_AHEAD] = days.coerceIn(1, 14) }
  }

  suspend fun setNotificationTargetClass(schoolClass: String) {
    val clean = if (schoolClass == "all" || schoolClass in SCHOOL_CLASSES) schoolClass else "all"
    context.schoolDataStore.edit { it[Keys.TARGET_CLASS] = clean }
  }

  suspend fun saveLoggedInUserIdentity(email: String, name: String, roleRaw: String) {
    val cleanEmail = email.trim().lowercase()
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LOGGED_IN_EMAIL] = cleanEmail
      prefs[Keys.LOGGED_IN_NAME] = name.trim()
      prefs[Keys.LOGGED_IN_ROLE] = roleRaw
    }
  }

  suspend fun clearLoggedInUserIdentity() {
    context.schoolDataStore.edit { prefs ->
      prefs.remove(Keys.LOGGED_IN_EMAIL)
      prefs.remove(Keys.LOGGED_IN_NAME)
      prefs.remove(Keys.LOGGED_IN_ROLE)
    }
  }

  suspend fun getLoggedInUserIdentity(): LoggedInUserCache {
    val prefs = context.schoolDataStore.data.first()
    return LoggedInUserCache(
      emailLower = prefs[Keys.LOGGED_IN_EMAIL] ?: "",
      name = prefs[Keys.LOGGED_IN_NAME] ?: "",
      roleRaw = prefs[Keys.LOGGED_IN_ROLE] ?: UserRole.GUARDIAN.raw,
    )
  }

  suspend fun saveCachedExams(entries: List<ExamRoutineEntry>) {
    val arr = JSONArray()
    entries.take(150).forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("schoolClass", e.schoolClass)
          put("examType", e.examType)
          put("examDate", e.examDate)
          put("timeRange", e.timeRange)
          put("subject", e.subject)
          put("room", e.room)
        }
      )
    }
    context.schoolDataStore.edit { it[Keys.CACHED_EXAMS_JSON] = arr.toString() }
  }

  suspend fun getCachedExams(): List<CachedExamSchedule> {
    val raw = context.schoolDataStore.data.first()[Keys.CACHED_EXAMS_JSON] ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            CachedExamSchedule(
              id = obj.optString("id"),
              schoolClass = obj.optString("schoolClass"),
              examType = obj.optString("examType"),
              examDate = obj.optString("examDate"),
              timeRange = obj.optString("timeRange"),
              subject = obj.optString("subject"),
              room = obj.optString("room"),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun saveCachedClassRoutines(slots: List<ClassRoutineSlot>) {
    val arr = JSONArray()
    slots.take(300).forEach { s ->
      arr.put(
        JSONObject().apply {
          put("id", s.id)
          put("schoolClass", s.schoolClass)
          put("dayOfWeek", s.dayOfWeek)
          put("periodNumber", s.periodNumber)
          put("timeRange", s.timeRange)
          put("subject", s.subject)
          put("teacherName", s.teacherName)
          put("teacherEmail", s.teacherEmail)
          put("room", s.room)
        }
      )
    }
    context.schoolDataStore.edit { it[Keys.CACHED_CLASS_ROUTINES_JSON] = arr.toString() }
  }

  suspend fun saveCachedSscCoachingRoutines(slots: List<SscCoachingSlot>) {
    val arr = JSONArray()
    slots.take(150).forEach { s ->
      arr.put(
        JSONObject().apply {
          put("id", s.id)
          put("dayOfWeek", s.dayOfWeek)
          put("batchName", s.batchName)
          put("timeRange", s.timeRange)
          put("subject", s.subject)
          put("teacherName", s.teacherName)
          put("teacherEmail", s.teacherEmail)
          put("room", s.room)
        }
      )
    }
    context.schoolDataStore.edit { it[Keys.CACHED_SSC_COACHING_JSON] = arr.toString() }
  }

  suspend fun getCachedSscCoachingRoutines(): List<CachedSscCoachingSlot> {
    val raw =
      context.schoolDataStore.data.first()[Keys.CACHED_SSC_COACHING_JSON] ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            CachedSscCoachingSlot(
              id = obj.optString("id"),
              dayOfWeek = obj.optString("dayOfWeek"),
              batchName = obj.optString("batchName"),
              timeRange = obj.optString("timeRange"),
              subject = obj.optString("subject"),
              teacherName = obj.optString("teacherName"),
              teacherEmail = obj.optString("teacherEmail"),
              room = obj.optString("room"),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun getCachedClassRoutines(): List<CachedClassRoutineSlot> {
    val raw =
      context.schoolDataStore.data.first()[Keys.CACHED_CLASS_ROUTINES_JSON] ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            CachedClassRoutineSlot(
              id = obj.optString("id"),
              schoolClass = obj.optString("schoolClass"),
              dayOfWeek = obj.optString("dayOfWeek"),
              periodNumber = obj.optLong("periodNumber", 1L),
              timeRange = obj.optString("timeRange"),
              subject = obj.optString("subject"),
              teacherName = obj.optString("teacherName"),
              teacherEmail = obj.optString("teacherEmail"),
              room = obj.optString("room"),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun isSyllabusBaselineReady(): Boolean =
    context.schoolDataStore.data.first()[Keys.SYLLABUS_BASELINE_READY] ?: false

  suspend fun getSeenSyllabusTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.SEEN_SYLLABUS_TOKENS] ?: emptySet()

  suspend fun updateSeenSyllabusTokens(tokens: Set<String>, markBaselineReady: Boolean = true) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.SEEN_SYLLABUS_TOKENS] = tokens.take(300).toSet()
      if (markBaselineReady) prefs[Keys.SYLLABUS_BASELINE_READY] = true
    }
  }

  suspend fun isNoticeBaselineReady(): Boolean =
    context.schoolDataStore.data.first()[Keys.NOTICE_BASELINE_READY] ?: false

  suspend fun getSeenNoticeTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.SEEN_NOTICE_TOKENS] ?: emptySet()

  suspend fun updateSeenNoticeTokens(tokens: Set<String>, markBaselineReady: Boolean = true) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.SEEN_NOTICE_TOKENS] = tokens.take(300).toSet()
      if (markBaselineReady) prefs[Keys.NOTICE_BASELINE_READY] = true
    }
  }

  suspend fun getNotifiedExamTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.NOTIFIED_EXAM_TOKENS] ?: emptySet()

  suspend fun recordNotifiedExamTokens(todayPrefix: String, newTokens: Set<String>) {
    context.schoolDataStore.edit { prefs ->
      val current = prefs[Keys.NOTIFIED_EXAM_TOKENS] ?: emptySet()
      val keptToday = current.filter { it.startsWith("$todayPrefix:") }.toSet()
      prefs[Keys.NOTIFIED_EXAM_TOKENS] = (keptToday + newTokens).take(200).toSet()
    }
  }

  suspend fun getNotifiedAbsenceTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.NOTIFIED_ABSENCE_TOKENS] ?: emptySet()

  suspend fun recordNotifiedAbsenceTokens(newTokens: Set<String>) {
    context.schoolDataStore.edit { prefs ->
      val current = prefs[Keys.NOTIFIED_ABSENCE_TOKENS] ?: emptySet()
      prefs[Keys.NOTIFIED_ABSENCE_TOKENS] = (current + newTokens).take(300).toSet()
    }
  }

  suspend fun getNotifiedPeriodTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.NOTIFIED_PERIOD_TOKENS] ?: emptySet()

  suspend fun recordNotifiedPeriodTokens(todayPrefix: String, newTokens: Set<String>) {
    context.schoolDataStore.edit { prefs ->
      val current = prefs[Keys.NOTIFIED_PERIOD_TOKENS] ?: emptySet()
      val keptToday = current.filter { it.startsWith("$todayPrefix:") }.toSet()
      prefs[Keys.NOTIFIED_PERIOD_TOKENS] = (keptToday + newTokens).take(200).toSet()
    }
  }

  suspend fun getDismissedFloatingPeriodTokens(): Set<String> =
    context.schoolDataStore.data.first()[Keys.DISMISSED_FLOATING_PERIOD_TOKENS] ?: emptySet()

  suspend fun dismissFloatingPeriodToken(todayPrefix: String, token: String) {
    context.schoolDataStore.edit { prefs ->
      val current = prefs[Keys.DISMISSED_FLOATING_PERIOD_TOKENS] ?: emptySet()
      val keptToday = current.filter { it.startsWith("$todayPrefix:") }.toSet()
      prefs[Keys.DISMISSED_FLOATING_PERIOD_TOKENS] = (keptToday + token).take(200).toSet()
    }
  }

  suspend fun setPinLockEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.PIN_LOCK_ENABLED] = enabled
      if (!enabled) {
        prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
        prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
      }
    }
  }

  suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { prefs -> prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled }
  }

  suspend fun setScreenCaptureProtectionEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { prefs -> prefs[Keys.SCREEN_CAPTURE_PROTECTION] = enabled }
  }

  suspend fun resetPinLockout() {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
    }
  }

  private suspend fun matchesStoredPinAndMigrateIfNeeded(
    candidatePin: String,
    prefs: Preferences,
  ): Boolean {
    val storedHash = prefs[Keys.STAFF_PIN_HASH]
    val storedSalt = prefs[Keys.STAFF_PIN_SALT]
    if (!storedHash.isNullOrBlank() && !storedSalt.isNullOrBlank()) {
      return PinCryptoHelper.verifyPinConstantTime(candidatePin, storedHash, storedSalt)
    }

    val legacyPlain = prefs[Keys.STAFF_PIN]
    val effectivePlain = legacyPlain ?: DEFAULT_LEGACY_PIN
    val matched = candidatePin == effectivePlain
    if (!legacyPlain.isNullOrBlank()) {
      // Migrate legacy plaintext PIN to salted PBKDF2 hash immediately and scrub plaintext
      val salt = PinCryptoHelper.generateSaltHex()
      val hash = PinCryptoHelper.hashPin(effectivePlain, salt)
      context.schoolDataStore.edit { editPrefs ->
        editPrefs[Keys.STAFF_PIN_SALT] = salt
        editPrefs[Keys.STAFF_PIN_HASH] = hash
        editPrefs[Keys.IS_CUSTOM_PIN_SET] = effectivePlain != DEFAULT_LEGACY_PIN
        editPrefs.remove(Keys.STAFF_PIN)
      }
    }
    return matched
  }

  suspend fun verifyPin(
    enteredPin: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): PinVerifyResult {
    val prefs = context.schoolDataStore.data.first()
    val lockoutUntil = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L
    if (nowMillis < lockoutUntil) {
      val remSec = ((lockoutUntil - nowMillis + 999L) / 1000L).coerceAtLeast(1L)
      return PinVerifyResult.LockedOut(remSec)
    }

    val matched = matchesStoredPinAndMigrateIfNeeded(enteredPin, prefs)
    if (matched) {
      context.schoolDataStore.edit { editPrefs ->
        editPrefs[Keys.FAILED_PIN_ATTEMPTS] = 0
        editPrefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
      }
      return PinVerifyResult.Success
    }

    val nextFailures = (prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0) + 1
    if (nextFailures >= MAX_PIN_ATTEMPTS) {
      val penaltyMultiplier = ((nextFailures - MAX_PIN_ATTEMPTS) / MAX_PIN_ATTEMPTS + 1).coerceIn(1, 5)
      val cooldownMs = BASE_LOCKOUT_MS * penaltyMultiplier
      context.schoolDataStore.edit { editPrefs ->
        editPrefs[Keys.FAILED_PIN_ATTEMPTS] = nextFailures
        editPrefs[Keys.PIN_LOCKOUT_UNTIL_MS] = nowMillis + cooldownMs
      }
      return PinVerifyResult.LockedOut(cooldownMs / 1000L)
    } else {
      context.schoolDataStore.edit { editPrefs ->
        editPrefs[Keys.FAILED_PIN_ATTEMPTS] = nextFailures
      }
      return PinVerifyResult.Invalid(remainingAttempts = (MAX_PIN_ATTEMPTS - nextFailures).coerceAtLeast(1))
    }
  }

  suspend fun changePin(
    oldPin: String,
    newPin: String,
    confirmPin: String,
  ): Result<String> {
    val prefs = context.schoolDataStore.data.first()
    if (!matchesStoredPinAndMigrateIfNeeded(oldPin, prefs)) {
      return Result.failure(IllegalArgumentException("বর্তমান পাসওয়ার্ড সঠিক নয়।"))
    }
    if (newPin.length !in 4..32) {
      return Result.failure(IllegalArgumentException("নতুন পিন ৪ থেকে ৩২ অক্ষরের মধ্যে হতে হবে।"))
    }
    if (PinCryptoHelper.isWeakPin(newPin)) {
      return Result.failure(IllegalArgumentException("নিরাপত্তার জন্য ১২৩৪ বা একরকম সংখ্যার পরিবর্তে শক্তিশালী পিন ব্যবহার করুন।"))
    }
    if (newPin != confirmPin) {
      return Result.failure(IllegalArgumentException("নতুন পাসওয়ার্ড দুটি মিলছে না।"))
    }
    val salt = PinCryptoHelper.generateSaltHex()
    val hash = PinCryptoHelper.hashPin(newPin, salt)
    context.schoolDataStore.edit { editPrefs ->
      editPrefs[Keys.STAFF_PIN_SALT] = salt
      editPrefs[Keys.STAFF_PIN_HASH] = hash
      editPrefs[Keys.IS_CUSTOM_PIN_SET] = true
      editPrefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      editPrefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
      editPrefs.remove(Keys.STAFF_PIN)
    }
    return Result.success("শক্তিশালী পিন নিরাপদভাবে (PBKDF2 এনক্রিপশন) সংরক্ষিত হয়েছে।")
  }

  suspend fun hasImported2026Roster(): Boolean =
    context.schoolDataStore.data.first()[Keys.SHARED_ROSTER_SEEDED] ?: false

  suspend fun mark2026RosterImported() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.SHARED_ROSTER_SEEDED] = true }
  }

  suspend fun hasSeededDefaultStaff(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_STAFF_SEEDED] ?: false

  suspend fun markDefaultStaffSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_STAFF_SEEDED] = true }
  }

  suspend fun hasSeededDefaultRoutine(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_ROUTINE_SEEDED] ?: false

  suspend fun markDefaultRoutineSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_ROUTINE_SEEDED] = true }
  }

  suspend fun hasSeededDefaultExamRoutine(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_EXAM_ROUTINE_SEEDED] ?: false

  suspend fun markDefaultExamRoutineSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_EXAM_ROUTINE_SEEDED] = true }
  }

  suspend fun hasSeededDefaultNirbachoniExamRoutine(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_NIRBACHONI_EXAM_SEEDED] ?: false

  suspend fun markDefaultNirbachoniExamRoutineSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_NIRBACHONI_EXAM_SEEDED] = true }
  }

  suspend fun hasSeededDefaultModelTestExamRoutine(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_MODEL_TEST_EXAM_SEEDED] ?: false

  suspend fun markDefaultModelTestExamRoutineSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_MODEL_TEST_EXAM_SEEDED] = true }
  }

  suspend fun hasSeededDefaultJuniorScholarshipExamRoutine(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_JUNIOR_SCHOLARSHIP_EXAM_SEEDED] ?: false

  suspend fun markDefaultJuniorScholarshipExamRoutineSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_JUNIOR_SCHOLARSHIP_EXAM_SEEDED] = true }
  }

  suspend fun hasSeededDefaultSyllabus(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_SYLLABUS_SEEDED] ?: false

  suspend fun markDefaultSyllabusSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_SYLLABUS_SEEDED] = true }
  }

  suspend fun hasSeededDefaultCameras(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_CCTV_SEEDED] ?: false

  suspend fun markDefaultCamerasSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_CCTV_SEEDED] = true }
  }

  suspend fun hasSeededDefaultSscCoaching(): Boolean =
    context.schoolDataStore.data.first()[Keys.DEFAULT_SSC_COACHING_SEEDED] ?: false

  suspend fun markDefaultSscCoachingSeeded() {
    context.schoolDataStore.edit { prefs -> prefs[Keys.DEFAULT_SSC_COACHING_SEEDED] = true }
  }

  suspend fun getLastHandledSyncNonce(): Long =
    context.schoolDataStore.data.first()[Keys.LAST_SYNC_NONCE] ?: 0L

  suspend fun saveLastHandledSyncNonce(nonce: Long) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LAST_SYNC_NONCE] = nonce
      prefs[Keys.LAST_UPDATE_CHECK_MS] = System.currentTimeMillis()
    }
  }

  suspend fun getLastUpdateCheckMs(): Long =
    context.schoolDataStore.data.first()[Keys.LAST_UPDATE_CHECK_MS] ?: 0L

  suspend fun markUpdateCheckedNow() {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LAST_UPDATE_CHECK_MS] = System.currentTimeMillis()
    }
  }

  suspend fun saveGuardianChildFilter(userId: String, query: String, classFilter: String) {
    val cleanQuery = query.trim()
    val cleanClass = if (classFilter in SCHOOL_CLASSES) classFilter else "all"
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.GUARDIAN_CHILD_OWNER] = userId
      prefs[Keys.GUARDIAN_CHILD_QUERY] = cleanQuery
      prefs[Keys.GUARDIAN_CHILD_CLASS] = cleanClass
    }
  }

  suspend fun getGuardianChildFilter(userId: String): SavedGuardianChildFilter? {
    val prefs = context.schoolDataStore.data.first()
    val owner = prefs[Keys.GUARDIAN_CHILD_OWNER].orEmpty()
    val query = prefs[Keys.GUARDIAN_CHILD_QUERY].orEmpty()
    if (owner != userId || query.isBlank()) return null
    return SavedGuardianChildFilter(
      query = query,
      classFilter = prefs[Keys.GUARDIAN_CHILD_CLASS] ?: "all",
    )
  }

  suspend fun clearGuardianChildFilter() {
    context.schoolDataStore.edit { prefs ->
      prefs.remove(Keys.GUARDIAN_CHILD_OWNER)
      prefs.remove(Keys.GUARDIAN_CHILD_QUERY)
      prefs.remove(Keys.GUARDIAN_CHILD_CLASS)
    }
  }

  val dashboardNotificationConfigFlow: Flow<DashboardNotificationConfig> =
    context.schoolDataStore.data.map { prefs ->
      val orderRaw = prefs[Keys.DASHBOARD_NOTIF_ORDER_JSON].orEmpty()
      val orderedIds =
        runCatching {
          if (orderRaw.isBlank()) emptyList()
          else {
            val arr = JSONArray(orderRaw)
            buildList {
              for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) add(id)
              }
            }
          }
        }.getOrDefault(emptyList())
      DashboardNotificationConfig(
        enabled = prefs[Keys.DASHBOARD_NOTIF_ENABLED] ?: true,
        orderedIds = orderedIds,
        dismissedIds = prefs[Keys.DASHBOARD_NOTIF_DISMISSED_IDS] ?: emptySet(),
      )
    }

  val floatingAlertPositionTopFlow: Flow<Boolean> =
    context.schoolDataStore.data.map { prefs ->
      prefs[Keys.FLOATING_ALERT_POSITION_TOP] ?: true
    }

  val liveBannerPositionTopFlow: Flow<Boolean> =
    context.schoolDataStore.data.map { prefs ->
      prefs[Keys.LIVE_BANNER_POSITION_TOP] ?: false
    }

  val liveBannerOffsetFlow: Flow<Pair<Float, Float>> =
    context.schoolDataStore.data.map { prefs ->
      (prefs[Keys.LIVE_BANNER_OFFSET_X] ?: 0f) to (prefs[Keys.LIVE_BANNER_OFFSET_Y] ?: 0f)
    }

  suspend fun setDashboardNotificationsEnabled(enabled: Boolean) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.DASHBOARD_NOTIF_ENABLED] = enabled
    }
  }

  suspend fun saveDashboardNotificationOrder(orderedIds: List<String>) {
    val arr = JSONArray()
    orderedIds.distinct().forEach { arr.put(it) }
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.DASHBOARD_NOTIF_ORDER_JSON] = arr.toString()
    }
  }

  suspend fun dismissDashboardNotification(itemId: String) {
    context.schoolDataStore.edit { prefs ->
      val current = prefs[Keys.DASHBOARD_NOTIF_DISMISSED_IDS] ?: emptySet()
      prefs[Keys.DASHBOARD_NOTIF_DISMISSED_IDS] = (current + itemId).take(100).toSet()
    }
  }

  suspend fun restoreDismissedDashboardNotifications() {
    context.schoolDataStore.edit { prefs ->
      prefs.remove(Keys.DASHBOARD_NOTIF_DISMISSED_IDS)
    }
  }

  suspend fun setFloatingAlertPositionTop(isTop: Boolean) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.FLOATING_ALERT_POSITION_TOP] = isTop
    }
  }

  suspend fun setLiveBannerPositionTop(isTop: Boolean) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LIVE_BANNER_POSITION_TOP] = isTop
      prefs[Keys.LIVE_BANNER_OFFSET_X] = 0f
      prefs[Keys.LIVE_BANNER_OFFSET_Y] = 0f
    }
  }

  suspend fun saveLiveBannerOffset(offsetX: Float, offsetY: Float) {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LIVE_BANNER_OFFSET_X] = offsetX
      prefs[Keys.LIVE_BANNER_OFFSET_Y] = offsetY
    }
  }

  suspend fun resetLiveBannerPosition() {
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.LIVE_BANNER_OFFSET_X] = 0f
      prefs[Keys.LIVE_BANNER_OFFSET_Y] = 0f
    }
  }

  val promotionHistoryFlow: Flow<List<ClassPromotionLog>> =
    context.schoolDataStore.data.map { prefs ->
      val raw = prefs[Keys.PROMOTION_HISTORY_JSON].orEmpty()
      if (raw.isBlank()) emptyList()
      else {
        runCatching {
          val arr = JSONArray(raw)
          buildList {
            for (i in 0 until arr.length()) {
              val o = arr.optJSONObject(i) ?: continue
              add(
                ClassPromotionLog(
                  id = o.optString("id"),
                  timestampDisplay = o.optString("timestampDisplay"),
                  promotedCount = o.optInt("promotedCount", 0),
                  includeClass8To9 = o.optBoolean("includeClass8To9", true),
                  summaryText = o.optString("summaryText"),
                  reverted = o.optBoolean("reverted", false),
                )
              )
            }
          }
        }.getOrDefault(emptyList())
      }
    }

  val lastPromotionSnapshotFlow: Flow<ClassPromotionSnapshot?> =
    context.schoolDataStore.data.map { prefs ->
      val raw = prefs[Keys.LAST_PROMOTION_SNAPSHOT_JSON].orEmpty()
      if (raw.isBlank()) null
      else {
        runCatching {
          val o = JSONObject(raw)
          val mapObj = o.optJSONObject("previousClassByStudentId") ?: JSONObject()
          val prevMap = linkedMapOf<String, String>()
          val keys = mapObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val v = mapObj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) prevMap[k] = v
          }
          val rollObj = o.optJSONObject("previousRollByStudentId")
          val prevRolls = linkedMapOf<String, String>()
          if (rollObj != null) {
            val rKeys = rollObj.keys()
            while (rKeys.hasNext()) {
              val k = rKeys.next()
              val v = rollObj.optString(k)
              if (k.isNotBlank() && v.isNotBlank()) prevRolls[k] = v
            }
          }
          if (prevMap.isEmpty() && prevRolls.isEmpty()) null
          else {
            ClassPromotionSnapshot(
              logId = o.optString("logId"),
              timestampDisplay = o.optString("timestampDisplay"),
              includeClass8To9 = o.optBoolean("includeClass8To9", true),
              summaryText = o.optString("summaryText"),
              previousClassByStudentId = prevMap,
              previousRollByStudentId = prevRolls,
            )
          }
        }.getOrNull()
      }
    }

  suspend fun savePromotionSnapshotAndLog(
    snapshot: ClassPromotionSnapshot,
    log: ClassPromotionLog,
  ) {
    val existingHistory = promotionHistoryFlow.first()
    val updatedHistory = (listOf(log) + existingHistory).take(15)
    val histArr = JSONArray()
    updatedHistory.forEach { entry ->
      histArr.put(
        JSONObject().apply {
          put("id", entry.id)
          put("timestampDisplay", entry.timestampDisplay)
          put("promotedCount", entry.promotedCount)
          put("includeClass8To9", entry.includeClass8To9)
          put("summaryText", entry.summaryText)
          put("reverted", entry.reverted)
        }
      )
    }
    val snapJson =
      JSONObject().apply {
        put("logId", snapshot.logId)
        put("timestampDisplay", snapshot.timestampDisplay)
        put("includeClass8To9", snapshot.includeClass8To9)
        put("summaryText", snapshot.summaryText)
        val mapObj = JSONObject()
        snapshot.previousClassByStudentId.forEach { (id, cls) -> mapObj.put(id, cls) }
        put("previousClassByStudentId", mapObj)
        val rollObj = JSONObject()
        snapshot.previousRollByStudentId.forEach { (id, r) -> rollObj.put(id, r) }
        put("previousRollByStudentId", rollObj)
      }
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.PROMOTION_HISTORY_JSON] = histArr.toString()
      prefs[Keys.LAST_PROMOTION_SNAPSHOT_JSON] = snapJson.toString()
    }
  }

  suspend fun markLastPromotionReverted(logId: String) {
    val existingHistory = promotionHistoryFlow.first()
    val updatedHistory =
      existingHistory.map { entry ->
        if (entry.id == logId) entry.copy(reverted = true) else entry
      }
    val histArr = JSONArray()
    updatedHistory.forEach { entry ->
      histArr.put(
        JSONObject().apply {
          put("id", entry.id)
          put("timestampDisplay", entry.timestampDisplay)
          put("promotedCount", entry.promotedCount)
          put("includeClass8To9", entry.includeClass8To9)
          put("summaryText", entry.summaryText)
          put("reverted", entry.reverted)
        }
      )
    }
    context.schoolDataStore.edit { prefs ->
      prefs[Keys.PROMOTION_HISTORY_JSON] = histArr.toString()
      prefs.remove(Keys.LAST_PROMOTION_SNAPSHOT_JSON)
    }
  }

  private companion object {
    const val DEFAULT_LEGACY_PIN = "1234"
    const val MAX_PIN_ATTEMPTS = 5
    const val BASE_LOCKOUT_MS = 60_000L
  }
}
