package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SchoolFormatters
import com.example.data.StaffMember
import com.example.data.Student
import com.example.data.SubjectMarksSheet
import com.example.data.TeacherSubjectAssignment
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors

@Composable
internal fun MarksStudentCard(
  student: Student,
  cqStr: String,
  mcqStr: String,
  pracStr: String,
  maxTotal: Long,
  enabled: Boolean,
  onCqChange: (String) -> Unit,
  onMcqChange: (String) -> Unit,
  onPracChange: (String) -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val hasVal = cqStr.isNotBlank() || mcqStr.isNotBlank() || pracStr.isNotBlank()
  val totalVal =
    (cqStr.toLongOrNull() ?: 0L) +
      (mcqStr.toLongOrNull() ?: 0L) +
      (pracStr.toLongOrNull() ?: 0L)
  val invalid = totalVal > maxTotal
  val grade = if (hasVal) SchoolFormatters.gradeAndPointForSubject(totalVal, maxTotal).first else "-"

  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = Modifier.fillMaxWidth().testTag("marks_student_row_${student.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "রোল ${student.roll} • ${student.name}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        StatusBadge(
          text = if (hasVal) "মোট $totalVal/$maxTotal ($grade)" else "অপেক্ষমাণ",
          containerColor = when {
            invalid -> schoolColors.absentContainer
            hasVal && grade == "F" -> schoolColors.absentContainer
            hasVal -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
          },
          contentColor = when {
            invalid -> schoolColors.onAbsentContainer
            hasVal && grade == "F" -> schoolColors.onAbsentContainer
            hasVal -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MarksDigitField("CQ", cqStr, enabled, maxTotal, Modifier.weight(1f).testTag("cq_${student.id}"), onCqChange)
        MarksDigitField("MCQ", mcqStr, enabled, maxTotal, Modifier.weight(1f).testTag("mcq_${student.id}"), onMcqChange)
        MarksDigitField("ব্যব.", pracStr, enabled, maxTotal, Modifier.weight(1f).testTag("prac_${student.id}"), onPracChange)
      }
    }
  }
}

