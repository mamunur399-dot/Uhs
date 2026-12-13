package com.example.ui.screens

import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChapterNote
import com.example.data.ClassRoutineSlot
import com.example.data.DAYS_OF_WEEK
import com.example.data.DailyLessonTopic
import com.example.data.EXAM_TYPES
import com.example.data.ExamInstructionsConfig
import com.example.data.ExamRoutineEntry
import com.example.data.ExamSyllabusEntry
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SSC_COACHING_BATCHES
import com.example.data.SchoolDefaultSeeds
import com.example.data.SchoolFormatters
import com.example.data.SscCoachingLog
import com.example.data.SscCoachingSlot
import com.example.data.StaffMember
import com.example.export.ExportedFileResult
import com.example.export.FileSaveHelper
import com.example.reports.PdfReportGenerator
import com.example.ui.UiState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportSuccessDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicsScreen(
  classRoutinesState: UiState<List<ClassRoutineSlot>>,
  examRoutinesState: UiState<List<ExamRoutineEntry>>,
  examSyllabiState: UiState<List<ExamSyllabusEntry>>,
  lessonTopicsState: UiState<List<DailyLessonTopic>> = UiState.Loading,
  sscCoachingState: UiState<List<SscCoachingSlot>> = UiState.Loading,
  sscCoachingLogsState: UiState<List<SscCoachingLog>> = UiState.Loading,
  chapterNotesState: UiState<List<ChapterNote>> = UiState.Loading,
  examInstructionsConfig: ExamInstructionsConfig = ExamInstructionsConfig(),
  topicAiAnswerState: UiState<String>? = null,
  staffMembers: List<StaffMember> = emptyList(),
  requestedTab: Int = 0,
  requestedClassFilter: String? = null,
  requestedExamType: String? = null,
  requestNonce: Int = 0,
  isBusy: Boolean,
  canEdit: Boolean = true,
  canEditLesson: Boolean = false,
  onSaveClassRoutine: (
    slotId: String?,
    schoolClass: String,
    dayOfWeek: String,
    periodNumber: Long,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteClassRoutine: (String) -> Unit,
  onSaveExamRoutine: (
    entryId: String?,
    schoolClass: String,
    examType: String,
    examDate: String,
    timeRange: String,
    subject: String,
    room: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteExamRoutine: (String) -> Unit,
  onSaveExamSyllabus: (
    syllabusId: String?,
    schoolClass: String,
    examType: String,
    subject: String,
    topics: String,
    marksDistribution: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteExamSyllabus: (String) -> Unit,
  onSaveLessonTopic: (
    topicId: String?,
    schoolClass: String,
    lessonDate: String,
    periodNumber: Long,
    subject: String,
    lessonTitle: String,
    details: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  onDeleteLessonTopic: (String) -> Unit = {},
  onSaveSscCoaching: (
    slotId: String?,
    dayOfWeek: String,
    batchName: String,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    topicNote: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
  onDeleteSscCoaching: (String) -> Unit = {},
  onRecordSscCoachingLog: (slot: SscCoachingSlot, status: String, note: String) -> Unit = { _, _, _ -> },
  onDeleteSscCoachingLog: (logId: String) -> Unit = {},
  onSaveRoutineInstructions: (String, () -> Unit) -> Unit = { _, _ -> },
  onResetRoutineInstructions: (() -> Unit) -> Unit = {},
  onSaveChapterNote: (
    noteId: String?,
    schoolClass: String,
    subject: String,
    noteDate: String,
    chapterTitle: String,
    noteContent: String,
    attachmentName: String,
    attachmentMime: String,
    attachmentBase64: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
  onDeleteChapterNote: (String) -> Unit = {},
  onAskAiTopicAnswer: (
    className: String,
    subject: String,
    topicTitle: String,
    details: String,
  ) -> Unit = { _, _, _, _ -> },
  onClearTopicAiAnswer: () -> Unit = {},
  onSyncPdfRoutine: () -> Unit = {},
  onSyncAnnualExamRoutine: () -> Unit = {},
  onSyncNirbachoniExamRoutine: () -> Unit = {},
  onSyncSyllabi2026: () -> Unit = {},
  onSyncSscCoaching: () -> Unit = {},
  onFeedback: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var selectedTab by rememberSaveable { mutableIntStateOf(requestedTab.coerceIn(0, 5)) }
  var selectedClass by rememberSaveable { mutableStateOf("৬") }
  var routineClassFilter by rememberSaveable { mutableStateOf("all") }
  var examClassFilter by rememberSaveable {
    mutableStateOf(requestedClassFilter?.takeIf { it.isNotBlank() } ?: "all")
  }
  var sscBatchFilter by rememberSaveable { mutableStateOf("all") }
  var sscSearchQuery by rememberSaveable { mutableStateOf("") }
  var showMasterCoachingTable by rememberSaveable { mutableStateOf(false) }
  var selectedDay by rememberSaveable { mutableStateOf("all") }
  var selectedExam by rememberSaveable {
    mutableStateOf(
      requestedExamType?.takeIf { it in EXAM_TYPES }
        ?: EXAM_TYPES.getOrElse(1) { EXAM_TYPES.first() }
    )
  }
  var lessonDateFilter by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var showAllLessonDates by rememberSaveable { mutableStateOf(false) }
  var noteSubjectFilter by rememberSaveable { mutableStateOf("all") }
  var noteDateFilter by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var showAllNoteDates by rememberSaveable { mutableStateOf(true) }
  var examFilterExpanded by remember { mutableStateOf(false) }

  var showAddSheet by rememberSaveable { mutableStateOf(false) }
  var editingClassSlot by remember { mutableStateOf<ClassRoutineSlot?>(null) }
  var editingExamRoutine by remember { mutableStateOf<ExamRoutineEntry?>(null) }
  var editingSyllabus by remember { mutableStateOf<ExamSyllabusEntry?>(null) }
  var editingLessonTopic by remember { mutableStateOf<DailyLessonTopic?>(null) }
  var editingSscSlot by remember { mutableStateOf<SscCoachingSlot?>(null) }
  var editingChapterNote by remember { mutableStateOf<ChapterNote?>(null) }
  var showRoutineInstructionsDialog by rememberSaveable { mutableStateOf(false) }
  var activeTopicAiContext by remember { mutableStateOf<AcademicTopicAiContext?>(null) }
  var exportedChapterAttachment by remember { mutableStateOf<ExportedFileResult?>(null) }
  var pendingSaveAsAttachment by remember { mutableStateOf<ExportedFileResult?>(null) }

  val saveAttachmentAsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      val pending = pendingSaveAsAttachment
      pendingSaveAsAttachment = null
      if (uri != null && pending != null) {
        val ok = FileSaveHelper.writeBytesToUri(context, uri, pending.bytes)
        onFeedback(if (ok) "নির্বাচিত ফোল্ডারে ফাইল সেভ হয়েছে।" else "ফাইল সেভ করা যায়নি।")
      }
    }

  LaunchedEffect(requestNonce) {
    if (requestNonce > 0) {
      selectedTab = requestedTab.coerceIn(0, 5)
      if (!requestedClassFilter.isNullOrBlank()) {
        if (selectedTab == 1) {
          examClassFilter = requestedClassFilter
        } else if (selectedTab == 2 && requestedClassFilter != "all") {
          selectedClass = requestedClassFilter
        }
      }
      if (!requestedExamType.isNullOrBlank() && requestedExamType in EXAM_TYPES) {
        selectedExam = requestedExamType
      }
    }
  }

  val showFab = canEdit || ((selectedTab == 3 || selectedTab == 5) && canEditLesson)

  Scaffold(
    floatingActionButton = {
      if (showFab) {
        FloatingActionButton(
          onClick = { showAddSheet = true },
          modifier = Modifier.testTag("add_academic_fab"),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_academic),
          )
        }
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              0 to ("ক্লাস রুটিন" to "academics_tab_class"),
              4 to ("এসএসসি কোচিং" to "academics_tab_ssc_coaching"),
              1 to ("পরীক্ষা" to "academics_tab_exam"),
              2 to ("সিলেবাস" to "academics_tab_syllabus"),
              3 to ("আজকের পাঠ" to "academics_tab_lessons"),
              5 to ("অধ্যায় নোট" to "academics_tab_chapter_notes"),
            ).forEach { (tabIdx, labelAndTag) ->
              FilterChip(
                selected = selectedTab == tabIdx,
                onClick = { selectedTab = tabIdx },
                label = { Text(labelAndTag.first, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag(labelAndTag.second),
              )
            }
          }

          when (selectedTab) {
            0, 3, 5 ->
              ClassFilterRow(
                selectedClass = routineClassFilter,
                onSelectClass = { routineClassFilter = it },
                includeAll = true,
              )
            4 ->
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = sscBatchFilter == "all",
                    onClick = { sscBatchFilter = "all" },
                    label = { Text("সব ব্যাচ") },
                    modifier = Modifier.testTag("ssc_batch_all"),
                  )
                  SSC_COACHING_BATCHES.filter { it != "সকল ব্যাচ" }.forEach { batch ->
                    FilterChip(
                      selected = sscBatchFilter == batch,
                      onClick = { sscBatchFilter = batch },
                      label = { Text(batch) },
                      modifier = Modifier.testTag("ssc_batch_$batch"),
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = sscSearchQuery,
                    onValueChange = { sscSearchQuery = it },
                    placeholder = { Text("বিষয় বা শিক্ষকের নাম খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                      if (sscSearchQuery.isNotBlank()) {
                        IconButton(onClick = { sscSearchQuery = "" }) {
                          Icon(Icons.Rounded.Clear, contentDescription = "মুছুন")
                        }
                      }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ssc_coaching_search_input"),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = !showMasterCoachingTable,
                    onClick = { showMasterCoachingTable = false },
                    leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("কার্ড ভিউ") },
                    modifier = Modifier.testTag("ssc_view_cards"),
                  )
                  FilterChip(
                    selected = showMasterCoachingTable,
                    onClick = { showMasterCoachingTable = true },
                    leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("সাপ্তাহিক পূর্ণাঙ্গ ছক") },
                    modifier = Modifier.testTag("ssc_view_table"),
                  )
                }
              }
            1 ->
              ClassFilterRow(
                selectedClass = examClassFilter,
                onSelectClass = { examClassFilter = it },
                includeAll = true,
              )
            else ->
              ClassFilterRow(
                selectedClass = selectedClass,
                onSelectClass = { selectedClass = it },
              )
          }

          when (selectedTab) {
            0, 4 ->
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = selectedDay == "all",
                  onClick = { selectedDay = "all" },
                  label = { Text("সকল দিন") },
                )
                DAYS_OF_WEEK.forEach { day ->
                  FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(day) },
                  )
                }
              }
            3 ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                DateSelectorField(
                  label = "পাঠদানের তারিখ",
                  dateIso = lessonDateFilter,
                  onDateSelected = {
                    lessonDateFilter = it
                    showAllLessonDates = false
                  },
                  modifier = Modifier.weight(1f),
                  testTag = "lesson_filter_date",
                )
                FilterChip(
                  selected = showAllLessonDates,
                  onClick = { showAllLessonDates = !showAllLessonDates },
                  label = { Text("সব তারিখ", maxLines = 1) },
                )
              }
            5 ->
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = noteSubjectFilter == "all",
                    onClick = { noteSubjectFilter = "all" },
                    label = { Text("সব বিষয়", maxLines = 1) },
                    modifier = Modifier.testTag("note_filter_subject_all"),
                  )
                  SCHOOL_SUBJECTS.forEach { sub ->
                    FilterChip(
                      selected = noteSubjectFilter == sub.nameBn,
                      onClick = { noteSubjectFilter = sub.nameBn },
                      label = { Text(sub.nameBn, maxLines = 1) },
                      modifier = Modifier.testTag("note_filter_subject_${sub.key}"),
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  DateSelectorField(
                    label = "নোটের তারিখ",
                    dateIso = noteDateFilter,
                    onDateSelected = {
                      noteDateFilter = it
                      showAllNoteDates = false
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "chapter_note_filter_date",
                  )
                  FilterChip(
                    selected = showAllNoteDates,
                    onClick = { showAllNoteDates = !showAllNoteDates },
                    label = { Text("সব তারিখ", maxLines = 1) },
                    modifier = Modifier.testTag("chapter_note_all_dates_chip"),
                  )
                }
              }
            else ->
              ExposedDropdownMenuBox(
                expanded = examFilterExpanded,
                onExpandedChange = { examFilterExpanded = it },
              ) {
                OutlinedTextField(
                  value = selectedExam,
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("পরীক্ষা") },
                  trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = examFilterExpanded)
                  },
                  modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                )
                ExposedDropdownMenu(
                  expanded = examFilterExpanded,
                  onDismissRequest = { examFilterExpanded = false },
                ) {
                  EXAM_TYPES.forEach { exam ->
                    DropdownMenuItem(
                      text = { Text(exam) },
                      onClick = {
                        selectedExam = exam
                        examFilterExpanded = false
                      },
                    )
                  }
                }
              }
          }
        }
      }

      if (!canEdit && selectedTab != 3 && selectedTab != 5) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Text(
            text = "শুধুমাত্র দেখার অনুমতি: প্রধান শিক্ষক রুটিন ও সিলেবাস হালনাগাদ করেন।",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      } else if (selectedTab == 5 && !canEditLesson) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Text(
            text = "শ্রেণি, বিষয় ও তারিখ অনুযায়ী শিক্ষকদের আপলোডকৃত অধ্যায়ভিত্তিক নোট ও PDF এখান থেকে দেখুন।",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      } else if (canEdit && selectedTab == 0) {
        FilledTonalButton(
          onClick = onSyncPdfRoutine,
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .minimumInteractiveComponentSize()
              .testTag("sync_pdf_routine_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("২০২৭ ক্লাস রুটিন সিঙ্ক (পূর্বের রুটিন প্রতিস্থাপন)")
        }
      }
      if (selectedTab == 0) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).testTag("regular_routine_1015_banner"),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = SchoolDefaultSeeds.CLASS_ROUTINE_TITLE_BN,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = "${SchoolDefaultSeeds.ASSEMBLY_INFO_2027_BN} • নিয়মিত ক্লাস: সকাল ১০:১৫ – বিকাল ৪:০০",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = "কোচিং অতিরিক্ত ক্লাস পূর্বের রুটিন অনুযায়ী সকাল ১০:০০ থেকে অপরিবর্তিত।",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      } else if (canEdit && selectedTab == 1) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = onSyncAnnualExamRoutine,
            enabled = !isBusy,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("sync_annual_exam_routine_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("বার্ষিক সিঙ্ক (৬ষ্ঠ–৯ম)", maxLines = 1)
          }
          FilledTonalButton(
            onClick = onSyncNirbachoniExamRoutine,
            enabled = !isBusy,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("sync_nirbachoni_exam_routine_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("নির্বাচনী সিঙ্ক (১০ম)", maxLines = 1)
          }
        }
      } else if (canEdit && selectedTab == 2) {
        FilledTonalButton(
          onClick = onSyncSyllabi2026,
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .minimumInteractiveComponentSize()
              .testTag("sync_syllabi_2026_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("২০২৬–২০২৭ সিলেবাস ও নম্বর বণ্টন সিঙ্ক (৬ষ্ঠ–১০ম)")
        }
      } else if (!canEditLesson && selectedTab == 3) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Text(
            text = "প্রতিদিন প্রতিটি শ্রেণি ও পিরিয়ডে শিক্ষক যা পড়ান তার শিরোনাম এখানে দেখতে পাবেন।",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      } else if (selectedTab == 4) {
        if (canEdit) {
          FilledTonalButton(
            onClick = onSyncSscCoaching,
            enabled = !isBusy,
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .minimumInteractiveComponentSize()
                .testTag("sync_ssc_coaching_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("এসএসসি কোচিং ডিফল্ট রুটিন সিঙ্ক")
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
              text = SchoolDefaultSeeds.SSC_COACHING_TITLE_BN,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = SchoolDefaultSeeds.SSC_COACHING_INFO_BN,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      when (selectedTab) {
        0 ->
          UiStateSection(state = classRoutinesState, modifier = Modifier.weight(1f)) { slots ->
            val filtered =
              remember(slots, routineClassFilter, selectedDay) {
                slots
                  .filter {
                    (routineClassFilter == "all" || it.schoolClass == routineClassFilter) &&
                      (selectedDay == "all" || it.dayOfWeek == selectedDay)
                  }
                  .sortedWith(
                    compareBy(
                      { DAYS_OF_WEEK.indexOf(it.dayOfWeek) },
                      { it.periodNumber },
                      { SCHOOL_CLASSES.indexOf(it.schoolClass) },
                    )
                  )
              }
            val groupedByPeriod =
              remember(filtered) {
                filtered.groupBy { it.dayOfWeek to it.periodNumber }
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.Schedule,
                  title =
                    if (routineClassFilter == "all") "কোনো ক্লাস রুটিন যুক্ত নেই"
                    else "${SchoolFormatters.formatClassLabel(routineClassFilter)}-এর ক্লাস রুটিন নেই",
                  subtitle =
                    if (canEdit) "নিচের + বাটনে ট্যাপ করে ক্লাস রুটিনের পিরিয়ড ও শিক্ষকের নাম যুক্ত করুন।"
                    else "প্রধান শিক্ষক ক্লাস রুটিন প্রকাশ করলে এখানে দেখা যাবে।",
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                item(key = "export_class_routine_pdf") {
                  FilledTonalButton(
                    onClick = {
                      PdfReportGenerator.exportClassRoutinePdf(
                        context = context,
                        schoolClass = routineClassFilter,
                        selectedDay = selectedDay,
                        slots = filtered,
                        onFeedback = onFeedback,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_class_routine_pdf_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PictureAsPdf,
                      contentDescription = stringResource(R.string.cd_download_pdf),
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("ক্লাস রুটিন PDF ডাউনলোড (${filtered.size}টি)")
                  }
                }
                groupedByPeriod.forEach { (dayAndPeriod, periodSlots) ->
                  val (day, periodNo) = dayAndPeriod
                  val timeRange = periodSlots.firstOrNull { it.timeRange.isNotBlank() }?.timeRange.orEmpty()
                  item(key = "hdr_${day}_$periodNo") {
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "$day • পিরিয়ড $periodNo" + if (timeRange.isNotBlank()) " ($timeRange)" else "",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                          text = "${periodSlots.size}টি ক্লাস",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                      }
                    }
                  }
                  items(periodSlots, key = { it.id }) { slot ->
                    ClassRoutineCard(
                      slot = slot,
                      canEdit = canEdit,
                      onEdit = { editingClassSlot = slot },
                      onDelete = { onDeleteClassRoutine(slot.id) },
                    )
                  }
                }
              }
            }
          }

        1 ->
          UiStateSection(state = examRoutinesState, modifier = Modifier.weight(1f)) { entries ->
            val matrixByDate =
              remember {
                SchoolDefaultSeeds.ALL_EXAM_DATE_MATRIX
              }
            val filtered =
              remember(entries, examClassFilter, selectedExam) {
                entries
                  .filter {
                    (examClassFilter == "all" || it.schoolClass == examClassFilter) &&
                      it.examType == selectedExam
                  }
                  .sortedWith(
                    compareBy<ExamRoutineEntry> { it.examDate }
                      .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
                  )
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.EventNote,
                  title =
                    if (examClassFilter == "all") "সকল শ্রেণি ($selectedExam)-এর পরীক্ষার রুটিন নেই"
                    else "${SchoolFormatters.formatClassLabel(examClassFilter)} ($selectedExam)-এর পরীক্ষার রুটিন নেই",
                  subtitle =
                    if (canEdit) "নিচের + বাটনে ট্যাপ করে পরীক্ষার সময়সূচি যুক্ত করুন।"
                    else "প্রধান শিক্ষক পরীক্ষার রুটিন প্রকাশ করলে এখানে দেখা যাবে।",
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                item(key = "exam_time_header") {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text =
                          when (selectedExam) {
                            "বার্ষিক" -> "বার্ষিক পরীক্ষা — ২০২৬ • পরীক্ষার সময়সূচি"
                            "নির্বাচনী" -> SchoolDefaultSeeds.NIRBACHONI_EXAM_TITLE_BN
                            else -> "$selectedExam পরীক্ষার সময়সূচি"
                          },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                      Text(
                        text =
                          if (selectedExam == "নির্বাচনী") SchoolDefaultSeeds.NIRBACHONI_EXAM_TIME_BN
                          else SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
                item(key = "export_exam_routine_pdf") {
                  val resolvedRoutineInstructions =
                    remember(examInstructionsConfig, selectedExam) {
                      examInstructionsConfig.resolvedRoutineInstructions(selectedExam)
                    }
                  FilledTonalButton(
                    onClick = {
                      PdfReportGenerator.exportExamRoutinePdf(
                        context = context,
                        schoolClass = examClassFilter,
                        examType = selectedExam,
                        entries = filtered,
                        onFeedback = onFeedback,
                        customInstructions = resolvedRoutineInstructions,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_exam_routine_pdf_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PictureAsPdf,
                      contentDescription = stringResource(R.string.cd_download_pdf),
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("পরীক্ষার রুটিন PDF ডাউনলোড (${filtered.size}টি)")
                  }
                }
                items(filtered, key = { it.id }) { entry ->
                  ExamRoutineCard(
                    entry = entry,
                    matrixRow = matrixByDate[entry.examDate],
                    canEdit = canEdit,
                    onEdit = { editingExamRoutine = entry },
                    onDelete = { onDeleteExamRoutine(entry.id) },
                  )
                }
                item(key = "exam_special_instructions") {
                  val resolvedRoutineInstructions =
                    remember(examInstructionsConfig, selectedExam) {
                      examInstructionsConfig.resolvedRoutineInstructions(selectedExam)
                    }
                  Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("exam_special_instructions_card"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "বিশেষ নির্দেশাবলি:",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.error,
                        )
                        if (canEdit) {
                          TextButton(
                            onClick = { showRoutineInstructionsDialog = true },
                            modifier =
                              Modifier.minimumInteractiveComponentSize()
                                .testTag("edit_routine_instructions_btn"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Edit,
                              contentDescription = null,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("এডিট নির্দেশিকা")
                          }
                        }
                      }
                      resolvedRoutineInstructions.forEach { rule ->
                        Text(
                          text = rule,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

        2 ->
          UiStateSection(state = examSyllabiState, modifier = Modifier.weight(1f)) { syllabi ->
            val filtered =
              remember(syllabi, selectedClass, selectedExam) {
                syllabi
                  .filter { it.schoolClass == selectedClass && it.examType == selectedExam }
                  .sortedBy { it.subject }
              }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filtered.isEmpty()) {
                item(key = "empty_syllabus_hint") {
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EmptyStateCard(
                      icon = Icons.Rounded.MenuBook,
                      title = "${SchoolFormatters.formatClassLabel(selectedClass)} ($selectedExam)-এর সিলেবাস নেই",
                      subtitle =
                        if (selectedClass == "১০")
                          "১০ম শ্রেণির ২০২৬–২০২৭ সিলেবাস 'প্রাক-নির্বাচনী' ও 'নির্বাচনী' পরীক্ষায় নির্ধারিত রয়েছে।"
                        else if (canEdit)
                          "নিচের + বাটনে ট্যাপ করে অথবা সিঙ্ক বাটনে চাপ দিয়ে সিলেবাস যুক্ত করুন।"
                        else "অন্য পরীক্ষা নির্বাচন করুন বা প্রধান শিক্ষক সিলেবাস প্রকাশ করলে দেখতে পাবেন।",
                    )
                    if (selectedClass == "১০") {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        FilledTonalButton(
                          onClick = { selectedExam = "প্রাক-নির্বাচনী" },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) { Text("প্রাক-নির্বাচনী দেখুন") }
                        FilledTonalButton(
                          onClick = { selectedExam = "নির্বাচনী" },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) { Text("নির্বাচনী দেখুন") }
                      }
                    } else {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        FilledTonalButton(
                          onClick = { selectedExam = "অর্ধবার্ষিক" },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) { Text("অর্ধবার্ষিক দেখুন") }
                        FilledTonalButton(
                          onClick = { selectedExam = "বার্ষিক" },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) { Text("বার্ষিক দেখুন") }
                      }
                    }
                  }
                }
              } else {
                item(key = "export_syllabus_pdf") {
                  FilledTonalButton(
                    onClick = {
                      PdfReportGenerator.exportExamSyllabusPdf(
                        context = context,
                        schoolClass = selectedClass,
                        examType = selectedExam,
                        entries = filtered,
                        onFeedback = onFeedback,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_syllabus_pdf_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PictureAsPdf,
                      contentDescription = stringResource(R.string.cd_download_pdf),
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("সিলেবাস ও নম্বর বণ্টন PDF ডাউনলোড (${filtered.size}টি)")
                  }
                }
                items(filtered, key = { it.id }) { syl ->
                  val clsLabel = SchoolFormatters.formatClassLabel(syl.schoolClass)
                  ExamSyllabusCard(
                    syllabus = syl,
                    canEdit = canEdit,
                    onAskAi = {
                      activeTopicAiContext =
                        AcademicTopicAiContext(
                          className = clsLabel,
                          subject = syl.subject,
                          headerTitle = "${syl.subject} — ${syl.examType} সিলেবাস উত্তর",
                          subtitle = "$clsLabel • ${syl.examType}",
                          topicBody = syl.topics,
                          teacherOrMeta = syl.marksDistribution,
                          searchQuery = "${syl.examType} ${syl.topics.take(80)}",
                        )
                      onAskAiTopicAnswer(clsLabel, syl.subject, "${syl.examType} সিলেবাস", syl.topics)
                    },
                    onDownloadTopicPdf = {
                      PdfReportGenerator.exportSingleTopicOrLessonPdf(
                        context = context,
                        headerTitle = "${syl.subject} — ${syl.examType} সিলেবাস",
                        subtitle = "$clsLabel • ${syl.examType}",
                        subject = syl.subject,
                        topicBody = syl.topics,
                        aiAnswer = "",
                        teacherOrMeta = syl.marksDistribution,
                        onFeedback = onFeedback,
                      )
                    },
                    onEdit = { editingSyllabus = syl },
                    onDelete = { onDeleteExamSyllabus(syl.id) },
                  )
                }
              }

              item(key = "marks_distribution_section") {
                MarksDistributionCard(schoolClass = selectedClass)
              }
            }
          }

        3 ->
          UiStateSection(state = lessonTopicsState, modifier = Modifier.weight(1f)) { topics ->
            val filtered =
              remember(topics, routineClassFilter, lessonDateFilter, showAllLessonDates) {
                topics
                  .filter { topic ->
                    (routineClassFilter == "all" || topic.schoolClass == routineClassFilter) &&
                      (showAllLessonDates || topic.lessonDate == lessonDateFilter)
                  }
                  .sortedWith(
                    compareByDescending<DailyLessonTopic> { it.lessonDate }
                      .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
                      .thenBy { it.periodNumber }
                  )
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.EditNote,
                  title =
                    if (showAllLessonDates) "কোনো পাঠের শিরোনাম যুক্ত নেই"
                    else "$lessonDateFilter তারিখের পাঠের শিরোনাম নেই",
                  subtitle =
                    if (canEditLesson) "নিচের + বাটনে ট্যাপ করে আজকের ক্লাসের পড়ানোর শিরোনাম যুক্ত করুন।"
                    else "শিক্ষকগণ ক্লাসের পড়ানোর শিরোনাম যুক্ত করলে এখানে দেখতে পাবেন।",
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(filtered, key = { it.id }) { topic ->
                  val clsLabel = SchoolFormatters.formatClassLabel(topic.schoolClass)
                  LessonTopicCard(
                    topic = topic,
                    canEdit = canEditLesson,
                    onAskAi = {
                      val lessonText = topic.details.ifBlank { topic.lessonTitle }
                      activeTopicAiContext =
                        AcademicTopicAiContext(
                          className = clsLabel,
                          subject = topic.subject,
                          headerTitle = topic.lessonTitle,
                          subtitle = "$clsLabel • পিরিয়ড ${topic.periodNumber} • ${topic.lessonDate}",
                          topicBody = lessonText,
                          teacherOrMeta = topic.teacherName.takeIf { it.isNotBlank() }?.let { "শিক্ষক: $it" } ?: "",
                          searchQuery = topic.lessonTitle,
                        )
                      onAskAiTopicAnswer(clsLabel, topic.subject, topic.lessonTitle, topic.details)
                    },
                    onDownloadTopicPdf = {
                      PdfReportGenerator.exportSingleTopicOrLessonPdf(
                        context = context,
                        headerTitle = topic.lessonTitle,
                        subtitle = "$clsLabel • পিরিয়ড ${topic.periodNumber} • তারিখ: ${topic.lessonDate}",
                        subject = topic.subject,
                        topicBody = topic.details.ifBlank { topic.lessonTitle },
                        aiAnswer = "",
                        teacherOrMeta = topic.teacherName.takeIf { it.isNotBlank() }?.let { "শিক্ষক: $it" } ?: "",
                        onFeedback = onFeedback,
                      )
                    },
                    onEdit = { editingLessonTopic = topic },
                    onDelete = { onDeleteLessonTopic(topic.id) },
                  )
                }
              }
            }
          }

        4 ->
          UiStateSection(state = sscCoachingState, modifier = Modifier.weight(1f)) { slots ->
            val coachingLogs = (sscCoachingLogsState as? UiState.Success)?.data.orEmpty()
            val todayIso = remember { SchoolFormatters.todayIsoDate() }
            val todayDayBn = remember { SchoolFormatters.todayDayOfWeekBn() }
            val nowMinutes = remember { SchoolFormatters.currentMinutesOfDay() }
            val logsBySlotToday =
              remember(coachingLogs, todayIso) {
                coachingLogs
                  .filter { it.coachingDate == todayIso }
                  .associateBy { it.slotId }
              }
            val cleanQuery = sscSearchQuery.trim().lowercase()
            val filtered =
              remember(slots, sscBatchFilter, selectedDay, cleanQuery) {
                slots
                  .filter { slot ->
                    val batchMatches =
                      sscBatchFilter == "all" ||
                        slot.batchName == sscBatchFilter ||
                        slot.batchName == "সকল ব্যাচ"
                    val dayMatches = selectedDay == "all" || slot.dayOfWeek == selectedDay
                    val queryMatches =
                      cleanQuery.isEmpty() ||
                        slot.subject.lowercase().contains(cleanQuery) ||
                        slot.teacherName.lowercase().contains(cleanQuery) ||
                        slot.topicNote.lowercase().contains(cleanQuery) ||
                        slot.timeRange.lowercase().contains(cleanQuery)
                    batchMatches && dayMatches && queryMatches
                  }
                  .map { slot -> formatCoachingSlotForBatch(slot, sscBatchFilter) }
                  .sortedWith(
                    compareBy(
                      { DAYS_OF_WEEK.indexOf(it.dayOfWeek) },
                      { SchoolFormatters.parseRoutineStartMinutes(it.timeRange) ?: Int.MAX_VALUE },
                      { it.batchName },
                    )
                  )
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.School,
                  title = "এসএসসি কোচিং রুটিন পাওয়া যায়নি",
                  subtitle =
                    if (cleanQuery.isNotEmpty()) "অন্য বিষয় বা শিক্ষকের নাম লিখে খুঁজুন।"
                    else if (canEdit) "উপরের সিঙ্ক বাটনে বা নিচের + বাটনে ট্যাপ করে কোচিং রুটিন যুক্ত করুন।"
                    else "প্রধান শিক্ষক এসএসসি কোচিং রুটিন প্রকাশ করলে এখানে দেখা যাবে।",
                )
              }
            } else {
              val groupedByDay = remember(filtered) { filtered.groupBy { it.dayOfWeek } }
              val todaySchedule =
                remember(slots, todayDayBn) {
                  slots
                    .filter { it.dayOfWeek == todayDayBn }
                    .sortedBy { SchoolFormatters.parseRoutineStartMinutes(it.timeRange) ?: Int.MAX_VALUE }
                }
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                item(key = "export_ssc_coaching_pdf") {
                  FilledTonalButton(
                    onClick = {
                      PdfReportGenerator.exportSscCoachingRoutinePdf(
                        context = context,
                        selectedBatch = sscBatchFilter,
                        selectedDay = selectedDay,
                        slots = filtered,
                        onFeedback = onFeedback,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_ssc_coaching_pdf_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PictureAsPdf,
                      contentDescription = stringResource(R.string.cd_download_pdf),
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("এসএসসি অতিরিক্ত ক্লাস রুটিন PDF (${filtered.size}টি)")
                  }
                }
                if (canEdit) {
                  item(key = "admin_coaching_live_monitor") {
                    AdminExtraClassMonitoringCard(
                      todayDayBn = todayDayBn,
                      todayIso = todayIso,
                      nowMinutes = nowMinutes,
                      todaySchedule = todaySchedule,
                      logsBySlotToday = logsBySlotToday,
                      recentLogs = coachingLogs,
                      isBusy = isBusy,
                      onMarkCompleted = { slot -> onRecordSscCoachingLog(slot, "completed", "") },
                      onDeleteLog = onDeleteSscCoachingLog,
                    )
                  }
                }
                if (showMasterCoachingTable) {
                  item(key = "ssc_master_weekly_table") {
                    SscCoachingMasterWeeklyTableCard(
                      slots = filtered,
                      batchLabel = if (sscBatchFilter == "all") "সকল ব্যাচ" else sscBatchFilter,
                    )
                  }
                } else {
                  groupedByDay.forEach { (day, daySlots) ->
                    item(key = "ssc_hdr_$day") {
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = day,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                          Text(
                            text = "${daySlots.size}টি পিরিয়ড",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                        }
                      }
                    }
                    items(daySlots, key = { it.id }) { slot ->
                      val originalSlot = slots.firstOrNull { it.id == slot.id } ?: slot
                      SscCoachingCard(
                        slot = slot,
                        canEdit = canEdit,
                        canLogClass = canEditLesson,
                        isBusy = isBusy,
                        todayLog = if (slot.dayOfWeek == todayDayBn) logsBySlotToday[slot.id] else null,
                        onMarkOngoing = { onRecordSscCoachingLog(originalSlot, "ongoing", "") },
                        onMarkCompleted = { onRecordSscCoachingLog(originalSlot, "completed", "") },
                        onEdit = { editingSscSlot = originalSlot },
                        onDelete = { onDeleteSscCoaching(slot.id) },
                      )
                    }
                  }
                }
                item(key = "ssc_coaching_notes_footer") {
                  Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("ssc_coaching_notes_card"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.Top,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                      Text(
                        text = SchoolDefaultSeeds.SSC_COACHING_MASTER_NOTES_BN,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }
          }

        else ->
          UiStateSection(state = chapterNotesState, modifier = Modifier.weight(1f)) { notes ->
            val filtered =
              remember(notes, routineClassFilter, noteSubjectFilter, noteDateFilter, showAllNoteDates) {
                notes
                  .filter { note ->
                    val clsMatch = routineClassFilter == "all" || note.schoolClass == routineClassFilter
                    val subMatch =
                      noteSubjectFilter == "all" ||
                        note.subject.equals(noteSubjectFilter, ignoreCase = true) ||
                        note.subject.contains(noteSubjectFilter, ignoreCase = true)
                    val dateMatch = showAllNoteDates || note.noteDate == noteDateFilter
                    clsMatch && subMatch && dateMatch
                  }
                  .sortedWith(
                    compareByDescending<ChapterNote> { it.noteDate }
                      .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
                      .thenBy { it.subject }
                  )
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.MenuBook,
                  title = "কোনো অধ্যায় নোট পাওয়া যায়নি",
                  subtitle =
                    if (canEditLesson) "নিচের + বাটনে ট্যাপ করে অধ্যায়ভিত্তিক নোট, প্রশ্নোত্তর বা PDF আপলোড করুন।"
                    else "শিক্ষকগণ অধ্যায় নোট আপলোড করলে এখানে দেখা যাবে।",
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(filtered, key = { it.id }) { note ->
                  ChapterNoteCard(
                    note = note,
                    canEdit = canEditLesson,
                    onDownloadPdf = {
                      PdfReportGenerator.exportChapterNotePdf(
                        context = context,
                        note = note,
                        onFeedback = onFeedback,
                      )
                    },
                    onSaveAttachment = {
                      if (note.attachmentBase64.isBlank()) {
                        onFeedback("এই নোটে কোনো আলাদা ফাইল সংযুক্ত নেই।")
                      } else {
                        coroutineScope.launch {
                          runCatching {
                            val bytes = Base64.decode(note.attachmentBase64, Base64.DEFAULT)
                            FileSaveHelper.saveExportedFile(
                              context = context,
                              fileName = note.attachmentName.ifBlank { "uttargram_chapter_note" },
                              mimeType = note.attachmentMime.ifBlank { "application/octet-stream" },
                              bytes = bytes,
                            )
                          }
                            .onSuccess { exported -> exportedChapterAttachment = exported }
                            .onFailure { err ->
                              onFeedback(err.localizedMessage ?: "সংযুক্ত ফাইলটি খোলা যায়নি।")
                            }
                        }
                      }
                    },
                    onEdit = { editingChapterNote = note },
                    onDelete = { onDeleteChapterNote(note.id) },
                  )
                }
              }
            }
          }
      }
    }
  }

  if (showAddSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { showAddSheet = false }, sheetState = sheetState) {
      when (selectedTab) {
        0 ->
          ClassRoutineFormSheet(
            initial = null,
            defaultClass = if (routineClassFilter == "all") "৬" else routineClassFilter,
            defaultDay = selectedDay,
            staffMembers = staffMembers,
            isBusy = isBusy,
            onSubmit = { cls, day, period, time, subj, teacher, teacherEmail, room ->
              onSaveClassRoutine(null, cls, day, period, time, subj, teacher, teacherEmail, room) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
          )
        1 ->
          ExamRoutineFormSheet(
            initial = null,
            defaultClass = if (examClassFilter == "all") "৬" else examClassFilter,
            defaultExam = selectedExam,
            isBusy = isBusy,
            onSubmit = { cls, exam, date, time, subj, room ->
              onSaveExamRoutine(null, cls, exam, date, time, subj, room) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
          )
        2 ->
          ExamSyllabusFormSheet(
            initial = null,
            defaultClass = selectedClass,
            defaultExam = selectedExam,
            isBusy = isBusy,
            onSubmit = { cls, exam, subj, topics, marksDist ->
              onSaveExamSyllabus(null, cls, exam, subj, topics, marksDist) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
          )
        4 ->
          SscCoachingFormSheet(
            initial = null,
            defaultBatch = sscBatchFilter,
            defaultDay = selectedDay,
            staffMembers = staffMembers,
            isBusy = isBusy,
            onSubmit = { day, batch, time, subj, teacher, teacherEmail, room, topicNote ->
              onSaveSscCoaching(null, day, batch, time, subj, teacher, teacherEmail, room, topicNote) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
          )
        5 ->
          ChapterNoteFormSheet(
            initial = null,
            defaultClass = if (routineClassFilter == "all") "৬" else routineClassFilter,
            defaultSubject = noteSubjectFilter,
            isBusy = isBusy,
            onSubmit = { cls, subj, noteDate, title, content, attName, attMime, attB64 ->
              onSaveChapterNote(null, cls, subj, noteDate, title, content, attName, attMime, attB64) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
            onFeedback = onFeedback,
          )
        else ->
          DailyLessonTopicFormSheet(
            initial = null,
            defaultClass = if (routineClassFilter == "all") "৬" else routineClassFilter,
            isBusy = isBusy,
            onSubmit = { cls, lessonDate, periodNo, subj, title, details ->
              onSaveLessonTopic(null, cls, lessonDate, periodNo, subj, title, details) {
                showAddSheet = false
              }
            },
            onCancel = { showAddSheet = false },
          )
      }
    }
  }

  editingClassSlot?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingClassSlot = null }, sheetState = sheetState) {
      ClassRoutineFormSheet(
        initial = target,
        defaultClass = target.schoolClass,
        defaultDay = target.dayOfWeek,
        staffMembers = staffMembers,
        isBusy = isBusy,
        onSubmit = { cls, day, period, time, subj, teacher, teacherEmail, room ->
          onSaveClassRoutine(target.id, cls, day, period, time, subj, teacher, teacherEmail, room) {
            editingClassSlot = null
          }
        },
        onCancel = { editingClassSlot = null },
      )
    }
  }

  editingExamRoutine?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingExamRoutine = null }, sheetState = sheetState) {
      ExamRoutineFormSheet(
        initial = target,
        defaultClass = target.schoolClass,
        defaultExam = target.examType,
        isBusy = isBusy,
        onSubmit = { cls, exam, date, time, subj, room ->
          onSaveExamRoutine(target.id, cls, exam, date, time, subj, room) {
            editingExamRoutine = null
          }
        },
        onCancel = { editingExamRoutine = null },
      )
    }
  }

  editingSyllabus?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingSyllabus = null }, sheetState = sheetState) {
      ExamSyllabusFormSheet(
        initial = target,
        defaultClass = target.schoolClass,
        defaultExam = target.examType,
        isBusy = isBusy,
        onSubmit = { cls, exam, subj, topics, marksDist ->
          onSaveExamSyllabus(target.id, cls, exam, subj, topics, marksDist) {
            editingSyllabus = null
          }
        },
        onCancel = { editingSyllabus = null },
      )
    }
  }

  editingLessonTopic?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingLessonTopic = null }, sheetState = sheetState) {
      DailyLessonTopicFormSheet(
        initial = target,
        defaultClass = target.schoolClass,
        defaultPeriod = target.periodNumber,
        isBusy = isBusy,
        onSubmit = { cls, lessonDate, periodNo, subj, title, details ->
          onSaveLessonTopic(target.id, cls, lessonDate, periodNo, subj, title, details) {
            editingLessonTopic = null
          }
        },
        onCancel = { editingLessonTopic = null },
      )
    }
  }

  editingSscSlot?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingSscSlot = null }, sheetState = sheetState) {
      SscCoachingFormSheet(
        initial = target,
        defaultBatch = target.batchName,
        defaultDay = target.dayOfWeek,
        staffMembers = staffMembers,
        isBusy = isBusy,
        onSubmit = { day, batch, time, subj, teacher, teacherEmail, room, topicNote ->
          onSaveSscCoaching(target.id, day, batch, time, subj, teacher, teacherEmail, room, topicNote) {
            editingSscSlot = null
          }
        },
        onCancel = { editingSscSlot = null },
      )
    }
  }

  editingChapterNote?.let { target ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { editingChapterNote = null }, sheetState = sheetState) {
      ChapterNoteFormSheet(
        initial = target,
        defaultClass = target.schoolClass,
        defaultSubject = target.subject,
        isBusy = isBusy,
        onSubmit = { cls, subj, noteDate, title, content, attName, attMime, attB64 ->
          onSaveChapterNote(target.id, cls, subj, noteDate, title, content, attName, attMime, attB64) {
            editingChapterNote = null
          }
        },
        onCancel = { editingChapterNote = null },
        onFeedback = onFeedback,
      )
    }
  }

  if (showRoutineInstructionsDialog && canEdit) {
    val currentRoutineText =
      remember(examInstructionsConfig, selectedExam) {
        examInstructionsConfig.routineInstructions.ifBlank {
          examInstructionsConfig.resolvedRoutineInstructions(selectedExam).joinToString("\n")
        }
      }
    RoutineInstructionsEditDialog(
      initialText = currentRoutineText,
      isBusy = isBusy,
      onSave = { newText ->
        onSaveRoutineInstructions(newText) {
          showRoutineInstructionsDialog = false
        }
      },
      onResetDefault = {
        onResetRoutineInstructions {
          showRoutineInstructionsDialog = false
        }
      },
      onDismiss = { showRoutineInstructionsDialog = false },
    )
  }

  activeTopicAiContext?.let { ctx ->
    TopicAiAnswerDialog(
      topicContext = ctx,
      answerState = topicAiAnswerState,
      onRetry = {
        onAskAiTopicAnswer(ctx.className, ctx.subject, ctx.headerTitle, ctx.topicBody)
      },
      onDownloadPdf = { aiAnswer ->
        PdfReportGenerator.exportSingleTopicOrLessonPdf(
          context = context,
          headerTitle = ctx.headerTitle,
          subtitle = ctx.subtitle,
          subject = ctx.subject,
          topicBody = ctx.topicBody,
          aiAnswer = aiAnswer,
          teacherOrMeta = ctx.teacherOrMeta,
          onFeedback = onFeedback,
        )
      },
      onDismiss = {
        activeTopicAiContext = null
        onClearTopicAiAnswer()
      },
    )
  }

  exportedChapterAttachment?.let { exported ->
    ExportSuccessDialog(
      exported = exported,
      onOpenFile = { res ->
        exportedChapterAttachment = null
        runCatching {
          context.startActivity(FileSaveHelper.openFileIntent(res))
        }.onFailure {
          onFeedback("এই ফাইলটি খোলার জন্য ফোনে উপযুক্ত অ্যাপ পাওয়া যায়নি; ফাইলটি সেভ হয়েছে: ${res.savedLocationLabel}")
        }
      },
      onShareFile = { res ->
        exportedChapterAttachment = null
        runCatching { context.startActivity(FileSaveHelper.shareFileIntent(res)) }
      },
      onSaveAs = { res ->
        exportedChapterAttachment = null
        pendingSaveAsAttachment = res
        saveAttachmentAsLauncher.launch(res.fileName)
      },
      onDismiss = { exportedChapterAttachment = null },
    )
  }
}

