package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LiveQuizSession
import com.example.data.LiveQuizSubmission
import com.example.data.UserRole
import com.example.model.BuiltQuestion
import com.example.model.ExamDifficulty
import com.example.model.QuestionBuilderDefaults
import com.example.model.QuestionJsonCodec
import com.example.model.QuestionType
import com.example.model.StudentQuizAnswerBreakdown
import com.example.security.SchoolOfficialInfo
import com.example.ui.UiState
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun QuestionLiveQuizSection(
  userRole: UserRole,
  activeSession: LiveQuizSession,
  submissionsState: UiState<List<LiveQuizSubmission>>,
  isBusy: Boolean,
  editorQuestions: List<BuiltQuestion> = emptyList(),
  onGenerateLiveMcqs: (
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    topic: String,
    count: Int,
    onResult: (Result<List<BuiltQuestion>>) -> Unit,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSaveLiveSession: (
    sessionId: String?,
    roomCode: String,
    subjectLine: String,
    topic: String,
    durationMinutes: Long,
    boardNote: String,
    questions: List<BuiltQuestion>,
  ) -> Unit,
  onSubmitLiveAttempt: (
    sessionId: String,
    roomCode: String,
    studentName: String,
    roll: String,
    schoolClass: String,
    score: Long,
    total: Long,
    percentage: Long,
    grade: String,
    answersJson: String,
  ) -> Unit,
  onResetSubmissions: (String) -> Unit,
  onExportLiveDocx: (LiveQuizSession, List<BuiltQuestion>) -> Unit,
  onPrintLivePdf: (LiveQuizSession, List<BuiltQuestion>) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val isStaff = userRole.isStaff
  var liveRoleTab by rememberSaveable(isStaff) {
    mutableStateOf(if (isStaff) "teacher" else "student")
  }

  val sessionQuestions = remember(activeSession.questionsJson) {
    QuestionJsonCodec.decodeQuestions(activeSession.questionsJson)
      .ifEmpty { QuestionBuilderDefaults.defaultLiveQuizQuestions() }
  }

  var roomCodeInput by remember(activeSession.id, activeSession.roomCode) {
    mutableStateOf(activeSession.roomCode.ifBlank { "UDHS-2026" })
  }
  var subjectInput by remember(activeSession.id, activeSession.subjectLine) {
    mutableStateOf(activeSession.subjectLine.ifBlank { "৯ম শ্রেণি — গণিত ও বিজ্ঞান" })
  }
  var durationInput by remember(activeSession.id, activeSession.durationMinutes) {
    mutableStateOf(activeSession.durationMinutes.toString())
  }
  var topicInput by remember(activeSession.id, activeSession.topic) {
    mutableStateOf(activeSession.topic)
  }
  var boardNoteInput by remember(activeSession.id, activeSession.boardNote) {
    mutableStateOf(activeSession.boardNote)
  }
  var editableLiveQuestions by remember(activeSession.id, activeSession.questionsJson) {
    mutableStateOf(sessionQuestions)
  }

  // Room + role switcher header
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .background(MaterialTheme.colorScheme.error, CircleShape)
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "লাইভ রুম: ${roomCodeInput.ifBlank { "UDHS-2026" }}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusBadge(
          text = "● লাইভ সেশন চালু",
          containerColor = schoolColors.presentContainer,
          contentColor = schoolColors.onPresentContainer,
        )
      }

      if (isStaff) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = liveRoleTab == "teacher",
            onClick = { liveRoleTab = "teacher" },
            label = { Text("শিক্ষক কন্ট্রোল প্যানেল", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("live_role_teacher_tab"),
          )
          FilterChip(
            selected = liveRoleTab == "student",
            onClick = { liveRoleTab = "student" },
            label = { Text("শিক্ষার্থী লাইভ পরীক্ষা", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("live_role_student_tab"),
          )
        }
      }
    }
  }

  var isGeneratingLiveBatch by remember { mutableStateOf(false) }
  var liveAiError by remember { mutableStateOf<String?>(null) }
  val editorMcqs = remember(editorQuestions) {
    editorQuestions.filter { it.type == QuestionType.MCQ }.take(30)
  }

  if (isStaff && liveRoleTab == "teacher") {
    TeacherLiveControlPanel(
      activeSessionId = activeSession.id.ifBlank { "primary_live_room" },
      roomCode = roomCodeInput,
      subjectLine = subjectInput,
      durationText = durationInput,
      topic = topicInput,
      boardNote = boardNoteInput,
      liveQuestions = editableLiveQuestions,
      editorMcqCount = editorMcqs.size,
      isGeneratingBatch = isGeneratingLiveBatch,
      liveAiError = liveAiError,
      onDismissLiveAiError = { liveAiError = null },
      submissionsState = submissionsState,
      isBusy = isBusy,
      onRoomCodeChange = { roomCodeInput = it.uppercase() },
      onSubjectChange = { subjectInput = it },
      onDurationChange = { durationInput = it.filter(Char::isDigit).take(3) },
      onTopicChange = { topicInput = it },
      onBoardNoteChange = { boardNoteInput = it },
      onGenerateAiMcqBatch = { count ->
        isGeneratingLiveBatch = true
        liveAiError = null
        val parsedSubject = subjectInput.substringAfter("—", subjectInput).trim().ifBlank { "গণিত" }
        val parsedClass = subjectInput.substringBefore("—", "৯ম শ্রেণি").trim().ifBlank { "৯ম শ্রেণি" }
        onGenerateLiveMcqs(
          parsedSubject,
          parsedClass,
          ExamDifficulty.MEDIUM,
          topicInput,
          count,
        ) { result ->
          isGeneratingLiveBatch = false
          result
            .onSuccess { generated ->
              val mcqsOnly = generated.filter { it.type == QuestionType.MCQ }.take(count)
              if (mcqsOnly.isNotEmpty()) {
                editableLiveQuestions = mcqsOnly
                val minSuggested = count.toLong()
                val curMins = durationInput.toLongOrNull() ?: 10L
                val nextMins = if (curMins < minSuggested) minSuggested else curMins
                durationInput = nextMins.toString()
                onSaveLiveSession(
                  activeSession.id.ifBlank { "primary_live_room" },
                  roomCodeInput,
                  subjectInput,
                  topicInput,
                  nextMins,
                  boardNoteInput,
                  mcqsOnly,
                )
              } else {
                liveAiError = "সঠিক MCQ প্রশ্ন তৈরি হয়নি। আবার চেষ্টা করুন।"
              }
            }
            .onFailure { err ->
              liveAiError = err.localizedMessage ?: "AI দিয়ে MCQ প্রশ্ন তৈরি করা যায়নি।"
            }
        }
      },
      onImportFromEditorMcqs = {
        if (editorMcqs.isEmpty()) {
          onFeedback("প্রশ্নপত্র এডিটরে কোনো MCQ নেই।")
        } else {
          editableLiveQuestions = editorMcqs
          val curMins = durationInput.toLongOrNull() ?: 10L
          val nextMins = if (editorMcqs.size >= 25 && curMins < editorMcqs.size) editorMcqs.size.toLong() else curMins
          durationInput = nextMins.toString()
          onSaveLiveSession(
            activeSession.id.ifBlank { "primary_live_room" },
            roomCodeInput,
            subjectInput,
            topicInput,
            nextMins,
            boardNoteInput,
            editorMcqs,
          )
          onFeedback("প্রশ্নপত্র থেকে ${QuestionBuilderDefaults.toBanglaDigits(editorMcqs.size)}টি MCQ যুক্ত হয়েছে।")
        }
      },
      onClearAllQuestions = {
        editableLiveQuestions = emptyList()
      },
      onAddQuickMcq = { newQ ->
        val updated = editableLiveQuestions + newQ
        editableLiveQuestions = updated
        val mins = durationInput.toLongOrNull()?.coerceIn(1L, 180L) ?: 10L
        onSaveLiveSession(
          activeSession.id.ifBlank { "primary_live_room" },
          roomCodeInput,
          subjectInput,
          topicInput,
          mins,
          boardNoteInput,
          updated,
        )
      },
      onDeleteQuizQuestion = { id ->
        val updated = editableLiveQuestions.filterNot { it.id == id }
        editableLiveQuestions = updated
        val mins = durationInput.toLongOrNull()?.coerceIn(1L, 180L) ?: 10L
        onSaveLiveSession(
          activeSession.id.ifBlank { "primary_live_room" },
          roomCodeInput,
          subjectInput,
          topicInput,
          mins,
          boardNoteInput,
          updated,
        )
      },
      onPublishSession = {
        val mins = durationInput.toLongOrNull()?.coerceIn(1L, 180L) ?: 10L
        onSaveLiveSession(
          activeSession.id.ifBlank { "primary_live_room" },
          roomCodeInput,
          subjectInput,
          topicInput,
          mins,
          boardNoteInput,
          editableLiveQuestions,
        )
      },
      onResetSubmissions = { onResetSubmissions(activeSession.id.ifBlank { "primary_live_room" }) },
      onExportDocx = {
        val previewSession = activeSession.copy(
          roomCode = roomCodeInput,
          subjectLine = subjectInput,
          topic = topicInput,
          durationMinutes = durationInput.toLongOrNull() ?: 10L,
        )
        onExportLiveDocx(previewSession, editableLiveQuestions)
      },
      onPrintPdf = {
        val previewSession = activeSession.copy(
          roomCode = roomCodeInput,
          subjectLine = subjectInput,
          topic = topicInput,
          durationMinutes = durationInput.toLongOrNull() ?: 10L,
        )
        onPrintLivePdf(previewSession, editableLiveQuestions)
      },
    )
  } else {
    StudentLivePortalPanel(
      activeSession = activeSession,
      quizQuestions = editableLiveQuestions,
      isStaff = isStaff,
      onSwitchToLeaderboard = { liveRoleTab = "teacher" },
      onSubmitAttempt = { name, roll, cls, score, total, pct, grade, answersJson ->
        onSubmitLiveAttempt(
          activeSession.id.ifBlank { "primary_live_room" },
          activeSession.roomCode.ifBlank { "UDHS-2026" },
          name,
          roll,
          cls,
          score,
          total,
          pct,
          grade,
          answersJson,
        )
      },
      onFeedback = onFeedback,
    )
  }
}

