package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChapterNote
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SchoolFormatters
import com.example.reports.PdfReportGenerator
import com.example.ui.UiState
import com.example.ui.components.DateSelectorField
import com.example.ui.components.StatusBadge
import com.example.util.MediaDocumentHelper
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AcademicTopicAiContext(
  val className: String,
  val subject: String,
  val headerTitle: String,
  val subtitle: String,
  val topicBody: String,
  val teacherOrMeta: String,
  val searchQuery: String,
)

@Composable
fun RoutineInstructionsEditDialog(
  initialText: String,
  isBusy: Boolean,
  onSave: (String) -> Unit,
  onResetDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  var editedText by rememberSaveable(initialText) { mutableStateOf(initialText) }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Text(
        text = "পরীক্ষার রুটিন নির্দেশিকা সম্পাদনা",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "প্রতিটি নির্দেশনা আলাদা লাইনে লিখুন। সংরক্ষণ করলে অ্যাপ, ড্যাশবোর্ড এবং রুটিন PDF-এ স্বয়ংক্রিয়ভাবে যুক্ত হবে।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = editedText,
          onValueChange = { editedText = it },
          label = { Text("বিশেষ নির্দেশাবলি (প্রতি লাইনে ১টি)") },
          minLines = 5,
          maxLines = 10,
          modifier = Modifier.fillMaxWidth().testTag("routine_instructions_input"),
        )
        TextButton(
          onClick = onResetDefault,
          enabled = !isBusy,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_routine_instructions_btn"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("ডিফল্ট নির্দেশিকায় ফিরিয়ে আনুন")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(editedText) },
        enabled = !isBusy,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("save_routine_instructions_btn"),
      ) {
        Text("সংরক্ষণ করুন")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isBusy,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text("বাতিল")
      }
    },
  )
}

@Composable
fun TopicAiAnswerDialog(
  topicContext: AcademicTopicAiContext,
  answerState: UiState<String>?,
  onRetry: () -> Unit,
  onDownloadPdf: (aiAnswer: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val aiAnswerText = (answerState as? UiState.Success)?.data.orEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = topicContext.headerTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = "${topicContext.className} • ${topicContext.subject}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    text = {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (answerState) {
          null, is UiState.Loading -> {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = "Gemini AI NCTB পাঠ্যবই ও বোর্ড সিলেবাস অনুযায়ী উত্তর ও ব্যাখ্যা তৈরি করছে...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          is UiState.Error -> {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = answerState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                FilledTonalButton(
                  onClick = onRetry,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("topic_ai_retry_btn"),
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("পুনরায় চেষ্টা করুন")
                }
              }
            }
          }
          is UiState.Success -> {
            SelectionContainer {
              Text(
                text = answerState.data,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = { onDownloadPdf(aiAnswerText) },
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("topic_ai_download_pdf_btn"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("PDF ডাউনলোড", maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              val query = "${topicContext.className} ${topicContext.subject} ${topicContext.searchQuery} NCTB Bangladesh"
              val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
              }
            },
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("topic_google_search_btn"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Google-এ খুঁজুন", maxLines = 1)
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("topic_ai_close_btn"),
      ) {
        Text("বন্ধ করুন")
      }
    },
  )
}