@Composable
private fun AdminExtraClassMonitoringCard(
  todayDayBn: String,
  todayIso: String,
  nowMinutes: Int,
  todaySchedule: List<SscCoachingSlot>,
  logsBySlotToday: Map<String, SscCoachingLog>,
  recentLogs: List<SscCoachingLog>,
  isBusy: Boolean,
  onMarkCompleted: (SscCoachingSlot) -> Unit,
  onDeleteLog: (String) -> Unit,
) {
  var showHistory by rememberSaveable { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("admin_extra_class_monitor_card"),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "এডমিন মনিটরিং: আজ কার অতিরিক্ত ক্লাস কখন ($todayDayBn)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "তারিখ: $todayIso • মোট ক্লাস: ${todaySchedule.size}টি • সম্পন্ন: ${logsBySlotToday.values.count { it.status == "completed" }}টি",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (recentLogs.isNotEmpty()) {
          FilledTonalButton(
            onClick = { showHistory = !showHistory },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_coaching_logs_history_btn"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (showHistory) "লগ লুকান" else "লগ (${recentLogs.size})", maxLines = 1)
          }
        }
      }

      if (todaySchedule.isEmpty()) {
        Text(
          text = "আজ ($todayDayBn) কোনো অতিরিক্ত ক্লাস নির্ধারিত নেই (শুক্র ও শনিবার সাপ্তাহিক ছুটি)।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        todaySchedule.forEach { slot ->
          val log = logsBySlotToday[slot.id]
          val startMin = SchoolFormatters.parseRoutineStartMinutes(slot.timeRange) ?: 0
          val endMin = SchoolFormatters.parseRoutineEndMinutes(slot.timeRange) ?: (startMin + 40)
          val statusLabel =
            when {
              log?.status == "completed" -> "সম্পন্ন"
              log?.status == "ongoing" || nowMinutes in startMin until endMin -> "চলছে"
              nowMinutes >= endMin -> "অপেক্ষমাণ"
              else -> "আসন্ন"
            }
          val statusBg =
            when (statusLabel) {
              "সম্পন্ন" -> MaterialTheme.colorScheme.primaryContainer
              "চলছে" -> MaterialTheme.colorScheme.tertiaryContainer
              "অপেক্ষমাণ" -> MaterialTheme.colorScheme.errorContainer
              else -> MaterialTheme.colorScheme.secondaryContainer
            }
          val statusFg =
            when (statusLabel) {
              "সম্পন্ন" -> MaterialTheme.colorScheme.onPrimaryContainer
              "চলছে" -> MaterialTheme.colorScheme.onTertiaryContainer
              "অপেক্ষমাণ" -> MaterialTheme.colorScheme.onErrorContainer
              else -> MaterialTheme.colorScheme.onSecondaryContainer
            }

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "${slot.timeRange} • ${slot.subject}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "শিক্ষক: ${slot.teacherName.ifBlank { "নির্ধারিত নয়" }} • ${slot.room.ifBlank { "কক্ষ ১০" }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (log != null) {
                  Text(
                    text = "রেকর্ড করেছেন: ${log.recordedByName} (${SchoolFormatters.formatTimestampShort(log.updatedAt ?: log.createdAt).ifBlank { todayIso }})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              StatusBadge(
                text = statusLabel,
                containerColor = statusBg,
                contentColor = statusFg,
              )
              if (log?.status != "completed") {
                IconButton(
                  onClick = { onMarkCompleted(slot) },
                  enabled = !isBusy,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_mark_coaching_done_${slot.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "সম্পন্ন চিহ্নিত করুন",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      if (showHistory && recentLogs.isNotEmpty()) {
        HorizontalDivider()
        Text(
          text = "সাম্প্রতিক সম্পন্ন অতিরিক্ত ক্লাস ইতিহাস",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        recentLogs.take(20).forEach { log ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${log.coachingDate} (${log.dayOfWeek}) • ${log.timeRange} — ${log.subject}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "শিক্ষক: ${log.teacherName} • রেকর্ড: ${log.recordedByName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusBadge(
              text =
                when (log.status) {
                  "ongoing" -> "চলছে"
                  "cancelled" -> "স্থগিত"
                  else -> "সম্পন্ন"
                },
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            IconButton(
              onClick = { onDeleteLog(log.id) },
              enabled = !isBusy,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "লগ মুছুন",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SscCoachingCard(
  slot: SscCoachingSlot,
  canEdit: Boolean,
  canLogClass: Boolean = false,
  isBusy: Boolean = false,
  todayLog: SscCoachingLog? = null,
  onMarkOngoing: () -> Unit = {},
  onMarkCompleted: () -> Unit = {},
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("ssc_coaching_card_${slot.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(
              text = slot.batchName,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = slot.timeRange,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            if (todayLog != null) {
              StatusBadge(
                text = if (todayLog.status == "ongoing") "আজ চলছে" else "আজ সম্পন্ন ✓",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
          Text(
            text =
              buildString {
                append(slot.subject)
                if (slot.teacherName.isNotBlank()) append(" — ${slot.teacherName}")
              },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          val details =
            listOfNotNull(
              slot.dayOfWeek.takeIf { it.isNotBlank() },
              slot.room.takeIf { it.isNotBlank() }?.let { "কক্ষ: $it" },
            ).joinToString(" • ")
          if (details.isNotBlank()) {
            Text(
              text = details,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (slot.topicNote.isNotBlank()) {
            Text(
              text = "টপিক: ${slot.topicNote}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
        if (canEdit) {
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.primary)
          }
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      if (canLogClass && slot.dayOfWeek == SchoolFormatters.todayDayOfWeekBn()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (todayLog?.status != "ongoing" && todayLog?.status != "completed") {
            FilledTonalButton(
              onClick = onMarkOngoing,
              enabled = !isBusy,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("log_coaching_ongoing_${slot.id}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("ক্লাস শুরু", maxLines = 1)
            }
          }
          if (todayLog?.status != "completed") {
            FilledTonalButton(
              onClick = onMarkCompleted,
              enabled = !isBusy,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("log_coaching_done_${slot.id}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("ক্লাস সম্পন্ন", maxLines = 1)
            }
          }
        }
      }
    }
  }
}

private fun formatCoachingSlotForBatch(slot: SscCoachingSlot, batchFilter: String): SscCoachingSlot {
  if (batchFilter == "all" || batchFilter == "সকল ব্যাচ") return slot
  val isReligion = slot.subject.contains("হিন্দুধর্ম") && slot.subject.contains("ইসলাম")
  if (isReligion) return slot.copy(batchName = batchFilter)
  val subParts = slot.subject.split("/").map { it.trim() }
  val teachParts = slot.teacherName.split("/").map { it.trim() }
  val newSub =
    if (subParts.size == 2) {
      if (batchFilter == "মানবিক") subParts[0] else subParts[1]
    } else {
      slot.subject
    }
  val newTeacher =
    if (teachParts.size == 2) {
      if (batchFilter == "মানবিক") teachParts[0] else teachParts[1]
    } else {
      slot.teacherName
    }
  return slot.copy(batchName = batchFilter, subject = newSub, teacherName = newTeacher)
}

@Composable
private fun SscCoachingMasterWeeklyTableCard(
  slots: List<SscCoachingSlot>,
  batchLabel: String,
) {
  val sortedTimes =
    remember(slots) {
      slots.map { it.timeRange }
        .distinct()
        .sortedBy { SchoolFormatters.parseRoutineStartMinutes(it) ?: Int.MAX_VALUE }
    }
  val periodOrdinals = listOf("১ম", "২য়", "৩য়", "৪র্থ", "৫ম", "৬ষ্ঠ", "৭ম", "৮ম")
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().testTag("ssc_master_weekly_table_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "সাপ্তাহিক পূর্ণাঙ্গ ছক ($batchLabel)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Row(
          modifier =
            Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
              .padding(vertical = 8.dp, horizontal = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("পিরিয়ড ও সময়", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
          Text("রবি ও সোম", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(175.dp))
          Text("মঙ্গলবার", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(175.dp))
          Text("বুধবার", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(175.dp))
          Text("বৃহস্পতিবার", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(175.dp))
        }
        sortedTimes.forEachIndexed { idx, time ->
          val sunMon = slots.firstOrNull { (it.dayOfWeek == "রবিবার" || it.dayOfWeek == "সোমবার") && it.timeRange == time }
          val tue = slots.firstOrNull { it.dayOfWeek == "মঙ্গলবার" && it.timeRange == time }
          val wed = slots.firstOrNull { it.dayOfWeek == "বুধবার" && it.timeRange == time }
          val thu = slots.firstOrNull { it.dayOfWeek == "বৃহস্পতিবার" && it.timeRange == time }
          val periodLabel = periodOrdinals.getOrElse(idx) { "${idx + 1}ম" }
          Row(
            modifier =
              Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.width(105.dp)) {
              Text("$periodLabel পিরিয়ড", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MasterTableCell(slot = sunMon, modifier = Modifier.width(175.dp))
            MasterTableCell(slot = tue, modifier = Modifier.width(175.dp))
            MasterTableCell(slot = wed, modifier = Modifier.width(175.dp))
            MasterTableCell(slot = thu, modifier = Modifier.width(175.dp))
          }
          if (idx < sortedTimes.lastIndex) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@Composable
private fun MasterTableCell(slot: SscCoachingSlot?, modifier: Modifier = Modifier) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    if (slot == null) {
      Text("—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      Text(slot.subject, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
      if (slot.teacherName.isNotBlank()) {
        Text(slot.teacherName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun ClassRoutineCard(
  slot: ClassRoutineSlot,
  canEdit: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          StatusBadge(
            text = "${SchoolFormatters.formatClassLabel(slot.schoolClass)} • পিরিয়ড ${slot.periodNumber}",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = slot.timeRange,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text =
            buildString {
              append(slot.subject)
              if (slot.teacherName.isNotBlank()) append(" — ${slot.teacherName}")
            },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        val details =
          listOfNotNull(
            slot.dayOfWeek.takeIf { it.isNotBlank() },
            slot.room.takeIf { it.isNotBlank() }?.let { "কক্ষ: $it" },
          ).joinToString(" • ")
        if (details.isNotBlank()) {
          Text(
            text = details,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (slot.teacherEmail.isNotBlank()) {
          Text(
            text = "Gmail: ${slot.teacherEmail}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      if (canEdit) {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
private fun ExamRoutineCard(
  entry: ExamRoutineEntry,
  matrixRow: SchoolDefaultSeeds.AnnualExamDateRow? = null,
  canEdit: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val dateDisplay =
    if (matrixRow != null) "${matrixRow.displayDateBn} (${matrixRow.dayNameBn})"
    else entry.examDate
  val timeDisplay =
    if (entry.timeRange == SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_RANGE)
      SchoolDefaultSeeds.ANNUAL_2026_EXAM_TIME_BN
    else entry.timeRange

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StatusBadge(
            text = SchoolFormatters.formatClassLabel(entry.schoolClass),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Icon(
            Icons.Rounded.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = dateDisplay,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(text = entry.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text =
            buildString {
              append(timeDisplay)
              if (entry.room.isNotBlank()) append(" • হল/কক্ষ: ${entry.room}")
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (canEdit) {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
private fun ExamSyllabusCard(
  syllabus: ExamSyllabusEntry,
  canEdit: Boolean,
  onAskAi: () -> Unit,
  onDownloadTopicPdf: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("exam_syllabus_card_${syllabus.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(text = syllabus.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (syllabus.marksDistribution.isNotBlank()) {
            StatusBadge(
              text = syllabus.marksDistribution,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Text(
            text = syllabus.topics,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (canEdit) {
          Spacer(Modifier.width(4.dp))
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.primary)
          }
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onAskAi,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("syllabus_ai_answer_${syllabus.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("উত্তর (AI / ওয়েব)", maxLines = 1)
        }
        OutlinedButton(
          onClick = onDownloadTopicPdf,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("syllabus_pdf_${syllabus.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("টপিক PDF", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun LessonTopicCard(
  topic: DailyLessonTopic,
  canEdit: Boolean,
  onAskAi: () -> Unit,
  onDownloadTopicPdf: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("lesson_topic_card_${topic.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StatusBadge(
              text = "${SchoolFormatters.formatClassLabel(topic.schoolClass)} • পিরিয়ড ${topic.periodNumber}",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatusBadge(
              text = topic.subject,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Text(
            text = "পড়ানোর শিরোনাম: ${topic.lessonTitle}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (topic.details.isNotBlank()) {
            Text(
              text = topic.details,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text =
              buildString {
                append("তারিখ: ${topic.lessonDate}")
                if (topic.teacherName.isNotBlank()) append(" • শিক্ষক: ${topic.teacherName}")
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (canEdit) {
          Spacer(Modifier.width(4.dp))
          IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.primary)
          }
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onAskAi,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lesson_ai_answer_${topic.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("উত্তর (AI / ওয়েব)", maxLines = 1)
        }
        OutlinedButton(
          onClick = onDownloadTopicPdf,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lesson_pdf_${topic.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("টপিক PDF", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun MarksDistributionCard(schoolClass: String) {
  val isJunior = schoolClass in listOf("৬", "৭", "৮")
  val rows =
    remember(isJunior) {
      if (isJunior) SchoolDefaultSeeds.DEFAULT_MARKS_DISTRIBUTION_6_TO_8
      else SchoolDefaultSeeds.DEFAULT_MARKS_DISTRIBUTION_9_TO_10
    }
  val title =
    if (isJunior) "বিষয়ভিত্তিক পরীক্ষার নম্বর বণ্টন (৬ষ্ঠ – ৮ম শ্রেণি)"
    else "বিষয়ভিত্তিক পরীক্ষার নম্বর বণ্টন (৯ম – ১০ম শ্রেণি — বিজ্ঞান ও মানবিক)"

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("marks_distribution_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "২০২৬ ও ২০২৭ শিক্ষাবর্ষ • NCTB ও রাজশাহী শিক্ষা বোর্ড মানবণ্টন",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      var lastGroup = ""
      rows.forEach { row ->
        if (!isJunior && row.groupLabel.isNotBlank() && row.groupLabel != lastGroup) {
          lastGroup = row.groupLabel
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          ) {
            Text(
              text = row.groupLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = row.subject,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            val details =
              listOfNotNull(
                row.creativeOrWritten.takeIf { it != "—" }?.let { "লিখিত: $it" },
                row.mcq.takeIf { it != "—" }?.let { "MCQ: $it" },
                row.practical.takeIf { it != "—" }?.let { "ব্যবহারিক: $it" },
              ).joinToString(" • ")
            Text(
              text = details,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.width(8.dp))
          StatusBadge(
            text = "পূর্ণমান ${row.fullMarks}",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }

      Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = SchoolDefaultSeeds.SYLLABUS_SPECIAL_NOTE_BN,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.padding(10.dp),
        )
      }
    }
  }
}