@Composable
internal fun MarksDigitField(
  label: String,
  value: String,
  enabled: Boolean,
  maxLimit: Long,
  modifier: Modifier = Modifier,
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = { raw ->
      val digits = raw.filter { it.isDigit() }.take(3)
      val num = digits.toLongOrNull()
      if (digits.isEmpty() || (num != null && num <= maxLimit)) onValueChange(digits)
    },
    enabled = enabled,
    label = { Text(label, maxLines = 1) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminMarksManagementSection(
  isBusy: Boolean,
  staffMembers: List<StaffMember>,
  assignments: List<TeacherSubjectAssignment>,
  sheets: List<SubjectMarksSheet>,
  onSaveAssignment: (String, String, String, String) -> Unit,
  onDeleteAssignment: (String) -> Unit,
  onToggleLock: (String, Boolean) -> Unit,
  onMergeSheetToResults: (SubjectMarksSheet, Boolean) -> Unit,
  onDeleteSheet: (String) -> Unit,
) {
  var expanded by rememberSaveable { mutableStateOf(false) }
  var assignEmail by rememberSaveable { mutableStateOf(staffMembers.firstOrNull()?.email.orEmpty()) }
  var assignName by rememberSaveable { mutableStateOf(staffMembers.firstOrNull()?.name.orEmpty()) }
  var assignClass by rememberSaveable { mutableStateOf(SCHOOL_CLASSES.first()) }
  var assignSubjectKey by rememberSaveable { mutableStateOf(SCHOOL_SUBJECTS.first().key) }
  var staffMenuOpen by remember { mutableStateOf(false) }
  var subjMenuOpen by remember { mutableStateOf(false) }

  LaunchedEffect(staffMembers) {
    if (assignEmail.isBlank() && staffMembers.isNotEmpty()) {
      assignEmail = staffMembers.first().email
      assignName = staffMembers.first().name
    }
  }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("admin_marks_panel"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = "প্রধান শিক্ষক প্যানেল: বিষয় বরাদ্দ ও সমন্বয় (${sheets.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
      }
      if (expanded) {
        HorizontalDivider()
        if (staffMembers.isNotEmpty()) {
          ExposedDropdownMenuBox(expanded = staffMenuOpen, onExpandedChange = { staffMenuOpen = it }) {
            OutlinedTextField(
              value = if (assignName.isNotBlank()) "$assignName ($assignEmail)" else assignEmail,
              onValueChange = {},
              readOnly = true,
              label = { Text("তালিকা থেকে শিক্ষক বাছুন") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = staffMenuOpen) },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = staffMenuOpen, onDismissRequest = { staffMenuOpen = false }) {
              staffMembers.forEach { m ->
                DropdownMenuItem(
                  text = { Text("${m.name} (${m.email})") },
                  onClick = {
                    assignEmail = m.email
                    assignName = m.name
                    staffMenuOpen = false
                  },
                )
              }
            }
          }
        }
        OutlinedTextField(value = assignEmail, onValueChange = { assignEmail = it }, label = { Text("শিক্ষকের Gmail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = assignName, onValueChange = { assignName = it }, label = { Text("শিক্ষকের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ClassFilterRow(selectedClass = assignClass, onSelectClass = { assignClass = it })
        ExposedDropdownMenuBox(expanded = subjMenuOpen, onExpandedChange = { subjMenuOpen = it }) {
          OutlinedTextField(
            value = SchoolFormatters.subjectNameForKey(assignSubjectKey),
            onValueChange = {},
            readOnly = true,
            label = { Text("বিষয়") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjMenuOpen) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = subjMenuOpen, onDismissRequest = { subjMenuOpen = false }) {
            SCHOOL_SUBJECTS.forEach { sub ->
              DropdownMenuItem(
                text = { Text(sub.nameBn) },
                onClick = {
                  assignSubjectKey = sub.key
                  subjMenuOpen = false
                },
              )
            }
          }
        }
        Button(
          onClick = { onSaveAssignment(assignEmail, assignName, assignClass, assignSubjectKey) },
          enabled = !isBusy && assignEmail.isNotBlank(),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("assign_teacher_subject_btn"),
        ) {
          Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("শিক্ষককে শ্রেণি ও বিষয় বরাদ্দ করুন")
        }
        assignments.forEach { a ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${a.teacherName.ifBlank { a.teacherEmail }} • ${SchoolFormatters.formatClassLabel(a.schoolClass)} • ${a.subjectName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            IconButton(onClick = { onDeleteAssignment(a.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
            }
          }
        }
        HorizontalDivider()
        Text("জমাকৃত বিষয়ভিত্তিক নম্বরপত্র (${sheets.size}টি)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        sheets.forEach { sh ->
          Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${sh.subjectName} • ${SchoolFormatters.formatClassLabel(sh.schoolClass)} (${sh.examType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text("শিক্ষক: ${sh.teacherName.ifBlank { sh.teacherEmail }} • ${sh.entryCount} জন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusBadge(
                  text = if (sh.locked) "লকড" else "খসড়া",
                  containerColor = if (sh.locked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                  contentColor = if (sh.locked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = { onToggleLock(sh.id, !sh.locked) },
                  enabled = !isBusy,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("toggle_lock_sheet_${sh.id}"),
                ) {
                  Icon(if (sh.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(if (sh.locked) "আনলক" else "লক", maxLines = 1)
                }
                FilledTonalButton(
                  onClick = { onMergeSheetToResults(sh, false) },
                  enabled = !isBusy,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("merge_draft_sheet_${sh.id}"),
                ) {
                  Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("খসড়া সমন্বয়", maxLines = 1)
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                  onClick = { onMergeSheetToResults(sh, true) },
                  enabled = !isBusy,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("merge_publish_sheet_${sh.id}"),
                ) {
                  Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("মূল ফলাফলে প্রকাশ করুন", maxLines = 1)
                }
                IconButton(onClick = { onDeleteSheet(sh.id) }, enabled = !isBusy, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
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
internal fun MarksActionButtons(
  isBusy: Boolean,
  isLockedForCaller: Boolean,
  entryCount: Int,
  hasOverLimit: Boolean,
  hasExistingSheet: Boolean,
  hasAnySheets: Boolean,
  onSaveDraft: () -> Unit,
  onRequestLock: () -> Unit,
  onExportPdf: () -> Unit,
  onExportCsv: () -> Unit,
  onExportBackupJson: () -> Unit,
  onImportBackupJson: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Button(
      onClick = onSaveDraft,
      enabled = !isBusy && !isLockedForCaller && entryCount > 0 && !hasOverLimit,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_subject_marks_draft_btn"),
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("খসড়া সংরক্ষণ ($entryCount জন)")
    }
    Button(
      onClick = onRequestLock,
      enabled = !isBusy && !isLockedForCaller && entryCount > 0 && !hasOverLimit,
      colors = ButtonDefaults.buttonColors(containerColor = schoolColors.present, contentColor = androidx.compose.ui.graphics.Color.White),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_lock_subject_marks_btn"),
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("সংরক্ষণ ও চূড়ান্ত লক করুন")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilledTonalButton(
        onClick = onExportPdf,
        enabled = entryCount > 0 || hasExistingSheet,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_subject_marks_pdf_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.PictureAsPdf, contentDescription = stringResource(R.string.cd_download_pdf), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("PDF", maxLines = 1)
      }
      OutlinedButton(
        onClick = onExportCsv,
        enabled = entryCount > 0 || hasExistingSheet,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_subject_marks_csv_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("CSV", maxLines = 1)
      }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = onExportBackupJson,
        enabled = hasAnySheets,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_subject_marks_json_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("JSON ব্যাকআপ", maxLines = 1)
      }
      OutlinedButton(
        onClick = onImportBackupJson,
        enabled = !isBusy,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_subject_marks_json_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("JSON রিস্টোর", maxLines = 1)
      }
    }
  }
}