@Composable
private fun TeacherLiveControlPanel(
  activeSessionId: String,
  roomCode: String,
  subjectLine: String,
  durationText: String,
  topic: String,
  boardNote: String,
  liveQuestions: List<BuiltQuestion>,
  editorMcqCount: Int,
  isGeneratingBatch: Boolean,
  liveAiError: String?,
  onDismissLiveAiError: () -> Unit,
  submissionsState: UiState<List<LiveQuizSubmission>>,
  isBusy: Boolean,
  onRoomCodeChange: (String) -> Unit,
  onSubjectChange: (String) -> Unit,
  onDurationChange: (String) -> Unit,
  onTopicChange: (String) -> Unit,
  onBoardNoteChange: (String) -> Unit,
  onGenerateAiMcqBatch: (Int) -> Unit,
  onImportFromEditorMcqs: () -> Unit,
  onClearAllQuestions: () -> Unit,
  onAddQuickMcq: (BuiltQuestion) -> Unit,
  onDeleteQuizQuestion: (String) -> Unit,
  onPublishSession: () -> Unit,
  onResetSubmissions: () -> Unit,
  onExportDocx: () -> Unit,
  onPrintPdf: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  var quickQText by remember { mutableStateOf("") }
  var quickOptK by remember { mutableStateOf("") }
  var quickOptKh by remember { mutableStateOf("") }
  var quickOptG by remember { mutableStateOf("") }
  var quickOptGh by remember { mutableStateOf("") }
  var quickCorrect by remember { mutableStateOf("ক") }
  var confirmReset by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Live session configuration + digital board
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "লাইভ ক্লাস ও মূল্যায়ন পরিচালনা",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = roomCode,
            onValueChange = onRoomCodeChange,
            label = { Text("রুম কোড") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("live_room_code_input"),
          )
          OutlinedTextField(
            value = durationText,
            onValueChange = onDurationChange,
            label = { Text("সময় (মিনিট)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(0.8f).testTag("live_duration_input"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("সময় সেট:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          listOf(10, 15, 25, 30).forEach { m ->
            FilterChip(
              selected = durationText == m.toString(),
              onClick = { onDurationChange(m.toString()) },
              label = { Text("${QuestionBuilderDefaults.toBanglaDigits(m)} মি.") },
              modifier = Modifier.testTag("live_dur_chip_$m"),
            )
          }
        }
        OutlinedTextField(
          value = subjectLine,
          onValueChange = onSubjectChange,
          label = { Text("শ্রেণি ও বিষয়") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = topic,
          onValueChange = onTopicChange,
          label = { Text("আজকের পাঠের শিরোনাম (Live Topic)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF0F172A),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "ডিজিটাল ক্লাস বোর্ড ও লাইভ লেকচার নোট",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFF34D399),
              fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
              value = boardNote,
              onValueChange = onBoardNoteChange,
              minLines = 3,
              placeholder = { Text("শিক্ষার্থীদের জন্য গুরুত্বপূর্ণ সূত্র বা নির্দেশনা লিখুন...", color = Color(0xFF94A3B8)) },
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFFD1FAE5),
                unfocusedTextColor = Color(0xFFD1FAE5),
                cursorColor = Color(0xFF34D399),
                focusedBorderColor = Color(0xFF34D399),
                unfocusedBorderColor = Color(0xFF475569),
              ),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        Button(
          onClick = onPublishSession,
          enabled = !isBusy,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("publish_live_session_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("লাইভ ক্লাস ও প্রশ্নপত্র ক্লাউডে প্রকাশ/আপডেট করুন")
        }
      }
    }

    // 2. Live Quiz Question Setup & Export
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "লাইভ ক্লাসের প্রশ্নপত্র (${QuestionBuilderDefaults.toBanglaDigits(liveQuestions.size)})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "শিক্ষার্থীরা লাইভ ক্লাসে যে প্রশ্নগুলোর উত্তর দেবে",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = onExportDocx,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("DOCX", style = MaterialTheme.typography.labelMedium)
            }
            Button(
              onClick = onPrintPdf,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF", style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        // Batch 25 / 30 MCQ AI Generator & Editor Import for Live Exam
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "বড় লাইভ পরীক্ষা তৈরি করুন (২৫ / ৩০টি MCQ — AI ও প্রশ্নপত্র থেকে)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            if (!liveAiError.isNullOrBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("live_ai_error_banner"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = liveAiError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = onDismissLiveAiError) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { onGenerateAiMcqBatch(25) },
                enabled = !isBusy && !isGeneratingBatch,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("live_generate_25_mcq_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                if (isGeneratingBatch) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                  Spacer(Modifier.width(6.dp))
                  Text("তৈরি হচ্ছে...", maxLines = 1)
                } else {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("+ ২৫টি MCQ (AI)", maxLines = 1)
                }
              }
              Button(
                onClick = { onGenerateAiMcqBatch(30) },
                enabled = !isBusy && !isGeneratingBatch,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("live_generate_30_mcq_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                if (isGeneratingBatch) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                  Spacer(Modifier.width(6.dp))
                  Text("তৈরি হচ্ছে...", maxLines = 1)
                } else {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("+ ৩০টি MCQ (AI)", maxLines = 1)
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onImportFromEditorMcqs,
                enabled = !isBusy && editorMcqCount > 0,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("live_import_editor_mcq_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text("প্রশ্নপত্র থেকে আনুন (${QuestionBuilderDefaults.toBanglaDigits(editorMcqCount)})", maxLines = 1)
              }
              if (liveQuestions.isNotEmpty()) {
                OutlinedButton(
                  onClick = onClearAllQuestions,
                  enabled = !isBusy && !isGeneratingBatch,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("live_clear_questions_btn"),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("সব মুছুন", color = MaterialTheme.colorScheme.error, maxLines = 1)
                }
              }
            }
          }
        }

        // Quick Add MCQ to Live Quiz
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "+ লাইভ ক্লাসের জন্য নতুন প্রশ্ন যোগ করুন",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            OutlinedTextField(
              value = quickQText,
              onValueChange = { quickQText = it },
              label = { Text("প্রশ্ন লিখুন...") },
              modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = quickOptK,
                onValueChange = { quickOptK = it },
                label = { Text("ক. অপশন") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = quickOptKh,
                onValueChange = { quickOptKh = it },
                label = { Text("খ. অপশন") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = quickOptG,
                onValueChange = { quickOptG = it },
                label = { Text("গ. অপশন") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = quickOptGh,
                onValueChange = { quickOptGh = it },
                label = { Text("ঘ. অপশন") },
                singleLine = true,
                modifier = Modifier.weight(1f),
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
                  selected = quickCorrect == key,
                  onClick = { quickCorrect = key },
                  label = { Text(key) },
                )
              }
            }
            Button(
              onClick = {
                if (quickQText.isNotBlank() && quickOptK.isNotBlank() && quickOptKh.isNotBlank() && quickOptG.isNotBlank() && quickOptGh.isNotBlank()) {
                  onAddQuickMcq(
                    BuiltQuestion(
                      id = "live-q-${UUID.randomUUID()}",
                      type = QuestionType.MCQ,
                      question = quickQText.trim(),
                      optK = quickOptK.trim(),
                      optKh = quickOptKh.trim(),
                      optG = quickOptG.trim(),
                      optGh = quickOptGh.trim(),
                      correctKey = quickCorrect,
                    )
                  )
                  quickQText = ""
                  quickOptK = ""
                  quickOptKh = ""
                  quickOptG = ""
                  quickOptGh = ""
                }
              },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("quick_add_live_mcq_btn"),
            ) {
              Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("লাইভ প্রশ্নে যুক্ত করুন")
            }
          }
        }

        liveQuestions.forEachIndexed { idx, q ->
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
                Text(
                  text = "${QuestionBuilderDefaults.toBanglaDigits(idx + 1)}। ${q.question}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "সঠিক উত্তর: ${q.correctKey}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              IconButton(onClick = { onDeleteQuizQuestion(q.id) }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "প্রশ্নটি মুছুন",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }

    // 3. Real-Time Student Attendance & Instant Results Leaderboard
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val subs = (submissionsState as? UiState.Success)?.data
          ?.filter { it.sessionId == activeSessionId || it.roomCode.equals(roomCode, ignoreCase = true) }
          .orEmpty()
        val avgPct = if (subs.isNotEmpty()) (subs.sumOf { it.percentage } / subs.size).toInt() else 0
        val maxScore = subs.maxOfOrNull { it.score } ?: 0L

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "সরাসরি উপস্থিতি ও তাৎক্ষণিক ফলাফল",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "মোট অংশগ্রহণ: ${QuestionBuilderDefaults.toBanglaDigits(subs.size)} জন",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (subs.isNotEmpty()) {
            TextButton(onClick = { confirmReset = !confirmReset }) {
              Text("রিসেট", color = MaterialTheme.colorScheme.error)
            }
          }
        }

        if (confirmReset) {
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
                text = "সব লাইভ ফলাফল মুছে ফেলতে চান?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Bold,
              )
              Row {
                TextButton(onClick = { confirmReset = false }) { Text("না") }
                Button(
                  onClick = {
                    confirmReset = false
                    onResetSubmissions()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                  Text("হ্যাঁ, মুছুন")
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StatSummaryBox(
            value = "${QuestionBuilderDefaults.toBanglaDigits(avgPct)}%",
            label = "গড় নম্বর",
            container = schoolColors.presentContainer,
            content = schoolColors.onPresentContainer,
            modifier = Modifier.weight(1f),
          )
          StatSummaryBox(
            value = QuestionBuilderDefaults.toBanglaDigits(maxScore.toInt()),
            label = "সর্বোচ্চ নম্বর",
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
          )
          StatSummaryBox(
            value = QuestionBuilderDefaults.toBanglaDigits(liveQuestions.size),
            label = "মোট প্রশ্ন",
            container = schoolColors.lateContainer,
            content = schoolColors.onLateContainer,
            modifier = Modifier.weight(1f),
          )
        }

        if (subs.isEmpty()) {
          Text(
            text = "এখনো কোনো শিক্ষার্থী লাইভ কুইজে উত্তর জমা দেয়নি।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          )
        } else {
          subs.forEachIndexed { idx, s ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(30.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = QuestionBuilderDefaults.toBanglaDigits(idx + 1),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = s.studentName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "রোল: ${s.roll} • ${s.schoolClass} শ্রেণি",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "${QuestionBuilderDefaults.toBanglaDigits(s.score.toInt())} / ${QuestionBuilderDefaults.toBanglaDigits(s.total.toInt())}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  StatusBadge(
                    text = "${s.grade} (${QuestionBuilderDefaults.toBanglaDigits(s.percentage.toInt())}%)",
                    containerColor = schoolColors.presentContainer,
                    contentColor = schoolColors.onPresentContainer,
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

@Composable
private fun StudentLivePortalPanel(
  activeSession: LiveQuizSession,
  quizQuestions: List<BuiltQuestion>,
  isStaff: Boolean,
  onSwitchToLeaderboard: () -> Unit,
  onSubmitAttempt: (
    studentName: String,
    roll: String,
    schoolClass: String,
    score: Long,
    total: Long,
    percentage: Long,
    grade: String,
    answersJson: String,
  ) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  var stage by rememberSaveable { mutableStateOf("join") } // "join" | "quiz" | "result"
  var joinRoomCode by remember(activeSession.roomCode) {
    mutableStateOf(activeSession.roomCode.ifBlank { "UDHS-2026" })
  }
  var studentName by rememberSaveable { mutableStateOf("") }
  var studentRoll by rememberSaveable { mutableStateOf("") }
  var studentClass by rememberSaveable { mutableStateOf("৯ম") }

  val selectedAnswers = remember { mutableStateMapOf<String, String>() }
  var remainingSeconds by remember { mutableIntStateOf((activeSession.durationMinutes.coerceAtLeast(1L) * 60L).toInt()) }

  var lastScore by remember { mutableIntStateOf(0) }
  var lastTotal by remember { mutableIntStateOf(0) }
  var lastPercentage by remember { mutableIntStateOf(0) }
  var lastGrade by remember { mutableStateOf("F") }
  var lastBreakdowns by remember { mutableStateOf<List<StudentQuizAnswerBreakdown>>(emptyList()) }

  fun finalizeSubmission() {
    val total = quizQuestions.size
    var score = 0
    val chosenMap = mutableMapOf<String, String>()
    val breakdowns = quizQuestions.mapIndexed { idx, q ->
      val chosen = selectedAnswers[q.id]
      if (chosen != null) chosenMap[q.id] = chosen
      val isCorrect = chosen == q.correctKey
      if (isCorrect) score++
      StudentQuizAnswerBreakdown(
        questionIndex = idx + 1,
        questionText = q.question,
        selectedKey = chosen,
        selectedOptionText = chosen?.let { q.optionValue(it) }.orEmpty(),
        correctKey = q.correctKey,
        correctOptionText = q.optionValue(q.correctKey),
        isCorrect = isCorrect,
      )
    }
    val pct = if (total > 0) ((score * 100.0) / total).toInt() else 0
    val grade = QuestionBuilderDefaults.calculateLiveQuizGrade(pct)
    lastScore = score
    lastTotal = total
    lastPercentage = pct
    lastGrade = grade
    lastBreakdowns = breakdowns
    stage = "result"

    onSubmitAttempt(
      studentName.trim(),
      studentRoll.trim(),
      studentClass,
      score.toLong(),
      total.toLong(),
      pct.toLong(),
      grade,
      QuestionJsonCodec.encodeAnswersMap(chosenMap),
    )
  }

  LaunchedEffect(stage) {
    if (stage == "quiz") {
      while (remainingSeconds > 0 && stage == "quiz") {
        delay(1000L)
        remainingSeconds -= 1
      }
      if (stage == "quiz" && remainingSeconds <= 0) {
        finalizeSubmission()
      }
    }
  }

  when (stage) {
    "join" -> {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
              Text(
                text = "লাইভ ক্লাস ও তাৎক্ষণিক পরীক্ষায় যোগ দিন",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "সঠিক রুম কোড ও তোমার পরিচিতি দিয়ে শুরু করো",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          OutlinedTextField(
            value = joinRoomCode,
            onValueChange = { joinRoomCode = it.uppercase() },
            label = { Text("ক্লাস রুম কোড *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("student_join_room_input"),
          )
          OutlinedTextField(
            value = studentName,
            onValueChange = { studentName = it },
            label = { Text("শিক্ষার্থীর পূর্ণ নাম *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("student_join_name_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = studentRoll,
              onValueChange = { studentRoll = it },
              label = { Text("রোল নম্বর *") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("student_join_roll_input"),
            )
            OutlinedTextField(
              value = studentClass,
              onValueChange = { studentClass = it },
              label = { Text("শ্রেণি (৬ষ্ঠ–১০ম)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Button(
            onClick = {
              val expected = activeSession.roomCode.ifBlank { "UDHS-2026" }
              when {
                !joinRoomCode.trim().equals(expected, ignoreCase = true) ->
                  onFeedback("ভুল রুম কোড! সঠিক কোড: $expected")
                studentName.isBlank() || studentRoll.isBlank() ->
                  onFeedback("শিক্ষার্থীর নাম ও রোল নম্বর লিখুন।")
                quizQuestions.isEmpty() ->
                  onFeedback("শিক্ষক এখনো লাইভ ক্লাসে কোনো প্রশ্ন যুক্ত করেননি।")
                else -> {
                  selectedAnswers.clear()
                  remainingSeconds = (activeSession.durationMinutes.coerceAtLeast(1L) * 60L).toInt()
                  stage = "quiz"
                }
              }
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("student_join_live_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("লাইভ ক্লাসে যোগ দিন")
          }
        }
      }
    }

    "quiz" -> {
      val mins = remainingSeconds / 60
      val secs = remainingSeconds % 60
      val timerText = "${QuestionBuilderDefaults.toBanglaDigits(mins.toString().padStart(2, '0'))}:${QuestionBuilderDefaults.toBanglaDigits(secs.toString().padStart(2, '0'))}"

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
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
                Text(
                  text = activeSession.topic,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${SchoolOfficialInfo.NAME_BN} • ${activeSession.subjectLine}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              TextButton(onClick = { stage = "join" }) {
                Text("প্রস্থান", color = MaterialTheme.colorScheme.error)
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusBadge(
                text = "$studentName (রোল: $studentRoll)",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(50),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "সময়: $timerText",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }

            val answeredCount = quizQuestions.count { selectedAnswers[it.id] != null }
            val progressFraction = if (quizQuestions.isEmpty()) 0f else answeredCount.toFloat() / quizQuestions.size.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "উত্তর: ${QuestionBuilderDefaults.toBanglaDigits(answeredCount)} / মোট ${QuestionBuilderDefaults.toBanglaDigits(quizQuestions.size)}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "${QuestionBuilderDefaults.toBanglaDigits((progressFraction * 100).toInt())}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
              )
            }

            if (activeSession.boardNote.isNotBlank()) {
              Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "লাইভ ডিজিটাল বোর্ড",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF34D399),
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = activeSession.boardNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1FAE5),
                  )
                }
              }
            }
          }
        }

        quizQuestions.forEachIndexed { idx, q ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "${QuestionBuilderDefaults.toBanglaDigits(idx + 1)}। ${q.question}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              QuestionBuilderDefaults.MCQ_KEYS.forEach { key ->
                val isSelected = selectedAnswers[q.id] == key
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                  border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  ),
                  modifier = Modifier.fillMaxWidth().clickable { selectedAnswers[q.id] = key },
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    RadioButton(
                      selected = isSelected,
                      onClick = { selectedAnswers[q.id] = key },
                    )
                    Text(
                      text = "$key. ${q.optionValue(key)}",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                  }
                }
              }
            }
          }
        }

        Button(
          onClick = { finalizeSubmission() },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("submit_live_quiz_btn"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          val answeredTotal = quizQuestions.count { selectedAnswers[it.id] != null }
          Text("উত্তরপত্র জমা দিন (${QuestionBuilderDefaults.toBanglaDigits(answeredTotal)}/${QuestionBuilderDefaults.toBanglaDigits(quizQuestions.size)})")
        }
      }
    }

    else -> {
      // Instant result portal
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().testTag("student_instant_result_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            StatusBadge(
              text = "🎉 তাৎক্ষণিক ফলাফল প্রকাশিত হয়েছে",
              containerColor = schoolColors.presentContainer,
              contentColor = schoolColors.onPresentContainer,
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = studentName,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "রোল: $studentRoll • $studentClass শ্রেণি • ${SchoolOfficialInfo.NAME_BN}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StatSummaryBox(
              value = "${QuestionBuilderDefaults.toBanglaDigits(lastScore)} / ${QuestionBuilderDefaults.toBanglaDigits(lastTotal)}",
              label = "প্রাপ্ত নম্বর",
              container = schoolColors.presentContainer,
              content = schoolColors.onPresentContainer,
              modifier = Modifier.weight(1f),
            )
            StatSummaryBox(
              value = "${QuestionBuilderDefaults.toBanglaDigits(lastPercentage)}%",
              label = "শতকরা হার",
              container = MaterialTheme.colorScheme.primaryContainer,
              content = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f),
            )
            StatSummaryBox(
              value = lastGrade,
              label = "গ্রেড",
              container = schoolColors.lateContainer,
              content = schoolColors.onLateContainer,
              modifier = Modifier.weight(1f),
            )
          }

          HorizontalDivider()
          Text(
            text = "উত্তরপত্রের বিস্তারিত বিশ্লেষণ",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )

          lastBreakdowns.forEach { b ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (b.isCorrect) schoolColors.presentContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "${QuestionBuilderDefaults.toBanglaDigits(b.questionIndex)}। ${b.questionText}",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (b.selectedKey != null) "তোমার উত্তর: ${b.selectedKey}. ${b.selectedOptionText}" else "তোমার উত্তর: উত্তর দেওয়া হয়নি",
                  style = MaterialTheme.typography.bodySmall,
                  color = if (b.isCorrect) schoolColors.onPresentContainer else MaterialTheme.colorScheme.error,
                )
                Text(
                  text = "সঠিক উত্তর: ${b.correctKey}. ${b.correctOptionText}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = schoolColors.onPresentContainer,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                selectedAnswers.clear()
                remainingSeconds = (activeSession.durationMinutes.coerceAtLeast(1L) * 60L).toInt()
                stage = "quiz"
              },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("পুনরায় পরীক্ষা", maxLines = 1)
            }
            if (isStaff) {
              Button(
                onClick = onSwitchToLeaderboard,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("মেধাতালিকা", maxLines = 1)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatSummaryBox(
  value: String,
  label: String,
  container: Color,
  content: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = container,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = content,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = content,
      )
    }
  }
}
