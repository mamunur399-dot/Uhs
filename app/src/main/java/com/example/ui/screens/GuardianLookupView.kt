package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AttendanceStatus
import com.example.data.EXAM_TYPES
import com.example.data.ExamRoutineEntry
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.reports.PdfReportGenerator
import com.example.ui.GuardianSearchState
import com.example.ui.components.CallGuardianIconButton
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.WebsitePhotoPickerDialog
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuardianLookupView(
  guardianSearchState: GuardianSearchState,
  onSearch: (query: String, classFilter: String?, checkDate: String) -> Unit,
  onResetSearch: () -> Unit,
  isStaff: Boolean = false,
  isAdmin: Boolean = false,
  canViewPhone: Boolean = false,
  savedQuery: String = "",
  savedClassFilter: String = "all",
  examRoutines: List<ExamRoutineEntry> = emptyList(),
  admitInstructions: List<String> = SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN,
  onClearSavedChild: (() -> Unit)? = null,
  onFeedback: (String) -> Unit = {},
) {
  val context = LocalContext.current
  var query by rememberSaveable(savedQuery) { mutableStateOf(savedQuery) }
  var classFilter by rememberSaveable(savedClassFilter) { mutableStateOf(savedClassFilter) }
  var selectedChildId by rememberSaveable { mutableStateOf("") }
  var checkDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var admitExamType by rememberSaveable { mutableStateOf(EXAM_TYPES.first()) }
  val schoolColors = LocalSchoolColors.current

  val resultsList = (guardianSearchState as? GuardianSearchState.Results)?.items ?: emptyList()

  LaunchedEffect(resultsList) {
    if (resultsList.none { it.student.id == selectedChildId }) {
      selectedChildId = resultsList.firstOrNull()?.student?.id ?: ""
    }
  }

  val activeResult = resultsList.firstOrNull { it.student.id == selectedChildId }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text =
        when {
          canViewPhone ->
            "অভিভাবকের মোবাইল নম্বর অথবা শিক্ষার্থীর নাম, পিতার নাম বা রোল দিয়ে সন্তানের ক্লাস উপস্থিতি ও পরীক্ষার ফলাফল দেখুন।"
          isStaff ->
            "শ্রেণি নির্বাচন করে শিক্ষার্থীর নাম বা রোল লিখে উপস্থিতি ও পরীক্ষার ফলাফল দেখুন।"
          else ->
            "অভিভাবকের মোবাইল নম্বর অথবা শিক্ষার্থীর নাম, পিতার নাম বা রোল (শ্রেণি নির্বাচন করলে দ্রুত পাওয়া যাবে) লিখে সন্তানের উপস্থিতি ও পরীক্ষার ফলাফল দেখুন।"
        },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    ClassFilterRow(
      selectedClass = classFilter,
      onSelectClass = { classFilter = it },
      includeAll = true,
    )

    OutlinedTextField(
      value = query,
      onValueChange = {
        query = it
        if (it.isBlank()) onResetSearch()
      },
      label = {
        Text(
          if (isStaff && !canViewPhone) "শিক্ষার্থীর নাম বা রোল"
          else "অভিভাবকের মোবাইল নম্বর বা শিক্ষার্থীর নাম / রোল"
        )
      },
      placeholder = {
        Text(
          if (isStaff && !canViewPhone) "শ্রেণি নির্বাচন করে শিক্ষার্থীর নাম বা রোল লিখুন"
          else "যেমন: 01712345678 অথবা শ্রেণি নির্বাচন করে নাম/রোল"
        )
      },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("guardian_search_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = { onSearch(query, classFilter.takeIf { it != "all" }, checkDate) },
        enabled = query.isNotBlank() && guardianSearchState !is GuardianSearchState.Loading,
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .testTag("guardian_search_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("উপস্থিতি ও ফলাফল দেখুন", maxLines = 1)
      }
      if (!isStaff && savedQuery.isNotBlank() && onClearSavedChild != null) {
        androidx.compose.material3.OutlinedButton(
          onClick = {
            query = ""
            classFilter = "all"
            onClearSavedChild()
          },
          modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("guardian_clear_saved_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("মুছুন", maxLines = 1)
        }
      }
    }

    when (guardianSearchState) {
      GuardianSearchState.Idle -> Unit

      GuardianSearchState.Loading -> {
        Box(
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }

      is GuardianSearchState.Error -> {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = guardianSearchState.message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp),
          )
        }
      }

      is GuardianSearchState.Results -> {
        if (resultsList.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.Search,
            title = "শিক্ষার্থী পাওয়া যায়নি",
            subtitle = "সঠিক মোবাইল নম্বর অথবা উপরে শ্রেণি নির্বাচন করে শিক্ষার্থীর পূর্ণ নাম/রোল দিয়ে আবার খুঁজুন।",
          )
        } else {
          if (resultsList.size > 1) {
            Text(
              text = "মিল পাওয়া শিক্ষার্থী (${resultsList.size} জন) — নির্বাচন করুন:",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              resultsList.take(12).forEach { res ->
                val st = res.student
                FilterChip(
                  selected = st.id == activeResult?.student?.id,
                  onClick = { selectedChildId = st.id },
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

          if (activeResult != null) {
            val activeStudent = activeResult.student
            val attendanceRecords = activeResult.attendanceRecords
            val studentResults = activeResult.results
            var customAdmitPhotoBase64 by rememberSaveable(activeStudent.id) {
              mutableStateOf(activeStudent.photoBase64)
            }
            var customAdmitPhotoUrl by rememberSaveable(activeStudent.id) {
              mutableStateOf(activeStudent.photoUrl)
            }
            var showGuardianWebsitePhotoDialog by remember { mutableStateOf(false) }
            val resolvedPhotoBase64 = customAdmitPhotoBase64.ifBlank { activeStudent.photoBase64 }
            val resolvedPhotoBmp =
              remember(resolvedPhotoBase64) {
                MediaDocumentHelper.decodeBase64ToBitmap(resolvedPhotoBase64)
              }
            val guardianPhotoPicker =
              rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) {
                  val compact = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
                  if (compact != null) {
                    customAdmitPhotoBase64 = compact
                    customAdmitPhotoUrl = ""
                    onFeedback("প্রবেশপত্রের জন্য শিক্ষার্থীর ছবি যুক্ত হয়েছে।")
                  }
                }
              }

            Card(
              shape = RoundedCornerShape(16.dp),
              colors =
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(width = 50.dp, height = 56.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(MaterialTheme.colorScheme.surface),
                  contentAlignment = Alignment.Center,
                ) {
                  when {
                    resolvedPhotoBmp != null ->
                      Image(
                        bitmap = resolvedPhotoBmp.asImageBitmap(),
                        contentDescription = activeStudent.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    customAdmitPhotoUrl.isNotBlank() || activeStudent.photoUrl.isNotBlank() ->
                      AsyncImage(
                        model = customAdmitPhotoUrl.ifBlank { activeStudent.photoUrl },
                        contentDescription = activeStudent.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    else ->
                      Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                  }
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = activeStudent.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "${SchoolFormatters.formatClassLabel(activeStudent.schoolClass)} • রোল ${activeStudent.roll}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text =
                      buildString {
                        append("অভিভাবক: ")
                        append(activeStudent.guardian.ifBlank { activeStudent.father.ifBlank { "তথ্য নেই" } })
                        if (canViewPhone) {
                          append(" • মোবাইল: ")
                          append(activeStudent.phone.ifBlank { "তথ্য নেই" })
                        }
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                if (canViewPhone) {
                  CallGuardianIconButton(
                    phone = activeStudent.phone,
                    modifier = Modifier.testTag("call_lookup_student_${activeStudent.id}"),
                  )
                }
              }
            }

            if (isAdmin) {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Rounded.Badge,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                      text = "পরীক্ষার প্রবেশপত্র (Admit Card) ডাউনলোড",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    EXAM_TYPES.forEach { ex ->
                      FilterChip(
                        selected = admitExamType == ex,
                        onClick = { admitExamType = ex },
                        label = { Text(ex) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedButton(
                      onClick = {
                        guardianPhotoPicker.launch(
                          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                      },
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("ফোন থেকে ছবি", maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = { showGuardianWebsitePhotoDialog = true },
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("ওয়েবসাইট থেকে ছবি", maxLines = 1)
                    }
                  }

                  FilledTonalButton(
                    onClick = {
                      val classRoutines =
                        examRoutines.filter {
                          it.schoolClass == activeStudent.schoolClass && it.examType == admitExamType
                        }
                      PdfReportGenerator.exportAdmitCardPdf(
                        context = context,
                        studentName = activeStudent.name,
                        schoolClass = activeStudent.schoolClass,
                        roll = activeStudent.roll,
                        fatherOrGuardian = activeStudent.father.ifBlank { activeStudent.guardian },
                        examType = admitExamType,
                        examRoutinesForClass = classRoutines,
                        studentPhotoBase64 = resolvedPhotoBase64,
                        isAdmin = true,
                        customInstructions = admitInstructions,
                        onFeedback = onFeedback,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("guardian_download_admit_pdf_btn"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("প্রবেশপত্র ($admitExamType) PDF ডাউনলোড করুন")
                  }
                }
              }

              if (showGuardianWebsitePhotoDialog) {
                WebsitePhotoPickerDialog(
                  onPhotoPicked = { b64, url ->
                    customAdmitPhotoBase64 = b64
                    customAdmitPhotoUrl = url
                    showGuardianWebsitePhotoDialog = false
                  },
                  onDismiss = { showGuardianWebsitePhotoDialog = false },
                  onFeedback = onFeedback,
                )
              }
            }

            val classAttendanceRecords =
              remember(attendanceRecords, activeStudent.id, activeStudent.schoolClass) {
                attendanceRecords
                  .filter { it.schoolClass == activeStudent.schoolClass }
                  .sortedByDescending { it.date }
              }

            val selectedRecord =
              remember(classAttendanceRecords, checkDate) {
                classAttendanceRecords.firstOrNull { it.date == checkDate }
              }
            val statusForSelectedDate =
              AttendanceStatus.fromRaw(selectedRecord?.statuses?.get(activeStudent.id))

            val historyItems =
              remember(classAttendanceRecords, activeStudent.id) {
                classAttendanceRecords.mapNotNull { rec ->
                  val st = AttendanceStatus.fromRaw(rec.statuses[activeStudent.id])
                  if (st != null) rec.date to st else null
                }
              }

            val totalPresent = historyItems.count { it.second == AttendanceStatus.PRESENT }
            val totalAbsent = historyItems.count { it.second == AttendanceStatus.ABSENT }
            val totalLate = historyItems.count { it.second == AttendanceStatus.LATE }
            val totalDays = historyItems.size
            val ratePct = if (totalDays > 0) ((totalPresent + totalLate) * 100 / totalDays) else 0

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.AssignmentTurnedIn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "সন্তানের ক্লাস উপস্থিতি ও হাজিরা তালিকা",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }

                DateSelectorField(
                  label = "তারিখ অনুযায়ী উপস্থিতি যাচাই",
                  dateIso = checkDate,
                  onDateSelected = { pickedDate ->
                    checkDate = pickedDate
                    if (query.isNotBlank()) {
                      onSearch(query, classFilter.takeIf { it != "all" }, pickedDate)
                    }
                  },
                  testTag = "guardian_attendance_date",
                )

                val (statusTitle, statusBg, statusFg) =
                  when (statusForSelectedDate) {
                    AttendanceStatus.PRESENT ->
                      Triple(
                        "উপস্থিত (ক্লাসে আছেন)",
                        schoolColors.presentContainer,
                        schoolColors.onPresentContainer,
                      )
                    AttendanceStatus.ABSENT ->
                      Triple(
                        "অনুপস্থিত (ক্লাসে অনুপস্থিত)",
                        schoolColors.absentContainer,
                        schoolColors.onAbsentContainer,
                      )
                    AttendanceStatus.LATE ->
                      Triple(
                        "দেরি (বিলম্বে উপস্থিত)",
                        schoolColors.lateContainer,
                        schoolColors.onLateContainer,
                      )
                    null ->
                      Triple(
                        "এই তারিখের হাজিরা এখনো নেওয়া হয়নি",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                  }

                Surface(
                  color = statusBg,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "তারিখ: $checkDate",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                      )
                      Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                      )
                      if (selectedRecord != null && selectedRecord.markedByName.isNotBlank()) {
                        Text(
                          text = "হাজিরা গ্রহণকারী: ${selectedRecord.markedByName}",
                          style = MaterialTheme.typography.labelSmall,
                          color = statusFg.copy(alpha = 0.85f),
                        )
                      }
                    }
                    if (statusForSelectedDate != null) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusFg,
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  AttendanceMiniStat("মোট দিন", "$totalDays", Modifier.weight(1f))
                  AttendanceMiniStat("উপস্থিত", "$totalPresent", Modifier.weight(1f))
                  AttendanceMiniStat("অনুপস্থিত", "$totalAbsent", Modifier.weight(1f))
                  AttendanceMiniStat("হার", "$ratePct%", Modifier.weight(1f))
                }

                if (historyItems.isEmpty()) {
                  Text(
                    text = "সাম্প্রতিক ১৪ দিনের মধ্যে কোনো হাজিরা রেকর্ড পাওয়া যায়নি। নির্দিষ্ট তারিখের হাজিরা দেখতে উপরের তারিখ পরিবর্তন করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  Text(
                    text = "হাজিরা লিস্ট (সাম্প্রতিক তারিখসমূহ)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    historyItems.take(20).forEach { (date, status) ->
                      val (bg, fg) =
                        when (status) {
                          AttendanceStatus.PRESENT ->
                            schoolColors.presentContainer to schoolColors.onPresentContainer
                          AttendanceStatus.ABSENT ->
                            schoolColors.absentContainer to schoolColors.onAbsentContainer
                          AttendanceStatus.LATE ->
                            schoolColors.lateContainer to schoolColors.onLateContainer
                        }
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { checkDate = date },
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = date,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                          )
                          StatusBadge(
                            text = status.labelBn,
                            containerColor = bg,
                            contentColor = fg,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Grading,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "পরীক্ষার ফলাফল",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            BangladeshGradingScaleCard(initiallyExpanded = false)

            if (studentResults.isEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "এই শিক্ষার্থীর কোনো পরীক্ষার ফলাফল এখনো প্রকাশ করা হয়নি।",
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(14.dp),
                )
              }
            } else {
              EXAM_TYPES.forEach { exam ->
                val res = studentResults.firstOrNull { it.examType == exam }
                if (res != null) {
                  ResultSummaryCard(
                    student = activeStudent,
                    result = res,
                    onDownloadPdf = {
                      PdfReportGenerator.exportStudentMarksheetPdf(
                        context = context,
                        student = activeStudent,
                        result = res,
                        onFeedback = onFeedback,
                      )
                    },
                  )
                }
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(16.dp))
  }
}

@Composable
private fun AttendanceMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    shape = RoundedCornerShape(10.dp),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}
