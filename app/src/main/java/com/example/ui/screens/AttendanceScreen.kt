package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.ui.UiState
import com.example.ui.components.CallGuardianIconButton
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors

@Composable
fun AttendanceScreen(
  studentsState: UiState<List<Student>>,
  attendanceState: UiState<List<AttendanceRecord>>,
  pendingSyncDocIds: Set<String> = emptySet(),
  isFromCache: Boolean = false,
  isBusy: Boolean,
  defaultClass: String = "৬",
  requestedClass: String? = null,
  classRequestNonce: Int = 0,
  isAssistantTeacher: Boolean = false,
  canViewPhone: Boolean = false,
  onSaveAttendance: (schoolClass: String, date: String, statuses: Map<String, String>) -> Unit,
) {
  var selectedClass by rememberSaveable(defaultClass) {
    mutableStateOf(
      if (defaultClass in com.example.data.SCHOOL_CLASSES) defaultClass else "৬"
    )
  }
  LaunchedEffect(classRequestNonce) {
    if (classRequestNonce > 0 && requestedClass in com.example.data.SCHOOL_CLASSES) {
      selectedClass = requestedClass!!
    }
  }
  var selectedDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var statusFilter by rememberSaveable { mutableStateOf("all") }
  val schoolColors = LocalSchoolColors.current

  val draftStatuses = remember { mutableStateMapOf<String, String>() }

  val records = (attendanceState as? UiState.Success)?.data ?: emptyList()
  val recordForSelection =
    remember(records, selectedClass, selectedDate) {
      records.firstOrNull { it.schoolClass == selectedClass && it.date == selectedDate }
    }
  val savedStatusesForSelection = recordForSelection?.statuses ?: emptyMap()
  val currentDocId =
    remember(selectedClass, selectedDate) {
      SchoolFormatters.attendanceDocId(selectedClass, selectedDate)
    }
  val isPendingCloudSync = currentDocId in pendingSyncDocIds

  LaunchedEffect(selectedClass, selectedDate, savedStatusesForSelection) {
    draftStatuses.clear()
    draftStatuses.putAll(savedStatusesForSelection)
  }

  val hasUnsavedChanges = draftStatuses.toMap() != savedStatusesForSelection

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "দৈনিক হাজিরা",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              buildString {
                append(SchoolFormatters.formatClassLabel(selectedClass))
                append(" • ")
                append(selectedDate)
                if (isAssistantTeacher) append(" • শিক্ষক মোড")
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Button(
          onClick = { onSaveAttendance(selectedClass, selectedDate, draftStatuses.toMap()) },
          enabled = !isBusy && draftStatuses.isNotEmpty(),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("save_attendance_btn"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (hasUnsavedChanges) "সিঙ্ক" else "সংরক্ষণ",
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }

    UiStateSection(
      state = studentsState,
      modifier = Modifier.weight(1f),
    ) { allStudents ->
      val classStudents =
        remember(allStudents, selectedClass) {
          allStudents
            .filter { it.schoolClass == selectedClass }
            .sortedWith(compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll }))
        }
      val presentCount =
        classStudents.count { draftStatuses[it.id] == AttendanceStatus.PRESENT.raw }
      val absentCount =
        classStudents.count { draftStatuses[it.id] == AttendanceStatus.ABSENT.raw }
      val lateCount =
        classStudents.count { draftStatuses[it.id] == AttendanceStatus.LATE.raw }
      val unmarkedCount =
        classStudents.count { draftStatuses[it.id] == null }

      val visibleStudents =
        remember(classStudents, searchQuery, statusFilter, draftStatuses.toMap(), canViewPhone) {
          val q = searchQuery.trim().lowercase()
          val qDigits = SchoolFormatters.normalizePhoneDigits(q)
          classStudents.filter { st ->
            val stStatus = draftStatuses[st.id]
            val matchesFilter =
              when (statusFilter) {
                "unmarked" -> stStatus == null
                AttendanceStatus.ABSENT.raw -> stStatus == AttendanceStatus.ABSENT.raw
                AttendanceStatus.LATE.raw -> stStatus == AttendanceStatus.LATE.raw
                else -> true
              }
            val matchesQuery =
              if (q.isEmpty()) true
              else {
                st.name.lowercase().contains(q) ||
                  st.roll.lowercase().contains(q) ||
                  (canViewPhone &&
                    (st.phone.lowercase().contains(q) ||
                      (qDigits.isNotEmpty() &&
                        SchoolFormatters.normalizePhoneDigits(st.phone).contains(qDigits))))
              }
            matchesFilter && matchesQuery
          }
        }

      var inspectedStudent by remember { mutableStateOf<Student?>(null) }

      val syncBannerBg =
        when {
          hasUnsavedChanges -> schoolColors.lateContainer
          isPendingCloudSync -> MaterialTheme.colorScheme.secondaryContainer
          recordForSelection != null -> schoolColors.presentContainer
          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        }
      val syncBannerFg =
        when {
          hasUnsavedChanges -> schoolColors.onLateContainer
          isPendingCloudSync -> MaterialTheme.colorScheme.onSecondaryContainer
          recordForSelection != null -> schoolColors.onPresentContainer
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
      val syncBannerIcon =
        when {
          hasUnsavedChanges -> Icons.Rounded.EditNote
          isPendingCloudSync -> Icons.Rounded.CloudSync
          else -> Icons.Rounded.CloudDone
        }
      val syncBannerText =
        when {
          hasUnsavedChanges ->
            "অসংরক্ষিত পরিবর্তন (${draftStatuses.size} জন চিহ্নিত) — উপরে বা নিচে সিঙ্ক করুন"
          isPendingCloudSync ->
            "অফলাইন কিউতে সংরক্ষিত — ইন্টারনেট পেলেই Firestore-এ সিঙ্ক হবে"
          recordForSelection != null -> {
            val roleText =
              if (recordForSelection.markedByRole == "admin") "প্রধান শিক্ষক" else "সহকারী শিক্ষক"
            val timeText = SchoolFormatters.formatTimestampShort(recordForSelection.updatedAt)
            val markerPart =
              if (recordForSelection.markedByName.isNotBlank()) {
                " • ${recordForSelection.markedByName} ($roleText)"
              } else {
                ""
              }
            val timePart = if (timeText.isNotBlank()) " • $timeText" else ""
            val cacheSuffix = if (isFromCache) " [ক্যাশ]" else ""
            "লাইভ সিঙ্ক হয়েছে$cacheSuffix$markerPart$timePart"
          }
          else ->
            "এই তারিখ ও শ্রেণির হাজিরা এখনো Firestore-এ সংরক্ষিত হয়নি"
        }

      Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
          modifier = Modifier.weight(1f).testTag("attendance_student_list"),
          contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 76.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          item(key = "attendance_controls_header") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ClassFilterRow(
                selectedClass = selectedClass,
                onSelectClass = { selectedClass = it },
              )
              DateSelectorField(
                label = "হাজিরার তারিখ",
                dateIso = selectedDate,
                onDateSelected = { selectedDate = it },
                testTag = "attendance_date_selector",
              )
              Surface(
                color = syncBannerBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("attendance_live_attribution"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = syncBannerIcon,
                    contentDescription = null,
                    tint = syncBannerFg,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = syncBannerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = syncBannerFg,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text(
                    if (canViewPhone) "নাম, রোল বা মোবাইল নম্বর দিয়ে খুঁজুন"
                    else "নাম বা রোল দিয়ে খুঁজুন",
                    maxLines = 1,
                  )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("attendance_search_input"),
              )
              if (classStudents.isNotEmpty()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilledTonalButton(
                    onClick = {
                      if (unmarkedCount in 1 until classStudents.size) {
                        classStudents.forEach { st ->
                          if (draftStatuses[st.id] == null) {
                            draftStatuses[st.id] = AttendanceStatus.PRESENT.raw
                          }
                        }
                      } else {
                        classStudents.forEach { st ->
                          draftStatuses[st.id] = AttendanceStatus.PRESENT.raw
                        }
                      }
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("mark_all_present_btn"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text =
                        if (unmarkedCount in 1 until classStudents.size) "বাকি সব উপস্থিত"
                        else "সব উপস্থিত",
                      maxLines = 1,
                      softWrap = false,
                    )
                  }

                  Button(
                    onClick = {
                      onSaveAttendance(selectedClass, selectedDate, draftStatuses.toMap())
                    },
                    enabled = !isBusy && draftStatuses.isNotEmpty(),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_attendance_inline_btn"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = if (hasUnsavedChanges) "হাজিরা সিঙ্ক করুন" else "হাজিরা সংরক্ষণ",
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  FilterChip(
                    selected = statusFilter == "all",
                    onClick = { statusFilter = "all" },
                    label = { Text("সবাই (${classStudents.size})") },
                  )
                  FilterChip(
                    selected = statusFilter == "unmarked",
                    onClick = { statusFilter = "unmarked" },
                    label = { Text("অচিহ্নিত ($unmarkedCount)") },
                  )
                  FilterChip(
                    selected = statusFilter == AttendanceStatus.ABSENT.raw,
                    onClick = { statusFilter = AttendanceStatus.ABSENT.raw },
                    label = { Text("অনুপস্থিত ($absentCount)") },
                  )
                  FilterChip(
                    selected = statusFilter == AttendanceStatus.LATE.raw,
                    onClick = { statusFilter = AttendanceStatus.LATE.raw },
                    label = { Text("দেরি ($lateCount)") },
                  )
                }

                if (visibleStudents.isNotEmpty()) {
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "রোল",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.width(34.dp),
                      )
                      Text(
                        text = "শিক্ষার্থীর নাম",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text = "উপস্থিত • অনুপস্থিত • দেরি",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }
                }
              }
            }
          }

          if (classStudents.isEmpty()) {
            item(key = "attendance_empty_class") {
              EmptyStateCard(
                icon = Icons.Rounded.Groups,
                title = "শ্রেণি $selectedClass-এ শিক্ষার্থী নেই",
                subtitle = "প্রথমে শিক্ষার্থী ট্যাব থেকে এই শ্রেণির শিক্ষার্থী যোগ করুন।",
              )
            }
          } else if (visibleStudents.isEmpty()) {
            item(key = "attendance_empty_search") {
              EmptyStateCard(
                icon = Icons.Rounded.Search,
                title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                subtitle =
                  if (canViewPhone) "নাম, রোল বা মোবাইল নম্বর পরিবর্তন করে খুঁজুন।"
                  else "নাম বা রোল পরিবর্তন করে খুঁজুন।",
              )
            }
          } else {
            items(visibleStudents, key = { it.id }) { student ->
              val status = draftStatuses[student.id]
              Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
              ) {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .padding(horizontal = 8.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Surface(
                    onClick = { inspectedStudent = student },
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.width(32.dp),
                  ) {
                    Text(
                      text = student.roll,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      maxLines = 1,
                      softWrap = false,
                      modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                      textAlign = TextAlign.Center,
                    )
                  }

                  Surface(
                    onClick = { inspectedStudent = student },
                    color = Color.Transparent,
                    modifier = Modifier.weight(1f),
                  ) {
                    Text(
                      text = student.name,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      softWrap = false,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                    )
                  }

                  Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    AttendanceChoiceButton(
                      label = AttendanceStatus.PRESENT.labelBn,
                      selected = status == AttendanceStatus.PRESENT.raw,
                      activeColor = schoolColors.present,
                      onClick = { draftStatuses[student.id] = AttendanceStatus.PRESENT.raw },
                      modifier = Modifier.testTag("att_present_${student.id}"),
                    )
                    AttendanceChoiceButton(
                      label = AttendanceStatus.ABSENT.labelBn,
                      selected = status == AttendanceStatus.ABSENT.raw,
                      activeColor = schoolColors.absent,
                      onClick = { draftStatuses[student.id] = AttendanceStatus.ABSENT.raw },
                      modifier = Modifier.testTag("att_absent_${student.id}"),
                    )
                    AttendanceChoiceButton(
                      label = AttendanceStatus.LATE.labelBn,
                      selected = status == AttendanceStatus.LATE.raw,
                      activeColor = schoolColors.late,
                      onClick = { draftStatuses[student.id] = AttendanceStatus.LATE.raw },
                      modifier = Modifier.testTag("att_late_${student.id}"),
                    )
                  }
                }
              }
            }
          }
        }

        inspectedStudent?.let { target ->
          AlertDialog(
            onDismissRequest = { inspectedStudent = null },
            title = { Text("${target.name} (রোল ${target.roll})") },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("শ্রেণি: ${target.schoolClass}")
                if (target.father.isNotBlank()) Text("পিতা: ${target.father}")
                if (target.guardian.isNotBlank()) Text("অভিভাবক: ${target.guardian}")
                if (canViewPhone) {
                  Text("মোবাইল: ${target.phone.ifBlank { "দেওয়া নেই" }}")
                }
              }
            },
            confirmButton = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (canViewPhone) {
                  CallGuardianIconButton(
                    phone = target.phone,
                    modifier = Modifier.testTag("call_att_student_${target.id}"),
                  )
                }
                TextButton(onClick = { inspectedStudent = null }) {
                  Text("বন্ধ করুন")
                }
              }
            },
          )
        }

        if (classStudents.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "মোট: ${classStudents.size}  |  উপস্থিত: $presentCount  |  অনুপস্থিত: $absentCount  |  দেরি: $lateCount",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AttendanceChoiceButton(
  label: String,
  selected: Boolean,
  activeColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.heightIn(min = 48.dp),
    shape = RoundedCornerShape(8.dp),
    color = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border =
      if (selected) null
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
      Text(
        text = label,
        fontSize = 10.5.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        letterSpacing = (-0.2).sp,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}
