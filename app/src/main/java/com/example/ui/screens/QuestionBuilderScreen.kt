package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Quiz
import com.example.ui.theme.NavyPrimary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.LiveQuizSession
import com.example.data.LiveQuizSubmission
import com.example.data.SavedQuestionPaper
import com.example.data.UserRole
import com.example.export.ExportedFileResult
import com.example.export.FileSaveHelper
import com.example.export.QuestionPaperExporter
import com.example.model.BuiltQuestion
import com.example.model.CqParts
import com.example.model.ExamDifficulty
import com.example.model.PaperOrientation
import com.example.model.QuestionBuilderDefaults
import com.example.model.QuestionJsonCodec
import com.example.model.QuestionPaperMeta
import com.example.model.QuestionTableData
import com.example.model.QuestionType
import com.example.ui.UiState
import com.example.ui.components.ExportSuccessDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private enum class FocusedInputField {
  CQ_STIMULUS, CQ_K, CQ_KH, CQ_G, CQ_GH,
  MCQ_STEM, MCQ_K, MCQ_KH, MCQ_G, MCQ_GH
}

@Composable
fun QuestionBuilderScreen(
  userRole: UserRole,
  liveQuizSessionsState: UiState<List<LiveQuizSession>>,
  liveQuizSubmissionsState: UiState<List<LiveQuizSubmission>>,
  savedQuestionPapersState: UiState<List<SavedQuestionPaper>>,
  aiQuestionGenState: UiState<List<BuiltQuestion>>?,
  isBusy: Boolean,
  requestedMode: String? = null,
  modeRequestNonce: Int = 0,
  onGenerateAiQuestions: (String, String, ExamDifficulty, String, String, Int) -> Unit,
  onGenerateAiWorkflow: (String, String, ExamDifficulty, String, String, Int, (Result<List<BuiltQuestion>>) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
  onGenerateLiveQuizMcqs: (String, String, ExamDifficulty, String, Int, (Result<List<BuiltQuestion>>) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
  onExtractAiFromImage: (Uri, String, String, ExamDifficulty, String) -> Unit,
  onClearAiState: () -> Unit,
  onSaveLiveSession: (String?, String, String, String, Long, String, Boolean, String) -> Unit,
  onSubmitLiveAttempt: (String, String, String, String, String, Long, Long, Long, String, String) -> Unit,
  onResetLiveSubmissions: (String) -> Unit,
  onSaveQuestionPaper: (String?, String, String, String, String, String, String, String) -> Unit,
  onDeleteQuestionPaper: (String) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val schoolColors = LocalSchoolColors.current
  val isStaff = userRole.isStaff

  // Primary Workspace Mode: "editor" | "preview" | "live"
  var workspaceMode by rememberSaveable(isStaff) {
    mutableStateOf(
      if (!isStaff) "live"
      else requestedMode?.takeIf { it in setOf("editor", "preview", "live") } ?: "editor"
    )
  }
  LaunchedEffect(modeRequestNonce, isStaff) {
    if (modeRequestNonce > 0) {
      workspaceMode =
        if (!isStaff) "live"
        else requestedMode?.takeIf { it in setOf("editor", "preview", "live") } ?: "editor"
    }
  }
  var creationMethod by rememberSaveable { mutableStateOf("manual") } // manual | image | voice | auto
  var formType by rememberSaveable { mutableStateOf(QuestionType.CQ.raw) }
  var editingQuestionId by remember { mutableStateOf<String?>(null) }
  var editingPaperId by remember { mutableStateOf<String?>(null) }
  var showAnswerKey by rememberSaveable { mutableStateOf(false) }
  var showClearConfirm by remember { mutableStateOf(false) }

  var meta by remember { mutableStateOf(QuestionPaperMeta()) }
  var customSubjectText by remember { mutableStateOf("") }
  var isCustomSubject by remember { mutableStateOf(false) }

  var questions by remember {
    mutableStateOf(
      QuestionBuilderDefaults.sampleForSubject("গণিত").take(3)
    )
  }

  // Manual form fields using TextFieldValue so math/chem symbols insert at exact cursor position
  var cqStimulus by remember { mutableStateOf(TextFieldValue("")) }
  var cqPartK by remember { mutableStateOf(TextFieldValue("")) }
  var cqPartKh by remember { mutableStateOf(TextFieldValue("")) }
  var cqPartG by remember { mutableStateOf(TextFieldValue("")) }
  var cqPartGh by remember { mutableStateOf(TextFieldValue("")) }

  var mcqStem by remember { mutableStateOf(TextFieldValue("")) }
  var mcqOptK by remember { mutableStateOf(TextFieldValue("")) }
  var mcqOptKh by remember { mutableStateOf(TextFieldValue("")) }
  var mcqOptG by remember { mutableStateOf(TextFieldValue("")) }
  var mcqOptGh by remember { mutableStateOf(TextFieldValue("")) }
  var mcqCorrect by remember { mutableStateOf("ক") }
  var focusedField by remember { mutableStateOf(FocusedInputField.CQ_STIMULUS) }
  var includeQuestionTable by remember { mutableStateOf(false) }
  var tableHeaders by remember { mutableStateOf(listOf("ক্রমিক", "বিষয় / উপাত্ত", "মান")) }
  var tableRows by remember { mutableStateOf(listOf(listOf("১", "", ""), listOf("২", "", ""))) }

  // Image Scan state
  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var imageTargetType by remember { mutableStateOf("both") }
  var imageDifficulty by remember { mutableStateOf(ExamDifficulty.MEDIUM) }

  // Voice Input state
  var voiceLanguageTag by remember { mutableStateOf("bn-BD") }
  var voiceTranscript by remember { mutableStateOf("") }

  // Auto AI state
  var autoSubject by remember { mutableStateOf(meta.subject) }
  var autoDifficulty by remember { mutableStateOf(ExamDifficulty.MEDIUM) }
  var autoTopic by remember { mutableStateOf("") }
  var autoType by remember { mutableStateOf("mcq") }
  var autoCount by remember { mutableStateOf(25) }
  var autoReplaceExisting by rememberSaveable { mutableStateOf(true) }
  var autoActionBusyLabel by remember { mutableStateOf<String?>(null) }

  // Export Dialog state
  var pendingExportResult by remember { mutableStateOf<ExportedFileResult?>(null) }
  val saveAsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/octet-stream")
  ) { uri ->
    val exp = pendingExportResult ?: return@rememberLauncherForActivityResult
    if (uri != null) {
      val ok = FileSaveHelper.writeBytesToUri(context, uri, exp.bytes)
      onFeedback(if (ok) "ফাইল নির্ধারিত ফোল্ডারে সংরক্ষিত হয়েছে।" else "ফাইল সংরক্ষণে সমস্যা হয়েছে।")
    }
  }

  val galleryPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      selectedImageUri = uri
      onFeedback("ছবি লোড হয়েছে। এখন \"ছবি থেকে প্রশ্ন তৈরি করুন\" বাটনে চাপুন।")
    }
  }

  val cameraCaptureLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
  ) { success ->
    val captured = pendingCameraUri
    if (success && captured != null) {
      selectedImageUri = captured
      onFeedback("ক্যামেরার ছবি প্রস্তুত! এখন \"ছবি থেকে প্রশ্ন তৈরি করুন\" বাটনে চাপুন।")
    }
  }

  val voiceSpeechLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { res ->
    if (res.resultCode == Activity.RESULT_OK) {
      val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
      if (spoken.isNotBlank()) {
        voiceTranscript = if (voiceTranscript.isBlank()) spoken else "${voiceTranscript.trim()} $spoken"
      }
    }
  }

  LaunchedEffect(aiQuestionGenState) {
    if (aiQuestionGenState is UiState.Success) {
      val generated = aiQuestionGenState.data
      if (generated.isNotEmpty()) {
        questions = questions + generated
        onClearAiState()
      }
    }
  }

  fun insertSymbolIntoActiveField(symbol: String) {
    fun TextFieldValue.insertAtCursor(): TextFieldValue {
      val start = selection.start.coerceIn(0, text.length)
      val end = selection.end.coerceIn(0, text.length)
      val nextText = text.substring(0, start) + symbol + text.substring(end)
      val newCursor = start + symbol.length
      return copy(text = nextText, selection = TextRange(newCursor))
    }
    when (focusedField) {
      FocusedInputField.CQ_STIMULUS -> cqStimulus = cqStimulus.insertAtCursor()
      FocusedInputField.CQ_K -> cqPartK = cqPartK.insertAtCursor()
      FocusedInputField.CQ_KH -> cqPartKh = cqPartKh.insertAtCursor()
      FocusedInputField.CQ_G -> cqPartG = cqPartG.insertAtCursor()
      FocusedInputField.CQ_GH -> cqPartGh = cqPartGh.insertAtCursor()
      FocusedInputField.MCQ_STEM -> mcqStem = mcqStem.insertAtCursor()
      FocusedInputField.MCQ_K -> mcqOptK = mcqOptK.insertAtCursor()
      FocusedInputField.MCQ_KH -> mcqOptKh = mcqOptKh.insertAtCursor()
      FocusedInputField.MCQ_G -> mcqOptG = mcqOptG.insertAtCursor()
      FocusedInputField.MCQ_GH -> mcqOptGh = mcqOptGh.insertAtCursor()
    }
  }

  fun resetFormInputs() {
    editingQuestionId = null
    cqStimulus = TextFieldValue("")
    cqPartK = TextFieldValue("")
    cqPartKh = TextFieldValue("")
    cqPartG = TextFieldValue("")
    cqPartGh = TextFieldValue("")
    mcqStem = TextFieldValue("")
    mcqOptK = TextFieldValue("")
    mcqOptKh = TextFieldValue("")
    mcqOptG = TextFieldValue("")
    mcqOptGh = TextFieldValue("")
    mcqCorrect = "ক"
    includeQuestionTable = false
    tableHeaders = listOf("ক্রমিক", "বিষয় / উপাত্ত", "মান")
    tableRows = listOf(listOf("১", "", ""), listOf("২", "", ""))
  }

  fun currentBuiltTable(): QuestionTableData? {
    if (!includeQuestionTable) return null
    val cleanedHeaders = tableHeaders.map { it.trim() }
    val cleanedRows = tableRows.map { row -> row.map { it.trim() } }
    return QuestionTableData(headers = cleanedHeaders, rows = cleanedRows).takeIf { it.isMeaningful() }
  }

  fun exportPaper(
    isDocx: Boolean,
    targetMeta: QuestionPaperMeta = meta,
    targetQuestions: List<BuiltQuestion> = questions,
    targetIncludeAns: Boolean = showAnswerKey,
  ) {
    if (targetQuestions.isEmpty()) {
      onFeedback("ডাউনলোড করার আগে অন্তত একটি প্রশ্ন যুক্ত করুন।")
      return
    }
    scope.launch {
      if (isDocx) {
        val bytes = QuestionPaperExporter.buildQuestionPaperDocxBytes(context, targetMeta, targetQuestions, targetIncludeAns)
        val res = FileSaveHelper.saveExportedFile(
          context = context,
          fileName = "Uttargram_${targetMeta.subject}_Question.docx",
          mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
          bytes = bytes,
        )
        pendingExportResult = res
      } else {
        val renderResult = QuestionPaperExporter.buildQuestionPaperPdfWithMetrics(context, targetMeta, targetQuestions, targetIncludeAns)
        val res = FileSaveHelper.saveExportedFile(
          context = context,
          fileName = "Uttargram_${targetMeta.subject}_Question.pdf",
          mimeType = "application/pdf",
          bytes = renderResult.bytes,
        )
        pendingExportResult = res
        onFeedback(
          "${QuestionBuilderDefaults.toBanglaDigits(renderResult.totalPages)} পৃষ্ঠার PDF তৈরি হয়েছে (${QuestionBuilderDefaults.toBanglaDigits(renderResult.appliedColumns)} কলাম)।"
        )
      }
    }
  }

  LaunchedEffect(isStaff) {
    if (!isStaff && workspaceMode != "live") {
      workspaceMode = "live"
    }
  }

  val activeLiveSession = (liveQuizSessionsState as? UiState.Success)?.data?.firstOrNull()
    ?: LiveQuizSession(
      id = "primary_live_room",
      roomCode = "UDHS-2026",
      questionsJson = QuestionJsonCodec.encodeQuestions(QuestionBuilderDefaults.defaultLiveQuizQuestions()),
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Header Banner & Mode Tabs
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isStaff) "প্রশ্নপত্র নির্মাতা ও লাইভ ক্লাস কুইজ" else "লাইভ ক্লাস ও অনলাইন কুইজ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (isStaff) "CQ/MCQ • ছবি/ভয়েস/AI • DOCX/PDF • তাৎক্ষণিক ফলাফল"
                  else "লাইভ ক্লাস কুইজ ও তাৎক্ষণিক ফলাফল সবার জন্য উন্মুক্ত",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (isStaff) {
              FilterChip(
                selected = workspaceMode == "editor",
                onClick = { workspaceMode = "editor" },
                label = { Text("প্রশ্ন তৈরি ও পরিচালনা") },
                modifier = Modifier.testTag("qb_mode_editor_tab"),
              )
              FilterChip(
                selected = workspaceMode == "preview",
                onClick = { workspaceMode = "preview" },
                label = { Text("A4 প্রিভিউ ও ডাউনলোড (${QuestionBuilderDefaults.toBanglaDigits(questions.size)})") },
                modifier = Modifier.testTag("qb_mode_preview_tab"),
              )
            }
            FilterChip(
              selected = workspaceMode == "live" || !isStaff,
              onClick = { workspaceMode = "live" },
              label = { Text("লাইভ ক্লাস ও ফলাফল") },
              modifier = Modifier.testTag("qb_mode_live_tab"),
            )
          }
        }
      }
    }

    if (!isStaff) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          modifier = Modifier.fillMaxWidth().testTag("qb_student_guardian_blocked_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = "প্রশ্নপত্র তৈরি বন্ধ",
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "প্রশ্নপত্র তৈরি অপশন ব্লক করা রয়েছে",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = "শিক্ষার্থী ও অভিভাবকদের জন্য প্রশ্নপত্র তৈরি ও সম্পাদনা বন্ধ আছে। তবে নিচে লাইভ ক্লাস ও কুইজ সক্রিয় রয়েছে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }
    }

    if (workspaceMode == "live" || !isStaff) {
      item {
        QuestionLiveQuizSection(
          userRole = userRole,
          activeSession = activeLiveSession,
          submissionsState = liveQuizSubmissionsState,
          isBusy = isBusy,
          editorQuestions = questions,
          onGenerateLiveMcqs = onGenerateLiveQuizMcqs,
          onSaveLiveSession = { sId, rCode, subj, topic, dur, note, qList ->
            onSaveLiveSession(
              sId,
              rCode,
              subj,
              topic,
              dur,
              note,
              true,
              QuestionJsonCodec.encodeQuestions(qList),
            )
          },
          onSubmitLiveAttempt = onSubmitLiveAttempt,
          onResetSubmissions = onResetLiveSubmissions,
          onExportLiveDocx = { session, qList ->
            if (qList.isEmpty()) {
              onFeedback("লাইভ ক্লাসে কোনো প্রশ্ন নেই।")
            } else {
              scope.launch {
                val bytes = QuestionPaperExporter.buildLiveQuizDocxBytes(context, session, qList)
                pendingExportResult = FileSaveHelper.saveExportedFile(
                  context = context,
                  fileName = "Live_Quiz_${session.roomCode}.docx",
                  mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                  bytes = bytes,
                )
              }
            }
          },
          onPrintLivePdf = { session, qList ->
            if (qList.isEmpty()) {
              onFeedback("লাইভ ক্লাসে কোনো প্রশ্ন নেই।")
            } else {
              val bytes = QuestionPaperExporter.buildLiveQuizPdfBytes(context, session, qList)
              QuestionPaperExporter.printQuestionPaperPdf(context, "Live_Quiz_${session.roomCode}", bytes)
            }
          },
          onFeedback = onFeedback,
        )
      }
    } else if (workspaceMode == "preview") {
      // A4 Paper Preview & Export (Portrait/Landscape & 1/2 Columns)
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { exportPaper(isDocx = true) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_export_docx_btn"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(".docx ডাউনলোড", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Button(
                onClick = { exportPaper(isDocx = false) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_export_pdf_btn"),
              ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PDF সেভ", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = {
                  if (questions.isEmpty()) {
                    onFeedback("প্রিন্ট করার আগে প্রশ্ন যুক্ত করুন।")
                  } else {
                    val bytes = QuestionPaperExporter.buildQuestionPaperPdfBytes(context, meta, questions, showAnswerKey)
                    QuestionPaperExporter.printQuestionPaperPdf(
                      context = context,
                      jobName = "Question_${meta.subject}",
                      pdfBytes = bytes,
                      orientation = meta.orientation,
                    )
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_print_btn"),
              ) {
                Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট করুন")
              }
            }

            PaperLayoutControls(
              orientation = meta.orientation,
              paperColumns = meta.paperColumns,
              onOrientationChange = { meta = meta.copy(orientation = it) },
              onColumnsChange = { meta = meta.copy(paperColumns = it) },
              tagPrefix = "qb_prev",
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "প্রিভিউ ও প্রিন্টে উত্তরপত্র দেখান",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Switch(checked = showAnswerKey, onCheckedChange = { showAnswerKey = it })
            }

            val paperContentScrollModifier =
              if (meta.orientation == PaperOrientation.LANDSCAPE) {
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
              } else {
                Modifier.fillMaxWidth()
              }
            val paperSurfaceModifier =
              if (meta.orientation == PaperOrientation.LANDSCAPE) {
                Modifier.width(620.dp)
              } else {
                Modifier.fillMaxWidth()
              }

            Box(modifier = paperContentScrollModifier) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = paperSurfaceModifier.testTag("qb_preview_paper_sheet"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                  ) {
                    StatusBadge(
                      text = "${meta.orientation.labelBn} • ${QuestionBuilderDefaults.toBanglaDigits(meta.paperColumns)} কলাম",
                      containerColor = MaterialTheme.colorScheme.primaryContainer,
                      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }

                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = meta.institution,
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                    )
                    Text(
                      text = meta.examName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = "শ্রেণি: ${meta.className} | বিষয়: ${meta.subject}",
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "সময়: ${QuestionBuilderDefaults.toBanglaDigits(meta.time)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = "পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(meta.fullMarks)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)

                  val cqList = questions.filter { it.type == QuestionType.CQ }
                  val mcqList = questions.filter { it.type == QuestionType.MCQ }
                  val previewCols = meta.paperColumns.coerceIn(1, 3)

                  if (questions.isEmpty()) {
                    Text(
                      text = "কোনো প্রশ্ন যুক্ত করা হয়নি। এডিটর ট্যাব থেকে প্রশ্ন যুক্ত করুন।",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                  } else {
                    if (previewCols >= 2) {
                      // 2-Column or 3-Column Board-Exam Style Preview
                      val indexedBlocks = buildList<Pair<Boolean, Pair<Int, BuiltQuestion>>> {
                        cqList.forEachIndexed { i, q -> add(true to (i to q)) }
                        mcqList.forEachIndexed { i, q -> add(false to (i to q)) }
                      }
                      val chunkSize = ((indexedBlocks.size + previewCols - 1) / previewCols).coerceAtLeast(1)
                      val columnChunks = (0 until previewCols).map { cIdx ->
                        val from = cIdx * chunkSize
                        val to = ((cIdx + 1) * chunkSize).coerceAtMost(indexedBlocks.size)
                        if (from < indexedBlocks.size) indexedBlocks.subList(from, to) else emptyList()
                      }

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (previewCols == 3) 8.dp else 12.dp),
                      ) {
                        columnChunks.forEachIndexed { colIdx, colBlocks ->
                          Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                          ) {
                            if (colIdx == 0 && cqList.isNotEmpty()) {
                              Text(
                                text = "ক বিভাগ: সৃজনশীল (${QuestionBuilderDefaults.toBanglaDigits(cqList.size * 10)})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                              )
                            }
                            colBlocks.forEach { (isCqItem, pair) ->
                              val (itemIdx, qItem) = pair
                              if (isCqItem) {
                                PreviewCqQuestionBlock(itemIdx, qItem, compact = true)
                              } else {
                                if (itemIdx == 0) {
                                  Text(
                                    text = "খ বিভাগ: বহুনির্বাচনী (${QuestionBuilderDefaults.toBanglaDigits(mcqList.size)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                  )
                                }
                                PreviewMcqQuestionBlock(itemIdx, qItem, showAnswerKey = false, compact = true)
                              }
                            }
                          }
                        }
                      }
                    } else {
                      if (cqList.isNotEmpty()) {
                        Text(
                          text = "ক বিভাগ: সৃজনশীল প্রশ্ন (পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(cqList.size * 10)})",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        cqList.forEachIndexed { idx, q ->
                          PreviewCqQuestionBlock(idx, q, compact = false)
                        }
                      }

                      if (mcqList.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                          text = "খ বিভাগ: বহুনির্বাচনী প্রশ্ন (পূর্ণমান: ${QuestionBuilderDefaults.toBanglaDigits(mcqList.size)})",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        mcqList.forEachIndexed { idx, q ->
                          PreviewMcqQuestionBlock(idx, q, showAnswerKey = false, compact = false)
                        }
                      }
                    }

                    if (showAnswerKey && mcqList.isNotEmpty()) {
                      HorizontalDivider(thickness = 1.5.dp, color = schoolColors.onPresentContainer)
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = schoolColors.presentContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, schoolColors.onPresentContainer.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("qb_preview_page2_answers"),
                      ) {
                        Column(
                          modifier = Modifier.fillMaxWidth().padding(12.dp),
                          verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Text(
                            text = "পৃষ্ঠা ২ (PDF): উত্তরমালা / উত্তরপত্র (${QuestionBuilderDefaults.toBanglaDigits(mcqList.size)}টি MCQ)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = schoolColors.onPresentContainer,
                          )
                          val rows = mcqList.chunked(3)
                          rows.forEachIndexed { rIdx, rowItems ->
                            Row(
                              modifier = Modifier.fillMaxWidth(),
                              horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                              rowItems.forEachIndexed { cIdx, q ->
                                val qNo = rIdx * 3 + cIdx + 1
                                Text(
                                  text = "${QuestionBuilderDefaults.toBanglaDigits(qNo)}. (${q.correctKey}) ${q.optionValue(q.correctKey)}",
                                  style = MaterialTheme.typography.labelSmall,
                                  fontWeight = FontWeight.SemiBold,
                                  modifier = Modifier.weight(1f),
                                  maxLines = 2,
                                  overflow = TextOverflow.Ellipsis,
                                )
                              }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      // BUILDER EDITOR WORKSPACE
      // Quick Action Toolbar
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val samples = QuestionBuilderDefaults.sampleForSubject(meta.subject)
              questions = questions + samples
              onFeedback("${meta.subject} বিষয়ের ${QuestionBuilderDefaults.toBanglaDigits(samples.size)}টি নমুনা প্রশ্ন যুক্ত হয়েছে।")
            },
            modifier = Modifier.testTag("qb_insert_sample_btn"),
          ) {
            Text("নমুনা প্রশ্ন")
          }
          Button(
            onClick = {
              val mcqs = questions.filter { it.type == QuestionType.MCQ }
              if (mcqs.isEmpty()) {
                onFeedback("লাইভ ক্লাসে পাঠানোর জন্য অন্তত ১টি বহুনির্বাচনী (MCQ) প্রশ্ন তৈরি করুন।")
              } else {
                onSaveLiveSession(
                  activeLiveSession.id.ifBlank { "primary_live_room" },
                  activeLiveSession.roomCode.ifBlank { "UDHS-2026" },
                  "${meta.className} — ${meta.subject}",
                  activeLiveSession.topic.ifBlank { "${meta.subject} লাইভ মূল্যায়ন" },
                  activeLiveSession.durationMinutes.coerceAtLeast(5L),
                  activeLiveSession.boardNote,
                  true,
                  QuestionJsonCodec.encodeQuestions(mcqs),
                )
                workspaceMode = "live"
              }
            },
            modifier = Modifier.testTag("qb_push_live_btn"),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("লাইভ ক্লাসে পাঠান")
          }
          OutlinedButton(
            onClick = {
              val mcqs = questions.filter { it.type == QuestionType.MCQ }
              if (mcqs.isEmpty()) {
                onFeedback("লাইভ কুইজে যোগ করার জন্য অন্তত ১টি MCQ প্রশ্ন প্রয়োজন।")
              } else {
                val existingLive = QuestionJsonCodec.decodeQuestions(activeLiveSession.questionsJson)
                val combined = (existingLive + mcqs).distinctBy { it.question.trim() }
                onSaveLiveSession(
                  activeLiveSession.id.ifBlank { "primary_live_room" },
                  activeLiveSession.roomCode.ifBlank { "UDHS-2026" },
                  activeLiveSession.subjectLine.ifBlank { "${meta.className} — ${meta.subject}" },
                  activeLiveSession.topic.ifBlank { "${meta.subject} লাইভ মূল্যায়ন" },
                  activeLiveSession.durationMinutes.coerceAtLeast(combined.size.toLong().coerceAtLeast(5L)),
                  activeLiveSession.boardNote,
                  true,
                  QuestionJsonCodec.encodeQuestions(combined),
                )
                onFeedback("লাইভ কুইজে নতুন ${QuestionBuilderDefaults.toBanglaDigits(mcqs.size)}টি MCQ যুক্ত হয়েছে (মোট ${QuestionBuilderDefaults.toBanglaDigits(combined.size)}টি)।")
              }
            },
            modifier = Modifier.testTag("qb_append_live_btn"),
          ) {
            Text("+ লাইভে যোগ")
          }
          OutlinedButton(
            onClick = {
              if (questions.isEmpty()) {
                onFeedback("সংরক্ষণের আগে অন্তত একটি প্রশ্ন যুক্ত করুন।")
              } else {
                onSaveQuestionPaper(
                  editingPaperId,
                  "${meta.examName} - ${meta.className} (${meta.subject})",
                  meta.className,
                  meta.subject,
                  meta.examName,
                  meta.fullMarks,
                  meta.time,
                  QuestionJsonCodec.encodePaperPayload(meta, questions),
                )
              }
            },
            enabled = !isBusy,
            modifier = Modifier.testTag("qb_save_cloud_btn"),
          ) {
            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("ক্লাউডে সংরক্ষণ")
          }
          OutlinedButton(
            onClick = { showClearConfirm = true },
          ) {
            Text("সব মুছুন", color = MaterialTheme.colorScheme.error)
          }
        }

        if (showClearConfirm) {
          Spacer(Modifier.height(8.dp))
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "সব প্রশ্ন মুছে ফেলতে চান?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Bold,
              )
              Row {
                TextButton(onClick = { showClearConfirm = false }) { Text("না") }
                Button(
                  onClick = {
                    questions = emptyList()
                    resetFormInputs()
                    showClearConfirm = false
                    onFeedback("সব প্রশ্ন মুছে ফেলা হয়েছে।")
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                  Text("হ্যাঁ, মুছুন")
                }
              }
            }
          }
        }
      }

      // 1. Exam Paper Metadata Card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("প্রশ্নপত্রের শিরোনাম ও তথ্য", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
              value = meta.institution,
              onValueChange = { meta = meta.copy(institution = it) },
              label = { Text("প্রতিষ্ঠানের নাম") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = meta.examName,
              onValueChange = { meta = meta.copy(examName = it) },
              label = { Text("পরীক্ষার নাম") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              QuestionBuilderDefaults.CLASSES.forEach { cls ->
                FilterChip(
                  selected = meta.className == cls,
                  onClick = { meta = meta.copy(className = cls) },
                  label = { Text(cls) },
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              QuestionBuilderDefaults.SUBJECTS.forEach { subj ->
                FilterChip(
                  selected = !isCustomSubject && meta.subject == subj,
                  onClick = {
                    isCustomSubject = false
                    meta = meta.copy(subject = subj)
                    autoSubject = subj
                  },
                  label = { Text(subj) },
                )
              }
              FilterChip(
                selected = isCustomSubject,
                onClick = { isCustomSubject = true },
                label = { Text("অন্যান্য") },
              )
            }
            if (isCustomSubject) {
              OutlinedTextField(
                value = customSubjectText,
                onValueChange = {
                  customSubjectText = it
                  meta = meta.copy(subject = it.ifBlank { "বিশেষ বিষয়" })
                },
                label = { Text("কাস্টম বিষয় লিখুন") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = meta.fullMarks,
                onValueChange = { meta = meta.copy(fullMarks = it) },
                label = { Text("পূর্ণমান") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = meta.time,
                onValueChange = { meta = meta.copy(time = it) },
                label = { Text("সময়") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            PaperLayoutControls(
              orientation = meta.orientation,
              paperColumns = meta.paperColumns,
              onOrientationChange = { meta = meta.copy(orientation = it) },
              onColumnsChange = { meta = meta.copy(paperColumns = it) },
              tagPrefix = "qb",
            )
          }
        }
      }

      // 2. 4 Question Creation Modes Card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = if (editingQuestionId != null) "প্রশ্ন সম্পাদনা করুন" else "নতুন প্রশ্ন তৈরি পদ্ধতি",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = creationMethod == "manual",
                onClick = { creationMethod = "manual" },
                label = { Text("লিখে তৈরি") },
                modifier = Modifier.testTag("qb_method_manual"),
              )
              FilterChip(
                selected = creationMethod == "image",
                onClick = { creationMethod = "image" },
                label = { Text("ছবি/স্ক্যান AI") },
                modifier = Modifier.testTag("qb_method_image"),
              )
              FilterChip(
                selected = creationMethod == "voice",
                onClick = { creationMethod = "voice" },
                label = { Text("মুখে বলে") },
                modifier = Modifier.testTag("qb_method_voice"),
              )
              FilterChip(
                selected = creationMethod == "auto",
                onClick = { creationMethod = "auto" },
                label = { Text("স্বয়ংক্রিয় AI") },
                modifier = Modifier.testTag("qb_method_auto"),
              )
            }

            if (aiQuestionGenState is UiState.Error) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("qb_ai_error_banner"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = aiQuestionGenState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = onClearAiState) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                  }
                }
              }
            }

            when (creationMethod) {
              "manual" -> {
                // Math & Chemistry Symbol Toolbar
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = "গাণিতিক ও রাসায়নিক প্রতীক (কার্সরে বসাতে ট্যাপ করুন):",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      QuestionBuilderDefaults.MATH_CHEM_SYMBOLS.forEach { sym ->
                        OutlinedButton(
                          onClick = { insertSymbolIntoActiveField(sym) },
                          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Text(sym, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = formType == QuestionType.CQ.raw,
                    onClick = {
                      formType = QuestionType.CQ.raw
                      focusedField = FocusedInputField.CQ_STIMULUS
                    },
                    label = { Text("সৃজনশীল (CQ)") },
                    modifier = Modifier.weight(1f),
                  )
                  FilterChip(
                    selected = formType == QuestionType.MCQ.raw,
                    onClick = {
                      formType = QuestionType.MCQ.raw
                      focusedField = FocusedInputField.MCQ_STEM
                    },
                    label = { Text("বহুনির্বাচনী (MCQ)") },
                    modifier = Modifier.weight(1f),
                  )
                }

                if (formType == QuestionType.CQ.raw) {
                  OutlinedTextField(
                    value = cqStimulus,
                    onValueChange = { cqStimulus = it },
                    label = { Text("উদ্দীপক (Stem) *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.CQ_STIMULUS },
                  )
                  OutlinedTextField(
                    value = cqPartK,
                    onValueChange = { cqPartK = it },
                    label = { Text("(ক) জ্ঞানমূলক (১ নম্বর) *") },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.CQ_K },
                  )
                  OutlinedTextField(
                    value = cqPartKh,
                    onValueChange = { cqPartKh = it },
                    label = { Text("(খ) অনুধাবনমূলক (২ নম্বর) *") },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.CQ_KH },
                  )
                  OutlinedTextField(
                    value = cqPartG,
                    onValueChange = { cqPartG = it },
                    label = { Text("(গ) প্রয়োগমূলক (৩ নম্বর) *") },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.CQ_G },
                  )
                  OutlinedTextField(
                    value = cqPartGh,
                    onValueChange = { cqPartGh = it },
                    label = { Text("(ঘ) উচ্চতর দক্ষতা (৪ নম্বর) *") },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.CQ_GH },
                  )
                  QuestionTableEditorSection(
                    enabled = includeQuestionTable,
                    onToggleEnabled = { includeQuestionTable = it },
                    headers = tableHeaders,
                    rows = tableRows,
                    onHeadersChange = { tableHeaders = it },
                    onRowsChange = { tableRows = it },
                  )
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingQuestionId != null) {
                      OutlinedButton(onClick = { resetFormInputs() }) { Text("বাতিল") }
                    }
                    Button(
                      onClick = {
                        if (cqStimulus.text.isBlank() || cqPartK.text.isBlank() || cqPartKh.text.isBlank() || cqPartG.text.isBlank() || cqPartGh.text.isBlank()) {
                          onFeedback("উদ্দীপক এবং ক, খ, গ, ঘ প্রতিটি প্রশ্ন পূরণ করুন।")
                          return@Button
                        }
                        val item = BuiltQuestion(
                          id = editingQuestionId ?: UUID.randomUUID().toString(),
                          type = QuestionType.CQ,
                          stimulus = cqStimulus.text.trim(),
                          parts = CqParts(
                            k = cqPartK.text.trim(),
                            kh = cqPartKh.text.trim(),
                            g = cqPartG.text.trim(),
                            gh = cqPartGh.text.trim(),
                          ),
                          table = currentBuiltTable(),
                        )
                        questions = if (editingQuestionId != null) {
                          questions.map { if (it.id == editingQuestionId) item else it }
                        } else {
                          questions + item
                        }
                        onFeedback(if (editingQuestionId != null) "সৃজনশীল প্রশ্ন আপডেট হয়েছে।" else "নতুন সৃজনশীল প্রশ্ন যুক্ত হয়েছে।")
                        resetFormInputs()
                      },
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_save_cq_btn"),
                    ) {
                      Text(if (editingQuestionId != null) "আপডেট করুন" else "সৃজনশীল প্রশ্ন যুক্ত করুন")
                    }
                  }
                } else {
                  OutlinedTextField(
                    value = mcqStem,
                    onValueChange = { mcqStem = it },
                    label = { Text("বহুনির্বাচনী প্রশ্ন *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.MCQ_STEM },
                  )
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                      value = mcqOptK,
                      onValueChange = { mcqOptK = it },
                      label = { Text("ক. বিকল্প *") },
                      modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.MCQ_K },
                    )
                    OutlinedTextField(
                      value = mcqOptKh,
                      onValueChange = { mcqOptKh = it },
                      label = { Text("খ. বিকল্প *") },
                      modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.MCQ_KH },
                    )
                  }
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                      value = mcqOptG,
                      onValueChange = { mcqOptG = it },
                      label = { Text("গ. বিকল্প *") },
                      modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.MCQ_G },
                    )
                    OutlinedTextField(
                      value = mcqOptGh,
                      onValueChange = { mcqOptGh = it },
                      label = { Text("ঘ. বিকল্প *") },
                      modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) focusedField = FocusedInputField.MCQ_GH },
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text("সঠিক:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    QuestionBuilderDefaults.MCQ_KEYS.forEach { key ->
                      FilterChip(
                        selected = mcqCorrect == key,
                        onClick = { mcqCorrect = key },
                        label = { Text(key) },
                      )
                    }
                  }
                  QuestionTableEditorSection(
                    enabled = includeQuestionTable,
                    onToggleEnabled = { includeQuestionTable = it },
                    headers = tableHeaders,
                    rows = tableRows,
                    onHeadersChange = { tableHeaders = it },
                    onRowsChange = { tableRows = it },
                  )
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingQuestionId != null) {
                      OutlinedButton(onClick = { resetFormInputs() }) { Text("বাতিল") }
                    }
                    Button(
                      onClick = {
                        if (mcqStem.text.isBlank() || mcqOptK.text.isBlank() || mcqOptKh.text.isBlank() || mcqOptG.text.isBlank() || mcqOptGh.text.isBlank()) {
                          onFeedback("প্রশ্ন ও ৪টি বিকল্প পূরণ করুন।")
                          return@Button
                        }
                        val item = BuiltQuestion(
                          id = editingQuestionId ?: UUID.randomUUID().toString(),
                          type = QuestionType.MCQ,
                          question = mcqStem.text.trim(),
                          optK = mcqOptK.text.trim(),
                          optKh = mcqOptKh.text.trim(),
                          optG = mcqOptG.text.trim(),
                          optGh = mcqOptGh.text.trim(),
                          correctKey = mcqCorrect,
                          table = currentBuiltTable(),
                        )
                        questions = if (editingQuestionId != null) {
                          questions.map { if (it.id == editingQuestionId) item else it }
                        } else {
                          questions + item
                        }
                        onFeedback(if (editingQuestionId != null) "বহুনির্বাচনী প্রশ্ন আপডেট হয়েছে।" else "নতুন বহুনির্বাচনী প্রশ্ন যুক্ত হয়েছে।")
                        resetFormInputs()
                      },
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_save_mcq_btn"),
                    ) {
                      Text(if (editingQuestionId != null) "আপডেট করুন" else "বহুনির্বাচনী প্রশ্ন যুক্ত করুন")
                    }
                  }
                }
              }

              "image" -> {
                Text(
                  text = "বইয়ের পৃষ্ঠা বা হাতের লেখা নোটের ছবি তুলে বা গ্যালারি থেকে আপলোড করলে Firebase AI প্রশ্ন তৈরি করবে।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val dir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
                      val file = File(dir, "qscan_${System.currentTimeMillis()}.jpg")
                      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                      pendingCameraUri = uri
                      cameraCaptureLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_camera_btn"),
                  ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ক্যামেরা", maxLines = 1)
                  }
                  OutlinedButton(
                    onClick = {
                      galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_gallery_btn"),
                  ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("গ্যালারি", maxLines = 1)
                  }
                }
                selectedImageUri?.let { uri ->
                  AsyncImage(
                    model = uri,
                    contentDescription = "আপলোডকৃত ছবি",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf("both" to "CQ ও MCQ", "cq" to "শুধু CQ", "mcq" to "শুধু MCQ").forEach { (k, lbl) ->
                    FilterChip(selected = imageTargetType == k, onClick = { imageTargetType = k }, label = { Text(lbl) })
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  ExamDifficulty.entries.forEach { d ->
                    FilterChip(selected = imageDifficulty == d, onClick = { imageDifficulty = d }, label = { Text(d.labelBn) })
                  }
                }
                Button(
                  onClick = {
                    val uri = selectedImageUri
                    if (uri == null) {
                      onFeedback("প্রথমে ক্যামেরা বা গ্যালারি থেকে একটি ছবি নির্বাচন করুন।")
                    } else {
                      onExtractAiFromImage(uri, meta.subject, meta.className, imageDifficulty, imageTargetType)
                    }
                  },
                  enabled = aiQuestionGenState !is UiState.Loading,
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qb_extract_image_btn"),
                ) {
                  if (aiQuestionGenState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("ছবি বিশ্লেষণ চলছে...")
                  } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ছবি থেকে প্রশ্ন তৈরি করুন")
                  }
                }
              }

              "auto" -> {
                val activeAutoSubject = if (isCustomSubject && customSubjectText.isNotBlank()) customSubjectText.trim() else autoSubject
                val typeLabelBn = when (autoType) {
                  "cq" -> "সৃজনশীল (CQ)"
                  "mcq" -> "বহুনির্বাচনী (MCQ)"
                  else -> "সৃজনশীল (CQ) ও বহুনির্বাচনী (MCQ) উভয়"
                }
                val topicPart = if (autoTopic.isNotBlank()) ", অধ্যায়/টপিক: '${autoTopic.trim()}'" else ""
                val builtGeminiPrompt =
                  "বাংলাদেশ জাতীয় শিক্ষাক্রম ও পাঠ্যপুস্তক বোর্ড (NCTB) কারিকুলাম অনুযায়ী ${meta.className} শ্রেণির '${activeAutoSubject}' বিষয়$topicPart এর উপর ${autoDifficulty.labelBn} মানের মোট ${QuestionBuilderDefaults.toBanglaDigits(autoCount)}টি $typeLabelBn প্রশ্ন ও সঠিক উত্তরপত্র বাংলায় তৈরি করে দিন।"

                Column(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = "বিষয়, অধ্যায় ও প্রশ্ন সংখ্যা নির্বাচন করে সরাসরি AI দিয়ে প্রশ্ন তৈরি করুন অথবা নিজের কাস্টম Gemini Prompt কপি করে ব্যবহার করুন:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    QuestionBuilderDefaults.SUBJECTS.forEach { s ->
                      FilterChip(
                        selected = !isCustomSubject && autoSubject == s,
                        onClick = {
                          autoSubject = s
                          meta = meta.copy(subject = s)
                          isCustomSubject = false
                        },
                        label = { Text(s) },
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    ExamDifficulty.entries.forEach { d ->
                      FilterChip(
                        selected = autoDifficulty == d,
                        onClick = { autoDifficulty = d },
                        label = { Text("${d.labelBn} মান") },
                      )
                    }
                  }
                  OutlinedTextField(
                    value = autoTopic,
                    onValueChange = { autoTopic = it },
                    label = { Text("অধ্যায় বা টপিক (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: বীজগাণিতিক রাশি, বল ও গতি...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("qb_auto_topic_input"),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    listOf("both" to "CQ + MCQ", "cq" to "শুধু CQ", "mcq" to "শুধু MCQ").forEach { (k, lbl) ->
                      FilterChip(
                        selected = autoType == k,
                        onClick = { autoType = k },
                        label = { Text(lbl) },
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("সংখ্যা:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    listOf(2, 3, 5, 10, 25, 30).forEach { c ->
                      FilterChip(
                        selected = autoCount == c,
                        onClick = { autoCount = c },
                        label = { Text("${QuestionBuilderDefaults.toBanglaDigits(c)}টি") },
                        modifier = Modifier.testTag("qb_auto_count_$c"),
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("বিন্যাস:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FilterChip(
                      selected = autoReplaceExisting,
                      onClick = { autoReplaceExisting = true },
                      label = { Text("নতুন সেট") },
                      modifier = Modifier.testTag("qb_auto_mode_replace"),
                    )
                    FilterChip(
                      selected = !autoReplaceExisting,
                      onClick = { autoReplaceExisting = false },
                      label = { Text("পূর্বের সাথে যোগ") },
                      modifier = Modifier.testTag("qb_auto_mode_append"),
                    )
                  }

                  // One-tap Page-Budget Presets matching MCQ 1-page (2/3 cols + Page 2 answer) and CQ Landscape 4p / Portrait 2p
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = "দ্রুত প্রিন্ট ও PDF প্রিসেট নির্বাচন করুন:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        FilterChip(
                          selected = autoType == "mcq" && meta.paperColumns == 2 && showAnswerKey,
                          onClick = {
                            autoType = "mcq"
                            if (autoCount < 25) autoCount = 25
                            meta = meta.copy(
                              orientation = PaperOrientation.PORTRAIT,
                              paperColumns = 2,
                              fullMarks = QuestionBuilderDefaults.toBanglaDigits(autoCount),
                            )
                            showAnswerKey = true
                          },
                          label = { Text("MCQ ১ পৃষ্ঠা (২ কলাম + উত্তর ২য় পৃষ্ঠা)") },
                          modifier = Modifier.testTag("qb_preset_mcq_2col"),
                        )
                        FilterChip(
                          selected = autoType == "mcq" && meta.paperColumns == 3 && showAnswerKey,
                          onClick = {
                            autoType = "mcq"
                            if (autoCount < 25) autoCount = 30
                            meta = meta.copy(
                              orientation = PaperOrientation.PORTRAIT,
                              paperColumns = 3,
                              fullMarks = QuestionBuilderDefaults.toBanglaDigits(autoCount),
                            )
                            showAnswerKey = true
                          },
                          label = { Text("MCQ ১ পৃষ্ঠা (৩ কলাম + উত্তর ২য় পৃষ্ঠা)") },
                          modifier = Modifier.testTag("qb_preset_mcq_3col"),
                        )
                        FilterChip(
                          selected = autoType == "cq" && meta.orientation == PaperOrientation.LANDSCAPE,
                          onClick = {
                            autoType = "cq"
                            if (autoCount > 10) autoCount = 8
                            meta = meta.copy(
                              orientation = PaperOrientation.LANDSCAPE,
                              paperColumns = 2,
                            )
                          },
                          label = { Text("CQ ল্যান্ডস্কেপ (মোট ≤৪ পৃষ্ঠা)") },
                          modifier = Modifier.testTag("qb_preset_cq_landscape_4p"),
                        )
                        FilterChip(
                          selected = autoType == "cq" && meta.orientation == PaperOrientation.PORTRAIT,
                          onClick = {
                            autoType = "cq"
                            if (autoCount > 10) autoCount = 6
                            meta = meta.copy(
                              orientation = PaperOrientation.PORTRAIT,
                              paperColumns = 2,
                            )
                          },
                          label = { Text("CQ পোর্ট্রেট (মোট ≤২ পৃষ্ঠা)") },
                          modifier = Modifier.testTag("qb_preset_cq_portrait_2p"),
                        )
                      }
                    }
                  }

                  val isGeneratingAuto = aiQuestionGenState is UiState.Loading || autoActionBusyLabel != null

                  Button(
                    onClick = {
                      autoActionBusyLabel = "Gemini AI ${QuestionBuilderDefaults.toBanglaDigits(autoCount)}টি প্রশ্ন তৈরি করছে..."
                      onGenerateAiWorkflow(
                        activeAutoSubject,
                        meta.className,
                        autoDifficulty,
                        autoType,
                        autoTopic,
                        autoCount,
                      ) { res ->
                        autoActionBusyLabel = null
                        res.onSuccess { generated ->
                          questions = if (autoReplaceExisting) generated else questions + generated
                        }
                      }
                    },
                    enabled = !isGeneratingAuto,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("qb_auto_generate_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    if (isGeneratingAuto) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                      )
                      Spacer(Modifier.width(8.dp))
                      Text(autoActionBusyLabel ?: "Gemini AI ${QuestionBuilderDefaults.toBanglaDigits(autoCount)}টি প্রশ্ন তৈরি করছে...")
                    } else {
                      Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("স্বয়ংক্রিয়ভাবে ${QuestionBuilderDefaults.toBanglaDigits(autoCount)}টি প্রশ্ন তৈরি করুন (Gemini)")
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Button(
                      onClick = {
                        val effectiveCols =
                          if (autoType == "mcq" && autoCount >= 20 && meta.paperColumns == 1) 2
                          else meta.paperColumns
                        val effectiveAnswerKey = if (autoType == "mcq") true else showAnswerKey
                        val effectiveMarks =
                          when (autoType) {
                            "mcq" -> QuestionBuilderDefaults.toBanglaDigits(autoCount)
                            "cq" -> QuestionBuilderDefaults.toBanglaDigits(autoCount * 10)
                            else -> meta.fullMarks
                          }
                        val targetMeta = meta.copy(
                          subject = activeAutoSubject,
                          paperColumns = effectiveCols,
                          fullMarks = effectiveMarks,
                        )
                        meta = targetMeta
                        showAnswerKey = effectiveAnswerKey
                        autoActionBusyLabel = "Gemini প্রশ্ন ও PDF তৈরি হচ্ছে..."
                        onGenerateAiWorkflow(
                          activeAutoSubject,
                          targetMeta.className,
                          autoDifficulty,
                          autoType,
                          autoTopic,
                          autoCount,
                        ) { res ->
                          autoActionBusyLabel = null
                          res.onSuccess { generated ->
                            val updatedQuestions = if (autoReplaceExisting) generated else questions + generated
                            questions = updatedQuestions
                            exportPaper(
                              isDocx = false,
                              targetMeta = targetMeta,
                              targetQuestions = updatedQuestions,
                              targetIncludeAns = effectiveAnswerKey,
                            )
                          }
                        }
                      },
                      enabled = !isGeneratingAuto,
                      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_auto_generate_pdf_btn"),
                      shape = RoundedCornerShape(12.dp),
                    ) {
                      Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Gemini → PDF ডাউনলোড", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                      onClick = {
                        val liveCount = if (autoType == "cq") 25 else autoCount
                        autoActionBusyLabel = "Gemini → লাইভ কুইজ তৈরি হচ্ছে..."
                        onGenerateAiWorkflow(
                          activeAutoSubject,
                          meta.className,
                          autoDifficulty,
                          "mcq",
                          autoTopic,
                          liveCount,
                        ) { res ->
                          autoActionBusyLabel = null
                          res.onSuccess { generated ->
                            val mcqs = generated.filter { it.type == QuestionType.MCQ }
                            if (mcqs.isEmpty()) {
                              onFeedback("সঠিক MCQ প্রশ্ন তৈরি হয়নি। আবার চেষ্টা করুন।")
                            } else {
                              questions = if (autoReplaceExisting) mcqs else questions + mcqs
                              val existingLive = QuestionJsonCodec.decodeQuestions(activeLiveSession.questionsJson)
                              val mergedLive =
                                if (autoReplaceExisting) mcqs
                                else (existingLive + mcqs).distinctBy { it.question.trim() }
                              val suggestedMins = mergedLive.size.toLong().coerceAtLeast(10L)
                              onSaveLiveSession(
                                activeLiveSession.id.ifBlank { "primary_live_room" },
                                activeLiveSession.roomCode.ifBlank { "UDHS-2026" },
                                "${meta.className} — $activeAutoSubject",
                                autoTopic.trim().ifBlank { "$activeAutoSubject লাইভ মূল্যায়ন" },
                                suggestedMins,
                                activeLiveSession.boardNote,
                                true,
                                QuestionJsonCodec.encodeQuestions(mergedLive),
                              )
                              workspaceMode = "live"
                              onFeedback("Gemini দিয়ে ${QuestionBuilderDefaults.toBanglaDigits(mcqs.size)}টি MCQ লাইভ কুইজে যোগ হয়েছে!")
                            }
                          }
                        }
                      },
                      enabled = !isGeneratingAuto,
                      colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                      modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_auto_generate_live_btn"),
                      shape = RoundedCornerShape(12.dp),
                    ) {
                      Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Gemini → লাইভ কুইজ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }

                  // Gemini Prompt Generator & External Browser Shortcut Card
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("qb_gemini_prompt_card"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = "Gemini Prompt তৈরি ও কপি করুন",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        text = builtGeminiPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        OutlinedButton(
                          onClick = {
                            clipboardManager.setText(AnnotatedString(builtGeminiPrompt))
                            onFeedback("Gemini প্রম্পট কপি হয়েছে।")
                          },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("qb_copy_gemini_prompt_btn"),
                          shape = RoundedCornerShape(10.dp),
                        ) {
                          Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("প্রম্পট কপি", maxLines = 1)
                        }
                        Button(
                          onClick = {
                            clipboardManager.setText(AnnotatedString(builtGeminiPrompt))
                            runCatching {
                              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com")))
                            }.onFailure {
                              onFeedback("ব্রাউজার ওপেন করা যায়নি।")
                            }
                          },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("open_gemini_web_btn"),
                          colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                          shape = RoundedCornerShape(10.dp),
                        ) {
                          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Gemini খুলুন", maxLines = 1)
                        }
                      }
                    }
                  }
                }
              }

              else -> {
                // Voice input (when "voice" selected)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  FilterChip(
                    selected = voiceLanguageTag == "bn-BD",
                    onClick = { voiceLanguageTag = "bn-BD" },
                    label = { Text("বাংলা (BD)") },
                  )
                  FilterChip(
                    selected = voiceLanguageTag == "en-US",
                    onClick = { voiceLanguageTag = "en-US" },
                    label = { Text("English") },
                  )
                  Spacer(Modifier.weight(1f))
                  Button(
                    onClick = {
                      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLanguageTag)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "প্রশ্ন বা উদ্দীপক বলুন...")
                      }
                      runCatching { voiceSpeechLauncher.launch(intent) }
                        .onFailure { onFeedback("এই ডিভাইসে ভয়েস ইনপুট সমর্থিত নয়।") }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_voice_start_btn"),
                  ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("বলা শুরু")
                  }
                }
                OutlinedTextField(
                  value = voiceTranscript,
                  onValueChange = { voiceTranscript = it },
                  label = { Text("মুখে বলা টেক্সট (সম্পাদনাযোগ্য)") },
                  minLines = 3,
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = {
                      if (voiceTranscript.isBlank()) {
                        onFeedback("প্রথমে মুখে বলে বা লিখে টেক্সট দিন।")
                      } else {
                        cqStimulus = TextFieldValue(voiceTranscript.trim(), TextRange(voiceTranscript.trim().length))
                        formType = QuestionType.CQ.raw
                        creationMethod = "manual"
                        focusedField = FocusedInputField.CQ_STIMULUS
                        onFeedback("ভয়েস টেক্সট সৃজনশীল উদ্দীপকে বসানো হয়েছে।")
                      }
                    },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("CQ উদ্দীপকে বসান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = {
                      if (voiceTranscript.isBlank()) {
                        onFeedback("প্রথমে মুখে বলে বা লিখে টেক্সট দিন।")
                      } else {
                        mcqStem = TextFieldValue(voiceTranscript.trim(), TextRange(voiceTranscript.trim().length))
                        formType = QuestionType.MCQ.raw
                        creationMethod = "manual"
                        focusedField = FocusedInputField.MCQ_STEM
                        onFeedback("ভয়েস টেক্সট বহুনির্বাচনী প্রশ্নে বসানো হয়েছে।")
                      }
                    },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("MCQ প্রশ্নে বসান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
      }

      // 3. Question Manager List (reorder, edit, delete)
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "তৈরিকৃত প্রশ্নসমূহ (${QuestionBuilderDefaults.toBanglaDigits(questions.size)})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            if (questions.isEmpty()) {
              Text(
                text = "এখনো কোনো প্রশ্ন যুক্ত করা হয়নি।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              questions.forEachIndexed { idx, q ->
                val isCq = q.type == QuestionType.CQ
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("#${QuestionBuilderDefaults.toBanglaDigits(idx + 1)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        StatusBadge(
                          text = q.type.labelBn,
                          containerColor = if (isCq) MaterialTheme.colorScheme.primaryContainer else schoolColors.presentContainer,
                          contentColor = if (isCq) MaterialTheme.colorScheme.onPrimaryContainer else schoolColors.onPresentContainer,
                        )
                        q.table?.let { tbl ->
                          StatusBadge(
                            text = "ছক (${QuestionBuilderDefaults.toBanglaDigits(tbl.headers.size)}×${QuestionBuilderDefaults.toBanglaDigits(tbl.rows.size)})",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                        }
                      }
                      Text(
                        text = if (isCq) q.stimulus else q.question,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Row {
                      IconButton(
                        onClick = {
                          if (idx > 0) {
                            val m = questions.toMutableList()
                            val tmp = m[idx - 1]
                            m[idx - 1] = m[idx]
                            m[idx] = tmp
                            questions = m
                          }
                        },
                        enabled = idx > 0,
                      ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = {
                          if (idx < questions.lastIndex) {
                            val m = questions.toMutableList()
                            val tmp = m[idx + 1]
                            m[idx + 1] = m[idx]
                            m[idx] = tmp
                            questions = m
                          }
                        },
                        enabled = idx < questions.lastIndex,
                      ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = {
                          editingQuestionId = q.id
                          creationMethod = "manual"
                          formType = q.type.raw
                          if (isCq) {
                            cqStimulus = TextFieldValue(q.stimulus)
                            cqPartK = TextFieldValue(q.parts.k)
                            cqPartKh = TextFieldValue(q.parts.kh)
                            cqPartG = TextFieldValue(q.parts.g)
                            cqPartGh = TextFieldValue(q.parts.gh)
                            focusedField = FocusedInputField.CQ_STIMULUS
                          } else {
                            mcqStem = TextFieldValue(q.question)
                            mcqOptK = TextFieldValue(q.optK)
                            mcqOptKh = TextFieldValue(q.optKh)
                            mcqOptG = TextFieldValue(q.optG)
                            mcqOptGh = TextFieldValue(q.optGh)
                            mcqCorrect = q.correctKey
                            focusedField = FocusedInputField.MCQ_STEM
                          }
                          val existingTbl = q.table
                          if (existingTbl != null) {
                            includeQuestionTable = true
                            tableHeaders = existingTbl.headers.ifEmpty { listOf("ক্রমিক", "বিষয় / উপাত্ত") }
                            tableRows = existingTbl.rows.ifEmpty { listOf(List(tableHeaders.size) { "" }) }
                          } else {
                            includeQuestionTable = false
                            tableHeaders = listOf("ক্রমিক", "বিষয় / উপাত্ত", "মান")
                            tableRows = listOf(listOf("১", "", ""), listOf("২", "", ""))
                          }
                        },
                      ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = {
                          if (editingQuestionId == q.id) resetFormInputs()
                          questions = questions.filterNot { it.id == q.id }
                        },
                      ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 4. Cloud Saved Question Papers
      val savedPapers = (savedQuestionPapersState as? UiState.Success)?.data.orEmpty()
      if (savedPapers.isNotEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "ক্লাউডে সংরক্ষিত প্রশ্নপত্র (${QuestionBuilderDefaults.toBanglaDigits(savedPapers.size)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              savedPapers.forEach { paper ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(paper.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text("${paper.schoolClass} • ${paper.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(
                      onClick = {
                        editingPaperId = paper.id
                        val (layoutSpec, loaded) = QuestionJsonCodec.decodePaperPayload(paper.questionsJson)
                        meta = QuestionPaperMeta(
                          institution = meta.institution,
                          className = paper.schoolClass,
                          subject = paper.subject,
                          examName = paper.examName,
                          fullMarks = paper.fullMarks,
                          time = paper.timeLabel,
                          orientation = layoutSpec?.orientation ?: meta.orientation,
                          paperColumns = layoutSpec?.paperColumns ?: meta.paperColumns,
                        )
                        if (loaded.isNotEmpty()) questions = loaded
                        onFeedback("সংরক্ষিত প্রশ্নপত্র লোড করা হয়েছে।")
                      },
                    ) {
                      Text("লোড")
                    }
                    IconButton(onClick = { onDeleteQuestionPaper(paper.id) }) {
                      Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  pendingExportResult?.let { exported ->
    ExportSuccessDialog(
      exported = exported,
      onOpenFile = { res ->
        pendingExportResult = null
        runCatching { context.startActivity(FileSaveHelper.openFileIntent(res)) }
          .onFailure { onFeedback("ফাইল খোলার জন্য উপযুক্ত অ্যাপ পাওয়া যায়নি।") }
      },
      onShareFile = { res ->
        pendingExportResult = null
        runCatching { context.startActivity(FileSaveHelper.shareFileIntent(res)) }
      },
      onSaveAs = { res ->
        saveAsLauncher.launch(res.fileName)
      },
      onDismiss = { pendingExportResult = null },
    )
  }
}

@Composable
private fun PreviewCqQuestionBlock(
  idx: Int,
  q: BuiltQuestion,
  compact: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = "${QuestionBuilderDefaults.toBanglaDigits(idx + 1)}। ${q.stimulus}",
      style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
    )
    q.table?.takeIf { it.isMeaningful() }?.let { tbl ->
      QuestionPreviewTable(table = tbl, compact = compact)
    }
    val subStyle = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    Text("   ক. ${q.parts.k}  [১]", style = subStyle)
    Text("   খ. ${q.parts.kh}  [২]", style = subStyle)
    Text("   গ. ${q.parts.g}  [৩]", style = subStyle)
    Text("   ঘ. ${q.parts.gh}  [৪]", style = subStyle)
  }
}

@Composable
private fun PreviewMcqQuestionBlock(
  idx: Int,
  q: BuiltQuestion,
  showAnswerKey: Boolean,
  compact: Boolean,
) {
  val schoolColors = LocalSchoolColors.current
  val optStyle = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(
      text = "${QuestionBuilderDefaults.toBanglaDigits(idx + 1)}। ${q.question}",
      style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
    q.table?.takeIf { it.isMeaningful() }?.let { tbl ->
      QuestionPreviewTable(table = tbl, compact = compact)
    }
    Row(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "ক. ${q.optK}",
        style = optStyle,
        fontWeight = if (showAnswerKey && q.correctKey == "ক") FontWeight.Bold else FontWeight.Normal,
        color = if (showAnswerKey && q.correctKey == "ক") schoolColors.onPresentContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "খ. ${q.optKh}",
        style = optStyle,
        fontWeight = if (showAnswerKey && q.correctKey == "খ") FontWeight.Bold else FontWeight.Normal,
        color = if (showAnswerKey && q.correctKey == "খ") schoolColors.onPresentContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
    }
    Row(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "গ. ${q.optG}",
        style = optStyle,
        fontWeight = if (showAnswerKey && q.correctKey == "গ") FontWeight.Bold else FontWeight.Normal,
        color = if (showAnswerKey && q.correctKey == "গ") schoolColors.onPresentContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "ঘ. ${q.optGh}",
        style = optStyle,
        fontWeight = if (showAnswerKey && q.correctKey == "ঘ") FontWeight.Bold else FontWeight.Normal,
        color = if (showAnswerKey && q.correctKey == "ঘ") schoolColors.onPresentContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
    }
    if (showAnswerKey) {
      Text(
        text = "সঠিক উত্তর: ${q.correctKey}",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = schoolColors.onPresentContainer,
      )
    }
  }
}
