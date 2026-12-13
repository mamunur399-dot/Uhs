package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NOTICE_CATEGORIES
import com.example.data.SchoolFormatters
import com.example.data.SchoolNotice
import com.example.ui.UiState
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticesScreen(
  noticesState: UiState<List<SchoolNotice>>,
  canEdit: Boolean,
  isBusy: Boolean,
  onSaveNotice: (
    noticeId: String?,
    title: String,
    body: String,
    category: String,
    noticeDate: String,
    pinned: Boolean,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteNotice: (String) -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  var selectedCategory by rememberSaveable { mutableStateOf("সব") }
  var editingNotice by remember { mutableStateOf<SchoolNotice?>(null) }
  var showEditorSheet by remember { mutableStateOf(false) }
  var deletingNotice by remember { mutableStateOf<SchoolNotice?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = "বিদ্যালয় নোটিশ বোর্ড",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text =
            if (canEdit) "প্রধান শিক্ষক নোটিশ প্রকাশ, পিন এবং সম্পাদনা করতে পারবেন। সকলে দেখতে ও বিজ্ঞপ্তি পাবেন।"
            else "বিদ্যালয়ের সাম্প্রতিক সকল নোটিশ, ছুটি ও জরুরি ঘোষণা।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          (listOf("সব") + NOTICE_CATEGORIES).forEach { category ->
            FilterChip(
              selected = selectedCategory == category,
              onClick = { selectedCategory = category },
              label = { Text(category) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }

      item {
        UiStateSection(state = noticesState) { allNotices ->
          val filtered =
            allNotices
              .filter { selectedCategory == "সব" || it.category == selectedCategory }
              .sortedWith(
                compareByDescending<SchoolNotice> { it.pinned }
                  .thenByDescending { it.noticeDate }
                  .thenByDescending { it.updatedAt?.seconds ?: 0L }
              )

          if (filtered.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.Campaign,
              title = "কোনো নোটিশ পাওয়া যায়নি",
              subtitle =
                if (canEdit) "নিচের '+' বাটনে ক্লিক করে নতুন নোটিশ প্রকাশ করুন।"
                else "নতুন নোটিশ প্রকাশিত হলে এখানে দেখতে ও নোটিফিকেশন পাবেন।",
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              filtered.forEach { notice ->
                NoticeCard(
                  notice = notice,
                  canEdit = canEdit,
                  urgentContainer = schoolColors.absentContainer,
                  urgentContent = schoolColors.onAbsentContainer,
                  onEdit = {
                    editingNotice = notice
                    showEditorSheet = true
                  },
                  onDelete = { deletingNotice = notice },
                )
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }

    if (canEdit) {
      FloatingActionButton(
        onClick = {
          editingNotice = null
          showEditorSheet = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(20.dp)
            .minimumInteractiveComponentSize()
            .testTag("add_notice_fab"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.cd_add_notice),
        )
      }
    }
  }

  if (showEditorSheet && canEdit) {
    val existing = editingNotice
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(existing?.id) { mutableStateOf(existing?.body.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: NOTICE_CATEGORIES.first()) }
    var noticeDate by remember(existing?.id) {
      mutableStateOf(existing?.noticeDate?.ifBlank { SchoolFormatters.todayIsoDate() } ?: SchoolFormatters.todayIsoDate())
    }
    var pinned by remember(existing?.id) { mutableStateOf(existing?.pinned ?: false) }

    ModalBottomSheet(
      onDismissRequest = { showEditorSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (existing == null) "নতুন নোটিশ প্রকাশ করুন" else "নোটিশ সম্পাদনা করুন",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("নোটিশের শিরোনাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("notice_title_input"),
        )

        Text("বিভাগ", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NOTICE_CATEGORIES.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }

        DateSelectorField(
          label = "নোটিশের তারিখ",
          dateIso = noticeDate,
          onDateSelected = { noticeDate = it },
          testTag = "notice_date_selector",
        )

        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text("বিস্তারিত বিবরণ") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("notice_body_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "জরুরি/পিন করে উপরে রাখুন",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              "পিন করা নোটিশ সবার স্ক্রিনের শীর্ষে দেখাবে",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = pinned, onCheckedChange = { pinned = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { showEditorSheet = false },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Text("বাতিল")
          }
          Button(
            onClick = {
              onSaveNotice(
                existing?.id,
                title,
                body,
                category,
                noticeDate,
                pinned,
              ) { showEditorSheet = false }
            },
            enabled = !isBusy && title.isNotBlank() && body.isNotBlank(),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_notice_btn"),
          ) {
            Text("প্রকাশ করুন")
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  deletingNotice?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingNotice = null },
      title = { Text("নোটিশ মুছে ফেলবেন?") },
      text = { Text("“${target.title}” নোটিশটি স্থায়ীভাবে মুছে ফেলা হবে।") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteNotice(target.id)
            deletingNotice = null
          }
        ) {
          Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingNotice = null }) { Text("বাতিল") }
      },
    )
  }
}

@Composable
private fun NoticeCard(
  notice: SchoolNotice,
  canEdit: Boolean,
  urgentContainer: androidx.compose.ui.graphics.Color,
  urgentContent: androidx.compose.ui.graphics.Color,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (notice.pinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          val isUrgent = notice.category == "জরুরি" || notice.pinned
          StatusBadge(
            text = notice.category,
            containerColor =
              if (isUrgent) urgentContainer
              else MaterialTheme.colorScheme.secondaryContainer,
            contentColor =
              if (isUrgent) urgentContent
              else MaterialTheme.colorScheme.onSecondaryContainer,
          )
          if (notice.pinned) {
            Icon(
              imageVector = Icons.Rounded.PushPin,
              contentDescription = "পিন করা নোটিশ",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = notice.noticeDate,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (canEdit) {
          Row {
            IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.cd_edit_item),
              )
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_item),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      Text(
        text = notice.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = notice.body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (notice.publishedByName.isNotBlank()) {
        Text(
          text = "প্রকাশক: ${notice.publishedByName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
