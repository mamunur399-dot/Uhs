package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ClassPromotionLog
import com.example.data.GUARDIAN_RELATIONS
import com.example.data.SCHOOL_CLASSES
import com.example.data.SSC_CANDIDATE_2027_CLASS
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.ui.UiState
import com.example.ui.components.CallGuardianIconButton
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UiStateSection
import com.example.ui.components.WebsitePhotoPickerDialog
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
  studentsState: UiState<List<Student>>,
  isBusy: Boolean,
  canEdit: Boolean = true,
  canViewPhone: Boolean = false,
  onAddStudent: (
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    existing: List<Student>,
    photoBase64: String,
    photoUrl: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onUpdateStudent: (
    studentId: String,
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    existing: List<Student>,
    photoBase64: String,
    photoUrl: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onSync2026Roster: (List<Student>) -> Unit,
  promotionHistory: List<ClassPromotionLog> = emptyList(),
  canRollbackPromotion: Boolean = false,
  lastPromotionSummary: String = "",
  onPromoteClasses: (includeClass8To9: Boolean, onSuccess: () -> Unit) -> Unit = { _, _ -> },
  onRollbackPromotion: (onSuccess: () -> Unit) -> Unit = { _ -> },
  onOpenMeritRollPromotion: () -> Unit = {},
  onFeedback: (String) -> Unit = {},
) {
  var selectedClass by rememberSaveable { mutableStateOf("all") }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showAddSheet by rememberSaveable { mutableStateOf(false) }
  var studentToEdit by remember { mutableStateOf<Student?>(null) }
  var studentToDelete by remember { mutableStateOf<Student?>(null) }
  var showPromotionDialog by rememberSaveable { mutableStateOf(false) }
  var includeClass8To9 by rememberSaveable { mutableStateOf(true) }
  var showRollbackDialog by rememberSaveable { mutableStateOf(false) }

  val currentStudents = (studentsState as? UiState.Success)?.data ?: emptyList()

  Scaffold(
    floatingActionButton = {
      if (canEdit) {
        FloatingActionButton(
          onClick = { showAddSheet = true },
          modifier = Modifier.testTag("add_student_fab"),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.cd_add_student),
          )
        }
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "শিক্ষার্থী তালিকা (${currentStudents.size})",
              style = MaterialTheme.typography.titleLarge,
            )
            if (canEdit) {
              IconButton(
                onClick = { onSync2026Roster(currentStudents) },
                enabled = !isBusy,
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("sync_roster_2026_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Sync,
                  contentDescription = stringResource(R.string.cd_sync_roster),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
          if (!canEdit) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "শুধুমাত্র দেখার অনুমতি: শুধু প্রধান শিক্ষক শিক্ষার্থীর তথ্য সম্পাদনা করতে পারবেন।",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
          ClassFilterRow(
            selectedClass = selectedClass,
            onSelectClass = { selectedClass = it },
            includeAll = true,
          )
          if (canEdit) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = { showPromotionDialog = true },
                enabled = !isBusy && currentStudents.isNotEmpty(),
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("open_class_promotion_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("বার্ষিক রেজাল্টের পর শ্রেণি পরিবর্তন", maxLines = 1)
              }
              if (canRollbackPromotion) {
                OutlinedButton(
                  onClick = { showRollbackDialog = true },
                  enabled = !isBusy,
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("rollback_class_promotion_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.History, contentDescription = "পূর্বের শ্রেণিতে ফেরান", modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("পূর্বাবস্থা", maxLines = 1)
                }
              }
            }
          }
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("নাম বা রোল দিয়ে খুঁজুন") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("student_search_input"),
          )
        }
      }

      UiStateSection(
        state = studentsState,
        modifier = Modifier.weight(1f),
      ) { students ->
        val filtered =
          remember(students, selectedClass, searchQuery) {
            val q = searchQuery.trim().lowercase()
            students
              .filter { st ->
                (selectedClass == "all" || st.schoolClass == selectedClass) &&
                  (q.isEmpty() ||
                    ("${st.name} ${st.roll}" + if (canViewPhone) " ${st.phone}" else "")
                      .lowercase()
                      .contains(q))
              }
              .sortedWith(
                compareBy(
                  { SCHOOL_CLASSES.indexOf(it.schoolClass) },
                  { it.roll.toIntOrNull() ?: Int.MAX_VALUE },
                  { it.roll },
                )
              )
          }

        if (filtered.isEmpty()) {
          Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Rounded.Groups,
              title = "শিক্ষার্থী পাওয়া যায়নি",
              subtitle =
                if (canEdit) "নিচের + বাটনে ট্যাপ করে নতুন শিক্ষার্থী যোগ করুন।"
                else "এই শ্রেণিতে এখনও কোনো শিক্ষার্থী যুক্ত হয়নি।",
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(filtered, key = { it.id }) { student ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val photoBmp: Bitmap? = remember(student.photoBase64) {
                    MediaDocumentHelper.decodeBase64ToBitmap(student.photoBase64)
                  }
                  if (photoBmp != null || student.photoUrl.isNotBlank()) {
                    Box(
                      modifier =
                        Modifier.size(46.dp)
                          .clip(RoundedCornerShape(12.dp))
                          .background(MaterialTheme.colorScheme.primaryContainer),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (photoBmp != null) {
                        Image(
                          bitmap = photoBmp.asImageBitmap(),
                          contentDescription = student.name,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )
                      } else {
                        AsyncImage(
                          model = student.photoUrl,
                          contentDescription = student.name,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )
                      }
                    }
                    Spacer(Modifier.width(8.dp))
                  }

                  Box(
                    modifier =
                      Modifier.widthIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text = SchoolFormatters.formatClassShortLabel(student.schoolClass),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                      )
                      Text(
                        text = student.roll,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                      )
                    }
                  }

                  Spacer(Modifier.width(12.dp))

                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = student.name,
                      style = MaterialTheme.typography.titleMedium,
                    )
                    if (student.father.isNotBlank() || student.guardian.isNotBlank()) {
                      Text(
                        text = "অভিভাবক: ${student.guardian.ifBlank { student.father }} (${student.relation})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (student.admissionDate.isNotBlank()) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Rounded.CalendarMonth,
                          contentDescription = null,
                          modifier = Modifier.size(14.dp),
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = "ভর্তির তারিখ: ${student.admissionDate}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    if (canViewPhone && student.phone.isNotBlank()) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Rounded.Phone,
                          contentDescription = null,
                          modifier = Modifier.size(14.dp),
                          tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = student.phone,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }

                  if (canViewPhone) {
                    CallGuardianIconButton(
                      phone = student.phone,
                      modifier = Modifier.testTag("call_student_${student.id}"),
                    )
                  }

                  if (canEdit) {
                    IconButton(
                      onClick = { studentToEdit = student },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_student_${student.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_student),
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }

                    IconButton(
                      onClick = { studentToDelete = student },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_student_${student.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_student),
                        tint = MaterialTheme.colorScheme.error,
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

  if (canEdit && showAddSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showAddSheet = false },
      sheetState = sheetState,
    ) {
      StudentFormSheet(
        initialStudent = null,
        isBusy = isBusy,
        onFeedback = onFeedback,
        onSubmit = { cls, roll, name, admissionDate, guardian, phone, relation, father, photoB64, photoUrl ->
          onAddStudent(
            cls,
            roll,
            name,
            admissionDate,
            guardian,
            phone,
            relation,
            father,
            currentStudents,
            photoB64,
            photoUrl,
          ) {
            showAddSheet = false
          }
        },
        onCancel = { showAddSheet = false },
      )
    }
  }

  if (canEdit) {
    studentToEdit?.let { editing ->
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { studentToEdit = null },
        sheetState = sheetState,
      ) {
        StudentFormSheet(
          initialStudent = editing,
          isBusy = isBusy,
          onFeedback = onFeedback,
          onSubmit = { cls, roll, name, admissionDate, guardian, phone, relation, father, photoB64, photoUrl ->
            onUpdateStudent(
              editing.id,
              cls,
              roll,
              name,
              admissionDate,
              guardian,
              phone,
              relation,
              father,
              currentStudents,
              photoB64,
              photoUrl,
            ) {
              studentToEdit = null
            }
          },
          onCancel = { studentToEdit = null },
        )
      }
    }

    studentToDelete?.let { target ->
      AlertDialog(
        onDismissRequest = { studentToDelete = null },
        title = { Text("শিক্ষার্থী মুছে ফেলবেন?") },
        text = { Text("${target.name} (${SchoolFormatters.formatClassLabel(target.schoolClass)}, রোল ${target.roll})-কে তালিকা থেকে মুছে ফেলতে চান?") },
        confirmButton = {
          TextButton(
            onClick = {
              onDeleteStudent(target.id)
              studentToDelete = null
            }
          ) {
            Text("মুছুন", color = MaterialTheme.colorScheme.error)
          }
        },
        dismissButton = {
          TextButton(onClick = { studentToDelete = null }) { Text("বাতিল") }
        },
      )
    }

    if (showPromotionDialog) {
      val c10 = currentStudents.count { it.schoolClass == "১০" }
      val c9 = currentStudents.count { it.schoolClass == "৯" }
      val c8 = currentStudents.count { it.schoolClass == "৮" }
      val c7 = currentStudents.count { it.schoolClass == "৭" }
      val c6 = currentStudents.count { it.schoolClass == "৬" }
      val totalToMove = c10 + c9 + (if (includeClass8To9) c8 else 0) + c7 + c6
      AlertDialog(
        onDismissRequest = { if (!isBusy) showPromotionDialog = false },
        title = { Text("বার্ষিক পরীক্ষার পর শ্রেণি পরিবর্তন") },
        text = {
          Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "নিচের ক্রমানুসারে সকল শিক্ষার্থীর শ্রেণি একযোগে হালনাগাদ হবে:",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text("• শ্রেণি ১০ ($c10 জন) → $SSC_CANDIDATE_2027_CLASS", style = MaterialTheme.typography.bodySmall)
            Text("• শ্রেণি ৯ ($c9 জন) → শ্রেণি ১০", style = MaterialTheme.typography.bodySmall)
            if (includeClass8To9) {
              Text("• শ্রেণি ৮ ($c8 জন) → শ্রেণি ৯", style = MaterialTheme.typography.bodySmall)
            }
            Text("• শ্রেণি ৭ ($c7 জন) → শ্রেণি ৮", style = MaterialTheme.typography.bodySmall)
            Text("• শ্রেণি ৬ ($c6 জন) → শ্রেণি ৭", style = MaterialTheme.typography.bodySmall)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "৮ম শ্রেণিকে ৯ম-এ উন্নীত করুন",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = includeClass8To9,
                onCheckedChange = { includeClass8To9 = it },
                modifier = Modifier.testTag("toggle_promote_8_to_9"),
              )
            }

            if (canEdit) {
              OutlinedButton(
                onClick = {
                  showPromotionDialog = false
                  onOpenMeritRollPromotion()
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("goto_merit_roll_promotion_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text("GPA ও মোট নম্বরে মেধা রোল নির্ধারণ →", maxLines = 1)
              }
            }

            if (promotionHistory.isNotEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "সাম্প্রতিক শ্রেণি পরিবর্তন লগ:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  promotionHistory.take(3).forEach { log ->
                    val statusTag = if (log.reverted) " [পূর্বাবস্থায় ফেরানো]" else ""
                    Text(
                      text = "• ${log.timestampDisplay}: ${log.summaryText} (${log.promotedCount} জন)$statusTag",
                      style = MaterialTheme.typography.labelSmall,
                    )
                  }
                }
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onPromoteClasses(includeClass8To9) {
                showPromotionDialog = false
              }
            },
            enabled = !isBusy && totalToMove > 0,
            modifier = Modifier.testTag("confirm_class_promotion_btn"),
          ) {
            Text("পরিবর্তন নিশ্চিত করুন ($totalToMove জন)")
          }
        },
        dismissButton = {
          TextButton(
            onClick = { showPromotionDialog = false },
            enabled = !isBusy,
          ) {
            Text("বাতিল")
          }
        },
      )
    }

    if (showRollbackDialog && canRollbackPromotion) {
      AlertDialog(
        onDismissRequest = { if (!isBusy) showRollbackDialog = false },
        title = { Text("পূর্বের শ্রেণি ও রোলে ফিরিয়ে নেবেন?") },
        text = {
          Text(
            text = "সর্বশেষ শ্রেণি পরিবর্তন ($lastPromotionSummary) বাতিল করে শিক্ষার্থীদের পূর্বের শ্রেণি ও রোল নম্বরে ফিরিয়ে আনা হবে।",
          )
        },
        confirmButton = {
          Button(
            onClick = {
              onRollbackPromotion {
                showRollbackDialog = false
              }
            },
            enabled = !isBusy,
            modifier = Modifier.testTag("confirm_rollback_promotion_btn"),
          ) {
            Text("হ্যাঁ, পূর্বাবস্থায় ফেরান")
          }
        },
        dismissButton = {
          TextButton(
            onClick = { showRollbackDialog = false },
            enabled = !isBusy,
          ) {
            Text("বাতিল")
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentFormSheet(
  initialStudent: Student?,
  isBusy: Boolean,
  onFeedback: (String) -> Unit,
  onSubmit: (
    schoolClass: String,
    roll: String,
    name: String,
    admissionDate: String,
    guardian: String,
    phone: String,
    relation: String,
    father: String,
    photoBase64: String,
    photoUrl: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  val keyPrefix = initialStudent?.id ?: "new"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.schoolClass ?: "৬") }
  var roll by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.roll ?: "") }
  var name by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.name ?: "") }
  var admissionDate by rememberSaveable(keyPrefix) {
    mutableStateOf(
      initialStudent?.admissionDate?.ifBlank { SchoolFormatters.todayIsoDate() }
        ?: SchoolFormatters.todayIsoDate()
    )
  }
  var guardian by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.guardian ?: "") }
  var phone by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.phone ?: "") }
  var relation by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.relation ?: "পিতা") }
  var father by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.father ?: "") }
  var photoBase64 by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.photoBase64 ?: "") }
  var photoUrl by rememberSaveable(keyPrefix) { mutableStateOf(initialStudent?.photoUrl ?: "") }
  var showWebsitePhotoDialog by remember { mutableStateOf(false) }

  val galleryPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val compact = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
        if (compact != null) {
          photoBase64 = compact
          photoUrl = ""
          onFeedback("শিক্ষার্থীর ছবি সংযুক্ত হয়েছে।")
        } else {
          onFeedback("ছবি পড়া যায়নি।")
        }
      }
    }

  var classExpanded by remember { mutableStateOf(false) }
  var relationExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initialStudent == null) "নতুন শিক্ষার্থী যোগ করুন" else "শিক্ষার্থীর তথ্য সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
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
          label = { Text("শ্রেণি*") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = classExpanded,
          onDismissRequest = { classExpanded = false },
        ) {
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

      OutlinedTextField(
        value = roll,
        onValueChange = { roll = it },
        label = { Text("রোল*") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f).testTag("add_student_roll"),
      )
    }

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("শিক্ষার্থীর নাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("add_student_name"),
    )

    DateSelectorField(
      label = "ভর্তির তারিখ*",
      dateIso = admissionDate,
      onDateSelected = { admissionDate = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "add_student_admission_date",
    )

    OutlinedTextField(
      value = father,
      onValueChange = { father = it },
      label = { Text("পিতার নাম") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("add_student_father"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = guardian,
        onValueChange = { guardian = it },
        label = { Text("অভিভাবকের নাম") },
        singleLine = true,
        modifier = Modifier.weight(1.2f),
      )

      ExposedDropdownMenuBox(
        expanded = relationExpanded,
        onExpandedChange = { relationExpanded = it },
        modifier = Modifier.weight(1f),
      ) {
        OutlinedTextField(
          value = relation,
          onValueChange = {},
          readOnly = true,
          label = { Text("সম্পর্ক") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = relationExpanded) },
          modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = relationExpanded,
          onDismissRequest = { relationExpanded = false },
        ) {
          GUARDIAN_RELATIONS.forEach { rel ->
            DropdownMenuItem(
              text = { Text(rel) },
              onClick = {
                relation = rel
                relationExpanded = false
              },
            )
          }
        }
      }
    }

    OutlinedTextField(
      value = phone,
      onValueChange = { phone = it },
      label = { Text("অভিভাবকের মোবাইল") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      modifier = Modifier.fillMaxWidth().testTag("add_student_phone"),
    )

    val previewBmp = remember(photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(photoBase64) }
    Surface(
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(width = 56.dp, height = 64.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surface),
          contentAlignment = Alignment.Center,
        ) {
          when {
            previewBmp != null ->
              Image(
                bitmap = previewBmp.asImageBitmap(),
                contentDescription = "শিক্ষার্থীর ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            photoUrl.isNotBlank() ->
              AsyncImage(
                model = photoUrl,
                contentDescription = "শিক্ষার্থীর ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            else ->
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "শিক্ষার্থীর ছবি (প্রবেশপত্রের জন্য)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(
              onClick = {
                galleryPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("ফোন", maxLines = 1)
            }
            OutlinedButton(
              onClick = { showWebsitePhotoDialog = true },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("ওয়েবসাইট", maxLines = 1)
            }
            if (photoBase64.isNotBlank() || photoUrl.isNotBlank()) {
              IconButton(
                onClick = {
                  photoBase64 = ""
                  photoUrl = ""
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "ছবি সরান")
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(4.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(
        onClick = onCancel,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSubmit(
            schoolClass,
            roll,
            name,
            admissionDate,
            guardian,
            phone,
            relation,
            father,
            photoBase64,
            photoUrl,
          )
        },
        enabled = !isBusy,
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize().testTag("save_student_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(if (initialStudent == null) "শিক্ষার্থী সংরক্ষণ" else "তথ্য হালনাগাদ")
      }
    }
  }

  if (showWebsitePhotoDialog) {
    WebsitePhotoPickerDialog(
      onPhotoPicked = { b64, url ->
        photoBase64 = b64
        photoUrl = url
        showWebsitePhotoDialog = false
      },
      onDismiss = { showWebsitePhotoDialog = false },
      onFeedback = onFeedback,
    )
  }
}
