package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Grading
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BANGLADESH_GRADE_SCALE
import com.example.data.EXAM_TYPES
import com.example.data.ExamInstructionsConfig
import com.example.data.ExamResult
import com.example.data.ExamRoutineEntry
import com.example.data.MeritRollCandidate
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.data.StaffMember
import com.example.data.Student
import com.example.data.SubjectMark
import com.example.data.SubjectMarksSheet
import com.example.data.SubjectStudentMarkEntry
import com.example.data.TeacherAuthorizedSubject
import com.example.data.TeacherSubjectAssignment
import com.example.data.UserRole
import com.example.reports.PdfReportGenerator
import com.example.ui.GuardianSearchState
import com.example.ui.UiState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
  userRole: UserRole,
  studentsState: UiState<List<Student>>,
  resultsState: UiState<List<ExamResult>>,
  examRoutines: List<ExamRoutineEntry> = emptyList(),
  examInstructionsConfig: ExamInstructionsConfig = ExamInstructionsConfig(),
  authorizedSubjects: List<TeacherAuthorizedSubject> = emptyList(),
  subjectMarksSheets: List<SubjectMarksSheet> = emptyList(),
  teacherAssignments: List<TeacherSubjectAssignment> = emptyList(),
  staffMembers: List<StaffMember> = emptyList(),
  guardianSearchState: GuardianSearchState,
  onSearchGuardianChild: (query: String, classFilter: String?, checkDate: String) -> Unit,
  onResetGuardianSearch: () -> Unit,
  savedGuardianQuery: String = "",
  savedGuardianClass: String = "all",
  onClearSavedGuardianChild: () -> Unit = {},
  requestedTab: Int = 0,
  requestNonce: Int = 0,
  isBusy: Boolean,
  onSaveSubjectMarksSheet: (
    schoolClass: String,
    examType: String,
    subjectKey: String,
    entries: List<SubjectStudentMarkEntry>,
    lockSheet: Boolean,
  ) -> Unit = { _, _, _, _, _ -> },
  onToggleSubjectSheetLock: (String, Boolean) -> Unit = { _, _ -> },
  onDeleteSubjectMarksSheet: (String) -> Unit = {},
  onMergeSubjectMarksSheet: (SubjectMarksSheet, Boolean) -> Unit = { _, _ -> },
  onSaveTeacherAssignment: (String, String, String, String) -> Unit = { _, _, _, _ -> },
  onDeleteTeacherAssignment: (String) -> Unit = {},
  onExportSubjectMarksCsv: (String, String, String, String, List<SubjectStudentMarkEntry>) -> Unit = { _, _, _, _, _ -> },
  onExportSubjectMarksBackupJson: (List<SubjectMarksSheet>) -> Unit = {},
  onImportSubjectMarksBackupJson: (Uri) -> Unit = {},
  onToggleResultPublish: (Student, ExamResult, Boolean) -> Unit = { _, _, _ -> },
  onBulkPublishExam: (String, String?) -> Unit = { _, _ -> },
  onSaveMeritMarksBatch: (
    examType: String,
    entries: List<Pair<Student, Map<String, SubjectMark>>>,
    published: Boolean,
    onComplete: () -> Unit,
  ) -> Unit = { _, _, _, _ -> },
  onApplyMeritRollPromotion: (
    sourceClass: String,
    targetClass: String,
    examType: String,
    rankedCandidates: List<MeritRollCandidate>,
    subjectMarksByStudentId: Map<String, Map<String, SubjectMark>>,
    onComplete: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onFeedback: (String) -> Unit = {},
) {
  val students = (studentsState as? UiState.Success)?.data ?: emptyList()
  val admitInstructions = remember(examInstructionsConfig) {
    examInstructionsConfig.resolvedAdmitInstructions()
  }

  if (!userRole.isStaff) {
    Column(modifier = Modifier.fillMaxSize()) {
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Text(
            text = "সন্তানের হাজিরা ও পরীক্ষার ফলাফল",
            style = MaterialTheme.typography.titleLarge,
          )
        }
      }
      GuardianLookupView(
        guardianSearchState = guardianSearchState,
        onSearch = onSearchGuardianChild,
        onResetSearch = onResetGuardianSearch,
        isStaff = false,
        isAdmin = false,
        canViewPhone = false,
        savedQuery = savedGuardianQuery,
        savedClassFilter = savedGuardianClass,
        examRoutines = examRoutines,
        admitInstructions = admitInstructions,
        onClearSavedChild = onClearSavedGuardianChild,
        onFeedback = onFeedback,
      )
    }
    return
  }

  val isAdmin = userRole == UserRole.ADMIN
  val sanitizeResultsTab: (Int) -> Int = { raw ->
    val clamped = raw.coerceIn(0, 3)
    if (!isAdmin && clamped == 3) 0 else clamped
  }
  var selectedMode by rememberSaveable {
    mutableIntStateOf(sanitizeResultsTab(requestedTab))
  }

  LaunchedEffect(requestNonce, isAdmin) {
    if (requestNonce > 0) {
      selectedMode = sanitizeResultsTab(requestedTab)
    } else if (!isAdmin && selectedMode == 3) {
      selectedMode = 0
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (isAdmin) "নম্বর এন্ট্রি, ফলাফল, মেধা রোল ও অভিভাবক" else "নম্বর এন্ট্রি, ফলাফল ও অভিভাবক",
          style = MaterialTheme.typography.titleLarge,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val modeTabs =
            buildList {
              add(Triple(0, "নম্বর এন্ট্রি", "results_tab_marks_entry"))
              if (isAdmin) {
                add(Triple(3, "মেধা ও রোল", "results_tab_merit_roll"))
              }
              add(Triple(1, "ফলাফল", "results_tab_list"))
              add(Triple(2, "অভিভাবক", "results_tab_lookup"))
            }
          modeTabs.forEach { (idx, title, tag) ->
            FilterChip(
              selected = selectedMode == idx,
              onClick = { selectedMode = idx },
              label = { Text(title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier.testTag(tag),
            )
          }
        }
      }
    }

    when (selectedMode) {
      0 ->
        SubjectMarksEntryView(
          userRole = userRole,
          isBusy = isBusy,
          students = students,
          authorizedSubjects = authorizedSubjects,
          sheets = subjectMarksSheets,
          assignments = teacherAssignments,
          staffMembers = staffMembers,
          onSaveSheet = onSaveSubjectMarksSheet,
          onToggleLock = onToggleSubjectSheetLock,
          onDeleteSheet = onDeleteSubjectMarksSheet,
          onMergeSheetToResults = onMergeSubjectMarksSheet,
          onSaveAssignment = onSaveTeacherAssignment,
          onDeleteAssignment = onDeleteTeacherAssignment,
          onExportCsv = onExportSubjectMarksCsv,
          onExportBackupJson = onExportSubjectMarksBackupJson,
          onImportBackupJson = onImportSubjectMarksBackupJson,
          onFeedback = onFeedback,
        )
      1 ->
        ResultsListView(
          studentsState = studentsState,
          resultsState = resultsState,
          examRoutines = examRoutines,
          admitInstructions = admitInstructions,
          canEdit = isAdmin,
          isBusy = isBusy,
          onToggleResultPublish = onToggleResultPublish,
          onBulkPublishExam = onBulkPublishExam,
          onFeedback = onFeedback,
        )
      3 if isAdmin -> {
        val resultsList = (resultsState as? UiState.Success)?.data ?: emptyList()
        MeritRollPromotionView(
          students = students,
          results = resultsList,
          subjectMarksSheets = subjectMarksSheets,
          isAdmin = isAdmin,
          isBusy = isBusy,
          onSaveMarksBatch = onSaveMeritMarksBatch,
          onApplyMeritPromotion = onApplyMeritRollPromotion,
          onFeedback = onFeedback,
        )
      }
      else ->
        GuardianLookupView(
          guardianSearchState = guardianSearchState,
          onSearch = onSearchGuardianChild,
          onResetSearch = onResetGuardianSearch,
          isStaff = true,
          isAdmin = isAdmin,
          canViewPhone = isAdmin,
          savedQuery = savedGuardianQuery,
          savedClassFilter = savedGuardianClass,
          examRoutines = examRoutines,
          admitInstructions = admitInstructions,
          onClearSavedChild = onClearSavedGuardianChild,
          onFeedback = onFeedback,
        )
    }
  }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResultsListView(
  studentsState: UiState<List<Student>>,
  resultsState: UiState<List<ExamResult>>,
  examRoutines: List<ExamRoutineEntry> = emptyList(),
  admitInstructions: List<String> = SchoolDefaultSeeds.ANNUAL_2026_EXAM_INSTRUCTIONS_BN,
  canEdit: Boolean,
  isBusy: Boolean = false,
  onToggleResultPublish: (Student, ExamResult, Boolean) -> Unit = { _, _, _ -> },
  onBulkPublishExam: (String, String?) -> Unit = { _, _ -> },
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current
  var viewClass by rememberSaveable { mutableStateOf("all") }
  var viewExam by rememberSaveable { mutableStateOf(EXAM_TYPES.first()) }
  var examExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ClassFilterRow(
      selectedClass = viewClass,
      onSelectClass = { viewClass = it },
      includeAll = true,
    )

    ExposedDropdownMenuBox(
      expanded = examExpanded,
      onExpandedChange = { examExpanded = it },
    ) {
      OutlinedTextField(
        value = viewExam,
        onValueChange = {},
        readOnly = true,
        label = { Text("পরীক্ষা") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = examExpanded) },
        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
      )
      ExposedDropdownMenu(
        expanded = examExpanded,
        onDismissRequest = { examExpanded = false },
      ) {
        EXAM_TYPES.forEach { exam ->
          DropdownMenuItem(
            text = { Text(exam) },
            onClick = {
              viewExam = exam
              examExpanded = false
            },
          )
        }
      }
    }

    BangladeshGradingScaleCard(initiallyExpanded = false)

    UiStateSection(state = studentsState, modifier = Modifier.weight(1f)) { students ->
      val results = (resultsState as? UiState.Success)?.data ?: emptyList()
      val resultByStudentId =
        remember(results, viewExam) {
          results.filter { it.examType == viewExam }.associateBy { it.studentId }
        }
      val rows =
        remember(students, viewClass, resultByStudentId, canEdit) {
          students
            .filter { viewClass == "all" || it.schoolClass == viewClass }
            .sortedWith(
              compareBy(
                { SCHOOL_CLASSES.indexOf(it.schoolClass) },
                { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
              )
            )
            .mapNotNull { st ->
              val res = resultByStudentId[st.id] ?: return@mapNotNull null
              if (!canEdit && !res.published) null else st to res
            }
        }
      val draftCount = remember(rows) { rows.count { !it.second.published } }

      if (rows.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Rounded.Grading,
          title = "এই পরীক্ষার ফলাফল প্রকাশ করা হয়নি",
          subtitle =
            if (canEdit) "নম্বর এন্ট্রি ট্যাব থেকে শিক্ষার্থীর ফলাফল প্রকাশ করুন।"
            else "প্রধান শিক্ষক ফলাফল প্রকাশ করলে এখানে দেখা যাবে।",
        )
      } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (canEdit && draftCount > 0) {
            Button(
              onClick = { onBulkPublishExam(viewExam, viewClass.takeIf { it != "all" }) },
              enabled = !isBusy,
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("bulk_publish_exam_btn"),
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = schoolColors.present,
                  contentColor = Color.White,
                ),
            ) {
              Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("অপ্রকাশিত ফলাফল একসাথে প্রকাশ করুন ($draftCount টি)")
            }
          }

          FilledTonalButton(
            onClick = {
              PdfReportGenerator.exportClassResultsPdf(
                context = context,
                schoolClass = viewClass,
                examType = viewExam,
                rows = rows,
                onFeedback = onFeedback,
              )
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("export_class_results_pdf_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = stringResource(R.string.cd_download_pdf),
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("শ্রেণির ফলাফল ট্যাবুলেশন PDF ডাউনলোড (${rows.size} জন)")
          }

          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(rows, key = { it.second.id }) { (student, res) ->
              ResultSummaryCard(
                student = student,
                result = res,
                canPublishToggle = canEdit,
                isBusy = isBusy,
                onTogglePublish = { targetRes, pub ->
                  onToggleResultPublish(student, targetRes, pub)
                },
                onDownloadPdf = {
                  PdfReportGenerator.exportStudentMarksheetPdf(
                    context = context,
                    student = student,
                    result = res,
                    onFeedback = onFeedback,
                  )
                },
                onDownloadAdmitPdf =
                  if (canEdit) {
                    {
                      val classRoutines =
                        examRoutines.filter {
                          it.schoolClass == student.schoolClass && it.examType == res.examType
                        }
                      PdfReportGenerator.exportAdmitCardPdf(
                        context = context,
                        studentName = student.name,
                        schoolClass = student.schoolClass,
                        roll = student.roll,
                        fatherOrGuardian = student.father.ifBlank { student.guardian },
                        examType = res.examType,
                        examRoutinesForClass = classRoutines,
                        studentPhotoBase64 = student.photoBase64,
                        isAdmin = true,
                        customInstructions = admitInstructions,
                        onFeedback = onFeedback,
                      )
                    }
                  } else {
                    null
                  },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ResultSummaryCard(
  student: Student,
  result: ExamResult,
  canPublishToggle: Boolean = false,
  isBusy: Boolean = false,
  onTogglePublish: ((ExamResult, Boolean) -> Unit)? = null,
  onDownloadPdf: (() -> Unit)? = null,
  onDownloadAdmitPdf: (() -> Unit)? = null,
) {
  val schoolColors = LocalSchoolColors.current
  val marksMap = remember(result) { result.resolvedSubjectMarks() }
  val count = remember(result) { result.resolvedSubjectCount() }
  val bdSummary = remember(marksMap) { SchoolFormatters.evaluateBangladeshResult(marksMap) }
  val total = bdSummary.totalMarks.takeIf { marksMap.isNotEmpty() } ?: result.resolvedTotal()
  val evalBySubject = remember(bdSummary) { bdSummary.subjectEvaluations.associateBy { it.subjectName } }

  val (bg, fg) =
    if (!bdSummary.isPassed) schoolColors.absentContainer to schoolColors.onAbsentContainer
    else schoolColors.presentContainer to schoolColors.onPresentContainer

  val subjectLine =
    remember(marksMap, evalBySubject) {
      SCHOOL_SUBJECTS.mapNotNull { def ->
        val m = marksMap[def.key] ?: return@mapNotNull null
        val ev = evalBySubject[def.key]
        val gradeSuffix =
          if (ev != null) " [${ev.letterGrade} / ${ev.gradePoint}]"
          else ""
        if (m.practical > 0L) {
          "${def.shortBn}: ${m.resolvedMarkTotal()}$gradeSuffix (লি ${m.cq} + MCQ ${m.mcq} + ব্য ${m.practical})"
        } else {
          "${def.shortBn}: ${m.resolvedMarkTotal()}$gradeSuffix (প্রশ্ন ${m.cq} + MCQ ${m.mcq})"
        }
      }.joinToString(" • ")
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(student.name, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "শ্রেণি ${student.schoolClass} • রোল ${student.roll} • ${result.examType}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          StatusBadge(
            text = "GPA: ${bdSummary.formattedGpa} • গ্রেড: ${bdSummary.overallGrade}",
            containerColor = bg,
            contentColor = fg,
          )
          StatusBadge(
            text = if (result.published) "প্রকাশিত" else "অপ্রকাশিত (খসড়া)",
            containerColor =
              if (result.published) MaterialTheme.colorScheme.primaryContainer
              else schoolColors.lateContainer,
            contentColor =
              if (result.published) MaterialTheme.colorScheme.onPrimaryContainer
              else schoolColors.onLateContainer,
          )
        }
      }

      if (subjectLine.isNotBlank()) {
        Text(
          text = subjectLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = "মোট নম্বর: $total / ${count * 100} ($count টি বিষয়)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
      )

      if (onDownloadPdf != null || onDownloadAdmitPdf != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (onDownloadAdmitPdf != null) {
            OutlinedButton(
              onClick = onDownloadAdmitPdf,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("download_admit_pdf_${student.id}_${result.examType}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = stringResource(R.string.cd_download_pdf),
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("প্রবেশপত্র", maxLines = 1)
            }
          }
          if (onDownloadPdf != null) {
            FilledTonalButton(
              onClick = onDownloadPdf,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("download_result_pdf_${student.id}_${result.examType}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = stringResource(R.string.cd_download_pdf),
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("ফলাফল PDF", maxLines = 1)
            }
          }
        }
      }

      if (canPublishToggle && onTogglePublish != null) {
        OutlinedButton(
          onClick = { onTogglePublish(result, !result.published) },
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("toggle_publish_${result.id}"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(
            imageVector = if (result.published) Icons.Rounded.VisibilityOff else Icons.Rounded.Publish,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            if (result.published) "ফলাফল স্থগিত / অপ্রকাশিত করুন"
            else "অভিভাবকদের জন্য ফলাফল প্রকাশ করুন",
          )
        }
      }
    }
  }
}

@Composable
fun BangladeshGradingScaleCard(
  initiallyExpanded: Boolean = false,
  modifier: Modifier = Modifier,
) {
  var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().testTag("bd_grading_scale_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "বাংলাদেশ প্রচলিত গ্রেডিং পদ্ধতি (GPA ৫.০০ স্কেল)",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
        )
      }
      if (expanded) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("নম্বর পরিসর", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
          Text("লেটার গ্রেড", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
          Text("গ্রেড পয়েন্ট (GP)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        HorizontalDivider()
        BANGLADESH_GRADE_SCALE.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(row.markRange, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(row.letterGrade, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(String.format(java.util.Locale.US, "%.2f", row.gradePoint), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
          }
        }
        Text(
          text = "বি.দ্র.: যেকোনো ১টি বিষয়ে ৩৩-এর কম পেলে সেই বিষয়ে F (০.০০) ও সামগ্রিক GPA ০.০০ নির্ধারিত হবে।",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