@Composable
fun ChapterNoteCard(
  note: ChapterNote,
  canEdit: Boolean,
  onDownloadPdf: () -> Unit,
  onSaveAttachment: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val previewBitmap =
    remember(note.attachmentMime, note.attachmentBase64) {
      if (note.attachmentMime.startsWith("image/") && note.attachmentBase64.isNotBlank()) {
        MediaDocumentHelper.decodeBase64ToBitmap(note.attachmentBase64)
      } else {
        null
      }
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("chapter_note_card_${note.id}"),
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusBadge(
              text = SchoolFormatters.formatClassLabel(note.schoolClass),
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            StatusBadge(
              text = note.subject,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (note.noteDate.isNotBlank()) {
              StatusBadge(
                text = note.noteDate,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
          Text(
            text = note.chapterTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (note.teacherName.isNotBlank()) {
            Text(
              text = "আপলোডকারী শিক্ষক: ${note.teacherName}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        if (canEdit) {
          IconButton(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_chapter_note_${note.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = stringResource(R.string.cd_edit_item),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_chapter_note_${note.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_delete_item),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      if (note.noteContent.isNotBlank()) {
        Text(
          text = note.noteContent,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (previewBitmap != null) {
        Image(
          bitmap = previewBitmap.asImageBitmap(),
          contentDescription = note.chapterTitle,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxWidth()
              .height(175.dp)
              .clip(RoundedCornerShape(10.dp)),
        )
      }

      if (note.attachmentName.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AttachFile,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "সংযুক্ত ফাইল: ${note.attachmentName}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onDownloadPdf,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("chapter_note_pdf_${note.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("নোট PDF", maxLines = 1)
        }
        if (note.attachmentBase64.isNotBlank()) {
          OutlinedButton(
            onClick = onSaveAttachment,
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("chapter_note_save_file_${note.id}"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("ফাইল সেভ / খুলুন", maxLines = 1)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterNoteFormSheet(
  initial: ChapterNote?,
  defaultClass: String,
  defaultSubject: String,
  isBusy: Boolean,
  onSubmit: (
    schoolClass: String,
    subject: String,
    noteDate: String,
    chapterTitle: String,
    noteContent: String,
    attachmentName: String,
    attachmentMime: String,
    attachmentBase64: String,
  ) -> Unit,
  onCancel: () -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var schoolClass by rememberSaveable {
    mutableStateOf(initial?.schoolClass ?: defaultClass.takeIf { it in SCHOOL_CLASSES } ?: "৬")
  }
  var subject by rememberSaveable {
    mutableStateOf(
      initial?.subject?.takeIf { it.isNotBlank() }
        ?: defaultSubject.takeIf { it != "all" && it.isNotBlank() }
        ?: SCHOOL_SUBJECTS.first().nameBn
    )
  }
  var noteDate by rememberSaveable {
    mutableStateOf(initial?.noteDate?.takeIf { it.isNotBlank() } ?: SchoolFormatters.todayIsoDate())
  }
  var chapterTitle by rememberSaveable { mutableStateOf(initial?.chapterTitle ?: "") }
  var noteContent by rememberSaveable { mutableStateOf(initial?.noteContent ?: "") }
  var attachmentName by rememberSaveable { mutableStateOf(initial?.attachmentName ?: "") }
  var attachmentMime by rememberSaveable { mutableStateOf(initial?.attachmentMime ?: "") }
  var attachmentBase64 by rememberSaveable { mutableStateOf(initial?.attachmentBase64 ?: "") }
  var isReadingAttachment by remember { mutableStateOf(false) }

  var classExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }

  fun handlePickedDocumentUri(uri: Uri) {
    scope.launch {
      isReadingAttachment = true
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            var displayName = "chapter_note_file"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
              if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                  displayName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                }
              }
            }
            if (mime.startsWith("image/")) {
              val compact = MediaDocumentHelper.decodeUriToGalleryBase64(context, uri)
                ?: throw IllegalArgumentException("ছবি প্রক্রিয়া করা যায়নি।")
              Triple(displayName, "image/jpeg", compact)
            } else {
              val bytes =
                context.contentResolver.openInputStream(uri)?.use { input ->
                  val out = ByteArrayOutputStream()
                  val buf = ByteArray(8192)
                  var total = 0
                  while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > 400_000) {
                      throw IllegalArgumentException(
                        "ফাইলের আকার সর্বোচ্চ ৪০০ KB হতে হবে (কম্প্রেসড PDF/ছবি নির্বাচন করুন)।"
                      )
                    }
                    out.write(buf, 0, read)
                  }
                  out.toByteArray()
                } ?: throw IllegalArgumentException("ফাইল পড়া যায়নি।")
              if (bytes.isEmpty()) throw IllegalArgumentException("খালি ফাইল সংযুক্ত করা যাবে না।")
              val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
              if (b64.length > 548_000) {
                throw IllegalArgumentException("ফাইলের আকার সীমার বেশি। সর্বোচ্চ ৪০০ KB ফাইল দিন।")
              }
              Triple(displayName, mime, b64)
            }
          }
        }
      isReadingAttachment = false
      result
        .onSuccess { (name, mime, b64) ->
          attachmentName = name
          attachmentMime = mime
          attachmentBase64 = b64
        }
        .onFailure { err ->
          onFeedback(err.localizedMessage ?: "ফাইল সংযুক্ত করা যায়নি।")
        }
    }
  }

  val documentPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        handlePickedDocumentUri(uri)
      }
    }

  val imagePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        handlePickedDocumentUri(uri)
      }
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Text(
        text = if (initial == null) "নতুন অধ্যায় নোট ও পাঠ সহায়িকা" else "অধ্যায় নোট সম্পাদনা",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ExposedDropdownMenuBox(
        expanded = classExpanded,
        onExpandedChange = { classExpanded = it },
        modifier = Modifier.weight(1f),
      ) {
        OutlinedTextField(
          value = SchoolFormatters.formatClassLabel(schoolClass),
          onValueChange = {},
          readOnly = true,
          label = { Text("শ্রেণি") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
          SCHOOL_CLASSES.forEach { cls ->
            DropdownMenuItem(
              text = { Text(SchoolFormatters.formatClassLabel(cls)) },
              onClick = {
                schoolClass = cls
                classExpanded = false
              },
            )
          }
        }
      }

      DateSelectorField(
        label = "তারিখ",
        dateIso = noteDate,
        onDateSelected = { noteDate = it },
        modifier = Modifier.weight(1f),
        testTag = "chapter_note_date_input",
      )
    }

    ExposedDropdownMenuBox(
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
    ) {
      OutlinedTextField(
        value = subject,
        onValueChange = { subject = it },
        label = { Text("বিষয়") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
        singleLine = true,
        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth().testTag("chapter_note_subject_input"),
      )
      ExposedDropdownMenu(expanded = subjectExpanded, onDismissRequest = { subjectExpanded = false }) {
        SCHOOL_SUBJECTS.forEach { sub ->
          DropdownMenuItem(
            text = { Text(sub.nameBn) },
            onClick = {
              subject = sub.nameBn
              subjectExpanded = false
            },
          )
        }
      }
    }

    OutlinedTextField(
      value = chapterTitle,
      onValueChange = { chapterTitle = it },
      label = { Text("অধ্যায় ও পাঠের শিরোনাম") },
      placeholder = { Text("যেমন: অধ্যায় ৩ — পদার্থের অবস্থা ও সৃজনশীল নোট") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("chapter_note_title_input"),
    )

    OutlinedTextField(
      value = noteContent,
      onValueChange = { noteContent = it },
      label = { Text("মূল নোট / সারসংক্ষেপ / প্রশ্নোত্তর") },
      placeholder = { Text("গুরুত্বপূর্ণ সূত্র, সংজ্ঞা বা সৃজনশীল উত্তর লিখুন...") },
      minLines = 4,
      maxLines = 8,
      modifier = Modifier.fillMaxWidth().testTag("chapter_note_content_input"),
    )

    Text(
      text = "ফাইল / ছবি সংযুক্তি (ঐচ্ছিক, সর্বোচ্চ ৪০০ KB)",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = {
          documentPickerLauncher.launch(
            arrayOf(
              "application/pdf",
              "application/msword",
              "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
              "text/plain",
              "image/*",
            )
          )
        },
        enabled = !isReadingAttachment && !isBusy,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_chapter_note_doc_btn"),
      ) {
        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("PDF / ফাইল", maxLines = 1)
      }
      OutlinedButton(
        onClick = {
          imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        enabled = !isReadingAttachment && !isBusy,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pick_chapter_note_image_btn"),
      ) {
        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("নোট ছবি", maxLines = 1)
      }
    }

    if (isReadingAttachment) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Text("ফাইল প্রক্রিয়া হচ্ছে...", style = MaterialTheme.typography.bodySmall)
      }
    } else if (attachmentName.isNotBlank()) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = attachmentName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              attachmentName = ""
              attachmentMime = ""
              attachmentBase64 = ""
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "সংযুক্তি সরান")
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onCancel,
        enabled = !isBusy,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          val cleanTitle = chapterTitle.trim()
          val cleanNote = noteContent.trim()
          if (cleanTitle.isBlank()) {
            onFeedback("অধ্যায় ও পাঠের শিরোনাম লিখুন।")
            return@Button
          }
          if (cleanNote.isBlank() && attachmentBase64.isBlank()) {
            onFeedback("নোটের বিবরণ লিখুন অথবা একটি PDF/ছবি সংযুক্ত করুন।")
            return@Button
          }
          onSubmit(
            schoolClass,
            subject.trim().ifBlank { SCHOOL_SUBJECTS.first().nameBn },
            noteDate.trim().ifBlank { SchoolFormatters.todayIsoDate() },
            cleanTitle,
            cleanNote,
            attachmentName,
            attachmentMime,
            attachmentBase64,
          )
        },
        enabled = !isBusy && !isReadingAttachment,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_chapter_note_btn"),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}
