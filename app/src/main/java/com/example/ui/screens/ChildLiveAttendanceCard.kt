package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceStatus
import com.example.data.PRIMARY_HEAD_TEACHER_EMAIL
import com.example.data.SchoolFormatters
import com.example.data.UserRole
import com.example.ui.GuardianSearchState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChildLiveAttendanceCard(
  guardianSearchState: GuardianSearchState,
  savedQuery: String,
  savedClassFilter: String,
  onSearch: (query: String, classFilter: String?, checkDate: String) -> Unit,
  onRefresh: () -> Unit,
  onClearSaved: () -> Unit,
  onOpenDetailedLookup: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val todayIso = remember { SchoolFormatters.todayIsoDate() }

  var queryInput by rememberSaveable(savedQuery) { mutableStateOf(savedQuery) }
  var classFilter by rememberSaveable(savedClassFilter) { mutableStateOf(savedClassFilter) }
  var isEditingQuery by rememberSaveable { mutableStateOf(savedQuery.isBlank()) }
  var selectedStudentId by rememberSaveable { mutableStateOf("") }

  val results = (guardianSearchState as? GuardianSearchState.Results)?.items ?: emptyList()

  LaunchedEffect(results, savedQuery) {
    if (results.isNotEmpty()) {
      isEditingQuery = false
      if (results.none { it.student.id == selectedStudentId }) {
        selectedStudentId = results.first().student.id
      }
    } else if (savedQuery.isBlank() && guardianSearchState is GuardianSearchState.Idle) {
      isEditingQuery = true
    }
  }

  val activeResult = results.firstOrNull { it.student.id == selectedStudentId } ?: results.firstOrNull()

  Card(
    modifier = Modifier.fillMaxWidth().testTag("guardian_live_attendance_card"),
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.AssignmentTurnedIn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = "সন্তানের আজকের উপস্থিতি (লাইভ)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "কার সন্তান আজ স্কুলে উপস্থিত হয়েছে কি হয়নি তা সরাসরি দেখুন",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (!isEditingQuery && savedQuery.isNotBlank()) {
          IconButton(
            onClick = onRefresh,
            enabled = guardianSearchState !is GuardianSearchState.Loading,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("guardian_live_refresh_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "উপস্থিতি রিফ্রেশ করুন",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (isEditingQuery || activeResult == null) {
        ClassFilterRow(
          selectedClass = classFilter,
          onSelectClass = { classFilter = it },
          includeAll = true,
        )

        OutlinedTextField(
          value = queryInput,
          onValueChange = { queryInput = it },
          label = { Text("অভিভাবকের মোবাইল বা শিক্ষার্থীর নাম / রোল") },
          placeholder = { Text("যেমন: 01712345678 অথবা শ্রেণি নির্বাচন করে রোল") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("dashboard_child_query_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              onSearch(queryInput, classFilter.takeIf { it != "all" }, todayIso)
            },
            enabled = queryInput.isNotBlank() && guardianSearchState !is GuardianSearchState.Loading,
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("dashboard_child_check_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("উপস্থিতি যাচাই করুন", maxLines = 1)
          }
          if (results.isNotEmpty() && isEditingQuery) {
            OutlinedButton(
              onClick = { isEditingQuery = false },
              modifier = Modifier.height(48.dp).minimumInteractiveComponentSize(),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("বাতিল", maxLines = 1)
            }
          }
        }
      }

      when (guardianSearchState) {
        GuardianSearchState.Idle -> Unit

        GuardianSearchState.Loading -> {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
          }
        }

        is GuardianSearchState.Error -> {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = guardianSearchState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        is GuardianSearchState.Results -> {
          if (results.isEmpty()) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "কোনো শিক্ষার্থী পাওয়া যায়নি। সঠিক ১১ সংখ্যার মোবাইল নম্বর অথবা শ্রেণি নির্বাচন করে শিক্ষার্থীর রোল/পূর্ণ নাম লিখুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          } else if (activeResult != null) {
            if (results.size > 1) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                results.take(8).forEach { item ->
                  val st = item.student
                  FilterChip(
                    selected = st.id == activeResult.student.id,
                    onClick = { selectedStudentId = st.id },
                    label = {
                      Text(
                        text = "${st.name} (${SchoolFormatters.formatClassLabel(st.schoolClass)}, রোল ${st.roll})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                  )
                }
              }
            }

            val st = activeResult.student
            val classRecords =
              remember(activeResult.attendanceRecords, st.schoolClass) {
                activeResult.attendanceRecords
                  .filter { it.schoolClass == st.schoolClass }
                  .sortedByDescending { it.date }
              }
            val todayRecord = remember(classRecords, todayIso) { classRecords.firstOrNull { it.date == todayIso } }
            val todayStatus = AttendanceStatus.fromRaw(todayRecord?.statuses?.get(st.id))

            val (statusLabel, statusSub, bg, fg, icon) =
              when (todayStatus) {
                AttendanceStatus.PRESENT ->
                  ChildStatusBannerData(
                    title = "আজ উপস্থিত — ক্লাসে আছেন",
                    subtitle = "তারিখ: $todayIso",
                    bg = schoolColors.presentContainer,
                    fg = schoolColors.onPresentContainer,
                    icon = Icons.Rounded.CheckCircle,
                  )
                AttendanceStatus.ABSENT ->
                  ChildStatusBannerData(
                    title = "আজ অনুপস্থিত — স্কুলে আসেনি",
                    subtitle = "তারিখ: $todayIso • অনুগ্রহ করে খোঁজ নিন",
                    bg = schoolColors.absentContainer,
                    fg = schoolColors.onAbsentContainer,
                    icon = Icons.Rounded.Cancel,
                  )
                AttendanceStatus.LATE ->
                  ChildStatusBannerData(
                    title = "আজ দেরিতে উপস্থিত",
                    subtitle = "তারিখ: $todayIso",
                    bg = schoolColors.lateContainer,
                    fg = schoolColors.onLateContainer,
                    icon = Icons.Rounded.Schedule,
                  )
                null ->
                  ChildStatusBannerData(
                    title = "আজকের হাজিরা এখনো নেওয়া হয়নি",
                    subtitle = "তারিখ: $todayIso",
                    bg = MaterialTheme.colorScheme.surfaceVariant,
                    fg = MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = Icons.Rounded.Info,
                  )
              }

            Surface(
              color = bg,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("dashboard_child_status_banner"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = st.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = fg,
                    )
                    Text(
                      text = "${SchoolFormatters.formatClassLabel(st.schoolClass)} • রোল ${st.roll}",
                      style = MaterialTheme.typography.labelMedium,
                      color = fg.copy(alpha = 0.9f),
                    )
                  }
                  Icon(
                    imageVector = icon,
                    contentDescription = statusLabel,
                    tint = fg,
                    modifier = Modifier.size(28.dp),
                  )
                }

                HorizontalDivider(color = fg.copy(alpha = 0.2f))

                Text(
                  text = statusLabel,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = fg,
                )
                Text(
                  text =
                    buildString {
                      append(statusSub)
                      if (todayRecord != null && todayRecord.markedByName.isNotBlank()) {
                        append(" • শিক্ষক: ${todayRecord.markedByName}")
                        val ts = SchoolFormatters.formatTimestampShort(todayRecord.updatedAt)
                        if (ts.isNotBlank()) append(" ($ts)")
                      }
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = fg.copy(alpha = 0.88f),
                )
              }
            }

            val recent7 =
              remember(classRecords, st.id) {
                classRecords
                  .mapNotNull { rec ->
                    val status = AttendanceStatus.fromRaw(rec.statuses[st.id]) ?: return@mapNotNull null
                    rec.date to status
                  }
                  .take(5)
              }

            if (recent7.isNotEmpty()) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "সাম্প্রতিক হাজিরা রেকর্ড:",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  recent7.forEach { (dt, status) ->
                    val (cBg, cFg) =
                      when (status) {
                        AttendanceStatus.PRESENT -> schoolColors.presentContainer to schoolColors.onPresentContainer
                        AttendanceStatus.ABSENT -> schoolColors.absentContainer to schoolColors.onAbsentContainer
                        AttendanceStatus.LATE -> schoolColors.lateContainer to schoolColors.onLateContainer
                      }
                    StatusBadge(
                      text = "${dt.takeLast(5)} • ${status.labelBn}",
                      containerColor = cBg,
                      contentColor = cFg,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = onOpenDetailedLookup,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text("সম্পূর্ণ হাজিরা ও ফলাফল", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              TextButton(
                onClick = { isEditingQuery = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_change_child_btn"),
              ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("পরিবর্তন")
              }
            }
            if (savedQuery.isNotBlank() && isEditingQuery) {
              TextButton(
                onClick = {
                  queryInput = ""
                  classFilter = "all"
                  onClearSaved()
                },
              ) {
                Text("সংরক্ষিত সন্তান মুছুন")
              }
            }
          }
        }
      }
    }
  }
}

private data class ChildStatusBannerData(
  val title: String,
  val subtitle: String,
  val bg: androidx.compose.ui.graphics.Color,
  val fg: androidx.compose.ui.graphics.Color,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
fun RoleAccessInfoBanner(
  userRole: UserRole,
  userEmail: String?,
) {
  if (userRole == UserRole.ADMIN) return

  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("role_access_info_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Info,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(20.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text =
            if (userRole == UserRole.TEACHER) "সাধারণ শিক্ষক অনুমতি (হাজিরা ও পর্যবেক্ষণ)"
            else "সবার জন্য উন্মুক্ত ব্যবহার (অভিভাবক ও শিক্ষার্থী)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
          text =
            if (userRole == UserRole.TEACHER) {
              "আপনি সরাসরি শিক্ষার্থীদের দৈনিক হাজিরা নিতে পারবেন এবং অনলাইন ভর্তি আবেদন, রিপোর্ট, রুটিন ও ফলাফল দেখতে পারবেন। সকল তথ্য সম্পাদনা ও ভর্তি অনুমোদনের ক্ষমতা শুধু প্রধান শিক্ষকের।"
            } else {
              buildString {
                append("আপনি অনলাইন ভর্তি ফরম পূরণ ও PDF ডাউনলোড, সন্তানের আজকের উপস্থিতি ও ফলাফল (PDF), নোটিশ বোর্ড, ক্লাস রুটিন, সিলেবাস এবং স্কুলের ফেসবুক/জিমেইল দেখতে পারবেন। ")
                if (!userEmail.isNullOrBlank()) {
                  append("আপনি শিক্ষক হলে হাজিরা নেওয়ার অনুমতি পেতে প্রধান শিক্ষক ($PRIMARY_HEAD_TEACHER_EMAIL)-কে আপনার Gmail ($userEmail) যুক্ত করতে বলুন।")
                }
              }
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }
  }
}
