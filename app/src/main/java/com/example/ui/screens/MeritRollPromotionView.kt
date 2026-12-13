package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EXAM_TYPES
import com.example.data.ExamResult
import com.example.data.MeritRollCandidate
import com.example.data.MeritRollRanker
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SSC_CANDIDATE_2027_CLASS
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.data.SubjectMark
import com.example.data.SubjectMarksSheet
import com.example.reports.PdfReportGenerator
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeritRollPromotionView(
  students: List<Student>,
  results: List<ExamResult>,
  subjectMarksSheets: List<SubjectMarksSheet>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onSaveMarksBatch: (
    examType: String,
    entries: List<Pair<Student, Map<String, SubjectMark>>>,
    published: Boolean,
    onComplete: () -> Unit,
  ) -> Unit,
  onApplyMeritPromotion: (
    sourceClass: String,
    targetClass: String,
    examType: String,
    rankedCandidates: List<MeritRollCandidate>,
    subjectMarksByStudentId: Map<String, Map<String, SubjectMark>>,
    onComplete: () -> Unit,
  ) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  var sourceClass by rememberSaveable { mutableStateOf("৬") }
  var selectedExam by rememberSaveable {
    mutableStateOf(EXAM_TYPES.getOrElse(1) { EXAM_TYPES.first() })
  }
  var targetClass by rememberSaveable { mutableStateOf("৭") }
  var examExpanded by remember { mutableStateOf(false) }
  var targetExpanded by remember { mutableStateOf(false) }
  var showConfirmPromotionDialog by rememberSaveable { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<Student?>(null) }

  LaunchedEffect(sourceClass) {
    targetClass =
      when (sourceClass) {
        "৬" -> "৭"
        "৭" -> "৮"
        "৮" -> "৯"
        "৯" -> "১০"
        "১০" -> SSC_CANDIDATE_2027_CLASS
        else -> sourceClass
      }
  }

  val classStudents =
    remember(students, sourceClass) {
      students
        .filter { it.schoolClass == sourceClass }
        .sortedWith(
          compareBy(
            { SchoolFormatters.normalizeDigits(it.roll).toIntOrNull() ?: Int.MAX_VALUE },
            { it.roll },
            { it.name },
          )
        )
    }

  val baseSubjectMarksByStudent =
    remember(sourceClass, selectedExam, classStudents, results, subjectMarksSheets) {
      val resultByStudent =
        results.filter { it.examType == selectedExam }.associateBy { it.studentId }
      val sheetsForClassExam =
        subjectMarksSheets.filter { it.schoolClass == sourceClass && it.examType == selectedExam }
      classStudents.associate { st ->
        val merged = linkedMapOf<String, SubjectMark>()
        resultByStudent[st.id]?.resolvedSubjectMarks()?.let { merged.putAll(it) }
        sheetsForClassExam.forEach { sheet ->
          val entry = sheet.entries[st.id]
          if (entry != null) {
            merged[sheet.subjectKey] =
              SubjectMark(
                cq = entry.cq,
                mcq = entry.mcq,
                practical = entry.practical,
                total = entry.total,
              )
          }
        }
        st.id to merged.toMap()
      }
    }

  val editedSubjectMarks = remember(sourceClass, selectedExam) {
    mutableStateMapOf<String, Map<String, SubjectMark>>()
  }
  val directSummaryOverrides = remember(sourceClass, selectedExam) {
    mutableStateMapOf<String, Pair<Double, Long>>()
  }

  val resolvedMarksByStudent =
    remember(classStudents, baseSubjectMarksByStudent, editedSubjectMarks.toMap()) {
      classStudents.associate { st ->
        val marks = editedSubjectMarks[st.id] ?: baseSubjectMarksByStudent[st.id].orEmpty()
        st.id to marks
      }
    }

  val rankedCandidates =
    remember(classStudents, resolvedMarksByStudent, directSummaryOverrides.toMap()) {
      val raw =
        classStudents.map { st ->
          val override = directSummaryOverrides[st.id]
          if (override != null) {
            val gpa = override.first.coerceIn(0.0, 5.0)
            val total = override.second.coerceAtLeast(0L)
            val passed = gpa > 0.0
            MeritRollCandidate(
              student = st,
              gpa = gpa,
              totalMarks = total,
              letterGrade = SchoolFormatters.gradeForGpa(gpa, passed),
              subjectCount = resolvedMarksByStudent[st.id]?.size ?: 0,
              isPassed = passed,
            )
          } else {
            val marks = resolvedMarksByStudent[st.id].orEmpty()
            val summary = SchoolFormatters.evaluateBangladeshResult(marks)
            MeritRollCandidate(
              student = st,
              gpa = summary.gpa,
              totalMarks = summary.totalMarks,
              letterGrade = if (marks.isEmpty()) "—" else summary.overallGrade,
              subjectCount = summary.subjectCount,
              isPassed = summary.isPassed && marks.isNotEmpty(),
            )
          }
        }
      MeritRollRanker.rankCandidates(raw)
    }

  val passedCount = remember(rankedCandidates) { rankedCandidates.count { it.isPassed && it.gpa > 0.0 } }
  val editedEntriesToSave =
    remember(classStudents, editedSubjectMarks.toMap()) {
      classStudents.mapNotNull { st ->
        val marks = editedSubjectMarks[st.id]
        if (!marks.isNullOrEmpty()) st to marks else null
      }
    }

  Column(
    modifier = Modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "GPA ও মোট নম্বরের ভিত্তিতে পরবর্তী শ্রেণির রোল নির্ধারণ",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
          text = "প্রতিটি বিষয়ে প্রাপ্ত GPA ও মোট নম্বর এন্ট্রি বা সম্পাদনা করলে উচ্চতর GPA (এবং সমান GPA-তে বেশি মোট নম্বর) অনুযায়ী নতুন রোল ১, ২, ৩... সাজানো হবে।",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }

    ClassFilterRow(
      selectedClass = sourceClass,
      onSelectClass = { sourceClass = it },
      includeAll = false,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ExposedDropdownMenuBox(
        expanded = examExpanded,
        onExpandedChange = { examExpanded = it },
        modifier = Modifier.weight(1f),
      ) {
        OutlinedTextField(
          value = selectedExam,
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
                selectedExam = exam
                examExpanded = false
              },
            )
          }
        }
      }

      ExposedDropdownMenuBox(
        expanded = targetExpanded,
        onExpandedChange = { targetExpanded = it },
        modifier = Modifier.weight(1f),
      ) {
        OutlinedTextField(
          value =
            if (targetClass == sourceClass) "শুধু রোল (${SchoolFormatters.formatClassShortLabel(sourceClass)})"
            else SchoolFormatters.formatClassLabel(targetClass),
          onValueChange = {},
          readOnly = true,
          label = { Text("পরবর্তী শ্রেণি") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetExpanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = targetExpanded,
          onDismissRequest = { targetExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("একই শ্রেণিতে শুধু রোল হালনাগাদ") },
            onClick = {
              targetClass = sourceClass
              targetExpanded = false
            },
          )
          SCHOOL_CLASSES.filter { it != sourceClass }.forEach { cls ->
            DropdownMenuItem(
              text = { Text(SchoolFormatters.formatClassLabel(cls)) },
              onClick = {
                targetClass = cls
                targetExpanded = false
              },
            )
          }
        }
      }
    }

    if (rankedCandidates.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Rounded.EmojiEvents,
        title = "${SchoolFormatters.formatClassLabel(sourceClass)}-তে কোনো শিক্ষার্থী নেই",
        subtitle = "শিক্ষার্থী তালিকায় এই শ্রেণির শিক্ষার্থী যুক্ত থাকলে এখানে GPA ও মেধাক্রম দেখা যাবে।",
      )
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            PdfReportGenerator.exportMeritRollListPdf(
              context = context,
              sourceClass = sourceClass,
              targetClass = targetClass,
              examType = selectedExam,
              rankedCandidates = rankedCandidates,
              onFeedback = onFeedback,
            )
          },
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("export_merit_roll_pdf_btn"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("মেধা তালিকা PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (isAdmin && editedEntriesToSave.isNotEmpty()) {
          OutlinedButton(
            onClick = {
              onSaveMarksBatch(selectedExam, editedEntriesToSave, true) {
                editedSubjectMarks.clear()
              }
            },
            enabled = !isBusy,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("save_merit_marks_batch_btn"),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("নম্বর সংরক্ষণ (${editedEntriesToSave.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      if (isAdmin) {
        Button(
          onClick = { showConfirmPromotionDialog = true },
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("apply_merit_roll_promotion_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              if (targetClass == sourceClass) "নতুন মেধাক্রম রোল প্রয়োগ (${rankedCandidates.size} জন)"
              else "${SchoolFormatters.formatClassShortLabel(sourceClass)} → ${SchoolFormatters.formatClassShortLabel(targetClass)} রোলসহ উন্নীত করুন",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        Text(
          text = "নোট: রোল ও শ্রেণি পরিবর্তন চূড়ান্তভাবে সংরক্ষণের অধিকার শুধু প্রধান শিক্ষকের (এডমিন)।",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = "মোট: ${rankedCandidates.size} জন • উত্তীর্ণ: $passedCount জন • সর্বাধিক GPA ও মোট নম্বর আগে",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(rankedCandidates, key = { it.student.id }) { cand ->
          val hasOverride = directSummaryOverrides.containsKey(cand.student.id)
          val hasLocalEdit = editedSubjectMarks.containsKey(cand.student.id)
          val (badgeBg, badgeFg) =
            if (cand.isPassed && cand.gpa > 0.0) schoolColors.presentContainer to schoolColors.onPresentContainer
            else schoolColors.absentContainer to schoolColors.onAbsentContainer

          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("merit_candidate_${cand.student.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "নতুন রোল",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = cand.newRoll,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = cand.student.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "পূর্বের রোল: ${cand.student.roll} • মেধাক্রম: #${cand.meritPosition}" +
                    if (hasOverride) " • সরাসরি GPA" else " • ${cand.subjectCount}টি বিষয়",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  StatusBadge(
                    text = "GPA: ${String.format(Locale.US, "%.2f", cand.gpa)} (${cand.letterGrade})",
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                  )
                  StatusBadge(
                    text = "মোট: ${cand.totalMarks}",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  if (hasLocalEdit) {
                    StatusBadge(
                      text = "সংশোধিত",
                      containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                      contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                  }
                }
              }

              FilledTonalButton(
                onClick = { editingStudent = cand.student },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_merit_marks_${cand.student.id}"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("নম্বর", maxLines = 1)
              }
            }
          }
        }
      }
    }
  }

  editingStudent?.let { student ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { editingStudent = null },
      sheetState = sheetState,
    ) {
      MeritStudentMarksModal(
        student = student,
        examType = selectedExam,
        initialSubjectMarks = resolvedMarksByStudent[student.id].orEmpty(),
        initialOverride = directSummaryOverrides[student.id],
        onSaveSubjectMarks = { updatedMarks ->
          directSummaryOverrides.remove(student.id)
          if (updatedMarks.isEmpty()) {
            editedSubjectMarks.remove(student.id)
          } else {
            editedSubjectMarks[student.id] = updatedMarks
          }
          editingStudent = null
        },
        onSaveDirectOverride = { gpa, total ->
          directSummaryOverrides[student.id] = gpa to total
          editingStudent = null
        },
        onClearDirectOverride = {
          directSummaryOverrides.remove(student.id)
        },
        onCancel = { editingStudent = null },
      )
    }
  }

  if (showConfirmPromotionDialog && isAdmin) {
    val changeClass = targetClass != sourceClass
    AlertDialog(
      onDismissRequest = { if (!isBusy) showConfirmPromotionDialog = false },
      title = { Text("মেধাক্রম অনুযায়ী রোল প্রয়োগ নিশ্চিত করবেন?") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text =
              if (changeClass) {
                "${SchoolFormatters.formatClassLabel(sourceClass)}-এর ${rankedCandidates.size} জন শিক্ষার্থীকে মেধাক্রম (GPA ও মোট নম্বর) অনুযায়ী নতুন রোল দিয়ে ${SchoolFormatters.formatClassLabel(targetClass)}-এ উন্নীত করা হবে।"
              } else {
                "${SchoolFormatters.formatClassLabel(sourceClass)}-এর ${rankedCandidates.size} জন শিক্ষার্থীর রোল মেধাক্রম অনুযায়ী হালনাগাদ করা হবে।"
              },
            style = MaterialTheme.typography.bodySmall,
          )
          HorizontalDivider()
          Text("শীর্ষ ৫ মেধাক্রম প্রিভিউ:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          rankedCandidates.take(5).forEach { c ->
            Text(
              text = "• নতুন রোল ${c.newRoll} (পূর্বের ${c.student.roll}): ${c.student.name} — GPA ${String.format(Locale.US, "%.2f", c.gpa)}, মোট ${c.totalMarks}",
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onApplyMeritPromotion(
              sourceClass,
              targetClass,
              selectedExam,
              rankedCandidates,
              editedSubjectMarks.toMap(),
            ) {
              editedSubjectMarks.clear()
              directSummaryOverrides.clear()
              showConfirmPromotionDialog = false
            }
          },
          enabled = !isBusy,
          modifier = Modifier.testTag("confirm_merit_roll_promotion_btn"),
        ) {
          Text("হ্যাঁ, প্রয়োগ করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmPromotionDialog = false }, enabled = !isBusy) {
          Text("বাতিল")
        }
      },
    )
  }
}

@Composable
private fun MeritStudentMarksModal(
  student: Student,
  examType: String,
  initialSubjectMarks: Map<String, SubjectMark>,
  initialOverride: Pair<Double, Long>?,
  onSaveSubjectMarks: (Map<String, SubjectMark>) -> Unit,
  onSaveDirectOverride: (gpa: Double, totalMarks: Long) -> Unit,
  onClearDirectOverride: () -> Unit,
  onCancel: () -> Unit,
) {
  var entryMode by rememberSaveable(student.id) {
    mutableIntStateOf(if (initialOverride != null) 1 else 0)
  }
  val subjectScoreText = remember(student.id) {
    mutableStateMapOf<String, String>().apply {
      SCHOOL_SUBJECTS.forEach { def ->
        val existing = initialSubjectMarks[def.key]
        if (existing != null) {
          put(def.key, existing.resolvedMarkTotal().toString())
        }
      }
    }
  }
  var directGpaText by rememberSaveable(student.id) {
    mutableStateOf(
      initialOverride?.first?.let { String.format(Locale.US, "%.2f", it) } ?: ""
    )
  }
  var directTotalText by rememberSaveable(student.id) {
    mutableStateOf(initialOverride?.second?.toString() ?: "")
  }

  val builtSubjectMap =
    remember(subjectScoreText.toMap(), initialSubjectMarks) {
      val map = linkedMapOf<String, SubjectMark>()
      SCHOOL_SUBJECTS.forEach { def ->
        val raw = SchoolFormatters.normalizeDigits(subjectScoreText[def.key].orEmpty().trim())
        if (raw.isNotEmpty()) {
          val score = raw.toLongOrNull()?.coerceIn(0L, 100L)
          if (score != null) {
            val prev = initialSubjectMarks[def.key]
            val keptBreakdown =
              if (prev != null && prev.resolvedMarkTotal() == score) prev
              else SubjectMark(cq = score, mcq = 0L, practical = 0L, total = score)
            map[def.key] = keptBreakdown
          }
        }
      }
      map.toMap()
    }
  val liveSummary = remember(builtSubjectMap) { SchoolFormatters.evaluateBangladeshResult(builtSubjectMap) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "${student.name} (পূর্বের রোল ${student.roll})",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "${SchoolFormatters.formatClassLabel(student.schoolClass)} • পরীক্ষা: $examType",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = entryMode == 0,
        onClick = { entryMode = 0 },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
      ) {
        Text("বিষয়ভিত্তিক নম্বর", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }
      SegmentedButton(
        selected = entryMode == 1,
        onClick = { entryMode = 1 },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
      ) {
        Text("সরাসরি GPA ও মোট", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }
    }

    if (entryMode == 0) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "হিসাবকৃত GPA: ${liveSummary.formattedGpa} (${liveSummary.overallGrade})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "মোট: ${liveSummary.totalMarks} (${liveSummary.subjectCount}টি)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      SCHOOL_SUBJECTS.forEach { def ->
        val txt = subjectScoreText[def.key].orEmpty()
        val numVal = SchoolFormatters.normalizeDigits(txt.trim()).toLongOrNull()?.coerceIn(0L, 100L)
        val gpPreview =
          numVal?.let {
            val (g, gp) = SchoolFormatters.gradeAndPointForMark(it)
            "$g (${String.format(Locale.US, "%.2f", gp)})"
          } ?: "—"

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1.3f)) {
            Text(def.nameBn, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("GP: $gpPreview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
          }
          OutlinedTextField(
            value = txt,
            onValueChange = { input ->
              val digits = SchoolFormatters.normalizeDigits(input).filter { it in '0'..'9' }.take(3)
              val clamped = digits.toIntOrNull()?.coerceIn(0, 100)?.toString() ?: ""
              if (digits.isEmpty()) subjectScoreText.remove(def.key) else subjectScoreText[def.key] = clamped
            },
            label = { Text("নম্বর (০-১০০)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
          Text("বাতিল")
        }
        Button(
          onClick = { onSaveSubjectMarks(builtSubjectMap) },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("confirm_merit_subject_marks_btn"),
        ) {
          Text("নিশ্চিত করুন")
        }
      }
    } else {
      Text(
        text = "সরাসরি শিক্ষার্থীর সামগ্রিক GPA (০.০০–৫.০০) ও মোট নম্বর লিখলে তা তাৎক্ষণিক মেধাক্রমে ব্যবহৃত হবে।",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = directGpaText,
          onValueChange = { raw ->
            val norm = SchoolFormatters.normalizeDigits(raw).filter { it in '0'..'9' || it == '.' }
            directGpaText = norm.take(4)
          },
          label = { Text("প্রাপ্ত GPA (০.০০–৫.০০)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f).testTag("direct_merit_gpa_input"),
        )
        OutlinedTextField(
          value = directTotalText,
          onValueChange = { raw ->
            directTotalText = SchoolFormatters.normalizeDigits(raw).filter { it in '0'..'9' }.take(4)
          },
          label = { Text("মোট নম্বর") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f).testTag("direct_merit_total_input"),
        )
      }
      if (initialOverride != null) {
        TextButton(
          onClick = {
            onClearDirectOverride()
            entryMode = 0
          },
        ) {
          Text("সরাসরি মান মুছে বিষয়ভিত্তিক নম্বরে ফিরে যান")
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
          Text("বাতিল")
        }
        Button(
          onClick = {
            val gpa = (directGpaText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5.0)
            val total = (directTotalText.toLongOrNull() ?: 0L).coerceAtLeast(0L)
            onSaveDirectOverride(gpa, total)
          },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("confirm_direct_merit_btn"),
        ) {
          Text("প্রয়োগ করুন")
        }
      }
    }
    Spacer(Modifier.height(14.dp))
  }
}
