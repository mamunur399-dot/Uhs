package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HeadTeacherProfile
import com.example.data.PublicStaffProfile
import com.example.data.UserRole
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.components.launchGuardianDialer
import com.example.ui.components.openSchoolGmail
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDirectoryScreen(
  userRole: UserRole,
  headTeacherProfile: HeadTeacherProfile,
  staffProfilesState: UiState<List<PublicStaffProfile>>,
  isBusy: Boolean,
  onSaveHeadTeacher: (
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    messageBn: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onSavePublicStaff: (
    staffId: String?,
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    displayOrder: Long,
    isHeadTeacher: Boolean,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeletePublicStaff: (String) -> Unit,
  onSyncWebsiteStaff: () -> Unit = {},
  onFeedback: (String) -> Unit = {},
) {
  val canEdit = userRole == UserRole.ADMIN
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showEditHeadSheet by rememberSaveable { mutableStateOf(false) }
  var showStaffFormSheet by rememberSaveable { mutableStateOf(false) }
  var editingStaff by remember { mutableStateOf<PublicStaffProfile?>(null) }

  Scaffold(
    floatingActionButton = {
      if (canEdit) {
        FloatingActionButton(
          onClick = {
            editingStaff = null
            showStaffFormSheet = true
          },
          modifier = Modifier.testTag("add_staff_profile_fab"),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "নতুন শিক্ষক/কর্মচারী যোগ করুন",
          )
        }
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())
    ) {
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "প্রধান শিক্ষক ও সকল শিক্ষক-কর্মচারী",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("নাম, পদবী বা বিষয় দিয়ে খুঁজুন") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Clear, contentDescription = "মুছুন")
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("staff_directory_search_input"),
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          HeadTeacherFeaturedCard(
            profile = headTeacherProfile,
            canEdit = canEdit,
            onCall = { launchGuardianDialer(context, headTeacherProfile.phone) },
            onEmail = {
              openSchoolGmail(
                context = context,
                subject = "প্রধান শিক্ষকের সাথে যোগাযোগ — ${headTeacherProfile.name}",
                onFeedback = onFeedback,
              )
            },
            onEdit = { showEditHeadSheet = true },
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "শিক্ষক ও কর্মচারী তালিকা",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            if (canEdit) {
              FilledTonalButton(
                onClick = onSyncWebsiteStaff,
                enabled = !isBusy,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("sync_website_staff_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ওয়েবসাইট তালিকা সিঙ্ক (২০ জন)", maxLines = 1)
              }
            }
          }
        }

        item {
          UiStateSection(state = staffProfilesState) { profiles ->
            val q = searchQuery.trim().lowercase()
            val filtered =
              remember(profiles, q) {
                profiles
                  .filter { p ->
                    q.isEmpty() ||
                      p.name.lowercase().contains(q) ||
                      p.designation.lowercase().contains(q) ||
                      p.subject.lowercase().contains(q)
                  }
                  .sortedWith(compareBy({ it.displayOrder }, { it.name }))
              }

            if (filtered.isEmpty()) {
              EmptyStateCard(
                icon = Icons.Rounded.Groups,
                title =
                  if (q.isEmpty()) "শিক্ষক-কর্মচারী তালিকা এখনো যুক্ত হয়নি"
                  else "খোঁজার সাথে কোনো শিক্ষক/কর্মচারী মেলেনি",
                subtitle =
                  if (canEdit) "নিচের + বাটনে ট্যাপ করে শিক্ষক ও কর্মচারীদের নাম, পদবী, বিষয় ও ছবি যুক্ত করুন।"
                  else "প্রধান শিক্ষক (এডমিন) শিক্ষক ও কর্মচারীদের তালিকা যুক্ত করলে এখানে দেখতে পাবেন।",
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filtered.forEach { staff ->
                  PublicStaffProfileCard(
                    profile = staff,
                    canEdit = canEdit,
                    onCall = {
                      if (staff.phone.isNotBlank()) {
                        launchGuardianDialer(context, staff.phone)
                      }
                    },
                    onEdit = {
                      editingStaff = staff
                      showStaffFormSheet = true
                    },
                    onDelete = { onDeletePublicStaff(staff.id) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditHeadSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showEditHeadSheet = false },
      sheetState = sheetState,
    ) {
      HeadTeacherEditSheet(
        initial = headTeacherProfile,
        isBusy = isBusy,
        onSubmit = { name, designation, subject, phone, email, photoBase64, messageBn ->
          onSaveHeadTeacher(name, designation, subject, phone, email, photoBase64, messageBn) {
            showEditHeadSheet = false
          }
        },
        onCancel = { showEditHeadSheet = false },
      )
    }
  }

  if (showStaffFormSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showStaffFormSheet = false },
      sheetState = sheetState,
    ) {
      PublicStaffFormSheet(
        initial = editingStaff,
        isBusy = isBusy,
        onSubmit = { name, designation, subject, phone, email, photoBase64, displayOrder, isHead ->
          onSavePublicStaff(
            editingStaff?.id,
            name,
            designation,
            subject,
            phone,
            email,
            photoBase64,
            displayOrder,
            isHead,
          ) {
            showStaffFormSheet = false
            editingStaff = null
          }
        },
        onCancel = {
          showStaffFormSheet = false
          editingStaff = null
        },
      )
    }
  }
}

@Composable
private fun HeadTeacherFeaturedCard(
  profile: HeadTeacherProfile,
  canEdit: Boolean,
  onCall: () -> Unit,
  onEmail: () -> Unit,
  onEdit: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val bitmap = remember(profile.photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(profile.photoBase64) }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("head_teacher_directory_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProfileAvatar(bitmap = bitmap, sizeDp = 72)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusBadge(
              text = profile.designation.ifBlank { "প্রধান শিক্ষক" },
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Icon(
              imageVector = Icons.Rounded.Verified,
              contentDescription = null,
              tint = schoolColors.present,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = profile.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (profile.subject.isNotBlank()) {
            Text(
              text = "দায়িত্ব/বিষয়: ${profile.subject}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (profile.phone.isNotBlank()) {
            Text(
              text = "মোবাইল: ${profile.phone}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = schoolColors.present,
            )
          }
        }
      }

      if (profile.messageBn.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "“${profile.messageBn}”",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (profile.phone.isNotBlank()) {
          Button(
            onClick = onCall,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("call_head_teacher_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("কল করুন", maxLines = 1)
          }
        }
        FilledTonalButton(
          onClick = onEmail,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("জিমেইল", maxLines = 1)
        }
      }

      if (canEdit) {
        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("edit_head_teacher_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("প্রধান শিক্ষকের তথ্য ও ছবি সম্পাদনা")
        }
      }
    }
  }
}

@Composable
private fun PublicStaffProfileCard(
  profile: PublicStaffProfile,
  canEdit: Boolean,
  onCall: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val bitmap = remember(profile.photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(profile.photoBase64) }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("public_staff_card_${profile.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ProfileAvatar(bitmap = bitmap, sizeDp = 56)

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = profile.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusBadge(
            text = profile.designation,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          if (profile.isHeadTeacher) {
            StatusBadge(
              text = "প্রধান",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        if (profile.subject.isNotBlank()) {
          Text(
            text = "বিষয়: ${profile.subject}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (profile.phone.isNotBlank()) {
          Text(
            text = "মোবাইল: ${profile.phone}",
            style = MaterialTheme.typography.labelMedium,
            color = schoolColors.present,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (profile.email.isNotBlank()) {
          Text(
            text = profile.email,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        if (profile.phone.isNotBlank()) {
          IconButton(
            onClick = onCall,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Rounded.Call,
              contentDescription = "শিক্ষককে কল করুন",
              tint = schoolColors.present,
            )
          }
        }
        if (canEdit) {
          Row {
            IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "তথ্য সম্পাদনা",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "মুছে ফেলুন",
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
fun ProfileAvatar(
  bitmap: android.graphics.Bitmap?,
  sizeDp: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(sizeDp.dp),
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "শিক্ষকের ছবি",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Icon(
          imageVector = Icons.Rounded.Person,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size((sizeDp * 0.54f).dp),
        )
      }
    }
  }
}

@Composable
private fun HeadTeacherEditSheet(
  initial: HeadTeacherProfile,
  isBusy: Boolean,
  onSubmit: (
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    messageBn: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  var name by rememberSaveable { mutableStateOf(initial.name) }
  var designation by rememberSaveable { mutableStateOf(initial.designation) }
  var subject by rememberSaveable { mutableStateOf(initial.subject) }
  var phone by rememberSaveable { mutableStateOf(initial.phone) }
  var email by rememberSaveable { mutableStateOf(initial.email) }
  var photoBase64 by rememberSaveable { mutableStateOf(initial.photoBase64) }
  var messageBn by rememberSaveable { mutableStateOf(initial.messageBn) }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val encoded = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
        if (!encoded.isNullOrBlank()) {
          photoBase64 = encoded
        }
      }
    }
  val previewBitmap = remember(photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(photoBase64) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "প্রধান শিক্ষকের তথ্য ও ছবি হালনাগাদ",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ProfileAvatar(bitmap = previewBitmap, sizeDp = 64)
      FilledTonalButton(
        onClick = {
          photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("ছবি নির্বাচন করুন")
      }
      if (photoBase64.isNotBlank()) {
        TextButton(onClick = { photoBase64 = "" }) {
          Text("ছবি সরান")
        }
      }
    }

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("প্রধান শিক্ষকের নাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = designation,
      onValueChange = { designation = it },
      label = { Text("পদবী") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = subject,
      onValueChange = { subject = it },
      label = { Text("বিষয় / দায়িত্ব") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = phone,
      onValueChange = { phone = it },
      label = { Text("মোবাইল নম্বর*") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = email,
      onValueChange = { email = it },
      label = { Text("ইমেইল / Gmail") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = messageBn,
      onValueChange = { messageBn = it },
      label = { Text("বার্তা / বাণী") },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth(),
    )

    HorizontalDivider()
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = { onSubmit(name, designation, subject, phone, email, photoBase64, messageBn) },
        enabled = !isBusy && name.isNotBlank() && phone.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}

@Composable
private fun PublicStaffFormSheet(
  initial: PublicStaffProfile?,
  isBusy: Boolean,
  onSubmit: (
    name: String,
    designation: String,
    subject: String,
    phone: String,
    email: String,
    photoBase64: String,
    displayOrder: Long,
    isHeadTeacher: Boolean,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  val keyPrefix = initial?.id ?: "new_public_staff"
  var name by rememberSaveable(keyPrefix) { mutableStateOf(initial?.name ?: "") }
  var designation by rememberSaveable(keyPrefix) { mutableStateOf(initial?.designation ?: "সহকারী শিক্ষক") }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: "") }
  var phone by rememberSaveable(keyPrefix) { mutableStateOf(initial?.phone ?: "") }
  var email by rememberSaveable(keyPrefix) { mutableStateOf(initial?.email ?: "") }
  var photoBase64 by rememberSaveable(keyPrefix) { mutableStateOf(initial?.photoBase64 ?: "") }
  var orderText by rememberSaveable(keyPrefix) { mutableStateOf((initial?.displayOrder ?: 10L).toString()) }
  var isHead by rememberSaveable(keyPrefix) { mutableStateOf(initial?.isHeadTeacher ?: false) }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val encoded = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
        if (!encoded.isNullOrBlank()) {
          photoBase64 = encoded
        }
      }
    }
  val previewBitmap = remember(photoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(photoBase64) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন শিক্ষক/কর্মচারী যোগ করুন" else "শিক্ষক/কর্মচারীর তথ্য সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ProfileAvatar(bitmap = previewBitmap, sizeDp = 64)
      FilledTonalButton(
        onClick = {
          photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("ছবি নির্বাচন করুন")
      }
      if (photoBase64.isNotBlank()) {
        TextButton(onClick = { photoBase64 = "" }) {
          Text("ছবি সরান")
        }
      }
    }

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("শিক্ষক বা কর্মচারীর নাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = designation,
      onValueChange = { designation = it },
      label = { Text("পদবী* (যেমন: সহকারী শিক্ষক / অফিস সহায়ক)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = subject,
      onValueChange = { subject = it },
      label = { Text("পাঠদানের বিষয় / বিভাগ") },
      placeholder = { Text("যেমন: গণিত ও বিজ্ঞান") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("মোবাইল নম্বর") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.weight(1.4f),
      )
      OutlinedTextField(
        value = orderText,
        onValueChange = { raw -> orderText = raw.filter { it.isDigit() }.take(3) },
        label = { Text("ক্রম") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.7f),
      )
    }
    OutlinedTextField(
      value = email,
      onValueChange = { email = it },
      label = { Text("ইমেইল / Gmail") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      modifier = Modifier.fillMaxWidth(),
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = isHead, onCheckedChange = { isHead = it })
      Text(
        text = "প্রধান শিক্ষক হিসেবে চিহ্নিত করুন",
        style = MaterialTheme.typography.bodyMedium,
      )
    }

    HorizontalDivider()
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSubmit(
            name,
            designation,
            subject,
            phone,
            email,
            photoBase64,
            orderText.toLongOrNull() ?: 10L,
            isHead,
          )
        },
        enabled = !isBusy && name.isNotBlank() && designation.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}
