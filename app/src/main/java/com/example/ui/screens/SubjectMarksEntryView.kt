package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EXAM_TYPES
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SchoolFormatters
import com.example.data.StaffMember
import com.example.data.Student
import com.example.data.SubjectMarksSheet
import com.example.data.SubjectStudentMarkEntry
import com.example.data.TeacherAuthorizedSubject
import com.example.data.TeacherSubjectAssignment
import com.example.data.UserRole
import com.example.reports.PdfReportGenerator
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectMarksEntryView(
  userRole: UserRole,
  isBusy: Boolean,
  students: List<Student>,
  authorizedSubjects: List<TeacherAuthorizedSubject>,
  sheets: List<SubjectMarksSheet>,
  assignments: List<TeacherSubjectAssignment>,
  staffMembers: List<StaffMember>,
  onSaveSheet: (
    schoolClass: String,
    examType: String,
    subjectKey: String,
    entries: List<SubjectStudentMarkEntry>,
    lockSheet: Boolean,
  ) -> Unit,
  onToggleLock: (sheetId: String, locked: Boolean) -> Unit,
  onDeleteSheet: (sheetId: String) -> Unit,
  onMergeSheetToResults: (sheet: SubjectMarksSheet, publishToPortal: Boolean) -> Unit,
  onSaveAssignment: (teacherEmail: String, teacherName: String, schoolClass: String, subjectKey: String) -> Unit,
  onDeleteAssignment: (assignmentId: String) -> Unit,
  onExportCsv: (
    schoolClass: String,
    examType: String,
    subjectKey: String,
    subjectName: String,
    entries: List<SubjectStudentMarkEntry>,
  ) -> Unit,
  onExportBackupJson: (List<SubjectMarksSheet>) -> Unit,
  onImportBackupJson: (Uri) -> Unit,
  onFeedback: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current
  val isAdmin = userRole == UserRole.ADMIN

  var selectedExam by rememberSaveable { mutableStateOf(EXAM_TYPES.first()) }
  var selectedClass by rememberSaveable {
    mutableStateOf(authorizedSubjects.firstOrNull()?.schoolClass ?: SCHOOL_CLASSES.first())
  }
  var selectedSubjectKey by rememberSaveable {
    mutableStateOf(authorizedSubjects.firstOrNull()?.subjectKey ?: SCHOOL_SUBJECTS.first().key)
  }
  var examExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }
  var showLockConfirmDialog by remember { mutableStateOf(false) }

  val classSubjects =
    remember(authorizedSubjects, selectedClass) {
      authorizedSubjects.filter { it.schoolClass == selectedClass }
    }

  LaunchedEffect(authorizedSubjects) {
    if (authorizedSubjects.isNotEmpty()) {
      val currentMatch =
        authorizedSubjects.any { it.schoolClass == selectedClass && it.subjectKey == selectedSubjectKey }
      if (!currentMatch) {
        selectedClass = authorizedSubjects.first().schoolClass
        selectedSubjectKey = authorizedSubjects.first().subjectKey
      }
    }
  }

  LaunchedEffect(selectedClass, classSubjects) {
    if (classSubjects.isNotEmpty() && classSubjects.none { it.subjectKey == selectedSubjectKey }) {
      selectedSubjectKey = classSubjects.first().subjectKey
    }
  }

  val activeAuth =
    remember(authorizedSubjects, selectedClass, selectedSubjectKey) {
      authorizedSubjects.firstOrNull {
        it.schoolClass == selectedClass && it.subjectKey == selectedSubjectKey
      }
    }
  val activeSubjectName = activeAuth?.subjectName ?: SchoolFormatters.subjectNameForKey(selectedSubjectKey)
  val maxTotal = remember(selectedClass, selectedSubjectKey) {
    SchoolFormatters.subjectMaxTotal(selectedClass, selectedSubjectKey)
  }
  val existingSheet =
    remember(sheets, selectedClass, selectedExam, selectedSubjectKey) {
      val expectedId = SchoolFormatters.subjectMarksSheetDocId(selectedClass, selectedExam, selectedSubjectKey)
      sheets.firstOrNull {
        it.id == expectedId ||
          (it.schoolClass == selectedClass && it.examType == selectedExam && it.subjectKey == selectedSubjectKey)
      }
    }
  val isLockedForCaller = (existingSheet?.locked == true) && !isAdmin

  val classStudents =
    remember(students, selectedClass) {
      students
        .filter { it.schoolClass == selectedClass }
        .sortedWith(compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll }))
    }

  val cqInputs = remember { mutableStateMapOf<String, String>() }
  val mcqInputs = remember { mutableStateMapOf<String, String>() }
  val pracInputs = remember { mutableStateMapOf<String, String>() }

  LaunchedEffect(selectedClass, selectedExam, selectedSubjectKey, existingSheet) {
    cqInputs.clear()
    mcqInputs.clear()
    pracInputs.clear()
    existingSheet?.entries?.forEach { (stId, entry) ->
      cqInputs[stId] = entry.cq.toString()
      mcqInputs[stId] = entry.mcq.toString()
      pracInputs[stId] = entry.practical.toString()
    }
  }

  val jsonImportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportBackupJson(uri)
    }

  val builtEntries =
    remember(classStudents, cqInputs.toMap(), mcqInputs.toMap(), pracInputs.toMap(), maxTotal) {
      classStudents.mapNotNull { st ->
        val cRaw = cqInputs[st.id]?.trim().orEmpty()
        val mRaw = mcqInputs[st.id]?.trim().orEmpty()
        val pRaw = pracInputs[st.id]?.trim().orEmpty()
        if (cRaw.isEmpty() && mRaw.isEmpty() && pRaw.isEmpty()) return@mapNotNull null
        val cq = cRaw.toLongOrNull() ?: 0L
        val mcq = mRaw.toLongOrNull() ?: 0L
        val prac = pRaw.toLongOrNull() ?: 0L
        val total = cq + mcq + prac
        val grade = SchoolFormatters.gradeAndPointForSubject(total, maxTotal).first
        SubjectStudentMarkEntry(
          studentId = st.id,
          roll = st.roll,
          name = st.name,
          cq = cq,
          mcq = mcq,
          practical = prac,
          total = total,
          grade = grade,
        )
      }
    }

  val hasOverLimit = builtEntries.any { it.total > maxTotal }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("subject_marks_entry_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "marks_header_controls") {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
            Text(
              text = "বিষয়ভিত্তিক নম্বর এন্ট্রি",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            StatusBadge(
              text = if (isAdmin) "প্রধান শিক্ষক (সকল বিষয়)" else "বরাদ্দ: ${authorizedSubjects.size}টি বিষয়",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }

          if (authorizedSubjects.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.Lock,
              title = "কোনো বিষয় বরাদ্দ পাওয়া যায়নি",
              subtitle = "আপনার Gmail-এ কোনো শ্রেণি ও বিষয় বরাদ্দ নেই। অনুগ্রহ করে প্রধান শিক্ষকের মাধ্যমে বিষয় বরাদ্দ করে নিন।",
            )
          } else {
            val availableClasses =
              remember(authorizedSubjects) {
                if (isAdmin) SCHOOL_CLASSES
                else authorizedSubjects.map { it.schoolClass }.distinct()
              }
            ClassFilterRow(
              selectedClass = selectedClass,
              onSelectClass = { selectedClass = it },
              classes = availableClasses,
            )

            ExposedDropdownMenuBox(
              expanded = examExpanded,
              onExpandedChange = { examExpanded = it },
            ) {
              OutlinedTextField(
                value = selectedExam,
                onValueChange = {},
                readOnly = true,
                label = { Text("পরীক্ষার নাম") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = examExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("marks_exam_selector"),
              )
              ExposedDropdownMenu(expanded = examExpanded, onDismissRequest = { examExpanded = false }) {
                EXAM_TYPES.forEach { exam ->
                  DropdownMenuItem(
                    text = { Text(exam) },
                    onClick = {
                      selectedExam = exam
                      examExpanded = false
                    },
                  )
                }
              }
            }

            ExposedDropdownMenuBox(
              expanded = subjectExpanded,
              onExpandedChange = { subjectExpanded = it },
            ) {
              OutlinedTextField(
                value = "$activeSubjectName (পূর্ণমান: $maxTotal)",
                onValueChange = {},
                readOnly = true,
                label = { Text("বরাদ্দকৃত বিষয় নির্বাচন") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("marks_subject_selector"),
              )
              ExposedDropdownMenu(expanded = subjectExpanded, onDismissRequest = { subjectExpanded = false }) {
                classSubjects.forEach { sub ->
                  val subMax = SchoolFormatters.subjectMaxTotal(sub.schoolClass, sub.subjectKey)
                  DropdownMenuItem(
                    text = { Text("${sub.subjectName} ($subMax) • ${sub.sourceLabel}") },
                    onClick = {
                      selectedSubjectKey = sub.subjectKey
                      subjectExpanded = false
                    },
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusBadge(
                text = if (existingSheet?.locked == true) "অবস্থা: লকড (চূড়ান্ত)" else "অবস্থা: খসড়া (সম্পাদনাযোগ্য)",
                containerColor = if (existingSheet?.locked == true) schoolColors.absentContainer else schoolColors.presentContainer,
                contentColor = if (existingSheet?.locked == true) schoolColors.onAbsentContainer else schoolColors.onPresentContainer,
              )
              Text(
                text = "শিক্ষার্থী: ${classStudents.size} জন • এন্ট্রি: ${builtEntries.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (authorizedSubjects.isNotEmpty()) {
      if (isLockedForCaller) {
        item(key = "locked_notice") {
          Surface(
            color = schoolColors.absentContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("marks_locked_banner"),
          ) {
            Text(
              text = "এই নম্বরপত্রটি লক করা হয়েছে। পরিবর্তনের জন্য প্রধান শিক্ষকের মাধ্যমে আনলক করুন।",
              style = MaterialTheme.typography.bodySmall,
              color = schoolColors.onAbsentContainer,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
      if (hasOverLimit) {
        item(key = "over_limit_error") {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "সতর্কতা: কোনো শিক্ষার্থীর মোট নম্বর পূর্ণমান $maxTotal-এর বেশি হতে পারবে না।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      if (classStudents.isEmpty()) {
        item(key = "empty_students") {
          EmptyStateCard(
            icon = Icons.Rounded.Grading,
            title = "${SchoolFormatters.formatClassLabel(selectedClass)}-এ শিক্ষার্থী নেই",
            subtitle = "প্রথমে শিক্ষার্থী তালিকায় ${SchoolFormatters.formatClassLabel(selectedClass)}-এর শিক্ষার্থী যুক্ত করুন।",
          )
        }
      } else {
        items(classStudents, key = { it.id }) { st ->
          MarksStudentCard(
            student = st,
            cqStr = cqInputs[st.id] ?: "",
            mcqStr = mcqInputs[st.id] ?: "",
            pracStr = pracInputs[st.id] ?: "",
            maxTotal = maxTotal,
            enabled = !isLockedForCaller,
            onCqChange = { cqInputs[st.id] = it },
            onMcqChange = { mcqInputs[st.id] = it },
            onPracChange = { pracInputs[st.id] = it },
          )
        }

        item(key = "marks_action_buttons") {
          MarksActionButtons(
            isBusy = isBusy,
            isLockedForCaller = isLockedForCaller,
            entryCount = builtEntries.size,
            hasOverLimit = hasOverLimit,
            hasExistingSheet = existingSheet != null,
            hasAnySheets = sheets.isNotEmpty(),
            onSaveDraft = { onSaveSheet(selectedClass, selectedExam, selectedSubjectKey, builtEntries, false) },
            onRequestLock = { showLockConfirmDialog = true },
            onExportPdf = {
              val exportEntries = builtEntries.ifEmpty { existingSheet?.entries?.values?.toList().orEmpty() }
              PdfReportGenerator.exportSubjectMarksPdf(
                context = context,
                schoolClass = selectedClass,
                examType = selectedExam,
                subjectKey = selectedSubjectKey,
                subjectName = activeSubjectName,
                teacherName = existingSheet?.teacherName ?: userRole.labelBn,
                locked = existingSheet?.locked ?: false,
                maxTotal = maxTotal,
                entries = exportEntries,
                onFeedback = onFeedback,
              )
            },
            onExportCsv = {
              val exportEntries = builtEntries.ifEmpty { existingSheet?.entries?.values?.toList().orEmpty() }
              onExportCsv(selectedClass, selectedExam, selectedSubjectKey, activeSubjectName, exportEntries)
            },
            onExportBackupJson = { onExportBackupJson(sheets) },
            onImportBackupJson = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
          )
        }
      }
    }

    if (isAdmin) {
      item(key = "admin_marks_management") {
        AdminMarksManagementSection(
          isBusy = isBusy,
          staffMembers = staffMembers,
          assignments = assignments,
          sheets = sheets,
          onSaveAssignment = onSaveAssignment,
          onDeleteAssignment = onDeleteAssignment,
          onToggleLock = onToggleLock,
          onMergeSheetToResults = onMergeSheetToResults,
          onDeleteSheet = onDeleteSheet,
        )
      }
    }

    item(key = "marks_bottom_space") { Spacer(Modifier.height(16.dp)) }
  }

  if (showLockConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showLockConfirmDialog = false },
      title = { Text("নম্বরপত্র লক নিশ্চিত করুন") },
      text = { Text("লক করলে এই নম্বরপত্রটি সাধারণ শিক্ষকের জন্য অপরিবর্তনীয় হবে। প্রয়োজনে শুধুমাত্র প্রধান শিক্ষক আনলক করতে পারবেন।") },
      confirmButton = {
        Button(
          onClick = {
            showLockConfirmDialog = false
            onSaveSheet(selectedClass, selectedExam, selectedSubjectKey, builtEntries, true)
          },
          modifier = Modifier.testTag("confirm_lock_marks_btn"),
        ) {
          Text("হ্যাঁ, সংরক্ষণ ও লক করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showLockConfirmDialog = false }) { Text("বাতিল") }
      },
    )
  }
}
